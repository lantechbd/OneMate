package com.lantechbd.onemate.engine

/**
 * Turns text read from a photo or from handwriting into an expression the calculator understands.
 * Recognisers confuse look-alike characters (O and 0, l and 1, x and ×); this fixes the common cases.
 */
object ScanClean {
    private const val ALLOWED = "0123456789.+−×÷()^%!√π"
    private val WORDS = listOf("asin", "acos", "atan", "sinh", "cosh", "tanh", "sin", "cos", "tan", "log", "ln", "abs")

    /** Cleans one line of recognised text. Everything from the first "=" on is dropped (that is the answer, not the question). */
    fun clean(line: String): String {
        var s = bengaliDigits(line).substringBefore('=').trim()
        // Unify the operator look-alikes
        s = s.replace('–', '−').replace('—', '−').replace('-', '−').replace('*', '×').replace('·', '×')
            .replace(':', '÷').replace('/', '÷').replace('×', '×').replace('−', '−')
        // A comma between two digits is a decimal comma
        s = Regex("(?<=\\d),(?=\\d)").replace(s, ".")
        // The letter x (or X) between two numbers or brackets is a multiplication sign
        s = Regex("(?<=[\\d)])\\s*[xX]\\s*(?=[\\d(])").replace(s, "×")
        val out = StringBuilder()
        var i = 0
        while (i < s.length) {
            val word = WORDS.firstOrNull { s.regionMatches(i, it, 0, it.length, ignoreCase = true) }
            if (word != null) { out.append(word); i += word.length; continue }
            val c = s[i]
            val digitNear = (out.lastOrNull()?.isDigit() == true) || (i + 1 < s.length && (s[i + 1].isDigit() || s[i + 1] in "OoIl|"))
            when {
                c in ALLOWED -> out.append(c)
                (c == 'O' || c == 'o') && digitNear -> out.append('0')
                (c == 'l' || c == 'I' || c == '|') && digitNear -> out.append('1')
                (c == 'S' || c == 's') && (out.lastOrNull()?.isDigit() == true) && (i + 1 < s.length && s[i + 1].isDigit()) -> out.append('5')
                c == '²' -> out.append("^2")
                c == '³' -> out.append("^3")
                else -> {}
            }
            i++
        }
        return out.toString()
    }

    /** Bengali digits (zero to nine) written as ordinary digits, so handwriting in Bengali figures calculates too. */
    fun bengaliDigits(text: String): String {
        val out = StringBuilder(text.length)
        for (c in text) out.append(if (c in '\u09E6'..'\u09EF') ('0' + (c - '\u09E6')) else c)
        return out.toString()
    }

    /**
     * Joins the readings of several handwriting models into one ranked list: readings that calculate come first
     * (each model keeps its own order), then the others; duplicates are dropped.
     */
    fun mergeReadings(perModel: List<List<String>>): List<String> {
        val all = perModel.flatMap { list -> list.map { clean(it) }.filter { r -> r.any { it.isDigit() } }.withIndex().toList() }
        // Rank by place inside the model first, so the best of every model comes before the second best of any
        val ranked = all.sortedBy { it.index }.map { it.value }.distinct()
        val (good, rest) = ranked.partition { isValid(it) }
        return good + rest
    }

    /** All non-empty cleaned lines of a recognised text block that contain at least one digit. */
    fun lines(raw: String): List<String> =
        raw.lines().map { clean(it) }.filter { line -> line.any { it.isDigit() } }

    /** True when the cleaned expression can be calculated. */
    fun isValid(expression: String): Boolean = try {
        expression.isNotBlank() && Evaluator.evaluate(expression) != null
    } catch (ex: Exception) {
        false
    }
}
