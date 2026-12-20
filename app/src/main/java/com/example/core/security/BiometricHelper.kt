package com.example.core.security

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.example.core.utils.findFragmentActivity

object BiometricHelper {

    private fun allowedAuthenticators(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        }
    }

    fun isBiometricAvailable(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        val status = manager.canAuthenticate(allowedAuthenticators())
        return status == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticate(
        context: Context,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val fragmentActivity = context.findFragmentActivity()
        if (fragmentActivity == null) {
            onError("Biometric authentication requires a FragmentActivity host")
            return
        }

        val authenticators = allowedAuthenticators()
        val manager = BiometricManager.from(fragmentActivity)
        val canAuth = manager.canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            // Fall back to biometric-only prompt with explicit negative button if device credential unavailable
            val bioOnly = BiometricManager.Authenticators.BIOMETRIC_WEAK
            if (manager.canAuthenticate(bioOnly) != BiometricManager.BIOMETRIC_SUCCESS) {
                onError("Biometric authentication unavailable")
                return
            }
            launchPrompt(
                activity = fragmentActivity,
                title = title,
                subtitle = subtitle,
                authenticators = bioOnly,
                negativeButtonText = negativeButtonText,
                onSuccess = onSuccess,
                onError = onError
            )
            return
        }

        launchPrompt(
            activity = fragmentActivity,
            title = title,
            subtitle = subtitle,
            authenticators = authenticators,
            negativeButtonText = null, // Cannot set negativeButtonText when DEVICE_CREDENTIAL is enabled
            onSuccess = onSuccess,
            onError = onError
        )
    }

    private fun launchPrompt(
        activity: androidx.fragment.app.FragmentActivity,
        title: String,
        subtitle: String,
        authenticators: Int,
        negativeButtonText: String?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    onError(errString.toString().ifBlank { "Authentication cancelled" })
                }
            }
        )

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(authenticators)
        if (!negativeButtonText.isNullOrBlank()) {
            builder.setNegativeButtonText(negativeButtonText)
        }
        prompt.authenticate(builder.build())
    }
}
