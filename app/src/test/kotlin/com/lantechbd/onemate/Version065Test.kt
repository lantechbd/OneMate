package com.lantechbd.onemate

import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcReducer
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.engine.DisplayFmt
import com.lantechbd.onemate.engine.Evaluator
import com.lantechbd.onemate.engine.ScanClean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Version065Test {
    @Test fun plainExpressionStaysTheSame() {
        assertEquals("12+7×3", ScanClean.clean("12 + 7 × 3"))
    }

    @Test fun lookAlikeOperatorsAreUnified() {
        assertEquals("6×4", ScanClean.clean("6 x 4"))
        assertEquals("6×4", ScanClean.clean("6 * 4"))
        assertEquals("8÷2", ScanClean.clean("8 / 2"))
        assertEquals("8÷2", ScanClean.clean("8 : 2"))
        assertEquals("9−3", ScanClean.clean("9 - 3"))
        assertEquals("9−3", ScanClean.clean("9 \u2013 3"))
    }

    @Test fun lookAlikeDigitsAreFixedNextToDigits() {
        assertEquals("100+5", ScanClean.clean("1OO + 5"))
        assertEquals("11+2", ScanClean.clean("1l + 2"))
    }

    @Test fun decimalCommaBecomesDot() {
        assertEquals("3.5+1", ScanClean.clean("3,5 + 1"))
    }

    @Test fun answerAfterEqualsIsDropped() {
        assertEquals("2+2", ScanClean.clean("2 + 2 = 4"))
    }

    @Test fun functionNamesAreKept() {
        assertEquals("sin(30)", ScanClean.clean("sin(30)"))
        assertEquals("√9+2²".replace("²", "^2"), ScanClean.clean("√9 + 2²"))
    }

    @Test fun linesWithoutDigitsAreDropped() {
        val lines = ScanClean.lines("Homework\n3 + 4 = 7\nname: Rafi\n5 x 6")
        assertEquals(listOf("3+4", "5×6"), lines)
    }

    @Test fun cleanedTextCanBeCalculated() {
        assertEquals("19", Evaluator.evaluate(ScanClean.clean("12 + 7")).toPlainString())
        assertEquals("24", Evaluator.evaluate(ScanClean.clean("6 x 4")).toPlainString())
        assertTrue(ScanClean.isValid("2+3×4"))
        assertFalse(ScanClean.isValid("2+"))
        assertFalse(ScanClean.isValid(""))
    }

    @Test fun basicModeIgnoresSciAndFix() {
        // A Sci 1 style left over from the Scientific mode must not change the Basic display
        val left = CalcState(fmt = DisplayFmt(DisplayFmt.SCI, 1), sci = false)
        val st = listOf(CalcAction.Digit('3'), CalcAction.Operator('+'), CalcAction.Digit('3'))
            .fold(left) { a, b -> CalcReducer.reduce(a, b) }
        assertEquals("6", st.result)
    }

    @Test fun scientificModeKeepsItsStyle() {
        val sci = CalcState(fmt = DisplayFmt(DisplayFmt.SCI, 3), sci = true)
        val st = listOf(CalcAction.Digit('3'), CalcAction.Operator('+'), CalcAction.Digit('3'))
            .fold(sci) { a, b -> CalcReducer.reduce(a, b) }
        assertEquals("6.00E+0", st.result)
    }

    @Test fun sciCycleStartsAtThreeAndEndsInNorm() {
        var st = CalcState(sci = true)
        st = CalcReducer.reduce(st, CalcAction.CycleSci)
        assertEquals(3, st.fmt.digits)
        repeat(7) { st = CalcReducer.reduce(st, CalcAction.CycleSci) }
        assertEquals(10, st.fmt.digits)
        st = CalcReducer.reduce(st, CalcAction.CycleSci)
        assertEquals(DisplayFmt.NORM, st.fmt.mode)
    }
}
