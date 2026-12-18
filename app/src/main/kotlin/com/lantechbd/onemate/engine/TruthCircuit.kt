package com.lantechbd.onemate.engine

// v0.1.307: a circuit made from a truth table of two or three inputs and one output. The table is reduced to a sum of
// products (the fewest terms, then the fewest letters), and the circuit is laid out as a grid of parts: a battery, a
// switch for every input, NOT gates for the letters that need them, AND gates for the terms, OR gates for the sum, a
// resistor and an LED. The parts are joined by net tags (the same number = one wire), so there are no wires to cross.
// A Python copy of this layout (tools/truth_ref.py) was run on every function of two and three inputs.

object TruthCircuit {
    /** A circuit: the parts, the expression as text and the number of gates. */
    class Result(val expression: String, val parts: List<BoardPart>, val gates: Int)

    private fun covers(mask: Int, value: Int, row: Int): Boolean = (row and mask) == value

    /**
     * The terms of the reduced sum of products of [n] inputs. A term is (mask, value): the inputs it uses and whether
     * each is plain (1) or turned over (0). Input A is the top bit of the row number. Empty when the output is never 1.
     */
    fun minimize(n: Int, outputs: BooleanArray): List<Pair<Int, Int>> {
        val rows = 1 shl n
        val valid = ArrayList<Pair<Int, Int>>()
        for (mask in 0 until rows) {
            var sub = mask
            while (true) {
                var any = false
                var ok = true
                for (r in 0 until rows) if (covers(mask, sub, r)) { any = true; if (!outputs[r]) ok = false }
                if (any && ok) valid.add(mask to sub)
                if (sub == 0) break
                sub = (sub - 1) and mask
            }
        }
        // A term is prime when no other valid term contains it
        val primes = valid.filter { small ->
            valid.none { big -> big != small && (big.first and small.first) == big.first && (small.second and big.first) == big.second }
        }
        val ones = (0 until rows).filter { outputs[it] }
        if (ones.isEmpty() || primes.isEmpty()) return emptyList()
        var best: List<Pair<Int, Int>>? = null
        var bestLetters = 0
        for (size in 1..primes.size) {
            for (set in 1 until (1 shl primes.size)) {
                if (Integer.bitCount(set) != size) continue
                val pick = primes.filterIndexed { i, _ -> (set shr i) and 1 == 1 }
                if (ones.all { r -> pick.any { covers(it.first, it.second, r) } }) {
                    val letters = pick.sumOf { Integer.bitCount(it.first) }
                    if (best == null || letters < bestLetters) { best = pick; bestLetters = letters }
                }
            }
            if (best != null) break
        }
        return best ?: emptyList()
    }

    private fun letter(k: Int): String = "ABC"[k].toString()

    /** The expression, for example "F = A·B' + C". */
    fun expression(n: Int, outputs: BooleanArray): String {
        val ones = outputs.count { it }
        if (ones == 0) return "F = 0"
        if (ones == outputs.size) return "F = 1"
        return "F = " + minimize(n, outputs).joinToString(" + ") { (mask, value) ->
            (0 until n).filter { k -> mask and (1 shl (n - 1 - k)) != 0 }.joinToString("·") { k -> letter(k) + (if (value and (1 shl (n - 1 - k)) != 0) "" else "'") }
        }
    }

    /** The circuit for the table, or null when the output is always 0 or always 1. [ox] and [oy] move the whole layout. */
    fun build(n: Int, outputs: BooleanArray, ox: Int = 1, oy: Int = 1): Result? {
        val ones = outputs.count { it }
        if (ones == 0 || ones == outputs.size) return null
        val terms = minimize(n, outputs)
        if (terms.isEmpty()) return null
        val parts = ArrayList<BoardPart>()
        fun add(kind: BoardKind, x: Int, y: Int, rot: Int = 0, first: Double = kind.first) {
            parts.add(BoardPart(parts.size + 1, kind, x + ox, y + oy, rot, first, kind.second))
        }
        fun tag(x: Int, y: Int, net: Int) = add(BoardKind.NETTAG, x, y, 0, net.toDouble())
        val plus = 1
        val minus = 2
        add(BoardKind.BATTERY, 2, 2, 1); tag(2, 2, plus); tag(2, 4, minus)
        val varNet = IntArray(n) { 10 + it }
        val compNet = IntArray(n) { 20 + it }
        for (k in 0 until n) {
            val y = 2 + 4 * k
            add(BoardKind.SWITCH, 6, y); tag(6, y, plus); tag(8, y, varNet[k])
        }
        val need = (0 until n).filter { k ->
            val bit = 1 shl (n - 1 - k)
            terms.any { (mask, value) -> mask and bit != 0 && value and bit == 0 }
        }
        need.forEachIndexed { j, k ->
            val y = 2 + 4 * j
            add(BoardKind.NOT, 12, y); tag(12, y, varNet[k]); tag(14, y, compNet[k])
        }
        var next = 30
        var gates = need.size
        val rowOf = IntArray(2)
        fun gate2(kind: BoardKind, col: Int, slot: Int, a: Int, b: Int): Int {
            val y = 2 + 4 * rowOf[slot]
            rowOf[slot] += 1
            add(kind, col, y)
            val out = next
            next += 1
            tag(col, y, a); tag(col, y + 2, b); tag(col + 3, y + 1, out)
            gates += 1
            return out
        }
        val termNets = ArrayList<Int>()
        for ((mask, value) in terms) {
            val lits = ArrayList<Int>()
            for (k in 0 until n) {
                val bit = 1 shl (n - 1 - k)
                if (mask and bit != 0) lits.add(if (value and bit != 0) varNet[k] else compNet[k])
            }
            var net = lits[0]
            for (i in 1 until lits.size) net = gate2(BoardKind.AND, 18, 0, net, lits[i])
            termNets.add(net)
        }
        var result = termNets[0]
        for (i in 1 until termNets.size) result = gate2(BoardKind.OR, 24, 1, result, termNets[i])
        add(BoardKind.RESISTOR, 28, 2); tag(28, 2, result)
        add(BoardKind.LED, 30, 2, 1); tag(30, 4, minus)
        return Result(expression(n, outputs), parts, gates)
    }
}
