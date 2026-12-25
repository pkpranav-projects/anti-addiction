package dev.momentum.daily.core.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "earning_days")
data class EarningDayEntity(
    @PrimaryKey val sequenceId: Long,
    val localDateIso: String,
    val zoneId: String,
    val startUtcEpochMs: Long,
    val endUtcEpochMs: Long,
    val status: String,
    val isZoneMigrationBridge: Boolean = false,
)

@Entity(
    tableName = "activity_events",
    indices = [
        Index(value = ["sourceOccurrenceId"], unique = true),
        Index(value = ["earningDaySequenceId"]),
    ],
)
data class ActivityEventEntity(
    @PrimaryKey val eventId: String,
    val sourceOccurrenceId: String,
    val category: String,
    val qualifying: Boolean,
    val completedAtUtcEpochMs: Long,
    val earningDaySequenceId: Long,
    val localDateIso: String,
    val zoneId: String,
    val activeSeconds: Int,
    val summary: String,
    val reversedByEventId: String? = null,
    val isReversal: Boolean = false,
)

@Entity(tableName = "streak_projection")
data class StreakProjectionEntity(
    @PrimaryKey val id: Int = 1,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val graceAvailable: Int = 0,
    val graceGrantedOnce: Boolean = false,
    val graceEnabled: Boolean = true,
    val earnedDaysSinceGraceUse: Int = 0,
    val totalActiveDays: Int = 0,
    val totalProtectedDays: Int = 0,
    val reconciledThroughSequenceId: Long = 0,
    val lastEarnedSequenceId: Long? = null,
    val lastGraceUsedSequenceId: Long? = null,
    val revision: Long = 0,
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val desiredOutcome: String,
    val interestTag: String,
    val orderIndex: Int,
    val status: String,
    val notes: String = "",
    val linkedResource: String = "",
    val lastContextSummary: String = "",
    val createdAtUtcMs: Long,
    val completedAtUtcMs: Long? = null,
    val archivedAtUtcMs: Long? = null,
)

@Entity(
    tableName = "milestones",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["projectId"])],
)
data class MilestoneEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val title: String,
    val finishCondition: String,
    val orderIndex: Int,
    val completed: Boolean = false,
    val completedAtUtcMs: Long? = null,
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = MilestoneEntity::class,
            parentColumns = ["id"],
            childColumns = ["milestoneId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["projectId"]), Index(value = ["milestoneId"])],
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val milestoneId: String,
    val title: String,
    val actionVerb: String,
    val estimatedMinutes: Int,
    val energy: String,
    val context: String,
    val expectedOutput: String,
    val smallerAlternative: String,
    val nextStepHint: String,
    val orderIndex: Int,
    val completed: Boolean = false,
    val completedOutput: String? = null,
    val completedAtUtcMs: Long? = null,
)

@Entity(
    tableName = "task_occurrences",
    indices = [Index(value = ["taskId"]), Index(value = ["earningDaySequenceId"])],
)
data class TaskOccurrenceEntity(
    @PrimaryKey val occurrenceId: String,
    val taskId: String?,
    val projectId: String?,
    val titleSnapshot: String,
    val outputContent: String,
    val nextStepSnapshot: String,
    val earningDaySequenceId: Long,
    val completedAtUtcMs: Long,
    val isPrivateOffline: Boolean = false,
)

@Entity(tableName = "app_groups")
data class AppGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val breakDurationSeconds: Int,
    val dailyBudgetSeconds: Int? = null,
    val departureGraceSeconds: Int = 90,
    val launchPromptStyle: String = "LIGHT",
    val launchPromptSeconds: Int = 5,
    val extensionDurationSeconds: Int = 120,
    val maxExtensionsPerBreak: Int = 1,
    val enabled: Boolean = true,
)

@Entity(
    tableName = "app_group_members",
    foreignKeys = [
        ForeignKey(
            entity = AppGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["groupId"]), Index(value = ["packageName"], unique = true)],
)
data class AppGroupMemberEntity(
    @PrimaryKey val packageName: String,
    val groupId: String,
    val displayName: String,
)

@Entity(tableName = "protection_schedules")
data class ProtectionScheduleEntity(
    @PrimaryKey val id: String,
    val label: String,
    val groupIdsCsv: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysOfWeekCsv: String,
    val enabled: Boolean = true,
    val hardBlockDuringSchedule: Boolean = false,
)

@Entity(tableName = "session_outcomes")
data class SessionOutcomeEntity(
    @PrimaryKey val sessionId: String,
    val kind: String, // "FOCUS" | "BREAK" | "RECOVERY"
    val groupId: String?,
    val projectId: String?,
    val taskId: String?,
    val plannedSeconds: Int,
    val observedActiveSeconds: Int,
    val extensionsUsed: Int = 0,
    val overrode: Boolean = false,
    val endingKnown: Boolean = true,
    val reopenedWithinFiveMin: Boolean? = null,
    val hadExplicitReentryReason: Boolean = false,
    val earningDateIso: String,
    val startedAtUtcMs: Long,
    val endedAtUtcMs: Long,
    val note: String = "",
)

@Entity(
    tableName = "usage_slices",
    indices = [Index(value = ["earningDateIso"]), Index(value = ["sessionId"])],
)
data class UsageSliceEntity(
    @PrimaryKey val sliceId: String,
    val sessionId: String,
    val groupId: String,
    val packageName: String,
    val startWallMs: Long,
    val endWallMs: Long,
    val activeSeconds: Int,
    val plannedAllowanceSeconds: Int,
    val earningDateIso: String,
    val confidence: String,
)

@Entity(
    tableName = "reward_ledger",
    indices = [Index(value = ["sourceKey"], unique = true), Index(value = ["earningDateIso"])],
)
data class LedgerEntryEntity(
    @PrimaryKey val entryId: String,
    val sourceKey: String,
    val currency: String,
    val type: String,
    val amount: Int,
    val earningDateIso: String,
    val createdAtUtcEpochMs: Long,
    val reasonLabel: String,
    val skillTag: String? = null,
    val reservationId: String? = null,
    val reversesEntryId: String? = null,
    val activityId: String? = null,
)

@Entity(tableName = "reward_shelf")
data class RewardShelfEntity(
    @PrimaryKey val id: String,
    val title: String,
    val targetCount: Int,
    val targetType: String,
    val currentCount: Int = 0,
    val status: String = "IN_PROGRESS",
    val enjoyedAtUtcEpochMs: Long? = null,
)

@Entity(tableName = "alternative_prefs")
data class AlternativePrefEntity(
    @PrimaryKey val alternativeId: String,
    val pinned: Boolean = false,
    val excluded: Boolean = false,
    val helpfulCount: Int = 0,
    val dislikeCount: Int = 0,
    val impressionCount: Int = 0,
    val lastShownUtcMs: Long? = null,
)

@Entity(tableName = "alternative_feedback")
data class AlternativeFeedbackEntity(
    @PrimaryKey val id: String,
    val alternativeId: String,
    val alternativeTitle: String,
    val vote: String,
    val recordedAtUtcMs: Long,
)

@Entity(tableName = "watch_to_build_items")
data class WatchToBuildEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceUrl: String?,
    val pastedNotes: String,
    val chosenExperimentTitle: String,
    val experimentOutput: String = "",
    val completed: Boolean = false,
    val selfLabeledLearningMinutes: Int = 0,
    val createdAtUtcMs: Long,
)

@Entity(tableName = "widget_configs")
data class WidgetConfigEntity(
    @PrimaryKey val appWidgetId: Int,
    val visualStyle: String = "KITE_COMPANION",
    val privacyMode: String = "STANDARD",
    val lastRenderedDateIso: String? = null,
    val lastSnapshotRevision: Long = 0,
)

@Entity(tableName = "effect_outbox")
data class EffectOutboxEntity(
    @PrimaryKey val effectKey: String,
    val kind: String,
    val payload: String,
    val createdAtUtcMs: Long,
    val acknowledged: Boolean = false,
    val retryCount: Int = 0,
)

@Entity(tableName = "consent_records")
data class ConsentRecordEntity(
    @PrimaryKey val capabilityKey: String,
    val disclosureVersion: Int,
    val accepted: Boolean,
    val updatedAtUtcMs: Long,
)

@Entity(tableName = "active_focus_snapshot")
data class ActiveFocusSnapshotEntity(
    @PrimaryKey val id: Int = 1,
    val sessionId: String,
    val kind: String, // "FOCUS" | "RECOVERY" | "BREAK_PASS"
    val label: String,
    val projectId: String?,
    val taskId: String?,
    val selectedGroupIdsCsv: String,
    val plannedSeconds: Int,
    val accumulatedActiveSeconds: Int,
    val runningSinceMonoMs: Long?,
    val runningSinceWallMs: Long?,
    val bootId: String,
    val isPaused: Boolean,
    val reservationId: String? = null,
    val updatedAtUtcMs: Long,
)
