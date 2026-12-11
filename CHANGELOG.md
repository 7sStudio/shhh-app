# Changelog

All notable changes to this project are documented here.
Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/); versioning: [SemVer](https://semver.org).

## [1.9.0] - 2026-12-11

### Added
- 🎛️ **Live stream status badges & loud-media warning.** The Home screen now shows independent **Ring**, **Media**, and **Alarms on** pills, and explicitly calls out *"Vibrate on · media still loud"* whenever your phone is on vibrate while media can still blast.
- ⏱️ **Wavy countdown card with one-tap `+15 min` extension.** Active timed hushes now display a Material 3 Expressive wavy progress indicator, a quick `+15 min` extend button, and a filled `End now` action.
- 📋 **One-tap copyable automation intents.** Settings → Automation now renders each intent action as a tappable segmented card that copies the full `io.github.shhhapp.shhh.action.*` string straight to your clipboard with instant confirmation.

### Changed
- ✨ **Full Material 3 Expressive UI overhaul.** Wired `MaterialExpressiveTheme` with `MotionScheme.expressive()` spring physics and adaptive Light/Dark surface elevation across the app.
- 🫧 **Organic shape-morphing hero toggle.** The main hush button now morphs smoothly between `MaterialShapes.Circle` and `MaterialShapes.Cookie4Sided` with spring physics, paired with a tonal Settings icon button and connected `ButtonGroup` timer chips.
- 🧭 **Pixel-style Settings redesign.** Replaced flat cards and dividers with a collapsible `MediumFlexibleTopAppBar`, `SegmentedListItem` groups with leading tonal icon badges, check/close thumb icons on switches, a non-deprecated `SliderState` volume slider, and a `ContainedLoadingIndicator` during manual update checks.
- 🌙 **Tactile Quiet Hours dial.** Added tonal pill containers around the clickable Start/End center readouts, subtle `1.12×` scale-up on the active dragged handle, and crisp haptic ticks on every 15-minute step.
- 💬 **Polished dialogs & 13-locale parity.** Upgraded the Update and Exact Alarm dialogs with top icons and filled primary buttons, and translated all new UI strings across all 13 supported locales.

## [1.8.0] - 2026-12-11

### Fixed
- 🔇 **Vibrate-only phones now actually hush loud media.** Previously, if your phone was already on vibrate/silent (`STREAM_RING == 0`) while media volume was up, Shhh treated the phone as already hushed — and tapping it turned your ringer back on. Shhh now sees that media is still audible, mutes media on tap, and restores *only* media when you un-hush, leaving your ringer on vibrate.
- 🔔 **Unlinked notification volume is muted too.** On Android 14+ devices where ring and notification volumes are split, Shhh now mutes and restores `STREAM_NOTIFICATION` alongside ring and media, while continuing to leave `STREAM_ALARM` untouched.
- 🔊 **Bluetooth loudspeakers and car stereos no longer un-mute media.** The headphones option now filters out public Bluetooth audio classes (loudspeakers, car audio, portable/HiFi speakers) so media only comes back for actual headphones, headsets, and LE Audio earbuds.
- 🌙 **Editing Quiet hours mid-window updates the live hush.** Changing the Quiet hours end time while a Quiet hours hush is active reschedules the active timer and countdown immediately; turning Quiet hours off mid-window ends the scheduled hush without touching manual hushes.
- 🧭 **RTL Quiet hours dial geometry fixed.** In Arabic and Urdu, the clock ring, quadrant labels, and start/end handles now stay pinned to the clockwise arc instead of mirroring off the track; quadrant labels also follow the device's 24-hour clock setting, and center taps no longer accidentally drag a handle.
- 🔓 **Lock-screen "Restore now" works without unlocking.** Marked `ToggleActivity` with `showWhenLocked` so tapping "Restore now" from the countdown notification on the lock screen restores sound immediately.
- 🧵 **No more main-thread audio blocking.** Moved `HushService` work and UI toggle calls off the main thread onto a dedicated background dispatcher, and bounded volume settle verification to 250 ms with explicit `Blocked` detection.
- 📦 **Hardened built-in OTA updater.** Added HTTPS host allowlisting for GitHub release downloads, cleaned up partial APK files on cancellation as well as I/O errors, fixed `"null"` release notes display when a GitHub release has no body, throttled download progress updates, and auto-resumed download when returning from the "Install unknown apps" permission screen.
- 🔐 **Batched permission dialogs.** Requesting headphones + notification permissions together now uses a single `RequestMultiplePermissions` flow so Android never drops the second prompt.

### Changed
- 🗓️ **Cleaner Settings UI & weekday toggles.** Added a sticky `TopAppBar` to Settings, replaced cramped `FilterChip` weekday buttons with accessible circular Material 3 toggles ordered by the locale's first day of week, preserved dialog/sheet state across configuration changes, and guarded external browser intents against devices with no browser installed.
- 🧩 **Widget shows timed-hush return time & avoids wasted work.** Home screen widgets now show when sound will return during an active timed hush, and skip unnecessary Glance refreshes when no widgets of that style are placed.
- 🎨 **Upgraded Compose Material 3 to stable `1.5.0`** (from `1.5.0-alpha27`) and moved Kover coverage gates to realistic thresholds (`>= 90%` line, `>= 80%` branch).

## [1.7.0] - 2026-11-11

### Added
- ⏳ **Hush until a time you pick.** A new "Until a set time" chip sits under
  the 15 min / 30 min / 1 hour / 2 hours ones: it opens the clock, and sound
  comes back at exactly that minute (tomorrow, if that time has already
  passed today).
- 🌅 **Quiet hours catch up after a restart.** If the phone was off (or mid
  restart) when quiet hours were due to begin, it used to stay loud until the
  next night. Coming back up inside the window, Shhh now hushes until the
  window ends, exactly as if the start had fired on time. If you already
  switched sound back on during that window, a restart leaves it on.
- 👆 **Long-pressing the Quick Settings tile opens Shhh** instead of Android's
  generic app-info page.
- 🚧 **The Quiet hours card says when it cannot run.** If quiet hours are on
  but Android's "Alarms & reminders" access has been taken away since, the
  card now shows it and a tap leads straight to the fix, instead of quietly
  showing a schedule nothing will act on.

### Changed
- 🎧 **The headphones option hears more earbuds and no longer waits for a
  tap.** It now also reacts to media-only and LE Audio earbuds, not just ones
  with a call profile, and hands the restore to the same momentary service
  the tile and the timers use — the route Android allows to change volume —
  so media can come back on its own. If Android still refuses, the one-tap
  "bring media volume back" notification is there as before.
- ♿ **Clearer for screen readers, and for eyes.** The big toggle is announced
  as a switch with its on/off state, the duration chips as buttons, and chips
  that cannot be used right now look dimmed instead of looking tappable.
- 🧮 **Timed hushes are capped at 24 hours.** A longer duration sent by an
  automation app is cut to a day instead of being taken literally.

### Fixed
- 🎧 **The "Headphones connected" notification no longer outlives the hush.**
  If you left its "tap to bring media volume back" offer untapped, it stayed
  in the shade after Shhh was switched off — and tapping it then would move a
  media volume you had since set yourself. Switching Shhh off from anywhere
  (app, tile, widget, shortcut, timer, quiet hours) now clears every
  notification Shhh posted, bringing media back another way retires the offer
  too, and an un-hush made from the system volume panel is caught the next
  time the app or the tile looks at the phone.
- ⏰ **A timed hush no longer hushes forever when it can't end on time.**
  Without Android's "Alarms & reminders" access (the default on a fresh
  install), the "Hush for 30 min" shortcut and timed automation intents hushed
  the phone anyway, and the "Sound returns at…" notification just kept
  counting past zero. Now a timed hush that nothing could end changes nothing
  and opens Shhh on the explanation of that one-time switch. An ordinary hush
  needs no such access and works as before.
- 🔁 **A timer that runs out while the phone is off now brings the sound
  back.** Shhh assumed a reboot resets the ringer; it doesn't, so the phone
  stayed hushed with the timer gone. The overdue restore now runs as soon as
  the phone is back up (or the clock or time zone changes), and the countdown
  notification of a timer still running comes back after a reboot too.
- 🎚️ **Un-hushing never overrides a volume you already set.** Switching Shhh
  off on a phone that was already audible put the media volume back to the
  level saved at the last hush. Shhh now only brings back a slider that is
  still at zero, so "Restore now" after nudging the ringer up by hand still
  returns your media, and leaves your ringer where you put it.
- ⏱️ **Ending a timed hush from the volume panel takes the timer down too.**
  Raising the ringer yourself left the timer, its alarm and the "Sound returns
  at…" countdown (in the shade and in the app) standing until it ran out. They
  now go the next time the app or the tile looks at the phone.

## [1.6.0] - 2026-08-31

### Added
- 🫥 **A second, transparent widget style.** The widget picker now offers
  "Shhh (transparent)" next to the classic card: the same one-tap toggle with
  no background behind it, blending straight into the wallpaper. While hushed
  its glyph and label tint to the accent color instead of filling a card.
  Both styles can be pinned straight from the app's Quick access settings.
  Much requested.
- 👓 **The transparent widget colors itself for your wallpaper.** It reads the
  same wallpaper signal the lockscreen clock uses: near-black content on
  wallpapers light enough for dark text, white on everything else, and hushed
  tints pick the matching light or dark step of the Material You palette — so
  it stays readable in light theme on a dark wallpaper and vice versa.
  Changing wallpaper recolors the widget on the spot — the app listens for
  the system's wallpaper-color recomputation — with the next tap or scheduled
  update as the fallback.

## [1.5.0] - 2026-08-30

### Added
- 🌍 **Five more languages** — Hindi, Bengali, Russian, Urdu (with RTL layout)
  and German, bringing the total to thirteen.

### Fixed
- 📶 **The Quick Settings tile now updates while Do Not Disturb is on.** With a
  DND mode running, tapping the tile hushed the phone but the tile kept its
  old look until the panel was closed and reopened. Nothing was left to tell
  it: the refresh the 1.4.0 service relied on
  (`TileService.requestListeningState`) is a documented no-op for a passive
  tile, and the ringer-mode broadcast it falls back on never fires under a
  zen mode, which pins the external ringer at silent. The state is now pushed
  to the tile directly, in-process.
- 🧷 **A refused toggle can no longer leave the tile or widget lying.** If
  Android refuses the change (a Do Not Disturb mode starting at the exact
  moment of the tap), both surfaces now snap back to the phone's real state.

### Changed
- ⏱️ **The automatic update check now runs up to once an hour** when the app
  opens, instead of once a day, so a new release reaches you sooner. Still
  opt-in, still nothing uploaded.
- 🌊 **Downloading an update shows a Material 3 Expressive progress bar** —
  the wavy, always-in-motion kind — instead of a static line.
- ⚡ **The tile and widget flip instantly.** Both now show the expected state
  the moment they're tapped — like Wi-Fi or the torch — and the real state
  confirms it right after (measured on a Pixel: under 100 ms where it used to
  take up to a second, or forever under DND).

## [1.4.0] - 2026-08-30

### Fixed
- 🌙 **Shhh no longer switches your Do Not Disturb off.** With DND, Bedtime or a
  driving mode already running, hushing and then un-hushing used to end it, and
  the phone came back fully audible. Shhh now moves the ring and media volume
  sliders and nothing else, so it can neither start nor end those modes — under
  every kind of DND, including "Alarms only" and "Total silence".
- 🔊 **Hushing during Do Not Disturb now really hushes.** It used to leave the
  ringer alone and lean on your DND for the silence.
- 📱 **The Quick Settings tile no longer closes the notification panel.** It now
  behaves like Wi-Fi or the torch: it flips, and the panel stays where you left it.

### Added
- 🌍 **Five more languages** — Spanish, Portuguese, Simplified Chinese, Japanese
  and Korean, joining English, French and Arabic.
- ⏰ **Alarms are guaranteed untouched.** Shhh never changes alarm volume, so a
  hushed phone still wakes you. Now locked down by tests.

### Changed
- 🔓 **Do Not Disturb access is no longer required.** Shhh works with no special
  permission. The grant is only needed to hush while one of your DND modes is
  already running, and the setup card now says so instead of looking like an error.
- 🤝 **Your Do Not Disturb wins.** While one of your modes is on, un-hushing
  restores the sliders but the phone stays as quiet as that mode says.

### Removed
- 🔕 **The "Silent" hush option.** Hushing is always vibrate now. Reaching a truly
  silent ringer forces Android to switch Do Not Disturb on — and off again
  afterwards — which is exactly the interference this release removes.

## [1.3.0] - 2026-08-30

### Added
- **Built-in updater.** Settings gains an "Updates" section: a manual "Check
  for updates" row asks the GitHub releases API for the latest version,
  downloads the APK and hands it to Android's installer (behind the system's
  one-time "Install unknown apps" grant), and an optional automatic check —
  **off by default** — runs at most once a day when the app opens and prompts
  once per new version. This adds the `INTERNET` and
  `REQUEST_INSTALL_PACKAGES` permissions; the network is used exclusively for
  the release check and the APK download, and nothing is ever uploaded
  (README and PRIVACY updated accordingly).
- **Contact the developer.** An About row that opens a pre-filled email to
  7sStudio@tutamail.com for bugs, feature requests and questions.
- **Release smoke tests** (`scripts/release-smoke-test.sh`, and a CI job) that
  run a minified, shrunk release build on a device/emulator: cold start plus
  the full widget pipeline (receiver → WorkManager → Glance → RemoteViews).
  All other tests exercise debug artifacts, so R8/resource-shrinker breakage
  was previously invisible until a release reached a phone.

### Changed
- **No more corner or edge animations, anywhere.** Revealed content used to
  expand from the top-start corner (quiet-hours dial and day chips, the fixed
  restore slider, the countdown card) and screens slid in horizontally; every
  reveal and transition now uses a quick 150 ms in-place fade
  (`ui/Transitions.kt` — the app-wide rule is centered fade or nothing).
- The project no longer targets F-Droid: the fastlane metadata and the
  F-Droid-specific build tweaks are gone. Distribution is GitHub Releases
  (plus the new in-app updater).

### Fixed
- **The home-screen widget no longer shows "Can't load widget"** in release
  builds (reported on a Pixel 10 running Android 17, but affected every
  device). R8 stripped the zero-argument constructor of WorkManager's
  `OverwritingInputMerger`, which WorkManager instantiates reflectively, so
  every Glance widget-update worker crashed before publishing the widget's
  views. A ProGuard keep rule for `androidx.work.InputMerger` subclasses fixes
  it.
- **The widget no longer freezes on a stale state after a toggle** (e.g. stuck
  on "Hushed" after a successful un-hush, until its next half-hourly update).
  Glance keeps a widget's composition alive between updates and only
  re-executes it when state it can observe changes; the widget read
  AudioManager directly inside the composition, which the snapshot system
  cannot see, so refreshes while a session was alive skipped recomposition and
  re-published the old UI. The composition now reads a snapshot-backed state
  holder that every refresh re-seeds from the phone's live state. As added
  hardening, the controller also waits — bounded at 200 ms — for an
  asynchronously-applied ringer write to be readable before surfaces refresh.
- The Quick Settings tile's state receiver is now verifiably unregistered on
  an unbind kill (test-only gap: `onDestroy` was untestable under Robolectric
  and had slipped out of the coverage gate).

## [1.2.0] - 2026-08-27

### Added
- **Multilingual support** — the app is now fully translated into **French** and **Arabic**, including Right-to-Left (RTL) layout support.
- **Troubleshooting link** — added "dontkillmyapp.com" reference in settings to help with OEM battery optimization issues.
- New integration tests for scheduling and localization logic.
- Full unit-test coverage of every layer, including the Compose screens, the
  Glance widget, the Quick Settings tile and the `ToggleActivity` trampoline —
  277 headless tests. `koverVerifyDebug` now gates coverage in CI.
- `android:roundIcon`, so launchers that ask for a round icon get the adaptive
  one that was already in the project but never referenced.

### Changed
- **Minimum Android version is now 14 (API 34)**, up from 12 (API 31). Every
  `Build.VERSION.SDK_INT` fork and every `ContextCompat` shim in the app is gone
  with it: the trampoline activity, the tile, the momentary foreground service,
  the notification permission check and the "add tile" flow now call the modern
  API directly.
- Repository moved to `7sStudio/shhh-app`; the in-app "Source code" link and the
  privacy contact point at the new location.
- Dependencies updated to their latest stable versions: Kotlin/Compose compiler
  plugin 2.4.10, coroutines 1.11.0, Robolectric 4.16.1, MockK 1.14.11, and the
  GitHub Actions used by CI. AGP, Gradle, the Compose BOM and the AndroidX
  libraries were already current.

### Fixed
- **A refused media-volume change no longer reports the whole hush/un-hush as
  failed.** The ringer moves first and its outcome alone decides the result, so
  a volume write that Android declines can no longer leave the phone audible
  while the timer stays armed and the tile and widget still read "hushed".
- **A hush timer that cannot restore is no longer thrown away.** `onTimerFired`
  now clears the stored timer and its notification only after the restore has
  actually succeeded, so the countdown's "Restore now" action survives a Do Not
  Disturb grant that was revoked mid-timer.
- **Clock faces follow the phone.** The quiet-hours dial, the home screen
  summary and the countdown notification asked `java.time` for a "short" time,
  which ignores both the per-app language and the system 24-hour setting — a
  24-hour phone could read "11:00 PM" on the dial and 23:00 in the time picker.
  They now all go through the platform formatter.
- Removed dead code found while covering it: an unused `trailing` parameter on
  the settings rows and an unreachable fallback in `QuietHours.nextStart`.
- Cleared every Android Lint and Kotlin compiler warning in the project
  (autoboxed `mutableStateOf`, `Uri.parse` over the KTX extension, the
  deprecated `android:allowBackup`, a redundant `-v26` resource qualifier).
- Dropped two strings no layout or code referenced.

## [1.1.0] - 2026-08-27

### Added
- **Timed hush** — 15 min / 30 min / 1 h / 2 h chips; sound returns automatically at the exact minute.
- **Quiet hours** — automatic schedule with start/end times and per-weekday selection.
- **Live countdown notification** (optional) — Android 16+ Live Update chip with time remaining and a "Restore now" action.
- **Hush behavior settings** — vibrate or silent ringer; restore media to the previous level or a fixed percentage.
- **Bluetooth headphones option** — media volume comes back when headphones connect; ringer stays hushed.
- **Launcher shortcuts** — long-press the app icon: Toggle, Hush 30 min, Hush 1 hour.
- **Automation intents** — `ToggleActivity` accepts HUSH / UNHUSH / TOGGLE / RESTORE_MEDIA actions (Tasker, routines, `am start`).
- Redesigned home screen and a new grouped settings screen.

### Changed
- "Hushed" now recognizes silent mode as well as vibrate, however it was set.
- Scheduled transitions run through a momentary foreground service (required by Android 16+ audio hardening).

## [1.0.0] - 2026-08-27

### Added
- One-tap quiet mode: ringer to vibrate + media volume to 0, and back with previous-volume restore.
- Quick Settings tile, Glance home screen widget, Material 3 Expressive app with Material You dynamic color.
- Invisible trampoline activity working around Android 16+ background audio hardening.
