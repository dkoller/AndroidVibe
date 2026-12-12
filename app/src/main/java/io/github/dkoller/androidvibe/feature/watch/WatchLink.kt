package io.github.dkoller.androidvibe.feature.watch

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.flow.MutableStateFlow

const val PATH_PING = "/androidvibe/ping"
const val PATH_BUZZ = "/androidvibe/buzz"

/** Last message from the watch app (memory only). */
object WatchInbox { val last = MutableStateFlow<String?>(null) }

/** Receives pings from the AndroidVibe watch app. */
class PhoneWearListener : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        if (event.path == PATH_PING) WatchInbox.last.value = String(event.data, Charsets.UTF_8)
    }
}
