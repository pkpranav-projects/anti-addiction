package dev.momentum.domain.rewards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BenefitLedgerTest {

    private val enabledPolicy = EarnedEntertainmentPolicy(enabled = true)
    private val date = "2026-12-25"
    private val now = 1_766_692_800_000L

    @Test
    fun `A22 14 min then 1 min then 60 min earns 0 then 5 then 25 total minutes`() {
        val entries = mutableListOf<LedgerEntry>()

        // 14 focus minutes (840s) -> 0
        assertNull(BenefitLedger.planEntertainmentAccrual(entries, enabledPolicy, date, 840, now, "s1"))

        // +1 focus minute (900s total) -> 5 earned minutes (300s)
        val first = BenefitLedger.planEntertainmentAccrual(entries, enabledPolicy, date, 900, now, "s2")
        assertNotNull(first)
        assertEquals(300, first!!.amount)
        entries += first

        // +60 focus minutes (4500s total -> 5 batches * 300 = 1500s = 25m total, +1200s delta)
        val second = BenefitLedger.planEntertainmentAccrual(entries, enabledPolicy, date, 4500, now, "s3")
        assertNotNull(second)
        assertEquals(1200, second!!.amount)
        entries += second

        val bal = BenefitLedger.computeEntertainmentBalance(entries, date, 4500, enabledPolicy)
        assertEquals(1500, bal.availableSeconds)
    }

    @Test
    fun `A23 120 eligible focus minutes capped at 30 earned minutes`() {
        val entry = BenefitLedger.planEntertainmentAccrual(
            existingEntries = emptyList(),
            policy = enabledPolicy,
            earningDateIso = date,
            totalActiveQualifyingFocusSecondsToday = 120 * 60,
            nowUtcMs = now,
            sourceKey = "cap-test",
        )
        assertNotNull(entry)
        assertEquals(1800, entry!!.amount) // 30 minutes cap
    }

    @Test
    fun `A24 partial reserve settle duplicate and midnight expiration`() {
        val entries = mutableListOf<LedgerEntry>()
        entries += BenefitLedger.planEntertainmentAccrual(entries, enabledPolicy, date, 1800, now, "acc")!! // 600s

        val res = BenefitLedger.planReserve(entries, enabledPolicy, date, "res-1", 300, 1800, now).getOrThrow()
        entries += res
        assertEquals(300, BenefitLedger.computeEntertainmentBalance(entries, date, 1800, enabledPolicy).availableSeconds)

        // Spend 120s, refund 180s
        val settled = BenefitLedger.planSettleReservation(entries, "res-1", 120, date, now + 120_000)
        entries += settled
        assertEquals(480, BenefitLedger.computeEntertainmentBalance(entries, date, 1800, enabledPolicy).availableSeconds)

        // Duplicate settlement is a no-op
        assertTrue(BenefitLedger.planSettleReservation(entries, "res-1", 120, date, now + 125_000).isEmpty())

        // Midnight expiration expires remaining 480s from yesterday
        val exp = BenefitLedger.planMidnightExpirations(entries, enabledPolicy, "2026-12-26", now + 86_400_000)
        entries += exp
        assertEquals(0, BenefitLedger.computeEntertainmentBalance(entries, date, 0, enabledPolicy).availableSeconds)
        assertEquals(480, BenefitLedger.computeEntertainmentBalance(entries, date, 0, enabledPolicy).expiredSeconds)
    }

    @Test
    fun `A25 same activityId for task and focus awards only highest rate`() {
        val entries = mutableListOf<LedgerEntry>()
        entries += BenefitLedger.planActivityXpAward(
            entries, activityId = "act-1", sourceKey = "task-1", type = XpActivityType.SMALL_TASK,
            earningDateIso = date, nowUtcMs = now, skillTag = "Programming",
        )
        assertEquals(10, BenefitLedger.totalXp(entries))

        entries += BenefitLedger.planActivityXpAward(
            entries, activityId = "act-1", sourceKey = "focus-1", type = XpActivityType.FOCUS_15_MIN,
            earningDateIso = date, nowUtcMs = now, skillTag = "Programming",
        )
        assertEquals(25, BenefitLedger.totalXp(entries))

        // Replaying lower rate never sums
        assertTrue(
            BenefitLedger.planActivityXpAward(
                entries, activityId = "act-1", sourceKey = "task-2", type = XpActivityType.SMALL_TASK,
                earningDateIso = date, nowUtcMs = now, skillTag = "Programming",
            ).isEmpty(),
        )
        assertEquals(25, BenefitLedger.totalXp(entries))
    }

    @Test
    fun `one time milestone and project bonuses never re-award`() {
        val m = BenefitLedger.planOneTimeBonus(emptyList(), "m1", XpActivityType.MILESTONE, date, now, "AI")
        assertNotNull(m)
        assertNull(BenefitLedger.planOneTimeBonus(listOf(m!!), "m1", XpActivityType.MILESTONE, date, now, "AI"))
        assertEquals(100, BenefitLedger.totalXp(listOf(m)))
        assertEquals(1, BenefitLedger.computeLevel(249))
        assertEquals(2, BenefitLedger.computeLevel(250))
    }

    @Test
    fun `earned entertainment disabled by default accrues nothing`() {
        val defaultPolicy = EarnedEntertainmentPolicy()
        assertEquals(false, defaultPolicy.enabled)
        assertNull(BenefitLedger.planEntertainmentAccrual(emptyList(), defaultPolicy, date, 3600, now, "k"))
    }
}
