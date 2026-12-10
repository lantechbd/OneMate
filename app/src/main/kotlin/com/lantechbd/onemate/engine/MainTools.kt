package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.MathContext

/** Helpers behind the CALC and SOLVE keys of the Scientific mode: they work on the expression typed in the main line. */
object MainTools {
    /** Everything an expression needs besides its own variables. */
    class Scope(
        val degrees: Boolean, val grad: Boolean, val ans: BigDecimal?, val preAns: BigDecimal?,
        val vars: Map<String, BigDecimal>,
    )

    /** CALC: the expression with the given variable values. A complex result comes back as a + bi text. */
    fun calc(expression: String, values: Map<String, BigDecimal>, scope: Scope, fmt: DisplayFmt, compact: Boolean, eng: Boolean): EqResult {
        val cx = try {
            Evaluator.evaluateComplex(expression, scope.degrees, scope.ans, scope.grad, scope.vars + values, scope.preAns)
        } catch (e: CalcException) {
            return EqResult(emptyList(), e.message ?: "Math error")
        } catch (e: ArithmeticException) {
            return EqResult(emptyList(), "Math error")
        }
        if (cx.im.signum() != 0) {
            val text = complexText(cx, fmt, compact, eng)
            return EqResult(listOf(EqRow("", text, null)), null)
        }
        val text = NumberFormat.format(cx.re, compact, eng, fmt)
        return EqResult(listOf(EqRow("", text, cx.re.round(MathContext(30)).stripTrailingZeros().toPlainString())), null)
    }

    /** a + bi as text, for example 3+4i or -2-i. */
    fun complexText(cx: CxValue, fmt: DisplayFmt, compact: Boolean, eng: Boolean): String {
        // The same plain minus as the numbers written by NumberFormat
        val minus = "-"
        fun f(x: BigDecimal) = NumberFormat.format(x, compact, eng, fmt)
        val imAbs = cx.im.abs()
        val unit = fmt.mode == DisplayFmt.NORM && imAbs.compareTo(BigDecimal.ONE) == 0
        val imText = (if (unit) "" else f(imAbs)) + "i"
        if (cx.re.signum() == 0) return (if (cx.im.signum() < 0) minus else "") + imText
        return f(cx.re) + (if (cx.im.signum() < 0) minus else "+") + imText
    }

    /** The same complex value in polar form, for example 5∠53.13 (the angle is in the current angle unit). */
    fun polarText(cx: CxValue, degrees: Boolean, grad: Boolean, fmt: DisplayFmt, compact: Boolean, eng: Boolean): String {
        val re = cx.re.toDouble()
        val im = cx.im.toDouble()
        val r = Math.hypot(re, im)
        val raw = Math.atan2(im, re)
        val angle = when {
            grad -> Math.toDegrees(raw) / 0.9
            degrees -> Math.toDegrees(raw)
            else -> raw
        }
        fun tidy(x: Double): BigDecimal =
            if (Math.abs(x) < 1e-12) BigDecimal.ZERO else BigDecimal(x).round(MathContext(12)).stripTrailingZeros()
        return NumberFormat.format(tidy(r), compact, eng, fmt) + "∠" + NumberFormat.format(tidy(angle), compact, eng, fmt)
    }

    /** The expression as a value that can seed the next calculation: 3+4i becomes (3+4×i). */
    fun complexSeed(cx: CxValue): String {
        val minus = "−"
        fun f(x: BigDecimal) = x.round(MathContext(30)).stripTrailingZeros().toPlainString().replace('-', '−')
        val imAbs = cx.im.abs()
        val imText = (if (imAbs.compareTo(BigDecimal.ONE) == 0) "" else f(imAbs) + "×") + "i"
        if (cx.re.signum() == 0) return "(" + (if (cx.im.signum() < 0) minus else "") + imText + ")"
        return "(" + f(cx.re) + (if (cx.im.signum() < 0) minus else "+") + imText + ")"
    }

    /**
     * SOLVE: the expression is "left = right" (or just an expression that should become zero). [unknown] is the variable to
     * find, started at [guess]; the other variables come from [values].
     */
    fun solve(expression: String, unknown: String, guess: Double, values: Map<String, BigDecimal>, scope: Scope): EqResult {
        val at = expression.indexOf('=')
        val left = if (at >= 0) expression.substring(0, at) else expression
        val right = if (at >= 0) expression.substring(at + 1) else ""
        if (left.isBlank()) return EqResult(emptyList(), "Empty")
        val base = scope.vars + values
        fun value(text: String, x: Double): Double {
            if (text.isBlank()) return 0.0
            val vars = base + (unknown to BigDecimal(x, MathContext(17)))
            return Evaluator.evaluate(text, scope.degrees, scope.ans, scope.grad, vars, scope.preAns).toDouble()
        }
        val f: (Double) -> Double = { x -> value(left, x) - value(right, x) }
        val raw = FunctionTools.solve(f, guess)
        // The tool names its answers X; here they carry the name of the unknown
        val rows = raw.rows.map { row -> row.copy(label = unknown + row.label.drop(1)) }
        return EqResult(rows, raw.note)
    }
}
