package dev.momentum.daily.core.platform

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import dev.momentum.daily.MainActivity
import dev.momentum.daily.MomentumApp
import dev.momentum.daily.core.platform.reminders.ReminderCoordinator
import dev.momentum.domain.session.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.time.ZoneId
import java.util.UUID

/**
 * Optional, explicitly disclosed AccessibilityService for the `assisted` flavor only.
 *
 * Strict privacy & compliance guarantees (Section 08.3):
 * - android:isAccessibilityTool="false"
 * - android:canRetrieveWindowContent="false" (never reads UI trees, text, passwords, coordinates, screenshots)
 * - Listens ONLY to TYPE_WINDOW_STATE_CHANGED
 * - Immediately discards unrelated package names without logging or persisting them
 * - Uses TYPE_ACCESSIBILITY_OVERLAY scoped strictly to an active consented intervention
 * - Fails open immediately on screen off, lock, excluded app, call, revocation, or error
 */
class MomentumAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: MomentumAccessibilityService? = null
            private set

        @Volatile
        var lastObservedWallMs: Long? = null
            private set

        const val CAPABILITY_KEY = "assisted_pause_a11y"
        const val DISCLOSURE_VERSION = 1
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var deadlineRunnable: Runnable? = null
    private var overlayView: LinearLayout? = null
    private var windowManager: WindowManager? = null
    private var screenOffReceiver: BroadcastReceiver? = null
    private lateinit var appDiscovery: AppDiscovery
    private lateinit var monoClock: AndroidMonotonicClock
    private lateinit var bootProvider: AndroidBootIdentityProvider
    private lateinit var coordinator: SessionCoordinator
    private var cachedConfig: SessionConfig = SessionConfig()
    private var cachedExcluded: Set<String> = emptySet()

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        windowManager = getSystemService(WindowManager::class.java)
        appDiscovery = AppDiscovery(this)
        monoClock = AndroidMonotonicClock()
        bootProvider = AndroidBootIdentityProvider(this)
        cachedExcluded = appDiscovery.essentialExclusions()

        coordinator = SessionCoordinator(
            onEffects = { effects, state -> handleEffects(effects, state) },
        )

        // Register screen-off fail-open receiver
        screenOffReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                    dispatchEvent(
                        SessionEvent.ScreenOff(
                            eventId = "screen-off-${UUID.randomUUID()}",
                            wallMs = System.currentTimeMillis(),
                            monoMs = monoClock.elapsedRealtimeMs(),
                            bootId = bootProvider.bootId(),
                            dateIso = currentDateIso(),
                        ),
                    )
                }
            }
        }
        registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))

        // Keep group config fresh reactively without hot polling
        val app = application as? MomentumApp
        if (app != null) {
            scope.launch {
                app.container.repository.dashboardFlow.collect { dash ->
                    val prefs = app.container.preferencesRepository.current()
                    val consented = app.container.repository.hasConsent(CAPABILITY_KEY, DISCLOSURE_VERSION)
                    cachedConfig = SessionConfig(
                        groups = dash.appGroups,
                        alwaysAllowedPackages = cachedExcluded,
                        schedules = dash.schedules,
                        pausedUntilWallMs = prefs.pausedUntilWallMs,
                        capabilities = ProtectionCapabilities(
                            mode = if (consented) ProtectionMode.ASSISTED_PAUSE else ProtectionMode.MANUAL,
                            buildSupportsAccessibilityPause = true,
                            accessibilityServiceEnabled = true,
                            accessibilityConsentAccepted = consented,
                        ),
                    )
                    if (!consented) {
                        dismissOverlay("consent_revoked")
                    }
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val app = application as? MomentumApp ?: return

        scope.launch {
            val consented = app.container.repository.hasConsent(CAPABILITY_KEY, DISCLOSURE_VERSION)
            if (!consented) {
                dismissOverlay("no_consent")
                return@launch
            }
            val nowWall = System.currentTimeMillis()
            val nowMono = monoClock.elapsedRealtimeMs()
            val boot = bootProvider.bootId()
            val dateIso = currentDateIso()

            // Excluded system, launcher, Momentum, dialer, settings -> fail open immediately
            if (pkg in cachedExcluded) {
                // Keep overlay open only when user tapped Momentum? No: dismiss immediately on leaving selected app!
                if (pkg != packageName) {
                    dispatchEvent(
                        SessionEvent.EnterExcluded(
                            eventId = "excl-$nowMono-${pkg.hashCode()}",
                            wallMs = nowWall,
                            monoMs = nowMono,
                            bootId = boot,
                            dateIso = dateIso,
                            reason = "essential_or_system",
                        ),
                    )
                }
                return@launch
            }

            // Check if package belongs to any enabled user-configured group; discard unrelated immediately!
            val group = cachedConfig.findGroupForPackage(pkg)
            if (group == null) {
                dispatchEvent(
                    SessionEvent.LeaveSelected(
                        eventId = "leave-$nowMono",
                        wallMs = nowWall,
                        monoMs = nowMono,
                        bootId = boot,
                        dateIso = dateIso,
                    ),
                )
                return@launch
            }

            lastObservedWallMs = nowWall
            dispatchEvent(
                SessionEvent.EnterSelected(
                    eventId = "enter-$nowMono-${pkg.hashCode()}",
                    wallMs = nowWall,
                    monoMs = nowMono,
                    bootId = boot,
                    dateIso = dateIso,
                    packageName = pkg,
                ),
            )
        }
    }

    private fun dispatchEvent(event: SessionEvent) {
        scope.launch {
            coordinator.dispatch(event, cachedConfig)
        }
    }

    private suspend fun handleEffects(effects: List<SessionEffect>, state: SessionState) {
        val app = application as? MomentumApp
        for (effect in effects) {
            when (effect) {
                is SessionEffect.ScheduleDeadline -> {
                    cancelDeadline()
                    val r = Runnable {
                        dispatchEvent(
                            SessionEvent.DeadlineReached(
                                eventId = "dl-${effect.sessionId}-${effect.revision}",
                                wallMs = System.currentTimeMillis(),
                                monoMs = monoClock.elapsedRealtimeMs(),
                                bootId = bootProvider.bootId(),
                                dateIso = currentDateIso(),
                                expectedSessionId = effect.sessionId,
                                expectedRevision = effect.revision,
                            ),
                        )
                    }
                    deadlineRunnable = r
                    mainHandler.postDelayed(r, effect.remainingMs.coerceAtLeast(1000L))
                }
                is SessionEffect.CancelDeadline -> cancelDeadline()
                is SessionEffect.RemoveIntervention -> dismissOverlay(effect.reason)
                is SessionEffect.RequestLaunchPrompt -> showPromptOverlay(effect)
                is SessionEffect.RequestLimitUi -> showLimitOverlay(effect)
                is SessionEffect.PersistSlice -> {
                    app?.container?.repository?.persistUsageSlices(listOf(effect.slice))
                }
                is SessionEffect.RouteToAlternative -> openMomentumRoute(ReminderCoordinator.ROUTE_RECOVERY)
                is SessionEffect.RecordCoverageGap -> Unit
            }
        }
    }

    private fun cancelDeadline() {
        deadlineRunnable?.let { mainHandler.removeCallbacks(it) }
        deadlineRunnable = null
    }

    private fun showPromptOverlay(effect: SessionEffect.RequestLaunchPrompt) {
        val groupLabel = cachedConfig.findGroupById(effect.groupId)?.name ?: "Selected apps"
        val minutes = (cachedConfig.findGroupById(effect.groupId)?.breakDurationSeconds ?: 300) / 60
        showBrandedCard(
            title = "Start a $minutes-minute break?",
            subtitle = "Group: $groupLabel. You can switch between apps in this group using one shared timer.",
            primaryLabel = "Start $minutes-min break",
            onPrimary = {
                dispatchEvent(
                    SessionEvent.BeginBreak(
                        eventId = "begin-${UUID.randomUUID()}",
                        wallMs = System.currentTimeMillis(),
                        monoMs = monoClock.elapsedRealtimeMs(),
                        bootId = bootProvider.bootId(),
                        dateIso = currentDateIso(),
                        groupId = effect.groupId,
                        durationSeconds = minutes * 60,
                    ),
                )
            },
            secondaryLabel = "Close & take a quiet break",
            onSecondary = {
                dispatchEvent(
                    SessionEvent.DismissPrompt(
                        eventId = "dismiss-${UUID.randomUUID()}",
                        wallMs = System.currentTimeMillis(),
                        monoMs = monoClock.elapsedRealtimeMs(),
                        bootId = bootProvider.bootId(),
                        dateIso = currentDateIso(),
                    ),
                )
                openMomentumRoute(ReminderCoordinator.ROUTE_RECOVERY)
            },
            tertiaryLabel = "Pause protection 10 min",
            onTertiary = {
                dispatchEvent(
                    SessionEvent.Override(
                        eventId = "ovr-${UUID.randomUUID()}",
                        wallMs = System.currentTimeMillis(),
                        monoMs = monoClock.elapsedRealtimeMs(),
                        bootId = bootProvider.bootId(),
                        dateIso = currentDateIso(),
                        durationSeconds = 600,
                        reason = "Intentional pass",
                    ),
                )
            },
        )
    }

    private fun showLimitOverlay(effect: SessionEffect.RequestLimitUi) {
        val plannedMin = (effect.plannedSeconds / 60).coerceAtLeast(1)
        val groupLabel = cachedConfig.findGroupById(effect.groupId)?.name ?: "this group"
        val extMin = (effect.extensionSeconds / 60).coerceAtLeast(1)
        showBrandedCard(
            title = "Your $plannedMin-minute break is up.",
            subtitle = "Time in $groupLabel has reached your chosen stopping point.",
            primaryLabel = "Finish break",
            onPrimary = {
                dispatchEvent(
                    SessionEvent.Stop(
                        eventId = "stop-${UUID.randomUUID()}",
                        wallMs = System.currentTimeMillis(),
                        monoMs = monoClock.elapsedRealtimeMs(),
                        bootId = bootProvider.bootId(),
                        dateIso = currentDateIso(),
                    ),
                )
                openMomentumRoute(ReminderCoordinator.ROUTE_RECOVERY)
            },
            secondaryLabel = if (effect.canExtend) "Extend $extMin min (once)" else "Need more time (override)",
            onSecondary = {
                if (effect.canExtend) {
                    dispatchEvent(
                        SessionEvent.Extend(
                            eventId = "ext-${UUID.randomUUID()}",
                            wallMs = System.currentTimeMillis(),
                            monoMs = monoClock.elapsedRealtimeMs(),
                            bootId = bootProvider.bootId(),
                            dateIso = currentDateIso(),
                            expectedSessionId = effect.sessionId,
                            extraSeconds = effect.extensionSeconds,
                        ),
                    )
                } else {
                    dispatchEvent(
                        SessionEvent.Override(
                            eventId = "ovr-${UUID.randomUUID()}",
                            wallMs = System.currentTimeMillis(),
                            monoMs = monoClock.elapsedRealtimeMs(),
                            bootId = bootProvider.bootId(),
                            dateIso = currentDateIso(),
                            durationSeconds = 300,
                            reason = "Owner override",
                        ),
                    )
                }
            },
            tertiaryLabel = "Open Momentum controls",
            onTertiary = {
                dismissOverlay("open_controls")
                openMomentumRoute(ReminderCoordinator.ROUTE_TODAY)
            },
        )
    }

    private fun showBrandedCard(
        title: String,
        subtitle: String,
        primaryLabel: String,
        onPrimary: () -> Unit,
        secondaryLabel: String,
        onSecondary: () -> Unit,
        tertiaryLabel: String,
        onTertiary: () -> Unit,
    ) {
        dismissOverlay("replace")
        val wm = windowManager ?: return
        val density = resources.displayMetrics.density
        val pad = (24 * density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#E60E192A"))
            setPadding(pad, pad, pad, pad)
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F6F8FD"))
                cornerRadius = 24f * density
            }
        }

        val brand = TextView(this).apply {
            text = "MOMENTUM · KITE"
            setTextColor(Color.parseColor("#2457C5"))
            textSize = 12f
            setPadding(0, 0, 0, (10 * density).toInt())
        }
        val heading = TextView(this).apply {
            text = title
            setTextColor(Color.parseColor("#152942"))
            textSize = 22f
            setPadding(0, 0, 0, (8 * density).toInt())
        }
        val body = TextView(this).apply {
            text = subtitle
            setTextColor(Color.parseColor("#485D77"))
            textSize = 15f
            setPadding(0, 0, 0, (20 * density).toInt())
        }
        val primaryBtn = Button(this).apply {
            text = primaryLabel
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2457C5"))
                cornerRadius = 16f * density
            }
            setOnClickListener { onPrimary() }
        }
        val secondaryBtn = Button(this).apply {
            text = secondaryLabel
            setTextColor(Color.parseColor("#152942"))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E3ECFA"))
                cornerRadius = 16f * density
            }
            setOnClickListener { onSecondary() }
        }
        val tertiaryBtn = Button(this).apply {
            text = tertiaryLabel
            setTextColor(Color.parseColor("#485D77"))
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { onTertiary() }
        }

        val spacer = { hDp: Int ->
            android.view.View(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    (hDp * density).toInt(),
                )
            }
        }

        card.addView(brand)
        card.addView(heading)
        card.addView(body)
        card.addView(primaryBtn)
        card.addView(spacer(10))
        card.addView(secondaryBtn)
        card.addView(spacer(6))
        card.addView(tertiaryBtn)
        root.addView(
            card,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ),
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )

        runCatching {
            wm.addView(root, params)
            overlayView = root
        }
    }

    fun dismissOverlay(reason: String) {
        val view = overlayView ?: return
        overlayView = null
        runCatching { windowManager?.removeView(view) }
    }

    private fun openMomentumRoute(route: String) {
        runCatching {
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(ReminderCoordinator.EXTRA_ROUTE, route)
                },
            )
        }
    }

    private fun currentDateIso(): String =
        java.time.Instant.now().atZone(ZoneId.systemDefault()).toLocalDate().toString()

    override fun onInterrupt() {
        dismissOverlay("interrupted")
        cancelDeadline()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        dismissOverlay("unbound")
        cancelDeadline()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        dismissOverlay("destroyed")
        cancelDeadline()
        runCatching { screenOffReceiver?.let { unregisterReceiver(it) } }
        scope.cancel()
        instance = null
        super.onDestroy()
    }
}
