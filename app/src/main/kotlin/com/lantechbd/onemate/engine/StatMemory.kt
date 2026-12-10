package com.lantechbd.onemate.engine

import java.math.BigDecimal

/**
 * The data typed in the Statistics tool, kept while the app is open: the tool shows it again, and the statistics keys of the
 * Scientific keyboard (n, Σx, x̄ ...) read their values from it.
 */
object StatMemory {
    /** Table texts of the one-variable data (value, frequency) and of the pair data (x, y). */
    var oneCells: List<Pair<String, String>> = emptyList()
    var pairCells: List<Pair<String, String>> = emptyList()

    /** Parsed numbers: values with their frequencies, and x with y. */
    var oneX: List<Double> = emptyList()
    var oneF: List<Double> = emptyList()
    var pairX: List<Double> = emptyList()
    var pairY: List<Double> = emptyList()

    /** True when the pair table was shown last. */
    var pairedLast: Boolean = false

    /** Value of one statistics key, or null while there is not enough data for it. */
    fun value(name: String): BigDecimal? {
        if (name == "Σy" || name == "Σy²" || name == "Σxy" || name == "ȳ") {
            if (pairX.isEmpty()) return null
            val d = when (name) {
                "Σy" -> pairY.sum()
                "Σy²" -> pairY.sumOf { it * it }
                "Σxy" -> pairX.indices.sumOf { pairX[it] * pairY[it] }
                else -> pairY.sum() / pairY.size
            }
            return Statistics.clean(d)
        }
        val usePairs = if (pairedLast) pairX.isNotEmpty() else oneX.isEmpty()
        val x = if (usePairs) pairX else oneX
        val f = if (usePairs) List(pairX.size) { 1.0 } else oneF
        val n = f.sum()
        if (x.isEmpty() || n <= 0.0) return null
        val sum = x.indices.sumOf { x[it] * f[it] }
        val mean = sum / n
        val ss = x.indices.sumOf { f[it] * (x[it] - mean) * (x[it] - mean) }
        val d = when (name) {
            "n" -> n
            "Σx" -> sum
            "Σx²" -> x.indices.sumOf { x[it] * x[it] * f[it] }
            "x̄" -> mean
            "σx" -> Math.sqrt(ss / n)
            "sx" -> if (n > 1.0) Math.sqrt(ss / (n - 1.0)) else return null
            "minX" -> x.min()
            "maxX" -> x.max()
            else -> return null
        }
        return Statistics.clean(d)
    }
}
