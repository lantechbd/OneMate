package com.lantechbd.onemate.engine

/** Carries a curve from the Statistics tool to the Graph tool, and remembers where to come back to. */
object GraphHandOff {
    /** The curve to draw and the window that shows the data points. */
    class Curve(val expr: String, val xMin: Double, val xMax: Double, val yMin: Double, val yMax: Double)

    private var waiting: Curve? = null
    private var backTo: Int? = null

    /** [kind] is the statistics curve kind that was open, so that Back shows it again. */
    fun send(curve: Curve, kind: Int) {
        waiting = curve
        backTo = kind
    }

    /** The waiting curve, handed out once. */
    fun take(): Curve? = waiting.also { waiting = null }

    /** The statistics kind to show again, handed out once. */
    fun takeKind(): Int? = backTo.also { backTo = null }

    /** A curve with a window around the data points, with some free room on every side. */
    fun around(expr: String, xs: List<Double>, ys: List<Double>): Curve {
        fun range(values: List<Double>): Pair<Double, Double> {
            val good = values.filter { !it.isNaN() && !it.isInfinite() }
            val lo = good.minOrNull() ?: return -10.0 to 10.0
            val hi = good.maxOrNull() ?: return -10.0 to 10.0
            val room = if (hi > lo) (hi - lo) * 0.15 else 1.0
            return (lo - room) to (hi + room)
        }
        val x = range(xs)
        val y = range(ys)
        return Curve(expr, x.first, x.second, y.first, y.second)
    }
}
