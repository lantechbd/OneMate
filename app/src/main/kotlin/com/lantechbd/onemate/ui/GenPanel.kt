package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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

/** v0.1.262: pages of the picture kind (colour bands, chip codes, wire size) have no Circuit Lab; this says which pages keep it. */
internal fun genHasLab(panel: String): Boolean = panel in setOf("gen:555", "gen:opamp", "gen:lm317", "gen:zener", "gen:divider", "gen:rc", "gen:xlxc")

/** Which pages draw a graph step. */
internal fun genHasGraph(panel: String): Boolean = panel in setOf("gen:555", "gen:opamp", "gen:lm317", "gen:zener", "gen:divider", "gen:rc", "gen:xlxc", "gen:pack")

/** The engine function and the answer rows of a chain page (E5 to E9), in reading order. */
private fun chainSpec(id: String): Pair<(List<java.math.BigDecimal>) -> com.lantechbd.onemate.engine.EqResult, List<Pair<String, List<String>>>>? = when (id) {
    "gen:vdrop" -> Pair(com.lantechbd.onemate.engine.Electrical::voltageDrop, listOf(
        "1-phase" to listOf("drop 1-phase (V)", "drop 1-phase (%)", "loss 1-phase (W)"),
        "3-phase" to listOf("drop 3-phase (V)", "drop 3-phase (%)", "loss 3-phase (W)")))
    "gen:mcb" -> Pair(com.lantechbd.onemate.engine.Electrical::breaker, listOf(
        "1-phase" to listOf("I 1-phase (A)", "1-phase × 1.25 (A)", "MCB 1-phase"),
        "3-phase" to listOf("I 3-phase (A)", "3-phase × 1.25 (A)", "MCB 3-phase")))
    "gen:house" -> Pair(com.lantechbd.onemate.engine.Electrical::houseLoad, listOf("" to listOf("connected (kW)", "demand (kW)", "current (A)", "main breaker")))
    "gen:bill" -> Pair(com.lantechbd.onemate.engine.Electrical::bill, listOf("" to listOf("kWh a day", "kWh total"), "" to listOf("cost a day", "cost total")))
    "gen:backup" -> Pair(com.lantechbd.onemate.engine.Electrical::backup, listOf("" to listOf("stored (Wh)", "usable (Wh)", "backup (h)", "backup (min)")))
    "gen:solar" -> Pair(com.lantechbd.onemate.engine.Electrical::solar, listOf("" to listOf("array (kWp)", "panels", "inverter ≥ (kW)"), "" to listOf("battery (Ah)")))
    "gen:motor" -> Pair(com.lantechbd.onemate.engine.Electrical::motor, listOf("" to listOf("shaft (kW)", "input (kW)"), "" to listOf("I 3-phase (A)", "I 1-phase (A)")))
    "gen:xfmr" -> Pair(com.lantechbd.onemate.engine.Engineering::transformer, listOf("" to listOf("Vs", "ratio", "Ip (A)", "P (W)")))
    "gen:pfcap" -> Pair(com.lantechbd.onemate.engine.Electrical::pfCapacitor, listOf("" to listOf("capacitor (kvar)", "kVA before", "kVA after"), "" to listOf("C 1-phase (µF)", "C per phase, delta (µF)")))
    "gen:gensize" -> Pair(com.lantechbd.onemate.engine.Electrical::generator, listOf("" to listOf("peak (kW)", "generator (kW)", "generator (kVA)")))
    "gen:awgmm" -> Pair(com.lantechbd.onemate.engine.Electrical::awg, listOf("" to listOf("diameter (mm)", "area (mm²)", "nearest mm² size", "Cu Ω per km")))
    else -> ADV_CHAINS[id] ?: EL_CHAINS[id] ?: ME_CHAINS[id]
}

/** True for the chain pages (E5 and on): their step 2 is called "Steps of the answer". */
internal fun isChainPanel(panel: String?): Boolean = panel != null && chainSpec(panel) != null

/** A step number written with Bangla digits (the section heading turns it to the page language). */
internal fun stepNo(n: Int): String = n.toString().map { c -> '\u09E6' + (c - '0') }.joinToString("")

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
    if (id.startsWith("gen:adv_") || id.startsWith("gen:el_") || id.startsWith("gen:me_") || id in setOf("gen:bands", "gen:colorcode", "gen:smd", "gen:capcode", "gen:indcode", "gen:awg", "gen:combine", "gen:eseries", "gen:pinout", "gen:ptri", "gen:ptri3", "gen:kwflow", "gen:cable", "gen:vdrop", "gen:mcb", "gen:house", "gen:bill", "gen:backup", "gen:solar", "gen:motor", "gen:xfmr", "gen:pfcap", "gen:gensize", "gen:awgmm")) { GenPicture(id, v); return }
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
                "gen:divider" -> {
                    // Voltage divider: R1 from the top rail to the middle node, R2 from the node to ground, Vout at the node
                    val x0 = w * 0.3f
                    val yTop = top + 4f
                    val yMid = (top + bot) / 2f
                    drawCircle(amber, 6f, Offset(w * 0.1f, yTop))
                    drawLine(wire, Offset(w * 0.1f, yTop), Offset(x0, yTop), sw, StrokeCap.Round)
                    zig(Offset(x0, yTop), Offset(x0, yMid), amber, sw)
                    zig(Offset(x0, yMid), Offset(x0, bot - 8f), amber, sw)
                    ground(x0, bot - 8f, wire, sw)
                    dot(x0, yMid, ink)
                    drawLine(wire, Offset(x0, yMid), Offset(w * 0.9f, yMid), sw, StrokeCap.Round)
                    drawCircle(amber, 6f, Offset(w * 0.9f, yMid))
                }
                "gen:rc" -> {
                    // RC (or RL) low-pass: the series part on the top wire, the shunt part to ground, Vout at the node
                    val coil = v.pick(1).let { !good(it) || it <= 0.0 } && v.pick(2).let { good(it) && it > 0.0 }
                    val yTop = (top + bot) / 2f - 14f
                    val x1 = w * 0.18f
                    val x2 = w * 0.5f
                    drawCircle(amber, 6f, Offset(w * 0.08f, yTop))
                    drawLine(wire, Offset(w * 0.08f, yTop), Offset(x1, yTop), sw, StrokeCap.Round)
                    zig(Offset(x1, yTop), Offset(x2, yTop), amber, sw)
                    val xn = w * 0.62f
                    drawLine(wire, Offset(x2, yTop), Offset(xn, yTop), sw, StrokeCap.Round)
                    dot(xn, yTop, ink)
                    if (coil) {
                        val rad = (bot - yTop - 28f) / 8f
                        for (i in 0 until 4) drawArc(ink, -90f, 180f, false, Offset(xn - rad, yTop + 6f + i * 2f * rad), Size(2f * rad, 2f * rad), style = Stroke(sw))
                    } else {
                        capPlates(xn, yTop, bot - 8f, ink, sw)
                    }
                    ground(xn, bot - 8f, wire, sw)
                    drawLine(wire, Offset(xn, yTop), Offset(w * 0.92f, yTop), sw, StrokeCap.Round)
                    drawCircle(amber, 6f, Offset(w * 0.92f, yTop))
                }
                "gen:xlxc" -> {
                    // Series coil and capacitor across a source
                    val cy = (top + bot) / 2f
                    drawCircle(amber, 6f, Offset(w * 0.08f, cy - 24f))
                    drawCircle(amber, 6f, Offset(w * 0.08f, cy + 24f))
                    drawLine(wire, Offset(w * 0.08f, cy - 24f), Offset(w * 0.2f, top), sw, StrokeCap.Round)
                    drawLine(wire, Offset(w * 0.2f, top), Offset(w * 0.34f, top), sw, StrokeCap.Round)
                    val rad = (w * 0.5f - w * 0.34f) / 8f
                    for (i in 0 until 4) drawArc(amber, 180f, 180f, false, Offset(w * 0.34f + i * 2f * rad, top - rad), Size(2f * rad, 2f * rad), style = Stroke(sw))
                    drawLine(wire, Offset(w * 0.5f, top), Offset(w * 0.8f, top), sw, StrokeCap.Round)
                    capPlates(w * 0.8f, top, bot - 8f, ink, sw)
                    drawLine(wire, Offset(w * 0.8f, bot - 8f), Offset(w * 0.2f, bot - 8f), sw, StrokeCap.Round)
                    drawLine(wire, Offset(w * 0.2f, bot - 8f), Offset(w * 0.08f, cy + 24f), sw, StrokeCap.Round)
                }
                "gen:pack" -> {
                    // Cells in a grid: series along the row, parallel strings in the rows
                    val sCells = Math.max(1, Math.min(6, (v.pick(2).takeIf { good(it) } ?: 1.0).toInt()))
                    val pCells = Math.max(1, Math.min(4, (v.pick(3).takeIf { good(it) } ?: 1.0).toInt()))
                    val cw = (w * 0.8f) / sCells
                    val ch = (bot - top) / pCells
                    for (r in 0 until pCells) for (c in 0 until sCells) {
                        val x = w * 0.1f + c * cw
                        val y = top + r * ch
                        drawRoundRect(amber, Offset(x + cw * 0.12f, y + ch * 0.2f), Size(cw * 0.7f, ch * 0.6f), CornerRadius(6f), style = Stroke(sw))
                        drawRect(ink, Offset(x + cw * 0.82f, y + ch * 0.38f), Size(cw * 0.08f, ch * 0.24f))
                    }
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
            "gen:divider" -> "Vout = Vin × R2 / (R1 + R2)"
            "gen:rc" -> "fc = 1 / (2π R C)   ·   fc = R / (2π L)"
            "gen:xlxc" -> "XL = 2π f L  ·  XC = 1 / (2π f C)  ·  f0 = 1 / (2π √(L C))"
            "gen:pack" -> t("Pack V = cell V × series · Pack mAh = cell mAh × parallel", "প্যাক V = সেল V × সিরিজ · প্যাক mAh = সেল mAh × প্যারালাল")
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
    @Composable fun waiting() = BasicText(none, style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily), modifier = Modifier.padding(4.dp))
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
        "gen:divider" -> {
            val vin = v.pick(0); val r1 = v.pick(1); val r2 = v.pick(2)
            if (!(good(vin) && good(r1) && good(r2) && r1 > 0.0 && r2 >= 0.0)) { waiting(); return }
            val maxR2 = Math.max(r2 * 2.0, r1 * 3.0)
            val pts = ArrayList<Pair<Double, Double>>()
            for (i in 0..24) { val x = maxR2 * i / 24.0; pts.add(x to vin * x / (r1 + x)) }
            val vout = vin * r2 / (r1 + r2)
            LinePlot(pts, r2 to vout, false, "Vout = " + gtxt(vout) + " V", t("Across: R2. Up: output voltage with your Vin and R1. The dot is your R2.", "আড়াআড়ি: R2। উপরে: আপনার Vin ও R1 সহ আউটপুট ভোল্টেজ। বিন্দুটি আপনার R2।"), false)
        }
        "gen:rc" -> {
            val res = v.pick(0); val c = v.pick(1) / 1e6
            val l = if (v.size > 2) v.pick(2) / 1000.0 else Double.NaN
            val fc = if (good(res) && res > 0.0 && good(c) && c > 0.0) 1.0 / (2.0 * Math.PI * res * c)
                else if (good(res) && res > 0.0 && good(l) && l > 0.0) res / (2.0 * Math.PI * l) else Double.NaN
            if (!good(fc)) { waiting(); return }
            val pts = ArrayList<Pair<Double, Double>>()
            for (i in 0..40) { val lf = -2.0 + 4.0 * i / 40.0; val f = fc * Math.pow(10.0, lf); pts.add(lf to 1.0 / Math.sqrt(1.0 + (f / fc) * (f / fc))) }
            LinePlot(pts, 0.0 to 0.7071, false, "fc = " + gtxt(fc) + " Hz", t("Across: frequency from fc ÷ 100 to fc × 100 (log). Up: output / input. The dot is the cut-off, where the output is 70.7 %.", "আড়াআড়ি: ফ্রিকোয়েন্সি fc ÷ ১০০ থেকে fc × ১০০ (লগ)। উপরে: আউটপুট / ইনপুট। বিন্দুটি কাট-অফ, যেখানে আউটপুট ৭০.৭%।"), false)
        }
        "gen:xlxc" -> {
            val f = v.pick(0); val l = v.pick(1) / 1000.0; val c = v.pick(2) / 1e6
            if (!(good(l) && good(c) && l > 0.0 && c > 0.0)) { waiting(); return }
            val f0 = 1.0 / (2.0 * Math.PI * Math.sqrt(l * c))
            val x0 = 2.0 * Math.PI * f0 * l
            val xl = ArrayList<Pair<Double, Double>>()
            val xc = ArrayList<Pair<Double, Double>>()
            for (i in 0..40) {
                val x = f0 * (0.25 + 3.75 * i / 40.0)
                xl.add(x to Math.min(2.0 * Math.PI * x * l, 3.0 * x0))
                xc.add(x to Math.min(1.0 / (2.0 * Math.PI * x * c), 3.0 * x0))
            }
            LinePlot(xl, if (good(f) && f > 0.0) (f to Math.min(2.0 * Math.PI * f * l, 3.0 * x0)) else null, false, "f0 = " + gtxt(f0) + " Hz",
                t("Across: frequency. Up: reactance in Ω. Amber: XL, light blue: XC; they cross at the resonance f0.", "আড়াআড়ি: ফ্রিকোয়েন্সি। উপরে: রিঅ্যাকট্যান্স (Ω)। অ্যাম্বার: XL, হালকা নীল: XC; দুটি f0-তে (রেজোন্যান্স) কাটাকাটি করে।"), false, xc)
        }
        "gen:pack" -> {
            val mah = v.pick(1); val par = v.pick(3); val load = v.pick(4); val use = v.pick(5)
            if (!(good(mah) && good(par) && good(load) && mah > 0.0 && par > 0.0 && load > 0.0)) { waiting(); return }
            val usable = if (good(use) && use > 0.0) use else 100.0
            val hours = mah * par * usable / 100.0 / load
            val pts = listOf(0.0 to 100.0, hours to 100.0 - usable)
            LinePlot(pts, null, false, t("Run time about ", "চলার সময় প্রায় ") + gtxt(hours) + " h", t("Across: hours. Up: charge left in %. The line stops at the usable share of the pack.", "আড়াআড়ি: ঘণ্টা। উপরে: বাকি চার্জ (%)। রেখাটি প্যাকের ব্যবহারযোগ্য অংশে থামে।"), false)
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


// ---------- picture pages: colour bands, chip codes, wire size ----------

private val BAND_COLORS = listOf(
    Color(0xFF111111), Color(0xFF7B3F00), Color(0xFFD32F2F), Color(0xFFF57C00), Color(0xFFFDD835), Color(0xFF388E3C),
    Color(0xFF1976D2), Color(0xFF7B1FA2), Color(0xFF9E9E9E), Color(0xFFFFFFFF), Color(0xFFC9A227), Color(0xFFC0C0C0),
)

/** A resistor with its colour bands; [bands] are colour numbers 0 to 11 (black … white, gold, silver). */
@Composable
private fun ResistorBands(bands: List<Int>) {
    Canvas(Modifier.fillMaxWidth().height(110.dp)) {
        val w = size.width
        val h = size.height
        val cy = h / 2f
        val sw = 3.dp.toPx()
        drawLine(Color(0xFFB0B0B0), Offset(w * 0.04f, cy), Offset(w * 0.2f, cy), sw, StrokeCap.Round)
        drawLine(Color(0xFFB0B0B0), Offset(w * 0.8f, cy), Offset(w * 0.96f, cy), sw, StrokeCap.Round)
        val bx = w * 0.2f
        val bw = w * 0.6f
        val bh = h * 0.5f
        drawRoundRect(Color(0xFFD9B77E), Offset(bx, cy - bh / 2f), Size(bw, bh), CornerRadius(bh * 0.4f))
        val n = bands.size
        // The last band stands a little apart from the others, as on a real resistor
        for (i in 0 until n) {
            val gap = if (i == n - 1) 0.06f else 0f
            val x = bx + bw * (0.12f + 0.72f * (i.toFloat() / Math.max(1, n - 1)) * 0.9f + gap)
            val c = BAND_COLORS[bands[i].coerceIn(0, 11)]
            drawRect(c, Offset(x, cy - bh / 2f), Size(bw * 0.06f, bh))
        }
    }
}

/** A chip part (SMD resistor, capacitor, inductor) with its code printed on it. */
@Composable
private fun ChipCode(code: String, body: Color, ink: Color, end: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 22.dp, height = 70.dp).clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp)).background(end))
        Box(Modifier.size(width = 150.dp, height = 70.dp).background(body), contentAlignment = Alignment.Center) {
            BasicText(code, style = TextStyle(color = ink, fontSize = 30.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
        }
        Box(Modifier.size(width = 22.dp, height = 70.dp).clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp)).background(end))
    }
}

/** The picture of a part page: what is typed, drawn as the real part. */
@Composable
internal fun GenPicture(id: String, v: List<Double>) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Background).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (id) {
            "gen:bands" -> {
                val n = v.pick(0)
                if (good(n) && (n.toInt() == 4 || n.toInt() == 5)) {
                    val colours = (1..n.toInt()).map { v.pick(it) }
                    if (colours.all { good(it) && it.toInt() in 0..11 }) ResistorBands(colours.map { it.toInt() })
                    else BasicText(t("Type the colour numbers 0 to 11.", "রঙের নম্বর ০ থেকে ১১ লিখুন।"), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
                } else BasicText(t("Bands must be 4 or 5.", "ব্যান্ড ৪ বা ৫ হতে হবে।"), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
                BasicText(t("0 black · 1 brown · 2 red · 3 orange · 4 yellow · 5 green · 6 blue · 7 violet · 8 grey · 9 white · 10 gold · 11 silver", "০ কালো · ১ বাদামি · ২ লাল · ৩ কমলা · ৪ হলুদ · ৫ সবুজ · ৬ নীল · ৭ বেগুনি · ৮ ধূসর · ৯ সাদা · ১০ সোনালি · ১১ রুপালি"), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
            }
            "gen:colorcode" -> {
                val ohms = v.pick(0)
                if (good(ohms) && ohms >= 1.0 && ohms <= 9.9e10) {
                    // The same rule as the answer: two digits and a power of ten, gold tolerance
                    var mult = 0
                    var x = ohms
                    while (x >= 99.5) { x /= 10.0; mult++ }
                    if (x < 10.0 && mult > 0) { x *= 10.0; mult-- }
                    val digits = Math.round(x).toInt()
                    ResistorBands(listOf(digits / 10, digits % 10, mult.coerceIn(0, 9), 10))
                } else BasicText(t("Type a value from 1 Ω to 99 GΩ.", "১ Ω থেকে ৯৯ GΩ-এর মধ্যে মান লিখুন।"), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
            }
            "gen:smd" -> {
                val code = v.pick(0)
                ChipCode(if (good(code)) gtxt(code) else "—", Color(0xFF1A1A1A), Color(0xFFFFFFFF), Color(0xFFC0C0C0))
                BasicText(t("The first digits are the value, the last digit is the number of zeros (472 = 47 × 100 Ω).", "প্রথম অঙ্কগুলো মান, শেষ অঙ্কটি শূন্যের সংখ্যা (৪৭২ = ৪৭ × ১০০ Ω)।"), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
            }
            "gen:capcode" -> {
                val code = v.pick(0)
                ChipCode(if (good(code)) gtxt(code) else "—", Color(0xFFB8864B), Color(0xFF2B1B0A), Color(0xFFC0C0C0))
                BasicText(t("Capacitor code: two digits and a number of zeros, in picofarads (104 = 100000 pF = 100 nF).", "ক্যাপাসিটর কোড: দুই অঙ্ক ও শূন্যের সংখ্যা, পিকোফ্যারাডে (১০৪ = ১০০০০০ pF = ১০০ nF)।"), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
            }
            "gen:indcode" -> {
                val code = v.pick(0)
                ChipCode(if (good(code)) gtxt(code) else "—", Color(0xFF3A3F47), Color(0xFFFFFFFF), Color(0xFFC0C0C0))
                BasicText(t("Inductor code: two digits and a number of zeros, in microhenry (472 = 4700 µH).", "ইন্ডাক্টর কোড: দুই অঙ্ক ও শূন্যের সংখ্যা, মাইক্রোহেনরিতে (৪৭২ = ৪৭০০ µH)।"), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
            }
            "gen:combine" -> {
                // The typed parts drawn twice: in series (one row) and in parallel (one ladder)
                val kind = v.pick(0).let { if (good(it) && it.toInt() in 1..3) it.toInt() else 1 }
                val n = (1..4).count { good(v.pick(it)) && v.pick(it) != 0.0 }.coerceIn(1, 4)
                val amber = GColors.Amber
                val wire = GColors.TextSecondary
                Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                    val sw = 2.5.dp.toPx()
                    val half = size.width / 2f
                    val cy = size.height / 2f
                    // Series: a row of parts
                    val sx0 = half * 0.06f
                    val sx1 = half * 0.94f
                    drawLine(wire, Offset(sx0, cy), Offset(sx1, cy), sw, StrokeCap.Round)
                    val cell = (sx1 - sx0) / n
                    for (i in 0 until n) partAcross(kind, sx0 + cell * i + cell * 0.12f, sx0 + cell * (i + 1) - cell * 0.12f, cy, amber, sw)
                    // Parallel: two rails with the parts between them
                    val px0 = half + half * 0.12f
                    val px1 = half + half * 0.88f
                    val yt = size.height * 0.16f
                    val yb = size.height * 0.84f
                    drawLine(wire, Offset(px0, yt), Offset(px1, yt), sw, StrokeCap.Round)
                    drawLine(wire, Offset(px0, yb), Offset(px1, yb), sw, StrokeCap.Round)
                    for (i in 0 until n) {
                        val x = px0 + (px1 - px0) * (i + 0.5f) / n
                        partDown(kind, x, yt, yb, amber, sw)
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    BasicText(t("In series", "সিরিজে"), modifier = Modifier.weight(1f), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                    BasicText(t("In parallel", "প্যারালালে"), modifier = Modifier.weight(1f), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                }
            }
            "gen:ptri", "gen:ptri3" -> {
                // The power triangle: P along the bottom, Q upwards, S the slope; S = V*I (single phase) or sqrt(3)*V*I (three phase)
                val volt = v.pick(0)
                val amp = v.pick(1)
                val pf = v.pick(2)
                if (good(volt) && good(amp) && good(pf) && pf in 0.0..1.0 && volt >= 0.0 && amp >= 0.0) {
                    val s = (if (id == "gen:ptri3") Math.sqrt(3.0) else 1.0) * volt * amp
                    val p = s * pf
                    val q = s * Math.sqrt(1.0 - pf * pf)
                    val phi = Math.acos(pf)
                    val pCol = GColors.Amber
                    val qCol = Color(0xFF7CC4FF)
                    val sCol = GColors.TextPrimary
                    Canvas(Modifier.fillMaxWidth().height(170.dp)) {
                        val sw = 3.dp.toPx()
                        val len = Math.min(size.width * 0.8f, size.height * 2.2f)
                        val ox = (size.width - len * pf.toFloat()) / 2f
                        val oy = size.height * 0.88f
                        val ex = ox + len * pf.toFloat()
                        val ey = oy - len * Math.sin(phi).toFloat()
                        drawLine(pCol, Offset(ox, oy), Offset(ex, oy), sw, StrokeCap.Round)
                        drawLine(qCol, Offset(ex, oy), Offset(ex, ey), sw, StrokeCap.Round)
                        drawLine(sCol, Offset(ox, oy), Offset(ex, ey), sw, StrokeCap.Round)
                        // The angle mark at the corner where S meets P
                        val ar = len * 0.18f
                        drawArc(sCol, -Math.toDegrees(phi).toFloat(), Math.toDegrees(phi).toFloat(), false, Offset(ox - ar, oy - ar), Size(2f * ar, 2f * ar), style = Stroke(sw / 2f))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText("P " + gtxt(p) + " W", style = TextStyle(color = pCol, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        BasicText("Q " + gtxt(q) + " var", style = TextStyle(color = qCol, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        BasicText("S " + gtxt(s) + " VA   φ " + gtxt(Math.toDegrees(phi)) + "°", style = TextStyle(color = sCol, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                    }
                } else BasicText(t("Type voltage, current and a power factor from 0 to 1.", "ভোল্টেজ, কারেন্ট ও ০ থেকে ১ এর মধ্যে পাওয়ার ফ্যাক্টর লিখুন।"), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
            }
            "gen:kwflow" -> {
                // The steps of the answer, same formulas as the engine: input kW = kW / eff, kVA = input / pf, I = input / (V * pf) or / (sqrt(3) * V * pf)
                val kw = v.pick(0)
                val volt = v.pick(1)
                val pf = v.pick(2)
                val eff = v.pick(3) / 100.0
                if (good(kw) && good(volt) && good(pf) && good(eff) && kw > 0.0 && volt > 0.0 && pf > 0.0 && pf <= 1.0 && eff > 0.0 && eff <= 1.0) {
                    val input = kw / eff
                    val kva = input / pf
                    val i1 = input * 1000.0 / (volt * pf)
                    val i3 = input * 1000.0 / (Math.sqrt(3.0) * volt * pf)
                    @Composable
                    fun Step(top: String, value: String, modifier: Modifier, hot: Boolean = false) {
                        Column(
                            modifier.clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            BasicText(top, maxLines = 1, style = TextStyle(color = GColors.TextSecondary, fontSize = 11.sp, fontFamily = InterFamily))
                            BasicText(value, maxLines = 1, style = TextStyle(color = if (hot) GColors.Amber else GColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                        }
                    }
                    val arrow = TextStyle(color = GColors.TextSecondary, fontSize = 16.sp, fontFamily = InterFamily)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Step(t("Output", "আউটপুট"), gtxt(kw) + " kW", Modifier.weight(1f))
                        BasicText("÷ η", style = arrow)
                        Step(t("Input", "ইনপুট"), gtxt(input) + " kW", Modifier.weight(1f))
                        BasicText("÷ pf", style = arrow)
                        Step("kVA", gtxt(kva), Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Step(t("1-phase current", "১-ফেজ কারেন্ট"), gtxt(i1) + " A", Modifier.weight(1f), hot = true)
                        Step(t("3-phase current", "৩-ফেজ কারেন্ট"), gtxt(i3) + " A", Modifier.weight(1f), hot = true)
                    }
                    BasicText(t("Input kW ÷ (V × pf) gives the 1-phase current; ÷ (√3 × V × pf) gives the 3-phase line current.", "ইনপুট kW ÷ (V × pf) = ১-ফেজ কারেন্ট; ÷ (√3 × V × pf) = ৩-ফেজ লাইন কারেন্ট।"), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                } else BasicText(t("Type kW, volts, a power factor above 0 and an efficiency from 1 to 100.", "kW, ভোল্ট, ০-র বেশি পাওয়ার ফ্যাক্টর ও ১ থেকে ১০০ দক্ষতা লিখুন।"), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
            }
            "gen:cable" -> {
                // Source, cable and load; the sizes are read from the engine's own answer so the picture never disagrees with it
                val vals = (0..3).map { v.pick(it) }
                val res = if (vals.all { good(it) }) try { com.lantechbd.onemate.engine.Electrical.cableSize(vals.map { java.math.BigDecimal(it) }) } catch (e: Exception) { null } else null
                fun row(label: String): String? = res?.rows?.firstOrNull { it.label == label }?.text
                val use1 = row("Cu 1-phase use")
                if (res != null && res.rows.isNotEmpty() && use1 != null) {
                    val amber = GColors.Amber
                    val wire = GColors.TextSecondary
                    Canvas(Modifier.fillMaxWidth().height(90.dp)) {
                        val sw = 3.dp.toPx()
                        val y = size.height * 0.45f
                        val bw = 46.dp.toPx()
                        val bh = 44.dp.toPx()
                        drawRoundRect(wire, Offset(0f, y - bh / 2f), Size(bw, bh), CornerRadius(10.dp.toPx()), style = Stroke(sw))
                        drawRoundRect(wire, Offset(size.width - bw, y - bh / 2f), Size(bw, bh), CornerRadius(10.dp.toPx()), style = Stroke(sw))
                        drawLine(amber, Offset(bw, y), Offset(size.width - bw, y), sw * 1.6f, StrokeCap.Round)
                        // Arrow head showing the current direction
                        val mx = size.width / 2f
                        drawLine(amber, Offset(mx - 8.dp.toPx(), y - 8.dp.toPx()), Offset(mx, y), sw, StrokeCap.Round)
                        drawLine(amber, Offset(mx - 8.dp.toPx(), y + 8.dp.toPx()), Offset(mx, y), sw, StrokeCap.Round)
                    }
                    Row(Modifier.fillMaxWidth()) {
                        BasicText(t("Supply", "সরবরাহ"), modifier = Modifier.weight(1f), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                        BasicText(gtxt(vals[1]) + " m · " + gtxt(vals[0]) + " A", style = TextStyle(color = amber, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        BasicText(t("Load", "লোড"), modifier = Modifier.weight(1f), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily, textAlign = androidx.compose.ui.text.style.TextAlign.End))
                    }
                    BasicText(t("Allowed drop ", "অনুমোদিত ড্রপ ") + (row("allowed drop (V)") ?: "") + " V", style = TextStyle(color = GColors.TextPrimary, fontSize = 13.sp, fontFamily = InterFamily))
                    listOf("Cu 1-phase use" to t("Copper, 1-phase", "তামা, ১-ফেজ"), "Cu 3-phase use" to t("Copper, 3-phase", "তামা, ৩-ফেজ"), "Al 1-phase use" to t("Aluminium, 1-phase", "অ্যালুমিনিয়াম, ১-ফেজ")).forEach { (key, name) ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(GColors.SurfaceHigh).padding(horizontal = 10.dp, vertical = 7.dp)) {
                            BasicText(name, modifier = Modifier.weight(1f), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
                            BasicText(row(key) ?: "-", style = TextStyle(color = GColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                        }
                    }
                    BasicText(t("Sized by voltage drop only. The cable's current rating must be checked too.", "শুধু ভোল্টেজ ড্রপ ধরে সাইজ। তারের কারেন্ট-রেটিংও আলাদা করে দেখতে হবে।"), style = TextStyle(color = GColors.AmberText, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                } else BasicText(t("Type current, length, volts and the allowed drop (all above zero).", "কারেন্ট, দৈর্ঘ্য, ভোল্ট ও অনুমোদিত ড্রপ লিখুন (সবই শূন্যের বেশি)।"), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
            }
            in ADV_CHAINS.keys, in EL_CHAINS.keys, in ME_CHAINS.keys, "gen:vdrop", "gen:mcb", "gen:house", "gen:bill", "gen:backup", "gen:solar", "gen:motor", "gen:xfmr", "gen:pfcap", "gen:gensize", "gen:awgmm" -> {
                // The answer as a chain of boxes, one row per group, read from the engine's own rows so picture and answer agree
                val spec = chainSpec(id)
                val res = if (spec != null && v.all { good(it) }) try { spec.first(v.map { java.math.BigDecimal(it) }) } catch (e: Exception) { null } else null
                if (spec != null && res != null && res.rows.isNotEmpty()) {
                    if (id in ADV_DRAWN) AdvDrawing(id, v, res.rows)
                    spec.second.forEach { (name, keys) ->
                        if (name.isNotEmpty()) BasicText(name, style = TextStyle(color = GColors.AmberText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        // Rows that the engine leaves out (a skipped option) are left out of the picture too
                        keys.filter { key -> res.rows.any { it.label == key } }.chunked(3).forEach { part ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                part.forEachIndexed { i, key ->
                                    if (i > 0) BasicText("→", style = TextStyle(color = GColors.TextSecondary, fontSize = 16.sp, fontFamily = InterFamily))
                                    Column(
                                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).padding(horizontal = 6.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        BasicText(key, maxLines = 2, style = TextStyle(color = GColors.TextSecondary, fontSize = 11.sp, fontFamily = InterFamily, textAlign = androidx.compose.ui.text.style.TextAlign.Center))
                                        BasicText(res.rows.firstOrNull { it.label == key }?.text ?: "-", maxLines = 1, style = TextStyle(color = if (i == part.size - 1) GColors.Amber else GColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                                    }
                                }
                            }
                        }
                    }
                    val note = res.note
                    if (note != null) BasicText(note, style = TextStyle(color = GColors.AmberText, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                } else BasicText(t("Type the numbers above; every value must be valid.", "উপরে সংখ্যা লিখুন; প্রতিটি মান ঠিক থাকতে হবে।"), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
            }
            "gen:pinout" -> {
                // The pin list as a picture: one row per pin; for RJ45 the real wire colours are shown beside each pin
                val item = com.lantechbd.onemate.engine.Electronics.pinoutList(v.pick(0).let { if (good(it)) it.toInt() else 0 })
                if (item == null) {
                    BasicText(t("Type a connector number from 1 to 9.", "১ থেকে ৯ এর মধ্যে সংযোজকের নম্বর লিখুন।"), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
                } else {
                    val wireColour = mapOf("orange" to Color(0xFFFF8C1A), "green" to Color(0xFF2EAD4B), "blue" to Color(0xFF2F6FED), "brown" to Color(0xFF8B5A2B), "white" to Color(0xFFF2F2F2))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BasicText(item.first, style = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        item.second.forEach { (pin, use) ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.size(width = 56.dp, height = 26.dp).clip(RoundedCornerShape(13.dp)).background(GColors.Amber), contentAlignment = Alignment.Center) {
                                    BasicText(pin, maxLines = 1, style = TextStyle(color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                                }
                                // A wire swatch when the use is a colour name such as "white/orange" or "blue"
                                val parts = use.split('/')
                                if (parts.all { wireColour.containsKey(it) }) {
                                    val base = wireColour.getValue(parts.last())
                                    Box(Modifier.size(width = 44.dp, height = 14.dp).clip(RoundedCornerShape(7.dp)).background(base)) {
                                        if (parts.size == 2) Row(Modifier.fillMaxSize()) {
                                            for (i in 0 until 6) { Box(Modifier.weight(1f).fillMaxHeight().background(if (i % 2 == 0) wireColour.getValue("white") else base)) }
                                        }
                                    }
                                }
                                BasicText(use, modifier = Modifier.weight(1f), style = TextStyle(color = GColors.TextPrimary, fontSize = 13.sp, fontFamily = InterFamily))
                            }
                        }
                    }
                }
            }
            "gen:eseries" -> {
                // One decade on a log ruler: a tick for every value of the series and a marker for the typed value
                val x = v.pick(0)
                val n = v.pick(1).let { if (good(it)) it.toInt() else 24 }
                val list = com.lantechbd.onemate.engine.Electronics.series(n)
                if (good(x) && x > 0.0 && list != null) {
                    val dec = Math.floor(Math.log10(x))
                    val amber = GColors.Amber
                    val red = GColors.Give
                    val ink = GColors.TextPrimary
                    Canvas(Modifier.fillMaxWidth().height(90.dp)) {
                        val l = size.width * 0.04f
                        val r = size.width * 0.96f
                        val y = size.height * 0.55f
                        drawLine(Color(0x66FFFFFF), Offset(l, y), Offset(r, y), 1.5.dp.toPx())
                        fun px(value: Double): Float = l + (Math.log10(value / Math.pow(10.0, dec))).toFloat() * (r - l)
                        for (e in list) {
                            val gx = px(e * Math.pow(10.0, dec))
                            drawLine(amber, Offset(gx, y - 14.dp.toPx()), Offset(gx, y + 14.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
                        }
                        val mx = px(x)
                        drawLine(red, Offset(mx, y - 28.dp.toPx()), Offset(mx, y + 28.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
                        drawCircle(red, 5.dp.toPx(), Offset(mx, y - 28.dp.toPx()))
                    }
                    BasicText(
                        t("One decade, from ", "একটি দশক, ") + gtxt(Math.pow(10.0, dec)) + t(" to ", " থেকে ") + gtxt(Math.pow(10.0, dec + 1.0)) + t(" Ω (log ruler). Amber: values of E", " Ω (লগ রুলার)। অ্যাম্বার: E") + n + t(". Red: your value.", "-এর মান। লাল: আপনার মান।"),
                        style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily),
                    )
                } else BasicText(t("Type a value above zero and a series: 6, 12, 24, 48, 96 or 192.", "শূন্যের বেশি মান ও সিরিজ লিখুন: ৬, ১২, ২৪, ৪৮, ৯৬ বা ১৯২।"), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
            }
            else -> {
                // Wire cross-section as a circle: the size is drawn to a scale of 10 dp per mm, up to 12 mm
                val d = v.pick(0)
                Canvas(Modifier.fillMaxWidth().height(130.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val rad = if (good(d) && d > 0.0) (Math.min(d, 12.0) * 5.0).dp.toPx() else 0f
                    if (rad > 0f) {
                        drawCircle(Color(0xFFC77D3A), rad, Offset(cx, cy))
                        drawCircle(Color(0x33FFFFFF), rad * 0.55f, Offset(cx - rad * 0.2f, cy - rad * 0.2f))
                    }
                }
                BasicText(
                    if (good(d) && d > 0.0) t("Drawn to scale: 10 dp = 1 mm (diameter ", "মাপমতো আঁকা: ১০ dp = ১ মিমি (ব্যাস ") + gtxt(d) + " mm)" else t("Type the wire diameter in mm.", "তারের ব্যাস মিমিতে লিখুন।"),
                    style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily),
                )
            }
        }
    }
}


/** A part drawn between x0 and x1 on the horizontal line y: kind 1 resistor, 2 capacitor, 3 inductor. */
private fun DrawScope.partAcross(kind: Int, x0: Float, x1: Float, y: Float, color: Color, sw: Float) {
    when (kind) {
        2 -> {
            val mid = (x0 + x1) / 2f
            drawLine(color, Offset(x0, y), Offset(mid - 6f, y), sw, StrokeCap.Round)
            drawLine(color, Offset(mid + 6f, y), Offset(x1, y), sw, StrokeCap.Round)
            drawLine(color, Offset(mid - 6f, y - 18f), Offset(mid - 6f, y + 18f), sw * 1.6f, StrokeCap.Round)
            drawLine(color, Offset(mid + 6f, y - 18f), Offset(mid + 6f, y + 18f), sw * 1.6f, StrokeCap.Round)
        }
        3 -> {
            val rad = (x1 - x0) / 8f
            for (i in 0 until 4) drawArc(color, 180f, 180f, false, Offset(x0 + i * 2f * rad, y - rad), Size(2f * rad, 2f * rad), style = Stroke(sw))
        }
        else -> zig(Offset(x0, y), Offset(x1, y), color, sw)
    }
}

/** The same part drawn downwards between y0 and y1 on the vertical line x. */
private fun DrawScope.partDown(kind: Int, x: Float, y0: Float, y1: Float, color: Color, sw: Float) {
    when (kind) {
        2 -> capPlates(x, y0, y1, color, sw)
        3 -> {
            val rad = (y1 - y0) / 10f
            drawLine(color, Offset(x, y0), Offset(x, y0 + rad), sw, StrokeCap.Round)
            for (i in 0 until 4) drawArc(color, -90f, 180f, false, Offset(x - rad, y0 + rad + i * 2f * rad), Size(2f * rad, 2f * rad), style = Stroke(sw))
            drawLine(color, Offset(x, y1 - rad), Offset(x, y1), sw, StrokeCap.Round)
        }
        else -> zig(Offset(x, y0), Offset(x, y1), color, sw)
    }
}
