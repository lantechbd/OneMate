package com.lantechbd.onemate.engine

import java.util.Calendar
import java.util.TimeZone

/**
 * Searching and filtering of the history, written for very long lists (hundreds of thousands of lines):
 * every line is turned into a [Row] once, with its words already in lower case, and a filter pass is one loop.
 *
 * Fields: the name of a calculation (its total), the labels of the single numbers in it (the sub-names),
 * the place where it was made, the typed expression and a date typed as text.
 */
object HistoryFilter {
    enum class Field { ALL, NAME, SUBNAME, PLACE, EXPRESSION }
    enum class Sort { NEWEST, OLDEST, LARGEST, SMALLEST }
    enum class Kind { ALL, STARRED, PINNED, LOCKED }

    /** One history line prepared for searching. [value] is the number in the result, or null when there is none. */
    class Row(
        val id: String, val createdAt: Long, val value: Double?,
        val name: String, val subnames: String, val place: String, val expression: String, val result: String,
        val starred: Boolean, val pinned: Boolean, val locked: Boolean,
    )

    data class Query(
        val text: String = "",
        val scope: Field = Field.ALL,
        /** Day range [fromMs, toMs); 0 and Long.MAX_VALUE mean no limit. */
        val fromMs: Long = 0L,
        val toMs: Long = Long.MAX_VALUE,
        val min: Double? = null,
        val max: Double? = null,
        val kind: Kind = Kind.ALL,
        val sort: Sort = Sort.NEWEST,
    ) {
        /** True when anything narrows the list or changes its order. */
        val active: Boolean
            get() = text.isNotBlank() || scope != Field.ALL || fromMs > 0L || toMs != Long.MAX_VALUE || min != null || max != null ||
                kind != Kind.ALL || sort != Sort.NEWEST
    }

    /** What the filtered list holds: the lines in order, how many, and the sum of their numbers. */
    class Outcome(val rows: List<Row>, val count: Int, val total: Double, val counted: Int)

    private val digitMap = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4', '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9',
    )

    /** Bengali digits to ASCII, lower case, trimmed. */
    fun normalize(text: String): String {
        val sb = StringBuilder(text.length)
        for (c in text) sb.append(digitMap[c] ?: c.lowercaseChar())
        return sb.toString().trim()
    }

    /** The first number in a result text ("1,234.5 kg" gives 1234.5); null when there is none. */
    fun valueOf(result: String): Double? {
        val m = Regex("-?\\d[\\d,]*\\.?\\d*|-?\\.\\d+").find(normalize(result).replace('−', '-')) ?: return null
        return m.value.replace(",", "").toDoubleOrNull()
    }

    fun makeRow(
        id: String, createdAt: Long, name: String, notes: String, place: String, expression: String, result: String,
        starred: Boolean, pinned: Boolean, locked: Boolean,
    ): Row {
        val labels = notes.lines().filter { it.contains('\t') }.joinToString("\n") { it.substringAfter('\t') }
        return Row(
            id, createdAt, valueOf(result), normalize(name), normalize(labels), normalize(place),
            normalize(expression), normalize(result), starred, pinned, locked,
        )
    }

    /**
     * A date typed as text, as the range of time it names: "25/11/2026", "25-11-26", "2026-11-25", "11/2026" (a month),
     * "2026" (a year) or "25 nov 2026". Bengali digits work too. Returns null when the text is not a date.
     */
    fun parseDate(text: String, zone: TimeZone = TimeZone.getDefault()): LongArray? {
        val t = normalize(text).replace('.', '/').replace('-', '/').replace(' ', '/').replace(",", "").trim('/')
        val months = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
        val parts = t.split('/').filter { it.isNotEmpty() }
        if (parts.isEmpty() || parts.size > 3) return null
        fun monthOf(s: String): Int? = s.toIntOrNull()?.takeIf { it in 1..12 } ?: months.indexOfFirst { s.startsWith(it) && s.length >= 3 }.takeIf { it >= 0 }?.plus(1)
        fun year(s: String): Int? {
            val n = s.toIntOrNull() ?: return null
            return if (s.length == 2) 2000 + n else if (s.length == 4) n else null
        }
        var d: Int? = null; var m: Int? = null; var y: Int? = null
        when (parts.size) {
            1 -> y = year(parts[0]) ?: return null
            2 -> {
                if (parts[0].toIntOrNull() != null && parts[0].length == 4) { y = year(parts[0]); m = monthOf(parts[1]) }
                else if (parts[1].length >= 2 && parts[1].toIntOrNull() != null && monthOf(parts[0]) != null && (parts[1].length == 4)) { m = monthOf(parts[0]); y = year(parts[1]) }
                else { d = parts[0].toIntOrNull(); m = monthOf(parts[1]); if (d == null || m == null) return null }
            }
            else -> {
                if (parts[0].length == 4) { y = year(parts[0]); m = monthOf(parts[1]); d = parts[2].toIntOrNull() }
                else { d = parts[0].toIntOrNull(); m = monthOf(parts[1]); y = year(parts[2]) }
            }
        }
        if (parts.size == 3 && (d == null || m == null || y == null)) return null
        if (parts.size == 2 && m == null) return null
        if (parts.size == 1 && y == null) return null
        val cal = Calendar.getInstance(zone)
        if (y == null) y = cal.get(Calendar.YEAR)
        if (m != null && (m < 1 || m > 12)) return null
        if (d != null && (d < 1 || d > 31)) return null
        cal.clear()
        cal.isLenient = false
        return try {
            when {
                d != null -> { cal.set(y, m!! - 1, d); val s = cal.timeInMillis; cal.add(Calendar.DAY_OF_MONTH, 1); longArrayOf(s, cal.timeInMillis) }
                m != null -> { cal.set(y, m - 1, 1); val s = cal.timeInMillis; cal.add(Calendar.MONTH, 1); longArrayOf(s, cal.timeInMillis) }
                else -> { cal.set(y, 0, 1); val s = cal.timeInMillis; cal.add(Calendar.YEAR, 1); longArrayOf(s, cal.timeInMillis) }
            }
        } catch (e: IllegalArgumentException) { null }
    }

    /** Quick date ranges: 0 = today, 1 = last 7 days, 2 = this month, 3 = this year. */
    fun preset(kind: Int, now: Long, zone: TimeZone = TimeZone.getDefault()): LongArray {
        val cal = Calendar.getInstance(zone).apply { timeInMillis = now; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        val dayStart = cal.timeInMillis
        val tomorrow = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
        return when (kind) {
            0 -> longArrayOf(dayStart, tomorrow)
            1 -> longArrayOf((cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -6) }.timeInMillis, tomorrow)
            2 -> longArrayOf((cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis, tomorrow)
            else -> longArrayOf((cal.clone() as Calendar).apply { set(Calendar.DAY_OF_YEAR, 1) }.timeInMillis, tomorrow)
        }
    }

    /** Applies [q] to [rows] (given newest first) and returns the lines in the order the query asks for. */
    fun apply(rows: List<Row>, q: Query, zone: TimeZone = TimeZone.getDefault()): Outcome {
        val word = normalize(q.text)
        val date = if (word.isNotEmpty() && (q.scope == Field.ALL)) parseDate(word, zone) else null
        val out = ArrayList<Row>()
        for (r in rows) {
            if (r.createdAt < q.fromMs || r.createdAt >= q.toMs) continue
            if (q.min != null && (r.value == null || r.value < q.min)) continue
            if (q.max != null && (r.value == null || r.value > q.max)) continue
            when (q.kind) {
                Kind.STARRED -> if (!r.starred) continue
                Kind.PINNED -> if (!r.pinned) continue
                Kind.LOCKED -> if (!r.locked) continue
                Kind.ALL -> {}
            }
            if (word.isNotEmpty()) {
                val hit = when (q.scope) {
                    Field.NAME -> r.name.contains(word)
                    Field.SUBNAME -> r.subnames.contains(word)
                    Field.PLACE -> r.place.contains(word)
                    Field.EXPRESSION -> r.expression.contains(word) || r.result.contains(word)
                    Field.ALL -> (date != null && r.createdAt >= date[0] && r.createdAt < date[1]) ||
                        r.name.contains(word) || r.subnames.contains(word) || r.place.contains(word) ||
                        r.expression.contains(word) || r.result.contains(word)
                }
                if (!hit) continue
            }
            out.add(r)
        }
        val sorted = when (q.sort) {
            Sort.NEWEST -> out.sortedByDescending { it.createdAt }
            Sort.OLDEST -> out.sortedBy { it.createdAt }
            Sort.LARGEST -> out.sortedByDescending { it.value ?: Double.NEGATIVE_INFINITY }
            Sort.SMALLEST -> out.sortedBy { it.value ?: Double.POSITIVE_INFINITY }
        }
        var total = 0.0
        var counted = 0
        for (r in sorted) r.value?.let { total += it; counted++ }
        return Outcome(sorted, sorted.size, total, counted)
    }
}
