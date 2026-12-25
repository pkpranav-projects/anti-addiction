package dev.momentum.domain.planner

import kotlinx.serialization.Serializable

@Serializable
enum class EnergyBand(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
}

@Serializable
enum class TaskContext(val label: String) {
    PHONE_ONLY("Phone only"),
    DESK("Desk"),
    OUTDOOR("Outdoor"),
    OFFLINE("Offline"),
    ANY("Anywhere"),
}

@Serializable
enum class ProjectStatus {
    ACTIVE,
    ARCHIVED,
    COMPLETED,
}

@Serializable
data class TaskTemplate(
    val title: String,
    val minutes: Int,
    val energy: EnergyBand,
    val context: TaskContext,
    val action: String,
    val output: String,
    val smallerOption: String,
    val nextStep: String,
)

@Serializable
data class MilestoneTemplate(
    val title: String,
    val finishCondition: String,
    val tasks: List<TaskTemplate>,
)

@Serializable
data class StarterProjectPath(
    val id: String,
    val interestTag: String,
    val dreamTitle: String,
    val projectTitle: String,
    val desiredOutcome: String,
    val milestones: List<MilestoneTemplate>,
)

@Serializable
data class Project(
    val id: String,
    val title: String,
    val desiredOutcome: String,
    val interestTag: String,
    val orderIndex: Int = 0,
    val status: ProjectStatus = ProjectStatus.ACTIVE,
    val notes: String = "",
    val linkedResource: String = "",
    val lastContextSummary: String = "",
    val createdAtUtcMs: Long = 0L,
    val completedAtUtcMs: Long? = null,
    val archivedAtUtcMs: Long? = null,
)

@Serializable
data class Milestone(
    val id: String,
    val projectId: String,
    val title: String,
    val finishCondition: String,
    val orderIndex: Int,
    val completed: Boolean = false,
    val completedAtUtcMs: Long? = null,
)

@Serializable
data class ProjectTask(
    val id: String,
    val projectId: String,
    val milestoneId: String,
    val title: String,
    val actionVerb: String,
    val estimatedMinutes: Int,
    val energy: EnergyBand,
    val context: TaskContext,
    val expectedOutput: String,
    val smallerAlternative: String,
    val nextStepHint: String,
    val orderIndex: Int,
    val completed: Boolean = false,
    val completedOutput: String? = null,
    val completedAtUtcMs: Long? = null,
)

sealed interface PlannerResult {
    data class Success(
        val tasks: List<TaskTemplate>,
        val source: PlannerSource,
        val note: String? = null,
    ) : PlannerResult

    data class Unavailable(
        val fallback: Success,
        val reason: String,
    ) : PlannerResult
}

@Serializable
enum class PlannerSource {
    TEMPLATE_OFFLINE,
    LOCAL_MODEL,
}

interface TaskPlanner {
    val plannerName: String
    val isAvailable: Boolean
    fun plan(goal: String, notes: String? = null, preferredMinutes: Int = 2): PlannerResult
}

val SUPPORTED_TASK_MINUTES = listOf(2, 5, 10, 20, 40, 60)

val ALL_INTEREST_OPTIONS = listOf(
    "Programming",
    "Cybersecurity",
    "AI",
    "Design",
    "Entrepreneurship",
    "Fitness",
    "Photography",
    "Writing",
    "Art",
    "Reading",
    "Music",
    "Languages",
    "Communication",
)

val TRIGGER_OPTIONS = listOf(
    "Boredom",
    "Stress",
    "Tiredness",
    "Loneliness",
    "Procrastination",
    "Curiosity",
    "Automatic habit",
)
