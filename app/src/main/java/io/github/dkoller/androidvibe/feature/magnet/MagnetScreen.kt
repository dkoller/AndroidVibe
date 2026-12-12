package io.github.dkoller.androidvibe.feature.magnet

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import kotlin.math.sqrt

private const val MAGNET_UT = 200f

@Composable
fun MagnetScreen() {
    val manager = LocalContext.current.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val magnetometer = remember { manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) }
    var strength by remember { mutableFloatStateOf(0f) }
    var peak by remember { mutableFloatStateOf(0f) }
    val hallLike = remember {
        manager.getSensorList(Sensor.TYPE_ALL).filter { s ->
            listOf(s.name, s.stringType).any { it.contains("hall", ignoreCase = true) || it.contains("cover", ignoreCase = true) }
        }
    }
    var hallValue by remember { mutableStateOf<String?>(null) }

    LifecycleStartEffect(Unit) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    val (x, y, z) = event.values
                    strength = sqrt(x * x + y * y + z * z)
                    if (strength > peak) peak = strength
                } else {
                    hallValue = event.values.joinToString(", ")
                }
            }
            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        magnetometer?.let { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        hallLike.forEach { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL) }
        onStopOrDispose { manager.unregisterListener(listener) }
    }

    ScreenColumn {
        if (magnetometer == null) {
            Note("This phone has no magnetometer.")
        } else {
            Note("Bring a magnet (fridge magnet, magnetic case, speaker) close to the top of the phone. Earth's field is about 25–65 µT.")
            Text(if (strength > MAGNET_UT) "🧲 Magnet nearby!" else "No magnet", style = MaterialTheme.typography.headlineSmall)
            ValueRow("Field", "${strength.toInt()} µT")
            LinearProgressIndicator(progress = { (strength / 1000f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
            ValueRow("Strongest", "${peak.toInt()} µT")
        }
        SectionTitle("Hall / cover sensor")
        if (hallLike.isEmpty()) {
            Note("Android has no standard Hall-sensor API and this phone exposes none to apps. Cover detection is handled by the system.")
        } else {
            hallLike.forEach { ValueRow(it.name, hallValue ?: "waiting…") }
        }
    }
}
