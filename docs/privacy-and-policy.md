# Privacy, Data Inventory & Policy Disclosures

## Core Privacy Posture
- **100% local-only:** Neither `manual` nor `assisted` declares `android.permission.INTERNET`.
- **Zero third-party SDKs:** No analytics, ads, crash uploaders, or cloud authentication.
- **No cloud backup / device transfer:** `allowBackup="false"`, `backup_rules.xml`, and `data_extraction_rules.xml` exclude databases, DataStore preferences, and app files.
- **No `QUERY_ALL_PACKAGES`:** Scoped `<queries>` lists only `MAIN/LAUNCHER`, `HOME`, and `DIAL`.
- **No `SYSTEM_ALERT_WINDOW`, `SCHEDULE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT`, or `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.**
- **Merged-manifest audit note (2026-12-25):** Neither flavor declares `INTERNET`, `QUERY_ALL_PACKAGES`, `SYSTEM_ALERT_WINDOW`, `SCHEDULE_EXACT_ALARM`, or `USE_FULL_SCREEN_INTENT`. AndroidX WorkManager transitively merges `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, and `FOREGROUND_SERVICE` (for `androidx.work.impl.foreground.SystemForegroundService`, which Momentum never invokes). `manual` contains zero `PACKAGE_USAGE_STATS` and zero `BIND_ACCESSIBILITY_SERVICE`. `assisted` adds only `PACKAGE_USAGE_STATS` and `MomentumAccessibilityService` (`exported="false"`).
- **No logging of private text, moods, URLs, package names, or accessibility events.**
- **Raw usage slice retention:** Raw `usage_slices` older than 24 hours are purged automatically during reconciliation unless the user opts in.

## App-Private Data Inventory
| Store | Contents | User Rights |
|---|---|---|
| `momentum.db` (Room) | Earning days, qualifying events, streak projection, projects/milestones/tasks, saved outputs, app groups, focus/break summaries, reward ledger, alternative prefs/feedback, Watch-to-Build items, widget configs, consent records | Export JSON/CSV via SAF, Clear usage history, Reset suggestions, Erase all |
| `momentum_prefs` (DataStore) | Onboarding step, interests/dream/triggers, home `ZoneId`, appearance, motion/visibility toggles, reminder/quiet-hours config, earned-entertainment settings | Cleared on Erase all |

## Prominent Disclosures (Match Binary Behavior)
- **Usage insights (`assisted` only):** “Momentum uses app activity times to estimate minutes in the apps you choose. It keeps those summaries on this phone and discards unrelated app names. You can continue with manual timers.”
- **Optional pause assistant (`assisted` only):** “This optional service receives app-window changes so it can recognize when a chosen app is active and show your pause screen. It checks app identifiers, discards unrelated identifiers immediately, and never reads screen text, passwords, media, or notifications. You can turn it off in Android settings.”
  - `android:isAccessibilityTool="false"`
  - `android:canRetrieveWindowContent="false"`
  - `android:accessibilityEventTypes="typeWindowStateChanged"`
  - `android:accessibilityFlags="flagDefault"`

## Google Play Review Gate
- **`manual` flavor:** Ready for normal digital wellbeing submission review after release signing, store listing, and privacy policy URL setup.
- **`assisted` flavor:** **Requires** Google Play Console Sensitive Permissions Declaration, demonstration video, and manual policy approval before publishing. No approval is assumed or claimed.
