package com.lantechbd.onemate.engine

/**
 * v0.1.455: the one list of shortcuts of the app, as plain Kotlin so it can be tested. The folder of the shortcut key shows all of
 * it, the "Mine" tab of the home page shows it without the eight pages of the start. Taking one away never touches the tool or its data.
 */
object ShortcutList {
    /** One shortcut: the link it opens (see Places) and a name of the user's own, empty when it has the name of its page. */
    data class Item(val id: String, val own: String = "")

    /**
     * What the folder begins with after the app is installed (v0.1.457, the owner's own choice; before, it was the eight pages of the
     * calculator). Every one of them can be taken away; Reset brings them back.
     */
    val FIRST = listOf(
        "page:basic", "page:sci", "page:conv", "tool:ev_religion", "tool:ev_torch", "tool:notebook", "tool:scan", "tool:ev_bazaar", "tool:ev_clock",
        "tool:ev_religion@qibla", "tool:ev_cashbook",
    )

    /** The three pages of the calculator: they stand in the folder only, not in the "Mine" tab of the home page. */
    val PAGES = listOf("page:basic", "page:sci", "page:conv")
    val start: List<Item> get() = FIRST.map { Item(it) }

    /** More than this is never kept, so a folder stays quick to draw. */
    const val MOST = 120

    fun encode(list: List<Item>): String = list.joinToString("\n") { clean(it.id) + "\t" + clean(it.own) }

    /** Null or a text from before v0.1.455 gives the start set; an empty text is a folder the user has emptied. */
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

    /** The shortcuts of the "Mine" tab: all but the pages of the calculator. */
    fun mine(list: List<Item>): List<Item> = list.filter { it.id !in PAGES }

    /** The shortcuts of the "Mine" tab in a new order; the pages of the calculator keep their places in the folder. */
    fun orderMine(list: List<Item>, mine: List<Item>): List<Item> {
        val next = ArrayDeque(mine.filter { m -> list.any { it.id == m.id } })
        return list.map { if (it.id in PAGES) it else next.removeFirstOrNull() ?: it }.distinctBy { it.id }.let { l -> if (l.size == list.size) l else list }
    }

    /** Reset: the start set is back, in front and in its order; what the user added stays behind it. */
    fun reset(list: List<Item>): List<Item> = start + list.filter { it.id !in FIRST }

    /** Is there anything that [reset] would change? The ones in [hidden] are not on the screen, so they do not count. */
    fun changed(list: List<Item>, hidden: Set<String> = emptySet()): Boolean = reset(list).filter { it.id !in hidden } != list.filter { it.id !in hidden }
}
