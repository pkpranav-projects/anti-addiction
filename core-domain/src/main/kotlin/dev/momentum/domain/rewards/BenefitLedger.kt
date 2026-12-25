package dev.momentum.domain.rewards

import kotlinx.serialization.Serializable

@Serializable
enum class LedgerCurrency {
    XP,
    ENTERTAINMENT_SECONDS,
}

@Serializable
enum class LedgerEntryType {
    AWARD,
    REVERSAL,
    ACCRUE,
    RESERVE,
    SPEND,
    REFUND,
    EXPIRE,
}

@Serializable
enum class XpActivityType(val defaultXp: Int, val label: String) {
    REST_CHECK_IN(0, "Recovery check-in"),
    SMALL_TASK(10, "Small task"),
    FOCUS_15_MIN(25, "15-min focus session"),
    STRUCTURED_PRACTICE(30, "Structured skill practice"),
    MILESTONE(100, "Milestone completed"),
    PROJECT_COMPLETE(500, "Project completed"),
}

@Serializable
data class LedgerEntry(
    val entryId: String,
    val sourceKey: String,
    val currency: LedgerCurrency,
    val type: LedgerEntryType,
    val amount: Int,
    val earningDateIso: String,
    val createdAtUtcEpochMs: Long,
    val reasonLabel: String,
    val skillTag: String? = null,
    val reservationId: String? = null,
    val reversesEntryId: String? = null,
    val activityId: String? = null,
)

@Serializable
data class SkillProgress(
    val skillTag: String,
    val totalXp: Int,
    val level: Int,
    val xpIntoCurrentLevel: Int,
    val xpPerLevel: Int = BenefitLedger.XP_PER_LEVEL,
)

@Serializable
data class RewardShelfItem(
    val id: String,
    val title: String,
    val targetCount: Int,
    val targetType: RewardTargetType,
    val currentCount: Int = 0,
    val status: RewardShelfStatus = RewardShelfStatus.IN_PROGRESS,
    val enjoyedAtUtcEpochMs: Long? = null,
)

@Serializable
enum class RewardTargetType {
    SMALL_ACTIONS,
    MILESTONES,
    PROJECTS,
}

@Serializable
enum class RewardShelfStatus {
    IN_PROGRESS,
    AVAILABLE,
    ENJOYED,
}

@Serializable
data class EarnedEntertainmentPolicy(
    val enabled: Boolean = false, // Disabled by default per Section 12
    val eligibleGroupIds: Set<String> = emptySet(),
    val focusSecondsPerBatch: Int = 900, // 15 full active minutes
    val earnedSecondsPerBatch: Int = 300, // 5 earned minutes
    val dailyIssuanceCapSeconds: Int = 1800, // 30 min/day ceiling
    val carryoverEnabled: Boolean = false,
)

@Serializable
data class EntertainmentBalance(
    val dateIso: String,
    val accruedSeconds: Int,
    val reservedSeconds: Int,
    val spentSeconds: Int,
    val refundedSeconds: Int,
    val expiredSeconds: Int,
    val availableSeconds: Int,
    val carryoverRemainderFocusSeconds: Int,
)

/**
 * Append-only, reversible, integer-arithmetic ledger for XP and optional Earned Entertainment.
 *
 * Invariants (A22-A25):
 * - Zero floating point arithmetic.
 * - Unique source keys prevent double awards or double charges on replay/retry.
 * - For a single shared [activityId] satisfying multiple activity conditions, only the
 *   highest applicable XP rate is granted (never summed).
 * - Earned entertainment balances never go negative; unused daily balances expire at midnight.
 */
object BenefitLedger {
    const val XP_PER_LEVEL = 250

    fun computeLevel(totalXp: Int): Int =
        1 + (totalXp.coerceAtLeast(0) / XP_PER_LEVEL)

    fun computeSkillProgress(entries: List<LedgerEntry>): List<SkillProgress> {
        val activeXpBySkill = mutableMapOf<String, Int>()
        val reversedIds = entries.filter { it.type == LedgerEntryType.REVERSAL }.mapNotNull { it.reversesEntryId }.toSet()
        for (entry in entries) {
            if (entry.currency != LedgerCurrency.XP) continue
            if (entry.type != LedgerEntryType.AWARD) continue
            if (entry.entryId in reversedIds) continue
            val tag = entry.skillTag?.takeIf { it.isNotBlank() } ?: "General"
            activeXpBySkill[tag] = (activeXpBySkill[tag] ?: 0) + entry.amount
        }
        return activeXpBySkill.entries
            .sortedByDescending { it.value }
            .map { (tag, xp) ->
                val safeXp = xp.coerceAtLeast(0)
                SkillProgress(
                    skillTag = tag,
                    totalXp = safeXp,
                    level = computeLevel(safeXp),
                    xpIntoCurrentLevel = safeXp % XP_PER_LEVEL,
                )
            }
    }

    fun totalXp(entries: List<LedgerEntry>): Int {
        val reversedIds = entries.filter { it.type == LedgerEntryType.REVERSAL }.mapNotNull { it.reversesEntryId }.toSet()
        return entries
            .filter { it.currency == LedgerCurrency.XP && it.type == LedgerEntryType.AWARD && it.entryId !in reversedIds }
            .sumOf { it.amount }
            .coerceAtLeast(0)
    }

    /**
     * Plans a single idempotent XP entry for an activity.
     * If another non-reversed award already exists for the same [activityId]:
     * - If the new [type] has a higher rate, emits a reversal of the old one plus the new award
     *   (or a delta adjustment) so the user receives the highest single rate, never the sum.
     * - If equal or lower, returns empty list.
     */
    fun planActivityXpAward(
        existingEntries: List<LedgerEntry>,
        activityId: String,
        sourceKey: String,
        type: XpActivityType,
        earningDateIso: String,
        nowUtcMs: Long,
        skillTag: String?,
        reasonLabel: String = type.label,
    ): List<LedgerEntry> {
        if (type.defaultXp <= 0) return emptyList()
        if (existingEntries.any { it.sourceKey == sourceKey }) return emptyList()

        val reversedIds = existingEntries
            .filter { it.type == LedgerEntryType.REVERSAL }
            .mapNotNull { it.reversesEntryId }
            .toSet()

        val existingForActivity = existingEntries.filter {
            it.currency == LedgerCurrency.XP &&
                it.type == LedgerEntryType.AWARD &&
                it.activityId == activityId &&
                it.entryId !in reversedIds
        }

        if (existingForActivity.isEmpty()) {
            return listOf(
                LedgerEntry(
                    entryId = "xp-$sourceKey",
                    sourceKey = sourceKey,
                    currency = LedgerCurrency.XP,
                    type = LedgerEntryType.AWARD,
                    amount = type.defaultXp,
                    earningDateIso = earningDateIso,
                    createdAtUtcEpochMs = nowUtcMs,
                    reasonLabel = reasonLabel,
                    skillTag = skillTag,
                    activityId = activityId,
                ),
            )
        }

        val currentMax = existingForActivity.maxOf { it.amount }
        if (type.defaultXp <= currentMax) return emptyList()

        // Replace existing lower award(s) with the higher single rate
        val result = mutableListOf<LedgerEntry>()
        existingForActivity.forEach { old ->
            result += LedgerEntry(
                entryId = "xp-rev-$sourceKey-${old.entryId}",
                sourceKey = "rev-$sourceKey-${old.entryId}",
                currency = LedgerCurrency.XP,
                type = LedgerEntryType.REVERSAL,
                amount = -old.amount,
                earningDateIso = earningDateIso,
                createdAtUtcEpochMs = nowUtcMs,
                reasonLabel = "Upgraded to higher activity rate",
                skillTag = old.skillTag,
                reversesEntryId = old.entryId,
                activityId = activityId,
            )
        }
        result += LedgerEntry(
            entryId = "xp-$sourceKey",
            sourceKey = sourceKey,
            currency = LedgerCurrency.XP,
            type = LedgerEntryType.AWARD,
            amount = type.defaultXp,
            earningDateIso = earningDateIso,
            createdAtUtcEpochMs = nowUtcMs,
            reasonLabel = reasonLabel,
            skillTag = skillTag,
            activityId = activityId,
        )
        return result
    }

    /**
     * One-time bonus entry for a milestone (+100) or project (+500).
     * Never re-awards on reopening or editing.
     */
    fun planOneTimeBonus(
        existingEntries: List<LedgerEntry>,
        uniqueMilestoneOrProjectId: String,
        type: XpActivityType,
        earningDateIso: String,
        nowUtcMs: Long,
        skillTag: String?,
        reasonLabel: String = type.label,
    ): LedgerEntry? {
        require(type == XpActivityType.MILESTONE || type == XpActivityType.PROJECT_COMPLETE)
        val sourceKey = "bonus-${type.name.lowercase()}-$uniqueMilestoneOrProjectId"
        if (existingEntries.any { it.sourceKey == sourceKey }) return null
        return LedgerEntry(
            entryId = "xp-$sourceKey",
            sourceKey = sourceKey,
            currency = LedgerCurrency.XP,
            type = LedgerEntryType.AWARD,
            amount = type.defaultXp,
            earningDateIso = earningDateIso,
            createdAtUtcEpochMs = nowUtcMs,
            reasonLabel = reasonLabel,
            skillTag = skillTag,
            activityId = uniqueMilestoneOrProjectId,
        )
    }

    /**
     * Computes accrued earned entertainment seconds from total qualifying active focus seconds
     * on [earningDateIso] (handles partial 14m + 1m -> 15m -> 5m earned, capped at 30m/day).
     */
    fun planEntertainmentAccrual(
        existingEntries: List<LedgerEntry>,
        policy: EarnedEntertainmentPolicy,
        earningDateIso: String,
        totalActiveQualifyingFocusSecondsToday: Int,
        nowUtcMs: Long,
        sourceKey: String,
    ): LedgerEntry? {
        if (!policy.enabled) return null
        if (existingEntries.any { it.sourceKey == sourceKey }) return null
        if (policy.focusSecondsPerBatch <= 0 || policy.earnedSecondsPerBatch <= 0) return null

        val completedBatches = totalActiveQualifyingFocusSecondsToday.coerceAtLeast(0) / policy.focusSecondsPerBatch
        val entitledSeconds = minOf(
            completedBatches * policy.earnedSecondsPerBatch,
            policy.dailyIssuanceCapSeconds.coerceAtLeast(0),
        )
        val alreadyAccrued = existingEntries
            .filter {
                it.currency == LedgerCurrency.ENTERTAINMENT_SECONDS &&
                    it.earningDateIso == earningDateIso &&
                    it.type == LedgerEntryType.ACCRUE
            }
            .sumOf { it.amount }
        val delta = entitledSeconds - alreadyAccrued
        if (delta <= 0) return null

        return LedgerEntry(
            entryId = "ent-acc-$sourceKey",
            sourceKey = sourceKey,
            currency = LedgerCurrency.ENTERTAINMENT_SECONDS,
            type = LedgerEntryType.ACCRUE,
            amount = delta,
            earningDateIso = earningDateIso,
            createdAtUtcEpochMs = nowUtcMs,
            reasonLabel = "Earned from focused practice",
        )
    }

    fun computeEntertainmentBalance(
        entries: List<LedgerEntry>,
        dateIso: String,
        totalActiveQualifyingFocusSecondsToday: Int,
        policy: EarnedEntertainmentPolicy,
    ): EntertainmentBalance {
        val dayEntries = entries.filter {
            it.currency == LedgerCurrency.ENTERTAINMENT_SECONDS && it.earningDateIso == dateIso
        }
        val accrued = dayEntries.filter { it.type == LedgerEntryType.ACCRUE }.sumOf { it.amount }
        val reserved = dayEntries.filter { it.type == LedgerEntryType.RESERVE }.sumOf { it.amount }
        val spent = dayEntries.filter { it.type == LedgerEntryType.SPEND }.sumOf { it.amount }
        val refunded = dayEntries.filter { it.type == LedgerEntryType.REFUND }.sumOf { it.amount }
        val expired = dayEntries.filter { it.type == LedgerEntryType.EXPIRE }.sumOf { it.amount }

        // Available = accrued - reserved + refunded - expired (never negative)
        val available = (accrued - reserved + refunded - expired).coerceAtLeast(0)
        val remainderFocus = if (policy.focusSecondsPerBatch > 0) {
            totalActiveQualifyingFocusSecondsToday.coerceAtLeast(0) % policy.focusSecondsPerBatch
        } else {
            0
        }
        return EntertainmentBalance(
            dateIso = dateIso,
            accruedSeconds = accrued,
            reservedSeconds = reserved,
            spentSeconds = spent,
            refundedSeconds = refunded,
            expiredSeconds = expired,
            availableSeconds = available,
            carryoverRemainderFocusSeconds = remainderFocus,
        )
    }

    fun planReserve(
        existingEntries: List<LedgerEntry>,
        policy: EarnedEntertainmentPolicy,
        dateIso: String,
        reservationId: String,
        requestedSeconds: Int,
        totalFocusSecondsToday: Int,
        nowUtcMs: Long,
    ): Result<LedgerEntry> {
        if (!policy.enabled) return Result.failure(IllegalStateException("Earned entertainment is disabled."))
        val sourceKey = "reserve-$reservationId"
        existingEntries.firstOrNull { it.sourceKey == sourceKey }?.let { return Result.success(it) }
        val bal = computeEntertainmentBalance(existingEntries, dateIso, totalFocusSecondsToday, policy)
        val safeRequest = requestedSeconds.coerceAtLeast(0)
        if (safeRequest == 0) return Result.failure(IllegalArgumentException("Select a positive duration."))
        if (safeRequest > bal.availableSeconds) {
            return Result.failure(IllegalStateException("Not enough earned minutes available."))
        }
        return Result.success(
            LedgerEntry(
                entryId = "ent-res-$reservationId",
                sourceKey = sourceKey,
                currency = LedgerCurrency.ENTERTAINMENT_SECONDS,
                type = LedgerEntryType.RESERVE,
                amount = safeRequest,
                earningDateIso = dateIso,
                createdAtUtcEpochMs = nowUtcMs,
                reasonLabel = "Reserved for timed pass",
                reservationId = reservationId,
            ),
        )
    }

    /**
     * Settles a reservation into SPEND + optional REFUND of unused seconds. Idempotent per reservationId.
     */
    fun planSettleReservation(
        existingEntries: List<LedgerEntry>,
        reservationId: String,
        verifiedSpentSeconds: Int,
        dateIso: String,
        nowUtcMs: Long,
    ): List<LedgerEntry> {
        val reserve = existingEntries.firstOrNull {
            it.type == LedgerEntryType.RESERVE && it.reservationId == reservationId
        } ?: return emptyList()
        val alreadySettled = existingEntries.any {
            it.reservationId == reservationId &&
                (it.type == LedgerEntryType.SPEND || it.type == LedgerEntryType.REFUND)
        }
        if (alreadySettled) return emptyList()

        val spent = verifiedSpentSeconds.coerceIn(0, reserve.amount)
        val refund = (reserve.amount - spent).coerceAtLeast(0)
        val out = mutableListOf<LedgerEntry>()
        if (spent > 0) {
            out += LedgerEntry(
                entryId = "ent-spend-$reservationId",
                sourceKey = "spend-$reservationId",
                currency = LedgerCurrency.ENTERTAINMENT_SECONDS,
                type = LedgerEntryType.SPEND,
                amount = spent,
                earningDateIso = reserve.earningDateIso,
                createdAtUtcEpochMs = nowUtcMs,
                reasonLabel = "Spent during timed pass",
                reservationId = reservationId,
            )
        }
        if (refund > 0 && reserve.earningDateIso == dateIso) {
            out += LedgerEntry(
                entryId = "ent-ref-$reservationId",
                sourceKey = "refund-$reservationId",
                currency = LedgerCurrency.ENTERTAINMENT_SECONDS,
                type = LedgerEntryType.REFUND,
                amount = refund,
                earningDateIso = reserve.earningDateIso,
                createdAtUtcEpochMs = nowUtcMs,
                reasonLabel = "Unused pass refunded",
                reservationId = reservationId,
            )
        } else if (refund > 0) {
            // Midnight passed: unused seconds expire instead of carrying over
            out += LedgerEntry(
                entryId = "ent-exp-settle-$reservationId",
                sourceKey = "expire-settle-$reservationId",
                currency = LedgerCurrency.ENTERTAINMENT_SECONDS,
                type = LedgerEntryType.EXPIRE,
                amount = refund,
                earningDateIso = reserve.earningDateIso,
                createdAtUtcEpochMs = nowUtcMs,
                reasonLabel = "Unused balance expired at midnight",
                reservationId = reservationId,
            )
        }
        return out
    }

    /**
     * Expires unused balances from any date earlier than [currentDateIso] when carryover is off.
     */
    fun planMidnightExpirations(
        existingEntries: List<LedgerEntry>,
        policy: EarnedEntertainmentPolicy,
        currentDateIso: String,
        nowUtcMs: Long,
    ): List<LedgerEntry> {
        if (policy.carryoverEnabled) return emptyList()
        val pastDates = existingEntries
            .filter { it.currency == LedgerCurrency.ENTERTAINMENT_SECONDS && it.earningDateIso < currentDateIso }
            .map { it.earningDateIso }
            .toSet()

        return pastDates.mapNotNull { oldDate ->
            val key = "expire-day-$oldDate"
            if (existingEntries.any { it.sourceKey == key }) return@mapNotNull null
            val bal = computeEntertainmentBalance(existingEntries, oldDate, 0, policy)
            if (bal.availableSeconds <= 0) return@mapNotNull null
            LedgerEntry(
                entryId = "ent-exp-$oldDate",
                sourceKey = key,
                currency = LedgerCurrency.ENTERTAINMENT_SECONDS,
                type = LedgerEntryType.EXPIRE,
                amount = bal.availableSeconds,
                earningDateIso = oldDate,
                createdAtUtcEpochMs = nowUtcMs,
                reasonLabel = "Expired unused daily balance",
            )
        }
    }
}
