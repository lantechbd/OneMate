package com.lantechbd.onemate.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.BackgroundColorSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.NoteStore
import com.lantechbd.onemate.engine.NoteDoc
import com.lantechbd.onemate.engine.NoteKind
import com.lantechbd.onemate.engine.NoteMarks
import com.lantechbd.onemate.engine.NoteSum
import com.lantechbd.onemate.engine.NoteText
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------------------------
// v0.1.454 (sample OneMate-454-K6): all that can be done with a note: reminder, folder, lock, calendar, PDF, picture, older texts, the bin.
// ---------------------------------------------------------------------------------------------

private fun timeOf(ms: Long): LocalDateTime = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDateTime()

@Composable
internal fun NoteMenu(e: NoteEdit, gate: PinGate, onOlds: () -> Unit, onGone: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bn = calBn
    val d = e.doc
    val n = e.now()
    var remind by remember { mutableStateOf(false) }
    var folder by remember { mutableStateOf(false) }
    var remove by remember { mutableStateOf(false) }
    var file by remember { mutableStateOf<ExportFormat?>(null) }
    var busy by remember { mutableStateOf(false) }
    KPage(t("Note menu", "নোটের কাজ"), onBack) {
        Gap(6.0)
        KCard(v = 13.0) {
            Tx(n.title.ifBlank { t("No title", "নাম নেই") }, 16.5, 600, line = 23.0, lines = 2, modifier = Modifier.padding(bottom = 10.dp))
            val body = NoteText.body(n)
            val words = NoteText.words(body)
            Row(Modifier.fillMaxWidth()) {
                Fact(t("Words", "শব্দ"), dg(words, bn))
                Fact(t("Letters", "অক্ষর"), dg(NoteText.letters(body), bn))
                Fact(t("To read", "পড়তে"), dg(NoteText.minutes(words), bn) + t(" min", " মিনিট"))
                Fact(t("Photos", "ছবি"), dg(n.photos.size, bn) + if (bn) "টি" else "")
            }
            Box(Modifier.padding(top = 11.dp, bottom = 9.dp)) { KLine() }
            Row(Modifier.fillMaxWidth()) {
                Tx(t("Made ", "তৈরি ") + CalText.dateOnly(timeOf(d.made).toLocalDate(), bn), 12.0, color = Kc.muted, line = 18.0, modifier = Modifier.weight(1f), lines = 1)
                Tx(t("Changed ", "বদল ") + noteWhen(d.changed, bn), 12.0, color = Kc.muted, line = 18.0, lines = 1)
            }
        }
        KCard(v = 3.0) {
            KRow(t("Reminder", "রিমাইন্ডার"), if (d.remind > 0L) noteWhen(d.remind, bn) else t("None", "দেওয়া নেই"), Ni.bell, Kc.red, line = false, pad = 10.0, onClick = { remind = true })
            Box { KRow(t("Folder", "ফোল্ডার"), folderOf(d.folder)?.let { folderName(it, bn) } ?: t("None", "দেওয়া নেই"), Ki.folder, Kc.blue, pad = 10.0, onClick = { folder = true }); FolderSheet(folder, d.folder, { folder = false }) { e.set(context, d.copy(folder = it)) } }
            val lock = { gate.require(hard = false, say = if (d.locked) t("Unlock to open this note for all", "নোটের তালা খুলতে আনলক করুন") else t("Unlock to lock this note", "নোটে তালা দিতে আনলক করুন")) { e.set(context, e.doc.copy(locked = !e.doc.locked)) } }
            KRow(t("Lock", "তালা দিন"), t("Fingerprint or PIN", "আঙুলের ছাপ বা পিন"), Ki.lock, Kc.violet, pad = 10.0, onClick = lock) { SettingSwitch(d.locked) }
            KRow(t("Show in the calendar", "ক্যালেন্ডারে দেখান"), NoteStore.day(d).let { x -> if (bn) dg(x.dayOfMonth, true) + " " + CalText.month(x.monthValue, true).let { m -> if (m.last().let { c -> c == 'ি' || c == 'ু' || c == 'া' }) m + "র" else m + "ের" } + " ঘরে" else "Under ${x.dayOfMonth} ${CalText.month(x.monthValue, false)}" }, Ki.calendar, Kc.amber, pad = 10.0, onClick = {
                e.save(context)
                if (NoteStore.note(d.id) == null) islamToast(context, t("Write something first.", "আগে কিছু লিখুন।")) else e.set(context, NoteStore.inCalendar(context, e.now().copy(changed = d.changed), d.event == 0L).let { x -> e.doc.copy(event = x.event) })
            }) { SettingSwitch(d.event != 0L) }
        }
        KHead(t("SHARE AND SAVE", "শেয়ার ও সেভ"))
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Way(Ni.file, Kc.red, "PDF") { file = ExportFormat.PDF }
            Way(Ki.photo, Kc.teal, t("Picture", "ছবি")) { file = ExportFormat.PNG }
            Way(Ni.text, Kc.blue, t("Text", "লেখা")) { shareText(context, NoteText.plain(n, bn) { money(it, bn) }) }
            Way(Ki.copy, Kc.ink, t("Copy", "কপি")) { ExportKit.copyText(context, NoteText.plain(n, bn) { money(it, bn) }); ExportKit.saidCopied(context) }
        }
        KCard(v = 3.0) {
            KRow(t("Bring back an older text", "আগের লেখা ফেরান"), t("The last 20 changes are kept", "শেষ ২০ বারের বদল রাখা আছে"), Ki.history, Kc.green, line = false, pad = 10.0, onClick = onOlds)
            KRow(t("Delete", "মুছুন"), t("It stays in the Recycle Bin for 30 days", "৩০ দিন রিসাইকেল বিনে থাকবে"), Ki.bin, Kc.red, pad = 10.0, onClick = { remove = true })
        }
    }
    if (remind) RemindDialog(d.remind, { remind = false }) { at -> e.set(context, e.doc.copy(remind = at)) }
    if (remove) KAsk(t("Delete this note?", "এই নোট মুছবেন?"), t("You can bring it back from the Recycle Bin for 30 days.", "৩০ দিনের মধ্যে রিসাইকেল বিন থেকে ফেরানো যাবে।"), t("Delete", "মুছুন"), danger = true, onClose = { remove = false }) { e.save(context); NoteStore.toBin(context, d.id); onGone() }
    file?.let { f ->
        fun make(share: Boolean) {
            file = null
            if (busy) return
            busy = true
            scope.launch {
                val data = withContext(Dispatchers.Default) { try { if (f == ExportFormat.PDF) NotePrint.pdf(context, n, bn) else ByteArrayOutputStream().also { o -> NotePrint.picture(context, n, bn).compress(Bitmap.CompressFormat.PNG, 100, o) }.toByteArray() } catch (ex: Exception) { null } catch (ex: OutOfMemoryError) { null } }
                busy = false
                val name = n.title.ifBlank { "Note" }
                if (data == null) islamToast(context, t("The file could not be made.", "ফাইল বানানো যায়নি।")) else if (share) ExportKit.share(context, name, f, data)
                else islamToast(context, if (ExportKit.saveToDownloads(context, name, f, data)) t("Saved in Downloads/OneMate", "Downloads/OneMate-এ রাখা হয়েছে") else t("It could not be saved. Try Share.", "সেভ করা যায়নি। শেয়ার করে দেখুন।"))
            }
        }
        CalDialog({ file = null }) {
            Tx(if (f == ExportFormat.PDF) t("The note as PDF", "নোটের PDF") else t("The note as a picture", "নোটের ছবি"), 17.0, 600)
            KTwo(gap = 0.0, a = { KBtn(t("Save", "ফোনে সেভ"), it, Ki.save, white = true, height = 48, size = 14.5) { make(false) } }, b = { KBtn(t("Share", "শেয়ার"), it, Ki.share, height = 48, size = 14.5) { make(true) } })
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Fact(name: String, value: String) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Tx(name, 11.5, color = Kc.muted, line = 17.0, lines = 1); Tx(value, 15.5, 600, line = 22.0, lines = 1) }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Way(icon: List<String>, ink: Color, name: String, onClick: () -> Unit) {
    Column(Modifier.weight(1f).kBox(18).clickable(onClick = onClick).padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) { SvgIcon(icon, 23.dp, ink, 1.8f); Tx(name, 12.5, 500, line = 19.0, lines = 1, modifier = Modifier.padding(top = 8.dp)) }
}

// ---- the reminder ----

@Composable
internal fun RemindDialog(at: Long, onClose: () -> Unit, onPick: (Long) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val now = LocalDateTime.now()
    fun ms(t: LocalDateTime) = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val begin = if (at > System.currentTimeMillis()) timeOf(at) else now.plusDays(1).withHour(10).withMinute(0)
    var day by remember { mutableStateOf(begin.toLocalDate()) }
    var minute by remember { mutableStateOf(begin.hour * 60 + begin.minute) }
    var pickDay by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    fun give(t: LocalDateTime) { onClose(); onPick(ms(t.withSecond(0).withNano(0))); askNotes(context) }
    CalDialog(onClose) {
        Tx(t("Reminder", "রিমাইন্ডার"), 17.0, 600)
        val evening = now.toLocalDate().atTime(18, 0)
        val fast = listOfNotNull(t("In one hour", "১ ঘণ্টা পরে") to now.plusHours(1), if (now.isBefore(evening)) t("Today 6:00 PM", "আজ সন্ধ্যা ৬:০০") to evening else null, t("Tomorrow 9:00 AM", "কাল সকাল ৯:০০") to now.toLocalDate().plusDays(1).atTime(9, 0), t("Next week 9:00 AM", "পরের সপ্তাহে সকাল ৯:০০") to now.toLocalDate().plusDays(7).atTime(9, 0))
        KDrop(t("Quick choice", "ঝটপট বেছে নিন"), fast.map { Opt(it.first) }, -1, Modifier.fillMaxWidth(), Ki.clock, inner = true, value = t("Choose a time", "সময় বেছে নিন")) { give(fast[it].second) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            KDropBox(t("Day", "দিন"), noteDay(day, bn), null, Modifier.weight(1f), pickDay, inner = true) { pickDay = true }
            KDropBox(t("Time", "সময়"), islamTime(minute, bn), null, Modifier.weight(1f), pickTime, inner = true) { pickTime = true }
        }
        KTwo(gap = 0.0, a = { if (at > 0L) KBtn(t("Remove", "সরান"), it, white = true, height = 44, size = 14.5, ink = Kc.red) { onClose(); onPick(0L) } else KBtn(t("Cancel", "বাতিল"), it, white = true, height = 44, size = 14.5, onClick = onClose) }, b = {
            KBtn(t("Done", "ঠিক আছে"), it, height = 44, size = 14.5) { val t0 = day.atTime(minute / 60, minute % 60); if (t0.isAfter(LocalDateTime.now())) give(t0) else islamToast(context, t("This time is over. Choose a later one.", "এই সময় পার হয়ে গেছে। পরের কোনো সময় দিন।")) }
        })
    }
    if (pickDay) CalDateDialog(day, { pickDay = false }) { pickDay = false; day = it }
    if (pickTime) CalTimeDialog(minute, { pickTime = false }) { pickTime = false; minute = it }
}

// ---- older texts ----

@Composable
internal fun NoteOlds(e: NoteEdit, onDone: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var olds by remember { mutableStateOf<List<NoteDoc>?>(null) }
    var see by remember { mutableStateOf<NoteDoc?>(null) }
    LaunchedEffect(Unit) { olds = withContext(Dispatchers.IO) { NoteStore.olds(context, e.doc.id) } }
    KPage(t("Older texts", "আগের লেখা"), onBack) {
        Gap(6.0)
        val list = olds
        if (list == null) Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) { Spinner(22) }
        else if (list.isEmpty()) KCard(v = 26.0, centre = true) { SvgIcon(Ki.history, 30.dp, Kc.faint, 1.6f); Tx(t("No older text yet. It is kept when you change the note.", "আগের কোনো লেখা নেই। নোট বদলালে এখানে জমা হবে।"), 14.0, color = Kc.muted, modifier = Modifier.padding(top = 8.dp)) }
        else KCard(v = 3.0) { list.forEachIndexed { i, o -> KRow(noteWhen(o.changed, bn), (o.title + "  " + NoteText.body(o).replace('\n', ' ')).trim().take(90), line = i > 0, onClick = { see = o }) } }
    }
    see?.let { o ->
        CalDialog({ see = null }) {
            Tx(o.title.ifBlank { t("No title", "নাম নেই") }, 17.0, 600, lines = 2)
            Tx(NoteText.plain(o.copy(title = ""), bn) { money(it, bn) }, 14.0, color = Kc.soft, line = 22.0, lines = 14)
            KTwo(gap = 0.0, a = { KBtn(t("Close", "বন্ধ"), it, white = true, height = 44, size = 14.5) { see = null } }, b = { KBtn(t("Bring back", "ফেরান"), it, Ki.history, height = 44, size = 14.5) { see = null; e.replace(o); e.save(context); islamToast(context, t("Brought back. Undo gives the newer text again.", "ফেরানো হয়েছে। আগের-পরের তীর চাপলে নতুন লেখাটি আবার পাবেন।")); onDone() } })
        }
    }
}

// ---- paper ----

/** Draws a note on A4 pages or on one long picture, with its headings, ticks, sums and photos. */
internal object NotePrint {
    private const val W = 595f
    private const val H = 842f
    private const val M = 42f

    /** The place where the next line goes; a new page comes when there is no room. */
    private class Sheet(val bottom: Float, val next: () -> Canvas) {
        var canvas: Canvas = next()
        var y = M
        fun room(h: Float) { if (y + h > bottom && y > M + 1f) { canvas = next(); y = M } }
    }

    private fun ink(size: Float, colour: Long, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; color = colour.toInt(); typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT }

    private fun layout(text: CharSequence, p: TextPaint, width: Float): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, p, width.toInt().coerceAtLeast(20)).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(2f, 1f).build()

    /** Line by line, so a long text goes on over the pages. [first] is drawn beside the first line. */
    private fun text(s: Sheet, l: StaticLayout, x: Float, first: ((Canvas, Float, Float) -> Unit)? = null) {
        for (i in 0 until l.lineCount) {
            val top = l.getLineTop(i).toFloat()
            val h = l.getLineBottom(i) - top
            s.room(h)
            val c = s.canvas
            if (i == 0) first?.invoke(c, s.y, h)
            c.save()
            c.translate(x, s.y - top)
            c.clipRect(-4f, top - 1f, l.width + 4f, top + h + 1f)
            l.draw(c)
            c.restore()
            s.y += h
        }
    }

    private fun draw(context: Context, n: NoteDoc, bn: Boolean, s: Sheet) {
        val wide = W - 2 * M
        if (n.title.isNotBlank()) { text(s, layout(n.title.trim(), ink(20f, 0xFF16181D, true), wide), M); s.y += 2f }
        text(s, layout(CalText.dateOnly(timeOf(n.changed).toLocalDate(), bn), ink(9.5f, 0xFF7A808A), wide), M)
        s.y += 10f
        val sums = NoteSum.whole(n.blocks)
        val plain = ink(11.5f, 0xFF22252B)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE3E5E9.toInt(); strokeWidth = 0.7f }
        fun amount(l: StaticLayout, value: String, colour: Long, bold: Boolean) {
            val v = layout(value, ink(11.5f, colour, bold), 190f)
            val width = v.getLineWidth(0)
            text(s, l, M) { c, y, _ -> c.save(); c.translate(W - M - width, y); v.draw(c); c.restore() }
            s.y += 4f
            s.canvas.drawLine(M, s.y, W - M, s.y, line)
            s.y += 4f
        }
        n.blocks.forEachIndexed { i, b ->
            val t = SpannableString(b.text.trimEnd())
            b.marks.forEach { m ->
                val a = m.from.coerceIn(0, t.length)
                val e = m.to.coerceIn(a, t.length)
                if (a < e) {
                    val style = (if (m.style and NoteMarks.BOLD != 0) Typeface.BOLD else 0) or (if (m.style and NoteMarks.SLANT != 0) Typeface.ITALIC else 0)
                    if (style != 0) t.setSpan(StyleSpan(style), a, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    if (m.style and NoteMarks.YELLOW != 0) t.setSpan(BackgroundColorSpan(0xFFFFF0C2.toInt()), a, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            when {
                b.kind == NoteKind.PHOTO -> NoteStore.photo(context, b.photo, 1400)?.let { p ->
                    val k = minOf(wide / p.width, 380f / p.height)
                    val w = p.width * k
                    val h = p.height * k
                    s.y += 4f
                    s.room(h)
                    s.canvas.drawBitmap(p, null, RectF(M, s.y, M + w, s.y + h), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
                    s.y += h + 8f
                }
                t.isBlank() -> if (b.kind == NoteKind.TEXT && i < n.blocks.size - 1) s.y += 8f
                b.kind == NoteKind.HEAD -> { s.y += 8f; text(s, layout(t, ink(14f, 0xFF16181D, true), wide), M); s.y += 3f }
                b.kind == NoteKind.BULLET -> { text(s, layout(t, plain, wide - 16f), M + 16f) { c, y, h -> c.drawCircle(M + 5f, y + h / 2f, 2.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2F6FDB.toInt() }) }; s.y += 2f }
                b.kind == NoteKind.TASK -> {
                    if (b.done) t.setSpan(StrikethroughSpan(), 0, t.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    text(s, layout(t, if (b.done) ink(11.5f, 0xFF9AA0A8) else plain, wide - 20f), M + 20f) { c, y, h ->
                        val box = RectF(M + 1f, y + h / 2f - 5.5f, M + 12f, y + h / 2f + 5.5f)
                        if (b.done) {
                            c.drawRoundRect(box, 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2F6FDB.toInt() })
                            c.drawPath(Path().apply { moveTo(box.left + 2.6f, box.centerY() + 0.3f); lineTo(box.left + 4.7f, box.centerY() + 2.5f); lineTo(box.right - 2.5f, box.centerY() - 2.4f) }, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = -1; style = Paint.Style.STROKE; strokeWidth = 1.5f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND })
                        } else c.drawRoundRect(box, 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFB4BAC3.toInt(); style = Paint.Style.STROKE; strokeWidth = 1f })
                    }
                    s.y += 3f
                }
                b.kind == NoteKind.SUM -> {
                    val r = sums.rows[i]
                    r?.before?.let { amount(layout(if (bn) "যোগফল" else "Sum", ink(11.5f, 0xFF7A808A), wide - 200f), money(it, bn), 0xFF22252B, true) }
                    amount(layout(t, plain, wide - 200f), r?.amount?.let { money(it, bn) } ?: "", if ((r?.amount?.signum() ?: 0) < 0) 0xFFD93025 else 0xFF2F6FDB, true)
                }
                else -> { text(s, layout(t, plain, wide), M); s.y += 2f }
            }
        }
        if (sums.count > 1) {
            s.y += 4f
            val v = layout(money(sums.total, bn) + if (bn) " টাকা" else " taka", ink(16f, 0xFF2F6FDB, true), 300f)
            val width = v.getLineWidth(0)
            text(s, layout(if (sums.left) (if (bn) "বাকি" else "Left") else if (bn) "মোট" else "Total", ink(14f, 0xFF16181D, true), 200f), M) { c, y, _ -> c.save(); c.translate(W - M - width, y - 2f); v.draw(c); c.restore() }
            s.y += 6f
        }
    }

    fun pdf(context: Context, n: NoteDoc, bn: Boolean): ByteArray {
        val doc = PdfDocument()
        var page: PdfDocument.Page? = null
        var count = 0
        draw(context, n, bn, Sheet(H - M) { page?.let { doc.finishPage(it) }; count++; doc.startPage(PdfDocument.PageInfo.Builder(W.toInt(), H.toInt(), count).create()).also { page = it }.canvas })
        page?.let { doc.finishPage(it) }
        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()
        return out.toByteArray()
    }

    /** One picture, twice as wide as a phone needs; its height is measured first. */
    fun picture(context: Context, n: NoteDoc, bn: Boolean): Bitmap {
        val scrap = Canvas(Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888))
        val measure = Sheet(Float.MAX_VALUE) { scrap }
        draw(context, n, bn, measure)
        val tall = measure.y + M
        // A very long note gets a smaller picture, so the phone has room for it
        val k = minOf(1240f / W, 12_000f / tall).coerceAtLeast(0.6f)
        val b = Bitmap.createBitmap((W * k).toInt(), (tall * k).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(-1)
        c.scale(k, k)
        draw(context, n, bn, Sheet(Float.MAX_VALUE) { c })
        return b
    }
}
