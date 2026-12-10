package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.MathContext

/** Answer of the Statistics tool: lines to show (reusing [EqRow]) and an optional note such as the fitted formula. */
data class StatResult(val rows: List<EqRow>, val note: String?)

/** A fitted curve of the Statistics tool: y = f(x) with its coefficients and the correlation r (null when not defined). */
class StatModel(val kind: Int, val a: Double, val b: Double, val c: Double, val r: Double?, val d: Double = 0.0, val e: Double = 0.0) {
    /** The estimated y for [x], or null when the curve is not defined there. */
    fun predictY(x: Double): Double? = when (kind) {
        Statistics.LINEAR -> a + b * x
        Statistics.QUADRATIC -> a + b * x + c * x * x
        Statistics.CUBIC -> a + x * (b + x * (c + x * d))
        Statistics.QUARTIC -> a + x * (b + x * (c + x * (d + x * e)))
        Statistics.EXPONENTIAL -> a * Math.exp(b * x)
        Statistics.POWER -> if (x > 0) a * Math.pow(x, b) else null
        Statistics.AB_EXP -> a * Math.pow(b, x)
        Statistics.INVERSE -> if (x != 0.0) a + b / x else null
        Statistics.LOGISTIC -> c / (1.0 + a * Math.exp(-b * x))
        Statistics.SINE -> a * Math.sin(b * x + c) + d
        else -> if (x > 0) a + b * Math.log(x) else null
    }?.takeIf { it.isFinite() }

    /** The estimated x values for [y] (a quadratic can have two). */
    fun predictX(y: Double): List<Double> {
        val list: List<Double> = when (kind) {
            Statistics.LINEAR -> if (b != 0.0) listOf((y - a) / b) else emptyList()
            Statistics.QUADRATIC -> {
                if (c == 0.0) {
                    if (b != 0.0) listOf((y - a) / b) else emptyList()
                } else {
                    val d = b * b - 4.0 * c * (a - y)
                    if (d < 0) emptyList() else {
                        val s = Math.sqrt(d)
                        listOf((-b + s) / (2.0 * c), (-b - s) / (2.0 * c)).sortedDescending()
                    }
                }
            }
            Statistics.CUBIC, Statistics.QUARTIC -> {
                // Polynomial.roots wants the constant term first
                val coef = if (kind == Statistics.CUBIC) listOf(a - y, b, c, d) else listOf(a - y, b, c, d, e)
                if (coef.last() == 0.0) emptyList() else Polynomial.roots(coef).first.sortedDescending()
            }
            Statistics.EXPONENTIAL -> if (a != 0.0 && b != 0.0 && y / a > 0) listOf(Math.log(y / a) / b) else emptyList()
            Statistics.POWER -> if (a != 0.0 && b != 0.0 && y / a > 0) listOf(Math.pow(y / a, 1.0 / b)) else emptyList()
            Statistics.AB_EXP -> if (a != 0.0 && b > 0.0 && b != 1.0 && y / a > 0) listOf(Math.log(y / a) / Math.log(b)) else emptyList()
            Statistics.INVERSE -> if (y != a && b != 0.0) listOf(b / (y - a)) else emptyList()
            Statistics.LOGISTIC -> if (a > 0.0 && b != 0.0 && y > 0.0 && y < c && c > 0.0) listOf(-Math.log((c / y - 1.0) / a) / b) else emptyList()
            Statistics.SINE -> if (a != 0.0 && b != 0.0 && Math.abs((y - d) / a) <= 1.0) {
                // The first two answers of the wave that repeat around the origin
                val base = Math.asin((y - d) / a)
                listOf((base - c) / b, (Math.PI - base - c) / b)
            } else emptyList()
            else -> if (b != 0.0) listOf(Math.exp((y - a) / b)) else emptyList()
        }
        return list.filter { it.isFinite() }
    }
}

/**
 * One-variable statistics (with frequencies) and regression for the Statistics tool.
 * Kinds: 0 = one variable, 1 = a+bx, 2 = a+bx+cx², 3 = a·e^(bx), 4 = a·x^b, 5 = a+b·ln x, 6 = a·b^x, 7 = a+b/x.
 */
object Statistics {
    const val ONE_VAR = 0
    const val LINEAR = 1
    const val QUADRATIC = 2
    const val EXPONENTIAL = 3
    const val POWER = 4
    const val LOG = 5
    const val AB_EXP = 6
    const val INVERSE = 7
    const val CUBIC = 8
    const val QUARTIC = 9
    const val LOGISTIC = 10
    const val SINE = 11

    private val MC12 = MathContext(12)

    /** A number as the tool shows it: 12 significant digits, no noise next to zero. */
    fun clean(d: Double): BigDecimal {
        if (d.isNaN() || d.isInfinite() || Math.abs(d) < 1e-12) return BigDecimal.ZERO
        return BigDecimal(d).round(MC12).stripTrailingZeros()
    }

    fun show(d: Double): String = NumberFormat.format(clean(d), true).replace('-', '−')

    private fun row(label: String, d: Double): EqRow {
        val bd = clean(d)
        return EqRow(label, NumberFormat.format(bd, true).replace('-', '−'), bd.toExpressionText())
    }

    // ---- One variable ----

    /** Statistics of the values [x] with frequencies [f] (same length, every frequency above zero). */
    fun oneVar(x: List<Double>, f: List<Double>): StatResult {
        val n = f.sum()
        if (x.isEmpty() || n <= 0.0) return StatResult(emptyList(), null)
        var sumX = 0.0
        var sumX2 = 0.0
        for (i in x.indices) { sumX += x[i] * f[i]; sumX2 += x[i] * x[i] * f[i] }
        val mean = sumX / n
        var ss = 0.0
        for (i in x.indices) ss += f[i] * (x[i] - mean) * (x[i] - mean)
        val rows = ArrayList<EqRow>()
        rows.add(row("n", n))
        rows.add(row("Σx", sumX))
        rows.add(row("Σx²", sumX2))
        rows.add(row("Mean", mean))
        rows.add(row("σx (population)", Math.sqrt(ss / n)))
        if (n > 1.0) rows.add(row("sx (sample)", Math.sqrt(ss / (n - 1.0))))
        rows.add(row("Min", x.min()))
        rows.add(row("Max", x.max()))
        // Median and quartiles need whole frequencies
        val whole = f.all { it == Math.floor(it) } && n == Math.floor(n) && n <= 1.0e12
        if (whole) {
            val order = x.indices.sortedBy { x[it] }
            val values = order.map { x[it] }
            val counts = order.map { f[it].toLong() }
            val total = n.toLong()
            fun kth(k: Long): Double {
                var seen = 0L
                for (i in values.indices) { seen += counts[i]; if (k <= seen) return values[i] }
                return values.last()
            }
            fun medianOf(lo: Long, hi: Long): Double {
                val len = hi - lo + 1
                return if (len % 2L == 1L) kth(lo + len / 2) else (kth(lo + len / 2 - 1) + kth(lo + len / 2)) / 2.0
            }
            rows.add(row("Median", medianOf(1, total)))
            val half = total / 2
            if (half >= 1) {
                rows.add(row("Q1", medianOf(1, half)))
                rows.add(row("Q3", medianOf(total - half + 1, total)))
            }
        }
        return StatResult(rows, null)
    }

    // ---- Regression ----

    /** Least squares line v = a + b u; returns (a, b, r) or null when u does not vary. */
    private fun line(u: List<Double>, v: List<Double>): Triple<Double, Double, Double>? {
        val n = u.size.toDouble()
        val su = u.sum(); val sv = v.sum()
        val suu = u.sumOf { it * it }; val svv = v.sumOf { it * it }
        val suv = u.indices.sumOf { u[it] * v[it] }
        val dx = n * suu - su * su
        if (Math.abs(dx) < 1e-300) return null
        val b = (n * suv - su * sv) / dx
        val a = (sv - b * su) / n
        val dy = n * svv - sv * sv
        val r = if (dy <= 0.0) 1.0 else (n * suv - su * sv) / Math.sqrt(dx * dy)
        return Triple(a, b, r)
    }

    private fun det3(m: DoubleArray): Double =
        m[0] * (m[4] * m[8] - m[5] * m[7]) - m[1] * (m[3] * m[8] - m[5] * m[6]) + m[2] * (m[3] * m[7] - m[4] * m[6])

    /** The fitted curve of [kind] for the points, or null when it cannot be fitted (a note says why through [fitProblem]). */
    fun fit(kind: Int, x: List<Double>, y: List<Double>): StatModel? {
        if (x.size < 2) return null
        return when (kind) {
            LINEAR -> line(x, y)?.let { StatModel(kind, it.first, it.second, 0.0, it.third) }
            EXPONENTIAL -> if (y.any { it <= 0.0 }) null
                else line(x, y.map { Math.log(it) })?.let { StatModel(kind, Math.exp(it.first), it.second, 0.0, it.third) }
            POWER -> if (x.any { it <= 0.0 } || y.any { it <= 0.0 }) null
                else line(x.map { Math.log(it) }, y.map { Math.log(it) })?.let { StatModel(kind, Math.exp(it.first), it.second, 0.0, it.third) }
            AB_EXP -> if (y.any { it <= 0.0 }) null
                else line(x, y.map { Math.log(it) })?.let { StatModel(kind, Math.exp(it.first), Math.exp(it.second), 0.0, it.third) }
            INVERSE -> if (x.any { it == 0.0 }) null
                else line(x.map { 1.0 / it }, y)?.let { StatModel(kind, it.first, it.second, 0.0, it.third) }
            LOG -> if (x.any { it <= 0.0 }) null
                else line(x.map { Math.log(it) }, y)?.let { StatModel(kind, it.first, it.second, 0.0, it.third) }
            QUADRATIC -> {
                if (x.size < 3) return null
                val n = x.size.toDouble()
                val s1 = x.sum(); val s2 = x.sumOf { it * it }; val s3 = x.sumOf { it * it * it }; val s4 = x.sumOf { it * it * it * it }
                val t0 = y.sum(); val t1 = x.indices.sumOf { x[it] * y[it] }; val t2 = x.indices.sumOf { x[it] * x[it] * y[it] }
                val m = doubleArrayOf(n, s1, s2, s1, s2, s3, s2, s3, s4)
                val d = det3(m)
                if (Math.abs(d) < 1e-9 * maxOf(1.0, Math.abs(s2 * s4))) return null
                fun col(c: Int): Double {
                    val z = m.copyOf()
                    val rhs = doubleArrayOf(t0, t1, t2)
                    for (r in 0..2) z[r * 3 + c] = rhs[r]
                    return det3(z) / d
                }
                StatModel(kind, col(0), col(1), col(2), null)
            }
            CUBIC, QUARTIC -> fitPolynomial(kind, if (kind == CUBIC) 3 else 4, x, y)
            LOGISTIC -> if (x.size < 4) null else fitLogistic(x, y)
            SINE -> if (x.size < 5) null else fitSine(x, y)
            else -> null
        }
    }

    private fun rSquared(model: StatModel, x: List<Double>, y: List<Double>): Double {
        val my = y.average()
        val ssTot = y.sumOf { (it - my) * (it - my) }
        val ssRes = x.indices.sumOf { val e = y[it] - (model.predictY(x[it]) ?: Double.NaN); e * e }
        if (ssRes.isNaN()) return 0.0
        return if (ssTot <= 0.0) 1.0 else Math.max(0.0, 1.0 - ssRes / ssTot)
    }

    /** Solves the square system m·v = rhs (Gaussian elimination with pivoting); null when it is singular. */
    private fun solveSystem(m: Array<DoubleArray>, rhs: DoubleArray): DoubleArray? {
        val n = rhs.size
        val a = Array(n) { r -> DoubleArray(n + 1) { c -> if (c < n) m[r][c] else rhs[r] } }
        for (k in 0 until n) {
            var p = k
            for (r in k + 1 until n) if (Math.abs(a[r][k]) > Math.abs(a[p][k])) p = r
            if (Math.abs(a[p][k]) < 1e-300) return null
            val t = a[k]; a[k] = a[p]; a[p] = t
            for (r in k + 1 until n) { val f = a[r][k] / a[k][k]; for (c in k..n) a[r][c] -= f * a[k][c] }
        }
        val v = DoubleArray(n)
        for (k in n - 1 downTo 0) { var sum = a[k][n]; for (c in k + 1 until n) sum -= a[k][c] * v[c]; v[k] = sum / a[k][k] }
        return v
    }

    /** y = c / (1 + a·e^(−b·x)) by Levenberg–Marquardt from a start made with a straight-line fit. */
    private fun fitLogistic(x: List<Double>, y: List<Double>): StatModel? {
        val top = y.maxOrNull() ?: return null
        val c0 = if (top > 0) top * 1.05 else return null
        val usable = x.indices.filter { y[it] > 0.0 && y[it] < c0 }
        val start = if (usable.size >= 2) line(usable.map { x[it] }, usable.map { Math.log(c0 / y[it] - 1.0) }) else null
        var p = doubleArrayOf(if (start != null) Math.exp(start.first) else 1.0, if (start != null) -start.second else 1.0, c0)
        fun model(q: DoubleArray, xv: Double) = q[2] / (1.0 + q[0] * Math.exp(-q[1] * xv))
        fun cost(q: DoubleArray): Double = x.indices.sumOf { val e = y[it] - model(q, x[it]); e * e }.let { if (it.isNaN()) Double.MAX_VALUE else it }
        var lambda = 1e-3
        var best = cost(p)
        repeat(300) {
            val jtj = Array(3) { DoubleArray(3) }
            val jtr = DoubleArray(3)
            for (i in x.indices) {
                val e = Math.exp(-p[1] * x[i])
                val den = 1.0 + p[0] * e
                val g = doubleArrayOf(-p[2] * e / (den * den), p[2] * p[0] * x[i] * e / (den * den), 1.0 / den)
                val res = y[i] - model(p, x[i])
                for (r in 0 until 3) { jtr[r] += g[r] * res; for (c in 0 until 3) jtj[r][c] += g[r] * g[c] }
            }
            for (r in 0 until 3) jtj[r][r] *= 1.0 + lambda
            // The step is the solution of (JᵀJ + λ·diag) δ = Jᵀ(y − f); the Jacobian above is the slope of f, so the step is added
            val step = solveSystem(jtj, jtr) ?: return@repeat
            val next = DoubleArray(3) { p[it] + step[it] }
            val c = cost(next)
            if (c < best) { p = next; best = c; lambda = Math.max(lambda / 3.0, 1e-12) } else lambda = Math.min(lambda * 4.0, 1e9)
        }
        val m = StatModel(LOGISTIC, p[0], p[1], p[2], null)
        return StatModel(LOGISTIC, p[0], p[1], p[2], Math.sqrt(rSquared(m, x, y)))
    }

    /** y = a·sin(b·x + c) + d: the best b is searched, the rest follows from a straight least-squares fit. */
    private fun fitSine(x: List<Double>, y: List<Double>): StatModel? {
        val span = (x.maxOrNull() ?: 0.0) - (x.minOrNull() ?: 0.0)
        if (span <= 0.0) return null
        fun linear(b: Double): Triple<DoubleArray, Double, Boolean> {
            val m = Array(3) { DoubleArray(3) }
            val rhs = DoubleArray(3)
            for (i in x.indices) {
                val g = doubleArrayOf(Math.sin(b * x[i]), Math.cos(b * x[i]), 1.0)
                for (r in 0 until 3) { rhs[r] += g[r] * y[i]; for (c in 0 until 3) m[r][c] += g[r] * g[c] }
            }
            val v = solveSystem(m, rhs) ?: return Triple(DoubleArray(3), Double.MAX_VALUE, false)
            val err = x.indices.sumOf { val e = y[it] - (v[0] * Math.sin(b * x[it]) + v[1] * Math.cos(b * x[it]) + v[2]); e * e }
            return Triple(v, err, true)
        }
        val bMin = 2 * Math.PI / (span * 4)
        val bMax = Math.PI * x.size / span
        var bestB = bMin
        var bestErr = Double.MAX_VALUE
        val steps = 4000
        for (i in 0..steps) {
            val b = bMin + (bMax - bMin) * i / steps
            val r = linear(b)
            if (r.third && r.second < bestErr) { bestErr = r.second; bestB = b }
        }
        var lo = bestB - (bMax - bMin) / steps
        var hi = bestB + (bMax - bMin) / steps
        repeat(60) {
            val m1 = lo + (hi - lo) / 3; val m2 = hi - (hi - lo) / 3
            if (linear(m1).second < linear(m2).second) hi = m2 else lo = m1
        }
        val b = (lo + hi) / 2
        val r = linear(b)
        if (!r.third) return null
        val amp = Math.hypot(r.first[0], r.first[1])
        val phase = Math.atan2(r.first[1], r.first[0])
        val m = StatModel(SINE, amp, b, phase, null, r.first[2])
        return StatModel(SINE, amp, b, phase, Math.sqrt(rSquared(m, x, y)), r.first[2])
    }

    /** Least squares polynomial of [degree] by the normal equations (Gaussian elimination with pivoting). */
    private fun fitPolynomial(kind: Int, degree: Int, x: List<Double>, y: List<Double>): StatModel? {
        val size = degree + 1
        if (x.size < size) return null
        // Centre and scale x so the equations stay well conditioned
        val m = Array(size) { DoubleArray(size + 1) }
        for (i in 0 until size) {
            for (j in 0 until size) m[i][j] = x.sumOf { Math.pow(it, (i + j).toDouble()) }
            m[i][size] = x.indices.sumOf { Math.pow(x[it], i.toDouble()) * y[it] }
        }
        val scale = (0 until size).maxOf { i -> Math.abs(m[i][i]) }
        for (col in 0 until size) {
            var pivot = col
            for (r in col + 1 until size) if (Math.abs(m[r][col]) > Math.abs(m[pivot][col])) pivot = r
            if (Math.abs(m[pivot][col]) < 1e-11 * scale) return null
            val tmp = m[col]; m[col] = m[pivot]; m[pivot] = tmp
            for (r in 0 until size) if (r != col) {
                val f = m[r][col] / m[col][col]
                for (k in col..size) m[r][k] -= f * m[col][k]
            }
        }
        val raw = DoubleArray(size) { m[it][size] / m[it][it] }
        // Rounding noise next to zero goes away; the rest keeps 10 significant digits
        val big = raw.maxOf { Math.abs(it) }
        val co = DoubleArray(size) { if (Math.abs(raw[it]) < 1e-9 * big) 0.0 else java.math.BigDecimal(raw[it]).round(java.math.MathContext(10)).toDouble() }
        val my = y.average()
        val model = StatModel(kind, co[0], co[1], co[2], null, co[3], if (size > 4) co[4] else 0.0)
        val ssTot = y.sumOf { (it - my) * (it - my) }
        val ssRes = x.indices.sumOf { val e = y[it] - (model.predictY(x[it]) ?: 0.0); e * e }
        val r2 = if (ssTot <= 0.0) 1.0 else (1.0 - ssRes / ssTot).coerceIn(0.0, 1.0)
        return StatModel(kind, co[0], co[1], co[2], Math.sqrt(r2), co[3], if (size > 4) co[4] else 0.0)
    }

    /** Why [fit] gave nothing: a short message for the screen. */
    fun fitProblem(kind: Int, x: List<Double>, y: List<Double>): String = when {
        x.size < 2 -> "Enter at least two pairs"
        kind == QUADRATIC && x.size < 3 -> "Enter at least three pairs"
        kind == CUBIC && x.size < 4 -> "Enter at least four pairs"
        kind == QUARTIC && x.size < 5 -> "Enter at least five pairs"
        kind == LOGISTIC && x.size < 4 -> "Enter at least four pairs (and some y above zero)"
        kind == SINE && x.size < 5 -> "Enter at least five pairs"
        ((kind == EXPONENTIAL || kind == AB_EXP) && y.any { it <= 0.0 }) -> "This curve needs every y above zero"
        (kind == POWER && (x.any { it <= 0.0 } || y.any { it <= 0.0 })) -> "This curve needs every x and y above zero"
        (kind == INVERSE && x.any { it == 0.0 }) -> "This curve needs every x different from zero"
        (kind == LOG && x.any { it <= 0.0 }) -> "This curve needs every x above zero"
        else -> "The points do not give a single curve (x does not vary)"
    }

    /** The formula of a fitted curve as text, for example "y = 1.5 + 2x". */
    fun formula(m: StatModel): String {
        fun signed(v: Double, body: String): String {
            val t = show(Math.abs(v))
            val coef = if (t == "1" && body.isNotEmpty()) body else t + body
            return (if (v < 0) " − " else " + ") + coef
        }
        return when (m.kind) {
            LINEAR -> "y = " + show(m.a) + signed(m.b, "x")
            QUADRATIC -> "y = " + show(m.a) + signed(m.b, "x") + signed(m.c, "x²")
            CUBIC -> "y = " + show(m.a) + signed(m.b, "x") + signed(m.c, "x²") + signed(m.d, "x³")
            QUARTIC -> "y = " + show(m.a) + signed(m.b, "x") + signed(m.c, "x²") + signed(m.d, "x³") + signed(m.e, "x⁴")
            EXPONENTIAL -> "y = " + show(m.a) + "·e^(" + show(m.b) + "x)"
            POWER -> "y = " + show(m.a) + "·x^" + show(m.b)
            AB_EXP -> "y = " + show(m.a) + "·" + show(m.b) + "^x"
            INVERSE -> "y = " + show(m.a) + signed(m.b, "/x")
            LOGISTIC -> "y = " + show(m.c) + " / (1 + " + show(m.a) + "·e^(−" + show(m.b) + "x))"
            SINE -> "y = " + show(m.a) + "·sin(" + show(m.b) + "x" + signed(m.c, "") + ")" + signed(m.d, "")
            else -> "y = " + show(m.a) + signed(m.b, "·ln x")
        }
    }

    /**
     * The fitted curve written as a calculator expression of X, so that the Graph tool can draw it.
     * [angle] is the angle unit of the calculator (0 degrees, 1 radians, 2 gradians); the sine curve is fitted in radians.
     */
    fun graphExpression(m: StatModel, angle: Int): String {
        fun n(v: Double): String {
            val text = java.math.BigDecimal(v).round(java.math.MathContext(12)).stripTrailingZeros().abs().toPlainString()
            return if (v < 0) "(−$text)" else text
        }
        fun plus(v: Double, body: String): String =
            (if (v < 0) "−" else "+") + n(Math.abs(v)) + (if (body.isEmpty()) "" else "×$body")
        return when (m.kind) {
            LINEAR -> n(m.a) + plus(m.b, "X")
            QUADRATIC -> n(m.a) + plus(m.b, "X") + plus(m.c, "X^2")
            CUBIC -> n(m.a) + plus(m.b, "X") + plus(m.c, "X^2") + plus(m.d, "X^3")
            QUARTIC -> n(m.a) + plus(m.b, "X") + plus(m.c, "X^2") + plus(m.d, "X^3") + plus(m.e, "X^4")
            EXPONENTIAL -> n(m.a) + "×e^(" + n(m.b) + "×X)"
            POWER -> n(m.a) + "×X^(" + n(m.b) + ")"
            AB_EXP -> n(m.a) + "×" + n(m.b) + "^X"
            INVERSE -> n(m.a) + plus(m.b, "(1÷X)")
            LOGISTIC -> n(m.c) + "÷(1+" + n(m.a) + "×e^(" + n(-m.b) + "×X))"
            SINE -> {
                val turn = when (angle) { 0 -> "×(180÷π)"; 2 -> "×(200÷π)"; else -> "" }
                n(m.a) + "×sin((" + n(m.b) + "×X" + plus(m.c, "") + ")" + turn + ")" + plus(m.d, "")
            }
            else -> n(m.a) + plus(m.b, "ln(X)")
        }
    }

    /** Statistics of the points plus the coefficients of the fitted curve. */
    fun regression(kind: Int, x: List<Double>, y: List<Double>): StatResult {
        val model = fit(kind, x, y) ?: return StatResult(emptyList(), fitProblem(kind, x, y))
        val n = x.size.toDouble()
        val sx = x.sum(); val sy = y.sum()
        val mx = sx / n; val my = sy / n
        val ssx = x.sumOf { (it - mx) * (it - mx) }
        val ssy = y.sumOf { (it - my) * (it - my) }
        val rows = ArrayList<EqRow>()
        rows.add(row("a", model.a))
        rows.add(row("b", model.b))
        if (kind >= QUADRATIC && kind != EXPONENTIAL && kind != POWER && kind != LOG && kind != AB_EXP && kind != INVERSE) rows.add(row("c", model.c))
        if (kind == CUBIC || kind == QUARTIC || kind == SINE) rows.add(row("d", model.d))
        if (kind == QUARTIC) rows.add(row("e", model.e))
        val r = model.r
        if (r != null) {
            rows.add(row("r", r))
            rows.add(row("r²", r * r))
        }
        rows.add(row("n", n))
        rows.add(row("Mean x", mx))
        rows.add(row("Mean y", my))
        rows.add(row("σx", Math.sqrt(ssx / n)))
        rows.add(row("σy", Math.sqrt(ssy / n)))
        if (n > 1.0) {
            rows.add(row("sx", Math.sqrt(ssx / (n - 1.0))))
            rows.add(row("sy", Math.sqrt(ssy / (n - 1.0))))
        }
        rows.add(row("Σx", sx))
        rows.add(row("Σy", sy))
        rows.add(row("Σxy", x.indices.sumOf { x[it] * y[it] }))
        rows.add(row("Σx²", x.sumOf { it * it }))
        rows.add(row("Σy²", y.sumOf { it * it }))
        return StatResult(rows, formula(model))
    }

    /** The estimates for a typed x (y estimate) and a typed y (x estimates); a missing input gives no rows. */
    fun predict(model: StatModel, x: Double?, y: Double?): List<EqRow> {
        val rows = ArrayList<EqRow>()
        if (x != null) {
            val v = model.predictY(x)
            rows.add(if (v != null) row("ŷ", v) else EqRow("ŷ", "—", null))
        }
        if (y != null) {
            val list = model.predictX(y)
            if (list.isEmpty()) rows.add(EqRow("x̂", "—", null))
            else if (list.size == 1) rows.add(row("x̂", list[0]))
            else list.forEachIndexed { i, v -> rows.add(row("x̂" + "₁₂"[i], v)) }
        }
        return rows
    }
}
