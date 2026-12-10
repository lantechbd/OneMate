package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * How results are written (Scientific mode): [mode] 0 = Norm (automatic), 1 = Fix (a fixed number of decimal places),
 * 2 = Sci (a fixed number of significant digits, always with an exponent). [si] writes the exponent as an SI prefix
 * letter (12.5k instead of 12.5E+3) in Norm mode.
 */
data class DisplayFmt(val mode: Int = 0, val digits: Int = 0, val si: Boolean = false) {
    companion object {
        const val NORM = 0
        const val FIX = 1
        const val SCI = 2
        val DEFAULT = DisplayFmt()
    }
}

/** Formats BigDecimal results for the display. */
object NumberFormat {
    /** Significant digits shown for a result (the settings page sets it; 30 keeps the full precision, e.g. in tests). */
    @Volatile var displayDigits: Int = 30
    private val DISPLAY_MC: MathContext get() = MathContext(displayDigits.coerceIn(6, 30))

    /** SI prefix letter for an engineering exponent (a multiple of three), or null when there is none. */
    fun siSymbol(exp: Int): String? = when (exp) {
        3 -> "k"; 6 -> "M"; 9 -> "G"; 12 -> "T"
        -3 -> "m"; -6 -> "µ"; -9 -> "n"; -12 -> "p"; -15 -> "f"
        else -> null
    }

    /** [compact] is used by the Scientific mode: very large and very small values switch to E notation earlier. */
    fun format(value: BigDecimal, compact: Boolean = false, engineering: Boolean = false): String =
        format(value, compact, engineering, DisplayFmt.DEFAULT)

    /** Same as above, with the Fix / Sci / SI choices of the Scientific mode. */
    fun format(value: BigDecimal, compact: Boolean, engineering: Boolean, fmt: DisplayFmt): String {
        if (fmt.mode == DisplayFmt.FIX) return fixed(value, fmt.digits.coerceIn(0, 9))
        if (fmt.mode == DisplayFmt.SCI) return scientific(value, fmt.digits.coerceIn(1, 10))
        if (value.signum() == 0) return "0"
        val rounded = value.round(DISPLAY_MC).stripTrailingZeros()
        val exponent = rounded.precision() - rounded.scale() - 1
        if (engineering || fmt.si) {
            // Engineering notation: the exponent is a multiple of three (12.5E+3, or 12.5k with SI letters)
            val engExp = Math.floorDiv(exponent, 3) * 3
            if (engExp != 0) {
                val mantissa = rounded.movePointLeft(engExp).stripTrailingZeros().toPlainString()
                val letter = if (fmt.si) siSymbol(engExp) else null
                if (letter != null) return mantissa + letter
                return mantissa + "E" + (if (engExp < 0) "-" else "+") + Math.abs(engExp)
            }
            return rounded.toPlainString()
        }
        val big = if (compact) 15 else 30
        val small = if (compact) -7 else -20
        if (exponent >= big || exponent <= small) {
            val digits = rounded.unscaledValue().abs().toString()
            val mantissa = if (digits.length > 1) digits[0] + "." + digits.substring(1) else digits
            val sign = if (rounded.signum() < 0) "-" else ""
            val expSign = if (exponent < 0) "-" else "+"
            return sign + mantissa + "E" + expSign + Math.abs(exponent)
        }
        return rounded.toPlainString()
    }

    /** Fix: exactly [places] digits after the decimal point (2 -> 3.10). */
    private fun fixed(value: BigDecimal, places: Int): String =
        value.round(DISPLAY_MC).setScale(places, RoundingMode.HALF_UP).toPlainString()

    /** Sci: [digits] significant digits and an exponent (3 -> 1.23E+4). */
    private fun scientific(value: BigDecimal, digits: Int): String {
        if (value.signum() == 0) return "0"
        val r = value.round(MathContext(digits, RoundingMode.HALF_UP))
        val exponent = r.precision() - r.scale() - 1
        var digitText = r.unscaledValue().abs().toString()
        // The rounding may have left fewer digits (trailing zeros dropped by BigDecimal); pad them back
        if (digitText.length < digits) digitText += "0".repeat(digits - digitText.length)
        digitText = digitText.take(digits)
        val mantissa = if (digits > 1) digitText[0] + "." + digitText.substring(1) else digitText
        val sign = if (r.signum() < 0) "-" else ""
        return sign + mantissa + "E" + (if (exponent < 0) "-" else "+") + Math.abs(exponent)
    }
}

/** Plain (non-scientific) text of a value for re-use inside an expression; uses the display minus. */
fun BigDecimal.toExpressionText(): String =
    round(MathContext(30)).stripTrailingZeros().toPlainString().replace('-', '−')
