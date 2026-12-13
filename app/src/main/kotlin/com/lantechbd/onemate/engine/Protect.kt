package com.lantechbd.onemate.engine

/**
 * v0.1.251: careful general choices of protection devices and of a UPS / IPS with its battery.
 * Every number is a typical standard size, not a rule of a local code.
 */
object Protect {
    private val MCBS = doubleArrayOf(6.0, 10.0, 16.0, 20.0, 25.0, 32.0, 40.0, 50.0, 63.0, 80.0, 100.0, 125.0)
    private val RCDS = doubleArrayOf(25.0, 40.0, 63.0, 80.0, 100.0)
    private val MCCBS = doubleArrayOf(160.0, 200.0, 250.0, 400.0, 630.0, 800.0, 1000.0, 1250.0, 1600.0)
    private val UPS_VA = doubleArrayOf(500.0, 650.0, 850.0, 1000.0, 1200.0, 1500.0, 2000.0, 3000.0, 5000.0, 10000.0)
    private val BATTERIES = doubleArrayOf(7.0, 9.0, 12.0, 20.0, 26.0, 40.0, 65.0, 80.0, 100.0, 120.0, 150.0, 200.0, 250.0, 300.0)

    /** Line current of [watts] on a three-phase supply of [volts] line voltage (power factor 1). */
    fun threePhaseAmps(watts: Double, volts: Double): Double = watts / (Math.sqrt(3.0) * volts)

    /** The MCB for [current]: first standard size of at least 1.25 times the current, NaN when above the list. */
    fun mcb(current: Double): Double = MCBS.firstOrNull { it >= current * 1.25 } ?: Double.NaN

    /** The RCD rating for an MCB of [mcb] amps: the first standard RCD size not below it. */
    fun rcd(mcb: Double): Double = RCDS.firstOrNull { it >= mcb } ?: Double.NaN

    /** The MCCB for [current] when it is above the MCB range, else NaN. */
    fun mccb(current: Double): Double = MCCBS.firstOrNull { it >= current * 1.25 } ?: Double.NaN

    /** True when the current is above what an MCB covers, so a moulded-case breaker is needed. */
    fun needsMccb(current: Double): Boolean = current * 1.25 > 125.0

    class Ups(
        val needVa: Double, val goodVa: Double, val systemVolts: Int, val batteryMinAh: Double, val batteryGoodAh: Double,
        val whNeeded: Double, val runHours: Double, val chargerAmps: Double, val batteryAmps: Double, val tooBig: Boolean,
    )

    /**
     * UPS / IPS and battery for a load of [watts] with power factor [pf], run for [hours] on the battery.
     * Inverter loss 15 percent; use of the battery down to 50 percent for lead-acid and 80 percent for lithium.
     */
    fun ups(watts: Double, pf: Double, hours: Double, lithium: Boolean): Ups? {
        if (watts.isNaN() || watts <= 0.0 || pf <= 0.0 || hours <= 0.0) return null
        val need = watts / pf
        val good = UPS_VA.firstOrNull { it >= need * 1.25 }
        val va = good ?: UPS_VA.last()
        val volts = if (va <= 1000.0) 12 else if (va <= 2000.0) 24 else 48
        val dod = if (lithium) 0.8 else 0.5
        val wh = watts * hours / 0.85
        val minAh = wh / dod / volts
        val goodAh = BATTERIES.firstOrNull { it >= minAh * 1.1 }
        val ah = goodAh ?: BATTERIES.last()
        val run = ah * volts * dod * 0.85 / watts
        val charger = ah * (if (lithium) 0.2 else 0.1)
        val battAmps = watts / (volts * 0.85)
        return Ups(need, va, volts, minAh, ah, wh, run, charger, battAmps, good == null || goodAh == null)
    }
}
