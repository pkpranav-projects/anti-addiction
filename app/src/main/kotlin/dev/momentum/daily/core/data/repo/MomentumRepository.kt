package dev.momentum.daily.core.data.repo

import androidx.room.withTransaction
import dev.momentum.daily.core.data.db.*
import dev.momentum.daily.core.data.prefs.PreferencesRepository
import dev.momentum.domain.personalization.*
import dev.momentum.domain.planner.*
import dev.momentum.domain.rewards.*
import dev.momentum.domain.session.*
import dev.momentum.domain.streak.*
import dev.momentum.domain.time.TimeBands
import dev.momentum.domain.time.WallClock
import dev.momentum.domain.widget.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

data class CompletionOutcome(
    val eventId: String,
    val wasDuplicate: Boolean,
    val isFirstWinToday: Boolean,
    val streakBefore: Int,
    val streakAfter: Int,
    val earnedTodayCount: Int,
    val milestoneReached: Int?,
    val xpAwarded: Int,
    val savedSummary: String,
    val clockWarning: Boolean = false,
)

data class MomentumDashboardData(
    val projection: StreakProjection = StreakProjection(),
    val today: EarningDay? = null,
    val sevenDayStrip: List<DayStripEntry> = emptyList(),
    val earnedToday: Boolean = false,
    val todayCompletions: List<ActivityEvent> = emptyList(),
    val projects: List<Project> = emptyList(),
    val milestones: List<Milestone> = emptyList(),
    val tasks: List<ProjectTask> = emptyList(),
    val nextTask: ProjectTask? = null,
    val totalXp: Int = 0,
    val skills: List<SkillProgress> = emptyList(),
    val rewardShelf: List<RewardShelfItem> = emptyList(),
    val entertainmentBalance: EntertainmentBalance? = null,
    val appGroups: List<AppGroup> = emptyList(),
    val schedules: List<ProtectionSchedule> = emptyList(),
    val activeFocus: ActiveFocusSnapshotEntity? = null,
    val recentSlices: List<UsageSlice> = emptyList(),
    val sessionOutcomes: List<SessionOutcomeEntity> = emptyList(),
    val feedbackRecords: List<AlternativeFeedbackEntity> = emptyList(),
    val watchToBuildItems: List<WatchToBuildEntity> = emptyList(),
    val alternativePrefs: AlternativePreferenceState = AlternativePreferenceState(),
    val returningAfterGap: Boolean = false,
    val graceUsedYesterday: Boolean = false,
    val graceNoticePendingSeq: Long? = null,
    val milestonePendingDay: Int? = null,
)

/**
 * Single-source-of-truth repository coordinating Room transactions, Domain engines,
 * DataStore preferences, and post-commit widget/reminder callbacks.
 */
class MomentumRepository(
    private val db: MomentumDatabase,
    private val prefsRepo: PreferencesRepository,
    private val wallClock: WallClock,
    private val onPostCommitRefresh: suspend (earnedToday: Boolean, eventId: String?) -> Unit = { _, _ -> },
) {
    private val dao = db.dao()
    private val dayPolicy = DayPolicy()
    private val reconcileMutex = Mutex()

    val preferences = prefsRepo.preferences

    val dashboardFlow: Flow<MomentumDashboardData> = combine(
        combine(
            dao.observeAllDays(),
            dao.observeAllEvents(),
            dao.observeStreakProjection(),
            dao.observeProjects(),
            dao.observeAllMilestones(),
        ) { days, events, proj, projects, milestones ->
            Quint(days, events, proj, projects, milestones)
        },
        combine(
            dao.observeAllTasks(),
            dao.observeLedgerEntries(),
            dao.observeRewardShelf(),
            dao.observeAppGroups(),
            dao.observeAppGroupMembers(),
        ) { tasks, ledger, shelf, groups, members ->
            Quint(tasks, ledger, shelf, groups, members)
        },
        combine(
            dao.observeSchedules(),
            dao.observeActiveFocus(),
            dao.observeUsageSlices(),
            dao.observeSessionOutcomes(),
            dao.observeFeedback(),
        ) { schedules, activeFocus, slices, outcomes, feedback ->
            Quint(schedules, activeFocus, slices, outcomes, feedback)
        },
        combine(
            dao.observeWatchToBuild(),
            dao.observeAlternativePrefs(),
            prefsRepo.preferences,
        ) { wtb, altPrefs, userPrefs ->
            Triple(wtb, altPrefs, userPrefs)
        },
    ) { g1, g2, g3, g4 ->
        val (dayEntities, eventEntities, projEntity, projectEntities, milestoneEntities) = g1
        val (taskEntities, ledgerEntities, shelfEntities, groupEntities, memberEntities) = g2
        val (scheduleEntities, activeFocus, sliceEntities, outcomeEntities, feedbackEntities) = g3
        val (wtbEntities, altPrefEntities, userPrefs) = g4

        val domainDays = dayEntities.map { it.toDomain() }
        val domainEvents = eventEntities.map { it.toDomain() }
        val projection = projEntity?.toDomain() ?: StreakProjection(graceEnabled = userPrefs.graceEnabled)
        val today = domainDays.lastOrNull()
        val strip = if (today != null) {
            StreakCalculator.buildSevenDayStrip(domainDays, today)
        } else {
            emptyList()
        }

        val reversedIds = domainEvents.filter { it.isReversal }.mapNotNull { it.reversedByEventId }.toSet()
        val activeQualifying = domainEvents.filter { !it.isReversal && it.qualifying && it.eventId !in reversedIds }
        val todayEvents = if (today != null) {
            activeQualifying.filter { it.earningDaySequenceId == today.sequenceId }
        } else {
            emptyList()
        }

        val projects = projectEntities.map { it.toDomain() }
        val milestones = milestoneEntities.map { it.toDomain() }
        val tasks = taskEntities.map { it.toDomain() }
        val activeProjectIds = projects.filter { it.status == ProjectStatus.ACTIVE }.map { it.id }.toSet()
        val nextTask = tasks
            .filter { !it.completed && it.projectId in activeProjectIds }
            .sortedWith(compareBy<ProjectTask> { it.estimatedMinutes }.thenBy { it.orderIndex })
            .firstOrNull()

        val ledger = ledgerEntities.map { it.toDomain() }
        val todayIso = today?.localDateIso ?: dayPolicy.localDateFor(wallClock.now(), ZoneId.of(userPrefs.homeZonePolicy.activeZoneId)).toString()
        val todayFocusSeconds = outcomeEntities
            .filter { it.kind == "FOCUS" && it.earningDateIso == todayIso }
            .sumOf { it.observedActiveSeconds }
        val entBalance = BenefitLedger.computeEntertainmentBalance(
            ledger, todayIso, todayFocusSeconds, userPrefs.toEarnedPolicy(),
        )

        val membersByGroup = memberEntities.groupBy { it.groupId }
        val appGroups = groupEntities.map { g ->
            AppGroup(
                id = g.id,
                name = g.name,
                packageNames = membersByGroup[g.id]?.map { it.packageName }?.toSet() ?: emptySet(),
                breakDurationSeconds = g.breakDurationSeconds,
                dailyBudgetSeconds = g.dailyBudgetSeconds,
                departureGraceSeconds = g.departureGraceSeconds,
                launchPromptStyle = runCatching { LaunchPromptStyle.valueOf(g.launchPromptStyle) }.getOrDefault(LaunchPromptStyle.LIGHT),
                launchPromptSeconds = g.launchPromptSeconds,
                extensionDurationSeconds = g.extensionDurationSeconds,
                maxExtensionsPerBreak = g.maxExtensionsPerBreak,
                enabled = g.enabled,
            )
        }

        val schedules = scheduleEntities.map { s ->
            ProtectionSchedule(
                id = s.id,
                label = s.label,
                groupIds = s.groupIdsCsv.split(',').filter { it.isNotBlank() }.toSet(),
                startHour = s.startHour,
                startMinute = s.startMinute,
                endHour = s.endHour,
                endMinute = s.endMinute,
                daysOfWeek = s.daysOfWeekCsv.split(',').mapNotNull { it.toIntOrNull() }.toSet(),
                enabled = s.enabled,
                hardBlockDuringSchedule = s.hardBlockDuringSchedule,
            )
        }

        val altPrefs = AlternativePreferenceState(
            pinnedIds = altPrefEntities.filter { it.pinned }.map { it.alternativeId }.toSet(),
            excludedIds = altPrefEntities.filter { it.excluded }.map { it.alternativeId }.toSet(),
            recentShownIds = altPrefEntities.filter { it.lastShownUtcMs != null }
                .sortedBy { it.lastShownUtcMs }.map { it.alternativeId },
            helpfulCounts = altPrefEntities.associate { it.alternativeId to it.helpfulCount },
            dislikeCounts = altPrefEntities.associate { it.alternativeId to it.dislikeCount },
            impressions = altPrefEntities.associate { it.alternativeId to it.impressionCount },
        )

        val yesterdaySeq = today?.sequenceId?.minus(1)
        val graceUsedYesterday = yesterdaySeq != null &&
            projection.lastGraceUsedSequenceId == yesterdaySeq
        val returningAfterGap = projection.totalActiveDays > 0 && projection.currentStreak == 0 && todayEvents.isEmpty()
        val graceNoticePending = projection.lastGraceUsedSequenceId?.takeIf { it > userPrefs.graceInfoShownForSeq }
        val milestonePending = projection.currentStreak.takeIf {
            todayEvents.isNotEmpty() && it in StreakCalculator.MILESTONE_DAYS && it > userPrefs.milestoneAckDay
        }

        MomentumDashboardData(
            projection = projection,
            today = today,
            sevenDayStrip = strip,
            earnedToday = todayEvents.isNotEmpty(),
            todayCompletions = todayEvents,
            projects = projects,
            milestones = milestones,
            tasks = tasks,
            nextTask = nextTask,
            totalXp = BenefitLedger.totalXp(ledger),
            skills = BenefitLedger.computeSkillProgress(ledger),
            rewardShelf = shelfEntities.map { it.toDomain() },
            entertainmentBalance = entBalance,
            appGroups = appGroups,
            schedules = schedules,
            activeFocus = activeFocus,
            recentSlices = sliceEntities.map { it.toDomain() },
            sessionOutcomes = outcomeEntities,
            feedbackRecords = feedbackEntities,
            watchToBuildItems = wtbEntities,
            alternativePrefs = altPrefs,
            returningAfterGap = returningAfterGap,
            graceUsedYesterday = graceUsedYesterday,
            graceNoticePendingSeq = graceNoticePending,
            milestonePendingDay = milestonePending,
        )
    }

    /**
     * Reconciles closed days, pending zone changes, midnight earned-time expirations,
     * and 24-hour raw slice retention policy.
     */
    suspend fun reconcileNow(): StreakProjection = reconcileMutex.withLock {
        val prefs = prefsRepo.current()
        val now = wallClock.now()
        var updatedZonePolicy = prefs.homeZonePolicy
        val proj = db.withTransaction {
            val latest = dao.getLatestDay()?.toDomain()
            val allEvents = dao.getAllEvents().map { it.toDomain() }
            val existingProj = dao.getStreakProjection()?.toDomain() ?: StreakProjection(graceEnabled = prefs.graceEnabled)

            val days = if (latest == null) {
                val activeZone = ZoneId.of(prefs.homeZonePolicy.activeZoneId)
                val firstDay = dayPolicy.createDay(1L, dayPolicy.localDateFor(now, activeZone), activeZone)
                dao.upsertDay(firstDay.toEntity())
                listOf(firstDay)
            } else {
                val timeline = dayPolicy.advanceTimeline(latest, now, prefs.homeZonePolicy)
                updatedZonePolicy = timeline.policy
                val existingDays = dao.getAllDays().map { it.toDomain() }.dropLast(1)
                existingDays + timeline.closedAndCurrentDays
            }

            val currentDay = days.last()
            val derivation = StreakCalculator.derive(
                orderedDays = days,
                events = allEvents,
                currentSequenceId = currentDay.sequenceId,
                graceEnabled = prefs.graceEnabled,
                previousProjection = existingProj,
            )
            dao.upsertDays(derivation.derivedDays.map { it.toEntity() })
            dao.upsertStreakProjection(derivation.projection.toEntity())

            // Expire unused earned entertainment balances past midnight
            val ledger = dao.getLedgerEntries().map { it.toDomain() }
            val expirations = BenefitLedger.planMidnightExpirations(
                ledger, prefs.toEarnedPolicy(), currentDay.localDateIso, now.toEpochMilli(),
            )
            expirations.forEach { dao.insertLedgerEntryIgnore(it.toEntity()) }

            // Enforce 24-hour raw slice retention unless user opted in (Section 14)
            if (!prefs.retainRawSlicesOver24h) {
                dao.deleteOldUsageSlices(now.toEpochMilli() - 24L * 3600_000L)
            }
            derivation.projection
        }

        if (updatedZonePolicy != prefs.homeZonePolicy) {
            prefsRepo.setHomeZonePolicy(updatedZonePolicy)
        }
        onPostCommitRefresh(isEarnedTodaySync(), null)
        proj
    }

    /**
     * Core atomic completion use case (Section 05 & A04-A06).
     * Reconciles closed days, inserts the event idempotently, saves artifact/task update,
     * derives streak & grace, awards idempotent XP & optional earned entertainment,
     * updates milestone/project completions, and records outbox entry in ONE Room transaction.
     */
    suspend fun completeAction(
        occurrenceId: String,
        category: ActivityCategory,
        summary: String,
        taskId: String? = null,
        projectId: String? = null,
        outputContent: String = "",
        activeSeconds: Int = 0,
        explicitConcreteConfirmation: Boolean = false,
        skillTag: String? = null,
        sharedActivityId: String? = null,
        isPrivateOffline: Boolean = false,
    ): CompletionOutcome {
        val prefs = prefsRepo.current()
        val now = wallClock.now()

        val outcome = db.withTransaction {
            // Check duplicate occurrence ID inside transaction (database-backed idempotency!)
            val existing = dao.getEventByOccurrence(occurrenceId)
            val prevProj = dao.getStreakProjection()?.toDomain() ?: StreakProjection(graceEnabled = prefs.graceEnabled)
            if (existing != null) {
                return@withTransaction CompletionOutcome(
                    eventId = existing.eventId,
                    wasDuplicate = true,
                    isFirstWinToday = false,
                    streakBefore = prevProj.currentStreak,
                    streakAfter = prevProj.currentStreak,
                    earnedTodayCount = prevProj.totalActiveDays,
                    milestoneReached = null,
                    xpAwarded = 0,
                    savedSummary = existing.summary,
                )
            }

            // Reconcile timeline up to completion instant
            val latest = dao.getLatestDay()?.toDomain()
            var clockWarn = false
            val allDays = if (latest == null) {
                val activeZone = ZoneId.of(prefs.homeZonePolicy.activeZoneId)
                val first = dayPolicy.createDay(1L, dayPolicy.localDateFor(now, activeZone), activeZone)
                listOf(first)
            } else {
                val timeline = dayPolicy.assignCompletionDay(now, latest, prefs.homeZonePolicy)
                clockWarn = timeline.clockMovedBackwardWarning
                dao.getAllDays().map { it.toDomain() }.dropLast(1) + timeline.closedAndCurrentDays
            }
            val currentDay = allDays.last()

            val hasOutput = outputContent.trim().isNotEmpty()
            val qualifying = StreakCalculator.isQualifying(
                category = category,
                activeSeconds = activeSeconds,
                hasNonEmptyOutput = hasOutput,
                explicitConcreteConfirmation = explicitConcreteConfirmation,
            )

            val prevEvents = dao.getAllEvents().map { it.toDomain() }
            val reversedIds = prevEvents.filter { it.isReversal }.mapNotNull { it.reversedByEventId }.toSet()
            val alreadyEarnedToday = prevEvents.any {
                !it.isReversal && it.qualifying && it.eventId !in reversedIds && it.earningDaySequenceId == currentDay.sequenceId
            }

            val eventId = "evt-$occurrenceId"
            val newEvent = ActivityEvent(
                eventId = eventId,
                sourceOccurrenceId = occurrenceId,
                category = category,
                qualifying = qualifying,
                completedAtUtcEpochMs = now.toEpochMilli(),
                earningDaySequenceId = currentDay.sequenceId,
                localDateIso = currentDay.localDateIso,
                zoneId = currentDay.zoneId,
                activeSeconds = activeSeconds,
                summary = summary.trim().take(200),
            )
            val insertedRow = dao.insertEventIgnore(newEvent.toEntity())
            if (insertedRow == -1L) {
                return@withTransaction CompletionOutcome(
                    eventId = eventId,
                    wasDuplicate = true,
                    isFirstWinToday = false,
                    streakBefore = prevProj.currentStreak,
                    streakAfter = prevProj.currentStreak,
                    earnedTodayCount = prevProj.totalActiveDays,
                    milestoneReached = null,
                    xpAwarded = 0,
                    savedSummary = newEvent.summary,
                    clockWarning = clockWarn,
                )
            }

            // Persist occurrence/artifact and update linked task/milestone/project
            val resolvedTask = taskId?.let { dao.getTaskById(it) }
            val effectiveProjectId = projectId ?: resolvedTask?.projectId
            val resolvedProject = effectiveProjectId?.let { dao.getProjectById(it) }
            val resolvedSkillTag = skillTag ?: resolvedProject?.interestTag ?: "General"

            if (hasOutput || isPrivateOffline || resolvedTask != null) {
                dao.insertOccurrenceIgnore(
                    TaskOccurrenceEntity(
                        occurrenceId = occurrenceId,
                        taskId = taskId,
                        projectId = effectiveProjectId,
                        titleSnapshot = resolvedTask?.title ?: summary.take(80),
                        outputContent = if (isPrivateOffline && !hasOutput) "Completed privately offline" else outputContent.trim().take(1000),
                        nextStepSnapshot = resolvedTask?.nextStepHint ?: "",
                        earningDaySequenceId = currentDay.sequenceId,
                        completedAtUtcMs = now.toEpochMilli(),
                        isPrivateOffline = isPrivateOffline,
                    ),
                )
            }

            var xpAdded = 0
            val ledger = dao.getLedgerEntries().map { it.toDomain() }.toMutableList()
            val activityId = sharedActivityId ?: taskId ?: occurrenceId

            // Derive activity XP (highest rate wins per shared activityId!)
            val xpType = when (category) {
                ActivityCategory.RECOVERY_ACTIVITY -> XpActivityType.REST_CHECK_IN
                ActivityCategory.FOCUS_INTERVAL -> if (activeSeconds >= 900) XpActivityType.FOCUS_15_MIN else XpActivityType.SMALL_TASK
                ActivityCategory.APPLIED_LEARNING -> XpActivityType.STRUCTURED_PRACTICE
                ActivityCategory.TASK_OUTPUT, ActivityCategory.OFFLINE_CONFIRMATION -> XpActivityType.SMALL_TASK
            }
            if (qualifying) {
                val xpEntries = BenefitLedger.planActivityXpAward(
                    existingEntries = ledger,
                    activityId = activityId,
                    sourceKey = "act-$occurrenceId",
                    type = xpType,
                    earningDateIso = currentDay.localDateIso,
                    nowUtcMs = now.toEpochMilli(),
                    skillTag = resolvedSkillTag,
                    reasonLabel = xpType.label,
                )
                xpEntries.forEach {
                    if (dao.insertLedgerEntryIgnore(it.toEntity()) != -1L) {
                        ledger += it
                        xpAdded += it.amount
                    }
                }
            }

            if (resolvedTask != null && !resolvedTask.completed && qualifying) {
                dao.upsertTask(
                    resolvedTask.copy(
                        completed = true,
                        completedOutput = if (isPrivateOffline && !hasOutput) "Completed privately" else outputContent.trim().take(1000),
                        completedAtUtcMs = now.toEpochMilli(),
                    ),
                )
                resolvedProject?.let { p ->
                    dao.upsertProject(
                        p.copy(
                            lastContextSummary = "Last time you finished “${resolvedTask.title}”" +
                                (if (hasOutput && !isPrivateOffline) ": ${outputContent.trim().take(60)}" else "."),
                        ),
                    )
                }

                // Check milestone completion
                val milestoneTasks = dao.getAllTasks().filter { it.milestoneId == resolvedTask.milestoneId }
                if (milestoneTasks.isNotEmpty() && milestoneTasks.all { it.completed }) {
                    val m = dao.getMilestones(resolvedTask.projectId).firstOrNull { it.id == resolvedTask.milestoneId }
                    if (m != null && !m.completed) {
                        dao.upsertMilestone(m.copy(completed = true, completedAtUtcMs = now.toEpochMilli()))
                        BenefitLedger.planOneTimeBonus(
                            ledger, m.id, XpActivityType.MILESTONE, currentDay.localDateIso,
                            now.toEpochMilli(), resolvedSkillTag, "Milestone: ${m.title}",
                        )?.let {
                            if (dao.insertLedgerEntryIgnore(it.toEntity()) != -1L) {
                                ledger += it
                                xpAdded += it.amount
                            }
                        }
                    }
                }

                // Check project completion
                val projectTasks = dao.getAllTasks().filter { it.projectId == resolvedTask.projectId }
                if (resolvedProject != null && projectTasks.isNotEmpty() && projectTasks.all { it.completed } && resolvedProject.status == ProjectStatus.ACTIVE.name) {
                    dao.upsertProject(
                        resolvedProject.copy(
                            status = ProjectStatus.COMPLETED.name,
                            completedAtUtcMs = now.toEpochMilli(),
                        ),
                    )
                    BenefitLedger.planOneTimeBonus(
                        ledger, resolvedProject.id, XpActivityType.PROJECT_COMPLETE, currentDay.localDateIso,
                        now.toEpochMilli(), resolvedSkillTag, "Project finished: ${resolvedProject.title}",
                    )?.let {
                        if (dao.insertLedgerEntryIgnore(it.toEntity()) != -1L) {
                            ledger += it
                            xpAdded += it.amount
                        }
                    }
                }
            }

            // Recompute streak projection deterministically
            val allEventsAfter = prevEvents + newEvent
            val derivation = StreakCalculator.derive(
                orderedDays = allDays,
                events = allEventsAfter,
                currentSequenceId = currentDay.sequenceId,
                graceEnabled = prefs.graceEnabled,
                previousProjection = prevProj,
            )
            dao.upsertDays(derivation.derivedDays.map { it.toEntity() })
            dao.upsertStreakProjection(derivation.projection.toEntity())

            // Update reward shelf progress counters
            if (qualifying) {
                updateRewardShelfCounts(category, resolvedTask != null)
            }

            // Record post-commit outbox entry
            dao.insertOutboxIgnore(
                EffectOutboxEntity(
                    effectKey = "refresh-$eventId",
                    kind = "WIDGET_AND_REMINDER_REFRESH",
                    payload = eventId,
                    createdAtUtcMs = now.toEpochMilli(),
                ),
            )

            CompletionOutcome(
                eventId = eventId,
                wasDuplicate = false,
                isFirstWinToday = qualifying && !alreadyEarnedToday,
                streakBefore = prevProj.currentStreak,
                streakAfter = derivation.projection.currentStreak,
                earnedTodayCount = derivation.projection.totalActiveDays,
                milestoneReached = derivation.milestoneReached,
                xpAwarded = xpAdded.coerceAtLeast(0),
                savedSummary = newEvent.summary,
                clockWarning = clockWarn,
            )
        }

        // Best-effort post-commit side effects never roll back committed progress
        if (!outcome.wasDuplicate) {
            runCatching { onPostCommitRefresh(isEarnedTodaySync(), outcome.eventId) }
        }
        return outcome
    }

    private suspend fun updateRewardShelfCounts(category: ActivityCategory, completedTask: Boolean) {
        val items = dao.getRewardShelf()
        val occurrencesCount = dao.getOccurrences().size
        val milestonesDone = dao.getProjects().sumOf { p ->
            dao.getMilestones(p.id).count { it.completed }
        }
        val projectsDone = dao.getProjects().count { it.status == ProjectStatus.COMPLETED.name }
        for (item in items) {
            if (item.status == RewardShelfStatus.ENJOYED.name) continue
            val count = when (runCatching { RewardTargetType.valueOf(item.targetType) }.getOrNull()) {
                RewardTargetType.MILESTONES -> milestonesDone
                RewardTargetType.PROJECTS -> projectsDone
                else -> occurrencesCount
            }
            val nextStatus = if (count >= item.targetCount) RewardShelfStatus.AVAILABLE.name else RewardShelfStatus.IN_PROGRESS.name
            if (count != item.currentCount || nextStatus != item.status) {
                dao.upsertRewardShelfItem(item.copy(currentCount = count, status = nextStatus))
            }
        }
    }

    /**
     * Reverses an event deterministically without deleting history (Section 05).
     */
    suspend fun undoEvent(eventId: String) {
        val prefs = prefsRepo.current()
        val now = wallClock.now()
        db.withTransaction {
            val all = dao.getAllEvents().map { it.toDomain() }
            val target = all.firstOrNull { it.eventId == eventId && !it.isReversal } ?: return@withTransaction
            val revId = "rev-$eventId"
            val revEvent = ActivityEvent(
                eventId = revId,
                sourceOccurrenceId = "rev-occ-$eventId",
                category = target.category,
                qualifying = false,
                completedAtUtcEpochMs = now.toEpochMilli(),
                earningDaySequenceId = target.earningDaySequenceId,
                localDateIso = target.localDateIso,
                zoneId = target.zoneId,
                summary = "Undid: ${target.summary}",
                reversedByEventId = eventId,
                isReversal = true,
            )
            dao.insertEventIgnore(revEvent.toEntity())
            val days = dao.getAllDays().map { it.toDomain() }
            val currentDay = days.lastOrNull() ?: return@withTransaction
            val prevProj = dao.getStreakProjection()?.toDomain() ?: StreakProjection(graceEnabled = prefs.graceEnabled)
            val derivation = StreakCalculator.derive(
                orderedDays = days,
                events = all + revEvent,
                currentSequenceId = currentDay.sequenceId,
                graceEnabled = prefs.graceEnabled,
                previousProjection = prevProj.copy(bestStreak = 0), // Recompute cleanly
            )
            dao.upsertDays(derivation.derivedDays.map { it.toEntity() })
            dao.upsertStreakProjection(derivation.projection.toEntity())
        }
        runCatching { onPostCommitRefresh(isEarnedTodaySync(), null) }
    }

    suspend fun recordFocusSessionAndMaybeComplete(
        sessionId: String,
        label: String,
        plannedSeconds: Int,
        activeSeconds: Int,
        projectId: String?,
        taskId: String?,
        note: String,
    ): CompletionOutcome {
        val prefs = prefsRepo.current()
        val now = wallClock.now()
        val zone = ZoneId.of(prefs.homeZonePolicy.activeZoneId)
        val dateIso = dayPolicy.localDateFor(now, zone).toString()

        db.withTransaction {
            dao.upsertSessionOutcome(
                SessionOutcomeEntity(
                    sessionId = sessionId,
                    kind = "FOCUS",
                    groupId = null,
                    projectId = projectId,
                    taskId = taskId,
                    plannedSeconds = plannedSeconds,
                    observedActiveSeconds = activeSeconds,
                    endingKnown = true,
                    earningDateIso = dateIso,
                    startedAtUtcMs = now.toEpochMilli() - activeSeconds * 1000L,
                    endedAtUtcMs = now.toEpochMilli(),
                    note = note.take(400),
                ),
            )
            dao.clearActiveFocus()

            // Accrue earned entertainment if opted in (integer seconds, capped at daily limit)
            if (prefs.earnedEntertainmentEnabled && activeSeconds >= 60) {
                val totalFocusToday = dao.getFocusSecondsForDate(dateIso)
                val ledger = dao.getLedgerEntries().map { it.toDomain() }
                BenefitLedger.planEntertainmentAccrual(
                    existingEntries = ledger,
                    policy = prefs.toEarnedPolicy(),
                    earningDateIso = dateIso,
                    totalActiveQualifyingFocusSecondsToday = totalFocusToday,
                    nowUtcMs = now.toEpochMilli(),
                    sourceKey = "focus-acc-$sessionId",
                )?.let { dao.insertLedgerEntryIgnore(it.toEntity()) }
            }
        }

        val effectiveSummary = if (note.isNotBlank()) note else "Focus: $label"
        return completeAction(
            occurrenceId = "focus-$sessionId",
            category = ActivityCategory.FOCUS_INTERVAL,
            summary = effectiveSummary,
            taskId = taskId,
            projectId = projectId,
            outputContent = note,
            activeSeconds = activeSeconds,
            explicitConcreteConfirmation = activeSeconds >= StreakCalculator.MIN_TIMED_SECONDS,
            sharedActivityId = taskId ?: sessionId,
        )
    }

    suspend fun saveActiveFocusSnapshot(snapshot: ActiveFocusSnapshotEntity) {
        dao.upsertActiveFocus(snapshot)
    }

    suspend fun clearActiveFocusSnapshot() {
        dao.clearActiveFocus()
    }

    suspend fun savePartialFocusAndClear(
        sessionId: String,
        label: String,
        plannedSeconds: Int,
        activeSeconds: Int,
        projectId: String?,
        taskId: String?,
    ) {
        val prefs = prefsRepo.current()
        val now = wallClock.now()
        val zone = ZoneId.of(prefs.homeZonePolicy.activeZoneId)
        val dateIso = dayPolicy.localDateFor(now, zone).toString()
        db.withTransaction {
            if (activeSeconds >= 10) {
                dao.upsertSessionOutcome(
                    SessionOutcomeEntity(
                        sessionId = sessionId,
                        kind = "FOCUS",
                        groupId = null,
                        projectId = projectId,
                        taskId = taskId,
                        plannedSeconds = plannedSeconds,
                        observedActiveSeconds = activeSeconds,
                        endingKnown = false, // Stopped early — never pretend cancelled timer finished
                        earningDateIso = dateIso,
                        startedAtUtcMs = now.toEpochMilli() - activeSeconds * 1000L,
                        endedAtUtcMs = now.toEpochMilli(),
                        note = "Partial session ($label)",
                    ),
                )
            }
            dao.clearActiveFocus()
        }
    }

    // Projects CRUD
    suspend fun createProjectFromPath(path: StarterProjectPath, customTitle: String? = null): String {
        val now = wallClock.now().toEpochMilli()
        val existingCount = dao.getProjects().size
        val projectId = "proj-${UUID.randomUUID().toString().take(8)}"
        val title = customTitle?.trim()?.takeIf { it.isNotBlank() } ?: path.projectTitle
        db.withTransaction {
            dao.upsertProject(
                ProjectEntity(
                    id = projectId,
                    title = title,
                    desiredOutcome = path.desiredOutcome,
                    interestTag = path.interestTag,
                    orderIndex = existingCount,
                    status = ProjectStatus.ACTIVE.name,
                    createdAtUtcMs = now,
                ),
            )
            val mEntities = mutableListOf<MilestoneEntity>()
            val tEntities = mutableListOf<TaskEntity>()
            path.milestones.forEachIndexed { mIdx, mt ->
                val mid = "ms-${projectId}-$mIdx"
                mEntities += MilestoneEntity(
                    id = mid,
                    projectId = projectId,
                    title = mt.title,
                    finishCondition = mt.finishCondition,
                    orderIndex = mIdx,
                )
                mt.tasks.forEachIndexed { tIdx, tt ->
                    tEntities += TaskEntity(
                        id = "task-${projectId}-${mIdx}-$tIdx",
                        projectId = projectId,
                        milestoneId = mid,
                        title = tt.title,
                        actionVerb = tt.action,
                        estimatedMinutes = tt.minutes,
                        energy = tt.energy.name,
                        context = tt.context.name,
                        expectedOutput = tt.output,
                        smallerAlternative = tt.smallerOption,
                        nextStepHint = tt.nextStep,
                        orderIndex = tIdx,
                    )
                }
            }
            dao.upsertMilestones(mEntities)
            dao.upsertTasks(tEntities)
        }
        runCatching { onPostCommitRefresh(isEarnedTodaySync(), null) }
        return projectId
    }

    suspend fun addCustomTask(
        projectId: String,
        title: String,
        minutes: Int,
        energy: EnergyBand,
        context: TaskContext,
        expectedOutput: String,
    ) {
        val milestones = dao.getMilestones(projectId)
        val msId = milestones.firstOrNull { !it.completed }?.id ?: milestones.firstOrNull()?.id ?: run {
            val newMid = "ms-$projectId-custom"
            dao.upsertMilestone(MilestoneEntity(newMid, projectId, "Steps", "Tasks finished", 0))
            newMid
        }
        val count = dao.getAllTasks().count { it.projectId == projectId }
        dao.upsertTask(
            TaskEntity(
                id = "task-${UUID.randomUUID().toString().take(8)}",
                projectId = projectId,
                milestoneId = msId,
                title = title.trim().take(120),
                actionVerb = title.trim().take(240),
                estimatedMinutes = minutes,
                energy = energy.name,
                context = context.name,
                expectedOutput = expectedOutput.ifBlank { "Short note or confirmation" },
                smallerAlternative = "Spend 2 minutes writing the first step.",
                nextStepHint = "Review and keep going when ready.",
                orderIndex = count,
            ),
        )
    }

    suspend fun setProjectStatus(projectId: String, status: ProjectStatus) {
        val existing = dao.getProjectById(projectId) ?: return
        val now = wallClock.now().toEpochMilli()
        dao.upsertProject(
            existing.copy(
                status = status.name,
                archivedAtUtcMs = if (status == ProjectStatus.ARCHIVED) now else null,
                completedAtUtcMs = if (status == ProjectStatus.COMPLETED) now else existing.completedAtUtcMs,
            ),
        )
    }

    suspend fun updateProjectNotes(projectId: String, notes: String, linkedResource: String) {
        val existing = dao.getProjectById(projectId) ?: return
        dao.upsertProject(existing.copy(notes = notes.take(2000), linkedResource = linkedResource.take(500)))
    }

    suspend fun moveProjectOrder(projectId: String, moveUp: Boolean) {
        val list = dao.getProjects().sortedBy { it.orderIndex }.toMutableList()
        val idx = list.indexOfFirst { it.id == projectId }
        if (idx < 0) return
        val target = if (moveUp) idx - 1 else idx + 1
        if (target !in list.indices) return
        val tmp = list[idx]
        list[idx] = list[target]
        list[target] = tmp
        db.withTransaction {
            list.forEachIndexed { i, p -> dao.upsertProject(p.copy(orderIndex = i)) }
        }
    }

    suspend fun deleteProject(projectId: String) {
        dao.deleteProject(projectId)
    }

    // App Groups & Protection
    suspend fun saveAppGroup(group: AppGroup, packageLabels: Map<String, String>) {
        db.withTransaction {
            dao.upsertAppGroup(
                AppGroupEntity(
                    id = group.id,
                    name = group.name.trim().take(48),
                    breakDurationSeconds = group.breakDurationSeconds.coerceIn(60, 7200),
                    dailyBudgetSeconds = group.dailyBudgetSeconds?.coerceIn(60, 14400),
                    departureGraceSeconds = group.departureGraceSeconds.coerceIn(15, 300),
                    launchPromptStyle = group.launchPromptStyle.name,
                    launchPromptSeconds = group.launchPromptSeconds.coerceIn(3, 10),
                    extensionDurationSeconds = group.extensionDurationSeconds.coerceIn(60, 600),
                    maxExtensionsPerBreak = group.maxExtensionsPerBreak.coerceIn(0, 3),
                    enabled = group.enabled,
                ),
            )
            // Enforce v1 invariant: remove old members of this group and re-insert (moves overlap cleanly)
            val currentMembers = dao.getAppGroupMembers().filter { it.groupId == group.id }
            currentMembers.filter { it.packageName !in group.packageNames }.forEach {
                dao.removeAppGroupMember(it.packageName)
            }
            group.packageNames.forEach { pkg ->
                dao.upsertAppGroupMember(
                    AppGroupMemberEntity(
                        packageName = pkg,
                        groupId = group.id,
                        displayName = packageLabels[pkg] ?: pkg,
                    ),
                )
            }
        }
    }

    suspend fun deleteAppGroup(groupId: String) {
        dao.deleteAppGroup(groupId)
    }

    suspend fun saveSchedule(schedule: ProtectionSchedule) {
        dao.upsertSchedule(
            ProtectionScheduleEntity(
                id = schedule.id,
                label = schedule.label.trim().take(48),
                groupIdsCsv = schedule.groupIds.joinToString(","),
                startHour = schedule.startHour.coerceIn(0, 23),
                startMinute = schedule.startMinute.coerceIn(0, 59),
                endHour = schedule.endHour.coerceIn(0, 23),
                endMinute = schedule.endMinute.coerceIn(0, 59),
                daysOfWeekCsv = schedule.daysOfWeek.joinToString(","),
                enabled = schedule.enabled,
                hardBlockDuringSchedule = schedule.hardBlockDuringSchedule,
            ),
        )
    }

    suspend fun deleteSchedule(id: String) = dao.deleteSchedule(id)

    suspend fun persistUsageSlices(slices: List<UsageSlice>) {
        slices.forEach { dao.insertUsageSliceIgnore(it.toEntity()) }
    }

    suspend fun recordSessionOutcome(entity: SessionOutcomeEntity) {
        dao.upsertSessionOutcome(entity)
    }

    // Alternatives & Feedback
    suspend fun toggleAlternativePinned(altId: String) {
        val current = dao.getAlternativePrefs().firstOrNull { it.alternativeId == altId }
            ?: AlternativePrefEntity(altId)
        dao.upsertAlternativePref(current.copy(pinned = !current.pinned))
    }

    suspend fun toggleAlternativeExcluded(altId: String) {
        val current = dao.getAlternativePrefs().firstOrNull { it.alternativeId == altId }
            ?: AlternativePrefEntity(altId)
        dao.upsertAlternativePref(current.copy(excluded = !current.excluded, pinned = if (!current.excluded) false else current.pinned))
    }

    suspend fun recordAlternativeFeedback(alt: AlternativeActivity, vote: FeedbackVote) {
        val now = wallClock.now().toEpochMilli()
        db.withTransaction {
            dao.insertFeedbackIgnore(
                AlternativeFeedbackEntity(
                    id = "fb-${UUID.randomUUID().toString().take(8)}",
                    alternativeId = alt.id,
                    alternativeTitle = alt.title,
                    vote = vote.name,
                    recordedAtUtcMs = now,
                ),
            )
            val current = dao.getAlternativePrefs().firstOrNull { it.alternativeId == alt.id }
                ?: AlternativePrefEntity(alt.id)
            dao.upsertAlternativePref(
                current.copy(
                    helpfulCount = current.helpfulCount + if (vote == FeedbackVote.YES) 1 else 0,
                    dislikeCount = current.dislikeCount + if (vote == FeedbackVote.NO) 1 else 0,
                    impressionCount = current.impressionCount + 1,
                    lastShownUtcMs = now,
                ),
            )
        }
    }

    suspend fun resetSuggestions() {
        db.withTransaction {
            dao.clearAlternativePrefs()
            dao.clearFeedback()
        }
    }

    // Reward Shelf & Earned Entertainment Passes
    suspend fun saveRewardShelfItem(title: String, targetCount: Int, targetType: RewardTargetType) {
        dao.upsertRewardShelfItem(
            RewardShelfEntity(
                id = "rew-${UUID.randomUUID().toString().take(8)}",
                title = title.trim().take(80),
                targetCount = targetCount.coerceIn(1, 100),
                targetType = targetType.name,
            ),
        )
    }

    suspend fun markRewardEnjoyed(id: String) {
        val item = dao.getRewardShelf().firstOrNull { it.id == id } ?: return
        dao.upsertRewardShelfItem(
            item.copy(status = RewardShelfStatus.ENJOYED.name, enjoyedAtUtcEpochMs = wallClock.now().toEpochMilli()),
        )
    }

    suspend fun deleteRewardShelfItem(id: String) = dao.deleteRewardShelfItem(id)

    suspend fun reserveEntertainmentPass(requestedMinutes: Int): Result<String> {
        val prefs = prefsRepo.current()
        val now = wallClock.now()
        val zone = ZoneId.of(prefs.homeZonePolicy.activeZoneId)
        val dateIso = dayPolicy.localDateFor(now, zone).toString()
        val resId = "pass-${UUID.randomUUID().toString().take(8)}"

        return db.withTransaction {
            val ledger = dao.getLedgerEntries().map { it.toDomain() }
            val focusSec = dao.getFocusSecondsForDate(dateIso)
            val planned = BenefitLedger.planReserve(
                existingEntries = ledger,
                policy = prefs.toEarnedPolicy(),
                dateIso = dateIso,
                reservationId = resId,
                requestedSeconds = requestedMinutes * 60,
                totalFocusSecondsToday = focusSec,
                nowUtcMs = now.toEpochMilli(),
            )
            planned.map { entry ->
                dao.insertLedgerEntryIgnore(entry.toEntity())
                resId
            }
        }
    }

    suspend fun settleEntertainmentPass(reservationId: String, spentSeconds: Int) {
        val prefs = prefsRepo.current()
        val now = wallClock.now()
        val zone = ZoneId.of(prefs.homeZonePolicy.activeZoneId)
        val dateIso = dayPolicy.localDateFor(now, zone).toString()
        db.withTransaction {
            val ledger = dao.getLedgerEntries().map { it.toDomain() }
            BenefitLedger.planSettleReservation(
                existingEntries = ledger,
                reservationId = reservationId,
                verifiedSpentSeconds = spentSeconds,
                dateIso = dateIso,
                nowUtcMs = now.toEpochMilli(),
            ).forEach { dao.insertLedgerEntryIgnore(it.toEntity()) }
        }
    }

    // Watch-to-Build
    suspend fun saveWatchToBuild(draft: WatchToBuildDraft, chosenExperiment: String, learningMinutes: Int): String {
        val id = "wtb-${UUID.randomUUID().toString().take(8)}"
        dao.upsertWatchToBuild(
            WatchToBuildEntity(
                id = id,
                title = draft.title,
                sourceUrl = draft.sourceUrl,
                pastedNotes = draft.pastedNotes,
                chosenExperimentTitle = chosenExperiment,
                selfLabeledLearningMinutes = learningMinutes.coerceIn(0, 600),
                createdAtUtcMs = wallClock.now().toEpochMilli(),
            ),
        )
        return id
    }

    suspend fun completeWatchToBuildExperiment(id: String, output: String): CompletionOutcome {
        val item = dao.getWatchToBuild().firstOrNull { it.id == id }
        val cleanOutput = output.trim()
        if (item != null && cleanOutput.isNotEmpty()) {
            dao.upsertWatchToBuild(item.copy(completed = true, experimentOutput = cleanOutput.take(1000)))
        }
        return completeAction(
            occurrenceId = "wtb-$id",
            category = ActivityCategory.APPLIED_LEARNING,
            summary = "Applied: ${item?.chosenExperimentTitle ?: "Learning experiment"}",
            outputContent = cleanOutput,
            skillTag = "Applied Learning",
        )
    }

    suspend fun deleteWatchToBuild(id: String) = dao.deleteWatchToBuild(id)

    // Consents
    suspend fun recordConsent(capabilityKey: String, version: Int, accepted: Boolean) {
        dao.upsertConsent(
            ConsentRecordEntity(capabilityKey, version, accepted, wallClock.now().toEpochMilli()),
        )
    }

    suspend fun hasConsent(capabilityKey: String, requiredVersion: Int): Boolean {
        val c = dao.getConsent(capabilityKey) ?: return false
        return c.accepted && c.disclosureVersion >= requiredVersion
    }

    // Widget Snapshot Builder (single source of truth for Glance!)
    suspend fun buildWidgetSnapshot(appWidgetId: Int): WidgetSnapshot {
        val prefs = prefsRepo.current()
        val now = wallClock.now()
        val zone = ZoneId.of(prefs.homeZonePolicy.activeZoneId)
        val localNow = now.atZone(zone)
        val timeBand = TimeBands.bandFor(
            localNow.toLocalTime(),
            quietStart = LocalTime.of(prefs.quietStartHour, 0),
            quietEnd = LocalTime.of(prefs.quietEndHour, 0),
        )

        val config = dao.getWidgetConfig(appWidgetId)
        val visualStyle = config?.visualStyle?.let {
            runCatching { WidgetVisualStyle.valueOf(it) }.getOrNull()
        } ?: if (prefs.showMascot) WidgetVisualStyle.KITE_COMPANION else WidgetVisualStyle.NUMERIC_ONLY
        val privacyMode = config?.privacyMode?.let {
            runCatching { WidgetPrivacyMode.valueOf(it) }.getOrNull()
        } ?: WidgetPrivacyMode.STANDARD

        val days = dao.getAllDays().map { it.toDomain() }
        val today = days.lastOrNull()
        val events = dao.getAllEvents().map { it.toDomain() }
        val reversedIds = events.filter { it.isReversal }.mapNotNull { it.reversedByEventId }.toSet()
        val proj = dao.getStreakProjection()?.toDomain() ?: StreakProjection()
        val earnedToday = today != null && events.any {
            !it.isReversal && it.qualifying && it.eventId !in reversedIds && it.earningDaySequenceId == today.sequenceId
        }
        val strip = if (today != null) StreakCalculator.buildSevenDayStrip(days, today) else emptyList()

        val activeFocus = dao.getActiveFocus()
        val activeProjects = dao.getProjects().filter { it.status == ProjectStatus.ACTIVE.name }.map { it.id }.toSet()
        val tasks = dao.getAllTasks().map { it.toDomain() }
        val nextTask = tasks.filter { !it.completed && it.projectId in activeProjects }
            .sortedWith(compareBy<ProjectTask> { it.estimatedMinutes }.thenBy { it.orderIndex })
            .firstOrNull()
        val projectLabel = nextTask?.let { nt ->
            val pTasks = tasks.filter { it.projectId == nt.projectId }
            "${pTasks.count { it.completed }}/${pTasks.size} steps"
        }

        val yesterdaySeq = today?.sequenceId?.minus(1)
        val graceUsedYesterday = yesterdaySeq != null && proj.lastGraceUsedSequenceId == yesterdaySeq
        val milestoneJustReached = proj.currentStreak.takeIf {
            earnedToday && it in StreakCalculator.MILESTONE_DAYS && it > prefs.milestoneAckDay
        }

        return WidgetStateResolver.resolve(
            WidgetResolveInput(
                isLockedOrUnavailable = false,
                hasActiveSession = activeFocus != null,
                activeSessionLabel = activeFocus?.label,
                milestoneDayJustReached = milestoneJustReached,
                earnedToday = earnedToday,
                streakCount = if (prefs.showStreak) proj.currentStreak else 0,
                hasHistory = proj.hasHistory,
                returningAfterGap = proj.totalActiveDays > 0 && proj.currentStreak == 0 && !earnedToday,
                graceUsedYesterday = graceUsedYesterday,
                timeBand = timeBand,
                nextTaskTitle = nextTask?.title,
                nextTaskMinutes = nextTask?.estimatedMinutes,
                nextTaskId = nextTask?.id,
                projectProgressLabel = projectLabel,
                sevenDayStrip = strip,
                currentDateIso = today?.localDateIso ?: localNow.toLocalDate().toString(),
                updatedAtUtcMs = now.toEpochMilli(),
                revision = proj.revision,
                visualStyle = visualStyle,
                privacyMode = privacyMode,
            ),
        )
    }

    suspend fun saveWidgetConfig(appWidgetId: Int, style: WidgetVisualStyle, privacy: WidgetPrivacyMode) {
        dao.upsertWidgetConfig(
            WidgetConfigEntity(
                appWidgetId = appWidgetId,
                visualStyle = style.name,
                privacyMode = privacy.name,
            ),
        )
    }

    suspend fun deleteWidgetConfig(appWidgetId: Int) = dao.deleteWidgetConfig(appWidgetId)

    suspend fun clearBehaviorHistory() {
        db.withTransaction {
            dao.clearAllUsageSlices()
            dao.clearBreakOutcomes()
        }
    }

    suspend fun eraseAllLocalData() {
        db.clearAllTables()
        prefsRepo.clearAll()
    }

    suspend fun isEarnedTodaySync(): Boolean {
        val today = dao.getLatestDay() ?: return false
        val events = dao.getAllEvents()
        val reversedIds = events.filter { it.isReversal }.mapNotNull { it.reversedByEventId }.toSet()
        return events.any {
            !it.isReversal && it.qualifying && it.eventId !in reversedIds && it.earningDaySequenceId == today.sequenceId
        }
    }

    private data class Quint<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)
}
