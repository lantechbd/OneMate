package com.lantechbd.onemate.engine

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor

/**
 * The wheel between the two buttons of the on-screen mouse: how a finger turns it, how far the page scrolls and how it keeps
 * spinning after a flick. Finger distances are in dp and speeds in dp per millisecond; a positive value means "finger moves down".
 */
object MouseWheel {
    /** Finger travel of one notch (one light tick). */
    const val NOTCH_DP = 8f
    /** The drawn ridges roll with the finger. */
    const val DEGREES_PER_DP = 2.86f
    /** A lift faster than this keeps the wheel spinning. */
    const val FLING_START = 0.25f
    /** The spin ends below this speed. */
    const val FLING_STOP = 0.03f
    /** Time constant of the slow-down in milliseconds. */
    const val FLING_TIME = 325f
    const val MAX_SPEED = 3f

    /** How far the page moves for a finger distance on the wheel, with the scroll-speed bar of the settings (0-100 %). */
    fun scrollDistance(fingerDp: Float, speedPercent: Float): Float = fingerDp * 2f * MouseTuning.scrollFactor(speedPercent)

    /** The new turn angle of the drawing, kept inside 0..360. */
    fun turned(phase: Float, fingerDp: Float): Float = ((phase + fingerDp * DEGREES_PER_DP) % 360f + 360f) % 360f

    /** The notch the wheel is in after [travelDp] in total; a change of this number is one tick. */
    fun notch(travelDp: Float): Int = floor(travelDp / NOTCH_DP).toInt()

    /** Distance covered by a spinning wheel during [ms], starting at [speed]. */
    fun spinDistance(speed: Float, ms: Float): Float = speed * FLING_TIME * (1f - exp(-ms / FLING_TIME))

    /** Speed of a spinning wheel after [ms]. */
    fun spinSpeed(speed: Float, ms: Float): Float = speed * exp(-ms / FLING_TIME)

    /** True while a spin is still worth showing. */
    fun spinning(speed: Float): Boolean = abs(speed) >= FLING_STOP

    /** Zoom step of a drawing (a graph) under the pointer: rolling forward (finger up) zooms in, as on a computer. */
    fun zoom(fingerDp: Float): Float = exp(-fingerDp * 0.012f)
}

/** Measures how fast the finger on the wheel moves, from the last few steps. */
class WheelSpeed {
    private val steps = ArrayList<Pair<Long, Float>>()

    fun start(time: Long) {
        steps.clear()
        steps.add(time to 0f)
    }

    fun add(time: Long, dp: Float) {
        steps.add(time to dp)
        while (steps.size > 2 && time - steps[0].first > WINDOW_MS) steps.removeAt(0)
    }

    /** Speed when the finger lifts at [time]; 0 when it rested before lifting. */
    fun speed(time: Long): Float {
        if (steps.size < 2 || time - steps.last().first > REST_MS) return 0f
        val span = (steps.last().first - steps.first().first).coerceAtLeast(8L)
        var sum = 0f
        for (i in 1 until steps.size) sum += steps[i].second
        return (sum / span).coerceIn(-MouseWheel.MAX_SPEED, MouseWheel.MAX_SPEED)
    }

    private companion object {
        const val WINDOW_MS = 90L
        const val REST_MS = 60L
    }
}
