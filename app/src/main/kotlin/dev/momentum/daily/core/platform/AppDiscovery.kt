package dev.momentum.daily.core.platform

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DiscoverableApp(
    val packageName: String,
    val label: String,
    val isEssentialSuggestion: Boolean,
)

/**
 * Scoped package discovery without QUERY_ALL_PACKAGES (Section 08.1).
 * Uses <queries> for MAIN/LAUNCHER, HOME, and DIAL intents.
 */
class AppDiscovery(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    fun essentialExclusions(): Set<String> {
        val excluded = mutableSetOf(
            context.packageName,
            "com.android.settings",
            "com.android.systemui",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.android.emergency",
            "com.google.android.dialer",
            "com.android.dialer",
            "com.android.phone",
            "com.android.telecom",
            "com.android.stk",
        )
        // Add default launcher(s)
        runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            pm.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY).forEach {
                excluded += it.activityInfo.packageName
            }
        }
        // Add dialer handlers
        runCatching {
            val dialIntent = Intent(Intent.ACTION_DIAL, "tel:".toUri())
            pm.queryIntentActivities(dialIntent, 0).forEach {
                excluded += it.activityInfo.packageName
            }
        }
        return excluded
    }

    suspend fun loadLaunchableApps(): List<DiscoverableApp> = withContext(Dispatchers.IO) {
        val excluded = essentialExclusions()
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = runCatching {
            pm.queryIntentActivities(intent, 0)
        }.getOrDefault(emptyList())

        val seen = mutableSetOf<String>()
        activities.mapNotNull { ri ->
            val pkg = ri.activityInfo.packageName
            if (pkg in excluded || !seen.add(pkg)) return@mapNotNull null
            val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
            val isEssential = pkg.contains("maps") ||
                pkg.contains("auth") ||
                pkg.contains("bank") ||
                pkg.contains("calendar") ||
                pkg.contains("clock")
            DiscoverableApp(
                packageName = pkg,
                label = label,
                isEssentialSuggestion = isEssential,
            )
        }.sortedBy { it.label.lowercase() }
    }

    suspend fun loadAppIcon(packageName: String): Drawable? = withContext(Dispatchers.IO) {
        runCatching { pm.getApplicationIcon(packageName) }.getOrNull()
    }

    fun isPackageInstalled(packageName: String): Boolean = runCatching {
        pm.getApplicationInfo(packageName, 0)
        true
    }.getOrDefault(false)
}
