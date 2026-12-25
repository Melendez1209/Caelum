package com.melendez.caelum.util.crash

import android.content.Context
import androidx.core.content.edit

/**
 * Small process-safe store for the crash reporting preference.
 *
 * The preference also lives in the settings table, because the privacy screen reads it as part of
 * the app's settings flow. This cache exists because [CrashReporter] has to know whether collection
 * is allowed before the settings table has been read in a fresh process.
 */
object CrashReportingPreferences {

    private const val FILE = "caelum_crash"
    private const val KEY_ENABLED = "reporting_enabled"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun cacheEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_ENABLED, enabled) }
    }

    /** Defaults to on, matching the settings table default for a fresh install */
    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, true)
}
