package dev.momentum.daily.core.platform.workers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.*
import dev.momentum.daily.MomentumApp
import dev.momentum.daily.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Best-effort periodic reconciliation & widget refresh worker (Section 06).
 * Uses ExistingPeriodicWorkPolicy.KEEP (never one-time WorkRequest loops in onUpdate,
 * never exact-alarm polling, never per-second ticks).
 */
class DailyReconcileWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MomentumApp ?: return Result.success()
        return runCatching {
            app.container.repository.reconcileNow()
            val earnedToday = app.container.repository.isEarnedTodaySync()
            app.container.reminderCoordinator.maybePostDailyReminder(earnedToday)
            WidgetUpdater.updateAll(applicationContext)
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_NAME = "momentum_periodic_reconcile"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailyReconcileWorker>(60, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(false).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NAME)
        }
    }
}

/**
 * Reconciles calendar boundaries & widget snapshots after date, timezone, time, or boot events.
 */
class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val allowed = setOf(
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )
        if (action !in allowed) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? MomentumApp
                app?.container?.repository?.reconcileNow()
                WidgetUpdater.updateAll(context)
                DailyReconcileWorker.schedule(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
