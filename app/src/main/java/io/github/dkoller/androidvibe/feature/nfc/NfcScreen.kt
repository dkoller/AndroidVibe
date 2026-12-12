package io.github.dkoller.androidvibe.feature.nfc

import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.nfc.tech.Ndef
import io.github.dkoller.androidvibe.feature.hce.CardApdu
import android.provider.Settings
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.ValueRow
import io.github.dkoller.androidvibe.lab.findActivity
import io.github.dkoller.androidvibe.lab.openSettings
import io.github.dkoller.androidvibe.lab.rememberLive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private class TagInfo(val id: String, val techs: String, val ndef: String?, val time: String, val app: String? = null)

private fun describe(tag: Tag): TagInfo {
    val ndef = Ndef.get(tag)?.let { n ->
        val records = n.cachedNdefMessage?.records.orEmpty()
        "${n.type} · ${records.size} record(s)" +
            records.joinToString("") { "\n  " + String(it.type, Charsets.US_ASCII) }
    }
    // Another phone running AndroidVibe's NFC card answers our own app ID with a greeting.
    val app = IsoDep.get(tag)?.let { iso ->
        runCatching {
            iso.use {
                it.timeout = 1_000
                it.connect()
                val reply = it.transceive(CardApdu.SELECT)
                if (reply.size >= 2 && reply[reply.size - 2] == 0x90.toByte() && reply.last() == 0x00.toByte()) {
                    String(reply.copyOfRange(0, reply.size - 2), Charsets.UTF_8)
                } else null
            }
        }.getOrNull()
    }
    return TagInfo(
        app = app,
        id = toHex(tag.id),
        techs = tag.techList.joinToString(", ") { techName(it) },
        ndef = ndef,
        time = SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(Date()),
    )
}

@Composable
fun NfcScreen() {
    val context = LocalContext.current
    val adapter = remember { NfcAdapter.getDefaultAdapter(context) }
    val enabled = rememberLive { adapter?.isEnabled == true }
    var last by remember { mutableStateOf<TagInfo?>(null) }

    LifecycleResumeEffect(adapter, enabled) {
        val activity = context.findActivity()
        if (adapter != null && enabled) {
            val flags = NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_NFC_V
            adapter.enableReaderMode(activity, { tag -> last = describe(tag) }, flags, null)
        }
        onPauseOrDispose { if (adapter != null && enabled) runCatching { adapter.disableReaderMode(activity) } }
    }

    ScreenColumn {
        when {
            adapter == null -> Note("This phone has no NFC.")
            !enabled -> {
                Note("NFC is turned off.")
                OutlinedButton(onClick = { context.openSettings(Intent(Settings.ACTION_NFC_SETTINGS)) }) { Text("Open NFC settings") }
            }
            else -> {
                Note("Hold a bank card, transit card, NFC tag or another phone to the back of this phone.")
                val tag = last
                if (tag == null) {
                    ValueRow("Card", "waiting…")
                } else {
                    ValueRow("Read at", tag.time)
                    ValueRow("ID", tag.id)
                    ValueRow("Types", tag.techs)
                    tag.ndef?.let { ValueRow("Data", it) }
                    tag.app?.let { ValueRow("Message", it) }
                }
            }
        }
    }
}
