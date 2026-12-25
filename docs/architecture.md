# Momentum Architecture & Extension Guide

## Modules
- **`:core-domain`** (pure Kotlin JVM, zero Android/Room dependencies):
  - `time/`: `WallClock`, `MonotonicClock`, `BootIdentityProvider`, `Fake*`, `TimeBands`
  - `streak/`: `DayPolicy` (DST-safe `ZoneId` boundaries, monotonic `earningDaySeq`, deferred zone migration), `StreakCalculator`
  - `session/`: `SessionReducer` (serialized state machine, monotonic deltas, boot checks, revision/effect deduplication, fail-open safety)
  - `rewards/`: `BenefitLedger` (append-only reversible integer XP & integer-second earned entertainment ledger)
  - `planner/`: `StarterCatalog` (8 finite starter paths), `TemplatePlanner`, `LocalModelUnavailablePlanner`, `WatchToBuildParser`
  - `personalization/`: `DefaultAlternatives`, `NextActionPlanner` (deterministic transparent scoring), `ExperimentalContextualBanditRanker`
  - `widget/`: `WidgetStateResolver` (strict 10-state priority order & privacy modes)
  - `metrics/` & `export/`: `MetricsCalculator` (honest denominators/missingness), `CsvExporter` (RFC-4180 + formula-injection neutralization)

- **`:app`** (Android Kotlin + Jetpack Compose + Material 3 + Room + DataStore + Glance + WorkManager):
  - `core/data/`: Room database (`MomentumDatabase` v1, `exportSchema = true`, no destructive fallback), `MomentumDao`, `PreferencesRepository`, `MomentumRepository` (single-source-of-truth transactional coordinator), `ExportManager`
  - `core/design/`: `MomentumTheme`, `KiteCompanion` (layered articulated Compose Canvas sky manta), `KiteBitmapRenderer` (Android 17 memory-cap-safe Glance bitmap renderer), `SevenDayStrip`, `WinCelebrationDialog`
  - `core/platform/`: `AppDiscovery` (scoped `<queries>`), `AndroidClocks`, `ReminderCoordinator`, `DailyReconcileWorker`, `SystemEventReceiver`, plus flavor-isolated `src/manual` and `src/assisted` (`MomentumAccessibilityService`)
  - `widget/`: `MomentumGlanceWidget` (`SizeMode.Responsive`: Compact/Wide/Large), `MomentumWidgetConfigActivity`, `WidgetUpdater`
  - `feature/`: `onboarding`, `today`, `projects`, `focus`, `progress`, `settings`

## Data Flow
`UI / Widget / Notification -> MainViewModel -> MomentumRepository (Room transaction) -> Pure Domain Decision -> Persisted State -> Flow -> Compose & Glance Snapshot`

External intents never mutate the ledger or award credits directly (A35). All streak counts originate from committed `activity_events` and `earning_days`.

## Key State Transitions (`SessionReducer`)
1. `IDLE` -> `EnterSelected` -> `CHOOSING` (or `ACTIVE` if launch prompt off / inside 10-min quiet period).
2. `ACTIVE` -> `EnterSelected` (same group) -> settles previous package slice, opens next, preserves remaining allowance.
3. `ACTIVE` -> `EnterExcluded` / `ScreenOff` / `LeaveSelected` -> settles known slice, cancels deadline, removes overlay, enters `SUSPENDED` (90s grace does not erase exhausted status or daily caps).
4. `ACTIVE` -> `DeadlineReached` (matching `sessionId` & `revision`) -> `AT_LIMIT` -> emits single `RequestLimitUi`.
5. `AT_LIMIT` -> `Extend` (once per break, +120s default) -> `ACTIVE` with incremented `revision` (invalidates old deadlines).
6. Any state -> `PermissionLost` / `Reboot` -> removes overlay immediately, cancels deadline, records coverage gap.
