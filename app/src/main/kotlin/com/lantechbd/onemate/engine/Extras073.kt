package com.lantechbd.onemate.engine

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.min

/** What the stamp line under a result picture says, and where. Saved as one text in the settings. */
data class StampOptions(
    val on: Boolean = true,
    val name: String = "OneMate",
    val showVersion: Boolean = false,
    val showDate: Boolean = true,
    val showTool: Boolean = false,
    val showPlace: Boolean = false,
    val custom: String = "",
    /** 0 = left, 1 = centre, 2 = right. */
    val pos: Int = 0,
    /** 0 = small, 1 = medium, 2 = large. */
    val size: Int = 1,
) {
    fun encode(): String = listOf(
        if (on) "1" else "0", name.clean(), if (showVersion) "1" else "0", if (showDate) "1" else "0", if (showTool) "1" else "0",
        if (showPlace) "1" else "0", custom.clean(), pos.toString(), size.toString(),
    ).joinToString("\t")

    companion object {
        private fun String.clean() = replace('\t', ' ').replace('\n', ' ')

        fun decode(text: String): StampOptions {
            val f = text.split("\t")
            if (f.size < 9) return StampOptions()
            return StampOptions(f[0] == "1", f[1], f[2] == "1", f[3] == "1", f[4] == "1", f[5] == "1", f[6], f[7].toIntOrNull()?.coerceIn(0, 2) ?: 0, f[8].toIntOrNull()?.coerceIn(0, 2) ?: 1)
        }

        /** The text of the stamp line, or an empty text when the stamp is switched off or has nothing to say. */
        fun line(o: StampOptions, tool: String, version: String, date: String, place: String): String {
            if (!o.on) return ""
            val parts = ArrayList<String>()
            if (o.name.isNotBlank()) parts.add(o.name.trim())
            if (o.showTool && tool.isNotBlank()) parts.add(tool)
            if (o.showVersion && version.isNotBlank()) parts.add("v$version")
            if (o.showDate && date.isNotBlank()) parts.add(date)
            if (o.showPlace && place.isNotBlank()) parts.add(place)
            if (o.custom.isNotBlank()) parts.add(o.custom.trim())
            return parts.joinToString("  ·  ")
        }

        /** Font size of the stamp line in scene units. */
        fun fontSize(o: StampOptions): Double = when (o.size) { 0 -> 18.0; 2 -> 28.0; else -> 22.0 }
    }
}

/** How a QR code picture looks: box size, padding, border, colours, dots, error correction and a centre mark. */
data class QrStyle(
    val boxW: Double = 840.0,
    val boxH: Double = 840.0,
    val padding: Double = 110.0,
    val borderOn: Boolean = false,
    val borderW: Double = 8.0,
    /** Radius of the top-left corner; the other corners follow it while their own value is -1 (linked). */
    val radius: Double = 24.0,
    val fg: Int = 0xFF000000.toInt(),
    val bg: Int = 0xFFFFFFFF.toInt(),
    val borderColor: Int = 0xFF000000.toInt(),
    /** 0 = L, 1 = M, 2 = Q, 3 = H. */
    val level: Int = 1,
    val roundDots: Boolean = false,
    val logo: String = "",
    /** Corner shape: 0 = round, 1 = inverted round (bends inwards), 2 = chamfer (cut straight). */
    val cornerKind: Int = 0,
    /** Radii of the top-right, bottom-right and bottom-left corners; -1 = the same as [radius]. */
    val radiusTR: Double = -1.0,
    val radiusBR: Double = -1.0,
    val radiusBL: Double = -1.0,
    /** The line with the app name and the date under the picture. */
    val showStamp: Boolean = true,
    /** The text of the code written under the box. */
    val showCaption: Boolean = true,
    /** A small picture for the middle: [QrLogoMask.SIDE] x [QrLogoMask.SIDE] dark/light dots as hex text, or empty for none. */
    val logoBits: String = "",
) {
    /** The four corner radii (top-left, top-right, bottom-right, bottom-left) with the linked ones filled in. */
    fun corners(): List<Double> = listOf(radius, if (radiusTR < 0) radius else radiusTR, if (radiusBR < 0) radius else radiusBR, if (radiusBL < 0) radius else radiusBL)

    /** The same style with every number inside its allowed range. */
    fun clamped() = copy(
        boxW = boxW.coerceIn(200.0, 2400.0), boxH = boxH.coerceIn(200.0, 2400.0), padding = padding.coerceIn(0.0, 400.0),
        borderW = borderW.coerceIn(1.0, 60.0), radius = radius.coerceIn(0.0, 600.0), level = level.coerceIn(0, 3), logo = logo.take(4),
        cornerKind = cornerKind.coerceIn(0, 2),
        radiusTR = if (radiusTR < 0) -1.0 else radiusTR.coerceIn(0.0, 600.0),
        radiusBR = if (radiusBR < 0) -1.0 else radiusBR.coerceIn(0.0, 600.0),
        radiusBL = if (radiusBL < 0) -1.0 else radiusBL.coerceIn(0.0, 600.0),
    )

    fun encode(): String = listOf(
        boxW, boxH, padding, if (borderOn) 1 else 0, borderW, radius, fg, bg, borderColor, level, if (roundDots) 1 else 0, logo.replace('\t', ' ').replace('\n', ' '),
        cornerKind, radiusTR, radiusBR, radiusBL, if (showStamp) 1 else 0, if (showCaption) 1 else 0, logoBits,
    ).joinToString("\t")

    companion object {
        fun decode(text: String): QrStyle {
            val f = text.split("\t")
            return try {
                QrStyle(
                    f[0].toDouble(), f[1].toDouble(), f[2].toDouble(), f[3] == "1", f[4].toDouble(), f[5].toDouble(), f[6].toInt(), f[7].toInt(), f[8].toInt(), f[9].toInt(), f[10] == "1", f.getOrElse(11) { "" },
                    f.getOrElse(12) { "0" }.toInt(), f.getOrElse(13) { "-1" }.toDouble(), f.getOrElse(14) { "-1" }.toDouble(), f.getOrElse(15) { "-1" }.toDouble(),
                    f.getOrElse(16) { "1" } == "1", f.getOrElse(17) { "1" } == "1", f.getOrElse(18) { "" },
                ).clamped()
            } catch (ex: Exception) {
                QrStyle()
            }
        }

        private fun lum(c: Int): Double {
            fun ch(v: Int): Double { val s = v / 255.0; return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4) }
            return 0.2126 * ch((c shr 16) and 0xFF) + 0.7152 * ch((c shr 8) and 0xFF) + 0.0722 * ch(c and 0xFF)
        }

        /** Contrast ratio of two colours (1 to 21). */
        fun contrast(a: Int, b: Int): Double {
            val l1 = lum(a); val l2 = lum(b)
            return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
        }
    }

    /** Short codes of what may stop a phone from reading the code: "contrast", "padding", "dark-on-light", "logo". */
    fun warnings(moduleCount: Int): List<String> {
        val out = ArrayList<String>()
        if (contrast(fg, bg) < 3.0) out.add("contrast")
        if (lum(fg) > lum(bg)) out.add("inverted")
        val side = min(boxW, boxH) - 2 * padding
        if (side > 0 && moduleCount > 0 && padding < 4.0 * side / moduleCount) out.add("padding")
        if ((logo.isNotEmpty() || logoBits.isNotEmpty()) && level < 2) out.add("logo")
        return out
    }
}

/**
 * The outline of a box with four corners of its own radius, as a polygon (smooth: 16 points per quarter turn).
 * [kind]: 0 = round, 1 = inverted round (the corner bends inwards), 2 = chamfer (cut straight).
 * Returns the x list and the y list, going clockwise from the top-left corner.
 */
fun cornerOutline(x: Double, y: Double, w: Double, h: Double, radii: List<Double>, kind: Int): Pair<List<Double>, List<Double>> {
    val xs = ArrayList<Double>(); val ys = ArrayList<Double>()
    val limit = min(w, h) / 2.0
    // Corner point, direction along the edge we come from, direction along the edge we leave on
    val px = doubleArrayOf(x, x + w, x + w, x)
    val py = doubleArrayOf(y, y, y + h, y + h)
    val ax = doubleArrayOf(0.0, -1.0, 0.0, 1.0)
    val ay = doubleArrayOf(1.0, 0.0, -1.0, 0.0)
    val bx = doubleArrayOf(1.0, 0.0, -1.0, 0.0)
    val by = doubleArrayOf(0.0, 1.0, 0.0, -1.0)
    val steps = 16
    for (i in 0 until 4) {
        val r = radii[i].coerceIn(0.0, limit)
        if (r <= 0.0) { xs.add(px[i]); ys.add(py[i]); continue }
        when (kind) {
            2 -> {
                xs.add(px[i] + ax[i] * r); ys.add(py[i] + ay[i] * r)
                xs.add(px[i] + bx[i] * r); ys.add(py[i] + by[i] * r)
            }
            1 -> for (k in 0..steps) {
                val t = Math.PI / 2 * k / steps
                xs.add(px[i] + r * (ax[i] * cos(t) + bx[i] * sin(t))); ys.add(py[i] + r * (ay[i] * cos(t) + by[i] * sin(t)))
            }
            else -> {
                val cx = px[i] + (ax[i] + bx[i]) * r; val cy = py[i] + (ay[i] + by[i]) * r
                for (k in 0..steps) {
                    val t = Math.PI / 2 * k / steps
                    xs.add(cx + r * (-bx[i] * cos(t) - ax[i] * sin(t))); ys.add(cy + r * (-by[i] * cos(t) - ay[i] * sin(t)))
                }
            }
        }
    }
    return xs to ys
}

/** The small middle picture of a QR code: a square of dark / light dots kept as hex text (one hex digit = four dots, row by row). */
object QrLogoMask {
    const val SIDE = 64

    /** Hex text of [dark] (SIDE x SIDE dots). */
    fun encode(dark: BooleanArray): String {
        val sb = StringBuilder()
        var i = 0
        while (i + 3 < dark.size) {
            var v = 0
            for (k in 0..3) v = v * 2 + (if (dark[i + k]) 1 else 0)
            sb.append("0123456789abcdef"[v])
            i += 4
        }
        return sb.toString()
    }

    /** The dots of [hex], or null when it is empty or not a valid mask. */
    fun decode(hex: String): BooleanArray? {
        if (hex.length != SIDE * SIDE / 4) return null
        val out = BooleanArray(SIDE * SIDE)
        for (i in hex.indices) {
            val v = Character.digit(hex[i], 16)
            if (v < 0) return null
            for (k in 0..3) out[i * 4 + k] = (v shr (3 - k)) and 1 == 1
        }
        return out
    }

    /** A colour middle picture: up to 15 colours plus "no colour" (the box colour shows through). */
    class Colour(val palette: IntArray, val index: IntArray)

    private fun isBackground(rgb: Int): Boolean =
        ((rgb shr 16) and 255) >= 240 && ((rgb shr 8) and 255) >= 240 && (rgb and 255) >= 240

    /** Hex text of a colour picture ([rgb] = SIDE x SIDE pixels): "C", the colour count, 6 hex digits per colour, then one hex digit per pixel (0 = no colour). */
    fun encodeColour(rgb: IntArray): String {
        val idx = IntArray(rgb.size)
        val pixels = ArrayList<Int>()
        for (i in rgb.indices) if (!isBackground(rgb[i])) pixels.add(rgb[i] and 0xFFFFFF)
        // Median cut: keep splitting the colour group with the widest spread along its widest channel
        val groups = ArrayList<List<Int>>()
        if (pixels.isNotEmpty()) groups.add(pixels)
        fun channel(c: Int, k: Int) = (c shr (16 - 8 * k)) and 255
        fun spread(g: List<Int>, k: Int): Int {
            var lo = 255; var hi = 0
            for (c in g) { val v = channel(c, k); if (v < lo) lo = v; if (v > hi) hi = v }
            return hi - lo
        }
        while (groups.size < 15) {
            var best = -1; var bestK = 0; var bestSpread = 0
            for ((gi, g) in groups.withIndex()) {
                if (g.size < 2) continue
                for (k in 0..2) { val sp = spread(g, k); if (sp > bestSpread) { bestSpread = sp; best = gi; bestK = k } }
            }
            if (best < 0 || bestSpread < 8) break
            val sorted = groups[best].sortedBy { channel(it, bestK) }
            val mid = sorted.size / 2
            groups[best] = sorted.subList(0, mid)
            groups.add(sorted.subList(mid, sorted.size))
        }
        val palette = IntArray(groups.size) { gi ->
            val g = groups[gi]
            var r = 0L; var gr = 0L; var b = 0L
            for (c in g) { r += channel(c, 0); gr += channel(c, 1); b += channel(c, 2) }
            val n = g.size.coerceAtLeast(1)
            (((r / n).toInt()) shl 16) or (((gr / n).toInt()) shl 8) or ((b / n).toInt())
        }
        for (i in rgb.indices) {
            if (isBackground(rgb[i])) { idx[i] = 0; continue }
            val c = rgb[i] and 0xFFFFFF
            var bestI = 0; var bestD = Long.MAX_VALUE
            for (pi in palette.indices) {
                val dr = (channel(c, 0) - channel(palette[pi], 0)).toLong()
                val dg = (channel(c, 1) - channel(palette[pi], 1)).toLong()
                val db = (channel(c, 2) - channel(palette[pi], 2)).toLong()
                val d = dr * dr + dg * dg + db * db
                if (d < bestD) { bestD = d; bestI = pi }
            }
            idx[i] = bestI + 1
        }
        val sb = StringBuilder("C")
        sb.append("0123456789abcdef"[palette.size])
        for (c in palette) sb.append(String.format("%06x", c))
        for (v in idx) sb.append("0123456789abcdef"[v])
        return sb.toString()
    }

    /** The colour picture of [text], or null when it is not one (a black and white mask is not). */
    fun decodeColour(text: String): Colour? {
        if (text.length < 2 || text[0] != 'C') return null
        val n = Character.digit(text[1], 16)
        if (n < 0 || n > 15) return null
        if (text.length != 2 + n * 6 + SIDE * SIDE) return null
        val palette = IntArray(n)
        for (i in 0 until n) {
            val v = text.substring(2 + i * 6, 8 + i * 6).toIntOrNull(16) ?: return null
            palette[i] = v or (0xFF shl 24)
        }
        val index = IntArray(SIDE * SIDE)
        val from = 2 + n * 6
        for (i in index.indices) {
            val v = Character.digit(text[from + i], 16)
            if (v < 0 || v > n) return null
            index[i] = v
        }
        return Colour(palette, index)
    }
}

/** Builds the picture of a QR code from its modules and a [QrStyle]. */
object QrScenes {
    fun scene(modules: Array<BooleanArray>, style: QrStyle, caption: String, dark: Boolean, stamp: String, stampPos: Int = 1, stampSize: Double = 22.0): Scene {
        val st = style.clamped()
        val c = BoardColors(dark)
        val items = ArrayList<Shape>()
        val margin = 80.0
        val w = st.boxW; val h = st.boxH
        val sceneW = max(w + 2 * margin, 700.0)
        val x0 = (sceneW - w) / 2
        val y0 = margin
        val stroke = if (st.borderOn) st.borderColor else 0
        val strokeW = if (st.borderOn) st.borderW else 0.0
        val cr = st.corners()
        if (st.cornerKind == 0 && cr.all { it == cr[0] }) {
            items.add(Shape.Box(x0, y0, w, h, cr[0], st.bg, stroke, strokeW))
        } else {
            val (px, py) = cornerOutline(x0, y0, w, h, cr, st.cornerKind)
            items.add(Shape.Poly(px, py, st.bg, stroke, strokeW))
        }
        val n = modules.size
        val side = max(min(w, h) - 2 * st.padding, 40.0)
        val cell = side / n
        val qx = x0 + (w - side) / 2
        val qy = y0 + (h - side) / 2
        for (row in 0 until n) {
            var col = 0
            while (col < n) {
                if (!modules[row][col]) { col++; continue }
                if (st.roundDots) {
                    items.add(Shape.Dot(qx + (col + 0.5) * cell, qy + (row + 0.5) * cell, cell * 0.5, st.fg))
                    col++
                } else {
                    var end = col
                    while (end + 1 < n && modules[row][end + 1]) end++
                    items.add(Shape.Box(qx + col * cell, qy + row * cell, (end - col + 1) * cell, cell, 0.0, st.fg))
                    col = end + 1
                }
            }
        }
        val colourLogo = QrLogoMask.decodeColour(st.logoBits)
        val bits = QrLogoMask.decode(st.logoBits)
        if (colourLogo != null || bits != null) {
            // A picture in the middle: light box, then runs of same-colour dots as squares (so it stays a clean vector)
            val lw = side * 0.26
            val lx = qx + (side - lw) / 2; val ly = qy + (side - lw) / 2
            items.add(Shape.Box(lx, ly, lw, lw, lw * 0.08, st.bg, st.fg, 3.0))
            val n2 = QrLogoMask.SIDE
            val inner = lw * 0.88
            val c0 = inner / n2
            val ox = lx + (lw - inner) / 2; val oy = ly + (lw - inner) / 2
            // 0 is an empty dot; a colour logo carries palette numbers, a one-colour logo is 1 where a dot is dark
            val dot: (Int) -> Int = { i -> colourLogo?.index?.get(i) ?: if (bits!![i]) 1 else 0 }
            for (r in 0 until n2) {
                var cc = 0
                while (cc < n2) {
                    val v = dot(r * n2 + cc)
                    if (v == 0) { cc++; continue }
                    var e = cc
                    while (e + 1 < n2 && dot(r * n2 + e + 1) == v) e++
                    items.add(Shape.Box(ox + cc * c0, oy + r * c0, (e - cc + 1) * c0, c0, 0.0, colourLogo?.palette?.get(v - 1) ?: st.fg))
                    cc = e + 1
                }
            }
        } else if (st.logo.isNotEmpty()) {
            val lw = side * 0.22
            items.add(Shape.Box(qx + (side - lw) / 2, qy + (side - lw) / 2, lw, lw, lw * 0.2, st.bg, st.fg, 3.0))
            items.add(Shape.Label(qx + side / 2, qy + side / 2 + lw * 0.14, st.logo, lw * (if (st.logo.length > 2) 0.3 else 0.42), st.fg, true, 1))
        }
        var y = y0 + h + 70.0
        val shown = if (caption.length > 60) caption.take(57) + "..." else caption
        if (st.showCaption) items.add(Shape.Label(sceneW / 2, y, shown, 30.0, c.text, true, 1)) else y -= 56.0
        if (stamp.isNotEmpty() && st.showStamp) {
            y += 56.0
            val (sx, anchor) = when (stampPos) { 0 -> 48.0 to 0; 2 -> sceneW - 48.0 to 2; else -> sceneW / 2 to 1 }
            items.add(Shape.Label(sx, y, stamp, stampSize, c.muted, false, anchor))
        }
        return Scene(sceneW, y + 40.0, c.bg, items)
    }
}

/** One GPS point of a walk. */
data class GeoFix(val lat: Double, val lon: Double, val timeMs: Long, val accuracy: Double)

/** The record of a walk: distance, time, speed, the path in metres, and CSV / GPX files that can be exported again. */
object WalkRecord {
    private const val EARTH = 6_371_000.0

    fun distance(fixes: List<GeoFix>): Double {
        var sum = 0.0
        for (i in 0 until fixes.size - 1) sum += MeasureMath.haversine(fixes[i].lat, fixes[i].lon, fixes[i + 1].lat, fixes[i + 1].lon)
        return sum
    }

    fun durationMs(fixes: List<GeoFix>): Long = if (fixes.size < 2) 0L else fixes.last().timeMs - fixes.first().timeMs

    /** Average speed in km/h (0 when there is no time). */
    fun speedKmh(fixes: List<GeoFix>): Double {
        val d = durationMs(fixes)
        return if (d <= 0L) 0.0 else distance(fixes) / (d / 1000.0) * 3.6
    }

    /** The path as metres east and north of the first point (a flat map, fine for walks). */
    fun localPath(fixes: List<GeoFix>): List<Pair<Double, Double>> {
        if (fixes.isEmpty()) return emptyList()
        val lat0 = Math.toRadians(fixes[0].lat)
        return fixes.map { f ->
            Math.toRadians(f.lon - fixes[0].lon) * cos(lat0) * EARTH to Math.toRadians(f.lat - fixes[0].lat) * EARTH
        }
    }

    /** At most [limit] points of [path], always keeping the first and the last (for drawing long walks). */
    fun thin(path: List<Pair<Double, Double>>, limit: Int = 60): List<Pair<Double, Double>> {
        if (path.size <= limit || limit < 2) return path
        val out = ArrayList<Pair<Double, Double>>()
        for (i in 0 until limit) out.add(path[(i.toLong() * (path.size - 1) / (limit - 1)).toInt()])
        return out
    }

    fun csv(fixes: List<GeoFix>): String {
        val sb = StringBuilder("time_ms,lat,lon,accuracy_m\n")
        for (f in fixes) sb.append(f.timeMs).append(',').append(f.lat).append(',').append(f.lon).append(',').append(f.accuracy).append('\n')
        return sb.toString()
    }

    fun fromCsv(text: String): List<GeoFix> = text.lines().drop(1).mapNotNull { line ->
        val f = line.split(",")
        if (f.size < 4) null else try { GeoFix(f[1].toDouble(), f[2].toDouble(), f[0].toLong(), f[3].toDouble()) } catch (ex: Exception) { null }
    }

    /** A GPX 1.1 file (opens in Google Earth and most map apps). */
    fun gpx(fixes: List<GeoFix>, name: String): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<gpx version=\"1.1\" creator=\"OneMate\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n")
        sb.append("<trk><name>").append(SceneSvg.escape(name)).append("</name><trkseg>\n")
        for (f in fixes) {
            val t = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date(f.timeMs))
            sb.append("<trkpt lat=\"").append(f.lat).append("\" lon=\"").append(f.lon).append("\"><time>").append(t).append("</time></trkpt>\n")
        }
        sb.append("</trkseg></trk>\n</gpx>\n")
        return sb.toString()
    }

    /** A time such as 12 min 05 s. */
    fun durationText(ms: Long): String {
        val s = ms / 1000
        return if (s >= 3600) "${s / 3600} h ${(s % 3600) / 60} min" else if (s >= 60) "${s / 60} min ${String.format("%02d", s % 60)} s" else "$s s"
    }

    /** Guesses a sensible rounding error of a distance: GPS accuracy of the worst fix, at least 1 m. */
    fun errorMetres(fixes: List<GeoFix>): Double = max(1.0, fixes.maxOfOrNull { abs(it.accuracy) } ?: 1.0)
}

/** Vector results as arrows: which arrows to draw for each operation of the Vector tool. */
object VectorArrows {
    /** The arrows for [op] on [x] and [y] (and [result]); colours: 0 blue, 1 green, 2 accent. */
    fun arrows(op: String, x: Triple<Double, Double, Double>, y: Triple<Double, Double, Double>, result: Triple<Double, Double, Double>?): List<Triple<String, Triple<Double, Double, Double>, Int>> {
        val list = ArrayList<Triple<String, Triple<Double, Double, Double>, Int>>()
        list.add(Triple("X", x, 0))
        if (op != "|X|" && op != "unit X" && op != "k·X") list.add(Triple("Y", y, 1))
        if (result != null) list.add(Triple(if (op == "|X|") "|X|" else "R", result, 2))
        return list
    }
}
