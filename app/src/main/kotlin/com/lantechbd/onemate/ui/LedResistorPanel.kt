package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.Electronics
import com.lantechbd.onemate.engine.ToolFmt

/** One LED colour chip of the LED resistor tool: names and the typical forward voltage. */
private class LedColor(val en: String, val bn: String, val volts: String, val color: Long)

private val LED_COLORS = listOf(
    LedColor("Red", "লাল", "2", 0xFFFF4A3D),
    LedColor("Green", "সবুজ", "2.2", 0xFF33D17A),
    LedColor("Blue", "নীল", "3.2", 0xFF4AA3FF),
    LedColor("White", "সাদা", "3.2", 0xFFF2F2F2),
)

/** A number as short text for the LED panel. */
private fun numText(d: Double): String = ToolFmt.text(ToolFmt.fromDouble(d, 4))

private val SUPPLIES = listOf("3.3", "5", "9", "12", "24")
private val CURRENTS = listOf("5", "10", "20", "30")

/** The nearest E24 value to [ohms] with the standard value just below and just above it: (below, nearest, above). */
internal fun e24Neighbours(ohms: Double): Triple<Double, Double, Double> {
    val near = ResistorMath.nearest(ohms, 5.0, 2)
    // Step one E24 position down and up by looking for the next distinct standard value
    val below = ResistorMath.nearest(near * 0.93, 5.0, 2).let { if (it < near) it else ResistorMath.nearest(near * 0.88, 5.0, 2) }
    val above = ResistorMath.nearest(near * 1.07, 5.0, 2).let { if (it > near) it else ResistorMath.nearest(near * 1.12, 5.0, 2) }
    return Triple(below, near, above)
}

/** One quick-pick chip: lit when it matches what is typed. */
@Composable
private fun QuickChip(text: String, lit: Boolean, dot: Color? = null, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(10.dp))
            .background(if (lit) GColors.Amber else GColors.SurfaceHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (dot != null) Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(dot))
        BasicText(text, style = TextStyle(color = if (lit) GColors.Ink else GColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
    }
}

@Composable
private fun ChipRow(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BasicText(title, style = TextStyle(color = GColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, fontFamily = InterFamily))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), content = { content() })
    }
}

/**
 * Quick choices above the LED resistor boxes: supply volts, LED colour and current.
 * [texts] are the three boxes (supply V, LED V, LED mA); [onSet] writes a box.
 */
@Composable
internal fun LedQuickPicks(texts: List<String>, onSet: (Int, String) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(GColors.Surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ChipRow(t("SUPPLY · V", "সাপ্লাই · ভোল্ট")) {
            SUPPLIES.forEach { s -> QuickChip(s, texts.getOrNull(0)?.trim() == s) { onSet(0, s) } }
        }
        ChipRow(t("LED COLOUR", "LED-র রং")) {
            LED_COLORS.forEach { c -> QuickChip(t(c.en, c.bn) + " " + c.volts, texts.getOrNull(1)?.trim() == c.volts, Color(c.color)) { onSet(1, c.volts) } }
        }
        ChipRow(t("CURRENT · mA", "কারেন্ট · mA")) {
            CURRENTS.forEach { c -> QuickChip(c, texts.getOrNull(2)?.trim() == c) { onSet(2, c) } }
        }
    }
}

private fun DrawScope.arrowHead(tip: Offset, color: Color, size: Float) {
    val p = Path()
    p.moveTo(tip.x - size, tip.y - size * 0.8f)
    p.lineTo(tip.x, tip.y)
    p.lineTo(tip.x - size, tip.y + size * 0.8f)
    drawPath(p, color, style = Stroke(width = size * 0.35f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** The circuit: battery, resistor with its colour bands, LED, and the current arrow. */
@Composable
private fun LedCircuit(ledColor: Color, bands: List<ResistorMath.Band>?) {
    val wire = GColors.TextSecondary
    val amber = GColors.Amber
    Canvas(Modifier.fillMaxWidth().height(120.dp)) {
        val w = size.width
        val h = size.height
        val left = w * 0.1f
        val right = w * 0.9f
        val top = h * 0.24f
        val bottom = h * 0.84f
        val stroke = h * 0.03f
        // Wires: top run is broken by the resistor, left side by the battery, right side by the LED
        val rLeft = w * 0.32f
        val rRight = w * 0.68f
        val midY = (top + bottom) / 2f
        drawLine(wire, Offset(left, top), Offset(rLeft, top), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(wire, Offset(rRight, top), Offset(right, top), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(wire, Offset(left, bottom), Offset(right, bottom), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(wire, Offset(left, top), Offset(left, midY - h * 0.12f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(wire, Offset(left, midY + h * 0.12f), Offset(left, bottom), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(wire, Offset(right, top), Offset(right, midY - h * 0.14f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(wire, Offset(right, midY + h * 0.14f), Offset(right, bottom), strokeWidth = stroke, cap = StrokeCap.Round)
        // Battery: long and short plates
        drawLine(amber, Offset(left - w * 0.035f, midY - h * 0.12f), Offset(left + w * 0.035f, midY - h * 0.12f), strokeWidth = stroke * 1.6f, cap = StrokeCap.Round)
        drawLine(amber, Offset(left - w * 0.02f, midY - h * 0.04f), Offset(left + w * 0.02f, midY - h * 0.04f), strokeWidth = stroke * 1.6f, cap = StrokeCap.Round)
        drawLine(amber, Offset(left - w * 0.035f, midY + h * 0.04f), Offset(left + w * 0.035f, midY + h * 0.04f), strokeWidth = stroke * 1.6f, cap = StrokeCap.Round)
        drawLine(amber, Offset(left - w * 0.02f, midY + h * 0.12f), Offset(left + w * 0.02f, midY + h * 0.12f), strokeWidth = stroke * 1.6f, cap = StrokeCap.Round)
        // Resistor body with the colour bands
        val bodyTop = top - h * 0.14f
        val bodyH = h * 0.28f
        val bodyW = rRight - rLeft
        drawRoundRect(Color(0xFFD9BC8F), Offset(rLeft, bodyTop), Size(bodyW, bodyH), CornerRadius(bodyH * 0.35f))
        if (bands != null) {
            val xs = if (bands.size >= 4) listOf(0.14f, 0.28f, 0.42f, 0.78f) else listOf(0.16f, 0.32f, 0.48f)
            bands.take(xs.size).forEachIndexed { i, band ->
                drawRect(band.color, Offset(rLeft + bodyW * xs[i], bodyTop), Size(bodyW * 0.075f, bodyH))
            }
        }
        // LED: glow, triangle and bar
        val ledX = right
        drawCircle(ledColor.copy(alpha = 0.22f), radius = h * 0.26f, center = Offset(ledX, midY))
        val tri = Path()
        tri.moveTo(ledX - h * 0.1f, midY - h * 0.14f)
        tri.lineTo(ledX - h * 0.1f, midY + h * 0.14f)
        tri.lineTo(ledX + h * 0.1f, midY)
        tri.close()
        drawPath(tri, ledColor)
        drawLine(ledColor, Offset(ledX + h * 0.1f, midY - h * 0.14f), Offset(ledX + h * 0.1f, midY + h * 0.14f), strokeWidth = stroke * 1.6f, cap = StrokeCap.Round)
        // Current arrow along the bottom wire
        drawLine(amber, Offset(w * 0.4f, bottom), Offset(w * 0.58f, bottom), strokeWidth = stroke * 1.4f, cap = StrokeCap.Round)
        arrowHead(Offset(w * 0.6f, bottom), amber, h * 0.07f)
    }
}

/** Small label under a part of the circuit. */
@Composable
private fun CircuitLabel(text: String, modifier: Modifier, strong: Boolean = false) {
    BasicText(
        text, modifier = modifier, maxLines = 2,
        style = TextStyle(
            color = if (strong) GColors.AmberText else GColors.TextSecondary, fontSize = if (strong) 14.sp else 12.sp,
            fontWeight = if (strong) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.Center, fontFamily = InterFamily,
        ),
    )
}

@Composable
private fun StatBox(name: String, value: String, note: String, good: Boolean, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(GColors.Background).padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        BasicText(name, maxLines = 1, style = TextStyle(color = GColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, fontFamily = InterFamily))
        BasicText(value, maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
        BasicText(note, maxLines = 1, style = TextStyle(color = if (good) GColors.Receive else GColors.Give, fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
    }
}

/** One of three standard resistors to choose from, with what it would do. */
@Composable
private fun PickRow(ohms: Double, supply: Double, ledV: Double, wantMa: Double, best: Boolean) {
    val amps = (supply - ledV) / ohms
    val ma = amps * 1000.0
    val hot = ma > wantMa * 1.02
    val bands = ResistorMath.bands(ohms, 4, 5.0)
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(if (best) GColors.SurfaceHigh else GColors.Background).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Canvas(Modifier.size(width = 64.dp, height = 22.dp)) {
            val w = size.width; val h = size.height
            drawLine(Color(0xFF8E9299), Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = h * 0.12f, cap = StrokeCap.Round)
            drawRoundRect(Color(0xFFD9BC8F), Offset(w * 0.18f, h * 0.1f), Size(w * 0.64f, h * 0.8f), CornerRadius(h * 0.3f))
            if (bands != null) {
                val xs = listOf(0.28f, 0.42f, 0.56f, 0.7f)
                bands.take(4).forEachIndexed { i, b -> drawRect(b.color, Offset(w * xs[i], h * 0.1f), Size(w * 0.05f, h * 0.8f)) }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            BasicText(Electronics.ohmText(ohms), style = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
            BasicText(
                numText(ma) + " mA" + (if (hot) t(" · over the wanted current", " · চাওয়া কারেন্টের বেশি") else t(" · safe", " · নিরাপদ")),
                style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily),
            )
        }
        val tag = if (best) t("Best", "সেরা") else if (hot) t("Hot", "গরম") else t("Dimmer", "একটু ম্লান")
        val tagColor = if (hot) GColors.Give else GColors.Receive
        BasicText(tag, style = TextStyle(color = tagColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
    }
}

/**
 * The visual part of the LED resistor tool: circuit, the standard resistor to use with its colour bands,
 * power, real current, and a comparison of the three nearest standard values.
 */
@Composable
internal fun LedResistorPanel(supply: Double, ledV: Double, mA: Double) {
    if (supply.isNaN() || ledV.isNaN() || mA.isNaN() || supply <= ledV || mA <= 0.0) return
    val drop = supply - ledV
    val exact = drop / (mA / 1000.0)
    val (below, near, above) = e24Neighbours(exact)
    if (near.isNaN()) return
    val realMa = drop / near * 1000.0
    val watts = drop * realMa / 1000.0
    val rating = LEAD_WATTS.firstOrNull { it >= watts * 1.5 } ?: LEAD_WATTS.last()
    val bands = ResistorMath.bands(near, 4, 5.0)
    val ledColor = when {
        ledV < 2.1 -> Color(0xFFFF4A3D)
        ledV < 2.6 -> Color(0xFF33D17A)
        else -> Color(0xFF4AA3FF)
    }
    val safe = realMa <= mA * 1.02
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LedCircuit(ledColor, bands)
        Row(Modifier.fillMaxWidth()) {
            CircuitLabel(numText(supply) + " V", Modifier.weight(1f))
            CircuitLabel(Electronics.ohmText(near) + "\n" + numText(drop) + " V " + t("drop", "পড়ে"), Modifier.weight(1.4f), strong = true)
            CircuitLabel("LED " + numText(ledV) + " V\n" + numText(realMa) + " mA", Modifier.weight(1f))
        }
        BasicText(
            t("Exact ", "হিসাব ") + Electronics.ohmText(exact) + t(" → nearest standard (E24) ", " → কাছের স্ট্যান্ডার্ড (E24) ") + Electronics.ohmText(near),
            style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatBox(t("POWER", "ক্ষমতা"), numText(watts) + " W", t("use ", "নিন ") + wattText(rating), true, Modifier.weight(1f))
            StatBox(t("ACTUAL", "আসল কারেন্ট"), numText(realMa) + " mA", if (safe) t("safe ✓", "নিরাপদ ✓") else t("over the wanted", "বেশি"), safe, Modifier.weight(1f))
            StatBox(t("TOLERANCE", "টলারেন্স"), "±5 %", t("gold band", "সোনালি দাগ"), true, Modifier.weight(1f))
        }
        BasicText(t("PICK A RESISTOR", "কোনটা নেবেন"), modifier = Modifier.padding(top = 2.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, fontFamily = InterFamily))
        PickRow(near, supply, ledV, mA, best = true)
        if (above > near) PickRow(above, supply, ledV, mA, best = false)
        if (below < near && below > 0.0) PickRow(below, supply, ledV, mA, best = false)
    }
}
