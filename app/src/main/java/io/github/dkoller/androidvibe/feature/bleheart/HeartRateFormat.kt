package io.github.dkoller.androidvibe.feature.bleheart

/** Bluetooth "Heart Rate Measurement" (0x2A37): flags bit 0 says 8-bit or 16-bit little-endian value. */
fun parseHeartRate(value: ByteArray): Int? {
    if (value.isEmpty()) return null
    val sixteenBit = value[0].toInt() and 0x01 != 0
    return if (sixteenBit) {
        if (value.size < 3) null else (value[1].toInt() and 0xFF) or ((value[2].toInt() and 0xFF) shl 8)
    } else {
        if (value.size < 2) null else value[1].toInt() and 0xFF
    }
}
