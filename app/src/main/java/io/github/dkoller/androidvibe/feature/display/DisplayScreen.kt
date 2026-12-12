package io.github.dkoller.androidvibe.feature.display

import android.os.Build
import android.provider.Settings
import android.view.Display
import android.view.WindowManager
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.findActivity
import io.github.dkoller.androidvibe.lab.rememberLive
import java.util.Locale

private fun hdrName(type: Int) = when (type) {
    1 -> "Dolby Vision"
    2 -> "HDR10"
    3 -> "HLG"
    4 -> "HDR10+"
    else -> "type $type"
}

@Composable
fun DisplayScreen() {
    val activity = LocalContext.current.findActivity()
    val display: Display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        activity.display!!
    } else {
        @Suppress("DEPRECATION")
        activity.windowManager.defaultDisplay
    }
    val metrics = activity.resources.displayMetrics
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val cutout = WindowInsets.displayCutout
    val systemBrightness = rememberLive {
        runCatching { Settings.System.getInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS) }.getOrNull()
    }
    val auto = rememberLive {
        runCatching {
            Settings.System.getInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE) ==
                Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        }.getOrDefault(false)
    }
    var override by remember { mutableStateOf<Float?>(null) }
    DisposableEffect(override) {
        val params = activity.window.attributes
        params.screenBrightness = override ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        activity.window.attributes = params
        onDispose {
            val p = activity.window.attributes
            p.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE // give control back to the phone
            activity.window.attributes = p
        }
    }

    ScreenColumn {
        SectionTitle("Size")
        ValueRow("Pixels", "${metrics.widthPixels} × ${metrics.heightPixels}")
        ValueRow("Density", "${metrics.densityDpi} dpi (×${String.format(Locale.ROOT, "%.2f", metrics.density)})")
        ValueRow("In dp", "${(metrics.widthPixels / metrics.density).toInt()} × ${(metrics.heightPixels / metrics.density).toInt()}")
        SectionTitle("Refresh rate")
        ValueRow("Now", String.format(Locale.ROOT, "%.0f Hz", display.refreshRate))
        ValueRow("Supported", display.supportedModes.map { it.refreshRate.toInt() }.distinct().sorted().joinToString(", ") { "$it Hz" })
        SectionTitle("Colour")
        ValueRow("HDR", display.hdrCapabilities?.supportedHdrTypes?.takeIf { it.isNotEmpty() }?.joinToString(", ") { hdrName(it) } ?: "no")
        ValueRow("Wide colour", if (display.isWideColorGamut) "yes" else "no")
        SectionTitle("Cutout (camera hole/notch)")
        ValueRow(
            "Insets",
            "top ${cutout.getTop(density)} · left ${cutout.getLeft(density, direction)} · right ${cutout.getRight(density, direction)} px",
        )
        SectionTitle("Brightness")
        ValueRow("Phone setting", systemBrightness?.let { "$it of 255" } ?: "unknown")
        ValueRow("Automatic", if (auto) "on" else "off")
        Note("The slider changes brightness only while this screen is open.")
        Slider(value = override ?: 0.5f, onValueChange = { override = it.coerceIn(0.01f, 1f) })
        OutlinedButton(onClick = { override = null }) { Text("Use phone brightness") }
    }
}
