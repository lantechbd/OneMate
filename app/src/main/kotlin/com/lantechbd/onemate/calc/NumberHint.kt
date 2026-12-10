package com.lantechbd.onemate.calc

/**
 * After an operator, a function or "=" the number written before it blinks for a short while, so the user can tap it and add a note.
 * [lineId] is null for the running expression, otherwise the finished line that holds the number. [at] is the start time.
 */
data class NumberHint(val serial: Int, val at: Long, val lineId: Long?, val key: String, val result: Boolean = false)

object NumberHints {
    /** How long a number blinks. */
    const val SHOW_MS = 5000L

    /** True while the result of the finished line [lineId] should blink to be saved: its turn has come and it has no name yet. */
    fun asksToSave(hint: NumberHint?, lineId: Long, name: String): Boolean =
        hint != null && hint.result && hint.lineId == lineId && name.isEmpty()

    /**
     * A new finished line starts with its result blinking when there is nothing to ask about first: no written number
     * ([key] is empty) or the last number already has its note. Otherwise the number blinks first and the result follows.
     */
    fun resultFirst(key: String, labelled: Set<String>): Boolean = key.isEmpty() || key in labelled

    /** True for the keys that finish writing a number. */
    fun asks(action: CalcAction): Boolean = when (action) {
        is CalcAction.Operator, is CalcAction.Func, is CalcAction.Binary, is CalcAction.Postfix -> true
        CalcAction.Percent, CalcAction.OpenBracket, CalcAction.CloseBracket, CalcAction.Equals -> true
        is CalcAction.Seq -> action.actions.any { asks(it) }
        else -> false
    }

    /** The number to blink after [action] turned [old] into [new]: finished line id (or null) and the number's key. */
    fun target(action: CalcAction, old: CalcState, new: CalcState): Pair<Long?, String>? {
        if (!asks(action) || new.result == "Error") return null
        // "=" moved the calculation into a finished line: its last number blinks there
        val line = new.lines.lastOrNull()
        if (line != null && old.lines.none { it.id == line.id }) {
            // The key is empty when the line holds no written number (constants only): its result still blinks
            return line.id to numberSpans(line.expression).lastOrNull()?.key.orEmpty()
        }
        if (new.expression == old.expression) return null
        val before = numberSpans(old.expression)
        val index = before.indexOfLast { it.range.first < old.cursor }
        if (index < 0) return null
        val wanted = before[index]
        val after = numberSpans(new.expression)
        after.firstOrNull { it.key == wanted.key }?.let { return null to it.key }
        // The text of the number changed a little (a trailing dot was dropped, or it was split in two)
        val near = after.getOrNull(index) ?: return null
        return if (wanted.text.startsWith(near.text) || near.text.startsWith(wanted.text)) null to near.key else null
    }
}
