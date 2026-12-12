package io.github.dkoller.androidvibe.feature.widget

fun widgetText(batteryPercent: Int?, hour: Int, minute: Int): String =
    "🔋 ${batteryPercent?.let { "$it %" } ?: "?"} · ${"%02d:%02d".format(hour, minute)}"
