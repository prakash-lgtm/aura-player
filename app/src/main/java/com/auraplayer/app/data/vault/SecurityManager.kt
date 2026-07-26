package com.auraplayer.app.data.vault

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecurityManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val encryptedPrefs = EncryptedSharedPreferences.create(
        context,
        "aura_vault_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun isPinSet(): Boolean {
        return encryptedPrefs.contains("vault_pin")
    }

    fun setPin(pin: String) {
        encryptedPrefs.edit().putString("vault_pin", pin).apply()
    }

    fun verifyPin(pin: String): Boolean {
        val saved = encryptedPrefs.getString("vault_pin", null)
        return saved == pin
    }

    fun isBiometricEnabled(): Boolean {
        return encryptedPrefs.getBoolean("vault_biometrics_enabled", false)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        encryptedPrefs.edit().putBoolean("vault_biometrics_enabled", enabled).apply()
    }
}
