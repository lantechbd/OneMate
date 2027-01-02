package com.lantechbd.onemate.engine

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * v0.1.454 (samples G1 to G6): one step of the forecast of MET Norway. [rain] (mm) and [symbol] tell of the next [span] hours: one
 * hour in the first two or three days, six hours later. A value that is not told is NaN. [at] is in seconds since 1970.
 */
class WxHour(
    val at: Long, val temp: Double, val rh: Double, val dew: Double, val press: Double, val wind: Double, val dir: Double, val gust: Double, val cloud: Double, val fog: Double, val uv: Double,
    val rain: Double, val span: Int, val symbol: String, val max: Double, val min: Double,
)

enum class Sky { SUN, NIGHT, FAIR, FAIR_NIGHT, CLOUDY, FOG, FOG_NIGHT, MIST, RAIN, HEAVY, STORM, SNOW }

/** One day of the list: the lowest and highest temperature, its picture and all its rain. */
class WxDay(val date: LocalDate, val low: Double, val high: Double, val sky: Sky, val rain: Double)

/** One line of advice; [kind]: 0 umbrella, 1 thunder, 2 clothes, 3 fog, 4 heat, 5 cold, 6 sun, 7 wind. */
class WxTip(val kind: Int, val good: Boolean, val title: String, val sub: String)

object Weather {
    /** Reads the answer of Locationforecast 2.0 (complete). */
    fun parse(json: String): List<WxHour>? {
        val root = Json.parse(json) as? Map<*, *> ?: return null
        val list = ((root["properties"] as? Map<*, *>)?.get("timeseries") as? List<*>) ?: return null
        return list.mapNotNull { x ->
            val m = x as? Map<*, *> ?: return@mapNotNull null
            val at = try { Instant.parse(m["time"] as String).epochSecond } catch (ex: Exception) { return@mapNotNull null }
            val data = m["data"] as? Map<*, *> ?: return@mapNotNull null
            val now = ((data["instant"] as? Map<*, *>)?.get("details") as? Map<*, *>) ?: return@mapNotNull null
            fun Map<*, *>?.n(k: String): Double = (this?.get(k) as? Double) ?: Double.NaN
            val one = data["next_1_hours"] as? Map<*, *>
            val six = data["next_6_hours"] as? Map<*, *>
            val step = one ?: six
            val d = step?.get("details") as? Map<*, *>
            val d6 = six?.get("details") as? Map<*, *>
            val temp = now.n("air_temperature")
            if (temp.isNaN()) return@mapNotNull null
            WxHour(
                at, temp, now.n("relative_humidity"), now.n("dew_point_temperature"), now.n("air_pressure_at_sea_level"), now.n("wind_speed"), now.n("wind_from_direction"), now.n("wind_speed_of_gust"),
                now.n("cloud_area_fraction"), now.n("fog_area_fraction"), now.n("ultraviolet_index_clear_sky"), d.n("precipitation_amount").let { if (it.isNaN()) 0.0 else it }, if (one != null) 1 else if (six != null) 6 else 0,
                ((step?.get("summary") as? Map<*, *>)?.get("symbol_code") as? String) ?: "", d6.n("air_temperature_max"), d6.n("air_temperature_min"),
            )
        }.takeIf { it.size > 5 }
    }

    /** The air as the skin feels it in the shade (Steadman's apparent temperature with humidity and wind). */
    fun feels(h: WxHour): Double {
        if (h.rh.isNaN() || h.wind.isNaN()) return h.temp
        val e = h.rh / 100.0 * 6.105 * exp(17.27 * h.temp / (237.7 + h.temp))
        return h.temp + 0.33 * e - 0.70 * h.wind - 4.0
    }

    /** 0 no fog, 1 light, 2 fog, 3 dense. The service tells fog for the first days; in the cool season air that is nearly full of water and still is fog too. */
    fun fog(h: WxHour): Int {
        if (wet(h)) return 0
        if (h.symbol.startsWith("fog") || h.fog >= 75.0) return 3
        if (h.fog >= 40.0) return 2
        val cool = h.temp <= 20.0 && h.wind < 3.0 && !h.rh.isNaN()
        if (cool && h.rh >= 98.5 && h.wind < 2.0) return 3
        if (cool && h.rh >= 96.5) return 2
        if (h.fog >= 15.0 || cool && h.rh >= 93.5) return 1
        return 0
    }

    fun wet(h: WxHour): Boolean = h.rain / h.span.coerceAtLeast(1) >= 0.1 || h.rain >= 0.3 && h.span == 6
    private fun thunder(h: WxHour) = "thunder" in h.symbol && wet(h)
    private fun rate(h: WxHour) = h.rain / h.span.coerceAtLeast(1)

    fun sky(h: WxHour, day: Boolean): Sky {
        if (wet(h)) return when {
            "snow" in h.symbol || "sleet" in h.symbol -> Sky.SNOW
            thunder(h) -> Sky.STORM
            h.symbol.startsWith("heavyrain") || rate(h) >= 4.0 -> Sky.HEAVY
            else -> Sky.RAIN
        }
        val f = fog(h)
        if (f == 3) return Sky.MIST
        if (f > 0) return if (day) Sky.FOG else Sky.FOG_NIGHT
        return when {
            h.symbol.startsWith("clearsky") -> if (day) Sky.SUN else Sky.NIGHT
            h.symbol.startsWith("fair") || h.symbol.startsWith("partly") -> if (day) Sky.FAIR else Sky.FAIR_NIGHT
            h.symbol.isEmpty() && h.cloud < 20.0 -> if (day) Sky.SUN else Sky.NIGHT
            h.symbol.isEmpty() && h.cloud < 75.0 -> if (day) Sky.FAIR else Sky.FAIR_NIGHT
            else -> Sky.CLOUDY
        }
    }

    fun word(h: WxHour, day: Boolean, bn: Boolean): String = when (sky(h, day)) {
        Sky.SUN -> if (bn) "রোদ" else "Sunny"
        Sky.NIGHT -> if (bn) "পরিষ্কার" else "Clear"
        Sky.FAIR, Sky.FAIR_NIGHT -> if (h.symbol.startsWith("fair")) (if (bn) "অল্প মেঘ" else "Few clouds") else if (bn) "আংশিক মেঘ" else "Partly cloudy"
        Sky.CLOUDY -> if (bn) "মেঘলা" else "Cloudy"
        Sky.FOG, Sky.FOG_NIGHT, Sky.MIST -> when (fog(h)) { 1 -> if (bn) "হালকা কুয়াশা" else "Light fog"; 2 -> if (bn) "কুয়াশা" else "Fog"; else -> if (bn) "ঘন কুয়াশা" else "Dense fog" }
        Sky.RAIN -> if (h.symbol.startsWith("light") || rate(h) < 1.0) (if (bn) "হালকা বৃষ্টি" else "Light rain") else if (bn) "বৃষ্টি" else "Rain"
        Sky.HEAVY -> if (bn) "ভারী বৃষ্টি" else "Heavy rain"
        Sky.STORM -> if (bn) "বজ্রবৃষ্টি" else "Thunderstorm"
        Sky.SNOW -> if (bn) "তুষারপাত" else "Snow"
    }

    // ---- words for hours and days ----

    private fun b(s: String) = s.map { if (it in '0'..'9') '০' + (it - '0') else it }.joinToString("")
    private fun part(hour: Int): String = when { hour < 4 -> "রাত"; hour < 6 -> "ভোর"; hour < 12 -> "সকাল"; hour < 15 -> "দুপুর"; hour < 18 -> "বিকাল"; hour < 19 -> "সন্ধ্যা"; else -> "রাত" }

    /** "বিকাল ৩টা" or "3 PM". */
    fun hour(h: Int, bn: Boolean): String { val x = Math.floorMod(h, 24); return if (bn) part(x) + " " + hourShort(x, true) else hourShort(x, false) }
    fun hourShort(h: Int, bn: Boolean): String { val x = Math.floorMod(h, 24); val n = (x + 11) % 12 + 1; return if (bn) b("$n") + "টা" else "$n " + if (x < 12) "AM" else "PM" }

    private val DAYS_BN = listOf("সোম", "মঙ্গল", "বুধ", "বৃহস্পতি", "শুক্র", "শনি", "রবি")
    private val DAYS_EN = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    private fun dayName(d: LocalDate, bn: Boolean, full: Boolean = true) = if (bn) DAYS_BN[d.dayOfWeek.value - 1] + if (full) "বার" else "" else DAYS_EN[d.dayOfWeek.value - 1]

    /** "বুধ ও বৃহস্পতিবার", "মঙ্গলবার থেকে শুক্রবার"; more days that do not follow each other are counted. */
    private fun dayNames(d: List<LocalDate>, bn: Boolean): String = when {
        d.size == 1 -> dayName(d[0], bn)
        d.size == 2 -> if (bn) dayName(d[0], true, false) + " ও " + dayName(d[1], true) else dayName(d[0], false) + " and " + dayName(d[1], false)
        d.last().toEpochDay() - d.first().toEpochDay() == d.size - 1L -> if (bn) dayName(d.first(), true) + " থেকে " + dayName(d.last(), true) else dayName(d.first(), false) + " to " + dayName(d.last(), false)
        else -> if (bn) b("${d.size}") + " দিন" else "${d.size} days"
    }

    private fun local(h: WxHour, zone: ZoneId): ZonedDateTime = Instant.ofEpochSecond(h.at).atZone(zone)

    // ---- days ----

    /** The days of the list: today counts from now to the coming morning (or from its first known hour), the others from midnight to midnight. */
    fun days(hours: List<WxHour>, now: ZonedDateTime, count: Int = 9): List<WxDay> {
        val zone = now.zone
        val out = ArrayList<WxDay>()
        for (n in 0 until count) {
            val date = now.toLocalDate().plusDays(n.toLong())
            val from = date.atStartOfDay(zone).toEpochSecond()
            val own = hours.filter { it.at >= from && it.at < from + 86_400L }
            val cold = if (n == 0) hours.filter { it.at >= now.toEpochSecond() - 3600L && it.at <= from + 31 * 3600L } else own
            if (own.isEmpty() || (n > 0 && own.size < 2)) break
            val whole = own.filter { it.span == 6 && !it.max.isNaN() }
            val high = (own.map { it.temp } + whole.map { it.max }).max()
            val low = ((if (cold.isEmpty()) own else cold).map { it.temp } + whole.map { it.min }).min()
            // Rain of one-hour steps is added up; where both steps meet, the long one is taken only from its own start
            val rain = own.sumOf { if (it.span > 0) it.rain else 0.0 }
            out.add(WxDay(date, low, high, daySky(own.filter { local(it, zone).hour in 6..18 }.ifEmpty { own }, rain, zone), rain))
        }
        return out
    }

    private fun daySky(h: List<WxHour>, rain: Double, zone: ZoneId): Sky {
        if (rain >= 1.0) return if (h.any { "snow" in it.symbol }) Sky.SNOW else if (h.any { thunder(it) }) Sky.STORM else if (rain >= 20.0) Sky.HEAVY else Sky.RAIN
        val morning = h.filter { local(it, zone).hour in 6..10 }
        val f = morning.map { fog(it) }
        if (f.isNotEmpty() && f.average() >= 2.4) return Sky.MIST
        if (f.isNotEmpty() && f.average() >= 0.9) return Sky.FOG
        val cloud = h.mapNotNull { it.cloud.takeIf { c -> !c.isNaN() } }
        val c = if (cloud.isEmpty()) 0.0 else cloud.average()
        return if (c < 28.0) Sky.SUN else if (c < 78.0) Sky.FAIR else Sky.CLOUDY
    }

    /** The hours from the running one on, for [count] hours; only the steps of one hour. */
    fun next(hours: List<WxHour>, now: Long, count: Int): List<WxHour> = hours.filter { it.span == 1 && it.at > now - 3600L }.take(count)

    // ---- the line under the large picture ----

    /** The first rain that comes: its first and last hour (the last one ends the rain), or null. A dry hour inside it does not end it. */
    fun spell(h: List<WxHour>): Pair<Int, Int>? {
        val first = h.indexOfFirst { wet(it) && it.rain >= 0.3 }
        if (first < 0) return null
        var last = first
        // A few last drops do not count
        for (i in first until h.size) if (h[i].rain >= 0.4) last = i else if (i - last > 2) break
        return first to last
    }

    /** What the next hours bring: a first part that is shown in blue (rain) and the rest. */
    fun headline(hours: List<WxHour>, now: ZonedDateTime, sunrise: Int, sunset: Int, bn: Boolean): Pair<String, String> {
        val h = next(hours, now.toEpochSecond(), 18)
        if (h.isEmpty()) return "" to ""
        val zone = now.zone
        fun hr(i: Int) = local(h[i], zone).hour
        val s = spell(h)
        if (s != null && s.first <= 14) {
            val (a, z) = s
            val storm = (a..z).any { thunder(h[it]) }
            val peak = (a..z).maxByOrNull { h[it].rain }!!
            if (a == 0) {
                val end = (local(h[z], zone).hour + 1) % 24
                val lead = if (bn) "এখন বৃষ্টি হচ্ছে," else "It is raining now;"
                return if (z >= h.size - 1) lead to (if (bn) " আরও অনেকক্ষণ চলতে পারে" else " it can go on for long") + (if (storm) (if (bn) ", সাথে বজ্রপাত।" else ", with thunder.") else if (bn) "।" else ".")
                else lead to (if (bn) " ${hour(end, true)}র দিকে থামতে পারে" else " it can stop about ${hour(end, false)}") + (if (storm) (if (bn) ", সাথে বজ্রপাত।" else ", with thunder.") else if (bn) "।" else ".")
            }
            val tomorrow = local(h[a], zone).toLocalDate() != now.toLocalDate()
            val lead = if (bn) (if (tomorrow) "কাল " else "") + "${hour(hr(a), true)}র দিকে বৃষ্টি শুরু হতে পারে" else "Rain can start about ${hour(hr(a), false)}" + if (tomorrow) " tomorrow" else ""
            val more = peak > a && h[peak].rain >= 2.0
            val tail = (if (more) (if (bn) " ${hourShort(hr(peak), true)}য় সবচেয়ে বেশি" else " most of it at ${hour(hr(peak), false)}") else "") + (if (storm) (if (bn) (if (more) ", সাথে বজ্রপাত" else " সাথে বজ্রপাত") else if (more) ", with thunder" else " with thunder") else "")
            return if (tail.isEmpty()) (lead + if (bn) "।" else ".") to "" else "$lead," to tail + if (bn) "।" else "."
        }
        // Dry: this part of the day and the next one
        fun seg(x: Int) = when (x) { in 5..11 -> 0; in 12..16 -> 1; in 17..19 -> 2; else -> 3 }
        fun dayTime(x: WxHour) = local(x, zone).let { it.hour * 60 + it.minute }.let { it in sunrise until sunset }
        val first = seg(now.hour)
        val one = h.takeWhile { seg(local(it, zone).hour) == first }.ifEmpty { h.take(1) }
        val two = h.drop(one.size).let { r -> if (r.isEmpty()) r else seg(local(r[0], zone).hour).let { g -> r.takeWhile { seg(local(it, zone).hour) == g } } }
        fun kind(l: List<WxHour>): Int { // 0 sun or clear, 1 some cloud, 2 cloudy, 3 fog
            val f = l.count { fog(it) > 0 }
            if (f * 2 >= l.size) return 3
            val c = l.mapNotNull { it.cloud.takeIf { v -> !v.isNaN() } }.let { if (it.isEmpty()) 0.0 else it.average() }
            return if (c < 30.0) 0 else if (c < 78.0) 1 else 2
        }
        fun words(l: List<WxHour>, k: Int): String { val night = !dayTime(l[l.size / 2]); return if (bn) listOf(if (night) "আকাশ পরিষ্কার" else "রোদ", "কিছু মেঘ", "মেঘলা আকাশ", "কুয়াশা")[k] else listOf(if (night) "clear" else "sunny", "some clouds", "cloudy", "fog")[k] }
        fun place(l: List<WxHour>): String {
            val at = local(l[0], zone)
            val next = at.toLocalDate() != now.toLocalDate() && at.hour >= 5
            return if (bn) (if (next) "কাল " else "") + listOf("সকালে", "দুপুরে", "সন্ধ্যায়", "রাতে")[seg(at.hour)] else listOf("morning", "afternoon", "evening", "night")[seg(at.hour)]
        }
        fun english(l: List<WxHour>, k: Int): String { val w = words(l, k); return (when (w) { "fog" -> "foggy"; "some clouds" -> "partly cloudy"; else -> w }) + " " + place(l) }
        val k1 = kind(one)
        val no = h.none { wet(it) && it.rain >= 0.3 }
        val dry = if (!no) "" else if (now.hour >= 19) (if (bn) " বৃষ্টির আভাস নেই।" else " No rain in sight.") else if (bn) " আজ বৃষ্টি নেই।" else " No rain today."
        if (two.isEmpty()) return "" to (if (bn) place(one) + " " + words(one, k1) + "।" else english(one, k1).replaceFirstChar { it.uppercase() } + ".") + dry
        val k2 = kind(two)
        if (words(one, k1) == words(two, k2)) {
            val w = words(one, k1)
            val all = if (bn) (if (first == 0) "সারা দিন" else place(one) + " ও " + place(two)) + " " + w else (when (w) { "fog" -> "foggy"; "some clouds" -> "partly cloudy"; else -> w }) + if (first == 0) " all day" else " " + place(one) + " and " + place(two)
            return "" to all.replaceFirstChar { it.uppercase() } + (if (bn) "।" else ".") + dry
        }
        return "" to (if (bn) place(one) + " " + words(one, k1) + ", " + place(two) + " " + words(two, k2) + "।" else (english(one, k1) + ", " + english(two, k2) + ".").replaceFirstChar { it.uppercase() }) + dry
    }

    // ---- advice ----

    fun tips(hours: List<WxHour>, now: ZonedDateTime, sunset: Int, bn: Boolean): List<WxTip> {
        val h = next(hours, now.toEpochSecond(), 24)
        if (h.isEmpty()) return emptyList()
        val zone = now.zone
        fun at(i: Int) = local(h[i], zone)
        fun tomorrow(i: Int) = at(i).toLocalDate() != now.toLocalDate()
        /** "দুপুর ১২টা থেকে বিকাল ৪টা", with কাল when it is on the next day. */
        fun span(a: Int, z: Int): String {
            val from = at(a).hour
            val to = at(z).plusHours(1L).hour
            return if (bn) (if (tomorrow(a)) "কাল " else "") + hour(from, true) + " থেকে " + hour(to, true) else (if (tomorrow(a)) "Tomorrow, " else "") + hour(from, false) + " to " + hour(to, false)
        }
        /** "Fog tomorrow, 5 AM to 8 AM". */
        fun whenText(what: String, a: Int, z: Int) = what + (if (tomorrow(a)) " tomorrow" else "") + ", " + hour(at(a).hour, false) + " to " + hour(at(z).plusHours(1L).hour, false)
        val out = ArrayList<WxTip>()
        val s = spell(h)
        if (s == null) out.add(WxTip(0, true, if (bn) "ছাতা লাগবে না" else "No umbrella needed", if (bn) "আগামী ২৪ ঘণ্টায় বৃষ্টি নেই" else "No rain in the next 24 hours"))
        else out.add(WxTip(0, false, if (bn) "ছাতা সাথে নিন" else "Take an umbrella", if (bn) span(s.first, s.second) + " বৃষ্টি" else whenText("Rain", s.first, s.second)))
        val bolt = h.indices.filter { thunder(h[it]) }.maxByOrNull { h[it].rain }
        if (bolt != null) out.add(WxTip(1, false, if (bn) "খোলা মাঠে থাকবেন না" else "Stay away from open fields", if (bn) (if (tomorrow(bolt)) "কাল " else "") + hour(at(bolt).hour, true) + "র দিকে বজ্রপাত হতে পারে" else "Lightning is possible about " + hour(at(bolt).hour, false)))
        // Clothes dry in the light hours without rain and with air that is not too wet
        val wash = h.indices.filter { at(it).hour in 8..(sunset / 60 - 2) }
        val goodRuns = ArrayList<IntRange>()
        var open = -1
        for (i in wash) {
            val ok = !wet(h[i]) && h[i].cloud < 70.0 && (h[i].rh.isNaN() || h[i].rh < 78.0) && fog(h[i]) == 0
            if (ok && open < 0) open = i
            if (open >= 0 && (!ok || i == wash.last() || i + 1 !in wash)) { goodRuns.add(open..(if (ok) i else i - 1)); open = -1 }
        }
        val best = goodRuns.filter { it.last - it.first >= 1 }.maxByOrNull { (it.last - it.first) * 10 - if (tomorrow(it.first)) 25 else 0 }
        if (s != null && s.first >= 1 && !tomorrow(s.first) && at(s.first).hour in 9..19 && now.hour in 7..18) {
            val until = at(s.first).hour - 1
            out.add(WxTip(2, false, if (bn) "কাপড় ${hourShort(until, true)}র মধ্যে তুলে নিন" else "Bring the clothes in by ${hour(until, false)}", if (bn) "এরপর ভিজে যেতে পারে" else "They can get wet after that"))
        } else if (best != null) out.add(WxTip(2, true, if (bn) "কাপড় শুকানোর ভালো সময়" else "Good time to dry clothes", span(best.first, best.last)))
        else out.add(WxTip(2, false, if (bn) "কাপড় শুকাতে সময় লাগবে" else "Clothes will dry slowly", if (bn) "রোদ কম, বাতাস ভেজা" else "Little sun and wet air"))
        val fogs = h.indices.filter { at(it).hour in 3..9 && fog(h[it]) > 0 }
        if (fogs.size >= 2) out.add(WxTip(3, false, if (bn) "ভোরে গাড়ি সাবধানে চালান" else "Drive carefully at dawn", if (bn) span(fogs.first(), fogs.last()) + " কুয়াশা" else whenText("Fog", fogs.first(), fogs.last())))
        val hot = h.maxOf { feels(it) }
        if (hot >= 40.0) out.add(WxTip(4, false, if (bn) "দুপুরের রোদ এড়িয়ে চলুন" else "Keep out of the midday sun", if (bn) "গায়ে লাগতে পারে ${b("${hot.roundToInt()}")}°, বেশি করে পানি খান" else "It can feel like ${hot.roundToInt()}°, drink more water"))
        val cold = h.minOf { it.temp }
        if (cold <= 11.0) out.add(WxTip(5, false, if (bn) "রাতে গরম কাপড় রাখুন" else "Keep warm clothes ready", if (bn) "তাপমাত্রা ${b("${cold.roundToInt()}")}° পর্যন্ত নামতে পারে" else "It can go down to ${cold.roundToInt()}°"))
        val uv = h.filter { it.cloud < 60.0 }.mapNotNull { it.uv.takeIf { u -> !u.isNaN() } }.maxOrNull() ?: 0.0
        if (uv >= 8.0) out.add(WxTip(6, false, if (bn) "রোদে ছাতা বা টুপি নিন" else "Take a hat in the sun", if (bn) "রোদের তেজ খুব বেশি" else "The sun is very strong"))
        val gust = h.mapNotNull { it.gust.takeIf { g -> !g.isNaN() } }.maxOrNull() ?: 0.0
        if (gust >= 14.0) out.add(0, WxTip(7, false, if (bn) "ঝোড়ো বাতাস হতে পারে" else "Strong gusts are possible", if (bn) "দমকা বাতাস ঘণ্টায় ${b("${(gust * 3.6).roundToInt()}")} কিমি পর্যন্ত" else "Up to ${(gust * 3.6).roundToInt()} km/h"))
        return out.take(4)
    }

    // ---- cold and heat waves, as the Bangladesh Meteorological Department counts them ----

    fun coldLevel(low: Double): Int = if (low > 10.0) 0 else if (low > 8.0) 1 else if (low > 6.0) 2 else if (low > 4.0) 3 else 4
    fun heatLevel(high: Double): Int = if (high < 36.0) 0 else if (high < 38.0) 1 else if (high < 40.0) 2 else if (high <= 42.0) 3 else 4
    private val LEVEL_BN = listOf("", "মৃদু", "মাঝারি", "তীব্র", "অতি তীব্র")
    private val LEVEL_EN = listOf("", "mild", "moderate", "severe", "very severe")

    /** The card over the nine days: true = cold, a title and a smaller line; or null. */
    fun wave(days: List<WxDay>, bn: Boolean): Triple<Boolean, String, String>? {
        val cold = days.filter { coldLevel(it.low) > 0 }
        if (cold.isNotEmpty()) {
            val l = coldLevel(cold.minOf { it.low })
            return Triple(
                true, if (bn) dayNames(cold.map { it.date }, true) + " শৈত্যপ্রবাহ হতে পারে" else "A cold wave is possible: " + dayNames(cold.map { it.date }, false),
                if (bn) "রাতে তাপমাত্রা ১০ ডিগ্রির নিচে, ${LEVEL_BN[l]} শৈত্যপ্রবাহ" else "Nights below 10 degrees, a ${LEVEL_EN[l]} cold wave",
            )
        }
        val hot = days.filter { heatLevel(it.high) > 0 }
        if (hot.isNotEmpty()) {
            val l = heatLevel(hot.maxOf { it.high })
            return Triple(
                false, if (bn) dayNames(hot.map { it.date }, true) + " তাপপ্রবাহ হতে পারে" else "A heat wave is possible: " + dayNames(hot.map { it.date }, false),
                if (bn) "দিনে তাপমাত্রা ৩৬ ডিগ্রির ওপরে, ${LEVEL_BN[l]} তাপপ্রবাহ" else "Days above 36 degrees, a ${LEVEL_EN[l]} heat wave",
            )
        }
        return null
    }

    /** The line of the rain of all days. */
    fun rainDays(days: List<WxDay>, bn: Boolean): String {
        val wet = days.filter { it.rain >= 0.5 }
        return if (wet.isEmpty()) (if (bn) "কোনো দিনই বৃষ্টির আভাস নেই" else "No rain is seen on any day") else if (bn) dayNames(wet.map { it.date }, true) + " বৃষ্টি হতে পারে" else "Rain is possible: " + dayNames(wet.map { it.date }, false)
    }

    /** "উত্তর-পশ্চিমের বাতাস". */
    fun windName(dir: Double, bn: Boolean): String {
        if (dir.isNaN()) return if (bn) "বাতাস" else "Wind"
        val i = Math.floorMod(Math.round(dir / 45.0).toInt(), 8)
        return if (bn) listOf("উত্তরের", "উত্তর-পূর্বের", "পূর্বের", "দক্ষিণ-পূর্বের", "দক্ষিণের", "দক্ষিণ-পশ্চিমের", "পশ্চিমের", "উত্তর-পশ্চিমের")[i] + " বাতাস" else listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")[i] + " wind"
    }

    fun uvWord(uv: Double, bn: Boolean): String = if (uv < 2.5) (if (bn) "কম" else "low") else if (uv < 5.5) (if (bn) "মাঝারি" else "moderate") else if (uv < 7.5) (if (bn) "বেশি" else "high") else if (uv < 10.5) (if (bn) "খুব বেশি" else "very high") else if (bn) "চরম" else "extreme"

    /** The places of the cities of the world clock (latitude, longitude). */
    val CITY_AT: Map<String, Pair<Double, Double>> = ("Makkah 21.42 39.83;Madinah 24.47 39.61;Riyadh 24.71 46.68;Jeddah 21.49 39.19;Dammam 26.43 50.10;Dubai 25.20 55.27;Abu Dhabi 24.45 54.38;Sharjah 25.35 55.42;Doha 25.29 51.53;Kuwait City 29.38 47.99;" +
        "Muscat 23.59 58.41;Manama 26.23 50.59;Kuala Lumpur 3.14 101.69;Singapore 1.35 103.82;London 51.51 -0.13;New York 40.71 -74.01;Rome 41.90 12.50;Milan 45.46 9.19;Seoul 37.57 126.98;Tokyo 35.68 139.69;Malé 4.18 73.51;Port Louis -20.16 57.50;" +
        "Dhaka 23.81 90.41;Kolkata 22.57 88.36;Delhi 28.61 77.21;Mumbai 19.08 72.88;Chennai 13.08 80.27;Kathmandu 27.72 85.32;Thimphu 27.47 89.64;Colombo 6.93 79.86;Islamabad 33.68 73.05;Karachi 24.86 67.01;Kabul 34.56 69.21;Tehran 35.69 51.39;" +
        "Baghdad 33.31 44.37;Amman 31.95 35.93;Beirut 33.89 35.50;Jerusalem 31.77 35.21;Istanbul 41.01 28.98;Cairo 30.04 31.24;Tripoli 32.89 13.19;Tunis 36.81 10.18;Casablanca 33.57 -7.59;Nairobi -1.29 36.82;Lagos 6.52 3.38;Johannesburg -26.20 28.05;" +
        "Paris 48.86 2.35;Berlin 52.52 13.41;Madrid 40.42 -3.70;Lisbon 38.72 -9.14;Athens 37.98 23.73;Amsterdam 52.37 4.90;Brussels 50.85 4.35;Zurich 47.38 8.54;Vienna 48.21 16.37;Dublin 53.35 -6.26;Stockholm 59.33 18.07;Oslo 59.91 10.75;" +
        "Copenhagen 55.68 12.57;Helsinki 60.17 24.94;Warsaw 52.23 21.01;Bucharest 44.43 26.10;Budapest 47.50 19.04;Zagreb 45.81 15.98;Kyiv 50.45 30.52;Moscow 55.76 37.62;Tashkent 41.30 69.24;Yangon 16.84 96.17;Bangkok 13.76 100.50;Hanoi 21.03 105.85;" +
        "Phnom Penh 11.56 104.92;Jakarta -6.21 106.85;Manila 14.60 120.98;Bandar Seri Begawan 4.90 114.94;Beijing 39.90 116.41;Guangzhou 23.13 113.26;Hong Kong 22.32 114.17;Taipei 25.03 121.57;Sydney -33.87 151.21;Melbourne -37.81 144.96;Perth -31.95 115.86;" +
        "Auckland -36.85 174.76;Washington 38.91 -77.04;Boston 42.36 -71.06;Chicago 41.88 -87.63;Dallas 32.78 -96.80;Houston 29.76 -95.37;Denver 39.74 -104.99;Los Angeles 34.05 -118.24;San Francisco 37.77 -122.42;Seattle 47.61 -122.33;Honolulu 21.31 -157.86;" +
        "Toronto 43.65 -79.38;Montreal 45.50 -73.57;Calgary 51.05 -114.07;Vancouver 49.28 -123.12;Mexico City 19.43 -99.13;São Paulo -23.55 -46.63;Buenos Aires -34.60 -58.38").split(';').associate { l -> l.split(' ').let { p -> p.dropLast(2).joinToString(" ") to (p[p.size - 2].toDouble() to p.last().toDouble()) } }
}
