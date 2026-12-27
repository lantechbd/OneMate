package com.lantechbd.onemate.ui

/**
 * v0.1.445: a unit menu for every value box whose label ends in a plain unit ("weight kg", "height cm", "water L").
 * The number typed in another unit is turned into the label's unit before the formula sees it, so no formula changes.
 */
internal object AutoUnits {
    /** [label] without its unit, the units to choose from (name to factor into the label's unit) and the label's unit. */
    data class Found(val label: String, val options: List<Pair<String, String>>, val start: Int)

    private val SUFFIX = Regex("^(.*\\S)\\s+(kg|g|cm|mm|m|L|mL)$")

    private val TABLE: Map<String, List<Pair<String, String>>> = mapOf(
        "kg" to listOf("g" to "0.001", "kg" to "1", "lb" to "0.45359237", "oz" to "0.028349523125"),
        "g" to listOf("mg" to "0.001", "g" to "1", "kg" to "1000", "oz" to "28.349523125", "lb" to "453.59237"),
        "cm" to listOf("mm" to "0.1", "cm" to "1", "m" to "100", "in" to "2.54", "ft" to "30.48"),
        "mm" to listOf("mm" to "1", "cm" to "10", "m" to "1000", "in" to "25.4"),
        "m" to listOf("mm" to "0.001", "cm" to "0.01", "m" to "1", "km" to "1000", "in" to "0.0254", "ft" to "0.3048"),
        "L" to listOf("mL" to "0.001", "L" to "1", "gal (US)" to "3.785411784"),
        "mL" to listOf("mL" to "1", "L" to "1000", "fl oz" to "29.5735295625"),
    )

    fun of(label: String): Found? {
        val m = SUFFIX.find(label.trim()) ?: return null
        val unit = m.groupValues[2]
        val options = TABLE[unit] ?: return null
        return Found(m.groupValues[1], options, options.indexOfFirst { it.first == unit }.coerceAtLeast(0))
    }
}
