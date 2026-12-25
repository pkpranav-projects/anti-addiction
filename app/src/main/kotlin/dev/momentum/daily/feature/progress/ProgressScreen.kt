package dev.momentum.daily.feature.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.momentum.daily.core.data.prefs.UserPreferences
import dev.momentum.daily.core.data.repo.MomentumDashboardData
import dev.momentum.daily.core.data.repo.toDomain
import dev.momentum.daily.core.design.components.CalmCard
import dev.momentum.daily.core.design.components.PrimaryActionButton
import dev.momentum.daily.core.design.components.SectionHeading
import dev.momentum.daily.core.design.components.SevenDayStrip
import dev.momentum.daily.core.design.theme.MomentumPalette
import dev.momentum.daily.core.design.theme.MomentumThemeAccess
import dev.momentum.daily.core.design.theme.TabularNumberStyle
import dev.momentum.domain.metrics.MetricsCalculator
import dev.momentum.domain.rewards.RewardShelfStatus
import dev.momentum.domain.rewards.RewardTargetType
import dev.momentum.domain.session.ProtectionCapabilities

@Composable
fun ProgressScreen(
    dashboard: MomentumDashboardData,
    prefs: UserPreferences,
    capabilities: ProtectionCapabilities,
    onAddReward: (String, Int, RewardTargetType) -> Unit,
    onMarkRewardEnjoyed: (String) -> Unit,
    onReservePass: (Int) -> Unit,
) {
    var selectedRange by remember { mutableIntStateOf(0) } // 0 Week, 1 Month, 2 All
    var showAddRewardDialog by remember { mutableStateOf(false) }
    var passConfirmMinutes by remember { mutableStateOf<Int?>(null) }

    val ext = MomentumThemeAccess.colors
    val metrics = remember(dashboard.sessionOutcomes, dashboard.recentSlices, dashboard.feedbackRecords, capabilities) {
        MetricsCalculator.compute(
            outcomes = dashboard.sessionOutcomes.map { it.toDomain() },
            slices = dashboard.recentSlices,
            feedback = dashboard.feedbackRecords.map { it.toDomain() },
            totalBreaksShown = dashboard.sessionOutcomes.count { it.kind == "BREAK" },
            usageCoverageAvailable = capabilities.canQueryUsage || capabilities.canPauseAutomatically,
        )
    }

    val focusedMinutes = remember(dashboard.sessionOutcomes, selectedRange) {
        val cutoff = when (selectedRange) {
            0 -> System.currentTimeMillis() - 7L * 86_400_000L
            1 -> System.currentTimeMillis() - 30L * 86_400_000L
            else -> 0L
        }
        dashboard.sessionOutcomes
            .filter { it.kind == "FOCUS" && it.endedAtUtcMs >= cutoff }
            .sumOf { it.observedActiveSeconds } / 60
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionHeading("Progress")

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Week", "Month", "All time").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = selectedRange == idx,
                    onClick = { selectedRange = idx },
                    shape = SegmentedButtonDefaults.itemShape(idx, 3),
                    icon = {},
                ) { Text(label, maxLines = 1) }
            }
        }

        // Streak & calendar summary card (illustrated midnight-sky header!)
        if (prefs.showStreak) {
            CalmCard(
                contentPadding = PaddingValues(0.dp),
                lipColor = if (ext.isDark) androidx.compose.ui.graphics.Color(0xFF0A162B) else androidx.compose.ui.graphics.Color(0xFF163268),
                borderColor = androidx.compose.ui.graphics.Color(0xFF2B529E),
                lipHeight = 4.dp,
            ) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.fillMaxWidth().background(MomentumPalette.EveningSkyBrush),
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MetricStatDark("Current streak", "${dashboard.projection.currentStreak}")
                            MetricStatDark("Best streak", "${dashboard.projection.bestStreak}")
                            MetricStatDark("Active days", "${dashboard.projection.totalActiveDays}")
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Grace days available: ${dashboard.projection.graceAvailable} · Used so far: ${dashboard.projection.totalProtectedDays}",
                            style = MaterialTheme.typography.labelSmall,
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f),
                        )
                        if (dashboard.sevenDayStrip.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            SevenDayStrip(dashboard.sevenDayStrip, onDarkSurface = true)
                        }
                    }
                }
            }
        }

        // Focused minutes bar + honest coverage note
        CalmCard {
            Text("Focus & session observations", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricStat("Focused min", "$focusedMinutes")
                MetricStat("Intention met", "${metrics.intentionSuccessCount}/${metrics.intentionSuccessDenominator}")
                MetricStat("Overrides", "${metrics.overrideCount}")
            }
            Spacer(Modifier.height(10.dp))
            // Visual bar chart paired with readable summary (Section 04)
            val focusBarRatio = (focusedMinutes.toFloat() / 120f).coerceIn(0f, 1f)
            Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                drawRoundRect(ext.subtleSurface, Offset.Zero, size, CornerRadius(6.dp.toPx(), 6.dp.toPx()))
                if (focusBarRatio > 0f) {
                    drawRoundRect(
                        MomentumPalette.KiteCobalt,
                        Offset.Zero,
                        Size(size.width * focusBarRatio, size.height),
                        CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = metrics.coverageNote,
                style = MaterialTheme.typography.labelSmall,
                color = ext.secondaryInk,
            )
            metrics.medianOverrunSeconds?.let { ov ->
                Text("Median overrun: ${ov}s (n=${metrics.overrunSampleCount})", style = MaterialTheme.typography.labelSmall, color = ext.secondaryInk)
            }
            metrics.topFeedbackSummary?.let { fb ->
                Text(fb, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
        }

        // XP & skill progress (hideable independently per Section 12 & A33)
        if (prefs.showXpAndSkills) {
            CalmCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Practice XP & skills", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${dashboard.totalXp} XP",
                        style = TabularNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    "1 level per 250 XP. Reflects recorded practice only, never competence or certification.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.secondaryInk,
                )
                Spacer(Modifier.height(10.dp))
                if (dashboard.skills.isEmpty()) {
                    Text("Complete a task or focus session to record your first practice points.", style = MaterialTheme.typography.bodyMedium, color = ext.secondaryInk)
                } else {
                    dashboard.skills.forEach { sk ->
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${sk.skillTag} · Lv ${sk.level}", style = MaterialTheme.typography.bodyMedium)
                                Text("${sk.xpIntoCurrentLevel}/${sk.xpPerLevel} XP", style = MaterialTheme.typography.labelSmall, color = ext.secondaryInk)
                            }
                            LinearProgressIndicator(
                                progress = { sk.xpIntoCurrentLevel.toFloat() / sk.xpPerLevel },
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                            )
                        }
                    }
                }
            }
        }

        // Optional Earned Entertainment balance (disabled by default!)
        if (prefs.earnedEntertainmentEnabled && dashboard.entertainmentBalance != null) {
            val bal = dashboard.entertainmentBalance
            CalmCard {
                Text("Earned entertainment (optional)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Available today: ${bal.availableSeconds / 60} min · Accrued: ${bal.accruedSeconds / 60}m · Spent: ${bal.spentSeconds / 60}m · Expired: ${bal.expiredSeconds / 60}m",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.secondaryInk,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Rate: 5 earned min per full 15 active focus min (cap ${prefs.earnedDailyCapMinutes} min/day). Carryover off by default.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.secondaryInk,
                )
                if (bal.availableSeconds >= 300) {
                    Spacer(Modifier.height(10.dp))
                    FilledTonalButton(onClick = { passConfirmMinutes = 5 }) {
                        Text("Use a 5-min earned pass")
                    }
                }
            }
        }

        // Real-world Reward Shelf
        CalmCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Real-world reward shelf", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { showAddRewardDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add personal treat")
                }
            }
            if (dashboard.rewardShelf.isEmpty()) {
                Text(
                    "Define your own occasional treats (e.g., movie night after 4 small actions). No points store or randomness.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.secondaryInk,
                )
            } else {
                dashboard.rewardShelf.forEach { item ->
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${item.currentCount}/${item.targetCount} ${item.targetType.name.lowercase().replace('_', ' ')}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.secondaryInk,
                            )
                        }
                        when (item.status) {
                            RewardShelfStatus.AVAILABLE -> FilledTonalButton(onClick = { onMarkRewardEnjoyed(item.id) }) {
                                Text("Mark enjoyed")
                            }
                            RewardShelfStatus.ENJOYED -> Icon(Icons.Rounded.CheckCircle, contentDescription = "Enjoyed", tint = MaterialTheme.colorScheme.primary)
                            RewardShelfStatus.IN_PROGRESS -> Icon(Icons.Rounded.Star, contentDescription = null, tint = MomentumPalette.WarmGold)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (showAddRewardDialog) {
        var title by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("4") }
        var type by remember { mutableStateOf(RewardTargetType.SMALL_ACTIONS) }
        AlertDialog(
            onDismissRequest = { showAddRewardDialog = false },
            title = { Text("Add a personal treat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it.take(60) }, label = { Text("Treat (e.g., Movie night)") })
                    OutlinedTextField(value = target, onValueChange = { target = it.filter { c -> c.isDigit() }.take(2) }, label = { Text("Target count") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RewardTargetType.entries.forEach { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = { type = t },
                                label = { Text(t.name.lowercase().substringBefore('_').replaceFirstChar { it.uppercase() }) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(enabled = title.trim().isNotEmpty(), onClick = {
                    onAddReward(title.trim(), (target.toIntOrNull() ?: 4).coerceIn(1, 50), type)
                    showAddRewardDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddRewardDialog = false }) { Text("Cancel") } },
        )
    }

    passConfirmMinutes?.let { mins ->
        AlertDialog(
            onDismissRequest = { passConfirmMinutes = null },
            title = { Text("Start $mins-minute earned pass?") },
            text = {
                Text("Reserves $mins minutes from today's earned balance. You can cancel anytime; unused balance expires at midnight.")
            },
            confirmButton = {
                Button(onClick = { onReservePass(mins); passConfirmMinutes = null }) { Text("Confirm pass") }
            },
            dismissButton = { TextButton(onClick = { passConfirmMinutes = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun MetricStat(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = TabularNumberStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = MomentumThemeAccess.colors.secondaryInk)
    }
}

@Composable
private fun MetricStatDark(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = TabularNumberStyle.copy(fontSize = 28.sp, fontWeight = FontWeight.ExtraBold),
            color = androidx.compose.ui.graphics.Color.White,
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.78f))
    }
}
