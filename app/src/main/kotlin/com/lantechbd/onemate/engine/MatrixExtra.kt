package com.lantechbd.onemate.engine

import java.math.BigDecimal

/** Singular values, norms, condition number and the solution of A·x = b. */
object MatrixExtra {
    private fun fail(note: String) = MxAnswer(null, emptyList(), note)
    private fun d(x: Mx) = Array(x.rows) { r -> DoubleArray(x.cols) { c -> x.a[r][c].toDouble() } }
    private fun row(label: String, v: Double) = ToolFmt.row(label, ToolFmt.fromDouble(ToolFmt.snap(v, 1.0), 10))

    /** Singular values, biggest first (square roots of the eigenvalues of AᵀA, found with the Jacobi method). */
    fun singularValues(x: Mx): DoubleArray {
        val a = d(x)
        val n = x.cols
        val s = Array(n) { i -> DoubleArray(n) { j -> var t = 0.0; for (k in 0 until x.rows) t += a[k][i] * a[k][j]; t } }
        repeat(100) {
            var off = 0.0
            for (i in 0 until n) for (j in i + 1 until n) off += s[i][j] * s[i][j]
            if (off < 1e-26) return@repeat
            for (p in 0 until n) for (q in p + 1 until n) {
                if (Math.abs(s[p][q]) < 1e-300) continue
                val theta = (s[q][q] - s[p][p]) / (2 * s[p][q])
                val t = Math.signum(theta).let { if (it == 0.0) 1.0 else it } / (Math.abs(theta) + Math.sqrt(theta * theta + 1))
                val c = 1 / Math.sqrt(t * t + 1); val sn = t * c
                for (k in 0 until n) { val kp = s[k][p]; val kq = s[k][q]; s[k][p] = c * kp - sn * kq; s[k][q] = sn * kp + c * kq }
                for (k in 0 until n) { val pk = s[p][k]; val qk = s[q][k]; s[p][k] = c * pk - sn * qk; s[q][k] = sn * pk + c * qk }
            }
        }
        return DoubleArray(n) { Math.sqrt(Math.max(0.0, s[it][it])) }.sortedArray().reversedArray()
    }

    fun svd(x: Mx): MxAnswer {
        val sv = singularValues(x)
        return MxAnswer(null, sv.mapIndexed { i, v -> row("σ" + (i + 1), v) }, null)
    }

    fun norms(x: Mx): MxAnswer {
        val a = d(x)
        val one = (0 until x.cols).maxOf { c -> (0 until x.rows).sumOf { r -> Math.abs(a[r][c]) } }
        val inf = (0 until x.rows).maxOf { r -> a[r].sumOf { Math.abs(it) } }
        val fro = Math.sqrt(a.sumOf { r -> r.sumOf { it * it } })
        return MxAnswer(null, listOf(row("‖X‖₁", one), row("‖X‖∞", inf), row("‖X‖F", fro), row("‖X‖₂", singularValues(x)[0]),
            row("‖X‖max", a.maxOf { r -> r.maxOf { Math.abs(it) } }),
            row("entry p=3", Math.pow(a.sumOf { r -> r.sumOf { Math.pow(Math.abs(it), 3.0) } }, 1.0 / 3.0)),
            row("entry p=4", Math.pow(a.sumOf { r -> r.sumOf { Math.pow(Math.abs(it), 4.0) } }, 0.25))), null)
    }

    fun condition(x: Mx): MxAnswer {
        if (x.rows != x.cols) return fail("Square matrix needed")
        val sv = singularValues(x)
        val small = sv.last()
        if (small < 1e-12 * Math.max(1.0, sv[0])) return fail("Singular matrix: the condition number is infinite")
        return MxAnswer(null, listOf(row("cond₂", sv[0] / small), row("σ max", sv[0]), row("σ min", small)), null)
    }

    /** Solves X·v = b where b is the first column of [y]. */
    fun solve(x: Mx, y: Mx): MxAnswer {
        if (x.rows != x.cols) return fail("Square matrix needed")
        if (y.rows != x.rows) return fail("Y needs as many rows as X")
        val n = x.rows
        val m = Array(n) { r -> DoubleArray(n + 1) { c -> if (c < n) x.a[r][c].toDouble() else y.a[r][0].toDouble() } }
        for (k in 0 until n) {
            var p = k
            for (r in k + 1 until n) if (Math.abs(m[r][k]) > Math.abs(m[p][k])) p = r
            if (Math.abs(m[p][k]) < 1e-12) return fail("Singular matrix: no single solution")
            val t = m[k]; m[k] = m[p]; m[p] = t
            for (r in k + 1 until n) { val f = m[r][k] / m[k][k]; for (c in k..n) m[r][c] -= f * m[k][c] }
        }
        val v = DoubleArray(n)
        for (k in n - 1 downTo 0) { var s = m[k][n]; for (c in k + 1 until n) s -= m[k][c] * v[c]; v[k] = s / m[k][k] }
        return MxAnswer(null, v.mapIndexed { i, q -> row("x" + (i + 1), q) }, null)
    }

    /** Jacobi eigen-decomposition of AᵀA: the singular values and the matrix V (columns), biggest value first. */
    private fun jacobiV(x: Mx): Pair<DoubleArray, Array<DoubleArray>> {
        val a = d(x)
        val n = x.cols
        val s = Array(n) { i -> DoubleArray(n) { j -> var t = 0.0; for (k in 0 until x.rows) t += a[k][i] * a[k][j]; t } }
        val v = Array(n) { i -> DoubleArray(n) { j -> if (i == j) 1.0 else 0.0 } }
        repeat(100) {
            var off = 0.0
            for (i in 0 until n) for (j in i + 1 until n) off += s[i][j] * s[i][j]
            if (off < 1e-26) return@repeat
            for (p in 0 until n) for (q in p + 1 until n) {
                if (Math.abs(s[p][q]) < 1e-300) continue
                val theta = (s[q][q] - s[p][p]) / (2 * s[p][q])
                val t = (if (theta >= 0) 1.0 else -1.0) / (Math.abs(theta) + Math.sqrt(theta * theta + 1))
                val c = 1 / Math.sqrt(t * t + 1); val sn = t * c
                for (k in 0 until n) { val kp = s[k][p]; val kq = s[k][q]; s[k][p] = c * kp - sn * kq; s[k][q] = sn * kp + c * kq }
                for (k in 0 until n) { val pk = s[p][k]; val qk = s[q][k]; s[p][k] = c * pk - sn * qk; s[q][k] = sn * pk + c * qk }
                for (k in 0 until n) { val kp = v[k][p]; val kq = v[k][q]; v[k][p] = c * kp - sn * kq; v[k][q] = sn * kp + c * kq }
            }
        }
        val order = (0 until n).sortedByDescending { s[it][it] }
        val sig = DoubleArray(n) { Math.sqrt(Math.max(0.0, s[order[it]][order[it]])) }
        val vs = Array(n) { r -> DoubleArray(n) { c -> v[r][order[c]] } }
        return sig to vs
    }

    private fun toMx(a: Array<DoubleArray>, rows: Int, cols: Int): Mx {
        val m = Mx.zero(rows, cols)
        for (r in 0 until rows) for (c in 0 until cols) m.a[r][c] = BigDecimal(ToolFmt.fromDouble(ToolFmt.snap(a[r][c], 1.0), 15).toPlainString())
        return m
    }

    /** V (wantU = false) or U (wantU = true) of A = U·Σ·Vᵀ; the columns of U belonging to a zero singular value are left zero. */
    fun svdFactor(x: Mx, wantU: Boolean): MxAnswer {
        val (sig, v) = jacobiV(x)
        val n = x.cols
        if (!wantU) return MxAnswer(toMx(v, n, n), emptyList(), null)
        val a = d(x)
        val u = Array(x.rows) { DoubleArray(n) }
        for (c in 0 until n) {
            if (sig[c] < 1e-12 * Math.max(1.0, sig[0])) continue
            for (r in 0 until x.rows) { var t = 0.0; for (k in 0 until n) t += a[r][k] * v[k][c]; u[r][c] = t / sig[c] }
        }
        return MxAnswer(toMx(u, x.rows, n), emptyList(), null)
    }
}
