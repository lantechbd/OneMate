package com.lantechbd.onemate.engine

import java.math.BigDecimal

/**
 * Advanced calculators of the Electronics mode (catalog EL19 to EL90). Textbook and application-note formulas; rules of
 * thumb and simplified models are named in the note of each answer. First estimates for design, to be checked against
 * the datasheet of the real part.
 */
object ElectronicsAdv {
    private fun fail(n: String) = ModeFmt.fail(n)
    private fun r(l: String, d: Double) = ModeFmt.r(l, d)
    private fun text(l: String, v: String) = ModeFmt.text(l, v)
    private fun num(d: Double, digits: Int = 5) = ModeFmt.num(d, digits)
    private fun d(v: List<BigDecimal>, i: Int) = v[i].toDouble()
    private fun neg(v: List<BigDecimal>) = v.any { it.signum() < 0 }
    private const val TWO_PI = 2.0 * Math.PI
    private fun log10(x: Double) = Math.log10(x)
    private fun e24(x: Double): String = Electronics.belowInSeries(24, x)?.let { Electronics.ohmText(it) } ?: "-"
    private fun nearE24(x: Double): String {
        val lo = Electronics.belowInSeries(24, x) ?: return "-"
        val hi = Electronics.belowInSeries(24, lo * 1.11) ?: lo
        return Electronics.ohmText(if (hi > lo && Math.abs(hi - x) < Math.abs(x - lo)) hi else lo)
    }
    private fun pick(list: List<Double>, need: Double, unit: String) = ModeFmt.nextSize(list, need, unit, digits = 5, slack = 1e-12)

    // ---- Discrete parts ----

    /** EL19: base resistor of a transistor switch or relay driver (v = load mA, hFE, drive V, overdrive factor, supply V). */
    fun bjtSwitch(v: List<BigDecimal>): EqResult {
        val ic = d(v, 0); val hfe = d(v, 1); val vin = d(v, 2); val k = d(v, 3); val vcc = d(v, 4)
        if (ic <= 0.0 || hfe <= 0.0 || k < 1.0) return fail("Load current and hFE must be above zero and the overdrive 1 or more")
        if (vin <= 0.7) return fail("The drive voltage must be above 0.7 V")
        if (vcc < 0.0) return fail("Supply cannot be below zero")
        val ib = ic / hfe * k
        val rb = (vin - 0.7) / (ib / 1000.0)
        val rows = arrayListOf(r("base current (mA)", ib), r("base resistor (Ω)", rb), text("use (E24, next lower)", e24(rb)))
        if (vcc > 0.0) { rows += r("transistor loss when on, about (mW)", 0.2 * ic); rows += r("load power (W)", (vcc - 0.2) * ic / 1000.0) }
        return EqResult(rows, "Ib = load current ÷ hFE × overdrive (3 to 5 makes the switch saturate hard). Put a diode such as 1N4148 or 1N4007 across a relay coil, cathode to the supply")
    }

    /** EL20: losses and gate drive of a MOSFET switch (v = bus V, current A, Rds(on) mΩ, duty %, rise + fall ns, kHz, gate charge nC, gate V). */
    fun mosfet(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val vds = d(v, 0); val id = d(v, 1); val rds = d(v, 2) / 1000.0; val duty = d(v, 3) / 100.0; val ts = d(v, 4) * 1e-9; val f = d(v, 5) * 1000.0; val qg = d(v, 6) * 1e-9; val vg = d(v, 7)
        if (id <= 0.0 || rds <= 0.0) return fail("Current and Rds(on) must be above zero")
        if (duty <= 0.0 || duty > 1.0) return fail("Duty is above 0 to 100 %")
        val cond = id * id * rds * duty
        val sw = 0.5 * vds * id * ts * f
        val gate = qg * vg * f
        val rows = arrayListOf(r("conduction loss (W)", cond), r("switching loss (W)", sw), r("gate drive power (W)", gate), r("total in the MOSFET (W)", cond + sw))
        if (f > 0.0 && qg > 0.0) rows += r("average gate current (mA)", qg * f * 1000.0)
        rows += r("voltage across it when on (V)", id * rds)
        return EqResult(rows, "Rds(on) rises about 1.5 times when hot; use the hot value. Switching loss = ½ V I (tr + tf) f for a hard-switched inductive load")
    }

    /** EL21: thresholds of a comparator with hysteresis (v = supply V, R1 to supply kΩ, R2 to ground kΩ, feedback kΩ). */
    fun schmitt(v: List<BigDecimal>): EqResult {
        val vcc = d(v, 0); val r1 = d(v, 1); val r2 = d(v, 2); val rh = d(v, 3)
        if (vcc <= 0.0 || r1 <= 0.0 || r2 <= 0.0 || rh <= 0.0) return fail("All values must be above zero")
        fun par(a: Double, b: Double) = a * b / (a + b)
        val hi = vcc * r2 / (par(r1, rh) + r2)
        val lo = vcc * par(r2, rh) / (r1 + par(r2, rh))
        return EqResult(listOf(r("upper threshold (V)", hi), r("lower threshold (V)", lo), r("hysteresis (V)", hi - lo), r("centre without feedback (V)", vcc * r2 / (r1 + r2))), "Inverting comparator: R1 and R2 set the reference on the + input and the feedback resistor from the output to the + input makes the gap. A rail-to-rail (or pulled-up) output is assumed")
    }

    /** EL21: difference and instrumentation amplifier (v = R1 kΩ, R2 kΩ, V1, V2, INA R kΩ, INA Rg kΩ; Rg 0 skips). */
    fun diffAmp(v: List<BigDecimal>): EqResult {
        val r1 = d(v, 0); val r2 = d(v, 1); val v1 = d(v, 2); val v2 = d(v, 3); val rr = d(v, 4); val rg = d(v, 5)
        if (r1 <= 0.0 || r2 <= 0.0) return fail("R1 and R2 must be above zero")
        if (rr < 0.0 || rg < 0.0) return fail("Values cannot be below zero")
        val g = r2 / r1
        val rows = arrayListOf(r("difference gain", g), r("Vout = gain × (V2 − V1) (V)", g * (v2 - v1)))
        if (rg > 0.0 && rr > 0.0) { val gi = 1.0 + 2.0 * rr / rg; rows += r("instrumentation front gain", gi); rows += r("total gain", gi * g); rows += r("Vout with the front stage (V)", gi * g * (v2 - v1)) }
        return EqResult(rows, "Difference amplifier with matched pairs R1 and R2. Three-op-amp instrumentation amplifier: front gain = 1 + 2R ÷ Rg")
    }

    /** EL22: passive filter corner frequencies (v = R Ω, C nF, L mH; 0 skips C or L). */
    fun passiveFilter(v: List<BigDecimal>): EqResult {
        val res = d(v, 0); val c = d(v, 1) * 1e-9; val l = d(v, 2) * 1e-3
        if (res < 0.0 || c < 0.0 || l < 0.0) return fail("Values cannot be below zero")
        val rows = ArrayList<EqRow>()
        if (res > 0.0 && c > 0.0) rows += r("RC cut-off (Hz)", 1.0 / (TWO_PI * res * c))
        if (res > 0.0 && l > 0.0) rows += r("RL cut-off (Hz)", res / (TWO_PI * l))
        if (l > 0.0 && c > 0.0) { val z = Math.sqrt(l / c); rows += r("LC corner (Hz)", 1.0 / (TWO_PI * Math.sqrt(l * c))); rows += r("LC characteristic impedance (Ω)", z); if (res > 0.0) rows += r("Q with R as the load", res / z) }
        if (rows.isEmpty()) return fail("Type at least two of R, C and L")
        return EqResult(rows, "At the cut-off the output is 3 dB down; a first-order filter falls 20 dB a decade after it and a second-order LC 40 dB")
    }

    /** EL23: unity-gain Sallen-Key low-pass (v = R1 kΩ, R2 kΩ, C1 nF, C2 nF, wanted Hz; wanted 0 skips the design). */
    fun activeFilter(v: List<BigDecimal>): EqResult {
        val r1 = d(v, 0) * 1e3; val r2 = d(v, 1) * 1e3; val c1 = d(v, 2) * 1e-9; val c2 = d(v, 3) * 1e-9; val want = d(v, 4)
        if (r1 <= 0.0 || r2 <= 0.0 || c1 <= 0.0 || c2 <= 0.0) return fail("R1, R2, C1 and C2 must be above zero")
        if (want < 0.0) return fail("The wanted frequency cannot be below zero")
        val fc = 1.0 / (TWO_PI * Math.sqrt(r1 * r2 * c1 * c2))
        val q = Math.sqrt(r1 * r2 * c1 * c2) / (c2 * (r1 + r2))
        val kind = when { q < 0.55 -> "over-damped"; q < 0.62 -> "Bessel-like (Q about 0.58)"; q < 0.8 -> "Butterworth-like (Q about 0.71)"; else -> "peaking (Chebyshev-like)" }
        val rows = arrayListOf(r("cut-off (Hz)", fc), r("Q", q), text("response", kind))
        if (want > 0.0) rows += r("Butterworth at the wanted Hz: R1 = R2 with C1 = 2 × C2 (kΩ)", 1.0 / (TWO_PI * want * c2 * Math.sqrt(2.0)) / 1e3)
        return EqResult(rows, "C1 is the feedback capacitor (from the output to the joint of R1 and R2), C2 goes from the + input to ground. Equal resistors with C1 = 2 × C2 give a Butterworth response")
    }

    /** EL24: crystal load capacitors and RC oscillators (v = crystal MHz, load pF, stray pF, error ppm, R kΩ, C nF; 0 skips). */
    fun oscillator(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val f = d(v, 0); val cl = d(v, 1); val cs = d(v, 2); val ppm = d(v, 3); val res = d(v, 4) * 1e3; val c = d(v, 5) * 1e-9
        val rows = ArrayList<EqRow>()
        if (cl > 0.0) { if (cl <= cs) return fail("The load capacitance must be above the stray capacitance"); rows += r("each load capacitor (pF)", 2.0 * (cl - cs)) }
        if (f > 0.0 && ppm > 0.0) { rows += r("frequency error (Hz)", f * ppm); rows += r("clock drift (seconds a day)", ppm * 86400e-6) }
        if (res > 0.0 && c > 0.0) { rows += r("Wien bridge (Hz)", 1.0 / (TWO_PI * res * c)); rows += r("3-stage phase shift (Hz)", 1.0 / (TWO_PI * res * c * Math.sqrt(6.0))); rows += r("555 astable with RA = RB = R (Hz)", 1.44 / (3.0 * res * c)) }
        if (rows.isEmpty()) return fail("Type the crystal load, or the ppm with the frequency, or R and C")
        return EqResult(rows, "C1 = C2 = 2 × (CL − stray); stray is usually 3 to 5 pF. A Wien bridge needs a gain of 3 and a phase-shift oscillator a gain of 29")
    }

    /** EL25: Wheatstone bridge, shunt and multiplier (v = supply V, R1, R2, R3, Rx, meter mA, meter Ω, amp range A, volt range V; 0 skips). */
    fun bridgeShunt(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val vs = d(v, 0); val r1 = d(v, 1); val r2 = d(v, 2); val r3 = d(v, 3); val rx = d(v, 4); val im = d(v, 5) / 1000.0; val rm = d(v, 6); val ia = d(v, 7); val vr = d(v, 8)
        val rows = ArrayList<EqRow>()
        if (r1 > 0.0 && r2 > 0.0 && r3 > 0.0) {
            rows += r("Rx at balance = R3 × R2 ÷ R1 (Ω)", r3 * r2 / r1)
            if (rx > 0.0 && vs > 0.0) rows += r("bridge output with your Rx (V)", vs * (rx / (r3 + rx) - r2 / (r1 + r2)))
        }
        if (im > 0.0 && rm > 0.0) {
            if (ia > 0.0) { if (ia <= im) return fail("The amp range must be above the meter's own current"); val sh = im * rm / (ia - im); rows += r("shunt (Ω)", sh); rows += r("shunt power at full scale (W)", (ia - im) * (ia - im) * sh) }
            if (vr > 0.0) { val mult = vr / im - rm; if (mult < 0.0) return fail("The volt range is below what the meter needs by itself"); rows += r("series multiplier (Ω)", mult) }
        }
        if (rows.isEmpty()) return fail("Type R1, R2 and R3 for the bridge, or the meter with a range")
        return EqResult(rows, "Bridge: R1 over R2 on one side, R3 over Rx on the other. Shunt = Im × Rm ÷ (I − Im); multiplier = V ÷ Im − Rm")
    }

    /** EL26: TL431 output and constant-current resistors (v = R1 kΩ, R2 kΩ, wanted mA, zener V; 0 skips). */
    fun reference(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val r1 = d(v, 0); val r2 = d(v, 1); val ma = d(v, 2); val vz = d(v, 3)
        val rows = ArrayList<EqRow>()
        if (r1 >= 0.0 && r2 > 0.0) rows += r("TL431 output (V)", 2.495 * (1.0 + r1 / r2))
        if (ma > 0.0) {
            rows += r("LM317 as a current source: R (Ω)", 1.25 / (ma / 1000.0)); rows += r("its resistor power (mW)", 1.25 * ma)
            if (vz > 0.7) rows += r("transistor with a zener: emitter R (Ω)", (vz - 0.7) / (ma / 1000.0))
        }
        if (rows.isEmpty()) return fail("Type R1 and R2, or a wanted current")
        return EqResult(rows, "TL431: Vout = 2.495 × (1 + R1 ÷ R2), with R1 from the cathode to the reference pin; it needs at least 1 mA. LM317 current = 1.25 ÷ R")
    }

    // ---- Power ----

    /** EL27: rectifier output and ripple (v = AC volts RMS, mains Hz, load mA, capacitor µF, kind 1 half-wave 2 bridge 3 centre-tap, ripple wanted V). */
    fun rectifier(v: List<BigDecimal>): EqResult {
        val vac = d(v, 0); val f = d(v, 1); val ma = d(v, 2); val c = d(v, 3) * 1e-6; val kind = v[4].toInt(); val want = d(v, 5)
        if (vac <= 0.0 || f <= 0.0 || ma < 0.0 || c < 0.0 || want < 0.0) return fail("AC volts and Hz must be above zero; the rest not below zero")
        if (kind !in 1..3) return fail("Kind: 1 half-wave, 2 bridge, 3 centre-tap full-wave")
        val drop = if (kind == 2) 1.4 else 0.7
        val peak = vac * Math.sqrt(2.0) - drop
        if (peak <= 0.0) return fail("The AC voltage is too low for the diodes")
        val fr = if (kind == 1) f else 2.0 * f
        val rows = arrayListOf(r("peak DC (V)", peak), r("ripple frequency (Hz)", fr))
        if (c > 0.0 && ma > 0.0) { val rip = ma / 1000.0 / (fr * c); rows += r("ripple, peak to peak (V)", rip); rows += r("average DC, about (V)", peak - rip / 2.0); rows += r("lowest point (V)", peak - rip) }
        if (want > 0.0 && ma > 0.0) rows += r("capacitor for the wanted ripple (µF)", ma / 1000.0 / (fr * want) * 1e6)
        rows += r("diode reverse voltage at least (V)", (if (kind == 2) 1.0 else 2.0) * vac * Math.sqrt(2.0))
        return EqResult(rows, "Ripple = I ÷ (f × C). Use a capacitor rated well above the peak, and a transformer of about 1.6 to 1.8 times the DC current for a bridge with a big capacitor")
    }

    /** EL28: buck or boost inductor and capacitor (v = Vin, Vout, Iout A, kHz, inductor ripple %, output ripple mV). */
    fun buckBoost(v: List<BigDecimal>): EqResult {
        val vin = d(v, 0); val vout = d(v, 1); val io = d(v, 2); val f = d(v, 3) * 1000.0; val rip = d(v, 4) / 100.0; val dv = d(v, 5) / 1000.0
        if (vin <= 0.0 || vout <= 0.0 || io <= 0.0 || f <= 0.0 || rip <= 0.0) return fail("Voltages, current, frequency and ripple must be above zero")
        if (dv < 0.0) return fail("Output ripple cannot be below zero")
        if (vin == vout) return fail("Vin and Vout are the same; use a buck-boost or SEPIC")
        val rows = ArrayList<EqRow>()
        if (vout < vin) {
            val dty = vout / vin; val di = rip * io; val l = vout * (1 - dty) / (di * f)
            rows += text("converter", "buck (step-down)"); rows += r("duty (%)", dty * 100.0); rows += r("inductor (µH)", l * 1e6); rows += r("inductor peak current (A)", io + di / 2.0)
            if (dv > 0.0) rows += r("output capacitor at least (µF)", di / (8.0 * f * dv) * 1e6)
        } else {
            val dty = 1.0 - vin / vout; val iin = io / (1 - dty); val di = rip * iin; val l = vin * dty / (di * f)
            rows += text("converter", "boost (step-up)"); rows += r("duty (%)", dty * 100.0); rows += r("input current (A)", iin); rows += r("inductor (µH)", l * 1e6); rows += r("inductor and switch peak current (A)", iin + di / 2.0)
            if (dv > 0.0) rows += r("output capacitor at least (µF)", io * dty / (f * dv) * 1e6)
        }
        return EqResult(rows, "Ideal, continuous conduction, losses ignored. 20 to 40 % inductor ripple is usual. The capacitor value ignores ESR, which often sets the real ripple")
    }

    /** EL29: flyback transformer first numbers (v = lowest Vin, Vout, output W, kHz, largest duty %, efficiency %, diode drop V). */
    fun flyback(v: List<BigDecimal>): EqResult {
        val vin = d(v, 0); val vout = d(v, 1); val p = d(v, 2); val f = d(v, 3) * 1000.0; val dm = d(v, 4) / 100.0; val eff = d(v, 5) / 100.0; val vd = d(v, 6)
        if (vin <= 0.0 || vout <= 0.0 || p <= 0.0 || f <= 0.0) return fail("Voltages, power and frequency must be above zero")
        if (dm <= 0.0 || dm >= 1.0 || eff <= 0.0 || eff > 1.0 || vd < 0.0) return fail("Duty is above 0 to under 100 % and efficiency above 0 to 100 %")
        val pin = p / eff
        val lp = (vin * dm) * (vin * dm) / (2.0 * pin * f)
        val ipk = 2.0 * pin / (vin * dm)
        val n = vin * dm / ((vout + vd) * (1 - dm))
        return EqResult(listOf(r("primary inductance, at most (µH)", lp * 1e6), r("primary peak current (A)", ipk), r("primary RMS current (A)", ipk * Math.sqrt(dm / 3.0)), r("turns ratio Np : Ns", n), r("reflected voltage (V)", n * (vout + vd)), r("switch must stand, before the spike (V)", vin + n * (vout + vd))), "Boundary of discontinuous conduction at the lowest input. Use the highest input for the switch voltage and add the leakage spike (often 30 % or more)")
    }

    /** EL30: heatsink needed (v = power W, highest junction °C, air °C, junction-to-case °C/W, case-to-sink °C/W, junction-to-air °C/W). */
    fun heatsink(v: List<BigDecimal>): EqResult {
        val p = d(v, 0); val tj = d(v, 1); val ta = d(v, 2); val jc = d(v, 3); val cs = d(v, 4); val ja = d(v, 5)
        if (p <= 0.0 || tj <= ta) return fail("Power must be above zero and the junction limit above the air temperature")
        if (jc < 0.0 || cs < 0.0 || ja < 0.0) return fail("Thermal resistances cannot be below zero")
        val need = (tj - ta) / p - jc - cs
        val rows = ArrayList<EqRow>()
        if (ja > 0.0) { val bare = ta + p * ja; rows += r("junction with no heatsink (°C)", bare); rows += text("no heatsink", if (bare <= tj) "all right" else "too hot") }
        if (need > 0.0) { rows += r("heatsink, at most (°C/W)", need); rows += r("heatsink temperature (°C)", ta + p * need) } else rows += text("heatsink", "impossible: lower the power or pick a part with a smaller junction-to-case value")
        return EqResult(rows, "Tj = Ta + P × (θjc + θcs + θsa). Aim 20 to 30 °C under the absolute limit; a TO-220 alone is about 60 °C/W to air")
    }

    private val WATTS = listOf(0.125, 0.25, 0.5, 1.0, 2.0, 3.0, 5.0, 10.0, 25.0, 50.0, 100.0)
    private val FUSES = listOf(0.1, 0.2, 0.25, 0.315, 0.5, 0.63, 0.8, 1.0, 1.25, 1.6, 2.0, 2.5, 3.15, 4.0, 5.0, 6.3, 8.0, 10.0, 12.5, 16.0, 20.0, 25.0, 32.0)

    /** EL31: resistor wattage and a fuse (v = resistor Ω, volts across it, current A through it, load A for the fuse; 0 skips). */
    fun wattFuse(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val res = d(v, 0); val volt = d(v, 1); val amp = d(v, 2); val load = d(v, 3)
        val rows = ArrayList<EqRow>()
        if (res > 0.0 && (volt > 0.0 || amp > 0.0)) {
            val p = if (volt > 0.0) volt * volt / res else amp * amp * res
            rows += r("power in the resistor (W)", p); rows += text("resistor rating (twice the power)", pick(WATTS, p * 2.0, "W"))
        }
        if (load > 0.0) { rows += text("fuse (1.25 × load, next size)", pick(FUSES, load * 1.25, "A")); rows += text("slow or fast", "slow-blow (T) for motors, transformers and big capacitors; fast (F) for electronics") }
        if (rows.isEmpty()) return fail("Type the resistor with its volts or amps, or a load current")
        return EqResult(rows, "A resistor run at half its rating stays cool and lasts. The fuse protects the wire; it must be below the wire's rating")
    }

    /** EL32: capacitor dropper supply (v = mains V, Hz, load mA, output V). */
    fun dropper(v: List<BigDecimal>): EqResult {
        val vac = d(v, 0); val f = d(v, 1); val ma = d(v, 2); val vo = d(v, 3)
        if (vac <= 0.0 || f <= 0.0 || ma <= 0.0 || vo < 0.0 || vo >= vac) return fail("Mains, Hz and load must be above zero and the output below the mains voltage")
        // Bridge-rectified dropper: average DC current = 0.9 × V × 2π f C = 4√2 f C V
        val c = ma / 1000.0 / (4.0 * Math.sqrt(2.0) * f * (vac - vo / Math.sqrt(2.0)))
        return EqResult(listOf(r("dropper capacitor (µF)", c * 1e6), text("capacitor type", "X2 rated, " + num(Math.ceil(vac * 1.2 / 5.0) * 5.0) + " V AC or more"), r("its reactance (Ω)", 1.0 / (TWO_PI * f * c)), text("bleed resistor", "470 kΩ to 1 MΩ across the capacitor"), text("surge resistor", "47 to 220 Ω, 1 W or fusible, in series"), text("zener", num(vo) + " V, at least " + num(Math.ceil(vo * ma / 1000.0 * 2.0 * 10.0) / 10.0) + " W")), "DANGER: this supply is not isolated from the mains; every part of the circuit is live. Never touch or connect it to anything a person can touch. With a bridge rectifier; for small loads only (under about 50 mA)")
    }

    // ---- PCB ----

    /** EL33: trace width for a current, IPC-2221 (v = current A, rise °C, copper oz, layer 1 outer 2 inner). */
    fun traceWidth(v: List<BigDecimal>): EqResult {
        val i = d(v, 0); val dt = d(v, 1); val oz = d(v, 2); val layer = v[3].toInt()
        if (i <= 0.0 || dt <= 0.0 || oz <= 0.0) return fail("Current, temperature rise and copper weight must be above zero")
        if (layer != 1 && layer != 2) return fail("Layer: 1 outer, 2 inner")
        val k = if (layer == 1) 0.048 else 0.024
        val area = Math.pow(i / (k * Math.pow(dt, 0.44)), 1.0 / 0.725)
        val mil = area / (oz * 1.378)
        return EqResult(listOf(r("width (mm)", mil * 0.0254), r("width (mil)", mil), r("cross-section (mil²)", area), r("copper thickness (µm)", oz * 34.8)), "IPC-2221: I = k × ΔT^0.44 × A^0.725 with k = 0.048 outside and 0.024 inside. Valid to about 35 A and 400 mil; 10 °C rise is a safe choice")
    }

    /** EL34: a plated via (v = drill mm, plating µm, board mm, rise °C). */
    fun via(v: List<BigDecimal>): EqResult {
        val dia = d(v, 0); val plate = d(v, 1) / 1000.0; val h = d(v, 2); val dt = d(v, 3)
        if (dia <= 0.0 || plate <= 0.0 || h <= 0.0 || dt <= 0.0) return fail("All values must be above zero")
        val area = Math.PI * (dia + plate) * plate
        val res = 1.9e-5 * h / area
        val mil2 = area / (0.0254 * 0.0254)
        val amp = 0.048 * Math.pow(dt, 0.44) * Math.pow(mil2, 0.725)
        val hin = h / 25.4; val din = dia / 25.4
        return EqResult(listOf(r("resistance (mΩ)", res * 1000.0), r("current for that rise, about (A)", amp), r("inductance (nH)", 5.08 * hin * (Math.log(4.0 * hin / din) + 1.0)), r("thermal resistance (°C/W)", h / 1000.0 / (385.0 * area * 1e-6))), "The barrel is taken as a copper tube (plated copper 1.9 × 10⁻⁵ Ω·mm). Use several vias for power and keep them short for fast signals")
    }

    /** EL35: resistance and drop of a trace (v = length mm, width mm, copper oz, current A, temperature °C). */
    fun traceDrop(v: List<BigDecimal>): EqResult {
        val len = d(v, 0); val w = d(v, 1); val oz = d(v, 2); val i = d(v, 3); val t = d(v, 4)
        if (len <= 0.0 || w <= 0.0 || oz <= 0.0 || i < 0.0) return fail("Length, width and copper weight must be above zero")
        val rho = 1.724e-5 * (1.0 + 0.00393 * (t - 20.0))
        val res = rho * len / (w * oz * 0.0348)
        val rows = arrayListOf(r("resistance (mΩ)", res * 1000.0))
        if (i > 0.0) { rows += r("voltage drop (mV)", res * i * 1000.0); rows += r("heat in the trace (mW)", res * i * i * 1000.0) }
        return EqResult(rows, "R = ρ × length ÷ (width × thickness); 1 oz copper is 34.8 µm thick and copper gains 0.39 % for each °C")
    }

    /** EL36: characteristic impedance (v = kind 1 microstrip 2 stripline, width mm, height mm, copper µm, εr). */
    fun impedance(v: List<BigDecimal>): EqResult {
        val kind = v[0].toInt(); val w = d(v, 1); val h = d(v, 2); val t = d(v, 3) / 1000.0; val er = d(v, 4)
        if (kind != 1 && kind != 2) return fail("Kind: 1 microstrip (outer layer), 2 stripline (between two planes)")
        if (w <= 0.0 || h <= 0.0 || t <= 0.0 || er < 1.0) return fail("Width, height and copper must be above zero and εr 1 or more")
        val z = if (kind == 1) 87.0 / Math.sqrt(er + 1.41) * Math.log(5.98 * h / (0.8 * w + t)) else 60.0 / Math.sqrt(er) * Math.log(4.0 * h / (0.67 * Math.PI * (0.8 * w + t)))
        if (z <= 0.0 || z.isNaN()) return fail("The trace is too wide for this formula")
        val delay = if (kind == 1) 3.337 * Math.sqrt(0.475 * er + 0.67) else 3.337 * Math.sqrt(er)
        return EqResult(listOf(r("Z₀ (Ω)", z), r("delay (ps/mm)", delay), r("capacitance (pF/cm)", delay / z * 10.0), r("inductance (nH/cm)", delay * z / 100.0)), "IPC-2141 formulas, good to about 5 % for a width of 0.1 to 2 times the height. Stripline: height is the distance between the two planes. FR-4 εr is about 4.2 to 4.6")
    }

    /** EL37: differential impedance and crosstalk (v = single Z₀ Ω, gap mm, height mm). */
    fun diffPair(v: List<BigDecimal>): EqResult {
        val z = d(v, 0); val s = d(v, 1); val h = d(v, 2)
        if (z <= 0.0 || s <= 0.0 || h <= 0.0) return fail("All values must be above zero")
        val x = 1.0 / (1.0 + (s / h) * (s / h))
        return EqResult(listOf(r("differential impedance, microstrip (Ω)", 2.0 * z * (1.0 - 0.48 * Math.exp(-0.96 * s / h))), r("differential impedance, stripline (Ω)", 2.0 * z * (1.0 - 0.347 * Math.exp(-2.9 * s / (2.0 * h)))), r("crosstalk between two traces at this gap (dB)", 20.0 * log10(x)), r("gap for −40 dB crosstalk (mm)", h * Math.sqrt(99.0))), "Crosstalk estimate 1 ÷ (1 + (gap ÷ height)²), a worst case for long parallel runs. Keep other signals three widths away from a pair")
    }

    /** EL38: conductor spacing for a voltage, IPC-2221 (v = peak volts). */
    fun clearance(v: List<BigDecimal>): EqResult {
        val volt = d(v, 0)
        if (volt <= 0.0) return fail("The voltage must be above zero")
        val outer = when { volt <= 30.0 -> 0.1; volt <= 150.0 -> 0.6; volt <= 300.0 -> 1.25; volt <= 500.0 -> 2.5; else -> 2.5 + (volt - 500.0) * 0.005 }
        val inner = when { volt <= 30.0 -> 0.05; volt <= 100.0 -> 0.1; volt <= 300.0 -> 0.2; volt <= 500.0 -> 0.25; else -> 0.25 + (volt - 500.0) * 0.0025 }
        val coated = when { volt <= 15.0 -> 0.05; volt <= 30.0 -> 0.05; volt <= 50.0 -> 0.13; volt <= 150.0 -> 0.4; volt <= 300.0 -> 0.4; volt <= 500.0 -> 0.8; else -> 0.8 + (volt - 500.0) * 0.00305 }
        return EqResult(listOf(r("outer layer, bare (mm)", outer), r("outer layer, coated (mm)", coated), r("inner layer (mm)", inner)), "IPC-2221 minimum electrical spacing (tables B2, B4, B1) for functional insulation below 3050 m. Mains safety (creepage) follows the product safety standard instead and is much larger, often 3 to 8 mm")
    }

    /** EL39: air-core coil and toroid (v = coil diameter mm, coil length mm, turns, wanted µH, AL nH per turn²; 0 skips). */
    fun coil(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val dia = d(v, 0) / 25.4; val len = d(v, 1) / 25.4; val n = d(v, 2); val want = d(v, 3); val al = d(v, 4)
        val rows = ArrayList<EqRow>()
        if (dia > 0.0 && len > 0.0) {
            if (n > 0.0) rows += r("air coil (µH)", dia * dia * n * n / (18.0 * dia + 40.0 * len))
            if (want > 0.0) rows += r("air coil turns for the wanted µH", Math.sqrt(want * (18.0 * dia + 40.0 * len)) / dia)
        }
        if (al > 0.0) {
            if (n > 0.0) rows += r("core with this AL (µH)", al * n * n / 1000.0)
            if (want > 0.0) rows += r("turns on the core for the wanted µH", Math.sqrt(want * 1000.0 / al))
        }
        if (rows.isEmpty()) return fail("Type the coil diameter and length with turns or a wanted µH, or the AL of a core")
        return EqResult(rows, "Wheeler's formula for a single-layer air coil (good to 1 % when the length is over 0.4 of the diameter). Core: L = AL × N²")
    }

    private val PACKAGES = listOf("0201" to "0.6 × 0.3 mm, 1/20 W", "0402" to "1.0 × 0.5 mm, 1/16 W", "0603" to "1.6 × 0.8 mm, 1/10 W", "0805" to "2.0 × 1.25 mm, 1/8 W", "1206" to "3.2 × 1.6 mm, 1/4 W", "1210" to "3.2 × 2.5 mm, 1/2 W", "1812" to "4.5 × 3.2 mm, 3/4 W", "2010" to "5.0 × 2.5 mm, 3/4 W", "2512" to "6.3 × 3.2 mm, 1 W")

    /** EL40: chip package size and a BGA pad (v = imperial code such as 603, BGA ball pitch mm; 0 skips). */
    fun smdPackage(v: List<BigDecimal>): EqResult {
        val code = v[0].toInt(); val pitch = d(v, 1)
        if (code < 0 || pitch < 0.0) return fail("Values cannot be below zero")
        val rows = ArrayList<EqRow>()
        if (code > 0) {
            val name = code.toString().padStart(4, '0')
            val p = PACKAGES.firstOrNull { it.first == name } ?: return fail("Codes: " + PACKAGES.joinToString(", ") { it.first })
            rows += text("package", name + " (imperial)"); rows += text("size and usual resistor rating", p.second)
        }
        if (pitch > 0.0) { rows += r("BGA ball, about (mm)", pitch * 0.6); rows += r("BGA pad, about (mm)", pitch * 0.5); rows += text("escape routing", if (pitch >= 0.8) "a trace fits between pads" else if (pitch >= 0.5) "via-in-pad or fine 0.1 mm rules" else "micro-vias (HDI) needed") }
        if (rows.isEmpty()) return fail("Type a package code such as 603, or a BGA pitch")
        return EqResult(rows, "Imperial codes are hundredths of an inch (0603 = 0.06 × 0.03 in). The BGA sizes are rules of thumb; the maker's land pattern comes first")
    }

    /** EL41: mil, mm and copper weight (v = mil, mm, copper oz; 0 skips). */
    fun milMm(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val mil = d(v, 0); val mm = d(v, 1); val oz = d(v, 2)
        val rows = ArrayList<EqRow>()
        if (mil > 0.0) { rows += r("mil → mm", mil * 0.0254); rows += r("mil → µm", mil * 25.4) }
        if (mm > 0.0) { rows += r("mm → mil", mm / 0.0254); rows += r("mm → inch", mm / 25.4) }
        if (oz > 0.0) { rows += r("copper thickness (µm)", oz * 34.8); rows += r("copper thickness (mil)", oz * 1.37); rows += r("sheet resistance at 20 °C (mΩ per square)", 17.24 / (oz * 34.8)) }
        if (rows.isEmpty()) return fail("Type at least one value")
        return EqResult(rows, "1 mil = 0.001 inch = 0.0254 mm; 1 oz/ft² of copper is 34.8 µm thick")
    }

    // ---- Radio ----

    /** EL42: decibels and sine-wave values (v = dBm, ratio, peak V, system Ω; 0 skips the ratio or the peak). */
    fun decibel(v: List<BigDecimal>): EqResult {
        val dbm = d(v, 0); val ratio = d(v, 1); val pk = d(v, 2); val z = d(v, 3)
        if (z <= 0.0) return fail("The system impedance must be above zero (50 for radio, 600 for audio)")
        if (ratio < 0.0 || pk < 0.0) return fail("Ratio and peak cannot be below zero")
        val mw = Math.pow(10.0, dbm / 10.0)
        val vr = Math.sqrt(mw / 1000.0 * z)
        val rows = arrayListOf(r("power (mW)", mw), r("voltage RMS in that load (V)", vr), r("dBµV", 20.0 * log10(vr * 1e6)), r("dBW", dbm - 30.0))
        if (ratio > 0.0) { rows += r("ratio as power dB", 10.0 * log10(ratio)); rows += r("ratio as voltage dB", 20.0 * log10(ratio)) }
        if (pk > 0.0) { val rms = pk / Math.sqrt(2.0); rows += r("sine RMS (V)", rms); rows += r("sine peak to peak (V)", 2.0 * pk); rows += r("sine rectified average (V)", pk * 2.0 / Math.PI); rows += r("that sine in dBm", 10.0 * log10(rms * rms / z * 1000.0)) }
        return EqResult(rows, "dBm is power against 1 mW; 0 dBm in 50 Ω is 0.2236 V RMS. Power dB = 10 log, voltage dB = 20 log")
    }

    /** EL43: wavelength and band of a frequency (v = MHz, velocity factor). */
    fun band(v: List<BigDecimal>): EqResult {
        val f = d(v, 0); val vf = d(v, 1)
        if (f <= 0.0) return fail("The frequency must be above zero")
        if (vf <= 0.0 || vf > 1.0) return fail("Velocity factor is above 0 to 1 (1 in air, about 0.66 in solid coax)")
        val lam = 299.792458 / f
        val name = when { f < 0.03 -> "VLF or lower"; f < 0.3 -> "LF (long wave)"; f < 3.0 -> "MF (medium wave)"; f < 30.0 -> "HF (short wave)"; f < 300.0 -> "VHF"; f < 3000.0 -> "UHF"; f < 30000.0 -> "SHF (microwave)"; f < 300000.0 -> "EHF (millimetre wave)"; else -> "above EHF" }
        return EqResult(listOf(text("band", name), r("wavelength in air (m)", lam), r("wavelength in the cable (m)", lam * vf), r("quarter wave in the cable (m)", lam * vf / 4.0), r("period (ns)", 1000.0 / f)), "λ = 300 ÷ MHz metres. ITU band names by decade")
    }

    /** EL44: resistive attenuator pads (v = attenuation dB, impedance Ω). */
    fun attenuator(v: List<BigDecimal>): EqResult {
        val db = d(v, 0); val z = d(v, 1)
        if (db <= 0.0 || z <= 0.0) return fail("Attenuation and impedance must be above zero")
        val k = Math.pow(10.0, db / 20.0)
        return EqResult(
            listOf(r("T pad: each series arm (Ω)", z * (k - 1) / (k + 1)), r("T pad: shunt (Ω)", 2.0 * z * k / (k * k - 1)), r("π pad: each shunt (Ω)", z * (k + 1) / (k - 1)), r("π pad: series (Ω)", z * (k * k - 1) / (2.0 * k)), r("power passed (%)", 100.0 / (k * k))),
            "Matched pads for the same impedance on both sides. T: series, shunt, series. π: shunt, series, shunt",
        )
    }

    /** EL45: antenna lengths and dish gain (v = MHz, dish diameter m, dish efficiency %; dish 0 skips). */
    fun antenna(v: List<BigDecimal>): EqResult {
        val f = d(v, 0); val dish = d(v, 1); val eff = d(v, 2) / 100.0
        if (f <= 0.0) return fail("The frequency must be above zero")
        if (dish < 0.0 || eff <= 0.0 || eff > 1.0) return fail("Dish cannot be below zero and efficiency is above 0 to 100 %")
        val lam = 299.792458 / f
        val rows = arrayListOf(r("half-wave dipole, end to end (m)", 142.65 / f), r("each dipole leg (m)", 71.3 / f), r("quarter-wave vertical (m)", 71.3 / f), r("5/8-wave vertical (m)", 0.625 * lam), r("full-wave loop (m)", 306.3 / f))
        if (dish > 0.0) { val g = eff * Math.pow(Math.PI * dish / lam, 2.0); rows += r("dish gain (dBi)", 10.0 * log10(g)); rows += r("dish beam width (°)", 70.0 * lam / dish) }
        return EqResult(rows, "Wire lengths include the usual 5 % shortening (143 ÷ MHz); trim for lowest SWR. Dipole gain is 2.15 dBi")
    }

    /** EL46: mismatch and an L matching network (v = load R Ω, load X Ω, Z₀ Ω, MHz; MHz 0 skips the network). */
    fun matching(v: List<BigDecimal>): EqResult {
        val rl = d(v, 0); val xl = d(v, 1); val z0 = d(v, 2); val f = d(v, 3) * 1e6
        if (rl <= 0.0 || z0 <= 0.0 || f < 0.0) return fail("Load resistance and Z₀ must be above zero")
        val gm = Math.hypot(rl - z0, xl) / Math.hypot(rl + z0, xl)
        val rows = arrayListOf(r("reflection |Γ|", gm))
        if (gm < 1.0) { rows += r("VSWR", (1 + gm) / (1 - gm)); if (gm > 0.0) rows += r("return loss (dB)", -20.0 * log10(gm)); rows += r("mismatch loss (dB)", -10.0 * log10(1 - gm * gm)); rows += r("power reflected (%)", gm * gm * 100.0) }
        if (f > 0.0 && xl == 0.0 && rl != z0) {
            val hi = Math.max(rl, z0); val lo = Math.min(rl, z0); val q = Math.sqrt(hi / lo - 1.0)
            rows += r("L network Q", q); rows += r("series inductor, on the low side (nH)", q * lo / (TWO_PI * f) * 1e9); rows += r("shunt capacitor, across the high side (pF)", q / hi / (TWO_PI * f) * 1e12)
        }
        return EqResult(rows, "The L network (low-pass form) is given for a purely resistive load: the series L joins the smaller resistance and the shunt C lies across the larger one. A Smith chart is not drawn")
    }

    /** EL47: radio link budget (v = transmit dBm, transmit gain dBi, receive gain dBi, MHz, km, other losses dB, receiver sensitivity dBm). */
    fun linkBudget(v: List<BigDecimal>): EqResult {
        val pt = d(v, 0); val gt = d(v, 1); val gr = d(v, 2); val f = d(v, 3); val km = d(v, 4); val loss = d(v, 5); val sens = d(v, 6)
        if (f <= 0.0 || km <= 0.0) return fail("Frequency and distance must be above zero")
        if (loss < 0.0) return fail("Losses cannot be below zero")
        val fspl = 32.44 + 20.0 * log10(f) + 20.0 * log10(km)
        val pr = pt + gt + gr - fspl - loss
        val margin = pr - sens
        return EqResult(listOf(r("free-space loss (dB)", fspl), r("EIRP (dBm)", pt + gt), r("received (dBm)", pr), r("fade margin (dB)", margin), text("link", if (margin >= 20.0) "strong" else if (margin >= 10.0) "workable" else if (margin >= 0.0) "marginal" else "will not work"), r("range with 10 dB margin, free space (km)", km * Math.pow(10.0, (margin - 10.0) / 20.0))), "Free-space loss = 32.44 + 20 log MHz + 20 log km; needs a clear line of sight and first Fresnel zone. Aim for 10 to 20 dB of margin")
    }

    // ---- Digital ----

    /** Prime implicants of the given minterms of [vars] variables, each as (value bits, mask of the bits that count). */
    private fun primes(minterms: List<Int>, vars: Int): List<Pair<Int, Int>> {
        var current = minterms.map { it to ((1 shl vars) - 1) }.toSet()
        val result = LinkedHashSet<Pair<Int, Int>>()
        while (current.isNotEmpty()) {
            val used = HashSet<Pair<Int, Int>>(); val next = LinkedHashSet<Pair<Int, Int>>()
            val list = current.toList()
            for (i in list.indices) for (j in i + 1 until list.size) {
                val a = list[i]; val b = list[j]
                if (a.second != b.second) continue
                val diff = (a.first xor b.first) and a.second
                if (Integer.bitCount(diff) == 1) { next += (a.first and diff.inv()) to (a.second and diff.inv()); used += a; used += b }
            }
            list.filter { it !in used }.forEach { result += it }
            current = next
        }
        return result.toList()
    }

    /** The smallest sum of products of a truth table: [outputs] holds the output of each row (0 or 1), 2ⁿ rows. */
    fun minimise(outputs: List<Int>): String {
        val vars = Integer.numberOfTrailingZeros(outputs.size)
        val ones = outputs.indices.filter { outputs[it] == 1 }
        if (ones.isEmpty()) return "0"
        if (ones.size == outputs.size) return "1"
        val pis = primes(ones, vars)
        fun covers(p: Pair<Int, Int>, m: Int) = (m and p.second) == (p.first and p.second)
        val left = ones.toMutableSet(); val chosen = ArrayList<Pair<Int, Int>>()
        // Essential implicants first, then the one that covers most of what is left
        for (m in ones) { val c = pis.filter { covers(it, m) }; if (c.size == 1 && c[0] !in chosen) { chosen += c[0]; left.removeAll { covers(c[0], it) } } }
        while (left.isNotEmpty()) { val best = pis.filter { it !in chosen }.maxByOrNull { p -> left.count { covers(p, it) } } ?: break; chosen += best; left.removeAll { covers(best, it) } }
        val names = "ABCD".take(vars)
        return chosen.joinToString(" + ") { p -> (0 until vars).mapNotNull { i -> val bit = 1 shl (vars - 1 - i); if (p.second and bit == 0) null else names[i] + (if (p.first and bit == 0) "'" else "") }.joinToString("") }
    }

    private fun kmapOf(vars: Int, v: List<BigDecimal>): EqResult {
        val rows = 1 shl vars
        val out = (0 until rows).map { v[it].toInt() }
        if (out.any { it !in 0..1 }) return fail("Every output is 0 or 1")
        val ones = out.indices.filter { out[it] == 1 }
        return EqResult(listOf(text("simplest sum of products", minimise(out)), text("minterms", if (ones.isEmpty()) "none" else "Σm(" + ones.joinToString(", ") + ")"), text("complement, simplest", minimise(out.map { 1 - it })), text("rows with 1", "${ones.size} of $rows")), "A is the highest bit; the boxes are the rows of the truth table from 0 up (m0, m1, m2 …). A' means NOT A")
    }

    /** EL48: Karnaugh-map minimising of three variables (v = the output of each row from 000 to 111). */
    fun kmap3(v: List<BigDecimal>): EqResult = kmapOf(3, v)

    /** EL48: Karnaugh-map minimising of four variables (v = the output of each row from 0000 to 1111). */
    fun kmap4(v: List<BigDecimal>): EqResult = kmapOf(4, v)

    /** EL50: ADC and DAC numbers (v = bits, reference V, input V, a code; code −1 skips). */
    fun adc(v: List<BigDecimal>): EqResult {
        val bits = v[0].toInt(); val ref = d(v, 1); val vin = d(v, 2); val code = d(v, 3)
        if (bits !in 1..32) return fail("Bits are from 1 to 32")
        if (ref <= 0.0) return fail("The reference must be above zero")
        val steps = Math.pow(2.0, bits.toDouble())
        val lsb = ref / steps
        val rows = arrayListOf(r("steps", steps), r("1 LSB (mV)", lsb * 1000.0), r("ideal SNR (dB)", 6.02 * bits + 1.76))
        if (vin >= 0.0) rows += r("code for the input", Math.min(steps - 1.0, Math.floor(vin / lsb)))
        if (code >= 0.0) { if (code > steps - 1.0) return fail("The code is above the largest one, ${num(steps - 1.0, 12)}"); rows += r("voltage of the code (V)", code * lsb) }
        return EqResult(rows, "LSB = reference ÷ 2ⁿ; an ideal converter has SNR = 6.02 n + 1.76 dB. Real effective bits are fewer")
    }

    /** EL51: UART divider, timer and PWM (v = clock Hz, baud, prescaler, timer bits, wanted Hz; 0 skips). */
    fun timer(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val clk = d(v, 0); val baud = d(v, 1); val pre = d(v, 2); val bits = v[3].toInt(); val want = d(v, 4)
        if (clk <= 0.0) return fail("The clock must be above zero")
        val rows = ArrayList<EqRow>()
        if (baud > 0.0) {
            val div = Math.max(0.0, Math.round(clk / (16.0 * baud) - 1.0).toDouble())
            val real = clk / (16.0 * (div + 1.0)); val err = (real - baud) / baud * 100.0
            rows += r("UART divider (16× sampling)", div); rows += r("real baud", real); rows += r("baud error (%)", err); rows += text("baud", if (Math.abs(err) <= 2.0) "all right (within 2 %)" else "error too large: pick another clock or baud")
        }
        if (pre > 0.0 && bits in 1..32) {
            val top = Math.pow(2.0, bits.toDouble())
            rows += r("timer tick (µs)", pre / clk * 1e6); rows += r("overflow rate (Hz)", clk / (pre * top)); rows += r("overflow period (ms)", pre * top / clk * 1000.0)
            if (want > 0.0) { val cmp = clk / (pre * want) - 1.0; rows += r("compare value for the wanted Hz (CTC)", Math.round(cmp).toDouble()); rows += text("compare value", if (cmp < 1.0) "too small: lower the prescaler" else if (cmp > top - 1.0) "does not fit: raise the prescaler" else "fits the timer") }
        }
        if (rows.isEmpty()) return fail("Type a baud rate, or a prescaler with the timer bits")
        return EqResult(rows, "AVR-style formulas: divider = clock ÷ (16 × baud) − 1; compare = clock ÷ (prescaler × Hz) − 1. A toggled pin gives half that frequency")
    }

    /** EL52: I²C pull-ups and CAN bit timing (v = bus V, bus pF, I²C mode 1-3, CAN clock MHz, CAN kbit/s, quanta a bit; 0 skips CAN). */
    fun bus(v: List<BigDecimal>): EqResult {
        val vcc = d(v, 0); val cb = d(v, 1) * 1e-12; val mode = v[2].toInt(); val clk = d(v, 3) * 1e6; val rate = d(v, 4) * 1000.0; val tq = v[5].toInt()
        if (vcc <= 0.4 || cb <= 0.0) return fail("Bus voltage must be above 0.4 V and the capacitance above zero")
        val (tr, sink, name) = when (mode) { 1 -> Triple(1000e-9, 0.003, "standard, 100 kHz"); 2 -> Triple(300e-9, 0.003, "fast, 400 kHz"); 3 -> Triple(120e-9, 0.020, "fast plus, 1 MHz"); else -> return fail("I²C mode: 1 standard, 2 fast, 3 fast plus") }
        val rmin = (vcc - 0.4) / sink; val rmax = tr / (0.8473 * cb)
        val rows = arrayListOf(text("I²C mode", name), r("pull-up, smallest (Ω)", rmin), r("pull-up, largest (Ω)", rmax), text("pull-up", if (rmax < rmin) "the bus has too much capacitance for this speed" else "use about " + nearE24(Math.sqrt(rmin * rmax))))
        if (clk > 0.0 && rate > 0.0) {
            if (tq !in 8..25) return fail("Time quanta a bit are from 8 to 25")
            val brp = clk / (rate * tq)
            rows += r("CAN prescaler (BRP)", brp); rows += text("CAN prescaler", if (Math.abs(brp - Math.round(brp)) < 1e-6 && brp >= 1.0) "a whole number: exact bit rate" else "not whole: try another number of quanta")
            val seg1 = Math.round(tq * 0.875).toInt() - 1
            rows += text("CAN segments for an 87.5 % sample point", "sync 1, prop + seg1 = $seg1, seg2 = ${tq - 1 - seg1}")
        }
        return EqResult(rows, "I²C: smallest = (V − 0.4) ÷ sink current, largest = rise time ÷ (0.8473 × bus capacitance). CAN: bit time = quanta × prescaler ÷ clock, with 120 Ω at each end of the bus")
    }

    private val SEGMENTS = listOf(0x3F, 0x06, 0x5B, 0x4F, 0x66, 0x6D, 0x7D, 0x07, 0x7F, 0x6F, 0x77, 0x7C, 0x39, 0x5E, 0x79, 0x71)

    /** EL53: seven-segment codes and the segment resistor (v = digit 0-15, supply V, LED V, segment mA). */
    fun sevenSegment(v: List<BigDecimal>): EqResult {
        val dgt = v[0].toInt(); val vcc = d(v, 1); val vf = d(v, 2); val ma = d(v, 3)
        if (dgt !in 0..15) return fail("The digit is from 0 to 15 (10 to 15 show A to F)")
        if (vcc < 0.0 || vf < 0.0 || ma < 0.0) return fail("Values cannot be below zero")
        val code = SEGMENTS[dgt]
        val on = "abcdefg".filterIndexed { i, _ -> code and (1 shl i) != 0 }
        val rows = arrayListOf(text("shows", "0123456789AbCdEF"[dgt].toString()), text("segments lit", on.toList().joinToString(" ")), text("common cathode (bit 0 = a)", "0x%02X".format(java.util.Locale.ROOT, code)), text("common anode", "0x%02X".format(java.util.Locale.ROOT, code.inv() and 0x7F)))
        if (vcc > vf && ma > 0.0) { val res = (vcc - vf) / (ma / 1000.0); rows += r("resistor for each segment (Ω)", res); rows += text("use", nearE24(res)) }
        return EqResult(rows, "Bit order g f e d c b a with a as bit 0 and the decimal point left out. One resistor for every segment, never one shared on the common pin")
    }

    // ---- Sensors and actuators ----

    /** EL55: NTC thermistor by the Beta equation (v = R at 25 °C in Ω, Beta K, measured Ω, a temperature °C; 0 measured skips). */
    fun ntc(v: List<BigDecimal>): EqResult {
        val r0 = d(v, 0); val beta = d(v, 1); val rm = d(v, 2); val t = d(v, 3)
        if (r0 <= 0.0 || beta <= 0.0 || rm < 0.0) return fail("R25 and Beta must be above zero")
        if (t < -55.0 || t > 300.0) return fail("Temperature is from −55 to 300 °C")
        val rows = ArrayList<EqRow>()
        if (rm > 0.0) rows += r("temperature of the measured resistance (°C)", 1.0 / (1.0 / 298.15 + Math.log(rm / r0) / beta) - 273.15)
        val rt = r0 * Math.exp(beta * (1.0 / (t + 273.15) - 1.0 / 298.15))
        rows += r("resistance at ${num(t)} °C (Ω)", rt); rows += r("sensitivity there (% per °C)", -beta / Math.pow(t + 273.15, 2.0) * 100.0)
        return EqResult(rows, "1/T = 1/298.15 + ln(R ÷ R25) ÷ B. Good to about 1 °C over 0 to 50 °C; the Steinhart-Hart equation is better over a wide range")
    }

    /** EL55: PT100 or PT1000 (v = R at 0 °C, measured Ω, a temperature °C; 0 measured skips). */
    fun pt100(v: List<BigDecimal>): EqResult {
        val r0 = d(v, 0); val rm = d(v, 1); val t = d(v, 2)
        if (r0 <= 0.0 || rm < 0.0) return fail("R0 must be above zero (100 or 1000)")
        if (t < 0.0 || t > 850.0) return fail("This formula covers 0 to 850 °C")
        val a = 3.9083e-3; val b = -5.775e-7
        val rows = ArrayList<EqRow>()
        if (rm > 0.0) {
            val disc = a * a - 4.0 * b * (1.0 - rm / r0)
            if (disc < 0.0 || rm < r0) return fail("The measured resistance is outside 0 to 850 °C")
            rows += r("temperature of the measured resistance (°C)", (-a + Math.sqrt(disc)) / (2.0 * b))
        }
        rows += r("resistance at ${num(t)} °C (Ω)", r0 * (1.0 + a * t + b * t * t))
        return EqResult(rows, "IEC 60751: R = R0 (1 + A t + B t²) with A = 3.9083 × 10⁻³ and B = −5.775 × 10⁻⁷, for 0 °C and above. Lead resistance adds error to a 2-wire PT100: about 2.6 °C for each ohm")
    }

    /** EL55: thermocouple estimate (v = type 1 K, 2 J, 3 T, 4 E; measured mV; cold junction °C). */
    fun thermocouple(v: List<BigDecimal>): EqResult {
        val type = v[0].toInt(); val mv = d(v, 1); val cold = d(v, 2)
        val (name, uv) = when (type) { 1 -> "K" to 41.0; 2 -> "J" to 52.0; 3 -> "T" to 43.0; 4 -> "E" to 68.0; else -> return fail("Type: 1 K, 2 J, 3 T, 4 E") }
        return EqResult(listOf(text("type", name), r("average sensitivity (µV/°C)", uv), r("hot junction, about (°C)", cold + mv * 1000.0 / uv)), "A straight-line estimate with the average sensitivity; real thermocouples curve, so the error can reach several °C (more for type T and at the extremes). Use the standard tables or a converter chip for real work")
    }

    /** EL56: a 4-20 mA loop (v = loop mA, range low, range high, supply V, transmitter needs V, wire Ω). */
    fun loop420(v: List<BigDecimal>): EqResult {
        val ma = d(v, 0); val lo = d(v, 1); val hi = d(v, 2); val vs = d(v, 3); val vt = d(v, 4); val wire = d(v, 5)
        if (hi == lo) return fail("The two ends of the range must differ")
        if (vs < 0.0 || vt < 0.0 || wire < 0.0) return fail("Values cannot be below zero")
        val pct = (ma - 4.0) / 16.0
        val rows = arrayListOf(r("value", lo + pct * (hi - lo)), r("of range (%)", pct * 100.0), r("across a 250 Ω resistor (V)", ma * 0.25), text("loop", if (ma < 3.6) "below 3.6 mA: broken wire or sensor fault" else if (ma > 21.0) "above 21 mA: short or sensor fault" else "in range"))
        if (vs > 0.0) { val max = (vs - vt) / 0.020 - wire; rows += r("largest load resistor (Ω)", max); rows += text("250 Ω receiver", if (max >= 250.0) "all right" else "supply too low") }
        return EqResult(rows, "value = low + (mA − 4) ÷ 16 × span. The supply must cover the transmitter (often 12 V), the wire and the load at 20 mA")
    }

    /** EL57: light sensor divider and optocoupler (v = supply V, fixed R Ω, LDR Ω, input V, LED V, input R Ω, CTR %; 0 skips a part). */
    fun optical(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val vcc = d(v, 0); val rf = d(v, 1); val ldr = d(v, 2); val vin = d(v, 3); val vf = d(v, 4); val rin = d(v, 5); val ctr = d(v, 6) / 100.0
        val rows = ArrayList<EqRow>()
        if (vcc > 0.0 && rf > 0.0 && ldr > 0.0) { rows += r("LDR on top, output across the fixed R (V)", vcc * rf / (rf + ldr)); rows += r("LDR at the bottom, output across the LDR (V)", vcc * ldr / (rf + ldr)) }
        if (vin > vf && rin > 0.0) {
            val iff = (vin - vf) / rin
            rows += r("optocoupler LED current (mA)", iff * 1000.0)
            if (ctr > 0.0 && vcc > 0.0) { val ic = iff * ctr; rows += r("output current available (mA)", ic * 1000.0); rows += r("pull-up, smallest for a full switch (Ω)", vcc / ic * 2.0) }
        }
        if (rows.isEmpty()) return fail("Type the supply with both resistors, or the optocoupler input")
        return EqResult(rows, "Pick the fixed resistor near the LDR's resistance at the light level you want to detect. Optocoupler: output current = LED current × CTR; the pull-up is doubled for margin because CTR falls with age")
    }

    /** EL58: servo pulse and stepper motion (v = servo angle °, steps a turn, microsteps, mm a turn, step Hz; 0 skips). */
    fun motion(v: List<BigDecimal>): EqResult {
        val ang = d(v, 0); val steps = d(v, 1); val micro = d(v, 2); val lead = d(v, 3); val hz = d(v, 4)
        if (ang < 0.0 || ang > 180.0) return fail("Servo angle is from 0 to 180°")
        if (steps < 0.0 || micro < 0.0 || lead < 0.0 || hz < 0.0) return fail("Values cannot be below zero")
        val pulse = 1.0 + ang / 180.0
        val rows = arrayListOf(r("servo pulse (ms)", pulse), r("duty at 50 Hz (%)", pulse / 20.0 * 100.0), r("8-bit PWM value at 50 Hz", Math.round(pulse / 20.0 * 255.0).toDouble()))
        if (steps > 0.0 && micro > 0.0) {
            val per = steps * micro
            rows += r("pulses a turn", per); rows += r("angle a pulse (°)", 360.0 / per)
            if (lead > 0.0) { rows += r("steps per mm", per / lead); rows += r("one pulse moves (µm)", lead / per * 1000.0) }
            if (hz > 0.0) { rows += r("speed (rpm)", hz / per * 60.0); if (lead > 0.0) rows += r("speed (mm/min)", hz / per * lead * 60.0) }
        }
        return EqResult(rows, "Standard hobby servo: 1 ms at 0°, 2 ms at 180°, every 20 ms (many go 0.5 to 2.5 ms). mm a turn: screw lead, or belt pitch × pulley teeth")
    }

    /** EL59: amplifier voltages and a speaker crossover (v = power W, speaker Ω, crossover Hz; 0 skips the crossover). */
    fun audio(v: List<BigDecimal>): EqResult {
        val p = d(v, 0); val z = d(v, 1); val f = d(v, 2)
        if (p <= 0.0 || z <= 0.0 || f < 0.0) return fail("Power and speaker impedance must be above zero")
        val vr = Math.sqrt(p * z); val pk = vr * Math.sqrt(2.0)
        val rows = arrayListOf(r("output RMS (V)", vr), r("output peak (V)", pk), r("peak current (A)", pk / z), r("supply rails, about ± (V)", pk + 3.0), r("class AB heat at worst, about (W)", 0.41 * p))
        if (f > 0.0) {
            rows += r("6 dB: series capacitor for the tweeter (µF)", 1e6 / (TWO_PI * f * z)); rows += r("6 dB: series inductor for the woofer (mH)", z / (TWO_PI * f) * 1000.0)
            rows += r("12 dB Butterworth: capacitors (µF)", 0.1125 / (f * z) * 1e6); rows += r("12 dB Butterworth: inductors (mH)", 0.2251 * z / f * 1000.0)
        }
        return EqResult(rows, "Sine power into a resistive load. A class B or AB output stage heats most at about 40 % of full power, where it wastes about 0.41 × the full power. Crossover values assume the speaker is a plain resistance, which it is not; treat them as a start")
    }

    private val METALS = listOf("copper" to (1.68e-8 to 0.0039), "silver" to (1.59e-8 to 0.0038), "gold" to (2.44e-8 to 0.0034), "aluminium" to (2.82e-8 to 0.0039), "tungsten" to (5.6e-8 to 0.0045), "brass" to (7.0e-8 to 0.0015), "iron" to (1.0e-7 to 0.005), "tin" to (1.09e-7 to 0.0045), "solder (Sn-Pb)" to (1.5e-7 to 0.004), "constantan" to (4.9e-7 to 0.00001), "nichrome" to (1.1e-6 to 0.0004))

    /** EL62: resistivity of a metal and a wire of it (v = metal 1-11, length m, diameter mm, temperature °C; 0 skips the wire). */
    fun resistivity(v: List<BigDecimal>): EqResult {
        val k = v[0].toInt(); val len = d(v, 1); val dia = d(v, 2); val t = d(v, 3)
        if (k < 1 || k > METALS.size) return fail("Metal: " + METALS.mapIndexed { i, m -> "${i + 1} ${m.first}" }.joinToString(", "))
        if (len < 0.0 || dia < 0.0) return fail("Values cannot be below zero")
        val (rho, alpha) = METALS[k - 1].second
        val hot = rho * (1.0 + alpha * (t - 20.0))
        val rows = arrayListOf(text("metal", METALS[k - 1].first), r("resistivity at 20 °C (nΩ·m)", rho * 1e9), r("temperature coefficient (% per °C)", alpha * 100.0), r("resistivity at your temperature (nΩ·m)", hot * 1e9))
        if (len > 0.0 && dia > 0.0) rows += r("wire resistance (Ω)", hot * len / (Math.PI / 4.0 * dia * dia * 1e-6))
        return EqResult(rows, "Typical handbook values at 20 °C; alloys vary with their make-up")
    }

    private val CELLS = listOf(
        "alkaline (AA, AAA)" to listOf("1.5 V", "1.6 V fresh", "0.9 V", "not rechargeable", "falls steadily; poor at high current"),
        "NiMH" to listOf("1.2 V", "1.45 V", "1.0 V", "0.1 C for 14 h, or a smart fast charger", "flat discharge; self-discharges unless low-self-discharge type"),
        "lead-acid (per cell)" to listOf("2.0 V", "2.4 V charging, 2.25 to 2.3 V float", "1.75 V", "0.1 to 0.2 C, constant voltage", "12 V battery = 6 cells: 14.4 V charge, 13.6 V float, 10.5 V empty"),
        "Li-ion (cobalt, NMC)" to listOf("3.6 to 3.7 V", "4.2 V", "3.0 V (2.5 V absolute)", "0.5 C constant current, then 4.2 V until 0.05 C", "never over 4.2 V or below 2.5 V; needs a protection circuit"),
        "LiFePO₄" to listOf("3.2 V", "3.65 V", "2.5 V", "0.5 C constant current, then 3.65 V", "very flat discharge, long life, safer chemistry"),
        "lithium coin (CR2032)" to listOf("3.0 V", "3.3 V fresh", "2.0 V", "not rechargeable", "about 220 mAh; only a few mA of pulse current"),
    )

    /** EL63: voltages of a battery chemistry (v = type 1-6). */
    fun cellTypes(v: List<BigDecimal>): EqResult {
        val k = v[0].toInt()
        if (k < 1 || k > CELLS.size) return fail("Type: " + CELLS.mapIndexed { i, c -> "${i + 1} ${c.first}" }.joinToString(", "))
        val c = CELLS[k - 1].second
        return EqResult(listOf(text("type", CELLS[k - 1].first), text("nominal", c[0]), text("full", c[1]), text("empty", c[2]), text("charging", c[3]), text("note", c[4])), "Typical figures; the maker's datasheet decides")
    }

    // ---- Analysis ----

    /** EL65: gain and phase of a filter at a frequency (v = kind 1 low-pass 2 high-pass, order 1 or 2, corner Hz, Q, frequency Hz). */
    fun bode(v: List<BigDecimal>): EqResult {
        val kind = v[0].toInt(); val order = v[1].toInt(); val fc = d(v, 2); val q = d(v, 3); val f = d(v, 4)
        if (kind != 1 && kind != 2) return fail("Kind: 1 low-pass, 2 high-pass")
        if (order != 1 && order != 2) return fail("Order: 1 or 2")
        if (fc <= 0.0 || f <= 0.0 || q <= 0.0) return fail("Corner, Q and frequency must be above zero")
        val u = if (kind == 1) f / fc else fc / f
        val mag: Double; var ph: Double
        if (order == 1) { mag = 1.0 / Math.sqrt(1.0 + u * u); ph = -Math.toDegrees(Math.atan(u)) }
        else { val re = 1.0 - u * u; val im = u / q; mag = 1.0 / Math.hypot(re, im); ph = -Math.toDegrees(Math.atan2(im, re)) }
        if (kind == 2) ph = -ph
        val rows = arrayListOf(r("gain (dB)", 20.0 * log10(mag)), r("gain (times)", mag), r("phase (°)", ph), r("slope far from the corner (dB/decade)", 20.0 * order * (if (kind == 1) -1.0 else 1.0)))
        if (order == 2 && q > 0.707) rows += r("peak at the resonance (dB)", 20.0 * log10(q / Math.sqrt(1.0 - 1.0 / (4.0 * q * q))))
        return EqResult(rows, "One point of the Bode plot; the curve itself is not drawn. Q = 0.707 is a Butterworth second-order filter")
    }

    /** EL66: Butterworth filter order (v = pass-band edge Hz, stop-band edge Hz, pass-band ripple dB, stop-band attenuation dB). */
    fun filterOrder(v: List<BigDecimal>): EqResult {
        val fp = d(v, 0); val fs = d(v, 1); val ap = d(v, 2); val az = d(v, 3)
        if (fp <= 0.0 || fs <= 0.0 || fp == fs) return fail("The two edges must be above zero and differ")
        if (ap <= 0.0 || az <= ap) return fail("The stop-band attenuation must be above the pass-band ripple, both above zero")
        val ratio = Math.max(fs, fp) / Math.min(fs, fp)
        val exact = Math.log10((Math.pow(10.0, az / 10.0) - 1.0) / (Math.pow(10.0, ap / 10.0) - 1.0)) / (2.0 * Math.log10(ratio))
        val n = Math.ceil(exact - 1e-9)
        val fc = fp * Math.pow(Math.pow(10.0, ap / 10.0) - 1.0, (if (fs > fp) -1.0 else 1.0) / (2.0 * n))
        return EqResult(listOf(text("filter", if (fs > fp) "low-pass" else "high-pass"), r("order needed", n), r("exact value", exact), r("−3 dB corner (Hz)", fc), r("attenuation you get at the stop edge (dB)", 10.0 * log10(1.0 + Math.pow(if (fs > fp) fs / fc else fc / fs, 2.0 * n))), r("op-amp stages (second order each)", Math.ceil(n / 2.0))), "Butterworth (flattest pass band): attenuation = 10 log(1 + (f ÷ fc)^2n). A Chebyshev filter needs a lower order for the same edges but ripples")
    }

    /** EL67: phase margin of a two-pole loop and a PLL divider (v = DC gain dB, first pole Hz, second pole Hz, PLL reference Hz, N, R; 0 skips the PLL). */
    fun stability(v: List<BigDecimal>): EqResult {
        val a0 = Math.pow(10.0, d(v, 0) / 20.0); val p1 = d(v, 1); val p2 = d(v, 2); val fref = d(v, 3); val n = d(v, 4); val rdiv = d(v, 5)
        if (p1 <= 0.0 || p2 <= 0.0) return fail("Both poles must be above zero")
        if (fref < 0.0 || n < 0.0 || rdiv < 0.0) return fail("Values cannot be below zero")
        val rows = ArrayList<EqRow>()
        if (a0 > 1.0) {
            // Unity-gain crossover of A0 ÷ ((1 + jf/p1)(1 + jf/p2)): solve the quadratic in f²
            val b = p1 * p1 + p2 * p2; val c = p1 * p1 * p2 * p2 * (1.0 - a0 * a0)
            val fc = Math.sqrt((-b + Math.sqrt(b * b - 4.0 * c)) / 2.0)
            val pm = 180.0 - Math.toDegrees(Math.atan(fc / p1)) - Math.toDegrees(Math.atan(fc / p2))
            rows += r("crossover frequency (Hz)", fc); rows += r("phase margin (°)", pm)
            rows += text("loop", if (pm >= 60.0) "well damped" else if (pm >= 45.0) "stable, some overshoot" else if (pm >= 20.0) "rings: add compensation" else "close to oscillating")
        } else rows += text("loop", "the gain is 0 dB or less, so there is no crossover")
        if (fref > 0.0 && n > 0.0 && rdiv > 0.0) { val pfd = fref / rdiv; rows += r("PLL output (Hz)", pfd * n); rows += r("phase detector frequency = step size (Hz)", pfd); rows += r("loop bandwidth, at most about (Hz)", pfd / 10.0) }
        return EqResult(rows, "Loop gain taken as A₀ ÷ ((1 + jf/p1)(1 + jf/p2)). 45° of phase margin is the usual minimum and 60° is comfortable. PLL: f out = f ref × N ÷ R")
    }

    /** EL68: op-amp speed and DC error (v = closed-loop gain, GBW MHz, slew V/µs, output peak V, offset mV, bias nA, feedback kΩ). */
    fun opAmpLimits(v: List<BigDecimal>): EqResult {
        val g = d(v, 0); val gbw = d(v, 1) * 1e6; val sr = d(v, 2) * 1e6; val pk = d(v, 3); val vos = d(v, 4) / 1000.0; val ib = d(v, 5) * 1e-9; val rf = d(v, 6) * 1000.0
        if (g < 1.0) return fail("The gain (noise gain) is 1 or more")
        if (gbw < 0.0 || sr < 0.0 || pk < 0.0 || vos < 0.0 || ib < 0.0 || rf < 0.0) return fail("Values cannot be below zero")
        val rows = ArrayList<EqRow>()
        if (gbw > 0.0) { rows += r("small-signal bandwidth (kHz)", gbw / g / 1000.0); rows += r("gain error at a tenth of that (%)", 100.0 * (1.0 - 1.0 / Math.sqrt(1.01))) }
        if (sr > 0.0 && pk > 0.0) rows += r("full-power bandwidth (kHz)", sr / (TWO_PI * pk) / 1000.0)
        if (vos > 0.0 || ib > 0.0) rows += r("output offset, worst case (mV)", (vos * g + ib * rf) * 1000.0)
        if (rows.isEmpty()) return fail("Type the GBW, the slew rate with a peak, or the offset")
        return EqResult(rows, "Bandwidth = GBW ÷ noise gain; a clean sine needs slew rate ≥ 2π f × peak. Offset at the output = Vos × noise gain + bias current × feedback resistor")
    }

    /** EL69: noise floor, cascaded noise figure and resistor noise (v = NF1 dB, gain1 dB, NF2 dB, gain2 dB, NF3 dB, bandwidth Hz, resistor Ω). */
    fun noise(v: List<BigDecimal>): EqResult {
        val nf1 = d(v, 0); val g1 = d(v, 1); val nf2 = d(v, 2); val g2 = d(v, 3); val nf3 = d(v, 4); val bw = d(v, 5); val res = d(v, 6)
        if (nf1 < 0.0 || nf2 < 0.0 || nf3 < 0.0 || bw <= 0.0 || res < 0.0) return fail("Noise figures cannot be below zero and the bandwidth must be above zero")
        fun lin(db: Double) = Math.pow(10.0, db / 10.0)
        val f = lin(nf1) + (lin(nf2) - 1.0) / lin(g1) + (lin(nf3) - 1.0) / (lin(g1) * lin(g2))
        val nf = 10.0 * log10(f)
        val rows = arrayListOf(r("total noise figure (dB)", nf), r("noise temperature (K)", 290.0 * (f - 1.0)), r("thermal floor in the bandwidth (dBm)", -174.0 + 10.0 * log10(bw)), r("receiver noise floor (dBm)", -174.0 + 10.0 * log10(bw) + nf))
        if (res > 0.0) { val vn = Math.sqrt(4.0 * 1.380649e-23 * 290.0 * res * bw); rows += r("resistor noise in the bandwidth (µV RMS)", vn * 1e6); rows += r("resistor noise density (nV/√Hz)", vn / Math.sqrt(bw) * 1e9) }
        return EqResult(rows, "Friis: F = F1 + (F2 − 1) ÷ G1 + (F3 − 1) ÷ (G1 G2); the first stage decides. A stage you do not have: noise figure 0 and gain 0 dB. Thermal noise is −174 dBm/Hz at 290 K")
    }

    /** EL70: tolerance of a divider: worst case, RSS and Monte Carlo (v = Vin, R1, R2, resistor tolerance %, Vin tolerance %). */
    fun tolerance(v: List<BigDecimal>): EqResult {
        val vin = d(v, 0); val r1 = d(v, 1); val r2 = d(v, 2); val tol = d(v, 3) / 100.0; val tv = d(v, 4) / 100.0
        if (vin <= 0.0 || r1 <= 0.0 || r2 <= 0.0) return fail("Vin, R1 and R2 must be above zero")
        if (tol < 0.0 || tol >= 1.0 || tv < 0.0 || tv >= 1.0) return fail("Tolerances are from 0 to under 100 %")
        fun out(a: Double, b: Double, c: Double) = a * c / (b + c)
        val nom = out(vin, r1, r2)
        val lo = out(vin * (1 - tv), r1 * (1 + tol), r2 * (1 - tol)); val hi = out(vin * (1 + tv), r1 * (1 - tol), r2 * (1 + tol))
        // Sensitivities of the divider to each part, for the root-sum-square figure
        val sr = r1 / (r1 + r2)
        val rss = nom * Math.sqrt(tv * tv + 2.0 * sr * sr * tol * tol)
        val rnd = java.util.Random(12345L)
        var sum = 0.0; var sq = 0.0; var mn = Double.MAX_VALUE; var mx = -Double.MAX_VALUE; val runs = 20000
        repeat(runs) {
            val x = out(vin * (1 + tv * (2 * rnd.nextDouble() - 1)), r1 * (1 + tol * (2 * rnd.nextDouble() - 1)), r2 * (1 + tol * (2 * rnd.nextDouble() - 1)))
            sum += x; sq += x * x; if (x < mn) mn = x; if (x > mx) mx = x
        }
        val mean = sum / runs; val sd = Math.sqrt(Math.max(0.0, sq / runs - mean * mean))
        return EqResult(
            listOf(r("nominal output (V)", nom), text("worst case", num(lo) + " to " + num(hi) + " V"), r("worst-case error (± %)", Math.max(nom - lo, hi - nom) / nom * 100.0), r("root-sum-square error (± V)", rss), text("Monte Carlo, 20,000 runs", num(mn) + " to " + num(mx) + " V"), r("Monte Carlo standard deviation (V)", sd), text("99.7 % of units fall in", num(mean - 3 * sd) + " to " + num(mean + 3 * sd) + " V")),
            "Output = Vin × R2 ÷ (R1 + R2). The Monte Carlo run draws every part evenly inside its tolerance with a fixed seed, so the answer repeats",
        )
    }

    /** EL71: SEPIC, Ćuk and LLC first numbers (v = Vin, Vout, Iout A, kHz, ripple %, diode V, Lr µH, Cr nF, Lm µH; Lr 0 skips LLC). */
    fun sepic(v: List<BigDecimal>): EqResult {
        val vin = d(v, 0); val vout = d(v, 1); val io = d(v, 2); val f = d(v, 3) * 1000.0; val rip = d(v, 4) / 100.0; val vd = d(v, 5); val lr = d(v, 6) * 1e-6; val cr = d(v, 7) * 1e-9; val lm = d(v, 8) * 1e-6
        if (vin <= 0.0 || vout <= 0.0 || io <= 0.0 || f <= 0.0 || rip <= 0.0) return fail("Voltages, current, frequency and ripple must be above zero")
        if (vd < 0.0 || lr < 0.0 || cr < 0.0 || lm < 0.0) return fail("Values cannot be below zero")
        val dty = (vout + vd) / (vin + vout + vd)
        val iin = io * vout / vin
        val l = vin * dty / (rip * iin * f)
        val rows = arrayListOf(r("SEPIC duty (%)", dty * 100.0), r("SEPIC L1 = L2 (µH)", l * 1e6), r("input current (A)", iin), r("switch peak current (A)", (iin + io) * (1.0 + rip / 2.0)), r("switch and diode must stand (V)", vin + vout + vd), r("Ćuk duty for the same voltages (%)", vout / (vin + vout) * 100.0))
        if (lr > 0.0 && cr > 0.0) { val fr = 1.0 / (TWO_PI * Math.sqrt(lr * cr)); rows += r("LLC series resonance (kHz)", fr / 1000.0); if (lm > 0.0) { rows += r("LLC lower resonance (kHz)", 1.0 / (TWO_PI * Math.sqrt((lr + lm) * cr)) / 1000.0); rows += r("LLC inductance ratio Lm ÷ Lr", lm / lr) }; rows += r("LLC characteristic impedance (Ω)", Math.sqrt(lr / cr)) }
        return EqResult(rows, "Ideal, continuous conduction. SEPIC gives an output above or below the input, not inverted; Ćuk gives a negative output. An LLC is run near its series resonance, with Lm ÷ Lr usually 3 to 7")
    }

    /** EL72: skin depth and a ferrite inductor (v = kHz, inductance µH, AL nH per turn², peak A, core area mm²; 0 skips the core). */
    fun ferrite(v: List<BigDecimal>): EqResult {
        val f = d(v, 0) * 1000.0; val l = d(v, 1) * 1e-6; val al = d(v, 2) * 1e-9; val ipk = d(v, 3); val ae = d(v, 4) * 1e-6
        if (f <= 0.0) return fail("The frequency must be above zero")
        if (l < 0.0 || al < 0.0 || ipk < 0.0 || ae < 0.0) return fail("Values cannot be below zero")
        val skin = Math.sqrt(1.72e-8 / (Math.PI * f * 4e-7 * Math.PI)) * 1000.0
        val rows = arrayListOf(r("skin depth in copper (mm)", skin), r("thickest useful round wire (mm)", 2.0 * skin))
        if (l > 0.0 && al > 0.0) {
            val n = Math.ceil(Math.sqrt(l / al) - 1e-9)
            rows += r("turns", n)
            if (ipk > 0.0 && ae > 0.0) { val b = l * ipk / (n * ae); rows += r("peak flux density (mT)", b * 1000.0); rows += text("core", if (b <= 0.2) "comfortable" else if (b <= 0.3) "near the limit of power ferrite" else "saturates: more turns with a gap, or a bigger core") }
        }
        return EqResult(rows, "δ = √(ρ ÷ (π f μ₀)), about 66 ÷ √Hz mm for copper. B = L × I peak ÷ (N × Ae); power ferrite saturates near 0.3 T when hot")
    }

    /** EL73: gate drive and an RC snubber (v = driver V, gate Ω, gate charge nC, kHz, ringing MHz, added pF that halved the ringing, bus V; 0 skips the snubber). */
    fun gateSnubber(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val vd = d(v, 0); val rg = d(v, 1); val qg = d(v, 2) * 1e-9; val f = d(v, 3) * 1000.0; val ring = d(v, 4) * 1e6; val cadd = d(v, 5) * 1e-12; val bus = d(v, 6)
        val rows = ArrayList<EqRow>()
        if (vd > 0.0 && rg > 0.0) { val ig = vd / rg; rows += r("peak gate current (A)", ig); if (qg > 0.0) rows += r("switching time, about (ns)", qg / (ig / 2.0) * 1e9) }
        if (vd > 0.0 && qg > 0.0 && f > 0.0) rows += r("gate driver power (mW)", qg * vd * f * 1000.0)
        if (ring > 0.0 && cadd > 0.0) {
            // A capacitor that halves the ringing frequency is three times the stray capacitance
            val cp = cadd / 3.0; val lp = 1.0 / (Math.pow(TWO_PI * ring, 2.0) * cp); val rs = Math.sqrt(lp / cp); val cs = 4.0 * cp
            rows += r("stray capacitance (pF)", cp * 1e12); rows += r("stray inductance (nH)", lp * 1e9); rows += r("snubber resistor (Ω)", rs); rows += r("snubber capacitor (pF)", cs * 1e12)
            if (bus > 0.0 && f > 0.0) rows += r("snubber resistor heat (mW)", cs * bus * bus * f * 1000.0)
        }
        if (rows.isEmpty()) return fail("Type the driver voltage with the gate resistor, or the ringing with the added capacitor")
        return EqResult(rows, "Snubber by measurement: note the ringing frequency, add capacitance across the switch until it halves, then stray C = added ÷ 3, R = √(L ÷ C) and the snubber capacitor is 3 to 4 times the stray C")
    }

    /** EL74: decoupling capacitor (v = current step A, rise ns, allowed dip mV, capacitor nF, its inductance nH). */
    fun decoupling(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val di = d(v, 0); val tr = d(v, 1) * 1e-9; val dv = d(v, 2) / 1000.0; val c = d(v, 3) * 1e-9; val esl = d(v, 4) * 1e-9
        val rows = ArrayList<EqRow>()
        if (di > 0.0 && dv > 0.0) {
            rows += r("target impedance (mΩ)", dv / di * 1000.0)
            if (tr > 0.0) { rows += r("capacitance needed close by (nF)", di * tr / dv * 1e9); rows += r("highest frequency that matters (MHz)", 0.35 / tr / 1e6); rows += r("loop inductance allowed (nH)", dv * tr / di * 1e9) }
        }
        if (c > 0.0 && esl > 0.0) { val srf = 1.0 / (TWO_PI * Math.sqrt(esl * c)); rows += r("capacitor self-resonance (MHz)", srf / 1e6); rows += text("above that", "the capacitor acts as an inductor; a smaller package or more in parallel helps") }
        if (rows.isEmpty()) return fail("Type the current step with the allowed dip, or a capacitor with its inductance")
        return EqResult(rows, "C = ΔI × Δt ÷ ΔV and Z target = ΔV ÷ ΔI. A 0402 or 0603 capacitor with its vias has about 1 nH. Place one 100 nF at every supply pin as the starting point")
    }

    /** EL75: lithium-ion pack and charging (v = cells in series, in parallel, cell mAh, charge A, balance mA; charge 0 = half the capacity). */
    fun liIon(v: List<BigDecimal>): EqResult {
        val s = d(v, 0); val p = d(v, 1); val mah = d(v, 2); var chg = d(v, 3); val bal = d(v, 4)
        if (s < 1.0 || p < 1.0 || mah <= 0.0) return fail("At least 1 cell in series and in parallel, and a capacity above zero")
        if (chg < 0.0 || bal < 0.0) return fail("Values cannot be below zero")
        val ah = mah * p / 1000.0
        if (chg == 0.0) chg = ah * 0.5
        val rows = arrayListOf(r("nominal (V)", 3.7 * s), r("full: charger voltage (V)", 4.2 * s), r("cut-off (V)", 3.0 * s), r("capacity (Ah)", ah), r("energy (Wh)", 3.7 * s * ah), r("charge current (A)", chg), r("charge rate (C)", chg / ah), r("charge time, about (hours)", ah / chg * 1.3), r("stop charging when the current falls to (mA)", ah * 50.0))
        if (bal > 0.0) rows += r("balance resistor (Ω)", 4.2 / (bal / 1000.0))
        return EqResult(rows, "Cobalt or NMC cells: 4.2 V full, 3.0 V cut-off, charged at constant current then constant voltage. Never charge without a BMS that watches every cell, and never below 0 °C")
    }

    /** EL76: surge clamp and reverse-polarity protection (v = highest normal V, part's absolute max V, TVS clamp V, surge A, load A, diode V, MOSFET mΩ). */
    fun protection(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val vmax = d(v, 0); val abs = d(v, 1); val clamp = d(v, 2); val ipp = d(v, 3); val load = d(v, 4); val vf = d(v, 5); val rds = d(v, 6) / 1000.0
        val rows = ArrayList<EqRow>()
        if (vmax > 0.0) { rows += r("TVS stand-off voltage at least (V)", vmax); rows += r("its breakdown will be about (V)", vmax * 1.11) }
        if (clamp > 0.0 && abs > 0.0) rows += text("clamp against the part", if (clamp < abs) "safe: the clamp is below the absolute maximum" else "not safe: the clamp is above what the part stands")
        if (clamp > 0.0 && ipp > 0.0) rows += r("TVS peak pulse power (W)", clamp * ipp)
        if (load > 0.0) { if (vf > 0.0) rows += r("series diode loss (W)", vf * load); if (rds > 0.0) { rows += r("P-MOSFET loss (W)", load * load * rds); rows += r("P-MOSFET drop (mV)", load * rds * 1000.0) } }
        if (rows.isEmpty()) return fail("Type the supply voltage, the clamp, or the load with the diode or MOSFET")
        return EqResult(rows, "Pick a TVS whose stand-off is at or above the highest normal voltage and whose clamp at the surge current is below the protected part's limit. A P-MOSFET in the + line (gate to ground) wastes far less than a diode")
    }

    /** EL77: LED string resistor and current-sense resistor (v = supply V, LED V, LEDs in series, mA, sense V; sense 0 skips). */
    fun ledDriver(v: List<BigDecimal>): EqResult {
        val vs = d(v, 0); val vf = d(v, 1); val n = d(v, 2); val ma = d(v, 3); val sense = d(v, 4)
        if (vs <= 0.0 || vf <= 0.0 || n < 1.0 || ma <= 0.0 || sense < 0.0) return fail("Supply, LED voltage and current must be above zero, with at least 1 LED")
        val drop = vs - vf * n
        val rows = ArrayList<EqRow>()
        rows += r("most LEDs in series on this supply", Math.floor((vs - 1.0) / vf))
        if (drop > 0.0) {
            val res = drop / (ma / 1000.0)
            rows += r("series resistor (Ω)", res); rows += text("use", nearE24(res)); rows += r("resistor heat (mW)", drop * ma); rows += r("efficiency (%)", vf * n / vs * 100.0)
        } else rows += text("resistor drive", "not possible: the string needs more than the supply; use fewer LEDs or a boost driver")
        if (sense > 0.0) { rows += r("driver sense resistor (Ω)", sense / (ma / 1000.0)); rows += r("sense resistor heat (mW)", sense * ma) }
        return EqResult(rows, "R = (supply − n × Vf) ÷ I. Leave at least 10 to 20 % of the supply across the resistor or the current swings with temperature. Constant-current driver: R sense = V sense ÷ I")
    }

    /** EL78: derating, MTBF and temperature acceleration (v = applied stress, rated stress, total FIT, mission hours, Ea eV, use °C, test °C; 0 skips). */
    fun reliability(v: List<BigDecimal>): EqResult {
        val app = d(v, 0); val rated = d(v, 1); val fit = d(v, 2); val hrs = d(v, 3); val ea = d(v, 4); val tu = d(v, 5); val tt = d(v, 6)
        if (app < 0.0 || rated < 0.0 || fit < 0.0 || hrs < 0.0 || ea < 0.0) return fail("Values cannot be below zero")
        val rows = ArrayList<EqRow>()
        if (app > 0.0 && rated > 0.0) { val s = app / rated * 100.0; rows += r("stress (% of rating)", s); rows += text("derating", if (s <= 50.0) "good (50 % or less)" else if (s <= 80.0) "acceptable (80 % or less)" else if (s <= 100.0) "too close to the rating" else "over the rating") }
        if (fit > 0.0) {
            val mtbf = 1e9 / fit
            rows += r("MTBF (hours)", mtbf); rows += r("MTBF (years)", mtbf / 8760.0)
            if (hrs > 0.0) { val rel = Math.exp(-hrs / mtbf); rows += r("chance of running the mission without a failure (%)", rel * 100.0); rows += r("failures in 1000 units", 1000.0 * (1.0 - rel)) }
        }
        if (ea > 0.0 && tt > tu) rows += r("acceleration of the hot test", Math.exp(ea / 8.617e-5 * (1.0 / (tu + 273.15) - 1.0 / (tt + 273.15))))
        if (rows.isEmpty()) return fail("Type a stress with its rating, the total FIT, or the activation energy with two temperatures")
        return EqResult(rows, "FIT = failures in 10⁹ hours; add the FIT of every part. MTBF = 10⁹ ÷ FIT, constant failure rate. Arrhenius: Ea is often 0.7 eV for silicon. Common derating: resistors 50 % of power, capacitors 50 to 80 % of voltage")
    }

    /** EL79: when a trace is a transmission line (v = rise time ns, εr, trace length mm, layer 1 outer 2 inner). */
    fun signalIntegrity(v: List<BigDecimal>): EqResult {
        val tr = d(v, 0); val er = d(v, 1); val len = d(v, 2); val layer = v[3].toInt()
        if (tr <= 0.0 || er < 1.0 || len < 0.0) return fail("Rise time must be above zero and εr 1 or more")
        if (layer != 1 && layer != 2) return fail("Layer: 1 outer (microstrip), 2 inner (stripline)")
        val ps = if (layer == 1) 3.337 * Math.sqrt(0.475 * er + 0.67) else 3.337 * Math.sqrt(er)
        val crit = tr * 1000.0 / ps / 6.0
        val rows = arrayListOf(r("knee frequency (MHz)", 500.0 / tr), r("delay (ps/mm)", ps), r("critical length, a sixth of the edge (mm)", crit))
        if (len > 0.0) { rows += r("trace delay (ps)", len * ps); rows += text("trace", if (len <= crit) "short: no termination needed" else "long: route as a controlled impedance and terminate") }
        return EqResult(rows, "A trace longer than about a sixth of the distance the edge travels behaves as a transmission line. Knee frequency = 0.5 ÷ rise time. It is the edge speed that matters, not the clock rate")
    }

    /** EL80: EMC numbers (v = rise time ns, clock MHz, microvolts, a limit dBµV; 0 skips). */
    fun emc(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val tr = d(v, 0); val clk = d(v, 1); val uv = d(v, 2); val lim = d(v, 3)
        val rows = ArrayList<EqRow>()
        if (tr > 0.0) { val f = 1000.0 / (Math.PI * tr); val lam = 299792.458 / f; rows += r("spectrum falls fast above (MHz)", f); rows += r("wavelength there (mm)", lam); rows += r("longest slot or stub, λ/20 (mm)", lam / 20.0) }
        if (clk > 0.0) { rows += r("5th harmonic (MHz)", clk * 5.0); rows += r("quarter wave of the clock in air (mm)", 299792.458 / clk / 4.0) }
        if (uv > 0.0) { val db = 20.0 * log10(uv); rows += r("dBµV", db); rows += r("dBm in 50 Ω", db - 107.0); if (lim > 0.0) rows += text("against the limit", if (db <= lim) "passes by " + num(lim - db) + " dB" else "fails by " + num(db - lim) + " dB") }
        if (rows.isEmpty()) return fail("Type a rise time, a clock or a level")
        return EqResult(rows, "A cable or slot longer than about a twentieth of a wavelength starts to radiate. dBµV = 20 log(µV); 0 dBm in 50 Ω is 107 dBµV")
    }

    /** EL81: thermal vias and copper area (v = power W, allowed rise °C, vias, drill mm, plating µm, board mm). */
    fun thermalCopper(v: List<BigDecimal>): EqResult {
        val p = d(v, 0); val dt = d(v, 1); val n = d(v, 2); val dia = d(v, 3); val plate = d(v, 4) / 1000.0; val h = d(v, 5)
        if (p <= 0.0 || dt <= 0.0) return fail("Power and the allowed rise must be above zero")
        if (n < 0.0 || dia < 0.0 || plate < 0.0 || h < 0.0) return fail("Values cannot be below zero")
        val area = p / (10.0 * dt)
        val rows = arrayListOf(r("copper area, one side cooling (cm²)", area * 1e4), r("copper area, both sides cooling (cm²)", area * 1e4 / 2.0), r("thermal resistance to air needed (°C/W)", dt / p))
        if (n > 0.0 && dia > 0.0 && plate > 0.0 && h > 0.0) {
            val one = h / 1000.0 / (385.0 * Math.PI * (dia + plate) * plate * 1e-6)
            rows += r("one via (°C/W)", one); rows += r("all vias together (°C/W)", one / n); rows += r("temperature lost in the vias (°C)", p * one / n)
        }
        return EqResult(rows, "Still air carries about 10 W for each m² and °C from a board, so area = P ÷ (10 × ΔT); a rule of thumb for a first layout. Vias: copper 385 W/m·K")
    }

    /** EL82: boards on a panel and unit cost (v = panel W mm, panel H mm, board W mm, board H mm, gap mm, edge mm, parts cost, bare board cost, assembly cost, profit %). */
    fun panelCost(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val pw = d(v, 0); val ph = d(v, 1); val bw = d(v, 2); val bh = d(v, 3); val gap = d(v, 4); val edge = d(v, 5); val parts = d(v, 6); val pcb = d(v, 7); val asm = d(v, 8); val margin = d(v, 9) / 100.0
        val rows = ArrayList<EqRow>()
        if (pw > 0.0 && ph > 0.0 && bw > 0.0 && bh > 0.0) {
            fun fit(w: Double, h: Double) = Math.max(0.0, Math.floor((pw - 2 * edge + gap) / (w + gap))) * Math.max(0.0, Math.floor((ph - 2 * edge + gap) / (h + gap)))
            val a = fit(bw, bh); val b = fit(bh, bw); val best = Math.max(a, b)
            rows += r("boards on the panel", best); rows += text("best way", if (b > a) "turned 90°" else "as drawn"); rows += r("panel used (%)", best * bw * bh / (pw * ph) * 100.0)
        }
        val cost = parts + pcb + asm
        if (cost > 0.0) { rows += r("cost of one unit", cost); if (margin < 1.0) rows += r("selling price for that profit", cost / (1.0 - margin)) }
        if (rows.isEmpty()) return fail("Type the panel and board sizes, or the costs")
        return EqResult(rows, "Gap is the routing space between boards (2 mm for a router, 0 for V-cut) and edge the rail on every side. Profit % is of the selling price")
    }

    /** EL83: stencil aperture check (v = aperture length mm, aperture width mm, stencil µm). */
    fun stencil(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val w = d(v, 1); val t = d(v, 2) / 1000.0
        if (l <= 0.0 || w <= 0.0 || t <= 0.0) return fail("All values must be above zero")
        val area = l * w / (2.0 * (l + w) * t); val aspect = Math.min(l, w) / t
        return EqResult(
            listOf(r("area ratio", area), text("area ratio", if (area >= 0.66) "good (0.66 or more)" else "poor release: thinner stencil or bigger aperture"), r("aspect ratio", aspect), text("aspect ratio", if (aspect >= 1.5) "good (1.5 or more)" else "poor release"), r("paste volume (mm³)", l * w * t), text("lead-free reflow (SAC305)", "soak 150 to 200 °C for 60 to 120 s, 45 to 90 s above 217 °C, peak 235 to 250 °C, cool under 4 °C/s")),
            "Area ratio = aperture area ÷ wall area. Usual stencils: 100 to 150 µm. The reflow figures are typical; the paste datasheet decides",
        )
    }

    /** EL84: channel capacity (v = bandwidth Hz, signal-to-noise dB, signal levels). */
    fun shannon(v: List<BigDecimal>): EqResult {
        val b = d(v, 0); val snr = d(v, 1); val m = d(v, 2)
        if (b <= 0.0) return fail("The bandwidth must be above zero")
        if (m < 2.0) return fail("There are at least 2 signal levels")
        val lin = Math.pow(10.0, snr / 10.0)
        val c = b * Math.log(1.0 + lin) / Math.log(2.0)
        return EqResult(listOf(r("Shannon limit (bit/s)", c), r("spectral efficiency at the limit (bit/s/Hz)", c / b), r("Nyquist rate with those levels, no noise (bit/s)", 2.0 * b * Math.log(m) / Math.log(2.0)), r("bits a symbol", Math.log(m) / Math.log(2.0)), r("levels the noise allows, about", Math.sqrt(1.0 + lin))), "C = B log₂(1 + S/N); no code can do better. Nyquist: 2 B log₂ M")
    }

    /** EL85: optical fibre power budget (v = transmit dBm, receiver sensitivity dBm, km, dB per km, connectors, splices, safety margin dB). */
    fun fibre(v: List<BigDecimal>): EqResult {
        val pt = d(v, 0); val pr = d(v, 1); val km = d(v, 2); val perKm = d(v, 3); val con = d(v, 4); val spl = d(v, 5); val margin = d(v, 6)
        if (km < 0.0 || perKm <= 0.0 || con < 0.0 || spl < 0.0 || margin < 0.0) return fail("Fibre loss must be above zero; the rest not below zero")
        if (pt <= pr) return fail("The transmit power must be above the receiver sensitivity")
        val budget = pt - pr
        val fixed = con * 0.5 + spl * 0.1 + margin
        val loss = km * perKm + fixed
        return EqResult(listOf(r("power budget (dB)", budget), r("link loss with margin (dB)", loss), r("spare (dB)", budget - loss), text("link", if (budget >= loss) "works" else "too much loss"), r("received power (dBm)", pt - km * perKm - con * 0.5 - spl * 0.1), r("longest link (km)", Math.max(0.0, (budget - fixed) / perKm))), "0.5 dB a connector and 0.1 dB a splice. Fibre: single-mode about 0.35 dB/km at 1310 nm and 0.22 at 1550 nm; multimode about 3 dB/km at 850 nm. Long links are also limited by dispersion")
    }

    /** EL86: LoRa time on air (v = spreading factor 7-12, bandwidth kHz, payload bytes, coding rate 1-4, preamble symbols, duty-cycle limit %). */
    fun lora(v: List<BigDecimal>): EqResult {
        val sf = v[0].toInt(); val bw = d(v, 1) * 1000.0; val pl = d(v, 2); val cr = v[3].toInt(); val pre = d(v, 4); val duty = d(v, 5)
        if (sf !in 6..12) return fail("Spreading factor is from 6 to 12")
        if (bw <= 0.0 || pl < 0.0 || pl > 255.0 || pre < 6.0) return fail("Bandwidth above zero, payload 0 to 255 bytes, preamble 6 or more")
        if (cr !in 1..4) return fail("Coding rate: 1 for 4/5, 2 for 4/6, 3 for 4/7, 4 for 4/8")
        if (duty < 0.0 || duty > 100.0) return fail("Duty cycle is 0 to 100 %")
        val tsym = Math.pow(2.0, sf.toDouble()) / bw
        val de = if (tsym > 0.016) 1 else 0
        val nPay = 8.0 + Math.max(Math.ceil((8.0 * pl - 4.0 * sf + 28.0 + 16.0) / (4.0 * (sf - 2 * de))) * (cr + 4), 0.0)
        val toa = (pre + 4.25) * tsym + nPay * tsym
        val rows = arrayListOf(r("symbol time (ms)", tsym * 1000.0), r("time on air (ms)", toa * 1000.0), r("bit rate (bit/s)", sf * bw / Math.pow(2.0, sf.toDouble()) * 4.0 / (4.0 + cr)), text("low data rate optimisation", if (de == 1) "on" else "off"))
        if (duty > 0.0) { val wait = toa * (100.0 / duty - 1.0); rows += r("wait before the next packet (s)", wait); rows += r("packets an hour, at most", Math.floor(3600.0 / (toa + wait))) }
        return EqResult(rows, "Semtech's formula with an explicit header and CRC on. Many regions limit a device to 1 % air time on these bands")
    }

    /** EL87: digital filter and FFT numbers (v = sample rate Hz, wanted cut-off Hz, moving-average length, FFT size; 0 skips). */
    fun dsp(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val fs = d(v, 0); val fc = d(v, 1); val n = d(v, 2); val fft = d(v, 3)
        if (fs <= 0.0) return fail("The sample rate must be above zero")
        val rows = arrayListOf(r("Nyquist frequency (Hz)", fs / 2.0), r("sample period (µs)", 1e6 / fs))
        if (fc > 0.0) {
            if (fc >= fs / 2.0) return fail("The cut-off must be below half the sample rate")
            val rc = 1.0 / (TWO_PI * fc); val dt = 1.0 / fs; val alpha = dt / (rc + dt)
            rows += r("one-pole low-pass: alpha", alpha); rows += text("its update", "y = y + alpha × (x − y)"); rows += r("moving average with about that cut-off (samples)", Math.max(1.0, Math.round(0.443 * fs / fc).toDouble()))
        }
        if (n >= 1.0) { rows += r("moving average cut-off (Hz)", 0.443 * fs / n); rows += r("its delay (samples)", (n - 1.0) / 2.0); rows += r("first null (Hz)", fs / n) }
        if (fft >= 2.0) { rows += r("FFT bin width (Hz)", fs / fft); rows += r("FFT capture time (ms)", fft / fs * 1000.0); rows += text("FFT size", if (Math.abs(Math.log(fft) / Math.log(2.0) - Math.round(Math.log(fft) / Math.log(2.0))) < 1e-9) "a power of two" else "not a power of two: slower with most libraries") }
        return EqResult(rows, "One-pole IIR: alpha = dt ÷ (RC + dt) with RC = 1 ÷ (2π fc). A moving average of N samples has its −3 dB point near 0.443 × fs ÷ N")
    }

    /** EL88: PID gains by Ziegler-Nichols (v = ultimate gain Ku, oscillation period Tu in seconds). */
    fun pid(v: List<BigDecimal>): EqResult {
        val ku = d(v, 0); val tu = d(v, 1)
        if (ku <= 0.0 || tu <= 0.0) return fail("Ku and Tu must be above zero")
        val kp = 0.6 * ku; val ti = tu / 2.0; val td = tu / 8.0
        return EqResult(
            listOf(r("P only: Kp", 0.5 * ku), r("PI: Kp", 0.45 * ku), r("PI: Ki (per second)", 0.45 * ku / (tu / 1.2)), r("PID: Kp", kp), r("PID: Ki (per second)", kp / ti), r("PID: Kd (seconds)", kp * td), r("PID with less overshoot: Kp", 0.33 * ku), r("no overshoot: Kp", 0.2 * ku), r("sample at least every (s)", tu / 20.0)),
            "Raise the gain with I and D off until the loop swings steadily: that gain is Ku and the swing period Tu. Classic rule: Kp = 0.6 Ku, Ti = Tu ÷ 2, Td = Tu ÷ 8. It is a lively starting point; halve Kp for a calmer loop",
        )
    }

    /** EL90: two-point sensor calibration (v = reading 1, true 1, reading 2, true 2, a new reading). */
    fun calibration(v: List<BigDecimal>): EqResult {
        val x1 = d(v, 0); val y1 = d(v, 1); val x2 = d(v, 2); val y2 = d(v, 3); val x = d(v, 4)
        if (x1 == x2) return fail("The two readings must differ")
        val gain = (y2 - y1) / (x2 - x1); val off = y1 - gain * x1
        return EqResult(listOf(r("gain", gain), r("offset", off), r("corrected value of the new reading", gain * x + off), text("formula", "true = " + num(gain, 8) + " × reading " + (if (off < 0) "− " + num(-off, 8) else "+ " + num(off, 8)))), "Take the two points near the ends of the range you use, against a trusted reference")
    }
}
