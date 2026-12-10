package com.lantechbd.onemate.engine

import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Advanced Mechanical calculators, workshop part (catalog MC36 to MC49): machining, sheet metal, welding, casting,
 * printing. Typical shop formulas; the speeds, forces and costs depend on the tool, the material and the machine.
 */
object MechAdvShop {
    private fun fail(n: String) = MA.fail(n)
    private fun r(l: String, d: Double) = MA.r(l, d)
    private fun text(l: String, v: String) = MA.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = MA.d(v, i)

    /** MC36: radial chip thinning (v = cutter D mm, radial cut ae mm, chip per tooth mm, flutes, rpm). */
    fun chipThinning(v: List<BigDecimal>): EqResult {
        val dia = d(v, 0); val ae = d(v, 1); val fz = d(v, 2); val z = d(v, 3); val n = d(v, 4)
        if (dia <= 0 || ae <= 0 || ae > dia || fz <= 0 || z < 1 || n <= 0) return fail("Diameter, radial cut, chip load, flutes and rpm must be above zero; the cut up to the diameter")
        val rows = ArrayList<EqRow>()
        val ang = acos(1 - 2 * ae / dia)
        rows += r("engagement angle (degrees)", ang * 180 / PI)
        if (ae >= dia / 2) {
            rows += r("chip thinning factor", 1.0); rows += text("note", "At half the diameter or more the chip is not thinned")
            rows += r("feed rate (mm/min)", fz * z * n)
        } else {
            val f = 1 / sin(ang)
            rows += r("chip thinning factor", f); rows += r("feed per tooth to use (mm)", fz * f); rows += r("feed rate to use (mm/min)", fz * f * z * n); rows += r("feed rate without the factor (mm/min)", fz * z * n)
        }
        return EqResult(rows, "With a light radial cut the real chip is thinner than the feed per tooth, so the feed can be raised by the factor 1 / sin(engagement angle). Keep to the maker's limit for the tool")
    }

    /** MC37: spindle power and tool deflection in milling (v = depth ap mm, width ae mm, feed mm/min, kc N/mm², efficiency %, tool D mm, rpm, stick-out mm, tool E GPa). */
    fun spindle(v: List<BigDecimal>): EqResult {
        val ap = d(v, 0); val ae = d(v, 1); val f = d(v, 2); val kc = d(v, 3); val eff = d(v, 4) / 100; val dia = d(v, 5); val n = d(v, 6); val l = d(v, 7); val e = d(v, 8)
        if (ap <= 0 || ae <= 0 || f <= 0 || kc <= 0 || eff <= 0 || eff > 1 || dia <= 0 || n <= 0 || l <= 0 || e <= 0) return fail("All values must be above zero; efficiency up to 100")
        val mrr = ap * ae * f
        val pc = mrr * kc / 60e6
        val vc = PI * dia * n / 60000
        val ft = pc * 1000 / vc
        val inertia = PI * dia.pow(4) / 64
        val defl = ft * l.pow(3) / (3 * e * 1000.0 * inertia)
        return EqResult(listOf(r("material removal rate (cm³/min)", mrr / 1000), r("cutting power (kW)", pc), r("motor power needed (kW)", pc / eff), r("cutting speed (m/min)", vc * 60), r("tangential force (N)", ft), r("torque at the spindle (N·m)", pc * 1000 * 60 / (2 * PI * n)), r("tool tip deflection (mm)", defl)), "Power = removal rate × specific cutting force kc. The force acts on a plain round cantilever of the tool diameter, so it is a rough guide; short stick-out helps most (deflection grows with the cube of the length)")
    }

    /** MC38: turning time and cost (v = L mm, D mm, feed mm/rev, cutting speed m/min, machine rate per hour, tool cost, tool life min, setup min). */
    fun machiningCost(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val dia = d(v, 1); val fd = d(v, 2); val vc = d(v, 3); val rate = d(v, 4); val tool = d(v, 5); val life = d(v, 6); val setup = d(v, 7)
        if (l <= 0 || dia <= 0 || fd <= 0 || vc <= 0 || rate < 0 || tool < 0 || life <= 0 || setup < 0) return fail("L, D, feed, speed and tool life must be above zero")
        val n = 1000 * vc / (PI * dia); val t = l / (fd * n)
        val machine = rate / 60 * t; val toolShare = tool * t / life
        return EqResult(listOf(r("spindle speed (rpm)", n), r("cutting time per part (min)", t), r("machine cost per part", machine), r("tool cost per part", toolShare), r("cost per part (without setup)", machine + toolShare), r("setup cost per batch", rate / 60 * setup), r("parts per tool edge", life / t)), "Plain turning pass: time = length / (feed × rpm). Add the loading, measuring and tool-change time to the machine rate or the setup")
    }

    /** MC39: thread milling (v = major D mm, pitch mm, tool D mm, feed at the tool edge mm/min, inside 1 or outside 2, thread length mm). */
    fun threadMilling(v: List<BigDecimal>): EqResult {
        val dm = d(v, 0); val p = d(v, 1); val tool = d(v, 2); val f = d(v, 3); val kind = d(v, 4).toInt(); val len = d(v, 5)
        if (dm <= 0 || p <= 0 || tool <= 0 || f <= 0 || len <= 0 || kind !in 1..2) return fail("Sizes and feed above zero; 1 inside or 2 outside thread")
        val pitchDia = dm - 0.6495 * p
        val path = if (kind == 1) pitchDia - tool else pitchDia + tool
        if (path <= 0) return fail("The tool is too big for this thread")
        val centre = f * path / (if (kind == 1) pitchDia else pitchDia)
        val turns = len / p + 1
        val time = turns * PI * path / centre
        return EqResult(listOf(r("pitch diameter (mm)", pitchDia), r("tool centre path diameter (mm)", path), r("feed for the programmed centre path (mm/min)", centre), r("turns of the helix", turns), r("cutting time (s)", time * 60), r("height gained each turn (mm)", p)), "Helical interpolation with a single-point thread mill. Programmed feed on the centre line = edge feed × centre path ÷ pitch diameter. Add the lead-in arc and the extra turn for safety")
    }

    private val G = mapOf(
        0 to "Rapid move to a point (no cutting)", 1 to "Straight cutting move at the feed rate", 2 to "Arc clockwise", 3 to "Arc anticlockwise", 4 to "Dwell (pause) for a time",
        17 to "Work in the XY plane", 18 to "Work in the XZ plane", 19 to "Work in the YZ plane", 20 to "Inch units", 21 to "Millimetre units", 28 to "Return to the home (reference) point",
        40 to "Cancel cutter radius compensation", 41 to "Cutter compensation to the left", 42 to "Cutter compensation to the right", 43 to "Tool length offset on", 49 to "Cancel tool length offset",
        54 to "Work offset 1", 55 to "Work offset 2", 56 to "Work offset 3", 57 to "Work offset 4", 58 to "Work offset 5", 59 to "Work offset 6", 80 to "Cancel the canned cycle",
        81 to "Drilling cycle", 82 to "Drilling with a dwell at the bottom", 83 to "Deep-hole peck drilling cycle", 84 to "Tapping cycle", 90 to "Absolute positions", 91 to "Incremental positions",
        94 to "Feed per minute", 95 to "Feed per revolution", 96 to "Constant surface speed (lathe)", 97 to "Constant spindle rpm",
    )
    private val M = mapOf(
        0 to "Program stop", 1 to "Optional stop", 2 to "End of program", 3 to "Spindle clockwise", 4 to "Spindle anticlockwise", 5 to "Spindle stop", 6 to "Tool change",
        7 to "Mist coolant on", 8 to "Flood coolant on", 9 to "Coolant off", 30 to "End of program and rewind", 98 to "Call a subprogram", 99 to "Return from a subprogram",
    )

    /** MC40: common G and M codes (v = 1 G or 2 M, the code number). */
    fun codes(v: List<BigDecimal>): EqResult {
        val k = d(v, 0).toInt(); val n = d(v, 1).toInt()
        val t = (if (k == 1) G[n] else if (k == 2) M[n] else return fail("Use 1 for a G code or 2 for an M code")) ?: return fail((if (k == 1) "G" else "M") + n + " is not in the list of common codes")
        val others = if (k == 1) G.keys.sorted().joinToString(" ") { "G$it" } else M.keys.sorted().joinToString(" ") { "M$it" }
        return EqResult(listOf(text((if (k == 1) "G" else "M") + n, t)), "Common codes of a Fanuc-style control. Controls differ, so read your machine's manual. Listed: $others")
    }

    /** MC41: sine bar and taper (v = bar length mm, angle °, large D mm, small D mm, taper length mm). */
    fun sineTaper(v: List<BigDecimal>): EqResult {
        val bar = d(v, 0); val a = d(v, 1); val big = d(v, 2); val small = d(v, 3); val len = d(v, 4)
        val rows = ArrayList<EqRow>()
        if (bar > 0 && a > 0 && a < 90) rows += r("gauge block stack for the angle (mm)", bar * sin(a * PI / 180))
        if (big > small && small >= 0 && len > 0) {
            val half = Math.atan((big - small) / 2 / len)
            rows += r("taper (per mm of length)", (big - small) / len); rows += r("taper ratio 1 :", len / (big - small)); rows += r("half angle (degrees)", half * 180 / PI); rows += r("included angle (degrees)", 2 * half * 180 / PI)
            if (bar > 0) rows += r("gauge block stack for the half angle (mm)", bar * sin(half))
        }
        if (rows.isEmpty()) return fail("Give the bar length and an angle, or the two diameters and the length")
        return EqResult(rows, "Stack height = bar length × sin(angle). A taper is set by the half angle on a sine bar; 0 skips a group")
    }

    private val RA_GRADE = listOf(0.025 to "N1", 0.05 to "N2", 0.1 to "N3", 0.2 to "N4", 0.4 to "N5", 0.8 to "N6", 1.6 to "N7", 3.2 to "N8", 6.3 to "N9", 12.5 to "N10", 25.0 to "N11", 50.0 to "N12")

    /** MC42: turned surface finish and hardness (v = feed mm/rev, nose radius mm, Ra µm, Brinell HB). */
    fun finish(v: List<BigDecimal>): EqResult {
        val f = d(v, 0); val rn = d(v, 1); val ra = d(v, 2); val hb = d(v, 3)
        val rows = ArrayList<EqRow>()
        if (f > 0 && rn > 0) { rows += r("theoretical Ra (µm)", f * f / (32 * rn) * 1000); rows += r("theoretical Rt, peak to valley (µm)", f * f / (8 * rn) * 1000); rows += r("feed for a wanted Ra of 1.6 µm (mm/rev)", sqrt(1.6e-3 * 32 * rn)) }
        if (ra > 0) rows += text("ISO roughness grade for the Ra", RA_GRADE.minByOrNull { abs(it.first - ra) }!!.second + " (Ra " + MA.num(RA_GRADE.minByOrNull { abs(it.first - ra) }!!.first) + " µm)")
        if (hb > 0) { rows += r("tensile strength, steel (MPa)", 3.45 * hb); rows += r("Vickers HV, about", if (hb < 350) hb * 1.05 else hb * 1.08) }
        if (rows.isEmpty()) return fail("Give feed and nose radius, or Ra, or a Brinell number")
        return EqResult(rows, "Ra ≈ f² / (32·r) is the best a sharp tool can leave; real finish is rougher. Strength from hardness is the steel rule 3.45 × HB. 0 skips a group")
    }

    /** MC43: true position with the bonus tolerance (v = x error, y error, tolerance, MMC size, actual size, 1 hole or 2 shaft). */
    fun position(v: List<BigDecimal>): EqResult {
        val x = d(v, 0); val y = d(v, 1); val tol = d(v, 2); val mmc = d(v, 3); val act = d(v, 4); val kind = d(v, 5).toInt()
        if (tol <= 0 || mmc <= 0 || act <= 0 || kind !in 1..2) return fail("Tolerance and sizes above zero; 1 hole or 2 shaft")
        val bonus = if (kind == 1) maxOf(0.0, mmc.let { act - it }) else maxOf(0.0, mmc - act)
        val pos = 2 * sqrt(x * x + y * y)
        return EqResult(listOf(r("position error, diameter zone (mm)", pos), r("bonus tolerance (mm)", bonus), r("allowed with the bonus (mm)", tol + bonus), text("result", if (pos <= tol + bonus + 1e-12) "in tolerance" else "out of tolerance"), r("share of the allowed zone used (%)", pos / (tol + bonus) * 100)), "Position at MMC: the zone grows by the departure of the feature from its maximum material size (hole: actual minus MMC, shaft: MMC minus actual). Error = 2 × the distance from the true position")
    }

    /** MC44: sheet metal bend (v = thickness mm, inner radius mm, angle °, K factor, leg A outside mm, leg B outside mm, tensile MPa, die opening mm, bend length mm). */
    fun sheetMetal(v: List<BigDecimal>): EqResult {
        val t = d(v, 0); val ri = d(v, 1); val a = d(v, 2); val k = d(v, 3); val la = d(v, 4); val lb = d(v, 5); val uts = d(v, 6); val die = d(v, 7); val bl = d(v, 8)
        if (t <= 0 || ri < 0 || a <= 0 || a >= 180 || k <= 0 || k >= 1) return fail("Thickness above zero, angle between 0 and 180, K factor between 0 and 1")
        val th = a * PI / 180
        val ba = th * (ri + k * t)
        val ossb = (ri + t) * tan(th / 2)
        val bd = 2 * ossb - ba
        val rows = arrayListOf(r("bend allowance (mm)", ba), r("outside setback (mm)", ossb), r("bend deduction (mm)", bd))
        if (la > 0 && lb > 0) rows += r("flat length (mm)", la + lb - bd)
        if (uts > 0 && die > 0 && bl > 0) rows += r("air-bend force (kN)", 1.33 * uts * bl * t * t / die / 1000)
        rows += r("smallest die opening, 8 × t (mm)", 8 * t)
        return EqResult(rows, "Flat length = outside leg A + leg B − bend deduction. K about 0.33 for tight bends and 0.5 for soft, thick ones. Air-bend force uses the 1.33 rule; legs, strength, die and length 0 skip their part")
    }

    /** MC45: laser and router jobs (v = path m, cut speed mm/min, pierces, pierce s, machine rate per hour, rpm, flutes, chip load mm). */
    fun laserRouter(v: List<BigDecimal>): EqResult {
        val path = d(v, 0); val sp = d(v, 1); val pn = d(v, 2); val ps = d(v, 3); val rate = d(v, 4); val rpm = d(v, 5); val z = d(v, 6); val cl = d(v, 7)
        val rows = ArrayList<EqRow>()
        if (path > 0 && sp > 0) {
            val cut = path * 1000 / sp; val pierce = pn * ps / 60
            rows += r("cutting time (min)", cut); rows += r("piercing time (min)", pierce); rows += r("total time (min)", cut + pierce)
            if (rate > 0) rows += r("machine cost of the job", rate / 60 * (cut + pierce))
        }
        if (rpm > 0 && z >= 1 && cl > 0) rows += r("router feed rate (mm/min)", rpm * z * cl)
        if (rows.isEmpty()) return fail("Give the path and the cut speed, or rpm, flutes and chip load")
        return EqResult(rows, "Cut time = path ÷ speed plus the piercing. Router feed = rpm × flutes × chip load. Use the speed from the machine's cut chart for the material and thickness; 0 skips a group")
    }

    /** MC46: welding heat input and cost (v = volts, amps, travel mm/min, efficiency %, leg mm, length m, filler price per kg, deposition efficiency %, labour rate per hour). */
    fun weldCost(v: List<BigDecimal>): EqResult {
        val volt = d(v, 0); val amp = d(v, 1); val tr = d(v, 2); val eff = d(v, 3) / 100; val leg = d(v, 4); val len = d(v, 5); val price = d(v, 6); val dep = d(v, 7) / 100; val rate = d(v, 8)
        if (volt <= 0 || amp <= 0 || tr <= 0 || eff <= 0 || eff > 1 || leg <= 0 || len <= 0 || price < 0 || dep <= 0 || dep > 1 || rate < 0) return fail("All values must be above zero; efficiencies up to 100")
        val hi = volt * amp * 60 / (1000 * tr) * eff
        val kg = 0.5 * leg * leg * len * 1000 * 7.85e-6
        val time = len * 1000 / tr
        val filler = kg / dep * price
        val labour = time / 60 * rate
        return EqResult(listOf(r("heat input (kJ/mm)", hi), r("weld metal (kg)", kg), r("filler to buy (kg)", kg / dep), r("arc time (min)", time), r("filler cost", filler), r("labour cost (arc time only)", labour), r("total", filler + labour)), "Heat input = V × I × 60 / (1000 × travel speed) × efficiency (MIG about 80 %, TIG 60 %, stick 80 %). Weld metal for a plain fillet (area ½ leg²), no gas, power or finishing cost")
    }

    /** MC47: casting and mould (v = volume cm³, surface area cm², B min/cm², density g/cm³, shrinkage %, yield %, pour time s, head cm). */
    fun casting(v: List<BigDecimal>): EqResult {
        val vol = d(v, 0); val area = d(v, 1); val b = d(v, 2); val rho = d(v, 3); val sh = d(v, 4); val yl = d(v, 5) / 100; val pt = d(v, 6); val h = d(v, 7)
        if (vol <= 0 || area <= 0 || b <= 0 || rho <= 0 || sh < 0 || yl <= 0 || yl > 1 || pt <= 0 || h <= 0) return fail("All values must be above zero; yield up to 100")
        val w = vol * rho / 1000
        val pour = w / yl
        return EqResult(listOf(r("casting weight (kg)", w), r("metal to melt (kg)", pour), r("solidification time (min)", b * (vol / area).pow(2)), r("pattern size factor", 1 + sh / 100), r("gate choke area (cm²)", pour * 1000 / (rho * 0.8 * pt * sqrt(2 * 981.0 * h)))), "Chvorinov: t = B (V/A)². B is about 2 to 4 min/cm² for sand moulds. Pattern is larger by the shrinkage (steel 2 %, aluminium 1.3 %, iron 1 %). Choke area from the pouring rate with a 0.8 gate coefficient; add the risers")
    }

    /** MC48: 3D print cost (v = filament g, price per kg, hours, printer watts, price per kWh, machine rate per hour, failure %, parts). */
    fun print3d(v: List<BigDecimal>): EqResult {
        val g = d(v, 0); val pk = d(v, 1); val h = d(v, 2); val w = d(v, 3); val pe = d(v, 4); val mr = d(v, 5); val fl = d(v, 6) / 100; val n = d(v, 7)
        if (g <= 0 || h <= 0 || pk < 0 || w < 0 || pe < 0 || mr < 0 || fl < 0 || fl >= 1 || n < 1) return fail("Weight and hours above zero; failure below 100; at least 1 part")
        val mat = g / 1000 * pk; val el = w / 1000 * h * pe; val mach = h * mr
        val sub = mat + el + mach
        val tot = sub / (1 - fl)
        return EqResult(listOf(r("material cost", mat), r("electricity cost", el), r("machine cost", mach), r("cost with failures", tot), r("cost per part", tot / n), r("print time per part (hours)", h / n), r("filament per part (g)", g / n)), "Cost of failures is spread over all prints: cost ÷ (1 − failure share). Add finishing, packing and your own time")
    }

    /** MC49: steps per mm (v = full steps per rev, microstep, drive 1 belt 2 screw 3 rack, pitch or lead mm, teeth or 0, pinion dia mm, gear ratio). */
    fun stepsPerMm(v: List<BigDecimal>): EqResult {
        val st = d(v, 0); val micro = d(v, 1); val dr = d(v, 2).toInt(); val p = d(v, 3); val teeth = d(v, 4); val dia = d(v, 5); val ratio = d(v, 6)
        if (st <= 0 || micro <= 0 || ratio <= 0) return fail("Steps, microstep and ratio must be above zero")
        val perRev = when (dr) {
            1 -> { if (p <= 0 || teeth <= 0) return fail("Belt: pitch and tooth count above zero"); p * teeth }
            2 -> { if (p <= 0) return fail("Screw: lead above zero"); p }
            3 -> { if (dia <= 0) return fail("Rack: pinion pitch diameter above zero"); PI * dia }
            else -> return fail("Drive must be 1 belt, 2 screw or 3 rack and pinion")
        }
        val spm = st * micro * ratio / perRev
        return EqResult(listOf(r("steps per mm", spm), r("movement per rev of the motor shaft (mm)", perRev / ratio), r("resolution (µm per step)", 1000 / spm), r("steps per rev with microstepping", st * micro)), "Steps per mm = full steps × microstep × gear ratio ÷ travel per turn. Belt: pitch × tooth count. Gear ratio = motor turns per turn of the drive (1 if direct)")
    }
}
