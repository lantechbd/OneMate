package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.data.AutoPlace
import com.lantechbd.onemate.data.WeatherStore
import com.lantechbd.onemate.data.WxKept
import com.lantechbd.onemate.data.WxPlace
import com.lantechbd.onemate.engine.Sky
import com.lantechbd.onemate.engine.Weather
import com.lantechbd.onemate.engine.WxDay
import com.lantechbd.onemate.engine.WxHour
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples OneMate-454-G1 to G6): the Weather page: today, hour by hour, nine days, and the places.
// ---------------------------------------------------------------------------------------------

private object WxIc {
    val umbrella = listOf("M12 3v3M5 12a7 7 0 0 1 14 0z", "M12 12v7a2 2 0 0 1-4 0")
    val shirt = listOf("M8 4l4 2.5L16 4l5 4-2.5 3.5L17 10.5V20H7v-9.5l-1.5 1L3 8z")
    val car = listOf("M4 16v-4l2-5h12l2 5v4z", "M4 16v2.5M20 16v2.5M7 13h.01M17 13h.01M4 12h16")
    val drop = listOf("M12 3s6 6.5 6 11a6 6 0 0 1-12 0c0-4.5 6-11 6-11z")
    val wind = listOf("M3 9h10a2.5 2.5 0 1 0-2.5-2.5", "M3 13h15a2.5 2.5 0 1 1-2.5 2.5", "M3 17h7")
    val gauge = listOf("M5 18a9 9 0 1 1 14 0", "M12 14l4-4", "M12 14h.01")
    val bolt = listOf("M13 2L4 14h7l-1 8 9-12h-7z")
    val uv = listOf("M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z", "M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M5 19l2-2M17 7l2-2")
    val thermo = listOf("M10 4a2 2 0 0 1 4 0v9a4 4 0 1 1-4 0z", "M12 9v7")
    val pin = listOf("M12 21c4-5 7-8 7-12a7 7 0 0 0-14 0c0 4 3 7 7 12z", "M12 6.5a2.5 2.5 0 1 0 .01 0")
}

private val WARM = Color(0xFFD9822B)
private val COOL = Color(0xFF3B82E8)

// ---- the pictures ----

/** The sun, the moon, clouds, fog and rain of the samples, drawn on a 64 x 64 grid. */
@Composable
internal fun WxPic(sky: Sky, size: Int) {
    val light = WhiteLook.on
    Canvas(Modifier.size(size.dp)) {
        val u = this.size.width / 64f
        val gold = Color(0xFFF6B73C)
        fun sun(x: Float, y: Float, r: Float) {
            drawCircle(gold, r * u, Offset(x * u, y * u))
            for (i in 0 until 8) { val a = Math.toRadians(i * 45.0); val c = cos(a).toFloat(); val s = sin(a).toFloat(); drawLine(gold, Offset((x + (r + 4.5f) * c) * u, (y + (r + 4.5f) * s) * u), Offset((x + (r + 9f) * c) * u, (y + (r + 9f) * s) * u), 3.2f * u, StrokeCap.Round) }
        }
        fun moon(dx: Float, dy: Float, k: Float) {
            fun ring(cx: Float, cy: Float, r: Float) = Rect(Offset((dx + (cx - r) * k) * u, (dy + (cy - r) * k) * u), Size(2 * r * k * u, 2 * r * k * u))
            drawPath(Path().apply { arcTo(ring(27.76f, 32.98f, 17f), 17.2f, 250.2f, true); arcTo(ring(36.81f, 25.99f, 14f), 225.5f, -166.4f, false); close() }, Color(0xFF8C9BE0))
        }
        // Three round heads on a flat foot; of one colour, so they look like one shape
        fun cloud(ink: Color, dx: Float, dy: Float, k: Float) {
            fun p(x: Float, y: Float) = Offset((dx + x * k) * u, (dy + y * k) * u)
            drawCircle(ink, 9.5f * k * u, p(20f, 37.5f))
            drawCircle(ink, 15.5f * k * u, p(33.59f, 30.72f))
            drawCircle(ink, 11.5f * k * u, p(46f, 35.5f))
            drawRect(ink, p(20f, 30f), Size(26f * k * u, 17f * k * u))
        }
        fun fog(y: Float) { listOf(12f to 46f, 20f to 54f, 14f to 42f).forEachIndexed { i, (a, b) -> drawLine(if (light) Color(0xFFA9B6CA) else Color(0xFF8C97A8), Offset(a * u, (y + i * 7f) * u), Offset(b * u, (y + i * 7f) * u), 3.4f * u, StrokeCap.Round) } }
        fun drops(vararg at: Pair<Float, Float>) = at.forEach { (x, y) -> drawLine(COOL, Offset(x * u, y * u), Offset((x - 3.2f) * u, (y + 8f) * u), 3.4f * u, StrokeCap.Round) }
        val pale = if (light) Color(0xFFD5DDEA) else Color(0xFFAEB8C8)
        when (sky) {
            Sky.SUN -> sun(32f, 32f, 12f)
            Sky.FAIR -> { sun(25f, 24f, 10f); cloud(pale, 8f, 9f, 0.86f) }
            Sky.CLOUDY -> { cloud(if (light) Color(0xFFD9E0EC) else Color(0xFF8D97A6), -6f, -6f, 0.8f); cloud(Color(0xFFB9C5D8), 6f, 5f, 0.9f) }
            Sky.FOG -> { sun(32f, 22f, 10f); fog(41f) }
            Sky.MIST -> { cloud(Color(0xFFC9D3E3), 0f, -9f, 1f); fog(44f) }
            Sky.NIGHT -> moon(0f, 2f, 1f)
            Sky.FAIR_NIGHT -> { moon(4f, -6f, 0.8f); cloud(pale, 8f, 9f, 0.86f) }
            Sky.FOG_NIGHT -> { moon(6f, -8f, 0.75f); fog(41f) }
            Sky.RAIN -> { cloud(Color(0xFFAAB8CE), 0f, -9f, 1f); drops(24f to 45f, 34f to 45f, 44f to 45f) }
            Sky.HEAVY -> { cloud(Color(0xFF8FA0BB), 0f, -9f, 1f); drops(20f to 44f, 29f to 47f, 38f to 44f, 47f to 47f) }
            Sky.STORM -> {
                cloud(Color(0xFF8FA0BB), 0f, -9f, 1f)
                drawPath(Path().apply { listOf(35f to 38f, 26f to 50f, 33f to 50f, 30f to 60f, 41f to 46f, 34f to 46f, 38f to 38f).forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * u, y * u) else lineTo(x * u, y * u) }; close() }, gold)
                drops(20f to 44f, 50f to 44f)
            }
            Sky.SNOW -> { cloud(Color(0xFFAAB8CE), 0f, -9f, 1f); listOf(22f to 46f, 33f to 52f, 44f to 46f, 27f to 57f, 40f to 58f).forEach { (x, y) -> drawCircle(Color(0xFF9CC3F5), 2.6f * u, Offset(x * u, y * u)) } }
        }
    }
}

// ---- small helpers ----

private val fahrenheit: Boolean get() = UiSettings.country == "US"
private fun deg(x: Double, bn: Boolean = calBn): String = dg((if (fahrenheit) x * 9.0 / 5.0 + 32.0 else x).roundToInt(), bn) + "°"
private fun local(h: WxHour, p: WxPlace): ZonedDateTime = Instant.ofEpochSecond(h.at).atZone(p.zone)

/** Is the sun up at the beginning of this hour? */
private fun isDay(h: WxHour, p: WxPlace): Boolean { val at = local(h, p).plusMinutes(10L); val (rise, set) = WeatherStore.sun(p, at.toLocalDate()); return at.hour * 60 + at.minute in rise until set }

/** "আজ সকাল ১১:১৬". */
private fun whenText(seconds: Long, bn: Boolean): String {
    val at = Instant.ofEpochSecond(seconds).atZone(java.time.ZoneId.systemDefault())
    val d = at.toLocalDate()
    val today = LocalDate.now()
    val time = islamTime(at.hour * 60 + at.minute, bn)
    val day = if (d == today) t("Today", "আজ") else if (d == today.minusDays(1L)) t("Yesterday", "গতকাল") else CalText.num(d.dayOfMonth, bn) + " " + CalText.month(d.monthValue, bn)
    return if (bn && (d == today || d == today.minusDays(1L))) "$day $time" else "$day, $time"
}

@Composable
internal fun WeatherScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    remember { WeatherStore.ensure(context); true }
    ReportResult(null)
    val nav = rememberKNav("tab0", setOf("tab1", "tab2", "places"))
    val back: () -> Unit = { if (!nav.back()) onBack() }
    val find = rememberPlaceSearch(WeatherStore.at == "auto") { }
    // A new place or a new day brings a new forecast; the kept one is shown until then
    LaunchedEffect(WeatherStore.at, AutoPlace.spot) { WeatherStore.load(context, WeatherStore.at) }
    if (nav.at == "places") { PlacesPage(back, find); return }
    val tab = nav.at.last() - '0'
    val p = WeatherStore.place(WeatherStore.at)
    val k = WeatherStore.kept[WeatherStore.at]
    KPage(
        t("Weather", "আবহাওয়া"), onBack, help = toolHelp("weather"),
        more = listOf(
            HeaderAction(t("Places and notifications", "জায়গা ও নোটিফিকেশন"), Ki.place) { nav.go("places") },
            HeaderAction(t("Bring the newest", "নতুন আবহাওয়া আনুন"), Ki.repeat) { scope.launch { islamToast(context, if (WeatherStore.load(context, WeatherStore.at, true)) t("The newest forecast is shown", "সবশেষ আবহাওয়া দেখানো হচ্ছে") else t("The internet could not be reached", "ইন্টারনেট পাওয়া যায়নি")) } },
        ),
    ) {
        KTabs(listOf(t("Today", "আজ"), t("Hourly", "ঘণ্টায়"), t("9 days", "৯ দিন")), tab) { nav.swap("tab$it") }
        if (p == null) KCard { PlaceWait(islamDay(LocalDate.now(), calBn), { nav.go("places") }, find) }
        else {
            PlaceLine(p, k) { nav.go("places") }
            Forecast(p, k, tab) { scope.launch { WeatherStore.load(context, WeatherStore.at, true) } }
        }
    }
}

@Composable
private fun Forecast(p: WxPlace, k: WxKept?, tab: Int, onAgain: () -> Unit) {
    // Only steps of today and later count; a forecast that has run out of hours is not shown as if it were new
    val now = rememberNow(60_000L)
    val at = Instant.ofEpochMilli(now).atZone(p.zone)
    val hours = remember(k, now / 600_000L) { k?.hours?.filter { it.at > now / 1000L - 3600L || Instant.ofEpochSecond(it.at).atZone(p.zone).toLocalDate() == at.toLocalDate() } ?: emptyList() }
    val run = Weather.next(hours, now / 1000L, 24)
    if (k == null || run.size < 2) Waiting(onAgain)
    else when (tab) { 0 -> TodayPart(p, hours, run, at); 1 -> HourPart(p, run); else -> DaysPart(hours, at) }
}

@Composable
private fun PlaceLine(p: WxPlace, k: WxKept?, onPlaces: () -> Unit) {
    val bn = calBn
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onPlaces), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SvgIcon(WxIc.pin, 18.dp, Kc.blue, 2f)
            Tx(if (bn) p.bn else p.en, 16.0, 600, lines = 1)
            SvgIcon(Ki.down, 16.dp, Kc.ink, 2.2f)
            if (p.key == "auto") AutoTag()
        }
        Spacer(Modifier.weight(1f))
        if (k != null) Tx(whenText(k.brought, bn), 12.0, 500, if (System.currentTimeMillis() / 1000L - k.brought > 12 * 3600L) Kc.amber else Kc.muted, lines = 1)
    }
}

/** While the first forecast comes, or when it could not be brought. */
@Composable
private fun Waiting(onAgain: () -> Unit) {
    KCard(h = 16.0, v = 16.0) {
        if (WeatherStore.failed && WeatherStore.busy.isEmpty()) {
            Tx(t("The weather could not be brought", "আবহাওয়া আনা যায়নি"), 16.0, 600)
            Tx(t("Switch on the internet and try again.", "ইন্টারনেট চালু করে আবার চাপুন।"), 13.0, color = Kc.muted, modifier = Modifier.padding(top = 5.dp, bottom = 12.dp))
            KBtn(t("Try again", "আবার আনুন"), Modifier.fillMaxWidth(), Ki.repeat, height = 44, size = 14.5, onClick = onAgain)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) { Spinner(); Tx(t("Bringing the weather…", "আবহাওয়া আসছে…"), 14.5, 500, Kc.soft) }
            Gap(18.0)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) { Column(Modifier.weight(1f)) { Bone(110, 52); Gap(10.0); Bone(140, 15) }; Bone(92, 78) }
            Gap(20.0)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { repeat(6) { Bone(34, 56) } }
        }
    }
}

@Composable
private fun Source() {
    val context = LocalContext.current
    Tx(t("Data: ", "তথ্য: ") + "MET Norway (CC BY 4.0)", 11.5, color = Kc.muted, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { context.openUrl("https://api.met.no/doc/License") }, line = 17.0, align = TextAlign.Center)
}

// ---- today (G1, G4, G6) ----

@Composable
private fun TodayPart(p: WxPlace, hours: List<WxHour>, run: List<WxHour>, now: ZonedDateTime) {
    val bn = calBn
    val h = run[0]
    val (rise, set) = WeatherStore.sun(p, now.toLocalDate())
    val day = Weather.days(hours, now, 1).firstOrNull()
    KCard(h = 16.0, v = 0.0) {
        Gap(12.0)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Tx(deg(h.temp, bn), 64.0, 600, line = 74.0, lines = 1, spacing = -1.0)
                Tx(Weather.word(h, isDay(h, p), bn), 17.0, 600, line = 24.0, lines = 1)
                val f = deg(Weather.feels(h), bn)
                Tx(if (bn) "গায়ে লাগছে $f-এর মতো" else "Feels like $f", 13.0, color = Kc.muted, line = 20.0, lines = 1)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                WxPic(Weather.sky(h, isDay(h, p)), 112)
                if (day != null) Mix(Bit("↑ " + deg(day.high, bn), 15.0, 600, WARM), Bit("    ", 11.0), Bit("↓ " + deg(day.low, bn), 15.0, 600, COOL))
            }
        }
        Gap(12.0)
        KLine()
        val (lead, rest) = Weather.headline(hours, now, rise, set, bn)
        androidx.compose.foundation.text.BasicText(
            androidx.compose.ui.text.buildAnnotatedString {
                if (lead.isNotEmpty()) { pushStyle(androidx.compose.ui.text.SpanStyle(color = Kc.blue, fontWeight = FontWeight.SemiBold)); append(lead); pop() }
                append(rest)
            },
            modifier = Modifier.padding(top = 11.dp), style = txStyle(14.0, 500, line = 21.0),
        )
        Gap(14.0)
    }
    val six = run.take(6)
    val wet = six.any { Weather.wet(it) }
    KCard(h = 8.0, v = 13.0) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            six.forEachIndexed { i, x ->
                Column(Modifier.width(50.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Tx(if (i == 0) t("Now", "এখন") else Weather.hourShort(local(x, p).hour, bn), 11.5, color = Kc.muted, lines = 1)
                    WxPic(Weather.sky(x, isDay(x, p)), 32)
                    Tx(deg(x.temp, bn), 15.5, 600, lines = 1)
                    if (wet) Tx(if (Weather.wet(x)) mm(x.rain, bn) else "–", 11.0, 600, Kc.blue, line = 15.0, lines = 1)
                }
            }
        }
    }
    if (run.take(12).any { Weather.wet(it) }) RainCard(p, run.take(12))
    KHead(t("TODAY'S TIPS", "আজকের পরামর্শ"), top = 2.0)
    KCard(h = 14.0, v = 3.0) {
        Weather.tips(hours, now, set, bn).forEachIndexed { i, x ->
            if (i > 0) KLine()
            val (icon, ink) = when (x.kind) {
                0 -> WxIc.umbrella to Kc.blue
                1 -> WxIc.bolt to Kc.amber
                2 -> WxIc.shirt to if (x.good) Kc.amber else Kc.violet
                3 -> WxIc.car to Kc.violet
                4 -> WxIc.thermo to Kc.red
                5 -> WxIc.thermo to COOL
                6 -> WxIc.uv to Kc.amber
                else -> WxIc.wind to Kc.teal
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SvgIcon(icon, 21.dp, ink, 1.8f)
                Column(Modifier.weight(1f)) { Tx(x.title, 14.5, 500, line = 20.0, lines = 2); Tx(x.sub, 12.0, color = Kc.muted, line = 17.0, lines = 2) }
            }
        }
    }
    val uv = run.filter { local(it, p).toLocalDate() == now.toLocalDate() }.mapNotNull { it.uv.takeIf { u -> !u.isNaN() } }.maxOrNull() ?: 0.0
    KCard(h = 6.0, v = 14.0) {
        val fact: @Composable androidx.compose.foundation.layout.RowScope.(List<String>, Color, String, String) -> Unit = { icon, ink, name, value ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SvgIcon(icon, 20.dp, ink, 1.8f)
                Tx(name, fit(name, 11.5, 104.0), color = Kc.muted, lines = 1)
                Tx(value, 14.5, 600, line = 20.0, lines = 1)
            }
        }
        val none = "–"
        Row(Modifier.fillMaxWidth()) {
            fact(WxIc.drop, Kc.blue, t("Humidity", "আর্দ্রতা"), if (h.rh.isNaN()) none else dg(h.rh.roundToInt(), bn) + "%")
            fact(WxIc.wind, Kc.teal, Weather.windName(h.dir, bn), if (h.wind.isNaN()) none else if (bn) dg((h.wind * 3.6).roundToInt(), true) + " কিমি" else "${(h.wind * 3.6).roundToInt()} km/h")
            fact(WxIc.uv, Kc.amber, t("UV index", "রোদের তেজ"), dg(uv.roundToInt(), bn) + ", " + Weather.uvWord(uv, bn))
        }
        Gap(15.0)
        Row(Modifier.fillMaxWidth()) {
            fact(ClockIc.rise, Kc.amber, t("Sunrise", "সূর্যোদয়"), if (bn) islamClock(rise, true) else islamTime(rise, false))
            fact(ClockIc.set, Kc.red, t("Sunset", "সূর্যাস্ত"), if (bn) islamClock(set, true) else islamTime(set, false))
            fact(WxIc.gauge, Kc.violet, t("Pressure", "বায়ুচাপ"), if (h.press.isNaN()) none else dg(h.press.roundToInt(), bn) + if (bn) "" else " hPa")
        }
    }
    Source()
}

private fun one(x: Double, bn: Boolean): String = dg("%.1f".format(java.util.Locale.US, x), bn)
private fun mm(x: Double, bn: Boolean): String = dg(if (x >= 10.0) x.roundToInt().toString() else "%.1f".format(java.util.Locale.US, x), bn)

/** How much rain in which of the next twelve hours. */
@Composable
private fun RainCard(p: WxPlace, run: List<WxHour>) {
    val bn = calBn
    KCard(h = 12.0, v = 12.0) {
        Row(Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 4.dp)) {
            Tx(t("When and how much rain", "কখন কত বৃষ্টি"), 14.0, 600, modifier = Modifier.weight(1f), lines = 1)
            Tx(if (bn) "মোট ${one(run.sumOf { it.rain }, true)} মিমি" else "${one(run.sumOf { it.rain }, false)} mm in all", 12.5, 500, Kc.muted, lines = 1)
        }
        val top = maxOf(9.2, run.maxOf { it.rain })
        Row(Modifier.fillMaxWidth().height(84.dp), verticalAlignment = Alignment.Bottom) {
            run.forEach { h ->
                val on = Weather.wet(h)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (on) Tx(mm(h.rain, bn), 10.0, 600, Kc.blue, lines = 1)
                    Box(
                        Modifier.size(width = 15.dp, height = (if (on) h.rain / top * 58.0 else 2.0).coerceAtLeast(2.0).dp).clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                            .background(if (h.rain >= 4.0) COOL else if (on) Color(0xFF8DB8F4) else if (WhiteLook.on) Color(0xFFE6ECF6) else Kc.track),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, top = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(0, 4, 8, run.size - 1).filter { it < run.size }.distinct().forEachIndexed { i, x -> val hour = local(run[x], p).hour; Tx(if (i == 3) Weather.hourShort(hour, bn) else Weather.hour(hour, bn), 11.0, color = Kc.muted, lines = 1) }
        }
    }
}

// ---- hour by hour (G2) ----

@Composable
private fun HourPart(p: WxPlace, run: List<WxHour>) {
    val bn = calBn
    KCard(h = 0.0, v = 0.0) {
        Gap(14.0)
        Tx(t("Temperature", "তাপমাত্রা"), 14.0, 600, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
        Column(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            val wide = 45.0 * run.size
            TempLine(run.map { it.temp }, wide)
            Row(Modifier.width(wide.dp)) { run.forEachIndexed { i, h -> Tx(if (i == 0) t("Now", "এখন") else Weather.hourShort(local(h, p).hour, bn), 11.5, color = Kc.muted, modifier = Modifier.width(45.dp), line = 18.0, align = TextAlign.Center, lines = 1) } }
        }
        Gap(12.0)
    }
    KCard(h = 14.0, v = 3.0) {
        // The next hours first, then wider steps; an hour with rain is never left out
        val pick = (listOf(1, 2, 3, 5, 7, 9, 13, 18, 20) + run.indices.filter { it > 0 && Weather.wet(run[it]) }).filter { it < run.size }.distinct().sorted()
        pick.forEachIndexed { n, i ->
            val h = run[i]
            if (n > 0) KLine()
            Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Tx(Weather.hour(local(h, p).hour, bn), 14.5, 500, modifier = Modifier.width(86.dp), lines = 1)
                WxPic(Weather.sky(h, isDay(h, p)), 28)
                Tx(Weather.word(h, isDay(h, p), bn), 13.0, color = Kc.soft, modifier = Modifier.weight(1f), lines = 1)
                if (Weather.wet(h)) Tx(mm(h.rain, bn) + t(" mm", " মিমি"), 12.5, 600, Kc.blue, lines = 1)
                Tx(deg(h.temp, bn), 16.0, 600, lines = 1)
            }
        }
    }
    Source()
}

/** A smooth line through the temperatures with a number over each point. */
@Composable
private fun TempLine(v: List<Double>, wide: Double) {
    val bn = calBn
    val measure = rememberTextMeasurer()
    val ink = Kc.ink
    val amber = Kc.amber
    val card = Kc.card
    Canvas(Modifier.size(width = wide.dp, height = 96.dp)) {
        if (v.size < 2) return@Canvas
        val low = v.min()
        val span = (v.max() - low).coerceAtLeast(4.0)
        val one = size.width / v.size
        val p = v.mapIndexed { i, x -> Offset(one * (i + 0.5f), size.height - 10.dp.toPx() - ((x - low + 1.0) / (span + 1.0) * (size.height - 42.dp.toPx())).toFloat()) }
        val path = Path().apply {
            moveTo(p[0].x, p[0].y)
            for (i in 1 until p.size) { val a = p[maxOf(0, i - 2)]; val b = p[i - 1]; val c = p[i]; val d = p[minOf(p.size - 1, i + 1)]; cubicTo(b.x + (c.x - a.x) / 6f, b.y + (c.y - a.y) / 6f, c.x - (d.x - b.x) / 6f, c.y - (d.y - b.y) / 6f, c.x, c.y) }
        }
        drawPath(Path().apply { addPath(path); lineTo(p.last().x, size.height); lineTo(p.first().x, size.height); close() }, Brush.verticalGradient(listOf(Color(0x4DF6B73C), Color(0x00F6B73C)), 0f, size.height))
        drawPath(path, amber, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
        p.forEachIndexed { i, o ->
            drawCircle(amber, 4.7.dp.toPx(), o)
            drawCircle(card, 2.5.dp.toPx(), o)
            val word = measure.measure(deg(v[i], bn), TextStyle(color = ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            drawText(word, topLeft = Offset(o.x - word.size.width / 2f, o.y - 7.dp.toPx() - word.size.height))
        }
    }
}

// ---- nine days (G3) ----

@Composable
private fun DaysPart(hours: List<WxHour>, now: ZonedDateTime) {
    val bn = calBn
    val days = remember(hours, now.toLocalDate()) { Weather.days(hours, now) }
    // The names of the waves are those of the weather office of Bangladesh
    Weather.wave(days, bn)?.takeIf { now.zone.id == "Asia/Dhaka" }?.let { (cold, title, text) ->
        KCard(h = 14.0, v = 12.0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SvgIcon(WxIc.thermo, 24.dp, if (cold) COOL else Kc.red, 1.8f)
                Column(Modifier.weight(1f)) { Tx(title, 14.5, 600, line = 20.0); Tx(text, 12.5, color = Kc.muted, line = 18.0) }
            }
        }
    }
    KCard(h = 14.0, v = 3.0) {
        val lo = days.minOf { it.low } - 1.2
        val hi = days.maxOf { it.high } + 1.2
        days.forEachIndexed { i, d -> if (i > 0) KLine(); DayLine(d, i == 0, lo, hi) }
    }
    KCard(h = 14.0, v = 12.0) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Tx(if (bn) "আগামী ${dg(days.size, true)} দিনে বৃষ্টি" else "Rain in the next ${days.size} days", 14.5, 600, line = 20.0)
                Tx(Weather.rainDays(days, bn), 12.5, color = Kc.muted, line = 18.0)
            }
            Tx(dg(days.sumOf { it.rain }.roundToInt(), bn) + t(" mm", " মিমি"), 18.0, 600, Kc.blue, lines = 1)
        }
    }
    Source()
}

@Composable
private fun DayLine(d: WxDay, today: Boolean, lo: Double, hi: Double) {
    val bn = calBn
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Column(Modifier.width(86.dp)) {
            Tx(if (today) t("Today", "আজ") else CalText.dayName(d.date.dayOfWeek.value, bn), 14.5, 500, line = 18.0, lines = 1)
            Tx(CalText.num(d.date.dayOfMonth, bn) + " " + CalText.month(d.date.monthValue, bn), 11.0, color = Kc.muted, line = 14.0, lines = 1)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            WxPic(d.sky, 30)
            if (d.rain >= 1.0) Tx(mm(d.rain, bn) + t(" mm", " মিমি"), 10.0, 600, COOL, lines = 1)
        }
        val cold = Weather.coldLevel(d.low) > 0
        Tx(deg(d.low, bn), 14.5, if (cold) 600 else 400, if (cold) COOL else Kc.muted, Modifier.width(27.dp), align = TextAlign.End, lines = 1)
        BoxWithConstraints(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(if (WhiteLook.on) Color(0xFFEEF1F6) else Kc.track)) {
            val w = maxWidth.value
            val a = ((d.low - lo) / (hi - lo)).toFloat().coerceIn(0f, 1f)
            val z = ((d.high - lo) / (hi - lo)).toFloat().coerceIn(a, 1f)
            Box(Modifier.offset(x = (w * a).dp).size(width = (w * (z - a)).coerceAtLeast(6f).dp, height = 6.dp).clip(RoundedCornerShape(3.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF6FA0F2), Color(0xFFF2A93B)))))
        }
        Tx(deg(d.high, bn), 14.5, 600, if (Weather.heatLevel(d.high) > 0) Kc.red else Kc.ink, Modifier.width(27.dp), lines = 1)
    }
}

// ---- places and reminders (G5) ----

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PlacesPage(onBack: () -> Unit, onFind: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var query by remember { mutableStateOf("") }
    var drop by remember { mutableStateOf<String?>(null) }
    val q = query.trim()
    KPage(t("Places", "জায়গা"), onBack) {
        KSearch(query, t("A district or a city", "জেলা বা শহরের নাম লিখুন"), gap = 14.0, top = 0.0) { query = it.take(30) }
        if (q.isNotEmpty()) {
            val found = remember(q) { WeatherStore.all.filter { p -> p.en.contains(q, true) || p.bn.contains(q) || p.landEn.contains(q, true) || p.landBn.contains(q) }.take(25) }
            if (found.isEmpty()) KNote(t("Nothing found", "কিছু পাওয়া যায়নি"), top = 16.0) else KCard(h = 14.0, v = 3.0) { found.forEachIndexed { i, p -> KRow(if (bn) p.bn else p.en, if (bn) p.landBn else p.landEn, WxIc.pin, line = i > 0, onClick = { if (p.key !in WeatherStore.places) WeatherStore.keep(context, WeatherStore.places + p.key); WeatherStore.show(context, p.key); query = ""; onBack() }) } }
        } else {
        (listOf("auto") + WeatherStore.places).forEach { key ->
            LaunchedEffect(key, AutoPlace.spot) { WeatherStore.load(context, key) }
            val p = WeatherStore.place(key)
            val k = WeatherStore.kept[key]
            Column(
                Modifier.fillMaxWidth().padding(bottom = 10.dp).kBox(18, if (key == WeatherStore.at && WhiteLook.on.not()) Kc.field else null)
                    .combinedClickable(onLongClick = { if (key != "auto") drop = key }) { if (p == null) onFind() else { WeatherStore.show(context, key); onBack() } }.padding(horizontal = 14.dp, vertical = 11.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    Column(Modifier.weight(1f)) {
                        Tx(if (p == null) t("My place", "আমার জায়গা") else if (bn) p.bn else p.en, 16.0, 600, line = 22.0, lines = 1)
                        val there = p?.let { Instant.now().atZone(it.zone) }
                        val other = there != null && there.offset != ZonedDateTime.now().offset
                        Tx(
                            if (key == "auto") (if (p == null) t("Auto, tap to find it", "অটো, খুঁজতে চাপুন") else t("Auto, where you are", "অটো, আপনার জায়গা"))
                            else listOfNotNull(p?.let { if (bn) it.landBn else it.landEn }?.ifEmpty { null }, if (other) islamTime(there!!.hour * 60 + there.minute, bn) else null).joinToString(", "),
                            12.0, color = Kc.muted, line = 17.0, lines = 1,
                        )
                    }
                    val now = System.currentTimeMillis() / 1000L
                    val h = k?.let { Weather.next(it.hours, now, 1).firstOrNull() }
                    if (p != null && h != null) {
                        WxPic(Weather.sky(h, isDay(h, p)), 40)
                        Column(Modifier.width(62.dp), horizontalAlignment = Alignment.End) {
                            Tx(deg(h.temp, bn), 25.0, 600, line = 30.0, lines = 1)
                            Weather.days(k.hours, Instant.ofEpochSecond(now).atZone(p.zone), 1).firstOrNull()?.let { Tx("↑${deg(it.high, bn)} ↓${deg(it.low, bn)}", 11.5, color = Kc.muted, lines = 1) }
                        }
                    } else if (key in WeatherStore.busy) Spinner(20) else Tx("–", 20.0, 600, Kc.muted)
                }
            }
        }
        KHead(t("NOTIFICATIONS", "নোটিফিকেশন"), top = 6.0)
        KCard(h = 14.0, v = 3.0) {
            val line: @Composable (List<String>, String, String, Boolean, (Boolean) -> Unit) -> Unit = { icon, title, sub, on, act ->
                Row(Modifier.fillMaxWidth().clickable { act(!on); if (!on) { askNotes(context); islamToast(context, t("It tells from the forecast of your last visit. Open this page once a day to keep it right.", "শেষবার এই পেজ খোলার সময়ের পূর্বাভাস থেকে জানাবে। ঠিক খবর পেতে দিনে একবার পেজটি খুলুন।")) } }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SvgIcon(icon, 21.dp, Kc.blue, 1.8f)
                    Column(Modifier.weight(1f)) { Tx(title, 14.5, 500, line = 20.0, lines = 1); Tx(sub, 12.0, color = Kc.muted, line = 17.0, lines = 1) }
                    SettingSwitch(on)
                }
            }
            line(ClockIc.alarm, t("The day's weather in the morning", "সকালে দিনের আবহাওয়া"), t("Every day at 7 AM", "প্রতিদিন সকাল ৭টায়"), WeatherStore.morning) { WeatherStore.tell(context, morning = it) }
            KLine()
            line(WxIc.umbrella, t("Tell me before rain", "বৃষ্টির আগে জানাবে"), t("1 hour before", "১ ঘণ্টা আগে"), WeatherStore.rain) { WeatherStore.tell(context, rain = it) }
            KLine()
            line(WxIc.thermo, t("Cold and heat waves", "শৈত্যপ্রবাহ ও তাপপ্রবাহ"), t("On the evening before", "আগের দিন সন্ধ্যায়"), WeatherStore.wave) { WeatherStore.tell(context, wave = it) }
        }
        }
    }
    drop?.let { key -> WeatherStore.place(key)?.let { p -> KAsk(if (bn) "${p.bn} তালিকা থেকে সরাবেন?" else "Take ${p.en} off the list?", "", t("Take off", "সরান"), danger = true, onClose = { drop = null }) { WeatherStore.keep(context, WeatherStore.places - key) } } }
}
