package com.lantechbd.onemate.engine

import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Advanced Civil calculators, site and quantity part (catalog CV19 to CV27, CV64 to CV85). Everyday site formulas and
 * rules of thumb; where a figure depends on a local code or on the market, it is a typed input and the note says so.
 */
object CivilAdvSite {
    /** v0.1.448: names for the pick lists of the Drawing symbols and Density pages. */
    internal fun symbolNames(): List<String> = SYMB.map { it.first + "  " + it.second }
    internal fun densityNames(): List<String> = DENS.map { it.first }

    private fun fail(n: String) = MA.fail(n)
    private fun r(l: String, d: Double) = MA.r(l, d)
    private fun text(l: String, v: String) = MA.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = MA.d(v, i)
    private fun out(note: String, vararg p: Pair<String, Double>) = MA.out(note, *p)

    /** CV19: bar bending schedule line (v = dia mm, cut length mm, number of bars, stock length m). */
    fun bbs(v: List<BigDecimal>): EqResult {
        val dia = d(v, 0); val cut = d(v, 1); val n = d(v, 2); val st = d(v, 3)
        if (!MA.pos(v, 0, 1, 2, 3)) return fail("All four values must be above zero")
        if (cut > st * 1000) return fail("The cut length is longer than the stock bar")
        val perStock = floor(st * 1000 / cut)
        val bars = ceil(n / perStock)
        val wpm = dia * dia / 162.2
        return out("Weight per metre = d²/162.2 kg (d in mm). Stock bars from cuts of this one length only; mix cut lengths on the real list to cut the waste", "weight per metre (kg)" to wpm, "total length (m)" to cut * n / 1000, "total weight (kg)" to wpm * cut * n / 1000, "pieces from one stock bar" to perStock, "stock bars to buy" to bars, "waste in the stock bars (%)" to (1 - cut * n / (bars * st * 1000)) * 100)
    }

    /** CV20: rate analysis and bill (v = quantity, material, labour, equipment per unit, overhead %, profit %, tax %). */
    fun boq(v: List<BigDecimal>): EqResult {
        val q = d(v, 0); val m = d(v, 1); val l = d(v, 2); val e = d(v, 3); val oh = d(v, 4); val pr = d(v, 5); val tx = d(v, 6)
        if (q <= 0 || m < 0 || l < 0 || e < 0 || oh < 0 || pr < 0 || tx < 0) return fail("Quantity above zero; costs and percentages not below zero")
        val direct = m + l + e; val o = direct * oh / 100; val p = (direct + o) * pr / 100
        val rate = direct + o + p; val tax = rate * tx / 100
        return out("Rate analysis for one unit of work: direct cost + overhead + profit, then tax. Fill the material, labour and equipment cost of one unit", "direct cost per unit" to direct, "overhead" to o, "profit" to p, "rate per unit" to rate, "rate with tax" to rate + tax, "amount for the quantity" to (rate + tax) * q, "material share (%)" to m / direct * 100, "labour share (%)" to l / direct * 100)
    }

    /** CV21: roof and truss (v = span m, rise m, building length m, overhang m, sheet cover width mm, sheet length m, purlin spacing m). */
    fun roof(v: List<BigDecimal>): EqResult {
        val sp = d(v, 0); val rise = d(v, 1); val len = d(v, 2); val ov = d(v, 3); val cw = d(v, 4); val sl = d(v, 5); val ps = d(v, 6)
        if (!MA.pos(v, 0, 1, 2, 4, 5, 6) || ov < 0) return fail("Span, rise, length, sheet size and purlin spacing must be above zero")
        val half = sp / 2 + ov; val rafter = sqrt(half * half + rise * rise * (half / (sp / 2)).pow(2))
        val ang = Math.atan(rise / (sp / 2)) * 180 / PI
        val sheetsAcross = ceil(len * 1000 / cw); val rows = ceil(rafter / (sl - 0.15))
        return out("Gable roof with the same overhang on each side. Sheets from the cover width and a 150 mm end lap. Check the sheet maker's span table for the purlin spacing", "roof slope (degrees)" to ang, "rafter length with overhang (m)" to rafter, "roof area (m²)" to 2 * rafter * len, "sheets along the length" to sheetsAcross, "rows of sheets per slope" to rows, "sheets in all" to 2 * sheetsAcross * rows, "purlins per slope" to ceil(rafter / ps) + 1, "ridge length (m)" to len)
    }

    /** CV22: doors and windows (v = doors, door width m, door height m, windows, window width m, window height m, frame section width mm, wall thickness mm). */
    fun openings(v: List<BigDecimal>): EqResult {
        val nd = d(v, 0); val dw = d(v, 1); val dh = d(v, 2); val nw = d(v, 3); val ww = d(v, 4); val wh = d(v, 5); val fs = d(v, 6); val wt = d(v, 7)
        if (nd < 0 || nw < 0 || dw < 0 || dh < 0 || ww < 0 || wh < 0 || fs < 0 || wt < 0) return fail("Values must not be below zero")
        val ad = nd * dw * dh; val aw = nw * ww * wh
        val fr = nd * (2 * dh + dw) + nw * (2 * wh + 2 * ww)
        return out("Openings are taken off the wall area. Frame length is the outside of the frame; reveals are the sides of the openings that need plaster and paint", "door area (m²)" to ad, "window area (m²)" to aw, "total openings to deduct (m²)" to ad + aw, "frame length (m)" to fr, "frame wood (cubic feet)" to fr * (fs / 1000) * (wt / 1000) * 35.3147, "reveal area to plaster (m²)" to (nd * (2 * dh + dw) + nw * (2 * wh + 2 * ww)) * wt / 1000)
    }

    /** CV23: waterproofing and false ceiling (v = length m, width m, upturn mm, coverage m²/L, coats, tile size mm, waste %). */
    fun waterproof(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val w = d(v, 1); val up = d(v, 2); val cov = d(v, 3); val co = d(v, 4); val tile = d(v, 5); val ws = d(v, 6)
        if (!MA.pos(v, 0, 1, 3, 4, 5) || up < 0 || ws < 0) return fail("Length, width, coverage, coats and tile size must be above zero")
        val a = l * w + 2 * (l + w) * up / 1000
        val t = ceil(l * w / (tile / 1000).pow(2) * (1 + ws / 100))
        return out("Waterproof area = floor + the upturn on the walls. Ceiling tiles by area with waste; grid runners for the tile size", "waterproofing area (m²)" to a, "coating needed (litres)" to a * co / cov, "ceiling tiles" to t, "main runner, 1.2 m spacing (m)" to l * w / 1.2, "cross tee length (m)" to l * w / (tile / 1000) * 1.0)
    }

    /** CV24: boundary wall (v = length m, height m, thickness mm, pillar spacing m, pillar section mm, brick length mm, brick width mm, brick height mm, mortar mm). */
    fun boundaryWall(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val h = d(v, 1); val t = d(v, 2); val ps = d(v, 3); val pz = d(v, 4); val bl = d(v, 5); val bw = d(v, 6); val bh = d(v, 7); val mo = d(v, 8)
        if (!MA.pos(v, 0, 1, 2, 3, 4, 5, 6, 7) || mo < 0) return fail("Values must be above zero")
        val np = floor(l / ps) + 1
        val pillarVol = np * (pz / 1000).pow(2) * h
        val wallVol = (l - np * pz / 1000) * h * t / 1000
        val one = (bl + mo) * (bw + mo) * (bh + mo) / 1e9
        val bricks = wallVol / one
        return out("Pillars as concrete columns; the wall between them in brick. Bricks from the volume including the mortar joint on the three faces. Add the footing and the coping separately", "pillars" to np, "pillar concrete (m³)" to pillarVol, "brick wall volume (m³)" to wallVol, "bricks" to ceil(bricks * 1.05), "mortar for the wall (m³, wet)" to wallVol - bricks * bl * bw * bh / 1e9, "wall area (m²)" to l * h)
    }

    /** CV25: labour and time (v = quantity, output per worker per day, workers, days wanted, daily wage). */
    fun labour(v: List<BigDecimal>): EqResult {
        val q = d(v, 0); val o = d(v, 1); val w = d(v, 2); val dd = d(v, 3); val wage = d(v, 4)
        if (!MA.pos(v, 0, 1, 2) || dd < 0 || wage < 0) return fail("Quantity, output and workers must be above zero")
        val days = q / (o * w)
        val rows = arrayListOf(r("days with these workers", days), r("labour cost", days * w * wage), r("labour cost per unit of work", wage / o))
        if (dd > 0) rows += r("workers needed for the wanted days", ceil(q / (o * dd)))
        return EqResult(rows, "Days = quantity ÷ (output per worker per day × workers). Output is what one worker (or one gang) does in a day on your site; days wanted 0 skips the workers needed")
    }

    /** CV26: concrete mix by absolute volume (v = fck MPa, standard deviation MPa, w/c ratio, water kg/m³, coarse aggregate fraction %, air %, density of cement). */
    fun mixDesign(v: List<BigDecimal>): EqResult {
        val fck = d(v, 0); val sd = d(v, 1); val wc = d(v, 2); val w = d(v, 3); val cf = d(v, 4); val air = d(v, 5); val gc = d(v, 6)
        if (!MA.pos(v, 0, 2, 3, 4, 6) || sd < 0 || air < 0 || cf >= 100) return fail("fck, w/c, water, coarse fraction and cement density above zero")
        val target = fck + 1.65 * sd
        val cem = w / wc
        val agg = 1 - air / 100 - w / 1000 - cem / (gc * 1000)
        if (agg <= 0) return fail("The paste fills the whole volume; lower the water or raise the w/c")
        val coarse = agg * cf / 100 * 2650; val fine = agg * (1 - cf / 100) * 2650
        return out("Target mean strength = fck + 1.65 × s. Mix by absolute volumes with aggregate density 2650 kg/m³ (saturated, dry surface); start water about 186 kg/m³ for 20 mm stone and 50 mm slump. Correct for moisture and run trial mixes", "target mean strength (MPa)" to target, "cement (kg/m³)" to cem, "water (kg/m³)" to w, "fine aggregate (kg/m³)" to fine, "coarse aggregate (kg/m³)" to coarse, "sand per cement" to fine / cem, "stone per cement" to coarse / cem, "cement bags per m³" to cem / 50)
    }

    /** CV27: cube tests (v = load 1 kN, load 2 kN, load 3 kN, cube side mm, fck MPa). */
    fun cubeTest(v: List<BigDecimal>): EqResult {
        val a = (d(v, 3) * d(v, 3)); val fck = d(v, 4)
        if (a <= 0 || fck <= 0 || (0..2).any { d(v, it) <= 0 }) return fail("Loads, cube side and fck must be above zero")
        val s = (0..2).map { d(v, it) * 1000 / a }
        val mean = s.average()
        return EqResult(listOf(r("cube 1 (MPa)", s[0]), r("cube 2 (MPa)", s[1]), r("cube 3 (MPa)", s[2]), r("mean (MPa)", mean), r("lowest (MPa)", s.min()), r("cylinder strength, about (MPa)", mean * 0.8), text("check (mean ≥ fck + 3 and none below fck − 3)", if (mean >= fck + 3 && s.min() >= fck - 3) "passes" else "does not pass")), "Strength = load ÷ area. The acceptance rule here is a simple one for three cubes; the real rule of your code uses the grade and the number of samples")
    }

    /** CV64: floor area ratio and setbacks (v = plot length m, plot width m, front m, rear m, side m, FAR, max coverage %). */
    fun far(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val w = d(v, 1); val f = d(v, 2); val rr = d(v, 3); val sd = d(v, 4); val far = d(v, 5); val cov = d(v, 6)
        if (!MA.pos(v, 0, 1, 5, 6) || f < 0 || rr < 0 || sd < 0 || cov > 100) return fail("Plot sizes, FAR and coverage must be above zero")
        val bl = l - f - rr; val bw = w - 2 * sd
        if (bl <= 0 || bw <= 0) return fail("The setbacks leave no room to build")
        val plot = l * w; val foot = minOf(bl * bw, plot * cov / 100)
        return out("Footprint is the smaller of the room left inside the setbacks and the coverage limit. Floors = total allowed floor area ÷ footprint. Use the rules of your own authority", "plot area (m²)" to plot, "area inside the setbacks (m²)" to bl * bw, "footprint allowed (m²)" to foot, "total floor area allowed (m²)" to plot * far, "floors possible (full)" to floor(plot * far / foot), "floors possible (decimal)" to plot * far / foot)
    }

    /** CV65: room ventilation (v = length m, width m, height m, air changes per hour, window opening m², fan flow m³/h). */
    fun ventilation(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val w = d(v, 1); val h = d(v, 2); val ach = d(v, 3); val win = d(v, 4); val fan = d(v, 5)
        if (!MA.pos(v, 0, 1, 2, 3) || win < 0 || fan < 0) return fail("Room sizes and air changes must be above zero")
        val vol = l * w * h; val q = vol * ach
        val rows = arrayListOf(r("room volume (m³)", vol), r("air flow needed (m³/h)", q), r("air flow needed (L/s)", q / 3.6), r("openable window needed, 1/10 of floor (m²)", l * w / 10))
        if (win > 0) rows += text("window", if (win >= l * w / 10) "enough (one tenth of the floor)" else "too small for one tenth of the floor")
        if (fan > 0) rows += r("air changes by this fan per hour", fan / vol)
        return EqResult(rows, "Typical air changes per hour: bedroom 4 to 6, living 6, kitchen 15 to 30, toilet 10 to 15, workshop 8 to 12. The window rule of one tenth is a common building-code minimum")
    }

    /** CV66: PERT for a chain of three activities (v = optimistic, likely, pessimistic for each of three, then target time). */
    fun pert(v: List<BigDecimal>): EqResult {
        var te = 0.0; var vr = 0.0
        val rows = ArrayList<EqRow>()
        for (i in 0..2) {
            val o = d(v, 3 * i); val m = d(v, 3 * i + 1); val p = d(v, 3 * i + 2)
            if (o <= 0 || m < o || p < m) return fail("For each activity: optimistic ≤ likely ≤ pessimistic, above zero")
            val e = (o + 4 * m + p) / 6; val s = (p - o) / 6
            rows += r("activity ${i + 1} expected time", e); te += e; vr += s * s
        }
        rows += r("path expected time", te); rows += r("path standard deviation", sqrt(vr))
        val tg = d(v, 9)
        if (tg > 0) rows += r("chance to finish by the target (%)", MA.phi((tg - te) / sqrt(vr)) * 100)
        rows += r("time with a 95 % chance", te + 1.645 * sqrt(vr))
        return EqResult(rows, "PERT: expected = (O + 4M + P) / 6, deviation = (P − O) / 6, normal curve over the whole chain. Use the same time unit for all; target 0 skips the chance")
    }

    private val CHECK = mapOf(
        1 to listOf("Drawings and levels checked", "Centre lines and sizes of the formwork", "Formwork tight, props firm and braced", "Cover blocks placed, bars tied at the right spacing", "Lap lengths and extra bars at the corners", "Electrical and plumbing sleeves in place", "Surface clean, free of dirt and tie wire", "Concrete grade, slump and mix ready", "Vibrator and a spare ready; curing plan set"),
        2 to listOf("Soil at the formation level checked and compacted", "Lean concrete or brick soling laid", "Footing bar sizes and spacing as the drawing", "Column starter bars lined up and tied", "Cover blocks under the bottom mat", "Water pumped from the trench", "Concrete poured in one go and vibrated", "Top level finished; curing started"),
        3 to listOf("Brick soaked before use", "Mortar mix as the specification", "Line and plumb kept for each course", "Joints full and 10 mm thick; no continuous vertical joints", "Lintel and sill levels as marked", "Pillars and wall tied with starter bars", "Height of a day's work kept at about 1.2 m"),
        4 to listOf("Surface cleaned and wetted", "Mix of the plaster as the specification", "Gauge lines and levels set", "Thickness kept at 12 to 15 mm per coat", "Corners and edges straight", "Curing for at least 7 days"),
        5 to listOf("Bars placed as the bar bending schedule", "Bottom cover and top cover checked", "Chairs under the top mat", "Slab edges and openings boxed", "Level pegs at the slab thickness", "Concrete poured from the far end", "Surface finished and cured with water"),
        6 to listOf("Safety helmets and shoes worn", "Scaffold firm and tied", "Openings and edges guarded", "Electrical cables off the ground and covered", "Lifting gear checked", "First aid box and fire extinguisher at hand", "Daily toolbox talk done"),
    )

    /** CV67: site checklists (v = list: 1 slab pour, 2 footing, 3 brick work, 4 plaster, 5 slab bars, 6 safety). */
    fun checklist(v: List<BigDecimal>): EqResult {
        val k = d(v, 0).toInt()
        val l = CHECK[k] ?: return fail("List number 1 to 6: 1 before a pour, 2 footing, 3 brick work, 4 plaster, 5 slab bars, 6 site safety")
        return EqResult(l.mapIndexed { i, s -> text("${i + 1}", s) }, "A common checklist for the job. Add the points of your own drawing and specification")
    }

    private val SYMB = listOf(
        "N with an arrow" to "north direction", "—·—·—" to "centre line", "- - - -" to "hidden line or a part below the cut", "A —— A" to "section line with the viewing direction",
        "▽" to "finished level mark", "⊕" to "bench mark", "○ with a letter" to "grid line bubble", "X" to "column or a cross-braced member",
        "▭ with an arc" to "door with its swing", "═ in a wall" to "window opening", "▨" to "brick masonry hatch", "dots and triangles" to "concrete hatch",
        "slanting lines" to "section of steel or the cut face", "wavy line" to "break line", "↔ with a number" to "dimension line", "⌀" to "diameter of a bar or a pipe",
        "@" to "spacing, for example ⌀12 @ 150 c/c", "c/c" to "centre to centre", "ST" to "stirrups", "T&B" to "top and bottom",
        "RCC" to "reinforced cement concrete", "PCC" to "plain cement concrete", "DPC" to "damp proof course", "GL" to "ground level",
        "FFL" to "finished floor level", "SOG" to "slab on ground", "WP" to "waterproofing", "MH" to "manhole",
        "S.V." to "stop valve", "FD" to "floor drain",
    )

    /** CV68: civil drawing symbols (v = number 1 to 30; 0 lists all). */
    fun symbols(v: List<BigDecimal>): EqResult {
        val i = d(v, 0).toInt()
        if (i == 0) return EqResult(SYMB.mapIndexed { k, s -> text("${k + 1}  ${s.first}", s.second) }, "All the symbols; pick one to see just that one")
        if (i !in 1..SYMB.size) return fail("Symbol number 0 to ${SYMB.size}")
        return EqResult(listOf(text(SYMB[i - 1].first, SYMB[i - 1].second)), "Common symbols and short forms of civil drawings")
    }

    private val DENS = listOf("plain concrete" to 2400.0, "reinforced concrete" to 2500.0, "brick masonry" to 1920.0, "stone masonry" to 2400.0, "cement mortar" to 2000.0, "lime mortar" to 1800.0, "steel" to 7850.0, "cast iron" to 7200.0,
        "timber (hardwood)" to 800.0, "timber (softwood)" to 550.0, "sand, dry" to 1600.0, "sand, wet" to 1920.0, "gravel or stone chips" to 1700.0, "brick chips" to 1300.0, "clay, dry" to 1600.0, "clay, wet" to 1900.0,
        "water" to 1000.0, "cement (bag)" to 1440.0, "glass" to 2500.0, "asphalt" to 2200.0, "aluminium" to 2700.0, "tile (ceramic)" to 2300.0, "gypsum board" to 800.0, "earth fill, compacted" to 1900.0)

    /** CV69: densities of building materials (v = material number 1 to 24, volume m³; 0 for the number lists them). */
    fun density(v: List<BigDecimal>): EqResult {
        val i = d(v, 0).toInt(); val vol = d(v, 1)
        if (i == 0) return EqResult(DENS.mapIndexed { k, s -> text("${k + 1}  ${s.first}", MA.num(s.second) + " kg/m³") }, "All the materials; pick one to see just that one")
        if (i !in 1..DENS.size || vol < 0) return fail("Material number 1 to ${DENS.size}; volume not below zero")
        val m = DENS[i - 1]
        return EqResult(listOf(text("material", m.first), r("density (kg/m³)", m.second), r("unit weight (kN/m³)", m.second * 9.80665 / 1000), r("mass of the volume (kg)", m.second * vol), r("weight of the volume (kN)", m.second * vol * 9.80665 / 1000)), "Typical values of common handbooks; the real value changes with the source, the moisture and the compaction. Weigh a sample for important work")
    }

    private val QUIZ = listOf(
        "Rebar weight per metre" to "d² ÷ 162.2 kg/m (d in mm)", "One bag of cement" to "50 kg, about 0.0347 m³", "Concrete cube size and age for the grade test" to "150 mm cube at 28 days", "Water-cement ratio" to "Weight of water ÷ weight of cement; lower is stronger",
        "Slump test measures" to "The workability of fresh concrete", "Minimum curing of ordinary cement concrete" to "7 days", "Dry volume of concrete materials" to "About 1.54 to 1.57 × the wet volume", "Bulking of sand is" to "Increase in volume of damp sand over dry sand",
        "Factor of safety of a footing on soil" to "Ultimate bearing capacity ÷ allowable, about 3", "Rankine active pressure coefficient" to "Ka = (1 − sin φ) ÷ (1 + sin φ)", "Development length of a bar" to "Ld = φ·σs ÷ (4·τbd)", "Standard brick size in Bangladesh" to "About 240 × 115 × 70 mm",
        "One decimal (শতাংশ) of land" to "435.6 ft² or about 40.47 m²", "One katha" to "720 ft² (BD) or 1.65 decimal", "1 bigha" to "20 katha or 33 decimal", "Manning's formula" to "V = (1/n) R^(2/3) S^(1/2)",
        "Modular ratio idea" to "Ratio of the moduli of steel and concrete", "Singly reinforced beam fails first by" to "Yielding of the steel (a ductile failure)", "Minimum steel in a beam (IS 456)" to "0.85·b·d ÷ fy", "Poisson's ratio of concrete" to "About 0.15 to 0.2",
    )

    /** CV70: civil revision cards (v = card 1 to 20, 1 question or 2 with answer). */
    fun quiz(v: List<BigDecimal>): EqResult {
        val i = d(v, 0).toInt(); val show = d(v, 1).toInt()
        if (i !in 1..QUIZ.size) return fail("Card number 1 to ${QUIZ.size}")
        val c = QUIZ[i - 1]
        return EqResult(if (show == 2) listOf(text("question", c.first), text("answer", c.second)) else listOf(text("question", c.first)), "Revision cards of basic civil formulas. Show the question only, or the answer too")
    }

    /** CV71: brick chips from bricks and back (v = bricks, brick L mm, W mm, H mm, voids in the heap %, waste %, chips wanted m³). */
    fun brickChips(v: List<BigDecimal>): EqResult {
        val n = d(v, 0); val l = d(v, 1); val w = d(v, 2); val h = d(v, 3); val vd = d(v, 4); val ws = d(v, 5); val want = d(v, 6)
        if (n < 0 || !MA.pos(v, 1, 2, 3) || vd < 0 || vd >= 90 || ws < 0 || ws >= 100 || want < 0) return fail("Brick sizes above zero; voids below 90 %; waste below 100 %")
        val solid = l * w * h / 1e9
        val rows = ArrayList<EqRow>()
        if (n > 0) { val s = n * solid * (1 - ws / 100); rows += r("solid volume of the crushed bricks (m³)", s); rows += r("loose heap volume of chips (m³)", s / (1 - vd / 100)); rows += r("loose heap volume (cubic feet)", s / (1 - vd / 100) * 35.3147) }
        if (want > 0) rows += r("bricks to crush for the wanted chips", ceil(want * (1 - vd / 100) / (solid * (1 - ws / 100))))
        if (rows.isEmpty()) return fail("Give the number of bricks, or the chips wanted")
        return EqResult(rows, "A heap of chips has air between the pieces (about 35 to 45 %), so the heap is bigger than the solid brick volume. Use well-burnt bricks only; over-burnt (picked) bricks give better chips")
    }

    /** CV72: pile and pile cap materials (v = pile dia mm, length m, piles, steel %, cap L m, cap W m, cap D m, cement, sand, stone parts). */
    fun pileMaterials(v: List<BigDecimal>): EqResult {
        val dia = d(v, 0); val len = d(v, 1); val n = d(v, 2); val st = d(v, 3); val cl = d(v, 4); val cw = d(v, 5); val cd = d(v, 6); val a = d(v, 7); val b = d(v, 8); val c = d(v, 9)
        if (!MA.pos(v, 0, 1, 2, 7, 8, 9) || st < 0 || cl < 0 || cw < 0 || cd < 0) return fail("Pile size, count and mix parts above zero")
        val pv = PI * (dia / 1000).pow(2) / 4 * len * n; val cv = cl * cw * cd
        val tot = pv + cv; val dry = tot * 1.54; val sum = a + b + c
        return out("Concrete of the piles and the cap, with the mix as parts by volume. Steel taken as a share of the concrete volume (piles about 1 to 2 %, cap about 0.8 %). Dry volume factor 1.54, bag 0.0347 m³", "pile concrete (m³)" to pv, "cap concrete (m³)" to cv, "total concrete (m³)" to tot, "cement (bags)" to dry * a / sum / 0.0347, "sand (m³)" to dry * b / sum, "stone chips (m³)" to dry * c / sum, "steel (kg), at the % given" to tot * st / 100 * 7850)
    }

    /** CV73: lintel and sunshade (v = opening width m, bearing each side mm, wall thickness mm, lintel depth mm, projection mm, sunshade thickness mm, steel %). */
    fun lintel(v: List<BigDecimal>): EqResult {
        val ow = d(v, 0); val br = d(v, 1); val wt = d(v, 2); val ld = d(v, 3); val pj = d(v, 4); val sh = d(v, 5); val st = d(v, 6)
        if (!MA.pos(v, 0, 1, 2, 3) || pj < 0 || sh < 0 || st < 0) return fail("Opening, bearing, thickness and depth above zero")
        val l = ow + 2 * br / 1000
        val lv = l * wt / 1000 * ld / 1000; val sv = l * pj / 1000 * sh / 1000
        val wl = 25 * wt / 1000 * ld / 1000 + 19.2 * wt / 1000 * 0.433 * ow
        return out("Lintel length = opening + a bearing each side. Wall load is the triangle of masonry above the opening (height 0.866 × the opening). Sunshade is a cantilever slab of the same length", "lintel length (m)" to l, "lintel concrete (m³)" to lv, "load on the lintel (kN/m)" to wl, "bending moment of the lintel (kN·m)" to wl * ow * ow / 8, "sunshade concrete (m³)" to sv, "sunshade moment per m, 2 kN/m² + self weight (kN·m)" to (25 * sh / 1000 + 2.0) * (pj / 1000).pow(2) / 2, "steel at the % given (kg)" to (lv + sv) * st / 100 * 7850)
    }

    /** CV74: grill and railing (v = length m, height m, baluster spacing mm, baluster dia mm, top rail section mm, post spacing m, post section mm). */
    fun railing(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val h = d(v, 1); val sp = d(v, 2); val bd = d(v, 3); val rail = d(v, 4); val ps = d(v, 5); val pz = d(v, 6)
        if (!MA.pos(v, 0, 1, 2, 3, 4, 5, 6)) return fail("All values above zero")
        val nb = floor(l * 1000 / sp) + 1; val np = ceil(l / ps) + 1
        val wb = nb * h * bd * bd * 0.00617; val wr = 2 * l * (rail / 1000).pow(2) * 7850
        val wp = np * h * (pz / 1000).pow(2) * 7850
        return out("Balusters are solid round bars, rails and posts solid square bars (use a lighter weight if they are hollow). Add 5 % for cutting and welds", "balusters" to nb, "posts" to np, "steel of the balusters (kg)" to wb, "steel of the two rails (kg)" to wr, "steel of the posts (kg)" to wp, "total steel with 5 % (kg)" to (wb + wr + wp) * 1.05)
    }

    /** CV75: trench and manhole (v = length m, bottom width m, depth m, side slope 1 : n, pipe outside diameter m, bedding thickness mm, manhole inside dia m, manhole depth m). */
    fun trench(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val b = d(v, 1); val h = d(v, 2); val n = d(v, 3); val od = d(v, 4); val bd = d(v, 5); val md = d(v, 6); val mh = d(v, 7)
        if (!MA.pos(v, 0, 1, 2) || n < 0 || od < 0 || bd < 0 || md < 0 || mh < 0) return fail("Length, width and depth above zero")
        val area = (b + n * h) * h
        val ex = area * l; val bed = b * bd / 1000 * l; val pipe = PI * od * od / 4 * l
        val rows = arrayListOf(r("trench cross-section (m²)", area), r("excavation (m³)", ex), r("bedding (m³)", bed), r("pipe volume (m³)", pipe), r("backfill (m³)", ex - bed - pipe), r("wall shoring area if vertical (m²)", 2 * h * l))
        if (md > 0 && mh > 0) rows += r("manhole excavation, 0.5 m working space (m³)", PI * (md + 1).pow(2) / 4 * mh)
        return EqResult(rows, "Slope 1 : n is n horizontal for 1 vertical (0 for a vertical wall). Backfill is what is left after the bedding and the pipe; the spoil is bulkier, about 1.25 times")
    }

    /** CV76: demolition and rubble (v = wall length m, height m, thickness mm, bulking %, truck m³, RCC volume m³, trucks per hour). */
    fun demolition(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val h = d(v, 1); val t = d(v, 2); val bk = d(v, 3); val tr = d(v, 4); val rcc = d(v, 5); val rate = d(v, 6)
        if (!MA.pos(v, 0, 1, 2, 4) || bk < 0 || rcc < 0 || rate < 0) return fail("Wall sizes and truck size above zero")
        val wv = l * h * t / 1000; val loose = (wv + rcc) * (1 + bk / 100)
        val rows = arrayListOf(r("masonry volume (m³)", wv), r("rubble, loose (m³)", loose), r("rubble weight, about (t)", wv * 1.9 + rcc * 2.4), r("truck loads", ceil(loose / tr)))
        if (rate > 0) rows += r("hours of hauling", ceil(loose / tr) / rate)
        return EqResult(rows, "Broken masonry swells by about 30 to 50 % and broken concrete by 40 to 60 %. Weights are for solid masonry and concrete; the trucks are filled by volume")
    }

    /** CV77: sand fineness modulus and bulking (v = % retained cumulative on 4.75, 2.36, 1.18, 0.6, 0.3, 0.15 mm, dry height mm, wet height mm). */
    fun sandTest(v: List<BigDecimal>): EqResult {
        val c = (0..5).map { d(v, it) }
        if (c.any { it < 0 || it > 100 } || c.zipWithNext().any { it.first > it.second + 1e-9 }) return fail("Cumulative retained % must rise from the coarse sieve to the fine sieve and stay within 0 to 100")
        val fm = c.sum() / 100
        val rows = arrayListOf(r("fineness modulus", fm), text("kind of sand", if (fm < 1.5) "very fine" else if (fm < 2.2) "fine" else if (fm < 2.6) "medium-fine" else if (fm < 3.2) "medium to coarse" else "coarse"))
        val zone = when { c[3] < 15 -> "zone I (coarse)"; c[3] < 35 -> "zone II"; c[3] < 60 -> "zone III"; else -> "zone IV (fine)" }
        rows += text("grading zone, by the 600 µm sieve (IS 383 style)", zone)
        val dh = d(v, 6); val wh = d(v, 7)
        if (dh > 0 && wh > 0) rows += r("bulking (%)", (wh - dh) / dh * 100)
        return EqResult(rows, "Fineness modulus = sum of the cumulative retained % on the six sieves ÷ 100. Bulking test: measure the damp sand height and the height after flooding with water: bulking = (damp − flooded)/flooded; type the two heights as the dry (flooded) and wet (damp) ones. 0 skips it")
    }

    /** CV78: brick, aggregate and bar tests (v = brick load kN, brick L mm, brick W mm, dry mass g, soaked mass g, aggregate W1 g, crushed passing W2 g, bar dia mm, yield load kN, ultimate load kN, gauge length mm, final length mm). */
    fun materialTests(v: List<BigDecimal>): EqResult {
        val load = d(v, 0); val bl = d(v, 1); val bw = d(v, 2); val dry = d(v, 3); val wet = d(v, 4); val w1 = d(v, 5); val w2 = d(v, 6); val dia = d(v, 7); val py = d(v, 8); val pu = d(v, 9); val g0 = d(v, 10); val g1 = d(v, 11)
        val rows = ArrayList<EqRow>()
        if (load > 0 && bl > 0 && bw > 0) rows += r("brick compressive strength (MPa)", load * 1000 / (bl * bw))
        if (dry > 0 && wet >= dry) rows += r("brick water absorption (%)", (wet - dry) / dry * 100)
        if (w1 > 0 && w2 >= 0 && w2 <= w1) rows += r("aggregate crushing value (%)", w2 / w1 * 100)
        if (dia > 0 && py > 0 && pu >= py) { val a = PI * dia * dia / 4; rows += r("bar yield stress (MPa)", py * 1000 / a); rows += r("bar ultimate stress (MPa)", pu * 1000 / a); rows += r("ultimate ÷ yield", pu / py); if (g0 > 0 && g1 >= g0) rows += r("elongation (%)", (g1 - g0) / g0 * 100) }
        if (rows.isEmpty()) return fail("Fill one of the tests: brick load, soaked mass, crushing masses or bar loads")
        return EqResult(rows, "Common limits (check your code): first-class brick 10 to 14 MPa or more with absorption up to 20 %; aggregate crushing value under 30 % for concrete (under 45 % for slabs of low grade); Fe 500 bar yield at least 500 MPa, ultimate at least 1.08 times the yield and elongation at least 12 %. A group of 0 is skipped")
    }

    /** CV79: curing and formwork removal (v = member 1 to 5, span m, air temperature °C, mineral admixture 0 or 1). */
    fun curing(v: List<BigDecimal>): EqResult {
        val m = d(v, 0).toInt(); val sp = d(v, 1); val t = d(v, 2); val mi = d(v, 3).toInt()
        if (m !in 1..5 || sp <= 0) return fail("Member 1 vertical forms, 2 slab soffit, 3 beam soffit, 4 slab props, 5 beam props; span above zero")
        val days = when (m) { 1 -> 1.0; 2 -> 3.0; 3 -> 7.0; 4 -> if (sp <= 4.5) 7.0 else 14.0; else -> if (sp <= 6) 14.0 else 21.0 }
        val f = if (t < 15) 1.5 else if (t < 25) 1.0 else 1.0
        return out("Common time before removing the forms of ordinary Portland cement concrete (IS 456 style; days). Cold weather slows the cure, so a longer time is shown below 15 °C. Always follow your engineer and the cube results", "least days before removal" to ceil(days * f), "curing days, ordinary cement" to if (mi == 1 || t > 35) 10.0 else 7.0, "curing days, with fly ash or slag" to 10.0)
    }

    /** CV80: equipment output (v = bucket m³, cycle s, fill %, efficiency %, truck m³, haul one-way km, truck speed km/h, load and unload minutes). */
    fun equipment(v: List<BigDecimal>): EqResult {
        val b = d(v, 0); val cy = d(v, 1); val fl = d(v, 2); val ef = d(v, 3); val tr = d(v, 4); val km = d(v, 5); val sp = d(v, 6); val lu = d(v, 7)
        if (!MA.pos(v, 0, 1, 2, 3, 4, 6) || km < 0 || lu < 0 || fl > 100 || ef > 100) return fail("Values above zero; fill and efficiency up to 100")
        val out = b * 3600 / cy * fl / 100 * ef / 100
        val trip = 2 * km / sp * 60 + lu
        val perTruck = tr * 60 / trip
        return out("Excavator output = bucket × cycles per hour × fill × efficiency. A truck trip = going and returning + loading and dumping time. Trucks needed so that the excavator never waits", "excavator (m³/h, bank)" to out, "bucket loads for one truck" to ceil(tr / (b * fl / 100)), "truck trip time (min)" to trip, "one truck carries (m³/h)" to perTruck, "trucks needed" to ceil(out / perTruck))
    }

    /** CV81: measurement book and running bill (v = number, length m, breadth m, depth m, rate, previous quantity, retention %, tax %). */
    fun runningBill(v: List<BigDecimal>): EqResult {
        val n = d(v, 0); val l = d(v, 1); val b = d(v, 2); val h = d(v, 3); val rate = d(v, 4); val prev = d(v, 5); val ret = d(v, 6); val tx = d(v, 7)
        if (n <= 0 || l <= 0 || b < 0 || h < 0 || rate < 0 || prev < 0 || ret < 0 || tx < 0) return fail("Number and length above zero; others not below zero")
        val q = n * l * (if (b > 0) b else 1.0) * (if (h > 0) h else 1.0)
        val cum = prev + q
        val bill = q * rate
        return out("Quantity = number × length × breadth × depth (a size of 0 is left out of the product, so a length only, an area or a volume all work). Retention and tax are cut from this bill's value", "this measurement" to q, "cumulative quantity" to cum, "value of this measurement" to bill, "value up to date" to cum * rate, "retention kept" to bill * ret / 100, "tax" to bill * tx / 100, "net payable for this bill" to bill - bill * ret / 100 - bill * tx / 100)
    }

    /** CV82: daily labour on site (v = masons, helpers, carpenters, bar benders, rate mason, rate helper, rate carpenter, rate bar bender, overtime hours of the gang). */
    fun attendance(v: List<BigDecimal>): EqResult {
        val c = (0..3).map { d(v, it) }; val rt = (4..7).map { d(v, it) }; val ot = d(v, 8)
        if (c.any { it < 0 } || rt.any { it < 0 } || ot < 0) return fail("Values must not be below zero")
        val heads = c.sum(); val day = c.indices.sumOf { c[it] * rt[it] }
        return out("Daily wages from the number of people and the daily rate of each trade. Overtime is paid at 1.5 times the hourly rate (an 8 hour day) for every worker in the gang", "people on site" to heads, "wages of the day" to day, "overtime cost" to day / 8 * 1.5 * ot, "total cost of the day" to day + day / 8 * 1.5 * ot, "wages of a 26 day month" to day * 26)
    }

    /** CV83: earned value (v = budget at completion, planned % complete, actual % complete, actual cost). */
    fun earnedValue(v: List<BigDecimal>): EqResult {
        val bac = d(v, 0); val pp = d(v, 1); val ap = d(v, 2); val ac = d(v, 3)
        if (bac <= 0 || pp < 0 || pp > 100 || ap < 0 || ap > 100 || ac <= 0) return fail("Budget and actual cost above zero; percentages 0 to 100")
        val pv = bac * pp / 100; val ev = bac * ap / 100
        val cpi = ev / ac; val spi = if (pv > 0) ev / pv else 0.0
        return out("PV planned value, EV earned value, AC actual cost. CPI above 1 is under budget and SPI above 1 is ahead of schedule. EAC assumes the same cost rate to the end", "planned value PV" to pv, "earned value EV" to ev, "cost variance (EV − AC)" to ev - ac, "schedule variance (EV − PV)" to ev - pv, "CPI" to cpi, "SPI" to spi, "estimate at completion EAC" to bac / cpi, "estimate to complete" to bac / cpi - ac, "variance at completion" to bac - bac / cpi)
    }

    /** CV84: property value (v = land decimals, rate per decimal, building area ft², cost per ft², age years, life years, salvage %, annual rent, capitalisation rate %). */
    fun valuation(v: List<BigDecimal>): EqResult {
        val ld = d(v, 0); val lr = d(v, 1); val ba = d(v, 2); val bc = d(v, 3); val age = d(v, 4); val life = d(v, 5); val sv = d(v, 6); val rent = d(v, 7); val cap = d(v, 8)
        if (ld < 0 || lr < 0 || ba < 0 || bc < 0 || age < 0 || life <= 0 || sv < 0 || sv > 100 || rent < 0 || cap < 0) return fail("Values not below zero; life above zero; salvage up to 100 %")
        val land = ld * lr; val cost = ba * bc
        val dep = cost * (1 - sv / 100) * minOf(age / life, 1.0)
        val rows = arrayListOf(r("land value", land), r("building cost new", cost), r("depreciation (straight line)", dep), r("building value now", cost - dep), r("property value, cost method", land + cost - dep))
        if (rent > 0 && cap > 0) rows += r("value by rent (annual rent ÷ cap rate)", rent / (cap / 100))
        return EqResult(rows, "Cost method: land at market rate + new cost of the building less straight-line depreciation (the salvage share stays). Rent method: annual net rent ÷ capitalisation rate. A valuer's report is the legal value")
    }

    /** CV85: dividing a plot by a line parallel to two parallel sides (v = side a m, side b m, distance D m, share cut off %, equal parts). */
    fun landDivision(v: List<BigDecimal>): EqResult {
        val a = d(v, 0); val b = d(v, 1); val dist = d(v, 2); val f = d(v, 3) / 100; val n = d(v, 4).toInt()
        if (!MA.pos(v, 0, 1, 2) || f <= 0 || f >= 1 || n < 2) return fail("Sides and distance above zero; share between 0 and 100 %; at least 2 parts")
        val total = (a + b) / 2 * dist
        fun at(fr: Double): Double {
            val k = (b - a) / dist
            if (abs(k) < 1e-12) return fr * dist
            // Solve a·x + k·x²/2 = fr·total for x
            return (-a + sqrt(a * a + 2 * k * fr * total)) / k
        }
        val rows = arrayListOf(r("plot area (m²)", total), r("cut line for that share: distance from side a (m)", at(f)), r("length of that cut line (m)", a + (b - a) * at(f) / dist), r("area cut off (m²)", total * f))
        for (i in 1 until n) rows += r("equal part line $i, distance from side a (m)", at(i.toDouble() / n))
        return EqResult(rows, "A trapezoid plot with two parallel sides a and b a distance D apart. The cut lines run parallel to them. For a rectangle (a = b) the lines are just equal distances")
    }
}
