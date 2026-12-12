package io.github.dkoller.androidvibe.feature.steps

import android.Manifest
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.RequirePermissions
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.ValueRow

private val permissions =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) listOf(Manifest.permission.ACTIVITY_RECOGNITION) else emptyList()

@Composable
fun StepsScreen() {
    val manager = LocalContext.current.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val counter = remember { manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) }
    val detector = remember { manager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) }
    if (counter == null && detector == null) {
        ScreenColumn { Note("This phone has no step sensor.") }
        return
    }
    RequirePermissions(permissions, "Counting steps needs the physical activity permission.") {
        var sinceBoot by remember { mutableStateOf<Int?>(null) }
        var atOpen by remember { mutableStateOf<Int?>(null) }
        var detected by remember { mutableIntStateOf(0) }
        LifecycleStartEffect(Unit) {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_STEP_COUNTER -> {
                            val total = event.values[0].toInt()
                            if (atOpen == null) atOpen = total
                            sinceBoot = total
                        }
                        Sensor.TYPE_STEP_DETECTOR -> detected += 1
                    }
                }
                override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
            }
            listOfNotNull(counter, detector).forEach { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            onStopOrDispose { manager.unregisterListener(listener) }
        }
        ScreenColumn {
            Note("Walk around with the phone. The counter can lag a few seconds; the detector reacts per step.")
            ValueRow("Since phone start", sinceBoot?.toString() ?: if (counter == null) "no counter" else "waiting…")
            ValueRow("Since opening", sinceBoot?.let { it - (atOpen ?: it) }?.toString() ?: "–")
            ValueRow("Detected steps", if (detector == null) "no detector" else detected.toString())
        }
    }
}
