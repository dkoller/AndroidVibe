package io.github.dkoller.androidvibe.feature.auto

import androidx.compose.runtime.Composable
import io.github.dkoller.androidvibe.lab.Note
import io.github.dkoller.androidvibe.lab.ScreenColumn
import io.github.dkoller.androidvibe.lab.SectionTitle

@Composable
fun AutoScreen() {
    ScreenColumn {
        Note("AndroidVibe shows a small info screen (greeting, time, phone battery) on Android Auto.")
        SectionTitle("Make it appear in the car (once)")
        Note("Android Auto hides apps not installed from the Play Store until you allow them:")
        Note("1. Open the Android Auto settings on the phone (Settings → Connected devices → Android Auto).")
        Note("2. Scroll down and tap \"Version\" 10 times, confirm the developer-mode prompt.")
        Note("3. Tap ⋮ (top right) → Developer settings → turn on \"Unknown sources\".")
        Note("4. Connect to the car. AndroidVibe appears in the app launcher. Some cars need the app to be enabled under \"Customise launcher\".")
        Note("No car at hand? Google's \"Desktop Head Unit\" emulator shows the same on a computer.")
    }
}
