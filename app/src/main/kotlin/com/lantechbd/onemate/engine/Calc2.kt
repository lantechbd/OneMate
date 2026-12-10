package com.lantechbd.onemate.engine

import java.math.BigDecimal

/** Numeric helpers for the Calculus extras and the Recursion tool. */
object Calc2 {
    /** Solves y' = f(x, y) with the classic Runge-Kutta step; returns y at [xEnd]. */
    fun rungeKutta(f: (Double, Double) -> Double, x0: Double, y0: Double, xEnd: Double, steps: Int = 2000): Double {
        val h = (xEnd - x0) / steps
        var x = x0
        var y = y0
        repeat(steps) {
            val k1 = f(x, y)
            val k2 = f(x + h / 2, y + h * k1 / 2)
            val k3 = f(x + h / 2, y + h * k2 / 2)
            val k4 = f(x + h, y + h * k3)
            y += h * (k1 + 2 * k2 + 2 * k3 + k4) / 6
            x += h
        }
        return y
    }

    /** The first [count] terms of a sequence: a(n) = f(n, previous term), starting at index [start] with value [first]. */
    fun sequence(f: (Double, Double) -> Double, start: Int, first: Double, count: Int): List<Double> {
        val out = ArrayList<Double>()
        var prev = first
        out.add(prev)
        for (k in 1 until count) { prev = f((start + k).toDouble(), prev); out.add(prev) }
        return out
    }

    /** Eigenvalues and an eigenvector for each real eigenvalue of a 2×2 matrix (v = a b c d). */
    fun eigen2(v: List<BigDecimal>): EqResult {
        val a = v[0].toDouble(); val b = v[1].toDouble(); val c = v[2].toDouble(); val d = v[3].toDouble()
        val tr = a + d; val det = a * d - b * c
        val disc = tr * tr / 4 - det
        if (disc < 0) {
            val im = Math.sqrt(-disc)
            return EqResult(listOf(ToolFmt.note("λ1", ToolFmt.text(ToolFmt.fromDouble(tr / 2)) + " + " + ToolFmt.text(ToolFmt.fromDouble(im)) + "i"), ToolFmt.note("λ2", ToolFmt.text(ToolFmt.fromDouble(tr / 2)) + " − " + ToolFmt.text(ToolFmt.fromDouble(im)) + "i")), "Complex eigenvalues")
        }
        val rows = ArrayList<EqRow>()
        val ls = listOf(tr / 2 + Math.sqrt(disc), tr / 2 - Math.sqrt(disc))
        for ((i, l) in ls.withIndex()) {
            rows.add(ToolFmt.row("λ${i + 1}", ToolFmt.fromDouble(ToolFmt.snap(l, Math.abs(tr) + Math.abs(det) + 1), 10)))
            val vec = if (b != 0.0) doubleArrayOf(b, l - a) else if (c != 0.0) doubleArrayOf(l - d, c) else if (i == 0 == (a >= d)) doubleArrayOf(1.0, 0.0) else doubleArrayOf(0.0, 1.0)
            val len = Math.hypot(vec[0], vec[1])
            rows.add(ToolFmt.note("v${i + 1}", "(" + ToolFmt.text(ToolFmt.fromDouble(vec[0] / len, 8)) + ", " + ToolFmt.text(ToolFmt.fromDouble(vec[1] / len, 8)) + ")"))
        }
        return EqResult(rows, null)
    }
}
