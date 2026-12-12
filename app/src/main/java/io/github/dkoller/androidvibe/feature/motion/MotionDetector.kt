package io.github.dkoller.androidvibe.feature.motion

enum class MotionKind { SHAKE, FALL }

/**
 * Feed acceleration magnitude in g (1 g at rest).
 * Shake: 3 separate peaks above 2.5 g within 1 s. Fall: ≥150 ms below 0.3 g, then a peak above 2.5 g within 1 s.
 */
class MotionDetector {
    private val peaks = ArrayDeque<Long>()
    private var aboveThreshold = false
    private var freeFallStart: Long? = null
    private var freeFallEnded: Long? = null

    fun feed(timeMs: Long, g: Float): MotionKind? {
        if (g < FREE_FALL_G) {
            if (freeFallStart == null) freeFallStart = timeMs
        } else {
            val start = freeFallStart
            if (start != null && timeMs - start >= MIN_FREE_FALL_MS) freeFallEnded = timeMs
            freeFallStart = null
        }
        // Free fall still ongoing at this sample also counts as ended for the impact check.
        val fallStart = freeFallStart
        if (fallStart != null && timeMs - fallStart >= MIN_FREE_FALL_MS) freeFallEnded = timeMs

        val rising = g > PEAK_G && !aboveThreshold
        aboveThreshold = g > PEAK_G
        if (!rising) return null

        val fell = freeFallEnded
        if (fell != null && timeMs - fell <= IMPACT_WINDOW_MS) {
            freeFallEnded = null
            peaks.clear()
            return MotionKind.FALL
        }
        peaks.addLast(timeMs)
        while (peaks.isNotEmpty() && timeMs - peaks.first() > SHAKE_WINDOW_MS) peaks.removeFirst()
        if (peaks.size >= 3) {
            peaks.clear()
            return MotionKind.SHAKE
        }
        return null
    }

    private companion object {
        const val PEAK_G = 2.5f
        const val FREE_FALL_G = 0.3f
        const val MIN_FREE_FALL_MS = 150L
        const val IMPACT_WINDOW_MS = 1_000L
        const val SHAKE_WINDOW_MS = 1_000L
    }
}
