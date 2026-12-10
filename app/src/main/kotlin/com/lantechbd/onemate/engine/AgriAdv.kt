package com.lantechbd.onemate.engine

import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Shared helpers of the advanced Agriculture calculators. */
internal object AK {
    fun fail(n: String) = ModeFmt.fail(n)
    fun r(l: String, d: Double) = ModeFmt.r(l, d)
    fun text(l: String, v: String) = ModeFmt.text(l, v)
    fun d(v: List<BigDecimal>, i: Int) = v[i].toDouble()
    fun res(note: String, rows: List<EqRow>) = EqResult(rows, note)
    fun pos(v: List<BigDecimal>, vararg i: Int) = i.all { v[it].toDouble() > 0.0 }
    fun nonNeg(v: List<BigDecimal>, vararg i: Int) = i.all { v[it].toDouble() >= 0.0 }
    fun pct(v: List<BigDecimal>, vararg i: Int) = i.all { v[it].toDouble() >= 0.0 && v[it].toDouble() <= 100.0 }
    const val POS = "The values marked for size, weight, price or time must be above zero"
    const val PCT = "A percentage must be 0 to 100"
    /** Hectares from an area box and its unit box (1 decimal, 2 bigha, 3 acre, 4 hectare); null when invalid. */
    fun ha(v: List<BigDecimal>, i: Int): Double? { val a = d(v, i); return if (a <= 0.0) null else Agri.hectares(a, v[i + 1].toInt()) }
    const val BAD_AREA = "Area must be above zero and the unit 1 decimal, 2 bigha, 3 acre or 4 hectare"
}

/**
 * Advanced Agriculture calculators, crop, soil, water, protection and weather part. Textbook or FAO formulas and
 * well-known field rules; every note names its rule so a local value can replace it. Pesticide doses are never given:
 * the label of the product decides.
 */
object AgriAdv {
    private fun fail(n: String) = AK.fail(n)
    private fun r(l: String, d: Double) = AK.r(l, d)
    private fun text(l: String, v: String) = AK.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = AK.d(v, i)
    private fun res(note: String, vararg rows: EqRow) = AK.res(note, rows.toList())

    /** AG84: seed rate from the weight of 1000 grains (v = plants per m², 1000-grain weight g, germination %, purity %, field loss %). */
    fun seedRate1000(v: List<BigDecimal>): EqResult {
        val s = d(v, 0); val tgw = d(v, 1); val g = d(v, 2); val p = d(v, 3); val loss = d(v, 4)
        if (s <= 0.0 || tgw <= 0.0 || g <= 0.0 || g > 100.0 || p <= 0.0 || p > 100.0 || loss < 0.0 || loss >= 100.0) return fail("Plants and grain weight above zero, germination and purity 1 to 100, loss 0 to 99")
        val kg = s * tgw / 100.0 / (g / 100.0 * p / 100.0 * (1.0 - loss / 100.0))
        return res("Seed kg/ha = plants per m² × grain weight ÷ 100 ÷ (germination × purity × (1 − loss))", r("seed rate (kg/ha)", kg), r("seeds per m²", kg / (tgw / 1000.0) / 10.0), r("per decimal (kg)", kg * 0.0040468564224), r("per bigha (kg)", kg * 0.0040468564224 * 33.0))
    }

    /** AG85: drill or planter check from a catch (v = seed caught kg, run length m, rows, row gap cm, wanted kg/ha). */
    fun seederCheck(v: List<BigDecimal>): EqResult {
        val kg = d(v, 0); val len = d(v, 1); val rows = d(v, 2); val gap = d(v, 3); val want = d(v, 4)
        if (!AK.pos(v, 0, 1, 2, 3) || want < 0.0) return fail(AK.POS)
        val area = len * rows * gap / 100.0
        val rate = kg / area * 10000.0
        val out = arrayListOf(r("actual rate (kg/ha)", rate), r("area covered in the run (m²)", area))
        if (want > 0.0) { out += r("error against the wanted rate (%)", (rate - want) / want * 100.0); out += r("change the setting by (×)", want / rate) }
        return res("Catch the seed of all rows over a measured run; rate = seed ÷ (run × rows × gap) × 10 000. Adjust the gate by the factor and repeat", *out.toTypedArray())
    }

    /** AG86: plant density from a count (v = plants counted, row length m, rows counted, row gap cm, wanted plants per m²). */
    fun densityCount(v: List<BigDecimal>): EqResult {
        val n = d(v, 0); val len = d(v, 1); val rows = d(v, 2); val gap = d(v, 3); val want = d(v, 4)
        if (n < 0.0 || !AK.pos(v, 1, 2, 3) || want < 0.0) return fail(AK.POS)
        val den = n / (len * rows * gap / 100.0)
        val out = arrayListOf(r("plants per m²", den), r("plants per hectare", den * 10000.0), r("plants per decimal", den * 40.468564224))
        if (want > 0.0) out += r("against the wanted stand (%)", den / want * 100.0)
        return res("Count in several places and average them. Density = plants ÷ (row length × rows × row gap)", *out.toTypedArray())
    }

    /** AG87: yield from its parts (v = panicles or ears per m², filled grains per ear, 1000-grain weight g, moisture of the grain %, standard moisture %). */
    fun yieldParts(v: List<BigDecimal>): EqResult {
        val e = d(v, 0); val gr = d(v, 1); val tgw = d(v, 2); val m = d(v, 3); val sm = d(v, 4)
        if (!AK.pos(v, 0, 1, 2) || m < 0.0 || m >= 100.0 || sm < 0.0 || sm >= 100.0) return fail(AK.POS)
        val dry = e * gr * tgw / 1000.0 * 10.0
        val atStd = dry * (100.0 - 0.0) / 100.0
        val adj = atStd * (100.0 - m) / (100.0 - sm)
        return res("Yield = ears per m² × grains per ear × grain weight. The grain weight is taken as typed; the moisture change converts to the standard moisture", r("yield at the typed moisture (kg/ha)", dry), r("yield at the standard moisture (kg/ha)", adj), r("in tonnes per hectare", adj / 1000.0), r("per decimal (kg)", adj * 0.0040468564224))
    }

    /** AG88: yield gap (v = potential yield, actual yield, price per kg, area ha). */
    fun yieldGap(v: List<BigDecimal>): EqResult {
        val p = d(v, 0); val a = d(v, 1); val pr = d(v, 2); val ha = d(v, 3)
        if (p <= 0.0 || a < 0.0 || pr < 0.0 || ha <= 0.0) return fail(AK.POS)
        return res("Potential yield is the best plot, the research station or the model value; the gap shows what better management could add", r("yield gap", p - a), r("actual as % of potential", a / p * 100.0), r("value of the gap on the area", (p - a) * pr * ha))
    }

    /** AG89: land equivalent ratio (v = intercrop yield A, B, sole yield A, B). */
    fun ler(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 2, 3) || !AK.nonNeg(v, 0, 1)) return fail("Sole yields above zero, intercrop yields not below zero")
        val a = d(v, 0) / d(v, 2); val b = d(v, 1) / d(v, 3); val l = a + b
        return res("LER = A in mixture ÷ A alone + B in mixture ÷ B alone. Above 1 the mixture uses land better than separate fields", r("partial LER of A", a), r("partial LER of B", b), r("LER", l), text("reading", if (l > 1.0) "mixture is better: ${ModeFmt.num((1.0 - 1.0 / l) * 100.0, 4)} % less land needed" else "separate fields are as good or better"))
    }

    /** AG91: leaf area and harvest index (v = leaf length cm, leaf width cm, leaf shape factor, leaves per plant, plants per m², grain weight, total dry weight). */
    fun leafHarvest(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val w = d(v, 1); val k = d(v, 2); val n = d(v, 3); val pl = d(v, 4); val g = d(v, 5); val tot = d(v, 6)
        if (!AK.pos(v, 0, 1, 2, 3, 4) || g < 0.0 || tot < 0.0 || g > tot) return fail("Sizes above zero; grain weight cannot exceed the total dry weight")
        val lai = l * w * k * n * pl / 10000.0
        val out = arrayListOf(r("leaf area per leaf (cm²)", l * w * k), r("leaf area index (LAI)", lai))
        if (tot > 0.0) out += r("harvest index", g / tot)
        return res("Leaf area = length × width × shape factor (0.75 for cereals, 0.65 for broad leaves). LAI = leaf area per m² of ground; most crops need 3 to 5 at the peak. Harvest index = grain ÷ whole dry plant", *out.toTypedArray())
    }

    /** AG6: weight at another moisture level (v = weight, moisture now %, moisture wanted %). */
    fun weightMoisture(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val a = d(v, 1); val b = d(v, 2)
        if (w <= 0.0 || a < 0.0 || a >= 100.0 || b < 0.0 || b >= 100.0) return fail("Weight above zero, moisture 0 to 99 %")
        return res("New weight = weight × (100 − moisture now) ÷ (100 − moisture wanted)", r("weight at the wanted moisture", w * (100.0 - a) / (100.0 - b)), r("dry matter", w * (100.0 - a) / 100.0), r("water to lose or gain", w - w * (100.0 - a) / (100.0 - b)))
    }

    /** AG8: growing degree days (v = highest °C, lowest °C, base °C, upper cap °C, days, target GDD). */
    fun gdd(v: List<BigDecimal>): EqResult {
        val hi = d(v, 0); val lo = d(v, 1); val base = d(v, 2); val cap = d(v, 3); val days = d(v, 4); val target = d(v, 5)
        if (hi < lo || cap <= base || days <= 0.0 || target < 0.0) return fail("Highest not below lowest, cap above base, days above zero")
        val a = min(hi, cap).coerceAtLeast(base); val b = lo.coerceIn(base, cap)
        val g = max(0.0, (a + b) / 2.0 - base)
        val out = arrayListOf(r("degree days a day", g), r("degree days over the days", g * days))
        if (target > 0.0) out += if (g > 0.0) r("days to reach the target at this weather", target / g) else text("days to reach the target", "never: the weather is too cold")
        return res("Each day: (highest limited to the cap + lowest raised to the base) ÷ 2 − base. Typical base: 10 °C for maize and rice, 5 °C for wheat", *out.toTypedArray())
    }

    /** AG100: fertiliser for a target yield (v = target t/ha, nutrient taken kg per tonne, soil supply kg/ha, efficiency %, nutrient % of the product, area ha). */
    fun targetNutrient(v: List<BigDecimal>): EqResult {
        val y = d(v, 0); val u = d(v, 1); val s = d(v, 2); val e = d(v, 3); val p = d(v, 4); val ha = d(v, 5)
        if (y <= 0.0 || u <= 0.0 || s < 0.0 || e <= 0.0 || e > 100.0 || p <= 0.0 || p > 100.0 || ha <= 0.0) return fail(AK.POS)
        val need = max(0.0, (y * u - s) / (e / 100.0))
        return res("Nutrient to apply = (target × uptake per tonne − soil supply) ÷ efficiency. Uptake: ask the local extension; efficiency is about 40 to 60 % for N, 15 to 25 % for P, 50 to 70 % for K", r("nutrient to apply (kg/ha)", need), r("product (kg/ha)", need / (p / 100.0)), r("product on the whole area (kg)", need / (p / 100.0) * ha))
    }

    /** AG101: nutrient removal and balance (v = yield t/ha, N, P₂O₅, K₂O removed kg per tonne, N, P₂O₅, K₂O applied kg/ha). */
    fun balance(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0) || !AK.nonNeg(v, 1, 2, 3, 4, 5, 6)) return fail(AK.POS)
        val y = d(v, 0)
        val names = listOf("N", "P₂O₅", "K₂O")
        val out = ArrayList<EqRow>()
        for (i in 0..2) { val rem = y * d(v, 1 + i); val bal = d(v, 4 + i) - rem; out += r("${names[i]} removed (kg/ha)", rem); out += r("${names[i]} balance (kg/ha)", bal); out += text("${names[i]} reading", if (bal < 0.0) "mining the soil" else "kept up or building") }
        return AK.res("Balance = applied − removed by the harvested part. A negative balance year after year lowers soil fertility (leaching, fixation and residue return are not counted)", out)
    }

    /** AG102: liquid or foliar feed by ppm (v = wanted ppm, volume L, nutrient % of the product). */
    fun liquidFeed(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2) || d(v, 2) > 100.0) return fail(AK.POS)
        val g = d(v, 0) * d(v, 1) / (d(v, 2) * 10.0)
        return res("1 ppm = 1 mg per litre. Product grams = ppm × litres ÷ (nutrient % × 10). Foliar sprays stay below the label limit to avoid leaf burn", r("product (g)", g), r("nutrient in the tank (g)", d(v, 0) * d(v, 1) / 1000.0), r("per 15 L sprayer (g)", g / d(v, 1) * 15.0))
    }

    /** AG103: fertigation (v = nutrient kg/ha, area ha, number of fertigations, nutrient % of the product, water per fertigation m³). */
    fun fertigation(v: List<BigDecimal>): EqResult {
        val n = d(v, 0); val ha = d(v, 1); val k = d(v, 2); val p = d(v, 3); val w = d(v, 4)
        if (!AK.pos(v, 0, 1, 2, 3, 4) || p > 100.0) return fail(AK.POS)
        val prod = n * ha / (p / 100.0)
        return res("Total product = nutrient × area ÷ nutrient %. Split it over the fertigations; the strength in the water should stay under the crop's limit (EC)", r("product in total (kg)", prod), r("product per fertigation (kg)", prod / k), r("strength in the water (ppm of nutrient)", n * ha / k * 1000.0 / (w * 1000.0) * 1000.0 / 1000.0))
    }

    /** AG104: manure nutrient value (v = fresh manure t, N %, P₂O₅ %, K₂O %, available in the first year %). */
    fun manureValue(v: List<BigDecimal>): EqResult {
        val t = d(v, 0)
        if (t <= 0.0 || !AK.pct(v, 1, 2, 3, 4)) return fail("Tonnes above zero, percentages 0 to 100")
        val a = d(v, 4) / 100.0
        val n = t * 1000.0 * d(v, 1) / 100.0 * a; val p = t * 1000.0 * d(v, 2) / 100.0 * a; val k = t * 1000.0 * d(v, 3) / 100.0 * a
        return res("Nutrient = tonnes × % × availability. Typical fresh cattle manure: N 0.5, P₂O₅ 0.25, K₂O 0.5 %; poultry N 1.5, P₂O₅ 1.2, K₂O 0.8 %", r("available N (kg)", n), r("available P₂O₅ (kg)", p), r("available K₂O (kg)", k), r("urea saved (kg)", n / 0.46), r("TSP saved (kg)", p / 0.46), r("MOP saved (kg)", k / 0.60))
    }

    /** AG105: green manure and legume nitrogen (v = dry biomass t/ha, N % of dry matter, N released the first crop %). */
    fun greenManure(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2) || d(v, 1) > 10.0 || d(v, 2) > 100.0) return fail("Biomass above zero, N % up to 10, release 1 to 100 %")
        val n = d(v, 0) * 1000.0 * d(v, 1) / 100.0
        return res("N in the plant = dry biomass × N %. Dhaincha or sunnhemp often hold 2 to 3 % N; only about 40 to 60 % reaches the next crop", r("N in the biomass (kg/ha)", n), r("N for the next crop (kg/ha)", n * d(v, 2) / 100.0), r("urea saved (kg/ha)", n * d(v, 2) / 100.0 / 0.46))
    }

    /** AG106: SAR, ESP and gypsum (v = Na, Ca, Mg meq/L of the extract, CEC cmol/kg, wanted ESP %, depth cm, bulk density, gypsum purity %). */
    fun sodic(v: List<BigDecimal>): EqResult {
        val na = d(v, 0); val ca = d(v, 1); val mg = d(v, 2); val cec = d(v, 3); val want = d(v, 4); val dep = d(v, 5); val bd = d(v, 6); val pur = d(v, 7)
        if (na < 0.0 || ca + mg <= 0.0 || cec <= 0.0 || want < 0.0 || want >= 100.0 || !AK.pos(v, 5, 6, 7) || pur > 100.0) return fail("Check the values: calcium plus magnesium above zero, purity up to 100")
        val sar = na / sqrt((ca + mg) / 2.0)
        val e = -0.0126 + 0.01475 * sar
        val esp = 100.0 * e / (1.0 + e)
        val out = arrayListOf(r("SAR", sar), r("ESP (%)", esp), text("soil", if (esp > 15.0) "sodic (ESP above 15)" else if (esp > 6.0) "slightly sodic" else "not sodic"))
        if (esp > want) out += r("gypsum needed (t/ha)", 0.086 * (esp - want) * cec * dep / 100.0 * bd / (pur / 100.0))
        return res("ESP from SAR (US Salinity Lab). Gypsum = 0.086 × (ESP − wanted) × CEC × depth(m) × bulk density ÷ purity. Needs good drainage so the sodium can leach out", *out.toTypedArray())
    }

    /** AG107: base saturation (v = Ca, Mg, K, Na cmol/kg, CEC cmol/kg). */
    fun baseSaturation(v: List<BigDecimal>): EqResult {
        if (!AK.nonNeg(v, 0, 1, 2, 3) || !AK.pos(v, 4)) return fail("Cations not below zero and CEC above zero")
        val s = d(v, 0) + d(v, 1) + d(v, 2) + d(v, 3)
        val out = arrayListOf(r("sum of bases (cmol/kg)", s), r("base saturation (%)", s / d(v, 4) * 100.0), r("Ca saturation (%)", d(v, 0) / d(v, 4) * 100.0), r("Mg saturation (%)", d(v, 1) / d(v, 4) * 100.0), r("K saturation (%)", d(v, 2) / d(v, 4) * 100.0), r("sodium saturation (ESP, %)", d(v, 3) / d(v, 4) * 100.0))
        if (d(v, 1) > 0.0) out += r("Ca : Mg ratio", d(v, 0) / d(v, 1))
        return res("Base saturation = bases ÷ CEC. About 70 to 80 % suits most crops; below 50 % the soil is acid and lime pays. Ca : Mg of 3 to 5 is usual", *out.toTypedArray())
    }

    /** AG108: soil loss by RUSLE (v = R, K, slope length m, slope %, C, P). */
    fun rusle(v: List<BigDecimal>): EqResult {
        val rr = d(v, 0); val k = d(v, 1); val l = d(v, 2); val s = d(v, 3); val c = d(v, 4); val p = d(v, 5)
        if (rr <= 0.0 || k <= 0.0 || l <= 0.0 || s <= 0.0 || s > 100.0 || c < 0.0 || c > 1.0 || p < 0.0 || p > 1.0) return fail("R, K, length, slope above zero, slope up to 100 %, C and P between 0 and 1")
        val th = atan(s / 100.0); val sn = sin(th)
        val beta = (sn / 0.0896) / (3.0 * sn.pow(0.8) + 0.56); val m = beta / (1.0 + beta)
        val ls = (l / 22.13).pow(m) * (if (s < 9.0) 10.8 * sn + 0.03 else 16.8 * sn - 0.50)
        val a = rr * k * ls * c * p
        return res("A = R × K × LS × C × P (RUSLE, metric: R in MJ·mm/ha·h·yr, K in t·ha·h/ha·MJ·mm). Tolerable loss is often 5 to 10 t/ha a year", r("slope factor LS", ls), r("soil loss (t/ha a year)", a), text("reading", if (a < 5.0) "low" else if (a < 15.0) "moderate: add cover, contour bunds" else "high: needs terracing, cover or a change of crop"))
    }

    /** AG109: fertiliser spreader (v = tray catch g, tray area m², swath m, speed km/h, wanted kg/ha). */
    fun spreader(v: List<BigDecimal>): EqResult {
        val g = d(v, 0); val a = d(v, 1); val sw = d(v, 2); val sp = d(v, 3); val want = d(v, 4)
        if (g < 0.0 || !AK.pos(v, 1, 2, 3) || want < 0.0) return fail(AK.POS)
        val out = arrayListOf(r("rate in the tray (kg/ha)", g / 1000.0 / a * 10000.0), r("area covered a minute (ha)", sw * sp / 600.0))
        if (want > 0.0) { out += r("flow needed (kg/min)", want * sw * sp / 600.0); if (g > 0.0) out += r("change the setting by (×)", want / (g / 1000.0 / a * 10000.0)) }
        return res("Put a tray on the ground, pass over it and weigh the catch. Flow = rate × swath × speed ÷ 600", *out.toTypedArray())
    }

    /** AG98: soil texture class (v = sand %, silt %, clay %). */
    fun texture(v: List<BigDecimal>): EqResult {
        val sa = d(v, 0); val si = d(v, 1); val cl = d(v, 2)
        if (!AK.pct(v, 0, 1, 2) || Math.abs(sa + si + cl - 100.0) > 1.5) return fail("Sand, silt and clay must add up to 100 %")
        val c = when {
            si + 1.5 * cl < 15 -> "sand"
            si + 1.5 * cl >= 15 && si + 2 * cl < 30 -> "loamy sand"
            (cl in 7.0..19.999 && sa > 52 && si + 2 * cl >= 30) || (cl < 7 && si < 50 && si + 2 * cl >= 30) -> "sandy loam"
            cl >= 7 && cl < 27 && si >= 28 && si < 50 && sa <= 52 -> "loam"
            (si >= 50 && cl >= 12 && cl < 27) || (si >= 50 && si < 80 && cl < 12) -> "silt loam"
            si >= 80 && cl < 12 -> "silt"
            cl >= 20 && cl < 35 && si < 28 && sa > 45 -> "sandy clay loam"
            cl >= 27 && cl < 40 && sa > 20 && sa <= 45 -> "clay loam"
            cl >= 27 && cl < 40 && sa <= 20 -> "silty clay loam"
            cl >= 35 && sa > 45 -> "sandy clay"
            cl >= 40 && si >= 40 -> "silty clay"
            cl >= 40 && sa <= 45 && si < 40 -> "clay"
            else -> "not classified: check the numbers"
        }
        val feel = if (cl >= 40) "heavy, holds water, hard when dry" else if (sa >= 70) "light, drains fast, holds little water" else "medium, usually the easiest to work"
        return res("USDA texture triangle in algorithm form", text("texture class", c), text("workability", feel))
    }

    /** AG99: bulk density and porosity (v = oven-dry soil mass g, core volume cm³, particle density g/cm³, water % of dry mass). */
    fun bulkDensity(v: List<BigDecimal>): EqResult {
        val m = d(v, 0); val vol = d(v, 1); val pd = d(v, 2); val w = d(v, 3)
        if (!AK.pos(v, 0, 1, 2) || w < 0.0) return fail(AK.POS)
        val bd = m / vol
        if (bd >= pd) return fail("Bulk density cannot be as high as the particle density")
        val por = (1.0 - bd / pd) * 100.0
        return res("Bulk density = dry mass ÷ volume. Porosity = 1 − bulk ÷ particle density (2.65 for most mineral soil). Over 1.6 g/cm³ roots struggle in clay and over 1.8 in sand", r("bulk density (g/cm³)", bd), r("porosity (%)", por), r("water by volume (%)", w * bd), r("air-filled pores (%)", por - w * bd), text("reading", if (bd > 1.6) "compacted" else if (bd < 1.1) "loose or rich in organic matter" else "usual"))
    }

    /** AG14: lime by base saturation (v = CEC cmol/kg, base saturation now %, wanted %, depth cm, bulk density, lime value CCE %, area ha). */
    fun lime(v: List<BigDecimal>): EqResult {
        val cec = d(v, 0); val now = d(v, 1); val want = d(v, 2); val dep = d(v, 3); val bd = d(v, 4); val cce = d(v, 5); val ha = d(v, 6)
        if (!AK.pos(v, 0, 3, 4, 5, 6) || !AK.pct(v, 1, 2) || cce > 120.0) return fail("Check the values; lime value up to 120 %")
        if (want <= now) return fail("Soil is already at or above the wanted base saturation")
        val t = (want - now) / 100.0 * cec * 0.05 / 100.0 * 10000.0 * dep / 100.0 * bd / (cce / 100.0)
        return res("Lime = (wanted − now) base saturation × CEC × 0.05 g per meq, over the soil mass of the depth, ÷ lime value. Wanted is usually 60 to 70 %. Spread in 2 or 3 splits if more than 3 t/ha", r("lime (t/ha)", t), r("lime on the area (t)", t * ha), r("per decimal (kg)", t * 1000.0 * 0.0040468564224))
    }

    /** AG15: quick soil test reading (v = pH, organic matter %, EC dS/m, available P ppm (Olsen), exchangeable K cmol/kg). */
    fun soilReading(v: List<BigDecimal>): EqResult {
        val ph = d(v, 0); val om = d(v, 1); val ec = d(v, 2); val p = d(v, 3); val k = d(v, 4)
        if (ph < 3.0 || ph > 11.0 || om < 0.0 || ec < 0.0 || p < 0.0 || k < 0.0) return fail("pH 3 to 11; the others not below zero")
        return res("General classes only; the local soil lab or extension service has its own ranges for each crop", text("pH", if (ph < 5.5) "strongly acid: lime" else if (ph < 6.5) "slightly acid: good for most crops" else if (ph <= 7.5) "neutral: best" else if (ph <= 8.5) "alkaline: iron and zinc may be short" else "strongly alkaline: sodic soil likely"), text("organic matter", if (om < 1.0) "very low" else if (om < 2.0) "low" else if (om < 3.5) "medium" else "high"), text("salinity (EC)", if (ec < 2.0) "none to slight" else if (ec < 4.0) "sensitive crops suffer" else if (ec < 8.0) "many crops suffer" else "only salt-tolerant crops"), text("phosphorus (Olsen)", if (p < 7.0) "low" else if (p < 15.0) "medium" else "high"), text("potassium", if (k < 0.12) "low" else if (k < 0.30) "medium" else "high"))
    }

    /** AG16: salt effect on a crop (v = soil or water EC dS/m, crop threshold EC, loss % for each dS/m above it, water EC for leaching, crop EC tolerance). */
    fun salinity(v: List<BigDecimal>): EqResult {
        val ec = d(v, 0); val th = d(v, 1); val sl = d(v, 2); val ecw = d(v, 3); val ect = d(v, 4)
        if (ec < 0.0 || th < 0.0 || sl < 0.0 || ecw < 0.0 || ect < 0.0) return fail("Values cannot be below zero")
        val loss = if (ec > th) min(100.0, sl * (ec - th)) else 0.0
        val out = arrayListOf(r("yield left (%)", 100.0 - loss), r("salt in the water (ppm TDS, EC × 640)", ec * 640.0), text("reading", if (loss == 0.0) "below the crop's threshold" else if (loss < 10.0) "small loss" else if (loss < 25.0) "clear loss" else "heavy loss"))
        if (ecw > 0.0 && ect > 0.0 && 5.0 * ect > ecw) out += r("leaching fraction needed", ecw / (5.0 * ect - ecw))
        return res("Maas-Hoffman: relative yield = 100 − slope × (EC − threshold). Rice 3.0 and 12 %, wheat 6.0 and 7 %, maize 1.7 and 12 %, tomato 2.5 and 10 % (soil saturation extract)", *out.toTypedArray())
    }

    /** AG115: leaching requirement (v = irrigation water EC, crop EC tolerance (saturation extract), net crop water need mm). */
    fun leaching(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val t = d(v, 1); val n = d(v, 2)
        if (!AK.pos(v, 0, 1, 2)) return fail(AK.POS)
        if (5.0 * t <= w) return fail("The water is too salty for this crop even with leaching")
        val lr = w / (5.0 * t - w)
        return res("LR = ECw ÷ (5 × ECe − ECw) (Rhoades). Extra water on top of the crop need keeps the root zone salt at the tolerated level", r("leaching requirement", lr), r("gross water need (mm)", n / (1.0 - lr)), r("extra water (mm)", n / (1.0 - lr) - n))
    }

    /** AG112: reference evapotranspiration, FAO-56 Penman-Monteith (v = highest °C, lowest °C, mean humidity %, wind m/s at 2 m, sunshine hours, latitude °, day of year, height m). */
    fun et0(v: List<BigDecimal>): EqResult {
        val tx = d(v, 0); val tn = d(v, 1); val rh = d(v, 2); val u = d(v, 3); val sun = d(v, 4); val lat = d(v, 5); val j = d(v, 6); val z = d(v, 7)
        if (tx < tn || rh <= 0.0 || rh > 100.0 || u < 0.0 || sun < 0.0 || lat < -66.0 || lat > 66.0 || j < 1.0 || j > 366.0 || z < -400.0 || z > 5000.0) return fail("Highest not below lowest, humidity 1 to 100, latitude within 66°, day 1 to 366")
        val tm = (tx + tn) / 2.0
        val p = 101.3 * ((293.0 - 0.0065 * z) / 293.0).pow(5.26); val g = 0.000665 * p
        fun es(t: Double) = 0.6108 * exp(17.27 * t / (t + 237.3))
        val delta = 4098.0 * es(tm) / (tm + 237.3).pow(2)
        val esm = (es(tx) + es(tn)) / 2.0; val ea = rh / 100.0 * esm
        val phi = lat * PI / 180.0; val dec = 0.409 * sin(2.0 * PI * j / 365.0 - 1.39); val dr = 1.0 + 0.033 * cos(2.0 * PI * j / 365.0)
        val ws = acos((-tan(phi) * tan(dec)).coerceIn(-1.0, 1.0))
        val ra = 24.0 * 60.0 / PI * 0.0820 * dr * (ws * sin(phi) * sin(dec) + cos(phi) * cos(dec) * sin(ws))
        val nn = 24.0 / PI * ws
        val rs = (0.25 + 0.5 * min(1.0, sun / nn)) * ra; val rso = (0.75 + 2e-5 * z) * ra
        val rns = 0.77 * rs
        val rnl = 4.903e-9 * (((tx + 273.16).pow(4) + (tn + 273.16).pow(4)) / 2.0) * (0.34 - 0.14 * sqrt(ea)) * (1.35 * min(1.0, rs / rso) - 0.35)
        val rn = rns - rnl
        val et = (0.408 * delta * rn + g * 900.0 / (tm + 273.0) * u * (esm - ea)) / (delta + g * (1.0 + 0.34 * u))
        return res("FAO-56 Penman-Monteith for a day (soil heat flux taken as 0). Use the mean wind at 2 m height; multiply by the crop factor Kc for the crop's water need", r("ET₀ (mm/day)", max(0.0, et)), r("day length (hours)", nn), r("solar radiation (MJ/m²/day)", rs))
    }

    /** AG18: irrigation need of a crop (v = ET₀ mm/day, Kc, rain mm, usable part of rain %, irrigation efficiency %, area ha, days). */
    fun cropWater(v: List<BigDecimal>): EqResult {
        val e = d(v, 0); val kc = d(v, 1); val rain = d(v, 2); val ur = d(v, 3); val ef = d(v, 4); val ha = d(v, 5); val days = d(v, 6)
        if (!AK.pos(v, 0, 1, 4, 5, 6) || rain < 0.0 || !AK.pct(v, 3) || ef > 100.0) return fail(AK.POS)
        val etc = e * kc * days; val net = max(0.0, etc - rain * ur / 100.0); val gross = net / (ef / 100.0)
        return res("ETc = ET₀ × Kc. Net need = ETc − usable rain. Gross = net ÷ efficiency (drip 85-90 %, sprinkler 70-75 %, flood 40-60 %). 1 mm on 1 ha = 10 m³", r("crop water use ETc (mm)", etc), r("net irrigation need (mm)", net), r("gross irrigation (mm)", gross), r("volume on the area (m³)", gross * 10.0 * ha), r("an irrigation every … days at 50 mm", if (net > 0.0) 50.0 / (net / days) else 0.0))
    }

    /** AG113: pipe friction and pump power (v = flow L/s, inside diameter mm, length m, Hazen-Williams C, static lift m, pump efficiency %). */
    fun pipePump(v: List<BigDecimal>): EqResult {
        val q = d(v, 0); val dia = d(v, 1); val l = d(v, 2); val c = d(v, 3); val st = d(v, 4); val ef = d(v, 5)
        if (!AK.pos(v, 0, 1, 2, 3, 5) || st < 0.0 || ef > 100.0) return fail(AK.POS)
        val qm = q / 1000.0; val dm = dia / 1000.0
        val hf = 10.67 * l * qm.pow(1.852) / (c.pow(1.852) * dm.pow(4.87))
        val h = st + hf
        return res("Hazen-Williams: hf = 10.67 × L × Q^1.852 ÷ (C^1.852 × D^4.87). C = 150 for PVC, 130 for new steel or iron. Fittings add about 10 % to the loss. Water velocity should stay below 2 m/s", r("friction loss (m)", hf), r("velocity (m/s)", qm / (PI * dm * dm / 4.0)), r("total head (m)", h), r("pump shaft power (kW)", 9.81 * qm * h / (ef / 100.0)))
    }

    /** AG114: sprinkler or drip uniformity from catch cans (v = eight can catches in mL or mm). */
    fun uniformity(v: List<BigDecimal>): EqResult {
        if (!AK.nonNeg(v, 0, 1, 2, 3, 4, 5, 6, 7)) return fail("Catches cannot be below zero")
        val x = (0..7).map { d(v, it) }; val m = x.average()
        if (m <= 0.0) return fail("At least one can must hold water")
        val cu = 100.0 * (1.0 - x.sumOf { Math.abs(it - m) } / x.size / m)
        val low = x.sorted().take(2).average()
        val du = 100.0 * low / m
        return res("Christiansen CU = 100 × (1 − mean deviation ÷ mean). DU = low quarter ÷ mean. CU above 85 % is good, below 70 % poor", r("mean catch", m), r("uniformity CU (%)", cu), r("distribution uniformity DU (%)", du), text("reading", if (cu >= 85.0) "good" else if (cu >= 70.0) "fair: check nozzles, pressure and wind" else "poor: fix the system"))
    }

    /** AG117: furrow irrigation depth (v = flow L/s per furrow, hours, furrow length m, furrow spacing m, depth wanted mm). */
    fun furrow(v: List<BigDecimal>): EqResult {
        val q = d(v, 0); val h = d(v, 1); val l = d(v, 2); val s = d(v, 3); val want = d(v, 4)
        if (!AK.pos(v, 0, 1, 2, 3) || want < 0.0) return fail(AK.POS)
        val vol = q * h * 3.6
        val depth = vol / (l * s) * 1000.0
        val out = arrayListOf(r("water per furrow (m³)", vol), r("depth applied (mm)", depth))
        if (want > 0.0) out += r("hours for the wanted depth", want * l * s / 1000.0 / (q * 3.6))
        return res("Depth = flow × time ÷ (furrow length × spacing). Losses at the tail and deep drainage are not counted; cut the stream back when the water reaches the end", *out.toTypedArray())
    }

    /** AG118: farm pond (v = top length m, top width m, depth m, side slope (horizontal for 1 vertical), area irrigated ha, depth per irrigation mm). */
    fun farmPond(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val w = d(v, 1); val h = d(v, 2); val z = d(v, 3); val ha = d(v, 4); val mm = d(v, 5)
        if (!AK.pos(v, 0, 1, 2) || z < 0.0 || ha < 0.0 || mm < 0.0 || l <= 2 * z * h || w <= 2 * z * h) return fail("Sizes above zero and the bottom must stay open (top size more than 2 × slope × depth)")
        val bl = l - 2 * z * h; val bw = w - 2 * z * h
        val a1 = l * w; val a2 = bl * bw; val am = (l - z * h) * (w - z * h)
        val vol = h / 6.0 * (a1 + 4.0 * am + a2)
        val out = arrayListOf(r("bottom length (m)", bl), r("bottom width (m)", bw), r("volume (m³)", vol), r("water surface (m²)", a1))
        if (ha > 0.0 && mm > 0.0) out += r("irrigations the pond can give", vol * 0.8 / (ha * 10.0 * mm))
        return res("Volume by the prismoidal rule. 80 % of the volume is taken as usable after seepage and evaporation", *out.toTypedArray())
    }

    /** AG119: rainwater harvesting (v = roof or catchment m², yearly rain mm, runoff coefficient, first flush mm per rain, rainy days, daily demand L). */
    fun rainHarvest(v: List<BigDecimal>): EqResult {
        val a = d(v, 0); val rain = d(v, 1); val c = d(v, 2); val ff = d(v, 3); val days = d(v, 4); val dem = d(v, 5)
        if (!AK.pos(v, 0, 1, 2) || c > 1.0 || ff < 0.0 || days < 0.0 || dem < 0.0) return fail("Area, rain and coefficient (up to 1) above zero")
        val y = max(0.0, a * c * (rain - ff * days)) / 1000.0
        val out = arrayListOf(r("harvest in a year (m³)", y), r("per day on average (L)", y * 1000.0 / 365.0))
        if (dem > 0.0) out += r("days of demand it covers", y * 1000.0 / dem)
        return res("Harvest = area × runoff coefficient × (rain − first flush). Coefficient 0.8-0.9 for tin or tile roof, 0.3-0.5 for packed earth. Tank size follows the dry spell, not the yearly total", *out.toTypedArray())
    }

    /** AG121: water productivity (v = yield kg, water used m³, price per kg). */
    fun waterProductivity(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1) || d(v, 2) < 0.0) return fail(AK.POS)
        val wp = d(v, 0) / d(v, 1)
        return res("Crop per drop = yield ÷ water. Rice is about 0.3 to 0.6 kg/m³, wheat 0.8 to 1.2, vegetables 3 to 10", r("kg per m³", wp), r("m³ per kg", 1.0 / wp), r("income per m³", wp * d(v, 2)))
    }

    /** AG122: drain spacing by Hooghoudt (v = soil conductivity m/day, equivalent depth m, height of water table midway above the drains m, drainage rate m/day). */
    fun drainSpacing(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3)) return fail(AK.POS)
        val k = d(v, 0); val de = d(v, 1); val h = d(v, 2); val q = d(v, 3)
        val l = sqrt((8.0 * k * de * h + 4.0 * k * h * h) / q)
        return res("Hooghoudt: L² = (8·K·d·h + 4·K·h²) ÷ q, one soil layer. A drainage rate q of 0.005 to 0.01 m/day is usual for crops. Get d from the Hooghoudt tables for your pipe depth", r("drain spacing (m)", l), r("drain length per hectare (m)", 10000.0 / l))
    }

    /** AG24: sprayer calibration (v = nozzle flow L/min, number of nozzles, speed km/h, swath m, tank L). */
    fun sprayerCalibration(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4)) return fail(AK.POS)
        val lha = d(v, 0) * d(v, 1) * 600.0 / (d(v, 2) * d(v, 3))
        return res("Spray volume = total nozzle flow × 600 ÷ (speed × swath). Measure the flow of each nozzle in a minute; replace any that is 10 % off. The product amount per tank comes from the label", r("spray volume (L/ha)", lha), r("area one tank covers (ha)", d(v, 4) / lha), r("tanks for 1 hectare", lha / d(v, 4)), r("area an hour (ha)", d(v, 2) * d(v, 3) / 10.0))
    }

    /** AG25: economic injury level (v = control cost per ha, price per kg, yield kg/ha, loss % of yield for each pest per plant, control success %). */
    fun injuryLevel(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4) || d(v, 4) > 100.0) return fail(AK.POS)
        val eil = d(v, 0) / (d(v, 1) * d(v, 2) * d(v, 3) / 100.0 * d(v, 4) / 100.0)
        return res("EIL = cost ÷ (price × yield × loss per pest × success). Treat when the count reaches about 80 % of this (the action threshold)", r("economic injury level (pests per plant)", eil), r("action threshold (80 %)", eil * 0.8))
    }

    /** AG125: nozzle flow for a job (v = spray volume L/ha, speed km/h, nozzle gap cm, test pressure bar, flow at test pressure L/min, new pressure bar). */
    fun nozzleFlow(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4, 5)) return fail(AK.POS)
        val need = d(v, 0) * d(v, 1) * d(v, 2) / 100.0 / 600.0
        val atNew = d(v, 4) * sqrt(d(v, 5) / d(v, 3))
        return res("Flow per nozzle = L/ha × speed × nozzle gap(m) ÷ 600. Flow changes with the square root of pressure, so to double the flow you need four times the pressure", r("flow needed per nozzle (L/min)", need), r("flow of your nozzle at the new pressure (L/min)", atNew), r("pressure to give the needed flow (bar)", d(v, 3) * (need / d(v, 4)).pow(2)))
    }

    /** AG126: drone spray plan (v = area ha, swath m, speed m/s, volume L/ha, tank L, minutes lost on each refill and turn). */
    fun dronePlan(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4) || d(v, 5) < 0.0) return fail(AK.POS)
        val loads = Math.ceil(d(v, 0) * d(v, 3) / d(v, 4) - 1e-9)
        val fly = d(v, 1) * d(v, 2) * 3600.0 / 10000.0
        val ha = d(v, 0) / (d(v, 0) / fly * 60.0 + loads * d(v, 5)) * 60.0
        return res("Field rate = swath × speed. Real rate adds the minutes lost per refill. Follow the aviation and pesticide rules of your country; a licensed operator may be required", r("flying rate (ha/h)", fly), r("tank loads", loads), r("total time (hours)", d(v, 0) / fly + loads * d(v, 5) / 60.0), r("real rate with refills (ha/h)", ha), r("spray liquid (L)", d(v, 0) * d(v, 3)))
    }

    /** AG127: pest survey (v = plants looked at, plants with the pest, pests counted in all, action threshold per plant, field area ha). */
    fun pestSurvey(v: List<BigDecimal>): EqResult {
        val n = d(v, 0); val inf = d(v, 1); val tot = d(v, 2); val th = d(v, 3)
        if (n <= 0.0 || inf < 0.0 || inf > n || tot < 0.0 || th < 0.0) return fail("Plants looked at above zero; infested plants not above that")
        val m = tot / n
        val out = arrayListOf(r("plants with the pest (%)", inf / n * 100.0), r("pests per plant", m))
        if (th > 0.0) out += text("against the threshold", if (m >= th) "at or above: act as the local advice says" else if (m >= th * 0.8) "close: look again in 3 to 5 days" else "below: keep watching")
        return res("Look at 5 plants in each of at least 10 spots on a zigzag path (50 plants minimum). Thresholds come from the local plant protection service", *out.toTypedArray())
    }

    /** AG128: disease severity index (v = plants of grade 0, 1, 2, 3, 4). */
    fun diseaseIndex(v: List<BigDecimal>): EqResult {
        if (!AK.nonNeg(v, 0, 1, 2, 3, 4)) return fail("Counts cannot be below zero")
        val n = (0..4).sumOf { d(v, it) }
        if (n <= 0.0) return fail("Type at least one plant")
        val sum = (0..4).sumOf { it * d(v, it) }
        return res("Index = Σ(grade × plants) ÷ (highest grade × all plants) × 100, with grades 0 healthy to 4 worst", r("disease severity index (%)", sum / (4.0 * n) * 100.0), r("plants affected (%)", (n - d(v, 0)) / n * 100.0), text("reading", if (sum / (4.0 * n) * 100.0 < 10.0) "light" else if (sum / (4.0 * n) * 100.0 < 30.0) "moderate" else "heavy"))
    }

    /** AG129: traps (v = area ha, distance between traps m, lure life days, season days). */
    fun traps(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3)) return fail(AK.POS)
        val n = Math.ceil(d(v, 0) * 10000.0 / (d(v, 1) * d(v, 1)) - 1e-9)
        return res("One trap for each square of the chosen distance (20 m for fruit-fly and moth traps, 10 m for sticky traps). Put them at plant height", r("traps for the field", n), r("traps per hectare", 10000.0 / (d(v, 1) * d(v, 1))), r("lure changes in the season per trap", Math.ceil(d(v, 3) / d(v, 2) - 1e-9)), r("lures in total", n * Math.ceil(d(v, 3) / d(v, 2) - 1e-9)))
    }

    /** AG131: weed control effect and cost (v = weed dry weight untreated g/m², treated g/m², yield gain kg/ha, price per kg, cost of the control per ha). */
    fun weedControl(v: List<BigDecimal>): EqResult {
        val u = d(v, 0); val t = d(v, 1); val g = d(v, 2); val p = d(v, 3); val c = d(v, 4)
        if (u <= 0.0 || t < 0.0 || g < 0.0 || p < 0.0 || c < 0.0) return fail(AK.POS)
        return res("Weed control efficiency = (untreated − treated) ÷ untreated × 100. Net gain = yield gain × price − cost", r("weed control efficiency (%)", (u - t) / u * 100.0), r("extra income (per ha)", g * p), r("net gain (per ha)", g * p - c), r("benefit : cost", if (c > 0.0) g * p / c else 0.0))
    }

    /** AG133: benefit and cost of a control (v = yield saved kg/ha, price per kg, cost per ha, area ha). */
    fun controlBenefit(v: List<BigDecimal>): EqResult {
        if (d(v, 0) < 0.0 || !AK.pos(v, 1, 2, 3)) return fail(AK.POS)
        val b = d(v, 0) * d(v, 1)
        return res("Worth doing when benefit is clearly above the cost (ratio above 2 leaves room for error)", r("benefit per ha", b), r("net per ha", b - d(v, 2)), r("benefit : cost", b / d(v, 2)), r("net on the area", (b - d(v, 2)) * d(v, 3)))
    }

    /** AG135: dew point and frost (v = air °C, humidity %, expected night low °C). */
    fun dewFrost(v: List<BigDecimal>): EqResult {
        val t = d(v, 0); val rh = d(v, 1); val low = d(v, 2)
        if (rh <= 0.0 || rh > 100.0 || t < -40.0 || t > 60.0) return fail("Humidity 1 to 100 %, temperature -40 to 60 °C")
        val g = ln(rh / 100.0) + 17.62 * t / (243.12 + t)
        val td = 243.12 * g / (17.62 - g)
        val reading = if (low <= -2.0) "hard frost likely: crops are at risk" else if (low <= 0.0) "light frost likely: cover tender crops" else if (low <= 3.0 && td <= low + 1.0) "frost possible on clear calm ground (ground can be 3 °C colder than the air)" else "no frost expected"
        return res("Dew point by the Magnus formula. Frost forms on clear, calm nights when the air near the ground cools below 0 °C; irrigating before the night, smoke or cover helps", r("dew point (°C)", td), r("cooling room to the dew point (°C)", t - td), text("frost", reading))
    }

    /** AG136: heat stress days (v = critical temperature °C, highest temperature of 7 days). */
    fun heatStress(v: List<BigDecimal>): EqResult {
        val c = d(v, 0)
        val days = (1..7).map { d(v, it) }
        val over = days.filter { it > c }
        return res("Typical critical highs: rice flowering 35 °C, wheat grain filling 30 °C, maize pollen 35 °C, tomato fruit set 32 °C, potato tuber 25 °C", r("hot days of 7", over.size.toDouble()), r("heat degrees above the limit", over.sumOf { it - c }), r("hottest day (°C)", days.max()), text("reading", if (over.isEmpty()) "no stress" else if (over.size <= 2) "short stress: irrigate in the evening" else "long stress: expect yield loss, use shade or mulch"))
    }

    /** AG137: chill hours (v = highest °C, lowest °C, days). */
    fun chill(v: List<BigDecimal>): EqResult {
        val hi = d(v, 0); val lo = d(v, 1); val days = d(v, 2)
        if (hi < lo || days <= 0.0) return fail("Highest not below lowest; days above zero")
        val mean = (hi + lo) / 2.0; val amp = (hi - lo) / 2.0
        val h = (0..23).count { val t = mean + amp * sin(2.0 * PI * (it - 9.0) / 24.0); t > 0.0 && t <= 7.2 }
        return res("Hours between 0 and 7.2 °C, estimated from a sine curve between the day's lowest and highest. Apple needs about 800-1500, peach 400-900, mango and lychee almost none", r("chill hours a day", h.toDouble()), r("chill hours in the days", h * days))
    }

    /** AG138: day length and sunrise (v = latitude °, day of the year). */
    fun dayLength(v: List<BigDecimal>): EqResult {
        val lat = d(v, 0); val j = d(v, 1)
        if (lat < -66.0 || lat > 66.0 || j < 1.0 || j > 366.0) return fail("Latitude within 66° and day 1 to 366")
        val p = asin(0.39795 * cos(0.2163108 + 2.0 * atan(0.9671396 * tan(0.00860 * (j - 186.0)))))
        val phi = lat * PI / 180.0
        val dl = 24.0 - 24.0 / PI * acos(((sin(0.8333 * PI / 180.0) + sin(phi) * sin(p)) / (cos(phi) * cos(p))).coerceIn(-1.0, 1.0))
        fun hm(x: Double): String { val m = Math.round(x * 60.0).toInt(); return "%d:%02d".format(m / 60, m % 60) }
        return res("Day length by the Forsythe (CBM) model. Rajshahi is at about 24.4° N. Times are solar time (noon is 12:00); local clock time differs by your longitude", r("day length (hours)", dl), text("sunrise (solar time)", hm(12.0 - dl / 2.0)), text("sunset (solar time)", hm(12.0 + dl / 2.0)))
    }

    /** AG139: rain deficit (v = rain this period mm, normal for the period mm, crop need for the period mm). */
    fun rainDeficit(v: List<BigDecimal>): EqResult {
        if (d(v, 0) < 0.0 || !AK.pos(v, 1, 2)) return fail(AK.POS)
        val pct = d(v, 0) / d(v, 1) * 100.0
        return res("Percent of normal: above 75 normal, 50 to 75 dry, below 50 very dry (a simple guide, not the SPI). The deficit is what irrigation must supply", r("rain as % of normal", pct), text("reading", if (pct >= 75.0) "normal" else if (pct >= 50.0) "dry" else "severe drought"), r("deficit against the crop need (mm)", max(0.0, d(v, 2) - d(v, 0))), r("deficit in m³ per hectare", max(0.0, d(v, 2) - d(v, 0)) * 10.0))
    }

    /** AG4: seedlings and nursery bed (v = field area, unit, plant gap cm, row gap cm, extra %, seedlings per m² of nursery). */
    fun nursery(v: List<BigDecimal>): EqResult {
        val ha = AK.ha(v, 0) ?: return fail(AK.BAD_AREA)
        if (!AK.pos(v, 2, 3, 5) || d(v, 4) < 0.0) return fail(AK.POS)
        val n = ha * 10000.0 / (d(v, 2) / 100.0 * d(v, 3) / 100.0)
        val need = n * (1.0 + d(v, 4) / 100.0)
        return res("Seedlings = field area ÷ (plant gap × row gap) plus the extra for losses. Bed area = seedlings ÷ seedlings per m² (400 to 800 for vegetables, 700 for rice wet beds)", r("plants in the field", n), r("seedlings to raise", need), r("nursery bed (m²)", need / d(v, 5)))
    }

    /** AG7: crop calendar (v = sowing day, month, year, days to flowering, days to harvest, days to second irrigation or top dressing). */
    fun cropCalendar(v: List<BigDecimal>): EqResult {
        val c = ModeFmt.date(v[0].toInt(), v[1].toInt(), v[2].toInt()) ?: return fail("Not a real date")
        if (!AK.pos(v, 3, 4) || d(v, 5) < 0.0) return fail(AK.POS)
        val out = arrayListOf(text("flowering about", ModeFmt.dayText(c, d(v, 3).toInt())), text("harvest about", ModeFmt.dayText(c, d(v, 4).toInt())))
        if (d(v, 5) > 0.0) out += text("top dressing or irrigation about", ModeFmt.dayText(c, d(v, 5).toInt()))
        return res("Counts days from sowing; transplanted rice counts from transplanting. The variety's own days decide, so type what the seed packet says", *out.toTypedArray())
    }

    /** AG94: field trial summary (v = six plot yields). */
    fun trialStats(v: List<BigDecimal>): EqResult {
        if (!AK.nonNeg(v, 0, 1, 2, 3, 4, 5)) return fail("Yields cannot be below zero")
        val x = (0..5).map { d(v, it) }; val m = x.average()
        if (m <= 0.0) return fail("Type some yields")
        val sd = sqrt(x.sumOf { (it - m) * (it - m) } / 5.0)
        return res("Plot yields of one treatment (or one field). CV below 10 % is good, above 20 % means the field varied too much to trust small differences", r("mean", m), r("standard deviation", sd), r("coefficient of variation (%)", sd / m * 100.0), r("standard error", sd / sqrt(6.0)), r("95 % range of the mean (±)", 2.571 * sd / sqrt(6.0)))
    }

    /** AG79: share a land by ratio (v = total area, ratio of party A, B, C, D; 0 skips). */
    fun splitLand(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0) || !AK.nonNeg(v, 1, 2, 3, 4) || (1..4).sumOf { d(v, it) } <= 0.0) return fail("Area above zero and at least one share above zero")
        val s = (1..4).sumOf { d(v, it) }
        val out = ArrayList<EqRow>()
        for (i in 1..4) if (d(v, i) > 0.0) out += r("part ${"ABCD"[i - 1]} (same unit as the total)", d(v, 0) * d(v, i) / s)
        return AK.res("Total × share ÷ sum of shares. Use any area unit; the answers come in the same unit. The legal share comes from the law or the deed, not from this app", out)
    }

    /** AG80: levelling earthwork (v = length m, width m, slope % (rise over the length), cost per m³). */
    fun levelling(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1) || d(v, 2) < 0.0 || d(v, 3) < 0.0) return fail(AK.POS)
        val rise = d(v, 0) * d(v, 2) / 100.0
        val vol = d(v, 0) * d(v, 1) * rise / 4.0
        return res("To a plane of the same slope with balanced cut and fill, the mean cut is about a quarter of the height difference. The real earthwork needs a grid survey", r("height difference over the length (m)", rise), r("soil to cut and move (m³)", vol), r("deepest cut at the high end (m)", rise / 2.0), r("cost", vol * d(v, 3)))
    }

    /** AG81: fence (v = perimeter m, post gap m, wire strands, gates, gate width m). */
    fun fence(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2) || d(v, 3) < 0.0 || d(v, 4) < 0.0) return fail(AK.POS)
        val len = max(0.0, d(v, 0) - d(v, 3) * d(v, 4))
        val posts = Math.ceil(len / d(v, 1) - 1e-9) + d(v, 3) * 2.0
        return res("Posts = fence length ÷ gap (+ 2 for each gate). Add 5 % to the wire for knots and slope. Corner and gate posts should be stronger and braced", r("posts", posts), r("wire (m)", len * d(v, 2) * 1.05), r("fence length (m)", len), r("staples or ties (about 2 per post per strand)", posts * d(v, 2) * 2.0))
    }

    /** AG82: field blocks (v = field length m, field width m, plot length m, plot width m, bund width m). */
    fun blocks(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3) || d(v, 4) < 0.0) return fail(AK.POS)
        val nl = Math.floor((d(v, 0) + d(v, 4)) / (d(v, 2) + d(v, 4)) + 1e-9); val nw = Math.floor((d(v, 1) + d(v, 4)) / (d(v, 3) + d(v, 4)) + 1e-9)
        if (nl < 1.0 || nw < 1.0) return fail("The plot is bigger than the field")
        val used = nl * nw * d(v, 2) * d(v, 3)
        return res("Plots fit along each side with a bund between them. The area lost is the bunds and the leftover strips", r("plots along the length", nl), r("plots along the width", nw), r("plots in all", nl * nw), r("area in plots (m²)", used), r("area lost to bunds and strips (%)", (1.0 - used / (d(v, 0) * d(v, 1))) * 100.0))
    }
}
