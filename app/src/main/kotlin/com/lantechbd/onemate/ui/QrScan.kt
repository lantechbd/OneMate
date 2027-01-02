package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.CodeReader
import com.lantechbd.onemate.data.CodeStore
import com.lantechbd.onemate.data.ScanCode
import com.lantechbd.onemate.engine.Bars
import com.lantechbd.onemate.engine.CodeKind
import com.lantechbd.onemate.engine.QrArt
import com.lantechbd.onemate.engine.QrCode
import com.lantechbd.onemate.engine.QrLook
import java.time.LocalDate
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples M1, M2, M6, M7, M8 and L4): reading codes with the camera or from a picture, many at once, the list and its settings.
// ---------------------------------------------------------------------------------------------

/** Opens the scanner of Google; says why when it cannot. */
internal fun openScanner(context: Context, onCode: (String, Int) -> Unit) {
    CodeReader.scan(context, CodeStore.set, { why ->
        if (why != null) islamToast(
            context,
            if (why.contains("download", true) || why.contains("module", true)) t("Google is fetching its scanner, only this once. Keep the internet on and try again in a minute.", "গুগলের স্ক্যানার প্রথমবার নামছে। ইন্টারনেট চালু রেখে এক মিনিট পরে আবার চাপুন।")
            else t("The scanner could not be opened. Use \"From photo\" instead.", "স্ক্যানার খোলা যায়নি। \"ছবি থেকে\" দিয়ে চেষ্টা করুন।"),
        )
    }, onCode)
}

/** Reads the codes of a picture that the user chooses; more than one are all kept. */
@Composable
internal fun rememberCodePhoto(onCodes: (List<Pair<String, Int>>) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pick = rememberPhotoPick("code") { b ->
        scope.launch {
            val found = CodeReader.read(b)
            when {
                found == null -> islamToast(context, t("The reader is not ready on this phone yet. Keep the internet on and try again in a minute.", "কোড পড়ার অংশটা এখনো নামেনি। ইন্টারনেট চালু রেখে এক মিনিট পরে আবার চেষ্টা করুন।"))
                found.isEmpty() -> islamToast(context, t("No code was found in this picture.", "এই ছবিতে কোনো কোড পাওয়া যায়নি।"))
                else -> { CodeReader.said(context, CodeStore.set); onCodes(found) }
            }
        }
    }
    return pick.gallery
}

/** The page "QR scan". [onMake] opens the page that makes codes. */
@Composable
fun QrScanScreen(onMake: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    remember { CodeStore.ensure(context, UiSettings.qrStyle); 0 }
    // These pages have no result picture; an older one from another tool is cleared
    ReportResult(null)
    val nav = rememberKNav("main", setOf("settings"))
    val gate = rememberPinGate()
    var open by remember { mutableStateOf(0L) }
    var seen by remember { mutableStateOf(false) }
    fun show(c: ScanCode) { open = c.id; nav.go("result") }
    /** What comes after a code was read, as the user chose it. */
    fun got(raw: String, format: Int) {
        val s = CodeStore.set
        val c = CodeStore.add(context, raw, format)
        if (s.copy) ExportKit.copyText(context, raw)
        when (s.after) {
            1 -> { show(c); if (c.read.kind != CodeKind.MONEY && c.read.kind != CodeKind.TEXT) CodeDo.act(context, c) }
            2 -> CodeDo.copy(context, raw)
            3 -> { CodeStore.addMany(context, raw); if (nav.at != "many") nav.go("many"); openScanner(context) { r, f -> got(r, f) } }
            else -> {
                show(c)
                when (c.read.kind) {
                    CodeKind.LINK -> if (s.link == 1) CodeDo.act(context, c)
                    CodeKind.WIFI -> if (s.wifi == 1) CodeDo.act(context, c)
                    CodeKind.PRODUCT -> if (s.goods == 1) CodeDo.search(context, c)
                    CodeKind.PHONE -> if (s.phone == 0) CodeDo.act(context, c)
                }
            }
        }
    }
    val photo = rememberCodePhoto { l -> l.reversed().forEach { CodeStore.add(context, it.first, it.second) }; if (l.size == 1) CodeStore.scans.firstOrNull()?.let { show(it) } else { islamToast(context, t("${l.size} codes were found", "${dg(l.size, true)}টি কোড পাওয়া গেছে")); nav.go("all") } }
    fun unlocked(run: () -> Unit) { if (!CodeStore.set.lock || seen) run() else gate.require(hard = false, say = t("Unlock to see the list", "তালিকা দেখতে আনলক করুন")) { seen = true; run() } }
    when (nav.at) {
        "result" -> CodePage(open, onMake, { nav.back() })
        "many" -> ManyPage { nav.back() }
        "settings" -> SettingsPage(gate) { nav.back() }
        "all" -> AllPage(gate, { show(it) }, { nav.go("bin") }) { nav.back() }
        // v0.1.455: what was deleted here waits 30 days, in the same bin as the scans
        "bin" -> ScanBinPage { nav.back() }
        else -> MainPage(gate, seen || !CodeStore.set.lock, onBack, { openScanner(context) { r, f -> got(r, f) } }, photo, { show(it) }, { unlocked { } }, { p -> if (p == "all") unlocked { nav.go("all") } else nav.go(p) }, { got(it, if (it.length == 8) 64 else if (it.length == 12) 512 else 32) })
    }
    PinGateDialogs(gate)
}

@Composable
private fun MainPage(gate: PinGate, free: Boolean, onBack: () -> Unit, onScan: () -> Unit, onPhoto: () -> Unit, onOpen: (ScanCode) -> Unit, onUnlock: () -> Unit, onPart: (String) -> Unit, onNumber: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val s = CodeStore.set
    var ask by remember { mutableStateOf(false) }
    KPage(t("QR Scan", "QR স্ক্যান"), onBack, onSearch = { onPart("all") }, help = toolHelp("qrscan"), more = listOf(HeaderAction(t("Scan settings", "স্ক্যানের সেটিংস"), Ki.sliders) { onPart("settings") })) {
        Gap(8.0)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wide = maxWidth
            KTwo(
                a = { m -> KDrop(t("Scan for", "কী স্ক্যান"), whatOpts(), s.what, m, if (s.what == 0) Qi.qr else whatOpts()[s.what].icon, width = wide, note = t("With one kind chosen the scan is quicker", "একটা বেছে দিলে স্ক্যান আরও দ্রুত হয়")) { CodeStore.settings(context, s.copy(what = it)) } },
                b = { m ->
                    KDrop(
                        t("After scan", "স্ক্যানের পর"), listOf(Opt(t("Result", "ফল দেখান"), t("Checked before it opens", "খোলার আগে যাচাইসহ"), Ki.note), Opt(t("Open at once", "সরাসরি খুলুন"), t("Link, Wi-Fi, call and others", "লিংক, ওয়াইফাই, কল"), Qi.link), Opt(t("Only copy", "শুধু কপি"), t("Goes to the clipboard", "পেস্ট করার জন্য তৈরি"), Ki.copy), Opt(t("Next one", "পরেরটা স্ক্যান"), t("Goes on by itself", "একটার পর একটা চলবে"), Ki.list)),
                        s.after, m, Ki.note,
                    ) { CodeStore.settings(context, s.copy(after = it)) }
                },
            )
        }
        KCard(h = 12.0, v = 12.0) {
            Poster()
            Gap(12.0)
            KBtn(t("Scan now", "স্ক্যান করুন"), Modifier.fillMaxWidth(), Qi.scan, height = 52, size = 16.0, onClick = onScan)
        }
        KGrid(3, 3) { i, m ->
            when (i) {
                0 -> KTile(t("From photo", "ছবি থেকে"), Ki.photo, Kc.teal, m, size = 13.0, weight = 500, icons = 22, top = 11.0, end = 9.0, round = 16, onClick = onPhoto)
                1 -> KTile(t("Many at once", "একটানা"), Ki.list, Kc.amber, m, size = 13.0, weight = 500, icons = 22, top = 11.0, end = 9.0, round = 16) { onPart("many") }
                else -> KTile(t("Type number", "নম্বর লিখে"), Qi.bars, Kc.ink, m, size = 13.0, weight = 500, icons = 22, top = 11.0, end = 9.0, round = 16) { ask = true }
            }
        }
        val list = CodeStore.scans
        KHead(t("RECENT", "আগের স্ক্যান"), if (list.isEmpty()) "" else if (bn) "সব ${dg(list.size, true)}টি" else "All ${list.size}", onRight = { onPart("all") }, extra = if (list.isEmpty()) ({ DemoTag() }) else null)
        if (!free && list.isNotEmpty()) KCard(h = 14.0, v = 3.0) { KRow(t("The list is locked", "তালিকায় তালা দেওয়া"), t("Tap to unlock it", "খুলতে চাপুন"), Ki.lock, Kc.violet, line = false, onClick = onUnlock) }
        else CodeRows(if (list.isEmpty()) demoCodes(bn) else list.sortedByDescending { it.star }.take(if (list.any { it.star }) 6 else 4).let { l -> if (l.any { it.star }) l else list.take(4) }, list.isEmpty(), gate, onOpen)
        KNote(t("Reads offline, the list stays on your phone", "ইন্টারনেট ছাড়াই পড়ে, তালিকা শুধু ফোনে থাকে"), Ki.shield)
    }
    if (ask) KAskText(t("Number under the bars", "বারকোডের নিচের নম্বর"), "", "8901234567890", t("8, 12 or 13 digits", "৮, ১২ বা ১৩ সংখ্যা"), KeyboardType.Number, 13, { ask = false }) { v ->
        val n = en(v).filter { it.isDigit() }
        if (n.length !in listOf(8, 12, 13)) islamToast(context, t("The number must have 8, 12 or 13 digits.", "নম্বরটা ৮, ১২ বা ১৩ সংখ্যার হতে হবে।")) else onNumber(n)
    }
}

/** What the list shows before the first scan. */
private fun demoCodes(bn: Boolean): List<ScanCode> {
    val now = System.currentTimeMillis()
    return listOf(ScanCode(-1, now, "WIFI:T:WPA;S:Home-WiFi;P:sample-pass-27;;", name = if (bn) "বাসার ওয়াইফাই" else "Home Wi-Fi"), ScanCode(-2, now, "https://example.com"), ScanCode(-3, now, "BEGIN:VCARD\nFN:${if (bn) "করিম ইলেকট্রিক" else "Karim Electric"}\nTEL:01700000000\nEND:VCARD"))
}

private fun whatOpts(): List<Opt> = listOf(
    Opt(t("All codes", "সব কোড"), t("Reads whatever it sees", "যা সামনে পাবে তাই পড়বে"), Qi.qr, head = t("USED MOST", "সবচেয়ে বেশি লাগে")), Opt(t("Only QR codes", "শুধু QR কোড"), t("Links, Wi-Fi, cards", "লিংক, ওয়াইফাই, কার্ড"), Qi.scan), Opt(t("Product barcodes", "পণ্যের বারকোড"), "EAN-13, EAN-8, UPC", Qi.bars), Opt(t("ISBN of books", "বইয়ের ISBN"), t("The code on the back of a book", "বইয়ের পেছনের কোড"), Qi.book),
    Opt("Data Matrix", t("Small parts, medicine boxes", "ছোট যন্ত্রাংশ, ওষুধের প্যাকেট"), Qi.dots, head = t("OTHER CODES", "অন্য কোড")), Opt("PDF417", t("Behind tickets and cards", "টিকিট ও কার্ডের পেছনে"), Qi.card), Opt("Aztec", t("Train and plane tickets", "ট্রেন ও বিমানের টিকিট"), Qi.eyes), Opt("Code 128, Code 39", t("Courier, store, factory", "কুরিয়ার, গুদাম, কারখানা"), Qi.box), Opt("ITF, Codabar, Code 93", t("Cartons and libraries", "কার্টন ও লাইব্রেরি"), Qi.frame),
)

/** The picture over the button: a code between four corners. */
@Composable
private fun Poster() {
    val art = remember { QrArt.plain(QrCode.encode("https://lantechbd.com", 2)!!, QrLook(mark = 0), emptyList()) }
    val ground = if (WhiteLook.on) listOf(Color(0xFFDCE8FF), Color(0xFFF1EBFF)) else listOf(Color(0xFF22304A), Color(0xFF322A4A))
    Box(Modifier.fillMaxWidth().height(196.dp).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(ground)), contentAlignment = Alignment.Center) {
        Box(Modifier.shadow(9.dp, RoundedCornerShape(18.dp), clip = false).clip(RoundedCornerShape(18.dp)).background(Color.White).padding(15.dp)) { ArtView(art, Modifier.size(116.dp)) }
        Box(Modifier.size(190.dp)) { Canvas(Modifier.fillMaxSize()) { corners(8f, 8f, 182f, 182f, 30f, 13f); drawLine(Color(0xBF2F6FDB), Offset(20.dp.toPx(), 95.dp.toPx()), Offset(170.dp.toPx(), 95.dp.toPx()), 2.5.dp.toPx(), StrokeCap.Round) } }
    }
}

/** Four blue corners of a viewfinder; the numbers are dp. */
internal fun DrawScope.corners(x0: Float, y0: Float, x1: Float, y1: Float, long: Float, round: Float) {
    val k = density
    listOf(floatArrayOf(x0, y0, 1f, 1f), floatArrayOf(x1, y0, -1f, 1f), floatArrayOf(x0, y1, 1f, -1f), floatArrayOf(x1, y1, -1f, -1f)).forEach { (x, y, sx, sy) ->
        drawPath(Path().apply { moveTo(x * k, (y + sy * long) * k); lineTo(x * k, (y + sy * round) * k); quadraticTo(x * k, y * k, (x + sx * round) * k, y * k); lineTo((x + sx * long) * k, y * k) }, Color(0xFF2F6FDB), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** The card with the codes of a list; the button at the end of each does its work at once. */
@Composable
internal fun CodeRows(list: List<ScanCode>, demo: Boolean = false, gate: PinGate? = null, onOpen: (ScanCode) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    KCard(modifier = Modifier.faint(demo), h = 14.0, v = 3.0) {
        list.forEachIndexed { i, c ->
            val f = codeFace(c.read.kind)
            val kind = c.read.kind
            val last = if (kind == CodeKind.PRODUCT) CodeStore.pricesOf(c.raw).lastOrNull() else null
            val at = if (demo) if (bn) "আজ" else "Today" else CodeDo.whenRead(c.at, bn)
            KRow(
                CodeStore.title(c, bn), if (last != null) (if (bn) "গতবার ${money(last.price, true)} টাকা" else "Last price ${money(last.price, false)} Tk") else if (kind == CodeKind.WIFI && c.name.isNotEmpty()) at else f.name + " · " + at,
                lead = { KIconBox(f.icon, f.ink(), f.fill()) }, line = i > 0, pad = 9.0, onClick = { if (!demo) onOpen(c) },
                // v0.1.455: the three dots of the scan list: name, share, delete
                right = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KPill(if (last != null) t("Prices", "দাম দেখুন") else f.word) { if (!demo) { if (last != null || kind == CodeKind.MONEY || kind == CodeKind.PRODUCT || kind == CodeKind.BOOK) onOpen(c) else CodeDo.act(context, c) } }
                        if (!demo && gate != null) SeenDots(seen(c), gate)
                    }
                },
            )
        }
    }
}

// ---- the whole list ----

@Composable
private fun AllPage(gate: PinGate, onOpen: (ScanCode) -> Unit, onBin: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var find by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(-1) }
    var sort by remember { mutableStateOf(0) }
    val all = CodeStore.scans
    val kinds = (0..CodeKind.TEXT).filter { k -> all.any { it.read.kind == k } }
    val q = find.trim()
    val list = all.filter { (kind < 0 || it.read.kind == kind) && (q.isEmpty() || it.raw.contains(q, true) || CodeStore.title(it, bn).contains(q, true)) }.let { l -> if (sort == 1) l.sortedBy { it.at } else if (sort == 2) l.sortedBy { CodeStore.title(it, bn).lowercase() } else l.sortedByDescending { it.at } }
    KPage(t("All codes", "সব কোড"), onBack, more = listOf(HeaderAction(t("Deleted scans", "মুছে ফেলা স্ক্যান"), Ki.bin, onBin))) {
        KSearch(find, t("Search by name or text", "নাম বা ভেতরের লেখা খুঁজুন")) { find = it }
        if (kinds.size > 1) KChips(listOf(KChip(t("All ", "সব ") + dg(all.size, bn))) + kinds.map { k -> codeFace(k).let { f -> KChip(f.name + " " + dg(all.count { it.read.kind == k }, bn), f.icon, f.ink()) } }, if (kind < 0) 0 else kinds.indexOf(kind) + 1) { kind = if (it == 0) -1 else kinds[it - 1] }
        if (list.isEmpty()) KNote(if (all.isEmpty()) t("No code has been scanned yet", "এখনো কোনো কোড স্ক্যান করা হয়নি") else t("Nothing found", "কিছু পাওয়া যায়নি"), Ki.search, Kc.muted, top = 40.0)
        val stars = if (q.isEmpty() && kind < 0) list.filter { it.star } else emptyList()
        if (stars.isNotEmpty()) { KHead(t("FAVOURITES", "পছন্দের")); CodeRows(stars, gate = gate, onOpen = onOpen) }
        var first = true
        list.filter { it !in stars }.groupBy { if (sort == 2) "" else dayWord(CodeDo.dayOf(it.at), bn) }.forEach { (day, l) ->
            if (day.isNotEmpty() || first) KHead(day.ifEmpty { t("BY NAME", "নামে সাজানো") }, extra = if (first) ({ KIcon(Ki.sort, Kc.blue, 18, 26, 2f) { sort = (sort + 1) % 3; islamToast(context, listOf(t("Newest first", "নতুন আগে"), t("Oldest first", "পুরোনো আগে"), t("By name", "নামে"))[sort]) } }) else null)
            first = false
            CodeRows(l, gate = gate, onOpen = onOpen)
        }
    }
}

/** "আজ", "গতকাল", else the month ("ডিসেম্বর"), with its year when it is not this one. */
internal fun dayWord(d: LocalDate, bn: Boolean): String {
    val now = LocalDate.now()
    return when { d == now -> t("TODAY", "আজ"); d == now.minusDays(1) -> t("YESTERDAY", "গতকাল"); d.isAfter(now.minusDays(7)) -> CalText.dayName(d.dayOfWeek.value, bn).let { if (bn) it else it.uppercase() }; else -> CalText.month(d.monthValue, bn).let { if (bn) it else it.uppercase() } + if (d.year == now.year || d.isAfter(now.minusMonths(6))) "" else " " + dg(d.year, bn) }
}

// ---- many at once (M6) ----

@Composable
internal fun ManyPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val s = CodeStore.set
    var edit by remember { mutableStateOf("") }
    var clear by remember { mutableStateOf(false) }
    val demo = CodeStore.many.isEmpty()
    class Line(val id: Long, val code: String, val name: String, val price: java.math.BigDecimal?, val count: Int)
    val names = if (bn) listOf("সয়াবিন তেল ২ লিটার", "চিনি ১ কেজি", "চা পাতা ৪০০ গ্রাম", "সাবান") else listOf("Soybean oil 2 L", "Sugar 1 kg", "Tea 400 g", "Soap")
    val lines = if (demo) listOf(380 to 3, 130 to 5, 210 to 4, 65 to 3).mapIndexed { i, (p, n) -> Line(-1L - i, "", names[i], p.toBigDecimal(), n) }
    else CodeStore.many.map { l -> Line(l.id, l.code, CodeStore.goods[l.code] ?: ScanCode(0, 0, l.code, if (Bars.valid(l.code)) 32 else 256).let { c -> if (c.shop) l.code else CodeStore.title(c, bn) }, CodeStore.pricesOf(l.code).lastOrNull()?.price, l.count) }
    val total = lines.fold(java.math.BigDecimal.ZERO) { a, l -> a + (l.price ?: java.math.BigDecimal.ZERO) * l.count.toBigDecimal() }
    val money = s.job != 2
    fun next() { openScanner(context) { raw, f -> CodeStore.add(context, raw, f); CodeStore.addMany(context, raw); next() } }
    KPage(t("Many at once", "একটানা স্ক্যান"), onBack, more = if (demo) emptyList() else listOf(HeaderAction(t("Empty the list", "তালিকা খালি করুন"), Ki.bin) { clear = true })) {
        Gap(8.0)
        KTwo(
            a = { m -> KDrop(t("Job", "কাজ"), listOf(Opt(t("Count goods", "মাল গোনা"), t("Number and value", "সংখ্যা আর দাম"), Ki.list), Opt(t("Add up a basket", "দাম যোগ"), t("What the basket costs", "ঝুড়ির মোট দাম"), Ki.cart), Opt(t("Only a list", "শুধু তালিকা"), t("Attendance, tickets, parcels", "হাজিরা, টিকিট, পার্সেল"), Ki.check)), s.job, m, Ki.list) { CodeStore.settings(context, s.copy(job = it)) } },
            b = { m -> KDrop(t("Same code again", "একই কোড এলে"), listOf(Opt(t("Counts up", "সংখ্যা বাড়বে"), icon = Ki.plus), Opt(t("Left out", "বাদ যাবে"), icon = Ki.close), Opt(t("New line", "নতুন লাইন"), icon = Ki.list)), s.again, m, Ki.plus) { CodeStore.settings(context, s.copy(again = it)) } },
        )
        KCard(h = 8.0, v = 13.0) {
            Row(Modifier.fillMaxWidth().faint(demo)) {
                @Composable
                fun cell(name: String, value: String, ink: Color = Kc.ink) { Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Tx(name, 12.0, color = Kc.muted, line = 17.0, lines = 1); Tx(value, 15.5, 600, ink, line = 22.0, lines = 1) } }
                cell(t("Kinds", "পদ"), dg(lines.map { if (demo) it.name else it.code }.distinct().size, bn))
                cell(t("Number", "মোট সংখ্যা"), dg(lines.sumOf { it.count }, bn))
                if (money) cell(t("Value", "মোট দাম"), money(total, bn), Kc.blue)
            }
        }
        if (demo) Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { DemoTag(); Tx(t("Scan the first one, your list begins here", "প্রথমটা স্ক্যান করলেই আপনার তালিকা শুরু"), 12.5, color = Kc.muted, lines = 1) }
        KCard(modifier = Modifier.faint(demo), h = 14.0, v = 3.0) {
            lines.forEachIndexed { i, l ->
                val sub = when {
                    !money -> if (l.name == l.code) CodeReader.name(if (Bars.valid(l.code)) 32 else 256) else l.code
                    l.price == null -> t("Tap to write its name and price", "নাম ও দাম লিখতে চাপুন")
                    else -> money(l.price, bn) + (if (bn) " টাকা × " else " Tk × ") + dg(l.count, bn) + " = " + money(l.price * l.count.toBigDecimal(), bn)
                }
                KRow(l.name, sub, line = i > 0, pad = 10.0, onClick = { if (!demo) edit = l.code }) { KStep(dg(l.count, bn), { if (!demo) CodeStore.countMany(context, l.id, l.count - 1) }, { if (!demo) CodeStore.countMany(context, l.id, l.count + 1) }) }
            }
        }
        KBtn(if (demo) t("Scan the first", "প্রথমটা স্ক্যান") else t("Scan the next", "পরেরটা স্ক্যান"), Modifier.fillMaxWidth().padding(bottom = 12.dp), Qi.scan, height = 52, size = 16.0) { next() }
        KTwo(
            a = { m -> KDrop(t("Kind of file", "ফাইলের ধরন"), listOf(Opt("Excel", t("Can be added up", "যোগ-বিয়োগ করা যায়"), Ki.note), Opt("PDF", t("For printing", "প্রিন্টের জন্য"), Ki.print), Opt("CSV", t("For other programs", "অন্য প্রোগ্রামে নিতে"), Ki.list)), s.file, m, Ki.note) { CodeStore.settings(context, s.copy(file = it)) } },
            b = { m ->
                KBtn(t("Send", "পাঠান"), m, Ki.share, white = true, height = 58) {
                    if (demo) islamToast(context, t("Scan something first.", "আগে কিছু স্ক্যান করুন।"))
                    else {
                        val plain = s.file != 1
                        fun n(v: java.math.BigDecimal?) = if (v == null) "" else if (plain) v.stripTrailingZeros().toPlainString() else money(v, bn)
                        val rows = lines.map { l -> listOf(if (l.name == l.code) "" else l.name, l.code) + if (money) listOf(if (plain) l.count.toString() else dg(l.count, bn), n(l.price), n(l.price?.times(l.count.toBigDecimal()))) else listOf(if (plain) l.count.toString() else dg(l.count, bn)) } + if (money) listOf(listOf(t("Total", "মোট"), "", if (plain) lines.sumOf { it.count }.toString() else dg(lines.sumOf { it.count }, bn), "", n(total))) else emptyList()
                        CodeDo.shareTable(context, t("Scanned list", "স্ক্যান করা তালিকা") + " · " + CalText.dateOnly(LocalDate.now(), bn), listOf(t("Name", "নাম"), t("Code", "কোড"), t("Number", "সংখ্যা")) + if (money) listOf(t("Price", "দাম"), t("Value", "মোট")) else emptyList(), rows, listOf(com.lantechbd.onemate.data.ExportFormat.XLSX, com.lantechbd.onemate.data.ExportFormat.PDF, com.lantechbd.onemate.data.ExportFormat.CSV)[s.file.coerceIn(0, 2)], "OneMate-list")
                    }
                }
            },
        )
        KCard(h = 15.0, v = 12.0) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(11.dp)) { SvgIcon(Ki.clock, 19.dp, Kc.blue, 1.9f); Tx(t("After each one the scanner opens again by itself. Go back to stop.", "একটা পড়া হলে স্ক্যানার নিজেই আবার খুলবে, বারবার চাপতে হবে না"), 13.0, line = 19.0, modifier = Modifier.weight(1f)) }
        }
    }
    if (edit.isNotEmpty()) GoodsAsk(edit) { edit = "" }
    if (clear) KAsk(t("Empty the list?", "তালিকা খালি করবেন?"), t("The names and prices of the goods stay.", "পণ্যের নাম আর দাম থেকে যাবে।"), t("Empty", "খালি করুন"), true, { clear = false }) { val old = CodeStore.many; CodeStore.clearMany(context); Undo.say(t("The list is empty", "তালিকা খালি হয়েছে")) { CodeStore.bringMany(context, old) } }
}

/** Name and price of one thing. */
@Composable
internal fun GoodsAsk(code: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(CodeStore.goods[code].orEmpty()) }
    var price by remember { mutableStateOf("") }
    val last = CodeStore.pricesOf(code).lastOrNull()
    CalDialog(onClose) {
        Tx(t("Name and price", "নাম ও দাম"), 17.0, 600)
        Tx(code, 12.5, color = Kc.muted, lines = 1)
        KField(t("Name", "নাম"), name, t("Soybean oil 2 L", "সয়াবিন তেল ২ লিটার"), Modifier.fillMaxWidth()) { name = it }
        KField(t("Price of one", "একটার দাম"), price, last?.price?.stripTrailingZeros()?.toPlainString() ?: "380", Modifier.fillMaxWidth(), KeyboardType.Decimal, unit = t("Tk", "টাকা"), tag = last == null) { price = it }
        KTwo(gap = 0.0, a = { KBtn(t("Cancel", "বাতিল"), it, white = true, height = 44, size = 14.5, onClick = onClose) }, b = {
            KBtn(t("Save", "সেভ"), it, height = 44, size = 14.5) {
                if (name.isNotBlank()) CodeStore.nameGoods(context, code, name)
                en(price).toBigDecimalOrNull()?.takeIf { v -> v.signum() > 0 }?.let { v -> CodeStore.addPrice(context, code, "", v, LocalDate.now()) }
                onClose()
            }
        })
    }
}

// ---- settings (M7) ----

@Composable
internal fun SettingsPage(gate: PinGate, onBack: () -> Unit) {
    val context = LocalContext.current
    val s = CodeStore.set
    var clear by remember { mutableStateOf(false) }
    var save by remember { mutableStateOf(false) }
    fun put(v: com.lantechbd.onemate.data.CodeSet) = CodeStore.settings(context, v)
    KPage(t("Scan settings", "স্ক্যানের সেটিংস"), onBack) {
        KHead(t("WHAT HAPPENS WITH", "কী পেলে কী হবে"), top = 10.0)
        val first = t("Show first", "আগে দেখান")
        KTwo(a = { m -> KDrop(t("A link", "লিংক পেলে"), listOf(Opt(first, t("Checked before it opens", "যাচাই করে তারপর খোলা"), Ki.eye), Opt(t("Open at once", "সরাসরি খুলুন"), icon = Qi.link)), s.link, m, Qi.link) { put(s.copy(link = it)) } },
            b = { m -> KDrop(t("A Wi-Fi", "ওয়াইফাই পেলে"), listOf(Opt(first, icon = Ki.eye), Opt(t("Join at once", "সরাসরি যুক্ত হোন"), icon = Qi.wifi)), s.wifi, m, Qi.wifi) { put(s.copy(wifi = it)) } })
        KTwo(a = { m -> KDrop(t("A product", "পণ্য পেলে"), listOf(Opt(t("Price book", "দামের খাতা"), t("Name and prices", "নাম ও আগের দাম"), Qi.bars), Opt(t("Search at once", "সরাসরি খুঁজুন"), CODE_SITES[s.site.coerceIn(0, CODE_SITES.size - 1)].first, Ki.web)), s.goods, m, Qi.bars) { put(s.copy(goods = it)) } },
            b = { m -> KDrop(t("A phone number", "ফোন নম্বর পেলে"), listOf(Opt(t("Call page", "কল পেজ"), t("The number is filled in", "নম্বর বসানো থাকবে"), Ki.phone), Opt(first, icon = Ki.eye)), s.phone, m, Ki.phone) { put(s.copy(phone = it)) } })
        KHead(t("SCAN", "স্ক্যান"))
        KTwo(a = { m -> KDrop(t("Sound when read", "পড়া হলে শব্দ"), listOf(Opt(t("Short beep", "ছোট বিপ"), icon = Ki.sound), Opt(t("Two beeps", "দুইবার বিপ"), icon = Ki.sound), Opt(t("None", "শব্দ নেই"), icon = Ki.close)), s.sound, m, Ki.sound) { val n = s.copy(sound = it); put(n); CodeReader.said(context, n.copy(shake = false)) } },
            b = { m -> KDrop(t("Search with", "খোঁজার সাইট"), CODE_SITES.map { Opt(it.first) }, s.site, m, Ki.web) { put(s.copy(site = it)) } })
        KCard(h = 15.0, v = 3.0) {
            KSwitchRow(t("Zoom by itself on far codes", "দূরের কোডে নিজে জুম"), t("Small or far codes are read too", "ছোট বা দূরের QR-ও পড়া যাবে"), s.zoom, line = false) { put(s.copy(zoom = it)) }
            KSwitchRow(t("Vibrate when read", "পড়া হলে কাঁপবে"), "", s.shake) { put(s.copy(shake = it)) }
            KSwitchRow(t("Copy the text by itself", "লেখা নিজে কপি হবে"), "", s.copy) { put(s.copy(copy = it)) }
        }
        KHead(t("LIST AND PRIVACY", "তালিকা ও গোপনীয়তা"))
        val months = listOf(1, 6, 12, 0)
        KTwo(a = { m -> KDrop(t("Keep the list", "তালিকা রাখুন"), listOf(Opt(t("1 month", "১ মাস")), Opt(t("6 months", "৬ মাস")), Opt(t("1 year", "১ বছর")), Opt(t("Always", "সবসময়"))), months.indexOf(s.keep).coerceAtLeast(0), m, Ki.clock) { put(s.copy(keep = months[it])) } },
            b = { m -> KDrop(t("Lock the list", "তালিকায় তালা"), listOf(Opt(t("None", "নেই"), icon = Ki.close), Opt(t("Lock of the phone", "ফোনের লক"), t("Finger, face or PIN", "আঙুল, মুখ বা পিন"), Ki.lock)), if (s.lock) 1 else 0, m, Ki.lock) { i -> if ((i == 1) != s.lock) gate.require(hard = false, say = t("Unlock to change this", "বদলাতে আনলক করুন")) { put(CodeStore.set.copy(lock = i == 1)) } } })
        KCard(h = 14.0, v = 3.0) {
            KRow(t("Save the whole list", "পুরো তালিকা নামান"), t("Excel, CSV or PDF", "Excel (CSV) বা PDF"), Ki.note, Kc.green, line = false, onClick = { if (CodeStore.scans.isEmpty()) islamToast(context, t("The list is empty.", "তালিকা খালি।")) else save = true })
            KRow(t("Delete the whole list", "পুরো তালিকা মুছুন"), t("Favourites stay", "পছন্দেরগুলো থেকে যাবে"), Ki.bin, Kc.red, onClick = { clear = true })
        }
    }
    if (clear) KAsk(t("Delete the whole list?", "পুরো তালিকা মুছবেন?"), t("The favourites and your prices stay.", "পছন্দের কোড আর দামের খাতা থেকে যাবে।"), t("Delete", "মুছুন"), true, { clear = false }) { val gone = CodeStore.clear(context); if (gone.isNotEmpty()) Undo.say(if (calBn) "${dg(gone.size, true)}টি কোড মুছে গেছে" else "${gone.size} codes were deleted") { CodeStore.bring(context, gone) } }
    if (save) CalDialog({ save = false }) {
        Tx(t("Save the whole list", "পুরো তালিকা নামান"), 17.0, 600)
        Column(Modifier.fillMaxWidth()) {
            KRow("Excel", t("Opens in Excel and Google Sheets", "Excel আর Google Sheets-এ খোলে"), Ki.note, Kc.green, line = false, onClick = { save = false; CodeDo.shareScans(context, CodeStore.scans, com.lantechbd.onemate.data.ExportFormat.XLSX) })
            KRow("CSV", t("Plain list for other programs", "অন্য প্রোগ্রামের জন্য সাদা তালিকা"), Ki.list, Kc.blue, onClick = { save = false; CodeDo.shareScans(context, CodeStore.scans, com.lantechbd.onemate.data.ExportFormat.CSV) })
            KRow("PDF", t("For printing", "প্রিন্টের জন্য"), Ki.print, Kc.ink, onClick = { save = false; CodeDo.shareScans(context, CodeStore.scans, com.lantechbd.onemate.data.ExportFormat.PDF) })
        }
    }
}

// ---- "QR and barcode" of the Scan page (L4) ----

/** The last code large on top, and the earlier ones with what is in them. */
@Composable
internal fun CodeBoard(onOpen: (Long) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    remember { CodeStore.ensure(context, UiSettings.qrStyle); 0 }
    val bn = calBn
    var clear by remember { mutableStateOf(false) }
    val gate = rememberPinGate()
    var seen by remember { mutableStateOf(!CodeStore.set.lock) }
    LaunchedEffect(Unit) { if (!seen) gate.require(hard = false, say = t("Unlock to see the list", "তালিকা দেখতে আনলক করুন")) { seen = true } }
    fun got(raw: String, f: Int) { CodeStore.add(context, raw, f); if (CodeStore.set.copy) ExportKit.copyText(context, raw); seen = true }
    val photo = rememberCodePhoto { l -> l.reversed().forEach { got(it.first, it.second) } }
    val all = CodeStore.scans
    val demo = all.isEmpty() || !seen
    val c = if (demo) ScanCode(-1, 0, "https://example.com/menu") else all[0]
    KPage(t("QR and barcode", "QR ও বারকোড"), onBack) {
        Gap(6.0)
        val r = c.read
        val f = codeFace(r.kind)
        KCard(h = 15.0, v = 15.0) {
            Row(Modifier.fillMaxWidth().faint(demo), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                CodePicture(c, 104)
                Column(Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { KTag(f.name, f.ink(), f.fill()); if (demo) DemoTag() }
                    Tx(CodeStore.title(c, bn), 18.0, 600, line = 26.0, lines = 1, modifier = Modifier.padding(top = 7.dp))
                    Tx(if (r.kind == CodeKind.LINK) r["url"] else if (r.kind == CodeKind.PRODUCT || r.kind == CodeKind.BOOK) c.raw else CodeDo.whenRead(c.at, bn), 12.5, color = Kc.muted, line = 18.0, lines = 2)
                }
            }
            Column(Modifier.fillMaxWidth().padding(vertical = 14.dp).clip(RoundedCornerShape(13.dp)).background(Kc.pale).padding(horizontal = 13.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                @Composable
                fun say(good: Boolean, text: String) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) { SvgIcon(if (good) Ki.shield else Ki.warn, 18.dp, if (good) Kc.green else Kc.amber, 2f); Tx(text, 13.5, line = 20.0, modifier = Modifier.weight(1f)) } }
                when (r.kind) {
                    CodeKind.LINK -> {
                        val k = com.lantechbd.onemate.engine.LinkCheck(r["url"])
                        say(k.https, if (k.https) t("The connection is encrypted (https)", "সংযোগ এনক্রিপ্ট করা (https)") else t("The connection is not encrypted", "সংযোগ এনক্রিপ্ট করা নয়"))
                        say(false, t("If you do not know the name, give no password or money details", "নামটি চেনা না হলে পাসওয়ার্ড বা টাকার তথ্য দেবেন না"))
                    }
                    CodeKind.WIFI -> say(true, t("The password does not have to be typed", "পাসওয়ার্ড টাইপ করতে হবে না"))
                    CodeKind.PRODUCT, CodeKind.BOOK -> say(Bars.valid(c.raw), if (Bars.valid(c.raw)) t("The number is right", "নম্বর ঠিক আছে") else t("The last digit does not fit", "শেষ সংখ্যা মেলে না"))
                    CodeKind.MONEY -> say(false, t("Look twice at the name before you pay", "টাকা দেওয়ার আগে নামটা দুবার দেখুন"))
                    else -> say(true, t("Nothing opens by itself", "নিজে থেকে কিছু খুলবে না"))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                KBtn(f.word, Modifier.weight(1.3f), height = 46) { if (!demo) CodeDo.act(context, c) }
                KBtn(t("Copy", "কপি"), Modifier.weight(1f), Ki.copy, white = true, height = 46, size = 14.0) { if (!demo) CodeDo.copy(context, c.raw) }
                KBtn(t("Share", "শেয়ার"), Modifier.weight(1f), Ki.share, white = true, height = 46, size = 14.0) { if (!demo) shareText(context, c.raw) }
            }
        }
        KTwo(a = { KBtn(if (demo) t("Scan", "স্ক্যান করুন") else t("Scan again", "আবার স্ক্যান"), it, Qi.qr) { openScanner(context) { raw, k -> got(raw, k) } } }, b = { KBtn(t("From photo", "ছবি থেকে"), it, Ki.photo, white = true, onClick = photo) })
        val rest = if (demo) demoBoard(bn) else all.drop(1).take(12)
        if (rest.isNotEmpty()) {
            KHead(t("EARLIER", "আগের স্ক্যান"), if (demo) "" else t("Delete", "মুছুন"), Kc.red, onRight = { clear = true }, extra = if (demo) ({ DemoTag() }) else null)
            KCard(modifier = Modifier.faint(demo), h = 14.0, v = 3.0) {
                rest.forEachIndexed { i, x ->
                    val xf = codeFace(x.read.kind)
                    val (a, b) = boardWords(x, bn)
                    KRow(a, b, lead = { KIconBox(xf.icon, xf.ink(), xf.fill()) }, line = i > 0, pad = 9.0, onClick = { if (!demo) onOpen(x.id) }, right = { KPill(xf.word) { if (!demo) { if (x.read.kind == CodeKind.MONEY) onOpen(x.id) else CodeDo.act(context, x) } } })
                }
            }
        }
        KCard(h = 14.0, v = 12.0) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(11.dp)) { SvgIcon(Ki.shield, 20.dp, Kc.blue, 1.9f); Tx(t("A code for paying is scanned with the app of your bank or mobile bank.", "টাকা দেওয়ার QR হলে সরাসরি আপনার ব্যাংক বা মোবাইল ব্যাংকিং অ্যাপ দিয়ে স্ক্যান করুন।"), 13.0, line = 19.0, modifier = Modifier.weight(1f)) } }
    }
    PinGateDialogs(gate)
    if (clear) KAsk(t("Delete the earlier codes?", "আগের কোডগুলো মুছবেন?"), t("The favourites stay.", "পছন্দেরগুলো থেকে যাবে।"), t("Delete", "মুছুন"), true, { clear = false }) { val gone = CodeStore.clear(context); if (gone.isNotEmpty()) Undo.say(if (calBn) "${dg(gone.size, true)}টি কোড মুছে গেছে" else "${gone.size} codes were deleted") { CodeStore.bring(context, gone) } }
}

private fun demoBoard(bn: Boolean): List<ScanCode> = demoCodes(bn).filter { it.read.kind != CodeKind.LINK } + listOf(ScanCode(-4, 0, "tel:01700-000000"), ScanCode(-5, 0, "8901234567890", 32), ScanCode(-6, 0, "BEGIN:VEVENT\nSUMMARY:${if (bn) "বিয়ের দাওয়াত" else "Wedding"}\nDTSTART:${LocalDate.now().plusDays(7).toString().replace("-", "")}T200000\nEND:VEVENT"))

/** The name of a code and, under it, what it holds. */
private fun boardWords(c: ScanCode, bn: Boolean): Pair<String, String> {
    val r = c.read
    val name = CodeStore.title(c, bn)
    return when (r.kind) {
        CodeKind.WIFI -> name to t("No typing of the password", "পাসওয়ার্ড টাইপ করতে হবে না")
        CodeKind.CONTACT -> name to listOfNotNull(if (r["name"].isNotEmpty()) t("name", "নাম") else null, if (r["phone"].isNotEmpty()) t("phone", "ফোন") else null, if (r["email"].isNotEmpty()) t("email", "ইমেইল") else null, if (r["address"].isNotEmpty()) t("address", "ঠিকানা") else null).joinToString(", ").replaceFirstChar { it.uppercase() }
        CodeKind.PHONE, CodeKind.SMS -> (c.name.ifEmpty { codeFace(r.kind).name }) to r["phone"]
        CodeKind.PRODUCT, CodeKind.BOOK -> (c.name.ifEmpty { CodeStore.goods[c.raw] ?: codeFace(r.kind).name }) to c.raw
        CodeKind.EVENT -> name to (CodeDo.eventAt(r["start"])?.let { (d, m) -> CalText.dayName(d.dayOfWeek.value, bn) + ", " + dg(d.dayOfMonth, bn) + " " + CalText.month(d.monthValue, bn) + if (m >= 0) ", " + islamTime(m, bn) else "" } ?: codeFace(r.kind).name)
        CodeKind.LINK -> name to r["url"]
        CodeKind.EMAIL -> name to r["subject"].ifEmpty { codeFace(r.kind).name }
        else -> name to codeFace(r.kind).name
    }
}

/** The code itself on a white tile. */
@Composable
internal fun CodePicture(c: ScanCode, side: Int) {
    val art = remember(c.raw) { CodeDo.art(c) } ?: return
    Box(Modifier.kBox(14, Color.White).padding(if (side > 95) 9.dp else 8.dp), contentAlignment = Alignment.Center) {
        if (art.w / art.h < 1.2) ArtView(art, Modifier.size(side.dp)) else Box(Modifier.size(side.dp), contentAlignment = Alignment.Center) { ArtView(art, Modifier.size(width = side.dp, height = (side * art.h / art.w).dp)) }
    }
}
