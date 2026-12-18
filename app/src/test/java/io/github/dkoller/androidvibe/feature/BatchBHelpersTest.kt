package io.github.dkoller.androidvibe.feature

import io.github.dkoller.androidvibe.feature.bleheart.parseHeartRate
import io.github.dkoller.androidvibe.feature.hce.CardApdu
import io.github.dkoller.androidvibe.feature.hce.hexToBytes
import io.github.dkoller.androidvibe.feature.mobile.networkTypeName
import io.github.dkoller.androidvibe.feature.wifiscan.wifiChannel
import io.github.dkoller.androidvibe.feature.wifiscan.wifiSecurity
import io.github.dkoller.androidvibe.lab.features
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchBHelpersTest {
    @Test
    fun `heart rate measurement 8 and 16 bit`() {
        assertEquals(72, parseHeartRate(byteArrayOf(0x00, 72)))
        assertEquals(300, parseHeartRate(byteArrayOf(0x01, 0x2C, 0x01)))
        assertNull(parseHeartRate(byteArrayOf()))
        assertNull(parseHeartRate(byteArrayOf(0x01, 0x2C)))
    }

    @Test
    fun `wifi channels`() {
        assertEquals(1, wifiChannel(2412))
        assertEquals(6, wifiChannel(2437))
        assertEquals(13, wifiChannel(2472))
        assertEquals(14, wifiChannel(2484))
        assertEquals(36, wifiChannel(5180))
        assertEquals(165, wifiChannel(5825))
        assertEquals(1, wifiChannel(5955))
        assertNull(wifiChannel(1000))
    }

    @Test
    fun `wifi security labels`() {
        assertEquals("WPA3", wifiSecurity("[RSN-SAE-CCMP][ESS]"))
        assertEquals("WPA3", wifiSecurity("[WPA2-SAE-CCMP][ESS]"))
        assertEquals("WPA3", wifiSecurity("[RSN-EAP-SUITE-B-192-GCMP-256][ESS]"))
        assertEquals("WPA2/WPA3", wifiSecurity("[WPA2-PSK-CCMP][RSN-PSK+SAE-CCMP][ESS]"))
        assertEquals("Enhanced Open", wifiSecurity("[RSN-OWE-CCMP][ESS]"))
        assertEquals("WPA2", wifiSecurity("[RSN-PSK-CCMP][ESS]"))
        assertEquals("WPA2", wifiSecurity("[WPA2-PSK-CCMP][ESS]"))
        assertEquals("WPA2", wifiSecurity("[RSN-FT/PSK-CCMP][ESS]"))
        assertEquals("WPA", wifiSecurity("[WPA-PSK-TKIP][ESS]"))
        assertEquals("WEP", wifiSecurity("[WEP][ESS]"))
        assertEquals("WAPI", wifiSecurity("[WAPI-PSK-SMS4][ESS]"))
        assertEquals("WPA3", wifiSecurity("[RSN-EAP_SUITE_B_192-GCMP-256][ESS]"))
        assertEquals("open", wifiSecurity("[ESS]"))
    }

    @Test
    fun `mobile network type names`() {
        assertEquals("LTE (4G)", networkTypeName(13))
        assertEquals("5G (NR)", networkTypeName(20))
        assertEquals("HSPA+ (3G)", networkTypeName(15))
        assertEquals("EDGE (2G)", networkTypeName(2))
        assertEquals("unknown", networkTypeName(0))
    }

    @Test
    fun `card emulation answers select and rejects other commands`() {
        assertArrayEquals(byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00, 0x07, 0xF0.toByte(), 0x01, 0x02, 0x03, 0x04, 0x05, 0x06), hexToBytes("00A4040007F0010203040506"))
        val reply = CardApdu.respond(hexToBytes("00A4040007F0010203040506"))
        assertEquals("Hello from AndroidVibe", String(reply.copyOfRange(0, reply.size - 2), Charsets.UTF_8))
        assertArrayEquals(byteArrayOf(0x90.toByte(), 0x00), reply.copyOfRange(reply.size - 2, reply.size))
        assertArrayEquals(byteArrayOf(0x6A, 0x82.toByte()), CardApdu.respond(hexToBytes("00A4040007A0000000041010")))
        assertArrayEquals(byteArrayOf(0x6D, 0x00), CardApdu.respond(hexToBytes("00B0000000")))
    }

    @Test
    fun `batch B features present`() {
        val ids = features.map { it.id }
        assertTrue(ids.containsAll(listOf("qr", "video", "hce", "wifidirect")))
    }
}
