package com.lantechbd.onemate

import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcReducer
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.engine.CalcException
import com.lantechbd.onemate.engine.DisplayFmt
import com.lantechbd.onemate.engine.Evaluator
import com.lantechbd.onemate.engine.MainTools
import com.lantechbd.onemate.engine.NumberFormat
import com.lantechbd.onemate.engine.RecurringDecimal
import com.lantechbd.onemate.engine.Sci
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version062Test {
    private fun ev(e: String) = Evaluator.evaluate(e).stripTrailingZeros().toPlainString()
    private fun d(s: String) = BigDecimal(s)

    private fun run(vararg actions: CalcAction, from: CalcState = CalcState()): CalcState =
        actions.fold(from) { st, a -> CalcReducer.reduce(st, a) }

    private fun keys(text: String): List<CalcAction> = text.map {
        when {
            it.isDigit() -> CalcAction.Digit(it)
            it == '.' -> CalcAction.Dot
            it == '+' -> CalcAction.Operator('+')
            it == '-' -> CalcAction.Operator(CalcReducer.MINUS)
            it == '*' -> CalcAction.Operator(CalcReducer.TIMES)
            it == '/' -> CalcAction.Operator(CalcReducer.DIVIDE)
            else -> throw IllegalArgumentException("key $it")
        }
    }

    // ---- SI prefixes ----

    @Test fun siPrefixAfterNumber() {
        assertEquals("5000", ev("5k"))
        assertEquals("2500000", ev("2.5M"))
        assertEquals("0.002", ev("2m"))
        assertEquals("0.0003", ev("300µ"))
        assertEquals("15000", ev("5k×3"))
        assertEquals("2", ev("5mod3"))
    }

    @Test fun siKeyInReducer() {
        val st = run(CalcAction.Digit('5'), CalcAction.Si('k'))
        assertEquals("5k", st.expression)
        assertEquals("5000", st.result)
        val more = run(CalcAction.Digit('3'), from = st)
        assertEquals("5k×3", more.expression)
        assertEquals("15000", more.result)
        // Not after a bracket, not twice
        assertEquals("5k", run(CalcAction.Si('M'), from = st).expression)
        assertEquals("", run(CalcAction.Si('k')).expression)
    }

    // ---- PreAns ----

    @Test fun preAns() {
        assertEquals("6", Evaluator.evaluate("PreAns+1", preAns = d("5")).toPlainString())
        var st = run(*keys("2").toTypedArray(), CalcAction.Equals)
        st = run(CalcAction.AllClear, *keys("3").toTypedArray(), CalcAction.Equals, from = st)
        assertEquals(d("3"), st.ans)
        assertEquals(d("2"), st.preAns)
        st = run(CalcAction.AllClear, CalcAction.Const("PreAns"), from = st)
        assertEquals("2", st.result)
    }

    // ---- ÷R ----

    @Test fun quotientAndRemainder() {
        assertEquals("3", ev("17÷ʀ5"))
        assertEquals("-3", ev("−17÷ʀ5"))
        val st = run(*keys("17").toTypedArray(), CalcAction.Binary("÷ʀ"), CalcAction.Digit('5'))
        assertEquals("3 R 2", st.result)
        val done = run(CalcAction.Equals, from = st)
        assertEquals("3 R 2", done.result)
        assertEquals(d("3"), done.ans)
        assertEquals("3 R 2", done.lines.last().result)
        // Not the last operation: only the number is shown
        val other = run(*keys("2+17").toTypedArray(), CalcAction.Binary("÷ʀ"), CalcAction.Digit('5'))
        assertEquals("5", other.result)
        // Decimals are refused
        assertTrue(try { Evaluator.evaluate("1.5÷ʀ2"); false } catch (e: CalcException) { true })
    }

    // ---- Norm / Fix / Sci / SI ----

    @Test fun fixAndSciFormat() {
        val fix2 = DisplayFmt(DisplayFmt.FIX, 2)
        assertEquals("3.14", NumberFormat.format(d("3.14159"), false, false, fix2))
        assertEquals("3.10", NumberFormat.format(d("3.1"), false, false, fix2))
        assertEquals("0.00", NumberFormat.format(d("0.001"), false, false, fix2))
        assertEquals("3", NumberFormat.format(d("2.5"), false, false, DisplayFmt(DisplayFmt.FIX, 0)))
        assertEquals("-2.50", NumberFormat.format(d("-2.5"), false, false, fix2))
        val sci3 = DisplayFmt(DisplayFmt.SCI, 3)
        assertEquals("1.23E+4", NumberFormat.format(d("12345"), false, false, sci3))
        assertEquals("1.20E-4", NumberFormat.format(d("0.00012"), false, false, sci3))
        assertEquals("1.000E+0", NumberFormat.format(d("1"), false, false, DisplayFmt(DisplayFmt.SCI, 4)))
        assertEquals("-9.88E+2", NumberFormat.format(d("-987.65"), false, false, sci3))
        assertEquals("1E+3", NumberFormat.format(d("999.9"), false, false, DisplayFmt(DisplayFmt.SCI, 1)))
        // Norm is unchanged
        assertEquals("0.5", NumberFormat.format(d("0.5"), false, false, DisplayFmt()))
    }

    @Test fun siOutput() {
        val si = DisplayFmt(si = true)
        assertEquals("12.5k", NumberFormat.format(d("12500"), true, false, si))
        assertEquals("2m", NumberFormat.format(d("0.002"), true, false, si))
        assertEquals("1.5µ", NumberFormat.format(d("0.0000015"), true, false, si))
        assertEquals("123", NumberFormat.format(d("123"), true, false, si))
        assertEquals("3G", NumberFormat.format(d("3000000000"), true, false, si))
        // Out of the prefix range the E form is kept
        assertEquals("1E+15", NumberFormat.format(d("1E15"), true, false, si))
    }

    @Test fun formatKeysInReducer() {
        var st = run(CalcAction.SetSci(true), *keys("1/3").toTypedArray())
        assertEquals("0.333333333333333333333333333333", st.result)
        st = run(CalcAction.CycleFix, from = st)
        assertEquals(DisplayFmt(DisplayFmt.FIX, 2), st.fmt)
        assertEquals("0.33", st.result)
        st = run(CalcAction.CycleFix, from = st)
        assertEquals("0.333", st.result)
        st = run(CalcAction.CycleSci, from = st)
        assertEquals("3.33E-1", st.result)
        st = run(CalcAction.Equals, from = st)
        assertEquals("3.33E-1", st.result)
        // The style also applies to a finished result
        st = run(CalcAction.CycleSci, from = st)
        assertEquals("3.333E-1", st.result)
        st = run(CalcAction.SetNorm, from = st)
        assertEquals(DisplayFmt.NORM, st.fmt.mode)
        // Sci digits go up to 10 and then back to Norm (never down to a single digit)
        var w = CalcState(fmt = DisplayFmt(DisplayFmt.SCI, 10))
        w = run(CalcAction.CycleSci, from = w)
        assertEquals(DisplayFmt.NORM, w.fmt.mode)
        var f = CalcState(fmt = DisplayFmt(DisplayFmt.FIX, 9))
        f = run(CalcAction.CycleFix, from = f)
        assertEquals(0, f.fmt.digits)
    }

    @Test fun fixKeepsFormatThroughAllClear() {
        var st = run(CalcAction.SetSci(true), CalcAction.CycleFix)
        st = run(CalcAction.AllClear, *keys("2/3").toTypedArray(), from = st)
        assertEquals("0.67", st.result)
    }

    // ---- Recurring decimals ----

    @Test fun recurringDecimals() {
        assertEquals("0." to "3", RecurringDecimal.of(d("0.3333333333333333")))
        assertEquals("0.1" to "6", RecurringDecimal.of(d("0.16666666666666666")))
        assertEquals("0." to "142857", RecurringDecimal.of(BigDecimal(1.0 / 7)))
        assertEquals("3." to "142857", RecurringDecimal.of(BigDecimal(22.0 / 7)))
        assertEquals("0.08" to "3", RecurringDecimal.of(BigDecimal(1.0 / 12)))
        assertEquals("−0." to "3", RecurringDecimal.of(BigDecimal(-1.0 / 3)))
        assertNull(RecurringDecimal.of(d("0.5")))
        assertNull(RecurringDecimal.of(d("3")))
        assertNull(RecurringDecimal.of(d("0.3141592653")))
    }

    @Test fun recurringInReducer() {
        var st = run(CalcAction.ToggleRecur)
        st = run(*keys("1/6").toTypedArray(), from = st)
        assertEquals("0.1" to "6", st.recurring)
        st = run(CalcAction.Equals, from = st)
        assertEquals("0.1" to "6", st.recurring)
        val off = run(CalcAction.ToggleRecur, from = st)
        assertNull(off.recurring)
    }

    // ---- Complex numbers ----

    private fun cx(e: String, degrees: Boolean = true) = Evaluator.evaluateComplex(e, degrees)
    private fun txt(e: String, degrees: Boolean = true) = cx(e, degrees).let { it.re.stripTrailingZeros().toPlainString() + "|" + it.im.stripTrailingZeros().toPlainString() }

    @Test fun complexArithmetic() {
        assertEquals("11|-2", txt("(3+4×i)×(1−2×i)"))
        assertEquals("4|6", txt("(1+2×i)+(3+4×i)"))
        assertEquals("-1|0", txt("i×i"))
        assertEquals("0.44|0.08", txt("(11+2×i)÷25"))
        assertEquals("-0.2|0.4", txt("(1+2×i)÷(3−4×i)"))
        assertEquals("0|2", txt("(1+i)²"))
        assertEquals("-2|2", txt("(1+i)^3"))
        assertEquals("5|0", txt("abs(3+4×i)"))
        assertEquals("3|-4", txt("conj(3+4×i)"))
        assertEquals("45|0", txt("arg(1+i)"))
        assertEquals("3|0", txt("Re(3+4×i)"))
        assertEquals("4|0", txt("Im(3+4×i)"))
        assertEquals("2|1", txt("√(3+4×i)"))
        assertEquals("0.5|-0.5", txt("1÷(1+i)"))
    }

    @Test fun polarInput() {
        assertEquals("0|2", txt("2∠90"))
        assertEquals("1|0", txt("1∠0"))
        assertEquals("0|1", txt("1∠(π÷2)", degrees = false))
        assertEquals("-1|0", txt("1∠180"))
        // Product of two polar values: 2∠30 times 3∠60 is 6∠90
        assertEquals("0|6", txt("2∠30×3∠60"))
    }

    @Test fun eulerIdentityIsExact() {
        assertEquals("-1|0", txt("e^(i×π)", degrees = false))
    }

    @Test fun complexIsRefusedByRealEvaluate() {
        assertTrue(try { Evaluator.evaluate("3+4×i"); false } catch (e: CalcException) { e.message == "Complex result" })
        assertEquals("-1", ev("i×i"))
        // Real-only operators refuse complex values
        assertTrue(try { cx("(1+i)mod2"); false } catch (e: CalcException) { true })
        assertTrue(try { cx("i÷0"); false } catch (e: CalcException) { e.message == "Divide by zero" })
    }

    @Test fun complexInReducer() {
        val keysIn = listOf(CalcAction.Digit('3'), CalcAction.Operator('+'), CalcAction.Digit('4'), CalcAction.Const("i"))
        var st = run(*keysIn.toTypedArray())
        assertEquals("3+4×i", st.expression)
        assertEquals("3+4i", st.result)
        assertNull(st.resultValue)
        assertNotNull(st.complex)
        assertTrue(st.fraction!!.startsWith("5∠"))
        st = run(CalcAction.Equals, from = st)
        assertEquals("(3+4×i)", st.expression)
        assertEquals("3+4i", st.lines.last().result)
        // Continue with the complex value
        st = run(CalcAction.Operator(CalcReducer.TIMES), CalcAction.Const("i"), from = st)
        assertEquals("-4+3i", st.result)
        // A real result clears the complex state
        val real = run(CalcAction.Const("i"), CalcAction.Operator(CalcReducer.TIMES), CalcAction.Const("i"))
        assertEquals("-1", real.result)
        assertNull(real.complex)
    }

    @Test fun complexTextAndPolar() {
        val z = Evaluator.evaluateComplex("(3+4×i)")
        assertEquals("3+4i", MainTools.complexText(z, DisplayFmt(), false, false))
        assertEquals("5∠53.1301023542", MainTools.polarText(z, true, false, DisplayFmt(), false, false))
        assertEquals("-i", MainTools.complexText(Evaluator.evaluateComplex("−i"), DisplayFmt(), false, false))
        assertEquals("2i", MainTools.complexText(Evaluator.evaluateComplex("2×i"), DisplayFmt(), false, false))
        assertEquals("(−2−i)", MainTools.complexSeed(Evaluator.evaluateComplex("−2−i")))
        assertEquals("(5×i)", MainTools.complexSeed(Evaluator.evaluateComplex("5×i")))
    }

    // ---- CALC and SOLVE helpers ----

    private val scope = MainTools.Scope(true, false, null, null, emptyMap())

    @Test fun variablesInExpression() {
        assertEquals(listOf("A", "X"), Sci.variablesIn("A×X+sin(30)+2"))
        assertEquals(emptyList<String>(), Sci.variablesIn("sin(30)+2"))
        assertEquals(listOf("B", "Y"), Sci.variablesIn("Y+B"))
    }

    @Test fun calcWithVariables() {
        val r = MainTools.calc("A×X+B", mapOf("A" to d("2"), "X" to d("3"), "B" to d("1")), scope, DisplayFmt(), false, false)
        assertEquals("7", r.rows[0].text)
        assertEquals("7", r.rows[0].numeric)
        val c = MainTools.calc("A+i", mapOf("A" to d("2")), scope, DisplayFmt(), false, false)
        assertEquals("2+i", c.rows[0].text)
        assertNull(c.rows[0].numeric)
        val bad = MainTools.calc("1÷A", mapOf("A" to d("0")), scope, DisplayFmt(), false, false)
        assertTrue(bad.rows.isEmpty())
    }

    @Test fun solveEquation() {
        val r = MainTools.solve("X²−4=0", "X", 1.0, emptyMap(), scope)
        assertEquals("X", r.rows[0].label.take(1))
        assertTrue(r.rows.any { it.numeric == "2" })
        val lin = MainTools.solve("2×X+3=11", "X", 0.0, emptyMap(), scope)
        assertEquals("4", lin.rows[0].numeric)
        val withA = MainTools.solve("A×X=12", "X", 1.0, mapOf("A" to d("3")), scope)
        assertEquals("4", withA.rows[0].numeric)
        val noEq = MainTools.solve("X−5", "X", 0.0, emptyMap(), scope)
        assertEquals("5", noEq.rows[0].numeric)
    }

    @Test fun setVarsAction() {
        val st = run(CalcAction.SetVars(mapOf("X" to d("5"))))
        assertEquals(d("5"), st.vars["X"])
        val with = run(CalcAction.Const("X"), CalcAction.Operator('+'), CalcAction.Digit('1'), from = st)
        assertEquals("6", with.result)
    }
}
