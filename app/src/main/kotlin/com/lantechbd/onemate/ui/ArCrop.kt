package com.lantechbd.onemate.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * A full-screen crop frame over [bitmap]. The four edges and the corners can be dragged, a drag inside the frame moves it.
 * [start] is the first frame (left, top, right, bottom in picture pixels); "Auto" puts [auto] there and "Reset" the whole picture.
 * [onSave] gets the frame in picture pixels.
 */
@Composable
internal fun ArCropDialog(bitmap: Bitmap, start: DoubleArray, auto: DoubleArray, onSave: (DoubleArray) -> Unit, onCancel: () -> Unit) {
    val bw = bitmap.width.toFloat()
    val bh = bitmap.height.toFloat()
    var cl by remember { mutableStateOf(start[0].toFloat().coerceIn(0f, bw)) }
    var ct by remember { mutableStateOf(start[1].toFloat().coerceIn(0f, bh)) }
    var cr by remember { mutableStateOf(start[2].toFloat().coerceIn(0f, bw)) }
    var cb by remember { mutableStateOf(start[3].toFloat().coerceIn(0f, bh)) }
    var box by remember { mutableStateOf(IntSize.Zero) }
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF0E0E10)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BasicText(t("Crop the picture", "ছবি ক্রপ করুন"), style = label(16, Color.White, FontWeight.SemiBold))
            BasicText(
                t("Drag the edges to cut the empty parts. Auto fits the frame around the pins.", "ফালতু অংশ কাটতে কিনারা টানুন। Auto পিনগুলো ঘিরে ফ্রেম বসায়।"),
                style = label(13, Color(0xFFBDBDBD)),
            )
            Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black).onSizeChanged { box = it }) {
                val fit = if (box.width > 0 && box.height > 0) min(box.width / bw, box.height / bh) else 1f
                val dx = (box.width - bw * fit) / 2f
                val dy = (box.height - bh * fit) / 2f
                Image(bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                Canvas(
                    Modifier.fillMaxSize().pointerInput(fit, dx, dy) {
                        var mode = 0
                        val grab = 36.dp.toPx() / fit
                        detectDragGestures(
                            onDragStart = { o ->
                                val px = (o.x - dx) / fit
                                val py = (o.y - dy) / fit
                                var m = 0
                                val inY = py > ct - grab && py < cb + grab
                                val inX = px > cl - grab && px < cr + grab
                                if (inY && abs(px - cl) < grab) m = m or 1
                                if (inY && abs(px - cr) < grab) m = m or 2
                                if (inX && abs(py - ct) < grab) m = m or 4
                                if (inX && abs(py - cb) < grab) m = m or 8
                                if (m == 0 && px > cl && px < cr && py > ct && py < cb) m = 16
                                mode = m
                            },
                            onDrag = { change, d ->
                                val gx = d.x / fit
                                val gy = d.y / fit
                                val minSide = 40f
                                if (mode == 16) {
                                    val w = cr - cl
                                    val h = cb - ct
                                    val nl = (cl + gx).coerceIn(0f, bw - w)
                                    val nt = (ct + gy).coerceIn(0f, bh - h)
                                    cl = nl; cr = nl + w; ct = nt; cb = nt + h
                                } else if (mode != 0) {
                                    if (mode and 1 != 0) cl = (cl + gx).coerceIn(0f, cr - minSide)
                                    if (mode and 2 != 0) cr = (cr + gx).coerceIn(cl + minSide, bw)
                                    if (mode and 4 != 0) ct = (ct + gy).coerceIn(0f, cb - minSide)
                                    if (mode and 8 != 0) cb = (cb + gy).coerceIn(ct + minSide, bh)
                                }
                                change.consume()
                            },
                            onDragEnd = { mode = 0 },
                            onDragCancel = { mode = 0 },
                        )
                    },
                ) {
                    val sl = cl * fit + dx
                    val st = ct * fit + dy
                    val sr = cr * fit + dx
                    val sb = cb * fit + dy
                    val dim = Color(0xAA000000)
                    drawRect(dim, Offset(dx, dy), Size(bw * fit, st - dy))
                    drawRect(dim, Offset(dx, sb), Size(bw * fit, dy + bh * fit - sb))
                    drawRect(dim, Offset(dx, st), Size(sl - dx, sb - st))
                    drawRect(dim, Offset(sr, st), Size(dx + bw * fit - sr, sb - st))
                    drawRect(Color.White, Offset(sl, st), Size(sr - sl, sb - st), style = Stroke(width = 1.5f.dp.toPx()))
                    // Thick corner marks so the frame is easy to grab
                    val arm = 22.dp.toPx()
                    val amber = Color(0xFFFFB300)
                    val w = 4.dp.toPx()
                    fun corner(x: Float, y: Float, sx: Float, sy: Float) {
                        drawLine(amber, Offset(x, y), Offset(x + sx * arm, y), strokeWidth = w)
                        drawLine(amber, Offset(x, y), Offset(x, y + sy * arm), strokeWidth = w)
                    }
                    corner(sl, st, 1f, 1f); corner(sr, st, -1f, 1f); corner(sl, sb, 1f, -1f); corner(sr, sb, -1f, -1f)
                    val nc = drawContext.canvas.nativeCanvas
                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.WHITE; textSize = 13.dp.toPx(); isFakeBoldText = true
                        textAlign = android.graphics.Paint.Align.CENTER; setShadowLayer(3f, 0f, 1f, android.graphics.Color.BLACK)
                    }
                    nc.drawText(Math.round(cr - cl).toString() + " × " + Math.round(cb - ct), (sl + sr) / 2f, max(st + 22.dp.toPx(), dy + 22.dp.toPx()), paint)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                RefButton(t("Auto", "অটো"), { cl = auto[0].toFloat(); ct = auto[1].toFloat(); cr = auto[2].toFloat(); cb = auto[3].toFloat() }, modifier = Modifier.weight(1f), filled = false)
                RefButton(t("Reset", "রিসেট"), { cl = 0f; ct = 0f; cr = bw; cb = bh }, modifier = Modifier.weight(1f), filled = false)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                RefButton(t("Cancel", "বাতিল"), onCancel, modifier = Modifier.weight(1f), filled = false)
                RefButton(t("Save", "সেভ"), { onSave(doubleArrayOf(cl.toDouble(), ct.toDouble(), cr.toDouble(), cb.toDouble())) }, modifier = Modifier.weight(1f))
            }
        }
    }
}
