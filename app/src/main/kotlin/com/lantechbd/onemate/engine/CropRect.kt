package com.lantechbd.onemate.engine

/**
 * The crop frame on a picture, as fractions of its width and height (0 to 1): left, top, right, bottom.
 * Corners are numbered 0 = top left, 1 = top right, 2 = bottom left, 3 = bottom right.
 */
data class CropRect(val l: Float = 0f, val t: Float = 0f, val r: Float = 1f, val b: Float = 1f) {
    companion object {
        /** Smallest side of the frame, so it can never collapse. */
        const val MIN = 0.08f
    }

    private fun clamp01(v: Float) = Math.max(0f, Math.min(1f, v))

    fun contains(fx: Float, fy: Float): Boolean = fx in l..r && fy in t..b

    /** The corner within [reach] (a fraction) of the point, the nearest one; -1 when none is near. */
    fun nearestCorner(fx: Float, fy: Float, reach: Float): Int {
        val xs = floatArrayOf(l, r, l, r)
        val ys = floatArrayOf(t, t, b, b)
        var best = -1
        var bestD = reach * reach
        for (i in 0..3) {
            val d = (xs[i] - fx) * (xs[i] - fx) + (ys[i] - fy) * (ys[i] - fy)
            if (d <= bestD) { best = i; bestD = d }
        }
        return best
    }

    /** The whole frame moved by a fraction, kept inside the picture. */
    fun moved(dx: Float, dy: Float): CropRect {
        val w = r - l
        val h = b - t
        val nl = Math.max(0f, Math.min(1f - w, l + dx))
        val nt = Math.max(0f, Math.min(1f - h, t + dy))
        return CropRect(nl, nt, nl + w, nt + h)
    }

    /** The frame with [corner] dragged to the point; the opposite corner stays where it is. */
    fun withCorner(corner: Int, fx: Float, fy: Float): CropRect {
        val x = clamp01(fx)
        val y = clamp01(fy)
        var nl = l; var nt = t; var nr = r; var nb = b
        if (corner == 0 || corner == 2) nl = Math.min(x, r - MIN) else nr = Math.max(x, l + MIN)
        if (corner == 0 || corner == 1) nt = Math.min(y, b - MIN) else nb = Math.max(y, t + MIN)
        return CropRect(nl, nt, nr, nb)
    }

    /** The frame as pixels of a picture [w] × [h]: x, y, width, height (at least 1 pixel each). */
    fun pixels(w: Int, h: Int): IntArray {
        val x = Math.max(0, Math.min(w - 1, Math.round(l * w)))
        val y = Math.max(0, Math.min(h - 1, Math.round(t * h)))
        val cw = Math.max(1, Math.min(w - x, Math.round((r - l) * w)))
        val ch = Math.max(1, Math.min(h - y, Math.round((b - t) * h)))
        return intArrayOf(x, y, cw, ch)
    }
}
