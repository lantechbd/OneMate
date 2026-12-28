package com.lantechbd.onemate.engine

import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Advanced Mechanical calculators, general part (catalog MC66 to MC88): motion, engines, lifting, plant, tables,
 * vehicles, servos, air, rotation, flow forces, wood, sheet patterns, viscosity, gauges, robot arms.
 * The table tools hold common typical values and say so; check the supplier's data for real work.
 */
object MechAdvGeneral {
    /** v0.1.448: names for the pick lists of the Materials and Symbols pages. */
    internal fun materialNames(): List<String> = MATS.map { it.name }
    internal fun symbolNames(): List<String> = SYM.map { it.first + "  " + it.second }

    private fun fail(n: String) = MA.fail(n)
    private fun r(l: String, d: Double) = MA.r(l, d)
    private fun text(l: String, v: String) = MA.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = MA.d(v, i)
    private const val G = MA.G

    /** MC66: motion (v = start speed m/s, acceleration m/s², time s, launch speed m/s, launch angle °). */
    fun motion(v: List<BigDecimal>): EqResult {
        val u = d(v, 0); val a = d(v, 1); val t = d(v, 2); val w = d(v, 3); val ang = d(v, 4)
        val rows = ArrayList<EqRow>()
        if (t > 0) { rows += r("final speed (m/s)", u + a * t); rows += r("distance (m)", u * t + a * t * t / 2); rows += r("average speed (m/s)", u + a * t / 2); if (a != 0.0 || u != 0.0) { rows += r("final speed (km/h)", (u + a * t) * 3.6) } }
        if (w > 0 && ang > 0 && ang < 90) {
            val th = ang * PI / 180
            rows += r("projectile: time of flight (s)", 2 * w * sin(th) / G); rows += r("projectile: range (m)", w * w * sin(2 * th) / G); rows += r("projectile: top height (m)", (w * sin(th)).pow(2) / (2 * G))
        }
        if (rows.isEmpty()) return fail("Give a time, or a launch speed and angle")
        return EqResult(rows, "Constant acceleration: v = u + at, s = ut + ½at². Projectile on level ground without drag. 0 skips a group")
    }

    /** MC67: engine (v = bore mm, stroke mm, cylinders, clearance volume cc per cylinder, rpm, torque N·m, 1 four-stroke or 2 two-stroke). */
    fun engine(v: List<BigDecimal>): EqResult {
        val b = d(v, 0); val s = d(v, 1); val n = d(v, 2); val cl = d(v, 3); val rpm = d(v, 4); val tq = d(v, 5); val st = d(v, 6).toInt()
        if (b <= 0 || s <= 0 || n < 1 || cl < 0 || rpm <= 0 || tq < 0 || st !in 1..2) return fail("Bore, stroke, cylinders and rpm above zero; 1 four-stroke or 2 two-stroke")
        val sw = PI * b * b / 4 * s / 1000
        val disp = sw * n
        val rows = arrayListOf(r("swept volume per cylinder (cc)", sw), r("engine displacement (cc)", disp), r("mean piston speed (m/s)", 2 * s * rpm / 60000))
        if (cl > 0) rows += r("compression ratio", (sw + cl) / cl)
        if (tq > 0) {
            val p = tq * 2 * PI * rpm / 60000
            rows += r("power at this rpm (kW)", p); rows += r("power (hp)", p * 1.34102); rows += r("power per litre (kW/L)", p / (disp / 1000)); rows += r("mean effective pressure BMEP (bar)", 2 * PI * tq * (if (st == 1) 2 else 1) / (disp * 1e-6) / 1e5)
        }
        return EqResult(rows, "Displacement = π/4 × bore² × stroke × cylinders. BMEP = 2π × torque × strokes-per-cycle-factor ÷ displacement (4-stroke: 4π T / V). 0 skips the clearance volume or the torque")
    }

    /** MC68: sling and wire rope (v = load kN, legs, sling angle from horizontal °, rope dia mm, rope grade MPa, rope factor, safety factor). */
    fun crane(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val n = d(v, 1); val a = d(v, 2); val dia = d(v, 3); val rm = d(v, 4); val kf = d(v, 5); val sf = d(v, 6)
        if (w <= 0 || n < 1 || a < 15 || a > 90 || dia <= 0 || rm <= 0 || kf <= 0 || sf < 1) return fail("Load, legs, rope above zero; angle from 15 to 90°; safety factor at least 1")
        val tension = w / (n * sin(a * PI / 180))
        val mbl = kf * dia * dia * rm / 1000
        return EqResult(listOf(r("tension in each leg (kN)", tension), r("load factor on a leg (× the share of the load)", 1 / sin(a * PI / 180)), r("breaking load of the rope (kN)", mbl), r("safe working load of the rope (kN)", mbl / sf), text("rope", if (mbl / sf >= tension) "enough" else "too weak for this sling"), r("rope diameter needed (mm)", sqrt(tension * sf * 1000 / (kf * rm)))), "Leg tension = W / (legs × sin(angle)); a flat sling angle multiplies the tension (keep at least 45°, never under 30°). Rope breaking load = K·d²·Rm/1000 with K about 0.356 for 6×36 IWRC. With 3 or 4 legs assume only 2 take the load on uneven rigging. Use certified gear and the maker's chart")
    }

    /** MC69: belt conveyor (v = capacity t/h, speed m/s, length m, lift m, friction factor, idler kg/m, belt kg/m, efficiency %). */
    fun conveyor(v: List<BigDecimal>): EqResult {
        val q = d(v, 0); val sp = d(v, 1); val l = d(v, 2); val h = d(v, 3); val f = d(v, 4); val qi = d(v, 5); val qb = d(v, 6); val eff = d(v, 7) / 100
        if (q <= 0 || sp <= 0 || l <= 0 || h < 0 || f <= 0 || qi < 0 || qb < 0 || eff <= 0 || eff > 1) return fail("Capacity, speed, length, friction and efficiency must be above zero")
        val qm = q / (3.6 * sp)
        val fr = f * l * G * (qi + 2 * qb + qm); val fh = qm * G * h
        val p = (fr + fh) * sp / 1000
        return EqResult(listOf(r("load on the belt (kg per m)", qm), r("friction force (N)", fr), r("lifting force (N)", fh), r("effective tension (N)", fr + fh), r("power at the drum (kW)", p), r("motor power (kW)", p / eff), r("motor, +15 % (kW)", p / eff * 1.15)), "Simple method: friction = f·L·g·(idler + 2 × belt + load mass per metre); lift = load per metre × g × H. f about 0.02 to 0.03. Check with the belt maker's tables for long or steep belts")
    }

    /** MC70: takt time and OEE (v = planned time min, downtime min, ideal cycle s, total count, good count, demand per shift). */
    fun oee(v: List<BigDecimal>): EqResult {
        val pt = d(v, 0); val dt = d(v, 1); val ic = d(v, 2); val tot = d(v, 3); val good = d(v, 4); val dem = d(v, 5)
        if (pt <= 0 || dt < 0 || dt >= pt || ic <= 0 || tot <= 0 || good < 0 || good > tot) return fail("Planned time, ideal cycle and count above zero; downtime less than planned time; good parts not above the total")
        val run = pt - dt
        val av = run / pt; val pf = ic * tot / 60 / run; val ql = good / tot
        val rows = arrayListOf(r("availability (%)", av * 100), r("performance (%)", pf * 100), r("quality (%)", ql * 100), r("OEE (%)", av * pf * ql * 100), r("fully productive time (min)", good * ic / 60))
        if (dem > 0) { rows += r("takt time (s)", pt * 60 / dem); rows += r("machines needed at this cycle", ic * dem / (pt * 60)) }
        return EqResult(rows, "OEE = availability × performance × quality. World-class is about 85 %. Takt time = available time ÷ demand; 0 demand skips it")
    }

    /** MC71: maintenance and reliability (v = running hours, failures, repair hours in all, mission hours, Weibull β, Weibull η hours). */
    fun maintenance(v: List<BigDecimal>): EqResult {
        val h = d(v, 0); val n = d(v, 1); val rep = d(v, 2); val t = d(v, 3); val be = d(v, 4); val eta = d(v, 5)
        if (h <= 0 || n < 1 || rep < 0 || t < 0 || be < 0 || eta < 0) return fail("Running hours above zero; at least 1 failure")
        val mtbf = h / n; val mttr = rep / n
        val rows = arrayListOf(r("MTBF (hours)", mtbf), r("MTTR (hours)", mttr), r("availability (%)", mtbf / (mtbf + mttr) * 100), r("failure rate (per 1000 hours)", 1000 / mtbf))
        if (t > 0) rows += r("reliability over the mission, constant rate (%)", exp(-t / mtbf) * 100)
        if (be > 0 && eta > 0 && t > 0) rows += r("reliability by Weibull (%)", exp(-(t / eta).pow(be)) * 100)
        if (be > 0 && eta > 0) rows += text("Weibull shape", if (be < 0.95) "falling failure rate (early failures)" else if (be <= 1.05) "constant failure rate (random)" else "rising failure rate (wear-out), plan replacement")
        return EqResult(rows, "MTBF = running time ÷ failures; availability = MTBF ÷ (MTBF + MTTR). Weibull β and η 0 skip that part")
    }

    private data class Mat(val name: String, val rho: Double, val e: Double, val sy: Double, val uts: Double, val al: Double, val k: Double)
    private val MATS = listOf(
        Mat("mild steel (A36, S235 type)", 7850.0, 200.0, 250.0, 400.0, 12.0, 50.0),
        Mat("medium carbon steel 1045 (hot rolled)", 7850.0, 205.0, 310.0, 565.0, 11.5, 50.0),
        Mat("alloy steel 4140 (annealed)", 7850.0, 205.0, 415.0, 655.0, 12.3, 42.0),
        Mat("stainless steel 304", 8000.0, 193.0, 215.0, 505.0, 17.2, 16.2),
        Mat("stainless steel 316", 8000.0, 193.0, 205.0, 515.0, 16.0, 16.3),
        Mat("grey cast iron (class 30)", 7200.0, 100.0, 0.0, 214.0, 10.5, 46.0),
        Mat("aluminium 6061-T6", 2700.0, 68.9, 276.0, 310.0, 23.6, 167.0),
        Mat("aluminium 7075-T6", 2810.0, 71.7, 503.0, 572.0, 23.6, 130.0),
        Mat("copper (annealed)", 8960.0, 117.0, 69.0, 220.0, 17.0, 390.0),
        Mat("brass (cartridge, annealed)", 8530.0, 110.0, 124.0, 300.0, 20.0, 120.0),
        Mat("phosphor bronze", 8860.0, 110.0, 130.0, 330.0, 17.8, 62.0),
        Mat("titanium Ti-6Al-4V", 4430.0, 114.0, 880.0, 950.0, 8.6, 6.7),
        Mat("magnesium AZ31B", 1770.0, 45.0, 200.0, 260.0, 26.0, 96.0),
        Mat("nylon 6/6 (dry)", 1140.0, 2.8, 80.0, 82.0, 80.0, 0.25),
    )

    /** MC72: typical material properties (v = material number 1 to 14). */
    fun materials(v: List<BigDecimal>): EqResult {
        val i = d(v, 0).toInt()
        if (i !in 1..MATS.size) return fail("Material number must be 1 to ${MATS.size}: " + MATS.mapIndexed { k, m -> "${k + 1} ${m.name}" }.joinToString(", "))
        val m = MATS[i - 1]
        val rows = arrayListOf(text("material", m.name), r("density (kg/m³)", m.rho), r("Young's modulus E (GPa)", m.e), r("yield strength (MPa)", m.sy), r("tensile strength (MPa)", m.uts), r("thermal expansion (µm/m·°C)", m.al), r("thermal conductivity (W/m·K)", m.k))
        if (m.sy == 0.0) rows[3] = text("yield strength (MPa)", "none (brittle)")
        return EqResult(rows, "Typical room-temperature values from common handbooks; real values change with the temper, the grade and the maker. Use the datasheet of the material you buy. " + MATS.mapIndexed { k, x -> "${k + 1} ${x.name}" }.joinToString(", "))
    }

    private val COARSE = mapOf(3 to 0.5, 4 to 0.7, 5 to 0.8, 6 to 1.0, 8 to 1.25, 10 to 1.5, 12 to 1.75, 14 to 2.0, 16 to 2.0, 20 to 2.5, 24 to 3.0, 30 to 3.5, 36 to 4.0)
    private val AF = mapOf(3 to 5.5, 4 to 7.0, 5 to 8.0, 6 to 10.0, 8 to 13.0, 10 to 16.0, 12 to 18.0, 14 to 21.0, 16 to 24.0, 20 to 30.0, 24 to 36.0, 30 to 46.0, 36 to 55.0)
    private val CLEAR = mapOf(3 to 3.4, 4 to 4.5, 5 to 5.5, 6 to 6.6, 8 to 9.0, 10 to 11.0, 12 to 13.5, 14 to 15.5, 16 to 17.5, 20 to 22.0, 24 to 26.0, 30 to 33.0, 36 to 39.0)
    private val PIPES = listOf(listOf(0.5, 21.3, 2.77, 3.73), listOf(0.75, 26.7, 2.87, 3.91), listOf(1.0, 33.4, 3.38, 4.55), listOf(1.25, 42.2, 3.56, 4.85), listOf(1.5, 48.3, 3.68, 5.08), listOf(2.0, 60.3, 3.91, 5.54), listOf(2.5, 73.0, 5.16, 7.01), listOf(3.0, 88.9, 5.49, 7.62), listOf(4.0, 114.3, 6.02, 8.56))

    /** MC73: bolt and pipe sizes (v = 1 metric bolt or 2 steel pipe, the size: bolt diameter in mm or nominal pipe size in inches). */
    fun sizes(v: List<BigDecimal>): EqResult {
        val k = d(v, 0).toInt(); val x = d(v, 1)
        if (k == 1) {
            val m = x.toInt()
            val p = COARSE[m] ?: return fail("Metric coarse bolt sizes: " + COARSE.keys.sorted().joinToString(", ") { "M$it" })
            val ds = m - 0.9382 * p
            return EqResult(listOf(r("coarse pitch (mm)", p), r("tap drill (mm)", m - p), r("stress area As (mm²)", PI / 4 * ds * ds), r("minor diameter (mm)", m - 1.2269 * p), r("nut and head across flats (mm)", AF[m]!!), r("clearance hole, medium (mm)", CLEAR[m]!!), r("proof load, grade 8.8 (kN)", PI / 4 * ds * ds * 580 / 1000), r("proof load, grade 10.9 (kN)", PI / 4 * ds * ds * 830 / 1000)), "ISO metric coarse thread. Spanner and hole sizes are the common ISO 4032 and ISO 273 values (some makers use 17 and 19 mm for M10 and M12); proof stress 580 and 830 MPa")
        }
        if (k == 2) {
            val row = PIPES.firstOrNull { abs(it[0] - x) < 1e-9 } ?: return fail("Pipe sizes (inch): " + PIPES.joinToString(", ") { MA.num(it[0]) })
            val od = row[1]
            return EqResult(listOf(r("outside diameter (mm)", od), r("wall, schedule 40 (mm)", row[2]), r("inside diameter, schedule 40 (mm)", od - 2 * row[2]), r("wall, schedule 80 (mm)", row[3]), r("inside diameter, schedule 80 (mm)", od - 2 * row[3]), r("weight, schedule 40 steel (kg/m)", 0.02466 * row[2] * (od - row[2]))), "Nominal pipe size in inches (ASME B36.10 sizes). Weight = 0.02466 × wall × (OD − wall) for steel")
        }
        return fail("Use 1 for a metric bolt or 2 for a steel pipe")
    }

    private val SHEET = mapOf(10 to 3.416, 11 to 3.038, 12 to 2.657, 14 to 1.897, 16 to 1.519, 18 to 1.214, 20 to 0.912, 22 to 0.759, 24 to 0.607, 26 to 0.455, 28 to 0.378)

    /** MC74: wire and sheet gauges (v = 1 AWG wire or 2 steel sheet gauge, the gauge number). */
    fun gauges(v: List<BigDecimal>): EqResult {
        val k = d(v, 0).toInt(); val n = d(v, 1)
        if (k == 1) {
            if (n < 0 || n > 40 || n != Math.floor(n)) return fail("AWG from 0 to 40")
            val dia = 0.127 * 92.0.pow((36 - n) / 39)
            val a = PI * dia * dia / 4
            return EqResult(listOf(r("diameter (mm)", dia), r("area (mm²)", a), r("copper resistance (ohm per km)", 17.24 / a), r("current at 3 A/mm² (A)", a * 3), r("weight of copper (kg/km)", a * 8.96)), "American Wire Gauge: diameter = 0.127 × 92^((36 − n)/39) mm. Resistance at 20 °C; safe current depends on the insulation and the bundle")
        }
        if (k == 2) {
            val t = SHEET[n.toInt()] ?: return fail("Steel sheet gauges: " + SHEET.keys.sorted().joinToString(", "))
            return EqResult(listOf(r("thickness (mm)", t), r("thickness (inch)", t / 25.4), r("steel weight (kg/m²)", t * 7.85), r("aluminium weight (kg/m²)", t * 2.7)), "Manufacturers' standard gauge for steel sheet. Other metals use other gauge tables; measure the sheet to be sure")
        }
        return fail("Use 1 for AWG wire or 2 for steel sheet gauge")
    }

    private val SYM = listOf(
        "Ø" to "diameter", "R" to "radius", "□" to "square", "SØ" to "spherical diameter", "⌴" to "counterbore", "⌵" to "countersink", "↧" to "depth", "t" to "thickness",
        "( )" to "reference dimension", "[ ]" to "basic dimension (a boxed size is exact)", "⏤" to "straightness", "▱" to "flatness", "○" to "circularity (roundness)", "⌭" to "cylindricity",
        "∥" to "parallelism", "⟂" to "perpendicularity", "∠" to "angularity", "⌖" to "position", "◎" to "concentricity or coaxiality", "⌯" to "symmetry",
        "↗" to "circular runout", "↗↗" to "total runout", "⌒" to "profile of a line", "⌓" to "profile of a surface", "Ⓜ" to "maximum material condition (MMC)", "Ⓛ" to "least material condition (LMC)",
        "Ⓟ" to "projected tolerance zone", "Ⓕ" to "free state", "M" to "metric thread (M10 × 1.5)", "√" to "machined surface (finish symbol)",
    )

    /** MC75: drawing symbols (v = the symbol number 1 to 30; 0 lists them all). */
    fun symbols(v: List<BigDecimal>): EqResult {
        val i = d(v, 0).toInt()
        if (i == 0) return EqResult(SYM.mapIndexed { k, s -> text("${k + 1}  ${s.first}", s.second) }, "All the symbols; pick one to see just that one")
        if (i !in 1..SYM.size) return fail("Symbol number must be 0 to ${SYM.size}")
        return EqResult(listOf(text(SYM[i - 1].first, SYM[i - 1].second)), "Common drawing and tolerance symbols, in the ISO and ASME style")
    }

    private val QUIZ = listOf(
        "Stress = ?" to "Force ÷ area (N/mm² = MPa)", "Strain = ?" to "Change in length ÷ original length (no unit)", "Hooke's law" to "Stress = E × strain, inside the elastic range",
        "Max bending stress of a beam" to "σ = M·y/I = M/Z", "Torque of a shaft in terms of power" to "T (N·m) = 9549 × kW ÷ rpm", "Euler load of a pinned column" to "π²·E·I ÷ L²",
        "Factor of safety" to "Failure load ÷ working load", "Bernoulli equation" to "p + ½ρv² + ρgh = constant along a streamline", "Reynolds number" to "ρ·v·D ÷ μ; laminar below about 2300",
        "Efficiency of an Otto cycle" to "1 − 1/r^(γ−1)", "COP of a refrigerator" to "Cooling effect ÷ work input", "Conduction through a wall" to "Q = k·A·ΔT ÷ L",
        "Module of a gear" to "Pitch diameter ÷ teeth", "Gear ratio" to "Driven teeth ÷ driver teeth", "Hydraulic force" to "Pressure × area", "Specific speed idea of a pump" to "Flow and head set the pump type; higher means a more axial pump",
        "Heat input in welding" to "V × I × 60 ÷ (1000 × travel speed) × efficiency kJ/mm", "Cutting speed" to "π·D·n ÷ 1000 m/min", "Feed rate of a mill" to "rpm × flutes × feed per tooth", "Taper per mm" to "(D − d) ÷ length",
    )

    /** MC76: revision cards (v = card number 1 to 20, 1 question or 2 question and answer). */
    fun quiz(v: List<BigDecimal>): EqResult {
        val i = d(v, 0).toInt(); val show = d(v, 1).toInt()
        if (i !in 1..QUIZ.size) return fail("Card number must be 1 to ${QUIZ.size}")
        val c = QUIZ[i - 1]
        return EqResult(if (show == 2) listOf(text("question", c.first), text("answer", c.second)) else listOf(text("question", c.first)), "Revision cards of basic mechanical formulas. Show the question only, or the answer too")
    }

    /** MC77: braking, tyre size and fuel (v = speed km/h, road friction µ, reaction time s, width mm, aspect %, rim inch, distance km, fuel litres, price per litre). */
    fun vehicle(v: List<BigDecimal>): EqResult {
        val sp = d(v, 0); val mu = d(v, 1); val tr = d(v, 2); val w = d(v, 3); val asp = d(v, 4); val rim = d(v, 5); val km = d(v, 6); val fu = d(v, 7); val pr = d(v, 8)
        val rows = ArrayList<EqRow>()
        if (sp > 0 && mu > 0) {
            val u = sp / 3.6; val rd = u * tr; val bd = u * u / (2 * mu * G)
            rows += r("reaction distance (m)", rd); rows += r("braking distance (m)", bd); rows += r("stopping distance (m)", rd + bd); rows += r("deceleration (m/s²)", mu * G)
        }
        if (w > 0 && asp > 0 && rim > 0) {
            val dia = rim * 25.4 + 2 * w * asp / 100
            rows += r("tyre overall diameter (mm)", dia); rows += r("sidewall height (mm)", w * asp / 100); rows += r("revolutions per km", 1e6 / (PI * dia)); rows += r("speedo shows for a true 100 km/h (made for 205/55 R16)", 100.0 * (16 * 25.4 + 2 * 205 * 0.55) / dia)
        }
        if (km > 0 && fu > 0) { rows += r("fuel use (L per 100 km)", fu / km * 100); rows += r("economy (km per L)", km / fu); if (pr > 0) rows += r("cost per km", fu * pr / km) }
        if (rows.isEmpty()) return fail("Give speed and friction, or the tyre size, or distance and fuel")
        return EqResult(rows, "Stopping distance on a flat road with no skid control: v·t + v²/(2µg); µ about 0.7 dry, 0.4 wet, 0.1 ice. The speedo line is for a car that came with 205/55 R16; a bigger tyre makes it read low. 0 skips a group")
    }

    /** MC78: servo sizing (v = load inertia kg·cm², motor inertia kg·cm², speed rpm, accel time s, constant time s, decel time s, dwell s, load torque N·m, gear ratio). */
    fun servo(v: List<BigDecimal>): EqResult {
        val jl = d(v, 0); val jm = d(v, 1); val n = d(v, 2); val ta = d(v, 3); val tc = d(v, 4); val td = d(v, 5); val tdw = d(v, 6); val tl = d(v, 7); val g = d(v, 8)
        if (jl < 0 || jm <= 0 || n <= 0 || ta <= 0 || tc < 0 || td <= 0 || tdw < 0 || tl < 0 || g < 1) return fail("Motor inertia, speed and the times above zero; gear ratio at least 1")
        val jr = jl / (g * g)
        val jt = (jr + jm) * 1e-4
        val w = 2 * PI * n * g / 60
        val al = w / ta; val ad = w / td
        val tload = tl / g
        val tp = jt * al + tload; val tdec = jt * ad - tload
        val tcn = tload
        val total = ta + tc + td + tdw
        val rms = sqrt((tp * tp * ta + tcn * tcn * tc + tdec * tdec * td) / total)
        return EqResult(listOf(r("inertia ratio (load / motor)", jr / jm), text("inertia match", if (jr / jm <= 5) "good (up to 5, ideally under 3)" else "high, choose a bigger motor or a gearbox"), r("peak torque at the motor (N·m)", tp), r("deceleration torque (N·m)", tdec), r("RMS torque (N·m)", rms), r("motor speed at the top (rpm)", n * g), r("peak power (kW)", tp * w / 1000)), "Rotary servo with the load behind a gearbox of ratio g (load inertia and torque reflected as 1/g² and 1/g). The motor must have a rated torque above the RMS and a peak above the peak torque, and a top speed above the motor speed. Check the maker's curve")
    }

    /** MC79: pneumatic cylinder air use and line size (v = bore mm, rod mm, stroke mm, cycles per min, gauge pressure bar, stroke time s, air line speed m/s). */
    fun pneumatic(v: List<BigDecimal>): EqResult {
        val b = d(v, 0); val rod = d(v, 1); val s = d(v, 2); val cy = d(v, 3); val p = d(v, 4); val ts = d(v, 5); val vl = d(v, 6)
        if (b <= 0 || rod < 0 || rod >= b || s <= 0 || cy <= 0 || p <= 0 || ts <= 0 || vl <= 0) return fail("Bore, stroke, cycles, pressure, stroke time and line speed above zero; rod smaller than the bore")
        val ab = PI * b * b / 4; val ar = ab - PI * rod * rod / 4
        val ratio = (p + 1.01325) / 1.01325
        val perCycle = (ab + ar) * s * ratio / 1e6
        val peakFree = ab * s / ts / 1e6 * ratio * 60
        val actual = peakFree / ratio / 60
        return EqResult(listOf(r("push force (N)", p * 0.1 * ab), r("pull force (N)", p * 0.1 * ar), r("free air per cycle (L)", perCycle), r("free air use (L/min)", perCycle * cy), r("peak free-air flow while moving (L/min)", peakFree), r("air line bore for that flow (mm)", sqrt(4 * actual / 1000 / (PI * vl)) * 1000), r("piston speed (mm/s)", s / ts)), "Free-air use = (bore side + rod side volume) × stroke × pressure ratio. Forces are theoretical (take 70 to 85 % for friction). Line size from the flow at working pressure and the line speed you pick (10 to 20 m/s)")
    }

    /** MC80: mass moment of inertia (v = shape 1 to 7, mass kg, size A mm, size B mm, offset of the axis mm, rpm). */
    fun inertia(v: List<BigDecimal>): EqResult {
        val s = d(v, 0).toInt(); val m = d(v, 1); val a = d(v, 2) / 1000; val b = d(v, 3) / 1000; val off = d(v, 4) / 1000; val rpm = d(v, 5)
        if (m <= 0 || a <= 0 || off < 0 || rpm < 0) return fail("Mass and size A above zero")
        val ic = when (s) {
            1 -> m * a * a / 8
            2 -> { if (b <= 0 || b >= a) return fail("Hollow cylinder: outer diameter A above inner B"); m * (a * a + b * b) / 8 }
            3 -> m * a * a / 10
            4 -> m * a * a / 12
            5 -> m * a * a / 3
            6 -> { if (b <= 0) return fail("Plate: side B above zero"); m * (a * a + b * b) / 12 }
            7 -> { if (b <= 0) return fail("Cuboid: side B above zero"); m * (a * a + b * b) / 12 }
            else -> return fail("Shape must be 1 to 7")
        }
        val total = ic + m * off * off
        val rows = arrayListOf(r("inertia about the centre line (kg·m²)", ic), r("inertia about the offset axis (kg·m²)", total), r("in kg·cm²", total * 1e4), r("radius of gyration (mm)", sqrt(total / m) * 1000))
        if (rpm > 0) rows += r("kinetic energy at the rpm (J)", total * (2 * PI * rpm / 60).pow(2) / 2)
        return EqResult(rows, "Shape 1 solid cylinder or disc (A = diameter), 2 hollow cylinder (A outer, B inner diameter), 3 sphere (A diameter), 4 rod about its middle (A length), 5 rod about its end (A length), 6 rectangular plate about its centre (A, B sides), 7 cuboid about its centre axis (A, B sides). Parallel axis: I + m·d²")
    }

    /** MC81: drag, lift and terminal speed (v = speed m/s, air density kg/m³, Cd, Cl, area m², mass kg). */
    fun dragLift(v: List<BigDecimal>): EqResult {
        val u = d(v, 0); val rho = d(v, 1); val cd = d(v, 2); val cl = d(v, 3); val a = d(v, 4); val m = d(v, 5)
        if (u < 0 || rho <= 0 || cd <= 0 || cl < 0 || a <= 0 || m < 0) return fail("Density, Cd and area must be above zero")
        val q = rho * u * u / 2
        val rows = arrayListOf(r("dynamic pressure (Pa)", q), r("drag force (N)", q * cd * a), r("lift force (N)", q * cl * a), r("power to overcome drag (kW)", q * cd * a * u / 1000))
        if (m > 0) rows += r("terminal speed in free fall (m/s)", sqrt(2 * m * G / (rho * cd * a)))
        if (cd > 0 && cl > 0) rows += r("lift to drag ratio", cl / cd)
        return EqResult(rows, "F = ½·ρ·v²·C·A. Typical Cd: car 0.30, cyclist 0.9, sphere 0.47, flat plate 1.28. Air density 1.2 kg/m³ at sea level. Mass 0 skips the terminal speed")
    }

    /** MC82: wind and water turbine (v = rotor diameter m, wind m/s, Cp, air density, flow m³/s, head m, efficiency %, rotor rpm). */
    fun turbine(v: List<BigDecimal>): EqResult {
        val dia = d(v, 0); val w = d(v, 1); val cp = d(v, 2); val rho = d(v, 3); val q = d(v, 4); val h = d(v, 5); val eff = d(v, 6) / 100; val rpm = d(v, 7)
        val rows = ArrayList<EqRow>()
        if (dia > 0 && w > 0 && rho > 0) {
            val a = PI * dia * dia / 4; val pw = rho * a * w.pow(3) / 2
            rows += r("swept area (m²)", a); rows += r("wind power in the air (kW)", pw / 1000); rows += r("Betz limit, 59.3 % (kW)", pw * 0.593 / 1000)
            if (cp > 0 && cp <= 0.593) rows += r("output at Cp (kW)", pw * cp / 1000) else if (cp > 0.593) rows += text("Cp", "above the Betz limit 0.593, not possible")
            if (rpm > 0) rows += r("tip speed ratio", PI * dia * rpm / 60 / w)
        }
        if (q > 0 && h > 0 && eff > 0 && eff <= 1) rows += r("water turbine output (kW)", 1000 * G * q * h * eff / 1000)
        if (rows.isEmpty()) return fail("Give the rotor size and wind speed, or the water flow and head")
        return EqResult(rows, "Wind: P = ½·ρ·A·v³ × Cp (small turbines 0.25 to 0.4). Water: P = ρ·g·Q·H × efficiency. Tip speed ratio 5 to 8 for a three-blade rotor. 0 skips a group")
    }

    /** MC83: board feet (v = thickness inch, width inch, length ft, pieces, price per board foot). */
    fun boardFeet(v: List<BigDecimal>): EqResult {
        val t = d(v, 0); val w = d(v, 1); val l = d(v, 2); val n = d(v, 3); val pr = d(v, 4)
        if (t <= 0 || w <= 0 || l <= 0 || n < 1 || pr < 0) return fail("Thickness, width, length above zero; at least 1 piece")
        val bf = t * w * l / 12
        return EqResult(listOf(r("board feet per piece", bf), r("board feet in all", bf * n), r("volume (m³)", bf * n * 0.00235974), r("volume (cubic feet)", bf * n / 12), r("cost", bf * n * pr), r("cost per piece", bf * pr)), "1 board foot = 1 ft × 1 ft × 1 inch = 144 cubic inches (about 0.00236 m³). Size in inches and feet before planing")
    }

    /** MC84: cut list by first-fit decreasing (v = stock length mm, saw kerf mm, then five pairs of part length mm and count). */
    fun cutList(v: List<BigDecimal>): EqResult {
        val stock = d(v, 0); val kerf = d(v, 1)
        if (stock <= 0 || kerf < 0) return fail("Stock length above zero")
        val parts = ArrayList<Double>()
        for (i in 0 until 5) { val l = d(v, 2 + 2 * i); val n = d(v, 3 + 2 * i).toInt(); if (l > stock) return fail("A part is longer than the stock"); if (l > 0) repeat(n.coerceIn(0, 500)) { parts += l } }
        if (parts.isEmpty()) return fail("Give at least one part length and its count")
        parts.sortDescending()
        val bins = ArrayList<ArrayList<Double>>()
        val used = ArrayList<Double>()
        for (p in parts) {
            var placed = false
            for (i in bins.indices) { if (used[i] + p + (if (bins[i].isEmpty()) 0.0 else kerf) <= stock + 1e-9) { used[i] += p + (if (bins[i].isEmpty()) 0.0 else kerf); bins[i] += p; placed = true; break } }
            if (!placed) { bins += arrayListOf(p); used += p }
        }
        val rows = arrayListOf<EqRow>()
        rows += r("stock pieces needed", bins.size.toDouble())
        rows += r("waste (%)", (bins.size * stock - parts.sum()) / (bins.size * stock) * 100)
        rows += r("total length of parts (mm)", parts.sum())
        for ((i, b) in bins.withIndex()) rows += text("piece ${i + 1}", b.joinToString(" + ") { MA.num(it) } + "   (left " + MA.num(stock - used[i]) + ")")
        return EqResult(rows, "First-fit decreasing: a fast and good plan, not always the very best. The kerf is taken for each cut between parts on a piece")
    }

    /** MC85: cone frustum flat pattern (v = large D mm, small D mm, height mm, sheet thickness mm). */
    fun conePattern(v: List<BigDecimal>): EqResult {
        val big = d(v, 0); val small = d(v, 1); val h = d(v, 2); val t = d(v, 3)
        if (big <= 0 || small < 0 || small >= big || h <= 0 || t < 0) return fail("Large diameter above the small; height above zero")
        val slant = sqrt(h * h + ((big - small) / 2).pow(2))
        val rb = big / 2 * slant / ((big - small) / 2)
        val rs = rb - slant
        val ang = 180 * big / rb
        val chord = 2 * rb * sin(ang * PI / 360)
        return EqResult(listOf(r("slant height (mm)", slant), r("outer arc radius (mm)", rb), r("inner arc radius (mm)", rs), r("sector angle (degrees)", ang), r("outer arc length (mm)", PI * big), r("inner arc length (mm)", PI * small), r("chord of the outer arc (mm)", chord), r("sheet size needed, width (mm)", if (ang >= 180) 2 * rb else chord), r("sheet size needed, height (mm)", if (ang >= 180) rb else rb - (rb * cos(ang * PI / 360)).coerceAtMost(rb))), "Draw an arc of the outer radius and one of the inner radius from the same centre and cut the sector of the given angle. Use the mean diameters for thick sheet and add the seam overlap")
    }

    private val ISO_VG = listOf(2, 3, 5, 7, 10, 15, 22, 32, 46, 68, 100, 150, 220, 320, 460, 680, 1000, 1500)

    /** MC86: viscosity (v = dynamic mPa·s, density kg/m³, kinematic cSt at 40 °C; 0 skips). */
    fun viscosity(v: List<BigDecimal>): EqResult {
        val mu = d(v, 0); val rho = d(v, 1); val kin0 = d(v, 2)
        val nu = if (kin0 > 0) kin0 else if (mu > 0 && rho > 0) mu / rho * 1000 else return fail("Give a kinematic viscosity, or the dynamic viscosity and the density")
        val rows = arrayListOf(r("kinematic viscosity (cSt = mm²/s)", nu))
        if (rho > 0) rows += r("dynamic viscosity (mPa·s = cP)", nu * rho / 1000)
        val sus = if (nu >= 70) nu * 4.6347 else { // Solve nu = 0.226 S - 195 / S for S
            (nu + sqrt(nu * nu + 4 * 0.226 * 195)) / (2 * 0.226)
        }
        rows += r("Saybolt universal seconds, about (SUS)", sus)
        rows += r("in pascal seconds (Pa·s)", nu * (if (rho > 0) rho else 1000.0) / 1e6)
        val vg = ISO_VG.minByOrNull { abs(it - nu) }!!
        rows += text("nearest ISO VG grade (if this is at 40 °C)", "ISO VG $vg")
        return EqResult(rows, "ν = μ ÷ ρ. 1 cSt = 1 mm²/s. SUS from the ASTM conversion curve (about). The ISO grade is the oil's viscosity at 40 °C; a wrong temperature gives a wrong grade")
    }

    /** MC87: reading a vernier or a micrometer (v = 1 vernier or 2 micrometer, main scale mm, coinciding line, least count mm, zero error mm). */
    fun reading(v: List<BigDecimal>): EqResult {
        val k = d(v, 0).toInt(); val ms = d(v, 1); val line = d(v, 2); val lc = d(v, 3); val z = d(v, 4)
        if (k !in 1..2 || ms < 0 || line < 0 || lc <= 0) return fail("Use 1 vernier or 2 micrometer; the readings must not be negative; least count above zero")
        val raw = ms + line * lc
        return EqResult(listOf(r("reading (mm)", raw), r("corrected for zero error (mm)", raw - z), r("reading (inch)", (raw - z) / 25.4), text("how", if (k == 1) "main scale to the left of the zero of the vernier + coinciding line × least count" else "sleeve reading (to the last half-millimetre line) + thimble line × 0.01")), "Least count: vernier 0.02 or 0.05 mm, micrometer 0.01 mm. Zero error is positive when the closed jaws read above zero, negative below. This is a reading checker, not a random exercise")
    }

    /** MC88: two-link robot arm (v = L1 mm, L2 mm, angle 1 °, angle 2 °, target x mm, target y mm, payload kg). */
    fun robotArm(v: List<BigDecimal>): EqResult {
        val l1 = d(v, 0); val l2 = d(v, 1); val a1 = d(v, 2) * PI / 180; val a2 = d(v, 3) * PI / 180; val tx = d(v, 4); val ty = d(v, 5); val m = d(v, 6)
        if (l1 <= 0 || l2 <= 0 || m < 0) return fail("Link lengths above zero")
        val rows = ArrayList<EqRow>()
        val x = l1 * cos(a1) + l2 * cos(a1 + a2); val y = l1 * sin(a1) + l2 * sin(a1 + a2)
        rows += r("forward: x of the tip (mm)", x); rows += r("forward: y of the tip (mm)", y)
        rows += r("outer reach (mm)", l1 + l2); rows += r("inner reach (mm)", abs(l1 - l2))
        if (tx != 0.0 || ty != 0.0) {
            val dd = tx * tx + ty * ty
            val c2 = (dd - l1 * l1 - l2 * l2) / (2 * l1 * l2)
            if (c2 > 1 || c2 < -1) rows += text("inverse", "the point is out of reach")
            else {
                for ((nm, sg) in listOf("elbow down" to 1.0, "elbow up" to -1.0)) {
                    val s2 = sg * sqrt(1 - c2 * c2)
                    val q2 = atan2(s2, c2)
                    val q1 = atan2(ty, tx) - atan2(l2 * s2, l1 + l2 * c2)
                    rows += r("$nm: angle 1 (degrees)", q1 * 180 / PI); rows += r("$nm: angle 2 (degrees)", q2 * 180 / PI)
                }
            }
        }
        if (m > 0) {
            val t2 = m * G * l2 * cos(a1 + a2) / 1000; val t1 = m * G * (l1 * cos(a1) + l2 * cos(a1 + a2)) / 1000
            rows += r("holding torque, joint 2 for the payload (N·m)", abs(t2)); rows += r("holding torque, joint 1 for the payload (N·m)", abs(t1))
        }
        return EqResult(rows, "Planar arm with angles measured from the x axis (angle 2 relative to link 1). The target x, y of 0 skips the inverse solution. Torques are for the payload only; add the weight of the links and a margin for acceleration")
    }
}
