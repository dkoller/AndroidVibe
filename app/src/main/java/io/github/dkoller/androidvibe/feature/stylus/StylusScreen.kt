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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.unit.dp
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ValueRow
import java.util.Locale

private class Segment(val from: Offset, val to: Offset, val width: Float)

// Drawing redraws every segment, so keep only the newest ones to stay fast.
private const val MAX_SEGMENTS = 5_000

private fun strokeWidth(pressure: Float) = 4f + pressure * 24f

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
    val segments = remember { mutableStateListOf<Segment>() }
    val last = remember { mutableMapOf<Int, Offset>() } // pointer id → where its stroke is now
    var info by remember { mutableStateOf("Draw below with a finger or a pen.") }
    val ink = MaterialTheme.colorScheme.primary

    Column(Modifier.padding(16.dp)) {
        Note(info)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .clipToBounds()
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
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                            val i = e.actionIndex
                            last[e.getPointerId(i)] = Offset(e.getX(i), e.getY(i))
                        }
                        MotionEvent.ACTION_MOVE -> {
                            // Each finger or pen continues its own stroke.
                            fun lineTo(id: Int, to: Offset, p: Float) {
                                last[id]?.let { segments += Segment(it, to, strokeWidth(p)) }
                                last[id] = to
                            }
                            for (i in 0 until e.pointerCount) {
                                val id = e.getPointerId(i)
                                for (h in 0 until e.historySize) {
                                    lineTo(id, Offset(e.getHistoricalX(i, h), e.getHistoricalY(i, h)), e.getHistoricalPressure(i, h))
                                }
                                lineTo(id, Offset(e.getX(i), e.getY(i)), e.getPressure(i))
                            }
                            if (segments.size > MAX_SEGMENTS) segments.removeRange(0, segments.size - MAX_SEGMENTS)
                        }
                        MotionEvent.ACTION_POINTER_UP -> last.remove(e.getPointerId(e.actionIndex))
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> last.clear()
                    }
                    true
                },
        ) {
            segments.forEach { drawLine(ink, it.from, it.to, it.width, StrokeCap.Round) }
        }
        ValueRow("Line pieces", segments.size.toString())
        OutlinedButton(onClick = { segments.clear() }) { Text("Clear") }
    }
}
