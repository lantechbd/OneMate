package com.lantechbd.onemate.engine

import kotlin.math.abs

// v0.1.288: the circuit board of the Electronics page. A board is a list of two-pin parts and wires on a grid; the
// solver finds the steady DC state (node voltages by nodal analysis) for any wiring, so nothing is looked up from
// ready-made cases.

/** The kinds of parts of the board. [code] is what is saved; [first] and [second] are the default values. */
enum class BoardKind(val code: String, val first: Double, val second: Double) {
    BATTERY("bat", 9.0, 0.1),      // volts, inner resistance in ohm
    RESISTOR("res", 470.0, 0.25),  // ohm, rating in watt
    LED("led", 2.0, 20.0),         // forward voltage, rated current in mA
    LAMP("lamp", 6.0, 1.8),        // rated volts, rated watts
    SWITCH("sw", 0.0, 0.0),
    CAPACITOR("cap", 100.0, 0.0),  // microfarad
    INDUCTOR("ind", 10.0, 0.0),    // millihenry
    MOTOR("mot", 9.0, 100.0),      // rated volts, rated current in mA
    BUZZER("buz", 5.0, 25.0);      // rated volts, rated current in mA

    companion object {
        fun of(code: String): BoardKind? = entries.firstOrNull { it.code == code }
    }
}

/**
 * A part on the board. Pin A stands on the grid point ([x], [y]); pin B is two grid steps away in the direction of
 * [rot] (0 right, 1 down, 2 left, 3 up). Pin A is the plus of a battery and the anode of an LED.
 */
data class BoardPart(
    val id: Int, val kind: BoardKind, val x: Int, val y: Int, val rot: Int = 0,
    val first: Double = kind.first, val second: Double = kind.second, val closed: Boolean = false,
) {
    val bx: Int get() = x + when (rot) { 0 -> 2; 2 -> -2; else -> 0 }
    val by: Int get() = y + when (rot) { 1 -> 2; 3 -> -2; else -> 0 }
}

/** A wire between two grid points. */
data class BoardWire(val ax: Int, val ay: Int, val bx: Int, val by: Int)

/** What the solver found for one part: volts from pin A to pin B, amperes from pin A to pin B through the part. */
data class PartState(val volts: Double, val amps: Double, val lit: Boolean = false) {
    val watts: Double get() = abs(volts * amps)
}

/** The state of the whole board. [wireAmps] runs from end A to end B of each wire, in the order of the wires. */
data class BoardState(
    val parts: Map<Int, PartState>, val wireAmps: List<Double>,
    /** v0.1.290: the voltage of every grid point that has a pin or a wire end, by the key y x 1000 + x, and the group it belongs to. Voltages can only be compared inside one group. */
    val nodeVolts: Map<Int, Double> = emptyMap(), val nodeGroup: Map<Int, Int> = emptyMap(),
) {
    /** The voltage of the point ([x], [y]) against the point ([refX], [refY]), or null when the two are not joined by anything. */
    fun voltsAt(x: Int, y: Int, refX: Int, refY: Int): Double? {
        val a = y * 1000 + x
        val b = refY * 1000 + refX
        val va = nodeVolts[a] ?: return null
        val vb = nodeVolts[b] ?: return null
        return if (nodeGroup[a] == nodeGroup[b]) va - vb else null
    }
}

object CircuitSolver {
    /** A wire, a closed switch and an inductor (steady DC) are taken as this small resistance. */
    private const val WIRE_OHM = 0.001
    /** An open switch, a capacitor (steady DC) and an LED that does not conduct leak this little (1 gigaohm). */
    private const val LEAK = 1e-9
    /** The slope of a conducting LED in ohm; its knee is set so that it drops exactly its forward voltage at its rated current. */
    private const val LED_OHM = 8.0

    /** The resistance a lamp, a motor or a buzzer is taken as, from its rated values. */
    fun loadOhm(part: BoardPart): Double = when (part.kind) {
        BoardKind.LAMP -> if (part.second > 0.0) part.first * part.first / part.second else 1e9
        BoardKind.MOTOR, BoardKind.BUZZER -> if (part.second > 0.0) part.first / (part.second / 1000.0) else 1e9
        else -> part.first
    }

    private fun ledKnee(part: BoardPart): Double = part.first - part.second / 1000.0 * LED_OHM

    /** One branch: the current from [a] to [b] is g x (Va - Vb) - j. */
    private class Branch(val a: Int, val b: Int, val g: Double, val j: Double)

    fun solve(parts: List<BoardPart>, wires: List<BoardWire>): BoardState {
        // Every grid point with a pin or a wire end is a node
        val index = HashMap<Int, Int>()
        fun node(x: Int, y: Int): Int = index.getOrPut(y * 1000 + x) { index.size }
        val pinA = IntArray(parts.size)
        val pinB = IntArray(parts.size)
        parts.forEachIndexed { i, p -> pinA[i] = node(p.x, p.y); pinB[i] = node(p.bx, p.by) }
        val wireA = IntArray(wires.size)
        val wireB = IntArray(wires.size)
        wires.forEachIndexed { i, w -> wireA[i] = node(w.ax, w.ay); wireB[i] = node(w.bx, w.by) }
        val n = index.size
        if (n == 0) return BoardState(emptyMap(), emptyList())

        // Nodes joined by anything form a group; one node of each group is the zero of that group
        val parent = IntArray(n) { it }
        fun find(i: Int): Int { var r = i; while (parent[r] != r) r = parent[r]; var c = i; while (parent[c] != r) { val next = parent[c]; parent[c] = r; c = next }; return r }
        for (i in parts.indices) parent[find(pinA[i])] = find(pinB[i])
        for (i in wires.indices) parent[find(wireA[i])] = find(wireB[i])
        val zero = BooleanArray(n) { find(it) == it }

        val on = BooleanArray(parts.size)
        var volt = DoubleArray(n)
        var branches: List<Branch> = emptyList()
        for (round in 0 until 40) {
            val list = ArrayList<Branch>(parts.size + wires.size)
            parts.forEachIndexed { i, p ->
                val a = pinA[i]
                val b = pinB[i]
                list.add(when (p.kind) {
                    BoardKind.BATTERY -> { val g = 1.0 / p.second.coerceAtLeast(0.001); Branch(a, b, g, g * p.first) }
                    BoardKind.RESISTOR, BoardKind.LAMP, BoardKind.MOTOR, BoardKind.BUZZER -> Branch(a, b, 1.0 / loadOhm(p).coerceAtLeast(WIRE_OHM), 0.0)
                    BoardKind.SWITCH -> Branch(a, b, if (p.closed) 1.0 / WIRE_OHM else LEAK, 0.0)
                    BoardKind.CAPACITOR -> Branch(a, b, LEAK, 0.0)
                    BoardKind.INDUCTOR -> Branch(a, b, 1.0 / WIRE_OHM, 0.0)
                    BoardKind.LED -> if (on[i]) Branch(a, b, 1.0 / LED_OHM, ledKnee(p) / LED_OHM) else Branch(a, b, LEAK, 0.0)
                })
            }
            wires.forEachIndexed { i, _ -> list.add(Branch(wireA[i], wireB[i], 1.0 / WIRE_OHM, 0.0)) }
            branches = list
            volt = nodeVolts(n, list, zero)
            // An LED conducts when the voltage over it passes its knee, and stops when its current would turn back
            var changed = false
            parts.forEachIndexed { i, p ->
                if (p.kind == BoardKind.LED) {
                    val v = volt[pinA[i]] - volt[pinB[i]]
                    val next = v > ledKnee(p) + 1e-9
                    if (next != on[i]) { on[i] = next; changed = true }
                }
            }
            if (!changed) break
        }

        val states = HashMap<Int, PartState>()
        parts.forEachIndexed { i, p ->
            val br = branches[i]
            val v = volt[br.a] - volt[br.b]
            states[p.id] = PartState(v, br.g * v - br.j, on[i])
        }
        val wireAmps = wires.indices.map { i -> val br = branches[parts.size + i]; br.g * (volt[br.a] - volt[br.b]) }
        val nodeVolts = HashMap<Int, Double>()
        val nodeGroup = HashMap<Int, Int>()
        for ((key, i) in index) { nodeVolts[key] = volt[i]; nodeGroup[key] = find(i) }
        return BoardState(states, wireAmps, nodeVolts, nodeGroup)
    }

    /** Node voltages: the sum of the currents that leave every node is zero. Solved by elimination with row exchange. */
    private fun nodeVolts(n: Int, branches: List<Branch>, zero: BooleanArray): DoubleArray {
        val m = Array(n) { DoubleArray(n + 1) }
        for (br in branches) {
            if (br.a == br.b) continue
            m[br.a][br.a] += br.g; m[br.b][br.b] += br.g
            m[br.a][br.b] -= br.g; m[br.b][br.a] -= br.g
            m[br.a][n] += br.j; m[br.b][n] -= br.j
        }
        for (i in 0 until n) if (zero[i]) {
            for (k in 0..n) m[i][k] = 0.0
            for (k in 0 until n) m[k][i] = 0.0
            m[i][i] = 1.0
        }
        for (col in 0 until n) {
            var best = col
            for (r in col + 1 until n) if (abs(m[r][col]) > abs(m[best][col])) best = r
            if (abs(m[best][col]) < 1e-300) continue
            if (best != col) { val t = m[best]; m[best] = m[col]; m[col] = t }
            val pivot = m[col][col]
            for (r in col + 1 until n) {
                val f = m[r][col] / pivot
                if (f == 0.0) continue
                for (k in col..n) m[r][k] -= f * m[col][k]
            }
        }
        val x = DoubleArray(n)
        for (i in n - 1 downTo 0) {
            var s = m[i][n]
            for (k in i + 1 until n) s -= m[i][k] * x[k]
            x[i] = if (abs(m[i][i]) < 1e-300) 0.0 else s / m[i][i]
        }
        return x
    }
}
