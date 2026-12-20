package com.notispool.app.security

import android.app.KeyguardManager
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class LockAvailability {
    READY,
    NO_DEVICE_LOCK,
    UNAVAILABLE
}

object BiometricGate {

    fun checkAvailability(activity: FragmentActivity): LockAvailability {
        val manager = BiometricManager.from(activity)
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            manager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        }
        return when (result) {
            BiometricManager.BIOMETRIC_SUCCESS -> LockAvailability.READY
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED,
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                    val km = activity.getSystemService(KeyguardManager::class.java)
                    if (km?.isDeviceSecure == true) LockAvailability.UNAVAILABLE
                    else LockAvailability.NO_DEVICE_LOCK
                } else {
                    LockAvailability.NO_DEVICE_LOCK
                }
            }
            else -> LockAvailability.UNAVAILABLE
        }
    }

    fun canAuthenticate(activity: FragmentActivity): Boolean =
        checkAvailability(activity) == LockAvailability.READY

    fun authenticate(
        activity: FragmentActivity,
        title: String = "Unlock Notispool",
        subtitle: String = "Verify to view saved notifications",
        onSuccess: () -> Unit,
        onError: (errorCode: Int, message: String) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) return

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                onError(errorCode, errString.toString())
            }
        }

        runCatching {
            val prompt = BiometricPrompt(activity, executor, callback)
            val builder = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                builder.setNegativeButtonText("Cancel")
            }

            prompt.authenticate(builder.build())
        }.onFailure { err ->
            onError(BiometricPrompt.ERROR_UNABLE_TO_PROCESS, err.localizedMessage ?: "Authentication unavailable")
        }
    }
}
