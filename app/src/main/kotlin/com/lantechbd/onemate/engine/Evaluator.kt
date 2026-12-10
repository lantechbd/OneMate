package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

/** Error raised for invalid or undefined expressions (syntax, divide by zero, math error). */
class CalcException(message: String) : Exception(message)

/** A complex value a + bi (the imaginary part is zero for a real number). */
data class CxValue(val re: BigDecimal, val im: BigDecimal)

/**
 * Pure-Kotlin expression evaluator using BigDecimal.
 *
 * Grammar:
 *   expr    := term (('+' | '-') term)*
 *   term    := perm (('*' | '/') perm)*
 *   perm    := unary (('mod' | 'P' | 'C' | 'y-root' | 'logb' | 'gcd' | 'lcm' | 'ranint' | 'Pol' | 'Rec') unary)*
 *   unary   := ('-' | '+') unary | power
 *   power   := postfix ('^' signedPower)?          (right associative)
 *   postfix := primary ('%' | '!' | square | cube | reciprocal)*
 *   primary := number | constant | function '(' expr ')' | '(' expr ')'
 *   number  := digits ('⁄' digits ('⁄' digits)?)?  (fraction, mixed fraction)
 *            | digits ('°' | '′' | '″') (digits ('°' | '′' | '″'))*  (angle in degrees, minutes, seconds)
 *
 * Numbers may carry an exponent ("2E5", "2E-5") or an SI prefix letter ("5k" = 5000). Trigonometric functions use degrees or radians.
 * The imaginary unit i and the polar form r∠θ make the value complex (a + bi); a complex result is refused by [evaluate]
 * (it throws "Complex result") and read with [evaluateComplex] instead.
 * Operators accepted in both display form (x, /, -) and ASCII form.
 * Percent rule: "a + b%" means a + a*b/100 (same for '-'); elsewhere b% = b/100.
 */
object Evaluator {
    private val MC = MathContext(34)
    /** Results of double-based functions are rounded to this many digits, so sin(30) is exactly 0.5. */
    private val SCI = MathContext(15)
    private val HUNDRED = BigDecimal(100)
    private val D360 = BigDecimal(360)
    private val D400 = BigDecimal(400)
    private val PI = BigDecimal("3.14159265358979323846264338327950288")
    private val SIXTY = BigDecimal(60)
    private val SECONDS = BigDecimal(3600)
    private const val MATH_ERROR = "Math error"

    /**
     * [degrees] and [grad] choose the angle unit (grad wins; both false means radians).
     * [vars] holds the values of the STO variables (a missing one is 0).
     */
    fun evaluate(
        input: String, degrees: Boolean = true, ans: BigDecimal? = null,
        grad: Boolean = false, vars: Map<String, BigDecimal> = emptyMap(),
        preAns: BigDecimal? = null,
    ): BigDecimal {
        val v = tidy(Parser(tokenize(input), degrees, grad, ans ?: BigDecimal.ZERO, vars, preAns ?: BigDecimal.ZERO).parseAll())
        if (v.im.signum() != 0) throw CalcException("Complex result")
        return v.v
    }

    /** Like [evaluate], but a complex result (with i or r∠θ) is returned as a + bi instead of being refused. */
    fun evaluateComplex(
        input: String, degrees: Boolean = true, ans: BigDecimal? = null,
        grad: Boolean = false, vars: Map<String, BigDecimal> = emptyMap(),
        preAns: BigDecimal? = null,
    ): CxValue {
        val v = tidy(Parser(tokenize(input), degrees, grad, ans ?: BigDecimal.ZERO, vars, preAns ?: BigDecimal.ZERO).parseAll())
        return CxValue(v.v, v.im)
    }

    /**
     * Complex results are built from 15-digit trigonometric values, so a part that is only rounding noise next to the other
     * one becomes zero and the rest is rounded to 14 digits. A real value is returned as it is.
     */
    private fun tidy(v: Value): Value {
        if (v.im.signum() == 0) return v
        val size = v.v.abs().max(v.im.abs())
        val noise = size.multiply(BigDecimal("1E-13"))
        val mc = MathContext(14)
        val re = if (v.v.abs() < noise) BigDecimal.ZERO else v.v.round(mc).stripTrailingZeros()
        val im = if (v.im.abs() < noise) BigDecimal.ZERO else v.im.round(mc).stripTrailingZeros()
        return Value(re, im = im)
    }

    // ---- Tokenizer ----

    private sealed class Token {
        data class Num(val value: BigDecimal) : Token()
        data class Op(val symbol: Char) : Token()
        data class Name(val text: String) : Token()
    }

    private fun normalize(c: Char): Char = when (c) {
        '−', '–', '-' -> '-'
        '×', '*', 'x', 'X' -> '*'
        '÷', '/' -> '/'
        else -> c
    }

    private fun isMinus(c: Char) = c == '-' || c == '−' || c == '–'

    private fun tokenize(input: String): List<Token> {
        val tokens = ArrayList<Token>()
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || c == '.' -> {
                    val start = i
                    var dots = 0
                    while (i < input.length && (input[i].isDigit() || input[i] == '.')) {
                        if (input[i] == '.') dots++
                        i++
                    }
                    if (dots > 1) throw CalcException("Bad number")
                    var text = input.substring(start, i)
                    if (text == ".") throw CalcException("Bad number")
                    if (text.startsWith(".")) text = "0$text"
                    if (text.endsWith(".")) text += "0"
                    // Exponent part: 2E5, 2E-5, 2E+5
                    if (i < input.length && input[i] == 'E') {
                        var j = i + 1
                        var sign = ""
                        if (j < input.length && (input[j] == '+' || isMinus(input[j]))) {
                            if (input[j] != '+') sign = "-"
                            j++
                        }
                        val digitsStart = j
                        while (j < input.length && input[j].isDigit()) j++
                        if (j == digitsStart || j - digitsStart > 6) throw CalcException("Bad number")
                        text += "E" + sign + input.substring(digitsStart, j)
                        i = j
                    }
                    var number = BigDecimal(text)
                    // SI prefix right after a number: 5k, 2.5M, 300µ (but "mod" is the word operator)
                    if (i < input.length && !input.startsWith("mod", i)) {
                        val power = Sci.siPower(input[i])
                        if (power != null) { number = number.scaleByPowerOfTen(power); i++ }
                    }
                    tokens.add(Token.Num(number))
                }
                input.startsWith("⁻¹", i) -> {
                    // Reciprocal (x to the power of minus one)
                    tokens.add(Token.Op('¹'))
                    i += 2
                }
                else -> {
                    val name = Sci.matchName(input, i)
                    if (name != null) {
                        tokens.add(Token.Name(name))
                        i += name.length
                    } else {
                        val n = normalize(c)
                        if (n in "+-*/()%^!²³°′″⁄") tokens.add(Token.Op(n)) else throw CalcException("Bad character")
                        i++
                    }
                }
            }
        }
        return tokens
    }

    // ---- Helpers for the functions ----

    private fun isInteger(x: BigDecimal): Boolean = x.signum() == 0 || x.stripTrailingZeros().scale() <= 0

    private fun mathError(): Nothing = throw CalcException(MATH_ERROR)

    /** A double result as a BigDecimal rounded to 15 digits (clean results such as 0.5 instead of 0.49999999999999994). */
    private fun fromDouble(v: Double): BigDecimal {
        if (v.isNaN() || v.isInfinite()) mathError()
        if (v == 0.0) return BigDecimal.ZERO
        return BigDecimal(v).round(SCI).stripTrailingZeros()
    }

    /** Rounding noise next to zero (sin(180 deg) = 1.2E-16) becomes exactly 0, unless the angle itself is tiny. */
    private fun snap(v: Double, angle: BigDecimal): Double =
        if (Math.abs(v) < 1e-15 && angle.abs() >= BigDecimal("0.001")) 0.0 else v

    private fun sqrtBd(x: BigDecimal): BigDecimal {
        if (x.signum() == 0) return BigDecimal.ZERO
        val d = x.toDouble()
        var g = if (d > 1e-300 && d < 1e300) BigDecimal(Math.sqrt(d))
        else BigDecimal.ONE.scaleByPowerOfTen((x.precision() - x.scale()) / 2)
        val two = BigDecimal(2)
        repeat(8) { g = g.add(x.divide(g, MC), MC).divide(two, MC) }
        return g
    }

    private fun factorial(x: BigDecimal): BigDecimal {
        if (!isInteger(x) || x.signum() < 0 || x > BigDecimal(1000)) mathError()
        var r = BigInteger.ONE
        for (i in 2..x.toInt()) r = r.multiply(BigInteger.valueOf(i.toLong()))
        return BigDecimal(r).round(MC)
    }

    private fun smallInt(x: BigDecimal): Int {
        if (!isInteger(x) || x.signum() < 0 || x > BigDecimal(5000)) mathError()
        return x.toInt()
    }

    private fun permutations(nv: BigDecimal, rv: BigDecimal): BigDecimal {
        val n = smallInt(nv)
        val r = smallInt(rv)
        if (r > n) mathError()
        var res = BigInteger.ONE
        for (i in 0 until r) res = res.multiply(BigInteger.valueOf((n - i).toLong()))
        return BigDecimal(res).round(MC)
    }

    private fun combinations(nv: BigDecimal, rv: BigDecimal): BigDecimal {
        val n = smallInt(nv)
        val r = smallInt(rv)
        if (r > n) mathError()
        var res = BigInteger.ONE
        for (i in 1..r) res = res.multiply(BigInteger.valueOf((n - r + i).toLong())).divide(BigInteger.valueOf(i.toLong()))
        return BigDecimal(res).round(MC)
    }

    private fun power(a: BigDecimal, b: BigDecimal): BigDecimal {
        if (isInteger(b) && b.abs() <= BigDecimal(100000)) {
            val n = b.toInt()
            if (a.signum() == 0) {
                if (n > 0) return BigDecimal.ZERO
                mathError()
            }
            return if (n >= 0) a.pow(n, MC) else BigDecimal.ONE.divide(a.pow(-n, MC), MC)
        }
        if (a.signum() < 0) mathError()
        if (a.signum() == 0) {
            if (b.signum() > 0) return BigDecimal.ZERO
            mathError()
        }
        return fromDouble(Math.pow(a.toDouble(), b.toDouble()))
    }

    /** The [index]-th root of [x] (index first, as typed: 3 y-root 8 = 2). */
    private fun root(index: BigDecimal, x: BigDecimal): BigDecimal {
        if (index.signum() == 0) mathError()
        if (x.signum() < 0) {
            val odd = isInteger(index) && index.remainder(BigDecimal(2)).signum() != 0
            if (!odd) mathError()
            return fromDouble(-Math.pow(x.abs().toDouble(), 1.0 / index.toDouble()))
        }
        if (x.signum() == 0) return BigDecimal.ZERO
        return fromDouble(Math.pow(x.toDouble(), 1.0 / index.toDouble()))
    }

    private fun modulo(a: BigDecimal, b: BigDecimal): BigDecimal {
        if (b.signum() == 0) mathError()
        var r = a.remainder(b, MC)
        if (r.signum() != 0 && r.signum() != b.signum()) r = r.add(b)
        return r
    }

    /** Whole-number quotient of a division (17 ÷R 5 = 3; the remainder is shown by the calculator). */
    fun quotient(a: BigDecimal, b: BigDecimal): BigDecimal {
        if (!isInteger(a) || !isInteger(b) || b.signum() == 0) mathError()
        return a.divideToIntegralValue(b).setScale(0, RoundingMode.DOWN)
    }

    private fun gcd(a: BigDecimal, b: BigDecimal): BigDecimal {
        if (!isInteger(a) || !isInteger(b)) mathError()
        return BigDecimal(a.toBigInteger().abs().gcd(b.toBigInteger().abs()))
    }

    private fun lcm(a: BigDecimal, b: BigDecimal): BigDecimal {
        if (a.signum() == 0 || b.signum() == 0) return BigDecimal.ZERO
        val g = gcd(a, b)
        return a.abs().divide(g, MC).multiply(b.abs(), MC)
    }

    /** Random whole number from [a] to [b] (both included). */
    private fun ranInt(a: BigDecimal, b: BigDecimal): BigDecimal {
        if (!isInteger(a) || !isInteger(b) || a > b) mathError()
        val count = b.subtract(a).add(BigDecimal.ONE)
        if (count > BigDecimal("1E15")) mathError()
        return a.add(BigDecimal(Math.floor(Math.random() * count.toDouble())))
    }

    /** Logarithm of [x] to the base [a] (the base is typed first: 2 logb 8 = 3). */
    private fun logBase(a: BigDecimal, x: BigDecimal): BigDecimal {
        if (a.signum() <= 0 || a.compareTo(BigDecimal.ONE) == 0 || x.signum() <= 0) mathError()
        return fromDouble(Math.log(x.toDouble()) / Math.log(a.toDouble()))
    }

    /** d.mmss (degrees, minutes, seconds typed as one number) to decimal degrees: 30.3045 -> 30.5125. */
    private fun dms(x: BigDecimal): BigDecimal {
        val sign = if (x.signum() < 0) -1 else 1
        val a = x.abs()
        val d = a.setScale(0, RoundingMode.DOWN)
        val rest = a.subtract(d).multiply(HUNDRED)
        val m = rest.setScale(0, RoundingMode.DOWN)
        val s = rest.subtract(m).multiply(HUNDRED)
        val r = d.add(m.divide(BigDecimal(60), MC), MC).add(s.divide(BigDecimal(3600), MC), MC)
        return if (sign < 0) r.negate() else r
    }

    // ---- Parser ----

    /** A parsed value; pct is true when it is a lone percent literal such as "10%". [im] is the imaginary part (zero for a real value). */
    private data class Value(val v: BigDecimal, val pct: Boolean = false, val im: BigDecimal = BigDecimal.ZERO) {
        val isComplex: Boolean get() = im.signum() != 0
    }

    private class Parser(
        private val tokens: List<Token>, private val degrees: Boolean, private val grad: Boolean,
        private val ans: BigDecimal, private val vars: Map<String, BigDecimal>, private val preAns: BigDecimal,
    ) {
        private var pos = 0

        fun parseAll(): Value {
            if (tokens.isEmpty()) throw CalcException("Empty")
            val v = parseExpr()
            if (pos != tokens.size) throw CalcException("Unexpected token")
            return v
        }

        // ---- Complex arithmetic (used only when a value has an imaginary part) ----

        private fun cmul(a: Value, b: Value): Value = Value(
            a.v.multiply(b.v, MC).subtract(a.im.multiply(b.im, MC), MC),
            im = a.v.multiply(b.im, MC).add(a.im.multiply(b.v, MC), MC),
        )

        private fun cdiv(a: Value, b: Value): Value {
            val den = b.v.multiply(b.v, MC).add(b.im.multiply(b.im, MC), MC)
            if (den.signum() == 0) throw CalcException("Divide by zero")
            return Value(
                a.v.multiply(b.v, MC).add(a.im.multiply(b.im, MC), MC).divide(den, MC),
                im = a.im.multiply(b.v, MC).subtract(a.v.multiply(b.im, MC), MC).divide(den, MC),
            )
        }

        private fun modulus(a: Value): BigDecimal = sqrtBd(a.v.multiply(a.v, MC).add(a.im.multiply(a.im, MC), MC))

        /** a to the power b when at least one of them is complex. */
        private fun cpow(a: Value, b: Value): Value {
            if (!b.isComplex && isInteger(b.v) && b.v.abs() <= BigDecimal(4096)) {
                val n = b.v.toInt()
                var result = Value(BigDecimal.ONE)
                var base = a
                var e = Math.abs(n)
                while (e > 0) {
                    if (e and 1 == 1) result = cmul(result, base)
                    base = cmul(base, base)
                    e = e shr 1
                }
                return if (n >= 0) result else cdiv(Value(BigDecimal.ONE), result)
            }
            val r = modulus(a)
            if (r.signum() == 0) {
                if (!b.isComplex && b.v.signum() > 0) return Value(BigDecimal.ZERO)
                mathError()
            }
            // a^b = exp(b ln a), with ln a = ln|a| + i arg(a)
            val lnr = Math.log(r.toDouble())
            val arg = Math.atan2(a.im.toDouble(), a.v.toDouble())
            val x = b.v.toDouble() * lnr - b.im.toDouble() * arg
            val y = b.im.toDouble() * lnr + b.v.toDouble() * arg
            val m = Math.exp(x)
            return Value(clean(m * Math.cos(y), m), im = clean(m * Math.sin(y), m))
        }

        /** A part of a complex result that is only rounding noise next to the size [m] of the whole value becomes zero. */
        private fun clean(x: Double, m: Double): BigDecimal = if (Math.abs(x) < m * 1e-15) BigDecimal.ZERO else fromDouble(x)

        /** Functions that accept a complex argument (and the four that only make sense for one). */
        private fun complexFunction(name: String, z: Value): Value {
            val r = modulus(z)
            val arg = Math.atan2(z.im.toDouble(), z.v.toDouble())
            return when (name) {
                "Re" -> Value(z.v)
                "Im" -> Value(z.im)
                "conj" -> Value(z.v, im = z.im.negate())
                "abs" -> Value(r)
                "arg" -> { if (r.signum() == 0) mathError(); Value(fromDouble(angleOut(arg))) }
                "√" -> {
                    val sr = Math.sqrt(r.toDouble())
                    Value(clean(sr * Math.cos(arg / 2), sr), im = clean(sr * Math.sin(arg / 2), sr))
                }
                "ln" -> { if (r.signum() == 0) mathError(); Value(fromDouble(Math.log(r.toDouble())), im = fromDouble(arg)) }
                "log" -> {
                    if (r.signum() == 0) mathError()
                    val ln10 = Math.log(10.0)
                    Value(fromDouble(Math.log(r.toDouble()) / ln10), im = fromDouble(arg / ln10))
                }
                else -> mathError()
            }
        }

        private fun callValue(name: String, arg: Value): Value =
            if (arg.isComplex || name == "arg" || name == "conj" || name == "Re" || name == "Im") complexFunction(name, arg)
            else Value(call(name, arg.v))

        private fun peekOp(): Char? = (tokens.getOrNull(pos) as? Token.Op)?.symbol

        private fun peekInfix(): String? {
            val t = tokens.getOrNull(pos) as? Token.Name ?: return null
            return if (t.text in Sci.INFIX) t.text else null
        }

        private fun parseExpr(): Value {
            var left = parseTerm()
            while (true) {
                val op = peekOp()
                if (op != '+' && op != '-') break
                pos++
                val right = parseTerm()
                if (left.isComplex || right.isComplex) {
                    left = if (op == '+') Value(left.v.add(right.v, MC), im = left.im.add(right.im, MC))
                    else Value(left.v.subtract(right.v, MC), im = left.im.subtract(right.im, MC))
                    continue
                }
                val operand = if (right.pct) left.v.multiply(right.v, MC) else right.v
                left = Value(if (op == '+') left.v.add(operand, MC) else left.v.subtract(operand, MC))
            }
            return left
        }

        private fun parseTerm(): Value {
            var left = parsePerm()
            while (true) {
                val op = peekOp()
                if (op != '*' && op != '/') break
                pos++
                val right = parsePerm()
                if (left.isComplex || right.isComplex) {
                    left = if (op == '*') cmul(left, right) else cdiv(left, right)
                    continue
                }
                left = if (op == '*') {
                    Value(left.v.multiply(right.v, MC))
                } else {
                    if (right.v.signum() == 0) throw CalcException("Divide by zero")
                    Value(left.v.divide(right.v, MC))
                }
            }
            return left
        }

        private fun parsePerm(): Value {
            var left = parseUnary()
            while (true) {
                val name = peekInfix() ?: break
                pos++
                val right = parseUnary()
                // Every word operator works on real values only; r∠θ builds a complex value from two real ones
                if (left.isComplex || right.isComplex) mathError()
                if (name == "∠") {
                    left = Value(left.v.multiply(fromDouble(cosOf(right.v)), MC), im = left.v.multiply(fromDouble(sinOf(right.v)), MC))
                    continue
                }
                val v = when (name) {
                    "÷ʀ" -> quotient(left.v, right.v)
                    "mod" -> modulo(left.v, right.v)
                    "P" -> permutations(left.v, right.v)
                    "C" -> combinations(left.v, right.v)
                    "logb" -> logBase(left.v, right.v)
                    "gcd" -> gcd(left.v, right.v)
                    "lcm" -> lcm(left.v, right.v)
                    "ranint" -> ranInt(left.v, right.v)
                    "Polr" -> sqrtBd(left.v.multiply(left.v, MC).add(right.v.multiply(right.v, MC), MC))
                    "Polθ" -> fromDouble(angleOut(Math.atan2(right.v.toDouble(), left.v.toDouble())))
                    "Recx" -> left.v.multiply(fromDouble(cosOf(right.v)), MC)
                    "Recy" -> left.v.multiply(fromDouble(sinOf(right.v)), MC)
                    else -> root(left.v, right.v)
                }
                left = Value(v)
            }
            return left
        }

        private fun parseUnary(): Value {
            val op = peekOp()
            if (op == '-') { pos++; val u = parseUnary(); return Value(u.v.negate(), im = u.im.negate()) }
            if (op == '+') { pos++; val u = parseUnary(); return Value(u.v, im = u.im) }
            return parsePower()
        }

        private fun parsePower(): Value {
            val base = parsePostfix()
            if (peekOp() != '^') return base
            pos++
            val exponent = parseSignedPower()
            if (base.isComplex || exponent.isComplex) return cpow(base, exponent)
            return Value(power(base.v, exponent.v))
        }

        /** Exponent of "^": may start with a sign and may itself be a power (2^3^2 = 2^9). */
        private fun parseSignedPower(): Value {
            val op = peekOp()
            if (op == '-') { pos++; val u = parseSignedPower(); return Value(u.v.negate(), im = u.im.negate()) }
            if (op == '+') { pos++; return parseSignedPower() }
            return parsePower()
        }

        private fun parsePostfix(): Value {
            var value = parsePrimary()
            var count = 0
            while (true) {
                val op = peekOp() ?: break
                if (op !in "%!²³¹") break
                pos++
                count++
                value = if (value.isComplex) when (op) {
                    '%' -> Value(value.v.divide(HUNDRED, MC), im = value.im.divide(HUNDRED, MC))
                    '²' -> cmul(value, value)
                    '³' -> cmul(cmul(value, value), value)
                    '¹' -> cdiv(Value(BigDecimal.ONE), value)
                    else -> mathError()
                } else when (op) {
                    '%' -> Value(value.v.divide(HUNDRED, MC), pct = count == 1)
                    '!' -> Value(factorial(value.v))
                    '²' -> Value(value.v.multiply(value.v, MC))
                    '³' -> Value(value.v.multiply(value.v, MC).multiply(value.v, MC))
                    else -> {
                        if (value.v.signum() == 0) throw CalcException("Divide by zero")
                        Value(BigDecimal.ONE.divide(value.v, MC))
                    }
                }
            }
            return value
        }

        private fun parsePrimary(): Value {
            val t = tokens.getOrNull(pos) ?: throw CalcException("Unexpected end")
            return when (t) {
                is Token.Num -> { pos++; numberTail(t.value) }
                is Token.Name -> {
                    pos++
                    if (t.text in Sci.VARIABLES) {
                        Value(vars[t.text] ?: BigDecimal.ZERO)
                    } else if (t.text == "i") {
                        Value(BigDecimal.ZERO, im = BigDecimal.ONE)
                    } else if (t.text == "PreAns") {
                        Value(preAns)
                    } else if (t.text in Sci.CONSTANTS) {
                        Value(Sci.constantValue(t.text, ans))
                    } else if (t.text in Sci.FUNCTIONS) {
                        if (peekOp() != '(') throw CalcException("Missing (")
                        pos++
                        val inner = parseExpr()
                        if (peekOp() != ')') throw CalcException("Missing )")
                        pos++
                        callValue(t.text, inner)
                    } else {
                        throw CalcException("Unexpected token")
                    }
                }
                is Token.Op -> {
                    if (t.symbol != '(') throw CalcException("Unexpected token")
                    pos++
                    val inner = parseExpr()
                    if (peekOp() != ')') throw CalcException("Missing )")
                    pos++
                    Value(inner.v, im = inner.im)
                }
            }
        }

        // ---- Fractions and angles typed with signs ----

        private fun expectNumber(): BigDecimal {
            val t = tokens.getOrNull(pos) as? Token.Num ?: throw CalcException("Unexpected end")
            pos++
            return t.value
        }

        /** A number may continue as a fraction (1⁄2, 1⁄2⁄3 = one and two thirds) or as an angle (1°30′15″). */
        private fun numberTail(first: BigDecimal): Value {
            val op = peekOp()
            if (op == '⁄') {
                pos++
                val second = expectNumber()
                if (peekOp() == '⁄') {
                    pos++
                    val third = expectNumber()
                    if (third.signum() == 0) throw CalcException("Divide by zero")
                    return Value(first.add(second.divide(third, MC), MC))
                }
                if (second.signum() == 0) throw CalcException("Divide by zero")
                return Value(first.divide(second, MC))
            }
            if (op == '°' || op == '′' || op == '″') return Value(angleFromSigns(first))
            return Value(first)
        }

        /** Degrees, minutes and seconds written with signs, as a value in the current angle unit. */
        private fun angleFromSigns(first: BigDecimal): BigDecimal {
            var total = BigDecimal.ZERO
            var current = first
            while (true) {
                val divisor = when (peekOp()) {
                    '°' -> BigDecimal.ONE
                    '′' -> SIXTY
                    '″' -> SECONDS
                    else -> throw CalcException("Unexpected token")
                }
                pos++
                total = total.add(current.divide(divisor, MC), MC)
                val next = tokens.getOrNull(pos)
                val after = tokens.getOrNull(pos + 1)
                if (next is Token.Num && after is Token.Op && after.symbol in "°′″") {
                    current = next.value
                    pos++
                } else break
            }
            return when {
                grad -> total.multiply(BigDecimal(10), MC).divide(BigDecimal(9), MC)
                degrees -> total
                else -> total.multiply(PI, MC).divide(BigDecimal(180), MC)
            }
        }

        // ---- Functions ----

        private fun rad(x: BigDecimal): Double = when {
            grad -> Math.toRadians(x.remainder(D400).toDouble() * 0.9)
            degrees -> Math.toRadians(x.remainder(D360).toDouble())
            else -> x.toDouble()
        }

        private fun sinOf(x: BigDecimal): Double = snap(Math.sin(rad(x)), x)
        private fun cosOf(x: BigDecimal): Double = snap(Math.cos(rad(x)), x)

        private fun angleOut(r: Double): Double = when {
            grad -> Math.toDegrees(r) / 0.9
            degrees -> Math.toDegrees(r)
            else -> r
        }

        private fun call(name: String, x: BigDecimal): BigDecimal = if (name.startsWith("ƒ")) UserFunctions.apply(name, x, degrees, grad, ans) else callBuiltIn(name, x)

        private fun callBuiltIn(name: String, x: BigDecimal): BigDecimal = when (name) {
            "sin" -> fromDouble(sinOf(x))
            "cos" -> fromDouble(cosOf(x))
            "tan" -> {
                // Undefined where cos is zero (90 degrees)
                if (cosOf(x) == 0.0) mathError()
                fromDouble(snap(Math.tan(rad(x)), x))
            }
            "sec" -> { val c = cosOf(x); if (c == 0.0) mathError(); fromDouble(1.0 / c) }
            "csc" -> { val sn = sinOf(x); if (sn == 0.0) mathError(); fromDouble(1.0 / sn) }
            "cot" -> { val sn = sinOf(x); if (sn == 0.0) mathError(); fromDouble(cosOf(x) / sn) }
            "sec⁻¹" -> { if (x.abs() < BigDecimal.ONE) mathError(); fromDouble(angleOut(Math.acos(1.0 / x.toDouble()))) }
            "csc⁻¹" -> { if (x.abs() < BigDecimal.ONE) mathError(); fromDouble(angleOut(Math.asin(1.0 / x.toDouble()))) }
            "cot⁻¹" -> fromDouble(angleOut(Math.atan2(1.0, x.toDouble())))
            "sin⁻¹" -> { if (x.abs() > BigDecimal.ONE) mathError(); fromDouble(angleOut(Math.asin(x.toDouble()))) }
            "cos⁻¹" -> { if (x.abs() > BigDecimal.ONE) mathError(); fromDouble(angleOut(Math.acos(x.toDouble()))) }
            "tan⁻¹" -> fromDouble(angleOut(Math.atan(x.toDouble())))
            "sinh" -> fromDouble(Math.sinh(x.toDouble()))
            "cosh" -> fromDouble(Math.cosh(x.toDouble()))
            "tanh" -> fromDouble(Math.tanh(x.toDouble()))
            "sinh⁻¹" -> fromDouble(kotlin.math.asinh(x.toDouble()))
            "cosh⁻¹" -> { if (x < BigDecimal.ONE) mathError(); fromDouble(kotlin.math.acosh(x.toDouble())) }
            "tanh⁻¹" -> { if (x.abs() >= BigDecimal.ONE) mathError(); fromDouble(kotlin.math.atanh(x.toDouble())) }
            "ln" -> { if (x.signum() <= 0) mathError(); fromDouble(Math.log(x.toDouble())) }
            "log" -> { if (x.signum() <= 0) mathError(); fromDouble(Math.log10(x.toDouble())) }
            "√" -> { if (x.signum() < 0) mathError(); sqrtBd(x) }
            "∛" -> fromDouble(Math.cbrt(x.toDouble()))
            "abs" -> x.abs()
            "floor" -> x.setScale(0, RoundingMode.FLOOR)
            "ceil" -> x.setScale(0, RoundingMode.CEILING)
            "dms" -> dms(x)
            else -> throw CalcException("Unexpected token")
        }
    }
}
