package io.github.dkoller.androidvibe.wear

import android.os.VibrationEffect
import android.os.Vibrator
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.flow.MutableStateFlow

object Buzzes { val count = MutableStateFlow(0) }

/** Vibrates when the phone's lab taps "Buzz the watch". */
class WatchListener : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        if (event.path == "/androidvibe/buzz") {
            getSystemService(Vibrator::class.java)?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 200, 120, 200), -1))
            Buzzes.count.value += 1
        }
    }
}
