package dev.momentum.domain.session

import kotlinx.serialization.Serializable

@Serializable
enum class ProtectionMode {
    MANUAL,
    USAGE_INSIGHTS,
    ASSISTED_PAUSE,
    SCHEDULED_FOCUS,
}

@Serializable
data class ProtectionCapabilities(
    val mode: ProtectionMode = ProtectionMode.MANUAL,
    val buildSupportsUsageInsights: Boolean = false,
    val buildSupportsAccessibilityPause: Boolean = false,
    val usageAccessGranted: Boolean = false,
    val usageConsentAccepted: Boolean = false,
    val accessibilityServiceEnabled: Boolean = false,
    val accessibilityConsentAccepted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val lastObservationEpochMs: Long? = null,
    val statusNote: String = "Manual mode active",
) {
    val canQueryUsage: Boolean
        get() = buildSupportsUsageInsights && usageAccessGranted && usageConsentAccepted

    val canPauseAutomatically: Boolean
        get() = buildSupportsAccessibilityPause && accessibilityServiceEnabled && accessibilityConsentAccepted

    val effectiveStatusLabel: String
        get() = when {
            canPauseAutomatically -> "Monitoring active"
            canQueryUsage -> "Usage insights only"
            buildSupportsAccessibilityPause && accessibilityConsentAccepted && !accessibilityServiceEnabled ->
                "Needs attention"
            else -> "Manual"
        }
}

@Serializable
enum class LaunchPromptStyle {
    OFF,
    LIGHT,
    DELIBERATE_PAUSE,
}

@Serializable
data class AppGroup(
    val id: String,
    val name: String,
    val packageNames: Set<String>,
    val breakDurationSeconds: Int = 300,
    val dailyBudgetSeconds: Int? = null,
    val departureGraceSeconds: Int = 90,
    val launchPromptStyle: LaunchPromptStyle = LaunchPromptStyle.LIGHT,
    val launchPromptSeconds: Int = 5,
    val extensionDurationSeconds: Int = 120,
    val maxExtensionsPerBreak: Int = 1,
    val enabled: Boolean = true,
)

@Serializable
data class ProtectionSchedule(
    val id: String,
    val label: String,
    val groupIds: Set<String>,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysOfWeek: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7), // ISO 1=Mon..7=Sun
    val enabled: Boolean = true,
    val hardBlockDuringSchedule: Boolean = false,
)

@Serializable
enum class SessionStateKind {
    IDLE,
    CHOOSING,
    ACTIVE,
    SUSPENDED,
    AT_LIMIT,
    OVERRIDE_ACTIVE,
    MANUAL_ONLY,
}

@Serializable
data class UsageSlice(
    val sliceId: String,
    val sessionId: String,
    val groupId: String,
    val packageName: String,
    val startWallMs: Long,
    val endWallMs: Long,
    val activeSeconds: Int,
    val plannedAllowanceSeconds: Int,
    val earningDateIso: String,
    val confidence: SliceConfidence,
)

@Serializable
enum class SliceConfidence {
    OBSERVED_ASSISTED,
    OBSERVED_USAGE_STATS,
    MANUAL_TIMER,
    AMBIGUOUS_UNKNOWN,
}

@Serializable
data class SessionState(
    val sessionId: String? = null,
    val revision: Long = 0,
    val kind: SessionStateKind = SessionStateKind.IDLE,
    val activeGroupId: String? = null,
    val activePackage: String? = null,
    val lastKnownBootId: String? = null,
    val activeSliceStartMonoMs: Long? = null,
    val activeSliceStartWallMs: Long? = null,
    val allowedSeconds: Int = 0,
    val originalPlannedSeconds: Int = 0,
    val observedSelectedSeconds: Int = 0,
    val extensionsUsed: Int = 0,
    val lastLeftSelectedMonoMs: Long? = null,
    val lastLeftSelectedWallMs: Long? = null,
    val overrideExpiresWallMs: Long? = null,
    val overrideReason: String? = null,
    val dailyUsedByGroupSeconds: Map<String, Int> = emptyMap(),
    val perPackageObservedSeconds: Map<String, Int> = emptyMap(),
    val currentDateIso: String? = null,
    val escalationSignal: EscalationSignal? = null,
    val recentReturnsWallMs: List<Long> = emptyList(),
    val recentDistinctPackages: List<Pair<Long, String>> = emptyList(),
    val lastPromptDismissedWallMs: Long? = null,
    val activeFocusSession: Boolean = false,
    val coverageGapDetected: Boolean = false,
    val handledEventIds: Set<String> = emptySet(),
    val completedSlices: List<UsageSlice> = emptyList(),
    val lastKnownReturnReason: String? = null,
) {
    val remainingSeconds: Int
        get() = (allowedSeconds - observedSelectedSeconds).coerceAtLeast(0)

    val overrunSeconds: Int
        get() = (observedSelectedSeconds - originalPlannedSeconds).coerceAtLeast(0)
}

@Serializable
enum class EscalationSignal {
    RAPID_RETURNS,
    MULTI_APP_HOPPING,
}

sealed interface SessionEvent {
    val eventId: String
    val wallMs: Long
    val monoMs: Long
    val bootId: String
    val dateIso: String

    data class EnterSelected(
        override val eventId: String,
        override val wallMs: Long,
        override val monoMs: Long,
        override val bootId: String,
        override val dateIso: String,
        val packageName: String,
        val isAmbiguousMultiWindow: Boolean = false,
    ) : SessionEvent

    data class LeaveSelected(
        override val eventId: String,
        override val wallMs: Long,
        override val monoMs: Long,
        override val bootId: String,
        override val dateIso: String,
    ) : SessionEvent

    data class EnterExcluded(
        override val eventId: String,
        override val wallMs: Long,
        override val monoMs: Long,
        override val bootId: String,
        override val dateIso: String,
        val reason: String,
    ) : SessionEvent

    data class ScreenOff(
        override val eventId: String,
        override val wallMs: Long,
        override val monoMs: Long,
        override val bootId: String,
        override val dateIso: String,
    ) : SessionEvent

    data class Unlock(
        override val eventId: String,
        override val wallMs: Long,
        override val monoMs: Long,
        override val bootId: String,
        override val dateIso: String,
    ) : SessionEvent

    data class BeginBreak(
        override val eventId: String,
        override val wallMs: Long,
        override val monoMs: Long,
        override val bootId: String,
        override val dateIso: String,
        val groupId: String,
        val durationSeconds: Int,
        val reason: String? = null,
    ) : SessionEvent

    data class DeadlineReached(
        override val eventId: String,
        override val wallMs: Long,
        override val monoMs: Long,
        override val bootId: String,
        override val dateIso: String,
        val expectedSessionId: String,
        val expectedRevision: Long,
    ) : SessionEvent

    data class Stop(
        override val eventId: String,
        override val wallMs: Long,
        override val monoMs: Long,
        override val bootId: String,
        override val dateIso: String,
    ) : SessionEvent

    data class Extend(
        override val eventId: String,
        override val wallMs: Long,
        override val monoMs: Long,
        override val bootId: String,
        override val dateIso: String,
        val expectedSessionId: String,
        val extraSeconds: Int,
    ) : SessionEvent

    data class StartAlternative(
        override val eventId: String,
        override val wallMs: Long,
        override val monoMs: Long,
        override val bootId: String,
        override val dateIso: String,
        val alternativeId: String,
    ) : SessionEvent

    data class Override(
        override val eventId: String,
        override val wallMs: Long,
        override val monoMs: Long,
        override val bootId: String,
        override val dateIso: String,
        val durationSeconds: Int,
        val reason: String,
    ) : SessionEvent

    data class PermissionLost(
        override val eventId: String,
        override val wallMs: Long,
        override val monoMs: Long,
        override val bootId: String,
        override val dateIso: String,
    ) : SessionEvent

    data class Reboot(
        override val eventId: String,
        override val wallMs: Long,
        override val monoMs: Long,
        override val bootId: String,
        override val dateIso: String,
    ) : SessionEvent

    data class DismissPrompt(
        override val eventId: String,
        override val wallMs: Long,
        override val monoMs: Long,
        override val bootId: String,
        override val dateIso: String,
    ) : SessionEvent
}

sealed interface SessionEffect {
    val effectId: String

    data class RequestLaunchPrompt(
        override val effectId: String,
        val sessionId: String,
        val groupId: String,
        val packageName: String,
        val delaySeconds: Int,
        val escalation: EscalationSignal?,
    ) : SessionEffect

    data class RequestLimitUi(
        override val effectId: String,
        val sessionId: String,
        val revision: Long,
        val groupId: String,
        val observedSeconds: Int,
        val plannedSeconds: Int,
        val perPackageSeconds: Map<String, Int>,
        val canExtend: Boolean,
        val extensionSeconds: Int,
    ) : SessionEffect

    data class RemoveIntervention(
        override val effectId: String,
        val reason: String,
    ) : SessionEffect

    data class ScheduleDeadline(
        override val effectId: String,
        val sessionId: String,
        val revision: Long,
        val remainingMs: Long,
    ) : SessionEffect

    data class CancelDeadline(
        override val effectId: String,
    ) : SessionEffect

    data class PersistSlice(
        override val effectId: String,
        val slice: UsageSlice,
    ) : SessionEffect

    data class RecordCoverageGap(
        override val effectId: String,
        val reason: String,
    ) : SessionEffect

    data class RouteToAlternative(
        override val effectId: String,
        val alternativeId: String,
    ) : SessionEffect
}

data class SessionTransition(
    val state: SessionState,
    val effects: List<SessionEffect>,
    val rejectedReason: String? = null,
)

data class SessionConfig(
    val groups: List<AppGroup> = emptyList(),
    val alwaysAllowedPackages: Set<String> = emptySet(),
    val schedules: List<ProtectionSchedule> = emptyList(),
    val activeFocusGroupIds: Set<String> = emptySet(),
    val capabilities: ProtectionCapabilities = ProtectionCapabilities(),
    val promptQuietPeriodMs: Long = 10 * 60 * 1000L,
    val rapidReturnWindowMs: Long = 10 * 60 * 1000L,
    val multiAppWindowMs: Long = 5 * 60 * 1000L,
    val pausedUntilWallMs: Long? = null,
) {
    fun findGroupForPackage(packageName: String): AppGroup? =
        groups.firstOrNull { it.enabled && packageName in it.packageNames }

    fun findGroupById(groupId: String): AppGroup? =
        groups.firstOrNull { it.id == groupId }

    fun isProtectionPaused(nowWallMs: Long): Boolean =
        pausedUntilWallMs != null && nowWallMs < pausedUntilWallMs
}

/**
 * Interfaces required by Section 14 for clean platform decoupling.
 */
interface ForegroundSignalSource {
    val capabilities: kotlinx.coroutines.flow.StateFlow<ProtectionCapabilities>
    val events: kotlinx.coroutines.flow.Flow<SessionEvent>
    fun refreshCapabilities()
}

interface InterventionPresenter {
    fun showPrompt(effect: SessionEffect.RequestLaunchPrompt, groupLabel: String)
    fun showLimit(effect: SessionEffect.RequestLimitUi, groupLabel: String)
    fun dismiss(reason: String)
}
