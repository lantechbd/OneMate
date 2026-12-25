package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A picture made of a few simple shapes. One scene is drawn on screen, written as SVG, and drawn into PNG, JPG and PDF
 * files, so every export looks the same. Colours are ARGB integers; coordinates are in scene units (y grows downwards).
 */
sealed class Shape {
    /** A (rounded) rectangle; [fill] 0 means none. */
    data class Box(val x: Double, val y: Double, val w: Double, val h: Double, val radius: Double, val fill: Int, val stroke: Int = 0, val strokeW: Double = 0.0) : Shape()

    data class Line(val x1: Double, val y1: Double, val x2: Double, val y2: Double, val color: Int, val w: Double, val dashed: Boolean = false) : Shape()

    data class Dot(val cx: Double, val cy: Double, val r: Double, val fill: Int, val stroke: Int = 0, val strokeW: Double = 0.0) : Shape()

    /** A closed polygon; [fill] 0 means none, [stroke] 0 means no outline. */
    data class Poly(val xs: List<Double>, val ys: List<Double>, val fill: Int, val stroke: Int, val strokeW: Double) : Shape()

    /** An arc drawn as a line; angles in degrees, clockwise from the 3 o'clock direction. */
    data class Arc(val cx: Double, val cy: Double, val r: Double, val start: Double, val sweep: Double, val color: Int, val w: Double) : Shape()

    /** Text; [anchor] 0 = starts at x, 1 = centred on x, 2 = ends at x; y is the baseline. */
    data class Label(val x: Double, val y: Double, val text: String, val size: Double, val color: Int, val bold: Boolean = false, val anchor: Int = 0) : Shape()
}

class Scene(val width: Double, val height: Double, val bg: Int, val items: List<Shape>)

/** Writes a [Scene] as an SVG document. */
object SceneSvg {
    private fun num(d: Double): String = BigDecimal(d).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

    private fun hex(c: Int): String = String.format("#%06X", c and 0xFFFFFF)

    private fun alpha(c: Int): Double = ((c ushr 24) and 0xFF) / 255.0

    private fun paint(attr: String, c: Int): String =
        if (c == 0) "$attr=\"none\"" else "$attr=\"${hex(c)}\"" + (if (alpha(c) < 0.999) " $attr-opacity=\"${num(alpha(c))}\"" else "")

    fun escape(s: String): String = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    fun toSvg(scene: Scene): String {
        val sb = StringBuilder()
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"${num(scene.width)}\" height=\"${num(scene.height)}\" viewBox=\"0 0 ${num(scene.width)} ${num(scene.height)}\">\n")
        sb.append("<rect width=\"${num(scene.width)}\" height=\"${num(scene.height)}\" ${paint("fill", scene.bg)}/>\n")
        for (s in scene.items) {
            when (s) {
                is Shape.Box -> sb.append("<rect x=\"${num(s.x)}\" y=\"${num(s.y)}\" width=\"${num(s.w)}\" height=\"${num(s.h)}\" rx=\"${num(s.radius)}\" ${paint("fill", s.fill)} ${paint("stroke", s.stroke)} stroke-width=\"${num(s.strokeW)}\"/>\n")
                is Shape.Line -> sb.append("<line x1=\"${num(s.x1)}\" y1=\"${num(s.y1)}\" x2=\"${num(s.x2)}\" y2=\"${num(s.y2)}\" ${paint("stroke", s.color)} stroke-width=\"${num(s.w)}\" stroke-linecap=\"round\"" + (if (s.dashed) " stroke-dasharray=\"${num(s.w * 3)} ${num(s.w * 2)}\"" else "") + "/>\n")
                is Shape.Dot -> sb.append("<circle cx=\"${num(s.cx)}\" cy=\"${num(s.cy)}\" r=\"${num(s.r)}\" ${paint("fill", s.fill)} ${paint("stroke", s.stroke)} stroke-width=\"${num(s.strokeW)}\"/>\n")
                is Shape.Poly -> {
                    val pts = s.xs.indices.joinToString(" ") { num(s.xs[it]) + "," + num(s.ys[it]) }
                    sb.append("<polygon points=\"$pts\" ${paint("fill", s.fill)} ${paint("stroke", s.stroke)} stroke-width=\"${num(s.strokeW)}\" stroke-linejoin=\"round\"/>\n")
                }
                is Shape.Arc -> {
                    val a0 = Math.toRadians(s.start)
                    val a1 = Math.toRadians(s.start + s.sweep)
                    val x0 = s.cx + s.r * cos(a0); val y0 = s.cy + s.r * sin(a0)
                    val x1 = s.cx + s.r * cos(a1); val y1 = s.cy + s.r * sin(a1)
                    val large = if (Math.abs(s.sweep) > 180.0) 1 else 0
                    val sweepFlag = if (s.sweep >= 0) 1 else 0
                    sb.append("<path d=\"M ${num(x0)} ${num(y0)} A ${num(s.r)} ${num(s.r)} 0 $large $sweepFlag ${num(x1)} ${num(y1)}\" fill=\"none\" ${paint("stroke", s.color)} stroke-width=\"${num(s.w)}\" stroke-linecap=\"round\"/>\n")
                }
                is Shape.Label -> {
                    val anchor = when (s.anchor) { 1 -> "middle"; 2 -> "end"; else -> "start" }
                    sb.append("<text x=\"${num(s.x)}\" y=\"${num(s.y)}\" font-family=\"Inter, Arial, sans-serif\" font-size=\"${num(s.size)}\" font-weight=\"${if (s.bold) 700 else 400}\" text-anchor=\"$anchor\" ${paint("fill", s.color)}>${escape(s.text)}</text>\n")
                }
            }
        }
        sb.append("</svg>\n")
        return sb.toString()
    }
}

/** A plain-text form of a [Scene], so a saved result can be opened again later and exported in any format. */
object SceneCodec {
    private fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ')

    private fun join(xs: List<Double>) = xs.joinToString(",")

    fun encode(scene: Scene): String {
        val sb = StringBuilder()
        sb.append("S\t${scene.width}\t${scene.height}\t${scene.bg}\n")
        for (s in scene.items) {
            when (s) {
                is Shape.Box -> sb.append("B\t${s.x}\t${s.y}\t${s.w}\t${s.h}\t${s.radius}\t${s.fill}\t${s.stroke}\t${s.strokeW}\n")
                is Shape.Line -> sb.append("L\t${s.x1}\t${s.y1}\t${s.x2}\t${s.y2}\t${s.color}\t${s.w}\t${if (s.dashed) 1 else 0}\n")
                is Shape.Dot -> sb.append("D\t${s.cx}\t${s.cy}\t${s.r}\t${s.fill}\t${s.stroke}\t${s.strokeW}\n")
                is Shape.Poly -> sb.append("P\t${join(s.xs)}\t${join(s.ys)}\t${s.fill}\t${s.stroke}\t${s.strokeW}\n")
                is Shape.Arc -> sb.append("A\t${s.cx}\t${s.cy}\t${s.r}\t${s.start}\t${s.sweep}\t${s.color}\t${s.w}\n")
                is Shape.Label -> sb.append("T\t${s.x}\t${s.y}\t${s.size}\t${s.color}\t${if (s.bold) 1 else 0}\t${s.anchor}\t${clean(s.text)}\n")
            }
        }
        return sb.toString()
    }

    private fun list(s: String): List<Double> = if (s.isEmpty()) emptyList() else s.split(",").map { it.toDouble() }

    /** The scene written by [encode], or null when the text is damaged. */
    fun decode(text: String): Scene? = try {
        val lines = text.lines().filter { it.isNotEmpty() }
        val head = lines.first().split("\t")
        require(head[0] == "S")
        val items = ArrayList<Shape>()
        for (line in lines.drop(1)) {
            val f = line.split("\t")
            when (f[0]) {
                "B" -> items.add(Shape.Box(f[1].toDouble(), f[2].toDouble(), f[3].toDouble(), f[4].toDouble(), f[5].toDouble(), f[6].toInt(), f[7].toInt(), f[8].toDouble()))
                "L" -> items.add(Shape.Line(f[1].toDouble(), f[2].toDouble(), f[3].toDouble(), f[4].toDouble(), f[5].toInt(), f[6].toDouble(), f[7] == "1"))
                "D" -> items.add(Shape.Dot(f[1].toDouble(), f[2].toDouble(), f[3].toDouble(), f[4].toInt(), f[5].toInt(), f[6].toDouble()))
                "P" -> items.add(Shape.Poly(list(f[1]), list(f[2]), f[3].toInt(), f[4].toInt(), f[5].toDouble()))
                "A" -> items.add(Shape.Arc(f[1].toDouble(), f[2].toDouble(), f[3].toDouble(), f[4].toDouble(), f[5].toDouble(), f[6].toInt(), f[7].toDouble()))
                "T" -> items.add(Shape.Label(f[1].toDouble(), f[2].toDouble(), f[7], f[3].toDouble(), f[4].toInt(), f[5] == "1", f[6].toInt()))
            }
        }
        Scene(head[1].toDouble(), head[2].toDouble(), head[3].toInt(), items)
    } catch (ex: Exception) {
        null
    }
}

/** The colours of a white or a black board. */
class BoardColors(val dark: Boolean) {
    val bg = if (dark) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
    val card = if (dark) 0xFF1A1A1A.toInt() else 0xFFF3F4F6.toInt()
    val cardAlt = if (dark) 0xFF242424.toInt() else 0xFFE7E9ED.toInt()
    val text = if (dark) 0xFFF2F2EE.toInt() else 0xFF101114.toInt()
    val muted = if (dark) 0xFF9A9A9A.toInt() else 0xFF5F6368.toInt()
    val accent = if (dark) 0xFFFFB020.toInt() else 0xFFE08A00.toInt()
    val blue = if (dark) 0xFF4FC3F7.toInt() else 0xFF0277BD.toInt()
    val green = if (dark) 0xFF7BE0A4.toInt() else 0xFF2E8B74.toInt()
    val red = if (dark) 0xFFFF6B2C.toInt() else 0xFFD84315.toInt()
    val blueFill = if (dark) 0x334FC3F7 else 0x330277BD
    val accentFill = if (dark) 0x33FFB020 else 0x33E08A00
}

/** Builds the colourful result board of a tool: title, a diagram when the tool has one, the typed values and the answers. */
object ResultScenes {
    const val WIDTH = 1000.0
    const val DIAGRAM_W = 904.0
    const val DIAGRAM_H = 420.0

    /** A number written for people: at most 4 decimals, no trailing zeros. */
    fun fmt(d: Double): String =
        if (d.isNaN() || d.isInfinite()) "?" else BigDecimal(d).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().let { if (it == "-0") "0" else it }

    private fun shift(shapes: List<Shape>, dx: Double, dy: Double): List<Shape> = shapes.map { s ->
        when (s) {
            is Shape.Box -> s.copy(x = s.x + dx, y = s.y + dy)
            is Shape.Line -> s.copy(x1 = s.x1 + dx, y1 = s.y1 + dy, x2 = s.x2 + dx, y2 = s.y2 + dy)
            is Shape.Dot -> s.copy(cx = s.cx + dx, cy = s.cy + dy)
            is Shape.Poly -> s.copy(xs = s.xs.map { it + dx }, ys = s.ys.map { it + dy })
            is Shape.Arc -> s.copy(cx = s.cx + dx, cy = s.cy + dy)
            is Shape.Label -> s.copy(x = s.x + dx, y = s.y + dy)
        }
    }

    /** The board: [title] and [kind] on top, then the [diagram] (in a 904 x 420 box), the typed values and the answers. */
    fun board(title: String, kind: String, inputs: List<Pair<String, String>>, rows: List<Pair<String, String>>, diagram: List<Shape>?, dark: Boolean, stamp: String, stampPos: Int = 0, stampSize: Double = 22.0): Scene {
        val c = BoardColors(dark)
        val items = ArrayList<Shape>()
        val pad = 48.0
        var y = 0.0
        // Header band
        items.add(Shape.Box(0.0, 0.0, WIDTH, 8.0, 0.0, c.accent))
        y = 78.0
        items.add(Shape.Label(pad, y, title, 44.0, c.text, true))
        if (kind.isNotEmpty() && kind != title) {
            y += 40.0
            items.add(Shape.Label(pad, y, kind, 26.0, c.muted))
        }
        y += 30.0
        if (diagram != null) {
            items.add(Shape.Box(pad, y, DIAGRAM_W, DIAGRAM_H, 28.0, c.card))
            items.addAll(shift(diagram, pad, y))
            y += DIAGRAM_H + 30.0
        }
        // Typed values as small coloured pills, wrapped over lines
        if (inputs.isNotEmpty()) {
            var x = pad
            for ((name, value) in inputs) {
                val text = "$name = $value"
                val w = 40.0 + text.length * 15.5
                if (x + w > WIDTH - pad && x > pad) { x = pad; y += 62.0 }
                items.add(Shape.Box(x, y, w, 48.0, 24.0, c.blueFill, c.blue, 2.0))
                items.add(Shape.Label(x + w / 2, y + 32.0, text, 25.0, c.text, false, 1))
                x += w + 12.0
            }
            y += 48.0 + 26.0
        }
        // Answers
        rows.forEachIndexed { i, (name, value) ->
            val rowH = 70.0
            items.add(Shape.Box(pad, y, DIAGRAM_W, rowH - 8.0, 16.0, if (i % 2 == 0) c.card else c.cardAlt))
            items.add(Shape.Box(pad, y, 8.0, rowH - 8.0, 4.0, c.accent))
            items.add(Shape.Label(pad + 28.0, y + 41.0, name, 27.0, c.muted))
            val size = if (value.length > 22) 24.0 else if (value.length > 14) 30.0 else 36.0
            items.add(Shape.Label(pad + DIAGRAM_W - 24.0, y + 43.0, value, size, c.text, true, 2))
            y += rowH
        }
        y += 20.0
        // The stamp line (name, version, date... as the user chose in the Settings); nothing when it is switched off
        if (stamp.isNotEmpty()) {
            val (sx, anchor) = when (stampPos) { 1 -> WIDTH / 2 to 1; 2 -> WIDTH - pad to 2; else -> pad to 0 }
            items.add(Shape.Label(sx, y + 20.0, stamp, stampSize, c.muted, false, anchor))
            y += 56.0
        } else {
            y += 16.0
        }
        return Scene(WIDTH, y, c.bg, items)
    }

    /**
     * v0.1.408 (owner picture E156-2.5): the result picture of the light look. [style] 0 white, 1 soft blue head, 2 black.
     * The app's ring logo and "OneMate" with the date at the top, the title and [kind] under it, the answers as a grid of
     * two tiles a row with a coloured bar on the left, and [note] (a formula or the typed values) at the end.
     */
    fun cardBoard(title: String, kind: String, rows: List<Pair<String, String>>, note: String, date: String, style: Int, stamp: String): Scene {
        val dark = style == 2
        val bg = if (dark) 0xFF16181C.toInt() else 0xFFFFFFFE.toInt()
        val head = when (style) { 1 -> 0xFFE3ECFD.toInt(); 2 -> 0xFF22252B.toInt(); else -> bg }
        val ink = if (dark) 0xFFF2F3F5.toInt() else 0xFF22252B.toInt()
        val muted = if (dark) 0xFFA4A9B2.toInt() else 0xFF6B7079.toInt()
        val tile = if (dark) 0xFF24272D.toInt() else 0xFFF3F5F8.toInt()
        val blue = 0xFF2F6FDB.toInt()
        val amber = 0xFFFFB020.toInt()
        val bars = listOf(0xFFD93025.toInt(), blue, 0xFF7B3FB5.toInt(), 0xFFE8641B.toInt(), 0xFF1E8E3E.toInt(), 0xFF0E9E94.toInt())
        val items = ArrayList<Shape>()
        val pad = 48.0
        // Head: logo tile, the name, the date, the title and the kind
        val headH = if (kind.isNotEmpty() && kind != title) 300.0 else 260.0
        if (head != bg) items.add(Shape.Box(0.0, 0.0, WIDTH, headH, 0.0, head))
        if (dark) {
            // v0.1.408: the black picture carries the app icon as it is: black tile, white O with an amber right side, three keys
            items.add(Shape.Box(pad, 44.0, 84.0, 84.0, 22.0, 0xFF0A0A0A.toInt()))
            items.add(Shape.Arc(pad + 42.0, 78.0, 19.0, 0.0, 360.0, 0xFFF2F2EE.toInt(), 8.0))
            items.add(Shape.Arc(pad + 42.0, 78.0, 19.0, -50.0, 100.0, amber, 8.0))
            listOf(0xFFD6D6D1.toInt(), 0xFFD6D6D1.toInt(), amber).forEachIndexed { k, c ->
                items.add(Shape.Box(pad + 17.0 + k * 18.0, 106.0, 14.0, 9.0, 3.0, c))
            }
        } else {
            // The light pictures (white, soft blue) carry the light logo: white tile, blue O with an amber top right
            items.add(Shape.Box(pad, 44.0, 84.0, 84.0, 22.0, 0xFFFFFFFE.toInt(), 0xFFE4E6EA.toInt(), 2.0))
            items.add(Shape.Arc(pad + 42.0, 86.0, 25.0, 0.0, 360.0, blue, 7.0))
            items.add(Shape.Arc(pad + 42.0, 86.0, 25.0, -90.0, 90.0, amber, 7.0))
        }
        items.add(Shape.Label(pad + 108.0, 100.0, "One", 38.0, if (dark) 0xFF8FB4F0.toInt() else blue, true))
        items.add(Shape.Label(pad + 108.0 + 74.0, 100.0, "Mate", 38.0, 0xFFE58A00.toInt(), true))
        items.add(Shape.Label(WIDTH - pad, 98.0, date, 28.0, muted, false, 2))
        var y = 214.0
        items.add(Shape.Label(pad, y, title, 58.0, ink, true))
        if (kind.isNotEmpty() && kind != title) {
            y += 46.0
            items.add(Shape.Label(pad, y, kind, 32.0, muted))
        }
        y = headH + 30.0
        // Answers: two tiles a row
        val gap = 24.0
        val tw = (WIDTH - 2 * pad - gap) / 2
        val th = 150.0
        rows.forEachIndexed { i, (name, value) ->
            val x = pad + (i % 2) * (tw + gap)
            val ty = y + (i / 2) * (th + gap)
            items.add(Shape.Box(x, ty, tw, th, 26.0, tile))
            items.add(Shape.Box(x, ty, 9.0, th, 4.0, bars[i % bars.size]))
            items.add(Shape.Label(x + 40.0, ty + 54.0, name, 28.0, muted))
            val size = if (value.length > 16) 34.0 else if (value.length > 10) 44.0 else 56.0
            items.add(Shape.Label(x + 40.0, ty + 118.0, value, size, ink, true))
        }
        y += ((rows.size + 1) / 2) * (th + gap)
        if (note.isNotEmpty()) {
            y += 30.0
            items.add(Shape.Label(pad, y, note, 30.0, muted))
            y += 20.0
        }
        if (stamp.isNotEmpty()) {
            y += 46.0
            items.add(Shape.Label(pad, y, stamp, 22.0, muted))
        }
        return Scene(WIDTH, y + 48.0, bg, items)
    }

    /** A QR code as a board: black modules on a white card (always, so scanners read it), on a white or black background. */
    fun qrBoard(modules: Array<BooleanArray>, caption: String, dark: Boolean): Scene {
        val c = BoardColors(dark)
        val items = ArrayList<Shape>()
        val card = 840.0
        val x0 = (WIDTH - card) / 2
        val y0 = 80.0
        items.add(Shape.Box(x0, y0, card, card, 24.0, 0xFFFFFFFF.toInt(), if (dark) 0 else 0xFFE0E0E0.toInt(), 2.0))
        val n = modules.size
        val cell = card / (n + 8)
        for (row in 0 until n) {
            var col = 0
            while (col < n) {
                if (!modules[row][col]) { col++; continue }
                var end = col
                while (end + 1 < n && modules[row][end + 1]) end++
                items.add(Shape.Box(x0 + (col + 4) * cell, y0 + (row + 4) * cell, (end - col + 1) * cell, cell, 0.0, 0xFF000000.toInt()))
                col = end + 1
            }
        }
        var y = y0 + card + 70.0
        val shown = if (caption.length > 60) caption.take(57) + "..." else caption
        items.add(Shape.Label(WIDTH / 2, y, shown, 30.0, c.text, true, 1))
        y += 70.0
        items.add(Shape.Label(WIDTH / 2, y, "OneMate", 22.0, c.muted, false, 1))
        return Scene(WIDTH, y + 40.0, c.bg, items)
    }

    /** The answers and typed values as CSV (opens in any spreadsheet). */
    fun csv(title: String, kind: String, inputs: List<Pair<String, String>>, rows: List<Pair<String, String>>): String {
        fun q(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
        val sb = StringBuilder("Tool,Kind,Part,Name,Value\n")
        for ((n, v) in inputs) sb.append("${q(title)},${q(kind)},Input,${q(n)},${q(v)}\n")
        for ((n, v) in rows) sb.append("${q(title)},${q(kind)},Result,${q(n)},${q(v)}\n")
        return sb.toString()
    }

    /** The answers and typed values as plain text. */
    fun text(title: String, kind: String, inputs: List<Pair<String, String>>, rows: List<Pair<String, String>>): String {
        val sb = StringBuilder(title)
        if (kind.isNotEmpty() && kind != title) sb.append(" - ").append(kind)
        sb.append('\n')
        if (inputs.isNotEmpty()) sb.append(inputs.joinToString(", ") { it.first + " = " + it.second }).append('\n')
        for ((n, v) in rows) sb.append(if (n.isEmpty()) v else "$n = $v").append('\n')
        return sb.toString().trimEnd()
    }

    // ---- Diagrams, drawn in a 904 x 420 box ----

    /** The drawing for the tool kind [id] and the typed numbers [v], or null when there is none. */
    fun diagram(id: String, v: List<Double>, dark: Boolean): List<Shape>? {
        if (v.any { it.isNaN() || it.isInfinite() }) return null
        val c = BoardColors(dark)
        return try {
            when (id) {
                "tri_sss" -> if (v.size >= 3) triangle(v[0], v[1], v[2], c) else null
                "tri_sas" -> if (v.size >= 3 && v[2] > 0.0 && v[2] < 180.0) {
                    val b = v[0]; val cc = v[1]
                    triangle(sqrt(b * b + cc * cc - 2 * b * cc * cos(Math.toRadians(v[2]))), b, cc, c)
                } else null
                "tri_asa" -> if (v.size >= 3 && v[0] > 0 && v[1] > 0 && v[0] + v[1] < 180.0) {
                    val aAng = 180.0 - v[0] - v[1]
                    val k = v[2] / sin(Math.toRadians(aAng))
                    triangle(v[2], k * sin(Math.toRadians(v[0])), k * sin(Math.toRadians(v[1])), c)
                } else null
                "circle" -> if (v.isNotEmpty() && v[0] > 0.0) circleDiagram(v[0], c) else null
                "sector" -> if (v.size >= 2 && v[0] > 0.0 && v[1] > 0.0 && v[1] <= 360.0) sectorDiagram(v[0], v[1], c) else null
                "polygon" -> if (v.size >= 2 && v[0] >= 3.0 && v[0] == Math.floor(v[0]) && v[0] <= 60.0 && v[1] > 0.0) polygonDiagram(v[0].toInt(), v[1], c) else null
                "two_points" -> if (v.size >= 4) pointsDiagram(listOf(v[0] to v[1], v[2] to v[3]), false, c) else null
                "three_points" -> if (v.size >= 6) pointsDiagram(listOf(v[0] to v[1], v[2] to v[3], v[4] to v[5]), true, c) else null
                else -> null
            }
        } catch (ex: Exception) {
            null
        }
    }

    private fun triangle(a: Double, b: Double, cSide: Double, col: BoardColors): List<Shape>? {
        if (a <= 0 || b <= 0 || cSide <= 0) return null
        if (a + b <= cSide * (1 + 1e-12) || a + cSide <= b * (1 + 1e-12) || b + cSide <= a * (1 + 1e-12)) return null
        // B at the origin, C on the x axis, A above
        val ax = (a * a + cSide * cSide - b * b) / (2 * a)
        val ay = sqrt(max(0.0, cSide * cSide - ax * ax))
        val xs = listOf(ax, 0.0, a)
        val ys = listOf(ay, 0.0, 0.0)
        val minX = min(0.0, ax); val maxX = max(a, ax)
        val margin = 95.0
        val scale = min((DIAGRAM_W - 2 * margin) / (maxX - minX), (DIAGRAM_H - 2 * margin) / ay)
        fun px(x: Double) = margin + (x - minX) * scale + ((DIAGRAM_W - 2 * margin) - (maxX - minX) * scale) / 2
        fun py(y: Double) = margin + ((DIAGRAM_H - 2 * margin) - ay * scale) / 2 + (ay - y) * scale
        val sx = xs.map { px(it) }
        val sy = ys.map { py(it) }
        val out = ArrayList<Shape>()
        out.add(Shape.Poly(sx, sy, col.blueFill, col.blue, 5.0))
        // Angles at the corners
        val angA = Math.toDegrees(acos(((b * b + cSide * cSide - a * a) / (2 * b * cSide)).coerceIn(-1.0, 1.0)))
        val angB = Math.toDegrees(acos(((a * a + cSide * cSide - b * b) / (2 * a * cSide)).coerceIn(-1.0, 1.0)))
        val angC = 180.0 - angA - angB
        fun corner(i: Int, name: String, ang: Double, dx: Double, dy: Double) {
            out.add(Shape.Dot(sx[i], sy[i], 9.0, col.accent))
            out.add(Shape.Label(sx[i] + dx, sy[i] + dy, name, 34.0, col.accent, true, 1))
        }
        corner(0, "A", angA, 0.0, -22.0)
        corner(1, "B", angB, -30.0, 38.0)
        corner(2, "C", angC, 30.0, 38.0)
        // Angle arcs inside the corners, with the degrees next to them
        fun arc(i: Int, from: Double, sweep: Double, ang: Double) {
            out.add(Shape.Arc(sx[i], sy[i], 44.0, from, sweep, col.green, 5.0))
            val mid = Math.toRadians(from + sweep / 2)
            out.add(Shape.Label(sx[i] + 78.0 * cos(mid), sy[i] + 78.0 * sin(mid) + 8.0, fmt(ang) + "°", 22.0, col.green, true, 1))
        }
        // Directions in screen angles (clockwise from 3 o'clock, y down)
        val dirBA = -Math.toDegrees(Math.atan2(ay, ax))
        arc(1, dirBA, -dirBA, angB)
        val dirCB = 180.0
        val dirCA = 180.0 + Math.toDegrees(Math.atan2(ay, a - ax))
        arc(2, dirCB, dirCA - dirCB, angC)
        val dirAB = Math.toDegrees(Math.atan2(sy[1] - sy[0], sx[1] - sx[0]))
        val dirAC = Math.toDegrees(Math.atan2(sy[2] - sy[0], sx[2] - sx[0]))
        arc(0, dirAB, dirAC - dirAB, angA)
        // Side lengths in the middle of the sides
        out.add(Shape.Label((sx[1] + sx[2]) / 2, sy[1] + 48.0 + 14.0, "a = " + fmt(a), 26.0, col.text, true, 1))
        out.add(Shape.Label((sx[0] + sx[2]) / 2 + 40.0, (sy[0] + sy[2]) / 2 - 10.0, "b = " + fmt(b), 26.0, col.text, true, 0))
        out.add(Shape.Label((sx[0] + sx[1]) / 2 - 40.0, (sy[0] + sy[1]) / 2 - 10.0, "c = " + fmt(cSide), 26.0, col.text, true, 2))
        return out
    }

    private fun circleDiagram(r: Double, col: BoardColors): List<Shape> {
        val cx = DIAGRAM_W / 2; val cy = DIAGRAM_H / 2
        val rad = DIAGRAM_H / 2 - 50.0
        return listOf(
            Shape.Dot(cx, cy, rad, col.blueFill, col.blue, 5.0),
            Shape.Line(cx, cy, cx + rad, cy, col.accent, 5.0),
            Shape.Dot(cx, cy, 8.0, col.accent),
            Shape.Label(cx + rad / 2, cy - 16.0, "r = " + fmt(r), 28.0, col.text, true, 1),
            Shape.Line(cx - rad, cy + rad + 22.0, cx + rad, cy + rad + 22.0, col.green, 3.0, true),
            Shape.Label(cx, cy + rad + 12.0 + 40.0 - 40.0, "d = " + fmt(2 * r), 24.0, col.green, true, 1),
        )
    }

    private fun sectorDiagram(r: Double, angle: Double, col: BoardColors): List<Shape> {
        val rad = DIAGRAM_H - 120.0
        val cx = DIAGRAM_W / 2 - rad / 3; val cy = DIAGRAM_H - 70.0
        val steps = 60
        val xs = ArrayList<Double>(); val ys = ArrayList<Double>()
        xs.add(cx); ys.add(cy)
        for (i in 0..steps) {
            val a = Math.toRadians(-angle * i / steps / 1.0 + 0.0)
            xs.add(cx + rad * cos(a)); ys.add(cy + rad * sin(a))
        }
        val out = ArrayList<Shape>()
        out.add(Shape.Poly(xs, ys, col.accentFill, col.accent, 5.0))
        out.add(Shape.Arc(cx, cy, 60.0, -angle, angle, col.green, 5.0))
        val mid = Math.toRadians(-angle / 2)
        out.add(Shape.Label(cx + 100.0 * cos(mid), cy + 100.0 * sin(mid) + 8.0, fmt(angle) + "°", 26.0, col.green, true, 1))
        out.add(Shape.Label(cx + rad / 2, cy + 36.0, "r = " + fmt(r), 26.0, col.text, true, 1))
        out.add(Shape.Dot(cx, cy, 8.0, col.accent))
        return out
    }

    private fun polygonDiagram(n: Int, len: Double, col: BoardColors): List<Shape> {
        val cx = DIAGRAM_W / 2; val cy = DIAGRAM_H / 2
        val rad = DIAGRAM_H / 2 - 60.0
        val xs = ArrayList<Double>(); val ys = ArrayList<Double>()
        for (i in 0 until n) {
            val a = Math.toRadians(-90.0 + 360.0 * i / n)
            xs.add(cx + rad * cos(a)); ys.add(cy + rad * sin(a))
        }
        val out = ArrayList<Shape>()
        out.add(Shape.Poly(xs, ys, col.blueFill, col.blue, 5.0))
        xs.forEachIndexed { i, x -> out.add(Shape.Dot(x, ys[i], 7.0, col.accent)) }
        out.add(Shape.Label(cx, cy + 10.0, "$n × " + fmt(len), 30.0, col.text, true, 1))
        // The first side is marked
        val mx = (xs[0] + xs[1]) / 2; val my = (ys[0] + ys[1]) / 2
        out.add(Shape.Label(mx + 40.0, my - 10.0, fmt(len), 24.0, col.accent, true, 0))
        return out
    }

    private fun pointsDiagram(points: List<Pair<Double, Double>>, closed: Boolean, col: BoardColors): List<Shape>? {
        val minX = points.minOf { it.first }; val maxX = points.maxOf { it.first }
        val minY = points.minOf { it.second }; val maxY = points.maxOf { it.second }
        val spanX = max(maxX - minX, 1e-9); val spanY = max(maxY - minY, 1e-9)
        val margin = 80.0
        val scale = min((DIAGRAM_W - 2 * margin) / spanX, (DIAGRAM_H - 2 * margin) / spanY)
        val offX = (DIAGRAM_W - spanX * scale) / 2; val offY = (DIAGRAM_H - spanY * scale) / 2
        fun px(x: Double) = offX + (x - minX) * scale
        fun py(y: Double) = DIAGRAM_H - offY - (y - minY) * scale
        val out = ArrayList<Shape>()
        val xs = points.map { px(it.first) }; val ys = points.map { py(it.second) }
        if (closed) out.add(Shape.Poly(xs, ys, col.blueFill, col.blue, 5.0))
        else out.add(Shape.Line(xs[0], ys[0], xs[1], ys[1], col.blue, 5.0))
        points.forEachIndexed { i, p ->
            out.add(Shape.Dot(xs[i], ys[i], 10.0, col.accent))
            out.add(Shape.Label(xs[i], ys[i] - 20.0, "(" + fmt(p.first) + ", " + fmt(p.second) + ")", 22.0, col.text, true, 1))
        }
        return out
    }
}
