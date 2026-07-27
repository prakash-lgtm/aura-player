package com.auraplayer.app.data.vault

import android.util.Base64
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts sensitive display metadata stored in Room.
 */
class VaultMetadataCodec(
    private val secureRandom: SecureRandom = SecureRandom()
) {
    fun encrypt(value: String, itemId: String, key: SecretKey): String {
        val nonce = ByteArray(NONCE_SIZE).also(secureRandom::nextBytes)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce))
            updateAAD(itemId.toByteArray(Charsets.UTF_8))
        }
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(
            ByteBuffer.allocate(1 + nonce.size + encrypted.size)
                .put(FORMAT_VERSION)
                .put(nonce)
                .put(encrypted)
                .array(),
            Base64.NO_WRAP
        )
    }

    fun decrypt(value: String, itemId: String, key: SecretKey): String {
        val packed = Base64.decode(value, Base64.NO_WRAP)
        require(packed.size > 1 + NONCE_SIZE)
        val buffer = ByteBuffer.wrap(packed)
        require(buffer.get() == FORMAT_VERSION) { "Unsupported metadata format" }
        val nonce = ByteArray(NONCE_SIZE)
        buffer.get(nonce)
        val encrypted = ByteArray(buffer.remaining())
        buffer.get(encrypted)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce))
            updateAAD(itemId.toByteArray(Charsets.UTF_8))
        }
        return cipher.doFinal(encrypted).toString(Charsets.UTF_8)
    }

    companion object {
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val NONCE_SIZE = 12
        private const val TAG_BITS = 128
        private const val FORMAT_VERSION: Byte = 1
    }
}
