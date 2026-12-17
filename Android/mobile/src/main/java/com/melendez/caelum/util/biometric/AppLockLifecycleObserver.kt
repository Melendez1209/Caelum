package com.melendez.caelum.util.biometric

import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

/**
 * Clears the unlock state after a long pause in the background, so returning to the app asks for
 * verification again. Lock screen handling lives in the Application, which reacts to
 * ACTION_SCREEN_OFF.
 */
class AppLockLifecycleObserver : DefaultLifecycleObserver {

    private var backgroundedAtElapsed = Long.MAX_VALUE

    override fun onStop(owner: LifecycleOwner) {
        backgroundedAtElapsed = SystemClock.elapsedRealtime()
    }

    override fun onStart(owner: LifecycleOwner) {
        val pausedTooLong =
            backgroundedAtElapsed != Long.MAX_VALUE && SystemClock.elapsedRealtime() - backgroundedAtElapsed > AppLockState.LOCK_TIMEOUT_MS
        if (pausedTooLong) {
            AppLockState.invalidate()
        }
        backgroundedAtElapsed = Long.MAX_VALUE
    }
}