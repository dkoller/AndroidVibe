package io.github.dkoller.androidvibe.feature.buttons

import android.view.KeyEvent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.lab.InputEvents
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle

@Composable
fun ButtonsScreen() {
    var events by remember { mutableStateOf(emptyList<String>()) }
    LifecycleStartEffect(Unit) {
        InputEvents.captureKeys = true
        onStopOrDispose { InputEvents.captureKeys = false }
    }
    LaunchedEffect(Unit) {
        InputEvents.keys.collect { k ->
            val name = KeyEvent.keyCodeToString(k.keyCode).removePrefix("KEYCODE_")
            val line = "$name ${if (k.down) "pressed" else "released"}" + (k.device?.let { " · $it" } ?: "")
            events = (listOf(line) + events).take(15)
        }
    }
    ScreenColumn {
        Note("Press volume up/down, headset buttons or keys on a Bluetooth/USB keyboard. While this screen is open they don't change the volume. Back still works; the power button is reserved for Android.")
        SectionTitle("Last presses")
        if (events.isEmpty()) Note("Nothing yet.")
        events.forEach { Text(it) }
    }
}
