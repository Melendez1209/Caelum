package com.melendez.caelum.util.crash

import android.content.Context
import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.melendez.caelum.BuildConfig

/**
 * Thin wrapper around Firebase Crashlytics so the rest of the app never touches the SDK directly.
 *
 * Uncaught crashes are picked up by the SDK itself. Collection is off in debug builds, and off when
 * the student turned crash reports off in the privacy settings.
 *
 * Firebase may be absent when the project is built from a clean clone, which is a supported state,
 * so every call degrades to a no-op.
 */
object CrashReporter {

    private const val TAG = "CaelumCrashReporter"

    private val crashlytics: FirebaseCrashlytics? by lazy {
        runCatching { FirebaseCrashlytics.getInstance() }
            .onFailure { Log.d(TAG, "Firebase is not configured, skipping crash reporting") }
            .getOrNull()
    }

    /**
     * Applies the stored preference before any other Firebase service is used, so a crash early in
     * startup is not reported against the wrong setting
     */
    fun initialize(context: Context) {
        applyPreference(context, CrashReportingPreferences.isEnabled(context))
        crashlytics?.apply {
            setCustomKey("build_type", BuildConfig.BUILD_TYPE)
            setCustomKey("version_name", BuildConfig.VERSION_NAME)
        }
    }

    /** Debug builds never upload, so the privacy switch cannot turn collection on while developing */
    fun applyPreference(context: Context, enabled: Boolean) {
        setCollectionEnabled(enabled && !BuildConfig.DEBUG)
    }

    fun setCollectionEnabled(enabled: Boolean) {
        runCatching { crashlytics?.setCrashlyticsCollectionEnabled(enabled) }
            .onFailure { Log.w(TAG, "Could not update crash reporting state", it) }
    }

    /** Records a non-fatal failure; crashes reach Crashlytics without going through here */
    fun recordException(throwable: Throwable) {
        runCatching { crashlytics?.recordException(throwable) }
            .onFailure { Log.w(TAG, "Could not record non-fatal exception", it) }
    }
}
