package com.lantechbd.onemate.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * The look of a pin (see ArPrefs.PIN_STYLES): 0 ring with a centre dot, 1 plain dot, 2 map pin whose tip is the exact
 * spot, 3 crosshair with an open centre. In every look the exact spot is the point [at], and a dark halo keeps it
 * readable on bright pictures. [r] is the pin radius in pixels.
 */
internal fun DrawScope.drawPinMark(style: Int, at: Offset, r: Float, color: Color) {
    val halo = Color(0x99000000)
    val line = maxOf(1.6f * density, r * 0.22f)
    when (style) {
        1 -> {
            drawCircle(Color(0x59000000), r + 3f * density, at)
            drawCircle(color, r, at)
        }
        2 -> {
            val hr = r * 0.9f
            val centre = Offset(at.x, at.y - r * 2.4f)
            val path = Path().apply {
                moveTo(at.x, at.y)
                // The straight sides run from the tip to the round head; the head is an arc over the top
                val a = Math.toRadians(158.0)
                lineTo(centre.x + hr * Math.cos(a).toFloat(), centre.y + hr * Math.sin(a).toFloat())
                arcTo(Rect(centre.x - hr, centre.y - hr, centre.x + hr, centre.y + hr), 158f, 224f, false)
                lineTo(at.x, at.y)
                close()
            }
            drawPath(path, halo, style = Stroke(width = line + 3f * density))
            drawPath(path, color)
            drawCircle(Color(0xFF202020), hr * 0.38f, centre)
        }
        3 -> {
            val gap = r * 0.45f
            val arm = r * 1.7f
            val arms = listOf(
                Offset(at.x - arm, at.y) to Offset(at.x - gap, at.y), Offset(at.x + gap, at.y) to Offset(at.x + arm, at.y),
                Offset(at.x, at.y - arm) to Offset(at.x, at.y - gap), Offset(at.x, at.y + gap) to Offset(at.x, at.y + arm),
            )
            arms.forEach { (a, b) -> drawLine(halo, a, b, strokeWidth = line + 3f * density, cap = StrokeCap.Round) }
            arms.forEach { (a, b) -> drawLine(color, a, b, strokeWidth = line, cap = StrokeCap.Round) }
            drawCircle(halo, 2.6f * density, at)
            drawCircle(color, 1.6f * density, at)
        }
        else -> {
            drawCircle(halo, r, at, style = Stroke(width = line + 3f * density))
            drawCircle(color, r, at, style = Stroke(width = line))
            drawCircle(halo, 2.8f * density, at)
            drawCircle(color, 1.8f * density, at)
        }
    }
}

/** The same looks on a plain Android canvas, for the saved picture. [unit] is one device-independent pixel in picture pixels. */
internal fun drawPinMarkNative(c: android.graphics.Canvas, style: Int, x: Float, y: Float, r: Float, color: Int, unit: Float) {
    val line = maxOf(1.6f * unit, r * 0.22f)
    val halo = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { this.color = 0x99000000.toInt() }
    val ink = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    fun strokeOf(p: android.graphics.Paint, w: Float) { p.style = android.graphics.Paint.Style.STROKE; p.strokeWidth = w; p.strokeCap = android.graphics.Paint.Cap.ROUND }
    when (style) {
        1 -> {
            halo.color = 0x59000000
            c.drawCircle(x, y, r + 3f * unit, halo)
            c.drawCircle(x, y, r, ink)
        }
        2 -> {
            val hr = r * 0.9f
            val cy = y - r * 2.4f
            val path = android.graphics.Path()
            path.moveTo(x, y)
            path.lineTo(x + hr * Math.cos(Math.toRadians(158.0)).toFloat(), cy + hr * Math.sin(Math.toRadians(158.0)).toFloat())
            path.arcTo(android.graphics.RectF(x - hr, cy - hr, x + hr, cy + hr), 158f, 224f, false)
            path.lineTo(x, y)
            path.close()
            strokeOf(halo, line + 3f * unit); c.drawPath(path, halo)
            ink.style = android.graphics.Paint.Style.FILL
            c.drawPath(path, ink)
            val hole = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xFF202020.toInt() }
            c.drawCircle(x, cy, hr * 0.38f, hole)
        }
        3 -> {
            val gap = r * 0.45f
            val arm = r * 1.7f
            val segs = listOf(floatArrayOf(x - arm, y, x - gap, y), floatArrayOf(x + gap, y, x + arm, y), floatArrayOf(x, y - arm, x, y - gap), floatArrayOf(x, y + gap, x, y + arm))
            strokeOf(halo, line + 3f * unit); strokeOf(ink, line)
            segs.forEach { c.drawLine(it[0], it[1], it[2], it[3], halo) }
            segs.forEach { c.drawLine(it[0], it[1], it[2], it[3], ink) }
            val d1 = android.graphics.Paint(halo).apply { this.style = android.graphics.Paint.Style.FILL }
            val d2 = android.graphics.Paint(ink).apply { this.style = android.graphics.Paint.Style.FILL }
            c.drawCircle(x, y, 2.6f * unit, d1); c.drawCircle(x, y, 1.6f * unit, d2)
        }
        else -> {
            strokeOf(halo, line + 3f * unit); strokeOf(ink, line)
            c.drawCircle(x, y, r, halo); c.drawCircle(x, y, r, ink)
            val d1 = android.graphics.Paint(halo).apply { this.style = android.graphics.Paint.Style.FILL }
            val d2 = android.graphics.Paint(ink).apply { this.style = android.graphics.Paint.Style.FILL }
            c.drawCircle(x, y, 2.8f * unit, d1); c.drawCircle(x, y, 1.8f * unit, d2)
        }
    }
}
