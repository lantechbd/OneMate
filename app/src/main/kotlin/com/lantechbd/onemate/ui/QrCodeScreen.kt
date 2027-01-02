package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.CodeStore
import com.lantechbd.onemate.data.NoteStore
import com.lantechbd.onemate.engine.Art
import com.lantechbd.onemate.engine.Bars
import com.lantechbd.onemate.engine.NoteText
import com.lantechbd.onemate.engine.QrArt
import com.lantechbd.onemate.engine.QrCode
import com.lantechbd.onemate.engine.QrLook
import com.lantechbd.onemate.engine.QrMake
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples N1 to N10): the page "QR code": sixteen kinds of codes, their design, sheets to print, and the codes made so far.
// ---------------------------------------------------------------------------------------------

/** The icons of the code pages (24 x 24 grid). */
internal object Qi {
    val qr = listOf("M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4z", "M14 14h2.5v2.5H14zM20 14v.01M17.5 20H20v-2.5M14 20v.01")
    val scan = listOf("M4 8V4h4M16 4h4v4M20 16v4h-4M8 20H4v-4", "M4 12h16")
    val link = listOf("M10 14a4 4 0 0 0 6 .4l3-3a4 4 0 0 0-5.7-5.7L12 7M14 10a4 4 0 0 0-6-.4l-3 3a4 4 0 0 0 5.7 5.7L12 17")
    val wifi = listOf("M3 9.5a13 13 0 0 1 18 0M6 13a8.5 8.5 0 0 1 12 0M9 16.5a4.2 4.2 0 0 1 6 0M12 20h.01")
    val bars = listOf("M4 6v12M7 6v12M10 6v9M13 6v12M16 6v9M20 6v12")
    val box = listOf("M5 8h14v12H5z", "M9 8V5h6v3M5 13h14")
    val card = listOf("M3 6h18v12H3z", "M8.5 10a1.8 1.8 0 1 0 .01 0M5.8 15.5c.4-1.5 1.4-2.2 2.7-2.2s2.3.7 2.7 2.2M14 10h4M14 13.5h4")
    val book = listOf("M4 5c3-1 6-1 8 1 2-2 5-2 8-1v13c-3-1-6-1-8 1-2-2-5-2-8-1zM12 6v13")
    val mail = listOf("M3 6h18v12H3z", "M3 7l9 7 9-7")
    val message = listOf("M4 5h16v11H10l-5 4v-4H4z", "M8 9h8M8 12h5")
    val whatsapp = listOf("M4 20l1.3-4A8 8 0 1 1 8.5 19z", "M9 9c0 3 3 6 6 6")
    val app = listOf("M5 4h6v6H5zM13 4h6v6h-6zM5 14h6v6H5z", "M16 14v6M13 17h6")
    val drop = listOf("M12 3c4 5 6 8 6 11a6 6 0 0 1-12 0c0-3 2-6 6-11z")
    val frame = listOf("M4 4h16v13H4z", "M8 21h8M8 8h8v5H8z")
    val ruler = listOf("M3 8h18v8H3z", "M7 8v3M11 8v4M15 8v3M19 8v4")
    val corner = listOf("M5 20v-8a7 7 0 0 1 7-7h8")
    val dots = listOf("M6 6h.01M12 6h.01M18 6h.01M6 12h.01M12 12h.01M18 12h.01M6 18h.01M12 18h.01M18 18h.01")
    val eyes = listOf("M4 7a3 3 0 0 1 3-3h10a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3z", "M9.5 9.5h5v5h-5z")
    val font = listOf("M5 19L11 5h2l6 14M7.5 14h9")
    val calc = listOf("M6 3h12v18H6z", "M9 7h6M9 12h.01M12 12h.01M15 12h.01M9 16h.01M12 16h.01M15 16h.01")
    val slant = listOf("M6 18L18 6M10 6h8v8")
    val paste = listOf("M9 4h6v3H9z", "M7 6H5v14h14V6h-2")
    val calendar = listOf("M4 5h16v15H4zM4 10h16M8 3v4M16 3v4", "M8 14h.01M12 14h.01M16 14h.01M8 17h.01M12 17h.01")
}

/** One kind of code of the page. [sign] is the small picture in the middle of its code. */
internal class CodeWord(val kind: Int, val en: String, val bn: String, val icon: List<String>, val day: () -> Color, val headEn: String = "", val headBn: String = "", val sign: List<String> = icon) {
    val name: String get() = t(en, bn)
    val head: String get() = if (headEn.isEmpty()) "" else t(headEn, headBn)
}

/** In the order of the list (sample N2). */
internal val CODE_WORDS: List<CodeWord> = listOf(
    CodeWord(QrMake.WEB, "Website", "ওয়েবসাইট", Ki.web, { Kc.blue }, "COMMON", "সাধারণ", Qi.link), CodeWord(QrMake.TEXT, "Any text", "যেকোনো লেখা", Ki.text, { Kc.ink }), CodeWord(QrMake.WIFI, "Wi-Fi", "ওয়াইফাই", Qi.wifi, { Kc.teal }), CodeWord(QrMake.ANSWER, "Last answer", "শেষ উত্তর", Qi.calc, { Kc.green }),
    CodeWord(QrMake.CARD, "Contact card", "ভিজিটিং কার্ড", Ki.person, { Kc.violet }, "PEOPLE AND CONTACT", "মানুষ ও যোগাযোগ"), CodeWord(QrMake.PHONE, "Phone call", "ফোন কল", Ki.phone, { Kc.green }), CodeWord(QrMake.SMS, "SMS", "SMS", Qi.message, { Kc.blue }), CodeWord(QrMake.WHATSAPP, "WhatsApp", "হোয়াটসঅ্যাপ", Qi.whatsapp, { Kc.green }),
    CodeWord(QrMake.EMAIL, "Email", "ইমেইল", Qi.mail, { Kc.red }), CodeWord(QrMake.SOCIAL, "Social page", "সোশ্যাল পেজ", Ki.people, { Kc.blue }),
    CodeWord(QrMake.PLACE, "Map place", "ম্যাপের জায়গা", Ki.place, { Kc.red }, "PLACES AND THINGS TO DO", "জায়গা ও কাজ"), CodeWord(QrMake.EVENT, "Event", "অনুষ্ঠান", Qi.calendar, { Kc.amber }), CodeWord(QrMake.APP, "App link", "অ্যাপের লিংক", Qi.app, { Kc.blue }), CodeWord(QrMake.NOTE, "From a note", "নোট থেকে", Ki.note, { Kc.amber }),
    CodeWord(QrMake.EAN, "Product barcode", "পণ্যের বারকোড", Qi.bars, { Kc.ink }, "SHOP AND STORE", "দোকান ও গুদাম"), CodeWord(QrMake.STORE, "Store code", "গুদামের কোড", Qi.box, { Kc.teal }),
)
internal fun codeWord(kind: Int): CodeWord = CODE_WORDS.first { it.kind == kind }

/** What stands in the empty boxes, so the page never looks dead; the faint code is made of it. */
private fun demoOf(kind: Int, bn: Boolean, answer: String): Map<String, String> = when (kind) {
    QrMake.WEB -> mapOf("url" to "https://lantechbd.com")
    QrMake.WIFI -> mapOf("name" to "Home-WiFi", "pass" to "sample-pass-27")
    QrMake.ANSWER -> mapOf("text" to answer.ifEmpty { "25 × 4 + 150 ÷ 3 = 150" })
    QrMake.CARD -> mapOf("name" to "Rahim Uddin", "phone" to "01700-000000", "company" to "Rahim Electric", "email" to "rahim@example.com", "web" to "example.com", "address" to if (bn) "সাহেব বাজার, রাজশাহী" else "Shaheb Bazar, Rajshahi", "job" to if (bn) "মালিক" else "Owner")
    QrMake.PHONE -> mapOf("phone" to "01700-000000")
    QrMake.SMS -> mapOf("phone" to "01700-000000", "text" to if (bn) "দাম জানতে চাই" else "Please send the price")
    QrMake.WHATSAPP -> mapOf("phone" to "01700-000000", "text" to if (bn) "একটা অর্ডার দিতে চাই" else "I want to place an order")
    QrMake.EMAIL -> mapOf("to" to "rahim@example.com", "subject" to if (bn) "কাজের খোঁজ" else "About the job", "text" to if (bn) "বিস্তারিত জানাবেন" else "Please send the details")
    QrMake.SOCIAL -> mapOf("name" to "mypage")
    QrMake.PLACE -> mapOf("place" to if (bn) "রাজশাহী কলেজ" else "Rajshahi College")
    QrMake.EVENT -> mapOf("title" to if (bn) "বিয়ের দাওয়াত" else "Wedding", "place" to if (bn) "কমিউনিটি সেন্টার, রাজশাহী" else "Community centre, Rajshahi", "start" to eventTime(LocalDate.now().plusDays(7), 20 * 60), "note" to if (bn) "পরিবারসহ আসবেন" else "Bring your family")
    QrMake.APP -> mapOf("app" to "com.lantechbd.onemate")
    QrMake.NOTE -> mapOf("text" to if (bn) "বাজারের ফর্দ: চাল ৫ কেজি, ডাল ১ কেজি, তেল ২ লিটার" else "Shopping list: rice 5 kg, lentil 1 kg, oil 2 L")
    QrMake.EAN -> mapOf("number" to "8901234567890")
    QrMake.STORE -> mapOf("code" to "BOX-0042")
    else -> mapOf("text" to if (bn) "এখানে যা লিখবেন, তা-ই কোড হবে" else "Whatever you type here becomes the code")
}

private fun eventTime(d: LocalDate, minute: Int): String = String.format("%04d%02d%02dT%02d%02d00", d.year, d.monthValue, d.dayOfMonth, minute / 60, minute % 60)

/** The line of the frame while the user has typed none. */
internal fun frameWords(kind: Int): String = when (kind) { QrMake.CARD -> t("Save my contact", "আমার নম্বর রাখুন"); QrMake.PHONE -> t("Call us", "কল করুন"); QrMake.WIFI -> t("Free Wi-Fi", "ফ্রি ওয়াইফাই"); else -> t("Scan me", "স্ক্যান করুন") }

/** All that is drawn from what was typed. [demo] while nothing is typed yet. */
internal class Shown(val kind: Int, val text: String, val demo: Boolean, val look: QrLook, val modules: Array<BooleanArray>?, val full: Art?, val bare: Art?, val title: String) {
    val bars: Boolean get() = kind == QrMake.EAN || kind == QrMake.STORE
    /** How wide the finished picture is in print. */
    val mm: Double get() = if (kind == QrMake.EAN) 37.29 else if (kind == QrMake.STORE) (full?.w ?: 100.0) * 0.4 else (full?.w ?: 500.0) / 10.0
}

/** Makes the picture of one code. */
internal fun drawCode(kind: Int, text: String, look0: QrLook, demo: Boolean, bn: Boolean, title: String): Shown {
    if (kind == QrMake.EAN || kind == QrMake.STORE) {
        val b = if (kind == QrMake.EAN) Bars.ean13(text) else Bars.code128(text)
        val art = b?.let { Bars.picture(it, if (kind == QrMake.EAN) text.filter { c -> c.isDigit() } else text, kind == QrMake.EAN) }
        return Shown(kind, text, demo, look0, null, art, art, title)
    }
    val (look, m) = QrArt.make(text, look0) ?: return Shown(kind, text, demo, look0, null, null, null, title)
    val sign = codeWord(kind).sign
    val under = listOfNotNull(if (look.date) CalText.dateOnly(LocalDate.now(), bn) else null, if (look.address) title else null)
    return Shown(kind, text, demo, look, m, QrArt.picture(m, look, sign, look.words.ifEmpty { frameWords(kind) }.trim(), under), QrArt.plain(m, look, sign), title)
}

/** A short name for what is in the code, for the list and the file. */
internal fun codeTitle(kind: Int, f: Map<String, String>, text: String): String = when (kind) {
    QrMake.WEB -> text.substringAfter("://").removePrefix("www.").trimEnd('/')
    QrMake.WIFI, QrMake.SOCIAL -> f["name"].orEmpty()
    QrMake.CARD -> f["name"].orEmpty().ifEmpty { f["phone"].orEmpty() }
    QrMake.PHONE, QrMake.SMS, QrMake.WHATSAPP -> f["phone"].orEmpty()
    QrMake.EMAIL -> f["to"].orEmpty()
    QrMake.PLACE -> f["place"].orEmpty().ifEmpty { f["lat"].orEmpty() + ", " + f["lon"].orEmpty() }
    QrMake.EVENT -> f["title"].orEmpty()
    QrMake.APP -> f["app"].orEmpty()
    else -> text
}.replace('\n', ' ').trim().take(60)

/** The page "QR code". [answer] is the last answer of the calculator. */
@Composable
fun QrCodeScreen(answer: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    remember { CodeStore.ensure(context, UiSettings.qrStyle); 0 }
    // These pages have no result picture; an older one from another tool is cleared
    ReportResult(null)
    val nav = rememberKNav("main")
    // v0.1.455: a shortcut can open one of the tabs
    var tab by remember { mutableStateOf(listOf("", "design", "print", "mine").indexOf(ToolPick.take().orEmpty()).coerceAtLeast(0)) }
    PagePart(if (nav.at == "main") listOf("", "design", "print", "mine")[tab] else nav.at)
    val bn = calBn
    val kind = CodeStore.kind
    val last = answer.orEmpty().trim()
    val fields = CodeStore.fields().let { f -> if (kind == QrMake.ANSWER && f["text"].isNullOrEmpty() && last.isNotEmpty()) mapOf("text" to last) else f }
    val own = CodeStore.payload(kind, fields)
    val demo = own.isEmpty()
    val sample = demoOf(kind, bn, last)
    val text = if (demo) CodeStore.payload(kind, sample) else own
    val look = CodeStore.look
    val shown = remember(kind, text, look, demo, bn) { drawCode(kind, text, look, demo, bn, codeTitle(kind, if (demo) sample else fields, text)) }
    // What was made is also kept in the history of the app
    RecordHistory(t("QR code", "QR কোড"), "", if (demo) "" else text.take(200), if (!demo && shown.full != null) t("QR code made", "QR কোড তৈরি") else "")
    when (nav.at) {
        "colour" -> ColourPage(shown) { nav.back() }
        "frame" -> FramePage(shown) { nav.back() }
        "size" -> SizePage(shown) { nav.back() }
        "ready" -> ReadyPage(shown) { nav.back() }
        "list" -> ListPage(shown) { nav.back() }
        else -> KPage(
            t("QR Code", "QR কোড"), onBack, help = toolHelp("qr"),
            more = listOf(HeaderAction(t("Copy the picture", "ছবি কপি"), Ki.copy) { if (demo) askFirst(context) else shown.full?.let { copyArt(context, it, shown) } }),
            over = if (tab == 3) ({ KFab(modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 22.dp)) { CodeStore.fill(context, CodeStore.kind, emptyMap()); tab = 0 } }) else null,
        ) {
            KTabs(listOf(t("Make", "তৈরি"), t("Design", "ডিজাইন"), t("Print", "ছাপা"), t("My QR", "আমার QR")), tab) { tab = it }
            when (tab) {
                0 -> MakeTab(shown, fields, sample, last) { nav.go("ready") }
                1 -> DesignTab(shown) { nav.go(it) }
                2 -> PrintTab(shown) { nav.go("list") }
                else -> MineTab(onEdit = { tab = 0 }, onDesign = { tab = 1 })
            }
        }
    }
}

internal fun askFirst(context: Context) = islamToast(context, t("This is a sample. Type your own words first.", "এটা ডেমো। আগে নিজের লেখা দিন।"))

/** The picture goes to the clipboard, so it can be pasted into another app. */
internal fun copyArt(context: Context, art: Art, shown: Shown) {
    try {
        val dir = java.io.File(context.cacheDir, "exports").apply { mkdirs() }
        val file = java.io.File(dir, "OneMate_QR_${System.currentTimeMillis() / 1000}.png")
        file.writeBytes(ArtDraw.bytes(context, art, ExportFormat.PNG, shown.mm, maxOf(300, shown.look.dpi)))
        val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager)?.setPrimaryClip(android.content.ClipData.newUri(context.contentResolver, "OneMate", uri))
        ExportKit.saidCopied(context)
    } catch (ex: Exception) { islamToast(context, t("The picture could not be copied.", "ছবি কপি করা যায়নি।")) }
}

// ---- make (N1, N2, N3, N10) ----

@Composable
private fun ColumnScope.MakeTab(shown: Shown, fields: Map<String, String>, sample: Map<String, String>, last: String, onReady: () -> Unit) {
    val context = LocalContext.current
    val kind = shown.kind
    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        KDrop(
            t("QR for", "কিসের QR"), CODE_WORDS.map { Opt(it.name, icon = it.icon, ink = it.day(), head = it.head) }, CODE_WORDS.indexOfFirst { it.kind == kind }, Modifier.fillMaxWidth(), codeWord(kind).icon, size = 15.5, width = maxWidth, columns = 2,
        ) { CodeStore.setKind(context, CODE_WORDS[it].kind) }
    }
    val typed: @Composable () -> Unit = { KCard(h = 13.0, v = 0.0) { Gap(12.0); Fields(kind, fields, sample, last); Gap(4.0) } }
    when (kind) {
        QrMake.WIFI -> { typed(); SmallPreview(shown) }
        QrMake.CARD -> { Preview(shown); typed() }
        else -> { typed(); Preview(shown) }
    }
    if (!shown.bars && kind != QrMake.WIFI) {
        KHead(t("READY DESIGNS", "তৈরি ডিজাইন, চাপলেই বসবে"), t("More", "আরও"), onRight = onReady)
        Themes()
    }
    SaveRow(shown)
}

/** The six ready designs in a row. */
@Composable
private fun Themes() {
    val context = LocalContext.current
    val m = remember { QrCode.encode("https://lantechbd.com", 2)!! }
    val ring = Kc.blue
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QrLook.READY.take(6).forEach { l ->
            val on = sameDesign(l, CodeStore.look)
            val art = remember { QrArt.plain(m, l.copy(mark = 0), emptyList()) }
            Box(
                Modifier.weight(1f).aspectRatio(1f).then(if (on) Modifier.drawBehind { val e = 2.5.dp.toPx(); drawRoundRect(ring, Offset(-e, -e), Size(size.width + 2 * e, size.height + 2 * e), CornerRadius(17.5.dp.toPx())) } else Modifier).kBox(15, Color.White)
                    .clickable { CodeStore.design(context, l.over(CodeStore.look)) }.padding(7.dp),
            ) { ArtView(art, Modifier.fillMaxWidth().aspectRatio(1f)) }
        }
    }
}
internal fun sameDesign(a: QrLook, b: QrLook): Boolean = a.dot == b.dot && a.eye == b.eye && a.ink == b.ink && a.ink2 == b.ink2 && a.back == b.back && a.eyeInk == b.eyeInk

/** "Tested, it scans": the picture is really read once after every change. */
@Composable
internal fun TestTag(shown: Shown, short: Boolean = false) {
    val art = shown.full
    val state = if (art == null) 0 else rememberCodeCheck(art, shown.text, shown.look)
    val good = state == 1
    val bad = state == 2
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).background(if (bad) Kc.redBg else if (good) Kc.greenBg else Kc.field).padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val ink = if (bad) Kc.red else if (good) Kc.green else Kc.muted
        SvgIcon(if (bad) Ki.warn else if (good) Ki.tick else Ki.clock, 14.dp, ink, 2.8f)
        Tx(
            if (bad) t("Hard to read, change the colours", "পড়া কঠিন, রং বদলে দিন") else if (good) (if (short) t("It scans", "পড়া যায়") else t("Tested, it scans", "পরীক্ষা করা, পড়া যায়")) else t("Testing", "পরীক্ষা হচ্ছে"),
            12.5, 600, ink, lines = 1,
        )
    }
}

/** The finished code in the middle of a card. */
@Composable
private fun Preview(shown: Shown) {
    val bn = calBn
    KCard(h = 14.0, v = 0.0, centre = true) {
        Gap(18.0)
        val art = shown.full
        if (art == null) Tx(
            if (shown.kind == QrMake.EAN) t("Write the 12 or 13 digits of the product. The last digit is checked.", "পণ্যের ১২ বা ১৩টি সংখ্যা লিখুন। শেষ সংখ্যাটা ঠিক আছে কি না দেখা হয়।")
            else if (shown.kind == QrMake.STORE) t("Only English letters, digits and signs fit into this code, up to 80.", "এই কোডে শুধু ইংরেজি অক্ষর, সংখ্যা আর চিহ্ন ধরে, ৮০টি পর্যন্ত।")
            else t("This text is too long for a QR code. Make it shorter.", "লেখাটা QR কোডে ধরছে না, একটু ছোট করুন।"),
            14.0, color = Kc.red, line = 20.0, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 30.dp),
        ) else {
            val wide = if (shown.bars) minOf(290.0, 113.0 * 2.1) else if (shown.look.frame == 0) 176.0 else if (shown.kind == QrMake.CARD) 204.0 else 196.0
            val round = RoundedCornerShape((24 * wide / 196).dp)
            Box(Modifier.then(if (shown.look.frame == 1 && !shown.bars) Modifier.shadow(9.dp, round, clip = false) else Modifier).faint(shown.demo)) { ArtView(art, Modifier.size(width = wide.dp, height = (wide * art.h / art.w).dp)) }
            Row(Modifier.padding(top = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (shown.demo) { DemoTag(); Tx(t("Type above, your code comes here", "ওপরে লিখলেই আপনার কোড আসবে").let { if (shown.kind == QrMake.CARD) t("Type below, your code comes here", "নিচে লিখলেই আপনার কোড আসবে") else it }, 12.5, color = Kc.muted, lines = 1) }
                else { TestTag(shown); if (shown.kind != QrMake.CARD) Tx(if (bn) dg(shown.text.length, true) + " অক্ষর" else "${shown.text.length} letters", 12.5, color = Kc.muted, lines = 1) }
            }
        }
        Gap(14.0)
    }
}

/** The smaller preview beside its name (Wi-Fi). */
@Composable
private fun SmallPreview(shown: Shown) {
    val art = shown.bare ?: return Preview(shown)
    KCard(h = 15.0, v = 15.0) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.kBox(15, Color.White).padding(9.dp).faint(shown.demo)) { ArtView(art, Modifier.size(112.dp)) }
            Column(Modifier.weight(1f)) {
                Tx(shown.title, 15.5, 600, line = 24.0, lines = 1, modifier = Modifier.faint(shown.demo))
                Tx(t("Guests are online as soon as they scan it", "অতিথিরা স্ক্যান করলেই যুক্ত হবেন"), 13.5, color = Kc.muted, line = 20.0)
                Gap(9.0)
                if (shown.demo) DemoTag() else TestTag(shown, short = true)
            }
        }
    }
}

/** File kind, save and share. */
@Composable
internal fun SaveRow(shown: Shown, gap: Double = 4.0) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val look = CodeStore.look
    val kinds = listOf(ExportFormat.PNG, ExportFormat.JPG, ExportFormat.SVG, ExportFormat.PDF)
    fun send(save: Boolean) {
        val art = shown.full
        if (shown.demo) { askFirst(context); return }
        if (art == null || busy) return
        busy = true
        val format = kinds[look.format]
        val name = "QR " + shown.title
        scope.launch {
            try {
                val data = withContext(Dispatchers.Default) { ArtDraw.bytes(context, art, format, shown.mm, if (shown.bars) 600 else look.dpi) }
                CodeStore.keep(context, shown.title)
                if (!save) ExportKit.share(context, name, format, data) else if (ExportKit.saveToDownloads(context, name, format, data)) islamToast(context, t("Saved in Downloads/OneMate and in My QR", "Downloads/OneMate-এ আর আমার QR-এ রাখা হয়েছে"))
            } catch (ex: OutOfMemoryError) { islamToast(context, t("The picture is too large for this phone. Choose a smaller size.", "ছবিটা এই ফোনের জন্য খুব বড়, মাপ কমিয়ে দিন।")) } finally { busy = false }
        }
    }
    Row(Modifier.fillMaxWidth().padding(bottom = gap.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        KDrop(
            t("File", "ফাইল"), listOf(Opt("PNG", t("Clear picture, for everything", "ঝকঝকে ছবি, সব কাজে"), Ki.photo), Opt("JPG", t("Small file, for Facebook", "ছোট ফাইল, ফেসবুকে দিতে"), Ki.photo), Opt("SVG", t("For banners, never blurs", "ব্যানারের জন্য, বড় করলেও ফাটে না"), Ki.edit), Opt("PDF", t("For the press", "প্রেসে দিতে"), Ki.note)),
            look.format, Modifier.weight(1.12f), Ki.photo, size = 15.5, tight = true,
        ) { CodeStore.design(context, look.copy(format = it)) }
        KBtn(t("Save", "সেভ"), Modifier.weight(1f), Ki.save, height = 58) { send(true) }
        KBtn(t("Share", "শেয়ার"), Modifier.weight(1f), Ki.share, white = true, height = 58) { send(false) }
    }
}

// ---- the boxes of each kind ----

@Composable
private fun Fields(kind: Int, f: Map<String, String>, sample: Map<String, String>, last: String) {
    val context = LocalContext.current
    fun put(name: String, v: String) = CodeStore.type(context, name, v)
    @Composable
    fun box(key: String, en: String, bn: String, modifier: Modifier = Modifier.fillMaxWidth(), keyboard: KeyboardType = KeyboardType.Text, tall: Boolean = false, secret: Boolean = false, tag: Boolean = true, right: (@Composable () -> Unit)? = null) {
        KField(t(en, bn), f[key].orEmpty(), sample[key].orEmpty(), modifier.padding(bottom = 9.dp), keyboard, secret = secret, tall = tall, tag = tag, right = right) { put(key, it) }
    }
    // Paste, the last answer, and clear
    val tools: (String) -> (@Composable () -> Unit) = { key ->
        {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                KIcon(Ki.copy, Kc.blue, 19, 31) { ExportKit.pasteText(context)?.let { put(key, it.trim()) } ?: islamToast(context, t("Nothing has been copied yet.", "কপি করা কিছু নেই।")) }
                KIcon(Qi.calc, Kc.blue, 19, 31, 1.8f) { if (last.isNotEmpty()) put(key, last) else islamToast(context, t("The calculator has no answer yet.", "ক্যালকুলেটরে এখনো উত্তর নেই।")) }
                KIcon(listOf("M7 7l10 10M17 7L7 17"), Kc.muted, 18, 31, 2.1f) { put(key, "") }
            }
        }
    }
    when (kind) {
        QrMake.WEB -> box("url", "Address", "ঠিকানা", keyboard = KeyboardType.Uri, tag = f["url"].isNullOrEmpty(), right = tools("url"))
        QrMake.TEXT -> box("text", "Text", "লেখা", tall = true, right = tools("text"))
        QrMake.ANSWER -> box("text", "Last answer, you can change it", "শেষ উত্তর, বদলানো যায়", tall = true, right = tools("text"))
        QrMake.WIFI -> {
            var open by remember { mutableStateOf(true) }
            val sec = (f["sec"]?.toIntOrNull() ?: 0).coerceIn(0, 3)
            box("name", "Network name", "নেটওয়ার্কের নাম")
            if (sec != 3) box("pass", "Password", "পাসওয়ার্ড", keyboard = KeyboardType.Password, secret = !open && !f["pass"].isNullOrEmpty()) { KIcon(Ki.eye, Kc.blue, 20, 30, 1.8f) { open = !open } }
            BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 1.dp)) {
                KDrop(
                    t("Security", "নিরাপত্তা"),
                    listOf(Opt("WPA / WPA2", t("Most routers use this", "বেশির ভাগ রাউটারে এটাই"), Ki.shield), Opt("WPA3", t("New routers", "নতুন রাউটার"), Ki.shield), Opt("WEP", t("Very old and weak", "অনেক পুরোনো, দুর্বল"), Ki.warn), Opt(t("No password", "পাসওয়ার্ড নেই"), t("Open for everyone", "সবার জন্য খোলা"), Qi.wifi)),
                    sec, Modifier.fillMaxWidth(), Ki.lock, inner = true, width = maxWidth,
                ) { put("sec", if (it == 0) "" else it.toString()) }
            }
            KSwitchRow(t("Hidden network", "লুকানো নেটওয়ার্ক"), t("Its name is not seen in the list", "তালিকায় নাম দেখা যায় না"), f["hidden"] == "1", line = false) { put("hidden", if (it) "1" else "") }
        }
        QrMake.CARD -> {
            var all by remember { mutableStateOf(listOf("web", "address", "job").any { !f[it].isNullOrEmpty() }) }
            box("name", "Full name", "পুরো নাম")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                box("phone", "Phone", "ফোন", Modifier.weight(1f), KeyboardType.Phone, tag = false)
                box("company", "Company", "প্রতিষ্ঠান", Modifier.weight(1f), tag = false)
            }
            box("email", "Email", "ইমেইল", keyboard = KeyboardType.Email)
            if (all) { box("web", "Website", "ওয়েবসাইট", keyboard = KeyboardType.Uri); box("address", "Address", "ঠিকানা"); box("job", "Job title", "পদবি") }
            else Row(Modifier.clip(RoundedCornerShape(10.dp)).clickable { all = true }.padding(start = 2.dp, end = 8.dp, top = 3.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                SvgIcon(Ki.plus, 17.dp, Kc.blue, 2.3f)
                Tx(t("Add website, address, job title", "ওয়েবসাইট, ঠিকানা, পদবি যোগ"), 13.5, 600, Kc.blue, lines = 1)
            }
        }
        QrMake.PHONE -> box("phone", "Phone number", "ফোন নম্বর", keyboard = KeyboardType.Phone)
        QrMake.SMS -> { box("phone", "Phone number", "ফোন নম্বর", keyboard = KeyboardType.Phone); box("text", "Message", "মেসেজ", tall = true) }
        QrMake.WHATSAPP -> { box("phone", "WhatsApp number", "হোয়াটসঅ্যাপ নম্বর", keyboard = KeyboardType.Phone); box("text", "First message", "প্রথম মেসেজ", tall = true) }
        QrMake.EMAIL -> { box("to", "Email address", "ইমেইল ঠিকানা", keyboard = KeyboardType.Email); box("subject", "Subject", "বিষয়"); box("text", "Message", "মেসেজ", tall = true) }
        QrMake.SOCIAL -> {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 9.dp)) { KDrop(t("Site", "কোন সাইট"), QrMake.NETS.map { Opt(it) }, (f["net"]?.toIntOrNull() ?: 0).coerceIn(0, 7), Modifier.fillMaxWidth(), Ki.web, inner = true, width = maxWidth) { put("net", if (it == 0) "" else it.toString()) } }
            box("name", "Name of the page or its link", "পেজের নাম বা লিংক")
        }
        QrMake.PLACE -> PlaceFields(f, sample)
        QrMake.EVENT -> EventFields(f, sample)
        QrMake.APP -> box("app", "Link, package or name of the app", "অ্যাপের লিংক, প্যাকেজ বা নাম")
        QrMake.NOTE -> {
            var pick by remember { mutableStateOf(false) }
            box("text", "From the note", "নোটের লেখা", tall = true)
            KBtn(t("Choose a note", "নোট বেছে নিন"), Modifier.fillMaxWidth().padding(bottom = 9.dp), Ki.note, height = 46, size = 14.5) { pick = true }
            if (pick) NotePick({ pick = false }) { put("text", it) }
        }
        QrMake.EAN -> {
            KField(t("Number of the product, 12 or 13 digits", "পণ্যের নম্বর, ১২ বা ১৩ সংখ্যা"), f["number"].orEmpty(), sample["number"].orEmpty(), Modifier.fillMaxWidth().padding(bottom = 9.dp), KeyboardType.Number) { put("number", en(it).filter { c -> c.isDigit() }.take(13)) }
            val n = f["number"].orEmpty()
            if (n.length == 12) KNote(t("The last digit ${Bars.check(n)} is added by itself", "শেষ সংখ্যা ${dg(Bars.check(n), calBn)} নিজে বসবে"), Ki.tick)
            else if (n.length == 13 && !Bars.valid(n)) KNote(t("The last digit should be ${Bars.check(n.dropLast(1))}", "শেষ সংখ্যা হওয়ার কথা ${dg(Bars.check(n.dropLast(1)), calBn)}"), Ki.warn, Kc.red)
        }
        QrMake.STORE -> box("code", "Code of the box or shelf", "বাক্স বা তাকের কোড")
    }
}

@Composable
private fun PlaceFields(f: Map<String, String>, sample: Map<String, String>) {
    val context = LocalContext.current
    val here = f["lat"].orEmpty()
    val find = rememberHere { lat, lon -> CodeStore.type(context, "lat", String.format(java.util.Locale.US, "%.6f", lat)); CodeStore.type(context, "lon", String.format(java.util.Locale.US, "%.6f", lon)) }
    if (here.isEmpty()) KField(t("Name of the place or its map link", "জায়গার নাম বা ম্যাপের লিংক"), f["place"].orEmpty(), sample["place"].orEmpty(), Modifier.fillMaxWidth().padding(bottom = 9.dp)) { CodeStore.type(context, "place", it) }
    else Box(Modifier.fillMaxWidth().padding(bottom = 9.dp).clip(RoundedCornerShape(14.dp)).background(Kc.field)) {
        Row(Modifier.fillMaxWidth().padding(start = 13.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Tx(t("This exact place", "ঠিক এই জায়গা"), 11.0, 500, Kc.muted, line = 15.0); Tx(here + ", " + f["lon"].orEmpty(), 15.0, 600, line = 23.0, lines = 1) }
            KIcon(Ki.close, Kc.muted, 18, 34, 2.1f) { CodeStore.type(context, "lat", ""); CodeStore.type(context, "lon", "") }
        }
    }
    KBtn(if (find.busy) t("Finding where you are", "জায়গা খোঁজা হচ্ছে") else t("Where I am now", "আমি এখন যেখানে"), Modifier.fillMaxWidth().padding(bottom = 9.dp), Ki.place, height = 46, size = 14.5) { if (!find.busy) find.start() }
}

@Composable
private fun EventFields(f: Map<String, String>, sample: Map<String, String>) {
    val context = LocalContext.current
    val bn = calBn
    var day by remember { mutableStateOf(false) }
    var clock by remember { mutableStateOf(false) }
    val at = com.lantechbd.onemate.engine.QrRead.moment(f["start"].orEmpty())
    val demo = com.lantechbd.onemate.engine.QrRead.moment(sample["start"].orEmpty())
    val shown = at ?: demo ?: intArrayOf(LocalDate.now().year, LocalDate.now().monthValue, LocalDate.now().dayOfMonth, LocalTime.now().hour * 60, 0)
    val date = LocalDate.of(shown[0], shown[1], shown[2])
    KField(t("What is it", "কিসের অনুষ্ঠান"), f["title"].orEmpty(), sample["title"].orEmpty(), Modifier.fillMaxWidth().padding(bottom = 9.dp)) { CodeStore.type(context, "title", it); if (f["start"].isNullOrEmpty() && it.isNotEmpty()) CodeStore.type(context, "start", sample["start"].orEmpty()) }
    Row(Modifier.fillMaxWidth().padding(bottom = 9.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Chosen(t("Day", "দিন"), CalText.dateBox(date, bn), at == null, Modifier.weight(1f)) { day = true }
        Chosen(t("Time", "সময়"), islamTime(shown[3].coerceAtLeast(0), bn), at == null, Modifier.weight(1f)) { clock = true }
    }
    KField(t("Where", "কোথায়"), f["place"].orEmpty(), sample["place"].orEmpty(), Modifier.fillMaxWidth().padding(bottom = 9.dp)) { CodeStore.type(context, "place", it) }
    KField(t("A few words", "দু-একটা কথা"), f["note"].orEmpty(), sample["note"].orEmpty(), Modifier.fillMaxWidth().padding(bottom = 9.dp)) { CodeStore.type(context, "note", it) }
    if (day) CalDateDialog(date, { day = false }) { d -> day = false; CodeStore.type(context, "start", eventTime(d, shown[3].coerceAtLeast(0))) }
    if (clock) CalTimeDialog(shown[3].coerceAtLeast(0), { clock = false }) { m -> clock = false; CodeStore.type(context, "start", eventTime(date, m)) }
}

/** A box that opens a list or a calendar instead of a keyboard. */
@Composable
internal fun Chosen(name: String, value: String, demo: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(Kc.field).clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 8.dp)) {
        Tx(name, 11.0, 500, Kc.muted, line = 15.0, lines = 1)
        Tx(value, 15.0, 600, line = 23.0, lines = 1, modifier = Modifier.faint(demo))
    }
}

/** The notes of the app to choose from. */
@Composable
private fun NotePick(onClose: () -> Unit, onPick: (String) -> Unit) {
    val context = LocalContext.current
    remember { NoteStore.ensure(context); 0 }
    val bn = calBn
    val notes = NoteStore.live.filter { !it.locked && !it.blank }.sortedByDescending { it.changed }
    CalDialog(onClose) {
        Tx(t("Choose a note", "নোট বেছে নিন"), 17.0, 600)
        if (notes.isEmpty()) Tx(t("There is no note yet.", "এখনো কোনো নোট নেই।"), 14.0, color = Kc.muted)
        Column(Modifier.fillMaxWidth()) {
            notes.take(40).forEachIndexed { i, n -> KRow(n.title.ifBlank { NoteText.first(n).replace('\n', ' ').take(40) }, NoteText.first(n).replace('\n', ' ').take(80), Ki.note, Kc.amber, line = i > 0, onClick = { onClose(); onPick(NoteText.plain(n, bn) { v -> money(v, bn) }.take(2000)) }) }
        }
    }
}
