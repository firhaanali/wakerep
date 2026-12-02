# CLAUDE.md — project guide for AI assistants

WakeRep is a GPL-3.0 fork of Upupup (Purgator/Upupup, by Aymeric) maintained by
firhaanali: a lightweight, free Android alarm-clock app (Kotlin + classic Views, no
Compose/DI/Room) with "wake-up missions" you must complete to stop the alarm. The fork
adds camera movement missions (squat, jumping jack) — see `PRD.md` (local, untracked).
Every user-facing string exists in EN (`values/strings.xml`) and FR (`values-fr/`).

Identity: `applicationId = io.github.firhaanali.wakerep`, app name WakeRep. The Kotlin
package / `namespace` intentionally stays `fr.arichard.upupup` so upstream fixes merge
cleanly (remote `upstream`, fetch only). Keep LICENSE and the Upupup attribution.

## Non-negotiable invariants

1. **The alarm must always ring.** Alarms register via `AlarmManager.setAlarmClock()`
   (exact, Doze-exempt). `BootReceiver` re-arms on boot/update/time change. Repeating
   alarms re-arm their next occurrence *at fire time* in `AlarmReceiver`, before the
   ring UI even starts. Never weaken this path.
2. **Missions must not be cheatable.** Shake uses hysteresis + refractory
   (`ShakeDetector`: >3.2g trigger, <1.6g reset, 400ms window = one physical shake, one
   count). Steps rejects shake-spikes via a parallel accelerometer watch. If a mission's
   sensor/permission is missing at ring time, fall back — never to "just stop". Sensor
   missions fall back to shake; camera missions (squat, jumping jack) fall back to Math
   (camera denied/failed, or no body detected for 60s).
3. **No self-updater.** Upupup's GitHub updater was removed (no INTERNET permission;
   all camera processing is on-device). Don't re-add network access without asking.

## Build / test / release

```bash
./gradlew assembleDebug          # debug build
./gradlew test                   # JVM unit tests (~18, must stay green)
./gradlew lintDebug              # lint gate — zero errors expected
./gradlew assembleRelease        # signed if keystore.properties present
```

- JDK 17 is required by AGP; configure Gradle to use it locally (for example via
  `JAVA_HOME`). SDK path in `local.properties` (gitignored) must point to an
  installed Android SDK. Gradle 8.13 / AGP 8.9.2 / Kotlin 2.0.21, minSdk 26, target 34,
  compileSdk 36 (Android 16 Live Updates APIs).
- Signing: `release.keystore` + `keystore.properties` at repo root, **gitignored**.
  They are a copy of the DNS67 certificate; recover only from a secure backup if
  missing. Never commit them.
- No emulator/device is available in the dev environment: verification = build + unit
  tests + lint, and flag anything that really needs an on-device check in the summary.

**Release steps** (owner asks for releases explicitly):
1. Add concise, emoji-prefixed `release_notes_X_Y` arrays to `values/release_notes.xml` and `values-fr/release_notes.xml`, then register the version in `core/ReleaseNotes.kt`. `ReleaseNotesTest` enforces the registry, translations, and emoji prefix.
2. Bump `versionCode` (+1) and `versionName` in `app/build.gradle.kts`; commit `Version X.Y`.
3. `./gradlew assembleRelease`; publish on the owner's own GitHub repo (no `origin` yet — ask).

## Conventions

- **Plain-text commit messages**: imperative summary, no gitmoji or emoji (this fork's
  rule; upstream Upupup history keeps its gitmoji). One logical feature per commit.
  No AI co-author trailers.
- Small, dependency-light code. Persistence = JSON in `SharedPreferences` (no DB).
- Every new user-facing string goes to both `values/strings.xml` and `values-fr/`.
- Add/adjust unit tests for pure logic (trigger math, JSON round-trip + legacy
  migrations, mission generators, version comparison).
- JSON schema changes to `Alarm` need a legacy-migration branch in `fromJson` + a test
  (see `output`/`routinePackage` migrations for the pattern).

## Architecture map (`app/src/main/java/fr/arichard/upupup/`)

| File | Role |
|---|---|
| `core/Alarm.kt` | Model + `nextTrigger()` + JSON (enums: `Mission`, `Output`, `RoutineType`) |
| `core/AlarmStore.kt` | Alarm list + snooze state (SharedPreferences) |
| `core/AlarmScheduler.kt` | `setAlarmClock` registration + pre-alarm heads-up scheduling |
| `core/AlarmReceiver.kt` | Fire + pre-alarm notification; re-arms repeats; starts service |
| `core/AlarmService.kt` | Foreground ring: sound (per-alarm volume forced on alarm stream, ramp, output routing), vibration, full-screen intent, 5-min auto-snooze timeout, `current` static read by the UI |
| `core/UpcomingAlarm.kt` | Dismiss a ring in advance (skip next occurrence / drop snooze / turn off) + heads-up notification with its "Skip this ring" action |
| `core/BootReceiver.kt` | Re-arm after boot/update/clock change |
| `core/TimerStore.kt` / `StopwatchStore.kt` | Countdown & stopwatch persistence (stopwatch uses `elapsedRealtime`) |
| `core/Prefs.kt` | App settings (swipe snooze, default output, pre-alarm lead, time-picker mode, release notes…) |
| `core/RoutineRunner.kt` | After-stop routine: open app / TTS phrase / assistant query |
| `core/AppVersion.kt` | Installed version + dotted-version comparison |
| `core/ReleaseNotes.kt` | Bundled per-version release notes and selection after updates |
| `mission/ShakeDetector.kt`, `StepDetector.kt`, `MathMission.kt`, `MemoryMission.kt` | Mission engines |
| `mission/PoseMission.kt` | Squat mission engine: front camera via CameraX `MlKitAnalyzer` (landmarks in preview coordinates) + ML Kit pose (bundled, offline) + `RepCounter`; reports frames/reps and camera failure |
| `mission/pose/*` | Pure pose logic (JVM-tested): joint angles, `SquatClassifier`, `RepCounter` (UP→DOWN→UP, 0.6 s min, visibility and size gates), `BodyWatchdog` (60 s), `PoseCsv` recordings |
| `mission/MissionFallback.kt`, `mission/SkeletonView.kt` | Camera mission → Math fallback rule; skeleton overlay |
| `core/SwitchState.kt` | The alarm switch's three positions (off / skip next ring / on) and its tap cycle |
| `MainActivity.kt` | Bottom nav: Alarms (list + fixed 40dp next-ring banner) / Timer (preset +time buttons) / Stopwatch; switch tap cycle + snackbar undo; long-press menus; permission onboarding; 1s ticker |
| `TriStateSwitch.kt` | Custom-drawn three-position switch on alarm cards (display only; the owner decides the next state) |
| `LongPressMenu.kt` | `View.setLongPressMenu { actions }`: the popup behind every long-press shortcut |
| `AlarmEditActivity.kt` | Editor: wheel-or-clock time picker, day toggles, mission bottom sheet (illustrated cards + chips + "Try it" preview), snooze/output/routine dialogs, unsaved-changes diff dialog |
| `RingActivity.kt` | Lock-screen ring UI: slide-to-stop (no mission) or big start-mission button; swipe-up-to-snooze (animated helper) or button; the six missions (squat shows camera + skeleton + "7 / 15"); shake fills screen bottom→top + haptic blip; preview mode via `EXTRA_PREVIEW_*` |
| `SettingsActivity.kt` | Output default, time-picker style, pre-alarm lead, swipe snooze, mission quiet, release-notes preference |

## UX decisions already settled (don't relitigate)

- Alarm switch is three-state, no dialog: tap = on → next ring skipped (thumb half-way,
  card says which ring) → off → on; the half state returns to on by itself once the
  skipped time has passed. One-shot alarms go straight on ↔ off.
- Long-press gives shortcuts nearly everywhere (cards, banner, +, tabs, timer,
  stopwatch, editor rows, settings rows) — never on the ring screen, where it could
  only help cheating.
- Mission alarms: big **Start mission** button; completing the mission stops the alarm.
  Slide-to-stop only for mission-less alarms. Snooze = swipe-up by default (setting for
  a button instead).
- Ring screen pops instantly via the **overlay permission** (`SYSTEM_ALERT_WINDOW`,
  prompted on app open) + full-screen intent as fallback; activities also call
  `RingActivity.openIfRinging` on resume/tick.
- Theme: "comfy" warm cream (light) / candle-lit brown (dark); ring screen keeps a fixed
  dark gradient with `ring_accent` orange. Bottom nav icons+labels, accent when active.
- Next-alarm banner: fixed 40dp single line.
- Sound output: global setting, per-alarm override, effective output icon always shown
  on each alarm card.

## Known sharp edges

- `RingActivity` is `singleInstance`; previews convert to a real ring via `onNewIntent`.
- Notification ids: 1 ring, 3 timer, 4 stopwatch, 100+ pre-alarm / snoozed heads-ups.
- A skipped occurrence is `skip_until_<id>` in `AlarmStore` (for a cancelled snooze it holds the snooze time, so no regular occurrence is lost); always compute the real next ring with `AlarmStore.nextRing()`, not `Alarm.nextTrigger()`.
- The ringing notification reposts itself from its delete intent (Android 14+ lets users swipe ongoing notifications).
- `AlarmService.stopRinging()` restores the user's alarm-stream volume — keep symmetric.
- Wheel time picker: values typed but not committed are flushed in
  `AlarmEditActivity.currentDraft()` via `clearFocus()`.
- Shake feel is tuned by three constants in `ShakeDetector`; the owner tests on a real
  device and gives feedback — expect requests to retune.
- Squat mission: the camera permission is asked in the editor, never on the ring screen.
  At ring time no permission, camera failure, 30 consecutive detection failures, 60 s
  without a body or 2 min without a counted rep → Math level 2. `PoseMission.close()`
  must never throw (unbind before clearing the analyzer). `RingActivity` handles
  rotation itself (`configChanges`) so a rotating phone doesn't reset the count. ML Kit's telemetry `INTERNET` permission is stripped in
  the manifest (`tools:node="remove"`); `ACCESS_NETWORK_STATE` stays for its JobScheduler.
- Release ships only `arm64-v8a` + `armeabi-v7a` with compressed native libs (~18 MB APK).
- The debug build adds a "WakeRep pose test" launcher (`app/src/debug/`) with live squat
  count and landmark CSV recording; recordings go to `src/test/resources/pose/`.
- OEM battery managers (Xiaomi…) may delay the pre-alarm (`setExactAndAllowWhileIdle`);
  the real alarm is unaffected (`setAlarmClock`).
