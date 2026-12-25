package dev.momentum.domain.planner

import kotlinx.serialization.Serializable
import java.net.URI

@Serializable
data class WatchToBuildDraft(
    val sourceUrl: String?,
    val title: String,
    val pastedNotes: String,
    val suggestedExperiments: List<TaskTemplate>,
    val validationWarning: String? = null,
    val requiresUserContext: Boolean,
)

/**
 * Safely parses user-shared text or URLs for Watch-to-Build (Section 11 & A26).
 *
 * Security invariants:
 * - Never fetches arbitrary URLs, scrapes websites, or executes commands/scripts.
 * - Strictly validates URL scheme (http/https only; rejects javascript:, file:, content:, intent:, data:).
 * - Bounds field lengths defensively.
 * - Treats all imported text as untrusted plain text.
 */
object WatchToBuildParser {
    const val MAX_INPUT_LENGTH = 8_000
    const val MAX_URL_LENGTH = 1_024
    const val MAX_TITLE_LENGTH = 120

    private val ALLOWED_SCHEMES = setOf("http", "https")
    private val URL_REGEX = Regex("""\b[a-zA-Z][a-zA-Z0-9+.-]*://[^\s]+""")

    fun parse(rawInput: String): WatchToBuildDraft {
        val trimmed = rawInput.trim().take(MAX_INPUT_LENGTH)
        val firstUrlMatch = URL_REGEX.find(trimmed)?.value

        var safeUrl: String? = null
        var warning: String? = null
        val unsafeSchemeRegex = Regex("""(?i)\b(javascript|data|file|intent|vbscript):[^\s]*""")
        if (unsafeSchemeRegex.containsMatchIn(trimmed)) {
            warning = "Removed an unsupported link scheme. Only plain http/https links are kept."
        }
        if (firstUrlMatch != null) {
            val candidate = firstUrlMatch.take(MAX_URL_LENGTH)
            safeUrl = validateSafeHttpUrl(candidate)
            if (safeUrl == null) {
                warning = "Removed an unsupported link scheme. Only plain http/https links are kept."
            }
        }

        // Remove unsafe raw schemes from displayed notes
        val sanitizedNotes = trimmed
            .replace(unsafeSchemeRegex, "[removed-link]")
            .replace("\u0000", "")
            .trim()

        val notesWithoutUrl = if (safeUrl != null) {
            sanitizedNotes.replace(safeUrl, "").trim()
        } else {
            sanitizedNotes
        }

        val urlOnly = safeUrl != null && notesWithoutUrl.length < 12
        val lower = notesWithoutUrl.lowercase()

        val experiments = when {
            urlOnly -> listOf(
                TaskTemplate(
                    title = "Name one idea to try",
                    minutes = 2,
                    energy = EnergyBand.LOW,
                    context = TaskContext.PHONE_ONLY,
                    action = "Momentum does not fetch links automatically. Write one idea from this resource.",
                    output = "One idea sentence",
                    smallerOption = "Add a short title so you recognize it later",
                    nextStep = "Turn that idea into a 5-minute experiment.",
                ),
                TaskTemplate(
                    title = "Sketch a 5-minute check",
                    minutes = 5,
                    energy = EnergyBand.MEDIUM,
                    context = TaskContext.ANY,
                    action = "Write the smallest hands-on test for the concept in this link.",
                    output = "Short experiment plan",
                    smallerOption = "List one question you want answered",
                    nextStep = "Save what happened after trying it.",
                ),
            )
            "model" in lower || "fine-tun" in lower || "classifier" in lower || "prompt" in lower -> listOf(
                TaskTemplate(
                    title = "Write five input and output examples",
                    minutes = 5,
                    energy = EnergyBand.MEDIUM,
                    context = TaskContext.ANY,
                    action = "Turn the idea in your notes into five concrete input/output pairs.",
                    output = "Five examples",
                    smallerOption = "Write two clear examples",
                    nextStep = "Decide how you will judge one answer.",
                ),
                TaskTemplate(
                    title = "State how you'll judge one answer",
                    minutes = 2,
                    energy = EnergyBand.LOW,
                    context = TaskContext.PHONE_ONLY,
                    action = "Write one sentence describing what makes an answer good enough.",
                    output = "Evaluation criterion",
                    smallerOption = "Pick one trait: accurate, brief, or safe",
                    nextStep = "List two mistakes to avoid.",
                ),
                TaskTemplate(
                    title = "List two mistakes to avoid",
                    minutes = 5,
                    energy = EnergyBand.LOW,
                    context = TaskContext.PHONE_ONLY,
                    action = "Note two failure cases based on your pasted text.",
                    output = "Two failure cases",
                    smallerOption = "Write one mistake you saw yourself",
                    nextStep = "Try a small test run.",
                ),
            )
            else -> listOf(
                TaskTemplate(
                    title = "Summarize one idea in your own words",
                    minutes = 2,
                    energy = EnergyBand.LOW,
                    context = TaskContext.PHONE_ONLY,
                    action = "Write one plain sentence explaining the most useful part of your note.",
                    output = "One-sentence summary",
                    smallerOption = "Pick three keywords from the note",
                    nextStep = "Run one tiny hands-on experiment.",
                ),
                TaskTemplate(
                    title = "Create a worked example",
                    minutes = 10,
                    energy = EnergyBand.MEDIUM,
                    context = TaskContext.ANY,
                    action = "Apply one point from your note to a real small example.",
                    output = "One worked example",
                    smallerOption = "Outline the first step of the example",
                    nextStep = "Record one thing you noticed.",
                ),
            )
        }

        val derivedTitle = when {
            notesWithoutUrl.isNotBlank() -> notesWithoutUrl.lineSequence().first().trim().take(MAX_TITLE_LENGTH)
            safeUrl != null -> try {
                "Saved link (${URI(safeUrl).host ?: "web"})"
            } catch (_: Exception) {
                "Saved link"
            }
            else -> "Untitled idea"
        }

        return WatchToBuildDraft(
            sourceUrl = safeUrl,
            title = derivedTitle,
            pastedNotes = notesWithoutUrl,
            suggestedExperiments = experiments,
            validationWarning = warning,
            requiresUserContext = urlOnly,
        )
    }

    private fun validateSafeHttpUrl(raw: String): String? = try {
        val uri = URI(raw)
        val scheme = uri.scheme?.lowercase()
        if (scheme in ALLOWED_SCHEMES && !uri.host.isNullOrBlank()) {
            uri.toString()
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }
}
