package dev.momentum.daily.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import dev.momentum.daily.MomentumApp
import dev.momentum.daily.core.design.artwork.KiteCompanion
import dev.momentum.daily.core.design.artwork.KitePose
import dev.momentum.daily.core.design.components.CalmCard
import dev.momentum.daily.core.design.components.PrimaryActionButton
import dev.momentum.daily.core.design.theme.MomentumTheme
import dev.momentum.domain.widget.WidgetPrivacyMode
import dev.momentum.domain.widget.WidgetVisualStyle
import kotlinx.coroutines.launch

/**
 * Per-instance widget configuration activity (Section 06 & A11).
 * Lets users pick Kite vs numeric-only style and Standard vs Private mode per AppWidgetId.
 */
class MomentumWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val app = application as MomentumApp

        setContent {
            val prefs by app.container.preferencesRepository.preferences.collectAsState(
                initial = dev.momentum.daily.core.data.prefs.UserPreferences(),
            )
            var style by remember { mutableStateOf(WidgetVisualStyle.KITE_COMPANION) }
            var privacy by remember { mutableStateOf(WidgetPrivacyMode.STANDARD) }

            MomentumTheme(appearanceMode = prefs.appearanceMode, reduceMotionPref = prefs.reduceMotion) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = "Customize this widget",
                            style = MaterialTheme.typography.headlineLarge,
                        )
                        Text(
                            text = "Choose how this home-screen instance displays your progress.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        CalmCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                if (style == WidgetVisualStyle.KITE_COMPANION) {
                                    KiteCompanion(pose = KitePose.CURIOUS, size = 64.dp)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (privacy == WidgetPrivacyMode.PRIVATE) "Next small step" else "Name the main button",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = if (style == WidgetVisualStyle.KITE_COMPANION) "Kite + count" else "Clean numeric count",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Text("Style", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = style == WidgetVisualStyle.KITE_COMPANION,
                                onClick = { style = WidgetVisualStyle.KITE_COMPANION },
                                label = { Text("Kite companion") },
                            )
                            FilterChip(
                                selected = style == WidgetVisualStyle.NUMERIC_ONLY,
                                onClick = { style = WidgetVisualStyle.NUMERIC_ONLY },
                                label = { Text("Numeric only") },
                            )
                        }

                        Text("Privacy", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = privacy == WidgetPrivacyMode.STANDARD,
                                onClick = { privacy = WidgetPrivacyMode.STANDARD },
                                label = { Text("Show task name") },
                            )
                            FilterChip(
                                selected = privacy == WidgetPrivacyMode.PRIVATE,
                                onClick = { privacy = WidgetPrivacyMode.PRIVATE },
                                label = { Text("Hide private details") },
                            )
                        }

                        Spacer(Modifier.weight(1f))
                        PrimaryActionButton(
                            text = "Save widget",
                            onClick = {
                                lifecycleScope.launch {
                                    app.container.repository.saveWidgetConfig(appWidgetId, style, privacy)
                                    WidgetUpdater.updateAll(this@MomentumWidgetConfigActivity)
                                    setResult(
                                        RESULT_OK,
                                        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                                    )
                                    finish()
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
