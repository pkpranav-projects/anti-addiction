package dev.momentum.domain

import dev.momentum.domain.export.CsvExporter
import dev.momentum.domain.metrics.MetricsCalculator
import dev.momentum.domain.personalization.AlternativePreferenceState
import dev.momentum.domain.personalization.DefaultAlternatives
import dev.momentum.domain.personalization.ExperimentalContextualBanditRanker
import dev.momentum.domain.personalization.NextActionPlanner
import dev.momentum.domain.personalization.StatedNeed
import dev.momentum.domain.planner.EnergyBand
import dev.momentum.domain.planner.LocalModelUnavailablePlanner
import dev.momentum.domain.planner.PlannerResult
import dev.momentum.domain.planner.StarterCatalog
import dev.momentum.domain.planner.WatchToBuildParser
import dev.momentum.domain.time.TimeBand
import dev.momentum.domain.widget.WidgetPrivacyMode
import dev.momentum.domain.widget.WidgetResolveInput
import dev.momentum.domain.widget.WidgetStateKind
import dev.momentum.domain.widget.WidgetStateResolver
import dev.momentum.domain.widget.WidgetVisualStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PlannerAndMetricsTest {

    @Test
    fun `at least eight complete finite starter paths exist`() {
        assertTrue(StarterCatalog.starterPaths.size >= 8)
        StarterCatalog.starterPaths.forEach { path ->
            assertTrue(path.milestones.isNotEmpty())
            val tasks = path.milestones.flatMap { it.tasks }
            assertTrue(tasks.any { it.minutes == 2 && it.energy == EnergyBand.LOW })
            assertTrue(tasks.any { it.minutes in 5..10 })
            assertTrue(tasks.any { it.minutes in 20..60 })
        }
    }

    @Test
    fun `A26 watch to build rejects unsafe schemes and never fetches url`() {
        val evil = WatchToBuildParser.parse("javascript:alert(1) check this out")
        assertNull(evil.sourceUrl)
        assertTrue(evil.validationWarning != null)
        assertFalse(evil.pastedNotes.contains("javascript:"))

        val evilFile = WatchToBuildParser.parse("file:///etc/passwd")
        assertNull(evilFile.sourceUrl)
        assertTrue(evilFile.validationWarning != null)

        val urlOnly = WatchToBuildParser.parse("https://example.com/video/123")
        assertEquals("https://example.com/video/123", urlOnly.sourceUrl)
        assertTrue(urlOnly.requiresUserContext)
        assertTrue(urlOnly.suggestedExperiments.isNotEmpty())
    }

    @Test
    fun `A27 local model unavailable planner returns honest fallback`() {
        val result = LocalModelUnavailablePlanner().plan("Learn AI")
        assertTrue(result is PlannerResult.Unavailable)
        val unavail = result as PlannerResult.Unavailable
        assertTrue(unavail.reason.contains("No on-device model"))
        assertTrue(unavail.fallback.tasks.isNotEmpty())
    }

    @Test
    fun `A28 excluded alternatives never appear in deterministic or bandit ranking`() {
        val excluded = setOf("alt-quiet-window", "alt-short-walk", "alt-tiny-puzzle")
        val prefs = AlternativePreferenceState(
            pinnedIds = setOf("alt-short-walk"), // Even if pinned, exclusion wins!
            excludedIds = excluded,
        )
        val deterministic = NextActionPlanner().rank(DefaultAlternatives.catalog, prefs, StatedNeed.TIRED, EnergyBand.LOW, limit = 10)
        assertTrue(deterministic.none { it.activity.id in excluded })

        val bandit = ExperimentalContextualBanditRanker()
        val rng = Random(7)
        repeat(50) {
            val ranked = bandit.rank(DefaultAlternatives.catalog, prefs, StatedNeed.TIRED, EnergyBand.LOW, limit = 5, random = rng, experimentalEnabled = true)
            assertTrue(ranked.none { it.activity.id in excluded })
        }
    }

    @Test
    fun `A31 csv exporter neutralizes formula injection prefixes`() {
        val csv = CsvExporter.encode(
            headers = listOf("Title", "Output"),
            rows = listOf(listOf("=CMD|' /C calc'!A0", "+1+1, \"quoted\"")),
        )
        assertTrue(csv.contains("'=CMD|' /C calc'!A0"))
        assertTrue(csv.contains("\"'+1+1, \"\"quoted\"\"\""))
    }

    @Test
    fun `A32 metrics calculator reports missing coverage honestly`() {
        val summary = MetricsCalculator.compute(
            outcomes = emptyList(),
            slices = emptyList(),
            feedback = emptyList(),
            totalBreaksShown = 0,
            usageCoverageAvailable = false,
        )
        assertFalse(summary.observedCoverageAvailable)
        assertNull(summary.medianOverrunSeconds)
        assertTrue(summary.coverageNote.contains("off"))
    }

    @Test
    fun `widget resolver honors strict priority order and privacy mode`() {
        val base = WidgetResolveInput(
            isLockedOrUnavailable = false,
            hasActiveSession = true,
            activeSessionLabel = "Secret project focus",
            milestoneDayJustReached = 7,
            earnedToday = true,
            streakCount = 7,
            hasHistory = true,
            returningAfterGap = false,
            graceUsedYesterday = true,
            timeBand = TimeBand.EVENING,
            nextTaskTitle = "Private task name",
            nextTaskMinutes = 2,
            nextTaskId = "t1",
            projectProgressLabel = "1/3 done",
            sevenDayStrip = emptyList(),
            currentDateIso = "2026-12-25",
            updatedAtUtcMs = 0L,
            revision = 1L,
            visualStyle = WidgetVisualStyle.KITE_COMPANION,
            privacyMode = WidgetPrivacyMode.PRIVATE,
        )
        val active = WidgetStateResolver.resolve(base)
        assertEquals(WidgetStateKind.ACTIVE_SESSION, active.stateKind)
        assertFalse(active.subtitle.contains("Secret"))
        assertTrue(active.earnedTodayIndicator)
        assertNull(active.projectProgressLabel)

        val locked = WidgetStateResolver.resolve(base.copy(isLockedOrUnavailable = true))
        assertEquals(WidgetStateKind.LOCKED_OR_NO_DATA, locked.stateKind)
    }
}
