package dev.momentum.domain.streak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class StreakFixturesTest {

    private val policy = DayPolicy()
    private val utc = ZoneId.of("UTC")

    private fun buildDays(startIso: String, count: Int, zone: ZoneId = utc): List<EarningDay> {
        val startDate = LocalDate.parse(startIso)
        return (0 until count).map { idx ->
            policy.createDay((idx + 1).toLong(), startDate.plusDays(idx.toLong()), zone)
        }
    }

    private fun event(
        id: String,
        day: EarningDay,
        category: ActivityCategory = ActivityCategory.TASK_OUTPUT,
        qualifying: Boolean = true,
        isReversal: Boolean = false,
        reversesId: String? = null,
    ) = ActivityEvent(
        eventId = id,
        sourceOccurrenceId = "occ-$id",
        category = category,
        qualifying = qualifying,
        completedAtUtcEpochMs = day.startUtcEpochMs + 3600_000L,
        earningDaySequenceId = day.sequenceId,
        localDateIso = day.localDateIso,
        zoneId = day.zoneId,
        summary = "test",
        isReversal = isReversal,
        reversedByEventId = reversesId,
    )

    @Test
    fun `monday to saturday complete reference sequence from section 05`() {
        val days = buildDays("2026-12-21", 6) // Mon..Sat
        val mon = days[0]
        val tue = days[1]
        val wed = days[2]
        val thu = days[3]
        val sat = days[5]

        // Monday opens widget and leaves -> 0 credits
        var res = StreakCalculator.derive(listOf(mon), emptyList(), mon.sequenceId, graceEnabled = true)
        assertEquals(0, res.projection.currentStreak)
        assertEquals(0, res.projection.totalActiveDays)

        // Monday saves task + finishes focus -> 1 active day, 2 distinct completions
        val monEvents = listOf(
            event("e1", mon, ActivityCategory.TASK_OUTPUT),
            event("e2", mon, ActivityCategory.FOCUS_INTERVAL),
        )
        res = StreakCalculator.derive(listOf(mon), monEvents, mon.sequenceId, graceEnabled = true)
        assertEquals(1, res.projection.currentStreak)
        assertEquals(1, res.projection.totalActiveDays)
        assertEquals(1, res.projection.graceAvailable) // First earned day grants 1 free grace credit

        // Tuesday finishes recovery -> 2 active days
        val tueEvents = monEvents + event("e3", tue, ActivityCategory.RECOVERY_ACTIVITY)
        res = StreakCalculator.derive(listOf(mon, tue), tueEvents, tue.sequenceId, graceEnabled = true)
        assertEquals(2, res.projection.currentStreak)
        assertEquals(2, res.projection.totalActiveDays)

        // Wednesday empty, Thursday opens -> 2 active days, Wednesday protected, grace balance 0
        res = StreakCalculator.derive(listOf(mon, tue, wed, thu), tueEvents, thu.sequenceId, graceEnabled = true, previousProjection = res.projection)
        assertEquals(2, res.projection.currentStreak)
        assertEquals(2, res.projection.totalActiveDays)
        assertEquals(1, res.projection.totalProtectedDays)
        assertEquals(0, res.projection.graceAvailable)
        assertEquals(DayStatus.PROTECTED, res.derivedDays[2].status)
        assertEquals(DayStatus.OPEN, res.derivedDays[3].status) // Open today is never missed
        assertEquals(wed.sequenceId, res.graceJustUsedOnSequenceId)

        // Thursday completes a task -> 3 active days
        val thuEvents = tueEvents + event("e4", thu, ActivityCategory.TASK_OUTPUT)
        res = StreakCalculator.derive(listOf(mon, tue, wed, thu), thuEvents, thu.sequenceId, graceEnabled = true, previousProjection = res.projection)
        assertEquals(3, res.projection.currentStreak)
        assertEquals(3, res.projection.bestStreak)
        assertEquals(3, res.projection.totalActiveDays)

        // Friday empty, Saturday opens -> Current 0, best 3, all earlier work retained
        res = StreakCalculator.derive(days, thuEvents, sat.sequenceId, graceEnabled = true, previousProjection = res.projection)
        assertEquals(0, res.projection.currentStreak)
        assertEquals(3, res.projection.bestStreak)
        assertEquals(DayStatus.MISSED, res.derivedDays[4].status)
        assertTrue(res.gapJustOccurred)

        // Saturday saves first result -> Current 1, best 3
        val satEvents = thuEvents + event("e5", sat, ActivityCategory.TASK_OUTPUT)
        res = StreakCalculator.derive(days, satEvents, sat.sequenceId, graceEnabled = true, previousProjection = res.projection)
        assertEquals(1, res.projection.currentStreak)
        assertEquals(3, res.projection.bestStreak)
    }

    @Test
    fun `grace off resets run on single missed closed day without consuming balance`() {
        val days = buildDays("2026-12-21", 3)
        val events = listOf(event("e1", days[0]))
        val res = StreakCalculator.derive(days, events, days[2].sequenceId, graceEnabled = false)
        assertEquals(0, res.projection.currentStreak)
        assertEquals(1, res.projection.bestStreak)
        assertEquals(0, res.projection.totalProtectedDays)
        assertEquals(1, res.projection.graceAvailable) // Balance preserved, not consumed
        assertEquals(DayStatus.MISSED, res.derivedDays[1].status)
    }

    @Test
    fun `grace replenishes after seven distinct earned days and caps at one`() {
        val days = buildDays("2026-12-01", 12)
        // Earn day 1, miss day 2 (consumes grace), earn days 3..9 (7 earned days)
        val evs = mutableListOf(event("d1", days[0]))
        for (i in 2..8) {
            evs += event("d${i + 1}", days[i])
        }
        val afterSix = StreakCalculator.derive(days.take(8), evs.filter { it.earningDaySequenceId <= 8 }, 8L, graceEnabled = true)
        assertEquals(0, afterSix.projection.graceAvailable)
        assertEquals(6, afterSix.projection.earnedDaysSinceGraceUse)

        val afterSeven = StreakCalculator.derive(days.take(9), evs, 9L, graceEnabled = true)
        assertEquals(1, afterSeven.projection.graceAvailable)
        assertEquals(8, afterSeven.projection.currentStreak)

        // Earn 3 more days -> still capped at 1
        val more = evs + (9..11).map { event("d${it + 1}", days[it]) }
        val capped = StreakCalculator.derive(days, more, 12L, graceEnabled = true)
        assertEquals(1, capped.projection.graceAvailable)
    }

    @Test
    fun `reversal preserves day when another qualifying event remains`() {
        val days = buildDays("2026-12-21", 1)
        val e1 = event("e1", days[0])
        val e2 = event("e2", days[0])
        val revE1 = event("rev1", days[0], qualifying = false, isReversal = true, reversesId = "e1")

        val stillEarned = StreakCalculator.derive(days, listOf(e1, e2, revE1), 1L, true)
        assertEquals(1, stillEarned.projection.currentStreak)

        val revE2 = event("rev2", days[0], qualifying = false, isReversal = true, reversesId = "e2")
        val cleared = StreakCalculator.derive(days, listOf(e1, e2, revE1, revE2), 1L, true)
        assertEquals(0, cleared.projection.currentStreak)
        assertEquals(0, cleared.projection.totalActiveDays)
    }

    @Test
    fun `dst spring forward and fall back do not assume 86400 seconds`() {
        val ny = ZoneId.of("America/New_York")
        val springDay = policy.createDay(1, LocalDate.of(2026, 3, 8), ny)
        assertEquals(23L * 3600_000L, springDay.endUtcEpochMs - springDay.startUtcEpochMs)

        val fallDay = policy.createDay(2, LocalDate.of(2026, 11, 1), ny)
        assertEquals(25L * 3600_000L, fallDay.endUtcEpochMs - fallDay.startUtcEpochMs)
    }

    @Test
    fun `deferred zone migration across date line never double credits or breaks run`() {
        val la = ZoneId.of("America/Los_Angeles")
        val tokyo = ZoneId.of("Asia/Tokyo")
        val initialPolicy = HomeZonePolicy(la.id)
        val day1 = policy.createDay(1, LocalDate.of(2026, 12, 20), la)
        val queued = policy.scheduleZoneChange(initialPolicy, day1, tokyo)
        assertEquals(tokyo.id, queued.pendingZoneId)

        // Still inside day1 in LA -> no change yet
        val insideDay1 = policy.advanceTimeline(day1, Instant.ofEpochMilli(day1.endUtcEpochMs - 1000L), queued)
        assertEquals(1, insideDay1.closedAndCurrentDays.size)
        assertEquals(la.id, insideDay1.policy.activeZoneId)

        // After day1 closes in Tokyo -> bridge day added with monotonic seq=2, no grace consumed
        val afterClose = policy.advanceTimeline(day1, Instant.ofEpochMilli(day1.endUtcEpochMs + 3600_000L), queued)
        assertEquals(tokyo.id, afterClose.policy.activeZoneId)
        assertNull(afterClose.policy.pendingZoneId)
        assertEquals(2L, afterClose.closedAndCurrentDays.last().sequenceId)
        assertTrue(afterClose.closedAndCurrentDays.last().isZoneMigrationBridge)
        assertFalse(afterClose.clockMovedBackwardWarning)
    }

    @Test
    fun `backward clock move emits warning without losing existing day`() {
        val day1 = policy.createDay(1, LocalDate.of(2026, 12, 25), utc)
        val beforeStart = Instant.ofEpochMilli(day1.startUtcEpochMs - 120_000L)
        val result = policy.advanceTimeline(day1, beforeStart, HomeZonePolicy(utc.id))
        assertTrue(result.clockMovedBackwardWarning)
        assertEquals(1, result.closedAndCurrentDays.size)
    }

    @Test
    fun `qualifying event rules enforce 120s minimum for timed activities`() {
        assertFalse(StreakCalculator.isQualifying(ActivityCategory.FOCUS_INTERVAL, activeSeconds = 119))
        assertTrue(StreakCalculator.isQualifying(ActivityCategory.FOCUS_INTERVAL, activeSeconds = 120))
        assertTrue(StreakCalculator.isQualifying(ActivityCategory.FOCUS_INTERVAL, activeSeconds = 30, hasNonEmptyOutput = true))
        assertFalse(StreakCalculator.isQualifying(ActivityCategory.RECOVERY_ACTIVITY, activeSeconds = 60))
        assertTrue(StreakCalculator.isQualifying(ActivityCategory.RECOVERY_ACTIVITY, activeSeconds = 120))
        assertTrue(StreakCalculator.isQualifying(ActivityCategory.RECOVERY_ACTIVITY, activeSeconds = 0, explicitConcreteConfirmation = true))
        assertFalse(StreakCalculator.isQualifying(ActivityCategory.TASK_OUTPUT, hasNonEmptyOutput = false))
    }

    @Test
    fun `milestone 7 is emitted when reaching 7 active days`() {
        val days = buildDays("2026-12-01", 7)
        val events = days.mapIndexed { idx, d -> event("e$idx", d) }
        val prev = StreakCalculator.derive(days.take(6), events.take(6), 6L, true)
        assertNull(prev.milestoneReached)

        val seventh = StreakCalculator.derive(days, events, 7L, true, previousProjection = prev.projection)
        assertEquals(7, seventh.projection.currentStreak)
        assertEquals(7, seventh.milestoneReached)
        assertNotNull(seventh.derivedDays.last())
    }
}
