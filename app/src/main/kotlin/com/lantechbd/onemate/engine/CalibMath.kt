package com.lantechbd.onemate.engine

/** Maths for the calibration of the Measure tool: the factor kept from the last checks, and the zero of the tilt sensor. */
object CalibMath {
    /** The middle value of [values]; for an even count the mean of the two middle ones. Null for an empty list. */
    fun median(values: List<Double>): Double? {
        if (values.isEmpty()) return null
        val s = values.sorted()
        val m = s.size / 2
        return if (s.size % 2 == 1) s[m] else (s[m - 1] + s[m]) / 2.0
    }

    /** The checks kept after adding [value]: only the last [max], and only values inside 0.5..2 (others are wrong readings). */
    fun addSample(old: List<Double>, value: Double, max: Int = 5): List<Double> {
        if (value.isNaN() || value !in 0.5..2.0) return old
        return (old + value).takeLast(max)
    }

    /** A length in the unit named [unit] (mm, cm or in) written in millimetres, or null for an unknown unit. */
    fun toMm(value: Double, unit: String): Double? = when (unit) {
        "mm" -> value
        "cm" -> value * 10.0
        "in" -> value * 25.4
        else -> null
    }

    /**
     * Zero error of the tilt sensor from two sightings of a vertical wall: the back of the phone against the wall ([first])
     * and then its screen against the wall ([second]). The error shows with opposite signs, so half the difference is it.
     */
    fun wallZero(first: Double, second: Double): Double = (first - second) / 2.0

    /** A reading with the zero error taken off. */
    fun corrected(raw: Double, zero: Double): Double = raw - zero
}
