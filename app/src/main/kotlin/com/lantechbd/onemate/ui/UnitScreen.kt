package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.UnitStore
import com.lantechbd.onemate.engine.NumberWords
import com.lantechbd.onemate.engine.PageGroup
import com.lantechbd.onemate.engine.PageUnit
import com.lantechbd.onemate.engine.UnitPage
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples OneMate-454-F1 to F7): the Convert page: topic, measure and units in drop-down lists, all on one page.
// ---------------------------------------------------------------------------------------------

private val BOLT = listOf("M13 2L4 14h7l-1 8 9-12h-7z")
private val LIGHT = listOf("M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z", "M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M5 19l2-2M17 7l2-2")
private val TURN = listOf("M7 7h13M16 3l4 4-4 4M17 17H4M8 13l-4 4 4 4")

/** A simple outline icon for each measure. */
private val UNIT_ICONS: Map<String, List<String>> = mapOf(
    "Length" to listOf("M3 12h18M3 8v8M21 8v8M8 12v-2M12 12v-3M16 12v-2"),
    "Area" to listOf("M4 4h16v16H4z", "M4 12h16M12 4v16"),
    "Volume" to listOf("M7 4h10l-1 16H8z", "M8 10h8"),
    "Mass" to listOf("M12 5v14M6 19h12M5 8h14", "M5 8l-2 6h4zM19 8l-2 6h4z"),
    "Time" to listOf("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", "M12 7v5l3 2"),
    "Fuel" to listOf("M12 3c3 4 6 7 6 11a6 6 0 0 1-12 0c0-4 3-7 6-11z"),
    "Pressure" to listOf("M12 3v6M9 6l3 3 3-3M12 21v-6M9 18l3-3 3 3M4 12h16"),
    "Force" to listOf("M3 12h14M13 7l5 5-5 5"),
    "Torque" to listOf("M20 12a8 8 0 1 1-2.4-5.7", "M20 4v5h-5"),
    "Speed" to listOf("M4 18a8 8 0 1 1 16 0", "M12 18l4-6"),
    "Acceleration" to listOf("M4 20L20 4", "M12 4h8v8"),
    "Angular speed" to listOf("M12 3a9 9 0 1 0 9 9", "M21 5v5h-5"),
    "Flow" to listOf("M3 9c3-3 6 3 9 0s6 3 9 0", "M3 15c3-3 6 3 9 0s6 3 9 0"),
    "Frequency" to listOf("M2 12c2-6 4-6 6 0s4 6 6 0 4-6 6 0"),
    "Density" to listOf("M4 4h7v7H4z", "M13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z"),
    "Dynamic viscosity" to listOf("M7 3h10l-2 8v4a3 3 0 0 1-6 0v-4z", "M12 18v3"),
    "Kinematic viscosity" to listOf("M4 4h16l-6 8v7l-4 2v-9z"),
    "Mineralization" to listOf("M12 3c3 4 6 7 6 11a6 6 0 0 1-12 0c0-4 3-7 6-11z", "M10 14h.01M13.5 16h.01M13 12h.01"),
    "Data" to listOf("M4 6h16v5H4zM4 13h16v5H4z", "M7 8.5h.01M7 15.5h.01"),
    "Data (1KB=1000B)" to listOf("M4 6h16v5H4zM4 13h16v5H4z", "M7 8.5h.01M7 15.5h.01"),
    "Data transfer" to listOf("M4 8h14M14 4l4 4-4 4M20 16H6M10 12l-4 4 4 4"),
    "Energy" to BOLT,
    "Power" to listOf("M12 3v8", "M7 6a8 8 0 1 0 10 0"),
    "Temperature" to listOf("M10 4a2 2 0 0 1 4 0v9a4 4 0 1 1-4 0z", "M12 9v7"),
    "Charge" to listOf("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", "M8 12h8M12 8v8"),
    "Current" to BOLT,
    "Resistance" to listOf("M2 12h4l2-5 4 10 4-10 2 5h4"),
    "Voltage" to listOf("M12 21V3M7 8l5-5 5 5"),
    "Capacitance" to listOf("M3 12h6M15 12h6M9 5v14M15 5v14"),
    "Luminance" to LIGHT,
    "Illuminance" to LIGHT,
    "Radiation" to listOf("M12 10a2 2 0 1 0 0 4 2 2 0 0 0 0-4z", "M7 7a7 7 0 0 0 0 10M17 7a7 7 0 0 1 0 10"),
    "Radioactivity" to listOf("M12 10a2 2 0 1 0 0 4 2 2 0 0 0 0-4z", "M7 7a7 7 0 0 0 0 10M17 7a7 7 0 0 1 0 10"),
    "Magnetic flux density" to listOf("M6 3v8a6 6 0 0 0 12 0V3", "M6 7h3M15 7h3"),
    "Angle" to listOf("M4 19h16M4 19L16 7", "M9 19a5 5 0 0 0-1.5-3.5"),
    "Units and fractions" to listOf("M12 3a9 9 0 1 0 9 9h-9z", "M15 3.5A9 9 0 0 1 20.5 9H15z"),
    "SI prefixes" to listOf("M4 20h3v-4H4zM9.5 20h3v-8h-3zM15 20h3V8h-3z"),
    "Astronomical distance" to listOf("M4 12h.01M20 12a2 2 0 1 0-4 0 2 2 0 0 0 4 0z", "M6 12h8"),
    "Typography" to listOf("M5 5h14M12 5v14M9 19h6"),
)
private fun iconOf(title: String): List<String> = UNIT_ICONS[title] ?: TURN

private fun name(u: PageUnit, bn: Boolean = calBn): String = if (bn) u.bn else u.en
private fun sub(u: PageUnit, bn: Boolean = calBn): String = if (u.local) (if (bn) u.noteBn else u.noteEn) else UnitPage.sign(u)
private fun num(s: String): Double? = s.toDoubleOrNull()

/** A result with its commas: 3,13,632 in Bangla, 313,632 in English; the power of ten of a very large one stays as it is. */
private fun shown(x: Double?, bn: Boolean = calBn, digits: Int = if (UnitStore.fine) 10 else 6): String {
    if (x == null) return "–"
    val s = UnitPage.text(x, digits)
    return if ("×" in s) NumberWords.group(s.substringBefore('×'), bn) + "×" + dg(s.substringAfter('×'), bn) else NumberWords.group(s, bn)
}

/** The units chosen for a box of a measure, or the first ones. */
private fun unitOf(g: PageGroup, box: String, other: PageUnit? = null): PageUnit = UnitStore.units[g.title + "." + box]?.let { g.unit(it) } ?: if (other != null) UnitPage.partner(g, other) else g.units.first { !it.local }

@Composable
internal fun ConvertScreen(onBack: () -> Unit, onUse: (String) -> Unit) {
    val context = LocalContext.current
    remember { UnitStore.ensure(context); true }
    ReportResult(null)
    val bn = calBn
    var all by remember { mutableStateOf(false) }
    var find by remember { mutableStateOf(false) }
    val answer = remember { mutableStateOf<Double?>(null) }
    val g = UnitPage.group(UnitStore.group) ?: UnitPage.GROUPS[0]
    androidx.activity.compose.BackHandler(enabled = all) { all = false }
    KPage(
        t("Convert", "কনভার্ট"), { if (all) all = false else onBack() }, onSearch = { find = true }, help = toolHelp("convert"),
        more = listOfNotNull(
            answer.value?.let { x -> HeaderAction(t("Use the result in the calculator", "ফল ক্যালকুলেটরে বসান"), Ki.calc) { onUse(UnitPage.text(x, 12).takeIf { "×" !in it } ?: x.toString()) } },
            HeaderAction(if (UnitStore.fine) t("Shorter results", "ছোট করে ফল দেখান") else t("Finer results (10 figures)", "আরও সূক্ষ্ম ফল (১০ অঙ্ক)"), Ki.sliders) { UnitStore.setFine(context, !UnitStore.fine) },
        ),
    ) {
        Choosers(g) { work, title -> UnitStore.open(context, work, title); if (work != 0) all = false }
        when {
            UnitStore.work == 1 -> AddPart(g, answer)
            UnitStore.work == 2 -> TimesPart(g, answer)
            all -> AllPart(g) { all = false }
            else -> OnePart(g, answer) { all = true }
        }
    }
    if (find) UnitFind({ find = false }) { group, unit -> UnitStore.open(context, 0, group.title); UnitStore.put(context, group.title + ".from", unit.key); all = false }
}

// ---- the two lists at the top (F2, F3) ----

/** One line of the lists: an icon, a name, and behind it what is inside. */
@Composable
private fun TopicLine(title: String, inside: String, icon: List<String>, on: Boolean, high: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(if (high) 44.dp else 41.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Kc.blueBg else Color.Transparent).clickable(onClick = onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SvgIcon(icon, 20.dp, Kc.blue, 1.5f)
        if (inside.isEmpty()) Tx(title, 14.5, if (on) 600 else 500, if (on) Kc.blueInk else Kc.ink, Modifier.weight(1f), lines = 1)
        else Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tx(title, 14.5, if (on) 600 else 500, if (on) Kc.blueInk else Kc.ink, Modifier.width(96.dp), lines = 1)
            Tx(inside, 11.5, color = Kc.muted, modifier = Modifier.weight(1f), line = 18.0, lines = 1)
        }
        if (on) SvgIcon(Ki.tick, 17.dp, Kc.blueInk, 2.4f)
    }
}

@Composable
private fun Choosers(g: PageGroup, onOpen: (Int, String) -> Unit) {
    val bn = calBn
    val topic = UnitPage.topicOf(g.title)
    var first by remember { mutableStateOf(false) }
    var second by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp)) {
        val wide = maxWidth
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(Modifier.weight(1f)) {
                val work = UnitStore.work
                val title = if (work == 1) t("Add or subtract", "যোগ বা বিয়োগ") else if (work == 2) t("Multiply or divide", "গুণ বা ভাগ") else UnitPage.TOPICS[topic].let { if (bn) it.bn else it.en }
                KDropBox(t("Topic", "বিষয়"), title, if (work == 0) iconOf(UnitPage.TOPICS[topic].icon) else TURN, Modifier.fillMaxWidth(), first, size = if (work == 0) 15.5 else 14.0) { first = true }
                KSheet(first, { first = false }, wide) {
                    UnitPage.TOPICS.forEachIndexed { i, x ->
                        TopicLine(if (bn) x.bn else x.en, if (bn) x.subBn else x.subEn, iconOf(x.icon), work == 0 && i == topic, false) { first = false; onOpen(0, if (g.title in x.groups) g.title else x.groups[0]) }
                    }
                    Tx(t("Sums with units", "একক দিয়ে হিসাব"), 11.5, 600, Kc.muted, Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 3.dp), lines = 1)
                    TopicLine(t("Add or subtract", "যোগ বা বিয়োগ"), t("5 km + 300 m", "৫ কিমি + ৩০০ মি"), TURN, work == 1, false) { first = false; onOpen(1, if (g.canAdd) g.title else "Length") }
                    TopicLine(t("Multiply or divide", "গুণ বা ভাগ"), t("km ÷ hour = speed", "কিমি ÷ ঘণ্টা = গতি"), TURN, work == 2, false) { first = false; onOpen(2, if (UnitPage.partners(g.title, true).isNotEmpty() || UnitPage.partners(g.title, false).isNotEmpty()) g.title else "Length") }
                }
            }
            Box(Modifier.weight(1f)) {
                KDropBox(t("Measure", "মাপ"), if (bn) g.bn else g.en, iconOf(g.title), Modifier.fillMaxWidth(), second, size = 15.5) { second = true }
                // With a sum every measure that can take part is in the list, else the ones of the topic
                val titles = when (UnitStore.work) {
                    1 -> UnitPage.TOPICS.flatMap { it.groups }.filter { UnitPage.group(it)?.canAdd == true }
                    2 -> UnitPage.TOPICS.flatMap { it.groups }.filter { UnitPage.partners(it, true).isNotEmpty() || UnitPage.partners(it, false).isNotEmpty() }
                    else -> UnitPage.TOPICS[topic].groups
                }
                KSheet(second, { second = false }, if (titles.any { (UnitPage.group(it)?.let { x -> if (bn) x.bn else x.en } ?: "").length > 13 }) 230.dp else 172.dp) {
                    titles.forEach { x -> UnitPage.group(x)?.let { y -> TopicLine(if (bn) y.bn else y.en, "", iconOf(x), x == g.title, true) { second = false; onOpen(UnitStore.work, x) } } }
                }
            }
        }
    }
}

// ---- the list of units (F4) ----

@Composable
private fun ColumnScope.UnitLines(g: PageGroup, at: PageUnit, onPick: (PageUnit) -> Unit) {
    val bn = calBn
    val head: @Composable (String) -> Unit = { Tx(it, 11.5, 600, Kc.muted, Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 3.dp), lines = 1) }
    val locals = g.units.any { it.local }
    g.units.forEachIndexed { i, u ->
        if (locals && i == 0) head(t("Local units", "দেশি একক"))
        if (locals && i > 0 && g.units[i - 1].local && !u.local) head(t("Other units", "অন্য একক"))
        val on = u.key == at.key
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (on) Kc.blueBg else Color.Transparent).clickable { onPick(u) }.padding(horizontal = 12.dp, vertical = 6.5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Tx(name(u, bn), 14.5, if (on) 600 else 500, if (on) Kc.blueInk else Kc.ink, Modifier.weight(1f), line = 20.0, lines = 1)
            if (!u.local) Tx(UnitPage.sign(u), 13.0, 500, if (on) Kc.blueInk else Kc.muted, lines = 1)
        }
    }
}

/** A unit with its small line and, at the right, its number. The name opens the list of units. */
@Composable
private fun UnitRow(g: PageGroup, u: PageUnit, value: String, ink: Color, faint: Boolean = false, caret: Boolean = false, top: Double = 28.0, pad: Double = 13.0, under: String? = null, groups: List<Pair<PageGroup, String>>? = null, onValue: (() -> Unit)? = null, onPick: (PageGroup, PageUnit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().then(if (onValue != null) Modifier.keypadTouch().clickable(onClick = onValue) else Modifier).padding(horizontal = 14.dp, vertical = pad.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f)) {
            Column(Modifier.clip(RoundedCornerShape(8.dp)).clickable { open = true }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    val n = name(u)
                    Tx(n, if (n.length <= 15) 16.0 else 13.5, 600, if (open) Kc.blue else Kc.ink, Modifier.weight(1f, fill = false), line = 22.0, lines = 1, spacing = -0.1)
                    SvgIcon(if (open) Ki.up else Ki.down, 15.dp, if (open) Kc.blue else Kc.muted, 2.4f)
                }
                Tx(under ?: sub(u), 12.0, color = Kc.muted, line = 16.0, lines = 1)
            }
            KSheet(open, { open = false }, 250.dp) {
                if (groups == null) UnitLines(g, u) { open = false; onPick(g, it) }
                else groups.forEach { (x, makes) ->
                    Tx((if (calBn) x.bn else x.en) + "  ·  " + makes, 11.5, 600, Kc.muted, Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 3.dp), lines = 1)
                    UnitLines(x, if (x.title == g.title) u else PageUnit("", "", "", 1.0)) { open = false; onPick(x, it) }
                }
            }
        }
        Row(Modifier.faint(faint), verticalAlignment = Alignment.CenterVertically) {
            Tx(value, fit(value, top, 176.0), 600, ink, line = top * 1.36, lines = 1)
            if (caret) Box(Modifier.padding(start = 3.dp).size(width = 2.dp, height = (top - 1).dp).background(Kc.blue))
        }
    }
}

/** Two units for the chips and the line under the card: their names in Bangla when both are short, else their signs. */
private fun short(a: PageUnit, b: PageUnit, bn: Boolean, room: Int = 7): Pair<String, String> {
    val names = bn && a.bn.length <= room && b.bn.length <= room
    fun one(u: PageUnit) = if (names) u.bn else if (u.local) (if (bn) u.bn else u.en.substringBefore(' ')) else UnitPage.sign(u)
    return one(a) to one(b)
}

/** The order of the list of all units, where it differs from the list to choose from. */
private val ALL_ORDER = mapOf("Area" to listOf("Shotok (decimal)", "Katha", "Bigha", "acre", "ft²", "m²", "ha", "in²", "cm²", "km²", "mi²"))

// ---- one unit into another (F1, F7) ----

@Composable
private fun OnePart(g: PageGroup, answer: androidx.compose.runtime.MutableState<Double?>, onAll: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var typed by remember(g.title) { mutableStateOf("") }
    val from = unitOf(g, "from")
    val to = unitOf(g, "to", from)
    val demo = typed.isEmpty()
    val x = if (demo) 5.0 else num(typed)
    val y = x?.let { UnitPage.convert(g, it, from, to) }
    LaunchedEffect(y, demo) { answer.value = if (demo) null else y }
    // A pair that was really used goes into the list of the last ones
    LaunchedEffect(typed, from.key, to.key) { if (typed.isNotEmpty()) { delay(1500L); UnitStore.used(context, UnitStore.Pair3(g.title, from.key, to.key)) } }
    val pad = rememberPadSwitch()
    fun swap() { val a = from.key; UnitStore.put(context, g.title + ".from", to.key); UnitStore.put(context, g.title + ".to", a) }
    KCard(h = 0.0, v = 2.0, gap = 10.0) {
        Box {
            Column(Modifier.fillMaxWidth()) {
                UnitRow(g, from, NumberWords.group(typed.ifEmpty { "5" }, bn), Kc.ink, demo, pad.open, onValue = { pad.open = true }) { _, u -> if (u.key == to.key) swap() else UnitStore.put(context, g.title + ".from", u.key) }
                Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) { KLine() }
                UnitRow(g, to, shown(y, bn), Kc.blue, demo) { _, u -> if (u.key == from.key) swap() else UnitStore.put(context, g.title + ".to", u.key) }
            }
            KTurn(Modifier.align(Alignment.Center).keypadTouch()) { swap() }
            if (demo) DemoTag(Modifier.align(Alignment.TopEnd).padding(top = 3.dp, end = 10.dp))
        }
    }
    KCard(h = 14.0, v = 11.0, gap = 10.0) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val one = UnitPage.convert(g, 1.0, from, to)
            val (w1, w2) = short(from, to, bn, 11)
            Tx((if (bn) "১ " else "1 ") + w1 + " = " + shown(one, bn, 5) + " " + w2, 14.0, 500, modifier = Modifier.weight(1f), lines = 1)
            Row(Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAll), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) { Tx(t("All units", "সব এককে"), 13.5, 600, Kc.blue, lines = 1); SvgIcon(Ki.right, 15.dp, Kc.blue, 2.3f) }
        }
    }
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(Modifier.size(34.dp).kBox(11), contentAlignment = Alignment.Center) { SvgIcon(Ki.clock, 17.dp, Kc.muted, 2f) }
        (UnitStore.recent + UnitStore.first(bn)).distinct().take(3).forEach { p ->
            val pg = UnitPage.group(p.group) ?: return@forEach
            val a = pg.unit(p.from) ?: return@forEach
            val b = pg.unit(p.to) ?: return@forEach
            Box(
                Modifier.weight(1f).height(34.dp).kBox(11).clickable { UnitStore.open(context, 0, p.group); UnitStore.put(context, p.group + ".from", p.from); UnitStore.put(context, p.group + ".to", p.to) }.padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) { short(a, b, bn).let { (x1, x2) -> Tx("$x1 → $x2", 13.0, 500, lines = 1) } }
        }
    }
    PadPopup(pad) { PlainKeys(true, { pad.open = false }) { typed = typed(typed, it) } }
    RecordHistory(t("Convert", "কনভার্ট"), if (bn) g.bn else g.en, if (demo) "" else "$typed ${from.key}", if (demo || y == null) "" else UnitPage.text(y, 10) + " " + to.key)
    KeepTyped.value = typed
}

/** The number that was typed, for the page of all units. */
private object KeepTyped { var value = "" }

// ---- all units (F5) ----

@Composable
private fun AllPart(g: PageGroup, onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val from = unitOf(g, "from")
    val to = unitOf(g, "to", from)
    val demo = KeepTyped.value.isEmpty()
    val x = num(KeepTyped.value.ifEmpty { "5" }) ?: 5.0
    KCard(h = 0.0, v = 0.0) { UnitRow(g, from, NumberWords.group(KeepTyped.value.ifEmpty { "5" }, bn), Kc.ink, demo, onValue = onBack) { _, u -> UnitStore.put(context, g.title + ".from", u.key) } }
    KHead(t("IN ALL UNITS", "সব এককে"))
    KCard(h = 14.0, v = 3.0) {
        // The unit of the second box first, then the others
        (listOf(to) + g.units.filter { it.key != to.key }.let { l -> ALL_ORDER[g.title]?.let { o -> l.sortedBy { u -> o.indexOf(u.key) } } ?: l }).filter { it.key != from.key }.forEachIndexed { i, u ->
            val y = UnitPage.convert(g, x, from, u)
            if (i > 0) KLine()
            Row(
                Modifier.fillMaxWidth().clickable { if (y != null) { ExportKit.copyText(context, UnitPage.text(y, 12)); islamToast(context, t("Copied: ", "কপি হয়েছে: ") + shown(y, bn)) } }.padding(vertical = 10.5.dp).faint(demo),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) { Tx(name(u, bn), 14.5, 500, modifier = Modifier.weight(1f, fill = false), lines = 1); if (!u.local) Tx(UnitPage.sign(u), 12.0, color = Kc.muted, lines = 1) }
                val s = shown(y, bn)
                Tx(s, fit(s, 16.5, 170.0), 600, if (i == 0) Kc.blue else Kc.ink, lines = 1)
            }
        }
    }
    Tx(
        t("A tap on a value copies it.", "কোনো মানে চাপলে কপি হবে।") + if (g.title == "Area") t(" The size of a katha and a bigha can differ from place to place.", " কাঠা ও বিঘার মাপ এলাকাভেদে আলাদা হতে পারে।") else "",
        12.5, color = Kc.muted, modifier = Modifier.fillMaxWidth(), line = 18.0, align = TextAlign.Center,
    )
}

// ---- add or subtract (F6) ----

@Composable
private fun AddPart(g: PageGroup, answer: androidx.compose.runtime.MutableState<Double?>) {
    val context = LocalContext.current
    val bn = calBn
    var one by remember(g.title) { mutableStateOf("") }
    var two by remember(g.title) { mutableStateOf("") }
    var at by remember(g.title) { mutableStateOf(0) }
    val pad = rememberPadSwitch()
    var minus by remember { mutableStateOf(false) }
    val a = unitOf(g, "add1").let { if (UnitStore.units[g.title + ".add1"] == null && g.title == "Length") g.unit("km")!! else it }
    val b = UnitStore.units[g.title + ".add2"]?.let { g.unit(it) } ?: if (g.title == "Length") g.unit("m")!! else UnitPage.partner(g, a)
    val to = UnitStore.units[g.title + ".add3"]?.let { g.unit(it) } ?: a
    val demo = one.isEmpty() && two.isEmpty()
    val y = if (demo) UnitPage.add(g, 5.0, a, 300.0, b, minus, to) else UnitPage.add(g, num(one) ?: 0.0, a, num(two) ?: 0.0, b, minus, to)
    LaunchedEffect(y, demo) { answer.value = if (demo) null else y }
    KCard(h = 0.0, v = 2.0, gap = 10.0) {
        UnitRow(g, a, NumberWords.group(one.ifEmpty { if (demo) "5" else "0" }, bn), Kc.ink, one.isEmpty(), pad.open && at == 0, top = 26.0, pad = 11.0, onValue = { at = 0; pad.open = true }) { _, u -> UnitStore.put(context, g.title + ".add1", u.key) }
        Box(Modifier.padding(horizontal = 14.dp)) { KPicks(listOf(t("+ Add", "+ যোগ"), t("− Subtract", "− বিয়োগ")), if (minus) 1 else 0, gap = 0.0) { minus = it == 1 } }
        UnitRow(g, b, NumberWords.group(two.ifEmpty { if (demo) "300" else "0" }, bn), Kc.ink, two.isEmpty(), pad.open && at == 1, top = 26.0, pad = 11.0, onValue = { at = 1; pad.open = true }) { _, u -> UnitStore.put(context, g.title + ".add2", u.key) }
    }
    KCard(h = 0.0, v = 2.0) { UnitRow(g, to, shown(y, bn), Kc.blue, demo, under = t("The answer in this unit", "উত্তর এই এককে")) { _, u -> UnitStore.put(context, g.title + ".add3", u.key) } }
    PadPopup(pad) { PlainKeys(at == 1, { if (at == 0) at = 1 else pad.open = false }) { k -> if (k == "AC") { one = ""; two = ""; at = 0 } else if (at == 0) one = typed(one, k) else two = typed(two, k) } }
    RecordHistory(t("Convert", "কনভার্ট"), t("Add or subtract", "যোগ বা বিয়োগ"), if (demo) "" else "${one.ifEmpty { "0" }} ${a.key} ${if (minus) "−" else "+"} ${two.ifEmpty { "0" }} ${b.key}", if (demo) "" else UnitPage.text(y, 10) + " " + to.key)
}

// ---- multiply or divide ----

@Composable
private fun TimesPart(g: PageGroup, answer: androidx.compose.runtime.MutableState<Double?>) {
    val context = LocalContext.current
    val bn = calBn
    var one by remember(g.title) { mutableStateOf("") }
    var two by remember(g.title) { mutableStateOf("") }
    var at by remember(g.title) { mutableStateOf(0) }
    val pad = rememberPadSwitch()
    var wish by remember(g.title) { mutableStateOf(true) }
    // Some measures can only be multiplied, others only divided
    val divide = if (UnitPage.partners(g.title, wish).isEmpty()) !wish else wish
    val list = UnitPage.partners(g.title, divide)
    val kept = UnitStore.units[g.title + (if (divide) ".by" else ".x")]
    val pair = list.firstOrNull { it.first == kept } ?: list.firstOrNull { it.first == "Time" } ?: list.first()
    val g2 = UnitPage.group(pair.first)!!
    val made = UnitPage.group(pair.second)!!
    val a = UnitStore.units[g.title + ".m1"]?.let { g.unit(it) } ?: (if (g.title == "Length") g.unit("km") else null) ?: g.units.first { !it.local }
    val b = UnitStore.units[g2.title + ".m2"]?.let { g2.unit(it) } ?: (if (g2.title == "Time") g2.unit("h") else null) ?: g2.units.first { !it.local }
    val to = UnitStore.units[made.title + ".m3"]?.let { made.unit(it) } ?: made.units.first { !it.local }
    val demo = one.isEmpty() && two.isEmpty()
    val y = UnitPage.times(if (demo) 60.0 else num(one) ?: 0.0, a, if (demo) 2.0 else num(two) ?: 0.0, b, divide, g.title, g2.title, made, to)
    LaunchedEffect(y, demo) { answer.value = if (demo) null else y }
    KCard(h = 0.0, v = 2.0, gap = 10.0) {
        UnitRow(g, a, NumberWords.group(one.ifEmpty { if (demo) "60" else "0" }, bn), Kc.ink, one.isEmpty(), pad.open && at == 0, top = 26.0, pad = 11.0, onValue = { at = 0; pad.open = true }) { _, u -> UnitStore.put(context, g.title + ".m1", u.key) }
        Box(Modifier.padding(horizontal = 14.dp)) { KPicks(listOf(t("× Multiply", "× গুণ"), t("÷ Divide", "÷ ভাগ")), if (divide) 1 else 0, gap = 0.0) { i -> if (UnitPage.partners(g.title, i == 1).isNotEmpty()) wish = i == 1 else islamToast(context, t("This measure has no such sum", "এই মাপে এই হিসাব হয় না")) } }
        // The list of the second box holds every measure that gives an answer with the first
        UnitRow(
            g2, b, NumberWords.group(two.ifEmpty { if (demo) "2" else "0" }, bn), Kc.ink, two.isEmpty(), pad.open && at == 1, top = 26.0, pad = 11.0,
            groups = list.mapNotNull { (x, m) -> UnitPage.group(x)?.let { gx -> gx to (UnitPage.group(m)?.let { "= " + if (bn) it.bn else it.en } ?: "") } }, onValue = { at = 1; pad.open = true },
        ) { x, u -> UnitStore.put(context, g.title + (if (divide) ".by" else ".x"), x.title); UnitStore.put(context, x.title + ".m2", u.key) }
    }
    KCard(h = 0.0, v = 2.0) { UnitRow(made, to, shown(y, bn), Kc.blue, demo, under = (if (bn) made.bn else made.en) + t(", in this unit", ", এই এককে")) { _, u -> UnitStore.put(context, made.title + ".m3", u.key) } }
    PadPopup(pad) { PlainKeys(at == 1, { if (at == 0) at = 1 else pad.open = false }) { k -> if (k == "AC") { one = ""; two = ""; at = 0 } else if (at == 0) one = typed(one, k) else two = typed(two, k) } }
    RecordHistory(t("Convert", "কনভার্ট"), t("Multiply or divide", "গুণ বা ভাগ"), if (demo) "" else "${one.ifEmpty { "0" }} ${a.key} ${if (divide) "÷" else "×"} ${two.ifEmpty { "0" }} ${b.key}", if (demo || y == null) "" else UnitPage.text(y, 10) + " " + to.key)
}

// ---- find a unit by its name ----

@Composable
private fun UnitFind(onClose: () -> Unit, onPick: (PageGroup, PageUnit) -> Unit) {
    val bn = calBn
    var query by remember { mutableStateOf("") }
    val q = query.trim()
    val found = remember(q) {
        UnitPage.GROUPS.flatMap { g -> g.units.map { g to it } }.filter { (g, u) -> q.isNotEmpty() && (u.sign.equals(q, true) || u.en.contains(q, true) || u.bn.contains(q) || g.en.contains(q, true) || g.bn.contains(q)) }
            .sortedBy { (_, u) -> if (u.sign.equals(q, true) || u.bn == q || u.en.equals(q, true)) 0 else if (u.bn.startsWith(q) || u.en.startsWith(q, true)) 1 else 2 }.take(60)
    }
    CalDialog(onClose) {
        Tx(t("Find a unit", "একক খুঁজুন"), 17.0, 600)
        KSearch(query, t("Metre, katha, kg…", "মিটার, কাঠা, কেজি…"), gap = 0.0, top = 0.0) { query = it.take(30) }
        LazyColumn(Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 360.dp)) {
            items(found.size) { i ->
                val (g, u) = found[i]
                KRow(name(u, bn), if (bn) g.bn else g.en, iconOf(g.title), line = i > 0, pad = 7.0, onClick = { onClose(); onPick(g, u) }) { Tx(UnitPage.sign(u), 13.0, 500, Kc.muted, lines = 1) }
            }
            item { if (q.isNotEmpty() && found.isEmpty()) KNote(t("Nothing found", "কিছু পাওয়া যায়নি"), top = 20.0) }
        }
    }
}
