package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.MathContext

/** One line of a value table: x, f(x) and optionally g(x); a failed value is null. */
data class TableRow(val x: BigDecimal, val f: BigDecimal?, val g: BigDecimal?)

/**
 * Numeric tools for an expression of x: sum, product, integral, derivative, equation solving and value tables.
 * The expression is given as a function; it throws [CalcException] (or ArithmeticException) where it is undefined.
 */
object FunctionTools {
    private val MC = MathContext(34)

    /** Largest number of terms of a sum or a product. */
    const val MAX_TERMS = 100000

    /** Largest number of rows of a value table. */
    const val MAX_TABLE_ROWS = 100

    private fun fail(note: String) = EqResult(emptyList(), note)

    private fun isWhole(x: BigDecimal): Boolean = x.signum() == 0 || x.stripTrailingZeros().scale() <= 0

    // ---- Sum and product ----

    /** Σ (sum = true) or Π (sum = false) of f(k) for k from [from] to [to] in steps of one. */
    fun series(sum: Boolean, f: (BigDecimal) -> BigDecimal, from: BigDecimal, to: BigDecimal): EqResult {
        if (!isWhole(from) || !isWhole(to)) return fail("The limits must be whole numbers")
        if (to < from) return fail("The upper limit must not be below the lower limit")
        val count = to.subtract(from).add(BigDecimal.ONE)
        if (count > BigDecimal(MAX_TERMS)) return fail("Too many terms (largest is $MAX_TERMS)")
        var total = if (sum) BigDecimal.ZERO else BigDecimal.ONE
        var k = from
        val n = count.toInt()
        try {
            for (i in 0 until n) {
                val v = f(k)
                total = if (sum) total.add(v, MC) else total.multiply(v, MC)
                k = k.add(BigDecimal.ONE)
            }
        } catch (e: CalcException) {
            return fail(e.message ?: "Math error")
        } catch (e: ArithmeticException) {
            return fail("Math error")
        }
        return EqResult(listOf(ToolFmt.row(if (sum) "Σ" else "Π", total)), null)
    }

    // ---- Integral (adaptive Gauss-Kronrod 7/15) ----

    private val XGK = doubleArrayOf(
        0.991455371120812639206854697526329, 0.949107912342758524526189684047851,
        0.864864423359769072789712788640926, 0.741531185599394439863864773280788,
        0.586087235467691130294144838258730, 0.405845151377397166906606412076961,
        0.207784955007898467600689403773245, 0.0,
    )
    private val WGK = doubleArrayOf(
        0.022935322010529224963732008058970, 0.063092092629978553290700663189204,
        0.104790010322250183839876322541518, 0.140653259715525918745189590510238,
        0.169004726639267902826583426598550, 0.190350578064785409913256402421014,
        0.204432940075298892414161999234649, 0.209482141084727828012999174891714,
    )
    private val WG = doubleArrayOf(
        0.129484966168869693270611432679082, 0.279705391489276667901467771423780,
        0.381830050505118944950369775488975, 0.417959183673469387755102040816327,
    )

    private class Budget(var evals: Int)

    /** One 15-point step: the value and an estimate of its error. Only inner points are used, never the ends. */
    private fun kronrod(f: (Double) -> Double, a: Double, b: Double, budget: Budget): DoubleArray {
        val c = (a + b) / 2.0
        val h = (b - a) / 2.0
        val fc = f(c)
        var rk = fc * WGK[7]
        var rg = fc * WG[3]
        for (j in 0 until 7) {
            val dx = h * XGK[j]
            val f1 = f(c - dx)
            val f2 = f(c + dx)
            rk += WGK[j] * (f1 + f2)
            if (j % 2 == 1) rg += WG[j / 2] * (f1 + f2)
        }
        budget.evals += 15
        return doubleArrayOf(rk * h, Math.abs((rk - rg) * h))
    }

    private fun adapt(f: (Double) -> Double, a: Double, b: Double, tol: Double, depth: Int, budget: Budget): Double {
        val r = kronrod(f, a, b, budget)
        if (r[1] <= tol * Math.max(1.0, Math.abs(r[0])) || depth >= 40 || budget.evals > 60000) return r[0]
        val m = (a + b) / 2.0
        return adapt(f, a, m, tol, depth + 1, budget) + adapt(f, m, b, tol, depth + 1, budget)
    }

    /** The definite integral of f from [a] to [b], to about ten digits. */
    fun integral(f: (Double) -> Double, a: Double, b: Double): EqResult {
        if (a == b) return EqResult(listOf(ToolFmt.row("∫", BigDecimal.ZERO)), null)
        val sign = if (a < b) 1.0 else -1.0
        val lo = Math.min(a, b)
        val hi = Math.max(a, b)
        return try {
            val value = sign * adapt(f, lo, hi, 1e-11, 0, Budget(0))
            EqResult(listOf(ToolFmt.row("∫", ToolFmt.fromDouble(value, 10))), null)
        } catch (e: CalcException) {
            fail(e.message ?: "Math error")
        } catch (e: ArithmeticException) {
            fail("Math error")
        }
    }

    // ---- Derivative (central differences with Richardson extrapolation) ----

    /** The derivative of f at [x]. */
    fun derivative(f: (Double) -> Double, x: Double): EqResult {
        return try {
            val h0 = Math.max(1e-2 * Math.abs(x), 1e-2)
            val d = Array(6) { DoubleArray(6) }
            for (i in 0 until 6) {
                val h = h0 / Math.pow(2.0, i.toDouble())
                d[i][0] = (f(x + h) - f(x - h)) / (2.0 * h)
                for (j in 1..i) {
                    d[i][j] = d[i][j - 1] + (d[i][j - 1] - d[i - 1][j - 1]) / (Math.pow(4.0, j.toDouble()) - 1.0)
                }
            }
            val value = d[5][5]
            val clean = if (Math.abs(value) < 1e-9) 0.0 else value
            EqResult(listOf(ToolFmt.row("d/dx", ToolFmt.fromDouble(clean, 9))), null)
        } catch (e: CalcException) {
            fail(e.message ?: "Math error")
        } catch (e: ArithmeticException) {
            fail("Math error")
        }
    }

    // ---- Equation solving ----

    private fun safe(f: (Double) -> Double, x: Double): Double = try {
        val v = f(x)
        if (v.isNaN() || v.isInfinite()) Double.NaN else v
    } catch (e: CalcException) {
        Double.NaN
    } catch (e: ArithmeticException) {
        Double.NaN
    }

    /** Newton's method (with a numeric slope and shorter steps when it overshoots) from [guess]; null when it fails. */
    private fun newton(f: (Double) -> Double, guess: Double): Double? {
        var x = guess
        var fx = safe(f, x)
        if (fx.isNaN()) return null
        for (iter in 0 until 200) {
            if (fx == 0.0) return x
            val h = 1e-7 * Math.max(1.0, Math.abs(x))
            val slope = (safe(f, x + h) - safe(f, x - h)) / (2.0 * h)
            if (slope.isNaN() || slope == 0.0) return null
            var step = fx / slope
            var next = x - step
            var fn = safe(f, next)
            var tries = 0
            while ((fn.isNaN() || Math.abs(fn) > Math.abs(fx)) && tries < 40) {
                step /= 2.0
                next = x - step
                fn = safe(f, next)
                tries++
            }
            if (fn.isNaN()) return null
            val moved = Math.abs(next - x)
            x = next
            fx = fn
            if (moved <= 1e-15 * Math.max(1.0, Math.abs(x)) || Math.abs(fx) < 1e-15) return x
        }
        return if (Math.abs(fx) < 1e-9) x else null
    }

    /** Bisection of f between [lo] and [hi], which must have values of opposite sign. */
    private fun bisect(f: (Double) -> Double, lo0: Double, hi0: Double): Double {
        var lo = lo0
        var hi = hi0
        var flo = safe(f, lo)
        for (i in 0 until 200) {
            val mid = (lo + hi) / 2.0
            val fm = safe(f, mid)
            if (fm.isNaN()) return mid
            if (fm == 0.0) return mid
            if ((fm < 0) == (flo < 0)) { lo = mid; flo = fm } else hi = mid
        }
        return (lo + hi) / 2.0
    }

    /** Roots of f found by looking for sign changes between -[range] and +[range]. */
    private fun scan(f: (Double) -> Double, range: Double, steps: Int): List<Double> {
        val roots = ArrayList<Double>()
        var prevX = -range
        var prevF = safe(f, prevX)
        for (i in 1..steps) {
            val x = -range + 2.0 * range * i / steps
            val fx = safe(f, x)
            if (!prevF.isNaN() && !fx.isNaN()) {
                if (fx == 0.0) roots.add(x)
                else if (prevF != 0.0 && (prevF < 0) != (fx < 0)) {
                    val r = bisect(f, prevX, x)
                    // A jump across a pole is no root: the value at the point must be small next to the values around
                    val fr = Math.abs(safe(f, r))
                    if (!fr.isNaN() && fr <= Math.max(Math.abs(prevF), Math.abs(fx)) * 1e-3 + 1e-9) roots.add(r)
                }
            }
            prevX = x
            prevF = fx
        }
        return roots
    }

    private fun tidyRoot(x: Double): Double = if (Math.abs(x) < 1e-12) 0.0 else x

    /** Solves f(x) = 0: the root nearest to [guess] first, then other roots between -100 and 100. */
    fun solve(f: (Double) -> Double, guess: Double): EqResult {
        var main = newton(f, guess)
        if (main == null) {
            // Look for a sign change around the guess, in wider and wider rings
            for (radius in doubleArrayOf(1.0, 10.0, 100.0, 1e3, 1e4, 1e6)) {
                var prevX = guess - radius
                var prevF = safe(f, prevX)
                var found: Double? = null
                for (i in 1..400) {
                    val x = guess - radius + 2.0 * radius * i / 400
                    val fx = safe(f, x)
                    if (!prevF.isNaN() && !fx.isNaN() && prevF != 0.0 && (prevF < 0) != (fx < 0)) {
                        found = bisect(f, prevX, x)
                        break
                    }
                    prevX = x
                    prevF = fx
                }
                if (found != null) { main = found; break }
            }
        }
        if (main == null) return fail("Cannot solve this equation")
        val roots = ArrayList<Double>()
        roots.add(tidyRoot(main))
        for (r in scan(f, 100.0, 4000)) {
            val t = tidyRoot(r)
            if (roots.none { Math.abs(it - t) <= 1e-7 * Math.max(1.0, Math.abs(t)) }) roots.add(t)
        }
        val rows = ArrayList<EqRow>()
        roots.take(8).forEachIndexed { i, r ->
            val label = if (roots.size == 1) "X" else "X" + "₁₂₃₄₅₆₇₈"[i]
            rows.add(ToolFmt.row(label, ToolFmt.fromDouble(r)))
        }
        val residual = safe(f, roots[0])
        val note = if (residual.isNaN()) null else "L − R = " + ToolFmt.text(ToolFmt.fromDouble(if (Math.abs(residual) < 1e-12) 0.0 else residual, 3))
        return EqResult(rows, note)
    }

    // ---- Value table ----

    /** The rows of a table of f (and g) from [start] to [end] in steps of [step]; null with a note when the range is wrong. */
    fun table(
        f: (BigDecimal) -> BigDecimal, g: ((BigDecimal) -> BigDecimal)?,
        start: BigDecimal, end: BigDecimal, step: BigDecimal,
    ): Pair<List<TableRow>, String?> {
        if (step.signum() <= 0) return Pair(emptyList(), "The step must be above zero")
        if (end < start) return Pair(emptyList(), "The end must not be below the start")
        val count = end.subtract(start).divide(step, MC).setScale(0, java.math.RoundingMode.FLOOR).add(BigDecimal.ONE)
        if (count > BigDecimal(MAX_TABLE_ROWS)) return Pair(emptyList(), "Too many rows (largest is $MAX_TABLE_ROWS)")
        val rows = ArrayList<TableRow>()
        var x = start
        for (i in 0 until count.toInt()) {
            fun value(h: ((BigDecimal) -> BigDecimal)?): BigDecimal? {
                if (h == null) return null
                return try { h(x) } catch (e: CalcException) { null } catch (e: ArithmeticException) { null }
            }
            rows.add(TableRow(x, value(f), value(g)))
            x = x.add(step, MC)
        }
        return Pair(rows, null)
    }
}
