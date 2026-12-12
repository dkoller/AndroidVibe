package io.github.dkoller.androidvibe.feature.fpgesture

import androidx.compose.runtime.Composable
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn

/**
 * Fingerprint swipes are only delivered to an accessibility service. Google Play Protect blocks
 * installing downloaded apps that contain one (anti-fraud rule), so AndroidVibe no longer has it.
 */
@Composable
fun FingerprintGestureScreen() {
    ScreenColumn {
        Note("Android only hands swipes on the fingerprint sensor to an \"accessibility service\".")
        Note("Google Play Protect blocks installing any downloaded app that contains such a service, because fraud apps misuse them. So AndroidVibe doesn't include one, and this feature can't be tried here.")
        Note("It would work if the app came from the Play Store or was installed from a computer with Android Studio.")
    }
}
