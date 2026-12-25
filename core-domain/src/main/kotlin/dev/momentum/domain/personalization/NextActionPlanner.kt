package dev.momentum.domain.personalization

import dev.momentum.domain.planner.EnergyBand
import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
enum class StatedNeed(val label: String) {
    TIRED("I'm tired"),
    STRESSED("I'm stressed"),
    LONELY("I'm lonely"),
    BORED("I'm bored"),
    CURIOUS("I'm curious"),
    AVOIDING_TASK("Avoiding a task"),
    HABITUAL("Habitual opening"),
    ENTERTAINMENT("Want entertainment"),
}

@Serializable
data class AlternativeActivity(
    val id: String,
    val title: String,
    val description: String,
    val minutes: Int,
    val needs: Set<StatedNeed>,
    val energy: EnergyBand,
    val isSeated: Boolean = false,
    val isSilent: Boolean = false,
    val isIndoor: Boolean = true,
    val isScreenFree: Boolean = false,
    val isAccessibleLowEffort: Boolean = false,
    val requiresSocialContact: Boolean = false,
    val requiresWriting: Boolean = false,
    val requiresMovement: Boolean = false,
    val isConcreteUntimedEligible: Boolean = false,
)

@Serializable
enum class FeedbackVote {
    YES,
    A_LITTLE,
    NO,
    SKIP,
}

@Serializable
data class AlternativePreferenceState(
    val pinnedIds: Set<String> = emptySet(),
    val excludedIds: Set<String> = emptySet(),
    val recentShownIds: List<String> = emptyList(),
    val helpfulCounts: Map<String, Int> = emptyMap(),
    val dislikeCounts: Map<String, Int> = emptyMap(),
    val impressions: Map<String, Int> = emptyMap(),
)

data class RankedAlternative(
    val activity: AlternativeActivity,
    val score: Int,
    val reason: String,
    val isExploratory: Boolean = false,
)

/**
 * Default accessible, quiet, seated, indoor, and screen-free alternatives covering
 * every need listed in Section 10.
 */
object DefaultAlternatives {
    val catalog: List<AlternativeActivity> = listOf(
        AlternativeActivity(
            id = "alt-quiet-window",
            title = "Quiet window break",
            description = "Rest your eyes on something far away for two calm minutes.",
            minutes = 2,
            needs = setOf(StatedNeed.TIRED, StatedNeed.STRESSED, StatedNeed.HABITUAL),
            energy = EnergyBand.LOW,
            isSeated = true,
            isSilent = true,
            isIndoor = true,
            isScreenFree = true,
            isAccessibleLowEffort = true,
        ),
        AlternativeActivity(
            id = "alt-eyes-closed",
            title = "Rest eyes in silence",
            description = "Close your eyes, soften your jaw, and sit quietly without a task.",
            minutes = 2,
            needs = setOf(StatedNeed.TIRED, StatedNeed.STRESSED),
            energy = EnergyBand.LOW,
            isSeated = true,
            isSilent = true,
            isIndoor = true,
            isScreenFree = true,
            isAccessibleLowEffort = true,
        ),
        AlternativeActivity(
            id = "alt-notice-room",
            title = "Look away and notice the room",
            description = "Silently notice three textures or colors around you at an easy pace.",
            minutes = 2,
            needs = setOf(StatedNeed.STRESSED, StatedNeed.HABITUAL, StatedNeed.AVOIDING_TASK),
            energy = EnergyBand.LOW,
            isSeated = true,
            isSilent = true,
            isIndoor = true,
            isScreenFree = true,
            isAccessibleLowEffort = true,
        ),
        AlternativeActivity(
            id = "alt-screen-free-rest",
            title = "Five-minute screen-free break",
            description = "Put the phone face down and take five unhurried minutes off-screen.",
            minutes = 5,
            needs = setOf(StatedNeed.TIRED, StatedNeed.STRESSED),
            energy = EnergyBand.LOW,
            isSeated = true,
            isSilent = true,
            isIndoor = true,
            isScreenFree = true,
            isAccessibleLowEffort = true,
        ),
        AlternativeActivity(
            id = "alt-short-walk",
            title = "Take a short walk",
            description = "Step to another room or outside for five easy minutes.",
            minutes = 5,
            needs = setOf(StatedNeed.STRESSED, StatedNeed.BORED, StatedNeed.TIRED),
            energy = EnergyBand.MEDIUM,
            isSeated = false,
            isSilent = true,
            isIndoor = false,
            isScreenFree = true,
            requiresMovement = true,
        ),
        AlternativeActivity(
            id = "alt-private-note",
            title = "Write a private note",
            description = "Jot down one honest sentence on paper or privately—nothing needs to be fixed.",
            minutes = 5,
            needs = setOf(StatedNeed.STRESSED, StatedNeed.AVOIDING_TASK),
            energy = EnergyBand.LOW,
            isSeated = true,
            isSilent = true,
            isIndoor = true,
            requiresWriting = true,
        ),
        AlternativeActivity(
            id = "alt-pick-friend",
            title = "Decide who to contact",
            description = "Pick one person you trust to send a short hello when you feel ready.",
            minutes = 2,
            needs = setOf(StatedNeed.LONELY),
            energy = EnergyBand.LOW,
            isSeated = true,
            isSilent = true,
            isIndoor = true,
            isAccessibleLowEffort = true,
            requiresSocialContact = true,
            isConcreteUntimedEligible = true,
        ),
        AlternativeActivity(
            id = "alt-tiny-puzzle",
            title = "Predict one small puzzle",
            description = "Pick an everyday question, guess the answer first, then check later.",
            minutes = 2,
            needs = setOf(StatedNeed.CURIOUS, StatedNeed.BORED),
            energy = EnergyBand.LOW,
            isSeated = true,
            isSilent = true,
            isIndoor = true,
            isAccessibleLowEffort = true,
        ),
        AlternativeActivity(
            id = "alt-draw-object",
            title = "Draw one nearby object",
            description = "Quickly sketch the outline of a cup, lamp, or hand in two minutes.",
            minutes = 2,
            needs = setOf(StatedNeed.BORED, StatedNeed.CURIOUS),
            energy = EnergyBand.MEDIUM,
            isSeated = true,
            isSilent = true,
            isIndoor = true,
            isScreenFree = true,
        ),
        AlternativeActivity(
            id = "alt-name-first-step",
            title = "Name the first concrete action",
            description = "Shrink the avoided task to a single 2-minute verb you can actually start.",
            minutes = 2,
            needs = setOf(StatedNeed.AVOIDING_TASK, StatedNeed.HABITUAL),
            energy = EnergyBand.LOW,
            isSeated = true,
            isSilent = true,
            isIndoor = true,
            isAccessibleLowEffort = true,
            requiresWriting = true,
        ),
        AlternativeActivity(
            id = "alt-water-sip",
            title = "Sip water and pause",
            description = "Have a glass of water and let your shoulders drop before choosing again.",
            minutes = 2,
            needs = setOf(StatedNeed.TIRED, StatedNeed.HABITUAL, StatedNeed.STRESSED),
            energy = EnergyBand.LOW,
            isSeated = true,
            isSilent = true,
            isIndoor = true,
            isScreenFree = true,
            isAccessibleLowEffort = true,
        ),
        AlternativeActivity(
            id = "alt-bounded-break",
            title = "Enjoy a bounded 5-minute break",
            description = "Choose a clear stopping point first so your break actually feels like rest.",
            minutes = 5,
            needs = setOf(StatedNeed.ENTERTAINMENT, StatedNeed.BORED),
            energy = EnergyBand.LOW,
            isSeated = true,
            isSilent = true,
            isIndoor = true,
            isAccessibleLowEffort = true,
        ),
    )
}

/**
 * Transparent deterministic scoring engine (Section 13):
 *   +3 pinned
 *   +2 matching stated need
 *   +1 matching energy band
 *   +1 recently helpful activity
 *   -2 recent repeat
 *   -2 after two explicit dislikes
 * Hard exclusions never enter the candidate set (A28).
 */
class NextActionPlanner {

    fun rank(
        candidates: List<AlternativeActivity>,
        prefs: AlternativePreferenceState,
        need: StatedNeed? = null,
        energy: EnergyBand = EnergyBand.LOW,
        limit: Int = 5,
    ): List<RankedAlternative> {
        val eligible = candidates.filterNot { it.id in prefs.excludedIds }
        if (eligible.isEmpty()) return emptyList()

        return eligible.map { item ->
            var score = 0
            val reasons = mutableListOf<String>()

            if (item.id in prefs.pinnedIds) {
                score += 3
                reasons += "You pinned this"
            }
            if (need != null && need in item.needs) {
                score += 2
                reasons += "Fits ${need.label.lowercase()}"
            }
            if (item.energy == energy) {
                score += 1
                reasons += "Matches ${energy.label.lowercase()} energy"
            }
            val helpful = prefs.helpfulCounts[item.id] ?: 0
            if (helpful > 0) {
                score += 1
                reasons += "Rated helpful before"
            }
            if (item.id in prefs.recentShownIds.takeLast(2)) {
                score -= 2
            }
            val dislikes = prefs.dislikeCounts[item.id] ?: 0
            if (dislikes >= 2) {
                score -= 2
            }
            if (reasons.isEmpty()) {
                reasons += if (item.isSilent && item.isSeated) "Quiet, low-effort option" else "Available alternative"
            }
            RankedAlternative(
                activity = item,
                score = score,
                reason = reasons.joinToString(" · "),
            )
        }
            .sortedWith(
                compareByDescending<RankedAlternative> { it.score }
                    .thenBy { prefs.recentShownIds.indexOf(it.activity.id).takeIf { idx -> idx >= 0 } ?: -1 }
                    .thenBy { it.activity.minutes }
                    .thenBy { it.activity.id },
            )
            .take(limit)
    }

    /**
     * Always provides a free quiet/seated fallback even if the user customized heavily.
     */
    fun fallbackQuietOption(excludedIds: Set<String>): AlternativeActivity? =
        DefaultAlternatives.catalog
            .filter { it.isSeated && it.isSilent && it.isScreenFree && it.id !in excludedIds }
            .firstOrNull()
}

/**
 * Optional experimental local contextual bandit (Section 13).
 *
 * Strictly bounded:
 * - Only ranks preapproved, non-excluded replacement activities.
 * - Never blocks, extends restrictions, or overrides safety.
 * - Compares against [NextActionPlanner] deterministic baseline.
 */
class ExperimentalContextualBanditRanker(
    private val baseline: NextActionPlanner = NextActionPlanner(),
    private val epsilon: Double = 0.15,
) {
    fun rank(
        candidates: List<AlternativeActivity>,
        prefs: AlternativePreferenceState,
        need: StatedNeed? = null,
        energy: EnergyBand = EnergyBand.LOW,
        limit: Int = 3,
        random: Random = Random.Default,
        experimentalEnabled: Boolean = false,
    ): List<RankedAlternative> {
        val base = baseline.rank(candidates, prefs, need, energy, limit = candidates.size)
        if (!experimentalEnabled || base.size <= 1) return base.take(limit)

        // Never explore excluded activities (already filtered by baseline)
        val shouldExplore = random.nextDouble() < epsilon.coerceIn(0.0, 0.25)
        if (!shouldExplore) return base.take(limit)

        val leastSeen = base.drop(1).minByOrNull { prefs.impressions[it.activity.id] ?: 0 }
            ?: return base.take(limit)
        val top = base.take(limit).toMutableList()
        if (top.none { it.activity.id == leastSeen.activity.id }) {
            top[top.lastIndex] = leastSeen.copy(
                reason = "Experimental variety · ${leastSeen.reason}",
                isExploratory = true,
            )
        }
        return top
    }
}
