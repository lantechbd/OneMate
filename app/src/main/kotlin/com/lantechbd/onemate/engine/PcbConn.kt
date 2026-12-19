package com.lantechbd.onemate.engine

import kotlin.math.roundToInt
import kotlin.math.sign

// v0.1.312: what the copper (pads, traces, vias) joins, and who owns a grid point. Used by hand routing and the status line.

object PcbConn {
    private fun g(v: Double): Int = (v / Pcb.GRID).roundToInt()
    private fun key(layer: Int, gx: Int, gy: Int): Int = layer * 1_000_000 + gy * 1000 + gx

    /** The grid points a straight piece covers (the pieces are sideways or up and down). */
    fun points(s: PcbSeg): List<Pair<Int, Int>> {
        val x1 = g(s.x1); val y1 = g(s.y1); val x2 = g(s.x2); val y2 = g(s.y2)
        val out = ArrayList<Pair<Int, Int>>()
        val dx = (x2 - x1).toDouble().sign.toInt()
        val dy = (y2 - y1).toDouble().sign.toInt()
        var x = x1; var y = y1
        out.add(x to y)
        var guard = 0
        while ((x != x2 || y != y2) && guard++ < 5000) {
            if (x != x2) x += dx else y += dy
            out.add(x to y)
        }
        return out
    }

    /** Nets whose pads are not all joined by copper. Nets in [skip] (planes) count as joined. */
    fun unjoined(pads: List<PcbPad>, segs: List<PcbSeg>, vias: List<PcbVia>, skip: Set<Int>): Set<Int> {
        val parent = HashMap<Int, Int>()
        fun find(a: Int): Int {
            var r = a
            while ((parent[r] ?: r) != r) r = parent[r]!!
            var c = a
            while ((parent[c] ?: c) != c) { val n = parent[c]!!; parent[c] = r; c = n }
            return r
        }
        fun join(a: Int, b: Int) { parent.putIfAbsent(a, a); parent.putIfAbsent(b, b); parent[find(a)] = find(b) }
        for (s in segs) {
            val pts = points(s)
            for (i in 1 until pts.size) join(key(s.layer, pts[i - 1].first, pts[i - 1].second), key(s.layer, pts[i].first, pts[i].second))
        }
        // Vias and pads are through hole: they join all four signal layers (the inner ones exist on a six layer board)
        for (q in 1..3) {
            for (v in vias) join(key(0, g(v.x), g(v.y)), key(q, g(v.x), g(v.y)))
            for (p in pads) join(key(0, g(p.x), g(p.y)), key(q, g(p.x), g(p.y)))
        }
        val bad = HashSet<Int>()
        for ((net, group) in pads.filter { it.net >= 0 && it.net !in skip }.groupBy { it.net }) {
            if (group.size < 2) continue
            val root = find(key(0, g(group[0].x), g(group[0].y)))
            if (group.any { find(key(0, g(it.x), g(it.y))) != root }) bad.add(net)
        }
        return bad
    }

    /** Who owns the grid point on a layer: the net, -1 when free, -2 when a pad that belongs to no net stands there. */
    fun owner(layer: Int, gx: Int, gy: Int, pads: List<PcbPad>, segs: List<PcbSeg>, vias: List<PcbVia>): Int {
        for (p in pads) if (g(p.x) == gx && g(p.y) == gy) return if (p.net < 0) -2 else p.net
        for (v in vias) if (g(v.x) == gx && g(v.y) == gy) return v.net
        for (s in segs) if (s.layer == layer && points(s).any { it.first == gx && it.second == gy }) return s.net
        return -1
    }

    /** A number that changes when the pads (place, net) or the outline change; traces made for another number are dropped. */
    fun signature(width: Double, height: Double, pads: List<PcbPad>): Int {
        var h = 17
        h = h * 31 + width.hashCode()
        h = h * 31 + height.hashCode()
        for (p in pads) {
            h = h * 31 + p.partId
            h = h * 31 + p.pin
            h = h * 31 + p.net
            h = h * 31 + g(p.x)
            h = h * 31 + g(p.y)
        }
        return h
    }

    /** Cells of a hand drawn path joined into straight pieces. */
    fun segsOf(net: Int, layer: Int, cells: List<Pair<Int, Int>>): List<PcbSeg> {
        val out = ArrayList<PcbSeg>()
        var i = 0
        while (i < cells.size - 1) {
            val dx = cells[i + 1].first - cells[i].first
            val dy = cells[i + 1].second - cells[i].second
            var j = i + 1
            while (j + 1 < cells.size && cells[j + 1].first - cells[j].first == dx && cells[j + 1].second - cells[j].second == dy) j++
            out.add(PcbSeg(net, layer, cells[i].first * Pcb.GRID, cells[i].second * Pcb.GRID, cells[j].first * Pcb.GRID, cells[j].second * Pcb.GRID))
            i = j
        }
        return out
    }

    /** Distance from a point to a straight piece, in mm. */
    fun distToSeg(px: Double, py: Double, s: PcbSeg): Double {
        val vx = s.x2 - s.x1; val vy = s.y2 - s.y1
        val len2 = vx * vx + vy * vy
        val t = if (len2 == 0.0) 0.0 else (((px - s.x1) * vx + (py - s.y1) * vy) / len2).coerceIn(0.0, 1.0)
        return Math.hypot(px - (s.x1 + t * vx), py - (s.y1 + t * vy))
    }

}
