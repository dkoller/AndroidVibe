# Hello Google Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A one-screen Android app that signs in with Google and greets the owner by name, with email and photo, built and published as an APK by GitHub Actions.

**Architecture:** Single-activity Jetpack Compose app. An `AuthClient` interface hides Credential Manager; a `HelloViewModel` turns `AuthResult`s into screen state; `HelloScreen` renders it. GitHub Actions runs unit tests, builds a release APK signed with a fixed key from repo secrets, and on `main` replaces the asset on a rolling `latest` release.

**Tech Stack:** Kotlin 2.2.0, AGP 8.11.1, Gradle 8.14.3 (wrapper), Compose BOM 2025.06.01, androidx.activity:activity-compose 1.10.1, androidx.lifecycle:lifecycle-viewmodel-compose 2.9.1, androidx.credentials:credentials + credentials-play-services-auth 1.5.0, com.google.android.libraries.identity.googleid:googleid 1.1.1, io.coil-kt.coil3:coil-compose + coil-network-okhttp 3.2.0, JUnit 4.13.2, kotlinx-coroutines-test 1.10.2. If CI rejects a version, bump to the nearest stable that resolves; record it in the commit message.

**Spec:** `docs/superpowers/specs/2026-12-10-hello-google-design.md`

## Global Constraints

- Package / applicationId: `io.github.dkoller.androidvibe`. minSdk 26, target/compileSdk 35 (36 if AGP requires).
- Completely free: no paid services, no billing account; repo stays public.
- No server, no token verification, nothing persisted by the app except what Credential Manager keeps.
- No Google data scopes (Calendar, Drive, Gmail) in this plan.
- Signing key never committed. Secrets: `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`. `*.jks` / `*.keystore` already gitignored.
- Web client ID lives in `gradle.properties` as `GOOGLE_WEB_CLIENT_ID` (not a secret), exposed as `BuildConfig.GOOGLE_WEB_CLIENT_ID`.
- This workspace cannot reach Google/Gradle repositories: every build and test runs in GitHub Actions. "Run" below means push the branch and read the workflow result with `gh run list --branch hello-google -L1` / `gh run view <id> --log-failed`.
- Commits on branch `hello-google`; merge to `main` only in Task 5, after the owner confirms.

## Review Focus

1. Owner dismisses the Google sign-in sheet → back to the signed-out screen with the button, no error text, no crash.
2. No Google account on the phone (or none authorized yet) on first launch → silent sign-in quietly fails to the button; an interactive attempt shows "No Google account found on this phone."
3. `GOOGLE_WEB_CLIENT_ID` empty (setup not done yet) → screen says "Google sign-in isn't set up yet." instead of crashing.
4. Account without a display name or photo → greeting falls back to the email; avatar shows a placeholder initial.
5. No network during sign-in → "Sign-in failed: <reason>" and the button still works for a retry.

---

### Task 1: Project skeleton and CI

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.properties`, `gradle/wrapper/gradle-wrapper.jar`
- Create: `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values/themes.xml`, `app/src/main/res/drawable/ic_launcher_foreground.xml`, `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- Create: `app/src/main/java/io/github/dkoller/androidvibe/MainActivity.kt`
- Create: `app/src/test/java/io/github/dkoller/androidvibe/SmokeTest.kt`
- Create: `.github/workflows/build.yml`

**Interfaces:**
- Produces: Gradle module `:app`; version catalog aliases used by later tasks; `BuildConfig.GOOGLE_WEB_CLIENT_ID: String` (from `gradle.properties`, default empty); workflow that runs `./gradlew testDebugUnitTest assembleRelease`.

- [ ] **Step 1:** Generate the wrapper offline: `/opt/gradle-8.14.3/bin/gradle wrapper --gradle-version 8.14.3 --distribution-type bin` (with an empty `settings.gradle.kts`). Expected: `gradlew` and `gradle/wrapper/*` exist.
- [ ] **Step 2:** Write `SmokeTest.smokeTest()` asserting `assertEquals("io.github.dkoller.androidvibe", BuildConfig.APPLICATION_ID)`.
- [ ] **Step 3:** Write the Gradle files (Compose enabled, `buildConfig = true`, `buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${project.findProperty("GOOGLE_WEB_CLIENT_ID") ?: ""}\"")`, `testOptions.unitTests.isReturnDefaultValues = true`), manifest with `INTERNET` permission, Material 3 theme, simple vector launcher icon, and `MainActivity` showing `Text("Hello, world!")`.
- [ ] **Step 4:** Write `.github/workflows/build.yml`: on `push` (all branches) and `workflow_dispatch`; `ubuntu-latest`, `actions/setup-java@v4` (temurin 17), `gradle/actions/setup-gradle@v4`; run `./gradlew testDebugUnitTest assembleRelease`; upload `app/build/outputs/apk/release/*.apk` as artifact `androidvibe-apk`. (Release publishing and signing come in Task 2; until then `assembleRelease` yields an unsigned APK, which is fine.)
- [ ] **Step 5:** Commit and push: `git push -u origin hello-google` (use `-c push.negotiate=true`). Expected: workflow green, `SmokeTest` passed, artifact present.

---

### Task 2: Fixed signing key and release publishing

**Files:**
- Modify: `app/build.gradle.kts` (signingConfig `release`)
- Modify: `.github/workflows/build.yml`

**Interfaces:**
- Produces: release APK signed with the fixed key whenever the four secrets exist; on `main`, a GitHub release tagged `latest` whose asset `androidvibe.apk` is replaced each push; the key's SHA-1 fingerprint (needed in Task 5).

- [ ] **Step 1:** Generate the key in a scratch dir outside the repo: `keytool -genkeypair -v -keystore /home/claude/keys/androidvibe.jks -alias androidvibe -keyalg RSA -keysize 2048 -validity 10000` with random 24-char passwords, `-dname "CN=AndroidVibe"`. Record SHA-1 via `keytool -list -v`.
- [ ] **Step 2:** Set the four secrets with `gh secret set <NAME> -R dkoller/AndroidVibe` (keystore as base64). If GitHub refuses, stop and give the owner exact steps; continue with the rest.
- [ ] **Step 3:** `signingConfigs.release` reads env `SIGNING_KEYSTORE_PATH`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`; `buildTypes.release.signingConfig` is set only when `SIGNING_KEYSTORE_PATH` is present. `isMinifyEnabled = false`.
- [ ] **Step 4:** Workflow: before Gradle, decode `SIGNING_KEYSTORE_BASE64` to `$RUNNER_TEMP/release.jks` and export the env vars (skip if secret empty). Add `permissions: contents: write`. On `refs/heads/main` only: copy the APK to `androidvibe.apk`, then `gh release view latest || gh release create latest --title "Latest build" --notes "Built from main"` and `gh release upload latest androidvibe.apk --clobber`.
- [ ] **Step 5:** Push. Expected: green; in the log, `apksigner verify --print-certs` (add as a workflow step) prints the SHA-1 from Step 1.

---

### Task 3: Sign-in state logic (pure, tested)

**Files:**
- Create: `app/src/main/java/io/github/dkoller/androidvibe/auth/UserProfile.kt`
- Create: `app/src/main/java/io/github/dkoller/androidvibe/auth/AuthClient.kt`
- Create: `app/src/main/java/io/github/dkoller/androidvibe/ui/HelloViewModel.kt`
- Test: `app/src/test/java/io/github/dkoller/androidvibe/auth/UserProfileTest.kt`
- Test: `app/src/test/java/io/github/dkoller/androidvibe/ui/HelloViewModelTest.kt`

**Interfaces:**
- Produces:
  - `data class UserProfile(val email: String, val displayName: String?, val photoUrl: String?)` with `val greetingName: String` (= `displayName?.takeIf { it.isNotBlank() } ?: email`) and `val initial: String` (first char of `greetingName`, uppercased).
  - `sealed interface AuthResult { data class Success(val profile: UserProfile); data object Cancelled; data object NoAccount; data object NotConfigured; data class Failed(val reason: String) }`
  - `interface AuthClient { suspend fun signInSilently(): AuthResult; suspend fun signIn(): AuthResult; suspend fun signOut() }`
  - `sealed interface HelloState { data object Loading; data class SignedOut(val message: String?); data class SignedIn(val profile: UserProfile) }`
  - `class HelloViewModel(private val auth: AuthClient) : ViewModel` with `val state: StateFlow<HelloState>`, `fun start()`, `fun onSignInClicked()`, `fun onSignOutClicked()`.
- Messages (exact): NoAccount → `"No Google account found on this phone."`; NotConfigured → `"Google sign-in isn't set up yet."`; Failed(r) → `"Sign-in failed: $r"`; Cancelled → `null`.

- [ ] **Step 1: Write failing tests**
  - `UserProfileTest`: `greetingName uses display name` ("Ada Lovelace"); `greetingName falls back to email when name null` and `when name blank` ("   "); `initial is uppercase first letter` ("ada@x.ch", null → "A").
  - `HelloViewModelTest` (with `FakeAuthClient` returning queued results, `StandardTestDispatcher` set as Main):
    - `start with silent success shows SignedIn`
    - `start with silent failure shows SignedOut without message` (for each of Cancelled, NoAccount, Failed("x"): silent attempt never shows a message)
    - `sign in cancelled shows SignedOut with null message`
    - `sign in with no account shows no-account message`
    - `sign in not configured shows setup message` (also from `start()`: NotConfigured shows the message even silently)
    - `sign in failure shows reason and allows retry` (Failed("offline") then Success → SignedIn)
    - `sign out calls client and shows SignedOut null`
- [ ] **Step 2:** Push; expected: CI fails on compilation of the new tests.
- [ ] **Step 3:** Implement the types and `HelloViewModel` (state starts `Loading`; `start()` runs `signInSilently()` once; launch in `viewModelScope`).
- [ ] **Step 4:** Push; expected: all tests green.
- [ ] **Step 5:** Commit (`feat: sign-in state logic`).

---

### Task 4: Google sign-in and the Hello screen

**Files:**
- Create: `app/src/main/java/io/github/dkoller/androidvibe/auth/GoogleAuthClient.kt`
- Create: `app/src/main/java/io/github/dkoller/androidvibe/ui/HelloScreen.kt`
- Modify: `app/src/main/java/io/github/dkoller/androidvibe/MainActivity.kt`
- Test: `app/src/test/java/io/github/dkoller/androidvibe/auth/GoogleAuthClientTest.kt`

**Interfaces:**
- Consumes: Task 3 types; `BuildConfig.GOOGLE_WEB_CLIENT_ID`.
- Produces: `class GoogleAuthClient(private val activity: ComponentActivity, private val webClientId: String) : AuthClient`; top-level `internal fun mapGetCredentialException(e: GetCredentialException): AuthResult`; `@Composable fun HelloScreen(state: HelloState, onSignIn: () -> Unit, onSignOut: () -> Unit)`.

- [ ] **Step 1: Write failing tests** in `GoogleAuthClientTest`: `GetCredentialCancellationException` → `Cancelled`; `NoCredentialException` → `NoAccount`; `GetCredentialUnknownException("boom")` → `Failed("boom")`; null message → `Failed("unknown error")`; `blank web client id returns NotConfigured` (call `signIn()` and `signInSilently()` via `runTest` with `webClientId = ""`; must return before touching Credential Manager).
- [ ] **Step 2:** Push; expected: compile failure.
- [ ] **Step 3:** Implement `GoogleAuthClient`: `signInSilently()` uses `GetGoogleIdOption(filterByAuthorizedAccounts = true, autoSelectEnabled = true, serverClientId = webClientId)`; `signIn()` uses `GetSignInWithGoogleOption.Builder(webClientId).build()`; parse `GoogleIdTokenCredential.createFrom(credential.data)` when `credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL` into `UserProfile(id, displayName, profilePictureUri?.toString())`; any other credential type → `Failed("unexpected credential")`; `signOut()` calls `clearCredentialState(ClearCredentialStateRequest())`.
- [ ] **Step 4:** `HelloScreen`: centered column. Loading → progress indicator. SignedOut → title "AndroidVibe", optional message text, button "Sign in with Google". SignedIn → 96dp circular Coil `AsyncImage` of `photoUrl` (placeholder: circle with `initial`), "Hello, ${greetingName}!", email, text button "Sign out". `MainActivity` builds the ViewModel with a factory around `GoogleAuthClient(this, BuildConfig.GOOGLE_WEB_CLIENT_ID)` and calls `start()` once (`savedInstanceState == null`).
- [ ] **Step 5:** Push; expected: green, APK artifact built.
- [ ] **Step 6:** Commit (`feat: Google sign-in and hello screen`).

---

### Task 5: Google Cloud setup, merge, and real-phone check

**Files:**
- Create: `docs/google-cloud-setup.md`
- Modify: `README.md`, `gradle.properties`

- [ ] **Step 1:** Write `docs/google-cloud-setup.md`, phone-browser friendly, numbered: open console.cloud.google.com → create project "AndroidVibe" (no billing) → Google Auth Platform / OAuth consent screen: External, app name, support email, **Testing**, add owner as test user → Clients: create **Android** client (package `io.github.dkoller.androidvibe`, SHA-1 from Task 2) → create **Web application** client → copy the Web client ID and send it to Claude. Note: add family later as test users (max 100).
- [ ] **Step 2:** README: what the app is, install link `https://github.com/dkoller/AndroidVibe/releases/download/latest/androidvibe.apk`, "allow install from unknown sources" note, link to setup doc.
- [ ] **Step 3:** Owner does the setup and sends the Web client ID; set `GOOGLE_WEB_CLIENT_ID=<id>` in `gradle.properties`; commit.
- [ ] **Step 4:** With owner's OK, merge `hello-google` into `main` and push. Expected: workflow green; release `latest` has `androidvibe.apk`.
- [ ] **Step 5:** Owner installs from the link and checks: sign-in shows name/email/photo; relaunch stays signed in; sign-out returns to the button; cancelling the sheet shows no error.
