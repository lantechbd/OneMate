package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Small display helpers: text size bars and showing as many decimals as the screen can hold. */
object DisplayTuning {
    /** Never show more significant digits than this; further digits of double-based functions would be noise. */
    private const val MOST_DIGITS = 15
    private val PLAIN = Regex("[-−]?\\d+(\\.\\d+)?")

    /** Size factor of the big result: 0 % = 0.7, 50 % = 1 (standard), 100 % = 1.3. */
    fun resultSizeFactor(percent: Float): Float = 0.7f + percent.coerceIn(0f, 100f) * 0.006f

    /** Size factor of the sideways Scientific key names: 0 % = 0.8, 50 % = 1 (standard), 100 % = 1.5. */
    fun keyTextFactor(percent: Float): Float {
        val p = percent.coerceIn(0f, 100f)
        return if (p <= 50f) 0.8f + p / 50f * 0.2f else 1f + (p - 50f) / 50f * 0.5f
    }

    private val VARIABLE_A = Regex("A(?!ns)")

    /** True when an expression uses the variable A (the A of "Ans" does not count). */
    fun usesVariableA(expr: String): Boolean = VARIABLE_A.containsMatchIn(expr)

    /** The graph's A slider runs from -10 to 10 in steps of 0.1. */
    fun sliderValue(fraction: Float): Double = Math.round((fraction.coerceIn(0f, 1f) * 20.0 - 10.0) * 10.0) / 10.0

    fun sliderFraction(value: Double): Float = ((value + 10.0) / 20.0).toFloat().coerceIn(0f, 1f)

    /**
     * [shown] is the result written with the "Shown digits" setting and [value] the exact result. When the line holds
     * [capacity] characters and there is room, more decimals are added. The whole-number part is always complete and
     * the text never gets shorter than [shown]; other writings (E notation, letters) are returned unchanged.
     */
    fun fitDecimals(shown: String, value: BigDecimal, capacity: Int): String {
        if (!PLAIN.matches(shown) || value.signum() == 0) return shown
        val minus = value.signum() < 0
        val size = value.abs()
        // Digits before the point (zero or negative for values below 1)
        val magnitude = size.precision() - size.scale()
        val wholeLength = magnitude.coerceAtLeast(1)
        if (wholeLength >= MOST_DIGITS) return shown
        val places = capacity - (if (minus) 1 else 0) - wholeLength - 1
        if (places <= 0) return shown
        val wider = size.setScale(places, RoundingMode.HALF_UP)
        if (wider.signum() == 0) return shown
        val text = wider.round(MathContext(MOST_DIGITS, RoundingMode.HALF_UP)).stripTrailingZeros().toPlainString()
        val sign = if (!minus) "" else if (shown.startsWith("−")) "−" else "-"
        val result = sign + text
        return if (result.length > shown.length && result.length <= capacity) result else shown
    }
}
