package dev.momentum.daily.di

import android.content.Context
import dev.momentum.daily.core.data.db.MomentumDatabase
import dev.momentum.daily.core.data.prefs.PreferencesRepository
import dev.momentum.daily.core.data.repo.ExportManager
import dev.momentum.daily.core.data.repo.MomentumRepository
import dev.momentum.daily.core.platform.*
import dev.momentum.daily.core.platform.reminders.ReminderCoordinator
import dev.momentum.daily.core.platform.workers.DailyReconcileWorker
import dev.momentum.daily.widget.WidgetUpdater
import dev.momentum.domain.personalization.ExperimentalContextualBanditRanker
import dev.momentum.domain.personalization.NextActionPlanner
import dev.momentum.domain.planner.LocalModelUnavailablePlanner
import dev.momentum.domain.planner.TemplatePlanner
import dev.momentum.domain.time.SystemWallClock
import dev.momentum.domain.time.WallClock

class AppContainer(private val appContext: Context) {
    val wallClock: WallClock = SystemWallClock()
    val monotonicClock = AndroidMonotonicClock()
    val bootIdentityProvider = AndroidBootIdentityProvider(appContext)
    val database: MomentumDatabase = MomentumDatabase.create(appContext)
    val preferencesRepository = PreferencesRepository(appContext)
    val reminderCoordinator = ReminderCoordinator(appContext, preferencesRepository, wallClock)
    val protectionBridge: ProtectionBridge = FlavorProtectionBridge(appContext)
    val appDiscovery = AppDiscovery(appContext)
    val exportManager = ExportManager(database, preferencesRepository)
    val nextActionPlanner = NextActionPlanner()
    val banditRanker = ExperimentalContextualBanditRanker(nextActionPlanner)
    val templatePlanner = TemplatePlanner()
    val localModelPlanner = LocalModelUnavailablePlanner(templatePlanner)

    val repository = MomentumRepository(
        db = database,
        prefsRepo = preferencesRepository,
        wallClock = wallClock,
        onPostCommitRefresh = { earnedToday, _ ->
            if (earnedToday) {
                reminderCoordinator.cancelDailyReminder()
            }
            WidgetUpdater.updateAll(appContext)
        },
    )

    suspend fun eraseAllDataAndStopEverything() {
        protectionBridge.dismissActiveIntervention("erase_all")
        reminderCoordinator.cancelAll()
        DailyReconcileWorker.cancel(appContext)
        repository.eraseAllLocalData()
        WidgetUpdater.updateAll(appContext)
    }
}
