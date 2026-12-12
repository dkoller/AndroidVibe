package io.github.dkoller.androidvibe.feature.heartrate

import android.Manifest
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn

@Composable
fun HeartRateScreen() {
    val manager = LocalContext.current.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val sensor = remember { manager.getDefaultSensor(Sensor.TYPE_HEART_RATE) }
    if (sensor == null) {
        ScreenColumn {
            Note("This phone has no heart rate sensor. A few older Samsung phones had one next to the camera; most phones and all recent ones don't.")
            Note("Batch B adds connecting a Bluetooth heart rate strap or watch.")
        }
        return
    }
    RequirePermissions(listOf(Manifest.permission.BODY_SENSORS), "Reading the heart rate sensor needs the body sensors permission.") {
        var bpm by remember { mutableStateOf<Int?>(null) }
        LifecycleStartEffect(Unit) {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (event.accuracy != SensorManager.SENSOR_STATUS_NO_CONTACT) bpm = event.values[0].toInt()
                }
                override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
            }
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
            onStopOrDispose { manager.unregisterListener(listener) }
        }
        ScreenColumn {
            Note("Put your finger on the sensor and hold still.")
            Text(bpm?.let { "❤️ $it bpm" } ?: "Measuring…", style = MaterialTheme.typography.headlineMedium)
        }
    }
}
