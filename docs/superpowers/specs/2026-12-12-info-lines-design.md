# Info lines: build time, start time, clock, location (design)

## Intent
The owner wants to see, on the start screen, when the installed app was built, when it was
started, the current time and where the phone is. Playground feature; also makes it obvious
which build is installed.

## Goals
- Under "Hello, world!": four lines — Built (time + build number), Started, Now (ticking every
  second), Location (place name + coordinates, live while the app is on screen).
- Swiss format `dd.MM.yyyy HH:mm` (Built) / `dd.MM.yyyy HH:mm:ss` (Started, Now), phone time zone.

## Non-goals
- No location history, no background location, no map.
- Google sign-in stays off (unchanged).

## Anti-goals
- Location running while the app is not visible (battery).
- Crash or blank screen when permission is denied, offline, or no fix yet.

## Approaches
- **Play services FusedLocationProvider** (picked): free, battery-friendly, fast fix; the phone has
  Play services.
- Framework `LocationManager`: no extra library, but slower fixes and more battery. Rejected.
- Place name via built-in `android.location.Geocoder` (free, needs internet). No alternative
  considered worth it.

## Decided (owner)
- Place name and coordinates: `Zürich, Switzerland · 47.3769, 8.5417`.
- Live updates while the app is open, about every 10 s.

## My calls (approved in conversation)
- Build time and build number injected by GitHub Actions (`GITHUB_RUN_NUMBER`); build number is
  also `versionCode`. Local builds show "local build".
- Start time = process start (switching away and back keeps it; fully closing resets it).
- Permission: fine + coarse requested; approximate is accepted. Denied →
  "Location: permission denied" with a button to ask again.
- Offline / no geocoder result → coordinates only. No fix yet → "Location: searching…".
