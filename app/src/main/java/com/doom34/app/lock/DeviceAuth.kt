package com.doom34.app.lock

import android.app.KeyguardManager
import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Thin wrapper around the system lock prompt: the screen-lock PIN, pattern or password, or a fingerprint or face if
 * enrolled. BIOMETRIC_WEAK | DEVICE_CREDENTIAL is the combination supported on every Android version from 8 up.
 */
object DeviceAuth {
    private const val AUTHENTICATORS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    /** True if the device has a screen lock the prompt can use. */
    fun isAvailable(context: Context): Boolean {
        val biometric = BiometricManager.from(context).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS
        val keyguard = context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
        return biometric || keyguard
    }

    /**
     * Shows the prompt. [onError] gets a message for real failures (lockout and similar), but not when the user just
     * cancels. Call only while [activity] is resumed.
     */
    fun authenticate(activity: FragmentActivity, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    val cancelled = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    if (!cancelled) onError(errString.toString())
                }
            },
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock Doom34")
                .setSubtitle("Use your screen lock")
                .setAllowedAuthenticators(AUTHENTICATORS)
                .build()
        )
    }
}
