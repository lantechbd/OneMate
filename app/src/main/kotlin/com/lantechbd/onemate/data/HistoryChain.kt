package com.lantechbd.onemate.data

import com.lantechbd.onemate.calc.CalcReducer

/**
 * v0.1.280: a history card can hold a chain of steps: the first calculation and every continuation typed after "=" (for example
 * "208 + 55 + 45 + 35 + 20 = 388", then "+ 10 = 398", then "+ 20 - 500 = -82"). The steps are kept in [HistoryEntry.steps].
 */
object HistoryChain {
    /** One step: the first step holds the whole expression, every later step only its tail (starting with an operator). */
    data class Step(val text: String, val result: String)

    /** The steps of an entry; an entry without a saved chain is a single step. */
    fun steps(e: HistoryEntry): List<Step> {
        val list = decode(e.steps)
        return if (list.isEmpty()) listOf(Step(e.expression, e.result)) else list
    }

    fun encode(list: List<Step>): String =
        list.joinToString("\n") { it.text.replace('\n', ' ').replace('\t', ' ') + "\t" + it.result.replace('\n', ' ').replace('\t', ' ') }

    fun decode(raw: String): List<Step> =
        raw.lines().filter { it.contains('\t') }.map { Step(it.substringBefore('\t'), it.substringAfter('\t')) }

    /** Puts a tail after an expression; brackets keep the order of the work when the tail does not start with + or -. */
    fun join(base: String, tail: String): String {
        val t = tail.trim()
        if (t.isEmpty()) return base
        val first = t[0]
        val compound = base.drop(1).any { it in "+−×÷" }
        val b = if (first != '+' && first != '−' && compound) "($base)" else base
        return if (first in "+−×÷") "$b $t" else "$b$t"
    }

    /** The whole expression of a list of steps. */
    fun expression(list: List<Step>): String {
        var text = list.first().text
        for (i in 1 until list.size) text = join(text, list[i].text)
        return text
    }

    /** Splits the steps after step [index]: the first part keeps steps 0..index, the second starts from the result of step [index]. */
    fun split(list: List<Step>, index: Int): Pair<List<Step>, List<Step>>? {
        if (index < 0 || index >= list.size - 1) return null
        val first = list.subList(0, index + 1)
        val rest = list.subList(index + 1, list.size)
        val seed = list[index].result
        val second = ArrayList<Step>()
        second.add(Step(join(seed, rest[0].text), rest[0].result))
        for (i in 1 until rest.size) second.add(rest[i])
        return first to second
    }

    /**
     * Joins cards that continue each other (oldest first): each next card must start with the result of the one before it.
     * Returns null when the cards are not one chain.
     */
    fun merge(entries: List<HistoryEntry>): List<Step>? {
        if (entries.size < 2) return null
        val out = ArrayList<Step>(steps(entries[0]))
        for (i in 1 until entries.size) {
            val next = entries[i]
            val prevResult = out.last().result
            val nextSteps = steps(next)
            val firstText = nextSteps[0].text
            val seedDisplay = CalcReducer.displayFormat(prevResult)
            val prefix = if (firstText.startsWith(seedDisplay)) seedDisplay else if (firstText.startsWith(prevResult)) prevResult else return null
            val tail = firstText.removePrefix(prefix).trim()
            if (tail.isEmpty()) return null
            out.add(Step(tail, nextSteps[0].result))
            for (j in 1 until nextSteps.size) out.add(nextSteps[j])
        }
        return out
    }
}
