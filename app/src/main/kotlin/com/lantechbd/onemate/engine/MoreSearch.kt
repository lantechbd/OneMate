package com.lantechbd.onemate.engine

/** Matching of the words typed into the search box of the More page. */
object MoreSearch {
    private val SEPARATORS = Regex("[\\s/(),.&:·+\\-]+")

    /**
     * How well the typed [query] fits an entry known by [names]: 0 a name starts with it, 1 every typed word starts a word
     * of a name, 2 every typed word is found inside a name or in [extra]. Null when it does not fit. A single letter only
     * counts at the start of a word, otherwise nearly everything would fit.
     */
    fun rank(query: String, names: List<String>, extra: String = ""): Int? {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return null
        val lower = names.map { it.lowercase() }
        if (lower.any { it.startsWith(q) }) return 0
        val words = q.split(Regex("\\s+"))
        val starts = lower.flatMap { it.split(SEPARATORS) }.filter { it.isNotEmpty() }
        if (words.all { w -> starts.any { it.startsWith(w) } }) return 1
        val more = extra.lowercase()
        val everyStart = starts + more.split(SEPARATORS)
        val all = lower.joinToString(" ") + " " + more
        val fits = words.all { w -> if (w.length == 1) everyStart.any { it.startsWith(w) } else w in all }
        return if (fits) 2 else null
    }

    /** The entries of [pool] that fit [query], best first; entries that fit equally well keep their order. */
    fun <T> filter(query: String, pool: List<T>, names: (T) -> List<String>, extra: (T) -> String = { "" }): List<T> =
        pool.mapNotNull { item -> rank(query, names(item), extra(item))?.let { item to it } }.sortedBy { it.second }.map { it.first }
}
