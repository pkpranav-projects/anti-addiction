# Manual QA & Verification Guide

## 1. Fresh Install Offline Flow (A01–A04)
1. Enable airplane mode. Install `app-manual-debug.apk`.
2. Verify Splash Screen transitions straight into Story 1 (*“You wanted five minutes.”*) with no account wall or permission prompt.
3. Swipe through Stories 1–4. Tap Story 2's video switch button and confirm *“3 + 2 = 1 break”*. Tap Story 3 Practice choices and confirm zero streak/XP is awarded.
4. Skip or finish setup: enter a real first output (*“Start a 5-minute quiz”*) and save. Confirm celebration plays once and streak becomes `1 day`.
5. Kill and relaunch app: confirm Today shows `Done for today` and `1 day` with no repeated tutorial credit.

## 2. Home-Screen Widget (A10–A12)
1. Long-press the launcher home screen → **Widgets** → **Momentum** (or tap **Pin widget to home screen** in Settings).
2. Add two instances: one configured as **Kite companion / Show task name**, one as **Numeric only / Hide private details**.
3. Resize across 2×2 (Compact), 4×2 (Wide), and 4×3 (Large). Confirm no clipped counts, readable text, and 48 dp tappable buttons.
4. Confirm Private instance hides project/task names.

## 3. Reproducing the 3 min + 2 min Shared Break
- **Manual mode (`manual` or `assisted` without Accessibility):** Open **Focus** → **Start a manual 5-min shared break**. Watch seconds accrue in App A, tap **App B**, confirm remaining time continues without resetting and ends at 5:00 with *“Your five-minute break is up.”*
- **Automated mode (`assisted` only, opt-in):** Open **Settings** → **App groups & limits** → create a group with two harmless test apps (e.g., Calculator & Clock or two demo apps) set to 5 min. Enable **Optional pause assistant**, accept disclosure, turn on Momentum Pause Assistant in Android Settings. Open app A for 3 min, switch to app B, verify one pause screen appears at 5 min total. Switch to Settings or turn screen off to confirm fail-open dismissal.

## 4. Accessibility, Theme & Data Rights (A29–A31)
1. Enable Dark Mode, Reduce Motion, and 200% system font scale. Verify legible contrast (gold paired with dark ink), static Kite fallback, non-color shapes on the seven-day strip, and TalkBack labels.
2. Export JSON and CSV from Settings; verify task text starting with `=` is prefixed with `'` in CSV.
3. Run **Erase all Momentum data** and confirm empty safe widget state and fresh onboarding.
