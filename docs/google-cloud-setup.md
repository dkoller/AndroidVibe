# Google Cloud setup for sign-in

One-time setup, about 10 minutes, free (no billing account, no credit card).
Works in a phone browser; if a page looks cramped, switch the browser to "Desktop site".

You need two values from this app:

| What | Value |
|---|---|
| Package name | `io.github.dkoller.androidvibe` |
| SHA-1 certificate fingerprint | `78:DF:96:B9:94:D8:79:61:76:AC:45:FA:74:E1:C2:88:47:A6:5A:C5` |

## 1. Create a project

1. Open [Create a Google Cloud project](https://console.cloud.google.com/projectcreate).
2. Project name: **AndroidVibe**. Leave the rest. Tap **Create**.
3. Make sure **AndroidVibe** is the selected project at the top of the page from now on.

## 2. Set up the sign-in screen

1. Open [Google Auth Platform](https://console.cloud.google.com/auth/overview) and tap **Get started**.
2. App name: **AndroidVibe**. User support email: your Gmail address. **Next**.
3. Audience: **External**. **Next**.
4. Contact email: your Gmail address. **Next**, agree to the policy, **Create**.

## 3. Allow your account

1. Open [Audience](https://console.cloud.google.com/auth/audience).
2. Leave the publishing status on **Testing**. (Testing is free and needs no review by Google.)
3. Under **Test users**, tap **Add users**, enter your Gmail address, **Save**.

Family later: add their Gmail addresses here too (up to 100).

## 4. Register the Android app

1. Open [Clients](https://console.cloud.google.com/auth/clients) and tap **Create client**.
2. Application type: **Android**. Name: **AndroidVibe Android**.
3. Package name and SHA-1: the two values from the table above.
4. **Create**.

## 5. Create the web client ID

The app needs this ID to ask Google for your name and photo.

1. Back in [Clients](https://console.cloud.google.com/auth/clients), tap **Create client** again.
2. Application type: **Web application**. Name: **AndroidVibe Web**. Leave the URL fields empty.
3. **Create**. Copy the **Client ID** (ends in `.apps.googleusercontent.com`).
4. Send that Client ID to Claude. It isn't secret; it goes into `gradle.properties`.

## If sign-in fails

- "Developer console is not set up correctly": the package name or SHA-1 in step 4 doesn't match. Check both.
- "No Google account found on this phone": add your Google account in the phone's Settings → Accounts.
- Changes in the console can take a few minutes to take effect.
