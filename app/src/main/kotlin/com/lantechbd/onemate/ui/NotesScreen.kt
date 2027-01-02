package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.NoteStore
import com.lantechbd.onemate.engine.NoteBlock
import com.lantechbd.onemate.engine.NoteDoc
import com.lantechbd.onemate.engine.NoteFolder
import com.lantechbd.onemate.engine.NoteKind
import com.lantechbd.onemate.engine.NoteSum
import com.lantechbd.onemate.engine.NoteTemplates
import com.lantechbd.onemate.engine.NoteText
import com.lantechbd.onemate.engine.NumberWords
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples OneMate-454-K1, K2, K7, K8): the Notes page: counts, folders, pinned and recent notes, the search, a new note, the bin.
// ---------------------------------------------------------------------------------------------

internal object Ni {
    val text = listOf("M5 6h14M12 6v13M9 19h6")
    val check = listOf("M4 5h6v6H4z", "M5.5 8l1.2 1.2L9 7", "M13 8h7M4 15h6v5H4zM13 17.5h7")
    val calc = listOf("M6 3h12v18H6z", "M9 6.5h6M9 11h.01M12 11h.01M15 11h.01M9 14h.01M12 14h.01M15 14h.01M9 17h.01M12 17h.01M15 17h.01")
    val book = listOf("M4 5c3-1 6-1 8 1 2-2 5-2 8-1v13c-3-1-6-1-8 1-2-2-5-2-8-1zM12 6v13")
    val people = listOf("M9 5a3 3 0 1 0 .01 0", "M3 19c0-4 3-6 6-6s6 2 6 6", "M16 6a3 3 0 0 1 0 6M17.5 13.5c2 .8 3.5 2.5 3.5 5.5")
    val cash = listOf("M4 8h15v11H4z", "M4 8l12-4v4", "M9.5 11v5M7 13.5h5M15 13.5h1.5")
    val bag = listOf("M5 8h14v12H5z", "M9 8V5h6v3M5 13h14")
    val pill = listOf("M8 4h8v4H8z", "M7 8h10v12H7z", "M12 11.5v5M9.5 14h5")
    val cart = listOf("M3 9h18l-2 11H5z", "M8 9l3-6M16 9l-3-6", "M9 13v3M15 13v3")
    val file = listOf("M6 3h8l4 4v14H6z", "M14 3v4h4M9 12h6M9 16h6")
    val bell = Ki.bell
    val undo = listOf("M9 7L4 12l5 5", "M4 12h10a5 5 0 0 1 5 5v1")
    val redo = listOf("M15 7l5 5-5 5", "M20 12H10a5 5 0 0 0-5 5v1")
    val list = Ki.list
}

internal fun noteInk(i: Int): Color = listOf(Kc.blue, Kc.green, Kc.amber, Kc.violet, Kc.teal, Kc.pink, Kc.red)[Math.floorMod(i, 7)]
internal fun folderOf(id: Int): NoteFolder? = NoteStore.folders.firstOrNull { it.id == id }
internal fun folderName(f: NoteFolder?, bn: Boolean = calBn): String = when {
    f == null -> if (bn) "অন্যান্য" else "Other"
    f.name.isNotEmpty() -> f.name
    else -> when (f.id) { 1 -> if (bn) "কাজ" else "Work"; 2 -> if (bn) "বাড়ি" else "Home"; 3 -> if (bn) "হিসাব" else "Money"; 4 -> if (bn) "পড়া" else "Study"; else -> if (bn) "ফোল্ডার" else "Folder" }
}
internal fun folderInk(f: NoteFolder?): Color = if (f == null) Kc.faint else noteInk(f.ink)

private fun dayOf(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
private fun minuteOf(ms: Long): Int = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).let { it.hour * 60 + it.minute }

/** "আজ", "গতকাল", "২৮ ডিসেম্বর"; the year only when it is another one. */
internal fun noteDay(d: LocalDate, bn: Boolean): String {
    val now = LocalDate.now()
    return when (ChronoUnit.DAYS.between(now, d)) {
        0L -> if (bn) "আজ" else "Today"
        1L -> if (bn) "কাল" else "Tomorrow"
        -1L -> if (bn) "গতকাল" else "Yesterday"
        in 2L..6L -> CalText.dayName(d.dayOfWeek.value, bn)
        else -> if (d.year == now.year || d.isAfter(now.minusMonths(6))) dg(d.dayOfMonth, bn) + " " + CalText.month(d.monthValue, bn) else CalText.dateOnly(d, bn)
    }
}
/** "কাল সকাল ১০:০০". */
internal fun noteWhen(ms: Long, bn: Boolean): String = noteDay(dayOf(ms), bn) + " " + islamTime(minuteOf(ms), bn)
/** "আজ ১১:২৪", the time of the last change. */
internal fun noteChanged(ms: Long, bn: Boolean): String = dayOf(ms).let { d -> if (d == LocalDate.now()) noteDay(d, bn) + " " + islamClock(minuteOf(ms), bn) else noteDay(d, bn) }

/** A sum with commas and, when there are some, two places. */
internal fun money(v: BigDecimal, bn: Boolean, short: Boolean = false): String {
    val whole = short || v.stripTrailingZeros().scale() <= 0
    val s = (if (whole) v.setScale(0, java.math.RoundingMode.DOWN) else v.setScale(2, java.math.RoundingMode.HALF_UP)).abs().toPlainString()
    return (if (v.signum() < 0) "− " else "") + NumberWords.group(s, bn)
}

@Composable
internal fun NotesScreen(insertText: String = "", onCash: ((BigDecimal, String) -> Unit)? = null, onBack: () -> Unit) {
    val context = LocalContext.current
    remember { NoteStore.ensure(context); NoteStore.renew(context); true }
    ReportResult(null)
    val gate = rememberPinGate()
    val nav = rememberKNav("list", setOf("new"))
    var edit by remember { mutableStateOf<NoteEdit?>(null) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(0) }
    var folder by remember { mutableStateOf(0) }
    val back: () -> Unit = { if (!nav.back()) onBack() }
    fun open(n: NoteDoc) { edit = NoteEdit(n); nav.go("edit") }
    fun tryOpen(n: NoteDoc) { if (n.locked) gate.require(hard = false, say = t("Unlock to open the note", "নোট খুলতে আনলক করুন")) { open(n) } else open(n) }
    /** A new note takes the place of the page where it was chosen. */
    fun start(n: NoteDoc) { val now = System.currentTimeMillis(); edit = NoteEdit(n.copy(id = NoteStore.newId(), made = now, changed = now, folder = if (folder > 0) folder else n.folder), keep = n.photos.isNotEmpty() || n.blocks.any { it.kind == NoteKind.TEXT && it.text.isNotBlank() }); if (nav.at == "new") nav.swap("edit") else nav.go("edit") }
    LaunchedEffect(NoteStore.openAsked) { val id = NoteStore.openAsked; if (id != 0L) { NoteStore.openAsked = 0L; NoteStore.note(id)?.takeIf { it.gone == 0L }?.let { tryOpen(it) } } }
    val e = edit
    when {
        nav.at == "new" -> NewPage({ start(it) }, { open(it) }, back)
        nav.at == "bin" -> BinPage(back)
        nav.at == "locked" -> LockedPage({ open(it) }, back)
        nav.at == "edit" && e != null -> NoteEditor(e, insertText, onCash, { nav.go("menu") }, back)
        nav.at == "menu" && e != null -> NoteMenu(e, gate, { nav.go("olds") }, { nav.back(); nav.back() }, back)
        nav.at == "olds" && e != null -> NoteOlds(e, { nav.back(); nav.back() }, back)
        else -> ListPage(
            query, { query = it }, filter, { filter = it }, folder, { folder = it }, { tryOpen(it) }, { nav.go(it) },
            { gate.require(hard = false, say = t("Unlock to open the notes", "নোট খুলতে আনলক করুন")) { val all = NoteStore.live.filter { it.locked }; if (all.size == 1) open(all[0]) else nav.go("locked") } },
            { if (query.isNotEmpty() || filter > 0) { query = ""; filter = 0 } else onBack() },
        )
    }
    androidx.activity.compose.BackHandler(enabled = nav.at == "list" && (query.isNotEmpty() || filter > 0)) { query = ""; filter = 0 }
    PinGateDialogs(gate)
}

// ---- K1, K7, K8 ----

private fun sorted(l: List<NoteDoc>, by: Int): List<NoteDoc> = when (by) {
    1 -> l.sortedBy { it.changed }
    2 -> l.sortedBy { it.title.ifBlank { NoteText.body(it) }.lowercase() }
    3 -> { val now = System.currentTimeMillis(); l.sortedWith(compareBy<NoteDoc> { if (it.remind > now) it.remind else Long.MAX_VALUE }.thenByDescending { it.changed }) }
    else -> l.sortedByDescending { it.changed }
}
private fun sortNames(): List<String> = listOf(t("Newest first", "নতুন আগে"), t("Oldest first", "পুরোনো আগে"), t("By name", "নাম ধরে"), t("By reminder", "রিমাইন্ডার ধরে"))

@Composable
private fun ListPage(
    query: String, onQuery: (String) -> Unit, filter: Int, onFilter: (Int) -> Unit, folder: Int, onFolder: (Int) -> Unit, onOpen: (NoteDoc) -> Unit, go: (String) -> Unit, onLocked: () -> Unit, onBack: () -> Unit,
) {
    val context = LocalContext.current
    val bn = calBn
    val all = NoteStore.live
    val demo = all.isEmpty()
    var folders by remember { mutableStateOf(false) }
    val field = remember { FocusRequester() }
    val voice = rememberVoice { onQuery(it.take(40)) }
    val find = query.isNotBlank() || filter > 0
    KPage(
        t("Notes", "নোট"), onBack, onSearch = { try { field.requestFocus() } catch (ex: Exception) { } }, help = toolHelp("notebook"),
        more = listOf(HeaderAction(t("Folders", "ফোল্ডার"), Ki.folder) { folders = true }, HeaderAction(t("Recycle Bin", "রিসাইকেল বিন"), Ki.bin) { go("bin") }),
        over = { KFab(modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 22.dp)) { go("new") } },
    ) {
        KSearch(query, t("Search notes, tasks, words", "নোট, কাজ বা লেখা খুঁজুন"), right = if (query.isNotEmpty()) null else ({ Box(Modifier.size(34.dp).clip(CircleShape).background(Kc.blueBg).clickable(onClick = voice), contentAlignment = Alignment.Center) { SvgIcon(Ki.mic, 18.dp, Kc.blue, 2f) } }), focus = field) { onQuery(it.take(40)) }
        if (find) FoundPart(query, onQuery, filter, onFilter, all, onOpen)
        else {
            val today = LocalDate.now()
            KCard(h = 6.0, v = 12.0) {
                Row(Modifier.fillMaxWidth()) {
                    Count(Ni.file, Kc.blue, if (demo) 24 else all.size, t("Notes", "নোট"), demo) { onFolder(0) }
                    Count(Ni.check, Kc.amber, if (demo) 5 else all.filter { !it.locked }.sumOf { n -> n.tasks.count { !it.done } }, t("Tasks left", "কাজ বাকি"), demo) { onFilter(3) }
                    Count(Ni.bell, Kc.red, if (demo) 2 else all.count { it.remind > 0L && dayOf(it.remind) == today }, t("Due today", "আজ রিমাইন্ডার"), demo) { onFilter(4) }
                }
            }
            val fs = NoteStore.folders
            val sizes = if (demo) listOf(8, 6, 5, 3) else fs.map { f -> all.count { it.folder == f.id } }
            val at = fs.indexOfFirst { it.id == folder } + 1
            KChips(listOf(KChip(t("All ", "সব ") + dg(if (demo) 24 else all.size, bn))) + fs.mapIndexed { i, f -> KChip(folderName(f, bn) + " " + dg(sizes.getOrElse(i) { 0 }, bn), dot = folderInk(f)) } + KChip(t("Folder", "ফোল্ডার"), Ki.plus, Kc.blue), at) { if (it == fs.size + 1) folders = true else onFolder(if (it == 0) 0 else fs[it - 1].id) }
            val shown = sorted(if (demo) demoNotes(bn) else if (folder > 0) all.filter { it.folder == folder } else all, if (demo) 9 else NoteStore.sort)
            val locked = shown.filter { it.locked }
            val open = shown.filter { !it.locked }
            val pinned = open.filter { it.pinned }
            val rest = open.filter { !it.pinned }
            val click: (NoteDoc) -> Unit = { if (demo) go("new") else onOpen(it) }
            if (pinned.isNotEmpty()) {
                ListHead(t("PINNED", "পিন করা"), Ki.pin, demo)
                if (NoteStore.grid) pinned.chunked(2).forEachIndexed { r, two ->
                    Row(Modifier.fillMaxWidth().padding(bottom = if (r < (pinned.size - 1) / 2) 10.dp else 12.dp).then(if (two.size == 2) Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Max) else Modifier), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        two.forEach { NoteCard(it, demo, Modifier.weight(1f).then(if (two.size == 2) Modifier.fillMaxHeight() else Modifier), true, click) }
                        if (two.size == 1) Box(Modifier.weight(1f))
                    }
                } else Column(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { pinned.forEach { NoteCard(it, demo, Modifier.fillMaxWidth(), true, click) } }
            }
            if (rest.isNotEmpty()) {
                if (pinned.isEmpty()) ListHead(t("ALL NOTES", "সব নোট"), null, demo) else KHead(t("RECENT", "সাম্প্রতিক"))
                rest.forEach { n -> NoteCard(n, demo, Modifier.fillMaxWidth(), false, click); Gap(10.0) }
            }
            if (locked.isNotEmpty() || demo) Column(Modifier.fillMaxWidth().faint(demo).kBox(18).clickable { if (demo) go("new") else onLocked() }.padding(horizontal = 13.dp, vertical = 12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KIconBox(Ki.lock, Kc.violet, Kc.violetBg, 40, 13)
                    Column(Modifier.weight(1f)) {
                        Tx(if (locked.size > 1) t("Locked notes, ", "তালা দেওয়া নোট, ") + dg(locked.size, bn) + (if (bn) "টি" else "") else t("Locked note", "তালা দেওয়া নোট"), 15.0, 600, line = 21.0, lines = 1)
                        Tx(t("Open with fingerprint or PIN", "আঙুলের ছাপ বা পিন দিয়ে খুলুন"), 12.5, color = Kc.muted, line = 18.0, lines = 1)
                    }
                    SvgIcon(Ki.right, 16.dp, Kc.faint, 2.2f)
                }
            }
            if (!demo && shown.isEmpty()) Tx(t("No notes in this folder yet. Tap + to write one.", "এই ফোল্ডারে এখনো নোট নেই। লিখতে + চাপুন।"), 13.0, color = Kc.muted, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 26.dp))
            Gap(70.0)
        }
    }
    if (folders) FolderDialog { folders = false; if (folder > 0 && folderOf(folder) == null) onFolder(0) }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Count(icon: List<String>, ink: Color, n: Int, name: String, demo: Boolean, onClick: () -> Unit) {
    Column(Modifier.weight(1f).faint(demo).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        SvgIcon(icon, 20.dp, ink, 1.9f)
        Tx(dg(n), 18.0, 600, line = 25.0, lines = 1)
        Tx(name, 11.5, color = Kc.muted, line = 17.0, lines = 1)
    }
}

@Composable
private fun ListHead(text: String, icon: List<String>?, demo: Boolean) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    KHead(text, icon = icon, extra = {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (demo) DemoTag()
            Box(Modifier.clip(RoundedCornerShape(6.dp)).clickable { NoteStore.asGrid(context, !NoteStore.grid) }) { SvgIcon(Ki.grid, 17.dp, if (NoteStore.grid) Kc.blue else Kc.muted, 2f) }
            Box {
                Box(Modifier.clip(RoundedCornerShape(6.dp)).clickable { open = true }) { SvgIcon(Ki.sort, 18.dp, if (NoteStore.sort > 0) Kc.blue else Kc.muted, 2f) }
                KSheet(open, { open = false }) { KOptions(sortNames().map { Opt(it) }, NoteStore.sort) { open = false; NoteStore.order(context, it) } }
            }
        }
    })
}

/** A few notes as an example while nothing was written. */
private fun demoNotes(bn: Boolean): List<NoteDoc> {
    val now = System.currentTimeMillis()
    val day = 86_400_000L
    val ten = LocalDate.now().plusDays(1).atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    fun k(s: String, done: Boolean = false) = NoteBlock(NoteKind.TASK, s, done = done)
    fun s(s: String) = NoteBlock(NoteKind.SUM, s)
    return if (bn) listOf(
        NoteDoc(-1, 1, "ঈদের বাজার", listOf(k("সেমাই ৪ প্যাকেট", true), k("চিনি ২ কেজি"), k("গুঁড়া দুধ"), k("তেল", true), k("পেঁয়াজ", true), k("ঘি"), k("চাল"), k("কিশমিশ")), 2, true, changed = now),
        NoteDoc(-2, 2, "ঘরের রং", listOf(s("রং ১২ লিটার × ৪৫০"), s("প্রাইমার ৬ লিটার × ২২০"), s("মিস্ত্রি ৪ দিন × ৯০০"), s("ব্রাশ ও রোলার ৬৫০"), s("ছাড় ৫%")), 3, true, changed = now),
        NoteDoc(-3, 0, "ক্লায়েন্ট মিটিং", listOf(NoteBlock(0, "নতুন ডিজাইনের তিনটি নমুনা দেখাতে হবে, দাম ও সময় ঠিক করতে হবে।")), 1, changed = now, remind = ten),
        NoteDoc(-4, 0, "চারা লাগানোর নিয়ম", listOf(NoteBlock(0, "গর্ত দেড় ফুট, নিচে গোবর সার।")), 2, changed = now - 4 * day),
    ) else listOf(
        NoteDoc(-1, 1, "Eid shopping", listOf(k("Vermicelli", true), k("Sugar, 2 kg"), k("Milk powder"), k("Oil", true), k("Onions", true), k("Ghee"), k("Rice"), k("Raisins")), 2, true, changed = now),
        NoteDoc(-2, 2, "House paint", listOf(s("Paint 12 litres × 450"), s("Primer 6 litres × 220"), s("Painter 4 days × 900"), s("Brush and roller 650"), s("Discount 5%")), 3, true, changed = now),
        NoteDoc(-3, 0, "Client meeting", listOf(NoteBlock(0, "Show three samples of the new design, agree on price and time.")), 1, changed = now, remind = ten),
        NoteDoc(-4, 0, "Planting a sapling", listOf(NoteBlock(0, "Pit 1.5 ft, compost below.")), 2, changed = now - 4 * day),
    )
}

/** What a note shows in the list: some tasks with a bar, the lines of a sum, or its first words; and its photo. */
@Composable
private fun NoteCard(n: NoteDoc, demo: Boolean, modifier: Modifier, pinned: Boolean, onClick: (NoteDoc) -> Unit) {
    val bn = calBn
    val context = LocalContext.current
    val sums = remember(n) { if (n.blocks.any { it.kind == NoteKind.SUM }) NoteSum.whole(n.blocks) else null }
    val tasks = n.tasks
    val done = tasks.count { it.done }
    val isList = n.type == 1 && tasks.isNotEmpty()
    val isSum = !isList && sums != null && sums.count > 0 && (n.type == 2 || n.blocks.none { it.kind == NoteKind.TEXT && it.text.isNotBlank() })
    val title = n.title.ifBlank { NoteText.body(n).lineSequence().firstOrNull { it.isNotBlank() }.orEmpty() }.ifBlank { t("No title", "নাম নেই") }
    val right: Pair<String, Color> = when {
        n.remind > System.currentTimeMillis() -> noteWhen(n.remind, bn) to Kc.red
        isList -> (if (bn) "${dg(done, true)}/${dg(tasks.size, true)} হয়েছে" else "$done of ${tasks.size}") to Kc.muted
        else -> noteDay(dayOf(n.changed), bn) to Kc.muted
    }
    Row(modifier.faint(demo).kBox(18).clickable { onClick(n) }.padding(horizontal = 13.dp, vertical = 12.dp), verticalAlignment = if (pinned) Alignment.Top else Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Tx(title, 15.0, 600, line = 21.0, lines = 1, modifier = Modifier.padding(bottom = 6.dp))
            when {
                isList -> {
                    // One that is ticked, then what is still to do
                    val show = (tasks.filter { it.done }.take(1) + tasks.filter { !it.done }).take(3).ifEmpty { tasks.take(3) }
                    show.forEach { k ->
                        Row(Modifier.fillMaxWidth().height(23.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KTick(k.done, 16, 5)
                            Tx(k.text.trim(), 13.0, color = if (k.done) Kc.faint else Kc.ink, lines = 1, strike = k.done, modifier = Modifier.weight(1f))
                        }
                    }
                    Gap(9.0)
                    KBar(done / tasks.size.toFloat())
                }
                isSum -> {
                    val rows = n.blocks.mapIndexedNotNull { i, b -> if (b.kind != NoteKind.SUM) null else sums!!.rows[i]?.amount?.let { NoteSum.name(b.text).ifBlank { b.text } to it } }
                    val few = if (rows.size <= 3) rows else {
                        val top = rows.sortedByDescending { it.second.abs() }.take(2)
                        rows.filter { it in top } + ((if (bn) "অন্যান্য" else "Other") to rows.filter { it !in top }.fold(BigDecimal.ZERO) { a, b -> a + b.second })
                    }
                    few.forEach { (a, v) -> Row(Modifier.fillMaxWidth().height(23.dp), verticalAlignment = Alignment.CenterVertically) { Tx(a, 13.0, lines = 1, modifier = Modifier.weight(1f)); Tx(money(v, bn, true), 13.0, lines = 1) } }
                    Box(Modifier.fillMaxWidth().padding(top = 5.dp)) { KLine() }
                    Row(Modifier.fillMaxWidth().padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) { Tx(if (sums!!.left) t("Left", "বাকি") else t("Total", "মোট"), 14.0, 600, line = 20.0, modifier = Modifier.weight(1f), lines = 1); Tx(money(sums.total, bn, true), 14.0, 600, Kc.blue, line = 20.0, lines = 1) }
                }
                else -> { val body = NoteText.first(n).let { if (n.title.isBlank()) it.substringAfter('\n', "") else it }.replace('\n', ' ').trim(); if (body.isNotEmpty()) Tx(body, 13.0, color = Kc.soft, line = 20.0, lines = if (pinned) 4 else 2) }
            }
            NoteFoot(n, right.first, right.second)
        }
        if (!pinned) { if (demo && n.id == -4L) Sapling() else n.photos.firstOrNull()?.let { id -> PhotoThumb(id, 62, 13) } }
    }
}

/** The little picture of the example note about planting. */
@Composable
private fun Sapling() {
    androidx.compose.foundation.Canvas(Modifier.size(62.dp).clip(RoundedCornerShape(13.dp))) {
        val u = size.width / 62f
        fun path(d: androidx.compose.ui.graphics.Path.() -> Unit) = androidx.compose.ui.graphics.Path().apply(d)
        drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFCDE9F7), Color(0xFFEAF6E3))))
        drawPath(path { moveTo(0f, 48f * u); quadraticTo(16f * u, 41f * u, 31f * u, 45f * u); quadraticTo(46f * u, 49f * u, 62f * u, 43f * u); lineTo(62f * u, 62f * u); lineTo(0f, 62f * u); close() }, Color(0xFF8A5A3B))
        drawLine(Color(0xFF2E7D32), androidx.compose.ui.geometry.Offset(31f * u, 46f * u), androidx.compose.ui.geometry.Offset(31f * u, 26f * u), 3f * u, androidx.compose.ui.graphics.StrokeCap.Round)
        drawPath(path { moveTo(31f * u, 32f * u); cubicTo(31f * u, 23f * u, 24f * u, 19f * u, 15f * u, 20f * u); cubicTo(15f * u, 29f * u, 22f * u, 33f * u, 31f * u, 32f * u); close() }, Color(0xFF4CAF50))
        drawPath(path { moveTo(31f * u, 28f * u); cubicTo(31f * u, 19f * u, 37f * u, 14f * u, 46f * u, 15f * u); cubicTo(47f * u, 24f * u, 40f * u, 29f * u, 31f * u, 28f * u); close() }, Color(0xFF66BB6A))
    }
}

@Composable
private fun NoteFoot(n: NoteDoc, text: String, ink: Color) {
    Row(Modifier.fillMaxWidth().padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val f = folderOf(n.folder)
        Box(Modifier.size(8.dp).clip(CircleShape).background(folderInk(f)))
        Tx(folderName(f), 11.5, color = Kc.muted, line = 17.0, lines = 1, modifier = Modifier.weight(1f))
        if (ink == Kc.red) SvgIcon(Ni.bell, 12.dp, ink, 2.2f)
        Tx(text, 11.5, if (ink == Kc.red) 600 else 400, ink, line = 17.0, lines = 1)
    }
}

@Composable
internal fun PhotoThumb(id: Long, size: Int, round: Int) {
    val context = LocalContext.current
    val picture = remember(id) { NoteStore.photo(context, id, 240)?.asImageBitmap() }
    if (picture != null) Image(picture, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size.dp).clip(RoundedCornerShape(round.dp)))
}

// ---- K7 ----

@Composable
private fun ColumnScope.FoundPart(query: String, onQuery: (String) -> Unit, filter: Int, onFilter: (Int) -> Unit, all: List<NoteDoc>, onOpen: (NoteDoc) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var open by remember { mutableStateOf(false) }
    KChips(listOf(KChip(t("All", "সব")), KChip(t("With sums", "হিসাব আছে"), Ni.calc, Kc.green), KChip(t("With photos", "ছবি আছে"), Ki.photo, Kc.teal), KChip(t("Tasks left", "কাজ বাকি"), Ni.check, Kc.amber), KChip(t("Reminder", "রিমাইন্ডার"), Ni.bell, Kc.red)), filter) { onFilter(it) }
    val now = System.currentTimeMillis()
    val fits = all.filter { n ->
        when (filter) { 1 -> !n.locked && n.blocks.any { it.kind == NoteKind.SUM && it.text.isNotBlank() }; 2 -> !n.locked && n.photos.isNotEmpty(); 3 -> !n.locked && n.tasks.any { !it.done }; 4 -> n.remind > now || (n.remind > 0L && dayOf(n.remind) == LocalDate.now()); else -> true }
    }
    val hits = sorted(fits, NoteStore.sort).mapNotNull { n -> if (query.isBlank()) n to null else NoteText.find(n, query)?.let { n to it } }
    Row(Modifier.fillMaxWidth()) {
        KHead(if (hits.isEmpty()) t("NOTHING FOUND", "কিছু পাওয়া যায়নি") else if (bn) "${dg(hits.size, true)}টি নোটে পাওয়া গেছে" else "FOUND IN ${hits.size} ${if (hits.size == 1) "NOTE" else "NOTES"}", extra = {
            Box {
                Tx(sortNames()[NoteStore.sort], 13.0, 600, Kc.blue, Modifier.clip(RoundedCornerShape(6.dp)).clickable { open = true }, lines = 1)
                KSheet(open, { open = false }) { KOptions(sortNames().map { Opt(it) }, NoteStore.sort) { open = false; NoteStore.order(context, it) } }
            }
        })
    }
    hits.forEach { (n, h) ->
        Column(Modifier.fillMaxWidth().kBox(18).clickable { if (query.isNotBlank()) NoteStore.searched(context, query); onOpen(n) }.padding(horizontal = 13.dp, vertical = 12.dp)) {
            val title = if (n.locked) t("Locked note", "তালা দেওয়া নোট") else n.title.ifBlank { t("No title", "নাম নেই") }
            KMarked(if (h != null && n.title.isNotBlank()) h.title else title, if (h != null && n.title.isNotBlank()) h.titleAt else emptyList(), 15.0, 600, line = 21.0, lines = 2, modifier = Modifier.padding(bottom = 6.dp))
            val body = h?.text ?: if (n.locked) "" else NoteText.body(n).replace('\n', ' ').take(160)
            if (body.isNotBlank()) KMarked(body, h?.textAt ?: emptyList(), 13.0, color = Kc.soft, line = 20.0, lines = 3)
            val due = n.remind > now
            NoteFoot(n, if (due) noteWhen(n.remind, bn) else noteDay(dayOf(n.changed), bn), if (due) Kc.red else Kc.muted)
        }
        Gap(10.0)
    }
    if (hits.isEmpty()) Tx(t("Try another word, or only its beginning.", "অন্য শব্দ বা শব্দের প্রথম অংশ লিখে দেখুন।"), 13.0, color = Kc.muted, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp))
    val olds = NoteStore.searches.filter { !it.equals(query.trim(), ignoreCase = true) }.take(6)
    if (olds.isNotEmpty()) {
        KHead(t("SEARCHED BEFORE", "আগে যা খুঁজেছেন"), top = 8.0)
        KChips(olds.map { KChip(it, Ki.clock, Kc.muted) }, -1) { onQuery(olds[it]) }
    }
    Gap(64.0)
}

// ---- K2 ----

@Composable
private fun NewPage(onStart: (NoteDoc) -> Unit, onOpen: (NoteDoc) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var photo by remember { mutableStateOf(false) }
    fun withPhoto(b: android.graphics.Bitmap) { val id = NoteStore.keepPhoto(context, b); if (id == 0L) islamToast(context, t("The photo could not be kept.", "ছবিটি রাখা যায়নি।")) else onStart(NoteDoc(0, 0, "", listOf(NoteBlock(NoteKind.PHOTO, photo = id), NoteBlock(NoteKind.TEXT)))) }
    val pick = rememberPhotoPick("note") { withPhoto(it) }
    val voice = rememberVoice { onStart(NoteDoc(0, 0, "", listOf(NoteBlock(NoteKind.TEXT, it)))) }
    KPage(t("New note", "নতুন নোট"), onBack) {
        KHead(t("HOW TO BEGIN", "কীভাবে শুরু করবেন"), top = 10.0)
        fun diary() {
            val title = CalText.dateLong(LocalDate.now(), bn)
            val have = NoteStore.live.firstOrNull { it.title == title && !it.locked }
            if (have != null) onOpen(have) else onStart(NoteDoc(0, 0, title, listOf(NoteBlock(NoteKind.TEXT))))
        }
        val tiles: List<Triple<List<String>, Color, Triple<String, String, () -> Unit>>> = listOf(
            Triple(Ni.text, Kc.blue, Triple(t("Text", "লেখা"), t("A plain note", "সাধারণ নোট")) { onStart(NoteDoc(0, 0, blocks = listOf(NoteBlock(NoteKind.TEXT)))) }),
            Triple(Ni.check, Kc.amber, Triple(t("Task list", "কাজের তালিকা"), t("With ticks", "টিক দেওয়া যায়")) { onStart(NoteDoc(0, 1, blocks = listOf(NoteBlock(NoteKind.TASK)))) }),
            Triple(Ni.calc, Kc.green, Triple(t("Sum", "হিসাব"), t("Adds as you write", "লিখলেই যোগফল")) { onStart(NoteDoc(0, 2, blocks = listOf(NoteBlock(NoteKind.SUM)), folder = 3)) }),
            Triple(Ki.mic, Kc.red, Triple(t("Speak", "মুখে বলুন"), t("It writes for you", "বাংলায় লেখা হবে")) { voice() }),
            Triple(Ki.photo, Kc.teal, Triple(t("Photo", "ছবি"), t("Camera or gallery", "তুলে বা গ্যালারি")) { photo = true }),
            Triple(Ni.book, Kc.violet, Triple(t("Diary", "ডায়েরি"), t("For today", "আজকের দিনের")) { diary() }),
        )
        tiles.chunked(3).forEachIndexed { r, row ->
            Row(Modifier.fillMaxWidth().padding(bottom = if (r == 0) 9.dp else 14.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                row.forEach { (icon, ink, x) ->
                    Column(Modifier.weight(1f).kBox(18).clickable { x.third() }.padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        SvgIcon(icon, 26.dp, ink, 1.8f)
                        Tx(x.first, 13.5, 600, line = 19.0, lines = 1, modifier = Modifier.padding(top = 8.dp))
                        Tx(x.second, 11.5, color = Kc.muted, line = 16.0, lines = 1)
                    }
                }
            }
        }
        KHead(t("READY TO FILL IN", "টেমপ্লেট, শুধু পূরণ করুন"))
        KCard(v = 3.0) {
            val rows: List<Triple<List<String>, Color, Pair<String, String>>> = listOf(
                Triple(Ni.cart, Kc.green, t("Shopping list", "বাজারের ফর্দ") to t("Things, amounts, prices, total", "জিনিস, পরিমাণ, দাম, মোট")), Triple(Ni.people, Kc.blue, t("Meeting", "মিটিং") to t("Who was there, what was agreed, who does what", "কে ছিলেন, কী ঠিক হলো, কার কী কাজ")),
                Triple(Ni.cash, Kc.amber, t("Costs of the month", "মাসের খরচ") to t("Cost by cost, and what is left", "খাত ধরে হিসাব, বাকি কত")), Triple(Ni.bag, Kc.teal, t("Packing for a trip", "ভ্রমণের প্রস্তুতি") to t("What to take, tickets, where to stay", "কী কী নেবেন, টিকিট, থাকার জায়গা")),
                Triple(Ni.book, Kc.violet, t("Study note", "পড়ার নোট") to t("Main points, questions, what to remember", "মূল কথা, প্রশ্ন, মনে রাখার বিষয়")), Triple(Ni.pill, Kc.red, t("Medicines", "ওষুধের তালিকা") to t("Name, when, how many days", "নাম, কখন, কত দিন")),
            )
            rows.forEachIndexed { i, r -> KRow(r.third.first, r.third.second, lead = { SvgIcon(r.first, 22.dp, r.second, 1.8f) }, line = i > 0, pad = 10.5, onClick = { onStart(NoteTemplates.make(i, bn, CalText.month(LocalDate.now().monthValue, bn))) }) }
        }
    }
    if (photo) PhotoAsk(pick) { photo = false }
}

/** Camera or gallery. */
@Composable
internal fun PhotoAsk(pick: PhotoPick, onClose: () -> Unit) {
    CalDialog(onClose) {
        Tx(t("Photo", "ছবি"), 17.0, 600)
        KTwo(gap = 0.0, a = { KBtn(t("Camera", "ক্যামেরা"), it, Ki.camera, height = 48, size = 14.5) { onClose(); pick.camera() } }, b = { KBtn(t("Gallery", "গ্যালারি"), it, Ki.photo, white = true, height = 48, size = 14.5) { onClose(); pick.gallery() } })
    }
}

// ---- folders, locked notes, the bin ----

@Composable
internal fun FolderDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var change by remember { mutableStateOf<NoteFolder?>(null) }
    var drop by remember { mutableStateOf<NoteFolder?>(null) }
    CalDialog(onClose) {
        Tx(t("Folders", "ফোল্ডার"), 17.0, 600)
        Column(Modifier.fillMaxWidth()) {
            NoteStore.folders.forEachIndexed { i, f ->
                KRow(folderName(f, bn), lead = { Box(Modifier.size(12.dp).clip(CircleShape).background(folderInk(f))) }, line = i > 0, pad = 5.0) {
                    Row { KIcon(Ki.edit, Kc.blue, 18) { change = f }; KIcon(Ki.bin, Kc.red, 18) { drop = f } }
                }
            }
        }
        KTwo(gap = 0.0, a = { KBtn(t("New folder", "নতুন ফোল্ডার"), it, Ki.plus, white = true, height = 44, size = 14.0) { change = NoteFolder(0, "", 0) } }, b = { KBtn(t("Done", "ঠিক আছে"), it, height = 44, size = 14.5, onClick = onClose) })
    }
    change?.let { f -> KAskText(if (f.id == 0) t("New folder", "নতুন ফোল্ডার") else t("Name of the folder", "ফোল্ডারের নাম"), if (f.id == 0) "" else folderName(f, bn), t("e.g. Recipes", "যেমন: রান্না"), max = 24, onClose = { change = null }) { NoteStore.folder(context, f.id, it) } }
    drop?.let { f -> KAsk(t("Remove the folder ${folderName(f, false)}?", "${folderName(f, true)} ফোল্ডার সরাবেন?"), t("Its notes stay.", "ভেতরের নোটগুলো থাকবে।"), t("Remove", "সরান"), danger = true, onClose = { drop = null }) { NoteStore.dropFolder(context, f.id) } }
}

@Composable
private fun LockedPage(onOpen: (NoteDoc) -> Unit, onBack: () -> Unit) {
    val bn = calBn
    KPage(t("Locked notes", "তালা দেওয়া নোট"), onBack) {
        Gap(6.0)
        KCard(v = 3.0) { NoteStore.live.filter { it.locked }.sortedByDescending { it.changed }.forEachIndexed { i, n -> KRow(n.title.ifBlank { t("No title", "নাম নেই") }, noteDay(dayOf(n.changed), bn), lead = { KIconBox(Ki.lock, Kc.violet, Kc.violetBg) }, line = i > 0, onClick = { onOpen(n) }) } }
    }
}

@Composable
private fun BinPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var drop by remember { mutableStateOf<Set<Long>?>(null) }
    val gone = NoteStore.notes.filter { it.gone > 0L }.sortedByDescending { it.gone }
    KPage(t("Recycle Bin", "রিসাইকেল বিন"), onBack) {
        KHead(t("KEPT FOR 30 DAYS", "৩০ দিন থাকবে"), if (gone.isNotEmpty()) t("Empty", "সব মুছুন") else "", Kc.red, top = 10.0, onRight = { drop = gone.map { it.id }.toSet() })
        if (gone.isEmpty()) KCard(v = 26.0, centre = true) { SvgIcon(Ki.bin, 30.dp, Kc.faint, 1.6f); Tx(t("The bin is empty.", "বিন খালি।"), 14.0, color = Kc.muted, modifier = Modifier.padding(top = 8.dp)) }
        else KCard(v = 3.0) {
            gone.forEachIndexed { i, n ->
                val left = NoteStore.BIN_DAYS - ((System.currentTimeMillis() - n.gone) / 86_400_000L).toInt()
                KRow(if (n.locked) t("Locked note", "তালা দেওয়া নোট") else n.title.ifBlank { NoteText.body(n).lineSequence().firstOrNull().orEmpty() }.ifBlank { t("No title", "নাম নেই") }, if (bn) "আর ${dg(left.coerceAtLeast(1), true)} দিন থাকবে" else "${left.coerceAtLeast(1)} more days", line = i > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) { KPill(t("Restore", "ফেরান")) { NoteStore.restore(context, n.id) }; KIcon(Ki.bin, Kc.red, 18) { drop = setOf(n.id) } }
                }
            }
        }
    }
    drop?.let { ids -> KAsk(if (ids.size == 1) t("Delete this note for ever?", "নোটটি চিরতরে মুছবেন?") else t("Delete all of them for ever?", "সব নোট চিরতরে মুছবেন?"), t("They cannot be brought back.", "আর ফেরানো যাবে না।"), t("Delete", "মুছুন"), danger = true, onClose = { drop = null }) { NoteStore.removeForever(context, ids) } }
}
