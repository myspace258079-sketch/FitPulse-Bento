# FitPulse Bento

Offline-first workout logging, activity tracking, and training analytics for Android. Built with Kotlin, Jetpack Compose, Material 3, Room, Health Connect, and WorkManager.

> **Current version:** `0.4.0` · **Project status:** offline-first catalog download, backup verification, and release hardening. All workout, set, body-metric, and hydration writes remain local. Account-based cloud sync is out of scope.

> **Visual quicklook:** 3-screen UI — [Today Bento](docs/screenshots/today-bento.svg), [Live Rest HUD](docs/screenshots/live-rest-hud.svg), [Routines & Analytics](docs/screenshots/routines-1rm-analytics.svg) · [Monday–Saturday exercise library](docs/screenshots/mon-sat-exercise-library.svg). These are illustrative references, not device screenshots.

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
    VM --> SYNC[DataSyncManager · optional catalog download]
    SYNC --> CACHE[filesDir · validated catalog cache]
    DB --> OUT[CSV / JSON share]
```

```text
app/src/main/java/com/fitpulse/bento/
├── data/
│   ├── health/       Health Connect reads and calorie fallback mapper
│   ├── local/        Room entities, DAO, database, exercise split seed data
│   ├── prefs/        DataStore profile and BMI calculator
│   ├── catalog/      HTTPS fetch, checksum/schema validation, atomic cache
│   ├── format/       JSON/CSV backup codec and round-trip verification
│   └── repository/   Offline-first activity and profile data access
├── ui/
│   ├── components/   BentoCard, SetRow, RestTimerHUD, WaterQuickTile
│   ├── screens/     Onboarding, Greeting, Today, Workout, Routines, Analytics, Profile
│   ├── theme/       Color, Type, Spacing, Shapes, Material 3 theme
│   └── WorkoutViewModel.kt
└── workers/         Hydration reminders, rest timer, catalog sync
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
- Duplicate seeded splits into locally stored routines and review completed sets before ending a workout.
- Optionally download a checksum-verified exercise catalog; validated packs are cached under `filesDir` and bundled exercises remain available offline.
- Validate a selected CSV/JSON export locally from Profile to confirm its structure and record counts without uploading or restoring it.
- Schedule two-hour hydration reminders, quiet from 22:00 to 07:00 and snoozed while a workout is active.

## Permissions & privacy

Health Connect is optional. FitPulse requests read access only for **Steps** and **Active calories burned**, and only when the user taps the sync action. The Today/Profile status card indicates whether access is connected, needs permission, or the fallback formula is active. If Health Connect is unavailable or access is declined, local workout logging continues without it; calorie fallback uses profile weight and height stored on device.

Android 13+ notification permission is needed for water and rest-timer notifications. WorkManager checks quiet hours and suppresses hydration prompts during an active workout. The name, height, and weight profile is stored locally with DataStore; workouts, health values, body metrics, and water entries are stored locally in Room/preferences. **Age and sex are not collected.** No profile or health data is sent to a server. Exports are created in the app cache and shared only after the user selects a destination.

The optional catalog downloader uses Android's `INTERNET` and `ACCESS_NETWORK_STATE` permissions. It fetches only from a configured HTTPS URL whose exact hostname is in the build-time allowlist, enforces timeouts and a 1 MiB limit, verifies the catalog schema and SHA-256 payload checksum, and atomically replaces the local cache only after validation. Redirects are rejected. If no source is configured, or the device is offline, the bundled and cached catalog remains usable. No account is required and user data is never uploaded.

Configure a public catalog endpoint and exact hostname allowlist at build time:

```properties
FITPULSE_CATALOG_URL=https://catalog.example.org/fitpulse/catalog.json
FITPULSE_CATALOG_ALLOWED_HOSTS=catalog.example.org
```

Set these as Gradle project properties (`-PFITPULSE_CATALOG_URL=...`) or environment variables; do not commit environment-specific URLs into build configuration.

The endpoint must serve a UTF-8 JSON envelope with `schemaVersion: 1`, a string `payload` containing the catalog JSON, and `sha256` equal to the lowercase SHA-256 hex digest of the exact UTF-8 payload string. The catalog body contains `catalogVersion` and an `exercises` array (`name`, `muscle`, `equipment`, `days`, `previousKg`, `previousReps`, and `cardio`). Use public reference data only; never put secrets or user data in this catalog.

## Build

Requirements: Android Studio with Android SDK Platform 36, JDK 17, and a connected device or emulator (API 26+).

```bash
./gradlew assembleDebug
./gradlew lintDebug
./gradlew testDebugUnitTest
```

Unit tests cover BMI calculation/categories, local-time greeting boundaries, the step-calorie fallback formula, plate breakdowns, profile unit conversion, catalog validation/checksums, and CSV/JSON export round-trips.

See [`CHANGELOG.md`](CHANGELOG.md) for release notes.

Install the debug APK from `app/build/outputs/apk/debug/app-debug.apk`, or open the project in Android Studio and run the `app` configuration. The first build downloads Gradle and Maven dependencies.

## Device testing & screenshots

1. Install the debug APK on an API 26+ emulator or device. Use a demo profile and sample workouts; grant Health Connect and notification permissions only if you want to test those integrations.
2. Capture Today, the active rest HUD, and Routines/analytics with Android Studio's screenshot control, or run `adb exec-out screencap -p > docs/screenshots/today-bento.png` while the intended screen is visible. Repeat with `live-rest-hud.png` and `routines-1rm-analytics.png`.
3. Review each image for real names, health values, notifications, or other personal information before committing. Keep the illustrative SVG concepts labeled as concepts; device captures may complement or replace them in the README.
4. See [`docs/screenshots/README.md`](docs/screenshots/README.md) for filenames and the current asset checklist.

GitHub Actions uploads `app-debug.apk` as the `fitpulse-bento-debug-apk` artifact for seven days after a successful CI run.

Before pushing, follow the [security and contributor checklist](SECURITY.md).

## Roadmap

- Add richer body-metric history and additional onboarding localization.
- Add full CSV/JSON restore and scheduled encrypted backup.
- Evaluate opt-in cloud sync only after local-first behavior and conflict resolution are designed.
- Expand chart history and add more exercise splits without interrupting the active workout flow.
