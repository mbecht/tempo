# Tempo

A lightweight, offline Android app for building workout consistency. Tempo tracks three
built-in sections — **Strength**, **Cardio** and **Focus** — plus one exercise of your own,
and turns "did I work out recently enough" into a simple recovery/window cycle with levels
and streaks.

Everything lives on the device. There are no accounts, no cloud sync, no network permission
and no ads — reinstalling the app always starts fresh.

---

## Features

- **Three built-in sections** — Strength, Cardio and Focus — each tracked independently.
- **Recovery → window cycle.** After you complete a workout a section rests, then opens a
  workout window with a limited time to complete the next one. Finishing inside the window
  fills a radial dial; missing it drains the dial and can cost you a level.
- **Levels and streaks.** Each section climbs from Level 1 to Level 4 as its dial fills, and
  tracks a streak of consecutive completed windows.
- **One custom exercise.** Add your own section with its own name, accent color (from 5
  palette options) and independent window/rest timing, edit it at any time, or delete it — a
  changed duration only applies starting from its next cycle.
- **Undo.** A 30-second undo window follows every completion, in case of a mis-tap: the section's
  status box stays tappable and reads "Tap to undo" until the window closes, then fades back to
  its normal, non-tappable rest state.
- **Notifications.** Optional, local-only alerts for "a workout window just opened" and
  "a window closes soon" (6 hours for built-ins, 30 minutes for the custom section), with a
  daily cap and automatic re-scheduling after a reboot, timezone change or long absence.
- **Settings.** Adjust the shared recovery and window lengths, toggle each notification type,
  and switch between Dark, Light and System themes.
- **FAQ, Privacy and App Updates dialogs**, reachable from the home screen's top bar, covering
  what each section is for, how the cycle works, the on-device privacy note, the installed
  version and the changelog.
- **Accessibility-conscious UI**: WCAG-checked contrast in both themes, 48dp touch targets, and
  live-region announcements for level-ups and misses.
- **Correct under real-world time**: state recalculates from an injectable clock, so a killed
  app, a reboot, a multi-day absence or a timezone change all resolve correctly on next open.

## Basic operations

| Action | How |
|---|---|
| Log a workout | Tap a section's colored window box while it reads "Tap to complete". |
| Undo a completion | Tap the section's status box again within 30 seconds of completing, while it reads "Tap to undo". |
| Add a custom exercise | Tap **+ Custom Exercise** above the built-in sections, fill in a name, color, window/rest time and optional closing reminder, then **Save**. |
| Edit or delete the custom exercise | Tap the pencil icon next to its name. |
| Change recovery/window lengths or notifications | Open **Settings** (gear icon, top right). |
| Read how sections and the cycle work | Open the **FAQ** (`?` icon). |
| Check the installed version or changelog | Open **App Updates** (icon, top left). |

## Tech stack

- **Kotlin** on a two-module Gradle project:
  - `domain` — pure Kotlin business logic (phases, leveling, notification rules, migration),
    no Android dependency, so it's unit-testable with a fake clock.
  - `app` — Android/Compose UI, persistence and notifications.
- **Jetpack Compose** + **Material 3** for the entire UI; single-activity architecture.
- **MVVM**: `ViewModel` + Kotlin `StateFlow`/`SharedFlow` for UI and one-shot events.
- **Persistence**: Jetpack DataStore holding one JSON-serialized app state
  (`kotlinx.serialization`), with a schema-version check and a migrator for pre-existing
  installs — no Room, no SQL.
- **Background work**: WorkManager, used only to schedule the notification checks (daily
  window-open check, plus a closing-soon check per section).
- **Time**: `java.time` (`Instant`, `Duration`, `ZonedDateTime`) behind an injectable `Clock`
  interface, so logic never calls `now()` directly and can be driven deterministically in
  tests.
- **Dependency injection**: manual constructor injection (no DI framework).
- **Testing**: JUnit + Turbine for domain/ViewModel logic, Compose UI tests
  (`androidx.compose.ui.test`) for screens and dialogs, instrumented tests for DataStore,
  WorkManager scheduling and theming.
- **Code style**: ktlint, enforced on both modules (max line length 120).
- **Release build**: R8/minify enabled, adaptive launcher icon, splash screen
  (`androidx.core:core-splashscreen`), `android:allowBackup="false"` (a reinstall always
  starts fresh, by design).
- minSdk 26 (Android 8.0), target/compileSdk 35, portrait only, no network permission.

## Project structure

```
app/        Android application: UI (Compose), data layer, notifications
domain/     Pure Kotlin: Section/AppState model, ProgressionEngine, NotificationRules
```

## Building and running

Requires JDK 17.

```
./gradlew :app:assembleDebug      # build a debug APK
./gradlew :app:installDebug       # build and install on a connected device/emulator
```

## Testing

```
./gradlew :domain:test :app:testDebugUnitTest   # unit tests (both modules)
./gradlew :app:connectedAndroidTest             # instrumented tests (needs a device/emulator)
./gradlew :app:ktlintCheck :domain:ktlintCheck   # code style
```

## Privacy

Tempo keeps everything on the device it's installed on. There is no account, no network
connection and no analytics — nothing you do in the app is ever sent anywhere.
