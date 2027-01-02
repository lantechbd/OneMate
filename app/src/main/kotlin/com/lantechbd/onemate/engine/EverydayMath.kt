package com.lantechbd.onemate.engine

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Pure calculations of the Everyday tools (no Android types, so they can be tested on a computer). */
object EverydayMath {
    val BANGLA_MONTHS_BN = listOf("বৈশাখ", "জ্যৈষ্ঠ", "আষাঢ়", "শ্রাবণ", "ভাদ্র", "আশ্বিন", "কার্তিক", "অগ্রহায়ণ", "পৌষ", "মাঘ", "ফাল্গুন", "চৈত্র")
    val BANGLA_MONTHS_EN = listOf("Boishakh", "Joishtho", "Ashar", "Srabon", "Bhadro", "Ashwin", "Kartik", "Agrahayan", "Poush", "Magh", "Falgun", "Choitro")

    /** A Bangla date: [month] is 0 for Boishakh. */
    data class BanglaDate(val day: Int, val month: Int, val year: Int)

    /**
     * Days of a month of the official Bangladesh calendar ([month] 0 = Boishakh). From 1426 (2019) the first six months have
     * 31 days and Falgun 29 (30 in a leap year); before that the first five had 31 and Falgun 30 (31 in a leap year).
     */
    fun banglaMonthLength(month: Int, year: Int): Int {
        // Falgun falls in the next Gregorian year
        val leap = LocalDate.of(year + 594, 1, 1).isLeapYear
        return if (year >= 1426) when {
            month <= 5 -> 31
            month == 10 -> if (leap) 30 else 29
            else -> 30
        } else when {
            month <= 4 -> 31
            month == 10 -> if (leap) 31 else 30
            else -> 30
        }
    }

    /** The Bangla date of the official Bangladesh calendar: 1 Boishakh is 14 April. */
    fun bangla(date: LocalDate): BanglaDate {
        val start = if (date.monthValue > 4 || (date.monthValue == 4 && date.dayOfMonth >= 14)) date.year else date.year - 1
        val year = start - 593
        var left = ChronoUnit.DAYS.between(LocalDate.of(start, 4, 14), date).toInt()
        var month = 0
        while (month < 11 && left >= banglaMonthLength(month, year)) { left -= banglaMonthLength(month, year); month++ }
        return BanglaDate(left + 1, month, year)
    }

    /** Price after [percent] off, the money saved, and the share of one of [people]. Null when the input makes no sense. */
    fun discount(price: Double, percent: Double, people: Int): Triple<Double, Double, Double>? {
        if (price < 0.0 || percent < 0.0 || percent > 100.0 || people < 1) return null
        val saved = price * percent / 100.0
        val pay = price - saved
        return Triple(pay, saved, pay / people)
    }

    /** "01:02:03" or "02:03", with hundredths when [hundredths] is true. */
    fun clockText(ms: Long, hundredths: Boolean = false): String {
        val t = ms.coerceAtLeast(0L)
        val h = t / 3_600_000L
        val m = t / 60_000L % 60L
        val s = t / 1000L % 60L
        fun two(v: Long) = v.toString().padStart(2, '0')
        val base = if (h > 0L) two(h) + ":" + two(m) + ":" + two(s) else two(m) + ":" + two(s)
        return if (hundredths) base + "." + two(t / 10L % 100L) else base
    }
}
