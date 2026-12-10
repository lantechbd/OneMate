package com.lantechbd.onemate.engine

import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.tan

/** Shared helpers of the advanced Mechanical calculators. */
internal object MA {
    fun fail(n: String) = ModeFmt.fail(n)
    fun r(l: String, d: Double) = ModeFmt.r(l, d)
    fun text(l: String, v: String) = ModeFmt.text(l, v)
    fun num(d: Double) = ModeFmt.num(d)
    fun d(v: List<BigDecimal>, i: Int) = v[i].toDouble()
    fun res(note: String, vararg rows: com.lantechbd.onemate.engine.EqRow) = EqResult(rows.toList(), note)
    /** Number rows from label/value pairs. */
    fun out(note: String, vararg p: Pair<String, Double>) = EqResult(p.map { r(it.first, it.second) }, note)
    fun pos(v: List<BigDecimal>, vararg i: Int) = i.all { v[it].toDouble() > 0.0 }
    /** Standard normal cumulative distribution. */
    fun phi(z: Double): Double { val t = 1.0 / (1.0 + 0.2316419 * abs(z)); val d = 0.3989423 * exp(-z * z / 2); val p = d * t * (0.3193815 + t * (-0.3565638 + t * (1.781478 + t * (-1.821256 + t * 1.330274)))); return if (z > 0) 1 - p else p }
    const val G = 9.80665
}

/**
 * Advanced Mechanical calculators, machine design part (catalog MC19 to MC35). Textbook formulas with stated
 * simplifications; answers are for study and first sizing, never a replacement for the design code or a datasheet.
 */
object MechAdvDesign {
    private fun fail(n: String) = MA.fail(n)
    private fun r(l: String, d: Double) = MA.r(l, d)
    private fun text(l: String, v: String) = MA.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = MA.d(v, i)

    /** MC19: eight common beam cases (v = case, L m, load kN or kN/m, E GPa, I cm⁴, a m). */
    fun beams(v: List<BigDecimal>): EqResult {
        val c = d(v, 0).toInt(); val l = d(v, 1); val w = d(v, 2) * 1000.0; val e = d(v, 3); val i = d(v, 4); val a = d(v, 5)
        if (c !in 1..8) return fail("Case must be 1 to 8")
        if (l <= 0.0 || w <= 0.0 || e <= 0.0 || i <= 0.0) return fail("Length, load, E and I must be above zero")
        val ei = e * 1e9 * i * 1e-8
        val rows = ArrayList<EqRow>()
        val name: String
        var dMax: Double
        when (c) {
            1 -> { name = "simply supported, load P at the middle"; rows += r("reaction each end (kN)", w / 2000); rows += r("max shear (kN)", w / 2000); rows += r("max moment at the middle (kN·m)", w * l / 4000); dMax = w * l.pow(3) / (48 * ei) }
            2 -> { name = "simply supported, uniform load w"; rows += r("reaction each end (kN)", w * l / 2000); rows += r("max shear (kN)", w * l / 2000); rows += r("max moment at the middle (kN·m)", w * l * l / 8000); dMax = 5 * w * l.pow(4) / (384 * ei) }
            3 -> { name = "cantilever, load P at the free end"; rows += r("fixed-end reaction (kN)", w / 1000); rows += r("max shear (kN)", w / 1000); rows += r("fixed-end moment (kN·m)", w * l / 1000); dMax = w * l.pow(3) / (3 * ei) }
            4 -> { name = "cantilever, uniform load w"; rows += r("fixed-end reaction (kN)", w * l / 1000); rows += r("max shear (kN)", w * l / 1000); rows += r("fixed-end moment (kN·m)", w * l * l / 2000); dMax = w * l.pow(4) / (8 * ei) }
            5 -> { name = "both ends fixed, uniform load w"; rows += r("reaction each end (kN)", w * l / 2000); rows += r("end moment (kN·m)", w * l * l / 12000); rows += r("middle moment (kN·m)", w * l * l / 24000); dMax = w * l.pow(4) / (384 * ei) }
            6 -> { name = "both ends fixed, load P at the middle"; rows += r("reaction each end (kN)", w / 2000); rows += r("end and middle moment (kN·m)", w * l / 8000); dMax = w * l.pow(3) / (192 * ei) }
            7 -> { name = "propped cantilever (fixed and pinned), uniform load w"; rows += r("reaction at the pin (kN)", 3 * w * l / 8000); rows += r("reaction at the fixed end (kN)", 5 * w * l / 8000); rows += r("fixed-end moment (kN·m)", w * l * l / 8000); dMax = w * l.pow(4) / (185 * ei) }
            else -> {
                if (a <= 0.0 || a >= l) return fail("For case 8 the distance a must be between 0 and L")
                val b = l - a
                name = "simply supported, load P at distance a from the left"
                rows += r("left reaction (kN)", w * b / l / 1000); rows += r("right reaction (kN)", w * a / l / 1000); rows += r("max moment under the load (kN·m)", w * a * b / l / 1000)
                dMax = w * a * a * b * b / (3 * ei * l)
            }
        }
        rows += r("deflection, largest (mm)", dMax * 1000.0)
        return EqResult(rows, "Case $c: $name. In case 8 the deflection given is under the load. 1 to 8 = SS centre P, SS udl, cantilever P, cantilever udl, fixed udl, fixed centre P, propped udl, SS off-centre P")
    }

    /** MC20: section properties (v = shape, d1..d5 mm). */
    fun section(v: List<BigDecimal>): EqResult {
        val s = d(v, 0).toInt(); val a = d(v, 1); val b = d(v, 2); val c = d(v, 3); val e = d(v, 4)
        val area: Double; val ix: Double; val iy: Double; val cx: Double; val cy: Double
        when (s) {
            1 -> { if (a <= 0 || b <= 0) return fail("Width and height must be above zero"); area = a * b; ix = a * b.pow(3) / 12; iy = b * a.pow(3) / 12; cx = a / 2; cy = b / 2 }
            2 -> { if (a <= 0) return fail("Diameter must be above zero"); area = PI * a * a / 4; ix = PI * a.pow(4) / 64; iy = ix; cx = a / 2; cy = a / 2 }
            3 -> { if (a <= 0 || b < 0 || b >= a) return fail("Outer diameter above the inner diameter (inner can be 0)"); area = PI * (a * a - b * b) / 4; ix = PI * (a.pow(4) - b.pow(4)) / 64; iy = ix; cx = a / 2; cy = a / 2 }
            4 -> { if (a <= 0 || b <= 0 || c <= 0 || e <= 0 || c >= a || e >= b) return fail("Outer B, H and inner b, h: the inner sizes must be smaller"); area = a * b - c * e; ix = (a * b.pow(3) - c * e.pow(3)) / 12; iy = (b * a.pow(3) - e * c.pow(3)) / 12; cx = a / 2; cy = b / 2 }
            5 -> {
                // I-section: a flange width, b total height, c flange thickness, e web thickness
                if (a <= 0 || b <= 0 || c <= 0 || e <= 0 || 2 * c >= b || e >= a) return fail("I-section: flange width, total height, flange thickness, web thickness; 2 × flange must be less than the height")
                val hw = b - 2 * c
                area = 2 * a * c + hw * e; ix = (a * b.pow(3) - (a - e) * hw.pow(3)) / 12; iy = (2 * c * a.pow(3) + hw * e.pow(3)) / 12; cx = a / 2; cy = b / 2
            }
            else -> return fail("Shape must be 1 to 5")
        }
        val rows = listOf(r("area (mm²)", area), r("Ixx (mm⁴)", ix), r("Iyy (mm⁴)", iy), r("Zxx (mm³)", ix / cy), r("Zyy (mm³)", iy / cx), r("rx (mm)", sqrt(ix / area)), r("ry (mm)", sqrt(iy / area)))
        return EqResult(rows, "Shape 1 rectangle (b, h), 2 circle (d), 3 hollow circle (D, d), 4 hollow rectangle (B, H, b, h), 5 I-section (flange width, height, flange t, web t). x axis is horizontal through the centre")
    }

    /** MC21: torsion of a round shaft (v = T N·m, D mm, d mm, L mm, G GPa). */
    fun torsion(v: List<BigDecimal>): EqResult {
        val t = d(v, 0) * 1000.0; val dd = d(v, 1); val di = d(v, 2); val l = d(v, 3); val g = d(v, 4)
        if (t <= 0 || dd <= 0 || di < 0 || di >= dd || l <= 0 || g <= 0) return fail("T, D, L and G must be above zero; the inner d below D (0 = solid)")
        val j = PI * (dd.pow(4) - di.pow(4)) / 32
        val tau = t * dd / 2 / j
        val th = t * l / (g * 1000.0 * j)
        return EqResult(listOf(r("polar moment J (mm⁴)", j), r("shear stress, outer (MPa)", tau), r("angle of twist (rad)", th), r("angle of twist (degrees)", th * 180 / PI), r("stiffness T/θ (N·m/rad)", t / 1000.0 / th), r("power at 1000 rpm (kW)", d(v, 0) * 2 * PI * 1000 / 60 / 1000)), "τ = T·r/J and θ = T·L/(G·J). Compare τ with the allowable shear of the material")
    }

    /** MC22: Mohr's circle for a plane stress state (v = σx, σy, τxy MPa; σy and σx may be negative). */
    fun mohr(v: List<BigDecimal>): EqResult {
        val sx = d(v, 0); val sy = d(v, 1); val t = d(v, 2)
        val c = (sx + sy) / 2; val rad = sqrt(((sx - sy) / 2).pow(2) + t * t)
        val s1 = c + rad; val s2 = c - rad
        val th = 0.5 * atan2(2 * t, sx - sy) * 180 / PI
        val vm = sqrt(sx * sx - sx * sy + sy * sy + 3 * t * t)
        return EqResult(listOf(r("principal σ1 (MPa)", s1), r("principal σ2 (MPa)", s2), r("max shear τmax (MPa)", rad), r("centre of the circle (MPa)", c), r("principal angle (degrees)", th), r("von Mises stress (MPa)", vm), r("Tresca stress (MPa)", maxOf(abs(s1 - s2), abs(s1), abs(s2)))), "Plane stress. The angle is measured from the x axis to σ1 (positive anticlockwise)")
    }

    /** MC23: Euler column (v = end 1..4, E GPa, I cm⁴, L m, A mm², yield MPa). */
    fun buckling(v: List<BigDecimal>): EqResult {
        val k = when (d(v, 0).toInt()) { 1 -> 1.0; 2 -> 0.5; 3 -> 0.699; 4 -> 2.0; else -> return fail("End type must be 1 to 4") }
        val e = d(v, 1) * 1e9; val i = d(v, 2) * 1e-8; val l = d(v, 3); val a = d(v, 4) * 1e-6; val sy = d(v, 5) * 1e6
        if (e <= 0 || i <= 0 || l <= 0) return fail("E, I and L must be above zero")
        val pcr = PI * PI * e * i / (k * l).pow(2)
        val rows = arrayListOf(r("effective length factor K", k), r("Euler critical load (kN)", pcr / 1000))
        if (a > 0) {
            val rg = sqrt(i / a); val sr = k * l / rg
            rows += r("radius of gyration (mm)", rg * 1000); rows += r("slenderness ratio", sr)
            if (sy > 0) {
                val cc = sqrt(2 * PI * PI * e / sy)
                rows += r("transition slenderness", cc)
                val p = if (sr >= cc) pcr else a * (sy - sy * sy * sr * sr / (4 * PI * PI * e))
                rows += text("method", if (sr >= cc) "Euler (long column)" else "Johnson (short column)")
                rows += r("critical load to use (kN)", p / 1000)
            }
        }
        return EqResult(rows, "End type 1 pinned-pinned, 2 fixed-fixed, 3 fixed-pinned, 4 fixed-free. A and yield 0 skip the slenderness check. Divide by a factor of safety")
    }

    /** MC24: fatigue life and safety factor (v = Sut, Sy, kt, σa, σm MPa, surface/size/other factors product). */
    fun fatigue(v: List<BigDecimal>): EqResult {
        val sut = d(v, 0); val sy = d(v, 1); val k = d(v, 2); val sa = d(v, 3) * d(v, 2); val sm = d(v, 4); val f = d(v, 5)
        if (sut <= 0 || k <= 0 || f <= 0 || sa < 0) return fail("Sut, Kf and the endurance factor must be above zero; σa not below zero")
        val se = (if (sut <= 1400) 0.5 * sut else 700.0) * f
        val goodman = 1.0 / (sa / se + sm / sut)
        val rows = arrayListOf(r("corrected endurance limit Se (MPa)", se), r("stress amplitude with Kf (MPa)", sa), r("factor of safety, Goodman", goodman))
        if (sy > 0) rows += r("factor of safety, Soderberg", 1.0 / (sa / se + sm / sy))
        val sar = if (sm < sut) sa / (1 - sm / sut) else Double.POSITIVE_INFINITY
        if (sar <= se) rows += text("life", "infinite (below the endurance limit)")
        else if (sar >= 0.9 * sut) rows += text("life", "under 1000 cycles")
        else {
            val b = -log10(0.9 * sut / se) / 3
            val aa = (0.9 * sut).pow(2) / se
            rows += r("life (cycles)", (sar / aa).pow(1 / b))
        }
        return EqResult(rows, "Se = 0.5·Sut × the product of the Marin factors (surface, size, load, temperature, reliability). Kf multiplies the alternating stress. The S-N line runs from 0.9·Sut at 1000 cycles to Se at 1 million")
    }

    /** MC25: pressure vessel (v = p MPa, D inner mm, t mm, allowable S MPa, joint efficiency). */
    fun pressureVessel(v: List<BigDecimal>): EqResult {
        val p = d(v, 0); val di = d(v, 1); val t = d(v, 2); val s = d(v, 3); val eta = d(v, 4)
        if (p <= 0 || di <= 0 || t <= 0 || s <= 0 || eta <= 0 || eta > 1) return fail("All must be above zero; joint efficiency up to 1")
        val ro = di / 2 + t; val ri = di / 2
        val lame = p * (ro * ro + ri * ri) / (ro * ro - ri * ri)
        val rows = arrayListOf(r("thin cylinder: hoop stress (MPa)", p * di / (2 * t)), r("thin cylinder: axial stress (MPa)", p * di / (4 * t)), r("sphere: stress (MPa)", p * di / (4 * t)), r("thick wall (Lamé) hoop at the inside (MPa)", lame))
        val den = s * eta - 0.6 * p
        if (den > 0) { rows += r("cylinder thickness needed (mm)", p * ri / den); rows += r("sphere thickness needed (mm)", p * ri / (2 * s * eta - 0.2 * p)) } else rows += text("thickness needed", "pressure is too high for this S × joint efficiency")
        rows += text("thin-wall rule", if (t <= di / 20) "valid (t ≤ D/20)" else "wall is thick, use the Lamé value")
        return EqResult(rows, "Thickness by the common code form t = p·R/(S·E − 0.6p) for a cylinder. Real vessels need the design code, corrosion allowance and an inspector")
    }

    /** MC26: thermal expansion and press fit (v = α µm/m·°C, L mm, ΔT °C, E GPa, shaft D mm, hub OD mm, interference µm, engagement L mm, friction µ). */
    fun thermalFit(v: List<BigDecimal>): EqResult {
        val al = d(v, 0); val l = d(v, 1); val dt = d(v, 2); val e = d(v, 3); val dd = d(v, 4); val od = d(v, 5); val inter = d(v, 6); val lt = d(v, 7); val mu = d(v, 8)
        if (al <= 0 || l <= 0 || e <= 0) return fail("α, L and E must be above zero")
        val rows = arrayListOf(r("free growth ΔL (mm)", al * 1e-6 * l * dt), r("stress if held rigid (MPa)", e * 1000.0 * al * 1e-6 * dt))
        if (dd > 0 && od > dd && inter > 0) {
            val p = e * 1000.0 * (inter / 1000.0 / dd) * (od * od - dd * dd) / (2 * od * od)
            rows += r("contact pressure (MPa)", p)
            if (lt > 0 && mu > 0) { rows += r("holding force (kN)", mu * p * PI * dd * lt / 1000); rows += r("torque it can carry (N·m)", mu * p * PI * dd * dd * lt / 2000) }
            rows += r("heat the hub by (°C) to slip on", inter * 1e-3 / (al * 1e-6 * dd))
        }
        return EqResult(rows, "Press fit of a solid shaft in a hub of the same material (Lamé). Hub heating is the rise for the interference only; add 20 to 40 °C of clearance in practice. Interference and engagement 0 skip the fit")
    }

    /** MC27: fillet weld (v = load kN, leg mm, allowable shear MPa, length mm, 0 = find it). */
    fun weld(v: List<BigDecimal>): EqResult {
        val f = d(v, 0) * 1000; val s = d(v, 1); val tau = d(v, 2); val len = d(v, 3)
        if (f <= 0 || s <= 0 || tau <= 0 || len < 0) return fail("Load, leg size and allowable stress must be above zero")
        val per = 0.707 * s * tau
        val rows = arrayListOf(r("throat (mm)", 0.707 * s), r("strength per mm of weld (N/mm)", per), r("length needed (mm)", f / per))
        if (len > 0) { rows += r("stress in this weld (MPa)", f / (0.707 * s * len)); rows += r("factor of safety", per * len / f) }
        return EqResult(rows, "Fillet weld in shear on the throat, 0.707 × leg. Length 0 skips the check of a given weld. Add end returns and check the parent metal")
    }

    /** MC28: pin, rivet, key and spline (v = kind, a..f). Kind 1 pin: F kN, d, planes, plate t, 0, 0. Kind 2 key: T N·m, shaft d, b, h, shear MPa, bearing MPa. Kind 3 spline: T, Dm, L, teeth, h, allowable p. */
    fun fasteners(v: List<BigDecimal>): EqResult {
        val k = d(v, 0).toInt(); val a = d(v, 1); val b = d(v, 2); val c = d(v, 3); val e = d(v, 4); val g = d(v, 5); val h = d(v, 6)
        return when (k) {
            1 -> {
                if (a <= 0 || b <= 0 || c <= 0 || e <= 0) return fail("Force, diameter, shear planes and plate thickness must be above zero")
                EqResult(listOf(r("shear stress (MPa)", a * 1000 / (c * PI * b * b / 4)), r("bearing stress (MPa)", a * 1000 / (b * e))), "Pin or rivet in shear and in bearing on the plate. Compare with the allowable values")
            }
            2 -> {
                if (a <= 0 || b <= 0 || c <= 0 || e <= 0 || g <= 0 || h <= 0) return fail("All values must be above zero")
                val t = a * 1000
                val ls = 2 * t / (b * c * g); val lb = 4 * t / (b * e * h)
                EqResult(listOf(r("length for shear (mm)", ls), r("length for crushing (mm)", lb), r("key length to use at least (mm)", maxOf(ls, lb)), r("shear force on the key (kN)", 2 * t / b / 1000)), "Rectangular key: width b, height h. Length by shear and by crushing; take the larger")
            }
            3 -> {
                if (a <= 0 || b <= 0 || c <= 0 || e <= 0 || g <= 0 || h <= 0) return fail("All values must be above zero")
                val p = 2 * a * 1000 / (0.75 * e * g * c * b)
                EqResult(listOf(r("flank pressure (MPa)", p), r("pressure ratio to allowable", p / h), r("torque capacity (N·m)", 0.75 * h * e * g * c * b / 2000)), "Straight-sided spline, 75 % of the teeth carrying. Tooth height h, mean diameter Dm")
            }
            else -> fail("Kind must be 1 pin, 2 key or 3 spline")
        }
    }

    /** MC29: spur gear pair (v = module, z1, z2, face width, kW, rpm). */
    fun gearDesign(v: List<BigDecimal>): EqResult {
        val m = d(v, 0); val z1 = d(v, 1); val z2 = d(v, 2); val b = d(v, 3); val kw = d(v, 4); val n = d(v, 5)
        if (m <= 0 || z1 < 8 || z2 < 8 || b <= 0 || kw <= 0 || n <= 0) return fail("Module, face width, power and rpm above zero; teeth at least 8")
        val d1 = m * z1; val d2 = m * z2; val vel = PI * d1 * n / 60000
        val wt = kw * 1000 / vel
        val y = 0.154 - 0.912 / z1
        val kv = 6.1 / (6.1 + vel)
        val st = wt / (kv * b * m * y)
        return EqResult(listOf(r("pitch diameter pinion (mm)", d1), r("pitch diameter gear (mm)", d2), r("centre distance (mm)", (d1 + d2) / 2), r("ratio", z2 / z1), r("gear rpm", n * z1 / z2), r("pitch line speed (m/s)", vel), r("tangential force (N)", wt), r("torque on the pinion (N·m)", kw * 9549.3 / n), r("Lewis bending stress, pinion (MPa)", st)), "20° full-depth teeth. Lewis form factor 0.154 − 0.912/z and speed factor 6.1/(6.1 + v) for cut gears. Compare the stress with the allowable of the material; check wear and contact stress too")
    }

    /** MC30: rolling bearing life (v = C kN, Fr kN, Fa kN, X, Y, rpm, type 1 ball 2 roller, wanted hours). */
    fun bearing(v: List<BigDecimal>): EqResult {
        val c = d(v, 0); val fr = d(v, 1); val fa = d(v, 2); val x = d(v, 3); val y = d(v, 4); val n = d(v, 5); val ty = d(v, 6).toInt(); val hrs = d(v, 7)
        if (c <= 0 || n <= 0 || fr < 0 || fa < 0 || ty !in 1..2) return fail("C and rpm above zero; type 1 ball or 2 roller")
        val p = x * fr + y * fa
        if (p <= 0) return fail("The equivalent load must be above zero")
        val e = if (ty == 1) 3.0 else 10.0 / 3
        val l10 = (c / p).pow(e)
        val rows = arrayListOf(r("equivalent load P (kN)", p), r("L10 life (million revolutions)", l10), r("L10 life (hours)", l10 * 1e6 / (60 * n)))
        if (hrs > 0) rows += r("C needed for the wanted hours (kN)", p * (hrs * 60 * n / 1e6).pow(1 / e))
        return EqResult(rows, "L10 = (C/P)^3 for ball bearings and ^(10/3) for roller bearings; 90 % of bearings last longer. P = X·Fr + Y·Fa with X and Y from the catalogue. Wanted hours 0 skips the C needed")
    }

    /** MC31: friction clutch and brake (v = µ, force N, outer R mm, inner R mm, friction faces, rpm). */
    fun clutch(v: List<BigDecimal>): EqResult {
        val mu = d(v, 0); val f = d(v, 1); val ro = d(v, 2); val ri = d(v, 3); val n = d(v, 4); val rpm = d(v, 5)
        if (mu <= 0 || f <= 0 || ro <= ri || ri < 0 || n < 1 || rpm < 0) return fail("µ, force above zero; outer radius above inner; faces at least 1")
        val tw = n * mu * f * (ro + ri) / 2 / 1000
        val tp = n * mu * f * 2.0 / 3 * (ro.pow(3) - ri.pow(3)) / (ro * ro - ri * ri) / 1000
        val rows = arrayListOf(r("torque, uniform wear (N·m)", tw), r("torque, uniform pressure (N·m)", tp), r("max pressure, uniform wear (MPa)", if (ri > 0) f / (2 * PI * ri * (ro - ri)) else 0.0))
        if (rpm > 0) rows += r("power at the rpm (kW), uniform wear", tw * 2 * PI * rpm / 60000)
        return EqResult(rows, "Disc clutch or brake. Uniform wear is the safer value for a worn plate. Use the lower for design. Max pressure is at the inner radius; 0 inner radius skips it")
    }

    /** MC32: power screw and ball screw (v = force N, mean dia mm, lead mm, µ, ball efficiency %, rpm). */
    fun screw(v: List<BigDecimal>): EqResult {
        val f = d(v, 0); val dm = d(v, 1); val l = d(v, 2); val mu = d(v, 3); val eb = d(v, 4) / 100; val rpm = d(v, 5)
        if (f <= 0 || dm <= 0 || l <= 0 || mu < 0 || eb <= 0 || eb > 1) return fail("Force, diameter and lead above zero; efficiency up to 100")
        val raise = f * dm / 2 * (mu * PI * dm + l) / (PI * dm - mu * l) / 1000
        val lower = f * dm / 2 * (mu * PI * dm - l) / (PI * dm + mu * l) / 1000
        val eff = f * l / (2 * PI * raise * 1000)
        val rows = arrayListOf(r("torque to raise the load (N·m)", raise), r("efficiency of the power screw (%)", eff * 100), text("self-locking", if (lower > 0) "yes" else "no (it can overhaul)"), r("torque to lower (N·m)", lower), r("ball screw torque (N·m)", f * l / (2 * PI * eb) / 1000))
        if (rpm > 0) { rows += r("linear speed (mm/min)", rpm * l); rows += r("power at the rpm (kW), power screw", raise * 2 * PI * rpm / 60000) }
        return EqResult(rows, "Thread friction only (no collar). Self-locking when the lowering torque is above zero. The ball screw torque uses the efficiency you give (about 90 %)")
    }

    /** MC33: flywheel and spring-mass vibration (v = ΔE J, rpm, Cs, disc width mm, density, mass kg, k N/m, c N·s/m). */
    fun flywheel(v: List<BigDecimal>): EqResult {
        val de = d(v, 0); val rpm = d(v, 1); val cs = d(v, 2); val w = d(v, 3); val rho = d(v, 4); val m = d(v, 5); val k = d(v, 6); val c = d(v, 7)
        val rows = ArrayList<EqRow>()
        if (de > 0 && rpm > 0 && cs > 0) {
            val om = 2 * PI * rpm / 60
            val i = de / (cs * om * om)
            rows += r("flywheel inertia needed (kg·m²)", i); rows += r("kinetic energy at the mean speed (J)", i * om * om / 2)
            if (w > 0 && rho > 0) rows += r("solid disc diameter (mm)", 2 * (2 * i / (PI * rho * w / 1000)).pow(0.25) * 1000)
        }
        if (m > 0 && k > 0) {
            val wn = sqrt(k / m); val cc = 2 * sqrt(k * m); val z = c / cc
            rows += r("natural frequency (Hz)", wn / (2 * PI)); rows += r("natural frequency (rad/s)", wn); rows += r("critical damping (N·s/m)", cc); rows += r("damping ratio", z)
            if (z < 1) rows += r("damped frequency (Hz)", wn * sqrt(1 - z * z) / (2 * PI))
            rows += r("static deflection (mm)", m * MA.G / k * 1000)
        }
        if (rows.isEmpty()) return fail("Give ΔE, rpm and Cs, or mass and stiffness")
        return EqResult(rows, "Flywheel I = ΔE/(Cs·ω²). Disc diameter from a given width and density. Vibration of a spring-mass with damping c; any group can be left at 0")
    }

    /** MC34: cam follower motion and four-bar check (v = lift mm, rise angle °, rpm, links s, l, p, q mm). */
    fun camLinkage(v: List<BigDecimal>): EqResult {
        val h = d(v, 0); val b = d(v, 1); val rpm = d(v, 2)
        val rows = ArrayList<EqRow>()
        if (h > 0 && b > 0 && rpm > 0) {
            val w = 2 * PI * rpm / 60; val bt = b * PI / 180
            rows += r("harmonic: max velocity (mm/s)", PI * h * w / (2 * bt)); rows += r("harmonic: max acceleration (m/s²)", PI * PI * h * w * w / (2 * bt * bt) / 1000)
            rows += r("cycloidal: max velocity (mm/s)", 2 * h * w / bt); rows += r("cycloidal: max acceleration (m/s²)", 2 * PI * h * w * w / (bt * bt) / 1000)
            rows += r("rise time (ms)", b / 360 * 60 / rpm * 1000)
        }
        val ls = (3..6).map { d(v, it) }
        if (ls.all { it > 0 }) {
            val s = ls.sorted()
            val gr = s[0] + s[3] <= s[1] + s[2]
            rows += text("Grashof", if (gr) "yes: shortest + longest ≤ the other two, one link can turn fully" else "no: the links only rock")
            rows += r("sum of the shortest and longest (mm)", s[0] + s[3]); rows += r("sum of the other two (mm)", s[1] + s[2])
        }
        if (rows.isEmpty()) return fail("Give lift, rise angle and rpm, or the four link lengths")
        return EqResult(rows, "Follower rise with simple harmonic and cycloidal motion (the cycloidal has no jerk spike). Four links in any order for the Grashof check")
    }

    /** MC35: O-ring gland (v = O-ring ID mm, cross section mm, groove depth mm, groove width mm, shaft or bore dia mm). */
    fun oRing(v: List<BigDecimal>): EqResult {
        val id = d(v, 0); val cs = d(v, 1); val gd = d(v, 2); val gw = d(v, 3); val sh = d(v, 4)
        if (id <= 0 || cs <= 0 || gd <= 0 || gw <= 0 || sh <= 0) return fail("All values must be above zero")
        val squeeze = (cs - gd) / cs * 100; val fill = PI * cs * cs / 4 / (gd * gw) * 100; val stretch = (sh - id) / id * 100
        return EqResult(listOf(r("squeeze (%)", squeeze), r("gland fill (%)", fill), r("stretch on the shaft (%)", stretch), text("squeeze check", if (squeeze in 15.0..30.0) "good for a static seal" else if (squeeze in 10.0..20.0) "good for a moving seal" else "outside the usual range"), text("fill check", if (fill <= 85) "ok (up to about 85 %)" else "too full, room for swelling is short"), text("stretch check", if (stretch <= 5 && stretch >= -2) "ok (up to about 5 %)" else "outside the usual range")), "Rules of thumb: static squeeze 15 to 30 %, moving 10 to 20 %, fill below 85 %, stretch below 5 %. Check the maker's gland table for the exact sizes")
    }
}
