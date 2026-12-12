package io.github.dkoller.androidvibe.feature.hce

import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object CardReads {
    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()
    internal fun increment() { _count.value += 1 }
}

/** Answers only our own AID (see res/xml/apduservice.xml); payment and transit cards are untouched. */
class LabCardService : HostApduService() {
    override fun processCommandApdu(commandApdu: ByteArray, extras: Bundle?): ByteArray {
        val reply = CardApdu.respond(commandApdu)
        if (commandApdu.contentEquals(CardApdu.SELECT)) CardReads.increment()
        return reply
    }

    override fun onDeactivated(reason: Int) = Unit
}
