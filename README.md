# TD/TP Attendance Tracker

A simple offline Android app written in **Kotlin + Jetpack Compose (Material 3)** to track university TD and TP attendance.

## Features

- **Semester & Weekly Schedule**: Set your semester start/end dates and weekly TD/TP slots once; every session is generated automatically.
- **Attended by Default**: Every past session counts as **Attended** unless you mark otherwise.
- **Flexible Statuses**:
  - **Attended** (default)
  - **Absent** (unjustified)
  - **Justified** (counted separately)
  - **Teacher absent** (excluded from totals)
  - **Cancelled / Holiday** (excluded from totals)
- **One-Off Changes**: Reschedule/edit any single session (date, time, room, or TD ↔ TP) without affecting the rest of the semester, or add extra make-up sessions (*rattrapage*).
- **Per-Module Stats**: Summary totals and per-module TD/TP breakdown.
- **100% Offline**: All data is stored locally on the phone.

## Build & Test

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
