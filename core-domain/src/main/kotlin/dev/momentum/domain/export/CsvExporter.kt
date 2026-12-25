package dev.momentum.domain.export

/**
 * RFC-4180 CSV encoder with spreadsheet formula injection neutralization (Section 15 & A31).
 */
object CsvExporter {
    private val FORMULA_PREFIXES = charArrayOf('=', '+', '-', '@', '\t', '\r')

    fun sanitizeCell(raw: String): String {
        val neutralized = if (raw.isNotEmpty() && raw[0] in FORMULA_PREFIXES) {
            "'$raw"
        } else {
            raw
        }
        val escaped = neutralized.replace("\"", "\"\"")
        return if (
            escaped.contains(',') ||
            escaped.contains('"') ||
            escaped.contains('\n') ||
            escaped.contains('\r')
        ) {
            "\"$escaped\""
        } else {
            escaped
        }
    }

    fun encode(headers: List<String>, rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.appendLine(headers.joinToString(",") { sanitizeCell(it) })
        for (row in rows) {
            sb.appendLine(row.joinToString(",") { sanitizeCell(it) })
        }
        return sb.toString()
    }
}
