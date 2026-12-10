package com.lantechbd.onemate.engine

import java.math.BigDecimal

/**
 * Everyday electrical calculators of the Electrical mode (catalog E3 to E16). Plain physics formulas only:
 * cable answers come from the voltage drop, never from a table of a wiring code.
 */
object Electrical {
    private fun fail(note: String) = EqResult(emptyList(), note)
    private fun r(label: String, d: Double) = ToolFmt.row(label, ToolFmt.fromDouble(d, 10))
    private fun text(label: String, value: String) = ToolFmt.note(label, value)

    private val SQRT3 = Math.sqrt(3.0)
    /** Resistivity in Ω·mm²/m at 20 °C. */
    private const val RHO_CU = 0.0175
    private const val RHO_AL = 0.0282
    private const val KW_PER_HP = 0.746

    /** Usual conductor sizes in mm² and usual breaker ratings in A (preferred number series). */
    val CABLE_SIZES = listOf(1.0, 1.5, 2.5, 4.0, 6.0, 10.0, 16.0, 25.0, 35.0, 50.0, 70.0, 95.0, 120.0, 150.0, 185.0, 240.0, 300.0, 400.0)
    val BREAKER_SIZES = listOf(6.0, 10.0, 16.0, 20.0, 25.0, 32.0, 40.0, 50.0, 63.0, 80.0, 100.0, 125.0, 160.0, 200.0, 250.0, 320.0, 400.0, 630.0)

    /** The first size of [list] that is not below [need], or null when the need is above the list. */
    fun nextSize(list: List<Double>, need: Double): Double? = list.firstOrNull { it >= need - 1e-9 }

    private fun sizeText(list: List<Double>, need: Double, unit: String): String =
        nextSize(list, need)?.let { ToolFmt.text(ToolFmt.fromDouble(it, 6)) + " " + unit } ?: ("> " + ToolFmt.text(ToolFmt.fromDouble(list.last(), 6)) + " " + unit)

    /** E3: line current of a load (v = kW, V, pf, efficiency %). */
    fun currentFromPower(v: List<BigDecimal>): EqResult {
        val kw = v[0].toDouble(); val volt = v[1].toDouble(); val pf = v[2].toDouble(); val eff = v[3].toDouble() / 100.0
        if (kw <= 0.0 || volt <= 0.0) return fail("kW and V must be above zero")
        if (pf <= 0.0 || pf > 1.0) return fail("Power factor must be above 0 and at most 1")
        if (eff <= 0.0 || eff > 1.0) return fail("Efficiency must be above 0 and at most 100")
        val input = kw * 1000.0 / eff
        return EqResult(
            listOf(
                r("I 1-phase (A)", input / (volt * pf)), r("I 3-phase (A)", input / (SQRT3 * volt * pf)),
                r("kVA", input / 1000.0 / pf), r("HP", kw / KW_PER_HP),
            ),
            null,
        )
    }

    /** E4: smallest conductor for a voltage drop limit (v = I A, one-way length m, V, allowed drop %). */
    fun cableSize(v: List<BigDecimal>): EqResult {
        val amp = v[0].toDouble(); val len = v[1].toDouble(); val volt = v[2].toDouble(); val pct = v[3].toDouble()
        if (amp <= 0.0 || len <= 0.0 || volt <= 0.0) return fail("I, length and V must be above zero")
        if (pct <= 0.0 || pct >= 100.0) return fail("Drop must be between 0 and 100 %")
        val drop = volt * pct / 100.0
        val cu1 = 2 * RHO_CU * len * amp / drop
        val cu3 = SQRT3 * RHO_CU * len * amp / drop
        val al1 = 2 * RHO_AL * len * amp / drop
        return EqResult(
            listOf(
                r("allowed drop (V)", drop),
                r("Cu 1-phase min (mm²)", cu1), text("Cu 1-phase use", sizeText(CABLE_SIZES, cu1, "mm²")),
                r("Cu 3-phase min (mm²)", cu3), text("Cu 3-phase use", sizeText(CABLE_SIZES, cu3, "mm²")),
                r("Al 1-phase min (mm²)", al1), text("Al 1-phase use", sizeText(CABLE_SIZES, al1, "mm²")),
            ),
            "By voltage drop only. Check the current rating in the cable maker's data too.",
        )
    }

    /** E5: voltage drop of a copper cable (v = I A, one-way length m, area mm², V). */
    fun voltageDrop(v: List<BigDecimal>): EqResult {
        val amp = v[0].toDouble(); val len = v[1].toDouble(); val area = v[2].toDouble(); val volt = v[3].toDouble()
        if (amp <= 0.0 || len <= 0.0 || area <= 0.0 || volt <= 0.0) return fail("All values must be above zero")
        val d1 = 2 * RHO_CU * len * amp / area
        val d3 = SQRT3 * RHO_CU * len * amp / area
        return EqResult(
            listOf(
                r("drop 1-phase (V)", d1), r("drop 1-phase (%)", d1 / volt * 100.0),
                r("drop 3-phase (V)", d3), r("drop 3-phase (%)", d3 / volt * 100.0),
                r("loss 1-phase (W)", d1 * amp), r("loss 3-phase (W)", d3 * amp * SQRT3),
            ),
            null,
        )
    }

    /** E6: breaker for a load (v = load W, V, pf). */
    fun breaker(v: List<BigDecimal>): EqResult {
        val watt = v[0].toDouble(); val volt = v[1].toDouble(); val pf = v[2].toDouble()
        if (watt <= 0.0 || volt <= 0.0) return fail("Load and V must be above zero")
        if (pf <= 0.0 || pf > 1.0) return fail("Power factor must be above 0 and at most 1")
        val i1 = watt / (volt * pf)
        val i3 = watt / (SQRT3 * volt * pf)
        return EqResult(
            listOf(
                r("I 1-phase (A)", i1), r("1-phase × 1.25 (A)", i1 * 1.25), text("MCB 1-phase", sizeText(BREAKER_SIZES, i1 * 1.25, "A")),
                r("I 3-phase (A)", i3), r("3-phase × 1.25 (A)", i3 * 1.25), text("MCB 3-phase", sizeText(BREAKER_SIZES, i3 * 1.25, "A")),
            ),
            "The cable must carry at least the breaker rating.",
        )
    }

    /** E7: load of a house (v = lights W, fans W, sockets W, heavy W, demand %, V). */
    fun houseLoad(v: List<BigDecimal>): EqResult {
        val parts = v.take(4).map { it.toDouble() }
        val demand = v[4].toDouble() / 100.0; val volt = v[5].toDouble()
        if (parts.any { it < 0.0 }) return fail("Loads cannot be below zero")
        val total = parts.sum()
        if (total <= 0.0) return fail("Give at least one load")
        if (demand <= 0.0 || demand > 1.0) return fail("Demand must be above 0 and at most 100 %")
        if (volt <= 0.0) return fail("V must be above zero")
        val used = total * demand
        val amp = used / volt
        return EqResult(
            listOf(
                r("connected (kW)", total / 1000.0), r("demand (kW)", used / 1000.0), r("current (A)", amp),
                text("main breaker", sizeText(BREAKER_SIZES, amp * 1.25, "A")),
            ),
            null,
        )
    }

    /** E8: energy and cost (v = W, hours a day, days, price of one kWh). */
    fun bill(v: List<BigDecimal>): EqResult {
        val watt = v[0].toDouble(); val hours = v[1].toDouble(); val days = v[2].toDouble(); val rate = v[3].toDouble()
        if (watt < 0.0 || hours < 0.0 || days < 0.0 || rate < 0.0) return fail("Values cannot be below zero")
        if (hours > 24.0) return fail("A day has 24 hours")
        val daily = watt * hours / 1000.0
        val units = daily * days
        return EqResult(listOf(r("kWh a day", daily), r("kWh total", units), r("cost a day", daily * rate), r("cost total", units * rate)), null)
    }

    /** E9: backup time of an IPS or UPS (v = battery V, Ah, batteries, load W, efficiency %, usable depth %). */
    fun backup(v: List<BigDecimal>): EqResult {
        val volt = v[0].toDouble(); val ah = v[1].toDouble(); val count = v[2].toDouble(); val load = v[3].toDouble()
        val eff = v[4].toDouble() / 100.0; val depth = v[5].toDouble() / 100.0
        if (volt <= 0.0 || ah <= 0.0 || count <= 0.0 || load <= 0.0) return fail("Battery and load values must be above zero")
        if (eff <= 0.0 || eff > 1.0 || depth <= 0.0 || depth > 1.0) return fail("Percent values must be above 0 and at most 100")
        val stored = volt * ah * count
        val usable = stored * depth * eff
        val hours = usable / load
        return EqResult(listOf(r("stored (Wh)", stored), r("usable (Wh)", usable), r("backup (h)", hours), r("backup (min)", hours * 60.0)), null)
    }

    /** E10: size of a solar system (v = kWh a day, sun hours, system loss %, panel W, battery V, backup days). */
    fun solar(v: List<BigDecimal>): EqResult {
        val daily = v[0].toDouble(); val sun = v[1].toDouble(); val loss = v[2].toDouble() / 100.0; val panel = v[3].toDouble()
        val volt = v[4].toDouble(); val days = v[5].toDouble()
        if (daily <= 0.0 || sun <= 0.0 || panel <= 0.0) return fail("Energy, sun hours and panel W must be above zero")
        if (sun > 24.0) return fail("A day has 24 hours")
        if (loss < 0.0 || loss >= 1.0) return fail("Loss must be from 0 to below 100 %")
        if (volt < 0.0 || days < 0.0) return fail("Values cannot be below zero")
        val array = daily / (sun * (1.0 - loss))
        val rows = ArrayList<EqRow>()
        rows.add(r("array (kWp)", array))
        rows.add(r("panels", Math.ceil(array * 1000.0 / panel - 1e-9)))
        rows.add(r("inverter ≥ (kW)", array * 0.8))
        // Battery at 50 % usable depth, only when a battery voltage and backup days are given
        if (volt > 0.0 && days > 0.0) rows.add(r("battery (Ah)", daily * 1000.0 * days / (volt * 0.5)))
        return EqResult(rows, null)
    }

    /** E11: full-load current of a motor (v = HP at the shaft, V, pf, efficiency %). */
    fun motor(v: List<BigDecimal>): EqResult {
        val hp = v[0].toDouble(); val volt = v[1].toDouble(); val pf = v[2].toDouble(); val eff = v[3].toDouble() / 100.0
        if (hp <= 0.0 || volt <= 0.0) return fail("HP and V must be above zero")
        if (pf <= 0.0 || pf > 1.0) return fail("Power factor must be above 0 and at most 1")
        if (eff <= 0.0 || eff > 1.0) return fail("Efficiency must be above 0 and at most 100")
        val shaft = hp * KW_PER_HP
        val input = shaft / eff
        return EqResult(
            listOf(
                r("shaft (kW)", shaft), r("input (kW)", input),
                r("I 3-phase (A)", input * 1000.0 / (SQRT3 * volt * pf)), r("I 1-phase (A)", input * 1000.0 / (volt * pf)),
            ),
            null,
        )
    }

    /** E13: capacitor bank for a better power factor (v = kW, pf now, pf wanted, V, Hz). */
    fun pfCapacitor(v: List<BigDecimal>): EqResult {
        val kw = v[0].toDouble(); val now = v[1].toDouble(); val goal = v[2].toDouble(); val volt = v[3].toDouble(); val hz = v[4].toDouble()
        if (kw <= 0.0 || volt <= 0.0 || hz <= 0.0) return fail("kW, V and Hz must be above zero")
        if (now <= 0.0 || now > 1.0 || goal <= 0.0 || goal > 1.0) return fail("Power factor must be above 0 and at most 1")
        if (goal < now) return fail("The wanted power factor must not be below the present one")
        val kvar = kw * (Math.tan(Math.acos(now)) - Math.tan(Math.acos(goal)))
        val omega = 2 * Math.PI * hz
        return EqResult(
            listOf(
                r("capacitor (kvar)", kvar), r("kVA before", kw / now), r("kVA after", kw / goal),
                r("C 1-phase (µF)", kvar * 1000.0 / (omega * volt * volt) * 1e6),
                r("C per phase, delta (µF)", kvar * 1000.0 / (3 * omega * volt * volt) * 1e6),
            ),
            null,
        )
    }

    /** E14: generator for a load (v = running W, extra starting W, pf, spare %). */
    fun generator(v: List<BigDecimal>): EqResult {
        val run = v[0].toDouble(); val start = v[1].toDouble(); val pf = v[2].toDouble(); val spare = v[3].toDouble() / 100.0
        if (run <= 0.0) return fail("Running load must be above zero")
        if (start < 0.0 || spare < 0.0) return fail("Values cannot be below zero")
        if (pf <= 0.0 || pf > 1.0) return fail("Power factor must be above 0 and at most 1")
        val peak = run + start
        val need = peak * (1.0 + spare)
        return EqResult(listOf(r("peak (kW)", peak / 1000.0), r("generator (kW)", need / 1000.0), r("generator (kVA)", need / 1000.0 / pf)), null)
    }

    /** E16: an AWG number as diameter and area (v = AWG; 0 = 1/0 is written 0, 2/0 as −1 and so on). */
    fun awg(v: List<BigDecimal>): EqResult {
        val n = v[0].toDouble()
        if (n < -3.0 || n > 40.0) return fail("AWG goes from −3 (4/0) to 40")
        val dia = 0.127 * Math.pow(92.0, (36.0 - n) / 39.0)
        val area = Math.PI / 4.0 * dia * dia
        return EqResult(
            listOf(
                r("diameter (mm)", dia), r("area (mm²)", area), text("nearest mm² size", sizeText(CABLE_SIZES, area, "mm²")),
                r("Cu Ω per km", RHO_CU * 1000.0 / area),
            ),
            null,
        )
    }
}
