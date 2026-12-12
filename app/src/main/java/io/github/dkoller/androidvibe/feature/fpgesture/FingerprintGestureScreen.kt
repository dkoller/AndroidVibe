package io.github.dkoller.androidvibe.feature.fpgesture

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.openSettings
import io.github.dkoller.androidvibe.lab.rememberLive

@Composable
fun FingerprintGestureScreen() {
    val context = LocalContext.current
    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)) {
        ScreenColumn { Note("This phone has no fingerprint sensor.") }
        return
    }
    val component = ComponentName(context, FingerprintGestureService::class.java).flattenToString()
    val enabled = rememberLive {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?.split(':')?.any { it.equals(component, ignoreCase = true) } == true
    }
    val state by FingerprintGestures.state.collectAsState()
    LifecycleStartEffect(Unit) {
        FingerprintGestures.wanted.value = true
        onStopOrDispose { FingerprintGestures.wanted.value = false }
    }

    ScreenColumn {
        if (!enabled) {
            Note(
                "Android only gives swipes on the fingerprint sensor to an accessibility service. " +
                    "Turn on \"AndroidVibe fingerprint gestures\" in the accessibility settings. " +
                    "It listens only for swipes and reads nothing on screen. Turn it off again any time."
            )
            OutlinedButton(onClick = { context.openSettings(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) {
                Text("Open accessibility settings")
            }
            Note(
                "If the switch is greyed out (\"Restricted setting\"): Android 13+ blocks this for apps installed from a download. " +
                    "Open App info, tap ⋮ (top right), choose \"Allow restricted settings\", then try again."
            )
            OutlinedButton(onClick = {
                context.openSettings(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
            }) { Text("Open App info") }
        } else {
            ValueRow("Service", if (state.connected) "running" else "starting…")
            ValueRow("Gestures", if (state.available) "available" else "not available on this sensor")
            Note("Swipe up, down, left or right across the fingerprint sensor (without unlocking).")
            Text(state.last ?: "—", style = MaterialTheme.typography.headlineMedium)
            ValueRow("Count", state.count.toString())
            Note("Many phones (e.g. with an in-display sensor) don't support these gestures.")
            Note("Swipes are only taken over while this screen is open. When you're done, you can turn the service off again in the accessibility settings.")
        }
    }
}
