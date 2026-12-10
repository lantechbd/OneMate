package com.lantechbd.onemate.engine

import java.util.Locale
import kotlin.math.roundToInt

/** Turns the 0-100 % bars of the on-screen mouse settings into real values. 50 % is the standard value of every bar. */
object MouseTuning {
    const val DEFAULT = 50f

    /** A bar value kept inside 0..100 and rounded to one decimal place. */
    fun snap(percent: Float): Float = ((percent.coerceIn(0f, 100f) * 10f).roundToInt()) / 10f

    /** "50%" for a whole value, "50.5%" otherwise. */
    fun percentText(percent: Float): String {
        val p = snap(percent)
        return if (p == p.roundToInt().toFloat()) "${p.roundToInt()}%" else String.format(Locale.US, "%.1f%%", p)
    }

    /**
     * Pointer travel for one unit of finger travel. [fingerSpeed] is the length of this finger step divided by 3 dp.
     * Speed sets the overall size; acceleration 0 % is a straight 1:1 style movement, higher values make a slow finger
     * precise and a quick finger travel far.
     */
    fun gain(speed: Float, acceleration: Float, fingerSpeed: Float): Float {
        val base = 0.25f + snap(speed) / 100f * 1.5f
        val a = snap(acceleration) / 100f
        val flat = 1.8f - 0.9f * (a * 2f).coerceAtMost(1f)
        return base * (flat + fingerSpeed.coerceIn(0f, 3.5f) * a * 2f)
    }

    /** Longest gap of a double click in ms: 0 % = 800 (slow clicks still count), 50 % = 500, 100 % = 200. */
    fun doubleClickMs(speed: Float): Int = (800f - snap(speed) * 6f).roundToInt()

    /** Distance scrolled for one unit of two-finger travel: 0 % = 0.25, 50 % = 1.5, 100 % = 5. */
    fun scrollFactor(speed: Float): Float {
        val p = snap(speed)
        return if (p <= 50f) 0.25f + p / 50f * 1.25f else 1.5f + (p - 50f) / 50f * 3.5f
    }

    /** Pointer size in dp: 0 % = 22, 50 % = 34, 100 % = 46. */
    fun pointerDp(size: Float): Float = 22f + snap(size) * 0.24f
}
