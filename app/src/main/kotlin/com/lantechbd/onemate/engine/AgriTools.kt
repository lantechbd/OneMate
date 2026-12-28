package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.util.GregorianCalendar

/**
 * Everyday calculators of the Agriculture mode (catalog AG and AX basics). Plain arithmetic and well-known field rules
 * of thumb; every rule is named in the note of its answer so the farmer can put in a local value instead.
 */
object Agri {
    /** v0.1.448: names of the local land units, for the pick list of the Local units page. */
    internal fun localUnitNames(): List<String> = LOCAL_UNITS.map { it.first }

    private fun fail(n: String) = ModeFmt.fail(n)
    private fun r(l: String, d: Double) = ModeFmt.r(l, d)
    private fun text(l: String, v: String) = ModeFmt.text(l, v)
    private fun num(d: Double, digits: Int = 6) = ModeFmt.num(d, digits)
    private fun d(v: List<BigDecimal>, i: Int) = v[i].toDouble()

    const val M2_DECIMAL = 40.468564224
    const val M2_ACRE = 4046.8564224
    const val MON_KG = 37.3242
    private const val AREA_NOTE = "Area unit: 1 decimal (শতাংশ), 2 bigha (33 decimal), 3 acre, 4 hectare"

    /** An area in hectares from a value and a unit number (1 decimal, 2 bigha of 33 decimal, 3 acre, 4 hectare); null when the unit is unknown. */
    fun hectares(value: Double, unit: Int): Double? = when (unit) {
        1 -> value * M2_DECIMAL / 10000.0
        2 -> value * 33.0 * M2_DECIMAL / 10000.0
        3 -> value * M2_ACRE / 10000.0
        4 -> value
        else -> null
    }

    private fun area(v: List<BigDecimal>, i: Int): Double? {
        val a = d(v, i)
        if (a <= 0.0) return null
        return hectares(a, v[i + 1].toInt())
    }
    private const val BAD_AREA = "Area must be above zero and the unit 1 decimal, 2 bigha, 3 acre or 4 hectare"

    private fun date(day: Int, month: Int, year: Int) = ModeFmt.date(day, month, year)
    private fun plus(c: GregorianCalendar, days: Int) = ModeFmt.dayText(c, days)

    // ---- Land and units ----

    private val LOCAL_UNITS = listOf(
        "bigha (Bangladesh, 33 decimal)" to 33.0 * M2_DECIMAL, "katha (Bangladesh, 1.65 decimal)" to 1.65 * M2_DECIMAL, "decimal / শতাংশ" to M2_DECIMAL,
        "acre" to M2_ACRE, "hectare" to 10000.0, "bigha (West Bengal, 14400 ft²)" to 14400.0 * 0.09290304, "kanal (Pakistan, 5445 ft²)" to 5445.0 * 0.09290304,
        "marla (272.25 ft²)" to 272.25 * 0.09290304, "guntha (1089 ft²)" to 1089.0 * 0.09290304, "mu (China)" to 10000.0 / 15.0, "rai (Thailand)" to 1600.0,
        "feddan (Egypt)" to 4200.83, "dunam" to 1000.0, "cent (South India)" to M2_DECIMAL, "ground (2400 ft²)" to 2400.0 * 0.09290304, "tsubo (Japan)" to 400.0 / 121.0,
    )

    /** AG78: a local land unit in the common units (v = amount, unit number 1-16). */
    fun localUnits(v: List<BigDecimal>): EqResult {
        val a = d(v, 0); val k = v[1].toInt()
        if (k < 1 || k > LOCAL_UNITS.size) return fail("Unit: " + LOCAL_UNITS.mapIndexed { i, u -> "${i + 1} ${u.first}" }.joinToString(", "))
        if (a <= 0.0) return fail("The amount must be above zero")
        val m2 = a * LOCAL_UNITS[k - 1].second
        return EqResult(listOf(text("unit", LOCAL_UNITS[k - 1].first), r("m²", m2), r("ft²", m2 / 0.09290304), r("decimal", m2 / M2_DECIMAL), r("acre", m2 / M2_ACRE), r("hectare", m2 / 10000.0)), "Local units differ from place to place; these are the most common sizes")
    }

    // ---- Crops and seed ----

    /** AG2: seed for a field (v = area, unit, rate kg/ha, germination %, purity %). */
    fun seed(v: List<BigDecimal>): EqResult {
        val ha = area(v, 0) ?: return fail(BAD_AREA)
        val rate = d(v, 2); val germ = d(v, 3); val pure = d(v, 4)
        if (rate <= 0.0) return fail("The seed rate must be above zero")
        if (germ <= 0.0 || germ > 100.0 || pure <= 0.0 || pure > 100.0) return fail("Germination and purity must be above 0 and at most 100 %")
        val base = rate * ha
        return EqResult(listOf(r("area (ha)", ha), r("seed at the rate (kg)", base), r("seed to buy (kg)", base / (germ / 100.0) / (pure / 100.0))), "The rate is for seed that all grows; poorer seed needs more. $AREA_NOTE")
    }

    /** AG3: plants in a field (v = area, unit, row gap cm, plant gap cm). */
    fun plants(v: List<BigDecimal>): EqResult {
        val ha = area(v, 0) ?: return fail(BAD_AREA)
        val row = d(v, 2); val gap = d(v, 3)
        if (row <= 0.0 || gap <= 0.0) return fail("Both gaps must be above zero")
        val perM2 = 10000.0 / (row * gap)
        return EqResult(listOf(r("plants", perM2 * ha * 10000.0), r("plants per m²", perM2), r("plants per decimal", perM2 * M2_DECIMAL), r("plants per hectare", perM2 * 10000.0)), AREA_NOTE)
    }

    /** AG5: yield from a sample cut (v = sample m², sample kg, moisture %, standard moisture %). */
    fun cropCut(v: List<BigDecimal>): EqResult {
        val m2 = d(v, 0); val kg = d(v, 1); val mc = d(v, 2); val std = d(v, 3)
        if (m2 <= 0.0 || kg <= 0.0) return fail("Sample area and weight must be above zero")
        if (mc < 0.0 || mc >= 100.0 || std < 0.0 || std >= 100.0) return fail("Moisture must be from 0 to under 100 %")
        val adj = kg * (100.0 - mc) / (100.0 - std)
        val perHa = adj / m2 * 10000.0
        return EqResult(listOf(r("weight at standard moisture (kg)", adj), r("yield (t/ha)", perHa / 1000.0), r("yield (kg/decimal)", perHa * M2_DECIMAL / 10000.0), r("yield (mon/bigha)", perHa * 33.0 * M2_DECIMAL / 10000.0 / MON_KG)), "Cut 3 or more samples and type their average. Rice is usually stated at 14 % moisture; 1 mon = 37.32 kg")
    }

    /** AG83: germination test and pure live seed (v = seeds tested, germinated, purity %). */
    fun germination(v: List<BigDecimal>): EqResult {
        val n = d(v, 0); val g = d(v, 1); val pure = d(v, 2)
        if (n <= 0.0 || g < 0.0 || g > n) return fail("Germinated seeds must be from 0 to the number tested")
        if (pure <= 0.0 || pure > 100.0) return fail("Purity must be above 0 and at most 100 %")
        val germ = g / n * 100.0
        val pls = germ * pure / 100.0
        val rows = arrayListOf(r("germination (%)", germ), r("pure live seed (%)", pls))
        if (pls > 0.0) rows += r("seed for 1 kg live seed (kg)", 100.0 / pls)
        return EqResult(rows, "Test 100 seeds (or 4 × 100) on wet paper or sand; seed under 80 % germination is weak")
    }

    // ---- Soil and fertiliser ----

    /** AG10: fertiliser for a nutrient need (v = area, unit, N, P₂O₅, K₂O kg/ha). */
    fun npk(v: List<BigDecimal>): EqResult {
        val ha = area(v, 0) ?: return fail(BAD_AREA)
        val n = d(v, 2); val p = d(v, 3); val k = d(v, 4)
        if (n < 0.0 || p < 0.0 || k < 0.0) return fail("Nutrients cannot be below zero")
        if (n + p + k <= 0.0) return fail("Type at least one nutrient")
        val dap = p / 0.46
        val ureaWithDap = Math.max(0.0, n - dap * 0.18) / 0.46
        return EqResult(
            listOf(
                r("urea (kg)", n / 0.46 * ha), r("TSP (kg)", p / 0.46 * ha), r("MOP (kg)", k / 0.60 * ha),
                r("or DAP (kg)", dap * ha), r("urea with DAP (kg)", ureaWithDap * ha), r("urea (kg/decimal)", n / 0.46 * M2_DECIMAL / 10000.0),
            ),
            "Urea 46 % N, TSP 46 % P₂O₅, MOP 60 % K₂O, DAP 18 % N and 46 % P₂O₅. Use DAP in place of TSP, with less urea. $AREA_NOTE",
        )
    }

    /** AG11: a fertiliser amount in up to four doses (v = total kg, % of dose 1 to 4). */
    fun splitDoses(v: List<BigDecimal>): EqResult {
        val total = d(v, 0)
        val parts = (1..4).map { d(v, it) }
        if (total <= 0.0) return fail("The total must be above zero")
        if (parts.any { it < 0.0 }) return fail("A share cannot be below zero")
        val sum = parts.sum()
        if (Math.abs(sum - 100.0) > 0.01) return fail("The shares must add up to 100 % (now ${num(sum)})")
        return EqResult(parts.mapIndexedNotNull { i, p -> if (p > 0.0) r("dose ${i + 1} (kg)", total * p / 100.0) else null }, "Urea is usually given in 2 or 3 doses; TSP and MOP mostly at land preparation")
    }

    /** AG95: how many soil samples a field needs (v = area, unit). */
    fun soilSampling(v: List<BigDecimal>): EqResult {
        val ha = area(v, 0) ?: return fail(BAD_AREA)
        val composites = Math.max(1.0, Math.ceil(ha / 2.0))
        val cores = if (ha < 0.5) 9.0 else 15.0
        return EqResult(listOf(r("composite samples", composites), r("spots to dig for each", cores), text("depth", "0 to 15 cm (plough layer)"), text("send to the lab", "about 500 g of the mixed soil")), "Rule of thumb: one mixed sample for every 2 ha of even land; walk a zigzag, skip bunds, dung heaps and wet corners, mix the cores and dry them in shade")
    }

    /** AG96: price of a nutrient in two fertilisers (v = bag price A, bag kg A, nutrient % A, then B). */
    fun fertiliserPrice(v: List<BigDecimal>): EqResult {
        val pa = d(v, 0); val ka = d(v, 1); val na = d(v, 2); val pb = d(v, 3); val kb = d(v, 4); val nb = d(v, 5)
        if (pa <= 0.0 || ka <= 0.0 || na <= 0.0 || na > 100.0) return fail("Price, bag weight and nutrient % of A must be above zero")
        val a = pa / (ka * na / 100.0)
        val rows = arrayListOf(r("A: price per kg nutrient", a))
        if (pb > 0.0 && kb > 0.0 && nb > 0.0 && nb <= 100.0) {
            val b = pb / (kb * nb / 100.0)
            rows += r("B: price per kg nutrient", b)
            rows += text("cheaper", if (Math.abs(a - b) < 1e-9) "the same" else if (a < b) "A, by " + num((b - a) / b * 100.0, 4) + " %" else "B, by " + num((a - b) / a * 100.0, 4) + " %")
        }
        return EqResult(rows, "Compare fertilisers that carry the same nutrient (for example urea 46 % N against ammonium sulphate 21 % N)")
    }

    /** AG97: oxide and element forms on a label (v = P₂O₅, K₂O, P, K; 0 skips a box). */
    fun labelForms(v: List<BigDecimal>): EqResult {
        val p2o5 = d(v, 0); val k2o = d(v, 1); val p = d(v, 2); val k = d(v, 3)
        if (p2o5 < 0.0 || k2o < 0.0 || p < 0.0 || k < 0.0) return fail("Values cannot be below zero")
        val rows = ArrayList<EqRow>()
        if (p2o5 > 0.0) rows += r("P from P₂O₅", p2o5 * 0.4364)
        if (k2o > 0.0) rows += r("K from K₂O", k2o * 0.8301)
        if (p > 0.0) rows += r("P₂O₅ from P", p * 2.2914)
        if (k > 0.0) rows += r("K₂O from K", k * 1.2046)
        if (rows.isEmpty()) return fail("Type at least one value")
        return EqResult(rows, "P = P₂O₅ × 0.4364, K = K₂O × 0.8301; works for % or kg alike")
    }

    // ---- Water and irrigation ----

    /** AG17: water for a depth and the pumping time (v = area, unit, depth mm, pump L/s, field efficiency %). */
    fun pumping(v: List<BigDecimal>): EqResult {
        val ha = area(v, 0) ?: return fail(BAD_AREA)
        val mm = d(v, 2); val flow = d(v, 3); val eff = d(v, 4)
        if (mm <= 0.0 || flow <= 0.0) return fail("Depth and pump flow must be above zero")
        if (eff <= 0.0 || eff > 100.0) return fail("Efficiency must be above 0 and at most 100 %")
        val net = ha * 10000.0 * mm / 1000.0
        val gross = net / (eff / 100.0)
        return EqResult(listOf(r("water on the field (m³)", net), r("water to pump (m³)", gross), r("water to pump (litres)", gross * 1000.0), r("pumping time (hours)", gross * 1000.0 / flow / 3600.0)), "1 mm on 1 ha is 10 m³. Efficiency covers the loss in the channel and field (about 60 % for earth channels). $AREA_NOTE")
    }

    /** AG20: cost of an irrigation (v = hours, fuel L/h or kW, price per L or kWh, other cost, area, unit). */
    fun irrigationCost(v: List<BigDecimal>): EqResult {
        val h = d(v, 0); val use = d(v, 1); val price = d(v, 2); val other = d(v, 3)
        val ha = area(v, 4) ?: return fail(BAD_AREA)
        if (h <= 0.0 || use < 0.0 || price < 0.0 || other < 0.0) return fail("Hours must be above zero; the rest cannot be below zero")
        val energy = h * use * price
        val total = energy + other
        return EqResult(listOf(r("fuel or power cost", energy), r("total cost", total), r("cost per hour", total / h), r("cost per hectare", total / ha), r("cost per decimal", total / ha * M2_DECIMAL / 10000.0)), "Diesel pump: litres per hour and the price per litre. Electric pump: kW and the price per kWh. Other = operator, rent, oil")
    }

    /** AG110: days to the next irrigation (v = field capacity %, wilting point %, root depth cm, allowed depletion %, moisture now %, crop use mm/day). Volumetric %. */
    fun nextIrrigation(v: List<BigDecimal>): EqResult {
        val fc = d(v, 0); val wp = d(v, 1); val root = d(v, 2); val mad = d(v, 3); val now = d(v, 4); val et = d(v, 5)
        if (fc <= wp || wp < 0.0 || fc > 100.0) return fail("Field capacity must be above the wilting point (both in %)")
        if (root <= 0.0 || et <= 0.0 || mad <= 0.0 || mad > 100.0) return fail("Root depth, crop use and allowed depletion must be above zero")
        if (now < 0.0 || now > 100.0) return fail("Moisture now must be from 0 to 100 %")
        val taw = (fc - wp) / 100.0 * root * 10.0
        val raw = taw * mad / 100.0
        val used = Math.max(0.0, (fc - now) / 100.0 * root * 10.0)
        val left = raw - used
        return EqResult(
            listOf(r("water the soil holds for the crop (mm)", taw), r("easy water (mm)", raw), r("already used (mm)", used), r("days to the next irrigation", Math.max(0.0, left / et)), r("water to give then (mm)", if (left <= 0.0) used else raw)),
            if (left <= 0.0) "Irrigate now: the easy water is used up" else "Volumetric moisture. Typical loam: field capacity 30 %, wilting point 15 %; allow 50 % depletion for most field crops",
        )
    }

    /** AG111: flow by a bucket or by a float (v = bucket L, fill s, channel width m, depth m, float distance m, float s). */
    fun flow(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val s = d(v, 1); val w = d(v, 2); val dep = d(v, 3); val dist = d(v, 4); val ts = d(v, 5)
        if (v.any { it.signum() < 0 }) return fail("Values cannot be below zero")
        val rows = ArrayList<EqRow>()
        if (l > 0.0 && s > 0.0) { rows += r("bucket: flow (L/s)", l / s); rows += r("bucket: flow (m³/h)", l / s * 3.6) }
        if (w > 0.0 && dep > 0.0 && dist > 0.0 && ts > 0.0) {
            val q = w * dep * dist / ts * 0.8 * 1000.0
            rows += r("float: speed (m/s)", dist / ts); rows += r("float: flow (L/s)", q); rows += r("float: flow (m³/h)", q * 3.6)
        }
        if (rows.isEmpty()) return fail("Type the bucket litres and seconds, or the channel width, depth, distance and seconds")
        return EqResult(rows, "Bucket: time how long the pipe takes to fill it. Float: time a floating leaf over a straight run; the surface runs faster, so 0.8 is used")
    }

    // ---- Pests and spraying ----

    /** AG23: spray tanks and product per tank (v = area, unit, spray L/ha, tank L, product per ha in mL or g). */
    fun sprayMix(v: List<BigDecimal>): EqResult {
        val ha = area(v, 0) ?: return fail(BAD_AREA)
        val vol = d(v, 2); val tank = d(v, 3); val dose = d(v, 4)
        if (vol <= 0.0 || tank <= 0.0 || dose <= 0.0) return fail("Spray volume, tank size and product rate must be above zero")
        val water = vol * ha
        return EqResult(listOf(r("spray water (L)", water), r("tanks", water / tank), r("product in all (mL or g)", dose * ha), r("product per tank (mL or g)", dose * tank / vol), r("product per litre (mL or g)", dose / vol)), "Use the rate printed on the label, never more. A knapsack sprayer gives about 300 to 500 L/ha. $AREA_NOTE")
    }

    /** AG123: a label rate in other units (v = rate, per unit 1 hectare 2 acre 3 bigha 4 decimal, mL or g per litre, tank L). */
    fun labelRate(v: List<BigDecimal>): EqResult {
        val rate = d(v, 0); val per = v[1].toInt(); val conc = d(v, 2); val tank = d(v, 3)
        if (rate < 0.0 || conc < 0.0 || tank < 0.0) return fail("Values cannot be below zero")
        val rows = ArrayList<EqRow>()
        if (rate > 0.0) {
            val perHa = when (per) { 1 -> rate; 2 -> rate / (M2_ACRE / 10000.0); 3 -> rate / (33.0 * M2_DECIMAL / 10000.0); 4 -> rate / (M2_DECIMAL / 10000.0); else -> return fail("Per unit: 1 hectare, 2 acre, 3 bigha, 4 decimal") }
            rows += r("per hectare", perHa); rows += r("per acre", perHa * M2_ACRE / 10000.0); rows += r("per bigha", perHa * 33.0 * M2_DECIMAL / 10000.0); rows += r("per decimal", perHa * M2_DECIMAL / 10000.0)
        }
        if (conc > 0.0 && tank > 0.0) rows += r("per tank", conc * tank)
        if (rows.isEmpty()) return fail("Type a rate, or the amount per litre and the tank size")
        return EqResult(rows, "The unit (mL, g, kg, L) stays the one you typed")
    }

    /** Wet-bulb temperature from air temperature and humidity (Stull 2011), in °C. */
    fun wetBulb(t: Double, rh: Double): Double =
        t * Math.atan(0.151977 * Math.sqrt(rh + 8.313659)) + Math.atan(t + rh) - Math.atan(rh - 1.676331) + 0.00391838 * Math.pow(rh, 1.5) * Math.atan(0.023101 * rh) - 4.686035

    /** AG124: is the weather right for spraying (v = air °C, humidity %, wind km/h). */
    fun sprayWeather(v: List<BigDecimal>): EqResult {
        val t = d(v, 0); val rh = d(v, 1); val wind = d(v, 2)
        if (rh < 5.0 || rh > 99.0 || t < -20.0 || t > 50.0) return fail("Use 5 to 99 % humidity and −20 to 50 °C")
        if (wind < 0.0) return fail("Wind cannot be below zero")
        val dt = t - wetBulb(t, rh)
        val dtText = when { dt < 2.0 -> "too humid: drops stay wet and may drift or run off"; dt <= 8.0 -> "good"; dt <= 10.0 -> "marginal: use coarse drops"; else -> "too dry: drops dry up before they land" }
        val windText = when { wind < 3.0 -> "too calm: risk of an inversion, fine drops hang and drift"; wind <= 15.0 -> "good"; wind <= 20.0 -> "marginal"; else -> "too windy: do not spray" }
        return EqResult(listOf(r("Delta-T (°C)", dt), text("Delta-T", dtText), text("wind", windText), text("spray now", if (dt in 2.0..8.0 && wind in 3.0..15.0) "yes" else if (dt > 10.0 || wind > 20.0 || wind < 3.0 || dt < 2.0) "no" else "with care")), "Delta-T = air temperature − wet-bulb temperature; 2 to 8 is best. Also no rain due and no dew dripping")
    }

    // ---- Weather ----

    /** AG134: rain as water on a field, and a home-made gauge (v = rain mm, area, unit, caught mL, funnel dia cm). */
    fun rain(v: List<BigDecimal>): EqResult {
        val mm = d(v, 0); val ml = d(v, 3); val dia = d(v, 4)
        if (mm < 0.0 || ml < 0.0 || dia < 0.0) return fail("Values cannot be below zero")
        val rows = ArrayList<EqRow>()
        var depth = mm
        if (ml > 0.0 && dia > 0.0) { depth = ml * 1000.0 / (Math.PI / 4.0 * dia * dia * 100.0); rows += r("rain from the gauge (mm)", depth) }
        if (depth > 0.0 && d(v, 1) > 0.0) {
            val ha = area(v, 1) ?: return fail(BAD_AREA)
            rows += r("water on the field (m³)", depth * ha * 10.0); rows += r("water on the field (litres)", depth * ha * 10000.0)
        }
        if (rows.isEmpty()) return fail("Type the rain in mm with an area, or the caught mL with the funnel diameter")
        return EqResult(rows, "1 mm of rain is 1 litre on every m². Gauge: mm = caught water ÷ the funnel's mouth area")
    }

    // ---- Animals ----

    /** AG34 and AG158: live weight from a tape (v = heart girth cm, body length cm). Schaeffer's formula. */
    fun tapeWeight(v: List<BigDecimal>): EqResult {
        val g = d(v, 0) / 2.54; val l = d(v, 1) / 2.54
        if (g <= 0.0 || l <= 0.0) return fail("Girth and length must be above zero")
        val lb = l * g * g / 300.0
        return EqResult(listOf(r("live weight (kg)", lb * 0.45359237), r("live weight (lb)", lb), r("meat, about 50 % (kg)", lb * 0.45359237 * 0.5)), "Schaeffer: weight (lb) = length × girth² ÷ 300, in inches. Girth just behind the front legs; length from the point of the shoulder to the pin bone. Within about 10 %")
    }

    /** AG35: daily ration of a cow (v = body weight kg, dry matter % of weight, milk L/day, green fodder share % of the roughage). */
    fun cattleFeed(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val pct = d(v, 1); val milk = d(v, 2); val green = d(v, 3)
        if (w <= 0.0 || pct <= 0.0 || pct > 6.0) return fail("Weight must be above zero and the dry matter 1 to 6 % of it")
        if (milk < 0.0 || green < 0.0 || green > 100.0) return fail("Milk cannot be below zero and the green share is 0 to 100 %")
        val dm = w * pct / 100.0
        val conc = 1.0 + milk * 0.4
        val roughDm = Math.max(0.0, dm - conc * 0.9)
        return EqResult(
            listOf(r("dry matter a day (kg)", dm), r("concentrate (kg)", conc), r("green fodder (kg)", roughDm * green / 100.0 / 0.20), r("straw or hay (kg)", roughDm * (100.0 - green) / 100.0 / 0.90), r("water (litres)", dm * 4.0 + milk)),
            "Rules of thumb: dry matter 2.5 to 3 % of body weight; concentrate 1 kg + 1 kg for every 2.5 L of milk; green fodder 20 % and straw 90 % dry matter",
        )
    }

    /** AG37: milk income and cost (v = cows, milk L per cow a day, price per L, feed cost per cow a day, other cost a day). */
    fun milkCost(v: List<BigDecimal>): EqResult {
        val cows = d(v, 0); val milk = d(v, 1); val price = d(v, 2); val feed = d(v, 3); val other = d(v, 4)
        if (cows <= 0.0 || milk <= 0.0) return fail("Cows and milk must be above zero")
        if (price < 0.0 || feed < 0.0 || other < 0.0) return fail("Money values cannot be below zero")
        val litres = cows * milk
        val cost = cows * feed + other
        return EqResult(listOf(r("milk a day (L)", litres), r("income a day", litres * price), r("cost a day", cost), r("profit a day", litres * price - cost), r("profit a month", (litres * price - cost) * 30.0), r("cost per litre", cost / litres)), null)
    }

    /** AG140: what a body condition score means (v = score 1 to 5). */
    fun bodyCondition(v: List<BigDecimal>): EqResult {
        val s = d(v, 0)
        if (s < 1.0 || s > 5.0) return fail("The score goes from 1 (very thin) to 5 (very fat)")
        val look = when { s < 1.75 -> "very thin: backbone, ribs and hip bones sharp, no fat cover"; s < 2.75 -> "thin: ribs easy to see, bones easy to feel"; s < 3.75 -> "good: ribs felt with light pressure, smooth cover"; s < 4.5 -> "fat: bones hard to feel, tail head filling"; else -> "very fat: bones buried, heavy fat round the tail head" }
        val act = when { s < 2.5 -> "feed more energy, check worms and teeth; breeding will be poor"; s <= 3.75 -> "keep the ration as it is"; else -> "cut the concentrate slowly; a fat cow has calving and milk-fever trouble" }
        return EqResult(listOf(text("looks", look), text("do", act), text("target", "dairy cow: 3 to 3.5 at calving, not under 2.5 at peak milk")), "A 1 to 5 scale judged by eye and hand over the ribs, backbone, hips and tail head")
    }

    /** AG141: daily gain and feed conversion (v = start kg, end kg, days, feed kg in all; feed 0 skips). */
    fun dailyGain(v: List<BigDecimal>): EqResult {
        val a = d(v, 0); val b = d(v, 1); val days = d(v, 2); val feed = d(v, 3)
        if (a <= 0.0 || b <= 0.0 || days <= 0.0) return fail("Weights and days must be above zero")
        if (feed < 0.0) return fail("Feed cannot be below zero")
        val gain = b - a
        val rows = arrayListOf(r("gain (kg)", gain), r("gain a day (g)", gain / days * 1000.0))
        if (feed > 0.0 && gain > 0.0) rows += r("feed per kg gain", feed / gain)
        return EqResult(rows, null)
    }

    private val CYCLE = listOf("cow" to 21, "buffalo" to 21, "goat" to 21, "sheep" to 17, "pig" to 21, "horse" to 21)

    /** AG142: breeding time and the next heat (v = animal 1-6, day, month, year, hour heat was first seen 0-23). */
    fun heatCycle(v: List<BigDecimal>): EqResult {
        val k = v[0].toInt(); val hour = v[4].toInt()
        if (k < 1 || k > CYCLE.size) return fail("Animal: 1 cow, 2 buffalo, 3 goat, 4 sheep, 5 pig, 6 horse")
        val c = date(v[1].toInt(), v[2].toInt(), v[3].toInt()) ?: return fail("That date does not exist")
        if (hour < 0 || hour > 23) return fail("The hour goes from 0 to 23")
        val cycle = CYCLE[k - 1].second
        val rows = ArrayList<EqRow>()
        rows += text("animal", CYCLE[k - 1].first)
        if (k <= 2) rows += text("best time to inseminate", if (hour < 12) "the same day, afternoon or evening" else "the next morning (" + plus(c, 1) + ")")
        else rows += text("best time to mate", "12 to 24 hours after heat starts")
        rows += text("next heat if not pregnant", plus(c, cycle) + " (± 2 days)")
        rows += text("heat after that", plus(c, 2 * cycle))
        return EqResult(rows, "The morning-evening rule for cows: heat seen in the morning, serve that evening; seen in the evening, serve next morning. Cycle length: ${cycle} days")
    }

    /** AG143: temperature-humidity index of dairy cattle (v = air °C, humidity %). */
    fun thi(v: List<BigDecimal>): EqResult {
        val t = d(v, 0); val rh = d(v, 1)
        if (rh < 0.0 || rh > 100.0) return fail("Humidity must be from 0 to 100 %")
        val x = (1.8 * t + 32.0) - (0.55 - 0.0055 * rh) * (1.8 * t - 26.0)
        val level = when { x < 68.0 -> "no heat stress"; x < 72.0 -> "mild stress: milk starts to fall"; x < 80.0 -> "moderate stress: give shade, fans, cool water"; x < 90.0 -> "severe stress: wet the cows, feed at night"; else -> "danger: animals can die" }
        return EqResult(listOf(r("THI", x), text("dairy cow", level)), "THI = (1.8T + 32) − (0.55 − 0.0055 RH) × (1.8T − 26). High-yielding cows suffer from about 68")
    }

    /** AG40: a goat or sheep flock (v = animals, average weight kg, dry matter % of weight). */
    fun smallStock(v: List<BigDecimal>): EqResult {
        val n = d(v, 0); val w = d(v, 1); val pct = d(v, 2)
        if (n <= 0.0 || w <= 0.0 || pct <= 0.0 || pct > 7.0) return fail("Animals and weight must be above zero and the dry matter 1 to 7 % of weight")
        val dm = n * w * pct / 100.0
        return EqResult(listOf(r("dry matter a day (kg)", dm), r("green fodder if all green (kg)", dm / 0.22), r("concentrate, 250 g each (kg)", n * 0.25), r("water (litres)", dm * 4.0), r("shed floor (m²)", n * 1.0)), "Rules of thumb: goats eat 3 to 4 % of body weight as dry matter; 250 g concentrate for a grown animal; 1 m² floor each (1.5 m² for a buck or ram)")
    }

    private val GESTATION = listOf("cow" to 283, "buffalo" to 310, "goat" to 150, "sheep" to 147, "pig" to 114, "horse" to 340, "donkey" to 365, "camel" to 390, "rabbit" to 31, "dog" to 63, "cat" to 65)

    /** AG159: due date after mating (v = animal 1-11, day, month, year). */
    fun dueDate(v: List<BigDecimal>): EqResult {
        val k = v[0].toInt()
        if (k < 1 || k > GESTATION.size) return fail("Animal: " + GESTATION.mapIndexed { i, g -> "${i + 1} ${g.first}" }.joinToString(", "))
        val c = date(v[1].toInt(), v[2].toInt(), v[3].toInt()) ?: return fail("That date does not exist")
        val g = GESTATION[k - 1].second
        val spread = Math.max(2, Math.round(g * 0.03).toInt())
        return EqResult(listOf(text("animal", GESTATION[k - 1].first), r("pregnancy (days)", g.toDouble()), text("due", plus(c, g)), text("watch from", plus(c, g - spread)), text("to", plus(c, g + spread))), "Average pregnancy lengths; a healthy birth can be some days early or late")
    }

    // ---- Grazing and fodder ----

    /** AG167: grass yield from a cut square (v = square m², fresh kg cut, dry matter %). */
    fun grassYield(v: List<BigDecimal>): EqResult {
        val m2 = d(v, 0); val kg = d(v, 1); val dm = d(v, 2)
        if (m2 <= 0.0 || kg <= 0.0) return fail("Square area and weight must be above zero")
        if (dm <= 0.0 || dm > 100.0) return fail("Dry matter must be above 0 and at most 100 %")
        val fresh = kg / m2 * 10.0
        return EqResult(listOf(r("fresh grass (t/ha)", fresh), r("dry matter (t/ha)", fresh * dm / 100.0), r("fresh grass (kg/decimal)", kg / m2 * M2_DECIMAL)), "Cut several squares at grazing height and average them. Young green grass is about 15 to 20 % dry matter")
    }

    /** AG168: how many animals a pasture carries (v = area, unit, dry matter kg/ha, usable %, animal kg, intake % of weight, days). */
    fun grazing(v: List<BigDecimal>): EqResult {
        val ha = area(v, 0) ?: return fail(BAD_AREA)
        val dm = d(v, 2); val use = d(v, 3); val w = d(v, 4); val intake = d(v, 5); val days = d(v, 6)
        if (dm <= 0.0 || w <= 0.0 || intake <= 0.0 || days <= 0.0) return fail("Grass, animal weight, intake and days must be above zero")
        if (use <= 0.0 || use > 100.0) return fail("Usable share must be above 0 and at most 100 %")
        val feed = ha * dm * use / 100.0
        val perDay = w * intake / 100.0
        return EqResult(listOf(r("grass the animals can eat (kg dry matter)", feed), r("one animal eats a day (kg)", perDay), r("animal-days", feed / perDay), r("animals for those days", feed / perDay / days)), "Leave half the grass (take half, leave half) so the pasture grows back")
    }

    /** AG169: land for green fodder (v = animals, kg green fodder each a day, yield t/ha a year). */
    fun fodderLand(v: List<BigDecimal>): EqResult {
        val n = d(v, 0); val kg = d(v, 1); val y = d(v, 2)
        if (n <= 0.0 || kg <= 0.0 || y <= 0.0) return fail("All values must be above zero")
        val need = n * kg * 365.0 / 1000.0
        val ha = need / y
        return EqResult(listOf(r("fodder a year (t)", need), r("land (ha)", ha), r("land (decimal)", ha * 10000.0 / M2_DECIMAL), r("land (bigha)", ha * 10000.0 / M2_DECIMAL / 33.0)), "Napier grass gives very roughly 150 to 250 t/ha a year with water and fertiliser; use your own figure")
    }

    /** AG170: how long the hay lasts (v = bales, kg a bale, animals, kg each a day, waste %). */
    fun hayDays(v: List<BigDecimal>): EqResult {
        val bales = d(v, 0); val kg = d(v, 1); val n = d(v, 2); val each = d(v, 3); val waste = d(v, 4)
        if (bales <= 0.0 || kg <= 0.0 || n <= 0.0 || each <= 0.0) return fail("Bales, weight, animals and daily feed must be above zero")
        if (waste < 0.0 || waste >= 100.0) return fail("Waste must be from 0 to under 100 %")
        val stock = bales * kg * (1 - waste / 100.0)
        return EqResult(listOf(r("usable hay (kg)", stock), r("used a day (kg)", n * each), r("days it lasts", stock / (n * each))), null)
    }

    // ---- Poultry ----

    /** AG43: feed conversion of a broiler flock (v = feed kg, birds sold, average live weight kg, age days, livability %). */
    fun fcr(v: List<BigDecimal>): EqResult {
        val feed = d(v, 0); val birds = d(v, 1); val w = d(v, 2); val age = d(v, 3); val live = d(v, 4)
        if (feed <= 0.0 || birds <= 0.0 || w <= 0.0) return fail("Feed, birds and weight must be above zero")
        if (age < 0.0 || live < 0.0 || live > 100.0) return fail("Age cannot be below zero and livability is 0 to 100 %")
        val f = feed / (birds * w)
        val rows = arrayListOf(r("live weight sold (kg)", birds * w), r("FCR", f), r("feed per bird (kg)", feed / birds))
        if (age > 0.0 && live > 0.0) rows += r("EPEF", live * w / (age * f) * 100.0)
        return EqResult(rows, "FCR = feed eaten ÷ live weight sold; lower is better (a good broiler flock is about 1.5 to 1.7). EPEF = livability × weight ÷ (age × FCR) × 100")
    }

    /** AG178: deaths in a flock (v = birds placed, died). */
    fun mortality(v: List<BigDecimal>): EqResult {
        val n = d(v, 0); val dead = d(v, 1)
        if (n <= 0.0 || dead < 0.0 || dead > n) return fail("Deaths must be from 0 to the birds placed")
        return EqResult(listOf(r("mortality (%)", dead / n * 100.0), r("livability (%)", (n - dead) / n * 100.0), r("birds alive", n - dead)), "Under 5 % to market age is a usual broiler target")
    }

    /** AG179: brooder temperature for chicks (v = age in days). */
    fun brooding(v: List<BigDecimal>): EqResult {
        val age = d(v, 0)
        if (age < 0.0 || age > 60.0) return fail("Age must be from 0 to 60 days")
        val week = Math.floor(age / 7.0) + 1.0
        val t = Math.max(21.0, 33.0 - 3.0 * (week - 1.0))
        return EqResult(listOf(r("week", week), text("temperature at chick height", num(t - 1.0) + " to " + num(t + 1.0) + " °C"), r("in °F (middle)", t * 1.8 + 32.0)), "Rule of thumb: about 33 °C in week 1, then 3 °C less each week down to 21 °C. Watch the chicks: huddled = cold, far from the heat and panting = hot")
    }

    /** AG180: eggs and feed of a layer flock (v = hens, eggs a day, feed kg a day, feed price per kg). */
    fun eggCost(v: List<BigDecimal>): EqResult {
        val hens = d(v, 0); val eggs = d(v, 1); val feed = d(v, 2); val price = d(v, 3)
        if (hens <= 0.0 || eggs <= 0.0 || feed <= 0.0) return fail("Hens, eggs and feed must be above zero")
        if (price < 0.0) return fail("The price cannot be below zero")
        return EqResult(listOf(r("hen-day production (%)", eggs / hens * 100.0), r("feed per hen (g)", feed / hens * 1000.0), r("feed per dozen eggs (kg)", feed / eggs * 12.0), r("feed cost per dozen", feed / eggs * 12.0 * price), r("feed cost per egg", feed / eggs * price)), "A good layer flock lays 85 to 95 % at peak and eats about 110 to 120 g a hen")
    }

    // ---- Fish ----

    /** AG50: a rectangular pond (v = length m, width m, average depth m). */
    fun pond(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val w = d(v, 1); val dep = d(v, 2)
        if (l <= 0.0 || w <= 0.0 || dep <= 0.0) return fail("Length, width and depth must be above zero")
        val a = l * w
        return EqResult(listOf(r("water area (m²)", a), r("water area (decimal)", a / M2_DECIMAL), r("water (m³)", a * dep), r("water (litres)", a * dep * 1000.0), r("lime at 1 kg/decimal (kg)", a / M2_DECIMAL)), "Measure the water's edge, and average the depth over several spots. 1 kg lime per decimal is a common pond preparation dose")
    }

    /** AG51: fingerlings to stock (v = pond area, unit, fish per decimal, expected survival %). */
    fun stocking(v: List<BigDecimal>): EqResult {
        val ha = area(v, 0) ?: return fail(BAD_AREA)
        val per = d(v, 2); val surv = d(v, 3)
        if (per <= 0.0) return fail("Fish per decimal must be above zero")
        if (surv <= 0.0 || surv > 100.0) return fail("Survival must be above 0 and at most 100 %")
        val dec = ha * 10000.0 / M2_DECIMAL
        return EqResult(listOf(r("pond (decimal)", dec), r("fingerlings to stock", dec * per), r("fish expected at harvest", dec * per * surv / 100.0), r("fish per m²", per / M2_DECIMAL)), "The right density depends on the species, the fingerling size, feed and aeration; follow your fisheries office")
    }

    /** AG52: daily fish feed (v = fish, average weight g, feed % of body weight a day, feeds a day). */
    fun fishFeed(v: List<BigDecimal>): EqResult {
        val n = d(v, 0); val g = d(v, 1); val pct = d(v, 2); val times = d(v, 3)
        if (n <= 0.0 || g <= 0.0 || pct <= 0.0 || times <= 0.0) return fail("All values must be above zero")
        val bio = n * g / 1000.0
        val feed = bio * pct / 100.0
        return EqResult(listOf(r("fish in the pond (kg)", bio), r("feed a day (kg)", feed), r("feed each time (kg)", feed / times), r("feed a month (kg)", feed * 30.0)), "Small fish eat 5 to 10 % of their weight a day, grown fish 2 to 3 %. Weigh a sample every two weeks and set the feed again")
    }

    /** AG191: weight of all the fish from a sample (v = fish in the sample, sample kg, fish in the pond). */
    fun fishSample(v: List<BigDecimal>): EqResult {
        val n = d(v, 0); val kg = d(v, 1); val all = d(v, 2)
        if (n <= 0.0 || kg <= 0.0 || all <= 0.0) return fail("All values must be above zero")
        val avg = kg / n
        return EqResult(listOf(r("average fish (g)", avg * 1000.0), r("fish per kg", 1.0 / avg), r("all fish (kg)", avg * all)), "Net at least 20 to 30 fish from different places for a fair sample")
    }

    /** AG192: survival and yield at harvest (v = stocked, harvested, harvest kg, pond area, unit). */
    fun fishHarvest(v: List<BigDecimal>): EqResult {
        val st = d(v, 0); val hv = d(v, 1); val kg = d(v, 2)
        val ha = area(v, 3) ?: return fail(BAD_AREA)
        if (st <= 0.0 || hv <= 0.0 || kg <= 0.0) return fail("Stocked, harvested and weight must be above zero")
        return EqResult(listOf(r("survival (%)", hv / st * 100.0), r("average fish (g)", kg / hv * 1000.0), r("yield (kg/decimal)", kg / (ha * 10000.0 / M2_DECIMAL)), r("yield (t/ha)", kg / ha / 1000.0)), AREA_NOTE)
    }

    // ---- Machines ----

    /** AG207: land a machine covers (v = working width m, speed km/h, field efficiency %). */
    fun fieldCapacity(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val s = d(v, 1); val e = d(v, 2)
        if (w <= 0.0 || s <= 0.0) return fail("Width and speed must be above zero")
        if (e <= 0.0 || e > 100.0) return fail("Efficiency must be above 0 and at most 100 %")
        val ha = w * s * e / 1000.0
        return EqResult(listOf(r("hectare an hour", ha), r("decimal an hour", ha * 10000.0 / M2_DECIMAL), r("bigha an hour", ha * 10000.0 / M2_DECIMAL / 33.0), r("hours for a hectare", 1.0 / ha)), "ha/h = width × speed × efficiency ÷ 10. Turning and overlap bring efficiency to about 70 to 85 %")
    }

    /** AG208: fuel cost of a job (v = litres an hour, price per litre, hours, area, unit). */
    fun fuelCost(v: List<BigDecimal>): EqResult {
        val lph = d(v, 0); val price = d(v, 1); val h = d(v, 2)
        val ha = area(v, 3) ?: return fail(BAD_AREA)
        if (lph <= 0.0 || price <= 0.0 || h <= 0.0) return fail("Fuel use, price and hours must be above zero")
        val cost = lph * price * h
        return EqResult(listOf(r("fuel (litres)", lph * h), r("fuel cost", cost), r("cost per hour", lph * price), r("cost per hectare", cost / ha), r("cost per decimal", cost / ha * M2_DECIMAL / 10000.0)), AREA_NOTE)
    }

    /** AG209: own a machine or hire it (v = price, resale %, life years, interest %, repairs a year, running cost an hour, hire rate an hour, hours a year). */
    fun buyOrRent(v: List<BigDecimal>): EqResult {
        val price = d(v, 0); val resale = d(v, 1); val life = d(v, 2); val rate = d(v, 3); val repair = d(v, 4); val run = d(v, 5); val hire = d(v, 6); val hours = d(v, 7)
        if (price <= 0.0 || life <= 0.0 || hire <= 0.0 || hours <= 0.0) return fail("Price, life, hire rate and hours must be above zero")
        if (resale < 0.0 || resale >= 100.0 || rate < 0.0 || repair < 0.0 || run < 0.0) return fail("Resale is 0 to under 100 %; the rest cannot be below zero")
        val salvage = price * resale / 100.0
        val fixed = (price - salvage) / life + (price + salvage) / 2.0 * rate / 100.0 + repair
        val own = fixed / hours + run
        val rows = arrayListOf(r("fixed cost a year", fixed), r("owning cost an hour", own), r("hiring cost an hour", hire))
        if (hire > run) rows += r("break-even hours a year", fixed / (hire - run))
        rows += text("cheaper", if (own < hire) "buy" else "hire")
        return EqResult(rows, "Fixed cost = depreciation + interest on the average value + repairs. Above the break-even hours owning is cheaper")
    }

    // ---- Storage and processing ----

    /** AG219: sell now or store (v = price now, price expected later, months, storage cost per unit a month, loss %, interest % a year). */
    fun sellOrStore(v: List<BigDecimal>): EqResult {
        val now = d(v, 0); val later = d(v, 1); val m = d(v, 2); val cost = d(v, 3); val loss = d(v, 4); val rate = d(v, 5)
        if (now <= 0.0 || later <= 0.0 || m <= 0.0) return fail("Both prices and the months must be above zero")
        if (cost < 0.0 || loss < 0.0 || loss >= 100.0 || rate < 0.0) return fail("Loss is 0 to under 100 %; the rest cannot be below zero")
        val net = later * (1 - loss / 100.0) - cost * m - now * rate / 100.0 * m / 12.0
        val even = (now + cost * m + now * rate / 100.0 * m / 12.0) / (1 - loss / 100.0)
        return EqResult(listOf(r("net price if stored", net), r("gain per unit", net - now), r("price needed to break even", even), text("better", if (net > now) "store" else "sell now")), "Storing costs rent, the weight you lose, and the interest on the money you wait for")
    }

    private val STORE = listOf(
        "potato (table)" to "4 to 10 °C · 90-95 % · 5 to 8 months", "onion" to "0 °C · 65-70 % · 6 to 8 months", "garlic" to "0 °C · 65-70 % · 6 to 7 months",
        "tomato, ripe" to "8 to 10 °C · 90-95 % · 1 to 3 weeks", "tomato, green" to "13 °C · 90-95 % · 2 to 4 weeks", "cabbage" to "0 °C · 95-100 % · 3 to 6 months",
        "cauliflower" to "0 °C · 95 % · 3 to 4 weeks", "carrot" to "0 °C · 95-100 % · 4 to 6 months", "brinjal" to "10 to 12 °C · 90-95 % · 1 to 2 weeks",
        "cucumber" to "10 to 12 °C · 95 % · 10 to 14 days", "green chilli" to "7 to 10 °C · 90-95 % · 2 to 3 weeks", "mango" to "13 °C · 85-90 % · 2 to 3 weeks",
        "banana, green" to "13 to 14 °C · 90-95 % · 1 to 4 weeks", "papaya" to "7 to 13 °C · 85-90 % · 1 to 3 weeks", "pineapple" to "7 to 13 °C · 85-90 % · 2 to 4 weeks",
        "litchi" to "2 to 5 °C · 90-95 % · 3 to 5 weeks", "guava" to "5 to 10 °C · 90 % · 2 to 3 weeks", "orange" to "3 to 9 °C · 85-90 % · 3 to 8 weeks", "apple" to "0 to 4 °C · 90-95 % · 3 to 8 months",
    )

    /** AG220: cold store conditions of a fruit or vegetable (v = crop number 1-19). */
    fun storage(v: List<BigDecimal>): EqResult {
        val k = v[0].toInt()
        if (k < 1 || k > STORE.size) return fail("Crop: " + STORE.mapIndexed { i, s -> "${i + 1} ${s.first}" }.joinToString(", "))
        val parts = STORE[k - 1].second.split(" · ")
        return EqResult(listOf(text("crop", STORE[k - 1].first), text("temperature", parts[0]), text("humidity", parts[1]), text("keeps for", parts[2])), "Typical cold-store figures; the variety and ripeness change them. Banana, mango and other tropical fruit are hurt by cold below these temperatures")
    }

    /** AG221: mix two milks for a fat % (v = fat % of A, fat % of B, wanted fat %, total kg). Pearson's square. */
    fun fatMix(v: List<BigDecimal>): EqResult {
        val a = d(v, 0); val b = d(v, 1); val t = d(v, 2); val total = d(v, 3)
        if (a < 0.0 || b < 0.0 || total <= 0.0) return fail("Fat cannot be below zero and the total must be above zero")
        if (a == b) return fail("The two fat values are the same")
        if (t < Math.min(a, b) || t > Math.max(a, b)) return fail("The wanted fat must lie between the two")
        val partA = Math.abs(t - b); val partB = Math.abs(a - t)
        return EqResult(listOf(r("A (kg)", total * partA / (partA + partB)), r("B (kg)", total * partB / (partA + partB))), "Pearson's square. For example cream 40 % with skim milk 0.1 % for a 3.5 % milk")
    }

    // ---- Business ----

    /** AG28: cost and profit of a crop (v = seed, fertiliser, pesticide, irrigation, labour, land rent, other, yield kg, price per kg). */
    fun cropProfit(v: List<BigDecimal>): EqResult {
        val costs = (0..6).map { d(v, it) }; val y = d(v, 7); val p = d(v, 8)
        if (costs.any { it < 0.0 } || p < 0.0) return fail("Money values cannot be below zero")
        if (y <= 0.0) return fail("The yield must be above zero")
        val cost = costs.sum(); val income = y * p
        val rows = arrayListOf(r("total cost", cost), r("income", income), r("profit", income - cost), r("cost per kg", cost / y))
        if (cost > 0.0) rows += r("benefit-cost ratio", income / cost)
        return EqResult(rows, "Count your own family's labour and your own land at the going rate to see the true profit")
    }

    /** AG231: benefit-cost ratio and return (v = total cost, gross income). */
    fun bcr(v: List<BigDecimal>): EqResult {
        val cost = d(v, 0); val income = d(v, 1)
        if (cost <= 0.0 || income < 0.0) return fail("Cost must be above zero and income cannot be below zero")
        return EqResult(listOf(r("benefit-cost ratio", income / cost), r("net return", income - cost), r("return on cost (%)", (income - cost) / cost * 100.0)), "A ratio above 1 means a profit; 1.5 means every 100 spent brings back 150")
    }

    /** AG232: what a market price leaves in hand (v = market price, transport per unit, commission %, market fee %, weight loss %). */
    fun netPrice(v: List<BigDecimal>): EqResult {
        val p = d(v, 0); val tr = d(v, 1); val com = d(v, 2); val fee = d(v, 3); val loss = d(v, 4)
        if (p <= 0.0) return fail("The market price must be above zero")
        if (tr < 0.0 || com < 0.0 || fee < 0.0 || loss < 0.0 || com + fee >= 100.0 || loss >= 100.0) return fail("Costs cannot be below zero, and the percentages must stay under 100")
        val net = p * (1 - loss / 100.0) * (1 - (com + fee) / 100.0) - tr
        return EqResult(listOf(r("net price per unit", net), r("lost on the way per unit", p - net), r("share kept (%)", net / p * 100.0)), "Compare this with the price offered at your farm gate")
    }

    // ---- Garden ----

    /** AG243: yield from fruit counts (v = plants, fruits a plant, fruit g, loss %, area, unit; area 0 skips). */
    fun plantYield(v: List<BigDecimal>): EqResult {
        val n = d(v, 0); val fr = d(v, 1); val g = d(v, 2); val loss = d(v, 3)
        if (n <= 0.0 || fr <= 0.0 || g <= 0.0) return fail("Plants, fruits and fruit weight must be above zero")
        if (loss < 0.0 || loss >= 100.0) return fail("Loss must be from 0 to under 100 %")
        val kg = n * fr * g / 1000.0 * (1 - loss / 100.0)
        val rows = arrayListOf(r("per plant (kg)", fr * g / 1000.0), r("total (kg)", kg))
        if (d(v, 4) > 0.0) { val ha = area(v, 4) ?: return fail(BAD_AREA); rows += r("yield (t/ha)", kg / ha / 1000.0) }
        return EqResult(rows, "Count the fruits on 10 plants picked at random and type the average")
    }

    /** AG244: mulch film for beds (v = area, unit, bed width m, furrow width m, film width m, thickness micron). */
    fun mulch(v: List<BigDecimal>): EqResult {
        val ha = area(v, 0) ?: return fail(BAD_AREA)
        val bed = d(v, 2); val fur = d(v, 3); val film = d(v, 4); val mic = d(v, 5)
        if (bed <= 0.0 || fur < 0.0 || film <= 0.0 || mic <= 0.0) return fail("Bed, film width and thickness must be above zero")
        val len = ha * 10000.0 / (bed + fur)
        val m2 = len * film
        return EqResult(listOf(r("bed length in all (m)", len), r("film (m²)", m2), r("film (kg)", m2 * mic * 1e-6 * 920.0), r("rolls of 400 m", len / 400.0)), "Film width = bed top + both sides + 20 to 30 cm to bury. Polyethylene weighs 0.92 g/cm³")
    }

    /** AG245: soil mix for pots or bags (v = shape 1 round pot 2 bag, A cm, B cm, height cm, number, soil, compost, cocopeat parts). */
    fun potSoil(v: List<BigDecimal>): EqResult {
        val shape = v[0].toInt(); val a = d(v, 1); val b = d(v, 2); val h = d(v, 3); val n = d(v, 4)
        val parts = listOf(d(v, 5), d(v, 6), d(v, 7))
        if (shape != 1 && shape != 2) return fail("Shape: 1 round pot (A top diameter, B bottom diameter), 2 bag or box (A length, B width)")
        if (a <= 0.0 || b <= 0.0 || h <= 0.0 || n <= 0.0) return fail("Sizes and number must be above zero")
        if (parts.any { it < 0.0 } || parts.sum() <= 0.0) return fail("Type the mix parts, for example 2 : 1 : 1")
        val each = (if (shape == 1) Math.PI * h / 12.0 * (a * a + a * b + b * b) else a * b * h) / 1000.0
        val total = each * n * 0.9
        val sum = parts.sum()
        return EqResult(listOf(r("one pot (litres)", each), r("mix to fill 90 % (litres)", total), r("soil (litres)", total * parts[0] / sum), r("compost (litres)", total * parts[1] / sum), r("cocopeat (litres)", total * parts[2] / sum)), "Fill to 90 % to leave room for water. A common mix is 2 soil : 1 compost : 1 cocopeat")
    }

    // ---- Forest ----

    /** AG68: timber volume (v = kind 1 round log 2 sawn, girth or width inch, thickness inch (sawn), length ft, pieces). */
    fun timber(v: List<BigDecimal>): EqResult {
        val kind = v[0].toInt(); val a = d(v, 1); val t = d(v, 2); val len = d(v, 3); val n = d(v, 4)
        if (kind != 1 && kind != 2) return fail("Kind: 1 round log (A = girth at the middle, inches), 2 sawn (A = width, B = thickness, inches)")
        if (a <= 0.0 || len <= 0.0 || n <= 0.0 || (kind == 2 && t <= 0.0)) return fail("Sizes, length and pieces must be above zero")
        val rows = ArrayList<EqRow>()
        if (kind == 1) {
            val hoppus = (a / 4.0) * (a / 4.0) * len / 144.0
            val real = a * a * len / (4.0 * Math.PI * 144.0)
            rows += r("quarter-girth volume (cft)", hoppus * n); rows += r("true round volume (cft)", real * n); rows += r("true round volume (m³)", real * n * 0.0283168466)
        } else {
            val cft = a * t * len / 144.0
            rows += r("each (cft)", cft); rows += r("total (cft)", cft * n); rows += r("total (m³)", cft * n * 0.0283168466)
        }
        return EqResult(rows, "Round logs are traded by the quarter-girth rule: (girth ÷ 4)² × length ÷ 144, which allows for sawing waste")
    }

    /** AG254: a standing tree (v = distance m, angle to the top °, eye height m, girth at breast height cm, form factor). */
    fun standingTree(v: List<BigDecimal>): EqResult {
        val dist = d(v, 0); val ang = d(v, 1); val eye = d(v, 2); val girth = d(v, 3); val ff = d(v, 4)
        if (dist <= 0.0 || ang <= 0.0 || ang >= 89.0) return fail("Distance must be above zero and the angle between 0 and 89°")
        if (eye < 0.0 || girth < 0.0 || ff <= 0.0 || ff > 1.0) return fail("Eye height and girth cannot be below zero; the form factor is above 0 to 1")
        val h = dist * Math.tan(Math.toRadians(ang)) + eye
        val rows = arrayListOf(r("height (m)", h), r("height (ft)", h / 0.3048))
        if (girth > 0.0) {
            val dia = girth / Math.PI / 100.0
            val vol = Math.PI / 4.0 * dia * dia * h * ff
            rows += r("diameter at breast height (cm)", dia * 100.0); rows += r("stem volume (m³)", vol); rows += r("stem volume (cft)", vol / 0.0283168466)
        }
        return EqResult(rows, "Stand back on level ground and sight the top. Volume = basal area × height × form factor (about 0.4 to 0.5 for most trees); girth 0 gives the height only")
    }

    // ---- Greenhouse ----

    private fun svp(t: Double) = 0.6108 * Math.exp(17.27 * t / (t + 237.3))

    /** AG263: vapour pressure deficit (v = air °C, humidity %, leaf minus air °C). */
    fun vpd(v: List<BigDecimal>): EqResult {
        val t = d(v, 0); val rh = d(v, 1); val off = d(v, 2)
        if (rh <= 0.0 || rh > 100.0) return fail("Humidity must be above 0 and at most 100 %")
        if (t < -10.0 || t > 60.0) return fail("Use −10 to 60 °C")
        val air = svp(t) * (1 - rh / 100.0)
        val leaf = svp(t + off) - svp(t) * rh / 100.0
        val x = leaf
        val level = when { x < 0.4 -> "too low: wet leaves, disease risk"; x < 0.8 -> "low: good for cuttings and seedlings"; x <= 1.2 -> "ideal for leafy growth"; x <= 1.6 -> "good for flowering and fruit"; else -> "too high: plants close their pores" }
        return EqResult(listOf(r("air VPD (kPa)", air), r("leaf VPD (kPa)", leaf), text("for the plant", level)), "Leaves usually run 1 to 3 °C cooler than the air; type that as a minus number")
    }

    /** AG264: daily light integral (v = PPFD µmol/m²/s, hours of light, lux; lux is used when PPFD is 0). */
    fun dli(v: List<BigDecimal>): EqResult {
        var ppfd = d(v, 0); val h = d(v, 1); val lux = d(v, 2)
        if (ppfd < 0.0 || lux < 0.0) return fail("Light cannot be below zero")
        if (h <= 0.0 || h > 24.0) return fail("Hours must be above 0 and at most 24")
        val fromLux = ppfd == 0.0 && lux > 0.0
        if (fromLux) ppfd = lux * 0.0185
        if (ppfd <= 0.0) return fail("Type the PPFD, or the lux")
        val x = ppfd * h * 3600.0 / 1e6
        val level = when { x < 6.0 -> "very low: only shade plants"; x < 12.0 -> "low: leafy herbs, seedlings"; x < 20.0 -> "medium: lettuce, most pot plants"; x < 30.0 -> "high: tomato, pepper, cucumber"; else -> "very high: full-sun crops" }
        return EqResult(listOf(r("PPFD (µmol/m²/s)", ppfd), r("DLI (mol/m²/day)", x), text("suits", level)), if (fromLux) "Lux was turned into PPFD with 0.0185 (sunlight); LED and other lamps have other factors" else "DLI = PPFD × hours × 3600 ÷ 1,000,000")
    }

    /** AG265: EC in other units and a pH check (v = EC mS/cm, pH; 0 skips a box). */
    fun ecPh(v: List<BigDecimal>): EqResult {
        val ec = d(v, 0); val ph = d(v, 1)
        if (ec < 0.0 || ph < 0.0 || ph > 14.0) return fail("EC cannot be below zero and pH is 0 to 14")
        val rows = ArrayList<EqRow>()
        if (ec > 0.0) { rows += r("µS/cm", ec * 1000.0); rows += r("ppm (500 scale)", ec * 500.0); rows += r("ppm (700 scale)", ec * 700.0); rows += text("EC", when { ec < 0.8 -> "weak: seedlings only"; ec <= 2.5 -> "usual range for most crops in solution"; ec <= 3.5 -> "strong: fruiting tomato, pepper"; else -> "very salty: risk of root burn" }) }
        if (ph > 0.0) rows += text("pH", when { ph < 5.5 -> "acid: add lime (soil) or pH-up (solution)"; ph <= 6.5 -> "good for solution culture and most crops"; ph <= 7.5 -> "good for most soils; high for solution culture"; else -> "alkaline: iron and zinc get locked" })
        if (rows.isEmpty()) return fail("Type an EC or a pH")
        return EqResult(rows, "1 mS/cm = 1 dS/m. Meters show ppm on a 500 or a 700 scale; check which one yours uses")
    }

    // ---- Special farming ----

    /** AG73: a mushroom batch (v = dry substrate kg, biological efficiency %, dry kg a bag, price per kg, cost in all). */
    fun mushroom(v: List<BigDecimal>): EqResult {
        val sub = d(v, 0); val be = d(v, 1); val bag = d(v, 2); val price = d(v, 3); val cost = d(v, 4)
        if (sub <= 0.0 || be <= 0.0 || bag <= 0.0) return fail("Substrate, efficiency and bag weight must be above zero")
        if (price < 0.0 || cost < 0.0) return fail("Money values cannot be below zero")
        val fresh = sub * be / 100.0
        return EqResult(listOf(r("bags", sub / bag), r("fresh mushroom (kg)", fresh), r("spawn at 3 % of wet substrate (kg)", sub * 3.0 * 0.03), r("income", fresh * price), r("profit", fresh * price - cost)), "Biological efficiency = fresh mushroom ÷ dry substrate × 100; oyster mushroom on straw gives very roughly 60 to 100 %. Wet substrate is taken as 3 × dry")
    }

    /** AG74: honey income and sugar syrup (v = hives, honey kg a hive a year, price per kg, cost a hive a year, syrup litres wanted, sugar parts to 1 part water). */
    fun bees(v: List<BigDecimal>): EqResult {
        val hives = d(v, 0); val honey = d(v, 1); val price = d(v, 2); val cost = d(v, 3); val syrup = d(v, 4); val ratio = d(v, 5)
        if (hives <= 0.0 || honey < 0.0 || price < 0.0 || cost < 0.0 || syrup < 0.0) return fail("Hives must be above zero; the rest cannot be below zero")
        val rows = arrayListOf(r("honey a year (kg)", hives * honey), r("income", hives * honey * price), r("profit", hives * (honey * price - cost)))
        if (syrup > 0.0) {
            if (ratio <= 0.0) return fail("Sugar parts must be above zero (1 for spring syrup, 2 for autumn)")
            // 1 kg sugar adds about 0.63 L to the water it dissolves in
            val water = syrup / (1.0 + 0.63 * ratio)
            rows += r("syrup: sugar (kg)", water * ratio); rows += r("syrup: water (L)", water)
        }
        return EqResult(rows, "Syrup 1 : 1 (sugar : water) builds the colony up; 2 : 1 is winter store. Syrup litres 0 skips it")
    }

    /** AG275: a vermicompost bed (v = length m, width m, height m, compost price per kg). */
    fun vermi(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val w = d(v, 1); val h = d(v, 2); val price = d(v, 3)
        if (l <= 0.0 || w <= 0.0 || h <= 0.0) return fail("Length, width and height must be above zero")
        if (price < 0.0) return fail("The price cannot be below zero")
        val raw = l * w * h * 500.0
        val out = raw * 0.45
        return EqResult(listOf(r("raw dung and waste (kg)", raw), r("worms to start (kg)", l * w * 1.0), r("compost in about 60 days (kg)", out), r("value of one batch", out * price)), "Rules of thumb: half-rotted dung packs about 500 kg/m³, 1 kg of worms per m² of bed, and 40 to 50 % comes out as compost. Keep the bed under 60 cm high, shaded and moist")
    }

    // ---- Plantation crops ----

    /** AG285: jaggery from sugarcane (v = cane kg, juice Brix %, juice extraction %, jaggery price per kg). */
    fun sugarcane(v: List<BigDecimal>): EqResult {
        val cane = d(v, 0); val brix = d(v, 1); val ext = d(v, 2); val price = d(v, 3)
        if (cane <= 0.0 || brix <= 0.0 || brix > 30.0 || ext <= 0.0 || ext > 100.0) return fail("Cane must be above zero, Brix 1 to 30 and extraction above 0 to 100 %")
        if (price < 0.0) return fail("The price cannot be below zero")
        val juice = cane * ext / 100.0
        val gur = juice * brix / 100.0 / 0.90
        return EqResult(listOf(r("juice (kg)", juice), r("jaggery (kg)", gur), r("recovery (% of cane)", gur / cane * 100.0), r("value", gur * price)), "An estimate: jaggery is taken as 90 % solids and all the juice solids are kept. A bullock or small power crusher takes out 50 to 65 % juice; ripe cane reads 18 to 22 Brix")
    }

    /** AG286: jute fibre (v = area, unit, green plants t/ha, fibre recovery %). */
    fun jute(v: List<BigDecimal>): EqResult {
        val ha = area(v, 0) ?: return fail(BAD_AREA)
        val green = d(v, 2); val rec = d(v, 3)
        if (green <= 0.0 || rec <= 0.0 || rec > 20.0) return fail("Green weight must be above zero and recovery above 0 to 20 %")
        val fibre = green * 1000.0 * rec / 100.0
        return EqResult(listOf(r("fibre (kg/ha)", fibre), r("fibre in all (kg)", fibre * ha), r("fibre (mon/bigha)", fibre * 33.0 * M2_DECIMAL / 10000.0 / MON_KG), r("sticks, about 2 × fibre (kg)", fibre * ha * 2.0)), "Dry fibre is about 5 to 7 % of the green plant weight. $AREA_NOTE")
    }

    /** AG287: seed potato and tuber grade (v = area, unit, row gap cm, plant gap cm, seed piece g, tuber diameter mm; 0 skips the grade). */
    fun potato(v: List<BigDecimal>): EqResult {
        val ha = area(v, 0) ?: return fail(BAD_AREA)
        val row = d(v, 2); val gap = d(v, 3); val g = d(v, 4); val dia = d(v, 5)
        if (row <= 0.0 || gap <= 0.0 || g <= 0.0) return fail("Gaps and seed weight must be above zero")
        if (dia < 0.0) return fail("Diameter cannot be below zero")
        val plants = ha * 10000.0 * 10000.0 / (row * gap)
        val rows = arrayListOf(r("seed pieces", plants), r("seed (kg)", plants * g / 1000.0), r("seed (kg/ha)", plants * g / 1000.0 / ha))
        if (dia > 0.0) rows += text("grade", when { dia < 28.0 -> "under-size (below 28 mm)"; dia <= 40.0 -> "small seed size (28 to 40 mm)"; dia <= 55.0 -> "seed and table size (40 to 55 mm)"; else -> "large table size (above 55 mm)" })
        return EqResult(rows, "A usual planting is 60 cm rows, 20 to 25 cm between plants and 30 to 40 g seed pieces. Grade limits differ by country")
    }

    /** AG288: made tea from green leaf, and bushes (v = green leaf kg, outturn %, area, unit, row gap cm, bush gap cm; area 0 skips bushes). */
    fun tea(v: List<BigDecimal>): EqResult {
        val leaf = d(v, 0); val out = d(v, 1)
        if (leaf < 0.0 || out <= 0.0 || out > 40.0) return fail("Leaf cannot be below zero and outturn is above 0 to 40 %")
        val rows = ArrayList<EqRow>()
        if (leaf > 0.0) { rows += r("made tea (kg)", leaf * out / 100.0); rows += r("green leaf per kg of tea (kg)", 100.0 / out) }
        if (d(v, 2) > 0.0) {
            val ha = area(v, 2) ?: return fail(BAD_AREA)
            val row = d(v, 4); val gap = d(v, 5)
            if (row <= 0.0 || gap <= 0.0) return fail("Both gaps must be above zero")
            rows += r("bushes", ha * 10000.0 * 10000.0 / (row * gap))
        }
        if (rows.isEmpty()) return fail("Type the green leaf, or an area with the gaps")
        return EqResult(rows, "About 4.4 to 4.6 kg of green leaf make 1 kg of black tea (outturn 22 to 23 %)")
    }

    // ---- Sustainable ----

    /** AG299: rough greenhouse gases of a farm year (v = diesel L, electricity kWh, kg CO₂ per kWh, nitrogen kg N, cattle, flooded rice ha, rice days). */
    fun carbon(v: List<BigDecimal>): EqResult {
        val diesel = d(v, 0); val kwh = d(v, 1); val grid = d(v, 2); val n = d(v, 3); val cattle = d(v, 4); val rice = d(v, 5); val days = d(v, 6)
        if (v.any { it.signum() < 0 }) return fail("Values cannot be below zero")
        val a = diesel * 2.68; val b = kwh * grid; val c = n * 0.01 * 44.0 / 28.0 * 273.0; val e = cattle * 60.0 * 27.2; val f = rice * days * 1.3 * 27.2
        val sum = a + b + c + e + f
        if (sum <= 0.0) return fail("Type at least one value")
        return EqResult(listOf(r("diesel (kg CO₂e)", a), r("electricity (kg CO₂e)", b), r("nitrogen fertiliser (kg CO₂e)", c), r("cattle (kg CO₂e)", e), r("flooded rice (kg CO₂e)", f), r("total (t CO₂e)", sum / 1000.0)), "A rough account with default factors: diesel 2.68 kg CO₂ a litre; 1 % of fertiliser N lost as N₂O; about 60 kg methane a head of cattle a year; 1.3 kg methane a hectare a day for flooded rice. Real farms differ a lot")
    }

    /** AG300: nitrogen use efficiency (v = N applied kg/ha, yield kg/ha, N in the harvest %). */
    fun nue(v: List<BigDecimal>): EqResult {
        val n = d(v, 0); val y = d(v, 1); val pct = d(v, 2)
        if (n <= 0.0 || y <= 0.0) return fail("Nitrogen and yield must be above zero")
        if (pct <= 0.0 || pct > 10.0) return fail("N in the harvest must be above 0 and at most 10 %")
        val out = y * pct / 100.0
        val eff = out / n * 100.0
        return EqResult(listOf(r("N taken away in the harvest (kg/ha)", out), r("N use efficiency (%)", eff), r("kg of crop per kg N", y / n), r("N balance (kg/ha)", n - out), text("reading", when { eff < 50.0 -> "low: much nitrogen is lost"; eff <= 90.0 -> "good"; else -> "very high: the soil is being mined" })), "Rice and wheat grain hold about 1.2 to 2 % N, maize 1.3 to 1.5 %. 50 to 90 % is the range to aim for")
    }

    // ---- Our own ----

    /** AX2: a season plan (v = area, unit, seed kg/ha, seed price, urea, TSP, MOP kg/ha, urea, TSP, MOP price per kg, irrigation cost/ha, labour days/ha, wage, other cost/ha, yield t/ha, price per kg). */
    fun seasonPlan(v: List<BigDecimal>): EqResult {
        val ha = area(v, 0) ?: return fail(BAD_AREA)
        val x = (2..15).map { d(v, it) }
        if (x.any { it < 0.0 }) return fail("Values cannot be below zero")
        val seedKg = x[0] * ha; val urea = x[2] * ha; val tsp = x[3] * ha; val mop = x[4] * ha
        val labourDays = x[9] * ha
        val cost = seedKg * x[1] + urea * x[5] + tsp * x[6] + mop * x[7] + x[8] * ha + labourDays * x[10] + x[11] * ha
        val yieldKg = x[12] * 1000.0 * ha
        val income = yieldKg * x[13]
        val rows = arrayListOf(r("seed (kg)", seedKg), r("urea (kg)", urea), r("TSP (kg)", tsp), r("MOP (kg)", mop), r("labour (days)", labourDays), r("total cost", cost), r("harvest (kg)", yieldKg), r("income", income), r("profit", income - cost))
        if (yieldKg > 0.0) rows += r("cost per kg", cost / yieldKg)
        return EqResult(rows, "Type your own per-hectare rates once; then change only the area. $AREA_NOTE")
    }

    /** AX3: which of three crops pays best (v = for each crop: cost per ha, yield kg/ha, price per kg, months on the land). */
    fun compareCrops(v: List<BigDecimal>): EqResult {
        val rows = ArrayList<EqRow>()
        var best = -1; var bestValue = Double.NEGATIVE_INFINITY
        var bestMonth = -1; var bestMonthValue = Double.NEGATIVE_INFINITY
        for (i in 0..2) {
            val cost = d(v, i * 4); val y = d(v, i * 4 + 1); val p = d(v, i * 4 + 2); val m = d(v, i * 4 + 3)
            if (cost < 0.0 || y < 0.0 || p < 0.0 || m < 0.0) return fail("Values cannot be below zero")
            if (y <= 0.0) continue
            val profit = y * p - cost
            rows += r("crop ${i + 1}: profit per ha", profit)
            if (profit > bestValue) { bestValue = profit; best = i }
            if (m > 0.0) { rows += r("crop ${i + 1}: profit per ha a month", profit / m); if (profit / m > bestMonthValue) { bestMonthValue = profit / m; bestMonth = i } }
            if (cost > 0.0) rows += r("crop ${i + 1}: benefit-cost ratio", y * p / cost)
        }
        if (best < 0) return fail("Type the cost, yield and price of at least one crop")
        rows += text("most profit", "crop ${best + 1}")
        if (bestMonth >= 0) rows += text("most profit for the time on the land", "crop ${bestMonth + 1}")
        return EqResult(rows, "A short crop with less profit can still win when it frees the land for another crop; price risk is not counted")
    }
}
