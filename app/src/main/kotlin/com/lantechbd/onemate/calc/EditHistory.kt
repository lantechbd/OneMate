package com.lantechbd.onemate.calc

/** One step that Undo or Redo can bring back: the calculation and the notes on its numbers. */
data class EditStep(val state: CalcState, val labels: Map<String, String> = emptyMap())

/**
 * Undo and Redo of the calculator. A step is kept whenever the expression or the lines on the screen change.
 * Settings (angle unit, result style, memory, stored variables) are never taken back.
 */
class EditHistory(var undoLimit: Int = 200, var redoLimit: Int = 200) {
    private val back = ArrayDeque<EditStep>()
    private val forward = ArrayDeque<EditStep>()

    /** Cuts the kept steps down to new limits (settings). */
    fun setLimits(undo: Int, redo: Int) {
        undoLimit = undo; redoLimit = redo
        while (back.size > undoLimit) back.removeFirst()
        while (forward.size > redoLimit) forward.removeFirst()
    }

    /** Call after every normal action with the step before it and the state after it. */
    fun record(before: EditStep, after: CalcState) {
        if (before.state.expression == after.expression && before.state.lines == after.lines) return
        forward.clear()
        if (undoLimit <= 0) { back.clear(); return }
        back.addLast(before)
        while (back.size > undoLimit) back.removeFirst()
    }

    /** The step to show after Undo, or null when there is nothing to take back. */
    fun undo(now: EditStep): EditStep? {
        val step = back.removeLastOrNull() ?: return null
        if (redoLimit > 0) { forward.addLast(now); while (forward.size > redoLimit) forward.removeFirst() }
        return restore(step, now.state)
    }

    /** The step to show after Redo, or null when nothing was taken back. */
    fun redo(now: EditStep): EditStep? {
        val step = forward.removeLastOrNull() ?: return null
        if (undoLimit > 0) { back.addLast(now); while (back.size > undoLimit) back.removeFirst() }
        return restore(step, now.state)
    }

    private fun restore(step: EditStep, now: CalcState): EditStep {
        val merged = step.state.copy(
            angle = now.angle, sci = now.sci, fmt = now.fmt, eng = now.eng, recur = now.recur, mixed = now.mixed,
            vars = now.vars, memory = now.memory, fractionBig = now.fractionBig, storeArmed = false, check = null,
            // Line numbers are never used twice
            nextLineId = maxOf(step.state.nextLineId, now.nextLineId),
        )
        // Work the result out again with the settings of this moment
        return EditStep(CalcReducer.reduce(merged, CalcAction.SetAngle(now.angle)), step.labels)
    }
}
