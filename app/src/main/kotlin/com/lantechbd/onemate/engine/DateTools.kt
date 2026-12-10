package com.lantechbd.onemate.engine

import java.math.BigDecimal

/** Calendar calculations for the Date tool, done with whole-day numbers (no time zones). */
object DateTools {
    private fun fail(note: String) = EqResult(emptyList(), note)

    /** Day number of a date in the proleptic Gregorian calendar (Julian day count). */
    fun dayNumber(y: Int, m: Int, d: Int): Long {
        val a = (14 - m) / 12
        val yy = y + 4800 - a
        val mm = m + 12 * a - 3
        return d + (153L * mm + 2) / 5 + 365L * yy + yy / 4 - yy / 100 + yy / 400 - 32045
    }

    fun isLeap(y: Int) = (y % 4 == 0 && y % 100 != 0) || y % 400 == 0

    fun daysIn(y: Int, m: Int) = when (m) { 2 -> if (isLeap(y)) 29 else 28; 4, 6, 9, 11 -> 30; else -> 31 }

    /** Date of a day number as (year, month, day). */
    fun fromDayNumber(jdn: Long): Triple<Int, Int, Int> {
        val a = jdn + 32044
        val b = (4 * a + 3) / 146097
        val c = a - 146097 * b / 4
        val d = (4 * c + 3) / 1461
        val e = c - 1461 * d / 4
        val m = (5 * e + 2) / 153
        val day = (e - (153 * m + 2) / 5 + 1).toInt()
        val month = (m + 3 - 12 * (m / 10)).toInt()
        val year = (100 * b + d - 4800 + m / 10).toInt()
        return Triple(year, month, day)
    }

    private val NAMES = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    fun weekdayName(jdn: Long): String = NAMES[Math.floorMod(jdn, 7L).toInt()]

    private fun valid(v: List<BigDecimal>, from: Int): Boolean {
        val y = v[from].toInt(); val m = v[from + 1].toInt(); val d = v[from + 2].toInt()
        return y in 1..9999 && m in 1..12 && d in 1..daysIn(y, m)
    }

    private fun dateText(t: Triple<Int, Int, Int>) = "%02d-%02d-%04d".format(t.third, t.second, t.first)

    /** Days between two dates (v = d1, m1, y1, d2, m2, y2). */
    fun between(v: List<BigDecimal>): EqResult {
        val a = listOf(v[2], v[1], v[0]); val b = listOf(v[5], v[4], v[3])
        if (!valid(a, 0) || !valid(b, 0)) return fail("A date is not valid")
        val j1 = dayNumber(a[0].toInt(), a[1].toInt(), a[2].toInt())
        val j2 = dayNumber(b[0].toInt(), b[1].toInt(), b[2].toInt())
        val days = j2 - j1
        val weeks = days / 7
        return EqResult(listOf(
            ToolFmt.row("Days", BigDecimal(days)),
            ToolFmt.note("Weeks", "$weeks weeks ${Math.abs(days % 7)} days"),
        ), null)
    }

    /** A date plus or minus days (v = d, m, y, days). */
    fun addDays(v: List<BigDecimal>): EqResult {
        val a = listOf(v[2], v[1], v[0])
        if (!valid(a, 0)) return fail("The date is not valid")
        val j = dayNumber(a[0].toInt(), a[1].toInt(), a[2].toInt()) + v[3].toLong()
        val t = fromDayNumber(j)
        return EqResult(listOf(ToolFmt.note("Date", dateText(t)), ToolFmt.note("Day", weekdayName(j))), null)
    }

    /** Weekday of a date (v = d, m, y). */
    fun weekday(v: List<BigDecimal>): EqResult {
        val a = listOf(v[2], v[1], v[0])
        if (!valid(a, 0)) return fail("The date is not valid")
        val j = dayNumber(a[0].toInt(), a[1].toInt(), a[2].toInt())
        val start = dayNumber(a[0].toInt(), 1, 1)
        return EqResult(listOf(ToolFmt.note("Day", weekdayName(j)), ToolFmt.row("Day of year", BigDecimal(j - start + 1)), ToolFmt.note("Leap year", if (isLeap(a[0].toInt())) "Yes" else "No")), null)
    }

    /** Age from a birth date to another date (v = d, m, y of birth, d, m, y of today). */
    fun age(v: List<BigDecimal>): EqResult {
        val b = listOf(v[2], v[1], v[0]); val t = listOf(v[5], v[4], v[3])
        if (!valid(b, 0) || !valid(t, 0)) return fail("A date is not valid")
        var y = t[0].toInt() - b[0].toInt()
        var m = t[1].toInt() - b[1].toInt()
        var d = t[2].toInt() - b[2].toInt()
        if (d < 0) { m -= 1; val pm = if (t[1].toInt() == 1) 12 else t[1].toInt() - 1; d += daysIn(if (pm == 12) t[0].toInt() - 1 else t[0].toInt(), pm) }
        if (m < 0) { y -= 1; m += 12 }
        if (y < 0) return fail("The birth date is after the other date")
        val total = dayNumber(t[0].toInt(), t[1].toInt(), t[2].toInt()) - dayNumber(b[0].toInt(), b[1].toInt(), b[2].toInt())
        return EqResult(listOf(ToolFmt.note("Age", "$y years $m months $d days"), ToolFmt.row("Total days", BigDecimal(total))), null)
    }
}
