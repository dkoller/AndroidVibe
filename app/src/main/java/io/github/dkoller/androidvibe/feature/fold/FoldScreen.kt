package io.github.dkoller.androidvibe.feature.fold

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.findActivity

private const val TYPE_HINGE_ANGLE = 36 // Sensor.TYPE_HINGE_ANGLE (API 30)

@Composable
fun FoldScreen() {
    val context = LocalContext.current
    val activity = context.findActivity()
    val layout: WindowLayoutInfo? by remember { WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity) }
        .collectAsState(initial = null)
    val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val hinge = remember { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) manager.getDefaultSensor(TYPE_HINGE_ANGLE) else null }
    var angle by remember { mutableStateOf<Float?>(null) }
    LifecycleStartEffect(hinge) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) { angle = event.values[0] }
            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        hinge?.let { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        onStopOrDispose { manager.unregisterListener(listener) }
    }
    val folds = layout?.displayFeatures.orEmpty().filterIsInstance<FoldingFeature>()

    ScreenColumn {
        SectionTitle("Fold")
        if (folds.isEmpty()) {
            Note("No fold visible. Either this isn't a foldable, or it's folded shut / using the cover screen.")
        }
        folds.forEach { f ->
            ValueRow("State", if (f.state == FoldingFeature.State.HALF_OPENED) "half open (tabletop/book)" else "flat")
            ValueRow("Direction", if (f.orientation == FoldingFeature.Orientation.VERTICAL) "vertical" else "horizontal")
            ValueRow("Splits screen", if (f.isSeparating) "yes" else "no")
            ValueRow("Position", f.bounds.toShortString())
        }
        SectionTitle("Hinge angle")
        ValueRow("Angle", if (hinge == null) "no hinge sensor" else angle?.let { "${it.toInt()}°" } ?: "waiting…")
    }
}
