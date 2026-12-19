package io.github.dkoller.androidvibe.feature.biometric

import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.findActivity

// Android 11+ allows "fingerprint/face OR screen lock" in one prompt; older versions need a Cancel button.
private val allowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) BIOMETRIC_WEAK or DEVICE_CREDENTIAL else BIOMETRIC_WEAK

private fun statusText(code: Int) = when (code) {
    BiometricManager.BIOMETRIC_SUCCESS -> "ready"
    BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "no fingerprint, face or screen lock set up"
    BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "no fingerprint or face sensor"
    BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> "sensor temporarily unavailable"
    BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> "security update required"
    else -> "not available (code $code)"
}

@Composable
fun BiometricScreen() {
    val activity = LocalContext.current.findActivity() as FragmentActivity
    var status by remember { mutableIntStateOf(BiometricManager.from(activity).canAuthenticate(allowed)) }
    var result by rememberSaveable { mutableStateOf<String?>(null) }
    // Back from settings (e.g. after adding a fingerprint): read the status again.
    LifecycleResumeEffect(activity) {
        status = BiometricManager.from(activity).canAuthenticate(allowed)
        onPauseOrDispose { }
    }
    // Created with the screen, not on tap: after rotation the new prompt object picks up the
    // still-open prompt, so its result reaches this screen.
    val prompt = remember(activity) {
        BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(r: BiometricPrompt.AuthenticationResult) {
                    result = when (r.authenticationType) {
                        BiometricPrompt.AUTHENTICATION_RESULT_TYPE_BIOMETRIC -> "✅ It's you (fingerprint/face)"
                        BiometricPrompt.AUTHENTICATION_RESULT_TYPE_DEVICE_CREDENTIAL -> "✅ It's you (screen lock)"
                        else -> "✅ It's you"
                    }
                }
                override fun onAuthenticationError(code: Int, message: CharSequence) {
                    result = "Stopped: $message"
                }
                override fun onAuthenticationFailed() {
                    result = "Not recognized, try again"
                }
            },
        )
    }

    ScreenColumn {
        ValueRow("Status", statusText(status))
        Button(onClick = {
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle("AndroidVibe")
                .setSubtitle("Confirm it's you")
                .setAllowedAuthenticators(allowed)
                .apply { if (allowed and DEVICE_CREDENTIAL == 0) setNegativeButtonText("Cancel") }
                .build()
            prompt.authenticate(info)
        }) { Text("Confirm it's you") }
        result?.let { Note(it) }
    }
}
