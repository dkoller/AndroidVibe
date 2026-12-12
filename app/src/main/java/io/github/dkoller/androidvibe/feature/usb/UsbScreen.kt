package io.github.dkoller.androidvibe.feature.usb

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.usb.UsbManager
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle
import io.github.dkoller.androidvibe.lab.rememberLive

private data class UsbRow(val title: String, val details: String)

@Composable
fun UsbScreen() {
    val context = LocalContext.current
    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)) {
        ScreenColumn { Note("This phone can't act as a USB host.") }
        return
    }
    val usb = context.getSystemService(Context.USB_SERVICE) as UsbManager
    val devices = rememberLive {
        usb.deviceList.values.map { d ->
            val name = listOfNotNull(runCatching { d.manufacturerName }.getOrNull(), runCatching { d.productName }.getOrNull())
                .joinToString(" ").ifBlank { d.deviceName }
            val classes = (0 until d.interfaceCount).map { usbClassName(d.getInterface(it).interfaceClass) }.distinct()
            UsbRow(
                name,
                "ID %04X:%04X · %s · %s".format(d.vendorId, d.productId, usbClassName(d.deviceClass), classes.joinToString(", ")),
            )
        }
    }
    ScreenColumn {
        Note("Plug in a USB stick, keyboard, mouse, game controller or MIDI keyboard (with a USB-C adapter if needed). The list updates by itself.")
        SectionTitle("Connected (${devices.size})")
        if (devices.isEmpty()) Note("Nothing connected.")
        devices.forEach { Text("${it.title}\n${it.details}") }
    }
}
