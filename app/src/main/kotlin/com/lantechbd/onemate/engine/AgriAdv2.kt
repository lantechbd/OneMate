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
 * Advanced Agriculture calculators, animals, fish, machines and after-harvest part. Textbook or extension rules of
 * thumb, named in each note. Drug, vaccine and withdrawal times are never given: the product label and the vet decide.
 */
object AgriAdv2 {
    private fun fail(n: String) = AK.fail(n)
    private fun r(l: String, d: Double) = AK.r(l, d)
    private fun text(l: String, v: String) = AK.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = AK.d(v, i)
    private fun res(note: String, vararg rows: EqRow) = AK.res(note, rows.toList())

    /** AG144: calf milk and colostrum (v = birth weight kg, litres of colostrum already given). */
    fun calf(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0) || d(v, 1) < 0.0) return fail(AK.POS)
        val w = d(v, 0)
        return res("Rule: colostrum 10 % of body weight within 6 hours (best within 2) and again within 12 hours; then milk 10 % of weight a day in 2 or 3 feeds, slowly weaned at 8 to 12 weeks. A vet decides for a weak or sick calf", r("colostrum in the first 6 hours (L)", w * 0.10), r("still to give (L)", max(0.0, w * 0.10 - d(v, 1))), r("milk a day (L)", w * 0.10), r("per feed at 3 feeds (L)", w * 0.10 / 3.0))
    }

    /** AG145: dry matter intake of a dairy cow (v = body weight kg, milk kg/day, fat %, weeks since calving). */
    fun dmi(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0) || d(v, 1) < 0.0 || d(v, 2) < 0.0 || d(v, 3) < 0.0) return fail(AK.POS)
        val fcm = d(v, 1) * (0.4 + 0.15 * d(v, 2))
        val x = (0.372 * fcm + 0.0968 * d(v, 0).pow(0.75)) * (1.0 - exp(-0.192 * (d(v, 3) + 3.67)))
        return res("NRC (2001) equation: DMI = (0.372 × FCM + 0.0968 × BW^0.75) × (1 − e^(−0.192 × (weeks + 3.67))). Heat, wet feed and poor forage lower it", r("fat-corrected milk (kg)", fcm), r("dry matter intake (kg/day)", x), r("as % of body weight", x / d(v, 0) * 100.0), r("as-fed at 35 % dry matter (kg)", x / 0.35))
    }

    /** AG146: mixed ration batch (v = animals, dry matter per animal kg, shares of feed A, B, C of the dry matter %, dry matter % of A, B, C as fed). */
    fun tmr(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 5, 6, 7) || !AK.nonNeg(v, 2, 3, 4)) return fail(AK.POS)
        val sh = (2..4).sumOf { d(v, it) }
        if (Math.abs(sh - 100.0) > 0.5) return fail("The three shares must add up to 100 %")
        val out = ArrayList<EqRow>()
        var total = 0.0
        for (i in 0..2) { val dm = d(v, 0) * d(v, 1) * d(v, 2 + i) / 100.0; val fed = dm / (d(v, 5 + i) / 100.0); total += fed; out += r("feed ${"ABC"[i]} as fed (kg)", fed) }
        out += r("batch in total (kg as fed)", total); out += r("per animal (kg as fed)", total / d(v, 0))
        return AK.res("As fed = dry matter wanted ÷ dry matter fraction of the feed. Mix long fibre first, grains last; do not store the mix more than a day in hot weather", out)
    }

    /** AG147: energy balance of a dairy cow (v = body weight kg, milk kg, fat %, protein %, dry matter intake kg, energy of the ration Mcal NEL per kg dry matter). */
    fun energyBalance(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 4, 5) || d(v, 1) < 0.0 || d(v, 2) < 0.0 || d(v, 3) < 0.0) return fail(AK.POS)
        val maint = 0.08 * d(v, 0).pow(0.75)
        val milk = d(v, 1) * (0.0929 * d(v, 2) + 0.0563 * d(v, 3) + 0.192)
        val need = maint + milk; val sup = d(v, 4) * d(v, 5)
        return res("NRC: maintenance 0.08 Mcal × BW^0.75; milk Mcal = kg × (0.0929 × fat% + 0.0563 × protein% + 0.192). A negative balance early in lactation is usual, but a large one costs body condition and fertility", r("maintenance need (Mcal NEL)", maint), r("milk need (Mcal NEL)", milk), r("supply (Mcal NEL)", sup), r("balance (Mcal NEL)", sup - need), text("reading", if (sup >= need) "enough energy" else "short of energy: more concentrate or better forage"))
    }

    /** AG148: fat-corrected and energy-corrected milk (v = milk kg, fat %, protein %). */
    fun fcm(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0) || d(v, 1) < 0.0 || d(v, 2) < 0.0) return fail(AK.POS)
        val m = d(v, 0); val f = d(v, 1); val p = d(v, 2)
        return res("FCM 4 % = 0.4 × milk + 15 × fat kg. ECM = 0.327 × milk + 12.95 × fat kg + 7.2 × protein kg. They let cows with different milk be compared", r("4 % fat-corrected milk (kg)", 0.4 * m + 15.0 * m * f / 100.0), r("energy-corrected milk (kg)", 0.327 * m + 12.95 * m * f / 100.0 + 7.2 * m * p / 100.0))
    }

    /** AG149: lactation yield (v = milk so far kg, days milked, milk of the last 3 days average kg/day, fall in yield % per month). */
    fun lactation(v: List<BigDecimal>): EqResult {
        val so = d(v, 0); val days = d(v, 1); val now = d(v, 2); val fall = d(v, 3)
        if (so < 0.0 || !AK.pos(v, 1) || now < 0.0 || fall < 0.0 || fall >= 100.0 || days > 305.0) return fail("Days milked 1 to 305; the others not below zero")
        var rest = 0.0; var y = now
        for (day in (days.toInt() + 1)..305) { rest += y; y *= (1.0 - fall / 100.0).pow(1.0 / 30.0) }
        return res("Projection: the present daily yield falls by the typed percent each month for the days that remain to 305. A good cow loses about 6 to 8 % a month after the peak", r("projected 305-day milk (kg)", so + rest), r("rest of the lactation (kg)", rest), r("average a day over 305 days", (so + rest) / 305.0))
    }

    /** AG150: conception rate and calving gap (v = services, conceptions, days from calving to conception, days dry or other delay). */
    fun conception(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0) || d(v, 1) < 0.0 || d(v, 1) > d(v, 0) || d(v, 2) < 0.0) return fail("Conceptions cannot exceed services")
        val out = arrayListOf(r("conception rate (%)", d(v, 1) / d(v, 0) * 100.0))
        if (d(v, 1) > 0.0) out += r("services per conception", d(v, 0) / d(v, 1))
        out += r("calving interval (days)", d(v, 2) + 283.0)
        return res("Calving interval = days open + pregnancy of about 283 days (cow; buffalo about 310). A calf a year needs about 80 to 85 days open. Good herds reach 40 % or more conception rate per service", *out.toTypedArray())
    }

    /** AG151: drinking water (v = kind 1 dairy cow, 2 beef or heifer, 3 sheep or goat, 4 pig, 5 horse, 6 buffalo, head count, body weight kg, milk kg/day, air temperature °C). */
    fun drinkWater(v: List<BigDecimal>): EqResult {
        val k = v[0].toInt()
        if (k !in 1..6 || !AK.pos(v, 1, 2) || d(v, 3) < 0.0) return fail("Kind 1 to 6, head and weight above zero")
        val perKg = when (k) { 1 -> 0.05; 2 -> 0.06; 3 -> 0.08; 4 -> 0.08; 5 -> 0.06; else -> 0.07 }
        var l = d(v, 2) * perKg + (if (k == 1 || k == 6) d(v, 3) * 1.0 else 0.0)
        val hot = if (d(v, 4) > 30.0) 1.0 + (d(v, 4) - 30.0) * 0.04 else 1.0
        l *= hot
        return res("Rough rule: a share of body weight plus 1 litre per kg of milk, up 4 % for each degree above 30 °C. Clean water must always be available", r("one animal (L/day)", l), r("all animals (L/day)", l * d(v, 1)), r("all animals (m³/month)", l * d(v, 1) * 30.0 / 1000.0))
    }

    /** AG153: herd replacement (v = cows, cull and death % a year, calving %, share of calves kept as replacements %). */
    fun herdGrowth(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0) || !AK.pct(v, 1, 2, 3)) return fail(AK.POS)
        val cows = d(v, 0)
        val need = cows * d(v, 1) / 100.0
        val calves = cows * d(v, 2) / 100.0 * 0.5
        val keep = calves * d(v, 3) / 100.0
        return res("Replacements needed = herd × cull rate. Half the calves are taken as heifers. A herd grows only when heifers kept exceed the replacements needed", r("replacement heifers needed a year", need), r("heifer calves born a year", calves), r("heifers kept", keep), r("herd after one year", cows + keep - need))
    }

    /** AG154: dressing and meat yield (v = live weight kg, carcass weight kg, boneless meat % of the carcass, price per kg of meat). */
    fun dressing(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1) || d(v, 1) > d(v, 0) || !AK.pct(v, 2) || d(v, 3) < 0.0) return fail("Carcass cannot be heavier than the live animal")
        val dp = d(v, 1) / d(v, 0) * 100.0; val meat = d(v, 1) * d(v, 2) / 100.0
        return res("Dressing % = carcass ÷ live weight. Cattle 50-58 %, goat 45-50 %, sheep 45-52 %, broiler 70-75 %, pig 72-78 %", r("dressing (%)", dp), r("boneless meat (kg)", meat), r("meat as % of the live weight", meat / d(v, 0) * 100.0), r("value of the meat", meat * d(v, 3)))
    }

    /** AG157: manure amount (v = kind 1 dairy cow, 2 beef, 3 buffalo, 4 sheep or goat, 5 pig, 6 layer hens, 7 broilers, head count, body weight kg, days). */
    fun manure(v: List<BigDecimal>): EqResult {
        val k = v[0].toInt()
        if (k !in 1..7 || !AK.pos(v, 1, 2, 3)) return fail("Kind 1 to 7; head, weight and days above zero")
        val pct = listOf(0.0, 8.5, 6.0, 8.0, 4.5, 5.0, 6.0, 7.0)[k]
        val kg = if (k >= 6) d(v, 1) * (if (k == 6) 0.12 else 0.10) * d(v, 3) else d(v, 1) * d(v, 2) * pct / 100.0 * d(v, 3)
        val n = kg * (listOf(0.0, 0.5, 0.5, 0.5, 0.8, 0.5, 1.5, 1.5)[k]) / 100.0 * 10.0
        return res("Fresh dung and urine as % of body weight a day (cattle 6-9 %, small ruminants 4-5 %, pig 5 %); poultry droppings about 0.1 kg per bird. Nitrogen is the fresh value; it is lost fast when left in the sun", r("fresh manure (kg)", kg), r("fresh manure (tonnes)", kg / 1000.0), r("nitrogen in it (kg)", n / 10.0), r("urea equivalent (kg)", n / 10.0 / 0.46))
    }

    /** AG166: livestock units (v = cattle, buffalo, sheep and goats, pigs, chickens, horses, camels). */
    fun livestockUnits(v: List<BigDecimal>): EqResult {
        if (!AK.nonNeg(v, 0, 1, 2, 3, 4, 5, 6)) return fail("Counts cannot be below zero")
        val tlu = d(v, 0) * 0.7 + d(v, 1) * 0.7 + d(v, 2) * 0.1 + d(v, 3) * 0.2 + d(v, 4) * 0.01 + d(v, 5) * 0.8 + d(v, 6) * 1.0
        return res("Tropical livestock units (FAO): cattle and buffalo 0.7, sheep and goat 0.1, pig 0.2, chicken 0.01, horse 0.8, camel 1.0 (250 kg animal). Used to compare herds and carrying capacity", r("tropical livestock units", tlu), r("forage dry matter needed (kg/day at 6.25 kg per unit)", tlu * 6.25))
    }

    /** AG171: rotational grazing (v = animals, average weight kg, forage on offer kg dry matter/ha, share taken %, paddocks, regrowth days, paddock area ha). */
    fun grazing(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4, 5, 6) || d(v, 3) > 100.0) return fail(AK.POS)
        val need = d(v, 0) * d(v, 1) * 0.025
        val avail = d(v, 2) * d(v, 3) / 100.0 * d(v, 6)
        val days = avail / need
        return res("Intake is taken as 2.5 % of body weight in dry matter. Days in a paddock = usable forage ÷ daily need. The paddocks must give each one its regrowth days before the herd returns", r("daily dry matter need of the herd (kg)", need), r("usable forage in a paddock (kg)", avail), r("days in each paddock", days), r("cycle length (days)", days * d(v, 4)), text("regrowth", if (days * (d(v, 4) - 1.0) >= d(v, 5)) "enough rest for the pasture" else "too short: add paddocks or cut the days"))
    }

    /** AG172: silage pit (v = length m, width m, height m, density kg fresh per m³, dry matter %, animals, dry matter fed per animal kg a day). */
    fun silage(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4, 5, 6) || d(v, 4) > 100.0) return fail(AK.POS)
        val vol = d(v, 0) * d(v, 1) * d(v, 2); val fresh = vol * d(v, 3) / 1000.0; val dm = fresh * d(v, 4) / 100.0
        return res("Fresh tonnes = volume × density. Packed grass or maize silage is about 600-750 kg/m³. Keep 10 % off for spoilage at the top and edges", r("volume (m³)", vol), r("fresh silage (t)", fresh), r("dry matter (t)", dm), r("days the silage lasts", dm * 1000.0 * 0.9 / (d(v, 5) * d(v, 6))), r("face to remove each day (m of length)", d(v, 5) * d(v, 6) / (d(v, 4) / 100.0) / d(v, 3) / (d(v, 1) * d(v, 2))))
    }

    /** AG173: feed price by dry matter and protein (v = price per kg as fed, dry matter %, crude protein % of dry matter). */
    fun feedPrice(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1) || d(v, 1) > 100.0 || d(v, 2) < 0.0 || d(v, 2) > 100.0) return fail(AK.POS)
        val dm = d(v, 0) / (d(v, 1) / 100.0)
        val out = arrayListOf(r("price per kg dry matter", dm))
        if (d(v, 2) > 0.0) out += r("price per kg crude protein", dm / (d(v, 2) / 100.0))
        return res("Compare feeds by dry matter (and protein), not by the as-fed weight; wet feeds look cheap but carry water", *out.toTypedArray())
    }

    /** AG174: Pearson square (v = protein % of feed A (low), protein % of feed B (high), wanted protein %). */
    fun pearson(v: List<BigDecimal>): EqResult {
        val a = d(v, 0); val b = d(v, 1); val t = d(v, 2)
        if (a < 0.0 || b <= a || t <= a || t >= b) return fail("Feed A below the wanted protein, wanted below feed B")
        val pa = b - t; val pb = t - a; val s = pa + pb
        return res("Pearson square: parts of A = B − wanted, parts of B = wanted − A. Protein only; check energy, minerals and fibre too", r("feed A (% of the mix)", pa / s * 100.0), r("feed B (% of the mix)", pb / s * 100.0), r("A in 100 kg (kg)", pa / s * 100.0), r("B in 100 kg (kg)", pb / s * 100.0))
    }

    /** AG175: azolla (v = pond area m², fresh yield kg per m² a day, dry matter %, protein % of dry matter, feed price per kg). */
    fun azolla(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2) || !AK.pct(v, 3) || d(v, 4) < 0.0) return fail(AK.POS)
        val f = d(v, 0) * d(v, 1); val dm = f * d(v, 2) / 100.0
        return res("Fresh azolla is mostly water (about 5 % dry matter) and holds 20 to 30 % protein in the dry matter. Harvest every 2 to 3 days; feed fresh as part of the ration, not the whole", r("fresh (kg/day)", f), r("dry matter (kg/day)", dm), r("protein (kg/day)", dm * d(v, 3) / 100.0), r("worth in feed a month", dm * 30.0 * d(v, 4)))
    }

    /** AG176: hydroponic fodder (v = seed kg a day, fodder kg per kg of seed, days of growing, seed price, other cost per day). */
    fun hydroFodder(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3) || d(v, 4) < 0.0) return fail(AK.POS)
        val f = d(v, 0) * d(v, 1)
        return res("Sprouts grow 6 to 8 times the seed weight fresh in 6 to 8 days, but the dry matter does not rise (it falls a little). Trays are needed for each growing day", r("fodder a day (kg fresh)", f), r("cost per kg of fodder", (d(v, 0) * d(v, 3) + d(v, 4)) / f), r("tray days in use (trays of 1 kg seed)", d(v, 0) * d(v, 2)))
    }

    /** AG46: egg rate (v = eggs, hens at the start, hens at the end, days, feed kg). */
    fun eggRate(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3) || d(v, 4) < 0.0) return fail(AK.POS)
        val hd = d(v, 0) / (((d(v, 1) + d(v, 2)) / 2.0) * d(v, 3)) * 100.0
        val out = arrayListOf(r("hen-day production (%)", hd), r("hen-housed production (%)", d(v, 0) / (d(v, 1) * d(v, 3)) * 100.0), r("eggs per hen a week", hd / 100.0 * 7.0))
        if (d(v, 4) > 0.0) out += r("feed per dozen eggs (kg)", d(v, 4) / (d(v, 0) / 12.0))
        return res("Hen-day uses the average hens alive; hen-housed uses the hens at the start. A good flock peaks at 90 to 95 % and keeps above 80 % for months", *out.toTypedArray())
    }

    /** AG47: poultry batch profit (v = chicks, chick price, deaths %, feed kg per chick placed, feed price per kg, final weight kg, sale price per kg live, other cost per bird). */
    fun batchProfit(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 4, 5, 6) || !AK.pct(v, 2) || d(v, 3) <= 0.0 || d(v, 7) < 0.0) return fail(AK.POS)
        val n = d(v, 0); val sold = n * (1.0 - d(v, 2) / 100.0)
        val cost = n * d(v, 1) + n * d(v, 3) * d(v, 4) + n * d(v, 7)
        val inc = sold * d(v, 5) * d(v, 6); val kg = sold * d(v, 5)
        return res("Cost = chicks + feed + other. Income = survivors × weight × price. FCR = feed ÷ live weight sold. Check medicine, litter, power and labour are in 'other'", r("birds sold", sold), r("cost", cost), r("income", inc), r("profit", inc - cost), r("profit per bird placed", (inc - cost) / n), r("FCR", n * d(v, 3) / kg), r("cost per kg live", cost / kg))
    }

    /** AG48: incubation dates (v = kind 1 chicken, 2 duck, 3 Muscovy, 4 goose, 5 quail, 6 turkey, 7 pigeon, set day, month, year). */
    fun incubation(v: List<BigDecimal>): EqResult {
        val k = v[0].toInt()
        val c = ModeFmt.date(v[1].toInt(), v[2].toInt(), v[3].toInt()) ?: return fail("Not a real date")
        if (k !in 1..7) return fail("Kind 1 to 7")
        val days = listOf(0, 21, 28, 35, 30, 18, 28, 18)[k]; val stop = listOf(0, 18, 25, 32, 27, 15, 25, 15)[k]
        return res("Typical incubation: chicken 21, duck 28, Muscovy 35, goose 30, quail 18, turkey 28, pigeon 18 days. Temperature about 37.5 °C and humidity 50-55 %, raised to 65-70 % at hatching. Stop turning 3 days before", text("candle (look for blood vessels) about", ModeFmt.dayText(c, 7)), text("stop turning on about", ModeFmt.dayText(c, stop)), text("hatch about", ModeFmt.dayText(c, days)))
    }

    /** AG49: light hours (v = hours of light wanted, hours of daylight today, lights on at what hour of the day). */
    fun lighting(v: List<BigDecimal>): EqResult {
        val want = d(v, 0); val day = d(v, 1); val on = d(v, 2)
        if (want <= 0.0 || want > 24.0 || day < 0.0 || day > 24.0 || on < 0.0 || on >= 24.0) return fail("Hours 0 to 24")
        val add = max(0.0, want - day)
        return res("Layers do best with 15 to 16 hours of steady light; never reduce the hours while they are laying. Add the extra before dawn or after dusk with a timer. About 5 lux (a 1-watt LED per 1.5 m² at bird height is plenty)", r("hours to add with lights", add), r("lights on at (hour)", on), r("lights off at (hour)", (on + add) % 24.0))
    }

    /** AG181: flock uniformity (v = average weight g, birds in range ±10 %, birds weighed). */
    fun uniformity(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 2) || d(v, 1) < 0.0 || d(v, 1) > d(v, 2)) return fail("Birds in range cannot exceed birds weighed")
        val u = d(v, 1) / d(v, 2) * 100.0
        return res("Weigh at least 100 birds. Uniformity = birds within ±10 % of the average ÷ birds weighed. 80 % or more is good in layer pullets", r("uniformity (%)", u), r("range (g)", d(v, 0) * 0.9) , r("upper end of the range (g)", d(v, 0) * 1.1), text("reading", if (u >= 80.0) "good" else if (u >= 70.0) "fair: grade the birds by size, give more feeder space" else "poor"))
    }

    /** AG182: European production efficiency factor (v = survival %, live weight kg, age days, feed conversion ratio). */
    fun epef(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3) || d(v, 0) > 100.0) return fail(AK.POS)
        val e = d(v, 0) * d(v, 1) * 100.0 / (d(v, 2) * d(v, 3))
        return res("EPEF = survival % × live weight kg × 100 ÷ (age in days × FCR). 300 to 350 is good; 400 or more is excellent", r("EPEF", e), text("reading", if (e >= 400.0) "excellent" else if (e >= 300.0) "good" else if (e >= 250.0) "fair" else "poor"))
    }

    /** AG183: fans and cooling pad (v = birds, air per bird m³/h, fan capacity m³/h, pad air speed m/s, pad height m). */
    fun fansPad(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4)) return fail(AK.POS)
        val q = d(v, 0) * d(v, 1)
        val pad = q / 3600.0 / d(v, 3)
        return res("Hot-weather air is about 5 m³/h per kg of live weight (2-3 m³/h per bird for layers, 8-10 for big broilers). Pad area = air flow ÷ pad speed (1.5 m/s is usual)", r("air flow (m³/h)", q), r("fans", Math.ceil(q / d(v, 2) - 1e-9)), r("cooling pad area (m²)", pad), r("pad length at this height (m)", pad / d(v, 4)))
    }

    /** AG184: egg size class (v = weight of one egg g). */
    fun eggGrade(v: List<BigDecimal>): EqResult {
        val w = d(v, 0)
        if (w < 20.0 || w > 120.0) return fail("Egg weight 20 to 120 g")
        val c = if (w >= 73.0) "XL (73 g or more)" else if (w >= 63.0) "L (63 to 73 g)" else if (w >= 53.0) "M (53 to 63 g)" else "S (under 53 g)"
        return res("EU size classes; other countries use their own. Weigh 100 eggs and use the average of the flock for the flock's grade", text("size class", c), r("eggs of this size in a 30-dozen case of 360 (kg)", w * 360.0 / 1000.0))
    }

    /** AG185: fertility and hatch (v = eggs set, infertile eggs seen at candling, chicks hatched). */
    fun hatch(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0) || d(v, 1) < 0.0 || d(v, 1) > d(v, 0) || d(v, 2) < 0.0 || d(v, 2) > d(v, 0) - d(v, 1)) return fail("Infertile eggs and chicks cannot exceed the eggs set")
        val fert = d(v, 0) - d(v, 1)
        return res("Fertility = fertile ÷ set. Hatchability of fertile eggs should be 85 % or more; hatch of all eggs set 75 % or more", r("fertility (%)", fert / d(v, 0) * 100.0), r("hatchability of fertile eggs (%)", if (fert > 0.0) d(v, 2) / fert * 100.0 else 0.0), r("hatch of eggs set (%)", d(v, 2) / d(v, 0) * 100.0))
    }

    /** AG190: litter and droppings (v = birds, kind 1 layer, 2 broiler, house floor m², litter depth cm, days). */
    fun litter(v: List<BigDecimal>): EqResult {
        val k = v[1].toInt()
        if (!AK.pos(v, 0, 2, 3, 4) || k !in 1..2) return fail("Kind 1 or 2 and sizes above zero")
        val drop = if (k == 1) 0.12 else 0.10
        return res("Fresh droppings about 120 g a layer and 100 g a broiler a day. Litter bulk about 100-150 kg/m³ of rice husk or sawdust. Dry litter (under 25 % water) keeps ammonia and foot sores down", r("fresh droppings (kg)", d(v, 0) * drop * d(v, 4)), r("litter needed for the floor (m³)", d(v, 2) * d(v, 3) / 100.0), r("litter (kg at 125 kg/m³)", d(v, 2) * d(v, 3) / 100.0 * 125.0), r("floor space per bird (m²)", d(v, 2) / d(v, 0)))
    }

    /** AG53: fish growth and feed conversion (v = start weight g, end weight g, days, feed kg, fish count, mortality %). */
    fun fishGrowth(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4) || !AK.pct(v, 5) || d(v, 1) <= d(v, 0)) return fail("End weight must be above start weight")
        val surv = d(v, 4) * (1.0 - d(v, 5) / 100.0)
        val gain = surv * (d(v, 1) - d(v, 0)) / 1000.0
        return res("SGR = 100 × (ln end − ln start) ÷ days. FCR = feed ÷ weight gained. Tilapia and carp FCR of 1.4 to 1.8 is good; pangas 1.5 to 1.8", r("specific growth rate (% a day)", 100.0 * (ln(d(v, 1)) - ln(d(v, 0))) / d(v, 2)), r("gain a day (g)", (d(v, 1) - d(v, 0)) / d(v, 2)), r("weight gained by the survivors (kg)", gain), r("FCR", d(v, 3) / gain), r("feed efficiency (%)", gain / d(v, 3) * 100.0))
    }

    /** AG55: oxygen need and aerators (v = fish biomass kg, feed kg a day, aerator efficiency kg O₂/kWh, aerator power kW each). */
    fun aerators(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 2, 3) || d(v, 1) < 0.0) return fail(AK.POS)
        val perHour = d(v, 0) * 0.3 / 1000.0 + d(v, 1) * 0.25 / 24.0
        val kw = perHour / d(v, 2)
        return res("Demand: about 0.3 g O₂ per kg of fish an hour for breathing plus 0.25 kg O₂ per kg of feed for the pond life. Paddlewheel aerators give 1.5 to 2.5 kg O₂/kWh. Run them at night and at dawn when oxygen is lowest", r("oxygen demand (kg O₂/h)", perHour), r("aeration power needed (kW)", kw), r("aerators", Math.ceil(kw / d(v, 3) - 1e-9)))
    }

    /** AG194: toxic ammonia (v = total ammonia nitrogen mg/L, pH, water temperature °C). */
    fun ammonia(v: List<BigDecimal>): EqResult {
        val tan = d(v, 0); val ph = d(v, 1); val t = d(v, 2)
        if (tan < 0.0 || ph < 5.0 || ph > 10.5 || t < 0.0 || t > 40.0) return fail("TAN not below zero, pH 5 to 10.5, temperature 0 to 40 °C")
        val pka = 0.09018 + 2729.92 / (t + 273.15)
        val f = 1.0 / (1.0 + 10.0.pow(pka - ph)); val u = tan * f
        return res("Unionised ammonia (NH₃) fraction by the Emerson formula. Fish stress above 0.05 mg/L and many die above 0.2-0.5 mg/L. It rises quickly as pH and heat rise; exchange water and stop feeding", r("NH₃ share (%)", f * 100.0), r("toxic NH₃ (mg/L)", u), text("reading", if (u < 0.02) "safe" else if (u < 0.05) "watch" else if (u < 0.2) "stress: exchange water, reduce feed" else "dangerous"))
    }

    /** AG195: alkalinity, hardness and pH reading (v = alkalinity mg/L as CaCO₃, hardness mg/L as CaCO₃, pH). */
    fun alkalinity(v: List<BigDecimal>): EqResult {
        if (!AK.nonNeg(v, 0, 1) || d(v, 2) < 4.0 || d(v, 2) > 11.0) return fail("Values not below zero; pH 4 to 11")
        return res("Fish ponds do best with alkalinity of 50 to 150 mg/L and hardness over 50. Low alkalinity lets pH swing day to night", r("alkalinity (meq/L)", d(v, 0) / 50.0), r("alkalinity (degrees dKH)", d(v, 0) / 17.86), text("alkalinity", if (d(v, 0) < 20.0) "very low: agricultural lime or sodium bicarbonate" else if (d(v, 0) < 50.0) "low" else if (d(v, 0) <= 150.0) "good" else "high"), text("hardness", if (d(v, 1) < 50.0) "soft" else if (d(v, 1) < 150.0) "moderate" else "hard"), text("pH", if (d(v, 2) < 6.5) "too acid" else if (d(v, 2) <= 9.0) "in the safe range (6.5 to 9)" else "too high"))
    }

    /** AG196: dissolved oxygen saturation (v = water temperature °C, height above sea m, measured oxygen mg/L). */
    fun oxygenSat(v: List<BigDecimal>): EqResult {
        val t = d(v, 0); val z = d(v, 1); val o = d(v, 2)
        if (t < 0.0 || t > 40.0 || z < -100.0 || z > 5000.0 || o < 0.0) return fail("Temperature 0 to 40 °C; oxygen not below zero")
        val sat = (14.652 - 0.41022 * t + 0.007991 * t * t - 0.000077774 * t * t * t) * exp(-z / 8300.0)
        return res("Saturation in fresh water at the height (a polynomial fit; salty water holds about 20 % less at 35 ppt). Fish need 5 mg/L or more; below 3 they gasp", r("saturation (mg/L)", sat), r("your reading as % of saturation", o / sat * 100.0), text("reading", if (o < 3.0) "dangerous: aerate now" else if (o < 5.0) "low" else "good"))
    }

    /** AG197: water exchange (v = pond volume m³, exchange % of the volume, pump flow m³/h). */
    fun exchange(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2) || d(v, 1) > 100.0) return fail(AK.POS)
        val vol = d(v, 0) * d(v, 1) / 100.0
        return res("Volume to change = pond volume × share. Hours = volume ÷ pump flow. Add new water at a similar temperature and salinity to avoid shock", r("water to change (m³)", vol), r("pumping time (hours)", vol / d(v, 2)))
    }

    /** AG198: biofilter size (v = feed kg a day, protein % of feed, nitrification rate g TAN per m² a day, media surface m² per m³). */
    fun biofilter(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3) || d(v, 1) > 100.0) return fail(AK.POS)
        val tan = d(v, 0) * 1000.0 * d(v, 1) / 100.0 * 0.092
        val area = tan / d(v, 2)
        return res("Fish excrete about 9.2 % of the protein fed as ammonia (TAN). Surface = TAN a day ÷ nitrification rate (0.3 to 0.6 g/m²/day for plastic media in warm water). Add 30 % margin", r("ammonia produced (g TAN/day)", tan), r("media surface (m²)", area * 1.3), r("media volume (m³)", area * 1.3 / d(v, 3)))
    }

    /** AG199: carbon for biofloc (v = feed kg a day, protein % of feed, wanted carbon : nitrogen ratio, carbon % of the carbon source). */
    fun carbonNitrogen(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3) || d(v, 1) > 100.0 || d(v, 3) > 100.0) return fail(AK.POS)
        val tan = d(v, 0) * 1000.0 * d(v, 1) / 100.0 * 0.092
        val c = tan * 6.0 * (d(v, 2) / 15.0) 
        return res("Avnimelech rule: about 6 g of carbon per g of ammonia nitrogen to turn it into bacteria (scaled to the wanted C:N, base 15). Molasses is about 40 % carbon, rice bran 40 %, sugar 42 %", r("ammonia from the feed (g TAN/day)", tan), r("carbon needed (g/day)", c), r("carbon source to add (kg/day)", c / (d(v, 3) / 100.0) / 1000.0))
    }

    /** AG200: cage culture (v = cage length m, width m, depth m, stocking kg per m³ at harvest, fish weight at harvest g, survival %). */
    fun cage(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4) || !AK.pct(v, 5) || d(v, 5) <= 0.0) return fail(AK.POS)
        val vol = d(v, 0) * d(v, 1) * d(v, 2); val bio = vol * d(v, 3)
        return res("Harvest biomass = cage volume × density. Tilapia cages carry 50-150 kg/m³, pangas 100-200 kg/m³ with good water flow; fingerlings needed allow for deaths", r("cage volume (m³)", vol), r("harvest biomass (kg)", bio), r("fish at harvest", bio * 1000.0 / d(v, 4)), r("fingerlings to stock", bio * 1000.0 / d(v, 4) / (d(v, 5) / 100.0)))
    }

    /** AG201: hatchery output (v = females, eggs per kg of female, female weight kg, fertilisation %, hatch %, survival of fry to sale %). */
    fun hatchery(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2) || !AK.pct(v, 3, 4, 5)) return fail(AK.POS)
        val eggs = d(v, 0) * d(v, 1) * d(v, 2); val fert = eggs * d(v, 3) / 100.0; val hat = fert * d(v, 4) / 100.0
        return res("Eggs = females × eggs per kg × weight. Carp lay 100 000 to 150 000 eggs per kg of body weight; use half or less of the maximum for a safe plan", r("eggs", eggs), r("fertilised eggs", fert), r("hatchlings", hat), r("fry sold", hat * d(v, 5) / 100.0))
    }

    /** AG202: fry transport (v = water L, fry count, average weight g, hours of travel, safe load kg per 100 L per hour of travel at this temperature). */
    fun fryTransport(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4)) return fail(AK.POS)
        val kg = d(v, 1) * d(v, 2) / 1000.0
        val load = kg / d(v, 0) * 100.0
        val safe = d(v, 4) / d(v, 3)
        return res("Load = fish weight ÷ water. Safe load falls as travel time and heat rise; use oxygen or air bubbling, and keep the water cool (cooler is calmer)", r("fish weight (kg)", kg), r("load (kg per 100 L)", load), r("safe load for this trip (kg per 100 L)", safe), text("reading", if (load <= safe) "within the safe load" else "too crowded: more water or fewer fish"))
    }

    /** AG203: aquaponics (v = fish feed g a day, feed rate for the plants g per m² a day, plants share leafy 1 or fruiting 2). */
    fun aquaponics(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1)) return fail(AK.POS)
        val k = v[2].toInt()
        if (k !in 1..2) return fail("Plants: 1 leafy, 2 fruiting")
        val area = d(v, 0) / d(v, 1)
        return res("Feed rate ratio method: 40-50 g/m²/day for leafy greens and 60-100 g for fruiting crops. Grow bed area = daily fish feed ÷ ratio. Keep the fish tank volume about 1/3 to 1/2 of the grow bed volume", r("grow bed area (m²)", area), r("fish feed for this bed", d(v, 1) * area), r("plants at 25 per m² (leafy)", area * (if (k == 1) 25.0 else 4.0)))
    }

    /** AG205: length-weight and condition (v = length cm, weight g, constant a, exponent b). */
    fun lengthWeight(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3)) return fail(AK.POS)
        val exp = d(v, 2) * d(v, 0).pow(d(v, 3))
        return res("W = a × L^b. For carp and tilapia a is about 0.01-0.02 and b about 3. Condition K = 100 × W ÷ L³; healthy fish are about 1.0 to 1.6, thin ones lower. Relative condition = weight ÷ expected", r("expected weight (g)", exp), r("relative condition", d(v, 1) / exp), r("Fulton K", 100.0 * d(v, 1) / d(v, 0).pow(3)))
    }

    /** AG206: pond digging (v = top length m, top width m, depth m, side slope (horizontal per 1 vertical), cost per m³, truck load m³). */
    fun pondDig(v: List<BigDecimal>): EqResult {
        val l = d(v, 0); val w = d(v, 1); val h = d(v, 2); val z = d(v, 3)
        if (!AK.pos(v, 0, 1, 2) || z < 0.0 || d(v, 4) < 0.0 || d(v, 5) <= 0.0 || l <= 2 * z * h || w <= 2 * z * h) return fail("Sizes above zero; the bottom must stay open")
        val vol = h / 6.0 * (l * w + 4.0 * (l - z * h) * (w - z * h) + (l - 2 * z * h) * (w - 2 * z * h))
        return res("Volume by the prismoidal rule. Loose soil swells about 25 % when dug, so trucks carry less than the bank volume", r("soil dug (m³, in place)", vol), r("loose soil (m³)", vol * 1.25), r("truck loads", Math.ceil(vol * 1.25 / d(v, 5) - 1e-9)), r("digging cost", vol * d(v, 4)))
    }

    /** AG210: tractor and implement match (v = implement width m, specific draft kN per m of width, speed km/h, tractive efficiency %, power-train efficiency %, field efficiency %). */
    fun tractorMatch(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4, 5) || !AK.pct(v, 3, 4, 5)) return fail(AK.POS)
        val draft = d(v, 0) * d(v, 1); val db = draft * d(v, 2) / 3.6
        val eng = db / (d(v, 3) / 100.0) / (d(v, 4) / 100.0)
        return res("Draft = width × specific draft (about 6-9 kN/m for a mouldboard plough, 3-5 for a cultivator, 1.5-3 for a disc harrow in medium soil). Drawbar kW = draft × speed ÷ 3.6. Engine power adds the losses; keep 20 % in reserve", r("draft (kN)", draft), r("drawbar power (kW)", db), r("engine power needed (kW)", eng), r("with 20 % reserve (kW)", eng * 1.2), r("with reserve (hp)", eng * 1.2 * 1.341), r("field capacity (ha/h)", d(v, 0) * d(v, 2) / 10.0 * d(v, 5) / 100.0))
    }

    /** AG211: wheel slip (v = distance without load m, distance with load m over the same turns). */
    fun wheelSlip(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1) || d(v, 1) > d(v, 0)) return fail("Distance with load cannot be more than without load")
        val s = (d(v, 0) - d(v, 1)) / d(v, 0) * 100.0
        return res("Mark the tyre, drive 10 turns without load and again with the implement down; slip = lost distance ÷ free distance. 8-15 % is best on tilled soil and 4-8 % on firm soil. More means add ballast or reduce the load", r("slip (%)", s), text("reading", if (s < 5.0) "low: could pull more" else if (s <= 15.0) "good" else "too high: ballast, lower tyre pressure or smaller implement"))
    }

    /** AG212: pulley, gear and ground speed (v = driver speed rpm, driver diameter mm, driven diameter mm, tyre rolling diameter m, gear ratio engine to wheel). */
    fun pulleySpeed(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4)) return fail(AK.POS)
        val n2 = d(v, 0) * d(v, 1) / d(v, 2)
        val ground = d(v, 0) / d(v, 4) * PI * d(v, 3) * 60.0 / 1000.0
        return res("Driven speed = driver speed × driver diameter ÷ driven diameter. Ground speed = engine rpm ÷ total ratio × tyre circumference. Belt slip takes 2 to 3 % off", r("driven speed (rpm)", n2), r("speed ratio", d(v, 1) / d(v, 2)), r("ground speed (km/h)", ground))
    }

    /** AG213: machine hourly cost (v = price, resale % at the end, life in hours, years of life, interest % a year, repair % of price over its life, fuel L/h, fuel price, operator wage per hour, hours used per year). */
    fun hourlyCost(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 2, 3, 9) || !AK.pct(v, 1) || d(v, 4) < 0.0 || d(v, 5) < 0.0 || d(v, 6) < 0.0 || d(v, 7) < 0.0 || d(v, 8) < 0.0) return fail(AK.POS)
        val dep = d(v, 0) * (1.0 - d(v, 1) / 100.0) / d(v, 2)
        val int = d(v, 0) * (1.0 + d(v, 1) / 100.0) / 2.0 * d(v, 4) / 100.0 / d(v, 9)
        val rep = d(v, 0) * d(v, 5) / 100.0 / d(v, 2)
        val fuel = d(v, 6) * d(v, 7)
        return res("Depreciation = (price − resale) ÷ life hours; interest on the average value; repairs spread over the life; fuel and operator. Lubricants and shed are extra. The more hours a year, the lower the hourly cost", r("depreciation per hour", dep), r("interest per hour", int), r("repairs per hour", rep), r("fuel per hour", fuel), r("operator per hour", d(v, 8)), r("total per hour", dep + int + rep + fuel + d(v, 8)))
    }

    /** AG214: service due (v = service interval hours, hours at the last service, hours now, hours worked a day). */
    fun serviceDue(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 3) || d(v, 1) < 0.0 || d(v, 2) < d(v, 1)) return fail("Hours now cannot be less than hours at the last service")
        val left = d(v, 0) - (d(v, 2) - d(v, 1))
        return res("Typical intervals: engine oil and filter 250 hours, hydraulic and gear oil 1000 hours, air filter when the indicator shows. Follow the manual; a late service costs more than an early one", r("hours to the next service", left), text("reading", if (left < 0.0) "OVERDUE: service now" else if (left <= 25.0) "due soon" else "not due"), r("days at this use", left / d(v, 3)))
    }

    /** AG215: rice transplanter trays (v = row gap cm, hill gap cm, seedlings per hill, seedlings per tray, area ha). */
    fun transplanter(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4)) return fail(AK.POS)
        val hills = 10000.0 / (d(v, 0) / 100.0 * d(v, 1) / 100.0)
        val seedlings = hills * d(v, 2)
        return res("Hills per hectare = 10 000 ÷ (row gap × hill gap). Mat nursery trays: about 15 to 20 000 seedlings of mat per tray vary with the sowing rate; type what your tray gives", r("hills per hectare", hills), r("seedlings per hectare", seedlings), r("trays per hectare", seedlings / d(v, 3)), r("trays for the area", Math.ceil(seedlings / d(v, 3) * d(v, 4) - 1e-9)))
    }

    /** AG216: solar water pump (v = water m³ a day, total head m, full-sun hours a day, system efficiency %). */
    fun solarPump(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3) || d(v, 3) > 100.0) return fail(AK.POS)
        val hyd = 9.81 * 1000.0 * d(v, 0) * d(v, 1) / 3600.0 / d(v, 2)
        val wp = hyd / (d(v, 3) / 100.0) / 0.75
        return res("Hydraulic power = ρ g Q H. Panel size = hydraulic power ÷ system efficiency (pump plus motor plus controller, 30 to 45 %) ÷ 0.75 for dust, heat and angle. Flow only comes in the sun hours; a tank stores it for the night", r("flow while the sun shines (m³/h)", d(v, 0) / d(v, 2)), r("hydraulic power (W)", hyd), r("panel size (Wp)", wp), r("panels of 400 Wp", Math.ceil(wp / 400.0 - 1e-9)))
    }

    /** AG217: biogas plant (v = cattle, dung kg per animal a day, gas m³ per kg of fresh dung, digester retention days, water to dung ratio, persons cooked for). */
    fun biogas(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4, 5)) return fail(AK.POS)
        val dung = d(v, 0) * d(v, 1); val gas = dung * d(v, 2)
        val slurry = dung * (1.0 + d(v, 4)) / 1000.0
        return res("Cow dung gives about 0.03 to 0.04 m³ gas per kg fresh; a cooking household uses about 0.3 m³ per person a day. Digester volume = slurry a day × retention days (30-45 in the tropics); add 20 % for the gas holder", r("dung a day (kg)", dung), r("gas a day (m³)", gas), r("digester volume (m³)", slurry * d(v, 3) * 1.2), r("persons that can cook", gas / 0.3), r("persons wanted need (m³ gas)", d(v, 5) * 0.3))
    }

    /** AG218: farm power and generator (v = motor kW, lights and other kW, power factor, running together %, largest motor starting multiple). */
    fun generatorSize(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 2, 3, 4) || d(v, 1) < 0.0 || d(v, 2) > 1.0 || d(v, 3) > 100.0) return fail("Power factor up to 1, share 1 to 100 %")
        val run = (d(v, 0) + d(v, 1)) * d(v, 3) / 100.0
        val kva = run / d(v, 2)
        return res("Running kVA = kW ÷ power factor. A motor starts with 3 to 7 times its running current, so size the set for the start of the biggest motor; use a soft starter to save generator size", r("running load (kW)", run), r("running load (kVA)", kva), r("generator for running load (kVA, +25 %)", kva * 1.25), r("generator for the start of the biggest motor (kVA)", (run + d(v, 0) * (d(v, 4) - 1.0) * 0.5) / d(v, 2)))
    }

    /** AG223: grain aeration (v = grain tonnes, airflow wanted m³/min per tonne, fan flow m³/min, bin height m). */
    fun aeration(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3)) return fail(AK.POS)
        val q = d(v, 0) * d(v, 1)
        return res("Cooling airflow is 0.1 to 0.2 m³/min per tonne (slow cooling), drying air 1 m³/min per tonne or more. Run fans when the outside air is cooler and drier than the grain", r("airflow needed (m³/min)", q), r("fans", Math.ceil(q / d(v, 2) - 1e-9)), r("time for a cooling front to cross the bin (hours)", 15.6 / d(v, 1)), r("grain depth (m): the fan must give pressure for this depth", d(v, 3)))
    }

    /** AG224: cooling load (v = product kg a day, entering °C, wanted °C, specific heat kJ/kg/K, hours to cool, respiration heat W per tonne, heat leaking in W). */
    fun coolingLoad(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 3, 4) || d(v, 1) <= d(v, 2) || d(v, 5) < 0.0 || d(v, 6) < 0.0) return fail("Entering temperature must be above the wanted one")
        val field = d(v, 0) * d(v, 3) * (d(v, 1) - d(v, 2)) / (d(v, 4) * 3600.0)
        val total = field * 1000.0 + d(v, 5) * d(v, 0) / 1000.0 + d(v, 6)
        return res("Product heat = mass × specific heat × temperature drop ÷ time. Add respiration and heat leaking through walls, doors and lights, then 10 % margin. 1 tonne of refrigeration = 3517 W", r("product heat (kW)", field), r("total load (kW)", total / 1000.0), r("with 10 % margin (kW)", total / 1000.0 * 1.1), r("tonnes of refrigeration", total * 1.1 / 3517.0))
    }

    /** AG225: grading and packing (v = total kg, grade A %, grade B %, reject %, pack weight kg, pack empty weight kg). */
    fun grading(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 4) || !AK.pct(v, 1, 2, 3) || d(v, 1) + d(v, 2) + d(v, 3) > 100.5 || d(v, 5) < 0.0) return fail("Grade shares must add to 100 % or less")
        val a = d(v, 0) * d(v, 1) / 100.0; val b = d(v, 0) * d(v, 2) / 100.0; val rej = d(v, 0) * d(v, 3) / 100.0
        return res("Packs = kg of the grade ÷ pack weight. The rest not in A, B or reject is ungraded", r("grade A (kg)", a), r("grade B (kg)", b), r("reject (kg)", rej), r("A packs", Math.ceil(a / d(v, 4) - 1e-9)), r("B packs", Math.ceil(b / d(v, 4) - 1e-9)), r("pack weight with the empty box (kg)", d(v, 4) + d(v, 5)))
    }

    /** AG226: oil or flour extraction (v = raw material kg, product kg, by-product kg). */
    fun milling(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1) || d(v, 2) < 0.0 || d(v, 1) + d(v, 2) > d(v, 0) * 1.001) return fail("Products cannot weigh more than the raw material")
        val loss = d(v, 0) - d(v, 1) - d(v, 2)
        return res("Extraction = product ÷ raw material. Mustard oil 30-38 %, sesame 38-45 %, rice bran oil 15-20 %; wheat to flour (atta) 75-85 %, to refined flour 70-75 %. Loss is water and dust", r("extraction (%)", d(v, 1) / d(v, 0) * 100.0), r("by-product (%)", d(v, 2) / d(v, 0) * 100.0), r("loss (%)", max(0.0, loss) / d(v, 0) * 100.0))
    }

    /** AG227: dairy product yield (v = milk kg, fat %, protein %, cheese moisture %, kind 1 ghee, 2 butter, 3 cheese). */
    fun dairyYield(v: List<BigDecimal>): EqResult {
        val k = v[4].toInt()
        if (!AK.pos(v, 0, 1) || d(v, 2) < 0.0 || d(v, 3) <= 0.0 || d(v, 3) >= 100.0 || k !in 1..3) return fail("Kind 1 to 3 and the values above zero")
        val fat = d(v, 0) * d(v, 1) / 100.0
        val ghee = fat * 0.95 / 0.995; val butter = fat * 0.92 / 0.82
        val cas = 0.78 * d(v, 2)
        val cheese = d(v, 0) * (0.93 * d(v, 1) + cas - 0.1) * 1.09 / (100.0 - d(v, 3))
        return res("Ghee ≈ fat × 0.95 recovery ÷ 0.995; butter ≈ fat × 0.92 ÷ 0.82; cheese by the Van Slyke formula (0.93 × fat + casein − 0.1) × 1.09 ÷ (100 − moisture). Real yield depends on the plant", r("ghee (kg)", ghee), r("butter (kg)", butter), r("cheese (kg)", cheese), r("milk for 1 kg of ${listOf("", "ghee", "butter", "cheese")[k]}", d(v, 0) / listOf(0.0, ghee, butter, cheese)[k]))
    }

    /** AG228: Brix, sugar and acid (v = fruit kg, fruit Brix, wanted Brix of the product, acid % of the juice). */
    fun brix(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 2) || d(v, 1) < 0.0 || d(v, 2) >= 100.0 || d(v, 2) <= d(v, 1) || d(v, 3) < 0.0) return fail("Wanted Brix must be above the fruit Brix and below 100")
        val sugar = d(v, 0) * (d(v, 2) - d(v, 1)) / (100.0 - d(v, 2))
        val out = arrayListOf(r("sugar to add (kg)", sugar), r("product in the end (kg, no boil-off)", d(v, 0) + sugar))
        if (d(v, 3) > 0.0) out += r("Brix : acid ratio", d(v, 1) / d(v, 3))
        return res("Sugar to add = fruit × (wanted − fruit Brix) ÷ (100 − wanted). A jam sets at about 65 Brix with pectin and pH near 3.0-3.4. Brix : acid above 15 tastes sweet", *out.toTypedArray())
    }

    /** AG229: dried product yield (v = fresh kg, moisture of the fresh %, moisture of the dried %). */
    fun driedYield(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0) || d(v, 1) < 0.0 || d(v, 1) >= 100.0 || d(v, 2) < 0.0 || d(v, 2) >= d(v, 1)) return fail("Dried moisture must be below the fresh moisture")
        val dry = d(v, 0) * (100.0 - d(v, 1)) / (100.0 - d(v, 2))
        return res("Dried = fresh × (100 − fresh moisture) ÷ (100 − dried moisture). Chilli dries to 10 %, fish to 15-18 %, mango to 15-20 %", r("dried product (kg)", dry), r("water removed (kg)", d(v, 0) - dry), r("fresh needed for 1 kg dried (kg)", d(v, 0) / dry))
    }
}
