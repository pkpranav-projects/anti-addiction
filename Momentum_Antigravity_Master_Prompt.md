# Momentum • Android master build prompt for Google Antigravity

**You are the implementation agent.** Read this entire brief before editing. Build the actual Android project in the current workspace. Work as a senior Android engineer, interaction designer, illustrator, accessibility reviewer, privacy engineer and test lead. Deliver a working vertical slice first, then expand it through every phase below. Keep going after the plan. A design deck, web prototype, screenshots, generated assets alone or a collection of disconnected screens will not fulfill this brief.

Use **Momentum** as a working name, **Kite** as the original companion, and **“Choose where the next five minutes go.”** as the promise. Treat names as provisional until naming and store availability checks. Use English by default. The intended first users are adult students, creators and early-career professionals with ordinary Android phones, including a Nothing Phone (3a). The product must remain useful without an account, paid service, network, AI download or invasive permission.

## 01 • Start here and preserve continuity

1. Inspect the workspace, applicable instructions, existing Git status, build files, SDK, Gradle wrapper, JDK, available emulators and connected development devices. Respect existing working code and unrelated edits. If the directory is empty, create a native Android project. If it holds an unrelated project, use a new child directory named Momentum. Use a development application ID such as dev.momentum.daily only for a new project.
2. Read the current official Android and Google Play sources at the end before committing to sensitive platform behavior. Record date, target SDK, chosen APIs, restrictions and fallback in docs/platform-decisions.md. Resolve conflicts in favor of current policy, informed user control and the least privileged working option.
3. Put this brief or a complete requirement map in docs/product.md. Create docs/build-status.md with requirement, relevant files, stage, evidence, remaining gap and next action. Record design assumptions separately from verified findings. Maintain these files between sessions. Read them again if resuming after context loss.
4. Show a short implementation plan, then build. Do not wait for approval of routine implementation choices. Ask only when a decision genuinely blocks further authorized work. Do not purchase anything, upload user data, sign with production keys, publish a release, change system security settings, erase prior work or grant permissions on the owner's behalf.
5. Use real persistence, real navigation, real timekeeping and a usable Android widget early. Debug fixtures should be opt-in, clearly labeled, deterministic and absent from release. Never simulate an enabled service, blocked app, successful AI operation or completed task in production.
6. After each phase run relevant tests and repair failures. Continue independent work through device, SDK or account blockers. Record exact unverified behavior. If forced to stop, leave a buildable state where possible and write a precise continuation instruction. Do not call a component done merely because its interface exists.

## 02 • The problem, the promise and the boundaries

A student has a bad evening. They open Instagram to relax for five minutes. One clip leads to another, then they switch to YouTube. An hour later they have watched three interesting AI videos but have neither rested properly nor started the model they wanted to build. Telling this person to work harder misses the reason they reached for the phone.

Design around three separate moments.

- **Before opening**, someone may be acting automatically. Make the next choice easy to see.
- **During a session**, someone may still enjoy the content but lose track of time. Give them an ending they chose in advance, even if they switch to another selected app.
- **After stopping**, someone still needs relief, companionship, curiosity or a manageable way back to a project. Offer one action that fits the need and energy available.

The product hypothesis is that a shared break timer, a useful exit, a tiny daily action and positive feedback can improve intentional use. Test it. Do not claim to diagnose addiction, measure dopamine, cure a disorder, infer emotional states from private data or guarantee mental health outcomes. This is a self-directed digital wellbeing product. The owner can always pause it, remove permissions, change settings, export or delete their data and uninstall normally.

**Design success** means users end more sessions when they planned, feel better about their breaks, and make progress on things they chose. The product should gradually require less attention itself. Never optimize session duration inside Momentum, daily launches, notification clicks, spend or time spent looking at the mascot.

### What must feel better than existing approaches

| Familiar feature | What Momentum must add | Demonstration |
|---|---|---|
| Launch delay | A single useful choice matched to the user's stated need | A tired person can take a quiet break without a task |
| Per-app timer | One break across a selected group, with an honest coverage indicator | 3 minutes in Instagram plus 2 in YouTube ends one 5-minute break |
| Habit tracker | A real, small output and a saved next step | Create one button label today and resume its sketch tomorrow |
| Daily streak | Useful action, flexible recovery and a direct widget shortcut | One tap starts the action, opening alone never counts |
| Earned screen time | Optional, bounded entertainment alongside independent real-world rewards | Progress remains even if entertainment earning is disabled |
| Tutorial consumption | Link or note becomes a concrete experiment | A video about classifiers leads to five labeled examples |
| Fixed reminders | Locally ranked suggestions with transparent reasons and an off switch | Walking replaces an often-skipped breathing suggestion |

These features are a product direction, not a claim of unique invention. Learn from Duolingo's daily ritual, glanceable count and expressive widget. Do not reproduce its character, fire symbol, artwork, exact layouts, sounds, copy, branded colors or proprietary animation. Create an identity people can recognize independently.

## 03 • The first 90 seconds

Use the Android splash API with the original mark, then transition directly to the first story screen. No forced waiting, account wall, notification prompt, subscription sheet or permission stack. Keep story screens swipeable with visible Back, Next, Skip to setup, progress and accessible alternatives. The full explanation remains available under Settings → How Momentum works. Returning users go to Today or the active session. Save each completed step and resume safely after interruption.

### Story 1 — “You wanted five minutes.”

Show a calm little scene of Kite gliding between two generic media tiles. A clock moves from 7:00 to 7:05 and then 7:26. Use original abstract media rectangles and a play glyph. Avoid showing distracting sample content.

Body copy — “A short break can turn into a long scroll. It’s easy to lose track of time when there’s always something else to watch.”

Button — “Show me how it happens”. Reduced motion shows the three times as still frames.

### Story 2 — “The timer follows your break.”

Demonstrate a five-minute arc. Three segments fill for a photo app. The user taps a video tile and the remaining two segments fill. The original three stay visible. End with “3 min + 2 min = one break”. Provide “Play example” and “Next” for people who prefer to watch or skip.

Body copy — “Pick the apps that pull you in. Switch between them and the same timer keeps counting. When time’s up, you get a chance to choose again.”

### Story 3 — “What do you need right now?”

Offer three working sample choices on one screen. “I need rest” previews a quiet window break. “I’m curious” previews one puzzle. “I have a reason to open it” previews a timed pass. Each choice reveals a one-line example and Continue. No real usage data, real permission, XP, wallet change or streak entry. Label it “Practice”.

Body copy — “Sometimes you need a break. Sometimes you want to start something. Both are okay.”

### Story 4 — “One small win keeps your streak going.”

Show a real example of writing one useful sentence, the day dot changing state and an original Kite pose. Display a home-screen widget preview. Explain “Finish one small action a day. Opening the app alone doesn’t count. Miss a day and your projects and rewards are still here.” Include a link explaining grace days.

Button — “Choose my first step”. If skipped, let the person set up directly and reopen the tutorial later.

### Personal setup, in this order

1. **Interests.** “What do you lose track of time doing in a good way?” Multi-select programming, cybersecurity, AI, design, entrepreneurship, fitness, photography, writing, art, reading, music, languages, communication and custom. Include “I’m still exploring”. Show a short recommendation immediately after a selection.
2. **A dream.** “What would you like to make or get better at?” Allow free text, examples or skip. Suggest a small project with an observable outcome. “Learn Android” becomes “Build a simple study timer”. Let users edit, reject or keep it. No forced deadline.
3. **Typical triggers.** Optional multi-select boredom, stress, tiredness, loneliness, procrastination, curiosity and automatic habit. Explain why this helps. Include “Prefer not to say”. Do not make the user repeatedly label their mood.
4. **Rest menu.** Let the user pin two low-effort options and exclude activities they cannot or do not want to perform. Include seated, silent, indoor, accessible and screen-free options. Rest is always available.
5. **Apps and limits.** Show a searchable list of eligible launchable apps with locally loaded icon and name. Let the user pick any eligible apps, build one or more groups and set a friendly label. Suggest a five-minute break, never enable one without confirmation. Show how group limits work. Let users choose manual mode or skip protection entirely.
6. **The daily action.** Present one 2-minute task with a smaller version and an alternative. Example “Give your study app’s main button a name.” A real text field accepts “Start a 5-minute quiz”. On explicit Save, store the output, record the first day atomically, celebrate once and suggest the next task. Unlike the tutorial, this is real progress. Allow “Later”.
7. **Widget invitation.** Preview the actual selected widget. “Start tomorrow’s step from your home screen.” Ask the launcher to pin only after the user taps Add. If unsupported, offer long-press instructions and never claim success without confirmation.
8. **Permissions in context.** Request only after the person opts into a relevant feature. If they chose automatic assistance, guide setup and run a visible protection check. If they chose reminders, explain timing and ask for notification permission where needed. All denials lead to a useful supported experience.

Do not impose a long questionnaire on first launch. Keep secondary fields editable later. A fast path through Skip → choose goal → save a first action must work offline without granting any permission.

## 04 • Navigation and screen contracts

Use four bottom destinations **Today, Projects, Focus, Progress**. Open Settings from a clearly labeled toolbar action. Give the main sections stable routes. Restore navigation state across configuration changes. Deep links from a widget or notification open the relevant task or session directly and Back returns predictably. No promotional interstitials.

### Today

Prioritize one clear next action over a wall of numbers. At the top show local date, selected goal and an accessible protection indicator such as “Manual”, “Monitoring active”, “Paused until 6 PM” or “Needs attention”. Tapping it opens the diagnostic screen. Place Kite with the streak number, a seven-day strip and completion status. Show one task title, duration, reason, and a specific action verb. Keep “I need a break” visible without scrolling on a normal phone. A small secondary link lets the person change energy or task. Put optional details lower down.

- New user with no goal sees “Try a two-minute activity” and a route to create a project.
- Incomplete day sees “Your next step” and a direct start.
- Completed day sees the saved result and “Done for today”. Allow a voluntary additional task with no implied obligation.
- Active session takes precedence over suggestions. Provide time remaining, pause when appropriate and finish. Never run two focus timers because of a double tap.
- Permission loss changes only the protection card. Keep all projects and actions accessible.
- After a gap lead with “Welcome back. Pick up where you left off.” Retain the last artifact and a manageable action.

### Projects

Project list supports create, archive, resume, reorder and delete with clear consequences. Each detail screen contains the desired outcome, milestones, tasks, current action, notes, linked resources, saved outputs and “Last time you…” context. Give every milestone a clear finish condition. A completed project receives a compact review with what was made, when, and one optional next project. Archive by default. Never generate an endless backlog.

### Focus

Offer a 2-, 5-, 10-, 15-, 25-, 40- or 60-minute session, custom duration, optional project and selected protection groups. Show exactly which restrictions will apply and the manual fallback if assistance is off. Provide start, pause, resume, stop early, add time deliberately, and save a result. Keep the timer calm with readable numbers, an optional minimal mode and no bright ticking motion. Preserve partial progress without pretending a cancelled timer finished. Respect calls, screen lock and the user's need to leave.

### Progress

Tabs or segments for Week, Month and All time. Show active days, current and best streaks, grace days, useful outputs, project milestones, focused minutes, tracked entertainment minutes, overrun distribution and voluntary feedback. Separate observed use, manual timers and self-reported activity. Never invent savings or assume missing data means zero use. Pair charts with readable text summaries. Provide a calendar detail view. Put the rewards shelf and optional skill levels here, with one clear explanation of how to earn each item.

### Settings

Group controls under Protection, Apps and schedules, Goals and rest options, Streak and reminders, Widget privacy, Motion and appearance, Rewards, Personalization, Data and privacy, Diagnostics and How it works. Provide search only if there is enough content to justify it. Every toggle immediately affects real behavior. Confirm destructive actions, explain permission status in plain language and never bury the off switch.

## 05 • Build the daily streak as a trustworthy feature

The daily ritual is **one completed action that matters to the user**. Make the smallest useful version achievable on an exhausting day. Login, tapping the widget, opening a restricted app, waiting through a countdown, checking a box on the dashboard, consuming a video, earning XP or buying anything never qualify by themselves.

### Eligible events

- Save a non-empty output for an unfinished project task, or complete an offline task with a clear, explicit “I did this” confirmation on its detail screen. Allow private, unrecorded offline work. Never require a photo, camera, keystroke tracking or public proof.
- Finish a planned focused interval of at least 2 active minutes and acknowledge what was worked on. If a shorter session produced a real saved task output, count the task through the first route.
- Finish an intentional recovery activity of at least 2 active minutes and confirm completion. A non-timed accessible equivalent may count when it is a predefined concrete activity with explicit completion, such as contacting a chosen friend. The optional question “Did this help?” is never required. Merely dismissing an intervention does not qualify.
- An applied learning activity counts when a concrete result is saved, such as a worked example, explanation in the user's own words, sketch, checklist or experiment. Merely importing material never qualifies.

Keep one streak across all categories. Let the user see what counted. Making an intentional recovery choice is legitimate. Do not make people feel obliged to study when they need to rest.

### Calendar and recovery rules

Use an injectable Clock and a persisted home ZoneId initialized from the device, shown in settings. A day is a calendar date between successive local starts of day in that zone, including daylight-saving changes. Timestamps are UTC instants. Store the assigned local date and zone with the event. When traveling, retain the home zone unless explicitly changed. Explain that a zone change takes effect after the current earning day closes. Preserve historical day assignments. Create a monotonic earning-day sequence for changes across the date line so a repeated label does not generate a second credit, and a skipped calendar label due only to a zone migration does not consume grace. Document and test the boundary policy. Never assume a day is 86,400 seconds.

- One eligible day increments current exactly once. Additional completions still advance their projects. First credit starts at 1. Best streak is the historical maximum and never decreases merely because the user missed a day.
- An incomplete current day has status Open. Show the previous streak until that day ends. A date cannot be marked missed while it is still open.
- Give one optional free grace credit on the first earned day. Cap the balance at one. Replenish after seven further distinct earned days following consumption. No purchases, ads, random drops or negative balances. Let users disable future automatic grace.
- At reconciliation, evaluate unprocessed closed days in chronological order. An empty day with active streak, enabled grace and balance uses one credit, preserves the count without adding a day, and is marked Protected. An unprotected empty day ends the current run. Do not consume credit for an already inactive run. Never mark a protected day as work or artificially extend the best streak.
- Display “5 active days · 1 day protected” where helpful. The seven-day strip distinguishes earned, protected, missed, open and future dates with shapes and accessible labels. Give a quiet one-time explanation after grace. After a gap say “Your progress is here. Start again with one small step.”
- No automatic backdating. Transaction retries, edits and resaving the same result must never create new credits. A correction or undo reverses the qualifying event and recomputes impacted aggregates deterministically from remaining events and applicable historical policies. Preserve a day if another qualifying event remains. Deleting or archiving a project can retain anonymized completed-day history only if clearly disclosed and chosen. Erase-all includes it.
- Save at completion time. A timer begun at 23:59 and finished at 00:03 credits the finishing day only. If confirmation is required, explain the date of confirmation. System clock anomalies should trigger reconciliation and a friendly explanation, never an accusation or irreversible loss from an unreliable time jump.

### Atomic behavior

Send all UI, widget and notification actions through the same use cases. A stable immutable completion ID belongs to one task occurrence or session. In one Room transaction reconcile closed days, insert the event if new, write the artifact, create or update the unique daily credit, derive streak and grace, post idempotent reward entries, and enqueue durable post-commit work. A repeated request returns the stored outcome. Concurrent completions may both create real artifacts yet at most one new daily credit. Use unique keys and database constraints, not a button debounce alone.

Render the new count only from a committed result. After commit invalidate widget snapshots, cancel today's unneeded reminder, schedule future reconciliation and emit an optional, once-only celebration keyed by event ID. If the process dies halfway, recovery repairs state without double rewards. Never let rendering or widget failure roll back progress.

### Minimum streak fixtures

| Sequence | Expected result |
|---|---|
| Monday opens widget and leaves | 0 credits |
| Monday saves a task, then finishes focus | 1 active day, 2 distinct completions |
| Tuesday finishes recovery | 2 active days |
| Wednesday empty, Thursday opens | 2 active days, Wednesday protected, grace balance 0 |
| Thursday completes a task | 3 active days |
| Friday empty, Saturday opens | Current 0, best 3, all earlier work retained |
| Saturday saves first result | Current 1, best 3 |
| Same completion delivered from two routes | One artifact, one reward posting, one daily credit |
| Grace off, one missed closed day | Current resets without consuming balance |
| Seven earned days after a credit was used | Balance returns to 1, never stacks above 1 |

## 06 • Android home-screen widgets

Ship real resizable widgets, visible to a launcher and independently testable before the rest of the advanced features. Use Jetpack Glance AppWidget or a justified RemoteViews implementation. Support multiple instances with distinct AppWidgetIds and per-instance display preferences. Render from the same persisted state as Today. Provide picker previews, localized names, descriptions, recommended size, minimum resize dimensions and a configuration route. Handle resize, removal, restoration, app updates, dark theme, font changes and launcher-specific grid differences.

### Layouts

1. **Compact, roughly 2 × 2 cells.** Kite pose, large legible number, explicit “day” or “days”, and today status. The full surface opens the next useful action. Completed state opens the win summary. No tiny secondary targets.
2. **Wide, roughly 4 × 2 cells.** Character on one side. Count, short task or private label, seven-day status strip, and one clear action on the other. A visible “Take a break” action appears only if space permits.
3. **Large, roughly 4 × 3 or 4 × 4 cells.** Same hierarchy, with project progress, one next step, focus shortcut and rest shortcut. Never expose private notes or the names of distracting apps by default. Do not fill available space with extra metrics.

Choose layouts by available dp and tested breakpoints, not assumed pixels per launcher cell. Never clip 1-, 2-, 3- or 4-digit counts. Compact large numbers only as a last resort and provide the full value to accessibility. When space shrinks remove secondary details before truncating the core action. Use at least 48 dp actionable targets where applicable. If a user has no task, start an eligible Quick Win, never an empty route.

### State priority and visual behavior

| Highest applicable state | Kite and copy | Tap behavior |
|---|---|---|
| Before unlock or no safe data | Simple cloud mark, “Open Momentum” | Normal secure entry |
| Active focus or rest | Steady glide, “Session in progress” | Resume session without restarting |
| Newly achieved milestone | Star trail, “7 days together” | Open milestone summary once |
| Earned today | Curled fins and content smile, “Done today” | Show result or next optional step |
| Returning after a gap | Kite emerging from a cloud, “Ready when you are” | Start a manageable next action |
| Grace used yesterday | Small protective cloud, “Your streak is safe” | Explain protection and offer next action |
| Incomplete morning | Curious, rising from the horizon, “One small step” | Start selected action |
| Incomplete afternoon | Looking toward a folded paper plan, “2 min to start” when accurate | Start shortest eligible task |
| Incomplete evening | Holding a soft star, “A quiet break counts too” | Open recovery or alternate choice |
| No history | Kite peeking in, “Start day one” | Open first real action |

Limit the milestone state to the achievement day or until acknowledged. Resolve text from current eligibility. If a session is active and a win already exists, retain a small earned-day indicator. Quiet hours use calm poses. Never show panic, simulated injury, angry eyes, abandonment, flames going out or accusatory messages. Give the owner a character-free numeric style.

### Animation that works on Android

Glance is translated to RemoteViews and hosted by another app. Full Compose drawing, arbitrary Lottie playback, Rive playback, continuous frame updates and identical launcher transitions cannot be assumed inside a widget. Build a beautiful final still for every state. Widget correctness must survive a launcher that shows only static imagery.

- On a state change update the art, count and action together. Use supported system widget-to-activity transitions when available, proper background identification where supported, and direct activity actions for normal navigation. Build an illusion of continuity by matching the first in-app pose and color to the tapped widget.
- Prototype a short in-widget transition only when documented host capabilities support it. Isolate it behind a capability check and feature flag. Test with a real launcher and keep it only if it completes reliably, stops, respects motion preferences and stays within budget. If unsupported, retain the final still and perform the transition on the destination screen. Never use a stream of widget updates as an animation clock.
- The signature animation is native inside Momentum. Tapping an unfinished widget should bring Kite into the task screen in about 300 ms without blocking input. Completing the task triggers a larger celebration and updates every widget. Returning home shows the earned pose even if the launcher skipped the transition.
- Trigger refresh after committed domain changes, configuration, pinning, resize, observed date or time-zone change, restore and app foreground reconciliation. Schedule best-effort inexact day-part and rollover refresh, plus a low-frequency repair path. WorkManager periodic work has a minimum interval and is not an exact clock. Do not use it for per-second ticks. Avoid exact-alarm privileges for streaks. Do not promise midnight precision under Doze or force-stop.
- Store a rendered-day key and timestamp. Reconcile before processing widget actions so a stale label cannot open an old completed task or credit yesterday. After unlock or delayed work, converge to the correct state. Use stable pending action identities per instance and route. Validate input, keep intents explicit, restrict mutable pending intents to the APIs requiring them, and never allow a forged intent to mint a reward.
- Use resources or bounded, downsampled local images. Keep RemoteViews payloads small. Never fetch artwork over the network, store large bitmaps in preferences, poll continuously or wake the phone to change a facial expression.

## 07 • Original visual identity and motion production

Build a brand that feels like a quiet evening sky with a playful companion. **Kite is a tiny sky manta**, recognizable from two broad curved wing-fins, an asymmetrical notch on its left fin, a pale crescent underside, two dark oval eyes, and a ribbon tail carrying one small four-point gold star. The silhouette must read at 36 dp. Use a simple rounded construction with a distinct top and belly. Avoid owl shapes, existing characters and trademark-like outlines. Keep the star as the recurring progress motif. Each completed day lights one point on a small constellation.

### Design tokens and composition

Use Material 3 with a deliberate custom theme. Starting light tokens are surface #F6F8FD, elevated surface #FFFFFF, ink #152942, secondary ink #485D77, primary #2457C5 and warm accent #FFBD55. Dark tokens are surface #0E192A, elevated #192B42, ink #EFF5FF, secondary ink #B7C8DF and primary #A9C8FF. Verify every actual foreground/background combination, including disabled states and gradients. Gold is decorative or paired with dark ink. Never place white small text on gold. Respect system mode with user overrides. Dynamic color is optional if it preserves key affordances.

Use Android system type or a bundled, licensed humanist sans. Start at 32 sp for the leading heading, 22 sp for section titles, 16 sp for body and 14 sp for secondary labels. Use tabular digits for timers. Prefer 8 dp spacing increments, 20–24 dp outer margins, 16–24 dp panel corners and 52–56 dp high primary buttons. Do not force fixed-height text containers. Avoid noisy gradients, neon leaderboards, excessive shadows, fake glass surfaces or an entire dashboard of equal-size cards. Use generous whitespace and one strongest action per screen.

### Asset deliverables

Create a model sheet, palette, silhouette reference, front and three-quarter poses, neutral still and expressions for all states above. Include separate editable body, left fin, right fin, face, eyes, tail, star and shadow layers. Keep consistent eye spacing, geometry, palette and scale. Add adaptive launcher foreground/background and monochrome art, widget assets, empty states and a minimal character-free alternative. Document source, authorship, generation tool if any, license and export process in assets/README.md.

If an approved image-generation tool is available, use the following original character brief for concept art. Do not upload personal screenshots, competitor artwork, user projects or private data.

> Design an original tiny flying manta companion for a calming Android wellbeing app. Broad rounded cobalt wings, small asymmetrical notch on the left fin, pale icy-blue crescent belly, two expressive dark oval eyes, ribbon tail tipped by one small warm-gold four-point star. Friendly and curious with restrained expressions. Flat vector-like shapes, no outlines thinner than readable widget scale, simple two-tone shading, consistent front three-quarter view. Show neutral, curious, resting, proud, welcoming and concentrated poses on a clean plain background. No lettering, no watermark, no phone mockups, no borrowed characters. Keep the star, eyes and proportions consistent across every pose.

Use the approved reference to create individual poses, then normalize the geometry and redraw clean, layered vectors where needed. Do not automatically ship a generated sheet as a sprite. If generation is unavailable, draw original Bézier shapes with Compose paths or vector resources and implement the same motions. Deliver functional art in the first build. No placeholder emoji.

### Motion storyboard

| Moment | Motion direction | Timing |
|---|---|---|
| First entry | Kite glides in along a shallow arc, fins lead and tail follows | 350–450 ms once |
| Choosing a need | Selected tile settles and Kite turns toward it | 120–180 ms |
| Starting a task | Wings open, star follows the task header | 220–300 ms |
| First daily win | Count changes once after commit, Kite banks, star travels to today's dot and lands | 900–1,200 ms |
| Additional task | Checkmark draws and label changes without replaying the streak | 160–240 ms |
| Day 7, 30, 100, 365 | A small constellation resolves around the current count | Up to 1,800 ms, skippable |
| Returning after a gap | Kite lifts from behind a cloud and offers the next step | 300–450 ms |
| Recovery | Neutral horizon with a single settling motion | 300 ms, then still |

For the signature win, at 0–120 ms acknowledge Save, at 120–350 ms lift the fins and replace the count, at 350–750 ms arc the star to the correct dot, at 750–1,050 ms settle the tail and show the specific result. Use articulated fins, eye changes and delayed tail movement. Never stretch the whole bitmap to simulate character motion. Use native Compose animation first, or an audited compatible animation runtime for complex authored rigs. Keep a static fallback. Never block navigation, replay after rotation, play a win for a failed save or require waiting to claim a reward. Honor system animation scale and an in-app Reduce Motion toggle. Under reduced motion use the final state and a short accessibility announcement. Optional system haptic once. Default silent. No background music or audio generation is required.

## 08 • Momentum detection and app protection

Make the distinction between a user's intended break, measured app usage and a restriction explicit. Never call an app blocked when the implementation can only show a reminder. Offer the highest supported mode the owner explicitly enabled. Keep unsupported capabilities visibly unavailable with a useful explanation.

### Modes

- **Manual.** No sensitive access. Start a break or focus session from the app or widget. Timers represent elapsed voluntary sessions. Give reminders where permitted, no claims about other apps. Keep this fully usable.
- **Usage insights.** With separately explained Usage Access, read Android UsageStatsManager events for summaries and near-term reconciliation where appropriate. This API provides queries, not a reliable real-time foreground callback. Historical insights alone do not activate live protection.
- **Assisted pause.** With a supported, disclosed and approved implementation, detect selected foreground transitions and present a branded choice screen. An owner can stop, take a replacement action or intentionally continue according to the rule they set. Explain that timing and coverage vary by Android version and device.
- **Scheduled focus.** Apply the selected group rule during a user-defined period, such as 7–9 PM, or during a focus session. Give an obvious owner override with an optional brief reflection step. No fake security lock, interference with settings or self-protection against uninstallation.

### Choose a compliant technical path

Create a ForegroundSignalSource interface, an InterventionPresenter interface and a ProtectionCapabilities value. Implement the manual adapter and deterministic test fakes first. Then implement a real platform adapter and show its measured behavior. The first protected technical spike must run on a device or be explicitly labeled unverified. Do not equate writing a manifest with working protection.

1. For app selection use scoped package visibility for launchable activities where applicable, deduplicate packages, handle profiles conservatively, and load icons off the main thread. Avoid QUERY_ALL_PACKAGES unless there is a separately justified and approved requirement. New installs are never restricted automatically. Handle missing or uninstalled packages gracefully.
2. For usage summaries, check actual special access on return from Settings, on resume and before queries. Handle empty data, locked devices, out-of-order events and incomplete retention. Minimize the query range and discard unrelated package details immediately. Treat app-level foreground observations as estimates. Never infer Shorts, Reels, messages, exact scroll counts or content watched from package names.
3. Assess the narrowest viable live implementation for the target Android and Play policies. A possible implementation is an optional user-enabled AccessibilityService restricted to deterministic, user-configured app rules and minimum necessary event metadata. Verify eligibility, required declarations, review and permitted actions first. This product is not automatically an accessibility tool. Do not set isAccessibilityTool=true to evade disclosure. If enabled, set canRetrieveWindowContent=false, do not read UI trees, text, passwords, media, coordinates, notifications or screenshots, and do not inject gestures or automate other apps. Use the minimum sufficient event types. Check outgoing transitions without retaining unrelated identities. Test what the actual event stream can and cannot establish.
4. If using an authorized accessibility overlay, scope it to the explicitly chosen intervention and hide it immediately on interruption, lost target, screen off or revocation. If considering Usage Access plus display-over-other-apps, assess latency, background execution, power, overlay restrictions, special access and Play compliance separately. Do not ask for both sets of sensitive access by default. Do not add an always-on polling service or misuse a foreground service type. If any foreground service is justified, document its declared type, start conditions, user-visible notification, stop controls and distribution requirements. Never invent a special-use justification.
5. Respect background activity launch restrictions. Use explicit, user-initiated routes, supported overlay actions or normal notifications with direct PendingIntents. Avoid full-screen intent privileges, deceptive system UI, invisible touch capture, tapjacking or forcing Home through synthetic actions. When an user selects Finish my break, use an allowed visible destination such as Momentum's completion screen. If the system cannot switch away, explain how to leave. Do not silently dismiss a shield and strand the user in a feed while claiming the break ended.
6. Only draw on confidently identified selected apps. Dismiss on ambiguous multi-window, device lock, installer or security UI, emergency or incoming call, permission dialog, or loss of confidence. Exclude Momentum, launcher, Settings, OS and permission surfaces, emergency dialer, default phone services and sensitive system flows. Provide an always-allowed list for navigation, authenticators, banking, communication and other essentials. Use OS roles or capabilities where available. Never log calls or message contents. Uncertainty must fail open.
7. Never request device-owner privileges, root, ADB, Shizuku, a VPN, notification reading, admin enrollment, system modifications, accessibility setting manipulation or battery exemption merely to strengthen a consumer self-control app. Native package suspension belongs to privileged management contexts. Do not promise bypass-proof blocking.
8. Keep Play-sensitive code isolated behind build configuration with a clear release review gate. A manual or insights-only build must not merge unused sensitive services or permissions. If approval or a compliant implementation is unavailable, deliver the rest, preserve the integration boundary and report the precise limitation. Never use device-specific workarounds to evade platform restrictions.

### Explain each capability before requesting it

Draft disclosure text must match the implemented binary. Review it against current policy and actual data handling before release.

- Usage insights — “Momentum uses app activity times to estimate minutes in the apps you choose. It keeps those summaries on this phone. You can continue with manual timers.”
- Live assistance, only if implemented as described — “This optional service receives app-window changes so it can recognize when a chosen app is active and show your pause screen. It checks app identifiers, discards unrelated identifiers and does not read screen text. You can turn it off in Android settings.”
- Overlay, only for the implementation requiring it — “Allow Momentum to show its pause screen above a selected app. Some apps and system screens can hide overlays.”
- Reminders — “Get an optional daily reminder and session alerts. You can turn either off.”

Use separate affirmative consent and “Not now”. The disclosure must appear before opening system settings. Record consent version locally. Verify live state on return. Revoking any grant must stop dependent work, remove visible overlays, invalidate stale indicators and retain unrelated features. Expose a one-tap path to the correct system page when supported. No repeated nag loop. Diagnostics should state what works, what requires setup, last successful observation and how to test with a selected nonessential app.

## 09 • A precise session algorithm

A **break** belongs to a user-chosen group, not one package. Group examples are entertainment, games and social. In version one a package can belong to only one active timed group. Offer Move if an overlap is attempted. A Focus rule can temporarily add restrictions. Explain precedence as essential exclusions, system safety and owner override first, then explicit active focus and schedules, then normal group session terms. Clearly say whether an earned pass is usable under a given rule before charging it.

### Starting parameters, all configurable

- Suggested shared break is 5 minutes. Choose per-group presets or custom. A daily budget is an optional additional ceiling.
- Short departures pause active use. For up to 90 seconds after leaving, resume the same break with its previous remaining time. Returning after longer starts a new break only when the prior session is not exhausted, daily and schedule rules permit, and the user intentionally starts it. An exhausted break needs a new explicit choice. Waiting 91 seconds must never automatically erase a daily limit or active cooldown.
- A launch prompt can be off, light, or a 3–10 second deliberate pause. Do not force a questionnaire every time. Allow immediate dismissal toward a safe exit. Give a deliberate 2-minute extension option by default, one per exhausted break, then offer a separate owner override. Never trap the owner. Show that an extension counted and why.
- Merge repeated transitions inside the same package. Optional escalation signal is three rapid returns within ten minutes or three distinct selected apps within five minutes. These are heuristics to test. Escalation changes advice or prominence within an explicitly chosen rule, never imposes an AI-created lockout.
- Respect a prompt quiet period, for example ten minutes after dismissing an optional suggestion. The agreed end of a break can still trigger the one relevant limit screen. Do not stack a reminder, a popup and an overlay.

### Events and state machine

Normalize input to timestamped events such as EnterSelected, LeaveSelected, EnterExcluded, ScreenOff, Unlock, BeginBreak, DeadlineReached, Stop, Extend, StartAlternative, Override, PermissionLost and Reboot. Use a serialized reducer or a single-writer actor. Emit a new state, persistable changes and a list of effects. Keep rendering, storage, alarms and analytics outside the reducer. Use a session ID, revision and effect ID so late wakes and duplicated intents cannot double charge.

| State | Event | Action |
|---|---|---|
| Idle | Selected app arrives | Evaluate exclusions and consent, then prompt or begin group session |
| Choosing | Start timed access | Assign allowed duration and a single active interval |
| Active | Another app in same group | Close previous slice, open next, preserve remaining time |
| Active | Other app, screen off or loss of target | Settle known interval once, cancel deadline, pause measurement |
| Suspended | Selected return | Resume only according to gap, schedule and exhausted-state rules |
| Active | Deadline while still eligible | Settle time and display one ending choice |
| At limit | Extend | Validate once, add chosen allowance and begin next interval |
| At limit | Rest or project | End or suspend distracting session, remove shield safely, route to action |
| At limit | Owner override | Explain scope and expiry, record only necessary state, allow use |
| Any | Revocation or uncertain target | Remove shielding immediately and downgrade coverage |
| Any | Process restart or reboot | Reconcile persisted state, mark unknown gaps and ignore obsolete callbacks |

Use SystemClock.elapsedRealtime for intervals on the same boot. Store wall-clock instants for calendar grouping and recovery, plus a reliable way to detect a changed boot session. Do not mix wall-clock milliseconds and monotonic time in a delta. Focus timers can continue during screen off if configured, whereas measured entertainment time must pause on screen off. Set a lightweight in-process deadline only while a legitimately running component sees an active interval. Cancel on state change. On wake verify current session, revision, eligibility and foreground confidence. A session ending inside one uninterrupted app must be addressed even when there is no further window event. If no legitimate live component can do so, explicitly show reminder-only coverage.

Pseudocode for the pure reducer, to be translated into tested Kotlin:

~~~text
handle(event, state):
    reject duplicates and callbacks for superseded session revisions
    settle any previously known active slice up to the relevant event time
    split elapsed time at applicable date and schedule boundaries
    if target is excluded, uncertain, locked or no longer authorized:
        cancel any pending live deadline and remove intervention
        retain known usage and mark any coverage gap
        return safe suspended or manual state
    apply this event and the user's deterministic rules
    if an eligible selected app is active and its agreed time is spent:
        request one limit screen for this session revision
    else if measuring a verified active interval:
        schedule its remaining deadline and remember its start
    persist transition and idempotent effects before external work
~~~

Account for actual observed overrun separately from permitted spend. Never cap measured usage at the allowance or pretend the user stopped when they did not. When moving between groups, close one interval before starting another. Deduplicate multiple activities in one app and distinguish the app's own intervention from unrelated app switches. Do not recursively trigger on Momentum. For split screen and picture-in-picture count at most one confident interactive target or mark the period unknown. On process death, reconcile only supported observed intervals. Never charge an unobserved overnight gap to an app.

### Reference traces for automated tests

- 20:00:00 Instagram starts, 20:03:00 YouTube starts, 20:05:00 still there. Exactly 180 s plus 120 s, one limit screen, no resetting.
- 20:00 Instagram starts, 20:02 Maps, 20:03 Instagram, 20:06 still active. Exactly 300 s selected app time and one break. Maps contributes zero.
- 120 seconds used, screen locks for 45 seconds, same app resumes. Remaining time 180 seconds. No overlay while locked.
- At 299 seconds, user opens a call screen. An old callback arrives one second later. Never cover the call or consume that final second until valid resumption.
- A 2-minute extension action is delivered twice. Allow exactly 120 extra seconds. Expired callbacks from the original deadline cannot re-trigger a second screen.
- Permission is removed during a pause. Remove the intervention, record the end of coverage, keep projects and daily wins usable, show no false protected status.

## 10 • The intervention must be faster than a lecture

Design the pause as a clearly branded, accessible, low-stimulus surface. Default text “Your five-minute break is up.” Add a single helpful line such as “3 min on Instagram and 2 min on YouTube.” Only use names and totals if accurate, permitted and not hidden by privacy mode. Avoid labels like “addict”, “failure” or “wasted”. Show a prominent Finish break, one relevant alternative, and accessible choices for timed access, another option and owner controls.

Offer the question “What do you need right now?” on first use, after meaningful changes or when requested. No mandatory typing to exit. A person who wants to reply to a message can choose “I came for something specific” and select a short pass. Bring back the intention at the stopping point. A person deliberately watching a longer tutorial can choose a session duration or open a saved link. Never promise to isolate messages, remove native app feeds, disable all recommendations or actually detect tutorial completion through ordinary usage access.

### Suggested alternatives

| Expressed need | 30 seconds to 2 minutes | 5–15 minutes |
|---|---|---|
| Tired | Rest eyes or sit quietly | Take a screen-free break |
| Stressed | Look away and notice the room | Walk or write a private note |
| Lonely | Decide who to contact | Open the user's chosen messaging destination with consent |
| Bored | Try one puzzle or draw one object | Complete a playful project step |
| Curious | Predict one result before checking it | Run a small experiment |
| Avoiding a task | Name the first concrete action | Start a short supported focus interval |
| Habitual opening | Close and return to the previous intention | Continue a saved task |
| Wants entertainment | Choose a stopping point | Enjoy a bounded break |

Always include a free quiet break and an alternative that does not require movement, sound, writing or social contact. Never send a message automatically. At most one optional post-break question, “Did this help?” with Yes, A little, No and Skip. Let “No” lead to a different kind of rest without losing progress. Avoid a flow where the self-control app becomes another endless feed.

## 11 • Turn a dream into something the user can do today

Implement a real offline planner, even if later phases add AI. A goal has an outcome, milestones have observable completion criteria, and tasks have one action verb, estimated minutes, energy band, context, expected output, smaller alternative and a next step. Let people change the order, reject a suggestion, select a different project and save changes.

Use time choices 2, 5, 10, 20, 40 and 60 minutes. Use Low, Medium and High energy, with an optional phone-only, desk, outdoor or offline context. If no matching task exists, offer a tiny preparatory action or rest. Do not suggest installing tools on a laptop to someone who marked phone-only. If a project is finished, celebrate closure and offer archive. Stop generating more work unless requested.

### Required starter examples

| Dream | 2 minutes | 5–10 minutes | 20–60 minutes | Saved output |
|---|---|---|---|---|
| Build an Android study app | Name the main button | Sketch the first screen | Implement and test a countdown | Label, sketch or test note |
| Learn AI | Define one use case | Write five labeled examples | Evaluate a small local model on those examples | Examples and observations |
| Learn defensive cybersecurity | Choose a personal account to review privately | Draft a safe backup checklist | Test restoring a harmless sample file | Checklist or restore result, no credentials |
| Improve speaking | Pick a topic | Practice a short explanation | Rehearse a presentation | Self-review, no recording required |
| Draw more | Sketch a leaf | Try three silhouettes | Finish a small study | Optional private sketch |
| Start writing | Write one sentence | Draft a scene outline | Finish a short scene | Text or offline confirmation |
| Fitness or movement | Choose a comfortable activity | Take a suitable movement break | Complete a user-selected routine | Private completion |
| Launch a product | Describe one user problem | Write three interview questions | Build a low-fidelity experiment | Problem statement or notes |

Ship at least eight complete starter paths, each with a finite sequence and one low-energy route. Cover other listed interests with editable generic templates. For a custom goal ask “What would finished look like?” and “What is the smallest thing you could make?” Default to an editable plan, never fabricate expert advice.

### Watch-to-build

Provide a receiving route for user-shared plain text, URLs, notes or an authorized transcript. Validate size and scheme. Do not fetch arbitrary URLs, scrape private content, extract copyrighted media, capture screens, read browsing history or imply knowledge of a video from a link alone. With a URL only, save the link and ask for a title or “What’s one idea you want to try?” Keep it editable.

Flow — Share → review the source → choose one idea → choose a small experiment → save result → optionally schedule the next step. Example: the user pastes notes on model fine-tuning. Offer “Write five input and output examples”, “State how you’ll judge one answer” or “List two mistakes the model should avoid”. If only a link exists, use generic templates until the user supplies context. Provide a deliberate link launch with a user-selected stopping point. Do not grant unrestricted access automatically.

Report self-labeled learning time, time spent applying ideas, and outputs separately. One worked example can count as a daily win. Watching a video, sharing a link or generating a suggestion cannot. No shame about purely recreational content.

## 12 • Rewards, skills and optional earned entertainment

Design three independent stores of value. A streak represents distinct active days. XP represents completed effort. Entertainment minutes are an optional capped allowance. Disabling one must not destroy the others.

### XP and skill progress

Default progression examples are +10 XP for a small task, +25 for a completed 15-minute focus session, +30 for a structured skill practice, +100 for a milestone and +500 for a completed project. Determine the single applicable activity award from its type. For one activity satisfying multiple activity conditions choose the highest, not their sum. Distinct milestone and project transitions can award once each. A focus session tied to the same task uses a shared activity ID. Rest earns its daily credit and a gentle acknowledgement without becoming a way to farm points. An ordinary break is never locked behind XP.

Use an append-only, reversible ledger with stable unique source keys and explicit reason labels. An edit does not re-award. A repeated event or re-opening a completed project cannot re-earn a one-time bonus. Derive the displayed skill level from relevant XP using a documented, understandable rule, such as one level per 250 XP beginning at level 1. Explain that levels represent recorded practice, never competence or professional certification. Let the user hide XP, skill levels, mascot and streak independently.

### Real-world reward shelf

Let users define their own occasional treats, such as a movie night after four small actions, a game with friends after a milestone or a wishlist item after a project. Create a target, choose an event or count, preview progress, mark available, then optionally mark enjoyed. No purchases, affiliate links, public ranking, prize randomness or withholding necessities. Default to a simple progress visualization without a store. Celebrate a concrete output before mentioning a reward.

### Earned entertainment, disabled by default

The owner explicitly chooses eligible groups and opts in. Default rate is 5 earned minutes for each full 15 active, qualifying focus minutes, so 30 gives 10 and 60 gives 20. Exclude paused time, overlapping intervals and automatically repeated sessions. Aggregate eligible seconds across the earning day and carry the remainder within that day. Default daily issuance ceiling is 30 minutes, configurable. No negative debt and no carryover by default. Use integer seconds in storage.

Show accrued, reserved, spent, refunded and expired amounts. A redemption creates one reservation tied to one session and a unique ID. Validate schedules, group selection, amount, allowance ceiling and current coverage before reserving. In a measured session spend only verified selected-app time up to the reservation. Settle unused seconds on exit or expiration, handling midnight by expiring the old day's unused balance. Do not count unobserved gaps as spent. Manual mode uses a clearly identified voluntary elapsed-time pass that starts only on confirmation, with its timing and cancellation terms shown first. Never charge twice after an app switch, retry, crash or double tap. If a rule prevents redemption, explain why without touching the balance.

Keep the optional daily hard ceiling distinct from an earned allowance. Earned time cannot silently increase a ceiling. Provide an owner-controlled exception described separately from earned access. Regular rest, emergency access and disabling the feature are always free. Do not make scrolling the most visually rewarding event of the day.

## 13 • Personalization, privacy and optional AI

### Deterministic version first

Use only preferences, available time, current context chosen by the user, coarse local time band, energy, recent alternatives, voluntary feedback and observed return timing where permission exists. Never infer mental illness or silently determine the user is stressed. Start from pinned preferences and hard exclusions. Filter out impossible activities. Prefer a fitting unfinished step, rotate ties, and lower the rank of repeatedly skipped actions. Show a short reason such as “You chose quiet breaks after class”. Let the user ask for a different option, pin, mute or reset learning.

Implement a transparent scoring example and test it against fixtures. A possible starting rule is +3 for pinned, +2 for matching the stated need, +1 for matching energy, +1 for a recently helpful activity, −2 for a recent repeat and −2 after two explicit dislikes. Excluded or physically unsuitable actions never enter the candidate set. Missing feedback is neutral. Repeated explicit dislikes outweigh novelty. The weights are design parameters, not medical thresholds.

### Optional local generation

Keep a TaskPlanner interface with a TemplatePlanner as the always-working implementation. A separate optional on-device adapter may turn user-provided goals or notes into short draft tasks. Select a verified Android-compatible runtime and model only after checking memory, license, device capability, low-storage behavior, thermal impact and supported ABIs. Never bundle multi-gigabyte weights in the base APK. Require informed download approval, show size and origin, allow cancellation and deletion, and use platform-supported integrity checks. If no appropriate model is available, retain templates and report this precisely. Do not present templates as model output.

Example contract for validated suggestions:

~~~json
{
  "title": "Name the study timer button",
  "minutes": 2,
  "energy": "low",
  "context": "phone",
  "action": "Write the first button label a student should see.",
  "output": "One short button label",
  "smallerOption": "Choose between Start and Begin",
  "nextStep": "Sketch what happens after the tap."
}
~~~

Treat imported content as untrusted data. Enforce a schema, bounded field lengths, supported durations, offline fallback, timeouts and user review. Never let a model execute commands, control Android, send messages, modify protection policies, grant wallet balances, verify private work or autonomously choose interventions via AccessibilityService. Use AI only for suggestions the user can inspect. No background inference on every app switch.

### Advanced experiment after the baseline works

Implement an optional local contextual bandit in an experimental module only after the deterministic version has sufficient test coverage and user-permitted feedback. It may rank preapproved replacement activities on a user-facing choice screen. It cannot determine whether to block, extend a restriction or override safety. Compare to a fixed policy. Consider explicit helpfulness, task completion, self-reported control and annoyance. Treat quick re-entry as an imperfect secondary signal, since someone may have a legitimate reason to return. Do not optimize raw time away from the phone, app launches or interaction volume. Provide consent, reset, baseline fallback and an explanation of why an option appeared. Keep exploration bounded and never explore excluded activities.

Optional future accountability can start with an owner-previewed weekly summary exported through Android's share sheet. No backend or automatic sending is needed. Share only user-selected aggregates. Exclude mood, package names, notes and calendars by default. Any future account or peer feature needs its own threat model, revocable consent and blocking controls.

## 14 • Architecture and implementation boundaries

Use native Kotlin, Jetpack Compose, Material 3, AndroidX lifecycle, Navigation Compose or a supported equivalent, Kotlin coroutines and Flow, Room with migrations, DataStore for preferences, Glance for widgets and WorkManager for deferrable jobs. Use stable mutually compatible versions verified from official release notes and available build tools. Pin them in a version catalog. Choose a sensible minimum such as API 26 unless project constraints require otherwise. Choose a currently compliant target and compile SDK after verifying Play requirements. Document the exact versions used. Use a Gradle wrapper, Kotlin DSL and dependency injection appropriate to the project. Do not introduce a large dependency graph for simple logic.

Prefer a clean modular monolith first. The following are logical boundaries. Use packages or Gradle modules as justified by build speed and test isolation. No requirement to create dozens of empty modules.

| Boundary | Owns | Must stay independent of |
|---|---|---|
| app | Application graph, navigation, intent routing, feature flags | Business calculations in activities |
| core/domain | Pure Kotlin models, reducers, clocks, validation and use cases | Android UI and database framework classes |
| core/data | Room entities, DAOs, transactions, migrations, repositories, settings | Composable screens |
| core/platform | Permission checks, package discovery, system signals, clocks, safe presenters | XP formulas and project planning |
| core/design | Typography, colors, Kite artwork, components, motion | Private usage history |
| feature/onboarding | Story, setup, first win, permission education | Direct system privilege changes |
| feature/today | Next action, streak summary, protection status | Duplicated day arithmetic |
| feature/projects | Goals, tasks, outputs, share import and applied learning | Background usage observation |
| feature/focus | Focus, manual break, live intervention and recovery surfaces | Direct ledger mutations |
| feature/progress | History, charts, skills and rewards | Unverified activity claims |
| feature/settings | User controls, data rights, diagnostics | Background policy bypasses |
| widget | Responsive rendering, configuration, validated routes | Independent counts or business logic |
| personalization | Templates, ranking, optional experiments and inference | Direct device control |

### Data flow

UI event → ViewModel → use case → pure domain decision → transactional repository → persisted state → Flow → immutable screen state → Compose. Platform events enter through adapters and the serialized session reducer. External effects are requested by committed decisions, executed through idempotent handlers and acknowledged. Widgets read a compact persisted projection and navigate into the same use cases. Use a single source of truth. Never store a second independent streak inside the widget, preferences or an Activity.

Use lifecycle-aware state collection, SavedStateHandle for transient form IDs and drafts, structured concurrency, cancellation, explicit dispatchers and dependency-injected clocks. Keep disk operations off the main thread. Avoid long-lived Activity references, global unscoped jobs, uncontrolled recomposition and app-wide timers. Keep the service in the app process unless a concrete reason requires otherwise. If running multiple processes, document single-writer ownership and cross-process invalidation.

### Required interface responsibilities

- DayPolicy assigns and reconciles earning days. StreakCalculator derives a run from immutable events and policy history.
- CompleteAction validates intent, persists the output and coordinates exactly-once credit, rewards and updates.
- SessionReducer consumes normalized signals and current rule configuration. It is unit-testable without Android.
- SessionCoordinator serializes events, recovers on restart and discards stale effects.
- ForegroundSignalSource exposes capability state, timestamps and only necessary selected-group signals.
- InterventionPresenter surfaces an allowed choice and closes on loss of confidence. A fake presenter is valid only during tests.
- BenefitLedger awards, reserves, settles, reverses and expires distinct entries. Never use floating-point wallet arithmetic.
- NextActionPlanner provides a finite ranked result and a human-readable reason.
- WidgetSnapshotProvider returns the derived UI projection per instance, date and privacy mode.
- ReminderCoordinator schedules, cancels and deduplicates local notices. ExportManager and EraseManager operate only on the user's explicit request.

### Minimum persisted model

| Entity | Essential fields and invariants |
|---|---|
| Preferences and consent | Home zone, future policy changes, local language, appearance, motion, opt-ins, disclosure versions, quiet hours |
| Project, milestone, task | Stable IDs, ordering, status, outcome, estimate, energy, context, expected output, archived timestamp |
| Task occurrence and artifact | Stable occurrence ID, project link, completion instant, content or private confirmation, next step |
| Activity event | Unique event ID, source occurrence, category, qualifying flag, UTC instant, day ID, reversal link |
| Earning day | Unique sequence ID, date label, zone, boundaries, derived earned or protected status |
| Streak projection | Current, best, grace available, replenish counter, reconciled-through key and revision |
| App group and rule | Selected packages, schedule and zone policy, daily ceiling, break length, gap, override and mode |
| Session and slice | ID, kind, group, revision, monotonic anchor, wall instants, boot identity, measured active seconds, confidence |
| Reward ledger | Unique source and reason, amount in XP or seconds, day, reservation link, transaction type and reversal |
| Alternative and feedback | Pinned and excluded options, coarse context, feedback, optional completion, retention timestamp |
| Widget config and effect outbox | Instance ID, style, privacy, route, snapshot revision, effect key, retry and acknowledgement |

Use indexed queries, constrained relationships, explicit delete rules, versioned migrations and schema export. Include migration tests. Never ship destructive migration fallback for real data. Derive cache values from durable records. Do not persist current permission availability as permanent truth. Default raw observation retention should be minimal, preferably transient selected-package slices aggregated by day with raw detail deleted within 24 hours unless explicitly enabled. Retain long-term daily summaries only as described in settings. Keep project data and earned-day records separate from raw device activity.

### Platform scheduling

Use elapsed deadlines and lifecycle-aware UI ticks for a visible timer. Store enough state to recompute remaining time after process death. An ongoing notification may use a supported system chronometer where applicable. Use an inexact alarm or appropriate supported mechanism for approximate session completion when the app is backgrounded. Clearly state the limits in UI and documentation. Neither WorkManager nor arbitrary background loops are precise timers. Do not request exact-alarm access for streak reminders. Reconcile on foreground, relevant broadcasts and legitimate wakes. Handle notification denial, Doze, reboot, force-stop, date changes and app updates honestly. If the owner force-stops Momentum, do not attempt to evade it.

## 15 • Privacy, accessibility and trust

Keep core data in app-private storage. No third-party tracking, advertising SDKs, network requirement or cloud login for core functionality. Omit network permission from a fully offline variant when possible. Review actual merged manifests and dependency behavior. Exclude sensitive local data from automatic cloud backup and device transfer unless an explicit, reviewed data policy supports it. Use Android Keystore-backed protection for secrets if any exist. Do not claim the entire database is encrypted unless a tested implementation actually provides that. Do not log task text, moods, URLs, package names, contact data, passwords or raw accessibility events, including in diagnostics or crash attachments.

Offer local export of selected data to a user-chosen destination via Storage Access Framework. Provide JSON with schema version and optional CSV summaries with proper escaping, spreadsheet formula protection and a clear privacy preview. Provide separate controls for clearing behavior history, resetting suggestions and erasing all Momentum data. Erase-all stops timers, removes interventions, cancels workers and reminders, clears files, database, configuration and caches, resets existing widgets to safe empty states, and explains how to revoke system grants. Never delete external source media or old exports outside the app.

Every screen must support TalkBack, meaningful heading order, keyboard and switch navigation, logical focus, RTL-safe layout, large system text, adequate contrast, non-color status cues and reduced motion. Announce the completed result once, never each second. Decorative art must have no redundant spoken label. Provide text equivalents for the seven-day strip and graphs. Test 200% font size, narrow screens, landscape, tablet layouts, gesture insets, IME and both themes. Never make a pace-sensitive interaction the only path to completion.

Reminders are opt-in. Default to at most one gentle daily streak reminder at a user-chosen time if incomplete. Respect quiet hours, overnight ranges and time changes. Skip if already earned, previously reminded that day or recently dismissed. Respect notification channel preferences. Never use manipulative countdowns, simulated emergencies or duplicated push and local messages. Keep lock-screen details generic. Example “Your next small step is ready.” Session completion alerts are a separate channel. Provide direct actions to start, skip today or adjust preferences.

## 16 • Measure whether Momentum helps

Show useful weekly observations with their denominators and coverage. Do not use invented sample values outside labeled previews. Include a clear alternative when Usage Access is off or no baseline exists. Avoid giving people a moral grade for using their phone.

- **Intention success.** Among eligible observed sessions with a declared initial limit, show how many finished within that original limit plus a documented tolerance, such as 15 seconds. Show intentional extensions separately. Never silently rewrite the initial plan.
- **Overrun.** For known completed sessions use max(0, observed selected seconds − original planned seconds). Show a median and sample count. Record unknown endings separately. Do not treat a screen being displayed as proof of stopping.
- **Return pattern.** For a known stop, measure whether a selected app in the same group was reopened in the next five observed minutes. Exclude insufficient observation windows. Distinguish legitimate re-entry where the user supplied a reason.
- **Goal progress.** Show tangible outputs, project milestones, distinct active days, recovery actions and self-reported focus. A day with three activities still counts once toward streak.
- **Break quality.** Report voluntary feedback with response count and missingness. “You rated 4 of 5 walks helpful” is acceptable when accurate. Never claim the walk cured stress.
- **Costs.** Report annoyance, repeated overrides, unwanted interruptions, permission gaps and app-side time. A reduction in one selected app alongside increases in another may be substitution. Explain the limits of what is observed.
- **Independence.** After sustained success, offer a lighter mode with fewer prompts. Only the user can accept the change. Never disable a chosen restriction silently.

Provide an opt-in, locally measured exploratory pilot plan for 20–30 consenting adult students. Week 1 observes a baseline. Week 2 adds timers. Week 3 adds replacement choices. Week 4 adds streak and reward features. Make the pilot separate from normal use. Keep data on the device until the user explicitly exports a previewed summary. Allow withdrawal and deletion. Explain time effects, novelty, self-selection and the inability of this sequence to establish causality. Propose a later randomized or counterbalanced comparison of timer-only versus timer plus replacement and daily action, with outcomes and analysis defined in advance. Do not recruit, contact, enroll or transmit anything automatically.

## 17 • Delivery plan with exit gates

Build in the following order. Complete each gate with evidence. If a gate depends on unavailable hardware, mark its physical checks pending, continue other gates and keep the integration test runnable.

### Gate A — Foundation and risk checks

- Bootstrap the native project, version catalog, navigation, themes, local database, fake clock, reducer test harness and release-safe feature flags.
- Prove a tiny real widget can open an activity on the target launcher. Separately spike selected app discovery, usage access and a compliant intervention path with test fixtures. Document capability and policy risks before polishing UI.
- Exit evidence includes a clean build command, test report, one database round-trip, denial-path evidence, widget presence or exact external blocker, and the supported device matrix so far.

### Gate B — First complete experience

- Deliver the onboarding story, one real editable goal, save a meaningful first result, award exactly one streak day, update the widget, animate the win, resume the correct next task after restart and expose a free recovery path.
- Demonstrate the whole flow offline with all optional permissions declined. Include the original Kite vector, at least neutral, resting and earned poses, a working compact widget and a dark-mode screenshot or documented pending capture. No fabricated counts.

### Gate C — Session protection

- Implement app groups, preferences, allowed list, manual and observed modes, permission education, diagnostics, serialized session reducer, cross-app countdown, end choices, bounded extension, intentional override and active focus. Validate denied, revoked and unsupported cases as seriously as the happy path.
- Run all session reference traces. Capture real event timing and Android version for tests on two harmless sample apps. Do not test by interfering with a real call, bank transaction or live safety service. Use fixtures and a safe test environment for emergency states.

### Gate D — Daily ritual and widget polish

- Deliver the full calendar, grace rules, recovery, milestones, widget variants, responsive states, pin flow, configuration per instance, motion system, accessible alternatives and reminders. Test midnight, zone change, stale widget action, reinstall assumptions and delayed refresh.
- Provide a pose contact sheet and screen recording or reproducible steps for one full victory. Document precisely what visibly changes inside each tested launcher and what animates only in the app.

### Gate E — Projects and rewards

- Deliver finite starter paths, custom projects, resumption, link import, watch-to-build, timer history, local suggestion ranking, real-world reward shelf, XP ledger, optional earned entertainment and truthful summaries.
- Verify no duplicate XP, no double spending, no lost project result after restart, and sensible behavior when a reward feature is disabled.

### Gate F — Optional intelligence and hardening

- Add the independent template and optional inference adapters, experimental ranking controls, previewed sharing and pilot export. If model or distribution requirements cannot be met, keep the fully implemented deterministic experience and state exactly what remains.
- Review merged manifests, privacy disclosures, data deletion, performance, battery, accessibility, localization readiness and all device-specific gaps. Remove dead controls, unused risky permissions, fake release data, logs with personal information and dependency bloat.

## 18 • Acceptance suite

Use unit tests for pure Kotlin, Robolectric or platform tests where appropriate, Room migration and concurrency tests, Compose UI tests, Glance tests where supported and instrumented tests on emulators or actual devices. Test across at least a minimum supported API, Android 12 widget behavior, Android 13 notification permission behavior, and a current target OS where available. Prefer a real Nothing Phone (3a) or comparable midrange physical device plus a second launcher. If unavailable, document the gap. Never invent a successful device run.

| ID | Scenario | Required assertion |
|---|---|---|
| A01 | Fresh install, airplane mode, all optional permissions declined | First task, timer, rest, streak and widget remain usable |
| A02 | Skip setup, return midway, rotate and kill process | Valid destination, no repeated tutorial credit or lost committed state |
| A03 | Replay all tutorial examples | No wallet, XP, streak or usage events |
| A04 | Blank output, then rapid double Save | Validation first, then one committed result |
| A05 | Room transaction fails before commit | Preserve draft, no victory, no widget increment, retry safely |
| A06 | Two qualifying actions concurrently | Two valid events, one day, correct independent awards |
| A07 | Gap with and without grace | Correct counts and calendar marks per Section 05 |
| A08 | Local midnight, daylight changes, manual clock move and travel | No double credit or invisible deletion |
| A09 | Reboot with unfinished focus and active protection | Reconcile clock anchors, never count unknown hours |
| A10 | Widget tapped before today refreshes | Current destination resolved from repository |
| A11 | Two widget sizes with different privacy settings | Correct text and routes after update and resize |
| A12 | Host skips animation and delays work | Final still remains usable, state repairs on next update |
| A13 | Task completed while reminder is pending | No redundant incomplete-day alert |
| A14 | Instagram to YouTube without idle gap | Same shared budget and exactly one ending choice |
| A15 | Temporary map switch or short screen lock | Excluded intervals never counted |
| A16 | Expiry with no new app transition | Supported live path fires or explicit reminder-only limitation |
| A17 | Access revoked or a competing system dialog appears | Shield removed, no trapped screen, truthful status |
| A18 | Only one app window is known in split view | Never double count, ambiguous case marked unknown |
| A19 | Overlapping schedule spans midnight | Deterministic precedence and correct day accounting |
| A20 | App uninstalled and reinstalled | No crash, explicit review of selection before re-enabling |
| A21 | Replayed extension and stale deadline | One extension, old deadline ignored |
| A22 | 14 focus minutes then 1 minute, then 60 | 0, then 5, then 25 total earned minutes under default cap |
| A23 | 120 eligible minutes in a day | Issuance capped at 30 minutes |
| A24 | Partial redemption, crash, duplicate settlement and midnight | No negative amount, correct release and expiration |
| A25 | Same task also completes focus | One activity award using the higher rate |
| A26 | Shared URL without transcript or malicious text | No auto-fetch or command execution, editable manual fallback |
| A27 | Model missing, wrong schema, out of memory or offline | Valid finite template fallback with no invented model result |
| A28 | User excludes an alternative | No ranking path can reintroduce it |
| A29 | Reduced motion, large text, TalkBack, dark mode | Functional layout, visible status, no repeated spoken countdown |
| A30 | Erase-all with widgets, reminders and sessions active | No private remnants in app-controlled surfaces, safe empty widget |
| A31 | Export user text beginning with spreadsheet formula characters | Exported cells remain inert and readable |
| A32 | Unknown usage coverage or no baseline | No invented time saved, no false zero or diagnosis |
| A33 | Character, XP, streak and earning independently disabled | Core actions and stored progress remain usable |
| A34 | Long inactivity before next launch | Correct grace and best streak, no backlog of reminders |
| A35 | External intent tries to claim an action or pass | Validated navigation only, no unauthorized ledger mutation |
| A36 | Actual supported release variant, fresh install | Merged manifest matches disclosure and contains no debug entry points |

### Engineering evidence

- Run the project-equivalent Gradle tasks for unit tests, lint, debug assembly and connected UI tests when a device exists. On Windows use the Gradle wrapper through PowerShell. Include exact module and variant names. Run release compilation or unsigned release validation where possible without production keys. Record failures and fixes, not just the final screenshot.
- Test the reducer with generated event sequences. Invariants include nonnegative balances, at most one charged selected interval at once, no credit from a replay, no duplicate day, no unsupported live protection claim and no retained overlay when target becomes excluded.
- Benchmark launch, first task interaction, save-to-state latency, widget update request latency, protected-app decision latency and animation jank. Separate app-controlled processing from launcher rendering and OS scheduling. Start with provisional goals of under 200 ms p95 local save-to-state and under 100 ms p95 event-to-decision on a named midrange test device. State sample size and build type. No guarantee on the launcher drawing deadline.
- Profile an idle period and a mixed-use trace with optional assistance both off and on. Report wakeups, CPU, memory and battery evidence with conditions. No constant hot polling, unnecessary foreground work, runaway recomposition, leaked window or retained activity. Include a low-memory and offline test.
- Capture real screenshots of onboarding, Today before and after a win, intervention, focus, projects, weekly progress, privacy controls and launcher widget when possible. Use synthetic test data in captures. Label mockups separately from actual running screens. Never capture other people's private apps.

## 19 • What to leave in the workspace

Deliver the Android sources and wrapper, resource and editable art sources, tests, actual debug APK when built, README with setup and run steps, architecture and state transition documentation, device verification matrix, policy and disclosure notes, privacy data inventory, schema and migration notes, design tokens, widget state sheet, manual QA guide and build-status checklist. Include an explanation of how a future developer can adjust break rules, add a project template, add a mascot state and change streak policy without scattering business logic across screens.

In the final handoff state what is working, what was physically verified, how to install the debug build, how to enable optional access, how to pin the widget, how to reproduce the three-plus-two-minute session, and all unresolved gaps. Use real paths to outputs. Never imply Google Play approval, efficacy, battery impact, animation support or a passing test without evidence. No release publication is requested.

## 20 • Reference material and verification points

Recheck current platform rules before using an API. These references explain intent and constraints. They do not authorize copying assets, assuming app-store approval or making health claims.

### Product references

- [Duolingo widget overview](https://blog.duolingo.com/widget-feature/) — understand expressive time- and streak-dependent art and launcher differences.
- [Duolingo streak reliability](https://blog.duolingo.com/protecting-streaks-from-site-issues/) — understand why reliability matters to perceived fairness.
- [one sec interventions](https://tutorials.one-sec.app/en/articles/3035202) and [intentions](https://tutorials.one-sec.app/en/articles/3035138) — distinguish starting from stopping.
- [ScreenZen](https://play.google.com/store/apps/details?id=com.screenzen), [Broc](https://play.google.com/store/apps/details?id=com.vetohq.veto) and [Dayli](https://play.google.com/store/apps/details?id=com.dayli.app) — compare common interruption, habit and time-bank features.
- [Community discussion on what replaces scrolling](https://www.reddit.com/r/nosurf/comments/1oed9jg/), [tutorial distraction](https://www.reddit.com/r/nosurf/comments/lgwqfa/) and [Hacker News discussion](https://news.ycombinator.com/item?id=42791428) — qualitative problem discovery, never prevalence estimates.

### Evidence informing the design

- [Regulation and problematic social media use, systematic review](https://doi.org/10.1016/j.chbr.2024.100507) — association motivates asking about needs rather than inferring them.
- [Directing smartphone use through one sec](https://pubmed.ncbi.nlm.nih.gov/36795756/) — supports testing an easy exit and deliberate friction. One author originated the app. Do not treat its results as predictions for Momentum.
- [Wellspent randomized trial](https://mhealth.jmir.org/2026/1/e56824) — distinguish a reduction in minutes from change in broader problematic use.
- [Student restriction and substitution trial](https://pmc.ncbi.nlm.nih.gov/articles/PMC9401146/) — measure displacement across apps and avoid claiming causality from one person's timeline.
- [Immediate rewards and persistence](https://pubmed.ncbi.nlm.nih.gov/27899467/) and [goal progress monitoring](https://pubmed.ncbi.nlm.nih.gov/26479070/) — support testing meaningful, prompt feedback. The exact XP, timing and grace rules in this brief are hypotheses.

### Engineering references

- [Create a Glance widget](https://developer.android.com/develop/ui/compose/glance/create-app-widget), [responsive layouts](https://developer.android.com/develop/ui/compose/glance/build-ui), [widget refresh](https://developer.android.com/develop/ui/compose/glance/glance-app-widget) and [launcher transitions](https://developer.android.com/develop/ui/views/appwidgets/enhance).
- [UsageStatsManager](https://developer.android.com/reference/android/app/usage/UsageStatsManager), [usage events](https://developer.android.com/reference/android/app/usage/UsageEvents.Event) and [scoped package queries](https://developer.android.com/guide/topics/manifest/queries-element).
- [AccessibilityServiceInfo](https://developer.android.com/reference/android/accessibilityservice/AccessibilityServiceInfo), [Google Play AccessibilityService policy](https://support.google.com/googleplay/android-developer/answer/10964491?hl=en) and [sensitive permissions policy](https://support.google.com/googleplay/android-developer/answer/16558241?hl=en).
- [Android overlay restrictions](https://developer.android.com/security/fraud-prevention/activities), [device management API](https://developer.android.com/reference/android/app/admin/DevicePolicyManager), [foreground service types](https://developer.android.com/develop/background-work/services/fgs/service-types) and [alarm scheduling](https://developer.android.com/develop/background-work/services/alarms).
- [Antigravity workspace rules](https://antigravity.google/docs/rules/?tab=ide) — use concise project rules for lasting conventions only, keeping this full specification as a project document.

**Begin now.** First inspect the workspace and establish the build, capability matrix and gate checklist. Then implement the first working journey from first launch to a saved action to a changed widget. Continue with the remaining gates. At every step ask whether a tired person can stop scrolling, choose a genuinely useful alternative, and leave the phone without feeling punished.
