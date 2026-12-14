package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val GRID = 26

/** A wire-frame picture of z = f(x, y): drag with one finger to turn it, pinch to move closer or away. */
@Composable
internal fun Graph3D(f: (Double, Double) -> Double, key: String, xMin: Double, xMax: Double, yMin: Double, yMax: Double, modifier: Modifier = Modifier) {
    var heights by remember { mutableStateOf<Array<DoubleArray>?>(null) }
    var yaw by remember { mutableStateOf(-0.7f) }
    var pitch by remember { mutableStateOf(0.55f) }
    var zoom by remember { mutableStateOf(1f) }

    LaunchedEffect(key + "|" + xMin + "|" + xMax + "|" + yMin + "|" + yMax) {
        heights = withContext(Dispatchers.Default) {
            Array(GRID + 1) { i ->
                DoubleArray(GRID + 1) { j ->
                    try { f(xMin + (xMax - xMin) * i / GRID, yMin + (yMax - yMin) * j / GRID) } catch (e: Exception) { Double.NaN }
                }
            }
        }
    }

    Box(modifier) {
        Canvas(
            Modifier.fillMaxSize()
                // Mouse wheel: zoom the surface
                .wheelArea(onWheel = { dp, _ -> zoom = (zoom * com.lantechbd.onemate.engine.MouseWheel.zoom(dp)).coerceIn(0.4f, 3f) })
                .mouseGrab()
                .ownsPinch()
                .pointerInput(Unit) {
                detectTransformGestures { _, pan, z, _ ->
                    yaw += pan.x / 140f
                    pitch = (pitch + pan.y / 140f).coerceIn(-1.5f, 1.5f)
                    zoom = (zoom * z).coerceIn(0.4f, 3f)
                }
            },
        ) {
            val h = heights ?: return@Canvas
            var lo = Double.POSITIVE_INFINITY
            var hi = Double.NEGATIVE_INFINITY
            for (row in h) for (v in row) if (!v.isNaN() && Math.abs(v) < 1e9) { lo = Math.min(lo, v); hi = Math.max(hi, v) }
            if (lo > hi) return@Canvas
            val mid = (lo + hi) / 2
            val half = Math.max((hi - lo) / 2, 1e-9)
            val cy = Math.cos(yaw.toDouble()); val sy = Math.sin(yaw.toDouble())
            val cp = Math.cos(pitch.toDouble()); val sp = Math.sin(pitch.toDouble())
            val scale = Math.min(size.width, size.height) * 0.38f * zoom
            // Screen position of the grid point (i, j); the height is stretched to the same size as the plan
            fun point(i: Int, j: Int): Offset? {
                val v = h[i][j]
                if (v.isNaN() || Math.abs(v) > 1e9) return null
                val u = 2.0 * i / GRID - 1.0
                val w = 2.0 * j / GRID - 1.0
                val z = (v - mid) / half
                val x1 = u * cy - w * sy
                val y1 = u * sy + w * cy
                val sxp = x1
                val syp = z * cp * 0.9 - y1 * sp
                return Offset((size.width / 2 + sxp * scale).toFloat(), (size.height / 2 - syp * scale).toFloat())
            }
            fun colorAt(i: Int, j: Int): Color {
                val k = ((h[i][j] - lo) / Math.max(hi - lo, 1e-12)).toFloat().coerceIn(0f, 1f)
                return Color(0.23f + 0.77f * k, 0.63f + 0.06f * k, 1f - 0.87f * k)
            }
            for (i in 0..GRID) for (j in 0..GRID) {
                val a = point(i, j) ?: continue
                if (i < GRID) point(i + 1, j)?.let { drawLine(colorAt(i, j), a, it, 2f) }
                if (j < GRID) point(i, j + 1)?.let { drawLine(colorAt(i, j), a, it, 2f) }
            }
        }
        BasicText(
            t("Drag to turn, pinch to zoom.  z from ", "টেনে ঘোরান, দুই আঙুলে জুম।  z: ") + (heights?.let { hs -> val v = hs.flatMap { it.toList() }.filter { !it.isNaN() }; if (v.isEmpty()) "" else ToolFmt3.range(v.minOrNull()!!, v.maxOrNull()!!) } ?: ""),
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily),
        )
    }
}

/** Short text of a range of numbers. */
internal object ToolFmt3 {
    fun range(lo: Double, hi: Double): String =
        com.lantechbd.onemate.engine.ToolFmt.text(com.lantechbd.onemate.engine.ToolFmt.fromDouble(lo, 4)) + " … " + com.lantechbd.onemate.engine.ToolFmt.text(com.lantechbd.onemate.engine.ToolFmt.fromDouble(hi, 4))
}
