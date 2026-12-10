package com.lantechbd.onemate.engine

/** Numbers behind the Graph tool: samples of a function, roots, extremes and crossings inside a window. */
object GraphMath {
    /** One function value; NaN or infinity means "no value here". */
    fun safe(f: (Double) -> Double, x: Double): Double =
        try { f(x).let { if (it.isNaN() || it.isInfinite()) Double.NaN else it } } catch (e: Exception) { Double.NaN }

    /** [count] equally spaced samples of [f] over [xMin, xMax]. */
    fun sample(f: (Double) -> Double, xMin: Double, xMax: Double, count: Int): DoubleArray =
        DoubleArray(count) { i -> safe(f, xMin + (xMax - xMin) * i / (count - 1)) }

    private fun bisect(f: (Double) -> Double, lo0: Double, hi0: Double): Double {
        var lo = lo0
        var hi = hi0
        var flo = safe(f, lo)
        repeat(80) {
            val mid = (lo + hi) / 2
            val fm = safe(f, mid)
            if (fm.isNaN()) return mid
            if ((fm < 0) == (flo < 0)) { lo = mid; flo = fm } else hi = mid
        }
        return (lo + hi) / 2
    }

    /** The x values in [xMin, xMax] where [f] crosses zero (a jump over zero, like in 1/x, is not a root). */
    fun roots(f: (Double) -> Double, xMin: Double, xMax: Double, steps: Int = 600): List<Double> {
        val out = ArrayList<Double>()
        var px = xMin
        var py = safe(f, px)
        for (i in 1..steps) {
            val x = xMin + (xMax - xMin) * i / steps
            val y = safe(f, x)
            if (!py.isNaN() && !y.isNaN()) {
                if (py == 0.0) out.add(px)
                else if ((py < 0) != (y < 0) && y != 0.0) {
                    val r = bisect(f, px, x)
                    // A real root has a small value there; a pole does not
                    if (Math.abs(safe(f, r)) < 1e-6 * Math.max(1.0, Math.abs(py) + Math.abs(y))) out.add(r)
                }
            }
            px = x; py = y
        }
        if (!py.isNaN() && py == 0.0) out.add(px)
        return out.distinct()
    }

    /** Lowest (max = false) or highest (max = true) point inside the window: x and f(x), or null. */
    fun extreme(f: (Double) -> Double, xMin: Double, xMax: Double, max: Boolean, steps: Int = 800): Pair<Double, Double>? {
        val sign = if (max) -1.0 else 1.0
        val g = { x: Double -> sign * safe(f, x) }
        var bestI = -1
        var best = Double.POSITIVE_INFINITY
        for (i in 0..steps) {
            val v = g(xMin + (xMax - xMin) * i / steps)
            if (!v.isNaN() && v < best) { best = v; bestI = i }
        }
        if (bestI < 0) return null
        val h = (xMax - xMin) / steps
        var lo = Math.max(xMin, xMin + h * (bestI - 1))
        var hi = Math.min(xMax, xMin + h * (bestI + 1))
        val phi = (Math.sqrt(5.0) - 1) / 2
        repeat(100) {
            val a = hi - phi * (hi - lo)
            val b = lo + phi * (hi - lo)
            val ga = g(a); val gb = g(b)
            if (ga.isNaN() || gb.isNaN()) return@repeat
            if (ga < gb) hi = b else lo = a
        }
        val x = (lo + hi) / 2
        val y = safe(f, x)
        return if (y.isNaN()) null else x to y
    }

    /** Slope of [f] at x. */
    fun slope(f: (Double) -> Double, x: Double): Double {
        val h = 1e-5 * Math.max(1.0, Math.abs(x))
        return (safe(f, x + h) - safe(f, x - h)) / (2 * h)
    }

    /** Area under [f] from a to b (Simpson, 2000 steps). */
    fun area(f: (Double) -> Double, a: Double, b: Double): Double {
        val n = 2000
        val h = (b - a) / n
        var s = safe(f, a) + safe(f, b)
        for (i in 1 until n) s += (if (i % 2 == 1) 4 else 2) * safe(f, a + i * h)
        return s * h / 3
    }

    /** "Nice" grid step for a span: 1, 2 or 5 times a power of ten. */
    fun niceStep(span: Double, target: Int = 6): Double {
        val raw = span / target
        val p = Math.pow(10.0, Math.floor(Math.log10(raw)))
        val m = raw / p
        return p * when { m < 1.5 -> 1.0; m < 3.5 -> 2.0; m < 7.5 -> 5.0; else -> 10.0 }
    }
}
