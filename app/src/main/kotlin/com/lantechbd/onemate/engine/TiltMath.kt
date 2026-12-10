package com.lantechbd.onemate.engine

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.math.tan

/** Maths for the Tilt tool: slope readings, the error range of a height, feet-inch text and a steadiness meter. */
object TiltMath {
    /** Angle between the back of the phone and the level, 0 when it lies flat and 90 when it stands upright (any direction). */
    fun flatTilt(ax: Double, ay: Double, az: Double): Double {
        val g = sqrt(ax * ax + ay * ay + az * az)
        if (g < 1e-6) return 0.0
        return Math.toDegrees(acos((abs(az) / g).coerceIn(0.0, 1.0)))
    }

    /** Slope as a percent (rise per 100 of run), or null when the slope is too steep to be useful. */
    fun percent(deg: Double): Double? = if (deg >= 89.0) null else 100.0 * tan(Math.toRadians(deg))

    /** Roof pitch: rise per 12 of run. */
    fun riseIn12(deg: Double): Double? = if (deg >= 89.0) null else 12.0 * tan(Math.toRadians(deg))

    /** Run per 1 of rise (the "1 : x" form), or null when the surface is almost level. */
    fun runPerRise(deg: Double): Double? = if (deg < 0.05) null else 1.0 / tan(Math.toRadians(deg))

    /** Height of an object whose top is sighted at [topDeg] from [distance] away, with the eye at [eye] above its bottom. */
    fun heightWithEye(distance: Double, topDeg: Double, eye: Double): Double? =
        if (topDeg >= 89.5) null else eye + distance * tan(Math.toRadians(topDeg))

    /** Smallest and largest height when each sighting may be off by [errDeg] degrees. */
    fun heightRange(distance: Double, topDeg: Double, bottomDeg: Double, errDeg: Double): DoubleArray? {
        val low = MeasureMath.heightFromAngles(distance, topDeg - errDeg, bottomDeg + errDeg)
        val high = MeasureMath.heightFromAngles(distance, topDeg + errDeg, bottomDeg - errDeg)
        val mid = MeasureMath.heightFromAngles(distance, topDeg, bottomDeg) ?: return null
        return doubleArrayOf(low ?: 0.0, mid, high ?: mid)
    }

    /** A length in millimetres as feet, inches and a sixteenth fraction, for example 5 ft 7 1/2 in. */
    fun feetInches(mm: Double): String {
        val sign = if (mm < 0) "-" else ""
        val sixteenths = (abs(mm) / 25.4 * 16.0).roundToInt()
        val feet = sixteenths / (16 * 12)
        val rest = sixteenths % (16 * 12)
        val inches = rest / 16
        var num = rest % 16
        var den = 16
        while (num != 0 && num % 2 == 0) { num /= 2; den /= 2 }
        val frac = if (num == 0) "" else " $num/$den"
        return sign + (if (feet > 0) "$feet ft " else "") + "$inches$frac in"
    }

    /** Signed height difference in metres from [a] to [b] (points are x, y up, z in metres). */
    fun riseOfSide(a: DoubleArray, b: DoubleArray): Double = b[1] - a[1]

    /** How steeply the side from [a] to [b] climbs, in degrees from the level (0 for a level side). */
    fun slopeOfSide(a: DoubleArray, b: DoubleArray): Double {
        val run = Math.hypot(b[0] - a[0], b[2] - a[2])
        return Math.toDegrees(Math.atan2(abs(b[1] - a[1]), run))
    }

    /** Keeps the last readings and tells when the phone is held steady; [average] is the value to capture. */
    class SteadyMeter(private val size: Int = 20, private val tolerance: Double = 0.3) {
        private val window = ArrayDeque<Double>()
        fun add(v: Double) { window.addLast(v); while (window.size > size) window.removeFirst() }
        fun clear() = window.clear()
        val steady: Boolean get() = window.size >= size && (window.max() - window.min()) <= tolerance
        val average: Double get() = if (window.isEmpty()) 0.0 else window.sum() / window.size
        /** 0..1: how close the readings are to steady, for a progress ring. */
        val quality: Double get() = if (window.size < size) window.size.toDouble() / size * 0.5 else (1.0 - ((window.max() - window.min()) / (tolerance * 4)).coerceIn(0.0, 1.0)).coerceAtLeast(0.0)
    }
}
