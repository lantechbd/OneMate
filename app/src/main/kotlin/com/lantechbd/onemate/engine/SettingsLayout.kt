package com.lantechbd.onemate.engine

/** Plain rules of the Settings page: its three looks, the order of the animation pictures and the search. */
object SettingsLayout {
    /** A list of groups, each group on its own page (standard). */
    const val LIST = 0
    /** Tabs on top, one short line for each setting. */
    const val TABS = 1
    /** One page whose groups fold open and closed. */
    const val FOLD = 2
    const val MAX = FOLD

    /** The keypad animations in the order they are offered: the standard one (light sweep) comes first. */
    val ANIMATIONS: List<Int> = listOf(FlipMath.SWEEP, FlipMath.PAGE) + (FlipMath.SWEEP + 1..FlipMath.MAX)

    /**
     * True when every word of [query] is found somewhere in [texts] (letter case does not matter).
     * An empty query matches nothing, so no result list shows before something is typed.
     */
    fun matches(query: String, vararg texts: String): Boolean {
        val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return false
        val all = texts.joinToString(" ").lowercase()
        return words.all { it in all }
    }
}

/** When the app has to say "Copied" itself. */
object CopyRules {
    /** Android 13 (API 33) and newer shows its own confirmation after every copy, so a second message would double it. */
    fun appSaysCopied(sdk: Int): Boolean = sdk < 33
}
