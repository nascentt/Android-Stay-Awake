# Stay Awake

A small, native Android utility with one main-screen toggle. On Android 15/Samsung S23, a background screen wake lock did not reliably prevent the display from timing out, so the app uses Android's system screen timeout instead.

<img src="docs/images/stay-awake-main-screen.png" alt="Stay Awake main screen with Prevent sleep enabled" width="320">

When you turn the toggle on for the first time, Android opens **Modify system settings** for Stay Awake. Allow that access. While enabled, the app temporarily sets the screen timeout to the longest supported value. Turning the toggle off restores the timeout that was in effect before enabling it, unless you changed the timeout manually while Stay Awake was on.

The Power button and lock-screen security work normally. Keeping the screen on uses more battery. If Android force-stops the app while enabled, reopen it and switch the feature off to restore the previous timeout.

## Build

Requirements:

- JDK 17 or newer (Android Studio's bundled JBR works)
- Android SDK with platform 37 and build tools 37.0.0
- Git Bash on Windows, or a POSIX shell on Linux/macOS

From this directory:

```bash
./gradlew :app:assembleDebug :app:lintDebug
```

Gradle downloads any missing dependencies on the first online build. To build without network access after dependencies are cached, add `--offline`.

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`. The [GitHub Releases page](https://github.com/nascentt/Android-Stay-Awake/releases) includes the installable v1.0 debug-signed APK.

## Install over wireless ADB

1. Enable **Developer options → Wireless debugging** on the phone.
2. Pair from the computer using the pairing address and pairing port displayed on the phone:

   ```bash
   adb pair PHONE_IP:PAIRING_PORT
   ```
3. Connect using the separate ADB address and port shown in Wireless debugging, then install:

   ```bash
   adb connect PHONE_IP:ADB_PORT
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

The app requires the user's approval for Android's `WRITE_SETTINGS` special access to change the screen timeout. This project is a private sideload build and has not been prepared for Play Store distribution.

## License

Project-authored source and documentation are licensed under the [PolyForm Noncommercial License 1.0.0](LICENSE). Third-party components retain their respective licenses.
