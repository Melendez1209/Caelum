package com.melendez.caelum.util.biometric

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Process-wide record of whether the user has already passed the biometric gate since launch.
 * Held in memory only: killing the process starts a fresh gate. An unlock expires after
 * [lockTimeoutMs], and [invalidate] clears it as soon as the screen is locked.
 */
object AppLockState {

    /** Timeout used until the stored setting has been read. */
    const val DEFAULT_LOCK_TIMEOUT_MS = 15L * 60L * 1000L

    /** Currently configured timeout, kept in sync with the settings by the activity. */
    @Volatile
    var lockTimeoutMs: Long = DEFAULT_LOCK_TIMEOUT_MS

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
        unlocked && SystemClock.elapsedRealtime() - unlockedAtElapsed <= lockTimeoutMs
}