package com.lantechbd.onemate.engine

/** One note of the notebook; [time] is when it was last changed (milliseconds since 1970). */
class Note(val id: Long, val title: String, val body: String, val time: Long)

/** Turns the list of notes into one text for the phone's storage and back. */
object NotebookStore {
    private const val FIELD = '\u0001'
    private const val RECORD = '\u0002'

    private fun clean(s: String) = s.replace(FIELD, ' ').replace(RECORD, ' ')

    fun encode(notes: List<Note>): String =
        notes.joinToString(RECORD.toString()) { clean(it.id.toString()) + FIELD + clean(it.title) + FIELD + clean(it.body) + FIELD + it.time }

    fun decode(text: String): List<Note> {
        if (text.isEmpty()) return emptyList()
        return text.split(RECORD).mapNotNull { rec ->
            val f = rec.split(FIELD)
            if (f.size < 4) null else Note(f[0].toLongOrNull() ?: return@mapNotNull null, f[1], f[2], f[3].toLongOrNull() ?: 0L)
        }
    }

    /** Notes with the newest change first, filtered by [query] (title or text, case ignored). */
    fun visible(notes: List<Note>, query: String): List<Note> {
        val q = query.trim().lowercase()
        return notes.filter { q.isEmpty() || it.title.lowercase().contains(q) || it.body.lowercase().contains(q) }.sortedByDescending { it.time }
    }
}
