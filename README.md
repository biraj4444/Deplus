# Pocket Screen Android APK

GitHub Actions builds the debug APK from the current project ZIP archive on
pushes and pull requests to `main`. Keep only one project ZIP in the repository.
You can also start a build manually from the
**Actions** tab by running **Build Android APK**.

Download the `pocketscreen-debug-apk` artifact from a successful workflow run.
This debug-signed APK targets Android 36 and is intended for testing and direct
installation, not Play Store publishing.
