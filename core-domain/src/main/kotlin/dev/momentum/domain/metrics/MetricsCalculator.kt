package dev.momentum.domain.metrics

import dev.momentum.domain.personalization.FeedbackVote
import dev.momentum.domain.session.SliceConfidence
import dev.momentum.domain.session.UsageSlice
import kotlinx.serialization.Serializable

@Serializable
data class FeedbackRecord(
    val id: String,
    val alternativeId: String,
    val alternativeTitle: String,
    val vote: FeedbackVote,
    val recordedAtUtcMs: Long,
)

@Serializable
data class SessionOutcomeRecord(
    val sessionId: String,
    val groupId: String,
    val plannedSeconds: Int,
    val observedSelectedSeconds: Int,
    val extensionsUsed: Int,
    val overrode: Boolean,
    val endingKnown: Boolean,
    val reopenedWithinFiveMin: Boolean?,
    val hadExplicitReentryReason: Boolean = false,
)

@Serializable
data class WeeklyMetricsSummary(
    val intentionSuccessCount: Int,
    val intentionSuccessDenominator: Int,
    val intentionalExtensionsCount: Int,
    val medianOverrunSeconds: Int?,
    val overrunSampleCount: Int,
    val unknownEndingsCount: Int,
    val quickReturnCount: Int,
    val quickReturnDenominator: Int,
    val overrideCount: Int,
    val observedCoverageAvailable: Boolean,
    val feedbackHelpfulCount: Int,
    val feedbackAnsweredCount: Int,
    val feedbackTotalShown: Int,
    val topFeedbackSummary: String?,
    val offerLighterMode: Boolean,
    val coverageNote: String,
)

/**
 * Honest measurement calculator (Section 16 & A32).
 * Never invents time saved or treats missing coverage as zero usage.
 */
object MetricsCalculator {
    const val INTENTION_TOLERANCE_SECONDS = 15

    fun compute(
        outcomes: List<SessionOutcomeRecord>,
        slices: List<UsageSlice>,
        feedback: List<FeedbackRecord>,
        totalBreaksShown: Int,
        usageCoverageAvailable: Boolean,
    ): WeeklyMetricsSummary {
        val known = outcomes.filter { it.endingKnown && it.plannedSeconds > 0 }
        val unknownCount = outcomes.count { !it.endingKnown }
        val successes = known.count {
            it.extensionsUsed == 0 &&
                !it.overrode &&
                it.observedSelectedSeconds <= it.plannedSeconds + INTENTION_TOLERANCE_SECONDS
        }
        val extensions = known.sumOf { it.extensionsUsed }
        val overruns = known
            .map { (it.observedSelectedSeconds - it.plannedSeconds).coerceAtLeast(0) }
            .sorted()
        val medianOverrun = if (overruns.isEmpty()) {
            null
        } else {
            val mid = overruns.size / 2
            if (overruns.size % 2 == 1) overruns[mid] else (overruns[mid - 1] + overruns[mid]) / 2
        }

        val returnEligible = outcomes.filter { it.reopenedWithinFiveMin != null && !it.hadExplicitReentryReason }
        val quickReturns = returnEligible.count { it.reopenedWithinFiveMin == true }
        val overrides = outcomes.count { it.overrode }

        val answered = feedback.filter { it.vote != FeedbackVote.SKIP }
        val helpful = answered.count { it.vote == FeedbackVote.YES }
        val topGroup = answered
            .groupBy { it.alternativeTitle }
            .maxByOrNull { it.value.size }
            ?.let { (title, list) ->
                val yesCount = list.count { it.vote == FeedbackVote.YES }
                "You rated $yesCount of ${list.size} ${title.lowercase()} helpful"
            }

        val hasObservedSlices = slices.any {
            it.confidence == SliceConfidence.OBSERVED_ASSISTED || it.confidence == SliceConfidence.OBSERVED_USAGE_STATS
        }
        val coverage = usageCoverageAvailable || hasObservedSlices

        val successRate = if (known.size >= 10) successes.toDouble() / known.size else 0.0
        val offerLighter = known.size >= 10 && successRate >= 0.8 && overrides == 0

        val coverageNote = when {
            !coverage -> "Usage observation is off. Summaries reflect only manual timers and saved actions."
            outcomes.isEmpty() -> "No observed sessions yet. Missing data is never treated as zero usage."
            else -> "Based on ${known.size} known session(s)" +
                if (unknownCount > 0) " ($unknownCount unknown ending(s) excluded)." else "."
        }

        return WeeklyMetricsSummary(
            intentionSuccessCount = successes,
            intentionSuccessDenominator = known.size,
            intentionalExtensionsCount = extensions,
            medianOverrunSeconds = medianOverrun,
            overrunSampleCount = overruns.size,
            unknownEndingsCount = unknownCount,
            quickReturnCount = quickReturns,
            quickReturnDenominator = returnEligible.size,
            overrideCount = overrides,
            observedCoverageAvailable = coverage,
            feedbackHelpfulCount = helpful,
            feedbackAnsweredCount = answered.size,
            feedbackTotalShown = totalBreaksShown,
            topFeedbackSummary = topGroup,
            offerLighterMode = offerLighter,
            coverageNote = coverageNote,
        )
    }

    fun pilotPhaseForDayIndex(dayIndexOneBased: Int): String = when {
        dayIndexOneBased <= 7 -> "Week 1 — Baseline observation"
        dayIndexOneBased <= 14 -> "Week 2 — Shared timers"
        dayIndexOneBased <= 21 -> "Week 3 — Replacement choices"
        dayIndexOneBased <= 28 -> "Week 4 — Streak and rewards"
        else -> "Pilot window complete (ready for previewed export)"
    }
}
