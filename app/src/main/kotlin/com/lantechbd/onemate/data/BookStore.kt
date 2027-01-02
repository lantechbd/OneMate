package com.lantechbd.onemate.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.Book
import com.lantechbd.onemate.engine.BookList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/** v0.1.457: the books on the phone, how far each was read and its bookmarks. The files lie in the app's own folder. */
object BookStore {
    private const val PREFS = "onemate_books"

    /** The books on the phone with the size of their files. */
    var have by mutableStateOf<Map<String, Long>>(emptyMap())
        private set

    /** Where the reader stopped (0 = the cover), the number of pages and the bookmarks of each book. */
    var places by mutableStateOf<Map<String, Int>>(emptyMap())
        private set
    var counts by mutableStateOf<Map<String, Int>>(emptyMap())
        private set
    var marks by mutableStateOf<Map<String, Set<Int>>>(emptyMap())
        private set

    /** The books that were opened, the last one first. */
    var opened by mutableStateOf<List<String>>(emptyList())
        private set

    /** The sizes the site told; kept, so they are also known without the internet. */
    var sizes by mutableStateOf<Map<String, Long>>(emptyMap())
        private set

    /** 0 = white, 1 = cream, 2 = night: the paper of the reader; its light 0 to 100, -1 = as the phone is set. */
    var paper by mutableStateOf(1)
        private set
    var light by mutableStateOf(-1)
        private set
    private var loaded = false

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun folder(context: Context) = File(context.filesDir, "books")
    private fun name(b: Book) = b.id + if (b.chart) ".jpg" else ".pdf"
    fun file(context: Context, b: Book): File = File(folder(context), name(b))
    private val all: List<Book> get() = BookList.all

    fun ensure(context: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(context)
        places = all.associate { it.id to p.getInt("at_${it.id}", 0) }.filterValues { it > 0 }
        counts = all.associate { it.id to p.getInt("pages_${it.id}", 0) }.filterValues { it > 0 }
        sizes = all.associate { it.id to p.getLong("size_${it.id}", 0L) }.filterValues { it > 0L }
        marks = all.associate { b -> b.id to (p.getString("marks_${b.id}", "") ?: "").split(',').mapNotNull { it.toIntOrNull() }.toSet() }.filterValues { it.isNotEmpty() }
        opened = (p.getString("opened", "") ?: "").split(',').filter { id -> id.isNotEmpty() && BookList.find(id) != null }
        paper = p.getInt("paper", 1).coerceIn(0, 2)
        light = p.getInt("light", -1).coerceIn(-1, 100)
        // What was taken away in an earlier run of the app cannot be brought back any more
        folder(context).listFiles()?.filter { it.name.endsWith(".gone") }?.forEach { it.delete() }
        look(context)
    }

    /** The folder is read once; asking for every book of the list by itself would take longer (v0.1.458). */
    private fun look(context: Context) {
        val there = folder(context).listFiles()?.associate { it.name to it.length() }.orEmpty()
        have = if (there.isEmpty()) emptyMap() else all.mapNotNull { b -> there[name(b)]?.takeIf { it > 0L }?.let { b.id to it } }.toMap()
    }

    fun setPaper(context: Context, v: Int) { paper = v; prefs(context).edit().putInt("paper", v).apply() }
    fun setLight(context: Context, v: Int) { light = v; prefs(context).edit().putInt("light", v).apply() }

    /** The book was opened: it stands first in the list of what is being read. */
    fun open(context: Context, id: String, pages: Int) {
        opened = (listOf(id) + opened.filter { it != id }).take(40)
        prefs(context).edit().putString("opened", opened.joinToString(",")).apply()
        if (counts[id] != pages) { counts = counts + (id to pages); prefs(context).edit().putInt("pages_$id", pages).apply() }
    }

    fun at(context: Context, id: String, page: Int) {
        if ((places[id] ?: 0) == page) return
        places = places + (id to page)
        prefs(context).edit().putInt("at_$id", page).apply()
    }

    fun toggleMark(context: Context, id: String, page: Int) {
        val now = marks[id].orEmpty().let { if (page in it) it - page else it + page }
        marks = marks + (id to now)
        prefs(context).edit().putString("marks_$id", now.sorted().joinToString(",")).apply()
    }

    private fun keepSize(context: Context, id: String, size: Long) {
        if (size <= 0L || sizes[id] == size) return
        sizes = sizes + (id to size)
        prefs(context).edit().putLong("size_$id", size).apply()
    }

    /** Asks the site how large the books of [list] are, without loading them. Only for books that are seen or chosen: the whole list is long. */
    suspend fun askSizes(context: Context, list: List<Book>) {
        for (b in list) {
            if (b.id in sizes || b.id in have) continue
            val n = withContext(Dispatchers.IO) {
                try {
                    (URL(b.pdf).openConnection() as HttpURLConnection).run {
                        requestMethod = "HEAD"; connectTimeout = 12000; readTimeout = 12000
                        setRequestProperty("User-Agent", "OneMate"); setRequestProperty("Accept-Encoding", "identity")
                        // A book that is gone answers with a page of the site
                        val n = if (responseCode == 200 && contentType?.startsWith("text/html") != true) contentLengthLong else 0L
                        disconnect()
                        n
                    }
                } catch (e: java.io.IOException) { -1L } catch (e: SecurityException) { -1L }
            }
            if (n < 0L) return
            keepSize(context, b.id, n)
        }
    }

    /** How a download ended. */
    const val DONE = 0
    const val NO_NET = 1
    const val NO_ROOM = 2
    const val NOT_ALLOWED = 3

    /**
     * Fetches a book from its publisher. A part that was loaded before is kept and only the rest is fetched. [onBytes] is told what is
     * there and the whole size; it answers false when the download may not go on (only on Wi-Fi, and that is gone).
     */
    suspend fun bring(context: Context, b: Book, onBytes: (Long, Long) -> Boolean): Int {
        val to = file(context, b)
        if (to.exists()) return DONE
        val part = File(to.path + ".part")
        val result = withContext(Dispatchers.IO) {
            try {
                to.parentFile?.mkdirs()
                fetch(context, b, to, part, onBytes)
            } catch (e: java.io.IOException) { NO_NET } catch (e: SecurityException) { NO_NET }
        }
        look(context)
        return result
    }

    private suspend fun fetch(context: Context, b: Book, to: File, part: File, onBytes: (Long, Long) -> Boolean): Int {
        var from = if (part.exists()) part.length() else 0L
        val c = URL(b.pdf).openConnection() as HttpURLConnection
        c.connectTimeout = 20000
        c.readTimeout = 30000
        c.setRequestProperty("User-Agent", "OneMate")
        c.setRequestProperty("Accept-Encoding", "identity")
        if (from > 0L) c.setRequestProperty("Range", "bytes=$from-")
        try {
            val code = c.responseCode
            if (code == 416) { part.delete(); return NO_NET }
            if (code != 200 && code != 206) return NO_NET
            if (code == 200) from = 0L
            val whole = if (c.contentLengthLong > 0L) from + c.contentLengthLong else -1L
            // Another size than before: the publisher has changed the book, so the old part does not fit
            if (from > 0L && whole > 0L && (sizes[b.id] ?: whole) != whole) { part.delete(); withContext(Dispatchers.Main) { keepSize(context, b.id, whole) }; return NO_NET }
            if (whole > 0L) {
                withContext(Dispatchers.Main) { keepSize(context, b.id, whole) }
                if (part.parentFile!!.usableSpace < whole - from + 20_000_000L) return NO_ROOM
            }
            var got = from
            var told = 0L
            c.inputStream.use { input ->
                FileOutputStream(part, from > 0L).use { out ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        if (!currentCoroutineContext().isActive) return NO_NET
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        got += n
                        if (got - told > 150_000L) { told = got; if (!onBytes(got, whole)) return NOT_ALLOWED }
                    }
                }
            }
            if (whole > 0L && part.length() != whole) return NO_NET
            val head = ByteArray(1024).let { a -> part.inputStream().use { val n = it.read(a); a.copyOf(n.coerceAtLeast(0)) } }
            if (!BookList.looksRight(head, b.chart)) { part.delete(); return NO_NET }
            return if (part.renameTo(to)) DONE else NO_ROOM
        } finally { c.disconnect() }
    }

    /** The part of a book that was cancelled is thrown away. */
    fun dropPart(context: Context, b: Book) { File(file(context, b).path + ".part").delete() }

    /** Takes a book off the phone; the answer brings it back. Where the reader stopped and the bookmarks are kept. */
    fun remove(context: Context, b: Book): () -> Unit {
        val app = context.applicationContext
        val f = file(app, b)
        val gone = File(f.path + ".gone")
        gone.delete()
        f.renameTo(gone)
        look(app)
        return { if (gone.exists() && !f.exists()) gone.renameTo(f); look(app) }
    }
}
