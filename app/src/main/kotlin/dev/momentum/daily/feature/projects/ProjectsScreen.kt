package dev.momentum.daily.feature.projects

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
import androidx.compose.ui.unit.dp
import dev.momentum.daily.core.data.repo.MomentumDashboardData
import dev.momentum.daily.core.design.components.CalmCard
import dev.momentum.daily.core.design.components.PrimaryActionButton
import dev.momentum.daily.core.design.components.SectionHeading
import dev.momentum.daily.core.design.theme.MomentumThemeAccess
import dev.momentum.domain.planner.*

@Composable
fun ProjectsScreen(
    dashboard: MomentumDashboardData,
    incomingSharedText: String?,
    onSharedTextConsumed: () -> Unit,
    onCreateFromPath: (StarterProjectPath, String?) -> Unit,
    onCompleteTask: (ProjectTask, String, Boolean) -> Unit,
    onAddTask: (String, String, Int, EnergyBand, TaskContext, String) -> Unit,
    onSetProjectStatus: (String, ProjectStatus) -> Unit,
    onDeleteProject: (String) -> Unit,
    onMoveOrder: (String, Boolean) -> Unit,
    onSaveNotes: (String, String, String) -> Unit,
    onSaveWatchToBuild: (WatchToBuildDraft, String, Int) -> Unit,
    onCompleteWatchToBuild: (String, String) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 Active, 1 Starter Paths, 2 Watch-to-Build
    var selectedProjectId by remember { mutableStateOf<String?>(null) }
    var completingTask by remember { mutableStateOf<ProjectTask?>(null) }
    var showAddTaskDialog by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf<Project?>(null) }
    var wtbInput by remember { mutableStateOf("") }
    var wtbMinutes by remember { mutableStateOf("10") }

    LaunchedEffect(incomingSharedText) {
        if (!incomingSharedText.isNullOrBlank()) {
            wtbInput = incomingSharedText
            selectedTab = 2
            onSharedTextConsumed()
        }
    }

    val ext = MomentumThemeAccess.colors
    val selectedProject = dashboard.projects.firstOrNull { it.id == selectedProjectId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionHeading("Projects")

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("My Projects", "Starter Paths", "Watch-to-Build").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx; selectedProjectId = null },
                    shape = SegmentedButtonDefaults.itemShape(idx, 3),
                    icon = {},
                ) {
                    Text(
                        text = if (idx == 2) "Ideas" else if (idx == 0) "Active" else "Templates",
                        maxLines = 1,
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                if (selectedProject != null) {
                    ProjectDetailView(
                        project = selectedProject,
                        milestones = dashboard.milestones.filter { it.projectId == selectedProject.id },
                        tasks = dashboard.tasks.filter { it.projectId == selectedProject.id },
                        onBack = { selectedProjectId = null },
                        onCompleteTask = { completingTask = it },
                        onAddTask = { showAddTaskDialog = selectedProject.id },
                        onArchive = { onSetProjectStatus(selectedProject.id, ProjectStatus.ARCHIVED) },
                        onResume = { onSetProjectStatus(selectedProject.id, ProjectStatus.ACTIVE) },
                        onDelete = { showDeleteConfirm = selectedProject },
                        onSaveNotes = { notes, url -> onSaveNotes(selectedProject.id, notes, url) },
                    )
                } else if (dashboard.projects.isEmpty()) {
                    CalmCard {
                        Text("Start with one small project", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Choose one of 8 finite starter paths or turn a note into an experiment.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.secondaryInk,
                        )
                        Spacer(Modifier.height(12.dp))
                        PrimaryActionButton("Browse starter paths", onClick = { selectedTab = 1 })
                    }
                } else {
                    dashboard.projects.forEachIndexed { idx, proj ->
                        val pTasks = dashboard.tasks.filter { it.projectId == proj.id }
                        val done = pTasks.count { it.completed }
                        CalmCard(onClick = { selectedProjectId = proj.id }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${proj.interestTag} · ${proj.status.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(proj.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        if (pTasks.isNotEmpty()) "$done/${pTasks.size} steps complete" else proj.desiredOutcome,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.secondaryInk,
                                    )
                                    if (pTasks.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        LinearProgressIndicator(
                                            progress = { done.toFloat() / pTasks.size.coerceAtLeast(1) },
                                            color = dev.momentum.daily.core.design.theme.MomentumPalette.WarmGold,
                                            trackColor = ext.subtleSurface,
                                            modifier = Modifier.fillMaxWidth().height(8.dp),
                                        )
                                    }
                                }
                                Row {
                                    if (idx > 0) {
                                        IconButton(onClick = { onMoveOrder(proj.id, true) }) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                                        }
                                    }
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                                }
                            }
                            if (proj.lastContextSummary.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(proj.lastContextSummary, style = MaterialTheme.typography.labelSmall, color = ext.secondaryInk)
                            }
                        }
                    }
                }
            }

            1 -> {
                Text(
                    "Finite paths with 2-min, 5–10 min, and 20–60 min steps.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.secondaryInk,
                )
                var customDream by remember { mutableStateOf("") }
                CalmCard {
                    Text("Custom goal", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = customDream,
                        onValueChange = { customDream = it.take(80) },
                        label = { Text("What would you like to build or practice?") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Spacer(Modifier.height(8.dp))
                    PrimaryActionButton(
                        text = "Create custom project",
                        enabled = customDream.trim().isNotEmpty(),
                        onClick = {
                            val path = StarterCatalog.buildGenericPath(customDream, "Custom")
                            onCreateFromPath(path, customDream.trim())
                            customDream = ""
                            selectedTab = 0
                        },
                    )
                }

                StarterCatalog.starterPaths.forEach { path ->
                    CalmCard {
                        Text(path.interestTag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(path.projectTitle, style = MaterialTheme.typography.titleMedium)
                        Text(path.desiredOutcome, style = MaterialTheme.typography.bodyMedium, color = ext.secondaryInk)
                        Spacer(Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = {
                                onCreateFromPath(path, null)
                                selectedTab = 0
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Add this path")
                        }
                    }
                }
            }

            2 -> {
                Text(
                    "Turn a shared link or note into a tiny experiment. Momentum never fetches URLs or scrapes sites automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.secondaryInk,
                )
                val parsedDraft = remember(wtbInput) {
                    if (wtbInput.isNotBlank()) WatchToBuildParser.parse(wtbInput) else null
                }
                CalmCard {
                    OutlinedTextField(
                        value = wtbInput,
                        onValueChange = { wtbInput = it.take(WatchToBuildParser.MAX_INPUT_LENGTH) },
                        label = { Text("Paste a link or learning notes") },
                        placeholder = { Text("https://... or notes from a tutorial") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    parsedDraft?.validationWarning?.let { warn ->
                        Spacer(Modifier.height(6.dp))
                        Text(warn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                    OutlinedTextField(
                        value = wtbMinutes,
                        onValueChange = { wtbMinutes = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Self-labeled learning minutes (optional)") },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        singleLine = true,
                    )
                    if (parsedDraft != null) {
                        Spacer(Modifier.height(10.dp))
                        Text("Pick one experiment to save:", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(4.dp))
                        parsedDraft.suggestedExperiments.forEach { exp ->
                            FilledTonalButton(
                                onClick = {
                                    onSaveWatchToBuild(parsedDraft, exp.title, wtbMinutes.toIntOrNull() ?: 0)
                                    wtbInput = ""
                                },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            ) {
                                Text("${exp.title} (${exp.minutes} min)")
                            }
                        }
                    }
                }

                dashboard.watchToBuildItems.forEach { item ->
                    var output by remember(item.id) { mutableStateOf(item.experimentOutput) }
                    CalmCard {
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        item.sourceUrl?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
                        Text("Experiment: ${item.chosenExperimentTitle}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Learning: ${item.selfLabeledLearningMinutes} min · Status: ${if (item.completed) "Applied" else "Saved"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.secondaryInk,
                        )
                        if (!item.completed) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = output,
                                onValueChange = { output = it.take(500) },
                                label = { Text("Write your worked result") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(8.dp))
                            PrimaryActionButton(
                                text = "Save applied result",
                                enabled = output.trim().isNotEmpty(),
                                onClick = { onCompleteWatchToBuild(item.id, output.trim()) },
                            )
                        } else if (item.experimentOutput.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Result: ${item.experimentOutput}", style = MaterialTheme.typography.bodyMedium, color = ext.onQuietContainer)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    completingTask?.let { task ->
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { completingTask = null },
            title = { Text(task.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(task.actionVerb)
                    Text("Smaller option: ${task.smallerAlternative}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it.take(500) },
                        label = { Text(task.expectedOutput) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = text.trim().isNotEmpty(),
                    onClick = { onCompleteTask(task, text.trim(), false); completingTask = null },
                ) { Text("Save") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { onCompleteTask(task, "Completed offline", true); completingTask = null }) {
                        Text("I did this offline")
                    }
                    TextButton(onClick = { completingTask = null }) { Text("Cancel") }
                }
            },
        )
    }

    showAddTaskDialog?.let { pid ->
        var title by remember { mutableStateOf("") }
        var output by remember { mutableStateOf("") }
        var mins by remember { mutableIntStateOf(5) }
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = null },
            title = { Text("Add a small step") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it.take(100) }, label = { Text("Action verb + task") })
                    OutlinedTextField(value = output, onValueChange = { output = it.take(100) }, label = { Text("Expected output") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 5, 10, 20).forEach { m ->
                            FilterChip(selected = mins == m, onClick = { mins = m }, label = { Text("${m}m") })
                        }
                    }
                }
            },
            confirmButton = {
                Button(enabled = title.trim().isNotEmpty(), onClick = {
                    onAddTask(pid, title.trim(), mins, EnergyBand.LOW, TaskContext.ANY, output.trim())
                    showAddTaskDialog = null
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddTaskDialog = null }) { Text("Cancel") } },
        )
    }

    showDeleteConfirm?.let { proj ->
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = null },
            title = { Text("Delete “${proj.title}”?") },
            text = { Text("This deletes the project's tasks and milestones. Your past completed-day streak count remains safe.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = { onDeleteProject(proj.id); selectedProjectId = null; showDeleteConfirm = null },
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ProjectDetailView(
    project: Project,
    milestones: List<Milestone>,
    tasks: List<ProjectTask>,
    onBack: () -> Unit,
    onCompleteTask: (ProjectTask) -> Unit,
    onAddTask: () -> Unit,
    onArchive: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    onSaveNotes: (String, String) -> Unit,
) {
    var notes by remember(project.id) { mutableStateOf(project.notes) }
    var resource by remember(project.id) { mutableStateOf(project.linkedResource) }
    val ext = MomentumThemeAccess.colors

    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) { Text("← All projects") }
        Spacer(Modifier.weight(1f))
        if (project.status == ProjectStatus.ACTIVE) {
            TextButton(onClick = onArchive) { Text("Archive") }
        } else {
            TextButton(onClick = onResume) { Text("Resume") }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.Delete, contentDescription = "Delete project", tint = MaterialTheme.colorScheme.error)
        }
    }

    CalmCard {
        Text(project.title, style = MaterialTheme.typography.headlineSmall)
        Text(project.desiredOutcome, style = MaterialTheme.typography.bodyMedium, color = ext.secondaryInk)
        if (project.status == ProjectStatus.COMPLETED) {
            Spacer(Modifier.height(6.dp))
            Surface(color = ext.quietContainer, shape = RoundedCornerShape(50)) {
                Text("Project complete — ready to archive", style = MaterialTheme.typography.labelSmall, color = ext.onQuietContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
        }
    }

    milestones.forEach { ms ->
        CalmCard(contentPadding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    if (ms.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (ms.completed) MaterialTheme.colorScheme.primary else ext.secondaryInk,
                )
                Column {
                    Text(ms.title, style = MaterialTheme.typography.titleMedium)
                    Text("Done when: ${ms.finishCondition}", style = MaterialTheme.typography.labelSmall, color = ext.secondaryInk)
                }
            }
            Spacer(Modifier.height(8.dp))
            tasks.filter { it.milestoneId == ms.id }.forEach { task ->
                HorizontalDivider(color = ext.border.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${task.estimatedMinutes} min · ${task.energy.label} · ${task.context.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.secondaryInk,
                        )
                        if (task.completed && !task.completedOutput.isNullOrBlank()) {
                            Text("Saved: ${task.completedOutput}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (!task.completed) {
                        FilledTonalButton(onClick = { onCompleteTask(task) }) { Text("Do") }
                    } else {
                        Icon(Icons.Rounded.Check, contentDescription = "Completed", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    OutlinedButton(onClick = onAddTask, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text("Add step")
    }

    CalmCard {
        Text("Notes & resource link", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(value = notes, onValueChange = { notes = it.take(2000) }, label = { Text("Private notes") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(value = resource, onValueChange = { resource = it.take(500) }, label = { Text("Optional link (never auto-fetched)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { onSaveNotes(notes, resource) }) { Text("Save notes") }
    }
}
