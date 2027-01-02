package com.lantechbd.onemate.engine

import java.time.LocalDate

/**
 * v0.1.451: one holiday. [kind] P = general holiday, E = by executive order, O = optional. [group] says who it is for:
 * 0 everybody, 1 Muslim, 2 Hindu, 3 Christian, 4 Buddhist, 5 ethnic minorities, 6 the three hill districts only.
 * [moon] marks the dates that depend on the moon.
 */
data class Holiday(val date: LocalDate, val kind: Char, val group: Int, val moon: Boolean, val en: String, val bn: String) {
    /** A day off in the whole country. */
    val national: Boolean get() = kind != 'O' && group == 0
}

/** The holiday lists of Bangladesh. The built-in list can be replaced or extended by a newer one in the same form (see CalendarOnline). */
object Holidays {
    /** Year 2027: notification of the Ministry of Public Administration, 5 November 2026. Form: date|kind|group|moon|English|Bangla. */
    const val BUILT_IN = """
2027-01-24|E|0|1|Shab-e-Barat|শবে বরাত
2027-02-21|P|0|0|Language Martyrs' Day|শহীদ দিবস ও আন্তর্জাতিক মাতৃভাষা দিবস
2027-03-05|P|0|0|Jumatul Bida|জুমাতুল বিদা
2027-03-07|E|0|1|Shab-e-Qadr|শবে কদর
2027-03-08|E|0|1|Eid-ul-Fitr holiday|ঈদুল ফিতরের ছুটি
2027-03-09|E|0|1|Eid-ul-Fitr holiday|ঈদুল ফিতরের ছুটি
2027-03-10|P|0|1|Eid-ul-Fitr|ঈদুল ফিতর
2027-03-11|E|0|1|Eid-ul-Fitr holiday|ঈদুল ফিতরের ছুটি
2027-03-12|E|0|1|Eid-ul-Fitr holiday|ঈদুল ফিতরের ছুটি
2027-03-26|P|0|0|Independence Day|স্বাধীনতা ও জাতীয় দিবস
2027-04-13|P|6|0|Chaitra Sankranti|চৈত্র সংক্রান্তি
2027-04-14|E|0|0|Bangla New Year|বাংলা নববর্ষ
2027-05-01|P|0|0|May Day|মে দিবস
2027-05-15|E|0|1|Eid-ul-Azha holiday|ঈদুল আজহার ছুটি
2027-05-16|E|0|1|Eid-ul-Azha holiday|ঈদুল আজহার ছুটি
2027-05-17|P|0|1|Eid-ul-Azha|ঈদুল আজহা
2027-05-18|E|0|1|Eid-ul-Azha holiday|ঈদুল আজহার ছুটি
2027-05-19|E|0|1|Eid-ul-Azha holiday|ঈদুল আজহার ছুটি
2027-05-20|E|0|1|Eid-ul-Azha holiday|ঈদুল আজহার ছুটি
2027-05-20|P|0|1|Buddha Purnima|বুদ্ধ পূর্ণিমা
2027-06-16|E|0|1|Ashura|আশুরা
2027-08-05|P|0|0|July Mass Uprising Day|জুলাই গণঅভ্যুত্থান দিবস
2027-08-15|P|0|1|Eid-e-Miladunnabi|ঈদে মিলাদুন্নবী (সা.)
2027-08-25|P|0|0|Janmashtami|জন্মাষ্টমী
2027-10-09|E|0|0|Durga Puja (Navami)|দুর্গাপূজা (নবমী)
2027-10-10|P|0|0|Durga Puja (Dashami)|দুর্গাপূজা (বিজয়া দশমী)
2027-11-07|P|0|0|Revolution and Solidarity Day|জাতীয় বিপ্লব ও সংহতি দিবস
2027-12-16|P|0|0|Victory Day|বিজয় দিবস
2027-12-25|P|0|0|Christmas Day|বড়দিন
2027-01-06|O|1|1|Shab-e-Meraj|শবে মেরাজ
2027-03-13|O|1|1|Eid-ul-Fitr, third day after|ঈদুল ফিতরের পরের তৃতীয় দিন
2027-05-21|O|1|1|Eid-ul-Azha, fourth day after|ঈদুল আজহার পরের চতুর্থ দিন
2027-07-28|O|1|1|Akheri Chahar Somba|আখেরি চাহার সোম্বা
2027-09-13|O|1|1|Fateha-i-Yazdaham|ফাতেহা-ই-ইয়াজদাহম
2027-12-26|O|1|1|Shab-e-Meraj|শবে মেরাজ
2027-02-11|O|2|0|Saraswati Puja|সরস্বতী পূজা
2027-03-06|O|2|0|Shivaratri Brata|শিবরাত্রি ব্রত
2027-03-22|O|2|0|Dol Jatra|দোলযাত্রা
2027-04-04|O|2|0|Harichand Thakur's Day|হরিচাঁদ ঠাকুরের আবির্ভাব
2027-09-30|O|2|0|Mahalaya|মহালয়া
2027-10-07|O|2|0|Durga Puja (Saptami)|দুর্গাপূজা (সপ্তমী)
2027-10-08|O|2|0|Durga Puja (Ashtami)|দুর্গাপূজা (অষ্টমী)
2027-10-14|O|2|0|Lakshmi Puja|লক্ষ্মীপূজা
2027-10-28|O|2|0|Shyama Puja|শ্যামাপূজা
2027-01-01|O|3|0|English New Year|ইংরেজি নববর্ষ
2027-02-10|O|3|0|Ash Wednesday|ভস্ম বুধবার
2027-03-25|O|3|0|Maundy Thursday|পুণ্য বৃহস্পতিবার
2027-03-26|O|3|0|Good Friday|পুণ্য শুক্রবার
2027-03-27|O|3|0|Holy Saturday|পুণ্য শনিবার
2027-03-28|O|3|0|Easter Sunday|ইস্টার সানডে
2027-12-24|O|3|0|Christmas, day before|বড়দিনের আগের দিন
2027-12-26|O|3|0|Christmas, day after|বড়দিনের পরের দিন
2027-02-20|O|4|1|Magha Purnima|মাঘী পূর্ণিমা
2027-04-13|O|4|0|Chaitra Sankranti|চৈত্র সংক্রান্তি
2027-05-19|O|4|0|Buddha Purnima, day before|বুদ্ধ পূর্ণিমার আগের দিন
2027-05-21|O|4|0|Buddha Purnima, day after|বুদ্ধ পূর্ণিমার পরের দিন
2027-07-18|O|4|1|Ashari Purnima|আষাঢ়ী পূর্ণিমা
2027-09-15|O|4|1|Madhu Purnima|মধু পূর্ণিমা
2027-10-14|O|4|1|Prabarana Purnima|প্রবারণা পূর্ণিমা
2027-04-12|O|5|0|Baisabi and similar festivals|বৈসাবি ও অনুরূপ উৎসব
2027-04-15|O|5|0|Baisabi and similar festivals|বৈসাবি ও অনুরূপ উৎসব
"""

    /** Reads a list; a broken line is left out. Sorted by date, holidays for everybody first. */
    fun parse(text: String): List<Holiday> = text.lineSequence().mapNotNull { line ->
        val p = line.trim().split("|")
        if (p.size < 6) return@mapNotNull null
        val date = try { LocalDate.parse(p[0].trim()) } catch (e: Exception) { return@mapNotNull null }
        val kind = p[1].trim().firstOrNull() ?: return@mapNotNull null
        if (kind != 'P' && kind != 'E' && kind != 'O') return@mapNotNull null
        Holiday(date, kind, p[2].trim().toIntOrNull() ?: 0, p[3].trim() == "1", p[4].trim(), p[5].trim())
    }.sortedWith(compareBy({ it.date }, { "PEO".indexOf(it.kind) }, { it.group })).toList()

    /** The built-in list with the years of [newer] put in place of its own. */
    fun merge(newer: List<Holiday>): List<Holiday> {
        val years = newer.map { it.date.year }.toSet()
        return (parse(BUILT_IN).filter { it.date.year !in years } + newer).sortedBy { it.date }
    }

    /**
     * v0.1.454: the public holidays that fall on the same date every year, for a year without an official list yet. They are only
     * used to colour the days of the month page; the Holidays page shows the official lists alone.
     */
    fun fixed(year: Int): List<Holiday> = if (year < 1972) emptyList() else parse(
        "$year-02-21|P|0|0|Language Martyrs' Day|শহীদ দিবস ও আন্তর্জাতিক মাতৃভাষা দিবস\n$year-03-26|P|0|0|Independence Day|স্বাধীনতা ও জাতীয় দিবস\n$year-04-14|E|0|0|Bangla New Year|বাংলা নববর্ষ\n" +
            "$year-05-01|P|0|0|May Day|মে দিবস\n$year-12-16|P|0|0|Victory Day|বিজয় দিবস\n$year-12-25|P|0|0|Christmas Day|বড়দিন",
    )

    /** Days from [from] up to (not including) [to]: all days, days of the weekend, and the days left after weekends and national holidays. */
    fun workingDays(from: LocalDate, to: LocalDate, weekend: Set<Int>, list: List<Holiday>): Triple<Int, Int, Int> {
        val off = list.filter { it.national }.map { it.date }.toSet()
        var all = 0
        var ends = 0
        var work = 0
        var day = from
        while (day.isBefore(to)) {
            all++
            if (day.dayOfWeek.value in weekend) ends++ else if (day !in off) work++
            day = day.plusDays(1)
        }
        return Triple(all, ends, work)
    }
}
