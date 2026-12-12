package io.github.dkoller.androidvibe.feature.infrared

import android.content.Context
import android.hardware.ConsumerIrManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.ValueRow

private const val CARRIER_HZ = 38_000

private val samsung = listOf("Power" to 0xE0E040BFL, "Volume +" to 0xE0E0E01FL, "Volume −" to 0xE0E0D02FL, "Mute" to 0xE0E0F00FL)
private val lg = listOf("Power" to 0x20DF10EFL, "Volume +" to 0x20DF40BFL, "Volume −" to 0x20DFC03FL, "Mute" to 0x20DF906FL)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InfraredScreen() {
    val ir = LocalContext.current.getSystemService(Context.CONSUMER_IR_SERVICE) as ConsumerIrManager?
    var sent by remember { mutableStateOf<String?>(null) }
    ScreenColumn {
        if (ir == null || !ir.hasIrEmitter()) {
            Note("This phone has no infrared blaster. Some Xiaomi, Redmi, POCO, Huawei and older Samsung/LG phones have one at the top edge.")
            return@ScreenColumn
        }
        ValueRow("Frequencies", ir.carrierFrequencies?.joinToString(", ") { "${it.minFrequency / 1000}–${it.maxFrequency / 1000} kHz" } ?: "unknown")
        Note("Point the top of the phone at the TV, from up to a few metres.")
        fun send(name: String, pattern: IntArray) {
            sent = try {
                ir.transmit(CARRIER_HZ, pattern)
                "Sent: $name"
            } catch (e: Exception) {
                "Failed: ${e.message}"
            }
        }
        SectionTitle("Samsung TV")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            samsung.forEach { (name, code) -> OutlinedButton(onClick = { send("Samsung $name", samsungPattern(code)) }) { Text(name) } }
        }
        SectionTitle("LG TV")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            lg.forEach { (name, code) -> OutlinedButton(onClick = { send("LG $name", necPattern(code)) }) { Text(name) } }
        }
        sent?.let { Note(it) }
    }
}
