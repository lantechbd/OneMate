package com.lantechbd.onemate.engine

import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Advanced Agriculture calculators, money, trees, protected growing and climate part. Plain arithmetic and published
 * formulas; typical values appear in the notes so a local value can be typed in their place.
 */
object AgriAdv3 {
    private fun fail(n: String) = AK.fail(n)
    private fun r(l: String, d: Double) = AK.r(l, d)
    private fun text(l: String, v: String) = AK.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = AK.d(v, i)
    private fun res(note: String, vararg rows: EqRow) = AK.res(note, rows.toList())

    /** AG29: break-even (v = cost per ha, yield kg/ha, selling price per kg). */
    fun breakEven(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2)) return fail(AK.POS)
        return res("Break-even price = cost ÷ yield. Break-even yield = cost ÷ price. Count all costs, even family labour and land rent", r("break-even price per kg", d(v, 0) / d(v, 1)), r("break-even yield (kg/ha)", d(v, 0) / d(v, 2)), r("profit per ha now", d(v, 1) * d(v, 2) - d(v, 0)), r("profit margin (%)", (d(v, 1) * d(v, 2) - d(v, 0)) / (d(v, 1) * d(v, 2)) * 100.0))
    }

    /** AG30: labour days and wages (v = area ha, man-days per ha, wage per day, workers available, hours per day of work, hours in a standard day). */
    fun labour(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4, 5)) return fail(AK.POS)
        val days = d(v, 0) * d(v, 1) * d(v, 5) / d(v, 4)
        return res("Man-days = area × man-days per ha. Usual man-days per ha: rice transplanting 25-30, rice harvest 30-40, weeding 15-25, jute harvest and retting 100 or more", r("man-days", days), r("wages", days * d(v, 2)), r("days to finish with the workers", days / d(v, 3)), r("wage per ha", d(v, 1) * d(v, 2)))
    }

    /** AG32: share of the crop between owner and farmer (v = crop value, owner share %, farmer's input cost, owner's input cost, cost shared between both: 1 yes 0 no). */
    fun sharing(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0) || !AK.pct(v, 1) || d(v, 2) < 0.0 || d(v, 3) < 0.0) return fail(AK.POS)
        val total = d(v, 0); val o = total * d(v, 1) / 100.0; val f = total - o
        val shared = v[4].toInt() == 1
        val c = d(v, 2) + d(v, 3)
        val on = if (shared) o - c * d(v, 1) / 100.0 else o - d(v, 3)
        val fn = if (shared) f - c * (100.0 - d(v, 1)) / 100.0 else f - d(v, 2)
        return res("Common local rules: half and half, with the owner paying the seed and fertiliser and the farmer the labour; or one-third to the owner if the farmer pays all. Write the agreement down", r("owner's share of the crop", o), r("farmer's share of the crop", f), r("owner's net after costs", on), r("farmer's net after costs", fn))
    }

    /** AG234: two crops compared (v = yield A kg/ha, price A, cost A per ha, yield B, price B, cost B, days A, days B). */
    fun compareCrops(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4, 5, 6, 7)) return fail(AK.POS)
        val a = d(v, 0) * d(v, 1) - d(v, 2); val b = d(v, 3) * d(v, 4) - d(v, 5)
        return res("Profit per ha = yield × price − cost. Profit per day shows which crop uses the land time better; consider risk, water and the next crop too", r("profit A per ha", a), r("profit B per ha", b), r("profit A per day", a / d(v, 6)), r("profit B per day", b / d(v, 7)), r("benefit : cost A", d(v, 0) * d(v, 1) / d(v, 2)), r("benefit : cost B", d(v, 3) * d(v, 4) / d(v, 5)), text("better per day", if (a / d(v, 6) >= b / d(v, 7)) "crop A" else "crop B"))
    }

    /** AG237: partial budget (v = extra income, saved cost, lost income, extra cost). */
    fun partialBudget(v: List<BigDecimal>): EqResult {
        if (!AK.nonNeg(v, 0, 1, 2, 3)) return fail("Values cannot be below zero")
        val plus = d(v, 0) + d(v, 1); val minus = d(v, 2) + d(v, 3)
        return res("Partial budget for a change: gains (extra income + saved cost) minus losses (lost income + extra cost). Positive means the change pays; look only at what changes", r("gains", plus), r("losses", minus), r("net change", plus - minus), text("reading", if (plus > minus) "worth doing" else "does not pay"))
    }

    /** AG238: price and yield risk (v = expected yield kg/ha, expected price per kg, cost per ha, yield swing %, price swing %). */
    fun risk(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2) || !AK.pct(v, 3, 4)) return fail(AK.POS)
        val base = d(v, 0) * d(v, 1) - d(v, 2)
        val worst = d(v, 0) * (1.0 - d(v, 3) / 100.0) * d(v, 1) * (1.0 - d(v, 4) / 100.0) - d(v, 2)
        val best = d(v, 0) * (1.0 + d(v, 3) / 100.0) * d(v, 1) * (1.0 + d(v, 4) / 100.0) - d(v, 2)
        return res("Worst case: both fall by the swing. Best case: both rise. If the worst case is a deep loss, think of insurance, a contract price or a cheaper input plan", r("expected profit per ha", base), r("worst case", worst), r("best case", best), r("price that covers cost in the worst yield", d(v, 2) / (d(v, 0) * (1.0 - d(v, 3) / 100.0))))
    }

    /** AG239: yield-index insurance (v = insured yield kg/ha, actual yield kg/ha, sum insured per ha, premium % of the sum insured, area ha). */
    fun insurance(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 2, 4) || d(v, 1) < 0.0 || !AK.pct(v, 3)) return fail(AK.POS)
        val short = max(0.0, (d(v, 0) - d(v, 1)) / d(v, 0))
        return res("Area-yield index idea: payout = shortfall ÷ insured yield × sum insured. Real schemes use the area average yield from crop-cutting and have their own deductible; read the policy", r("shortfall (%)", short * 100.0), r("premium on the area", d(v, 2) * d(v, 3) / 100.0 * d(v, 4)), r("payout on the area", short * d(v, 2) * d(v, 4)), r("net after premium", short * d(v, 2) * d(v, 4) - d(v, 2) * d(v, 3) / 100.0 * d(v, 4)))
    }

    /** AG66: orchard layout (v = area, unit, row gap m, plant gap m, layout 1 square 2 triangular, pit size cm). */
    fun orchard(v: List<BigDecimal>): EqResult {
        val ha = AK.ha(v, 0) ?: return fail(AK.BAD_AREA)
        if (!AK.pos(v, 2, 3, 5) || v[4].toInt() !in 1..2) return fail("Gaps above zero; layout 1 or 2")
        val per = if (v[4].toInt() == 1) d(v, 2) * d(v, 3) else d(v, 2) * d(v, 3) * 0.866
        val n = Math.floor(ha * 10000.0 / per)
        val pit = (d(v, 5) / 100.0).pow(3)
        return res("Square: plants = area ÷ (row gap × plant gap). Triangular (equilateral) holds about 15 % more plants on the same land. Dig pits a month early and fill with topsoil, 10-20 kg manure and a little TSP", r("plants", n), r("plants per hectare", n / ha), r("pit volume each (m³)", pit), r("soil to dig for all pits (m³)", pit * n), r("manure at 15 kg per pit (kg)", n * 15.0))
    }

    /** AG67: tree fertiliser by age (v = tree age years, years to reach full dose, full dose N g, P₂O₅ g, K₂O g, trees). */
    fun treeFertiliser(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 5) || !AK.nonNeg(v, 2, 3, 4)) return fail(AK.POS)
        val f = min(1.0, d(v, 0) / d(v, 1))
        val n = d(v, 2) * f; val p = d(v, 3) * f; val k = d(v, 4) * f
        return res("Dose grows in step with the tree's age until it reaches the full dose (a common practice: age ÷ years to full, then fixed). Give in 2 to 3 splits around the tree's drip line, not at the trunk", r("share of the full dose", f), r("urea per tree (g)", n / 0.46), r("TSP per tree (g)", p / 0.46), r("MOP per tree (g)", k / 0.60), r("urea for all trees (kg)", n / 0.46 * d(v, 5) / 1000.0), r("TSP for all trees (kg)", p / 0.46 * d(v, 5) / 1000.0), r("MOP for all trees (kg)", k / 0.60 * d(v, 5) / 1000.0))
    }

    /** AG69: nursery cost (v = seedlings started, loss %, cost of soil and media, bags or trays, labour, other, selling price each). */
    fun nurseryCost(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 6) || !AK.pct(v, 1) || d(v, 1) >= 100.0 || !AK.nonNeg(v, 2, 3, 4, 5)) return fail(AK.POS)
        val ok = d(v, 0) * (1.0 - d(v, 1) / 100.0); val cost = d(v, 2) + d(v, 3) + d(v, 4) + d(v, 5)
        return res("Cost per sale-ready plant = all costs ÷ survivors", r("plants ready", ok), r("cost per plant", cost / ok), r("income", ok * d(v, 6)), r("profit", ok * d(v, 6) - cost), r("break-even selling price", cost / ok))
    }

    /** AG246: graft success (v = grafts made, grafts that took, plants wanted). */
    fun graft(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 2) || d(v, 1) < 0.0 || d(v, 1) > d(v, 0)) return fail("Grafts that took cannot exceed grafts made")
        val s = d(v, 1) / d(v, 0)
        return res("Success = taken ÷ made. Mango veneer grafting often gives 60-80 %, cuttings vary much more", r("success (%)", s * 100.0), r("grafts to make for the wanted plants", if (s > 0.0) Math.ceil(d(v, 2) / s - 1e-9) else 0.0), r("scions needed", if (s > 0.0) Math.ceil(d(v, 2) / s - 1e-9) else 0.0))
    }

    /** AG248: succession planting (v = harvest window in weeks, days a sowing gives harvest, days between sowings, area for the whole supply). */
    fun succession(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3)) return fail(AK.POS)
        val n = Math.ceil((d(v, 0) * 7.0 - d(v, 1)) / d(v, 2) - 1e-9) + 1.0
        val k = max(1.0, n)
        return res("Number of sowings = (window − harvest span of one sowing) ÷ gap + 1. Spread the area evenly so each sowing gives the same weekly harvest", r("sowings", k), r("area for each sowing", d(v, 3) / k), r("last sowing after (days)", (k - 1.0) * d(v, 2)))
    }

    /** AG249: trellis (v = row length m, number of rows, post gap m, wires per row, end posts extra per row). */
    fun trellis(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3) || d(v, 4) < 0.0) return fail(AK.POS)
        val posts = (Math.ceil(d(v, 0) / d(v, 2) - 1e-9) + 1.0 + d(v, 4)) * d(v, 1)
        return res("Posts every 4 to 6 m for vines and tomatoes, braced end posts. Add 5 % to the wire for tying off", r("posts", posts), r("wire (m)", d(v, 0) * d(v, 1) * d(v, 3) * 1.05), r("rows of end anchors", d(v, 1) * 2.0))
    }

    /** AG250: roof garden load (v = roof area m², safe load kg/m² from the engineer, soil depth cm, soil weight kg/m³ when wet, other load kg/m² (pots, water, people)). */
    fun roofGarden(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3) || d(v, 4) < 0.0) return fail(AK.POS)
        val soil = d(v, 2) / 100.0 * d(v, 3); val total = soil + d(v, 4)
        return res("Soil load = depth × wet weight (a wet light mix weighs 600-900 kg/m³, garden soil 1600-1900). The safe load must come from a structural engineer; this only compares", r("soil load (kg/m²)", soil), r("total load (kg/m²)", total), r("total on the roof (kg)", total * d(v, 0)), text("reading", if (total <= d(v, 1) * 0.8) "within 80 % of the safe load" else if (total <= d(v, 1)) "close to the limit" else "TOO HEAVY: thinner soil, lighter mix or strengthen the roof"))
    }

    /** AG252: lawn (v = area m², seed g per m², grass fertiliser N g per m² a year, N % of the product, mowing width m, speed km/h). */
    fun lawn(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4, 5) || d(v, 3) > 100.0) return fail(AK.POS)
        return res("Seed rate 30-50 g/m² for a new lawn (half for over-seeding). Fertiliser 15-30 g N/m² a year in 3 or 4 feeds. Sod comes in strips; add 5 % for cutting", r("seed (kg)", d(v, 0) * d(v, 1) / 1000.0), r("fertiliser product a year (kg)", d(v, 0) * d(v, 2) / (d(v, 3) / 100.0) / 1000.0), r("sod with 5 % waste (m²)", d(v, 0) * 1.05), r("mowing time (minutes)", d(v, 0) / (d(v, 4) * d(v, 5) * 1000.0 * 0.8) * 60.0))
    }

    /** AG255: log volume (v = small end diameter cm, middle diameter cm, large end diameter cm, length m). */
    fun logVolume(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3)) return fail(AK.POS)
        fun a(x: Double) = PI / 4.0 * (x / 100.0).pow(2)
        val a1 = a(d(v, 0)); val am = a(d(v, 1)); val a2 = a(d(v, 2)); val l = d(v, 3)
        val huber = am * l; val smalian = (a1 + a2) / 2.0 * l; val newton = (a1 + 4.0 * am + a2) / 6.0 * l
        return res("Huber uses the middle, Smalian the two ends, Newton all three (the best for a tapered log). Diameters are without bark, in cm", r("Huber (m³)", huber), r("Smalian (m³)", smalian), r("Newton (m³)", newton), r("cubic feet (Newton)", newton * 35.3147), r("in tonnes at 700 kg/m³ green", newton * 0.7))
    }

    /** AG256: stand basal area and density (v = trees, area ha, mean diameter at breast height cm, height m). */
    fun basalArea(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3)) return fail(AK.POS)
        val ba = d(v, 0) * PI / 4.0 * (d(v, 2) / 100.0).pow(2) / d(v, 1)
        val n = d(v, 0) / d(v, 1)
        return res("Basal area = Σ π/4 × DBH² per hectare. With the mean diameter it is approximate (quadratic mean diameter is better). Reineke stand density index SDI = N × (QMD ÷ 25.4)^1.605 with QMD in cm", r("trees per hectare", n), r("basal area (m²/ha)", ba), r("quadratic mean diameter (cm)", d(v, 2)), r("stand density index", n * (d(v, 2) / 25.4).pow(1.605)), r("spacing if even (m)", sqrt(10000.0 / n)), r("form-factor volume (m³/ha at 0.45)", ba * d(v, 3) * 0.45))
    }

    /** AG257: forest sample survey (v = plots measured, plot area m², mean volume per plot m³, standard deviation of plot volumes m³, total area ha). */
    fun forestSample(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 4) || d(v, 3) < 0.0 || d(v, 0) < 2.0) return fail("At least 2 plots; sizes above zero")
        val per = d(v, 2) / d(v, 1) * 10000.0
        val se = d(v, 3) / sqrt(d(v, 0)) / d(v, 2) * 100.0
        val t = if (d(v, 0) >= 30.0) 1.96 else 2.0 + 4.0 / d(v, 0)
        return res("Mean volume per hectare = plot mean ÷ plot area × 10 000. The standard error of the mean is SD ÷ √plots; the range is about ± 2 standard errors. Add plots to narrow it (error 10 % is a common target)", r("volume per hectare (m³)", per), r("total volume of the forest (m³)", per * d(v, 4)), r("standard error (%)", se), r("95 % range (± %)", se * t), r("plots needed for ±10 %", Math.ceil((t * d(v, 3) / d(v, 2) / 0.10).pow(2) - 1e-9)))
    }

    /** AG258: tree biomass and carbon (v = diameter at breast height cm, tree height m, wood density g/cm³, number of trees). */
    fun biomass(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3)) return fail(AK.POS)
        val agb = 0.0673 * (d(v, 2) * d(v, 0).pow(2) * d(v, 1)).pow(0.976)
        val all = agb * d(v, 3)
        return res("Chave et al. (2014) pantropical model: AGB = 0.0673 × (ρ D² H)^0.976 kg. Carbon is about 47 % of dry biomass; CO₂ equivalent = carbon × 3.67. Roots add about 20-25 % below ground", r("above-ground biomass per tree (kg dry)", agb), r("carbon per tree (kg)", agb * 0.47), r("all trees: carbon (t)", all * 0.47 / 1000.0), r("all trees: CO₂ equivalent (t)", all * 0.47 * 3.67 / 1000.0))
    }

    /** AG259: rotation age (v = volume at age 1, age 1 years, volume at age 2, age 2 years, volume at age 3, age 3 years). */
    fun rotation(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4, 5)) return fail(AK.POS)
        val mai = listOf(d(v, 0) / d(v, 1), d(v, 2) / d(v, 3), d(v, 4) / d(v, 5)); val ages = listOf(d(v, 1), d(v, 3), d(v, 5))
        val i = mai.indices.maxBy { mai[it] }
        val cai = (d(v, 4) - d(v, 2)) / (d(v, 5) - d(v, 3))
        return res("Mean annual increment (MAI) = volume ÷ age. The financial rotation is usually near the age where MAI peaks, or where the current annual increment (CAI) falls to the MAI. A shorter rotation fits pulp and fuelwood", r("MAI at age 1", mai[0]), r("MAI at age 2", mai[1]), r("MAI at age 3", mai[2]), r("current annual increment between ages 2 and 3", cai), text("best of the three ages", "age ${ModeFmt.num(ages[i], 4)} (MAI ${ModeFmt.num(mai[i], 4)})"))
    }

    /** AG260: agroforestry layout (v = alley width m, tree gap in the row m, area ha, tree crown width m). */
    fun agroforestry(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3)) return fail(AK.POS)
        val trees = d(v, 2) * 10000.0 / (d(v, 0) * d(v, 1))
        val tr = d(v, 3) / d(v, 0) * 100.0
        return res("Tree rows run east-west so shade falls less on the crop. Alleys of 8 to 20 m suit machines. Trees take land: crop area = 100 % minus the tree strip", r("trees on the area", Math.floor(trees)), r("trees per hectare", trees / d(v, 2)), r("land under the tree strip (%)", tr), r("crop area left (ha)", d(v, 2) * (1.0 - tr / 100.0)))
    }

    /** AG261: fuelwood and bamboo (v = stacked wood m³, solid share of the stack, wood density kg/m³ dry, moisture %, 1 person's cooking wood kg a day). */
    fun fuelwood(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 4) || d(v, 1) > 1.0 || d(v, 3) < 0.0 || d(v, 3) >= 100.0) return fail("Solid share is a fraction up to 1")
        val kg = d(v, 0) * d(v, 1) * d(v, 2) / (1.0 - d(v, 3) / 100.0 * 0.5)
        val mj = d(v, 0) * d(v, 1) * d(v, 2) * (18.5 * (1.0 - d(v, 3) / 100.0) - 2.44 * d(v, 3) / 100.0)
        return res("Stacked wood is about 60 % solid. Dry wood gives about 18.5 MJ/kg; every % of moisture takes some away. LPG gives 46 MJ/kg. Wood at 20 % moisture burns far better than green", r("solid wood (m³)", d(v, 0) * d(v, 1)), r("wood weight as stacked (kg)", kg), r("energy (MJ)", mj), r("LPG equivalent (kg)", mj / 46.0), r("person-days of cooking", kg / d(v, 4)))
    }

    /** AG262: sawn timber yield (v = log volume m³, recovery %, board thickness mm, board width mm, board length m). */
    fun sawmill(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4) || d(v, 1) > 100.0) return fail(AK.POS)
        val sawn = d(v, 0) * d(v, 1) / 100.0
        val board = d(v, 2) / 1000.0 * d(v, 3) / 1000.0 * d(v, 4)
        return res("Sawn recovery from a round log is 40-60 % (small logs 35-45 %). The rest is slabs, edgings and sawdust, which can be fuel or board", r("sawn timber (m³)", sawn), r("boards of this size", Math.floor(sawn / board)), r("board feet (1 m³ = 424)", sawn * 424.0), r("waste (m³)", d(v, 0) - sawn))
    }

    /** AG70: polyhouse film (v = length m, width m, wall height m, ridge height above the wall m, extra % for overlaps and burying). */
    fun polyhouse(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3) || d(v, 4) < 0.0) return fail(AK.POS)
        val half = d(v, 1) / 2.0; val rafter = sqrt(half * half + d(v, 3) * d(v, 3))
        val roof = 2.0 * rafter * d(v, 0); val walls = 2.0 * d(v, 0) * d(v, 2) + 2.0 * d(v, 1) * d(v, 2) + d(v, 1) * d(v, 3)
        val film = (roof + walls) * (1.0 + d(v, 4) / 100.0)
        return res("Gable house: roof = 2 × rafter × length; walls plus the two gable triangles. Film is bought in rolls; UV-stabilised 200 micron lasts 3 to 5 years. Add height for ventilation: side vents about 15-20 % of the floor", r("floor area (m²)", d(v, 0) * d(v, 1)), r("film needed (m²)", film), r("volume of air (m³)", d(v, 0) * d(v, 1) * (d(v, 2) + d(v, 3) / 2.0)), r("vent area wanted (m²)", d(v, 0) * d(v, 1) * 0.18))
    }

    /** AG266: nutrient solution stock tank (v = tank volume of the feed L, stock concentration factor, injector flow L/h of the feed, EC of the water dS/m, wanted EC dS/m). */
    fun stockTanks(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 4) || d(v, 3) < 0.0 || d(v, 4) <= d(v, 3)) return fail("Wanted EC must be above the water's own EC")
        val stock = d(v, 0) / d(v, 1)
        return res("A concentrate of 100× needs 1 L of stock for 100 L of feed (stock A and B are kept apart so calcium does not meet sulphate and phosphate). The EC to add from fertiliser = wanted − water", r("stock to inject for the tank (L)", stock), r("injection rate (L/h)", d(v, 2) / d(v, 1)), r("EC to add from fertiliser (dS/m)", d(v, 4) - d(v, 3)), r("salts as ppm for that EC (× 640)", (d(v, 4) - d(v, 3)) * 640.0))
    }

    /** AG267: acid to lower alkalinity (v = alkalinity mg/L as CaCO₃, wanted alkalinity mg/L, water L, acid 1 sulphuric 98 %, 2 nitric 68 %, 3 phosphoric 85 %). */
    fun acid(v: List<BigDecimal>): EqResult {
        val k = v[3].toInt()
        if (d(v, 0) <= d(v, 1) || d(v, 1) < 0.0 || !AK.pos(v, 2) || k !in 1..3) return fail("Alkalinity must be above the wanted one; acid 1 to 3")
        val eq = (d(v, 0) - d(v, 1)) / 50.0
        val n = listOf(0.0, 36.8, 15.2, 14.7)[k]; val dens = listOf(0.0, 1.84, 1.41, 1.69)[k]
        val ml = eq * d(v, 2) / n
        return res("Neutralise bicarbonate: milliequivalents = (alkalinity drop) ÷ 50 per litre; acid mL = meq ÷ normality. Always add acid to water, never water to acid; wear goggles and gloves. Test the pH after mixing, the real need depends on the water", r("alkalinity to remove (meq/L)", eq), r("acid (mL)", ml), r("acid (g)", ml * dens), r("per 1000 L of water (mL)", ml / d(v, 2) * 1000.0))
    }

    /** AG268: heating or cooling load of a greenhouse (v = cover area m², U value W/m²/K, floor volume m³, air changes per hour, inside minus outside °C). */
    fun gHeat(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2) || d(v, 3) < 0.0 || d(v, 4) < 0.0) return fail(AK.POS)
        val cond = d(v, 0) * d(v, 1) * d(v, 4); val vent = 0.33 * d(v, 3) * d(v, 2) * d(v, 4)
        return res("Loss = U × cover area × ΔT + 0.33 × air changes × volume × ΔT. U about 6 W/m²K for single film, 4 for double film or glass, 2.5 for twin-wall polycarbonate. Add an energy screen to cut it by 30-40 %", r("through the cover (W)", cond), r("by air leakage (W)", vent), r("heater size (kW)", (cond + vent) / 1000.0), r("with 20 % margin (kW)", (cond + vent) / 1000.0 * 1.2))
    }

    /** AG269: ventilation fans (v = house volume m³, air changes per minute wanted, fan flow m³/h, floor area m²). */
    fun gFans(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3)) return fail(AK.POS)
        val q = d(v, 0) * d(v, 1) * 60.0
        return res("Hot-weather cooling: 1 air change a minute (60 an hour) is a strong summer rate, 0.5-1 a normal one. Natural ventilation needs vent openings of 15-25 % of the floor. Fan flow must be rated at the working pressure", r("air flow (m³/h)", q), r("fans", Math.ceil(q / d(v, 2) - 1e-9)), r("air flow per m² of floor (m³/h)", q / d(v, 3)))
    }

    /** AG270: carbon dioxide enrichment (v = house volume m³, wanted ppm, present ppm, leakage air changes per hour, hours of use). */
    fun co2(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 4) || d(v, 3) < 0.0 || d(v, 1) <= d(v, 2)) return fail("Wanted ppm must be above the present level")
        val dp = d(v, 1) - d(v, 2)
        val first = dp * 1e-6 * d(v, 0) * 1.84
        val hold = d(v, 3) * d(v, 0) * dp * 1e-6 * 1.84 * d(v, 4)
        return res("CO₂ is 1.84 kg/m³ at 20 °C. 800-1000 ppm often raises yield 15-30 % in closed houses; with vents open the gas is lost. Burners and CO₂ must be safe for people (limit 5000 ppm for a working day)", r("CO₂ to reach the level (kg)", first), r("to hold it for the hours (kg)", hold), r("in total (kg)", first + hold))
    }

    /** AG271: leaching of a substrate (v = water applied L, water drained L, EC of the feed, EC of the drain). */
    fun substrateLeach(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 2) || d(v, 1) < 0.0 || d(v, 1) > d(v, 0) || d(v, 3) < 0.0) return fail("Drain cannot exceed what was applied")
        val lf = d(v, 1) / d(v, 0) * 100.0; val ratio = d(v, 3) / d(v, 2)
        return res("Leaching fraction = drain ÷ applied. 10 to 20 % keeps the root zone from building up salt. Drain EC more than 1.5 times the feed EC means salt is building up: flush with plain water", r("leaching fraction (%)", lf), r("drain EC ÷ feed EC", ratio), text("reading", if (lf < 10.0) "too little drain: salts will build up" else if (lf > 30.0) "wasting water and nutrients" else "good"), text("salt", if (ratio > 1.5) "building up: flush" else "balanced"))
    }

    /** AG272: shade net (v = shade %, area to cover m², extra % for overlaps and sag, full-sun light µmol/m²/s). */
    fun shadeNet(v: List<BigDecimal>): EqResult {
        if (!AK.pct(v, 0) || !AK.pos(v, 1) || d(v, 2) < 0.0 || !AK.pos(v, 3)) return fail(AK.POS)
        return res("A 50 % net lets half the sun through. Lettuce and herbs like 30-50 %, anthuriums 70-75 %, tomato and capsicum 20-30 % in hot months. Net bought = area × (1 + extra)", r("light under the net (µmol/m²/s)", d(v, 3) * (1.0 - d(v, 0) / 100.0)), r("net to buy (m²)", d(v, 1) * (1.0 + d(v, 2) / 100.0)))
    }

    /** AG273: yield and energy of protected growing (v = yield kg, area m², power kWh, water m³, price per kg, power price). */
    fun protectedYield(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1) || d(v, 2) < 0.0 || d(v, 3) < 0.0 || d(v, 4) < 0.0 || d(v, 5) < 0.0) return fail(AK.POS)
        val out = arrayListOf(r("yield per m² (kg)", d(v, 0) / d(v, 1)), r("energy per kg (kWh)", d(v, 2) / d(v, 0)), r("power cost per kg", d(v, 2) * d(v, 5) / d(v, 0)), r("income per m²", d(v, 0) * d(v, 4) / d(v, 1)))
        if (d(v, 3) > 0.0) out += r("water per kg (L)", d(v, 3) * 1000.0 / d(v, 0))
        return res("Vertical and indoor farms use 5 to 20 kWh per kg of leafy greens; greenhouses with sun 0.5 to 3. Power cost per kg decides if indoor farming pays", *out.toTypedArray())
    }

    /** AG281: algae pond (v = pond area m², dry yield g/m²/day, days, protein % of the dry weight, price per kg dry). */
    fun algae(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2) || !AK.pct(v, 3) || d(v, 4) < 0.0) return fail(AK.POS)
        val kg = d(v, 0) * d(v, 1) * d(v, 2) / 1000.0
        return res("Open ponds give 5 to 15 g/m²/day of dry spirulina in warm weather. Dry harvest = area × rate × days. Protein is 55-65 %. Food-grade product needs clean water and a lab test", r("dry yield (kg)", kg), r("protein (kg)", kg * d(v, 3) / 100.0), r("income", kg * d(v, 4)), r("per month at this rate (kg)", d(v, 0) * d(v, 1) * 30.0 / 1000.0))
    }

    /** AG289 to AG298: perennial plantation (v = row gap m, plant gap m, layout 1 square 2 triangular, yield kg per plant a year, price per kg, cost per ha a year, area ha). */
    fun plantation(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 3, 4, 5, 6) || v[2].toInt() !in 1..2) return fail("Gaps and yield above zero; layout 1 or 2")
        val per = if (v[2].toInt() == 1) d(v, 0) * d(v, 1) else d(v, 0) * d(v, 1) * 0.866
        val n = 10000.0 / per; val y = n * d(v, 3); val inc = y * d(v, 4)
        return res("Typical spacings: oil palm 9 m triangular (143/ha), rubber 7×3 m, coconut 7.5×7.5 m, coffee 2×2 m, cocoa 3×3 m, banana 2×2 m, grape 3×1.5 m, date palm 8×8 m, cashew 8×8 m, cotton 90×30 cm. Young plants need years to bear: use the full-bearing yield only for the mature plantation", r("plants per hectare", n), r("yield (t/ha a year)", y / 1000.0), r("income per ha", inc), r("net per ha", inc - d(v, 5)), r("net on the area", (inc - d(v, 5)) * d(v, 6)))
    }

    /** AG301: rice field methane (v = area ha, days flooded, emission factor kg CH₄/ha/day, water-regime scaling factor, organic input scaling factor). */
    fun methane(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4)) return fail(AK.POS)
        val ch4 = d(v, 0) * d(v, 1) * d(v, 2) * d(v, 3) * d(v, 4)
        return res("IPCC method: emission = area × days × base factor (default 1.30 kg/ha/day for continuously flooded rice) × water regime factor (0.52 for alternate wetting and drying, 1.0 continuous) × organic input factor (1.0 none, about 1.5-2 with straw incorporated). CO₂ equivalent uses GWP 28", r("methane (kg CH₄)", ch4), r("CO₂ equivalent (t)", ch4 * 28.0 / 1000.0), r("per hectare (t CO₂e)", ch4 * 28.0 / 1000.0 / d(v, 0)))
    }

    /** AG302: soil carbon stock (v = organic carbon %, bulk density g/cm³, depth cm, area ha, stones %). */
    fun soilCarbon(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3) || !AK.pct(v, 4) || d(v, 4) >= 100.0) return fail(AK.POS)
        val t = d(v, 0) * d(v, 1) * d(v, 2) * (1.0 - d(v, 4) / 100.0)
        return res("Carbon stock t/ha = carbon % × bulk density × depth cm × (1 − stones). Organic matter is about 1.72 × organic carbon. Report the depth always (30 cm is the standard)", r("soil carbon (t C/ha)", t), r("on the area (t C)", t * d(v, 3)), r("CO₂ equivalent on the area (t)", t * d(v, 3) * 3.67), r("organic matter (%)", d(v, 0) * 1.72))
    }

    /** AG306: water footprint (v = water used m³/ha, yield t/ha, rain share of the water %). */
    fun waterFootprint(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1) || !AK.pct(v, 2)) return fail(AK.POS)
        val wf = d(v, 0) / d(v, 1)
        return res("Footprint = water used ÷ yield. Green water is rain; blue is irrigation. Global averages per tonne: wheat about 1800 m³, rice 2500, maize 1200, potato 290", r("water per tonne (m³)", wf), r("water per kg (L)", wf), r("blue (irrigation) per tonne (m³)", wf * (1.0 - d(v, 2) / 100.0)), r("green (rain) per tonne (m³)", wf * d(v, 2) / 100.0))
    }

    /** AG307: crop residue (v = grain t/ha, residue : grain ratio, N % in residue, K % in residue, share burned or removed %). */
    fun residue(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1) || !AK.nonNeg(v, 2, 3) || !AK.pct(v, 4)) return fail(AK.POS)
        val res = d(v, 0) * d(v, 1); val keep = res * (1.0 - d(v, 4) / 100.0)
        return res("Residue = grain × ratio (rice straw about 1.0-1.5, wheat 1.2-1.5, maize 1.0-1.2). Burning loses nearly all the N and harms soil and air; straw kept returns most of the K", r("residue (t/ha)", res), r("residue kept (t/ha)", keep), r("N returned (kg/ha)", keep * 1000.0 * d(v, 2) / 100.0), r("K returned (kg/ha)", keep * 1000.0 * d(v, 3) / 100.0), r("MOP saved (kg/ha)", keep * 1000.0 * d(v, 3) / 100.0 * 1.2 / 0.60))
    }

    /** AG308: biochar (v = dry feedstock t, char yield %, carbon % of the char, share of the carbon that stays stable %). */
    fun biochar(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0) || !AK.pct(v, 1, 2, 3)) return fail(AK.POS)
        val char = d(v, 0) * d(v, 1) / 100.0; val c = char * d(v, 2) / 100.0; val st = c * d(v, 3) / 100.0
        return res("Char yield is 20-35 % of dry feedstock by slow pyrolysis; the char holds 50-80 % carbon, and about 70-80 % of it stays for a century. CO₂ equivalent = carbon × 3.67 (not counting the heat energy)", r("biochar (t)", char), r("carbon in the char (t)", c), r("stable carbon (t)", st), r("CO₂ equivalent kept out of the air (t)", st * 3.67))
    }

    /** AG305: crop diversity (v = area of crop 1, 2, 3, 4, 5; 0 skips). */
    fun diversity(v: List<BigDecimal>): EqResult {
        if (!AK.nonNeg(v, 0, 1, 2, 3, 4)) return fail("Areas cannot be below zero")
        val x = (0..4).map { d(v, it) }.filter { it > 0.0 }; val s = x.sum()
        if (x.isEmpty()) return fail("Type at least one area")
        val p = x.map { it / s }
        val h = -p.sumOf { it * ln(it) }; val simp = 1.0 - p.sumOf { it * it }
        return res("Shannon H′ = −Σ p ln p, Simpson 1 − Σ p². With n equal crops H′ = ln n. More crops spread the risk of weather, pests and price", r("crops", x.size.toDouble()), r("Shannon index", h), r("Simpson index", simp), r("share of the biggest crop (%)", p.max() * 100.0), text("reading", if (x.size == 1) "single crop: high risk" else if (p.max() > 0.7) "one crop dominates" else "reasonably mixed"))
    }
}
