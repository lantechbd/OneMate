package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.nativeCanvas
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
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
    // v0.1.401 (sample E155-A): the Ohm diagram in the light look
    if (WhiteLook.on && id == "resistor") { OhmSchematicLight(v); return }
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
    // v0.1.254: the Ohm page draws its own graph on a white board, with numbers on the axes and a V-I / P-I switch
    if (id == "resistor") { OhmGraph(Math.abs(v.at(0)), Math.abs(v.at(1))); return }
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

/** v0.1.254: the graph of the Ohm page: a V-I line or a P-I curve on a white board, the dot is the user's own numbers. */
@Composable
private fun OhmGraph(volts: Double, amps: Double) {
    var power by remember { mutableStateOf(false) }
    val valid = okNum(volts) && okNum(amps) && volts > 0.0 && amps > 0.0
    // v0.1.409 (owner picture E156-1): the light look draws voltage across and current up, like the picture
    if (WhiteLook.on && valid) { OhmGraphLight(volts, amps); return }
    val ink = Color(0xFF1B1F24)
    val soft = Color(0xFF5B6470)
    // v0.1.401 (sample E156-1): the light look: blue line with a soft fill, a ringed dot, a dark label and a point to drag
    val light = WhiteLook.on
    val blue = if (light) WhiteLook.BlueDeep else Color(0xFF1F6FD1)
    val orange = if (light) WhiteLook.BlueDeep else Color(0xFFE08A00)
    var probe by remember { mutableStateOf(-1f) }
    val cardShape = RoundedCornerShape(if (light) 18.dp else 14.dp)
    Column(
        Modifier.fillMaxWidth().then(if (light) Modifier.whiteSoft(cardShape) else Modifier).clip(cardShape).background(Color.White).padding(if (light) 14.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!valid) {
            BasicText(t("Type a voltage and a current to see the graph.", "গ্রাফ দেখতে ভোল্টেজ ও কারেন্ট লিখুন।"), style = TextStyle(color = soft, fontSize = 13.sp, fontFamily = InterFamily))
            return@Column
        }
        val ohms = volts / amps
        val watts = volts * amps
        if (light) Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            BasicText(
                if (power) t("P-I CURVE OF THE LOAD", "লোডের P-I বক্ররেখা") else t("V-I LINE OF THE LOAD", "লোডের V-I রেখা"),
                modifier = Modifier.weight(1f), style = TextStyle(color = soft, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, fontFamily = InterFamily),
            )
            Row(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFF3F5F8)).padding(3.dp)) {
                listOf(false to "V–I", true to "P–I").forEach { (isPower, name) ->
                    val on = power == isPower
                    BasicText(
                        name,
                        modifier = Modifier.then(if (on) Modifier.whiteSoft(RoundedCornerShape(9.dp)) else Modifier).clip(RoundedCornerShape(9.dp))
                            .background(if (on) Color(0xFFFFFFFE) else Color.Transparent).clickable { power = isPower; probe = -1f }.padding(horizontal = 12.dp, vertical = 5.dp),
                        style = TextStyle(color = if (on) WhiteLook.BlueDeep else soft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                    )
                }
            }
        } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(false to "V – I", true to "P – I").forEach { (isPower, name) ->
                val on = power == isPower
                BasicText(
                    name,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (on) Color(0xFFFFB020) else Color(0xFFEEF0F3)).clickable { power = isPower }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    style = TextStyle(color = if (on) Color(0xFF1A1200) else ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily),
                )
            }
        }
        Canvas(
            Modifier.fillMaxWidth().height(210.dp).then(
                if (light) Modifier.pointerInput(power) {
                    // A finger on the graph moves a point along the line (from the left axis to the right end)
                    detectDragGestures(
                        onDragStart = { o -> probe = ((o.x - 46.dp.toPx()) / (size.width - 60.dp.toPx())).coerceIn(0f, 1f) },
                        onDragEnd = { },
                    ) { change, _ ->
                        probe = ((change.position.x - 46.dp.toPx()) / (size.width - 60.dp.toPx())).coerceIn(0f, 1f)
                        change.consume()
                    }
                } else Modifier,
            ),
        ) {
            val l = 46.dp.toPx()
            val r = size.width - 14.dp.toPx()
            val top = 14.dp.toPx()
            val bot = size.height - 28.dp.toPx()
            val grid = Color(0xFFE3E6EA)
            val paint = android.graphics.Paint().apply { isAntiAlias = true; color = android.graphics.Color.rgb(91, 100, 112); textSize = 10.sp.toPx() }
            val nc = drawContext.canvas.nativeCanvas
            // The axes run to one and a half times the user's numbers; ticks sit at 0, 0.5, 1 and 1.5 times them
            val fr = listOf(0.0, 0.5, 1.0, 1.5)
            val yPoint = if (power) watts else volts
            val yMax = yPoint * (if (power) 2.25 else 1.5)
            fun px(i: Double) = l + (r - l) * (i / (amps * 1.5)).toFloat()
            fun py(y: Double) = bot - (bot - top) * (y / yMax).toFloat()
            val yTicks = if (power) listOf(0.0, 0.5, 1.0, 1.5, 2.0).map { it * yPoint } else fr.map { it * yPoint }
            paint.textAlign = android.graphics.Paint.Align.RIGHT
            yTicks.forEach { y ->
                drawLine(grid, Offset(l, py(y)), Offset(r, py(y)), 1.dp.toPx())
                nc.drawText(gnum(y), l - 6.dp.toPx(), py(y) + 3.5.dp.toPx(), paint)
            }
            paint.textAlign = android.graphics.Paint.Align.CENTER
            fr.forEach { f ->
                val x = px(f * amps)
                drawLine(grid, Offset(x, top), Offset(x, bot), 1.dp.toPx())
                nc.drawText(gnum(f * amps), x, bot + 14.dp.toPx(), paint)
            }
            paint.textAlign = android.graphics.Paint.Align.RIGHT
            nc.drawText("A", r, bot + 26.dp.toPx(), paint)
            paint.textAlign = android.graphics.Paint.Align.LEFT
            nc.drawText(if (power) "W" else "V", 2.dp.toPx(), top + 4.dp.toPx(), paint)
            drawLine(soft, Offset(l, bot), Offset(r, bot), 1.4.dp.toPx())
            drawLine(soft, Offset(l, top), Offset(l, bot), 1.4.dp.toPx())
            // The line (V = R x I) or the curve (P = R x I x I)
            val path = Path()
            for (n in 0..60) {
                val i = amps * 1.5 * n / 60.0
                val y = if (power) ohms * i * i else ohms * i
                if (n == 0) path.moveTo(px(i), py(y)) else path.lineTo(px(i), py(y))
            }
            if (light) {
                // A soft fill under the line
                val fill = Path()
                fill.addPath(path)
                fill.lineTo(px(amps * 1.5), bot)
                fill.lineTo(l, bot)
                fill.close()
                drawPath(fill, blue.copy(alpha = 0.08f))
            }
            drawPath(path, blue, style = Stroke((if (light) 2.6 else 2.2).dp.toPx(), cap = StrokeCap.Round))
            // Your numbers (or the point the finger moved to): a dot with dashed lines to both axes
            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            val pi = if (light && probe >= 0f) amps * 1.5 * probe else amps
            val pyv = if (power) ohms * pi * pi else ohms * pi
            val dx = px(pi)
            val dy = py(pyv)
            drawLine(orange, Offset(dx, bot), Offset(dx, dy), 1.3.dp.toPx(), pathEffect = dash)
            drawLine(orange, Offset(l, dy), Offset(dx, dy), 1.3.dp.toPx(), pathEffect = dash)
            if (light) {
                drawCircle(blue.copy(alpha = 0.18f), 9.dp.toPx(), Offset(dx, dy))
                drawCircle(Color.White, 5.dp.toPx(), Offset(dx, dy))
                drawCircle(blue, 5.dp.toPx(), Offset(dx, dy), style = Stroke(2.6.dp.toPx()))
                // The dark label over the point: volts and amps, and the watts at this point
                val vAt = ohms * pi
                val head = gnum(vAt) + " V · " + gnum(pi) + " A"
                val sub = gnum(vAt * pi) + t(" W at this point", " W এই বিন্দুতে")
                val hp = android.graphics.Paint().apply { isAntiAlias = true; color = android.graphics.Color.WHITE; textSize = 11.5.sp.toPx(); isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER }
                val sp2 = android.graphics.Paint().apply { isAntiAlias = true; color = android.graphics.Color.rgb(199, 203, 209); textSize = 10.sp.toPx(); textAlign = android.graphics.Paint.Align.CENTER }
                val bw = Math.max(hp.measureText(head), sp2.measureText(sub)) + 20.dp.toPx()
                val bh = 36.dp.toPx()
                val bx = (dx - bw / 2f).coerceIn(l, r - bw)
                val by = if (dy - bh - 14.dp.toPx() > top) dy - bh - 14.dp.toPx() else dy + 14.dp.toPx()
                drawRoundRect(Color(0xFF22252B), Offset(bx, by), Size(bw, bh), CornerRadius(10.dp.toPx()))
                nc.drawText(head, bx + bw / 2f, by + 15.dp.toPx(), hp)
                nc.drawText(sub, bx + bw / 2f, by + 29.dp.toPx(), sp2)
            } else drawCircle(orange, 5.dp.toPx(), Offset(dx, dy))
        }
        if (light) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple(if (power) t("P = R × I²", "P = R × I²") else t("Slope = R", "ঢাল = R"), gnum(ohms) + " Ω", false),
                Triple(t("Drag on the graph", "গ্রাফে আঙুল টানুন"), t("see any point", "যেকোনো বিন্দু দেখুন"), true),
            ).forEach { (name, value, blueText) ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF3F5F8)).padding(horizontal = 10.dp, vertical = 8.dp)) {
                    BasicText(name, maxLines = 1, style = TextStyle(color = soft, fontSize = 10.5.sp, fontFamily = InterFamily))
                    BasicText(value, maxLines = 1, style = TextStyle(color = if (blueText) WhiteLook.BlueDeep else ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                }
            }
        } else BasicText(
            "R = " + gnum(ohms) + " Ω  ·  " + gnum(volts) + " V  ·  " + gnum(amps) + " A  ·  " + gnum(watts) + " W",
            style = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily),
        )
        BasicText(
            if (power) t("Across: current. Up: power (P = R × I × I). The dot is your numbers.", "আড়াআড়ি: কারেন্ট। উপরে: পাওয়ার (P = R × I × I)। বিন্দুটি আপনার সংখ্যা।")
            else t("Across: current. Up: voltage (V = R × I). The slope is the resistance. The dot is your numbers.", "আড়াআড়ি: কারেন্ট। উপরে: ভোল্টেজ (V = R × I)। ঢাল হলো রেজিস্ট্যান্স। বিন্দুটি আপনার সংখ্যা।"),
            style = TextStyle(color = soft, fontSize = 12.sp, fontFamily = InterFamily),
        )
    }
}


// ---------------------------------------------------------------------------------------------------------------------
// v0.1.401 (sample E155-A): the source and load diagram of the Ohm page in the light look. Battery, switch S1 and the
// load with the numbers in coloured pills on the wires, arrows for the current, the two formulas and four value tiles.
// ---------------------------------------------------------------------------------------------------------------------

@Composable
private fun OhmSchematicLight(v: List<Double>) {
    val volts = Math.abs(v.at(0))
    val amps = Math.abs(v.at(1))
    val ohms = Math.abs(v.at(2))
    val watts = Math.abs(v.at(3))
    val red = Color(0xFFD93025)
    val blue = WhiteLook.BlueDeep
    val purple = Color(0xFF7B3FB5)
    val orange = Color(0xFFE8641B)
    val ink = Color(0xFF22252B)
    val grey = Color(0xFF6B7079)
    val wire = Color(0xFF8A8F98)
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Canvas(Modifier.fillMaxWidth().height(200.dp)) {
                // v0.1.412 (sample E179): no grey box; a faint grid in a rounded box whose edge is drawn like the grid lines
                val gridInk = Color(0x12141E28)
                val step = 12.dp.toPx()
                val gw = 1.dp.toPx()
                val box = androidx.compose.ui.graphics.Path().apply {
                    addRoundRect(androidx.compose.ui.geometry.RoundRect(gw / 2f, gw / 2f, size.width - gw / 2f, size.height - gw / 2f, CornerRadius(14.dp.toPx())))
                }
                clipPath(box) {
                    // the lines are laid from the middle out, so the grid sits even on both sides and none falls on the edge
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    var gx = cx % step
                    while (gx < size.width) { if (gx > step / 2f && gx < size.width - step / 2f) drawLine(gridInk, Offset(gx, 0f), Offset(gx, size.height), gw); gx += step }
                    var gy = cy % step
                    while (gy < size.height) { if (gy > step / 2f && gy < size.height - step / 2f) drawLine(gridInk, Offset(0f, gy), Offset(size.width, gy), gw); gy += step }
                }
                drawPath(box, gridInk, style = Stroke(gw))
                // The drawing is laid out on a 300 x 200 grid and scaled to the width; it is moved so the wires sit in the middle
                val k = size.width / 300f
                val ky = size.height / 200f
                translate(left = 2.5f * k) {
                fun o(x: Float, y: Float) = Offset(x * k, y * ky)
                val sw = 2.4.dp.toPx()
                val nc = drawContext.canvas.nativeCanvas
                // Wires: top from the battery through the switch to the load, right down to the load, bottom back
                drawLine(wire, o(40f, 82f), o(40f, 40f), sw, StrokeCap.Round)
                drawLine(wire, o(40f, 40f), o(96f, 40f), sw, StrokeCap.Round)
                drawLine(wire, o(128f, 40f), o(260f, 40f), sw, StrokeCap.Round)
                drawLine(wire, o(260f, 40f), o(260f, 82f), sw, StrokeCap.Round)
                drawLine(wire, o(260f, 140f), o(260f, 170f), sw, StrokeCap.Round)
                drawLine(wire, o(260f, 170f), o(40f, 170f), sw, StrokeCap.Round)
                drawLine(wire, o(40f, 170f), o(40f, 118f), sw, StrokeCap.Round)
                // Battery: long red plates (+) and short dark plates
                drawLine(red, o(26f, 88f), o(54f, 88f), 3.2.dp.toPx(), StrokeCap.Round)
                drawLine(ink, o(32f, 97f), o(48f, 97f), 3.2.dp.toPx(), StrokeCap.Round)
                drawLine(red, o(26f, 106f), o(54f, 106f), 3.2.dp.toPx(), StrokeCap.Round)
                drawLine(ink, o(32f, 115f), o(48f, 115f), 3.2.dp.toPx(), StrokeCap.Round)
                // Switch S1
                drawCircle(Color.White, 3.5.dp.toPx(), o(96f, 40f))
                drawCircle(ink, 3.5.dp.toPx(), o(96f, 40f), style = Stroke(2.dp.toPx()))
                drawCircle(Color.White, 3.5.dp.toPx(), o(128f, 40f))
                drawCircle(ink, 3.5.dp.toPx(), o(128f, 40f), style = Stroke(2.dp.toPx()))
                drawLine(ink, o(96f, 40f), o(126f, 30f), sw, StrokeCap.Round)
                // The load as a zigzag resistor
                val zig = Path()
                zig.moveTo(260f * k, 82f * ky)
                val ys = listOf(86f, 93f, 100f, 107f, 114f, 121f, 128f, 136f)
                ys.forEachIndexed { i, y -> zig.lineTo((if (i == ys.size - 1) 260f else if (i % 2 == 0) 251f else 269f) * k, y * ky) }
                zig.lineTo(260f * k, 140f * ky)
                drawPath(zig, purple, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                // Arrows of the current: along the top to the right, along the bottom to the left
                fun arrow(x: Float, y: Float, right: Boolean) {
                    val p = Path()
                    val d = if (right) 1f else -1f
                    p.moveTo(x * k, (y - 6f) * ky); p.lineTo((x + 10f * d) * k, y * ky); p.lineTo(x * k, (y + 6f) * ky); p.close()
                    drawPath(p, blue)
                }
                arrow(170f, 40f, true); arrow(220f, 40f, true); arrow(160f, 170f, false); arrow(100f, 170f, false)
                // Pills with the numbers
                fun pill(cx: Float, cy: Float, text: String, fg: Color, bg: Color) {
                    val paint = android.graphics.Paint().apply { isAntiAlias = true; color = fg.toArgbInt(); textSize = 12.sp.toPx(); isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER }
                    val w = paint.measureText(text) + 18.dp.toPx()
                    val h = 22.dp.toPx()
                    drawRoundRect(bg, Offset(cx * k - w / 2f, cy * ky - h / 2f), Size(w, h), CornerRadius(h / 2f))
                    nc.drawText(text, cx * k, cy * ky + 4.3.dp.toPx(), paint)
                }
                pill(191f, 61f, gnum(amps) + " A", blue, WhiteLook.EqSoft)
                pill(93f, 99f, gnum(volts) + " V", red, Color(0xFFFDECEA))
                pill(220f, 111f, gnum(ohms) + " Ω", purple, Color(0xFFF1E8FA))
                val small = android.graphics.Paint().apply { isAntiAlias = true; textSize = 10.5.sp.toPx(); textAlign = android.graphics.Paint.Align.CENTER }
                small.color = orange.toArgbInt(); small.isFakeBoldText = true
                nc.drawText(gnum(watts) + " W", 220f * k, 136f * ky, small)
                small.color = grey.toArgbInt(); small.isFakeBoldText = false
                small.textAlign = android.graphics.Paint.Align.CENTER
                // v0.1.412 (sample E179): S1, Source and Load sit inside the loop, so the drawing can be in the middle
                nc.drawText("S1", 112f * k, 57f * ky, small)
                small.textAlign = android.graphics.Paint.Align.LEFT
                nc.drawText(t("Source", "উৎস"), 48f * k, 160f * ky, small)
                small.textAlign = android.graphics.Paint.Align.RIGHT
                nc.drawText(t("Load", "লোড"), 252f * k, 160f * ky, small)
                small.color = red.toArgbInt(); small.isFakeBoldText = true; small.textAlign = android.graphics.Paint.Align.LEFT
                nc.drawText("+", 60f * k, 84f * ky, small)
                small.color = ink.toArgbInt()
                nc.drawText("−", 60f * k, 122f * ky, small)
                }
            }
            BasicText(t("FORMULA", "সূত্র"), style = TextStyle(color = grey, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, fontFamily = InterFamily))
            BasicText(
                "I = V ÷ R = " + gnum(volts) + " ÷ " + gnum(ohms) + " = " + gnum(amps) + " A",
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(WhiteLook.EqSoft).padding(horizontal = 12.dp, vertical = 10.dp),
                style = TextStyle(color = blue, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
            )
            BasicText(
                "P = V × I = " + gnum(volts) + " × " + gnum(amps) + " = " + gnum(watts) + " W",
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFF3F5F8)).padding(horizontal = 12.dp, vertical = 10.dp),
                style = TextStyle(color = ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
            )
        }
        // The four values, each in its own colour
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(
                listOf("V", gnum(volts) + " V", t("Voltage", "ভোল্টেজ")) to red, listOf("A", gnum(amps) + " A", t("Current", "কারেন্ট")) to blue,
                listOf("Ω", gnum(ohms) + " Ω", t("Resistance", "রেজিস্ট্যান্স")) to purple, listOf("W", gnum(watts) + " W", t("Power", "পাওয়ার")) to orange,
            ).forEach { (txt, c) ->
                val tile = RoundedCornerShape(14.dp)
                Column(Modifier.weight(1f).whiteSoft(tile).clip(tile).background(Color(0xFFFFFFFE)).padding(horizontal = 8.dp, vertical = 9.dp)) {
                    androidx.compose.foundation.layout.Box(
                        Modifier.clip(RoundedCornerShape(7.dp)).background(c.copy(alpha = 0.12f)).padding(horizontal = 6.dp, vertical = 2.dp),
                    ) { BasicText(txt[0], style = TextStyle(color = c, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily)) }
                    BasicText(txt[1], maxLines = 1, modifier = Modifier.padding(top = 6.dp), style = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                    BasicText(txt[2], maxLines = 1, style = TextStyle(color = grey, fontSize = 10.sp, fontFamily = InterFamily))
                }
            }
        }
    }
}

/** A Compose colour as an Android colour int, for the text paint of the light diagram. */
private fun Color.toArgbInt(): Int = android.graphics.Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())


// ---------------------------------------------------------------------------------------------------------------------
// v0.1.409 (owner picture E156-1): the graph of the load in the light look. Voltage across (0 to twice the page voltage),
// current up (V–I) or power up (V–P); a blue line with a soft fill under it; a ringed dot with dashed lines to both axes
// and a dark label; a finger on the graph moves the point; tiles Slope = 1 ÷ R and "Drag on the line".
// ---------------------------------------------------------------------------------------------------------------------

@Composable
private fun OhmGraphLight(volts: Double, amps: Double) {
    var power by remember { mutableStateOf(false) }
    var probe by remember { mutableStateOf(-1f) }
    val ohms = volts / amps
    val blue = WhiteLook.BlueDeep
    val ink = Color(0xFF22252B)
    val grey = Color(0xFF6B7079)
    val shape = RoundedCornerShape(20.dp)
    val vMax = volts * 2.0
    val yMax = if (power) vMax * vMax / ohms else vMax / ohms
    Column(Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            BasicText(
                if (power) t("V-P CURVE OF THE LOAD", "লোডের V-P বক্ররেখা") else t("V-I LINE OF THE LOAD", "লোডের V-I রেখা"),
                modifier = Modifier.weight(1f), style = TextStyle(color = grey, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, fontFamily = InterFamily),
            )
            Row(Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFFF3F5F8)).padding(3.dp)) {
                listOf(false to "V–I", true to "V–P").forEach { (isPower, name) ->
                    val on = power == isPower
                    BasicText(
                        name,
                        modifier = Modifier.then(if (on) Modifier.whiteSoft(RoundedCornerShape(11.dp)) else Modifier).clip(RoundedCornerShape(11.dp))
                            .background(if (on) Color(0xFFFFFFFE) else Color.Transparent).clickable { power = isPower; probe = -1f }.padding(horizontal = 14.dp, vertical = 6.dp),
                        style = TextStyle(color = if (on) blue else grey, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                    )
                }
            }
        }
        Canvas(
            Modifier.fillMaxWidth().height(230.dp).pointerInput(power) {
                // A finger on the graph moves the point along the line, from 0 V to the right end
                detectDragGestures(
                    onDragStart = { o -> probe = ((o.x - 50.dp.toPx()) / (size.width - 64.dp.toPx())).coerceIn(0f, 1f) },
                ) { change, _ ->
                    probe = ((change.position.x - 50.dp.toPx()) / (size.width - 64.dp.toPx())).coerceIn(0f, 1f)
                    change.consume()
                }
            },
        ) {
            val nc = drawContext.canvas.nativeCanvas
            val l = 50.dp.toPx()
            val r = size.width - 14.dp.toPx()
            val top = 28.dp.toPx()
            val bot = size.height - 36.dp.toPx()
            fun px(v: Double) = l + (r - l) * (v / vMax).toFloat()
            fun py(y: Double) = bot - (bot - top) * (y / yMax).toFloat()
            fun yAt(v: Double) = if (power) v * v / ohms else v / ohms
            val tick = android.graphics.Paint().apply { isAntiAlias = true; color = android.graphics.Color.rgb(107, 112, 121); textSize = 11.sp.toPx() }
            // Grid across and the tick numbers
            tick.textAlign = android.graphics.Paint.Align.RIGHT
            for (k in 0..4) {
                val y = yMax * k / 4.0
                drawLine(Color(0xFFEEF0F3), Offset(l, py(y)), Offset(r, py(y)), 1.dp.toPx())
                nc.drawText(gnum(y), l - 8.dp.toPx(), py(y) + 4.dp.toPx(), tick)
            }
            tick.textAlign = android.graphics.Paint.Align.CENTER
            for (k in 0..4) nc.drawText(gnum(vMax * k / 4.0), px(vMax * k / 4.0), bot + 18.dp.toPx(), tick)
            tick.textAlign = android.graphics.Paint.Align.RIGHT
            nc.drawText(t("Voltage (V)", "ভোল্টেজ (V)"), r, bot + 33.dp.toPx(), tick)
            tick.textAlign = android.graphics.Paint.Align.LEFT
            nc.drawText(if (power) t("P (W)", "P (W)") else t("I (A)", "I (A)"), 4.dp.toPx(), 14.dp.toPx(), tick)
            // The line (or curve) with a soft fill under it
            val path = Path()
            for (n in 0..60) {
                val v = vMax * n / 60.0
                if (n == 0) path.moveTo(px(v), py(yAt(v))) else path.lineTo(px(v), py(yAt(v)))
            }
            val fill = Path()
            fill.addPath(path)
            fill.lineTo(r, bot)
            fill.lineTo(l, bot)
            fill.close()
            drawPath(fill, blue.copy(alpha = 0.07f))
            drawPath(path, blue, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round))
            // The point: the page's numbers, or where the finger is
            val v = if (probe >= 0f) vMax * probe else volts
            val y = yAt(v)
            val dx = px(v)
            val dy = py(y)
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 7f))
            drawLine(blue, Offset(dx, bot), Offset(dx, dy), 1.4.dp.toPx(), pathEffect = dash)
            drawLine(blue, Offset(l, dy), Offset(dx, dy), 1.4.dp.toPx(), pathEffect = dash)
            drawCircle(blue.copy(alpha = 0.18f), 10.dp.toPx(), Offset(dx, dy))
            drawCircle(Color.White, 6.dp.toPx(), Offset(dx, dy))
            drawCircle(blue, 6.dp.toPx(), Offset(dx, dy), style = Stroke(2.8.dp.toPx()))
            // The dark label above the point
            val i = v / ohms
            val head = gnum(v) + " V · " + gnum(i) + " A"
            val sub = gnum(v * i) + t(" W at this point", " W এই বিন্দুতে")
            val hp = android.graphics.Paint().apply { isAntiAlias = true; color = android.graphics.Color.WHITE; textSize = 13.sp.toPx(); isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER }
            val sp2 = android.graphics.Paint().apply { isAntiAlias = true; color = android.graphics.Color.rgb(214, 217, 222); textSize = 11.sp.toPx(); textAlign = android.graphics.Paint.Align.CENTER }
            val bw = Math.max(hp.measureText(head), sp2.measureText(sub)) + 24.dp.toPx()
            val bh = 42.dp.toPx()
            val bx = (dx - bw * 0.7f).coerceIn(l, r - bw)
            val by = if (dy - bh - 16.dp.toPx() > 0f) dy - bh - 16.dp.toPx() else dy + 16.dp.toPx()
            drawRoundRect(ink, Offset(bx, by), Size(bw, bh), CornerRadius(12.dp.toPx()))
            nc.drawText(head, bx + bw / 2f, by + 18.dp.toPx(), hp)
            nc.drawText(sub, bx + bw / 2f, by + 34.dp.toPx(), sp2)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                Triple(if (power) "P = V² ÷ R" else t("Slope = 1 ÷ R", "ঢাল = 1 ÷ R"), if (power) gnum(ohms) + " Ω" else gnum(1.0 / ohms) + " A/V", false),
                Triple(t("Drag on the line", "রেখার ওপর আঙুল টানুন"), t("see any point", "যেকোনো বিন্দু দেখুন"), true),
            ).forEach { (name, value, blueText) ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFFF3F5F8)).padding(horizontal = 14.dp, vertical = 10.dp)) {
                    BasicText(name, maxLines = 1, style = TextStyle(color = grey, fontSize = 12.sp, fontFamily = InterFamily))
                    BasicText(value, maxLines = 1, style = TextStyle(color = if (blueText) blue else ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                }
            }
        }
    }
}
