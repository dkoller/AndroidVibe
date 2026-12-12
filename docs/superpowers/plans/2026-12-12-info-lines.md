# Info Lines Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Show Built / Started / Now / Location lines under "Hello, world!".

**Architecture:** Pure formatting functions in `info/InfoFormat.kt` (unit-tested). A lifecycle-aware `LocationTracker` wraps FusedLocationProvider + Geocoder and exposes a `StateFlow<LocationState>`. An `InfoLines` composable ticks the clock and requests permission. Build time/number come from CI env into `BuildConfig`.

**Tech Stack:** as in the hello-google plan, plus `com.google.android.gms:play-services-location:21.3.0`.

**Spec:** `docs/superpowers/specs/2026-12-12-info-lines-design.md`

## Global Constraints

- Formats: Built `dd.MM.yyyy HH:mm (build N)`, Started/Now `dd.MM.yyyy HH:mm:ss`, phone's default time zone.
- Location text: `Zürich, Switzerland · 47.3769, 8.5417`; coordinates 4 decimals with a dot (`Locale.ROOT`).
- Location only while the activity is at least STARTED; interval 10 000 ms, `Priority.PRIORITY_BALANCED_POWER_ACCURACY`.
- Labels exactly: `Built`, `Started`, `Now`, `Location`.
- Google sign-in remains off (unchanged code path).
- Builds/tests run only in GitHub Actions (push branch `info-lines`, read result with `gh run list` / `gh run view --log`).

## Review Focus

1. Permission denied with "don't ask again" → "Ask again" opens the app's system settings instead of doing nothing.
2. Location switched off in phone settings → line says "turned off on this phone", not "searching…" forever.
3. Offline / Geocoder error or empty result → coordinates only, no crash.
4. Rotation → Started unchanged, clock and location keep running.
5. App in background → location updates stop; resume on return.

---

### Task 1: Formatting and build info

**Files:**
- Create: `app/src/main/java/io/github/dkoller/androidvibe/info/InfoFormat.kt`
- Test: `app/src/test/java/io/github/dkoller/androidvibe/info/InfoFormatTest.kt`
- Modify: `app/build.gradle.kts`, `.github/workflows/build.yml` (nothing needed if env is read by Gradle; see Step 3)

**Interfaces:**
- Produces:
  - `sealed interface LocationState { data object Searching; data object PermissionDenied; data object TurnedOff; data class Known(val latitude: Double, val longitude: Double, val place: String?) }`
  - `fun formatBuilt(buildTimeMillis: Long, buildNumber: Int, zone: ZoneId): String` — `0`/`0` means local build → `"local build"`.
  - `fun formatTime(millis: Long, zone: ZoneId): String`
  - `fun formatPlace(locality: String?, country: String?): String?`
  - `fun formatLocation(state: LocationState): String`
  - `BuildConfig.BUILD_TIME_MILLIS: Long`, `BuildConfig.BUILD_NUMBER: Int`

- [ ] **Step 1: Failing tests** (`zone = ZoneId.of("Europe/Zurich")`, `t = 1765480440000L` = 2025-12-11T19:14:00Z):
  - `formatBuilt shows local time and build number`: `formatBuilt(t, 12, zone) == "11.12.2025 20:14 (build 12)"`
  - `formatBuilt local build`: `formatBuilt(0, 0, zone) == "local build"`
  - `formatTime has seconds`: `formatTime(t + 5_000, zone) == "11.12.2025 20:14:05"`
  - `formatPlace both`: `("Zürich","Switzerland") → "Zürich, Switzerland"`; `(null,"Switzerland") → "Switzerland"`; `("Zürich",null) → "Zürich"`; `(null,null) → null`; blank strings count as null.
  - `formatLocation known with place`: `Known(47.37689, 8.54169, "Zürich, Switzerland") → "Zürich, Switzerland · 47.3769, 8.5417"`
  - `formatLocation known without place`: `Known(-33.9, 151.2, null) → "-33.9000, 151.2000"`
  - `formatLocation states`: `Searching → "searching…"`, `PermissionDenied → "permission denied"`, `TurnedOff → "turned off on this phone"`
- [ ] **Step 2:** Push; expected: CI compile failure on unresolved names.
- [ ] **Step 3:** Implement. In `app/build.gradle.kts`: `val buildNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 0`; `versionCode = maxOf(buildNumber, 1)`; `versionName = "0.$buildNumber"`; `buildConfigField("long", "BUILD_TIME_MILLIS", "${if (buildNumber > 0) System.currentTimeMillis() else 0}L")`; `buildConfigField("int", "BUILD_NUMBER", "$buildNumber")`. Also bump `actions/setup-java` to `@v5`.
- [ ] **Step 4:** Push; expected: green, all tests PASSED.

### Task 2: Location tracker

**Files:**
- Create: `app/src/main/java/io/github/dkoller/androidvibe/info/LocationTracker.kt`
- Modify: `app/src/main/AndroidManifest.xml` (`ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`), `gradle/libs.versions.toml`, `app/build.gradle.kts`

**Interfaces:**
- Consumes: `LocationState`, `formatPlace`.
- Produces: `class LocationTracker(context: Context) : DefaultLifecycleObserver` with `val state: StateFlow<LocationState>` and `fun refresh()` (re-check permission/settings and restart updates).

- [ ] **Step 1:** Implement: on `onStart` → if no permission `PermissionDenied`; else if `LocationManagerCompat.isLocationEnabled` false → `TurnedOff`; else request updates (interval/priority from Global Constraints; also `lastLocation` for a fast first value). On each fix emit `Known(lat, lon, previousPlaceIfSameSpot)` then reverse-geocode on `Dispatchers.IO` (API 33+: `getFromLocation(lat, lon, 1, listener)`; older: sync call in try/catch `IOException`) and emit with `formatPlace(locality ?: subAdminArea, countryName)`. Skip geocoding if moved < 200 m since last lookup. `onStop` → remove updates. No unit test (Android services); covered by Review Focus 2,3,5 and the phone check.
- [ ] **Step 2:** Push; expected: green.

### Task 3: Screen

**Files:**
- Create: `app/src/main/java/io/github/dkoller/androidvibe/AndroidVibeApp.kt` (`Application`, records `startMillis` in `onCreate`; register in manifest `android:name=".AndroidVibeApp"`)
- Create: `app/src/main/java/io/github/dkoller/androidvibe/info/InfoLines.kt`
- Modify: `MainActivity.kt` (the "Hello, world!" branch shows `Hello, world!` then `InfoLines`)

**Interfaces:**
- Consumes: Task 1 formatters, `LocationTracker`.
- Produces: `object AppStart { var millis: Long }`; `@Composable fun InfoLines(startMillis: Long, location: LocationState, onAskPermission: () -> Unit)`.

- [ ] **Step 1:** `InfoLines`: 4 rows label/value (label column `labelMedium`, value `bodyLarge`), `now` from `produceState` that updates every 1 000 ms aligned to the next full second. Under Location, when `PermissionDenied`, a `TextButton("Ask again")`; when `TurnedOff`, `TextButton("Open location settings")` (→ `Settings.ACTION_LOCATION_SOURCE_SETTINGS`).
- [ ] **Step 2:** `MainActivity`: `LocationTracker` created once per activity and added as lifecycle observer; permission via `registerForActivityResult(RequestMultiplePermissions)` asked once on first launch (`savedInstanceState == null`); after result → `tracker.refresh()`. "Ask again": if `shouldShowRequestPermissionRationale` is false and permission was already denied once → open `ACTION_APPLICATION_DETAILS_SETTINGS` for the package; else request again. On `onResume` call `tracker.refresh()` (returns from settings).
- [ ] **Step 3:** Push; expected: green; merge to `main` with owner's OK; owner installs and checks the Review Focus items.
