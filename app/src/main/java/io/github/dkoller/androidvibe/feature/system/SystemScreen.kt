package io.github.dkoller.androidvibe.feature.system

import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.text.format.DateFormat
import android.view.accessibility.AccessibilityManager
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import io.github.dkoller.androidvibe.feature.screentime.formatDuration
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.rememberLive
import java.util.Locale
import java.util.TimeZone

private fun gb(bytes: Long) = String.format(Locale.ROOT, "%.1f GB", bytes / 1e9)

@Composable
fun SystemScreen() {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val clipboard = remember { context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }
    var clip by remember { mutableStateOf<String?>(null) }
    val a11y = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val memory = remember { ActivityManager.MemoryInfo().also { (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it) } }
    val storage = remember { StatFs(Environment.getDataDirectory().path) }
    val uptime = rememberLive { SystemClock.elapsedRealtime() }

    ScreenColumn {
        SectionTitle("Phone")
        ValueRow("Model", "${Build.MANUFACTURER} ${Build.MODEL}")
        ValueRow("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        ValueRow("Security patch", Build.VERSION.SECURITY_PATCH)
        ValueRow("Memory", "${gb(memory.availMem)} free of ${gb(memory.totalMem)}")
        ValueRow("Storage", "${gb(storage.availableBytes)} free of ${gb(storage.totalBytes)}")
        ValueRow("On since", formatDuration(uptime))
        SectionTitle("Settings")
        ValueRow("Dark mode", if (config.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES) "on" else "off")
        ValueRow("Languages", config.locales.toLanguageTags().replace(",", ", "))
        ValueRow("Time zone", TimeZone.getDefault().id)
        ValueRow("24-hour clock", if (DateFormat.is24HourFormat(context)) "yes" else "no")
        ValueRow("Text size", "×${config.fontScale}")
        ValueRow("Battery saver", if (power.isPowerSaveMode) "on" else "off")
        ValueRow("Battery optimisation", if (power.isIgnoringBatteryOptimizations(context.packageName)) "off for this app" else "on for this app")
        SectionTitle("Accessibility")
        ValueRow("Screen reader", if (a11y.isTouchExplorationEnabled) "on (e.g. TalkBack)" else "off")
        ValueRow("Services on", a11y.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK).size.toString())
        SectionTitle("Clipboard")
        Note("Android only lets apps read the clipboard while they're on screen, and shows a notice when they do.")
        OutlinedButton(onClick = { clip = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString() ?: "(empty)" }) { Text("Read clipboard") }
        clip?.let { Text(it) }
        OutlinedButton(onClick = { clipboard.setPrimaryClip(ClipData.newPlainText("AndroidVibe", "Copied from AndroidVibe 👋")) }) { Text("Copy a greeting") }
    }
}
