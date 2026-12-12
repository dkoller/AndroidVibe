package io.github.dkoller.androidvibe.feature.sensors

import java.util.Locale
import kotlin.math.pow

private val directions = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")

/** 8-point compass direction for a heading in degrees (any range). */
fun compassDirection(degrees: Float): String {
    val normalized = ((degrees % 360f) + 360f) % 360f
    return directions[((normalized + 22.5f) / 45f).toInt() % 8]
}

/** Barometric altitude above standard sea-level pressure (1013.25 hPa). */
fun altitudeMeters(pressureHpa: Float): Float =
    (44330.0 * (1.0 - (pressureHpa / 1013.25).pow(1.0 / 5.255))).toFloat()

fun formatVector(values: FloatArray): String =
    listOf("x", "y", "z").zip(values.take(3)).joinToString("  ") { (axis, v) ->
        "$axis ${String.format(Locale.ROOT, "%.2f", v)}"
    }
