package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.MathContext

/** One line of an answer: the name ("x₁"), the text to show and, for a real number, the value to reuse. */
data class EqRow(val label: String, val text: String, val numeric: String?)

/** The answer of an equation: its lines and a short note (discriminant, kind of roots, or a problem). */
data class EqResult(val rows: List<EqRow>, val note: String?)

/**
 * Solves polynomial equations (degree 2 and 3) and linear systems (2 and 3 unknowns) for the Equation tool.
 * Kinds: 0 = ax²+bx+c, 1 = ax³+bx²+cx+d, 2 = two unknowns (a b c per row), 3 = three unknowns (a b c d per row), 4 = four unknowns (a b c d e per row).
 */
object EquationSolver {
    private val MC12 = MathContext(12)
    private val MC30 = MathContext(30)
    private const val MINUS = '−'

    /** How many numbers the kind needs. */
    fun fieldCount(kind: Int): Int = when (kind) { 0 -> 3; 1 -> 4; 2 -> 6; 3 -> 12; else -> 20 }

    fun solve(kind: Int, v: List<BigDecimal>): EqResult = try {
        when (kind) {
            0 -> quadratic(v[0], v[1], v[2])
            1 -> cubic(v[0], v[1], v[2], v[3])
            2 -> linear2(v)
            3 -> linear3(v)
            else -> linear4(v)
        }
    } catch (e: ArithmeticException) {
        EqResult(emptyList(), "Math error")
    }

    // ---- Formatting ----

    private fun show(bd: BigDecimal): String = NumberFormat.format(bd, true).replace('-', MINUS)

    private fun cleanDouble(d: Double): BigDecimal {
        if (d.isNaN() || d.isInfinite() || Math.abs(d) < 1e-12) return BigDecimal.ZERO
        return BigDecimal(d).round(MC12).stripTrailingZeros()
    }

    private fun realRow(label: String, bd: BigDecimal): EqRow {
        val clean = if (bd.signum() == 0) BigDecimal.ZERO else bd.round(MC12).stripTrailingZeros()
        return EqRow(label, show(clean), clean.toExpressionText())
    }

    private fun realRow(label: String, d: Double) = realRow(label, cleanDouble(d))

    /** A complex number "re + im i" (the real part is left out when it is zero, a lone 1 before i too). */
    private fun complexRow(label: String, re: Double, im: Double): EqRow {
        val r = cleanDouble(re)
        val i = cleanDouble(Math.abs(im))
        val imText = (if (i.compareTo(BigDecimal.ONE) == 0) "" else show(i)) + "i"
        val sign = if (im < 0) "$MINUS " else "+ "
        val text = if (r.signum() == 0) (if (im < 0) "$MINUS$imText" else imText) else show(r) + " " + sign + imText
        return EqRow(label, text, null)
    }

    // ---- Degree two and three ----

    private fun quadratic(a: BigDecimal, b: BigDecimal, c: BigDecimal): EqResult {
        if (a.signum() == 0) {
            if (b.signum() == 0) return EqResult(emptyList(), "Not an equation (a = 0 and b = 0)")
            return EqResult(listOf(realRow("x", c.negate().divide(b, MC30))), "a = 0: a linear equation")
        }
        val disc = b.multiply(b).subtract(BigDecimal(4).multiply(a).multiply(c))
        val note = "Δ = " + show(disc)
        if (disc.signum() < 0) {
            val re = -b.toDouble() / (2.0 * a.toDouble())
            val im = Math.sqrt(-disc.toDouble()) / (2.0 * Math.abs(a.toDouble()))
            return EqResult(listOf(complexRow("x₁", re, im), complexRow("x₂", re, -im)), "$note  ·  complex roots")
        }
        if (disc.signum() == 0) {
            return EqResult(listOf(realRow("x", b.negate().divide(a.multiply(BigDecimal(2)), MC30))), "$note  ·  one repeated root")
        }
        val s = Math.sqrt(disc.toDouble())
        val bd = b.toDouble()
        // Stable form: no cancellation when b is large
        val q = -0.5 * (bd + (if (bd < 0) -s else s))
        val x1 = q / a.toDouble()
        val x2 = if (q != 0.0) c.toDouble() / q else 0.0
        return EqResult(listOf(realRow("x₁", maxOf(x1, x2)), realRow("x₂", minOf(x1, x2))), "$note  ·  two real roots")
    }

    private fun cubic(a: BigDecimal, b: BigDecimal, c: BigDecimal, d: BigDecimal): EqResult {
        if (a.signum() == 0) return quadratic(b, c, d)
        val a1 = a.toDouble()
        val bb = b.toDouble() / a1
        val cc = c.toDouble() / a1
        val dd = d.toDouble() / a1
        // Depressed cubic t³ + p t + q = 0 with x = t - bb/3
        val p = cc - bb * bb / 3.0
        val q = 2.0 * bb * bb * bb / 27.0 - bb * cc / 3.0 + dd
        val shift = bb / 3.0
        val disc = q * q / 4.0 + p * p * p / 27.0
        val eps = 1e-12 * maxOf(1.0, q * q, Math.abs(p * p * p))
        val rows = ArrayList<EqRow>()
        val note: String
        if (disc > eps) {
            val root = Math.sqrt(disc)
            val u = Math.cbrt(-q / 2.0 + root)
            val w = Math.cbrt(-q / 2.0 - root)
            val t1 = u + w
            rows.add(realRow("x₁", t1 - shift))
            rows.add(complexRow("x₂", -t1 / 2.0 - shift, (u - w) * Math.sqrt(3.0) / 2.0))
            rows.add(complexRow("x₃", -t1 / 2.0 - shift, -(u - w) * Math.sqrt(3.0) / 2.0))
            note = "one real root and two complex roots"
        } else if (disc >= -eps) {
            if (Math.abs(p) < 1e-12 && Math.abs(q) < 1e-12) {
                rows.add(realRow("x", -shift))
                note = "one triple root"
            } else {
                val simple = 3.0 * q / p
                val double = -3.0 * q / (2.0 * p)
                rows.add(realRow("x₁", maxOf(simple, double) - shift))
                rows.add(realRow("x₂", minOf(simple, double) - shift))
                note = "a repeated root"
            }
        } else {
            val r = 2.0 * Math.sqrt(-p / 3.0)
            val arg = (3.0 * q / (2.0 * p)) * Math.sqrt(-3.0 / p)
            val phi = Math.acos(arg.coerceIn(-1.0, 1.0))
            val roots = (0..2).map { k -> r * Math.cos((phi - 2.0 * Math.PI * k) / 3.0) - shift }.sortedDescending()
            roots.forEachIndexed { i, t -> rows.add(realRow("x" + "₁₂₃"[i], t)) }
            note = "three real roots"
        }
        return EqResult(rows, note)
    }

    // ---- Linear systems ----

    private fun det2(a: BigDecimal, b: BigDecimal, c: BigDecimal, d: BigDecimal): BigDecimal =
        a.multiply(d).subtract(b.multiply(c))

    private fun det3(m: List<BigDecimal>): BigDecimal =
        m[0].multiply(det2(m[4], m[5], m[7], m[8]))
            .subtract(m[1].multiply(det2(m[3], m[5], m[6], m[8])))
            .add(m[2].multiply(det2(m[3], m[4], m[6], m[7])))

    private fun linear2(v: List<BigDecimal>): EqResult {
        val det = det2(v[0], v[1], v[3], v[4])
        if (det.signum() == 0) return EqResult(emptyList(), "No single answer (the determinant is 0)")
        val x = det2(v[2], v[1], v[5], v[4]).divide(det, MC30)
        val y = det2(v[0], v[2], v[3], v[5]).divide(det, MC30)
        return EqResult(listOf(realRow("x", x), realRow("y", y)), null)
    }

    private fun linear3(v: List<BigDecimal>): EqResult {
        // Rows are (a b c | d); the coefficient matrix is the first three numbers of each row
        val m = listOf(v[0], v[1], v[2], v[4], v[5], v[6], v[8], v[9], v[10])
        val d = listOf(v[3], v[7], v[11])
        val det = det3(m)
        if (det.signum() == 0) return EqResult(emptyList(), "No single answer (the determinant is 0)")
        fun replaced(col: Int): List<BigDecimal> = m.mapIndexed { i, x -> if (i % 3 == col) d[i / 3] else x }
        val names = listOf("x", "y", "z")
        val rows = (0..2).map { col -> realRow(names[col], det3(replaced(col)).divide(det, MC30)) }
        return EqResult(rows, null)
    }

    /** Four equations in four unknowns (rows of a b c d | e) by Gaussian elimination with partial pivoting. */
    private fun linear4(v: List<BigDecimal>): EqResult {
        val n = 4
        val m = Array(n) { r -> Array(n + 1) { c -> v[r * (n + 1) + c] } }
        for (col in 0 until n) {
            var best = col
            for (r in col + 1 until n) if (m[r][col].abs() > m[best][col].abs()) best = r
            if (m[best][col].signum() == 0) return EqResult(emptyList(), "No single answer (the determinant is 0)")
            val swap = m[col]; m[col] = m[best]; m[best] = swap
            for (r in col + 1 until n) {
                val f = m[r][col].divide(m[col][col], MC30)
                for (c in col..n) m[r][c] = m[r][c].subtract(f.multiply(m[col][c]), MC30)
            }
        }
        val x = Array(n) { BigDecimal.ZERO }
        for (r in n - 1 downTo 0) {
            var sum = m[r][n]
            for (c in r + 1 until n) sum = sum.subtract(m[r][c].multiply(x[c]), MC30)
            x[r] = sum.divide(m[r][r], MC30)
        }
        val names = listOf("x", "y", "z", "t")
        return EqResult((0 until n).map { realRow(names[it], x[it]) }, null)
    }
}
