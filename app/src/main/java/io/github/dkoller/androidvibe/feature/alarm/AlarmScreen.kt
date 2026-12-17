package io.github.dkoller.androidvibe.feature.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.dkoller.androidvibe.MainActivity
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.openSettings
import io.github.dkoller.androidvibe.lab.rememberLive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun alarmIntent(context: Context, label: String) = PendingIntent.getBroadcast(
    context, 7,
    Intent(context, AlarmReceiver::class.java).putExtra(AlarmReceiver.EXTRA_LABEL, label),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)

private val notificationPermission =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) listOf(Manifest.permission.POST_NOTIFICATIONS) else emptyList()

/**
 * The "Next alarm" value. Android's next alarm also counts this lab's own timer (set with setAlarmClock),
 * so it is labelled when the lab set it.
 */
fun nextAlarmText(time: String, setByPackage: String?, ownPackage: String): String =
    if (setByPackage == ownPackage) "$time (this lab's timer)" else time

@Composable
fun AlarmScreen() = RequirePermissions(notificationPermission, "Alarms ring through a notification, which needs your permission.") {
    AlarmContent()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmContent() {
    val context = LocalContext.current
    val alarms = context.getSystemService(AlarmManager::class.java)
    var version by remember { mutableIntStateOf(0) }
    val canExact = rememberLive { Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms() }
    val pending = remember(version) { AlarmStore.get(context) }
    val nextSystem = rememberLive { alarms.nextAlarmClock?.let { it.triggerTime to it.showIntent?.creatorPackage } }
    val fmt = remember { SimpleDateFormat("EEE HH:mm:ss", Locale.getDefault()) }

    fun schedule(minutes: Int, label: String) {
        val at = System.currentTimeMillis() + minutes * 60_000L
        val show = PendingIntent.getActivity(context, 8, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        // Alarm-clock alarms ring exactly, even in battery-saving idle, and show in the status bar.
        alarms.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), alarmIntent(context, label))
        AlarmStore.set(context, at, label)
        version++
    }

    ScreenColumn {
        SectionTitle("In-app timer")
        Note("Rings even if you close the app or lock the phone.")
        if (!canExact) {
            Note("Android needs \"Alarms & reminders\" allowed for exact timing.")
            OutlinedButton(onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) context.openSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            }) { Text("Allow alarms") }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 5, 15).forEach { m -> OutlinedButton(onClick = { schedule(m, "$m-minute timer") }) { Text("$m min") } }
            }
        }
        if (pending != null) {
            ValueRow("Rings at", fmt.format(Date(pending.first)))
            OutlinedButton(onClick = {
                alarms.cancel(alarmIntent(context, pending.second)); AlarmStore.clear(context); version++
            }) { Text("Cancel") }
        }
        SectionTitle("Phone's Clock app")
        nextSystem?.let { (at, setBy) -> ValueRow("Next alarm", nextAlarmText(fmt.format(Date(at)), setBy, context.packageName)) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                context.openSettings(Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, 120).putExtra(AlarmClock.EXTRA_MESSAGE, "AndroidVibe").putExtra(AlarmClock.EXTRA_SKIP_UI, false))
            }) { Text("2-min timer in Clock") }
            OutlinedButton(onClick = { context.openSettings(Intent(AlarmClock.ACTION_SHOW_ALARMS)) }) { Text("Open alarms") }
        }
    }
}
