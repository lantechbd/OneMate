package com.lantechbd.onemate.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.ClockMath
import com.lantechbd.onemate.engine.Districts
import com.lantechbd.onemate.engine.PrayerMath
import com.lantechbd.onemate.engine.SavedCells
import com.lantechbd.onemate.engine.SavedRow
import com.lantechbd.onemate.engine.Weather
import com.lantechbd.onemate.engine.WxHour
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** v0.1.454: a place of the Weather page. [key]: "auto" = where the phone is, "d:5" = a district, "c:London" = a city. */
class WxPlace(val key: String, val en: String, val bn: String, val landEn: String, val landBn: String, val lat: Double, val lon: Double, val zone: ZoneId)

/** The kept forecast of a place: when it was brought, until when the service wants it to be kept, and its steps. */
class WxKept(val brought: Long, val expires: Long, val changed: String, val hours: List<WxHour>)

/**
 * v0.1.454 (samples G1 to G6): the forecasts of MET Norway (Locationforecast 2.0, CC BY 4.0) for the chosen places. The rules of the
 * service are kept: the app names itself, asks for a place with two figures after the point, asks again only when the answer has
 * run out, and never asks while the app is closed.
 */
object WeatherStore {
    private const val PREFS = "onemate_weather"
    private val DHAKA: ZoneId = ZoneId.of("Asia/Dhaka")
    private var loaded = false

    /** The place that is shown. */
    var at by mutableStateOf("auto")
        private set
    /** The places of the list, without the automatic one. */
    var places by mutableStateOf(emptyList<String>())
        private set
    var morning by mutableStateOf(false)
        private set
    var rain by mutableStateOf(false)
        private set
    var wave by mutableStateOf(false)
        private set
    var kept by mutableStateOf(emptyMap<String, WxKept>())
        private set
    var busy by mutableStateOf(emptySet<String>())
        private set
    var failed by mutableStateOf(false)
        private set

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun ensure(context: Context) {
        if (loaded) return
        loaded = true
        AutoPlace.ensure(context)
        val p = prefs(context)
        at = p.getString("at", null) ?: "auto"
        // The list begins with three places that many people look at; each can be taken off
        places = p.getString("places", null)?.split('\n')?.filter { it.isNotBlank() } ?: FIRST
        morning = p.getBoolean("morning", false)
        rain = p.getBoolean("rain", false)
        wave = p.getBoolean("wave", false)
    }

    private val FIRST: List<String> get() = listOf("d:" + Districts.dhaka, "d:" + Districts.all.indexOfFirst { it.en == "Cox's Bazar" }, "c:Makkah")

    /** v0.1.455: Reset. The place that is shown, the list of places and the notifications go back; the kept forecasts stay. */
    fun reset(context: Context): () -> Unit = resetKeys(context, PREFS, listOf("at", "places", "morning", "rain", "wave")) { loaded = false; ensure(context); WeatherAlerts.schedule(context, fresh = true) }
    fun changed(): Boolean = at != "auto" || places != FIRST || morning || rain || wave

    fun show(context: Context, key: String) { at = key; prefs(context).edit().putString("at", key).apply(); WeatherAlerts.schedule(context) }
    fun keep(context: Context, list: List<String>) { places = list; prefs(context).edit().putString("places", list.joinToString("\n")).apply(); if (at != "auto" && at !in list) show(context, "auto") }
    fun tell(context: Context, morning: Boolean = this.morning, rain: Boolean = this.rain, wave: Boolean = this.wave) {
        this.morning = morning
        this.rain = rain
        this.wave = wave
        prefs(context).edit().putBoolean("morning", morning).putBoolean("rain", rain).putBoolean("wave", wave).apply()
        WeatherAlerts.schedule(context, fresh = true)
    }

    private fun round2(x: Double) = Math.round(x * 100.0) / 100.0

    /** The place behind a key, or null (the automatic one before it was found). */
    fun place(key: String): WxPlace? = when {
        key == "auto" -> AutoPlace.spot?.let { s ->
            val (near, km) = Districts.nearest(s.lat, s.lon)
            if (km < 70.0) Districts.all[near].let { WxPlace("auto", it.en, it.bn, "Bangladesh", "বাংলাদেশ", round2(s.lat), round2(s.lon), DHAKA) }
            else WxPlace("auto", "My place", "আমার জায়গা", "", "", round2(s.lat), round2(s.lon), ZoneId.systemDefault())
        }
        key.startsWith("d:") -> Districts.all.getOrNull(key.drop(2).toIntOrNull() ?: -1)?.let { WxPlace(key, it.en, it.bn, "Bangladesh", "বাংলাদেশ", round2(it.lat), round2(it.lon), DHAKA) }
        else -> ClockMath.city(key.drop(2))?.let { c -> Weather.CITY_AT[c.en]?.let { (a, b) -> WxPlace(key, c.en, c.bn, c.landEn, c.landBn, a, b, ZoneId.of(c.zone)) } }
    }

    /** All places that can be found by their name. */
    val all: List<WxPlace> by lazy { Districts.all.indices.mapNotNull { place("d:$it") } + ClockMath.CITIES.filter { it.en != "Dhaka" }.mapNotNull { place("c:" + it.en) } }

    /** Minutes of sunrise and sunset at a place. */
    fun sun(p: WxPlace, date: LocalDate): Pair<Int, Int> {
        val day = PrayerMath.day(date, p.lat, p.lon, date.atTime(12, 0).atZone(p.zone).offset.totalSeconds / 3600.0, PrayerMath.METHODS[0], 1)
        return if (day == null) 360 to 1080 else day.minutes[1] to day.minutes[4]
    }

    private fun file(context: Context, key: String) = File(File(context.filesDir, "weather").apply { mkdirs() }, key.map { if (it.isLetterOrDigit()) it else '_' }.joinToString("") + ".tsv")
    private fun where(p: WxPlace) = "%.2f,%.2f".format(java.util.Locale.US, p.lat, p.lon)

    private fun read(context: Context, p: WxPlace): WxKept? = try {
        val lines = file(context, p.key).takeIf { it.exists() }?.readLines()
        val head = lines?.firstOrNull()?.let { SavedCells(it) }
        if (lines == null || head == null || head.text(3) != where(p)) null
        else WxKept(head.long(0), head.long(1), head.text(2), lines.drop(1).filter { it.isNotBlank() }.map { l ->
            val c = SavedCells(l)
            fun n(i: Int) = c.num(i, Double.NaN)
            WxHour(c.long(0), n(1), n(2), n(3), n(4), n(5), n(6), n(7), n(8), n(9), n(10), c.num(11), c.int(12), c.text(13), n(14), n(15))
        })
    } catch (ex: Exception) { null }

    private fun write(context: Context, p: WxPlace, k: WxKept) {
        try {
            val tmp = File(context.cacheDir, "weather.tmp")
            tmp.writeText((listOf(SavedRow.row(k.brought, k.expires, k.changed, where(p))) + k.hours.map { h -> SavedRow.row(h.at, h.temp, h.rh, h.dew, h.press, h.wind, h.dir, h.gust, h.cloud, h.fog, h.uv, h.rain, h.span, h.symbol, h.max, h.min) }).joinToString("\n"))
            tmp.copyTo(file(context, p.key), overwrite = true)
            tmp.delete()
        } catch (ex: Exception) { }
    }

    private class Answer(val code: Int, val body: String, val expires: Long, val changed: String)

    private fun ask(p: WxPlace, changed: String): Answer? = try {
        val c = URL("https://api.met.no/weatherapi/locationforecast/2.0/complete?lat=${"%.2f".format(java.util.Locale.US, p.lat)}&lon=${"%.2f".format(java.util.Locale.US, p.lon)}").openConnection() as HttpURLConnection
        c.connectTimeout = 12_000
        c.readTimeout = 15_000
        c.setRequestProperty("User-Agent", "OneMate/" + com.lantechbd.onemate.BuildConfig.VERSION_NAME + " lantechbd.apps@gmail.com")
        c.setRequestProperty("Accept", "application/json")
        if (changed.isNotEmpty()) c.setRequestProperty("If-Modified-Since", changed)
        val code = c.responseCode
        val body = if (code in 200..299) c.inputStream.bufferedReader().use { it.readText() } else ""
        val until = try { ZonedDateTime.parse(c.getHeaderField("Expires") ?: "", DateTimeFormatter.RFC_1123_DATE_TIME).toEpochSecond() } catch (ex: Exception) { System.currentTimeMillis() / 1000L + 1800L }
        Answer(code, body, until, c.getHeaderField("Last-Modified") ?: changed).also { c.disconnect() }
    } catch (ex: java.io.IOException) { null } catch (ex: SecurityException) { null }

    /** Shows the kept forecast at once and brings a new one when the old has run out. Answers false when that did not work. */
    suspend fun load(context: Context, key: String, force: Boolean = false): Boolean {
        ensure(context)
        val p = place(key) ?: return false
        if (key in busy) return true
        var old = kept[key]
        if (old == null) { old = withContext(Dispatchers.IO) { read(context, p) }; if (old != null) kept = kept + (key to old) }
        val now = System.currentTimeMillis() / 1000L
        // Even a press on "new" does not ask for the same answer twice: the service tells when it has something new
        if (old != null && now < old.expires && !(force && now - old.brought > 600L)) return true
        busy = busy + key
        try {
            val a = withContext(Dispatchers.IO) { ask(p, old?.changed ?: "") }
            if (a != null && a.code == 304 && old != null) { val same = WxKept(now, a.expires, a.changed, old.hours); kept = kept + (key to same); withContext(Dispatchers.IO) { write(context, p, same) }; failed = false; return true }
            val fresh = if (a == null || a.code !in 200..299) null else withContext(Dispatchers.Default) { Weather.parse(a.body) }
            if (fresh == null) { failed = true; return false }
            // The hours of today that are over stay, for the highest temperature of the day
            val past = old?.hours?.filter { it.at < fresh.first().at && it.at > now - 26 * 3600L && it.span == 1 } ?: emptyList()
            val k = WxKept(now, a!!.expires, a.changed, past + fresh)
            kept = kept + (key to k)
            failed = false
            withContext(Dispatchers.IO) { write(context, p, k) }
            if (key == at) WeatherAlerts.schedule(context)
            return true
        } finally { busy = busy - key }
    }

    /** For the reminders, which work only with what is kept: the forecast of the shown place, read from the phone. */
    internal fun forAlerts(context: Context): Pair<WxPlace, WxKept>? { ensure(context); val p = place(at) ?: return null; return (kept[at] ?: read(context, p))?.let { p to it } }
}
