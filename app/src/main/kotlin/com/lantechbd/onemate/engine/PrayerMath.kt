package com.lantechbd.onemate.engine

import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** v0.1.452: the angles of the sun below the horizon at Fajr and Isha; [ishaMinutes] is used in place of the angle when it is not 0. */
class PrayerMethod(val en: String, val bn: String, val fajr: Double, val isha: Double, val ishaMinutes: Int = 0)

/** The times of one day as minutes after midnight, in the order Fajr, sunrise, Dhuhr, Asr, Maghrib, Isha. */
class PrayerDay(val minutes: IntArray) {
    val fajr: Int get() = minutes[0]
    val sunrise: Int get() = minutes[1]
    val dhuhr: Int get() = minutes[2]
    val asr: Int get() = minutes[3]
    val maghrib: Int get() = minutes[4]
    val isha: Int get() = minutes[5]
}

/**
 * v0.1.452: prayer times from the place of the sun, the qibla and distances. Everything works without the internet.
 * Dhuhr, Maghrib and the end of sehri are rounded to the safe side; the other times to the nearest minute.
 */
object PrayerMath {
    const val KAABA_LAT = 21.4225
    const val KAABA_LON = 39.8262

    val METHODS: List<PrayerMethod> = listOf(
        PrayerMethod("Bangladesh, Karachi", "বাংলাদেশ, করাচি", 18.0, 18.0),
        PrayerMethod("Muslim World League", "মুসলিম ওয়ার্ল্ড লিগ", 18.0, 17.0),
        PrayerMethod("Makkah (Umm al-Qura)", "মক্কা (উম্মুল কুরা)", 18.5, 0.0, 90),
        PrayerMethod("Egypt", "মিসর", 19.5, 17.5),
        PrayerMethod("North America (ISNA)", "উত্তর আমেরিকা (ISNA)", 15.0, 15.0),
    )

    private fun rad(d: Double) = Math.toRadians(d)
    private fun deg(r: Double) = Math.toDegrees(r)
    private fun turn(x: Double, by: Double): Double = ((x % by) + by) % by

    /** The declination of the sun in degrees and the equation of time in hours, for a Julian date. */
    private fun sun(jd: Double): DoubleArray {
        val d = jd - 2451545.0
        val g = turn(357.529 + 0.98560028 * d, 360.0)
        val q = turn(280.459 + 0.98564736 * d, 360.0)
        val l = turn(q + 1.915 * sin(rad(g)) + 0.020 * sin(rad(2 * g)), 360.0)
        val e = 23.439 - 0.00000036 * d
        val ra = turn(deg(atan2(cos(rad(e)) * sin(rad(l)), cos(rad(l)))) / 15.0, 24.0)
        return doubleArrayOf(deg(asin(sin(rad(e)) * sin(rad(l)))), turn(q / 15.0 - ra + 12.0, 24.0) - 12.0)
    }

    /**
     * The times as hours with fractions, for a place and its hours ahead of UTC. [asr] is 1 when Asr begins at a shadow equal to the
     * height, 2 when it begins at twice the height (the shadow of noon is added in both). Far in the north or south the night can
     * be too light for Fajr and Isha; then a seventh of the night is used.
     */
    fun raw(date: LocalDate, lat: Double, lon: Double, zone: Double, method: PrayerMethod, asr: Int): DoubleArray {
        val jd = date.toEpochDay() + 2440587.5 - lon / 360.0
        fun noon(t: Double) = 12.0 - sun(jd + t / 24.0)[1]
        // Hours from noon until the sun is [angle] degrees below the horizon (NaN when it never gets there)
        fun arc(angle: Double, t: Double): Double {
            val dec = sun(jd + t / 24.0)[0]
            val c = (-sin(rad(angle)) - sin(rad(dec)) * sin(rad(lat))) / (cos(rad(dec)) * cos(rad(lat)))
            return if (abs(c) > 1.0) Double.NaN else deg(acos(c)) / 15.0
        }
        val dec = sun(jd + 13.0 / 24.0)[0]
        val asrAngle = -deg(atan(1.0 / (asr + tan(rad(abs(lat - dec))))))
        val off = zone - lon / 15.0
        val rise = noon(6.0) - arc(0.833, 6.0)
        val set = noon(18.0) + arc(0.833, 18.0)
        val night = 24.0 - set + rise
        val fajr = (noon(5.0) - arc(method.fajr, 5.0)).let { if (it.isNaN()) rise - night / 7.0 else it }
        val isha = if (method.ishaMinutes > 0) set + method.ishaMinutes / 60.0 else (noon(18.0) + arc(method.isha, 18.0)).let { if (it.isNaN()) set + night / 7.0 else it }
        return doubleArrayOf(fajr + off, rise + off, noon(12.0) + off, noon(13.0) + arc(asrAngle, 13.0) + off, set + off, isha + off)
    }

    /** The times of a day, or null where the sun does not rise or set on that day. */
    fun day(date: LocalDate, lat: Double, lon: Double, zone: Double, method: PrayerMethod, asr: Int): PrayerDay? {
        val r = raw(date, lat, lon, zone, method, asr)
        if (r.any { it.isNaN() }) return null
        fun near(h: Double) = Math.round(h * 60.0).toInt()
        fun up(h: Double) = ceil(h * 60.0 - 0.02).toInt()
        fun down(h: Double) = floor(h * 60.0 + 0.02).toInt()
        return PrayerDay(intArrayOf(near(r[0]), down(r[1]), up(r[2]), near(r[3]), up(r[4]), near(r[5])))
    }

    /**
     * The end of sehri and the iftar of a day. [official] gives the times as in the yearly table of the Islamic Foundation
     * (checked with its table of 2026: iftar comes about two minutes after the sunset); otherwise sehri ends at dawn and
     * iftar is at the sunset.
     */
    fun fast(date: LocalDate, lat: Double, lon: Double, zone: Double, method: PrayerMethod, official: Boolean): Pair<Int, Int>? {
        val r = raw(date, lat, lon, zone, method, 1)
        if (r.any { it.isNaN() }) return null
        return if (official) Math.round(r[0] * 60.0 - 0.87).toInt() to Math.round(r[4] * 60.0 + 1.8).toInt()
        else floor(r[0] * 60.0 + 0.02).toInt() to ceil(r[4] * 60.0 - 0.02).toInt()
    }

    /** The direction of the Kaaba in degrees from the true north, clockwise. */
    fun qibla(lat: Double, lon: Double): Double {
        val d = rad(KAABA_LON - lon)
        return turn(deg(atan2(sin(d), cos(rad(lat)) * tan(rad(KAABA_LAT)) - sin(rad(lat)) * cos(d))), 360.0)
    }

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val a = sin(rad(lat2 - lat1) / 2).let { it * it } + cos(rad(lat1)) * cos(rad(lat2)) * sin(rad(lon2 - lon1) / 2).let { it * it }
        return 2 * 6371.0088 * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /** How far to turn from [heading] to [target]: -180 to 180, a minus sign means to the left. */
    fun turnBy(heading: Double, target: Double): Double = turn(target - heading + 180.0, 360.0) - 180.0
}

/** v0.1.452: the yearly zakat on gold, silver, cash and trade goods. Weights are in grams, prices for one gram. */
object ZakatMath {
    /** One bhori in grams. */
    const val BHORI = 11.664

    /** The weights of 200 dirhams of silver and 20 dinars of gold: 52.5 and 7.5 bhori, or 595 and 85 grams. Both reckonings are in use. */
    val SILVER = doubleArrayOf(612.36, 595.0)
    val GOLD = doubleArrayOf(87.48, 85.0)

    class Result(val wealth: Double, val nisab: Double, val due: Double) { val reached: Boolean get() = nisab > 0.0 && wealth >= nisab }

    fun count(goldGrams: Double, goldPrice: Double, silverGrams: Double, silverPrice: Double, cash: Double, goods: Double, owed: Double, debts: Double, bySilver: Boolean, weight: Int): Result {
        val wealth = goldGrams * goldPrice + silverGrams * silverPrice + cash + goods + owed - debts
        val nisab = if (bySilver) SILVER[weight] * silverPrice else GOLD[weight] * goldPrice
        return Result(wealth, nisab, if (nisab > 0.0 && wealth >= nisab) wealth * 0.025 else 0.0)
    }
}

/** v0.1.452: a day of the Islamic year that the Quran or sahih hadith speaks of. [src] as in [IslamText.src], "" for none. */
class IslamDay(val date: LocalDate, val en: String, val bn: String, val underEn: String, val underBn: String, val src: String)

object IslamDays {
    private class Fixed(val day: Int, val month: Int, val en: String, val bn: String, val src: String, val underEn: String = "", val underBn: String = "")

    /** Months count from 0 (Muharram). */
    private val FIXED = listOf(
        Fixed(9, 0, "Fasting the day before Ashura", "আশুরার আগের দিনের রোজা", "M1134"),
        Fixed(10, 0, "Ashura, fasting", "আশুরা, রোজা", "M1162"),
        Fixed(1, 8, "Ramadan begins", "রমজান শুরু", "Q2:185"),
        Fixed(20, 8, "Laylatul Qadr: odd nights of the last ten, from this evening", "লাইলাতুল কদর: শেষ দশকের বিজোড় রাত, এই সন্ধ্যা থেকে", "B2017"),
        Fixed(1, 9, "Eid-ul-Fitr", "ঈদুল ফিতর", "", "1 Shawwal", "১ শাওয়াল"),
        Fixed(2, 9, "Six fasts of Shawwal can begin", "শাওয়ালের ছয় রোজা শুরু করা যায়", "M1164"),
        Fixed(1, 11, "First ten days of Dhu al-Hijjah", "জিলহজের প্রথম দশ দিন", "B969"),
        Fixed(9, 11, "Day of Arafah, fasting", "আরাফার দিন, রোজা", "M1162"),
        Fixed(10, 11, "Eid-ul-Azha", "ঈদুল আজহা", "", "10 Dhu al-Hijjah", "১০ জিলহজ"),
    )

    /** The days of the coming twelve months, the nearest first. [shift] as in [CalendarMath.hijri]. */
    fun coming(today: LocalDate, shift: Int): List<IslamDay> {
        val now = CalendarMath.hijri(today, shift) ?: return emptyList()
        return (now.year..now.year + 1).flatMap { year ->
            FIXED.mapNotNull { f -> CalendarMath.fromHijri(f.day, f.month, year, shift)?.let { IslamDay(it, f.en, f.bn, f.underEn, f.underBn, f.src) } }
        }.filter { !it.date.isBefore(today) && it.date.isBefore(today.plusDays(355)) }.sortedBy { it.date }
    }

    /** The first day of the Ramadan that is on now or comes next, its Hijri year and its length. */
    fun ramadan(today: LocalDate, shift: Int): Triple<LocalDate, Int, Int>? {
        val now = CalendarMath.hijri(today, shift) ?: return null
        val year = if (now.month > 8) now.year + 1 else now.year
        val first = CalendarMath.fromHijri(1, 8, year, shift) ?: return null
        return Triple(first, year, CalendarMath.hijriMonthLength(8, year))
    }
}
