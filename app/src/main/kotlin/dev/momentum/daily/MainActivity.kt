package dev.momentum.daily

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.momentum.daily.core.design.components.WinCelebrationDialog
import dev.momentum.daily.core.design.theme.MomentumTheme
import dev.momentum.daily.core.platform.reminders.ReminderCoordinator
import dev.momentum.daily.feature.focus.FocusScreen
import dev.momentum.daily.feature.onboarding.OnboardingFlow
import dev.momentum.daily.feature.progress.ProgressScreen
import dev.momentum.daily.feature.projects.ProjectsScreen
import dev.momentum.daily.feature.settings.SettingsScreen
import dev.momentum.daily.feature.today.TodayScreen

enum class AppDestination(val label: String) {
    TODAY("Today"),
    PROJECTS("Projects"),
    FOCUS("Focus"),
    PROGRESS("Progress"),
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val pendingRoute = mutableStateOf<String?>(null)
    private val pendingSharedText = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()
            val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
            val capabilities by viewModel.capabilities.collectAsStateWithLifecycle()
            val celebration by viewModel.celebration.collectAsStateWithLifecycle()
            val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

            var selectedTab by rememberSaveable { mutableStateOf(AppDestination.TODAY) }
            var showSettings by rememberSaveable { mutableStateOf(false) }
            var showReplayTutorial by rememberSaveable { mutableStateOf(false) }
            var openBreakRequest by remember { mutableStateOf(false) }

            val notifLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) {
                viewModel.reconcileAndRefresh()
            }

            val requestNotificationsIfNeeded = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            // Route validated intents from widget / notifications / share sheet
            LaunchedEffect(pendingRoute.value) {
                when (pendingRoute.value) {
                    ReminderCoordinator.ROUTE_FOCUS -> {
                        selectedTab = AppDestination.FOCUS
                        showSettings = false
                    }
                    ReminderCoordinator.ROUTE_RECOVERY -> {
                        selectedTab = AppDestination.TODAY
                        showSettings = false
                        openBreakRequest = true
                    }
                    ReminderCoordinator.ROUTE_TODAY -> {
                        selectedTab = AppDestination.TODAY
                        showSettings = false
                    }
                }
                pendingRoute.value = null
            }

            LaunchedEffect(pendingSharedText.value) {
                if (!pendingSharedText.value.isNullOrBlank()) {
                    selectedTab = AppDestination.PROJECTS
                    showSettings = false
                }
            }

            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(errorMsg) {
                errorMsg?.let {
                    snackbarHostState.showSnackbar(it)
                    viewModel.clearError()
                }
            }

            MomentumTheme(
                appearanceMode = prefs.appearanceMode,
                reduceMotionPref = prefs.reduceMotion,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        !prefs.onboardingCompleted || showReplayTutorial -> {
                            OnboardingFlow(
                                isReplayOnly = showReplayTutorial,
                                onSaveInterestsDream = viewModel::saveOnboardingInterestsDream,
                                onPinExcludeAlternatives = viewModel::applyInitialRestPrefs,
                                onSaveFirstAction = viewModel::saveOnboardingFirstAction,
                                onFinishOnboarding = {
                                    if (showReplayTutorial) {
                                        showReplayTutorial = false
                                    } else {
                                        viewModel.finishOnboarding()
                                    }
                                },
                                onRequestNotifications = requestNotificationsIfNeeded,
                                onOpenDiagnostics = {
                                    viewModel.finishOnboarding()
                                    showSettings = true
                                },
                            )
                        }

                        showSettings -> {
                            Scaffold(
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                            ) { innerPadding ->
                                Box(modifier = Modifier.padding(innerPadding)) {
                                    SettingsScreen(
                                        dashboard = dashboard,
                                        prefs = prefs,
                                        capabilities = capabilities,
                                        protectionBridge = viewModel.protectionBridge,
                                        appDiscovery = viewModel.appDiscovery,
                                        exportManager = viewModel.exportManager,
                                        onBack = { showSettings = false },
                                        onReplayTutorial = { showReplayTutorial = true },
                                        onSetAppearance = viewModel::setAppearance,
                                        onSetReduceMotion = viewModel::setReduceMotion,
                                        onSetShowMascot = viewModel::setShowMascot,
                                        onSetShowStreak = viewModel::setShowStreak,
                                        onSetShowXp = viewModel::setShowXp,
                                        onSetGraceEnabled = viewModel::setGraceEnabled,
                                        onSetReminder = viewModel::setReminder,
                                        onRequestNotificationPermission = requestNotificationsIfNeeded,
                                        onSetEarnedEnabled = viewModel::setEarnedEntertainment,
                                        onSetBanditEnabled = viewModel::setBanditEnabled,
                                        onToggleAltExcluded = viewModel::toggleAltExcluded,
                                        onToggleAltPinned = viewModel::toggleAltPinned,
                                        onSaveAppGroup = viewModel::saveAppGroup,
                                        onDeleteAppGroup = viewModel::deleteAppGroup,
                                        onPauseProtectionOneHour = viewModel::pauseProtectionOneHour,
                                        onResumeProtection = viewModel::resumeProtection,
                                        onRecordConsent = viewModel::recordConsent,
                                        onClearBehaviorHistory = viewModel::clearBehaviorHistory,
                                        onResetSuggestions = viewModel::resetSuggestions,
                                        onEraseAllData = {
                                            viewModel.eraseAllData()
                                            showSettings = false
                                        },
                                    )
                                }
                            }
                        }

                        else -> {
                            Scaffold(
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                bottomBar = {
                                    NavigationBar {
                                        AppDestination.entries.forEach { dest ->
                                            NavigationBarItem(
                                                selected = selectedTab == dest,
                                                onClick = { selectedTab = dest },
                                                icon = {
                                                    Icon(
                                                        imageVector = when (dest) {
                                                            AppDestination.TODAY -> Icons.Rounded.Today
                                                            AppDestination.PROJECTS -> Icons.Rounded.FolderOpen
                                                            AppDestination.FOCUS -> Icons.Rounded.Timer
                                                            AppDestination.PROGRESS -> Icons.AutoMirrored.Rounded.TrendingUp
                                                        },
                                                        contentDescription = null,
                                                    )
                                                },
                                                label = { Text(dest.label) },
                                            )
                                        }
                                    }
                                },
                            ) { innerPadding ->
                                Box(modifier = Modifier.padding(innerPadding)) {
                                    Crossfade(
                                        targetState = selectedTab,
                                        animationSpec = tween(durationMillis = if (prefs.reduceMotion) 0 else 220),
                                        label = "tab_transition",
                                    ) { tab ->
                                    when (tab) {
                                        AppDestination.TODAY -> TodayScreen(
                                            dashboard = dashboard,
                                            prefs = prefs,
                                            capabilities = capabilities,
                                            planner = viewModel.nextActionPlanner,
                                            alternatives = viewModel.alternatives,
                                            onOpenDiagnostics = { showSettings = true },
                                            onOpenFocus = { selectedTab = AppDestination.FOCUS },
                                            onOpenCreateProject = { selectedTab = AppDestination.PROJECTS },
                                            onOpenBreakSheetRequest = openBreakRequest,
                                            onBreakSheetConsumed = { openBreakRequest = false },
                                            onSaveTaskOutput = viewModel::completeTaskOrQuickWin,
                                            onCompleteRecovery = viewModel::completeRecoveryBreak,
                                            onChangeEnergy = viewModel::setEnergy,
                                            onDismissGraceNotice = viewModel::dismissGraceNotice,
                                            onOpenSettings = { showSettings = true },
                                        )

                                        AppDestination.PROJECTS -> ProjectsScreen(
                                            dashboard = dashboard,
                                            incomingSharedText = pendingSharedText.value,
                                            onSharedTextConsumed = { pendingSharedText.value = null },
                                            onCreateFromPath = viewModel::createProjectFromPath,
                                            onCompleteTask = viewModel::completeTaskOrQuickWin,
                                            onAddTask = viewModel::addCustomTask,
                                            onSetProjectStatus = viewModel::setProjectStatus,
                                            onDeleteProject = viewModel::deleteProject,
                                            onMoveOrder = viewModel::moveProjectOrder,
                                            onSaveNotes = viewModel::saveProjectNotes,
                                            onSaveWatchToBuild = viewModel::saveWatchToBuild,
                                            onCompleteWatchToBuild = viewModel::completeWatchToBuild,
                                        )

                                        AppDestination.FOCUS -> FocusScreen(
                                            dashboard = dashboard,
                                            capabilities = capabilities,
                                            monoClock = viewModel.monoClock,
                                            bootProvider = viewModel.bootProvider,
                                            showMascot = prefs.showMascot,
                                            onPersistSnapshot = viewModel::persistFocusSnapshot,
                                            onFinishFocus = viewModel::finishFocus,
                                            onStopEarly = viewModel::stopFocusEarly,
                                            onOpenRecovery = {
                                                selectedTab = AppDestination.TODAY
                                                openBreakRequest = true
                                            },
                                        )

                                        AppDestination.PROGRESS -> ProgressScreen(
                                            dashboard = dashboard,
                                            prefs = prefs,
                                            capabilities = capabilities,
                                            onAddReward = viewModel::addReward,
                                            onMarkRewardEnjoyed = viewModel::markRewardEnjoyed,
                                            onReservePass = viewModel::reserveEntertainmentPass,
                                        )
                                    }
                                    }
                                }
                            }
                        }
                    }

                    // Once-only committed win celebration (never plays for failed or duplicate saves)
                    celebration?.let { win ->
                        WinCelebrationDialog(
                            streakBefore = win.streakBefore,
                            streakAfter = win.streakAfter,
                            summary = win.savedSummary,
                            xpAwarded = win.xpAwarded,
                            isFirstWinToday = win.isFirstWinToday,
                            milestoneDay = win.milestoneReached,
                            showMascot = prefs.showMascot,
                            onDismiss = viewModel::dismissCelebration,
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.reconcileAndRefresh()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        // Never allow an external intent to mint rewards directly (A35) — navigation hints only
        intent.getStringExtra(ReminderCoordinator.EXTRA_ROUTE)?.let { route ->
            pendingRoute.value = route
        }
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.take(8_000)?.let { text ->
                pendingSharedText.value = text
            }
        }
    }
}
