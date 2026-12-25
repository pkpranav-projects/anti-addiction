package dev.momentum.daily.feature.settings

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.momentum.daily.core.data.prefs.AppearanceMode
import dev.momentum.daily.core.data.prefs.UserPreferences
import dev.momentum.daily.core.data.repo.ExportManager
import dev.momentum.daily.core.data.repo.MomentumDashboardData
import dev.momentum.daily.core.design.components.CalmCard
import dev.momentum.daily.core.design.components.PrimaryActionButton
import dev.momentum.daily.core.design.components.SectionHeading
import dev.momentum.daily.core.design.theme.MomentumThemeAccess
import dev.momentum.daily.core.platform.AppDiscovery
import dev.momentum.daily.core.platform.DiscoverableApp
import dev.momentum.daily.core.platform.ProtectionBridge
import dev.momentum.daily.widget.WidgetUpdater
import dev.momentum.domain.personalization.DefaultAlternatives
import dev.momentum.domain.planner.LocalModelUnavailablePlanner
import dev.momentum.domain.session.AppGroup
import dev.momentum.domain.session.LaunchPromptStyle
import dev.momentum.domain.session.ProtectionCapabilities
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun SettingsScreen(
    dashboard: MomentumDashboardData,
    prefs: UserPreferences,
    capabilities: ProtectionCapabilities,
    protectionBridge: ProtectionBridge,
    appDiscovery: AppDiscovery,
    exportManager: ExportManager,
    onBack: () -> Unit,
    onReplayTutorial: () -> Unit,
    onSetAppearance: (AppearanceMode) -> Unit,
    onSetReduceMotion: (Boolean) -> Unit,
    onSetShowMascot: (Boolean) -> Unit,
    onSetShowStreak: (Boolean) -> Unit,
    onSetShowXp: (Boolean) -> Unit,
    onSetGraceEnabled: (Boolean) -> Unit,
    onSetReminder: (Boolean, Int, Int) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSetEarnedEnabled: (Boolean, Int) -> Unit,
    onSetBanditEnabled: (Boolean) -> Unit,
    onToggleAltExcluded: (String) -> Unit,
    onToggleAltPinned: (String) -> Unit,
    onSaveAppGroup: (AppGroup, Map<String, String>) -> Unit,
    onDeleteAppGroup: (String) -> Unit,
    onPauseProtectionOneHour: () -> Unit,
    onResumeProtection: () -> Unit,
    onRecordConsent: (key: String, accepted: Boolean) -> Unit,
    onClearBehaviorHistory: () -> Unit,
    onResetSuggestions: () -> Unit,
    onEraseAllData: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = MomentumThemeAccess.colors

    var showUsageDisclosure by remember { mutableStateOf(false) }
    var showA11yDisclosure by remember { mutableStateOf(false) }
    var showGroupEditor by remember { mutableStateOf(false) }
    var showEraseConfirm by remember { mutableStateOf(false) }
    var includeNotesInExport by remember { mutableStateOf(false) }
    var pendingExportFormat by remember { mutableStateOf("json") }
    var testResultMessage by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val content = if (pendingExportFormat == "csv") {
                    exportManager.buildCsvSummary(includeNotesInExport)
                } else {
                    exportManager.buildJson(includeNotesInExport, System.currentTimeMillis())
                }
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    }
                    Toast.makeText(context, "Exported locally.", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Export failed.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            SectionHeading("Settings & Diagnostics")
        }

        // Protection & Diagnostics (Section 08)
        CalmCard {
            Text("Protection & diagnostics", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Status: ${capabilities.effectiveStatusLabel}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(capabilities.statusNote, style = MaterialTheme.typography.bodyMedium, color = ext.secondaryInk)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val paused = prefs.pausedUntilWallMs != null && prefs.pausedUntilWallMs > System.currentTimeMillis()
                OutlinedButton(onClick = { if (paused) onResumeProtection() else onPauseProtectionOneHour() }) {
                    Text(if (paused) "Resume protection" else "Pause 1 hour")
                }
                OutlinedButton(onClick = {
                    testResultMessage = protectionBridge.triggerTestCheck("diagnostic")
                }) {
                    Text("Run check")
                }
            }
            testResultMessage?.let { msg ->
                Spacer(Modifier.height(6.dp))
                Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            if (capabilities.buildSupportsUsageInsights) {
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = { showUsageDisclosure = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (capabilities.usageAccessGranted) "Usage insights: Allowed" else "Enable optional usage insights")
                }
            }
            if (capabilities.buildSupportsAccessibilityPause) {
                Spacer(Modifier.height(6.dp))
                FilledTonalButton(
                    onClick = { showA11yDisclosure = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (capabilities.accessibilityServiceEnabled) "Assisted pause: Connected" else "Enable optional assisted pause")
                }
            }
        }

        // App Groups
        CalmCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("App groups & limits", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { showGroupEditor = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create app group")
                }
            }
            if (dashboard.appGroups.isEmpty()) {
                Text(
                    "No groups configured yet. Add a group such as Social & Video with a shared 5-minute break.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.secondaryInk,
                )
            } else {
                dashboard.appGroups.forEach { g ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(g.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${g.packageNames.size} app(s) · ${g.breakDurationSeconds / 60} min shared break",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.secondaryInk,
                            )
                        }
                        IconButton(onClick = { onDeleteAppGroup(g.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete group")
                        }
                    }
                }
            }
        }

        // Rest Options (Pin & Exclude — A28!)
        CalmCard {
            Text("Rest menu preferences", style = MaterialTheme.typography.titleMedium)
            Text("Excluded options never appear in any ranking.", style = MaterialTheme.typography.labelSmall, color = ext.secondaryInk)
            Spacer(Modifier.height(6.dp))
            DefaultAlternatives.catalog.take(6).forEach { alt ->
                val pinned = alt.id in dashboard.alternativePrefs.pinnedIds
                val excluded = alt.id in dashboard.alternativePrefs.excludedIds
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(alt.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onToggleAltPinned(alt.id) }) { Text(if (pinned) "Pinned" else "Pin") }
                    TextButton(onClick = { onToggleAltExcluded(alt.id) }) { Text(if (excluded) "Hidden" else "Hide") }
                }
            }
        }

        // Streak & Reminders
        CalmCard {
            Text("Streak & reminders", style = MaterialTheme.typography.titleMedium)
            ToggleRow("Free grace day protection", prefs.graceEnabled, onSetGraceEnabled)
            Text(
                "Home time zone: ${prefs.homeZonePolicy.activeZoneId}",
                style = MaterialTheme.typography.labelSmall,
                color = ext.secondaryInk,
            )
            ToggleRow("Daily gentle reminder (opt-in)", prefs.reminderEnabled) { enabled ->
                if (enabled) onRequestNotificationPermission()
                onSetReminder(enabled, prefs.reminderHour, prefs.reminderMinute)
            }
            Text(
                "Quiet hours: ${prefs.quietStartHour}:00–${prefs.quietEndHour}:00 · Never sends after you earn today.",
                style = MaterialTheme.typography.labelSmall,
                color = ext.secondaryInk,
            )
        }

        // Motion & Appearance
        CalmCard {
            Text("Motion & appearance", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppearanceMode.entries.forEach { mode ->
                    FilterChip(
                        selected = prefs.appearanceMode == mode,
                        onClick = { onSetAppearance(mode) },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                    )
                }
            }
            ToggleRow("Reduce motion", prefs.reduceMotion, onSetReduceMotion)
            ToggleRow("Show Kite companion", prefs.showMascot, onSetShowMascot)
            ToggleRow("Show streak counter", prefs.showStreak, onSetShowStreak)
            ToggleRow("Show XP & skill levels", prefs.showXpAndSkills, onSetShowXp)
        }

        // Rewards & Optional AI status
        CalmCard {
            Text("Rewards & personalization", style = MaterialTheme.typography.titleMedium)
            ToggleRow("Earned entertainment (off by default)", prefs.earnedEntertainmentEnabled) {
                onSetEarnedEnabled(it, prefs.earnedDailyCapMinutes)
            }
            ToggleRow("Experimental local ranking", prefs.experimentalBanditEnabled, onSetBanditEnabled)
            Spacer(Modifier.height(6.dp))
            val aiStatus = remember { LocalModelUnavailablePlanner() }
            Text(
                "On-device AI planner: ${if (aiStatus.isAvailable) "Ready" else "Not installed — using offline templates."}",
                style = MaterialTheme.typography.labelSmall,
                color = ext.secondaryInk,
            )
        }

        // Widget
        CalmCard {
            Text("Home-screen widget", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = {
                    val ok = WidgetUpdater.requestPin(context)
                    val msg = if (ok) "Launcher pin sheet opened." else "Long-press home screen → Widgets → Momentum."
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Pin widget to home screen") }
        }

        // Data & Privacy Rights
        CalmCard {
            Text("Data & privacy", style = MaterialTheme.typography.titleMedium)
            Text("All Momentum data stays locally on this phone. No account, ads, analytics, or network permission.", style = MaterialTheme.typography.bodyMedium, color = ext.secondaryInk)
            ToggleRow("Include private notes in export", includeNotesInExport) { includeNotesInExport = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        pendingExportFormat = "json"
                        exportLauncher.launch("momentum-export.json")
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Export JSON") }
                OutlinedButton(
                    onClick = {
                        pendingExportFormat = "csv"
                        exportLauncher.launch("momentum-summary.csv")
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Export CSV") }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onClearBehaviorHistory) { Text("Clear usage history") }
                TextButton(onClick = onResetSuggestions) { Text("Reset suggestions") }
            }
            TextButton(onClick = { showEraseConfirm = true }) {
                Text("Erase all Momentum data", color = MaterialTheme.colorScheme.error)
            }
        }

        CalmCard(onClick = onReplayTutorial) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("How Momentum works", style = MaterialTheme.typography.titleMedium)
                Icon(Icons.Rounded.ChevronRight, contentDescription = null)
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showUsageDisclosure) {
        AlertDialog(
            onDismissRequest = { showUsageDisclosure = false },
            title = { Text("Usage insights disclosure") },
            text = {
                Text("Momentum uses app activity times to estimate minutes in the apps you choose. It keeps those summaries on this phone and discards unrelated app names. You can continue with manual timers.")
            },
            confirmButton = {
                Button(onClick = {
                    onRecordConsent("usage_insights", true)
                    showUsageDisclosure = false
                    protectionBridge.openUsageAccessSettings(context)
                }) { Text("I agree — Open settings") }
            },
            dismissButton = {
                TextButton(onClick = { showUsageDisclosure = false }) { Text("Not now") }
            },
        )
    }

    if (showA11yDisclosure) {
        AlertDialog(
            onDismissRequest = { showA11yDisclosure = false },
            title = { Text("Optional pause assistant disclosure") },
            text = {
                Text("This optional service receives app-window changes so it can recognize when a chosen app is active and show your pause screen. It checks app identifiers, discards unrelated identifiers immediately, and never reads screen text, passwords, media, or notifications. You can turn it off in Android settings.")
            },
            confirmButton = {
                Button(onClick = {
                    onRecordConsent("assisted_pause_a11y", true)
                    showA11yDisclosure = false
                    protectionBridge.openAccessibilitySettings(context)
                }) { Text("I agree — Open settings") }
            },
            dismissButton = {
                TextButton(onClick = { showA11yDisclosure = false }) { Text("Not now") }
            },
        )
    }

    if (showGroupEditor) {
        CreateAppGroupDialog(
            appDiscovery = appDiscovery,
            onDismiss = { showGroupEditor = false },
            onSave = { group, labels ->
                onSaveAppGroup(group, labels)
                showGroupEditor = false
            },
        )
    }

    if (showEraseConfirm) {
        AlertDialog(
            onDismissRequest = { showEraseConfirm = false },
            title = { Text("Erase all local data?") },
            text = {
                Text("This stops timers, cancels reminders, removes projects, history, ledger entries, and resets widgets to safe empty states. Android system permissions (if any) can be turned off in system settings.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = { onEraseAllData(); showEraseConfirm = false },
                ) { Text("Erase everything") }
            },
            dismissButton = { TextButton(onClick = { showEraseConfirm = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun CreateAppGroupDialog(
    appDiscovery: AppDiscovery,
    onDismiss: () -> Unit,
    onSave: (AppGroup, Map<String, String>) -> Unit,
) {
    var name by remember { mutableStateOf("Social & Video") }
    var minutes by remember { mutableIntStateOf(5) }
    var query by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<DiscoverableApp>>(emptyList()) }
    var selected by remember { mutableStateOf(setOf<String>()) }

    LaunchedEffect(Unit) {
        apps = appDiscovery.loadLaunchableApps()
    }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps.take(25)
        else apps.filter { it.label.contains(query, ignoreCase = true) }.take(25)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create app group") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it.take(40) }, label = { Text("Group name") })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3, 5, 10, 15).forEach { m ->
                        FilterChip(selected = minutes == m, onClick = { minutes = m }, label = { Text("${m}m") })
                    }
                }
                OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search installed apps") })
                filtered.forEach { app ->
                    val checked = app.packageName in selected
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                selected = if (checked) selected - app.packageName else selected + app.packageName
                            },
                        )
                        Text(app.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.trim().isNotEmpty() && selected.isNotEmpty(),
                onClick = {
                    val labels = apps.filter { it.packageName in selected }.associate { it.packageName to it.label }
                    onSave(
                        AppGroup(
                            id = "grp-${UUID.randomUUID().toString().take(8)}",
                            name = name.trim(),
                            packageNames = selected,
                            breakDurationSeconds = minutes * 60,
                            launchPromptStyle = LaunchPromptStyle.LIGHT,
                        ),
                        labels,
                    )
                },
            ) { Text("Save group") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
