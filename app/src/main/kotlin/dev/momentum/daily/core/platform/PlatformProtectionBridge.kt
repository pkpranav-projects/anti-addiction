package dev.momentum.daily.core.platform

import android.content.Context
import dev.momentum.domain.session.ProtectionCapabilities
import dev.momentum.domain.session.SessionConfig
import dev.momentum.domain.session.SessionEffect
import dev.momentum.domain.session.SessionEvent
import dev.momentum.domain.session.SessionReducer
import dev.momentum.domain.session.SessionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class UsageInsightEstimate(
    val packageName: String,
    val estimatedMinutesToday: Int,
)

/**
 * Flavor-isolated boundary separating Play-safe `manual` build from optional `assisted` build.
 */
interface ProtectionBridge {
    val capabilities: StateFlow<ProtectionCapabilities>
    fun refreshCapabilities(usageConsentAccepted: Boolean, accessibilityConsentAccepted: Boolean)
    fun openUsageAccessSettings(context: Context)
    fun openAccessibilitySettings(context: Context)
    suspend fun queryTodayUsageEstimates(selectedPackages: Set<String>, startOfDayUtcMs: Long, endUtcMs: Long): List<UsageInsightEstimate>
    fun dismissActiveIntervention(reason: String)
    fun triggerTestCheck(message: String): String
}

/**
 * Serialized single-writer coordinator wrapping pure [SessionReducer] (Section 14).
 */
class SessionCoordinator(
    private val reducer: SessionReducer = SessionReducer(),
    private val onEffects: suspend (List<SessionEffect>, SessionState) -> Unit,
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    suspend fun dispatch(event: SessionEvent, config: SessionConfig): SessionState = mutex.withLock {
        val transition = reducer.reduce(_state.value, event, config)
        _state.value = transition.state
        if (transition.effects.isNotEmpty()) {
            onEffects(transition.effects, transition.state)
        }
        transition.state
    }
}
