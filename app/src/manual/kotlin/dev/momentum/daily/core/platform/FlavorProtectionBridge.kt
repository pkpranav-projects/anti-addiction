package dev.momentum.daily.core.platform

import android.content.Context
import dev.momentum.domain.session.ProtectionCapabilities
import dev.momentum.domain.session.ProtectionMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Play-safe `manual` flavor implementation: zero sensitive permissions, zero AccessibilityService,
 * zero UsageStatsManager access. Fully functional for manual breaks, focus, projects, and widgets.
 */
class FlavorProtectionBridge(
    private val context: Context,
) : ProtectionBridge {

    private val _capabilities = MutableStateFlow(
        ProtectionCapabilities(
            mode = ProtectionMode.MANUAL,
            buildSupportsUsageInsights = false,
            buildSupportsAccessibilityPause = false,
            statusNote = "Manual mode build. No background app monitoring permissions requested.",
        ),
    )
    override val capabilities: StateFlow<ProtectionCapabilities> = _capabilities.asStateFlow()

    override fun refreshCapabilities(usageConsentAccepted: Boolean, accessibilityConsentAccepted: Boolean) {
        _capabilities.value = _capabilities.value.copy(
            mode = ProtectionMode.MANUAL,
            buildSupportsUsageInsights = false,
            buildSupportsAccessibilityPause = false,
            usageAccessGranted = false,
            accessibilityServiceEnabled = false,
        )
    }

    override fun openUsageAccessSettings(context: Context) {
        // Not available in manual flavor
    }

    override fun openAccessibilitySettings(context: Context) {
        // Not available in manual flavor
    }

    override suspend fun queryTodayUsageEstimates(
        selectedPackages: Set<String>,
        startOfDayUtcMs: Long,
        endUtcMs: Long,
    ): List<UsageInsightEstimate> = emptyList()

    override fun dismissActiveIntervention(reason: String) = Unit

    override fun triggerTestCheck(message: String): String =
        "Manual build active. Start a Focus session or voluntary break from Today or your home-screen widget."
}
