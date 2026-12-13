package com.lantechbd.onemate.engine

/**
 * v0.1.250: careful "safe choice" figures for a load of [watts] and [amps]: resistor power, wire size, fuse,
 * a split into several resistors, and a supply size. The wire table is a conservative general table, not a code table.
 */
object SafeChoice {
    /** Standard wire areas in mm2 and a careful copper current in free air for each (amps). */
    private val AREAS = doubleArrayOf(0.25, 0.5, 0.75, 1.0, 1.5, 2.5, 4.0, 6.0, 10.0, 16.0, 25.0, 35.0, 50.0, 70.0, 95.0, 120.0, 150.0, 185.0, 240.0)
    private val AIR_AMPS = doubleArrayOf(1.5, 3.0, 5.0, 7.0, 10.0, 15.0, 21.0, 27.0, 38.0, 50.0, 68.0, 83.0, 100.0, 128.0, 155.0, 180.0, 205.0, 235.0, 275.0)
    /** In a conduit or a bundle the heat stays in, so the current goes down to this share. */
    const val CONDUIT_FACTOR = 0.6
    /** Aluminium carries this share of what copper of the same area carries. */
    const val ALUMINIUM_FACTOR = 0.45
    /** Resistivity in ohm mm2 per metre at 20 C. */
    const val RHO_COPPER = 0.0172
    const val RHO_ALUMINIUM = 0.0282

    private val FUSES = doubleArrayOf(0.5, 1.0, 2.0, 3.0, 5.0, 6.0, 10.0, 13.0, 15.0, 16.0, 20.0, 25.0, 30.0, 32.0, 40.0, 50.0, 63.0, 80.0, 100.0, 125.0, 160.0, 200.0, 250.0)
    private val MCBS = doubleArrayOf(6.0, 10.0, 16.0, 20.0, 25.0, 32.0, 40.0, 50.0, 63.0, 80.0, 100.0, 125.0)
    private val VAS = doubleArrayOf(10.0, 15.0, 25.0, 30.0, 50.0, 60.0, 75.0, 100.0, 150.0, 200.0, 250.0, 300.0, 400.0, 500.0, 630.0, 800.0, 1000.0, 1500.0, 2000.0, 3000.0, 5000.0)

    class Wire(val minArea: Double, val goodArea: Double, val goodAmps: Double, val tooBig: Boolean)

    /** Careful current of the wire at table index [i]. */
    fun amps(i: Int, aluminium: Boolean, conduit: Boolean): Double =
        AIR_AMPS[i] * (if (aluminium) ALUMINIUM_FACTOR else 1.0) * (if (conduit) CONDUIT_FACTOR else 1.0)

    /** Index of the smallest wire that carries at least [need] amps, or -1 when the table ends before. */
    private fun firstCarrying(need: Double, aluminium: Boolean, conduit: Boolean): Int {
        for (i in AREAS.indices) if (amps(i, aluminium, conduit) >= need) return i
        return -1
    }

    /**
     * The wire for [current] amps: the smallest wire that carries the current (min) and the smallest that carries 2.5 times
     * of it (good). [dropAreaNeed] is the least area that keeps the voltage drop, 0 when no length is given.
     */
    fun wire(current: Double, aluminium: Boolean, conduit: Boolean, dropAreaNeed: Double): Wire? {
        if (current.isNaN() || current.isInfinite() || current <= 0.0) return null
        val min = firstCarrying(current, aluminium, conduit)
        val good = firstCarrying(current * 2.5, aluminium, conduit)
        if (min < 0 || good < 0) return Wire(Double.NaN, Double.NaN, Double.NaN, true)
        var g = good
        while (g < AREAS.size - 1 && AREAS[g] < dropAreaNeed) g++
        return Wire(AREAS[min], AREAS[g], amps(g, aluminium, conduit), false)
    }

    /** The area that keeps the drop of a go-and-return run of [length] metres under [percent] of [volts]. 0 when no length. */
    fun dropAreaNeed(current: Double, length: Double, volts: Double, percent: Double, aluminium: Boolean): Double {
        if (length <= 0.0 || volts <= 0.0 || percent <= 0.0) return 0.0
        val rho = if (aluminium) RHO_ALUMINIUM else RHO_COPPER
        return current * rho * 2.0 * length / (volts * percent / 100.0)
    }

    /** Voltage drop in volts of a go-and-return run. */
    fun dropVolts(current: Double, length: Double, area: Double, aluminium: Boolean): Double =
        current * (if (aluminium) RHO_ALUMINIUM else RHO_COPPER) * 2.0 * length / area

    /** The fuse for [current]: the first standard fuse of at least 1.25 times the current. */
    fun fuse(current: Double): Double = FUSES.firstOrNull { it >= current * 1.25 } ?: Double.NaN

    /** The MCB for [current], or NaN when the first fitting one is above [wireAmps]. */
    fun mcb(current: Double, wireAmps: Double): Double {
        val m = MCBS.firstOrNull { it >= current * 1.25 } ?: return Double.NaN
        return if (m <= wireAmps) m else Double.NaN
    }

    /** First of [list] that is at least [need], else the last. */
    fun atLeast(list: List<Double>, need: Double): Double = list.firstOrNull { it >= need } ?: list.last()

    /** Supply size in VA for [watts]: the first standard size of at least 1.25 times. */
    fun supplyVa(watts: Double): Double = VAS.firstOrNull { it >= watts * 1.25 } ?: Double.NaN

    class Split(val count: Int, val eachWatts: Double, val rating: Double)

    /** Number of equal resistors in parallel and the rating of each when one resistor would be too big. Null when not needed. */
    fun split(watts: Double): Split? {
        if (watts.isNaN() || watts <= 50.0) return null
        for (rating in doubleArrayOf(100.0, 50.0, 25.0, 10.0)) {
            val n = Math.ceil(watts * 2.0 / rating).toInt().coerceAtLeast(2)
            if (n <= 10) return Split(n, watts / n, rating)
        }
        return null
    }

    /** Diameter in mm of each strand when [area] mm2 is made of [strands] equal round strands. */
    fun strandDiameter(area: Double, strands: Int): Double = Math.sqrt(4.0 * area / (Math.PI * strands))

    /** Diameter in mm of a solid wire of [area] mm2. */
    fun diameter(area: Double): Double = strandDiameter(area, 1)

    private val SWG_NAMES = listOf("7/0", "6/0", "5/0", "4/0", "3/0", "2/0", "1/0") + (1..30).map { it.toString() }
    private val SWG_INCH = doubleArrayOf(
        0.5, 0.464, 0.432, 0.4, 0.372, 0.348, 0.324,
        0.3, 0.276, 0.252, 0.232, 0.212, 0.192, 0.176, 0.16, 0.144, 0.128, 0.116, 0.104, 0.092, 0.08, 0.072, 0.064, 0.056,
        0.048, 0.04, 0.036, 0.032, 0.028, 0.024, 0.022, 0.02, 0.018, 0.0164, 0.0148, 0.0136, 0.0124,
    )

    private fun areaOfMm(d: Double) = Math.PI / 4.0 * d * d

    /** SWG name of the smallest wire whose area is at least 97 percent of [area], or "-" when out of the table. */
    fun swg(area: Double): String {
        for (i in SWG_INCH.indices.reversed()) if (areaOfMm(SWG_INCH[i] * 25.4) >= area * 0.97) return SWG_NAMES[i]
        return "-"
    }

    /** SWG name whose diameter is nearest to [mm] (used for single strands). */
    fun swgNearest(mm: Double): String {
        var best = 0
        var gap = Double.MAX_VALUE
        for (i in SWG_INCH.indices) {
            val g = Math.abs(SWG_INCH[i] * 25.4 - mm)
            if (g < gap) { gap = g; best = i }
        }
        return SWG_NAMES[best]
    }

    /** AWG name of the smallest wire whose area is at least 97 percent of [area], or "-" when out of the table. */
    fun awg(area: Double): String {
        var n = 40
        while (n >= -3) {
            val mm = 0.127 * Math.pow(92.0, (36.0 - n) / 39.0)
            if (areaOfMm(mm) >= area * 0.97) return if (n <= 0) (1 - n).toString().let { if (n == 0) "1/0" else (1 - n).toString() + "/0" } else n.toString()
            n--
        }
        return "-"
    }

    /** Circular mils (kcmil) of [area] mm2. */
    fun kcmil(area: Double): Double = area * 1.9735
}
