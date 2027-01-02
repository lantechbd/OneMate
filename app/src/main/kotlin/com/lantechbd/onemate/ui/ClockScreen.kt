package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.data.CalendarStore
import com.lantechbd.onemate.data.ClockAlerts
import com.lantechbd.onemate.data.ClockStore
import com.lantechbd.onemate.data.IslamStore
import com.lantechbd.onemate.engine.ClockMath
import com.lantechbd.onemate.engine.ClockTimer
import com.lantechbd.onemate.engine.EverydayMath
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples OneMate-454-D1 to D10): the Clock page with the alarm, the timer and the stopwatch in it.
// The alarm pages are in ClockAlarms.kt.
// ---------------------------------------------------------------------------------------------

internal object ClockIc {
    val sun = listOf("M12 8a4 4 0 1 0 .01 0", "M12 2v2.5M12 19.5V22M2 12h2.5M19.5 12H22M5 5l1.7 1.7M17.3 17.3L19 19M5 19l1.7-1.7M17.3 6.7L19 5")
    val moon = listOf("M20 14.5A8.5 8.5 0 1 1 9.5 4a7 7 0 0 0 10.5 10.5z")
    val rise = listOf("M3 19h18M6.5 15a5.5 5.5 0 0 1 11 0", "M12 9V3M9 5.5L12 3l3 2.5")
    val set = listOf("M3 19h18M6.5 15a5.5 5.5 0 0 1 11 0", "M12 3v6M9 6.5L12 9l3-2.5")
    val digits = listOf("M3 7h18v10H3z", "M8 10v4M12 10h.01M12 14h.01M16 10v4")
    val full = listOf("M4 9V4h5M20 9V4h-5M4 15v5h5M20 15v5h-5")
    val pause = listOf("M8 5v14M16 5v14")
    val play = listOf("M7 4.5v15l12-7.5z")
    val flag = listOf("M6 21V4h11l-2 4 2 4H6")
    val share = listOf("M12 15V3M8 7l4-4 4 4", "M5 12v8h14v-8")
    val reset = listOf("M4 12a8 8 0 1 0 2.5-5.8L4 8.5", "M4 4v4.5h4.5")
    val snooze = listOf("M5 7h6l-6 7h6", "M14 11h5l-5 6h5")
    val buzz = listOf("M8 5h8v14H8z", "M4 9v6M20 9v6")
    val sound = listOf("M5 10v4h3l5 4V6l-5 4z", "M16 9a4 4 0 0 1 0 6")
    val rising = listOf("M4 18l5-5 4 3 7-9")
    val sum = listOf("M6 3h12v18H6z", "M9 7h6M9 12h.01M12 12h.01M15 12h.01M9 16h.01M12 16h.01M15 16h.01")
    val alarm = listOf("M12 6a7 7 0 1 0 .01 0", "M12 10v3l2 2", "M5 3L2.5 5.5M19 3l2.5 2.5M7 19l-2 2M17 19l2 2")
    val name = listOf("M5 3h10l4 4v14H5z", "M15 3v4h4", "M8 12h8M8 16h5")
    val swap = listOf("M7 7h13M16 3l4 4-4 4M17 17H4M8 13l-4 4 4 4")
}

/** The word before (Bangla) or after (English) the digits of a time. */
internal fun dayPart(minute: Int, bn: Boolean): String = islamTime(minute, bn).let { s -> if (bn) s.substringBefore(' ') else s.substringAfterLast(' ') }

/** A time with its small word: "সকাল ৭:৩০" or "7:30 AM". */
@Composable
internal fun TimeMix(minute: Int, size: Double, small: Double, modifier: Modifier = Modifier, ink: Color = Kc.ink, line: Double = 0.0, smallWeight: Int = 500, digits: String? = null) {
    val bn = calBn
    // The gap between the two is a space of the large size
    val big = digits ?: islamClock(minute, bn)
    if (bn) Mix(Bit(dayPart(minute, true), small, smallWeight), Bit(" $big", size, 600), modifier = modifier, ink = ink, line = line) else Mix(Bit("$big ", size, 600), Bit(dayPart(minute, false), small, smallWeight), modifier = modifier, ink = ink, line = line)
}

/** The moment now, again and again: once a second, or faster with [every]. */
@Composable
internal fun rememberNow(every: Long = 1000L): Long {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(every) { while (true) { now = System.currentTimeMillis(); delay(if (every >= 1000L) every - now % every else every) } }
    return now
}

/** The tools that open this page, each at its own part. */
internal val CLOCK_KEYS = setOf("ev_clock", "ev_alarm", "ev_timer", "ev_stopwatch")

@Composable
internal fun ClockScreen(start: String, onBack: () -> Unit) {
    val context = LocalContext.current
    remember { ClockStore.ensure(context); IslamStore.ensure(context); CalendarStore.ensure(context); true }
    ReportResult(null)
    val nav = rememberKNav(when (start) { "ev_alarm" -> "tab1"; "ev_timer" -> "tab2"; "ev_stopwatch" -> "tab3"; else -> "tab0" }, setOf("compare"))
    val back: () -> Unit = { if (!nav.back()) onBack() }
    when {
        nav.at == "compare" -> ComparePage(back)
        nav.at == "new" -> AlarmEditPage(0, back)
        nav.at.startsWith("edit:") -> AlarmEditPage(nav.at.substringAfter(':').toInt(), back)
        else -> {
            val tab = nav.at.last() - '0'
            var night by remember { mutableStateOf(false) }
            KPage(
                t("Clock", "ঘড়ি"), onBack, help = toolHelp("clock"),
                more = listOf(
                    HeaderAction(t("Night clock", "রাতের ঘড়ি"), ClockIc.moon) { night = true },
                    HeaderAction(t("Compare times", "সময় মেলান"), ClockIc.swap) { nav.go("compare") },
                ),
                over = { if (tab == 1) KFab(modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 22.dp)) { nav.go("new") } },
            ) {
                KTabs(listOf(t("Clock", "ঘড়ি"), t("Alarm", "অ্যালার্ম"), t("Timer", "টাইমার"), t("Stopwatch", "স্টপওয়াচ")), tab) { nav.swap("tab$it") }
                when (tab) {
                    0 -> ClockTab({ night = true }, { nav.swap("tab1") }, { nav.go("compare") })
                    1 -> AlarmsTab { nav.go("edit:$it") }
                    2 -> TimerTab()
                    else -> WatchTab()
                }
            }
            if (night) NightClock { night = false }
        }
    }
}

// ---- the clock (D1, D2) ----

/** The face with its hands. */
@Composable
private fun Dial(at: ZonedDateTime, modifier: Modifier) {
    val bn = calBn
    val measure = rememberTextMeasurer()
    val light = WhiteLook.on
    val ring = if (light) Color(0xFFEDF2FC) else Kc.field
    val face = if (light) Color.White else Kc.card
    val ink = Kc.ink
    val minor = if (light) Color(0xFF8A9099) else Kc.muted
    val mark = if (light) Color(0xFFC9CFD9) else Kc.track
    val blue = Kc.blue
    Canvas(modifier) {
        val u = size.width / 220f
        val c = Offset(size.width / 2f, size.height / 2f)
        fun spot(deg: Float, r: Float) = Math.toRadians(deg.toDouble()).let { Offset(c.x + (r * u * sin(it)).toFloat(), c.y - (r * u * cos(it)).toFloat()) }
        drawCircle(ring, 106f * u, c)
        drawCircle(face, 97f * u, c)
        for (i in 0 until 60) if (i % 5 != 0) drawLine(mark, spot(i * 6f, 91f), spot(i * 6f, 88f), 1.2f * u, StrokeCap.Round)
        for (i in 1..12) {
            val main = i % 3 == 0
            val word = measure.measure(dg(i, bn), TextStyle(color = if (main) ink else minor, fontSize = ((if (main) 18f else 14f) * u).toSp(), fontWeight = if (main) FontWeight.SemiBold else FontWeight.Medium, fontFamily = InterFamily))
            val p = spot(i * 30f, 79f)
            drawText(word, topLeft = Offset(p.x - word.size.width / 2f, p.y - word.size.height / 2f))
        }
        fun hand(deg: Float, length: Float, wide: Float, color: Color, back: Float = 0f) = drawLine(color, if (back > 0f) spot(deg + 180f, back) else c, spot(deg, length), wide * u, StrokeCap.Round)
        hand((at.hour % 12 + at.minute / 60f) * 30f, 46f, 6.5f, ink)
        hand((at.minute + at.second / 60f) * 6f, 68f, 4.6f, ink)
        hand(at.second * 6f, 74f, 2f, blue, 16f)
        drawCircle(blue, 5.5f * u, c)
        drawCircle(Color.White, 2f * u, c)
    }
}

@Composable
private fun ClockTab(onNight: () -> Unit, onAlarms: () -> Unit, onCompare: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val ms = rememberNow()
    val now = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
    val today = now.toLocalDate()
    val minute = now.hour * 60 + now.minute
    val digits = islamClock(minute, bn) + ":" + dg(now.second.toString().padStart(2, '0'), bn)
    KCard(h = 0.0, v = 0.0) {
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 15.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (ClockStore.digital) {
                    Gap(34.0)
                    Tx(dayPart(minute, bn), 20.0, 500, Kc.soft)
                    Tx(digits, 58.0, 600, line = 76.0, lines = 1)
                    Gap(16.0)
                } else {
                    Dial(now, Modifier.size(206.dp))
                    Gap(5.0)
                    TimeMix(minute, 33.0, 17.0, line = 42.0, digits = digits)
                }
                Tx(CalText.dateLong(today, bn), 14.5, 500, modifier = Modifier.padding(top = 3.dp), lines = 1)
                Mix(
                    Bit(EverydayMath.bangla(today).let { d -> if (bn) CalText.bangla(today) else "${d.day} ${CalText.banglaMonths(false)[d.month]} ${d.year}" }, 13.5, 600, Kc.green), Bit("   ·   ", 13.5, 400, Kc.faint), Bit(CalText.hijri(today, CalendarStore.shift, bn) ?: "", 13.5, 600, Kc.violet),
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            Box(Modifier.align(Alignment.TopStart).padding(5.dp)) { KIcon(if (ClockStore.digital) Ki.clock else ClockIc.digits, Kc.blue, 21, 40, 1.8f) { ClockStore.setDigital(context, !ClockStore.digital) } }
            Box(Modifier.align(Alignment.TopEnd).padding(5.dp)) { KIcon(ClockIc.full, Kc.blue, 19, 40, 2f, onNight) }
        }
    }
    val place = IslamStore.settings
    val day = if (place.known) IslamStore.day(today) else null
    val next = ClockAlerts.first(ms)
    var ask by remember { mutableStateOf(false) }
    KCard(h = 8.0, v = 12.0) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val sun: (Int?) -> String = { m -> if (!place.known) t("Set place", "জেলা দিন") else m?.let { if (bn) islamClock(it, true) else islamTime(it, false) } ?: "–" }
            SmallFact(ClockIc.rise, Kc.amber, t("Sunrise", "সূর্যোদয়"), sun(day?.sunrise), !place.known, Modifier.weight(1f), if (place.known) null else ({ ask = true }))
            SmallFact(ClockIc.set, Kc.red, t("Sunset", "সূর্যাস্ত"), sun(day?.maghrib), !place.known, Modifier.weight(1f), if (place.known) null else ({ ask = true }))
            SmallFact(Ki.bell, Kc.blue, t("Next alarm", "পরের অ্যালার্ম"), next?.let { (_, at) -> Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).let { islamTime(it.hour * 60 + it.minute, bn) } } ?: t("None", "নেই"), false, Modifier.weight(1f), onAlarms)
        }
    }
    if (ask) { val locate = rememberLocate(false); DistrictDialog(place.district, place.phonePlace, { ask = false }, { IslamStore.save(context, IslamStore.settings.copy(auto = true)); locate() }) { i -> ask = false; IslamStore.pick(context, i) } }
    var add by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Tx(t("WORLD CLOCK", "বিশ্বঘড়ি"), 13.0, 600, Kc.muted, Modifier.weight(1f), lines = 1)
        SmallBtn(t("Add city", "শহর যোগ করুন"), Ki.plus, 2.4f) { add = true }
    }
    KCard(h = 14.0, v = 3.0) {
        if (ClockStore.cities.isEmpty()) Tx(t("Add the city of someone you call.", "যাকে কল করেন তাঁর শহর যোগ করুন।"), 13.5, color = Kc.muted, modifier = Modifier.padding(vertical = 13.dp))
        ClockStore.cities.mapNotNull { ClockMath.city(it) }.forEachIndexed { i, c ->
            val there = now.withZoneSameInstant(ZoneId.of(c.zone))
            val sun = there.hour in 6..17
            KRow(if (bn) c.bn else c.en, ClockMath.gap(c.zone, now, bn), if (sun) ClockIc.sun else ClockIc.moon, if (sun) Kc.amber else (if (WhiteLook.on) Color(0xFF3949AB) else Kc.violet), line = i > 0, pad = 9.0, gap = 11.0) {
                Tx(islamTime(there.hour * 60 + there.minute, bn), 16.5, 600, lines = 1)
            }
        }
    }
    KBtn(t("See another time of the day", "অন্য সময়ে কোথায় কয়টা বাজবে"), Modifier.fillMaxWidth(), ClockIc.swap, height = 44, size = 14.0, onClick = onCompare)
    if (add) CityDialog(now) { add = false }
}

/** An icon, a small name and a value under it; three of them stand in a card. */
@Composable
internal fun SmallFact(icon: List<String>, ink: Color, name: String, value: String, ask: Boolean, modifier: Modifier, onClick: (() -> Unit)?) {
    Column(modifier.clip(RoundedCornerShape(10.dp)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SvgIcon(icon, 20.dp, ink, 1.9f)
        Tx(name, 11.5, color = Kc.muted, lines = 1)
        Tx(value, 14.5, 600, if (ask) Kc.blue else Kc.ink, lines = 1)
    }
}

/** The small soft blue button beside a heading. */
@Composable
internal fun SmallBtn(text: String, icon: List<String>, width: Float = 2.2f, onClick: () -> Unit) {
    Row(
        Modifier.height(32.dp).clip(RoundedCornerShape(11.dp)).background(Kc.blueBg).clickable(onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) { SvgIcon(icon, 14.dp, Kc.blueInk, width); Tx(text, 12.5, 600, Kc.blueInk, lines = 1) }
}

/** The cities with their time now; a tap adds or takes one away. */
@Composable
private fun CityDialog(now: ZonedDateTime, onClose: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var query by remember { mutableStateOf("") }
    val q = query.trim()
    val found = remember(q) { ClockMath.CITIES.filter { c -> q.isEmpty() || listOf(c.en, c.landEn).any { it.contains(q, ignoreCase = true) } || c.bn.contains(q) || c.landBn.contains(q) } }
    CalDialog(onClose) {
        Tx(t("World clock", "বিশ্বঘড়ি"), 17.0, 600)
        KSearch(query, t("City or country", "শহর বা দেশ"), gap = 0.0, top = 0.0) { query = it.take(30) }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
            items(found.size) { i ->
                val c = found[i]
                val on = c.en in ClockStore.cities
                val there = now.withZoneSameInstant(ZoneId.of(c.zone))
                KRow(if (bn) c.bn else c.en, if (bn) c.landBn else c.landEn, line = i > 0, pad = 7.0, lead = { KTick(on) }, onClick = { ClockStore.setCities(context, if (on) ClockStore.cities - c.en else ClockStore.cities + c.en) }) {
                    Tx(islamTime(there.hour * 60 + there.minute, bn), 14.0, 600, lines = 1)
                }
            }
        }
        KBtn(t("Done", "ঠিক আছে"), Modifier.fillMaxWidth(), height = 44, size = 14.5, onClick = onClose)
    }
}

// ---- another time of the day (D3) ----

@Composable
private fun ComparePage(onBack: () -> Unit) {
    val bn = calBn
    val now = remember { ZonedDateTime.now() }
    var at by remember { mutableStateOf(now.hour * 60 + now.minute / 15 * 15) }
    val s = IslamStore.settings
    val home = if (!s.known) null else IslamStore.place(s).let { if (bn) it.bn else it.en }
    val then = now.toLocalDate().atTime(at % 1440 / 60, at % 60).atZone(now.zone)
    KPage(t("Compare times", "সময় মেলান"), onBack) {
        Gap(2.0)
        KCard(h = 16.0, v = 16.0, centre = true) {
            Tx(if (bn) (if (home == null) "এখানে যখন" else ClockMath.inPlace(home) + " যখন") else if (home == null) "When it is here" else "When it is in $home", 13.0, color = Kc.muted, lines = 1)
            TimeMix(at % 1440, 36.0, 18.0, line = 48.0)
            Gap(10.0)
            DayTrack(at / 1440f) { at = (it * 96f).let { q -> Math.round(q) } * 15 }
            Row(Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                (if (bn) listOf("রাত ১২টা", "সকাল ৬টা", "দুপুর ১২টা", "সন্ধ্যা ৬টা", "রাত ১২টা") else listOf("12 AM", "6 AM", "12 PM", "6 PM", "12 AM")).forEach { Tx(it, 11.0, color = Kc.muted, lines = 1) }
            }
        }
        KHead(t("THEN IN THE OTHER CITIES", "তখন অন্য শহরে"))
        KCard(h = 14.0, v = 3.0) {
            ClockStore.cities.mapNotNull { ClockMath.city(it) }.forEachIndexed { i, c ->
                val there = then.withZoneSameInstant(ZoneId.of(c.zone))
                val ok = ClockMath.awake(there.hour)
                val ink = if (ok) Kc.green else Kc.violet
                if (i > 0) KLine()
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(ink))
                    Column(Modifier.weight(1f)) {
                        Tx(if (bn) c.bn else c.en, 14.5, 500, line = 20.0, lines = 1)
                        Tx(if (ok) t("A good time to call", "কল করার ভালো সময়") else t("They may be asleep", "ঘুমের সময় হতে পারে"), 11.5, 500, ink, line = 15.0, lines = 1)
                    }
                    Tx(islamTime(there.hour * 60 + there.minute, bn), 16.0, 600, lines = 1)
                }
            }
        }
        KNote(t("Move the round mark to change the time of all cities together", "গোল চিহ্নটি টানলে সব শহরের সময় একসাথে বদলায়"), top = 0.0)
    }
}

/** The line of one day, dark at the night and yellow in the day, with a round mark to push. */
@Composable
private fun DayTrack(part: Float, onPart: (Float) -> Unit) {
    val act by rememberUpdatedState(onPart)
    val night = if (WhiteLook.on) Color(0xFFC9CCEE) else Color(0xFF4A4F7A)
    val day = if (WhiteLook.on) Color(0xFFFFE3A8) else Color(0xFF8A6D2C)
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(26.dp).pointerInput(Unit) { detectTapGestures { act((it.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> change.consume(); act((change.position.x / size.width).coerceIn(0f, 1f)) } },
    ) {
        val wide = maxWidth.value
        Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Brush.horizontalGradient(0f to night, 0.25f to night, 0.29f to day, 0.71f to day, 0.76f to night, 1f to night)))
        Box(Modifier.offset(x = (wide * part - 13f).coerceIn(-13f, maxOf(-13f, wide - 13f)).dp).size(26.dp).shadow(4.dp, CircleShape).clip(CircleShape).background(Kc.blue))
    }
}

// ---- timers (D8) ----

/** A round line that fills clockwise. */
@Composable
internal fun Arc(part: Float, size: Int, wide: Float, ink: Color, modifier: Modifier = Modifier) {
    val rest = if (WhiteLook.on) Color(0xFFE6ECF8) else Kc.track
    Canvas(modifier.size(size.dp)) {
        val u = this.size.width / 200f
        val r = (100f - wide / 2f - 2f) * u
        val o = Offset(center.x - r, center.y - r)
        drawCircle(rest, r, center, style = Stroke(wide * u))
        if (part > 0f) drawArc(ink, -90f, 360f * part.coerceAtMost(1f), false, o, Size(r * 2, r * 2), style = Stroke(wide * u, cap = StrokeCap.Round))
    }
}

/** "of 15 minutes" under the time that is left. */
private fun ofTotal(total: Long, bn: Boolean): String {
    val s = (total + 500L) / 1000L
    val h = s / 3600
    val m = s % 3600 / 60
    val r = s % 60
    if (bn) {
        val parts = listOfNotNull(if (h > 0) dg(h.toInt(), true) + " ঘণ্টা" else null, if (m > 0) dg(m.toInt(), true) + " মিনিট" else null, if (r > 0) dg(r.toInt(), true) + " সেকেন্ড" else null)
        val last = parts.lastOrNull() ?: return ""
        // The ending belongs to the last word: ঘণ্টার, মিনিটের, সেকেন্ডের
        return (parts.dropLast(1) + (last + if (last.endsWith("ঘণ্টা")) "র" else "ের")).joinToString(" ") + " মধ্যে"
    }
    return "of " + listOfNotNull(if (h > 0) "$h h" else null, if (m > 0) "$m min" else null, if (r > 0) "$r s" else null).joinToString(" ")
}

@Composable
private fun TimerTab() {
    val context = LocalContext.current
    val bn = calBn
    val list = ClockStore.timers
    rememberNow(200L)
    val beat = ClockStore.beat(context)
    fun left(x: ClockTimer) = if (x.end > 0L) (x.end - beat).coerceAtLeast(0L) else x.left
    // While the page is open it does not wait for the alarm of Android
    LaunchedEffect(list.any { it.end in 1..beat }) { if (list.any { it.end in 1..beat } && com.lantechbd.onemate.data.IslamStore.exactAllowed(context).not()) ClockAlerts.fire(context) }
    var write by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf<ClockTimer?>(null) }
    val first = list.firstOrNull()
    KCard(h = 14.0, v = 0.0, centre = true) {
        Gap(18.0)
        val demo = first == null
        val x = first ?: ClockTimer(0, t("Rice", "ভাত"), 900_000L, 0L, 900_000L)
        Box(Modifier.size(206.dp).faint(demo), contentAlignment = Alignment.Center) {
            Arc(if (x.total > 0L) left(x).toFloat() / x.total else 0f, 206, 11f, if (x.rang) Kc.red else Kc.blue)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Tx(x.name.ifEmpty { t("Give a name", "নাম দিন") }, 14.0, 500, if (x.name.isEmpty()) Kc.blue else Kc.muted, Modifier.clip(RoundedCornerShape(8.dp)).then(if (demo) Modifier else Modifier.clickable { name = x }).padding(horizontal = 6.dp), lines = 1)
                Tx(dg(ClockMath.clock(left(x)), bn), if (x.total >= 3_600_000L) 34.0 else 42.0, 600, line = 52.0, lines = 1, steady = true)
                Tx(if (x.rang) t("Time is up", "সময় শেষ") else ofTotal(x.total, bn), 12.5, color = if (x.rang) Kc.red else Kc.muted, lines = 1)
            }
        }
        if (demo) {
            Gap(12.0)
            DemoTag()
            Tx(t("Choose a time below and it starts", "নিচের একটি সময় বেছে নিলেই শুরু হবে"), 12.5, color = Kc.muted, modifier = Modifier.padding(top = 6.dp))
        } else Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            KBtn(t("+1 min", "+১ মিনিট"), Modifier.weight(1f), white = true, height = 44, size = 14.0) { ClockStore.moreTimer(context, x.id) }
            if (x.rang) KBtn(t("Done", "ঠিক আছে"), Modifier.weight(1f), height = 44, size = 14.0) { ClockStore.dropTimer(context, x.id) }
            else if (x.end > 0L) KBtn(t("Pause", "থামান"), Modifier.weight(1f), ClockIc.pause, height = 44, size = 14.0) { ClockStore.pauseTimer(context, x.id) }
            else KBtn(t("Start", "চালান"), Modifier.weight(1f), ClockIc.play, height = 44, size = 14.0) { ClockStore.goTimer(context, x.id) }
            KBtn(t("Cancel", "বাতিল"), Modifier.weight(1f), white = true, height = 44, size = 14.0, ink = Kc.red) { ClockStore.dropTimer(context, x.id); Undo.say(t("The timer was cancelled", "টাইমার বাতিল হয়েছে"), ClockIc.reset) { ClockStore.bring(context, x) } }
        }
        Gap(16.0)
    }
    list.drop(1).forEach { x ->
        KCard(h = 14.0, v = 11.0, onClick = { ClockStore.keepTimers(context, listOf(x) + list.filter { it.id != x.id }) }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Arc(if (x.total > 0L) left(x).toFloat() / x.total else 0f, 44, 20f, if (x.rang) Kc.red else Kc.amber)
                Column(Modifier.weight(1f)) {
                    Tx(x.name.ifEmpty { t("Timer", "টাইমার") }, 14.5, 600, lines = 1)
                    Tx(if (x.rang) t("Time is up", "সময় শেষ") else ofTotal(x.total, bn), 12.0, color = if (x.rang) Kc.red else Kc.muted, lines = 1)
                }
                Tx(dg(ClockMath.clock(left(x)), bn), 20.0, 600, lines = 1)
                KIcon(if (x.rang) Ki.tick else if (x.end > 0L) ClockIc.pause else ClockIc.play, Kc.blue, 20, 32, 2.4f) { if (x.rang) ClockStore.dropTimer(context, x.id) else if (x.end > 0L) ClockStore.pauseTimer(context, x.id) else ClockStore.goTimer(context, x.id) }
            }
        }
    }
    ClockPermission(list.any { it.end > 0L })
    KHead(t("NEW TIMER", "নতুন টাইমার"))
    val quick = listOf(1, 5, 10, 15, 30)
    KGrid(6, 3) { i, m ->
        if (i < 5) KBtn(if (bn) dg(quick[i], true) + " মিনিট" else "${quick[i]} min", m, white = true, height = 46, size = 14.0, weight = 500) { ClockStore.startTimer(context, "", quick[i] * 60_000L); askNotes(context) }
        else KBtn(t("Type it", "নিজে লিখুন"), m, height = 46, size = 14.0) { write = true }
    }
    KNote(t("It rings on time, also when the app is closed", "অ্যাপ বন্ধ থাকলেও সময় হলে বাজবে"), top = 0.0)
    if (write) TimerDialog { write = false }
    name?.let { x -> KAskText(t("Name of the timer", "টাইমারের নাম"), x.name, t("Rice", "ভাত"), max = 24, onClose = { name = null }) { ClockStore.nameTimer(context, x.id, it) } }
}

/** A timer of any length with a name. */
@Composable
private fun TimerDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var h by remember { mutableStateOf("") }
    var m by remember { mutableStateOf("") }
    var s by remember { mutableStateOf("") }
    val total = ((en(h).toLongOrNull() ?: 0L) * 3600L + (en(m).toLongOrNull() ?: 0L) * 60L + (en(s).toLongOrNull() ?: 0L)) * 1000L
    CalDialog(onClose) {
        Tx(t("New timer", "নতুন টাইমার"), 17.0, 600)
        KField(t("Name", "নাম"), name, t("Rice", "ভাত"), Modifier.fillMaxWidth()) { name = it.take(24) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val number = androidx.compose.ui.text.input.KeyboardType.Number
            KField(t("Hours", "ঘণ্টা"), h, dg("0"), Modifier.weight(1f), number, tag = false) { h = it.take(2) }
            KField(t("Minutes", "মিনিট"), m, dg("15"), Modifier.weight(1f), number, tag = false) { m = it.take(3) }
            KField(t("Seconds", "সেকেন্ড"), s, dg("0"), Modifier.weight(1f), number, tag = false) { s = it.take(2) }
        }
        KTwo(gap = 0.0, a = { KBtn(t("Cancel", "বাতিল"), it, white = true, height = 44, size = 14.5, onClick = onClose) },
            b = { KBtn(t("Start", "শুরু করুন"), it, height = 44, size = 14.5, on = total in 1000L..86_400_000L) { ClockStore.startTimer(context, name.trim(), total); askNotes(context); onClose() } })
    }
}

// ---- the stopwatch (D9) ----

@Composable
private fun WatchTab() {
    val context = LocalContext.current
    val bn = calBn
    val w = ClockStore.watch
    val run = w.start > 0L
    rememberNow(if (run) 31L else 1000L)
    val total = w.total(ClockStore.beat(context))
    val (big, small) = ClockMath.watch(total)
    val view = LocalView.current
    DisposableEffect(run) { view.keepScreenOn = run; onDispose { view.keepScreenOn = false } }
    KCard(h = 14.0, v = 0.0, centre = true) {
        Gap(26.0)
        Mix(Bit(dg(big, bn), 54.0, 600), Bit(dg(small, bn), 32.0, 600, Kc.blue), line = 66.0, steady = true)
        Tx(if (w.laps.isEmpty()) t("Press Start to begin", "শুরু করতে নিচে চাপুন").takeIf { total == 0L } ?: t("No laps yet", "এখনো ল্যাপ নেই") else if (bn) dg(w.laps.size, true) + "টি ল্যাপ" else if (w.laps.size == 1) "1 lap" else "${w.laps.size} laps", 13.0, color = Kc.muted, modifier = Modifier.padding(bottom = 18.dp), lines = 1)
        if (total == 0L && !run) KBtn(t("Start", "শুরু করুন"), Modifier.fillMaxWidth(), ClockIc.play) { ClockStore.setWatch(context, ClockStore.Watch(ClockStore.beat(context))) }
        else KTwo(gap = 0.0, space = 10.0,
            a = { if (run) KBtn(t("Lap", "ল্যাপ"), it, ClockIc.flag) { ClockStore.setWatch(context, ClockStore.Watch(w.start, w.sum, w.laps + w.total(ClockStore.beat(context)))) } else KBtn(t("Go on", "আবার চালান"), it, ClockIc.play) { ClockStore.setWatch(context, ClockStore.Watch(ClockStore.beat(context), w.sum, w.laps)) } },
            b = { if (run) KBtn(t("Stop", "থামান"), it, ClockIc.pause, white = true, ink = Kc.red) { ClockStore.setWatch(context, ClockStore.Watch(0L, w.total(ClockStore.beat(context)), w.laps)) } else KBtn(t("Clear", "মুছুন"), it, ClockIc.reset, white = true, ink = Kc.red) { ClockStore.setWatch(context, ClockStore.Watch()) } },
        )
        Gap(18.0)
    }
    if (w.laps.isEmpty()) return
    val each = w.laps.mapIndexed { i, x -> x - if (i == 0) 0L else w.laps[i - 1] }
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Tx(t("LAPS", "ল্যাপ"), 13.0, 600, Kc.muted, Modifier.weight(1f), lines = 1)
        SmallBtn(t("Share", "শেয়ার"), ClockIc.share) {
            fun f(x: Long) = ClockMath.watch(x).let { dg(it.first + it.second, bn) }
            shareText(context, (if (bn) "স্টপওয়াচ " else "Stopwatch ") + f(total) + "\n" + each.mapIndexed { i, x -> dg(i + 1, bn) + ". " + f(x) + "  (" + f(w.laps[i]) + ")" }.joinToString("\n"))
        }
    }
    KCard(h = 14.0, v = 3.0) {
        val best = each.min()
        val worst = each.max()
        for (i in each.indices.reversed()) {
            val fast = each.size > 1 && best != worst && each[i] == best
            val slow = each.size > 1 && best != worst && each[i] == worst
            if (i < each.size - 1) KLine()
            Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                Tx(dg(i + 1, bn), 15.0, 500, Kc.muted, Modifier.width(22.dp), lines = 1)
                val ink = if (fast) Kc.green else if (slow) Kc.red else Kc.ink
                fun f(x: Long) = ClockMath.watch(x).let { dg(it.first + it.second, bn) }
                Mix(Bit(f(each[i]), 15.0, 600), Bit(if (fast) "  " + t("Fastest", "সবচেয়ে দ্রুত") else if (slow) "  " + t("Slowest", "সবচেয়ে ধীর") else "", 11.5, 600), modifier = Modifier.weight(1f), ink = ink)
                Tx(f(w.laps[i]), 14.0, 500, Kc.muted, lines = 1)
            }
        }
    }
}

// ---- the night clock (D10) ----

@Composable
internal fun NightClock(onClose: () -> Unit) {
    val bn = calBn
    KFull(onClose, Color(0xFF05070B), bright = 0.12f) {
        val ms = rememberNow()
        val now = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
        val minute = now.hour * 60 + now.minute
        val soft = Color(0xFF6C7FA6)
        // The words move a little every minute, so they do not burn into the screen
        val move = intArrayOf(0, 6, 12, 6, 0, -6, -12, -6)
        Box(Modifier.matchParentSize().clickable(onClick = onClose), contentAlignment = Alignment.Center) {
            Column(Modifier.offset(x = (move[now.minute % 8] / 2).dp, y = move[(now.minute + 3) % 8].dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Tx(dayPart(minute, bn), 19.0, 500, soft)
                Tx(islamClock(minute, bn), 104.0, 600, Color(0xFF9DB8EE), line = 118.0, lines = 1)
                Tx(islamDay(now.toLocalDate(), bn), 16.0, 500, soft, Modifier.padding(top = 6.dp))
                val next = ClockAlerts.first(ms)
                if (next != null) Row(Modifier.padding(top = 44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SvgIcon(ClockIc.alarm, 18.dp, soft, 2f)
                    Tx(Instant.ofEpochMilli(next.second).atZone(ZoneId.systemDefault()).let { islamTime(it.hour * 60 + it.minute, bn) }, 14.5, 500, soft)
                }
            }
        }
        Tx(t("Tap to go back", "চাপলে ফিরে যাবে"), 12.0, color = Color(0xFF3D4962), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 30.dp), align = TextAlign.Center)
    }
}
