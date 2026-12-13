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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.ToolFmt

private fun gnum(d: Double): String = ToolFmt.text(ToolFmt.fromDouble(d, 4))

private fun List<Double>.at(i: Int): Double = if (i < size) this[i] else Double.NaN

private fun okNum(d: Double): Boolean = !d.isNaN() && !d.isInfinite()

/** A time in seconds written in the unit that reads best. */
private fun timeText(s: Double): String = when {
    s < 1e-3 -> gnum(s * 1e6) + " µs"
    s < 1.0 -> gnum(s * 1e3) + " ms"
    s < 120.0 -> gnum(s) + " s"
    else -> gnum(s / 60.0) + " min"
}

/** The formula line of the diagram of each page; it matches the formula the page itself uses. */
private fun formulaOf(id: String, v: List<Double>): String = when (id) {
    "cap" -> {
        val tau = v.at(1) * v.at(2) * 1e-6
        "τ = R × C" + if (okNum(tau) && tau > 0.0) " = " + timeText(tau) else ""
    }
    "ind" -> {
        val tau = v.at(2) * 1e-3 / v.at(1)
        "τ = L ÷ R" + if (okNum(tau) && tau > 0.0) " = " + timeText(tau) else ""
    }
    "resistor" -> "V = I × R · P = V × I"
    "ledr" -> "R = (Vs − V LED) ÷ I"
    "xf" -> "Vs ÷ Vp = Ns ÷ Np · I = VA ÷ V"
    "comp:diode" -> "I = (Vs − Vf) ÷ R"
    "comp:bjt" -> "Ib = Ic ÷ (hFE ÷ 10) · Rb = (V − 0.7) ÷ Ib"
    "comp:fet" -> "Vdrop = I × Rds · P = I² × Rds"
    "comp:ic" -> "P = (Vin − Vout) × I"
    "comp:relay" -> "I coil = V ÷ R coil"
    "comp:switch", "comp:conn" -> "P = V × I"
    "comp:prot" -> "I fuse ≥ 1.25 × I"
    "comp:time" -> "C = 2 × (CL − C stray)"
    "comp:sensor" -> "P = V × I · mAh = mA × h"
    else -> ""
}

/**
 * v0.1.247: the circuit diagram of a component page: battery, switch, a series resistor and the page's own part, with the
 * typed numbers and the formula under it. [id] is the panel name of the page, [labels] and [v] are its boxes.
 */
@Composable
internal fun SchematicPanel(id: String, labels: List<String>, v: List<Double>) {
    val amber = GColors.Amber
    val wire = GColors.TextSecondary
    val ink = GColors.TextPrimary
    val isRes = id == "resistor" || id == "ledr"
    val partKind = if (id == "cap") 1 else if (id == "ind") 2 else if (isRes) 3 else 0
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Background).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            val w = size.width
            val h = size.height
            val l = w * 0.1f
            val r = w * 0.9f
            val top = h * 0.2f
            val bot = h * 0.85f
            val mid = (top + bot) / 2f
            val sw = 2.5.dp.toPx()
            // Battery on the left wire
            drawLine(wire, Offset(l, top), Offset(l, mid - h * 0.1f), sw, StrokeCap.Round)
            drawLine(wire, Offset(l, mid + h * 0.1f), Offset(l, bot), sw, StrokeCap.Round)
            drawLine(amber, Offset(l - w * 0.035f, mid - h * 0.1f), Offset(l + w * 0.035f, mid - h * 0.1f), sw * 1.8f, StrokeCap.Round)
            drawLine(amber, Offset(l - w * 0.02f, mid - h * 0.03f), Offset(l + w * 0.02f, mid - h * 0.03f), sw * 1.8f, StrokeCap.Round)
            drawLine(amber, Offset(l - w * 0.035f, mid + h * 0.04f), Offset(l + w * 0.035f, mid + h * 0.04f), sw * 1.8f, StrokeCap.Round)
            drawLine(amber, Offset(l - w * 0.02f, mid + h * 0.11f), Offset(l + w * 0.02f, mid + h * 0.11f), sw * 1.8f, StrokeCap.Round)
            drawLine(wire, Offset(l, bot), Offset(r, bot), sw, StrokeCap.Round)
            // Switch S1 on the top wire
            val s1 = w * 0.2f
            val s2 = w * 0.3f
            drawLine(wire, Offset(l, top), Offset(s1, top), sw, StrokeCap.Round)
            drawCircle(ink, 3.dp.toPx(), Offset(s1, top))
            drawCircle(ink, 3.dp.toPx(), Offset(s2, top))
            drawLine(ink, Offset(s1, top), Offset(s2 - w * 0.01f, top - h * 0.1f), sw, StrokeCap.Round)
            // Series resistor R1 (the resistor pages carry it as their own part instead)
            val to: Float
            if (!isRes) {
                val x0 = w * 0.4f
                val x1 = w * 0.62f
                drawLine(wire, Offset(s2, top), Offset(x0, top), sw, StrokeCap.Round)
                val p = Path()
                p.moveTo(x0, top)
                for (i in 0 until 6) {
                    p.lineTo(x0 + (x1 - x0) * (i + 0.5f) / 6f, top + (if (i % 2 == 0) -h * 0.07f else h * 0.07f))
                }
                p.lineTo(x1, top)
                drawPath(p, amber, style = Stroke(sw, cap = StrokeCap.Round))
                to = x1
            } else {
                to = s2
            }
            drawLine(wire, Offset(to, top), Offset(r, top), sw, StrokeCap.Round)
            // The part on the right wire
            val pt = mid - h * 0.16f
            val pb = mid + h * 0.16f
            drawLine(wire, Offset(r, top), Offset(r, pt), sw, StrokeCap.Round)
            drawLine(wire, Offset(r, pb), Offset(r, bot), sw, StrokeCap.Round)
            drawPart(partKind, r, pt, pb, w, h, amber, ink, sw)
        }
        val legend = labels.indices.filter { okNum(v.at(it)) }.joinToString("  ·  ") { labels[it] + " = " + gnum(v.at(it)) }
        if (legend.isNotEmpty()) {
            BasicText(legend, style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
        }
        val formula = formulaOf(id, v)
        if (formula.isNotEmpty()) {
            BasicText(formula, style = TextStyle(color = GColors.AmberText, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
        }
    }
}

/** The page's own part on the right wire of the diagram: plates, coil, resistor or a plain box. */
private fun DrawScope.drawPart(kind: Int, r: Float, pt: Float, pb: Float, w: Float, h: Float, amber: Color, ink: Color, sw: Float) {
    val mid = (pt + pb) / 2f
    when (kind) {
        1 -> {
            drawLine(ink, Offset(r, pt), Offset(r, mid - h * 0.04f), sw, StrokeCap.Round)
            drawLine(ink, Offset(r, mid + h * 0.04f), Offset(r, pb), sw, StrokeCap.Round)
            drawLine(ink, Offset(r - w * 0.06f, mid - h * 0.04f), Offset(r + w * 0.06f, mid - h * 0.04f), sw * 1.8f, StrokeCap.Round)
            drawLine(ink, Offset(r - w * 0.06f, mid + h * 0.04f), Offset(r + w * 0.06f, mid + h * 0.04f), sw * 1.8f, StrokeCap.Round)
        }
        2 -> {
            val rad = (pb - pt) / 8f
            for (i in 0 until 4) {
                drawArc(amber, -90f, 180f, false, Offset(r - rad, pt + i * 2f * rad), Size(2f * rad, 2f * rad), style = Stroke(sw))
            }
        }
        3 -> {
            val p = Path()
            p.moveTo(r, pt)
            for (i in 0 until 6) {
                p.lineTo(r + (if (i % 2 == 0) -w * 0.025f else w * 0.025f), pt + (pb - pt) * (i + 0.5f) / 6f)
            }
            p.lineTo(r, pb)
            drawPath(p, amber, style = Stroke(sw, cap = StrokeCap.Round))
        }
        else -> {
            drawRoundRect(amber, Offset(r - w * 0.07f, pt), Size(w * 0.14f, pb - pt), CornerRadius(6.dp.toPx()), style = Stroke(sw))
        }
    }
}

/** Axes of a graph: the left and the bottom line. */
private fun DrawScope.axes(l: Float, r: Float, top: Float, bot: Float) {
    val c = Color(0x66FFFFFF)
    drawLine(c, Offset(l, top), Offset(l, bot), 1.5.dp.toPx())
    drawLine(c, Offset(l, bot), Offset(r, bot), 1.5.dp.toPx())
}

/**
 * v0.1.247: the graph at the very end of a component page (no button, it is read by scrolling down). Capacitor and
 * inductor show the charging curve, resistors the V-I line, a transformer its two waves, every other part its load
 * against its rating ([gauge]).
 */
@Composable
internal fun GraphPanel(id: String, v: List<Double>, gauge: CompGauge?) {
    val amber = GColors.Amber
    val green = GColors.Receive
    val red = GColors.Give
    val wire = GColors.TextSecondary
    val kind = when (id) {
        "cap", "ind" -> 1
        "resistor", "ledr" -> 2
        "xf" -> 3
        else -> 4
    }
    // Numbers of the graph
    var caption = ""
    var second = ""
    var ready = true
    var fx = 1.0
    var fy = 1.0
    var ratio = 1.0
    when (id) {
        "cap", "ind" -> {
            val volts = v.at(0)
            val ohms = v.at(1)
            val value = v.at(2)
            val valid = okNum(volts) && okNum(ohms) && okNum(value) && volts > 0.0 && ohms > 0.0 && value > 0.0
            ready = valid
            if (valid) {
                val tau = if (id == "cap") ohms * value * 1e-6 else value * 1e-3 / ohms
                val finalValue = if (id == "cap") volts else volts / ohms
                caption = "τ = " + timeText(tau) + "  ·  63% = " + gnum(finalValue * 0.632) + (if (id == "cap") " V" else " A")
                second = t("Across: time from 0 to 5τ. Up: ", "আড়াআড়ি: সময় ০ থেকে ৫τ। উপরে: ") + (if (id == "cap") t("capacitor voltage", "ক্যাপাসিটরের ভোল্টেজ") else t("coil current", "কয়েলের কারেন্ট"))
            }
        }
        "resistor", "ledr" -> {
            val volts = if (id == "ledr") v.at(0) - v.at(1) else Math.abs(v.at(0))
            val amps = if (id == "ledr") v.at(2) / 1000.0 else Math.abs(v.at(1))
            val valid = okNum(volts) && okNum(amps) && volts > 0.0 && amps > 0.0
            ready = valid
            if (valid) {
                caption = "R = " + gnum(volts / amps) + " Ω  ·  " + gnum(volts) + " V ↔ " + gnum(amps) + " A"
                second = t("Across: current. Up: voltage. The dot is your numbers.", "আড়াআড়ি: কারেন্ট। উপরে: ভোল্টেজ। বিন্দুটি আপনার মান।")
            }
        }
        "xf" -> {
            val vp = v.at(0)
            val vs = v.at(1)
            val valid = okNum(vp) && okNum(vs) && vp > 0.0 && vs > 0.0
            ready = valid
            if (valid) {
                ratio = vs / vp
                caption = t("Secondary is ", "সেকেন্ডারি প্রাইমারির ") + gnum(ratio) + "×  ·  " + gnum(vp) + " V → " + gnum(vs) + " V"
                second = t("Grey: primary wave. Amber: secondary wave (true size ratio).", "ধূসর: প্রাইমারি তরঙ্গ। অ্যাম্বার: সেকেন্ডারি তরঙ্গ (সঠিক অনুপাতে)।")
            }
        }
        else -> {
            ready = gauge != null && gauge.needed
            if (gauge != null && gauge.needed) {
                caption = t("Load is about ", "লোড প্রায় ") + Math.round(gauge.fraction * 100.0) + "%" + t(" of the rating (", " রেটিংয়ের (") + gnum(gauge.rating) + " " + gauge.unit + ")"
                second = t("The bar is full at 100% of the rating.", "রেটিংয়ের ১০০% এ বারটি পূর্ণ হয়।")
            }
        }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Background).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!ready) {
            BasicText(
                if (kind == 4) t("This part needs no rating check, so there is no graph.", "এই যন্ত্রের রেটিং-চেক লাগে না, তাই গ্রাফ নেই।") else t("Type all the numbers to see the graph.", "গ্রাফ দেখতে সব সংখ্যা লিখুন।"),
                style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily),
            )
        } else {
            val frac = gauge?.fraction ?: 0f
            val vmax = Math.max(1.0, ratio)
            Canvas(Modifier.fillMaxWidth().height(if (kind == 4) 44.dp else 150.dp)) {
                val w = size.width
                val h = size.height
                val l = w * 0.08f
                val r = w * 0.96f
                val top = h * 0.08f
                val bot = h * 0.88f
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                when (kind) {
                    1 -> {
                        axes(l, r, top, bot)
                        drawLine(Color(0x44FFFFFF), Offset(l, top), Offset(r, top), 1.dp.toPx(), pathEffect = dash)
                        val p = Path()
                        for (i in 0..60) {
                            val x = 5.0 * i / 60.0
                            val y = 1.0 - Math.exp(-x)
                            val px = l + (r - l) * (x / 5.0).toFloat()
                            val py = bot - (bot - top) * y.toFloat()
                            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                        }
                        drawPath(p, amber, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round))
                        val mx = l + (r - l) * 0.2f
                        val my = bot - (bot - top) * 0.632f
                        drawLine(green, Offset(mx, bot), Offset(mx, my), 1.3.dp.toPx(), pathEffect = dash)
                        drawCircle(Color.White, 4.5.dp.toPx(), Offset(mx, my))
                    }
                    2 -> {
                        axes(l, r, top, bot)
                        drawLine(amber, Offset(l, bot), Offset(r, top), 2.8.dp.toPx(), StrokeCap.Round)
                        val px = l + (r - l) / 1.3f
                        val py = bot - (bot - top) / 1.3f
                        drawLine(green, Offset(px, bot), Offset(px, py), 1.3.dp.toPx(), pathEffect = dash)
                        drawLine(green, Offset(l, py), Offset(px, py), 1.3.dp.toPx(), pathEffect = dash)
                        drawCircle(Color.White, 4.5.dp.toPx(), Offset(px, py))
                    }
                    3 -> {
                        axes(l, r, top, bot)
                        val midY = (top + bot) / 2f
                        val amp = (bot - top) / 2f * 0.9f
                        drawLine(Color(0x33FFFFFF), Offset(l, midY), Offset(r, midY), 1.dp.toPx())
                        val pp = Path()
                        val sp = Path()
                        for (i in 0..120) {
                            val x = l + (r - l) * i / 120f
                            val a = Math.sin(Math.PI * 4.0 * i / 120.0).toFloat()
                            val py = midY - amp * (1.0 / vmax).toFloat() * a
                            val sy = midY - amp * (ratio / vmax).toFloat() * a
                            if (i == 0) { pp.moveTo(x, py); sp.moveTo(x, sy) } else { pp.lineTo(x, py); sp.lineTo(x, sy) }
                        }
                        drawPath(pp, wire, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(sp, amber, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round))
                    }
                    else -> {
                        val bh = h * 0.5f
                        val y0 = (h - bh) / 2f
                        drawRoundRect(Color(0x22FFFFFF), Offset(l, y0), Size(r - l, bh), CornerRadius(bh / 2f))
                        val f = frac.coerceIn(0.02f, 1f)
                        drawRoundRect(if (frac >= 1f) red else if (frac > 0.8f) amber else green, Offset(l, y0), Size((r - l) * f, bh), CornerRadius(bh / 2f))
                    }
                }
            }
            BasicText(caption, style = TextStyle(color = GColors.AmberText, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
            if (second.isNotEmpty()) {
                BasicText(second, style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
            }
        }
    }
}
