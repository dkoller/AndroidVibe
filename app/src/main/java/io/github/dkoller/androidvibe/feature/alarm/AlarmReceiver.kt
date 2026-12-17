package io.github.dkoller.androidvibe.feature.alarm

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.dkoller.androidvibe.MainActivity
import io.github.dkoller.androidvibe.R
import io.github.dkoller.androidvibe.lab.LabNavigation

private const val CHANNEL = "lab_alarm"

/** Rings (alarm sound + vibration via the notification channel) when an in-app alarm or timer is due. */
class AlarmReceiver : BroadcastReceiver() {
    @SuppressLint("MissingPermission") // posting is skipped by the system if notifications are off
    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Lab alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(),
                )
                enableVibration(true)
            }
        )
        val open = PendingIntent.getActivity(
            context, 2,
            Intent(context, MainActivity::class.java).putExtra(LabNavigation.EXTRA_OPEN, "alarm")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val label = intent.getStringExtra(EXTRA_LABEL) ?: "Alarm"
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("⏰ $label")
            .setContentText("From the AndroidVibe lab")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(42, n) }
        AlarmStore.clear(context)
    }

    companion object { const val EXTRA_LABEL = "label" }
}

/** The timer's broadcast; with FLAG_NO_CREATE it is null once Android has dropped the alarm. */
fun timerIntent(context: Context, flags: Int, label: String = ""): PendingIntent? = PendingIntent.getBroadcast(
    context, 7,
    Intent(context, AlarmReceiver::class.java).putExtra(AlarmReceiver.EXTRA_LABEL, label),
    PendingIntent.FLAG_IMMUTABLE or flags,
)

/**
 * The stored timer, if it will still ring. Android drops an app's alarms on reboot (and force stop),
 * so a timer that is no longer scheduled must not be shown.
 */
fun pendingTimer(at: Long, label: String, now: Long, stillScheduled: Boolean): Pair<Long, String>? =
    if (at > now && stillScheduled) at to label else null

/** Remembers the one pending in-app alarm so the screen can show and cancel it. */
object AlarmStore {
    private fun prefs(c: Context) = c.getSharedPreferences("alarm", Context.MODE_PRIVATE)
    fun get(c: Context): Pair<Long, String>? = pendingTimer(
        prefs(c).getLong("at", 0), prefs(c).getString("label", "") ?: "", System.currentTimeMillis(),
        stillScheduled = timerIntent(c, PendingIntent.FLAG_NO_CREATE) != null,
    )
    fun set(c: Context, at: Long, label: String) = prefs(c).edit().putLong("at", at).putString("label", label).apply()
    fun clear(c: Context) = prefs(c).edit().clear().apply()
}
