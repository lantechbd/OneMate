package com.lantechbd.onemate.engine

import java.time.LocalDate

/** v0.1.451: Bangla and Hijri dates in both directions (no Android types, so it can be tested on a computer). */
object CalendarMath {
    /** A Hijri date: [month] is 0 for Muharram. */
    data class HijriDate(val day: Int, val month: Int, val year: Int)

    const val HIJRI_FIRST_YEAR = 1365
    const val HIJRI_LAST_YEAR = 1500

    /** The first day of the table: 1 Muharram of [HIJRI_FIRST_YEAR] in the Umm al-Qura calendar. */
    private val HIJRI_START: Long = LocalDate.of(1945, 12, 5).toEpochDay()

    /** One number for each year of the table: bit m is set when month m has 30 days (Umm al-Qura calendar). */
    private val LONG_MONTHS = intArrayOf(
        0xd55, 0x555, 0x555, 0xd55, 0x6d5, 0x555, 0xea5, 0xd2a, 0xaaa, 0xcd5, 0x655, 0x572, 0xda9, 0x555, 0xaaa, 0x555,
        0x52d, 0xa6d, 0x55a, 0x555, 0x74d, 0xd53, 0xd54, 0x556, 0xd55, 0x2d5, 0xd55, 0xd54, 0xd45, 0x655, 0x52d, 0xa5d,
        0x55a, 0xad5, 0x6aa, 0xd4b, 0x52a, 0xa57, 0x4ae, 0x976, 0x56c, 0xb55, 0xaaa, 0xa55, 0x4ad, 0x95d, 0x2da, 0x5d9,
        0xdb2, 0xba4, 0xb4a, 0xa55, 0x2b5, 0x575, 0xb6a, 0xbd2, 0xbc4, 0xb89, 0xa95, 0x52d, 0x5ad, 0xb6a, 0x6d4, 0xdc9,
        0xd92, 0xaa6, 0x956, 0x2ae, 0x56d, 0x36a, 0xb55, 0xaaa, 0x94d, 0x49d, 0x95d, 0x2ba, 0x5b5, 0x5aa, 0xd55, 0xa9a,
        0x92e, 0x26e, 0x55d, 0xada, 0x6d4, 0x6a5, 0x54b, 0xa97, 0x54e, 0xaae, 0x5ac, 0xba9, 0xd92, 0xb25, 0x64b, 0xcab,
        0x55a, 0xb55, 0x6d2, 0xea5, 0xe4a, 0xa95, 0x52d, 0xaad, 0x36c, 0x759, 0x6d2, 0x695, 0x52d, 0xa5b, 0x4ba, 0x9ba,
        0x3b4, 0xb69, 0xb52, 0xaa6, 0x4b6, 0x96d, 0x2ec, 0x6d9, 0xeb2, 0xd54, 0xd2a, 0xa56, 0x4ae, 0x96d, 0xd6a, 0xb54,
        0xb29, 0xa93, 0x52b, 0xa57, 0x536, 0xab5, 0x6aa, 0xe93,
    )

    /** The first day of every month, as epoch days; the last entry is the day after the table. */
    private val STARTS: LongArray by lazy {
        val out = LongArray(LONG_MONTHS.size * 12 + 1)
        var day = HIJRI_START
        for (i in 0 until LONG_MONTHS.size * 12) {
            out[i] = day
            day += if ((LONG_MONTHS[i / 12] shr (i % 12)) and 1 == 1) 30 else 29
        }
        out[out.size - 1] = day
        out
    }

    /** The Hijri date, moved by [shift] days (-1: one day behind Umm al-Qura, the usual case in Bangladesh); null outside the table. */
    fun hijri(date: LocalDate, shift: Int): HijriDate? {
        val day = date.toEpochDay() + shift
        if (day < STARTS[0] || day >= STARTS[STARTS.size - 1]) return null
        var low = 0
        var high = STARTS.size - 2
        while (low < high) {
            val mid = (low + high + 1) / 2
            if (STARTS[mid] <= day) low = mid else high = mid - 1
        }
        return HijriDate((day - STARTS[low]).toInt() + 1, low % 12, HIJRI_FIRST_YEAR + low / 12)
    }

    fun hijriMonthLength(month: Int, year: Int): Int {
        if (month !in 0..11 || year !in HIJRI_FIRST_YEAR..HIJRI_LAST_YEAR) return 30
        return if ((LONG_MONTHS[year - HIJRI_FIRST_YEAR] shr month) and 1 == 1) 30 else 29
    }

    /** The English date of a Hijri date; null when there is no such day. */
    fun fromHijri(day: Int, month: Int, year: Int, shift: Int): LocalDate? {
        if (month !in 0..11 || year !in HIJRI_FIRST_YEAR..HIJRI_LAST_YEAR || day < 1 || day > hijriMonthLength(month, year)) return null
        return LocalDate.ofEpochDay(STARTS[(year - HIJRI_FIRST_YEAR) * 12 + month] + day - 1 - shift)
    }

    /** The English date of a Bangla date ([month] 0 = Boishakh); null when there is no such day. */
    fun fromBangla(day: Int, month: Int, year: Int): LocalDate? {
        if (month !in 0..11 || day < 1 || day > EverydayMath.banglaMonthLength(month, year)) return null
        var left = day - 1
        for (m in 0 until month) left += EverydayMath.banglaMonthLength(m, year)
        return LocalDate.of(year + 593, 4, 14).plusDays(left.toLong())
    }
}
