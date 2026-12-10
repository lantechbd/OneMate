package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.MathContext

/** Shared number formatting of the tools: 12 significant digits, display minus, answer rows. */
object ToolFmt {
    private val MC12 = MathContext(12)
    const val MINUS = '−'

    /** A value rounded to 12 significant digits (zero stays a plain zero). */
    fun clean(x: BigDecimal): BigDecimal = if (x.signum() == 0) BigDecimal.ZERO else x.round(MC12).stripTrailingZeros()

    /** A value rounded to [digits] significant digits. */
    fun clean(x: BigDecimal, digits: Int): BigDecimal =
        if (x.signum() == 0) BigDecimal.ZERO else x.round(MathContext(digits)).stripTrailingZeros()

    /** A double as a clean value; NaN and infinity are a math error. */
    fun fromDouble(d: Double, digits: Int = 12): BigDecimal {
        if (d.isNaN() || d.isInfinite()) throw ArithmeticException("Math error")
        if (d == 0.0) return BigDecimal.ZERO
        return BigDecimal(d).round(MathContext(digits)).stripTrailingZeros()
    }

    /** A double next to zero (rounding noise) becomes exactly zero when it is tiny against [scale]. */
    fun snap(d: Double, scale: Double): Double = if (Math.abs(d) <= Math.abs(scale) * 1e-12) 0.0 else d

    /** Text of a value for the display. */
    fun text(x: BigDecimal): String = NumberFormat.format(clean(x), true).replace('-', MINUS)

    /** An answer line with a real number that can be reused in the calculator. */
    fun row(label: String, x: BigDecimal): EqRow {
        val c = clean(x)
        return EqRow(label, NumberFormat.format(c, true).replace('-', MINUS), c.toExpressionText())
    }

    fun row(label: String, d: Double, digits: Int = 12): EqRow = row(label, fromDouble(d, digits))

    /** An answer line that is only text. */
    fun note(label: String, text: String): EqRow = EqRow(label, text, null)
}
