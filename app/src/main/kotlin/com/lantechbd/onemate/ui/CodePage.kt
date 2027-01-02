package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.data.CodeReader
import com.lantechbd.onemate.data.CodeStore
import com.lantechbd.onemate.data.PriceLine
import com.lantechbd.onemate.data.ScanCode
import com.lantechbd.onemate.engine.Art
import com.lantechbd.onemate.engine.ArtPath
import com.lantechbd.onemate.engine.ArtText
import com.lantechbd.onemate.engine.Bars
import com.lantechbd.onemate.engine.CodeKind
import com.lantechbd.onemate.engine.LinkCheck
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples M3 to M5): one scanned code: what is in it, what can be seen before it is opened, and the price book of a product.
// ---------------------------------------------------------------------------------------------

/** A line of the pale box: a grey name and the value; [strong] is the part of the value that stands out. */
private class Part(val name: String, val value: String, val ink: Color? = null, val strong: String = "")

@Composable
internal fun CodePage(id: Long, onMake: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val c = CodeStore.scan(id)
    if (c == null) { KPage(t("Scan result", "স্ক্যানের ফল"), onBack) { KNote(t("This code was deleted", "কোডটা মুছে ফেলা হয়েছে"), Ki.bin, Kc.muted, top = 40.0) }; return }
    val r = c.read
    // The page of a product has no "More" button; its list stands behind the three dots
    val product = r.kind == CodeKind.PRODUCT || r.kind == CodeKind.BOOK
    val asks = remember(id) { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val more = if (product) moreActs(context, scope, c, true, null, onMake, onBack) { asks.value = it }.map { a -> HeaderAction(a.o.name, a.o.icon ?: Ki.note, a.run) } + HeaderAction(t("Copy the number", "নম্বর কপি"), Ki.copy) { CodeDo.copy(context, c.raw) } else emptyList()
    MoreAsks(c, asks.value) { asks.value = "" }
    KPage(t("Scan result", "স্ক্যানের ফল"), onBack, more = more) {
        Gap(6.0)
        when (r.kind) {
            CodeKind.LINK -> LinkPart(c, onMake, onBack)
            CodeKind.WIFI -> WifiPart(c, onMake, onBack)
            CodeKind.PRODUCT, CodeKind.BOOK -> ProductPart(c)
            else -> OtherPart(c, onMake, onBack)
        }
    }
}

/** The picture of the code, its kind, its name, and the star. */
@Composable
private fun Top(c: ScanCode, sub: String, star: Boolean = true) {
    val context = LocalContext.current
    val f = codeFace(c.read.kind)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(15.dp)) {
        CodePicture(c, 88)
        Column(Modifier.weight(1f)) {
            KTag(f.name, f.ink(), f.fill())
            Tx(CodeStore.title(c, calBn), 18.0, 600, line = 26.0, lines = 1, modifier = Modifier.padding(top = 6.dp))
            Tx(sub, 12.5, color = Kc.muted, line = 18.0, lines = 1)
        }
        if (star) Box(Modifier.clip(RoundedCornerShape(10.dp)).clickable { CodeStore.put(context, c.copy(star = !c.star)) }.padding(3.dp)) { SvgIcon(Ki.star, 22.dp, Kc.amber, 1.8f, fill = c.star) }
    }
}

@Composable
private fun Parts(list: List<Part>) {
    Column(Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(14.dp)).background(Kc.pale).padding(horizontal = 14.dp, vertical = 4.dp)) {
        list.forEachIndexed { i, p ->
            if (i > 0) KLine()
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Tx(p.name, 13.5, color = Kc.muted, line = 20.0, modifier = Modifier.width(88.dp), lines = 1)
                val at = if (p.strong.isEmpty()) -1 else p.value.lastIndexOf(p.strong)
                BasicText(buildAnnotatedString { append(p.value); if (at >= 0) addStyle(SpanStyle(fontWeight = FontWeight.Bold), at, at + p.strong.length) }, modifier = Modifier.weight(1f), style = txStyle(13.5, 500, p.ink ?: Kc.ink, 20.0), maxLines = 6)
            }
        }
    }
}

private fun readAt(c: ScanCode, bn: Boolean): String { val t = java.time.Instant.ofEpochMilli(c.at).atZone(java.time.ZoneId.systemDefault()); return noteDay(t.toLocalDate(), bn) + " " + islamTime(t.hour * 60 + t.minute, bn) }

// ---- a link (M3) ----

@Composable
private fun LinkPart(c: ScanCode, onMake: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val k = remember(c.raw) { LinkCheck(c.read["url"]) }
    KCard(h = 15.0, v = 15.0) {
        Top(c, readAt(c, bn))
        Parts(listOfNotNull(
            Part(t("Main site", "মূল সাইট"), k.host, strong = k.main), if (k.path.length > 1) Part(t("Page", "পেজ"), k.path) else null, if (k.asks.isNotEmpty()) Part(t("Also sent", "সাথে যায়"), k.asks.joinToString("\n")) else null,
            if (k.tracks.isNotEmpty()) Part(t("Tracking", "ট্র্যাকিং"), k.tracks.joinToString("\n"), Kc.amber) else null,
        ))
    }
    KHead(t("CHECKED BEFORE IT OPENS", "খোলার আগে যাচাই"), if (bn) "${dg(k.good, true)}টি ঠিক" else "${k.good} fine", if (k.good >= 4) Kc.green else if (k.good >= 3) Kc.amber else Kc.red)
    KCard(h = 15.0, v = 4.0) {
        @Composable
        fun line(ok: Boolean, good: String, goodSub: String, bad: String, badSub: String, first: Boolean = false) {
            if (!first) KLine()
            Row(Modifier.fillMaxWidth().padding(vertical = 8.5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SvgIcon(if (ok) Ki.tick else Ki.warn, 18.dp, if (ok) Kc.green else Kc.amber, 2.3f)
                Column(Modifier.weight(1f)) { Tx(if (ok) good else bad, 14.0, 500, line = 20.0); Tx(if (ok) goodSub else badSub, 12.0, color = Kc.muted, line = 16.0) }
            }
        }
        line(k.https, t("The connection is encrypted", "সংযোগ এনক্রিপ্ট করা"), t("The address begins with https", "ঠিকানা https দিয়ে শুরু"), t("The connection is not encrypted", "সংযোগ এনক্রিপ্ট করা নয়"), t("Others on the way can read along", "মাঝপথে অন্য কেউ পড়ে ফেলতে পারে"), true)
        line(k.plainName, t("No false letters in the name", "নামে নকল অক্ষর নেই"), t("such as 0 instead of o", "যেমন o-র জায়গায় 0"), t("Strange letters in the name", "নামে সন্দেহজনক অক্ষর"), t("It may copy a known site", "চেনা সাইটের নকল হতে পারে"))
        line(!k.short, t("Not a shortened link", "ছোট করা লিংক নয়"), t("The real address is seen", "আসল ঠিকানাই দেখা যাচ্ছে"), t("A shortened link", "ছোট করা লিংক"), t("Where it leads cannot be seen", "কোথায় নিয়ে যাবে তা দেখা যায় না"))
        line(!k.file, t("Not a link to a file", "সরাসরি ফাইলের লিংক নয়"), t("such as .apk or .zip", "যেমন .apk বা .zip"), t("A file will be downloaded", "সরাসরি একটা ফাইল নামবে"), t("Open it only if you know who made it", "কে দিয়েছে তা জানলে তবেই খুলুন"))
        line(k.tracks.isEmpty(), t("No tracking in the address", "ঠিকানায় ট্র্যাকিং নেই"), t("It does not say where you came from", "কোথা থেকে এলেন তা জানতে চায় না"), t("Wants to know where you came from", "কোথা থেকে এলেন তা জানতে চায়"), t("It can be opened without the tracking part", "ট্র্যাকিং অংশ বাদ দিয়ে খোলা যাবে"))
    }
    KBtn(if (k.tracks.isEmpty()) t("Open", "খুলুন") else t("Open without tracking", "ট্র্যাকিং ছাড়া খুলুন"), Modifier.fillMaxWidth().padding(bottom = 9.dp), Qi.link, height = 50) { context.openUrl(k.clean) }
    KTwo(gap = 11.0, a = { KBtn(t("Copy", "কপি"), it, Ki.copy, white = true) { CodeDo.copy(context, k.clean) } }, b = { MoreButton(c, it, share = true, onMake = onMake, onGone = onBack, extra = if (k.tracks.isEmpty()) null else t("Open as it is", "ট্র্যাকিংসহ খুলুন") to { context.openUrl(k.url) }) })
    Tx(t("Give no password or money details to a site you do not know", "অচেনা সাইটে পাসওয়ার্ড বা টাকার তথ্য দেবেন না"), 12.5, color = Kc.muted, line = 18.0, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}

// ---- Wi-Fi (M4) ----

@Composable
private fun WifiPart(c: ScanCode, onMake: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val r = c.read
    var open by remember { mutableStateOf(false) }
    val kind = when (r["type"].uppercase()) { "SAE", "WPA3" -> "WPA3"; "WEP" -> "WEP"; "NOPASS" -> t("No password", "পাসওয়ার্ড নেই"); else -> "WPA / WPA2" }
    KCard(h = 15.0, v = 15.0) {
        Top(c, if (c.name.isEmpty()) kind else r["name"] + " · " + kind, star = false)
        Gap(14.0)
        if (r["pass"].isNotEmpty()) Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(14.dp)).background(Kc.field).padding(start = 13.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Tx(t("Password", "পাসওয়ার্ড"), 11.0, 500, Kc.muted, line = 15.0); Tx(if (open) r["pass"] else "•".repeat(r["pass"].length.coerceAtMost(12)), 15.0, 600, line = 23.0, lines = 1) }
            KIcon(Ki.eye, Kc.blue, 20, 34, 1.8f) { open = !open }
            KIcon(Ki.copy, Kc.blue, 19, 34) { CodeDo.copy(context, r["pass"]) }
        }
        KBtn(t("Join now", "এখনই যুক্ত হোন"), Modifier.fillMaxWidth(), Qi.wifi, height = 50) { CodeDo.act(context, c) }
    }
    KTwo(gap = 9.0, a = { KBtn(t("Share", "শেয়ার"), it, Ki.share, white = true) { shareText(context, t("Wi-Fi: ", "ওয়াইফাই: ") + r["name"] + (if (r["pass"].isEmpty()) "" else "\n" + t("Password: ", "পাসওয়ার্ড: ") + r["pass"])) } }, b = { MoreButton(c, it, share = false, onMake = onMake, onGone = onBack) })
}

private class CodeAct(val o: Opt, val run: () -> Unit)

/** Saves the picture of a code that was read, as PNG or PDF, with white room around it, so every scanner finds its edges. */
private suspend fun saveCode(context: Context, c: ScanCode, format: ExportFormat) {
    val art = CodeDo.art(c) ?: return
    val e = art.w * .08
    val framed = Art(art.w + 2 * e, art.h + 2 * e, -1, art.paths.map { p -> ArtPath(p.d, p.fill, p.k, p.dx + e, p.dy + e, p.evenOdd, p.line, p.lineW) }, art.texts.map { w -> ArtText(w.text, w.x + e, w.y + e, w.size, w.ink, w.font, w.bold) })
    val data = withContext(Dispatchers.Default) { ArtDraw.bytes(context, framed, format, 80.0, 400) }
    if (ExportKit.saveToDownloads(context, "QR", format, data)) islamToast(context, t("Saved in Downloads/OneMate", "Downloads/OneMate-এ রাখা হয়েছে"))
}

/** All that can be done with a code besides its main button. [ask] opens one of the questions of [MoreAsks]. */
private fun moreActs(context: Context, scope: CoroutineScope, c: ScanCode, share: Boolean, extra: Pair<String, () -> Unit>?, onMake: () -> Unit, onGone: () -> Unit, ask: (String) -> Unit): List<CodeAct> = listOfNotNull(
    extra?.let { e -> CodeAct(Opt(e.first, icon = Qi.link, ink = Kc.amber), e.second) },
    if (share) CodeAct(Opt(t("Share", "শেয়ার"), icon = Ki.share, ink = Kc.ink)) { shareText(context, c.raw) } else null,
    CodeAct(Opt(t("Make a new QR", "নতুন QR বানান"), t("With a design, to hang on a wall", "সাজিয়ে দেয়ালে টাঙানোর জন্য"), Qi.qr, Kc.blue)) { CodeDo.toMake(context, c); onMake() },
    CodeAct(Opt(t("Keep in Notes", "নোটে রাখুন"), t("A note can be locked", "তালা দিয়ে রাখা যায়"), Ki.note, Kc.amber)) { CodeDo.toNote(context, CodeStore.title(c, calBn), noteText(c)) },
    CodeAct(Opt(if (c.star) t("Not a favourite any more", "পছন্দ থেকে সরান") else t("Favourite", "পছন্দে রাখুন"), if (c.star) "" else t("Stays at the top of the list", "তালিকার ওপরে থাকবে"), Ki.star, Kc.amber)) { CodeStore.put(context, c.copy(star = !c.star)) },
    if (c.shop) null else CodeAct(Opt(t("Change the name", "নাম বদলান"), t("such as: Wi-Fi of the office", "যেমন: অফিসের ওয়াইফাই"), Ki.edit, Kc.violet)) { ask("name") },
    if (c.shop) null else CodeAct(Opt(t("The whole text", "ভেতরের পুরো লেখা"), t("Exactly as it is in the code", "কোডে যা আছে হুবহু"), Ki.text, Kc.ink)) { ask("text") },
    CodeAct(Opt(if (c.shop) t("Save the barcode", "বারকোডের ছবি সেভ") else t("Save the picture", "QR-এর ছবি সেভ"), "PNG", Ki.photo, Kc.teal)) { scope.launch { saveCode(context, c, ExportFormat.PNG) } },
    // v0.1.455: for printing and sending on
    CodeAct(Opt(if (c.shop) t("Save the barcode as PDF", "বারকোডের PDF সেভ") else t("Save as PDF", "QR-এর PDF সেভ"), "PDF", Ki.note, Kc.red)) { scope.launch { saveCode(context, c, ExportFormat.PDF) } },
    CodeAct(Opt(t("Delete from the list", "তালিকা থেকে মুছুন"), icon = Ki.bin, ink = Kc.red)) { onGone(); deleteSeen(context, listOf(seen(c))) },
)

/** The name of a code, and its whole text. */
@Composable
private fun MoreAsks(c: ScanCode, what: String, onClose: () -> Unit) {
    val context = LocalContext.current
    if (what == "name") KAskText(t("Name", "নাম"), c.name, t("Wi-Fi of the office", "অফিসের ওয়াইফাই"), onClose = onClose) { CodeStore.put(context, c.copy(name = it)) }
    if (what == "text") CalDialog(onClose) {
        Tx(t("The whole text", "ভেতরের পুরো লেখা"), 17.0, 600)
        Tx(CodeReader.name(c.format) + " · " + dg(c.raw.length, calBn) + t(" letters", " অক্ষর"), 12.5, color = Kc.muted)
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Kc.field).padding(12.dp)) { Tx(c.raw, 13.5, line = 20.0) }
        KTwo(gap = 0.0, a = { KBtn(t("Close", "বন্ধ"), it, white = true, height = 44, size = 14.5, onClick = onClose) }, b = { KBtn(t("Copy", "কপি"), it, Ki.copy, height = 44, size = 14.5) { CodeDo.copy(context, c.raw); onClose() } })
    }
}

/** "More" and its list (M4). */
@Composable
private fun MoreButton(c: ScanCode, modifier: Modifier, share: Boolean, onMake: () -> Unit, onGone: () -> Unit, extra: Pair<String, () -> Unit>? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf("") }
    Box(modifier) {
        KBtn(t("More", "আরও কাজ"), Modifier.fillMaxWidth(), white = !open, after = if (open) Ki.up else Ki.down) { open = true }
        val acts = moreActs(context, scope, c, share, extra, onMake, onGone) { ask = it }
        KSheet(open, { open = false }, 262.dp) { KOptions(acts.map { it.o }, -1) { open = false; acts[it].run() } }
    }
    MoreAsks(c, ask) { ask = "" }
}

/** What goes into a note: the parts in words, not the signs of the code. */
private fun noteText(c: ScanCode): String {
    val r = c.read
    val p = partsOf(c, calBn).map { it.name + ": " + it.value }
    return when (r.kind) {
        CodeKind.WIFI -> t("Network", "নেটওয়ার্ক") + ": " + r["name"] + "\n" + t("Password", "পাসওয়ার্ড") + ": " + r["pass"]
        CodeKind.LINK -> LinkCheck(r["url"]).clean
        else -> if (p.isEmpty()) c.raw else p.joinToString("\n")
    }
}

// ---- a product or a book (M5) ----

@Composable
private fun ProductPart(c: ScanCode) {
    val context = LocalContext.current
    val bn = calBn
    val s = CodeStore.set
    var name by remember { mutableStateOf(false) }
    var price by remember { mutableStateOf(false) }
    var bin by remember { mutableStateOf<PriceLine?>(null) }
    val own = CodeStore.goods[c.raw].orEmpty()
    val book = c.read.kind == CodeKind.BOOK
    KCard(h = 15.0, v = 15.0) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (WhiteLook.on) Color(0xFFF6F8FB) else Color.White).padding(top = 13.dp, bottom = 9.dp), contentAlignment = Alignment.Center) { CodeDo.bars(c.raw)?.let { a -> val w = if (a.w / a.h > 1.6) 214.0 else 190.0; ArtView(Art(a.w, a.h, 0, a.paths, a.texts), Modifier.size(width = w.dp, height = (w * a.h / a.w).dp)) } }
        Row(Modifier.padding(top = 12.dp).clip(RoundedCornerShape(8.dp)).clickable { name = true }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tx(own.ifEmpty { if (book) t("Name of the book", "বইয়ের নাম লিখুন") else t("Write the name of the product", "পণ্যের নাম লিখুন") }, 17.0, 600, if (own.isEmpty()) Kc.faint else Kc.ink, Modifier.weight(1f, fill = false), line = 24.0, lines = 2)
            SvgIcon(Ki.edit, 16.dp, Kc.muted, 1.9f)
        }
        Row(Modifier.padding(top = 7.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            KTag(if (book) "ISBN" else CodeReader.name(c.format), Kc.blue, Kc.blueBg)
            if (Bars.valid(c.raw)) KTag(t("The number is right", "নম্বর ঠিক আছে"), Kc.green, Kc.greenBg) else KTag(t("The last digit does not fit", "শেষ সংখ্যা মেলে না"), Kc.red, Kc.redBg)
        }
    }
    KTwo(a = { m -> KDrop(t("Search with", "কোথায় খুঁজবেন"), CODE_SITES.map { Opt(it.first) }, s.site, m, Ki.web) { CodeStore.settings(context, s.copy(site = it)) } }, b = { KBtn(t("Search", "খুঁজুন"), it, Ki.search, height = 58) { CodeDo.search(context, c) } })
    val all = CodeStore.pricesOf(c.raw)
    val demo = all.isEmpty()
    val now = LocalDate.now()
    val list = if (!demo) all else listOf(PriceLine(1, "", if (bn) "রহিম স্টোর" else "Rahim Store", BigDecimal(365), now.minusDays(58).toEpochDay()), PriceLine(2, "", if (bn) "সুপারশপ" else "Supershop", BigDecimal(372), now.minusDays(20).toEpochDay()), PriceLine(3, "", if (bn) "রহিম স্টোর" else "Rahim Store", BigDecimal(380), now.toEpochDay()))
    val step = if (list.size < 2) null else list.last().price - list[list.size - 2].price
    KHead(
        t("MY PRICE BOOK", "আমার দামের খাতা"),
        if (demo || step == null) "" else if (step.signum() == 0) t("Same as last time", "গতবারের সমান") else if (bn) "গতবারের চেয়ে ${money(step.abs(), true)} টাকা " + (if (step.signum() > 0) "বেশি" else "কম") else "${money(step.abs(), false)} Tk " + (if (step.signum() > 0) "more" else "less") + " than last time",
        if (step == null || step.signum() == 0) Kc.muted else if (step.signum() > 0) Kc.red else Kc.green, extra = if (demo) ({ DemoTag() }) else null,
    )
    KCard(modifier = Modifier.faint(demo), h = 15.0, v = 0.0) {
        Gap(14.0)
        if (list.size > 1) PriceChart(list.takeLast(6))
        list.reversed().take(if (demo) 3 else 12).forEachIndexed { i, p ->
            KRow(p.shop.ifEmpty { t("No shop written", "দোকান লেখা নেই") }, noteDay(LocalDate.ofEpochDay(p.day), bn), line = i > 0, pad = 9.0, size = 14.0, onClick = { if (!demo) bin = p }) { Tx(money(p.price, bn) + if (bn) " টাকা" else " Tk", 14.5, 600, lines = 1) }
        }
        Gap(4.0)
    }
    KTwo(gap = 9.0, a = { KBtn(t("Write a price", "দাম লিখুন"), it, Ki.plus) { price = true } }, b = { KBtn(t("To shopping list", "ফর্দে যোগ"), it, Ki.cart, white = true) { CodeStore.toBazaar(context, own.ifEmpty { c.raw }); islamToast(context, t("It is on the list of Bazaar", "বাজারের ফর্দে যোগ হয়েছে")) } })
    if (name) KAskText(t("Name", "নাম"), own, if (book) t("My first book", "আমার প্রথম বই") else t("Soybean oil 2 L", "সয়াবিন তেল ২ লিটার"), max = 80, onClose = { name = false }) { CodeStore.nameGoods(context, c.raw, it) }
    if (price) PriceAsk(c.raw) { price = false }
    bin?.let { p -> KAsk(t("Delete this price?", "এই দামটা মুছবেন?"), (p.shop.ifEmpty { t("No shop written", "দোকান লেখা নেই") }) + ", " + money(p.price, bn), t("Delete", "মুছুন"), true, { bin = null }) { CodeStore.removePrice(context, p.id); Undo.say(t("The price was deleted", "দামটা মুছে গেছে")) { CodeStore.bring(context, p) } } }
}

/** The prices as a line with a dot for each (M5). */
@Composable
private fun PriceChart(list: List<PriceLine>) {
    val bn = calBn
    val measure = rememberTextMeasurer()
    val blue = Kc.blue
    val ink = Kc.ink
    val card = Kc.card
    Canvas(Modifier.fillMaxWidth().height(76.dp)) {
        val v = list.map { it.price.toDouble() }
        val low = v.min()
        val room = (v.max() - low).takeIf { it > 0 } ?: 1.0
        val x0 = size.width * 0.1f
        val gap = size.width * 0.8f / (v.size - 1)
        val p = v.mapIndexed { i, x -> Offset(x0 + gap * i, (56f - 32f * ((x - low) / room).toFloat()).dp.toPx()) }
        val line = Path().apply { p.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
        drawPath(Path().apply { addPath(line); lineTo(p.last().x, 70.dp.toPx()); lineTo(p.first().x, 70.dp.toPx()); close() }, blue.copy(alpha = 0.07f))
        drawPath(line, blue, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        p.forEachIndexed { i, o ->
            drawCircle(blue, 5.75.dp.toPx(), o)
            drawCircle(card, 3.25.dp.toPx(), o)
            val w = measure.measure(money(list[i].price, bn), TextStyle(color = ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            drawText(w, topLeft = Offset((o.x - w.size.width / 2f).coerceIn(0f, maxOf(0f, size.width - w.size.width)), (o.y - 8.dp.toPx() - w.size.height).coerceAtLeast(-3.dp.toPx())))
        }
    }
}

@Composable
private fun PriceAsk(code: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val last = CodeStore.pricesOf(code).lastOrNull()
    var price by remember { mutableStateOf("") }
    var shop by remember { mutableStateOf("") }
    var day by remember { mutableStateOf(LocalDate.now()) }
    var dates by remember { mutableStateOf(false) }
    val shops = CodeStore.prices.map { it.shop }.filter { it.isNotEmpty() }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }.take(3)
    CalDialog(onClose) {
        Tx(t("Write a price", "দাম লিখুন"), 17.0, 600)
        KField(t("Price", "দাম"), price, last?.price?.stripTrailingZeros()?.toPlainString() ?: "380", Modifier.fillMaxWidth(), KeyboardType.Decimal, unit = t("Tk", "টাকা")) { price = it }
        KField(t("Shop", "দোকান"), shop, last?.shop?.ifEmpty { null } ?: t("Rahim Store", "রহিম স্টোর"), Modifier.fillMaxWidth()) { shop = it.take(40) }
        if (shops.isNotEmpty() && shop.isEmpty()) KPicks(shops, -1, 0.0, 12.5) { shop = shops[it] }
        Chosen(t("Day", "দিন"), noteDay(day, bn), false, Modifier.fillMaxWidth()) { dates = true }
        KTwo(gap = 0.0, a = { KBtn(t("Cancel", "বাতিল"), it, white = true, height = 44, size = 14.5, onClick = onClose) }, b = {
            KBtn(t("Save", "সেভ"), it, height = 44, size = 14.5) {
                val v = en(price).toBigDecimalOrNull()
                if (v == null || v.signum() <= 0) islamToast(context, t("Write the price first.", "আগে দামটা লিখুন।")) else { CodeStore.addPrice(context, code, shop, v, day); onClose() }
            }
        })
    }
    if (dates) CalDateDialog(day, { dates = false }) { day = it; dates = false }
}

// ---- all other kinds ----

private fun partsOf(c: ScanCode, bn: Boolean): List<Part> {
    val r = c.read
    fun p(en: String, bnWord: String, k: String) = if (r[k].isEmpty()) null else Part(t(en, bnWord), r[k])
    return when (r.kind) {
        CodeKind.CONTACT -> listOfNotNull(p("Phone", "ফোন", "phone"), p("Email", "ইমেইল", "email"), p("Company", "প্রতিষ্ঠান", "company"), p("Job", "পদবি", "job"), p("Address", "ঠিকানা", "address"), p("Website", "ওয়েবসাইট", "web"), p("Note", "কথা", "note"))
        CodeKind.PHONE -> listOfNotNull(p("Number", "নম্বর", "phone"))
        CodeKind.SMS -> listOfNotNull(p("Number", "নম্বর", "phone"), p("Message", "মেসেজ", "text"))
        CodeKind.EMAIL -> listOfNotNull(p("To", "কার কাছে", "to"), p("Subject", "বিষয়", "subject"), p("Message", "মেসেজ", "text"))
        CodeKind.PLACE -> listOfNotNull(p("Name", "নাম", "name"), Part(t("Position", "অবস্থান"), r["lat"] + ", " + r["lon"]))
        CodeKind.EVENT -> listOfNotNull(CodeDo.eventAt(r["start"])?.let { (d, m) -> Part(t("When", "কখন"), CalText.dateLong(d, bn) + if (m >= 0) ", " + islamTime(m, bn) else "") }, p("Where", "কোথায়", "place"), p("Note", "কথা", "note"))
        CodeKind.APP -> listOfNotNull(p("Package", "প্যাকেজ", "id"))
        CodeKind.MONEY -> listOfNotNull(p("To", "কার নামে", "name"), p("City", "শহর", "city"))
        else -> emptyList()
    }
}

@Composable
private fun OtherPart(c: ScanCode, onMake: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val r = c.read
    val f = codeFace(r.kind)
    KCard(h = 15.0, v = 15.0) {
        Top(c, readAt(c, bn))
        val parts = partsOf(c, bn)
        if (parts.isNotEmpty()) Parts(parts)
        else Box(Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(14.dp)).background(Kc.pale).padding(horizontal = 14.dp, vertical = 11.dp)) { Tx(c.raw, 14.5, line = 22.0) }
    }
    val (word, icon) = when (r.kind) {
        CodeKind.CONTACT -> t("Save in contacts", "কন্টাক্টে সেভ করুন") to Ki.person
        CodeKind.PHONE -> t("Call", "কল করুন") to Ki.phone
        CodeKind.SMS -> t("Write the message", "মেসেজ লিখুন") to Qi.message
        CodeKind.EMAIL -> t("Write the email", "ইমেইল লিখুন") to Qi.mail
        CodeKind.PLACE -> t("Show on the map", "ম্যাপে দেখুন") to Ki.place
        CodeKind.EVENT -> t("Keep in the calendar", "ক্যালেন্ডারে রাখুন") to Qi.calendar
        CodeKind.APP -> t("See it in Play Store", "Play Store-এ দেখুন") to Qi.app
        else -> t("Copy", "কপি") to Ki.copy
    }
    KBtn(word, Modifier.fillMaxWidth().padding(bottom = 9.dp), icon, height = 50) { if (r.kind == CodeKind.MONEY) CodeDo.copy(context, c.raw) else CodeDo.act(context, c) }
    KTwo(
        gap = 11.0,
        a = { m ->
            when (r.kind) {
                CodeKind.CONTACT -> KBtn(t("Call", "কল"), m, Ki.phone, white = true, on = r["phone"].isNotEmpty()) { CodeDo.call(context, r["phone"].substringBefore(", ")) }
                CodeKind.PHONE -> KBtn(t("Save the number", "নম্বর সেভ"), m, Ki.person, white = true) { CodeDo.start(context, android.content.Intent(android.content.Intent.ACTION_INSERT).setType(android.provider.ContactsContract.Contacts.CONTENT_TYPE).putExtra(android.provider.ContactsContract.Intents.Insert.PHONE, r["phone"]), t("No contacts app found.", "কন্টাক্টের অ্যাপ পাওয়া যায়নি।")) }
                CodeKind.TEXT -> KBtn(t("Search", "খুঁজুন"), m, Ki.search, white = true) { context.openUrl(CODE_SITES[CodeStore.set.site.coerceIn(0, CODE_SITES.size - 1)].second + android.net.Uri.encode(c.raw.take(300))) }
                CodeKind.MONEY -> KBtn(t("Share", "শেয়ার"), m, Ki.share, white = true) { shareText(context, c.raw) }
                else -> KBtn(t("Copy", "কপি"), m, Ki.copy, white = true) { CodeDo.copy(context, partsOf(c, bn).joinToString("\n") { it.name + ": " + it.value }.ifEmpty { c.raw }) }
            }
        },
        b = { MoreButton(c, it, share = r.kind != CodeKind.MONEY, onMake = onMake, onGone = onBack) },
    )
    val say = when (r.kind) {
        CodeKind.MONEY -> t("Scan this with the app of your bank or mobile bank, and look twice at the name before you pay", "এটা আপনার ব্যাংক বা মোবাইল ব্যাংকিং অ্যাপ দিয়ে স্ক্যান করুন, টাকা দেওয়ার আগে নামটা দুবার দেখুন")
        CodeKind.APP -> t("Install apps only from Play Store", "অ্যাপ শুধু Play Store থেকেই নামান")
        CodeKind.SMS, CodeKind.PHONE -> t("Nothing is sent or called before you press the button there", "সেখানে বোতাম না চাপলে কল বা মেসেজ যাবে না")
        else -> ""
    }
    if (say.isNotEmpty()) Tx(say, 12.5, color = Kc.muted, line = 18.0, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}
