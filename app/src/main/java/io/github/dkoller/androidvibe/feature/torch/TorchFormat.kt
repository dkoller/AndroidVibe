package io.github.dkoller.androidvibe.feature.torch

private const val DOT = 200L
private const val DASH = 600L
private const val GAP = 200L
private const val LETTER_GAP = 600L

/** Morse "SOS" as a vibration waveform: [delay, on, off, on, …]. */
fun sosPattern(): LongArray {
    fun letter(unit: Long) = listOf(unit, GAP, unit, GAP, unit)
    val s = letter(DOT)
    val o = letter(DASH)
    return (listOf(0L) + s + LETTER_GAP + o + LETTER_GAP + s).toLongArray()
}
