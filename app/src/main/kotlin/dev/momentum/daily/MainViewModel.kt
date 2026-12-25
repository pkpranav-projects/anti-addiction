package dev.momentum.daily

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.momentum.daily.core.data.db.ActiveFocusSnapshotEntity
import dev.momentum.daily.core.data.prefs.AppearanceMode
import dev.momentum.daily.core.data.prefs.UserPreferences
import dev.momentum.daily.core.data.repo.CompletionOutcome
import dev.momentum.daily.core.data.repo.MomentumDashboardData
import dev.momentum.domain.personalization.AlternativeActivity
import dev.momentum.domain.personalization.DefaultAlternatives
import dev.momentum.domain.personalization.FeedbackVote
import dev.momentum.domain.planner.*
import dev.momentum.domain.rewards.RewardTargetType
import dev.momentum.domain.session.AppGroup
import dev.momentum.domain.session.ProtectionCapabilities
import dev.momentum.domain.streak.ActivityCategory
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as MomentumApp).container
    val repository = container.repository
    val prefsRepo = container.preferencesRepository
    val protectionBridge = container.protectionBridge
    val appDiscovery = container.appDiscovery
    val exportManager = container.exportManager
    val nextActionPlanner = container.nextActionPlanner
    val monoClock = container.monotonicClock
    val bootProvider = container.bootIdentityProvider
    val alternatives = DefaultAlternatives.catalog

    val dashboard: StateFlow<MomentumDashboardData> = repository.dashboardFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MomentumDashboardData())

    val prefs: StateFlow<UserPreferences> = prefsRepo.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val capabilities: StateFlow<ProtectionCapabilities> = protectionBridge.capabilities

    private val _celebration = MutableStateFlow<CompletionOutcome?>(null)
    val celebration: StateFlow<CompletionOutcome?> = _celebration.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        reconcileAndRefresh()
    }

    fun reconcileAndRefresh() {
        viewModelScope.launch {
            runCatching { repository.reconcileNow() }
            val usageConsent = repository.hasConsent("usage_insights", 1)
            val a11yConsent = repository.hasConsent("assisted_pause_a11y", 1)
            protectionBridge.refreshCapabilities(usageConsent, a11yConsent)
        }
    }

    fun dismissCelebration() {
        val current = _celebration.value
        _celebration.value = null
        if (current != null) {
            viewModelScope.launch {
                prefsRepo.setLastCelebratedEvent(current.eventId)
                current.milestoneReached?.let { prefsRepo.ackMilestone(it) }
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun saveOnboardingInterestsDream(interests: Set<String>, dream: String, triggers: Set<String>) {
        viewModelScope.launch {
            prefsRepo.setInterests(interests)
            prefsRepo.setDreamText(dream)
            prefsRepo.setTriggers(triggers)
        }
    }

    fun applyInitialRestPrefs(pinned: Set<String>, excluded: Set<String>) {
        viewModelScope.launch {
            pinned.forEach { repository.toggleAlternativePinned(it) }
            excluded.forEach { repository.toggleAlternativeExcluded(it) }
        }
    }

    fun saveOnboardingFirstAction(goalTitle: String, interests: Set<String>, output: String) {
        viewModelScope.launch {
            val path = StarterCatalog.recommendForInterests(interests)
            val projectId = repository.createProjectFromPath(path, goalTitle)
            val tasks = repository.dashboardFlow.first().tasks.filter { it.projectId == projectId }
            val firstTask = tasks.minByOrNull { it.estimatedMinutes }
            val outcome = repository.completeAction(
                occurrenceId = "onboarding-first-win-${firstTask?.id ?: "quick"}",
                category = ActivityCategory.TASK_OUTPUT,
                summary = "${firstTask?.title ?: "First step"}: $output",
                taskId = firstTask?.id,
                projectId = projectId,
                outputContent = output,
                skillTag = path.interestTag,
            )
            if (!outcome.wasDuplicate) {
                _celebration.value = outcome
            }
        }
    }

    fun finishOnboarding() {
        viewModelScope.launch { prefsRepo.completeOnboarding() }
    }

    fun completeTaskOrQuickWin(task: ProjectTask?, output: String, isPrivateOffline: Boolean) {
        viewModelScope.launch {
            val occId = if (task != null) "task-${task.id}" else "quick-${UUID.randomUUID().toString().take(8)}"
            val outcome = repository.completeAction(
                occurrenceId = occId,
                category = if (isPrivateOffline) ActivityCategory.OFFLINE_CONFIRMATION else ActivityCategory.TASK_OUTPUT,
                summary = if (isPrivateOffline) "Completed offline: ${task?.title ?: "Daily action"}" else "${task?.title ?: "Daily action"}: $output",
                taskId = task?.id,
                projectId = task?.projectId,
                outputContent = output,
                explicitConcreteConfirmation = isPrivateOffline,
            )
            if (!outcome.wasDuplicate) {
                _celebration.value = outcome
            }
        }
    }

    fun completeRecoveryBreak(alt: AlternativeActivity, vote: FeedbackVote?) {
        viewModelScope.launch {
            if (vote != null) {
                repository.recordAlternativeFeedback(alt, vote)
            }
            val outcome = repository.completeAction(
                occurrenceId = "recovery-${alt.id}-${System.currentTimeMillis() / 60_000L}",
                category = ActivityCategory.RECOVERY_ACTIVITY,
                summary = "Rest break: ${alt.title}",
                activeSeconds = alt.minutes * 60,
                explicitConcreteConfirmation = true,
                skillTag = "Recovery",
            )
            if (!outcome.wasDuplicate) {
                _celebration.value = outcome
            }
        }
    }

    fun setEnergy(energy: EnergyBand) {
        viewModelScope.launch { prefsRepo.setSelectedEnergy(energy) }
    }

    fun dismissGraceNotice(seq: Long) {
        viewModelScope.launch { prefsRepo.ackGraceInfo(seq) }
    }

    // Projects
    fun createProjectFromPath(path: StarterProjectPath, customTitle: String?) {
        viewModelScope.launch { repository.createProjectFromPath(path, customTitle) }
    }

    fun addCustomTask(projectId: String, title: String, minutes: Int, energy: EnergyBand, ctx: TaskContext, output: String) {
        viewModelScope.launch { repository.addCustomTask(projectId, title, minutes, energy, ctx, output) }
    }

    fun setProjectStatus(projectId: String, status: ProjectStatus) {
        viewModelScope.launch { repository.setProjectStatus(projectId, status) }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch { repository.deleteProject(projectId) }
    }

    fun moveProjectOrder(projectId: String, moveUp: Boolean) {
        viewModelScope.launch { repository.moveProjectOrder(projectId, moveUp) }
    }

    fun saveProjectNotes(projectId: String, notes: String, url: String) {
        viewModelScope.launch { repository.updateProjectNotes(projectId, notes, url) }
    }

    fun saveWatchToBuild(draft: WatchToBuildDraft, chosenExperiment: String, learningMin: Int) {
        viewModelScope.launch { repository.saveWatchToBuild(draft, chosenExperiment, learningMin) }
    }

    fun completeWatchToBuild(id: String, output: String) {
        viewModelScope.launch {
            val outcome = repository.completeWatchToBuildExperiment(id, output)
            if (!outcome.wasDuplicate) _celebration.value = outcome
        }
    }

    // Focus
    fun persistFocusSnapshot(snapshot: ActiveFocusSnapshotEntity) {
        viewModelScope.launch { repository.saveActiveFocusSnapshot(snapshot) }
    }

    fun finishFocus(sessionId: String, label: String, plannedSec: Int, activeSec: Int, projectId: String?, taskId: String?, note: String) {
        viewModelScope.launch {
            val outcome = repository.recordFocusSessionAndMaybeComplete(sessionId, label, plannedSec, activeSec, projectId, taskId, note)
            if (!outcome.wasDuplicate && (activeSec >= 120 || note.isNotBlank())) {
                _celebration.value = outcome
            }
        }
    }

    fun stopFocusEarly(sessionId: String, label: String, plannedSec: Int, activeSec: Int, projectId: String?, taskId: String?) {
        viewModelScope.launch {
            repository.savePartialFocusAndClear(sessionId, label, plannedSec, activeSec, projectId, taskId)
        }
    }

    // Progress & Rewards
    fun addReward(title: String, targetCount: Int, type: RewardTargetType) {
        viewModelScope.launch { repository.saveRewardShelfItem(title, targetCount, type) }
    }

    fun markRewardEnjoyed(id: String) {
        viewModelScope.launch { repository.markRewardEnjoyed(id) }
    }

    fun reserveEntertainmentPass(minutes: Int) {
        viewModelScope.launch {
            repository.reserveEntertainmentPass(minutes).onFailure {
                _errorMessage.value = it.message ?: "Could not start pass."
            }
        }
    }

    // Settings
    fun setAppearance(mode: AppearanceMode) = viewModelScope.launch { prefsRepo.setAppearanceMode(mode) }
    fun setReduceMotion(v: Boolean) = viewModelScope.launch { prefsRepo.setReduceMotion(v) }
    fun setShowMascot(v: Boolean) = viewModelScope.launch { prefsRepo.setShowMascot(v) }
    fun setShowStreak(v: Boolean) = viewModelScope.launch { prefsRepo.setShowStreak(v) }
    fun setShowXp(v: Boolean) = viewModelScope.launch { prefsRepo.setShowXpAndSkills(v) }
    fun setGraceEnabled(v: Boolean) = viewModelScope.launch {
        prefsRepo.setGraceEnabled(v)
        repository.reconcileNow()
    }
    fun setReminder(enabled: Boolean, hour: Int, min: Int) = viewModelScope.launch {
        prefsRepo.setReminder(enabled, hour, min)
    }
    fun setEarnedEntertainment(enabled: Boolean, capMin: Int) = viewModelScope.launch {
        prefsRepo.setEarnedEntertainment(enabled, capMin)
    }
    fun setBanditEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setBanditEnabled(enabled)
    }
    fun toggleAltPinned(id: String) = viewModelScope.launch { repository.toggleAlternativePinned(id) }
    fun toggleAltExcluded(id: String) = viewModelScope.launch { repository.toggleAlternativeExcluded(id) }
    fun saveAppGroup(group: AppGroup, labels: Map<String, String>) = viewModelScope.launch {
        repository.saveAppGroup(group, labels)
    }
    fun deleteAppGroup(id: String) = viewModelScope.launch { repository.deleteAppGroup(id) }
    fun pauseProtectionOneHour() = viewModelScope.launch {
        prefsRepo.setPausedUntil(System.currentTimeMillis() + 3600_000L)
        protectionBridge.dismissActiveIntervention("user_paused")
    }
    fun resumeProtection() = viewModelScope.launch { prefsRepo.setPausedUntil(null) }
    fun recordConsent(key: String, accepted: Boolean) = viewModelScope.launch {
        repository.recordConsent(key, 1, accepted)
        reconcileAndRefresh()
    }
    fun clearBehaviorHistory() = viewModelScope.launch { repository.clearBehaviorHistory() }
    fun resetSuggestions() = viewModelScope.launch { repository.resetSuggestions() }
    fun eraseAllData() = viewModelScope.launch { container.eraseAllDataAndStopEverything() }
}
