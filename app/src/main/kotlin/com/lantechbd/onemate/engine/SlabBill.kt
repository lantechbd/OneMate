package com.lantechbd.onemate.engine

/**
 * v0.1.349: an electricity bill by slabs (a different price for each block of units). [tos] are the upper limits of the
 * slabs in units (the first slab runs from 0 to the first limit, the next from there to the next limit); the last slab has
 * no limit. A limit that is not above the one before it gives an empty slab. Each block of units is charged at its own rate.
 */
object SlabBill {
    /** The units that fall in each slab (one more than [tos]: the last slab takes what is left). */
    fun unitsIn(units: Double, tos: List<Double>): List<Double> {
        val out = ArrayList<Double>()
        var prev = 0.0
        for (t in tos) {
            val cap = Math.max(t - prev, 0.0)
            out.add(Math.min(Math.max(units - prev, 0.0), cap))
            prev = Math.max(prev, t)
        }
        out.add(Math.max(units - prev, 0.0))
        return out
    }

    /** The bill: [rates] has one rate for each slab (the same length as the result of [unitsIn]). */
    fun bill(units: Double, tos: List<Double>, rates: List<Double>): Double {
        val u = unitsIn(units, tos)
        var sum = 0.0
        for (i in u.indices) sum += u[i] * rates.getOrElse(i) { 0.0 }
        return sum
    }
}
