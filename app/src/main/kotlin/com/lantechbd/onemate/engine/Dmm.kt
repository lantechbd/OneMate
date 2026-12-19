package com.lantechbd.onemate.engine

import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

// v0.1.354: a digital multimeter for the board of the Electronics page. Two probes stand on two grid points; every
// reading is found by solving the board again with what the meter would really be: a 10 Mohm input for volts, a shunt
// for amperes (with a fuse), a small test source for ohms, continuity and the diode test. Nothing is looked up.

object Dmm {
    /** The positions of the dial. */
    enum class Fn { VDC, VAC, MVDC, ADC, AAC, MADC, MAAC, OHM, CONT, DIODE, CAP, HZ, DUTY, TEMP }

    /** The jack the red lead is in: 0 = V/Ω, 1 = mA (with its fuse), 2 = 10 A (with its fuse). */
    const val JACK_V = 0
    const val JACK_MA = 1
    const val JACK_A = 2

    // The model of a typical handheld meter; these numbers are the simulation's choices, not a particular data sheet
    const val INPUT_OHM = 1e7
    const val SHUNT_MA_OHM = 1.0
    const val SHUNT_A_OHM = 0.01
    const val FUSE_MA = 1.0
    const val FUSE_A = 10.0
    const val OHM_TEST_VOLTS = 0.4
    const val OHM_TEST_SOURCE = 1000.0
    const val DIODE_TEST_VOLTS = 3.0
    const val DIODE_TEST_SOURCE = 2000.0
    const val BEEP_BELOW_OHM = 50.0

    /** Notes the screen shows under the reading (the screen turns each into a sentence). */
    const val N_NONE = 0
    const val N_NO_PROBE = 1          // a probe is not on a wire or a pin
    const val N_SHORT = 2             // a voltage position with the red lead in a current jack: the circuit is shorted through the meter
    const val N_JACK = 3              // a current position, red lead not in the right jack: no current flows through the meter
    const val N_FUSE_OPEN = 4         // the fuse of this jack was blown before
    const val N_FUSE_BLOWN = 5        // the fuse blew just now
    const val N_FLOATING = 6          // the two probes touch parts that are not joined
    const val N_AC_ON_DC = 7          // an AC position on a DC circuit: only the steady value is modelled, so no AC part
    const val N_DC_ON_AC = 8          // a DC position on an AC circuit: a sine has no DC part
    const val N_NO_CAP = 9
    const val N_NO_SENSOR = 10
    const val N_NO_SIGNAL = 11
    const val N_OPEN = 12             // over range or open

    /** One range of the meter: [full] is the largest value it shows (in the base unit); the shown number is value x [scale]. */
    class Range(val full: Double, val unit: String, val scale: Double, val decimals: Int)

    fun ranges(fn: Fn): List<Range> = when (fn) {
        Fn.VDC -> listOf(Range(0.6, "mV", 1e3, 1), Range(6.0, "V", 1.0, 3), Range(60.0, "V", 1.0, 2), Range(600.0, "V", 1.0, 1), Range(1000.0, "V", 1.0, 0))
        Fn.MVDC -> listOf(Range(0.06, "mV", 1e3, 2), Range(0.6, "mV", 1e3, 1))
        Fn.VAC -> listOf(Range(0.6, "mV", 1e3, 1), Range(6.0, "V", 1.0, 3), Range(60.0, "V", 1.0, 2), Range(600.0, "V", 1.0, 1), Range(750.0, "V", 1.0, 0))
        Fn.ADC, Fn.AAC -> listOf(Range(6.0, "A", 1.0, 3), Range(10.0, "A", 1.0, 2))
        Fn.MADC, Fn.MAAC -> listOf(Range(600e-6, "µA", 1e6, 1), Range(6e-3, "mA", 1e3, 3), Range(60e-3, "mA", 1e3, 2), Range(0.6, "mA", 1e3, 1))
        Fn.OHM -> listOf(Range(600.0, "Ω", 1.0, 1), Range(6e3, "kΩ", 1e-3, 3), Range(60e3, "kΩ", 1e-3, 2), Range(600e3, "kΩ", 1e-3, 1), Range(6e6, "MΩ", 1e-6, 3), Range(60e6, "MΩ", 1e-6, 2))
        Fn.CONT -> listOf(Range(600.0, "Ω", 1.0, 1))
        Fn.DIODE -> listOf(Range(3.0, "V", 1.0, 3))
        Fn.CAP -> listOf(Range(6e-9, "nF", 1e9, 3), Range(60e-9, "nF", 1e9, 2), Range(600e-9, "nF", 1e9, 1), Range(6e-6, "µF", 1e6, 3), Range(60e-6, "µF", 1e6, 2), Range(600e-6, "µF", 1e6, 1), Range(6e-3, "mF", 1e3, 3), Range(60e-3, "mF", 1e3, 2))
        Fn.HZ -> listOf(Range(6.0, "Hz", 1.0, 3), Range(60.0, "Hz", 1.0, 2), Range(600.0, "Hz", 1.0, 1), Range(6e3, "kHz", 1e-3, 3), Range(60e3, "kHz", 1e-3, 2), Range(600e3, "kHz", 1e-3, 1), Range(6e6, "MHz", 1e-6, 3), Range(60e6, "MHz", 1e-6, 2))
        Fn.DUTY -> listOf(Range(100.0, "%", 1.0, 1))
        Fn.TEMP -> listOf(Range(1000.0, "°C", 1.0, 1))
    }

    /** The jack a position needs. */
    fun jackOf(fn: Fn): Int = when (fn) { Fn.ADC, Fn.AAC -> JACK_A; Fn.MADC, Fn.MAAC -> JACK_MA; else -> JACK_V }

    /** What a reading is: [value] in the base unit (volt, ampere, ohm, farad, hertz, percent, degree Celsius). */
    class Result(
        val value: Double, val over: Boolean = false, val blank: Boolean = false, val note: Int = N_NONE,
        val beep: Boolean = false, /** 0 none, 1 the mA fuse blew now, 2 the 10 A fuse blew now */ val blow: Int = 0,
    )

    /** What is written on the screen: [text] is the number with its sign, [unit] after it, [bar] is 0 to 1 of the range. */
    class Shown(val text: String, val unit: String, val bar: Float, val range: Int, val ranges: Int)

    /** The reading as the screen writes it. [manual] is a range index (null = auto). */
    fun show(fn: Fn, r: Result, manual: Int?, fahrenheit: Boolean = false, relative: Double = 0.0): Shown {
        val list = ranges(fn)
        if (r.blank) return Shown("- - - -", list[(manual ?: 0).coerceIn(0, list.size - 1)].unit, 0f, (manual ?: 0).coerceIn(0, list.size - 1), list.size)
        var x = r.value - relative
        if (fn == Fn.TEMP && fahrenheit) x = if (relative != 0.0) x * 1.8 else x * 1.8 + 32.0
        val shownUnit = if (fn == Fn.TEMP) (if (fahrenheit) "°F" else "°C") else null
        if (r.over) {
            val k = (manual ?: (list.size - 1)).coerceIn(0, list.size - 1)
            return Shown("OL", shownUnit ?: list[k].unit, 1f, k, list.size)
        }
        val a = abs(x)
        var k = manual?.coerceIn(0, list.size - 1) ?: list.indexOfFirst { a <= it.full }
        if (k < 0) {
            val last = list.size - 1
            return Shown("OL", shownUnit ?: list[last].unit, 1f, if (manual == null) last else k, list.size)
        }
        val rg = list[k]
        if (manual != null && a > rg.full) return Shown("OL", shownUnit ?: rg.unit, 1f, k, list.size)
        val num = String.format(Locale.US, "%." + rg.decimals + "f", a * rg.scale)
        val zero = num.all { it == '0' || it == '.' }
        val text = (if (x < 0.0 && !zero) "-" else "") + num
        val full = if (fn == Fn.TEMP && fahrenheit) 1832.0 else rg.full
        return Shown(text, shownUnit ?: rg.unit, (a / full).coerceIn(0.0, 1.0).toFloat(), k, list.size)
    }

    // ---------------------------------------------------------------------------------------------------------
    // Where the probes are

    private fun key(x: Int, y: Int) = y * 1000 + x

    /** The grid points the wire runs over, as the board draws it: an L (sideways first), a line, or a direct slanted line. */
    private fun onWire(w: BoardWire, x: Int, y: Int): Int = when {
        w.straight -> {
            val cross = (x - w.ax) * (w.by - w.ay) - (y - w.ay) * (w.bx - w.ax)
            if (cross == 0 && x in min(w.ax, w.bx)..maxOf(w.ax, w.bx) && y in min(w.ay, w.by)..maxOf(w.ay, w.by)) abs(x - w.ax) + abs(y - w.ay) else -1
        }
        y == w.ay && x in min(w.ax, w.bx)..maxOf(w.ax, w.bx) -> abs(x - w.ax)
        x == w.bx && y in min(w.ay, w.by)..maxOf(w.ay, w.by) -> abs(w.bx - w.ax) + abs(y - w.ay)
        else -> -1
    }

    /** True when the point is a pin of a part or lies on a wire. */
    fun touches(parts: List<BoardPart>, wires: List<BoardWire>, at: Pair<Int, Int>): Boolean =
        parts.any { p -> p.pins.any { it == at } } || wires.any { onWire(it, at.first, at.second) >= 0 }

    /** The wires cut at the given points, so a probe in the middle of a wire becomes a node of the circuit. */
    fun splitAt(wires: List<BoardWire>, points: List<Pair<Int, Int>>): List<BoardWire> {
        val out = ArrayList<BoardWire>()
        for (w in wires) {
            val stops = ArrayList<Pair<Int, Pair<Int, Int>>>()
            stops.add(0 to (w.ax to w.ay))
            for (pt in points) { val d = onWire(w, pt.first, pt.second); if (d > 0 && pt != (w.ax to w.ay) && pt != (w.bx to w.by)) stops.add(d to pt) }
            stops.add(onWire(w, w.bx, w.by) to (w.bx to w.by))
            stops.sortBy { it.first }
            for (i in 0 until stops.size - 1) {
                val a = stops[i].second
                val b = stops[i + 1].second
                if (a != b) out.add(BoardWire(a.first, a.second, b.first, b.second, w.straight))
            }
        }
        return out
    }

    // ---------------------------------------------------------------------------------------------------------
    // Nets, and which of them carry AC

    /** The nets of the board by the wires alone (a part is not a join), and the nets that sit on the AC side of the circuit. */
    private class Nets(val parts: List<BoardPart>, wires: List<BoardWire>) {
        val parent = HashMap<Int, Int>()
        fun find(k: Int): Int { var r = k; while ((parent[r] ?: r) != r) r = parent[r] ?: r; parent.putIfAbsent(r, r); return r }
        fun join(a: Int, b: Int) { val x = find(a); val y = find(b); if (x != y) parent[x] = y }
        fun net(pt: Pair<Int, Int>) = find(key(pt.first, pt.second))
        val ac = HashSet<Int>()

        init {
            for (w in wires) join(key(w.ax, w.ay), key(w.bx, w.by))
            for (p in parts) for (pin in p.pins) find(key(pin.first, pin.second))
            val grounds = parts.filter { it.kind == BoardKind.GROUND }
            for (k in 1 until grounds.size) join(key(grounds[k].x, grounds[k].y), key(grounds[0].x, grounds[0].y))
            val tags = parts.filter { it.kind == BoardKind.NETTAG }.groupBy { Math.round(it.first).toInt() }
            for (g in tags.values) for (k in 1 until g.size) join(key(g[k].x, g[k].y), key(g[0].x, g[0].y))
            for (p in parts) if (p.kind == BoardKind.AC) for (pin in p.pins) ac.add(find(key(pin.first, pin.second)))
            // AC goes on through the parts that carry it; a bridge, a diode, a transistor, an IC or a battery stops it
            var changed = true
            while (changed) {
                changed = false
                for (p in parts) {
                    if (!carriesAc(p.kind)) continue
                    val nets = p.pins.map { find(key(it.first, it.second)) }
                    if (nets.any { it in ac } && nets.any { it !in ac }) { ac.addAll(nets); changed = true }
                }
            }
        }

        fun carriesAc(kind: BoardKind) = when (kind) {
            BoardKind.RESISTOR, BoardKind.POT, BoardKind.POT3, BoardKind.LDR, BoardKind.THERMISTOR, BoardKind.CAPACITOR, BoardKind.INDUCTOR,
            BoardKind.SWITCH, BoardKind.BUTTON, BoardKind.FUSE, BoardKind.LAMP, BoardKind.MOTOR, BoardKind.BUZZER, BoardKind.SPEAKER,
            BoardKind.VOLTMETER, BoardKind.AMMETER, BoardKind.TRANSFORMER -> true
            else -> false
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // The meter

    private const val HELPER_ID = 9001
    // The meter's own parts stand far outside the board, joined to the probes by wires, so they cannot meet anything on it
    private const val HX = 500
    private const val HY = 500

    private fun helperWires(red: Pair<Int, Int>, black: Pair<Int, Int>, hx: Int, hy: Int): List<BoardWire> =
        listOf(BoardWire(red.first, red.second, hx, hy, true), BoardWire(hx + 2, hy, black.first, black.second, true))

    private fun isSource(kind: BoardKind) = kind == BoardKind.BATTERY || kind == BoardKind.AC || kind == BoardKind.CONTROLLER || kind == BoardKind.CLOCK

    /** The current that enters the red lead and leaves the black one when a shunt of [ohm] is put between the probes. */
    private fun shuntCurrent(parts: List<BoardPart>, wires: List<BoardWire>, red: Pair<Int, Int>, black: Pair<Int, Int>, ohm: Double, solve: (List<BoardPart>, List<BoardWire>) -> BoardState): Double {
        val shunt = BoardPart(HELPER_ID, BoardKind.RESISTOR, HX, HY, 0, ohm, 1e9)
        val st = solve(parts + shunt, wires + helperWires(red, black, HX, HY))
        return st.parts[HELPER_ID]?.amps ?: 0.0
    }

    /**
     * One reading. [parts] and [wires] are the board (wires already cut at every pin); [solve] solves a list of parts and
     * wires the way the board is solved now. [fuseMa] and [fuseA] say that the fuse of that jack is blown.
     */
    fun measure(
        fn: Fn, jack: Int, fuseMa: Boolean, fuseA: Boolean, parts: List<BoardPart>, wires: List<BoardWire>,
        red: Pair<Int, Int>?, black: Pair<Int, Int>?, solve: (List<BoardPart>, List<BoardWire>) -> BoardState,
    ): Result {
        if (red == null || black == null) return Result(0.0, blank = true)
        if (!touches(parts, wires, red) || !touches(parts, wires, black)) return Result(0.0, blank = true, note = N_NO_PROBE)
        val cut = splitAt(wires, listOf(red, black))
        val nets = Nets(parts, cut)
        val redNet = nets.net(red)
        val blackNet = nets.net(black)
        val acPair = redNet in nets.ac && blackNet in nets.ac
        val want = jackOf(fn)

        // The red lead in a current jack: the meter is a shunt between the probes, whatever the dial says
        if (jack != JACK_V) {
            val blown = if (jack == JACK_MA) fuseMa else fuseA
            if (blown) return Result(0.0, note = N_FUSE_OPEN)
            val ohm = if (jack == JACK_MA) SHUNT_MA_OHM else SHUNT_A_OHM
            val amps = shuntCurrent(parts, cut, red, black, ohm, solve)
            if (abs(amps) > (if (jack == JACK_MA) FUSE_MA else FUSE_A)) return Result(0.0, note = N_FUSE_BLOWN, blow = if (jack == JACK_MA) 1 else 2)
            if (jack != want) return Result(0.0, note = if (want == JACK_V) N_SHORT else N_JACK)
            val value = when {
                fn == Fn.ADC || fn == Fn.MADC -> if (acPair) 0.0 else amps
                else -> if (acPair) abs(amps) else 0.0
            }
            val note = if (fn == Fn.ADC || fn == Fn.MADC) (if (acPair) N_DC_ON_AC else N_NONE) else (if (!acPair) N_AC_ON_DC else N_NONE)
            val limit = if (jack == JACK_MA) 0.6 else 10.0
            return Result(value, over = abs(value) > limit, note = note)
        }
        // A current position with the red lead in the V/Ω jack: no current passes the meter
        if (want != JACK_V) return Result(0.0, note = N_JACK)

        return when (fn) {
            Fn.VDC, Fn.MVDC, Fn.VAC -> {
                val input = BoardPart(HELPER_ID, BoardKind.RESISTOR, HX, HY, 0, INPUT_OHM, 1e9)
                val st = solve(parts + input, cut + helperWires(red, black, HX, HY))
                val v = st.voltsAt(red.first, red.second, black.first, black.second)
                if (v == null) Result(0.0, note = N_FLOATING)
                else if (fn == Fn.VAC) Result(if (acPair) abs(v) else 0.0, note = if (acPair) N_NONE else N_AC_ON_DC)
                else Result(if (acPair) 0.0 else v, note = if (acPair) N_DC_ON_AC else N_NONE)
            }
            Fn.OHM, Fn.CONT -> {
                // The circuit must be off: the sources are taken out while the meter measures
                val off = parts.filterNot { isSource(it.kind) }
                val test = BoardPart(HELPER_ID, BoardKind.BATTERY, HX, HY, 0, OHM_TEST_VOLTS, OHM_TEST_SOURCE)
                val st = solve(off + test, cut + helperWires(red, black, HX, HY))
                val v = st.voltsAt(red.first, red.second, black.first, black.second)
                val i = -(st.parts[HELPER_ID]?.amps ?: 0.0)
                if (v == null || i < 1e-10) Result(0.0, over = true, note = N_OPEN)
                else {
                    val r = v / i
                    Result(r, over = r > 60e6, beep = fn == Fn.CONT && r < BEEP_BELOW_OHM)
                }
            }
            Fn.DIODE -> {
                val off = parts.filterNot { isSource(it.kind) }
                val test = BoardPart(HELPER_ID, BoardKind.BATTERY, HX, HY, 0, DIODE_TEST_VOLTS, DIODE_TEST_SOURCE)
                val st = solve(off + test, cut + helperWires(red, black, HX, HY))
                val v = st.voltsAt(red.first, red.second, black.first, black.second)
                val i = -(st.parts[HELPER_ID]?.amps ?: 0.0)
                if (v == null || i < 1e-7) Result(0.0, over = true, note = N_OPEN) else Result(v, beep = v < 0.05)
            }
            Fn.CAP -> {
                // Every capacitor that stands between the two nets (either way round) adds up, as in a real meter on a dead board
                val found = parts.filter { it.kind == BoardKind.CAPACITOR }.filter { c ->
                    val a = nets.net(c.pins[0]); val b = nets.net(c.pins[1])
                    (a == redNet && b == blackNet) || (a == blackNet && b == redNet)
                }
                if (found.isEmpty()) Result(0.0, note = N_NO_CAP) else Result(found.sumOf { it.first } * 1e-6)
            }
            Fn.HZ, Fn.DUTY -> signal(fn == Fn.DUTY, parts, nets, red, black, acPair)
            Fn.TEMP -> {
                val sensor = parts.firstOrNull { p -> p.kind == BoardKind.THERMISTOR && p.pins.any { nets.net(it) == redNet || nets.net(it) == blackNet } }
                if (sensor == null) Result(0.0, note = N_NO_SENSOR) else Result(sensor.second)
            }
            else -> Result(0.0)
        }
    }

    /** Frequency or duty of what the probes touch: a clock, a pin of a controller board with a program, or an AC source. */
    private fun signal(duty: Boolean, parts: List<BoardPart>, nets: Nets, red: Pair<Int, Int>, black: Pair<Int, Int>, acPair: Boolean): Result {
        val redNet = nets.net(red)
        val blackNet = nets.net(black)
        fun hit(pt: Pair<Int, Int>) = nets.net(pt).let { it == redNet || it == blackNet }
        parts.firstOrNull { it.kind == BoardKind.CLOCK && hit(it.pins[0]) }?.let { return Result(if (duty) it.second.coerceIn(0.0, 100.0) else it.first) }
        for (c in parts.filter { it.kind == BoardKind.CONTROLLER }) {
            val steps = BoardProgram.parse(c.program)
            val total = steps.sumOf { it.ms.toLong() }
            if (steps.isEmpty() || total <= 0) continue
            for (k in 0 until 4) {
                if (!hit(c.pins[2 + k])) continue
                val highMs = steps.filter { it.high[k] }.sumOf { it.ms.toLong() }
                var rises = 0
                for (i in steps.indices) if (steps[i].high[k] && !steps[(i + steps.size - 1) % steps.size].high[k]) rises++
                return Result(if (duty) highMs * 100.0 / total else rises * 1000.0 / total)
            }
        }
        if (acPair) parts.firstOrNull { it.kind == BoardKind.AC }?.let { return Result(if (duty) 50.0 else it.second) }
        return Result(0.0, note = N_NO_SIGNAL)
    }
}
