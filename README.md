# Android Security Monitor

A privacy-first Android security indicator monitor built with Kotlin, Jetpack Compose, Android SQLite and WorkManager. It is an indicator tool, not a full antivirus product and does not guarantee malware detection.

## Current capabilities
- Local checks for a small set of root indicators, test-keys, screen-lock state, ADB and Developer Options.
- Overview of launchable apps and their package metadata / granted permissions. It does not use `QUERY_ALL_PACKAGES`.
- Optional WorkManager checks (approximately every 12 hours; Android may delay them).
- Duplicate-alert suppression and scan alert history stored in an app-private SQLite database.
- Lightweight monitoring settings stored locally in Android SharedPreferences.
- In-app privacy explanation and local-data deletion.

## Build
- JDK 17 recommended.
- Android SDK Platform 36 and Build Tools installed.
- Gradle 8.13.
- Run `gradle testDebugUnitTest assembleDebug` from the project root.
- APK output: `app/build/outputs/apk/debug/app-debug.apk`.

The GitHub Actions workflow runs unit tests and builds debug and release APKs, then uploads them as workflow artifacts. The release APK is unsigned unless a release signing configuration is supplied.

## Signing
Do not commit keystores or passwords. For a production release, configure a protected signing setup using GitHub Actions secrets or Android Studio's signed bundle wizard. Keep the keystore and recovery backup secure.

## Privacy policy
See `PRIVACY_POLICY.md`. Replace the developer/contact placeholders and publish the policy at a stable public HTTPS URL before store submission.

## Known limitations
- Root checks are heuristic and cannot reliably detect every root method, especially hidden or temporary root.
- App visibility is limited to launchable apps returned by Android package visibility rules.
- Play Protect status is not queried because there is no supported public API used here.
- The app does not perform signature reputation checks, cloud malware scanning, or filesystem-wide scanning.
- No crash analytics SDK is included; this avoids sending diagnostic data to a third party. Device-local crash diagnostics can be collected with Android Studio Logcat during testing.
