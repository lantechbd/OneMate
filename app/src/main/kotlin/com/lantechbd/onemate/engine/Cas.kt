package com.lantechbd.onemate.engine

import java.math.BigInteger

/** Letters that stand for parameters in the Algebra tool (x is the unknown, e and π are constants). */
internal const val PARAMS = "abcdfghkmnpqrstuvwyz"

/** An exact fraction of two whole numbers. */
class Q private constructor(val n: BigInteger, val d: BigInteger) : Comparable<Q> {
    companion object {
        val ZERO = Q(BigInteger.ZERO, BigInteger.ONE)
        val ONE = Q(BigInteger.ONE, BigInteger.ONE)
        fun of(n: BigInteger, d: BigInteger = BigInteger.ONE): Q {
            if (d.signum() == 0) throw CalcException("Math error")
            if (n.signum() == 0) return ZERO
            val g = n.gcd(d)
            val s = if (d.signum() < 0) BigInteger.ONE.negate() else BigInteger.ONE
            return Q(n.divide(g).multiply(s), d.divide(g).multiply(s))
        }
        fun of(n: Long, d: Long = 1): Q = of(BigInteger.valueOf(n), BigInteger.valueOf(d))
    }
    operator fun plus(o: Q) = of(n * o.d + o.n * d, d * o.d)
    operator fun minus(o: Q) = of(n * o.d - o.n * d, d * o.d)
    operator fun times(o: Q) = of(n * o.n, d * o.d)
    operator fun div(o: Q) = of(n * o.d, d * o.n)
    operator fun unaryMinus() = Q(n.negate(), d)
    fun isZero() = n.signum() == 0
    fun isInt() = d == BigInteger.ONE
    fun signum() = n.signum()
    fun abs() = Q(n.abs(), d)
    fun toDouble(): Double = n.toDouble() / d.toDouble()
    fun intValue(): Int? = if (isInt() && n.bitLength() < 31) n.toInt() else null
    override fun compareTo(other: Q) = (n * other.d).compareTo(other.n * d)
    override fun equals(other: Any?) = other is Q && n == other.n && d == other.d
    override fun hashCode() = n.hashCode() * 31 + d.hashCode()
    override fun toString() = if (isInt()) n.toString().replace('-', '−') else n.toString().replace('-', '−') + "/" + d
    /** Exact power by a whole number. */
    fun pow(k: Int): Q {
        if (k >= 0) return of(n.pow(k), d.pow(k))
        return of(d.pow(-k), n.pow(-k))
    }
}

/** The factors of a term: atoms with their exponents, sorted by name. */
data class Mono(val f: List<Pair<String, Q>>) {
    fun exp(key: String): Q = f.firstOrNull { it.first == key }?.second ?: Q.ZERO
    companion object { val ONE = Mono(emptyList()) }
}

/** A sum of terms; every term is a rational number times a [Mono]. */
class Poly(val t: Map<Mono, Q>) {
    fun isZero() = t.isEmpty()
    fun constant(): Q? = if (t.isEmpty()) Q.ZERO else if (t.size == 1 && t.keys.first() == Mono.ONE) t.values.first() else null
    fun single(): Pair<Mono, Q>? = if (t.size == 1) t.entries.first().let { it.key to it.value } else null
}

/** A thing that is not a plain power of x: a function, a power of a sum, a constant such as π. */
class Atom(val kind: Int, val name: String, val a: Poly?, val b: Poly?) {
    companion object { const val VAR = 0; const val CONST = 1; const val FN = 2; const val BASE = 3; const val EXPB = 4 }
}

/**
 * A small exact computer algebra system for one unknown x: expand and simplify, factor, differentiate, integrate and
 * solve with exact answers. Every call uses its own [Cas] object (it keeps the table of atoms).
 */
class Cas {
    val atoms = HashMap<String, Atom>()

    /** The name printed for the unknown (x, or s for a Laplace answer). */
    var varName = "x"

    // ---- Building polynomials ----
    fun num(q: Q): Poly = if (q.isZero()) Poly(emptyMap()) else Poly(mapOf(Mono.ONE to q))
    fun num(v: Long): Poly = num(Q.of(v))
    private fun monoOf(key: String, e: Q): Mono = if (e.isZero()) Mono.ONE else Mono(listOf(key to e))
    fun atomPoly(key: String, atom: Atom): Poly { atoms[key] = atom; return Poly(mapOf(monoOf(key, Q.ONE) to Q.ONE)) }
    val x: Poly get() = atomPoly("x", Atom(Atom.VAR, "x", null, null))

    fun add(a: Poly, b: Poly): Poly {
        val m = LinkedHashMap<Mono, Q>(a.t)
        for ((k, v) in b.t) {
            val s = (m[k] ?: Q.ZERO) + v
            if (s.isZero()) m.remove(k) else m[k] = s
        }
        return Poly(m)
    }
    fun neg(a: Poly): Poly = Poly(a.t.mapValues { -it.value })
    fun sub(a: Poly, b: Poly): Poly = add(a, neg(b))
    fun scale(a: Poly, q: Q): Poly = if (q.isZero()) Poly(emptyMap()) else Poly(a.t.mapValues { it.value * q })

    private fun mulMono(a: Mono, b: Mono): Mono {
        val m = java.util.TreeMap<String, Q>()
        for ((k, v) in a.f) m[k] = v
        for ((k, v) in b.f) {
            val s = (m[k] ?: Q.ZERO) + v
            if (s.isZero()) m.remove(k) else m[k] = s
        }
        return Mono(m.map { it.key to it.value })
    }
    fun mul(a: Poly, b: Poly): Poly {
        val m = LinkedHashMap<Mono, Q>()
        for ((k1, v1) in a.t) for ((k2, v2) in b.t) {
            val k = mulMono(k1, k2)
            val s = (m[k] ?: Q.ZERO) + v1 * v2
            if (s.isZero()) m.remove(k) else m[k] = s
        }
        return Poly(m)
    }

    // ---- Univariate view ----
    /** Coefficients of a polynomial in x only (index = power), or null when other atoms or powers are present. */
    fun uni(p: Poly): List<Q>? {
        if (p.isZero()) return emptyList()
        var deg = 0
        for ((m, _) in p.t) {
            if (m.f.size > 1) return null
            if (m.f.size == 1) {
                if (m.f[0].first != "x") return null
                val e = m.f[0].second.intValue() ?: return null
                if (e < 0) return null
                deg = Math.max(deg, e)
            }
        }
        val out = MutableList(deg + 1) { Q.ZERO }
        for ((m, c) in p.t) { val e = if (m.f.isEmpty()) 0 else m.f[0].second.intValue()!!; out[e] = c }
        return out
    }
    fun fromUni(c: List<Q>): Poly {
        var r = Poly(emptyMap())
        for (i in c.indices) if (!c[i].isZero()) r = add(r, Poly(mapOf(monoOf("x", Q.of(i.toLong())) to c[i])))
        return r
    }
    private fun trim(c: List<Q>): List<Q> { var n = c.size; while (n > 0 && c[n - 1].isZero()) n--; return c.subList(0, n) }

    /** Quotient and remainder of univariate polynomials. */
    fun divmod(a0: List<Q>, b0: List<Q>): Pair<List<Q>, List<Q>> {
        val b = trim(b0)
        var r = trim(a0).toMutableList()
        if (b.isEmpty()) throw CalcException("Divide by zero")
        val q = MutableList(Math.max(0, r.size - b.size + 1)) { Q.ZERO }
        while (r.size >= b.size && r.isNotEmpty()) {
            val f = r.last() / b.last()
            val shift = r.size - b.size
            q[shift] = f
            for (i in b.indices) r[shift + i] = r[shift + i] - f * b[i]
            r = trim(r).toMutableList()
            if (r.size > shift + b.size - 1 && r.size >= b.size && f.isZero()) break
        }
        return trim(q) to trim(r)
    }
    fun gcdUni(a: List<Q>, b: List<Q>): List<Q> {
        var x = trim(a); var y = trim(b)
        while (y.isNotEmpty()) { val r = divmod(x, y).second; x = y; y = r }
        if (x.isEmpty()) return x
        val lead = x.last()
        return x.map { it / lead }
    }

    // ---- Powers and functions ----
    private fun exactRoot(q: Q, p: Int, r: Int): Q? {
        // q^(p/r) for a positive q when it is exact
        fun root(v: java.math.BigInteger): java.math.BigInteger? {
            if (v.signum() < 0) return null
            var lo = java.math.BigInteger.ZERO
            var hi = v.add(java.math.BigInteger.ONE)
            while (lo.add(java.math.BigInteger.ONE) < hi) {
                val mid = lo.add(hi).shiftRight(1)
                if (mid.pow(r) <= v) lo = mid else hi = mid
            }
            return if (lo.pow(r) == v) lo else null
        }
        val a = root(q.n) ?: return null
        val b = root(q.d) ?: return null
        return Q.of(a, b).pow(p)
    }

    fun pow(base: Poly, e: Poly): Poly {
        val k = e.constant()
        if (k == null) {
            // A variable exponent: an atom a^b
            fun wrapIf(t: String) = if (t.contains(' ') || t.contains('/') || t.length > 1) "($t)" else t
            val key = wrapIf(print(base)) + "^" + wrapIf(print(e))
            if (base.t.size == 1 && base.t.keys.first().f.size == 1 && base.t.keys.first().f[0].first == "e" && base.t.values.first() == Q.ONE && base.t.keys.first().f[0].second == Q.ONE)
                return fn("exp", e)
            return atomPoly(key, Atom(Atom.EXPB, "^", base, e))
        }
        return powQ(base, k)
    }

    fun powQ(base: Poly, k: Q): Poly {
        if (k.isZero()) return num(1)
        if (base.isZero()) { if (k.signum() < 0) throw CalcException("Divide by zero"); return base }
        val ki = k.intValue()
        if (ki != null && ki > 0) {
            if (ki > 64) throw CalcException("Power too large")
            var r = num(1)
            repeat(ki) { r = mul(r, base) }
            return r
        }
        val s = base.single()
        if (s != null) {
            val (m, c) = s
            val cp: Q = if (ki != null) c.pow(ki) else (exactRoot(c.abs(), k.n.toInt(), k.d.toInt())?.let { if (c.signum() < 0) null else it })
                ?: return numberPowerAtom(c, k, m)
            val nm = Mono(m.f.map { it.first to it.second * k })
            return Poly(mapOf(nm to cp))
        }
        if (ki != null) {
            // 1 / polynomial: cancel with a gcd when possible, otherwise an atom
            return atomPoly("(" + print(base) + ")", Atom(Atom.BASE, "()", base, null)).let { a -> Poly(mapOf(monoOf("(" + print(base) + ")", k) to Q.ONE)) }
        }
        // A fractional power of a sum: an atom (sum)^k kept as a base atom
        return atomPoly("(" + print(base) + ")", Atom(Atom.BASE, "()", base, null)).let { Poly(mapOf(monoOf("(" + print(base) + ")", k) to Q.ONE)) }
    }

    private fun numberPowerAtom(c: Q, k: Q, m: Mono): Poly {
        // For example 2^(1/2): an atom named by the number
        val key = "(" + c.toString() + ")"
        atoms[key] = Atom(Atom.CONST, c.toString(), null, null)
        val mm = mulMono(Mono(m.f.map { it.first to it.second * k }), monoOf(key, k))
        return Poly(mapOf(mm to Q.ONE))
    }

    fun fn(name: String, arg: Poly): Poly {
        val c = arg.constant()
        when (name) {
            "exp" -> if (c != null && c.isZero()) return num(1)
            "ln" -> if (c != null && c == Q.ONE) return Poly(emptyMap())
            "sin", "tan", "sinh", "tanh", "sin⁻¹", "tan⁻¹" -> if (c != null && c.isZero()) return Poly(emptyMap())
            "cos", "cosh" -> if (c != null && c.isZero()) return num(1)
        }
        if (name == "ln" && arg.t.size == 1) {
            val m = arg.t.keys.first()
            if (m.f.size == 1 && m.f[0].first == "e" && m.f[0].second == Q.ONE && arg.t.values.first() == Q.ONE) return num(1)
        }
        val key = name + "(" + print(arg) + ")"
        return atomPoly(key, Atom(Atom.FN, name, arg, null))
    }

    fun div(a: Poly, b: Poly): Poly {
        if (b.isZero()) throw CalcException("Divide by zero")
        val bc = b.constant()
        if (bc != null) return scale(a, Q.ONE / bc)
        val ua = uni(a)
        val ub = uni(b)
        if (ua != null && ub != null) {
            val g = gcdUni(ua, ub)
            if (g.size > 1) {
                val na = divmod(ua, g).first
                val nb = divmod(ub, g).first
                val nbc = fromUni(nb)
                val cc = nbc.constant()
                return if (cc != null) scale(fromUni(na), Q.ONE / cc) else mul(fromUni(na), powQ(nbc, Q.of(-1)))
            }
        }
        return mul(a, powQ(b, Q.of(-1)))
    }

    // ---- Printing ----
    private val SUP = mapOf('0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴', '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹')

    private fun atomText(key: String): String {
        val a = atoms[key] ?: return key
        return when (a.kind) {
            Atom.VAR -> varName
            Atom.FN -> if (a.name == "exp") "e^" + wrapArg(a.a!!) else a.name + "(" + print(a.a!!) + ")"
            Atom.BASE -> "(" + print(a.a!!) + ")"
            Atom.CONST -> if (a.name.contains('/') || a.name.startsWith("−")) "(" + a.name + ")" else a.name
            else -> key
        }
    }
    private fun wrapArg(p: Poly): String { val s = print(p); return if (s.length == 1) s else "($s)" }

    private fun factorText(key: String, e: Q): String {
        val base = atomText(key)
        if (e == Q.ONE) return base
        if (e.isInt()) {
            val k = e.intValue()
            if (k != null) {
                val wrapped = if (base.length > 1 && !base.endsWith(")") && !base.startsWith("(")) "($base)" else base
                return if (k in 2..9) wrapped + SUP[k.toString()[0]] else wrapped + "^" + k
            }
        }
        if (e == Q.of(1, 2)) return if (base.length == 1 || base.startsWith("(")) "√" + base else "√(" + base + ")"
        return "(" + base + ")^(" + e + ")"
    }

    private fun degree(m: Mono): Double = m.exp("x").toDouble()

    fun print(p: Poly): String {
        if (p.isZero()) return "0"
        val terms = p.t.entries.sortedWith(compareByDescending<Map.Entry<Mono, Q>> { degree(it.key) }.thenBy { it.key.f.joinToString("|") { f -> f.first } })
        val sb = StringBuilder()
        terms.forEachIndexed { i, (m, c) ->
            val text = termText(c.abs(), m)
            if (i == 0) { if (c.signum() < 0) sb.append("−"); sb.append(text) }
            else { sb.append(if (c.signum() < 0) " − " else " + "); sb.append(text) }
        }
        return sb.toString()
    }

    private fun termText(c: Q, m: Mono): String {
        val up = ArrayList<String>()
        val down = ArrayList<String>()
        for ((k, e) in m.f.sortedBy { if (it.first == "x") "" else it.first }) {
            if (e.signum() >= 0) up.add(factorText(k, e)) else down.add(factorText(k, -e))
        }
        var numer = if (c.n == BigInteger.ONE && up.isNotEmpty()) "" else c.n.toString()
        numer += up.joinToString("·")
        if (numer.isEmpty()) numer = "1"
        val denParts = ArrayList<String>()
        if (c.d != BigInteger.ONE) denParts.add(c.d.toString())
        denParts.addAll(down)
        if (denParts.isEmpty()) return numer
        val den = denParts.joinToString("·")
        val balanced = den.startsWith("(") && den.endsWith(")") && den.count { it == '(' } == 1
        return numer + "/" + (if (!balanced && (denParts.size > 1 || den.contains(' '))) "($den)" else den)
    }


    // ---- Showing results with a common denominator ----
    private fun expandBases(p: Poly): Poly {
        var out = Poly(emptyMap())
        for ((m, c) in p.t) {
            var term = Poly(mapOf(Mono.ONE to c))
            val keep = ArrayList<Pair<String, Q>>()
            for ((k, e) in m.f) {
                val a = atoms[k]
                val ei = e.intValue()
                if (a != null && a.kind == Atom.BASE && ei != null && ei > 0) term = mul(term, powQ(a.a!!, e))
                else keep.add(k to e)
            }
            out = add(out, mul(term, Poly(mapOf(Mono(keep) to Q.ONE))))
        }
        return out
    }

    /** The text of a result; sums with a negative power of a sum are written as one fraction. */
    fun show(p: Poly): String {
        val negs = HashMap<String, Q>()
        for ((m, _) in p.t) for ((k, e) in m.f) {
            val a = atoms[k]
            if (a != null && (a.kind == Atom.BASE || a.kind == Atom.VAR) && e.signum() < 0 && e.isInt()) negs[k] = minOf(negs[k] ?: Q.ZERO, e)
        }
        if (negs.isEmpty() || p.t.size == 1) return print(p)
        val dMono = Mono(negs.map { it.key to -it.value }.sortedBy { it.first })
        val numer = expandBases(mul(p, Poly(mapOf(dMono to Q.ONE))))
        var den = num(1)
        for ((k, e) in negs) den = mul(den, if (k == "x") xPow(-e) else powQ(atoms[k]!!.a!!, -e))
        val un = uni(numer)
        val ud = uni(den)
        if (un != null && ud != null && gcdUni(un, ud).size > 1) return print(div(numer, den))
        if (numer.isZero()) return "0"
        val nText = print(numer).let { if (numer.t.size > 1) "($it)" else it }
        val dText = negs.entries.sortedBy { it.key }.joinToString("·") { factorText(it.key, -it.value) }
        return nText + "/" + dText
    }

    // ---- Parsing ----
    private class Parser(val s: String, val cas: Cas) {
        var i = 0
        val functions = listOf("sin⁻¹", "cos⁻¹", "tan⁻¹", "sinh", "cosh", "tanh", "sin", "cos", "tan", "ln", "log", "abs", "√", "∛")
        fun peek(): Char = if (i < s.length) s[i] else '\u0000'
        fun parse(): Poly { val r = expr(); if (i < s.length) throw CalcException("Unexpected " + s[i]); return r }
        fun expr(): Poly {
            var r = term()
            while (true) {
                val c = peek()
                if (c == '+') { i++; r = cas.add(r, term()) }
                else if (c == '−' || c == '-') { i++; r = cas.sub(r, term()) }
                else return r
            }
        }
        fun term(): Poly {
            var r = unary()
            while (true) {
                val c = peek()
                if (c == '×' || c == '*') { i++; r = cas.mul(r, unary()) }
                else if (c == '÷' || c == '/') { i++; r = cas.div(r, unary()) }
                else if (startsAtom()) r = cas.mul(r, power())
                else return r
            }
        }
        /** True when an atom starts here (a missing × between two values is understood). */
        fun startsAtom(): Boolean {
            val c = peek()
            if (c == 'x' || c == 'X' || c == 'π' || c == 'e' || c == '(') return true
            if (functions.any { s.startsWith(it, i) }) return true
            return c in PARAMS && !(i + 1 < s.length && s[i + 1].isLetter())
        }
        fun unary(): Poly {
            val c = peek()
            if (c == '−' || c == '-') { i++; return cas.neg(unary()) }
            if (c == '+') { i++; return unary() }
            return power()
        }
        fun power(): Poly {
            var b = atom()
            while (true) {
                val c = peek()
                if (c == '^') { i++; b = cas.pow(b, unary()) }
                else if (c == '²') { i++; b = cas.powQ(b, Q.of(2)) }
                else if (c == '³') { i++; b = cas.powQ(b, Q.of(3)) }
                else if (c == '!') { throw CalcException("Unexpected !") }
                else return b
            }
        }
        fun atom(): Poly {
            val c = peek()
            if (c.isDigit() || c == '.') {
                val st = i
                while (peek().isDigit() || peek() == '.') i++
                val t = s.substring(st, i)
                val dot = t.indexOf('.')
                if (dot < 0) return cas.num(Q.of(BigInteger(t)))
                val frac = t.length - dot - 1
                return cas.num(Q.of(BigInteger(t.replace(".", "")), BigInteger.TEN.pow(frac)))
            }
            if (c == '(') { i++; val r = expr(); if (peek() == ')') i++ else throw CalcException("Missing )"); return r }
            if (c == 'x' || c == 'X') { i++; return cas.x }
            if (c == 'π') { i++; return cas.atomPoly("π", Atom(Atom.CONST, "π", null, null)) }
            if (c == 'e') { i++; return cas.atomPoly("e", Atom(Atom.CONST, "e", null, null)) }
            for (f in functions) {
                if (s.startsWith(f, i)) {
                    i += f.length
                    val arg: Poly
                    if (peek() == '(') { i++; arg = expr(); if (peek() == ')') i++ else throw CalcException("Missing )") } else arg = power()
                    return when (f) {
                        "√" -> cas.powQ(arg, Q.of(1, 2))
                        "∛" -> cas.powQ(arg, Q.of(1, 3))
                        "log" -> cas.div(cas.fn("ln", arg), cas.fn("ln", cas.num(10)))
                        else -> cas.fn(f, arg)
                    }
                }
            }
            // A single letter that is not x or e is a parameter (a constant that stays a letter)
            if (c in PARAMS && !(i + 1 < s.length && s[i + 1].isLetter())) { i++; return cas.atomPoly(c.toString(), Atom(Atom.CONST, c.toString(), null, null)) }
            throw CalcException("Unexpected " + (if (i < s.length) s[i].toString() else "end"))
        }
    }

    fun parse(text: String): Poly = Parser(text.replace(" ", ""), this).parse()

    // ---- Calculus ----
    private fun dAtom(key: String): Poly {
        val a = atoms[key] ?: throw CalcException("Math error")
        return when (a.kind) {
            Atom.VAR -> num(1)
            Atom.CONST -> Poly(emptyMap())
            Atom.BASE -> diff(a.a!!)
            Atom.FN -> {
                val g = a.a!!
                val inner = diff(g)
                if (inner.isZero()) return inner
                val outer: Poly = when (a.name) {
                    "sin" -> fn("cos", g)
                    "cos" -> neg(fn("sin", g))
                    "tan" -> add(num(1), mul(fn("tan", g), fn("tan", g)))
                    "ln" -> powQ(g, Q.of(-1))
                    "exp" -> fn("exp", g)
                    "sinh" -> fn("cosh", g)
                    "cosh" -> fn("sinh", g)
                    "tanh" -> sub(num(1), mul(fn("tanh", g), fn("tanh", g)))
                    "tan⁻¹" -> powQ(add(num(1), mul(g, g)), Q.of(-1))
                    "sin⁻¹" -> powQ(sub(num(1), mul(g, g)), Q.of(-1, 2))
                    "cos⁻¹" -> neg(powQ(sub(num(1), mul(g, g)), Q.of(-1, 2)))
                    "abs" -> div(g, fn("abs", g))
                    else -> throw CalcException("Cannot differentiate " + a.name)
                }
                mul(outer, inner)
            }
            else -> {
                // b^e: b^e (e' ln b + e b'/b)
                val b = a.a!!
                val e = a.b!!
                val self = Poly(mapOf(monoOf(key, Q.ONE) to Q.ONE))
                mul(self, add(mul(diff(e), fn("ln", b)), mul(e, div(diff(b), b))))
            }
        }
    }

    fun diff(p: Poly): Poly {
        var r = Poly(emptyMap())
        for ((m, c) in p.t) {
            for ((idx, f) in m.f.withIndex()) {
                val (k, e) = f
                val da = dAtom(k)
                if (da.isZero()) continue
                // e * atom^(e-1) * d(atom) * rest
                val rest = Mono(m.f.filterIndexed { j, _ -> j != idx })
                var term = Poly(mapOf(mulMono(rest, monoOf(k, e - Q.ONE)) to c * e))
                term = mul(term, da)
                r = add(r, term)
            }
        }
        return r
    }

    /** Value when [g] is a·x + b (in x only): the pair (a, b). */
    private fun linear(g: Poly): Pair<Q, Q>? {
        val u = uni(g) ?: return null
        if (u.size > 2 || u.isEmpty()) return null
        val a = if (u.size == 2) u[1] else Q.ZERO
        if (a.isZero()) return null
        return a to u[0]
    }

    /** The integral of a polynomial in atoms, without the constant. Throws when no rule fits. */
    fun integrate(p: Poly): Poly {
        var r = Poly(emptyMap())
        for ((m, c) in p.t) r = add(r, scale(integrateTerm(m), c))
        return r
    }

    private fun xPow(e: Q): Poly = Poly(mapOf(monoOf("x", e) to Q.ONE))

    private fun integrateTerm(m: Mono): Poly {
        val n = m.exp("x")
        val others = m.f.filter { it.first != "x" }
        val fail = CalcException("Cannot integrate this symbolically")
        if (others.isEmpty()) {
            return if (n == Q.of(-1)) fn("ln", fn("abs", x)).let { Poly(it.t) } else scale(xPow(n + Q.ONE), Q.ONE / (n + Q.ONE))
        }
        if (others.size == 1) {
            val (key, k) = others[0]
            val a = atoms[key] ?: throw fail
            val nInt = n.intValue()
            when (a.kind) {
                Atom.CONST -> {
                    // A constant such as π: treat as a number times x^n
                    val base = scale(xPow(n + Q.ONE), Q.ONE / (n + Q.ONE))
                    if (n == Q.of(-1)) throw fail
                    return mul(base, Poly(mapOf(monoOf(key, k) to Q.ONE)))
                }
                Atom.BASE -> {
                    val g = a.a!!
                    val dg = diff(g)
                    // u-substitution when g' is c * x^n
                    val ds = dg.single()
                    if (ds != null && ds.first == monoOf("x", n).let { if (n.isZero()) Mono.ONE else it }) {
                        val c = ds.second
                        return if (k == Q.of(-1)) scale(fn("ln", fn("abs", g)), Q.ONE / c)
                        else scale(Poly(mapOf(monoOf("(" + print(g) + ")", k + Q.ONE) to Q.ONE)), Q.ONE / (c * (k + Q.ONE)))
                    }
                    // 1 / (a x^2 + c): arctan
                    val ug = uni(g)
                    if (k == Q.of(-1) && n.isZero() && ug != null && ug.size == 3 && ug[1].isZero() && ug[2].signum() > 0 && ug[0].signum() > 0) {
                        val s = exactRoot(ug[2] * ug[0], 1, 2)
                        if (s != null) return scale(fn("tan⁻¹", scale(x, s / ug[0])), Q.ONE / s)
                    }
                    // x^n / (x + c)^k with n a small whole number: expand around the base when it is linear
                    val lin = linear(g)
                    if (lin != null && nInt != null && nInt >= 0 && k.isInt() && k.signum() < 0) {
                        // x = (u - b)/a, u = g
                        val (aa, bb) = lin
                        var numer = num(1)
                        repeat(nInt) { numer = mul(numer, scale(sub(fn("tmp", num(0)), num(0)), Q.ONE)) }
                        throw fail
                    }
                    throw fail
                }
                Atom.FN -> {
                    val g = a.a!!
                    val lin = linear(g)
                    val dg = diff(g)
                    // u-substitution
                    val ds = dg.single()
                    if (k == Q.ONE && ds != null && ds.first == (if (n.isZero()) Mono.ONE else monoOf("x", n))) {
                        val c = ds.second
                        val inner: Poly = when (a.name) {
                            "exp" -> fn("exp", g)
                            "sin" -> neg(fn("cos", g))
                            "cos" -> fn("sin", g)
                            "sinh" -> fn("cosh", g)
                            "cosh" -> fn("sinh", g)
                            "tan" -> neg(fn("ln", fn("abs", fn("cos", g))))
                            "ln" -> if (lin != null) sub(mul(g, fn("ln", g)), g) else throw fail
                            else -> throw fail
                        }
                        return scale(if (a.name == "ln") inner else inner, Q.ONE / c)
                    }
                    if (lin != null && k == Q.ONE && nInt != null && nInt >= 1 && (a.name == "exp" || a.name == "sin" || a.name == "cos")) {
                        return byParts(nInt, a.name, g, lin.first)
                    }
                    if (a.name == "ln" && k == Q.ONE && print(g) == "x" && n != Q.of(-1)) {
                        val n1 = n + Q.ONE
                        return sub(scale(mul(xPow(n1), fn("ln", x)), Q.ONE / n1), scale(xPow(n1), Q.ONE / (n1 * n1)))
                    }
                    if (a.name == "ln" && k == Q.ONE && print(g) == "x" && n == Q.of(-1)) return scale(powQ(fn("ln", x), Q.of(2)), Q.of(1, 2))
                    if (lin != null && n.isZero() && k == Q.of(2) && (a.name == "sin" || a.name == "cos")) {
                        val twoG = scale(g, Q.of(2))
                        val s = if (a.name == "sin") -1 else 1
                        return add(scale(x, Q.of(1, 2)), scale(fn("sin", twoG), Q.of(s.toLong(), 4) / lin.first))
                    }
                    throw fail
                }
                else -> throw fail
            }
        }
        if (others.size == 2 && n.isZero()) {
            // sin^a(g) * cos(g) or cos^a(g) * sin(g)
            val (k1, e1) = others[0]
            val (k2, e2) = others[1]
            val a1 = atoms[k1]; val a2 = atoms[k2]
            if (a1 != null && a2 != null && a1.kind == Atom.FN && a2.kind == Atom.FN && a1.a == a2.a || (a1 != null && a2 != null && a1.kind == Atom.FN && a2.kind == Atom.FN && print(a1.a!!) == print(a2.a!!))) {
                val lin = linear(a1!!.a!!)
                if (lin != null) {
                    fun tryPair(sName: String, ks: String, es: Q, kc: String, ec: Q): Poly? {
                        val s = atoms[ks]!!; val c = atoms[kc]!!
                        if (s.name == sName && c.name == (if (sName == "sin") "cos" else "sin") && ec == Q.ONE && es != Q.of(-1)) {
                            val body = Poly(mapOf(monoOf(ks, es + Q.ONE) to Q.ONE))
                            val sign = if (sName == "sin") Q.ONE else Q.of(-1)
                            return scale(body, sign / ((es + Q.ONE) * lin.first))
                        }
                        return null
                    }
                    tryPair("sin", k1, e1, k2, e2)?.let { return it }
                    tryPair("sin", k2, e2, k1, e1)?.let { return it }
                    tryPair("cos", k1, e1, k2, e2)?.let { return it }
                    tryPair("cos", k2, e2, k1, e1)?.let { return it }
                }
            }
        }
        throw fail
    }

    /** Integral of x^n * F(g) for F = exp, sin or cos and g = a x + b, by parts. */
    private fun byParts(n: Int, name: String, g: Poly, a: Q): Poly {
        val xn = xPow(Q.of(n.toLong()))
        val fnG = fn(name, g)
        return when (name) {
            "exp" -> {
                var r = scale(mul(xn, fnG), Q.ONE / a)
                if (n > 0) r = sub(r, scale(byPartsOrBase(n - 1, "exp", g, a), Q.of(n.toLong()) / a))
                r
            }
            "sin" -> {
                var r = scale(mul(xn, fn("cos", g)), -Q.ONE / a)
                r = add(r, scale(byPartsOrBase(n - 1, "cos", g, a), Q.of(n.toLong()) / a))
                r
            }
            else -> {
                var r = scale(mul(xn, fn("sin", g)), Q.ONE / a)
                r = sub(r, scale(byPartsOrBase(n - 1, "sin", g, a), Q.of(n.toLong()) / a))
                r
            }
        }
    }

    private fun byPartsOrBase(n: Int, name: String, g: Poly, a: Q): Poly {
        if (n >= 1) return byParts(n, name, g, a)
        return when (name) {
            "exp" -> scale(fn("exp", g), Q.ONE / a)
            "sin" -> scale(fn("cos", g), -Q.ONE / a)
            else -> scale(fn("sin", g), Q.ONE / a)
        }
    }

    // ---- Factoring and solving ----
    private fun intCoefficients(c: List<Q>): Pair<List<java.math.BigInteger>, Q> {
        // Scale to whole numbers and take the content out
        var lcm = BigInteger.ONE
        for (q in c) lcm = lcm.multiply(q.d).divide(lcm.gcd(q.d))
        val ints = c.map { it.n.multiply(lcm.divide(it.d)) }
        var g = BigInteger.ZERO
        for (v in ints) g = g.gcd(v)
        if (g.signum() == 0) g = BigInteger.ONE
        val lead = ints.last().signum()
        val content = Q.of(g, lcm).let { if (lead < 0) -it else it }
        val reduced = ints.map { it.divide(g).let { v -> if (lead < 0) v.negate() else v } }
        return reduced to content
    }

    private fun divisors(v: BigInteger): List<BigInteger> {
        val a = v.abs()
        if (a.bitLength() > 40) return emptyList()
        val n = a.toLong()
        val out = ArrayList<BigInteger>()
        var i = 1L
        while (i * i <= n) { if (n % i == 0L) { out.add(BigInteger.valueOf(i)); if (i != n / i) out.add(BigInteger.valueOf(n / i)) }; i++ }
        return out
    }

    /** Rational roots of a polynomial (index = power) with their repeats, and the polynomial that is left. */
    fun rationalRoots(c0: List<Q>): Pair<List<Q>, List<Q>> {
        var c = trim(c0)
        val roots = ArrayList<Q>()
        while (c.size > 1 && c[0].isZero()) { roots.add(Q.ZERO); c = c.subList(1, c.size) }
        var again = true
        while (again && c.size > 1) {
            again = false
            val (ints, _) = intCoefficients(c)
            val lead = ints.last(); val const = ints.first()
            val ps = divisors(const); val qs = divisors(lead)
            if (ps.isEmpty() || qs.isEmpty()) break
            search@ for (p in ps) for (q in qs) for (sgn in listOf(1, -1)) {
                val cand = Q.of(p.multiply(BigInteger.valueOf(sgn.toLong())), q)
                var v = Q.ZERO
                for (i in c.indices.reversed()) v = v * cand + c[i]
                if (v.isZero()) {
                    roots.add(cand)
                    c = divmod(c, listOf(-cand, Q.ONE)).first
                    again = true
                    break@search
                }
            }
        }
        return roots to c
    }

    fun factor(p: Poly): String {
        val c = uni(p) ?: throw CalcException("Factor needs a polynomial in x")
        if (c.isEmpty()) return "0"
        if (c.size == 1) return c[0].toString()
        val (roots, rest) = rationalRoots(c)
        val (ints, content) = intCoefficients(rest)
        val parts = ArrayList<String>()
        val grouped = roots.groupBy { it }.toSortedMap()
        // The factors (x - r)
        var lead = content
        for ((r, list) in grouped) {
            val text = if (r.isZero()) "x" else if (r.isInt() || true) {
                if (r.d == BigInteger.ONE) "(x " + (if (r.signum() > 0) "− " + r else "+ " + r.abs()) + ")"
                else { // (a x - b) with whole numbers
                    "(" + (if (r.d == BigInteger.ONE) "" else r.d.toString()) + "x " + (if (r.signum() > 0) "− " + r.n else "+ " + r.n.abs()) + ")"
                }
            } else ""
            if (r.d != BigInteger.ONE) lead = lead / Q.of(r.d)
            parts.add(text + (if (list.size > 1) SUP[list.size.toString()[0]] ?: ("^" + list.size) else ""))
        }
        val restPoly = fromUni(ints.map { Q.of(it) })
        val restText = print(restPoly)
        if (rest.size > 1) parts.add(if (grouped.isEmpty() && lead == Q.ONE) restText else "($restText)")
        val coef = if (lead == Q.ONE) "" else if (lead == Q.of(-1)) "−" else lead.toString()
        return if (parts.isEmpty()) lead.toString() else coef + parts.joinToString("")
    }

    /** Exact roots of a polynomial in x as text lines; null when it is not a polynomial. */
    fun solveText(p: Poly): List<String> {
        val c = uni(p) ?: throw CalcException("Solve needs a polynomial in x")
        if (c.size <= 1) return if (c.isEmpty()) listOf("x = any number") else emptyList()
        val (roots, rest) = rationalRoots(c)
        val out = ArrayList<String>()
        roots.distinct().sorted().forEach { out.add(it.toString()) }
        if (rest.size == 3) out.addAll(quadraticRoots(rest[2], rest[1], rest[0]))
        else if (rest.size > 3) {
            val approx = Polynomial.realAndComplexRoots(rest.map { it.toDouble() })
            approx.forEach { out.add(it) }
        }
        return out
    }

    private fun squareFree(n: BigInteger): Pair<BigInteger, BigInteger> {
        // n = s^2 * r with r square free (for modest n)
        var s = BigInteger.ONE
        var r = n
        if (n.bitLength() > 50) return s to r
        var f = BigInteger.valueOf(2L)
        val ff = n
        var v = n.toLong()
        var sOut = 1L
        var p = 2L
        while (p * p <= v) {
            while (v % (p * p) == 0L) { v /= p * p; sOut *= p }
            p++
        }
        return BigInteger.valueOf(sOut) to BigInteger.valueOf(v)
    }

    private fun quadraticRoots(a: Q, b: Q, c: Q): List<String> {
        val d = b * b - Q.of(4) * a * c
        val twoA = Q.of(2) * a
        val absD = d.abs()
        // sqrt(D) = sqrt(n/m) = sqrt(n m)/m
        val nm = absD.n.multiply(absD.d)
        val (sq, r) = squareFree(nm)
        val outside = Q.of(sq, absD.d)   // sqrt(D) = outside * sqrt(r)
        val real = -b / twoA
        val imag = outside / twoA.abs()
        if (d.signum() >= 0 && r == BigInteger.ONE) {
            return listOf(real - imag, real + imag).sorted().map { it.toString() }
        }
        val radical = if (d.signum() >= 0) (if (r == BigInteger.ONE) "" else "√" + r) else (if (r == BigInteger.ONE) "i" else "√" + r + "·i")
        // Put both parts over one denominator: (re ± k radical) / L
        val l = real.d.multiply(imag.d).divide(real.d.gcd(imag.d))
        val reN = real * Q.of(l)
        val imN = imag * Q.of(l)
        val coef = if (imN == Q.ONE) "" else imN.toString()
        fun build(sign: String): String {
            val body = if (reN.isZero()) (if (sign == "−") "−" else "") + coef + radical
                else reN.toString() + " " + sign + " " + coef + radical
            return if (l == BigInteger.ONE) body else if (reN.isZero()) body + "/" + l else "(" + body + ")/" + l
        }
        return listOf(build("+"), build("−"))
    }
}

// ---- Numbers, limits, series and transforms built on the algebra above ----

/** Numeric value of a polynomial of atoms at x = [xv]; NaN when it has no value there. */
fun Cas.eval(p: Poly, xv: Double): Double {
    var total = 0.0
    for ((m, c) in p.t) {
        var term = c.toDouble()
        for ((k, e) in m.f) {
            val a = atoms[k] ?: return Double.NaN
            val base: Double = when (a.kind) {
                Atom.VAR -> xv
                Atom.CONST -> when (a.name) { "π" -> Math.PI; "e" -> Math.E; else -> parseQ(a.name) }
                Atom.BASE -> eval(a.a!!, xv)
                Atom.FN -> {
                    val g = eval(a.a!!, xv)
                    when (a.name) {
                        "sin" -> Math.sin(g); "cos" -> Math.cos(g); "tan" -> Math.tan(g)
                        "ln" -> Math.log(g); "exp" -> Math.exp(g); "abs" -> Math.abs(g)
                        "sinh" -> Math.sinh(g); "cosh" -> Math.cosh(g); "tanh" -> Math.tanh(g)
                        "tan⁻¹" -> Math.atan(g); "sin⁻¹" -> Math.asin(g); "cos⁻¹" -> Math.acos(g)
                        else -> Double.NaN
                    }
                }
                else -> Math.pow(eval(a.a!!, xv), eval(a.b!!, xv))
            }
            term *= Math.pow(base, e.toDouble())
        }
        total += term
    }
    return if (total.isInfinite()) Double.NaN else total
}

private fun parseQ(text: String): Double {
    val t = text.replace('−', '-')
    return if (t.contains('/')) t.substringBefore('/').toDouble() / t.substringAfter('/').toDouble() else t.toDouble()
}

/** A fraction p/q (q up to 10^6) that equals [d] to about 12 digits, or null. */
fun nearQ(d: Double, maxDen: Long = 1_000_000L, tol: Double = 1e-12): Q? {
    if (d.isNaN() || d.isInfinite() || Math.abs(d) > 1e12) return null
    var h1 = 1L; var h0 = 0L; var k1 = 0L; var k0 = 1L
    var x = Math.abs(d)
    repeat(40) {
        val a = Math.floor(x).toLong()
        val h2 = a * h1 + h0; val k2 = a * k1 + k0
        h0 = h1; h1 = h2; k0 = k1; k1 = k2
        if (k1 > maxDen) return null
        if (Math.abs(Math.abs(d) - h1.toDouble() / k1.toDouble()) < tol * Math.max(1.0, Math.abs(d))) return Q.of(if (d < 0) -h1 else h1, k1)
        val frac = x - a
        if (frac < tol * 0.01) return null
        x = 1.0 / frac
    }
    return null
}

/** Text of a number: an exact fraction when there is one, otherwise 12 digits. */
fun numberText(d: Double): String {
    if (d.isNaN()) return "undefined"
    if (d.isInfinite()) return if (d > 0) "∞" else "−∞"
    nearQ(d)?.let { return it.toString() }
    return NumberFormat.format(ToolFmt.fromDouble(d), true).replace('-', '−')
}

/** A limit value as text: zero, a small fraction, or a rounded number. */
private fun limitText(v: Double): String {
    if (v.isInfinite()) return if (v > 0) "∞" else "−∞"
    if (Math.abs(v) < 1e-6) return "0"
    if (Math.abs(v - Math.E) < 2e-5) return "e"
    if (Math.abs(v - Math.PI) < 2e-5) return "π"
    nearQ(v, 60, 1e-6)?.let { return it.toString() }
    return "≈ " + NumberFormat.format(ToolFmt.fromDouble(v, 6), true).replace('-', '−')
}

/** The most stable of a list of values that should settle on a limit (the pair of neighbours that agree best). */
private fun settle(vals: List<Double>): Double {
    var best = vals.last()
    var gap = Double.POSITIVE_INFINITY
    for (i in 1 until vals.size) {
        val g = Math.abs(vals[i] - vals[i - 1])
        if (g <= gap) { gap = g; best = vals[i] }
    }
    return best
}

/** Limit of the expression as x approaches [a] (use ±Infinity for the ends). Returns text. */
fun Cas.limit(p: Poly, a: Double): String {
    fun run(points: List<Double>): String? {
        val vals = ArrayList<Double>()
        var lastFinite = Double.NaN
        var broke = false
        for (x in points) {
            val v = eval(p, x)
            if (v.isNaN()) { if (!lastFinite.isNaN()) broke = true; continue }
            vals.add(v); lastFinite = v
        }
        if (broke && Math.abs(lastFinite) > 1e3) return if (lastFinite > 0) "∞" else "−∞"
        if (vals.size < 3) return null
        val last = vals.last()
        val prev = vals[vals.size - 2]
        if ((broke && Math.abs(lastFinite) > 1e3) || (Math.abs(last) > 1e5 && Math.abs(last) > 2 * Math.abs(prev))) return if (last > 0) "∞" else "−∞"
        if (broke) return null
        return limitText(settle(vals))
    }
    if (a.isInfinite()) {
        val sign = if (a > 0) 1.0 else -1.0
        return run((1..8).map { sign * Math.pow(10.0, it.toDouble()) }) ?: "does not exist"
    }
    val left = run((2..9).map { a - Math.pow(10.0, -it.toDouble()) })
    val right = run((2..9).map { a + Math.pow(10.0, -it.toDouble()) })
    val direct = eval(p, a)
    if (left == null && right == null) return "does not exist"
    if (left != null && right != null) {
        if (left == right) return left
        return "does not exist ($left from the left, $right from the right)"
    }
    return (left ?: right)!!
}

/** Taylor polynomial of order [n] around [a]: coefficient texts and the whole polynomial text. */
fun Cas.taylor(p: Poly, a: Double, n: Int): Pair<List<String>, String> {
    val coefs = ArrayList<String>()
    var d = p
    var fact = 1.0
    val terms = ArrayList<String>()
    val shift = if (a == 0.0) "x" else "(x " + (if (a > 0) "− " else "+ ") + numberText(Math.abs(a)) + ")"
    for (k in 0..n) {
        if (k > 0) { d = diff(d); fact *= k }
        val v = eval(d, a) / fact
        if (v.isNaN()) throw CalcException("The function has no value at this point")
        val q = nearQ(v)
        val text = numberText(v)
        coefs.add("c" + k + " = " + text)
        if (Math.abs(v) < 1e-13) continue
        val mag = numberText(Math.abs(v))
        val power = when (k) { 0 -> ""; 1 -> shift; else -> shift + (if (k in 2..9) "⁰¹²³⁴⁵⁶⁷⁸⁹"[k].toString() else "^$k") }
        val body = if (k == 0) mag else if (mag == "1") power else (if (q != null && !q.isInt()) "(" + mag + ")" else mag) + power
        terms.add((if (v < 0) "− " else "+ ") + body)
    }
    var text = terms.joinToString(" ")
    if (text.startsWith("+ ")) text = text.substring(2) else if (text.startsWith("− ")) text = "−" + text.substring(2)
    return coefs to (if (text.isEmpty()) "0" else text)
}

/** Laplace transform in s (x stands for the time t). Supports sums of t^n, e^(at), sin, cos, sinh, cosh and their products. */
fun Cas.laplace(p: Poly): Poly {
    var total = Poly(emptyMap())
    val fail = CalcException("Cannot transform this expression")
    for ((m, c) in p.t) {
        var n = 0
        var expA: Q? = null
        var trig: Pair<String, Q>? = null
        for ((k, e) in m.f) {
            if (k == "x") { n = e.intValue() ?: throw fail; if (n < 0) throw fail; continue }
            val a = atoms[k] ?: throw fail
            if (a.kind != Atom.FN || e != Q.ONE) throw fail
            val g = a.a!!
            val u = uni(g) ?: throw fail
            if (u.size > 2 || (u.isNotEmpty() && !u[0].isZero())) throw fail
            val coef = if (u.size == 2) u[1] else Q.ZERO
            when (a.name) {
                "exp" -> { if (expA != null) throw fail; expA = coef }
                "sin", "cos", "sinh", "cosh" -> { if (trig != null) throw fail; trig = a.name to coef }
                else -> throw fail
            }
        }
        val shiftS = if (expA == null) x else sub(x, num(expA))
        val base: Poly = if (trig == null) powQ(shiftS, Q.of(-1)) else {
            val b = trig.second
            val b2 = num(b * b)
            val s2 = mul(shiftS, shiftS)
            when (trig.first) {
                "sin" -> div(num(b), add(s2, b2))
                "cos" -> div(shiftS, add(s2, b2))
                "sinh" -> div(num(b), sub(s2, b2))
                else -> div(shiftS, sub(s2, b2))
            }
        }
        var f = base
        repeat(n) { f = neg(diff(f)) }
        total = add(total, scale(f, c))
    }
    return total
}
