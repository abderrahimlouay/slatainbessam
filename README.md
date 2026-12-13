# Prayer Reminder

An offline Android app that reminds you of the five daily prayers with a short tone, a vibration or a silent notification. It never plays the adhan. The default location is Aïn Bessem (Bouira, Algeria) and the default calculation method is the Algerian Ministry of Religious Affairs convention.

Available in Arabic, French and English, with full right-to-left support.

**Download:** https://abderrahimlouay.github.io/slatainbessam/ (Android 8.0+). The page lives in `docs/` and is served by GitHub Pages; the APK is attached to each [GitHub Release](https://github.com/abderrahimlouay/slatainbessam/releases) as `PrayerReminder-X.Y.Z.apk` (and as `PrayerReminder.apk`, for older links to `releases/latest`).

### Publishing a new version

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. `./gradlew assembleRelease`, then install `app/build/outputs/apk/release/app-release.apk` on a phone and send a test reminder.
3. Copy the APK to two files, `PrayerReminder-X.Y.Z.apk` and `PrayerReminder.apk`, then `gh release create vX.Y.Z PrayerReminder-X.Y.Z.apk PrayerReminder.apk`.
4. In `docs/index.html`, update the version, size and SHA-256, and replace every `1.1.0` (the download links and file names included) with the new version. The page links to the exact versioned file, so a phone can never open an older `PrayerReminder.apk` left in Downloads, and the download always matches the checksum shown.

## Features

- **Offline prayer times** computed on the device with the [Adhan](https://github.com/batoulapps/adhan-java) library. No network access.
- **Per-prayer reminders**: each prayer has its own mode (ring + vibrate, ring, vibrate or silent), tone, vibration pattern, an optional early reminder (5–30 min before) and a manual time correction (±30 min). Sunrise is shown but off by default.
- **Quick toggle**: tap a prayer's mode icon on the home screen to cycle through the modes.
- **Friday**: Dhuhr is called Jumu’ah, and an optional setting keeps every reminder silent on Friday morning until Jumu’ah.
- **Do Not Disturb** is respected by default. An optional setting can override it once the user grants Do Not Disturb access.
- **Snooze** from the notification (5 min by default).
- **Monthly timetable**, **Hijri date** (with a ±2 day correction for local moon sighting) and a **Qibla compass**.
- **Location**: a built-in list of 26 Algerian cities (all of Bouira wilaya plus the major cities), or the device's coarse location.
- **Home-screen widget** showing the next prayer and its time.
- **Next prayer countdown**: an ongoing, silent notification (a Live Update on Android 16+) counting down to the adhan, then to the iqama, with the adhan-to-iqama gap set per prayer in Settings. The system draws the countdown, so the app wakes only at each adhan and iqama.
- **Reliability screen**: checks notifications, exact alarms, battery restrictions and Do Not Disturb access, with manufacturer-specific advice for aggressive battery savers.
- Light, dark and system themes, optional dynamic color and Arabic-Indic digits.

## Requirements

| | |
|---|---|
| Min SDK | 26 (Android 8.0) |
| Target SDK | 35 (see [Target SDK](#target-sdk)) |
| Compile SDK | 37.1 |
| JDK | 17 |
| Android Gradle Plugin | 9.3.1 |
| Kotlin | 2.4.20 |

## Build and run

```bash
./gradlew assembleDebug            # debug APK → app/build/outputs/apk/debug/
./gradlew installDebug             # install on a connected device
./gradlew assembleRelease          # minified release APK, signed with the debug key
./gradlew bundleRelease            # Play Store bundle
```

### Release signing

Release builds are signed with the key named in `keystore.properties` at the project root. That file and the keystore are **not** in git:

```properties
storeFile=/absolute/path/to/prayerreminder-release.jks
storePassword=…
keyAlias=prayerreminder
keyPassword=…
```

Keep a backup of the keystore and its password somewhere safe. Without them you can never publish an update that installs over existing copies. If `keystore.properties` is missing, `assembleRelease` falls back to the debug key; never publish such an APK.

Always test the **release** APK on a device before publishing: R8 minification can break things the debug build never shows.

## Tests and checks

```bash
./gradlew testDebugUnitTest             # unit tests: prayer times, reminder modes, next-reminder search, Qibla, Hijri
./gradlew connectedDebugAndroidTest     # on-device tests (notification channels); needs a device or emulator
./gradlew lintDebug                     # lint fails the build on errors
```

## Project layout

Single `:app` module, Kotlin, Jetpack Compose, Hilt.

```
app/src/main/java/com/blueprintdesign/prayerreminder/
├── domain/          Pure Kotlin, unit-tested
│   ├── model/       Settings, prayers, reminder modes, tones
│   ├── calc/        Prayer times, Qibla, Hijri date
│   └── reminder/    Which reminder comes next, and what it should do (Friday / DND rules)
├── data/            Settings (DataStore, one JSON document), city list, location, compass, reliability checks
├── alarm/           Exact-alarm scheduling and receivers (alarm, boot / time change, notification actions)
├── notification/    Channels, notifications, a short foreground service that plays the tone
├── widget/          Glance home-screen widget
├── ui/              Compose screens: onboarding, home, timetable, settings, location, reliability, Qibla
└── di/              Hilt module
```

### How reminders fire

1. `ReminderScheduler` finds the next reminder (main or early) across today and tomorrow and arms a single exact alarm with `setExactAndAllowWhileIdle`, so it fires during Doze.
2. When it fires, `PrayerAlarmReceiver` hands it to `ReminderDispatcher`, which applies the Friday and Do Not Disturb rules (`ModeResolver`). A silent reminder is just a notification. Otherwise it starts `ReminderService`, a short foreground service that plays the tone on the alarm stream and vibrates, then stops. Reminders delivered very late (phone off, clock changed) are skipped.
3. The next alarm is armed straight away. Boot, time, time-zone and settings changes, and every app start, reschedule too.

Notification channels are created one per mode, so each mode's sound and vibration stay fixed. Users can still change them in system settings.

## Permissions

| Permission | Why |
|---|---|
| `POST_NOTIFICATIONS` | Show reminders (asked during onboarding on Android 13+). |
| `SCHEDULE_EXACT_ALARM` (≤ Android 12L) / `USE_EXACT_ALARM` (Android 13+) | Fire reminders at the exact prayer time. |
| `RECEIVE_BOOT_COMPLETED` | Reschedule after a reboot. |
| `FOREGROUND_SERVICE`, `WAKE_LOCK`, `VIBRATE` | Play the short tone and vibrate reliably while the screen is off. |
| `POST_PROMOTED_NOTIFICATIONS` | Show the next-prayer countdown as a Live Update (status-bar chip) on Android 16+. Normal permission, no prompt. |
| `ACCESS_NOTIFICATION_POLICY` | Optional: override Do Not Disturb. Granted by the user in system settings. |
| `ACCESS_COARSE_LOCATION` | Optional: "Use my current location". City-level accuracy is enough. |

### Play policy

Google Play restricts `USE_EXACT_ALARM` to apps whose core function needs precise alarms, and asks for a declaration in the Play Console. Prayer-time reminders are the core function of this app, so state that in the declaration. If Play refuses it, remove `USE_EXACT_ALARM` and drop `android:maxSdkVersion` from `SCHEDULE_EXACT_ALARM`. The app already handles the user turning exact alarms off: it falls back to inexact alarms and flags the problem on the reliability screen.

## Target SDK

`targetSdk` is held at **35** on purpose, while the app compiles against SDK 37. Lint's `OldTargetApi` check is disabled in `app/build.gradle.kts` for this reason.

Raising it is a deliberate change, not routine maintenance. Before you do, review the platform behaviour changes for the new level (alarms, foreground services, notifications, edge-to-edge) and recheck on real devices that reminders still fire on time with the screen off.

## Languages

Strings live in `res/values` (English), `res/values-fr` and `res/values-ar`. The in-app language picker uses per-app locales (`generateLocaleConfig`). Language splits are turned off in the bundle so every language ships to every device, which the picker needs.
