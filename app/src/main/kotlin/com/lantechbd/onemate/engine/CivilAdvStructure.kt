package com.lantechbd.onemate.engine

import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.atan

/**
 * Advanced Civil calculators, structure part (catalog CV28 to CV39 and CV90 to CV99). Limit-state formulas in the form
 * of the common reinforced-concrete codes (IS 456 style) and steel/timber basics. They are for study and first sizing:
 * the design must be done and checked by a licensed engineer to the code of the place (BNBC in Bangladesh).
 */
object CivilAdvStructure {
    private fun fail(n: String) = MA.fail(n)
    private fun r(l: String, d: Double) = MA.r(l, d)
    private fun text(l: String, v: String) = MA.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = MA.d(v, i)
    private fun out(note: String, vararg p: Pair<String, Double>) = MA.out(note, *p)

    /** Area of steel for a moment on a rectangular section (IS 456 stress block); null when the section is too small. */
    private fun steelFor(mu: Double, b: Double, dd: Double, fck: Double, fy: Double): Double? {
        // Mu = 0.87 fy Ast d (1 − Ast fy / (b d fck)); solve the quadratic in Ast
        val a = 0.87 * fy * fy / (b * fck); val bb = -0.87 * fy * dd; val c = mu
        val disc = bb * bb - 4 * a * c
        if (disc < 0) return null
        return (-bb - sqrt(disc)) / (2 * a)
    }

    private fun xuMaxRatio(fy: Double) = when { fy <= 250 -> 0.53; fy <= 415 -> 0.48; fy <= 500 -> 0.46; else -> 0.44 }

    private fun barCount(ast: Double, dia: Double) = ceil(ast / (PI * dia * dia / 4))

    /** CV28: singly reinforced beam (v = b mm, d mm, fck MPa, fy MPa, Mu kN·m factored, bar dia mm). */
    fun beam(v: List<BigDecimal>): EqResult {
        val b = d(v, 0); val dd = d(v, 1); val fck = d(v, 2); val fy = d(v, 3); val mu = d(v, 4) * 1e6; val bar = d(v, 5)
        if (!MA.pos(v, 0, 1, 2, 3, 4, 5)) return fail("All values above zero")
        val k = xuMaxRatio(fy)
        val mlim = 0.36 * k * (1 - 0.42 * k) * fck * b * dd * dd
        val rows = arrayListOf(r("limiting moment of the section (kN·m)", mlim / 1e6))
        if (mu > mlim) { rows += text("result", "Mu is above the limit: deepen the beam or add compression steel (doubly reinforced)"); return EqResult(rows, "Singly reinforced rectangular beam by the limit-state method. Mu is the factored moment (1.5 × working)") }
        val ast = steelFor(mu, b, dd, fck, fy)!!
        val amin = 0.85 * b * dd / fy
        val use = maxOf(ast, amin)
        rows += r("steel Ast needed (mm²)", ast); rows += r("minimum steel 0.85·b·d/fy (mm²)", amin); rows += r("bars of the size to use", barCount(use, bar)); rows += r("steel to provide (mm²)", barCount(use, bar) * PI * bar * bar / 4); rows += r("steel percentage", use / (b * dd) * 100)
        rows += text("maximum steel 4 % of the section", if (use <= 0.04 * b * (dd + 50)) "ok" else "too much steel")
        return EqResult(rows, "Singly reinforced rectangular beam by the limit-state method (IS 456 stress block). Mu is the factored moment (1.5 × working). Shear, deflection and bar spacing still need checking")
    }

    /** CV29: one-way slab (v = span m, thickness mm, cover mm, live load kN/m², floor finish kN/m², fck, fy, bar dia mm, support 1 simple 2 continuous). */
    fun slab(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val t = d(v, 1); val cv = d(v, 2); val ll = d(v, 3); val ff = d(v, 4); val fck = d(v, 5); val fy = d(v, 6); val bar = d(v, 7); val sup = d(v, 8).toInt()
        if (!MA.pos(v, 0, 1, 2, 5, 6, 7) || ll < 0 || ff < 0 || sup !in 1..2) return fail("Span, thickness, cover, fck, fy and bar above zero; support 1 or 2")
        val dd = t - cv - bar / 2
        val w = 1.5 * (25 * t / 1000 + ff + ll)
        val mu = w * l * l / (if (sup == 1) 8 else 10) * 1e6
        val ast = steelFor(mu, 1000.0, dd, fck, fy) ?: return fail("The slab is too thin for this moment")
        val amin = (if (fy >= 415) 0.0012 else 0.0015) * 1000 * t
        val use = maxOf(ast, amin); val sp = floor(PI * bar * bar / 4 * 1000 / use / 5) * 5
        val ratio = if (sup == 1) 20.0 else 26.0
        return out("One-way slab, 1 m strip. Moment wL²/8 for simple supports and wL²/10 for continuous (rough). Minimum steel 0.12 % (high strength bars). Spacing is rounded down to 5 mm; main bar spacing must not exceed 3d or 300 mm", "factored load (kN/m²)" to w, "factored moment per m (kN·m)" to mu / 1e6, "effective depth (mm)" to dd, "steel needed (mm²/m)" to ast, "steel to use (mm²/m)" to use, "bar spacing (mm c/c)" to minOf(sp, 3 * dd, 300.0), "depth needed by span ÷ 20 or 26 (mm)" to l * 1000 / ratio)
    }

    /** CV30: short braced column in axial compression (v = b mm, D mm, fck, fy, Pu kN factored, steel % given). */
    fun column(v: List<BigDecimal>): EqResult {
        val b = d(v, 0); val dd = d(v, 1); val fck = d(v, 2); val fy = d(v, 3); val pu = d(v, 4) * 1000; val ps = d(v, 5)
        if (!MA.pos(v, 0, 1, 2, 3, 4) || ps < 0) return fail("Size, fck, fy and load above zero")
        val ag = b * dd
        val asc = (pu - 0.4 * fck * ag) / (0.67 * fy - 0.4 * fck)
        val amin = 0.008 * ag
        val rows = arrayListOf(r("gross area (mm²)", ag), r("steel needed for the load (mm²)", maxOf(asc, 0.0)), r("minimum steel 0.8 % (mm²)", amin), r("maximum steel 4 % (mm²)", 0.04 * ag))
        if (asc > 0.04 * ag) rows += text("result", "needs more than 4 % steel: enlarge the column or raise fck")
        else { val use = maxOf(asc, amin); rows += r("steel to provide (mm²)", use); rows += r("with 16 mm bars: number (at least 4)", maxOf(4.0, ceil(use / 201.06))); rows += r("with 20 mm bars: number (at least 4)", maxOf(4.0, ceil(use / 314.16))) }
        if (ps > 0) rows += r("capacity at the steel % given (kN)", (0.4 * fck * ag * (1 - ps / 100) + 0.67 * fy * ag * ps / 100) / 1000)
        rows += r("tie spacing, not more than (mm)", minOf(b, dd, 300.0))
        return EqResult(rows, "Axial load only, short column (Pu = 0.4·fck·Ac + 0.67·fy·Asc, IS 456 with the minimum eccentricity). Real columns carry moments too: check them with an interaction chart. Steel % given 0 skips the capacity")
    }

    /** CV31: isolated square footing (v = column load kN service, SBC kN/m², column size mm, fck, fy). */
    fun footing(v: List<BigDecimal>): EqResult {
        val p = d(v, 0); val sbc = d(v, 1); val c = d(v, 2) / 1000; val fck = d(v, 3); val fy = d(v, 4)
        if (!MA.pos(v, 0, 1, 2, 3, 4)) return fail("All values above zero")
        val side = ceil(sqrt(p * 1.1 / sbc) * 10) / 10
        val pu = 1.5 * p; val qu = pu / (side * side)
        val m = qu * side * (side - c).pow(2) / 8 * 1e6
        // Punching shear: Vu = Pu − qu(c + d)², allowable 0.25 √fck on the perimeter 4(c + d)
        var lo = 50.0; var hi = 2000.0
        repeat(60) { val dd = (lo + hi) / 2 / 1000; val vu = (pu - qu * (c + dd).pow(2)) * 1000; val tau = vu / (4 * (c + dd) * 1000 * dd * 1000); if (tau > 0.25 * sqrt(fck)) lo = dd * 1000 else hi = dd * 1000 }
        val dd = maxOf(hi, 150.0)
        val ast = steelFor(m, side * 1000, dd, fck, fy)
        val rows = arrayListOf(r("side of the square footing (m)", side), r("soil pressure with 10 % self weight (kN/m²)", p * 1.1 / (side * side)), r("factored upward pressure (kN/m²)", qu), r("effective depth for punching shear (mm)", dd), r("bending moment at the column face (kN·m)", m / 1e6))
        if (ast != null) { val amin = 0.0012 * side * 1000 * (dd + 60); rows += r("steel in each direction (mm²)", maxOf(ast, amin)); rows += r("12 mm bars each way", ceil(maxOf(ast, amin) / 113.1)); rows += r("spacing of 12 mm bars (mm)", floor(side * 1000 / ceil(maxOf(ast, amin) / 113.1))) }
        return EqResult(rows, "Axial load only. The size takes 10 % extra for the footing weight and rounds up to 0.1 m. Depth from punching shear with the allowable 0.25·√fck; one-way shear and development length still need to be checked. Use a registered engineer's design")
    }

    /** CV32: gravity retaining wall (v = height m, soil unit weight kN/m³, soil friction °, top width m, base width m, wall unit weight kN/m³, base friction µ, surcharge kN/m²). */
    fun retainingWall(v: List<BigDecimal>): EqResult {
        val h = d(v, 0); val g = d(v, 1); val phi = d(v, 2) * PI / 180; val t = d(v, 3); val b = d(v, 4); val gc = d(v, 5); val mu = d(v, 6); val q = d(v, 7)
        if (!MA.pos(v, 0, 1, 2, 3, 4, 5, 6) || q < 0 || t > b) return fail("Values above zero; top width not above the base width")
        val ka = (1 - sin(phi)) / (1 + sin(phi))
        val pa = 0.5 * ka * g * h * h; val pq = ka * q * h
        val mo = pa * h / 3 + pq * h / 2
        val w1 = gc * h * t; val x1 = b - t / 2
        val w2 = gc * h * (b - t) / 2; val x2 = 2 * (b - t) / 3
        val w = w1 + w2; val mr = w1 * x1 + w2 * x2
        val xbar = (mr - mo) / w; val e = b / 2 - xbar
        val rows = arrayListOf(r("active pressure coefficient Ka", ka), r("horizontal thrust (kN per m)", pa + pq), r("overturning moment about the toe (kN·m per m)", mo), r("resisting moment (kN·m per m)", mr), r("weight of the wall (kN per m)", w),
            r("factor of safety against overturning", mr / mo), r("factor of safety against sliding", mu * w / (pa + pq)), r("eccentricity of the resultant (m)", e), text("middle third", if (abs(e) <= b / 6) "inside the middle third (no tension)" else "outside the middle third (tension at the base)"))
        val qmax = w / b * (1 + 6 * e / b); val qmin = w / b * (1 - 6 * e / b)
        rows += r("pressure at the toe (kN/m²)", qmax); rows += r("pressure at the heel (kN/m²)", qmin)
        return EqResult(rows, "Wall with a vertical earth face and a sloping front, dry level backfill, no passive resistance. Needed: overturning ≥ 2, sliding ≥ 1.5, toe pressure ≤ allowable bearing. Water behind the wall, a sloping fill or an earthquake need a full check")
    }

    /** CV33: lap length and cover (v = bar dia mm, fy, fck, exposure 1 to 5, 1 tension or 2 compression). */
    fun lapCover(v: List<BigDecimal>): EqResult {
        val phi = d(v, 0); val fy = d(v, 1); val fck = d(v, 2); val ex = d(v, 3).toInt(); val ten = d(v, 4).toInt()
        if (!MA.pos(v, 0, 1, 2) || ex !in 1..5 || ten !in 1..2) return fail("Bar, fy, fck above zero; exposure 1 to 5; 1 tension or 2 compression")
        val tb = when { fck < 25 -> 1.2; fck < 30 -> 1.4; fck < 35 -> 1.5; fck < 40 -> 1.7; else -> 1.9 } * 1.6
        val tbd = if (ten == 2) tb * 1.25 else tb
        val ld = 0.87 * fy * phi / (4 * tbd)
        val cover = listOf(20, 30, 45, 50, 75)[ex - 1]
        return out("Development length Ld = 0.87·fy·φ ÷ (4·τbd), with the bond stress τbd for deformed bars (1.6 × plain bar value, 1.25 times more in compression). Lap in tension is the larger of Ld and 30φ; in compression Ld. Cover: 1 mild, 2 moderate, 3 severe, 4 very severe, 5 extreme exposure", "bond stress used (MPa)" to tbd, "development length Ld (mm)" to ld, "development length in bar diameters" to ld / phi, "lap length (mm)" to if (ten == 1) maxOf(ld, 30 * phi, 300.0) else maxOf(ld, 24 * phi, 200.0), "clear cover (mm)" to maxOf(cover.toDouble(), phi), "stirrup hook extension (mm)" to maxOf(9 * phi, 75.0))
    }

    /** CV34: two-span continuous beam with uniform loads (v = L1 m, L2 m, w1 kN/m, w2 kN/m). */
    fun continuousBeam(v: List<BigDecimal>): EqResult {
        val l1 = d(v, 0); val l2 = d(v, 1); val w1 = d(v, 2); val w2 = d(v, 3)
        if (!MA.pos(v, 0, 1) || w1 < 0 || w2 < 0) return fail("Spans above zero; loads not below zero")
        val m = (w1 * l1.pow(3) + w2 * l2.pow(3)) / (8 * (l1 + l2))
        val ra = w1 * l1 / 2 - m / l1; val rc = w2 * l2 / 2 - m / l2; val rb = w1 * l1 + w2 * l2 - ra - rc
        val s1 = if (w1 > 0) ra * ra / (2 * w1) else 0.0; val s2 = if (w2 > 0) rc * rc / (2 * w2) else 0.0
        return out("Three-moment equation for two spans with uniform loads, simple supports at the ends. Hogging moment at the middle support B; sagging moments are the largest in each span", "support moment at B (kN·m)" to m, "reaction A (kN)" to ra, "reaction B (kN)" to rb, "reaction C (kN)" to rc, "largest sagging moment, span 1 (kN·m)" to s1, "largest sagging moment, span 2 (kN·m)" to s2, "position of it from A (m)" to if (w1 > 0) ra / w1 else 0.0)
    }

    /** CV35: triangular roof truss (v = span m, rise m, total load kN on the roof, tie 1 horizontal). */
    fun truss(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val h = d(v, 1); val w = d(v, 2)
        if (!MA.pos(v, 0, 1, 2)) return fail("Span, rise and load above zero")
        val ang = atan(h / (l / 2))
        val rv = w / 2; val th = w * l / (8 * h)
        val raft = sqrt(rv * rv + th * th)
        val rafterLen = sqrt((l / 2).pow(2) + h * h)
        return out("Symmetric triangular truss with the total load spread over the rafters and carried at the joints. Reaction = W/2; tie pull = W·L/(8·h); rafter push at the support from both. Wind, purlin bending and the joints need a full analysis", "roof angle (degrees)" to ang * 180 / PI, "rafter length (m)" to rafterLen, "reaction at each support (kN)" to rv, "tie tension (kN)" to th, "rafter compression at the support (kN)" to raft, "rafter compression, load at the apex only (kN)" to rv / sin(ang), "tie tension, load at the apex only (kN)" to rv / tan(ang))
    }

    private val USE = listOf("house, rooms" to 2.0, "house, balcony" to 3.0, "office" to 2.5, "shop and mall" to 4.0, "classroom" to 3.0, "assembly and hall" to 5.0, "corridor and stairs, public" to 4.0, "storage, light" to 5.0, "flat roof, accessible" to 1.5, "roof, not accessible" to 0.75)

    /** CV36: floor loads (v = slab thickness mm, finish kN/m², partition kN/m², use 1 to 10, wall line load kN/m, beam width mm, beam depth mm). */
    fun loads(v: List<BigDecimal>): EqResult {
        val t = d(v, 0); val ff = d(v, 1); val pw = d(v, 2); val u = d(v, 3).toInt(); val wl = d(v, 4); val bw = d(v, 5); val bd = d(v, 6)
        if (t <= 0 || ff < 0 || pw < 0 || u !in 1..USE.size || wl < 0 || bw < 0 || bd < 0) return fail("Thickness above zero; use 1 to ${USE.size}: " + USE.mapIndexed { i, x -> "${i + 1} ${x.first}" }.joinToString(", "))
        val dl = 25 * t / 1000 + ff + pw; val ll = USE[u - 1].second
        return out("Dead load = slab weight (25 kN/m³) + finishes + partitions. Live load is a typical code value for the use (IS 875 style); use the figures of your own code. Beam: self weight of the web below the slab plus the wall line load", "slab dead load (kN/m²)" to dl, "live load (kN/m²)" to ll, "service load (kN/m²)" to dl + ll, "factored, 1.5 (DL + LL) (kN/m²)" to 1.5 * (dl + ll), "factored, 1.2 DL + 1.6 LL (kN/m²)" to 1.2 * dl + 1.6 * ll, "beam line load: self + wall (kN/m)" to 25 * bw / 1000 * (bd - t) / 1000 + wl)
    }

    /** CV37: wind pressure and seismic base shear (v = basic wind speed m/s, k1, k2, k3, force coefficient, exposed area m², building height m, zone factor Z, importance I, response reduction R, seismic weight kN). */
    fun windQuake(v: List<BigDecimal>): EqResult {
        val vb = d(v, 0); val k1 = d(v, 1); val k2 = d(v, 2); val k3 = d(v, 3); val cf = d(v, 4); val a = d(v, 5); val h = d(v, 6); val z = d(v, 7); val im = d(v, 8); val rr = d(v, 9); val wt = d(v, 10)
        val rows = ArrayList<EqRow>()
        if (vb > 0 && k1 > 0 && k2 > 0 && k3 > 0) { val vz = vb * k1 * k2 * k3; val pz = 0.6 * vz * vz; rows += r("design wind speed (m/s)", vz); rows += r("wind pressure (kN/m²)", pz / 1000); if (cf > 0 && a > 0) rows += r("wind force on the area (kN)", pz * cf * a / 1000) }
        if (h > 0 && z > 0 && im > 0 && rr > 0 && wt > 0) {
            val t = 0.075 * h.pow(0.75)
            val sag = when { t <= 0.1 -> 1 + 15 * t; t <= 0.55 -> 2.5; else -> 1.36 / t }
            val ah = z / 2 * im / rr * sag
            rows += r("approximate period, concrete frame (s)", t); rows += r("spectral value Sa/g, medium soil", sag); rows += r("design coefficient Ah", ah); rows += r("base shear (kN)", ah * wt)
        }
        if (rows.isEmpty()) return fail("Give the wind speed and factors, or the building height, zone, importance, reduction factor and weight")
        return EqResult(rows, "Wind: Vz = Vb·k1·k2·k3 and p = 0.6·Vz² (IS 875 style). Earthquake: equivalent static, T = 0.075·h^0.75, Ah = (Z/2)(I/R)(Sa/g), V = Ah·W. Use the zone map, soil and coefficients of your own code (BNBC for Bangladesh); a group of 0 is skipped")
    }

    /** CV38: bolted joint and fillet weld in steel (v = bolt dia mm, bolt grade fub MPa, plate fu MPa, plate thickness mm, bolts, load kN, weld leg mm, weld length mm). */
    fun steelJoint(v: List<BigDecimal>): EqResult {
        val dia = d(v, 0); val fub = d(v, 1); val fu = d(v, 2); val t = d(v, 3); val n = d(v, 4); val load = d(v, 5); val leg = d(v, 6); val wl = d(v, 7)
        if (!MA.pos(v, 0, 1, 2, 3, 4) || load < 0 || leg < 0 || wl < 0) return fail("Bolt, strengths, thickness and number above zero")
        val asb = 0.78 * PI * dia * dia / 4
        val vnsb = fub / sqrt(3.0) * asb / 1.25 / 1000
        val kb = minOf(1.0, fub / fu, 1.5)
        val vdpb = 2.5 * kb * dia * t * fu / 1.25 / 1000
        val one = minOf(vnsb, vdpb)
        val rows = arrayListOf(r("bolt shear, one bolt in single shear (kN)", vnsb), r("bolt bearing on the plate (kN)", vdpb), r("capacity of one bolt (kN)", one), r("capacity of the group (kN)", one * n))
        if (load > 0) rows += r("bolts needed for the load", ceil(load / one))
        if (leg > 0 && wl > 0) rows += r("fillet weld capacity (kN)", 0.7 * leg * wl * fu / sqrt(3.0) / 1.25 / 1000)
        return EqResult(rows, "Black or high strength bolts in single shear, threads in the shear plane (area 0.78 × the shank), bearing with an edge and pitch of at least 3 times the hole size. Weld: throat 0.7 × leg, strength fu/(√3·1.25). Check the spacing, the block shear and the plate")
    }

    /** CV39: timber beam (v = width mm, depth mm, span m, load kN/m, E MPa, allowable bending MPa, allowable shear MPa). */
    fun timberBeam(v: List<BigDecimal>): EqResult {
        val b = d(v, 0); val h = d(v, 1); val l = d(v, 2); val w = d(v, 3); val e = d(v, 4); val fb = d(v, 5); val fv = d(v, 6)
        if (!MA.pos(v, 0, 1, 2, 3, 4, 5, 6)) return fail("All values above zero")
        val m = w * l * l / 8 * 1e6; val z = b * h * h / 6; val i = b * h.pow(3) / 12
        val sb = m / z; val tau = 1.5 * (w * l / 2 * 1000) / (b * h)
                return out("Simply supported timber beam under a uniform load (include its own weight, about 6 to 8 kN/m³). Deflection limit span ÷ 300 for floors. Use the grade stresses of your timber and wet-service reductions", "bending moment (kN·m)" to m / 1e6, "bending stress (MPa)" to sb, "bending check, stress ÷ allowable" to sb / fb, "shear stress (MPa)" to tau, "shear check, stress ÷ allowable" to tau / fv, "deflection (mm)" to 5 * w * (l * 1000).pow(4) / (384 * e * i), "deflection limit, span ÷ 300 (mm)" to l * 1000 / 300, "depth needed for bending (mm)" to sqrt(6 * m / (b * fb)))
    }

    /** CV90: reinforced concrete stair (v = floor height mm, riser mm, tread mm, width m, finish kN/m², live kN/m², fck, fy, cover mm, horizontal span m). */
    fun stair(v: List<BigDecimal>): EqResult {
        val fh = d(v, 0); val ri = d(v, 1); val tr = d(v, 2); val wd = d(v, 3); val ff = d(v, 4); val ll = d(v, 5); val fck = d(v, 6); val fy = d(v, 7); val cv = d(v, 8); val sp = d(v, 9)
        if (!MA.pos(v, 0, 1, 2, 3, 6, 7, 8, 9) || ff < 0 || ll < 0) return fail("Sizes, strengths, cover and span above zero")
        val steps = ceil(fh / ri); val rise = fh / steps
        val waist = ceil(sp * 1000 / 20 / 10) * 10
        val slope = sqrt(1 + (rise / tr).pow(2))
        val dl = 25 * waist / 1000 * slope + 25 * rise / 2000 + ff
        val w = 1.5 * (dl + ll)
        val mu = w * sp * sp / 8 * 1e6
        val dd = waist - cv - 6
        val ast = steelFor(mu, 1000.0, dd, fck, fy)
        val rows = arrayListOf(r("risers in the flight", steps), r("riser used (mm)", rise), r("waist slab thickness, span ÷ 20 (mm)", waist), r("load on the plan, factored (kN/m²)", w), r("moment per m width (kN·m)", mu / 1e6), r("slope angle (degrees)", Math.atan(rise / tr) * 180 / PI), text("comfort 2R + T (550 to 700 mm)", if (2 * rise + tr in 550.0..700.0) "good" else "outside the usual range"))
        if (ast != null) { val use = maxOf(ast, 0.0012 * 1000 * waist); rows += r("main steel (mm²/m)", use); rows += r("12 mm bars: spacing (mm)", floor(113.1 * 1000 / use / 5) * 5); rows += r("distribution steel 0.12 % (mm²/m)", 0.0012 * 1000 * waist) } else rows += text("result", "the waist is too thin for the moment")
        return EqResult(rows, "Waist slab spanning between the landings or beams, simply supported, load on the horizontal span. The load of the steps is the average of half a step. Landing slabs and the flight support need their own design")
    }

    /** CV91: water tank walls (v = water depth m, circular tank diameter m, wall thickness mm, fck, fy, cover mm). */
    fun tank(v: List<BigDecimal>): EqResult {
        val h = d(v, 0); val dia = d(v, 1); val t = d(v, 2); val fck = d(v, 3); val fy = d(v, 4); val cv = d(v, 5)
        if (!MA.pos(v, 0, 2, 3, 4, 5) || dia < 0) return fail("Depth, thickness, strengths and cover above zero")
        val gw = 9.81
        val m = gw * h.pow(3) / 6
        val dd = t - cv - 8
        val ast = steelFor(1.5 * m * 1e6, 1000.0, dd, fck, fy)
        val rows = arrayListOf(r("water pressure at the base (kN/m²)", gw * h), r("wall as a cantilever: base moment per m (kN·m)", m))
        if (ast != null) rows += r("vertical steel each face, strength design (mm²/m)", maxOf(ast, 0.0024 * 1000 * t / 2)) else rows += text("wall", "too thin for the cantilever moment")
        if (dia > 0) { val tt = gw * h * dia / 2; rows += r("ring tension per m height at the base (kN)", tt); rows += r("ring steel at 130 MPa, both faces (mm²/m)", tt * 1000 / 130); rows += r("ring steel each face (mm²/m)", tt * 1000 / 130 / 2); rows += r("concrete tensile stress with that steel (MPa)", tt * 1000 / (1000 * t + 13 * tt * 1000 / 130)) }
        return EqResult(rows, "Water tank with a fixed wall: the vertical wall acts as a cantilever from the base (moment γ·h³/6). A circular tank carries the pressure by ring tension T = γ·h·D/2 (largest at the base; a wall free at the top is rarely so). Steel stress is limited to 130 MPa for crack control (liquid-retaining code). Roof, floor and the joints need the full design")
    }

    /** CV92: combined footing for two columns (v = load 1 kN, load 2 kN, spacing m, SBC kN/m², distance of column 1 from the end m). */
    fun combinedFooting(v: List<BigDecimal>): EqResult {
        val p1 = d(v, 0); val p2 = d(v, 1); val s = d(v, 2); val sbc = d(v, 3); val e1 = d(v, 4)
        if (!MA.pos(v, 0, 1, 2, 3) || e1 < 0) return fail("Loads, spacing and SBC above zero")
        val xbar = p2 * s / (p1 + p2)
        val len = 2 * (xbar + e1)
        val area = (p1 + p2) * 1.1 / sbc
        val b = area / len
        val u1 = 1.5 * p1; val u2 = 1.5 * p2; val w = (u1 + u2) / len
        val x0 = u1 / w
        val m = w * x0 * x0 / 2 - u1 * (x0 - e1)
        return out("Rectangular combined footing whose centre is under the load resultant. Length 2 × (resultant from column 1 + the distance of column 1 from the end). Factored loads 1.5 ×. Moment at the point of zero shear between the columns (hogging). Steel and depth then follow as for a beam", "resultant from column 1 (m)" to xbar, "length of footing (m)" to len, "width of footing (m)" to b, "area needed with 10 % self weight (m²)" to area, "factored line load (kN/m)" to w, "point of zero shear from the end (m)" to x0, "largest moment between the columns (kN·m)" to abs(m), "pressure on soil (kN/m²)" to (p1 + p2) * 1.1 / (len * b))
    }

    /** CV93: flat slab by the direct design method (v = span 1 m, span 2 m, factored load kN/m², column size mm, concrete depth mm). */
    fun flatSlab(v: List<BigDecimal>): EqResult {
        val l1 = d(v, 0); val l2 = d(v, 1); val w = d(v, 2); val c = d(v, 3) / 1000; val t = d(v, 4)
        if (!MA.pos(v, 0, 1, 2, 3, 4)) return fail("All values above zero")
        val ln = l1 - c
        val m0 = w * l2 * ln * ln / 8
        val neg = 0.65 * m0; val pos = 0.35 * m0
        val vu = w * (l1 * l2 - (c + t / 1000).pow(2))
        val tau = vu * 1000 / (4 * (c * 1000 + t) * t)
        return out("Interior panel, direct design method: static moment M0 = w·L2·Ln²/8 split 65 % negative and 35 % positive; the column strip takes 75 % of the negative and 60 % of the positive. Punching shear at the column with the effective depth taken as the thickness (conservative check, use d). Flat slabs need a full design with drops, edge panels and unbalanced moments", "clear span Ln (m)" to ln, "total static moment M0 (kN·m)" to m0, "negative moment (kN·m)" to neg, "positive moment (kN·m)" to pos, "column strip negative (kN·m)" to neg * 0.75, "column strip positive (kN·m)" to pos * 0.6, "middle strip negative (kN·m)" to neg * 0.25, "middle strip positive (kN·m)" to pos * 0.4, "minimum thickness, Ln ÷ 33 (mm)" to ln * 1000 / 33, "punching shear force (kN)" to vu, "punching shear stress (MPa)" to tau)
    }

    /** CV94: shear wall (v = base shear kN, overturning moment kN·m, wall length mm, thickness mm, axial load kN, fck). */
    fun shearWall(v: List<BigDecimal>): EqResult {
        val vv = d(v, 0) * 1000; val m = d(v, 1); val lw = d(v, 2); val t = d(v, 3); val p = d(v, 4); val fck = d(v, 5)
        if (!MA.pos(v, 0, 2, 3, 5) || m < 0 || p < 0) return fail("Shear, length, thickness and fck above zero")
        val tau = vv / (t * 0.8 * lw); val ag = lw * t; val z = t * lw * lw / 6
        val sMax = p * 1000 / ag + m * 1e6 / z; val sMin = p * 1000 / ag - m * 1e6 / z
        return out("Rectangular wall. Shear stress on 0.8·lw; the nominal limit is 0.63·√fck (IS 13920 style). Ends stress from the load and the moment; if the stress is above 0.2·fck the ends need boundary elements. Minimum steel 0.25 % each way, in two layers if the thickness is above 200 mm", "shear stress (MPa)" to tau, "limit 0.63·√fck (MPa)" to 0.63 * sqrt(fck), "ends stress, compression (MPa)" to sMax, "ends stress, other end (MPa)" to sMin, "limit for boundary elements 0.2·fck (MPa)" to 0.2 * fck, "minimum steel each way (mm²/m of wall)" to 0.0025 * 1000 * t)
    }

    /** CV95: masonry strength (v = brick strength MPa, mortar strength MPa, wall thickness mm, effective height m, eccentricity mm, safety factor on the material). */
    fun masonry(v: List<BigDecimal>): EqResult {
        val fb = d(v, 0); val fm = d(v, 1); val t = d(v, 2); val h = d(v, 3); val e = d(v, 4); val g = d(v, 5)
        if (!MA.pos(v, 0, 1, 2, 3, 5) || e < 0) return fail("Strengths, thickness, height and safety factor above zero")
        val fk = 0.55 * fb.pow(0.7) * fm.pow(0.3)
        val lam = h * 1000 / t
        val phi = maxOf(0.1, (1 - 2 * e / t) * (if (lam <= 6) 1.0 else 1.0 - 0.025 * (lam - 6)))
        val fd = fk / g
        return out("Characteristic strength fk = 0.55·fb^0.7·fm^0.3 (the Eurocode form for clay brick with general mortar). Reduction for the slenderness and the eccentricity is a simple one (about 2.5 % per unit of slenderness over 6). Real design needs the code tables", "characteristic strength fk (MPa)" to fk, "design strength fk ÷ factor (MPa)" to fd, "slenderness (height ÷ thickness)" to lam, "reduction factor" to phi, "capacity per metre of wall (kN/m)" to fd * phi * t, "usable stress with the reduction (MPa)" to fd * phi)
    }

    /** CV96: beam depth and deflection (v = span m, width mm, depth mm, uniform service load kN/m, fck, support 1 simple 2 continuous 3 cantilever, service moment kN·m). */
    fun deflection(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val b = d(v, 1); val h = d(v, 2); val w = d(v, 3); val fck = d(v, 4); val sup = d(v, 5).toInt(); val ms = d(v, 6)
        if (!MA.pos(v, 0, 1, 2, 3, 4) || sup !in 1..3 || ms < 0) return fail("Span, size, load and fck above zero; support 1, 2 or 3")
        val ec = 5000 * sqrt(fck); val ig = b * h.pow(3) / 12
        val fr = 0.7 * sqrt(fck); val mcr = fr * ig / (h / 2) / 1e6
        val k = when (sup) { 1 -> 5.0 / 384; 2 -> 1.0 / 384; else -> 1.0 / 8 }
        val defl = k * w * (l * 1000).pow(4) / (ec * ig)
        val ratio = when (sup) { 1 -> 20.0; 2 -> 26.0; else -> 7.0 }
        val rows = arrayListOf(r("modulus Ec = 5000·√fck (MPa)", ec), r("cracking moment Mcr (kN·m)", mcr), r("depth needed by the span ÷ depth rule (mm)", l * 1000 / ratio), r("deflection with the gross section (mm)", defl), r("deflection limit, span ÷ 250 (mm)", l * 1000 / 250))
        if (ms > 0) rows += text("section at the service moment", if (ms > mcr) "cracked (moment above Mcr): the real deflection is larger, by about 1.5 to 3 times" else "uncracked")
        return EqResult(rows, "The span ÷ depth rule is the basic value (20 simple, 26 continuous, 7 cantilever) before the steel and the flange factors. Gross-section deflection is a lower limit; long-term creep and shrinkage add 2 to 3 times the instant value")
    }

    /** CV97: prestressed beam stresses (v = prestress kN, eccentricity mm, width mm, depth mm, service moment kN·m, losses %). */
    fun prestressed(v: List<BigDecimal>): EqResult {
        val p = d(v, 0) * 1000; val e = d(v, 1); val b = d(v, 2); val h = d(v, 3); val m = d(v, 4) * 1e6; val ls = d(v, 5) / 100
        if (!MA.pos(v, 0, 2, 3) || ls < 0 || ls >= 1 || m < 0) return fail("Prestress, width and depth above zero; losses below 100 %")
        val a = b * h; val z = b * h * h / 6
        val top0 = p / a - p * e / z; val bot0 = p / a + p * e / z
        val pe = p * (1 - ls)
        val topS = pe / a - pe * e / z + m / z; val botS = pe / a + pe * e / z - m / z
        return out("Rectangular section, tendon below the centre (e downward). Stresses in MPa, compression positive. Initial = prestress alone; service = after the losses and with the live moment (self weight is part of the moment). Check against the code limits (compression about 0.4 to 0.45·fck, tension about 0 to 0.5·√fck)", "initial stress, top (MPa)" to top0, "initial stress, bottom (MPa)" to bot0, "service stress, top (MPa)" to topS, "service stress, bottom (MPa)" to botS, "prestress after losses (kN)" to pe / 1000, "section modulus Z (mm³)" to z, "kern distance, h ÷ 6 (mm)" to h / 6)
    }

    /** CV98: base plate and purlin (v = column load kN, plate length mm, plate width mm, fck, fy, column projection mm, purlin span m, purlin spacing m, roof load kN/m²). */
    fun basePurlin(v: List<BigDecimal>): EqResult {
        val p = d(v, 0) * 1000; val pl = d(v, 1); val pw = d(v, 2); val fck = d(v, 3); val fy = d(v, 4); val a = d(v, 5); val ps = d(v, 6); val sp = d(v, 7); val q = d(v, 8)
        if (!MA.pos(v, 0, 1, 2, 3, 4, 5, 6, 7, 8)) return fail("All values above zero")
        val brg = 0.45 * fck; val bear = p / (pl * pw)
        val t = sqrt(2.5 * bear * a * a * 1.1 / fy)
        val w = q * sp; val m = w * ps * ps / 8
        return out("Base plate by the IS 800 style: bearing 0.45·fck, thickness t = √(2.5·w·a²·γm0/fy) for the projection a past the column. Purlin as a simple beam under a uniform load; section modulus needed Z = M ÷ (fy/1.1) for the steel to be used before any lateral buckling check", "bearing stress on the concrete (MPa)" to bear, "limit 0.45·fck (MPa)" to brg, "plate thickness needed (mm)" to t, "plate area needed (mm²)" to p / brg, "purlin load (kN/m)" to w, "purlin moment (kN·m)" to m, "purlin section modulus needed (cm³)" to m * 1e6 / (fy / 1.1) / 1000)
    }

    /** CV99: cracks and repair (v = crack width mm, crack depth mm, crack length m, patch area m², patch thickness mm, exposure 1 dry 2 wet). */
    fun crackRepair(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val dp = d(v, 1); val l = d(v, 2); val pa = d(v, 3); val pt = d(v, 4); val ex = d(v, 5).toInt()
        if (w < 0 || dp < 0 || l < 0 || pa < 0 || pt < 0 || ex !in 1..2) return fail("Values not below zero; exposure 1 dry or 2 wet")
        val lim = if (ex == 1) 0.4 else 0.3
        val cls = if (w < 0.1) "hairline: only watch it" else if (w <= lim) "within the usual limit for service: seal if it leaks or the steel is exposed" else if (w <= 1.0) "wide: seal or inject, find the cause" else "severe: ask a structural engineer before any repair"
        val vol = w * dp * l * 1000 / 1000
        return out("Crack classes: under 0.1 hairline; up to 0.4 mm (0.3 in wet exposure) the usual service limit. Epoxy volume of the crack with 25 % waste; patch with repair mortar of 2100 kg/m³. The cause (settlement, overload, shrinkage, corrosion) must be found before repair", "epoxy needed with waste (ml)" to vol * 1.25, "epoxy needed with waste (litres)" to vol * 1.25 / 1000, "repair mortar for the patch (kg)" to pa * pt / 1000 * 2100 * 1.1, "service limit for this exposure (mm)" to lim) .let { EqResult(it.rows + text("class of the crack", cls), it.note) }
    }
}
