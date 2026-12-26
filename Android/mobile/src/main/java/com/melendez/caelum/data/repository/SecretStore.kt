@file:Suppress("DEPRECATION")

package com.melendez.caelum.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.melendez.caelum.util.llm.LlmSecretStore

/**
 * Stores the assistant API key encrypted at rest, using a key held by the Android Keystore. This is
 * the Android equivalent of the desktop app's DPAPI-backed secret store: the key never enters the
 * database or the build, and is only ever read back at request time.
 *
 * The backing file (`shared_prefs/caelum_secrets.xml`) is excluded from Auto Backup and device
 * transfer in `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml`, because the
 * Keystore key that protects it is not backed up either.
 */
class SecretStore(context: Context) : LlmSecretStore {

    private val preferences: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context.applicationContext,
            FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    override fun read(slot: String): String? =
        runCatching { preferences.getString(slot, null) }.getOrNull()

    override fun write(slot: String, value: String) {
        try {
            preferences.edit().putString(slot, value).apply()
        } catch (_: Exception) {
            // The key may be unreadable after a restore; the next read returns null
        }
    }

    override fun delete(slot: String) {
        try {
            preferences.edit().remove(slot).apply()
        } catch (_: Exception) {
            // The key may be unreadable after a restore; there is nothing to delete
        }
    }

    private companion object {
        const val FILE_NAME = "caelum_secrets"
    }
}
