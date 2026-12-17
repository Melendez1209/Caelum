package com.melendez.caelum.util.biometric

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Process-wide record of whether the user has already passed the biometric gate since launch.
 * Held in memory only: killing the process starts a fresh gate. An unlock expires after
 * [LOCK_TIMEOUT_MS], and [invalidate] clears it as soon as the screen is locked.
 */
object AppLockState {

    /** How long an unlock survives while the app stays in the background. */
    const val LOCK_TIMEOUT_MS = 15L * 60L * 1000L

    var unlocked by mutableStateOf(false)
        private set

    private var unlockedAtElapsed = 0L

    /** Records a successful verification. */
    fun markUnlocked() {
        unlockedAtElapsed = SystemClock.elapsedRealtime()
        unlocked = true
    }

    /** Drops the unlock state, so the next protected screen asks again. */
    fun invalidate() {
        unlocked = false
    }

    /** Whether the current unlock is still valid, including its age. */
    fun isUnlocked(): Boolean =
        unlocked && SystemClock.elapsedRealtime() - unlockedAtElapsed <= LOCK_TIMEOUT_MS
}