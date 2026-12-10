package com.lantechbd.onemate.engine

import java.math.BigDecimal
import kotlin.math.pow

/**
 * Agriculture, the safe leftovers: plain ratios and exact textbook formulas on numbers the user types. No dose, no
 * medicine, no species table: every species figure is typed in by the user, so nothing here can be wrong for a species.
 */
object AgriAdv4 {
    private fun fail(n: String) = AK.fail(n)
    private fun r(l: String, d: Double) = AK.r(l, d)
    private fun text(l: String, v: String) = AK.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = AK.d(v, i)
    private fun res(note: String, vararg rows: EqRow) = AK.res(note, rows.toList())

    /** AG160: fleece and wool (v = greasy kg, clean kg, animals, price per clean kg, shearing cost per head). */
    fun fleece(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2) || !AK.nonNeg(v, 3, 4)) return fail(AK.POS)
        if (d(v, 1) > d(v, 0)) return fail("Clean weight cannot be more than greasy weight")
        val clean = d(v, 1); val n = d(v, 2)
        return res("Clean yield % = clean weight ÷ greasy weight × 100. Weigh a sample before and after scouring", r("clean yield (%)", clean / d(v, 0) * 100.0), r("greasy per head (kg)", d(v, 0) / n), r("clean per head (kg)", clean / n), r("value of the clean wool", clean * d(v, 3)), r("net after shearing cost", clean * d(v, 3) - n * d(v, 4)))
    }

    /** AG161, 163, 165: growth of any animal (v = start kg, end kg, days, feed given kg, feed price per kg). */
    fun growth(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3) || d(v, 4) < 0.0) return fail(AK.POS)
        val gain = d(v, 1) - d(v, 0)
        if (gain <= 0.0) return fail("End weight must be more than start weight")
        val adg = gain / d(v, 2)
        return res("Average daily gain = gain ÷ days. Feed conversion ratio (FCR) = feed ÷ gain. Type the figures of your own animal; no species value is assumed", r("total gain (kg)", gain), r("daily gain (kg/day)", adg), r("feed conversion ratio", d(v, 3) / gain), r("feed per kg gain (kg)", d(v, 3) / gain), r("feed cost per kg gain", d(v, 3) / gain * d(v, 4)), r("feed per day (kg)", d(v, 3) / d(v, 2)))
    }

    /** AG162: weight of a horse or donkey from a tape (v = chest girth cm, body length cm). */
    fun tapeWeight(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1)) return fail(AK.POS)
        val gi = d(v, 0) / 2.54; val li = d(v, 1) / 2.54
        val lb = gi * gi * li / 330.0
        val kg = lb * 0.45359237
        return res("Estimate only: weight (lb) = girth² × length ÷ 330, in inches (the Carroll and Huntington tape formula). A weighbridge is exact; use this for a rough figure and never for a dose", r("estimated weight (kg)", kg), r("estimated weight (lb)", lb))
    }

    /** AG164: rabbit output (v = does, litters per doe a year, kits weaned per litter, price per kit, feed cost per doe a year). */
    fun rabbit(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2) || !AK.nonNeg(v, 3, 4)) return fail(AK.POS)
        val kits = d(v, 0) * d(v, 1) * d(v, 2)
        val rev = kits * d(v, 3); val cost = d(v, 0) * d(v, 4)
        return res("Kits a year = does × litters × weaned per litter. Cost here is feed only; add housing, labour and care", r("kits weaned a year", kits), r("per doe a year", kits / d(v, 0)), r("income", rev), r("feed cost", cost), r("income less feed", rev - cost))
    }

    /** AG187-189: egg flock performance (v = birds, days, eggs laid, feed kg, eggs set, eggs hatched). */
    fun flock(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1) || !AK.nonNeg(v, 2, 3, 4, 5)) return fail(AK.POS)
        val eggs = d(v, 2)
        val rows = ArrayList<EqRow>()
        rows.add(r("hen-day laying (%)", eggs / (d(v, 0) * d(v, 1)) * 100.0))
        rows.add(r("eggs per bird", eggs / d(v, 0)))
        if (eggs > 0.0) rows.add(r("feed per egg (g)", d(v, 3) * 1000.0 / eggs))
        if (eggs > 0.0) rows.add(r("feed per dozen eggs (kg)", d(v, 3) / eggs * 12.0))
        if (d(v, 4) > 0.0) {
            if (d(v, 5) > d(v, 4)) return fail("Hatched cannot be more than eggs set")
            rows.add(r("hatch of eggs set (%)", d(v, 5) / d(v, 4) * 100.0))
        }
        return AK.res("Hen-day % = eggs ÷ (birds × days) × 100. Works for hens, ducks, quail, turkey and pigeon: use the birds present each day", rows)
    }

    /** AG276-284: batch income of any small specialty farm (v = units, yield per unit, price per yield unit, cost per unit). */
    fun batchIncome(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1) || !AK.nonNeg(v, 2, 3)) return fail(AK.POS)
        val y = d(v, 0) * d(v, 1); val rev = y * d(v, 2); val cost = d(v, 0) * d(v, 3)
        val rows = ArrayList<EqRow>()
        rows.add(r("total yield", y)); rows.add(r("income", rev)); rows.add(r("cost", cost)); rows.add(r("profit", rev - cost))
        rows.add(r("break-even price per yield unit", cost / y))
        if (d(v, 2) > 0.0) rows.add(r("break-even yield per unit", d(v, 3) / d(v, 2)))
        return AK.res("Units can be trays, beds, ponds, vines, trees or boxes. Type your own yield, price and cost; nothing is assumed for the species", rows)
    }

    /** AG33: income and expense summary (v = 5 incomes, 6 expenses). */
    fun incomeExpense(v: List<BigDecimal>): EqResult {
        if (!AK.nonNeg(v, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10)) return fail("Amounts cannot be negative")
        var inc = 0.0; var exp = 0.0
        for (i in 0..4) inc += d(v, i)
        for (i in 5..10) exp += d(v, i)
        val rows = ArrayList<EqRow>()
        rows.add(r("total income", inc)); rows.add(r("total expense", exp)); rows.add(r("balance", inc - exp))
        if (inc > 0.0) rows.add(r("expense share of income (%)", exp / inc * 100.0))
        return AK.res("Type each income and expense as one amount, leave 0 where unused. A sum of what you type; the app keeps no book", rows)
    }

    /** AG233: stock balance (v = opening, received, used, wasted, days covered, price per unit). */
    fun stock(v: List<BigDecimal>): EqResult {
        if (!AK.nonNeg(v, 0, 1, 2, 3, 5) || !AK.pos(v, 4)) return fail(AK.POS)
        val close = d(v, 0) + d(v, 1) - d(v, 2) - d(v, 3)
        if (close < 0.0) return fail("Used and wasted are more than opening plus received")
        val rows = ArrayList<EqRow>()
        rows.add(r("closing stock", close)); rows.add(r("value of closing stock", close * d(v, 5)))
        rows.add(r("used per day", d(v, 2) / d(v, 4)))
        if (d(v, 2) > 0.0) rows.add(r("days the stock will last", close / (d(v, 2) / d(v, 4))))
        if (d(v, 0) + d(v, 1) > 0.0) rows.add(r("waste share (%)", d(v, 3) / (d(v, 0) + d(v, 1)) * 100.0))
        return AK.res("Closing = opening + received − used − wasted. Count the stock by hand now and then and compare", rows)
    }

    /** AG240: dues of five customers (v = billed 1-5, paid 1-5). */
    fun dues(v: List<BigDecimal>): EqResult {
        if (!AK.nonNeg(v, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9)) return fail("Amounts cannot be negative")
        val rows = ArrayList<EqRow>()
        var billed = 0.0; var paid = 0.0
        for (i in 0..4) {
            billed += d(v, i); paid += d(v, i + 5)
            if (d(v, i) > 0.0 || d(v, i + 5) > 0.0) rows.add(r("customer ${i + 1} due", d(v, i) - d(v, i + 5)))
        }
        rows.add(r("total billed", billed)); rows.add(r("total received", paid)); rows.add(r("total due", billed - paid))
        if (billed > 0.0) rows.add(r("collected (%)", paid / billed * 100.0))
        return AK.res("A negative due means the customer paid more than billed. A sum of what you type; the app keeps no book", rows)
    }

    /** AX21: two fields or batches side by side (v = area A, yield A, cost A, area B, yield B, cost B, price per kg). */
    fun compareTwo(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 3) || !AK.nonNeg(v, 1, 2, 4, 5, 6)) return fail(AK.POS)
        val pa = d(v, 1) * d(v, 6) - d(v, 2) / d(v, 0); val pb = d(v, 4) * d(v, 6) - d(v, 5) / d(v, 3)
        return res("Yield and cost are per hectare, or per any one same unit for both. Profit per unit = yield × price − cost per unit", r("A yield", d(v, 1)), r("B yield", d(v, 4)), r("A cost per unit", d(v, 2) / d(v, 0)), r("B cost per unit", d(v, 5) / d(v, 3)), r("A profit per unit", pa), r("B profit per unit", pb), r("B minus A profit per unit", pb - pa))
    }

    /** AX24: loan instalment and capacity (v = loan, yearly rate %, months, monthly income, monthly expense). */
    fun instalment(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 2) || !AK.nonNeg(v, 1, 3, 4)) return fail(AK.POS)
        val p = d(v, 0); val n = d(v, 2); val rr = d(v, 1) / 1200.0
        val f = (1.0 + rr).pow(n)
        val emi = if (rr == 0.0) p / n else p * rr * f / (f - 1.0)
        val surplus = d(v, 3) - d(v, 4)
        val maxLoan = if (surplus <= 0.0) 0.0 else if (rr == 0.0) surplus * n else surplus * (f - 1.0) / (rr * f)
        return res("Reducing-balance instalment = P × r × (1+r)ⁿ ÷ ((1+r)ⁿ − 1), r = yearly rate ÷ 1200. Your bank's own schedule decides; fees are not counted", r("monthly instalment", emi), r("total paid", emi * n), r("total interest", emi * n - p), r("monthly surplus", surplus), text("instalment within surplus", if (emi <= surplus) "yes" else "no"), r("largest loan the surplus can repay", maxLoan))
    }

    /** AX28: blending salty and fresh water (v = salty volume, salty ppt, fresh volume, fresh ppt, wanted ppt). */
    fun blend(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0) || !AK.nonNeg(v, 1, 2, 3, 4)) return fail(AK.POS)
        val mixV = d(v, 0) + d(v, 2)
        val mixC = (d(v, 0) * d(v, 1) + d(v, 2) * d(v, 3)) / mixV
        val rows = ArrayList<EqRow>()
        rows.add(r("mixed volume", mixV)); rows.add(r("mixed salinity", mixC))
        if (d(v, 3) < d(v, 4) && d(v, 4) < d(v, 1)) rows.add(r("fresh water to add to reach the wanted salinity", d(v, 0) * (d(v, 1) - d(v, 4)) / (d(v, 4) - d(v, 3))))
        return AK.res("Mixed salinity = (V₁C₁ + V₂C₂) ÷ (V₁ + V₂), any one unit for all (ppt, g/L or dS/m). Measure the real mix with a meter", rows)
    }

    /** AX29: organic against chemical growing (v = yield O, price O, cost O, yield C, price C, cost C; per ha). */
    fun organicVsChemical(v: List<BigDecimal>): EqResult {
        if (!AK.nonNeg(v, 0, 1, 2, 3, 4, 5)) return fail("Values cannot be negative")
        val po = d(v, 0) * d(v, 1) - d(v, 2); val pc = d(v, 3) * d(v, 4) - d(v, 5)
        val rows = ArrayList<EqRow>()
        rows.add(r("organic profit per ha", po)); rows.add(r("chemical profit per ha", pc)); rows.add(r("organic minus chemical", po - pc))
        if (d(v, 0) > 0.0) rows.add(r("organic price that matches chemical profit", (pc + d(v, 2)) / d(v, 0)))
        return AK.res("Profit per ha = yield × price − cost. Type your own yields and prices; count certificate and labour costs too", rows)
    }

    /** AX30: this year's price against last year's (v = price now, price last year, quantity). */
    fun priceCompare(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 1) || !AK.nonNeg(v, 0, 2)) return fail(AK.POS)
        return res("Change % = (now − last year) ÷ last year × 100", r("change (%)", (d(v, 0) - d(v, 1)) / d(v, 1) * 100.0), r("change per unit", d(v, 0) - d(v, 1)), r("cost now for the quantity", d(v, 0) * d(v, 2)), r("cost at last year's price", d(v, 1) * d(v, 2)), r("extra cost", (d(v, 0) - d(v, 1)) * d(v, 2)))
    }

    /** AX32: own local unit (v = quantity in the local unit, kg in one local unit, price per local unit). */
    fun localUnit(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1) || d(v, 2) < 0.0) return fail(AK.POS)
        val kg = d(v, 0) * d(v, 1)
        return res("Type once how many kg (or any base unit) one local unit holds, such as a maund or a pot. The app does not assume it: it differs from place to place", r("in kg", kg), r("in tonnes", kg / 1000.0), r("in quintal (100 kg)", kg / 100.0), r("price per kg", d(v, 2) / d(v, 1)), r("total price", d(v, 0) * d(v, 2)))
    }

    /** AX27: flood or drought loss (v = area ha, expected yield kg/ha, price per kg, damage %, replanting cost per ha, saved by early harvest kg). */
    fun lossFlood(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1) || !AK.nonNeg(v, 2, 4, 5) || !AK.pct(v, 3)) return fail(AK.PCT)
        val lostKg = d(v, 0) * d(v, 1) * d(v, 3) / 100.0
        val lostVal = lostKg * d(v, 2)
        return res("Loss = area × expected yield × damage % × price. Take the damage % from a field count, not a guess", r("lost yield (kg)", lostKg), r("value lost", lostVal), r("replanting cost", d(v, 0) * d(v, 4)), r("value of crop saved early", d(v, 5) * d(v, 2)), r("net loss after saved crop", lostVal - d(v, 5) * d(v, 2)))
    }

    /** AX4: shopping list total (v = quantity and price for six items). */
    fun shopping(v: List<BigDecimal>): EqResult {
        if (!AK.nonNeg(v, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)) return fail("Values cannot be negative")
        val rows = ArrayList<EqRow>()
        var total = 0.0
        for (i in 0..5) {
            val c = d(v, i * 2) * d(v, i * 2 + 1); total += c
            if (c > 0.0) rows.add(r("item ${i + 1} cost", c))
        }
        rows.add(r("total", total))
        return AK.res("Each item: quantity, then its price per unit. A sum of what you type", rows)
    }
}
