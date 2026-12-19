package com.lantechbd.onemate.engine

/**
 * v0.1.347: the maximum demand of a house from its rows of appliances, by the method of a country.
 * The methods are short summaries of the rules (USA: NEC dwelling optional method, UK: BS 7671 style, Australia: AS/NZS 3000
 * Table C1 for a single dwelling), not the text of the codes. Power factor is taken as 1 (watts count as VA).
 */
object HouseDemand {
    const val USA = 0
    const val UK = 1
    const val AUS = 2
    const val OWN = 3

    /** Kinds of a row: 0 other, 1 lights, 2 sockets, 3 cooking / laundry, 4 AC / heater, 5 storage water heater, 6 motor. */
    const val KINDS = 7

    /** One row: [count] appliances of [unitWatts] each. */
    class Row(val kind: Int, val count: Double, val unitWatts: Double) {
        val total: Double get() = count * unitWatts
    }

    /** The current of the Australian lighting group: 3 A for 1 to 20 points, then 2 A for each further 20 points or part. */
    fun ausLightingAmps(points: Double): Double =
        if (points <= 0.0) 0.0 else 3.0 + (if (points > 20.0) 2.0 * Math.ceil((points - 20.0) / 20.0) else 0.0)

    /** The current of the Australian socket group: 10 A for 1 to 20 points, then 5 A for each further 20 points or part. */
    fun ausSocketAmps(points: Double): Double =
        if (points <= 0.0) 0.0 else 10.0 + (if (points > 20.0) 5.0 * Math.ceil((points - 20.0) / 20.0) else 0.0)

    /** The maximum demand in watts. [ownPercent] is used by [OWN] only. */
    fun demandWatts(method: Int, rows: List<Row>, volts: Double, ownPercent: Double): Double {
        val connected = rows.sumOf { it.total }
        return when (method) {
            USA -> {
                // First 10 kVA at 100 %, the rest at 40 %; air conditioners and heaters are added at 100 %
                val hvac = rows.filter { it.kind == 4 }.sumOf { it.total }
                val general = connected - hvac
                Math.min(general, 10000.0) + 0.4 * Math.max(general - 10000.0, 0.0) + hvac
            }
            UK -> {
                // The biggest load at 100 %, every other at 40 % (each row is taken as one circuit)
                val totals = rows.map { it.total }.sortedDescending()
                if (totals.isEmpty()) 0.0 else totals[0] + 0.4 * totals.drop(1).sum()
            }
            AUS -> if (volts <= 0.0) 0.0 else {
                var amps = ausLightingAmps(rows.filter { it.kind == 1 }.sumOf { it.count }) + ausSocketAmps(rows.filter { it.kind == 2 }.sumOf { it.count })
                for (r in rows) {
                    val a = r.total / volts
                    amps += when (r.kind) {
                        3 -> 0.5 * a
                        4 -> 0.75 * a
                        5, 6 -> a
                        // Other appliances of 5 A or less are not counted; bigger ones are taken in full (safe side)
                        0 -> if (r.unitWatts / volts <= 5.0) 0.0 else a
                        else -> 0.0
                    }
                }
                amps * volts
            }
            else -> connected * ownPercent.coerceIn(0.0, 100.0) / 100.0
        }
    }
}
