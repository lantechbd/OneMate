package com.lantechbd.onemate.engine

import java.math.BigDecimal

/**
 * A small BASIC-like interpreter for the Program tool.
 * Statements (one per line): A=expr, Disp expr, If cond Then / Else / End, For I=a To b [Step s] / Next, While cond / End.
 * Also: Proc NAME ... EndProc with Call NAME, Def F(X,Y)=expr with several values, Input A (reads the next typed input value), A[I]=expr and A[I] (lists), Def F(X)=expr and F(3) (own functions).
 * Variables are single capital letters except C, E, G, P, R (those mean other things in the calculator). A line starting with ' is a comment.
 */
class Program(private val degrees: Boolean = true, private val grad: Boolean = false, private val ans: BigDecimal? = null, private val inputs: List<BigDecimal> = emptyList()) {
    private val vars = HashMap<Char, BigDecimal>()
    private val arrays = HashMap<Char, HashMap<Int, BigDecimal>>()
    // User functions: name -> (parameter letter, body)
    private val funcs = HashMap<Char, Pair<List<Char>, String>>()
    // Procedures: name -> range of lines (Proc NAME ... EndProc, run with Call NAME)
    private val procs = HashMap<String, IntRange>()
    // Labels (Lbl NAME) -> line index, used by Goto inside the same block
    private val labels = HashMap<String, Int>()
    private var nextInput = 0
    private var depth = 0
    private val out = ArrayList<String>()
    private var steps = 0
    private lateinit var lines: List<String>

    private val reserved = "CEGPR"

    /** The result of running a program: printed lines and an error text (null when it finished). */
    class Run(val output: List<String>, val error: String?)

    private fun fail(msg: String, line: Int): Nothing = throw CalcException(msg + " (line " + (line + 1) + ")")

    private fun substitute(expr: String, line: Int): String {
        val sb = StringBuilder()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            if (c in 'A'..'Z' || c in 'a'..'z') {
                var j = i
                while (j < expr.length && (expr[j] in 'A'..'Z' || expr[j] in 'a'..'z')) j++
                val word = expr.substring(i, j)
                if (word.length == 1 && c in 'A'..'Z' && c !in reserved && j < expr.length && (expr[j] == '[' || (expr[j] == '(' && funcs.containsKey(c)))) {
                    val open = expr[j]
                    val close = if (open == '[') ']' else ')'
                    var d = 0
                    var k = j
                    while (k < expr.length) { if (expr[k] == open) d++ else if (expr[k] == close) { d--; if (d == 0) break }; k++ }
                    if (k >= expr.length) fail("Missing $close", line)
                    if (open == '[') {
                        val inner = value(expr.substring(j + 1, k), line)
                        sb.append('(').append((arrays[c]?.get(inner.toInt()) ?: BigDecimal.ZERO).toPlainString()).append(')')
                    } else {
                        val (params, body) = funcs[c]!!
                        // The arguments are split at the commas outside brackets
                        val argText = expr.substring(j + 1, k)
                        val parts = ArrayList<String>()
                        var level = 0
                        var startAt = 0
                        for (q in argText.indices) {
                            if (argText[q] == '(') level++ else if (argText[q] == ')') level-- else if (argText[q] == ',' && level == 0) { parts.add(argText.substring(startAt, q)); startAt = q + 1 }
                        }
                        parts.add(argText.substring(startAt))
                        if (parts.size != params.size) fail("Function $c needs ${params.size} value(s)", line)
                        val values = parts.map { value(it, line) }
                        if (++depth > 40) fail("Function calls go too deep", line)
                        val saved = params.map { vars[it] }
                        params.forEachIndexed { n, name -> vars[name] = values[n] }
                        val r = value(body, line)
                        params.forEachIndexed { n, name -> if (saved[n] == null) vars.remove(name) else vars[name] = saved[n]!! }
                        depth--
                        sb.append('(').append(r.toPlainString()).append(')')
                    }
                    i = k + 1
                    continue
                }
                if (word.length == 1 && c in 'A'..'Z' && c !in reserved) sb.append('(').append((vars[c] ?: BigDecimal.ZERO).toPlainString()).append(')')
                else sb.append(word)
                i = j
            } else { sb.append(c); i++ }
        }
        return sb.toString()
    }

    private fun value(expr: String, line: Int): BigDecimal {
        val text = substitute(expr.trim(), line)
        try {
            return Evaluator.evaluate(text, degrees, ans, grad, emptyMap())
        } catch (e: ArithmeticException) {
            fail("Math error", line)
        }
    }

    private fun compare(op: String, a: BigDecimal, b: BigDecimal): Boolean {
        val c = a.compareTo(b)
        return when (op) { "=" -> c == 0; "<>", "≠" -> c != 0; "<=", "≤" -> c <= 0; ">=", "≥" -> c >= 0; "<" -> c < 0; else -> c > 0 }
    }

    private fun condition(text: String, line: Int): Boolean {
        val orParts = text.split(Regex("\\s+[Oo]r\\s+"))
        if (orParts.size > 1) return orParts.any { condition(it, line) }
        val andParts = text.split(Regex("\\s+[Aa]nd\\s+"))
        if (andParts.size > 1) return andParts.all { condition(it, line) }
        val m = Regex("^(.*?)(<>|<=|>=|≠|≤|≥|=|<|>)(.*)$").find(text.trim()) ?: fail("Needs a comparison", line)
        return compare(m.groupValues[2], value(m.groupValues[1], line), value(m.groupValues[3], line))
    }

    private fun show(x: BigDecimal): String = ToolFmt.text(x)

    private fun word(s: String): String = s.trim().split(Regex("\\s+"), 2)[0].lowercase()

    /** Index of the line that ends the block opened at [start] (Next, End or Else), counting nested blocks. */
    private fun blockEnd(start: Int, stopAtElse: Boolean): Int {
        var depth = 0
        var i = start + 1
        while (i < lines.size) {
            val w = word(lines[i])
            if (w == "for" || w == "while" || (w == "if" && lines[i].trim().lowercase().endsWith("then"))) depth++
            else if (w == "next" || w == "end") { if (depth == 0) return i; depth-- }
            else if (w == "else" && depth == 0 && stopAtElse) return i
            i++
        }
        fail("Missing End or Next", start)
    }

    /** Thrown by Goto; the nearest block that contains the label catches it and continues from there. */
    private class GotoJump(val target: Int) : RuntimeException()

    private fun runRange(from: Int, to: Int) {
        var start = from
        while (true) {
            try {
                runOnce(start, to)
                return
            } catch (g: GotoJump) {
                if (g.target in from until to) start = g.target else throw g
            }
        }
    }

    private fun runOnce(from: Int, to: Int) {
        var i = from
        while (i < to) {
            if (++steps > 300000) throw CalcException("Too many steps (is there a loop that never ends?)")
            val raw = lines[i].trim()
            if (raw.isEmpty() || raw.startsWith("'")) { i++; continue }
            val w = word(raw)
            val rest = raw.substring(w.length).trim()
            when {
                w == "disp" || w == "print" || raw.startsWith("?") -> {
                    val e = if (raw.startsWith("?")) raw.substring(1) else rest
                    if (e.startsWith("\"")) out.add(e.trim('"')) else out.add(show(value(e, i)))
                    if (out.size > 500) throw CalcException("Too many lines of output")
                    i++
                }
                w == "lbl" || w == "label" -> i++
                w == "goto" -> {
                    val target = labels[rest.trim().uppercase()] ?: fail("No label named ${rest.trim()}", i)
                    throw GotoJump(target)
                }
                w == "proc" -> {
                    // A procedure is only stored here; Call runs it
                    val end = (i + 1 until lines.size).firstOrNull { word(lines[it]) == "endproc" } ?: fail("Missing EndProc", i)
                    i = end + 1
                }
                w == "call" -> {
                    val range = procs[rest.trim().uppercase()] ?: fail("No procedure named ${rest.trim()}", i)
                    if (++depth > 40) fail("Calls go too deep", i)
                    runRange(range.first, range.last + 1)
                    depth--
                    i++
                }
                w == "input" -> {
                    val name = rest.trim().uppercase().firstOrNull() ?: fail("Use: Input A", i)
                    if (name !in 'A'..'Z' || name in reserved) fail("Variable $name is not allowed", i)
                    if (nextInput >= inputs.size) fail("Needs a value for $name: type the values in the Inputs box", i)
                    vars[name] = inputs[nextInput++]
                    i++
                }
                w == "def" -> {
                    val m = Regex("^([A-Za-z])\\(([A-Za-z](?:\\s*,\\s*[A-Za-z])*)\\)\\s*=\\s*(.*)$").find(rest) ?: fail("Use: Def F(X)=X*X  or  Def F(X,Y)=X+Y", i)
                    val name = m.groupValues[1].uppercase()[0]
                    val params = m.groupValues[2].split(",").map { it.trim().uppercase()[0] }
                    if (name in reserved || params.any { it in reserved }) fail("Letters C, E, G, P, R are not allowed", i)
                    funcs[name] = params to m.groupValues[3]
                    i++
                }
                w == "for" -> {
                    val m = Regex("^([A-Za-z])\\s*=\\s*(.*?)\\s+[Tt][Oo]\\s+(.*?)(?:\\s+[Ss][Tt][Ee][Pp]\\s+(.*))?$").find(rest) ?: fail("Use: For I=1 To 10", i)
                    val name = m.groupValues[1].uppercase()[0]
                    if (name in reserved) fail("Variable $name is not allowed", i)
                    val end = blockEnd(i, false)
                    var k = value(m.groupValues[2], i)
                    val limit = value(m.groupValues[3], i)
                    val step = if (m.groupValues[4].isEmpty()) BigDecimal.ONE else value(m.groupValues[4], i)
                    if (step.signum() == 0) fail("Step must not be zero", i)
                    while (if (step.signum() > 0) k <= limit else k >= limit) {
                        vars[name] = k
                        runRange(i + 1, end)
                        k = (vars[name] ?: k) + step
                        if (++steps > 300000) throw CalcException("Too many steps (is there a loop that never ends?)")
                    }
                    i = end + 1
                }
                w == "while" -> {
                    val end = blockEnd(i, false)
                    while (condition(rest, i)) {
                        runRange(i + 1, end)
                        if (++steps > 300000) throw CalcException("Too many steps (is there a loop that never ends?)")
                    }
                    i = end + 1
                }
                w == "if" -> {
                    val lower = rest.lowercase()
                    if (lower.endsWith("then")) {
                        val cond = rest.substring(0, rest.length - 4)
                        val end = blockEnd(i, true)
                        var stop = end
                        var elseAt = -1
                        if (word(lines[end]) == "else") { elseAt = end; stop = blockEnd(end, false) }
                        if (condition(cond, i)) runRange(i + 1, if (elseAt >= 0) elseAt else stop)
                        else if (elseAt >= 0) runRange(elseAt + 1, stop)
                        i = stop + 1
                    } else {
                        val idx = Regex("\\s[Tt][Hh][Ee][Nn]\\s").find(rest) ?: fail("Use: If a<b Then", i)
                        val cond = rest.substring(0, idx.range.first)
                        val action = rest.substring(idx.range.last + 1)
                        if (condition(cond, i)) assign(action, i)
                        i++
                    }
                }
                else -> { assign(raw, i); i++ }
            }
        }
    }

    private fun assign(text: String, line: Int) {
        val t = text.trim()
        val w = word(t)
        if (w == "disp" || w == "print") { out.add(show(value(t.substring(w.length), line))); return }
        val arr = Regex("^([A-Za-z])\\[(.*?)\\]\\s*(?:=|→)\\s*(.*)$").find(t)
        if (arr != null) {
            val an = arr.groupValues[1].uppercase()[0]
            if (an in reserved) fail("Variable $an is not allowed", line)
            val index = value(arr.groupValues[2], line).toInt()
            if (index < 0 || index > 999) fail("List place must be 0 to 999", line)
            arrays.getOrPut(an) { HashMap() }[index] = value(arr.groupValues[3], line)
            return
        }
        val m = Regex("^([A-Za-z])\\s*(?:=|→)\\s*(.*)$").find(t) ?: fail("Cannot understand: $t", line)
        val name = m.groupValues[1].uppercase()[0]
        if (name in reserved) fail("Variable $name is not allowed", line)
        vars[name] = value(m.groupValues[2], line)
    }

    /** Runs [source]; a colon also separates statements on one line. */
    fun run(source: String): Run {
        // Only split on colons outside quotes
        lines = source.lines().flatMap { l -> if (l.contains('"')) listOf(l) else l.split(':') }
        return try {
            // Find every Proc NAME ... EndProc first, so a procedure can be called before it is written
            for (n in lines.indices) if (word(lines[n]) == "lbl" || word(lines[n]) == "label") {
                labels[lines[n].trim().substringAfter(' ').trim().uppercase()] = n
            }
            for (n in lines.indices) if (word(lines[n]) == "proc") {
                val name = lines[n].trim().substring(4).trim().uppercase()
                val end = (n + 1 until lines.size).firstOrNull { word(lines[it]) == "endproc" } ?: fail("Missing EndProc", n)
                procs[name] = (n + 1) until end
            }
            runRange(0, lines.size)
            Run(out, null)
        } catch (e: CalcException) {
            Run(out, e.message ?: "Error")
        }
    }
}
