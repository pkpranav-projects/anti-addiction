package dev.momentum.daily.core.platform

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings
import dev.momentum.domain.session.ProtectionCapabilities
import dev.momentum.domain.session.ProtectionMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Optional `assisted` flavor implementation supporting separately consented:
 * 1. Usage Insights (`PACKAGE_USAGE_STATS` — historical estimates only, unrelated packages discarded)
 * 2. Assisted Pause (`MomentumAccessibilityService` with `isAccessibilityTool=false`,
 *    `canRetrieveWindowContent=false`, `typeWindowStateChanged` only, `TYPE_ACCESSIBILITY_OVERLAY`)
 */
class FlavorProtectionBridge(
    private val context: Context,
) : ProtectionBridge {

    private val _capabilities = MutableStateFlow(ProtectionCapabilities())
    override val capabilities: StateFlow<ProtectionCapabilities> = _capabilities.asStateFlow()

    override fun refreshCapabilities(usageConsentAccepted: Boolean, accessibilityConsentAccepted: Boolean) {
        val usageGranted = isUsageAccessGranted()
        val a11yEnabled = isAccessibilityServiceEnabled()
        val mode = when {
            a11yEnabled && accessibilityConsentAccepted -> ProtectionMode.ASSISTED_PAUSE
            usageGranted && usageConsentAccepted -> ProtectionMode.USAGE_INSIGHTS
            else -> ProtectionMode.MANUAL
        }
        val note = when {
            a11yEnabled && accessibilityConsentAccepted ->
                "Assisted pause active for selected app groups. Timing varies by Android version."
            accessibilityConsentAccepted && !a11yEnabled ->
                "Assisted pause consent recorded, but the Android Accessibility toggle is currently off."
            usageGranted && usageConsentAccepted ->
                "Usage insights active (estimates only). Automatic pause screen is off."
            else ->
                "Manual mode active. Enable optional access in Settings when you are ready."
        }
        _capabilities.value = ProtectionCapabilities(
            mode = mode,
            buildSupportsUsageInsights = true,
            buildSupportsAccessibilityPause = true,
            usageAccessGranted = usageGranted,
            usageConsentAccepted = usageConsentAccepted,
            accessibilityServiceEnabled = a11yEnabled,
            accessibilityConsentAccepted = accessibilityConsentAccepted,
            lastObservationEpochMs = MomentumAccessibilityService.lastObservedWallMs,
            statusNote = note,
        )
    }

    override fun openUsageAccessSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }
    }

    override fun openAccessibilitySettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }
    }

    override suspend fun queryTodayUsageEstimates(
        selectedPackages: Set<String>,
        startOfDayUtcMs: Long,
        endUtcMs: Long,
    ): List<UsageInsightEstimate> = withContext(Dispatchers.IO) {
        if (!isUsageAccessGranted() || selectedPackages.isEmpty()) return@withContext emptyList()
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return@withContext emptyList()
        runCatching {
            val events = usm.queryEvents(startOfDayUtcMs, endUtcMs)
            val event = UsageEvents.Event()
            val lastStart = mutableMapOf<String, Long>()
            val totalsMs = mutableMapOf<String, Long>()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                // Immediately discard unrelated package identifiers (Section 08.2)
                if (pkg !in selectedPackages) continue
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> lastStart[pkg] = event.timeStamp
                    UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED -> {
                        val started = lastStart.remove(pkg) ?: continue
                        val delta = (event.timeStamp - started).coerceAtLeast(0L)
                        totalsMs[pkg] = (totalsMs[pkg] ?: 0L) + delta
                    }
                }
            }
            // Close still-open intervals up to endUtcMs conservatively
            lastStart.forEach { (pkg, started) ->
                val delta = (endUtcMs - started).coerceIn(0L, 6L * 3600_000L)
                totalsMs[pkg] = (totalsMs[pkg] ?: 0L) + delta
            }
            totalsMs.entries
                .map { UsageInsightEstimate(it.key, (it.value / 60_000L).toInt()) }
                .sortedByDescending { it.estimatedMinutesToday }
        }.getOrDefault(emptyList())
    }

    override fun dismissActiveIntervention(reason: String) {
        MomentumAccessibilityService.instance?.dismissOverlay(reason)
    }

    override fun triggerTestCheck(message: String): String {
        val a11y = isAccessibilityServiceEnabled()
        val usage = isUsageAccessGranted()
        return when {
            a11y -> "Accessibility pause service is connected. Open a selected nonessential app to verify."
            usage -> "Usage insights granted, automatic pause off. Estimates update inside Progress."
            else -> "No optional access granted. Momentum runs safely in Manual mode."
        }
    }

    private fun isUsageAccessGranted(): Boolean = runCatching {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    private fun isAccessibilityServiceEnabled(): Boolean = runCatching {
        val expected = ComponentName(context, MomentumAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }.getOrDefault(false)
}
