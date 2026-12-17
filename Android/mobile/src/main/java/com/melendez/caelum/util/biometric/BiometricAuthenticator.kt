package com.melendez.caelum.util.biometric

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/** Availability of the system biometric prompt on this device. */
enum class BiometricStatus {
    AVAILABLE,
    NO_HARDWARE,
    NONE_ENROLLED,
    UNSUPPORTED
}

/**
 * Wraps the AndroidX BiometricPrompt so Compose screens and settings can ask for fingerprint,
 * face or device-credential (PIN, pattern, password) verification without touching the prompt
 * API directly.
 */
object BiometricAuthenticator {

    private const val AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL

    /**
     * Checks whether the device can verify the user right now. [BiometricStatus.NONE_ENROLLED]
     * means the hardware works but nothing is enrolled yet.
     */
    fun checkAvailability(activity: FragmentActivity): BiometricStatus {
        return when (BiometricManager.from(activity).canAuthenticate(AUTHENTICATORS)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricStatus.NO_HARDWARE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NONE_ENROLLED
            else -> BiometricStatus.UNSUPPORTED
        }
    }

    /**
     * Shows the system verification dialogue. [onSuccess] runs when the user passes; [onCancelled]
     * runs when the dialogue is dismissed or verification fails.
     *
     * The BIOMETRIC_WEAK + DEVICE_CREDENTIAL combination has no negative button by design, so
     * cancelling happens through the system UI's own affordance.
     */
    fun authenticate(
        activity: FragmentActivity,
        title: CharSequence,
        subtitle: CharSequence,
        onSuccess: () -> Unit,
        onCancelled: () -> Unit,
    ) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult
                ) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onCancelled()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(AUTHENTICATORS)
            .build()
        prompt.authenticate(info)
    }
}
