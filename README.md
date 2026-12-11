<p align="center">
  <img src="docs/logo.png" alt="Shhh app icon" width="128" height="128">
</p>

<h1 align="center">Shhh &#129323;</h1>

<p align="center">
  <strong>One tap to hush everything</strong> — ringer, notifications, and media volume to zero (even when your phone is already on vibrate).<br>
  Tap again and only what Shhh muted comes back.
</p>

<p align="center">
  <a href="https://github.com/7sStudio/shhh-app/actions/workflows/ci.yml"><img src="https://github.com/7sStudio/shhh-app/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://github.com/7sStudio/shhh-app/releases/latest"><img src="https://img.shields.io/github/v/release/7sStudio/shhh-app?sort=semver&amp;label=release&amp;color=322B66" alt="Latest release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-blue.svg" alt="License: Apache 2.0"></a>
  <a href="https://developer.android.com/tools/releases/platforms#14"><img src="https://img.shields.io/badge/API-34%2B-brightgreen.svg" alt="API 34+"></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.4-7F52FF.svg?logo=kotlin&amp;logoColor=white" alt="Kotlin 2.4"></a>
  <a href="https://developer.android.com/develop/ui/compose"><img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203%20Expressive-4285F4.svg" alt="Jetpack Compose"></a>
  <img src="https://img.shields.io/badge/100%25%20AI--developed-322B66.svg" alt="100% AI-developed">
</p>

<p align="center">
  <a href="https://apps.obtainium.imranr.dev/redirect.html?r=obtainium://add/https://github.com/7sStudio/shhh-app"><img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="56"></a>
  <br>
  <a href="https://github.com/7sStudio/shhh-app/releases/latest"><img src="https://img.shields.io/github/v/release/7sStudio/shhh-app?sort=semver&amp;style=for-the-badge&amp;logo=android&amp;logoColor=white&amp;label=%E2%AC%87%EF%B8%8F%20Download%20APK&amp;color=322B66" alt="Download the latest APK" height="56"></a>
</p>

Ever leave your phone on vibrate so calls won't ring, then open an app at work or on the train and a video blasts at full media volume? **Shhh** fixes that with one tap — silencing ringer, unlinked notifications, and media together, without touching alarms or Do Not Disturb. Distributed directly via **GitHub Releases** and **Obtainium** with a built-in over-the-air updater (no accounts, no ads, no analytics).

| Home | Timed hush | Settings | Quick Settings tile | Widget |
| :---: | :---: | :---: | :---: | :---: |
| ![Home](docs/screenshots/app_home.png) | ![Hushed with countdown](docs/screenshots/app_hushed.png) | ![Settings](docs/screenshots/app_settings.png) | ![Tile](docs/screenshots/quick_settings_tile.png) | ![Widget](docs/screenshots/widget_hushed.png) |

## Features

- **One-tap hush** from three surfaces: a **Quick Settings tile**, a **home screen widget** (classic card or a transparent style that colors itself for your wallpaper, with return time shown during timed hushes), or the app — ringer, unlinked notification channel, and media volume to zero, with live **Ring**, **Media**, and **Alarms on** stream status badges.
- **Works even when you're already on vibrate** — if your phone is already silenced for calls (`STREAM_RING == 0`) while media is loud, Shhh calls it out (*"Vibrate on · media still loud"*), mutes media on tap, and later restores *only* media without unexpectedly turning your ringer back on.
- **Smart restore** — un-hushing brings media volume back to exactly what it was before (or a fixed level you choose), and never overrides a slider you have already raised yourself.
- **Timed hush** — 15 min, 30 min, 1 h, 2 h, or **until a time you pick**; sound returns on its own at the exact minute — even if the phone was switched off when the time came — with a wavy countdown card (plus one-tap **+15 min** extension), an optional **Live Update countdown** in the status bar, and a lock-screen-ready "Restore now" action.
- **Quiet hours** — automatic schedule with an interactive 24-hour bedtime dial (haptic 15-minute steps, tappable start/end time pills, and per-weekday control). Editing the end time or toggling Quiet hours mid-window updates the live hush immediately, and a phone that restarts inside the window catches up when it comes back up.
- **Headphones option** — media un-mutes when Bluetooth headphones connect (call, media-only and LE Audio earbuds alike) while ignoring public Bluetooth loudspeakers and car stereos; the ringer stays hushed.
- **Launcher shortcuts** — long-press the app icon: Toggle · Hush 30 min · Hush 1 hour. Long-pressing the Quick Settings tile opens the app.
- **Automation friendly** — Tasker, MacroDroid and routines can trigger it, with one-tap copyable intent actions in Settings → Automation (see below).
- **True to reality** — the toggle reads the phone's *actual* audio streams, so it never drifts out of sync with the volume keys or system settings.
- **Alarms always ring** — Shhh never touches `STREAM_ALARM`, so a hushed phone still wakes you at full alarm volume. (Android's own "Total silence" mode does silence alarms — that is your setting doing it, not Shhh.)
- **Never touches Do Not Disturb** — Shhh moves volume sliders and nothing else. It never switches ringer modes, so it can neither start nor end a Do Not Disturb, Bedtime or driving mode. If one of yours is running, it wins: un-hushing restores the sliders and your mode keeps the phone as quiet as you told it to.
- **Material 3 Expressive** — dynamic Material You colors from your wallpaper, light/dark surface hierarchy, themed icon, `MotionScheme.expressive()` spring physics, organic `Circle` ↔ `Cookie4Sided` hero morph toggle, connected `ButtonGroup` timers, wavy countdown progress, collapsible `MediumFlexibleTopAppBar`, and `SegmentedListItem` settings groups.
- **Multilingual** — fully translated into **French**, **Arabic**, **Spanish**, **Portuguese**, **Simplified Chinese**, **Japanese**, **Korean**, **Hindi**, **Bengali**, **Russian**, **Urdu** and **German**, with full Right-to-Left (RTL) support (including clock-accurate RTL Quiet Hours dial geometry) for Arabic and Urdu.
- **Built-in OTA updater** — checks this repo's [latest release](https://github.com/7sStudio/shhh-app/releases/latest) (optional hourly auto-check or manual "Check for updates" in Settings), verifies HTTPS downloads against trusted GitHub release hosts, and hands the APK directly to Android's package installer.

## What access it needs, and why

All grants are official Android switches — no root, no Shizuku, no ADB.

| Access | Why | Required? |
| --- | --- | --- |
| **Do Not Disturb access** | Android refuses volume changes across the silent boundary *while a Do Not Disturb, Bedtime or driving mode is running*. Shhh never turns those modes on or off — it just needs this to keep working during one | Optional; only needed to hush or un-hush while such a mode is active |
| **Alarms & reminders** | So timers and quiet hours fire at the exact minute, even in Doze | Only for timed hush / quiet hours |
| **Notifications** | The optional countdown and the headphones tap-to-restore offer | Optional |
| **Nearby devices** | Only to hear "Bluetooth headphones connected" | Only for the headphones option |
| **Internet** | Only for the updater: one request to the GitHub releases API and the APK download. Nothing is ever uploaded | Only for update checks |
| **Install unknown apps** | Lets the downloaded update be handed to Android's installer | Only to install an update |

The app asks for each one in context, the first time the matching feature is used.

## Automation

Any app that can start an activity can drive Shhh — the actions only ever affect sound state:

```
am start -n io.github.shhhapp.shhh/.ToggleActivity \
  -a io.github.shhhapp.shhh.action.HUSH --ei duration_minutes 45
```

| Action | Effect |
| --- | --- |
| `…shhh.action.HUSH` | Hush now; optional `duration_minutes` extra (up to 24 h). A timed hush needs the "Alarms & reminders" access: without it nothing changes and Shhh opens to explain |
| `…shhh.action.UNHUSH` | Restore sound (sliders already above zero are left alone) |
| `…shhh.action.TOGGLE` | Flip current state |
| `…shhh.action.RESTORE_MEDIA` | Media volume only; ringer stays hushed |

## How it's built

- **100% AI-developed** — every line of code, test and document in this repository was written by AI.
- **100% Kotlin**, single module, AndroidX only — zero third-party runtime dependencies.
- **Jetpack Compose** with **Material 3 Expressive**; widget via **Jetpack Glance**; tile via `TileService`.
- Core logic isolated and fully unit-tested: [`QuietModeController`](app/src/main/kotlin/io/github/shhhapp/shhh/core/QuietModeController.kt) (audio state), [`HushManager`](app/src/main/kotlin/io/github/shhhapp/shhh/core/HushManager.kt) (timers/orchestration), [`QuietHours`](app/src/main/kotlin/io/github/shhhapp/shhh/core/QuietHours.kt) (schedule math).

### The Android 16+ audio-hardening design

Since Android 16/17, the OS **silently ignores** volume changes from backgrounded processes (`AS.HardeningEnforcer`) — and tile taps, widget taps and alarm receivers are all background. Shhh uses the two officially sanctioned paths:

- **A visible activity is always allowed.** Widget taps, launcher shortcuts, notification actions and automation intents route through [`ToggleActivity`](app/src/main/kotlin/io/github/shhhapp/shhh/ToggleActivity.kt) — invisible, zero-animation, toggles and finishes in the same frame.
- **A foreground service is always allowed.** Scheduled transitions (timer expiry, quiet-hours start) fire an exact alarm whose receipt permits starting [`HushService`](app/src/main/kotlin/io/github/shhhapp/shhh/schedule/HushService.kt) — it lives for under a second, applies the change, and stops.
  The same service catches up after a restart (a timer that ran out, or a quiet-hours start that came due, while the phone was off — boot is one of the few moments Android lets a background app start one) and brings media back when Bluetooth headphones connect.

The **Quick Settings tile** takes the service path rather than the activity one, and that is deliberate. A tile can only launch an activity through `startActivityAndCollapse`, which closes the notification shade by definition — so routing tile taps through `ToggleActivity` made the panel slam shut on every tap. Handing the work to `HushService` applies the change with no UI at all, so the tile behaves like Wi-Fi or the torch and the shade stays exactly where you left it. (Opening the app to grant Do Not Disturb access still collapses the shade, which is what a tile is meant to do when it opens an app.)

> ⚠️ Contributors: do **not** bump `targetSdk` to 37 without a redesign — Android 17's while-in-use requirement breaks the alarm → FGS → volume path (`app/build.gradle.kts` has the note).

## Troubleshooting

On some devices (especially Xiaomi, Samsung, and OnePlus), the system might kill the app's background tasks to save battery, causing timed hush or quiet hours to miss their mark. If this happens, visit **[dontkillmyapp.com](https://dontkillmyapp.com)** for instructions on how to whitelist Shhh.

## Building

Requires JDK 17+ and the Android SDK (or just open the project in Android Studio).

```bash
./gradlew assembleDebug          # build
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

For a signed release build, create `keystore.properties` in the project root (never committed):

```properties
storeFile=path/to/release.keystore
storePassword=…
keyAlias=…
keyPassword=…
```

## Testing

```bash
./gradlew testDebugUnitTest      # 545 JVM unit tests (Robolectric + Compose UI test)
./gradlew koverVerifyDebug       # coverage gate (>= 90% line, >= 80% branch)
./gradlew koverHtmlReportDebug   # coverage report -> app/build/reports/kover/htmlDebug
./gradlew connectedAndroidTest   # 81 integration tests on a device/emulator
./gradlew :smoke:connectedCheck -PreleaseSmoke  # 3 minified release smoke tests
./gradlew lintDebug              # Android Lint
```

`koverVerifyDebug` enforces at least **90% line coverage** and **80% branch coverage** across the app. The Compose screens, the Glance widget, the Quick Settings tile, the trampoline activity, the alarm receivers and the momentary foreground service all run headless under Robolectric, backed by on-device integration tests and a minified release smoke suite.

CI builds, tests, checks coverage and lints every push, and smoke-tests the minified release build on an emulator; tagging `v*` builds and publishes a release APK automatically. The on-device suite runs locally (`./gradlew connectedAndroidTest`).

## Distribution

Shhh is distributed directly — **not on Google Play** — so it can ship with a built-in over-the-air GitHub updater without store restrictions:

- **GitHub Releases** — signed APKs are published by the [release workflow](.github/workflows/release.yml), and the app's built-in updater keeps installs current over the air.
- **Obtainium** — add the repo directly using the badge above for automatic update tracking.
- **[Privacy policy](PRIVACY.md)** — zero data collection; network access is used strictly for checking and downloading releases from GitHub.

## Icon licensing

App, tile and widget glyphs are from [Material Symbols](https://fonts.google.com/icons) by Google, used under the [Apache License 2.0](https://github.com/google/material-design-icons/blob/master/LICENSE).

## License

[Apache License 2.0](LICENSE)
