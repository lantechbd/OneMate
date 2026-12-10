package com.lantechbd.onemate.engine

import java.math.BigDecimal

/** More statistics: t, chi-square and F distributions, tests, confidence intervals and discrete distributions. */
object Stats2 {
    private fun fail(note: String) = EqResult(emptyList(), note)
    private fun r(label: String, d: Double) = ToolFmt.row(label, ToolFmt.fromDouble(d.coerceIn(-1e300, 1e300), 10))
    private fun p(label: String, d: Double) = ToolFmt.row(label, ToolFmt.fromDouble(d.coerceIn(0.0, 1.0), 10))

    private fun betaFraction(a: Double, b: Double, x: Double): Double {
        val tiny = 1e-300
        val qab = a + b; val qap = a + 1.0; val qam = a - 1.0
        var c = 1.0
        var d = 1.0 - qab * x / qap
        if (Math.abs(d) < tiny) d = tiny
        d = 1.0 / d
        var h = d
        for (m in 1..500) {
            val m2 = 2 * m
            var aa = m * (b - m) * x / ((qam + m2) * (a + m2))
            d = 1.0 + aa * d; if (Math.abs(d) < tiny) d = tiny
            c = 1.0 + aa / c; if (Math.abs(c) < tiny) c = tiny
            d = 1.0 / d
            h *= d * c
            aa = -(a + m) * (qab + m) * x / ((a + m2) * (qap + m2))
            d = 1.0 + aa * d; if (Math.abs(d) < tiny) d = tiny
            c = 1.0 + aa / c; if (Math.abs(c) < tiny) c = tiny
            d = 1.0 / d
            val delta = d * c
            h *= delta
            if (Math.abs(delta - 1.0) < 1e-15) break
        }
        return h
    }

    /** Regularised incomplete beta function I_x(a, b). */
    fun incompleteBeta(a: Double, b: Double, x: Double): Double {
        if (x <= 0.0) return 0.0
        if (x >= 1.0) return 1.0
        val front = Math.exp(Distributions.lgamma(a + b) - Distributions.lgamma(a) - Distributions.lgamma(b) + a * Math.log(x) + b * Math.log(1.0 - x))
        return if (x < (a + 1.0) / (a + b + 2.0)) front * betaFraction(a, b, x) / a else 1.0 - front * betaFraction(b, a, 1.0 - x) / b
    }

    /** P(T <= t) for Student's t with [df] degrees of freedom. */
    fun tCdf(t: Double, df: Double): Double {
        val x = df / (df + t * t)
        val tail = 0.5 * incompleteBeta(df / 2.0, 0.5, x)
        return if (t > 0.0) 1.0 - tail else tail
    }

    /** The t with P(T <= t) = prob. */
    fun tInverse(prob: Double, df: Double): Double {
        var lo = -1e4; var hi = 1e4
        repeat(200) { val mid = (lo + hi) / 2.0; if (tCdf(mid, df) < prob) lo = mid else hi = mid }
        return (lo + hi) / 2.0
    }

    fun chiCdf(x: Double, df: Double): Double = if (x <= 0.0) 0.0 else 1.0 - Distributions.gammaQ(df / 2.0, x / 2.0)

    fun chiInverse(prob: Double, df: Double): Double {
        var lo = 0.0; var hi = 1e6
        repeat(200) { val mid = (lo + hi) / 2.0; if (chiCdf(mid, df) < prob) lo = mid else hi = mid }
        return (lo + hi) / 2.0
    }

    fun fCdf(x: Double, d1: Double, d2: Double): Double = if (x <= 0.0) 0.0 else incompleteBeta(d1 / 2.0, d2 / 2.0, d1 * x / (d1 * x + d2))

    fun fInverse(prob: Double, d1: Double, d2: Double): Double {
        var lo = 0.0; var hi = 1e6
        repeat(200) { val mid = (lo + hi) / 2.0; if (fCdf(mid, d1, d2) < prob) lo = mid else hi = mid }
        return (lo + hi) / 2.0
    }

    /** t distribution (v = lower, upper, df): P(lower <= T <= upper). */
    fun tDist(v: List<BigDecimal>): EqResult {
        val lo = v[0].toDouble(); val hi = v[1].toDouble(); val df = v[2].toDouble()
        if (df <= 0.0) return fail("Degrees of freedom must be above zero")
        if (lo > hi) return fail("The lower limit must not be above the upper limit")
        return EqResult(listOf(p("P", tCdf(hi, df) - tCdf(lo, df))), null)
    }

    /** Inverse t (v = area, df). */
    fun tInv(v: List<BigDecimal>): EqResult {
        val a = v[0].toDouble(); val df = v[1].toDouble()
        if (a <= 0.0 || a >= 1.0) return fail("The area must be between 0 and 1")
        if (df <= 0.0) return fail("Degrees of freedom must be above zero")
        return EqResult(listOf(r("t", tInverse(a, df))), null)
    }

    /** Chi-square distribution (v = lower, upper, df). */
    fun chiDist(v: List<BigDecimal>): EqResult {
        val lo = v[0].toDouble(); val hi = v[1].toDouble(); val df = v[2].toDouble()
        if (df <= 0.0) return fail("Degrees of freedom must be above zero")
        if (lo > hi) return fail("The lower limit must not be above the upper limit")
        return EqResult(listOf(p("P", chiCdf(hi, df) - chiCdf(lo, df))), null)
    }

    /** Inverse chi-square (v = area, df). */
    fun chiInv(v: List<BigDecimal>): EqResult {
        val a = v[0].toDouble(); val df = v[1].toDouble()
        if (a <= 0.0 || a >= 1.0) return fail("The area must be between 0 and 1")
        if (df <= 0.0) return fail("Degrees of freedom must be above zero")
        return EqResult(listOf(r("χ²", chiInverse(a, df))), null)
    }

    /** F distribution (v = lower, upper, df1, df2). */
    fun fDist(v: List<BigDecimal>): EqResult {
        val lo = v[0].toDouble(); val hi = v[1].toDouble(); val d1 = v[2].toDouble(); val d2 = v[3].toDouble()
        if (d1 <= 0.0 || d2 <= 0.0) return fail("Degrees of freedom must be above zero")
        if (lo > hi) return fail("The lower limit must not be above the upper limit")
        return EqResult(listOf(p("P", fCdf(hi, d1, d2) - fCdf(lo, d1, d2))), null)
    }

    /** Inverse F (v = area, df1, df2). */
    fun fInv(v: List<BigDecimal>): EqResult {
        val a = v[0].toDouble(); val d1 = v[1].toDouble(); val d2 = v[2].toDouble()
        if (a <= 0.0 || a >= 1.0) return fail("The area must be between 0 and 1")
        if (d1 <= 0.0 || d2 <= 0.0) return fail("Degrees of freedom must be above zero")
        return EqResult(listOf(r("F", fInverse(a, d1, d2))), null)
    }

    private fun logChoose(n: Double, k: Double) = Distributions.lgamma(n + 1.0) - Distributions.lgamma(k + 1.0) - Distributions.lgamma(n - k + 1.0)

    /** Geometric distribution (v = k, p): chance that the first success comes on trial k. */
    fun geometric(v: List<BigDecimal>): EqResult {
        val k = v[0].toDouble(); val pr = v[1].toDouble()
        if (k < 1.0 || k != Math.floor(k)) return fail("k must be a whole number from 1")
        if (pr <= 0.0 || pr > 1.0) return fail("p must be above 0 and at most 1")
        val pd = Math.pow(1.0 - pr, k - 1.0) * pr
        val cd = 1.0 - Math.pow(1.0 - pr, k)
        return EqResult(listOf(p("P(X = k)", pd), p("P(X ≤ k)", cd), r("Mean", 1.0 / pr)), null)
    }

    /** Negative binomial (v = k failures-free trials r successes: x trials, r successes, p). */
    fun negativeBinomial(v: List<BigDecimal>): EqResult {
        val x = v[0].toDouble(); val rs = v[1].toDouble(); val pr = v[2].toDouble()
        if (rs < 1.0 || x < rs || x != Math.floor(x) || rs != Math.floor(rs)) return fail("Use whole numbers with x at least r")
        if (pr <= 0.0 || pr > 1.0) return fail("p must be above 0 and at most 1")
        val lg = logChoose(x - 1.0, rs - 1.0) + rs * Math.log(pr) + (x - rs) * Math.log(1.0 - pr)
        return EqResult(listOf(p("P(X = x)", Math.exp(lg)), r("Mean", rs / pr)), "x = the trial on which the r-th success comes")
    }

    /** Hypergeometric (v = x, N population, K successes in it, n drawn). */
    fun hypergeometric(v: List<BigDecimal>): EqResult {
        val x = v[0].toDouble(); val pop = v[1].toDouble(); val k = v[2].toDouble(); val n = v[3].toDouble()
        if (listOf(x, pop, k, n).any { it < 0.0 || it != Math.floor(it) } || k > pop || n > pop) return fail("Use whole numbers with K and n not above N")
        if (x > k || x > n || n - x > pop - k) return fail("x is not possible")
        val lg = logChoose(k, x) + logChoose(pop - k, n - x) - logChoose(pop, n)
        return EqResult(listOf(p("P(X = x)", Math.exp(lg)), r("Mean", n * k / pop)), null)
    }

    /** z test of a mean with known σ (v = sample mean, μ0, σ, n); two-sided and one-sided p. */
    fun zTest(v: List<BigDecimal>): EqResult {
        val m = v[0].toDouble(); val mu = v[1].toDouble(); val s = v[2].toDouble(); val n = v[3].toDouble()
        if (s <= 0.0 || n < 1.0) return fail("σ and n must be above zero")
        val z = (m - mu) / (s / Math.sqrt(n))
        val upper = 1.0 - Distributions.standardCdf(z)
        return EqResult(listOf(r("z", z), p("p (two-sided)", 2.0 * Math.min(upper, 1.0 - upper)), p("p (mean above)", upper), p("p (mean below)", 1.0 - upper)), null)
    }

    /** t test of a mean (v = sample mean, μ0, s, n). */
    fun tTest(v: List<BigDecimal>): EqResult {
        val m = v[0].toDouble(); val mu = v[1].toDouble(); val s = v[2].toDouble(); val n = v[3].toDouble()
        if (s <= 0.0 || n < 2.0) return fail("s must be above zero and n at least 2")
        val t = (m - mu) / (s / Math.sqrt(n))
        val cdf = tCdf(t, n - 1.0)
        return EqResult(listOf(r("t", t), r("df", n - 1.0), p("p (two-sided)", 2.0 * Math.min(cdf, 1.0 - cdf)), p("p (mean above)", 1.0 - cdf), p("p (mean below)", cdf)), null)
    }

    /** Two-sample t test with unequal variances (v = mean1, s1, n1, mean2, s2, n2). */
    fun twoSampleT(v: List<BigDecimal>): EqResult {
        val m1 = v[0].toDouble(); val s1 = v[1].toDouble(); val n1 = v[2].toDouble(); val m2 = v[3].toDouble(); val s2 = v[4].toDouble(); val n2 = v[5].toDouble()
        if (s1 <= 0.0 || s2 <= 0.0 || n1 < 2.0 || n2 < 2.0) return fail("s must be above zero and n at least 2")
        val a = s1 * s1 / n1; val b = s2 * s2 / n2
        val t = (m1 - m2) / Math.sqrt(a + b)
        val df = (a + b) * (a + b) / (a * a / (n1 - 1.0) + b * b / (n2 - 1.0))
        val cdf = tCdf(t, df)
        return EqResult(listOf(r("t", t), r("df", df), p("p (two-sided)", 2.0 * Math.min(cdf, 1.0 - cdf))), null)
    }

    /** Chi-square test of two lists: observed counts in the first row and expected in the second (v = o1 o2 o3 o4, e1 e2 e3 e4; zero e skips). */
    fun chiTest(v: List<BigDecimal>): EqResult {
        var chi = 0.0
        var cells = 0
        for (i in 0 until 4) {
            val o = v[i].toDouble(); val e = v[i + 4].toDouble()
            if (e == 0.0 && o == 0.0) continue
            if (e <= 0.0) return fail("Expected counts must be above zero")
            chi += (o - e) * (o - e) / e
            cells++
        }
        if (cells < 2) return fail("Give at least two cells")
        val df = cells - 1.0
        return EqResult(listOf(r("χ²", chi), r("df", df), p("p", 1.0 - chiCdf(chi, df))), null)
    }

    /** Confidence interval for a mean (v = mean, s, n, confidence %, 1 = σ known (z) or 0 = t). */
    fun confidenceMean(v: List<BigDecimal>): EqResult {
        val m = v[0].toDouble(); val s = v[1].toDouble(); val n = v[2].toDouble(); val level = v[3].toDouble(); val useZ = v[4].signum() != 0
        if (s <= 0.0 || n < 2.0) return fail("s must be above zero and n at least 2")
        if (level <= 0.0 || level >= 100.0) return fail("Confidence must be between 0 and 100")
        val q = 1.0 - (1.0 - level / 100.0) / 2.0
        val crit = if (useZ) Distributions.inverseStandard(q) else tInverse(q, n - 1.0)
        val margin = crit * s / Math.sqrt(n)
        return EqResult(listOf(r("Lower", m - margin), r("Upper", m + margin), r("Margin", margin), r(if (useZ) "z" else "t", crit)), null)
    }

    /** Confidence interval for a proportion (v = successes, n, confidence %). */
    fun confidenceProportion(v: List<BigDecimal>): EqResult {
        val x = v[0].toDouble(); val n = v[1].toDouble(); val level = v[2].toDouble()
        if (n < 1.0 || x < 0.0 || x > n) return fail("x must be from 0 to n")
        if (level <= 0.0 || level >= 100.0) return fail("Confidence must be between 0 and 100")
        val ph = x / n
        val z = Distributions.inverseStandard(1.0 - (1.0 - level / 100.0) / 2.0)
        val margin = z * Math.sqrt(ph * (1.0 - ph) / n)
        return EqResult(listOf(r("Lower", Math.max(0.0, ph - margin)), r("Upper", Math.min(1.0, ph + margin)), r("p̂", ph), r("Margin", margin)), null)
    }
}
