package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.MathContext

/**
 * The cells of the Spreadsheet tool. A cell holds an expression that may name other cells (A1, B3) and the range
 * functions SUM, AVG, MIN, MAX and CNT (for example SUM(A1:A5)). An empty cell is nothing (null).
 */
class SheetEngine(
    private val cells: Map<String, String>,
    private val evalExpression: (String) -> BigDecimal,
) {
    companion object {
        const val COLUMNS = 8
        const val ROWS = 30
        val COLUMN_NAMES = listOf("A", "B", "C", "D", "E", "F", "G", "H")
        private val RANGE = Regex("(SUM|AVG|MIN|MAX|CNT)\\(\\s*([A-H])([0-9]{1,2})\\s*:\\s*([A-H])([0-9]{1,2})\\s*\\)")
        private val LOOKUP = Regex("VLOOKUP\\(\\s*([^,()]+?)\\s*,\\s*([A-H])([0-9]{1,2})\\s*:\\s*([A-H])([0-9]{1,2})\\s*,\\s*([0-9]+)\\s*\\)")
        private val REF = Regex("([A-H])([0-9]{1,2})(?![0-9])")
        fun ref(col: Int, row: Int): String = COLUMN_NAMES[col] + (row + 1)
    }

    private val done = HashMap<String, BigDecimal?>()
    private val busy = HashSet<String>()

    /** Value of a cell; null when it is empty. Throws CalcException("Circular reference") for loops. */
    fun value(ref: String): BigDecimal? {
        if (done.containsKey(ref)) return done[ref]
        val text = cells[ref]?.trim().orEmpty()
        if (text.isEmpty()) { done[ref] = null; return null }
        if (!busy.add(ref)) throw CalcException("Circular reference")
        try {
            var expr = LOOKUP.replace(text) { m -> lookup(m.groupValues[1], m.groupValues[2], m.groupValues[3].toInt(), m.groupValues[4], m.groupValues[5].toInt(), m.groupValues[6].toInt()) }
            expr = RANGE.replace(expr) { m -> rangeValue(m.groupValues[1], m.groupValues[2], m.groupValues[3].toInt(), m.groupValues[4], m.groupValues[5].toInt()) }
            expr = REF.replace(expr) { m -> "(" + (value(m.value) ?: BigDecimal.ZERO).toExpressionText() + ")" }
            expr = ifs(expr)
            val v = evalExpression(expr)
            done[ref] = v
            return v
        } finally {
            busy.remove(ref)
        }
    }

    private fun rangeValue(fn: String, c1: String, r1: Int, c2: String, r2: Int): String {
        val colA = Math.min(COLUMN_NAMES.indexOf(c1), COLUMN_NAMES.indexOf(c2))
        val colB = Math.max(COLUMN_NAMES.indexOf(c1), COLUMN_NAMES.indexOf(c2))
        val rowA = Math.min(r1, r2)
        val rowB = Math.max(r1, r2)
        val list = ArrayList<BigDecimal>()
        for (c in colA..colB) for (r in rowA..rowB) {
            value(COLUMN_NAMES[c] + r)?.let { list.add(it) }
        }
        if (fn == "CNT") return "(" + list.size + ")"
        if (list.isEmpty()) throw CalcException("No numbers in the range")
        val sum = list.fold(BigDecimal.ZERO) { a, b -> a + b }
        val result = when (fn) {
            "SUM" -> sum
            "AVG" -> sum.divide(BigDecimal(list.size), MathContext(30))
            "MIN" -> list.minOrNull()!!
            else -> list.maxOrNull()!!
        }
        return "(" + result.toExpressionText() + ")"
    }

    /** VLOOKUP: the first column of the range is searched for the value x; the answer comes from column k of that row. */
    private fun lookup(x: String, c1: String, r1: Int, c2: String, r2: Int, k: Int): String {
        val key = evalExpression(REF.replace(x) { m -> "(" + (value(m.value) ?: BigDecimal.ZERO).toExpressionText() + ")" })
        val colA = Math.min(COLUMN_NAMES.indexOf(c1), COLUMN_NAMES.indexOf(c2))
        val colB = Math.max(COLUMN_NAMES.indexOf(c1), COLUMN_NAMES.indexOf(c2))
        if (k < 1 || colA + k - 1 > colB) throw CalcException("Column number is outside the range")
        for (r in Math.min(r1, r2)..Math.max(r1, r2)) {
            val first = value(COLUMN_NAMES[colA] + r) ?: continue
            if (first.compareTo(key) == 0) return "(" + (value(COLUMN_NAMES[colA + k - 1] + r) ?: BigDecimal.ZERO).toExpressionText() + ")"
        }
        throw CalcException("Not found")
    }

    /** IF(a>b, then, else): picks one of the two parts; the parts may hold brackets but no more IF is needed inside the test. */
    private fun ifs(text: String): String {
        var expr = text
        var guard = 0
        while (guard++ < 20) {
            val at = Regex("(?<![A-Za-z])IF\\(").find(expr) ?: break
            var depth = 0
            var end = -1
            val commas = ArrayList<Int>()
            for (i in at.range.last until expr.length) {
                val c = expr[i]
                if (c == '(') depth++
                else if (c == ')') { depth--; if (depth == 0) { end = i; break } }
                else if (c == ',' && depth == 1) commas.add(i)
            }
            if (end < 0 || commas.size != 2) throw CalcException("Use IF(test, then, else)")
            val test = expr.substring(at.range.last + 1, commas[0])
            val yes = expr.substring(commas[0] + 1, commas[1])
            val no = expr.substring(commas[1] + 1, end)
            val m = Regex("^(.*?)(<>|<=|>=|=|<|>)(.*)$").find(test) ?: throw CalcException("The test needs a comparison")
            val c = evalExpression(m.groupValues[1]).compareTo(evalExpression(m.groupValues[3]))
            val ok = when (m.groupValues[2]) { "=" -> c == 0; "<>" -> c != 0; "<=" -> c <= 0; ">=" -> c >= 0; "<" -> c < 0; else -> c > 0 }
            expr = expr.substring(0, at.range.first) + "(" + (if (ok) yes else no) + ")" + expr.substring(end + 1)
        }
        return expr
    }
}
