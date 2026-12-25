package dev.momentum.daily.widget

import android.content.Context
import android.content.Intent
import android.graphics.*
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import android.os.Build
import android.view.WindowManager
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
import dev.momentum.daily.R
import dev.momentum.daily.core.platform.reminders.ReminderCoordinator
import dev.momentum.domain.streak.DayStatus
import dev.momentum.domain.widget.WidgetSnapshot
import dev.momentum.domain.widget.WidgetStateKind
import dev.momentum.domain.widget.WidgetTargetRoute
import dev.momentum.domain.widget.WidgetVisualStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * High-craft, full-bleed illustrated Jetpack Glance AppWidget for Momentum.
 *
 * - Uses cohesive illustrated Kite sky scenes (morning, golden win, twilight evening,
 *   serene grace cloud, high-altitude focus glide) rendered full-bleed edge-to-edge.
 * - Downsamples strictly inside `provideGlance` (outside `provideContent`) in RGB_565
 *   within Android 17's `6 * W * H` RemoteViews bitmap memory cap, baking in a smooth
 *   bottom readability scrim so bold white/gold typography always passes contrast.
 * - Single source of truth via Room (`MomentumRepository.buildWidgetSnapshot`).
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

        // Decode full-bleed illustrated scene bitmap ONCE outside provideContent (RGB_565 keeps IPC lean!)
        val bgBitmap: Bitmap? = if (snapshot.visualStyle == WidgetVisualStyle.KITE_COMPANION) {
            withContext(Dispatchers.IO) {
                runCatching { decodeSceneWithScrim(context, snapshot.stateKind) }.getOrNull()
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
                    bgBitmap = bgBitmap,
                    size = size,
                )
            }
        }
    }

    private fun sceneResFor(kind: WidgetStateKind): Int = when (kind) {
        WidgetStateKind.EARNED_TODAY, WidgetStateKind.MILESTONE_ACHIEVED -> R.drawable.kite_scene_win
        WidgetStateKind.ACTIVE_SESSION -> R.drawable.kite_scene_focus
        WidgetStateKind.INCOMPLETE_EVENING -> R.drawable.kite_scene_evening
        WidgetStateKind.GRACE_USED_YESTERDAY,
        WidgetStateKind.RETURNING_AFTER_GAP,
        WidgetStateKind.LOCKED_OR_NO_DATA,
        -> R.drawable.kite_scene_grace
        WidgetStateKind.INCOMPLETE_MORNING,
        WidgetStateKind.INCOMPLETE_AFTERNOON,
        WidgetStateKind.NO_HISTORY,
        -> R.drawable.kite_scene_morning
    }

    private fun decodeSceneWithScrim(context: Context, kind: WidgetStateKind): Bitmap {
        val capBytes = calculateWidgetMemoryCapBytes(context)
        val resId = sceneResFor(kind)
        // Bounds pass
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)

        val targetPx = 480
        var sample = 1
        while (opts.outWidth / (sample * 2) >= targetPx && opts.outHeight / (sample * 2) >= targetPx) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val raw = BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
            ?: return createBitmap(1, 1, Bitmap.Config.RGB_565)

        // Ensure strictly under memory cap (2 bytes/pixel for RGB_565)
        var outW = raw.width.coerceAtMost(targetPx)
        var outH = raw.height.coerceAtMost(targetPx)
        while (outW.toLong() * outH.toLong() * 2L > capBytes && outW > 180) {
            outW = (outW * 0.85f).toInt()
            outH = (outH * 0.85f).toInt()
        }

        val scaled = raw.scale(outW, outH, true)
        if (scaled !== raw) raw.recycle()

        val result = scaled.copy(Bitmap.Config.RGB_565, true)
        if (result !== scaled) scaled.recycle()

        // Bake smooth bottom readability scrim directly onto the scene bitmap
        val canvas = Canvas(result)
        val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, outH * 0.42f,
                0f, outH.toFloat(),
                intArrayOf(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.argb(120, 12, 24, 52),
                    android.graphics.Color.argb(215, 10, 20, 44),
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, outH * 0.42f, outW.toFloat(), outH.toFloat(), scrim)
        return result
    }

    private fun calculateWidgetMemoryCapBytes(context: Context): Long {
        val (w, h) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val wm = context.getSystemService(WindowManager::class.java)
            val b = wm?.currentWindowMetrics?.bounds
            if (b != null && b.width() > 0 && b.height() > 0) b.width().toLong() to b.height().toLong()
            else context.resources.displayMetrics.run { widthPixels.toLong() to heightPixels.toLong() }
        } else {
            context.resources.displayMetrics.run { widthPixels.toLong() to heightPixels.toLong() }
        }
        return (6L * w * h)
    }

    @Composable
    private fun WidgetSurface(
        context: Context,
        snapshot: WidgetSnapshot,
        bgBitmap: Bitmap?,
        size: DpSize,
    ) {
        val white = ColorProvider(Color.White)
        val softWhite = ColorProvider(Color(0xFFE6EEFF))
        val goldBg = ColorProvider(Color(0xFFFFBD55))
        val goldInk = ColorProvider(Color(0xFF142742))
        val fallbackBg = ColorProvider(Color(0xFF142A54))
        val pillSubtle = ColorProvider(Color(0x38FFFFFF))

        val primaryIntent = buildRouteIntent(context, snapshot, snapshot.targetRoute)
        val breakIntent = buildRouteIntent(context, snapshot, WidgetTargetRoute.RECOVERY)
        val focusIntent = buildRouteIntent(context, snapshot, WidgetTargetRoute.RESUME_SESSION)

        val isNumericOnly = bgBitmap == null

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(26.dp)
                .background(if (isNumericOnly) fallbackBg else ColorProvider(Color(0xFF142A54)))
                .clickable(actionStartActivity(primaryIntent)),
        ) {
            // Full-bleed edge-to-edge illustrated Kite sky scene!
            if (bgBitmap != null) {
                Image(
                    provider = ImageProvider(bgBitmap),
                    contentDescription = "Kite sky scene",
                    contentScale = ContentScale.Crop,
                    modifier = GlanceModifier.fillMaxSize(),
                )
            }

            when {
                // LARGE (4x3 / 4x4): Full poster card with headline, 7-day stars & quick actions
                size.width >= LARGE.width && size.height >= LARGE.height -> {
                    Column(
                        modifier = GlanceModifier.fillMaxSize().padding(16.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(
                                text = if (snapshot.earnedTodayIndicator) "★ DONE TODAY" else snapshot.headline.uppercase(),
                                bg = if (snapshot.earnedTodayIndicator) goldBg else pillSubtle,
                                ink = if (snapshot.earnedTodayIndicator) goldInk else white,
                            )
                        }
                        Spacer(GlanceModifier.defaultWeight())
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = formatCount(snapshot.streakCount),
                                style = TextStyle(color = white, fontSize = 44.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                            )
                            Spacer(GlanceModifier.width(6.dp))
                            Text(
                                text = if (snapshot.streakCount == 1) "day" else "days",
                                style = TextStyle(color = softWhite, fontSize = 18.sp, fontWeight = FontWeight.Medium),
                                modifier = GlanceModifier.padding(bottom = 6.dp),
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = snapshot.subtitle,
                            style = TextStyle(color = softWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1,
                        )
                        if (snapshot.sevenDayStrip.isNotEmpty()) {
                            Spacer(GlanceModifier.height(10.dp))
                            GlanceStarStrip(snapshot, goldBg, goldInk, pillSubtle, white)
                        }
                        Spacer(GlanceModifier.height(12.dp))
                        Row(modifier = GlanceModifier.fillMaxWidth()) {
                            Box(
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .height(48.dp)
                                    .background(goldBg)
                                    .cornerRadius(16.dp)
                                    .clickable(actionStartActivity(primaryIntent)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = snapshot.actionLabel,
                                    style = TextStyle(color = goldInk, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                )
                            }
                            Spacer(GlanceModifier.width(8.dp))
                            Box(
                                modifier = GlanceModifier
                                    .height(48.dp)
                                    .padding(horizontal = 14.dp)
                                    .background(pillSubtle)
                                    .cornerRadius(16.dp)
                                    .clickable(actionStartActivity(breakIntent)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("Rest", style = TextStyle(color = white, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                            }
                            Spacer(GlanceModifier.width(6.dp))
                            Box(
                                modifier = GlanceModifier
                                    .height(48.dp)
                                    .padding(horizontal = 14.dp)
                                    .background(pillSubtle)
                                    .cornerRadius(16.dp)
                                    .clickable(actionStartActivity(focusIntent)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("Focus", style = TextStyle(color = white, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }

                // WIDE (4x2): Expressive panoramic banner with chunky count, stars & gold CTA
                size.width >= WIDE.width -> {
                    Row(
                        modifier = GlanceModifier.fillMaxSize().padding(14.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column(
                            modifier = GlanceModifier.defaultWeight(),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = formatCount(snapshot.streakCount),
                                    style = TextStyle(color = white, fontSize = 36.sp, fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                )
                                Spacer(GlanceModifier.width(5.dp))
                                Text(
                                    text = if (snapshot.streakCount == 1) "day" else "days",
                                    style = TextStyle(color = softWhite, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                                    modifier = GlanceModifier.padding(bottom = 5.dp),
                                    maxLines = 1,
                                )
                            }
                            Text(
                                text = if (snapshot.earnedTodayIndicator) "Done today · nice glide" else snapshot.headline,
                                style = TextStyle(color = softWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                maxLines = 1,
                            )
                            if (snapshot.sevenDayStrip.isNotEmpty()) {
                                Spacer(GlanceModifier.height(6.dp))
                                GlanceStarStrip(snapshot, goldBg, goldInk, pillSubtle, white)
                            }
                        }
                        Spacer(GlanceModifier.width(10.dp))
                        Box(
                            modifier = GlanceModifier
                                .height(48.dp)
                                .padding(horizontal = 16.dp)
                                .background(goldBg)
                                .cornerRadius(16.dp)
                                .clickable(actionStartActivity(primaryIntent)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = snapshot.actionLabel,
                                style = TextStyle(color = goldInk, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                            )
                        }
                    }
                }

                // COMPACT (2x2): Eye-catching full-bleed sky poster anchored by bold count + gold badge
                else -> {
                    Column(
                        modifier = GlanceModifier.fillMaxSize().padding(12.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalAlignment = Alignment.Start,
                    ) {
                        Spacer(GlanceModifier.defaultWeight())
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = formatCount(snapshot.streakCount),
                                style = TextStyle(color = white, fontSize = 36.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                            )
                            Spacer(GlanceModifier.width(4.dp))
                            Text(
                                text = if (snapshot.streakCount == 1) "day" else "days",
                                style = TextStyle(color = softWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                                modifier = GlanceModifier.padding(bottom = 5.dp),
                                maxLines = 1,
                            )
                        }
                        Spacer(GlanceModifier.height(3.dp))
                        StatusPill(
                            text = if (snapshot.earnedTodayIndicator) "★ Done today" else snapshot.headline,
                            bg = if (snapshot.earnedTodayIndicator) goldBg else pillSubtle,
                            ink = if (snapshot.earnedTodayIndicator) goldInk else white,
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun StatusPill(text: String, bg: ColorProvider, ink: ColorProvider) {
        Box(
            modifier = GlanceModifier
                .background(bg)
                .cornerRadius(50.dp)
                .padding(horizontal = 9.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = TextStyle(color = ink, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun GlanceStarStrip(
        snapshot: WidgetSnapshot,
        goldBg: ColorProvider,
        goldInk: ColorProvider,
        pillSubtle: ColorProvider,
        white: ColorProvider,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            snapshot.sevenDayStrip.forEach { day ->
                val bg = when (day.status) {
                    DayStatus.EARNED -> goldBg
                    DayStatus.PROTECTED -> ColorProvider(Color(0xFF7FD9D4))
                    DayStatus.OPEN -> ColorProvider(Color(0xFFFFFFFF))
                    else -> pillSubtle
                }
                val fg = when (day.status) {
                    DayStatus.EARNED, DayStatus.PROTECTED, DayStatus.OPEN -> goldInk
                    else -> white
                }
                val symbol = when (day.status) {
                    DayStatus.EARNED -> "★"
                    DayStatus.PROTECTED -> "☁"
                    DayStatus.OPEN -> "•"
                    else -> "·"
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
                        Text(symbol, style = TextStyle(color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }

    private fun formatCount(count: Int): String =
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
