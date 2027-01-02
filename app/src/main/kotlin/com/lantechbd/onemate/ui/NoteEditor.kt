package com.lantechbd.onemate.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lantechbd.onemate.data.NoteStore
import com.lantechbd.onemate.engine.Coins
import com.lantechbd.onemate.engine.NoteBlock
import com.lantechbd.onemate.engine.NoteKind
import com.lantechbd.onemate.engine.NoteMark
import com.lantechbd.onemate.engine.NoteMarks
import com.lantechbd.onemate.engine.NoteQty
import com.lantechbd.onemate.engine.NoteSum
import com.lantechbd.onemate.engine.NoteTemplates
import com.lantechbd.onemate.engine.NoteText
import com.lantechbd.onemate.engine.NumberWords
import java.math.BigDecimal
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples OneMate-454-K3, K4, K5): writing a note: text with headings, points, tasks, sums and photos; a calculation; a list.
// ---------------------------------------------------------------------------------------------

/** An unseen sign before the text of a part. When it is gone, the user deleted backwards over the beginning. */
private const val GUARD = '\u200B'

/** Shows bold, slanted and yellow letters in a field. */
private data class NoteLook(val marks: List<NoteMark>, val guard: Int, val yellow: Color, val drawn: Boolean) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        if (marks.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        val end = text.length
        return TransformedText(buildAnnotatedString {
            append(text.text)
            marks.forEach { m ->
                val a = (m.from + guard).coerceIn(0, end)
                val b = (m.to + guard).coerceIn(a, end)
                if (a < b) addStyle(SpanStyle(fontWeight = if (m.style and NoteMarks.BOLD != 0) FontWeight.W600 else null, fontStyle = if (m.style and NoteMarks.SLANT != 0) FontStyle.Italic else null, background = if (m.style and NoteMarks.YELLOW != 0 && !drawn) yellow else Color.Unspecified), a, b)
            }
        }, OffsetMapping.Identity)
    }
}

/** The field of one part. [sums] writes the answer of a clear sum at the right end of its line. */
@Composable
private fun BlockField(e: NoteEdit, b: EditBlock, style: TextStyle, hint: String, modifier: Modifier, sums: Boolean = false) {
    val focus = remember { FocusRequester() }
    val v = b.value
    // The first line of plain text has nothing above it, so it needs no sign
    val guard = if (b.kind == NoteKind.TEXT && e.blocks.firstOrNull()?.id == b.id) 0 else 1
    val shown = if (guard == 0) v else TextFieldValue(GUARD + v.text, TextRange(v.selection.start + 1, v.selection.end + 1), v.composition?.let { TextRange(it.start + 1, it.end + 1) })
    LaunchedEffect(e.want) {
        val w = e.want
        if (w != null && w.first == b.id) {
            e.want = null
            try { focus.requestFocus() } catch (ex: IllegalStateException) { }
            b.value = TextFieldValue(b.text, TextRange(w.second.coerceIn(0, b.text.length)))
            e.active = b.id
        }
    }
    val layout = remember { mutableStateOf<TextLayoutResult?>(null) }
    var drawn by remember { mutableStateOf(false) }
    val seen = remember { { r: TextLayoutResult -> layout.value = r; drawn = true } }
    val yellow = YellowMark
    val marks = b.marks
    val measurer = rememberTextMeasurer()
    val answer = txStyle(14.0, 600, Kc.blue)
    val bn = calBn
    val answers = remember(if (sums) v.text else "", bn) {
        var at = 0
        if (!sums || v.text.none { it.isDigit() }) emptyList() else v.text.split('\n').mapNotNull { line -> at += line.length + 1; NoteSum.inText(line)?.let { at - 1 to "= " + money(it, bn) } }
    }
    BasicTextField(
        value = shown,
        onValueChange = { n ->
            val g = n.text.indexOf(GUARD)
            when {
                guard == 0 && g < 0 -> e.type(b, n)
                g < 0 && n.text == v.text -> e.back(b)
                else -> {
                    fun place(i: Int) = if (g in 0 until i) i - 1 else i
                    e.type(b, TextFieldValue(n.text.replace(GUARD.toString(), ""), TextRange(place(n.selection.start), place(n.selection.end)), n.composition?.let { TextRange(place(it.start), place(it.end)) }))
                }
            }
        },
        modifier = modifier.focusRequester(focus).onFocusChanged { if (it.isFocused) e.active = b.id else if (e.active == b.id && e.want == null) e.active = 0L },
        textStyle = style, cursorBrush = SolidColor(Kc.blue), keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        visualTransformation = NoteLook(marks, guard, yellow, drawn), onTextLayout = seen,
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().drawBehind {
                val r = layout.value ?: return@drawBehind
                if (r.layoutInput.text.length != b.text.length + guard) return@drawBehind
                yellowBoxes(r, marks.filter { it.style and NoteMarks.YELLOW != 0 }.map { it.from + guard until it.to + guard }, yellow)
                answers.forEach { (end, text) ->
                    val line = r.getLineForOffset((end + guard).coerceIn(0, r.layoutInput.text.length))
                    val m = measurer.measure(AnnotatedString(text), answer)
                    val x = size.width - m.size.width
                    if (r.getLineRight(line) + 14f * density < x) drawText(m, topLeft = Offset(x, (r.getLineTop(line) + r.getLineBottom(line) - m.size.height) / 2f))
                }
            }) {
                if (v.text.isEmpty()) androidx.compose.foundation.text.BasicText(hint, style = style.copy(color = Kc.faint, textDecoration = null))
                inner()
            }
        },
    )
}

@Composable
internal fun NoteEditor(e: NoteEdit, insertText: String, onCash: ((BigDecimal, String) -> Unit)?, onMenu: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    // Saved a moment after the last letter, when the page is left, and when the app is left
    LaunchedEffect(e.version) { if (e.version != e.saved) { delay(700L); e.save(context) } }
    DisposableEffect(e) { onDispose { e.save(context, last = true) } }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, e) {
        val watch = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) e.save(context) }
        owner.lifecycle.addObserver(watch)
        onDispose { owner.lifecycle.removeObserver(watch) }
    }
    val voice = rememberVoice { e.insert(it) }
    val pick = rememberPhotoPick("note") { b -> val id = NoteStore.keepPhoto(context, b); if (id > 0L) e.photo(id) else islamToast(context, t("The photo could not be kept.", "ছবিটি রাখা যায়নি।")) }
    var photo by remember { mutableStateOf(false) }
    var remind by remember { mutableStateOf(false) }
    val d = e.doc
    val blank = e.blocks.all { it.text.isBlank() && it.photo == 0L }
    KPage(
        e.title.ifBlank { t("Note", "নোট") }, onBack, header = { EditHead(e, onMenu, onBack) },
        bottom = if (d.type == 1) null else ({
            if (insertText.isNotBlank() && e.blocks.none { insertText in it.text }) Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(12.dp)).background(Kc.blueBg).clickable { e.insert(insertText) }.padding(horizontal = 13.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SvgIcon(Ki.plus, 16.dp, Kc.blueInk, 2.3f)
                Tx(t("Add the calculation: ", "হিসাবটি যোগ করুন: ") + insertText, 13.0, 600, Kc.blueInk, lines = 1, modifier = Modifier.weight(1f))
            }
            Tools(e, { photo = true }, voice)
        }),
    ) {
        BasicTextField(
            value = e.title, onValueChange = { e.name(it) }, textStyle = txStyle(23.0, 600, line = 32.0), cursorBrush = SolidColor(Kc.blue), keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, top = 4.dp),
            decorationBox = { inner -> Box { if (e.title.isEmpty()) Tx(when (d.type) { 1 -> t("e.g. Eid shopping", "যেমন: ঈদের বাজার"); 2 -> t("e.g. House paint", "যেমন: ঘরের রং"); else -> t("e.g. Client meeting", "যেমন: ক্লায়েন্ট মিটিং") }, 23.0, 600, line = 32.0, lines = 1, modifier = Modifier.faint(true)); inner() } },
        )
        MetaRow(e) { remind = true }
        if (d.type == 1) ListBody(e, blank) else {
            val shown = e.now().blocks.let { kept -> e.blocks.mapIndexed { i, x -> kept.getOrNull(i) ?: NoteBlock(x.kind, x.text) } }
            val sums = NoteSum.whole(shown)
            TextBody(e, sums, blank)
            if (d.type == 2 || sums.count > 1) TotalCard(e, sums, blank, onCash)
            if (d.type == 2) Tx(t("Write a sum inside your text and the answer comes to its right by itself", "লেখার মাঝে হিসাব লিখলে উত্তর ডান পাশে নিজে চলে আসে"), 12.5, color = Kc.muted, line = 18.0, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp))
        }
    }
    if (photo) PhotoAsk(pick) { photo = false }
    if (remind) RemindDialog(d.remind, { remind = false }) { at -> e.set(context, d.copy(remind = at)) }
}

/** The arrow, "saved", undo, redo, the pin and the three dots. */
@Composable
private fun EditHead(e: NoteEdit, onMenu: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolArrowButton("M15 6l-6 6 6 6", GColors.TextPrimary, Color.Transparent, true, onBack)
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            val ok = e.version == e.saved
            if (!e.begun) Tx(t("New note", "নতুন নোট"), 12.5, 600, Kc.muted, lines = 1)
            else { if (ok) SvgIcon(Ki.tick, 15.dp, Kc.green, 2.6f) else Spinner(14, Kc.muted); Tx(if (ok) t("Saved", "সেভ হয়েছে") else t("Saving", "সেভ হচ্ছে"), 12.5, 600, if (ok) Kc.green else Kc.muted, lines = 1) }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            val grey = if (WhiteLook.on) Color(0xFFC3C8D0) else Kc.faint
            HeadIcon(Ni.undo, if (e.undos > 0) Kc.ink else grey) { e.undo() }
            HeadIcon(Ni.redo, if (e.redos > 0) Kc.ink else grey) { e.redo() }
            HeadIcon(Ki.pin, if (e.doc.pinned) Kc.blue else Kc.ink) { e.set(context, e.doc.copy(pinned = !e.doc.pinned)) }
            Column(Modifier.size(width = 30.dp, height = 36.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onMenu), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) { repeat(3) { Box(Modifier.size(4.dp).clip(CircleShape).background(Kc.ink)) } }
        }
    }
}

@Composable
private fun HeadIcon(icon: List<String>, ink: Color, onClick: () -> Unit) { Box(Modifier.size(width = 30.dp, height = 36.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) { SvgIcon(icon, 19.dp, ink, 1.9f) } }

/** The folder, the reminder when there is one, and when the note was changed. */
@Composable
private fun MetaRow(e: NoteEdit, onRemind: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val d = e.doc
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Box {
            Row(Modifier.kBox(10).clickable { open = true }.padding(horizontal = 11.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val f = folderOf(d.folder)
                Box(Modifier.size(8.dp).clip(CircleShape).background(folderInk(f)))
                Tx(if (f == null) t("Folder", "ফোল্ডার") else folderName(f, bn), 12.5, 600, line = 18.0, lines = 1)
                SvgIcon(Ki.down, 13.dp, Kc.muted, 2.4f)
            }
            FolderSheet(open, d.folder, { open = false }) { e.set(context, d.copy(folder = it)) }
        }
        if (d.remind > 0L) Row(Modifier.kBox(10).clickable(onClick = onRemind).padding(horizontal = 11.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val ink = if (d.remind > System.currentTimeMillis()) Kc.red else Kc.muted
            SvgIcon(Ni.bell, 14.dp, ink, 2.1f)
            Tx(noteWhen(d.remind, bn), 12.5, 600, ink, line = 18.0, lines = 1)
        }
        Tx(noteChanged(d.changed, bn), 12.5, 500, Kc.muted, lines = 1, align = TextAlign.End, modifier = Modifier.weight(1f).padding(end = 2.dp))
    }
}

/** The folders as a drop-down list. */
@Composable
internal fun FolderSheet(open: Boolean, at: Int, onClose: () -> Unit, onPick: (Int) -> Unit) {
    val bn = calBn
    val fs = NoteStore.folders
    KSheet(open, onClose) {
        (listOf(null) + fs).forEach { f ->
            val on = (f?.id ?: 0) == at
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (on) Kc.blueBg else Color.Transparent).clickable { onClose(); onPick(f?.id ?: 0) }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(folderInk(f)))
                Tx(if (f == null) t("No folder", "ফোল্ডার নেই") else folderName(f, bn), 14.0, if (on) 600 else 500, if (on) Kc.blueInk else Kc.ink, lines = 1)
            }
        }
    }
}

// ---- K3, K4 ----

@Composable
private fun TextBody(e: NoteEdit, sums: NoteSum.Whole, blank: Boolean) {
    val bn = calBn
    val first = e.blocks.firstOrNull()?.kind
    KCard(h = 16.0, v = 0.0) {
        Column(Modifier.fillMaxWidth().padding(top = if (first == NoteKind.SUM) 4.dp else 8.dp, bottom = if (first == NoteKind.SUM) 4.dp else 16.dp)) {
            var head = ""
            e.blocks.forEachIndexed { i, b ->
                if (b.kind == NoteKind.HEAD) head = b.text
                val above = e.blocks.getOrNull(i - 1)?.kind
                key(b.id) { BlockView(e, b, i, above, head, sums, blank) }
            }
            // A tap under the text goes to its end
            if (e.doc.type == 0) Box(Modifier.fillMaxWidth().height(if (e.blocks.size < 3) 120.dp else 40.dp).clickable(interactionSource = null, indication = null) { e.blocks.lastOrNull { it.kind != NoteKind.PHOTO }?.let { e.want = it.id to it.text.length } })
        }
    }
}

@Composable
private fun BlockView(e: NoteEdit, b: EditBlock, i: Int, above: Int?, head: String, sums: NoteSum.Whole, blank: Boolean) {
    val bn = calBn
    val hint = NoteTemplates.example(head, b.kind, bn)
    when (b.kind) {
        NoteKind.PHOTO -> PhotoPart(e, b)
        NoteKind.HEAD -> BlockField(e, b, txStyle(17.0, 600, line = 26.0), hint, Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp))
        NoteKind.BULLET -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.padding(top = 10.dp).size(6.dp).clip(CircleShape).background(Kc.blue))
            BlockField(e, b, txStyle(15.0, line = 25.0), hint, Modifier.weight(1f))
        }
        NoteKind.TASK -> Row(Modifier.fillMaxWidth().padding(vertical = 1.5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.padding(top = 3.dp)) { KTick(b.done) { e.tick(b) } }
            BlockField(e, b, txStyle(15.0, color = if (b.done) Kc.faint else Kc.ink, line = 25.0, strike = b.done), hint, Modifier.weight(1f))
        }
        NoteKind.SUM -> {
            val row = sums.rows[i]
            val before = row?.before
            if (above == NoteKind.SUM || before != null) KLine() else if (above == NoteKind.HEAD) Gap(0.0)
            if (before != null) {
                Row(Modifier.fillMaxWidth().padding(vertical = 11.dp)) { Tx(t("Sum", "যোগফল"), 15.0, color = Kc.muted, line = 21.0, modifier = Modifier.weight(1f)); Tx(money(before, bn), 15.0, 600, line = 21.0) }
                KLine()
            }
            // The very first line shows an example with its answer
            val demo = blank && e.blocks.firstOrNull { it.kind == NoteKind.SUM } === b
            Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BlockField(e, b, txStyle(15.0, line = 21.0), if (demo) t("Paint 12 litres × 450", "রং ১২ লিটার × ৪৫০") else hint, Modifier.weight(1f))
                val a = row?.amount
                if (a != null) Tx(money(a, bn), 15.0, 600, if (a.signum() < 0) Kc.red else Kc.blue, line = 21.0, lines = 1)
                else if (demo) { DemoTag(); Tx(if (bn) "৫,৪০০" else "5,400", 15.0, 600, Kc.blue, line = 21.0, lines = 1, modifier = Modifier.faint(true)) }
                // A name that waits for its amount, as in a template
                else if (b.text.isNotBlank() && b.text.none { it.isDigit() } && e.active != b.id) Tx(t("amount", "টাকা লিখুন"), 13.5, color = Kc.faint, lines = 1, modifier = Modifier.clickable(interactionSource = null, indication = null) { e.want = b.id to b.text.length })
            }
        }
        else -> BlockField(e, b, txStyle(15.0, line = 25.0), hint, Modifier.fillMaxWidth().padding(top = if (i == 0) 6.dp else 0.dp), sums = true)
    }
}

@Composable
private fun PhotoPart(e: NoteEdit, b: EditBlock) {
    val context = LocalContext.current
    val picture: Bitmap? = remember(b.photo) { NoteStore.photo(context, b.photo, 1100) }
    var open by remember { mutableStateOf(false) }
    if (picture == null) Box(Modifier.fillMaxWidth().padding(vertical = 10.dp).height(70.dp).clip(RoundedCornerShape(14.dp)).background(Kc.field).clickable { e.remove(b) }, contentAlignment = Alignment.Center) { Tx(t("The photo is not there. Tap to remove.", "ছবিটি নেই। সরাতে চাপুন।"), 12.5, color = Kc.muted) }
    else Image(picture.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp).heightIn(max = 340.dp).clip(RoundedCornerShape(14.dp)).clickable { open = true })
    if (open && picture != null) CalDialog({ open = false }) {
        Image(picture.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).clip(RoundedCornerShape(12.dp)))
        KTwo(gap = 0.0, a = { KBtn(t("Remove", "সরান"), it, Ki.bin, white = true, height = 44, size = 14.5, ink = Kc.red) { open = false; e.remove(b) } }, b = { KBtn(t("Done", "ঠিক আছে"), it, height = 44, size = 14.5) { open = false } })
    }
}

/** The total with its words; with an income part and a cost part it is what is left. */
@Composable
private fun TotalCard(e: NoteEdit, sums: NoteSum.Whole, blank: Boolean, onCash: ((BigDecimal, String) -> Unit)?) {
    val context = LocalContext.current
    val bn = calBn
    val demo = sums.count == 0
    val v = if (demo) BigDecimal(5400) else sums.total
    val taka = remember { Coins.of("BDT") }
    KCard(h = 16.0, v = 14.0) {
        Column(Modifier.fillMaxWidth().faint(demo)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Tx(if (sums.left) t("Left", "বাকি") else t("Total", "মোট"), 15.0, 600, line = 34.0, modifier = Modifier.weight(1f), lines = 1)
                val text = money(v, bn)
                Mix(Bit("$text ", fit(text, 28.0, 190.0), 600), Bit(t("taka", "টাকা"), 15.0, 600), ink = if (v.signum() < 0) Kc.red else Kc.blue, line = 36.0)
            }
            Tx((if (v.signum() < 0) t("minus ", "ঋণাত্মক ") else "") + NumberWords.money(Math.abs(v.toDouble()), taka, bn), 12.5, color = Kc.muted, line = 18.0, align = TextAlign.End, modifier = Modifier.fillMaxWidth())
        }
        Gap(13.0)
        KTwo(gap = 0.0, a = {
            KBtn(t("To Cashbook", "ক্যাশবুকে তুলুন"), it, Ni.cash, height = 44, size = 14.0, on = !demo && onCash != null) { e.save(context); onCash?.invoke(v.abs(), e.title.ifBlank { t("From a note", "নোট থেকে") }) }
        }, b = { KBtn(t("Share", "শেয়ার"), it, Ki.share, white = true, height = 44, size = 14.0, on = !demo) { shareText(context, NoteText.plain(e.now(), bn) { x -> money(x, bn) }) } })
    }
}

/** The row of buttons over the keyboard. */
@Composable
private fun Tools(e: NoteEdit, onPhoto: () -> Unit, onVoice: () -> Unit) {
    val kind = e.kind
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().shadow(7.dp, RoundedCornerShape(20.dp), clip = false).clip(RoundedCornerShape(20.dp)).background(Kc.card).height(54.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Box {
            val on = kind == NoteKind.TEXT || kind == NoteKind.HEAD
            ToolBox(on, { open = true }) { Tx(t("A", "অ"), 17.0, 700, if (on) Kc.blueInk else Kc.ink, lines = 1) }
            KSheet(open, { open = false }) { KOptions(listOf(Opt(t("Plain text", "সাধারণ লেখা")), Opt(t("Heading", "বড় শিরোনাম"))), if (kind == NoteKind.HEAD) 1 else 0) { open = false; if ((it == 1) != (kind == NoteKind.HEAD)) e.become(if (it == 1) NoteKind.HEAD else kind.takeIf { k -> k != NoteKind.TEXT } ?: NoteKind.TEXT) else if (it == 0 && kind != NoteKind.TEXT) e.become(kind) } }
        }
        val s = e.style
        ToolBox(s and NoteMarks.BOLD != 0, { e.paint(NoteMarks.BOLD) }) { Tx("B", 16.0, 700, if (s and NoteMarks.BOLD != 0) Kc.blueInk else Kc.ink, lines = 1) }
        ToolBox(s and NoteMarks.SLANT != 0, { e.paint(NoteMarks.SLANT) }) { androidx.compose.foundation.text.BasicText("I", style = txStyle(16.0, 600, if (s and NoteMarks.SLANT != 0) Kc.blueInk else Kc.ink).copy(fontStyle = FontStyle.Italic)) }
        ToolBox(s and NoteMarks.YELLOW != 0, { e.paint(NoteMarks.YELLOW) }) { Box(Modifier.clip(RoundedCornerShape(11.dp)).background(YellowMark).padding(horizontal = 6.dp)) { Tx(t("A", "অ"), 15.0, 600, lines = 1) } }
        fun tint(k: Int) = if (kind == k) Kc.blueInk else Kc.ink
        ToolBox(kind == NoteKind.BULLET, { e.become(NoteKind.BULLET) }) { SvgIcon(Ni.list, 20.dp, tint(NoteKind.BULLET), 2f) }
        ToolBox(kind == NoteKind.TASK, { e.become(NoteKind.TASK) }) { SvgIcon(Ni.check, 20.dp, tint(NoteKind.TASK), 1.9f) }
        ToolBox(kind == NoteKind.SUM, { e.become(NoteKind.SUM) }) { SvgIcon(Ni.calc, 20.dp, tint(NoteKind.SUM), 1.8f) }
        ToolBox(false, onPhoto) { SvgIcon(Ki.photo, 20.dp, Kc.ink, 1.8f) }
        ToolBox(false, onVoice) { SvgIcon(Ki.mic, 20.dp, Kc.red, 2f) }
    }
}

@Composable
private fun ToolBox(on: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) { Box(Modifier.size(width = 33.dp, height = 36.dp).clip(RoundedCornerShape(11.dp)).background(if (on) Kc.blueBg else Color.Transparent).clickable(onClick = onClick), contentAlignment = Alignment.Center) { content() } }

// ---- K5 ----

@Composable
private fun ListBody(e: NoteEdit, blank: Boolean) {
    val context = LocalContext.current
    val bn = calBn
    val tasks = e.blocks.filter { it.kind == NoteKind.TASK }
    val full = tasks.filter { it.text.isNotBlank() }
    val done = full.count { it.done }
    val all = if (blank) 8 else full.size
    val have = if (blank) 3 else done
    val part = if (all == 0) 0f else have / all.toFloat()
    KCard(h = 16.0, v = 13.0) {
        Column(Modifier.fillMaxWidth().faint(blank)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)) {
                Tx(if (bn) "${dg(all, true)}টির মধ্যে ${dg(have, true)}টি হয়েছে" else "$have of $all done", 14.0, 600, line = 20.0, modifier = Modifier.weight(1f), lines = 1)
                Tx(dg(Math.round(part * 100f), bn) + "%", 14.0, 600, Kc.blue, line = 20.0, lines = 1)
            }
            KBar(part, height = 8)
        }
    }
    // A list can also hold text or photos that came from another note
    e.blocks.filter { it.kind != NoteKind.TASK && (it.photo > 0L || it.text.isNotBlank()) }.takeIf { it.isNotEmpty() }?.let { rest -> KCard(h = 16.0, v = 8.0) { rest.forEach { b -> key(b.id) { if (b.kind == NoteKind.PHOTO) PhotoPart(e, b) else BlockField(e, b, txStyle(15.0, line = 25.0), "", Modifier.fillMaxWidth()) } } } }
    val open = tasks.filter { !it.done }
    val drag = remember { RowDrag() }
    val total = full.mapNotNull { NoteSum.read(it.text).takeIf { r -> r.sum }?.value }
    KCard(v = 3.0) {
        open.forEachIndexed { i, b -> key(b.id) { TaskRow(e, b, i, open, drag, if (blank && i == 0) t("Sugar 2 kg", "চিনি ২ কেজি") else t("Write a thing, e.g. Rice 5 kg × 70", "জিনিস লিখুন, যেমন: চাল ৫ কেজি × ৭০")) } }
        if (open.isNotEmpty()) KLine()
        Row(Modifier.fillMaxWidth().clickable { e.addTask() }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { SvgIcon(Ki.plus, 18.dp, Kc.blue, 2.3f); Tx(t("Write a new thing", "নতুন জিনিস লিখুন"), 14.5, 600, Kc.blue, lines = 1) }
        if (total.size > 1) { KLine(); Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) { Tx(t("Total of the prices", "দামের মোট"), 14.5, 600, modifier = Modifier.weight(1f)); Tx(money(total.fold(BigDecimal.ZERO) { a, b -> a + b }, bn) + " " + t("taka", "টাকা"), 14.5, 600, Kc.blue) } }
    }
    val ready = tasks.filter { it.done }
    if (ready.isNotEmpty()) {
        KHead(if (bn) "হয়ে গেছে, ${dg(ready.size, true)}টি" else "DONE, ${ready.size}", t("Untick all", "সব তুলে দিন"), onRight = { e.untickAll() })
        KCard(v = 3.0) { ready.forEachIndexed { i, b -> key(b.id) { TaskRow(e, b, i, null, drag, "") } } }
    }
    KCard(v = 11.0) {
        Row(Modifier.fillMaxWidth().clickable { e.set(context, e.doc.copy(weekly = !e.doc.weekly, week = NoteText.week(java.time.LocalDate.now().toEpochDay(), com.lantechbd.onemate.data.CalendarStore.settings.weekStart))) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SvgIcon(Ki.history, 20.dp, Kc.blue, 1.9f)
            Column(Modifier.weight(1f)) { Tx(t("Start new every week", "প্রতি সপ্তাহে নতুন করে শুরু"), 14.0, 500, line = 19.0, lines = 1); Tx(t("The ticks go away, the list stays", "টিক উঠে যাবে, তালিকা থাকবে"), 12.0, color = Kc.muted, line = 17.0, lines = 1) }
            SettingSwitch(e.doc.weekly)
        }
    }
}

/** The task that is being moved with the finger, how far, and the heights of all rows. */
private class RowDrag { var id by mutableStateOf(0L); var y by mutableStateOf(0f); val heights = HashMap<Long, Int>() }

@Composable
private fun TaskRow(e: NoteEdit, b: EditBlock, i: Int, open: List<EditBlock>?, drag: RowDrag, hint: String) {
    val bn = calBn
    val moving = drag.id == b.id
    Column(Modifier.fillMaxWidth().zIndex(if (moving) 1f else 0f).offset { IntOffset(0, if (drag.id == b.id) Math.round(drag.y) else 0) }.onSizeChanged { drag.heights[b.id] = it.height }.then(if (moving) Modifier.shadow(6.dp, RoundedCornerShape(12.dp)).background(Kc.card) else Modifier)) {
        if (i > 0) KLine()
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KTick(b.done, 22, 7) { if (b.text.isNotBlank()) e.tick(b) }
            val style = txStyle(15.5, color = if (b.done) Kc.faint else Kc.ink, line = 23.0, strike = b.done)
            if (!b.done && (e.active == b.id || e.want?.first == b.id || b.text.isBlank())) {
                BlockField(e, b, style, hint, Modifier.weight(1f))
                if (b.text.isNotBlank() && e.active == b.id) KIcon(Ki.close, Kc.faint, 15, 26) { e.remove(b) }
            } else {
                val price = NoteSum.read(b.text).takeIf { it.sum }?.value
                val (name, qty) = if (price != null) b.text.trim() to "" else NoteQty.split(b.text)
                Row(Modifier.weight(1f).clickable(interactionSource = null, indication = null) { if (!b.done) { e.active = b.id; e.want = b.id to b.text.length } }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tx(name, 15.5, color = if (b.done) Kc.faint else Kc.ink, line = 23.0, strike = b.done, modifier = Modifier.weight(1f))
                    if (price != null) Tx(money(price, bn), 13.5, 600, if (b.done) Kc.faint else Kc.blue, lines = 1) else if (qty.isNotEmpty()) Tx(qty, 13.5, color = Kc.muted, lines = 1)
                    // A name of a template waits for how much of it
                    else if (b.text.endsWith(" ") && !b.done) Tx(t("how much", "পরিমাণ লিখুন"), 13.0, color = Kc.faint, lines = 1)
                }
            }
            if (open != null) Box(Modifier.size(width = 17.dp, height = 23.dp).pointerInput(b.id) {
                detectVerticalDragGestures(
                    onDragStart = { e.mark(true); drag.id = b.id; drag.y = 0f }, onDragEnd = { drag.id = 0L; drag.y = 0f; e.changed() }, onDragCancel = { drag.id = 0L; drag.y = 0f; e.changed() },
                ) { change, dy ->
                    change.consume()
                    drag.y += dy
                    // Past the middle of its neighbour the two change their places
                    val rows = e.blocks.filter { it.kind == NoteKind.TASK && !it.done }
                    val at = rows.indexOfFirst { it.id == b.id }
                    val next = rows.getOrNull(at + 1)
                    val before = rows.getOrNull(at - 1)
                    if (drag.y > 0f && next != null) { val h = drag.heights[next.id] ?: 0; if (h > 0 && drag.y > h * 0.55f) { e.swap(rows[at], next); drag.y -= h } }
                    else if (drag.y < 0f && before != null) { val h = drag.heights[before.id] ?: 0; if (h > 0 && drag.y < -h * 0.55f) { e.swap(rows[at], before); drag.y += h } }
                }
            }, contentAlignment = Alignment.Center) { SvgIcon(Ki.grip, 17.dp, if (WhiteLook.on) Color(0xFFB4BAC3) else Kc.faint, 2.6f) }
        }
    }
}
