package com.lantechbd.onemate.engine

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

// v0.1.310: the printed circuit board made from the circuit of the Electronics board (K-10 step 1): the nets of the
// circuit, a footprint for every part, the places of the footprints and the board outline. All lengths are in mm.

/** A pad of a footprint: pin [pin] of part [partId], at ([dx], [dy]) from the first pad when the part is not turned. */
class PcbPadDef(val pin: Int, val dx: Double, val dy: Double)

/** A pad on the board, in board mm, with the net it belongs to (-1 = joined to nothing). */
class PcbPad(val partId: Int, val pin: Int, val x: Double, val y: Double, val net: Int)

/** A footprint place: the first pad of part [partId] stands at ([x], [y]); [rot] turns by 90 degrees steps. */
data class PcbPlace(val partId: Int, val x: Double, val y: Double, val rot: Int = 0)

/** The layout: board size, number of copper layers, the places. Traces come in later steps. */
data class PcbLayout(
    val width: Double, val height: Double, val layers: Int, val places: List<PcbPlace>,
    val segs: List<PcbSeg> = emptyList(), val vias: List<PcbVia> = emptyList(), val signature: Int = 0,
)

object Pcb {
    const val GRID = 1.27          // the places snap to half of 2.54 mm
    const val PAD_DIAMETER = 1.8   // the ring of a through hole pad
    const val DRILL = 0.9          // the hole
    const val MARGIN = 2.5         // free copper-less room round the footprints when the outline is made by itself

    /** The pads of a footprint (through hole). A part with no footprint (ground mark, net tag) gives an empty list. */
    fun footprint(kind: BoardKind): List<PcbPadDef> = when {
        kind == BoardKind.GROUND || kind == BoardKind.NETTAG -> emptyList()
        kind == BoardKind.CONTROLLER -> listOf(
            PcbPadDef(0, 0.0, 0.0), PcbPadDef(1, 0.0, 7.62),
            PcbPadDef(2, 10.16, 0.0), PcbPadDef(3, 10.16, 2.54), PcbPadDef(4, 10.16, 5.08), PcbPadDef(5, 10.16, 7.62),
        )
        kind.layout != null -> kind.layout!!.mapIndexed { k, o -> PcbPadDef(k, o.first * 2.54, o.second * 2.54) }
        kind.gate == 2 -> listOf(PcbPadDef(0, 0.0, 0.0), PcbPadDef(1, 0.0, 5.08), PcbPadDef(2, 7.62, 2.54))
        else -> listOf(PcbPadDef(0, 0.0, 0.0), PcbPadDef(1, pitch(kind), 0.0))
    }

    private fun pitch(kind: BoardKind): Double = when (kind) {
        BoardKind.RESISTOR -> 10.16
        BoardKind.INDUCTOR, BoardKind.BUZZER, BoardKind.BATTERY -> 7.62
        BoardKind.LED -> 2.54
        else -> 5.08
    }

    /** The turned offset of a pad: rot 1 = 90 degrees clockwise on the screen (y points down). */
    fun turned(dx: Double, dy: Double, rot: Int): Pair<Double, Double> = when (((rot % 4) + 4) % 4) {
        0 -> dx to dy
        1 -> -dy to dx
        2 -> -dx to -dy
        else -> dy to -dx
    }

    /** The name written on the board: R1, C2, D1 ... counted by kind in the order of the part numbers. */
    fun designators(parts: List<BoardPart>): Map<Int, String> {
        val count = HashMap<String, Int>()
        val out = HashMap<Int, String>()
        for (p in parts.sortedBy { it.id }) {
            if (footprint(p.kind).isEmpty()) continue
            val prefix = when (p.kind) {
                BoardKind.RESISTOR -> "R"; BoardKind.CAPACITOR -> "C"; BoardKind.INDUCTOR -> "L"; BoardKind.LED -> "D"
                BoardKind.LAMP -> "LA"; BoardKind.SWITCH -> "SW"; BoardKind.BATTERY -> "BT"; BoardKind.MOTOR -> "M"
                BoardKind.AC -> "AC"; BoardKind.FUSE -> "F"; BoardKind.DIODE -> "D"; BoardKind.ZENER -> "DZ"; BoardKind.BUTTON -> "SW"
                BoardKind.SPEAKER -> "LS"; BoardKind.VOLTMETER -> "VM"; BoardKind.AMMETER -> "AM"; BoardKind.TRANSFORMER -> "T"
                BoardKind.BRIDGE -> "BR"; BoardKind.RELAY -> "K"; BoardKind.NPN, BoardKind.PNP, BoardKind.NMOS -> "Q"; BoardKind.SEG7 -> "DS"
                BoardKind.BUZZER -> "BZ"; BoardKind.POT, BoardKind.POT3 -> "RV"; BoardKind.LDR -> "LDR"; BoardKind.THERMISTOR -> "TH"
                else -> "U"
            }
            val n = (count[prefix] ?: 0) + 1
            count[prefix] = n
            out[p.id] = prefix + n
        }
        return out
    }

    /** The pads of all footprints on the board with their nets. */
    fun pads(parts: List<BoardPart>, places: Map<Int, PcbPlace>, nets: PcbNets): List<PcbPad> {
        val out = ArrayList<PcbPad>()
        for (p in parts) {
            val place = places[p.id] ?: continue
            for (def in footprint(p.kind)) {
                val (tx, ty) = turned(def.dx, def.dy, place.rot)
                out.add(PcbPad(p.id, def.pin, place.x + tx, place.y + ty, nets.netOf(p.id, def.pin)))
            }
        }
        return out
    }

    private fun snap(v: Double): Double = (v / GRID).roundToInt() * GRID

    /** A first place for every part, in rows from the top left; parts that already have a place keep it. */
    fun autoPlace(parts: List<BoardPart>, old: Map<Int, PcbPlace>, width: Double, all: Boolean): Map<Int, PcbPlace> {
        val out = HashMap<Int, PcbPlace>()
        var x = MARGIN + 2.54
        var y = MARGIN + 2.54
        var rowH = 0.0
        for (p in parts.sortedBy { it.id }) {
            val pads = footprint(p.kind)
            if (pads.isEmpty()) continue
            val kept = old[p.id]
            if (!all && kept != null) { out[p.id] = kept; continue }
            val w = pads.maxOf { it.dx }
            val h = pads.maxOf { it.dy }
            if (x + w > width - MARGIN - 2.54 && x > MARGIN + 2.54) { x = MARGIN + 2.54; y += rowH + 5.08; rowH = 0.0 }
            out[p.id] = PcbPlace(p.id, snap(x), snap(y), 0)
            x += w + 5.08
            if (h > rowH) rowH = h
        }
        return out
    }

    /** The smallest outline (whole 5 mm) that holds all pads with the margin. */
    fun fitOutline(pads: List<PcbPad>): Pair<Double, Double> {
        if (pads.isEmpty()) return 40.0 to 30.0
        val w = pads.maxOf { it.x } + MARGIN + PAD_DIAMETER
        val h = pads.maxOf { it.y } + MARGIN + PAD_DIAMETER
        return (Math.ceil(w / 5.0) * 5.0).coerceAtLeast(20.0) to (Math.ceil(h / 5.0) * 5.0).coerceAtLeast(20.0)
    }

    /** The shortest set of lines that joins the pads of one net (each pad to the nearest one already joined). */
    fun ratsnest(pads: List<PcbPad>): List<Pair<PcbPad, PcbPad>> {
        val out = ArrayList<Pair<PcbPad, PcbPad>>()
        val byNet = pads.filter { it.net >= 0 }.groupBy { it.net }
        for (group in byNet.values) {
            if (group.size < 2) continue
            val joined = arrayListOf(group[0])
            val rest = ArrayList(group.drop(1))
            while (rest.isNotEmpty()) {
                var best: Triple<PcbPad, PcbPad, Double>? = null
                for (r in rest) for (j in joined) {
                    val d = hypot(r.x - j.x, r.y - j.y)
                    if (best == null || d < best.third) best = Triple(j, r, d)
                }
                val b = best!!
                out.add(b.first to b.second)
                joined.add(b.second)
                rest.remove(b.second)
            }
        }
        return out
    }

    /** Whether two pads of different nets stand closer than the ring allows (a short-cut by placing). */
    fun padClash(pads: List<PcbPad>): List<Pair<PcbPad, PcbPad>> {
        val out = ArrayList<Pair<PcbPad, PcbPad>>()
        for (i in pads.indices) for (j in i + 1 until pads.size) {
            if (pads[i].partId == pads[j].partId) continue
            if (hypot(pads[i].x - pads[j].x, pads[i].y - pads[j].y) < PAD_DIAMETER + 0.3) out.add(pads[i] to pads[j])
        }
        return out
    }
}

/** The nets of a circuit: which pins are joined by wires, shared grid points, ground marks and net tags. */
class PcbNets(private val netOfPin: Map<Long, Int>, val count: Int, val names: List<String>) {
    fun netOf(partId: Int, pin: Int): Int = netOfPin[key(partId, pin)] ?: -1

    companion object {
        private fun key(partId: Int, pin: Int): Long = partId.toLong() * 100L + pin

        /** [pieces] are the wires after they were cut at every pin and end that lies on them (as the solver gets them). */
        fun compute(parts: List<BoardPart>, pieces: List<BoardWire>): PcbNets {
            val index = HashMap<Int, Int>()
            fun node(x: Int, y: Int): Int = index.getOrPut(y * 1000 + x) { index.size }
            val pinNode = HashMap<Long, Int>()
            for (p in parts) p.pins.forEachIndexed { k, pin -> pinNode[key(p.id, k)] = node(pin.first, pin.second) }
            val wireNodes = pieces.map { node(it.ax, it.ay) to node(it.bx, it.by) }
            val parent = IntArray(index.size) { it }
            fun find(a: Int): Int { var r = a; while (parent[r] != r) { parent[r] = parent[parent[r]]; r = parent[r] }; return r }
            fun join(a: Int, b: Int) { parent[find(a)] = find(b) }
            for ((a, b) in wireNodes) join(a, b)
            // ground marks are one point; net tags of one number are one point
            val groundNodes = parts.filter { it.kind == BoardKind.GROUND }.map { pinNode[key(it.id, 0)]!! }
            for (i in 1 until groundNodes.size) join(groundNodes[0], groundNodes[i])
            val tagGroups = HashMap<Int, ArrayList<Int>>()
            for (p in parts) if (p.kind == BoardKind.NETTAG) tagGroups.getOrPut(Math.round(p.first).toInt()) { ArrayList() }.add(pinNode[key(p.id, 0)]!!)
            for (g in tagGroups.values) for (i in 1 until g.size) join(g[0], g[i])
            // a net exists when at least two pads of footprints (or one pad and a ground mark) stand on it
            val roots = LinkedHashMap<Int, Int>()
            val netOfPin = HashMap<Long, Int>()
            val groundRoot = if (groundNodes.isEmpty()) -1 else find(groundNodes[0])
            val minusRoot = parts.firstOrNull { it.kind == BoardKind.BATTERY }?.let { find(pinNode[key(it.id, 1)]!!) } ?: -1
            val plusRoot = parts.firstOrNull { it.kind == BoardKind.BATTERY }?.let { find(pinNode[key(it.id, 0)]!!) } ?: -1
            for (p in parts) {
                if (Pcb.footprint(p.kind).isEmpty()) continue
                for (k in p.pins.indices) {
                    val r = find(pinNode[key(p.id, k)]!!)
                    val id = roots.getOrPut(r) { roots.size }
                    netOfPin[key(p.id, k)] = id
                }
            }
            val names = MutableList(roots.size) { "N${it + 1}" }
            for ((r, id) in roots) {
                names[id] = when {
                    r == groundRoot || (groundRoot < 0 && r == minusRoot) -> "GND"
                    r == plusRoot -> "+V"
                    else -> names[id]
                }
            }
            return PcbNets(netOfPin, roots.size, names)
        }
    }
}

/** Storage text of a layout, for the phone: "O\twidth\theight\tlayers" and "F\tpart\tx\ty\trot" lines. */
object PcbText {
    fun write(layout: PcbLayout): String {
        val sb = StringBuilder()
        sb.append("O\t").append(layout.width).append('\t').append(layout.height).append('\t').append(layout.layers).append('\n')
        sb.append("S\t").append(layout.signature).append('\n')
        for (g in layout.segs) sb.append("T\t").append(g.net).append('\t').append(g.layer).append('\t').append(g.x1).append('\t').append(g.y1).append('\t').append(g.x2).append('\t').append(g.y2).append('\n')
        for (v in layout.vias) sb.append("V\t").append(v.net).append('\t').append(v.x).append('\t').append(v.y).append('\n')
        for (p in layout.places) sb.append("F\t").append(p.partId).append('\t').append(p.x).append('\t').append(p.y).append('\t').append(p.rot).append('\n')
        return sb.toString()
    }

    fun read(text: String): PcbLayout? {
        var w = 0.0; var h = 0.0; var layers = 2
        val places = ArrayList<PcbPlace>()
        val segs = ArrayList<PcbSeg>()
        val vias = ArrayList<PcbVia>()
        var sig = 0
        for (line in text.lines()) {
            val f = line.split('\t')
            try {
                if (f[0] == "O" && f.size >= 4) { w = f[1].toDouble(); h = f[2].toDouble(); layers = f[3].toInt() }
                if (f[0] == "S" && f.size >= 2) sig = f[1].toInt()
                if (f[0] == "T" && f.size >= 7) segs.add(PcbSeg(f[1].toInt(), f[2].toInt(), f[3].toDouble(), f[4].toDouble(), f[5].toDouble(), f[6].toDouble()))
                if (f[0] == "V" && f.size >= 4) vias.add(PcbVia(f[1].toInt(), f[2].toDouble(), f[3].toDouble()))
                if (f[0] == "F" && f.size >= 5) places.add(PcbPlace(f[1].toInt(), f[2].toDouble(), f[3].toDouble(), f[4].toInt()))
            } catch (e: NumberFormatException) { /* a broken line is skipped */ }
        }
        return if (w > 0.0 && h > 0.0) PcbLayout(w, h, layers, places, segs, vias, sig) else null
    }
}
