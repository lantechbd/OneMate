package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.BigInteger

/** Number theory helpers for the Number tool. */
object NumberTheory {
    private fun fail(note: String) = EqResult(emptyList(), note)
    private fun big(x: BigDecimal): BigInteger? = try { x.toBigIntegerExact() } catch (e: ArithmeticException) { null }
    private fun rowI(label: String, x: BigInteger) = ToolFmt.row(label, BigDecimal(x))

    /** a^b mod n (v = a, b, n). */
    fun modPow(v: List<BigDecimal>): EqResult {
        val a = big(v[0]); val b = big(v[1]); val n = big(v[2])
        if (a == null || b == null || n == null) return fail("Use whole numbers")
        if (n.signum() <= 0) return fail("n must be above zero")
        if (b.signum() < 0) {
            if (a.gcd(n) != BigInteger.ONE) return fail("No inverse: a and n share a factor")
            return EqResult(listOf(rowI("a^b mod n", a.modInverse(n).modPow(b.negate(), n))), null)
        }
        return EqResult(listOf(rowI("a^b mod n", a.modPow(b, n))), null)
    }

    /** Inverse of a modulo n (v = a, n). */
    fun modInverse(v: List<BigDecimal>): EqResult {
        val a = big(v[0]); val n = big(v[1])
        if (a == null || n == null || n.signum() <= 0) return fail("Use whole numbers, n above zero")
        if (a.gcd(n) != BigInteger.ONE) return fail("No inverse: a and n share a factor")
        val inv = a.modInverse(n)
        return EqResult(listOf(rowI("a⁻¹ mod n", inv), ToolFmt.note("check", a.toString() + " × " + inv + " ≡ 1 (mod " + n + ")")), null)
    }

    /** Euler's totient and the prime factors of n (v = n). */
    fun totient(v: List<BigDecimal>): EqResult {
        val n0 = big(v[0])
        if (n0 == null || n0.signum() <= 0 || n0.bitLength() > 62) return fail("Use a whole number from 1 to 4.6×10¹⁸")
        var n = n0.toLong()
        var phi = n
        val parts = ArrayList<String>()
        var p = 2L
        val orig = n
        while (p * p <= n) {
            if (n % p == 0L) {
                var e = 0
                while (n % p == 0L) { n /= p; e++ }
                phi -= phi / p
                parts.add(if (e == 1) p.toString() else p.toString() + "^" + e)
            }
            p += if (p == 2L) 1 else 2
        }
        if (n > 1) { phi -= phi / n; parts.add(n.toString()) }
        return EqResult(listOf(ToolFmt.row("φ(n)", BigDecimal(phi)), ToolFmt.note("n =", if (orig == 1L) "1" else parts.joinToString(" × "))), null)
    }

    /** nPr, nCr and the row of Pascal's triangle for n (v = n, r). */
    fun arrangements(v: List<BigDecimal>): EqResult {
        val n = big(v[0]); val r = big(v[1])
        if (n == null || r == null || n.signum() < 0 || r.signum() < 0 || r > n || n.bitLength() > 12) return fail("Use whole numbers with 0 ≤ r ≤ n ≤ 4000")
        val ni = n.toInt(); val ri = r.toInt()
        var perm = BigInteger.ONE
        for (i in 0 until ri) perm = perm.multiply(BigInteger.valueOf((ni - i).toLong()))
        var fact = BigInteger.ONE
        for (i in 2..ri) fact = fact.multiply(BigInteger.valueOf(i.toLong()))
        val rows = arrayListOf(rowI("nPr", perm), rowI("nCr", perm.divide(fact)))
        if (ni <= 14) {
            var c = BigInteger.ONE
            val line = ArrayList<String>()
            for (k in 0..ni) { line.add(c.toString()); c = c.multiply(BigInteger.valueOf((ni - k).toLong())).divide(BigInteger.valueOf((k + 1).toLong())) }
            rows.add(ToolFmt.note("C(n,k)", line.joinToString("  ")))
        }
        return EqResult(rows, null)
    }

    /** Greatest common divisor and least common multiple of up to four whole numbers (0 skips a box). */
    fun gcdLcm(v: List<BigDecimal>): EqResult {
        var g = BigInteger.ZERO
        var l = BigInteger.ONE
        var count = 0
        for (x in v) {
            val b = big(x) ?: return fail("Use whole numbers")
            if (b.signum() == 0) continue
            g = g.gcd(b); l = l.multiply(b.abs()).divide(l.gcd(b.abs())); count++
        }
        if (count == 0) return fail("Give at least one number")
        return EqResult(listOf(rowI("GCD", g), rowI("LCM", l)), null)
    }
}

/** Statistics from summary numbers: ANOVA, two proportions, 2×2 table, sign test and slope interval. */
object Stats3 {
    private fun fail(note: String) = EqResult(emptyList(), note)
    private fun r(label: String, d: Double) = ToolFmt.row(label, ToolFmt.fromDouble(d, 10))
    private fun p(label: String, d: Double) = ToolFmt.row(label, ToolFmt.fromDouble(Math.max(0.0, Math.min(1.0, d)), 8))

    /** One-way ANOVA from three groups (v = mean1, s1, n1, mean2, s2, n2, mean3, s3, n3). */
    fun anova(v: List<BigDecimal>): EqResult {
        val m = DoubleArray(3) { v[it * 3].toDouble() }
        val s = DoubleArray(3) { v[it * 3 + 1].toDouble() }
        val n = DoubleArray(3) { v[it * 3 + 2].toDouble() }
        if (n.any { it < 2.0 } || s.any { it < 0.0 }) return fail("Each group needs n of at least 2")
        val total = n.sum()
        val grand = (0 until 3).sumOf { m[it] * n[it] } / total
        val ssb = (0 until 3).sumOf { n[it] * (m[it] - grand) * (m[it] - grand) }
        val ssw = (0 until 3).sumOf { (n[it] - 1) * s[it] * s[it] }
        if (ssw <= 0.0) return fail("The groups need some spread (s above zero)")
        val dfb = 2.0
        val dfw = total - 3.0
        val f = (ssb / dfb) / (ssw / dfw)
        return EqResult(listOf(r("SS between", ssb), r("SS within", ssw), r("df", dfb), r("df within", dfw), r("F", f), p("p", 1.0 - Stats2.fCdf(f, dfb, dfw))), null)
    }

    /** Two-proportion z test (v = x1, n1, x2, n2). */
    fun twoProportions(v: List<BigDecimal>): EqResult {
        val x1 = v[0].toDouble(); val n1 = v[1].toDouble(); val x2 = v[2].toDouble(); val n2 = v[3].toDouble()
        if (n1 <= 0 || n2 <= 0 || x1 < 0 || x2 < 0 || x1 > n1 || x2 > n2) return fail("Check x and n")
        val p1 = x1 / n1; val p2 = x2 / n2
        val pool = (x1 + x2) / (n1 + n2)
        val se = Math.sqrt(pool * (1 - pool) * (1 / n1 + 1 / n2))
        if (se == 0.0) return fail("No spread: all or none succeeded")
        val z = (p1 - p2) / se
        return EqResult(listOf(r("p̂₁", p1), r("p̂₂", p2), r("z", z), p("p (two-sided)", 2.0 * (1.0 - Distributions.standardCdf(Math.abs(z))))), null)
    }

    /** χ² test of independence of a 2×2 table (v = a, b, c, d). */
    fun contingency(v: List<BigDecimal>): EqResult {
        val a = v[0].toDouble(); val b = v[1].toDouble(); val c = v[2].toDouble(); val d = v[3].toDouble()
        val n = a + b + c + d
        val r1 = a + b; val r2 = c + d; val c1 = a + c; val c2 = b + d
        if (listOf(r1, r2, c1, c2).any { it <= 0.0 } || listOf(a, b, c, d).any { it < 0.0 }) return fail("Every row and column needs some counts")
        val chi = n * (a * d - b * c) * (a * d - b * c) / (r1 * r2 * c1 * c2)
        return EqResult(listOf(r("χ²", chi), r("df", 1.0), p("p", 1.0 - Stats2.chiCdf(chi, 1.0)), r("E (a)", r1 * c1 / n), r("E (b)", r1 * c2 / n), r("E (c)", r2 * c1 / n), r("E (d)", r2 * c2 / n)), null)
    }

    /** Chi-square test of independence for up to 4 x 4 counts (v = 16 cells row by row); all-zero rows and columns are left out. */
    fun table(v: List<BigDecimal>): EqResult {
        val full = Array(4) { rr -> DoubleArray(4) { cc -> v[rr * 4 + cc].toDouble() } }
        if (full.any { row -> row.any { it < 0.0 } }) return fail("Counts cannot be negative")
        val keepRows = (0 until 4).filter { rr -> full[rr].any { it > 0.0 } }
        val keepCols = (0 until 4).filter { cc -> (0 until 4).any { full[it][cc] > 0.0 } }
        val rows = keepRows.size; val cols = keepCols.size
        if (rows < 2 || cols < 2) return fail("Fill at least a 2×2 table")
        val cell = Array(rows) { rr -> DoubleArray(cols) { cc -> full[keepRows[rr]][keepCols[cc]] } }
        val rowSum = DoubleArray(rows) { cell[it].sum() }
        val colSum = DoubleArray(cols) { c -> (0 until rows).sumOf { cell[it][c] } }
        val n = rowSum.sum()
        if (rowSum.any { it <= 0.0 } || colSum.any { it <= 0.0 }) return fail("Every row and column needs some counts")
        var chi = 0.0
        for (rr in 0 until rows) for (cc in 0 until cols) {
            val e = rowSum[rr] * colSum[cc] / n
            chi += (cell[rr][cc] - e) * (cell[rr][cc] - e) / e
        }
        val df = ((rows - 1) * (cols - 1)).toDouble()
        val cramer = Math.sqrt(chi / (n * Math.min(rows - 1, cols - 1)))
        return EqResult(listOf(r("χ²", chi), r("df", df), p("p", 1.0 - Stats2.chiCdf(chi, df)), r("Cramér V", cramer), r("n", n)), null)
    }

    /** Two-sided sign test: k positive signs among n (v = k, n). */
    fun signTest(v: List<BigDecimal>): EqResult {
        val k = v[0].toDouble(); val n = v[1].toDouble()
        if (n < 1 || k < 0 || k > n || n > 1000 || k != Math.floor(k) || n != Math.floor(n)) return fail("Use whole numbers, 0 ≤ k ≤ n ≤ 1000")
        var lo = 0.0
        val kk = Math.min(k, n - k).toInt()
        for (i in 0..kk) lo += Math.exp(logChoose(n.toInt(), i) - n * Math.log(2.0))
        return EqResult(listOf(r("n", n), r("k", k), p("p (two-sided)", Math.min(1.0, 2 * lo))), null)
    }

    /**
     * Mann-Whitney U test (normal approximation, ties handled) of two samples of up to six values each.
     * v = n1, n2, then six values of sample 1 and six of sample 2 (only the first n1 and n2 are used).
     */
    fun mannWhitney(v: List<BigDecimal>): EqResult {
        val n1 = v[0].toInt(); val n2 = v[1].toInt()
        if (n1 !in 3..6 || n2 !in 3..6) return fail("Each sample needs 3 to 6 values")
        val a = (0 until n1).map { v[2 + it].toDouble() }
        val b = (0 until n2).map { v[8 + it].toDouble() }
        val all = (a.map { it to 0 } + b.map { it to 1 }).sortedBy { it.first }
        val ranks = DoubleArray(all.size)
        var i = 0
        var tieSum = 0.0
        while (i < all.size) {
            var j = i
            while (j + 1 < all.size && all[j + 1].first == all[i].first) j++
            val rank = (i + j) / 2.0 + 1.0
            for (k in i..j) ranks[k] = rank
            val t = (j - i + 1).toDouble()
            tieSum += t * t * t - t
            i = j + 1
        }
        val r1 = all.indices.filter { all[it].second == 0 }.sumOf { ranks[it] }
        val u1 = r1 - n1 * (n1 + 1) / 2.0
        val u2 = n1 * n2 - u1
        val nTot = (n1 + n2).toDouble()
        val mean = n1 * n2 / 2.0
        val variance = n1 * n2 / 12.0 * ((nTot + 1) - tieSum / (nTot * (nTot - 1)))
        if (variance <= 0.0) return fail("All the values are equal")
        val z = (Math.min(u1, u2) - mean) / Math.sqrt(variance)
        return EqResult(listOf(r("U₁", u1), r("U₂", u2), r("z", z), p("p (two-sided, approx.)", 2.0 * (1.0 - Distributions.standardCdf(Math.abs(z))))), null)
    }

    private fun logChoose(n: Int, k: Int): Double { var s = 0.0; for (i in 1..k) s += Math.log((n - k + i).toDouble() / i); return s }

    /** Confidence interval for a regression slope (v = slope, standard error, n, confidence %). */
    fun slopeInterval(v: List<BigDecimal>): EqResult {
        val b = v[0].toDouble(); val se = v[1].toDouble(); val n = v[2].toDouble(); val level = v[3].toDouble()
        if (se <= 0.0 || n < 3.0 || level <= 0.0 || level >= 100.0) return fail("SE above zero, n at least 3, confidence 0–100")
        val crit = Stats2.tInverse(1.0 - (1.0 - level / 100.0) / 2.0, n - 2.0)
        return EqResult(listOf(r("t crit", crit), r("lower", b - crit * se), r("upper", b + crit * se)), null)
    }
}

/** Formulas of electrical, mechanical and civil work. */
object Engineering {
    private fun fail(note: String) = EqResult(emptyList(), note)
    private fun r(label: String, d: Double) = ToolFmt.row(label, ToolFmt.fromDouble(d, 10))

    fun ohm(v: List<BigDecimal>): EqResult {
        val volt = v[0].toDouble(); val amp = v[1].toDouble()
        if (amp == 0.0) return fail("Current cannot be zero")
        return EqResult(listOf(r("R (Ω)", volt / amp), r("P (W)", volt * amp)), null)
    }

    fun acPower(v: List<BigDecimal>): EqResult {
        val volt = v[0].toDouble(); val amp = v[1].toDouble(); val pf = v[2].toDouble()
        if (pf < 0.0 || pf > 1.0) return fail("Power factor must be from 0 to 1")
        val s = volt * amp
        return EqResult(listOf(r("S (VA)", s), r("P (W)", s * pf), r("Q (var)", s * Math.sqrt(1 - pf * pf)), r("angle°", Math.toDegrees(Math.acos(pf)))), null)
    }

    /** Series and parallel totals of up to four resistors (0 skips a box). */
    fun resistors(v: List<BigDecimal>): EqResult {
        val list = v.map { it.toDouble() }.filter { it != 0.0 }
        if (list.isEmpty()) return fail("Give at least one resistor")
        if (list.any { it < 0.0 }) return fail("Resistors must be above zero")
        return EqResult(listOf(r("Series (Ω)", list.sum()), r("Parallel (Ω)", 1.0 / list.sumOf { 1.0 / it })), null)
    }

    fun rcCircuit(v: List<BigDecimal>): EqResult {
        val res = v[0].toDouble(); val cap = v[1].toDouble() * 1e-6
        if (res <= 0.0 || cap <= 0.0) return fail("R and C must be above zero")
        val tau = res * cap
        return EqResult(listOf(r("τ = RC (s)", tau), r("cut-off f (Hz)", 1.0 / (2 * Math.PI * tau)), r("charge 63% (s)", tau), r("charge 99% (s)", 4.605 * tau)), null)
    }

    /** Reactances at a frequency (v = f Hz, L mH, C µF). */
    fun reactance(v: List<BigDecimal>): EqResult {
        val f = v[0].toDouble(); val l = v[1].toDouble() * 1e-3; val c = v[2].toDouble() * 1e-6
        if (f <= 0.0 || l <= 0.0 || c <= 0.0) return fail("All values must be above zero")
        val xl = 2 * Math.PI * f * l; val xc = 1.0 / (2 * Math.PI * f * c)
        return EqResult(listOf(r("XL (Ω)", xl), r("XC (Ω)", xc), r("X net (Ω)", xl - xc), r("resonance f₀ (Hz)", 1.0 / (2 * Math.PI * Math.sqrt(l * c)))), null)
    }

    /** Colour bands of a resistor value in ohms. */
    fun colorCode(v: List<BigDecimal>): EqResult {
        val ohms = v[0].toDouble()
        if (ohms < 1.0 || ohms > 9.9e10) return fail("Use a value from 1 Ω to 99 GΩ")
        val names = listOf("Black", "Brown", "Red", "Orange", "Yellow", "Green", "Blue", "Violet", "Grey", "White")
        var mult = 0
        var x = ohms
        while (x >= 99.5) { x /= 10.0; mult++ }
        if (x < 10.0 && mult > 0) { x *= 10.0; mult-- }
        val digits = Math.round(x).toInt()
        val d1 = digits / 10; val d2 = digits % 10
        return EqResult(listOf(ToolFmt.note("bands", names[d1] + " · " + names[d2] + " · " + names[mult.coerceIn(0, 9)] + " · Gold (5%)"), ToolFmt.note("value", (d1 * 10 + d2).toString() + " × 10^" + mult + " Ω")), null)
    }

    /** Simply supported beam with a load in the middle (v = L m, P N, E GPa, I cm⁴). */
    fun beam(v: List<BigDecimal>): EqResult {
        val l = v[0].toDouble(); val p = v[1].toDouble(); val e = v[2].toDouble() * 1e9; val i = v[3].toDouble() * 1e-8
        if (l <= 0.0 || e <= 0.0 || i <= 0.0) return fail("L, E and I must be above zero")
        return EqResult(listOf(r("max moment (N·m)", p * l / 4), r("reaction (N)", p / 2), r("deflection (mm)", p * l * l * l / (48 * e * i) * 1000)), null)
    }

    /** Power from torque and speed, and the other way (v = rpm, torque N·m). */
    fun shaftPower(v: List<BigDecimal>): EqResult {
        val rpm = v[0].toDouble(); val tq = v[1].toDouble()
        val w = 2 * Math.PI * rpm / 60.0
        return EqResult(listOf(r("ω (rad/s)", w), r("P (W)", tq * w), r("P (hp)", tq * w / 745.69987158227)), null)
    }

    /** Gear pair (v = driver teeth, driven teeth, driver rpm, driver torque N·m). */
    fun gears(v: List<BigDecimal>): EqResult {
        val a = v[0].toDouble(); val b = v[1].toDouble(); val rpm = v[2].toDouble(); val tq = v[3].toDouble()
        if (a <= 0.0 || b <= 0.0) return fail("Teeth must be above zero")
        return EqResult(listOf(r("ratio", b / a), r("output rpm", rpm * a / b), r("output torque (N·m)", tq * b / a)), null)
    }

    /** Stress, strain and stretch of a bar (v = F N, A mm², L mm, E GPa). */
    fun stress(v: List<BigDecimal>): EqResult {
        val f = v[0].toDouble(); val a = v[1].toDouble(); val l = v[2].toDouble(); val e = v[3].toDouble()
        if (a <= 0.0 || e <= 0.0) return fail("A and E must be above zero")
        val sigma = f / a
        return EqResult(listOf(r("stress (MPa)", sigma), r("strain", sigma / (e * 1000)), r("stretch (mm)", sigma / (e * 1000) * l)), null)
    }

    /** Concrete and its mix of cement : sand : stone (v = L m, W m, H m, cement, sand, stone parts). */
    fun concrete(v: List<BigDecimal>): EqResult {
        val vol = v[0].toDouble() * v[1].toDouble() * v[2].toDouble()
        val a = v[3].toDouble(); val b = v[4].toDouble(); val c = v[5].toDouble()
        if (vol <= 0.0 || a <= 0.0 || b < 0.0 || c < 0.0) return fail("Sizes and parts must be above zero")
        val dry = vol * 1.54
        val sum = a + b + c
        val cement = dry * a / sum
        return EqResult(listOf(r("volume (m³)", vol), r("dry volume (m³)", dry), r("cement (m³)", cement), r("cement (bags 50 kg)", cement * 1440 / 50), r("sand (m³)", dry * b / sum), r("stone (m³)", dry * c / sum)), null)
    }

    /** Weight of a steel bar (v = diameter mm, length m, count). */
    fun rebar(v: List<BigDecimal>): EqResult {
        val d = v[0].toDouble(); val len = v[1].toDouble(); val n = v[2].toDouble()
        if (d <= 0.0 || len <= 0.0 || n <= 0.0) return fail("All values must be above zero")
        val perM = d * d / 162.0
        return EqResult(listOf(r("kg per metre", perM), r("total (kg)", perM * len * n)), null)
    }

    /** Slope of a road or roof (v = rise, run). */
    fun slope(v: List<BigDecimal>): EqResult {
        val rise = v[0].toDouble(); val run = v[1].toDouble()
        if (run == 0.0) return fail("Run cannot be zero")
        return EqResult(listOf(r("grade (%)", rise / run * 100), r("angle (°)", Math.toDegrees(Math.atan(rise / run))), r("length", Math.hypot(rise, run)), r("1 in", run / rise)), null)
    }

    /** Open channel flow by Manning (v = n, hydraulic radius m, slope m/m, area m²). */
    fun manning(v: List<BigDecimal>): EqResult {
        val n = v[0].toDouble(); val rad = v[1].toDouble(); val s = v[2].toDouble(); val area = v[3].toDouble()
        if (n <= 0.0 || rad <= 0.0 || s <= 0.0 || area <= 0.0) return fail("All values must be above zero")
        val vel = Math.pow(rad, 2.0 / 3.0) * Math.sqrt(s) / n
        return EqResult(listOf(r("velocity (m/s)", vel), r("flow (m³/s)", vel * area)), null)
    }

    /** Three-phase power (v = line voltage V, line current A, power factor). */
    fun threePhase(v: List<BigDecimal>): EqResult {
        val volt = v[0].toDouble(); val amp = v[1].toDouble(); val pf = v[2].toDouble()
        if (pf < 0.0 || pf > 1.0) return fail("Power factor must be from 0 to 1")
        val s = Math.sqrt(3.0) * volt * amp
        return EqResult(listOf(r("S (VA)", s), r("P (W)", s * pf), r("Q (var)", s * Math.sqrt(1 - pf * pf)), r("phase V", volt / Math.sqrt(3.0))), null)
    }

    /** Ideal gas P·V = n·R·T: the amount n and the density-like mass from P, V and T (v = P kPa, V L, T °C). */
    fun idealGas(v: List<BigDecimal>): EqResult {
        val p = v[0].toDouble() * 1000.0; val vol = v[1].toDouble() / 1000.0; val temp = v[2].toDouble() + 273.15
        if (temp <= 0.0) return fail("Temperature must be above absolute zero")
        return EqResult(listOf(r("n (mol)", p * vol / (8.314462618 * temp)), r("T (K)", temp)), null)
    }

    /** Heat needed to change the temperature (v = mass kg, specific heat J/(kg·K), from °C, to °C). */
    fun heat(v: List<BigDecimal>): EqResult {
        val m = v[0].toDouble(); val c = v[1].toDouble(); val dt = v[3].toDouble() - v[2].toDouble()
        val q = m * c * dt
        return EqResult(listOf(r("Q (J)", q), r("Q (kJ)", q / 1000.0), r("Q (kWh)", q / 3.6e6)), null)
    }

    /** Euler buckling load of a column (v = E GPa, I cm⁴, L m, K end factor: 1 = pinned, 0.5 = fixed, 2 = free). */
    fun buckling(v: List<BigDecimal>): EqResult {
        val e = v[0].toDouble() * 1e9; val i = v[1].toDouble() * 1e-8; val l = v[2].toDouble(); val k = v[3].toDouble()
        if (e <= 0.0 || i <= 0.0 || l <= 0.0 || k <= 0.0) return fail("All values must be above zero")
        val pcr = Math.PI * Math.PI * e * i / ((k * l) * (k * l))
        return EqResult(listOf(r("P critical (N)", pcr), r("P critical (kN)", pcr / 1000.0)), null)
    }

    /** Voltage divider (v = Vin, R1, R2). */
    fun divider(v: List<BigDecimal>): EqResult {
        val vin = v[0].toDouble(); val r1 = v[1].toDouble(); val r2 = v[2].toDouble()
        if (r1 + r2 <= 0.0 || r1 < 0.0 || r2 < 0.0) return fail("Resistors must be above zero")
        val i = vin / (r1 + r2)
        return EqResult(listOf(r("Vout", vin * r2 / (r1 + r2)), r("I (A)", i), r("P total (W)", vin * i)), null)
    }

    /** Series resistor of a LED (v = supply V, LED V, LED mA). */
    fun led(v: List<BigDecimal>): EqResult {
        val supply = v[0].toDouble(); val led = v[1].toDouble(); val ma = v[2].toDouble()
        if (supply <= led || ma <= 0.0) return fail("The supply must be above the LED voltage")
        val res = (supply - led) / (ma / 1000.0)
        return EqResult(listOf(r("R (Ω)", res), r("P (W)", (supply - led) * ma / 1000.0)), null)
    }

    /** Ideal transformer (v = primary V, primary turns, secondary turns, secondary load A). */
    fun transformer(v: List<BigDecimal>): EqResult {
        val vp = v[0].toDouble(); val np = v[1].toDouble(); val ns = v[2].toDouble(); val isec = v[3].toDouble()
        if (np <= 0.0 || ns <= 0.0) return fail("Turns must be above zero")
        val vs = vp * ns / np
        return EqResult(listOf(r("Vs", vs), r("ratio", np / ns), r("Ip (A)", isec * ns / np), r("P (W)", vs * isec)), null)
    }

    /** Battery run time (v = capacity mAh, load mA, efficiency %). */
    fun battery(v: List<BigDecimal>): EqResult {
        val cap = v[0].toDouble(); val load = v[1].toDouble(); val eff = v[2].toDouble()
        if (cap <= 0.0 || load <= 0.0 || eff <= 0.0 || eff > 100.0) return fail("Check the values")
        val hours = cap * eff / 100.0 / load
        return EqResult(listOf(r("hours", hours), r("days", hours / 24.0)), null)
    }
}

