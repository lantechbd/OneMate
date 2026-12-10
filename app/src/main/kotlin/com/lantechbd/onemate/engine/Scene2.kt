package com.lantechbd.onemate.engine

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * More figures for the result board (each fits the 904 x 420 box of [ResultScenes.board]): histogram, box plot,
 * scatter with a fitted line, a function graph with its roots marked, three-dimensional vector arrows, and a walked track.
 * No Android classes here, so every figure can be tested on its own.
 */
object MoreScenes {
    private const val W = ResultScenes.DIAGRAM_W
    private const val H = ResultScenes.DIAGRAM_H

    /** A "nice" step (1, 2, 5 x 10^n) for an axis that spans [range] with about [target] marks. */
    fun niceStep(range: Double, target: Int = 5): Double {
        if (range <= 0.0 || range.isNaN() || range.isInfinite()) return 1.0
        val raw = range / target
        val mag = 10.0.pow(floor(log10(raw)))
        val f = raw / mag
        val nice = if (f < 1.5) 1.0 else if (f < 3.5) 2.0 else if (f < 7.5) 5.0 else 10.0
        return nice * mag
    }

    /** Value of the quantile [q] (0..1) of sorted data, by linear interpolation. */
    fun quantile(sorted: List<Double>, q: Double): Double {
        if (sorted.isEmpty()) return 0.0
        val pos = q * (sorted.size - 1)
        val lo = floor(pos).toInt()
        val hi = ceil(pos).toInt()
        return sorted[lo] + (sorted[hi] - sorted[lo]) * (pos - lo)
    }

    /** Number of bars of a histogram of [n] values (Sturges' rule, between 3 and 20). */
    fun binCount(n: Int): Int = if (n < 2) 1 else (ceil(Math.log(n.toDouble()) / Math.log(2.0)) + 1).toInt().coerceIn(3, 20)

    /** Counts of [values] in [bins] equal bins from the smallest to the largest value. */
    fun histogramCounts(values: List<Double>, bins: Int): IntArray {
        val out = IntArray(bins)
        if (values.isEmpty()) return out
        val lo = values.min()
        val hi = values.max()
        val span = if (hi > lo) hi - lo else 1.0
        for (v in values) {
            val i = (((v - lo) / span) * bins).toInt().coerceIn(0, bins - 1)
            out[i]++
        }
        return out
    }

    private fun axisLabel(d: Double): String = ResultScenes.fmt(d)

    /** A histogram of [values] (blue bars, counts on top, the mean as a dashed line). */
    fun histogram(values: List<Double>, dark: Boolean): List<Shape>? {
        if (values.size < 2) return null
        val c = BoardColors(dark)
        val bins = binCount(values.size)
        val counts = histogramCounts(values, bins)
        val lo = values.min()
        val hi = values.max()
        val span = if (hi > lo) hi - lo else 1.0
        val left = 70.0; val right = W - 30.0; val top = 40.0; val bottom = H - 56.0
        val maxCount = counts.max().coerceAtLeast(1)
        val items = ArrayList<Shape>()
        items.add(Shape.Line(left, bottom, right, bottom, c.muted, 2.0))
        items.add(Shape.Line(left, top, left, bottom, c.muted, 2.0))
        val bw = (right - left) / bins
        for (i in 0 until bins) {
            val h = (bottom - top) * counts[i] / maxCount
            val x = left + i * bw
            items.add(Shape.Box(x + 3.0, bottom - h, bw - 6.0, h, 6.0, c.blue))
            if (counts[i] > 0) items.add(Shape.Label(x + bw / 2, bottom - h - 8.0, counts[i].toString(), 20.0, c.text, true, 1))
        }
        val step = niceStep(span, 5)
        var t = ceil(lo / step) * step
        while (t <= hi + 1e-9) {
            val x = left + (t - lo) / span * (right - left)
            items.add(Shape.Line(x, bottom, x, bottom + 8.0, c.muted, 2.0))
            items.add(Shape.Label(x, bottom + 30.0, axisLabel(t), 20.0, c.muted, false, 1))
            t += step
        }
        val mean = values.average()
        val mx = left + (mean - lo) / span * (right - left)
        items.add(Shape.Line(mx, top, mx, bottom, c.accent, 3.0, true))
        items.add(Shape.Label(min(mx + 8.0, right - 90.0), top + 4.0, "mean " + axisLabel(mean), 20.0, c.accent, true))
        items.add(Shape.Label(left - 10.0, top + 8.0, maxCount.toString(), 18.0, c.muted, false, 2))
        items.add(Shape.Label(left - 10.0, bottom, "0", 18.0, c.muted, false, 2))
        return items
    }

    /** A box plot of [values]: minimum, Q1, median, Q3, maximum; points beyond 1.5 x IQR are drawn as outliers. */
    fun boxPlot(values: List<Double>, dark: Boolean): List<Shape>? {
        if (values.size < 2) return null
        val c = BoardColors(dark)
        val s = values.sorted()
        val q1 = quantile(s, 0.25); val med = quantile(s, 0.5); val q3 = quantile(s, 0.75)
        val iqr = q3 - q1
        val loFence = q1 - 1.5 * iqr; val hiFence = q3 + 1.5 * iqr
        val inside = s.filter { it >= loFence && it <= hiFence }
        val wLo = inside.minOrNull() ?: s.first(); val wHi = inside.maxOrNull() ?: s.last()
        val lo = s.first(); val hi = s.last()
        val span = if (hi > lo) hi - lo else 1.0
        val left = 60.0; val right = W - 60.0
        fun px(v: Double) = left + (v - lo) / span * (right - left)
        val mid = H / 2 - 20.0
        val items = ArrayList<Shape>()
        items.add(Shape.Line(px(wLo), mid, px(q1), mid, c.muted, 4.0))
        items.add(Shape.Line(px(q3), mid, px(wHi), mid, c.muted, 4.0))
        items.add(Shape.Line(px(wLo), mid - 28.0, px(wLo), mid + 28.0, c.muted, 4.0))
        items.add(Shape.Line(px(wHi), mid - 28.0, px(wHi), mid + 28.0, c.muted, 4.0))
        items.add(Shape.Box(px(q1), mid - 56.0, max(px(q3) - px(q1), 4.0), 112.0, 10.0, c.blueFill, c.blue, 4.0))
        items.add(Shape.Line(px(med), mid - 56.0, px(med), mid + 56.0, c.accent, 6.0))
        for (v in s) if (v < loFence || v > hiFence) items.add(Shape.Dot(px(v), mid, 8.0, c.red))
        val marks = listOf(wLo to "min", q1 to "Q1", med to "median", q3 to "Q3", wHi to "max")
        marks.forEachIndexed { i, (v, name) ->
            val x = px(v)
            val up = i % 2 == 0
            items.add(Shape.Label(x, if (up) mid - 78.0 else mid + 100.0, name, 20.0, c.muted, false, 1))
            items.add(Shape.Label(x, if (up) mid - 100.0 else mid + 124.0, axisLabel(v), 24.0, c.text, true, 1))
        }
        return items
    }

    /** Points with the least-squares line through them and its equation. Null when fewer than 2 points or no spread in x. */
    fun scatter(xs: List<Double>, ys: List<Double>, dark: Boolean): List<Shape>? {
        val n = min(xs.size, ys.size)
        if (n < 2) return null
        val c = BoardColors(dark)
        val x = xs.take(n); val y = ys.take(n)
        val minX = x.min(); val maxX = x.max(); val minY = y.min(); val maxY = y.max()
        val sx = if (maxX > minX) maxX - minX else 1.0
        val sy = if (maxY > minY) maxY - minY else 1.0
        val left = 80.0; val right = W - 40.0; val top = 36.0; val bottom = H - 52.0
        fun px(v: Double) = left + (v - minX) / sx * (right - left)
        fun py(v: Double) = bottom - (v - minY) / sy * (bottom - top)
        val items = ArrayList<Shape>()
        items.add(Shape.Line(left, bottom, right, bottom, c.muted, 2.0))
        items.add(Shape.Line(left, top, left, bottom, c.muted, 2.0))
        val stepX = niceStep(sx, 5)
        var tx = ceil(minX / stepX) * stepX
        while (tx <= maxX + 1e-9) {
            items.add(Shape.Label(px(tx), bottom + 28.0, axisLabel(tx), 18.0, c.muted, false, 1)); tx += stepX
        }
        val stepY = niceStep(sy, 4)
        var ty = ceil(minY / stepY) * stepY
        while (ty <= maxY + 1e-9) {
            items.add(Shape.Label(left - 10.0, py(ty) + 6.0, axisLabel(ty), 18.0, c.muted, false, 2)); ty += stepY
        }
        val mx = x.average(); val my = y.average()
        var sxx = 0.0; var sxy = 0.0
        for (i in 0 until n) { sxx += (x[i] - mx) * (x[i] - mx); sxy += (x[i] - mx) * (y[i] - my) }
        if (sxx > 0.0) {
            val b = sxy / sxx
            val a = my - b * mx
            items.add(Shape.Line(px(minX), py(a + b * minX), px(maxX), py(a + b * maxX), c.accent, 4.0))
            val sign = if (a >= 0) "+" else "−"
            items.add(Shape.Label(right, top + 4.0, "y = " + axisLabel(b) + "x " + sign + " " + axisLabel(abs(a)), 22.0, c.accent, true, 2))
        }
        for (i in 0 until n) items.add(Shape.Dot(px(x[i]), py(y[i]), 8.0, c.blue, c.bg, 2.0))
        return items
    }

    /**
     * The graph of [f] between [xMin] and [xMax] with the axes and the [roots] marked. The y range follows the curve
     * (limited to 6 times the width of the x range so a steep curve does not flatten the rest).
     */
    fun functionGraph(f: (Double) -> Double, xMin: Double, xMax: Double, roots: List<Double>, dark: Boolean): List<Shape>? {
        if (!(xMax > xMin)) return null
        val c = BoardColors(dark)
        val steps = 120
        val xsList = (0..steps).map { xMin + (xMax - xMin) * it / steps }
        val ysList = xsList.map { f(it) }
        val finite = ysList.filter { !it.isNaN() && !it.isInfinite() }
        if (finite.size < 2) return null
        var yMin = finite.min(); var yMax = finite.max()
        val cap = (xMax - xMin) * 3.0
        if (yMax - yMin > cap * 2) { yMin = max(yMin, -cap); yMax = min(yMax, cap) }
        if (yMax - yMin < 1e-9) { yMin -= 1.0; yMax += 1.0 }
        val padY = (yMax - yMin) * 0.08
        yMin -= padY; yMax += padY
        val left = 50.0; val right = W - 40.0; val top = 24.0; val bottom = H - 30.0
        fun px(v: Double) = left + (v - xMin) / (xMax - xMin) * (right - left)
        fun py(v: Double) = bottom - (v - yMin) / (yMax - yMin) * (bottom - top)
        val items = ArrayList<Shape>()
        val stepX = niceStep(xMax - xMin, 8)
        var gx = ceil(xMin / stepX) * stepX
        while (gx <= xMax + 1e-9) {
            items.add(Shape.Line(px(gx), top, px(gx), bottom, c.cardAlt, 1.5))
            items.add(Shape.Label(px(gx), bottom + 22.0, axisLabel(gx), 16.0, c.muted, false, 1)); gx += stepX
        }
        val stepY = niceStep(yMax - yMin, 5)
        var gy = ceil(yMin / stepY) * stepY
        while (gy <= yMax + 1e-9) {
            items.add(Shape.Line(left, py(gy), right, py(gy), c.cardAlt, 1.5))
            items.add(Shape.Label(left - 8.0, py(gy) + 6.0, axisLabel(gy), 16.0, c.muted, false, 2)); gy += stepY
        }
        if (yMin < 0 && yMax > 0) items.add(Shape.Line(left, py(0.0), right, py(0.0), c.muted, 2.5))
        if (xMin < 0 && xMax > 0) items.add(Shape.Line(px(0.0), top, px(0.0), bottom, c.muted, 2.5))
        for (i in 0 until steps) {
            val y0 = ysList[i]; val y1 = ysList[i + 1]
            if (y0.isNaN() || y1.isNaN() || y0.isInfinite() || y1.isInfinite()) continue
            if ((y0 < yMin && y1 < yMin) || (y0 > yMax && y1 > yMax)) continue
            items.add(Shape.Line(px(xsList[i]), py(y0.coerceIn(yMin, yMax)), px(xsList[i + 1]), py(y1.coerceIn(yMin, yMax)), c.blue, 4.0))
        }
        for (r in roots) {
            if (r < xMin || r > xMax) continue
            items.add(Shape.Dot(px(r), py(0.0).coerceIn(top, bottom), 9.0, c.red, c.bg, 3.0))
            items.add(Shape.Label(px(r), py(0.0).coerceIn(top + 30.0, bottom) - 16.0, "x = " + axisLabel(r), 18.0, c.red, true, 1))
        }
        return items
    }

    /** Screen position of a 3D point in a simple oblique view: x runs right and slightly down, y into the picture, z up. */
    fun project3(x: Double, y: Double, z: Double): Pair<Double, Double> =
        (x * 0.94 + y * 0.45) to (-z + x * 0.34 - y * 0.32)

    /**
     * Arrows of vectors: each as (name, x, y, z, colour index 0 = blue, 1 = green, 2 = accent). The axes are drawn thin, the
     * arrows thick with their name and components at the tip; the whole view is scaled to fill the box.
     */
    fun vectors(items3: List<Triple<String, Triple<Double, Double, Double>, Int>>, dark: Boolean): List<Shape>? {
        if (items3.isEmpty()) return null
        val c = BoardColors(dark)
        val proj = items3.map { (name, v, ci) -> Triple(name, project3(v.first, v.second, v.third), ci) }
        val allX = proj.map { it.second.first } + 0.0
        val allY = proj.map { it.second.second } + 0.0
        val minX = allX.min(); val maxX = allX.max(); val minY = allY.min(); val maxY = allY.max()
        val sx = if (maxX > minX) maxX - minX else 1.0
        val sy = if (maxY > minY) maxY - minY else 1.0
        val padX = 120.0; val padY = 70.0
        val scale = min((W - 2 * padX) / sx, (H - 2 * padY) / sy)
        val offX = (W - sx * scale) / 2 - minX * scale
        val offY = (H - sy * scale) / 2 - minY * scale
        fun px(p: Pair<Double, Double>) = offX + p.first * scale
        fun py(p: Pair<Double, Double>) = offY + p.second * scale
        val o = 0.0 to 0.0
        val items = ArrayList<Shape>()
        // Thin axes through the origin
        val axLen = max(sx, sy) * 0.5
        for ((name, d) in listOf("x" to project3(axLen, 0.0, 0.0), "y" to project3(0.0, axLen, 0.0), "z" to project3(0.0, 0.0, axLen))) {
            items.add(Shape.Line(px(o), py(o), px(d), py(d), c.muted, 1.5, true))
            items.add(Shape.Label(px(d) + 6.0, py(d) - 6.0, name, 18.0, c.muted))
        }
        val colours = listOf(c.blue, c.green, c.accent)
        val legend = ArrayList<Triple<String, Int, Int>>()
        for ((name, p, ci) in proj) {
            val col = colours[ci.coerceIn(0, 2)]
            val x1 = px(p); val y1 = py(p)
            items.add(Shape.Line(px(o), py(o), x1, y1, col, 6.0))
            val dx = x1 - px(o); val dy = y1 - py(o)
            val len = sqrt(dx * dx + dy * dy)
            if (len > 14.0) {
                val ux = dx / len; val uy = dy / len
                val hx = x1 - ux * 26.0; val hy = y1 - uy * 26.0
                items.add(Shape.Poly(listOf(x1, hx - uy * 12.0, hx + uy * 12.0), listOf(y1, hy + ux * 12.0, hy - ux * 12.0), col, col, 1.0))
            }
            items.add(Shape.Dot(px(o), py(o), 6.0, c.text))
            val v = items3.first { it.first == name }.second
            // Only the short name sits at the tip; the numbers go to a legend in the corner, so labels never overlap
            items.add(Shape.Label(x1 + 10.0, y1 - 10.0, name, 22.0, col, true))
            legend.add(Triple(name + " = (" + axisLabel(v.first) + ", " + axisLabel(v.second) + ", " + axisLabel(v.third) + ")", col, 0))
        }
        legend.forEachIndexed { i, (text, col, _) -> items.add(Shape.Label(24.0, 34.0 + i * 28.0, text, 20.0, col, true)) }
        return items
    }

    /**
     * The Argand plane: each named complex number (re, im) is an arrow from the origin with a dot and its name; the real and
     * imaginary axes are thin lines. Null when there is nothing to draw.
     */
    fun argand(points: List<Pair<String, Pair<Double, Double>>>, dark: Boolean): List<Shape>? {
        val pts = points.filter { it.second.first.isFinite() && it.second.second.isFinite() }
        if (pts.isEmpty()) return null
        val c = BoardColors(dark)
        val ext = max(pts.maxOf { max(kotlin.math.abs(it.second.first), kotlin.math.abs(it.second.second)) }, 1e-9) * 1.25
        val cx = W / 2; val cy = H / 2
        val scale = min((W / 2 - 90.0) / ext, (H / 2 - 50.0) / ext)
        val items = ArrayList<Shape>()
        items.add(Shape.Line(40.0, cy, W - 40.0, cy, c.muted, 1.5, true))
        items.add(Shape.Line(cx, 24.0, cx, H - 24.0, c.muted, 1.5, true))
        items.add(Shape.Label(W - 70.0, cy - 10.0, "Re", 18.0, c.muted))
        items.add(Shape.Label(cx + 8.0, 40.0, "Im", 18.0, c.muted))
        val colours = listOf(c.blue, c.green, c.accent)
        pts.forEachIndexed { i, (name, p) ->
            val col = colours[i % colours.size]
            val x1 = cx + p.first * scale; val y1 = cy - p.second * scale
            items.add(Shape.Line(cx, cy, x1, y1, col, 5.0))
            val dx = x1 - cx; val dy = y1 - cy
            val len = sqrt(dx * dx + dy * dy)
            if (len > 14.0) {
                val ux = dx / len; val uy = dy / len
                val hx = x1 - ux * 24.0; val hy = y1 - uy * 24.0
                items.add(Shape.Poly(listOf(x1, hx - uy * 11.0, hx + uy * 11.0), listOf(y1, hy + ux * 11.0, hy - ux * 11.0), col, col, 1.0))
            }
            items.add(Shape.Dot(x1, y1, 6.0, col))
            items.add(Shape.Label(x1 + 10.0, y1 - 10.0, name, 22.0, col, true))
            // The numbers go to a legend in the corner, so labels never overlap
            items.add(Shape.Label(24.0, 34.0 + i * 28.0, name + " = " + axisLabel(p.first) + (if (p.second < 0) " − " else " + ") + axisLabel(kotlin.math.abs(p.second)) + "i", 20.0, col, true))
        }
        return items
    }

    /**
     * A track: the line through [points] (metres east/north), a dot and the leg length at each bend, start and end marks,
     * and a scale bar. Null when there are fewer than 2 points.
     */
    fun track(points: List<Pair<Double, Double>>, dark: Boolean, unitName: String = "m", unitPerMetre: Double = 1.0): List<Shape>? {
        if (points.size < 2) return null
        val c = BoardColors(dark)
        val minX = points.minOf { it.first }; val maxX = points.maxOf { it.first }
        val minY = points.minOf { it.second }; val maxY = points.maxOf { it.second }
        val sx = if (maxX > minX) maxX - minX else 1.0
        val sy = if (maxY > minY) maxY - minY else 1.0
        val padX = 80.0; val padTop = 50.0; val padBottom = 70.0
        val scale = min((W - 2 * padX) / sx, (H - padTop - padBottom) / sy)
        val offX = (W - sx * scale) / 2 - minX * scale
        val offY = padTop + ((H - padTop - padBottom) - sy * scale) / 2 + maxY * scale
        fun px(x: Double) = offX + x * scale
        fun py(y: Double) = offY - y * scale
        val items = ArrayList<Shape>()
        for (i in 0 until points.size - 1) {
            val a = points[i]; val b = points[i + 1]
            items.add(Shape.Line(px(a.first), py(a.second), px(b.first), py(b.second), c.blue, 6.0))
        }
        for (i in 0 until points.size - 1) {
            val a = points[i]; val b = points[i + 1]
            val len = sqrt((b.first - a.first).let { it * it } + (b.second - a.second).let { it * it })
            val mx = (px(a.first) + px(b.first)) / 2; val my = (py(a.second) + py(b.second)) / 2
            items.add(Shape.Box(mx - 48.0, my - 30.0, 96.0, 28.0, 14.0, c.bg, c.blue, 1.5))
            items.add(Shape.Label(mx, my - 10.0, ResultScenes.fmt(len * unitPerMetre) + " " + unitName, 18.0, c.text, true, 1))
        }
        points.forEachIndexed { i, p ->
            val start = i == 0; val end = i == points.lastIndex
            items.add(Shape.Dot(px(p.first), py(p.second), if (start || end) 12.0 else 8.0, if (start) c.green else if (end) c.red else c.accent, c.bg, 3.0))
        }
        val s0 = points.first(); val e0 = points.last()
        items.add(Shape.Label(px(s0.first), py(s0.second) + 34.0, "Start", 20.0, c.green, true, 1))
        items.add(Shape.Label(px(e0.first), py(e0.second) + 34.0, "End", 20.0, c.red, true, 1))
        // Scale bar of a round length
        val bar = niceStep(max(sx, sy) / 3.0, 1).coerceAtLeast(0.001)
        items.add(Shape.Line(padX, H - 24.0, padX + bar * scale, H - 24.0, c.text, 4.0))
        items.add(Shape.Label(padX + bar * scale + 12.0, H - 17.0, ResultScenes.fmt(bar * unitPerMetre) + " " + unitName, 18.0, c.muted))
        return items
    }

    /** Length of a track through [points] (metres). */
    fun trackLength(points: List<Pair<Double, Double>>): Double {
        var sum = 0.0
        for (i in 0 until points.size - 1) {
            val dx = points[i + 1].first - points[i].first
            val dy = points[i + 1].second - points[i].second
            sum += sqrt(dx * dx + dy * dy)
        }
        return sum
    }
}
