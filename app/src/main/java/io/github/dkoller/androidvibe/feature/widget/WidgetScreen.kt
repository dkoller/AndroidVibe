package io.github.dkoller.androidvibe.feature.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.rememberLive

@Composable
fun WidgetScreen() {
    val context = LocalContext.current
    val manager = AppWidgetManager.getInstance(context)
    val component = ComponentName(context, LabWidget::class.java)
    val placed = rememberLive { manager.getAppWidgetIds(component).size }
    ScreenColumn {
        Note("A small home-screen widget with battery level and time. Tap its text to refresh; tap \"AndroidVibe\" to open the lab. Android refreshes it by itself every 30 minutes.")
        ValueRow("On home screen", placed.toString())
        if (manager.isRequestPinAppWidgetSupported) {
            Button(onClick = { manager.requestPinAppWidget(component, null, null) }) { Text("Add to home screen") }
        } else {
            Note("Long-press your home screen → Widgets → AndroidVibe.")
        }
        Button(onClick = { LabWidget.refreshAll(context) }) { Text("Refresh widgets now") }
    }
}
