package com.lantechbd.onemate.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.CalEvent
import com.lantechbd.onemate.engine.NoteBlock
import com.lantechbd.onemate.engine.NoteCodec
import com.lantechbd.onemate.engine.NoteDoc
import com.lantechbd.onemate.engine.NoteFolder
import com.lantechbd.onemate.engine.NoteKind
import com.lantechbd.onemate.engine.NoteText
import com.lantechbd.onemate.engine.NotebookStore
import com.lantechbd.onemate.engine.SavedCells
import com.lantechbd.onemate.engine.SavedRow
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.Executors

/**
 * v0.1.454 (samples K1 to K8): all notes, their folders, photos and older texts. They stay on this phone. The notes of the old Notebook
 * are taken over once; their old place is not touched.
 */
object NoteStore {
    private const val PREFS = "onemate_notes"
    private const val OLD = "onemate_notebook"
    private const val DAY = 86_400_000L
    const val BIN_DAYS = 30
    const val VERSIONS = 20

    var notes by mutableStateOf<List<NoteDoc>>(emptyList())
        private set
    var folders by mutableStateOf(listOf(NoteFolder(1, "", 0), NoteFolder(2, "", 1), NoteFolder(3, "", 2), NoteFolder(4, "", 3)))
        private set
    /** Pinned notes side by side. */
    var grid by mutableStateOf(true)
        private set
    /** 0 newest first, 1 oldest first, 2 by name, 3 by reminder. */
    var sort by mutableStateOf(0)
        private set
    var searches by mutableStateOf<List<String>>(emptyList())
        private set
    /** Set when the app was opened from the reminder of a note. */
    var openAsked by mutableStateOf(0L)

    private var loaded = false
    private var lastId = 0L
    private val writer = Executors.newSingleThreadExecutor { r -> Thread(r, "notes").apply { isDaemon = true } }
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun folder(context: Context) = File(context.filesDir, "notes").apply { mkdirs() }

    val live: List<NoteDoc> get() = notes.filter { it.gone == 0L }

    fun newId(): Long { lastId = maxOf(lastId + 1L, System.currentTimeMillis()); return lastId }
    fun note(id: Long): NoteDoc? = notes.firstOrNull { it.id == id }

    fun ensure(context: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(context)
        grid = p.getBoolean("grid", true)
        sort = p.getInt("sort", 0)
        searches = (p.getString("searches", null) ?: "").split('\n').filter { it.isNotEmpty() }
        p.getString("folders", null)?.let { s -> folders = s.split('\n').filter { it.isNotEmpty() }.map { SavedCells(it) }.map { NoteFolder(it.int(0), it.text(1), it.int(2)) } }
        val f = File(folder(context), "notes.txt")
        val spare = File(folder(context), "notes.bak")
        fun read(x: File): List<NoteDoc>? = try { if (x.exists()) x.readText().split('\n').filter { it.isNotEmpty() }.mapNotNull { NoteCodec.read(it) } else null } catch (ex: java.io.IOException) { null }
        // The new file is only waiting when the phone stopped between the two steps of a save; then it is complete
        notes = read(f) ?: read(File(folder(context), "notes.new")) ?: read(spare) ?: emptyList()
        lastId = notes.maxOfOrNull { it.id } ?: 0L
        if (!p.getBoolean("moved", false)) takeOver(context)
        purge(context)
        renew(context)
    }

    /** The notes of the old Notebook come in as they are; the old list stays where it was. */
    private fun takeOver(context: Context) {
        try {
            val old = NotebookStore.decode(context.getSharedPreferences(OLD, Context.MODE_PRIVATE).getString("notes", "") ?: "")
            val have = notes.map { it.id }.toSet()
            val add = old.filter { it.id !in have && it.id > 0L }.map { NoteDoc(it.id, 0, it.title, listOf(NoteBlock(NoteKind.TEXT, it.body)), made = it.id.coerceAtMost(System.currentTimeMillis()), changed = it.time) }
            if (add.isNotEmpty()) { notes = notes + add; lastId = maxOf(lastId, notes.maxOf { it.id }) }
            // Only after they are safely written the old list is not read again
            if (add.isEmpty() || store(context, folder(context), notes.joinToString("\n") { NoteCodec.row(it) })) prefs(context).edit().putBoolean("moved", true).apply()
        } catch (ex: Exception) { ProblemLog.add(context, "Notes", "Old notes: $ex") }
    }

    private fun write(context: Context) {
        val text = notes.joinToString("\n") { NoteCodec.row(it) }
        val dir = folder(context)
        writer.execute { store(context, dir, text) }
    }

    /** The new file is complete before it takes the place of the old one. */
    private fun store(context: Context, dir: File, text: String): Boolean = try {
        val fresh = File(dir, "notes.new")
        fresh.writeText(text)
        val f = File(dir, "notes.txt")
        if (f.exists()) { val b = File(dir, "notes.bak"); b.delete(); f.renameTo(b) }
        if (!fresh.renameTo(f)) f.writeText(text)
        true
    } catch (ex: java.io.IOException) { ProblemLog.add(context, "Notes", "Save: $ex"); false }

    /** Saves a new or changed note. */
    fun put(context: Context, n: NoteDoc) {
        ensure(context)
        notes = if (notes.any { it.id == n.id }) notes.map { if (it.id == n.id) n else it } else notes + n
        write(context)
        sync(context, n)
        NoteAlerts.schedule(context)
    }

    fun toBin(context: Context, id: Long) { val n = note(id) ?: return; drop(context, n.event); put(context, n.copy(gone = System.currentTimeMillis(), pinned = false, event = 0L)) }
    fun restore(context: Context, id: Long) { note(id)?.let { put(context, it.copy(gone = 0L)) } }

    fun removeForever(context: Context, ids: Set<Long>) {
        notes.filter { it.id in ids }.forEach { n -> n.photos.forEach { photoFile(context, it).delete() }; File(folder(context), "old-${n.id}.txt").delete(); drop(context, n.event) }
        notes = notes.filter { it.id !in ids }
        write(context)
        NoteAlerts.schedule(context)
    }

    private fun purge(context: Context) { val now = System.currentTimeMillis(); val over = notes.filter { it.gone > 0L && now - it.gone > BIN_DAYS * DAY }.map { it.id }.toSet(); if (over.isNotEmpty()) removeForever(context, over) }

    /** In a new week the ticks of the weekly lists go away. */
    fun renew(context: Context) {
        CalendarStore.ensure(context)
        val week = NoteText.week(LocalDate.now().toEpochDay(), CalendarStore.settings.weekStart)
        if (notes.none { it.weekly && it.week != week }) return
        notes = notes.map { n -> if (!n.weekly || n.week == week) n else n.copy(week = week, blocks = n.blocks.map { if (it.kind == NoteKind.TASK && it.done) it.copy(done = false) else it }) }
        write(context)
    }

    // ---- older texts ----

    /** Keeps how the note was before this visit; the last [VERSIONS] are kept. */
    fun keepOld(context: Context, n: NoteDoc) {
        if (n.blank) return
        val f = File(folder(context), "old-${n.id}.txt")
        val line = NoteCodec.row(n)
        writer.execute { try { val had = if (f.exists()) f.readText().split('\n').filter { it.isNotEmpty() } else emptyList(); if (had.lastOrNull() != line) f.writeText((had + line).takeLast(VERSIONS).joinToString("\n")) } catch (ex: java.io.IOException) { } }
    }

    /** The older texts of a note, the newest first. */
    fun olds(context: Context, id: Long): List<NoteDoc> = try { File(folder(context), "old-$id.txt").let { f -> if (f.exists()) f.readText().split('\n').filter { it.isNotEmpty() }.mapNotNull { NoteCodec.read(it) }.reversed() else emptyList() } } catch (ex: java.io.IOException) { emptyList() }

    // ---- photos ----

    fun photoFile(context: Context, id: Long) = File(File(folder(context), "photos").apply { mkdirs() }, "$id.jpg")

    /** Keeps a picture (at most 1600 px on its long side) and gives its number, or 0. */
    fun keepPhoto(context: Context, bitmap: Bitmap): Long = try {
        val id = newId()
        photoFile(context, id).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        id
    } catch (ex: Exception) { 0L }

    fun photo(context: Context, id: Long, wide: Int = 1600): Bitmap? = try {
        val f = photoFile(context, id)
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, size)
        var step = 1
        while (size.outWidth / (step * 2) >= wide) step *= 2
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = step })
    } catch (ex: Exception) { null }

    // ---- the calendar ----

    private fun drop(context: Context, event: Long) { if (event != 0L) { CalendarStore.ensure(context); if (CalendarStore.events.any { it.id == event }) CalendarStore.saveEvents(context, CalendarStore.events.filter { it.id != event }) } }

    /** The day under which a note stands in the calendar: that of its reminder, or the day it was made. */
    fun day(n: NoteDoc): LocalDate = Instant.ofEpochMilli(if (n.remind > 0L) n.remind else n.made).atZone(ZoneId.systemDefault()).toLocalDate()

    /** Shows the note in the calendar or takes it out. */
    fun inCalendar(context: Context, n: NoteDoc, on: Boolean): NoteDoc {
        if (!on) { drop(context, n.event); return n.copy(event = 0L) }
        CalendarStore.ensure(context)
        val id = System.currentTimeMillis()
        CalendarStore.saveEvents(context, CalendarStore.events + event(n, id))
        return n.copy(event = id)
    }

    private fun event(n: NoteDoc, id: Long): CalEvent {
        val at = if (n.remind > 0L) Instant.ofEpochMilli(n.remind).atZone(ZoneId.systemDefault()) else null
        // The note reminds by itself, so the calendar stays silent
        return CalEvent(id, 4, if (n.locked) "" else n.title.ifBlank { NoteText.body(n).lineSequence().firstOrNull().orEmpty().take(60) }, day(n).toEpochDay(), at?.let { it.hour * 60 + it.minute } ?: -1)
    }

    private fun sync(context: Context, n: NoteDoc) {
        if (n.event == 0L) return
        CalendarStore.ensure(context)
        val have = CalendarStore.events.firstOrNull { it.id == n.event } ?: return
        val want = event(n, n.event)
        if (have.title != want.title || have.day != want.day || have.minute != want.minute) CalendarStore.saveEvents(context, CalendarStore.events.map { if (it.id == n.event) have.copy(title = want.title, day = want.day, minute = want.minute) else it })
    }

    // ---- choices of the page ----

    fun asGrid(context: Context, on: Boolean) { grid = on; prefs(context).edit().putBoolean("grid", on).apply() }
    fun order(context: Context, s: Int) { sort = s; prefs(context).edit().putInt("sort", s).apply() }
    fun searched(context: Context, q: String) { val s = q.trim(); if (s.length < 2) return; searches = (listOf(s) + searches.filter { !it.equals(s, ignoreCase = true) }).take(8); prefs(context).edit().putString("searches", searches.joinToString("\n")).apply() }

    private fun keepFolders(context: Context) { prefs(context).edit().putString("folders", folders.joinToString("\n") { SavedRow.row(it.id, it.name, it.ink) }).apply() }
    /** A new folder ([id] = 0) or a new name for one; gives its number. */
    fun folder(context: Context, id: Int, name: String): Int {
        val n = name.trim().take(24)
        if (n.isEmpty()) return id
        val at = if (id > 0) id else (folders.maxOfOrNull { it.id } ?: 0).coerceAtLeast(4) + 1
        folders = if (folders.any { it.id == at }) folders.map { if (it.id == at) it.copy(name = n) else it } else folders + NoteFolder(at, n, folders.size)
        keepFolders(context)
        return at
    }

    /** Takes a folder away; its notes stay, without a folder. */
    fun dropFolder(context: Context, id: Int) {
        folders = folders.filter { it.id != id }
        keepFolders(context)
        if (notes.any { it.folder == id }) { notes = notes.map { if (it.folder == id) it.copy(folder = 0) else it }; write(context) }
    }
}
