package com.lantechbd.onemate.engine

import kotlin.math.abs

/** v0.1.458: two boxes of the home page that turn into each other under the finger, round and round. All numbers are in pixels. */
object RingMath {
    /**
     * Does the box turn when the finger is lifted? [at] = how far it was drawn (minus = to the left), [speed] = its last speed in pixels for a
     * millisecond, [step] = the whole way, [slop] = how far a finger may shake. A third of the way turns it, unless the finger was already going back;
     * a quick stroke turns it after a short way too.
     */
    fun turns(at: Float, speed: Float, step: Float, slop: Float): Boolean {
        val way = abs(at)
        val along = if (at < 0f) -speed else speed
        return way > step * 0.33f && along > -0.3f || way > slop * 2f && along > 0.0008f * step
    }

    /**
     * Is the touch meant for the side? null while it is not clear. false = it belongs to the page that scrolls up and down; that page takes it at the
     * same [slop], so a slanting stroke can never move both.
     */
    fun sideways(x: Float, y: Float, slop: Float): Boolean? = when {
        abs(x) > slop && abs(x) >= abs(y) * 1.4f -> true
        abs(y) >= slop -> false
        else -> null
    }

    /** The height between the two boxes: [one] is the one that stands, [two] the one that comes, [part] from 0 to 1. */
    fun height(one: Int, two: Int, part: Float): Int = Math.round(one + (two - one) * part.coerceIn(0f, 1f))
}
