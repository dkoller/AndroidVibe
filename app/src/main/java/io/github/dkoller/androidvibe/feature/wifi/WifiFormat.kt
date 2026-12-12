package io.github.dkoller.androidvibe.feature.wifi

fun wifiBand(frequencyMhz: Int): String = when (frequencyMhz) {
    in 2400..2500 -> "2.4 GHz"
    in 4900..5899 -> "5 GHz"
    in 5925..7125 -> "6 GHz"
    in 57000..71000 -> "60 GHz"
    else -> "unknown"
}
