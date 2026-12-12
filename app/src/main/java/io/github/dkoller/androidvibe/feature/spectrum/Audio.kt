package io.github.dkoller.androidvibe.feature.spectrum

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin

/** Signal power at one frequency (Goertzel algorithm). */
fun goertzelPower(samples: ShortArray, sampleRate: Int, frequency: Double, count: Int = samples.size): Double {
    val coeff = 2 * cos(2 * PI * frequency / sampleRate)
    var s1 = 0.0
    var s2 = 0.0
    for (i in 0 until count) {
        val s = samples[i] / 32768.0 + coeff * s1 - s2
        s2 = s1
        s1 = s
    }
    return s1 * s1 + s2 * s2 - coeff * s1 * s2
}

/** In-place radix-2 FFT; size must be a power of two. */
fun fft(re: DoubleArray, im: DoubleArray) {
    val n = re.size
    var j = 0
    for (i in 1 until n) {
        var bit = n shr 1
        while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
        j = j xor bit
        if (i < j) {
            re[i] = re[j].also { re[j] = re[i] }
            im[i] = im[j].also { im[j] = im[i] }
        }
    }
    var len = 2
    while (len <= n) {
        val angle = -2 * PI / len
        for (start in 0 until n step len) {
            for (k in 0 until len / 2) {
                val wr = cos(angle * k)
                val wi = sin(angle * k)
                val a = start + k
                val b = a + len / 2
                val xr = re[b] * wr - im[b] * wi
                val xi = re[b] * wi + im[b] * wr
                re[b] = re[a] - xr; im[b] = im[a] - xi
                re[a] += xr; im[a] += xi
            }
        }
        len = len shl 1
    }
}

const val FFT_SIZE = 4096

/** Magnitudes of the first FFT_SIZE/2 bins of the first FFT_SIZE samples (Hann window). */
fun spectrum(samples: ShortArray): DoubleArray {
    val re = DoubleArray(FFT_SIZE) { i ->
        val window = 0.5 - 0.5 * cos(2 * PI * i / (FFT_SIZE - 1))
        if (i < samples.size) samples[i] / 32768.0 * window else 0.0
    }
    val im = DoubleArray(FFT_SIZE)
    fft(re, im)
    return DoubleArray(FFT_SIZE / 2) { hypot(re[it], im[it]) }
}

/** Loudest frequency, refined between FFT bins by parabolic interpolation. */
fun dominantFrequency(samples: ShortArray, sampleRate: Int): Double {
    val mag = spectrum(samples)
    var best = 1
    for (i in 2 until mag.size - 1) if (mag[i] > mag[best]) best = i
    val a = mag[best - 1]; val b = mag[best]; val c = mag[best + 1]
    val denom = a - 2 * b + c
    val shift = if (denom == 0.0) 0.0 else 0.5 * (a - c) / denom
    return (best + shift) * sampleRate / FFT_SIZE
}

data class Note(val name: String, val cents: Int)

private val noteNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

/** Nearest musical note (A4 = 440 Hz) and how far off it is in cents. */
fun noteName(frequency: Double): Note {
    val semitonesFromA4 = 12 * ln(frequency / 440.0) / ln(2.0)
    val nearest = semitonesFromA4.roundToInt()
    val midi = 69 + nearest
    val cents = ((semitonesFromA4 - nearest) * 100).roundToInt()
    return Note(noteNames[Math.floorMod(midi, 12)] + (midi / 12 - 1), cents)
}
