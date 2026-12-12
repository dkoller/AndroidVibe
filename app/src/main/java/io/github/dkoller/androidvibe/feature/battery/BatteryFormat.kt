package io.github.dkoller.androidvibe.feature.battery

import java.util.Locale

/** Text for BatteryManager.EXTRA_STATUS values. */
fun batteryStatusText(status: Int): String = when (status) {
    2 -> "charging"
    3 -> "discharging"
    4 -> "not charging"
    5 -> "full"
    else -> "unknown"
}

/** BatteryManager.EXTRA_TEMPERATURE is in tenths of a degree Celsius. */
fun temperatureCelsius(tenths: Int): String = String.format(Locale.ROOT, "%.1f °C", tenths / 10.0)
