package io.github.dkoller.androidvibe.feature.auto

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Android Auto entry point. Shows a simple read-only info pane in the car. */
class LabCarAppService : CarAppService() {
    // A sideloaded personal app: accept any Android Auto host (Play-distributed apps restrict this).
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen = LabCarScreen(carContext)
    }
}

private class LabCarScreen(context: CarContext) : Screen(context) {
    override fun onGetTemplate(): Template {
        val battery = carContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val percent = battery?.let { it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) * 100 / it.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1) }
        val time = SimpleDateFormat("HH:mm", Locale.ROOT).format(Date())
        val pane = Pane.Builder()
            .addRow(Row.Builder().setTitle("Hello from AndroidVibe 👋").addText("Your own app on the car screen").build())
            .addRow(Row.Builder().setTitle("Time").addText(time).build())
            .addRow(Row.Builder().setTitle("Phone battery").addText(percent?.let { "$it %" } ?: "unknown").build())
            .addAction(Action.Builder().setTitle("Refresh").setOnClickListener { invalidate() }.build())
            .build()
        @Suppress("DEPRECATION")
        return PaneTemplate.Builder(pane).setTitle("AndroidVibe").setHeaderAction(Action.APP_ICON).build()
    }
}
