package io.github.dkoller.androidvibe.feature.fpgesture

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.FingerprintGestureController
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GestureState(val connected: Boolean = false, val available: Boolean = false, val last: String? = null, val count: Int = 0)

object FingerprintGestures {
    private val _state = MutableStateFlow(GestureState())
    val state: StateFlow<GestureState> = _state.asStateFlow()
    internal fun update(f: (GestureState) -> GestureState) { _state.value = f(_state.value) }
}

private fun gestureName(gesture: Int) = when (gesture) {
    FingerprintGestureController.FINGERPRINT_GESTURE_SWIPE_UP -> "swipe up"
    FingerprintGestureController.FINGERPRINT_GESTURE_SWIPE_DOWN -> "swipe down"
    FingerprintGestureController.FINGERPRINT_GESTURE_SWIPE_LEFT -> "swipe left"
    FingerprintGestureController.FINGERPRINT_GESTURE_SWIPE_RIGHT -> "swipe right"
    else -> "gesture $gesture"
}

/** Only listens for swipes on the fingerprint sensor; reads no screen content. */
class FingerprintGestureService : AccessibilityService() {
    private val callback = object : FingerprintGestureController.FingerprintGestureCallback() {
        override fun onGestureDetected(gesture: Int) {
            FingerprintGestures.update { it.copy(last = gestureName(gesture), count = it.count + 1) }
        }
        override fun onGestureDetectionAvailabilityChanged(available: Boolean) {
            FingerprintGestures.update { it.copy(available = available) }
        }
    }

    override fun onServiceConnected() {
        val controller = fingerprintGestureController
        controller.registerFingerprintGestureCallback(callback, null)
        FingerprintGestures.update { it.copy(connected = true, available = controller.isGestureDetectionAvailable) }
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        fingerprintGestureController.unregisterFingerprintGestureCallback(callback)
        FingerprintGestures.update { it.copy(connected = false) }
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit
}
