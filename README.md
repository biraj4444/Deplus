# Deplus Android APK

The Android project is stored in [`deplus.zip`](deplus.zip). GitHub Actions builds
the debug APK on pushes and pull requests to `main`, and can also be started
manually from the **Actions** tab with **Build Android APK**.

The current build targets Android 36. To download the APK, open a successful
workflow run and download the `deplus-debug-apk` artifact. Extract the artifact
and install the APK on an Android device. This is a debug-signed APK, intended
for testing and direct installation rather than Play Store publishing.
