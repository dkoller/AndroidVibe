package io.github.dkoller.androidvibe.feature.mic

import kotlin.math.log10
import kotlin.math.sqrt

const val SILENCE_DBFS = -90.0

/** Loudness of 16-bit PCM samples in dB relative to full scale, floored at [SILENCE_DBFS]. */
fun rmsDbfs(samples: ShortArray, count: Int): Double {
    if (count <= 0) return SILENCE_DBFS
    var sum = 0.0
    for (i in 0 until count) {
        val s = samples[i] / 32768.0
        sum += s * s
    }
    val rms = sqrt(sum / count)
    if (rms <= 0.0) return SILENCE_DBFS
    return maxOf(20 * log10(rms), SILENCE_DBFS)
}

/** 0..1 for a level meter: −90 dBFS → 0, 0 dBFS → 1. */
fun levelFraction(dbfs: Double): Float = ((dbfs - SILENCE_DBFS) / -SILENCE_DBFS).coerceIn(0.0, 1.0).toFloat()
