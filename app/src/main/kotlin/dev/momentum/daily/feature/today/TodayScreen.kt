package dev.momentum.daily.feature.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.momentum.daily.core.data.prefs.UserPreferences
import dev.momentum.daily.core.data.repo.MomentumDashboardData
import dev.momentum.daily.core.design.artwork.KiteCompanion
import dev.momentum.daily.core.design.artwork.KitePose
import dev.momentum.daily.core.design.components.*
import dev.momentum.daily.core.design.theme.MomentumPalette
import dev.momentum.daily.core.design.theme.MomentumThemeAccess
import dev.momentum.daily.core.design.theme.TabularNumberStyle
import dev.momentum.domain.personalization.AlternativeActivity
import dev.momentum.domain.personalization.FeedbackVote
import dev.momentum.domain.personalization.NextActionPlanner
import dev.momentum.domain.personalization.StatedNeed
import dev.momentum.domain.planner.EnergyBand
import dev.momentum.domain.planner.ProjectTask
import dev.momentum.domain.session.ProtectionCapabilities
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    dashboard: MomentumDashboardData,
    prefs: UserPreferences,
    capabilities: ProtectionCapabilities,
    planner: NextActionPlanner,
    alternatives: List<AlternativeActivity>,
    onOpenDiagnostics: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenCreateProject: () -> Unit,
    onOpenBreakSheetRequest: Boolean,
    onBreakSheetConsumed: () -> Unit,
    onSaveTaskOutput: (task: ProjectTask?, output: String, isPrivateOffline: Boolean) -> Unit,
    onCompleteRecovery: (alt: AlternativeActivity, vote: FeedbackVote?) -> Unit,
    onChangeEnergy: (EnergyBand) -> Unit,
    onDismissGraceNotice: (Long) -> Unit,
    onOpenSettings: () -> Unit,
) {
    var showTaskDialog by remember { mutableStateOf(false) }
    var showBreakSheet by remember { mutableStateOf(false) }
    var showEnergySheet by remember { mutableStateOf(false) }

    LaunchedEffect(onOpenBreakSheetRequest) {
        if (onOpenBreakSheetRequest) {
            showBreakSheet = true
            onBreakSheetConsumed()
        }
    }

    val ext = MomentumThemeAccess.colors
    val todayLabel = remember(dashboard.today?.localDateIso) {
        val date = dashboard.today?.localDate ?: LocalDate.now()
        date.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))
    }

    val kitePose = when {
        dashboard.activeFocus != null -> KitePose.CONCENTRATED
        dashboard.milestonePendingDay != null -> KitePose.MILESTONE
        dashboard.earnedToday -> KitePose.PROUD
        dashboard.returningAfterGap -> KitePose.WELCOMING
        dashboard.graceUsedYesterday -> KitePose.GRACE_CLOUD
        !dashboard.projection.hasHistory -> KitePose.PEEKING
        else -> KitePose.CURIOUS
    }

    val isPaused = prefs.pausedUntilWallMs != null && prefs.pausedUntilWallMs > System.currentTimeMillis()
    val statusLabel = when {
        isPaused -> "Paused"
        else -> capabilities.effectiveStatusLabel
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Top row: Local date + Protection indicator + Settings icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = todayLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.secondaryInk,
                )
                Text(
                    text = "Momentum",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ProtectionStatusChip(
                    label = statusLabel,
                    needsAttention = statusLabel == "Needs attention",
                    isActive = capabilities.canPauseAutomatically && !isPaused,
                    onClick = onOpenDiagnostics,
                )
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                }
            }
        }

        // One-time quiet grace explanation banner
        dashboard.graceNoticePendingSeq?.let { seq ->
            CalmCard(
                containerColor = ext.quietContainer,
                contentPadding = PaddingValues(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Cloud, contentDescription = null, tint = ext.onQuietContainer)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Your streak is safe", style = MaterialTheme.typography.titleMedium, color = ext.onQuietContainer)
                        Text(
                            "One free grace credit protected yesterday. Next one replenishes after 7 earned days.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.onQuietContainer,
                        )
                    }
                    TextButton(onClick = { onDismissGraceNotice(seq) }) {
                        Text("Got it", color = ext.onQuietContainer)
                    }
                }
            }
        }

        // Hero card: Kite + Streak count + 7-day strip
        CalmCard(contentPadding = PaddingValues(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (prefs.showMascot) {
                    KiteCompanion(pose = kitePose, size = 96.dp)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (prefs.showStreak) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${dashboard.projection.currentStreak}",
                                style = TabularNumberStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (dashboard.projection.currentStreak == 1) "day" else "days",
                                style = MaterialTheme.typography.titleMedium,
                                color = ext.secondaryInk,
                                modifier = Modifier.padding(bottom = 5.dp),
                            )
                        }
                        Text(
                            text = "${dashboard.projection.totalActiveDays} active · ${dashboard.projection.totalProtectedDays} protected",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.secondaryInk,
                        )
                    }
                    Text(
                        text = when {
                            dashboard.earnedToday -> "Done for today"
                            dashboard.returningAfterGap -> "Welcome back. Pick up where you left off."
                            !dashboard.projection.hasHistory -> "Ready for day one"
                            else -> "One small action counts"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (dashboard.sevenDayStrip.isNotEmpty() && prefs.showStreak) {
                Spacer(Modifier.height(16.dp))
                SevenDayStrip(entries = dashboard.sevenDayStrip)
            }
        }

        // Active Focus banner takes precedence when a timer is running
        dashboard.activeFocus?.let { active ->
            CalmCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                onClick = onOpenFocus,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Session in progress", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(active.label, style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = onOpenFocus) { Text("Resume") }
                }
            }
        }

        // Primary next action card
        val nextTask = dashboard.nextTask
        when {
            dashboard.earnedToday -> {
                val lastToday = dashboard.todayCompletions.lastOrNull()
                CalmCard(containerColor = ext.quietContainer.copy(alpha = 0.55f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ext.onQuietContainer)
                        Text("Done for today", style = MaterialTheme.typography.titleMedium, color = ext.onQuietContainer)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = lastToday?.summary ?: "Your action is saved.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (nextTask != null) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { showTaskDialog = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text("Optional extra step: ${nextTask.title}")
                        }
                    }
                }
            }
            nextTask != null -> {
                CalmCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "YOUR NEXT STEP",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "${nextTask.estimatedMinutes} min · ${nextTask.energy.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.secondaryInk,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(nextTask.title, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(nextTask.actionVerb, style = MaterialTheme.typography.bodyLarge, color = ext.secondaryInk)
                    Spacer(Modifier.height(16.dp))
                    PrimaryActionButton(
                        text = "Write & finish step",
                        onClick = { showTaskDialog = true },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(onClick = { showEnergySheet = true }) {
                            Text("Energy: ${prefs.selectedEnergy.label}")
                        }
                        TextButton(onClick = onOpenFocus) {
                            Text("Start focus timer")
                        }
                    }
                }
            }
            else -> {
                CalmCard {
                    Text("No active project yet", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Try a two-minute quick action now, or pick a small project path.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = ext.secondaryInk,
                    )
                    Spacer(Modifier.height(14.dp))
                    PrimaryActionButton(
                        text = "Try a 2-minute activity",
                        onClick = { showTaskDialog = true },
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = onOpenCreateProject, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text("Choose a project")
                    }
                }
            }
        }

        // Always visible without scrolling: "I need a break" (Section 04)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable { showBreakSheet = true },
            shape = RoundedCornerShape(18.dp),
            color = ext.quietContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.SelfImprovement, contentDescription = null, tint = ext.onQuietContainer)
                    Column {
                        Text("I need a break", style = MaterialTheme.typography.titleMedium, color = ext.onQuietContainer)
                        Text("Quiet, seated, screen-free options", style = MaterialTheme.typography.labelSmall, color = ext.onQuietContainer.copy(alpha = 0.85f))
                    }
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ext.onQuietContainer)
            }
        }

        Spacer(Modifier.height(12.dp))
    }

    if (showTaskDialog) {
        CompleteStepDialog(
            task = dashboard.nextTask,
            onDismiss = { showTaskDialog = false },
            onSave = { output, isOffline ->
                onSaveTaskOutput(dashboard.nextTask, output, isOffline)
                showTaskDialog = false
            },
        )
    }

    if (showBreakSheet) {
        RecoveryBreakSheet(
            planner = planner,
            alternatives = alternatives,
            prefs = dashboard.alternativePrefs,
            energy = prefs.selectedEnergy,
            onDismiss = { showBreakSheet = false },
            onComplete = { alt, vote ->
                onCompleteRecovery(alt, vote)
                showBreakSheet = false
            },
        )
    }

    if (showEnergySheet) {
        AlertDialog(
            onDismissRequest = { showEnergySheet = false },
            title = { Text("Current energy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EnergyBand.entries.forEach { band ->
                        FilterChip(
                            selected = prefs.selectedEnergy == band,
                            onClick = {
                                onChangeEnergy(band)
                                showEnergySheet = false
                            },
                            label = { Text(band.label) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showEnergySheet = false }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun CompleteStepDialog(
    task: ProjectTask?,
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(task?.title ?: "Two-minute quick win") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    task?.actionVerb ?: "Write one short thought, idea, or next concrete action you completed.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                task?.smallerAlternative?.let { smaller ->
                    Text("Smaller option: $smaller", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it.take(500)
                        error = null
                    },
                    label = { Text(task?.expectedOutput ?: "Your saved result") },
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (text.trim().isEmpty()) {
                    error = "Write a brief result, or tap 'I did this offline'."
                } else {
                    onSave(text.trim(), false)
                }
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onSave("Completed privately offline", true) }) {
                    Text("I did this offline")
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecoveryBreakSheet(
    planner: NextActionPlanner,
    alternatives: List<AlternativeActivity>,
    prefs: dev.momentum.domain.personalization.AlternativePreferenceState,
    energy: EnergyBand,
    onDismiss: () -> Unit,
    onComplete: (AlternativeActivity, FeedbackVote?) -> Unit,
) {
    var selectedNeed by remember { mutableStateOf<StatedNeed?>(StatedNeed.TIRED) }
    var chosenAlt by remember { mutableStateOf<AlternativeActivity?>(null) }
    var showFeedback by remember { mutableStateOf(false) }

    val ranked = remember(alternatives, prefs, selectedNeed, energy) {
        planner.rank(alternatives, prefs, selectedNeed, energy, limit = 5)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!showFeedback) {
                Text("What do you need right now?", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Rest counts. Always includes a quiet, screen-free option.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MomentumThemeAccess.colors.secondaryInk,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatedNeed.entries.take(6).forEach { need ->
                        FilterChip(
                            selected = selectedNeed == need,
                            onClick = { selectedNeed = need },
                            label = { Text(need.label) },
                        )
                    }
                }
                if (ranked.isEmpty()) {
                    planner.fallbackQuietOption(prefs.excludedIds)?.let { fallback ->
                        CalmCard(onClick = { chosenAlt = fallback; showFeedback = true }) {
                            Text(fallback.title, style = MaterialTheme.typography.titleMedium)
                            Text(fallback.description, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    ranked.forEach { item ->
                        CalmCard(
                            contentPadding = PaddingValues(16.dp),
                            onClick = {
                                chosenAlt = item.activity
                                showFeedback = true
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(item.activity.title, style = MaterialTheme.typography.titleMedium)
                                Text("${item.activity.minutes} min", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(item.activity.description, style = MaterialTheme.typography.bodyMedium, color = MomentumThemeAccess.colors.secondaryInk)
                            Spacer(Modifier.height(4.dp))
                            Text(item.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            } else {
                val alt = chosenAlt!!
                KiteCompanion(pose = KitePose.RESTING, size = 76.dp, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text(alt.title, style = MaterialTheme.typography.headlineSmall)
                Text(alt.description, style = MaterialTheme.typography.bodyLarge, color = MomentumThemeAccess.colors.secondaryInk)
                Spacer(Modifier.height(8.dp))
                Text("Did this help? (Optional)", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FeedbackVote.entries.forEach { vote ->
                        OutlinedButton(
                            onClick = { onComplete(alt, vote) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                        ) {
                            Text(
                                when (vote) {
                                    FeedbackVote.YES -> "Yes"
                                    FeedbackVote.A_LITTLE -> "A little"
                                    FeedbackVote.NO -> "No"
                                    FeedbackVote.SKIP -> "Skip"
                                },
                                maxLines = 1,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
                PrimaryActionButton(
                    text = "I completed this break",
                    onClick = { onComplete(alt, null) },
                )
            }
        }
    }
}
