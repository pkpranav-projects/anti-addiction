package dev.momentum.daily.core.design.artwork

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.momentum.daily.core.design.theme.LocalReduceMotion
import dev.momentum.daily.core.design.theme.MomentumPalette
import dev.momentum.domain.widget.WidgetStateKind
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

enum class KitePose {
    NEUTRAL,
    CURIOUS,
    RESTING,
    PROUD,
    WELCOMING,
    CONCENTRATED,
    EVENING_STAR,
    GRACE_CLOUD,
    MILESTONE,
    PEEKING,
}

fun WidgetStateKind.toKitePose(): KitePose = when (this) {
    WidgetStateKind.LOCKED_OR_NO_DATA -> KitePose.GRACE_CLOUD
    WidgetStateKind.ACTIVE_SESSION -> KitePose.CONCENTRATED
    WidgetStateKind.MILESTONE_ACHIEVED -> KitePose.MILESTONE
    WidgetStateKind.EARNED_TODAY -> KitePose.PROUD
    WidgetStateKind.RETURNING_AFTER_GAP -> KitePose.WELCOMING
    WidgetStateKind.GRACE_USED_YESTERDAY -> KitePose.GRACE_CLOUD
    WidgetStateKind.INCOMPLETE_MORNING -> KitePose.CURIOUS
    WidgetStateKind.INCOMPLETE_AFTERNOON -> KitePose.NEUTRAL
    WidgetStateKind.INCOMPLETE_EVENING -> KitePose.EVENING_STAR
    WidgetStateKind.NO_HISTORY -> KitePose.PEEKING
}

/**
 * Expressive, articulated Jetpack Compose drawing of Kite the sky manta.
 * Features gentle bobbing, wing breathing, delayed ribbon-tail sway, rosy cheeks,
 * periodic eye blinks, twinkling ambient stars, and soft sunlit highlights.
 * Strictly honors [LocalReduceMotion].
 */
@Composable
fun KiteCompanion(
    pose: KitePose,
    modifier: Modifier = Modifier,
    size: Dp = 116.dp,
    finLiftOverride: Float = 0f,
    tailSwayOverride: Float = 0f,
    bankAngleOverride: Float = 0f,
    starScaleOverride: Float = 1f,
    showStar: Boolean = true,
    showAmbientSparkles: Boolean = false,
) {
    val reduceMotion = LocalReduceMotion.current

    val infiniteTransition = rememberInfiniteTransition(label = "kite_ambient")
    val gentleFloat by if (!reduceMotion && pose != KitePose.RESTING) {
        infiniteTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "kite_float",
        )
    } else {
        rememberUpdatedState(0f)
    }

    val delayedTailWave by if (!reduceMotion && pose != KitePose.RESTING) {
        infiniteTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, delayMillis = 240, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "kite_tail_wave",
        )
    } else {
        rememberUpdatedState(0f)
    }

    val twinkle by if (!reduceMotion && (showAmbientSparkles || pose == KitePose.PROUD || pose == KitePose.MILESTONE)) {
        infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "kite_twinkle",
        )
    } else {
        rememberUpdatedState(0.85f)
    }

    // Natural occasional eye blink when awake
    var blinking by remember { mutableStateOf(false) }
    LaunchedEffect(reduceMotion, pose) {
        if (!reduceMotion && pose in setOf(KitePose.NEUTRAL, KitePose.CURIOUS, KitePose.CONCENTRATED, KitePose.WELCOMING, KitePose.PEEKING)) {
            while (true) {
                delay(3800)
                blinking = true
                delay(135)
                blinking = false
            }
        } else {
            blinking = false
        }
    }

    val finAngle = when (pose) {
        KitePose.PROUD -> -9f
        KitePose.MILESTONE -> -13f
        KitePose.RESTING -> 6f
        KitePose.CURIOUS -> -3f
        KitePose.WELCOMING -> -6f
        else -> 0f
    } + finLiftOverride * -18f + gentleFloat * 6f

    val bodyTilt = when (pose) {
        KitePose.CURIOUS -> -6f
        KitePose.WELCOMING -> -5f
        KitePose.PROUD -> -3f
        KitePose.CONCENTRATED -> 2f
        KitePose.PEEKING -> -8f
        else -> 0f
    } + bankAngleOverride + gentleFloat * 1.5f

    val tailSway = tailSwayOverride + delayedTailWave * 7f
    val verticalOffsetFactor = gentleFloat * 0.032f

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h) / 120f

        drawKiteArtwork(
            cx = w / 2f,
            cy = h * 0.45f + h * verticalOffsetFactor,
            scale = s,
            pose = pose,
            finAngleDeg = finAngle,
            bodyTiltDeg = bodyTilt,
            tailSway = tailSway,
            starScale = starScaleOverride,
            showStar = showStar,
            isBlinking = blinking,
            sparkleAlpha = if (showAmbientSparkles || pose == KitePose.PROUD || pose == KitePose.MILESTONE) twinkle else 0f,
        )
    }
}

fun DrawScope.drawKiteArtwork(
    cx: Float,
    cy: Float,
    scale: Float,
    pose: KitePose,
    finAngleDeg: Float = 0f,
    bodyTiltDeg: Float = 0f,
    tailSway: Float = 0f,
    starScale: Float = 1f,
    showStar: Boolean = true,
    isBlinking: Boolean = false,
    sparkleAlpha: Float = 0f,
) {
    // Soft grounded shadow underneath
    drawOval(
        color = Color(0xFF142742).copy(alpha = 0.12f),
        topLeft = Offset(cx - 28f * scale, cy + 38f * scale),
        size = Size(56f * scale, 10f * scale),
    )

    // Back clouds for grace/welcoming
    if (pose == KitePose.GRACE_CLOUD || pose == KitePose.WELCOMING) {
        drawCloud(
            center = Offset(cx, cy + 16f * scale),
            scale = scale * if (pose == KitePose.GRACE_CLOUD) 1.08f else 0.88f,
            color = MomentumPalette.KiteCloud.copy(alpha = 0.92f),
        )
    }

    // Twinkling ambient sparkles around Kite
    if (sparkleAlpha > 0.05f || pose == KitePose.MILESTONE) {
        val alpha = if (pose == KitePose.MILESTONE) maxOf(sparkleAlpha, 0.85f) else sparkleAlpha
        val pts = listOf(
            Offset(cx - 42f * scale, cy - 28f * scale) to 5.2f,
            Offset(cx + 42f * scale, cy - 22f * scale) to 4.4f,
            Offset(cx - 26f * scale, cy - 42f * scale) to 3.4f,
            Offset(cx + 22f * scale, cy - 38f * scale) to 5.8f,
        )
        if (pose == KitePose.MILESTONE) {
            for (i in 0 until pts.size - 1) {
                drawLine(
                    color = MomentumPalette.WarmGold.copy(alpha = 0.55f),
                    start = pts[i].first,
                    end = pts[i + 1].first,
                    strokeWidth = 1.6f * scale,
                )
            }
        }
        pts.forEachIndexed { idx, (pt, r) ->
            val twinkleR = r * scale * (0.75f + 0.3f * ((idx % 2) * 0.5f + alpha * 0.5f))
            drawFourPointStar(pt, twinkleR, MomentumPalette.WarmGold.copy(alpha = alpha))
        }
    }

    val wingBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF3E77F0), MomentumPalette.KiteCobalt, MomentumPalette.KiteCobaltDark),
        startY = cy - 24f * scale,
        endY = cy + 20f * scale,
    )

    rotate(degrees = bodyTiltDeg, pivot = Offset(cx, cy)) {
        // Phase-delayed S-curve ribbon tail
        val tailPath = Path().apply {
            moveTo(cx, cy + 17f * scale)
            cubicTo(
                cx + (4f + tailSway * 0.55f) * scale, cy + 29f * scale,
                cx - (10f - tailSway) * scale, cy + 36f * scale,
                cx + (13f + tailSway * 1.15f) * scale, cy + 44f * scale,
            )
        }
        drawPath(
            path = tailPath,
            color = MomentumPalette.KiteCobaltDark,
            style = Stroke(width = 5.2f * scale, cap = StrokeCap.Round),
        )

        if (showStar) {
            val starCenter = Offset(
                cx + (15f + tailSway * 1.18f) * scale,
                cy + 44f * scale,
            )
            // Warm glow halo behind tail star
            drawCircle(
                color = MomentumPalette.WarmGold.copy(alpha = 0.32f),
                radius = 12f * scale * starScale,
                center = starCenter,
            )
            drawFourPointStar(
                center = starCenter,
                outerRadius = 7.8f * scale * starScale,
                color = MomentumPalette.WarmGold,
            )
            drawFourPointStar(
                center = starCenter,
                outerRadius = 4.2f * scale * starScale,
                color = MomentumPalette.WarmGoldSoft,
            )
        }

        // Left wing-fin WITH signature asymmetrical notch
        rotate(degrees = -finAngleDeg, pivot = Offset(cx - 10f * scale, cy)) {
            val leftFin = Path().apply {
                moveTo(cx - 4f * scale, cy - 16f * scale)
                cubicTo(
                    cx - 26f * scale, cy - 23f * scale,
                    cx - 52f * scale, cy - 10f * scale,
                    cx - 49f * scale, cy + 2f * scale,
                )
                // Signature asymmetrical notch on left fin edge
                lineTo(cx - 39f * scale, cy + 1f * scale)
                lineTo(cx - 42f * scale, cy + 9f * scale)
                cubicTo(
                    cx - 28f * scale, cy + 17f * scale,
                    cx - 14f * scale, cy + 19f * scale,
                    cx - 2f * scale, cy + 18f * scale,
                )
                close()
            }
            drawPath(leftFin, brush = wingBrush)
            val leftHighlight = Path().apply {
                moveTo(cx - 8f * scale, cy - 13f * scale)
                quadraticTo(cx - 30f * scale, cy - 17f * scale, cx - 44f * scale, cy - 3f * scale)
            }
            drawPath(
                leftHighlight,
                color = Color.White.copy(alpha = 0.36f),
                style = Stroke(width = 3.2f * scale, cap = StrokeCap.Round),
            )
        }

        // Right wing-fin (smooth rounded curve)
        rotate(degrees = finAngleDeg, pivot = Offset(cx + 10f * scale, cy)) {
            val rightFin = Path().apply {
                moveTo(cx + 4f * scale, cy - 16f * scale)
                cubicTo(
                    cx + 26f * scale, cy - 23f * scale,
                    cx + 52f * scale, cy - 10f * scale,
                    cx + 48f * scale, cy + 4f * scale,
                )
                cubicTo(
                    cx + 34f * scale, cy + 17f * scale,
                    cx + 15f * scale, cy + 19f * scale,
                    cx + 2f * scale, cy + 18f * scale,
                )
                close()
            }
            drawPath(rightFin, brush = wingBrush)
            val rightHighlight = Path().apply {
                moveTo(cx + 8f * scale, cy - 13f * scale)
                quadraticTo(cx + 30f * scale, cy - 17f * scale, cx + 43f * scale, cy - 2f * scale)
            }
            drawPath(
                rightHighlight,
                color = Color.White.copy(alpha = 0.36f),
                style = Stroke(width = 3.2f * scale, cap = StrokeCap.Round),
            )
        }

        // Central rounded body with sunlit crown
        drawOval(
            brush = wingBrush,
            topLeft = Offset(cx - 25f * scale, cy - 23f * scale),
            size = Size(50f * scale, 43f * scale),
        )

        // Pale icy-blue crescent belly underside
        val belly = Path().apply {
            moveTo(cx - 18f * scale, cy + 4f * scale)
            quadraticTo(cx, cy - 5f * scale, cx + 18f * scale, cy + 4f * scale)
            quadraticTo(cx, cy + 21f * scale, cx - 18f * scale, cy + 4f * scale)
            close()
        }
        drawPath(belly, color = MomentumPalette.KiteBelly)

        // Subtle rosy cheek blush for warmth & personality
        drawOval(
            color = MomentumPalette.KiteBlush.copy(alpha = 0.58f),
            topLeft = Offset(cx - 18f * scale, cy + 2f * scale),
            size = Size(7f * scale, 4f * scale),
        )
        drawOval(
            color = MomentumPalette.KiteBlush.copy(alpha = 0.58f),
            topLeft = Offset(cx + 11f * scale, cy + 2f * scale),
            size = Size(7f * scale, 4f * scale),
        )

        // Expressive eyes
        val eyeY = cy - 6f * scale
        val leftEyeX = cx - 9.5f * scale
        val rightEyeX = cx + 9.5f * scale

        when {
            pose == KitePose.RESTING || isBlinking -> {
                val leftArc = Path().apply {
                    moveTo(leftEyeX - 4.2f * scale, eyeY)
                    quadraticTo(leftEyeX, eyeY + 4f * scale, leftEyeX + 4.2f * scale, eyeY)
                }
                val rightArc = Path().apply {
                    moveTo(rightEyeX - 4.2f * scale, eyeY)
                    quadraticTo(rightEyeX, eyeY + 4f * scale, rightEyeX + 4.2f * scale, eyeY)
                }
                drawPath(leftArc, MomentumPalette.KiteEye, style = Stroke(2.8f * scale, cap = StrokeCap.Round))
                drawPath(rightArc, MomentumPalette.KiteEye, style = Stroke(2.8f * scale, cap = StrokeCap.Round))
            }
            pose == KitePose.PROUD || pose == KitePose.MILESTONE -> {
                val leftArc = Path().apply {
                    moveTo(leftEyeX - 4.5f * scale, eyeY + 2f * scale)
                    quadraticTo(leftEyeX, eyeY - 4.8f * scale, leftEyeX + 4.5f * scale, eyeY + 2f * scale)
                }
                val rightArc = Path().apply {
                    moveTo(rightEyeX - 4.5f * scale, eyeY + 2f * scale)
                    quadraticTo(rightEyeX, eyeY - 4.8f * scale, rightEyeX + 4.5f * scale, eyeY + 2f * scale)
                }
                drawPath(leftArc, MomentumPalette.KiteEye, style = Stroke(3.0f * scale, cap = StrokeCap.Round))
                drawPath(rightArc, MomentumPalette.KiteEye, style = Stroke(3.0f * scale, cap = StrokeCap.Round))
            }
            else -> {
                val eyeShiftX = if (pose == KitePose.CURIOUS) 1.5f * scale else 0f
                val eyeW = 6.6f * scale
                val eyeH = if (pose == KitePose.CONCENTRATED) 6.8f * scale else 8.8f * scale
                drawOval(
                    color = MomentumPalette.KiteEye,
                    topLeft = Offset(leftEyeX - eyeW / 2f + eyeShiftX, eyeY - eyeH / 2f),
                    size = Size(eyeW, eyeH),
                )
                drawOval(
                    color = MomentumPalette.KiteEye,
                    topLeft = Offset(rightEyeX - eyeW / 2f + eyeShiftX, eyeY - eyeH / 2f),
                    size = Size(eyeW, eyeH),
                )
                // Bright expressive sparkle gleam
                drawCircle(Color.White, 1.8f * scale, Offset(leftEyeX - 1.2f * scale + eyeShiftX, eyeY - 1.8f * scale))
                drawCircle(Color.White, 1.8f * scale, Offset(rightEyeX - 1.2f * scale + eyeShiftX, eyeY - 1.8f * scale))
                drawCircle(Color.White.copy(alpha = 0.7f), 0.9f * scale, Offset(leftEyeX + 1.1f * scale + eyeShiftX, eyeY + 1.6f * scale))
                drawCircle(Color.White.copy(alpha = 0.7f), 0.9f * scale, Offset(rightEyeX + 1.1f * scale + eyeShiftX, eyeY + 1.6f * scale))
            }
        }

        // Gentle smile
        if (pose in setOf(KitePose.PROUD, KitePose.MILESTONE, KitePose.WELCOMING, KitePose.NEUTRAL, KitePose.CURIOUS, KitePose.PEEKING)) {
            val smile = Path().apply {
                moveTo(cx - 4.5f * scale, cy + 5.2f * scale)
                quadraticTo(
                    cx,
                    cy + (if (pose == KitePose.PROUD || pose == KitePose.MILESTONE) 10.6f else 8.6f) * scale,
                    cx + 4.5f * scale,
                    cy + 5.2f * scale,
                )
            }
            drawPath(smile, color = MomentumPalette.KiteEye, style = Stroke(width = 2.2f * scale, cap = StrokeCap.Round))
        }

        if (pose == KitePose.EVENING_STAR) {
            drawFourPointStar(Offset(cx + 29f * scale, cy + 16f * scale), 8.5f * scale, MomentumPalette.WarmGold)
        }
    }

    if (pose == KitePose.PEEKING) {
        drawCloud(
            center = Offset(cx, cy + 28f * scale),
            scale = scale * 0.92f,
            color = MomentumPalette.KiteCloud.copy(alpha = 0.96f),
        )
    }
}

fun DrawScope.drawFourPointStar(center: Offset, outerRadius: Float, color: Color) {
    val innerRadius = outerRadius * 0.34f
    val path = Path().apply {
        for (i in 0 until 8) {
            val radius = if (i % 2 == 0) outerRadius else innerRadius
            val angle = Math.toRadians((i * 45.0) - 90.0)
            val x = center.x + (radius * cos(angle)).toFloat()
            val y = center.y + (radius * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawCloud(center: Offset, scale: Float, color: Color) {
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - 32f * scale, center.y - 4f * scale),
        size = Size(64f * scale, 18f * scale),
        cornerRadius = CornerRadius(10f * scale, 10f * scale),
    )
    drawCircle(color = color, radius = 14f * scale, center = Offset(center.x - 14f * scale, center.y - 6f * scale))
    drawCircle(color = color, radius = 17f * scale, center = Offset(center.x + 4f * scale, center.y - 10f * scale))
    drawCircle(color = color, radius = 12f * scale, center = Offset(center.x + 20f * scale, center.y - 4f * scale))
}
