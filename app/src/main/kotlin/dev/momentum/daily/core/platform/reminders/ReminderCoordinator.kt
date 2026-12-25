package dev.momentum.daily.core.platform.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.momentum.daily.MainActivity
import dev.momentum.daily.R
import dev.momentum.daily.core.data.prefs.PreferencesRepository
import dev.momentum.domain.time.TimeBands
import dev.momentum.domain.time.WallClock
import java.time.LocalTime
import java.time.ZoneId

/**
 * Opt-in notification coordinator (Section 15 & A13).
 * - Separate channels for Daily Gentle Reminder and Session Completion.
 * - Generic lock-screen copy ("Your next small step is ready.").
 * - Respects quiet hours, overnight ranges, already-earned days, and notification denials.
 */
class ReminderCoordinator(
    private val context: Context,
    private val prefsRepo: PreferencesRepository,
    private val wallClock: WallClock,
) {
    companion object {
        const val CHANNEL_DAILY = "momentum_daily_reminder"
        const val CHANNEL_SESSION = "momentum_session_alert"
        const val NOTIF_ID_DAILY = 1001
        const val NOTIF_ID_SESSION = 1002
        const val EXTRA_ROUTE = "momentum_route"
        const val EXTRA_DISMISS_REMINDER = "momentum_dismiss_reminder"
        const val ROUTE_TODAY = "today"
        const val ROUTE_FOCUS = "focus"
        const val ROUTE_RECOVERY = "recovery"
    }

    fun ensureChannels() {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_DAILY,
                "Daily gentle reminder",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "At most one optional reminder when today's step is still open."
                lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SESSION,
                "Focus & break alerts",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alerts when a voluntary focus or break timer finishes."
                lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
            },
        )
    }

    fun hasNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

    suspend fun maybePostDailyReminder(earnedToday: Boolean) {
        val prefs = prefsRepo.current()
        if (!prefs.reminderEnabled || earnedToday || !hasNotificationPermission()) return

        val zone = ZoneId.of(prefs.homeZonePolicy.activeZoneId)
        val localNow = wallClock.now().atZone(zone)
        val todayIso = localNow.toLocalDate().toString()

        if (prefs.lastRemindedDateIso == todayIso) return
        if (prefs.lastDismissedReminderDateIso == todayIso) return

        val quietStart = LocalTime.of(prefs.quietStartHour, 0)
        val quietEnd = LocalTime.of(prefs.quietEndHour, 0)
        if (TimeBands.isWithinQuietHours(localNow.toLocalTime(), quietStart, quietEnd)) return

        val targetTime = LocalTime.of(prefs.reminderHour, prefs.reminderMinute)
        if (localNow.toLocalTime().isBefore(targetTime)) return

        ensureChannels()
        val openIntent = PendingIntent.getActivity(
            context,
            2001,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_ROUTE, ROUTE_TODAY)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY)
            .setSmallIcon(R.drawable.ic_notif_kite)
            .setContentTitle("Your next small step is ready.")
            .setContentText("Even two calm minutes or a quiet break counts today.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .addAction(0, "Start", openIntent)
            .build()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            runCatching {
                NotificationManagerCompat.from(context).notify(NOTIF_ID_DAILY, notification)
                prefsRepo.markReminded(todayIso)
            }
        }
    }

    fun cancelDailyReminder() {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIF_ID_DAILY) }
    }

    fun postSessionFinished(title: String, body: String) {
        if (!hasNotificationPermission()) return
        ensureChannels()
        val openIntent = PendingIntent.getActivity(
            context,
            2002,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_ROUTE, ROUTE_FOCUS)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_SESSION)
            .setSmallIcon(R.drawable.ic_notif_kite)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            runCatching {
                NotificationManagerCompat.from(context).notify(NOTIF_ID_SESSION, notification)
            }
        }
    }

    fun cancelAll() {
        runCatching { NotificationManagerCompat.from(context).cancelAll() }
    }
}
