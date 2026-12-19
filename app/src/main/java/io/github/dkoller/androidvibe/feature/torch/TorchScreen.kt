package io.github.dkoller.androidvibe.feature.torch

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.findActivity

private fun Context.vibrator(): Vibrator =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TorchScreen() {
    val context = LocalContext.current
    val cameras = remember { context.getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    val flashId = remember {
        try {
            cameras.cameraIdList.firstOrNull {
                cameras.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: CameraAccessException) {
            null
        }
    }
    val maxStrength = remember {
        if (flashId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                cameras.getCameraCharacteristics(flashId).get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL)
            }.getOrNull() ?: 1
        } else 1
    }
    var torchOn by remember { mutableStateOf(false) }
    // Survives rotation, so only a torch this screen switched on is switched off when leaving.
    var turnedOnHere by rememberSaveable { mutableStateOf(false) }
    var strength by remember { mutableFloatStateOf(maxStrength.toFloat()) }
    var error by remember { mutableStateOf<String?>(null) }

    DisposableEffect(flashId) {
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == flashId) {
                    torchOn = enabled
                    if (!enabled) turnedOnHere = false
                }
            }
        }
        cameras.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        onDispose {
            cameras.unregisterTorchCallback(callback)
            // Leaving the screen turns off our torch; rotating keeps it on.
            if (flashId != null && torchOn && turnedOnHere && !context.findActivity().isChangingConfigurations) {
                runCatching { cameras.setTorchMode(flashId, false) }
            }
        }
    }

    fun setTorch(on: Boolean) {
        val id = flashId ?: return
        error = try {
            if (on && maxStrength > 1 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                cameras.turnOnTorchWithStrengthLevel(id, strength.toInt().coerceIn(1, maxStrength))
            } else {
                cameras.setTorchMode(id, on)
            }
            turnedOnHere = on
            null
        } catch (e: CameraAccessException) {
            "Flashlight busy (camera in use?)"
        } catch (e: IllegalArgumentException) {
            "Flashlight not available"
        }
    }

    val vibrator = remember { context.vibrator() }
    DisposableEffect(vibrator) { onDispose { vibrator.cancel() } }

    ScreenColumn {
        SectionTitle("Flashlight")
        if (flashId == null) {
            Note("This phone has no flashlight.")
        } else {
            Button(onClick = { setTorch(!torchOn) }) { Text(if (torchOn) "Turn off" else "Turn on") }
            if (maxStrength > 1) {
                Note("Brightness: ${strength.toInt()} of $maxStrength")
                Slider(
                    value = strength,
                    onValueChange = { strength = it },
                    onValueChangeFinished = { if (torchOn) setTorch(true) },
                    valueRange = 1f..maxStrength.toFloat(),
                    steps = (maxStrength - 2).coerceAtLeast(0),
                )
            }
            error?.let { Note(it) }
        }

        SectionTitle("Vibration")
        if (!vibrator.hasVibrator()) {
            Note("This phone can't vibrate.")
        } else {
            Note(if (vibrator.hasAmplitudeControl()) "Strength control: yes" else "Strength control: no")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vibrator.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE)) }) { Text("Short") }
                OutlinedButton(onClick = { vibrator.vibrate(VibrationEffect.createOneShot(800, VibrationEffect.DEFAULT_AMPLITUDE)) }) { Text("Long") }
                OutlinedButton(onClick = { vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 90, 120, 90, 700, 90, 120, 90), -1)) }) { Text("Heartbeat") }
                OutlinedButton(onClick = { vibrator.vibrate(VibrationEffect.createWaveform(sosPattern(), -1)) }) { Text("SOS") }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    OutlinedButton(onClick = { vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)) }) { Text("Click") }
                    OutlinedButton(onClick = { vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)) }) { Text("Double click") }
                    OutlinedButton(onClick = { vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)) }) { Text("Heavy click") }
                    OutlinedButton(onClick = { vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)) }) { Text("Tick") }
                }
                OutlinedButton(onClick = { vibrator.cancel() }) { Text("Stop") }
            }
        }
    }
}
