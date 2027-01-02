package com.lantechbd.onemate.engine

/**
 * v0.1.454 (samples L2, L5): takes the shadow off a photographed page, makes its paper white, and finds how far its lines lean. It works
 * on the dots of a picture ([px] as ARGB, row after row), so it can be tried without a phone.
 */
object PageClean {
    const val ORIGINAL = 0
    const val BRIGHT = 1
    const val GREY = 2
    const val INK = 3
    /** Grey for the reader of Bangla: even paper, dark letters, soft edges kept. */
    const val READ = 4

    private fun light(c: Int): Int = (((c shr 16) and 255) * 77 + ((c shr 8) and 255) * 150 + (c and 255) * 29) shr 8

    /** Changes [px] in place. */
    fun clean(px: IntArray, w: Int, h: Int, mode: Int) {
        if (mode == ORIGINAL || w < 8 || h < 8) return
        val cell = (maxOf(w, h) / 48).coerceAtLeast(12)
        val cols = (w + cell - 1) / cell
        val rows = (h + cell - 1) / cell
        // The colour of the bare paper in each field: the mean of its lightest dots
        val r = FloatArray(cols * rows)
        val g = FloatArray(cols * rows)
        val b = FloatArray(cols * rows)
        val count = IntArray(256)
        for (cy in 0 until rows) for (cx in 0 until cols) {
            count.fill(0)
            val x1 = minOf(w, (cx + 1) * cell)
            val y1 = minOf(h, (cy + 1) * cell)
            var n = 0
            var y = cy * cell
            while (y < y1) { var x = cx * cell; while (x < x1) { count[light(px[y * w + x])]++; n++; x += 2 }; y += 2 }
            var left = n * 3 / 10
            var level = 255
            while (level > 0) { left -= count[level]; if (left <= 0) break; level-- }
            var sr = 0L; var sg = 0L; var sb = 0L; var k = 0
            y = cy * cell
            while (y < y1) { var x = cx * cell; while (x < x1) { val c = px[y * w + x]; if (light(c) >= level) { sr += (c shr 16) and 255; sg += (c shr 8) and 255; sb += c and 255; k++ }; x += 2 }; y += 2 }
            val i = cy * cols + cx
            r[i] = sr.toFloat() / k.coerceAtLeast(1); g[i] = sg.toFloat() / k.coerceAtLeast(1); b[i] = sb.toFloat() / k.coerceAtLeast(1)
        }
        val all = FloatArray(cols * rows) { (r[it] * 77 + g[it] * 150 + b[it] * 29) / 256f }
        val top = all.sortedArray()[(all.size * 9 / 10).coerceAtMost(all.size - 1)]
        // A dark field (a picture, a stamp, the edge of the table) takes the paper of its neighbours, but is never made brighter than that allows
        val least = top * 0.42f
        val parts = listOf(r, g, b).map { part -> smooth(smooth(highest(part, all, cols, rows), cols, rows), cols, rows).also { p -> for (i in p.indices) p[i] = maxOf(p[i], least) } }
        val line = Array(3) { FloatArray(w) }
        for (y in 0 until h) {
            val fy = ((y + 0.5f) / cell - 0.5f).coerceIn(0f, (rows - 1).toFloat())
            val y0 = fy.toInt().coerceAtMost(rows - 1)
            val yb = minOf(rows - 1, y0 + 1)
            val ty = fy - y0
            for (p in 0..2) {
                val s = parts[p]
                for (x in 0 until w) {
                    val fx = ((x + 0.5f) / cell - 0.5f).coerceIn(0f, (cols - 1).toFloat())
                    val x0 = fx.toInt().coerceAtMost(cols - 1)
                    val xb = minOf(cols - 1, x0 + 1)
                    val tx = fx - x0
                    val a = s[y0 * cols + x0] * (1 - tx) + s[y0 * cols + xb] * tx
                    val c = s[yb * cols + x0] * (1 - tx) + s[yb * cols + xb] * tx
                    line[p][x] = a * (1 - ty) + c * ty
                }
            }
            for (x in 0 until w) {
                val c = px[y * w + x]
                val cr = ((c shr 16) and 255) / line[0][x]
                val cg = ((c shr 8) and 255) / line[1][x]
                val cb = (c and 255) / line[2][x]
                px[y * w + x] = when (mode) {
                    BRIGHT -> (255 shl 24) or (curve(cr) shl 16) or (curve(cg) shl 8) or curve(cb)
                    GREY -> curve(cr * 0.3f + cg * 0.59f + cb * 0.11f).let { (255 shl 24) or (it * 0x010101) }
                    INK -> { val v = cr * 0.3f + cg * 0.59f + cb * 0.11f; (((v - 0.58f) / 0.2f).coerceIn(0f, 1f) * 255f).toInt().let { (255 shl 24) or (it * 0x010101) } }
                    else -> { val v = cr * 0.3f + cg * 0.59f + cb * 0.11f; (((v - 0.22f) / 0.66f).coerceIn(0f, 1f) * 255f).toInt().let { (255 shl 24) or (it * 0x010101) } }
                }
            }
        }
    }

    /** Paper becomes white, ink a little darker. */
    private fun curve(v: Float): Int = (((v - 0.06f) / 0.86f).coerceIn(0f, 1f) * 255f).toInt()

    /** Each field gets the lightest paper of itself and its neighbours, so letters do not pull it down. */
    private fun highest(part: FloatArray, all: FloatArray, cols: Int, rows: Int): FloatArray = FloatArray(part.size) { i ->
        val cx = i % cols
        val cy = i / cols
        var best = i
        for (y in maxOf(0, cy - 1)..minOf(rows - 1, cy + 1)) for (x in maxOf(0, cx - 1)..minOf(cols - 1, cx + 1)) if (all[y * cols + x] > all[best]) best = y * cols + x
        part[best]
    }
    private fun smooth(part: FloatArray, cols: Int, rows: Int): FloatArray = FloatArray(part.size) { i ->
        val cx = i % cols
        val cy = i / cols
        var s = 0f
        var n = 0
        for (y in maxOf(0, cy - 1)..minOf(rows - 1, cy + 1)) for (x in maxOf(0, cx - 1)..minOf(cols - 1, cx + 1)) { s += part[y * cols + x]; n++ }
        s / n
    }

    /** How far the lines of a page lean, in degrees (-8 to 8); 0 when it cannot be seen. [px] must be cleaned with [READ] before. */
    fun lean(px: IntArray, w: Int, h: Int): Double {
        // A smaller picture of the ink is enough
        val k = (maxOf(w, h) / 700).coerceAtLeast(1)
        val sw = w / k
        val sh = h / k
        if (sw < 40 || sh < 40) return 0.0
        val xs = ArrayList<Int>()
        val ys = ArrayList<Int>()
        for (y in 0 until sh) for (x in 0 until sw) {
            var s = 0
            for (dy in 0 until k step maxOf(1, k / 2)) for (dx in 0 until k step maxOf(1, k / 2)) s = maxOf(s, 255 - (px[(y * k + dy) * w + x * k + dx] and 255))
            if (s > 120) { xs.add(x); ys.add(y) }
        }
        if (xs.size < 200 || xs.size > sw * sh / 2) return 0.0
        val ax = xs.toIntArray()
        val ay = ys.toIntArray()
        val rows = IntArray(sh + sw / 3 + 8)
        // Lines of letters give high and empty rows only when the page is turned right
        fun score(deg: Double): Double {
            rows.fill(0)
            val t = Math.tan(Math.toRadians(deg))
            val up = if (t > 0) 0.0 else -t * sw
            val down = if (t > 0) t * sw else 0.0
            for (i in ax.indices) rows[(ay[i] - ax[i] * t + down).toInt().coerceIn(0, rows.size - 1)]++
            var s = 0.0
            for (i in 1 until rows.size) { val d = (rows[i] - rows[i - 1]).toDouble(); s += d * d }
            return s + up * 0.0
        }
        var best = 0.0
        var high = score(0.0) * 1.02
        var a = -8.0
        while (a <= 8.0) { val s = score(a); if (s > high) { high = s; best = a }; a += 0.5 }
        val near = best
        a = near - 0.4
        while (a <= near + 0.4) { val s = score(a); if (s > high) { high = s; best = a }; a += 0.1 }
        return Math.round(best * 10) / 10.0
    }
}
