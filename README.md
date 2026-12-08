# AI Fitness Tracker

A native, offline Android workout companion. Pick a routine, record sets while you train, and track your progress afterward. The interface uses midnight navy, periwinkle, and lime accents.

## Screens

- **Today:** weekly goal, last workout, and a shortcut to start or resume.
- **Train:** editable Push, Pull, Legs, and Full Body templates; custom routines; live reps and kilograms; last set per exercise; elapsed time and 60/90-second rest timers. In-progress workouts and sets are saved on the device, including when the app closes.
- **Progress:** weekly workout chart, per-lift trends, heaviest completed sets, and session details with total weighted volume. The **Classic workout log** remains available here for older entries and duration-only tracking. Classic entries are stored separately and do not count toward the live-workout goal.
- **AI Coach:** compares completed workout counts for this and last week. An offline linear regression estimates active-day duration once four distinct days are logged in 28 days. The estimate is not a training recommendation or a chat assistant.

## Tech

Java, the Android SDK, XML resources, and SQLite. No account, network permission, analytics, or API key. The app uses local device storage only; uninstalling removes it. The rest timer is an on-screen timer and does not send background notifications.

## Open in Android Studio

1. Clone this repository or download and extract it as a ZIP. In Android Studio, open the folder containing `settings.gradle`.
2. Sync Gradle. Install Android SDK Platform 35 when prompted. Use JDK 17 or a compatible bundled JDK.
3. Select an Android 8.0 (API 26) or newer phone or emulator and press **Run**.
4. To build a debug APK on Windows: `.\gradlew.bat :app:assembleDebug`. Find it at `app/build/outputs/apk/debug/app-debug.apk`.

This repository contains source code only. If you already have a test APK installed, Android can update it only when both builds use the same signing key.

## Testing

Start a Push Day, enter 10 reps and 20 kg, then confirm the set appears and the rest timer starts. Close and reopen to verify resume; finish the session and verify the weekly count and record. In a second completed session, use a higher weight to verify that a new PR is shown. Confirm older duration-only entries are still available under the classic log. There is no demo data on first launch.

Standalone Java checks: `tests/CoachTest.java` and `tests/TrainingTest.java`. The original v1 package ID and classic database are unchanged.

Rebuilt portfolio project; not the original lost source.
