package dev.momentum.daily.core.design.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.momentum.daily.core.design.artwork.KiteCompanion
import dev.momentum.daily.core.design.artwork.KitePose
import dev.momentum.daily.core.design.artwork.drawFourPointStar
import dev.momentum.daily.core.design.theme.LocalReduceMotion
import dev.momentum.daily.core.design.theme.MomentumPalette
import dev.momentum.daily.core.design.theme.MomentumThemeAccess
import dev.momentum.daily.core.design.theme.TabularNumberStyle
import dev.momentum.domain.streak.DayStatus
import dev.momentum.domain.streak.DayStripEntry
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dimensional card with a subtle chunky bottom lip (playful, warm consumer craft).
 */
@Composable
fun CalmCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MomentumThemeAccess.colors.elevated,
    borderColor: Color = MomentumThemeAccess.colors.border,
    lipColor: Color = MomentumThemeAccess.colors.cardLip,
    lipHeight: Dp = 3.dp,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val offsetY by animateDpAsState(
        targetValue = if (onClick != null && pressed && !reduceMotion) lipHeight else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "card_press",
    )
    val shape = RoundedCornerShape(24.dp)

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = lipHeight)
                .background(lipColor, shape),
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = lipHeight)
                .offset(y = offsetY)
                .clip(shape)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true),
                            onClick = onClick,
                        )
                    } else Modifier,
                ),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.5.dp, borderColor),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

/**
 * Signature tactile 3D bottom-lipped primary action pill with spring press physics
 * and subtle haptic click.
 */
@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MomentumThemeAccess.colors.primaryButton,
    lipColor: Color = MomentumThemeAccess.colors.primaryLip,
    contentColor: Color = MomentumThemeAccess.colors.primaryButtonText,
) {
    val reduceMotion = LocalReduceMotion.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val lipHeight = 4.dp
    val pressOffset by animateDpAsState(
        targetValue = if (pressed && enabled && !reduceMotion) lipHeight else 0.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 700f),
        label = "btn_press",
    )
    val shape = RoundedCornerShape(18.dp)
    val faceColor = if (enabled) containerColor else MomentumThemeAccess.colors.border
    val backLipColor = if (enabled) lipColor else MomentumThemeAccess.colors.cardLip
    val textColor = if (enabled) contentColor else MomentumThemeAccess.colors.secondaryInk

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .matchParentSize()
                .padding(top = lipHeight)
                .background(backLipColor, shape),
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(bottom = lipHeight)
                .offset(y = pressOffset)
                .clip(shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.25f)),
                    role = Role.Button,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        onClick()
                    },
                ),
            shape = shape,
            color = faceColor,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = if (enabled) 0.16f else 0f), Color.Transparent),
                        ),
                    )
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun StaggeredEntrance(
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    var visible by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            if (delayMillis > 0) delay(delayMillis.toLong())
            visible = true
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 320, easing = FastOutSlowInEasing),
        label = "entrance_alpha",
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 22f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "entrance_offset",
    )
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            translationY = if (reduceMotion) 0f else offsetY
        },
    ) {
        content()
    }
}

@Composable
fun SectionHeading(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
fun ProtectionStatusChip(
    label: String,
    needsAttention: Boolean,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = MomentumThemeAccess.colors
    val bg = when {
        needsAttention -> ext.warningContainer
        isActive -> ext.quietContainer
        else -> ext.elevated
    }
    val border = when {
        needsAttention -> Color(0xFFE8B75C)
        isActive -> ext.quietLip
        else -> ext.border
    }
    val fg = when {
        needsAttention -> ext.onWarningContainer
        isActive -> ext.onQuietContainer
        else -> ext.secondaryInk
    }
    val dotColor = when {
        needsAttention -> Color(0xFFC47A00)
        isActive -> Color(0xFF1F9A94)
        else -> ext.secondaryInk.copy(alpha = 0.65f)
    }
    Surface(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Protection status: $label. Tap to inspect." },
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.2.dp, border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(dotColor, CircleShape),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
            )
        }
    }
}

@Composable
fun SevenDayStrip(
    entries: List<DayStripEntry>,
    modifier: Modifier = Modifier,
    onDarkSurface: Boolean = false,
) {
    val ext = MomentumThemeAccess.colors
    val reduceMotion = LocalReduceMotion.current
    val pulseTransition = rememberInfiniteTransition(label = "today_pulse")
    val todayScale by if (!reduceMotion && entries.any { it.isToday && it.status == DayStatus.OPEN }) {
        pulseTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.1f,
            animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "today_ring",
        )
    } else {
        rememberUpdatedState(1f)
    }

    val labelColor = if (onDarkSurface) Color.White.copy(alpha = 0.85f) else ext.secondaryInk
    val todayLabelColor = if (onDarkSurface) MomentumPalette.WarmGoldBright else MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                val desc = entries.joinToString(", ") { entry ->
                    val statusWord = when (entry.status) {
                        DayStatus.EARNED -> "completed"
                        DayStatus.PROTECTED -> "protected by grace"
                        DayStatus.MISSED -> "missed"
                        DayStatus.OPEN -> "open today"
                        DayStatus.FUTURE -> "no entry"
                    }
                    "${entry.shortDayLabel} ${if (entry.isToday) "(today)" else ""}: $statusWord"
                }
                contentDescription = "Seven-day history: $desc"
            },
    ) {
        if (entries.size >= 2) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .padding(horizontal = 20.dp),
            ) {
                val step = size.width / (entries.size - 1).coerceAtLeast(1)
                val cy = size.height / 2f
                for (i in 0 until entries.lastIndex) {
                    val bothLit = (entries[i].status == DayStatus.EARNED || entries[i].status == DayStatus.PROTECTED) &&
                        (entries[i + 1].status == DayStatus.EARNED || entries[i + 1].status == DayStatus.PROTECTED)
                    if (bothLit) {
                        drawLine(
                            color = MomentumPalette.WarmGold.copy(alpha = 0.78f),
                            start = Offset(i * step, cy),
                            end = Offset((i + 1) * step, cy),
                            strokeWidth = 3.dp.toPx(),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            entries.forEach { entry ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .scale(if (entry.isToday && entry.status == DayStatus.OPEN) todayScale else 1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (entry.status) {
                            DayStatus.EARNED -> {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .padding(top = 2.dp)
                                        .background(MomentumPalette.WarmGoldLip, CircleShape),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .padding(bottom = 2.dp)
                                        .background(
                                            Brush.verticalGradient(listOf(MomentumPalette.WarmGoldBright, MomentumPalette.WarmGold)),
                                            CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = MomentumPalette.WarmGoldInk,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            DayStatus.PROTECTED -> {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(ext.quietContainer, CircleShape)
                                        .border(1.8.dp, ext.onQuietContainer.copy(alpha = 0.65f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cloud,
                                        contentDescription = null,
                                        tint = ext.onQuietContainer,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                            DayStatus.OPEN -> {
                                val ring = if (onDarkSurface) MomentumPalette.WarmGoldBright else MaterialTheme.colorScheme.primary
                                Box(
                                    modifier = Modifier
                                        .size(31.dp)
                                        .border(2.5.dp, ring, CircleShape)
                                        .background(ring.copy(alpha = 0.2f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(modifier = Modifier.size(8.dp).background(ring, CircleShape))
                                }
                            }
                            DayStatus.MISSED -> {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .border(1.5.dp, labelColor.copy(alpha = 0.4f), CircleShape),
                                )
                            }
                            DayStatus.FUTURE -> {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(
                                            if (onDarkSurface) Color.White.copy(alpha = 0.18f) else ext.subtleSurface,
                                            CircleShape,
                                        ),
                                )
                            }
                        }
                    }
                    Text(
                        text = entry.shortDayLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (entry.isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                        ),
                        color = if (entry.isToday) todayLabelColor else labelColor,
                    )
                }
            }
        }
    }
}

@Composable
fun WinCelebrationDialog(
    streakBefore: Int,
    streakAfter: Int,
    summary: String,
    xpAwarded: Int,
    isFirstWinToday: Boolean,
    milestoneDay: Int?,
    showMascot: Boolean,
    onDismiss: () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val view = LocalView.current

    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val countScale = remember { Animatable(if (reduceMotion) 1f else 0.72f) }
    val showNewCount by remember { derivedStateOf { progress.value >= 0.24f || reduceMotion } }

    LaunchedEffect(Unit) {
        val haptic = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(haptic)
        if (!reduceMotion) {
            val dur = when {
                milestoneDay != null -> 1650
                isFirstWinToday -> 1150
                else -> 280
            }
            progress.animateTo(1f, animationSpec = tween(durationMillis = dur, easing = FastOutSlowInEasing))
        }
    }

    LaunchedEffect(showNewCount) {
        if (showNewCount && !reduceMotion) {
            countScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = 360f),
            )
        }
    }

    val p = progress.value
    val finLift = if (isFirstWinToday && !reduceMotion) {
        sin((p.coerceIn(0.08f, 0.72f) - 0.08f) / 0.64f * PI).toFloat()
    } else 0f
    val starArcT = ((p - 0.28f) / 0.42f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC091326))
            .clickable(onClick = onDismiss)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = if (isFirstWinToday) {
                    "Day $streakAfter earned. Saved: $summary. Tap anywhere to continue."
                } else {
                    "Saved additional action: $summary."
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        CalmCard(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 390.dp)
                .clickable(enabled = false) {},
            contentPadding = PaddingValues(0.dp),
            lipHeight = 5.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .background(MomentumPalette.WinSkyBrush),
                contentAlignment = Alignment.Center,
            ) {
                if (showMascot) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(dev.momentum.daily.R.drawable.kite_scene_win),
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (isFirstWinToday && !reduceMotion && p > 0.05f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height * 0.48f)
                        val burstT = ((p - 0.05f) / 0.75f).coerceIn(0f, 1f)
                        val easeOut = 1f - (1f - burstT) * (1f - burstT)
                        val palette = listOf(
                            MomentumPalette.WarmGold,
                            MomentumPalette.WarmGoldBright,
                            Color(0xFFFFFFFF),
                            Color(0xFF8BE0DC),
                        )
                        repeat(18) { i ->
                            val angle = (i * (360.0 / 18.0)) + (if (i % 2 == 0) 6.0 else -6.0)
                            val rad = Math.toRadians(angle)
                            val dist = (30f + (i % 3) * 28f) * easeOut.dp.toPx()
                            val pt = Offset(
                                center.x + (cos(rad) * dist).toFloat(),
                                center.y + (sin(rad) * dist * 0.78f).toFloat(),
                            )
                            val alpha = (1f - (burstT - 0.45f).coerceAtLeast(0f) / 0.55f).coerceIn(0f, 1f)
                            val r = (if (i % 2 == 0) 7.5f else 5f).dp.toPx() * (0.6f + 0.5f * (1f - burstT))
                            drawFourPointStar(pt, r, palette[i % palette.size].copy(alpha = alpha))
                        }
                    }
                }
                if (!showMascot) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(MomentumPalette.WarmGold, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = MomentumPalette.WarmGoldInk, modifier = Modifier.size(38.dp))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isFirstWinToday) {
                    val displayedCount = if (showNewCount) streakAfter else streakBefore
                    Text(
                        text = "$displayedCount ${if (displayedCount == 1) "day" else "days"}",
                        style = TabularNumberStyle.copy(fontSize = 42.sp, fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.scale(countScale.value),
                    )
                    Text(
                        text = when {
                            milestoneDay != null -> "$milestoneDay days together"
                            streakAfter == 1 -> "Day one is done!"
                            else -> "That counts for today!"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Text(
                        text = "Saved!",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MomentumThemeAccess.colors.secondaryInk,
                    textAlign = TextAlign.Center,
                )

                if (xpAwarded > 0) {
                    Surface(
                        color = MomentumPalette.WarmGoldSoft,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.5.dp, MomentumPalette.WarmGold),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = MomentumPalette.WarmGoldInk, modifier = Modifier.size(14.dp))
                            Text(
                                text = "+$xpAwarded XP",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MomentumPalette.WarmGoldInk,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                PrimaryActionButton(
                    text = if (isFirstWinToday) "Done for today" else "Continue",
                    onClick = onDismiss,
                )
            }
        }
    }
}
