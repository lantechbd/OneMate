package com.lantechbd.onemate.engine

import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Advanced Mechanical calculators, fluid and thermal part (catalog MC50 to MC65). Textbook formulas and common
 * correlations; fluid properties are typed in. Steam and air properties are curve fits and say so in the note.
 */
object MechAdvFluid {
    private fun fail(n: String) = MA.fail(n)
    private fun r(l: String, d: Double) = MA.r(l, d)
    private fun text(l: String, v: String) = MA.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = MA.d(v, i)
    private const val G = MA.G

    /** Friction factor: laminar 64/Re, turbulent Swamee-Jain. */
    private fun friction(re: Double, rel: Double): Double = if (re < 2300) 64 / re else 0.25 / log10(rel / 3.7 + 5.74 / re.pow(0.9)).pow(2)

    /** MC50: Reynolds number and losses (v = D mm, velocity m/s, density kg/m³, viscosity mPa·s, roughness mm, length m, sum of K of the fittings). */
    fun reynolds(v: List<BigDecimal>): EqResult {
        val dia = d(v, 0) / 1000; val vel = d(v, 1); val rho = d(v, 2); val mu = d(v, 3) / 1000; val eps = d(v, 4) / 1000; val len = d(v, 5); val k = d(v, 6)
        if (dia <= 0 || vel <= 0 || rho <= 0 || mu <= 0 || eps < 0 || len < 0 || k < 0) return fail("D, velocity, density and viscosity must be above zero")
        val re = rho * vel * dia / mu
        val f = friction(re, eps / dia)
        val hf = f * len / dia * vel * vel / (2 * G); val hm = k * vel * vel / (2 * G)
        return EqResult(listOf(r("Reynolds number", re), text("flow", if (re < 2300) "laminar" else if (re < 4000) "transition" else "turbulent"), r("friction factor", f), r("pipe friction loss (m of fluid)", hf), r("fittings loss (m of fluid)", hm), r("total loss (m of fluid)", hf + hm), r("pressure drop (kPa)", rho * G * (hf + hm) / 1000), r("flow (L/s)", PI * dia * dia / 4 * vel * 1000)), "Darcy-Weisbach with Swamee-Jain (64/Re when laminar). Fittings by K values (sum them: a 90° elbow about 0.9, a gate valve open 0.2)")
    }

    /** MC51: orifice flow and Bernoulli (v = pipe D mm, orifice d mm, ΔP kPa, density, Cd, p1 kPa, v1, z1, v2, z2). */
    fun orifice(v: List<BigDecimal>): EqResult {
        val dp = d(v, 0); val dd = d(v, 1) / 1000; val dpk = d(v, 2) * 1000; val rho = d(v, 3); val cd = d(v, 4)
        if (dp <= 0 || dd <= 0 || dd >= dp / 1000 || dpk <= 0 || rho <= 0 || cd <= 0) return fail("Pipe D above the orifice d; ΔP, density and Cd above zero")
        val beta = dd / (dp / 1000); val a2 = PI * dd * dd / 4
        val q = cd * a2 * sqrt(2 * dpk / (rho * (1 - beta.pow(4))))
        val rows = arrayListOf(r("beta (d/D)", beta), r("flow (L/s)", q * 1000), r("flow (m³/h)", q * 3600), r("velocity in the orifice (m/s)", q / a2), r("velocity in the pipe (m/s)", q / (PI * (dp / 1000).pow(2) / 4)))
        val p1 = d(v, 5); val v1 = d(v, 6); val z1 = d(v, 7); val v2 = d(v, 8); val z2 = d(v, 9)
        rows += r("Bernoulli: pressure at point 2 (kPa)", p1 + (rho * (v1 * v1 - v2 * v2) / 2 + rho * G * (z1 - z2)) / 1000)
        return EqResult(rows, "Orifice: Q = Cd·A·√(2ΔP / (ρ(1 − β⁴))), Cd about 0.61 for a sharp plate. Bernoulli with no loss between the points (heights z in m, speeds in m/s, p1 in kPa); give 0 if not needed")
    }

    /** MC52: pump head, power and NPSH (v = flow m³/h, static head m, friction head m, pressure rise bar, density, efficiency %, atmosphere kPa, vapour kPa, suction height m, suction loss m, NPSHr m). */
    fun pump(v: List<BigDecimal>): EqResult {
        val q = d(v, 0) / 3600; val hs = d(v, 1); val hf = d(v, 2); val dpb = d(v, 3); val rho = d(v, 4); val eff = d(v, 5) / 100; val pa = d(v, 6); val pv = d(v, 7); val z = d(v, 8); val hl = d(v, 9); val npshr = d(v, 10)
        if (q <= 0 || rho <= 0 || eff <= 0 || eff > 1 || hs < 0 || hf < 0) return fail("Flow, density and efficiency must be above zero")
        val head = hs + hf + dpb * 1e5 / (rho * G)
        val ph = rho * G * q * head / 1000
        val ps = ph / eff
        val npsha = (pa - pv) * 1000 / (rho * G) + z - hl
        val rows = arrayListOf(r("total head (m)", head), r("hydraulic power (kW)", ph), r("shaft power (kW)", ps), r("motor to choose, +15 % (kW)", ps * 1.15), r("NPSH available (m)", npsha))
        if (npshr > 0) rows += text("cavitation check", if (npsha >= npshr + 0.5) "ok, margin " + MA.num(npsha - npshr) + " m" else "danger: NPSHa is not 0.5 m above NPSHr")
        return EqResult(rows, "Head = static + friction + pressure rise. NPSHa = (atmosphere − vapour pressure)/(ρg) + suction height − suction loss; suction height is positive when the water level is above the pump, negative for a lift. NPSHr 0 skips the check")
    }

    /** MC53: fan power and fan laws (v = flow m³/h, pressure Pa, efficiency %, rpm now, rpm new). */
    fun fan(v: List<BigDecimal>): EqResult {
        val q = d(v, 0) / 3600; val p = d(v, 1); val eff = d(v, 2) / 100; val n1 = d(v, 3); val n2 = d(v, 4)
        if (q <= 0 || p <= 0 || eff <= 0 || eff > 1) return fail("Flow, pressure and efficiency must be above zero")
        val air = q * p / 1000
        val rows = arrayListOf(r("air power (kW)", air), r("shaft power (kW)", air / eff), r("motor to choose, +15 % (kW)", air / eff * 1.15))
        if (n1 > 0 && n2 > 0) { val s = n2 / n1; rows += r("new flow (m³/h)", q * 3600 * s); rows += r("new pressure (Pa)", p * s * s); rows += r("new power (kW)", air / eff * s.pow(3)) }
        return EqResult(rows, "Fan laws for a change of speed: flow × speed ratio, pressure × ratio², power × ratio³. Both rpm 0 skips them")
    }

    /** MC54: valve flow coefficient (v = flow m³/h, ΔP bar, specific gravity, valve Kv). */
    fun valveKv(v: List<BigDecimal>): EqResult {
        val q = d(v, 0); val dp = d(v, 1); val sg = d(v, 2); val kv = d(v, 3)
        if (q <= 0 || dp <= 0 || sg <= 0 || kv < 0) return fail("Flow, ΔP and specific gravity must be above zero")
        val need = q * sqrt(sg / dp)
        val rows = arrayListOf(r("Kv needed", need), r("Cv needed", need * 1.156))
        if (kv > 0) { rows += r("flow of this valve at the same ΔP (m³/h)", kv * sqrt(dp / sg)); rows += r("ΔP across this valve for the flow (bar)", sg * (q / kv).pow(2)); rows += text("valve", if (kv >= need * 1.25) "large enough with a 25 % margin" else if (kv >= need) "just enough, no margin" else "too small") }
        return EqResult(rows, "Liquid: Kv = Q·√(SG/ΔP) with Q in m³/h and ΔP in bar; Cv = 1.156 × Kv. Pick a valve about 25 % above the need; for gas or steam the choked-flow rules apply")
    }

    /** MC55: hydraulic pump and circuit (v = displacement cc/rev, rpm, volumetric eff %, mechanical eff %, pressure bar, cylinder bore mm, rod mm). */
    fun hydraulicCircuit(v: List<BigDecimal>): EqResult {
        val dsp = d(v, 0); val rpm = d(v, 1); val ev = d(v, 2) / 100; val em = d(v, 3) / 100; val p = d(v, 4); val bore = d(v, 5); val rod = d(v, 6)
        if (dsp <= 0 || rpm <= 0 || ev <= 0 || ev > 1 || em <= 0 || em > 1 || p <= 0) return fail("Displacement, rpm, efficiencies (up to 100) and pressure must be above zero")
        val q = dsp * rpm / 1000 * ev
        val ph = q * p / 600
        val pin = ph / (ev * em)
        val rows = arrayListOf(r("pump flow (L/min)", q), r("hydraulic power (kW)", ph), r("drive power needed (kW)", pin), r("drive torque (N·m)", pin * 9549.3 / rpm), r("heat lost to the oil (kW)", pin - ph), r("tank size, 3 × the flow (L)", 3 * q))
        if (bore > 0 && rod >= 0 && rod < bore) {
            val ab = PI * bore * bore / 4; val ar = ab - PI * rod * rod / 4
            rows += r("cylinder push force (kN)", p * 1e5 * ab * 1e-6 / 1000); rows += r("cylinder pull force (kN)", p * 1e5 * ar * 1e-6 / 1000)
            rows += r("extend speed (mm/s)", q * 1e6 / 60 / ab); rows += r("retract speed (mm/s)", q * 1e6 / 60 / ar)
        }
        return EqResult(rows, "Flow = displacement × rpm × volumetric efficiency; power = flow × pressure / 600 (L/min, bar → kW). Cylinder with bore 0 is skipped; forces are before friction")
    }

    /** MC56: compressor and receiver (v = free air m³/min, max pressure bar g, min pressure bar g, tank m³, demand m³/min free air, efficiency %). */
    fun compressor(v: List<BigDecimal>): EqResult {
        val fad = d(v, 0); val pmax = d(v, 1); val pmin = d(v, 2); val tank = d(v, 3); val dem = d(v, 4); val eff = d(v, 5) / 100
        if (fad <= 0 || pmax <= pmin || pmin < 0 || tank <= 0 || dem < 0 || eff <= 0 || eff > 1) return fail("Flow, pressures (max above min), tank and efficiency above zero")
        val pa = 1.01325
        val fill = tank * (pmax - pmin) / (pa * fad)
        val pw = 1.3 / 0.3 * pa * 1e5 * (fad / 60) * (((pmax + pa) / pa).pow(0.3 / 1.3) - 1) / 1000 / eff
        val rows = arrayListOf(r("time to fill from min to max (min)", fill), r("compressor shaft power, polytropic (kW)", pw), r("specific power (kW per m³/min)", pw / fad))
        if (dem > 0) {
            if (dem < fad) { rows += r("receiver holds on a drop of one band (min)", 0.0); rows += r("load share of the compressor (%)", dem / fad * 100) }
            else rows += r("time the receiver supports the demand (min)", tank * (pmax - pmin) / (pa * (dem - fad)))
            rows += r("tank for a 1 min cycle at this demand (m³)", maxOf(dem - fad, dem) * pa / (pmax - pmin))
        }
        return EqResult(rows, "Free-air delivery as ground-level m³/min. Polytropic work with n = 1.3. When the demand is above the delivery the tank drains; the last row is a quick size for the demand with the cycle of 1 minute")
    }

    /** MC57: heat through a wall (v = area m², hot °C, cold °C, h inside W/m²K, h outside, L1 mm, k1, L2 mm, k2, L3 mm, k3). */
    fun wallHeat(v: List<BigDecimal>): EqResult {
        val a = d(v, 0); val th = d(v, 1); val tc = d(v, 2); val hi = d(v, 3); val ho = d(v, 4)
        if (a <= 0 || hi <= 0 || ho <= 0) return fail("Area and both surface coefficients must be above zero")
        var rt = 1 / hi + 1 / ho
        val layers = ArrayList<Pair<Double, Double>>()
        for (i in 0..2) { val l = d(v, 5 + 2 * i) / 1000; val k = d(v, 6 + 2 * i); if (l > 0 && k <= 0) return fail("Layer ${i + 1} needs a conductivity above zero"); if (l > 0) { rt += l / k; layers += l to k } }
        val u = 1 / rt; val q = u * a * (th - tc)
        val rows = arrayListOf(r("U value (W/m²K)", u), r("heat flow (W)", q), r("heat flux (W/m²)", q / a), r("total resistance (m²K/W)", rt))
        var t = th - q / a / hi
        rows += r("inside surface temperature (°C)", t)
        for ((i, p) in layers.withIndex()) { t -= q / a * p.first / p.second; rows += r("after layer ${i + 1} (°C)", t) }
        return EqResult(rows, "Steady heat flow through up to three layers in series with a surface film on each side (Rsi 0.13 and Rso 0.04 m²K/W correspond to h 7.7 and 25). A layer of 0 thickness is skipped")
    }

    /** MC58: heat exchanger LMTD (v = hot flow kg/s, hot cp kJ/kgK, hot in °C, hot out °C, cold in °C, cold out °C, cold cp, U W/m²K, 1 counter or 2 parallel). */
    fun exchanger(v: List<BigDecimal>): EqResult {
        val m = d(v, 0); val cp = d(v, 1); val hi = d(v, 2); val ho = d(v, 3); val ci = d(v, 4); val co = d(v, 5); val cpc = d(v, 6); val u = d(v, 7); val arr = d(v, 8).toInt()
        if (m <= 0 || cp <= 0 || cpc <= 0 || u <= 0 || arr !in 1..2 || hi <= ho || co <= ci) return fail("Flow, cp, U above zero; hot in above hot out; cold out above cold in")
        val q = m * cp * (hi - ho)
        val (d1, d2) = if (arr == 1) (hi - co) to (ho - ci) else (hi - ci) to (ho - co)
        if (d1 <= 0 || d2 <= 0) return fail("The temperatures cross: this is not possible in this arrangement")
        val lmtd = if (abs(d1 - d2) < 1e-9) d1 else (d1 - d2) / ln(d1 / d2)
        val area = q * 1000 / (u * lmtd)
        val cmin = minOf(m * cp, q / (co - ci))
        val eff = q / (cmin * (hi - ci))
        return EqResult(listOf(r("heat duty (kW)", q), r("cold flow needed (kg/s)", q / (cpc * (co - ci))), r("LMTD (°C)", lmtd), r("area needed (m²)", area), r("effectiveness", eff)), "Q = m·cp·ΔT, A = Q / (U·LMTD). Add 10 to 25 % for fouling and a correction factor for shell-and-tube. Effectiveness is Q over the most heat that could pass")
    }

    /** MC59: ideal cycles (v = compression ratio, cut-off ratio, pressure ratio, gamma, hot K, cold K). */
    fun cycles(v: List<BigDecimal>): EqResult {
        val r0 = d(v, 0); val rc = d(v, 1); val rp = d(v, 2); val g = d(v, 3); val th = d(v, 4); val tc = d(v, 5)
        if (g <= 1) return fail("Gamma must be above 1")
        val rows = ArrayList<EqRow>()
        if (r0 > 1) {
            rows += r("Otto efficiency (%)", (1 - r0.pow(1 - g)) * 100)
            if (rc > 1) rows += r("Diesel efficiency (%)", (1 - r0.pow(1 - g) * (rc.pow(g) - 1) / (g * (rc - 1))) * 100)
        }
        if (rp > 1) rows += r("Brayton efficiency (%)", (1 - rp.pow(-(g - 1) / g)) * 100)
        if (th > tc && tc > 0) { rows += r("Carnot efficiency (%)", (1 - tc / th) * 100); rows += r("Carnot refrigerator COP", tc / (th - tc)); rows += r("Carnot heat-pump COP", th / (th - tc)) }
        if (rows.isEmpty()) return fail("Give a compression ratio, a pressure ratio or two temperatures")
        return EqResult(rows, "Air-standard ideal cycles (no losses); real engines get about half. Gamma 1.4 for air. Diesel needs the cut-off ratio above 1; 0 skips a cycle. Temperatures in kelvin")
    }

    private fun wagner(tk: Double): Double {
        // Saturation pressure of water in MPa from the temperature in kelvin (IAPWS-IF97 form)
        val n = doubleArrayOf(0.11670521452767e4, -0.72421316703206e6, -0.17073846940092e2, 0.12020824702470e5, -0.32325550322333e7, 0.14915108613530e2, -0.48232657361591e4, 0.40511340542057e6, -0.23855557567849, 0.65017534844798e3)
        val th = tk + n[8] / (tk - n[9])
        val a = th * th + n[0] * th + n[1]; val b = n[2] * th * th + n[3] * th + n[4]; val c = n[5] * th * th + n[6] * th + n[7]
        return (2 * c / (-b + sqrt(b * b - 4 * a * c))).pow(4)
    }

    private fun satTemp(pMPa: Double): Double {
        val n = doubleArrayOf(0.11670521452767e4, -0.72421316703206e6, -0.17073846940092e2, 0.12020824702470e5, -0.32325550322333e7, 0.14915108613530e2, -0.48232657361591e4, 0.40511340542057e6, -0.23855557567849, 0.65017534844798e3)
        val be = pMPa.pow(0.25)
        val e = be * be + n[2] * be + n[5]; val f = n[0] * be * be + n[3] * be + n[6]; val g = n[1] * be * be + n[4] * be + n[7]
        val dd = 2 * g / (-f - sqrt(f * f - 4 * e * g))
        return (n[9] + dd - sqrt((n[9] + dd).pow(2) - 4 * (n[8] + n[9] * dd))) / 2
    }

    /** MC60: saturated steam (v = 1 temperature °C given or 2 pressure kPa given, the value). */
    fun steam(v: List<BigDecimal>): EqResult {
        val k = d(v, 0).toInt(); val x = d(v, 1)
        val tc: Double; val p: Double
        when (k) {
            1 -> { if (x < 0.01 || x > 373.9) return fail("Temperature between 0.01 and 373.9 °C"); tc = x; p = wagner(x + 273.15) }
            2 -> { if (x < 0.612 || x > 22000) return fail("Pressure between 0.612 and 22000 kPa"); p = x / 1000; tc = satTemp(p) - 273.15 }
            else -> return fail("Use 1 to give the temperature or 2 to give the pressure")
        }
        val tk = tc + 273.15
        val dpdt = (wagner(tk + 0.05) - wagner(tk - 0.05)) / 0.1 * 1000
        val hfg2 = 2257.0 * ((647.1 - tk) / (647.1 - 373.15)).pow(0.38)
        val vfg = hfg2 / (tk * dpdt)
        val vf = 0.001 * (1 + 0.0000085 * (tc - 4).pow(2) * (1 + tc / 300))
        val hf = 4.19 * tc
        return EqResult(listOf(r("saturation temperature (°C)", tc), r("saturation pressure (kPa)", p * 1000), r("liquid enthalpy hf, about (kJ/kg)", hf), r("latent heat hfg (kJ/kg)", hfg2), r("vapour enthalpy hg, about (kJ/kg)", hf + hfg2), r("vapour specific volume vg, about (m³/kg)", vfg + vf)), "Saturation pressure and temperature from the IAPWS-IF97 equation (very close). The enthalpies and the volume are curve fits: latent heat by the Watson relation, vg from the Clapeyron equation. Use a printed steam table for design work")
    }

    /** MC61: moist air (v = dry bulb °C, relative humidity %, pressure kPa). */
    fun psychrometry(v: List<BigDecimal>): EqResult {
        val t = d(v, 0); val rh = d(v, 1); val p = d(v, 2)
        if (t < -40 || t > 80 || rh <= 0 || rh > 100 || p <= 0) return fail("Temperature −40 to 80 °C, humidity above 0 up to 100 %, pressure above zero")
        val ps = 0.61094 * exp(17.625 * t / (t + 243.04))
        val pv = ps * rh / 100
        if (pv >= p) return fail("The vapour pressure is above the total pressure")
        val w = 0.622 * pv / (p - pv)
        val lnr = ln(pv / 0.61094)
        val dew = 243.04 * lnr / (17.625 - lnr)
        val h = 1.006 * t + w * (2501 + 1.86 * t)
        val vol = 0.287042 * (t + 273.15) * (1 + 1.6078 * w) / p
        val wb = t * atan(0.151977 * sqrt(rh + 8.313659)) + atan(t + rh) - atan(rh - 1.676331) + 0.00391838 * rh.pow(1.5) * atan(0.023101 * rh) - 4.686035
        return EqResult(listOf(r("saturation pressure (kPa)", ps), r("vapour pressure (kPa)", pv), r("humidity ratio (kg/kg dry air)", w), r("dew point (°C)", dew), r("wet bulb, about (°C)", wb), r("enthalpy (kJ/kg dry air)", h), r("specific volume (m³/kg dry air)", vol), r("density of the mix (kg/m³)", (1 + w) / vol)), "Magnus formula for the vapour pressure; ideal-gas mixing. The wet bulb uses a fit that holds for 5 to 99 % humidity near sea-level pressure")
    }

    /** MC62: room cooling load (v = floor m², people, lights W, equipment W, wall m², wall U, ΔT °C, window m², window gain W/m², fresh air L/s per person). */
    fun coolingLoad(v: List<BigDecimal>): EqResult {
        val fl = d(v, 0); val ppl = d(v, 1); val li = d(v, 2); val eq = d(v, 3); val wa = d(v, 4); val u = d(v, 5); val dt = d(v, 6); val wi = d(v, 7); val wg = d(v, 8); val fa = d(v, 9)
        if (fl <= 0 || ppl < 0 || li < 0 || eq < 0 || wa < 0 || u < 0 || wi < 0 || wg < 0 || fa < 0) return fail("Floor area above zero; others not below zero")
        val people = ppl * 75; val peopleL = ppl * 55
        val wall = wa * u * dt
        val win = wi * wg
        val vent = ppl * fa * 1.2 * dt
        val sens = people + li + eq + wall + win + vent
        val tot = sens + peopleL
        return EqResult(listOf(r("people, sensible (W)", people), r("people, latent (W)", peopleL), r("lights (W)", li), r("equipment (W)", eq), r("walls and roof (W)", wall), r("windows, sun and heat (W)", win), r("fresh air, sensible (W)", vent), r("total load (kW)", tot / 1000), r("with 10 % safety (kW)", tot * 1.1 / 1000), r("with 10 % safety (tons of refrigeration)", tot * 1.1 / 3517), r("per m² of floor (W/m²)", tot / fl)), "Quick estimate: a person 75 W sensible and 55 W latent, fresh air 1.2 W per L/s per °C (latent heat of the fresh air is left out). Real design needs the hourly solar and a full load program")
    }

    /** MC63: duct sizing (v = flow m³/s, velocity m/s, length m, rect a mm, rect b mm). */
    fun duct(v: List<BigDecimal>): EqResult {
        val q = d(v, 0); val vel = d(v, 1); val len = d(v, 2); val a = d(v, 3); val b = d(v, 4)
        if (q <= 0 || vel <= 0 || len < 0) return fail("Flow and velocity must be above zero")
        val dia = sqrt(4 * q / (PI * vel))
        val rho = 1.2; val mu = 1.8e-5
        val re = rho * vel * dia / mu
        val f = friction(re, 0.00009 / dia)
        val dpm = f / dia * rho * vel * vel / 2
        val rows = arrayListOf(r("round duct diameter (mm)", dia * 1000), r("velocity pressure (Pa)", rho * vel * vel / 2), r("friction loss (Pa per m)", dpm), r("friction loss over the length (Pa)", dpm * len))
        if (a > 0 && b > 0) {
            val de = 1.3 * (a * b).pow(0.625) / (a + b).pow(0.25)
            rows += r("equal round diameter of the rectangle (mm)", de)
            // Rectangle side b for the same equal diameter as the round duct, with side a
            var lo = 1.0; var hi = 20.0 * dia * 1000
            repeat(80) { val m = (lo + hi) / 2; val x = 1.3 * (a * m).pow(0.625) / (a + m).pow(0.25); if (x < dia * 1000) lo = m else hi = m }
            rows += r("other side for the same flow resistance, with side a (mm)", lo)
        }
        return EqResult(rows, "Round duct of the flow at the chosen speed (about 4 to 8 m/s in a comfort duct), friction for clean galvanised steel with air at 20 °C. Rectangle: equal diameter De = 1.3 (ab)^0.625 / (a+b)^0.25")
    }

    /** MC64: refrigeration (v = cooling kW, compressor kW, evaporating °C, condensing °C). */
    fun refrigeration(v: List<BigDecimal>): EqResult {
        val q = d(v, 0); val w = d(v, 1); val te = d(v, 2); val tc = d(v, 3)
        if (q <= 0 || w <= 0 || tc <= te) return fail("Cooling and power above zero; condensing above evaporating")
        val cop = q / w; val carnot = (te + 273.15) / (tc - te)
        return EqResult(listOf(r("COP", cop), r("EER (BTU/h per W)", cop * 3.412), r("power per ton (kW/TR)", w / (q / 3.517)), r("tons of refrigeration", q / 3.517), r("heat rejected at the condenser (kW)", q + w), r("Carnot COP", carnot), r("share of the Carnot limit (%)", cop / carnot * 100)), "COP = cooling ÷ electrical input. 1 ton of refrigeration = 3.517 kW. A good chiller reaches 50 to 60 % of Carnot")
    }

    /** MC65: boiler and chimney (v = steam kg/h, steam enthalpy kJ/kg, feed water enthalpy kJ/kg, fuel kg/h, fuel CV kJ/kg, chimney height m, air °C, flue gas °C). */
    fun boiler(v: List<BigDecimal>): EqResult {
        val ms = d(v, 0); val hs = d(v, 1); val hw = d(v, 2); val mf = d(v, 3); val cv = d(v, 4); val h = d(v, 5); val ta = d(v, 6); val tg = d(v, 7)
        if (ms <= 0 || hs <= hw || mf <= 0 || cv <= 0 || h <= 0 || tg <= ta) return fail("Steam, fuel, CV, height above zero; steam enthalpy above feed water; flue gas hotter than air")
        val q = ms * (hs - hw) / 3600
        val eff = ms * (hs - hw) / (mf * cv) * 100
        val ta2 = ta + 273.15; val tg2 = tg + 273.15
        val draft = h * MA.G * 101325 / (287 * ta2) * (1 - ta2 / tg2)
        return EqResult(listOf(r("heat to the steam (kW)", q), r("boiler efficiency, direct (%)", eff), r("steam per kg of fuel", ms / mf), r("boiler horsepower", q / 9.8095), r("chimney draft (Pa)", draft), r("chimney draft (mm of water)", draft / 9.80665)), "Direct method: heat to steam ÷ heat of the fuel. 1 boiler HP = 9.81 kW. Natural draft = H·g·ρair·(1 − Tair/Tgas) with temperatures in kelvin; friction in the stack lowers it")
    }
}
