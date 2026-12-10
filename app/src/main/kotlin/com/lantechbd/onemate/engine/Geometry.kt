package com.lantechbd.onemate.engine

import java.math.BigDecimal

/** Shape formulas for the Geometry tool. Angles in these tools are always degrees. */
object Geometry {
    private fun fail(note: String) = EqResult(emptyList(), note)
    private fun r(label: String, d: Double) = ToolFmt.row(label, ToolFmt.fromDouble(d, 10))
    private fun deg(rad: Double) = Math.toDegrees(rad)

    private fun triangleRows(a: Double, b: Double, c: Double): EqResult {
        if (a <= 0.0 || b <= 0.0 || c <= 0.0) return fail("Sides must be above zero")
        if (a + b <= c * (1 + 1e-12) || a + c <= b * (1 + 1e-12) || b + c <= a * (1 + 1e-12)) return fail("These sides do not make a triangle")
        val s = (a + b + c) / 2.0
        val area = Math.sqrt(Math.max(0.0, s * (s - a) * (s - b) * (s - c)))
        val angA = deg(Math.acos(((b * b + c * c - a * a) / (2 * b * c)).coerceIn(-1.0, 1.0)))
        val angB = deg(Math.acos(((a * a + c * c - b * b) / (2 * a * c)).coerceIn(-1.0, 1.0)))
        val angC = 180.0 - angA - angB
        return EqResult(listOf(r("Area", area), r("Perimeter", 2 * s), r("Angle A°", angA), r("Angle B°", angB), r("Angle C°", angC), r("Circumradius", a * b * c / (4 * area)), r("Inradius", area / s)), null)
    }

    /** Triangle from three sides (v = a, b, c). */
    fun triangleSSS(v: List<BigDecimal>) = triangleRows(v[0].toDouble(), v[1].toDouble(), v[2].toDouble())

    /** Triangle from two sides and the angle between them (v = b, c, angle A in degrees). */
    fun triangleSAS(v: List<BigDecimal>): EqResult {
        val b = v[0].toDouble(); val c = v[1].toDouble(); val ang = v[2].toDouble()
        if (ang <= 0.0 || ang >= 180.0) return fail("The angle must be between 0 and 180")
        val a = Math.sqrt(b * b + c * c - 2 * b * c * Math.cos(Math.toRadians(ang)))
        val res = triangleRows(a, b, c)
        return if (res.rows.isEmpty()) res else EqResult(listOf(r("Side a", a)) + res.rows, null)
    }

    /** Triangle from two angles and the side between them (v = angle B, angle C, side a). */
    fun triangleASA(v: List<BigDecimal>): EqResult {
        val bAng = v[0].toDouble(); val cAng = v[1].toDouble(); val a = v[2].toDouble()
        if (bAng <= 0.0 || cAng <= 0.0 || bAng + cAng >= 180.0) return fail("The two angles must add to less than 180")
        val aAng = 180.0 - bAng - cAng
        val k = a / Math.sin(Math.toRadians(aAng))
        val b = k * Math.sin(Math.toRadians(bAng)); val c = k * Math.sin(Math.toRadians(cAng))
        val res = triangleRows(a, b, c)
        return if (res.rows.isEmpty()) res else EqResult(listOf(r("Side b", b), r("Side c", c), r("Angle A°", aAng)) + res.rows.filter { !it.label.startsWith("Angle") }, null)
    }

    /** Circle (v = radius). */
    fun circle(v: List<BigDecimal>): EqResult {
        val rad = v[0].toDouble()
        if (rad <= 0.0) return fail("The radius must be above zero")
        return EqResult(listOf(r("Area", Math.PI * rad * rad), r("Circumference", 2 * Math.PI * rad), r("Diameter", 2 * rad)), null)
    }

    /** Sector and arc (v = radius, angle in degrees). */
    fun sector(v: List<BigDecimal>): EqResult {
        val rad = v[0].toDouble(); val ang = v[1].toDouble()
        if (rad <= 0.0 || ang <= 0.0 || ang > 360.0) return fail("Radius above zero and angle up to 360")
        val t = Math.toRadians(ang)
        return EqResult(listOf(r("Arc length", rad * t), r("Sector area", rad * rad * t / 2), r("Chord", 2 * rad * Math.sin(t / 2)), r("Segment area", rad * rad * (t - Math.sin(t)) / 2)), null)
    }

    /** Regular polygon (v = sides, side length). */
    fun polygon(v: List<BigDecimal>): EqResult {
        val n = v[0].toDouble(); val a = v[1].toDouble()
        if (n < 3.0 || n != Math.floor(n) || a <= 0.0) return fail("Sides must be a whole number from 3, length above zero")
        val ap = a / (2 * Math.tan(Math.PI / n))
        return EqResult(listOf(r("Area", n * a * ap / 2), r("Perimeter", n * a), r("Apothem", ap), r("Circumradius", a / (2 * Math.sin(Math.PI / n))), r("Inner angle°", (n - 2) * 180.0 / n)), null)
    }

    /** Distance, midpoint and line through two points (v = x1, y1, x2, y2). */
    fun twoPoints(v: List<BigDecimal>): EqResult {
        val x1 = v[0].toDouble(); val y1 = v[1].toDouble(); val x2 = v[2].toDouble(); val y2 = v[3].toDouble()
        val rows = arrayListOf(r("Distance", Math.hypot(x2 - x1, y2 - y1)), r("Midpoint x", (x1 + x2) / 2), r("Midpoint y", (y1 + y2) / 2))
        if (x1 == x2) {
            if (y1 == y2) return EqResult(rows, "The two points are the same")
            return EqResult(rows, "The line is vertical: x = " + ToolFmt.text(ToolFmt.fromDouble(x1)))
        }
        val m = (y2 - y1) / (x2 - x1)
        rows.add(r("Slope", m)); rows.add(r("Intercept", y1 - m * x1)); rows.add(r("Angle°", deg(Math.atan(m))))
        return EqResult(rows, null)
    }

    /** Area of a triangle from three points (v = x1, y1, x2, y2, x3, y3). */
    fun threePoints(v: List<BigDecimal>): EqResult {
        val d = v.map { it.toDouble() }
        val area = Math.abs(d[0] * (d[3] - d[5]) + d[2] * (d[5] - d[1]) + d[4] * (d[1] - d[3])) / 2.0
        return EqResult(listOf(r("Area", area), r("Centroid x", (d[0] + d[2] + d[4]) / 3), r("Centroid y", (d[1] + d[3] + d[5]) / 3)), if (area == 0.0) "The points are on one line" else null)
    }

    private fun solid(volume: Double, surface: Double) = EqResult(listOf(r("Volume", volume), r("Surface area", surface)), null)

    /** Sphere (v = radius). */
    fun sphere(v: List<BigDecimal>): EqResult { val q = v[0].toDouble(); return if (q <= 0.0) fail("The radius must be above zero") else solid(4.0 / 3 * Math.PI * q * q * q, 4 * Math.PI * q * q) }

    /** Cylinder (v = radius, height). */
    fun cylinder(v: List<BigDecimal>): EqResult { val q = v[0].toDouble(); val h = v[1].toDouble(); return if (q <= 0.0 || h <= 0.0) fail("Radius and height must be above zero") else solid(Math.PI * q * q * h, 2 * Math.PI * q * (q + h)) }

    /** Cone (v = radius, height). */
    fun cone(v: List<BigDecimal>): EqResult {
        val q = v[0].toDouble(); val h = v[1].toDouble()
        if (q <= 0.0 || h <= 0.0) return fail("Radius and height must be above zero")
        val slant = Math.hypot(q, h)
        return EqResult(listOf(r("Volume", Math.PI * q * q * h / 3), r("Surface area", Math.PI * q * (q + slant)), r("Slant height", slant)), null)
    }

    /** Box (v = length, width, height). */
    fun box(v: List<BigDecimal>): EqResult {
        val a = v[0].toDouble(); val b = v[1].toDouble(); val c = v[2].toDouble()
        if (a <= 0.0 || b <= 0.0 || c <= 0.0) return fail("Sides must be above zero")
        return EqResult(listOf(r("Volume", a * b * c), r("Surface area", 2 * (a * b + b * c + a * c)), r("Diagonal", Math.sqrt(a * a + b * b + c * c))), null)
    }
}
