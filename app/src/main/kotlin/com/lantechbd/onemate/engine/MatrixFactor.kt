package com.lantechbd.onemate.engine

import java.math.BigDecimal

/** LU (with row swaps, PA = LU) and QR (Gram-Schmidt) splitting of a matrix. */
object MatrixFactor {
    private fun fail(note: String) = MxAnswer(null, emptyList(), note)

    private fun toMx(a: Array<DoubleArray>, rows: Int, cols: Int): Mx {
        val m = Mx.zero(rows, cols)
        for (r in 0 until rows) for (c in 0 until cols) m.a[r][c] = ToolFmt.fromDouble(ToolFmt.snap(a[r][c], 1.0), 15).let { BigDecimal(it.toPlainString()) }
        return m
    }

    private fun doubles(x: Mx) = Array(x.rows) { r -> DoubleArray(x.cols) { c -> x.a[r][c].toDouble() } }

    /** Returns L (wantL) or U of PA = LU for a square matrix. */
    fun lu(x: Mx, wantL: Boolean): MxAnswer {
        if (x.rows != x.cols) return fail("Square matrix needed")
        val n = x.rows
        val u = doubles(x)
        val l = Array(n) { DoubleArray(n) }
        val perm = IntArray(n) { it }
        var swaps = 0
        for (k in 0 until n) {
            var p = k
            for (r in k + 1 until n) if (Math.abs(u[r][k]) > Math.abs(u[p][k])) p = r
            if (Math.abs(u[p][k]) < 1e-12) return fail("Singular matrix (no inverse)")
            if (p != k) {
                val t = u[k]; u[k] = u[p]; u[p] = t
                val t2 = l[k]; l[k] = l[p]; l[p] = t2
                val t3 = perm[k]; perm[k] = perm[p]; perm[p] = t3
                swaps++
            }
            for (r in k + 1 until n) {
                val f = u[r][k] / u[k][k]
                l[r][k] = f
                for (c in k until n) u[r][c] -= f * u[k][c]
            }
        }
        for (i in 0 until n) l[i][i] = 1.0
        for (r in 0 until n) for (c in 0 until r) u[r][c] = 0.0
        val note = if (swaps > 0) "PA = LU with the rows of A taken in the order " + perm.joinToString(" ") { (it + 1).toString() } else null
        return MxAnswer(toMx(if (wantL) l else u, n, n), emptyList(), note)
    }

    /** Returns Q (wantQ) or R of A = QR; A needs at least as many rows as columns and independent columns. */
    fun qr(x: Mx, wantQ: Boolean): MxAnswer {
        val m = x.rows; val n = x.cols
        if (m < n) return fail("Sizes do not match")
        val a = doubles(x)
        val q = Array(m) { DoubleArray(n) }
        val r = Array(n) { DoubleArray(n) }
        for (j in 0 until n) {
            val v = DoubleArray(m) { a[it][j] }
            for (i in 0 until j) {
                var dot = 0.0
                for (k in 0 until m) dot += q[k][i] * v[k]
                r[i][j] = dot
                for (k in 0 until m) v[k] -= dot * q[k][i]
            }
            val len = Math.sqrt(v.sumOf { it * it })
            if (len < 1e-12) return fail("The columns must be independent")
            r[j][j] = len
            for (k in 0 until m) q[k][j] = v[k] / len
        }
        return if (wantQ) MxAnswer(toMx(q, m, n), emptyList(), null) else MxAnswer(toMx(r, n, n), emptyList(), null)
    }
}
