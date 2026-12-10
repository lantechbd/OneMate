package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.StatModel

/** The numbers a box plot needs: smallest, Q1, median, Q3 and largest of a list with counts. */
internal fun boxNumbers(values: List<Double>, counts: List<Double>): DoubleArray? {
    val order = values.indices.sortedBy { values[it] }
    val expanded = ArrayList<Double>()
    for (i in order) repeat(Math.min(counts[i].toInt().coerceAtLeast(1), 2000)) { expanded.add(values[i]) }
    if (expanded.isEmpty()) return null
    fun median(lo: Int, hi: Int): Double { val len = hi - lo + 1; return if (len % 2 == 1) expanded[lo + len / 2] else (expanded[lo + len / 2 - 1] + expanded[lo + len / 2]) / 2.0 }
    val n = expanded.size
    val half = n / 2
    val q1 = if (half >= 1) median(0, half - 1) else expanded.first()
    val q3 = if (half >= 1) median(n - half, n - 1) else expanded.last()
    return doubleArrayOf(expanded.first(), q1, median(0, n - 1), q3, expanded.last())
}

/** Counts of a list in [bins] equal classes between its smallest and largest value. */
internal fun histogramCounts(values: List<Double>, counts: List<Double>, bins: Int): Pair<DoubleArray, Pair<Double, Double>> {
    val lo = values.min(); val hi = values.max()
    val width = if (hi > lo) (hi - lo) / bins else 1.0
    val out = DoubleArray(bins)
    for (i in values.indices) {
        val k = if (hi > lo) Math.min(bins - 1, ((values[i] - lo) / width).toInt()) else 0
        out[k] += counts[i]
    }
    return out to (lo to (if (hi > lo) hi else lo + 1.0))
}

/** Plot tab of the Statistics tool: histogram with a box plot for one variable, points with the fitted curve for pairs. */
@Composable
internal fun StatPlot(oneVar: Boolean, xs: List<Double>, ys: List<Double>, model: StatModel?, modifier: Modifier) {
    val ink = if (UiSettings.shownDark) Color(0xFFEDEDED) else Color(0xFF222222)
    val amber = GColors.Amber
    val faint = GColors.TextSecondary.copy(alpha = 0.35f)
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(GColors.Surface), contentAlignment = Alignment.Center) {
        if (xs.size < 2) {
            BasicText(t("Enter at least two values first", "আগে কমপক্ষে দুটো মান দিন"), style = TextStyle(color = GColors.TextSecondary, fontSize = 15.sp, fontFamily = InterFamily))
            return@Box
        }
        Canvas(Modifier.fillMaxSize().padding(14.dp)) {
            val w = size.width; val h = size.height
            if (oneVar) {
                val total = ys.sum()
                val bins = (Math.ceil(Math.log(Math.max(total, 2.0)) / Math.log(2.0)) + 1).toInt().coerceIn(3, 12)
                val (hist, range) = histogramCounts(xs, ys, bins)
                val histH = h * 0.68f
                val top = hist.max().coerceAtLeast(1.0)
                val barW = w / bins
                for (k in 0 until bins) {
                    val bh = (hist[k] / top * (histH - 8f)).toFloat()
                    drawRect(amber, Offset(k * barW + 2f, histH - bh), Size(barW - 4f, bh))
                }
                drawLine(faint, Offset(0f, histH), Offset(w, histH), 2f)
                // Box plot under the bars, on the same x scale
                val box = boxNumbers(xs, ys)
                if (box != null) {
                    fun px(v: Double): Float = ((v - range.first) / (range.second - range.first) * w).toFloat().coerceIn(0f, w)
                    val mid = histH + (h - histH) / 2f
                    val half = (h - histH) * 0.28f
                    drawLine(ink, Offset(px(box[0]), mid), Offset(px(box[1]), mid), 3f)
                    drawLine(ink, Offset(px(box[3]), mid), Offset(px(box[4]), mid), 3f)
                    drawLine(ink, Offset(px(box[0]), mid - half / 2), Offset(px(box[0]), mid + half / 2), 3f)
                    drawLine(ink, Offset(px(box[4]), mid - half / 2), Offset(px(box[4]), mid + half / 2), 3f)
                    drawRect(amber.copy(alpha = 0.35f), Offset(px(box[1]), mid - half), Size(Math.max(2f, px(box[3]) - px(box[1])), half * 2))
                    drawLine(ink, Offset(px(box[1]), mid - half), Offset(px(box[1]), mid + half), 3f)
                    drawLine(ink, Offset(px(box[3]), mid - half), Offset(px(box[3]), mid + half), 3f)
                    drawLine(ink, Offset(px(box[2]), mid - half), Offset(px(box[2]), mid + half), 5f)
                }
            } else {
                var x0 = xs.min(); var x1 = xs.max()
                var y0 = ys.min(); var y1 = ys.max()
                if (x1 == x0) { x0 -= 1; x1 += 1 }
                // Include the curve's own range so it does not run out of the picture
                val curve = ArrayList<Pair<Double, Double>>()
                if (model != null) for (i in 0..120) { val x = x0 + (x1 - x0) * i / 120.0; model.predictY(x)?.let { curve.add(x to it) } }
                curve.forEach { y0 = Math.min(y0, it.second); y1 = Math.max(y1, it.second) }
                if (y1 == y0) { y0 -= 1; y1 += 1 }
                val padY = (y1 - y0) * 0.08; y0 -= padY; y1 += padY
                fun px(x: Double) = ((x - x0) / (x1 - x0) * w).toFloat()
                fun py(y: Double) = (h - (y - y0) / (y1 - y0) * h).toFloat()
                if (y0 < 0 && y1 > 0) drawLine(faint, Offset(0f, py(0.0)), Offset(w, py(0.0)), 2f)
                if (x0 < 0 && x1 > 0) drawLine(faint, Offset(px(0.0), 0f), Offset(px(0.0), h), 2f)
                for (i in 1 until curve.size) drawLine(amber, Offset(px(curve[i - 1].first), py(curve[i - 1].second)), Offset(px(curve[i].first), py(curve[i].second)), 5f)
                for (i in xs.indices) drawCircle(ink, 7f, Offset(px(xs[i]), py(ys[i])))
            }
        }
    }
}
