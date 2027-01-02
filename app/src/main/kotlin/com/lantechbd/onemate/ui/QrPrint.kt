package com.lantechbd.onemate.ui

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.CodeStore
import com.lantechbd.onemate.data.Geo
import com.lantechbd.onemate.data.MadeCode
import com.lantechbd.onemate.engine.Art
import com.lantechbd.onemate.engine.QrMake
import com.lantechbd.onemate.engine.StickerSheet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples N8 and N9): sheets of stickers, a code for each line of a list, and the codes made so far.
// ---------------------------------------------------------------------------------------------

private fun prefs(context: Context) = context.getSharedPreferences("onemate_codes", Context.MODE_PRIVATE)

/** How the sheet was set last time. [count] 0 = the whole page. [whole] = with the frame and its words. */
private class SheetSet(context: Context) {
    private val p = prefs(context)
    private val s = com.lantechbd.onemate.engine.SavedCells(p.getString("sheet", "") ?: "")
    var page by mutableStateOf(s.int(0))
    var side by mutableStateOf(s.num(1, 40.0))
    var gap by mutableStateOf(s.num(2, 3.0))
    var count by mutableStateOf(s.int(3))
    var cut by mutableStateOf(s.on(4, true))
    var name by mutableStateOf(s.on(5))
    var whole by mutableStateOf(s.on(6))
    fun keep() { p.edit().putString("sheet", com.lantechbd.onemate.engine.SavedRow.row(page, side, gap, count, cut, name, whole)).apply() }
}

private val PAGES = listOf("A4" to (210.0 to 297.0), "A5" to (148.0 to 210.0), "Letter" to (215.9 to 279.4), "Legal" to (215.9 to 355.6), "A3" to (297.0 to 420.0))

@Composable
internal fun ColumnScope.PrintTab(shown: Shown, onList: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bn = calBn
    val set = remember { SheetSet(context) }
    var own by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val (pw, ph) = PAGES[set.page].second
    val sheet = StickerSheet(pw, ph, set.side, set.side, set.gap)
    val some = if (set.count in 1 until sheet.count) set.count else sheet.count
    val art = if (set.whole) shown.full else shown.bare
    KCard(h = 14.0, v = 14.0) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.clip(RoundedCornerShape(14.dp)).background(if (WhiteLook.on) Color(0xFFEEF1F5) else Kc.field).padding(11.dp)) { SheetPicture(sheet, some, art, set.cut, pw, ph, shown.demo) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Tx(if (bn) dg(some, true) + "টি" else some.toString(), 31.0, 600, Kc.blue, line = 40.0, lines = 1)
                Tx(t("stickers on one page", "স্টিকার এক পাতায়"), 13.0, color = Kc.muted, line = 19.0, align = TextAlign.Center)
                Gap(12.0)
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Kc.pale).padding(horizontal = 5.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    val rows = (some + sheet.cols.coerceAtLeast(1) - 1) / sheet.cols.coerceAtLeast(1)
                    Tx(if (sheet.count == 0) t("Too large for this page", "এই পাতায় ধরে না") else if (bn) "${dg(rows, true)} সারি\nপ্রতি সারিতে ${dg(sheet.cols, true)}টি" else "$rows rows\n${sheet.cols} in each row", 12.5, line = 19.0, align = TextAlign.Center)
                }
            }
        }
    }
    val cm = { v: Double -> java.math.BigDecimal(v / 10.0).setScale(1, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() }
    KTwo(
        a = { m -> KDrop(t("Page", "পাতা"), PAGES.map { (n, s) -> Opt(n, dg(cm(s.first), bn) + " × " + dg(cm(s.second), bn) + if (bn) " সেমি" else " cm", Ki.note) }, set.page, m, Ki.note) { set.page = it; set.keep() } },
        b = { m ->
            val sides = listOf(20.0, 25.0, 30.0, 40.0, 50.0, 60.0, 80.0, 100.0)
            SheetDrop(t("Sticker", "স্টিকার"), dg(cm(set.side), bn) + " × " + dg(cm(set.side), bn) + if (bn) " সেমি" else " cm", Qi.ruler, m, width = 236.dp) { close ->
                KOptions(sides.map { Opt(dg(cm(it), bn) + " × " + dg(cm(it), bn) + if (bn) " সেমি" else " cm") } + Opt(t("Own size", "নিজের মাপ")), sides.indexOf(set.side).let { if (it < 0) sides.size else it }) { i -> close(); if (i < sides.size) { set.side = sides[i]; set.keep() } else own = "side" }
                KOptions(listOf(Opt(t("Only the code", "শুধু কোড"), head = t("ON THE STICKER", "স্টিকারে থাকবে")), Opt(t("With its frame and words", "ফ্রেম ও লেখাসহ"))), if (set.whole) 1 else 0) { i -> close(); set.whole = i == 1; set.keep() }
            }
        },
    )
    KTwo(
        a = { m -> val g = listOf(0.0, 2.0, 3.0, 5.0, 10.0); KDrop(t("Room between", "মাঝে ফাঁক"), g.map { Opt(if (it == 0.0) t("None", "নেই") else lengthWord(it * 10, 1, bn)) }, g.indexOf(set.gap).coerceAtLeast(0), m, Qi.dots) { set.gap = g[it]; set.keep() } },
        b = { m ->
            val n = listOf(0, 1, 6, 12)
            KDrop(t("How many", "কয়টি"), n.map { Opt(if (it == 0) t("Whole page", "পুরো পাতা") else if (bn) dg(it, true) + "টি" else it.toString()) } + Opt(t("Own number", "নিজে লিখুন")), n.indexOf(set.count).let { if (it < 0) n.size else it }, m, Ki.list, value = if (set.count == 0) null else if (bn) dg(set.count, true) + "টি" else set.count.toString()) { i -> if (i < n.size) { set.count = n[i]; set.keep() } else own = "count" }
        },
    )
    KCard(h = 15.0, v = 3.0) {
        KSwitchRow(t("Lines to cut along", "কাটার দাগ"), t("Easy to cut with scissors", "কাঁচি দিয়ে কাটতে সুবিধা"), set.cut, line = false) { set.cut = it; set.keep() }
        KSwitchRow(t("Name below", "নিচে নাম লেখা"), "", set.name) { set.name = it; set.keep() }
    }
    KCard(h = 14.0, v = 3.0) { KRow(t("A code for each line of a list", "তালিকা থেকে আলাদা QR"), t("One on each line, up to 200 at a time", "প্রতি লাইনে একটি, একবারে ২০০টি পর্যন্ত"), Ki.list, Kc.violet, line = false, onClick = onList) }
    fun make(print: Boolean) {
        if (shown.demo) { askFirst(context); return }
        if (art == null || busy || sheet.count == 0) return
        busy = true
        scope.launch {
            try {
                val pdf = withContext(Dispatchers.Default) { ArtDraw.sheets(context, List(some) { art }, pw, ph, set.side, set.side, sheet.places(), set.cut, if (set.name) List(some) { shown.title } else emptyList()) }
                CodeStore.keep(context, shown.title)
                if (print) PrintKit.print(context, "QR", pdf, 1, listOf(0, 1, 2, 3, 4)[set.page])
                else if (ExportKit.saveToDownloads(context, "QR sheet", ExportFormat.PDF, pdf)) islamToast(context, t("Saved in Downloads/OneMate", "Downloads/OneMate-এ রাখা হয়েছে"))
            } finally { busy = false }
        }
    }
    KTwo(gap = 4.0, a = { KBtn(t("Save PDF", "PDF সেভ"), it, Ki.note, height = 50) { make(false) } }, b = { KBtn(t("Print", "প্রিন্ট"), it, Ki.print, white = true, height = 50) { make(true) } })
    if (own == "side") KAskText(t("Side of the sticker in cm", "স্টিকারের মাপ, সেমি"), "", cm(set.side), t("Side", "এক পাশ"), KeyboardType.Decimal, 5, { own = "" }) { v -> v.toDoubleOrNull()?.let { set.side = (it * 10).coerceIn(10.0, 400.0); set.keep() } }
    if (own == "count") KAskText(t("How many stickers", "কয়টি স্টিকার"), "", "8", t("Number", "সংখ্যা"), KeyboardType.Number, 4, { own = "" }) { v -> v.toIntOrNull()?.let { set.count = it.coerceIn(1, 2000); set.keep() } }
}

/** The page in small, each sticker in its real place. */
@Composable
private fun SheetPicture(sheet: StickerSheet, some: Int, art: Art?, cut: Boolean, pw: Double, ph: Double, demo: Boolean) {
    val k = minOf(166.0 / pw, 235.0 / ph)
    val dash = Color(0xFFC3C8D0)
    Box(Modifier.size(width = (pw * k).dp, height = (ph * k).dp).shadow(3.dp, RoundedCornerShape(3.dp)).clip(RoundedCornerShape(3.dp)).background(Color.White)) {
        if (art != null) sheet.places().take(some).forEach { (x, y) ->
            Box(
                Modifier.offset(x = (x * k).dp, y = (y * k).dp).size(width = (sheet.cellW * k).dp, height = (sheet.cellH * k).dp)
                    .then(if (cut) Modifier.drawBehind { drawRoundRect(dash, cornerRadius = CornerRadius(3.dp.toPx()), style = Stroke(0.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.2.dp.toPx(), 1.8.dp.toPx())))) } else Modifier).padding((if (cut) 1.8 else 0.4).dp),
                contentAlignment = Alignment.Center,
            ) { val room = minOf(sheet.cellW * k, sheet.cellH * k) - if (cut) 3.6 else 0.8; val s = minOf(room / art.w, room / art.h); ArtView(art, Modifier.size(width = (art.w * s).dp, height = (art.h * s).dp).faint(demo)) }
        }
    }
}

// ---- a list ----

/** One code for each line: a list of goods, tables, rooms or links; "name = text" gives the sticker its own name. */
@Composable
internal fun ListPage(shown: Shown, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bn = calBn
    val set = remember { SheetSet(context) }
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val demo = if (bn) "টেবিল ১\nটেবিল ২\nটেবিল ৩" else "Table 1\nTable 2\nTable 3"
    val all = text.ifBlank { demo }.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
    val lines = all.take(200)
    val pairs = lines.map { l -> if (" = " in l) l.substringBefore(" = ").trim() to l.substringAfter(" = ").trim() else l to l }.filter { it.second.isNotEmpty() }
    val (pw, ph) = PAGES[set.page].second
    val sheet = StickerSheet(pw, ph, set.side, set.side, set.gap)
    val kind = if (pairs.all { "://" in it.second || it.second.startsWith("www.") }) QrMake.WEB else QrMake.TEXT
    fun art(s: String): Art? = drawCode(if (shown.bars) QrMake.STORE else kind, s, CodeStore.look.copy(date = false, address = false), false, bn, s).let { if (set.whole) it.full else it.bare }
    KPage(t("Codes from a list", "তালিকা থেকে QR"), onBack) {
        Gap(6.0)
        KCard(h = 13.0, v = 13.0) {
            KField(t("One on each line", "প্রতি লাইনে একটি"), text, demo, Modifier.fillMaxWidth(), tall = true) { text = it.take(60_000) }
            Gap(9.0)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                KBtn(t("Paste", "পেস্ট"), Modifier.weight(1f), Qi.paste, height = 44, size = 14.5) { ExportKit.pasteText(context)?.let { text = (if (text.isBlank()) "" else text.trimEnd() + "\n") + it } ?: islamToast(context, t("Nothing has been copied yet.", "কপি করা কিছু নেই।")) }
                KBtn(t("Clear", "মুছুন"), Modifier.weight(1f), Ki.close, white = true, height = 44, size = 14.5) { text = "" }
            }
        }
        KNote(t("Write \"name = text\" to give a sticker its own name", "স্টিকারের আলাদা নাম চাইলে লিখুন: নাম = লেখা"), Ki.edit, Kc.blue, gap = 10.0)
        KCard(h = 14.0, v = 13.0) {
            val pages = if (sheet.count == 0) 0 else (pairs.size + sheet.count - 1) / sheet.count
            Tx(if (bn) "${dg(pairs.size, true)}টি কোড, ${dg(pages, true)} পাতা" else "${pairs.size} codes, $pages pages", 15.0, 600, modifier = Modifier.faint(text.isBlank()))
            if (all.size > 200) Tx(t("Only the first 200 lines are taken", "প্রথম ২০০ লাইন নেওয়া হবে"), 12.5, color = Kc.amber, line = 18.0)
            Gap(11.0)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                pairs.take(3).forEach { (n, s) ->
                    val a = remember(s, CodeStore.look, set.whole) { art(s) }
                    Column(Modifier.weight(1f).faint(text.isBlank()), horizontalAlignment = Alignment.CenterHorizontally) { if (a != null) ArtView(a, Modifier.size(width = 78.dp, height = (78 * a.h / a.w).dp)); Tx(n, 12.0, 500, line = 19.0, lines = 1, align = TextAlign.Center) }
                }
                repeat(3 - pairs.size.coerceAtMost(3)) { Box(Modifier.weight(1f)) }
            }
        }
        fun make(print: Boolean) {
            if (text.isBlank()) { askFirst(context); return }
            if (busy || sheet.count == 0) return
            busy = true
            scope.launch {
                try {
                    val (pdf, pages) = withContext(Dispatchers.Default) {
                        val ready = pairs.mapNotNull { (n, s) -> art(s)?.let { n to it } }
                        ArtDraw.sheets(context, ready.map { it.second }, pw, ph, set.side, set.side, sheet.places(), set.cut, ready.map { it.first }) to (ready.size + sheet.count - 1) / sheet.count
                    }
                    if (print) PrintKit.print(context, "QR list", pdf, pages, set.page) else if (ExportKit.saveToDownloads(context, "QR list", ExportFormat.PDF, pdf)) islamToast(context, t("Saved in Downloads/OneMate", "Downloads/OneMate-এ রাখা হয়েছে"))
                } finally { busy = false }
            }
        }
        KTwo(gap = 10.0, a = { KBtn(if (busy) t("Making", "তৈরি হচ্ছে") else t("Save PDF", "PDF সেভ"), it, Ki.note, height = 50) { make(false) } }, b = { KBtn(t("Print", "প্রিন্ট"), it, Ki.print, white = true, height = 50) { make(true) } })
        KNote(t("Page, sticker size and design are those of the Print and Design tabs", "পাতা, স্টিকারের মাপ আর ডিজাইন ছাপা ও ডিজাইন ট্যাবের মতোই হবে"))
    }
}

// ---- my codes (N9) ----

@Composable
internal fun ColumnScope.MineTab(onEdit: () -> Unit, onDesign: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var only by remember { mutableStateOf(-1) }
    var sort by remember { mutableStateOf(0) }
    var ask by remember { mutableStateOf("") }
    var on by remember { mutableStateOf<MadeCode?>(null) }
    val all = CodeStore.made
    val kinds = CODE_WORDS.filter { w -> all.any { it.kind == w.kind } }
    val list = all.filter { only < 0 || it.kind == only }.let { l -> when (sort) { 1 -> l.sortedBy { it.at }; 2 -> l.sortedBy { it.name.lowercase() }; else -> l.sortedByDescending { it.at } } }
    val every = Opt(if (bn) "সব ${dg(all.size, true)}টি" else "All ${all.size}", icon = Qi.qr)
    KTwo(
        a = { m -> KDrop(t("Kind", "ধরন"), listOf(every) + kinds.map { w -> Opt(w.name, icon = w.icon, ink = w.day(), right = dg(all.count { it.kind == w.kind }, bn)) }, if (only < 0) 0 else kinds.indexOfFirst { it.kind == only } + 1, m, Qi.qr) { only = if (it == 0) -1 else kinds[it - 1].kind } },
        b = { m -> KDrop(t("Order", "সাজান"), opts(t("Newest first", "নতুন আগে"), t("Oldest first", "পুরোনো আগে"), t("By name", "নামে")), sort, m, Ki.sort) { sort = it } },
    )
    // Before the first own code the page shows how it will look
    val demo = all.isEmpty()
    val shownList = if (demo) listOf(
        MadeCode(-1, 0, QrMake.WEB, t("My website", "আমার ওয়েবসাইট"), mapOf("url" to "https://lantechbd.com"), com.lantechbd.onemate.engine.QrLook.READY[1].copy(mark = 0)),
        MadeCode(-2, 0, QrMake.WIFI, t("Home Wi-Fi", "বাসার ওয়াইফাই"), mapOf("name" to "Home-WiFi", "pass" to "sample-pass-27"), com.lantechbd.onemate.engine.QrLook.READY[2].copy(mark = 0)),
    ) else list
    if (demo) Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { DemoTag(); Tx(t("Saved and shared codes come here by themselves", "সেভ বা শেয়ার করা কোড নিজে এখানে আসবে"), 12.5, color = Kc.muted, lines = 1) }
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).faint(demo), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        shownList.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { c -> MineCard(c, Modifier.weight(1f), { if (!demo) { CodeStore.fill(context, c.kind, c.fields); CodeStore.design(context, c.look); onEdit() } }, { if (!demo) on = c }) }
                if (row.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
    KCard(h = 14.0, v = 3.0) {
        KRow(t("A new code with the same design", "একই ডিজাইনে নতুন QR"), t("Change the words, the look stays", "লেখা বদলান, সাজ আগেরটাই"), Ki.copy, Kc.blue, line = false, onClick = { CodeStore.fill(context, CodeStore.kind, emptyMap()); onEdit() })
        KRow(t("Save my design", "আমার ডিজাইন সেভ"), t("Used again with one tap", "পরে এক চাপে বসবে"), Qi.qr, Kc.violet, onClick = { ask = "look" })
    }
    Gap(64.0)
    if (ask == "look") KAskText(t("Name of the design", "ডিজাইনের নাম"), "", t("My shop", "আমার দোকান"), t("Name", "নাম"), onClose = { ask = "" }) { CodeStore.keepLook(context, it); islamToast(context, t("Saved. It stands under More in the Make tab.", "সেভ হয়েছে। তৈরি ট্যাবে \"আরও\" চাপলে পাবেন।")) }
    on?.let { c ->
        val word = codeWord(c.kind)
        CalDialog({ on = null }) {
            Tx(c.name, 17.0, 600, lines = 1)
            Tx(word.name, 13.0, color = Kc.muted)
            Column(Modifier.fillMaxWidth()) {
                KRow(t("Edit", "বদলান"), "", Ki.edit, line = false, onClick = { on = null; CodeStore.fill(context, c.kind, c.fields); CodeStore.design(context, c.look); onEdit() })
                KRow(t("Change the design", "ডিজাইন বদলান"), "", Qi.drop, Kc.violet, onClick = { on = null; CodeStore.fill(context, c.kind, c.fields); CodeStore.design(context, c.look); onDesign() })
                KRow(t("Change the name", "নাম বদলান"), "", Ki.text, Kc.ink, onClick = { ask = "name" })
                KRow(t("Delete", "মুছুন"), "", Ki.bin, Kc.red, onClick = { on = null; CodeStore.removeMade(context, c.id); Undo.say(t("The code was deleted", "কোডটি মুছে গেছে")) { CodeStore.bring(context, c) } }) {}
            }
        }
        if (ask == "name") KAskText(t("Name", "নাম"), c.name, t("My website", "আমার ওয়েবসাইট"), onClose = { ask = ""; on = null }) { CodeStore.rename(context, c.id, it) }
    }
}

@Composable
private fun MineCard(c: MadeCode, modifier: Modifier, onEdit: () -> Unit, onMenu: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bn = calBn
    val s = remember(c, bn) { drawCode(c.kind, CodeStore.payload(c.kind, c.fields), c.look, false, bn, c.name) }
    Column(modifier.kBox(18).combinedClickable(onLongClick = onMenu, onClick = onMenu).padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 11.dp)) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (WhiteLook.on) Color(0xFFF6F8FB) else Color.White).padding(vertical = 15.dp).height(96.dp), contentAlignment = Alignment.Center) { s.bare?.let { ArtView(it, Modifier.size(width = if (s.bars) 120.dp else 96.dp, height = if (s.bars) (120 * it.h / it.w).dp else 96.dp)) } }
        Tx(c.name, 14.0, 600, line = 20.0, lines = 1, modifier = Modifier.padding(top = 10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Tx(codeWord(c.kind).let { w -> if (w.kind == QrMake.PLACE) t("Map", "ম্যাপ") else w.name }, 12.0, color = Kc.muted, line = 18.0, lines = 1, modifier = Modifier.weight(1f))
            Box(Modifier.clip(RoundedCornerShape(7.dp)).clickable(onClick = onEdit).padding(horizontal = 5.5.dp, vertical = 1.dp)) { SvgIcon(Ki.edit, 16.dp, Kc.blue, 1.9f) }
            Box(Modifier.clip(RoundedCornerShape(7.dp)).clickable {
                s.full?.let { a -> if (c.id > 0) scope.launch { val data = withContext(Dispatchers.Default) { ArtDraw.bytes(context, a, listOf(ExportFormat.PNG, ExportFormat.JPG, ExportFormat.SVG, ExportFormat.PDF)[c.look.format], s.mm, if (s.bars) 600 else c.look.dpi) }; ExportKit.share(context, "QR " + c.name, listOf(ExportFormat.PNG, ExportFormat.JPG, ExportFormat.SVG, ExportFormat.PDF)[c.look.format], data) } }
            }.padding(start = 5.5.dp, top = 1.dp, bottom = 1.dp)) { SvgIcon(Ki.share, 16.dp, Kc.blue, 1.9f) }
        }
    }
}

// ---- the exact place ----

internal class HereFind(val busy: Boolean, val start: () -> Unit)

/** The place of the phone as exactly as it can; the question for it comes only when the button is pressed. */
@Composable
internal fun rememberHere(onPlace: (Double, Double) -> Unit): HereFind {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val nowhere = { islamToast(context, t("The place was not found. Switch Location on and try again.", "জায়গা পাওয়া গেল না। লোকেশন চালু করে আবার চেষ্টা করুন।")) }
    fun look() {
        if (busy) return
        busy = true
        scope.launch { try { val at = Geo.exact(context); if (at == null) nowhere() else onPlace(at.latitude, at.longitude) } catch (ex: CancellationException) { throw ex } catch (ex: Exception) { nowhere() } finally { busy = false } }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { got -> if (got.values.any { it }) look() else islamToast(context, t("Without the permission the place cannot be found.", "অনুমতি ছাড়া জায়গা জানা যায় না।")) }
    return HereFind(busy) { if (Geo.hasPrecise(context) || Geo.hasPermission(context)) look() else ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
}
