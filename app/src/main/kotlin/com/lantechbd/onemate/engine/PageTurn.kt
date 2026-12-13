package com.lantechbd.onemate.engine

import kotlin.math.PI
import kotlin.math.sin

/** Geometry and rules of the page-turn animation shown when a sideways swipe switches the keypad. */
object PageTurn {
    /** Share of the page that must be turned for a slow lift to finish the turn. */
    const val COMMIT = 0.98f
    /** A lift faster than this (dp per millisecond) decides by its direction alone. */
    const val FLICK = 0.45f

    /**
     * How much of the page is turned (0..1) after a sideways drag of [drag] pixels. A forward turn is a drag to the left,
     * a backward turn a drag to the right.
     */
    fun progress(drag: Float, width: Float, forward: Boolean): Float {
        if (width <= 0f) return 0f
        val along = if (forward) -drag else drag
        // v0.1.236: progress 1 = 0.51 of the width, so with COMMIT 0.98 the finger must travel 50% of the width to finish the turn
        return (along / (width * 0.51f)).coerceIn(0f, 1f)
    }

    /** True when lifting the finger completes the turn. [speed] is positive in the direction of the turn. */
    // A fast flick does not count: the finger has to travel 50% of the width (progress 1 = 0.51 of the width)
    fun completes(progress: Float, speed: Float): Boolean = progress >= COMMIT

    /**
     * The fold line of a page [width] x [height]: its x at the top edge and at the bottom edge. The lower corner leads, so the
     * fold slants while the page is on its way. A backward turn is the mirror picture and starts at the left edge.
     */
    fun fold(progress: Float, width: Float, forward: Boolean): Pair<Float, Float> {
        val p = progress.coerceIn(0f, 1f)
        val bend = 0.36f * width * sin(PI.toFloat() * p)
        val top = width * (1f - p) + bend * 0.45f
        val bottom = width * (1f - p) - bend * 0.55f
        return if (forward) top to bottom else (width - top) to (width - bottom)
    }

    /** Mirror picture of the point ([x], [y]) across the fold line from ([top], 0) to ([bottom], [height]). */
    fun reflect(x: Float, y: Float, top: Float, bottom: Float, height: Float): Pair<Float, Float> {
        val dx = bottom - top
        val len = dx * dx + height * height
        if (len <= 0f) return x to y
        val along = ((x - top) * dx + y * height) / len
        return (2f * (top + along * dx) - x) to (2f * (along * height) - y)
    }

    /**
     * The corners of the turned part of the page as it lies after the fold: the piece of the page beyond the fold line
     * (right of it for a forward turn, left of it for a backward one), mirrored across that line. Empty while nothing is turned.
     */
    fun flap(top: Float, bottom: Float, width: Float, height: Float, forward: Boolean): List<Pair<Float, Float>> {
        val corners = listOf(0f to 0f, width to 0f, width to height, 0f to height)
        // Above zero = on the turned side of the line
        fun side(p: Pair<Float, Float>): Float {
            val d = p.first - (top + (bottom - top) * p.second / height)
            return if (forward) d else -d
        }
        val part = ArrayList<Pair<Float, Float>>()
        for (i in corners.indices) {
            val a = corners[i]
            val b = corners[(i + 1) % corners.size]
            val sa = side(a)
            val sb = side(b)
            if (sa > 0f) part.add(a)
            if ((sa > 0f) != (sb > 0f)) {
                val k = sa / (sa - sb)
                part.add((a.first + (b.first - a.first) * k) to (a.second + (b.second - a.second) * k))
            }
        }
        return part.map { reflect(it.first, it.second, top, bottom, height) }
    }
}
