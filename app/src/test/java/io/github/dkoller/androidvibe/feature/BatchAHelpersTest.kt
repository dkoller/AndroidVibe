package io.github.dkoller.androidvibe.feature

import io.github.dkoller.androidvibe.feature.infrared.necPattern
import io.github.dkoller.androidvibe.feature.infrared.samsungPattern
import io.github.dkoller.androidvibe.feature.motion.MotionDetector
import io.github.dkoller.androidvibe.feature.motion.MotionKind
import io.github.dkoller.androidvibe.feature.spectrum.dominantFrequency
import io.github.dkoller.androidvibe.feature.spectrum.goertzelPower
import io.github.dkoller.androidvibe.feature.spectrum.noteName
import io.github.dkoller.androidvibe.feature.usb.usbClassName
import io.github.dkoller.androidvibe.lab.features
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

private fun sine(freq: Double, rate: Int = 44_100, n: Int = 8192) =
    ShortArray(n) { (sin(2 * PI * freq * it / rate) * 12_000).toInt().toShort() }

class BatchAHelpersTest {
    @Test
    fun `samsung ir pattern`() {
        val p = samsungPattern(0xE0E040BFL)
        assertEquals(67, p.size)
        assertEquals(4500, p[0]); assertEquals(4500, p[1])
        assertEquals(560, p[2]); assertEquals(1690, p[3]) // first bit is 1
        assertEquals(560, p.last())
    }

    @Test
    fun `nec ir pattern`() {
        val p = necPattern(0x20DF10EFL)
        assertEquals(67, p.size)
        assertEquals(9000, p[0]); assertEquals(4500, p[1])
        assertEquals(560, p[3]) // first bit of 0x20... is 0
    }

    @Test
    fun `usb class names`() {
        assertEquals("audio", usbClassName(0x01))
        assertEquals("HID (keyboard, mouse, gamepad)", usbClassName(0x03))
        assertEquals("mass storage", usbClassName(0x08))
        assertEquals("hub", usbClassName(0x09))
        assertEquals("video", usbClassName(0x0E))
        assertEquals("vendor specific", usbClassName(0xFF))
        assertEquals("per interface", usbClassName(0))
        assertEquals("class 42", usbClassName(42))
    }

    @Test
    fun `goertzel finds the right tone`() {
        val s = sine(1000.0)
        assertTrue(goertzelPower(s, 44_100, 1000.0) > 100 * goertzelPower(s, 44_100, 3000.0))
    }

    @Test
    fun `dominant frequency of a sine`() {
        assertEquals(440.0, dominantFrequency(sine(440.0), 44_100), 2.0)
        assertEquals(1234.0, dominantFrequency(sine(1234.0), 44_100), 2.0)
    }

    @Test
    fun `note names`() {
        assertEquals("A4", noteName(440.0).name); assertEquals(0, noteName(440.0).cents)
        assertEquals("C4", noteName(261.63).name); assertEquals(0, noteName(261.63).cents)
        assertEquals("A4", noteName(450.0).name); assertEquals(39, noteName(450.0).cents)
    }

    @Test
    fun `shake needs three peaks within a second`() {
        val d = MotionDetector()
        assertNull(d.feed(0, 1f))
        assertNull(d.feed(100, 3f)); assertNull(d.feed(150, 1f))
        assertNull(d.feed(300, 3f)); assertNull(d.feed(350, 1f))
        assertEquals(MotionKind.SHAKE, d.feed(500, 3f))
    }

    @Test
    fun `a long spike counts once`() {
        val d = MotionDetector()
        assertNull(d.feed(0, 3f)); assertNull(d.feed(50, 3f)); assertNull(d.feed(100, 3f))
    }

    @Test
    fun `free fall then impact is a fall`() {
        val d = MotionDetector()
        assertNull(d.feed(0, 1f))
        assertNull(d.feed(100, 0.1f)); assertNull(d.feed(200, 0.1f)); assertNull(d.feed(300, 0.1f))
        assertEquals(MotionKind.FALL, d.feed(400, 3.5f))
    }

    @Test
    fun `batch A features present`() {
        val ids = features.map { it.id }
        assertTrue(ids.containsAll(listOf("steps", "display", "haptics", "uwb", "soundid")))
    }
}
