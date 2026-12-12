package io.github.dkoller.androidvibe.feature.usb

fun usbClassName(usbClass: Int): String = when (usbClass) {
    0x00 -> "per interface"
    0x01 -> "audio"
    0x02 -> "communication"
    0x03 -> "HID (keyboard, mouse, gamepad)"
    0x06 -> "camera / imaging"
    0x07 -> "printer"
    0x08 -> "mass storage"
    0x09 -> "hub"
    0x0E -> "video"
    0xE0 -> "wireless"
    0xEF -> "miscellaneous"
    0xFF -> "vendor specific"
    else -> "class $usbClass"
}
