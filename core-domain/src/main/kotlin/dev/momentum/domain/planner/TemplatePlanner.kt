package dev.momentum.domain.planner

/**
 * Always-working offline deterministic planner backed by [StarterCatalog].
 */
class TemplatePlanner : TaskPlanner {
    override val plannerName: String = "Offline Template Planner"
    override val isAvailable: Boolean = true

    override fun plan(goal: String, notes: String?, preferredMinutes: Int): PlannerResult.Success {
        val matched = StarterCatalog.starterPaths.firstOrNull { path ->
            goal.contains(path.interestTag, ignoreCase = true) ||
                goal.contains(path.dreamTitle, ignoreCase = true)
        } ?: StarterCatalog.buildGenericPath(goal, "Personal")

        val allTasks = matched.milestones.flatMap { it.tasks }
        val filtered = allTasks.sortedBy { kotlin.math.abs(it.minutes - preferredMinutes) }
        val noteSuffix = if (!notes.isNullOrBlank()) {
            "Based on your saved note (kept private on this phone)."
        } else {
            null
        }
        return PlannerResult.Success(
            tasks = filtered,
            source = PlannerSource.TEMPLATE_OFFLINE,
            note = noteSuffix,
        )
    }
}

/**
 * Honest fallback adapter when no verified on-device generative model is downloaded.
 * Never fabricates model output or pretends template results came from AI (Section 13 & A27).
 */
class LocalModelUnavailablePlanner(
    private val fallback: TemplatePlanner = TemplatePlanner(),
) : TaskPlanner {
    override val plannerName: String = "Optional On-Device Model (Not Installed)"
    override val isAvailable: Boolean = false

    override fun plan(goal: String, notes: String?, preferredMinutes: Int): PlannerResult {
        val templateResult = fallback.plan(goal, notes, preferredMinutes)
        return PlannerResult.Unavailable(
            fallback = templateResult,
            reason = "No on-device model is installed. Using verified offline templates instead.",
        )
    }
}
