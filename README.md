# FitPulse Bento

Offline-first workout logging, activity tracking, and training analytics for Android. Built with Kotlin, Jetpack Compose, Material 3, Room, Health Connect, and WorkManager.

> **Current version:** `0.3.0` · **Project status:** onboarding, gym utility, and release-readiness polish. All workout, set, body-metric, and hydration writes are local. Cloud sync is intentionally out of scope.

## Product direction

FitPulse Bento is designed for quick, one-handed gym logging: a dark editorial canvas, compact bento cards, prefilled working sets, a visible rest timer, and no ads interrupting active training.

- **Canvas:** `#0B0D10` · **Card:** `#13171D` · **Elevated:** `#1B212A`
- **Accent:** Electric Lime `#C8FF3D` · **Secondary:** Cyan `#38BDF8`
- Marathi + English labels appear on the Today, workout, hydration, and profile surfaces.
- First launch collects a trimmed name, height, and weight with metric/imperial input choices, shows a live BMI category summary, and saves the local profile in DataStore. Profile editing reuses the same form.
- Every app launch after onboarding shows a local-time bilingual greeting for three seconds; tap anywhere to skip.
- Age and sex are not collected because the BMI and fallback step-calorie calculation do not need them.
- No analytics or health data leaves the device; there is no advertising SDK.

## Screens & visual references

The app includes Today Bento, Active Workout with a rest HUD, Routines & Exercise Library, Progress, and Profile surfaces. The following **original illustrative concepts** were created from the product brief because the previously approved source images were not available in the repository. They are not device screenshots or supplied/approved artwork.

| Today Bento | Live Rest HUD | Routines & 1RM Analytics |
| --- | --- | --- |
| ![Illustrative Today Bento concept](docs/screenshots/today-bento.svg) | ![Illustrative rest HUD concept](docs/screenshots/live-rest-hud.svg) | ![Illustrative routines and analytics concept](docs/screenshots/routines-1rm-analytics.svg) |

**Monday–Saturday exercise library concept**

![Illustrative Monday–Saturday exercise library concept](docs/screenshots/mon-sat-exercise-library.svg)

Device-captured screenshots are still not included. See [`docs/screenshots/`](docs/screenshots/README.md) for the capture checklist.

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
    VM --> DS[DataStore · user profile]
    VM --> HC[Health Connect · optional read]
    VM --> WM[WorkManager · reminders]
    DB --> OUT[CSV / JSON share]
```

```text
app/src/main/java/com/fitpulse/bento/
├── data/
│   ├── health/       Health Connect reads and calorie fallback mapper
│   ├── local/        Room entities, DAO, database, exercise split seed data
│   ├── prefs/        DataStore profile and BMI calculator
│   └── repository/   Offline-first activity and profile data access
├── ui/
│   ├── components/   BentoCard, SetRow, RestTimerHUD, WaterQuickTile
│   ├── screens/     Onboarding, Greeting, Today, Workout, Routines, Analytics, Profile
│   ├── theme/       Color, Type, Spacing, Shapes, Material 3 theme
│   └── WorkoutViewModel.kt
└── workers/         Hydration reminders, rest timer, backup placeholder
```

## MVP capabilities

- Start a seeded split, prefilled working sets, set tags, exercise swaps, notes, and offline session history.
- Add sets and run a rest countdown; a public lock-screen notification and completion reminder are shown when notifications are allowed.
- Keep the rest deadline across configuration changes and app process restarts; adjust it by 30 seconds or skip it.
- Track cardio duration and intervals; use the kg/lbs input toggle.
- Calculate per-side plate loading with kg/lb plate sets and selectable standard bar weights.
- Log water in 250 ml / 500 ml increments against a 2,500 ml daily goal.
- Read steps and active calories from Health Connect on request. A status card shows Connected, Permission Needed, or Fallback Formula Active. If calories are unavailable, the app estimates them using steps and locally saved weight/height: `steps × 0.04 × (weight / 70) × (height / 170)`, bounded to a conservative range.
- Review saved sessions, estimated 1RM, training volume, and muscle-group distribution.
- Share workout history as CSV or JSON; calculate per-side plate loading and warm-up percentages.
- Schedule two-hour hydration reminders, quiet from 22:00 to 07:00 and snoozed while a workout is active.

## Permissions & privacy

Health Connect is optional. FitPulse requests read access only for **Steps** and **Active calories burned**, and only when the user taps the sync action. The Today/Profile status card indicates whether access is connected, needs permission, or the fallback formula is active. If Health Connect is unavailable or access is declined, local workout logging continues without it; calorie fallback uses profile weight and height stored on device.

Android 13+ notification permission is needed for water and rest-timer notifications. WorkManager checks quiet hours and suppresses hydration prompts during an active workout. The name, height, and weight profile is stored locally with DataStore; workouts, health values, body metrics, and water entries are stored locally in Room/preferences. **Age and sex are not collected.** No profile or health data is sent to a server. Exports are created in the app cache and shared only after the user selects a destination.

## Build

Requirements: Android Studio with Android SDK Platform 36, JDK 17, and a connected device or emulator (API 26+).

```bash
./gradlew assembleDebug
./gradlew lintDebug
./gradlew testDebugUnitTest
```

Unit tests cover BMI calculation/categories, local-time greeting boundaries, the step-calorie fallback formula, plate breakdowns, and profile unit conversion.

See [`CHANGELOG.md`](CHANGELOG.md) for release notes.

Install the debug APK from `app/build/outputs/apk/debug/app-debug.apk`, or open the project in Android Studio and run the `app` configuration. The first build downloads Gradle and Maven dependencies.

## Roadmap

- Add richer body-metric history and additional onboarding localization.
- Add CSV/JSON import, scheduled encrypted backup, and user-configurable reminder windows.
- Evaluate opt-in cloud sync only after local-first behavior and conflict resolution are designed.
- Expand chart history and add more exercise splits without interrupting the active workout flow.
