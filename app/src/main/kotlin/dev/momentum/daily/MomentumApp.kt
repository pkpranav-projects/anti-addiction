package dev.momentum.daily

import android.app.Application
import dev.momentum.daily.core.platform.workers.DailyReconcileWorker
import dev.momentum.daily.di.AppContainer

class MomentumApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.reminderCoordinator.ensureChannels()
        DailyReconcileWorker.schedule(this)
    }
}
