# Focus

An offline-first, Honor/Huawei & Xiaomi compatible Android focus & app-lock application built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

## Features (v1.2.0)

- **Interactive Tactile Timer Dial**: Drag directly around the circular dial (with haptic feedback) or use `-5 / +5` steppers and multiples-of-5/10 presets (`15m`, `25m`, `50m`, `1h`, `1:30h`, `2h`, `3h`), with live end-time preview and a customizable **Daily Goal** progress bar.
- **Optional Pomodoro Cycles**: Switch between **Single** and **Pomodoro Cycles** (both on the Home screen and inside Focus Alarms) with configurable rounds (`2–6`) and break intervals (`5m, 10m, 15m`). Phones automatically unlock during breaks and re-lock for the next round.
- **Phone & SMS Only Lock (+ Optional Utility Apps)**: Default Dialer and SMS stay open; optionally whitelist specific utility apps (such as Calculator or Music) in Settings.
- **Anti-Impulse Cancel Guard**: Optional 5-second hold confirmation with remaining-time reminder before ending a focus session early.
- **Weekly Analytics & Topic Breakdown**: 7-day focus bar chart, per-topic time breakdown, local history log, and offline PNG **Daily / Session / Weekly Share Cards**.
- **Home Screen Widget**: Turquoise widget displaying today's goal progress, streak, live countdown (`Chronometer`), and 1-tap `25m` / `50m` quick-start buttons.
- **Alarm-Style Focus Scheduler**: Schedule recurring or one-time focus alarms (including Pomodoro Cycles) with sound, vibration, snooze (5 min), and automatic boot rescheduling.
- **Bilingual (English Default + Persian RTL)**: Instant live toggle between English (default) and Persian RTL (with **Vazirmatn** typography and Jalali dates).
- **In-App GitHub Updater**: Offline-first by design; when the user taps **Check for Updates** in Settings, Focus checks GitHub Releases and opens the browser download link only upon user confirmation.

## Build

```bash
./gradlew assembleDebug
./gradlew assembleRelease
```
