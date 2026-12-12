package io.github.dkoller.androidvibe.feature.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle

private fun Context.vibrator(): Vibrator =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

private val feedback = buildList {
    add("Tap" to HapticFeedbackConstants.KEYBOARD_TAP)
    add("Long press" to HapticFeedbackConstants.LONG_PRESS)
    add("Clock tick" to HapticFeedbackConstants.CLOCK_TICK)
    add("Virtual key" to HapticFeedbackConstants.VIRTUAL_KEY)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        add("Confirm" to HapticFeedbackConstants.CONFIRM)
        add("Reject" to HapticFeedbackConstants.REJECT)
        add("Gesture start" to HapticFeedbackConstants.GESTURE_START)
        add("Gesture end" to HapticFeedbackConstants.GESTURE_END)
    }
}

@RequiresApi(Build.VERSION_CODES.R)
private fun primitives() = buildList {
    add("Click" to VibrationEffect.Composition.PRIMITIVE_CLICK)
    add("Tick" to VibrationEffect.Composition.PRIMITIVE_TICK)
    add("Quick rise" to VibrationEffect.Composition.PRIMITIVE_QUICK_RISE)
    add("Slow rise" to VibrationEffect.Composition.PRIMITIVE_SLOW_RISE)
    add("Quick fall" to VibrationEffect.Composition.PRIMITIVE_QUICK_FALL)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add("Thud" to VibrationEffect.Composition.PRIMITIVE_THUD)
        add("Spin" to VibrationEffect.Composition.PRIMITIVE_SPIN)
        add("Low tick" to VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HapticsScreen() {
    val view = LocalView.current
    val context = LocalContext.current
    val vibrator = remember { context.vibrator() }

    ScreenColumn {
        SectionTitle("System feedback")
        Note("The same short buzzes Android uses for keyboards and buttons. They follow your phone's touch-feedback setting.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            feedback.forEach { (name, constant) ->
                OutlinedButton(onClick = { view.performHapticFeedback(constant, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING) }) { Text(name) }
            }
        }
        SectionTitle("Building blocks")
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            Note("Needs Android 11 or newer.")
        } else {
            val list = primitives()
            val supported = list.filter { vibrator.areAllPrimitivesSupported(it.second) }
            if (supported.isEmpty()) Note("This phone's vibration motor doesn't support fine effects.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                supported.forEach { (name, p) ->
                    OutlinedButton(onClick = { vibrator.vibrate(VibrationEffect.startComposition().addPrimitive(p).compose()) }) { Text(name) }
                }
                if (supported.size >= 2) {
                    OutlinedButton(onClick = {
                        val c = VibrationEffect.startComposition()
                        supported.forEachIndexed { i, (_, p) -> c.addPrimitive(p, 1f - i * 0.08f, if (i == 0) 0 else 60) }
                        vibrator.vibrate(c.compose())
                    }) { Text("All in a row") }
                }
            }
            val missing = list.size - supported.size
            if (missing > 0 && supported.isNotEmpty()) Note("$missing effect(s) not supported on this phone.")
        }
    }
}
