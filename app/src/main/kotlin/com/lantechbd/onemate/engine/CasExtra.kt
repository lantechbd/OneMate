package com.lantechbd.onemate.engine

/** Extra symbolic and numeric helpers of the Algebra tool: definite integrals, partial fractions, systems, steps. */
object CasExtra {
    /** Splits a text at the top-level "÷" that is last (outside brackets); null when there is none. */
    private fun splitDivide(text: String): Pair<String, String>? {
        var depth = 0
        var at = -1
        for (i in text.indices) {
            when (text[i]) { '(' -> depth++; ')' -> depth--; '÷', '/' -> if (depth == 0) at = i }
        }
        if (at < 0) return null
        return text.substring(0, at) to text.substring(at + 1)
    }

    private fun strip(s: String): String {
        var t = s.trim()
        while (t.startsWith("(") && t.endsWith(")")) {
            var depth = 0
            var whole = true
            for (i in t.indices) {
                if (t[i] == '(') depth++ else if (t[i] == ')') depth--
                if (depth == 0 && i < t.length - 1) { whole = false; break }
            }
            if (!whole) break
            t = t.substring(1, t.length - 1).trim()
        }
        return t
    }

    private fun evalPoly(c: List<Q>, x: Double): Double { var r = 0.0; for (k in c.indices.reversed()) r = r * x + c[k].toDouble(); return r }

    private fun signed(v: Double, first: Boolean = false): String {
        // v0.1.454: a top of 1 is written too: "1/(x + 2)", not "/(x + 2)"
        val body = numberText(Math.abs(v))
        return if (first) (if (v < 0) "−" else "") + body else (if (v < 0) " − " else " + ") + body
    }

    /** Partial fractions of N(x)÷D(x) for a denominator with simple real roots. */
    fun partialFractions(text: String): List<String> {
        val parts = splitDivide(text.replace(" ", "")) ?: throw CalcException("Type it as (top)÷(bottom)")
        val cas = Cas()
        val n = cas.uni(cas.parse(strip(parts.first))) ?: throw CalcException("Top must be a polynomial in x")
        val d = cas.uni(cas.parse(strip(parts.second))) ?: throw CalcException("Bottom must be a polynomial in x")
        if (d.isEmpty() || d.size < 2) throw CalcException("The bottom needs x in it")
        val (quot, rem) = cas.divmod(n, d)
        val deg = d.size - 1
        val dd = DoubleArray(d.size) { d[it].toDouble() }
        val (real, cx) = Polynomial.roots(dd.toList())
        if (cx.isNotEmpty() || real.size != deg) throw CalcException("Only a bottom with simple real roots is supported")
        val roots = real.sortedDescending()
        for (i in 1 until roots.size) if (Math.abs(roots[i] - roots[i - 1]) < 1e-7) throw CalcException("Only a bottom with simple real roots is supported")
        val dDer = List(d.size - 1) { d[it + 1] * Q.of((it + 1).toLong()) }
        val lead = d.last().toDouble()
        val sb = ArrayList<String>()
        val head = if (quot.isEmpty() || quot.all { it.isZero() }) "" else cas.print(cas.fromUni(quot))
        val terms = ArrayList<String>()
        for (r in roots.sortedBy { it }) {
            val a = evalPoly(rem, r) / evalPoly(dDer, r)
            if (Math.abs(a) < 1e-12) continue
            val rr = nearQ(r, 1000, 1e-9)
            val rootText = rr?.toString() ?: numberText(r)
            val factor = if (Math.abs(r) < 1e-12) "x" else if (r > 0) "(x − " + rootText + ")" else "(x + " + rootText.replace("−", "") + ")"
            terms.add(signed(a, terms.isEmpty() && head.isEmpty()) + "/" + factor)
        }
        if (lead == 0.0) throw CalcException("Math error")
        sb.add((head + terms.joinToString("")).ifEmpty { "0" })
        return sb
    }

    /** Definite integral from a to b: the exact antiderivative value when found, plus the numeric value. */
    fun definite(text: String, a: Double, b: Double): List<String> {
        val cas = Cas()
        val p = cas.parse(text)
        val numeric = GraphMath.area({ x -> cas.eval(p, x) }, a, b)
        val rows = ArrayList<String>()
        try {
            val anti = cas.integrate(p)
            val exact = cas.eval(anti, b) - cas.eval(anti, a)
            rows.add("F(x) = " + cas.print(anti))
            rows.add("= " + numberText(exact))
        } catch (e: CalcException) {
            rows.add("≈ " + numberText(numeric))
        }
        return rows
    }

    /** Length of the curve y = f(x) from a to b. */
    fun arcLength(f: (Double) -> Double, a: Double, b: Double): Double =
        GraphMath.area({ x -> val s = GraphMath.slope(f, x); Math.sqrt(1.0 + s * s) }, a, b)

    /** Newton's method for two equations f(x, y) = 0 and g(x, y) = 0 from a grid of starting points. */
    fun system(f: (Double, Double) -> Double, g: (Double, Double) -> Double, range: Double = 10.0): List<Pair<Double, Double>> {
        val found = ArrayList<Pair<Double, Double>>()
        val steps = 12
        for (i in 0..steps) for (j in 0..steps) {
            var x = -range + 2 * range * i / steps
            var y = -range + 2 * range * j / steps
            var ok = false
            for (it in 0 until 60) {
                val fv: Double; val gv: Double
                try { fv = f(x, y); gv = g(x, y) } catch (e: Exception) { break }
                if (fv.isNaN() || gv.isNaN()) break
                val h = 1e-6
                val fx = (f(x + h, y) - f(x - h, y)) / (2 * h); val fy = (f(x, y + h) - f(x, y - h)) / (2 * h)
                val gx = (g(x + h, y) - g(x - h, y)) / (2 * h); val gy = (g(x, y + h) - g(x, y - h)) / (2 * h)
                val det = fx * gy - fy * gx
                if (Math.abs(det) < 1e-14) break
                val dx = (fv * gy - fy * gv) / det
                val dy = (fx * gv - fv * gx) / det
                x -= dx; y -= dy
                if (Math.abs(dx) + Math.abs(dy) < 1e-12) { ok = Math.abs(f(x, y)) < 1e-7 && Math.abs(g(x, y)) < 1e-7; break }
            }
            if (ok && found.none { Math.abs(it.first - x) < 1e-6 && Math.abs(it.second - y) < 1e-6 }) found.add(x to y)
        }
        return found.sortedWith(compareBy({ it.first }, { it.second }))
    }

    /** Solves three equations in three unknowns by Newton's method from many starting points. */
    fun system3(fs: List<(Double, Double, Double) -> Double>, range: Double = 8.0): List<Triple<Double, Double, Double>> {
        val found = ArrayList<Triple<Double, Double, Double>>()
        val steps = 6
        for (i in 0..steps) for (j in 0..steps) for (k in 0..steps) {
            val v = doubleArrayOf(-range + 2 * range * i / steps, -range + 2 * range * j / steps, -range + 2 * range * k / steps)
            var ok = false
            try {
                for (iter in 0 until 60) {
                    val fv = DoubleArray(3) { fs[it](v[0], v[1], v[2]) }
                    if (fv.any { it.isNaN() }) break
                    val jac = Array(3) { DoubleArray(3) }
                    val h = 1e-6
                    for (c in 0 until 3) {
                        val up = v.copyOf(); val dn = v.copyOf()
                        up[c] += h; dn[c] -= h
                        for (r in 0 until 3) jac[r][c] = (fs[r](up[0], up[1], up[2]) - fs[r](dn[0], dn[1], dn[2])) / (2 * h)
                    }
                    val delta = solve3(jac, fv) ?: break
                    for (c in 0 until 3) v[c] -= delta[c]
                    if (delta.sumOf { Math.abs(it) } < 1e-12) { ok = (0 until 3).all { Math.abs(fs[it](v[0], v[1], v[2])) < 1e-7 }; break }
                }
            } catch (e: Exception) { ok = false }
            if (ok && found.none { Math.abs(it.first - v[0]) < 1e-6 && Math.abs(it.second - v[1]) < 1e-6 && Math.abs(it.third - v[2]) < 1e-6 }) found.add(Triple(v[0], v[1], v[2]))
        }
        return found.sortedWith(compareBy({ it.first }, { it.second }, { it.third }))
    }

    /** Cramer-free 3x3 solve with partial pivoting; null when singular. */
    private fun solve3(m: Array<DoubleArray>, b: DoubleArray): DoubleArray? {
        val a = Array(3) { r -> DoubleArray(4) { c -> if (c < 3) m[r][c] else b[r] } }
        for (col in 0 until 3) {
            var piv = col
            for (r in col + 1 until 3) if (Math.abs(a[r][col]) > Math.abs(a[piv][col])) piv = r
            if (Math.abs(a[piv][col]) < 1e-14) return null
            val tmp = a[col]; a[col] = a[piv]; a[piv] = tmp
            for (r in 0 until 3) if (r != col) {
                val f = a[r][col] / a[col][col]
                for (c in col until 4) a[r][c] -= f * a[col][c]
            }
        }
        return DoubleArray(3) { a[it][3] / a[it][it] }
    }

    /** Split a text at the top-level + and − signs into signed terms. */
    private fun terms(text: String): List<String> {
        val out = ArrayList<String>()
        var depth = 0
        var cur = StringBuilder()
        for (i in text.indices) {
            val c = text[i]
            if (c == '(') depth++ else if (c == ')') depth--
            if (depth == 0 && (c == '+' || c == '−' || c == '-') && cur.isNotEmpty() && cur.last() !in "^×÷(*/") { out.add(cur.toString()); cur = StringBuilder(if (c == '+') "" else "−") }
            else cur.append(c)
        }
        if (cur.isNotEmpty()) out.add(cur.toString())
        return out
    }

    /** One line per term: "d/dx [term] = result" (derivative) or "∫ [term] dx = result". */
    fun steps(text: String, derivative: Boolean): List<String> {
        val lines = ArrayList<String>()
        val ts = terms(text.replace(" ", ""))
        if (ts.size < 2) return ruleSteps(text.replace(" ", ""), derivative)
        val out = ArrayList<String>()
        for (t in ts) {
            val cas = Cas()
            val p = cas.parse(t)
            val r = try { if (derivative) cas.show(cas.diff(p)) else cas.print(cas.integrate(p)) } catch (e: CalcException) { "?" }
            lines.add((if (derivative) "d/dx [" else "∫ [") + t + (if (derivative) "] = " else "] dx = ") + r)
            out.add(r)
        }
        lines.add(0, if (derivative) "Differentiate each term" else "Integrate each term")
        return lines
    }

    /** Steps for a x² + b x + c = 0 typed as a polynomial of degree two; empty for other shapes. */
    fun quadraticSteps(text: String): List<String> {
        val cas = Cas()
        val c = cas.uni(cas.parse(text)) ?: return emptyList()
        if (c.size != 3 || c[2].isZero()) return emptyList()
        val a = c[2].toDouble(); val b = c[1].toDouble(); val k = c[0].toDouble()
        val disc = b * b - 4 * a * k
        val rows = arrayListOf("a = " + numberText(a) + ", b = " + numberText(b) + ", c = " + numberText(k), "D = b² − 4ac = " + numberText(disc))
        rows.add(if (disc > 0) "D > 0: two real roots  x = (−b ± √D) / 2a" else if (disc == 0.0) "D = 0: one repeated root  x = −b / 2a" else "D < 0: two complex roots")
        return rows
    }

    /** GCD and LCM of two polynomials typed as (p);(q). */
    fun polyGcdLcm(text: String): List<String> {
        val cut = text.replace(" ", "").split(";")
        if (cut.size != 2) throw CalcException("Type two polynomials as (p);(q)")
        val cas = Cas()
        val a = cas.uni(cas.parse(cut[0])) ?: throw CalcException("Use polynomials in x")
        val b = cas.uni(cas.parse(cut[1])) ?: throw CalcException("Use polynomials in x")
        if (a.isEmpty() || b.isEmpty()) throw CalcException("Polynomials must not be zero")
        val g = cas.gcdUni(a, b)
        val lead = g.last()
        val gm = g.map { it / lead }
        val product = cas.parse("(" + cut[0] + ")*(" + cut[1] + ")")
        val (lcm, _) = cas.divmod(cas.uni(product) ?: throw CalcException("Math error"), gm)
        return listOf("GCD = " + cas.print(cas.fromUni(gm)), "LCM = " + cas.print(cas.fromUni(lcm)))
    }

    /** Splits at the last top-level × (outside brackets); null when there is none. */
    private fun splitProduct(text: String): Pair<String, String>? {
        var depth = 0
        var at = -1
        for (i in text.indices) {
            when (text[i]) { '(' -> depth++; ')' -> depth--; '×', '*' -> if (depth == 0) at = i }
        }
        if (at <= 0 || at >= text.length - 1) return null
        return text.substring(0, at) to text.substring(at + 1)
    }

    /** Steps for a single term: the product rule, the chain rule, or integration by parts. */
    private fun ruleSteps(text: String, derivative: Boolean): List<String> {
        val cas = Cas()
        fun d(s: String) = try { cas.show(cas.diff(cas.parse(s))) } catch (e: CalcException) { "?" }
        fun integral(s: String) = try { cas.print(cas.integrate(cas.parse(s))) } catch (e: CalcException) { "?" }
        splitProduct(text)?.let { (u, v) ->
            if (derivative) return listOf("Product rule: (u·v)′ = u′·v + u·v′", "u = $u,  u′ = " + d(u), "v = $v,  v′ = " + d(v))
            // By parts: the factor that is a plain power of x is taken as u
            val (uu, vv) = if (v.contains("x") && !u.contains("x")) v to u else if (u.contains(Regex("^[0-9]*x(\\^[0-9]+|[²³])?$"))) u to v else v to u
            return listOf("By parts: ∫u dv = u·v − ∫v du", "u = $uu,  du = " + d(uu) + " dx", "dv = $vv dx,  v = " + integral(vv))
        }
        if (derivative) {
            val m = Regex("^(sin|cos|tan|ln|e\\^|√|sinh|cosh)\\((.*)\\)$").find(text)
            if (m != null) {
                val inner = m.groupValues[2]
                if (inner.trim() != "x") return listOf("Chain rule: d/dx f(u) = f′(u)·u′", "u = $inner,  u′ = " + d(inner), "f(u) = " + m.groupValues[1] + "(u),  f′(u) = " + d(m.groupValues[1] + "(x)").replace("x", "u"))
            }
        }
        return emptyList()
    }
}
