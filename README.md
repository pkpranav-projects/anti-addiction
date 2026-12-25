# Momentum

**Choose where the next five minutes go.**

Momentum is an offline-first native Android digital wellbeing companion featuring **Kite**, an original tiny sky manta. It replaces automatic scrolling with a calm shared break timer, a useful exit, tiny daily actions, trustworthy streaks, and real home-screen widgets.

## Quick Start

1. Open the repository root in Android Studio or run via PowerShell with JDK 17:
   ```powershell
   $env:JAVA_HOME = 'C:\Program Files\Microsoft\jdk-17.0.20.8-hotspot'
   .\gradlew.bat :core-domain:test :app:assembleManualDebug :app:assembleAssistedDebug
   ```
2. Install the Play-safe baseline flavor (`manual`) or optional assisted flavor (`assisted`):
   - `app/build/outputs/apk/manual/debug/app-manual-debug.apk`
   - `app/build/outputs/apk/assisted/debug/app-assisted-debug.apk`
3. Run tests:
   ```powershell
   $env:JAVA_HOME = 'C:\Program Files\Microsoft\jdk-17.0.20.8-hotspot'
   .\gradlew.bat :core-domain:test :app:testManualDebugUnitTest
   ```

## Flavors (`protectionTier`)
- **`manual`** — Zero sensitive permissions, zero `INTERNET`, zero `QUERY_ALL_PACKAGES`, zero `AccessibilityService`. Manual shared breaks, focus timers, projects, Watch-to-Build, streaks, rewards, export/erase, and Glance widgets work completely offline.
- **`assisted`** — Adds separately consented optional Usage Insights (`PACKAGE_USAGE_STATS`) and optional disclosed `MomentumAccessibilityService` (`isAccessibilityTool="false"`, `canRetrieveWindowContent="false"`, `typeWindowStateChanged` only, `TYPE_ACCESSIBILITY_OVERLAY`). Requires Play Console Sensitive Permissions review before Play Store distribution.

## Documentation
- [Product Requirement Map](docs/product.md)
- [Platform Decisions & Policy Notes](docs/platform-decisions.md)
- [Architecture & State Machine](docs/architecture.md)
- [Privacy, Disclosures & Data Inventory](docs/privacy-and-policy.md)
- [Manual QA & Widget Guide](docs/manual-qa-guide.md)
- [Build Status & Checklist](docs/build-status.md)
- [Kite Artwork Notes](assets/README.md)

## Extending Momentum Without Scattering Logic
- **Change break rules or grace timing:** Update defaults in `core-domain/.../session/SessionModels.kt` (`AppGroup`) or `core-domain/.../streak/StreakCalculator.kt` (`GRACE_CAP`, `GRACE_REPLENISH_EARNED_DAYS`).
- **Add a project template:** Append a `StarterProjectPath` in `core-domain/.../planner/StarterCatalog.kt`.
- **Add a Kite pose or widget state:** Add the enum value in `KitePose` (`KiteCompanion.kt`), update `drawKiteArtwork` and `KiteBitmapRenderer.renderPoseBitmap`, and map it in `WidgetStateKind.toKitePose()`.
- **Adjust personalization weights:** Edit `NextActionPlanner.rank(...)` in `core-domain/.../personalization/NextActionPlanner.kt`.
