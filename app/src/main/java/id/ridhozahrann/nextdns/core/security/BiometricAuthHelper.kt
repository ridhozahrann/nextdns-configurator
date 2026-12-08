package id.ridhozahrann.nextdns.core.security

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi

enum class BiometricAvailability {
    AVAILABLE,
    NOT_ENROLLED,
    UNAVAILABLE,
}

sealed interface BiometricAuthOutcome {
    data object Success : BiometricAuthOutcome
    data object Cancelled : BiometricAuthOutcome
    data class Error(val message: String) : BiometricAuthOutcome
}

class BiometricAuthHelper(
    private val activity: ComponentActivity,
) {
    private var pendingCallback: ((BiometricAuthOutcome) -> Unit)? = null
    private var activeCancellation: CancellationSignal? = null

    var isPromptInFlight: Boolean = false
        private set

    private val credentialLauncher: ActivityResultLauncher<Intent> =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val outcome = if (result.resultCode == Activity.RESULT_OK) {
                BiometricAuthOutcome.Success
            } else {
                BiometricAuthOutcome.Cancelled
            }
            finishWithOutcome(outcome)
        }

    fun checkAvailability(): BiometricAvailability {
        val keyguard = activity.getSystemService(KeyguardManager::class.java)
        val deviceSecure = keyguard?.isDeviceSecure == true

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return checkAvailabilityR(deviceSecure)
        }
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            return checkAvailabilityQ(deviceSecure)
        }
        return if (deviceSecure) BiometricAvailability.AVAILABLE else BiometricAvailability.NOT_ENROLLED
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun checkAvailabilityR(deviceSecure: Boolean): BiometricAvailability {
        val bm = activity.getSystemService(BiometricManager::class.java)
        val result = bm?.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL,
        )
        return when (result) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NOT_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED ->
                if (deviceSecure) BiometricAvailability.AVAILABLE else BiometricAvailability.NOT_ENROLLED
            else -> if (deviceSecure) BiometricAvailability.AVAILABLE else BiometricAvailability.UNAVAILABLE
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun checkAvailabilityQ(deviceSecure: Boolean): BiometricAvailability {
        val bm = activity.getSystemService(BiometricManager::class.java)
        @Suppress("DEPRECATION")
        val canAuth = bm?.canAuthenticate()
        if (canAuth == BiometricManager.BIOMETRIC_SUCCESS || deviceSecure) {
            return BiometricAvailability.AVAILABLE
        }
        return if (canAuth == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) {
            BiometricAvailability.NOT_ENROLLED
        } else {
            BiometricAvailability.UNAVAILABLE
        }
    }

    fun authenticate(
        title: String,
        subtitle: String,
        fallbackButtonLabel: String,
        onResult: (BiometricAuthOutcome) -> Unit,
    ) {
        if (isPromptInFlight) return

        val availability = checkAvailability()
        if (availability != BiometricAvailability.AVAILABLE) {
            onResult(BiometricAuthOutcome.Error(""))
            return
        }

        isPromptInFlight = true
        pendingCallback = onResult

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            launchBiometricPrompt28Plus(
                title = title,
                subtitle = subtitle,
                fallbackButtonLabel = fallbackButtonLabel,
            )
        } else {
            launchDeviceCredential(title = title, subtitle = subtitle)
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun launchBiometricPrompt28Plus(
        title: String,
        subtitle: String,
        fallbackButtonLabel: String,
    ) {
        val builder = BiometricPrompt.Builder(activity)
            .setTitle(title)
            .setSubtitle(subtitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            )
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        } else {
            builder.setNegativeButton(fallbackButtonLabel, activity.mainExecutor) { _, _ ->
                launchDeviceCredential(title = title, subtitle = subtitle)
            }
        }

        val prompt = builder.build()
        val cancellation = CancellationSignal()
        activeCancellation = cancellation

        prompt.authenticate(
            cancellation,
            activity.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    finishWithOutcome(BiometricAuthOutcome.Success)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    val isNoBiometricHardwareOrEnrollment =
                        errorCode == BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS ||
                            errorCode == BiometricPrompt.BIOMETRIC_ERROR_HW_NOT_PRESENT ||
                            errorCode == BiometricPrompt.BIOMETRIC_ERROR_HW_UNAVAILABLE
                    if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P && isNoBiometricHardwareOrEnrollment) {
                        launchDeviceCredential(title = title, subtitle = subtitle)
                        return
                    }

                    val isCancelCode = errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED ||
                        errorCode == BIOMETRIC_ERROR_NEGATIVE_BUTTON_CODE
                    if (isCancelCode) {
                        finishWithOutcome(BiometricAuthOutcome.Cancelled)
                    } else {
                        finishWithOutcome(BiometricAuthOutcome.Error(errString?.toString().orEmpty()))
                    }
                }
            },
        )
    }

    private fun launchDeviceCredential(
        title: String,
        subtitle: String,
    ) {
        val keyguard = activity.getSystemService(KeyguardManager::class.java)
        @Suppress("DEPRECATION")
        val intent = keyguard?.createConfirmDeviceCredentialIntent(title, subtitle)
        if (intent == null) {
            finishWithOutcome(BiometricAuthOutcome.Error(""))
            return
        }
        runCatching { credentialLauncher.launch(intent) }
            .onFailure { finishWithOutcome(BiometricAuthOutcome.Error(it.localizedMessage.orEmpty())) }
    }

    private fun finishWithOutcome(outcome: BiometricAuthOutcome) {
        activeCancellation = null
        val cb = pendingCallback
        pendingCallback = null
        isPromptInFlight = false
        cb?.invoke(outcome)
    }

    fun cancelPending() {
        runCatching { activeCancellation?.cancel() }
        activeCancellation = null
        pendingCallback = null
        isPromptInFlight = false
    }

    companion object {
        private const val BIOMETRIC_ERROR_NEGATIVE_BUTTON_CODE = 13

        fun openSecuritySettings(context: Context) {
            val enrollIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                    putExtra(
                        Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                    )
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                null
            }

            if (enrollIntent != null && runCatching { context.startActivity(enrollIntent) }.isSuccess) {
                return
            }

            val securityIntent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(securityIntent) }.isSuccess) {
                return
            }

            val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }
}
