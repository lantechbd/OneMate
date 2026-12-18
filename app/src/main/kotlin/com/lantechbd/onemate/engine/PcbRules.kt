package com.lantechbd.onemate.engine

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

// v0.1.313: the rule check of the PCB (K-10 step 4). Minimum copper gap 0.15 mm, minimum distance from the board edge 0.5 mm
// (copper edge to board edge), unjoined nets, short cuts between nets. Not a replacement for the check of the board maker.

/** One finding: where it is (mm) and what it says in English and Bangla. */
class PcbIssue(val x: Double, val y: Double, val en: String, val bn: String, val error: Boolean)

object PcbRules {
    const val MIN_GAP = 0.15
    const val MIN_EDGE = 0.5
    const val VIA_DIAMETER = 1.0
    const val VIA_DRILL = 0.4

    private const val PAD_R = Pcb.PAD_DIAMETER / 2
    private const val VIA_R = VIA_DIAMETER / 2
    private const val TW = PcbRoute.TRACE_WIDTH / 2

    private fun segDist(a: PcbSeg, b: PcbSeg): Double {
        if (cross(a, b)) return 0.0
        return minOf(
            PcbConn.distToSeg(a.x1, a.y1, b), PcbConn.distToSeg(a.x2, a.y2, b),
            PcbConn.distToSeg(b.x1, b.y1, a), PcbConn.distToSeg(b.x2, b.y2, a),
        )
    }

    private fun orient(ax: Double, ay: Double, bx: Double, by: Double, cx: Double, cy: Double): Int {
        val v = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax)
        return if (v > 1e-9) 1 else if (v < -1e-9) -1 else 0
    }

    private fun cross(a: PcbSeg, b: PcbSeg): Boolean {
        val o1 = orient(a.x1, a.y1, a.x2, a.y2, b.x1, b.y1)
        val o2 = orient(a.x1, a.y1, a.x2, a.y2, b.x2, b.y2)
        val o3 = orient(b.x1, b.y1, b.x2, b.y2, a.x1, a.y1)
        val o4 = orient(b.x1, b.y1, b.x2, b.y2, a.x2, a.y2)
        return o1 != o2 && o3 != o4
    }

    private fun gapIssue(gap: Double, x: Double, y: Double, what: String, whatBn: String): PcbIssue? =
        if (gap < 0.0) PcbIssue(x, y, "Short cut: $what touch", "শর্ট: $whatBn ছুঁয়ে আছে", true)
        else if (gap < MIN_GAP) PcbIssue(x, y, "Too close (${"%.2f".format(gap)} mm): $what", "খুব কাছে (${"%.2f".format(gap)} মিমি): $whatBn", true)
        else null

    fun check(
        width: Double, height: Double, layers: Int, pads: List<PcbPad>, segs: List<PcbSeg>, vias: List<PcbVia>,
        planes: Set<Int>, open: Set<Int>,
    ): List<PcbIssue> {
        val out = ArrayList<PcbIssue>()
        // Nets that are not joined
        for (net in open) {
            val p = pads.firstOrNull { it.net == net } ?: continue
            out.add(PcbIssue(p.x, p.y, "Net not joined completely", "নেট পুরো জোড়া হয়নি", true))
        }
        // Copper of a layer that the board does not have
        if (layers < 2) for (s in segs) if (s.layer == 0) { out.add(PcbIssue(s.x1, s.y1, "Top trace on a one layer board", "এক লেয়ারের বোর্ডে উপরের ট্রেস", true)); break }
        // Pad against pad
        for (i in pads.indices) for (j in i + 1 until pads.size) {
            val a = pads[i]; val b = pads[j]
            if (a.partId == b.partId || (a.net == b.net && a.net >= 0)) continue
            gapIssue(hypot(a.x - b.x, a.y - b.y) - 2 * PAD_R, (a.x + b.x) / 2, (a.y + b.y) / 2, "two pads", "দুটি প্যাড")?.let { out.add(it) }
        }
        // Trace against pad, trace against trace
        for ((i, s) in segs.withIndex()) {
            for (p in pads) {
                if (p.net == s.net) continue
                gapIssue(PcbConn.distToSeg(p.x, p.y, s) - PAD_R - TW, p.x, p.y, "a trace and a pad", "ট্রেস ও প্যাড")?.let { out.add(it) }
            }
            for (j in i + 1 until segs.size) {
                val u = segs[j]
                if (u.layer != s.layer || u.net == s.net) continue
                gapIssue(segDist(s, u) - 2 * TW, (s.x1 + u.x1) / 2, (s.y1 + u.y1) / 2, "two traces", "দুটি ট্রেস")?.let { out.add(it) }
            }
        }
        // Vias
        for ((i, v) in vias.withIndex()) {
            for (p in pads) if (p.net != v.net) gapIssue(hypot(p.x - v.x, p.y - v.y) - PAD_R - VIA_R, v.x, v.y, "a via and a pad", "ভায়া ও প্যাড")?.let { out.add(it) }
            for (s in segs) if (s.net != v.net) gapIssue(PcbConn.distToSeg(v.x, v.y, s) - TW - VIA_R, v.x, v.y, "a via and a trace", "ভায়া ও ট্রেস")?.let { out.add(it) }
            for (j in i + 1 until vias.size) if (vias[j].net != v.net) gapIssue(hypot(v.x - vias[j].x, v.y - vias[j].y) - VIA_DIAMETER, v.x, v.y, "two vias", "দুটি ভায়া")?.let { out.add(it) }
        }
        // Board edge
        fun edge(x: Double, y: Double, r: Double, what: String, whatBn: String) {
            val d = min(min(x, width - x), min(y, height - y)) - r
            if (d < MIN_EDGE) out.add(PcbIssue(x, y, "$what too near the board edge", "$whatBn বোর্ডের কিনারার খুব কাছে", true))
        }
        for (p in pads) edge(p.x, p.y, PAD_R, "A pad", "প্যাড")
        for (v in vias) edge(v.x, v.y, VIA_R, "A via", "ভায়া")
        for (s in segs) {
            edge(s.x1, s.y1, TW, "A trace", "ট্রেস"); edge(s.x2, s.y2, TW, "A trace", "ট্রেস")
            if (max(s.x1, s.x2) > width || max(s.y1, s.y2) > height) out.add(PcbIssue(s.x1, s.y1, "Trace outside the board", "ট্রেস বোর্ডের বাইরে", true))
        }
        return out.distinctBy { "${it.en}|${"%.1f".format(it.x)}|${"%.1f".format(it.y)}" }
    }
}
