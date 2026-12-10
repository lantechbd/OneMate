package com.lantechbd.onemate.engine

import java.math.BigDecimal

/** Solves polynomial inequalities (degree 2, 3 and 4) such as ax² + bx + c > 0 for the Inequality tool. */
object Inequality {
    /** The comparison signs, in the order that [solve] expects. */
    val SIGNS = listOf(">", "<", "≥", "≤")

    private fun value(coef: DoubleArray, x: Double): Double {
        var r = 0.0
        for (c in coef) r = r * x + c
        return r
    }

    /** Real roots of a polynomial (highest power first), found between the roots of its derivative. */
    fun realRoots(coef0: DoubleArray): List<Double> {
        // Leading zeros lower the degree
        var start = 0
        while (start < coef0.size - 1 && coef0[start] == 0.0) start++
        val coef = coef0.copyOfRange(start, coef0.size)
        val degree = coef.size - 1
        if (degree < 1) return emptyList()
        if (degree == 1) return listOf(-coef[1] / coef[0])
        val derivative = DoubleArray(degree) { coef[it] * (degree - it) }
        val critical = realRoots(derivative)
        var bound = 1.0
        for (i in 1..degree) bound = Math.max(bound, 1.0 + Math.abs(coef[i] / coef[0]))
        val points = ArrayList<Double>()
        points.add(-bound)
        points.addAll(critical)
        points.add(bound)
        val scale = coef.maxOf { Math.abs(it) }
        val roots = ArrayList<Double>()
        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            val fa = value(coef, a)
            val fb = value(coef, b)
            if (fa == 0.0) roots.add(a)
            else if ((fa < 0) != (fb < 0) && fb != 0.0) {
                var lo = a
                var hi = b
                var flo = fa
                for (k in 0 until 200) {
                    val mid = (lo + hi) / 2.0
                    val fm = value(coef, mid)
                    if (fm == 0.0) { lo = mid; hi = mid; break }
                    if ((fm < 0) == (flo < 0)) { lo = mid; flo = fm } else hi = mid
                }
                roots.add((lo + hi) / 2.0)
            }
        }
        if (value(coef, points.last()) == 0.0) roots.add(points.last())
        // A double root touches zero at a point where the slope is zero
        for (c in critical) {
            if (Math.abs(value(coef, c)) <= 1e-9 * scale * Math.max(1.0, Math.abs(c) * Math.abs(c))) roots.add(c)
        }
        roots.sort()
        val distinct = ArrayList<Double>()
        for (r in roots) if (distinct.isEmpty() || Math.abs(r - distinct.last()) > 1e-9 * Math.max(1.0, Math.abs(r))) distinct.add(r)
        return distinct
    }

    private fun show(x: Double): String {
        val t = if (Math.abs(x) < 1e-12) 0.0 else x
        return ToolFmt.text(ToolFmt.fromDouble(t, 10))
    }

    /**
     * [sign] is an index of [SIGNS]; [v] holds the coefficients from the highest power down
     * (three numbers for degree 2, four for degree 3, five for degree 4).
     */
    fun solve(sign: Int, v: List<BigDecimal>): EqResult {
        val coef = DoubleArray(v.size) { v[it].toDouble() }
        val strict = sign < 2
        val positive = sign == 0 || sign == 2
        if (coef.all { it == 0.0 }) {
            return EqResult(listOf(ToolFmt.note("x", if (strict) "No solution" else "All real numbers")), null)
        }
        val roots = realRoots(coef)
        val n = roots.size
        // The sign of the polynomial on each stretch between the roots, tested at one point of the stretch
        val tests = ArrayList<Double>()
        tests.add(if (n == 0) 0.0 else roots[0] - 1.0)
        for (i in 0 until n - 1) tests.add((roots[i] + roots[i + 1]) / 2.0)
        if (n > 0) tests.add(roots[n - 1] + 1.0)
        val okStretch = tests.map { val s = value(coef, it); if (positive) s > 0 else s < 0 }

        // Stretch k is element 2k, root k is element 2k+1; with ≥ or ≤ every root belongs to the answer
        val included = BooleanArray(2 * n + 1) { idx -> if (idx % 2 == 0) okStretch[idx / 2] else !strict }
        val runs = ArrayList<String>()
        var idx = 0
        while (idx < included.size) {
            if (!included[idx]) { idx++; continue }
            var end = idx
            while (end + 1 < included.size && included[end + 1]) end++
            runs.add(runText(roots, idx, end))
            idx = end + 1
        }
        val rows = ArrayList<EqRow>()
        rows.add(ToolFmt.note("x", if (runs.isEmpty()) "No solution" else runs.joinToString(" or ")))
        roots.forEachIndexed { k, r ->
            rows.add(ToolFmt.row("x" + "₁₂₃".getOrElse(k) { '·' }, ToolFmt.fromDouble(if (Math.abs(r) < 1e-12) 0.0 else r)))
        }
        return EqResult(rows, null)
    }

    /** One interval of the answer: the elements [first]..[last] of the line (even = stretch, odd = root). */
    private fun runText(roots: List<Double>, first: Int, last: Int): String {
        val n = roots.size
        val from: Double?
        val fromIn: Boolean
        if (first % 2 == 0) {
            from = if (first / 2 == 0) null else roots[first / 2 - 1]
            fromIn = false
        } else {
            from = roots[first / 2]
            fromIn = true
        }
        val to: Double?
        val toIn: Boolean
        if (last % 2 == 0) {
            to = if (last / 2 == n) null else roots[last / 2]
            toIn = false
        } else {
            to = roots[last / 2]
            toIn = true
        }
        return when {
            from == null && to == null -> "All real numbers"
            from == null && to != null -> "x " + (if (toIn) "≤ " else "< ") + show(to)
            from != null && to == null -> "x " + (if (fromIn) "≥ " else "> ") + show(from)
            from != null && to != null && from == to -> "x = " + show(from)
            else -> show(from!!) + (if (fromIn) " ≤ " else " < ") + "x" + (if (toIn) " ≤ " else " < ") + show(to!!)
        }
    }
}
