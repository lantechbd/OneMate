package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.MathContext

/** A small matrix (up to 4×4) with exact-ish BigDecimal entries. A vector is a matrix with one row. */
class Mx(val rows: Int, val cols: Int, val a: Array<Array<BigDecimal>>) {
    companion object {
        fun zero(r: Int, c: Int): Mx = Mx(r, c, Array(r) { Array(c) { BigDecimal.ZERO } })

        fun identity(n: Int): Mx {
            val m = zero(n, n)
            for (i in 0 until n) m.a[i][i] = BigDecimal.ONE
            return m
        }

        /** A vector (one row) from a list of numbers. */
        fun vector(values: List<BigDecimal>): Mx = Mx(1, values.size, arrayOf(Array(values.size) { values[it] }))
    }

    fun copy(): Mx = Mx(rows, cols, Array(rows) { r -> Array(cols) { c -> a[r][c] } })
}

/** The answer of a matrix or vector operation: a matrix (or vector), some answer lines, and a note or a problem. */
class MxAnswer(val matrix: Mx?, val rows: List<EqRow>, val note: String?)

/** Operations of the Matrix tool. */
object MatrixOps {
    private val MC = MathContext(40)
    private val TINY = BigDecimal("1E-25")

    private fun fail(note: String) = MxAnswer(null, emptyList(), note)

    private fun scalar(label: String, x: BigDecimal) = MxAnswer(null, listOf(ToolFmt.row(label, x)), null)

    private fun scaleOf(m: Mx): BigDecimal {
        var s = BigDecimal.ONE
        for (r in m.a) for (x in r) if (x.abs() > s) s = x.abs()
        return s
    }

    private fun tiny(x: BigDecimal, scale: BigDecimal): Boolean = x.abs() < scale.multiply(TINY)

    /** Entries rounded to 12 digits; rounding noise next to zero becomes exactly zero. */
    fun tidy(m: Mx): Mx {
        val scale = scaleOf(m)
        val out = Mx.zero(m.rows, m.cols)
        for (r in 0 until m.rows) for (c in 0 until m.cols) {
            val x = m.a[r][c]
            out.a[r][c] = if (tiny(x, scale)) BigDecimal.ZERO else ToolFmt.clean(x)
        }
        return out
    }

    private fun done(m: Mx) = MxAnswer(tidy(m), emptyList(), null)

    private fun mulRaw(x: Mx, y: Mx): Mx {
        val out = Mx.zero(x.rows, y.cols)
        for (r in 0 until x.rows) for (c in 0 until y.cols) {
            var sum = BigDecimal.ZERO
            for (k in 0 until x.cols) sum = sum.add(x.a[r][k].multiply(y.a[k][c], MC), MC)
            out.a[r][c] = sum
        }
        return out
    }

    /** x + y (sign +1) or x − y (sign −1). */
    fun add(x: Mx, y: Mx, sign: Int): MxAnswer {
        if (x.rows != y.rows || x.cols != y.cols) return fail("Sizes do not match")
        val out = Mx.zero(x.rows, x.cols)
        for (r in 0 until x.rows) for (c in 0 until x.cols) {
            out.a[r][c] = if (sign >= 0) x.a[r][c].add(y.a[r][c], MC) else x.a[r][c].subtract(y.a[r][c], MC)
        }
        return done(out)
    }

    fun multiply(x: Mx, y: Mx): MxAnswer {
        if (x.cols != y.rows) return fail("Columns of the first must equal rows of the second")
        return done(mulRaw(x, y))
    }

    fun scale(k: BigDecimal, x: Mx): MxAnswer {
        val out = Mx.zero(x.rows, x.cols)
        for (r in 0 until x.rows) for (c in 0 until x.cols) out.a[r][c] = x.a[r][c].multiply(k, MC)
        return done(out)
    }

    fun transpose(x: Mx): MxAnswer {
        val out = Mx.zero(x.cols, x.rows)
        for (r in 0 until x.rows) for (c in 0 until x.cols) out.a[c][r] = x.a[r][c]
        return done(out)
    }

    private fun detOf(m: Mx): BigDecimal {
        val n = m.rows
        val w = Array(n) { r -> Array(n) { c -> m.a[r][c] } }
        val scale = scaleOf(m)
        var det = BigDecimal.ONE
        for (col in 0 until n) {
            var piv = col
            for (r in col + 1 until n) if (w[r][col].abs() > w[piv][col].abs()) piv = r
            if (tiny(w[piv][col], scale)) return BigDecimal.ZERO
            if (piv != col) {
                val t = w[piv]; w[piv] = w[col]; w[col] = t
                det = det.negate()
            }
            det = det.multiply(w[col][col], MC)
            for (r in col + 1 until n) {
                val f = w[r][col].divide(w[col][col], MC)
                for (c in col until n) w[r][c] = w[r][c].subtract(f.multiply(w[col][c], MC), MC)
            }
        }
        return det
    }

    fun determinant(x: Mx): MxAnswer {
        if (x.rows != x.cols) return fail("Square matrix needed")
        val scale = scaleOf(x)
        val d = detOf(x)
        return scalar("det", if (tiny(d, scale.pow(x.rows))) BigDecimal.ZERO else d)
    }

    private fun inverseOf(m: Mx): Mx? {
        val n = m.rows
        val w = Array(n) { r -> Array(2 * n) { c -> if (c < n) m.a[r][c] else if (c - n == r) BigDecimal.ONE else BigDecimal.ZERO } }
        val scale = scaleOf(m)
        for (col in 0 until n) {
            var piv = col
            for (r in col + 1 until n) if (w[r][col].abs() > w[piv][col].abs()) piv = r
            if (tiny(w[piv][col], scale)) return null
            val t = w[piv]; w[piv] = w[col]; w[col] = t
            val p = w[col][col]
            for (c in 0 until 2 * n) w[col][c] = w[col][c].divide(p, MC)
            for (r in 0 until n) {
                if (r == col) continue
                val f = w[r][col]
                if (f.signum() == 0) continue
                for (c in 0 until 2 * n) w[r][c] = w[r][c].subtract(f.multiply(w[col][c], MC), MC)
            }
        }
        val inv = Mx.zero(n, n)
        for (r in 0 until n) for (c in 0 until n) inv.a[r][c] = w[r][n + c]
        return inv
    }

    fun inverse(x: Mx): MxAnswer {
        if (x.rows != x.cols) return fail("Square matrix needed")
        val inv = inverseOf(x) ?: return fail("Singular matrix (no inverse)")
        return done(inv)
    }

    /** Reduced row echelon form and the rank. */
    private fun rrefOf(m: Mx): Pair<Mx, Int> {
        val w = Array(m.rows) { r -> Array(m.cols) { c -> m.a[r][c] } }
        val scale = scaleOf(m)
        var rank = 0
        for (col in 0 until m.cols) {
            if (rank >= m.rows) break
            var piv = rank
            for (r in rank + 1 until m.rows) if (w[r][col].abs() > w[piv][col].abs()) piv = r
            if (tiny(w[piv][col], scale)) continue
            val t = w[piv]; w[piv] = w[rank]; w[rank] = t
            val p = w[rank][col]
            for (c in 0 until m.cols) w[rank][c] = w[rank][c].divide(p, MC)
            for (r in 0 until m.rows) {
                if (r == rank) continue
                val f = w[r][col]
                if (f.signum() == 0) continue
                for (c in 0 until m.cols) w[r][c] = w[r][c].subtract(f.multiply(w[rank][c], MC), MC)
            }
            rank++
        }
        return Pair(Mx(m.rows, m.cols, w), rank)
    }

    fun rank(x: Mx): MxAnswer = scalar("rank", BigDecimal(rrefOf(x).second))

    fun rref(x: Mx): MxAnswer {
        val (m, rank) = rrefOf(x)
        return MxAnswer(tidy(m), listOf(ToolFmt.row("rank", BigDecimal(rank))), null)
    }

    fun trace(x: Mx): MxAnswer {
        if (x.rows != x.cols) return fail("Square matrix needed")
        var sum = BigDecimal.ZERO
        for (i in 0 until x.rows) sum = sum.add(x.a[i][i], MC)
        return scalar("trace", sum)
    }

    /** x to the power n (n from −20 to 20; a negative power uses the inverse). */
    fun power(x: Mx, n: Int): MxAnswer {
        if (x.rows != x.cols) return fail("Square matrix needed")
        if (n > 20 || n < -20) return fail("The power must be between −20 and 20")
        var base = x
        if (n < 0) base = inverseOf(x) ?: return fail("Singular matrix (no inverse)")
        var out = Mx.identity(x.rows)
        repeat(Math.abs(n)) { out = mulRaw(out, base) }
        return done(out)
    }

    /** Eigenvalues of a 2×2 or 3×3 matrix (real or complex), through the characteristic polynomial. */
    fun eigenvalues(x: Mx): MxAnswer {
        if (x.rows != x.cols) return fail("Square matrix needed")
        val a = x.a
        val result: EqResult = when (x.rows) {
            1 -> return scalar("λ", a[0][0])
            2 -> {
                val tr = a[0][0].add(a[1][1], MC)
                val det = detOf(x)
                EquationSolver.solve(0, listOf(BigDecimal.ONE, tr.negate(), det))
            }
            3 -> {
                val tr = a[0][0].add(a[1][1], MC).add(a[2][2], MC)
                fun minor(i: Int, j: Int): BigDecimal = a[i][i].multiply(a[j][j], MC).subtract(a[i][j].multiply(a[j][i], MC), MC)
                val c2 = minor(0, 1).add(minor(0, 2), MC).add(minor(1, 2), MC)
                val det = detOf(x)
                EquationSolver.solve(1, listOf(BigDecimal.ONE, tr.negate(), c2, det.negate()))
            }
            else -> MatrixEigen.valuesOfLarge(x)
        }
        val rows = result.rows.map { EqRow(it.label.replace('x', 'λ'), it.text, it.numeric) } + MatrixEigen.vectors(x)
        return MxAnswer(null, rows, null)
    }
}

/** Operations of the Vector tool (vectors of 2 to 4 numbers; the cross product needs 3, or 2 for its z part). */
object VectorOps {
    private val MC = MathContext(40)

    private fun fail(note: String) = MxAnswer(null, emptyList(), note)

    private fun scalar(label: String, d: BigDecimal) = MxAnswer(null, listOf(ToolFmt.row(label, d)), null)

    private fun vec(values: List<BigDecimal>) = MxAnswer(MatrixOps.tidy(Mx.vector(values)), emptyList(), null)

    private fun dotOf(a: List<BigDecimal>, b: List<BigDecimal>): BigDecimal {
        var s = BigDecimal.ZERO
        for (i in a.indices) s = s.add(a[i].multiply(b[i], MC), MC)
        return s
    }

    private fun normOf(a: List<BigDecimal>): Double = Math.sqrt(dotOf(a, a).toDouble())

    private fun crossOf(a: List<BigDecimal>, b: List<BigDecimal>): List<BigDecimal> = listOf(
        a[1].multiply(b[2], MC).subtract(a[2].multiply(b[1], MC), MC),
        a[2].multiply(b[0], MC).subtract(a[0].multiply(b[2], MC), MC),
        a[0].multiply(b[1], MC).subtract(a[1].multiply(b[0], MC), MC),
    )

    fun add(a: List<BigDecimal>, b: List<BigDecimal>, sign: Int): MxAnswer {
        if (a.size != b.size) return fail("The vectors must have the same size")
        return vec(a.indices.map { if (sign >= 0) a[it].add(b[it], MC) else a[it].subtract(b[it], MC) })
    }

    fun scale(k: BigDecimal, a: List<BigDecimal>): MxAnswer = vec(a.map { it.multiply(k, MC) })

    fun dot(a: List<BigDecimal>, b: List<BigDecimal>): MxAnswer {
        if (a.size != b.size) return fail("The vectors must have the same size")
        return scalar("A·B", dotOf(a, b))
    }

    fun cross(a: List<BigDecimal>, b: List<BigDecimal>): MxAnswer {
        if (a.size != b.size) return fail("The vectors must have the same size")
        return when (a.size) {
            3 -> vec(crossOf(a, b))
            2 -> scalar("A×B (z)", a[0].multiply(b[1], MC).subtract(a[1].multiply(b[0], MC), MC))
            else -> fail("The cross product needs 2 or 3 numbers")
        }
    }

    fun norm(a: List<BigDecimal>): MxAnswer = MxAnswer(null, listOf(ToolFmt.row("|A|", normOf(a))), null)

    fun unit(a: List<BigDecimal>): MxAnswer {
        val n = normOf(a)
        if (n == 0.0) return fail("The zero vector has no direction")
        val d = ToolFmt.fromDouble(n, 15)
        return vec(a.map { it.divide(d, MC) })
    }

    /** The angle between two vectors in the unit [angle] (0 degrees, 1 radians, 2 gradians). */
    fun angle(a: List<BigDecimal>, b: List<BigDecimal>, angle: Int): MxAnswer {
        if (a.size != b.size) return fail("The vectors must have the same size")
        val na = normOf(a)
        val nb = normOf(b)
        if (na == 0.0 || nb == 0.0) return fail("The zero vector has no direction")
        val cos = (dotOf(a, b).toDouble() / (na * nb)).coerceIn(-1.0, 1.0)
        val rad = Math.acos(cos)
        val value = when (angle) { 0 -> Math.toDegrees(rad); 2 -> Math.toDegrees(rad) / 0.9; else -> rad }
        return MxAnswer(null, listOf(ToolFmt.row("θ", value), ToolFmt.row("cos θ", cos)), null)
    }

    /** The projection of a on b (a vector) and its length along b. */
    fun projection(a: List<BigDecimal>, b: List<BigDecimal>): MxAnswer {
        if (a.size != b.size) return fail("The vectors must have the same size")
        val bb = dotOf(b, b)
        if (bb.signum() == 0) return fail("The zero vector has no direction")
        val k = dotOf(a, b).divide(bb, MC)
        val scalarProj = dotOf(a, b).toDouble() / Math.sqrt(bb.toDouble())
        return MxAnswer(MatrixOps.tidy(Mx.vector(b.map { it.multiply(k, MC) })), listOf(ToolFmt.row("length", scalarProj)), null)
    }

    /** Area of the parallelogram and of the triangle that two vectors span. */
    fun area(a: List<BigDecimal>, b: List<BigDecimal>): MxAnswer {
        if (a.size != b.size) return fail("The vectors must have the same size")
        val area = when (a.size) {
            3 -> normOf(crossOf(a, b))
            2 -> Math.abs(a[0].multiply(b[1], MC).subtract(a[1].multiply(b[0], MC), MC).toDouble())
            else -> return fail("The area needs 2 or 3 numbers")
        }
        return MxAnswer(null, listOf(ToolFmt.row("parallelogram", area), ToolFmt.row("triangle", area / 2.0)), null)
    }

    /** a · (b × c) of three vectors of 3 numbers: the volume of the box they span. */
    fun triple(a: List<BigDecimal>, b: List<BigDecimal>, c: List<BigDecimal>): MxAnswer {
        if (a.size != 3 || b.size != 3 || c.size != 3) return fail("The triple product needs 3 numbers in each vector")
        return scalar("A·(B×C)", dotOf(a, crossOf(b, c)))
    }
}
