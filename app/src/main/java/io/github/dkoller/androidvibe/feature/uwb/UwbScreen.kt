package io.github.dkoller.androidvibe.feature.uwb

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.ValueRow

@Composable
fun UwbScreen() {
    val has = LocalContext.current.packageManager.hasSystemFeature("android.hardware.uwb")
    ScreenColumn {
        ValueRow("UWB chip", if (has) "yes" else "no")
        if (has) {
            Note("Your phone has ultra-wideband. Measuring distance needs a second UWB device running a matching app and a way to exchange keys first (e.g. over Bluetooth), so there's nothing to measure with the phone alone.")
            Note("Android uses UWB for things like Nearby Share direction, digital car keys and finding tags.")
        } else {
            Note("Ultra-wideband is in some high-end phones (Pixel Pro, Galaxy S Ultra/Plus, Fold). It measures distance and direction to other UWB devices to within centimetres.")
        }
    }
}
