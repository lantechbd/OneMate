package com.lantechbd.onemate.engine

/**
 * v0.1.455: the one list of shortcuts of the app, as plain Kotlin so it can be tested. The folder of the shortcut key shows all of
 * it, the "Mine" tab of the home page shows it without the eight pages of the start. Taking one away never touches the tool or its data.
 */
object ShortcutList {
    /** One shortcut: the link it opens (see Places) and a name of the user's own, empty when it has the name of its page. */
    data class Item(val id: String, val own: String = "")

    /** The pages the folder begins with. */
    val FIRST = listOf("page:basic", "page:sci", "page:conv", "page:elec", "page:elcn", "page:cnc", "page:khata", "page:theme")
    val start: List<Item> get() = FIRST.map { Item(it) }

    /** More than this is never kept, so a folder stays quick to draw. */
    const val MOST = 120

    fun encode(list: List<Item>): String = list.joinToString("\n") { clean(it.id) + "\t" + clean(it.own) }

    /** Null or a text from before v0.1.455 gives the eight pages of the start; an empty text is a folder the user has emptied. */
    fun decode(text: String?): List<Item> = if (text == null) start else text.split('\n').mapNotNull { line ->
        val at = line.indexOf('\t')
        val id = (if (at < 0) line else line.substring(0, at)).trim()
        if (id.isEmpty()) null else Item(id, if (at < 0) "" else line.substring(at + 1).trim())
    }.distinctBy { it.id }.take(MOST)

    private fun clean(s: String): String = s.replace('\n', ' ').replace('\t', ' ').trim()

    /** Adds a shortcut at the end, or gives the one that is there another name. */
    fun put(list: List<Item>, id: String, own: String = ""): List<Item> =
        if (list.any { it.id == id }) list.map { if (it.id == id) Item(id, clean(own)) else it } else if (list.size >= MOST) list else list + Item(id, clean(own))

    fun without(list: List<Item>, id: String): List<Item> = list.filter { it.id != id }

    /** The user's own shortcuts: all but the eight pages of the start. */
    fun mine(list: List<Item>): List<Item> = list.filter { it.id !in FIRST }

    /** The user's own shortcuts in a new order; the pages of the start keep their places in the folder. */
    fun orderMine(list: List<Item>, mine: List<Item>): List<Item> {
        val next = ArrayDeque(mine.filter { m -> list.any { it.id == m.id } })
        return list.map { if (it.id in FIRST) it else next.removeFirstOrNull() ?: it }.distinctBy { it.id }.let { l -> if (l.size == list.size) l else list }
    }

    /** Reset: the eight pages are all back, in front and in their order; the user's own shortcuts stay behind them. */
    fun reset(list: List<Item>): List<Item> = start + mine(list)

    /** Is there anything that [reset] would change? The ones in [hidden] are not on the screen, so they do not count. */
    fun changed(list: List<Item>, hidden: Set<String> = emptySet()): Boolean = reset(list).filter { it.id !in hidden } != list.filter { it.id !in hidden }
}
