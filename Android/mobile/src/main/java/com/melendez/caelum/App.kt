package com.melendez.caelum

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.firebase.appcheck.FirebaseAppCheck
import com.melendez.caelum.util.appCheckProviderFactory
import com.melendez.caelum.util.biometric.AppLockLifecycleObserver
import com.melendez.caelum.util.biometric.AppLockState
import com.melendez.caelum.util.crash.CrashReporter
import com.melendez.caelum.util.notification.ChatKeepAliveService
import com.melendez.caelum.util.notification.ChatNotifier
import com.melendez.caelum.util.notification.PushNotifier
import com.melendez.caelum.util.settings.PreferenceUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

class App : Application() {
    private val TAG = "CaelumApp"

    // Flag to track database initialisation status
    @Volatile
    private var isDatabaseInitialized = false

    override fun onCreate() {

        super.onCreate()

        // Crash reporting decides first whether it may collect, so a crash during the rest of
        // startup is attributed to the setting the student actually chose
        CrashReporter.initialize(this)

        initializeAppCheck()

        // Locking the device drops the biometric unlock immediately, so returning to the app asks
        // again even when the pause was short
        ContextCompat.registerReceiver(
            this,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                        AppLockState.invalidate()
                    }
                }
            },
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        ProcessLifecycleOwner.get().lifecycle.addObserver(AppLockLifecycleObserver())

        // The assistant reply channel is created up front so a notification can be posted even
        // when the chat screen has never been opened in this process
        ChatNotifier.ensureChannel(this)
        ChatKeepAliveService.ensureChannel(this)

        // The push channel must exist before the Firebase SDK displays a background message; the
        // topic subscription follows the stored setting once the database has been read
        PushNotifier.ensureChannel(this)

        // Initialise database synchronously with timeout to prevent blocking too long
        initializeDatabase()
    }

    /**
     * Installs the App Check provider before any Firebase service is used, so that Auth requests
     * carry an attestation token. The provider itself comes from the build-type source set, because
     * the debug provider is only on the debug classpath
     */
    private fun initializeAppCheck() {
        val appCheck = runCatching { FirebaseAppCheck.getInstance() }.getOrNull() ?: run {
            Log.d(TAG, "Firebase is not configured, skipping App Check")
            return
        }
        runCatching {
            appCheck.installAppCheckProviderFactory(appCheckProviderFactory())
            Log.d(TAG, "App Check provider installed")
        }.onFailure { Log.w(TAG, "App Check provider installation failed", it) }
    }

    private fun initializeDatabase() {
        try {
            // Use runBlocking with timeout to ensure database is initialised before UI starts
            runBlocking {
                withContext(Dispatchers.IO) {
                    val settingsRepository = PreferenceUtil(this@App).repository
                    settingsRepository.initializeSettings()

                    isDatabaseInitialized = true
                    Log.d(TAG, "Database and settings initialization successful")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during database initialization: ${e.message}", e)
        }
    }
} 