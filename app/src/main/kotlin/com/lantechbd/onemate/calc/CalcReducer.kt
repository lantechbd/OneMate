package com.lantechbd.onemate.calc

import com.lantechbd.onemate.engine.CalcException
import com.lantechbd.onemate.engine.CxValue
import com.lantechbd.onemate.engine.DisplayFmt
import com.lantechbd.onemate.engine.Evaluator
import com.lantechbd.onemate.engine.Fraction
import com.lantechbd.onemate.engine.MainTools
import com.lantechbd.onemate.engine.NumberFormat
import com.lantechbd.onemate.engine.RecurringDecimal
import com.lantechbd.onemate.engine.Sci
import com.lantechbd.onemate.engine.toExpressionText
import java.math.BigDecimal

/** Pure state machine: (state, action) -> new state. No Android dependencies, easy to test. */
object CalcReducer {
    const val PLUS = '+'
    const val MINUS = '\u2212'
    const val TIMES = '\u00D7'
    const val DIVIDE = '\u00F7'

    private const val OPERATORS = "+\u2212\u00D7\u00F7"
    /** Digits of one typed number: up to this many before and up to this many after the decimal point. */
    private const val MAX_INT_DIGITS = 30
    private const val MAX_FRAC_DIGITS = 30
    private const val MAX_EXPRESSION_LENGTH = 500
    private const val MAX_SESSION_LINES = 100
    private val WRAPPED_NEGATIVE = Regex("\\(\u2212(\\d+\\.?\\d*)\\)$")

    fun reduce(s: CalcState, a: CalcAction): CalcState = when (a) {
        is CalcAction.Digit -> digit(s, a.digit)
        CalcAction.Dot -> dot(s)
        is CalcAction.Operator -> operator(s, a.symbol)
        CalcAction.OpenBracket -> openBracket(s)
        CalcAction.CloseBracket -> closeBracket(s)
        CalcAction.Percent -> percent(s)
        CalcAction.ToggleSign -> toggleSign(s)
        CalcAction.AllClear -> fresh(s)
        CalcAction.ClearEntry -> clearEntry(s)
        CalcAction.Backspace -> backspace(s)
        CalcAction.Equals -> equals(s)
        CalcAction.MemoryClear, CalcAction.MemoryRecall,
        CalcAction.MemoryAdd, CalcAction.MemorySubtract -> reduceMemory(s, a)
        CalcAction.CheckTap -> checkTap(s)
        is CalcAction.RemoveLine -> s.copy(lines = s.lines.filterNot { it.id == a.id })
        CalcAction.CheckClose -> s.copy(check = null)
        is CalcAction.SetCursor ->
            s.copy(cursor = a.position.coerceIn(0, s.expression.length), seeded = false)
        is CalcAction.LoadExpression ->
            edited(s.copy(seeded = false), a.text.filter { !it.isWhitespace() }, Int.MAX_VALUE)
        is CalcAction.AddValue -> addValue(s, a.text)
        is CalcAction.Paste -> paste(s, a.text)
        is CalcAction.Func -> insertFunction(s, a.name)
        is CalcAction.Const -> insertConstant(s, a.name)
        is CalcAction.LogLine -> if (a.result.isBlank()) s else s.copy(
            lines = (s.lines + HistoryLine(s.nextLineId, toolTitle(a.tool), a.result)).takeLast(MAX_SESSION_LINES),
            nextLineId = s.nextLineId + 1,
        )
        is CalcAction.Binary -> insertBinary(s, a.token)
        is CalcAction.Postfix -> insertPostfix(s, a.token)
        CalcAction.Exp -> insertExp(s)
        CalcAction.Rand -> insertConstant(s, "0." + (100000 + (Math.random() * 900000).toInt()))
        is CalcAction.Seq -> a.actions.fold(s) { st, act -> reduce(st, act) }
        is CalcAction.SetDegrees -> reevaluate(s.copy(angle = if (a.degrees) 0 else 1))
        is CalcAction.SetAngle -> reevaluate(s.copy(angle = a.unit.coerceIn(0, 2)))
        is CalcAction.Variable -> variable(s, a.name)
        CalcAction.StoreArm -> s.copy(storeArmed = !s.storeArmed)
        CalcAction.ClearVars -> reevaluate(s.copy(vars = emptyMap(), storeArmed = false))
        CalcAction.ToggleEng -> refresh(s.copy(eng = !s.eng))
        is CalcAction.Si -> insertSi(s, a.prefix)
        CalcAction.SetNorm -> refresh(s.copy(fmt = DisplayFmt(DisplayFmt.NORM, 0, s.fmt.si)))
        CalcAction.CycleFix -> refresh(
            s.copy(fmt = DisplayFmt(DisplayFmt.FIX, if (s.fmt.mode == DisplayFmt.FIX) (s.fmt.digits + 1) % 10 else 2, s.fmt.si)),
        )
        CalcAction.CycleSci -> refresh(
            // Sci starts at 3 digits, adds one per press up to 10, then goes back to Norm (never down to a single digit)
            if (s.fmt.mode == DisplayFmt.SCI && s.fmt.digits >= 10) s.copy(fmt = DisplayFmt(DisplayFmt.NORM, 0, s.fmt.si))
            else s.copy(fmt = DisplayFmt(DisplayFmt.SCI, if (s.fmt.mode == DisplayFmt.SCI) s.fmt.digits + 1 else 3, s.fmt.si)),
        )
        CalcAction.ToggleSi -> refresh(s.copy(fmt = s.fmt.copy(si = !s.fmt.si)))
        CalcAction.ToggleRecur -> refresh(s.copy(recur = !s.recur))
        is CalcAction.SetVars -> reevaluate(s.copy(vars = s.vars + a.values))
        CalcAction.ToggleMixed -> {
            val n = s.copy(mixed = !s.mixed)
            val r = n.resultValue
            if (r != null) n.copy(fraction = Fraction.of(r, n.mixed)) else n
        }
        is CalcAction.SetSci -> reevaluate(s.copy(sci = a.on))
        CalcAction.ToggleFraction -> s.copy(fractionBig = !s.fractionBig)
        // Undo and Redo need earlier states, which the caller keeps in an EditHistory
        CalcAction.Undo, CalcAction.Redo -> s
    }

    /** The name a tool answer carries in the history. */
    private fun toolTitle(id: String): String = when (id) {
        "equation" -> "Equation"; "stats" -> "Statistics"; "matrix" -> "Matrix"; "vector" -> "Vector"; "complex" -> "Complex"
        "calculus", "solve", "table", "verify" -> "Function tool"; "basen" -> "Base-N"; "distribution" -> "Distribution"
        "number" -> "Number tool"; "inequality" -> "Inequality"; "convert" -> "Convert"; "quartic" -> "Degree four"
        "periodic" -> "Periodic table"; "formulas", "physics" -> "Formulas"; "chem" -> "Chemistry"; "currency" -> "Currency"; "scan" -> "Scan"
        "calc" -> "CALC"; "solvex" -> "SOLVE"; "sheet" -> "Sheet"; "graph" -> "Graph"; "cas" -> "Algebra"; "finance" -> "Finance"; "statsplus" -> "Statistics+"
        "geometry" -> "Geometry"; "date" -> "Date"; "poly" -> "Polynomial"; "numth" -> "Number theory"; "funcs" -> "My functions"; "eng" -> "Engineering"; "agri" -> "Agriculture"; "elec" -> "Electrical"; "elcn" -> "Electronics"; "med" -> "Medical"; "prog" -> "Programmer"; "regression" -> "Regression"; "data" -> "Data plot"
        else -> "Tool"
    }

    /** A cleared calculator that keeps memory, the last result and the Scientific settings. */
    private fun fresh(s: CalcState, lines: List<HistoryLine> = emptyList()): CalcState =
        CalcState(
            memory = s.memory, nextLineId = s.nextLineId, lines = lines,
            angle = s.angle, sci = s.sci, ans = s.ans, fractionBig = s.fractionBig,
            mixed = s.mixed, eng = s.eng, vars = s.vars,
            preAns = s.preAns, fmt = s.fmt, recur = s.recur,
        )

    /** Writes a value the way the display style asks (Norm / Fix / Sci, engineering, SI letters). */
    /** The Basic mode always shows the normal style; Norm / Fix / Sci belong to the Scientific mode only. */
    private fun fmt(s: CalcState, v: BigDecimal): String = NumberFormat.format(v, s.sci, s.eng, if (s.sci) s.fmt else DisplayFmt.DEFAULT)

    /** Shows the live result again after the display style changed. */
    private fun refresh(n: CalcState): CalcState {
        if (n.expression.isEmpty()) return n
        if (!n.seeded) return edited(n, n.expression, n.cursor)
        val cx = n.complex
        if (cx != null) {
            return n.copy(result = MainTools.complexText(cx, n.fmt, n.sci, n.eng), fraction = MainTools.polarText(cx, n.degrees, n.angle == 2, n.fmt, n.sci, n.eng))
        }
        val r = n.resultValue ?: return n
        if (n.divRemText != null) return n
        return n.copy(
            result = fmt(n, r), fraction = Fraction.of(r, n.mixed),
            recurring = if (n.recur) RecurringDecimal.of(r) else null,
        )
    }

    /** Value, complex value or "quotient R remainder" text of one calculation. */
    private class Computed(val value: BigDecimal?, val complex: CxValue?, val divRem: String?)

    /** Evaluates [closed] (real, complex, or a ÷R division). Throws [CalcException] like the evaluator. */
    private fun compute(s: CalcState, closed: String): Computed {
        val cx = Evaluator.evaluateComplex(closed, s.degrees, s.ans, s.angle == 2, s.vars, s.preAns)
        if (cx.im.signum() != 0) return Computed(null, cx, null)
        return Computed(cx.re, null, divRemText(s, closed, cx.re))
    }

    /** "17 ÷R 5" as "3 R 2": only when the ÷R is the last operation of the whole expression; otherwise null. */
    private fun divRemText(s: CalcState, closed: String, quotient: BigDecimal): String? {
        val mark = "\u00F7\u0280"
        var depth = 0
        var at = -1
        var count = 0
        var i = 0
        while (i < closed.length) {
            val c = closed[i]
            if (c == '(') depth++
            if (c == ')') depth--
            if (depth == 0 && closed.startsWith(mark, i)) { count++; at = i }
            i++
        }
        if (count != 1) return null
        return try {
            val a = evalIn(s, closed.substring(0, at))
            val b = evalIn(s, closed.substring(at + mark.length))
            if (Evaluator.quotient(a, b).compareTo(quotient) != 0) return null
            val q = quotient.toBigInteger().toString().replace('-', MINUS)
            val r = a.remainder(b).toBigInteger().toString().replace('-', MINUS)
            "$q R $r"
        } catch (e: CalcException) { null }
    }

    /** Calculates the running expression again (after the angle unit or the number style changed). */
    private fun reevaluate(s: CalcState): CalcState {
        if (s.expression.isEmpty()) return s
        if (s.seeded) return s
        return edited(s, s.expression, s.cursor)
    }

    /** Types pasted text in key by key; spaces and thousand commas are dropped, other characters are ignored. */
    private fun paste(s: CalcState, text: String): CalcState {
        var st = s
        for (raw in text.take(200)) {
            val digit = Character.digit(raw, 10)
            val action: CalcAction? = when {
                digit in 0..9 -> CalcAction.Digit('0' + digit)
                raw == '.' -> CalcAction.Dot
                raw == '+' -> CalcAction.Operator(PLUS)
                raw == '-' || raw == MINUS -> CalcAction.Operator(MINUS)
                raw == '*' || raw == 'x' || raw == 'X' || raw == TIMES -> CalcAction.Operator(TIMES)
                raw == '/' || raw == DIVIDE -> CalcAction.Operator(DIVIDE)
                raw == '(' -> CalcAction.OpenBracket
                raw == ')' -> CalcAction.CloseBracket
                raw == '%' -> CalcAction.Percent
                else -> null
            }
            if (action != null) st = reduce(st, action)
        }
        return st
    }

    // ---- Helpers ----

    private fun isOperator(c: Char) = c in OPERATORS

    /** Evaluates [e] with the angle unit, Ans and the variables of the state. */
    private fun evalIn(s: CalcState, e: String): BigDecimal =
        Evaluator.evaluate(e, s.degrees, s.ans, s.angle == 2, s.vars, s.preAns)

    /** True when the text ends with a degree, minute or second sign. */
    private fun endsWithAngleUnit(p: String): Boolean = p.isNotEmpty() && p.last() in "°′″"

    /** True when the text ends with something that is a value: digit, closing bracket, postfix sign or a constant. */
    private fun endsWithValue(p: String): Boolean {
        if (p.isEmpty()) return false
        val c = p.last()
        return c.isDigit() || c == ')' || c == '%' || c == '!' || c == '\u00B2' || c == '\u00B3' || c == '\u00B9' || c in "°′″" ||
            Sci.constantAtEnd(p) != null || endsWithSi(p)
    }

    /** True when the text ends with a number that carries an SI prefix letter (5k, 2.5M). */
    private fun endsWithSi(p: String): Boolean = p.length >= 2 && p.last() in Sci.SI_CHARS && p[p.length - 2].isDigit()

    /** Like [endsWithValue] but not a plain digit: the next typed digit then needs a multiplication sign. */
    private fun endsWithNonDigitValue(p: String): Boolean = endsWithValue(p) && !p.last().isDigit()

    /** Character that can end a value inside an expression (for spacing and the CHECK split). */
    private fun isValueChar(c: Char) =
        c.isDigit() || c in ").%!\u00B2\u00B3\u00B9\u2080°′″" || (c.isLetter() && c != 'E')

    /** Removes the last typed item: a whole function name with its bracket, a constant, a word operator or one character. */
    private fun dropLastToken(p: String): String {
        if (p.isEmpty()) return p
        if (p.endsWith("(")) {
            val q = p.dropLast(1)
            val f = Sci.functionAtEnd(q)
            return if (f != null) q.dropLast(f.length) else q
        }
        val binary = Sci.danglingBinary(p)
        if (binary != null) return p.dropLast(binary.length)
        val constant = Sci.constantAtEnd(p)
        if (constant != null) return p.dropLast(constant.length)
        if (p.endsWith("\u207B\u00B9")) return p.dropLast(2)
        return p.dropLast(1)
    }

    /** Start index of the number at the end of the text, or -1 when there is none. */
    private fun trailingNumberStart(e: String): Int {
        var i = e.length
        while (i > 0 && (e[i - 1].isDigit() || e[i - 1] == '.')) i--
        return if (i == e.length) -1 else i
    }

    /** Text before and after the caret. After "=" a typed number replaces the seeded result. */
    private fun parts(s: CalcState, replaceSeed: Boolean): Pair<String, String> {
        if (s.seeded && replaceSeed) return "" to ""
        val c = s.cursor.coerceIn(0, s.expression.length)
        return s.expression.substring(0, c) to s.expression.substring(c)
    }

    /** Moves digits and the dot that directly follow the caret into the prefix (whole number under caret). */
    private fun extendNumber(p: String, x: String): Pair<String, String> {
        var i = 0
        while (i < x.length && (x[i].isDigit() || x[i] == '.')) i++
        return (p + x.substring(0, i)) to x.substring(i)
    }

    /** Joins prefix and suffix; inserts an implicit multiplication where a value meets a bracket. */
    private fun commit(s: CalcState, p: String, x: String): CalcState {
        var suffix = x
        if (p.isNotEmpty() && suffix.isNotEmpty()) {
            val f = suffix[0]
            val startsValue = f == '(' || Sci.startsWithValueName(suffix)
            if (endsWithValue(p) && (startsValue || (f.isDigit() && endsWithNonDigitValue(p) && !endsWithAngleUnit(p)))) {
                suffix = TIMES + suffix
            }
        }
        return edited(s, p + suffix, p.length)
    }

    /** Removes trailing operators and "(" and closes open brackets so the text can be evaluated. */
    fun autoClose(e: String): String {
        var t = e
        while (t.isNotEmpty()) {
            val last = t.last()
            val binary = Sci.danglingBinary(t)
            when {
                isOperator(last) || last == 'E' || last == '\u2044' -> t = t.dropLast(1)
                binary != null -> t = t.dropLast(binary.length)
                last == '(' -> t = dropLastToken(t)
                else -> break
            }
        }
        val open = t.count { it == '(' }
        val close = t.count { it == ')' }
        return t + ")".repeat(maxOf(0, open - close))
    }

    private fun previewValue(s: CalcState, e: String): BigDecimal? =
        try { evalIn(s, autoClose(e)) } catch (ex: CalcException) { null }

    /** Display text: spaces around binary operators. */
    fun displayFormat(e: String): String {
        val sb = StringBuilder()
        for (i in e.indices) {
            val c = e[i]
            val binary = isOperator(c) && i > 0 && isValueChar(e[i - 1])
            if (binary) sb.append(' ').append(c).append(' ') else sb.append(c)
        }
        return sb.toString()
    }

    /** Builds the new state after an edit. [cursor] is clamped; the caret stays where the edit happened (also for a single number, which now shows its own caret). */
    private fun edited(s: CalcState, e: String, cursor: Int): CalcState {
        if (e.length > MAX_EXPRESSION_LENGTH) return s
        var divideByZero = false
        var computed: Computed? = null
        if (e.isNotEmpty()) {
            try {
                computed = compute(s, autoClose(e))
            } catch (ex: CalcException) {
                divideByZero = ex.message == "Divide by zero" || ex.message == "Math error"
            }
        }
        val value = computed?.value
        val cx = computed?.complex
        val divRem = computed?.divRem
        val result = when {
            e.isEmpty() -> "0"
            cx != null -> MainTools.complexText(cx, s.fmt, s.sci, s.eng)
            divRem != null -> divRem
            value != null -> fmt(s, value)
            divideByZero -> "Error"
            else -> s.result
        }
        val next = s.copy(
            expression = e, cursor = cursor.coerceIn(0, e.length), result = result,
            resultValue = value, seeded = false, check = null,
            complex = cx, divRemText = divRem,
            fraction = when {
                cx != null -> MainTools.polarText(cx, s.degrees, s.angle == 2, s.fmt, s.sci, s.eng)
                value != null && divRem == null && e.isNotEmpty() -> Fraction.of(value, s.mixed)
                else -> null
            },
            recurring = if (s.recur && value != null && divRem == null) RecurringDecimal.of(value) else null,
        )
        return next
    }

    // ---- Actions ----

    private fun digit(s: CalcState, d: Char): CalcState {
        var (p, x) = parts(s, replaceSeed = true)
        if (endsWithNonDigitValue(p) && !endsWithAngleUnit(p)) p += TIMES
        val start = trailingNumberStart(p)
        val token = if (start >= 0) p.substring(start) else ""
        when {
            token == "0" -> { if (d == '0' && !x.firstOrNull().let { it != null && (it.isDigit() || it == '.') }) return s; p = p.dropLast(1) + d }
            token.contains('.') && token.substringAfter('.').count { it.isDigit() } >= MAX_FRAC_DIGITS -> return s
            !token.contains('.') && token.count { it.isDigit() } >= MAX_INT_DIGITS -> return s
            else -> p += d
        }
        return commit(s, p, x)
    }

    /** Inserts the value of [text] at the caret as a number; a plus sign goes first when the caret follows a value. */
    private fun addValue(s: CalcState, text: String): CalcState {
        val value = previewValue(s, text.filter { !it.isWhitespace() }) ?: return s
        var num = value.toExpressionText()
        if (num.startsWith(MINUS)) num = "($num)"
        val (p0, x0) = parts(s, replaceSeed = false)
        val (p1, x) = extendNumber(p0, x0)
        var p = p1
        if (endsWithValue(p)) p += PLUS
        return commit(s.copy(seeded = false), p + num, x)
    }

    private fun dot(s: CalcState): CalcState {
        var (p, x) = parts(s, replaceSeed = true)
        if (endsWithNonDigitValue(p) && !endsWithAngleUnit(p)) p += TIMES
        val start = trailingNumberStart(p)
        val token = (if (start >= 0) p.substring(start) else "") + x.takeWhile { it.isDigit() || it == '.' }
        when {
            token.contains('.') -> return s
            start < 0 -> p += "0."
            else -> p += "."
        }
        return commit(s, p, x)
    }

    private fun operator(s: CalcState, c: Char): CalcState {
        var (p, x) = parts(s, replaceSeed = false)
        if (p.isEmpty()) {
            if (c != MINUS) return s
            return commit(s, "$MINUS", x)
        }
        val last = p.last()
        val dangling = Sci.danglingBinary(p)
        when {
            dangling != null -> { if (c != MINUS) p = p.dropLast(dangling.length) + c else p += c }
            last == 'E' -> { if (c != MINUS && c != PLUS) p = p.dropLast(1) + c else p += c }
            last == '\u2044' -> p = p.dropLast(1) + c
            last == '(' -> { if (c != MINUS) return s; p += c }
            isOperator(last) -> {
                if (p.length == 1) return s
                if (p[p.length - 2] == '(') return s
                p = p.dropLast(1) + c
            }
            last == '.' -> p = p.dropLast(1) + c
            else -> p += c
        }
        if (x.isNotEmpty() && isOperator(x[0])) x = x.drop(1)
        return commit(s, p, x)
    }

    private fun openBracket(s: CalcState): CalcState {
        var (p, x) = parts(s, replaceSeed = true)
        if (endsWithValue(p) || p.endsWith(".")) p += TIMES
        return commit(s, "$p(", x)
    }

    private fun closeBracket(s: CalcState): CalcState {
        val (p, x) = parts(s, replaceSeed = false)
        val open = p.count { it == '(' }
        val close = p.count { it == ')' }
        if (open <= close || p.isEmpty() || isOperator(p.last()) || p.last() == '(') return s
        if (p.last() == 'E' || p.last() == '\u2044' || Sci.danglingBinary(p) != null) return s
        return commit(s, "$p)", x)
    }

    private fun percent(s: CalcState): CalcState {
        val (p0, x0) = parts(s, replaceSeed = false)
        val (p, x) = extendNumber(p0, x0)
        if (p.isEmpty() || p.last() == '%' || !endsWithValue(p)) return s
        return commit(s, "$p%", x)
    }

    private fun toggleSign(s: CalcState): CalcState {
        val (p0, x0) = parts(s, replaceSeed = false)
        val (e, x) = extendNumber(p0, x0)
        if (e.isEmpty()) return s
        val wrapped = WRAPPED_NEGATIVE.find(e)
        if (wrapped != null) {
            return commit(s, e.substring(0, wrapped.range.first) + wrapped.groupValues[1], x)
        }
        val start = trailingNumberStart(e)
        if (start < 0) return s
        val token = e.substring(start)
        val newPrefix = when {
            start == 0 -> "$MINUS$token"
            start == 1 && e[0] == MINUS -> token
            else -> e.substring(0, start) + "($MINUS" + token + ")"
        }
        return commit(s, newPrefix, x)
    }

    private fun clearEntry(s: CalcState): CalcState {
        if (s.seeded) return fresh(s, s.lines)
        val (p, x) = parts(s, replaceSeed = false)
        if (p.isEmpty()) return s
        val start = trailingNumberStart(p)
        val cut = if (start >= 0) p.substring(0, start) else dropLastToken(p)
        return commit(s, cut, x)
    }

    private fun backspace(s: CalcState): CalcState {
        val (p, x) = parts(s, replaceSeed = false)
        if (p.isEmpty()) return s
        return commit(s, dropLastToken(p), x)
    }

    /** "=" finishes the calculation: it moves up as a history line and its result starts a new calculation. */
    private fun equals(s: CalcState): CalcState {
        if (s.expression.isEmpty() || s.seeded) return s
        // An equation (with an equals sign) is solved with the SOLVE key, not worked out
        if (s.expression.contains('=')) return s.copy(result = "Use SOLVE", resultValue = null, check = null)
        val closed = autoClose(s.expression)
        return try {
            val c = compute(s, closed)
            val cx = c.complex
            if (cx != null) {
                // A complex result: shown as a + bi, and it starts the next calculation as a bracketed value
                val text = MainTools.complexText(cx, s.fmt, s.sci, s.eng)
                val line = HistoryLine(s.nextLineId, displayFormat(closed), text)
                val seed = MainTools.complexSeed(cx)
                return s.copy(
                    expression = seed, cursor = seed.length, result = text, resultValue = null,
                    seeded = true, check = null, complex = cx, divRemText = null, recurring = null,
                    fraction = MainTools.polarText(cx, s.degrees, s.angle == 2, s.fmt, s.sci, s.eng),
                    lines = (s.lines + line).takeLast(MAX_SESSION_LINES), nextLineId = s.nextLineId + 1,
                )
            }
            val value = c.value ?: throw CalcException("Math error")
            val text = c.divRem ?: fmt(s, value)
            val line = HistoryLine(s.nextLineId, displayFormat(closed), text)
            val seed = value.toExpressionText()
            s.copy(
                expression = seed, cursor = seed.length, result = text, resultValue = value,
                seeded = true, check = null, ans = value, preAns = s.ans,
                complex = null, divRemText = c.divRem,
                fraction = if (c.divRem != null) null else Fraction.of(value, s.mixed),
                recurring = if (s.recur && c.divRem == null) RecurringDecimal.of(value) else null,
                lines = (s.lines + line).takeLast(MAX_SESSION_LINES), nextLineId = s.nextLineId + 1,
            )
        } catch (e: CalcException) {
            s.copy(result = "Error", resultValue = null, check = null)
        }
    }

    // ---- Scientific mode: functions, constants, word operators ----

    /** Inserts "name(" at the caret; a multiplication sign comes first when a value stands before it. */
    private fun insertFunction(s: CalcState, name: String): CalcState {
        var (p, x) = parts(s, replaceSeed = true)
        if (p.endsWith(".")) p = p.dropLast(1)
        if (endsWithValue(p)) p += TIMES
        return commit(s, "$p$name(", x)
    }

    /** Inserts a constant (or a plain number text such as "10") at the caret, with a multiplication sign when needed. */
    private fun insertConstant(s: CalcState, name: String): CalcState {
        var (p, x) = parts(s, replaceSeed = true)
        if (p.endsWith(".")) p = p.dropLast(1)
        if (endsWithValue(p)) p += TIMES
        return commit(s, p + name, x)
    }

    /** Inserts "^" or a word operator after the value at the caret. A word operator replaces a waiting one. */
    private fun insertBinary(s: CalcState, token: String): CalcState {
        val (p0, x0) = parts(s, replaceSeed = false)
        val (p1, x) = extendNumber(p0, x0)
        var p = p1
        if (p.endsWith(".")) p = p.dropLast(1)
        val dangling = Sci.danglingBinary(p)
        if (dangling != null) p = p.dropLast(dangling.length)
        if (!endsWithValue(p)) return s
        // The fraction sign (1⁄2, 1⁄2⁄3) follows a plain whole number only
        if (token == "\u2044" && !p.last().isDigit()) return s
        return commit(s, p + token, x)
    }

    /** Types a variable, or after STO stores the current value in it. */
    private fun variable(s: CalcState, name: String): CalcState {
        if (!s.storeArmed) return insertConstant(s, name)
        val value = currentValue(s) ?: return s.copy(storeArmed = false)
        return reevaluate(s.copy(vars = s.vars + (name to value), storeArmed = false))
    }

    /** Writes an SI prefix letter right after the number at the caret (5 then k gives 5k, meaning 5000). */
    private fun insertSi(s: CalcState, prefix: Char): CalcState {
        val (p0, x0) = parts(s, replaceSeed = false)
        val (p1, x) = extendNumber(p0, x0)
        var p = p1
        if (p.endsWith(".")) p = p.dropLast(1)
        if (p.isEmpty() || !p.last().isDigit()) return s
        return commit(s, p + prefix, x)
    }

    /** Puts "!", a square, a cube or the reciprocal sign after the value at the caret. */
    private fun insertPostfix(s: CalcState, token: String): CalcState {
        val (p0, x0) = parts(s, replaceSeed = false)
        val (p1, x) = extendNumber(p0, x0)
        var p = p1
        if (p.endsWith(".")) p = p.dropLast(1)
        if (!endsWithValue(p)) return s
        return commit(s, p + token, x)
    }

    /** The E key: writes "E" after a number, so 2 E 5 means 2 times ten to the power 5. */
    private fun insertExp(s: CalcState): CalcState {
        val (p0, x0) = parts(s, replaceSeed = false)
        val (p, x) = extendNumber(p0, x0)
        if (p.isEmpty() || !p.last().isDigit()) return s
        val start = trailingNumberStart(p)
        if (start > 0 && (p[start - 1] == 'E' || (p[start - 1] == MINUS && start > 1 && p[start - 2] == 'E'))) return s
        return commit(s, p + "E", x)
    }

    // ---- Memory ----

    /** Current numeric value (final result, or live preview of the expression). */
    private fun currentValue(s: CalcState): BigDecimal? =
        if (s.expression.isEmpty()) null else if (s.seeded) s.resultValue else previewValue(s, s.expression)

    private fun reduceMemory(s: CalcState, a: CalcAction): CalcState = when (a) {
        CalcAction.MemoryClear -> s.copy(memory = null)
        CalcAction.MemoryAdd -> {
            val v = currentValue(s)
            if (v == null) s else s.copy(memory = (s.memory ?: BigDecimal.ZERO).add(v))
        }
        CalcAction.MemorySubtract -> {
            val v = currentValue(s)
            if (v == null) s else s.copy(memory = (s.memory ?: BigDecimal.ZERO).subtract(v))
        }
        CalcAction.MemoryRecall -> {
            val m = s.memory
            if (m == null) s else recall(s, m)
        }
        else -> s
    }

    private fun recall(s: CalcState, m: BigDecimal): CalcState {
        var (p, x) = parts(s, replaceSeed = true)
        val start = trailingNumberStart(p)
        if (start >= 0) p = p.substring(0, start)
        if (p.isNotEmpty() && (p.last() == ')' || p.last() == '%')) p += TIMES
        val text = m.toExpressionText()
        val negative = text.startsWith(MINUS)
        p += if (negative && p.isNotEmpty() && p.last() != '(') "($text)" else text
        return commit(s, p, x)
    }

    // ---- CHECK ----

    /** Splits an expression into top-level additive entries, for example 125, +80, +45, -30. */
    fun splitEntries(expression: String): List<String> {
        val e = autoClose(expression)
        if (e.isEmpty()) return emptyList()
        val parts = ArrayList<String>()
        val cur = StringBuilder()
        var depth = 0
        for (i in e.indices) {
            val c = e[i]
            if (c == '(') depth++
            if (c == ')') depth--
            val binaryAdditive = depth == 0 && i > 0 && (c == PLUS || c == MINUS) && isValueChar(e[i - 1])
            if (binaryAdditive) { parts.add(cur.toString()); cur.setLength(0) }
            cur.append(c)
        }
        parts.add(cur.toString())
        return parts
    }

    private fun buildCheck(s: CalcState, expression: String): List<CheckEntry> {
        val parts = splitEntries(expression)
        val entries = ArrayList<CheckEntry>()
        val running = StringBuilder()
        for ((i, p) in parts.withIndex()) {
            running.append(p)
            val total = try { fmt(s, evalIn(s, running.toString())) } catch (e: CalcException) { "\u2014" }
            entries.add(CheckEntry(displayFormat(running.toString()), total))
        }
        return entries
    }

    private fun checkTap(s: CalcState): CalcState {
        // CHECK toggles the panel; it lists every step of this session, oldest first:
        // all finished calculations, then the running steps of the current expression.
        if (s.check != null) return s.copy(check = null)
        val entries = ArrayList<CheckEntry>()
        for (line in s.lines) entries.add(CheckEntry(line.expression, line.result))
        if (s.expression.isNotEmpty()) {
            val current = buildCheck(s, s.expression)
            // Right after "=" the expression is just the previous result; it adds nothing new.
            if (!(s.seeded && current.size <= 1)) entries.addAll(current)
        }
        if (entries.isEmpty()) return s
        return s.copy(check = CheckState(entries))
    }
}
