package com.lantechbd.onemate

import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcReducer
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.calc.EditHistory
import com.lantechbd.onemate.calc.EditStep
import com.lantechbd.onemate.engine.StatMemory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class Version0109Test {
    private val edits = EditHistory()
    private var now = EditStep(CalcState())

    private fun press(vararg actions: CalcAction) {
        for (a in actions) {
            val next = CalcReducer.reduce(now.state, a)
            edits.record(now, next)
            now = EditStep(next, now.labels)
        }
    }

    private fun undo() { now = edits.undo(now) ?: now }
    private fun redo() { now = edits.redo(now) ?: now }

    @Test fun undoAndRedoStepThroughTheKeys() {
        press(CalcAction.Digit('1'), CalcAction.Digit('0'), CalcAction.Operator('+'), CalcAction.Digit('5'))
        val full = now.state.expression
        undo()
        assertEquals(full.dropLast(1), now.state.expression)
        undo()
        assertEquals("10", now.state.expression)
        redo(); redo()
        assertEquals(full, now.state.expression)
        assertEquals("15", now.state.result)
    }

    @Test fun undoBringsBackAfterAllClearAndEquals() {
        press(CalcAction.Digit('7'), CalcAction.Operator('+'), CalcAction.Digit('2'), CalcAction.Equals)
        assertEquals(1, now.state.lines.size)
        val id = now.state.nextLineId
        undo()
        assertEquals(0, now.state.lines.size)
        assertEquals("9", now.state.result)
        assertEquals(id, now.state.nextLineId)
        redo()
        assertEquals(1, now.state.lines.size)
        press(CalcAction.AllClear)
        assertEquals("", now.state.expression)
        undo()
        assertEquals(1, now.state.lines.size)
    }

    @Test fun aNewKeyDropsTheRedoSteps() {
        press(CalcAction.Digit('1'), CalcAction.Digit('2'))
        undo()
        press(CalcAction.Digit('3'))
        assertNull(edits.redo(now))
        assertEquals("13", now.state.expression)
    }

    @Test fun settingsAreNotTakenBack() {
        press(CalcAction.Digit('4'), CalcAction.SetAngle(1))
        undo()
        assertEquals(1, now.state.angle)
        assertEquals("", now.state.expression)
        assertNull(edits.undo(now))
    }

    @Test fun statisticsKeysReadTheData() {
        StatMemory.oneX = listOf(2.0, 4.0, 6.0); StatMemory.oneF = listOf(1.0, 1.0, 1.0)
        StatMemory.pairX = emptyList(); StatMemory.pairY = emptyList(); StatMemory.pairedLast = false
        assertEquals("3", StatMemory.value("n")!!.toPlainString())
        assertEquals("12", StatMemory.value("Σx")!!.toPlainString())
        assertEquals("56", StatMemory.value("Σx²")!!.toPlainString())
        assertEquals("4", StatMemory.value("x̄")!!.toPlainString())
        assertEquals("2", StatMemory.value("sx")!!.toPlainString())
        assertNotNull(StatMemory.value("σx"))
        assertNull(StatMemory.value("Σy"))
        StatMemory.pairX = listOf(1.0, 2.0); StatMemory.pairY = listOf(3.0, 5.0); StatMemory.pairedLast = true
        assertEquals("13", StatMemory.value("Σxy")!!.toPlainString())
        assertEquals("34", StatMemory.value("Σy²")!!.toPlainString())
        assertEquals("1", StatMemory.value("minX")!!.toPlainString())
        for (k in listOf("n", "Σx", "Σx²", "x̄", "σx", "sx", "minX", "maxX", "Σy", "Σy²", "Σxy", "ȳ")) assertNotNull(k, StatMemory.value(k))
    }
}
