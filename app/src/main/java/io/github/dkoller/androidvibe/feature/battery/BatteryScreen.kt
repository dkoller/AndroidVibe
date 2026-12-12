package io.github.dkoller.androidvibe.feature.battery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.ValueRow
import kotlinx.coroutines.delay

private fun pluggedText(plugged: Int) = when (plugged) {
    BatteryManager.BATTERY_PLUGGED_AC -> "charger"
    BatteryManager.BATTERY_PLUGGED_USB -> "USB"
    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "wireless"
    8 -> "dock" // BATTERY_PLUGGED_DOCK (API 33)
    else -> "not plugged in"
}

private fun healthText(health: Int) = when (health) {
    BatteryManager.BATTERY_HEALTH_GOOD -> "good"
    BatteryManager.BATTERY_HEALTH_OVERHEAT -> "overheating"
    BatteryManager.BATTERY_HEALTH_DEAD -> "dead"
    BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "over voltage"
    BatteryManager.BATTERY_HEALTH_COLD -> "cold"
    else -> "unknown"
}

@Composable
fun BatteryScreen() {
    val context = LocalContext.current
    var battery by remember { mutableStateOf<Intent?>(null) }
    var currentMa by remember { mutableStateOf<Int?>(null) }
    val manager = remember { context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager }
    val power = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }

    LifecycleStartEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) { battery = intent }
        }
        // Sticky broadcast: returns the current state right away.
        battery = ContextCompat.registerReceiver(
            context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onStopOrDispose { context.unregisterReceiver(receiver) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            val microAmps = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            currentMa = if (microAmps == Int.MIN_VALUE) null else microAmps / 1000
            delay(2_000)
        }
    }

    val b = battery
    ScreenColumn {
        if (b == null) {
            ValueRow("Battery", "reading…")
        } else {
            val level = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val percent = level * 100 / scale
            ValueRow("Level", "$percent %")
            LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
            ValueRow("Status", batteryStatusText(b.getIntExtra(BatteryManager.EXTRA_STATUS, -1)))
            ValueRow("Power source", pluggedText(b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)))
            ValueRow("Temperature", temperatureCelsius(b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)))
            ValueRow("Voltage", "${b.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)} mV")
            ValueRow("Health", healthText(b.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)))
            ValueRow("Technology", b.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "unknown")
        }
        ValueRow("Current", currentMa?.let { "$it mA" } ?: "not reported")
        ValueRow("Battery saver", if (power.isPowerSaveMode) "on" else "off")
    }
}
