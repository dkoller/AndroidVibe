package io.github.dkoller.androidvibe.feature.fpgesture

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.FingerprintGestureController
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GestureState(val connected: Boolean = false, val available: Boolean = false, val last: String? = null, val count: Int = 0)

object FingerprintGestures {
    private val _state = MutableStateFlow(GestureState())
    val state: StateFlow<GestureState> = _state.asStateFlow()

    /** True only while the lab screen is visible; the service captures swipes only then. */
    val wanted = MutableStateFlow(false)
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

    private var scope: CoroutineScope? = null
    private var capturing = false

    override fun onServiceConnected() {
        FingerprintGestures.update { it.copy(connected = true) }
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main).also { s ->
            s.launch { FingerprintGestures.wanted.collect(::setCapturing) }
        }
    }

    /** Takes over fingerprint swipes only while wanted, so the phone's own swipe gestures work otherwise. */
    private fun setCapturing(on: Boolean) {
        if (on == capturing) return
        capturing = on
        val info = serviceInfo ?: return
        info.flags = if (on) {
            info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FINGERPRINT_GESTURES
        } else {
            info.flags and AccessibilityServiceInfo.FLAG_REQUEST_FINGERPRINT_GESTURES.inv()
        }
        serviceInfo = info
        val controller = fingerprintGestureController
        if (on) {
            controller.registerFingerprintGestureCallback(callback, null)
            FingerprintGestures.update { it.copy(available = controller.isGestureDetectionAvailable) }
        } else {
            controller.unregisterFingerprintGestureCallback(callback)
        }
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        setCapturing(false)
        scope?.cancel()
        scope = null
        FingerprintGestures.update { it.copy(connected = false) }
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit
}
