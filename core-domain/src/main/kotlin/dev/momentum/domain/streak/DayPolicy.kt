package dev.momentum.domain.streak

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Persisted calendar earning day.
 *
 * Uses a monotonic [sequenceId] so crossing the international date line or changing the
 * home ZoneId never creates duplicate credits on a repeated calendar date label or falsely
 * consumes grace for a skipped label caused purely by zone migration.
 */
@Serializable
data class EarningDay(
    val sequenceId: Long,
    val localDateIso: String,
    val zoneId: String,
    val startUtcEpochMs: Long,
    val endUtcEpochMs: Long,
    val status: DayStatus = DayStatus.OPEN,
    val isZoneMigrationBridge: Boolean = false,
) {
    val localDate: LocalDate get() = LocalDate.parse(localDateIso)
    val zone: ZoneId get() = ZoneId.of(zoneId)
    val startInstant: Instant get() = Instant.ofEpochMilli(startUtcEpochMs)
    val endInstant: Instant get() = Instant.ofEpochMilli(endUtcEpochMs)
}

@Serializable
enum class DayStatus {
    EARNED,
    PROTECTED,
    MISSED,
    OPEN,
    FUTURE,
}

@Serializable
data class HomeZonePolicy(
    val activeZoneId: String,
    val pendingZoneId: String? = null,
    val pendingEffectiveAfterSequenceId: Long? = null,
)

/**
 * Calendar boundary policy using java.time ZoneId rules (DST-safe; never assumes 86,400 s).
 */
class DayPolicy {

    fun dayStartInstant(date: LocalDate, zone: ZoneId): Instant =
        date.atStartOfDay(zone).toInstant()

    fun dayEndInstant(date: LocalDate, zone: ZoneId): Instant =
        date.plusDays(1).atStartOfDay(zone).toInstant()

    fun localDateFor(instant: Instant, zone: ZoneId): LocalDate =
        instant.atZone(zone).toLocalDate()

    fun createDay(sequenceId: Long, date: LocalDate, zone: ZoneId): EarningDay {
        val start = dayStartInstant(date, zone)
        val end = dayEndInstant(date, zone)
        return EarningDay(
            sequenceId = sequenceId,
            localDateIso = date.toString(),
            zoneId = zone.id,
            startUtcEpochMs = start.toEpochMilli(),
            endUtcEpochMs = end.toEpochMilli(),
            status = DayStatus.OPEN,
        )
    }

    /**
     * Requests a home zone change that takes effect only after the current earning day closes,
     * preserving historical day assignments and preventing instant double-crediting.
     */
    fun scheduleZoneChange(
        currentPolicy: HomeZonePolicy,
        currentDay: EarningDay,
        newZoneId: ZoneId,
    ): HomeZonePolicy {
        if (currentPolicy.activeZoneId == newZoneId.id) {
            return currentPolicy.copy(pendingZoneId = null, pendingEffectiveAfterSequenceId = null)
        }
        return currentPolicy.copy(
            pendingZoneId = newZoneId.id,
            pendingEffectiveAfterSequenceId = currentDay.sequenceId,
        )
    }

    data class ReconciliationTimeline(
        val policy: HomeZonePolicy,
        val closedAndCurrentDays: List<EarningDay>,
        val clockMovedBackwardWarning: Boolean = false,
    )

    /**
     * Advances from [lastDay] up to the earning day covering [now].
     *
     * Handles:
     * - Normal day rollovers and multi-day gaps
     * - DST spring-forward (23 h) and fall-back (25 h) days accurately via ZoneId
     * - Deferred home zone changes (never skipping/consuming grace for a date-line jump)
     * - Backward manual clock anomalies (returns warning and keeps current day open)
     */
    fun advanceTimeline(
        lastDay: EarningDay,
        now: Instant,
        policy: HomeZonePolicy,
    ): ReconciliationTimeline {
        if (now.isBefore(lastDay.startInstant)) {
            return ReconciliationTimeline(
                policy = policy,
                closedAndCurrentDays = listOf(lastDay),
                clockMovedBackwardWarning = true,
            )
        }
        if (now.isBefore(lastDay.endInstant)) {
            return ReconciliationTimeline(
                policy = policy,
                closedAndCurrentDays = listOf(lastDay),
            )
        }

        val days = mutableListOf(lastDay)
        var currentPolicy = policy
        var cursorDay = lastDay

        // Apply pending zone change right after the day it was queued on closes
        val pendingZone = currentPolicy.pendingZoneId
        val effectiveAfter = currentPolicy.pendingEffectiveAfterSequenceId
        if (pendingZone != null && effectiveAfter != null && cursorDay.sequenceId >= effectiveAfter) {
            val newZone = ZoneId.of(pendingZone)
            val newLocalDate = localDateFor(now, newZone)
            val nextStart = if (dayStartInstant(newLocalDate, newZone).isBefore(cursorDay.endInstant)) {
                cursorDay.endInstant
            } else {
                dayStartInstant(newLocalDate, newZone)
            }
            val nextEnd = dayEndInstant(newLocalDate, newZone).let { candidateEnd ->
                if (!candidateEnd.isAfter(nextStart)) nextStart.plus(1, ChronoUnit.DAYS) else candidateEnd
            }
            val migratedDay = EarningDay(
                sequenceId = cursorDay.sequenceId + 1,
                localDateIso = newLocalDate.toString(),
                zoneId = newZone.id,
                startUtcEpochMs = nextStart.toEpochMilli(),
                endUtcEpochMs = nextEnd.toEpochMilli(),
                status = DayStatus.OPEN,
                isZoneMigrationBridge = true,
            )
            currentPolicy = HomeZonePolicy(activeZoneId = newZone.id)
            days.add(migratedDay)
            // If now is still past migratedDay (e.g., long travel gap after migration), continue normally
            cursorDay = migratedDay
            if (now.isBefore(cursorDay.endInstant)) {
                return ReconciliationTimeline(currentPolicy, days)
            }
        }

        val activeZone = ZoneId.of(currentPolicy.activeZoneId)
        val targetLocalDate = localDateFor(now, activeZone)
        var nextDate = cursorDay.localDate.plusDays(1)
        var nextSeq = cursorDay.sequenceId + 1

        // Guard against pathological clocks centuries ahead: bound explicit loop to 3660 days
        val gap = ChronoUnit.DAYS.between(cursorDay.localDate, targetLocalDate)
        if (gap > 3660L) {
            // Insert one placeholder gap bridge and jump directly to today to stay bounded
            val placeholder = createDay(nextSeq, cursorDay.localDate.plusDays(1), activeZone)
            days.add(placeholder)
            days.add(createDay(nextSeq + 1, targetLocalDate, activeZone))
            return ReconciliationTimeline(currentPolicy, days, clockMovedBackwardWarning = true)
        }

        while (!nextDate.isAfter(targetLocalDate)) {
            val created = createDay(nextSeq, nextDate, activeZone)
            days.add(created)
            nextDate = nextDate.plusDays(1)
            nextSeq += 1
        }

        return ReconciliationTimeline(currentPolicy, days)
    }

    fun assignCompletionDay(
        completionInstant: Instant,
        currentDay: EarningDay,
        policy: HomeZonePolicy,
    ): ReconciliationTimeline = advanceTimeline(currentDay, completionInstant, policy)
}
