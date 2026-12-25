package dev.momentum.daily.core.data.repo

import dev.momentum.daily.core.data.db.*
import dev.momentum.domain.metrics.FeedbackRecord
import dev.momentum.domain.metrics.SessionOutcomeRecord
import dev.momentum.domain.personalization.FeedbackVote
import dev.momentum.domain.planner.*
import dev.momentum.domain.rewards.*
import dev.momentum.domain.session.*
import dev.momentum.domain.streak.*

fun EarningDayEntity.toDomain() = EarningDay(
    sequenceId = sequenceId,
    localDateIso = localDateIso,
    zoneId = zoneId,
    startUtcEpochMs = startUtcEpochMs,
    endUtcEpochMs = endUtcEpochMs,
    status = runCatching { DayStatus.valueOf(status) }.getOrDefault(DayStatus.OPEN),
    isZoneMigrationBridge = isZoneMigrationBridge,
)

fun EarningDay.toEntity() = EarningDayEntity(
    sequenceId = sequenceId,
    localDateIso = localDateIso,
    zoneId = zoneId,
    startUtcEpochMs = startUtcEpochMs,
    endUtcEpochMs = endUtcEpochMs,
    status = status.name,
    isZoneMigrationBridge = isZoneMigrationBridge,
)

fun ActivityEventEntity.toDomain() = ActivityEvent(
    eventId = eventId,
    sourceOccurrenceId = sourceOccurrenceId,
    category = runCatching { ActivityCategory.valueOf(category) }.getOrDefault(ActivityCategory.TASK_OUTPUT),
    qualifying = qualifying,
    completedAtUtcEpochMs = completedAtUtcEpochMs,
    earningDaySequenceId = earningDaySequenceId,
    localDateIso = localDateIso,
    zoneId = zoneId,
    activeSeconds = activeSeconds,
    summary = summary,
    reversedByEventId = reversedByEventId,
    isReversal = isReversal,
)

fun ActivityEvent.toEntity() = ActivityEventEntity(
    eventId = eventId,
    sourceOccurrenceId = sourceOccurrenceId,
    category = category.name,
    qualifying = qualifying,
    completedAtUtcEpochMs = completedAtUtcEpochMs,
    earningDaySequenceId = earningDaySequenceId,
    localDateIso = localDateIso,
    zoneId = zoneId,
    activeSeconds = activeSeconds,
    summary = summary,
    reversedByEventId = reversedByEventId,
    isReversal = isReversal,
)

fun StreakProjectionEntity.toDomain() = StreakProjection(
    currentStreak = currentStreak,
    bestStreak = bestStreak,
    graceAvailable = graceAvailable,
    graceGrantedOnce = graceGrantedOnce,
    graceEnabled = graceEnabled,
    earnedDaysSinceGraceUse = earnedDaysSinceGraceUse,
    totalActiveDays = totalActiveDays,
    totalProtectedDays = totalProtectedDays,
    reconciledThroughSequenceId = reconciledThroughSequenceId,
    lastEarnedSequenceId = lastEarnedSequenceId,
    lastGraceUsedSequenceId = lastGraceUsedSequenceId,
    revision = revision,
)

fun StreakProjection.toEntity() = StreakProjectionEntity(
    id = 1,
    currentStreak = currentStreak,
    bestStreak = bestStreak,
    graceAvailable = graceAvailable,
    graceGrantedOnce = graceGrantedOnce,
    graceEnabled = graceEnabled,
    earnedDaysSinceGraceUse = earnedDaysSinceGraceUse,
    totalActiveDays = totalActiveDays,
    totalProtectedDays = totalProtectedDays,
    reconciledThroughSequenceId = reconciledThroughSequenceId,
    lastEarnedSequenceId = lastEarnedSequenceId,
    lastGraceUsedSequenceId = lastGraceUsedSequenceId,
    revision = revision,
)

fun ProjectEntity.toDomain() = Project(
    id = id,
    title = title,
    desiredOutcome = desiredOutcome,
    interestTag = interestTag,
    orderIndex = orderIndex,
    status = runCatching { ProjectStatus.valueOf(status) }.getOrDefault(ProjectStatus.ACTIVE),
    notes = notes,
    linkedResource = linkedResource,
    lastContextSummary = lastContextSummary,
    createdAtUtcMs = createdAtUtcMs,
    completedAtUtcMs = completedAtUtcMs,
    archivedAtUtcMs = archivedAtUtcMs,
)

fun MilestoneEntity.toDomain() = Milestone(
    id = id,
    projectId = projectId,
    title = title,
    finishCondition = finishCondition,
    orderIndex = orderIndex,
    completed = completed,
    completedAtUtcMs = completedAtUtcMs,
)

fun TaskEntity.toDomain() = ProjectTask(
    id = id,
    projectId = projectId,
    milestoneId = milestoneId,
    title = title,
    actionVerb = actionVerb,
    estimatedMinutes = estimatedMinutes,
    energy = runCatching { EnergyBand.valueOf(energy) }.getOrDefault(EnergyBand.LOW),
    context = runCatching { TaskContext.valueOf(context) }.getOrDefault(TaskContext.ANY),
    expectedOutput = expectedOutput,
    smallerAlternative = smallerAlternative,
    nextStepHint = nextStepHint,
    orderIndex = orderIndex,
    completed = completed,
    completedOutput = completedOutput,
    completedAtUtcMs = completedAtUtcMs,
)

fun LedgerEntryEntity.toDomain() = LedgerEntry(
    entryId = entryId,
    sourceKey = sourceKey,
    currency = runCatching { LedgerCurrency.valueOf(currency) }.getOrDefault(LedgerCurrency.XP),
    type = runCatching { LedgerEntryType.valueOf(type) }.getOrDefault(LedgerEntryType.AWARD),
    amount = amount,
    earningDateIso = earningDateIso,
    createdAtUtcEpochMs = createdAtUtcEpochMs,
    reasonLabel = reasonLabel,
    skillTag = skillTag,
    reservationId = reservationId,
    reversesEntryId = reversesEntryId,
    activityId = activityId,
)

fun LedgerEntry.toEntity() = LedgerEntryEntity(
    entryId = entryId,
    sourceKey = sourceKey,
    currency = currency.name,
    type = type.name,
    amount = amount,
    earningDateIso = earningDateIso,
    createdAtUtcEpochMs = createdAtUtcEpochMs,
    reasonLabel = reasonLabel,
    skillTag = skillTag,
    reservationId = reservationId,
    reversesEntryId = reversesEntryId,
    activityId = activityId,
)

fun RewardShelfEntity.toDomain() = RewardShelfItem(
    id = id,
    title = title,
    targetCount = targetCount,
    targetType = runCatching { RewardTargetType.valueOf(targetType) }.getOrDefault(RewardTargetType.SMALL_ACTIONS),
    currentCount = currentCount,
    status = runCatching { RewardShelfStatus.valueOf(status) }.getOrDefault(RewardShelfStatus.IN_PROGRESS),
    enjoyedAtUtcEpochMs = enjoyedAtUtcEpochMs,
)

fun UsageSliceEntity.toDomain() = UsageSlice(
    sliceId = sliceId,
    sessionId = sessionId,
    groupId = groupId,
    packageName = packageName,
    startWallMs = startWallMs,
    endWallMs = endWallMs,
    activeSeconds = activeSeconds,
    plannedAllowanceSeconds = plannedAllowanceSeconds,
    earningDateIso = earningDateIso,
    confidence = runCatching { SliceConfidence.valueOf(confidence) }.getOrDefault(SliceConfidence.MANUAL_TIMER),
)

fun UsageSlice.toEntity() = UsageSliceEntity(
    sliceId = sliceId,
    sessionId = sessionId,
    groupId = groupId,
    packageName = packageName,
    startWallMs = startWallMs,
    endWallMs = endWallMs,
    activeSeconds = activeSeconds,
    plannedAllowanceSeconds = plannedAllowanceSeconds,
    earningDateIso = earningDateIso,
    confidence = confidence.name,
)

fun SessionOutcomeEntity.toDomain() = SessionOutcomeRecord(
    sessionId = sessionId,
    groupId = groupId ?: "manual",
    plannedSeconds = plannedSeconds,
    observedSelectedSeconds = observedActiveSeconds,
    extensionsUsed = extensionsUsed,
    overrode = overrode,
    endingKnown = endingKnown,
    reopenedWithinFiveMin = reopenedWithinFiveMin,
    hadExplicitReentryReason = hadExplicitReentryReason,
)

fun AlternativeFeedbackEntity.toDomain() = FeedbackRecord(
    id = id,
    alternativeId = alternativeId,
    alternativeTitle = alternativeTitle,
    vote = runCatching { FeedbackVote.valueOf(vote) }.getOrDefault(FeedbackVote.SKIP),
    recordedAtUtcMs = recordedAtUtcMs,
)
