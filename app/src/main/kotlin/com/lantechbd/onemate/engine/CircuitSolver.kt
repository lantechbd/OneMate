package com.lantechbd.onemate.engine

import kotlin.math.abs

// v0.1.288: the circuit board of the Electronics page. A board is a list of two-pin parts and wires on a grid; the
// solver finds the steady DC state (node voltages by nodal analysis) for any wiring, so nothing is looked up from
// ready-made cases.

/** The kinds of parts of the board. [code] is what is saved; [first] and [second] are the default values. */
enum class BoardKind(val code: String, val first: Double, val second: Double, val gate: Int = 0) {
    BATTERY("bat", 9.0, 0.1),      // volts, inner resistance in ohm
    RESISTOR("res", 470.0, 0.25),  // ohm, rating in watt
    LED("led", 2.0, 20.0),         // forward voltage, rated current in mA
    LAMP("lamp", 6.0, 1.8),        // rated volts, rated watts
    SWITCH("sw", 0.0, 0.0),
    CAPACITOR("cap", 100.0, 0.0),  // microfarad
    INDUCTOR("ind", 10.0, 0.0),    // millihenry
    MOTOR("mot", 9.0, 100.0),      // rated volts, rated current in mA
    BUZZER("buz", 5.0, 25.0),      // rated volts, rated current in mA
    // v0.1.306: sensors; each is a resistance that follows what it feels (steady DC models, not data sheets)
    POT("pot", 10000.0, 50.0),         // two-pin pot (rheostat): ohm in all, position in percent
    LDR("ldr", 100000.0, 50.0),        // light sensor: ohm in the dark, light in percent
    THERMISTOR("ntc", 10000.0, 25.0),  // NTC: ohm at 25 C, temperature in C (B = 3950)
    // v0.1.314: a clock (the output of a 555 in astable mode): a square wave between pin A (out) and pin B (ground); frequency in Hz, high time in percent
    CLOCK("clk", 2.0, 50.0),
    // v0.1.291: logic. [gate] is the number of inputs of a gate. They work from the first battery of the board, or,
    // without a battery, from the 5 V of the first controller board.
    NOT("not", 0.0, 0.0, 1),
    AND("and", 0.0, 0.0, 2),
    OR("or", 0.0, 0.0, 2),
    NAND("nand", 0.0, 0.0, 2),
    NOR("nor", 0.0, 0.0, 2),
    XOR("xor", 0.0, 0.0, 2),
    // v0.1.314: a D flip-flop with the pins D, CK, Q (the same block shape as a gate with two inputs); Q is kept by the caller (see [CircuitSolver.solve])
    DFF("dff", 0.0, 0.0, 2),
    GROUND("gnd", 0.0, 0.0),       // v0.1.292: a ground mark with one pin; all ground marks of a board are one point
    NETTAG("tag", 1.0, 0.0),       // v0.1.307: a net tag with one pin; all tags with the same number ([first]) are one point, as if a wire joined them
    CONTROLLER("mcu", 0.0, 0.0);   // a small controller board with its own 5 V and four output pins

    /** A part drawn as a block with more than two pins. */
    val block: Boolean get() = gate == 2 || this == CONTROLLER
    /** How many grid steps the pins of the part reach to the right and down from its first pin (rot 0). */
    val spanX: Int get() = if (this == CONTROLLER) 4 else if (gate == 2) 3 else if (this == GROUND || this == NETTAG) 0 else 2
    val spanY: Int get() = if (this == CONTROLLER) 3 else if (gate == 2) 2 else 0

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
    /** v0.1.291: the steps of a controller board, see [BoardProgram]. */
    val program: String = "",
) {
    /**
     * All pins of the part. Two-pin parts: A, B (a NOT gate: input, output). Two-input gates: input A, input B, output.
     * Controller board: 5 V, ground, D1, D2, D3, D4. Blocks are not turned. A ground mark has one pin.
     */
    val pins: List<Pair<Int, Int>> get() = when {
        kind == BoardKind.CONTROLLER -> listOf(x to y, x to y + 3, x + 4 to y, x + 4 to y + 1, x + 4 to y + 2, x + 4 to y + 3)
        kind.gate == 2 -> listOf(x to y, x to y + 2, x + 3 to y + 1)
        kind == BoardKind.GROUND || kind == BoardKind.NETTAG -> listOf(x to y)
        else -> listOf(x to y, bx to by)
    }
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
    /** v0.1.291: the current each output pin of a controller board gives, by the id of the board; true when the gates did not come to rest. */
    val pinAmps: Map<Int, List<Double>> = emptyMap(), val unstable: Boolean = false, val logicVolts: Double = 0.0,
    /** v0.1.290: the voltage of every grid point that has a pin or a wire end, by the key y x 1000 + x, and the group it belongs to. Voltages can only be compared inside one group. */
    val nodeVolts: Map<Int, Double> = emptyMap(), val nodeGroup: Map<Int, Int> = emptyMap(),
    /** v0.1.314: what the pins D and CK of every flip-flop read (true = 1), by part id. */
    val ffInputs: Map<Int, Pair<Boolean, Boolean>> = emptyMap(),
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

    /** The B value of the NTC thermistor model. */
    private const val NTC_B = 3950.0

    /** The resistance a lamp, a motor, a buzzer or a sensor is taken as, from its rated values or from what it feels. */
    fun loadOhm(part: BoardPart): Double = when (part.kind) {
        BoardKind.POT -> part.first * part.second.coerceIn(0.0, 100.0) / 100.0
        // Full light takes the resistance down to a thousandth of the dark value, on a log scale
        BoardKind.LDR -> part.first * Math.pow(10.0, -3.0 * part.second.coerceIn(0.0, 100.0) / 100.0)
        BoardKind.THERMISTOR -> { val kelvin = part.second + 273.15; if (kelvin <= 1.0) 1e9 else part.first * Math.exp(NTC_B * (1.0 / kelvin - 1.0 / 298.15)) }
        BoardKind.LAMP -> if (part.second > 0.0) part.first * part.first / part.second else 1e9
        BoardKind.MOTOR, BoardKind.BUZZER -> if (part.second > 0.0) part.first / (part.second / 1000.0) else 1e9
        else -> part.first
    }

    private fun ledKnee(part: BoardPart): Double = part.first - part.second / 1000.0 * LED_OHM

    /** One branch: the current from [a] to [b] is g x (Va - Vb) - j. */
    private class Branch(val a: Int, val b: Int, val g: Double, val j: Double)

    /** A logic output and a pin of the controller board give their voltage through this many ohm. */
    private const val GATE_OHM = 50.0
    private const val PIN_OHM = 25.0
    const val CONTROLLER_VOLTS = 5.0

    private fun gateOut(kind: BoardKind, a: Boolean, b: Boolean): Boolean = when (kind) {
        BoardKind.NOT -> !a
        BoardKind.AND -> a && b
        BoardKind.OR -> a || b
        BoardKind.NAND -> !(a && b)
        BoardKind.NOR -> !(a || b)
        BoardKind.XOR -> a != b
        else -> false
    }

    /**
     * [pinHigh] gives, by the id of a controller board, which of its four output pins are high at this moment.
     */
    fun solve(parts: List<BoardPart>, wires: List<BoardWire>, pinHigh: Map<Int, BooleanArray> = emptyMap()): BoardState {
        // Every grid point with a pin or a wire end is a node
        val index = HashMap<Int, Int>()
        fun node(x: Int, y: Int): Int = index.getOrPut(y * 1000 + x) { index.size }
        val pins = parts.map { p -> IntArray(p.pins.size) { k -> node(p.pins[k].first, p.pins[k].second) } }
        val wireA = IntArray(wires.size)
        val wireB = IntArray(wires.size)
        wires.forEachIndexed { i, w -> wireA[i] = node(w.ax, w.ay); wireB[i] = node(w.bx, w.by) }
        val n = index.size
        if (n == 0) return BoardState(emptyMap(), emptyList())

        // What the gates work from: the first battery (its minus is their zero), else the first controller board
        val battery = parts.indexOfFirst { it.kind == BoardKind.BATTERY }
        val board = parts.indexOfFirst { it.kind == BoardKind.CONTROLLER }
        // v0.1.292: with a ground mark on the board, that point is their zero
        val ground = parts.indexOfFirst { it.kind == BoardKind.GROUND }
        val ref = if (ground >= 0) pins[ground][0] else if (battery >= 0) pins[battery][1] else if (board >= 0) pins[board][1] else -1
        val high = if (battery >= 0) parts[battery].first else if (board >= 0) CONTROLLER_VOLTS else 0.0

        // Nodes joined by anything form a group; one node of each group is the zero of that group
        val parent = IntArray(n) { it }
        fun find(i: Int): Int { var r = i; while (parent[r] != r) r = parent[r]; var c = i; while (parent[c] != r) { val next = parent[c]; parent[c] = r; c = next }; return r }
        parts.forEachIndexed { i, p ->
            for (k in 1 until pins[i].size) parent[find(pins[i][k])] = find(pins[i][0])
            if (p.kind.gate > 0 && ref >= 0) parent[find(pins[i][0])] = find(ref)
        }
        val grounds = parts.indices.filter { parts[it].kind == BoardKind.GROUND }
        for (k in 1 until grounds.size) parent[find(pins[grounds[k]][0])] = find(pins[grounds[0]][0])
        // v0.1.307: net tags with the same number are one point
        val tagNodes = HashMap<Int, ArrayList<Int>>()
        parts.forEachIndexed { i, p -> if (p.kind == BoardKind.NETTAG) tagNodes.getOrPut(Math.round(p.first).toInt()) { ArrayList() }.add(pins[i][0]) }
        for (group in tagNodes.values) for (k in 1 until group.size) parent[find(group[k])] = find(group[0])
        for (i in wires.indices) parent[find(wireA[i])] = find(wireB[i])
        val zero = BooleanArray(n) { find(it) == it }

        val on = BooleanArray(parts.size)   // LED conducts, or the output of a gate is high
        // A flip-flop gives what it kept: [pinHigh] holds its Q as one value, by part id
        parts.forEachIndexed { i, p -> if (p.kind == BoardKind.DFF) on[i] = pinHigh[p.id]?.getOrNull(0) == true }
        val start = IntArray(parts.size)    // the first branch of every part
        var volt = DoubleArray(n)
        var branches: List<Branch> = emptyList()
        var wireStart = 0
        var unstable = false
        for (round in 0 until 40) {
            val list = ArrayList<Branch>(parts.size + wires.size)
            parts.forEachIndexed { i, p ->
                val a = pins[i][0]
                val b = if (pins[i].size > 1) pins[i][1] else a
                start[i] = list.size
                when {
                    // A ground mark has no branch of its own; this empty one keeps the count
                    p.kind == BoardKind.GROUND || p.kind == BoardKind.NETTAG -> list.add(Branch(a, a, 0.0, 0.0))
                    p.kind == BoardKind.CONTROLLER -> {
                        // Its own 5 V, then the four output pins, all against its ground pin
                        list.add(Branch(a, b, 1.0 / 0.2, CONTROLLER_VOLTS / 0.2))
                        val states = pinHigh[p.id]
                        for (k in 0 until 4) {
                            val up = states != null && k < states.size && states[k]
                            list.add(Branch(pins[i][2 + k], b, 1.0 / PIN_OHM, if (up) CONTROLLER_VOLTS / PIN_OHM else 0.0))
                        }
                    }
                    p.kind.gate > 0 -> {
                        // The output first, then the inputs, which take almost nothing
                        val out = pins[i][pins[i].size - 1]
                        if (ref >= 0) {
                            list.add(Branch(out, ref, 1.0 / GATE_OHM, if (on[i]) high / GATE_OHM else 0.0))
                            for (k in 0 until pins[i].size - 1) list.add(Branch(pins[i][k], ref, LEAK, 0.0))
                        } else {
                            list.add(Branch(out, pins[i][0], LEAK, 0.0))
                        }
                    }
                    else -> list.add(when (p.kind) {
                        BoardKind.BATTERY -> { val g = 1.0 / p.second.coerceAtLeast(0.001); Branch(a, b, g, g * p.first) }
                        // A clock gives the supply voltage of the board (5 V without a supply) through 50 ohm while it is high
                        BoardKind.CLOCK -> { val g = 1.0 / GATE_OHM; val up = pinHigh[p.id]?.getOrNull(0) == true; Branch(a, b, g, if (up) g * (if (high > 0.0) high else CONTROLLER_VOLTS) else 0.0) }
                        BoardKind.SWITCH -> Branch(a, b, if (p.closed) 1.0 / WIRE_OHM else LEAK, 0.0)
                        BoardKind.CAPACITOR -> Branch(a, b, LEAK, 0.0)
                        BoardKind.INDUCTOR -> Branch(a, b, 1.0 / WIRE_OHM, 0.0)
                        BoardKind.LED -> if (on[i]) Branch(a, b, 1.0 / LED_OHM, ledKnee(p) / LED_OHM) else Branch(a, b, LEAK, 0.0)
                        else -> Branch(a, b, 1.0 / loadOhm(p).coerceAtLeast(WIRE_OHM), 0.0)
                    })
                }
            }
            // All ground marks are one point
            for (k in 1 until grounds.size) list.add(Branch(pins[grounds[k - 1]][0], pins[grounds[k]][0], 1.0 / WIRE_OHM, 0.0))
            for (group in tagNodes.values) for (k in 1 until group.size) list.add(Branch(group[k - 1], group[k], 1.0 / WIRE_OHM, 0.0))
            wireStart = list.size
            wires.forEachIndexed { i, _ -> list.add(Branch(wireA[i], wireB[i], 1.0 / WIRE_OHM, 0.0)) }
            branches = list
            volt = nodeVolts(n, list, zero)
            // An LED conducts when the voltage over it passes its knee, and stops when its current would turn back.
            // A gate reads an input as 1 above half of its supply.
            var changed = false
            parts.forEachIndexed { i, p ->
                if (p.kind == BoardKind.LED) {
                    val v = volt[pins[i][0]] - volt[pins[i][1]]
                    val next = v > ledKnee(p) + 1e-9
                    if (next != on[i]) { on[i] = next; changed = true }
                } else if (p.kind.gate > 0 && ref >= 0 && p.kind != BoardKind.DFF) {
                    val inA = volt[pins[i][0]] - volt[ref] > high / 2
                    val inB = if (p.kind.gate == 2) volt[pins[i][1]] - volt[ref] > high / 2 else false
                    val next = gateOut(p.kind, inA, inB)
                    if (next != on[i]) { on[i] = next; changed = true }
                }
            }
            unstable = changed
            if (!changed) break
        }

        val states = HashMap<Int, PartState>()
        val pinAmps = HashMap<Int, List<Double>>()
        parts.forEachIndexed { i, p ->
            val br = branches[start[i]]
            val v = volt[br.a] - volt[br.b]
            when {
                // A gate and the controller board give current: shown as what leaves the output
                p.kind.gate > 0 -> states[p.id] = PartState(v, br.j - br.g * v, on[i] && ref >= 0)
                p.kind == BoardKind.CONTROLLER -> {
                    val each = (1..4).map { k -> val d = branches[start[i] + k]; d.j - d.g * (volt[d.a] - volt[d.b]) }
                    pinAmps[p.id] = each
                    states[p.id] = PartState(v, (br.j - br.g * v) + each.sum(), true)
                }
                p.kind == BoardKind.CLOCK -> states[p.id] = PartState(v, br.g * v - br.j, pinHigh[p.id]?.getOrNull(0) == true)
                else -> states[p.id] = PartState(v, br.g * v - br.j, on[i])
            }
        }
        val wireAmps = wires.indices.map { i -> val br = branches[wireStart + i]; br.g * (volt[br.a] - volt[br.b]) }
        val nodeVolts = HashMap<Int, Double>()
        val nodeGroup = HashMap<Int, Int>()
        for ((key, i) in index) { nodeVolts[key] = volt[i]; nodeGroup[key] = find(i) }
        val ffInputs = HashMap<Int, Pair<Boolean, Boolean>>()
        if (ref >= 0) parts.forEachIndexed { i, p ->
            if (p.kind == BoardKind.DFF) ffInputs[p.id] = (volt[pins[i][0]] - volt[ref] > high / 2) to (volt[pins[i][1]] - volt[ref] > high / 2)
        }
        return BoardState(states, wireAmps, pinAmps, unstable, high, nodeVolts, nodeGroup, ffInputs)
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

/**
 * v0.1.291: the program of a controller board: steps that follow each other and start again. A step is written as
 * four letters for the pins D1 to D4 (1 = high, 0 = low), a colon and the time in milliseconds; steps are joined
 * by semicolons, as in "1000:300;0100:300".
 */
object BoardProgram {
    const val SAMPLE = "1000:300;0100:300;0010:300;0001:300"

    class Step(val high: BooleanArray, val ms: Int)

    fun parse(text: String): List<Step> = text.split(';').mapNotNull { part ->
        val f = part.trim().split(':')
        if (f.size != 2 || f[0].length != 4) null else {
            val ms = f[1].toIntOrNull()
            if (ms == null) null else Step(BooleanArray(4) { f[0][it] == '1' }, ms.coerceIn(10, 600000))
        }
    }

    fun text(steps: List<Step>): String = steps.joinToString(";") { s -> s.high.joinToString("") { if (it) "1" else "0" } + ":" + s.ms }

    /** The pins at the time [ms] since the start; all low without steps. */
    fun at(steps: List<Step>, ms: Long): BooleanArray {
        val whole = steps.sumOf { it.ms.toLong() }
        if (steps.isEmpty() || whole <= 0) return BooleanArray(4)
        var t = ms % whole
        for (s in steps) { if (t < s.ms) return s.high; t -= s.ms }
        return steps.last().high
    }

    /** The same program as a sketch for an Uno-type board; D1 to D4 are its pins 2 to 5. */
    fun code(steps: List<Step>): String {
        val out = StringBuilder()
        out.append("// D1, D2, D3, D4 of the board in the app = pins 2, 3, 4, 5\n")
        out.append("const int PINS[4] = {2, 3, 4, 5};\n\n")
        out.append("void setup() {\n  for (int i = 0; i < 4; i++) pinMode(PINS[i], OUTPUT);\n}\n\n")
        out.append("void loop() {\n")
        for (s in steps) {
            for (k in 0 until 4) out.append("  digitalWrite(PINS[").append(k).append("], ").append(if (s.high[k]) "HIGH" else "LOW").append(");\n")
            out.append("  delay(").append(s.ms).append(");\n")
        }
        out.append("}\n")
        return out.toString()
    }
}
