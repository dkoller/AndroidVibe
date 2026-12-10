# Hello Google: first AndroidVibe app (design)

## Intent
A personal playground app for vibe coding. The owner doesn't yet know what the app
will become. The first step is a hello-world app that knows his Google account.
Only the owner uses it. It must be completely free, with no server.

## Goals
- Open the app, sign in with Google, see "Hello, <name>" with email and profile photo.
- Stay signed in across launches; a sign-out button.
- Every push to `main` builds an installable APK that the owner can download and install
  straight from his phone (no Android Studio needed).
- Leave the door open to using Google data later (Calendar, Drive, …).

## Non-goals
- No backend, no accounts of our own, no Play Store release.
- No server-side verification of the Google ID token (nothing to protect yet).
- No access to Google data (Calendar, Gmail, Drive) in this step.

## Anti-goals
- Anything that costs money or needs a billing account / credit card.
- Sign-in that breaks with each new build (signing key must stay fixed).

## Approaches
- **A. Sign in with Google via Credential Manager** (picked): name, email, photo.
  Needs a free one-time Google Cloud Console setup (OAuth clients; no billing).
  Google data access can be added later on top (authorization step).
- **B. Device account picker (AccountManager)**: email only, zero setup, but a
  dead end for Google data later. Rejected.

## Decided
- Approach A.
- Personal use only, free, no server.
- APK built by GitHub Actions (repo is public, so Actions are free).
- One fixed signing key, kept in GitHub repository secrets, not in the repo.
- Repo and APK release stay public. Others can install the APK but can't sign in
  unless added as test users. Family may use it in the far future: add them as
  test users (up to 100) then.

## My calls (correct me)
- Kotlin + Jetpack Compose, single screen, minSdk 26, current stable AGP/Kotlin.
- Package name `io.github.dkoller.androidvibe`.
- Credential Manager + `googleid` library. On launch, a silent sign-in with
  previously authorized accounts; otherwise a "Sign in with Google" button.
  Name/email/photo come from the ID token; nothing else is stored.
- Profile photo loaded with Coil.
- CI publishes the APK to a rolling GitHub Release ("latest") on every push to
  `main`, so the phone downloads a plain `.apk` link (workflow artifacts come as
  zips behind a login, which is awkward on a phone).
- I generate the signing keystore and put it in repository secrets myself if
  GitHub lets me; otherwise I give the owner the exact steps.
- OAuth consent screen stays in "Testing" mode with the owner as the test user
  (free, no Google review). Web client ID is not a secret and lives in the
  build config.
- A step-by-step `docs/google-cloud-setup.md` that works from a phone browser.

## Left to the builder
- Exact library versions, project layout, workflow details.
