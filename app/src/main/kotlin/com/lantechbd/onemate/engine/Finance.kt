package com.lantechbd.onemate.engine

import java.math.BigDecimal

/** Money calculations for the Finance tool: time value of money, loans, cash flows and depreciation. */
object Finance {
    private fun fail(note: String) = EqResult(emptyList(), note)
    private fun r(label: String, d: Double) = ToolFmt.row(label, ToolFmt.fromDouble(d, 10))

    /** Growth factor (1+i)^n and annuity factor of n payments at rate i (per period, as a fraction). */
    private fun growth(i: Double, n: Double) = Math.pow(1.0 + i, n)
    private fun annuity(i: Double, n: Double) = if (Math.abs(i) < 1e-12) n else (growth(i, n) - 1.0) / i

    /** PV·(1+i)^n + PMT·annuity + FV = 0 gives the five unknown kinds below. */
    private fun check(n: Double, rate: Double): String? {
        if (n <= 0.0) return "N must be above zero"
        if (rate <= -100.0) return "The rate must be above −100%"
        return null
    }

    /** Future value (v = N, I%, PV, PMT). */
    fun futureValue(v: List<BigDecimal>): EqResult {
        val n = v[0].toDouble(); val rate = v[1].toDouble(); val pv = v[2].toDouble(); val pmt = v[3].toDouble()
        check(n, rate)?.let { return fail(it) }
        val i = rate / 100.0
        return EqResult(listOf(r("FV", -(pv * growth(i, n) + pmt * annuity(i, n)))), "A negative answer is money you pay out")
    }

    /** Present value (v = N, I%, PMT, FV). */
    fun presentValue(v: List<BigDecimal>): EqResult {
        val n = v[0].toDouble(); val rate = v[1].toDouble(); val pmt = v[2].toDouble(); val fv = v[3].toDouble()
        check(n, rate)?.let { return fail(it) }
        val i = rate / 100.0
        return EqResult(listOf(r("PV", -(pmt * annuity(i, n) + fv) / growth(i, n))), null)
    }

    /** Payment (v = N, I%, PV, FV). */
    fun payment(v: List<BigDecimal>): EqResult {
        val n = v[0].toDouble(); val rate = v[1].toDouble(); val pv = v[2].toDouble(); val fv = v[3].toDouble()
        check(n, rate)?.let { return fail(it) }
        val i = rate / 100.0
        val pmt = -(pv * growth(i, n) + fv) / annuity(i, n)
        return EqResult(listOf(r("PMT", pmt), r("Total", pmt * n)), null)
    }

    /** Number of periods (v = I%, PV, PMT, FV). */
    fun periods(v: List<BigDecimal>): EqResult {
        val rate = v[0].toDouble(); val pv = v[1].toDouble(); val pmt = v[2].toDouble(); val fv = v[3].toDouble()
        if (rate <= -100.0) return fail("The rate must be above −100%")
        val i = rate / 100.0
        if (Math.abs(i) < 1e-12) {
            if (pmt == 0.0) return fail("PMT must not be zero")
            return EqResult(listOf(r("N", -(pv + fv) / pmt)), null)
        }
        val a = pmt / i - fv
        val b = pv + pmt / i
        if (b == 0.0 || a / b <= 0.0) return fail("No answer for these numbers")
        return EqResult(listOf(r("N", Math.log(a / b) / Math.log(1.0 + i))), null)
    }

    /** Interest rate per period in percent (v = N, PV, PMT, FV). */
    fun rate(v: List<BigDecimal>): EqResult {
        val n = v[0].toDouble(); val pv = v[1].toDouble(); val pmt = v[2].toDouble(); val fv = v[3].toDouble()
        if (n <= 0.0) return fail("N must be above zero")
        fun f(i: Double) = pv * growth(i, n) + pmt * annuity(i, n) + fv
        var lo = -0.99
        var hi = 10.0
        var flo = f(lo)
        if (flo * f(hi) > 0.0) {
            // Scan for a sign change before giving up
            var found = false
            var x = -0.99
            while (x < 10.0) {
                val y = x + 0.01
                if (f(x) * f(y) <= 0.0) { lo = x; hi = y; flo = f(x); found = true; break }
                x = y
            }
            if (!found) return fail("No rate fits these numbers")
        }
        repeat(200) {
            val mid = (lo + hi) / 2.0
            val fm = f(mid)
            if (fm * flo <= 0.0) hi = mid else { lo = mid; flo = fm }
        }
        return EqResult(listOf(r("I%", (lo + hi) / 2.0 * 100.0)), null)
    }

    /** Simple interest (v = principal, rate % per year, years). */
    fun simpleInterest(v: List<BigDecimal>): EqResult {
        val p = v[0].toDouble(); val rate = v[1].toDouble(); val y = v[2].toDouble()
        val interest = p * rate / 100.0 * y
        return EqResult(listOf(r("Interest", interest), r("Total", p + interest)), null)
    }

    /** Compound interest (v = principal, rate % per year, times per year, years). */
    fun compoundInterest(v: List<BigDecimal>): EqResult {
        val p = v[0].toDouble(); val rate = v[1].toDouble(); val m = v[2].toDouble(); val y = v[3].toDouble()
        if (m <= 0.0) return fail("Times per year must be above zero")
        val total = p * Math.pow(1.0 + rate / 100.0 / m, m * y)
        val effective = (Math.pow(1.0 + rate / 100.0 / m, m) - 1.0) * 100.0
        return EqResult(listOf(r("Total", total), r("Interest", total - p), r("Effective %", effective)), null)
    }

    /** Loan with equal payments (v = loan, rate % per year, years, payments per year, payment number k). */
    fun loan(v: List<BigDecimal>): EqResult {
        val loan = v[0].toDouble(); val rate = v[1].toDouble(); val years = v[2].toDouble(); val m = v[3].toDouble(); val k = v[4].toDouble()
        if (loan <= 0.0 || years <= 0.0 || m <= 0.0) return fail("Loan, years and payments per year must be above zero")
        val n = Math.round(years * m).toInt()
        if (n < 1) return fail("The loan is shorter than one payment")
        val i = rate / 100.0 / m
        val pmt = if (Math.abs(i) < 1e-12) loan / n else loan * i / (1.0 - Math.pow(1.0 + i, -n.toDouble()))
        val kk = k.toInt().coerceIn(0, n)
        var balance = loan
        var interestPaid = 0.0
        for (p in 1..kk) {
            val interest = balance * i
            interestPaid += interest
            balance -= pmt - interest
        }
        if (Math.abs(balance) < 1e-9 * loan) balance = 0.0
        val rows = arrayListOf(r("Payment", pmt), r("Total paid", pmt * n), r("Total interest", pmt * n - loan))
        if (kk > 0) {
            rows.add(r("Balance after $kk", balance))
            rows.add(r("Interest paid", interestPaid))
            rows.add(r("Principal paid", loan - balance))
        }
        return EqResult(rows, "Payments: $n")
    }

    /** Net present value (v = rate %, then cash flows C0 .. Cn; trailing blanks are zero). */
    fun npv(v: List<BigDecimal>): EqResult {
        val rate = v[0].toDouble() / 100.0
        if (rate <= -1.0) return fail("The rate must be above −100%")
        var sum = 0.0
        for (k in 1 until v.size) sum += v[k].toDouble() / Math.pow(1.0 + rate, (k - 1).toDouble())
        return EqResult(listOf(r("NPV", sum)), null)
    }

    /** Internal rate of return in percent (v = cash flows C0 .. Cn). */
    fun irr(v: List<BigDecimal>): EqResult {
        val cf = v.map { it.toDouble() }
        if (cf.none { it > 0.0 } || cf.none { it < 0.0 }) return fail("The cash flows need at least one in and one out")
        fun f(x: Double): Double { var s = 0.0; for (k in cf.indices) s += cf[k] / Math.pow(1.0 + x, k.toDouble()); return s }
        var lo = -0.99
        var hi = 1.0
        while (f(lo) * f(hi) > 0.0 && hi < 1e6) hi *= 2.0
        if (f(lo) * f(hi) > 0.0) return fail("No rate of return found")
        repeat(300) {
            val mid = (lo + hi) / 2.0
            if (f(mid) * f(lo) <= 0.0) hi = mid else lo = mid
        }
        return EqResult(listOf(r("IRR %", (lo + hi) / 2.0 * 100.0)), null)
    }

    /** Straight-line depreciation (v = cost, salvage, life in years, year number). */
    fun straightLine(v: List<BigDecimal>): EqResult {
        val cost = v[0].toDouble(); val salvage = v[1].toDouble(); val life = v[2].toDouble(); val year = v[3].toDouble()
        if (life <= 0.0) return fail("Life must be above zero")
        val d = (cost - salvage) / life
        val y = year.coerceIn(0.0, life)
        return EqResult(listOf(r("Per year", d), r("Book value", cost - d * y)), null)
    }

    /** Declining-balance depreciation (v = cost, salvage, life, year, factor; factor 2 is double declining). */
    fun declining(v: List<BigDecimal>): EqResult {
        val cost = v[0].toDouble(); val salvage = v[1].toDouble(); val life = v[2].toDouble(); val year = v[3].toInt(); val factor = v[4].toDouble().let { if (it <= 0.0) 2.0 else it }
        if (life <= 0.0 || year < 1 || year > life) return fail("Year must be from 1 to the life")
        var book = cost
        var dep = 0.0
        for (y in 1..year) {
            dep = Math.min(book * factor / life, Math.max(0.0, book - salvage))
            book -= dep
        }
        return EqResult(listOf(r("Depreciation", dep), r("Book value", book)), null)
    }

    /** Selling price from cost and margin or markup in percent (v = cost, percent). */
    fun margin(v: List<BigDecimal>): EqResult {
        val cost = v[0].toDouble(); val pct = v[1].toDouble()
        // v0.1.378 audit: a markup of 100 % or more is normal; only the margin must stay below 100 %
        if (pct >= 100.0) return EqResult(listOf(r("Price (markup)", cost * (1.0 + pct / 100.0))), "Margin must be below 100%; the markup price is shown")
        return EqResult(listOf(r("Price (margin)", cost / (1.0 - pct / 100.0)), r("Price (markup)", cost * (1.0 + pct / 100.0))), null)
    }
}
