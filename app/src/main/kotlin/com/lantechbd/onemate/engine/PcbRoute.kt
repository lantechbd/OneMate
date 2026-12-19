package com.lantechbd.onemate.engine

import java.util.PriorityQueue
import kotlin.math.abs
import kotlin.math.roundToInt

// v0.1.311: the automatic router of the PCB (K-10 step 2). A maze router on a 1.27 mm grid with one, two or four signal
// layers (four with a six layer board); through hole pads are copper on every layer. Lengths are in mm.

/** One straight piece of a trace on copper layer [layer] (0 = top, 1 = bottom, 2 and 3 = the inner signal layers of a six layer board). */
data class PcbSeg(val net: Int, val layer: Int, val x1: Double, val y1: Double, val x2: Double, val y2: Double)

/** A through via: joins every copper layer at ([x], [y]). */
data class PcbVia(val net: Int, val x: Double, val y: Double)

/** The result of a routing run: [failedNets] are the nets that could not be joined completely. */
class PcbRouted(val segs: List<PcbSeg>, val vias: List<PcbVia>, val failedNets: Set<Int>, val netCount: Int) {
    val routedNets: Int get() = netCount - failedNets.size
    val length: Double get() = segs.sumOf { abs(it.x2 - it.x1) + abs(it.y2 - it.y1) }
}

object PcbRoute {
    const val STEP = Pcb.GRID          // the routing grid
    const val TRACE_WIDTH = 0.4        // mm
    const val VIA_COST = 6f
    const val WRONG_WAY = 0.4f         // extra cost of a step against the preferred direction of a layer

    /** Net ids that need no traces: with four layers, ground and power are planes inside the board. */
    fun planeNets(layers: Int, names: List<String>): Set<Int> =
        if (layers < 4) emptySet() else names.indices.filter { names[it] == "GND" || names[it] == "+V" }.toSet()

    fun route(width: Double, height: Double, layers: Int, pads: List<PcbPad>, skip: Set<Int>): PcbRouted {
        val nets = pads.filter { it.net >= 0 && it.net !in skip }.groupBy { it.net }.filter { it.value.size >= 2 }
        val orders = listOf(
            nets.keys.sortedBy { span(nets[it]!!) },
            nets.keys.sortedByDescending { span(nets[it]!!) },
            nets.keys.sorted(),
        )
        var best: PcbRouted? = null
        for (order in orders) {
            val r = attempt(width, height, layers, pads, nets, order, skip)
            if (best == null || r.failedNets.size < best.failedNets.size) best = r
            if (best.failedNets.isEmpty()) break
        }
        return best ?: PcbRouted(emptyList(), emptyList(), emptySet(), 0)
    }

    private fun span(g: List<PcbPad>): Double = (g.maxOf { it.x } - g.minOf { it.x }) + (g.maxOf { it.y } - g.minOf { it.y })

    private fun attempt(
        width: Double, height: Double, layers: Int, pads: List<PcbPad>, nets: Map<Int, List<PcbPad>>, order: List<Int>, skip: Set<Int>,
    ): PcbRouted {
        val nx = (width / STEP).toInt() + 1
        val ny = (height / STEP).toInt() + 1
        val lc = if (layers <= 1) 1 else if (layers >= 6) 4 else 2
        val size = nx * ny
        // occ: -1 free, otherwise the net that owns the cell; -2 = blocked for every net
        val occ = Array(lc) { IntArray(size) { -1 } }
        fun cell(x: Double, y: Double): Int = (y / STEP).roundToInt().coerceIn(0, ny - 1) * nx + (x / STEP).roundToInt().coerceIn(0, nx - 1)
        for (p in pads) {
            val c = cell(p.x, p.y)
            for (l in 0 until lc) occ[l][c] = if (p.net < 0 || p.net in skip) -2 else p.net
        }
        // Which pad net stands on a cell (a via next to a pad of another net would break the copper gap)
        val padNet = IntArray(size) { -1 }
        for (p in pads) padNet[cell(p.x, p.y)] = p.net
        val edge = PcbRules.MIN_EDGE + TRACE_WIDTH / 2
        val segs = ArrayList<PcbSeg>()
        val vias = ArrayList<PcbVia>()
        val failed = HashSet<Int>()
        val dist = FloatArray(lc * size)
        val prev = IntArray(lc * size)
        for (net in order) {
            val group = nets[net]!!
            val tree = HashSet<Int>()                      // state ids (layer * size + cell) already joined
            val first = cell(group[0].x, group[0].y)
            for (l in 0 until lc) tree.add(l * size + first)
            val rest = ArrayList(group.drop(1).map { cell(it.x, it.y) })
            var ok = true
            while (rest.isNotEmpty() && ok) {
                java.util.Arrays.fill(dist, Float.MAX_VALUE)
                java.util.Arrays.fill(prev, -1)
                val queue = PriorityQueue<Pair<Float, Int>>(compareBy<Pair<Float, Int>> { it.first })
                for (s in tree) { dist[s] = 0f; queue.add(0f to s) }
                var hit = -1
                while (queue.isNotEmpty()) {
                    val (d, s) = queue.poll()
                    if (d > dist[s]) continue
                    val l = s / size
                    val c = s % size
                    if (c in rest) { hit = s; break }
                    val x = c % nx
                    val y = c / nx
                    for (k in 0 until 4) {
                        val xx = x + (if (k == 0) 1 else if (k == 1) -1 else 0)
                        val yy = y + (if (k == 2) 1 else if (k == 3) -1 else 0)
                        if (xx < 0 || yy < 0 || xx >= nx || yy >= ny) continue
                        val c2 = yy * nx + xx
                        val o = occ[l][c2]
                        if (o != -1 && o != net) continue
                        // Keep traces away from the board edge (own pads are always reachable)
                        if (o != net && (xx * STEP < edge || xx * STEP > width - edge || yy * STEP < edge || yy * STEP > height - edge)) continue
                        val horizontal = k < 2
                        val wrong = lc >= 2 && ((l % 2 == 0) == horizontal)    // top and inner 1 prefer up and down, bottom and inner 2 sideways
                        val nd = d + 1f + (if (wrong) WRONG_WAY else 0f)
                        val s2 = l * size + c2
                        if (nd < dist[s2]) { dist[s2] = nd; prev[s2] = s; queue.add(nd to s2) }
                    }
                    if (lc >= 2) {
                        val crowded = (x > 0 && padNet[c - 1] != -1 && padNet[c - 1] != net) || (x < nx - 1 && padNet[c + 1] != -1 && padNet[c + 1] != net) ||
                            (y > 0 && padNet[c - nx] != -1 && padNet[c - nx] != net) || (y < ny - 1 && padNet[c + nx] != -1 && padNet[c + nx] != net)
                        // A via goes through every signal layer, so the cell must be free on all of them
                        var free = !crowded
                        for (q in 0 until lc) { val oq = occ[q][c]; if (oq != -1 && oq != net) free = false }
                        if (free) {
                            for (l2 in 0 until lc) {
                                if (l2 == l) continue
                                val s2 = l2 * size + c
                                val nd = d + VIA_COST
                                if (nd < dist[s2]) { dist[s2] = nd; prev[s2] = s; queue.add(nd to s2) }
                            }
                        }
                    }
                }
                if (hit < 0) { ok = false; break }
                // Walk back from the hit to the tree and write the cells
                val path = ArrayList<Int>()
                var cur = hit
                while (cur >= 0) { path.add(cur); if (dist[cur] == 0f) break; cur = prev[cur] }
                path.reverse()
                for (i in path.indices) {
                    val s = path[i]
                    val l = s / size
                    val c = s % size
                    occ[l][c] = net
                    tree.add(s)
                    if (i > 0 && path[i - 1] / size != l) {
                        val vx = (c % nx) * STEP
                        val vy = (c / nx) * STEP
                        vias.add(PcbVia(net, vx, vy))
                        for (q in 0 until lc) { occ[q][c] = net; tree.add(q * size + c) }
                    }
                }
                // Straight pieces: join cells that stay on one layer and one line
                var i = 0
                while (i < path.size - 1) {
                    val l = path[i] / size
                    if (path[i + 1] / size != l) { i++; continue }
                    val c0 = path[i] % size
                    var j = i + 1
                    val dx = (path[j] % size % nx) - (c0 % nx)
                    val dy = (path[j] % size / nx) - (c0 / nx)
                    while (j + 1 < path.size && path[j + 1] / size == l &&
                        (path[j + 1] % size % nx) - (path[j] % size % nx) == dx && (path[j + 1] % size / nx) - (path[j] % size / nx) == dy
                    ) j++
                    val cj = path[j] % size
                    segs.add(PcbSeg(net, l, (c0 % nx) * STEP, (c0 / nx) * STEP, (cj % nx) * STEP, (cj / nx) * STEP))
                    i = j
                }
                rest.remove(hit % size)
            }
            if (!ok) failed.add(net)
        }
        return PcbRouted(segs, vias, failed, nets.size)
    }
}
