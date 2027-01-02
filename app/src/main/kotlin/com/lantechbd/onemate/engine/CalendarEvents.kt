package com.lantechbd.onemate.engine

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * v0.1.451: one entry of the OneMate calendar. It lives in this app only; the calendar of the phone is never read or written.
 * [type] 0 event, 1 birthday, 2 bill, 3 task, 4 note. [day] is the first day (epoch day), [minute] the minute of the day or
 * -1 for the whole day. [repeat] 0 never, 1 day, 2 week, 3 month, 4 year; [by] the calendar a month or year is counted in:
 * 0 English, 1 Bangla, 2 Hijri. [remind] is how many minutes before (-1 = no reminder; for a whole day a number of full days).
 * [done] holds the days on which a bill or a task was ticked.
 */
data class CalEvent(
    val id: Long, val type: Int = 0, val title: String = "", val day: Long = 0L, val minute: Int = -1,
    val repeat: Int = 0, val by: Int = 0, val remind: Int = -1, val colour: Int = 0, val note: String = "",
    val done: List<Long> = emptyList(),
) {
    val first: LocalDate get() = LocalDate.ofEpochDay(day)
    val ticks: Boolean get() = type == 2 || type == 3
}

object CalEvents {
    /** A little more than one year, so every yearly entry (Hijri too) is met. */
    private const val LOOK_AHEAD = 400L
    private const val HEAD = "OneMate calendar 1"

    /** Does [e] fall on [date]? A month that is too short uses its last day. */
    fun occurs(e: CalEvent, date: LocalDate, shift: Int): Boolean {
        val n = date.toEpochDay()
        if (n < e.day) return false
        if (n == e.day) return true
        return when (e.repeat) {
            1 -> true
            2 -> (n - e.day) % 7L == 0L
            3, 4 -> sameDay(e, date, shift)
            else -> false
        }
    }

    private fun sameDay(e: CalEvent, date: LocalDate, shift: Int): Boolean {
        val first = e.first
        return when (e.by) {
            1 -> {
                val a = EverydayMath.bangla(first)
                val b = EverydayMath.bangla(date)
                (e.repeat == 3 || a.month == b.month) && b.day == minOf(a.day, EverydayMath.banglaMonthLength(b.month, b.year))
            }
            2 -> {
                val a = CalendarMath.hijri(first, shift)
                val b = CalendarMath.hijri(date, shift)
                a != null && b != null && (e.repeat == 3 || a.month == b.month) && b.day == minOf(a.day, CalendarMath.hijriMonthLength(b.month, b.year))
            }
            else -> (e.repeat == 3 || first.monthValue == date.monthValue) && date.dayOfMonth == minOf(first.dayOfMonth, date.lengthOfMonth())
        }
    }

    /** The first day on or after [from] on which [e] falls, or null when it is over. */
    fun next(e: CalEvent, from: LocalDate, shift: Int): LocalDate? {
        val start = maxOf(from.toEpochDay(), e.day)
        if (e.repeat == 0) return if (e.day >= from.toEpochDay()) e.first else null
        for (i in 0L..LOOK_AHEAD) {
            val date = LocalDate.ofEpochDay(start + i)
            if (occurs(e, date, shift)) return date
        }
        return null
    }

    /** The last day before [before] on which [e] fell, or null. */
    fun previous(e: CalEvent, before: LocalDate, shift: Int): LocalDate? {
        if (e.repeat == 0) return if (e.day < before.toEpochDay()) e.first else null
        var n = before.toEpochDay() - 1
        val stop = maxOf(e.day, n - LOOK_AHEAD)
        while (n >= stop) {
            val date = LocalDate.ofEpochDay(n)
            if (occurs(e, date, shift)) return date
            n--
        }
        return null
    }

    /** When the reminder for the occurrence on [date] rings; [usual] is the minute of the day used for whole-day entries. */
    fun reminderAt(e: CalEvent, date: LocalDate, usual: Int): LocalDateTime? {
        if (e.remind < 0) return null
        return if (e.minute >= 0) date.atStartOfDay().plusMinutes((e.minute - e.remind).toLong())
        else date.minusDays((e.remind / 1440).toLong()).atStartOfDay().plusMinutes(usual.toLong())
    }

    /** The entries whose reminder rings after [after] and not later than [until], with the day each one is about. */
    fun due(list: List<CalEvent>, after: LocalDateTime, until: LocalDateTime, usual: Int, shift: Int): List<Pair<CalEvent, LocalDate>> =
        list.filter { it.remind >= 0 }.flatMap { e ->
            val out = mutableListOf<Pair<CalEvent, LocalDate>>()
            var date = next(e, after.toLocalDate(), shift)
            val last = until.toLocalDate().plusDays((e.remind / 1440 + 1).toLong())
            while (date != null && !date.isAfter(last)) {
                val at = reminderAt(e, date, usual)
                if (at != null && at.isAfter(after) && !at.isAfter(until) && date.toEpochDay() !in e.done) out.add(e to date)
                date = next(e, date.plusDays(1), shift)
            }
            out
        }

    /** The next moment after [after] at which a reminder of [list] rings, or null. */
    fun nextReminder(list: List<CalEvent>, after: LocalDateTime, usual: Int, shift: Int): LocalDateTime? =
        list.filter { it.remind >= 0 }.mapNotNull { e ->
            var date = next(e, after.toLocalDate(), shift)
            var found: LocalDateTime? = null
            // A few steps are enough: a reminder rings at most seven days before its day
            var steps = 0
            while (date != null && found == null && steps < 12) {
                val at = reminderAt(e, date, usual)
                if (at != null && at.isAfter(after) && date.toEpochDay() !in e.done) found = at
                date = next(e, date.plusDays(1), shift)
                steps++
            }
            found
        }.minOrNull()

    private fun clean(s: String): String = s.replace("\\", "\\\\").replace("\t", "\\t").replace("\r", "").replace("\n", "\\n")

    private fun plain(s: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                i++
                out.append(when (s[i]) { 't' -> '\t'; 'n' -> '\n'; else -> s[i] })
            } else out.append(c)
            i++
        }
        return out.toString()
    }

    /** All entries as text: one line each. Used for saving and for the backup file. */
    fun encode(list: List<CalEvent>): String = (listOf(HEAD) + list.map { e ->
        listOf(e.id, e.type, e.day, e.minute, e.repeat, e.by, e.remind, e.colour, e.done.joinToString(","), clean(e.title), clean(e.note)).joinToString("\t")
    }).joinToString("\n")

    /** Reads the text of [encode]; null when it is not a OneMate calendar file. A broken line is left out. */
    fun decode(text: String): List<CalEvent>? {
        val lines = text.removePrefix("\uFEFF").split("\n")
        if (lines.firstOrNull()?.trim() != HEAD) return null
        return lines.drop(1).mapNotNull { line ->
            val p = line.trimEnd('\r').split("\t")
            if (p.size < 11) return@mapNotNull null
            val id = p[0].toLongOrNull() ?: return@mapNotNull null
            val day = p[2].toLongOrNull() ?: return@mapNotNull null
            // About the years 1900 to 2150
            if (day !in -25567L..65744L) return@mapNotNull null
            fun num(i: Int, range: IntRange, other: Int): Int = (p[i].toIntOrNull() ?: other).let { if (it in range) it else other }
            CalEvent(
                id = id, type = num(1, 0..4, 0), title = plain(p[9]), day = day, minute = num(3, -1..1439, -1), repeat = num(4, 0..4, 0),
                by = num(5, 0..2, 0), remind = num(6, -1..10080, -1), colour = num(7, 0..5, 0), note = plain(p[10]),
                done = p[8].split(",").mapNotNull { it.toLongOrNull() },
            )
        }
    }

    /** [old] with the entries of [new] added; an entry with the same id is replaced. */
    fun merge(old: List<CalEvent>, new: List<CalEvent>): List<CalEvent> {
        val ids = new.map { it.id }.toSet()
        return old.filter { it.id !in ids } + new
    }
}
