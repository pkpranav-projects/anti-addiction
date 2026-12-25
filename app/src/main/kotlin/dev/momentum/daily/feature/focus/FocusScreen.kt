package dev.momentum.daily.feature.focus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.momentum.daily.core.data.db.ActiveFocusSnapshotEntity
import dev.momentum.daily.core.data.repo.MomentumDashboardData
import dev.momentum.daily.core.design.artwork.KiteCompanion
import dev.momentum.daily.core.design.artwork.KitePose
import dev.momentum.daily.core.design.components.CalmCard
import dev.momentum.daily.core.design.components.PrimaryActionButton
import dev.momentum.daily.core.design.components.SectionHeading
import dev.momentum.daily.core.design.theme.MomentumPalette
import dev.momentum.daily.core.design.theme.MomentumThemeAccess
import dev.momentum.daily.core.design.theme.TabularNumberStyle
import dev.momentum.domain.session.ProtectionCapabilities
import dev.momentum.domain.time.BootIdentityProvider
import dev.momentum.domain.time.MonotonicClock
import kotlinx.coroutines.delay
import java.util.UUID

@Composable
fun FocusScreen(
    dashboard: MomentumDashboardData,
    capabilities: ProtectionCapabilities,
    monoClock: MonotonicClock,
    bootProvider: BootIdentityProvider,
    showMascot: Boolean,
    onPersistSnapshot: (ActiveFocusSnapshotEntity) -> Unit,
    onFinishFocus: (sessionId: String, label: String, plannedSec: Int, activeSec: Int, projectId: String?, taskId: String?, note: String) -> Unit,
    onStopEarly: (sessionId: String, label: String, plannedSec: Int, activeSec: Int, projectId: String?, taskId: String?) -> Unit,
    onOpenRecovery: () -> Unit,
) {
    val active = dashboard.activeFocus
    var selectedMinutes by remember { mutableIntStateOf(15) }
    var customMinutesText by remember { mutableStateOf("") }
    var selectedProjectId by remember { mutableStateOf<String?>(dashboard.nextTask?.projectId) }
    var minimalMode by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }

    // Manual shared break simulator / timer (Section 02 demo: 3m app A + 2m app B = 5m break!)
    var showSharedBreakDemo by remember { mutableStateOf(false) }

    val ext = MomentumThemeAccess.colors
    val presets = listOf(2, 5, 10, 15, 25, 40, 60)

    // Recompute live elapsed strictly from monotonic anchor & matching bootId
    var nowMonoMs by remember { mutableLongStateOf(monoClock.elapsedRealtimeMs()) }
    LaunchedEffect(active?.sessionId, active?.isPaused) {
        if (active != null && !active.isPaused) {
            while (true) {
                nowMonoMs = monoClock.elapsedRealtimeMs()
                delay(500L)
            }
        }
    }

    val currentBoot = bootProvider.bootId()
    val runningExtraSec = if (active != null && !active.isPaused && active.bootId == currentBoot && active.runningSinceMonoMs != null) {
        ((nowMonoMs - active.runningSinceMonoMs).coerceAtLeast(0L) / 1000L).toInt()
    } else 0
    val elapsedSec = (active?.accumulatedActiveSeconds ?: 0) + runningExtraSec
    val remainingSec = if (active != null) (active.plannedSeconds - elapsedSec).coerceAtLeast(0) else selectedMinutes * 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionHeading("Focus")
            if (active != null) {
                TextButton(onClick = { minimalMode = !minimalMode }) {
                    Text(if (minimalMode) "Show details" else "Minimal")
                }
            }
        }

        if (active == null) {
            // Illustrated focus hero banner
            CalmCard(
                contentPadding = PaddingValues(0.dp),
                lipColor = if (ext.isDark) androidx.compose.ui.graphics.Color(0xFF0A162B) else androidx.compose.ui.graphics.Color(0xFF163268),
                borderColor = androidx.compose.ui.graphics.Color(0xFF2B529E),
                lipHeight = 4.dp,
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(dev.momentum.daily.R.drawable.kite_scene_focus),
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color(0xD00B1C3D)),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart).padding(18.dp),
                    ) {
                        Text(
                            "Steady glide",
                            style = MaterialTheme.typography.headlineSmall,
                            color = androidx.compose.ui.graphics.Color.White,
                        )
                        Text(
                            "2+ active minutes with a brief note counts for today.",
                            style = MaterialTheme.typography.labelSmall,
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
            }

            CalmCard(lipHeight = 4.dp) {
                Text("Planned focus session", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                // Preset duration chips (2, 5, 10, 15, 25, 40, 60 min)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.take(4).forEach { m ->
                        FilterChip(
                            selected = selectedMinutes == m && customMinutesText.isBlank(),
                            onClick = { selectedMinutes = m; customMinutesText = "" },
                            label = { Text("${m}m") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.drop(4).forEach { m ->
                        FilterChip(
                            selected = selectedMinutes == m && customMinutesText.isBlank(),
                            onClick = { selectedMinutes = m; customMinutesText = "" },
                            label = { Text("${m}m") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = customMinutesText,
                    onValueChange = {
                        val clean = it.filter { c -> c.isDigit() }.take(3)
                        customMinutesText = clean
                        clean.toIntOrNull()?.coerceIn(1, 180)?.let { parsed -> selectedMinutes = parsed }
                    },
                    label = { Text("Custom minutes (1–180)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (dashboard.projects.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Optional project", style = MaterialTheme.typography.labelMedium, color = ext.secondaryInk)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        dashboard.projects.take(2).forEach { p ->
                            FilterChip(
                                selected = selectedProjectId == p.id,
                                onClick = { selectedProjectId = if (selectedProjectId == p.id) null else p.id },
                                label = {
                                    Text(
                                        text = p.title,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Surface(color = ext.subtleSurface, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        text = if (capabilities.canPauseAutomatically) {
                            "Assisted pause is active for your selected app groups during focus."
                        } else {
                            "Manual timer mode: no other apps are blocked. You can still stay focused calmly."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.secondaryInk,
                        modifier = Modifier.padding(12.dp),
                    )
                }

                Spacer(Modifier.height(16.dp))
                PrimaryActionButton(
                    text = "Start $selectedMinutes-minute session",
                    onClick = {
                        val project = dashboard.projects.firstOrNull { it.id == selectedProjectId }
                        val label = project?.title ?: "$selectedMinutes-min focus"
                        val mono = monoClock.elapsedRealtimeMs()
                        val wall = System.currentTimeMillis()
                        onPersistSnapshot(
                            ActiveFocusSnapshotEntity(
                                sessionId = "focus-${UUID.randomUUID().toString().take(8)}",
                                kind = "FOCUS",
                                label = label,
                                projectId = project?.id,
                                taskId = dashboard.nextTask?.takeIf { it.projectId == project?.id }?.id,
                                selectedGroupIdsCsv = "",
                                plannedSeconds = selectedMinutes * 60,
                                accumulatedActiveSeconds = 0,
                                runningSinceMonoMs = mono,
                                runningSinceWallMs = wall,
                                bootId = currentBoot,
                                isPaused = false,
                                updatedAtUtcMs = wall,
                            ),
                        )
                    },
                )
            }

            // Voluntary manual shared-break timer (Section 02 & 08 manual mode fallback)
            CalmCard(onClick = { showSharedBreakDemo = true }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Start a manual 5-min shared break", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "One voluntary timer across apps (e.g., 3 min + 2 min = 5 min). No special permission needed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.secondaryInk,
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                }
            }
        } else {
            // Active calm timer view
            val fraction = if (active.plannedSeconds > 0) {
                (elapsedSec.toFloat() / active.plannedSeconds.toFloat()).coerceIn(0f, 1f)
            } else 1f
            val mins = remainingSec / 60
            val secs = remainingSec % 60

            CalmCard(contentPadding = PaddingValues(28.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (!minimalMode && showMascot) {
                        KiteCompanion(pose = if (active.isPaused) KitePose.RESTING else KitePose.CONCENTRATED, size = 84.dp)
                    }
                    if (!minimalMode) {
                        Text(active.label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    }
                    Box(modifier = Modifier.size(188.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                            val pad = 10.dp.toPx()
                            val sz = Size(size.width - pad * 2, size.height - pad * 2)
                            drawArc(ext.border, -90f, 360f, false, Offset(pad, pad), sz, style = stroke)
                            drawArc(
                                if (remainingSec == 0) MomentumPalette.WarmGold else MomentumPalette.KiteCobalt,
                                -90f,
                                360f * fraction,
                                false,
                                Offset(pad, pad),
                                sz,
                                style = stroke,
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = String.format(java.util.Locale.getDefault(), "%02d:%02d", mins, secs),
                                style = TabularNumberStyle.copy(fontSize = 40.sp, fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = when {
                                    remainingSec == 0 -> "Time complete"
                                    active.isPaused -> "Paused"
                                    else -> "Active · ${elapsedSec / 60}m done"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.secondaryInk,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = {
                            val mono = monoClock.elapsedRealtimeMs()
                            val wall = System.currentTimeMillis()
                            if (active.isPaused) {
                                onPersistSnapshot(active.copy(isPaused = false, runningSinceMonoMs = mono, runningSinceWallMs = wall, bootId = currentBoot, updatedAtUtcMs = wall))
                            } else {
                                onPersistSnapshot(active.copy(isPaused = true, accumulatedActiveSeconds = elapsedSec, runningSinceMonoMs = null, runningSinceWallMs = null, updatedAtUtcMs = wall))
                            }
                        }) {
                            Icon(if (active.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (active.isPaused) "Resume" else "Pause")
                        }
                        OutlinedButton(onClick = {
                            onPersistSnapshot(active.copy(plannedSeconds = active.plannedSeconds + 300, updatedAtUtcMs = System.currentTimeMillis()))
                        }) {
                            Text("+5 min")
                        }
                    }

                    PrimaryActionButton(
                        text = "Finish & save what you worked on",
                        onClick = { showFinishDialog = true },
                    )
                    TextButton(onClick = {
                        onStopEarly(active.sessionId, active.label, active.plannedSeconds, elapsedSec, active.projectId, active.taskId)
                    }) {
                        Text("Stop early (saves partial minutes only)")
                    }
                }
            }
        }
    }

    if (showFinishDialog && active != null) {
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text("Finish focus session") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Active time recorded: ${elapsedSec / 60} min ${elapsedSec % 60} sec.")
                    if (elapsedSec < 120) {
                        Text(
                            "Under 2 minutes: write a brief output if you want this to count for today.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(400) },
                        label = { Text("What did you work on?") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onFinishFocus(active.sessionId, active.label, active.plannedSeconds, elapsedSec, active.projectId, active.taskId, note.trim())
                    showFinishDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showFinishDialog = false }) { Text("Cancel") } },
        )
    }

    if (showSharedBreakDemo) {
        ManualSharedBreakDialog(
            onDismiss = { showSharedBreakDemo = false },
            onFinishBreak = {
                showSharedBreakDemo = false
                onOpenRecovery()
            },
        )
    }
}

@Composable
private fun ManualSharedBreakDialog(
    onDismiss: () -> Unit,
    onFinishBreak: () -> Unit,
) {
    var activeApp by remember { mutableStateOf("App A") }
    var appASec by remember { mutableIntStateOf(0) }
    var appBSec by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(true) }
    val totalPlanned = 300
    val totalUsed = appASec + appBSec
    val remaining = (totalPlanned - totalUsed).coerceAtLeast(0)

    LaunchedEffect(isRunning, activeApp, remaining) {
        if (isRunning && remaining > 0) {
            while (true) {
                delay(1000L)
                if (activeApp == "App A") appASec += 1 else appBSec += 1
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (remaining == 0) "Your five-minute break is up." else "Shared break (Manual)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (remaining == 0) {
                        "Used ${appASec / 60}m ${appASec % 60}s on $activeApp and ${appBSec / 60}m ${appBSec % 60}s on the other app."
                    } else {
                        "Time left: ${String.format(java.util.Locale.getDefault(), "%02d:%02d", remaining / 60, remaining % 60)}. Switching keeps counting from the same break."
                    },
                    style = TabularNumberStyle,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeApp == "App A",
                        onClick = { activeApp = "App A" },
                        label = { Text("App A (${appASec}s)") },
                    )
                    FilterChip(
                        selected = activeApp == "App B",
                        onClick = { activeApp = "App B" },
                        label = { Text("App B (${appBSec}s)") },
                    )
                }
                Text(
                    "Note: This manual timer does not block or monitor other apps.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MomentumThemeAccess.colors.secondaryInk,
                )
            }
        },
        confirmButton = {
            Button(onClick = onFinishBreak) { Text("Finish break") }
        },
        dismissButton = {
            TextButton(onClick = { isRunning = !isRunning }) {
                Text(if (isRunning) "Pause" else "Resume")
            }
        },
    )
}
