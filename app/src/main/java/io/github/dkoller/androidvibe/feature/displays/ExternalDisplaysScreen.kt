package io.github.dkoller.androidvibe.feature.displays

import android.app.Presentation
import android.content.Context
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.Gravity
import android.widget.TextView
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.findActivity

private class HelloPresentation(context: Context, display: Display) : Presentation(context, display) {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(context).apply {
            text = "Hello from AndroidVibe 👋"
            textSize = 48f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(61, 90, 254))
        })
    }
}

@Composable
fun ExternalDisplaysScreen() {
    val context = LocalContext.current
    val activity = context.findActivity()
    val manager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
    var version by remember { mutableIntStateOf(0) }
    var shown by remember { mutableStateOf<Presentation?>(null) }

    DisposableEffect(manager) {
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) { version++ }
            override fun onDisplayRemoved(displayId: Int) { version++ }
            override fun onDisplayChanged(displayId: Int) { version++ }
        }
        manager.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
        onDispose {
            manager.unregisterDisplayListener(listener)
            shown?.dismiss()
        }
    }
    val displays = remember(version) { manager.displays.toList() }
    // Only these can show a Presentation; others (e.g. virtual displays of other apps) are just listed.
    val presentationIds = remember(version) { manager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).map { it.displayId }.toSet() }

    ScreenColumn {
        Note("Connect a TV or monitor with a USB-C to HDMI cable (phone must support video out), or cast the screen. New displays appear here.")
        SectionTitle("Displays (${displays.size})")
        displays.forEach { d ->
            val mode = d.mode
            Text("${d.name}${if (d.displayId == Display.DEFAULT_DISPLAY) " (this screen)" else ""}\n${mode.physicalWidth} × ${mode.physicalHeight} · ${mode.refreshRate.toInt()} Hz")
            if (d.displayId in presentationIds) {
                OutlinedButton(onClick = {
                    shown?.dismiss()
                    shown = runCatching {
                        HelloPresentation(activity, d).also { p ->
                            // Android dismisses it when the display is unplugged; forget it then too.
                            p.setOnDismissListener { if (shown === p) shown = null }
                            p.show()
                        }
                    }.getOrNull()
                }) { Text("Show a greeting there") }
            }
        }
        if (shown != null) OutlinedButton(onClick = { shown?.dismiss(); shown = null }) { Text("Hide greeting") }
    }
}
