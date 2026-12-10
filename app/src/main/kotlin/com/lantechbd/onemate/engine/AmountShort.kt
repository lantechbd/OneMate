package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.MathContext

/** Writes a very long total short, so it fits a small button. */
object AmountShort {
    private const val SUPER = "\u2070\u00B9\u00B2\u00B3\u2074\u2075\u2076\u2077\u2078\u2079"

    /** A total with ten or more digits becomes three digits and a power of ten (8.9 x 10^18); smaller totals and non-numbers stay as they are. */
    fun compact(text: String): String {
        val value = text.replace(",", "").trim().toBigDecimalOrNull() ?: return text
        if (value.abs() < BigDecimal("1000000000")) return text
        val r = value.round(MathContext(3))
        val digits = r.unscaledValue().abs().toString().trimEnd('0').ifEmpty { "0" }
        val exponent = r.precision() - r.scale() - 1
        val mantissa = digits.take(1) + (if (digits.length > 1) "." + digits.drop(1) else "")
        val power = exponent.toString().map { SUPER[it - '0'] }.joinToString("")
        return (if (r.signum() < 0) "\u2212" else "") + mantissa + " \u00D7 10" + power
    }
}
