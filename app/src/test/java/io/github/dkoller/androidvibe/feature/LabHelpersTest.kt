package io.github.dkoller.androidvibe.feature

import io.github.dkoller.androidvibe.feature.battery.batteryStatusText
import io.github.dkoller.androidvibe.feature.battery.temperatureCelsius
import io.github.dkoller.androidvibe.feature.bluetooth.NearbyDevice
import io.github.dkoller.androidvibe.feature.bluetooth.upsertDevice
import io.github.dkoller.androidvibe.feature.gps.constellationName
import io.github.dkoller.androidvibe.feature.mic.levelFraction
import io.github.dkoller.androidvibe.feature.mic.rmsDbfs
import io.github.dkoller.androidvibe.feature.nfc.techName
import io.github.dkoller.androidvibe.feature.nfc.toHex
import io.github.dkoller.androidvibe.feature.sensors.altitudeMeters
import io.github.dkoller.androidvibe.feature.sensors.compassDirection
import io.github.dkoller.androidvibe.feature.sensors.formatVector
import io.github.dkoller.androidvibe.feature.torch.sosPattern
import io.github.dkoller.androidvibe.feature.wifi.wifiBand
import io.github.dkoller.androidvibe.lab.features
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class LabHelpersTest {
    @Test
    fun `compass directions`() {
        assertEquals("N", compassDirection(0f))
        assertEquals("NE", compassDirection(44f))
        assertEquals("E", compassDirection(90f))
        assertEquals("SW", compassDirection(225f))
        assertEquals("N", compassDirection(359f))
        assertEquals("W", compassDirection(-90f))
    }

    @Test
    fun `altitude from pressure`() {
        assertEquals(0f, altitudeMeters(1013.25f), 0.5f)
        assertEquals(1000f, altitudeMeters(899.0f), 10f)
    }

    @Test
    fun `vector formatting`() {
        assertEquals("x 1.00  y -2.35  z 0.00", formatVector(floatArrayOf(1f, -2.345f, 0f)))
    }

    @Test
    fun `sos vibration pattern`() {
        assertArrayEquals(
            longArrayOf(0, 200, 200, 200, 200, 200, 600, 600, 200, 600, 200, 600, 600, 200, 200, 200, 200, 200),
            sosPattern(),
        )
    }

    @Test
    fun `battery status and temperature`() {
        assertEquals("charging", batteryStatusText(2))
        assertEquals("discharging", batteryStatusText(3))
        assertEquals("not charging", batteryStatusText(4))
        assertEquals("full", batteryStatusText(5))
        assertEquals("unknown", batteryStatusText(1))
        assertEquals("31.5 °C", temperatureCelsius(315))
    }

    @Test
    fun `microphone level`() {
        assertEquals(-90.0, rmsDbfs(ShortArray(100) { 0 }, 100), 0.0)
        assertEquals(0.0, rmsDbfs(ShortArray(100) { Short.MAX_VALUE }, 100), 0.01)
        assertEquals(0f, levelFraction(-90.0), 0f)
        assertEquals(1f, levelFraction(0.0), 0f)
        assertEquals(0.5f, levelFraction(-45.0), 0.0001f)
        assertEquals(0f, levelFraction(-200.0), 0f)
    }

    @Test
    fun `nfc formatting`() {
        assertEquals("04:A2:0F", toHex(byteArrayOf(0x04, 0xA2.toByte(), 0x0F)))
        assertEquals("IsoDep", techName("android.nfc.tech.IsoDep"))
    }

    @Test
    fun `wifi bands`() {
        assertEquals("2.4 GHz", wifiBand(2437))
        assertEquals("5 GHz", wifiBand(5180))
        assertEquals("6 GHz", wifiBand(5975))
        assertEquals("60 GHz", wifiBand(60000))
        assertEquals("unknown", wifiBand(0))
    }

    @Test
    fun `bluetooth device list replaces by address and sorts by signal`() {
        val a = NearbyDevice("AA", "Watch", -70)
        val b = NearbyDevice("BB", null, -50)
        val list = upsertDevice(upsertDevice(emptyList(), a), b)
        assertEquals(listOf(b, a), list)
        val a2 = NearbyDevice("AA", "Watch", -40)
        assertEquals(listOf(a2, b), upsertDevice(list, a2))
    }

    @Test
    fun `gnss constellations`() {
        assertEquals("GPS", constellationName(1))
        assertEquals("SBAS", constellationName(2))
        assertEquals("GLONASS", constellationName(3))
        assertEquals("QZSS", constellationName(4))
        assertEquals("BeiDou", constellationName(5))
        assertEquals("Galileo", constellationName(6))
        assertEquals("NavIC", constellationName(7))
        assertEquals("other", constellationName(0))
    }

    @Test
    fun `lab has 14 unique features starting with info`() {
        val ids = features.map { it.id }
        assertEquals(14, ids.size)
        assertEquals(14, ids.toSet().size)
        assertEquals("info", ids.first())
    }
}
