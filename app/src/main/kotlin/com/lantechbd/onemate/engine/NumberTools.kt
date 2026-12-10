package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

/** Small helpers of the Number tool: prime factors, ratios, division with remainder, fractions and percentages. */
object NumberTools {
    private val MC = MathContext(34)
    private val HUNDRED = BigDecimal(100)

    private fun fail(note: String) = EqResult(emptyList(), note)

    private fun isWhole(x: BigDecimal) = x.signum() == 0 || x.stripTrailingZeros().scale() <= 0

    private val SUPER = "⁰¹²³⁴⁵⁶⁷⁸⁹"

    private fun superscript(n: Int): String = n.toString().map { SUPER[it - '0'] }.joinToString("")

    // ---- Prime numbers ----

    private fun isPrime(n: Long): Boolean {
        if (n < 2) return false
        if (n < 4) return true
        if (n % 2 == 0L || n % 3 == 0L) return false
        var i = 5L
        while (i * i <= n) {
            if (n % i == 0L || n % (i + 2) == 0L) return false
            i += 6
        }
        return true
    }

    /** Prime factors of [n] with their powers: a list of (prime, power). */
    private fun factorize(n0: Long): List<Pair<Long, Int>> {
        var n = n0
        val out = ArrayList<Pair<Long, Int>>()
        var p = 2L
        while (p * p <= n) {
            if (n % p == 0L) {
                var e = 0
                while (n % p == 0L) { n /= p; e++ }
                out.add(Pair(p, e))
            }
            p += if (p == 2L) 1 else 2
        }
        if (n > 1) out.add(Pair(n, 1))
        return out
    }

    /** Prime factors, whether the number is prime, its number of divisors, their sum and the next prime. */
    fun prime(v: List<BigDecimal>): EqResult {
        val x = v[0]
        if (!isWhole(x) || x.signum() < 1) return fail("Type a whole number above zero")
        if (x > BigDecimal("1000000000000")) return fail("The number must be at most 10¹²")
        val n = x.toLong()
        if (n == 1L) return EqResult(listOf(ToolFmt.note("n", "1 has no prime factors")), null)
        val factors = factorize(n)
        val text = factors.joinToString(" × ") { (p, e) -> p.toString() + (if (e > 1) superscript(e) else "") }
        var count = 1L
        var sum = BigInteger.ONE
        for ((p, e) in factors) {
            count *= (e + 1)
            var term = BigInteger.ONE
            var power = BigInteger.ONE
            for (i in 1..e) { power = power.multiply(BigInteger.valueOf(p)); term = term.add(power) }
            sum = sum.multiply(term)
        }
        var next = n + 1
        while (!isPrime(next)) next++
        val rows = listOf(
            ToolFmt.note("n =", text),
            ToolFmt.note(if (factors.size == 1 && factors[0].second == 1) "Prime" else "Prime?", if (factors.size == 1 && factors[0].second == 1) "Yes" else "No"),
            ToolFmt.row("divisors", BigDecimal(count)),
            ToolFmt.row("sum", BigDecimal(sum)),
            ToolFmt.row("next prime", BigDecimal(next)),
        )
        return EqResult(rows, null)
    }

    // ---- Ratio ----

    /** a : b = c : x, so x = b × c ÷ a (v = a, b, c). */
    fun ratioX(v: List<BigDecimal>): EqResult {
        if (v[0].signum() == 0) return fail("a must not be zero")
        return EqResult(listOf(ToolFmt.row("x", v[1].multiply(v[2], MC).divide(v[0], MC))), null)
    }

    /** a : b = x : d, so x = a × d ÷ b (v = a, b, d). */
    fun ratioFirst(v: List<BigDecimal>): EqResult {
        if (v[1].signum() == 0) return fail("b must not be zero")
        return EqResult(listOf(ToolFmt.row("x", v[0].multiply(v[2], MC).divide(v[1], MC))), null)
    }

    // ---- Division with remainder ----

    /** a ÷ b as a whole quotient and a remainder (v = a, b). */
    fun remainder(v: List<BigDecimal>): EqResult {
        if (v[1].signum() == 0) return fail("Cannot divide by zero")
        val q = v[0].divideToIntegralValue(v[1])
        val r = v[0].subtract(q.multiply(v[1], MC), MC)
        return EqResult(listOf(ToolFmt.row("quotient", q), ToolFmt.row("remainder", r)), null)
    }

    // ---- Fractions ----

    /** A fraction n / d in its lowest terms, as a mixed number and as a decimal (v = n, d). */
    fun fraction(v: List<BigDecimal>): EqResult {
        if (v[1].signum() == 0) return fail("The denominator must not be zero")
        // Decimals are scaled up to whole numbers first
        val scale = Math.max(Math.max(v[0].stripTrailingZeros().scale(), v[1].stripTrailingZeros().scale()), 0)
        var n = v[0].movePointRight(scale).setScale(0, RoundingMode.HALF_UP).toBigInteger()
        var d = v[1].movePointRight(scale).setScale(0, RoundingMode.HALF_UP).toBigInteger()
        if (d.signum() < 0) { n = n.negate(); d = d.negate() }
        val g = n.gcd(d)
        if (g.signum() != 0) { n = n.divide(g); d = d.divide(g) }
        val minus = ToolFmt.MINUS.toString()
        val sign = if (n.signum() < 0) minus else ""
        val absN = n.abs()
        val simple = if (d == BigInteger.ONE) sign + absN.toString() else sign + absN.toString() + "/" + d.toString()
        val rows = ArrayList<EqRow>()
        rows.add(ToolFmt.note("n/d", simple))
        if (d != BigInteger.ONE && absN >= d) {
            val parts = absN.divideAndRemainder(d)
            rows.add(ToolFmt.note("mixed", sign + parts[0].toString() + " " + parts[1].toString() + "/" + d.toString()))
        }
        rows.add(ToolFmt.row("decimal", BigDecimal(n).divide(BigDecimal(d), MC)))
        return EqResult(rows, null)
    }

    // ---- Percentages ----

    /** a% of b (v = a, b). */
    fun percentOf(v: List<BigDecimal>): EqResult =
        EqResult(listOf(ToolFmt.row("a% of b", v[0].multiply(v[1], MC).divide(HUNDRED, MC))), null)

    /** What percent a is of b (v = a, b). */
    fun whatPercent(v: List<BigDecimal>): EqResult {
        if (v[1].signum() == 0) return fail("b must not be zero")
        return EqResult(listOf(ToolFmt.row("%", v[0].multiply(HUNDRED, MC).divide(v[1], MC))), null)
    }

    /** The change from a to b in percent (v = a, b). */
    fun percentChange(v: List<BigDecimal>): EqResult {
        if (v[0].signum() == 0) return fail("a must not be zero")
        val change = v[1].subtract(v[0], MC).multiply(HUNDRED, MC).divide(v[0], MC)
        return EqResult(listOf(ToolFmt.row("change %", change), ToolFmt.row("change", v[1].subtract(v[0], MC))), null)
    }

    /** b plus a% and b minus a% (v = a, b). */
    fun addSubtractPercent(v: List<BigDecimal>): EqResult {
        val part = v[0].multiply(v[1], MC).divide(HUNDRED, MC)
        return EqResult(listOf(ToolFmt.row("b + a%", v[1].add(part, MC)), ToolFmt.row("b − a%", v[1].subtract(part, MC)), ToolFmt.row("a% of b", part)), null)
    }
}
