# Platform Decisions & Policy Verification

**Verified Date:** 2026-12-25
**Host Environment:** Windows 11, JDK 17 (`C:\Program Files\Microsoft\jdk-17.0.20.8-hotspot\`), Android SDK (`C:\Users\P K PRANAV\AppData\Local\Android\Sdk`), Android CLI `1.0.15985488`.
**Installed SDK Platforms:** `android-36`, `android-37.0`
**Installed Build Tools:** `34.0.0`, `35.0.0`, `36.0.0`
**Available System Images:** `android-34/google_apis/x86_64`, `android-35/google_apis_playstore/x86_64`, `android-37.2-beta3/google_apis_playstore_ps16k/x86_64`.

## Toolchain & Dependency Decisions
- **Gradle:** `9.1.0` (from official `android create empty-activity` template, SHA-256 verified).
- **AGP:** `9.0.1` (built-in Kotlin support; no legacy `org.jetbrains.kotlin.android` plugin, no `kapt`).
- **Kotlin:** `2.3.20` (with Compose compiler plugin & `kotlinx.serialization`).
- **KSP:** `2.3.6` (verified AGP 9.0 + Kotlin 2.3 compatible; verify resolution on first build and bump to latest `2.3.x` if needed).
- **minSdk / compileSdk / targetSdk:** `26 / 36 / 36` (Android 16 — meets Google Play 2026 API 36+ requirement; matches installed `build-tools/36.0.0` and `platforms/android-36`; avoids beta-only API 37 issues while still adhering to Android 17 widget bitmap memory caps).
- **Core Libraries:** Compose BOM `2026.03.01`, Navigation 3 `1.0.1` (matches official AGP 9 template), Lifecycle `2.10.0`, Activity `1.13.0`, Core KTX `1.18.0`, Room `2.8.5` (with KSP + schema export), Glance `1.2.0`, DataStore `1.3.0` (or `1.2.0` if resolution fallback needed), WorkManager `2.12.0` (or `2.11.0`), Core Splashscreen `1.2.0`, Coroutines `1.10.2`. Exact resolved versions recorded in `gradle/libs.versions.toml`.

## Architecture & Module Decisions
- Two Gradle modules:
  1. `:core-domain` — Pure Kotlin JVM module. Zero Android SDK, UI, or Room dependencies. Compiler-enforced separation of `DayPolicy`, `StreakCalculator`, `SessionReducer`, `BenefitLedger`, `NextActionPlanner`, `TemplatePlanner`, `WatchToBuildParser`, `MetricsCalculator`, `CsvExporter`, and `WidgetStateResolver`.
  2. `:app` — Android application module containing clean package boundaries matching §14 (`core.data`, `core.platform`, `core.design`, `feature.onboarding`, `feature.today`, `feature.projects`, `feature.focus`, `feature.progress`, `feature.settings`, `widget`, `personalization`, `di`).

## Play Policy & Sensitive Permission Isolation
Two product flavors on dimension `protectionTier`:
1. **`manual` (Play-safe baseline, zero sensitive permissions)**
   - Merged manifest (verified 2026-12-25) contains NO `INTERNET`, NO `PACKAGE_USAGE_STATS`, NO `BIND_ACCESSIBILITY_SERVICE`, NO `SYSTEM_ALERT_WINDOW`, NO `QUERY_ALL_PACKAGES`, NO `SCHEDULE_EXACT_ALARM`, NO `USE_FULL_SCREEN_INTENT`, and NO `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. Note: AndroidX WorkManager transitively merges `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, and `FOREGROUND_SERVICE` (`SystemForegroundService`); Momentum itself never declares or starts a foreground service or network call.
   - Only `POST_NOTIFICATIONS` (optional runtime prompt on API 33+ after user opts into reminders), `RECEIVE_BOOT_COMPLETED`, and scoped `<queries>` (`ACTION_MAIN`/`CATEGORY_LAUNCHER`, `CATEGORY_HOME`, `ACTION_DIAL`).
   - Fully functional for Manual Mode breaks, Focus timers, Projects, Watch-to-Build, Streaks, Rewards, Earned Entertainment (manual voluntary passes), Export/Erase, and Glance Widgets.
2. **`assisted` (Optional Usage Insights & Assisted Pause build)**
   - Keeps `INTERNET`, `QUERY_ALL_PACKAGES`, `SYSTEM_ALERT_WINDOW`, `SCHEDULE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT`, and `FOREGROUND_SERVICE` **omitted**.
   - Adds `PACKAGE_USAGE_STATS` (separate consent disclosure -> `Settings.ACTION_USAGE_ACCESS_SETTINGS`) for `UsageStatsManager` historical estimates only.
   - Adds optional `MomentumAccessibilityService` (separate consent disclosure -> `Settings.ACTION_ACCESSIBILITY_SETTINGS`):
     - `android:isAccessibilityTool="false"` (honest: not a disability accessibility tool).
     - `android:canRetrieveWindowContent="false"` (never reads UI trees, text, passwords, media, coordinates, notifications, or screenshots).
     - `android:accessibilityEventTypes="typeWindowStateChanged"` (minimum necessary event).
     - `android:accessibilityFlags="flagDefault"` (no view IDs, no interactive windows).
     - Uses `TYPE_ACCESSIBILITY_OVERLAY` ONLY during an active user-configured intervention on a confidently identified selected app. Avoids adding `SYSTEM_ALERT_WINDOW` so the app never asks for both sensitive permission sets.
     - Fails open immediately on screen off, lock, incoming call, excluded essential apps, permission dialogs, launcher, Settings, Momentum itself, or service revocation.
     - **Play Console review gate:** Submitting `assisted` to Google Play requires Play Console Sensitive Permissions Declaration, demonstration video, privacy policy alignment, and manual review. Not assumed approved.

## Widget & Background Scheduling Decisions
- **Jetpack Glance `1.2.0`** with `SizeMode.Responsive` (3 dp breakpoints: Compact `120×110 dp`, Wide `240×110 dp`, Large `240×210 dp`).
- **Android 17 RemoteViews Bitmap Cap:** Kite pose artwork is rendered into compact `RGB_565` / bounded `ARGB_8888` downsampled `Bitmap`s once inside `provideGlance` *outside* `provideContent`, verified against `6 * width * height / distinctImageCount` bytes (`calculateWidgetMemoryCapBytes`), using in-memory `ImageProvider(bitmap)` (safe across work profiles, no `FileProvider` permission leaks).
- **Widget Refresh:** Immediate `updateAll(context)` after committed domain changes, configuration, resize, date/time/timezone broadcasts, and app foreground reconciliation. Periodic `WorkManager` repair (`ExistingPeriodicWorkPolicy.KEEP`, ≥15–60 min interval, never per-second) plus best-effort `ACTION_DATE_CHANGED` / `ACTION_TIMEZONE_CHANGED` / `ACTION_TIME_CHANGED` / `ACTION_BOOT_COMPLETED` receivers. No exact alarms for streaks. No launcher-specific animation hacks; crisp final still in RemoteViews + native ~300 ms arrival transition inside Momentum.
- **Unverified / Platform Limits Recorded:** Physical Nothing Phone (3a) testing, second launcher testing, OEM battery-manager behavior, and Google Play review approval for the `assisted` flavor remain pending external verification until run on real hardware / Play Console.
- **Optional Local AI:** No multi-GB model weights bundled; `LocalModelUnavailablePlanner` honestly reports unavailability and falls back to `TemplatePlanner` with zero fabricated model output.

## Sources Checked (2026-12-25)
- Android KB: `kb://android/agents/skills/system/glance-appwidget-updates-and-memory/skill`
- Android KB: `kb://android/develop/ui/compose/glance/create-app-widget`
- Android KB: `kb://android/develop/ui/compose/glance/glance-app-widget`
- Google Play target API level 36+ requirement & AccessibilityService / `isAccessibilityTool` / Permissions Declaration policy
- Google Play `PACKAGE_USAGE_STATS` Core Functionality & Prominent Disclosure policy
- AGP 9.0 built-in Kotlin & KSP migration documentation
