package com.melendez.caelum.util.notification

import android.content.Context
import androidx.core.content.edit

/**
 * Small process-safe store for the two pieces of push state the messaging service needs synchronously:
 * the registration token and the student's push preference.
 *
 * The preference also lives in the settings table, because the UI reads it as part of the app's
 * settings flow. This cache exists because [com.google.firebase.messaging.FirebaseMessagingService]
 * callbacks run before any settings flow has been collected in a fresh process.
 */
object PushPreferences {

    private const val FILE = "caelum_push"
    private const val KEY_TOKEN = "registration_token"
    private const val KEY_ENABLED = "enabled"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun saveToken(context: Context, token: String) {
        prefs(context).edit { putString(KEY_TOKEN, token) }
    }

    /** The value a future token-upload endpoint would receive */
    fun token(context: Context): String? = prefs(context).getString(KEY_TOKEN, null)

    fun clearToken(context: Context) {
        prefs(context).edit { remove(KEY_TOKEN) }
    }

    fun cacheEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_ENABLED, enabled) }
    }

    /** Defaults to on, matching the settings table default for a fresh install */
    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, true)
}
