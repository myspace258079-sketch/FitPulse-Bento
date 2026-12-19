# FitPulse Bento

Offline-first workout logging, activity tracking, and training analytics for Android. Built with Kotlin, Jetpack Compose, Material 3, Room, Health Connect, and WorkManager.

> **Project status:** MVP implementation. All workout, set, body-metric, and hydration writes are local. Cloud sync is intentionally out of scope.

## Product direction

FitPulse Bento is designed for quick, one-handed gym logging: a dark editorial canvas, compact bento cards, prefilled working sets, a visible rest timer, and no ads interrupting active training.

- **Canvas:** `#0B0D10` · **Card:** `#13171D` · **Elevated:** `#1B212A`
- **Accent:** Electric Lime `#C8FF3D` · **Secondary:** Cyan `#38BDF8`
- Marathi + English labels appear on the Today, workout, hydration, and profile surfaces.
- No analytics or health data leaves the device; there is no advertising SDK.

## Screens & visual references

The app includes Today Bento, Active Workout with a rest HUD, Routines & Exercise Library, Progress, and Profile surfaces. The requested visual references—**Today Bento**, **Live Rest HUD**, and **Routines & 1RM Analytics**—were not present in the repository when implementation began, so no reference artwork is embedded or represented as an approved asset. Capture these three screens on an emulator/device and add them under `docs/screenshots/` when the approved images are available.

The exercise catalog follows the Monday–Saturday reference split:

| Days | Split | Seeded movements |
| --- | --- | --- |
| Mon / Thu | Upper · push & pull | Barbell Bench Press, Incline Dumbbell Fly, Barbell Rows, Dumbbell Bicep Curls |
| Wed / Fri | Lower + shoulders | Barbell Squats, Romanian Deadlift, Dumbbell Overhead Press, Lateral Raises |
| Sat | Cardio & endurance | Treadmill Running, Stationary Cycling, Elliptical Trainer, HIIT / Jump Rope |

## Architecture

```mermaid
flowchart LR
    UI[Compose UI] --> VM[ViewModel · StateFlow]
    VM --> DB[(Room · offline-first)]
    VM --> HC[Health Connect · optional read]
    VM --> WM[WorkManager · reminders]
    DB --> OUT[CSV / JSON share]
```

```text
app/src/main/java/com/fitpulse/bento/
├── data/
│   ├── health/       Health Connect reads and calorie fallback mapper
│   ├── local/        Room entities, DAO, database, exercise split seed data
│   └── repository/   Offline-first activity and profile data access
├── ui/
│   ├── components/   BentoCard, SetRow, RestTimerHUD, WaterQuickTile
│   ├── screens/     Today, Active Workout, Routines, Analytics, Profile
│   ├── theme/       Color, Type, Spacing, Shapes, Material 3 theme
│   └── WorkoutViewModel.kt
└── workers/         Hydration reminders, rest timer, backup placeholder
```

## MVP capabilities

- Start a seeded split, prefilled working sets, set tags, exercise swaps, notes, and offline session history.
- Add sets and run a rest countdown; a public lock-screen notification and completion reminder are shown when notifications are allowed.
- Track cardio duration and intervals; use the kg/lbs input toggle.
- Log water in 250 ml / 500 ml increments against a 2,500 ml daily goal.
- Read steps and active calories from Health Connect on request. If permission is not granted, the app can estimate calories using steps and locally saved weight/height: `steps × 0.04 × (weight / 70) × (height / 170)`, bounded to a conservative range.
- Review saved sessions, estimated 1RM, training volume, and muscle-group distribution.
- Share workout history as CSV or JSON; calculate per-side plate loading and warm-up percentages.
- Schedule two-hour hydration reminders, quiet from 22:00 to 07:00 and snoozed while a workout is active.

## Privacy & permissions

Health Connect is optional. FitPulse requests read access only for **Steps** and **Active calories burned**, and only when the user taps the sync action. The app does not request location, contacts, or background health access. If Health Connect is unavailable or access is declined, local workout logging continues without it.

Android 13+ notification permission is needed for water and rest-timer notifications. WorkManager checks quiet hours and suppresses hydration prompts during an active workout. Health values, body metrics, workouts, and water entries are stored locally in the app's Room database/preferences. Exports are created in the app cache and shared only after the user selects a destination.

## Build

Requirements: Android Studio with Android SDK Platform 35, JDK 17, and a connected device or emulator (API 26+).

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Install the debug APK from `app/build/outputs/apk/debug/app-debug.apk`, or open the project in Android Studio and run the `app` configuration. The first build downloads Gradle and Maven dependencies.

## Roadmap

- Add persistent Room-backed workout resume and richer body-metric history.
- Add CSV/JSON import, scheduled encrypted backup, and user-configurable reminder windows.
- Evaluate opt-in cloud sync only after local-first behavior and conflict resolution are designed.
- Expand chart history and add more exercise splits without interrupting the active workout flow.
