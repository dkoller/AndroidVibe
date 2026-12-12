package io.github.dkoller.androidvibe.feature.motion

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.ValueRow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

@Composable
fun MotionScreen() {
    val manager = LocalContext.current.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val accel = remember { manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    var g by remember { mutableFloatStateOf(1f) }
    var shakes by remember { mutableIntStateOf(0) }
    var falls by remember { mutableIntStateOf(0) }
    var last by remember { mutableStateOf<String?>(null) }

    LifecycleStartEffect(accel) {
        val detector = MotionDetector()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val (x, y, z) = event.values
                g = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                val time = SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(Date())
                when (detector.feed(event.timestamp / 1_000_000, g)) {
                    MotionKind.SHAKE -> { shakes++; last = "Shake at $time" }
                    MotionKind.FALL -> { falls++; last = "Fall at $time" }
                    null -> Unit
                }
            }
            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        accel?.let { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
        onStopOrDispose { manager.unregisterListener(listener) }
    }

    ScreenColumn {
        if (accel == null) { Note("This phone has no accelerometer."); return@ScreenColumn }
        Note("Shake the phone hard, or drop it onto a bed or sofa (not the floor!).")
        Text(last ?: "Waiting…", style = MaterialTheme.typography.headlineSmall)
        ValueRow("Force now", String.format(Locale.ROOT, "%.2f g", g))
        ValueRow("Shakes", shakes.toString())
        ValueRow("Falls", falls.toString())
    }
}
