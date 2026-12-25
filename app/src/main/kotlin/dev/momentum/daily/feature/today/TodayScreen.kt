package dev.momentum.daily.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.momentum.daily.R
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

    val heroSceneRes = when {
        dashboard.activeFocus != null -> R.drawable.kite_scene_focus
        dashboard.milestonePendingDay != null || dashboard.earnedToday -> R.drawable.kite_scene_win
        dashboard.returningAfterGap || dashboard.graceUsedYesterday -> R.drawable.kite_scene_grace
        else -> R.drawable.kite_scene_morning
    }

    val isPaused = prefs.pausedUntilWallMs != null && prefs.pausedUntilWallMs > System.currentTimeMillis()
    val statusLabel = if (isPaused) "Paused" else capabilities.effectiveStatusLabel

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Top Header: Date + Brand + Protection pill + Settings gear
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = todayLabel.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.secondaryInk,
                )
                Text(
                    text = "Momentum",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProtectionStatusChip(
                    label = statusLabel,
                    needsAttention = statusLabel == "Needs attention",
                    isActive = capabilities.canPauseAutomatically && !isPaused,
                    onClick = onOpenDiagnostics,
                )
                Surface(
                    shape = CircleShape,
                    color = ext.elevated,
                    border = BorderStroke(1.2.dp, ext.border),
                ) {
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // One-time quiet grace explanation banner
        dashboard.graceNoticePendingSeq?.let { seq ->
            StaggeredEntrance(delayMillis = 20) {
                CalmCard(
                    containerColor = ext.quietContainer,
                    borderColor = ext.quietLip,
                    lipColor = ext.quietLip,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.Cloud, contentDescription = null, tint = ext.onQuietContainer)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Your streak is safe", style = MaterialTheme.typography.titleMedium, color = ext.onQuietContainer)
                            Text(
                                "One free grace day protected yesterday. Replenishes after 7 earned days.",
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
        }

        // SHOWSTOPPER Illustrated Kite Sky Hero Card with Constellation 7-day strip!
        StaggeredEntrance(delayMillis = 40) {
            CalmCard(
                contentPadding = PaddingValues(0.dp),
                lipColor = if (ext.isDark) Color(0xFF0A162B) else Color(0xFF163268),
                borderColor = if (ext.isDark) Color(0xFF284878) else Color(0xFF2B529E),
                lipHeight = 5.dp,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 248.dp)
                        .background(Color(0xFF142A54)),
                ) {
                    if (prefs.showMascot) {
                        Image(
                            painter = painterResource(heroSceneRes),
                            contentDescription = "Kite companion soaring through the sky",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                    // Smooth contrast scrim across bottom half so white/gold typography always pops!
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.42f to Color(0x330C1A38),
                                    0.78f to Color(0xCC0D1D3D),
                                    1f to Color(0xEC0C1933),
                                ),
                            ),
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Status pill top-left
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (dashboard.earnedToday) MomentumPalette.WarmGold else Color(0x550E1F42),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = if (dashboard.earnedToday) Icons.Rounded.Star else Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (dashboard.earnedToday) MomentumPalette.WarmGoldInk else MomentumPalette.WarmGoldBright,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = when {
                                            dashboard.earnedToday -> "Done today"
                                            dashboard.returningAfterGap -> "Welcome back"
                                            !dashboard.projection.hasHistory -> "Day one ready"
                                            else -> "One small win"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (dashboard.earnedToday) MomentumPalette.WarmGoldInk else Color.White,
                                    )
                                }
                            }
                            if (prefs.showXpAndSkills && dashboard.totalXp > 0) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0x660E1F42),
                                ) {
                                    Text(
                                        text = "${dashboard.totalXp} XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MomentumPalette.WarmGoldBright,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(64.dp))

                        if (prefs.showStreak) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "${dashboard.projection.currentStreak}",
                                    style = TabularNumberStyle.copy(fontSize = 46.sp, fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                )
                                Column(modifier = Modifier.padding(bottom = 8.dp)) {
                                    Text(
                                        text = if (dashboard.projection.currentStreak == 1) "day streak" else "day streak",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "${dashboard.projection.totalActiveDays} active · ${dashboard.projection.totalProtectedDays} protected",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.8f),
                                    )
                                }
                            }
                        }

                        if (dashboard.sevenDayStrip.isNotEmpty() && prefs.showStreak) {
                            SevenDayStrip(entries = dashboard.sevenDayStrip, onDarkSurface = true)
                        }
                    }
                }
            }
        }

        // Active Focus banner
        dashboard.activeFocus?.let { active ->
            StaggeredEntrance(delayMillis = 80) {
                CalmCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    onClick = onOpenFocus,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SESSION IN PROGRESS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(active.label, style = MaterialTheme.typography.titleMedium)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                    }
                }
            }
        }

        // Primary Next Action Card (tactile, unmistakable focus)
        val nextTask = dashboard.nextTask
        StaggeredEntrance(delayMillis = 100) {
            when {
                dashboard.earnedToday -> {
                    val lastToday = dashboard.todayCompletions.lastOrNull()
                    CalmCard(
                        containerColor = ext.quietContainer.copy(alpha = 0.65f),
                        borderColor = ext.quietLip,
                        lipColor = ext.quietLip,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(ext.quietAction, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Text("Saved for today", style = MaterialTheme.typography.titleMedium, color = ext.onQuietContainer)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = lastToday?.summary ?: "Your action is safely stored.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (nextTask != null) {
                            Spacer(Modifier.height(14.dp))
                            PrimaryActionButton(
                                text = "Optional: ${nextTask.title}",
                                onClick = { showTaskDialog = true },
                                containerColor = ext.elevated,
                                lipColor = ext.cardLip,
                                contentColor = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                nextTask != null -> {
                    CalmCard(lipHeight = 4.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "NEXT STEP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = "${nextTask.estimatedMinutes} min · ${nextTask.energy.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.secondaryInk,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(nextTask.title, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(nextTask.actionVerb, style = MaterialTheme.typography.bodyLarge, color = ext.secondaryInk)
                        Spacer(Modifier.height(18.dp))
                        PrimaryActionButton(
                            text = "Write & finish step",
                            onClick = { showTaskDialog = true },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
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
                    CalmCard(lipHeight = 4.dp) {
                        Text("Start with one tiny win", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Try a two-minute action right now, or pick a finite project path.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = ext.secondaryInk,
                        )
                        Spacer(Modifier.height(16.dp))
                        PrimaryActionButton(
                            text = "Try a 2-minute activity",
                            onClick = { showTaskDialog = true },
                        )
                        Spacer(Modifier.height(6.dp))
                        TextButton(onClick = onOpenCreateProject, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Text("Browse 8 starter paths")
                        }
                    }
                }
            }
        }

        // Tactile teal "I need a break" card — always visible above the fold!
        StaggeredEntrance(delayMillis = 160) {
            CalmCard(
                containerColor = ext.quietAction,
                borderColor = ext.quietAction,
                lipColor = ext.quietActionLip,
                lipHeight = 4.dp,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                onClick = { showBreakSheet = true },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color.White.copy(alpha = 0.2f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.SelfImprovement, contentDescription = null, tint = Color.White)
                        }
                        Column {
                            Text("I need a break", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Quiet, seated, screen-free options", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.88f))
                        }
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color.White)
                }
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
                // Cozy twilight banner inside Recovery sheet
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(20.dp)),
                ) {
                    Image(
                        painter = painterResource(R.drawable.kite_scene_evening),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xC00B1733)))),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                    ) {
                        Text("What do you need right now?", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("Rest counts. Quiet, screen-free options always included.", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                    }
                }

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
                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(
                                        "${item.activity.minutes} min",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(item.activity.description, style = MaterialTheme.typography.bodyMedium, color = MomentumThemeAccess.colors.secondaryInk)
                            Spacer(Modifier.height(4.dp))
                            Text(item.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            } else {
                val alt = chosenAlt!!
                KiteCompanion(pose = KitePose.RESTING, size = 96.dp, modifier = Modifier.align(Alignment.CenterHorizontally))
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
