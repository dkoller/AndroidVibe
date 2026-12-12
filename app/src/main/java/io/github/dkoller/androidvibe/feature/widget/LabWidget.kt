package io.github.dkoller.androidvibe.feature.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.widget.RemoteViews
import io.github.dkoller.androidvibe.MainActivity
import io.github.dkoller.androidvibe.R
import io.github.dkoller.androidvibe.lab.LabNavigation
import java.util.Calendar

/** Home-screen widget: battery and time. Tap the text to refresh, tap the title to open the lab. */
class LabWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, views(context)) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) refreshAll(context)
    }

    companion object {
        const val ACTION_REFRESH = "io.github.dkoller.androidvibe.WIDGET_REFRESH"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, LabWidget::class.java))
            ids.forEach { manager.updateAppWidget(it, views(context)) }
        }

        private fun views(context: Context): RemoteViews {
            val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val percent = battery?.let {
                val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (level < 0 || scale <= 0) null else level * 100 / scale
            }
            val now = Calendar.getInstance()
            val refresh = PendingIntent.getBroadcast(
                context, 0,
                Intent(context, LabWidget::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val open = PendingIntent.getActivity(
                context, 1,
                Intent(context, MainActivity::class.java).putExtra(LabNavigation.EXTRA_OPEN, "widget")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return RemoteViews(context.packageName, R.layout.widget_lab).apply {
                setTextViewText(R.id.widget_text, widgetText(percent, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE)))
                setOnClickPendingIntent(R.id.widget_text, refresh)
                setOnClickPendingIntent(R.id.widget_title, open)
            }
        }
    }
}
