package com.lantechbd.onemate.engine

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * v0.1.454 (samples D1 to D10): one alarm. [days]: bit 0 Saturday to bit 6 Friday, 0 = once. [prayer] -1 = at the fixed time
 * [hour]:[minute]; 0 Fajr to 4 Isha and 5 the end of sehri = with that prayer, [shift] minutes before (minus) or after it.
 * [from] is the moment it was switched on: an alarm for once rings at its first time after that.
 */
data class ClockAlarm(
    val id: Int, val hour: Int = 7, val minute: Int = 0, val days: Int = 0, val name: String = "", val tone: String = ClockMath.TONES[0], val toneName: String = "",
    val rise: Boolean = true, val buzz: Boolean = true, val snooze: Int = 10, val sum: Boolean = false, val on: Boolean = true,
    val prayer: Int = -1, val shift: Int = 0, val from: Long = 0L,
)

/** One timer. [end] is the moment it ends while it runs (0 = it stands still and [left] is what remains); [total] and [left] in ms. */
data class ClockTimer(val id: Int, val name: String, val total: Long, val end: Long, val left: Long, val rang: Boolean = false)

/** A city of the world clock. */
class ClockCity(val en: String, val bn: String, val zone: String, val landEn: String, val landBn: String)

object ClockMath {
    /** The own melodies of the app; "phone" is the alarm sound of the phone, and anything with ":" is a sound chosen from the phone. */
    val TONES = listOf("morning", "soft", "bell", "classic", "digital", "birds", "phone")
    const val EVERY_DAY = 127

    /** Bit of a day of the week, Saturday first. [iso] 1 = Monday to 7 = Sunday. */
    fun bit(iso: Int): Int = 1 shl ((iso + 1) % 7)

    /**
     * The next time [a] rings after [now], or null. [prayer] gives the minute of the day of a prayer on a date (it can be less than
     * 0 or more than 1439), or null where the sun does not rise or set.
     */
    fun next(a: ClockAlarm, now: ZonedDateTime, zone: ZoneId = now.zone, prayer: (LocalDate, Int) -> Int?): ZonedDateTime? {
        val here = now.withZoneSameInstant(zone)
        val first = here.toLocalDate()
        for (n in -1L..8L) {
            val date = first.plusDays(n)
            val minute = if (a.prayer < 0) a.hour * 60 + a.minute else (prayer(date, a.prayer) ?: continue) + a.shift
            if (a.days != 0 && a.days and bit(date.dayOfWeek.value) == 0) continue
            // The clock of the wall counts, also on a day when it is moved
            val at = date.plusDays(Math.floorDiv(minute, 1440).toLong()).atTime(Math.floorMod(minute, 1440) / 60, Math.floorMod(minute, 1440) % 60).atZone(zone)
            if (at.isAfter(now)) return at
        }
        return null
    }

    /** "2 h 58 min", over a day "1 day 20 h". */
    fun length(minutes: Long, bn: Boolean): String {
        val m = minutes.coerceAtLeast(0L)
        val d = m / 1440
        val h = m % 1440 / 60
        val r = m % 60
        fun b(x: Long) = x.toString().map { '০' + (it - '0') }.joinToString("")
        return if (bn) listOfNotNull(if (d > 0) b(d) + " দিন" else null, if (h > 0) b(h) + " ঘণ্টা" else null, if (d == 0L && (r > 0 || h == 0L)) b(r) + " মিনিট" else null).joinToString(" ")
        else listOfNotNull(if (d > 0) (if (d == 1L) "1 day" else "$d days") else null, if (h > 0) "$h h" else null, if (d == 0L && (r > 0 || h == 0L)) "$r min" else null).joinToString(" ")
    }

    /** "in 2 h 58 min"; the last minute is called less than a minute. */
    fun until(ms: Long, bn: Boolean): String {
        val m = (ms + 59_999L) / 60_000L
        if (ms < 60_000L) return if (bn) "১ মিনিটের মধ্যে" else "in less than a minute"
        return if (bn) length(m, true) + " পরে" else "in " + length(m, false)
    }

    /** "০২:৪৭" of a timer, with the hours when there are any. */
    fun clock(ms: Long): String {
        val s = (ms + 999L) / 1000L
        return if (s >= 3600) "%d:%02d:%02d".format(java.util.Locale.US, s / 3600, s % 3600 / 60, s % 60) else "%02d:%02d".format(java.util.Locale.US, s / 60, s % 60)
    }

    /** The two parts of a stopwatch time: "02:47" and ".36". */
    fun watch(ms: Long): Pair<String, String> {
        val s = ms / 1000L
        val big = if (s >= 3600) "%d:%02d:%02d".format(java.util.Locale.US, s / 3600, s % 3600 / 60, s % 60) else "%02d:%02d".format(java.util.Locale.US, s / 60, s % 60)
        return big to ".%02d".format(java.util.Locale.US, ms % 1000L / 10L)
    }

    /** "3 h behind", "2 h ahead", with the day when it is another one there. */
    fun gap(zone: String, now: ZonedDateTime, bn: Boolean): String {
        val there = now.withZoneSameInstant(ZoneId.of(zone))
        val m = (there.offset.totalSeconds - now.offset.totalSeconds) / 60
        val day = there.toLocalDate().compareTo(now.toLocalDate())
        val word = if (m == 0) (if (bn) "একই সময়" else "Same time") else length(Math.abs(m).toLong(), bn) + if (bn) (if (m < 0) " পিছিয়ে" else " এগিয়ে") else if (m < 0) " behind" else " ahead"
        return word + if (day == 0) "" else if (bn) (if (day < 0) ", গতকাল" else ", আগামীকাল") else if (day < 0) ", yesterday" else ", tomorrow"
    }

    /** Between eight in the morning and ten at night people are usually awake. */
    fun awake(hour: Int): Boolean = hour in 8..21

    /** The sum that stops an alarm: two numbers that can be multiplied in the head. */
    fun sum(random: Int): Pair<Int, Int> = (3 + Math.floorMod(random, 7)) to (4 + Math.floorMod(random / 7, 6))

    /** The locative of a Bangla place name: রাজশাহীতে, ঢাকায়, সিলেটে. */
    fun inPlace(name: String): String {
        val last = name.lastOrNull() ?: return name
        return when {
            last == 'া' -> name + "য়"
            last in "িীুূৃেোৌৈ" || last in "ইঈউঊএঐ" -> name + "তে"
            name.endsWith("াঁ") -> name + "য়"
            last in "আঅওঔঁ" -> name + "য়ে"
            else -> name + "ে"
        }
    }

    private fun c(en: String, bn: String, zone: String, landEn: String, landBn: String) = ClockCity(en, bn, zone, landEn, landBn)

    /** The cities that can be added, the ones with many Bangladeshis first. */
    val CITIES: List<ClockCity> = listOf(
        c("Makkah", "মক্কা", "Asia/Riyadh", "Saudi Arabia", "সৌদি আরব"), c("Madinah", "মদিনা", "Asia/Riyadh", "Saudi Arabia", "সৌদি আরব"), c("Riyadh", "রিয়াদ", "Asia/Riyadh", "Saudi Arabia", "সৌদি আরব"),
        c("Jeddah", "জেদ্দা", "Asia/Riyadh", "Saudi Arabia", "সৌদি আরব"), c("Dammam", "দাম্মাম", "Asia/Riyadh", "Saudi Arabia", "সৌদি আরব"),
        c("Dubai", "দুবাই", "Asia/Dubai", "UAE", "আরব আমিরাত"), c("Abu Dhabi", "আবুধাবি", "Asia/Dubai", "UAE", "আরব আমিরাত"), c("Sharjah", "শারজাহ", "Asia/Dubai", "UAE", "আরব আমিরাত"),
        c("Doha", "দোহা", "Asia/Qatar", "Qatar", "কাতার"), c("Kuwait City", "কুয়েত সিটি", "Asia/Kuwait", "Kuwait", "কুয়েত"), c("Muscat", "মাস্কাট", "Asia/Muscat", "Oman", "ওমান"), c("Manama", "মানামা", "Asia/Bahrain", "Bahrain", "বাহরাইন"),
        c("Kuala Lumpur", "কুয়ালালামপুর", "Asia/Kuala_Lumpur", "Malaysia", "মালয়েশিয়া"), c("Singapore", "সিঙ্গাপুর", "Asia/Singapore", "Singapore", "সিঙ্গাপুর"),
        c("London", "লন্ডন", "Europe/London", "United Kingdom", "যুক্তরাজ্য"), c("New York", "নিউ ইয়র্ক", "America/New_York", "United States", "যুক্তরাষ্ট্র"), c("Rome", "রোম", "Europe/Rome", "Italy", "ইতালি"), c("Milan", "মিলান", "Europe/Rome", "Italy", "ইতালি"),
        c("Seoul", "সিউল", "Asia/Seoul", "South Korea", "দক্ষিণ কোরিয়া"), c("Tokyo", "টোকিও", "Asia/Tokyo", "Japan", "জাপান"), c("Malé", "মালে", "Indian/Maldives", "Maldives", "মালদ্বীপ"), c("Port Louis", "পোর্ট লুইস", "Indian/Mauritius", "Mauritius", "মরিশাস"),
        c("Dhaka", "ঢাকা", "Asia/Dhaka", "Bangladesh", "বাংলাদেশ"), c("Kolkata", "কলকাতা", "Asia/Kolkata", "India", "ভারত"), c("Delhi", "দিল্লি", "Asia/Kolkata", "India", "ভারত"), c("Mumbai", "মুম্বাই", "Asia/Kolkata", "India", "ভারত"), c("Chennai", "চেন্নাই", "Asia/Kolkata", "India", "ভারত"),
        c("Kathmandu", "কাঠমান্ডু", "Asia/Kathmandu", "Nepal", "নেপাল"), c("Thimphu", "থিম্পু", "Asia/Thimphu", "Bhutan", "ভুটান"), c("Colombo", "কলম্বো", "Asia/Colombo", "Sri Lanka", "শ্রীলঙ্কা"), c("Islamabad", "ইসলামাবাদ", "Asia/Karachi", "Pakistan", "পাকিস্তান"), c("Karachi", "করাচি", "Asia/Karachi", "Pakistan", "পাকিস্তান"),
        c("Kabul", "কাবুল", "Asia/Kabul", "Afghanistan", "আফগানিস্তান"), c("Tehran", "তেহরান", "Asia/Tehran", "Iran", "ইরান"), c("Baghdad", "বাগদাদ", "Asia/Baghdad", "Iraq", "ইরাক"), c("Amman", "আম্মান", "Asia/Amman", "Jordan", "জর্ডান"), c("Beirut", "বৈরুত", "Asia/Beirut", "Lebanon", "লেবানন"),
        c("Jerusalem", "জেরুজালেম", "Asia/Jerusalem", "", ""), c("Istanbul", "ইস্তাম্বুল", "Europe/Istanbul", "Türkiye", "তুরস্ক"), c("Cairo", "কায়রো", "Africa/Cairo", "Egypt", "মিসর"), c("Tripoli", "ত্রিপোলি", "Africa/Tripoli", "Libya", "লিবিয়া"), c("Tunis", "তিউনিস", "Africa/Tunis", "Tunisia", "তিউনিসিয়া"), c("Casablanca", "কাসাব্লাঙ্কা", "Africa/Casablanca", "Morocco", "মরক্কো"),
        c("Nairobi", "নাইরোবি", "Africa/Nairobi", "Kenya", "কেনিয়া"), c("Lagos", "লাগোস", "Africa/Lagos", "Nigeria", "নাইজেরিয়া"), c("Johannesburg", "জোহানেসবার্গ", "Africa/Johannesburg", "South Africa", "দক্ষিণ আফ্রিকা"),
        c("Paris", "প্যারিস", "Europe/Paris", "France", "ফ্রান্স"), c("Berlin", "বার্লিন", "Europe/Berlin", "Germany", "জার্মানি"), c("Madrid", "মাদ্রিদ", "Europe/Madrid", "Spain", "স্পেন"), c("Lisbon", "লিসবন", "Europe/Lisbon", "Portugal", "পর্তুগাল"), c("Athens", "এথেন্স", "Europe/Athens", "Greece", "গ্রিস"),
        c("Amsterdam", "আমস্টারডাম", "Europe/Amsterdam", "Netherlands", "নেদারল্যান্ডস"), c("Brussels", "ব্রাসেলস", "Europe/Brussels", "Belgium", "বেলজিয়াম"), c("Zurich", "জুরিখ", "Europe/Zurich", "Switzerland", "সুইজারল্যান্ড"), c("Vienna", "ভিয়েনা", "Europe/Vienna", "Austria", "অস্ট্রিয়া"), c("Dublin", "ডাবলিন", "Europe/Dublin", "Ireland", "আয়ারল্যান্ড"),
        c("Stockholm", "স্টকহোম", "Europe/Stockholm", "Sweden", "সুইডেন"), c("Oslo", "অসলো", "Europe/Oslo", "Norway", "নরওয়ে"), c("Copenhagen", "কোপেনহেগেন", "Europe/Copenhagen", "Denmark", "ডেনমার্ক"), c("Helsinki", "হেলসিঙ্কি", "Europe/Helsinki", "Finland", "ফিনল্যান্ড"), c("Warsaw", "ওয়ারশ", "Europe/Warsaw", "Poland", "পোল্যান্ড"),
        c("Bucharest", "বুখারেস্ট", "Europe/Bucharest", "Romania", "রোমানিয়া"), c("Budapest", "বুদাপেস্ট", "Europe/Budapest", "Hungary", "হাঙ্গেরি"), c("Zagreb", "জাগরেব", "Europe/Zagreb", "Croatia", "ক্রোয়েশিয়া"), c("Kyiv", "কিয়েভ", "Europe/Kyiv", "Ukraine", "ইউক্রেন"), c("Moscow", "মস্কো", "Europe/Moscow", "Russia", "রাশিয়া"),
        c("Tashkent", "তাশখন্দ", "Asia/Tashkent", "Uzbekistan", "উজবেকিস্তান"), c("Yangon", "ইয়াঙ্গুন", "Asia/Yangon", "Myanmar", "মিয়ানমার"), c("Bangkok", "ব্যাংকক", "Asia/Bangkok", "Thailand", "থাইল্যান্ড"), c("Hanoi", "হ্যানয়", "Asia/Ho_Chi_Minh", "Vietnam", "ভিয়েতনাম"), c("Phnom Penh", "নমপেন", "Asia/Phnom_Penh", "Cambodia", "কম্বোডিয়া"),
        c("Jakarta", "জাকার্তা", "Asia/Jakarta", "Indonesia", "ইন্দোনেশিয়া"), c("Manila", "ম্যানিলা", "Asia/Manila", "Philippines", "ফিলিপাইন"), c("Bandar Seri Begawan", "বন্দর সেরি বেগাওয়ান", "Asia/Brunei", "Brunei", "ব্রুনাই"),
        c("Beijing", "বেইজিং", "Asia/Shanghai", "China", "চীন"), c("Guangzhou", "গুয়াংজু", "Asia/Shanghai", "China", "চীন"), c("Hong Kong", "হংকং", "Asia/Hong_Kong", "Hong Kong", "হংকং"), c("Taipei", "তাইপে", "Asia/Taipei", "Taiwan", "তাইওয়ান"),
        c("Sydney", "সিডনি", "Australia/Sydney", "Australia", "অস্ট্রেলিয়া"), c("Melbourne", "মেলবোর্ন", "Australia/Melbourne", "Australia", "অস্ট্রেলিয়া"), c("Perth", "পার্থ", "Australia/Perth", "Australia", "অস্ট্রেলিয়া"), c("Auckland", "অকল্যান্ড", "Pacific/Auckland", "New Zealand", "নিউজিল্যান্ড"),
        c("Washington", "ওয়াশিংটন", "America/New_York", "United States", "যুক্তরাষ্ট্র"), c("Boston", "বোস্টন", "America/New_York", "United States", "যুক্তরাষ্ট্র"), c("Chicago", "শিকাগো", "America/Chicago", "United States", "যুক্তরাষ্ট্র"), c("Dallas", "ডালাস", "America/Chicago", "United States", "যুক্তরাষ্ট্র"), c("Houston", "হিউস্টন", "America/Chicago", "United States", "যুক্তরাষ্ট্র"),
        c("Denver", "ডেনভার", "America/Denver", "United States", "যুক্তরাষ্ট্র"), c("Los Angeles", "লস অ্যাঞ্জেলেস", "America/Los_Angeles", "United States", "যুক্তরাষ্ট্র"), c("San Francisco", "সান ফ্রান্সিসকো", "America/Los_Angeles", "United States", "যুক্তরাষ্ট্র"), c("Seattle", "সিয়াটল", "America/Los_Angeles", "United States", "যুক্তরাষ্ট্র"), c("Honolulu", "হনলুলু", "Pacific/Honolulu", "United States", "যুক্তরাষ্ট্র"),
        c("Toronto", "টরন্টো", "America/Toronto", "Canada", "কানাডা"), c("Montreal", "মন্ট্রিয়ল", "America/Toronto", "Canada", "কানাডা"), c("Calgary", "ক্যালগেরি", "America/Edmonton", "Canada", "কানাডা"), c("Vancouver", "ভ্যাঙ্কুভার", "America/Vancouver", "Canada", "কানাডা"),
        c("Mexico City", "মেক্সিকো সিটি", "America/Mexico_City", "Mexico", "মেক্সিকো"), c("São Paulo", "সাও পাওলো", "America/Sao_Paulo", "Brazil", "ব্রাজিল"), c("Buenos Aires", "বুয়েনস আইরেস", "America/Argentina/Buenos_Aires", "Argentina", "আর্জেন্টিনা"),
    )
    val FIRST_CITIES = listOf("Makkah", "Dubai", "London", "New York", "Kuala Lumpur")
    fun city(en: String): ClockCity? = CITIES.firstOrNull { it.en == en }
}
