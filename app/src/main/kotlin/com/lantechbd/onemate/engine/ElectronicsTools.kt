package com.lantechbd.onemate.engine

import java.math.BigDecimal

/**
 * Everyday electronics calculators of the Electronics mode (catalog EL2 to EL18). Plain formulas and the open
 * colour/number code rules; nothing is copied from a datasheet table except the short pinout list, which says so.
 */
object Electronics {
    /** v0.1.448: names of the connectors, for the pick list of the Pinout page. */
    internal fun pinoutNames(): List<String> = PINOUTS.map { it.first }

    private fun fail(note: String) = EqResult(emptyList(), note)
    private fun r(label: String, d: Double) = ToolFmt.row(label, ToolFmt.fromDouble(d, 10))
    private fun text(label: String, value: String) = ToolFmt.note(label, value)
    private fun num(d: Double, digits: Int = 6) = ToolFmt.text(ToolFmt.fromDouble(d, digits))

    /** A resistance as text with the right unit. */
    fun ohmText(ohm: Double): String = when {
        ohm >= 1e6 -> num(ohm / 1e6) + " MΩ"
        ohm >= 1e3 -> num(ohm / 1e3) + " kΩ"
        else -> num(ohm) + " Ω"
    }

    /** The digits of a typed code, or null when it is not a whole non-negative number. */
    private fun codeDigits(x: BigDecimal): String? {
        if (x.signum() < 0) return null
        val s = x.stripTrailingZeros()
        if (s.signum() != 0 && s.scale() > 0) return null
        return x.toBigInteger().toString()
    }

    /** EL2: SMD resistor code of 3 or 4 digits (v = code). */
    fun smdResistor(v: List<BigDecimal>): EqResult {
        val d = codeDigits(v[0]) ?: return fail("Type the code as whole digits, for example 472")
        if (d.length > 4) return fail("An SMD code has 3 or 4 digits")
        // One or two digits are read as if the leading zeros were printed
        val s = d.padStart(3, '0')
        val four = s.length == 4
        val mant = (if (four) s.substring(0, 3) else s.substring(0, 2)).toInt()
        val exp = s.last().digitToInt()
        if (exp > 7) return fail("A last digit of 8 or 9 is not in common use; read the R-style marking instead")
        val ohm = mant * Math.pow(10.0, exp.toDouble())
        return EqResult(
            listOf(r("Ω", ohm), text("value", ohmText(ohm)), text("usual tolerance", if (four) "1 %" else "5 %")),
            if (mant == 0) "000 is a zero-ohm link" else null,
        )
    }

    /** EL3: capacitor code (v = code); 1 or 2 digits are picofarads, 3 digits are two digits times a power of ten. */
    fun capacitorCode(v: List<BigDecimal>): EqResult {
        val d = codeDigits(v[0]) ?: return fail("Type the code as whole digits, for example 104")
        if (d.length > 3) return fail("A capacitor code has up to 3 digits")
        val pf: Double = if (d.length <= 2) d.toDouble() else {
            val mant = d.substring(0, 2).toInt()
            val exp = d[2].digitToInt()
            // 8 and 9 are the small multipliers of the code (x0.01 and x0.1)
            val mult = when (exp) { 8 -> 0.01; 9 -> 0.1; else -> Math.pow(10.0, exp.toDouble()) }
            mant * mult
        }
        return EqResult(listOf(r("pF", pf), r("nF", pf / 1e3), r("µF", pf / 1e6)), "The letter after the code is the tolerance (J 5 %, K 10 %, M 20 %)")
    }

    /** EL4: inductor code of 3 digits in microhenry (v = code). */
    fun inductorCode(v: List<BigDecimal>): EqResult {
        val d = codeDigits(v[0]) ?: return fail("Type the code as whole digits, for example 472")
        if (d.length != 3) return fail("Type the 3 digits printed on the part, for example 472")
        val uh = d.substring(0, 2).toInt() * Math.pow(10.0, d[2].digitToInt().toDouble())
        return EqResult(listOf(r("µH", uh), r("mH", uh / 1e3), r("nH", uh * 1e3)), null)
    }

    private val E6 = listOf(1.0, 1.5, 2.2, 3.3, 4.7, 6.8)
    private val E12 = listOf(1.0, 1.2, 1.5, 1.8, 2.2, 2.7, 3.3, 3.9, 4.7, 5.6, 6.8, 8.2)
    private val E24 = listOf(1.0, 1.1, 1.2, 1.3, 1.5, 1.6, 1.8, 2.0, 2.2, 2.4, 2.7, 3.0, 3.3, 3.6, 3.9, 4.3, 4.7, 5.1, 5.6, 6.2, 6.8, 7.5, 8.2, 9.1)

    /** The values of one decade of an E series (6, 12 and 24 from the usual lists; 48, 96 and 192 from the rounding formula). */
    fun series(n: Int): List<Double>? = when (n) {
        6 -> E6
        12 -> E12
        24 -> E24
        48, 96, 192 -> (0 until n).map { Math.round(Math.pow(10.0, it.toDouble() / n) * 100.0) / 100.0 }
        else -> null
    }

    /** All standard values of [list] around [value]: one decade below, the same decade and the next one. */
    private fun around(list: List<Double>, value: Double): List<Double> {
        val dec = Math.floor(Math.log10(value)).toInt()
        return (dec - 1..dec + 1).flatMap { k -> list.map { it * Math.pow(10.0, k.toDouble()) } }
    }

    /** The largest standard value that is not above [value] (null when [n] is not a series). */
    fun belowInSeries(n: Int, value: Double): Double? {
        val list = series(n) ?: return null
        if (value <= 0.0) return null
        return around(list, value).filter { it <= value * (1 + 1e-9) }.maxOrNull()
    }

    /** EL9: nearest values of an E series (v = value in ohm, series number). */
    fun eSeries(v: List<BigDecimal>): EqResult {
        val x = v[0].toDouble(); val n = v[1].toInt()
        if (x <= 0.0) return fail("The value must be above zero")
        val list = series(n) ?: return fail("Series must be 6, 12, 24, 48, 96 or 192")
        val all = around(list, x)
        val near = all.minByOrNull { Math.abs(it - x) }!!
        val low = all.filter { it <= x * (1 + 1e-9) }.maxOrNull()!!
        val high = all.filter { it >= x * (1 - 1e-9) }.minOrNull()!!
        return EqResult(
            listOf(
                text("nearest", ohmText(near)), r("error (%)", (near - x) / x * 100.0),
                text("next lower", ohmText(low)), text("next higher", ohmText(high)),
            ),
            if (n >= 48) "E$n values come from the rounding formula; check the exact list for critical work" else null,
        )
    }

    /** EL12: 555 timer (v = R1 kΩ, R2 kΩ, C µF). kΩ times µF is milliseconds. */
    fun timer555(v: List<BigDecimal>): EqResult {
        val r1 = v[0].toDouble(); val r2 = v[1].toDouble(); val c = v[2].toDouble()
        if (r1 <= 0.0 || c <= 0.0) return fail("R1 and C must be above zero")
        if (r2 < 0.0) return fail("R2 cannot be below zero")
        val rows = ArrayList<EqRow>()
        if (r2 > 0.0) {
            val period = 0.693 * (r1 + 2 * r2) * c
            rows += r("astable f (Hz)", 1.44 * 1000.0 / ((r1 + 2 * r2) * c))
            rows += r("high (ms)", 0.693 * (r1 + r2) * c)
            rows += r("low (ms)", 0.693 * r2 * c)
            rows += r("period (ms)", period)
            rows += r("duty (%)", (r1 + r2) / (r1 + 2 * r2) * 100.0)
        }
        rows += r("monostable pulse (ms)", 1.1 * r1 * c)
        return EqResult(rows, if (r2 > 0.0) "Astable uses R1, R2 and C; the one-shot pulse uses R1 and C only" else "R2 is 0, so only the one-shot pulse (R1 and C) is shown")
    }

    /** EL13: op-amp gain with a feedback resistor (v = Rf kΩ, Rin kΩ, Vin V). */
    fun opAmp(v: List<BigDecimal>): EqResult {
        val rf = v[0].toDouble(); val rin = v[1].toDouble(); val vin = v[2].toDouble()
        if (rin <= 0.0) return fail("Rin must be above zero")
        if (rf < 0.0) return fail("Rf cannot be below zero")
        val inv = -rf / rin
        val non = 1.0 + rf / rin
        return EqResult(
            listOf(r("inverting gain", inv), r("inverting Vout (V)", inv * vin), r("non-inverting gain", non), r("non-inverting Vout (V)", non * vin), r("gain (dB)", 20.0 * Math.log10(non))),
            "Vout cannot go beyond the supply rails (usually 1 to 2 V short of them); dB is for the non-inverting gain",
        )
    }

    /** EL14: LM317 and fixed regulators (v = R1 Ω, R2 Ω, wanted V, Vin V, load mA). */
    fun regulator(v: List<BigDecimal>): EqResult {
        val r1 = v[0].toDouble(); val r2 = v[1].toDouble(); val want = v[2].toDouble(); val vin = v[3].toDouble(); val load = v[4].toDouble()
        if (r1 <= 0.0) return fail("R1 must be above zero")
        if (r2 < 0.0 || want < 0.0 || vin < 0.0 || load < 0.0) return fail("Values cannot be below zero")
        val vout = 1.25 * (1.0 + r2 / r1) + 50e-6 * r2
        val rows = ArrayList<EqRow>()
        rows += r("LM317 Vout (V)", vout)
        if (want > 1.25) rows += r("R2 for wanted V (Ω)", r1 * (want / 1.25 - 1.0))
        if (vin > 0.0 && load > 0.0) {
            rows += r("heat in regulator (W)", (vin - vout) * load / 1000.0)
        }
        val notes = ArrayList<String>()
        notes += "LM317: Vout = 1.25 × (1 + R2/R1) + 50 µA × R2; the same heat rule (Vin − Vout) × I holds for 78xx"
        if (vin > 0.0 && vin < vout + 2.0) notes += "Vin should be about 2 V or more above Vout"
        if (want in 0.01..1.25) notes += "An LM317 cannot give less than 1.25 V"
        return EqResult(rows, notes.joinToString(". "))
    }

    /** EL15: series resistor of a Zener shunt regulator (v = Vin V, Vz V, load mA, Zener minimum mA). */
    fun zener(v: List<BigDecimal>): EqResult {
        val vin = v[0].toDouble(); val vz = v[1].toDouble(); val load = v[2].toDouble(); val izMin = v[3].toDouble()
        if (vz <= 0.0 || vin <= vz) return fail("Vin must be above the Zener voltage, and both above zero")
        if (load < 0.0 || izMin <= 0.0) return fail("Load cannot be below zero and the Zener current must be above zero")
        val total = (load + izMin) / 1000.0
        val rs = (vin - vz) / total
        val rows = ArrayList<EqRow>()
        rows += r("Rs (Ω)", rs)
        belowInSeries(24, rs)?.let { rows += text("Rs to use (E24)", ohmText(it)) }
        rows += r("Rs power (W)", total * total * rs)
        rows += r("Zener power, load off (W)", vz * total)
        return EqResult(rows, "With the load removed the whole current goes through the Zener; use parts rated at least twice these watts")
    }

    /** Standard wire gauge (SWG) diameters in mm: name and diameter. */
    val SWG = listOf(
        "7/0" to 12.700, "6/0" to 11.786, "5/0" to 10.973, "4/0" to 10.160, "3/0" to 9.449, "2/0" to 8.839, "1/0" to 8.229,
        "1" to 7.620, "2" to 7.010, "3" to 6.401, "4" to 5.893, "5" to 5.385, "6" to 4.877, "7" to 4.470, "8" to 4.064, "9" to 3.658,
        "10" to 3.251, "11" to 2.946, "12" to 2.642, "13" to 2.337, "14" to 2.032, "15" to 1.829, "16" to 1.626, "17" to 1.422,
        "18" to 1.219, "19" to 1.016, "20" to 0.914, "21" to 0.813, "22" to 0.711, "23" to 0.610, "24" to 0.559, "25" to 0.508,
        "26" to 0.457, "27" to 0.417, "28" to 0.376, "29" to 0.345, "30" to 0.315, "31" to 0.295, "32" to 0.274, "33" to 0.254,
        "34" to 0.234, "35" to 0.213, "36" to 0.193, "37" to 0.173, "38" to 0.152, "39" to 0.132, "40" to 0.122,
    )

    /** AWG diameter in mm; 0 is 1/0, −1 is 2/0 and so on. */
    fun awgDiameter(n: Int): Double = 0.127 * Math.pow(92.0, (36.0 - n) / 39.0)

    private fun awgName(n: Int): String = if (n <= 0) "${1 - n}/0" else n.toString()

    /** EL17: the AWG and SWG sizes nearest to a wire diameter (v = diameter mm). */
    fun wireGauge(v: List<BigDecimal>): EqResult {
        val dia = v[0].toDouble()
        if (dia < 0.05 || dia > 14.0) return fail("Diameter must be from 0.05 to 14 mm")
        val n = Math.round(36.0 - 39.0 * Math.log(dia / 0.127) / Math.log(92.0)).toInt().coerceIn(-3, 40)
        val swg = SWG.minByOrNull { Math.abs(it.second - dia) }!!
        return EqResult(
            listOf(
                text("nearest AWG", awgName(n)), r("AWG diameter (mm)", awgDiameter(n)),
                text("nearest SWG", swg.first), r("SWG diameter (mm)", swg.second),
                r("area of your wire (mm²)", Math.PI / 4.0 * dia * dia),
            ),
            "SWG diameters come from the standard list; gauges are not exact, so measure when it matters",
        )
    }

    /** Pin lists of common connectors: name and (pin, use) pairs. */
    private val PINOUTS: List<Pair<String, List<Pair<String, String>>>> = listOf(
        "USB-A plug (USB 2.0)" to listOf("1" to "VBUS +5 V (red)", "2" to "D− (white)", "3" to "D+ (green)", "4" to "GND (black)"),
        "USB micro-B" to listOf("1" to "VBUS +5 V", "2" to "D−", "3" to "D+", "4" to "ID", "5" to "GND"),
        "USB-C (USB 2.0 pins)" to listOf("A4, B9" to "VBUS", "A1, B12" to "GND", "A5" to "CC1", "B5" to "CC2 / VCONN", "A6, B6" to "D+", "A7, B7" to "D−", "A8" to "SBU1", "B8" to "SBU2"),
        "RJ45, T568B" to listOf("1" to "white/orange", "2" to "orange", "3" to "white/green", "4" to "blue", "5" to "white/blue", "6" to "green", "7" to "white/brown", "8" to "brown"),
        "RJ45, T568A" to listOf("1" to "white/green", "2" to "green", "3" to "white/orange", "4" to "blue", "5" to "white/blue", "6" to "orange", "7" to "white/brown", "8" to "brown"),
        "3.5 mm stereo (TRS)" to listOf("tip" to "left", "ring" to "right", "sleeve" to "ground"),
        "3.5 mm TRRS (CTIA)" to listOf("tip" to "left", "ring 1" to "right", "ring 2" to "ground", "sleeve" to "microphone (OMTP swaps ground and microphone)"),
        "DB9 RS-232 (DTE, male)" to listOf("1" to "DCD", "2" to "RXD", "3" to "TXD", "4" to "DTR", "5" to "GND", "6" to "DSR", "7" to "RTS", "8" to "CTS", "9" to "RI"),
        "DC barrel jack" to listOf("centre pin" to "usually + (check the label)", "sleeve" to "usually − (ground)"),
    )

    /** Name and pin list of connector number [k] (1 to 9) for the picture, or null. */
    fun pinoutList(k: Int): Pair<String, List<Pair<String, String>>>? = PINOUTS.getOrNull(k - 1)

    /** EL18: connector pinouts (v = connector number from 1 to 9). */
    fun pinout(v: List<BigDecimal>): EqResult {
        val k = v[0].toInt()
        if (k < 1 || k > PINOUTS.size) return fail("Type a number from 1 to ${PINOUTS.size}: " + PINOUTS.mapIndexed { i, p -> "${i + 1} ${p.first}" }.joinToString(", "))
        val p = PINOUTS[k - 1]
        return EqResult(listOf(text("connector", p.first)) + p.second.map { text("pin " + it.first, it.second) }, "Check the part's own datasheet when in doubt")
    }
    private val BAND = listOf("black", "brown", "red", "orange", "yellow", "green", "blue", "violet", "grey", "white", "gold", "silver")
    private val TOLERANCE = mapOf(1 to "1 %", 2 to "2 %", 5 to "0.5 %", 6 to "0.25 %", 7 to "0.1 %", 8 to "0.05 %", 10 to "5 %", 11 to "10 %")

    /** EL1: resistor colour bands to a value (v = bands 4 or 5, then the colour number of each band; the fifth is ignored for 4 bands). */
    fun colourBands(v: List<BigDecimal>): EqResult {
        val n = v[0].toInt()
        if (n != 4 && n != 5) return fail("Bands must be 4 or 5")
        val c = (1..n).map { v[it].toInt() }
        val digits = n - 2
        if (c.any { it !in 0..11 }) return fail("Colours: 0 black, 1 brown, 2 red, 3 orange, 4 yellow, 5 green, 6 blue, 7 violet, 8 grey, 9 white, 10 gold, 11 silver")
        if (c.take(digits).any { it > 9 }) return fail("Gold and silver cannot be digit bands")
        if (c[0] == 0) return fail("The first band is never black")
        val mant = c.take(digits).fold(0) { a, b -> a * 10 + b }
        val mult = when (c[digits]) { 10 -> 0.1; 11 -> 0.01; else -> Math.pow(10.0, c[digits].toDouble()) }
        val tol = TOLERANCE[c[digits + 1]] ?: return fail("The last band (tolerance) is brown 1, red 2, green 5, blue 6, violet 7, grey 8, gold 10 or silver 11")
        val ohm = mant * mult
        return EqResult(listOf(text("value", ohmText(ohm) + " ± " + tol), r("Ω", ohm), text("bands", c.joinToString(" · ") { BAND[it] })), "0 black, 1 brown, 2 red, 3 orange, 4 yellow, 5 green, 6 blue, 7 violet, 8 grey, 9 white, 10 gold, 11 silver. Read from the end where the bands are closer together")
    }

    /** EL6: series and parallel totals of resistors, capacitors or inductors (v = kind 1 R, 2 C, 3 L, then up to four values; 0 skips). */
    fun combine(v: List<BigDecimal>): EqResult {
        val kind = v[0].toInt()
        if (kind !in 1..3) return fail("Kind: 1 resistors, 2 capacitors, 3 inductors")
        val list = (1..4).map { v[it].toDouble() }.filter { it != 0.0 }
        if (list.isEmpty()) return fail("Type at least one value")
        if (list.any { it < 0.0 }) return fail("Values must be above zero")
        val sum = list.sum(); val inv = 1.0 / list.sumOf { 1.0 / it }
        // Capacitors add in parallel; resistors and inductors add in series
        return EqResult(listOf(r("series", if (kind == 2) inv else sum), r("parallel", if (kind == 2) sum else inv)), if (kind == 2) "Capacitors add up in parallel; in series the total is smaller than the smallest. The unit stays the one you typed" else "The unit stays the one you typed; inductors are taken as not coupled")
    }

    /** EL10: time constant and cut-off of an RC and an RL circuit (v = R Ω, C µF, L mH; 0 skips C or L). */
    fun rcRl(v: List<BigDecimal>): EqResult {
        val res = v[0].toDouble(); val c = v[1].toDouble() / 1e6; val l = v[2].toDouble() / 1000.0
        if (res <= 0.0) return fail("R must be above zero")
        if (c < 0.0 || l < 0.0 || (c == 0.0 && l == 0.0)) return fail("Type C, or L, or both")
        val rows = ArrayList<EqRow>()
        if (c > 0.0) { val tau = res * c; rows += r("RC: τ (ms)", tau * 1000.0); rows += r("RC: cut-off (Hz)", 1.0 / (2 * Math.PI * tau)); rows += r("RC: 99 % settled (ms)", 4.605 * tau * 1000.0) }
        if (l > 0.0) { val tau = l / res; rows += r("RL: τ (ms)", tau * 1000.0); rows += r("RL: cut-off (Hz)", res / (2 * Math.PI * l)); rows += r("RL: 99 % settled (ms)", 4.605 * tau * 1000.0) }
        return EqResult(rows, "τ = RC or L/R; cut-off f = 1 ÷ (2π τ); after one τ the change is 63 % done")
    }

    /** EL16: a battery pack (v = cell V, cell mAh, cells in series, strings in parallel, load mA, usable %). */
    fun batteryPack(v: List<BigDecimal>): EqResult {
        val cv = v[0].toDouble(); val mah = v[1].toDouble(); val s = v[2].toDouble(); val p = v[3].toDouble(); val load = v[4].toDouble(); val use = v[5].toDouble() / 100.0
        if (cv <= 0.0 || mah <= 0.0 || s < 1.0 || p < 1.0) return fail("Cell voltage and capacity must be above zero, with at least 1 in series and 1 in parallel")
        if (load < 0.0 || use <= 0.0 || use > 1.0) return fail("Load cannot be below zero and the usable share is above 0 to 100 %")
        val cap = mah * p
        val rows = arrayListOf(r("pack voltage (V)", cv * s), r("pack capacity (mAh)", cap), r("energy (Wh)", cv * s * cap / 1000.0), r("cells", s * p))
        if (load > 0.0) { rows += r("run time (hours)", cap * use / load); rows += r("load as C-rate", load / cap); rows += r("load power (W)", cv * s * load / 1000.0) }
        return EqResult(rows, "Series adds voltage, parallel adds capacity. Typical cell voltages: alkaline 1.5, NiMH 1.2, Li-ion 3.7, LiFePO₄ 3.2, lead-acid 2.0. Keep the usable share at 80 to 90 % to spare the cells")
    }
}
