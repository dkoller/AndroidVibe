package io.github.dkoller.androidvibe.lab

import androidx.compose.runtime.Composable
import io.github.dkoller.androidvibe.feature.battery.BatteryScreen
import io.github.dkoller.androidvibe.feature.biometric.BiometricScreen
import io.github.dkoller.androidvibe.feature.bluetooth.BluetoothScreen
import io.github.dkoller.androidvibe.feature.camera.CameraScreen
import io.github.dkoller.androidvibe.feature.gps.GpsScreen
import io.github.dkoller.androidvibe.feature.mic.MicScreen
import io.github.dkoller.androidvibe.feature.nfc.NfcScreen
import io.github.dkoller.androidvibe.feature.notify.NotifyScreen
import io.github.dkoller.androidvibe.feature.sensors.SensorsScreen
import io.github.dkoller.androidvibe.feature.speech.SpeechScreen
import io.github.dkoller.androidvibe.feature.torch.TorchScreen
import io.github.dkoller.androidvibe.feature.tts.TtsScreen
import io.github.dkoller.androidvibe.feature.wifi.WifiScreen
import io.github.dkoller.androidvibe.info.InfoScreen

class Feature(val id: String, val title: String, val subtitle: String, val content: @Composable () -> Unit)

val features = listOf(
    Feature("info", "Info", "Build, start time, clock, location") { InfoScreen() },
    Feature("sensors", "Sensors", "Motion, compass, light, distance, pressure") { SensorsScreen() },
    Feature("torch", "Flashlight & vibration", "Torch on/off, vibration patterns") { TorchScreen() },
    Feature("battery", "Battery", "Level, charging, temperature") { BatteryScreen() },
    Feature("camera", "Camera", "Live picture and photo") { CameraScreen() },
    Feature("mic", "Microphone", "Live loudness meter") { MicScreen() },
    Feature("biometric", "Fingerprint / face", "Confirm it's you") { BiometricScreen() },
    Feature("notify", "Notifications", "Send a test notification") { NotifyScreen() },
    Feature("tts", "Speech output", "The phone reads text aloud") { TtsScreen() },
    Feature("speech", "Speech recognition", "Speak and see the text") { SpeechScreen() },
    Feature("nfc", "NFC", "Hold a card to the phone") { NfcScreen() },
    Feature("bluetooth", "Bluetooth", "Nearby devices") { BluetoothScreen() },
    Feature("wifi", "Wi-Fi", "Network, signal, speed") { WifiScreen() },
    Feature("gps", "GPS", "Satellites, accuracy, altitude") { GpsScreen() },
)
