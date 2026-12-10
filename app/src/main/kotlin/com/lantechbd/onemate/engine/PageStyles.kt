package com.lantechbd.onemate.engine

/** How one page differs from the settings of the whole app. A null value (and false for [awake]) means "the same". */
data class PageStyle(
    val dark: Boolean? = null,
    val skin: Int? = null,
    val accent: Int? = null,
    /** Text size in percent of the usual size. */
    val text: Int? = null,
    val bangla: Boolean? = null,
    val full: Boolean? = null,
    /** The screen stays on while this page is open. */
    val awake: Boolean = false,
) {
    val isEmpty: Boolean get() = this == PageStyle()

    /** The skin of the page. Choosing only dark or light for a page gives it the standard look in that brightness. */
    fun skinFor(appSkin: Int): Int = skin ?: if (dark != null) 0 else appSkin
}

/**
 * The settings of single pages (the gear in the top bar). All of them travel as one text, so that they are kept on the phone
 * and in the account like every other setting: "page:d0,s3,a2,t115,l1,f0,k1|page:..." with one letter and a number each.
 * (The ";" sign is not used: the kept copy for the Previous button separates settings with it.)
 */
object PageStyles {
    const val HOME = "home"
    const val SCIENTIFIC = "sci"
    const val HISTORY = "history"
    const val KHATA = "khata"
    const val ACCOUNT = "account"
    private const val TOOL = "t."

    /** The text sizes a page can choose (100 is the usual size and is not stored). */
    val TEXT_SIZES = listOf(80, 90, 100, 115, 130)
    /** Most pages that keep settings of their own; far more than the app has. */
    const val MAX_PAGES = 80

    private val ID = Regex("[a-z][a-z0-9.]{0,30}")

    /** The name of the page the user is on. [screen] is the name of the app screen; [tool] the tool open over the calculator. */
    fun idOf(screen: String, tool: String?, scientific: Boolean): String = when {
        screen == "History" -> HISTORY
        screen == "Khata" -> KHATA
        screen == "Account" -> ACCOUNT
        // All catalog pages ("cat:...") share one set of page settings
        tool != null -> TOOL + tool.substringBefore('@').substringBefore(':').lowercase()
        scientific -> SCIENTIFIC
        else -> HOME
    }

    /** The tool of a page name, or null for the pages that are not tools. */
    fun toolOf(id: String): String? = if (id.startsWith(TOOL)) id.substring(TOOL.length) else null

    /** The pages with one page changed; a page without any setting of its own is left out. */
    fun put(pages: Map<String, PageStyle>, id: String, style: PageStyle): Map<String, PageStyle> =
        if (style.isEmpty) pages - id else if (ID.matches(id)) pages + (id to style) else pages

    fun encode(pages: Map<String, PageStyle>): String = pages.entries
        .filter { ID.matches(it.key) && !it.value.isEmpty }
        .sortedBy { it.key }
        .take(MAX_PAGES)
        .joinToString("|") { (id, s) ->
            val parts = ArrayList<String>()
            s.dark?.let { parts.add("d" + bit(it)) }
            s.skin?.let { parts.add("s$it") }
            s.accent?.let { parts.add("a$it") }
            s.text?.let { parts.add("t$it") }
            s.bangla?.let { parts.add("l" + bit(it)) }
            s.full?.let { parts.add("f" + bit(it)) }
            if (s.awake) parts.add("k1")
            id + ":" + parts.joinToString(",")
        }

    /** Reads a stored text; anything unknown or outside its limits is dropped. */
    fun decode(text: String): Map<String, PageStyle> {
        val out = LinkedHashMap<String, PageStyle>()
        for (entry in text.split("|")) {
            if (out.size >= MAX_PAGES) break
            val colon = entry.indexOf(':')
            if (colon <= 0) continue
            val id = entry.substring(0, colon)
            if (!ID.matches(id)) continue
            var s = PageStyle()
            for (part in entry.substring(colon + 1).split(",")) {
                if (part.length < 2) continue
                val n = part.substring(1).toIntOrNull() ?: continue
                val yes = when (n) { 0 -> false; 1 -> true; else -> null }
                s = when (part[0]) {
                    'd' -> if (yes != null) s.copy(dark = yes) else s
                    's' -> if (n in 0..SettingsSpec.SKIN_MAX) s.copy(skin = n) else s
                    'a' -> if (n in 0..SettingsSpec.ACCENT_MAX) s.copy(accent = n) else s
                    't' -> if (n in TEXT_SIZES && n != 100) s.copy(text = n) else s
                    'l' -> if (yes != null) s.copy(bangla = yes) else s
                    'f' -> if (yes != null) s.copy(full = yes) else s
                    'k' -> if (yes != null) s.copy(awake = yes) else s
                    else -> s
                }
            }
            if (!s.isEmpty) out[id] = s
        }
        return out
    }

    private fun bit(value: Boolean) = if (value) "1" else "0"
}
