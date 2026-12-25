# Momentum — Build Status & Verification Checklist

Last updated: 2026-12-25 (**v0.2.0** — illustrated Kite scenes, tactile UI polish & full-bleed widgets)

## Gate Progress
| Gate | Scope | Status | Evidence / Remaining Gap |
|---|---|---|---|
| **Gate A** | Foundation, Gradle project, DB round-trip, widget stub, risk/policy spike | Verified | `:core-domain:test` 30/30, Room `1.json` schema exported, `manual` & `assisted` APKs built, merged manifests audited |
| **Gate B** | Onboarding stories + setup, real goal, first win, streak=1, Kite vector, widget update, win animation, recovery | Verified (Emulator API 35) | Full offline flow tested live: Stories 1–4 → Programming setup → saved real day 1 → `WinCelebrationDialog` → `Today` earned `1 day` + gold star → survived `force-stop` cold restart |
| **Gate C** | App groups, exclusions, manual/insights/assisted pause modes, disclosures, diagnostics, `SessionReducer` traces, Focus timer, intervention UI | Verified (Unit/Build + Disclosure UI) | 6/6 reference traces + 500-step fuzz invariant test green; `assisted` prominent disclosure modal verified visually on API 35; live 3rd-party app Accessibility timing pending physical hardware |
| **Gate D** | Full calendar, DST/zone/grace rules, milestones, 3 responsive widget sizes, per-instance config, pin flow, motion system, TalkBack, reminders | Verified (Unit + Live Pin/Render) | Full-bleed illustrated Glance `MomentumGlanceWidget` pinned via `requestPinAppWidget` on Pixel Launcher (`id=2`, `RemoteViews` bound, rendered `kite_scene_win` + `1 day · ★ Done today`); 3rd-party launcher & resize sweep pending physical hardware |
| **Gate E** | 8+ starter paths, custom projects, Watch-to-Build `ACTION_SEND`, XP/skill ledger, reward shelf, optional earned entertainment, weekly metrics | Verified (Unit + Live UI) | BenefitLedger A22–A25, StarterCatalog (8 paths), WatchToBuild A26 (`javascript:alert(1)` warning verified live via `ACTION_SEND`), Focus/Progress UI visually polished |
| **Gate F** | Optional AI fallback interface, experimental bandit, SAF JSON/CSV export, erase-all, manifest audit, release validation, QA screenshots | Verified (Build/Lint/R8 + Emulator QA) | `lintManualDebug` 0 errors; `app-manual-release-unsigned.apk` (2.88 MB) R8-minified + `lintVitalManualRelease` passed; v0.2.0 light/dark/widget screenshots visually inspected |

## Verified Build & Test Results (2026-12-25, v0.2.0)
- `:core-domain:test`: **30 / 30 passed** (0 failures, 0 errors; cached unchanged from v0.1.0):
  - `StreakFixturesTest`: 9 passed
  - `SessionReducerTest`: 8 passed (includes 500-step randomized fuzz invariant test)
  - `BenefitLedgerTest`: 6 passed
  - `PlannerAndMetricsTest`: 7 passed (including separate `javascript:` and `file:///` scheme assertions)
- `:app:testManualDebugUnitTest`: **3 / 3 Robolectric SDK 35 passed** (`MomentumIntegrationTest`: A04/A06 idempotency & concurrency, A10/A11 widget snapshot & privacy modes, A30/A31 formula-safe CSV & erase-all)
- `:app:lintManualDebug`: **BUILD SUCCESSFUL (0 errors)**
- `:app:assembleManualDebug`: `app/build/outputs/apk/manual/debug/app-manual-debug.apk` (**22.25 MB**, SHA-256 `e14b59469a561b805348c6945a74575adef3abfd3110df3333ad4b5bbb3840b4`)
- `:app:assembleAssistedDebug`: `app/build/outputs/apk/assisted/debug/app-assisted-debug.apk` (**22.29 MB**, SHA-256 `57c5c5212d7c7a67522a02b8d347362e0aeb63390233ea501b7224ef970f5c6c`)
- `:app:assembleManualRelease`: `app/build/outputs/apk/manual/release/app-manual-release-unsigned.apk` (**2.88 MB**, SHA-256 `3e268b1f113e614400af606ac362f9ff84510441d2deaa036881272536265587`, R8-minified, resource-shrunk, `lintVitalManualRelease` passed)
- Live Android 15 (API 35) emulator verification (`emulator-5554`, temporary AVD removed after QA): v0.2.0 illustrated Story 1 & Story 4, Day 1 save & star-confetti Win Celebration, Today light & dark mode, twilight Recovery sheet, Focus `Steady glide` banner, Projects dark mode gold progress bar, midnight-sky Progress card, Pixel Launcher pin preview & live rounded full-bleed Glance widget (`id=2`, `RemoteViews`, `1 day · ★ Done today`), and widget tap launch back into Momentum. (`Watch-to-Build` `javascript:alert(1)` warning and `assisted` prominent disclosure modal were verified in v0.1.0.)
- Merged manifest audit (unchanged from v0.1.0; v0.2.0 added drawable assets and UI code only): zero `INTERNET`, zero `QUERY_ALL_PACKAGES`, zero `SYSTEM_ALERT_WINDOW`, zero `SCHEDULE_EXACT_ALARM`, zero `USE_FULL_SCREEN_INTENT`, `allowBackup="false"`. WorkManager transitively merges `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, and `FOREGROUND_SERVICE` (`SystemForegroundService`). `manual` contains zero `PACKAGE_USAGE_STATS` and zero `BIND_ACCESSIBILITY_SERVICE`.

## v0.2.0 Visual Overhaul Summary
- Five cohesive original Kite sky-manta illustrations (`kite_scene_{win,morning,evening,grace,focus}.jpg`, 640×640 Q88, 203 KB total in `app/src/main/res/drawable-nodpi/`).
- Tactile 3D bottom-lipped cards and buttons with spring press physics, haptics, staggered entrance animations, tab crossfades, and Reduce Motion static fallbacks.
- Full-bleed illustrated Glance widget (`RGB_565` bitmap decoded once in `provideGlance` with baked readability scrim) across Compact, Wide, and Large layouts; updated `widget_preview_momentum.xml`.
- Connected gold constellation 7-day strip, 18-star confetti Win Celebration with spring overshoot streak counter and `+XP` badge, midnight-sky Progress card, and gold project progress bars.

## Earlier Visual QA Fixes (v0.1.0, Retained)
1. `WatchToBuildParser.kt`: caught colon-only unsafe schemes (`javascript:alert(1)`) so `validationWarning` displays immediately in Watch-to-Build UI.
2. `ProjectsScreen.kt`: refined 3-segment header to `Active | Templates | Ideas` with `icon = {}` to prevent text crowding.
3. `ProgressScreen.kt`: removed checkmark icon on `Week | Month | All time` segments for crisp balanced padding.
4. `FocusScreen.kt`: removed sharp `.take(18)` truncation on optional project chips (`TextOverflow.Ellipsis`) and placed `Custom minutes (1–180)` on its own clean row below aligned duration chips.

## Remaining External / Hardware Pending Items
- Physical **Nothing Phone (3a)** verification & second launcher grid/resize test (no physical device connected).
- Live `MomentumAccessibilityService` timing measurement across two real third-party apps on a physical Android 15/16 device.
- Google Play Console Sensitive Permissions declaration, demo video & review before any Play Store distribution of `assisted`.
- Production release signing keys (intentionally not generated or configured).
- Android 12 (API 31) and Android 16 (API 36) instrumented runs; TalkBack audio walkthrough & 200% font scale sweep on physical hardware.
