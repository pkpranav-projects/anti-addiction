package dev.momentum.domain.streak

import kotlinx.serialization.Serializable

@Serializable
enum class ActivityCategory {
    TASK_OUTPUT,
    OFFLINE_CONFIRMATION,
    FOCUS_INTERVAL,
    RECOVERY_ACTIVITY,
    APPLIED_LEARNING,
}

@Serializable
data class ActivityEvent(
    val eventId: String,
    val sourceOccurrenceId: String,
    val category: ActivityCategory,
    val qualifying: Boolean,
    val completedAtUtcEpochMs: Long,
    val earningDaySequenceId: Long,
    val localDateIso: String,
    val zoneId: String,
    val activeSeconds: Int = 0,
    val summary: String = "",
    val reversedByEventId: String? = null,
    val isReversal: Boolean = false,
)

@Serializable
data class StreakProjection(
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val graceAvailable: Int = 0,
    val graceGrantedOnce: Boolean = false,
    val graceEnabled: Boolean = true,
    val earnedDaysSinceGraceUse: Int = 0,
    val totalActiveDays: Int = 0,
    val totalProtectedDays: Int = 0,
    val reconciledThroughSequenceId: Long = 0,
    val lastEarnedSequenceId: Long? = null,
    val lastGraceUsedSequenceId: Long? = null,
    val revision: Long = 0,
) {
    val hasHistory: Boolean get() = totalActiveDays > 0
}

@Serializable
data class DayStripEntry(
    val sequenceId: Long?,
    val localDateIso: String,
    val shortDayLabel: String,
    val status: DayStatus,
    val isToday: Boolean,
)

data class StreakDerivation(
    val projection: StreakProjection,
    val derivedDays: List<EarningDay>,
    val graceJustUsedOnSequenceId: Long? = null,
    val gapJustOccurred: Boolean = false,
    val milestoneReached: Int? = null,
)

/**
 * Deterministic, pure streak calculation engine implementing every rule from Section 05:
 * - One unified streak across task output, offline confirmation, >=2 min focus,
 *   >=2 min or concrete accessible recovery, and applied learning.
 * - Current open day is never marked missed.
 * - 1 free grace credit granted on the very first earned day (cap = 1).
 * - Replenishes after 7 distinct earned days following consumption.
 * - Protected days preserve current run without adding work or inflating bestStreak.
 * - Reversals recompute deterministically from remaining non-reversed qualifying events.
 */
object StreakCalculator {
    const val MIN_TIMED_SECONDS = 120
    const val GRACE_CAP = 1
    const val GRACE_REPLENISH_EARNED_DAYS = 7
    val MILESTONE_DAYS = setOf(7, 30, 100, 365)

    fun isQualifying(
        category: ActivityCategory,
        activeSeconds: Int = 0,
        hasNonEmptyOutput: Boolean = false,
        explicitConcreteConfirmation: Boolean = false,
    ): Boolean = when (category) {
        ActivityCategory.TASK_OUTPUT -> hasNonEmptyOutput
        ActivityCategory.OFFLINE_CONFIRMATION -> explicitConcreteConfirmation
        ActivityCategory.FOCUS_INTERVAL -> activeSeconds >= MIN_TIMED_SECONDS || hasNonEmptyOutput
        ActivityCategory.RECOVERY_ACTIVITY -> activeSeconds >= MIN_TIMED_SECONDS || explicitConcreteConfirmation
        ActivityCategory.APPLIED_LEARNING -> hasNonEmptyOutput
    }

    /**
     * Recomputes the full streak state chronologically across [orderedDays] (where the final
     * entry is the currently open day with [currentSequenceId]) using [events].
     */
    fun derive(
        orderedDays: List<EarningDay>,
        events: List<ActivityEvent>,
        currentSequenceId: Long,
        graceEnabled: Boolean,
        previousProjection: StreakProjection = StreakProjection(),
        revision: Long = previousProjection.revision + 1,
    ): StreakDerivation {
        if (orderedDays.isEmpty()) {
            return StreakDerivation(
                projection = previousProjection.copy(
                    graceEnabled = graceEnabled,
                    reconciledThroughSequenceId = currentSequenceId,
                    revision = revision,
                ),
                derivedDays = emptyList(),
            )
        }

        val reversedTargetIds = events
            .filter { it.isReversal && it.reversedByEventId != null }
            .mapNotNull { it.reversedByEventId }
            .toSet()

        val earnedDaySeqs = events
            .filter { !it.isReversal && it.qualifying && it.eventId !in reversedTargetIds }
            .map { it.earningDaySequenceId }
            .toSet()

        var current = 0
        var best = 0
        var graceBalance = 0
        var graceGrantedOnce = false
        var waitingToReplenish = false
        var earnedSinceGraceUse = 0
        var totalActive = 0
        var totalProtected = 0
        var lastEarnedSeq: Long? = null
        var lastGraceUsedSeq: Long? = null

        val sorted = orderedDays.sortedBy { it.sequenceId }
        val resultDays = mutableListOf<EarningDay>()
        var newlyUsedGraceSeq: Long? = null
        var gapOccurred = false

        for (day in sorted) {
            val isOpen = day.sequenceId == currentSequenceId
            val isFuture = day.sequenceId > currentSequenceId
            if (isFuture) {
                resultDays.add(day.copy(status = DayStatus.FUTURE))
                continue
            }

            val earned = day.sequenceId in earnedDaySeqs
            if (earned) {
                current += 1
                totalActive += 1
                lastEarnedSeq = day.sequenceId
                if (current > best) best = current

                if (!graceGrantedOnce) {
                    graceGrantedOnce = true
                    graceBalance = GRACE_CAP
                    waitingToReplenish = false
                    earnedSinceGraceUse = 0
                } else if (waitingToReplenish) {
                    earnedSinceGraceUse += 1
                    if (earnedSinceGraceUse >= GRACE_REPLENISH_EARNED_DAYS) {
                        graceBalance = GRACE_CAP
                        waitingToReplenish = false
                        earnedSinceGraceUse = 0
                    }
                }
                resultDays.add(day.copy(status = DayStatus.EARNED))
            } else if (isOpen) {
                // Open day is never marked missed and never consumes grace
                resultDays.add(day.copy(status = DayStatus.OPEN))
            } else if (day.isZoneMigrationBridge && current > 0) {
                // Zone-migration label jump never consumes grace or breaks a run
                resultDays.add(day.copy(status = DayStatus.PROTECTED))
            } else {
                // Closed empty day
                if (current > 0) {
                    if (graceEnabled && graceBalance > 0) {
                        graceBalance -= 1
                        totalProtected += 1
                        waitingToReplenish = true
                        earnedSinceGraceUse = 0
                        lastGraceUsedSeq = day.sequenceId
                        if (day.sequenceId > previousProjection.reconciledThroughSequenceId) {
                            newlyUsedGraceSeq = day.sequenceId
                        }
                        resultDays.add(day.copy(status = DayStatus.PROTECTED))
                    } else {
                        current = 0
                        if (day.sequenceId > previousProjection.reconciledThroughSequenceId) {
                            gapOccurred = true
                        }
                        resultDays.add(day.copy(status = DayStatus.MISSED))
                    }
                } else {
                    resultDays.add(day.copy(status = DayStatus.MISSED))
                }
            }
        }

        // Preserve historical best even if older days were pruned later
        val effectiveBest = maxOf(best, previousProjection.bestStreak)

        val todayEarned = currentSequenceId in earnedDaySeqs
        val milestone = if (todayEarned && current in MILESTONE_DAYS && previousProjection.currentStreak < current) {
            current
        } else {
            null
        }

        return StreakDerivation(
            projection = StreakProjection(
                currentStreak = current,
                bestStreak = effectiveBest,
                graceAvailable = graceBalance.coerceIn(0, GRACE_CAP),
                graceGrantedOnce = graceGrantedOnce,
                graceEnabled = graceEnabled,
                earnedDaysSinceGraceUse = earnedSinceGraceUse,
                totalActiveDays = totalActive,
                totalProtectedDays = totalProtected,
                reconciledThroughSequenceId = currentSequenceId,
                lastEarnedSequenceId = lastEarnedSeq,
                lastGraceUsedSequenceId = lastGraceUsedSeq,
                revision = revision,
            ),
            derivedDays = resultDays,
            graceJustUsedOnSequenceId = newlyUsedGraceSeq,
            gapJustOccurred = gapOccurred && current == 0,
            milestoneReached = milestone,
        )
    }

    /**
     * Builds the 7-day calendar strip ending with today (or showing 6 past + today).
     */
    fun buildSevenDayStrip(
        derivedDays: List<EarningDay>,
        today: EarningDay,
    ): List<DayStripEntry> {
        val byDate = derivedDays.associateBy { it.localDate }
        val todayDate = today.localDate
        val labels = listOf("M", "T", "W", "T", "F", "S", "S")
        return (-6L..0L).map { offset ->
            val date = todayDate.plusDays(offset)
            val matched = byDate[date]
            val isToday = offset == 0L
            val status = when {
                matched != null -> matched.status
                isToday -> DayStatus.OPEN
                offset > 0 -> DayStatus.FUTURE
                else -> DayStatus.FUTURE // No history yet before user joined
            }
            DayStripEntry(
                sequenceId = matched?.sequenceId,
                localDateIso = date.toString(),
                shortDayLabel = labels[date.dayOfWeek.value - 1],
                status = status,
                isToday = isToday,
            )
        }
    }
}
