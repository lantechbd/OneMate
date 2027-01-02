package com.lantechbd.onemate.engine

/** v0.1.454 (sample J3): Morse code for the torch: letters as dots and dashes, and the same as a row of light and dark times. */
object Morse {
    private val CODE: Map<Char, String> = ("A.- B-... C-.-. D-.. E. F..-. G--. H.... I.. J.--- K-.- L.-.. M-- N-. O--- P.--. Q--.- R.-. S... T- U..- V...- W.-- X-..- Y-.-- Z--.. " +
        "0----- 1.---- 2..--- 3...-- 4....- 5..... 6-.... 7--... 8---.. 9----. ?..--.. !-.-.-- @.--.-. +.-.-. =-...- /-..-.").split(' ').associate { it[0] to it.drop(1) } + mapOf('.' to ".-.-.-", ',' to "--..--", '-' to "-....-")

    /** Letters that have a code; Bangla digits count as digits, everything else is left out. */
    fun clean(text: String): String = text.map { if (it in '০'..'৯') '0' + (it - '০') else it.uppercaseChar() }.joinToString("").split(Regex("\\s+")).map { w -> w.filter { it in CODE } }.filter { it.isNotEmpty() }.joinToString(" ")

    /** One sign of the message: a dot, a dash, or the gap after a letter or a word. [letter] is the place of the letter in the cleaned text. */
    class Sign(val kind: Char, val letter: Int)

    /** '.', '-', ' ' (between letters) and '/' (between words). */
    fun signs(text: String): List<Sign> {
        val out = ArrayList<Sign>()
        val t = clean(text)
        t.forEachIndexed { i, c ->
            if (c == ' ') { if (out.lastOrNull()?.kind == ' ') out.removeAt(out.size - 1); out.add(Sign('/', i)) }
            else { CODE.getValue(c).forEach { out.add(Sign(it, i)) }; if (i < t.length - 1) out.add(Sign(' ', i)) }
        }
        return out
    }

    /** How long the light is on and then off for a sign, counted in units: a dash is three dots, letters are three apart, words seven. */
    fun on(kind: Char): Int = when (kind) { '.' -> 1; '-' -> 3; else -> 0 }
    fun off(kind: Char): Int = when (kind) { '.', '-' -> 1; ' ' -> 2; else -> 6 }
}
