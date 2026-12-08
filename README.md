# DV Hideout Android

Android app wrapper for **https://darkvenom.eu.cc/**. Package: `eu.darkvenom.hideout`.

## Get a compiled APK using GitHub Actions (no Android Studio required)

1. Create a new GitHub repository (for example, `dv-hideout-android`).
2. Extract this ZIP and upload **the contents of the `DVHideoutAndroid` folder** to the repository root. Make sure `.github/workflows/build-apk.yml` is included. If uploading through GitHub's website, enable viewing hidden files or upload the `.github` folder too.
3. Open the repository's **Actions** tab. Select **Build DV Hideout APK** and press **Run workflow**. (A push to `main` or `master` also starts a build.)
4. Wait for the workflow to finish successfully. Open the completed run and download the **DV-Hideout-debug-apk** artifact. Extract it; the installable file is `app-debug.apk`.
5. Transfer `app-debug.apk` to your Android phone and install it. Android may ask you to allow installation from that file manager/browser.

The workflow compiles the APK on GitHub's Android build environment. This ChatGPT runtime does not contain the Android SDK/Gradle installation and cannot resolve external package hosts, so it cannot compile the binary directly here.

## Firebase push notifications

The project includes Firebase Cloud Messaging client code. To enable it, register Android package `eu.darkvenom.hideout` in your Firebase project, download `google-services.json`, and place it in `app/` before uploading/building. Enable Firebase Cloud Messaging. A trusted backend must send messages; never embed service-account credentials in the APK. Without Firebase configuration, the app still builds, but native FCM push is not activated.

## Included app features

- DV Hideout WebView loading the HTTPS website
- Splash screen and launcher icon
- File chooser / website uploads
- Download Manager integration
- Full-screen web content
- Android back navigation
- Offline/retry page
- Optional Firebase Cloud Messaging integration

Website web-push and native Firebase push are separate systems.
