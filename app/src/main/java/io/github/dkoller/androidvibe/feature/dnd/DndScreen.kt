package io.github.dkoller.androidvibe.feature.dnd

import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.openSettings
import io.github.dkoller.androidvibe.lab.rememberLive

private fun filterName(f: Int) = when (f) {
    NotificationManager.INTERRUPTION_FILTER_ALL -> "off (everything allowed)"
    NotificationManager.INTERRUPTION_FILTER_PRIORITY -> "on (priority only)"
    NotificationManager.INTERRUPTION_FILTER_ALARMS -> "on (alarms only)"
    NotificationManager.INTERRUPTION_FILTER_NONE -> "on (total silence)"
    else -> "unknown"
}

/**
 * On Android 15+ an app targeting it gets its own Do not disturb mode: the buttons switch only that mode, and "Off"
 * ends only what AndroidVibe turned on. Null on older Android, where they switch the phone's Do not disturb.
 * Assumes targetSdk 35 or higher (the change applies only to apps targeting Android 15).
 */
fun dndScopeNote(sdkInt: Int): String? = if (sdkInt >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
    "On Android 15 and later these buttons switch AndroidVibe's own Do not disturb mode. \"Off\" only ends what " +
        "AndroidVibe turned on: Do not disturb that you or another app turned on stays on, and the Do not disturb line at the top keeps " +
        "showing it. Turn that off in Quick Settings."
} else null

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DndScreen() {
    val context = LocalContext.current
    val nm = context.getSystemService(NotificationManager::class.java)
    val filter = rememberLive { nm.currentInterruptionFilter }
    val allowed = rememberLive { nm.isNotificationPolicyAccessGranted }
    ScreenColumn {
        ValueRow("Do not disturb", filterName(filter))
        if (!allowed) {
            Note("Changing Do not disturb needs special access. Turn on AndroidVibe in the list that opens, then come back.")
            OutlinedButton(onClick = { context.openSettings(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }) { Text("Allow access") }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL) }) { Text("Off") }
                OutlinedButton(onClick = { nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY) }) { Text("Priority") }
                OutlinedButton(onClick = { nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS) }) { Text("Alarms only") }
            }
            dndScopeNote(Build.VERSION.SDK_INT)?.let { Note(it) }
            Note("Remember to switch it back off.")
        }
    }
}
