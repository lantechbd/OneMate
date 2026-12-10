package com.lantechbd.onemate.calc

/**
 * One number inside a calculation text. [key] tells every number apart (it is unique in the calculation):
 * the first "9" has the key "9", the second "9#2", the third "9#3".
 * [runIndex] / [runSize] describe a run of the SAME number standing side by side (5 + 5 + 5): 1, 2, 3 of 3.
 * A different number in between ends the run, and the count starts again from 1.
 */
data class NumSpan(val range: IntRange, val text: String, val key: String, val runIndex: Int, val runSize: Int)

private val NUMBER = Regex("[0-9.]+")

/** All numbers of [s], left to right, each with its own key and its place in a run of equal numbers. */
fun numberSpans(s: String): List<NumSpan> {
    val seen = HashMap<String, Int>()
    val raw = NUMBER.findAll(s).map { m ->
        val n = (seen[m.value] ?: 0) + 1
        seen[m.value] = n
        Triple(m.range, m.value, if (n == 1) m.value else m.value + "#" + n)
    }.toList()
    // Group neighbours that carry the same number text into runs
    val out = ArrayList<NumSpan>()
    var i = 0
    while (i < raw.size) {
        var j = i
        while (j + 1 < raw.size && raw[j + 1].second == raw[i].second) j++
        val size = j - i + 1
        for (k in i..j) out.add(NumSpan(raw[k].first, raw[k].second, raw[k].third, k - i + 1, size))
        i = j + 1
    }
    return out
}

/**
 * Text to show for a key. Only numbers that stand side by side with the same number get a count
 * ("5  (no. 2)"); [expression] is the calculation the key belongs to.
 */
fun numberKeyTitle(key: String, expression: String = ""): String {
    val text = key.substringBefore('#')
    val span = numberSpans(expression).firstOrNull { it.key == key } ?: return text
    return if (span.runSize > 1) text + "  (no. " + span.runIndex + ")" else text
}
