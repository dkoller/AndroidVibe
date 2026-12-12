package io.github.dkoller.androidvibe.feature.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import java.util.Locale

private class Shown(val type: Int, val label: String, val format: (FloatArray) -> String)

private fun f(v: Float, unit: String) = String.format(Locale.ROOT, "%.1f %s", v, unit)

private val shown = listOf(
    Shown(Sensor.TYPE_ACCELEROMETER, "Acceleration") { formatVector(it) + " m/s²" },
    Shown(Sensor.TYPE_GYROSCOPE, "Rotation speed") { formatVector(it) + " rad/s" },
    Shown(Sensor.TYPE_MAGNETIC_FIELD, "Magnetic field") { formatVector(it) + " µT" },
    Shown(Sensor.TYPE_ROTATION_VECTOR, "Compass") { v ->
        val matrix = FloatArray(9)
        val orientation = FloatArray(3)
        SensorManager.getRotationMatrixFromVector(matrix, v)
        SensorManager.getOrientation(matrix, orientation)
        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat().let { (it + 360f) % 360f }
        "${deg.toInt()}° ${compassDirection(deg)}"
    },
    Shown(Sensor.TYPE_LIGHT, "Light") { f(it[0], "lux") },
    Shown(Sensor.TYPE_PROXIMITY, "Distance") { f(it[0], "cm") },
    Shown(Sensor.TYPE_PRESSURE, "Air pressure") { "${f(it[0], "hPa")} (≈ ${altitudeMeters(it[0]).toInt()} m)" },
    Shown(Sensor.TYPE_AMBIENT_TEMPERATURE, "Temperature") { f(it[0], "°C") },
    Shown(Sensor.TYPE_RELATIVE_HUMIDITY, "Humidity") { f(it[0], "%") },
)

@Composable
fun SensorsScreen() {
    val manager = LocalContext.current.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val values = remember { mutableStateMapOf<Int, FloatArray>() }

    LifecycleStartEffect(manager) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                values[event.sensor.type] = event.values.copyOf()
            }
            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        shown.mapNotNull { manager.getDefaultSensor(it.type) }
            .forEach { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        onStopOrDispose { manager.unregisterListener(listener) }
    }

    ScreenColumn {
        Note("Move, turn or cover the phone and watch the numbers change.")
        for (s in shown) {
            val value = when {
                manager.getDefaultSensor(s.type) == null -> "not on this phone"
                else -> values[s.type]?.let(s.format) ?: "waiting…"
            }
            ValueRow(s.label, value)
        }
        val all = manager.getSensorList(Sensor.TYPE_ALL)
        SectionTitle("All sensors (${all.size})")
        all.forEach { Text("${it.name} · ${it.vendor}") }
    }
}
