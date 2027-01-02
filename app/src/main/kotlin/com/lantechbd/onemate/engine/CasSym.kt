package com.lantechbd.onemate.engine


/** Symbolic extras of the Algebra tool: letters as parameters, symbolic matrices, sums and products, ODEs, Fourier series, Z-transform. */
object CasSym {
    private fun wrap(s: String): String = if (s.contains(' ')) "($s)" else s

    /** The coefficient of every power of x; the other factors must be plain letters (parameters) or numbers. */
    private fun coefficients(cas: Cas, p: Poly): Map<Int, Poly> {
        val out = HashMap<Int, LinkedHashMap<Mono, Q>>()
        for ((m, c) in p.t) {
            val k = m.exp("x").intValue() ?: throw CalcException("x must have whole powers")
            if (k < 0) throw CalcException("x must have whole powers")
            val rest = m.f.filter { it.first != "x" }
            for ((key, _) in rest) {
                val atom = cas.atoms[key]
                if (atom == null || atom.kind != Atom.CONST || key.length != 1 || key[0] !in PARAMS) throw CalcException("Only letters a b c d … may be parameters here")
            }
            out.getOrPut(k) { LinkedHashMap() }[Mono(rest)] = c
        }
        return out.mapValues { Poly(it.value) }
    }

    /** Solves an equation in x whose coefficients are letters: degree one or two (the expression is set equal to 0). */
    fun solveParameters(text: String): List<String> {
        val cas = Cas()
        val co = coefficients(cas, cas.parse(text))
        val deg = co.keys.maxOrNull() ?: return listOf("0 = 0: every x works")
        val zero = Poly(emptyMap())
        fun c(k: Int) = co[k] ?: zero
        return when (deg) {
            0 -> listOf("No x in the equation")
            1 -> {
                val num = cas.print(cas.neg(c(0)))
                val den = cas.print(c(1))
                listOf(if (c(0).isZero()) "x = 0" else if (c(1).constant() != null) "x = " + cas.print(cas.div(cas.neg(c(0)), c(1))) else "x = " + wrap(num) + " / " + wrap(den))
            }
            2 -> {
                val a = c(2); val b = c(1); val k = c(0)
                val disc = cas.sub(cas.mul(b, b), cas.scale(cas.mul(a, k), Q.of(4)))
                val twoA = cas.print(cas.scale(a, Q.of(2)))
                listOf("D = b² − 4ac = " + cas.print(disc), "x = (" + cas.print(cas.neg(b)) + " ± √(" + cas.print(disc) + ")) / " + wrap(twoA))
            }
            else -> throw CalcException("Only degree 1 or 2 with letters")
        }
    }

    private fun minor(m: List<List<Poly>>, r: Int, c: Int): List<List<Poly>> =
        m.indices.filter { it != r }.map { i -> m[i].indices.filter { it != c }.map { j -> m[i][j] } }

    private fun det(cas: Cas, m: List<List<Poly>>): Poly {
        if (m.size == 1) return m[0][0]
        var sum = Poly(emptyMap())
        for (j in m.indices) {
            val term = cas.mul(m[0][j], det(cas, minor(m, 0, j)))
            sum = if (j % 2 == 0) cas.add(sum, term) else cas.sub(sum, term)
        }
        return sum
    }

    /** Determinant and inverse of a 2×2 or 3×3 matrix of letters and numbers, typed as "a,b;c,d". */
    fun matrix(text: String): List<String> {
        val cas = Cas()
        val rows = text.replace(" ", "").split(";").map { r -> r.split(",").map { cas.parse(it) } }
        val n = rows.size
        if (n !in 2..3 || rows.any { it.size != n }) throw CalcException("Use a 2×2 or 3×3 matrix like a,b;c,d")
        val d = det(cas, rows)
        val out = arrayListOf("det = " + cas.print(d))
        if (d.isZero()) { out.add("The matrix has no inverse"); return out }
        out.add("adj(X), then X⁻¹ = adj(X) / det:")
        for (i in 0 until n) {
            val line = (0 until n).map { j ->
                val cof = det(cas, minor(rows, j, i))
                cas.print(if ((i + j) % 2 == 0) cof else cas.neg(cof))
            }
            out.add("[ " + line.joinToString("   ") + " ]")
        }
        return out
    }

    private fun evalQ(c: List<Q>, k: Q): Q { var r = Q.ZERO; for (i in c.indices.reversed()) r = r * k + c[i]; return r }

    /** Solves the Vandermonde system for the polynomial through the points (0, v0), (1, v1), … */
    private fun interpolate(values: List<Q>): List<Q> {
        val n = values.size
        val a = Array(n) { r -> Array(n + 1) { c -> if (c < n) Q.of(r.toLong()).pow(c) else values[r] } }
        for (k in 0 until n) {
            var p = k
            while (a[p][k].isZero()) p++
            val t = a[k]; a[k] = a[p]; a[p] = t
            for (r in 0 until n) if (r != k) {
                val f = a[r][k] / a[k][k]
                if (!f.isZero()) for (c in k..n) a[r][c] = a[r][c] - f * a[k][c]
            }
        }
        return List(n) { a[it][n] / a[it][it] }
    }

    /** Σ or Π of f(x) for x from [from] to [to] ("n" gives a formula of n for a sum of a polynomial). */
    fun series(text: String, fromText: String, toText: String, product: Boolean): List<String> {
        val cas = Cas()
        val p = cas.parse(text)
        val from = fromText.trim().toIntOrNull() ?: throw CalcException("The start must be a whole number")
        val coefficients = cas.uni(p)
        val symbolic = toText.trim() == "n"
        if (symbolic) {
            if (product) throw CalcException("A product needs a number at the top")
            val c = coefficients ?: throw CalcException("A formula in n needs a polynomial")
            val values = ArrayList<Q>()
            var acc = Q.ZERO
            values.add(acc)
            for (m in 1..c.size + 1) { acc = acc + evalQ(c, Q.of(m.toLong())); values.add(acc) }
            val s = interpolate(values).toMutableList()
            // Take away the part before the start: Σ from 1 to n minus Σ from 1 to from−1
            var before = Q.ZERO
            for (m in 1 until from) before = before + evalQ(c, Q.of(m.toLong()))
            if (from > 1) s[0] = s[0] - before
            while (s.size > 1 && s.last().isZero()) s.removeAt(s.size - 1)
            val c2 = Cas()
            c2.varName = "n"
            val poly = c2.fromUni(s)
            val shown = c2.print(poly)
            val factored = c2.factor(poly).replace('x', 'n')
            return if (factored == shown) listOf("Σ = $shown") else listOf("Σ = $shown", "  = $factored")
        }
        val to = toText.trim().toIntOrNull() ?: throw CalcException("The end must be a whole number or n")
        if (to < from) throw CalcException("The end must not be below the start")
        if (to - from > 5000) throw CalcException("At most 5000 terms")
        if (coefficients != null) {
            var acc = if (product) Q.ONE else Q.ZERO
            for (k in from..to) { val v = evalQ(coefficients, Q.of(k.toLong())); acc = if (product) acc * v else acc + v }
            val exact = acc.toString()
            val dec = numberText(acc.toDouble())
            return if (exact == dec) listOf((if (product) "Π = " else "Σ = ") + exact) else listOf((if (product) "Π = " else "Σ = ") + exact, "≈ " + dec)
        }
        var acc = if (product) 1.0 else 0.0
        for (k in from..to) { val v = cas.eval(p, k.toDouble()); acc = if (product) acc * v else acc + v }
        return listOf((if (product) "Π ≈ " else "Σ ≈ ") + numberText(acc))
    }

    /** First order ODE y′ = p(x)·y + g(x), solved with an integrating factor; the typed text uses x and y. */
    fun ode(text: String): List<String> {
        val cas = Cas()
        val f = cas.parse(text)
        val pPart = LinkedHashMap<Mono, Q>()
        val gPart = LinkedHashMap<Mono, Q>()
        for ((m, c) in f.t) {
            val e = m.exp("y")
            val rest = Mono(m.f.filter { it.first != "y" })
            when {
                e.isZero() -> gPart[rest] = c
                e == Q.ONE -> pPart[rest] = c
                else -> throw CalcException("Only y′ = p(x)·y + g(x) is solved symbolically")
            }
        }
        val p = Poly(pPart); val g = Poly(gPart)
        if (p.isZero()) return listOf("y = " + cas.print(cas.integrate(g)) + " + C")
        val bigP = cas.integrate(p)
        val ep = "e^" + (cas.print(bigP).let { if (it.length == 1) it else "($it)" })
        if (g.isZero()) return listOf("y = C·$ep")
        val inner = cas.integrate(cas.mul(g, cas.fn("exp", cas.neg(bigP))))
        return listOf("y = $ep·(" + cas.print(inner) + " + C)")
    }

    /** A number times x inside an exponent: "x", "−x" or "2x". */
    private fun timesX(v: Double): String = when (val n = numberText(v)) { "1" -> "x"; "−1", "-1" -> "−x"; else -> n + "x" }

    /** Second order y″ + p·y′ + q·y = 0 with constant p and q. */
    fun ode2(p: Double, q: Double): List<String> {
        val d = p * p - 4 * q
        val head = "y″ " + (if (p < 0) "− " else "+ ") + numberText(Math.abs(p)) + "y′ " + (if (q < 0) "− " else "+ ") + numberText(Math.abs(q)) + "y = 0"
        return when {
            d > 1e-12 -> {
                val r1 = (-p + Math.sqrt(d)) / 2; val r2 = (-p - Math.sqrt(d)) / 2
                listOf(head, "roots " + numberText(r1) + ", " + numberText(r2), "y = C₁·e^(" + timesX(r1) + ") + C₂·e^(" + timesX(r2) + ")")
            }
            d < -1e-12 -> {
                val al = -p / 2; val be = Math.sqrt(-d) / 2
                val trig = "C₁·cos(" + numberText(be) + "x) + C₂·sin(" + numberText(be) + "x)"
                listOf(head, "roots " + numberText(al) + " ± " + numberText(be) + "i", if (Math.abs(al) < 1e-12) "y = $trig" else "y = e^(" + timesX(al) + ")·($trig)")
            }
            else -> { val r = -p / 2; listOf(head, "double root " + numberText(r), "y = (C₁ + C₂·x)·e^(" + timesX(r) + ")") }
        }
    }

    /** Fourier series of f on [−L, L]: a₀/2 and the first [terms] values of aₙ and bₙ. */
    fun fourier(f: (Double) -> Double, halfPeriod: Double, terms: Int): List<Pair<String, Double>> {
        if (halfPeriod <= 0.0) throw CalcException("L must be above zero")
        val out = ArrayList<Pair<String, Double>>()
        val a0 = GraphMath.area(f, -halfPeriod, halfPeriod) / halfPeriod
        out.add("a₀/2" to snap(a0 / 2, 1.0))
        for (k in 1..terms) {
            val w = k * Math.PI / halfPeriod
            out.add("a$k" to snap(GraphMath.area({ x -> f(x) * Math.cos(w * x) }, -halfPeriod, halfPeriod) / halfPeriod, 1.0))
            out.add("b$k" to snap(GraphMath.area({ x -> f(x) * Math.sin(w * x) }, -halfPeriod, halfPeriod) / halfPeriod, 1.0))
        }
        return out
    }

    private fun snap(v: Double, scale: Double) = if (Math.abs(v) < 1e-9 * scale) 0.0 else v

    /** Z-transform: a list "1,2,3" gives a polynomial in z⁻¹; a few formulas of n come from a table. */
    fun zTransform(text: String): List<String> {
        val t = text.replace(" ", "").replace('X', 'n').replace('x', 'n')
        if (t.contains(',')) {
            val values = t.split(",").map { it.toDoubleOrNull() ?: throw CalcException("Use numbers separated by commas") }
            val terms = values.mapIndexedNotNull { i, v -> if (v == 0.0) null else (if (i == 0) numberText(v) else (if (v == 1.0) "" else numberText(v)) + "z" + (if (i == 1) "⁻¹" else "⁻" + i.toString().map { "⁰¹²³⁴⁵⁶⁷⁸⁹"[it - '0'] }.joinToString(""))) }
            return listOf("X(z) = " + terms.joinToString(" + ").ifEmpty { "0" }, "(finite sequence, starting at n = 0)")
        }
        val exp = Regex("^([0-9.]+)\\^n$").find(t)
        val nexp = Regex("^n[×*]([0-9.]+)\\^n$").find(t)
        return when {
            t == "1" -> listOf("X(z) = z / (z − 1)", "valid for |z| > 1")
            t == "n" -> listOf("X(z) = z / (z − 1)²", "valid for |z| > 1")
            t == "n²" -> listOf("X(z) = z(z + 1) / (z − 1)³", "valid for |z| > 1")
            exp != null -> { val a = numberText(exp.groupValues[1].toDouble()); listOf("X(z) = z / (z − $a)", "valid for |z| > $a") }
            nexp != null -> { val a = numberText(nexp.groupValues[1].toDouble()); listOf("X(z) = $a·z / (z − $a)²", "valid for |z| > $a") }
            else -> throw CalcException("Known: 1, n, n², a^n, n×a^n, or a list like 1,2,3")
        }
    }
}
