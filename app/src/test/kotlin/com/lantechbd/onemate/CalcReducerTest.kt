package com.lantechbd.onemate

import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcReducer
import com.lantechbd.onemate.calc.CalcState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CalcReducerTest {
    private val plus = CalcReducer.PLUS
    private val minus = CalcReducer.MINUS
    private val times = CalcReducer.TIMES

    private fun run(vararg actions: CalcAction): CalcState =
        actions.fold(CalcState()) { s, a -> CalcReducer.reduce(s, a) }

    private fun keys(text: String): List<CalcAction> = text.map {
        when (it) {
            in '0'..'9' -> CalcAction.Digit(it)
            '.' -> CalcAction.Dot
            '+', '−', '×', '÷' -> CalcAction.Operator(it)
            '(' -> CalcAction.OpenBracket
            ')' -> CalcAction.CloseBracket
            '%' -> CalcAction.Percent
            '=' -> CalcAction.Equals
            else -> error("bad key $it")
        }
    }

    private fun type(text: String) = run(*keys(text).toTypedArray())

    @Test fun simpleSum() {
        val s = type("12+30=")
        assertEquals("42", s.result)
        assertEquals(true, s.seeded)
        // The finished calculation moves up as a history line; its result starts the next one.
        assertEquals(1, s.lines.size)
        assertEquals("12 + 30", s.lines[0].expression)
        assertEquals("42", s.lines[0].result)
        assertEquals("42", s.expression)
    }

    @Test fun livePreview() {
        val s = type("125+80+45−30")
        assertEquals("220", s.result)
        assertEquals("125+80+45−30", s.expression)
    }

    @Test fun leadingZeroReplaced() = assertEquals("7", type("07").expression)

    @Test fun onlyOneDot() = assertEquals("1.5", type("1.5.").expression)

    @Test fun operatorReplaced() = assertEquals("5×", type("5+×").expression)

    @Test fun continueAfterEquals() {
        val s = type("2+3=+4=")
        assertEquals("9", s.result)
    }

    @Test fun newNumberAfterEquals() {
        val s = type("2+3=7")
        assertEquals("7", s.expression)
    }

    @Test fun bracketsAutoClose() {
        val s = type("2×(3+4")
        assertEquals("14", s.result)
        assertEquals("14", CalcReducer.reduce(s, CalcAction.Equals).result)
    }

    @Test fun implicitMultiplyBeforeBracket() = assertEquals("2×(", type("2(").expression)

    @Test fun percentAddition() = assertEquals("220", type("200+10%=").result)

    @Test fun toggleSignWrapsAndUnwraps() {
        var s = type("5+3")
        s = CalcReducer.reduce(s, CalcAction.ToggleSign)
        assertEquals("5+($minus" + "3)", s.expression)
        assertEquals("2", s.result)
        s = CalcReducer.reduce(s, CalcAction.ToggleSign)
        assertEquals("5+3", s.expression)
    }

    @Test fun toggleSignLeading() {
        var s = type("7")
        s = CalcReducer.reduce(s, CalcAction.ToggleSign)
        assertEquals("$minus" + "7", s.expression)
        s = CalcReducer.reduce(s, CalcAction.ToggleSign)
        assertEquals("7", s.expression)
    }

    @Test fun clearEntryAndBackspace() {
        var s = type("12+345")
        s = CalcReducer.reduce(s, CalcAction.ClearEntry)
        assertEquals("12+", s.expression)
        s = CalcReducer.reduce(s, CalcAction.Backspace)
        assertEquals("12", s.expression)
        assertEquals("0", CalcReducer.reduce(s, CalcAction.AllClear).result)
    }

    @Test fun divideByZeroShowsError() {
        val s = type("5÷0=")
        assertEquals("Error", s.bigText)
        assertEquals(0, s.lines.size)
    }

    @Test fun memoryAddRecallClear() {
        var s = type("20+5")
        s = CalcReducer.reduce(s, CalcAction.MemoryAdd)
        assertEquals("25", s.memory?.toPlainString())
        s = run2(s, CalcAction.AllClear, CalcAction.MemoryRecall)
        assertEquals("25", s.expression)
        s = CalcReducer.reduce(s, CalcAction.MemorySubtract)
        assertEquals("0", s.memory?.toPlainString())
        s = CalcReducer.reduce(s, CalcAction.MemoryClear)
        assertNull(s.memory)
    }

    private fun run2(start: CalcState, vararg a: CalcAction) = a.fold(start) { s, x -> CalcReducer.reduce(s, x) }

    @Test fun checkShowsAllStepsOldestFirst() {
        var s = type("125+80+45\u221230")
        s = CalcReducer.reduce(s, CalcAction.CheckTap)
        val rows = s.check?.entries
        assertEquals(
            listOf("125", "125 + 80", "125 + 80 + 45", "125 + 80 + 45 \u2212 30"),
            rows?.map { it.label },
        )
        assertEquals(listOf("125", "205", "250", "220"), rows?.map { it.total })
        // Tapping CHECK again closes the panel
        s = CalcReducer.reduce(s, CalcAction.CheckTap)
        assertNull(s.check)
    }

    @Test fun checkListsFinishedLinesBeforeCurrentSteps() {
        var s = type("2+3")
        s = CalcReducer.reduce(s, CalcAction.Equals)
        s = CalcReducer.reduce(s, CalcAction.CheckTap)
        // Right after "=": one finished line, and the seeded result adds no extra step
        assertEquals(1, s.check?.entries?.size)
        s = CalcReducer.reduce(s, CalcAction.CheckTap)
        s = CalcReducer.reduce(s, CalcAction.Operator('\u00D7'))
        s = CalcReducer.reduce(s, CalcAction.Digit('4'))
        s = CalcReducer.reduce(s, CalcAction.CheckTap)
        assertEquals(2, s.check?.entries?.size)
        assertEquals("5", s.check?.entries?.first()?.total)
    }

    @Test fun checkClosesOnClose() {
        var s = type("1+2")
        s = CalcReducer.reduce(s, CalcAction.CheckTap)
        s = CalcReducer.reduce(s, CalcAction.CheckClose)
        assertNull(s.check)
    }

    @Test fun liveDivideByZeroShowsError() {
        val s = type("5\u00F70")
        assertEquals("Error", s.bigText)
        assertEquals("1", type("5\u00F70").let { CalcReducer.reduce(CalcReducer.reduce(it, CalcAction.Backspace), CalcAction.Digit('5')) }.result)
    }

    @Test fun checkKeepsBracketsTogether() {
        val entries = CalcReducer.splitEntries("2×(3+4)+5")
        assertEquals(listOf("2×(3+4)", "+5"), entries)
        assertNotNull(entries)
    }

    @Test fun displayFormatSpacing() {
        assertEquals("125 + 80 − 30", CalcReducer.displayFormat("125+80−30"))
        assertEquals("−5 + 3", CalcReducer.displayFormat("−5+3"))
    }

    @Test fun tapToPlaceCursorAndInsertDigit() {
        var s = type("12+34")
        s = CalcReducer.reduce(s, CalcAction.SetCursor(2))
        s = CalcReducer.reduce(s, CalcAction.Digit('5'))
        assertEquals("125+34", s.expression)
        assertEquals(3, s.cursor)
        assertEquals("159", s.result)
    }

    @Test fun backspaceAtCursor() {
        var s = type("12+34")
        s = CalcReducer.reduce(s, CalcAction.SetCursor(2))
        s = CalcReducer.reduce(s, CalcAction.Backspace)
        assertEquals("1+34", s.expression)
        assertEquals(1, s.cursor)
    }

    @Test fun operatorInsertedAtCursorReplacesFollowingOperator() {
        var s = type("12+34")
        s = CalcReducer.reduce(s, CalcAction.SetCursor(2))
        s = CalcReducer.reduce(s, CalcAction.Operator(times))
        assertEquals("12×34", s.expression)
    }

    @Test fun historyKeepsGrowingAndAllClearClearsLines() {
        var s = type("1+1=+2=")
        assertEquals(2, s.lines.size)
        assertEquals("2 + 2", s.lines[1].expression)
        assertEquals("4", s.lines[1].result)
        s = CalcReducer.reduce(s, CalcAction.AllClear)
        assertEquals(0, s.lines.size)
        assertEquals("0", s.result)
    }

    @Test fun equalsTwiceDoesNothing() {
        val s = type("2+3=")
        assertEquals(s, CalcReducer.reduce(s, CalcAction.Equals))
    }

    @Test fun loadExpressionForEditing() {
        val s = CalcReducer.reduce(CalcState(), CalcAction.LoadExpression("125 + 80"))
        assertEquals("125+80", s.expression)
        assertEquals("205", s.result)
        assertEquals(6, s.cursor)
    }

    @Test fun addValueAfterOperator() {
        val s = CalcReducer.reduce(type("100+"), CalcAction.AddValue("12 + 8"))
        assertEquals("100+20", s.expression)
        assertEquals("120", s.result)
    }

    @Test fun addValueAfterNumberInsertsPlus() {
        val s = CalcReducer.reduce(type("100"), CalcAction.AddValue("5 × 4"))
        assertEquals("100+20", s.expression)
    }

    @Test fun addValueOnEmptyScreen() {
        val s = CalcReducer.reduce(CalcState(), CalcAction.AddValue("125 + 80"))
        assertEquals("205", s.expression)
    }

    @Test fun addNegativeValueIsWrapped() {
        val s = CalcReducer.reduce(type("10+"), CalcAction.AddValue("3 − 8"))
        assertEquals("10+(\u22125)", s.expression)
        assertEquals("5", s.result)
    }

    @Test fun pasteTypesTextAtTheCaret() {
        val s = CalcReducer.reduce(CalcState(), CalcAction.Paste("12 + 3,000"))
        assertEquals("12+3000", s.expression)
    }

    @Test fun pasteMapsOperatorLettersAndBengaliDigits() {
        val s = CalcReducer.reduce(CalcState(), CalcAction.Paste("\u09E7\u09E8*2"))
        assertEquals("12\u00D72", s.expression)
    }

    @Test fun pasteIgnoresOtherCharacters() {
        val s = CalcReducer.reduce(type("5+"), CalcAction.Paste("abc7"))
        assertEquals("5+7", s.expression)
    }

    // ---- Scientific mode ----

    @Test fun functionIsTypedWithBracketAndEvaluated() {
        val s = run(CalcAction.Func("sin"), CalcAction.Digit('3'), CalcAction.Digit('0'))
        assertEquals("sin(30", s.expression)
        assertEquals("0.5", s.result)
    }

    @Test fun equalsKeepsFunctionText() {
        val s = run(CalcAction.Func("sin"), CalcAction.Digit('3'), CalcAction.Digit('0'), CalcAction.Equals)
        assertEquals("sin(30)", s.lines.last().expression)
        assertEquals("0.5", s.lines.last().result)
    }

    @Test fun backspaceRemovesWholeFunction() {
        val s = run(CalcAction.Func("sin"), CalcAction.Backspace)
        assertEquals("", s.expression)
    }

    @Test fun constantAfterNumberGetsMultiplication() {
        assertEquals("2\u00D7\u03C0", run(CalcAction.Digit('2'), CalcAction.Const("\u03C0")).expression)
    }

    @Test fun digitAfterConstantGetsMultiplication() {
        assertEquals("\u03C0\u00D72", run(CalcAction.Const("\u03C0"), CalcAction.Digit('2')).expression)
    }

    @Test fun factorialPostfix() {
        val s = run(CalcAction.Digit('5'), CalcAction.Postfix("!"), CalcAction.Equals)
        assertEquals("120", s.result)
    }

    @Test fun powerOperator() {
        val s = run(CalcAction.Digit('2'), CalcAction.Binary("^"), CalcAction.Digit('1'), CalcAction.Digit('0'))
        assertEquals("2^10", s.expression)
        assertEquals("1024", s.result)
    }

    @Test fun radiansSwitchChangesResult() {
        val s = run(
            CalcAction.SetDegrees(false), CalcAction.Func("sin"), CalcAction.Const("\u03C0"),
            CalcAction.Operator(CalcReducer.DIVIDE), CalcAction.Digit('6'),
        )
        assertEquals("0.5", s.result)
    }

    @Test fun switchingAngleUnitRecalculates() {
        val deg = run(CalcAction.Func("sin"), CalcAction.Digit('3'), CalcAction.Digit('0'))
        val rad = CalcReducer.reduce(deg, CalcAction.SetDegrees(false))
        assertEquals("0.5", deg.result)
        assertEquals("-0.988031624092862", rad.result)
    }

    @Test fun exponentKey() {
        val s = run(CalcAction.Digit('2'), CalcAction.Exp, CalcAction.Digit('3'))
        assertEquals("2E3", s.expression)
        assertEquals("2000", s.result)
    }

    @Test fun fractionOfResult() {
        val s = run(CalcAction.Digit('1'), CalcAction.Operator(CalcReducer.DIVIDE), CalcAction.Digit('4'))
        assertEquals("1/4", s.fraction)
    }

    @Test fun answerKeyUsesLastResult() {
        val s = run(CalcAction.Digit('7'), CalcAction.Equals, CalcAction.Operator(plus), CalcAction.Const("Ans"))
        assertEquals("14", s.result)
    }

    @Test fun mathErrorShowsError() {
        val s = run(CalcAction.Func("ln"), CalcAction.Digit('0'))
        assertEquals("Error", s.result)
    }

    @Test fun randomNumberHasSixDecimals() {
        val s = run(CalcAction.Rand)
        assertEquals(8, s.expression.length)
    }

    // ---- Gradians, variables, angle signs, fractions, engineering notation ----

    @Test fun gradiansSwitch() {
        val s = run(CalcAction.SetAngle(2), CalcAction.Func("sin"), CalcAction.Digit('1'), CalcAction.Digit('0'), CalcAction.Digit('0'))
        assertEquals("1", s.result)
    }

    @Test fun storeAndRecallVariable() {
        val stored = run(CalcAction.Digit('5'), CalcAction.StoreArm, CalcAction.Variable("A"))
        assertEquals(java.math.BigDecimal(5), stored.vars["A"])
        assertEquals(false, stored.storeArmed)
        val again = CalcReducer.reduce(CalcReducer.reduce(stored, CalcAction.AllClear), CalcAction.Variable("A"))
        assertEquals("A", again.expression)
        assertEquals("5", again.result)
    }

    @Test fun clearVariables() {
        val stored = run(CalcAction.Digit('5'), CalcAction.StoreArm, CalcAction.Variable("A"))
        assertEquals(true, CalcReducer.reduce(stored, CalcAction.ClearVars).vars.isEmpty())
    }

    @Test fun typingDegreesAndMinutes() {
        val s = run(
            CalcAction.Digit('3'), CalcAction.Digit('0'), CalcAction.Postfix("\u00B0"),
            CalcAction.Digit('3'), CalcAction.Digit('0'), CalcAction.Postfix("\u2032"),
        )
        assertEquals("30\u00B030\u2032", s.expression)
        assertEquals("30.5", s.result)
    }

    @Test fun typingAMixedFraction() {
        val s = run(
            CalcAction.Digit('1'), CalcAction.Binary("\u2044"), CalcAction.Digit('2'),
            CalcAction.Binary("\u2044"), CalcAction.Digit('2'),
        )
        assertEquals("1\u20442\u20442", s.expression)
        assertEquals("2", s.result)
    }

    @Test fun fractionSignOnlyAfterAWholeNumber() {
        val s = run(CalcAction.Digit('1'), CalcAction.Operator(plus), CalcAction.Binary("\u2044"))
        assertEquals("1+", s.expression)
    }

    @Test fun engineeringKey() {
        val s = run(CalcAction.Digit('1'), CalcAction.Digit('2'), CalcAction.Digit('3'), CalcAction.Digit('4'), CalcAction.Digit('5'), CalcAction.ToggleEng)
        assertEquals("12.345E+3", s.result)
    }

    @Test fun mixedFractionDisplay() {
        val s = run(CalcAction.Digit('1'), CalcAction.Digit('3'), CalcAction.Operator(CalcReducer.DIVIDE), CalcAction.Digit('2'))
        assertEquals("13/2", s.fraction)
        assertEquals("6 1/2", CalcReducer.reduce(s, CalcAction.ToggleMixed).fraction)
    }

    @Test fun wordOperatorIsRemovedWholeByBackspace() {
        val s = run(CalcAction.Digit('6'), CalcAction.Binary("gcd"), CalcAction.Backspace)
        assertEquals("6", s.expression)
    }

    @Test fun randomIntegerKey() {
        val s = run(CalcAction.Digit('1'), CalcAction.Binary("ranint"), CalcAction.Digit('6'))
        assertEquals(true, s.result.toInt() in 1..6)
    }
}
