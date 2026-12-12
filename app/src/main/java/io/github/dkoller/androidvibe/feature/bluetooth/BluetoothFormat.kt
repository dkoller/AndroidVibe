package io.github.dkoller.androidvibe.feature.bluetooth

data class NearbyDevice(val address: String, val name: String?, val rssi: Int)

/** Adds or replaces the device with the same address; strongest signal first. */
fun upsertDevice(devices: List<NearbyDevice>, device: NearbyDevice): List<NearbyDevice> =
    (devices.filterNot { it.address == device.address } + device).sortedByDescending { it.rssi }
