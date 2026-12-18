# Implementation Plan: Workout Tempo Tracker (Android)

> **For Claude Code:** Build this app phase by phase, in order. At the end of each phase, run the build and all tests, confirm every acceptance check passes, then stop and summarize before starting the next phase. The core logic (Phase 1) must be pure Kotlin with no Android imports so it can be unit-tested with a fake clock.

App name (placeholder): **Tempo**. Package (placeholder): `com.example.tempo`. Both can be renamed before release.

---

## 1. Product summary

A lightweight, offline Android app with three workout sections: **Strength**, **Cardio** and **Focus**. The user taps "Complete" after a workout. The section then goes into a recovery period, then opens a "workout window". Finishing workouts inside the window fills a radial dial and raises the section's level (1 to 4). Missing a window drains the dial and can cost a level.

Everything is stored on the device. There are no accounts, no cloud sync and no history screen. Reinstalling the app resets it to a new state.

---

## 2. Tech stack and project rules

- Kotlin, Jetpack Compose, Material 3
- minSdk 26 (Android 8.0), targetSdk = latest stable, portrait only
- Single-activity architecture with MVVM: `ViewModel` and `StateFlow`
- Storage: Jetpack DataStore holding a JSON-serialized app state (kotlinx.serialization). Room is not needed.
- Background work: WorkManager, used only for notifications
- Time: `java.time` (`Instant`, `ZonedDateTime`, `Duration`) behind an injectable `Clock` interface
- Dependency injection: Hilt, or manual constructor injection if Hilt feels heavy (keep it simple)
- Tests: JUnit and Turbine for logic and ViewModels; Compose UI tests for screens
- No analytics, no network permission, no ads

---

## 3. Final business rules (source of truth)

### 3.1 Phases of a section
Each section is always in exactly one phase:

| Phase | Meaning | UI |
|---|---|---|
| `WINDOW` | A workout is available | Window bar emptying + "Complete" button |
| `REST` | A workout was just completed | "Workout complete. Rest and Recover" text, no button |

- **Complete** (only possible in `WINDOW`): the section switches to `REST` immediately. Rest length = the recovery setting at that moment.
- **Rest ends:** a new `WINDOW` starts at the exact moment rest ended. Window length = the window setting at that moment.
- **Window expires without a completion (a "miss"):** the miss penalty is applied (3.3) and a new full `WINDOW` starts immediately at the moment the old one ended.
- **First launch:** all three sections start in `WINDOW` at the time of first launch, at Level 1, dial 0/3, streak 0.

### 3.2 Completing a workout (progress)
- The dial has 3 segments (thirds). Each completion adds 1 segment.
- At Levels 1–3: when the dial reaches 3/3, the level goes up by 1 and the dial resets to 0/3.
- At Level 4: the dial fills to 3/3 and stays there. More completions keep it at 3/3.
- Streak +1.

### 3.3 Missing a window (penalty)
- Streak resets to 0.
- If dial > 0: dial −1 segment (the dial animates counter-clockwise).
- If dial = 0 and level > 1: level −1 and the dial is set to 2/3.
- If dial = 0 and level = 1: nothing more happens (the floor is Level 1, dial 0/3).
- This applies at Level 4 too. For example, Level 4 at 3/3 drops to Level 4 at 2/3 after one miss.

### 3.4 Catch-up after time away
State is **calculated from saved timestamps** whenever the app opens or a worker runs. It never depends on a timer that was running in the background. Phase ends are processed one by one, in order, until the current phase ends in the future. Each missed window applies one penalty, so a long absence can cost several levels. This is intended.

### 3.5 Settings changes
Changing recovery or window length only affects **future** phases. Each phase stores its own start time and duration when it starts.

### 3.6 Undo
After "Complete", the section's status box stays tappable and reads **"Workout logged · Tap to undo"** for 30 seconds, then fades to its normal rest copy and stops being tappable until its next workout window. Undo restores that section's exact previous state, including level, dial, streak and phase timestamps. Only the most recent completion can be undone.

### 3.7 Settings and defaults

| Setting | Control | Range | Default |
|---|---|---|---|
| Recovery period | Slider, 1-day steps | 1–7 days | 1 day |
| Workout window | Slider, 1-day steps | 1–7 days | 3 days |
| "Workout window open" notifications | Toggle | on/off | off |
| "Window closing soon" warnings | Toggle | on/off | off |
| Theme | 3-option selector | Dark / Light / System | Dark |

The notification toggles are off by default because Android 13+ needs a runtime permission. Turning either one on requests `POST_NOTIFICATIONS` when needed. If the user denies it, the toggle switches back off and a short message explains how to allow notifications in system settings.

### 3.8 Notifications
**A. Workout window open** (toggle A)
- Checked once per day at **9:00 AM local time**.
- If one or more sections have a window that opened since the last "open" notification and is still open and not completed, send **one** combined notification, for example "Cardio and Focus are ready for a workout."
- At most 1 per day, shared across all sections. If nothing qualifies, nothing is sent.

**B. Window closing soon** (toggle B, independent of A)
- For each section in `WINDOW`, send a notification when **6 hours remain**, for example "Strength: 6 hours left in your workout window."
- Not sent if the section is completed first, or if the 6-hour mark had already passed when the toggle was turned on.
- Maximum 3 per day in total. Track the count per local calendar day as a safety cap.
- If two sections hit the 6-hour mark within 15 minutes of each other, combine them into one notification.

Tapping any notification opens the home screen. Use one notification channel per type so users can control them in system settings.

---

## 4. Screen specifications

### 4.1 Home screen
**Top bar (one row):** newspaper icon on the left (opens App Updates), app name in the center, then ? icon (FAQ) and cog icon (Settings) on the right. All icons are 48dp touch targets with content descriptions.

**Three section cards**, stacked vertically in this order: Strength, Cardio, Focus. All three must fit on a typical phone screen (about 360×640dp) without scrolling at the default font size. Allow scrolling at large font sizes.

Each card's layout:
```
┌───────────────────────────────────────────┐
│ Strength                         ╭─────╮   │
│ Level 2/4                        │  ♥  │   │  ← radial dial
│ Streak: 5                        ╰─────╯   │
│ ┌───────────────────────────────────────┐ │
│ │ Workout window          2d 4h left    │ │
│ │ ███████████████░░░░░░░░               │ │  ← empties right→left
│ │                          [ Complete ] │ │
│ └───────────────────────────────────────┘ │
└───────────────────────────────────────────┘
```
- **Title:** section name, top left. **Line 2:** `Level x/4`. **Line 3:** `Streak: x` (consecutive on-time workouts), in smaller text.
- **Radial dial (right side, about 64dp):**
  - Track ring plus a progress arc that fills clockwise from 12 o'clock in thirds.
  - Center icon: **heart (Strength), lightning bolt (Cardio), eye (Focus)**.
  - In `WINDOW`, draw a thin tick mark at the point the arc will reach after the next completion. Hide it at Level 4 with a 3/3 dial.
  - Animate arc changes in both directions (about 400ms). On level-up, fill to full, then reset to empty with the new level showing.
- **Status box:**
  - `WINDOW`: the label "Workout window", the time remaining ("2d 4h left", or "45m left" when under an hour), and a horizontal bar. The filled part is anchored on the left and shrinks toward the left as time passes. Width = remaining / total. Below it is a minimal "Complete" button (tonal or outlined, not loud).
  - `REST`: the centered text "Workout complete. Rest and Recover" and the time until the next window in smaller text ("Next window in 18h"). No button.
- Progress updates live while the app is open (once a minute is enough). The app also recalculates on resume.

**Section colors:** Strength = salmon red, Cardio = mint green, Focus = violet blue. Use them for the dial arc, the window bar fill and a subtle card accent (left border or tinted background). Do not put body text in these colors on a background unless the pair passes contrast checks (Section 6).

### 4.2 Settings (dialog)
A standard modal dialog with a title and a close (X) icon at the top right. It contains the two sliders (each showing its current value, for example "3 days"), the two notification toggles with one-line descriptions, and the theme selector. Changes save immediately. A small note under the sliders: "Changes apply from your next cycle."

### 4.3 FAQ (dialog)
Same dialog style as Settings, with scrollable content:

> **Strength** – Building muscle and power. Examples: free weights, bench presses, kettlebell swings, leg extensions, pull-ups.
>
> **Cardio** – Getting your heart rate up. Examples: running, cycling, kayaking, swimming.
>
> **Focus** – Training your mind. Examples: meditation, reading, arts & crafts.
>
> **How to use Tempo**
> Tap **Complete** after you finish a workout. That section then rests so you can recover. When the rest ends, a workout window opens and its bar slowly empties. Complete a workout before the bar runs out to fill a third of the dial. Fill the dial to reach the next level (up to Level 4). If the bar runs out, you lose your tempo: the dial drops by a third and your streak resets. If the dial is already empty, you drop a level. You can change rest and window lengths in Settings.

### 4.4 App Updates (dialog)
Same dialog style. It shows "Version x.y.z" (read from `BuildConfig.VERSION_NAME`) and a list of changes in plain language. Content lives in a single Kotlin or resource file that is updated each release. Initial entry:

> **Version 1.0.0** – Welcome to Tempo! Track Strength, Cardio and Focus workouts, build streaks, and level up by keeping your tempo.

---

## 5. Implementation phases

### Phase 0 – Project setup
- Create the Compose + Material 3 project, set up Gradle version catalogs, lock to portrait, add dependencies (DataStore, kotlinx.serialization, WorkManager, Lifecycle/ViewModel, Navigation is optional since all secondary screens are dialogs).
- Add `Clock` interface (`fun now(): Instant`) with `SystemClock` and `FakeClock` implementations.
- Set up ktlint or detekt and a CI-friendly `./gradlew check`.

**Done when:** the empty app builds and launches, and `./gradlew test` runs.

### Phase 1 – Domain model and progression engine (pure Kotlin)
- Models: `SectionType {STRENGTH, CARDIO, FOCUS}`, `Phase {WINDOW, REST}`, `SectionState(level, dialSegments, streak, phase, phaseStart: Instant, phaseDuration: Duration, windowOpenedNotified: Boolean)`, `Settings`, `AppState(sections, settings, notificationBookkeeping)`.
- `ProgressionEngine` with pure functions:
  - `complete(state, now, settings)` → new state (or error if not in `WINDOW`)
  - `advance(state, now, settings)` → processes every phase end up to `now`, per rules 3.1, 3.3 and 3.4
  - `applyMiss(state)` and `applyCompletion(state)`
- **Unit tests (required)** covering at least:
  - 3 completions take Level 1 → Level 2 with dial 0/3
  - Level 4 dial caps at 3/3
  - Miss with dial > 0, miss at 0 on Level > 1 (→ lower level at 2/3), miss at Level 1 with 0/3 (floor)
  - Streak increments and resets
  - Catch-up across many missed windows (for example 30 days away on a 3-day window)
  - Rest → window transition timing is exact
  - Settings changed mid-phase do not change the current phase
  - Completing during `REST` is rejected
  - DST change days do not break durations

**Done when:** all engine tests pass. No Android code exists in this module.

### Phase 2 – Persistence and repository
- `AppStateRepository` backed by DataStore (JSON). It exposes `Flow<AppState>` and suspend functions for `complete(section)`, `undo()`, `updateSettings(...)`.
- Every read runs `advance(now)` and saves the result if anything changed.
- Undo: keep the previous `SectionState` in memory with its timestamp, valid for 30 seconds.
- Tests: round-trip serialization, first-launch default state, undo restores the exact previous state.

**Done when:** state survives app restarts, and killing the app and reopening it after a simulated time jump gives the correct catch-up state.

### Phase 3 – Theme, colors and contrast
- Build a Material 3 color scheme for Dark (default) and Light, and a `SectionColors` object per theme. Starting values (adjust if contrast tests fail):

| Token | Dark mode | Light mode |
|---|---|---|
| Background | `#121212` | `#FAFAFA` |
| Surface (cards) | `#1E1E1E` | `#FFFFFF` |
| Strength (salmon red) | `#FA8072` | `#B8473B` |
| Cardio (mint green) | `#5FD3A5` | `#1F7A57` |
| Focus (violet blue) | `#8F94FF` | `#4A4FC4` |

- Text on a section-colored button or fill uses `#121212` in dark mode and `#FFFFFF` in light mode.
- Add a `ContrastTest` unit test that computes WCAG 2.1 contrast ratios for every text/background pair in both themes. Normal text needs ≥ 4.5:1. Large text, icons, the dial arc and bar fills against their background need ≥ 3:1.
- Theme setting: Dark / Light / System, applied app-wide without restarting.

**Done when:** the contrast test passes for both themes, and switching themes works live.

### Phase 4 – Home screen UI
- `HomeViewModel` maps `AppState` + `now` to a `HomeUiState` (time remaining strings, bar fraction, dial fraction, tick position). It ticks every 60 seconds while the screen is visible and recalculates on `ON_RESUME`.
- Composables: `TopBar`, `SectionCard`, `RadialDial` (Canvas), `WindowBar` (Canvas or `LinearProgressIndicator` styled to empty toward the left), `RestBox`, `UndoBox`, `CompleteButton`.
- Icons: use Material Symbols (`Favorite` for heart, `Bolt`, `Visibility` for eye, `Newspaper`, `HelpOutline`, `Settings`) or simple vector drawables.
- Compose previews for every card state: window full, window nearly empty, rest, Level 4 full, in both themes.

**Done when:** the home screen matches Section 4.1, Complete → rest → undo works, and the layout fits without scrolling on a 360×640dp preview.

### Phase 5 – Settings, FAQ and App Updates dialogs
- Build a shared `AppDialog` composable (title, X close icon at top right, scrollable content, dismiss on back or tap outside).
- Settings per Section 4.2, connected to the repository. FAQ and App Updates per Sections 4.3–4.4. Put strings in `strings.xml`.

**Done when:** all three dialogs open from their icons, close with X or back, and settings save across restarts.

### Phase 6 – Notifications
- Create the notification channels: "Workout window open" and "Window closing soon".
- Permission flow per 3.7.
- `NotificationScheduler.reschedule(appState)` is called on app start, after any state change, after settings changes, and at the end of every worker run:
  - **Daily open check:** a unique one-time work request for the next 9:00 AM local, which schedules the following day's run when it finishes. The worker loads state, runs `advance(now)`, sends one combined notification if any section qualifies, marks those windows as notified, and saves.
  - **Closing-soon:** one unique work request per section in `WINDOW`, at `windowEnd − 6h`. The worker re-checks the state (still in a window, not completed, toggle on, daily cap not reached) before sending. Combine sections whose 6-hour marks are within 15 minutes of each other.
- Handle reboot, timezone changes and time changes (WorkManager survives reboot; add a receiver for `TIME_SET`/`TIMEZONE_CHANGED` that calls `reschedule`).
- A delay of a few minutes from WorkManager is acceptable. Do not use exact alarms.
- Tests: scheduler logic with `FakeClock` (WorkManager test helpers): one "open" notification per day maximum, a closing-soon notification is cancelled after a completion, the cap of 3 per day.

**Done when:** both notification types fire correctly on a device or emulator with time moved forward, respect their toggles, and never exceed their limits.

### Phase 7 – Accessibility and quality pass
- TalkBack: each card reads as one group, for example "Strength, Level 2 of 4, streak 5, workout window, 2 days 4 hours left, Complete button". Announce level-ups and misses with a live region.
- Font scaling up to 200% with no clipped text (scrolling is allowed). Touch targets ≥ 48dp.
- Respect "remove animations" (reduced motion) by skipping arc and bar animations.
- Run Android Studio's Accessibility Scanner or Compose `AccessibilityChecks` on all screens in both themes.
- Compose UI tests: Complete flow, Undo flow, open and close each dialog, theme switch, slider changes saved.
- Manual check: test on one small and one large phone or emulator in both themes.

**Done when:** no accessibility scanner errors, all UI tests pass, and the contrast test still passes.

### Phase 7.1 – Home screen UI adjustments
> This phase changes the home screen built in Phase 4. Where it conflicts with Section 4.1, this phase wins.

Target card layout:
```
┌───────────────────────────────────────────┐
│ Strength  (title in section color) ╭─────╮ │
│ Level 2/4                          │  ♥  │ │
│ Streak: 5                          ╰─────╯ │
│   ┌───────────────────────────────────┐    │  ← padded, tinted status box
│   │ Workout window       2d 4h left   │    │    (the whole box is tappable)
│   │ ██████████████▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓  │    │  ← taller bar; spent part shows
│   │ Tap to complete                   │    │    as an off-black empty track
│   └───────────────────────────────────┘    │
└───────────────────────────────────────────┘
```

1. **No colored card border.** Remove the colored border or accent from each section card. Cards use the plain surface color.
2. **Colored section titles.** Draw each section title (Strength, Cardio, Focus) in its section color: the theme's `accent` (see the palette below). The contrast test must confirm each title against the card surface reaches at least 4.5:1 in both themes.
3. **The whole status box completes the workout.** Remove the "Complete" button.
   - In `WINDOW`, the whole lower status box is a single tappable area. Tapping it logs the workout, with the same behavior as before (rule 3.6's 30-second undo window).
   - Show a ripple on press, and give it at least 48dp of height.
   - Give it `Role.Button` and a content description such as "Complete Strength workout, 2 days 4 hours left".
   - Add a small "Tap to complete" line inside the box so users can tell it's tappable.
   - For the 30 seconds after a completion, the box stays tappable to undo and shows "Tap to undo" instead. Once that window closes, it fades to the static `REST` copy, which is not clickable, has no ripple, and TalkBack doesn't call it a button.
4. **Tinted status box background.** Give the status box a rounded background (12dp corner radius) inset from the card edges by 12dp on the left, right and bottom, so it never touches the card edge.
   - The color is a darker, less saturated version of the section color, defined per theme as `boxBackground` (see the palette below).
   - Text in the box uses `onBox`. Every text, bar and tick color in the box must pass the contrast test against `boxBackground`: text needs at least 4.5:1, and the bar fill against `boxBackground` needs at least 3:1.
   - This applies to both the `WINDOW` box ("Workout window", time left, bar, "Tap to complete") and the `REST` box ("Workout complete. Rest and Recover" and "Next window in …").
5. **Taller "vial" window bar.**
   - Raise the bar height to 16dp, with fully rounded ends.
   - The bar keeps its full width at all times. The remaining time is the colored fill, anchored on the left. The spent time on the right is shown as an empty track in an off-black `barTrack` color (`#0E0E0E` in dark mode, `#2B2B2B` in light mode). The bar looks like a vial with its liquid poured out rather than one that gets shorter.
   - The fill against `barTrack` must reach at least 3:1.

**Section palette (replaces the section color table in Phase 3).** Each section color has four tokens per theme: `accent` (title, dial arc, bar fill), `boxBackground`, `onBox` (text in the box) and `barTrack`. Look colors up by a `SectionColorKey`, never by stored hex values, so any theme change re-colors everything instantly.

- **Dark mode `boxBackground`:** a deep, muted shade of the accent (about HSL lightness 20–24%, saturation reduced to about 40–50% of the accent's). `onBox` = `#F2F2F2`.
- **Light mode `boxBackground`:** a soft, muted tint of the accent that is noticeably darker than the white card surface (about HSL lightness 86–90%, saturation about 35% of the accent's). `onBox` = `#1A1A1A`. A tint keeps dark text and the darker light-mode accent fill readable. A deep shade would make the fill hard to see.
- Write an `HslPalette` helper that generates these values. Then hard-code the final hex values in the theme, adjusting any that fail `ContrastTest`.
- Extend `ContrastTest` to cover every new pair: title vs surface, `onBox` vs `boxBackground`, `accent` fill vs `boxBackground`, and `accent` fill vs `barTrack`, for all 8 color keys (3 built-in + 5 custom) in both themes.

**Tests:** update Compose UI tests so the Complete flow taps the status box. Add a test that the `REST` box isn't clickable. Update Compose previews for both themes.

**Done when:** cards have no border, titles are colored, the tinted padded box completes the workout in `WINDOW` only, the bar keeps its full width with an off-black empty track, and `ContrastTest` passes for both themes.

### Phase 7.2 – Custom exercise section

**Rules (decided)**
- **One custom section at most.** While none exists, a full-width **"+ Custom Exercise"** add button sits at the top of the home screen, above Strength. Once a custom section is saved, the button is replaced by the custom section card, which sits above Strength. If the custom section is deleted, the button comes back.
- **Same rules as the built-in sections.** The custom section follows every rule in Section 3: phases, the 3-segment dial, levels 1–4, the miss penalty, streak, catch-up, Undo, and the colored title and tinted tappable status box from Phase 7.1.
- **Dial icon.** It uses a **star** icon in the center of its dial. Custom icons aren't supported yet.
- **New section start.** A new custom section starts in `WINDOW` (full bar) at Level 1, with the dial at 0/3 and streak 0.
- **Its own durations.** The custom section has its own window and rest durations. The global Settings sliders only apply to Strength, Cardio and Focus.
- **Scrolling.** The home screen becomes a vertically scrolling list (`LazyColumn`). Four cards no longer need to fit on one screen without scrolling. The top bar stays fixed.

**Add dialog: "Custom Exercise"**
Standard `AppDialog` with an X close icon at the top right and a **Save** button at the bottom. All fields are required. Save stays disabled until all are valid, and invalid fields show a short inline error.

| Field | Control | Validation |
|---|---|---|
| Name | Text field with a 0/25 character counter | 1–25 characters after trimming; letters, digits and spaces only (`^[A-Za-z0-9 ]+$`); input that breaks the rule is blocked as the user types |
| Workout window time | Number field (numeric keyboard) + segmented toggle **hrs / days** | Whole number 1–24; toggle defaults to **days** |
| Rest and recover time | Same number field + **hrs / days** toggle | Whole number 1–24; toggle defaults to **days** |
| Color | 5 filled circles in a row (single select) | Exactly one selected; none selected at first |
| Closing reminder | Toggle: **"Remind me 30 min before window closes"** | Optional, **off** by default |

- **Closing reminder toggle:** turning it on requests `POST_NOTIFICATIONS` when needed, using the same flow as the Settings toggles (rule 3.7). If the user denies permission, the toggle switches back off and a short explanation appears. In the Edit dialog, changing this toggle takes effect right after saving, not from the next cycle.

- **Color picker:** each circle is at least 40dp with a 48dp touch target. The selected circle gets a 3dp ring, **white in dark mode**. In light mode a white ring would disappear on the white dialog, so use `#1A1A1A` there instead.
  - Each circle has a content description such as "Amber, selected".
  - The circles show the current theme's `accent` for each color.
- **Closing without saving:** if the user closes the dialog with unsaved input, ask "Discard changes?" with "Discard" and "Keep editing".

**Custom color set (5 `SectionColorKey`s, distinct from salmon, mint and violet)**
Starting `accent` values. Derive the box colors as in Phase 7.1 and adjust until `ContrastTest` passes.

| Key | Dark accent | Light accent |
|---|---|---|
| AMBER | `#F5B841` | `#8F5F00` |
| SKY | `#5EB8F2` | `#1666A0` |
| ORCHID | `#E58AD8` | `#97337F` |
| LIME | `#A8D85A` | `#4D6E14` |
| SLATE | `#A3B1C2` | `#4A5868` |

The custom section stores only the `SectionColorKey`. Switching themes in Settings re-colors the custom section immediately, with no extra code path needed.

**Edit dialog**
- A **pencil icon** (48dp touch target, content description "Edit [name]") sits directly to the right of the custom section's name. It opens an **"Edit Custom Exercise"** dialog. This is the same dialog as Add, with every field pre-filled.
- **Name and color** changes apply immediately when the user saves.
- **Workout window and rest time** changes apply from the next cycle only, like global Settings (rule 3.5). Show the same "Changes apply from your next cycle." note under those fields.
- Editing never resets level, dial or streak.
- At the bottom of the Edit dialog, add a **Delete custom exercise** text button. It asks for confirmation ("Delete [name]? Its level and streak will be lost. This can't be undone."). Confirming removes the section, cancels its notifications and brings back the add button.

**Data and engine changes**
- Replace the fixed `SectionType` enum in `AppState` with a list of sections. Each section has: `id`, `kind` (`BUILT_IN` / `CUSTOM`), `name`, `colorKey`, `iconKey`, and, for custom sections, its own `windowDuration` and `restDuration`. Built-in sections keep reading their durations from global Settings.
- `ProgressionEngine` gets each section's durations through a `durationsFor(section, settings)` function, so the rules stay the same.
- Bump the stored state schema version and add a migration from the Phase 2 format, so existing installs keep their progress.
- **Engine unit tests:**
  - Hour-based windows and rests (for example 1 hr / 1 hr).
  - Catch-up over a 30-day absence with 1-hour windows. Must finish quickly; loop or compute in bulk.
  - Edits mid-phase don't affect the current phase.
  - Deleting the custom section removes its state.

**Notifications for the custom section**
- **9 AM "window open":** the custom section is included in the single combined daily notification.
- **Custom closing reminder (replaces the 6-hour warning for the custom section):**
  - The custom section never gets the 6-hour "Window closing soon" warning.
  - It has its own reminder, sent when **30 minutes** are left in its window, for example "Yoga Flow: 30 minutes left in your workout window."
  - It is controlled **only** by the toggle in the Custom Exercise dialog. The global "Window closing soon" toggle in Settings does not affect it.
  - It is always its own notification and is never combined with the built-in 6-hour warnings.
  - It is not sent if the workout is completed first, or if the 30-minute mark had already passed when the toggle was turned on.
  - The shortest possible window is 1 hour, so every custom window reaches the 30-minute mark.
  - Schedule it as unique WorkManager work at `windowEnd − 30m`. The worker re-checks state before sending: still in a window, not completed, toggle on, cap not reached.
  - Post it on the existing "Window closing soon" channel.
- **Daily cap raised to 4 (this replaces the cap of 3 in rule 3.8):**
  - At most **4** closing notifications per local calendar day, counted across the built-in 6-hour warnings and the custom 30-minute reminder combined.
  - Update the cap constant and its tests.
  - The 9 AM "window open" notification keeps its own limit of 1 per day.
- Rename, delete, duration changes and closing-reminder toggle changes all call `NotificationScheduler.reschedule`. Deleting the section also cancels its pending 30-minute reminder.

**FAQ and App Updates text**
- Add to FAQ "How to use Tempo": "Tap **+ Custom Exercise** to add your own section with its own name, color, window and rest times. Tap the pencil next to its name to edit or delete it."
- Add an App Updates entry for the next version, for example: "New: add your own Custom Exercise with its own name, color and timing. Cleaner home screen: tap the colored box in each section to log a workout."

**Tests**
- **Compose UI tests:**
  - Add flow, including that Save stays disabled until every field is valid and that invalid characters in Name are blocked.
  - Edit flow: name and color update immediately, durations apply on the next cycle.
  - Delete flow, including that the add button returns.
  - Changing the theme re-colors the custom section.
- **Notification tests (with `FakeClock`):**
  - The custom 30-minute reminder fires only when its toggle is on, and the global "Window closing soon" setting does not affect it.
  - The reminder is cancelled when the workout is completed or the custom section is deleted.
  - It is skipped if the toggle is turned on after the 30-minute mark has passed.
  - The custom section never receives a 6-hour warning.
  - The daily cap of 4 is shared across all closing notifications, and a 5th on the same day is dropped.
- **Accessibility:** re-run the Phase 7 accessibility checks (TalkBack, 200% font, touch targets, scanner) on the new home layout and both dialogs.

**Done when:**
- A custom section can be added, edited and deleted.
- It follows all progression rules and appears above Strength.
- Its color follows the theme.
- Its 30-minute closing reminder follows its own toggle, and the shared daily cap of 4 holds.
- All tests, including `ContrastTest`, pass.

### Phase 8 – Release preparation
- App icon (adaptive), splash screen API, versioning (`versionCode`/`versionName`) wired to the App Updates screen.
- Turn on R8/minify for release, set `android:allowBackup="false"` for now (so a reinstall starts fresh, as specified), and add a privacy note stating that all data stays on the device.
- Build a signed release AAB and do a smoke test of the release build.

**Done when:** the release build installs and every feature works with minification on.

---

## 6. Definition of done (whole app)
- [ ] All business rules in Section 3 are covered by passing unit tests
- [ ] The home screen, three dialogs and notifications match the specifications
- [ ] Contrast tests pass for Light and Dark; accessibility scanner is clean
- [ ] State is correct after app kill, reboot, long absence and timezone change
- [ ] No network permission; reinstalling gives a fresh state
- [ ] Phase 7.1 home screen adjustments are in place in both themes
- [ ] Custom exercise can be added, edited and deleted, follows all rules, and re-colors with the theme

## 7. Post-launch backlog (do not build now)
- Restore progress after reinstall via Android Auto Backup
- Workout history screen
- Home screen widget
- Custom section names or more sections
