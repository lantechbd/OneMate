package com.lantechbd.onemate.ui

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.lantechbd.onemate.engine.FlipMath
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val Amber = Color(0xFFFFB020)
private val Purple = Color(0xFF9637B4)

/**
 * A picture of a keypad: the point (x, y) of the changing part of the screen is the pixel (x + [dx], y + [dy]) of [bitmap].
 */
internal class FlipFace(val bitmap: Bitmap, private val dx: Float, private val dy: Float) {
    /** Paints the picture in page places; used for turned, tilted and rounded pieces. */
    val paint: Paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply { setTranslate(-dx, -dy) })
        }
    }

    private val flatPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val source = android.graphics.Rect()
    private val target = RectF()

    /** The rectangle from (l, t) to (r, b) of the page, flat in its own place. */
    fun flat(canvas: android.graphics.Canvas, l: Float, t: Float, r: Float, b: Float) {
        source.set((l + dx).roundToInt(), (t + dy).roundToInt(), (r + dx).roundToInt(), (b + dy).roundToInt())
        target.set(l, t, r, b)
        canvas.drawBitmap(bitmap, source, target, flatPaint)
    }

    /** The average colour of a small square of the page (only for a picture whose pixels can be read). */
    fun colourAt(l: Float, t: Float, size: Float): Int {
        var red = 0
        var green = 0
        var blue = 0
        for (i in 0..2) for (j in 0..2) {
            val x = (l + dx + size * (i + 0.5f) / 3f).toInt().coerceIn(0, bitmap.width - 1)
            val y = (t + dy + size * (j + 0.5f) / 3f).toInt().coerceIn(0, bitmap.height - 1)
            val c = bitmap.getPixel(x, y)
            red += android.graphics.Color.red(c)
            green += android.graphics.Color.green(c)
            blue += android.graphics.Color.blue(c)
        }
        return android.graphics.Color.rgb(red / 9, green / 9, blue / 9)
    }
}

/** One changing part of the screen: its size, the old keypad, and the new one when the animation draws it. */
internal class FlipFrame(
    val w: Float, val h: Float, val forward: Boolean, val old: FlipFace, val new: FlipFace?, val fingerY: Float, val background: Color,
    /** The colours of the dust cells, filled on the first frame that needs them. */
    val dust: IntArray,
)

internal fun DrawScope.drawFlipEffect(style: Int, p: Float, f: FlipFrame) {
    if (p >= 1f) return
    val new = f.new
    if (p <= 0f || (FlipMath.needsNewPicture(style) && new == null)) {
        drawIntoCanvas { f.old.flat(it.nativeCanvas, 0f, 0f, f.w, f.h) }
        return
    }
    when (style) {
        FlipMath.SWEEP -> sweep(p, f)
        FlipMath.WAVE -> wave(p, f)
        FlipMath.TILES -> if (new != null) tiles(p, f, new)
        FlipMath.CUBE -> if (new != null) cube(p, f, new)
        FlipMath.CARDS -> if (new != null) cards(p, f, new)
        FlipMath.DUST -> dust(p, f)
    }
}

/** A soft light around a shape, made of wider and fainter lines (works on every phone). */
private fun DrawScope.glow(path: Path, color: Color, width: Float, alpha: Float, blend: BlendMode = BlendMode.SrcOver) {
    for (k in 1..5) {
        drawPath(
            path, color.copy(alpha = (alpha * 0.2f).coerceIn(0f, 1f)),
            style = Stroke(width * k / 5f, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = blend,
        )
    }
}

// ---------------------------------------------------------------- T1 light sweep

private fun DrawScope.sweep(p: Float, f: FlipFrame) {
    val w = f.w
    val h = f.h
    val u = FlipMath.unit(w, h)
    val lift = FlipMath.sweepLift(p)
    val side = if (f.forward) 1f else -1f
    val top = FlipMath.mirror(FlipMath.sweepEdge(p, 0f, w, h), w, f.forward)
    val bottom = FlipMath.mirror(FlipMath.sweepEdge(p, h, w, h), w, f.forward)
    val far = if (f.forward) -2f * w else 3f * w
    val oldSide = Path().apply { moveTo(far, 0f); lineTo(top, 0f); lineTo(bottom, h); lineTo(far, h); close() }
    clipPath(oldSide) { drawIntoCanvas { f.old.flat(it.nativeCanvas, 0f, 0f, w, h) } }
    // Across the slanted line, pointing towards the new keypad
    val length = sqrt(1f + FlipMath.SWEEP_SLANT * FlipMath.SWEEP_SLANT)
    val normal = Offset(side / length, -FlipMath.SWEEP_SLANT / length)
    val middle = Offset((top + bottom) / 2f, h / 2f)

    /** A strip of light or shade along the line; [alpha] gets the distance across it in size units. */
    fun strip(from: Float, to: Float, color: Color, blend: BlendMode, alpha: (Float) -> Float) {
        val steps = 12
        val stops = Array(steps + 1) { i ->
            val d = from + (to - from) * i / steps
            val end = i == 0 || i == steps
            (i / steps.toFloat()) to color.copy(alpha = if (end) 0f else (alpha(d) * lift).coerceIn(0f, 1f))
        }
        val band = Path().apply {
            val a = from * u * side
            val b = to * u * side
            moveTo(top + a, 0f); lineTo(top + b, 0f); lineTo(bottom + b, h); lineTo(bottom + a, h); close()
        }
        drawPath(
            band, Brush.linearGradient(colorStops = *stops, start = middle + normal * (from * u), end = middle + normal * (to * u)),
            blendMode = blend,
        )
    }
    // Shade on the old keypad next to the light: strongest at the line
    val shade = Path().apply {
        val b = -480f * u * side
        moveTo(top + b, 0f); lineTo(top, 0f); lineTo(bottom, h); lineTo(bottom + b, h); close()
    }
    drawPath(
        shade,
        Brush.linearGradient(
            0f to Color.Black.copy(alpha = 0.42f * lift), 0.18f to Color.Black.copy(alpha = 0.26f * lift),
            0.36f to Color.Black.copy(alpha = 0.15f * lift), 0.7f to Color.Black.copy(alpha = 0.05f * lift), 1f to Color.Transparent,
            start = middle, end = middle + normal * (-480f * u),
        ),
    )
    strip(-2f, 220f, Color(0xFFFFE2B0), BlendMode.Screen) { 0.09f * exp(-max(it, 0f) / 80f) }
    strip(-130f, 240f, Purple, BlendMode.Screen) { val d = (it - 55f) / 62f; 0.75f * exp(-d * d) }
    strip(-80f, 80f, Amber, BlendMode.Screen) { val d = it / 27f; 0.95f * exp(-d * d) }
    strip(-11f, 11f, Color(0xFFFFF8E2), BlendMode.Screen) { val d = it / 3.6f; exp(-d * d) }
    // Small twinkling stars beside the line
    for (i in 0 until 46) {
        val off = -70f + 180f * FlipMath.random(i, 1)
        val y = (0.02f + 0.96f * FlipMath.random(i, 2)) * h
        val size = 3f + 8f * FlipMath.random(i, 3)
        val k = max(0f, sin(6.28f * FlipMath.random(i, 4) + p * 17f)) * lift
        if (k < 0.05f) continue
        val x = top + (bottom - top) * y / h + side * off * u
        val r = size * k * u
        val colour = Color(0xFFFFD682).copy(alpha = k.coerceIn(0f, 1f))
        drawCircle(colour.copy(alpha = 0.22f * k), radius = r * 0.9f, center = Offset(x, y), blendMode = BlendMode.Screen)
        drawLine(colour, Offset(x - r, y), Offset(x + r, y), strokeWidth = 2f * u, blendMode = BlendMode.Screen)
        drawLine(colour, Offset(x, y - r), Offset(x, y + r), strokeWidth = 2f * u, blendMode = BlendMode.Screen)
        drawCircle(colour, radius = 2f * u, center = Offset(x, y), blendMode = BlendMode.Screen)
    }
}

// ---------------------------------------------------------------- T2 liquid wave

private fun DrawScope.wave(p: Float, f: FlipFrame) {
    val w = f.w
    val h = f.h
    val u = FlipMath.unit(w, h)
    val s = FlipMath.arch(p)
    val fy = f.fingerY.coerceIn(h * 0.1f, h * 0.9f)
    val steps = 72
    val edge = FloatArray(steps + 1) { FlipMath.waveEdge(p, h * it / steps, w, h, fy) }
    val band = FloatArray(steps + 1) { FlipMath.waveBand(p, h * it / steps, w, h) }
    val ahead = FloatArray(steps + 1) { FlipMath.waveAhead(p, h * it / steps, w, h, fy) }
    fun x(v: Float) = FlipMath.mirror(v, w, f.forward)
    fun line(at: (Int) -> Float) = Path().apply {
        for (i in 0..steps) if (i == 0) moveTo(x(at(i)), 0f) else lineTo(x(at(i)), h * i / steps)
    }
    fun between(from: (Int) -> Float, to: (Int) -> Float) = Path().apply {
        for (i in 0..steps) if (i == 0) moveTo(x(from(i)), 0f) else lineTo(x(from(i)), h * i / steps)
        for (i in steps downTo 0) lineTo(x(to(i)), h * i / steps)
        close()
    }
    val front = line { edge[it] }
    val oldSide = between({ -2f * w }, { edge[it] })
    val strong = min(1f, s * 2f)
    clipPath(oldSide) {
        drawIntoCanvas { f.old.flat(it.nativeCanvas, 0f, 0f, w, h) }
        // The shadow the wave throws on the old keypad
        for (width in floatArrayOf(24f, 56f, 100f, 160f, 240f)) {
            drawPath(front, Color.Black.copy(alpha = 0.13f * strong), style = Stroke(width * u * 0.8f, join = StrokeJoin.Round))
        }
    }
    drawPath(between({ ahead[it] }, { edge[it] }), Purple.copy(alpha = 0.42f))
    // A soft light of the wave on the new keypad
    glow(line { edge[it] + band[it] + 10f * u }, Purple, 70f * u * s, 0.5f)
    // The body: amber in front, purple behind
    val layers = 8
    for (k in 0 until layers) {
        drawPath(between({ edge[it] + band[it] * k / layers }, { edge[it] + band[it] }), lerp(Amber, Purple, (k + 0.5f) / layers))
    }
    drawPath(
        line { edge[it] + 6f * u }, Color(0xFFFFF4D6).copy(alpha = 0.95f * strong),
        style = Stroke(5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Screen,
    )
    drawPath(
        line { edge[it] + band[it] - 4f * u }, Color(0xFFFFDCFF).copy(alpha = 0.55f * strong),
        style = Stroke(4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Screen,
    )
    // Drops that jump ahead of the finger
    val tip = w * (1f - p) - 210f * u * s
    val drops = arrayOf(floatArrayOf(-52f, -74f, 15f), floatArrayOf(-78f, 12f, 9f), floatArrayOf(-40f, 82f, 12f), floatArrayOf(-100f, -34f, 5f))
    for (d in drops) {
        val r = d[2] * u * s
        if (r < 1f) continue
        val cx = x(tip + d[0] * u * s)
        val cy = fy + d[1] * u
        drawCircle(Amber.copy(alpha = 0.92f), radius = r, center = Offset(cx, cy))
        drawCircle(Color(0xFFFFF6DC).copy(alpha = 0.92f), radius = r * 0.24f, center = Offset(cx - r * 0.28f, cy - r * 0.32f))
    }
}

// ---------------------------------------------------------------- T3 key tiles

private fun polyMatrix(l: Float, t: Float, r: Float, b: Float, quad: FloatArray): Matrix =
    Matrix().apply { setPolyToPoly(floatArrayOf(l, t, r, t, r, b, l, b), 0, quad, 0, 4) }

private fun quadPath(q: FloatArray): Path = Path().apply { moveTo(q[0], q[1]); lineTo(q[2], q[3]); lineTo(q[4], q[5]); lineTo(q[6], q[7]); close() }

private fun DrawScope.tiles(p: Float, f: FlipFrame, new: FlipFace) {
    val columns = FlipMath.tileColumns(f.w, f.h)
    val rows = FlipMath.tileRows(f.w, f.h)
    val u = FlipMath.unit(f.w, f.h)
    val bw = f.w / columns
    val bh = f.h / rows
    drawRect(f.background, Offset.Zero, Size(f.w, f.h))
    val turning = ArrayList<IntArray>()
    val times = ArrayList<Float>()
    for (c in 0 until columns) for (r in 0 until rows) {
        val t = FlipMath.tileTime(p, FlipMath.tileDelay(c, r, columns, rows, f.forward))
        if (t > 0f && t < 1f) {
            turning.add(intArrayOf(c, r))
            times.add(t)
        } else {
            val face = if (t <= 0f) f.old else new
            val l = (c * bw).roundToInt().toFloat()
            val top = (r * bh).roundToInt().toFloat()
            drawIntoCanvas { face.flat(it.nativeCanvas, l, top, ((c + 1) * bw).roundToInt().toFloat(), ((r + 1) * bh).roundToInt().toFloat()) }
        }
    }
    // The highest tiles are drawn last
    val order = turning.indices.sortedBy { sin(PI.toFloat() * times[it]) }
    val veil = Paint(Paint.ANTI_ALIAS_FLAG)
    val back = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = f.background.toArgb() }
    for (i in order) {
        val (c, r) = turning[i]
        val t = times[i]
        val angle = PI.toFloat() * FlipMath.smooth(t)
        val lift = sin(angle).coerceIn(0f, 1f)
        val l = c * bw
        val top = r * bh
        val quad = FlipMath.tileQuad(t, l + bw / 2f, top + bh / 2f, bw, bh, f.forward)
        val face = if (angle < PI.toFloat() / 2f) f.old else new
        val round = 30f * u * lift
        glow(quadPath(quad), Color(0xFFFFA014), 34f * u, 0.5f * lift)
        veil.color = Color(0xFF615645).copy(alpha = 0.35f * lift).toArgb()
        drawIntoCanvas {
            val canvas = it.nativeCanvas
            canvas.save()
            canvas.concat(polyMatrix(l, top, l + bw, top + bh, quad))
            canvas.drawRoundRect(l, top, l + bw, top + bh, round, round, back)
            canvas.drawRoundRect(l, top, l + bw, top + bh, round, round, face.paint)
            canvas.drawRoundRect(l, top, l + bw, top + bh, round, round, veil)
            val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f * u
                color = Amber.copy(alpha = (0.82f * lift * sqrt(lift)).coerceIn(0f, 1f)).toArgb()
            }
            canvas.drawRoundRect(l + 1.5f * u, top + 1.5f * u, l + bw - 1.5f * u, top + bh - 1.5f * u, round, round, rim)
            canvas.restore()
        }
    }
}

// ---------------------------------------------------------------- T4 cube

private fun DrawScope.cube(p: Float, f: FlipFrame, new: FlipFace) {
    val w = f.w
    val h = f.h
    val u = FlipMath.unit(w, h)
    val s = FlipMath.arch(p)
    val angle = PI.toFloat() / 2f * p
    drawRect(f.background, Offset.Zero, Size(w, h))
    drawRect(
        Brush.radialGradient(listOf(Color(0xFF341A3E).copy(alpha = s), Color.Transparent), center = Offset(w / 2f, h / 2f), radius = max(w, h) * 0.55f),
        Offset.Zero, Size(w, h), blendMode = BlendMode.Screen,
    )
    val (oldQuad, newQuad) = FlipMath.cubeFaces(p, w, h, f.forward)
    val back = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = f.background.toArgb() }
    val veil = Paint(Paint.ANTI_ALIAS_FLAG)
    fun side(face: FlipFace, quad: FloatArray, lit: Float) {
        // A side seen from behind (its right corner left of its left one) or edge on is not drawn
        if (quad[2] - quad[0] < 1.5f) return
        veil.color = Color(0xFF1A1720).copy(alpha = (0.62f * (1f - lit)).coerceIn(0f, 1f)).toArgb()
        drawIntoCanvas {
            val canvas = it.nativeCanvas
            canvas.save()
            canvas.concat(polyMatrix(0f, 0f, w, h, quad))
            canvas.drawRect(0f, 0f, w, h, back)
            canvas.drawRect(0f, 0f, w, h, face.paint)
            canvas.drawRect(0f, 0f, w, h, veil)
            canvas.restore()
        }
        drawPath(quadPath(quad), Color(0x96A0783C), style = Stroke(2f * u))
    }
    side(f.old, oldQuad, kotlin.math.cos(angle))
    side(new, newQuad, sin(angle))
    // The glowing edge where the two sides meet
    val strength = min(1f, s * 1.6f)
    val corner = if (f.forward) 0 else 2
    val low = if (f.forward) 6 else 4
    val seam = Path().apply { moveTo(newQuad[corner], newQuad[corner + 1]); lineTo(newQuad[low], newQuad[low + 1]) }
    glow(seam, Amber, 52f * u, 1f * strength)
    drawPath(seam, Color(0xFFFFE8B4).copy(alpha = strength), style = Stroke(3f * u, cap = StrokeCap.Round))
}

// ---------------------------------------------------------------- T5 cards

private fun DrawScope.cards(p: Float, f: FlipFrame, new: FlipFace) {
    val w = f.w
    val h = f.h
    val u = FlipMath.unit(w, h)
    val s = FlipMath.arch(p)
    drawRect(Color(0xFF040406), Offset.Zero, Size(w, h))
    drawRect(
        Brush.radialGradient(
            listOf(Color(0xFF3A2206).copy(alpha = s), Color.Transparent),
            center = Offset(FlipMath.mirror(w * 0.75f, w, f.forward), h * 0.55f), radius = 460f * u,
        ),
        Offset.Zero, Size(w, h), blendMode = BlendMode.Screen,
    )
    val back = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = f.background.toArgb() }
    val shade = Paint(Paint.ANTI_ALIAS_FLAG)
    val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f * u }
    fun card(face: FlipFace, pose: FlipMath.Card) {
        drawIntoCanvas {
            val canvas = it.nativeCanvas
            canvas.save()
            canvas.translate(w / 2f + pose.shift, h / 2f)
            canvas.rotate(pose.angle)
            canvas.scale(pose.scale, pose.scale)
            canvas.translate(-w / 2f, -h / 2f)
            val r = pose.radius
            // The soft shadow under the card
            for (k in 1..5) {
                val grow = 9f * u * k
                shade.color = Color.Black.copy(alpha = 0.14f).toArgb()
                canvas.drawRoundRect(14f * u - grow, 22f * u - grow, w + 14f * u + grow, h + 22f * u + grow, r + grow, r + grow, shade)
            }
            canvas.drawRoundRect(0f, 0f, w, h, r, r, back)
            canvas.drawRoundRect(0f, 0f, w, h, r, r, face.paint)
            shade.color = Color.Black.copy(alpha = (1f - pose.light).coerceIn(0f, 1f)).toArgb()
            canvas.drawRoundRect(0f, 0f, w, h, r, r, shade)
            rim.color = Color(0xFFFFBE50).copy(alpha = pose.rim.coerceIn(0f, 1f)).toArgb()
            canvas.drawRoundRect(1.5f * u, 1.5f * u, w - 1.5f * u, h - 1.5f * u, r, r, rim)
            canvas.restore()
        }
    }
    card(new, FlipMath.newCard(p, w, h, f.forward))
    card(f.old, FlipMath.oldCard(p, w, h, f.forward))
}

// ---------------------------------------------------------------- T6 light dust

/** How many cells the dust picture has down a part of [w] x [h]. */
internal fun dustRows(w: Float, h: Float): Int = kotlin.math.ceil(h / (w / FlipMath.DUST_ACROSS)).toInt().coerceAtLeast(1)

private fun DrawScope.dust(p: Float, f: FlipFrame) {
    val w = f.w
    val h = f.h
    val u = FlipMath.unit(w, h)
    val columns = FlipMath.DUST_ACROSS
    val cell = w / columns
    val rows = dustRows(w, h)
    // Old cells first (whole columns in one piece), flying specks above them
    var from = -1
    var to = -1
    for (c in 0 until columns) {
        if (p <= FlipMath.dustEarliest((c + 0.5f) / columns, f.forward)) { if (from < 0) from = c; to = c }
    }
    if (from >= 0) drawIntoCanvas { f.old.flat(it.nativeCanvas, (from * cell).roundToInt().toFloat(), 0f, ((to + 1) * cell).roundToInt().toFloat(), h) }
    val flying = ArrayList<Int>()
    val ages = ArrayList<Float>()
    for (c in 0 until columns) {
        val across = (c + 0.5f) / columns
        if (c in from..to || p >= FlipMath.dustLatest(across, f.forward) + FlipMath.DUST_LIFE) continue
        for (r in 0 until rows) {
            val index = r * columns + c
            val age = FlipMath.dustAge(p, FlipMath.dustStart(across, FlipMath.random(index, 11), f.forward))
            if (age <= 0f) {
                val l = (c * cell).roundToInt().toFloat()
                val t = (r * cell).roundToInt().toFloat()
                drawIntoCanvas { f.old.flat(it.nativeCanvas, l, t, ((c + 1) * cell).roundToInt().toFloat(), min(h, ((r + 1) * cell).roundToInt().toFloat())) }
            } else if (age < 1f) {
                flying.add(index)
                ages.add(age)
            }
        }
    }
    for (i in flying.indices) {
        val index = flying[i]
        if (index >= f.dust.size) continue
        val k = ages[i]
        val c = index % columns
        val r = index / columns
        // A cell colour is read once (0 = not read yet; a read colour is never 0 because it is opaque)
        if (f.dust[index] == 0) f.dust[index] = f.old.colourAt(c * cell, r * cell, cell)
        val own = Color(f.dust[index])
        val r2 = FlipMath.random(index, 12)
        val r3 = FlipMath.random(index, 13)
        // Most dark cells just fade away, so the new keypad is not hidden by dark specks
        if (max(own.red, max(own.green, own.blue)) < 0.2f && r2 > 0.12f) continue
        val colour = lerp(own, if (r3 < 0.72f) Amber else Color(0xFFC869E6), min(1f, k * 1.5f))
        val side = if (f.forward) 1f else -1f
        val px = (c + 0.5f) * cell + side * Math.pow(k.toDouble(), 1.4).toFloat() * (50f + 190f * r2) * u
        val py = (r + 0.5f) * cell - (k * (190f * r3 - 50f) + 26f * sin(k * 5f + r2 * 6f) * min(1f, k * 3f)) * u
        val radius = cell * 0.62f * (1f - k) + 1.2f * u
        val alpha = (1f - k * k).coerceIn(0f, 1f)
        val corner = radius * min(1f, k * 2f)
        if (k > 0.06f) drawCircle(colour.copy(alpha = alpha * 0.18f), radius = radius * 2.1f, center = Offset(px, py))
        drawRoundRect(colour.copy(alpha = alpha), Offset(px - radius, py - radius), Size(radius * 2f, radius * 2f), CornerRadius(corner, corner))
    }
}
