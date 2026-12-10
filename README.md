# AndroidVibe

A playground to exercise vibe coding for an Android app.

Right now it's a hello-world app: sign in with Google and it greets you by name, with your email and profile photo.

## Install on your phone

1. On the phone, open **[Download androidvibe.apk](https://github.com/dkoller/AndroidVibe/releases/download/latest/androidvibe.apk)**.
2. Open the downloaded file. The first time, Android asks to allow installs from your browser: allow it.
   If Google Play Protect says the app is blocked or unknown, tap **More details → Install anyway**.
3. Updates: download and open the file again; it installs over the old version.

Every push to `main` builds a new APK on GitHub and replaces the file behind that link.

## Setup (once)

- Sign-in needs a free Google Cloud setup: see [Google Cloud setup](docs/google-cloud-setup.md).
- The APK is signed with a fixed key stored in the repo's GitHub Actions secrets
  (`SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`).
  Google sign-in is tied to that key, so don't change it.

## Tech

Kotlin, Jetpack Compose, Credential Manager (Sign in with Google), Coil. Built and tested by GitHub Actions.
