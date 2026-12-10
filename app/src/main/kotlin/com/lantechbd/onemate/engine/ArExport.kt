package com.lantechbd.onemate.engine

import java.util.Locale

/**
 * The measured shape as a real-size drawing: a DXF file for CAD programs and an SVG file for vector programs.
 * Points are plan coordinates in metres (x, y); both files are written in millimetres, so 1 drawing unit = 1 mm.
 */
object ArExport {
    private fun f(v: Double): String = String.format(Locale.US, "%.3f", v)

    /** Round-off safe number text for labels. */
    private fun mm(m: Double): Double = m * 1000.0

    /** Text height that suits the size of the drawing. */
    fun textHeight(points: List<DoubleArray>): Double {
        if (points.isEmpty()) return 10.0
        val w = points.maxOf { it[0] } - points.minOf { it[0] }
        val h = points.maxOf { it[1] } - points.minOf { it[1] }
        return maxOf(mm(maxOf(w, h)) / 40.0, 5.0)
    }

    private fun group(sb: StringBuilder, code: Int, value: String) { sb.append(code).append('\n').append(value).append('\n') }

    /**
     * An ASCII DXF with LINE, CIRCLE and TEXT entities (opens in AutoCAD, LibreCAD, Fusion, QCAD ...). Layers: SHAPE, POINTS, TEXT.
     * [sides] are the label of each side (the closing side too when [closed]); [title] is written under the drawing.
     * The y axis points up in CAD, so callers pass plan coordinates with y up.
     */
    fun dxf(points: List<DoubleArray>, closed: Boolean, sides: List<String>, title: String): String {
        val sb = StringBuilder()
        group(sb, 0, "SECTION"); group(sb, 2, "HEADER")
        group(sb, 9, "\$ACADVER"); group(sb, 1, "AC1015")
        group(sb, 9, "\$INSUNITS"); group(sb, 70, "4")
        group(sb, 0, "ENDSEC")
        group(sb, 0, "SECTION"); group(sb, 2, "ENTITIES")
        val th = textHeight(points)
        val n = points.size
        val segs = if (closed && n >= 3) n else n - 1
        for (i in 0 until segs) {
            val a = points[i]; val b = points[(i + 1) % n]
            group(sb, 0, "LINE"); group(sb, 8, "SHAPE")
            group(sb, 10, f(mm(a[0]))); group(sb, 20, f(mm(a[1]))); group(sb, 30, "0")
            group(sb, 11, f(mm(b[0]))); group(sb, 21, f(mm(b[1]))); group(sb, 31, "0")
            val label = sides.getOrNull(i)
            if (label != null) {
                group(sb, 0, "TEXT"); group(sb, 8, "TEXT")
                group(sb, 10, f(mm((a[0] + b[0]) / 2))); group(sb, 20, f(mm((a[1] + b[1]) / 2) + th * 0.4)); group(sb, 30, "0")
                group(sb, 40, f(th)); group(sb, 1, label)
            }
        }
        for (p in points) {
            group(sb, 0, "CIRCLE"); group(sb, 8, "POINTS")
            group(sb, 10, f(mm(p[0]))); group(sb, 20, f(mm(p[1]))); group(sb, 30, "0"); group(sb, 40, f(th * 0.3))
        }
        if (points.isNotEmpty() && title.isNotBlank()) {
            group(sb, 0, "TEXT"); group(sb, 8, "TEXT")
            group(sb, 10, f(mm(points.minOf { it[0] }))); group(sb, 20, f(mm(points.minOf { it[1] }) - th * 3)); group(sb, 30, "0")
            group(sb, 40, f(th * 1.3)); group(sb, 1, title)
        }
        group(sb, 0, "ENDSEC"); group(sb, 0, "EOF")
        return sb.toString()
    }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    /** A real-size SVG (viewBox in millimetres, y axis points down like the screen). */
    fun svg(points: List<DoubleArray>, closed: Boolean, sides: List<String>, title: String): String {
        val th = textHeight(points)
        val pad = th * 4
        val minX = (points.minOfOrNull { it[0] } ?: 0.0).let { mm(it) } - pad
        val minY = (points.minOfOrNull { it[1] } ?: 0.0).let { mm(it) } - pad
        val maxX = (points.maxOfOrNull { it[0] } ?: 0.0).let { mm(it) } + pad
        val maxY = (points.maxOfOrNull { it[1] } ?: 0.0).let { mm(it) } + pad + th * 3
        val w = maxX - minX; val h = maxY - minY
        val sb = StringBuilder()
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"${f(w)}mm\" height=\"${f(h)}mm\" viewBox=\"${f(minX)} ${f(minY)} ${f(w)} ${f(h)}\">\n")
        sb.append("<rect x=\"${f(minX)}\" y=\"${f(minY)}\" width=\"${f(w)}\" height=\"${f(h)}\" fill=\"#FFFFFF\"/>\n")
        val n = points.size
        val segs = if (closed && n >= 3) n else n - 1
        for (i in 0 until segs) {
            val a = points[i]; val b = points[(i + 1) % n]
            sb.append("<line x1=\"${f(mm(a[0]))}\" y1=\"${f(mm(a[1]))}\" x2=\"${f(mm(b[0]))}\" y2=\"${f(mm(b[1]))}\" stroke=\"#1E88E5\" stroke-width=\"${f(th * 0.15)}\" stroke-linecap=\"round\"/>\n")
            val label = sides.getOrNull(i)
            if (label != null) sb.append("<text x=\"${f(mm((a[0] + b[0]) / 2))}\" y=\"${f(mm((a[1] + b[1]) / 2) - th * 0.4)}\" font-family=\"sans-serif\" font-size=\"${f(th)}\" text-anchor=\"middle\" fill=\"#111111\">${esc(label)}</text>\n")
        }
        points.forEachIndexed { i, p ->
            val fill = if (i == 0) "#2E7D32" else if (i == n - 1 && !closed) "#E65100" else "#FFB300"
            sb.append("<circle cx=\"${f(mm(p[0]))}\" cy=\"${f(mm(p[1]))}\" r=\"${f(th * 0.3)}\" fill=\"$fill\"/>\n")
        }
        if (title.isNotBlank()) sb.append("<text x=\"${f(minX + pad)}\" y=\"${f(maxY - th)}\" font-family=\"sans-serif\" font-size=\"${f(th * 1.3)}\" fill=\"#111111\">${esc(title)}</text>\n")
        sb.append("</svg>\n")
        return sb.toString()
    }
    /** Where the drawing sits on a page (PDF or picture): the size, the scale and the offset around it. */
    class Fit(val widthMm: Double, val heightMm: Double, val originX: Double, val originY: Double, val textMm: Double, val pointsPerMm: Double, val ratio: Int) {
        val widthPt: Int get() = maxOf(1, Math.round(widthMm * pointsPerMm).toInt())
        val heightPt: Int get() = maxOf(1, Math.round(heightMm * pointsPerMm).toInt())
        /** "1:1" at true size, "1:N" when the drawing had to be made smaller to fit the largest PDF page. */
        val scaleText: String get() = "1:$ratio"
    }

    /** One PDF point is 1/72 inch; the PDF page limit is 14400 points (200 inches). */
    const val POINT_PER_MM = 72.0 / 25.4
    const val MAX_PAGE_POINTS = 14400.0

    /** Page for a drawing in screen coordinates (y down, metres): the drawing's own size plus an even offset, and room for the title below. */
    fun fit(points: List<DoubleArray>): Fit {
        val th = textHeight(points)
        val pad = th * 4
        val minX = mm(points.minOfOrNull { it[0] } ?: 0.0) - pad
        val minY = mm(points.minOfOrNull { it[1] } ?: 0.0) - pad
        val w = mm(points.maxOfOrNull { it[0] } ?: 0.0) + pad - minX
        val h = mm(points.maxOfOrNull { it[1] } ?: 0.0) + pad + th * 3 - minY
        val k = minOf(POINT_PER_MM, MAX_PAGE_POINTS / maxOf(w, h))
        val ratio = if (k >= POINT_PER_MM) 1 else Math.round(POINT_PER_MM / k).toInt()
        return Fit(w, h, minX, minY, th, k, ratio)
    }
}
