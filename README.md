# Focus

An offline-first, Huawei-compatible Android focus & app-lock application built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

## Features

- **Interactive Tactile Timer Dial**: Drag directly around the circular dial (with haptic feedback) or use `-5 / +5` steppers and multiples-of-5/10 presets (`15m`, `25m`, `50m`, `1h`, `1:30h`, `2h`, `3h`), with live end-time preview and a customizable **Daily Goal** progress bar.
- **Phone & SMS Only Lock**: During an active focus session, only the device's default Phone/Dialer and SMS apps remain accessible; opening any other app brings up the Focus Lock screen.
- **Alarm-Style Focus Scheduler**: Schedule recurring or one-time focus alarms with sound, vibration, snooze (5 min), and automatic boot rescheduling.
- **Cancellable with Local History**: Sessions can be ended early with an optional note. All completed and cancelled sessions are saved locally in SQLite with daily stats and streaks.
- **Offline Share Cards**: Generate and share a turquoise PNG summary card of any session or daily progress via the Android Share Sheet.
- **Bilingual (English Default + Persian RTL)**: Instant live toggle between English (default) and Persian RTL (with **Vazirmatn** typography and Jalali dates).
- **Turquoise Theme**: Dark (Midnight Turquoise) and Light (Seafoam Turquoise) themes using vector icons only.
- **In-App GitHub Updater**: Offline-first by design; when the user taps **Check for Updates** in Settings, Focus checks GitHub Releases and asks permission before downloading and launching the APK installer.

## Tech Stack

- **Language**: Kotlin 2.0.21
- **UI**: Jetpack Compose + Material 3 + Vazirmatn Persian font
- **Database**: Local SQLite (`SQLiteOpenHelper`) + `StateFlow`
- **Scheduling & Locking**: `AlarmManager`, `UsageStatsManager`, `SYSTEM_ALERT_WINDOW`, Foreground Services

## Build

```bash
./gradlew assembleDebug
./gradlew assembleRelease
```

## Huawei Setup Notes

On Huawei/EMUI devices, open **Settings** inside the app and enable:
1. **Usage Access**
2. **Display Over Other Apps**
3. **Exact Alarms** & **Notifications**
4. **App Launch / Battery Optimization**: Set to *Manage manually* (Auto-launch, Secondary launch, Run in background).
