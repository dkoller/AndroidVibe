package io.github.dkoller.androidvibe.feature.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.dkoller.androidvibe.MainActivity
import io.github.dkoller.androidvibe.R
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.openSettings
import io.github.dkoller.androidvibe.lab.rememberLive

private const val CHANNEL = "lab"

private val permissions =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) listOf(Manifest.permission.POST_NOTIFICATIONS) else emptyList()

@Composable
fun NotifyScreen() {
    RequirePermissions(permissions, "Notifications need your permission to appear.") { NotifyContent() }
}

@SuppressLint("MissingPermission") // RequirePermissions
private fun send(context: Context, number: Int) {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(NotificationChannel(CHANNEL, "Lab tests", NotificationManager.IMPORTANCE_DEFAULT))
    val open = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle("AndroidVibe")
        .setContentText("Test notification #$number")
        .setContentIntent(open)
        .setAutoCancel(true)
        .build()
    NotificationManagerCompat.from(context).notify(number, notification)
}

@Composable
private fun NotifyContent() {
    val context = LocalContext.current
    var sent by remember { mutableIntStateOf(0) }
    val enabled = rememberLive { NotificationManagerCompat.from(context).areNotificationsEnabled() }

    ScreenColumn {
        if (!enabled) {
            Note("Notifications for this app are switched off in the phone's settings.")
            OutlinedButton(onClick = {
                context.openSettings(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
            }) { Text("Open notification settings") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { sent += 1; send(context, sent) }) { Text("Send now") }
            OutlinedButton(onClick = {
                sent += 1
                val n = sent
                val app = context.applicationContext
                Handler(Looper.getMainLooper()).postDelayed({ send(app, n) }, 5_000)
            }) { Text("Send in 5 s") }
        }
        Note("\"Send in 5 s\" lets you lock the phone or switch apps first. Tapping the notification opens the app.")
        Note("Sent: $sent")
    }
}
