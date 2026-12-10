package com.lantechbd.onemate.engine

/** Eigenvalues of bigger matrices (characteristic polynomial by Faddeev-LeVerrier) and unit eigenvectors of real eigenvalues. */
object MatrixEigen {
    private fun toDoubles(x: Mx): Array<DoubleArray> = Array(x.rows) { r -> DoubleArray(x.cols) { c -> x.a[r][c].toDouble() } }

    /** Coefficients of the characteristic polynomial, highest power first (1, c(n-1), ..., c0). */
    private fun charPoly(a: Array<DoubleArray>): List<Double> {
        val n = a.size
        var m = Array(n) { DoubleArray(n) }
        val coef = DoubleArray(n + 1)
        coef[n] = 1.0
        for (k in 1..n) {
            // M_k = A·M_(k-1) + c(n-k+1)·I
            val next = Array(n) { i -> DoubleArray(n) { j -> var sum = 0.0; for (t in 0 until n) sum += a[i][t] * m[t][j]; sum } }
            for (i in 0 until n) next[i][i] += coef[n - k + 1]
            m = next
            var trace = 0.0
            for (i in 0 until n) for (t in 0 until n) trace += a[i][t] * m[t][i]
            coef[n - k] = -trace / k
        }
        return coef.reversed()
    }

    /** Roots of the characteristic polynomial of a matrix of size 4 or more, as an equation answer. */
    fun valuesOfLarge(x: Mx): EqResult {
        val high = charPoly(toDoubles(x)).map { java.math.BigDecimal(it) }
        return Polynomial.solve(high)
    }

    /** A unit vector of the null space of (A − λI), or null when there is none or more than one dimension. */
    private fun nullVector(a: Array<DoubleArray>, lambda: Double): DoubleArray? {
        val n = a.size
        val m = Array(n) { i -> DoubleArray(n) { j -> a[i][j] - (if (i == j) lambda else 0.0) } }
        val scale = m.maxOf { row -> row.maxOf { Math.abs(it) } }.coerceAtLeast(1e-12)
        val pivotCol = IntArray(n) { -1 }
        var row = 0
        for (col in 0 until n) {
            if (row >= n) break
            var best = row
            for (r in row until n) if (Math.abs(m[r][col]) > Math.abs(m[best][col])) best = r
            if (Math.abs(m[best][col]) < 1e-7 * scale) continue
            val tmp = m[row]; m[row] = m[best]; m[best] = tmp
            val pv = m[row][col]
            for (k in 0 until n) m[row][k] /= pv
            for (r in 0 until n) if (r != row) { val f = m[r][col]; if (f != 0.0) for (k in 0 until n) m[r][k] -= f * m[row][k] }
            pivotCol[row] = col
            row++
        }
        val free = (0 until n).filter { c -> (0 until row).none { pivotCol[it] == c } }
        if (free.size != 1) return null
        val f = free[0]
        val v = DoubleArray(n)
        v[f] = 1.0
        for (r in 0 until row) v[pivotCol[r]] = -m[r][f]
        val len = Math.sqrt(v.sumOf { it * it })
        var out = DoubleArray(n) { v[it] / len }
        val firstBig = out.firstOrNull { Math.abs(it) > 1e-9 } ?: return null
        if (firstBig < 0) out = DoubleArray(n) { -out[it] }
        return out
    }

    /** Rows "v1", "v2" ... with the unit eigenvector of each real eigenvalue that has a single direction. */
    fun vectors(x: Mx): List<EqRow> {
        if (x.rows != x.cols || x.rows < 2) return emptyList()
        val a = toDoubles(x)
        val real = Polynomial.roots(charPoly(a).reversed()).first
        val rows = ArrayList<EqRow>()
        var k = 1
        for (lambda in real) {
            val v = nullVector(a, lambda) ?: continue
            rows.add(ToolFmt.note("v" + k, "(" + v.joinToString(", ") { ToolFmt.text(ToolFmt.fromDouble(ToolFmt.snap(it, 1.0), 6)) } + ")  λ=" + ToolFmt.text(ToolFmt.fromDouble(lambda, 6))))
            k++
        }
        return rows
    }
}
