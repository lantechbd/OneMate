package com.lantechbd.onemate.data

import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.Districts
import com.lantechbd.onemate.engine.PrayerDay
import com.lantechbd.onemate.engine.PrayerMath
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * v0.1.452: the choices of the Islam page. [ready] is false until the two first questions are answered. [bells] has one bit for
 * each of the five prayers (bit 0 Fajr, 1 Dhuhr, 2 Asr, 3 Maghrib, 4 Isha). [move] shifts all prayer times by minutes.
 */
data class IslamSettings(
    val ready: Boolean = false, val district: Int = Districts.dhaka, val phonePlace: Boolean = false, val lat: Double = 0.0, val lon: Double = 0.0,
    val asr: Int = 1, val method: Int = 0, val move: Int = 0, val official: Boolean = false,
    val bells: Int = 0, val before: Int = 0, val sound: Boolean = true, val exact: Boolean = false, val special: Boolean = false,
    val sehri: Boolean = false, val sehriBefore: Int = 45, val iftar: Boolean = false, val buzz: Boolean = true,
    val showArabic: Boolean = true, val showSay: Boolean = true, val showBangla: Boolean = true, val showEnglish: Boolean = true,
    val arabicSize: Int = 26, val textSize: Int = 14,
    /** v0.1.453: the pronunciation in Bangla letters under the ayahs; it is only shown together with the Arabic. */
    val quranSay: Boolean = true,
    /** v0.1.454: [auto] = the district is found by the phone's location when the page opens; [known] = a district was found or chosen, so the one in [district] is not just the first of the app. */
    val auto: Boolean = true, val known: Boolean = false,
)

/** Where the times are counted for. */
class IslamPlace(val en: String, val bn: String, val lat: Double, val lon: Double, val zone: ZoneId)

/** v0.1.452: the choices, ticks, favourites and reading places of the Islam page. Everything stays on this phone. */
object IslamStore {
    private const val PREFS = "onemate_islam"
    private val DHAKA: ZoneId = ZoneId.of("Asia/Dhaka")

    var settings by mutableStateOf(IslamSettings())
        private set

    /** Prayers ticked as done: epoch day to a bit for each of the five prayers. */
    var ticks by mutableStateOf<Map<Long, Int>>(emptyMap())
        private set

    /** Favourites: "d:sleep" a dua, "a:2:255" an ayah, "h:4717" a hadith, "b:slug" a book, "n:Al-Malik" a name of Allah. The newest is last. */
    var marks by mutableStateOf<List<String>>(emptyList())
        private set

    /** Where the Quran was last read: surah to ayah, or null. */
    var lastRead by mutableStateOf<Pair<Int, Int>?>(null)
        private set
    private var loaded = false

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun ensure(context: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(context)
        settings = IslamSettings(
            p.getBoolean("ready", false), p.getInt("district", Districts.dhaka).coerceIn(0, Districts.all.size - 1), p.getBoolean("phonePlace", false),
            (p.getString("lat", "") ?: "").toDoubleOrNull() ?: 0.0, (p.getString("lon", "") ?: "").toDoubleOrNull() ?: 0.0,
            p.getInt("asr", 1).coerceIn(1, 2), p.getInt("method", 0).coerceIn(0, PrayerMath.METHODS.size - 1), p.getInt("move", 0).coerceIn(-30, 30), p.getBoolean("official", false),
            p.getInt("bells", 0), p.getInt("before", 0), p.getBoolean("sound", true), p.getBoolean("exact", false), p.getBoolean("special", false),
            p.getBoolean("sehri", false), p.getInt("sehriBefore", 45), p.getBoolean("iftar", false), p.getBoolean("buzz", true),
            p.getBoolean("showArabic", true), p.getBoolean("showSay", true), p.getBoolean("showBangla", true), p.getBoolean("showEnglish", true),
            p.getInt("arabicSize", 26).coerceIn(18, 44), p.getInt("textSize", 14).coerceIn(11, 24),
            p.getBoolean("quranSay", true),
            // Who used the page before has a district already; but Dhaka was also set when nothing had been chosen, so that one is looked up again
            p.getBoolean("auto", true), p.getBoolean("known", p.getBoolean("ready", false) && (p.getBoolean("phonePlace", false) || p.getInt("district", Districts.dhaka) != Districts.dhaka)),
        )
        ticks = (p.getString("ticks", "") ?: "").split(';').mapNotNull { e -> e.split(':').let { if (it.size == 2) it[0].toLongOrNull()?.to(it[1].toIntOrNull() ?: 0) else null } }.toMap()
        marks = (p.getString("marks", "") ?: "").split(' ').filter { it.length > 2 }
        lastRead = (p.getString("lastRead", "") ?: "").split(':').mapNotNull { it.toIntOrNull() }.let { if (it.size == 2 && it[0] in 1..114) it[0] to it[1] else null }
        PrayerOnline.load(context)
    }

    fun save(context: Context, value: IslamSettings) {
        ensure(context)
        val old = settings
        settings = value
        prefs(context).edit()
            .putBoolean("ready", value.ready).putInt("district", value.district).putBoolean("phonePlace", value.phonePlace)
            .putString("lat", value.lat.toString()).putString("lon", value.lon.toString()).putInt("asr", value.asr).putInt("method", value.method)
            .putInt("move", value.move).putBoolean("official", value.official).putInt("bells", value.bells).putInt("before", value.before)
            .putBoolean("sound", value.sound).putBoolean("exact", value.exact).putBoolean("special", value.special).putBoolean("sehri", value.sehri)
            .putInt("sehriBefore", value.sehriBefore).putBoolean("iftar", value.iftar).putBoolean("buzz", value.buzz)
            .putBoolean("showArabic", value.showArabic).putBoolean("showSay", value.showSay).putBoolean("showBangla", value.showBangla)
            .putBoolean("showEnglish", value.showEnglish).putInt("arabicSize", value.arabicSize).putInt("textSize", value.textSize)
            .putBoolean("quranSay", value.quranSay).putBoolean("auto", value.auto).putBoolean("known", value.known).apply()
        // The reading choices do not touch the reminders
        val same = old.copy(showArabic = value.showArabic, showSay = value.showSay, showBangla = value.showBangla, showEnglish = value.showEnglish, arabicSize = value.arabicSize, textSize = value.textSize, buzz = value.buzz, quranSay = value.quranSay, auto = value.auto, known = value.known) == value
        if (!same) PrayerAlerts.schedule(context, fresh = true)
    }

    /** A district chosen by hand; the automatic search stops, so it cannot change the choice. */
    fun pick(context: Context, district: Int) = save(context, settings.copy(district = district, phonePlace = false, known = true, auto = false))

    fun toggleTick(context: Context, day: LocalDate, prayer: Int) {
        ensure(context)
        val key = day.toEpochDay()
        val next = ticks + (key to ((ticks[key] ?: 0) xor (1 shl prayer)))
        ticks = next.filter { it.key > key - 60 && it.value != 0 }
        prefs(context).edit().putString("ticks", ticks.entries.joinToString(";") { "${it.key}:${it.value}" }).apply()
    }

    fun toggleMark(context: Context, mark: String) {
        ensure(context)
        marks = if (mark in marks) marks - mark else marks + mark
        prefs(context).edit().putString("marks", marks.joinToString(" ")).apply()
    }

    fun keepRead(context: Context, surah: Int, ayah: Int) {
        ensure(context)
        if (lastRead == surah to ayah) return
        lastRead = surah to ayah
        prefs(context).edit().putString("lastRead", "$surah:$ayah").apply()
    }

    /** The prices typed on the zakat page (for one gram), so they need not be typed again. */
    fun price(context: Context, name: String): String = prefs(context).getString("price_$name", "") ?: ""
    fun keepPrice(context: Context, name: String, value: String) { prefs(context).edit().putString("price_$name", value).apply() }

    // ---- times -----------------------------------------------------------------------------------------------------

    /** The place now: the phone's own place when it was asked for, else the chosen district. */
    fun place(s: IslamSettings = settings): IslamPlace =
        if (s.phonePlace) IslamPlace("My place", "আমার জায়গা", s.lat, s.lon, ZoneId.systemDefault())
        else Districts.all[s.district].let { IslamPlace(it.en, it.bn, it.lat, it.lon, DHAKA) }

    private fun hoursAhead(date: LocalDate, zone: ZoneId): Double = date.atTime(12, 0).atZone(zone).offset.totalSeconds / 3600.0

    /** The times of a day: the saved ones from the internet when there are any, else counted here; then moved by the user's minutes. */
    fun day(date: LocalDate, s: IslamSettings = settings): PrayerDay? {
        val p = place(s)
        val own = PrayerMath.day(date, p.lat, p.lon, hoursAhead(date, p.zone), PrayerMath.METHODS[s.method], s.asr) ?: return null
        val net = if (s.phonePlace) null else PrayerOnline.day(s, date)
        val out = IntArray(6) { i ->
            val a = own.minutes[i]
            val b = net?.get(i) ?: a
            // A saved time far from the counted one is not trusted; Maghrib is never earlier than the counted sunset
            val best = if (Math.abs(a - b) > 6) a else if (i == 4) Math.max(a, b) else b
            best + if (i == 1) 0 else s.move
        }
        return PrayerDay(out)
    }

    /** The end of sehri and the iftar of a day. */
    fun fast(date: LocalDate, s: IslamSettings = settings): Pair<Int, Int>? {
        val p = place(s)
        return PrayerMath.fast(date, p.lat, p.lon, hoursAhead(date, p.zone), PrayerMath.METHODS[s.method], s.official)?.let { it.first + s.move to it.second + s.move }
    }

    fun now(s: IslamSettings = settings): ZonedDateTime = ZonedDateTime.now(place(s).zone)

    /** May this app set exact alarms? Before Android 12 every app may. */
    fun exactAllowed(context: Context): Boolean =
        if (Build.VERSION.SDK_INT < 31) true
        else (context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager)?.canScheduleExactAlarms() == true
}
