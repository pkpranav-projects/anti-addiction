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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.momentum.daily.core.design.theme.LocalReduceMotion
import dev.momentum.daily.core.design.theme.MomentumPalette
import dev.momentum.domain.widget.WidgetStateKind
import kotlin.math.cos
import kotlin.math.sin

/**
 * All poses for Kite, the original tiny sky manta (Section 07).
 * Distinct construction: broad rounded cobalt wings, small asymmetrical notch on the
 * LEFT wing-fin, pale icy-blue crescent underside, two dark oval eyes, ribbon tail tipped
 * by one warm-gold four-point star.
 */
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
 * Articulated, layered Jetpack Compose drawing of Kite.
 * Animates fins, tail, and star separately (never stretches a bitmap).
 * Respects [LocalReduceMotion] strictly.
 */
@Composable
fun KiteCompanion(
    pose: KitePose,
    modifier: Modifier = Modifier,
    size: Dp = 108.dp,
    finLiftOverride: Float = 0f,
    tailSwayOverride: Float = 0f,
    bankAngleOverride: Float = 0f,
    starScaleOverride: Float = 1f,
    showStar: Boolean = true,
) {
    val reduceMotion = LocalReduceMotion.current

    // Gentle, non-distracting ambient hover only when motion is enabled
    val infiniteTransition = rememberInfiniteTransition(label = "kite_ambient")
    val gentleFloat by if (!reduceMotion && pose != KitePose.RESTING && pose != KitePose.GRACE_CLOUD) {
        infiniteTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "kite_float",
        )
    } else {
        rememberUpdatedState(0f)
    }

    val finAngle = when (pose) {
        KitePose.PROUD -> -8f
        KitePose.MILESTONE -> -12f
        KitePose.RESTING -> 6f
        KitePose.CURIOUS -> -3f
        KitePose.WELCOMING -> -5f
        else -> 0f
    } + finLiftOverride * -16f + gentleFloat * 4f

    val bodyTilt = when (pose) {
        KitePose.CURIOUS -> -6f
        KitePose.WELCOMING -> -4f
        KitePose.PROUD -> -3f
        KitePose.CONCENTRATED -> 2f
        KitePose.PEEKING -> -8f
        else -> 0f
    } + bankAngleOverride

    val tailSway = tailSwayOverride + gentleFloat * 5f
    val verticalOffsetFactor = gentleFloat * 0.025f

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h) / 120f

        drawKiteArtwork(
            cx = w / 2f,
            cy = h * 0.46f + h * verticalOffsetFactor,
            scale = s,
            pose = pose,
            finAngleDeg = finAngle,
            bodyTiltDeg = bodyTilt,
            tailSway = tailSway,
            starScale = starScaleOverride,
            showStar = showStar,
        )
    }
}

/**
 * Shared pure drawing routine so in-app Compose and Glance bitmap output share
 * identical proportions, notch geometry, eyes, and four-point star.
 */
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
) {
    // Layer 1: Soft shadow underneath
    drawOval(
        color = Color(0xFF152942).copy(alpha = 0.09f),
        topLeft = Offset(cx - 28f * scale, cy + 36f * scale),
        size = Size(56f * scale, 10f * scale),
    )

    // Layer 2: Optional soft protective cloud behind Kite
    if (pose == KitePose.GRACE_CLOUD || pose == KitePose.WELCOMING) {
        drawCloud(
            center = Offset(cx, cy + 16f * scale),
            scale = scale * if (pose == KitePose.GRACE_CLOUD) 1.05f else 0.85f,
            color = MomentumPalette.KiteCloud,
        )
    }

    // Layer 3: Milestone subtle constellation dots behind Kite
    if (pose == KitePose.MILESTONE) {
        val pts = listOf(
            Offset(cx - 38f * scale, cy - 26f * scale),
            Offset(cx - 18f * scale, cy - 42f * scale),
            Offset(cx + 22f * scale, cy - 40f * scale),
            Offset(cx + 42f * scale, cy - 20f * scale),
        )
        for (i in 0 until pts.size - 1) {
            drawLine(
                color = MomentumPalette.WarmGold.copy(alpha = 0.5f),
                start = pts[i],
                end = pts[i + 1],
                strokeWidth = 1.6f * scale,
            )
        }
        pts.forEachIndexed { idx, pt ->
            drawFourPointStar(pt, (if (idx % 2 == 0) 5.5f else 4f) * scale, MomentumPalette.WarmGold)
        }
    }

    // Rotate body assembly
    rotate(degrees = bodyTiltDeg, pivot = Offset(cx, cy)) {
        // Layer 4: Ribbon tail (phase-delayed S-curve)
        val tailPath = Path().apply {
            moveTo(cx, cy + 18f * scale)
            cubicTo(
                cx + (4f + tailSway * 0.6f) * scale, cy + 30f * scale,
                cx - (10f - tailSway) * scale, cy + 36f * scale,
                cx + (12f + tailSway * 1.1f) * scale, cy + 44f * scale,
            )
        }
        drawPath(
            path = tailPath,
            color = MomentumPalette.KiteCobaltDark,
            style = Stroke(width = 4.6f * scale, cap = StrokeCap.Round),
        )

        // Tail tip warm-gold 4-point star
        if (showStar) {
            val starCenter = Offset(
                cx + (14f + tailSway * 1.15f) * scale,
                cy + 44f * scale,
            )
            drawFourPointStar(
                center = starCenter,
                outerRadius = 7.2f * scale * starScale,
                color = MomentumPalette.WarmGold,
            )
        }

        // Layer 5: Left wing-fin WITH signature asymmetrical notch!
        rotate(degrees = -finAngleDeg, pivot = Offset(cx - 10f * scale, cy)) {
            val leftFin = Path().apply {
                moveTo(cx - 4f * scale, cy - 16f * scale)
                cubicTo(
                    cx - 26f * scale, cy - 22f * scale,
                    cx - 50f * scale, cy - 10f * scale,
                    cx - 48f * scale, cy + 2f * scale,
                )
                // Signature asymmetrical notch on left fin edge
                lineTo(cx - 39f * scale, cy + 1f * scale)
                lineTo(cx - 41f * scale, cy + 8f * scale)
                cubicTo(
                    cx - 28f * scale, cy + 16f * scale,
                    cx - 14f * scale, cy + 18f * scale,
                    cx - 2f * scale, cy + 18f * scale,
                )
                close()
            }
            drawPath(leftFin, color = MomentumPalette.KiteCobalt)
            // Soft upper highlight
            val leftHighlight = Path().apply {
                moveTo(cx - 8f * scale, cy - 13f * scale)
                quadraticTo(
                    cx - 30f * scale, cy - 16f * scale,
                    cx - 43f * scale, cy - 3f * scale,
                )
            }
            drawPath(
                leftHighlight,
                color = MomentumPalette.KiteCobaltLight.copy(alpha = 0.55f),
                style = Stroke(width = 3.2f * scale, cap = StrokeCap.Round),
            )
        }

        // Layer 6: Right wing-fin (smooth rounded curve, no notch)
        rotate(degrees = finAngleDeg, pivot = Offset(cx + 10f * scale, cy)) {
            val rightFin = Path().apply {
                moveTo(cx + 4f * scale, cy - 16f * scale)
                cubicTo(
                    cx + 26f * scale, cy - 22f * scale,
                    cx + 50f * scale, cy - 10f * scale,
                    cx + 47f * scale, cy + 4f * scale,
                )
                cubicTo(
                    cx + 34f * scale, cy + 16f * scale,
                    cx + 15f * scale, cy + 18f * scale,
                    cx + 2f * scale, cy + 18f * scale,
                )
                close()
            }
            drawPath(rightFin, color = MomentumPalette.KiteCobalt)
            val rightHighlight = Path().apply {
                moveTo(cx + 8f * scale, cy - 13f * scale)
                quadraticTo(
                    cx + 30f * scale, cy - 16f * scale,
                    cx + 42f * scale, cy - 2f * scale,
                )
            }
            drawPath(
                rightHighlight,
                color = MomentumPalette.KiteCobaltLight.copy(alpha = 0.55f),
                style = Stroke(width = 3.2f * scale, cap = StrokeCap.Round),
            )
        }

        // Layer 7: Central rounded manta body & crown
        drawOval(
            color = MomentumPalette.KiteCobalt,
            topLeft = Offset(cx - 24f * scale, cy - 22f * scale),
            size = Size(48f * scale, 42f * scale),
        )
        // Subtle darker shading near lower rim for two-tone vector feel
        drawArc(
            color = MomentumPalette.KiteCobaltDark.copy(alpha = 0.25f),
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx - 22f * scale, cy - 18f * scale),
            size = Size(44f * scale, 36f * scale),
            style = Stroke(width = 3f * scale, cap = StrokeCap.Round),
        )

        // Layer 8: Pale icy-blue crescent belly underside
        val belly = Path().apply {
            moveTo(cx - 17f * scale, cy + 4f * scale)
            quadraticTo(cx, cy - 6f * scale, cx + 17f * scale, cy + 4f * scale)
            quadraticTo(cx, cy + 20f * scale, cx - 17f * scale, cy + 4f * scale)
            close()
        }
        drawPath(belly, color = MomentumPalette.KiteBelly)

        // Layer 9: Expressive dark oval eyes (consistent spacing across every pose)
        val eyeY = cy - 4f * scale
        val leftEyeX = cx - 9f * scale
        val rightEyeX = cx + 9f * scale

        when (pose) {
            KitePose.RESTING -> {
                // Soft closed crescent eyes
                val leftArc = Path().apply {
                    moveTo(leftEyeX - 4f * scale, eyeY)
                    quadraticTo(leftEyeX, eyeY + 4f * scale, leftEyeX + 4f * scale, eyeY)
                }
                val rightArc = Path().apply {
                    moveTo(rightEyeX - 4f * scale, eyeY)
                    quadraticTo(rightEyeX, eyeY + 4f * scale, rightEyeX + 4f * scale, eyeY)
                }
                drawPath(leftArc, MomentumPalette.KiteEye, style = Stroke(2.6f * scale, cap = StrokeCap.Round))
                drawPath(rightArc, MomentumPalette.KiteEye, style = Stroke(2.6f * scale, cap = StrokeCap.Round))
            }
            KitePose.PROUD, KitePose.MILESTONE -> {
                // Happy upturned arches
                val leftArc = Path().apply {
                    moveTo(leftEyeX - 4.2f * scale, eyeY + 2f * scale)
                    quadraticTo(leftEyeX, eyeY - 4f * scale, leftEyeX + 4.2f * scale, eyeY + 2f * scale)
                }
                val rightArc = Path().apply {
                    moveTo(rightEyeX - 4.2f * scale, eyeY + 2f * scale)
                    quadraticTo(rightEyeX, eyeY - 4f * scale, rightEyeX + 4.2f * scale, eyeY + 2f * scale)
                }
                drawPath(leftArc, MomentumPalette.KiteEye, style = Stroke(2.8f * scale, cap = StrokeCap.Round))
                drawPath(rightArc, MomentumPalette.KiteEye, style = Stroke(2.8f * scale, cap = StrokeCap.Round))
            }
            else -> {
                // Classic friendly dark oval eyes with subtle gleam
                val eyeShiftX = if (pose == KitePose.CURIOUS) 1.5f * scale else 0f
                val eyeW = 6.2f * scale
                val eyeH = if (pose == KitePose.CONCENTRATED) 6.5f * scale else 8.2f * scale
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
                // Tiny calm glint
                drawCircle(
                    color = Color.White,
                    radius = 1.5f * scale,
                    center = Offset(leftEyeX - 1f * scale + eyeShiftX, eyeY - 1.5f * scale),
                )
                drawCircle(
                    color = Color.White,
                    radius = 1.5f * scale,
                    center = Offset(rightEyeX - 1f * scale + eyeShiftX, eyeY - 1.5f * scale),
                )
            }
        }

        // Layer 10: Subtle calm smile on proud / welcoming / neutral
        if (pose in setOf(KitePose.PROUD, KitePose.MILESTONE, KitePose.WELCOMING, KitePose.NEUTRAL, KitePose.CURIOUS)) {
            val smile = Path().apply {
                moveTo(cx - 4.2f * scale, cy + 5.5f * scale)
                quadraticTo(cx, cy + (if (pose == KitePose.PROUD || pose == KitePose.MILESTONE) 9.8f else 8.2f) * scale, cx + 4.2f * scale, cy + 5.5f * scale)
            }
            drawPath(
                smile,
                color = MomentumPalette.KiteEye,
                style = Stroke(width = 2f * scale, cap = StrokeCap.Round),
            )
        }

        // Optional soft star held near wing for evening quiet pose
        if (pose == KitePose.EVENING_STAR) {
            drawFourPointStar(
                center = Offset(cx + 28f * scale, cy + 16f * scale),
                outerRadius = 8f * scale,
                color = MomentumPalette.WarmGold,
            )
        }
    }

    // Small foreground cloud puff for peeking pose
    if (pose == KitePose.PEEKING) {
        drawCloud(
            center = Offset(cx, cy + 28f * scale),
            scale = scale * 0.9f,
            color = MomentumPalette.KiteCloud,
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
