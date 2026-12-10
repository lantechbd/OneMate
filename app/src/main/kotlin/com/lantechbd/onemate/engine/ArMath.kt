package com.lantechbd.onemate.engine

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.log10

/**
 * Maths for the camera Measure screen that needs no Android classes: steadying the aimed point, calibration with a
 * known object, number precision, and choosing which photo shows the most pins. Distances are in metres.
 */
object ArMath {
    /** Middle value of the numbers (the mean of the two middle ones for an even count); 0 when empty. */
    fun median(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val s = values.sorted()
        val m = s.size / 2
        return if (s.size % 2 == 1) s[m] else (s[m - 1] + s[m]) / 2.0
    }

    /** Median of each axis of 3D points; null when empty. */
    fun medianPoint(points: List<DoubleArray>): DoubleArray? {
        if (points.isEmpty()) return null
        return doubleArrayOf(median(points.map { it[0] }), median(points.map { it[1] }), median(points.map { it[2] }))
    }

    /**
     * Factor that makes a measured length equal a known one: [known] / [measured]. Null when either is not positive or
     * the factor is outside 0.5..2 (then the reading was probably wrong, not the scale).
     */
    fun calibrationFactor(known: Double, measured: Double): Double? {
        if (known <= 0.0 || measured <= 0.0) return null
        val f = known / measured
        return if (f in 0.5..2.0) f else null
    }

    /** A point scaled about the origin by [k] (distances grow by k, areas by k squared). */
    fun scaled(p: DoubleArray, k: Double): DoubleArray = doubleArrayOf(p[0] * k, p[1] * k, p[2] * k)

    /** Decimals that show about one millimetre in a unit that is [unitMm] millimetres long (mm 0, cm 1, m 3, in 2). */
    fun decimalsFor(unitMm: Double): Int {
        if (unitMm <= 1.0) return 0
        return ceil(log10(unitMm)).toInt().coerceIn(0, 9)
    }

    /** Inches and feet text for a length in metres, like 1 ft 5.6 in; plain inches below one foot. */
    fun feetInches(metres: Double): String {
        val totalIn = metres * 1000.0 / 25.4
        if (totalIn < 12.0) return String.format(java.util.Locale.US, "%.1f in", totalIn)
        var ft = (totalIn / 12.0).toInt()
        var inch = Math.round((totalIn - ft * 12.0) * 10.0) / 10.0
        if (inch >= 12.0) { ft += 1; inch = 0.0 }
        return String.format(java.util.Locale.US, "%d ft %.1f in", ft, inch)
    }

    /**
     * The index of the photo that sees the most of the [visible] counts (ties go to the later photo, which is the
     * newest). -1 when there are no photos.
     */
    fun bestPhoto(visible: List<Int>): Int {
        var best = -1
        var most = -1
        for (i in visible.indices) if (visible[i] >= most) { most = visible[i]; best = i }
        return best
    }

    /** Closer than this (metres) the depth of the phone is unreliable, so pinning is blocked. */
    const val MIN_RANGE = 0.35

    /** True when a point at [metres] from the camera is too close to be read well. */
    fun tooClose(metres: Double?): Boolean = metres != null && metres < MIN_RANGE

    /** The word for the number of sides: "1 side", "3 sides". */
    fun sidesWord(n: Int): String = if (n == 1) "1 side" else "$n sides"

    /** Where a point is along a measured line: [travelled] from the start, of [total]; [offset] is its distance from the line. */
    class AlongPos(val travelled: Double, val total: Double, val offset: Double)

    /**
     * The place on the measured line (pins joined in order, closed back to the first when [closed]) that is nearest to [p],
     * or null when [p] is farther than [maxOffset] metres from the line. Used to show how far along the line the phone points.
     */
    fun along(points: List<DoubleArray>, closed: Boolean, p: DoubleArray, maxOffset: Double = 0.25): AlongPos? {
        if (points.size < 2) return null
        val segs = ArrayList<Pair<DoubleArray, DoubleArray>>()
        for (i in 1 until points.size) segs.add(points[i - 1] to points[i])
        if (closed && points.size >= 3) segs.add(points.last() to points.first())
        val total = segs.sumOf { MeasureMath.distance3(it.first, it.second) }
        var done = 0.0
        var best: AlongPos? = null
        for ((a, b) in segs) {
            val len = MeasureMath.distance3(a, b)
            if (len > 0.0) {
                val dx = b[0] - a[0]; val dy = b[1] - a[1]; val dz = b[2] - a[2]
                val t = (((p[0] - a[0]) * dx + (p[1] - a[1]) * dy + (p[2] - a[2]) * dz) / (len * len)).coerceIn(0.0, 1.0)
                val q = doubleArrayOf(a[0] + dx * t, a[1] + dy * t, a[2] + dz * t)
                val off = MeasureMath.distance3(q, p)
                if (best == null || off < best.offset) best = AlongPos(done + len * t, total, off)
            }
            done += len
        }
        return best?.takeIf { it.offset <= maxOffset }
    }

    /** Where a screen coordinate (-1..1) of a picture zoomed by [zoom] around [centre] comes from in the unzoomed picture. */
    fun zoomSource(x: Float, centre: Float, zoom: Float): Float = centre + (x - centre) / zoom

    /** The units in the order of the list: the [first] ones (those that exist) as given, then all others A to Z. */
    fun orderUnits(all: List<String>, first: List<String>): List<String> =
        first.filter { it in all } + all.filter { it !in first }.sortedWith(String.CASE_INSENSITIVE_ORDER)

    /** Radius of the aim ring in dp for a 0..100 % setting: 12 dp at 0 %, 40 dp at 100 %. */
    fun ringRadiusDp(percent: Int): Float = 12f + 28f * percent.coerceIn(0, 100) / 100f

    /** Radius of a pin dot in dp for a 0..100 % setting: 6 dp at 0 %, 16 dp at 100 %. */
    fun pinRadiusDp(percent: Int): Float = 6f + 10f * percent.coerceIn(0, 100) / 100f

    /** Whether a screen point lies inside a picture of [w] x [h] (with a margin in pixels). */
    fun inside(x: Double, y: Double, w: Double, h: Double, margin: Double = 0.0): Boolean =
        x >= margin && y >= margin && x <= w - margin && y <= h - margin

    /**
     * How the phone is held, from its three axes in the world (y is up): pitch is the angle of the viewing direction above
     * the horizon (0 = pointing straight ahead, -90 = pointing at the floor), roll is the sideways twist in degrees.
     */
    fun tilt(forward: DoubleArray, up: DoubleArray, right: DoubleArray): DoubleArray {
        val pitch = Math.toDegrees(Math.asin(forward[1].coerceIn(-1.0, 1.0)))
        val roll = Math.toDegrees(Math.atan2(right[1], up[1]))
        return doubleArrayOf(pitch, roll)
    }

    /** Angle of a line above (+) or below (-) the horizontal, in degrees; y is up. */
    fun slopeDeg(a: DoubleArray, b: DoubleArray): Double {
        val run = Math.hypot(b[0] - a[0], b[2] - a[2])
        return Math.toDegrees(Math.atan2(b[1] - a[1], run))
    }

    /** The angle at [b] between the lines to [a] and [c], in degrees (0..180). */
    fun cornerDeg(a: DoubleArray, b: DoubleArray, c: DoubleArray): Double {
        val u = doubleArrayOf(a[0] - b[0], a[1] - b[1], a[2] - b[2])
        val v = doubleArrayOf(c[0] - b[0], c[1] - b[1], c[2] - b[2])
        val lu = Math.sqrt(u[0] * u[0] + u[1] * u[1] + u[2] * u[2])
        val lv = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
        if (lu < 1e-9 || lv < 1e-9) return 0.0
        val cos = ((u[0] * v[0] + u[1] * v[1] + u[2] * v[2]) / (lu * lv)).coerceIn(-1.0, 1.0)
        return Math.toDegrees(Math.acos(cos))
    }

    /** The biggest distance in metres of any middle point from the straight line between the first and the last point. */
    fun maxDeviation(points: List<DoubleArray>): Double {
        if (points.size < 3) return 0.0
        val a = points.first(); val b = points.last()
        val d = doubleArrayOf(b[0] - a[0], b[1] - a[1], b[2] - a[2])
        val len = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2])
        if (len < 1e-9) return 0.0
        var worst = 0.0
        for (i in 1 until points.size - 1) {
            val p = points[i]
            val w = doubleArrayOf(p[0] - a[0], p[1] - a[1], p[2] - a[2])
            val cx = w[1] * d[2] - w[2] * d[1]
            val cy = w[2] * d[0] - w[0] * d[2]
            val cz = w[0] * d[1] - w[1] * d[0]
            worst = maxOf(worst, Math.sqrt(cx * cx + cy * cy + cz * cz) / len)
        }
        return worst
    }

    /** The biggest change of pitch or roll (degrees) between two readings; used to warn when the phone was held very differently. */
    fun angleSpread(a: DoubleArray, b: DoubleArray): Double = maxOf(Math.abs(a[0] - b[0]), Math.abs(a[1] - b[1]))

    /**
     * A crop frame (left, top, right, bottom in picture pixels) that holds every point in [xs], [ys] with a margin of
     * [margin] times the larger spread (at least 15 % of the picture's long side); the whole picture when there are no points.
     */
    fun cropRect(xs: List<Double>, ys: List<Double>, width: Double, height: Double, margin: Double): DoubleArray {
        if (xs.isEmpty() || xs.size != ys.size) return doubleArrayOf(0.0, 0.0, width, height)
        val minX = xs.min(); val maxX = xs.max(); val minY = ys.min(); val maxY = ys.max()
        val spread = maxOf(maxX - minX, maxY - minY, 0.15 * maxOf(width, height))
        val m = margin * spread
        val l = maxOf(0.0, minX - m); val t = maxOf(0.0, minY - m)
        val r = minOf(width, maxX + m); val b = minOf(height, maxY + m)
        if (r - l < 40.0 || b - t < 40.0) return doubleArrayOf(0.0, 0.0, width, height)
        return doubleArrayOf(l, t, r, b)
    }

    /**
     * Where the magnifier shows the picture: a square of side [side] around the spot ([x], [y]) in a picture of
     * [width] x [height] pixels, moved inward so it stays inside the picture. Returns left, top, right, bottom.
     */
    fun loupeSource(x: Double, y: Double, side: Double, width: Double, height: Double): DoubleArray {
        val s = minOf(side, width, height)
        val l = (x - s / 2).coerceIn(0.0, width - s)
        val t = (y - s / 2).coerceIn(0.0, height - s)
        return doubleArrayOf(l, t, l + s, t + s)
    }

    /**
     * The top-left corner of the magnifier bubble of size [size] for a finger at ([fx], [fy]) on a screen of [w] x [h]:
     * above the finger by [gap], moved to the side when the top is reached, and always fully on the screen.
     */
    fun loupePlace(fx: Double, fy: Double, size: Double, gap: Double, w: Double, h: Double): DoubleArray {
        var x = fx - size / 2
        var y = fy - gap - size
        if (y < 0.0) {
            // No room above: put it beside the finger, on the side with more room
            y = (fy - size / 2).coerceIn(0.0, maxOf(0.0, h - size))
            x = if (fx > w / 2) fx - gap - size else fx + gap
        }
        // A screen smaller than the bubble (e.g. before the first layout) must not give an empty range
        return doubleArrayOf(x.coerceIn(0.0, maxOf(0.0, w - size)), y.coerceIn(0.0, maxOf(0.0, h - size)))
    }
}

/**
 * Steadies the point under the aim ring: it keeps the last few readings and answers with their median, so one noisy
 * depth reading does not make the number jump. A jump of more than [jump] metres (the person aimed somewhere else)
 * starts the memory again.
 */
class HitSmoother(private val size: Int = 11, private val jump: Double = 0.08) {
    private val recent = ArrayList<DoubleArray>()

    /** How many readings are kept now. */
    val count: Int get() = recent.size

    /** True when enough readings agree for a reliable pin. */
    fun steady(min: Int = 5): Boolean = recent.size >= min

    /** Adds a reading and returns the steadied point. */
    fun add(p: DoubleArray): DoubleArray {
        val mid = ArManyPoints.median(recent)
        if (mid != null && MeasureMath.distance3(mid, p) > jump) recent.clear()
        recent.add(p)
        while (recent.size > size) recent.removeAt(0)
        return ArManyPoints.median(recent)!!
    }

    /** Forgets everything (no surface under the ring). */
    fun reset() = recent.clear()
}

/** Small helper so [HitSmoother] reads clearly. */
internal object ArManyPoints {
    fun median(points: List<DoubleArray>): DoubleArray? = ArMath.medianPoint(points)
    fun spread(points: List<DoubleArray>): Double {
        val m = ArMath.medianPoint(points) ?: return 0.0
        return points.maxOf { MeasureMath.distance3(m, it) }.let { abs(it) }
    }
}
