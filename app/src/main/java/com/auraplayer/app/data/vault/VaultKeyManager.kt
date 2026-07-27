package com.auraplayer.app.data.vault

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Owns the non-exportable Android Keystore key used by the vault file format.
 *
 * The key can only be used shortly after Android has authenticated the user.
 * No PIN, password, biometric template, or recoverable key material is stored
 * by AuraPlayer.
 */
@Singleton
class VaultKeyManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val keyStore: KeyStore
        get() = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }

    fun isDeviceProtectionAvailable(): Boolean =
        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    fun hasKey(): Boolean = keyStore.containsAlias(KEY_ALIAS)

    @Synchronized
    fun getOrCreateKey(): SecretKey {
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        check(isDeviceProtectionAvailable()) {
            "A secure device lock must be configured before the private vault can be used."
        }

        val specification = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setKeySize(KEY_SIZE_BITS)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .setUserAuthenticationRequired(true)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    setUserAuthenticationParameters(
                        AUTHENTICATION_WINDOW_SECONDS,
                        KeyProperties.AUTH_BIOMETRIC_STRONG or
                            KeyProperties.AUTH_DEVICE_CREDENTIAL
                    )
                } else {
                    @Suppress("DEPRECATION")
                    setUserAuthenticationValidityDurationSeconds(
                        AUTHENTICATION_WINDOW_SECONDS
                    )
                }
            }
            .build()

        return KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEY_STORE
        ).run {
            init(specification)
            generateKey()
        }
    }

    /**
     * Deletes only the wrapping/encryption key. Calling this makes existing
     * vault files permanently unreadable, so UI code must require explicit
     * destructive confirmation before invoking it.
     */
    @Synchronized
    fun deleteKey() {
        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS)
        }
    }

    companion object {
        const val AUTHENTICATION_WINDOW_SECONDS = 300
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "aura_vault_file_key_v1"
        private const val KEY_SIZE_BITS = 256
    }
}
