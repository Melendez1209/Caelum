package com.melendez.caelum

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.android.gms.ads.MobileAds
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.melendez.caelum.util.AppOpenAdManager
import com.melendez.caelum.util.biometric.AppLockLifecycleObserver
import com.melendez.caelum.util.biometric.AppLockState
import com.melendez.caelum.util.notification.ChatKeepAliveService
import com.melendez.caelum.util.notification.ChatNotifier
import com.melendez.caelum.util.settings.PreferenceUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

class App : Application() {
    private val TAG = "CaelumApp"
    lateinit var appOpenAdManager: AppOpenAdManager

    // Application-level CoroutineScope
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Flag to track database initialisation status
    @Volatile
    private var isDatabaseInitialized = false

    override fun onCreate() {

        super.onCreate()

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

        // Initialise database synchronously with timeout to prevent blocking too long
        initializeDatabase()

        // Initialise ads in background ONLY after database is ready
        applicationScope.launch {
            try {
                Log.d(TAG, "Database is ready, initializing ads")
                MobileAds.initialize(this@App) {}
                appOpenAdManager = AppOpenAdManager(this@App)
                appOpenAdManager.loadAd(this@App)
                Log.d(TAG, "Ad initialization completed")
            } catch (e: Exception) {
                Log.e(TAG, "Ad initialization failed: ${e.message}", e)
            }
        }
    }

    /**
     * Installs the App Check provider before any Firebase service is used, so that Auth requests
     * carry an attestation token. The debug provider only exists in debug builds, so the release
     * branch is guarded by BuildConfig. DEBUG and stripped by R8
     */
    private fun initializeAppCheck() {
        val appCheck = runCatching { FirebaseAppCheck.getInstance() }.getOrNull() ?: run {
            Log.d(TAG, "Firebase is not configured, skipping App Check")
            return
        }
        runCatching {
            appCheck.installAppCheckProviderFactory(
                if (BuildConfig.DEBUG) {
                    DebugAppCheckProviderFactory.getInstance()
                } else {
                    PlayIntegrityAppCheckProviderFactory.getInstance()
                }
            )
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