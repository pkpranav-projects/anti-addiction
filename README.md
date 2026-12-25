<div align="center">

# Momentum

**Choose where the next five minutes go.**

An offline-first native Android digital wellbeing companion featuring **Kite**, an original tiny sky manta.
No account. No cloud. No ads. No `INTERNET` permission.

[![Release](https://img.shields.io/github/v/release/pkpranav-projects/anti-addiction?include_prereleases&label=release&color=2457C5)](https://github.com/pkpranav-projects/anti-addiction/releases)
[![Android](https://img.shields.io/badge/Android-API%2026--36-1E7A78)](#tech-stack)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3.20-7F52FF)](#tech-stack)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-2457C5)](#tech-stack)
[![License: MIT](https://img.shields.io/badge/License-MIT-FFBD55)](LICENSE)

[Downloads & Releases](https://github.com/pkpranav-projects/anti-addiction/releases) · [Screenshots](#screenshots) · [Features](#features) · [Flavors & Privacy](#build-flavors--privacy) · [Build & Run](#build--run) · [Docs](#documentation)

</div>

---

## Why Momentum

A short break can turn into a long scroll without intending it. Telling someone to "just work harder" misses the three moments that actually matter:

1. **Before opening** — make the next small choice effortless to see.
2. **During a session** — give a break one ending you chose in advance, even when switching between apps in the same group (`3 min + 2 min = one 5-minute break`).
3. **After stopping** — offer a quiet rest option or a manageable 2-minute step that fits your energy.

Momentum is a self-directed wellbeing tool. It makes no medical, diagnostic, dopamine, or addiction-treatment claims, and never optimizes for time spent inside the app.

---

## Screenshots

Captured from `emulator-5554` (Android 15 / API 35) using synthetic test data.

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/onboarding-story1.png" width="180" alt="Onboarding Story 1"/><br/><sub><b>Story 1</b> — Five minutes</sub></td>
    <td align="center"><img src="docs/screenshots/onboarding-story4.png" width="180" alt="Onboarding Story 4"/><br/><sub><b>Story 4</b> — Small daily win</sub></td>
    <td align="center"><img src="docs/screenshots/win-celebration.png" width="180" alt="Win celebration"/><br/><sub><b>Day 1 win</b> — Kite &amp; star confetti</sub></td>
    <td align="center"><img src="docs/screenshots/today-light.png" width="180" alt="Today light mode"/><br/><sub><b>Today</b> — Light mode</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/today-dark.png" width="180" alt="Today dark mode"/><br/><sub><b>Today</b> — Dark mode</sub></td>
    <td align="center"><img src="docs/screenshots/recovery-sheet.png" width="180" alt="Recovery break sheet"/><br/><sub><b>Recovery</b> — Twilight break sheet</sub></td>
    <td align="center"><img src="docs/screenshots/focus.png" width="180" alt="Focus screen"/><br/><sub><b>Focus</b> — Steady glide &amp; presets</sub></td>
    <td align="center"><img src="docs/screenshots/projects-dark.png" width="180" alt="Projects dark mode"/><br/><sub><b>Projects</b> — Dark mode &amp; progress</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/progress.png" width="180" alt="Progress screen"/><br/><sub><b>Progress</b> — Honest coverage &amp; XP</sub></td>
    <td align="center"><img src="docs/screenshots/watch-to-build.png" width="180" alt="Watch-to-Build safety warning"/><br/><sub><b>Ideas</b> — Safe scheme check (v0.1)</sub></td>
    <td align="center"><img src="docs/screenshots/assisted-disclosure.png" width="180" alt="Assisted Accessibility disclosure"/><br/><sub><b>Assisted</b> — Disclosure (v0.1)</sub></td>
    <td align="center"><img src="docs/screenshots/home-widget.png" width="180" alt="Live Jetpack Glance widget"/><br/><sub><b>Glance Widget</b> — Full-bleed on API 35</sub></td>
  </tr>
</table>

---

## Downloads & Releases

Grab built APKs and release notes from the **[Releases tab](https://github.com/pkpranav-projects/anti-addiction/releases)** (latest: **v0.2.0** pre-release).

| Artifact | Flavor | Installable? | Purpose |
|---|---|---|---|
| `app-manual-debug.apk` (22.25 MB) | `manual` | Yes (debug-signed) | Offline Play-safe baseline — zero sensitive permissions |
| `app-assisted-debug.apk` (22.29 MB) | `assisted` | Yes (debug-signed) | Adds opt-in Usage Insights & Accessibility Pause Assistant |
| `app-manual-release-unsigned.apk` (2.88 MB) | `manual` | No (unsigned) | R8-minified, resource-shrunk release build validation |

> **Pre-release notice:** Release APKs are not signed with production keys. No Google Play approval is claimed for the `assisted` flavor (which requires Play Console Sensitive Permissions declaration, demo video, and manual review).

---

## Features

- **First 90 seconds onboarding** — Splash API into 4 swipeable story screens (`Practice` mode grants zero streak/XP), optional personal setup, fast Skip path, and one real first-day save.
- **Trustworthy daily streaks** — One unified streak across task output, offline confirmation, `≥ 2 min` focus, `≥ 2 min` or concrete accessible recovery, and applied learning. Uses `ZoneId`-safe day boundaries (DST-aware, never assumes 86,400 s), monotonic `earningDaySeq` for deferred time-zone changes, 1 free grace credit (replenishes after 7 distinct earned days post-use), undo/recomputation, and single atomic Room transactions.
- **Home-screen widgets (Jetpack Glance 1.2.0)** — Full-bleed edge-to-edge illustrated sky-scene artwork across resizable `Compact` (2×2), `Wide` (4×2), and `Large` (4×3/4×4) layouts with baked readability scrim, per-instance configuration (`Kite` vs numeric-only, show/hide private details), 10 priority states, launcher pin request, and `RGB_565` in-memory downsampled bitmaps decoded outside `provideContent` within Android 17's `6 * W * H` `RemoteViews` memory cap.
- **Original Kite companion, illustrated scenes & tactile motion** — Five cohesive sky-manta scene illustrations (`win`, `morning`, `evening`, `grace`, `focus`; 203 KB total in `drawable-nodpi`), tactile 3D bottom-lipped cards and buttons with spring press physics & haptics, 18-star confetti win celebration with spring overshoot counter and `+XP` badge, connected gold constellation 7-day strip, staggered entrance motion, tab crossfades, animated Canvas Kite (rosy cheeks, periodic blinks, S-curve tail sway, ambient sparkles), adaptive & monochrome launcher icons, and full Reduce Motion static fallbacks.
- **Projects & Watch-to-Build** — 8 finite starter paths (Android study app, AI, defensive cybersecurity, speaking, drawing, writing, fitness, product launch) plus custom goals, milestones, private offline completions, and an `ACTION_SEND` share receiver that validates URL schemes/lengths and never fetches links automatically.
- **Focus & shared breaks** — `2, 5, 10, 15, 25, 40, 60 min` or custom sessions anchored to monotonic `elapsedRealtime` + `bootId`, pause/resume/partial stop, plus a manual 5-minute shared break flow (`3 min + 2 min = 5 min`).
- **Session state machine (`SessionReducer`)** — Pure Kotlin serialized reducer with cross-app shared budgets, 90 s departure grace, single 2-min extension, owner override, rapid-return / multi-app hopping escalation heuristics, 10-min prompt quiet period, split-screen ambiguity fail-open, and immediate teardown on revocation/screen off.
- **Optional rewards & honest metrics** — Reversible integer XP ledger (highest rate per shared `activityId`, 1 level / 250 XP, hideable), real-world reward shelf, optional earned entertainment (disabled by default: 5 min per full 15 active focus min, 30 min/day cap, integer seconds), deterministic rest ranking (`+3 pinned`, `+2 need`, `+1 energy`, `+1 helpful`, `-2 repeat`, `-2 two dislikes`; hard exclusions immutable), honest weekly observations with explicit denominators/missingness, and a `LocalModelUnavailablePlanner` template fallback (zero fake AI output).
- **Privacy & data rights** — Local-only storage (`allowBackup="false"`, backup & device-transfer exclusions), Storage Access Framework JSON and formula-injection-safe CSV export, clear usage history, reset suggestions, and full erase-all.

---

## Build Flavors & Privacy

Momentum splits Play-sensitive code into two product flavors on the `protectionTier` dimension:

| Capability / Permission | `manual` | `assisted` |
|---|---|---|
| `android.permission.INTERNET` | Omitted | Omitted |
| `android.permission.QUERY_ALL_PACKAGES` | Omitted (scoped `<queries>` only) | Omitted (scoped `<queries>` only) |
| `android.permission.SYSTEM_ALERT_WINDOW` | Omitted | Omitted |
| `android.permission.SCHEDULE_EXACT_ALARM` | Omitted | Omitted |
| `android.permission.USE_FULL_SCREEN_INTENT` | Omitted | Omitted |
| `android.permission.POST_NOTIFICATIONS` | Optional (opt-in reminder) | Optional (opt-in reminder) |
| `android.permission.RECEIVE_BOOT_COMPLETED` | Yes (reconcile / widget refresh) | Yes (reconcile / widget refresh) |
| `android.permission.PACKAGE_USAGE_STATS` | **Omitted** | Optional, separate disclosure |
| `BIND_ACCESSIBILITY_SERVICE` | **Omitted** | Optional, separate disclosure (`isAccessibilityTool="false"`, `canRetrieveWindowContent="false"`, `typeWindowStateChanged` only, `TYPE_ACCESSIBILITY_OVERLAY`) |

> **Merged-manifest transparency:** AndroidX WorkManager transitively merges `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, and `FOREGROUND_SERVICE` (`SystemForegroundService`). Momentum itself never declares or starts a foreground service or network call. See [docs/privacy-and-policy.md](docs/privacy-and-policy.md) for the complete inventory and disclosure copy.

---

## Architecture & Tech Stack

```mermaid
flowchart LR
    UI["UI / Glance Widget / Notifications"] --> VM["MainViewModel"]
    VM --> Repo["MomentumRepository (Room tx)"]
    Repo --> Domain[":core-domain (Pure Kotlin)"]
    Domain --> Repo
    Repo --> DB[("Room 2.8.5 + DataStore")]
    DB --> Flow["Kotlin Flow"]
    Flow --> UI
```

- **Modules:**
  - `:core-domain` — Pure Kotlin JVM (zero Android/Room imports): `DayPolicy`, `StreakCalculator`, `SessionReducer`, `BenefitLedger`, `StarterCatalog`, `TemplatePlanner`, `WatchToBuildParser`, `NextActionPlanner`, `ExperimentalContextualBanditRanker`, `WidgetStateResolver`, `MetricsCalculator`, `CsvExporter`.
  - `:app` — Android Kotlin app with isolated packages: `core/data`, `core/design`, `core/platform` (`src/manual` & `src/assisted`), `widget`, `feature/{onboarding,today,projects,focus,progress,settings}`.
- **Tech stack:** Gradle `9.1.0`, AGP `9.0.1` (built-in Kotlin), Kotlin `2.3.20`, KSP `2.3.6`, Compose BOM `2026.03.01`, Material 3, Navigation 3 `1.0.1`, Room `2.8.5` (schema export `1.json`), DataStore `1.2.0`, Glance `1.2.0`, WorkManager `2.11.1`, Core Splashscreen `1.2.0`, Coroutines `1.10.2`, `kotlinx.serialization` `1.9.0`. `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`.

---

## Build & Run

Requires **JDK 17** and Android SDK Platform 36.

```powershell
# PowerShell (Windows)
$env:JAVA_HOME = 'C:\Program Files\Microsoft\jdk-17.0.20.8-hotspot'

# Run pure Kotlin domain unit tests (30 tests)
.\gradlew.bat :core-domain:test

# Run app Robolectric integration tests (3 tests) & lint (0 errors)
.\gradlew.bat :app:testManualDebugUnitTest :app:lintManualDebug

# Assemble debug & unsigned release APKs
.\gradlew.bat :app:assembleManualDebug :app:assembleAssistedDebug :app:assembleManualRelease
```

Install a debug APK on a connected device or emulator:

```powershell
adb install -r app\build\outputs\apk\manual\debug\app-manual-debug.apk
```

Pin the widget from **Settings → Home-screen widget → Pin widget to home screen** (or long-press your home screen → **Widgets** → **Momentum**). To reproduce the `3 min + 2 min` shared break without special access, open **Focus → Start a manual 5-min shared break**.

---

## Verification Status & Known Gaps

Verified on `2026-12-25` (**v0.2.0**):
- `:core-domain:test` — **30 / 30 passed** (includes 500-step `SessionReducer` fuzz invariant test).
- `:app:testManualDebugUnitTest` — **3 / 3 passed** (Robolectric SDK 35: A04/A06, A10/A11, A30/A31).
- `:app:lintManualDebug` — **0 errors**; `app-manual-release-unsigned.apk` (2.88 MB) R8-minified with `lintVitalManualRelease` passing.
- Live Android 15 (API 35) emulator QA — verified v0.2.0 illustrated Story 1 & Story 4, Day 1 save & star-confetti Win Celebration, Today light & dark modes, twilight Recovery sheet, Focus `Steady glide` banner, Projects dark mode gold progress bar, midnight-sky Progress card, real Pixel Launcher pin preview & rounded full-bleed Glance widget (`1 day · ★ Done today`), and widget tap launch into Momentum. (`Watch-to-Build` warning and `assisted` prominent disclosure screenshots were captured in `v0.1.0` and remain unchanged.)

Pending external/hardware verification:
- Physical **Nothing Phone (3a)** testing, second-launcher grid/resize checks, TalkBack audio walkthrough, and 200% font scale sweep.
- Live `MomentumAccessibilityService` timing measurement between two real third-party apps on physical Android 15/16 hardware.
- Google Play Console Sensitive Permissions review & demo video for `assisted` prior to any Play Store distribution.
- Production release signing keys (intentionally omitted).

---

## Extending Momentum

- **Break rules / grace policy:** Edit defaults in `core-domain/.../session/SessionModels.kt` (`AppGroup`) or `core-domain/.../streak/StreakCalculator.kt`.
- **Add a starter project path:** Append a `StarterProjectPath` in `core-domain/.../planner/StarterCatalog.kt`.
- **Add a Kite pose or widget state:** Update `KitePose` and `drawKiteArtwork` in `KiteCompanion.kt`, mirror in `KiteBitmapRenderer.kt`, and map it in `WidgetStateKind.toKitePose()`.
- **Adjust ranking weights:** Edit `NextActionPlanner.rank(...)` in `core-domain/.../personalization/NextActionPlanner.kt`.

## Documentation

- [Product Requirement Map](docs/product.md)
- [Architecture & State Machine](docs/architecture.md)
- [Platform Decisions & Policy Notes](docs/platform-decisions.md)
- [Privacy, Disclosures & Data Inventory](docs/privacy-and-policy.md)
- [Manual QA & Widget Guide](docs/manual-qa-guide.md)
- [Build Status & Checklist](docs/build-status.md)
- [Kite Artwork Notes](assets/README.md)

## License

Released under the [MIT License](LICENSE). Working names (`Momentum`, `Kite`) and copy are provisional pending trademark/store availability checks.
