package com.lantechbd.onemate.engine

import java.math.BigDecimal

/** Finds a simple fraction for a result (13/2, mixed 6 1/2, or a multiple of pi such as pi/6) for the Scientific mode. */
object Fraction {
    private const val MAX_DENOMINATOR = 10000L
    private const val MAX_PI_DENOMINATOR = 36L

    /** Fraction text such as "13/2" or "π/6"; null when the value is a whole number or has no simple fraction. */
    fun of(value: BigDecimal, mixed: Boolean = false): String? {
        val x = value.toDouble()
        if (x.isNaN() || x.isInfinite() || x == 0.0 || Math.abs(x) > 1e9) return null
        val plain = approx(x, MAX_DENOMINATOR)
        if (plain != null) {
            val (p, q) = plain
            if (q == 1L) return null
            val top = Math.abs(p)
            // Mixed form: 13/2 is written 6 1/2
            if (mixed && top > q) return sign(p) + (top / q) + " " + (top % q) + "/" + q
            return sign(p) + top + "/" + q
        }
        val pi = approx(x / Math.PI, MAX_PI_DENOMINATOR)
        if (pi != null) {
            val (p, q) = pi
            if (p != 0L && Math.abs(p) <= 100) {
                val top = if (Math.abs(p) == 1L) "π" else Math.abs(p).toString() + "π"
                return sign(p) + top + (if (q == 1L) "" else "/$q")
            }
        }
        return radical(x)
    }

    /** The value as a plain fraction p/q (q up to 10000), or null when it has none. */
    fun rational(value: BigDecimal): Pair<Long, Long>? {
        val x = value.toDouble()
        if (x.isNaN() || x.isInfinite() || x == 0.0 || Math.abs(x) > 1e9) return null
        return approx(x, MAX_DENOMINATOR)
    }

    private val ROOTS = listOf(2L, 3L, 5L, 6L, 7L, 10L, 11L, 13L, 14L, 15L)

    private fun squareFree(n: Long): Pair<Long, Long> {
        var v = n
        var out = 1L
        var p = 2L
        while (p * p <= v) { while (v % (p * p) == 0L) { v /= p * p; out *= p }; p++ }
        return out to v
    }

    /** Exact forms with a square root: k√n/m, and (a + b√n)/c with small whole numbers. */
    private fun radical(x: Double): String? {
        if (Math.abs(x) > 1e6) return null
        // k * sqrt(n) / m from the square of the value
        approx(x * x, MAX_DENOMINATOR)?.let { (p, q) ->
            if (p > 0 && q > 0 && p.toDouble() * q.toDouble() < 1e12) {
                val (s, r) = squareFree(p * q)
                if (r > 1L) {
                    val g = gcd(s, q)
                    val top = s / g
                    val bottom = q / g
                    return sign(if (x < 0) -1 else 1) + (if (top == 1L) "" else top.toString()) + "√" + r + (if (bottom == 1L) "" else "/$bottom")
                }
            }
        }
        for (n in ROOTS) {
            val rt = Math.sqrt(n.toDouble())
            for (c in 1..6) for (b in -6..6) {
                if (b == 0) continue
                val a = x * c - b * rt
                val ra = Math.rint(a)
                if (Math.abs(a - ra) < 1e-10 && ra != 0.0 && Math.abs(ra) <= 30) {
                    val aa = ra.toLong()
                    val bAbs = Math.abs(b)
                    val radicalText = (if (bAbs == 1) "" else bAbs.toString()) + "√" + n
                    val body = aa.toString().replace('-', '−') + (if (b < 0) " − " else " + ") + radicalText
                    return if (c == 1) body else "($body)/$c"
                }
            }
        }
        return null
    }

    private fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)

    private fun sign(p: Long) = if (p < 0) "−" else ""

    /** Continued fraction approximation of [x] with a denominator up to [maxDen]; null when none is close enough. */
    private fun approx(x: Double, maxDen: Long): Pair<Long, Long>? {
        var num0 = 0L
        var den0 = 1L
        var num1 = 1L
        var den1 = 0L
        var y = x
        for (step in 0 until 40) {
            val a = Math.floor(y).toLong()
            val num2 = a * num1 + num0
            val den2 = a * den1 + den0
            if (den2 > maxDen || Math.abs(num2) > 1_000_000_000_000L) return null
            num0 = num1; den0 = den1
            num1 = num2; den1 = den2
            if (Math.abs(x - num1.toDouble() / den1.toDouble()) <= 1e-12 * Math.abs(x)) return num1 to den1
            val frac = y - a
            if (frac < 1e-15) return null
            y = 1.0 / frac
        }
        return null
    }
}

/** Recurring decimals: 1/6 = 0.1666… is written as the pair ("0.1", "6"), the second part gets an overline on the screen. */
object RecurringDecimal {
    private const val MAX_PERIOD = 20
    private const val MAX_DIGITS = 60

    /** Non-repeating part (with the sign, the whole part and the point) and the repeating digits; null when the decimal ends or the period is long. */
    fun of(value: BigDecimal): Pair<String, String>? {
        val (p, q) = Fraction.rational(value) ?: return null
        if (q == 1L) return null
        val whole = Math.abs(p) / q
        var rest = Math.abs(p) % q
        if (rest == 0L) return null
        val digits = StringBuilder()
        val seen = HashMap<Long, Int>()
        var start = -1
        while (rest != 0L && digits.length < MAX_DIGITS) {
            val at = seen[rest]
            if (at != null) { start = at; break }
            seen[rest] = digits.length
            rest *= 10
            digits.append((rest / q).toInt())
            rest %= q
        }
        if (start < 0) return null
        val period = digits.length - start
        if (period > MAX_PERIOD) return null
        val sign = if (p < 0) "\u2212" else ""
        return (sign + whole + "." + digits.substring(0, start)) to digits.substring(start)
    }
}
