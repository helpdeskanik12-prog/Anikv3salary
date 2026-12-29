package com.anik.grade3.feature.punch

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Wraps AndroidX BiometricPrompt using BIOMETRIC_STRONG with device PIN/pattern/password fallback.
 * Strictly receives only success/failure callbacks — never reads or stores fingerprints.
 */
object BiometricPunchHelper {

    private const val ALLOWED_AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun findFragmentActivity(context: Context): FragmentActivity? {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is FragmentActivity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    fun authenticate(
        activity: FragmentActivity,
        isCheckOut: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val manager = BiometricManager.from(activity)
        val canAuth = manager.canAuthenticate(ALLOWED_AUTHENTICATORS)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            onError("এই ফোনে ফিঙ্গারপ্রিন্ট বা স্ক্রিন লক (PIN) সেট করা নেই।")
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_CANCELED
                    ) {
                        onError(errString.toString())
                    }
                }

                override fun onAuthenticationFailed() {
                    // System keeps prompt open for retry; no noisy error needed.
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(if (isCheckOut) "আউট পাঞ্চ নিশ্চিত করুন" else "ইন পাঞ্চ নিশ্চিত করুন")
            .setSubtitle("এটি আপনার ব্যক্তিগত রেকর্ড, ফ্যাক্টরির অফিসিয়াল হাজিরা নয়")
            .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
            .build()

        prompt.authenticate(info)
    }
}
