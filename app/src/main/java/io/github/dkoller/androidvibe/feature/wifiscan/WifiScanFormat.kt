package io.github.dkoller.androidvibe.feature.wifiscan

/** Wi-Fi channel number for a frequency in MHz, or null if it isn't a Wi-Fi channel. */
fun wifiChannel(frequencyMhz: Int): Int? = when (frequencyMhz) {
    2484 -> 14
    in 2412..2472 -> (frequencyMhz - 2407) / 5
    in 5160..5885 -> (frequencyMhz - 5000) / 5
    in 5955..7115 -> (frequencyMhz - 5950) / 5
    else -> null
}

/** Security label for a scan result's capabilities string, e.g. "[RSN-SAE-CCMP][ESS]". */
fun wifiSecurity(capabilities: String): String =
    listOf("WPA3", "WPA2", "WPA", "WEP").firstOrNull { capabilities.contains(it) } ?: "open"
