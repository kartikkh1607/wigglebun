# Wigglebun: Desk Break Pet

**A cute virtual pet that gets you to stand up, stretch and move during long sitting sessions.**
Native Android, written in Kotlin and Jetpack Compose.

The longer you sit, the more tired and grey your pet looks. Take a short break (stand up, walk,
stretch) and its colour comes back with a happy little jump. The pet *is* the sitting meter: one
look tells you how long it has been.

<p align="center">
  <img src="store/screenshots/01_tired.png" width="15%" alt="Sit too long and your pet gets tired" />
  <img src="store/screenshots/02_stretch.png" width="15%" alt="1–2 minute guided stretches" />
  <img src="store/screenshots/03_celebrate.png" width="15%" alt="Move, and the colour comes back" />
  <img src="store/screenshots/04_breaks.png" width="15%" alt="Small breaks, all through your day" />
  <img src="store/screenshots/05_collection.png" width="15%" alt="Earn sparks, adopt new pets" />
  <img src="store/screenshots/06_profile.png" width="15%" alt="Keep your streak going" />
</p>

> **Status:** finishing v1.0 ahead of a Google Play closed test. Not on the Play Store yet.

---

## Features

- **The pet is the timer.** Its colour drains like a battery while you sit and refills during a
  break. There are six moods: happy, tired, stiff, stretch, celebrate and sleeping.
- **Automatic movement detection.** Walking for 2 minutes or more resets the timer on its own,
  using the Activity Recognition Transition API with the step counter as a fallback. You never
  have to log a break by hand.
- **Reminders only in work hours.** You set your work days, hours (overnight shifts work too)
  and an interval from 20 to 90 minutes. Each reminder has Done, Snooze 10 min and Skip buttons.
  Outside work hours the pet sleeps, so there's no guilt.
- **Guided 1–2 minute breaks.** Seven types: stand up, 2-minute walk, neck stretch, shoulder
  rolls, wrist stretch, eye rest (20-20-20) and drink water. Each has step-by-step instructions,
  and the pet animates the poses.
- **Sparks economy.** You earn sparks for breaks and streak milestones. Spend them to adopt Pip,
  Toast and Nimbus, and on four accessories that any pet can wear.
- **Streaks and stats.** A streak counts work days with 3 breaks. The pet's profile shows total
  breaks and a 7-day chart.
- **Home-screen widget.** Built with Glance, in small and medium sizes. It shows the pet's mood
  and the minutes since your last break.
- **Feel.** Haptics and small sounds, played only while the app is in the foreground, and each
  can be switched off.
- **Accessibility.** Works with TalkBack, large fonts (tested up to 200%) and Android's
  "Remove animations" setting.
- **Private by design.** No account, no backend and no ads. Everything stays on the device.

## Tech stack

| Area | What's used |
|---|---|
| Language | Kotlin 2.4, coroutines + Flow |
| UI | Jetpack Compose with a custom Material 3 theme. The pet is drawn on a Compose `Canvas` from layered SVG paths. |
| Architecture | Single activity, MVVM with unidirectional data flow (`UiState` + `StateFlow`) |
| DI | Hilt |
| Navigation | Navigation Compose (type-safe routes) with a bottom tab bar |
| Storage | Room (break log and spark ledger, with schema auto-migrations) and DataStore Preferences |
| Background | Inexact `AlarmManager` (`setAndAllowWhileIdle`) and WorkManager. No foreground service and no exact alarms. |
| Movement | Google Play services Activity Recognition Transition API, plus `TYPE_STEP_COUNTER` |
| Widget | Jetpack Glance |
| Billing | RevenueCat SDK (Google Play Billing Library 9): hard paywall with a 7-day free trial, offline entitlement cache, trial-end reminder |
| Testing | JUnit, Robolectric and Roborazzi screenshot tests |
| CI | GitHub Actions |

`minSdk 26` · `targetSdk 36` · `compileSdk 37`

## Architecture

```
app/src/main/java/com/kartikkhandelwal/wigglebun/
├── domain/        Pure Kotlin rules, unit-tested without Android
│   ├── sitting/   SittingEngine: sit timer, moods, reminders, walks, work hours and night shifts
│   ├── rewards/   Sparks, streaks, milestones, pet prices, weekly chart
│   └── model/     Pet, Mood, BreakType, Accessory
├── data/          Room database, DataStore stores, repositories
├── activity/      Activity Recognition receiver/registration and the step counter
├── notify/        Reminder alarm, notification actions (Done / Snooze / Skip), trial-end reminder
├── billing/       RevenueCat layer, access gate (open / locked), offline cache
├── widget/        Glance widget
├── feedback/      Haptics and sound in one place
└── ui/            Compose screens: onboarding, home, break session, collection,
                   pet profile, settings, paywall, plus the pet renderer and theme tokens
```

A few design decisions worth knowing:

- **The sitting engine is pure.** `SittingEngine` takes a clock and returns new state, with no
  side effects. That makes the tricky cases testable: overnight shifts, daylight-saving days,
  stale Activity Recognition events replayed on registration, and walks whose exit event was
  lost (closed automatically after 45 minutes).
- **Battery comes first.** One inexact alarm is armed for the next reminder. Alarms are re-armed
  after reboot, app update and time-zone changes. Nothing runs between alarms.
- **The sparks ledger is idempotent.** Every reward is a ledger row with a unique key (for
  example `break:<day>:<type>` or `milestone:<days>`), so a break, milestone or pet can never be
  paid twice, even when notification actions and the app race.
- **The pet is data.** Each pet is a `PetSpec` (silhouette, colours, accessory anchors), and each
  break pose is a `PoseSpec` that the renderer springs between. Geometry is built once per spec,
  so a frame only issues draw calls.

## Building

Requirements: Android Studio with a recent AGP 9 toolchain and JDK 25 (Gradle provisions it
through `gradle/gradle-daemon-jvm.properties`).

```bash
./gradlew assembleDebug          # debug APK
./gradlew testDebugUnitTest      # unit + screenshot tests
./gradlew verifyRoborazziDebug   # fail on any UI change against the reference images
./gradlew lintDebug
```

**Keys are optional.** The repo contains no secrets. Without a RevenueCat key, a debug build
runs with billing switched off and the app fully open, so it can be developed and tested as is.
To test purchases, put these in `~/.gradle/gradle.properties` (or set them as environment
variables):

```properties
WIGGLEBUN_RC_TEST_STORE_KEY=test_...   # debug: RevenueCat Test Store, simulated purchases
WIGGLEBUN_RC_GOOGLE_KEY=goog_...       # release and closedTest builds
```

Release signing reads `WIGGLEBUN_UPLOAD_STORE_FILE`, `WIGGLEBUN_UPLOAD_STORE_PASSWORD`,
`WIGGLEBUN_UPLOAD_KEY_ALIAS` and `WIGGLEBUN_UPLOAD_KEY_PASSWORD` the same way. Without them,
release builds are unsigned (as in CI).

## Testing

The suite has **85+ test classes with 700+ tests**, covering:

- **Domain:** the sitting engine, movement rules, night shifts, streaks, the economy (how many
  work days it takes to afford each pet), the trial reminder, and billing error mapping.
- **Data:** Room, DataStore mappings and repositories, run on Robolectric.
- **UI:** more than 230 Roborazzi reference screenshots, covering every screen, every pet and
  mood, accessories, the widget, and large-font layouts. The widget's mood images are themselves
  rendered from the in-app pet renderer and verified against it.

On every pull request and every push to `main`, CI runs `assembleDebug`, `lintDebug` and
`verifyRoborazziDebug`. It then builds the R8 release and runs a guard test that fails if a
production build would let people close the paywall and keep using the app. When a check fails,
the screenshot diffs are uploaded as an artifact.

## Repository map

| Path | What's there |
|---|---|
| `app/` | The Android app |
| `design/` | Source SVGs for the pets, moods, poses and accessories, the UI mockups, and the sound sources and licences |
| `store/` | Play Store listing copy, feature graphic and screenshots (built by `make_assets.py`) |
| `legal/` | Privacy policy and terms, hosted at [wigglebun-legal.vercel.app](https://wigglebun-legal.vercel.app) |
| `CLAUDE.md` | The full product and engineering spec |

## Privacy

Wigglebun has no account, no backend and no ads. Breaks, streaks and movement data stay on the
phone. The only server involved is RevenueCat, which verifies Google Play purchases.
[Privacy policy](https://wigglebun-legal.vercel.app/privacy) ·
[Terms](https://wigglebun-legal.vercel.app/terms)

Wigglebun is a habit helper, not a medical app.

## Author

Built by **Kartik Khandelwal** · [GitHub](https://github.com/kartikkh1607) ·
[LinkedIn](https://www.linkedin.com/in/kartik-khandelwal-a71554327)
