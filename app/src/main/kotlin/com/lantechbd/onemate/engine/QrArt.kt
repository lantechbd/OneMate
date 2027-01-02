package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.RoundingMode

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples N1 to N10): the drawn QR code: shapes of the dots and eyes, two colours, a mark in the middle, frames, and the
// bars of shops. Everything is made of SVG paths with true curves, so the screen, PNG, PDF and SVG show the same picture.
// ---------------------------------------------------------------------------------------------

/** One colour, or two that flow into each other from (x1, y1) to (x2, y2). */
class ArtFill(val a: Int, val b: Int = 0, val x1: Double = 0.0, val y1: Double = 0.0, val x2: Double = 1.0, val y2: Double = 1.0) { val two: Boolean get() = b != 0 && b != a }

/** A path; its own units are made [k] times larger and moved by (dx, dy). [line] draws only its edge. */
class ArtPath(val d: String, val fill: ArtFill?, val k: Double = 1.0, val dx: Double = 0.0, val dy: Double = 0.0, val evenOdd: Boolean = false, val line: Int = 0, val lineW: Double = 0.0, val dash: Double = 0.0)

/** Words, centred on [x]; [y] is the line they stand on. [font] 0 of the app, 1 with serifs, 2 typewriter, 3 by hand. */
class ArtText(val text: String, val x: Double, val y: Double, val size: Double, val ink: Int, val font: Int = 0, val bold: Boolean = true)

/** A picture; [back] 0 = nothing behind it. */
class Art(val w: Double, val h: Double, val back: Int, val paths: List<ArtPath>, val texts: List<ArtText> = emptyList())

/**
 * The design of a QR code. Lengths are in tenths of a millimetre.
 * [dot] 0 square, 1 joined and round, 2 round, 3 soft, 4 diamond, 5 rows, 6 columns, 7 star. [eye] 0 square, 1 soft, 2 round, 3 leaf.
 * [ink2] 0 = one colour; [way] 0 slanting, 1 to the right, 2 down, 3 slanting up. [eyeInk] 0 = as the dots.
 * [mark] 0 none, 1 the sign of its kind, 2 letters, 3 a picture. [frame] 0 none, 1 coloured card, 2 thin line, 3 label, 4 speech bubble.
 * [level] -1 by itself, 0 L, 1 M, 2 Q, 3 H. [board] what is around it: 0 nothing, 1 white, 2 black.
 */
data class QrLook(
    val dot: Int = 1, val eye: Int = 1, val ink: Int = BLUE, val ink2: Int = VIOLET, val way: Int = 0, val eyeInk: Int = 0, val back: Int = -1,
    val mark: Int = 1, val letters: String = "", val picture: String = "", val markSize: Int = 24,
    val frame: Int = 1, val words: String = "", val font: Int = 0, val top: Boolean = false, val textSize: Int = 50,
    val level: Int = -1, val unit: Int = 2, val wide: Double = 500.0, val tall: Double = 500.0, val room: Double = 40.0,
    val corner: Int = 0, val r1: Double = 60.0, val r2: Double = -1.0, val r3: Double = -1.0, val r4: Double = -1.0,
    val border: Double = 0.0, val borderInk: Int = DARK, val format: Int = 0, val dpi: Int = 300, val date: Boolean = false, val address: Boolean = false, val board: Int = 0,
) {
    /** The corners from the top left one clockwise; -1 follows the first. */
    fun corners(): List<Double> = listOf(r1, if (r2 < 0) r1 else r2, if (r3 < 0) r1 else r3, if (r4 < 0) r1 else r4)

    /** A mark covers a part of the code, so the code must bear more damage. */
    val safeLevel: Int get() = if (level >= 0) level else if (mark > 0) 3 else 2

    fun row(): String = SavedRow.row(dot, eye, ink, ink2, way, eyeInk, back, mark, letters, picture, markSize, frame, words, font, top, textSize, level, unit, wide, tall, room, corner, r1, r2, r3, r4, border, borderInk, format, dpi, date, address, board)

    /** The same colours and shapes, but the own size, file and words of [o]. */
    fun over(o: QrLook): QrLook = o.copy(dot = dot, eye = eye, ink = ink, ink2 = ink2, way = way, eyeInk = eyeInk, back = back)

    companion object {
        const val BLUE = 0xFF2F6FDB.toInt()
        const val VIOLET = 0xFF7C4DDB.toInt()
        const val DARK = 0xFF22252B.toInt()

        fun read(line: String): QrLook {
            val c = SavedCells(line)
            val n = QrLook()
            return QrLook(
                c.int(0, n.dot).coerceIn(0, 7), c.int(1, n.eye).coerceIn(0, 3), c.int(2, n.ink), c.int(3, n.ink2), c.int(4).coerceIn(0, 3), c.int(5), c.int(6, n.back), c.int(7, n.mark).coerceIn(0, 3), c.text(8).take(4), c.text(9), c.int(10, 24).coerceIn(12, 30),
                c.int(11, n.frame).coerceIn(0, 4), c.text(12).take(40), c.int(13).coerceIn(0, 3), c.on(14), c.int(15, 50).coerceIn(0, 100), c.int(16, -1).coerceIn(-1, 3), c.int(17, 2).coerceIn(0, 3), c.num(18, 500.0).coerceIn(100.0, 5000.0), c.num(19, 500.0).coerceIn(100.0, 5000.0), c.num(20, 40.0).coerceIn(0.0, 400.0),
                c.int(21).coerceIn(0, 2), c.num(22, 60.0).coerceIn(0.0, 2500.0), c.num(23, -1.0), c.num(24, -1.0), c.num(25, -1.0), c.num(26, 0.0).coerceIn(0.0, 60.0), c.int(27, n.borderInk), c.int(28).coerceIn(0, 3), c.int(29, 300), c.on(30), c.on(31), c.int(32).coerceIn(0, 2),
            )
        }

        /** The design that was made with the older page; its lengths were pixels of 300 to the inch. */
        fun from(o: QrStyle): QrLook {
            val k = 254.0 / 300.0
            fun r(v: Double) = if (v < 0) -1.0 else v * k
            return QrLook(
                dot = if (o.roundDots) 2 else 0, eye = 0, ink = o.fg, ink2 = 0, back = o.bg, mark = if (o.logoBits.isNotEmpty()) 3 else if (o.logo.isNotEmpty()) 2 else 0, letters = o.logo, picture = o.logoBits, frame = 0, level = o.level,
                unit = 2, wide = o.boxW * k, tall = o.boxH * k, room = o.padding * k, corner = o.cornerKind, r1 = o.radius * k, r2 = r(o.radiusTR), r3 = r(o.radiusBR), r4 = r(o.radiusBL), border = if (o.borderOn) o.borderW * k else 0.0, borderInk = o.borderColor, date = o.showStamp, address = o.showCaption,
            )
        }

        private fun c(v: Long) = v.toInt()
        /** The ready designs; the first six stand on the page. */
        val READY: List<QrLook> = listOf(
            QrLook(dot = 0, eye = 0, ink = DARK, ink2 = 0), QrLook(), QrLook(dot = 2, eye = 2, ink = c(0xFF0B7A53), ink2 = c(0xFF0E8F9F)), QrLook(dot = 3, eye = 3, ink = c(0xFFB3195A), ink2 = c(0xFFD9480F)), QrLook(dot = 5, eye = 1, ink = c(0xFF1B2A57), ink2 = 0), QrLook(dot = 4, eye = 3, ink = c(0xFF5B2BB5), ink2 = 0),
            QrLook(dot = 6, eye = 1, ink = c(0xFF0B5563), ink2 = c(0xFF1F8A70), way = 2), QrLook(dot = 1, eye = 2, ink = c(0xFF9C1C1C), ink2 = 0), QrLook(dot = 2, eye = 1, ink = c(0xFF3B2A20), ink2 = 0, back = c(0xFFFFF6E5)), QrLook(dot = 1, eye = 3, ink = c(0xFF144E2C), ink2 = c(0xFF3E8E41)), QrLook(dot = 3, eye = 1, ink = c(0xFF1F3C88), ink2 = c(0xFF2A7DE1), way = 1), QrLook(dot = 7, eye = 2, ink = c(0xFF7A1E5C), ink2 = 0),
        )
    }
}

object QrArt {
    private fun f(v: Double): String = BigDecimal(v).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

    /** A box whose four corners have their own radius. */
    fun box(x: Double, y: Double, w: Double, h: Double, r: List<Double>): String =
        "M${f(x + r[0])} ${f(y)}H${f(x + w - r[1])}A${f(r[1])} ${f(r[1])} 0 0 1 ${f(x + w)} ${f(y + r[1])}V${f(y + h - r[2])}A${f(r[2])} ${f(r[2])} 0 0 1 ${f(x + w - r[2])} ${f(y + h)}H${f(x + r[3])}A${f(r[3])} ${f(r[3])} 0 0 1 ${f(x)} ${f(y + h - r[3])}V${f(y + r[0])}A${f(r[0])} ${f(r[0])} 0 0 1 ${f(x + r[0])} ${f(y)}z"
    private fun box(x: Double, y: Double, w: Double, h: Double, r: Double) = box(x, y, w, h, listOf(r, r, r, r).map { it.coerceIn(0.001, maxOf(0.001, minOf(w, h) / 2)) })

    /** The same with corners that bend inwards ([kind] 1) or are cut straight (2). */
    private fun outline(x: Double, y: Double, w: Double, h: Double, r0: List<Double>, kind: Int): String {
        val r = r0.map { it.coerceIn(0.001, maxOf(0.001, minOf(w, h) / 2)) }
        if (kind == 0) return box(x, y, w, h, r)
        fun turn(k: Int, tx: Double, ty: Double) = if (kind == 1) "A${f(r[k])} ${f(r[k])} 0 0 0 ${f(tx)} ${f(ty)}" else "L${f(tx)} ${f(ty)}"
        return "M${f(x + r[0])} ${f(y)}H${f(x + w - r[1])}${turn(1, x + w, y + r[1])}V${f(y + h - r[2])}${turn(2, x + w - r[2], y + h)}H${f(x + r[3])}${turn(3, x, y + h - r[3])}V${f(y + r[0])}${turn(0, x + r[0], y)}z"
    }

    /** How many modules the mark takes; it stands exactly in the middle. */
    fun hole(n: Int, look: QrLook): Int { if (look.mark == 0) return 0; var k = Math.round(n * look.markSize / 100.0).toInt(); k += Math.floorMod(n - k, 2); return k }

    /** All dots but the three eyes, in one path. */
    fun dots(m: Array<BooleanArray>, dot: Int, hole: Int): String {
        val n = m.size
        val a = (n - hole) / 2
        fun on(x: Int, y: Int): Boolean = x in 0 until n && y in 0 until n && m[y][x] && !(x < 7 && y < 7) && !(x >= n - 7 && y < 7) && !(x < 7 && y >= n - 7) && !(hole > 0 && x in a until a + hole && y in a until a + hole)
        val p = StringBuilder()
        for (y in 0 until n) for (x in 0 until n) {
            if (!on(x, y)) continue
            when (dot) {
                // A hair wider than one, so no light line stays between two squares
                0 -> { if (on(x - 1, y)) continue; var e = x; while (on(e + 1, y)) e++; p.append("M$x ${y}h${f(e - x + 1.02)}v1.02H${x}z") }
                2 -> p.append("M${f(x + .06)} ${f(y + .5)}a.44 .44 0 1 1 .88 0a.44 .44 0 1 1 -.88 0z")
                3 -> p.append("M${f(x + .34)} ${f(y + .04)}h.32a.3 .3 0 0 1 .3 .3v.32a.3 .3 0 0 1 -.3 .3h-.32a.3 .3 0 0 1 -.3 -.3v-.32a.3 .3 0 0 1 .3 -.3z")
                4 -> p.append("M${f(x + .5)} ${f(y - .06)}L${f(x + 1.06)} ${f(y + .5)}L${f(x + .5)} ${f(y + 1.06)}L${f(x - .06)} ${f(y + .5)}z")
                5 -> { if (on(x - 1, y)) continue; var e = x; while (on(e + 1, y)) e++; p.append("M${f(x + .5)} ${f(y + .1)}H${f(e + .5)}a.4 .4 0 0 1 0 .8H${f(x + .5)}a.4 .4 0 0 1 0 -.8z") }
                6 -> { if (on(x, y - 1)) continue; var e = y; while (on(x, e + 1)) e++; p.append("M${f(x + .1)} ${f(y + .5)}V${f(e + .5)}a.4 .4 0 0 0 .8 0V${f(y + .5)}a.4 .4 0 0 0 -.8 0z") }
                7 -> for (i in 0..9) { val r = if (i % 2 == 0) .62 else .36; val w = Math.PI * (i / 5.0 - .5); p.append(if (i == 0) "M" else "L").append(f(x + .5 + r * Math.cos(w))).append(' ').append(f(y + .53 + r * Math.sin(w))).append(if (i == 9) "z" else "") }
                else -> {
                    // A corner is round only where nothing touches it
                    val l = on(x - 1, y); val r = on(x + 1, y); val t = on(x, y - 1); val b = on(x, y + 1)
                    val z = .01
                    val tl = if (l || t) 0.0 else .5; val tr = if (r || t) 0.0 else .5; val br = if (r || b) 0.0 else .5; val bl = if (l || b) 0.0 else .5
                    p.append("M${f(x + tl - z)} ${f(y - z)}H${f(x + 1 - tr + z)}").append(if (tr > 0) "a.5 .5 0 0 1 .5 .5" else "").append("V${f(y + 1 - br + z)}").append(if (br > 0) "a.5 .5 0 0 1 -.5 .5" else "").append("H${f(x + bl - z)}").append(if (bl > 0) "a.5 .5 0 0 1 -.5 -.5" else "")
                        .append("V${f(y + tl - z)}").append(if (tl > 0) "a.5 .5 0 0 1 .5 -.5" else "").append("z")
                }
            }
        }
        return p.toString()
    }

    /** The three eyes: their rings (to be filled even-odd) and their middles. */
    fun eyes(n: Int, eye: Int): Pair<String, String> {
        val ring = StringBuilder()
        val middle = StringBuilder()
        listOf(Triple(0, 0, 0), Triple(n - 7, 0, 1), Triple(0, n - 7, 1)).forEach { (x, y, w) ->
            fun all(v: Double) = listOf(v, v, v, v)
            val (a, b, c) = when (eye) {
                0 -> Triple(all(.001), all(.001), all(.001))
                1 -> Triple(all(2.2), all(1.3), all(.9))
                2 -> Triple(all(3.499), all(2.499), all(1.499))
                else -> { val round = if (w == 0) listOf(false, true, false, true) else listOf(true, false, true, false); Triple(round.map { if (it) 2.5 else .4 }, round.map { if (it) 1.7 else .2 }, round.map { if (it) 1.0 else .2 }) }
            }
            ring.append(box(x.toDouble(), y.toDouble(), 7.0, 7.0, a)).append(box(x + 1.0, y + 1.0, 5.0, 5.0, b))
            middle.append(box(x + 2.0, y + 2.0, 3.0, 3.0, c))
        }
        return ring.toString() to middle.toString()
    }

    /** The colour between two. */
    fun mix(a: Int, b: Int): Int {
        if (b == 0) return a
        fun m(s: Int): Int { return (((a shr s) and 255) + ((b shr s) and 255)) / 2 }
        return (255 shl 24) or (m(16) shl 16) or (m(8) shl 8) or m(0)
    }

    private fun fill(look: QrLook, w: Double, h: Double): ArtFill = when (look.way) { 1 -> ArtFill(look.ink, look.ink2, 0.0, 0.0, w, 0.0); 2 -> ArtFill(look.ink, look.ink2, 0.0, 0.0, 0.0, h); 3 -> ArtFill(look.ink, look.ink2, 0.0, h, w, 0.0); else -> ArtFill(look.ink, look.ink2, 0.0, 0.0, w, h) }

    /** The code alone, [side] wide, at (x, y). [icon] is the sign of its kind on a grid of 24. */
    fun code(m: Array<BooleanArray>, look: QrLook, side: Double, x: Double, y: Double, icon: List<String>): Pair<List<ArtPath>, List<ArtText>> {
        val n = m.size
        val k = side / n
        val hole = hole(n, look)
        val ink = fill(look, n.toDouble(), n.toDouble())
        val eyeInk = if (look.eyeInk != 0) ArtFill(look.eyeInk) else ink
        val (ring, middle) = eyes(n, look.eye)
        val out = ArrayList<ArtPath>()
        val words = ArrayList<ArtText>()
        out.add(ArtPath(dots(m, look.dot, hole), ink, k, x, y))
        out.add(ArtPath(ring, eyeInk, k, x, y, evenOdd = true))
        out.add(ArtPath(middle, eyeInk, k, x, y))
        if (hole > 0) {
            val w = hole - .8
            val at = (n - hole) / 2 + .4
            val colour = QrLogoMask.decodeColour(look.picture)
            val bits = QrLogoMask.decode(look.picture)
            if (look.mark == 3 && (colour != null || bits != null)) {
                out.add(ArtPath(box(at, at, w, w, w * .16), ArtFill(if (look.back == 0) -1 else look.back), k, x, y))
                val s = QrLogoMask.SIDE
                val cell = w * .92 / s
                val o = at + w * .04
                val parts = HashMap<Int, StringBuilder>()
                for (r in 0 until s) { var c = 0; while (c < s) { val v = colour?.index?.get(r * s + c) ?: if (bits!![r * s + c]) 1 else 0; if (v == 0) { c++; continue }; var e = c; while (e + 1 < s && (colour?.index?.get(r * s + e + 1) ?: if (bits!![r * s + e + 1]) 1 else 0) == v) e++; parts.getOrPut(colour?.palette?.getOrNull(v - 1) ?: look.ink) { StringBuilder() }.append("M${f(o + c * cell)} ${f(o + r * cell)}h${f((e - c + 1) * cell + .004)}v${f(cell + .004)}H${f(o + c * cell)}z"); c = e + 1 } }
                parts.forEach { (c, d) -> out.add(ArtPath(d.toString(), ArtFill(c), k, x, y)) }
            } else {
                out.add(ArtPath(box(at, at, w, w, w * .28), ArtFill(mix(look.ink, look.ink2)), k, x, y))
                val letters = look.letters.ifBlank { "LT" }
                if (look.mark == 2) words.add(ArtText(letters, x + n * k / 2, y + (n / 2.0 + w * (if (letters.length > 2) .14 else .2)) * k, w * k * (when (letters.length) { 1 -> .66; 2 -> .56; 3 -> .4; else -> .32 }), -1))
                else { val s = w * .66 / 24; icon.forEach { d -> out.add(ArtPath(d, null, s * k, x + (n / 2.0 - w * .33) * k, y + (n / 2.0 - w * .33) * k, line = -1, lineW = 2.2)) } }
            }
        }
        return out to words
    }

    /** The finished picture with its frame. [words] is the line of the frame, [under] are small lines below it. */
    fun picture(m: Array<BooleanArray>, look: QrLook, icon: List<String>, words: String, under: List<String> = emptyList()): Art {
        val paths = ArrayList<ArtPath>()
        val texts = ArrayList<ArtText>()
        val edge = if (look.board > 0) look.wide * .08 else 0.0
        val w = look.wide
        val u = w / 196.0
        val dark = look.board == 2
        val back = ArtFill(if (look.back == 0) 0 else look.back)
        val x0 = edge
        var y = edge
        fun put(side: Double, x: Double, top: Double) { val (p, t) = code(m, look, side, x, top, icon); paths.addAll(p); texts.addAll(t) }
        val size = (11.0 + 8.0 * look.textSize / 100.0) * u
        val line = size * 2.5
        val say = words.isNotBlank()
        // A long line gets smaller letters, so it stays inside the frame
        fun letters(room: Double): Double = minOf(if (words.length > 13) size * .93 else size, room / (words.length * .56).coerceAtLeast(1.0))
        val grade = { wide: Double, high: Double -> fill(look, wide, high) }
        // The box of the code is as high as [QrLook.tall] says; its corners and border are those of the design in every frame
        val ratio = look.tall / look.wide
        val corners = look.corners()
        fun edge(d: String, b: Double) { if (b > 0) paths.add(ArtPath(d, null, line = look.borderInk, lineW = b)) }
        when (look.frame) {
            0 -> {
                val h = look.tall
                val b = look.border
                if (look.back != 0) paths.add(ArtPath(outline(x0 + b / 2, y + b / 2, w - b, h - b, corners, look.corner), back))
                edge(outline(x0 + b / 2, y + b / 2, w - b, h - b, corners, look.corner), b)
                val side = (minOf(w, h) - 2 * look.room).coerceAtLeast(minOf(w, h) * .3)
                put(side, x0 + (w - side) / 2, y + (h - side) / 2)
                y += h
            }
            1 -> {
                val pad = 10 * u
                val inner = w - 2 * pad
                val high = inner * ratio
                val h = high + pad + (if (say) line else pad)
                val b = look.border
                paths.add(ArtPath(outline(x0 + b / 2, y + b / 2, w - b, h - b, corners, look.corner), ArtFill(look.ink, look.ink2, x0, y, x0 + w, y + h)))
                edge(outline(x0 + b / 2, y + b / 2, w - b, h - b, corners, look.corner), b)
                val top = if (look.top && say) y + line else y + pad
                paths.add(ArtPath(outline(x0 + pad, top, inner, high, corners.map { it * 2 / 3 }, look.corner), ArtFill(if (look.back == 0) -1 else look.back)))
                val least = minOf(inner, high)
                val side = least - 2 * (look.room * .83).coerceIn(least * .04, least * .3)
                put(side, x0 + (w - side) / 2, top + (high - side) / 2)
                if (say) texts.add(ArtText(words, x0 + w / 2, (if (look.top) y + line * .64 else y + pad + high + line * .64), letters(inner), -1, look.font))
                y += h
            }
            2 -> {
                val b = if (look.border > 0) look.border else 3.2 * u
                val high = w * ratio
                val h = high + if (say) line * .8 else 0.0
                val d = outline(x0 + b / 2, y + b / 2, w - b, h - b, corners, look.corner)
                paths.add(ArtPath(d, ArtFill(if (look.back == 0) -1 else look.back)))
                paths.add(ArtPath(d, null, line = if (look.border > 0) look.borderInk else mix(look.ink, look.ink2), lineW = b))
                val least = minOf(w, high)
                val side = least - 2 * (look.room.coerceIn(least * .05, least * .3) + b)
                val top = y + (high - side) / 2 + if (look.top && say) line * .8 else 0.0
                put(side, x0 + (w - side) / 2, top)
                if (say) texts.add(ArtText(words, x0 + w / 2, if (look.top) y + b + line * .72 else y + high - b * .5 + line * .36, letters(w - 30 * u), mix(look.ink, look.ink2), look.font))
                y += h
            }
            else -> {
                // The code on its card, and the words on a label or in a speech bubble
                val bubble = look.frame == 4
                val gap = if (bubble) 9 * u else 7 * u
                val tab = line * .92
                val high = w * ratio
                val first = bubble != !look.top
                val cardTop = if (say && first) y + tab + gap else y
                val b = if (look.border > 0) look.border else 1.2 * u
                val d = outline(x0 + b / 2, cardTop + b / 2, w - b, high - b, corners, look.corner)
                paths.add(ArtPath(d, ArtFill(if (look.back == 0) -1 else look.back)))
                paths.add(ArtPath(d, null, line = if (look.border > 0) look.borderInk else 0xFFE3E7ED.toInt(), lineW = b))
                val least = minOf(w, high)
                val side = least - 2 * look.room.coerceIn(least * .05, least * .3)
                put(side, x0 + (w - side) / 2, cardTop + (high - side) / 2)
                if (say) {
                    val at = if (first) y else cardTop + high + gap
                    val s = letters(w - 30 * u)
                    val wide = (words.length * .6 * s + 34 * u).coerceIn(w * .45, w)
                    val left = x0 + (w - wide) / 2
                    paths.add(ArtPath(box(left, at, wide, tab, if (bubble) 11 * u else tab / 2), grade(wide, tab).let { ArtFill(it.a, it.b, left, at, left + wide, at + tab) }))
                    if (bubble) { val c = x0 + w / 2; val e = if (first) at + tab - .2 * u else at + .2 * u; val t = if (first) gap * .95 else -gap * .95; paths.add(ArtPath("M${f(c - 8 * u)} ${f(e)}L${f(c)} ${f(e + t)}L${f(c + 8 * u)} ${f(e)}z", ArtFill(mix(look.ink, look.ink2)))) }
                    texts.add(ArtText(words, x0 + w / 2, at + tab * .5 + s * .34, s, -1, look.font))
                }
                y = cardTop + high + if (say && !first) tab + gap else 0.0
            }
        }
        val small = 9.5 * u
        under.filter { it.isNotBlank() }.forEach { l -> y += small * 1.9; texts.add(ArtText(l, x0 + w / 2, y - small * .35, minOf(small, w / (l.length * .56)), if (dark) 0xFFC9CDD4.toInt() else 0xFF5F6368.toInt(), 0, false)) }
        return Art(w + 2 * edge, y + edge, if (look.board == 1) -1 else if (dark) 0xFF101114.toInt() else 0, paths, texts)
    }

    /**
     * The code of [text] with the surest level that still keeps its dots large: when the level is left to the page (-1) it gives way for
     * long texts, and the small sign in the middle is left out there. Null when the text does not fit into any code.
     */
    fun make(text: String, look: QrLook): Pair<QrLook, Array<BooleanArray>>? {
        val long = text.toByteArray(Charsets.UTF_8).size > 90
        val l = if (long && look.mark == 1) look.copy(mark = 0) else look
        val levels = if (l.level >= 0) listOf(l.level) else if (l.mark > 0) listOf(3, 2) else if (long) listOf(1, 0) else listOf(2, 1, 0)
        levels.forEach { v -> QrCode.encode(text, v, 40)?.let { return l to it } }
        return null
    }

    /** The bare code without room around it, 100 wide. */
    fun plain(m: Array<BooleanArray>, look: QrLook, icon: List<String>): Art {
        val ground = look.back != -1 && look.back != 0
        val edge = if (ground) 5.0 else 0.0
        val (p, t) = code(m, look, 100.0 - 2 * edge, edge, edge, icon)
        return Art(100.0, 100.0, 0, if (ground) listOf(ArtPath(box(0.0, 0.0, 100.0, 100.0, 6.0), ArtFill(look.back))) + p else p, t)
    }

    /** A small piece of dots in one shape, for the list of shapes. */
    fun piece(m: Array<BooleanArray>, dot: Int, ink: Int): Art = Art(7.0, 7.0, 0, listOf(ArtPath(dots(m, dot, 0), ArtFill(ink), 1.0, -9.0, -1.0)))
    /** One eye in its shape. */
    fun eye(kind: Int, ink: Int): Art { val (r, c) = eyes(7, kind); val a = r.substringBefore("z") + "z" + r.substringAfter("z").substringBefore("z") + "z"; return Art(7.0, 7.0, 0, listOf(ArtPath(a, ArtFill(ink), evenOdd = true), ArtPath(c.substringBefore("z") + "z", ArtFill(ink)))) }

    private fun lum(c: Int): Double = QrStyle.contrast(c, 0xFF000000.toInt())
    /** How well a camera can read it, 0 to 1: the lighter of the two colours against the ground; light dots on dark ground count less. */
    fun ease(look: QrLook): Double {
        val ground = if (look.back == 0) -1 else look.back
        val inks = listOf(look.ink, if (look.ink2 == 0) look.ink else look.ink2, if (look.eyeInk == 0) look.ink else look.eyeInk)
        val least = inks.minOf { QrStyle.contrast(it, ground) }
        val turned = inks.any { lum(it) > lum(ground) }
        val v = ((least - 1.4) / 3.7).coerceIn(0.0, 1.0)
        return if (turned) v * .45 else v
    }
}

/** Writes an [Art] as an SVG file; [mm] is its real width. */
object ArtSvg {
    private fun f(v: Double): String = BigDecimal(v).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    private fun hex(c: Int): String = String.format("#%06X", c and 0xFFFFFF)
    private val FONTS = listOf("'Hind Siliguri', 'Noto Sans Bengali', Arial, sans-serif", "Georgia, 'Noto Serif Bengali', serif", "'Courier New', monospace", "'Comic Sans MS', cursive")

    fun write(a: Art, mm: Double): String {
        val out = StringBuilder("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"${f(mm)}mm\" height=\"${f(mm * a.h / a.w)}mm\" viewBox=\"0 0 ${f(a.w)} ${f(a.h)}\">\n")
        if (a.back != 0) out.append("<rect width=\"${f(a.w)}\" height=\"${f(a.h)}\" fill=\"${hex(a.back)}\"/>\n")
        a.paths.forEachIndexed { i, p ->
            val g = p.fill
            if (g != null && g.two) out.append("<defs><linearGradient id=\"g$i\" gradientUnits=\"userSpaceOnUse\" x1=\"${f(g.x1)}\" y1=\"${f(g.y1)}\" x2=\"${f(g.x2)}\" y2=\"${f(g.y2)}\"><stop offset=\"0\" stop-color=\"${hex(g.a)}\"/><stop offset=\"1\" stop-color=\"${hex(g.b)}\"/></linearGradient></defs>\n")
            val move = if (p.k == 1.0 && p.dx == 0.0 && p.dy == 0.0) "" else " transform=\"translate(${f(p.dx)} ${f(p.dy)}) scale(${BigDecimal(p.k).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()})\""
            out.append("<path d=\"${p.d}\"$move fill=\"${if (g == null) "none" else if (g.two) "url(#g$i)" else hex(g.a)}\"${if (p.evenOdd) " fill-rule=\"evenodd\"" else ""}${if (p.lineW > 0) " stroke=\"${hex(p.line)}\" stroke-width=\"${f(p.lineW)}\" stroke-linecap=\"round\" stroke-linejoin=\"round\"${if (p.dash > 0) " stroke-dasharray=\"${f(p.dash)} ${f(p.dash)}\"" else ""}" else ""}/>\n")
        }
        a.texts.forEach { t -> out.append("<text x=\"${f(t.x)}\" y=\"${f(t.y)}\" text-anchor=\"middle\" font-family=\"${FONTS[t.font.coerceIn(0, 3)]}\" font-size=\"${f(t.size)}\"${if (t.bold) " font-weight=\"600\"" else ""} fill=\"${hex(t.ink)}\">${SceneSvg.escape(t.text)}</text>\n") }
        return out.append("</svg>\n").toString()
    }
}

/** The bars of shops and stores. */
object Bars {
    private val L = listOf("0001101", "0011001", "0010011", "0111101", "0100011", "0110001", "0101111", "0111011", "0110111", "0001011")
    private val PARITY = listOf("LLLLLL", "LLGLGG", "LLGGLG", "LLGGGL", "LGLLGG", "LGGLLG", "LGGGLL", "LGLGLG", "LGLGGL", "LGGLGL")

    /** The last digit of an EAN or UPC number, worked out from the others. */
    fun check(digits: String): Int = (10 - digits.reversed().mapIndexed { i, c -> (c - '0') * if (i % 2 == 0) 3 else 1 }.sum() % 10) % 10
    /** Is the last digit of an EAN-13, EAN-8 or UPC-A number right? */
    fun valid(s: String): Boolean = s.length in listOf(8, 12, 13) && s.all { it.isDigit() } && check(s.dropLast(1)) == s.last() - '0'

    /** 95 stripes, true = black; null when it is no number of 12 or 13 digits. */
    fun ean13(number: String): BooleanArray? {
        val d = number.filter { it.isDigit() }.let { if (it.length == 12) it + check(it) else it }
        if (!valid(d) || d.length != 13) return null
        fun flip(s: String) = s.map { if (it == '0') '1' else '0' }.joinToString("")
        val bits = "101" + d.substring(1, 7).mapIndexed { i, c -> if (PARITY[d[0] - '0'][i] == 'L') L[c - '0'] else flip(L[c - '0']).reversed() }.joinToString("") + "01010" + d.substring(7).map { flip(L[it - '0']) }.joinToString("") + "101"
        return BooleanArray(95) { bits[it] == '1' }
    }

    private val C128 = ("212222 222122 222221 121223 121322 131222 122213 122312 132212 221213 221312 231212 112232 122132 122231 113222 123122 123221 223211 221132 221231 213212 223112 312131 311222 321122 321221 312212 322112 322211 212123 212321 232121 111323 131123 131321 112313 132113 132311 211313 231113 231311 112133 112331 132131 113123 113321 133121 313121 211331 231131 213113 213311 213131 311123 311321 331121 312113 312311 332111 314111 221411 431111 111224 111422 121124 121421 141122 141221 112214 112412 122114 122411 142112 142211 241211 221114 413111 241112 134111 111242 121142 121241 114212 124112 124211 411212 421112 421211 212141 214121 412121 111143 111341 131141 114113 114311 411113 411311 113141 114131 311141 411131 211412 211214 211232 2331112").split(' ')

    /** Code 128 with letters, digits and signs of a keyboard; long numbers are written in pairs. Null when a letter has no bars (Bangla). */
    fun code128(text: String): BooleanArray? {
        if (text.isEmpty() || text.length > 80 || text.any { it.code !in 32..126 }) return null
        val codes = ArrayList<Int>()
        if (text.length >= 4 && text.length % 2 == 0 && text.all { it.isDigit() }) { codes.add(105); text.chunked(2).forEach { codes.add(it.toInt()) } } else { codes.add(104); text.forEach { codes.add(it.code - 32) } }
        codes.add((codes[0] + codes.drop(1).mapIndexed { i, c -> (i + 1) * c }.sum()) % 103)
        codes.add(106)
        val out = ArrayList<Boolean>()
        codes.forEach { c -> C128[c].forEachIndexed { i, w -> repeat(w - '0') { out.add(i % 2 == 0) } } }
        return out.toBooleanArray()
    }

    /** The bars with their number under them. */
    fun picture(bits: BooleanArray, label: String, ean: Boolean, ink: Int = QrLook.DARK, back: Int = -1): Art {
        val quiet = if (ean) 11.0 else 10.0
        val w = bits.size + 2 * quiet
        val h = if (ean) 62.0 else 54.0
        val d = StringBuilder()
        var i = 0
        while (i < bits.size) { if (!bits[i]) { i++; continue }; var e = i; while (e + 1 < bits.size && bits[e + 1] && !(ean && ((e < 3) != (e + 1 < 3)))) e++; val long = ean && (i < 3 || i in 45..49 || i >= 92); d.append("M${quiet + i} 2h${e - i + 1}v${if (long) 56 else if (ean) 49 else 40}H${quiet + i}z"); i = e + 1 }
        val texts = if (!ean) listOf(ArtText(label, w / 2, 51.0, minOf(8.0, w / (label.length * .6)), ink, 0, false)) else
            listOf(ArtText(label.take(1), 5.0, 60.5, 8.6, ink, 0, false)) + label.substring(1).mapIndexed { k, c -> ArtText(c.toString(), quiet + if (k < 6) 6.5 + k * 7 else 53.5 + (k - 6) * 7, 60.5, 8.6, ink, 0, false) }
        return Art(w, h, back, listOf(ArtPath(d.toString(), ArtFill(ink))), texts)
    }
}
