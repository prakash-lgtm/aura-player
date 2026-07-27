package com.auraplayer.app.data.vault

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.security.SecureRandom
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class VaultFileCodecTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val key = SecretKeySpec(
        ByteArray(32).also(SecureRandom()::nextBytes),
        "AES"
    )

    @Test
    fun roundTripAndRandomAccessAcrossChunkBoundary() {
        val plaintext = ByteArray(VaultFileCodec.CHUNK_SIZE * 2 + 137)
            .also(SecureRandom()::nextBytes)
        val encrypted = temporaryFolder.newFile("round-trip.avlt")
        val codec = VaultFileCodec()

        val manifest = codec.encrypt(ByteArrayInputStream(plaintext), encrypted, key)
        assertEquals(plaintext.size.toLong(), manifest.plaintextLength)
        assertFalse(encrypted.readBytes().contentEquals(plaintext))

        codec.openReader(encrypted, key).use { reader ->
            assertEquals(plaintext.size.toLong(), reader.length)
            val start = VaultFileCodec.CHUNK_SIZE - 23L
            val actual = ByteArray(211)
            val count = reader.readAt(start, actual, 0, actual.size)
            assertEquals(actual.size, count)
            assertArrayEquals(
                plaintext.copyOfRange(start.toInt(), start.toInt() + actual.size),
                actual
            )
        }

        val decrypted = ByteArrayOutputStream()
        codec.decryptTo(encrypted, decrypted, key)
        assertArrayEquals(plaintext, decrypted.toByteArray())
    }

    @Test(expected = IOException::class)
    fun modifiedCiphertextIsRejected() {
        val encrypted = temporaryFolder.newFile("tampered-content.avlt")
        val codec = VaultFileCodec()
        codec.encrypt(ByteArrayInputStream(ByteArray(4_096) { it.toByte() }), encrypted, key)
        flipByte(encrypted, 48L)
        codec.verify(encrypted, key)
    }

    @Test(expected = IOException::class)
    fun modifiedManifestIsRejectedBeforePlayback() {
        val encrypted = temporaryFolder.newFile("tampered-manifest.avlt")
        val codec = VaultFileCodec()
        codec.encrypt(ByteArrayInputStream(ByteArray(128) { it.toByte() }), encrypted, key)
        flipByte(encrypted, encrypted.length() - 1L)
        codec.openReader(encrypted, key).close()
    }

    @Test
    fun samePlaintextUsesDifferentCiphertext() {
        val plaintext = ByteArray(8_192) { (it % 251).toByte() }
        val first = temporaryFolder.newFile("first.avlt")
        val second = temporaryFolder.newFile("second.avlt")
        val codec = VaultFileCodec()
        codec.encrypt(ByteArrayInputStream(plaintext), first, key)
        codec.encrypt(ByteArrayInputStream(plaintext), second, key)
        assertFalse(first.readBytes().contentEquals(second.readBytes()))
    }

    @Test
    fun readerUsesUnwrappedPerFileKeyAfterOpen() {
        val plaintext = ByteArray(VaultFileCodec.CHUNK_SIZE + 137)
            .also(SecureRandom()::nextBytes)
        val encrypted = temporaryFolder.newFile("envelope-key.avlt")
        val wrappingBytes = ByteArray(32).also(SecureRandom()::nextBytes)
        val mutableWrappingKey = MutableAesKey(wrappingBytes)
        val codec = VaultFileCodec()
        codec.encrypt(
            ByteArrayInputStream(plaintext),
            encrypted,
            mutableWrappingKey
        )

        codec.openReader(encrypted, mutableWrappingKey).use { reader ->
            wrappingBytes.fill(0)
            val actual = ByteArray(97)
            val start = VaultFileCodec.CHUNK_SIZE - 31L
            assertEquals(actual.size, reader.readAt(start, actual, 0, actual.size))
            assertArrayEquals(
                plaintext.copyOfRange(start.toInt(), start.toInt() + actual.size),
                actual
            )
        }
    }

    @Test
    fun emptyFileRoundTrips() {
        val encrypted = temporaryFolder.newFile("empty.avlt")
        val codec = VaultFileCodec()

        val manifest = codec.encrypt(ByteArrayInputStream(ByteArray(0)), encrypted, key)
        assertEquals(0L, manifest.plaintextLength)
        assertArrayEquals(
            ByteArray(0),
            ByteArrayOutputStream().also { codec.decryptTo(encrypted, it, key) }
                .toByteArray()
        )
    }

    private fun flipByte(file: File, offset: Long) {
        java.io.RandomAccessFile(file, "rw").use {
            it.seek(offset)
            val value = it.read()
            it.seek(offset)
            it.write(value xor 0x01)
        }
    }

    private class MutableAesKey(
        private val bytes: ByteArray
    ) : SecretKey {
        override fun getAlgorithm(): String = "AES"
        override fun getFormat(): String = "RAW"
        override fun getEncoded(): ByteArray = bytes
    }
}
