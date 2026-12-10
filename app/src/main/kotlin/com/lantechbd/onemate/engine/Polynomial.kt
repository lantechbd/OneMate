package com.lantechbd.onemate.engine

/** Roots of a polynomial of any degree (up to 12) as numbers, by the Durand-Kerner method. */
object Polynomial {
    private const val MINUS = '−'

    private fun show(d: Double): String = NumberFormat.format(ToolFmt.fromDouble(d), true).replace('-', MINUS)

    /** The roots of c[0] + c[1] x + … (index = power) as text lines; real roots first. */
    fun realAndComplexRoots(c: List<Double>): List<String> {
        val (real, cx) = roots(c)
        val out = ArrayList<String>()
        real.forEach { out.add(show(it)) }
        cx.forEach { out.add(complexText(it.re, it.im)) }
        return out
    }

    fun complexText(re: Double, im: Double): String {
        val a = Math.abs(im)
        val imText = (if (Math.abs(a - 1.0) < 1e-12) "" else show(a)) + "i"
        val sign = if (im < 0) "$MINUS " else "+ "
        return if (re == 0.0) (if (im < 0) "$MINUS$imText" else imText) else show(re) + " " + sign + imText
    }

    /** Real roots (largest first) and complex roots (as Cx with im != 0). */
    fun roots(c: List<Double>): Pair<List<Double>, List<Cx>> {
        var n = c.size - 1
        while (n > 0 && c[n] == 0.0) n--
        if (n < 1) return emptyList<Double>() to emptyList()
        val p = DoubleArray(n) { c[it] / c[n] }   // monic, p[k] is the coefficient of x^k
        fun f(z: Cx): Cx { var r = Cx(1.0, 0.0); for (k in n - 1 downTo 0) r = r * z + Cx(p[k], 0.0); return r }
        val radius = 1.0 + p.maxOf { Math.abs(it) }
        val z = Array(n) { k -> val ang = 2 * Math.PI * k / n + 0.4; Cx(radius * 0.5 * Math.cos(ang), radius * 0.5 * Math.sin(ang)) }
        repeat(800) {
            for (i in 0 until n) {
                var den = Cx(1.0, 0.0)
                for (j in 0 until n) if (j != i) den = den * (z[i] - z[j])
                if (den.abs < 1e-300) continue
                val num = f(z[i])
                val d2 = den.re * den.re + den.im * den.im
                z[i] = z[i] - Cx((num.re * den.re + num.im * den.im) / d2, (num.im * den.re - num.re * den.im) / d2)
            }
        }
        val cleaned = z.map { r ->
            val re = ToolFmt.snap(r.re, radius)
            val im = ToolFmt.snap(r.im, radius)
            if (im != 0.0 && Math.abs(im) < 1e-7 * Math.max(1.0, Math.abs(re))) Cx(re, 0.0) else Cx(re, im)
        }
        val real = cleaned.filter { it.im == 0.0 }.map { it.re }.sortedDescending()
        val cx = cleaned.filter { it.im != 0.0 }.sortedWith(compareBy({ -it.re }, { -it.im }))
        return real to cx
    }

    /** Answer rows for the Polynomial tool: coefficients are given highest power first. */
    fun solve(v: List<java.math.BigDecimal>): EqResult {
        val high = v.map { it.toDouble() }
        if (high.isEmpty() || high[0] == 0.0) return EqResult(emptyList(), "The first number cannot be 0")
        val (real, cx) = roots(high.reversed())
        val rows = ArrayList<EqRow>()
        var n = 1
        fun label() = "x" + n.toString().map { "₀₁₂₃₄₅₆₇₈₉"[it - '0'] }.joinToString("")
        for (r in real) { rows.add(ToolFmt.row(label(), r)); n++ }
        for (r in cx) { rows.add(ToolFmt.note(label(), complexText(r.re, r.im))); n++ }
        return EqResult(rows, null)
    }
}
