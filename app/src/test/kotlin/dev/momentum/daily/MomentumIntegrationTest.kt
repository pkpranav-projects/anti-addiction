package dev.momentum.daily

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import dev.momentum.daily.core.data.db.MomentumDatabase
import dev.momentum.daily.core.data.prefs.PreferencesRepository
import dev.momentum.daily.core.data.repo.ExportManager
import dev.momentum.daily.core.data.repo.MomentumRepository
import dev.momentum.domain.planner.StarterCatalog
import dev.momentum.domain.streak.ActivityCategory
import dev.momentum.domain.time.FakeWallClock
import dev.momentum.domain.widget.WidgetPrivacyMode
import dev.momentum.domain.widget.WidgetStateKind
import dev.momentum.domain.widget.WidgetVisualStyle
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class MomentumIntegrationTest {

    private lateinit var context: Context
    private lateinit var db: MomentumDatabase
    private lateinit var prefsFile: File
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var clock: FakeWallClock
    private lateinit var repo: MomentumRepository
    private var widgetRefreshCalls = 0

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = MomentumDatabase.createInMemory(context)
        prefsFile = File.createTempFile("momentum_test_", ".preferences_pb")
        val ds = PreferenceDataStoreFactory.create(produceFile = { prefsFile })
        prefsRepo = PreferencesRepository(ds)
        clock = FakeWallClock(Instant.parse("2026-12-25T10:00:00Z"), ZoneId.of("UTC"))
        widgetRefreshCalls = 0
        repo = MomentumRepository(db, prefsRepo, clock) { _, _ -> widgetRefreshCalls += 1 }
    }

    @After
    fun teardown() {
        db.close()
        prefsFile.delete()
    }

    @Test
    fun `A04 and A06 duplicate and concurrent completions award exactly one streak day`() = runTest {
        prefsRepo.setHomeZonePolicy(dev.momentum.domain.streak.HomeZonePolicy("UTC"))
        repo.reconcileNow()

        // Same occurrence delivered twice -> second is duplicate, 1 day, 1 event
        val first = repo.completeAction("occ-same", ActivityCategory.TASK_OUTPUT, "Named button", outputContent = "Start")
        val dup = repo.completeAction("occ-same", ActivityCategory.TASK_OUTPUT, "Named button", outputContent = "Start")
        assertFalse(first.wasDuplicate)
        assertTrue(first.isFirstWinToday)
        assertEquals(1, first.streakAfter)
        assertTrue(dup.wasDuplicate)

        // Two distinct concurrent completions on the same day -> 2 events, still 1 day
        val results = awaitAll(
            async { repo.completeAction("occ-c1", ActivityCategory.TASK_OUTPUT, "Step 1", outputContent = "A") },
            async { repo.completeAction("occ-c2", ActivityCategory.RECOVERY_ACTIVITY, "Rest", activeSeconds = 120, explicitConcreteConfirmation = true) },
        )
        assertTrue(results.none { it.wasDuplicate })
        val proj = db.dao().getStreakProjection()!!
        assertEquals(1, proj.currentStreak)
        assertEquals(1, proj.totalActiveDays)
        assertEquals(3, db.dao().getAllEvents().size)
    }

    @Test
    fun `A10 and A11 widget snapshot respects privacy mode and updates state after win`() = runTest {
        prefsRepo.setHomeZonePolicy(dev.momentum.domain.streak.HomeZonePolicy("UTC"))
        val pid = repo.createProjectFromPath(StarterCatalog.starterPaths.first())
        repo.reconcileNow()

        repo.saveWidgetConfig(10, WidgetVisualStyle.KITE_COMPANION, WidgetPrivacyMode.STANDARD)
        repo.saveWidgetConfig(20, WidgetVisualStyle.NUMERIC_ONLY, WidgetPrivacyMode.PRIVATE)

        val standard = repo.buildWidgetSnapshot(10)
        val priv = repo.buildWidgetSnapshot(20)
        assertEquals(WidgetStateKind.NO_HISTORY, standard.stateKind)
        assertEquals("Name the main button", standard.subtitle)
        assertEquals("Next small step", priv.subtitle)
        assertEquals(WidgetVisualStyle.NUMERIC_ONLY, priv.visualStyle)
        assertNull(priv.projectProgressLabel)

        val task = repo.dashboardFlow.first().tasks.first { it.projectId == pid }
        repo.completeAction("w1", ActivityCategory.TASK_OUTPUT, "Done", taskId = task.id, outputContent = "Begin")
        val after = repo.buildWidgetSnapshot(10)
        assertEquals(WidgetStateKind.EARNED_TODAY, after.stateKind)
        assertEquals(1, after.streakCount)
        assertTrue(widgetRefreshCalls >= 2)
    }

    @Test
    fun `A30 and A31 export neutralizes formulas and erase-all clears everything`() = runTest {
        prefsRepo.setHomeZonePolicy(dev.momentum.domain.streak.HomeZonePolicy("UTC"))
        repo.completeAction("f1", ActivityCategory.TASK_OUTPUT, "=SUM(1,2)", outputContent = "+cmd")
        val exporter = ExportManager(db, prefsRepo)
        val csv = exporter.buildCsvSummary(includeNotes = true)
        assertTrue(csv.contains("'=SUM(1,2)"))

        repo.eraseAllLocalData()
        assertTrue(db.dao().getAllEvents().isEmpty())
        assertTrue(db.dao().getProjects().isEmpty())
        assertNull(db.dao().getStreakProjection())
    }
}
