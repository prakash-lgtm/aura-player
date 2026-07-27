package com.auraplayer.app.data.vault

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.math.min

/**
 * Versioned, seekable, authenticated vault file format.
 *
 * Media is split into independently authenticated 1 MiB chunks, allowing the
 * player to seek without ever creating a plaintext temporary file. Every
 * chunk uses a unique nonce derived from a random 96-bit file nonce and its
 * index. A final authenticated manifest stores the plaintext length and hash.
 *
 * Each file has a random content-encryption key. The authenticated Android
 * Keystore key wraps that content key once when the file is opened, so a long
 * playback session does not require a new biometric-authorized Keystore
 * operation for every media chunk.
 */
class VaultFileCodec(
    private val secureRandom: SecureRandom = SecureRandom()
) {
    fun encrypt(
        source: InputStream,
        destination: File,
        key: SecretKey
    ): VaultManifest {
        destination.parentFile?.mkdirs()
        val baseNonce = ByteArray(NONCE_SIZE).also(secureRandom::nextBytes)
        val wrappingNonce = ByteArray(NONCE_SIZE).also(secureRandom::nextBytes)
        val contentKey = ClearableSecretKey(
            ByteArray(CONTENT_KEY_SIZE).also(secureRandom::nextBytes)
        )
        val digest = MessageDigest.getInstance(SHA_256)
        var plaintextLength = 0L
        var chunkIndex = 0L

        try {
            val wrappedContentKey = wrapContentKey(
                wrappingKey = key,
                contentKey = contentKey,
                baseNonce = baseNonce,
                wrappingNonce = wrappingNonce
            )
            RandomAccessFile(destination, "rw").use { output ->
                output.setLength(0L)
                writeHeader(
                    output = output,
                    baseNonce = baseNonce,
                    plaintextLength = 0L,
                    wrappingNonce = wrappingNonce,
                    wrappedContentKey = wrappedContentKey
                )
                val buffer = ByteArray(CHUNK_SIZE)
                while (true) {
                    val count = source.readChunk(buffer)
                    if (count == 0) break
                    val cipherText = encryptBlock(
                        key = contentKey,
                        baseNonce = baseNonce,
                        index = chunkIndex,
                        plainLength = count,
                        plaintext = buffer,
                        offset = 0
                    )
                    output.write(cipherText)
                    digest.update(buffer, 0, count)
                    plaintextLength += count
                    chunkIndex++
                }
                buffer.fill(0)

                val manifest = VaultManifest(
                    plaintextLength = plaintextLength,
                    sha256 = digest.digest()
                )
                val manifestBytes = manifest.encode()
                val encryptedManifest = encryptBlock(
                    key = contentKey,
                    baseNonce = baseNonce,
                    index = MANIFEST_INDEX,
                    plainLength = manifestBytes.size,
                    plaintext = manifestBytes,
                    offset = 0
                )
                output.write(
                    encryptedManifest
                )
                manifestBytes.fill(0)
                output.seek(PLAINTEXT_LENGTH_OFFSET)
                output.writeLong(plaintextLength)
                output.fd.sync()
                return manifest
            }
        } finally {
            contentKey.clear()
        }
    }

    fun verify(file: File, key: SecretKey): VaultManifest {
        openReader(file, key).use { reader ->
            val digest = MessageDigest.getInstance(SHA_256)
            val buffer = ByteArray(CHUNK_SIZE)
            var position = 0L
            while (position < reader.length) {
                val read = reader.readAt(position, buffer, 0, buffer.size)
                if (read <= 0) throw IOException("Unexpected end of encrypted vault file")
                digest.update(buffer, 0, read)
                position += read
            }
            if (!MessageDigest.isEqual(digest.digest(), reader.manifest.sha256)) {
                throw IOException("Vault file hash verification failed")
            }
            return reader.manifest
        }
    }

    fun decryptTo(
        file: File,
        destination: java.io.OutputStream,
        key: SecretKey
    ): VaultManifest {
        openReader(file, key).use { reader ->
            val digest = MessageDigest.getInstance(SHA_256)
            val buffer = ByteArray(CHUNK_SIZE)
            var position = 0L
            while (position < reader.length) {
                val read = reader.readAt(position, buffer, 0, buffer.size)
                if (read <= 0) throw IOException("Unexpected end of encrypted vault file")
                destination.write(buffer, 0, read)
                digest.update(buffer, 0, read)
                position += read
            }
            if (!MessageDigest.isEqual(digest.digest(), reader.manifest.sha256)) {
                throw IOException("Vault file hash verification failed")
            }
            destination.flush()
            return reader.manifest
        }
    }

    fun openReader(file: File, key: SecretKey): VaultReader =
        VaultReader(file, key)

    inner class VaultReader internal constructor(
        file: File,
        wrappingKey: SecretKey
    ) : Closeable {
        private val input = RandomAccessFile(file, "r")
        private val header = try {
            readHeader(input)
        } catch (error: Exception) {
            input.close()
            throw error
        }
        private val contentKey = try {
            unwrapContentKey(wrappingKey, header)
        } catch (error: Exception) {
            input.close()
            throw error
        }
        val manifest: VaultManifest = try {
            readManifest(input, header, contentKey)
        } catch (error: Exception) {
            contentKey.clear()
            input.close()
            throw error
        }
        val length: Long = manifest.plaintextLength

        private var cachedChunkIndex = -1L
        private var cachedPlaintext = ByteArray(0)

        init {
            if (header.plaintextLength != manifest.plaintextLength) {
                close()
                throw IOException("Vault header length does not match authenticated manifest")
            }
            val expectedLength = HEADER_SIZE +
                encryptedContentLength(manifest.plaintextLength) +
                ENCRYPTED_MANIFEST_SIZE
            if (input.length() != expectedLength) {
                close()
                throw IOException("Vault file length is invalid")
            }
        }

        @Synchronized
        fun readAt(
            position: Long,
            destination: ByteArray,
            destinationOffset: Int,
            requestedLength: Int
        ): Int {
            require(position >= 0L)
            require(destinationOffset >= 0 && requestedLength >= 0)
            require(destinationOffset + requestedLength <= destination.size)
            if (position >= length) return -1
            if (requestedLength == 0) return 0

            var cursor = position
            var outputOffset = destinationOffset
            var remaining = min(requestedLength.toLong(), length - position).toInt()
            val total = remaining

            while (remaining > 0) {
                val chunkIndex = cursor / CHUNK_SIZE
                val offsetInChunk = (cursor % CHUNK_SIZE).toInt()
                val plaintext = loadChunk(chunkIndex)
                val copyLength = min(remaining, plaintext.size - offsetInChunk)
                plaintext.copyInto(
                    destination,
                    destinationOffset = outputOffset,
                    startIndex = offsetInChunk,
                    endIndex = offsetInChunk + copyLength
                )
                cursor += copyLength
                outputOffset += copyLength
                remaining -= copyLength
            }
            return total
        }

        private fun loadChunk(index: Long): ByteArray {
            if (index == cachedChunkIndex) return cachedPlaintext
            val start = index * CHUNK_SIZE.toLong()
            val plainLength = min(CHUNK_SIZE.toLong(), length - start).toInt()
            if (plainLength <= 0) return ByteArray(0)
            val encryptedLength = plainLength + GCM_TAG_SIZE
            val encryptedOffset = HEADER_SIZE + index * (CHUNK_SIZE + GCM_TAG_SIZE).toLong()
            val encrypted = ByteArray(encryptedLength)
            input.seek(encryptedOffset)
            input.readFully(encrypted)
            val plaintext = decryptBlock(
                key = contentKey,
                baseNonce = header.baseNonce,
                index = index,
                plainLength = plainLength,
                cipherText = encrypted
            )
            cachedPlaintext.fill(0)
            cachedPlaintext = plaintext
            cachedChunkIndex = index
            return cachedPlaintext
        }

        override fun close() {
            cachedPlaintext.fill(0)
            contentKey.clear()
            input.close()
        }
    }

    private fun writeHeader(
        output: RandomAccessFile,
        baseNonce: ByteArray,
        plaintextLength: Long,
        wrappingNonce: ByteArray,
        wrappedContentKey: ByteArray
    ) {
        require(wrappedContentKey.size == WRAPPED_CONTENT_KEY_SIZE)
        output.write(MAGIC)
        output.writeInt(FORMAT_VERSION)
        output.writeInt(CHUNK_SIZE)
        output.write(baseNonce)
        output.writeLong(plaintextLength)
        output.write(wrappingNonce)
        output.write(wrappedContentKey)
    }

    private fun readHeader(input: RandomAccessFile): Header {
        if (input.length() < HEADER_SIZE + ENCRYPTED_MANIFEST_SIZE) {
            throw IOException("Vault file is too short")
        }
        input.seek(0L)
        val magic = ByteArray(MAGIC.size)
        input.readFully(magic)
        if (!magic.contentEquals(MAGIC)) throw IOException("Not an AuraPlayer vault file")
        val version = input.readInt()
        if (version != FORMAT_VERSION) throw IOException("Unsupported vault file version")
        val chunkSize = input.readInt()
        if (chunkSize != CHUNK_SIZE) throw IOException("Unsupported vault chunk size")
        val nonce = ByteArray(NONCE_SIZE)
        input.readFully(nonce)
        val plaintextLength = input.readLong()
        if (plaintextLength < 0L) throw IOException("Invalid vault plaintext length")
        val wrappingNonce = ByteArray(NONCE_SIZE)
        input.readFully(wrappingNonce)
        val wrappedContentKey = ByteArray(WRAPPED_CONTENT_KEY_SIZE)
        input.readFully(wrappedContentKey)
        return Header(
            baseNonce = nonce,
            plaintextLength = plaintextLength,
            wrappingNonce = wrappingNonce,
            wrappedContentKey = wrappedContentKey
        )
    }

    private fun readManifest(
        input: RandomAccessFile,
        header: Header,
        key: SecretKey
    ): VaultManifest {
        val encrypted = ByteArray(ENCRYPTED_MANIFEST_SIZE)
        input.seek(input.length() - encrypted.size)
        input.readFully(encrypted)
        val plaintext = decryptBlock(
            key = key,
            baseNonce = header.baseNonce,
            index = MANIFEST_INDEX,
            plainLength = MANIFEST_PLAINTEXT_SIZE,
            cipherText = encrypted
        )
        return try {
            VaultManifest.decode(plaintext)
        } finally {
            plaintext.fill(0)
        }
    }

    private fun wrapContentKey(
        wrappingKey: SecretKey,
        contentKey: SecretKey,
        baseNonce: ByteArray,
        wrappingNonce: ByteArray
    ): ByteArray {
        val encoded = contentKey.encoded
            ?: throw IOException("Content key cannot be wrapped")
        return try {
            Cipher.getInstance(TRANSFORMATION).run {
                init(
                    Cipher.ENCRYPT_MODE,
                    wrappingKey,
                    GCMParameterSpec(GCM_TAG_BITS, wrappingNonce)
                )
                updateAAD(wrappingAad(baseNonce, wrappingNonce))
                doFinal(encoded)
            }
        } finally {
            encoded.fill(0)
        }
    }

    private fun unwrapContentKey(
        wrappingKey: SecretKey,
        header: Header
    ): ClearableSecretKey {
        val encoded = try {
            Cipher.getInstance(TRANSFORMATION).run {
                init(
                    Cipher.DECRYPT_MODE,
                    wrappingKey,
                    GCMParameterSpec(GCM_TAG_BITS, header.wrappingNonce)
                )
                updateAAD(wrappingAad(header.baseNonce, header.wrappingNonce))
                doFinal(header.wrappedContentKey)
            }
        } catch (error: AEADBadTagException) {
            throw IOException("Vault content-key authentication failed", error)
        }
        if (encoded.size != CONTENT_KEY_SIZE) {
            encoded.fill(0)
            throw IOException("Vault content key has an invalid size")
        }
        return ClearableSecretKey(encoded)
    }

    private fun wrappingAad(
        baseNonce: ByteArray,
        wrappingNonce: ByteArray
    ): ByteArray = ByteArrayOutputStream().use { bytes ->
        DataOutputStream(bytes).use { output ->
            output.write(MAGIC)
            output.writeInt(FORMAT_VERSION)
            output.writeInt(CHUNK_SIZE)
            output.write(baseNonce)
            output.write(wrappingNonce)
        }
        bytes.toByteArray()
    }

    private fun encryptBlock(
        key: SecretKey,
        baseNonce: ByteArray,
        index: Long,
        plainLength: Int,
        plaintext: ByteArray,
        offset: Int
    ): ByteArray = cipher(Cipher.ENCRYPT_MODE, key, baseNonce, index, plainLength)
        .doFinal(plaintext, offset, plainLength)

    private fun decryptBlock(
        key: SecretKey,
        baseNonce: ByteArray,
        index: Long,
        plainLength: Int,
        cipherText: ByteArray
    ): ByteArray {
        return try {
            cipher(Cipher.DECRYPT_MODE, key, baseNonce, index, plainLength)
                .doFinal(cipherText)
        } catch (error: AEADBadTagException) {
            throw IOException("Vault authentication failed", error)
        }
    }

    private fun cipher(
        mode: Int,
        key: SecretKey,
        baseNonce: ByteArray,
        index: Long,
        plainLength: Int
    ): Cipher = Cipher.getInstance(TRANSFORMATION).apply {
        init(mode, key, GCMParameterSpec(GCM_TAG_BITS, deriveNonce(baseNonce, index)))
        updateAAD(aad(baseNonce, index, plainLength))
    }

    private fun deriveNonce(baseNonce: ByteArray, index: Long): ByteArray {
        val result = baseNonce.copyOf()
        var value = index
        var carry = 0
        for (offset in result.lastIndex downTo 0) {
            val addend = if (offset >= result.size - Long.SIZE_BYTES) {
                (value and 0xffL).toInt().also { value = value ushr 8 }
            } else {
                0
            }
            val sum = (result[offset].toInt() and 0xff) + addend + carry
            result[offset] = sum.toByte()
            carry = sum ushr 8
        }
        return result
    }

    private fun aad(
        baseNonce: ByteArray,
        index: Long,
        plainLength: Int
    ): ByteArray = ByteArrayOutputStream().use { bytes ->
        DataOutputStream(bytes).use { output ->
            output.write(MAGIC)
            output.writeInt(FORMAT_VERSION)
            output.writeInt(CHUNK_SIZE)
            output.write(baseNonce)
            output.writeLong(index)
            output.writeInt(plainLength)
        }
        bytes.toByteArray()
    }

    private fun encryptedContentLength(plaintextLength: Long): Long {
        val fullChunks = plaintextLength / CHUNK_SIZE
        val remainder = plaintextLength % CHUNK_SIZE
        return fullChunks * (CHUNK_SIZE + GCM_TAG_SIZE).toLong() +
            if (remainder > 0L) remainder + GCM_TAG_SIZE else 0L
    }

    private fun InputStream.readChunk(buffer: ByteArray): Int {
        var total = 0
        while (total < buffer.size) {
            val count = read(buffer, total, buffer.size - total)
            if (count < 0) break
            if (count == 0) continue
            total += count
        }
        return total
    }

    private data class Header(
        val baseNonce: ByteArray,
        val plaintextLength: Long,
        val wrappingNonce: ByteArray,
        val wrappedContentKey: ByteArray
    )

    companion object {
        const val CHUNK_SIZE = 1024 * 1024
        private const val FORMAT_VERSION = 2
        private const val NONCE_SIZE = 12
        private const val CONTENT_KEY_SIZE = 32
        private const val GCM_TAG_BITS = 128
        private const val GCM_TAG_SIZE = GCM_TAG_BITS / 8
        private const val WRAPPED_CONTENT_KEY_SIZE = CONTENT_KEY_SIZE + GCM_TAG_SIZE
        private const val SHA_256 = "SHA-256"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val MANIFEST_PLAINTEXT_SIZE = Long.SIZE_BYTES + 32
        private const val ENCRYPTED_MANIFEST_SIZE = MANIFEST_PLAINTEXT_SIZE + GCM_TAG_SIZE
        private const val MANIFEST_INDEX = Long.MAX_VALUE
        private const val HEADER_SIZE =
            8L + Int.SIZE_BYTES + Int.SIZE_BYTES + NONCE_SIZE + Long.SIZE_BYTES +
                NONCE_SIZE + WRAPPED_CONTENT_KEY_SIZE
        private const val PLAINTEXT_LENGTH_OFFSET =
            8L + Int.SIZE_BYTES + Int.SIZE_BYTES + NONCE_SIZE
        private val MAGIC = "AURAVLT2".toByteArray(Charsets.US_ASCII)
    }
}

private class ClearableSecretKey(
    private val bytes: ByteArray
) : SecretKey {
    @Volatile
    private var cleared = false

    override fun getAlgorithm(): String = "AES"

    override fun getFormat(): String = "RAW"

    override fun getEncoded(): ByteArray? =
        if (cleared) null else bytes.copyOf()

    fun clear() {
        bytes.fill(0)
        cleared = true
    }

    private companion object {
        private const val serialVersionUID = 1L
    }
}

data class VaultManifest(
    val plaintextLength: Long,
    val sha256: ByteArray
) {
    init {
        require(plaintextLength >= 0L)
        require(sha256.size == 32)
    }

    internal fun encode(): ByteArray = ByteArrayOutputStream().use { bytes ->
        DataOutputStream(bytes).use { output ->
            output.writeLong(plaintextLength)
            output.write(sha256)
        }
        bytes.toByteArray()
    }

    override fun equals(other: Any?): Boolean =
        other is VaultManifest &&
            plaintextLength == other.plaintextLength &&
            sha256.contentEquals(other.sha256)

    override fun hashCode(): Int = 31 * plaintextLength.hashCode() + sha256.contentHashCode()

    companion object {
        internal fun decode(bytes: ByteArray): VaultManifest =
            DataInputStream(ByteArrayInputStream(bytes)).use { input ->
                val length = input.readLong()
                val hash = ByteArray(32)
                input.readFully(hash)
                VaultManifest(length, hash)
            }
    }
}
