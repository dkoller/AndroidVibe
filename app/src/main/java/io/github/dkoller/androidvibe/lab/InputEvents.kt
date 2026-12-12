package io.github.dkoller.androidvibe.lab

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class KeyInfo(val keyCode: Int, val down: Boolean, val device: String?, val fromGamepad: Boolean)

/** Copy of a joystick event's axes (MotionEvents are recycled after dispatch, so never keep them). */
data class StickInfo(val device: String?, val axes: Map<Int, Float>)

private val STICK_AXES = listOf(
    MotionEvent.AXIS_X, MotionEvent.AXIS_Y, MotionEvent.AXIS_Z, MotionEvent.AXIS_RZ,
    MotionEvent.AXIS_LTRIGGER, MotionEvent.AXIS_RTRIGGER, MotionEvent.AXIS_HAT_X, MotionEvent.AXIS_HAT_Y,
    MotionEvent.AXIS_BRAKE, MotionEvent.AXIS_GAS,
)

/** Key and controller events from MainActivity, for the Buttons and Game controller screens. */
object InputEvents {
    /** While true, keys (except Back) go only to the lab screen, e.g. volume keys don't change the volume. */
    @Volatile var captureKeys = false

    private val _keys = MutableSharedFlow<KeyInfo>(extraBufferCapacity = 64)
    val keys: SharedFlow<KeyInfo> = _keys.asSharedFlow()
    private val _sticks = MutableSharedFlow<StickInfo>(extraBufferCapacity = 64)
    val sticks: SharedFlow<StickInfo> = _sticks.asSharedFlow()

    /** Returns true if the event was consumed. */
    fun onKey(event: KeyEvent): Boolean {
        val gamepad = event.source and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD
        if (event.action == KeyEvent.ACTION_DOWN || event.action == KeyEvent.ACTION_UP) {
            _keys.tryEmit(KeyInfo(event.keyCode, event.action == KeyEvent.ACTION_DOWN, event.device?.name, gamepad))
        }
        return captureKeys && event.keyCode != KeyEvent.KEYCODE_BACK
    }

    fun onGenericMotion(event: MotionEvent): Boolean {
        if (event.source and InputDevice.SOURCE_JOYSTICK != InputDevice.SOURCE_JOYSTICK) return false
        _sticks.tryEmit(StickInfo(event.device?.name, STICK_AXES.associateWith { event.getAxisValue(it) }))
        return captureKeys
    }
}
