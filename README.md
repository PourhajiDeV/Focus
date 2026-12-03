# Focus

An offline, Huawei-compatible Android focus & app-lock application built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

## Features

- **100% Offline & Private**: Zero `INTERNET` permission and no Google Play Services (GMS) dependency—works seamlessly on Huawei (EMUI / HarmonyOS) and all Android 8.0+ devices.
- **Phone & SMS Only Lock**: During an active focus session, only the device's default Phone/Dialer and SMS apps remain accessible; opening any other app brings up the Focus Lock screen.
- **Alarm-Style Focus Scheduler**: Schedule recurring or one-time focus alarms with sound, vibration, snooze (5 min), and automatic boot rescheduling.
- **Cancellable with Local History**: Sessions can be ended early with an optional note. All completed and cancelled sessions are saved locally in SQLite with daily stats and streaks.
- **Offline Share Cards**: Generate and share a turquoise PNG summary card of any session or daily progress via the Android Share Sheet.
- **Bilingual (Persian RTL & English LTR)**: Defaults to Persian (with Jalali dates) and includes an in-app language switch in Settings.
- **Turquoise Theme**: Dark (Midnight Turquoise) and Light (Seafoam Turquoise) themes using vector icons only.

## Tech Stack

- **Language**: Kotlin 2.0.21
- **UI**: Jetpack Compose + Material 3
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
