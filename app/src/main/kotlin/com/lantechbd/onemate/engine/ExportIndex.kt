package com.lantechbd.onemate.engine

/** One line of the "everything I made or exported" list: what, when, and where it went. */
data class SavedItem(val id: String, val time: Long, val title: String, val kind: String, val how: String)

/** Writes and reads the list of saved items as plain text (one item per line, newest first). */
object ExportIndex {
    private fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')

    fun encode(items: List<SavedItem>): String =
        items.joinToString("\n") { listOf(clean(it.id), it.time.toString(), clean(it.title), clean(it.kind), clean(it.how)).joinToString("\t") }

    fun decode(text: String): List<SavedItem> = text.lines().mapNotNull { line ->
        val f = line.split("\t")
        if (f.size < 5) null else f[1].toLongOrNull()?.let { SavedItem(f[0], it, f[2], f[3], f[4]) }
    }

    /** Puts [item] first; an older line with the same id is replaced; at most [limit] items are kept. */
    fun add(items: List<SavedItem>, item: SavedItem, limit: Int = 500): List<SavedItem> =
        (listOf(item) + items.filter { it.id != item.id }).take(limit)

    /** Items whose title, kind or way contains [query] (case ignored); everything when the query is blank. */
    fun filter(items: List<SavedItem>, query: String): List<SavedItem> {
        val q = query.trim().lowercase()
        return if (q.isEmpty()) items else items.filter { (it.title + " " + it.kind + " " + it.how).lowercase().contains(q) }
    }
}
