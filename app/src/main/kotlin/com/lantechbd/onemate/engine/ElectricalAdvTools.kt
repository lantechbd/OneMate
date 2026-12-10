package com.lantechbd.onemate.engine

import java.math.BigDecimal

/**
 * Advanced calculators of the Electrical mode (catalog E17 to E62). Textbook formulas; where a design rule of thumb or a
 * simplified method is used, the note of the answer says so. Safety-critical answers are estimates for study and first
 * sizing, never a replacement for the local wiring code or a protection study.
 */
object ElectricalAdv {
    private fun fail(n: String) = ModeFmt.fail(n)
    private fun r(l: String, d: Double) = ModeFmt.r(l, d)
    private fun text(l: String, v: String) = ModeFmt.text(l, v)
    private fun num(d: Double) = ModeFmt.num(d)
    private fun d(v: List<BigDecimal>, i: Int) = v[i].toDouble()
    private fun neg(v: List<BigDecimal>) = v.any { it.signum() < 0 }
    private val S3 = Math.sqrt(3.0)
    private const val TWO_PI = 2.0 * Math.PI
    private fun next(list: List<Double>, need: Double, unit: String) = ModeFmt.nextSize(list, need, unit)
    private val MOTORS = listOf(0.18, 0.25, 0.37, 0.55, 0.75, 1.1, 1.5, 2.2, 3.0, 4.0, 5.5, 7.5, 11.0, 15.0, 18.5, 22.0, 30.0, 37.0, 45.0, 55.0, 75.0, 90.0, 110.0, 132.0, 160.0, 200.0, 250.0, 315.0)
    private val TRANSFORMERS = listOf(25.0, 50.0, 63.0, 100.0, 160.0, 200.0, 250.0, 315.0, 400.0, 500.0, 630.0, 800.0, 1000.0, 1250.0, 1600.0, 2000.0, 2500.0, 3150.0)

    // ---- Circuits ----

    /** E17: delta to star (v = Rab, Rbc, Rca). */
    fun deltaToStar(v: List<BigDecimal>): EqResult {
        val ab = d(v, 0); val bc = d(v, 1); val ca = d(v, 2)
        if (ab <= 0.0 || bc <= 0.0 || ca <= 0.0) return fail("All three resistances must be above zero")
        val s = ab + bc + ca
        return EqResult(listOf(r("Ra (Ω)", ab * ca / s), r("Rb (Ω)", ab * bc / s), r("Rc (Ω)", bc * ca / s)), "Each star arm = product of the two delta sides at that corner ÷ the sum of all three")
    }

    /** E17: star to delta (v = Ra, Rb, Rc). */
    fun starToDelta(v: List<BigDecimal>): EqResult {
        val a = d(v, 0); val b = d(v, 1); val c = d(v, 2)
        if (a <= 0.0 || b <= 0.0 || c <= 0.0) return fail("All three resistances must be above zero")
        val p = a * b + b * c + c * a
        return EqResult(listOf(r("Rab (Ω)", p / c), r("Rbc (Ω)", p / a), r("Rca (Ω)", p / b)), "Each delta side = sum of the products in pairs ÷ the opposite star arm")
    }

    /** E17: two meshes that share R3 (v = V1, V2, R1, R2, R3). V1 with R1 in the left mesh, V2 with R2 in the right one, both driving current into the top node. */
    fun twoMesh(v: List<BigDecimal>): EqResult {
        val v1 = d(v, 0); val v2 = d(v, 1); val r1 = d(v, 2); val r2 = d(v, 3); val r3 = d(v, 4)
        if (r1 <= 0.0 || r2 <= 0.0 || r3 <= 0.0) return fail("The three resistances must be above zero")
        // Node voltage across R3 (Millman)
        val node = (v1 / r1 + v2 / r2) / (1 / r1 + 1 / r2 + 1 / r3)
        val i1 = (v1 - node) / r1; val i2 = (v2 - node) / r2
        return EqResult(listOf(r("node voltage across R3 (V)", node), r("I1 from V1 (A)", i1), r("I2 from V2 (A)", i2), r("I3 through R3 (A)", node / r3), r("power in R3 (W)", node * node / r3)), "Two sources, each with its series resistor, feed one shared resistor R3. A minus current flows back into that source")
    }

    /** E18: Thevenin and Norton of a divider (v = Vs, R1, R2, load RL; RL 0 skips the load). */
    fun thevenin(v: List<BigDecimal>): EqResult {
        val vs = d(v, 0); val r1 = d(v, 1); val r2 = d(v, 2); val rl = d(v, 3)
        if (r1 <= 0.0 || r2 <= 0.0) return fail("R1 and R2 must be above zero")
        if (rl < 0.0) return fail("The load cannot be below zero")
        val vth = vs * r2 / (r1 + r2); val rth = r1 * r2 / (r1 + r2)
        val rows = arrayListOf(r("Vth (V)", vth), r("Rth = Rn (Ω)", rth), r("In (A)", vth / rth), r("most power a load can take (W)", vth * vth / (4 * rth)))
        if (rl > 0.0) { val i = vth / (rth + rl); rows += r("load current (A)", i); rows += r("load voltage (V)", i * rl); rows += r("load power (W)", i * i * rl) }
        return EqResult(rows, "The load sits across R2. Most power is passed when the load equals Rth")
    }

    /** E19: series RLC on AC (v = V, f Hz, R Ω, L mH, C µF). */
    fun rlc(v: List<BigDecimal>): EqResult {
        val volt = d(v, 0); val f = d(v, 1); val res = d(v, 2); val l = d(v, 3) / 1000.0; val c = d(v, 4) / 1e6
        if (volt <= 0.0 || f <= 0.0 || res <= 0.0) return fail("V, f and R must be above zero")
        if (l < 0.0 || c < 0.0) return fail("L and C cannot be below zero")
        val xl = TWO_PI * f * l
        val xc = if (c > 0.0) 1.0 / (TWO_PI * f * c) else 0.0
        val x = xl - xc
        val z = Math.hypot(res, x)
        val i = volt / z
        val rows = arrayListOf(r("XL (Ω)", xl), r("XC (Ω)", xc), r("Z (Ω)", z), r("phase (°)", Math.toDegrees(Math.atan2(x, res))), r("I (A)", i), r("power factor", res / z), r("P (W)", i * i * res), r("VR (V)", i * res), r("VL (V)", i * xl), r("VC (V)", i * xc))
        if (l > 0.0 && c > 0.0) { val f0 = 1.0 / (TWO_PI * Math.sqrt(l * c)); val q = Math.sqrt(l / c) / res; rows += r("resonance f₀ (Hz)", f0); rows += r("Q", q); rows += r("bandwidth (Hz)", f0 / q) }
        return EqResult(rows, "A plus phase means the current lags (inductive). C 0 means no capacitor in the circuit")
    }

    /** E20: RC charging and discharging (v = V, R Ω, C µF, time ms). */
    fun rcTransient(v: List<BigDecimal>): EqResult {
        val volt = d(v, 0); val res = d(v, 1); val c = d(v, 2) / 1e6; val t = d(v, 3) / 1000.0
        if (res <= 0.0 || c <= 0.0 || t < 0.0) return fail("R and C must be above zero and the time not below zero")
        val tau = res * c; val e = Math.exp(-t / tau)
        return EqResult(listOf(r("time constant τ (ms)", tau * 1000.0), r("charging: capacitor (V)", volt * (1 - e)), r("charging: current (A)", volt / res * e), r("discharging: capacitor (V)", volt * e), r("charged (%)", (1 - e) * 100.0), r("5 τ, fully settled (ms)", 5000.0 * tau), r("energy when full (J)", 0.5 * c * volt * volt)), "v = V (1 − e^(−t/τ)) when charging, V e^(−t/τ) when discharging")
    }

    /** E20: RL switching on and off (v = V, R Ω, L mH, time ms). */
    fun rlTransient(v: List<BigDecimal>): EqResult {
        val volt = d(v, 0); val res = d(v, 1); val l = d(v, 2) / 1000.0; val t = d(v, 3) / 1000.0
        if (res <= 0.0 || l <= 0.0 || t < 0.0) return fail("R and L must be above zero and the time not below zero")
        val tau = l / res; val e = Math.exp(-t / tau); val full = volt / res
        return EqResult(listOf(r("time constant τ (ms)", tau * 1000.0), r("final current (A)", full), r("switch on: current (A)", full * (1 - e)), r("switch on: coil voltage (V)", volt * e), r("switch off: current (A)", full * e), r("energy in the coil when full (J)", 0.5 * l * full * full)), "i = (V/R)(1 − e^(−t/τ)) with τ = L/R")
    }

    /** E21: harmonic distortion (v = fundamental, then the 3rd, 5th, 7th, 9th, 11th and 13th harmonic, all in A or V). */
    fun thd(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val f = d(v, 0)
        if (f <= 0.0) return fail("The fundamental must be above zero")
        val orders = listOf(3, 5, 7, 9, 11, 13)
        val h = orders.indices.map { d(v, it + 1) }
        val sumSq = h.sumOf { it * it }
        val thd = Math.sqrt(sumSq) / f
        val k = (f * f + orders.indices.sumOf { h[it] * h[it] * orders[it] * orders[it] }) / (f * f + sumSq)
        return EqResult(listOf(r("THD (%)", thd * 100.0), r("true RMS", Math.sqrt(f * f + sumSq)), r("distortion factor", 1.0 / Math.sqrt(1 + thd * thd)), r("K-factor", k), r("triplen (3rd, 9th) in the neutral, 3 × (A)", 3.0 * Math.hypot(h[0], h[3]))), "THD = √(sum of harmonics²) ÷ fundamental. Triplen harmonics of the three phases add up in the neutral")
    }

    /** E22: unbalanced three-phase currents or voltages (v = A, B, C). */
    fun unbalance(v: List<BigDecimal>): EqResult {
        val a = d(v, 0); val b = d(v, 1); val c = d(v, 2)
        if (a < 0.0 || b < 0.0 || c < 0.0 || a + b + c <= 0.0) return fail("Values cannot be below zero, and not all zero")
        val avg = (a + b + c) / 3.0
        val dev = listOf(a, b, c).maxOf { Math.abs(it - avg) }
        val n = Math.sqrt(Math.max(0.0, a * a + b * b + c * c - a * b - b * c - c * a))
        return EqResult(listOf(r("average", avg), r("unbalance (%)", dev / avg * 100.0), r("neutral current (A)", n)), "Unbalance = largest gap from the average ÷ average (NEMA). The neutral current assumes equal power factors on the phases. Motors need voltage unbalance under about 1 %")
    }

    // ---- Motors ----

    /** E23: speed, torque and efficiency of an induction motor (v = poles, Hz, rpm, output kW, V line, I, pf; V 0 skips efficiency). */
    fun motorSpeed(v: List<BigDecimal>): EqResult {
        val p = v[0].toInt(); val f = d(v, 1); val rpm = d(v, 2); val kw = d(v, 3); val volt = d(v, 4); val amp = d(v, 5); val pf = d(v, 6)
        if (p < 2 || p % 2 != 0) return fail("Poles must be 2, 4, 6, 8 and so on")
        if (f <= 0.0 || rpm < 0.0 || kw < 0.0 || neg(v)) return fail("Frequency must be above zero; the rest cannot be below zero")
        val ns = 120.0 * f / p
        val rows = arrayListOf(r("synchronous speed (rpm)", ns))
        if (rpm > 0.0) {
            if (rpm > ns) return fail("A motor cannot run above its synchronous speed of ${num(ns)} rpm")
            rows += r("slip (%)", (ns - rpm) / ns * 100.0)
            if (kw > 0.0) rows += r("torque (N·m)", 9550.0 * kw / rpm)
        }
        if (volt > 0.0 && amp > 0.0 && pf > 0.0 && kw > 0.0) {
            if (pf > 1.0) return fail("Power factor is at most 1")
            val input = S3 * volt * amp * pf / 1000.0
            rows += r("input (kW)", input); rows += r("efficiency (%)", kw / input * 100.0)
        }
        return EqResult(rows, "Ns = 120 f ÷ poles; torque = 9550 × kW ÷ rpm. Three-phase input = √3 V I pf")
    }

    /** E24: starter parts of a three-phase motor (v = kW, V, pf, efficiency %). */
    fun starter(v: List<BigDecimal>): EqResult {
        val kw = d(v, 0); val volt = d(v, 1); val pf = d(v, 2); val eff = d(v, 3) / 100.0
        if (kw <= 0.0 || volt <= 0.0) return fail("kW and V must be above zero")
        if (pf <= 0.0 || pf > 1.0 || eff <= 0.0 || eff > 1.0) return fail("Power factor is above 0 to 1 and efficiency above 0 to 100 %")
        val flc = kw * 1000.0 / (S3 * volt * pf * eff)
        return EqResult(
            listOf(
                r("full-load current (A)", flc), r("DOL: contactor AC-3 at least (A)", flc), r("DOL: overload setting (A)", flc), r("DOL: starting current, about 6 × (A)", flc * 6.0),
                r("star-delta: main and delta contactor (A)", flc * 0.58), r("star-delta: star contactor (A)", flc * 0.33), r("star-delta: overload setting, in the phase (A)", flc * 0.58), r("star-delta: starting current, about 2 × (A)", flc * 2.0),
                text("use", if (kw <= 5.5) "direct-on-line is usual up to about 5.5 kW" else if (kw <= 30.0) "star-delta or a soft starter" else "soft starter or VFD"),
            ),
            "Rules of thumb: star-delta contactors carry 58 % and 33 % of the line current. Pick the next size up and follow the maker's coordination table",
        )
    }

    /** E25: capacitors of a single-phase motor (v = motor kW, V, Hz). */
    fun motorCapacitor(v: List<BigDecimal>): EqResult {
        val kw = d(v, 0); val volt = d(v, 1); val f = d(v, 2)
        if (kw <= 0.0 || volt <= 0.0 || f <= 0.0) return fail("kW, V and Hz must be above zero")
        val k = (230.0 / volt) * (230.0 / volt) * (50.0 / f)
        return EqResult(
            listOf(
                text("run capacitor", num(30.0 * kw * k) + " to " + num(40.0 * kw * k) + " µF"), text("start capacitor", num(250.0 * kw * k) + " to " + num(350.0 * kw * k) + " µF"),
                r("three-phase motor on one phase, run (µF)", 70.0 * kw * k), text("capacitor voltage", "at least " + num(Math.ceil(volt * 1.6 / 10.0) * 10.0) + " V AC for the run capacitor"),
            ),
            "Rules of thumb at 230 V, 50 Hz (30 to 40 µF per kW to run, about 300 µF per kW to start, 70 µF per kW for a three-phase motor on one phase), scaled for other voltages. The nameplate value comes first",
        )
    }

    /** E26: a motor on a drive (v = poles, base Hz, base V, set Hz, slip %, motor kW). */
    fun vfd(v: List<BigDecimal>): EqResult {
        val p = v[0].toInt(); val fb = d(v, 1); val vb = d(v, 2); val f = d(v, 3); val slip = d(v, 4) / 100.0; val kw = d(v, 5)
        if (p < 2 || p % 2 != 0) return fail("Poles must be 2, 4, 6, 8 and so on")
        if (fb <= 0.0 || vb <= 0.0 || f <= 0.0 || kw < 0.0) return fail("Frequencies and voltage must be above zero")
        if (slip < 0.0 || slip >= 1.0) return fail("Slip is from 0 to under 100 %")
        val below = f <= fb
        val rows = arrayListOf(
            r("speed (rpm)", 120.0 * f / p * (1 - slip)), r("output voltage (V)", if (below) vb * f / fb else vb), r("V/Hz", vb / fb),
            r("torque available (%)", if (below) 100.0 else fb / f * 100.0),
        )
        if (kw > 0.0) rows += r("power available (kW)", if (below) kw * f / fb else kw)
        rows += text("region", if (below) "constant torque (below base speed)" else "constant power, field weakening (above base speed)")
        return EqResult(rows, "Below the base frequency V/Hz stays the same; above it the voltage stays and torque falls. A fan-cooled motor needs extra cooling below about half speed")
    }

    /** E41: motor for a pump (v = flow L/s, head m, pump efficiency %, motor efficiency %, spare %). */
    fun pumpMotor(v: List<BigDecimal>): EqResult {
        val q = d(v, 0); val h = d(v, 1); val pe = d(v, 2) / 100.0; val me = d(v, 3) / 100.0; val spare = d(v, 4) / 100.0
        if (q <= 0.0 || h <= 0.0) return fail("Flow and head must be above zero")
        if (pe <= 0.0 || pe > 1.0 || me <= 0.0 || me > 1.0 || spare < 0.0) return fail("Efficiencies are above 0 to 100 % and the spare not below zero")
        val hyd = 9.81 * q * h / 1000.0
        val shaft = hyd / pe
        return EqResult(listOf(r("water power (kW)", hyd), r("shaft power (kW)", shaft), r("electrical input (kW)", shaft / me), r("shaft power (HP)", shaft / 0.746), text("motor to use", next(MOTORS, shaft * (1 + spare), "kW"))), "Water power = 9.81 × flow (L/s) × head (m) ÷ 1000. Head is the lift plus the pipe friction")
    }

    /** E58: water heater and lift motor (v = water L, rise °C, minutes, heater efficiency %, V, lift kg, speed m/s, lift efficiency %, counterweight %). */
    fun heaterLift(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val l = d(v, 0); val dt = d(v, 1); val min = d(v, 2); val he = d(v, 3) / 100.0; val volt = d(v, 4); val m = d(v, 5); val sp = d(v, 6); val le = d(v, 7) / 100.0; val cw = d(v, 8) / 100.0
        val rows = ArrayList<EqRow>()
        if (l > 0.0 && dt > 0.0 && min > 0.0 && he > 0.0) {
            val kw = l * 4.186 * dt / (min * 60.0) / he
            rows += r("heater (kW)", kw); rows += r("energy (kWh)", kw * min / 60.0)
            if (volt > 0.0) { rows += r("heater current (A)", kw * 1000.0 / volt); rows += r("element resistance (Ω)", volt * volt / (kw * 1000.0)) }
        }
        if (m > 0.0 && sp > 0.0 && le > 0.0) rows += r("lift motor (kW)", m * (1 - cw) * 9.81 * sp / 1000.0 / le)
        if (rows.isEmpty()) return fail("Type the water, rise and minutes for a heater, or the load and speed for a lift")
        return EqResult(rows, "Heater: 4.186 kJ warms 1 litre by 1 °C. Lift: the counterweight % is the share of the rated load it balances (often 40 to 50)")
    }

    // ---- Transformers ----

    /** E27: open and short circuit tests (v = OC volts, OC amps, OC watts, SC volts, SC amps, SC watts). */
    fun transformerTests(v: List<BigDecimal>): EqResult {
        val vo = d(v, 0); val io = d(v, 1); val wo = d(v, 2); val vs = d(v, 3); val isc = d(v, 4); val ws = d(v, 5)
        if (neg(v)) return fail("Values cannot be below zero")
        val rows = ArrayList<EqRow>()
        if (vo > 0.0 && io > 0.0 && wo > 0.0) {
            val pf = wo / (vo * io)
            if (pf > 1.0) return fail("The open-circuit watts are more than V × I")
            val ic = io * pf; val im = io * Math.sqrt(1 - pf * pf)
            rows += r("core loss (W)", wo); rows += r("no-load power factor", pf); rows += r("Rc (Ω)", vo / ic)
            if (im > 0.0) rows += r("Xm (Ω)", vo / im)
        }
        if (vs > 0.0 && isc > 0.0 && ws > 0.0) {
            val z = vs / isc; val req = ws / (isc * isc)
            if (req > z) return fail("The short-circuit watts are more than V × I")
            rows += r("full-load copper loss (W)", ws); rows += r("Zeq (Ω)", z); rows += r("Req (Ω)", req); rows += r("Xeq (Ω)", Math.sqrt(z * z - req * req))
        }
        if (rows.isEmpty()) return fail("Type the three readings of the open-circuit test, of the short-circuit test, or both")
        return EqResult(rows, "Values are on the side where the test was made (open-circuit usually on the low side, short-circuit on the high side). Single-phase equivalent circuit")
    }

    /** E27: efficiency and regulation at a load (v = kVA, load %, pf, core loss W, full-load copper loss W, %R, %X; %R 0 skips regulation). */
    fun transformerEfficiency(v: List<BigDecimal>): EqResult {
        val kva = d(v, 0); val x = d(v, 1) / 100.0; val pf = d(v, 2); val pc = d(v, 3); val pcu = d(v, 4); val pr = d(v, 5); val px = d(v, 6)
        if (kva <= 0.0 || x <= 0.0 || pc < 0.0 || pcu <= 0.0 || pr < 0.0 || px < 0.0) return fail("kVA, load and copper loss must be above zero; the rest not below zero")
        if (pf <= 0.0 || pf > 1.0) return fail("Power factor is above 0 to 1")
        val out = kva * 1000.0 * x * pf
        val loss = pc + x * x * pcu
        val best = Math.sqrt(pc / pcu)
        val rows = arrayListOf(r("output (kW)", out / 1000.0), r("losses (W)", loss), r("efficiency (%)", out / (out + loss) * 100.0), r("load of best efficiency (%)", best * 100.0), r("best efficiency at this pf (%)", kva * 1000.0 * best * pf / (kva * 1000.0 * best * pf + 2 * pc) * 100.0))
        if (pr > 0.0 || px > 0.0) rows += r("regulation, lagging (%)", x * (pr * pf + px * Math.sqrt(1 - pf * pf)))
        return EqResult(rows, "Copper loss grows with the square of the load; efficiency is best where it equals the core loss")
    }

    /** E28: winding a small transformer (v = VA, primary V, secondary V, core area cm², flux T, Hz, current density A/mm²; core 0 = automatic). */
    fun rewinding(v: List<BigDecimal>): EqResult {
        val va = d(v, 0); val vp = d(v, 1); val vsec = d(v, 2); var a = d(v, 3); val b = d(v, 4); val f = d(v, 5); val j = d(v, 6)
        if (va <= 0.0 || vp <= 0.0 || vsec <= 0.0 || b <= 0.0 || f <= 0.0 || j <= 0.0) return fail("VA, voltages, flux, Hz and current density must be above zero")
        if (a < 0.0) return fail("Core area cannot be below zero")
        val auto = a == 0.0
        if (auto) a = 1.152 * Math.sqrt(va)
        val tpv = 1e4 / (4.44 * f * b * a)
        val ip = va / vp / 0.9; val isec = va / vsec
        fun dia(i: Double) = Math.sqrt(4.0 * i / (j * Math.PI))
        return EqResult(
            listOf(r("core area (cm²)", a), r("turns per volt", tpv), r("primary turns", tpv * vp), r("secondary turns, +5 % (turns)", tpv * vsec * 1.05), r("primary current (A)", ip), r("primary wire (mm)", dia(ip)), r("secondary current (A)", isec), r("secondary wire (mm)", dia(isec))),
            (if (auto) "Core area from 1.152 × √VA. " else "") + "Turns per volt = 10⁴ ÷ (4.44 f B A). Use B about 1.0 to 1.2 T for ordinary laminations and 2.5 to 3 A/mm². The secondary has 5 % more turns for the drop under load",
        )
    }

    // ---- Faults, protection ----

    /** E29: fault current behind a transformer and at the end of a cable (v = kVA, V line, Z %, cable m, mm² copper; cable 0 skips). */
    fun shortCircuit(v: List<BigDecimal>): EqResult {
        val kva = d(v, 0); val volt = d(v, 1); val z = d(v, 2); val len = d(v, 3); val mm = d(v, 4)
        if (kva <= 0.0 || volt <= 0.0 || z <= 0.0) return fail("kVA, V and Z % must be above zero")
        if (len < 0.0 || mm < 0.0) return fail("Cable values cannot be below zero")
        val flc = kva * 1000.0 / (S3 * volt)
        val isc = flc / (z / 100.0)
        val rows = arrayListOf(r("full-load current (A)", flc), r("fault at the terminals (kA)", isc / 1000.0), r("fault level (MVA)", kva / (z / 100.0) / 1000.0))
        if (len > 0.0 && mm > 0.0) {
            val zt = volt / S3 / isc
            // Transformer impedance taken as reactance, cable as resistance plus 0.08 mΩ/m reactance
            val rc = 0.0225 * len / mm; val xc = 0.00008 * len
            rows += r("fault at the cable end (kA)", volt / S3 / Math.hypot(rc, zt + xc) / 1000.0)
        }
        rows += text("breaker", "breaking capacity above the fault at its place")
        return EqResult(rows, "An infinite supply behind the transformer is assumed, which is on the safe side. Cable: copper at working temperature, 0.08 mΩ/m reactance; motor contribution is not counted")
    }

    /** E30: cable under a fault, and derated rating (v = fault A, clearing s, k, table rating A, temperature factor, grouping factor; 0 skips a part). */
    fun cableHeat(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val i = d(v, 0); val t = d(v, 1); val k = d(v, 2); val table = d(v, 3); val ct = d(v, 4); val cg = d(v, 5)
        val rows = ArrayList<EqRow>()
        if (i > 0.0 && t > 0.0 && k > 0.0) { val s = i * Math.sqrt(t) / k; rows += r("smallest conductor for the fault (mm²)", s); rows += text("use", next(Electrical.CABLE_SIZES, s, "mm²")) }
        if (table > 0.0 && ct > 0.0 && cg > 0.0) rows += r("rating after derating (A)", table * ct * cg)
        if (rows.isEmpty()) return fail("Type the fault current, time and k, or the table rating with its factors")
        return EqResult(rows, "S = I √t ÷ k (valid up to 5 s). k: copper PVC 115, copper XLPE 143, aluminium PVC 76, aluminium XLPE 94. The rating and its factors come from your cable code's tables")
    }

    /** E31: earth electrode (v = soil Ω·m, rod length m, rod dia mm, rods, plate area m²; plate 0 skips). */
    fun earthing(v: List<BigDecimal>): EqResult {
        val rho = d(v, 0); val len = d(v, 1); val dia = d(v, 2) / 1000.0; val n = d(v, 3); val plate = d(v, 4)
        if (rho <= 0.0 || len <= 0.0 || dia <= 0.0 || n < 1.0) return fail("Soil, rod length and diameter must be above zero, with at least 1 rod")
        if (plate < 0.0) return fail("Plate area cannot be below zero")
        val one = rho / (TWO_PI * len) * (Math.log(8.0 * len / dia) - 1.0)
        val rows = arrayListOf(r("one rod (Ω)", one))
        if (n > 1.0) rows += r("${num(n)} rods in parallel, about (Ω)", one / n * 1.2)
        if (plate > 0.0) rows += r("plate (Ω)", rho / 4.0 * Math.sqrt(Math.PI / plate))
        rows += r("rods for 5 Ω, about", Math.ceil(one * 1.2 / 5.0))
        return EqResult(rows, "R = ρ ÷ (2πL) × (ln(8L/d) − 1). Rods spaced at least their own length apart share the current about 20 % worse than ideal. Soil: wet clay 10 to 50, loam 50 to 150, sand 200 to 1000 Ω·m. Always measure after driving")
    }

    /** E32: earth loop limit and RCD check (v = volts to earth, breaker A, trip multiple, measured loop Ω, RCD mA, earth electrode Ω; 0 skips). */
    fun earthLoop(v: List<BigDecimal>): EqResult {
        val u = d(v, 0); val rated = d(v, 1); val mult = d(v, 2); val zs = d(v, 3); val rcd = d(v, 4); val ra = d(v, 5)
        if (u <= 0.0 || rated <= 0.0 || mult <= 0.0) return fail("Voltage, breaker rating and trip multiple must be above zero")
        if (zs < 0.0 || rcd < 0.0 || ra < 0.0) return fail("Values cannot be below zero")
        val ia = rated * mult
        val max = u / ia
        val rows = arrayListOf(r("current for an instant trip (A)", ia), r("largest loop impedance (Ω)", max), r("with the 0.8 rule for a cold test (Ω)", max * 0.8))
        if (zs > 0.0) { rows += r("fault current with your loop (A)", u / zs); rows += text("breaker trips at once", if (zs <= max * 0.8) "yes" else if (zs <= max) "only just; check hot" else "no: an RCD is needed") }
        if (rcd > 0.0) { rows += r("largest earth resistance for the RCD (Ω)", 50.0 / (rcd / 1000.0)); if (ra > 0.0) rows += r("touch voltage at trip (V)", rcd / 1000.0 * ra) }
        return EqResult(rows, "Trip multiple: 5 for a B curve, 10 for C, 20 for D. The RCD rule keeps the touch voltage at or under 50 V")
    }

    /** E33: current transformer (v = CT primary A, CT secondary A, line current A, burden Ω, CT VA rating; burden 0 skips). */
    fun ct(v: List<BigDecimal>): EqResult {
        val p = d(v, 0); val s = d(v, 1); val i = d(v, 2); val z = d(v, 3); val va = d(v, 4)
        if (p <= 0.0 || s <= 0.0 || i < 0.0 || z < 0.0 || va < 0.0) return fail("CT ratings must be above zero; the rest not below zero")
        val isec = i * s / p
        val rows = arrayListOf(r("ratio", p / s), r("secondary current (A)", isec), r("loading of the CT (%)", i / p * 100.0))
        if (z > 0.0) { val b = s * s * z; rows += r("burden at rated current (VA)", b); if (va > 0.0) rows += text("burden", if (b <= va) "within the CT rating" else "too high: the CT will lose accuracy") }
        return EqResult(rows, "Burden = lead and meter resistance (there and back) × rated secondary current². Never open the secondary of a loaded CT")
    }

    /** E53: IDMT relay time (v = pick-up A, fault A, time multiplier, curve 1-4). */
    fun idmt(v: List<BigDecimal>): EqResult {
        val set = d(v, 0); val fault = d(v, 1); val tms = d(v, 2); val curve = v[3].toInt()
        if (set <= 0.0 || fault <= 0.0 || tms <= 0.0) return fail("Pick-up, fault current and time multiplier must be above zero")
        val (k, a, name) = when (curve) { 1 -> Triple(0.14, 0.02, "standard inverse"); 2 -> Triple(13.5, 1.0, "very inverse"); 3 -> Triple(80.0, 2.0, "extremely inverse"); 4 -> Triple(120.0, 1.0, "long-time inverse"); else -> return fail("Curve: 1 standard, 2 very, 3 extremely, 4 long-time inverse") }
        val m = fault / set
        if (m <= 1.0) return fail("The fault current is not above the pick-up, so the relay does not operate")
        val t = tms * k / (Math.pow(m, a) - 1.0)
        return EqResult(listOf(text("curve", "IEC $name"), r("multiple of pick-up", m), r("operating time (s)", t), r("upstream relay should take at least (s)", t + 0.3)), "t = TMS × k ÷ (M^α − 1). A grading margin of 0.3 to 0.4 s between relays in series is usual")
    }

    /** E34: lightning strikes to a building (v = length m, width m, height m, thunder days a year). */
    fun lightning(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val w = d(v, 1); val h = d(v, 2); val td = d(v, 3)
        if (l <= 0.0 || w <= 0.0 || h <= 0.0 || td <= 0.0) return fail("All values must be above zero")
        val ae = l * w + 6.0 * h * (l + w) + 9.0 * Math.PI * h * h
        val ng = 0.1 * td
        val nd = ng * ae * 1e-6
        return EqResult(listOf(r("ground strikes (per km² a year)", ng), r("collection area (m²)", ae), r("strikes to the building a year", nd), r("one strike in about (years)", 1.0 / nd), r("ground radius covered by a rod as high as the roof, 45° (m)", h)), "IEC 62305 collection area for a lone box-shaped building; Ng ≈ 0.1 × thunder days. A full risk assessment decides the protection level")
    }

    /** E35: arc flash energy by the Lee method (v = system kV, bolted fault kA, clearing s, working distance mm). */
    fun arcFlash(v: List<BigDecimal>): EqResult {
        val kv = d(v, 0); val ka = d(v, 1); val t = d(v, 2); val dist = d(v, 3)
        if (kv <= 0.0 || ka <= 0.0 || t <= 0.0 || dist <= 0.0) return fail("All values must be above zero")
        val e = 2.142e6 * kv * ka * t / (dist * dist)
        val cal = e / 4.184
        val boundary = Math.sqrt(2.142e6 * kv * ka * t / 5.0)
        val ppe = when { cal <= 1.2 -> "below 1.2: ordinary work clothes"; cal <= 4.0 -> "arc-rated clothing of at least 4 cal/cm²"; cal <= 8.0 -> "at least 8 cal/cm²"; cal <= 25.0 -> "at least 25 cal/cm²"; cal <= 40.0 -> "at least 40 cal/cm²"; else -> "above 40: do not work live" }
        return EqResult(listOf(r("incident energy (cal/cm²)", cal), r("incident energy (J/cm²)", e), r("arc flash boundary (mm)", boundary), text("clothing", ppe)), "Lee's theoretical method: it over-states the energy below 15 kV and is only a first estimate. A real arc flash study uses IEEE 1584 and must be done by a qualified engineer")
    }

    // ---- Installation ----

    /** E36: conduit fill and tray width (v = cable outer dia mm, cables, conduit inner dia mm, tray: spare %). */
    fun conduit(v: List<BigDecimal>): EqResult {
        val od = d(v, 0); val n = d(v, 1); val id = d(v, 2); val spare = d(v, 3)
        if (od <= 0.0 || n < 1.0) return fail("Cable diameter must be above zero, with at least 1 cable")
        if (id < 0.0 || spare < 0.0) return fail("Values cannot be below zero")
        val limit = if (n < 1.5) 53.0 else if (n < 2.5) 31.0 else 40.0
        val need = Math.sqrt(n * od * od / (limit / 100.0))
        val rows = arrayListOf(r("fill limit (%)", limit), r("smallest conduit inner dia (mm)", need))
        if (id > 0.0) { val fill = n * od * od / (id * id) * 100.0; rows += r("fill of your conduit (%)", fill); rows += text("conduit", if (fill <= limit) "all right" else "too full") }
        rows += r("tray width, one layer (mm)", n * od * (1 + spare / 100.0))
        return EqResult(rows, "Fill limits by area: 53 % for one cable, 31 % for two, 40 % for three or more (NEC). Tray: cables side by side in one layer plus the spare")
    }

    /** E37: busbar rating and cable loss (v = bar width mm, bar thickness mm, metal 1 Cu 2 Al, load A, cable m, mm² copper, phases 1 or 3, hours a year, price per kWh; 0 skips). */
    fun busbarLoss(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val w = d(v, 0); val t = d(v, 1); val metal = v[2].toInt(); val amp = d(v, 3); val len = d(v, 4); val mm = d(v, 5); val ph = v[6].toInt(); val hrs = d(v, 7); val price = d(v, 8)
        val rows = ArrayList<EqRow>()
        if (w > 0.0 && t > 0.0) {
            if (metal != 1 && metal != 2) return fail("Metal: 1 copper, 2 aluminium")
            val density = if (metal == 1) 1.6 else 1.0
            rows += r("bar area (mm²)", w * t); rows += r("bar rating, about (A)", w * t * density)
            if (amp > 0.0) rows += r("bar area for your load (mm²)", amp / density)
        }
        if (amp > 0.0 && len > 0.0 && mm > 0.0) {
            if (ph != 1 && ph != 3) return fail("Phases: 1 or 3")
            val res = 0.0225 * len / mm
            val loss = (if (ph == 3) 3.0 else 2.0) * amp * amp * res
            rows += r("cable loss (W)", loss)
            if (hrs > 0.0) { rows += r("energy lost a year (kWh)", loss * hrs / 1000.0); if (price > 0.0) rows += r("cost a year", loss * hrs / 1000.0 * price) }
        }
        if (rows.isEmpty()) return fail("Type the bar size, or the load with the cable length and size")
        return EqResult(rows, "Bar rule of thumb: copper 1.6 A/mm², aluminium 1.0 A/mm² (less for big bars or hot panels). Cable loss = I² R on 2 or 3 conductors, copper at working temperature")
    }

    /** E38: maximum demand of a board (v = connected kW, demand factor %, diversity factor, pf, V line, phases 1 or 3, ways used, spare %). */
    fun demand(v: List<BigDecimal>): EqResult {
        val kw = d(v, 0); val df = d(v, 1) / 100.0; val div = d(v, 2); val pf = d(v, 3); val volt = d(v, 4); val ph = v[5].toInt(); val ways = d(v, 6); val spare = d(v, 7) / 100.0
        if (kw <= 0.0 || df <= 0.0 || df > 1.0 || div < 1.0 || volt <= 0.0) return fail("kW and V above zero, demand factor above 0 to 100 %, diversity 1 or more")
        if (pf <= 0.0 || pf > 1.0) return fail("Power factor is above 0 to 1")
        if (ph != 1 && ph != 3) return fail("Phases: 1 or 3")
        if (ways < 0.0 || spare < 0.0) return fail("Ways and spare cannot be below zero")
        val md = kw * df / div
        val amp = md * 1000.0 / ((if (ph == 3) S3 else 1.0) * volt * pf)
        val rows = arrayListOf(r("maximum demand (kW)", md), r("maximum demand (kVA)", md / pf), r("current (A)", amp), text("main breaker", next(Electrical.BREAKER_SIZES, amp * 1.25, "A")))
        if (ways > 0.0) rows += r("board ways with spare", Math.ceil(ways * (1 + spare)))
        return EqResult(rows, "Demand factor = largest demand ÷ connected load of one consumer; diversity (1 or more) spreads the peaks of several consumers. Main breaker = 1.25 × the demand current, next size up")
    }

    /** E39: lamps for a room by the lumen method (v = length m, width m, lux wanted, lumens a lamp, utilisation, maintenance, watts a lamp). */
    fun lighting(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val w = d(v, 1); val lux = d(v, 2); val lm = d(v, 3); val uf = d(v, 4); val mf = d(v, 5); val watt = d(v, 6)
        if (l <= 0.0 || w <= 0.0 || lux <= 0.0 || lm <= 0.0) return fail("Room, lux and lumens must be above zero")
        if (uf <= 0.0 || uf > 1.0 || mf <= 0.0 || mf > 1.0 || watt < 0.0) return fail("Utilisation and maintenance factors are above 0 to 1")
        val n = Math.ceil(lux * l * w / (lm * uf * mf))
        val rows = arrayListOf(r("lamps", n), r("lux you get", n * lm * uf * mf / (l * w)))
        if (watt > 0.0) { rows += r("load (W)", n * watt); rows += r("W per m²", n * watt / (l * w)) }
        return EqResult(rows, "N = lux × area ÷ (lumens × UF × MF). Typical UF 0.4 to 0.6 and MF 0.8. Lux: corridor 100, living room 150, kitchen and classroom 300, office 300 to 500, drawing or fine work 750")
    }

    /** E40: fans, ventilation and a rough AC size (v = length m, width m, height m, air changes an hour). */
    fun fanAc(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val w = d(v, 1); val h = d(v, 2); val ach = d(v, 3)
        if (l <= 0.0 || w <= 0.0 || h <= 0.0 || ach < 0.0) return fail("Room sizes must be above zero")
        val a = l * w
        val sweep = when { a <= 6.0 -> "900 mm (36 in)"; a <= 9.0 -> "1050 mm (42 in)"; a <= 13.0 -> "1200 mm (48 in)"; else -> "1400 mm (56 in), or more fans" }
        val rows = arrayListOf(r("floor (m²)", a), text("ceiling fan", sweep), r("ceiling fans, one per 12 m²", Math.ceil(a / 12.0)), r("AC, about 140 W per m² (ton)", a * 140.0 / 3517.0))
        if (ach > 0.0) { val q = a * h * ach; rows += r("exhaust fan (m³/h)", q); rows += r("exhaust fan (CFM)", q / 1.699) }
        return EqResult(rows, "Rules of thumb. Air changes an hour: living room 4 to 6, kitchen 15 to 30, toilet 6 to 10, workshop 6 to 12")
    }

    /** E42: sag of an overhead line (v = span m, conductor kg/m, tension kgf, wind and ice extra kg/m). */
    fun sag(v: List<BigDecimal>): EqResult {
        val span = d(v, 0); val wt = d(v, 1); val ten = d(v, 2); val extra = d(v, 3)
        if (span <= 0.0 || wt <= 0.0 || ten <= 0.0 || extra < 0.0) return fail("Span, weight and tension must be above zero")
        val w = Math.hypot(wt, extra)
        val s = w * span * span / (8.0 * ten)
        return EqResult(listOf(r("sag (m)", s), r("conductor length (m)", span + 8.0 * s * s / (3.0 * span)), r("sag as % of span", s / span * 100.0), r("loading used (kg/m)", w)), "Level supports, parabola: sag = w L² ÷ (8 T). The extra load is taken sideways (wind), so it adds as √(w² + extra²)")
    }

    /** E56: cable pulling tension (v = cable kg/m, friction, straight m, tension going in N, bend °, conductor mm² in all, metal 1 Cu 2 Al). */
    fun pulling(v: List<BigDecimal>): EqResult {
        val wt = d(v, 0); val mu = d(v, 1); val len = d(v, 2); val tin = d(v, 3); val bend = d(v, 4); val mm = d(v, 5); val metal = v[6].toInt()
        if (wt <= 0.0 || mu <= 0.0 || len < 0.0 || tin < 0.0 || bend < 0.0 || mm < 0.0) return fail("Weight and friction must be above zero; the rest not below zero")
        val straight = tin + wt * 9.81 * mu * len
        val after = straight * Math.exp(mu * Math.toRadians(bend))
        val rows = arrayListOf(r("after the straight run (N)", straight), r("after the bend (N)", after))
        if (mm > 0.0) {
            if (metal != 1 && metal != 2) return fail("Metal: 1 copper, 2 aluminium")
            val max = mm * (if (metal == 1) 50.0 else 30.0)
            rows += r("largest pull on the conductors (N)", max); rows += text("pull", if (after <= max) "all right" else "too high: pull from the other end or add a pull box")
        }
        return EqResult(rows, "Straight: T = T in + weight × 9.81 × μ × length. Bend: T out = T in × e^(μθ). μ about 0.3 to 0.5 with lubricant. Limit 50 N/mm² for copper, 30 for aluminium")
    }

    // ---- Energy, solar, storage ----

    /** E43: saving from a better lamp or machine (v = old W, new W, hours a day, number, price per kWh, cost of the change). */
    fun saving(v: List<BigDecimal>): EqResult {
        val old = d(v, 0); val new = d(v, 1); val h = d(v, 2); val n = d(v, 3); val price = d(v, 4); val cost = d(v, 5)
        if (old <= 0.0 || new < 0.0 || h <= 0.0 || n <= 0.0 || price < 0.0 || cost < 0.0) return fail("Old watts, hours and number must be above zero")
        if (new >= old) return fail("The new load is not lower than the old one")
        val kwh = (old - new) * h * 365.0 * n / 1000.0
        val rows = arrayListOf(r("saved a year (kWh)", kwh), r("saved (%)", (old - new) / old * 100.0), r("money saved a year", kwh * price), r("CO₂ saved, 0.6 kg/kWh (kg)", kwh * 0.6))
        if (cost > 0.0 && price > 0.0) rows += r("pays back in (months)", cost / (kwh * price) * 12.0)
        return EqResult(rows, null)
    }

    /** E44: array for a solar pump (v = water m³ a day, total head m, sun hours, pump and motor efficiency %, array losses %, panel W). */
    fun solarPump(v: List<BigDecimal>): EqResult {
        val vol = d(v, 0); val h = d(v, 1); val psh = d(v, 2); val eff = d(v, 3) / 100.0; val loss = d(v, 4) / 100.0; val panel = d(v, 5)
        if (vol <= 0.0 || h <= 0.0 || psh <= 0.0) return fail("Water, head and sun hours must be above zero")
        if (eff <= 0.0 || eff > 1.0 || loss < 0.0 || loss >= 1.0 || panel < 0.0) return fail("Efficiency is above 0 to 100 % and losses 0 to under 100 %")
        val kwh = 9.81 * 1000.0 * vol * h / 3.6e6
        val wp = kwh / eff / psh / (1 - loss) * 1000.0
        val rows = arrayListOf(r("water energy a day (kWh)", kwh), r("electrical energy a day (kWh)", kwh / eff), r("array (Wp)", wp), r("average flow in sun hours (m³/h)", vol / psh))
        if (panel > 0.0) rows += r("panels", Math.ceil(wp / panel))
        return EqResult(rows, "Water energy = 2.725 Wh for each m³ lifted 1 m. Pump and motor together are about 35 to 55 % efficient")
    }

    /** E44: panels in a string (v = inverter max V, MPPT lowest V, panel Voc, panel Vmp, Voc coefficient %/°C, coldest °C, hottest cell °C). */
    fun strings(v: List<BigDecimal>): EqResult {
        val vmax = d(v, 0); val vmin = d(v, 1); val voc = d(v, 2); val vmp = d(v, 3); val beta = d(v, 4) / 100.0; val cold = d(v, 5); val hot = d(v, 6)
        if (vmax <= 0.0 || vmin <= 0.0 || voc <= 0.0 || vmp <= 0.0 || vmp > voc) return fail("Voltages must be above zero, and Vmp not above Voc")
        if (beta >= 0.0) return fail("The Voc temperature coefficient is a minus number, for example −0.28")
        val vocCold = voc * (1 + beta * (cold - 25.0))
        val vmpHot = vmp * (1 + beta * (hot - 25.0))
        val most = Math.floor(vmax / vocCold); val least = Math.ceil(vmin / vmpHot)
        return EqResult(listOf(r("Voc on the coldest morning (V)", vocCold), r("Vmp of a hot cell (V)", vmpHot), r("most panels in a string", most), r("fewest panels in a string", least), text("string", if (least <= most) "use ${num(least)} to ${num(most)} panels" else "no string length fits this inverter")), "Most = inverter maximum ÷ cold Voc (never go over). Fewest = MPPT lowest ÷ hot Vmp. A cell runs about 25 to 30 °C above the air in full sun")
    }

    /** E45: battery bank (v = load W, hours, system V, depth of discharge %, efficiency %, one battery V, one battery Ah). */
    fun batteryBank(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val h = d(v, 1); val sys = d(v, 2); val dod = d(v, 3) / 100.0; val eff = d(v, 4) / 100.0; val bv = d(v, 5); val bah = d(v, 6)
        if (w <= 0.0 || h <= 0.0 || sys <= 0.0 || bv <= 0.0 || bah <= 0.0) return fail("Load, hours, voltages and Ah must be above zero")
        if (dod <= 0.0 || dod > 1.0 || eff <= 0.0 || eff > 1.0) return fail("Depth of discharge and efficiency are above 0 to 100 %")
        val ah = w * h / sys / dod / eff
        val series = Math.ceil(sys / bv - 1e-9); val par = Math.ceil(ah / bah)
        return EqResult(listOf(r("energy needed (kWh)", w * h / 1000.0), r("bank capacity (Ah)", ah), r("in series", series), r("strings in parallel", par), r("batteries", series * par), r("bank you get (Ah)", par * bah)), "Depth of discharge: lead-acid 50 %, tubular 70 to 80 %, lithium (LiFePO₄) 80 to 90 %")
    }

    /** E45: charging an electric vehicle (v = battery kWh, charger kW, from %, to %, charging efficiency %, price per kWh, Wh per km). */
    fun evCharge(v: List<BigDecimal>): EqResult {
        val cap = d(v, 0); val kw = d(v, 1); val from = d(v, 2); val to = d(v, 3); val eff = d(v, 4) / 100.0; val price = d(v, 5); val whkm = d(v, 6)
        if (cap <= 0.0 || kw <= 0.0) return fail("Battery and charger must be above zero")
        if (from < 0.0 || to > 100.0 || to <= from) return fail("Charge from a lower % to a higher one, within 0 to 100")
        if (eff <= 0.0 || eff > 1.0 || price < 0.0 || whkm < 0.0) return fail("Efficiency is above 0 to 100 %")
        val add = cap * (to - from) / 100.0
        val grid = add / eff
        val rows = arrayListOf(r("energy into the battery (kWh)", add), r("energy from the socket (kWh)", grid), r("time (hours)", grid / kw))
        if (price > 0.0) rows += r("cost", grid * price)
        if (whkm > 0.0) { rows += r("range added (km)", add * 1000.0 / whkm); if (price > 0.0) rows += r("cost per km", grid * price / (add * 1000.0 / whkm)) }
        return EqResult(rows, "Charging slows above about 80 %, so the real time to 100 % is longer. A 16 A socket gives about 3.3 kW")
    }

    /** E59: net metering bill (v = solar kWh, used directly %, kWh taken from the grid, import price, export price). */
    fun netMetering(v: List<BigDecimal>): EqResult {
        val gen = d(v, 0); val self = d(v, 1) / 100.0; val imp = d(v, 2); val pin = d(v, 3); val pout = d(v, 4)
        if (gen <= 0.0 || imp < 0.0 || pin < 0.0 || pout < 0.0) return fail("Generation must be above zero; the rest not below zero")
        if (self < 0.0 || self > 1.0) return fail("Self-use is 0 to 100 %")
        val used = gen * self; val exp = gen - used
        val before = (imp + used) * pin
        val after = imp * pin - exp * pout
        return EqResult(listOf(r("used directly (kWh)", used), r("exported (kWh)", exp), r("bill without solar", before), r("bill with solar", after), r("saving", before - after), r("net energy from the grid (kWh)", imp - exp)), "Grid kWh is what the meter still imports with solar running. A minus bill is a credit")
    }

    /** E60: energy audit of up to five loads (v = W and hours a day of each load, then price per kWh). */
    fun audit(v: List<BigDecimal>): EqResult {
        if (neg(v)) return fail("Values cannot be below zero")
        val kwh = (0..4).map { d(v, it * 2) * d(v, it * 2 + 1) / 1000.0 }
        val price = d(v, 10)
        val total = kwh.sum()
        if (total <= 0.0) return fail("Type the watts and hours of at least one load")
        val rows = ArrayList<EqRow>()
        kwh.forEachIndexed { i, k -> if (k > 0.0) rows += text("load ${i + 1}", num(k) + " kWh a day, " + num(Math.round(k / total * 1000.0) / 10.0) + " %") }
        rows += r("total a day (kWh)", total); rows += r("total a month (kWh)", total * 30.0)
        if (price > 0.0) rows += r("cost a month", total * 30.0 * price)
        rows += text("biggest user", "load ${kwh.indexOf(kwh.max()) + 1}: start saving there")
        return EqResult(rows, "For several of the same thing type their watts added together")
    }

    /** E61: generator fuel and transfer switch (v = generator kVA, pf, load %, litres per kWh, tank L, fuel price, V line). */
    fun genFuel(v: List<BigDecimal>): EqResult {
        val kva = d(v, 0); val pf = d(v, 1); val load = d(v, 2) / 100.0; val sfc = d(v, 3); val tank = d(v, 4); val price = d(v, 5); val volt = d(v, 6)
        if (kva <= 0.0 || load <= 0.0 || load > 1.1 || sfc <= 0.0) return fail("kVA and fuel rate must be above zero and the load above 0 to 110 %")
        if (pf <= 0.0 || pf > 1.0 || tank < 0.0 || price < 0.0 || volt < 0.0) return fail("Power factor is above 0 to 1")
        val kw = kva * pf * load
        val lph = kw * sfc
        val rows = arrayListOf(r("load (kW)", kw), r("fuel (L/h)", lph))
        if (tank > 0.0) rows += r("hours on the tank", tank / lph)
        if (price > 0.0) { rows += r("fuel cost an hour", lph * price); rows += r("fuel cost per kWh", sfc * price) }
        if (volt > 0.0) { val amp = kva * 1000.0 / (S3 * volt); rows += r("generator full current (A)", amp); rows += text("transfer switch (ATS)", next(Electrical.BREAKER_SIZES, amp * 1.25, "A")) }
        return EqResult(rows, "A diesel set burns about 0.25 to 0.30 litre per kWh near full load and more per kWh at light load")
    }

    /** E62: supply quality check (v = nominal V, measured V, nominal Hz, measured Hz, voltage THD %, unbalance %). */
    fun quality(v: List<BigDecimal>): EqResult {
        val vn = d(v, 0); val vm = d(v, 1); val fn = d(v, 2); val fm = d(v, 3); val thd = d(v, 4); val unb = d(v, 5)
        if (vn <= 0.0 || vm <= 0.0 || fn <= 0.0 || fm <= 0.0 || thd < 0.0 || unb < 0.0) return fail("Voltages and frequencies must be above zero")
        val dv = (vm - vn) / vn * 100.0; val df = (fm - fn) / fn * 100.0
        return EqResult(
            listOf(
                r("voltage deviation (%)", dv), text("voltage", if (Math.abs(dv) <= 6.0) "good (within ±6 %)" else if (Math.abs(dv) <= 10.0) "acceptable (within ±10 %)" else "out of limits"),
                r("frequency deviation (%)", df), text("frequency", if (Math.abs(df) <= 1.0) "good (within ±1 %)" else "out of limits"),
                text("voltage THD", if (thd <= 5.0) "good (5 % or less)" else if (thd <= 8.0) "acceptable (8 % or less)" else "too high"),
                text("unbalance", if (unb <= 1.0) "good for motors (1 % or less)" else if (unb <= 2.0) "acceptable (2 % or less); derate motors" else "too high"),
            ),
            "Limits after EN 50160 (±10 % voltage, 8 % THD, 2 % unbalance) and IEEE 519 (5 % THD at low voltage); your utility's own limits apply",
        )
    }

    // ---- Power system ----

    /** E51: per-unit values and fault level (v = base MVA, base kV, impedance Ω, pu on the old base, old base MVA; 0 skips). */
    fun perUnit(v: List<BigDecimal>): EqResult {
        val mva = d(v, 0); val kv = d(v, 1); val z = d(v, 2); val pu = d(v, 3); val old = d(v, 4)
        if (mva <= 0.0 || kv <= 0.0) return fail("Base MVA and base kV must be above zero")
        if (z < 0.0 || pu < 0.0 || old < 0.0) return fail("Values cannot be below zero")
        val zb = kv * kv / mva; val ib = mva * 1000.0 / (S3 * kv)
        val rows = arrayListOf(r("base impedance (Ω)", zb), r("base current (A)", ib))
        if (z > 0.0) { rows += r("impedance (pu)", z / zb); rows += r("fault level through it (MVA)", mva / (z / zb)); rows += r("fault current through it (kA)", ib / (z / zb) / 1000.0) }
        if (pu > 0.0 && old > 0.0) { val n = pu * mva / old; rows += r("pu on the new base", n); rows += r("fault level (MVA)", mva / n) }
        return EqResult(rows, "Z base = kV² ÷ MVA; pu new = pu old × MVA new ÷ MVA old (same voltage). Fault MVA = base MVA ÷ total pu impedance")
    }

    /** E52: a two-bus feeder (v = sending kV line, R Ω, X Ω, load kW, load kvar). */
    fun loadFlow(v: List<BigDecimal>): EqResult {
        val vs = d(v, 0) * 1000.0; val res = d(v, 1); val x = d(v, 2); val p = d(v, 3) * 1000.0; val q = d(v, 4) * 1000.0
        if (vs <= 0.0 || res < 0.0 || x < 0.0 || p < 0.0) return fail("Sending voltage must be above zero; R, X and kW not below zero")
        // Per phase, fixed-point on the receiving voltage: I = conj(S / V), V = Vs − I Z
        val e = vs / S3
        var vr = e; var vi = 0.0
        val sp = p / 3.0; val sq = q / 3.0
        repeat(60) {
            val m2 = vr * vr + vi * vi
            if (m2 < 1e-6) return fail("The line cannot carry this load: the voltage collapses")
            val ir = (sp * vr + sq * vi) / m2; val ii = (sp * vi - sq * vr) / m2
            vr = e - (ir * res - ii * x); vi = -(ir * x + ii * res)
        }
        val mag = Math.hypot(vr, vi)
        val m2 = mag * mag
        val ir = (sp * vr + sq * vi) / m2; val ii = (sp * vi - sq * vr) / m2
        val amp = Math.hypot(ir, ii)
        // One more step must give the same voltage; otherwise the iteration did not settle and there is no working point
        val nr = e - (ir * res - ii * x); val ni = -(ir * x + ii * res)
        if (mag < e * 0.5 || mag > e * 1.3 || Math.hypot(nr - vr, ni - vi) > e * 1e-6) return fail("The line cannot carry this load: the voltage collapses")
        val loss = 3.0 * amp * amp * res
        return EqResult(listOf(r("receiving voltage (kV line)", mag * S3 / 1000.0), r("voltage drop (%)", (e - mag) / e * 100.0), r("angle (°)", Math.toDegrees(Math.atan2(vi, vr))), r("current (A)", amp), r("line loss (kW)", loss / 1000.0), r("loss (% of the load)", if (p > 0.0) loss / p * 100.0 else 0.0)), "One feeder between two buses, balanced three-phase, constant-power load, solved by iteration. A network of many buses is beyond this tool")
    }

    /** E54: first sizing of a substation transformer (v = present demand kVA, growth % a year, years, loading %, HV kV, LV V, Z %). */
    fun substation(v: List<BigDecimal>): EqResult {
        val md = d(v, 0); val g = d(v, 1) / 100.0; val yrs = d(v, 2); val loading = d(v, 3) / 100.0; val hv = d(v, 4); val lv = d(v, 5); val z = d(v, 6)
        if (md <= 0.0 || hv <= 0.0 || lv <= 0.0 || z <= 0.0) return fail("Demand, voltages and Z % must be above zero")
        if (g < 0.0 || yrs < 0.0 || loading <= 0.0 || loading > 1.0) return fail("Growth and years not below zero; loading above 0 to 100 %")
        val future = md * Math.pow(1 + g, yrs)
        val need = future / loading
        val size = TRANSFORMERS.firstOrNull { it >= need - 1e-9 }
        val rows = arrayListOf(r("future demand (kVA)", future), r("rating needed (kVA)", need), text("transformer", size?.let { num(it) + " kVA" } ?: "above 3150 kVA: use two or more"))
        if (size != null) {
            val ilv = size * 1000.0 / (S3 * lv)
            rows += r("HV current (A)", size / (S3 * hv)); rows += r("LV current (A)", ilv); rows += r("LV fault level (kA)", ilv / (z / 100.0) / 1000.0); rows += text("LV breaker", next(Electrical.BREAKER_SIZES + listOf(800.0, 1000.0, 1250.0, 1600.0, 2000.0, 2500.0, 3200.0, 4000.0, 5000.0), ilv, "A") + ", breaking capacity above the fault level")
        }
        return EqResult(rows, "Loading: run a transformer at about 70 to 80 % of its rating at peak. Typical Z: 4 % up to 630 kVA, 5 to 6 % above")
    }

    /** E55: grounding grid of a substation (v = soil Ω·m, grid area m², buried conductor m, fault current to earth A, fault s, surface layer Ω·m). */
    fun groundGrid(v: List<BigDecimal>): EqResult {
        val rho = d(v, 0); val a = d(v, 1); val len = d(v, 2); val ig = d(v, 3); val t = d(v, 4); val rs = d(v, 5)
        if (rho <= 0.0 || a <= 0.0 || len <= 0.0 || ig <= 0.0 || t <= 0.0 || rs <= 0.0) return fail("All values must be above zero")
        val rg = rho / 4.0 * Math.sqrt(Math.PI / a) + rho / len
        val k = 0.116 / Math.sqrt(t)
        val gpr = ig * rg
        val touch = (1000.0 + 1.5 * rs) * k
        return EqResult(listOf(r("grid resistance (Ω)", rg), r("ground potential rise (V)", gpr), r("tolerable touch voltage, 50 kg (V)", touch), r("tolerable step voltage, 50 kg (V)", (1000.0 + 6.0 * rs) * k), text("first check", if (gpr <= touch) "safe: the rise is below the touch limit" else "the rise is above the touch limit: the mesh voltage must be worked out (IEEE 80)")), "Laurent-Niemann resistance and the IEEE 80 body limits with no surface-layer correction. Crushed rock is about 3000 Ω·m. This is only the first step of a grid design")
    }

    /** E57: scaling an analogue signal (v = signal, signal low, signal high, range low, range high, a wanted value; the wanted value is turned back into a signal). */
    fun scaling(v: List<BigDecimal>): EqResult {
        val s = d(v, 0); val s0 = d(v, 1); val s1 = d(v, 2); val e0 = d(v, 3); val e1 = d(v, 4); val want = d(v, 5)
        if (s1 == s0 || e1 == e0) return fail("The low and high ends must differ")
        val pct = (s - s0) / (s1 - s0)
        val rows = arrayListOf(r("value", e0 + pct * (e1 - e0)), r("of range (%)", pct * 100.0), r("raw count, 12-bit", Math.round(pct * 4095.0).toDouble()), r("raw count, Siemens 0 to 27648", Math.round(pct * 27648.0).toDouble()), r("signal for the wanted value", s0 + (want - e0) / (e1 - e0) * (s1 - s0)))
        rows += text("signal", if (pct < -0.02) "under range: broken wire or sensor fault" else if (pct > 1.02) "over range" else "in range")
        return EqResult(rows, "For example 4 to 20 mA for 0 to 10 bar: 12 mA is 5 bar. value = low + (signal − signal low) ÷ span × range")
    }

    // ---- Reference ----

    private val IP1 = listOf("no protection", "objects over 50 mm (back of a hand)", "objects over 12.5 mm (a finger)", "objects over 2.5 mm (tools, thick wire)", "objects over 1 mm (wire, screws)", "dust-protected: some dust gets in but does no harm", "dust-tight")
    private val IP2 = listOf("no protection", "dripping water", "dripping water when tilted 15°", "spraying water up to 60°", "splashing from all sides", "water jets", "powerful jets", "dipping to 1 m for 30 minutes", "staying under water (as the maker states)", "high-pressure, hot water jets")

    /** E47: what an IP code means (v = first digit 0-6, second digit 0-9). */
    fun ipCode(v: List<BigDecimal>): EqResult {
        val a = v[0].toInt(); val b = v[1].toInt()
        if (a !in 0..6 || b !in 0..9) return fail("The first digit is 0 to 6 and the second 0 to 9")
        val use = when { a >= 6 && b >= 7 -> "under water for a time"; a >= 5 && b >= 5 -> "outdoors, hose-down areas"; a >= 4 && b >= 4 -> "outdoors under cover, bathrooms"; a >= 2 -> "dry indoor rooms only"; else -> "inside closed panels only" }
        return EqResult(listOf(text("code", "IP$a$b"), text("solids", IP1[a]), text("water", IP2[b]), text("fit for", use)), "IEC 60529")
    }

    private val COLOURS = listOf(
        "IEC (new colours)" to listOf("L1" to "brown", "L2" to "black", "L3" to "grey", "neutral" to "blue", "earth" to "green-yellow"),
        "old British (red, yellow, blue)" to listOf("L1" to "red", "L2" to "yellow", "L3" to "blue", "neutral" to "black", "earth" to "green"),
        "India" to listOf("L1" to "red", "L2" to "yellow", "L3" to "blue", "neutral" to "black", "earth" to "green"),
        "USA 120/208/240 V" to listOf("L1" to "black", "L2" to "red", "L3" to "blue", "neutral" to "white", "earth" to "green or bare"),
        "USA 277/480 V" to listOf("L1" to "brown", "L2" to "orange", "L3" to "yellow", "neutral" to "grey", "earth" to "green or bare"),
        "DC (IEC)" to listOf("positive" to "brown", "negative" to "grey", "mid-wire" to "blue", "earth" to "green-yellow"),
        "DC, solar and battery (common)" to listOf("positive" to "red", "negative" to "black", "earth" to "green-yellow"),
    )

    /** E47: wire colours of a standard (v = standard 1-7). */
    fun wireColours(v: List<BigDecimal>): EqResult {
        val k = v[0].toInt()
        if (k < 1 || k > COLOURS.size) return fail("Standard: " + COLOURS.mapIndexed { i, c -> "${i + 1} ${c.first}" }.joinToString(", "))
        return EqResult(listOf(text("standard", COLOURS[k - 1].first)) + COLOURS[k - 1].second.map { text(it.first, it.second) }, "Old and new colours can meet in one building; always test before you touch")
    }

    private val TESTS = listOf(
        "before switching on (dead tests)" to listOf("1 look" to "right cable sizes, tight terminals, no damage, covers on", "2 earth continuity" to "every earth wire joined through, low ohms end to end", "3 ring or loop continuity" to "both ends of each conductor read alike", "4 insulation, 500 V DC" to "at least 1 MΩ between live wires and to earth (new work is usually above 100 MΩ)", "5 polarity" to "switches and fuses in the phase wire, never the neutral"),
        "after switching on (live tests)" to listOf("1 voltage" to "within ±6 to 10 % of nominal at the board", "2 phase sequence" to "motors turn the right way", "3 earth loop impedance" to "low enough for the breaker to trip at once", "4 RCD" to "trips within 300 ms at its rated current and 40 ms at 5 times", "5 load balance" to "phase currents close to each other"),
        "motor before first start" to listOf("1 insulation, 500 V" to "at least 1 MΩ winding to frame (wet motors: dry first)", "2 windings" to "the three resistances within a few % of each other", "3 free shaft" to "turns by hand, coupling and guard fitted", "4 overload relay" to "set to the nameplate current", "5 direction" to "a short bump with the load uncoupled"),
    )

    /** E48: test checklist (v = list 1-3). */
    fun testList(v: List<BigDecimal>): EqResult {
        val k = v[0].toInt()
        if (k < 1 || k > TESTS.size) return fail("List: " + TESTS.mapIndexed { i, c -> "${i + 1} ${c.first}" }.joinToString(", "))
        return EqResult(listOf(text("list", TESTS[k - 1].first)) + TESTS[k - 1].second.map { text(it.first, it.second) }, "A reminder of the usual order and limits; the local wiring regulations and a licensed electrician decide")
    }
}
