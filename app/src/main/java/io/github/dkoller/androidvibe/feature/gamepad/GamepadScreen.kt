package io.github.dkoller.androidvibe.feature.gamepad

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.lab.InputEvents
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.rememberLive
import java.util.Locale

private val axisNames = mapOf(
    MotionEvent.AXIS_X to "Left stick X", MotionEvent.AXIS_Y to "Left stick Y",
    MotionEvent.AXIS_Z to "Right stick X", MotionEvent.AXIS_RZ to "Right stick Y",
    MotionEvent.AXIS_LTRIGGER to "Left trigger", MotionEvent.AXIS_RTRIGGER to "Right trigger",
    MotionEvent.AXIS_BRAKE to "Brake", MotionEvent.AXIS_GAS to "Gas",
    MotionEvent.AXIS_HAT_X to "D-pad X", MotionEvent.AXIS_HAT_Y to "D-pad Y",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamepadScreen() {
    val controllers = rememberLive {
        InputDevice.getDeviceIds().toList().mapNotNull { InputDevice.getDevice(it) }.filter {
            it.sources and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD ||
                it.sources and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK
        }.map { it.name }.distinct()
    }
    var pressed by remember { mutableStateOf(emptySet<String>()) }
    var axes by remember { mutableStateOf(emptyMap<Int, Float>()) }

    // Volume and other phone keys work normally until a controller is connected.
    val hasController = controllers.isNotEmpty()
    LifecycleStartEffect(hasController) {
        InputEvents.captureKeys = hasController
        onStopOrDispose { InputEvents.captureKeys = false }
    }
    LaunchedEffect(Unit) {
        InputEvents.keys.collect { k ->
            if (!k.fromGamepad) return@collect
            val name = KeyEvent.keyCodeToString(k.keyCode).removePrefix("KEYCODE_").removePrefix("BUTTON_")
            pressed = if (k.down) pressed + name else pressed - name
        }
    }
    LaunchedEffect(Unit) { InputEvents.sticks.collect { axes = it.axes } }

    ScreenColumn {
        if (controllers.isEmpty()) {
            Note("No controller connected. Pair a Bluetooth gamepad (Xbox, PlayStation, …) in the phone's Bluetooth settings, or plug one in via USB.")
            return@ScreenColumn
        }
        ValueRow("Controller", controllers.joinToString(", "))
        SectionTitle("Buttons held")
        if (pressed.isEmpty()) Note("Press some buttons.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { pressed.sorted().forEach { AssistChip(onClick = {}, label = { Text(it) }) } }
        SectionTitle("Sticks and triggers")
        axisNames.forEach { (axis, name) -> ValueRow(name, String.format(Locale.ROOT, "%+.2f", axes[axis] ?: 0f)) }
    }
}
