package dev.momentum.daily.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.momentum.daily.MainActivity
import dev.momentum.daily.MomentumApp
import dev.momentum.daily.core.design.artwork.KiteBitmapRenderer
import dev.momentum.daily.core.design.artwork.toKitePose
import dev.momentum.daily.core.platform.reminders.ReminderCoordinator
import dev.momentum.domain.streak.DayStatus
import dev.momentum.domain.widget.WidgetSnapshot
import dev.momentum.domain.widget.WidgetStateKind
import dev.momentum.domain.widget.WidgetTargetRoute
import dev.momentum.domain.widget.WidgetVisualStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Resizable Jetpack Glance AppWidget for Momentum (Section 06).
 *
 * - Three SizeMode.Responsive breakpoints: Compact (~2x2), Wide (~4x2), Large (~4x3/4x4).
 * - Renders Kite pose Bitmap ONCE inside `provideGlance` outside `provideContent`,
 *   strictly bounded within Android 17's `6 * W * H` RemoteViews bitmap memory cap.
 * - Reads directly from Room via `MomentumRepository.buildWidgetSnapshot(appWidgetId)`
 *   (single source of truth; zero duplicated streak counters!).
 * - All tap intents are explicit and launch MainActivity with validated route hints only;
 *   never mint rewards directly from a broadcast or intent.
 */
class MomentumGlanceWidget : GlanceAppWidget() {

    companion object {
        val COMPACT = DpSize(120.dp, 110.dp)
        val WIDE = DpSize(240.dp, 110.dp)
        val LARGE = DpSize(240.dp, 200.dp)

        const val EXTRA_WIDGET_ROUTE = "momentum_widget_route"
        const val EXTRA_WIDGET_TASK_ID = "momentum_widget_task_id"
        const val EXTRA_WIDGET_DATE = "momentum_widget_date"
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(COMPACT, WIDE, LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val manager = GlanceAppWidgetManager(context)
        val appWidgetId = runCatching { manager.getAppWidgetId(id) }.getOrDefault(0)
        val app = context.applicationContext as? MomentumApp

        val snapshot = withContext(Dispatchers.IO) {
            runCatching {
                app?.container?.repository?.buildWidgetSnapshot(appWidgetId)
            }.getOrNull()
        } ?: WidgetSnapshot(
            stateKind = WidgetStateKind.LOCKED_OR_NO_DATA,
            streakCount = 0,
            headline = "Open Momentum",
            subtitle = "Tap to continue safely",
            actionLabel = "Open",
            targetRoute = WidgetTargetRoute.OPEN_MOMENTUM,
            renderedDateIso = java.time.LocalDate.now().toString(),
            updatedAtUtcMs = System.currentTimeMillis(),
            revision = 0L,
        )

        // Decode Kite bitmap ONCE outside provideContent (deduplicated across Responsive sizes!)
        val kiteBitmap: Bitmap? = if (snapshot.visualStyle == WidgetVisualStyle.KITE_COMPANION) {
            withContext(Dispatchers.IO) {
                runCatching {
                    KiteBitmapRenderer.renderPoseBitmap(
                        context = context,
                        pose = snapshot.stateKind.toKitePose(),
                        targetSizeDp = 84,
                        distinctImageCount = 1,
                    )
                }.getOrNull()
            }
        } else {
            null
        }

        provideContent {
            val size = LocalSize.current
            GlanceTheme {
                WidgetSurface(
                    context = context,
                    snapshot = snapshot,
                    kiteBitmap = kiteBitmap,
                    size = size,
                )
            }
        }
    }

    @Composable
    private fun WidgetSurface(
        context: Context,
        snapshot: WidgetSnapshot,
        kiteBitmap: Bitmap?,
        size: DpSize,
    ) {
        val bgColor = ColorProvider(Color(0xFFF6F8FD))
        val inkColor = ColorProvider(Color(0xFF152942))
        val secondaryColor = ColorProvider(Color(0xFF485D77))
        val primaryColor = ColorProvider(Color(0xFF2457C5))
        val goldColor = ColorProvider(Color(0xFFFFBD55))
        val subtleBg = ColorProvider(Color(0xFFEBF0FA))

        val primaryIntent = buildRouteIntent(context, snapshot, snapshot.targetRoute)
        val breakIntent = buildRouteIntent(context, snapshot, WidgetTargetRoute.RECOVERY)
        val focusIntent = buildRouteIntent(context, snapshot, WidgetTargetRoute.RESUME_SESSION)

        val rootModifier = GlanceModifier
            .fillMaxSize()
            .background(bgColor)
            .cornerRadius(22.dp)
            .padding(14.dp)
            .clickable(actionStartActivity(primaryIntent))

        when {
            size.width >= LARGE.width && size.height >= LARGE.height -> {
                Column(modifier = rootModifier, verticalAlignment = Alignment.Top) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (kiteBitmap != null) {
                            Image(
                                provider = ImageProvider(kiteBitmap),
                                contentDescription = "Kite companion",
                                modifier = GlanceModifier.size(64.dp),
                            )
                            Spacer(GlanceModifier.width(12.dp))
                        }
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            StreakRow(snapshot.streakCount, inkColor, secondaryColor, snapshot.earnedTodayIndicator, goldColor)
                            Text(
                                text = snapshot.headline,
                                style = TextStyle(color = primaryColor, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                                maxLines = 1,
                            )
                        }
                    }

                    Spacer(GlanceModifier.height(10.dp))
                    Text(
                        text = snapshot.subtitle,
                        style = TextStyle(color = inkColor, fontSize = 16.sp, fontWeight = FontWeight.Medium),
                        maxLines = 2,
                    )
                    if (snapshot.projectProgressLabel != null) {
                        Spacer(GlanceModifier.height(2.dp))
                        Text(
                            text = snapshot.projectProgressLabel!!,
                            style = TextStyle(color = secondaryColor, fontSize = 12.sp),
                            maxLines = 1,
                        )
                    }

                    if (snapshot.sevenDayStrip.isNotEmpty()) {
                        Spacer(GlanceModifier.height(12.dp))
                        GlanceSevenDayStrip(snapshot, primaryColor, secondaryColor, goldColor, subtleBg)
                    }

                    Spacer(GlanceModifier.defaultWeight())
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .height(48.dp)
                                .background(primaryColor)
                                .cornerRadius(14.dp)
                                .clickable(actionStartActivity(primaryIntent)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = snapshot.actionLabel,
                                style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                            )
                        }
                        Spacer(GlanceModifier.width(8.dp))
                        Box(
                            modifier = GlanceModifier
                                .height(48.dp)
                                .padding(horizontal = 12.dp)
                                .background(subtleBg)
                                .cornerRadius(14.dp)
                                .clickable(actionStartActivity(breakIntent)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Rest",
                                style = TextStyle(color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                maxLines = 1,
                            )
                        }
                        Spacer(GlanceModifier.width(8.dp))
                        Box(
                            modifier = GlanceModifier
                                .height(48.dp)
                                .padding(horizontal = 12.dp)
                                .background(subtleBg)
                                .cornerRadius(14.dp)
                                .clickable(actionStartActivity(focusIntent)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Focus",
                                style = TextStyle(color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            size.width >= WIDE.width -> {
                Row(
                    modifier = rootModifier,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (kiteBitmap != null) {
                        Image(
                            provider = ImageProvider(kiteBitmap),
                            contentDescription = "Kite companion",
                            modifier = GlanceModifier.size(68.dp),
                        )
                        Spacer(GlanceModifier.width(12.dp))
                    }
                    Column(
                        modifier = GlanceModifier.defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StreakRow(snapshot.streakCount, inkColor, secondaryColor, snapshot.earnedTodayIndicator, goldColor)
                        Text(
                            text = snapshot.headline,
                            style = TextStyle(color = primaryColor, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1,
                        )
                        Text(
                            text = snapshot.subtitle,
                            style = TextStyle(color = secondaryColor, fontSize = 12.sp),
                            maxLines = 1,
                        )
                        if (snapshot.sevenDayStrip.isNotEmpty()) {
                            Spacer(GlanceModifier.height(6.dp))
                            GlanceSevenDayStrip(snapshot, primaryColor, secondaryColor, goldColor, subtleBg)
                        }
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .height(48.dp)
                            .padding(horizontal = 12.dp)
                            .background(primaryColor)
                            .cornerRadius(14.dp)
                            .clickable(actionStartActivity(primaryIntent)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = snapshot.actionLabel,
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                    }
                }
            }

            else -> {
                // Compact ~2x2 layout: Kite + legible count + day/days + status
                Column(
                    modifier = rootModifier,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (kiteBitmap != null) {
                        Image(
                            provider = ImageProvider(kiteBitmap),
                            contentDescription = "Kite companion",
                            modifier = GlanceModifier.size(46.dp),
                        )
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatStreakCountCompact(snapshot.streakCount),
                            style = TextStyle(color = inkColor, fontSize = 26.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                        Spacer(GlanceModifier.width(4.dp))
                        Text(
                            text = if (snapshot.streakCount == 1) "day" else "days",
                            style = TextStyle(color = secondaryColor, fontSize = 13.sp),
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = if (snapshot.earnedTodayIndicator) "Done today" else snapshot.headline,
                        style = TextStyle(color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                    )
                }
            }
        }
    }

    @Composable
    private fun StreakRow(
        count: Int,
        ink: ColorProvider,
        secondary: ColorProvider,
        earnedToday: Boolean,
        gold: ColorProvider,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatStreakCountCompact(count),
                style = TextStyle(color = ink, fontSize = 26.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            Spacer(GlanceModifier.width(5.dp))
            Text(
                text = if (count == 1) "day" else "days",
                style = TextStyle(color = secondary, fontSize = 14.sp),
                maxLines = 1,
            )
            if (earnedToday) {
                Spacer(GlanceModifier.width(6.dp))
                Box(
                    modifier = GlanceModifier
                        .size(10.dp)
                        .background(gold)
                        .cornerRadius(5.dp),
                ) {}
            }
        }
    }

    @Composable
    private fun GlanceSevenDayStrip(
        snapshot: WidgetSnapshot,
        primary: ColorProvider,
        secondary: ColorProvider,
        gold: ColorProvider,
        subtle: ColorProvider,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            snapshot.sevenDayStrip.forEach { day ->
                val bg = when (day.status) {
                    DayStatus.EARNED -> gold
                    DayStatus.PROTECTED -> ColorProvider(Color(0xFFCDE9E7))
                    DayStatus.OPEN -> primary
                    DayStatus.MISSED -> subtle
                    DayStatus.FUTURE -> subtle
                }
                val symbol = when (day.status) {
                    DayStatus.EARNED -> "★"
                    DayStatus.PROTECTED -> "☁"
                    DayStatus.OPEN -> "•"
                    DayStatus.MISSED -> "○"
                    DayStatus.FUTURE -> "·"
                }
                val symbolColor = when (day.status) {
                    DayStatus.EARNED -> ColorProvider(Color(0xFF152942))
                    DayStatus.OPEN -> ColorProvider(Color.White)
                    else -> secondary
                }
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = GlanceModifier
                            .size(20.dp)
                            .background(bg)
                            .cornerRadius(10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = symbol,
                            style = TextStyle(color = symbolColor, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }

    private fun formatStreakCountCompact(count: Int): String =
        if (count >= 10_000) "${count / 1000}k" else count.toString()

    private fun buildRouteIntent(
        context: Context,
        snapshot: WidgetSnapshot,
        route: WidgetTargetRoute,
    ): Intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_WIDGET_ROUTE, route.name)
        putExtra(EXTRA_WIDGET_DATE, snapshot.renderedDateIso)
        snapshot.targetTaskId?.let { putExtra(EXTRA_WIDGET_TASK_ID, it) }
        putExtra(
            ReminderCoordinator.EXTRA_ROUTE,
            when (route) {
                WidgetTargetRoute.RESUME_SESSION -> ReminderCoordinator.ROUTE_FOCUS
                WidgetTargetRoute.RECOVERY -> ReminderCoordinator.ROUTE_RECOVERY
                else -> ReminderCoordinator.ROUTE_TODAY
            },
        )
    }
}

class MomentumWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MomentumGlanceWidget()
}

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        runCatching { MomentumGlanceWidget().updateAll(context) }
    }

    fun requestPin(context: Context): Boolean {
        val manager = android.appwidget.AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = android.content.ComponentName(context, MomentumWidgetReceiver::class.java)
        return runCatching { manager.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
    }
}
