package dev.momentum.daily.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MomentumDao {

    // Earning Days & Events
    @Query("SELECT * FROM earning_days ORDER BY sequenceId ASC")
    fun observeAllDays(): Flow<List<EarningDayEntity>>

    @Query("SELECT * FROM earning_days ORDER BY sequenceId ASC")
    suspend fun getAllDays(): List<EarningDayEntity>

    @Query("SELECT * FROM earning_days ORDER BY sequenceId DESC LIMIT 1")
    suspend fun getLatestDay(): EarningDayEntity?

    @Upsert
    suspend fun upsertDays(days: List<EarningDayEntity>)

    @Upsert
    suspend fun upsertDay(day: EarningDayEntity)

    @Query("SELECT * FROM activity_events ORDER BY completedAtUtcEpochMs ASC")
    fun observeAllEvents(): Flow<List<ActivityEventEntity>>

    @Query("SELECT * FROM activity_events ORDER BY completedAtUtcEpochMs ASC")
    suspend fun getAllEvents(): List<ActivityEventEntity>

    @Query("SELECT * FROM activity_events WHERE sourceOccurrenceId = :occurrenceId LIMIT 1")
    suspend fun getEventByOccurrence(occurrenceId: String): ActivityEventEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEventIgnore(event: ActivityEventEntity): Long

    // Streak projection
    @Query("SELECT * FROM streak_projection WHERE id = 1")
    fun observeStreakProjection(): Flow<StreakProjectionEntity?>

    @Query("SELECT * FROM streak_projection WHERE id = 1")
    suspend fun getStreakProjection(): StreakProjectionEntity?

    @Upsert
    suspend fun upsertStreakProjection(projection: StreakProjectionEntity)

    // Projects, Milestones, Tasks
    @Query("SELECT * FROM projects ORDER BY orderIndex ASC, createdAtUtcMs DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects ORDER BY orderIndex ASC, createdAtUtcMs DESC")
    suspend fun getProjects(): List<ProjectEntity>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProjectById(id: String): ProjectEntity?

    @Upsert
    suspend fun upsertProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProject(id: String)

    @Query("SELECT * FROM milestones WHERE projectId = :projectId ORDER BY orderIndex ASC")
    fun observeMilestones(projectId: String): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones ORDER BY orderIndex ASC")
    fun observeAllMilestones(): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones WHERE projectId = :projectId ORDER BY orderIndex ASC")
    suspend fun getMilestones(projectId: String): List<MilestoneEntity>

    @Upsert
    suspend fun upsertMilestones(milestones: List<MilestoneEntity>)

    @Upsert
    suspend fun upsertMilestone(milestone: MilestoneEntity)

    @Query("SELECT * FROM tasks WHERE projectId = :projectId ORDER BY orderIndex ASC")
    fun observeTasksForProject(projectId: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY orderIndex ASC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY orderIndex ASC")
    suspend fun getAllTasks(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: String): TaskEntity?

    @Upsert
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Upsert
    suspend fun upsertTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOccurrenceIgnore(occurrence: TaskOccurrenceEntity): Long

    @Query("SELECT * FROM task_occurrences ORDER BY completedAtUtcMs DESC")
    fun observeOccurrences(): Flow<List<TaskOccurrenceEntity>>

    @Query("SELECT * FROM task_occurrences ORDER BY completedAtUtcMs DESC")
    suspend fun getOccurrences(): List<TaskOccurrenceEntity>

    // App groups & Schedules
    @Query("SELECT * FROM app_groups ORDER BY name ASC")
    fun observeAppGroups(): Flow<List<AppGroupEntity>>

    @Query("SELECT * FROM app_groups ORDER BY name ASC")
    suspend fun getAppGroups(): List<AppGroupEntity>

    @Upsert
    suspend fun upsertAppGroup(group: AppGroupEntity)

    @Query("DELETE FROM app_groups WHERE id = :groupId")
    suspend fun deleteAppGroup(groupId: String)

    @Query("SELECT * FROM app_group_members")
    fun observeAppGroupMembers(): Flow<List<AppGroupMemberEntity>>

    @Query("SELECT * FROM app_group_members")
    suspend fun getAppGroupMembers(): List<AppGroupMemberEntity>

    @Upsert
    suspend fun upsertAppGroupMember(member: AppGroupMemberEntity)

    @Query("DELETE FROM app_group_members WHERE packageName = :pkg")
    suspend fun removeAppGroupMember(pkg: String)

    @Query("SELECT * FROM protection_schedules ORDER BY startHour ASC, startMinute ASC")
    fun observeSchedules(): Flow<List<ProtectionScheduleEntity>>

    @Query("SELECT * FROM protection_schedules")
    suspend fun getSchedules(): List<ProtectionScheduleEntity>

    @Upsert
    suspend fun upsertSchedule(schedule: ProtectionScheduleEntity)

    @Query("DELETE FROM protection_schedules WHERE id = :id")
    suspend fun deleteSchedule(id: String)

    // Sessions & Slices
    @Upsert
    suspend fun upsertSessionOutcome(outcome: SessionOutcomeEntity)

    @Query("SELECT * FROM session_outcomes ORDER BY endedAtUtcMs DESC")
    fun observeSessionOutcomes(): Flow<List<SessionOutcomeEntity>>

    @Query("SELECT * FROM session_outcomes ORDER BY endedAtUtcMs DESC")
    suspend fun getSessionOutcomes(): List<SessionOutcomeEntity>

    @Query("SELECT COALESCE(SUM(observedActiveSeconds), 0) FROM session_outcomes WHERE kind = 'FOCUS' AND earningDateIso = :dateIso")
    suspend fun getFocusSecondsForDate(dateIso: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUsageSliceIgnore(slice: UsageSliceEntity): Long

    @Query("SELECT * FROM usage_slices ORDER BY startWallMs DESC")
    fun observeUsageSlices(): Flow<List<UsageSliceEntity>>

    @Query("SELECT * FROM usage_slices ORDER BY startWallMs DESC")
    suspend fun getUsageSlices(): List<UsageSliceEntity>

    @Query("DELETE FROM usage_slices WHERE endWallMs < :cutoffWallMs")
    suspend fun deleteOldUsageSlices(cutoffWallMs: Long)

    @Query("DELETE FROM usage_slices")
    suspend fun clearAllUsageSlices()

    @Query("DELETE FROM session_outcomes WHERE kind = 'BREAK'")
    suspend fun clearBreakOutcomes()

    // Ledger & Reward Shelf
    @Query("SELECT * FROM reward_ledger ORDER BY createdAtUtcEpochMs ASC")
    fun observeLedgerEntries(): Flow<List<LedgerEntryEntity>>

    @Query("SELECT * FROM reward_ledger ORDER BY createdAtUtcEpochMs ASC")
    suspend fun getLedgerEntries(): List<LedgerEntryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLedgerEntryIgnore(entry: LedgerEntryEntity): Long

    @Query("SELECT * FROM reward_shelf ORDER BY status ASC, title ASC")
    fun observeRewardShelf(): Flow<List<RewardShelfEntity>>

    @Query("SELECT * FROM reward_shelf")
    suspend fun getRewardShelf(): List<RewardShelfEntity>

    @Upsert
    suspend fun upsertRewardShelfItem(item: RewardShelfEntity)

    @Query("DELETE FROM reward_shelf WHERE id = :id")
    suspend fun deleteRewardShelfItem(id: String)

    // Alternatives & Feedback
    @Query("SELECT * FROM alternative_prefs")
    fun observeAlternativePrefs(): Flow<List<AlternativePrefEntity>>

    @Query("SELECT * FROM alternative_prefs")
    suspend fun getAlternativePrefs(): List<AlternativePrefEntity>

    @Upsert
    suspend fun upsertAlternativePref(pref: AlternativePrefEntity)

    @Query("DELETE FROM alternative_prefs")
    suspend fun clearAlternativePrefs()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFeedbackIgnore(feedback: AlternativeFeedbackEntity)

    @Query("SELECT * FROM alternative_feedback ORDER BY recordedAtUtcMs DESC")
    fun observeFeedback(): Flow<List<AlternativeFeedbackEntity>>

    @Query("SELECT * FROM alternative_feedback ORDER BY recordedAtUtcMs DESC")
    suspend fun getFeedback(): List<AlternativeFeedbackEntity>

    @Query("DELETE FROM alternative_feedback")
    suspend fun clearFeedback()

    // Watch to build
    @Query("SELECT * FROM watch_to_build_items ORDER BY createdAtUtcMs DESC")
    fun observeWatchToBuild(): Flow<List<WatchToBuildEntity>>

    @Query("SELECT * FROM watch_to_build_items ORDER BY createdAtUtcMs DESC")
    suspend fun getWatchToBuild(): List<WatchToBuildEntity>

    @Upsert
    suspend fun upsertWatchToBuild(item: WatchToBuildEntity)

    @Query("DELETE FROM watch_to_build_items WHERE id = :id")
    suspend fun deleteWatchToBuild(id: String)

    // Widget configs
    @Query("SELECT * FROM widget_configs WHERE appWidgetId = :id")
    suspend fun getWidgetConfig(id: Int): WidgetConfigEntity?

    @Query("SELECT * FROM widget_configs")
    fun observeWidgetConfigs(): Flow<List<WidgetConfigEntity>>

    @Query("SELECT * FROM widget_configs")
    suspend fun getWidgetConfigs(): List<WidgetConfigEntity>

    @Upsert
    suspend fun upsertWidgetConfig(config: WidgetConfigEntity)

    @Query("DELETE FROM widget_configs WHERE appWidgetId = :id")
    suspend fun deleteWidgetConfig(id: Int)

    // Outbox
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOutboxIgnore(entry: EffectOutboxEntity)

    @Query("SELECT * FROM effect_outbox WHERE acknowledged = 0 ORDER BY createdAtUtcMs ASC")
    suspend fun getPendingOutbox(): List<EffectOutboxEntity>

    @Query("UPDATE effect_outbox SET acknowledged = 1 WHERE effectKey = :key")
    suspend fun ackOutbox(key: String)

    // Consent
    @Query("SELECT * FROM consent_records")
    fun observeConsents(): Flow<List<ConsentRecordEntity>>

    @Query("SELECT * FROM consent_records WHERE capabilityKey = :key")
    suspend fun getConsent(key: String): ConsentRecordEntity?

    @Upsert
    suspend fun upsertConsent(record: ConsentRecordEntity)

    // Active Focus snapshot
    @Query("SELECT * FROM active_focus_snapshot WHERE id = 1")
    fun observeActiveFocus(): Flow<ActiveFocusSnapshotEntity?>

    @Query("SELECT * FROM active_focus_snapshot WHERE id = 1")
    suspend fun getActiveFocus(): ActiveFocusSnapshotEntity?

    @Upsert
    suspend fun upsertActiveFocus(snapshot: ActiveFocusSnapshotEntity)

    @Query("DELETE FROM active_focus_snapshot")
    suspend fun clearActiveFocus()
}
