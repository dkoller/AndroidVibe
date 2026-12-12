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
import io.github.dkoller.androidvibe.feature.buttons.ButtonsScreen
import io.github.dkoller.androidvibe.feature.display.DisplayScreen
import io.github.dkoller.androidvibe.feature.displays.ExternalDisplaysScreen
import io.github.dkoller.androidvibe.feature.fold.FoldScreen
import io.github.dkoller.androidvibe.feature.fpgesture.FingerprintGestureScreen
import io.github.dkoller.androidvibe.feature.gamepad.GamepadScreen
import io.github.dkoller.androidvibe.feature.haptics.HapticsScreen
import io.github.dkoller.androidvibe.feature.heartrate.HeartRateScreen
import io.github.dkoller.androidvibe.feature.infrared.InfraredScreen
import io.github.dkoller.androidvibe.feature.magnet.MagnetScreen
import io.github.dkoller.androidvibe.feature.motion.MotionScreen
import io.github.dkoller.androidvibe.feature.soundid.SoundIdScreen
import io.github.dkoller.androidvibe.feature.spectrum.SpectrumScreen
import io.github.dkoller.androidvibe.feature.steps.StepsScreen
import io.github.dkoller.androidvibe.feature.stylus.StylusScreen
import io.github.dkoller.androidvibe.feature.ultrasound.UltrasoundScreen
import io.github.dkoller.androidvibe.feature.usb.UsbScreen
import io.github.dkoller.androidvibe.feature.uwb.UwbScreen
import io.github.dkoller.androidvibe.feature.audio.AudioScreen
import io.github.dkoller.androidvibe.feature.bleheart.BleHeartScreen
import io.github.dkoller.androidvibe.feature.cameradetails.CameraDetailsScreen
import io.github.dkoller.androidvibe.feature.hce.CardScreen
import io.github.dkoller.androidvibe.feature.mobile.MobileScreen
import io.github.dkoller.androidvibe.feature.ocr.OcrScreen
import io.github.dkoller.androidvibe.feature.qr.QrScreen
import io.github.dkoller.androidvibe.feature.translate.TranslateScreen
import io.github.dkoller.androidvibe.feature.video.VideoScreen
import io.github.dkoller.androidvibe.feature.vision.VisionScreen
import io.github.dkoller.androidvibe.feature.wifidirect.WifiDirectScreen
import io.github.dkoller.androidvibe.feature.wifiscan.WifiScanScreen
import io.github.dkoller.androidvibe.feature.alarm.AlarmScreen
import io.github.dkoller.androidvibe.feature.auto.AutoScreen
import io.github.dkoller.androidvibe.feature.background.BackgroundScreen
import io.github.dkoller.androidvibe.feature.dnd.DndScreen
import io.github.dkoller.androidvibe.feature.health.HealthScreen
import io.github.dkoller.androidvibe.feature.personal.PersonalScreen
import io.github.dkoller.androidvibe.feature.pip.PipScreen
import io.github.dkoller.androidvibe.feature.screentime.ScreenTimeScreen
import io.github.dkoller.androidvibe.feature.share.ShareScreen
import io.github.dkoller.androidvibe.feature.shortcuts.ShortcutsScreen
import io.github.dkoller.androidvibe.feature.system.SystemScreen
import io.github.dkoller.androidvibe.feature.tile.TileScreen
import io.github.dkoller.androidvibe.feature.watch.WatchScreen
import io.github.dkoller.androidvibe.feature.widget.WidgetScreen
import io.github.dkoller.androidvibe.info.InfoScreen

class Feature(
    val id: String,
    val title: String,
    val subtitle: String,
    val section: String = BASICS,
    val content: @Composable () -> Unit,
)

const val BASICS = "Basics"
const val HARDWARE = "Hardware & sensing"
const val MEDIA = "Camera, media & AI"
const val CONNECT = "Connectivity"
const val SYSTEM = "System & integrations"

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
    Feature("steps", "Steps", "Step counter and detector", HARDWARE) { StepsScreen() },
    Feature("display", "Screen", "Size, refresh rate, HDR, brightness", HARDWARE) { DisplayScreen() },
    Feature("haptics", "Haptics", "Fine vibration effects", HARDWARE) { HapticsScreen() },
    Feature("fpgesture", "Fingerprint gestures", "Swipe on the sensor", HARDWARE) { FingerprintGestureScreen() },
    Feature("magnet", "Magnet / Hall", "Detect magnets and covers", HARDWARE) { MagnetScreen() },
    Feature("heartrate", "Heart rate", "Built-in heart rate sensor", HARDWARE) { HeartRateScreen() },
    Feature("infrared", "Infrared remote", "Control a TV", HARDWARE) { InfraredScreen() },
    Feature("buttons", "Buttons", "Volume and headset buttons", HARDWARE) { ButtonsScreen() },
    Feature("usb", "USB devices", "Things plugged into USB-C", HARDWARE) { UsbScreen() },
    Feature("gamepad", "Game controller", "Sticks, triggers, buttons", HARDWARE) { GamepadScreen() },
    Feature("stylus", "Touch & stylus", "Pressure, tilt, drawing", HARDWARE) { StylusScreen() },
    Feature("fold", "Foldable", "Fold state and hinge angle", HARDWARE) { FoldScreen() },
    Feature("displays", "External displays", "TV, monitor, casting", HARDWARE) { ExternalDisplaysScreen() },
    Feature("ultrasound", "Ultrasound", "Proximity with speaker + mic", HARDWARE) { UltrasoundScreen() },
    Feature("soundid", "Sound recognition", "What's that sound? (on-device AI)", HARDWARE) { SoundIdScreen() },
    Feature("spectrum", "Spectrum & tuner", "Frequencies and musical notes", HARDWARE) { SpectrumScreen() },
    Feature("motion", "Shake & fall", "Detect shakes and drops", HARDWARE) { MotionScreen() },
    Feature("uwb", "Ultra-wideband", "Precise distance chip", HARDWARE) { UwbScreen() },
    Feature("qr", "QR & barcode scanner", "Read codes with the camera", MEDIA) { QrScreen() },
    Feature("video", "Video", "Record video, slow-motion modes", MEDIA) { VideoScreen() },
    Feature("cameradetails", "Camera details", "Lenses, zoom, sensor", MEDIA) { CameraDetailsScreen() },
    Feature("audio", "Audio", "Voice memo, speaker vs earpiece, volume", MEDIA) { AudioScreen() },
    Feature("ocr", "Text from camera", "Read printed text (on-device AI)", MEDIA) { OcrScreen() },
    Feature("vision", "Faces & objects", "Detect faces and things (on-device AI)", MEDIA) { VisionScreen() },
    Feature("translate", "Translate", "Detect and translate languages offline", MEDIA) { TranslateScreen() },
    Feature("mobile", "Mobile network", "Operator, 4G/5G, signal", CONNECT) { MobileScreen() },
    Feature("wifiscan", "Wi-Fi scan", "All networks nearby", CONNECT) { WifiScanScreen() },
    Feature("bleheart", "Bluetooth heart rate", "Connect a chest strap or band", CONNECT) { BleHeartScreen() },
    Feature("wifidirect", "Wi-Fi Direct", "Phone to phone without a router", CONNECT) { WifiDirectScreen() },
    Feature("hce", "Phone as NFC card", "Let another phone read this one", CONNECT) { CardScreen() },
    Feature("widget", "Home-screen widget", "Battery and time on the home screen", SYSTEM) { WidgetScreen() },
    Feature("tile", "Quick-settings tile", "Own button in the pull-down panel", SYSTEM) { TileScreen() },
    Feature("alarm", "Alarm & timer", "Rings even when the app is closed", SYSTEM) { AlarmScreen() },
    Feature("background", "Background work", "Jobs Android runs on its own", SYSTEM) { BackgroundScreen() },
    Feature("personal", "Calendar & contacts", "Next appointments, contact count", SYSTEM) { PersonalScreen() },
    Feature("share", "Share", "Share to and from other apps", SYSTEM) { ShareScreen() },
    Feature("system", "System info", "Phone, settings, clipboard, accessibility", SYSTEM) { SystemScreen() },
    Feature("pip", "Picture-in-picture", "Floating mini window", SYSTEM) { PipScreen() },
    Feature("shortcuts", "App shortcuts", "Long-press menu on the icon", SYSTEM) { ShortcutsScreen() },
    Feature("dnd", "Do not disturb", "Read and switch it", SYSTEM) { DndScreen() },
    Feature("screentime", "Screen time", "Today's app usage", SYSTEM) { ScreenTimeScreen() },
    Feature("health", "Health Connect", "Steps, heart rate, sleep", SYSTEM) { HealthScreen() },
    Feature("auto", "Android Auto", "AndroidVibe in the car", SYSTEM) { AutoScreen() },
    Feature("watch", "Watch app", "Wear OS companion", SYSTEM) { WatchScreen() },
)
