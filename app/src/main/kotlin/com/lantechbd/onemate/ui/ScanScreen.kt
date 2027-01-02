package com.lantechbd.onemate.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.CodeStore
import com.lantechbd.onemate.data.ScanItem
import com.lantechbd.onemate.data.ScanPage
import com.lantechbd.onemate.data.ScanStore
import com.lantechbd.onemate.data.TextRead
import com.lantechbd.onemate.engine.CodeKind
import com.lantechbd.onemate.engine.NoteText
import com.lantechbd.onemate.engine.PageClean
import com.lantechbd.onemate.engine.ReceiptRead
import com.lantechbd.onemate.engine.ScanMath
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples L1, L8, L9): the page "Scan": papers, sums, codes, text, receipts and copies of ID cards, and all that was scanned.
// ---------------------------------------------------------------------------------------------

/** One of the six jobs of the page. */
internal class ScanJob(val kind: Int, val en: String, val bn: String, val icon: List<String>, val ink: () -> Color, val fill: () -> Color) { val name: String get() = t(en, bn) }
internal object Si {
    val receipt = listOf("M6 3h12v18l-2-1.5-2 1.5-2-1.5-2 1.5-2-1.5L6 21z", "M9 8h6M9 12h6M9 16h3")
    val turn = listOf("M19 12a7 7 0 1 1-2-5l2 2", "M19 4v5h-5")
    val grip = listOf("M9 7h.01M15 7h.01M9 12h.01M15 12h.01M9 17h.01M15 17h.01")
    val cash = listOf("M4 7h16v13H4zM4 7l12-4v4", "M16 13h4", "M8 13h4M10 11v4")
    val crop = listOf("M7 3v14h14", "M3 7h14v14")
    val sun = listOf("M16 12a4 4 0 1 1-8 0a4 4 0 1 1 8 0", "M12 2.5v2.5M12 19v2.5M2.5 12H5M19 12h2.5M5.2 5.2l1.8 1.8M17 17l1.8 1.8M5.2 18.8L7 17M17 7l1.8-1.8")
}
internal val SCAN_JOBS: List<ScanJob> = listOf(
    ScanJob(ScanStore.PAPER, "Paper", "কাগজ", Ki.note, { Kc.blue }, { Kc.blueBg }), ScanJob(ScanStore.SUM, "Math", "অঙ্ক", Qi.calc, { Kc.amber }, { Kc.amberBg }), ScanJob(ScanStore.CODE, "QR", "QR", Qi.qr, { Kc.violet }, { Kc.violetBg }),
    ScanJob(ScanStore.TEXT, "Text", "লেখা", Ki.text, { Kc.blue }, { Kc.blueBg }), ScanJob(ScanStore.RECEIPT, "Receipt", "রসিদ", Si.receipt, { Kc.green }, { Kc.greenBg }), ScanJob(ScanStore.CARD, "ID card", "আইডি", Qi.card, { Kc.violet }, { Kc.violetBg }),
)

/**
 * The page "Scan". [start] is the job to begin with (-1 = the last one). [onUse] takes a sum into the calculator, [onCash] opens a new
 * expense with an amount, a name, a day, a category and a picture, [onMake] the page that makes codes.
 */
@Composable
internal fun ScanScreen(start: Int = -1, onUse: (String) -> Unit, onCash: ((ScanCash) -> Unit)?, onMake: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    // v0.1.455: a shortcut can open one kind of scan ("kind3"), the list of all scans or the page for writing by hand
    val asked = remember { ToolPick.take().orEmpty() }
    remember {
        ScanStore.ensure(context); CodeStore.ensure(context, UiSettings.qrStyle)
        if (start >= 0) ScanStore.choose(context, start)
        else if (asked.startsWith("kind")) asked.removePrefix("kind").toIntOrNull()?.takeIf { k -> SCAN_JOBS.any { it.kind == k } }?.let { ScanStore.choose(context, it) }
        0
    }
    // These pages have no result picture; an older one from another tool is cleared
    ReportResult(null)
    val nav = rememberKNav(if (asked == "all" || (asked == "hand" && Features.draw)) asked else "main")
    PagePart(if (nav.at == "main") "kind${ScanStore.mode}" else nav.at)
    val gate = rememberPinGate()
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(0L) }
    var code by remember { mutableStateOf(0L) }
    var busy by remember { mutableStateOf("") }
    // v0.1.455: the line that was held on the first page; the list of all scans opens with it chosen
    var held by remember { mutableStateOf("") }
    fun show(i: ScanItem) { open = i.id; nav.go("item") }
    fun openItem(i: ScanItem) { if (i.locked) gate.require(hard = false, say = t("Unlock to open the scan", "স্ক্যান খুলতে আনলক করুন")) { show(i) } else show(i) }

    /** New pages: for a new scan, or at the end of the one that is open. */
    fun papers(l: List<Bitmap>, kind: Int = ScanStore.PAPER, to: Long = 0L) {
        if (l.isEmpty()) return
        busy = t("Saving the pages", "পাতা রাখা হচ্ছে")
        scope.launch {
            val pages = withContext(Dispatchers.IO) { l.map { ScanPage(ScanStore.keepPicture(context, it)) } }
            busy = ""
            val old = ScanStore.item(to)
            if (old != null) ScanStore.put(context, old.copy(pages = if (old.kind == ScanStore.CARD && pages.size + old.pages.size > 2) (if (pages.size >= 2) pages.take(2) else old.pages.take(1) + pages) else old.pages + pages))
            else {
                val now = System.currentTimeMillis()
                val i = ScanItem(ScanStore.newId(), now, kind, pages = pages, colour = if (kind == ScanStore.CARD) PageClean.ORIGINAL else PageClean.BRIGHT, locked = kind == ScanStore.CARD, info = if (kind == ScanStore.CARD) mapOf("for" to "0") else emptyMap())
                ScanStore.put(context, i)
                show(i)
            }
        }
    }

    /** Reads a photo for sums, text or a receipt; [to] is the scan that gets the new reading. */
    fun read(b: Bitmap, kind: Int, to: Long = 0L) {
        busy = t("Reading", "পড়া হচ্ছে")
        scope.launch {
            val lang = when (kind) { ScanStore.SUM -> TextRead.ENGLISH; ScanStore.RECEIPT -> TextRead.BOTH; else -> ScanStore.lang }
            val lines = TextRead.lines(context, b, lang)
            val flow = lines?.let { if (kind == ScanStore.TEXT) TextRead.flow(it) else null }
            val text = flow?.text ?: lines?.joinToString("\n") { it.text }.orEmpty()
            val sums = if (kind == ScanStore.SUM) ScanMath.sums(text) else emptyList()
            busy = ""
            if (lines == null) { islamToast(context, t("The reader is not ready on this phone yet. Keep the internet on and try again in a minute.", "লেখা পড়ার অংশটা এখনো নামেনি। ইন্টারনেট চালু রেখে এক মিনিট পরে আবার চেষ্টা করুন।")); return@launch }
            if (text.isBlank() || (kind == ScanStore.SUM && sums.isEmpty() && to == 0L)) {
                islamToast(context, if (kind == ScanStore.SUM) t("No sum was found. Go closer, with good light.", "কোনো অঙ্ক পাওয়া যায়নি। আরও কাছে গিয়ে ভালো আলোয় তুলুন।") else t("Nothing could be read. Go closer, with good light.", "কিছু পড়া যায়নি। আরও কাছে গিয়ে ভালো আলোয় তুলুন।"))
                return@launch
            }
            val page = withContext(Dispatchers.IO) { ScanPage(ScanStore.keepPicture(context, b)) }
            val info = HashMap<String, String>()
            when (kind) {
                ScanStore.SUM -> info["boxes"] = lines.filter { ScanMath.sum(it.text) != null }.joinToString(";") { l -> val x = l.box; "${x[0] * 1000 / b.width},${x[1] * 1000 / b.height},${x[2] * 1000 / b.width},${x[3] * 1000 / b.height}" }
                ScanStore.TEXT -> info["doubts"] = flow?.doubts?.joinToString(" ") { "${it.first}-${it.last}" }.orEmpty()
                ScanStore.RECEIPT -> {
                    val r = ReceiptRead.read(text, LocalDate.now())
                    info["shop"] = r.shop.lowercase().split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                    info["day"] = (r.day ?: LocalDate.now()).toEpochDay().toString()
                    info["total"] = r.total?.toPlainString().orEmpty()
                    info["other"] = r.other.toPlainString()
                    info["items"] = r.items.joinToString("\n") { com.lantechbd.onemate.engine.SavedRow.row(it.first, it.second.toPlainString()) }
                    lines.lastOrNull { l -> l.text.lowercase().let { "total" in it || "মোট" in it } && "sub" !in l.text.lowercase() }?.let { l -> info["mark"] = "${l.box[1] * 1000 / b.height},${l.box[3] * 1000 / b.height}" }
                }
            }
            val old = ScanStore.item(to)
            val i = old?.copy(at = System.currentTimeMillis(), text = text, pages = listOf(page), info = info) ?: ScanItem(ScanStore.newId(), System.currentTimeMillis(), kind, text = text, pages = listOf(page), colour = PageClean.ORIGINAL, info = info)
            val gone = old?.pages.orEmpty()
            ScanStore.put(context, i)
            gone.forEach { ScanStore.dropPicture(context, it.file) }
            if (old == null) show(i)
        }
    }

    // The scan that the next picture belongs to, 0 for a new one
    var target by remember { mutableStateOf(0L) }
    var kind by remember { mutableStateOf(0) }
    val photo = rememberPhotoPick("scan", 2600) { b -> if (kind == ScanStore.PAPER || kind == ScanStore.CARD) papers(listOf(b), kind, target) else read(b, kind, target) }
    val paper = rememberPaperScan({ kind = it; photo.camera() }) { l, k -> papers(l, k, target) }
    val many = rememberManyPhotos { papers(it, kind, target) }
    val codePhoto = rememberCodePhoto { l -> l.reversed().forEach { CodeStore.add(context, it.first, it.second) }; if (nav.at != "code") nav.go("code") }
    /** [live] = with the camera, else from the gallery. */
    fun begin(k: Int, live: Boolean, to: Long = 0L) {
        target = to
        kind = k
        when (k) {
            ScanStore.CODE -> if (live) openScanner(context) { r, f -> CodeStore.add(context, r, f); if (nav.at != "code") nav.go("code") } else codePhoto()
            ScanStore.PAPER -> if (live) paper.start(20, k) else many(20)
            ScanStore.CARD -> if (live) paper.start(2, k) else many(2)
            else -> if (live) photo.camera() else photo.gallery()
        }
    }
    val item = ScanStore.item(open)
    when (nav.at) {
        "item" -> when (item?.kind) {
            null -> KPage(t("Scan", "স্ক্যান"), { nav.back() }) { KNote(t("This scan was deleted", "স্ক্যানটা মুছে ফেলা হয়েছে"), Ki.bin, Kc.muted, top = 40.0) }
            ScanStore.PAPER -> PaperPage(item, { live -> begin(ScanStore.PAPER, live, item.id) }, { b -> target = 0L; read(b, ScanStore.TEXT) }, { nav.back() })
            ScanStore.SUM -> SumPage(item, onUse, { begin(ScanStore.SUM, true, item.id) }, { b -> read(b, ScanStore.SUM, item.id) }, { nav.go("hand") }, { nav.back() })
            ScanStore.TEXT -> WordsPage(item, { begin(ScanStore.TEXT, true, item.id) }, { b -> read(b, ScanStore.TEXT, item.id) }, { nav.back() })
            ScanStore.RECEIPT -> ReceiptPage(item, onCash, { begin(ScanStore.RECEIPT, true, item.id) }, { nav.back() })
            else -> CardPage(item, { begin(ScanStore.CARD, true, item.id) }, { nav.back() })
        }
        "code" -> CodeBoard({ code = it; nav.go("result") }) { nav.back() }
        "result" -> CodePage(code, onMake) { nav.back() }
        "hand" -> HandPage(onUse) { nav.back() }
        "all" -> AllScans(held, { openItem(it) }, { code = it; nav.go("result") }, { nav.go("bin") }) { held = ""; nav.back() }
        "bin" -> ScanBinPage { nav.back() }
        else -> Hub(onBack, { begin(ScanStore.mode, it) }, { nav.go("all") }, { openItem(it) }, { code = it; nav.go("result") }, { nav.go("code") }, { nav.go("hand") }, { nav.go("bin") }, { held = it; nav.go("all") }, gate)
    }
    PinGateDialogs(gate)
    if (busy.isNotEmpty()) CalDialog({}) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) { Spinner(22); Tx(busy, 15.5, 600) } }
}

// ---- the first page (L1, L9) ----

@Composable
private fun Hub(onBack: () -> Unit, onBegin: (Boolean) -> Unit, onAll: () -> Unit, onItem: (ScanItem) -> Unit, onCode: (Long) -> Unit, onCodes: () -> Unit, onHand: () -> Unit, onBin: () -> Unit, onHold: (String) -> Unit, gate: PinGate) {
    val context = LocalContext.current
    val bn = calBn
    val mode = ScanStore.mode
    val extra = when (mode) { ScanStore.CODE -> listOf(HeaderAction(t("Earlier codes", "আগের কোড"), Qi.qr, onCodes)); ScanStore.SUM -> if (Features.draw) listOf(HeaderAction(t("Write by hand", "হাতে লিখুন"), Ki.edit, onHand)) else emptyList(); else -> emptyList() }
    KPage(t("Scan", "স্ক্যান"), onBack, help = toolHelp("scan"), onSearch = if (ScanStore.items.isEmpty() && CodeStore.scans.isEmpty()) null else onAll, more = extra + HeaderAction(t("Deleted scans", "মুছে ফেলা স্ক্যান"), Ki.bin, onBin)) {
        Gap(6.0)
        KCard(h = 6.0, v = 7.0) {
            Row(Modifier.fillMaxWidth()) {
                SCAN_JOBS.forEach { j ->
                    val on = j.kind == mode
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (on) Kc.blueBg else Color.Transparent).clickable { ScanStore.choose(context, j.kind) }.padding(top = 8.dp, bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        SvgIcon(j.icon, 22.dp, if (on) Kc.blueInk else Kc.soft, 1.8f)
                        Gap(3.0)
                        Tx(j.name, 12.0, if (on) 600 else 500, if (on) Kc.blueInk else Kc.soft, line = 16.0, lines = 1)
                    }
                }
            }
        }
        KCard(h = 12.0, v = 12.0) {
            when (mode) { ScanStore.PAPER -> DeskPicture(); ScanStore.SUM -> SumPicture(false); ScanStore.CODE -> CodeDesk(); ScanStore.TEXT -> NoticePicture(); ScanStore.RECEIPT -> ReceiptDesk(); else -> CardDesk() }
            Column(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 13.dp)) {
                val (title, text) = when (mode) {
                    ScanStore.PAPER -> t("Paper to PDF", "কাগজ থেকে PDF") to t("Finds the corners, takes off shadows and stains, and makes it straight. Many pages at once.", "কোণা নিজে ধরে, ছায়া ও দাগ মুছে সোজা করে দেয়। একসাথে অনেক পাতা।")
                    ScanStore.SUM -> t("Solve a written sum", "লেখা অঙ্কের সমাধান") to t("Finds every sum on the page, gives the answer with steps, and checks answers already written.", "পাতার সব অঙ্ক খুঁজে ধাপে ধাপে উত্তর দেয়, লেখা উত্তর ঠিক আছে কি না তাও মিলিয়ে দেখে।")
                    ScanStore.CODE -> t("QR and barcode", "QR ও বারকোড") to t("Checks a link before it opens, joins Wi-Fi, and keeps your price book of products.", "লিংক খোলার আগে যাচাই করে, ওয়াইফাইয়ে যুক্ত করে, পণ্যের দামের খাতা রাখে।")
                    ScanStore.TEXT -> t("Text from a photo", "ছবি থেকে লেখা") to t("Reads Bangla and English. Copy it, share it, keep it in Notes or listen to it.", "বাংলা ও ইংরেজি পড়ে দেয়। কপি, শেয়ার, নোটে রাখা বা পড়ে শোনানো যায়।")
                    ScanStore.RECEIPT -> t("A receipt into the Cashbook", "রসিদ থেকে ক্যাশবুক") to t("Reads the shop, the day, the goods and the total. One tap writes the expense.", "দোকান, তারিখ, জিনিস আর মোট নিজে পড়ে। এক চাপে খরচ লেখা যায়।")
                    else -> t("Copy of an ID card", "আইডি কার্ডের কপি") to t("Both sides on one A4 page in real size, with the purpose written over the copy.", "দুই পিঠ এক A4 পাতায়, আসল মাপে। কী কাজে দিচ্ছেন তা কপির ওপরে লেখা থাকে।")
                }
                Tx(title, 17.0, 600, line = 24.0)
                Tx(text, 13.0, color = Kc.muted, line = 19.0, modifier = Modifier.padding(top = 2.dp, bottom = 13.dp))
                if (mode == ScanStore.TEXT) { Box(Modifier.padding(bottom = 11.dp)) { KSegment(listOf("বাংলা", "English", t("Both", "দুটোই")), ScanStore.lang, inner = true) { ScanStore.speak(context, it) } } }
                KTwo(
                    gap = 0.0,
                    a = { KBtn(if (mode == ScanStore.PAPER) t("Start", "স্ক্যান শুরু") else if (mode == ScanStore.CODE) t("Scan", "স্ক্যান করুন") else t("Take a photo", "ছবি তুলুন"), it, if (mode == ScanStore.PAPER || mode == ScanStore.CODE) Qi.scan else Ki.camera, height = 48) { onBegin(true) } },
                    b = { KBtn(t("Gallery", "গ্যালারি"), it, Ki.photo, white = true, height = 48) { onBegin(false) } },
                )
            }
        }
        val all = allSeen()
        KHead(t("RECENT SCANS", "সাম্প্রতিক স্ক্যান"), if (all.isEmpty()) "" else if (bn) "সব ${dg(all.size, true)}টি" else "All ${all.size}", onRight = onAll, extra = if (all.isEmpty()) ({ DemoTag() }) else null)
        if (all.isEmpty()) DemoRows() else KCard(h = 14.0, v = 3.0) { all.take(4).forEachIndexed { i, s -> SeenRow(s, i > 0, true, gate, null, { s.item?.let(onItem) ?: s.code?.let { onCode(it.id) } }) { onHold(s.key) } } }
        KNote(t("Scans stay only on your phone", "সব স্ক্যান শুধু আপনার ফোনেই থাকে"), Ki.shield)
    }
}

/** What the list shows before the first scan. */
@Composable
private fun DemoRows() {
    KCard(modifier = Modifier.faint(true), h = 14.0, v = 3.0) {
        KRow(t("Admission papers", "ভর্তির কাগজ"), t("PDF · 3 pages", "PDF · ৩ পাতা"), lead = { PageThumb(null, 0, 0, 44.dp, 54.dp) }, line = false, pad = 9.0, onClick = {})
        KRow(t("Shop receipt", "বাজারের রসিদ"), t("1,035 Tk", "১,০৩৫ টাকা"), lead = { JobTile(ScanStore.RECEIPT) }, pad = 9.0, onClick = {})
        KRow("25 × 4 + 150 ÷ 3", t("Math · answer 150", "অঙ্ক · উত্তর ১৫০"), lead = { JobTile(ScanStore.SUM) }, pad = 9.0, onClick = {})
    }
}

@Composable
internal fun JobTile(kind: Int, lock: Boolean = false) {
    val j = SCAN_JOBS.first { it.kind == kind }
    Box(Modifier.size(width = 44.dp, height = 54.dp).clip(RoundedCornerShape(9.dp)).background(if (lock) Kc.violetBg else j.fill()), contentAlignment = Alignment.Center) { SvgIcon(if (lock) Ki.lock else j.icon, 24.dp, if (lock) Kc.violet else j.ink(), 1.8f) }
}

/** The name of a scan: its own one, or what it is about. */
internal fun scanTitle(i: ScanItem, bn: Boolean): String = i.name.ifEmpty {
    when (i.kind) {
        ScanStore.SUM -> ScanMath.sums(i.text).let { l -> (l.firstOrNull { it.written == null } ?: l.firstOrNull())?.text } ?: i.text.lines().firstOrNull().orEmpty()
        ScanStore.TEXT -> i.text.lines().firstOrNull { it.isNotBlank() }?.trim()?.take(40).orEmpty()
        ScanStore.RECEIPT -> i["shop"].ifEmpty { if (bn) "রসিদ" else "Receipt" }
        ScanStore.CARD -> if (bn) "আইডি কার্ডের কপি" else "Copy of an ID card"
        else -> if (bn) "কাগজ, ${CalText.dateBox(CodeDo.dayOf(i.at), true)}" else "Papers, ${CalText.dateBox(CodeDo.dayOf(i.at), false)}"
    }
}

/** The grey line under it; [day] adds when it was made. */
internal fun scanSub(context: Context, i: ScanItem, bn: Boolean, day: Boolean): String {
    val at = if (day) " · " + noteChanged(i.at, bn) else ""
    return when (i.kind) {
        ScanStore.PAPER -> "PDF · " + (if (bn) dg(i.pages.size, true) + " পাতা" else if (i.pages.size == 1) "1 page" else "${i.pages.size} pages") + at.ifEmpty { " · " + sizeText(ScanStore.bytes(context, i), bn) }
        ScanStore.SUM -> { val l = ScanMath.sums(i.text); val s = l.firstOrNull { it.written == null } ?: l.firstOrNull(); (if (bn) "অঙ্ক" else "Math") + if (s == null) at else (if (bn) " · উত্তর " else " · answer ") + dg(s.value.stripTrailingZeros().toPlainString(), bn) }
        ScanStore.TEXT -> (if (bn) "লেখা · ${dg(NoteText.words(i.text), true)} শব্দ" else "Text · ${NoteText.words(i.text)} words")
        ScanStore.RECEIPT -> { val v = i["total"].toBigDecimalOrNull(); (if (v == null) (if (bn) "রসিদ" else "Receipt") else money(v, bn) + if (bn) " টাকা" else " Tk") + if (i["cash"] == "1") (if (bn) " · ক্যাশবুকে আছে" else " · in Cashbook") else at }
        else -> if (i.locked) (if (bn) "তালা দেওয়া" else "Locked") else (if (bn) "এক পাতায় দুই পিঠ" else "Both sides on one page")
    }
}

/** 1.6 MB, 480 KB. */
internal fun sizeText(b: Long, bn: Boolean): String = if (b >= 1_000_000L) dg(BigDecimal(b / 1_000_000.0).setScale(if (b >= 10_000_000L) 0 else 1, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString(), bn) + " MB" else dg((b / 1000L).coerceAtLeast(1L).toInt(), bn) + " KB"

/**
 * One line of the lists. A tap opens it, the three dots hold what can be done with it, and a long press starts choosing several
 * (v0.1.455). [chosen] is null while nothing is being chosen.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SeenRow(s: Seen, line: Boolean, day: Boolean, gate: PinGate, chosen: Boolean?, onOpen: () -> Unit, onLong: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val i = s.item
    val c = s.code
    val lead: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (chosen != null) RoundTick(chosen)
            if (i == null) JobTile(ScanStore.CODE) else if (i.locked) JobTile(i.kind, true) else if (i.kind == ScanStore.PAPER) PageThumb(i.pages.firstOrNull(), i.colour, (i.id % 3).toInt(), 44.dp, 54.dp) else JobTile(i.kind)
        }
    }
    val sub = if (i != null) (if (i.locked && i.kind != ScanStore.CARD) t("Locked", "তালা দেওয়া") else scanSub(context, i, bn, day))
    else if (day) "QR · " + noteChanged(s.at, bn) else if (c?.read?.kind == CodeKind.PRODUCT) t("Barcode", "বারকোড") else "QR"
    Box(Modifier.fillMaxWidth().combinedClickable(onLongClick = onLong, onClick = onOpen)) {
        KRow(seenTitle(s, bn), sub, lead = lead, line = line, pad = 9.0, weight = 600, right = if (chosen != null) null else ({ SeenDots(s, gate) }))
    }
}

// ---- all scans (L8) ----

@Composable
private fun AllScans(held: String, onItem: (ScanItem) -> Unit, onCode: (Long) -> Unit, onBin: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var find by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(-1) }
    // v0.1.455 (sample E3): null while nothing is being chosen, else the keys of the chosen ones
    var picked by remember { mutableStateOf<Set<String>?>(if (held.isEmpty()) null else setOf(held)) }
    BackHandler(enabled = picked != null) { picked = null }
    var free by remember { mutableStateOf(false) }
    val gate = rememberPinGate()
    val all = allSeen()
    val q = find.trim()
    fun title(s: Seen) = s.item?.let { scanTitle(it, bn) } ?: CodeStore.title(s.code!!, bn)
    val list = all.filter { s -> (kind < 0 || s.kind == kind) && (q.isEmpty() || title(s).contains(q, true) || (s.item?.takeIf { !it.locked }?.text ?: s.code?.raw.orEmpty()).contains(q, true)) }.let { l ->
        when (ScanStore.sort) { 1 -> l.sortedBy { it.at }; 2 -> l.sortedBy { title(it).lowercase() }; 3 -> l.sortedByDescending { s -> s.item?.let { ScanStore.bytes(context, it) } ?: 0L }; else -> l }
    }
    val kinds = SCAN_JOBS.map { it.kind }.sortedBy { k -> listOf(0, 2, 4, 1, 3, 5).indexOf(k) }.filter { k -> all.any { it.kind == k } }
    fun open(s: Seen) { val p = picked; if (p != null) picked = if (s.key in p) p - s.key else p + s.key else s.item?.let(onItem) ?: s.code?.let { onCode(it.id) } }
    fun hold(s: Seen) { picked = (picked ?: emptySet()) + s.key }
    val chosen = picked?.let { p -> all.filter { it.key in p } }
    KPage(
        t("All scans", "সব স্ক্যান"), onBack, more = listOf(HeaderAction(t("Deleted scans", "মুছে ফেলা স্ক্যান"), Ki.bin, onBin)),
        header = chosen?.let { c -> { ChosenHead(c.size, c.size == list.size && list.all { it in c }, { picked = null }) { picked = if (c.size == list.size) emptySet() else list.mapTo(HashSet()) { it.key } } } },
        bottom = chosen?.let { c -> { ChosenBar(c, gate) { picked = null } } },
    ) {
        KSearch(find, t("Search by name or text", "নাম বা ভেতরের লেখা খুঁজুন")) { find = it }
        KChips(listOf(KChip(t("All ", "সব ") + dg(all.size, bn))) + kinds.map { k -> SCAN_JOBS.first { it.kind == k }.let { j -> KChip(j.name + " " + dg(all.count { it.kind == k }, bn), j.icon, j.ink()) } }, if (kind < 0) 0 else kinds.indexOf(kind) + 1) { kind = if (it == 0) -1 else kinds[it - 1] }
        val tools: @Composable () -> Unit = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                KIcon(if (ScanStore.grid) Ki.list else Ki.grid, Kc.muted, 17, 26, 2f) { ScanStore.look(context, grid = !ScanStore.grid) }
                KIcon(Ki.sort, Kc.blue, 18, 26, 2f) { val n = (ScanStore.sort + 1) % 4; ScanStore.look(context, sort = n); islamToast(context, listOf(t("Newest first", "নতুন আগে"), t("Oldest first", "পুরোনো আগে"), t("By name", "নামে"), t("Largest first", "বড় ফাইল আগে"))[n]) }
            }
        }
        if (list.isEmpty()) KNote(if (all.isEmpty()) t("Nothing has been scanned yet", "এখনো কিছু স্ক্যান করা হয়নি") else t("Nothing found", "কিছু পাওয়া যায়নি"), Ki.search, Kc.muted, top = 40.0)
        val groups = if (ScanStore.sort >= 2) listOf((if (ScanStore.sort == 2) t("BY NAME", "নামে সাজানো") else t("LARGEST FIRST", "বড় ফাইল আগে")) to list) else list.groupBy { dayWord(CodeDo.dayOf(it.at), bn) }.toList()
        groups.forEachIndexed { n, (day, l) ->
            if (l.isEmpty()) return@forEachIndexed
            KHead(day, extra = if (n == 0) tools else null)
            if (ScanStore.grid) KGrid(l.size, 2, 10.0) { i, m -> l[i].let { s -> SeenCard(s, m, gate, picked?.contains(s.key), { open(s) }) { hold(s) } } }
            else KCard(h = 14.0, v = 3.0) { l.forEachIndexed { i, s -> SeenRow(s, i > 0, false, gate, picked?.contains(s.key), { open(s) }) { hold(s) } } }
        }
        if (all.isNotEmpty()) KCard(h = 15.0, v = 12.0) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SvgIcon(Ki.folder, 21.dp, Kc.blue, 1.9f)
                val size = sizeText(ScanStore.used(context), bn)
                Tx(if (bn) "মোট $size জায়গা নিয়েছে" else "$size used in all", 13.5, 500, modifier = Modifier.weight(1f), lines = 1)
                Tx(t("Make room", "খালি করুন"), 13.5, 600, Kc.blue, Modifier.clip(RoundedCornerShape(6.dp)).clickable { free = true }, lines = 1)
            }
        }
    }
    PinGateDialogs(gate)
    if (free) MakeRoom { free = false }
}

/** A scan as a white card with its picture (the grid of L8). */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SeenCard(s: Seen, modifier: Modifier, gate: PinGate, chosen: Boolean?, onOpen: () -> Unit, onLong: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val i = s.item
    val j = SCAN_JOBS.first { it.kind == s.kind }
    Column(modifier.kBox(18).combinedClickable(onLongClick = onLong, onClick = onOpen).padding(10.dp)) {
        Box(Modifier.fillMaxWidth().height(108.dp).clip(RoundedCornerShape(12.dp)).background(if (i?.kind == ScanStore.PAPER && !i.locked) (if (WhiteLook.on) Color(0xFFEEF1F5) else Kc.field) else if (i?.locked == true) Kc.violetBg else j.fill()), contentAlignment = Alignment.Center) {
            if (i?.kind == ScanStore.PAPER && !i.locked) PageFace(rememberPage(i.pages.firstOrNull(), i.colour, 420), (i.id % 3).toInt(), Modifier.fillMaxWidth().height(108.dp).padding(8.dp)) else SvgIcon(if (i?.locked == true) Ki.lock else j.icon, 34.dp, if (i?.locked == true) Kc.violet else j.ink(), 1.7f)
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (chosen != null) RoundTick(chosen)
            Column(Modifier.weight(1f)) {
                Tx(seenTitle(s, bn), 13.5, 600, line = 19.0, lines = 1)
                Tx(i?.let { if (it.locked && it.kind != ScanStore.CARD) t("Locked", "তালা দেওয়া") else scanSub(context, it, bn, false) } ?: "QR", 11.5, color = Kc.muted, line = 16.0, lines = 1)
            }
            if (chosen == null) SeenDots(s, gate)
        }
    }
}

/** Old scans go away in one step; codes and prices stay. */
@Composable
private fun MakeRoom(onClose: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var ask by remember { mutableStateOf<Pair<String, List<ScanItem>>?>(null) }
    val now = System.currentTimeMillis()
    val day = 86_400_000L
    val groups = listOf(
        t("Older than 6 months", "৬ মাসের পুরোনো") to ScanStore.items.filter { now - it.at > 182 * day }, t("Older than 3 months", "৩ মাসের পুরোনো") to ScanStore.items.filter { now - it.at > 91 * day }, t("Older than 1 month", "১ মাসের পুরোনো") to ScanStore.items.filter { now - it.at > 30 * day },
        t("All scans with pictures", "ছবিসহ সব স্ক্যান") to ScanStore.items.filter { it.pages.isNotEmpty() },
        // v0.1.455: what waits in the bin takes room too
        t("Deleted scans", "মুছে ফেলা স্ক্যান") to ScanStore.bin.map { it.item },
    )
    val a = ask
    if (a != null) {
        KAsk(
            a.first + "?", if (bn) "${dg(a.second.size, true)}টি স্ক্যান চিরতরে মুছে যাবে, পরে ফেরানো যাবে না। মুছে ফেলা স্ক্যানের ঘরও খালি হবে।" else "${a.second.size} scans go away for good and cannot be brought back. The deleted scans are emptied too.",
            t("Delete", "মুছুন"), true, onClose,
        ) {
            ScanStore.remove(context, a.second.mapTo(HashSet()) { it.id })
            // To make room the pictures have to go now; locked ones that wait in the bin stay
            ScanStore.wipe(context, ScanStore.bin.filter { !it.item.locked }.mapTo(HashSet()) { it.item.id })
        }
        return
    }
    CalDialog(onClose) {
        Tx(t("Make room", "জায়গা খালি করুন"), 17.0, 600)
        Tx(t("Locked scans are not touched.", "তালা দেওয়া স্ক্যান থেকে যাবে।"), 13.0, color = Kc.muted, line = 18.0)
        Column(Modifier.fillMaxWidth()) {
            groups.map { (n, l) -> n to l.filter { !it.locked } }.forEachIndexed { i, (n, l) ->
                KRow(n, (if (bn) dg(l.size, true) + "টি" else "${l.size}") + " · " + sizeText(l.sumOf { ScanStore.bytes(context, it) }, bn), line = i > 0, onClick = { if (l.isEmpty()) islamToast(context, t("There is none.", "এমন কোনো স্ক্যান নেই।")) else ask = n to l })
            }
        }
    }
}
