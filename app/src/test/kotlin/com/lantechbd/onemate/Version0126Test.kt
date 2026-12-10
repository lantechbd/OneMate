package com.lantechbd.onemate

import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcReducer
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.calc.NumberHint
import com.lantechbd.onemate.calc.NumberHints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version0126Test {
    private var state = CalcState()
    private var hint: NumberHint? = null
    private var serial = 0

    private fun press(vararg actions: CalcAction) {
        for (a in actions) {
            val old = state
            state = CalcReducer.reduce(old, a)
            NumberHints.target(a, old, state)?.let {
                serial += 1
                hint = NumberHint(serial, 0L, it.first, it.second, it.first != null && NumberHints.resultFirst(it.second, emptySet()))
            }
        }
    }

    /** What the view model does five quiet seconds after "=", or when the last number is saved (since v0.1.127). */
    private fun turnToResult() { hint = hint?.copy(result = true) }

    private fun type(digits: String) = digits.forEach { press(CalcAction.Digit(it)) }

    @Test
    fun equalsAsksToSaveTheNewResult() {
        type("25")
        press(CalcAction.Operator(CalcReducer.PLUS))
        type("30")
        press(CalcAction.Equals)
        val line = state.lines.last()
        assertEquals("55", line.result)
        turnToResult()
        assertTrue(NumberHints.asksToSave(hint, line.id, ""))
        // A line that already has a name does not blink, and neither does another line
        assertFalse(NumberHints.asksToSave(hint, line.id, "rice"))
        assertFalse(NumberHints.asksToSave(hint, line.id + 1, ""))
        assertFalse(NumberHints.asksToSave(null, line.id, ""))
    }

    @Test
    fun theBlinkMovesOnWithTheCalculation() {
        type("2")
        press(CalcAction.Operator(CalcReducer.PLUS))
        type("3")
        press(CalcAction.Equals)
        val first = state.lines.last()
        turnToResult()
        press(CalcAction.Operator(CalcReducer.TIMES))
        assertFalse(NumberHints.asksToSave(hint, first.id, ""))
        type("4")
        press(CalcAction.Equals)
        val second = state.lines.last()
        turnToResult()
        assertTrue(NumberHints.asksToSave(hint, second.id, ""))
        assertFalse(NumberHints.asksToSave(hint, first.id, ""))
    }

    @Test
    fun aLineOfConstantsBlinksItsResultToo() {
        press(CalcAction.Const("π"))
        press(CalcAction.Operator(CalcReducer.TIMES))
        press(CalcAction.Const("π"))
        press(CalcAction.Equals)
        val line = state.lines.lastOrNull()
        assertNotNull(line)
        assertTrue(NumberHints.asksToSave(hint, line!!.id, ""))
    }
}
