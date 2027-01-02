package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.lantechbd.onemate.data.NoteStore
import com.lantechbd.onemate.engine.NoteBlock
import com.lantechbd.onemate.engine.NoteDoc
import com.lantechbd.onemate.engine.NoteKind
import com.lantechbd.onemate.engine.NoteMark
import com.lantechbd.onemate.engine.NoteMarks

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples K3 to K5): the note that is being written: its parts, the cursor, undo and redo, and saving by itself.
// ---------------------------------------------------------------------------------------------

/** One part of the note while it is written. */
internal class EditBlock(val id: Long, kind: Int, text: String = "", marks: List<NoteMark> = emptyList(), done: Boolean = false, val photo: Long = 0L) {
    var kind by mutableStateOf(kind)
    var value by mutableStateOf(TextFieldValue(text, TextRange(text.length)))
    var marks by mutableStateOf(marks)
    var done by mutableStateOf(done)
    val text: String get() = value.text
}

/** [keep] is true for a new note that begins with something of the user, such as a photo or spoken words; an untouched template is not kept. */
internal class NoteEdit(start: NoteDoc, private val keep: Boolean = false) {
    /** All of the note but its name and its parts. */
    var doc by mutableStateOf(start)
    var title by mutableStateOf(start.title)
    val blocks = mutableStateListOf<EditBlock>()
    /** The part with the cursor, 0 = none. */
    var active by mutableStateOf(0L)
    /** A part that should get the cursor, and the place in it. */
    var want by mutableStateOf<Pair<Long, Int>?>(null)
    /** The style of the next letters. */
    var style by mutableStateOf(0)
    var version by mutableStateOf(0)
        private set
    var saved by mutableStateOf(0)
        private set
    /** False for a new note that was not written yet. */
    val begun: Boolean get() = version > 0 || keep || old != null
    var undos by mutableStateOf(0)
        private set
    var redos by mutableStateOf(0)
        private set

    private var old: NoteDoc? = NoteStore.note(start.id)
    private var nextId = 1L
    private val past = ArrayList<NoteDoc>()
    private val future = ArrayList<NoteDoc>()
    private var lastMark = 0L
    private var oldAt = System.currentTimeMillis()
    private var kept = false

    init { fill(start); if (start.blank) want = blocks.firstOrNull { it.kind != NoteKind.PHOTO }?.let { it.id to 0 } }

    private fun fill(d: NoteDoc) {
        blocks.clear()
        d.blocks.forEach { blocks.add(EditBlock(nextId++, it.kind, it.text, it.marks, it.done, it.photo)) }
        if (blocks.none { it.kind != NoteKind.PHOTO } || blocks.last().kind == NoteKind.PHOTO) blocks.add(EditBlock(nextId++, plain()))
        tail()
    }

    /** What an empty line of this note is. */
    private fun plain(): Int = when (doc.type) { 1 -> NoteKind.TASK; 2 -> NoteKind.SUM; else -> NoteKind.TEXT }

    /** A calculation always has an empty line at its end for the next one. */
    private fun tail() { if (doc.type == 2 && blocks.lastOrNull()?.let { it.kind == NoteKind.SUM && it.text.isBlank() } != true) blocks.add(EditBlock(nextId++, NoteKind.SUM)) }

    fun now(): NoteDoc {
        val b = blocks.map { NoteBlock(it.kind, it.text, it.marks, it.done, it.photo) }
        // Empty lines at the end are not kept
        return doc.copy(title = title, blocks = b.dropLastWhile { it.photo == 0L && it.text.isBlank() })
    }

    /** Remembers how the note is before a change; letters typed one after the other count as one. */
    fun mark(big: Boolean) {
        val t = System.currentTimeMillis()
        if (big || t - lastMark > 1500L || past.isEmpty()) { past.add(now()); if (past.size > 80) past.removeAt(0); future.clear(); undos = past.size; redos = 0 }
        lastMark = if (big) 0L else t
    }
    fun changed() { version++ }

    fun undo() { if (past.isEmpty()) return; future.add(now()); load(past.removeAt(past.size - 1)) }
    fun redo() { if (future.isEmpty()) return; past.add(now()); load(future.removeAt(future.size - 1)) }
    private fun load(d: NoteDoc) {
        val at = blocks.indexOfFirst { it.id == active }
        title = d.title
        fill(d)
        active = 0L
        blocks.getOrNull(at.coerceAtMost(blocks.size - 1))?.takeIf { at >= 0 && it.kind != NoteKind.PHOTO }?.let { want = it.id to it.text.length }
        undos = past.size
        redos = future.size
        lastMark = 0L
        version++
    }
    /** Puts an older text in the place of this one; undo brings this one back. */
    fun replace(d: NoteDoc) { mark(true); doc = doc.copy(type = d.type); title = d.title; fill(d); active = 0L; version++ }

    fun name(s: String) { if (s == title) return; mark(false); title = s.replace("\n", " ").take(120); changed() }

    // ---- typing ----

    private fun hold(): EditBlock? = blocks.firstOrNull { it.id == active && it.kind != NoteKind.PHOTO }

    fun type(b: EditBlock, v: TextFieldValue) {
        val was = b.value
        if (v.text == was.text) { if (v.selection != was.selection) style = NoteMarks.over(v.text.length, b.marks, v.selection.min, v.selection.max); b.value = v; return }
        mark(false)
        val marks = NoteMarks.shift(was.text, v.text, v.selection.end, b.marks, style)
        if (b.kind != NoteKind.TEXT && '\n' in v.text) split(b, v, marks) else { b.marks = marks; b.value = v }
        tail()
        changed()
    }

    /** Enter in a point, a task or a sum begins the next one; in an empty point it goes back to plain text. */
    private fun split(b: EditBlock, v: TextFieldValue, marks: List<NoteMark>) {
        if (v.text.isBlank()) { if (doc.type == 0) b.kind = NoteKind.TEXT; b.value = TextFieldValue(""); b.marks = emptyList(); return }
        val lines = v.text.split('\n')
        val next = if (b.kind == NoteKind.HEAD) NoteKind.TEXT else b.kind
        val cursor = v.selection.end
        var at = 0
        var place = blocks.indexOf(b)
        lines.forEachIndexed { i, line ->
            val cut = NoteMarks.cut(marks, at, at + line.length)
            val holder = if (i == 0) b.also { it.value = TextFieldValue(line, TextRange(line.length)); it.marks = cut } else EditBlock(nextId++, next, line, cut).also { blocks.add(++place, it) }
            if (cursor in at..at + line.length && (i > 0 || lines.size == 1)) want = holder.id to cursor - at
            at += line.length + 1
        }
        // A sum had its empty line already; two of them are not needed
        if (doc.type == 2) while (blocks.size > place + 1 && blocks[place].kind == NoteKind.SUM && blocks[place].text.isBlank() && blocks[place + 1].let { it.kind == NoteKind.SUM && it.text.isBlank() }) blocks.removeAt(place + 1)
    }

    /** Delete at the very beginning of a part: a point becomes plain text, plain text joins the part above. */
    fun back(b: EditBlock) {
        val i = blocks.indexOf(b)
        if (i < 0) return
        if (doc.type == 0 && b.kind != NoteKind.TEXT) { mark(true); b.kind = NoteKind.TEXT; changed(); return }
        if (i == 0) return
        val p = blocks[i - 1]
        if (p.kind == NoteKind.PHOTO) { if (b.text.isEmpty() && i < blocks.size - 1) { mark(true); blocks.removeAt(i); changed() }; return }
        if (doc.type == 2 && b.text.isBlank() && i == blocks.size - 1) { want = p.id to p.text.length; return }
        mark(true)
        val at = p.text.length
        p.marks = p.marks + NoteMarks.moved(b.marks, at)
        p.value = TextFieldValue(p.text + b.text, TextRange(at))
        blocks.removeAt(i)
        want = p.id to at
        changed()
    }

    // ---- the row of buttons ----

    /** Makes the lines with the cursor a heading, points, tasks or sums; the same button again makes them plain text. */
    fun become(kind: Int) {
        mark(true)
        val b = hold()
        if (b == null) { val last = blocks.lastOrNull()?.takeIf { it.kind != NoteKind.PHOTO && it.text.isBlank() }; val n = last?.also { it.kind = kind } ?: EditBlock(nextId++, kind).also { blocks.add(it) }; want = n.id to 0; changed(); return }
        if (b.kind != NoteKind.TEXT) { b.kind = if (b.kind == kind) NoteKind.TEXT else kind; want = b.id to b.value.selection.end; changed(); return }
        if (kind == NoteKind.TEXT) return
        val text = b.text
        val sel = b.value.selection
        val from = if (sel.min == 0) 0 else text.lastIndexOf('\n', sel.min - 1) + 1
        val to = text.indexOf('\n', sel.max).let { if (it < 0) text.length else it }
        val out = ArrayList<EditBlock>()
        if (from > 0) out.add(EditBlock(nextId++, NoteKind.TEXT, text.substring(0, from - 1), NoteMarks.cut(b.marks, 0, from - 1)))
        var at = from
        while (true) {
            val end = text.indexOf('\n', at).let { if (it < 0 || it > to) to else it }
            val here = sel.end in at..end
            // The line with the cursor keeps its number, so the keyboard stays open
            val n = EditBlock(if (here) b.id else nextId++, kind, text.substring(at, end), NoteMarks.cut(b.marks, at, end))
            if (here) want = n.id to sel.end - at
            out.add(n)
            if (end >= to) break
            at = end + 1
        }
        if (to < text.length) out.add(EditBlock(nextId++, NoteKind.TEXT, text.substring(to + 1), NoteMarks.cut(b.marks, to + 1, text.length)))
        val i = blocks.indexOf(b)
        blocks.removeAt(i)
        blocks.addAll(i, out)
        changed()
    }

    /** The kind of the part with the cursor. */
    val kind: Int get() = hold()?.kind ?: plain()

    fun paint(s: Int) {
        val b = hold() ?: return
        val sel = b.value.selection
        if (sel.collapsed) { style = style xor s; return }
        mark(true)
        b.marks = NoteMarks.toggle(b.text.length, b.marks, sel.min, sel.max, s)
        style = NoteMarks.over(b.text.length, b.marks, sel.min, sel.max)
        changed()
    }

    /** Words that were spoken or taken from the calculator come to the cursor, or to the end. */
    fun insert(s: String) {
        mark(true)
        val b = hold() ?: blocks.lastOrNull { it.kind != NoteKind.PHOTO && it.text.isBlank() } ?: EditBlock(nextId++, plain()).also { blocks.add(it) }
        val sel = b.value.selection
        val head = b.text.substring(0, sel.min)
        val add = (if (head.isNotEmpty() && !head.last().isWhitespace()) " " else "") + s.trim()
        val next = head + add + b.text.substring(sel.max)
        b.marks = NoteMarks.shift(b.text, next, head.length + add.length, b.marks, 0)
        b.value = TextFieldValue(next, TextRange(head.length + add.length))
        want = b.id to head.length + add.length
        tail()
        changed()
    }

    /** A photo comes under the line with the cursor, with a line to write on after it. */
    fun photo(id: Long) {
        mark(true)
        val b = hold()
        var i = if (b == null) blocks.size else blocks.indexOf(b) + 1
        if (b != null && b.kind == NoteKind.TEXT) {
            val end = b.text.indexOf('\n', b.value.selection.end).let { if (it < 0) b.text.length else it }
            if (end < b.text.length) { val rest = EditBlock(nextId++, NoteKind.TEXT, b.text.substring(end + 1), NoteMarks.cut(b.marks, end + 1, b.text.length)); b.marks = NoteMarks.cut(b.marks, 0, end); b.value = TextFieldValue(b.text.substring(0, end), TextRange(end)); blocks.add(i, rest) }
        }
        // An empty last line does not stay above the photo
        if (b == null) while (i > 0 && blocks[i - 1].let { it.kind != NoteKind.PHOTO && it.text.isBlank() }) { i--; blocks.removeAt(i) }
        blocks.add(i, EditBlock(nextId++, NoteKind.PHOTO, photo = id))
        if (i == blocks.size - 1) blocks.add(EditBlock(nextId++, if (doc.type == 2) NoteKind.SUM else NoteKind.TEXT))
        changed()
    }

    fun remove(b: EditBlock) { mark(true); blocks.remove(b); if (blocks.none { it.kind != NoteKind.PHOTO }) blocks.add(EditBlock(nextId++, plain())); tail(); changed() }

    // ---- tasks ----

    fun tick(b: EditBlock) { mark(true); b.done = !b.done; if (active == b.id && doc.type == 1) active = 0L; changed() }
    fun untickAll() { mark(true); blocks.forEach { it.done = false }; changed() }
    fun addTask(): EditBlock {
        // An empty one that waits already is used
        val have = blocks.firstOrNull { it.kind == NoteKind.TASK && !it.done && it.text.isBlank() }
        val n = have ?: EditBlock(nextId++, NoteKind.TASK).also { blocks.add(it) }
        want = n.id to 0
        active = n.id
        return n
    }
    /** Lets two tasks change their places. */
    fun swap(a: EditBlock, b: EditBlock) { val i = blocks.indexOf(a); val k = blocks.indexOf(b); if (i < 0 || k < 0) return; blocks[i] = b; blocks[k] = a }

    // ---- saving ----

    /** Saves what was changed. [last] when the page is left: a note without a word is not kept. */
    fun save(context: Context, last: Boolean = false) {
        val d = now()
        if (d.blank) {
            if (last && version != saved && NoteStore.note(d.id)?.gone == 0L) { NoteStore.toBin(context, d.id); saved = version }
            return
        }
        val stored = NoteStore.note(d.id) != null
        if (version == saved && (stored || (version == 0 && !keep))) return
        // The text before this visit is kept, and one more after each ten minutes of writing
        val t = System.currentTimeMillis()
        val before = old
        if (before != null && !kept && !before.blank && (before.title != d.title || before.blocks != d.blocks)) { NoteStore.keepOld(context, before); kept = true; oldAt = t }
        else if ((kept || before == null) && t - oldAt > 600_000L) { NoteStore.note(d.id)?.let { NoteStore.keepOld(context, it) }; oldAt = t }
        doc = doc.copy(changed = t)
        NoteStore.put(context, d.copy(changed = t))
        saved = version
    }

    /** A change of the folder, the pin, the reminder or the lock; the time of the last change stays. */
    fun set(context: Context, next: NoteDoc) { doc = next; if (NoteStore.note(next.id) != null) NoteStore.put(context, now().copy(changed = next.changed)) else changed() }
}
