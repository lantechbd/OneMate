package com.lantechbd.onemate.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.Districts
import com.lantechbd.onemate.engine.Json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/**
 * v0.1.452: prayer times from the free service aladhan.com, a month at a time, kept on the phone for reading without the internet.
 * Only the place of the chosen district is sent, never the place of the phone. Without saved times the app counts them itself.
 */
object PrayerOnline {
    private const val PREFS = "onemate_islam_times"

    /** The numbers of this service for the methods of PrayerMath.METHODS. */
    private val CODES = intArrayOf(1, 3, 4, 5, 2)
    private val NAMES = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")

    /** The saved months: "district|asr|method|2027-01" to 6 numbers for each day. */
    private var months by mutableStateOf<Map<String, IntArray>>(emptyMap())
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun key(s: IslamSettings, month: YearMonth) = "${s.district}|${s.asr}|${s.method}|$month"

    fun load(context: Context) {
        val text = prefs(context).getString("months", "") ?: ""
        months = text.split('\n').mapNotNull { line ->
            val i = line.indexOf('=')
            if (i <= 0) null else line.substring(0, i) to line.substring(i + 1).split(',').mapNotNull { it.toIntOrNull() }.toIntArray()
        }.filter { it.second.size >= 168 }.toMap()
    }

    /** The six times of a day, or null when that month is not saved. */
    fun day(s: IslamSettings, date: LocalDate): IntArray? {
        val all = months[key(s, YearMonth.from(date))] ?: return null
        val at = (date.dayOfMonth - 1) * 6
        return if (at + 6 <= all.size) all.copyOfRange(at, at + 6) else null
    }

    fun has(s: IslamSettings, month: YearMonth): Boolean = key(s, month) in months

    /** Gets this month and the next. True when both are saved afterwards. With [force] they are fetched again. */
    suspend fun refresh(context: Context, s: IslamSettings, force: Boolean): Boolean {
        if (s.phonePlace) return false
        val now = YearMonth.now()
        var good = true
        for (m in listOf(now, now.plusMonths(1))) {
            if (!force && has(s, m)) continue
            val got = withContext(Dispatchers.IO) { fetch(s, m) }
            if (got == null) { good = false; continue }
            // Old months and other places are dropped, so the saved text stays small
            months = (months.filter { it.key.endsWith(now.toString()) || it.key.endsWith(now.plusMonths(1).toString()) } + (key(s, m) to got)).entries.toList().takeLast(8).associate { it.key to it.value }
            prefs(context).edit().putString("months", months.entries.joinToString("\n") { it.key + "=" + it.value.joinToString(",") }).apply()
        }
        if (good) PrayerAlerts.schedule(context)
        return good
    }

    private fun fetch(s: IslamSettings, month: YearMonth): IntArray? {
        val d = Districts.all[s.district]
        val address = String.format(
            Locale.US, "https://api.aladhan.com/v1/calendar/%d/%d?latitude=%.4f&longitude=%.4f&method=%d&school=%d&timezonestring=Asia%%2FDhaka",
            month.year, month.monthValue, d.lat, d.lon, CODES[s.method], s.asr - 1,
        )
        val answer = WebFetch.get(address, 20000) ?: return null
        if (answer.code != 200) return null
        return read(answer.body, month)
    }

    /** Reads the answer of the service; null unless every day of the month has its six times. */
    internal fun read(body: String, month: YearMonth): IntArray? {
        val days = ((Json.parse(body) as? Map<*, *>)?.get("data") as? List<*>) ?: return null
        if (days.size != month.lengthOfMonth()) return null
        val out = IntArray(days.size * 6)
        days.forEachIndexed { i, day ->
            val timings = (day as? Map<*, *>)?.get("timings") as? Map<*, *> ?: return null
            NAMES.forEachIndexed { j, name ->
                // "15:02 (+06)"
                val parts = (timings[name] as? String)?.take(5)?.split(':')?.mapNotNull { it.toIntOrNull() } ?: return null
                if (parts.size != 2 || parts[0] !in 0..23 || parts[1] !in 0..59) return null
                out[i * 6 + j] = parts[0] * 60 + parts[1]
            }
            // Isha after midnight belongs to the same night
            if (out[i * 6 + 5] < out[i * 6 + 4]) out[i * 6 + 5] += 1440
        }
        return out
    }
}
