package com.melendez.caelum.util.biometric

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockPolicyTest {

    @Test
    fun gateOnlyBlocksWhenTheLockIsEnabledAndNotYetUnlocked() {
        assertTrue(AppLockPolicy.shouldGate(biometricLockEnabled = true, unlocked = false))
        assertFalse(AppLockPolicy.shouldGate(biometricLockEnabled = true, unlocked = true))
        assertFalse(AppLockPolicy.shouldGate(biometricLockEnabled = false, unlocked = false))
        assertFalse(AppLockPolicy.shouldGate(biometricLockEnabled = false, unlocked = true))
    }

    @Test
    fun gateScreenNeedsTheLockTheSelectionAndALockedProcess() {
        val detail = ProtectedScreen.DETAIL
        val protected = setOf(detail)

        assertTrue(
            AppLockPolicy.shouldGateScreen(
                biometricLockEnabled = true,
                protectedScreens = protected,
                screen = detail,
                unlocked = false
            )
        )
        assertFalse(
            AppLockPolicy.shouldGateScreen(
                biometricLockEnabled = true,
                protectedScreens = protected,
                screen = detail,
                unlocked = true
            )
        )
        assertFalse(
            AppLockPolicy.shouldGateScreen(
                biometricLockEnabled = false,
                protectedScreens = protected,
                screen = detail,
                unlocked = false
            )
        )
        assertFalse(
            AppLockPolicy.shouldGateScreen(
                biometricLockEnabled = true,
                protectedScreens = emptySet(),
                screen = detail,
                unlocked = false
            )
        )
    }

    @Test
    fun sharingVerifiesOnlyWhileBothTheLockAndTheShareCheckAreOn() {
        assertTrue(
            AppLockPolicy.shouldVerifyOnShare(
                biometricLockEnabled = true,
                shareAuthRequired = true
            )
        )
        assertFalse(
            AppLockPolicy.shouldVerifyOnShare(
                biometricLockEnabled = true,
                shareAuthRequired = false
            )
        )
        // The share check depends on the biometric lock, so it never fires without it
        assertFalse(
            AppLockPolicy.shouldVerifyOnShare(
                biometricLockEnabled = false,
                shareAuthRequired = true
            )
        )
        assertFalse(
            AppLockPolicy.shouldVerifyOnShare(
                biometricLockEnabled = false,
                shareAuthRequired = false
            )
        )
    }
}
