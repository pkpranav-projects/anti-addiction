package dev.momentum.domain.widget

import dev.momentum.domain.streak.DayStripEntry
import dev.momentum.domain.time.TimeBand
import kotlinx.serialization.Serializable

/**
 * All 10 widget states from Section 06 in strict highest-priority order.
 */
@Serializable
enum class WidgetStateKind {
    LOCKED_OR_NO_DATA,
    ACTIVE_SESSION,
    MILESTONE_ACHIEVED,
    EARNED_TODAY,
    RETURNING_AFTER_GAP,
    GRACE_USED_YESTERDAY,
    INCOMPLETE_MORNING,
    INCOMPLETE_AFTERNOON,
    INCOMPLETE_EVENING,
    NO_HISTORY,
}

@Serializable
enum class WidgetPrivacyMode {
    STANDARD,
    PRIVATE, // Hides task titles & project names
}

@Serializable
enum class WidgetVisualStyle {
    KITE_COMPANION,
    NUMERIC_ONLY,
}

@Serializable
enum class WidgetTargetRoute {
    OPEN_MOMENTUM,
    RESUME_SESSION,
    MILESTONE_SUMMARY,
    WIN_SUMMARY,
    NEXT_ACTION,
    RECOVERY,
    GRACE_INFO,
}

@Serializable
data class WidgetSnapshot(
    val stateKind: WidgetStateKind,
    val streakCount: Int,
    val headline: String,
    val subtitle: String,
    val actionLabel: String,
    val targetRoute: WidgetTargetRoute,
    val targetTaskId: String? = null,
    val earnedTodayIndicator: Boolean = false,
    val renderedDateIso: String,
    val updatedAtUtcMs: Long,
    val revision: Long,
    val sevenDayStrip: List<DayStripEntry> = emptyList(),
    val projectProgressLabel: String? = null,
    val visualStyle: WidgetVisualStyle = WidgetVisualStyle.KITE_COMPANION,
    val privacyMode: WidgetPrivacyMode = WidgetPrivacyMode.STANDARD,
)

data class WidgetResolveInput(
    val isLockedOrUnavailable: Boolean,
    val hasActiveSession: Boolean,
    val activeSessionLabel: String?,
    val milestoneDayJustReached: Int?,
    val earnedToday: Boolean,
    val streakCount: Int,
    val hasHistory: Boolean,
    val returningAfterGap: Boolean,
    val graceUsedYesterday: Boolean,
    val timeBand: TimeBand,
    val nextTaskTitle: String?,
    val nextTaskMinutes: Int?,
    val nextTaskId: String?,
    val projectProgressLabel: String?,
    val sevenDayStrip: List<DayStripEntry>,
    val currentDateIso: String,
    val updatedAtUtcMs: Long,
    val revision: Long,
    val visualStyle: WidgetVisualStyle,
    val privacyMode: WidgetPrivacyMode,
)

object WidgetStateResolver {

    fun resolve(input: WidgetResolveInput): WidgetSnapshot {
        val safeTaskTitle = if (input.privacyMode == WidgetPrivacyMode.PRIVATE) {
            "Next small step"
        } else {
            input.nextTaskTitle?.takeIf { it.isNotBlank() } ?: "Try a 2-minute step"
        }

        val kindAndCopy = when {
            input.isLockedOrUnavailable -> ResolvedCopy(
                WidgetStateKind.LOCKED_OR_NO_DATA,
                "Open Momentum",
                "Tap to continue safely",
                "Open",
                WidgetTargetRoute.OPEN_MOMENTUM,
            )

            input.hasActiveSession -> ResolvedCopy(
                WidgetStateKind.ACTIVE_SESSION,
                "Session in progress",
                if (input.privacyMode == WidgetPrivacyMode.PRIVATE) {
                    "Tap to return to timer"
                } else {
                    input.activeSessionLabel ?: "Tap to return to timer"
                },
                "Resume",
                WidgetTargetRoute.RESUME_SESSION,
            )

            input.milestoneDayJustReached != null -> ResolvedCopy(
                WidgetStateKind.MILESTONE_ACHIEVED,
                "${input.milestoneDayJustReached} days together",
                "A small constellation lit up",
                "See win",
                WidgetTargetRoute.MILESTONE_SUMMARY,
            )

            input.earnedToday -> ResolvedCopy(
                WidgetStateKind.EARNED_TODAY,
                "Done today",
                "Optional next step ready",
                "View win",
                WidgetTargetRoute.WIN_SUMMARY,
            )

            input.returningAfterGap -> ResolvedCopy(
                WidgetStateKind.RETURNING_AFTER_GAP,
                "Ready when you are",
                safeTaskTitle,
                "Start",
                WidgetTargetRoute.NEXT_ACTION,
            )

            input.graceUsedYesterday -> ResolvedCopy(
                WidgetStateKind.GRACE_USED_YESTERDAY,
                "Your streak is safe",
                "Grace protected yesterday",
                "Start",
                WidgetTargetRoute.GRACE_INFO,
            )

            !input.hasHistory -> ResolvedCopy(
                WidgetStateKind.NO_HISTORY,
                "Start day one",
                safeTaskTitle,
                "Begin",
                WidgetTargetRoute.NEXT_ACTION,
            )

            input.timeBand == TimeBand.MORNING -> ResolvedCopy(
                WidgetStateKind.INCOMPLETE_MORNING,
                "One small step",
                safeTaskTitle,
                "Start",
                WidgetTargetRoute.NEXT_ACTION,
            )

            input.timeBand == TimeBand.AFTERNOON -> ResolvedCopy(
                WidgetStateKind.INCOMPLETE_AFTERNOON,
                if (input.nextTaskMinutes != null && input.nextTaskMinutes <= 2) {
                    "2 min to start"
                } else {
                    "Your next step"
                },
                safeTaskTitle,
                "Start",
                WidgetTargetRoute.NEXT_ACTION,
            )

            else -> ResolvedCopy(
                WidgetStateKind.INCOMPLETE_EVENING,
                "A quiet break counts too",
                if (input.privacyMode == WidgetPrivacyMode.PRIVATE) "Rest or one small step" else safeTaskTitle,
                "Take a break",
                WidgetTargetRoute.RECOVERY,
            )
        }

        return WidgetSnapshot(
            stateKind = kindAndCopy.kind,
            streakCount = input.streakCount,
            headline = kindAndCopy.headline,
            subtitle = kindAndCopy.subtitle,
            actionLabel = kindAndCopy.actionLabel,
            targetRoute = kindAndCopy.route,
            targetTaskId = input.nextTaskId,
            earnedTodayIndicator = input.earnedToday,
            renderedDateIso = input.currentDateIso,
            updatedAtUtcMs = input.updatedAtUtcMs,
            revision = input.revision,
            sevenDayStrip = input.sevenDayStrip,
            projectProgressLabel = if (input.privacyMode == WidgetPrivacyMode.PRIVATE) {
                null
            } else {
                input.projectProgressLabel
            },
            visualStyle = input.visualStyle,
            privacyMode = input.privacyMode,
        )
    }

    private data class ResolvedCopy(
        val kind: WidgetStateKind,
        val headline: String,
        val subtitle: String,
        val actionLabel: String,
        val route: WidgetTargetRoute,
    )
}
