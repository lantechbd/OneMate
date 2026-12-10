package com.lantechbd.onemate.engine

import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Advanced Civil calculators, ground and survey part (catalog CV40 to CV52, CV86 to CV88, CV104 to CV108).
 * Textbook soil mechanics and surveying; a soil report and a licensed surveyor or geotechnical engineer decide real jobs.
 */
object CivilAdvGround {
    private fun fail(n: String) = MA.fail(n)
    private fun r(l: String, d: Double) = MA.r(l, d)
    private fun text(l: String, v: String) = MA.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = MA.d(v, i)
    private fun out(note: String, vararg p: Pair<String, Double>) = MA.out(note, *p)
    private fun rad(x: Double) = x * PI / 180
    private fun deg(x: Double) = x * 180 / PI

    /** CV40: soil index properties (v = wet mass g, volume cm³, dry mass g, specific gravity Gs). */
    fun soilProps(v: List<BigDecimal>): EqResult {
        val m = d(v, 0); val vol = d(v, 1); val md = d(v, 2); val gs = d(v, 3)
        if (!MA.pos(v, 0, 1, 2, 3) || md > m) return fail("All values above zero; dry mass not above wet mass")
        val w = (m - md) / md; val rho = m / vol; val rd = md / vol
        val e = gs / rd - 1
        if (e <= 0) return fail("The dry density is above the solid density: check Gs and the volume")
        val sr = w * gs / e
        return out("Phase relations with water density 1 g/cm³: w = (M − Md)/Md, e = Gs/ρd − 1, n = e/(1 + e), S = w·Gs/e. S above 100 % means the numbers are not consistent", "water content (%)" to w * 100, "bulk density (g/cm³)" to rho, "dry density (g/cm³)" to rd, "bulk unit weight (kN/m³)" to rho * 9.81, "dry unit weight (kN/m³)" to rd * 9.81, "void ratio e" to e, "porosity (%)" to e / (1 + e) * 100, "degree of saturation (%)" to sr * 100, "saturated unit weight (kN/m³)" to (gs + e) / (1 + e) * 9.81)
    }

    /** CV41: soil classification (v = LL %, PL %, natural water content %, fines passing 75 µm %, gravel %). */
    fun classify(v: List<BigDecimal>): EqResult {
        val ll = d(v, 0); val pl = d(v, 1); val w = d(v, 2); val fines = d(v, 3); val grav = d(v, 4)
        if (ll <= 0 || pl < 0 || pl > ll || fines < 0 || fines > 100 || grav < 0 || grav + fines > 100.001) return fail("LL above zero, PL not above LL; fines and gravel within 100 % together")
        val pi = ll - pl; val aLine = 0.73 * (ll - 20)
        val rows = arrayListOf(r("plasticity index PI", pi), r("A-line PI at this LL", maxOf(aLine, 0.0)))
        val sand = 100 - fines - grav
        val sym = if (fines >= 50) {
            val hi = ll >= 50
            val plast = if (pi >= aLine && pi > 7) (if (hi) "CH" else "CL") else (if (hi) "MH" else "ML")
            "$plast, " + (if (hi) "high plasticity " else "low plasticity ") + (if (plast.startsWith("C")) "clay" else "silt")
        } else {
            val g = grav > sand; val base = if (g) "G" else "S"
            val nm = if (g) "gravel" else "sand"
            if (fines < 5) "${base}W or ${base}P, clean $nm (needs Cu and Cc to tell)"
            else if (fines <= 12) "dual symbol, $nm with 5 to 12 % fines"
            else (if (pi >= aLine && pi > 7) "${base}C, clayey $nm" else "${base}M, silty $nm")
        }
        rows += text("class (USCS style)", sym)
        if (w > 0) { val li = (w - pl) / pi.coerceAtLeast(1e-9); rows += r("liquidity index", li); rows += text("state", if (li < 0) "solid or very stiff" else if (li < 0.5) "stiff to firm" else if (li < 1) "soft" else "liquid-like") }
        rows += r("sand (%)", sand)
        return EqResult(rows, "Unified-style class from the fines, the plasticity chart (A-line PI = 0.73·(LL − 20)) and the gravel to sand ratio. Clean gravel and sand need the grading numbers Cu and Cc, so only the family is given. Water content 0 skips the liquidity index")
    }

    /** CV42: compaction (v = wet mass of soil in mould g, mould volume cm³, water content %, Gs, maximum dry density g/cm³). */
    fun compaction(v: List<BigDecimal>): EqResult {
        val m = d(v, 0); val vol = d(v, 1); val w = d(v, 2) / 100; val gs = d(v, 3); val mdd = d(v, 4)
        if (!MA.pos(v, 0, 1, 3) || w < 0 || mdd < 0) return fail("Mass, volume and Gs above zero; water content and MDD not below zero")
        val rho = m / vol; val rd = rho / (1 + w); val zav = gs / (1 + w * gs)
        val rows = arrayListOf(r("bulk density (g/cm³)", rho), r("dry density (g/cm³)", rd), r("zero air voids density at this water content (g/cm³)", zav), r("air voids (%)", (1 - rd / zav) * 100))
        if (mdd > 0) { rows += r("relative compaction (%)", rd / mdd * 100); rows += text("check, 95 %", if (rd / mdd >= 0.95) "passes" else "below 95 %: roll more or fix the water") }
        return EqResult(rows, "Dry density = bulk density ÷ (1 + w). The dry density must stay below the zero air voids line. Many specifications ask 95 % (roads 98 %) of the maximum dry density of the laboratory test. MDD 0 skips the check")
    }

    /** CV43: bearing capacity (v = c kPa, φ °, γ kN/m³, depth Df m, width B m, shape 1 strip 2 square 3 circle, factor of safety, SPT N). */
    fun bearing(v: List<BigDecimal>): EqResult {
        val c = d(v, 0); val phi = d(v, 1); val g = d(v, 2); val df = d(v, 3); val b = d(v, 4); val sh = d(v, 5).toInt(); val fs = d(v, 6); val n = d(v, 7)
        if (c < 0 || phi < 0 || phi > 45 || !MA.pos(v, 2, 4, 6) || df < 0 || sh !in 1..3) return fail("c, depth not below zero; φ 0 to 45; γ, B, factor above zero; shape 1 to 3")
        val p = rad(phi)
        val nq = exp(PI * tan(p)) * tan(PI / 4 + p / 2).pow(2)
        val nc = if (phi < 0.01) 5.14 else (nq - 1) / tan(p)
        val ng = 2 * (nq + 1) * tan(p)
        val sc = if (sh == 1) 1.0 else 1.3; val sg = when (sh) { 1 -> 1.0; 2 -> 0.8; else -> 0.6 }
        val q = g * df
        val qu = c * nc * sc + q * nq + 0.5 * g * b * ng * sg
        val rows = arrayListOf(r("Nc", nc), r("Nq", nq), r("Nγ", ng), r("ultimate bearing capacity (kPa)", qu), r("allowable, ultimate ÷ factor (kPa)", qu / fs))
        if (n > 0) {
            rows += r("friction angle from SPT N, about (degrees)", 27.1 + 0.3 * n - 0.00054 * n * n)
            rows += r("allowable for 25 mm settlement from N, Meyerhof (kPa)", if (b <= 1.2) 12 * n else 8 * n * ((b + 0.3) / b).pow(2))
        }
        return EqResult(rows, "Terzaghi form q = c·Nc·sc + γ·Df·Nq + 0.5·γ·B·Nγ·sγ with Meyerhof Nq, Vesic Nγ and shape factors 1.3 and 0.8 (square), 0.6 (circle). Water table, inclined load and depth factors are not included. SPT N 0 skips the SPT part")
    }

    /** CV44: settlement (v = Cc, e0, layer thickness m, σ0' kPa, Δσ kPa, cv m²/yr, drainage path m, q kPa, B m, E kPa, ν, influence factor). */
    fun settlement(v: List<BigDecimal>): EqResult {
        val cc = d(v, 0); val e0 = d(v, 1); val h = d(v, 2); val s0 = d(v, 3); val ds = d(v, 4); val cv = d(v, 5); val hd = d(v, 6)
        val q = d(v, 7); val b = d(v, 8); val e = d(v, 9); val nu = d(v, 10); val iw = d(v, 11)
        val rows = ArrayList<EqRow>()
        if (cc > 0 && e0 >= 0 && h > 0 && s0 > 0 && ds >= 0) {
            val sc = cc * h / (1 + e0) * log10((s0 + ds) / s0)
            rows += r("consolidation settlement, final (mm)", sc * 1000)
            if (cv > 0 && hd > 0) { rows += r("time for 90 % consolidation (years)", 0.848 * hd * hd / cv); rows += r("time for 50 % consolidation (years)", 0.197 * hd * hd / cv) }
        }
        if (q > 0 && b > 0 && e > 0 && nu in 0.0..0.5 && iw > 0) rows += r("immediate (elastic) settlement (mm)", q * b * (1 - nu * nu) * iw / e * 1000)
        if (rows.isEmpty()) return fail("Fill the clay group (Cc, e0, thickness, σ0', Δσ) or the elastic group (q, B, E, ν, Is)")
        return EqResult(rows, "Clay: S = Cc·H/(1 + e0)·log10((σ0' + Δσ)/σ0') for a normally consolidated layer, with σ0' at the middle of the layer; t90 = 0.848·Hd²/cv. Sand or stiff soil: S = q·B·(1 − ν²)·Is/E, Is about 0.8 to 1.0 for a rigid footing. A group of 0 is skipped")
    }

    /** CV45: pile capacity (v = diameter mm, length m, soil 1 clay 2 sand, cu kPa or φ °, γ' kN/m³, factor of safety, rows, columns, spacing m). */
    fun pile(v: List<BigDecimal>): EqResult {
        val dia = d(v, 0) / 1000; val l = d(v, 1); val so = d(v, 2).toInt(); val cs = d(v, 3); val g = d(v, 4); val fs = d(v, 5); val nr = d(v, 6); val nc = d(v, 7); val sp = d(v, 8)
        if (!MA.pos(v, 0, 1, 3, 5) || so !in 1..2 || g <= 0 || nr < 1 || nc < 1) return fail("Diameter, length, soil strength, γ' and factor above zero; soil 1 or 2; rows and columns at least 1")
        val ab = PI * dia * dia / 4; val per = PI * dia
        val qs: Double; val qb: Double
        if (so == 1) { val alpha = if (cs <= 25) 1.0 else if (cs >= 70) 0.5 else 1.0 - (cs - 25) / 90; qs = alpha * cs * per * l; qb = 9 * cs * ab }
        else { val p = rad(cs); val lc = minOf(l, 15 * dia * 1.0 + 0.0).coerceAtLeast(1.0); val sv = g * lc; val svTip = sv
            qs = 0.8 * tan(0.75 * p) * (g * minOf(l, lc) / 2) * per * minOf(l, lc) + 0.8 * tan(0.75 * p) * svTip * per * maxOf(0.0, l - lc)
            val nq = exp(PI * tan(p)) * tan(PI / 4 + p / 2).pow(2); qb = minOf(svTip * nq * 0.5, 10000.0) * ab }
        val tot = qs + qb
        val rows = arrayListOf(r("skin friction (kN)", qs), r("end bearing (kN)", qb), r("ultimate capacity (kN)", tot), r("allowable capacity, ÷ factor (kN)", tot / fs))
        val n = nr * nc
        if (n > 1 && sp > 0) {
            val th = deg(atan(dia / sp)); val eff = 1 - th * ((nr - 1) * nc + (nc - 1) * nr) / (90 * nr * nc)
            rows += r("group efficiency, Converse-Labarre", eff.coerceIn(0.0, 1.0)); rows += r("allowable group load (kN)", tot / fs * n * eff.coerceIn(0.0, 1.0))
            rows += text("spacing check, at least 3 diameters", if (sp >= 3 * dia) "ok" else "too close")
        }
        return EqResult(rows, "Clay: α-method with α from 1.0 (soft) down to 0.5 (stiff), end bearing 9·cu. Sand: skin friction from K·σv'·tanδ (K 0.8, δ = 0.75φ) with σv' limited below 15 diameters, end bearing from Nq cut to half. Only a pile load test or the soil report fixes the real capacity")
    }

    /** CV46: lateral earth pressure (v = φ °, γ kN/m³, wall height m, c kPa, surcharge kPa). */
    fun earthPressure(v: List<BigDecimal>): EqResult {
        val phi = rad(d(v, 0)); val g = d(v, 1); val h = d(v, 2); val c = d(v, 3); val q = d(v, 4)
        if (d(v, 0) < 0 || d(v, 0) > 45 || !MA.pos(v, 1, 2) || c < 0 || q < 0) return fail("φ 0 to 45; γ and height above zero; c and surcharge not below zero")
        val ka = (1 - sin(phi)) / (1 + sin(phi)); val kp = 1 / ka; val k0 = 1 - sin(phi)
        val zc = if (c > 0) 2 * c / (g * sqrt(ka)) else 0.0
        val pa = 0.5 * ka * g * h * h + ka * q * h - 2 * c * sqrt(ka) * h + (if (c > 0) 2 * c * c / g else 0.0)
        val rows = arrayListOf(r("Ka (active)", ka), r("Kp (passive)", kp), r("K0 (at rest)", k0), r("active thrust (kN/m)", maxOf(pa, 0.0)), r("at rest thrust (kN/m)", 0.5 * k0 * g * h * h + k0 * q * h), r("passive thrust, same height (kN/m)", 0.5 * kp * g * h * h + 2 * c * sqrt(kp) * h + kp * q * h))
        if (c > 0) rows += r("depth of the tension crack (m)", zc)
        rows += r("active thrust acts above the base (m), no cohesion", if (q == 0.0) h / 3 else h * (h * ka * g / 6 + ka * q / 2) / (ka * g * h / 2 + ka * q))
        return EqResult(rows, "Rankine theory for a vertical smooth wall and a level, dry backfill. Cohesion cuts the active thrust and opens a tension crack of depth 2c/(γ·√Ka). Water behind the wall roughly doubles the load: always drain it")
    }

    /** CV47: levelling book (v = RL of the benchmark m, BS1, IS1, FS1, BS2, FS2, known RL of the end point, distance km). */
    fun levelling(v: List<BigDecimal>): EqResult {
        val rl = d(v, 0); val bs1 = d(v, 1); val is1 = d(v, 2); val fs1 = d(v, 3); val bs2 = d(v, 4); val fs2 = d(v, 5); val known = d(v, 6); val km = d(v, 7)
        val hi1 = rl + bs1; val rlIs = hi1 - is1; val rlTp = hi1 - fs1; val hi2 = rlTp + bs2; val rlEnd = hi2 - fs2
        val rows = arrayListOf(r("height of instrument 1", hi1), r("RL of the intermediate point", rlIs), r("RL of the turning point", rlTp), r("height of instrument 2", hi2), r("RL of the end point", rlEnd), r("arithmetic check: ΣBS − ΣFS", bs1 + bs2 - fs1 - fs2), r("last RL − first RL (must be the same)", rlEnd - rl))
        if (known != 0.0) { val e = rlEnd - known; rows += r("closing error (m)", e); if (km > 0) { rows += r("allowable, ordinary 24·√K (mm)", 24 * sqrt(km)); rows += r("allowable, precise 12·√K (mm)", 12 * sqrt(km)); rows += text("accuracy", if (abs(e) * 1000 <= 12 * sqrt(km)) "within precise levelling" else if (abs(e) * 1000 <= 24 * sqrt(km)) "within ordinary levelling" else "above the allowable error: repeat the run") } }
        return EqResult(rows, "Height-of-instrument method: HI = RL + BS, RL = HI − IS or FS. The arithmetic check ΣBS − ΣFS = last RL − first RL must tie. A known end RL of 0 skips the closing error")
    }

    /** CV48: closed traverse of four legs (v = four lengths m and four whole circle bearings degrees). */
    fun traverse(v: List<BigDecimal>): EqResult {
        val ls = (0..3).map { d(v, it) }; val bs = (4..7).map { d(v, it) }
        if (ls.any { it <= 0 } || bs.any { it < 0 || it >= 360 }) return fail("Lengths above zero; bearings 0 to under 360")
        val dn = (0..3).map { ls[it] * cos(rad(bs[it])) }; val de = (0..3).map { ls[it] * sin(rad(bs[it])) }
        val sn = dn.sum(); val se = de.sum(); val per = ls.sum(); val err = sqrt(sn * sn + se * se)
        val cn = (0..3).map { -sn * ls[it] / per }; val ce = (0..3).map { -se * ls[it] / per }
        val adn = (0..3).map { dn[it] + cn[it] }; val ade = (0..3).map { de[it] + ce[it] }
        val xs = doubleArrayOf(0.0, 0.0, 0.0, 0.0); val ys = doubleArrayOf(0.0, 0.0, 0.0, 0.0)
        for (i in 1..3) { ys[i] = ys[i - 1] + adn[i - 1]; xs[i] = xs[i - 1] + ade[i - 1] }
        var a2 = 0.0; for (i in 0..3) { val j = (i + 1) % 4; a2 += xs[i] * ys[j] - xs[j] * ys[i] }
        val rows = arrayListOf(r("sum of latitudes ΣN (m)", sn), r("sum of departures ΣE (m)", se), r("closing error (m)", err), r("perimeter (m)", per), text("precision", if (err < 1e-9) "perfect closure" else "1 in " + ModeFmt.num(per / err, 4)), r("area after the Bowditch correction (m²)", abs(a2) / 2), r("area in decimals", abs(a2) / 2 / 40.4686), r("corrected latitude of leg 4 (m)", adn[3]), r("corrected departure of leg 4 (m)", ade[3]))
        return EqResult(rows, "Latitude = L·cos(bearing), departure = L·sin(bearing). Bowditch rule shares the misclosure over the legs by length. A typical land survey wants 1 in 5000 or better; if it is worse, measure again")
    }

    /** CV49: simple circular curve (v = radius m, deflection angle °, chainage of the PI m). */
    fun curve(v: List<BigDecimal>): EqResult {
        val rr = d(v, 0); val dl = d(v, 1); val pi = d(v, 2)
        if (rr <= 0 || dl <= 0 || dl >= 180 || pi < 0) return fail("Radius above zero; deflection angle between 0 and 180")
        val a = rad(dl); val t = rr * tan(a / 2); val len = rr * a
        return out("Tangent T = R·tan(Δ/2), length L = R·Δ, long chord = 2R·sin(Δ/2), external E = R·(sec(Δ/2) − 1), middle ordinate M = R·(1 − cos(Δ/2)). Chainages follow from the PI chainage", "tangent length (m)" to t, "curve length (m)" to len, "long chord (m)" to 2 * rr * sin(a / 2), "external distance (m)" to rr * (1 / cos(a / 2) - 1), "middle ordinate (m)" to rr * (1 - cos(a / 2)), "chainage of the start PC (m)" to pi - t, "chainage of the end PT (m)" to pi - t + len, "degree of curve, 30 m arc" to 30 * 180 / (PI * rr), "deflection angle per 20 m chord (degrees)" to deg(2 * Math.asin(20 / (2 * rr))) / 2)
    }

    /** CV50: area and volume from offsets and sections (v = interval m, five offsets m, end area 1, middle area, end area 2 m², length m). */
    fun areaVolume(v: List<BigDecimal>): EqResult {
        val h = d(v, 0); val o = (1..5).map { d(v, it) }; val a1 = d(v, 6); val am = d(v, 7); val a2 = d(v, 8); val l = d(v, 9)
        if (h <= 0 || o.any { it < 0 } || a1 < 0 || am < 0 || a2 < 0 || l < 0) return fail("Interval above zero; other values not below zero")
        val trap = h * ((o[0] + o[4]) / 2 + o[1] + o[2] + o[3])
        val simp = h / 3 * (o[0] + 4 * o[1] + 2 * o[2] + 4 * o[3] + o[4])
        return out("Offsets at equal intervals from a base line. Trapezoidal rule and Simpson's rule (five offsets, four strips). Volume of a road or canal length by end areas and by the prismoidal formula; the prismoidal is the more exact one", "area, trapezoidal (m²)" to trap, "area, Simpson (m²)" to simp, "area, Simpson in decimals" to simp / 40.4686, "volume by end areas (m³)" to (a1 + a2) / 2 * l, "volume by prismoidal formula (m³)" to l / 6 * (a1 + 4 * am + a2), "difference of the two volumes (m³)" to (a1 + a2) / 2 * l - l / 6 * (a1 + 4 * am + a2))
    }

    /** CV51: distance, bearing and height (v = E1, N1, E2, N2 m, vertical angle °, instrument height m). */
    fun distBearing(v: List<BigDecimal>): EqResult {
        val e1 = d(v, 0); val n1 = d(v, 1); val e2 = d(v, 2); val n2 = d(v, 3); val va = d(v, 4); val ih = d(v, 5)
        val de = e2 - e1; val dn = n2 - n1; val dist = sqrt(de * de + dn * dn)
        if (dist <= 0) return fail("The two points are the same")
        val br = (deg(atan2(de, dn)) + 360) % 360
        val quad = when { br <= 90 -> "N ${ModeFmt.num(br, 6)}° E"; br <= 180 -> "S ${ModeFmt.num(180 - br, 6)}° E"; br <= 270 -> "S ${ModeFmt.num(br - 180, 6)}° W"; else -> "N ${ModeFmt.num(360 - br, 6)}° W" }
        val rows = arrayListOf(r("horizontal distance (m)", dist), r("whole circle bearing (degrees)", br), text("quadrant (reduced) bearing", quad), r("back bearing (degrees)", (br + 180) % 360), r("difference in E (m)", de), r("difference in N (m)", dn))
        if (va != 0.0) { rows += r("height above the instrument line (m)", dist * tan(rad(va))); rows += r("height of the target above the ground, with instrument height (m)", dist * tan(rad(va)) + ih); rows += r("slope distance (m)", dist / cos(rad(va))) }
        return EqResult(rows, "Distance and bearing from two coordinate pairs (E east, N north, bearing from the north clockwise). With a vertical angle, height = D·tan(angle) + instrument height. Angle 0 skips the height")
    }

    /** CV52: slope from a tilt angle (v = angle °, length m). */
    fun tilt(v: List<BigDecimal>): EqResult {
        val a = d(v, 0); val l = d(v, 1)
        if (a < 0 || a >= 90 || l <= 0) return fail("Angle 0 to under 90; length above zero")
        val t = tan(rad(a))
        return out("Type the angle shown by a phone level or an inclinometer. This page does the arithmetic only, it does not read the sensor", "slope (%)" to t * 100, "rise per 100 m run" to t * 100, "rise over the length (m)" to l * sin(rad(a)), "run over the length (m)" to l * cos(rad(a)), "ratio 1 in" to if (t > 0) 1 / t else 0.0, "roof pitch (rise per 12)" to t * 12)
    }

    /** CV86: map scale and chain (v = length on the map mm, area on the map cm², scale denominator, Gunter chains). */
    fun mapScale(v: List<BigDecimal>): EqResult {
        val lm = d(v, 0); val am = d(v, 1); val sc = d(v, 2); val ch = d(v, 3)
        if (sc <= 0 || lm < 0 || am < 0 || ch < 0) return fail("Scale above zero; others not below zero")
        val ground = lm * sc / 1000; val area = am * sc * sc / 10000
        val rows = arrayListOf(r("ground length (m)", ground), r("ground length (feet)", ground / 0.3048), r("ground length (Gunter chains of 66 ft)", ground / 20.1168), r("ground area (m²)", area), r("ground area in decimals", area / 40.4686), r("ground area in katha (720 ft²)", area / 66.8902), r("ground area in bigha (20 katha)", area / 66.8902 / 20), r("ground area in acres", area / 4046.856))
        if (ch > 0) rows += r("chains converted to metres", ch * 20.1168)
        rows += r("scale 1 inch = how many feet", sc / 12)
        return EqResult(rows, "Ground = map × scale. Old cadastral (mouza) maps are often 16 inches to the mile (1 : 3960) or 1 inch to 4 chains. 1 decimal = 435.6 ft² = 40.4686 m², 1 katha = 720 ft², 1 bigha = 20 katha (the value of the katha differs by district: check the local record). Chains 0 skips that row")
    }

    /** CV87: latitude and longitude to UTM (v = latitude °, longitude °). */
    fun utm(v: List<BigDecimal>): EqResult {
        val lat = d(v, 0); val lon = d(v, 1)
        if (lat < -80 || lat > 84 || lon < -180 || lon > 180) return fail("Latitude −80 to 84; longitude −180 to 180")
        val a = 6378137.0; val f = 1 / 298.257223563; val e2 = f * (2 - f); val ep2 = e2 / (1 - e2); val k0 = 0.9996
        val zone = floor((lon + 180) / 6).toInt() + 1; val lon0 = rad((zone - 1) * 6 - 180 + 3.0)
        val p = rad(lat); val nn = a / sqrt(1 - e2 * sin(p).pow(2)); val t = tan(p).pow(2); val c = ep2 * cos(p).pow(2); val aa = (rad(lon) - lon0) * cos(p)
        val m = a * ((1 - e2 / 4 - 3 * e2 * e2 / 64 - 5 * e2.pow(3) / 256) * p - (3 * e2 / 8 + 3 * e2 * e2 / 32 + 45 * e2.pow(3) / 1024) * sin(2 * p) + (15 * e2 * e2 / 256 + 45 * e2.pow(3) / 1024) * sin(4 * p) - 35 * e2.pow(3) / 3072 * sin(6 * p))
        val e = k0 * nn * (aa + (1 - t + c) * aa.pow(3) / 6 + (5 - 18 * t + t * t + 72 * c - 58 * ep2) * aa.pow(5) / 120) + 500000
        var n = k0 * (m + nn * tan(p) * (aa * aa / 2 + (5 - t + 9 * c + 4 * c * c) * aa.pow(4) / 24 + (61 - 58 * t + t * t + 600 * c - 330 * ep2) * aa.pow(6) / 720))
        if (lat < 0) n += 10000000
        val band = "CDEFGHJKLMNPQRSTUVWX"[((lat + 80) / 8).toInt().coerceIn(0, 19)]
        return EqResult(listOf(text("zone", "$zone$band"), r("easting (m)", e), r("northing (m)", n), r("central meridian (degrees)", deg(lon0))), "WGS84 ellipsoid, transverse Mercator series (Snyder). Accurate to about a metre or better inside the zone. Bangladesh falls in zones 45 and 46")
    }

    /** CV88: tacheometry stadia (v = upper hair, middle hair, lower hair m, vertical angle °, multiplying constant K, additive constant C, station RL m, instrument height m). */
    fun tacheometry(v: List<BigDecimal>): EqResult {
        val up = d(v, 0); val mid = d(v, 1); val lo = d(v, 2); val a = rad(d(v, 3)); val k = d(v, 4); val c = d(v, 5); val rl = d(v, 6); val ih = d(v, 7)
        val s = up - lo
        if (s <= 0 || k <= 0 || mid < lo || mid > up) return fail("Hair readings must be upper > middle > lower; K above zero")
        val h = k * s * cos(a).pow(2) + c * cos(a)
        val vv = k * s * sin(2 * a) / 2 + c * sin(a)
        return out("Inclined sight with a staff held upright: D = K·s·cos²θ + C·cosθ, V = K·s·sin2θ/2 + C·sinθ (s = stadia interval). Modern instruments have C = 0 and K = 100. RL of the staff point = RL of the station + instrument height + V − middle hair", "stadia interval s (m)" to s, "horizontal distance (m)" to h, "vertical component V (m)" to vv, "RL of the staff point (m)" to rl + ih + vv - mid, "check: (upper + lower) ÷ 2 − middle" to (up + lo) / 2 - mid)
    }

    /** CV104: rational method and runoff (v = coefficient C, catchment ha, intensity mm/h, flow length m, slope m/m, storm depth mm, curve number). */
    fun hydrology(v: List<BigDecimal>): EqResult {
        val c = d(v, 0); val a = d(v, 1); val i = d(v, 2); val l = d(v, 3); val s = d(v, 4); val p = d(v, 5); val cn = d(v, 6)
        val rows = ArrayList<EqRow>()
        if (c in 0.0..1.0 && c > 0 && a > 0 && i > 0) { rows += r("peak flow, rational Q = C·i·A/360 (m³/s)", c * i * a / 360); rows += r("peak flow (litres per second)", c * i * a / 360 * 1000) }
        if (l > 0 && s > 0) rows += r("time of concentration, Kirpich (minutes)", 0.0195 * l.pow(0.77) * s.pow(-0.385))
        if (p > 0 && cn in 30.0..100.0) { val sm = 25400 / cn - 254; val ia = 0.2 * sm; val q = if (p > ia) (p - ia).pow(2) / (p - ia + sm) else 0.0; rows += r("storage S (mm)", sm); rows += r("runoff depth, SCS (mm)", q); rows += r("runoff ÷ rainfall (%)", q / p * 100); if (a > 0) rows += r("runoff volume over the catchment (m³)", q / 1000 * a * 10000) }
        if (rows.isEmpty()) return fail("Fill the rational group (C, area, intensity), the time group (length, slope) or the SCS group (storm, curve number)")
        return EqResult(rows, "Rational method for small catchments (up to about 50 ha): the rain intensity must be for a duration equal to the time of concentration. Kirpich: tc = 0.0195·L^0.77·S^−0.385. SCS: Ia = 0.2·S and Q = (P − Ia)²/(P − Ia + S). A group of 0 is skipped")
    }

    /** CV105: tube well and groundwater (v = K m/day, aquifer thickness m, drawdown m, well radius m, radius of influence m, motor efficiency %, lift m). */
    fun tubeWell(v: List<BigDecimal>): EqResult {
        val k = d(v, 0); val b = d(v, 1); val s = d(v, 2); val rw = d(v, 3); val ri = d(v, 4); val ef = d(v, 5); val lift = d(v, 6)
        if (!MA.pos(v, 0, 1, 2, 3) || ri < 0 || ef < 0 || ef > 100 || lift < 0) return fail("K, thickness, drawdown and radius above zero")
        val rin = if (ri > 0) ri else 3000 * s * sqrt(k / 86400)
        if (rin <= rw) return fail("The radius of influence is not above the well radius")
        val q = 2 * PI * k * b * s / ln(rin / rw)
        val rows = arrayListOf(r("transmissivity T = K·b (m²/day)", k * b), r("radius of influence used (m)", rin), r("yield, confined aquifer (m³/day)", q), r("yield (m³/hour)", q / 24), r("yield (litres per second)", q / 86.4), r("specific capacity (m³/day per m)", q / s))
        if (ef > 0 && lift > 0) rows += r("pump power at this lift (kW)", 9.81 * (q / 86400) * (lift + s) / (ef / 100))
        return EqResult(rows, "Thiem equation for a confined aquifer, Q = 2π·K·b·s / ln(R/r). Radius of influence 0 uses Sichardt's R = 3000·s·√K (K in m/s). An unconfined aquifer gives a smaller yield: run a pumping test. Efficiency or lift 0 skips the power")
    }

    /** CV106: seepage and piping (v = K m/s, head m, flow channels, equipotential drops, length m, Gs, void ratio e, exit gradient). */
    fun seepage(v: List<BigDecimal>): EqResult {
        val k = d(v, 0); val h = d(v, 1); val nf = d(v, 2); val nd = d(v, 3); val l = d(v, 4); val gs = d(v, 5); val e = d(v, 6); val ie = d(v, 7)
        if (!MA.pos(v, 0, 1, 2, 3, 4, 5) || e < 0 || ie < 0) return fail("K, head, Nf, Nd, length and Gs above zero")
        val q = k * h * nf / nd
        val icr = (gs - 1) / (1 + e)
        val rows = arrayListOf(r("seepage per metre of length (m³/s per m)", q), r("seepage over the length (m³/s)", q * l), r("seepage over the length (m³/day)", q * l * 86400), r("critical gradient (Gs − 1)/(1 + e)", icr))
        if (ie > 0) { rows += r("factor of safety against piping", icr / ie); rows += text("piping check, 3 to 4 wanted", if (icr / ie >= 3) "ok" else "low: lengthen the path or add a filter") }
        return EqResult(rows, "Flow net: q = K·H·Nf/Nd. Piping starts when the exit gradient reaches the critical gradient. Exit gradient 0 skips the check. Lacey/Bligh creep length is a second check for weirs")
    }

    /** CV107: infinite slope (v = slope angle °, φ °, c kPa, γ kN/m³, depth of the slip m, pore pressure ratio ru). */
    fun slope(v: List<BigDecimal>): EqResult {
        val b = rad(d(v, 0)); val phi = rad(d(v, 1)); val c = d(v, 2); val g = d(v, 3); val z = d(v, 4); val ru = d(v, 5)
        if (d(v, 0) <= 0 || d(v, 0) >= 90 || d(v, 1) < 0 || c < 0 || !MA.pos(v, 3, 4) || ru < 0 || ru > 1) return fail("Angle 0 to 90; φ, c not below zero; γ and depth above zero; ru 0 to 1")
        val sig = g * z * cos(b).pow(2); val u = ru * g * z
        val tau = g * z * sin(b) * cos(b)
        val fs = (c + (sig - u) * tan(phi)) / tau
        return out("Infinite slope with a parallel slip plane: FS = [c + (γ·z·cos²β − u)·tanφ] / (γ·z·sinβ·cosβ), u = ru·γ·z. 1.3 to 1.5 is a common wanted value. A real slope needs a circular or wedge analysis", "factor of safety" to fs, "factor of safety, dry, ru = 0" to (c + sig * tan(phi)) / tau, "normal stress on the plane (kPa)" to sig, "shear stress on the plane (kPa)" to tau, "steepest dry cohesionless slope = φ (degrees)" to deg(phi))
    }

    /** CV108: ground improvement (v = clay thickness m, cv m²/yr, ch m²/yr, wanted consolidation %, drain diameter m, drain spacing m, pattern 1 triangle 2 square, stone column diameter m, stone column spacing m). */
    fun improvement(v: List<BigDecimal>): EqResult {
        val h = d(v, 0); val cv = d(v, 1); val ch = d(v, 2); val u = d(v, 3) / 100; val dw = d(v, 4); val sp = d(v, 5); val pat = d(v, 6).toInt(); val sc = d(v, 7); val ss = d(v, 8)
        val rows = ArrayList<EqRow>()
        if (h > 0 && cv > 0 && u > 0 && u < 1) { val tv = if (u < 0.6) PI / 4 * u * u else -0.933 * log10(1 - u) - 0.085; rows += r("time without drains, one-way drainage (years)", tv * h * h / cv); rows += r("time without drains, two-way (years)", tv * (h / 2).pow(2) / cv) }
        if (dw > 0 && sp > dw && ch > 0 && u > 0 && u < 1) { val de = if (pat == 1) 1.05 * sp else 1.13 * sp; val n = de / dw; val t = de * de / (8 * ch) * (ln(n) - 0.75) * ln(1 / (1 - u)); rows += r("equivalent drain cell diameter (m)", de); rows += r("n = de/dw", n); rows += r("time with vertical drains, radial flow (years)", t) }
        if (sc > 0 && ss > sc) { val ar = PI * sc * sc / 4 / (if (pat == 1) 0.866 * ss * ss else ss * ss); rows += r("area replacement ratio of stone columns (%)", ar * 100) }
        if (rows.isEmpty()) return fail("Fill the preloading group (thickness, cv, %), the drain group or the stone column group")
        return EqResult(rows, "Preloading time t = Tv·H²/cv. Vertical drains (Barron, no smear): t = de²/(8·ch)·(ln n − 0.75)·ln(1/(1 − U)). Stone column area ratio = column area ÷ cell area. The drains work in the radial direction and are usually much faster. A group of 0 is skipped")
    }
}
