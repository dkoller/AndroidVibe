package io.github.dkoller.androidvibe.feature.gps

/** Names for android.location.GnssStatus.CONSTELLATION_* values. */
fun constellationName(type: Int): String = when (type) {
    1 -> "GPS"
    2 -> "SBAS"
    3 -> "GLONASS"
    4 -> "QZSS"
    5 -> "BeiDou"
    6 -> "Galileo"
    7 -> "NavIC"
    else -> "other"
}
