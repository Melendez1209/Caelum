package com.melendez.caelum.util.biometric

/**
 * Pure decisions behind the privacy gate, kept free of Android types so they can be unit tested.
 */
object AppLockPolicy {

    /** Whether a sensitive screen must show the verification prompt. */
    fun shouldGate(biometricLockEnabled: Boolean, unlocked: Boolean): Boolean =
        biometricLockEnabled && !unlocked

    /** Whether one of the selectable screens must show the verification prompt. */
    fun shouldGateScreen(
        biometricLockEnabled: Boolean,
        protectedScreens: Set<String>,
        screen: String,
        unlocked: Boolean
    ): Boolean = biometricLockEnabled && screen in protectedScreens && !unlocked

    /** Whether sharing marks requires a verification step first. */
    fun shouldVerifyOnShare(biometricLockEnabled: Boolean, shareAuthRequired: Boolean): Boolean =
        shareAuthRequired && biometricLockEnabled
}
