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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
private fun LedCircuit(ledColor: Color, on: Boolean, level: Float, phase: Float) {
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
        // LED: glow, triangle and bar
        val ledX = right
        // The glow follows the current: dark when the switch is off
        if (on) {
            drawCircle(ledColor.copy(alpha = 0.10f + 0.30f * level), radius = h * (0.20f + 0.14f * level), center = Offset(ledX, midY))
            drawCircle(ledColor.copy(alpha = 0.06f + 0.14f * level), radius = h * (0.32f + 0.18f * level), center = Offset(ledX, midY))
        }
        val tri = Path()
        tri.moveTo(ledX - h * 0.1f, midY - h * 0.14f)
        tri.lineTo(ledX - h * 0.1f, midY + h * 0.14f)
        tri.lineTo(ledX + h * 0.1f, midY)
        tri.close()
        drawPath(tri, ledColor)
        drawLine(ledColor, Offset(ledX + h * 0.1f, midY - h * 0.14f), Offset(ledX + h * 0.1f, midY + h * 0.14f), strokeWidth = stroke * 1.6f, cap = StrokeCap.Round)
        if (on) {
            // Flowing dots around the loop: the speed follows the current, [phase] is kept by the caller
            val loop = (right - left) * 2f + (bottom - top) * 2f
            val dots = 18
            for (i in 0 until dots) {
                var d = ((i.toFloat() / dots) + phase) % 1f * loop
                val pos: Offset
                if (d < right - left) pos = Offset(left + d, top)
                else { d -= right - left; if (d < bottom - top) pos = Offset(right, top + d)
                    else { d -= bottom - top; if (d < right - left) pos = Offset(right - d, bottom) else { d -= right - left; pos = Offset(left, bottom - d) } } }
                drawCircle(amber.copy(alpha = 0.35f + 0.65f * level), radius = h * 0.018f + h * 0.012f * level, center = pos)
            }
        } else {
            // Current arrow along the bottom wire
            drawLine(amber.copy(alpha = 0.4f), Offset(w * 0.4f, bottom), Offset(w * 0.58f, bottom), strokeWidth = stroke * 1.4f, cap = StrokeCap.Round)
            arrowHead(Offset(w * 0.6f, bottom), amber.copy(alpha = 0.4f), h * 0.07f)
        }
    }
}

/** Small label under a part of the circuit. */
@Composable
internal fun CircuitLabel(text: String, modifier: Modifier, strong: Boolean = false) {
    BasicText(
        text, modifier = modifier, maxLines = 2,
        style = TextStyle(
            color = if (strong) GColors.AmberText else GColors.TextSecondary, fontSize = if (strong) 14.sp else 12.sp,
            fontWeight = if (strong) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.Center, fontFamily = InterFamily,
        ),
    )
}

@Composable
internal fun StatBox(name: String, value: String, note: String, good: Boolean, modifier: Modifier) {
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

/** A red warning line: what is wrong and what is needed. */
@Composable
internal fun WarnLine(wrong: String, need: String) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x22E5645A)).padding(horizontal = 10.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        BasicText(t("Something is wrong: ", "ভুল হচ্ছে: ") + wrong, style = TextStyle(color = Color(0xFFE5645A), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
        BasicText(t("Needed: ", "দরকার: ") + need, style = TextStyle(color = GColors.TextPrimary, fontSize = 12.sp, fontFamily = InterFamily))
    }
}

/** The On / Off switch of the live circuit. */
@Composable
internal fun PowerSwitch(on: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(20.dp)).background(if (on) GColors.Amber else GColors.Background).clickable(onClick = onToggle).padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(if (on) GColors.Ink else GColors.TextSecondary))
        BasicText(if (on) t("ON", "অন") else t("OFF", "অফ"), style = TextStyle(color = if (on) GColors.Ink else GColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
    }
}

/**
 * The visual part of the LED resistor tool: a live circuit with an On / Off switch, the resistor in the look of the chosen
 * type and power rating, readouts that follow the three boxes, warnings, and a comparison of the three nearest standard values.
 */
@Composable
internal fun LedResistorPanel(supply: Double, ledV: Double, mA: Double, state: ResistorState) {
    var on by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf(0f) }
    var pick by remember { mutableStateOf(0) }
    val ready = !(supply.isNaN() || ledV.isNaN() || mA.isNaN())
    val valid = ready && supply > ledV && mA > 0.0
    val type = RES_TYPES[state.type.coerceIn(0, RES_TYPES.size - 1)]
    val wattList = wattsFor(type)
    val drop = if (valid) supply - ledV else 0.0
    val exact = if (valid) drop / (mA / 1000.0) else Double.NaN
    val trio = if (valid) e24Neighbours(exact) else Triple(Double.NaN, Double.NaN, Double.NaN)
    val (below, near, above) = trio
    val realMa = if (valid && !near.isNaN()) drop / near * 1000.0 else 0.0
    val watts = drop * realMa / 1000.0
    val recommended = wattList.firstOrNull { it >= watts * 1.5 } ?: wattList.last()
    val watt = if (state.watt > 0.0 && wattList.contains(state.watt)) state.watt else recommended
    val level = if (valid && mA > 0.0) (realMa / (mA * 1.5)).toFloat().coerceIn(0.05f, 1f) else 0f
    // The dots run faster with more current; the phase is added up frame by frame so a change never makes a jump
    LaunchedEffect(on, level) {
        if (on) {
            var last = 0L
            while (true) {
                androidx.compose.runtime.withFrameNanos { now ->
                    if (last != 0L) phase = (phase + (now - last) / 1_000_000_000f * (0.08f + 0.5f * level)) % 1f
                    last = now
                }
            }
        }
    }
    val ledColor = when {
        ledV < 2.1 -> Color(0xFFFF4A3D)
        ledV < 2.6 -> Color(0xFF33D17A)
        else -> Color(0xFF4AA3FF)
    }
    val banded = type.look == 0 || type.look == 3
    val bands = if (valid && banded && !near.isNaN()) ResistorMath.bands(near, 4, 5.0) else null
    val live = on && valid
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PowerSwitch(on) { on = !on }
            Box(Modifier.weight(1f))
            CapLabel(t("TYPE", "ধরন"))
            DropChip(t(type.en, type.bn), Modifier.weight(2f, fill = false)) { pick = 1 }
            CapLabel(t("WATT", "ওয়াট"))
            DropChip(wattText(watt)) { pick = 2 }
        }
        Box(Modifier.fillMaxWidth().height(120.dp)) {
            LedCircuit(ledColor, live, level, phase)
            // The chosen resistor sits in the gap of the top wire; a bigger rating is drawn a little bigger
            val scale = 0.30f + 0.12f * (wattList.indexOf(watt).coerceAtLeast(0).toFloat() / (wattList.size - 1).coerceAtLeast(1))
            ResistorDrawing(Modifier.align(Alignment.TopCenter).padding(top = 12.dp).fillMaxWidth(scale).height(34.dp), type, bands, 4)
        }
        if (!on) {
            BasicText(t("It is off. Write all the values first, then switch it on.", "অফ আছে: আগে সব মান লিখুন, তারপর অন করুন"), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
        }
        Row(Modifier.fillMaxWidth()) {
            CircuitLabel(if (ready) numText(supply) + " V" else "—", Modifier.weight(1f))
            CircuitLabel((if (live && !near.isNaN()) Electronics.ohmText(near) + "\n" + numText(drop) + " V " + t("drop", "পড়ে") else "—"), Modifier.weight(1.4f), strong = true)
            CircuitLabel("LED " + (if (ready) numText(ledV) + " V" else "—") + "\n" + (if (live) numText(realMa) + " mA" else "—"), Modifier.weight(1f))
        }
        if (live && !near.isNaN()) {
            BasicText(
                t("Exact ", "হিসাব ") + Electronics.ohmText(exact) + t(" → nearest standard (E24) ", " → কাছের স্ট্যান্ডার্ড (E24) ") + Electronics.ohmText(near),
                style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily),
            )
            val safe = realMa <= mA * 1.02
            // About 1 lm at 20 mA for a common 5 mm LED; the light follows the current
            val lumens = realMa / 20.0
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatBox(t("POWER", "ক্ষমতা"), numText(watts * 1000.0) + " mW", t("load ", "লোড ") + numText(watts / watt * 100.0) + "%", watts <= watt, Modifier.weight(1f))
                StatBox(t("ACTUAL", "আসল কারেন্ট"), numText(realMa) + " mA", if (safe) t("safe ✓", "নিরাপদ ✓") else t("over the wanted", "বেশি"), safe, Modifier.weight(1f))
                StatBox(t("LIGHT", "আলো"), "≈ " + numText(lumens) + " lm", t("approx.", "আনুমানিক"), true, Modifier.weight(1f))
            }
        }
        // Warnings: what is wrong and what is needed
        if (ready && supply <= ledV) {
            WarnLine(
                t("the supply is not higher than the LED voltage", "সাপ্লাই ভোল্ট LED-র ভোল্টের বেশি নয়"),
                t("a supply above ", "সাপ্লাই হতে হবে ") + numText(ledV) + t(" V", " V-এর বেশি"),
            )
        }
        if (live && !near.isNaN()) {
            if (realMa > mA * 1.02) {
                WarnLine(
                    t("the current is above the wanted ", "কারেন্ট চাওয়ার বেশি ") + "(" + numText(realMa) + " mA)",
                    t("a resistor of ", "রেজিস্টার ") + Electronics.ohmText(exact) + t(" or more, next standard ", " বা তার বেশি, পরের স্ট্যান্ডার্ড ") + Electronics.ohmText(above),
                )
            }
            if (watts > watt) {
                WarnLine(t("the resistor gets too hot at ", "এই ওয়াটে রেজিস্টার গরম হবে: ") + wattText(watt), t("at least ", "কমপক্ষে ") + wattText(recommended))
            }
            if (type.group == 2) {
                WarnLine(t("this part is not a fixed series resistor", "এটা সিরিজে বসানোর স্থির রেজিস্টার নয়"), t("choose a fixed type like Carbon film or Metal film", "কার্বন ফিল্ম বা মেটাল ফিল্মের মতো স্থির ধরন নিন"))
            }
            if (type.group == 1) {
                WarnLine(t("an adjustable part must be set first", "বদলানো যায় এমন পার্ট আগে সেট করতে হবে"), t("set it to ", "সেট করুন ") + Electronics.ohmText(exact))
            }
            if (type.look == 5) {
                WarnLine(t("a shunt has far too low ohms for an LED", "শান্টের রোধ LED-র জন্য অনেক কম"), t("use a fixed resistor of ", "স্থির রেজিস্টার নিন ") + Electronics.ohmText(near))
            }
            if (type.look == 2 && supply > 75.0) {
                WarnLine(t("an SMD chip takes only about 75 V", "এসএমডি চিপ মাত্র প্রায় ৭৫ ভোল্ট সহে"), t("a leaded or high-voltage type", "তার-পা বা হাই-ভোল্টেজ ধরন"))
            }
        }
        if (live && !near.isNaN()) {
            BasicText(t("PICK A RESISTOR", "কোনটা নেবেন"), modifier = Modifier.padding(top = 2.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, fontFamily = InterFamily))
            PickRow(near, supply, ledV, mA, best = true)
            if (above > near) PickRow(above, supply, ledV, mA, best = false)
            if (below < near && below > 0.0) PickRow(below, supply, ledV, mA, best = false)
        }
    }
    if (pick == 1) {
        PickDialog(
            t("Resistor type", "রেজিস্টারের ধরন"), null, RES_TYPES.size, state.type.coerceIn(0, RES_TYPES.size - 1), { state.type = it; pick = 0 }, { pick = 0 },
            header = { i -> if (i == 0 || RES_TYPES[i].cat != RES_TYPES[i - 1].cat) resCatName(RES_TYPES[i].cat) else null },
        ) { i ->
            val item = RES_TYPES[i]
            ResistorDrawing(Modifier.size(width = 46.dp, height = 20.dp), item, null, 4)
            PickText(t(item.en, item.bn), t(item.noteEn, item.noteBn))
        }
    }
    if (pick == 2) {
        WattDialog(type, null, wattList, watt, recommended, watts, { state.watt = it; pick = 0 }, { pick = 0 })
    }
}
