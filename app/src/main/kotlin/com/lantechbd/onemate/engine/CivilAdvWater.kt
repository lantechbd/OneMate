package com.lantechbd.onemate.engine

import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Advanced Civil calculators, road, water, bridge and building-services part (catalog CV53 to CV63, CV100 to CV103,
 * CV109 to CV116). Textbook formulas with stated simplifications; local codes and a licensed engineer decide real jobs.
 */
object CivilAdvWater {
    private fun fail(n: String) = MA.fail(n)
    private fun r(l: String, d: Double) = MA.r(l, d)
    private fun text(l: String, v: String) = MA.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = MA.d(v, i)
    private fun out(note: String, vararg p: Pair<String, Double>) = MA.out(note, *p)
    private val PIPES_MM = listOf(15.0, 20.0, 25.0, 32.0, 40.0, 50.0, 65.0, 80.0, 100.0, 125.0, 150.0, 200.0, 250.0, 300.0)
    private val CULVERT_MM = listOf(300.0, 450.0, 600.0, 750.0, 900.0, 1050.0, 1200.0, 1500.0, 1800.0, 2100.0, 2400.0)

    /** CV53: road geometry (v = design speed km/h, reaction time s, friction f, grade %, max superelevation e, side friction, grade change A %). */
    fun roadGeometry(v: List<BigDecimal>): EqResult {
        val vk = d(v, 0); val t = d(v, 1); val f = d(v, 2); val g = d(v, 3) / 100; val e = d(v, 4); val fs = d(v, 5); val a = d(v, 6)
        if (!MA.pos(v, 0, 1, 2) || e < 0 || fs < 0 || f + g <= 0 || a < 0) return fail("Speed, time and friction above zero; e, side friction, A not below zero; f plus grade above zero")
        val ssd = 0.278 * vk * t + vk * vk / (254 * (f + g))
        val rmin = vk * vk / (127 * (e + fs))
        val rows = arrayListOf(r("stopping sight distance (m)", ssd), r("minimum curve radius (m)", rmin))
        if (a > 0) { rows += r("crest curve length (m), h1 1.08 and h2 0.6", if (ssd < a * ssd * ssd / 658) a * ssd * ssd / 658 else maxOf(2 * ssd - 658 / a, a * ssd * ssd / 658)); rows += r("sag curve length (m), headlight 0.6 m and 1°", if (a * ssd * ssd / (120 + 3.5 * ssd) < ssd) maxOf(2 * ssd - (120 + 3.5 * ssd) / a, 0.0) else a * ssd * ssd / (120 + 3.5 * ssd)); rows += r("rate K for a crest curve", ssd * ssd / 658) }
        return EqResult(rows, "SSD = 0.278·V·t + V²/(254·(f ± G)); Rmin = V²/(127·(e + f)). Curve lengths use the AASHTO form with A the algebraic difference of grades in %. Use the values of your road authority (RHD, AASHTO) for design")
    }

    /** CV54: flexible pavement thickness (v = design ESAL, subgrade CBR %, reliability ZR, standard deviation, loss of serviceability, surface a1, base a2, subbase a3, surface thickness mm, base thickness mm). */
    fun pavement(v: List<BigDecimal>): EqResult {
        val w18 = d(v, 0); val cbr = d(v, 1); val zr = d(v, 2); val so = d(v, 3); val dpsi = d(v, 4); val a1 = d(v, 5); val a2 = d(v, 6); val a3 = d(v, 7); val d1 = d(v, 8) / 25.4; val d2 = d(v, 9) / 25.4
        if (!MA.pos(v, 0, 1, 3, 4, 5, 6, 7) || d1 < 0 || d2 < 0 || zr > 0) return fail("ESAL, CBR, S0, loss, a1, a2, a3 above zero; ZR zero or negative")
        val mr = 1500 * cbr
        fun f(sn: Double) = zr * so + 9.36 * log10(sn + 1) - 0.20 + log10(dpsi / (4.2 - 1.5)) / (0.40 + 1094 / (sn + 1).pow(5.19)) + 2.32 * log10(mr) - 8.07 - log10(w18)
        var lo = 0.5; var hi = 15.0
        if (f(hi) < 0) return fail("The traffic is too heavy for this subgrade by this equation (SN above 15): improve the subgrade")
        repeat(80) { val m = (lo + hi) / 2; if (f(m) < 0) lo = m else hi = m }
        val sn = hi
        val d3 = (sn - a1 * d1 - a2 * d2) / a3
        val rows = arrayListOf(r("subgrade resilient modulus MR = 1500·CBR (psi)", mr), r("required structural number SN", sn), r("surface contribution (SN)", a1 * d1), r("base contribution (SN)", a2 * d2))
        if (d3 <= 0) rows += text("subbase", "not needed: the surface and base already give the SN") else rows += r("subbase thickness needed (mm)", ceil(d3 * 25.4 / 10) * 10)
        return EqResult(rows, "AASHTO 1993 flexible pavement equation solved for SN, then SN = a1·D1 + a2·D2 + a3·D3 (D in inches, no drainage factors). Typical: ZR −1.282 for 90 % reliability, S0 0.45, loss 2.0, a1 0.44, a2 0.14, a3 0.11 per inch. ESAL is the 18 kip equivalent axle loads over the life. For a road of the Roads and Highways Department use its manual")
    }

    /** CV55: bituminous work and brick soling (v = length m, width m, layer thickness mm, density t/m³, bitumen %, tack coat L/m², brick length mm, brick width mm, sand bed mm). */
    fun bitumen(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val w = d(v, 1); val t = d(v, 2); val dn = d(v, 3); val bp = d(v, 4); val tack = d(v, 5); val bl = d(v, 6); val bw = d(v, 7); val sand = d(v, 8)
        if (!MA.pos(v, 0, 1, 2, 3, 4) || tack < 0 || bl < 0 || bw < 0 || sand < 0) return fail("Length, width, thickness, density and bitumen % above zero")
        val a = l * w; val mass = a * t / 1000 * dn
        val rows = arrayListOf(r("area (m²)", a), r("mixture needed (tonnes)", mass), r("bitumen in the mix (tonnes)", mass * bp / 100), r("aggregate in the mix (tonnes)", mass * (1 - bp / 100)), r("tack coat (litres)", a * tack))
        if (bl > 0 && bw > 0) { rows += r("bricks flat-laid per m²", 1e6 / ((bl + 10) * (bw + 10))); rows += r("bricks for the area, with 5 % breakage", ceil(a * 1e6 / ((bl + 10) * (bw + 10)) * 1.05)); rows += r("sand for the bed (m³)", a * sand / 1000 * 1.1) }
        return EqResult(rows, "Mass = area × thickness × compacted density (about 2.3 t/m³); bitumen content 4 to 6 % by mixture mass. Tack coat 0.2 to 0.5 L/m². Bricks are counted flat with a 10 mm joint; brick size 0 skips the soling")
    }

    /** CV56: traffic signal and flow (v = flow 1 veh/h, saturation 1 veh/h, flow 2, saturation 2, lost time per phase s, free speed km/h, jam density veh/km). */
    fun traffic(v: List<BigDecimal>): EqResult {
        val q1 = d(v, 0); val s1 = d(v, 1); val q2 = d(v, 2); val s2 = d(v, 3); val lt = d(v, 4); val vf = d(v, 5); val kj = d(v, 6)
        if (!MA.pos(v, 1, 3, 5, 6) || q1 < 0 || q2 < 0 || lt < 0) return fail("Saturation flows, speed and jam density above zero; flows not below zero")
        val y1 = q1 / s1; val y2 = q2 / s2; val y = y1 + y2
        if (y >= 1) return fail("The sum of flow ratios is 1 or more: the junction is over capacity, add lanes")
        val l = 2 * lt; val c = (1.5 * l + 5) / (1 - y)
        val ge = c - l
        return out("Webster two-phase signal: optimum cycle C = (1.5·L + 5)/(1 − Y), effective green shared by the flow ratios. Greenshields speed-density model: capacity = vf·kj/4 at half the free speed", "flow ratio phase 1" to y1, "flow ratio phase 2" to y2, "sum of flow ratios Y" to y, "optimum cycle (s)" to c, "effective green, phase 1 (s)" to if (y > 0) ge * y1 / y else ge / 2, "effective green, phase 2 (s)" to if (y > 0) ge * y2 / y else ge / 2, "road capacity, Greenshields (veh/h per lane)" to vf * kj / 4, "speed at capacity (km/h)" to vf / 2, "density at capacity (veh/km)" to kj / 2)
    }

    /** CV57: pipe flow, Hazen-Williams (v = flow L/s, diameter mm, length m, C, minor loss sum K). */
    fun pipeFlow(v: List<BigDecimal>): EqResult {
        val q = d(v, 0) / 1000; val dm = d(v, 1) / 1000; val l = d(v, 2); val c = d(v, 3); val k = d(v, 4)
        if (!MA.pos(v, 0, 1, 2, 3) || k < 0) return fail("Flow, diameter, length and C above zero")
        val vel = q / (PI * dm * dm / 4); val hf = 10.67 * l * q.pow(1.852) / (c.pow(1.852) * dm.pow(4.87)); val hm = k * vel * vel / (2 * 9.81)
        val dneed = sqrt(4 * q / (PI * 1.5))
        return out("Hazen-Williams: hf = 10.67·L·Q^1.852/(C^1.852·D^4.87) (SI). C: new plastic 140 to 150, cast iron 100 to 130, old steel 80 to 100. Pipe size from the velocity of 1.5 m/s (usual 0.6 to 3 m/s)", "velocity (m/s)" to vel, "friction loss (m)" to hf, "friction loss per 100 m (m)" to hf / l * 100, "minor losses (m)" to hm, "total head loss (m)" to hf + hm, "total head loss (kPa)" to (hf + hm) * 9.81, "diameter for 1.5 m/s (mm)" to dneed * 1000)
    }

    private fun trapezoidDepth(q: Double, n: Double, s: Double, b: Double, z: Double): Double {
        fun f(y: Double): Double { val a = (b + z * y) * y; val p = b + 2 * y * sqrt(1 + z * z); return a * (a / p).pow(2.0 / 3) * sqrt(s) / n - q }
        var lo = 1e-4; var hi = 50.0
        if (f(hi) < 0) return -1.0
        repeat(80) { val m = (lo + hi) / 2; if (f(m) < 0) lo = m else hi = m }
        return hi
    }

    /** CV58: open channel design (v = flow m³/s, Manning n, slope m/m, bottom width m, side slope z). */
    fun channel(v: List<BigDecimal>): EqResult {
        val q = d(v, 0); val n = d(v, 1); val s = d(v, 2); val b = d(v, 3); val z = d(v, 4)
        if (!MA.pos(v, 0, 1, 2, 3) || z < 0) return fail("Flow, n, slope and width above zero; side slope not below zero")
        val y = trapezoidDepth(q, n, s, b, z)
        if (y < 0) return fail("The channel is too small for this flow (depth above 50 m)")
        val a = (b + z * y) * y; val t = b + 2 * z * y; val vel = q / a
        var lo = 1e-4; var hi = 50.0
        repeat(80) { val m = (lo + hi) / 2; val aa = (b + z * m) * m; val tt = b + 2 * z * m; if (q * q * tt / (9.81 * aa.pow(3)) > 1) lo = m else hi = m }
        val fr = vel / sqrt(9.81 * a / t)
        return out("Manning's equation solved for the normal depth of a trapezoidal channel. Froude below 1 is subcritical (tranquil), above 1 is supercritical (steep, erosive). Freeboard 20 to 30 % of the depth is common. Typical n: concrete 0.013, earth 0.025, grassed 0.03", "normal depth (m)" to y, "flow area (m²)" to a, "velocity (m/s)" to vel, "top width (m)" to t, "Froude number" to fr, "critical depth (m)" to hi, "freeboard, 25 % (m)" to y * 0.25, "total depth of the channel (m)" to y * 1.25, "specific energy (m)" to y + vel * vel / (2 * 9.81))
    }

    /** CV59: rainwater and drain (v = roof area m², annual rain mm, runoff coefficient, intensity mm/h, daily demand L, dry days, drain slope, Manning n). */
    fun rainDrain(v: List<BigDecimal>): EqResult {
        val a = d(v, 0); val rain = d(v, 1); val c = d(v, 2); val i = d(v, 3); val dem = d(v, 4); val dry = d(v, 5); val s = d(v, 6); val n = d(v, 7)
        if (!MA.pos(v, 0, 1, 2, 3, 6, 7) || c > 1 || dem < 0 || dry < 0) return fail("Area, rain, coefficient, intensity, slope and n above zero; coefficient up to 1")
        val q = c * i * a / 3.6e6
        val dpipe = (q * n / (0.3117 * sqrt(s))).pow(3.0 / 8)
        return out("Yield = roof area × rain × coefficient (0.8 for a tin or tile roof, discard the first flush). Peak flow Q = C·i·A. Drain pipe running full by Manning, D = (Q·n/(0.3117·√S))^(3/8)", "harvest in a year (m³)" to a * rain / 1000 * c, "harvest in a year (litres per day)" to a * rain * c / 365, "tank needed for the dry days (m³)" to dem * dry / 1000, "peak runoff (m³/s)" to q, "peak runoff (litres per second)" to q * 1000, "drain pipe diameter, full flow (mm)" to dpipe * 1000, "next standard size (mm)" to (CULVERT_MM.firstOrNull { it >= dpipe * 1000 } ?: 0.0), "velocity in that pipe (m/s)" to q / (PI * dpipe * dpipe / 4))
    }

    /** CV60: water demand and pump (v = persons, litres per person per day, losses %, peak factor, pump hours per day, static head m, friction head m, pump efficiency %, motor efficiency %). */
    fun waterDemand(v: List<BigDecimal>): EqResult {
        val p = d(v, 0); val lpcd = d(v, 1); val ls = d(v, 2); val pk = d(v, 3); val hr = d(v, 4); val hs = d(v, 5); val hf = d(v, 6); val ep = d(v, 7); val em = d(v, 8)
        if (!MA.pos(v, 0, 1, 3, 4, 7, 8) || ls < 0 || hs < 0 || hf < 0 || hr > 24 || ep > 100 || em > 100) return fail("Persons, lpcd, peak factor, hours and efficiencies above zero; hours up to 24")
        val day = p * lpcd * (1 + ls / 100) / 1000
        val qp = day / hr / 3.6
        val head = hs + hf
        val hyd = 9.81 * qp / 1000 * head
        return out("Daily demand = persons × lpcd × (1 + losses). Pump flow = daily demand ÷ pumping hours. Typical lpcd: city 135 to 200, rural 40 to 70. Overhead tank at one half to one day of demand", "daily demand (m³)" to day, "average pump flow (litres per second)" to qp, "peak flow, with the peak factor (litres per second)" to qp * pk, "overhead tank, half a day (m³)" to day / 2, "underground tank, one day (m³)" to day, "total head (m)" to head, "hydraulic power (kW)" to hyd, "motor input power (kW)" to hyd / (ep / 100) / (em / 100), "motor input power (hp)" to hyd / (ep / 100) / (em / 100) / 0.7457)
    }

    /** CV61: septic tank and soak pit (v = persons, litres per person per day, detention days, sludge litres per person per year, desludge years, liquid depth m, soil absorption L/m²/day). */
    fun septic(v: List<BigDecimal>): EqResult {
        val p = d(v, 0); val lpd = d(v, 1); val dt = d(v, 2); val sl = d(v, 3); val yrs = d(v, 4); val dep = d(v, 5); val ab = d(v, 6)
        if (!MA.pos(v, 0, 1, 2, 5) || sl < 0 || yrs < 0 || ab < 0) return fail("Persons, litres, days and depth above zero")
        val liq = p * lpd * dt / 1000; val sludge = p * sl * yrs / 1000; val tot = liq + sludge
        val area = tot / dep; val bw = sqrt(area / 3)
        val rows = arrayListOf(r("liquid volume (m³)", liq), r("sludge volume (m³)", sludge), r("total volume (m³)", tot), r("plan area at this depth (m²)", area), r("length, ratio L:B = 3:1 (m)", 3 * bw), r("width (m)", bw), r("total depth with 0.3 m free board (m)", dep + 0.3))
        if (ab > 0) { val flow = p * lpd; rows += r("soak pit wall area needed (m²)", flow / ab); rows += r("soak pit depth, 1.5 m diameter (m)", flow / ab / (PI * 1.5)) }
        return EqResult(rows, "Detention time of at least 1 day, sludge about 30 to 40 L per person per year, desludge every 2 to 3 years, length to width 2 to 3. Septic tank effluent is still dirty: it needs a soak pit or a drain field; the site must keep clear of wells and water tables. Absorption 0 skips the soak pit")
    }

    /** CV62: water and sewage treatment (v = flow m³/day, settling overflow rate m³/m²/day, tank depth m, chlorine dose mg/L, filter rate m/h, BOD in mg/L, BOD out mg/L). */
    fun treatment(v: List<BigDecimal>): EqResult {
        val q = d(v, 0); val sor = d(v, 1); val dp = d(v, 2); val cl = d(v, 3); val fr = d(v, 4); val bi = d(v, 5); val bo = d(v, 6)
        if (!MA.pos(v, 0, 1, 2, 4) || cl < 0 || bi < 0 || bo < 0 || bo > bi) return fail("Flow, loading, depth and filter rate above zero; BOD out not above BOD in")
        val a = q / sor
        return out("Settling tank area = flow ÷ overflow rate (typical 20 to 40 m³/m²/day for plain settling). Rapid sand filter 5 to 7 m/h. Chlorine dose in kg/day = flow × dose. BOD load = flow × BOD", "settling tank area (m²)" to a, "diameter of a round tank (m)" to sqrt(4 * a / PI), "tank volume (m³)" to a * dp, "detention time (hours)" to a * dp / q * 24, "rapid filter area (m²)" to q / 24 / fr, "chlorine needed (kg/day)" to q * cl / 1000, "BOD load in (kg/day)" to q * bi / 1000, "BOD removed (kg/day)" to q * (bi - bo) / 1000, "BOD removal efficiency (%)" to if (bi > 0) (bi - bo) / bi * 100 else 0.0)
    }

    /** CV63: irrigation and spillway (v = reference ET mm/day, crop factor, effective rain mm/day, efficiency %, area ha, hours per day, spillway length m, head over the crest m). */
    fun irrigation(v: List<BigDecimal>): EqResult {
        val et = d(v, 0); val kc = d(v, 1); val rn = d(v, 2); val ef = d(v, 3); val a = d(v, 4); val hr = d(v, 5); val wl = d(v, 6); val hh = d(v, 7)
        if (!MA.pos(v, 0, 1, 3, 4, 5) || rn < 0 || ef > 100 || hr > 24 || wl < 0 || hh < 0) return fail("ET, crop factor, efficiency, area and hours above zero; efficiency up to 100")
        val etc = et * kc; val net = maxOf(etc - rn, 0.0); val gross = net / (ef / 100)
        val vol = gross * a * 10
        val rows = arrayListOf(r("crop water need ETc (mm/day)", etc), r("net irrigation (mm/day)", net), r("gross irrigation, with efficiency (mm/day)", gross), r("volume per day (m³)", vol), r("canal flow needed (litres per second)", vol / hr / 3.6))
        if (wl > 0 && hh > 0) rows += r("weir discharge, Francis (m³/s)", 1.84 * (wl - 0.2 * hh) * hh.pow(1.5))
        return EqResult(rows, "ETc = Kc × ETo (the FAO method); gross = net ÷ field efficiency (canal and field, 50 to 70 %). 1 mm over 1 ha = 10 m³. Francis weir Q = 1.84·(L − 0.1·n·H)·H^1.5 with two end contractions. Spillway length or head 0 skips the weir")
    }

    /** CV100: culvert (v = design flow m³/s, Manning n, slope m/m, barrels, box width m, box height m). */
    fun culvert(v: List<BigDecimal>): EqResult {
        val q = d(v, 0); val n = d(v, 1); val s = d(v, 2); val nb = d(v, 3); val bw = d(v, 4); val bh = d(v, 5)
        if (!MA.pos(v, 0, 1, 2, 3) || bw < 0 || bh < 0) return fail("Flow, n, slope and barrels above zero")
        val qb = q / nb
        val dm = (qb * n / (0.3117 * sqrt(s))).pow(3.0 / 8) * 1000
        val std = CULVERT_MM.firstOrNull { it >= dm * 1.0 } ?: 0.0
        val rows = arrayListOf(r("flow per barrel (m³/s)", qb), r("pipe diameter for full flow (mm)", dm), r("next standard size (mm)", std))
        if (std > 0) { val af = PI * std * std / 4e6; val qf = af * (std / 4000).pow(2.0 / 3) * sqrt(s) / n; rows += r("capacity of that size, full (m³/s)", qf); rows += r("velocity at that flow (m/s)", qb / af) }
        if (bw > 0 && bh > 0) { val a = bw * bh; val rr = a / (2 * (bw + bh)); rows += r("box culvert capacity, full (m³/s per barrel)", a * rr.pow(2.0 / 3) * sqrt(s) / n); rows += r("box area (m²)", a) }
        return EqResult(rows, "Pipe culvert by Manning's full-pipe flow with inlet control left out; a real culvert is checked for the headwater depth (inlet control). Round up to the next size and keep the velocity under about 3 m/s in earth channels. Box size 0 skips the box")
    }

    /** CV101: bridge girder load and bearing (v = span m, girders, deck width m, slab thickness mm, wearing coat mm, lane UDL kN/m, lane point load kN, lanes, impact %, temperature change °C, bearing pressure MPa). */
    fun bridgeLoad(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val ng = d(v, 1); val w = d(v, 2); val ts = d(v, 3); val tw = d(v, 4); val udl = d(v, 5); val pt = d(v, 6); val nl = d(v, 7); val im = d(v, 8); val dt = d(v, 9); val bp = d(v, 10)
        if (!MA.pos(v, 0, 1, 2, 3, 7, 10) || tw < 0 || udl < 0 || pt < 0 || im < 0 || dt < 0) return fail("Span, girders, width, slab, lanes and bearing pressure above zero")
        val dead = (25 * ts / 1000 + 22 * tw / 1000) * w / ng
        val mdl = dead * l * l / 8
        val liveUdl = udl * nl / ng; val livePt = pt * nl / ng
        val mll = (liveUdl * l * l / 8 + livePt * l / 4) * (1 + im / 100)
        val rdl = dead * l / 2; val rll = (liveUdl * l / 2 + livePt) * (1 + im / 100)
        return out("Deck dead load only (slab 25 kN/m³, wearing coat 22 kN/m³, girder self weight to be added). The live load is one lane load (a uniform load and a knife-edge point load) per lane, shared equally by the girders, with an impact factor. Distribution factors, braking and wind need the bridge code", "dead load per girder (kN/m)" to dead, "dead load moment per girder (kN·m)" to mdl, "live load moment per girder (kN·m)" to mll, "total service moment per girder (kN·m)" to mdl + mll, "reaction, dead (kN)" to rdl, "reaction, live (kN)" to rll, "bearing area needed (cm²)" to (rdl + rll) * 1000 / bp / 100, "thermal movement of the span (mm)" to 1.2e-5 * dt * l * 1000)
    }

    /** CV102: scour and afflux (v = discharge m³/s, bed material mm, natural waterway area m², area under the bridge m², scour factor). */
    fun scour(v: List<BigDecimal>): EqResult {
        val q = d(v, 0); val dm = d(v, 1); val an = d(v, 2); val ab = d(v, 3); val fc = d(v, 4)
        if (!MA.pos(v, 0, 1, 4) || an < 0 || ab < 0 || (ab > 0 && an < ab)) return fail("Discharge, mm and factor above zero; the natural area is not below the bridge area")
        val f = 1.76 * sqrt(dm); val vel = (q * f * f / 140).pow(1.0 / 6)
        val rr = 5 * vel * vel / (2 * f); val dsc = 0.473 * (q / f).pow(1.0 / 3)
        val rows = arrayListOf(r("silt factor f = 1.76·√d", f), r("Lacey regime velocity (m/s)", vel), r("regime hydraulic radius (m)", rr), r("regime wetted perimeter, 4.75·√Q (m)", 4.75 * sqrt(q)), r("normal scour depth (m)", dsc), r("design scour depth (m)", dsc * fc))
        if (ab > 0 && an > 0) rows += r("afflux, Molesworth (m)", (vel * vel / 17.9 + 0.01524) * ((an / ab).pow(2) - 1))
        return EqResult(rows, "Lacey's regime theory: V = (Q·f²/140)^(1/6), R = 5V²/(2f), normal scour D = 0.473·(Q/f)^(1/3). Design scour is the factor (1.25 straight, 1.5 moderate bend, 2.0 sharp bend, 2.75 right-angle bend) times D, measured below the high flood level. Areas 0 skip the afflux")
    }

    /** CV103: river bank protection (v = flow velocity m/s, stone specific gravity, 1 embedded 2 exposed, side slope 1 : n, angle of repose °, bank length m, bank height m). */
    fun riverBank(v: List<BigDecimal>): EqResult {
        val vel = d(v, 0); val ss = d(v, 1); val ty = d(v, 2).toInt(); val n = d(v, 3); val rep = d(v, 4); val l = d(v, 5); val h = d(v, 6)
        if (!MA.pos(v, 0, 1, 4) || ss <= 1 || ty !in 1..2 || n < 1 || l < 0 || h < 0) return fail("Velocity, repose angle above zero; Ss above 1; type 1 or 2; slope 1 : n with n at least 1")
        val c = if (ty == 1) 0.86 else 1.2
        val th = Math.atan(1 / n); val rp = rep * PI / 180
        val k1 = if (th >= rp) 0.0 else sqrt(1 - sin(th).pow(2) / sin(rp).pow(2))
        if (k1 <= 0) return fail("The bank is steeper than the angle of repose of the stone")
        val d50 = vel * vel / (2 * 9.81 * c * c * (ss - 1)) / k1
        val thick = 2 * d50; val sl = h * sqrt(1 + n * n)
        val rows = arrayListOf(r("slope factor K1", k1), r("median stone size D50 (m)", d50), r("median stone size (mm)", d50 * 1000), r("stone weight, a sphere (kg)", PI / 6 * d50.pow(3) * ss * 1000), r("riprap thickness, 2 × D50 (m)", thick), r("bank slope length (m)", sl))
        if (l > 0 && h > 0) { rows += r("riprap volume, in place (m³)", sl * l * thick); rows += r("stone weight to buy, with 25 % voids included (tonnes)", sl * l * thick * ss * 0.75) }
        return EqResult(rows, "Isbash's formula D = V²/(2g·C²·(Ss − 1)), C = 0.86 for stone embedded in the bank and 1.2 for stone dumped on the surface, then divided by the bank slope factor. A graded filter or geotextile under the riprap and a toe apron are always needed. Length or height 0 skips the volume")
    }

    /** CV109: railway curve (v = gauge mm, speed km/h, radius m, max cant mm, max cant deficiency mm). */
    fun railway(v: List<BigDecimal>): EqResult {
        val g = d(v, 0); val vk = d(v, 1); val rr = d(v, 2); val cm = d(v, 3); val cd = d(v, 4)
        if (!MA.pos(v, 0, 1, 2, 3) || cd < 0) return fail("Gauge, speed, radius and maximum cant above zero")
        val eq = g * vk * vk / (127 * rr); val ca = maxOf(eq - cd, 0.0)
        val use = minOf(ca, cm)
        val vmax = sqrt(127 * rr * (cm + cd) / g)
        return out("Equilibrium cant = G·V²/(127·R) with G the centre to centre of the rails (about gauge + 70 mm). Cant to provide = equilibrium less the cant deficiency the track allows, never above the maximum cant. Transition length, Indian rule L = 0.008·Ca·V (m); limits depend on the railway", "equilibrium cant (mm)" to eq, "cant to provide (mm)" to use, "cant deficiency left (mm)" to eq - use, "highest speed on this curve (km/h)" to vmax, "transition length, 0.008·Ca·V (m)" to 0.008 * use * vk, "curve degree, 30 m chord" to 1746.4 / rr)
    }

    /** CV110: runway length corrections (v = basic length m, airport elevation m, reference temperature °C, effective gradient %). */
    fun runway(v: List<BigDecimal>): EqResult {
        val b = d(v, 0); val h = d(v, 1); val tr = d(v, 2); val gr = d(v, 3)
        if (b <= 0 || h < -100 || gr < 0) return fail("Basic length above zero; gradient not below zero")
        val l1 = b * (1 + 0.07 * h / 300)
        val std = 15 - 0.0065 * h
        val l2 = l1 * (1 + 0.01 * maxOf(tr - std, 0.0))
        val l3 = if (gr > 0) l2 * (1 + 0.2 * gr) else l2
        val total = l3 / b - 1
        return out("ICAO style steps one after another: 7 % per 300 m of elevation, 1 % per °C above the standard temperature at that elevation (15 − 0.0065·h), 20 % per 1 % of effective gradient. If the total correction is above 35 %, the aircraft maker's data is needed", "after the elevation correction (m)" to l1, "standard temperature at the site (°C)" to std, "after the temperature correction (m)" to l2, "final runway length (m)" to l3, "total correction (%)" to total * 100, "the correction is within the 35 % rule (1 yes)" to if (total <= 0.35) 1.0 else 0.0)
    }

    /** CV111: waste and biogas (v = persons, kg per person per day, organic %, gas m³ per kg of organic waste, retention days, burner m³/h, cooking hours per day). */
    fun waste(v: List<BigDecimal>): EqResult {
        val p = d(v, 0); val kg = d(v, 1); val org = d(v, 2); val y = d(v, 3); val ret = d(v, 4); val bu = d(v, 5); val ch = d(v, 6)
        if (!MA.pos(v, 0, 1, 2, 3, 4, 5, 6) || org > 100) return fail("All values above zero; organic share up to 100 %")
        val w = p * kg; val o = w * org / 100; val gas = o * y
        return out("Waste = persons × kg each. Biogas = organic waste × yield (kitchen waste about 0.06 to 0.1 m³/kg, cow dung about 0.04). Digester volume = daily slurry (waste mixed 1 : 1 with water) × retention days (30 to 40 days)", "waste per day (kg)" to w, "waste per year (tonnes)" to w * 365 / 1000, "organic waste per day (kg)" to o, "biogas per day (m³)" to gas, "cooking hours at one burner" to gas / bu, "burners that run the cooking hours given" to gas / bu / ch, "digester volume (m³)" to o * 2 / 1000 * ret, "compost or slurry per day, about 40 % of the organic mass (kg)" to o * 0.4)
    }

    /** CV112: water, air and noise (v = TDS mg/L, hardness mg/L as CaCO3, pH, noise source 1 dB, noise 2 dB, noise 3 dB, distance 1 m, distance 2 m). */
    fun quality(v: List<BigDecimal>): EqResult {
        val tds = d(v, 0); val hd = d(v, 1); val ph = d(v, 2); val l1 = d(v, 3); val l2 = d(v, 4); val l3 = d(v, 5); val r1 = d(v, 6); val r2 = d(v, 7)
        val rows = ArrayList<EqRow>()
        if (tds > 0) rows += text("TDS class", if (tds < 300) "excellent" else if (tds < 600) "good" else if (tds < 900) "fair" else if (tds < 1200) "poor" else "unacceptable for drinking")
        if (hd > 0) rows += text("hardness class", if (hd < 60) "soft" else if (hd < 120) "moderately hard" else if (hd < 180) "hard" else "very hard")
        if (ph > 0) rows += text("pH", if (ph < 6.5) "acidic: below the common limit 6.5" else if (ph <= 8.5) "within 6.5 to 8.5" else "alkaline: above 8.5")
        if (l1 > 0) { val s = listOf(l1, l2, l3).filter { it > 0 }.sumOf { 10.0.pow(it / 10) }; rows += r("combined noise level (dB)", 10 * log10(s)) }
        if (l1 > 0 && r1 > 0 && r2 > 0) rows += r("noise of source 1 at the second distance (dB)", l1 - 20 * log10(r2 / r1))
        if (rows.isEmpty()) return fail("Fill the water group (TDS, hardness, pH) or the noise group")
        return EqResult(rows, "Water classes follow the common drinking water guide values (WHO style); the legal limit is the national standard. Noise levels add on the power scale (10·log of the sum), and fall 6 dB for each doubling of distance from a point source. A group of 0 is skipped")
    }

    /** CV113: plumbing (v = WCs, basins, showers, kitchen sinks, simultaneous use %, velocity limit m/s, pipe length m, Hazen C). */
    fun plumbing(v: List<BigDecimal>): EqResult {
        val a = d(v, 0); val b = d(v, 1); val c = d(v, 2); val k = d(v, 3); val sim = d(v, 4); val vm = d(v, 5); val l = d(v, 6); val cc = d(v, 7)
        if (a < 0 || b < 0 || c < 0 || k < 0 || !MA.pos(v, 4, 5, 6, 7) || sim > 100) return fail("Fixtures not below zero; simultaneous use, velocity, length and C above zero")
        val total = a * 0.12 + b * 0.1 + c * 0.2 + k * 0.2
        if (total <= 0) return fail("Give at least one fixture")
        val q = total * sim / 100; val dm = sqrt(4 * q / 1000 / (PI * vm)) * 1000
        val std = PIPES_MM.firstOrNull { it >= dm } ?: 0.0
        val rows = arrayListOf(r("connected flow of all fixtures (litres per second)", total), r("design flow with simultaneous use (litres per second)", q), r("pipe diameter for the velocity (mm)", dm), r("next standard size (mm)", std))
        if (std > 0) { val dd = std / 1000; val qm = q / 1000; rows += r("velocity in that pipe (m/s)", qm / (PI * dd * dd / 4)); rows += r("friction loss over the length (m)", 10.67 * l * qm.pow(1.852) / (cc.pow(1.852) * dd.pow(4.87))) }
        return EqResult(rows, "Typical fixture flows: WC 0.12, basin 0.1, shower 0.2, kitchen sink 0.2 litres per second. The simultaneous use share falls as the number of fixtures grows (about 100 % for 1 to 3, 40 % for 10, 20 % for 50). Velocity 1.0 to 2.0 m/s in building pipes. Use the plumbing code (fixture units) for the real size")
    }

    /** CV114: fire safety (v = floor area m², area per person m², exit width mm per person, exits, travel distance m, extinguisher cover m², hose flow litres per minute, minutes). */
    fun fire(v: List<BigDecimal>): EqResult {
        val a = d(v, 0); val pp = d(v, 1); val ew = d(v, 2); val ne = d(v, 3); val td = d(v, 4); val ec = d(v, 5); val hf = d(v, 6); val mn = d(v, 7)
        if (!MA.pos(v, 0, 1, 2, 3, 5) || td < 0 || hf < 0 || mn < 0) return fail("Area, per person, exit width, exits and cover above zero")
        val occ = ceil(a / pp); val w = occ * ew
        return out("Occupants = area ÷ area per person; exit width = occupants × width per person (the local code gives both figures: for example offices 10 m² per person and 5 to 10 mm per person). With one exit lost, the remaining exits must still carry everyone. Extinguishers by area; fire water = flow × time. The fire code (BNBC part 4) is the rule", "occupants" to occ, "total exit width needed (mm)" to w, "width of each exit if shared (mm)" to w / ne, "width of each if one exit is lost (mm)" to if (ne > 1) w / (ne - 1) else w, "extinguishers by area" to ceil(a / ec), "fire water stored (m³)" to hf * mn / 1000, "travel distance (m)" to td)
    }

    /** CV115: lift traffic and parking (v = floors above ground, floor height m, speed m/s, persons per trip, door and entry time s per stop, population, lot length m, lot width m, stall width m, stall length m, aisle width m). */
    fun liftParking(v: List<BigDecimal>): EqResult {
        val fl = d(v, 0); val fh = d(v, 1); val sp = d(v, 2); val pc = d(v, 3); val dt = d(v, 4); val pop = d(v, 5); val ll = d(v, 6); val lw = d(v, 7); val sw = d(v, 8); val sl = d(v, 9); val aw = d(v, 10)
        val rows = ArrayList<EqRow>()
        if (fl >= 2 && fh > 0 && sp > 0 && pc > 0 && dt > 0) {
            val stops = fl * (1 - (1 - 1 / fl).pow(pc)); val top = fl * fh
            val rtt = 2 * top / sp + (stops + 1) * 2 * dt + 2 * pc * 1.2
            rows += r("probable stops per trip", stops); rows += r("round trip time (s)", rtt); rows += r("people carried in 5 minutes by one lift", 300 * pc * 0.8 / rtt)
            if (pop > 0) { rows += r("population share carried in 5 min, one lift (%)", 300 * pc * 0.8 / rtt / pop * 100); rows += r("lifts for 12 % of the people in 5 min", ceil(pop * 0.12 / (300 * pc * 0.8 / rtt))) }
        }
        if (ll > 0 && lw > 0 && sw > 0 && sl > 0 && aw > 0) {
            val rowsN = floor((lw + 0.0) / (2 * sl + aw)); val perRow = floor(ll / sw)
            val one = if (lw >= sl + aw / 2) 1.0 else 0.0
            val cars = if (rowsN >= 1) rowsN * 2 * perRow + (if (lw - rowsN * (2 * sl + aw) >= sl + aw) perRow else 0.0) else if (lw >= sl + aw) perRow else perRow * one
            rows += r("cars in this lot at 90 degrees", cars); rows += r("area per car (m²)", ll * lw / maxOf(cars, 1.0))
        }
        if (rows.isEmpty()) return fail("Fill the lift group (floors, height, speed, persons, door time) or the parking group (lot and stall sizes)")
        return EqResult(rows, "Lift: round trip time = travel + door time at each stop + people entering and leaving; capacity at 80 % load; a common office aim is 12 to 15 % of the people in 5 minutes. Parking: stalls at 90 degrees in double rows around a drive aisle (typical stall 2.5 × 5 m, aisle 6 m). Ramps, columns and turning space are not included. A group of 0 is skipped")
    }

    /** CV116: wall insulation and sound (v = thickness mm and conductivity W/mK for three layers, temperature difference °C, wall area m², surface mass kg/m², frequency Hz). */
    fun insulation(v: List<BigDecimal>): EqResult {
        val t = listOf(d(v, 0), d(v, 2), d(v, 4)); val k = listOf(d(v, 1), d(v, 3), d(v, 5)); val dt = d(v, 6); val a = d(v, 7); val m = d(v, 8); val f = d(v, 9)
        if ((0..2).any { t[it] < 0 || (t[it] > 0 && k[it] <= 0) } || t.sum() <= 0 || dt < 0 || a < 0 || m < 0 || f < 0) return fail("Layer thickness above zero needs a conductivity above zero; other values not below zero")
        val rs = (0..2).sumOf { if (t[it] > 0) t[it] / 1000 / k[it] else 0.0 } + 0.13 + 0.04
        val u = 1 / rs
        val rows = arrayListOf(r("total resistance R (m²K/W)", rs), r("U value (W/m²K)", u), r("heat flow per m² (W)", u * dt), r("heat flow through the wall (W)", u * dt * a), r("energy over 24 hours (kWh)", u * dt * a * 24 / 1000))
        if (m > 0 && f > 0) rows += r("sound reduction, mass law (dB)", 20 * log10(m * f) - 47)
        return EqResult(rows, "R = Σ(thickness ÷ conductivity) + 0.13 (inside surface) + 0.04 (outside surface). Typical k: brick 0.7, concrete 1.4, plaster 0.7, EPS foam 0.035, mineral wool 0.04. Mass law TL = 20·log10(m·f) − 47 for a single leaf wall; doors, windows and gaps lower the real value. Unused layer: 0 thickness")
    }
}
