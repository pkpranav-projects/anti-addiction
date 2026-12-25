package dev.momentum.domain.session

/**
 * Pure, deterministic session state machine implementing Section 09.
 *
 * Key invariants:
 * - Zero Android framework calls; fully unit-testable and property-testable.
 * - Uses monotonic [SessionEvent.monoMs] on matching [SessionEvent.bootId] for deltas;
 *   never mixes wall-clock ms and monotonic ms.
 * - Never charges excluded apps, screen-off time, ambiguous split-screen, or reboot gaps.
 * - Tracks actual [SessionState.observedSelectedSeconds] separately from
 *   [SessionState.originalPlannedSeconds] (overrun is never hidden or clamped).
 * - Deduplicates repeated event IDs, stale revisions, and duplicate extensions.
 * - Fails open immediately when permission is revoked or target becomes excluded.
 */
class SessionReducer {

    private companion object {
        const val MAX_HANDLED_EVENTS = 256
    }

    fun reduce(
        state: SessionState,
        event: SessionEvent,
        config: SessionConfig,
    ): SessionTransition {
        // 1. Deduplicate replayed events
        if (event.eventId in state.handledEventIds) {
            return SessionTransition(state, emptyList(), rejectedReason = "duplicate_event")
        }

        val effects = mutableListOf<SessionEffect>()
        var nextState = state.recordEventId(event.eventId)

        // Reset daily budget counters cleanly on date rollover
        if (state.currentDateIso != null && state.currentDateIso != event.dateIso) {
            nextState = nextState.copy(
                dailyUsedByGroupSeconds = emptyMap(),
                currentDateIso = event.dateIso,
            )
        } else if (nextState.currentDateIso == null) {
            nextState = nextState.copy(currentDateIso = event.dateIso)
        }

        // 2. Handle global safety events first (Reboot, PermissionLost)
        when (event) {
            is SessionEvent.Reboot -> {
                effects += SessionEffect.CancelDeadline("cancel-${event.eventId}")
                effects += SessionEffect.RemoveIntervention("remove-${event.eventId}", "reboot")
                effects += SessionEffect.RecordCoverageGap("gap-${event.eventId}", "reboot_unknown_gap")
                nextState = nextState.copy(
                    kind = SessionStateKind.IDLE,
                    activePackage = null,
                    activeSliceStartMonoMs = null,
                    activeSliceStartWallMs = null,
                    lastKnownBootId = event.bootId,
                    coverageGapDetected = true,
                    revision = nextState.revision + 1,
                )
                return SessionTransition(nextState, effects)
            }

            is SessionEvent.PermissionLost -> {
                val settled = settleActiveSlice(nextState, event, config, effects, confidence = SliceConfidence.OBSERVED_ASSISTED)
                effects += SessionEffect.CancelDeadline("cancel-${event.eventId}")
                effects += SessionEffect.RemoveIntervention("remove-${event.eventId}", "permission_lost")
                effects += SessionEffect.RecordCoverageGap("gap-${event.eventId}", "permission_revoked")
                nextState = settled.copy(
                    kind = SessionStateKind.MANUAL_ONLY,
                    activePackage = null,
                    activeSliceStartMonoMs = null,
                    activeSliceStartWallMs = null,
                    coverageGapDetected = true,
                    revision = settled.revision + 1,
                )
                return SessionTransition(nextState, effects)
            }

            else -> Unit
        }

        // Detect unannounced boot change before calculating any monotonic delta
        val bootChanged = nextState.lastKnownBootId != null && nextState.lastKnownBootId != event.bootId
        if (bootChanged) {
            effects += SessionEffect.CancelDeadline("cancel-boot-${event.eventId}")
            effects += SessionEffect.RemoveIntervention("remove-boot-${event.eventId}", "boot_changed")
            effects += SessionEffect.RecordCoverageGap("gap-boot-${event.eventId}", "boot_changed")
            nextState = nextState.copy(
                activeSliceStartMonoMs = null,
                activeSliceStartWallMs = null,
                lastKnownBootId = event.bootId,
                coverageGapDetected = true,
                kind = if (nextState.kind == SessionStateKind.ACTIVE) SessionStateKind.SUSPENDED else nextState.kind,
            )
        } else if (nextState.lastKnownBootId == null) {
            nextState = nextState.copy(lastKnownBootId = event.bootId)
        }

        return when (event) {
            is SessionEvent.EnterSelected -> handleEnterSelected(nextState, event, config, effects)
            is SessionEvent.LeaveSelected -> handleLeaveOrPause(nextState, event, config, effects, "left_selected")
            is SessionEvent.EnterExcluded -> handleLeaveOrPause(nextState, event, config, effects, "excluded:${event.reason}")
            is SessionEvent.ScreenOff -> handleLeaveOrPause(nextState, event, config, effects, "screen_off")
            is SessionEvent.Unlock -> SessionTransition(nextState, effects)
            is SessionEvent.BeginBreak -> handleBeginBreak(nextState, event, config, effects)
            is SessionEvent.DeadlineReached -> handleDeadline(nextState, event, config, effects)
            is SessionEvent.Stop -> handleStop(nextState, event, config, effects)
            is SessionEvent.Extend -> handleExtend(nextState, event, config, effects)
            is SessionEvent.StartAlternative -> handleStartAlternative(nextState, event, config, effects)
            is SessionEvent.Override -> handleOverride(nextState, event, config, effects)
            is SessionEvent.DismissPrompt -> handleDismissPrompt(nextState, event, effects)
            is SessionEvent.Reboot, is SessionEvent.PermissionLost -> error("handled above")
        }
    }

    private fun handleEnterSelected(
        initialState: SessionState,
        event: SessionEvent.EnterSelected,
        config: SessionConfig,
        effects: MutableList<SessionEffect>,
    ): SessionTransition {
        // Safety & exclusion precedence first
        if (event.packageName in config.alwaysAllowedPackages || event.isAmbiguousMultiWindow) {
            val settled = settleActiveSlice(initialState, event, config, effects, SliceConfidence.AMBIGUOUS_UNKNOWN)
            effects += SessionEffect.CancelDeadline("cancel-${event.eventId}")
            effects += SessionEffect.RemoveIntervention("remove-${event.eventId}", "excluded_or_ambiguous")
            if (event.isAmbiguousMultiWindow) {
                effects += SessionEffect.RecordCoverageGap("gap-${event.eventId}", "ambiguous_multi_window")
            }
            return SessionTransition(
                settled.copy(
                    kind = if (settled.activeGroupId != null) SessionStateKind.SUSPENDED else SessionStateKind.IDLE,
                    activePackage = null,
                    activeSliceStartMonoMs = null,
                    activeSliceStartWallMs = null,
                    lastLeftSelectedMonoMs = event.monoMs,
                    lastLeftSelectedWallMs = event.wallMs,
                    coverageGapDetected = settled.coverageGapDetected || event.isAmbiguousMultiWindow,
                    revision = settled.revision + 1,
                ),
                effects,
            )
        }

        // If owner paused protection temporarily, fail open
        if (config.isProtectionPaused(event.wallMs)) {
            effects += SessionEffect.RemoveIntervention("remove-${event.eventId}", "paused")
            return SessionTransition(initialState, effects)
        }

        // Respect active unexpired override
        if (initialState.kind == SessionStateKind.OVERRIDE_ACTIVE) {
            val expiry = initialState.overrideExpiresWallMs ?: 0L
            if (event.wallMs < expiry) {
                return SessionTransition(
                    initialState.copy(activePackage = event.packageName),
                    effects,
                )
            }
        }

        val group = config.findGroupForPackage(event.packageName)
            ?: return handleLeaveOrPause(initialState, event, config, effects, "not_in_selected_group")

        // Repeated transition inside the exact same already-active package: merge cleanly
        if (initialState.kind == SessionStateKind.ACTIVE &&
            initialState.activeGroupId == group.id &&
            initialState.activePackage == event.packageName
        ) {
            return SessionTransition(initialState, effects)
        }

        // Settle any previous active slice (handles Instagram -> YouTube switch atomically!)
        var state = settleActiveSlice(initialState, event, config, effects, SliceConfidence.OBSERVED_ASSISTED)

        // Update escalation heuristics (rapid returns within 10m; distinct apps within 5m)
        val prunedReturns = (state.recentReturnsWallMs + event.wallMs)
            .filter { event.wallMs - it <= config.rapidReturnWindowMs }
        val prunedDistinct = (state.recentDistinctPackages + (event.wallMs to event.packageName))
            .filter { event.wallMs - it.first <= config.multiAppWindowMs }
        val distinctCount = prunedDistinct.map { it.second }.toSet().size
        val escalation = when {
            distinctCount >= 3 -> EscalationSignal.MULTI_APP_HOPPING
            prunedReturns.size >= 3 -> EscalationSignal.RAPID_RETURNS
            else -> null
        }
        state = state.copy(
            recentReturnsWallMs = prunedReturns,
            recentDistinctPackages = prunedDistinct,
            escalationSignal = escalation,
        )

        val sameGroupSession = state.activeGroupId == group.id && state.sessionId != null
        val gapMs = state.lastLeftSelectedMonoMs?.let { event.monoMs - it } ?: Long.MAX_VALUE
        val withinDepartureGrace = sameGroupSession && gapMs in 0L..(group.departureGraceSeconds * 1000L)

        // Check daily ceiling exhaustion
        val dailyUsed = state.dailyUsedByGroupSeconds[group.id] ?: 0
        val dailyExhausted = group.dailyBudgetSeconds != null && dailyUsed >= group.dailyBudgetSeconds

        // Case A: Continuing an active session within the SAME group (e.g. Instagram -> YouTube)
        if (sameGroupSession && (state.kind == SessionStateKind.ACTIVE || withinDepartureGrace)) {
            if (state.observedSelectedSeconds >= state.allowedSeconds || dailyExhausted) {
                val rev = state.revision + 1
                val limitState = state.copy(
                    kind = SessionStateKind.AT_LIMIT,
                    activePackage = event.packageName,
                    activeSliceStartMonoMs = null,
                    activeSliceStartWallMs = null,
                    revision = rev,
                )
                emitLimitEffects(limitState, group, effects, event.eventId)
                return SessionTransition(limitState, effects)
            }

            val rev = state.revision + 1
            val remainingMs = (state.allowedSeconds - state.observedSelectedSeconds) * 1000L
            effects += SessionEffect.CancelDeadline("cancel-${event.eventId}")
            effects += SessionEffect.ScheduleDeadline("deadline-$rev", state.sessionId!!, rev, remainingMs)
            return SessionTransition(
                state.copy(
                    kind = SessionStateKind.ACTIVE,
                    activePackage = event.packageName,
                    activeSliceStartMonoMs = event.monoMs,
                    activeSliceStartWallMs = event.wallMs,
                    lastLeftSelectedMonoMs = null,
                    lastLeftSelectedWallMs = null,
                    revision = rev,
                ),
                effects,
            )
        }

        // Case B: Returning to an exhausted break even after >90 s must NOT erase exhausted status
        if (sameGroupSession && state.kind == SessionStateKind.AT_LIMIT) {
            val rev = state.revision + 1
            val limitState = state.copy(
                activePackage = event.packageName,
                activeSliceStartMonoMs = null,
                activeSliceStartWallMs = null,
                revision = rev,
            )
            emitLimitEffects(limitState, group, effects, event.eventId)
            return SessionTransition(limitState, effects)
        }

        // Case C: Daily budget exhausted
        if (dailyExhausted) {
            val sid = state.sessionId ?: "sess-${group.id}-${event.wallMs}"
            val rev = state.revision + 1
            val limitState = state.copy(
                sessionId = sid,
                kind = SessionStateKind.AT_LIMIT,
                activeGroupId = group.id,
                activePackage = event.packageName,
                allowedSeconds = 0,
                originalPlannedSeconds = group.dailyBudgetSeconds ?: 0,
                observedSelectedSeconds = dailyUsed,
                activeSliceStartMonoMs = null,
                activeSliceStartWallMs = null,
                revision = rev,
            )
            emitLimitEffects(limitState, group, effects, event.eventId)
            return SessionTransition(limitState, effects)
        }

        // Case D: New break session in this group
        val sid = "sess-${group.id}-${event.eventId}"
        val rev = state.revision + 1
        val plannedSeconds = computePlannedAllowance(group, dailyUsed)
        val quietElapsed = state.lastPromptDismissedWallMs == null ||
            (event.wallMs - state.lastPromptDismissedWallMs) >= config.promptQuietPeriodMs

        if (group.launchPromptStyle != LaunchPromptStyle.OFF && quietElapsed) {
            effects += SessionEffect.RequestLaunchPrompt(
                effectId = "prompt-${event.eventId}",
                sessionId = sid,
                groupId = group.id,
                packageName = event.packageName,
                delaySeconds = if (group.launchPromptStyle == LaunchPromptStyle.DELIBERATE_PAUSE) {
                    group.launchPromptSeconds.coerceIn(3, 10)
                } else {
                    0
                },
                escalation = escalation,
            )
            return SessionTransition(
                state.copy(
                    sessionId = sid,
                    kind = SessionStateKind.CHOOSING,
                    activeGroupId = group.id,
                    activePackage = event.packageName,
                    allowedSeconds = plannedSeconds,
                    originalPlannedSeconds = plannedSeconds,
                    observedSelectedSeconds = 0,
                    extensionsUsed = 0,
                    perPackageObservedSeconds = emptyMap(),
                    activeSliceStartMonoMs = null,
                    activeSliceStartWallMs = null,
                    revision = rev,
                ),
                effects,
            )
        }

        // Prompt off or inside quiet period -> start agreed break immediately
        effects += SessionEffect.ScheduleDeadline("deadline-$rev", sid, rev, plannedSeconds * 1000L)
        return SessionTransition(
            state.copy(
                sessionId = sid,
                kind = SessionStateKind.ACTIVE,
                activeGroupId = group.id,
                activePackage = event.packageName,
                allowedSeconds = plannedSeconds,
                originalPlannedSeconds = plannedSeconds,
                observedSelectedSeconds = 0,
                extensionsUsed = 0,
                perPackageObservedSeconds = emptyMap(),
                activeSliceStartMonoMs = event.monoMs,
                activeSliceStartWallMs = event.wallMs,
                lastLeftSelectedMonoMs = null,
                lastLeftSelectedWallMs = null,
                revision = rev,
            ),
            effects,
        )
    }

    private fun handleLeaveOrPause(
        initialState: SessionState,
        event: SessionEvent,
        config: SessionConfig,
        effects: MutableList<SessionEffect>,
        reason: String,
    ): SessionTransition {
        val settled = settleActiveSlice(initialState, event, config, effects, SliceConfidence.OBSERVED_ASSISTED)
        effects += SessionEffect.CancelDeadline("cancel-${event.eventId}")
        effects += SessionEffect.RemoveIntervention("remove-${event.eventId}", reason)

        val nextKind = when (settled.kind) {
            SessionStateKind.ACTIVE, SessionStateKind.CHOOSING -> SessionStateKind.SUSPENDED
            else -> settled.kind
        }
        return SessionTransition(
            settled.copy(
                kind = nextKind,
                activePackage = null,
                activeSliceStartMonoMs = null,
                activeSliceStartWallMs = null,
                lastLeftSelectedMonoMs = event.monoMs,
                lastLeftSelectedWallMs = event.wallMs,
                revision = settled.revision + 1,
            ),
            effects,
        )
    }

    private fun handleBeginBreak(
        initialState: SessionState,
        event: SessionEvent.BeginBreak,
        config: SessionConfig,
        effects: MutableList<SessionEffect>,
    ): SessionTransition {
        val group = config.findGroupById(event.groupId)
            ?: return SessionTransition(initialState, effects, rejectedReason = "unknown_group")
        val dailyUsed = initialState.dailyUsedByGroupSeconds[group.id] ?: 0
        val capped = group.dailyBudgetSeconds?.let { budget ->
            minOf(event.durationSeconds.coerceAtLeast(30), (budget - dailyUsed).coerceAtLeast(0))
        } ?: event.durationSeconds.coerceAtLeast(30)

        val sid = initialState.sessionId?.takeIf { initialState.activeGroupId == group.id && initialState.kind == SessionStateKind.CHOOSING }
            ?: "sess-${group.id}-${event.eventId}"
        val rev = initialState.revision + 1
        effects += SessionEffect.RemoveIntervention("remove-${event.eventId}", "break_started")
        if (capped > 0) {
            effects += SessionEffect.ScheduleDeadline("deadline-$rev", sid, rev, capped * 1000L)
        }
        return SessionTransition(
            initialState.copy(
                sessionId = sid,
                kind = if (capped > 0) SessionStateKind.ACTIVE else SessionStateKind.AT_LIMIT,
                activeGroupId = group.id,
                allowedSeconds = capped,
                originalPlannedSeconds = capped,
                observedSelectedSeconds = 0,
                extensionsUsed = 0,
                perPackageObservedSeconds = emptyMap(),
                activeSliceStartMonoMs = if (capped > 0) event.monoMs else null,
                activeSliceStartWallMs = if (capped > 0) event.wallMs else null,
                lastKnownReturnReason = event.reason,
                revision = rev,
            ),
            effects,
        )
    }

    private fun handleDeadline(
        initialState: SessionState,
        event: SessionEvent.DeadlineReached,
        config: SessionConfig,
        effects: MutableList<SessionEffect>,
    ): SessionTransition {
        // Reject callbacks from superseded session IDs or revisions (A21!)
        if (initialState.sessionId != event.expectedSessionId || initialState.revision != event.expectedRevision) {
            return SessionTransition(initialState, emptyList(), rejectedReason = "stale_deadline")
        }
        if (initialState.kind != SessionStateKind.ACTIVE) {
            return SessionTransition(initialState, emptyList(), rejectedReason = "not_active")
        }
        val group = initialState.activeGroupId?.let { config.findGroupById(it) }
            ?: return SessionTransition(initialState, emptyList(), rejectedReason = "unknown_group")

        val settled = settleActiveSlice(initialState, event, config, effects, SliceConfidence.OBSERVED_ASSISTED)
        if (settled.observedSelectedSeconds >= settled.allowedSeconds) {
            val rev = settled.revision + 1
            val limitState = settled.copy(
                kind = SessionStateKind.AT_LIMIT,
                activeSliceStartMonoMs = null,
                activeSliceStartWallMs = null,
                revision = rev,
            )
            emitLimitEffects(limitState, group, effects, event.eventId)
            return SessionTransition(limitState, effects)
        } else {
            // Re-arm remaining deadline (never finish early on clock jitter)
            val remainingMs = (settled.allowedSeconds - settled.observedSelectedSeconds) * 1000L
            val rev = settled.revision + 1
            effects += SessionEffect.ScheduleDeadline("deadline-$rev", settled.sessionId!!, rev, remainingMs)
            return SessionTransition(
                settled.copy(
                    activeSliceStartMonoMs = event.monoMs,
                    activeSliceStartWallMs = event.wallMs,
                    revision = rev,
                ),
                effects,
            )
        }
    }

    private fun handleExtend(
        initialState: SessionState,
        event: SessionEvent.Extend,
        config: SessionConfig,
        effects: MutableList<SessionEffect>,
    ): SessionTransition {
        if (initialState.sessionId != event.expectedSessionId) {
            return SessionTransition(initialState, emptyList(), rejectedReason = "wrong_session")
        }
        val group = initialState.activeGroupId?.let { config.findGroupById(it) }
            ?: return SessionTransition(initialState, emptyList(), rejectedReason = "unknown_group")

        if (initialState.kind != SessionStateKind.AT_LIMIT) {
            return SessionTransition(initialState, emptyList(), rejectedReason = "not_at_limit")
        }
        if (initialState.extensionsUsed >= group.maxExtensionsPerBreak) {
            return SessionTransition(initialState, emptyList(), rejectedReason = "extension_limit_reached")
        }

        val added = event.extraSeconds.coerceIn(30, group.extensionDurationSeconds)
        val newAllowed = initialState.observedSelectedSeconds + added
        val rev = initialState.revision + 1
        effects += SessionEffect.CancelDeadline("cancel-${event.eventId}")
        effects += SessionEffect.RemoveIntervention("remove-${event.eventId}", "extended")
        effects += SessionEffect.ScheduleDeadline("deadline-$rev", initialState.sessionId, rev, added * 1000L)

        return SessionTransition(
            initialState.copy(
                kind = SessionStateKind.ACTIVE,
                allowedSeconds = newAllowed,
                extensionsUsed = initialState.extensionsUsed + 1,
                activeSliceStartMonoMs = event.monoMs,
                activeSliceStartWallMs = event.wallMs,
                revision = rev,
            ),
            effects,
        )
    }

    private fun handleStop(
        initialState: SessionState,
        event: SessionEvent.Stop,
        config: SessionConfig,
        effects: MutableList<SessionEffect>,
    ): SessionTransition {
        val settled = settleActiveSlice(initialState, event, config, effects, SliceConfidence.OBSERVED_ASSISTED)
        effects += SessionEffect.CancelDeadline("cancel-${event.eventId}")
        effects += SessionEffect.RemoveIntervention("remove-${event.eventId}", "stopped")
        return SessionTransition(
            settled.copy(
                sessionId = null,
                kind = SessionStateKind.IDLE,
                activeGroupId = null,
                activePackage = null,
                activeSliceStartMonoMs = null,
                activeSliceStartWallMs = null,
                allowedSeconds = 0,
                originalPlannedSeconds = 0,
                observedSelectedSeconds = 0,
                extensionsUsed = 0,
                perPackageObservedSeconds = emptyMap(),
                revision = settled.revision + 1,
            ),
            effects,
        )
    }

    private fun handleStartAlternative(
        initialState: SessionState,
        event: SessionEvent.StartAlternative,
        config: SessionConfig,
        effects: MutableList<SessionEffect>,
    ): SessionTransition {
        val stopped = handleStop(initialState, SessionEvent.Stop("stop-${event.eventId}", event.wallMs, event.monoMs, event.bootId, event.dateIso), config, effects)
        effects += SessionEffect.RouteToAlternative("alt-${event.eventId}", event.alternativeId)
        return SessionTransition(stopped.state, effects)
    }

    private fun handleOverride(
        initialState: SessionState,
        event: SessionEvent.Override,
        config: SessionConfig,
        effects: MutableList<SessionEffect>,
    ): SessionTransition {
        val settled = settleActiveSlice(initialState, event, config, effects, SliceConfidence.OBSERVED_ASSISTED)
        effects += SessionEffect.CancelDeadline("cancel-${event.eventId}")
        effects += SessionEffect.RemoveIntervention("remove-${event.eventId}", "owner_override")
        return SessionTransition(
            settled.copy(
                kind = SessionStateKind.OVERRIDE_ACTIVE,
                overrideExpiresWallMs = event.wallMs + event.durationSeconds.coerceAtLeast(60) * 1000L,
                overrideReason = event.reason,
                activeSliceStartMonoMs = null,
                activeSliceStartWallMs = null,
                revision = settled.revision + 1,
            ),
            effects,
        )
    }

    private fun handleDismissPrompt(
        initialState: SessionState,
        event: SessionEvent.DismissPrompt,
        effects: MutableList<SessionEffect>,
    ): SessionTransition {
        effects += SessionEffect.RemoveIntervention("remove-${event.eventId}", "prompt_dismissed")
        return SessionTransition(
            initialState.copy(
                kind = if (initialState.kind == SessionStateKind.CHOOSING) SessionStateKind.IDLE else initialState.kind,
                activePackage = null,
                lastPromptDismissedWallMs = event.wallMs,
                revision = initialState.revision + 1,
            ),
            effects,
        )
    }

    private fun settleActiveSlice(
        state: SessionState,
        event: SessionEvent,
        config: SessionConfig,
        effects: MutableList<SessionEffect>,
        confidence: SliceConfidence,
    ): SessionState {
        val startMono = state.activeSliceStartMonoMs
        val startWall = state.activeSliceStartWallMs
        val pkg = state.activePackage
        val groupId = state.activeGroupId
        val sessionId = state.sessionId

        if (state.kind != SessionStateKind.ACTIVE || startMono == null || startWall == null || pkg == null || groupId == null || sessionId == null) {
            return state
        }
        val deltaMs = event.monoMs - startMono
        if (deltaMs <= 0L) return state

        val deltaSeconds = (deltaMs / 1000L).toInt()
        if (deltaSeconds <= 0) return state

        val slice = UsageSlice(
            sliceId = "slice-${event.eventId}",
            sessionId = sessionId,
            groupId = groupId,
            packageName = pkg,
            startWallMs = startWall,
            endWallMs = event.wallMs,
            activeSeconds = deltaSeconds,
            plannedAllowanceSeconds = state.originalPlannedSeconds,
            earningDateIso = event.dateIso,
            confidence = confidence,
        )
        effects += SessionEffect.PersistSlice("persist-${slice.sliceId}", slice)

        val nextPerPackage = state.perPackageObservedSeconds.toMutableMap()
        nextPerPackage[pkg] = (nextPerPackage[pkg] ?: 0) + deltaSeconds

        val nextDaily = state.dailyUsedByGroupSeconds.toMutableMap()
        nextDaily[groupId] = (nextDaily[groupId] ?: 0) + deltaSeconds

        return state.copy(
            observedSelectedSeconds = state.observedSelectedSeconds + deltaSeconds,
            perPackageObservedSeconds = nextPerPackage,
            dailyUsedByGroupSeconds = nextDaily,
            completedSlices = (state.completedSlices + slice).takeLast(64),
        )
    }

    private fun emitLimitEffects(
        limitState: SessionState,
        group: AppGroup,
        effects: MutableList<SessionEffect>,
        eventId: String,
    ) {
        effects += SessionEffect.CancelDeadline("cancel-$eventId")
        effects += SessionEffect.RequestLimitUi(
            effectId = "limit-${limitState.sessionId}-${limitState.revision}",
            sessionId = limitState.sessionId ?: "unknown",
            revision = limitState.revision,
            groupId = group.id,
            observedSeconds = limitState.observedSelectedSeconds,
            plannedSeconds = limitState.originalPlannedSeconds,
            perPackageSeconds = limitState.perPackageObservedSeconds,
            canExtend = limitState.extensionsUsed < group.maxExtensionsPerBreak,
            extensionSeconds = group.extensionDurationSeconds,
        )
    }

    private fun computePlannedAllowance(group: AppGroup, dailyUsedSeconds: Int): Int =
        group.dailyBudgetSeconds?.let { budget ->
            minOf(group.breakDurationSeconds, (budget - dailyUsedSeconds).coerceAtLeast(0))
        } ?: group.breakDurationSeconds

    private fun SessionState.recordEventId(eventId: String): SessionState {
        val next = (handledEventIds + eventId)
        val trimmed = if (next.size > MAX_HANDLED_EVENTS) {
            next.drop(next.size - MAX_HANDLED_EVENTS).toSet()
        } else {
            next
        }
        return copy(handledEventIds = trimmed)
    }
}
