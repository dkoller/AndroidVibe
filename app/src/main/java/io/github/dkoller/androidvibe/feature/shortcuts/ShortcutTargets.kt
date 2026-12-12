package io.github.dkoller.androidvibe.feature.shortcuts

class ShortcutTarget(val id: String, val label: String)

/** Lab screens offered as long-press shortcuts on the app icon. */
val SHORTCUT_TARGETS = listOf(
    ShortcutTarget("torch", "Flashlight"),
    ShortcutTarget("qr", "QR scanner"),
    ShortcutTarget("info", "Info"),
    ShortcutTarget("spectrum", "Tuner"),
)
