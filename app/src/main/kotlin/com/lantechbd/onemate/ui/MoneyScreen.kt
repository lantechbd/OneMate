package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.data.MoneyStore
import com.lantechbd.onemate.engine.Coins
import com.lantechbd.onemate.engine.CurrencyRates
import com.lantechbd.onemate.engine.MoneyMath
import com.lantechbd.onemate.engine.NumberWords
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples OneMate-454-E1 to E7): the Currency page: convert, the rates of today, what reaches the hand, and the chart.
// ---------------------------------------------------------------------------------------------

internal object MoneyIc {
    val swap = listOf("M8 4v15M4 15l4 4 4-4", "M16 20V5M12 9l4-4 4 4")
    val graph = listOf("M4 18l5-5 4 3 7-9", "M15 7h5v5")
    val pen = listOf("M4 20l1-4L16 5l3 3L8 19z")
}

/** The rates kept on the phone; the Convert page with its keys reads them too. */
internal fun readCache(context: Context): CurrencyRates? { MoneyStore.ensure(context); return MoneyStore.rates }

/** The plain number without commas, for the calculator. */
private fun plain(x: Double): String = java.math.BigDecimal(x).round(java.math.MathContext(10)).stripTrailingZeros().toPlainString()
private fun num(s: String): Double? = s.toDoubleOrNull()
private fun places(code: String): Int = if (Coins.of(code).parts == 1000) 3 else 2
private fun amount(x: Double, code: String, bn: Boolean = calBn): String = NumberWords.amount(x, bn, places(code))
/** A difference, with as many places as the rate itself shows. */
private fun step(d: Double, rate: Double, bn: Boolean): String = if (Math.abs(rate) >= 1.0) NumberWords.group(two(Math.abs(d)), bn) else NumberWords.amount(Math.abs(d), bn)
private fun two(x: Double): String = java.math.BigDecimal.valueOf(x).setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()
private fun word(code: String, bn: Boolean = calBn): String = if (bn) Coins.of(code).word else code

@Composable
internal fun CurrencyScreen(onBack: () -> Unit, onUse: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    remember { MoneyStore.ensure(context); true }
    ReportResult(null)
    LaunchedEffect(Unit) { MoneyStore.refresh(context); MoneyStore.plan(context) }
    val nav = rememberKNav("tab0", setOf("tab1", "tab2", "tab3"))
    val back: () -> Unit = { if (!nav.back()) onBack() }
    var typed by remember { mutableStateOf("") }
    var manual by remember { mutableStateOf("") }
    if (nav.at.startsWith("pick:")) {
        val which = nav.at.substringAfter(':')
        PickPage(which, back) { code ->
            when (which) {
                "from" -> { if (code == MoneyStore.to) MoneyStore.pair(context, code, MoneyStore.from) else MoneyStore.pair(context, code, MoneyStore.to); nav.back() }
                "to" -> { if (code == MoneyStore.from) MoneyStore.pair(context, MoneyStore.to, code) else MoneyStore.pair(context, MoneyStore.from, code); nav.back() }
                "list" -> MoneyStore.keepList(context, if (code in MoneyStore.list) MoneyStore.list - code else MoneyStore.list + code)
                else -> { MoneyStore.box(context, which, code); nav.back() }
            }
        }
        return
    }
    val tab = nav.at.last() - '0'
    val rate = MoneyStore.rate(MoneyStore.from, MoneyStore.to) ?: num(manual)?.takeIf { it > 0.0 && MoneyStore.rates == null }
    val result = num(typed)?.let { a -> rate?.let { a * it } }
    KPage(
        t("Currency", "কারেন্সি"), onBack, help = toolHelp("currency"),
        more = listOfNotNull(
            if (result != null) HeaderAction(t("Use the result in the calculator", "ফল ক্যালকুলেটরে বসান"), Ki.calc) { onUse(plain(result)) } else null,
            HeaderAction(t("Bring new rates", "নতুন রেট আনুন"), Ki.repeat) { scope.launch { islamToast(context, if (MoneyStore.refresh(context, true)) t("The newest rates are here", "সবশেষ রেট এসেছে") else t("The internet could not be reached. The kept rates are shown.", "ইন্টারনেট পাওয়া যায়নি। জমানো রেট দেখানো হচ্ছে।")) } },
        ),
    ) {
        KTabs(listOf(t("Convert", "রূপান্তর"), t("Today", "আজকের রেট"), t("You get", "হাতে কত"), t("Chart", "গ্রাফ")), tab) { nav.swap("tab$it") }
        when (tab) {
            0 -> ConvertTab(typed, { typed = it }, rate, result, manual, { manual = it }, { nav.go("pick:$it") }) { nav.swap("tab3") }
            1 -> TodayTab({ nav.go("pick:list") }) { code -> MoneyStore.pair(context, code, MoneyStore.home); nav.swap("tab0") }
            2 -> HandTab { nav.go("pick:$it") }
            else -> ChartTab { nav.go("pick:$it") }
        }
    }
    // The answer is also kept in the history
    RecordHistory(t("Currency", "কারেন্সি"), "", if (num(typed) == null) "" else "$typed ${MoneyStore.from} \u2192 ${MoneyStore.to}", if (result == null) "" else amount(result, MoneyStore.to, false) + " " + MoneyStore.to)
}

// ---- convert (E1, E2) ----

@Composable
private fun CoinLine(code: String, value: String, ink: Color, faint: Boolean, caret: Boolean, pad: PadSwitch? = null, onPick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        Row(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(onClick = onPick), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Flag(code, 38)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) { Tx(code, 16.0, 600, line = 21.0); SvgIcon(Ki.down, 15.dp, Kc.muted, 2.4f) }
                Tx(Coins.of(code).let { if (calBn) it.bn else it.en }, 11.5, color = Kc.muted, line = 16.0, lines = 1)
            }
        }
        // v0.1.457: a tap on the number brings the keypad; the page opens without it
        Row((if (pad != null) Modifier.clip(RoundedCornerShape(10.dp)).padBox(pad) { } else Modifier).widthIn(min = 92.dp).faint(faint), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
            Tx(value, fit(value, 29.0, 168.0), 600, ink, line = 38.0, lines = 1)
            if (caret) Box(Modifier.padding(start = 3.dp).size(width = 2.dp, height = 27.dp).background(Kc.blue))
        }
    }
}

/** When the rates were made: "আজ সকাল ৬:০২-এর বাজার রেট". */
private fun rateTime(seconds: Long, bn: Boolean): String {
    val at = Instant.ofEpochSecond(seconds).atZone(ZoneId.systemDefault())
    val today = LocalDate.now()
    val time = islamTime(at.hour * 60 + at.minute, bn)
    val d = at.toLocalDate()
    return if (bn) (if (d == today) "আজ" else if (d == today.minusDays(1)) "গতকাল" else CalText.num(d.dayOfMonth, true) + " " + CalText.month(d.monthValue, true)) + " $time-এর বাজার রেট"
    else "Market rate of " + (if (d == today) "today" else if (d == today.minusDays(1)) "yesterday" else "${d.dayOfMonth} ${CalText.month(d.monthValue, false)}") + ", $time"
}

@Composable
private fun ConvertTab(text: String, onText: (String) -> Unit, rate: Double?, result: Double?, manual: String, onManual: (String) -> Unit, onPick: (String) -> Unit, onChart: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bn = calBn
    val from = MoneyStore.from
    val to = MoneyStore.to
    val demo = text.isEmpty()
    val value = result ?: rate?.let { 100.0 * it }?.takeIf { demo }
    val pad = rememberPadSwitch()
    KCard(h = 0.0, v = 2.0, gap = 10.0) {
        Box {
            Column(Modifier.fillMaxWidth()) {
                CoinLine(from, NumberWords.group(text.ifEmpty { "100" }, bn), Kc.ink, demo, pad.open, pad) { onPick("from") }
                Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) { KLine() }
                CoinLine(to, if (value != null) amount(value, to) else "–", Kc.blue, demo, false) { onPick("to") }
            }
            KTurn(Modifier.align(Alignment.Center).keypadTouch()) { MoneyStore.pair(context, to, from) }
            if (demo) DemoTag(Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 10.dp))
        }
    }
    if (value != null) Tx(NumberWords.money(value, Coins.of(to), bn), 12.5, color = Kc.muted, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).faint(demo), line = 18.0, align = TextAlign.Center)
    val unit = MoneyStore.rate(from, to)
    if (unit != null) KCard(h = 14.0, v = 11.0, gap = 10.0, onClick = onChart) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SvgIcon(MoneyIc.graph, 20.dp, Kc.blue, 2f)
            Column(Modifier.weight(1f)) {
                Tx(if (bn) "১ ${word(from)} = ${amount(unit, to)} ${word(to)}" else "1 $from = ${amount(unit, to)} $to", 14.5, 600, lines = 1)
                val d = MoneyStore.moved(from, to)
                val same = d != null && Math.abs(d) < if (unit >= 1.0) 0.005 else unit * 0.0005
                Tx(
                    if (d == null) t("The rate of the market", "বাজারের রেট") else if (same) t("The same as yesterday", "গতকালের মতোই আছে")
                    else if (bn) "গতকালের চেয়ে ${step(d, unit, true)} ${word(to)} ${if (d < 0) "কম" else "বেশি"}" else "${step(d, unit, false)} $to ${if (d < 0) "lower" else "higher"} than yesterday",
                    12.0, 500, if (d == null || same) Kc.muted else if (d < 0) Kc.red else Kc.green, line = 17.0, lines = 1,
                )
            }
            SvgIcon(Ki.right, 16.dp, Kc.faint, 2.2f)
        }
    } else KCard(h = 14.0, v = 11.0, gap = 10.0) {
        // Without a kept list and without the internet the rate can be typed
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Tx(if (MoneyStore.busy) t("Bringing the rates…", "রেট আসছে…") else t("No rates yet", "রেট এখনো আসেনি"), 14.5, 600, lines = 1)
                Tx(t("Switch on the internet, or type a rate", "ইন্টারনেট চালু করুন, অথবা রেট লিখুন"), 12.0, color = Kc.muted, line = 17.0)
            }
            KNum(manual, if (from == "USD" && to == "BDT") "125.25" else "1") { onManual(it) }
            KIcon(Ki.repeat, Kc.blue) { scope.launch { MoneyStore.refresh(context, true) } }
        }
    }
    val quick = listOf("1", "10", "100", "500", "1000")
    KPicks(quick.map { NumberWords.group(it, bn) }, quick.indexOf(text)) { onText(quick[it]) }
    val made = MoneyStore.rates?.updated ?: 0L
    val old = System.currentTimeMillis() / 1000L - made > 36 * 3600L
    Row(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(8.dp)).clickable { context.openUrl("https://www.exchangerate-api.com") }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(if (made == 0L || old) Kc.amber else Kc.green))
        Tx(if (made == 0L) "exchangerate-api.com" else rateTime(made, bn) + " · exchangerate-api.com", 11.5, color = Kc.muted, lines = 1)
    }
    PadPopup(pad) { PlainKeys(true, { pad.open = false }) { onText(typed(text, it)) } }
}

// ---- the rates of today (E3) ----

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TodayTab(onAdd: () -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val home = MoneyStore.home
    var side by remember { mutableStateOf(0) }
    var drop by remember { mutableStateOf<String?>(null) }
    KSegment(listOf(if (bn) "১ এককে কত ${word(home)}" else "1 unit in $home", t("For 100 dollars", "১০০ ডলারে কত")), side, gap = 12.0) { side = it }
    val codes = if (side == 0) MoneyStore.list.filter { it != home } else (listOf(home) + MoneyStore.list.filter { it != "USD" && it != home }).filter { it != "USD" }
    KCard(h = 14.0, v = 3.0) {
        codes.forEachIndexed { i, c ->
            val now = if (side == 0) MoneyStore.rate(c, home) else MoneyStore.rate("USD", c)?.times(100.0)
            val d = if (side == 0) MoneyStore.moved(c, home) else MoneyStore.moved("USD", c)?.times(100.0)
            if (i > 0) KLine()
            Row(
                Modifier.fillMaxWidth().combinedClickable(onLongClick = { if (c in MoneyStore.list) drop = c }) { onOpen(c) }.padding(vertical = 8.5.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                Flag(c, 32)
                Column(Modifier.weight(1f)) {
                    Tx(Coins.of(c).let { if (bn) it.bn else it.en }, 14.5, 500, line = 19.0, lines = 1)
                    Tx(c, 11.5, color = Kc.muted, line = 15.0)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Tx(if (now == null) "–" else NumberWords.amount(now, bn), 17.0, 600, line = 22.0, lines = 1)
                    val small = d == null || now == null || Math.abs(d) < if (now >= 1.0) 0.005 else now * 0.0005
                    if (d != null) Tx(if (small) t("No change", "একই আছে") else (if (d < 0) "▼ " else "▲ ") + step(d, now ?: 1.0, bn), 11.5, 500, if (small) Kc.muted else if (d < 0) Kc.red else Kc.green, line = 15.0, lines = 1)
                }
            }
        }
    }
    KBtn(t("Add a currency", "মুদ্রা যোগ করুন"), Modifier.fillMaxWidth(), Ki.plus, height = 46, size = 14.5, onClick = onAdd)
    Tx(t("The rate of the market. A bank or a money changer gives a slightly different one.", "বাজারের রেট। ব্যাংক বা মানি চেঞ্জারে একটু আলাদা হবে।"), 12.0, color = Kc.muted, modifier = Modifier.fillMaxWidth().padding(top = 10.dp), line = 18.0, align = TextAlign.Center)
    drop?.let { c -> KAsk(Coins.of(c).let { if (bn) it.bn + " তালিকা থেকে সরাবেন?" else "Take ${it.en} off the list?" }, "", t("Take off", "সরান"), danger = true, onClose = { drop = null }) { MoneyStore.keepList(context, MoneyStore.list - c) } }
}

// ---- what reaches the hand (E4, E5) ----

/** A line of a sum: the name with a smaller line under it, and the amount. */
@Composable
private fun SumLine(name: String, value: String, sub: String = "", ink: Color = Kc.ink, line: Boolean = true, faint: Boolean = false, onClick: (() -> Unit)? = null) {
    if (line) KLine()
    Row(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 9.dp).faint(faint), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f)) { Tx(name, 14.5, line = 20.0, lines = 2); if (sub.isNotEmpty()) Tx(sub, 11.5, color = Kc.muted, line = 16.0, lines = 1) }
        Tx(value, 14.5, 600, ink, lines = 1)
    }
}

/** A line with a box to type in. */
@Composable
private fun AskLine(name: String, sub: String = "", line: Boolean = true, top: Double = 9.0, end: Double = 9.0, box: @Composable () -> Unit) {
    if (line) KLine()
    Row(Modifier.fillMaxWidth().padding(top = top.dp, bottom = end.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f)) { Tx(name, 14.5, line = 20.0, lines = 2); if (sub.isNotEmpty()) Tx(sub, 11.5, color = Kc.muted, line = 16.0, lines = 1) }
        box()
    }
}

@Composable
private fun HandTab(onPick: (String) -> Unit) {
    val context = LocalContext.current
    val kind = (MoneyStore.boxes["kind"] ?: "0").toIntOrNull() ?: 0
    KSegment(listOf(t("Remittance", "রেমিট্যান্স"), t("Freelance", "ফ্রিল্যান্স"), t("My own", "নিজের মতো")), kind, gap = 12.0) { MoneyStore.box(context, "kind", it.toString()) }
    when (kind) { 0 -> SentTab(onPick); 1 -> JobTab(onPick); else -> OwnTab(onPick) }
}

private fun box(name: String): String = MoneyStore.boxes[name] ?: ""
private fun pct(x: Double, bn: Boolean): String = NumberWords.group(java.math.BigDecimal.valueOf(x).stripTrailingZeros().toPlainString(), bn) + "%"
private fun trim(x: Double): String = java.math.BigDecimal.valueOf(x).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
private val pen: @Composable () -> Unit = { SvgIcon(MoneyIc.pen, 16.dp, Kc.blue, 2f) }

/** The small flag inside a box; a tap changes the currency. */
@Composable
private fun LeadFlag(code: String, onClick: () -> Unit) { Box(Modifier.clip(CircleShape).clickable(onClick = onClick)) { Flag(code, 20) } }

@Composable
private fun BigResult(name: String, value: String, unit: String, faint: Boolean, lines: @Composable () -> Unit) {
    KCard(h = 14.0, v = 0.0, centre = true) {
        Gap(16.0)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) { Tx(name, 13.0, color = Kc.muted); if (faint) DemoTag() }
        Mix(Bit(value, fit(value, 33.0, 230.0), 600), Bit(" $unit", 17.0, 600), ink = Kc.green, line = 46.0, modifier = Modifier.faint(faint))
        Gap(8.0)
        Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) { lines() }
    }
}

@Composable
private fun SentTab(onPick: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val home = MoneyStore.home
    val code = box("sent.code").ifEmpty { "SAR" }
    val market = MoneyStore.rate(code, home)
    val typed = box("sent.amount")
    val bank = box("sent.rate.$code")
    val demo = typed.isEmpty()
    val a = num(typed) ?: 1000.0
    val r = num(bank) ?: market ?: 0.0
    val p = num(box("sent.bonus").ifEmpty { "2.5" }) ?: 0.0
    val (base, bonus, all) = MoneyMath.sent(a, r, p)
    fun put(k: String, v: String) = MoneyStore.box(context, k, v)
    KCard(h = 14.0, v = 12.0) {
        AskLine(t("You send", "কত পাঠাচ্ছেন"), line = false, top = 2.0) { KNum(typed, "1000", lead = { LeadFlag(code) { onPick("sent.code") } }) { put("sent.amount", it) } }
        AskLine(t("The bank's rate", "ব্যাংকের রেট"), if (market != null) t("The market has ", "বাজারে এখন ") + NumberWords.amount(market, bn) else "") { KNum(bank, two(market ?: 32.9), lead = pen) { put("sent.rate.$code", it) } }
        AskLine(t("Government bonus", "সরকারি প্রণোদনা"), t("When sent the legal way", "বৈধ পথে পাঠালে"), end = 2.0) { KNum(box("sent.bonus").ifEmpty { if ("sent.bonus" in MoneyStore.boxes) "" else "2.5" }, "2.5", tail = "%", lead = pen, max = 5) { put("sent.bonus", it) } }
    }
    val unit = word(home)
    BigResult(t("You get at home", "দেশে হাতে পাবেন"), NumberWords.amount(all, bn), unit, demo) {
        SumLine(NumberWords.group(trim(a), bn) + " " + word(code) + " × " + NumberWords.amount(r, bn), NumberWords.amount(base, bn), faint = demo)
        SumLine(t("Bonus ", "প্রণোদনা ") + pct(p, bn), "+ " + NumberWords.amount(bonus, bn), ink = Kc.green, faint = demo)
    }
    val others = box("sent.others.$code").split(' ').mapNotNull { num(it) }
    var add by remember { mutableStateOf(false) }
    var drop by remember { mutableStateOf<Double?>(null) }
    KCard(h = 14.0, v = 5.0) {
        Tx(t("Compare the rate of other places", "অন্য জায়গার রেট মিলিয়ে দেখুন"), 13.0, 600, Kc.muted, Modifier.padding(top = 9.dp, bottom = 2.dp))
        SumLine(t("Rate ", "রেট ") + NumberWords.amount(r, bn), NumberWords.amount(all, bn), t("The sum above", "এখনকার হিসাব"), line = false, faint = demo)
        // While no other rate is written, one is shown as a sample
        (if (others.isEmpty()) listOf(Math.round(r * 1.006 * 100.0) / 100.0) else others).forEach { o ->
            val x = MoneyMath.sent(a, o, p).third
            val d = x - all
            SumLine(
                t("Rate ", "রেট ") + NumberWords.amount(o, bn), NumberWords.amount(x, bn),
                if (Math.abs(d) < 0.005) t("The same", "একই") else NumberWords.group(trim(Math.abs(d)), bn) + " " + unit + (if (d > 0) t(" more", " বেশি") else t(" less", " কম")) + if (others.isEmpty()) t(" (sample)", " (ডেমো)") else "",
                if (d >= 0) Kc.green else Kc.red, faint = others.isEmpty(), onClick = if (others.isEmpty()) null else ({ drop = o }),
            )
        }
        KLine()
        Row(Modifier.fillMaxWidth().clickable { add = true }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) { SvgIcon(Ki.plus, 15.dp, Kc.blue, 2.4f); Tx(t("Add another rate", "আরেকটি রেট যোগ করুন"), 14.5, 600, Kc.blue, lines = 1) }
    }
    ShareSum {
        (if (bn) "রেমিট্যান্স\n" else "Remittance\n") + NumberWords.group(trim(a), bn) + " " + word(code) + " × " + NumberWords.amount(r, bn) + " = " + NumberWords.amount(base, bn) + " $unit\n" +
            t("Bonus ", "প্রণোদনা ") + pct(p, bn) + " = " + NumberWords.amount(bonus, bn) + " $unit\n" + t("You get at home: ", "দেশে হাতে পাবেন: ") + NumberWords.amount(all, bn) + " $unit"
    }
    if (add) KAskText(t("Another rate", "আরেকটি রেট"), "", trim(r * 1.006), name = if (bn) "১ ${word(code)} = কত ${word(home)}" else "1 $code in $home", keyboard = KeyboardType.Decimal, max = 10, onClose = { add = false }) { v -> num(en(v))?.takeIf { it > 0.0 }?.let { put("sent.others.$code", (others + it).distinct().joinToString(" ")) } }
    drop?.let { o -> KAsk(t("Take this rate off?", "এই রেট সরাবেন?"), NumberWords.amount(o, bn), t("Take off", "সরান"), danger = true, onClose = { drop = null }) { put("sent.others.$code", (others - o).joinToString(" ")) } }
}

@Composable
private fun JobTab(onPick: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val home = MoneyStore.home
    val code = box("job.code").ifEmpty { "USD" }
    val market = MoneyStore.rate(code, home)
    fun put(k: String, v: String) = MoneyStore.box(context, k, v)
    val demo = box("job.price").isEmpty()
    val price = num(box("job.price")) ?: 200.0
    val fee = num(if ("job.fee" in MoneyStore.boxes) box("job.fee") else "20") ?: 0.0
    val out = num(if ("job.out" in MoneyStore.boxes) box("job.out") else "3") ?: 0.0
    val r = num(box("job.rate.$code")) ?: market ?: 0.0
    val (f, left, hand) = MoneyMath.job(price, fee, out, r)
    val unit = word(home)
    val w = word(code)
    KCard(h = 14.0, v = 12.0) {
        AskLine(t("Price of the job", "কাজের দাম"), line = false, top = 2.0) { KNum(box("job.price"), "200", lead = { LeadFlag(code) { onPick("job.code") } }) { put("job.price", it) } }
        AskLine(t("Fee of the marketplace", "মার্কেটপ্লেসের ফি")) { KNum(if ("job.fee" in MoneyStore.boxes) box("job.fee") else "20", "20", tail = "%", lead = pen, max = 5) { put("job.fee", it) } }
        AskLine(t("Fee to take it out", "টাকা তোলার ফি")) { KNum(if ("job.out" in MoneyStore.boxes) box("job.out") else "3", "0", tail = " $w", lead = pen, max = 7) { put("job.out", it) } }
        AskLine(t("The bank's rate", "ব্যাংকের রেট"), if (market != null) t("The market has ", "বাজারে এখন ") + NumberWords.amount(market, bn) else "", end = 2.0) { KNum(box("job.rate.$code"), two(market ?: 122.5), lead = pen) { put("job.rate.$code", it) } }
    }
    BigResult(t("You get", "হাতে পাবেন"), NumberWords.amount(hand, bn), unit, demo) {
        SumLine(t("Price of the job", "কাজের দাম"), NumberWords.amount(price, bn) + " $w", faint = demo)
        SumLine(t("Marketplace fee ", "মার্কেটপ্লেসের ফি ") + pct(fee, bn), "− " + NumberWords.amount(f, bn) + " $w", ink = Kc.red, faint = demo)
        SumLine(t("Fee to take it out", "তোলার ফি"), "− " + NumberWords.amount(out, bn) + " $w", ink = Kc.red, faint = demo)
        SumLine(t("The rest, ", "বাকি ") + NumberWords.group(trim(left), bn) + " $w × " + NumberWords.amount(r, bn), NumberWords.amount(hand, bn) + " $unit", ink = Kc.green, faint = demo)
    }
    var ask by remember { mutableStateOf(false) }
    val want = num(box("job.want")) ?: 25000.0
    val need = MoneyMath.priceFor(want, fee, out, r)
    KCard(h = 14.0, v = 12.0, onClick = { ask = true }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            SvgIcon(ClockIc.swap, 20.dp, Kc.blue, 2f)
            Column(Modifier.weight(1f)) {
                Tx(if (bn) NumberWords.group(trim(want), true) + " $unit হাতে পেতে চাইলে" else "To get ${NumberWords.group(trim(want), false)} $unit", 14.0, 500, line = 20.0, lines = 1)
                Tx(if (need == null) "–" else if (bn) "কাজের দাম ধরুন ${NumberWords.amount(need, true)} $w" else "Ask ${NumberWords.amount(need, false)} $w for the job", 12.5, 600, Kc.blue, line = 18.0, lines = 1)
            }
        }
    }
    ShareSum {
        (if (bn) "ফ্রিল্যান্স কাজ\n" else "Freelance job\n") + t("Price: ", "দাম: ") + NumberWords.amount(price, bn) + " $w\n" + t("Fee ", "ফি ") + pct(fee, bn) + ": " + NumberWords.amount(f, bn) + " $w\n" +
            t("To take it out: ", "তোলার ফি: ") + NumberWords.amount(out, bn) + " $w\n" + t("Rate: ", "রেট: ") + NumberWords.amount(r, bn) + "\n" + t("You get: ", "হাতে পাবেন: ") + NumberWords.amount(hand, bn) + " $unit"
    }
    if (ask) KAskText(t("How much do you want in hand?", "হাতে কত পেতে চান?"), box("job.want"), "25000", name = unit, keyboard = KeyboardType.Decimal, max = 12, onClose = { ask = false }) { v -> num(en(v))?.let { put("job.want", trim(it)) } }
}

/** Any money at any rate, with a part added or taken and a fixed cost. */
@Composable
private fun OwnTab(onPick: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val home = MoneyStore.home
    val code = box("own.code").ifEmpty { "USD" }
    val market = MoneyStore.rate(code, home)
    fun put(k: String, v: String) = MoneyStore.box(context, k, v)
    val demo = box("own.amount").isEmpty()
    val a = num(box("own.amount")) ?: 100.0
    val r = num(box("own.rate.$code")) ?: market ?: 0.0
    val plus = box("own.sign") == "+"
    val p = num(box("own.part")) ?: 0.0
    val cost = num(box("own.cost")) ?: 0.0
    val base = a * r
    val part = base * p / 100.0
    val all = base + (if (plus) part else -part) - cost
    val unit = word(home)
    KCard(h = 14.0, v = 12.0) {
        AskLine(t("Amount", "পরিমাণ"), line = false, top = 2.0) { KNum(box("own.amount"), "100", lead = { LeadFlag(code) { onPick("own.code") } }) { put("own.amount", it) } }
        AskLine(t("Rate", "রেট"), if (market != null) t("The market has ", "বাজারে এখন ") + NumberWords.amount(market, bn) else "") { KNum(box("own.rate.$code"), two(market ?: 120.0), lead = pen) { put("own.rate.$code", it) } }
        AskLine(if (plus) t("Added part", "বাড়তি যোগ") else t("Part taken off", "বাদ যাবে")) {
            KPill(if (plus) "+" else "−") { put("own.sign", if (plus) "-" else "+") }
            KNum(box("own.part"), "0", tail = "%", lead = pen, max = 5) { put("own.part", it) }
        }
        AskLine(t("Other cost", "অন্য খরচ"), end = 2.0) { KNum(box("own.cost"), "0", tail = " $unit", lead = pen, max = 9) { put("own.cost", it) } }
    }
    BigResult(t("You get", "হাতে পাবেন"), NumberWords.amount(all, bn), unit, demo) {
        SumLine(NumberWords.group(trim(a), bn) + " " + word(code) + " × " + NumberWords.amount(r, bn), NumberWords.amount(base, bn), faint = demo)
        if (p != 0.0) SumLine((if (plus) t("Added ", "যোগ ") else t("Taken off ", "বাদ ")) + pct(p, bn), (if (plus) "+ " else "− ") + NumberWords.amount(part, bn), ink = if (plus) Kc.green else Kc.red, faint = demo)
        if (cost != 0.0) SumLine(t("Other cost", "অন্য খরচ"), "− " + NumberWords.amount(cost, bn), ink = Kc.red, faint = demo)
    }
    ShareSum { NumberWords.group(trim(a), bn) + " " + word(code) + " × " + NumberWords.amount(r, bn) + " = " + NumberWords.amount(base, bn) + " $unit\n" + t("You get: ", "হাতে পাবেন: ") + NumberWords.amount(all, bn) + " $unit" }
}

@Composable
private fun ShareSum(text: () -> String) {
    val context = LocalContext.current
    KBtn(t("Share the sum", "হিসাবটি শেয়ার করুন"), Modifier.fillMaxWidth(), ClockIc.share, white = true) { shareText(context, text()) }
}

// ---- the chart (E6) ----

@Composable
private fun ChartTab(onPick: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val from = MoneyStore.from
    val to = MoneyStore.to
    val ranges = listOf(7, 30, 90, 365)
    var range by remember { mutableStateOf(1) }
    var points by remember { mutableStateOf<List<Pair<LocalDate, Double>>?>(null) }
    var tries by remember { mutableStateOf(0) }
    LaunchedEffect(from, to, range, tries, MoneyStore.rates?.updated) { points = null; points = MoneyStore.history(context, from, to, ranges[range]) }
    val list = points ?: emptyList()
    val now = MoneyStore.rate(from, to)
    KCard(h = 14.0, v = 13.0) {
        Row(Modifier.fillMaxWidth().padding(bottom = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.clip(RoundedCornerShape(14.dp)).clickable { onPick("from") }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) { Flag(from, 28); Tx(word(from), 15.0, 600, lines = 1) }
            SvgIcon(Ki.right, 15.dp, Kc.faint, 2.2f)
            Row(Modifier.clip(RoundedCornerShape(14.dp)).clickable { onPick("to") }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) { Flag(to, 28); Tx(word(to), 15.0, 600, lines = 1) }
            Spacer(Modifier.weight(1f))
            Tx(now?.let { amount(it, to) } ?: "–", 20.0, 600, Kc.blue, lines = 1)
        }
        val moved = if (list.size > 1) list.last().second - list.first().second else null
        Tx(
            if (points == null) t("Bringing the old rates…", "পুরোনো রেট আসছে…") else if (moved == null) t("The old rates could not be brought. Tap to try again.", "পুরোনো রেট আনা যায়নি। আবার চাপুন।")
            else if (bn) "${dg(ranges[range], true)} দিনে ${step(moved, list.last().second, true)} ${word(to)} ${if (moved >= 0) "বেড়েছে" else "কমেছে"}" else "${if (moved >= 0) "Up" else "Down"} ${step(moved, list.last().second, false)} $to in ${ranges[range]} days",
            12.5, 600, if (moved == null) Kc.muted else if (moved >= 0) Kc.green else Kc.red, Modifier.padding(bottom = 12.dp).then(if (points != null && moved == null) Modifier.clickable { tries++ } else Modifier),
        )
        RateLine(list.map { it.second })
        Row(Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 13.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            val first = list.firstOrNull()?.first ?: LocalDate.now().minusDays(ranges[range].toLong())
            val day: (LocalDate) -> String = { CalText.num(it.dayOfMonth, bn) + " " + CalText.month(it.monthValue, bn) }
            listOf(day(first), day(first.plusDays(java.time.temporal.ChronoUnit.DAYS.between(first, LocalDate.now()) / 2)), t("Today", "আজ")).forEach { Tx(it, 11.0, color = Kc.muted, lines = 1) }
        }
        KPicks(listOf(t("7 days", "৭ দিন"), t("1 month", "১ মাস"), t("3 months", "৩ মাস"), t("1 year", "১ বছর")), range, gap = 0.0) { range = it }
    }
    if (list.size > 1) KCard(h = 8.0, v = 12.0) {
        val v = list.map { it.second }
        Row(Modifier.fillMaxWidth()) {
            listOf(t("Lowest", "সবচেয়ে কম") to v.min(), t("Average", "গড়") to v.average(), t("Highest", "সবচেয়ে বেশি") to v.max()).forEach { (n, x) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Tx(n, 11.5, color = Kc.muted, line = 17.0, lines = 1); Tx(NumberWords.amount(x, bn), 15.5, 600, line = 22.0, lines = 1) }
            }
        }
    }
    var add by remember { mutableStateOf(false) }
    var drop by remember { mutableStateOf<Int?>(null) }
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Tx(t("RATE ALERT", "রেট অ্যালার্ট"), 13.0, 600, Kc.muted, Modifier.weight(1f), lines = 1)
        SmallBtn(t("New", "নতুন"), Ki.plus, 2.4f) { add = true }
    }
    val alert: @Composable (String, Boolean, () -> Unit, () -> Unit) -> Unit = { title, on, onSwitch, onOpen ->
        KCard(h = 14.0, v = 12.0, gap = 10.0, onClick = onOpen) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SvgIcon(Ki.bell, 21.dp, Kc.blue, 1.9f)
                Column(Modifier.weight(1f)) {
                    Tx(title, 14.5, 600, lines = 2)
                    Tx(t("It looks once a day and sends a notification", "দিনে একবার দেখে নোটিফিকেশন দেবে"), 12.0, color = Kc.muted, line = 17.0, lines = 1)
                }
                Box(Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onSwitch).padding(vertical = 6.dp)) { SettingSwitch(on) }
            }
        }
    }
    fun words(a: String, b: String, goal: Double) = if (bn) "${word(a)} ${NumberWords.group(trim(goal), true)} ${word(b)} ছুঁলে" else "When 1 $a reaches ${NumberWords.group(trim(goal), false)} $b"
    val demoGoal = now?.let { if (it >= 20.0) Math.ceil(it + 0.5) else it * 1.01 } ?: 126.0
    if (MoneyStore.alerts.isEmpty()) Box(Modifier.faint(true)) { alert(words(from, to, demoGoal), false, { add = true }) { add = true } }
    MoneyStore.alerts.forEach { a -> alert(words(a.from, a.to, a.goal), a.on, { MoneyStore.switchAlert(context, a.id, !a.on); askNotes(context) }) { drop = a.id } }
    if (add) KAskText(
        t("Tell me when it reaches", "কত হলে জানাব?"), "", trim(demoGoal), name = if (bn) "১ ${word(from)} = কত ${word(to)}" else "1 $from in $to", keyboard = KeyboardType.Decimal, max = 10, onClose = { add = false },
    ) { v -> num(en(v))?.takeIf { it > 0.0 }?.let { MoneyStore.putAlert(context, from, to, it); askNotes(context) } }
    drop?.let { id -> KAsk(t("Delete this alert?", "এই অ্যালার্ট মুছবেন?"), "", t("Delete", "মুছুন"), danger = true, onClose = { drop = null }) {
        val old = MoneyStore.alerts.firstOrNull { it.id == id }
        MoneyStore.dropAlert(context, id)
        if (old != null) Undo.say(t("The alert was deleted", "অ্যালার্ট মুছে গেছে")) { MoneyStore.bring(context, old) }
    } }
}

/** The line of the rates with a soft fill under it and lines at round numbers. */
@Composable
private fun RateLine(v: List<Double>) {
    val bn = calBn
    val measure = rememberTextMeasurer()
    val blue = Kc.blue
    val grid = Kc.line
    val faint = Kc.faint
    val white = Kc.card
    Canvas(Modifier.fillMaxWidth().height(154.dp)) {
        if (v.size < 2) return@Canvas
        val w = size.width
        val h = 150.dp.toPx()
        val low = v.min()
        val high = v.max()
        val room = (high - low).takeIf { it > 0.0 } ?: (high * 0.01)
        val a = low - room * 0.16
        val z = high + room * 0.16
        fun y(x: Double) = (h - (x - a) / (z - a) * h).toFloat()
        val lines = MoneyMath.ruler(a, z)
        val steps = if (lines.size > 1) lines[1] - lines[0] else 1.0
        val digits = if (steps >= 1.0) 0 else if (steps >= 0.1) 1 else if (steps >= 0.01) 2 else 4
        val left = 34.dp.toPx()
        lines.forEach { x ->
            drawLine(grid, Offset(0f, y(x)), Offset(w, y(x)), 1.dp.toPx())
            val word = measure.measure(NumberWords.group(java.math.BigDecimal.valueOf(x).setScale(digits, java.math.RoundingMode.HALF_UP).toPlainString(), bn), TextStyle(color = faint, fontSize = 10.5.sp, fontFamily = InterFamily))
            if (y(x) - word.size.height - 1.dp.toPx() > -4.dp.toPx()) drawText(word, topLeft = Offset(0f, y(x) - word.size.height - 1.dp.toPx()))
        }
        val p = v.mapIndexed { i, x -> Offset(left + i * (w - left - 8.dp.toPx()) / (v.size - 1), y(x)) }
        val path = Path().apply {
            moveTo(p[0].x, p[0].y)
            for (i in 1 until p.size) {
                val p0 = p[maxOf(0, i - 2)]
                val p1 = p[i - 1]
                val p2 = p[i]
                val p3 = p[minOf(p.size - 1, i + 1)]
                cubicTo(p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f, p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f, p2.x, p2.y)
            }
        }
        val fill = Path().apply { addPath(path); lineTo(p.last().x, h); lineTo(p.first().x, h); close() }
        drawPath(fill, Brush.verticalGradient(listOf(blue.copy(alpha = 0.20f), blue.copy(alpha = 0f)), 0f, h))
        drawPath(path, blue, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(white, 6.7.dp.toPx(), p.last())
        drawCircle(blue, 4.3.dp.toPx(), p.last())
    }
}

// ---- choose a currency (E7) ----

private val STAR = listOf("M12 3.5l2.6 5.4 5.9.8-4.3 4.1 1 5.9L12 16.9 6.8 19.7l1-5.9L3.5 9.7l5.9-.8z")

@Composable
private fun PickPage(which: String, onBack: () -> Unit, onPick: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var query by remember { mutableStateOf("") }
    val q = query.trim()
    val known = remember(MoneyStore.rates) { MoneyStore.rates?.rates?.keys?.let { k -> Coins.all.filter { it.code in k } } ?: Coins.all }
    val found = known.filter { c -> q.isEmpty() || listOf(c.code, c.en, c.landEn).any { it.contains(q, ignoreCase = true) } || c.bn.contains(q) || c.landBn.contains(q) }
    val top = MoneyStore.stars.filter { s -> found.any { it.code == s } }
    val rest = found.filter { it.code !in MoneyStore.stars }.let { l -> if (bn) l.sortedWith(compareBy { it.bn }) else l.sortedBy { it.en } }
    KPage(t("Choose a currency", "মুদ্রা বেছে নিন"), onBack, scroll = false) {
        KSearch(query, t("A country or a currency", "দেশ বা মুদ্রার নাম লিখুন"), gap = 14.0, top = 8.0) { query = it.take(30) }
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            val line: @Composable (String, Boolean, Boolean) -> Unit = { code, first, last ->
                // The lines of a long list are drawn one by one; together they look like one card
                val shape = RoundedCornerShape(topStart = if (first) 18.dp else 0.dp, topEnd = if (first) 18.dp else 0.dp, bottomStart = if (last) 18.dp else 0.dp, bottomEnd = if (last) 18.dp else 0.dp)
                val starred = code in MoneyStore.stars
                Column(Modifier.fillMaxWidth().clip(shape).background(Kc.card).clickable { onPick(code) }.padding(horizontal = 14.dp)) {
                    if (first) Gap(3.0) else KLine()
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        Flag(code, 32)
                        Column(Modifier.weight(1f)) { Tx(Coins.of(code).let { if (bn) it.bn else it.en }, 14.5, 500, line = 19.0, lines = 1); Tx(code, 11.5, color = Kc.muted, line = 15.0) }
                        if (which == "list") KTick(code in MoneyStore.list, 21)
                        else Box(Modifier.size(34.dp).clip(CircleShape).clickable { MoneyStore.keepStars(context, if (starred) MoneyStore.stars - code else MoneyStore.stars + code) }, contentAlignment = Alignment.Center) {
                            SvgIcon(STAR, if (starred) 23.dp else 20.dp, if (starred) Kc.amber else (if (WhiteLook.on) Color(0xFFC3C8D0) else Kc.faint), 2f, fill = starred)
                        }
                    }
                    if (last) Gap(3.0)
                }
            }
            if (top.isNotEmpty()) { item { KHead(t("YOUR FAVOURITES", "আপনার পছন্দ")) }; items(top.size) { i -> line(top[i], i == 0, i == top.size - 1) }; item { Gap(12.0) } }
            if (rest.isNotEmpty()) { item { KHead(t("ALL CURRENCIES", "সব মুদ্রা")) }; items(rest.size) { i -> line(rest[i].code, i == 0, i == rest.size - 1) } }
            item { if (found.isEmpty()) KNote(t("Nothing found", "কিছু পাওয়া যায়নি"), top = 20.0); Gap(28.0) }
        }
    }
}
