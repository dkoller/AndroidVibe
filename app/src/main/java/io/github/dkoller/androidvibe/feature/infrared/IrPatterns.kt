package io.github.dkoller.androidvibe.feature.infrared

private const val BIT_MARK = 560
private const val ONE_SPACE = 1690
private const val ZERO_SPACE = 560

private fun pattern(headerMark: Int, headerSpace: Int, code: Long): IntArray {
    val out = ArrayList<Int>(67)
    out += headerMark
    out += headerSpace
    for (bit in 31 downTo 0) {
        out += BIT_MARK
        out += if ((code shr bit) and 1L == 1L) ONE_SPACE else ZERO_SPACE
    }
    out += BIT_MARK
    return out.toIntArray()
}

/** Samsung TV protocol, 38 kHz, 32 bits MSB first, in microseconds (on, off, on, …). */
fun samsungPattern(code: Long): IntArray = pattern(4500, 4500, code)

/** NEC protocol (e.g. LG TVs), 38 kHz. */
fun necPattern(code: Long): IntArray = pattern(9000, 4500, code)
