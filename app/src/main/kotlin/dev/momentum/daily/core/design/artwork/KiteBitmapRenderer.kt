package dev.momentum.daily.core.design.artwork

import android.content.Context
import android.graphics.*
import android.os.Build
import android.view.WindowManager
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Renders downsampled in-memory Bitmaps of Kite for Jetpack Glance widgets,
 * strictly enforcing Android 17's RemoteViews bitmap memory cap (6 * width * height bytes).
 *
 * Always call OUTSIDE `provideContent` (inside `provideGlance`) so shared bitmaps
 * are decoded once and deduplicated across SizeMode.Responsive breakpoints.
 */
object KiteBitmapRenderer {

    private const val BYTES_PER_PIXEL_ARGB = 4L

    fun calculateWidgetMemoryCapBytes(context: Context): Long {
        val (w, h) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val wm = context.getSystemService(WindowManager::class.java)
            val bounds = wm?.currentWindowMetrics?.bounds
            if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                bounds.width().toLong() to bounds.height().toLong()
            } else {
                val dm = context.resources.displayMetrics
                dm.widthPixels.toLong() to dm.heightPixels.toLong()
            }
        } else {
            val dm = context.resources.displayMetrics
            dm.widthPixels.toLong() to dm.heightPixels.toLong()
        }
        return 6L * w * h
    }

    fun renderPoseBitmap(
        context: Context,
        pose: KitePose,
        targetSizeDp: Int = 88,
        distinctImageCount: Int = 1,
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        var px = (targetSizeDp * density).toInt().coerceIn(72, 240)
        val perImageCap = (calculateWidgetMemoryCapBytes(context) / distinctImageCount.coerceAtLeast(1))
            .coerceAtLeast(64L * 1024L)
        while (px.toLong() * px.toLong() * BYTES_PER_PIXEL_ARGB > perImageCap && px > 64) {
            px = (px * 0.8f).toInt()
        }

        val bitmap = createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val s = px / 120f
        val cx = px / 2f
        val cy = px * 0.46f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Cloud for grace/welcoming
        if (pose == KitePose.GRACE_CLOUD || pose == KitePose.WELCOMING) {
            paint.style = Paint.Style.FILL
            paint.color = "#E3ECFA".toColorInt()
            val cloudY = cy + 16f * s
            canvas.drawRoundRect(cx - 32f * s, cloudY - 4f * s, cx + 32f * s, cloudY + 14f * s, 10f * s, 10f * s, paint)
            canvas.drawCircle(cx - 14f * s, cloudY - 6f * s, 14f * s, paint)
            canvas.drawCircle(cx + 4f * s, cloudY - 10f * s, 17f * s, paint)
            canvas.drawCircle(cx + 20f * s, cloudY - 4f * s, 12f * s, paint)
        }

        // Ribbon tail
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4.6f * s
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = "#1B4196".toColorInt()
        val tail = Path().apply {
            moveTo(cx, cy + 18f * s)
            cubicTo(cx + 4f * s, cy + 30f * s, cx - 10f * s, cy + 36f * s, cx + 12f * s, cy + 44f * s)
        }
        canvas.drawPath(tail, paint)

        // Gold star at tail tip
        drawStar(canvas, cx + 14f * s, cy + 44f * s, 7.5f * s, "#FFBD55".toColorInt(), paint)

        // Left fin with signature asymmetrical notch
        paint.style = Paint.Style.FILL
        paint.color = "#2457C5".toColorInt()
        val leftFin = Path().apply {
            moveTo(cx - 4f * s, cy - 16f * s)
            cubicTo(cx - 26f * s, cy - 22f * s, cx - 50f * s, cy - 10f * s, cx - 48f * s, cy + 2f * s)
            lineTo(cx - 39f * s, cy + 1f * s)
            lineTo(cx - 41f * s, cy + 8f * s)
            cubicTo(cx - 28f * s, cy + 16f * s, cx - 14f * s, cy + 18f * s, cx - 2f * s, cy + 18f * s)
            close()
        }
        canvas.drawPath(leftFin, paint)

        // Right fin
        val rightFin = Path().apply {
            moveTo(cx + 4f * s, cy - 16f * s)
            cubicTo(cx + 26f * s, cy - 22f * s, cx + 50f * s, cy - 10f * s, cx + 47f * s, cy + 4f * s)
            cubicTo(cx + 34f * s, cy + 16f * s, cx + 15f * s, cy + 18f * s, cx + 2f * s, cy + 18f * s)
            close()
        }
        canvas.drawPath(rightFin, paint)

        // Central body oval
        canvas.drawOval(cx - 24f * s, cy - 22f * s, cx + 24f * s, cy + 20f * s, paint)

        // Pale icy-blue crescent belly
        paint.color = "#DCE8FF".toColorInt()
        val belly = Path().apply {
            moveTo(cx - 17f * s, cy + 4f * s)
            quadTo(cx, cy - 6f * s, cx + 17f * s, cy + 4f * s)
            quadTo(cx, cy + 20f * s, cx - 17f * s, cy + 4f * s)
            close()
        }
        canvas.drawPath(belly, paint)

        // Eyes
        val eyeY = cy - 4f * s
        val lx = cx - 9f * s
        val rx = cx + 9f * s
        paint.color = "#152942".toColorInt()
        when (pose) {
            KitePose.PROUD, KitePose.MILESTONE -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.8f * s
                val lArc = Path().apply {
                    moveTo(lx - 4.2f * s, eyeY + 2f * s)
                    quadTo(lx, eyeY - 4f * s, lx + 4.2f * s, eyeY + 2f * s)
                }
                val rArc = Path().apply {
                    moveTo(rx - 4.2f * s, eyeY + 2f * s)
                    quadTo(rx, eyeY - 4f * s, rx + 4.2f * s, eyeY + 2f * s)
                }
                canvas.drawPath(lArc, paint)
                canvas.drawPath(rArc, paint)
            }
            KitePose.RESTING -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.6f * s
                val lArc = Path().apply {
                    moveTo(lx - 4f * s, eyeY)
                    quadTo(lx, eyeY + 4f * s, lx + 4f * s, eyeY)
                }
                val rArc = Path().apply {
                    moveTo(rx - 4f * s, eyeY)
                    quadTo(rx, eyeY + 4f * s, rx + 4f * s, eyeY)
                }
                canvas.drawPath(lArc, paint)
                canvas.drawPath(rArc, paint)
            }
            else -> {
                paint.style = Paint.Style.FILL
                val ew = 3.1f * s
                val eh = 4.1f * s
                canvas.drawOval(lx - ew, eyeY - eh, lx + ew, eyeY + eh, paint)
                canvas.drawOval(rx - ew, eyeY - eh, rx + ew, eyeY + eh, paint)
                paint.color = Color.WHITE
                canvas.drawCircle(lx - 1f * s, eyeY - 1.5f * s, 1.4f * s, paint)
                canvas.drawCircle(rx - 1f * s, eyeY - 1.5f * s, 1.4f * s, paint)
            }
        }

        // Smile
        if (pose in setOf(KitePose.PROUD, KitePose.MILESTONE, KitePose.WELCOMING, KitePose.NEUTRAL, KitePose.CURIOUS)) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f * s
            paint.color = "#152942".toColorInt()
            val smile = Path().apply {
                moveTo(cx - 4.2f * s, cy + 5.5f * s)
                quadTo(cx, cy + 8.6f * s, cx + 4.2f * s, cy + 5.5f * s)
            }
            canvas.drawPath(smile, paint)
        }

        // Milestone sparkles
        if (pose == KitePose.MILESTONE) {
            drawStar(canvas, cx - 34f * s, cy - 28f * s, 5.2f * s, "#FFBD55".toColorInt(), paint)
            drawStar(canvas, cx + 34f * s, cy - 26f * s, 4.6f * s, "#FFBD55".toColorInt(), paint)
        }

        return bitmap
    }

    private fun drawStar(canvas: Canvas, cx: Float, cy: Float, outerR: Float, color: Int, paint: Paint) {
        val innerR = outerR * 0.34f
        val path = Path().apply {
            for (i in 0 until 8) {
                val r = if (i % 2 == 0) outerR else innerR
                val a = Math.toRadians((i * 45.0) - 90.0)
                val x = cx + (r * cos(a)).toFloat()
                val y = cy + (r * sin(a)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        paint.style = Paint.Style.FILL
        paint.color = color
        canvas.drawPath(path, paint)
    }
}
