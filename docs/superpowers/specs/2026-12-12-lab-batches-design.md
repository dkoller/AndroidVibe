# Lab batches A–C (design)

## Intent
The owner wants every phone feature an app can reach in the lab. Big steps; Claude merges and publishes each
batch once built, tested and reviewed (owner approved). The owner has a Wear OS watch: add a companion watch app.

## Batches
- A, hardware and sensing: steps, display, haptics, fingerprint gestures, magnet/Hall, heart rate, infrared,
  hardware buttons, USB, game controller, stylus, foldables, external displays, ultrasound proximity,
  sound recognition, spectrum & tuner, shake/fall, UWB.
- B, camera/media/connectivity: QR, video & slow motion, camera details, audio, text recognition,
  face/object detection, translation, mobile network, Wi-Fi scan, BLE heart-rate connection, Wi-Fi Direct,
  NFC card emulation.
- C, system: widget, quick-settings tile, alarm/timer, background work, calendar & contacts (read), share
  target, clipboard/dark mode/language/accessibility, picture-in-picture, app shortcuts, do-not-disturb,
  screen time, Health Connect, Android Auto, Wear OS companion.
- Out: digital car key, wallet passes, satellite messaging (not open to hobby apps).

## Rules (same as the lab)
Permission per screen when opened; clear text for missing/off hardware; nothing leaves the phone; hardware stops
when the screen is left or backgrounded; pure helpers unit-tested, hardware checked on the phone.
Features where the platform offers no public API (e.g. Hall cover sensor, UWB ranging without a partner device)
show what *is* available and explain the limit.

## My calls
- Lab list gets section headers. Key/gamepad events reach screens through a small `InputEvents` hub fed by
  MainActivity. Sound recognition uses MediaPipe's on-device YAMNet model, downloaded by CI at build time.
