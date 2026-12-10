package com.lantechbd.onemate.engine

import kotlin.math.asin
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.hypot
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Maths of the Measure tool: a picture measured against a known object, and height or distance from two sight angles.
 * No Android classes here, so it can be tested on its own.
 */
object MeasureMath {
    /** Common units, each as millimetres. */
    val UNITS: List<Pair<String, Double>> = listOf(
        "mm" to 1.0, "cm" to 10.0, "m" to 1000.0, "km" to 1_000_000.0,
        "in" to 25.4, "ft" to 304.8, "yd" to 914.4, "mi" to 1_609_344.0,
        "µm" to 0.001, "nm" to 1e-6, "Å" to 1e-7, "mil" to 0.0254, "dm" to 100.0,
        "fathom" to 1828.8, "chain" to 20_116.8, "furlong" to 201_168.0, "nmi" to 1_852_000.0,
        "AU" to 1.495978707e14, "ly" to 9.4607304725808e18, "pc" to 3.0856775814913673e19,
        "হাত" to 457.2, "গজ" to 914.4,
    )

    /** Index of the unit called [name] in [UNITS]; millimetre (0) when the name is unknown. */
    fun unitIndex(name: String): Int = UNITS.indexOfFirst { it.first == name }.let { if (it < 0) 0 else it }

    /** Length between two points of a picture, in pixels. */
    fun pixels(x1: Double, y1: Double, x2: Double, y2: Double): Double = hypot(x2 - x1, y2 - y1)

    /**
     * Real length of a target, from a reference object seen in the same picture: [refReal] is the real length of the
     * reference, [refPixels] and [targetPixels] their lengths in pixels. Null when the reference has no length.
     */
    fun fromReference(refReal: Double, refPixels: Double, targetPixels: Double): Double? =
        if (refPixels <= 0.0 || refReal <= 0.0) null else refReal * targetPixels / refPixels

    /** Elevation of the camera direction above the horizontal, in degrees, from the accelerometer (back camera looks along -z). */
    fun elevationDegrees(ax: Double, ay: Double, az: Double): Double {
        val g = sqrt(ax * ax + ay * ay + az * az)
        if (g < 1e-6) return 0.0
        return Math.toDegrees(asin((-az / g).coerceIn(-1.0, 1.0)))
    }

    /** Height of an object whose top and bottom were sighted at [topDeg] and [bottomDeg] (above the horizon positive) from [distance] away. */
    fun heightFromAngles(distance: Double, topDeg: Double, bottomDeg: Double): Double? {
        if (topDeg >= 90.0 || bottomDeg <= -90.0 || topDeg <= bottomDeg) return null
        return distance * (tan(Math.toRadians(topDeg)) - tan(Math.toRadians(bottomDeg)))
    }

    /** Distance to an object of known [height], sighted at its top and bottom. */
    fun distanceFromAngles(height: Double, topDeg: Double, bottomDeg: Double): Double? {
        val per = heightFromAngles(1.0, topDeg, bottomDeg) ?: return null
        return if (per <= 0.0) null else height / per
    }

    /** Distance along the ground to a point on the ground sighted at [downDeg] below the horizon, from a camera at [eyeHeight]. */
    fun groundDistance(eyeHeight: Double, downDeg: Double): Double? {
        if (downDeg >= 0.0 || downDeg <= -90.0) return null
        return eyeHeight / tan(Math.toRadians(-downDeg))
    }

    /** Angle of a slope in degrees from a rise and a run. */
    fun slopeDegrees(rise: Double, run: Double): Double? = if (run == 0.0) null else Math.toDegrees(atan(rise / run))

    /** Writes a length in millimetres in the chosen unit (index into [UNITS]). */
    fun inUnit(mm: Double, unit: Int): Double = mm / UNITS[unit.coerceIn(0, UNITS.lastIndex)].second

    /** Distance between two 3D points (metres in, metres out). */
    fun distance3(a: DoubleArray, b: DoubleArray): Double =
        sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]))

    /** Length of a path through the points; [closed] adds the side from the last point back to the first. */
    fun pathLength(points: List<DoubleArray>, closed: Boolean): Double {
        if (points.size < 2) return 0.0
        var sum = 0.0
        for (i in 1 until points.size) sum += distance3(points[i - 1], points[i])
        if (closed && points.size > 2) sum += distance3(points.last(), points.first())
        return sum
    }

    /** Area of a flat polygon given by 3D corners in order (Newell's method; works in any plane). */
    fun polygonArea3(points: List<DoubleArray>): Double {
        if (points.size < 3) return 0.0
        var nx = 0.0; var ny = 0.0; var nz = 0.0
        for (i in points.indices) {
            val p = points[i]; val q = points[(i + 1) % points.size]
            nx += (p[1] - q[1]) * (p[2] + q[2])
            ny += (p[2] - q[2]) * (p[0] + q[0])
            nz += (p[0] - q[0]) * (p[1] + q[1])
        }
        return 0.5 * sqrt(nx * nx + ny * ny + nz * nz)
    }

    /** Height difference between two points (the y axis is up in AR world space). */
    fun verticalDelta(a: DoubleArray, b: DoubleArray): Double = abs(b[1] - a[1])

    /** Distance along the ground between two points (the y axis is up). */
    fun horizontalDistance(a: DoubleArray, b: DoubleArray): Double = hypot(b[0] - a[0], b[2] - a[2])

    /** Great-circle distance in metres between two GPS positions. */
    fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_008.8
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /**
     * Projects a world point to the screen with a column-major 4x4 view-projection matrix (as in android.opengl.Matrix).
     * Returns x and y in pixels, or null when the point is behind the camera.
     */
    fun project(viewProj: FloatArray, x: Double, y: Double, z: Double, width: Double, height: Double): DoubleArray? {
        val m = viewProj
        val cx = m[0] * x + m[4] * y + m[8] * z + m[12]
        val cy = m[1] * x + m[5] * y + m[9] * z + m[13]
        val cw = m[3] * x + m[7] * y + m[11] * z + m[15]
        if (cw <= 1e-6) return null
        return doubleArrayOf((cx / cw * 0.5 + 0.5) * width, (1.0 - (cy / cw * 0.5 + 0.5)) * height)
    }
}
