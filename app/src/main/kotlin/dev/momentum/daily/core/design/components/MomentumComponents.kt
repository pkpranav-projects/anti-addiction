package dev.momentum.daily.core.design.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

@Composable
fun CalmCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MomentumThemeAccess.colors.elevated,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val ext = MomentumThemeAccess.colors
    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, ext.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun SectionHeading(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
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
        else -> ext.subtleSurface
    }
    val fg = when {
        needsAttention -> ext.onWarningContainer
        isActive -> ext.onQuietContainer
        else -> ext.secondaryInk
    }
    val dotColor = when {
        needsAttention -> Color(0xFFC47A00)
        isActive -> Color(0xFF1F9A94)
        else -> ext.secondaryInk.copy(alpha = 0.6f)
    }
    Surface(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Protection status: $label. Tap to inspect." },
        shape = RoundedCornerShape(50),
        color = bg,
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

/**
 * Accessible seven-day streak strip distinguishing Earned, Protected, Missed, Open,
 * and Future dates using DISTINCT SHAPES as well as color (Section 05 & 15).
 */
@Composable
fun SevenDayStrip(
    entries: List<DayStripEntry>,
    modifier: Modifier = Modifier,
) {
    val ext = MomentumThemeAccess.colors
    Row(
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
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        entries.forEach { entry ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier.size(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    when (entry.status) {
                        DayStatus.EARNED -> {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(MomentumPalette.WarmGold, CircleShape),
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
                                    .border(1.5.dp, ext.onQuietContainer.copy(alpha = 0.6f), CircleShape),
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
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                                )
                            }
                        }
                        DayStatus.MISSED -> {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .border(1.5.dp, ext.secondaryInk.copy(alpha = 0.35f), CircleShape),
                            )
                        }
                        DayStatus.FUTURE -> {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .background(ext.subtleSurface, CircleShape),
                            )
                        }
                    }
                }
                Text(
                    text = entry.shortDayLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (entry.isToday) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (entry.isToday) MaterialTheme.colorScheme.primary else ext.secondaryInk,
                )
            }
        }
    }
}

/**
 * Signature 900–1200 ms daily win celebration (Section 07):
 * - 0–120 ms: acknowledge Save
 * - 120–350 ms: lift fins and swap count
 * - 350–750 ms: arc gold star from tail to today's dot
 * - 750–1050 ms: settle tail & display saved result
 * - Milestones (7, 30, 100, 365): small constellation resolves (up to 1800 ms, skippable)
 * Respects Reduce Motion strictly with immediate final state + TalkBack announcement.
 */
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
    val showNewCount by remember { derivedStateOf { progress.value >= 0.25f || reduceMotion } }

    LaunchedEffect(Unit) {
        val haptic = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(haptic)
        if (!reduceMotion) {
            val dur = when {
                milestoneDay != null -> 1600
                isFirstWinToday -> 1050
                else -> 240
            }
            progress.animateTo(1f, animationSpec = tween(durationMillis = dur, easing = FastOutSlowInEasing))
        }
    }

    val p = progress.value
    val finLift = if (isFirstWinToday && !reduceMotion) {
        kotlin.math.sin((p.coerceIn(0.1f, 0.7f) - 0.1f) / 0.6f * Math.PI).toFloat()
    } else 0f
    val starArcT = ((p - 0.30f) / 0.42f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.48f))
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
                .widthIn(max = 380.dp)
                .clickable(enabled = false) {},
            contentPadding = PaddingValues(28.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier.size(width = 180.dp, height = 128.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (showMascot) {
                        KiteCompanion(
                            pose = if (milestoneDay != null) KitePose.MILESTONE else if (isFirstWinToday) KitePose.PROUD else KitePose.NEUTRAL,
                            size = 116.dp,
                            finLiftOverride = finLift,
                            tailSwayOverride = if (isFirstWinToday) (1f - p) * 6f else 0f,
                            showStar = starArcT <= 0.01f || starArcT >= 0.99f,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(MomentumPalette.WarmGold, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = MomentumPalette.WarmGoldInk, modifier = Modifier.size(34.dp))
                        }
                    }

                    // Traveling star arc from tail to upper dot during 350–750 ms
                    if (isFirstWinToday && !reduceMotion && starArcT in 0.02f..0.98f) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val start = Offset(size.width * 0.58f, size.height * 0.78f)
                            val end = Offset(size.width * 0.50f, size.height * 0.14f)
                            val ctrl = Offset(size.width * 0.88f, size.height * 0.38f)
                            val t = starArcT
                            val inv = 1f - t
                            val x = inv * inv * start.x + 2 * inv * t * ctrl.x + t * t * end.x
                            val y = inv * inv * start.y + 2 * inv * t * ctrl.y + t * t * end.y
                            drawFourPointStar(Offset(x, y), 10.dp.toPx(), MomentumPalette.WarmGold)
                        }
                    }
                }

                if (isFirstWinToday) {
                    val displayedCount = if (showNewCount) streakAfter else streakBefore
                    Text(
                        text = "$displayedCount ${if (displayedCount == 1) "day" else "days"}",
                        style = TabularNumberStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = when {
                            milestoneDay != null -> "$milestoneDay days together"
                            streakAfter == 1 -> "Day one is done."
                            else -> "Saved. That counts for today."
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Text(
                        text = "Saved",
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
                        color = MomentumThemeAccess.colors.subtleSurface,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = "+$xpAwarded XP",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                PrimaryActionButton(
                    text = if (isFirstWinToday) "Done for today" else "Continue",
                    onClick = onDismiss,
                )
            }
        }
    }
}
