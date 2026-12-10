package com.lantechbd.onemate.engine

import java.math.BigDecimal

/** A complex number with double parts. */
data class Cx(val re: Double, val im: Double) {
    operator fun plus(o: Cx) = Cx(re + o.re, im + o.im)
    operator fun minus(o: Cx) = Cx(re - o.re, im - o.im)
    operator fun times(o: Cx) = Cx(re * o.re - im * o.im, re * o.im + im * o.re)
    val abs: Double get() = Math.hypot(re, im)
    val arg: Double get() = Math.atan2(im, re)
}

/** Operations of the Complex tool. Angles are given and shown in the unit [angle] (0 degrees, 1 radians, 2 gradians). */
object ComplexOps {
    private fun toRad(x: Double, angle: Int): Double = when (angle) { 0 -> Math.toRadians(x); 2 -> Math.toRadians(x * 0.9); else -> x }
    private fun fromRad(x: Double, angle: Int): Double = when (angle) { 0 -> Math.toDegrees(x); 2 -> Math.toDegrees(x) / 0.9; else -> x }

    private fun polar(r: Double, rad: Double) = Cx(r * Math.cos(rad), r * Math.sin(rad))

    /** Parts that are only rounding noise next to the other part become exactly zero. */
    private fun tidy(z: Cx): Cx {
        val scale = Math.max(Math.abs(z.re), Math.abs(z.im))
        return Cx(ToolFmt.snap(z.re, scale), ToolFmt.snap(z.im, scale))
    }

    private fun num(d: Double): BigDecimal = ToolFmt.fromDouble(d)

    /** "a + bi" as text (a lone 1 before i and a zero part are left out). */
    fun text(z0: Cx): String {
        val z = tidy(z0)
        val re = num(z.re)
        val im = num(Math.abs(z.im))
        val imText = (if (im.compareTo(BigDecimal.ONE) == 0) "" else ToolFmt.text(im)) + "i"
        return when {
            z.im == 0.0 -> ToolFmt.text(re)
            z.re == 0.0 -> (if (z.im < 0) "${ToolFmt.MINUS}" else "") + imText
            else -> ToolFmt.text(re) + (if (z.im < 0) " ${ToolFmt.MINUS} " else " + ") + imText
        }
    }

    /** The answer lines for one complex number: written out, real part, imaginary part, length and angle. */
    private fun rowsOf(z0: Cx, angle: Int, name: String = "z"): List<EqRow> {
        val z = tidy(z0)
        val arg = fromRad(z.arg, angle)
        val argClean = if (Math.abs(arg) < 1e-12) 0.0 else arg
        return listOf(
            ToolFmt.note(name, text(z)),
            ToolFmt.row("Re", num(z.re)),
            ToolFmt.row("Im", num(z.im)),
            ToolFmt.row("|z|", num(z.abs)),
            ToolFmt.row("arg", num(argClean)),
        )
    }

    private fun result(z: Cx, angle: Int, name: String = "z") = EqResult(rowsOf(z, angle, name), null)

    private fun fail(note: String) = EqResult(emptyList(), note)

    /**
     * [kind]: 0 z₁+z₂, 1 z₁−z₂, 2 z₁×z₂, 3 z₁÷z₂, 4 zⁿ, 5 ⁿ√z (all n roots), 6 conjugate and 1/z,
     * 7 eᶻ, 8 ln z, 9 r∠θ to a+bi. [v] holds the numbers typed in the boxes of the kind.
     */
    fun solve(kind: Int, v: List<BigDecimal>, angle: Int): EqResult {
        val d = v.map { it.toDouble() }
        return when (kind) {
            0 -> result(Cx(d[0], d[1]) + Cx(d[2], d[3]), angle)
            1 -> result(Cx(d[0], d[1]) - Cx(d[2], d[3]), angle)
            2 -> result(Cx(d[0], d[1]) * Cx(d[2], d[3]), angle)
            3 -> {
                val den = d[2] * d[2] + d[3] * d[3]
                if (den == 0.0) return fail("Cannot divide by zero")
                val z = Cx(d[0], d[1]) * Cx(d[2], -d[3])
                result(Cx(z.re / den, z.im / den), angle)
            }
            4 -> power(Cx(d[0], d[1]), d[2], angle)
            5 -> roots(Cx(d[0], d[1]), d[2], angle)
            6 -> {
                val z = Cx(d[0], d[1])
                val den = z.re * z.re + z.im * z.im
                val rows = ArrayList<EqRow>()
                rows.add(ToolFmt.note("conj", text(Cx(z.re, -z.im))))
                if (den != 0.0) rows.add(ToolFmt.note("1/z", text(Cx(z.re / den, -z.im / den))))
                rows.addAll(rowsOf(z, angle))
                EqResult(rows, null)
            }
            7 -> {
                val m = Math.exp(d[0])
                result(Cx(m * Math.cos(d[1]), m * Math.sin(d[1])), angle, "eᶻ")
            }
            8 -> {
                val z = Cx(d[0], d[1])
                if (z.abs == 0.0) return fail("ln 0 is undefined")
                result(Cx(Math.log(z.abs), z.arg), angle, "ln z")
            }
            else -> result(polar(d[0], toRad(d[1], angle)), angle)
        }
    }

    private fun power(z: Cx, n: Double, angle: Int): EqResult {
        if (z.abs == 0.0) return if (n > 0) result(Cx(0.0, 0.0), angle) else fail("Cannot divide by zero")
        // A whole power is a repeated product, so (1+i)² is exactly 2i
        if (n == Math.rint(n) && Math.abs(n) <= 64) {
            var out = Cx(1.0, 0.0)
            repeat(Math.abs(n).toInt()) { out = out * z }
            if (n < 0) {
                val den = out.re * out.re + out.im * out.im
                out = Cx(out.re / den, -out.im / den)
            }
            return result(out, angle)
        }
        val r = Math.pow(z.abs, n)
        return result(polar(r, z.arg * n), angle)
    }

    /** All n roots of z (n from 2 to 12). */
    private fun roots(z: Cx, n: Double, angle: Int): EqResult {
        if (n != Math.rint(n) || n < 2 || n > 12) return fail("n must be a whole number from 2 to 12")
        val count = n.toInt()
        val r = Math.pow(z.abs, 1.0 / count)
        val rows = ArrayList<EqRow>()
        for (k in 0 until count) {
            val t = polar(r, (z.arg + 2.0 * Math.PI * k) / count)
            rows.add(ToolFmt.note("z${subscript(k + 1)}", text(t)))
        }
        return EqResult(rows, null)
    }

    private fun subscript(n: Int): String = n.toString().map { "₀₁₂₃₄₅₆₇₈₉"[it - '0'] }.joinToString("")
}
