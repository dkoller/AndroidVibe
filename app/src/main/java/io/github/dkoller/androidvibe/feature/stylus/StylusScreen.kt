package io.github.dkoller.androidvibe.feature.stylus

import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.unit.dp
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ValueRow
import java.util.Locale

private class Dot(val at: Offset, val width: Float, val newStroke: Boolean)

private fun toolName(tool: Int) = when (tool) {
    MotionEvent.TOOL_TYPE_FINGER -> "finger"
    MotionEvent.TOOL_TYPE_STYLUS -> "stylus"
    MotionEvent.TOOL_TYPE_ERASER -> "stylus eraser"
    MotionEvent.TOOL_TYPE_MOUSE -> "mouse"
    else -> "unknown"
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun StylusScreen() {
    val dots = remember { mutableStateListOf<Dot>() }
    var info by remember { mutableStateOf("Draw below with a finger or a pen.") }
    val ink = MaterialTheme.colorScheme.primary

    Column(Modifier.padding(16.dp)) {
        Note(info)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .pointerInteropFilter { e ->
                    val tool = e.getToolType(0)
                    val pressure = e.pressure
                    val tiltDeg = Math.toDegrees(e.getAxisValue(MotionEvent.AXIS_TILT).toDouble())
                    info = String.format(
                        Locale.ROOT,
                        "%s · pressure %.2f · size %.2f · tilt %.0f° · fingers %d%s",
                        toolName(tool), pressure, e.size, tiltDeg, e.pointerCount,
                        if (e.buttonState and MotionEvent.BUTTON_STYLUS_PRIMARY != 0) " · pen button" else "",
                    )
                    when (e.actionMasked) {
                        MotionEvent.ACTION_DOWN -> dots += Dot(Offset(e.x, e.y), 4f + pressure * 24f, true)
                        MotionEvent.ACTION_MOVE -> {
                            for (h in 0 until e.historySize) {
                                dots += Dot(Offset(e.getHistoricalX(h), e.getHistoricalY(h)), 4f + e.getHistoricalPressure(h) * 24f, false)
                            }
                            dots += Dot(Offset(e.x, e.y), 4f + pressure * 24f, false)
                        }
                    }
                    true
                },
        ) {
            for (i in 1 until dots.size) {
                val d = dots[i]
                if (!d.newStroke) drawLine(ink, dots[i - 1].at, d.at, d.width, StrokeCap.Round)
            }
        }
        ValueRow("Points", dots.size.toString())
        OutlinedButton(onClick = { dots.clear() }) { Text("Clear") }
    }
}
