package com.lantechbd.onemate.engine

import java.math.BigDecimal

/** Roots of a polynomial of degree four: ax⁴ + bx³ + cx² + dx + e = 0 (real and complex answers). */
object Quartic {
    private const val MINUS = ToolFmt.MINUS

    private fun show(d: Double): String = NumberFormat.format(ToolFmt.fromDouble(d), true).replace('-', MINUS)

    private fun complexText(re: Double, im: Double): String {
        val a = Math.abs(im)
        val imText = (if (Math.abs(a - 1.0) < 1e-12) "" else show(a)) + "i"
        val sign = if (im < 0) "$MINUS " else "+ "
        return if (re == 0.0) (if (im < 0) "$MINUS$imText" else imText) else show(re) + " " + sign + imText
    }

    /** Values are [a, b, c, d, e]. Returns the four roots, real ones first (largest first). */
    fun solve(v: List<BigDecimal>): EqResult {
        if (v.size < 5) return EqResult(emptyList(), "Math error")
        val c = v.map { it.toDouble() }
        if (c[0] == 0.0) return EqResult(emptyList(), "a cannot be 0")
        // Monic coefficients
        val p = DoubleArray(4) { c[it + 1] / c[0] }
        fun f(z: Cx): Cx {
            var r = Cx(1.0, 0.0)
            for (k in 0 until 4) r = r * z + Cx(p[k], 0.0)
            return r
        }
        val radius = 1.0 + p.maxOf { Math.abs(it) }
        val z = Array(4) { k ->
            val ang = 2 * Math.PI * k / 4 + 0.4
            Cx(radius * 0.5 * Math.cos(ang), radius * 0.5 * Math.sin(ang))
        }
        repeat(500) {
            for (i in 0 until 4) {
                var den = Cx(1.0, 0.0)
                for (j in 0 until 4) if (j != i) den = den * (z[i] - z[j])
                if (den.abs < 1e-300) continue
                val num = f(z[i])
                // num / den
                val d2 = den.re * den.re + den.im * den.im
                val q = Cx((num.re * den.re + num.im * den.im) / d2, (num.im * den.re - num.re * den.im) / d2)
                z[i] = z[i] - q
            }
        }
        val scale = radius
        val cleaned = z.map { r ->
            val re = ToolFmt.snap(r.re, scale)
            val im = ToolFmt.snap(r.im, scale)
            if (im != 0.0 && Math.abs(im) < 1e-7 * Math.max(1.0, Math.abs(re))) Cx(re, 0.0) else Cx(re, im)
        }
        val real = cleaned.filter { it.im == 0.0 }.sortedByDescending { it.re }
        val cx = cleaned.filter { it.im != 0.0 }.sortedWith(compareBy({ -it.re }, { -it.im }))
        val rows = ArrayList<EqRow>()
        var n = 1
        for (r in real) rows.add(ToolFmt.row("x" + sub(n++), r.re))
        for (r in cx) rows.add(ToolFmt.note("x" + sub(n++), complexText(ToolFmt.snap(r.re, scale), r.im)))
        return EqResult(rows, null)
    }

    private fun sub(n: Int): String = "₀₁₂₃₄₅₆₇₈₉"[n].toString()
}
