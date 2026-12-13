package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.EqRow
import com.lantechbd.onemate.engine.ToolFmt

/** Ids of the Electrical Advanced pages that also get a drawn picture above their answer chain. */
internal val ADV_DRAWN = setOf("gen:adv_deltaToStar", "gen:adv_starToDelta", "gen:adv_thevenin", "gen:adv_rlc", "gen:adv_unbalance", "gen:adv_transformerEfficiency", "gen:adv_motorSpeed")

private fun num(d: Double): String = if (d.isNaN() || d.isInfinite()) "-" else ToolFmt.text(ToolFmt.fromDouble(d, 4))

/** Draws one centred label. */
private fun DrawScope.lab(tm: TextMeasurer, text: String, x: Float, y: Float, color: Color, bold: Boolean = false) {
    val r = tm.measure(text, TextStyle(color = color, fontSize = 12.sp, fontFamily = InterFamily, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium))
    drawText(r, color, Offset(x - r.size.width / 2f, y - r.size.height / 2f))
}

/** A resistor as a small rounded box on a wire. */
private fun DrawScope.resBox(c: Offset, horizontal: Boolean, color: Color, sw: Float) {
    val bw = if (horizontal) 44f else 16f
    val bh = if (horizontal) 16f else 44f
    drawRoundRect(color, Offset(c.x - bw / 2f, c.y - bh / 2f), Size(bw, bh), CornerRadius(4f), style = Stroke(sw))
}

/**
 * Exact drawings built only from the numbers of the page and the rows the engine returned:
 * star and delta, the Thevenin equivalent, the RLC impedance triangle and the three-phase bars.
 */
@Composable
internal fun AdvDrawing(id: String, v: List<Double>, rows: List<EqRow>) {
    val tm = rememberTextMeasurer()
    val amber = GColors.Amber
    val ink = GColors.TextPrimary
    val wire = GColors.TextSecondary
    fun row(k: String): String = rows.firstOrNull { it.label == k }?.text ?: "-"
    fun rowNum(k: String): Double = rows.firstOrNull { it.label == k }?.numeric?.toDoubleOrNull() ?: Double.NaN
    Canvas(Modifier.fillMaxWidth().height(200.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.5.dp.toPx()
        when (id) {
            "gen:adv_deltaToStar", "gen:adv_starToDelta" -> {
                val toStar = id == "gen:adv_deltaToStar"
                // Delta on the left: a top, b bottom-left, c bottom-right; side Rab = a-b, Rbc = b-c, Rca = c-a
                val a = Offset(w * 0.20f, h * 0.14f); val b = Offset(w * 0.06f, h * 0.76f); val c = Offset(w * 0.34f, h * 0.76f)
                listOf(a to b, b to c, c to a).forEach { (p, q) -> drawLine(amber, p, q, sw, StrokeCap.Round) }
                listOf(a, b, c).forEach { drawCircle(ink, 4.5f, it) }
                lab(tm, "a", a.x, a.y - 14f, wire); lab(tm, "b", b.x - 12f, b.y + 4f, wire); lab(tm, "c", c.x + 12f, c.y + 4f, wire)
                val dv = if (toStar) listOf(num(v.getOrElse(0) { Double.NaN }), num(v.getOrElse(1) { Double.NaN }), num(v.getOrElse(2) { Double.NaN })) else listOf(row("Rab (Ω)"), row("Rbc (Ω)"), row("Rca (Ω)"))
                lab(tm, "Rab " + dv[0], (a.x + b.x) / 2f - 26f, (a.y + b.y) / 2f, ink, true)
                lab(tm, "Rbc " + dv[1], (b.x + c.x) / 2f, b.y + 24f, ink, true)
                lab(tm, "Rca " + dv[2], (c.x + a.x) / 2f + 30f, (c.y + a.y) / 2f, ink, true)
                // Star on the right
                val o = Offset(w * 0.80f, h * 0.50f)
                val sa = Offset(w * 0.80f, h * 0.14f); val sb = Offset(w * 0.67f, h * 0.76f); val sc = Offset(w * 0.93f, h * 0.76f)
                listOf(sa, sb, sc).forEach { drawLine(amber, o, it, sw, StrokeCap.Round); drawCircle(ink, 4.5f, it) }
                drawCircle(ink, 4.5f, o)
                lab(tm, "a", sa.x + 12f, sa.y - 4f, wire); lab(tm, "b", sb.x - 12f, sb.y + 4f, wire); lab(tm, "c", sc.x + 12f, sc.y + 4f, wire)
                val sv = if (toStar) listOf(row("Ra (Ω)"), row("Rb (Ω)"), row("Rc (Ω)")) else listOf(num(v.getOrElse(0) { Double.NaN }), num(v.getOrElse(1) { Double.NaN }), num(v.getOrElse(2) { Double.NaN }))
                lab(tm, "Ra " + sv[0], o.x + 40f, (o.y + sa.y) / 2f, ink, true)
                lab(tm, "Rb " + sv[1], (o.x + sb.x) / 2f - 28f, (o.y + sb.y) / 2f + 10f, ink, true)
                lab(tm, "Rc " + sv[2], (o.x + sc.x) / 2f + 28f, (o.y + sc.y) / 2f + 10f, ink, true)
                // Arrow between the two shapes, pointing to the result
                val ax0 = w * 0.44f; val ax1 = w * 0.56f; val ay = h * 0.50f
                val from = if (toStar) ax0 else ax1
                val to = if (toStar) ax1 else ax0
                drawLine(wire, Offset(from, ay), Offset(to, ay), sw, StrokeCap.Round)
                val dir = if (to > from) -1f else 1f
                drawLine(wire, Offset(to, ay), Offset(to + dir * 9f, ay - 7f), sw, StrokeCap.Round)
                drawLine(wire, Offset(to, ay), Offset(to + dir * 9f, ay + 7f), sw, StrokeCap.Round)
            }
            "gen:adv_thevenin" -> {
                val top = h * 0.30f; val bot = h * 0.78f; val mid = (top + bot) / 2f
                // Left: source Vs, R1 in series, R2 across the output
                val xs = w * 0.07f; val xr2 = w * 0.40f
                drawLine(wire, Offset(xs, top), Offset(w * 0.12f, top), sw, StrokeCap.Round)
                resBox(Offset(w * 0.24f, top), true, amber, sw)
                drawLine(wire, Offset(w * 0.12f, top), Offset(w * 0.24f - 22f, top), sw, StrokeCap.Round)
                drawLine(wire, Offset(w * 0.24f + 22f, top), Offset(xr2, top), sw, StrokeCap.Round)
                drawLine(wire, Offset(xr2, top), Offset(xr2, mid - 22f), sw, StrokeCap.Round)
                resBox(Offset(xr2, mid), false, amber, sw)
                drawLine(wire, Offset(xr2, mid + 22f), Offset(xr2, bot), sw, StrokeCap.Round)
                drawLine(wire, Offset(xs, bot), Offset(xr2, bot), sw, StrokeCap.Round)
                drawLine(wire, Offset(xs, top), Offset(xs, mid - 14f), sw, StrokeCap.Round)
                drawLine(wire, Offset(xs, mid + 14f), Offset(xs, bot), sw, StrokeCap.Round)
                drawCircle(ink, 14f, Offset(xs, mid), style = Stroke(sw))
                lab(tm, "Vs", xs, mid, ink, true)
                lab(tm, num(v.getOrElse(0) { Double.NaN }) + " V", xs + 8f, bot + 22f, ink, true)
                lab(tm, "R1 " + num(v.getOrElse(1) { Double.NaN }), w * 0.24f, top - 20f, ink, true)
                lab(tm, "R2 " + num(v.getOrElse(2) { Double.NaN }), xr2 + 52f, mid, ink, true)
                // Arrow
                drawLine(wire, Offset(w * 0.52f, mid), Offset(w * 0.58f, mid), sw, StrokeCap.Round)
                drawLine(wire, Offset(w * 0.58f, mid), Offset(w * 0.58f - 9f, mid - 7f), sw, StrokeCap.Round)
                drawLine(wire, Offset(w * 0.58f, mid), Offset(w * 0.58f - 9f, mid + 7f), sw, StrokeCap.Round)
                // Right: Vth in series with Rth
                val xv = w * 0.66f; val xt = w * 0.95f
                drawLine(wire, Offset(xv, top), Offset(w * 0.74f, top), sw, StrokeCap.Round)
                resBox(Offset(w * 0.82f, top), true, amber, sw)
                drawLine(wire, Offset(w * 0.82f + 22f, top), Offset(xt, top), sw, StrokeCap.Round)
                drawLine(wire, Offset(w * 0.74f, top), Offset(w * 0.82f - 22f, top), sw, StrokeCap.Round)
                drawLine(wire, Offset(xv, top), Offset(xv, mid - 14f), sw, StrokeCap.Round)
                drawLine(wire, Offset(xv, mid + 14f), Offset(xv, bot), sw, StrokeCap.Round)
                drawLine(wire, Offset(xv, bot), Offset(xt, bot), sw, StrokeCap.Round)
                drawCircle(ink, 14f, Offset(xv, mid), style = Stroke(sw))
                lab(tm, "Vth", xv, mid, ink, true)
                drawCircle(ink, 4.5f, Offset(xt, top)); drawCircle(ink, 4.5f, Offset(xt, bot))
                lab(tm, row("Vth (V)") + " V", xv + 8f, bot + 22f, amber, true)
                lab(tm, "Rth " + row("Rth = Rn (Ω)"), w * 0.82f, top - 20f, amber, true)
            }
            "gen:adv_rlc" -> {
                // Impedance triangle: R along, X = XL - XC up (or down), Z the long side
                val r = v.getOrElse(2) { Double.NaN }
                val xl = rowNum("XL (Ω)"); val xc = rowNum("XC (Ω)")
                if (r > 0.0 && !xl.isNaN() && !xc.isNaN()) {
                    val x = xl - xc
                    val ox = w * 0.14f; val oy = h * 0.5f
                    val sc = if (x == 0.0) (w * 0.62f / r).toFloat() else minOf((w * 0.62f / r), (h * 0.34f / Math.abs(x))).toFloat()
                    val px = ox + (r * sc).toFloat(); val py = oy - (x * sc).toFloat()
                    drawLine(amber, Offset(ox, oy), Offset(px, oy), sw, StrokeCap.Round)
                    drawLine(amber, Offset(px, oy), Offset(px, py), sw, StrokeCap.Round)
                    drawLine(ink, Offset(ox, oy), Offset(px, py), sw, StrokeCap.Round)
                    val above = x >= 0.0
                    lab(tm, "R " + num(r), (ox + px) / 2f, oy + (if (above) 16f else -16f), amber, true)
                    if (x != 0.0) lab(tm, "XL − XC", px + 8f, (oy + py) / 2f, amber, true).also { }
                    lab(tm, "Z " + row("Z (Ω)"), (ox + px) / 2f, (oy + py) / 2f + (if (above) -18f else 18f), ink, true)
                    lab(tm, "φ " + row("phase (°)") + "°", ox + 44f, oy + (if (above) -12f else 12f), wire, true)
                    lab(tm, "XL " + row("XL (Ω)") + "   XC " + row("XC (Ω)"), w * 0.5f, h * 0.93f, wire, false)
                }
            }
            "gen:adv_transformerEfficiency" -> {
                // Efficiency against load at the typed power factor: eta = S x pf / (S x pf + core + x^2 copper)
                val kva = v.getOrElse(0) { Double.NaN }; val cur = v.getOrElse(1) { Double.NaN } / 100.0; val pf = v.getOrElse(2) { Double.NaN }
                val pc = v.getOrElse(3) { Double.NaN }; val pcu = v.getOrElse(4) { Double.NaN }
                if (kva > 0.0 && cur > 0.0 && pf > 0.0 && pf <= 1.0 && pc >= 0.0 && pcu > 0.0) {
                    fun eta(x: Double): Double { val o = kva * 1000.0 * x * pf; return o / (o + pc + x * x * pcu) * 100.0 }
                    val xMax = maxOf(1.5, cur * 1.1)
                    val pts = (1..80).map { i -> val x = xMax * i / 80.0; x to eta(x) }
                    val lo = Math.floor(pts.minOf { it.second } - 1.0).coerceAtLeast(0.0)
                    val hi = Math.min(100.0, Math.ceil(pts.maxOf { it.second } + 0.5))
                    val l = w * 0.10f; val r = w * 0.95f; val t = h * 0.12f; val b = h * 0.80f
                    fun px(x: Double): Float = l + (x / xMax).toFloat() * (r - l)
                    fun py(e: Double): Float = b - ((e - lo) / (hi - lo)).toFloat() * (b - t)
                    drawLine(wire, Offset(l, b), Offset(r, b), 1.5.dp.toPx())
                    drawLine(wire, Offset(l, t), Offset(l, b), 1.5.dp.toPx())
                    val path = Path()
                    pts.forEachIndexed { i, p -> if (i == 0) path.moveTo(px(p.first), py(p.second)) else path.lineTo(px(p.first), py(p.second)) }
                    drawPath(path, amber, style = Stroke(sw, cap = StrokeCap.Round))
                    lab(tm, "100 %", px(1.0), b + 14f, wire); lab(tm, num(hi) + " %", l - 4f, t - 4f, wire); lab(tm, num(lo) + " %", l - 4f, b, wire)
                    drawLine(wire, Offset(px(1.0), b), Offset(px(1.0), b - 8f), 1.5.dp.toPx())
                    val best = Math.sqrt(pc / pcu)
                    if (best > 0.0 && best <= xMax) { drawCircle(ink, 5f, Offset(px(best), py(eta(best)))); lab(tm, "best", px(best), py(eta(best)) - 14f, ink, true) }
                    drawCircle(amber, 7f, Offset(px(cur), py(eta(cur))))
                    lab(tm, num(eta(cur)) + " % @ " + num(cur * 100.0) + " %", px(cur), py(eta(cur)) + 18f, amber, true)
                }
            }
            "gen:adv_motorSpeed" -> {
                // Synchronous speed against the typed actual speed
                val sync = rowNum("synchronous speed (rpm)")
                val act = v.getOrElse(2) { Double.NaN }
                if (!sync.isNaN() && sync > 0.0) {
                    val l = w * 0.06f; val full = w * 0.88f
                    drawRoundRect(wire, Offset(l, h * 0.22f), Size(full, 26f), CornerRadius(8f))
                    lab(tm, "sync " + num(sync) + " rpm", l + full / 2f, h * 0.22f + 13f, Color.Black, true)
                    if (act > 0.0 && act <= sync * 1.0001) {
                        drawRoundRect(amber, Offset(l, h * 0.52f), Size((full * (act / sync)).toFloat(), 26f), CornerRadius(8f))
                        lab(tm, num(act) + " rpm", l + (full * (act / sync)).toFloat() / 2f, h * 0.52f + 13f, Color.Black, true)
                        lab(tm, "slip " + row("slip (%)") + " %", w * 0.5f, h * 0.84f, ink, true)
                    } else lab(tm, "type the real rpm to see the slip", w * 0.5f, h * 0.60f, wire)
                }
            }
            "gen:adv_unbalance" -> {
                val a = v.getOrElse(0) { Double.NaN }; val b = v.getOrElse(1) { Double.NaN }; val c = v.getOrElse(2) { Double.NaN }
                val vals = listOf(a, b, c)
                if (vals.all { !it.isNaN() && !it.isInfinite() } && vals.maxOf { it } > 0.0) {
                    val mx = vals.maxOf { it }
                    val avg = vals.sum() / 3.0
                    val base = h * 0.82f; val maxH = h * 0.58f
                    val bw = w * 0.16f
                    val xs = listOf(w * 0.18f, w * 0.42f, w * 0.66f)
                    vals.forEachIndexed { i, value ->
                        val bh = (value / mx * maxH).toFloat()
                        drawRoundRect(amber, Offset(xs[i], base - bh), Size(bw, bh), CornerRadius(6f))
                        lab(tm, num(value), xs[i] + bw / 2f, base - bh - 12f, ink, true)
                        lab(tm, listOf("A", "B", "C")[i], xs[i] + bw / 2f, base + 14f, wire, true)
                    }
                    val ay = base - (avg / mx * maxH).toFloat()
                    drawLine(ink, Offset(w * 0.08f, ay), Offset(w * 0.9f, ay), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                    lab(tm, "avg " + row("average"), w * 0.87f, ay - 12f, ink, true)
                }
            }
        }
    }
}
