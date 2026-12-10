package com.lantechbd.onemate.ui

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Photo editor for customer pictures: rotate, flip, square crop and perspective crop.
 * Crop: drag a corner to resize (the opposite corner stays where it is), drag inside to move. A dotted circle inside the
 * square shows how the picture looks when it is shown round. Perspective: drag each of the four corners freely;
 * the area inside is straightened into a rectangle.
 */
@Composable
fun PhotoEditor(source: Bitmap, onDone: (Bitmap) -> Unit, onCancel: () -> Unit) {
    BackHandler(onBack = onCancel)
    var bmp by remember { mutableStateOf(source) }
    var perspective by remember { mutableStateOf(false) }
    // Square crop: left, top and side length, in picture pixels
    val firstSide = min(source.width, source.height) * 0.9f
    var sx by remember { mutableFloatStateOf((source.width - firstSide) / 2f) }
    var sy by remember { mutableFloatStateOf((source.height - firstSide) / 2f) }
    var side by remember { mutableFloatStateOf(firstSide) }
    // Perspective crop: four corners (top-left, top-right, bottom-right, bottom-left)
    val quad = remember {
        mutableStateListOf(
            Offset(source.width * 0.1f, source.height * 0.1f), Offset(source.width * 0.9f, source.height * 0.1f),
            Offset(source.width * 0.9f, source.height * 0.9f), Offset(source.width * 0.1f, source.height * 0.9f),
        )
    }

    fun reset(b: Bitmap) {
        bmp = b
        side = min(b.width, b.height) * 0.9f
        sx = (b.width - side) / 2f; sy = (b.height - side) / 2f
        quad[0] = Offset(b.width * 0.1f, b.height * 0.1f); quad[1] = Offset(b.width * 0.9f, b.height * 0.1f)
        quad[2] = Offset(b.width * 0.9f, b.height * 0.9f); quad[3] = Offset(b.width * 0.1f, b.height * 0.9f)
    }
    fun transform(m: Matrix) = reset(Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true))

    fun squareCorners() = listOf(Offset(sx, sy), Offset(sx + side, sy), Offset(sx + side, sy + side), Offset(sx, sy + side))

    Column(Modifier.fillMaxSize().background(Color(0xFF0A0A0A)).systemBarsPadding().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            EditorButton(t("Cancel", "বাতিল"), false, onCancel)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                BasicText(t("Edit photo", "ছবি এডিট"), style = label(17, Color.White, FontWeight.SemiBold))
            }
            EditorButton(t("Done", "ঠিক আছে"), true) {
                val out = if (perspective) warp(bmp, quad.toList()) else {
                    val sidePx = side.roundToInt().coerceIn(8, min(bmp.width, bmp.height))
                    val x = sx.roundToInt().coerceIn(0, bmp.width - sidePx)
                    val y = sy.roundToInt().coerceIn(0, bmp.height - sidePx)
                    Bitmap.createBitmap(bmp, x, y, sidePx, sidePx)
                }
                onDone(out)
            }
        }
        Canvas(
            Modifier.weight(1f).fillMaxWidth().mouseGrab().pointerInput(bmp, perspective) {
                var active = -1
                // Distance between the finger and the grabbed corner, so the corner does not jump under the finger
                var grabX = 0f; var grabY = 0f
                val bw = bmp.width.toFloat(); val bh = bmp.height.toFloat()
                // The picture is drawn inside a margin, so a corner on the very edge of the picture can still be grabbed and dragged
                val margin = EDITOR_MARGIN_DP.dp.toPx()
                fun fit(): Triple<Float, Float, Float> {
                    val s = min((size.width - 2f * margin) / bw, (size.height - 2f * margin) / bh)
                    return Triple(s, (size.width - bw * s) / 2f, (size.height - bh * s) / 2f)
                }
                detectDragGestures(
                    onDragStart = { pos ->
                        val (s, ox, oy) = fit()
                        val pts = if (perspective) quad.toList() else squareCorners()
                        val reach = 56.dp.toPx()
                        var best = -1; var bestD = Float.MAX_VALUE
                        pts.forEachIndexed { i, p ->
                            val d = (Offset(ox + p.x * s, oy + p.y * s) - pos).getDistance()
                            if (d < reach && d < bestD) { best = i; bestD = d }
                        }
                        val ix = (pos.x - ox) / s; val iy = (pos.y - oy) / s
                        active = when {
                            best >= 0 -> best
                            !perspective && ix >= sx && ix <= sx + side && iy >= sy && iy <= sy + side -> 4
                            else -> -1
                        }
                        if (best >= 0) { grabX = pts[best].x - ix; grabY = pts[best].y - iy }
                    },
                    onDrag = { change, drag ->
                        change.consume()
                        val (s, ox, oy) = fit()
                        val ix = (change.position.x - ox) / s + grabX
                        val iy = (change.position.y - oy) / s + grabY
                        if (perspective) {
                            if (active in 0..3) quad[active] = Offset(ix.coerceIn(0f, bw), iy.coerceIn(0f, bh))
                        } else if (active == 4) {
                            sx = (sx + drag.x / s).coerceIn(0f, bw - side)
                            sy = (sy + drag.y / s).coerceIn(0f, bh - side)
                        } else if (active in 0..3) {
                            // The opposite corner stays fixed; the square grows or shrinks toward the finger, up to the picture edge
                            val anchor = squareCorners()[(active + 2) % 4]
                            val dirX = if (active == 1 || active == 2) 1f else -1f
                            val dirY = if (active == 2 || active == 3) 1f else -1f
                            val room = min(if (dirX > 0f) bw - anchor.x else anchor.x, if (dirY > 0f) bh - anchor.y else anchor.y)
                            val want = max((ix - anchor.x) * dirX, (iy - anchor.y) * dirY)
                            val ns = want.coerceIn(min(24f, room), room)
                            sx = if (dirX > 0f) anchor.x else anchor.x - ns
                            sy = if (dirY > 0f) anchor.y else anchor.y - ns
                            side = ns
                        }
                    },
                )
            },
        ) {
            val bw = bmp.width.toFloat(); val bh = bmp.height.toFloat()
            val margin = EDITOR_MARGIN_DP.dp.toPx()
            val s = min((size.width - 2f * margin) / bw, (size.height - 2f * margin) / bh)
            val ox = (size.width - bw * s) / 2f; val oy = (size.height - bh * s) / 2f
            drawImage(bmp.asImageBitmap(), dstOffset = IntOffset(ox.roundToInt(), oy.roundToInt()), dstSize = IntSize((bw * s).roundToInt(), (bh * s).roundToInt()))
            val pts = (if (perspective) quad.toList() else squareCorners()).map { Offset(ox + it.x * s, oy + it.y * s) }
            val area = Path().apply {
                moveTo(pts[0].x, pts[0].y); lineTo(pts[1].x, pts[1].y); lineTo(pts[2].x, pts[2].y); lineTo(pts[3].x, pts[3].y); close()
            }
            // Dim everything outside the chosen area
            val dim = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(ox, oy, ox + bw * s, oy + bh * s))
                addPath(area)
            }
            drawPath(dim, Color.Black.copy(alpha = 0.58f))
            drawPath(area, Color.White, style = Stroke(2.dp.toPx()))
            if (!perspective) {
                // Dotted circle: the part of the square that stays when the picture is shown round
                val centre = Offset((pts[0].x + pts[2].x) / 2f, (pts[0].y + pts[2].y) / 2f)
                drawCircle(
                    Color.White, radius = side * s / 2f, center = centre,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 9.dp.toPx()))),
                )
            }
            pts.forEach {
                drawCircle(Color(0xFFFFB020), 11.dp.toPx(), it)
                drawCircle(Color.White, 11.dp.toPx(), it, style = Stroke(2.dp.toPx()))
            }
        }
        Row(Modifier.fillMaxWidth().wheelArea(sideways = true).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EditorButton(t("Crop", "ক্রপ"), !perspective) { perspective = false }
            EditorButton(t("Perspective", "পার্সপেক্টিভ"), perspective) {
                // Start the four corners where the square is
                val c = squareCorners()
                for (i in 0..3) quad[i] = Offset(c[i].x.coerceIn(0f, bmp.width.toFloat()), c[i].y.coerceIn(0f, bmp.height.toFloat()))
                perspective = true
            }
            EditorButton("↺ 90°", false) { transform(Matrix().apply { postRotate(-90f) }) }
            EditorButton("↻ 90°", false) { transform(Matrix().apply { postRotate(90f) }) }
            EditorButton(t("Flip ↔", "উল্টান ↔"), false) { transform(Matrix().apply { postScale(-1f, 1f) }) }
            EditorButton(t("Flip ↕", "উল্টান ↕"), false) { transform(Matrix().apply { postScale(1f, -1f) }) }
        }
        BasicText(
            if (perspective) t("Drag the four corners onto the corners of what you want straightened.", "যা সোজা করতে চান তার চার কোণায় চারটি বিন্দু টেনে বসান।")
            else t("Drag a corner to resize, drag inside to move. The square is what is saved; the dotted circle shows how it looks when shown round.", "কোণা টেনে মাপ বদলান, ভেতরে টেনে সরান। চারকোণা অংশটাই সেভ হবে; ডট ডট গোল দাগ দেখায় গোল করে দেখালে কেমন হবে।"),
            style = label(12, Color(0xFF8E8E8A)),
        )
    }
}

/** Empty margin around the picture in the editor (dp), so the corners on the edge of the picture are easy to reach. */
private const val EDITOR_MARGIN_DP = 28

@Composable
private fun EditorButton(text: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(12.dp)).background(if (active) Color(0xFFFFB020) else Color(0xFF242424)).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) { BasicText(text, maxLines = 1, style = label(14, if (active) Color(0xFF0A0A0A) else Color.White, FontWeight.SemiBold)) }
}

/** Straightens the four-cornered area [q] (top-left, top-right, bottom-right, bottom-left) into a rectangle. */
internal fun warp(src: Bitmap, q: List<Offset>): Bitmap {
    fun d(a: Offset, b: Offset) = hypot(a.x - b.x, a.y - b.y)
    val rawW = (d(q[0], q[1]) + d(q[3], q[2])) / 2f
    val rawH = (d(q[0], q[3]) + d(q[1], q[2])) / 2f
    // Both sides shrink by the same factor when the area is very large, so the shape is not squeezed
    val k = min(1f, 4096f / max(rawW, rawH).coerceAtLeast(1f))
    val w = (rawW * k).roundToInt().coerceAtLeast(32)
    val h = (rawH * k).roundToInt().coerceAtLeast(32)
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val m = Matrix()
    val from = floatArrayOf(q[0].x, q[0].y, q[1].x, q[1].y, q[2].x, q[2].y, q[3].x, q[3].y)
    val to = floatArrayOf(0f, 0f, w.toFloat(), 0f, w.toFloat(), h.toFloat(), 0f, h.toFloat())
    m.setPolyToPoly(from, 0, to, 0, 4)
    android.graphics.Canvas(out).drawBitmap(src, m, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
    return out
}
