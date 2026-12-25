package dev.momentum.daily.core.data.repo

import dev.momentum.daily.core.data.db.MomentumDatabase
import dev.momentum.daily.core.data.prefs.PreferencesRepository
import dev.momentum.domain.export.CsvExporter
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class MomentumExportPayload(
    val schemaVersion: Int = 1,
    val exportedAtUtcMs: Long,
    val homeZoneId: String,
    val currentStreak: Int,
    val bestStreak: Int,
    val totalActiveDays: Int,
    val totalProtectedDays: Int,
    val includeNotes: Boolean,
    val projects: List<ExportProject>,
    val completions: List<ExportCompletion>,
    val ledgerEntries: List<ExportLedger>,
)

@Serializable
data class ExportProject(
    val title: String,
    val status: String,
    val outcome: String,
    val notes: String,
)

@Serializable
data class ExportCompletion(
    val dateIso: String,
    val category: String,
    val activeSeconds: Int,
    val summary: String,
)

@Serializable
data class ExportLedger(
    val dateIso: String,
    val currency: String,
    val type: String,
    val amount: Int,
    val reason: String,
)

/**
 * Local-only SAF export builder (JSON with schema version + formula-safe CSV).
 * Never transmits over network; never includes raw usage package names unless requested.
 */
class ExportManager(
    private val db: MomentumDatabase,
    private val prefsRepo: PreferencesRepository,
) {
    private val json = Json { prettyPrint = true }

    suspend fun buildJson(includeNotes: Boolean, nowUtcMs: Long): String {
        val dao = db.dao()
        val prefs = prefsRepo.current()
        val proj = dao.getStreakProjection()
        val payload = MomentumExportPayload(
            exportedAtUtcMs = nowUtcMs,
            homeZoneId = prefs.homeZonePolicy.activeZoneId,
            currentStreak = proj?.currentStreak ?: 0,
            bestStreak = proj?.bestStreak ?: 0,
            totalActiveDays = proj?.totalActiveDays ?: 0,
            totalProtectedDays = proj?.totalProtectedDays ?: 0,
            includeNotes = includeNotes,
            projects = dao.getProjects().map {
                ExportProject(
                    title = it.title,
                    status = it.status,
                    outcome = it.desiredOutcome,
                    notes = if (includeNotes) it.notes else "",
                )
            },
            completions = dao.getAllEvents().filter { !it.isReversal }.map {
                ExportCompletion(
                    dateIso = it.localDateIso,
                    category = it.category,
                    activeSeconds = it.activeSeconds,
                    summary = if (includeNotes) it.summary else it.category,
                )
            },
            ledgerEntries = dao.getLedgerEntries().map {
                ExportLedger(
                    dateIso = it.earningDateIso,
                    currency = it.currency,
                    type = it.type,
                    amount = it.amount,
                    reason = it.reasonLabel,
                )
            },
        )
        return json.encodeToString(payload)
    }

    suspend fun buildCsvSummary(includeNotes: Boolean): String {
        val dao = db.dao()
        val rows = dao.getAllEvents().filter { !it.isReversal }.map {
            listOf(
                it.localDateIso,
                it.category,
                it.activeSeconds.toString(),
                if (includeNotes) it.summary else "[redacted]",
            )
        }
        return CsvExporter.encode(
            headers = listOf("Date", "Category", "ActiveSeconds", "Summary"),
            rows = rows,
        )
    }
}
