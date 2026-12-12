package io.github.dkoller.androidvibe.feature.hce

import android.content.pm.PackageManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.ValueRow

@Composable
fun CardScreen() {
    val context = LocalContext.current
    val reads by CardReads.count.collectAsState()
    ScreenColumn {
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_NFC_HOST_CARD_EMULATION)) {
            Note("This phone can't act as an NFC card.")
            return@ScreenColumn
        }
        Note("This phone now also works as a tiny NFC test card. It answers only its own made-up ID (${CardApdu.AID}), so payment and transit cards on the phone are unaffected.")
        Note("To try it: open the NFC screen of AndroidVibe on a second phone and hold the backs together. That phone will show \"${CardApdu.GREETING}\".")
        Text("Read $reads time(s)", style = MaterialTheme.typography.headlineSmall)
        ValueRow("Works when", "screen on (even locked)")
    }
}
