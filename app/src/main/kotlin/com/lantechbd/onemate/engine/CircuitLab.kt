package com.lantechbd.onemate.engine

/**
 * v0.1.247: the standard "Circuit Lab" chain used on every component page:
 * mains -> fuse -> transformer -> bridge rectifier -> filter capacitor -> inductor -> resistor -> relay -> lamp.
 * Ordinary textbook formulas only; the ripple and the transformer current are approximate and the page says so.
 */
class LabInput(
    val mainsV: Double,
    val secV: Double,
    val xfVa: Double,
    val bridgeDrop: Double,
    val bridgeA: Double,
    val capUf: Double,
    val capRatingV: Double,
    val indMh: Double,
    val indRatingA: Double,
    val resOhm: Double,
    val resRatingW: Double,
    val relayA: Double,
    val fuseA: Double,
    val lampV: Double,
    val lampW: Double,
)

class LabOutput(
    val lampVolts: Double,
    val amps: Double,
    val lampWatts: Double,
    val rippleVolts: Double,
    val dcVolts: Double,
    /** Load of each part as a fraction of its rating: fuse, transformer, bridge, capacitor, inductor, resistor, relay, lamp. */
    val loads: List<Double>,
)

object CircuitLab {
    /** Mains frequency after full-wave rectification, in hertz. */
    private const val RIPPLE_HZ = 100.0

    fun solve(i: LabInput): LabOutput? {
        val bad = listOf(i.mainsV, i.secV, i.xfVa, i.bridgeA, i.capUf, i.capRatingV, i.indMh, i.indRatingA, i.resOhm, i.resRatingW, i.relayA, i.fuseA, i.lampV, i.lampW)
        if (bad.any { it.isNaN() || it.isInfinite() || it <= 0.0 } || i.bridgeDrop.isNaN() || i.bridgeDrop < 0.0) return null
        val peak = i.secV * Math.sqrt(2.0) - i.bridgeDrop
        if (peak <= 0.0) return null
        val lampOhm = i.lampV * i.lampV / i.lampW
        val total = i.resOhm + lampOhm
        val cap = i.capUf * 1e-6
        // The capacitor sags by about I / (f x C) between the peaks; a few rounds settle the average
        var amps = peak / total
        var ripple = 0.0
        var dc = peak
        for (n in 0 until 30) {
            ripple = amps / (RIPPLE_HZ * cap)
            dc = Math.max(0.0, peak - ripple / 2.0)
            amps = dc / total
        }
        val lampVolts = amps * lampOhm
        val lampWatts = lampVolts * lampVolts / lampOhm
        // A coil after the capacitor cuts what is left of the ripple (second order low-pass)
        val w = 2.0 * Math.PI * RIPPLE_HZ
        val x = w * w * (i.indMh * 1e-3) * cap
        val cut = if (x > 1.5) 1.0 / (x - 1.0) else 1.0
        val rippleOut = ripple * cut * (lampOhm / total)
        // About 1.8 times the DC current flows in the secondary of a transformer feeding a capacitor filter
        val secondaryA = 1.8 * amps
        val va = i.secV * secondaryA
        val primaryA = va / i.mainsV
        val loads = listOf(
            primaryA / i.fuseA,
            va / i.xfVa,
            amps / i.bridgeA,
            peak / i.capRatingV,
            amps / i.indRatingA,
            amps * amps * i.resOhm / i.resRatingW,
            amps / i.relayA,
            lampWatts / i.lampW,
        )
        return LabOutput(lampVolts, amps, lampWatts, rippleOut, dc, loads)
    }
}
