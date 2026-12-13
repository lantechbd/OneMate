package com.lantechbd.onemate.engine

import java.math.BigDecimal

/**
 * v0.1.246: calculators behind the component pages of the Electronics list (diodes, transistors, MOSFETs, ICs, relays,
 * switches, connectors, protection, timing, sensors). Textbook formulas only; the notes state each rule of thumb used.
 */
object ComponentTools {
    private fun fail(n: String) = ModeFmt.fail(n)
    private fun r(l: String, d: Double) = ModeFmt.r(l, d)
    private fun text(l: String, v: String) = ModeFmt.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = v[i].toDouble()

    private val E12 = listOf(1.0, 1.2, 1.5, 1.8, 2.2, 2.7, 3.3, 3.9, 4.7, 5.6, 6.8, 8.2)
    private val FUSES = listOf(0.05, 0.1, 0.2, 0.5, 0.75, 1.0, 1.5, 2.0, 3.0, 5.0, 7.5, 10.0, 15.0, 20.0, 25.0, 30.0, 40.0, 50.0, 60.0, 80.0, 100.0)

    /** The largest E12 value that does not go above [ohms]. */
    private fun e12Below(ohms: Double): Double {
        var decade = Math.pow(10.0, Math.floor(Math.log10(ohms)))
        var best = 0.0
        for (step in 0..1) {
            for (m in E12) {
                val value = m * decade
                if (value <= ohms * 1.0000001 && value > best) best = value
            }
            decade /= 10.0
        }
        return best
    }

    /** v = supply V, series resistor Ω, diode drop V. */
    fun diode(v: List<BigDecimal>): EqResult {
        val vs = d(v, 0); val res = d(v, 1); val vd = d(v, 2)
        if (vs <= 0.0 || res <= 0.0 || vd < 0.0) return fail("Supply and resistor must be above zero and the drop not below zero")
        if (vs <= vd) return fail("The supply is not above the diode drop, so it does not conduct")
        val i = (vs - vd) / res
        return EqResult(listOf(r("current (mA)", i * 1000.0), r("diode heat (mW)", vd * i * 1000.0), r("resistor heat (mW)", i * i * res * 1000.0)),
            "Current = (supply − drop) ÷ resistor. Typical drops: signal 0.7 V, Schottky 0.3 V, red LED 2 V, white LED 3 V.")
    }

    /** v = drive V, collector current mA, gain hFE. */
    fun bjt(v: List<BigDecimal>): EqResult {
        val drive = d(v, 0); val ic = d(v, 1); val hfe = d(v, 2)
        if (drive <= 0.7) return fail("The drive voltage must be above 0.7 V")
        if (ic <= 0.0 || hfe <= 0.0) return fail("Load current and gain must be above zero")
        val ib = ic / (hfe / 10.0)
        val rb = (drive - 0.7) / (ib / 1000.0)
        return EqResult(listOf(r("base current (mA)", ib), r("base resistor (Ω)", rb), r("standard resistor, not above (Ω)", e12Below(rb)), r("transistor heat (mW)", 0.2 * ic)),
            "Rule of thumb: base current = load current ÷ (gain ÷ 10) so it switches fully on; Vbe 0.7 V, Vce(sat) about 0.2 V.")
    }

    /** v = supply V, load A, Rds(on) mΩ. */
    fun fet(v: List<BigDecimal>): EqResult {
        val vs = d(v, 0); val i = d(v, 1); val rds = d(v, 2)
        if (vs <= 0.0 || i <= 0.0 || rds <= 0.0) return fail("Supply, load current and Rds(on) must be above zero")
        val drop = i * rds / 1000.0
        return EqResult(listOf(r("voltage lost (V)", drop), r("heat (mW)", i * i * rds), r("voltage at the load (V)", Math.max(0.0, vs - drop))),
            "Heat = I² × Rds(on). Rds(on) is for the gate voltage you really use, and it can double when the part is hot.")
    }

    /** v = input V, output V (0 if the part is not a regulator), current mA. */
    fun icPower(v: List<BigDecimal>): EqResult {
        val vin = d(v, 0); val vout = d(v, 1); val i = d(v, 2)
        if (vin <= 0.0 || vout < 0.0 || i <= 0.0) return fail("Input and current must be above zero and the output not below zero")
        if (vin < vout) return fail("The input must not be below the output")
        return EqResult(listOf(r("heat in the part (mW)", (vin - vout) * i), r("input power (mW)", vin * i)),
            "A linear regulator turns (input − output) × current into heat. For a plain IC type 0 as the output: all the power is heat.")
    }

    /** v = coil V, coil Ω, load A. */
    fun relay(v: List<BigDecimal>): EqResult {
        val vc = d(v, 0); val rc = d(v, 1); val load = d(v, 2)
        if (vc <= 0.0 || rc <= 0.0 || load < 0.0) return fail("Coil volts and coil resistance must be above zero")
        val ma = vc / rc * 1000.0
        return EqResult(listOf(r("coil current (mA)", ma), r("coil power (mW)", vc * vc / rc * 1000.0), r("driver must switch at least (mA)", ma * 2.0)),
            "Coil current = volts ÷ coil resistance. Pick a driver rated at twice the coil current.")
    }

    /** v = volts, amps (switches and connectors). */
    fun contact(v: List<BigDecimal>): EqResult {
        val volts = d(v, 0); val amps = d(v, 1)
        if (volts < 0.0 || amps < 0.0) return fail("Volts and amps cannot be below zero")
        return EqResult(listOf(r("power through it (W)", volts * amps), r("current (A)", amps)), "Power = volts × amps. Compare the current with the rating of the part.")
    }

    /** v = supply V, load A. */
    fun protection(v: List<BigDecimal>): EqResult {
        val volts = d(v, 0); val amps = d(v, 1)
        if (volts <= 0.0 || amps <= 0.0) return fail("Volts and current must be above zero")
        val need = amps * 1.25
        return EqResult(listOf(r("least rating (A)", need), text("standard fuse size", ModeFmt.nextSize(FUSES, need, "A")), r("part voltage rating at least (V)", volts)),
            "Choose a fuse of at least 1.25 × the normal current, with a voltage rating not below the supply. The wire must also survive that current.")
    }

    /** v = crystal load capacitance pF, stray capacitance pF. */
    fun crystal(v: List<BigDecimal>): EqResult {
        val cl = d(v, 0); val stray = d(v, 1)
        if (cl <= 0.0 || stray < 0.0) return fail("Load capacitance must be above zero and the stray value not below zero")
        val c = 2.0 * (cl - stray)
        if (c <= 0.0) return fail("The stray capacitance is too large for this crystal")
        return EqResult(listOf(r("each capacitor (pF)", c)), "CL = (C1 × C2) ÷ (C1 + C2) + stray, so for two equal capacitors C = 2 × (CL − stray). Use the nearest standard value.")
    }

    /** v = supply V, current mA. */
    fun sensor(v: List<BigDecimal>): EqResult {
        val volts = d(v, 0); val ma = d(v, 1)
        if (volts <= 0.0 || ma < 0.0) return fail("Supply must be above zero and the current not below zero")
        return EqResult(listOf(r("power (mW)", volts * ma), r("per hour (mAh)", ma)), "Power = volts × current. Compare the supply with the range of the part.")
    }
}
