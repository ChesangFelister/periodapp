package com.example.cyclea.data.export

import com.example.cyclea.domain.model.DayLog
import java.time.LocalDate

object CsvCodec {
    private const val HEADER  = "date,flow,mood,energy,symptoms,notes"

    fun encode(logs: List<DayLog>): String = buildString {
        append(HEADER).append('\n')
        logs.sortedBy { it.date }.forEach { l ->
            val cells = listOf(
                l.date.toString(),
                l.flow.toString(),
                l.mood?.toString().orEmpty(),
                l.energy?.toString().orEmpty(),
                l.symptoms.sorted().joinToString(";"),
                l.notes,
            )
            append(cells.joinToString(",") { escape(it) }).append('\n')
        }
    }

    fun decode(text: String): List<DayLog> =
        parse(text).drop(1).mapNotNull { r ->
            runCatching {
                DayLog(
                    date = LocalDate.parse(r[0].trim()),
                    flow = (r.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 4),
                    mood = r.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 5),
                    energy = r.getOrNull(3)?.toIntOrNull()?.coerceIn(1, 5),
                    symptoms = r.getOrNull(4).orEmpty().split(';').map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                    notes = r.getOrNull(5).orEmpty(),
                )
            }.getOrNull()
        }

    private fun escape(v: String): String =
        if (v.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + v.replace("\"", "\"\"") + "\""
        } else v

    /** Minimal RFC 4180 parser: handles quotes, escaped quotes and newlines inside quotes. */
    private fun parse(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') { cell.append('"'); i++ } else inQuotes = false
                } else cell.append(c)
            } else when (c) {
                '"' -> inQuotes = true
                ',' -> { row.add(cell.toString()); cell.clear() }
                '\n', '\r' -> {
                    if (c == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    row.add(cell.toString()); cell.clear()
                    if (row.size > 1 || row[0].isNotEmpty()) rows.add(row)
                    row = mutableListOf()
                }
                else -> cell.append(c)
            }
            i++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) {
            row.add(cell.toString())
            rows.add(row)
        }
        return rows
    }
}
