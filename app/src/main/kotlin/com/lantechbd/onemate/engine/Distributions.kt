package com.lantechbd.onemate.engine

import java.math.BigDecimal

/** Normal, binomial and Poisson distributions for the Distribution tool. */
object Distributions {
    private val LANCZOS = doubleArrayOf(
        0.99999999999980993, 676.5203681218851, -1259.1392167224028, 771.32342877765313,
        -176.61502916214059, 12.507343278686905, -0.13857109526572012, 9.9843695780195716e-6, 1.5056327351493116e-7,
    )

    /** ln Γ(x) for x above zero (Lanczos approximation, about 14 digits). */
    fun lgamma(x: Double): Double {
        if (x < 0.5) return Math.log(Math.PI / Math.abs(Math.sin(Math.PI * x))) - lgamma(1.0 - x)
        val z = x - 1.0
        var a = LANCZOS[0]
        val t = z + 7.5
        for (i in 1 until 9) a += LANCZOS[i] / (z + i)
        return 0.5 * Math.log(2.0 * Math.PI) + (z + 0.5) * Math.log(t) - t + Math.log(a)
    }

    private const val TINY = 1e-300
    private const val EPS = 1e-16

    /** Regularised lower incomplete gamma by its series (good for x below a + 1). */
    private fun gammaSeries(a: Double, x: Double): Double {
        var sum = 1.0 / a
        var term = sum
        var ap = a
        for (n in 0 until 1000) {
            ap += 1.0
            term *= x / ap
            sum += term
            if (Math.abs(term) < Math.abs(sum) * EPS) break
        }
        return sum * Math.exp(-x + a * Math.log(x) - lgamma(a))
    }

    /** Regularised upper incomplete gamma by a continued fraction (good for x above a + 1). */
    private fun gammaFraction(a: Double, x: Double): Double {
        var b = x + 1.0 - a
        var c = 1.0 / TINY
        var d = 1.0 / b
        var h = d
        for (i in 1 until 1000) {
            val an = -i * (i - a)
            b += 2.0
            d = an * d + b
            if (Math.abs(d) < TINY) d = TINY
            c = b + an / c
            if (Math.abs(c) < TINY) c = TINY
            d = 1.0 / d
            val delta = d * c
            h *= delta
            if (Math.abs(delta - 1.0) < EPS) break
        }
        return Math.exp(-x + a * Math.log(x) - lgamma(a)) * h
    }

    /** Regularised upper incomplete gamma Q(a, x). */
    fun gammaQ(a: Double, x: Double): Double {
        if (x <= 0.0) return 1.0
        return if (x < a + 1.0) 1.0 - gammaSeries(a, x) else gammaFraction(a, x)
    }

    /** The complementary error function. */
    fun erfc(x: Double): Double {
        if (x < 0.0) return 2.0 - erfc(-x)
        if (x == 0.0) return 1.0
        return gammaQ(0.5, x * x)
    }

    /** Upper tail of the standard normal distribution: P(Z > z). */
    private fun upperTail(z: Double): Double = 0.5 * erfc(z / Math.sqrt(2.0))

    /** P(Z <= z) of the standard normal distribution. */
    fun standardCdf(z: Double): Double = 1.0 - upperTail(z)

    /** The z with P(Z <= z) = p, by bisection on the accurate tail function. */
    fun inverseStandard(p: Double): Double {
        if (p == 0.5) return 0.0
        if (p > 0.5) return -inverseStandard(1.0 - p)
        var lo = -40.0
        var hi = 0.0
        for (i in 0 until 200) {
            val mid = (lo + hi) / 2.0
            if (upperTail(-mid) < p) lo = mid else hi = mid
        }
        return (lo + hi) / 2.0
    }

    private fun fail(note: String) = EqResult(emptyList(), note)

    private fun prob(label: String, p: Double): EqRow = ToolFmt.row(label, ToolFmt.fromDouble(p.coerceIn(0.0, 1.0), 10))

    private fun percentRow(p: Double): EqRow = ToolFmt.row("%", ToolFmt.fromDouble(p.coerceIn(0.0, 1.0) * 100.0, 10))

    private fun isWhole(x: BigDecimal) = x.signum() == 0 || x.stripTrailingZeros().scale() <= 0

    // ---- Normal ----

    /** Normal PD: the density at x (v = x, σ, μ). */
    fun normalPd(v: List<BigDecimal>): EqResult {
        val x = v[0].toDouble(); val sigma = v[1].toDouble(); val mu = v[2].toDouble()
        if (sigma <= 0.0) return fail("σ must be above zero")
        val z = (x - mu) / sigma
        val d = Math.exp(-0.5 * z * z) / (sigma * Math.sqrt(2.0 * Math.PI))
        return EqResult(listOf(ToolFmt.row("P(x)", ToolFmt.fromDouble(d, 10)), ToolFmt.row("z", ToolFmt.fromDouble(z, 10))), null)
    }

    /** Normal CD: P(lower <= X <= upper) (v = lower, upper, σ, μ). */
    fun normalCd(v: List<BigDecimal>): EqResult {
        val lo = v[0].toDouble(); val hi = v[1].toDouble(); val sigma = v[2].toDouble(); val mu = v[3].toDouble()
        if (sigma <= 0.0) return fail("σ must be above zero")
        if (lo > hi) return fail("The lower limit must not be above the upper limit")
        val zl = (lo - mu) / sigma
        val zu = (hi - mu) / sigma
        // In the right tail the difference of the two tails keeps its digits
        val p = if (zl > 0.0) upperTail(zl) - upperTail(zu) else standardCdf(zu) - standardCdf(zl)
        return EqResult(listOf(prob("P", p), percentRow(p), ToolFmt.row("z low", ToolFmt.fromDouble(zl, 10)), ToolFmt.row("z up", ToolFmt.fromDouble(zu, 10))), null)
    }

    /** Inverse normal: the x with P(X <= x) = area (v = area, σ, μ). */
    fun inverseNormal(v: List<BigDecimal>): EqResult {
        val area = v[0].toDouble(); val sigma = v[1].toDouble(); val mu = v[2].toDouble()
        if (area <= 0.0 || area >= 1.0) return fail("The area must be between 0 and 1")
        if (sigma <= 0.0) return fail("σ must be above zero")
        val z = inverseStandard(area)
        return EqResult(listOf(ToolFmt.row("x", ToolFmt.fromDouble(mu + sigma * z, 10)), ToolFmt.row("z", ToolFmt.fromDouble(z, 10))), null)
    }

    // ---- Binomial ----

    private fun logBinomial(k: Int, n: Int, p: Double): Double {
        if (p == 0.0) return if (k == 0) 0.0 else Double.NEGATIVE_INFINITY
        if (p == 1.0) return if (k == n) 0.0 else Double.NEGATIVE_INFINITY
        return lgamma(n + 1.0) - lgamma(k + 1.0) - lgamma(n - k + 1.0) + k * Math.log(p) + (n - k) * Math.log(1.0 - p)
    }

    private fun binomialCheck(v: List<BigDecimal>): String? {
        if (!isWhole(v[0]) || !isWhole(v[1])) return "x and N must be whole numbers"
        if (v[1].signum() < 0 || v[1] > BigDecimal(1000000)) return "N must be from 0 to 1000000"
        if (v[0].signum() < 0 || v[0] > v[1]) return "x must be from 0 to N"
        if (v[2].signum() < 0 || v[2] > BigDecimal.ONE) return "p must be from 0 to 1"
        return null
    }

    /** Binomial PD: P(X = x) (v = x, N, p). */
    fun binomialPd(v: List<BigDecimal>): EqResult {
        binomialCheck(v)?.let { return fail(it) }
        val p = Math.exp(logBinomial(v[0].toInt(), v[1].toInt(), v[2].toDouble()))
        return EqResult(listOf(prob("P", p), percentRow(p)), null)
    }

    /** Binomial CD: P(X <= x) (v = x, N, p). */
    fun binomialCd(v: List<BigDecimal>): EqResult {
        binomialCheck(v)?.let { return fail(it) }
        val x = v[0].toInt(); val n = v[1].toInt(); val pr = v[2].toDouble()
        var sum = 0.0
        for (k in 0..x) sum += Math.exp(logBinomial(k, n, pr))
        return EqResult(listOf(prob("P(X ≤ x)", sum), percentRow(sum), prob("P(X > x)", 1.0 - sum)), null)
    }

    // ---- Poisson ----

    private fun poissonCheck(v: List<BigDecimal>): String? {
        if (!isWhole(v[0]) || v[0].signum() < 0 || v[0] > BigDecimal(1000000)) return "x must be a whole number from 0 to 1000000"
        if (v[1].signum() <= 0) return "λ must be above zero"
        return null
    }

    private fun logPoisson(k: Int, lambda: Double): Double = -lambda + k * Math.log(lambda) - lgamma(k + 1.0)

    /** Poisson PD: P(X = x) (v = x, λ). */
    fun poissonPd(v: List<BigDecimal>): EqResult {
        poissonCheck(v)?.let { return fail(it) }
        val p = Math.exp(logPoisson(v[0].toInt(), v[1].toDouble()))
        return EqResult(listOf(prob("P", p), percentRow(p)), null)
    }

    /** Poisson CD: P(X <= x) (v = x, λ). */
    fun poissonCd(v: List<BigDecimal>): EqResult {
        poissonCheck(v)?.let { return fail(it) }
        val x = v[0].toInt(); val lambda = v[1].toDouble()
        // P(X <= x) is the upper incomplete gamma function Q(x + 1, λ)
        val p = gammaQ(x + 1.0, lambda)
        return EqResult(listOf(prob("P(X ≤ x)", p), percentRow(p), prob("P(X > x)", 1.0 - p)), null)
    }
}
