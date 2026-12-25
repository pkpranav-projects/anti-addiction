package dev.momentum.daily.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.momentum.daily.core.design.artwork.KiteCompanion
import dev.momentum.daily.core.design.artwork.KitePose
import dev.momentum.daily.core.design.components.CalmCard
import dev.momentum.daily.core.design.components.PrimaryActionButton
import dev.momentum.daily.core.design.theme.LocalReduceMotion
import dev.momentum.daily.core.design.theme.MomentumPalette
import dev.momentum.daily.core.design.theme.MomentumThemeAccess
import dev.momentum.daily.core.design.theme.TabularNumberStyle
import dev.momentum.daily.widget.WidgetUpdater
import dev.momentum.domain.personalization.DefaultAlternatives
import dev.momentum.domain.planner.ALL_INTEREST_OPTIONS
import dev.momentum.domain.planner.StarterCatalog
import dev.momentum.domain.planner.TRIGGER_OPTIONS
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * First 90 Seconds onboarding (Section 03):
 * - Phase 1: 4 swipeable story screens (zero real XP, streak, wallet, or usage entries).
 * - Phase 2: Fast, optional personal setup culminating in ONE real saved daily action,
 *   optional widget pin request, and contextual permission education.
 * - Fast Skip path works completely offline with zero permissions.
 */
@Composable
fun OnboardingFlow(
    initialInSetup: Boolean = false,
    isReplayOnly: Boolean = false,
    onSaveInterestsDream: (Set<String>, String, Set<String>) -> Unit,
    onPinExcludeAlternatives: (Set<String>, Set<String>) -> Unit,
    onSaveFirstAction: (goalTitle: String, interests: Set<String>, actionOutput: String) -> Unit,
    onFinishOnboarding: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenDiagnostics: () -> Unit,
) {
    var inSetup by remember { mutableStateOf(initialInSetup) }
    var setupStep by remember { mutableIntStateOf(0) }
    var selectedInterests by remember { mutableStateOf(setOf<String>()) }
    var dreamText by remember { mutableStateOf("") }
    var selectedTriggers by remember { mutableStateOf(setOf<String>()) }
    var pinnedAlts by remember { mutableStateOf(setOf("alt-quiet-window", "alt-water-sip")) }
    var excludedAlts by remember { mutableStateOf(setOf<String>()) }
    var firstActionText by remember { mutableStateOf("") }
    var firstActionError by remember { mutableStateOf<String?>(null) }
    var widgetMessage by remember { mutableStateOf<String?>(null) }

    val recommendedPath = remember(selectedInterests) {
        StarterCatalog.recommendForInterests(selectedInterests)
    }
    val suggestedProjectTitle = remember(dreamText, recommendedPath) {
        if (dreamText.isNotBlank()) StarterCatalog.suggestProjectTitle(dreamText) else recommendedPath.projectTitle
    }
    val firstTask = remember(recommendedPath) {
        recommendedPath.milestones.first().tasks.first()
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            if (!inSetup) {
                StoryPagerSection(
                    isReplayOnly = isReplayOnly,
                    onSkipToSetup = {
                        if (isReplayOnly) onFinishOnboarding() else inSetup = true
                    },
                    onChooseFirstStep = {
                        if (isReplayOnly) onFinishOnboarding() else inSetup = true
                    },
                )
            } else {
                // Personal Setup Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = {
                        if (setupStep > 0) setupStep -= 1 else inSetup = false
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    LinearProgressIndicator(
                        progress = { (setupStep + 1) / 6f },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = onFinishOnboarding) {
                        Text("Skip")
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    when (setupStep) {
                        0 -> {
                            SetupHeading("What do you lose track of time doing in a good way?")
                            Text(
                                "Pick as many as fit, or stay open while exploring.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MomentumThemeAccess.colors.secondaryInk,
                            )
                            FlowChipGroup(
                                options = ALL_INTEREST_OPTIONS + "I'm still exploring",
                                selected = selectedInterests,
                                onToggle = { item ->
                                    selectedInterests = if (item in selectedInterests) {
                                        selectedInterests - item
                                    } else {
                                        selectedInterests + item
                                    }
                                },
                            )
                            if (selectedInterests.isNotEmpty()) {
                                CalmCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                                    Text(
                                        "Suggested starting project",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        recommendedPath.projectTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        recommendedPath.desiredOutcome,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MomentumThemeAccess.colors.secondaryInk,
                                    )
                                }
                            }
                        }

                        1 -> {
                            SetupHeading("What would you like to make or get better at?")
                            Text(
                                "No deadline. We turn this into tiny steps you can actually finish.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MomentumThemeAccess.colors.secondaryInk,
                            )
                            OutlinedTextField(
                                value = dreamText,
                                onValueChange = { dreamText = it.take(120) },
                                label = { Text("Your goal or project idea (optional)") },
                                placeholder = { Text("e.g., Learn Android, Draw more, Write a scene") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            )
                            CalmCard {
                                Text("Small project preview", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(4.dp))
                                Text(suggestedProjectTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "First 2-minute step: ${firstTask.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MomentumThemeAccess.colors.secondaryInk,
                                )
                            }
                            Text("Optional examples", style = MaterialTheme.typography.labelMedium, color = MomentumThemeAccess.colors.secondaryInk)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf("Learn Android", "Learn AI", "Draw more", "Start writing", "Improve speaking")) { example ->
                                    AssistChip(
                                        onClick = { dreamText = example },
                                        label = { Text(example) },
                                    )
                                }
                            }
                        }

                        2 -> {
                            SetupHeading("When do you usually reach for a scroll?")
                            Text(
                                "Optional. Helps suggest fitting quiet breaks without making you log moods later.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MomentumThemeAccess.colors.secondaryInk,
                            )
                            FlowChipGroup(
                                options = TRIGGER_OPTIONS + "Prefer not to say",
                                selected = selectedTriggers,
                                onToggle = { item ->
                                    selectedTriggers = if (item == "Prefer not to say") {
                                        setOf("Prefer not to say")
                                    } else {
                                        val clean = selectedTriggers - "Prefer not to say"
                                        if (item in clean) clean - item else clean + item
                                    }
                                },
                            )
                        }

                        3 -> {
                            SetupHeading("Pin two easy rest options")
                            Text(
                                "Seated, silent, and screen-free breaks are always available. Tap to pin.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MomentumThemeAccess.colors.secondaryInk,
                            )
                            DefaultAlternatives.catalog.take(6).forEach { alt ->
                                val isPinned = alt.id in pinnedAlts
                                CalmCard(
                                    containerColor = if (isPinned) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MomentumThemeAccess.colors.elevated,
                                    onClick = {
                                        pinnedAlts = if (isPinned) pinnedAlts - alt.id else (pinnedAlts + alt.id).take(4).toSet()
                                    },
                                    contentPadding = PaddingValues(16.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(alt.title, style = MaterialTheme.typography.titleMedium)
                                            Text(alt.description, style = MaterialTheme.typography.bodyMedium, color = MomentumThemeAccess.colors.secondaryInk)
                                        }
                                        if (isPinned) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Pinned", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }

                        4 -> {
                            SetupHeading("Choose your first small win")
                            Text(
                                "Unlike the practice preview, saving this counts as real day one.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MomentumThemeAccess.colors.secondaryInk,
                            )
                            CalmCard {
                                Text("2 min · Low energy", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(4.dp))
                                Text(firstTask.title, style = MaterialTheme.typography.headlineSmall)
                                Text(firstTask.action, style = MaterialTheme.typography.bodyMedium, color = MomentumThemeAccess.colors.secondaryInk)
                                Spacer(Modifier.height(8.dp))
                                Text("Smaller option: ${firstTask.smallerOption}", style = MaterialTheme.typography.labelSmall, color = MomentumThemeAccess.colors.secondaryInk)
                            }
                            OutlinedTextField(
                                value = firstActionText,
                                onValueChange = {
                                    firstActionText = it.take(240)
                                    firstActionError = null
                                },
                                label = { Text(firstTask.output) },
                                placeholder = { Text("e.g., Start a 5-minute quiz") },
                                isError = firstActionError != null,
                                supportingText = firstActionError?.let { { Text(it) } },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TextButton(onClick = { setupStep = 5 }) {
                                Text("Later — take me to widget & finish")
                            }
                        }

                        5 -> {
                            SetupHeading("Start tomorrow from your home screen")
                            Text(
                                "Optional. Momentum works offline with zero permissions. You can enable app assistance or reminders later in Settings.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MomentumThemeAccess.colors.secondaryInk,
                            )
                            CalmCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    KiteCompanion(pose = KitePose.CURIOUS, size = 72.dp)
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Widget preview", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        Text("One small step", style = MaterialTheme.typography.titleMedium)
                                        Text("Resizable 2×2, 4×2, and 4×3 layouts", style = MaterialTheme.typography.bodyMedium, color = MomentumThemeAccess.colors.secondaryInk)
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = {
                                        val ok = WidgetUpdater.requestPin(context)
                                        widgetMessage = if (ok) {
                                            "Pin prompt opened by your launcher."
                                        } else {
                                            "Your launcher doesn't support in-app pinning. Long-press your home screen → Widgets → Momentum."
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Add widget to home screen")
                                }
                                widgetMessage?.let { msg ->
                                    Spacer(Modifier.height(6.dp))
                                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = MomentumThemeAccess.colors.secondaryInk)
                                }
                            }
                            CalmCard(onClick = onRequestNotifications, contentPadding = PaddingValues(16.dp)) {
                                Text("Optional daily reminder", style = MaterialTheme.typography.titleMedium)
                                Text("At most one calm nudge if today is still open. Tap to allow notifications.", style = MaterialTheme.typography.bodyMedium, color = MomentumThemeAccess.colors.secondaryInk)
                            }
                            CalmCard(onClick = onOpenDiagnostics, contentPadding = PaddingValues(16.dp)) {
                                Text("App groups & protection", style = MaterialTheme.typography.titleMedium)
                                Text("Review manual mode or optional disclosures in Diagnostics.", style = MaterialTheme.typography.bodyMedium, color = MomentumThemeAccess.colors.secondaryInk)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                    PrimaryActionButton(
                        text = when (setupStep) {
                            4 -> "Save & earn day one"
                            5 -> "Open Momentum"
                            else -> "Continue"
                        },
                        onClick = {
                            when (setupStep) {
                                1 -> {
                                    onSaveInterestsDream(selectedInterests, dreamText, selectedTriggers)
                                    setupStep = 2
                                }
                                2 -> {
                                    onSaveInterestsDream(selectedInterests, dreamText, selectedTriggers)
                                    setupStep = 3
                                }
                                3 -> {
                                    onPinExcludeAlternatives(pinnedAlts, excludedAlts)
                                    setupStep = 4
                                }
                                4 -> {
                                    val clean = firstActionText.trim()
                                    if (clean.isEmpty()) {
                                        firstActionError = "Write one short result to save your first day, or tap Later."
                                    } else {
                                        onSaveFirstAction(suggestedProjectTitle, selectedInterests, clean)
                                        setupStep = 5
                                    }
                                }
                                5 -> onFinishOnboarding()
                                else -> setupStep += 1
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StoryPagerSection(
    isReplayOnly: Boolean,
    onSkipToSetup: () -> Unit,
    onChooseFirstStep: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Momentum",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            TextButton(onClick = onSkipToSetup) {
                Text(if (isReplayOnly) "Close" else "Skip to setup")
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                when (page) {
                    0 -> StoryOneContent()
                    1 -> StoryTwoContent()
                    2 -> StoryThreeContent()
                    3 -> StoryFourContent()
                }
            }
        }

        // Progress dots + Back / Next buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(4) { i ->
                val active = pagerState.currentPage == i
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(if (active) 24.dp else 8.dp)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary else MomentumThemeAccess.colors.border,
                            CircleShape,
                        ),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (pagerState.currentPage > 0) {
                OutlinedButton(
                    onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                    modifier = Modifier.heightIn(min = 54.dp),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text("Back")
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                PrimaryActionButton(
                    text = when (pagerState.currentPage) {
                        0 -> "Show me how it happens"
                        3 -> if (isReplayOnly) "Done" else "Choose my first step"
                        else -> "Next"
                    },
                    onClick = {
                        if (pagerState.currentPage < 3) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else {
                            onChooseFirstStep()
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun StoryOneContent() {
    val reduceMotion = LocalReduceMotion.current
    val times = listOf("7:00", "7:05", "7:26")
    var idx by remember { mutableIntStateOf(if (reduceMotion) 2 else 0) }
    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            while (true) {
                delay(1400)
                idx = (idx + 1) % times.size
            }
        }
    }
    Spacer(Modifier.height(4.dp))
    CalmCard(
        contentPadding = PaddingValues(0.dp),
        lipColor = Color(0xFF163268),
        borderColor = Color(0xFF2B529E),
        lipHeight = 5.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(236.dp)
                .background(MomentumPalette.MorningSkyBrush),
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(dev.momentum.daily.R.drawable.kite_scene_morning),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.55f to Color(0x440D1E42),
                            1f to Color(0xD90B1A38),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = times[idx],
                    style = TabularNumberStyle.copy(fontSize = 40.sp, fontWeight = FontWeight.ExtraBold),
                    color = if (idx == 2) MomentumPalette.WarmGoldBright else Color.White,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GenericMediaTile("Photo", idx >= 1)
                    GenericMediaTile("Video", idx == 2)
                }
            }
        }
    }
    SetupHeading("You wanted five minutes.")
    Text(
        "A short break can turn into a long scroll. It’s easy to lose track of time when there’s always something else to watch.",
        style = MaterialTheme.typography.bodyLarge,
        color = MomentumThemeAccess.colors.secondaryInk,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun GenericMediaTile(label: String, highlighted: Boolean) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) MomentumPalette.WarmGold else Color(0x44FFFFFF),
        border = BorderStroke(1.5.dp, if (highlighted) MomentumPalette.WarmGoldBright else Color.White.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = if (highlighted) MomentumPalette.WarmGoldInk else Color.White,
                modifier = Modifier.size(16.dp),
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (highlighted) MomentumPalette.WarmGoldInk else Color.White,
            )
        }
    }
}

@Composable
private fun StoryTwoContent() {
    var addedVideo by remember { mutableStateOf(false) }
    val reduceMotion = LocalReduceMotion.current
    val fillVideo by animateFloatAsState(
        targetValue = if (addedVideo) 1f else 0f,
        animationSpec = tween(if (reduceMotion) 0 else 450),
        label = "story2_arc",
    )

    Spacer(Modifier.height(8.dp))
    CalmCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(modifier = Modifier.size(168.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                    val pad = 12.dp.toPx()
                    val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                    // Background track
                    drawArc(Color(0xFFDCE4F2), -90f, 360f, false, Offset(pad, pad), arcSize, style = stroke)
                    // 3 min photo segment (216 deg)
                    drawArc(MomentumPalette.KiteCobalt, -90f, 216f, false, Offset(pad, pad), arcSize, style = stroke)
                    // 2 min video segment (144 deg)
                    if (fillVideo > 0.01f) {
                        drawArc(MomentumPalette.WarmGold, 126f, 144f * fillVideo, false, Offset(pad, pad), arcSize, style = stroke)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (addedVideo) "5 / 5 min" else "3 / 5 min",
                        style = TabularNumberStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = if (addedVideo) "3 + 2 = 1 break" else "Shared break",
                        style = MaterialTheme.typography.labelSmall,
                        color = MomentumThemeAccess.colors.secondaryInk,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = { addedVideo = !addedVideo }) {
                    Text(if (addedVideo) "Replay example" else "Switch to video (+2 min)")
                }
            }
        }
    }
    SetupHeading("The timer follows your break.")
    Text(
        "Pick the apps that pull you in. Switch between them and the same timer keeps counting. When time’s up, you get a chance to choose again.",
        style = MaterialTheme.typography.bodyLarge,
        color = MomentumThemeAccess.colors.secondaryInk,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun StoryThreeContent() {
    var picked by remember { mutableStateOf<String?>(null) }
    val choices = listOf(
        "I need rest" to "Preview: A quiet 2-minute window break—no task required.",
        "I'm curious" to "Preview: Guess one tiny everyday puzzle before checking it.",
        "I have a reason to open it" to "Preview: Start a clear 5-minute timed pass and return smoothly.",
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = MomentumThemeAccess.colors.quietContainer,
    ) {
        Text(
            "Practice · zero streak or XP added",
            style = MaterialTheme.typography.labelSmall,
            color = MomentumThemeAccess.colors.onQuietContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
    SetupHeading("What do you need right now?")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        choices.forEach { (title, preview) ->
            val selected = picked == title
            CalmCard(
                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MomentumThemeAccess.colors.elevated,
                onClick = { picked = title },
                contentPadding = PaddingValues(16.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (selected) {
                    Spacer(Modifier.height(4.dp))
                    Text(preview, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
    Text(
        "Sometimes you need a break. Sometimes you want to start something. Both are okay.",
        style = MaterialTheme.typography.bodyLarge,
        color = MomentumThemeAccess.colors.secondaryInk,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun StoryFourContent() {
    var completedPreview by remember { mutableStateOf(true) }
    Spacer(Modifier.height(4.dp))
    CalmCard(
        contentPadding = PaddingValues(0.dp),
        lipColor = Color(0xFF163268),
        borderColor = Color(0xFF2B529E),
        lipHeight = 5.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(MomentumPalette.WinSkyBrush),
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(
                    if (completedPreview) dev.momentum.daily.R.drawable.kite_scene_win
                    else dev.momentum.daily.R.drawable.kite_scene_morning,
                ),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.55f to Color(0x440D1E42),
                            1f to Color(0xE00B1A38),
                        ),
                    ),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (completedPreview) "1 day · Done today" else "Start day one",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Text(
                        text = "“Start a 5-minute quiz”",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (completedPreview) MomentumPalette.WarmGold else Color(0x55FFFFFF),
                ) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (completedPreview) MomentumPalette.WarmGoldInk else Color.White,
                        modifier = Modifier.padding(8.dp).size(18.dp),
                    )
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
            TextButton(onClick = { completedPreview = !completedPreview }) {
                Text(if (completedPreview) "See before state" else "Preview day dot lighting up")
            }
        }
    }
    SetupHeading("One small win keeps your streak going.")
    Text(
        "Finish one small action a day. Opening the app alone doesn’t count. You get one free grace day so missing a day never erases your projects or rewards.",
        style = MaterialTheme.typography.bodyLarge,
        color = MomentumThemeAccess.colors.secondaryInk,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun SetupHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.semantics { heading() },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowChipGroup(
    options: List<String>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { item ->
            val isSelected = item in selected
            FilterChip(
                selected = isSelected,
                onClick = { onToggle(item) },
                label = { Text(item) },
                leadingIcon = if (isSelected) {
                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else null,
            )
        }
    }
}
