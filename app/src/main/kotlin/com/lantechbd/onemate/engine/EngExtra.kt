package com.lantechbd.onemate.engine

import java.math.BigDecimal
import kotlin.math.ln
import kotlin.math.pow

/** Engineering management leftovers: plain weighted sums and exact formulas on numbers the user types. */
object EngExtra {
    private fun fail(n: String) = AK.fail(n)
    private fun r(l: String, d: Double) = AK.r(l, d)
    private fun d(v: List<BigDecimal>, i: Int) = AK.d(v, i)

    /** EM2: weighted decision matrix (v = 3 weights, then scores of options A, B and C on those 3 criteria). */
    fun decisionMatrix(v: List<BigDecimal>): EqResult {
        if (!AK.nonNeg(v, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)) return fail("Weights and scores cannot be negative")
        val wsum = d(v, 0) + d(v, 1) + d(v, 2)
        if (wsum <= 0.0) return fail("At least one weight must be above zero")
        val names = listOf("A", "B", "C")
        val sc = DoubleArray(3)
        for (o in 0..2) {
            var s = 0.0
            for (c in 0..2) s += d(v, c) * d(v, 3 + o * 3 + c)
            sc[o] = s / wsum
        }
        val rows = ArrayList<EqRow>()
        for (o in 0..2) rows.add(r("option ${names[o]} weighted score", sc[o]))
        var best = 0
        for (o in 1..2) if (sc[o] > sc[best]) best = o
        val tie = (0..2).count { Math.abs(sc[it] - sc[best]) < 1e-12 } > 1
        rows.add(AK.text("highest score", if (tie) "tie" else "option " + names[best]))
        return AK.res("Weighted score = Σ(weight × score) ÷ Σ weights, on one same scale (such as 1 to 10). It only orders your own marks; the choice stays yours", rows)
    }

    /** EM3: learning curve (v = first unit time or cost, learning rate %, unit number). */
    fun learningCurve(v: List<BigDecimal>): EqResult {
        val t1 = d(v, 0); val rate = d(v, 1); val n = d(v, 2)
        if (t1 <= 0.0 || rate <= 0.0 || rate > 100.0 || n < 1.0 || n > 100000.0 || n != Math.floor(n)) return fail("First unit above zero, rate 1 to 100, unit number a whole number from 1 to 100000")
        val b = ln(rate / 100.0) / ln(2.0)
        val nth = t1 * n.pow(b)
        var total = 0.0
        for (k in 1..n.toInt()) total += t1 * k.toDouble().pow(b)
        return AK.res("Wright's learning curve: unit n takes T₁ × nᵇ, with b = ln(rate) ÷ ln 2. An 80 % rate means each doubling of output cuts the unit time to 80 %. Total is the sum of every unit up to n", listOf(r("time or cost of unit n", nth), r("total up to unit n", total), r("average per unit", total / n), r("exponent b", b)))
    }

    /** EM4: team capacity (v = people, hours per day, working days, efficiency %, work to do in hours). */
    fun teamCapacity(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0, 1, 2, 3, 4) || d(v, 3) > 100.0) return fail("People, hours, days and work above zero; efficiency 1 to 100")
        val perDay = d(v, 0) * d(v, 1) * d(v, 3) / 100.0
        val cap = perDay * d(v, 2)
        val need = d(v, 4) / perDay
        return AK.res("Useful hours = people × hours per day × efficiency. Days needed = work ÷ useful hours per day. Leave room for leave and delays", listOf(r("useful hours per day", perDay), r("capacity in the period (h)", cap), r("days needed", need), r("work minus capacity (h)", d(v, 4) - cap)))
    }

    /** EL93: bill of materials total (v = boards, spare %, then quantity and price of six parts). */
    fun bomTotal(v: List<BigDecimal>): EqResult {
        if (!AK.pos(v, 0) || !AK.nonNeg(v, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13)) return fail("Boards above zero; other values cannot be negative")
        var one = 0.0
        val rows = ArrayList<EqRow>()
        for (i in 0..5) {
            val c = d(v, 2 + i * 2) * d(v, 3 + i * 2); one += c
            if (c > 0.0) rows.add(r("part ${i + 1} per board", c))
        }
        rows.add(r("one board", one))
        rows.add(r("all boards", one * d(v, 0)))
        rows.add(r("with spare", one * d(v, 0) * (1.0 + d(v, 1) / 100.0)))
        return AK.res("Quantity is per board. Spare % covers loss and rejects. A sum of what you type; check the prices with your supplier", rows)
    }
}
