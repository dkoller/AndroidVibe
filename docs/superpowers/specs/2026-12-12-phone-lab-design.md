# Phone lab (design)

## Intent
The owner wants to try out all features of his phone in his own app. Fewer releases, bigger steps.

## Goals
- Start screen = list of features; each opens its own test screen; back returns to the list.
- 14 items: Info (existing screen), Sensors, Flashlight & vibration, Battery, Camera (preview + photo),
  Microphone level, Fingerprint/face, Notifications, Speech output, Speech recognition, NFC,
  Bluetooth (nearby devices), Wi-Fi info, GPS details.

## Non-goals / anti-goals
- No uploads; photos stay in app storage; microphone measures loudness only, records nothing.
- No permission prompts at app start; each screen asks only when opened.
- Never crash on missing hardware or denied permission: say what's missing instead.
- Google sign-in stays off (unchanged path).

## Approaches
- Native Kotlin screens in one app (picked). Owner rejected a web-page shell: wants real phone features.
- Navigation: own small state-based navigation instead of a navigation library (14 flat screens, no deep links).

## Decided (owner)
- The 14 features above in one release; Claude may merge to main and publish once built, tested and reviewed.

## My calls
- Denied permission → explanation + "Ask again" (opens app settings when Android no longer shows the dialog).
- Unit tests for all pure helpers; hardware behaviour checked on the phone with a checklist.
- MainActivity becomes a FragmentActivity (needed by the biometric prompt).
