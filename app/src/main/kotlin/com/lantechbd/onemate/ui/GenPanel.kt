package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.ToolFmt

/**
 * v0.1.261: the standard-page pieces of the electronics tools that are not a single component (555 timer, op-amp,
 * LM317, Zener). Panel names are "gen:555", "gen:opamp", "gen:lm317" and "gen:zener". Step 2 of such a page is the
 * circuit of the tool with the typed numbers under it; the graph follows the Circuit Lab.
 */

private fun gtxt(d: Double): String = ToolFmt.text(ToolFmt.fromDouble(d, 4))
private fun List<Double>.pick(i: Int): Double = if (i < size) this[i] else Double.NaN
private fun good(d: Double): Boolean = !d.isNaN() && !d.isInfinite()

/** True for the panel names this file draws. */
internal fun isGenPanel(panel: String?): Boolean = panel != null && panel.startsWith("gen:")

// ---------- small drawing helpers (all vector, round caps) ----------

private fun DrawScope.zig(a: Offset, b: Offset, color: Color, sw: Float) {
    // A resistor zigzag between two points that share x (vertical) or y (horizontal)
    val vertical = Math.abs(a.x - b.x) < 1f
    val len = if (vertical) b.y - a.y else b.x - a.x
    val lead = Math.abs(len) * 0.2f * Math.signum(len)
    val p = Path()
    if (vertical) {
        p.moveTo(a.x, a.y)
        p.lineTo(a.x, a.y + lead)
        val span = len - 2f * lead
        for (i in 0 until 6) p.lineTo(a.x + (if (i % 2 == 0) -9f else 9f), a.y + lead + span * (i + 0.5f) / 6f)
        p.lineTo(b.x, b.y - lead)
        p.lineTo(b.x, b.y)
    } else {
        p.moveTo(a.x, a.y)
        p.lineTo(a.x + lead, a.y)
        val span = len - 2f * lead
        for (i in 0 until 6) p.lineTo(a.x + lead + span * (i + 0.5f) / 6f, a.y + (if (i % 2 == 0) -9f else 9f))
        p.lineTo(b.x - lead, b.y)
        p.lineTo(b.x, b.y)
    }
    drawPath(p, color, style = Stroke(sw, cap = StrokeCap.Round))
}

private fun DrawScope.capPlates(x: Float, y0: Float, y1: Float, color: Color, sw: Float) {
    val mid = (y0 + y1) / 2f
    drawLine(color, Offset(x, y0), Offset(x, mid - 7f), sw, StrokeCap.Round)
    drawLine(color, Offset(x, mid + 7f), Offset(x, y1), sw, StrokeCap.Round)
    drawLine(color, Offset(x - 16f, mid - 7f), Offset(x + 16f, mid - 7f), sw * 1.6f, StrokeCap.Round)
    drawLine(color, Offset(x - 16f, mid + 7f), Offset(x + 16f, mid + 7f), sw * 1.6f, StrokeCap.Round)
}

private fun DrawScope.ground(x: Float, y: Float, color: Color, sw: Float) {
    drawLine(color, Offset(x, y), Offset(x, y + 8f), sw, StrokeCap.Round)
    drawLine(color, Offset(x - 14f, y + 8f), Offset(x + 14f, y + 8f), sw, StrokeCap.Round)
    drawLine(color, Offset(x - 9f, y + 14f), Offset(x + 9f, y + 14f), sw, StrokeCap.Round)
    drawLine(color, Offset(x - 4f, y + 20f), Offset(x + 4f, y + 20f), sw, StrokeCap.Round)
}

private fun DrawScope.dot(x: Float, y: Float, color: Color) {
    drawCircle(color, 4.5f, Offset(x, y))
}

private fun DrawScope.zenerPart(x: Float, y0: Float, y1: Float, color: Color, sw: Float) {
    // Vertical Zener: current flows downwards, so the bar (cathode) is at the bottom
    val mid = (y0 + y1) / 2f
    drawLine(color, Offset(x, y0), Offset(x, mid - 12f), sw, StrokeCap.Round)
    val p = Path()
    p.moveTo(x - 14f, mid - 12f); p.lineTo(x + 14f, mid - 12f); p.lineTo(x, mid + 10f); p.close()
    drawPath(p, color, style = Stroke(sw, cap = StrokeCap.Round))
    drawLine(color, Offset(x - 14f, mid + 10f), Offset(x + 14f, mid + 10f), sw, StrokeCap.Round)
    drawLine(color, Offset(x - 14f, mid + 10f), Offset(x - 20f, mid + 16f), sw, StrokeCap.Round)
    drawLine(color, Offset(x + 14f, mid + 10f), Offset(x + 20f, mid + 4f), sw, StrokeCap.Round)
    drawLine(color, Offset(x, mid + 10f), Offset(x, y1), sw, StrokeCap.Round)
}

private fun DrawScope.icBox(tl: Offset, size: Size, color: Color, sw: Float) {
    drawRoundRect(color, tl, size, CornerRadius(8f), style = Stroke(sw))
}

// ---------- step 2: the circuit of the tool ----------

/** The circuit of the tool, drawn with the page's own numbers; the numbers are written under it. */
@Composable
internal fun GenSchematic(id: String, labels: List<String>, v: List<Double>) {
    val amber = GColors.Amber
    val wire = GColors.TextSecondary
    val ink = GColors.TextPrimary
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Background).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(170.dp)) {
            val w = size.width
            val h = size.height
            val sw = 2.5.dp.toPx()
            val top = h * 0.12f
            val bot = h * 0.84f
            when (id) {
                "gen:555" -> {
                    // Astable 555: R1 and R2 in series from the supply, C to ground, the box takes the middle node
                    val x0 = w * 0.14f
                    drawLine(wire, Offset(x0 - 10f, top), Offset(w * 0.9f, top), sw, StrokeCap.Round)
                    val m1 = top + (bot - top) * 0.36f
                    val m2 = top + (bot - top) * 0.66f
                    zig(Offset(x0, top), Offset(x0, m1), amber, sw)
                    zig(Offset(x0, m1), Offset(x0, m2), amber, sw)
                    capPlates(x0, m2, bot - 8f, ink, sw)
                    ground(x0, bot - 8f, wire, sw)
                    dot(x0, top, ink); dot(x0, m1, ink); dot(x0, m2, ink)
                    val bx = w * 0.46f
                    val bw = w * 0.26f
                    icBox(Offset(bx, top + 14f), Size(bw, bot - top - 36f), ink, sw)
                    drawLine(wire, Offset(x0, m1), Offset(bx, m1), sw, StrokeCap.Round)
                    drawLine(wire, Offset(x0, m2), Offset(bx, m2), sw, StrokeCap.Round)
                    drawLine(wire, Offset(bx + bw * 0.5f, top), Offset(bx + bw * 0.5f, top + 14f), sw, StrokeCap.Round)
                    drawLine(wire, Offset(bx + bw, (top + bot) / 2f), Offset(w * 0.9f, (top + bot) / 2f), sw, StrokeCap.Round)
                    drawCircle(amber, 6f, Offset(w * 0.9f, (top + bot) / 2f))
                }
                "gen:opamp" -> {
                    // Inverting amplifier: Rin to the minus input, Rf from the output back, plus input to ground
                    val tx = w * 0.46f
                    val tw = w * 0.22f
                    val cy = (top + bot) / 2f
                    val tri = Path()
                    tri.moveTo(tx, cy - 46f); tri.lineTo(tx, cy + 46f); tri.lineTo(tx + tw, cy); tri.close()
                    drawPath(tri, ink, style = Stroke(sw, cap = StrokeCap.Round))
                    val yMinus = cy - 22f
                    val yPlus = cy + 22f
                    zig(Offset(w * 0.08f, yMinus), Offset(w * 0.34f, yMinus), amber, sw)
                    drawLine(wire, Offset(w * 0.34f, yMinus), Offset(tx, yMinus), sw, StrokeCap.Round)
                    drawLine(wire, Offset(tx - 24f, yPlus), Offset(tx, yPlus), sw, StrokeCap.Round)
                    ground(tx - 24f, yPlus, wire, sw)
                    val xo = tx + tw
                    drawLine(wire, Offset(xo, cy), Offset(w * 0.92f, cy), sw, StrokeCap.Round)
                    val fb = top + 4f
                    drawLine(wire, Offset(w * 0.34f, yMinus), Offset(w * 0.34f, fb), sw, StrokeCap.Round)
                    zig(Offset(w * 0.34f, fb), Offset(xo + 18f, fb), amber, sw)
                    drawLine(wire, Offset(xo + 18f, fb), Offset(xo + 18f, cy), sw, StrokeCap.Round)
                    dot(w * 0.34f, yMinus, ink); dot(xo + 18f, cy, ink)
                    drawCircle(amber, 6f, Offset(w * 0.92f, cy))
                    drawCircle(amber, 6f, Offset(w * 0.08f, yMinus))
                }
                "gen:lm317" -> {
                    // LM317: input on the left, output on the right, R1 from output to ADJ, R2 from ADJ to ground
                    val bx = w * 0.34f
                    val bw = w * 0.3f
                    val by = top + 6f
                    val bh = (bot - top) * 0.42f
                    icBox(Offset(bx, by), Size(bw, bh), ink, sw)
                    val yIn = by + bh * 0.3f
                    drawLine(wire, Offset(w * 0.06f, yIn), Offset(bx, yIn), sw, StrokeCap.Round)
                    drawCircle(amber, 6f, Offset(w * 0.06f, yIn))
                    val xr = w * 0.86f
                    drawLine(wire, Offset(bx + bw, yIn), Offset(w * 0.94f, yIn), sw, StrokeCap.Round)
                    drawCircle(amber, 6f, Offset(w * 0.94f, yIn))
                    val xa = bx + bw * 0.5f
                    val yAdj = by + bh
                    val yNode = yAdj + (bot - yAdj) * 0.45f
                    drawLine(wire, Offset(xa, yAdj), Offset(xa, yNode), sw, StrokeCap.Round)
                    zig(Offset(xr, yIn), Offset(xr, yNode), amber, sw)
                    drawLine(wire, Offset(xa, yNode), Offset(xr, yNode), sw, StrokeCap.Round)
                    zig(Offset(xa, yNode), Offset(xa, bot - 8f), amber, sw)
                    ground(xa, bot - 8f, wire, sw)
                    dot(xr, yIn, ink); dot(xa, yNode, ink)
                }
                else -> {
                    // Zener shunt regulator: Vin, series Rs, Zener and load in parallel to ground
                    val yl = top + 4f
                    drawLine(wire, Offset(w * 0.06f, yl), Offset(w * 0.92f, yl), sw, StrokeCap.Round)
                    drawCircle(amber, 6f, Offset(w * 0.06f, yl))
                    zig(Offset(w * 0.16f, yl), Offset(w * 0.40f, yl), amber, sw)
                    val xz = w * 0.54f
                    val xl = w * 0.80f
                    dot(xz, yl, ink); dot(xl, yl, ink)
                    zenerPart(xz, yl, bot - 8f, ink, sw)
                    zig(Offset(xl, yl), Offset(xl, bot - 8f), amber, sw)
                    drawLine(wire, Offset(w * 0.06f, bot - 8f), Offset(xl, bot - 8f), sw, StrokeCap.Round)
                    ground(xz, bot - 8f, wire, sw)
                }
            }
        }
        val legend = labels.indices.filter { good(v.pick(it)) }.joinToString("  ·  ") { labels[it] + " = " + gtxt(v.pick(it)) }
        if (legend.isNotEmpty()) {
            BasicText(legend, style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
        }
        val formula = when (id) {
            "gen:555" -> "f = 1.44 / ((R1 + 2·R2) · C)"
            "gen:opamp" -> t("Inverting gain = −Rf / Rin · Non-inverting gain = 1 + Rf / Rin", "ইনভার্টিং গেইন = −Rf / Rin · নন-ইনভার্টিং গেইন = 1 + Rf / Rin")
            "gen:lm317" -> "Vout = 1.25 × (1 + R2 / R1)"
            else -> "Rs = (Vin − Vz) / (Iload + Iz)"
        }
        BasicText(formula, style = TextStyle(color = GColors.AmberText, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
    }
}

// ---------- step 4: the graph ----------

/** A simple line plot: points in data units, one dot for the typed numbers, both axes start at the left and bottom. */
@Composable
private fun LinePlot(points: List<Pair<Double, Double>>, dotAt: Pair<Double, Double>?, steps: Boolean, caption: String, second: String, centerZero: Boolean, extra: List<Pair<Double, Double>>? = null) {
    val amber = GColors.Amber
    val red = GColors.Give
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Background).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            val w = size.width
            val h = size.height
            val l = w * 0.06f
            val r = w * 0.96f
            val top = h * 0.1f
            val bot = h * 0.9f
            val grid = Color(0x66FFFFFF)
            val all = if (extra != null) points + extra else points
            var xMin = all.minOf { it.first }
            var xMax = all.maxOf { it.first }
            var yMin = all.minOf { it.second }
            var yMax = all.maxOf { it.second }
            if (!centerZero) { yMin = Math.min(0.0, yMin) }
            if (xMax - xMin < 1e-12) xMax = xMin + 1.0
            if (yMax - yMin < 1e-12) yMax = yMin + 1.0
            val pad = (yMax - yMin) * 0.08
            yMax += pad
            if (centerZero) yMin -= pad
            fun px(x: Double): Float = l + ((x - xMin) / (xMax - xMin)).toFloat() * (r - l)
            fun py(y: Double): Float = bot - ((y - yMin) / (yMax - yMin)).toFloat() * (bot - top)
            drawLine(grid, Offset(l, top), Offset(l, bot), 1.5.dp.toPx())
            val zeroY = if (yMin < 0.0 && yMax > 0.0) py(0.0) else bot
            drawLine(grid, Offset(l, zeroY), Offset(r, zeroY), 1.5.dp.toPx())
            val p = Path()
            points.forEachIndexed { i, pt ->
                val x = px(pt.first)
                val y = py(pt.second)
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            drawPath(p, amber, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round))
            if (extra != null) {
                val q = Path()
                extra.forEachIndexed { i, pt -> if (i == 0) q.moveTo(px(pt.first), py(pt.second)) else q.lineTo(px(pt.first), py(pt.second)) }
                drawPath(q, Color(0xFF7CC4FF), style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round))
            }
            if (dotAt != null && dotAt.first in xMin..xMax) {
                drawCircle(red, 6.dp.toPx(), Offset(px(dotAt.first), py(dotAt.second)))
            }
        }
        BasicText(caption, style = TextStyle(color = GColors.AmberText, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
        BasicText(second, style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
    }
}

/** The graph of a "gen:" page, built from the page's own numbers (the same order as the tool's boxes). */
@Composable
internal fun GenGraph(id: String, v: List<Double>) {
    val none = t("Type the numbers to see the graph.", "গ্রাফ দেখতে সংখ্যা লিখুন।")
    fun waiting() = BasicText(none, style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily), modifier = Modifier.padding(4.dp))
    when (id) {
        "gen:555" -> {
            val r1 = v.pick(0); val r2 = v.pick(1); val c = v.pick(2)
            if (!(good(r1) && good(r2) && good(c) && r1 > 0.0 && r2 >= 0.0 && c > 0.0)) { waiting(); return }
            val pts = ArrayList<Pair<Double, Double>>()
            val caption: String
            if (r2 > 0.0) {
                val high = 0.693 * (r1 + r2) * c
                val low = 0.693 * r2 * c
                var x = 0.0
                pts.add(0.0 to 0.0)
                for (i in 0 until 2) {
                    pts.add(x to 1.0); x += high; pts.add(x to 1.0); pts.add(x to 0.0); x += low; pts.add(x to 0.0)
                }
                caption = t("High ", "হাই ") + gtxt(high) + " ms  ·  " + t("Low ", "লো ") + gtxt(low) + " ms  ·  " + gtxt(1.44 * 1000.0 / ((r1 + 2.0 * r2) * c)) + " Hz"
            } else {
                val pulse = 1.1 * r1 * c
                pts.add(0.0 to 0.0); pts.add(pulse * 0.25 to 0.0); pts.add(pulse * 0.25 to 1.0); pts.add(pulse * 1.25 to 1.0); pts.add(pulse * 1.25 to 0.0); pts.add(pulse * 2.0 to 0.0)
                caption = t("One-shot pulse ", "এক-শট পালস ") + gtxt(pulse) + " ms"
            }
            LinePlot(pts, null, false, caption, t("Across: time. Up: the output pin (high / low), two cycles.", "আড়াআড়ি: সময়। উপরে: আউটপুট পিন (হাই / লো), দুই চক্র।"), false)
        }
        "gen:opamp" -> {
            val rf = v.pick(0); val rin = v.pick(1); val vin = v.pick(2)
            if (!(good(rf) && good(rin) && rin > 0.0 && rf >= 0.0)) { waiting(); return }
            val span = if (good(vin) && Math.abs(vin) > 1e-9) Math.abs(vin) * 2.0 else 1.0
            val inv = -rf / rin
            val non = 1.0 + rf / rin
            val invLine = listOf(-span to inv * -span, span to inv * span)
            val nonLine = listOf(-span to non * -span, span to non * span)
            // Amber: non-inverting amplifier, light blue: inverting amplifier
            LinePlot(
                nonLine, if (good(vin)) (vin to non * vin) else null, false,
                t("Non-inverting gain ", "নন-ইনভার্টিং গেইন ") + gtxt(non) + "  ·  " + t("inverting ", "ইনভার্টিং ") + gtxt(inv),
                t("Across: input voltage. Up: output voltage. Amber: non-inverting, light blue: inverting; the dot is your Vin on the amber line. Real outputs stop 1 to 2 V short of the supply.", "আড়াআড়ি: ইনপুট ভোল্টেজ। উপরে: আউটপুট ভোল্টেজ। অ্যাম্বার: নন-ইনভার্টিং, হালকা নীল: ইনভার্টিং; বিন্দুটি অ্যাম্বার রেখায় আপনার Vin। আসল আউটপুট সাপ্লাই থেকে ১-২ ভোল্ট আগে থেমে যায়।"),
                true, invLine,
            )
        }
        "gen:lm317" -> {
            val r1 = v.pick(0); val r2 = v.pick(1)
            if (!(good(r1) && good(r2) && r1 > 0.0 && r2 >= 0.0)) { waiting(); return }
            val maxR2 = Math.max(r2 * 1.6, r1 * 10.0)
            val pts = ArrayList<Pair<Double, Double>>()
            for (i in 0..24) {
                val x = maxR2 * i / 24.0
                pts.add(x to (1.25 * (1.0 + x / r1) + 50e-6 * x))
            }
            val vout = 1.25 * (1.0 + r2 / r1) + 50e-6 * r2
            LinePlot(pts, r2 to vout, false, "Vout = " + gtxt(vout) + " V", t("Across: R2 (Ω). Up: output voltage with your R1. The dot is your R2.", "আড়াআড়ি: R2 (Ω)। উপরে: আপনার R1 সহ আউটপুট ভোল্টেজ। বিন্দুটি আপনার R2।"), false)
        }
        else -> {
            val vin = v.pick(0); val vz = v.pick(1)
            if (!(good(vin) && good(vz) && vz > 0.0 && vin > 0.0)) { waiting(); return }
            val maxIn = Math.max(vin * 1.4, vz * 2.0)
            val pts = ArrayList<Pair<Double, Double>>()
            for (i in 0..24) {
                val x = maxIn * i / 24.0
                pts.add(x to Math.min(x, vz))
            }
            LinePlot(pts, vin to Math.min(vin, vz), false, t("Output stays at ", "আউটপুট থাকে ") + gtxt(Math.min(vin, vz)) + " V", t("Across: input voltage. Up: output voltage. Above Vz the Zener holds the output flat; the dot is your Vin.", "আড়াআড়ি: ইনপুট ভোল্টেজ। উপরে: আউটপুট ভোল্টেজ। Vz-এর উপরে জেনার আউটপুট সমান রাখে; বিন্দুটি আপনার Vin।"), false)
        }
    }
}
