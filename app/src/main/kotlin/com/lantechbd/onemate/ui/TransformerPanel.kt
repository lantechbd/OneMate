package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.ToolFmt

private fun xnum(d: Double): String = ToolFmt.text(ToolFmt.fromDouble(d, 4))

private val XF_RATINGS = listOf(1.0, 3.0, 5.0, 10.0, 15.0, 25.0, 50.0, 100.0, 150.0, 200.0, 300.0, 500.0, 1000.0, 1500.0, 2000.0, 3000.0, 5000.0, 10000.0)

@Composable
private fun XfInfo(text: String) {
    BasicText(text, style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
}

/**
 * v0.1.245: live circuit of the transformer page. A source on the left feeds the primary, the load sits on the secondary.
 * [vp] and [vs] are the two voltages and [va] the load, all from the boxes of the tool. Ideal transformer: no losses.
 */
@Composable
internal fun XfPanel(vp: Double, vs: Double, va: Double, state: XfState) {
    var on by remember { mutableStateOf(false) }
    var dots by remember { mutableStateOf(0f) }
    var pick by remember { mutableStateOf(0) }
    val valid = !(vp.isNaN() || vs.isNaN() || va.isNaN()) && vp > 0.0 && vs > 0.0 && va > 0.0
    val typeIndex = state.type.coerceIn(0, XF_TYPES.size - 1)
    val type = XF_TYPES[typeIndex]
    val recommended = XF_RATINGS.firstOrNull { it >= va * 1.2 } ?: XF_RATINGS.last()
    val rating = if (state.rating > 0.0 && XF_RATINGS.contains(state.rating)) state.rating else recommended
    val load = if (valid) va / rating else 0.0
    LaunchedEffect(on) {
        if (on) {
            var last = 0L
            while (true) {
                androidx.compose.runtime.withFrameNanos { now ->
                    if (last != 0L) {
                        val dt = (now - last) / 1_000_000_000f
                        dots = (dots + dt * 0.35f) % 1f
                    }
                    last = now
                }
            }
        }
    }
    val amber = GColors.Amber
    val wire = GColors.TextSecondary
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PowerSwitch(on) { on = !on }
            Box(Modifier.weight(1f))
            CapLabel(t("TYPE", "ধরন"))
            DropChip(t(type.en, type.bn), Modifier.weight(2f, fill = false)) { pick = 1 }
            CapLabel(t("RATING", "রেটিং"))
            DropChip(xnum(rating) + " VA") { pick = 2 }
        }
        Box(Modifier.fillMaxWidth().height(150.dp)) {
            Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                val w = size.width
                val h = size.height
                val st = h * 0.025f
                val top = h * 0.3f
                val bottom = h * 0.8f
                val srcX = w * 0.1f
                val coreL = w * 0.34f
                val coreR = w * 0.66f
                val loadX = w * 0.9f
                val midY = (top + bottom) / 2f
                // Wires left and right of the transformer
                drawLine(wire, Offset(srcX, top), Offset(coreL, top), strokeWidth = st, cap = StrokeCap.Round)
                drawLine(wire, Offset(srcX, bottom), Offset(coreL, bottom), strokeWidth = st, cap = StrokeCap.Round)
                drawLine(wire, Offset(coreR, top), Offset(loadX, top), strokeWidth = st, cap = StrokeCap.Round)
                drawLine(wire, Offset(coreR, bottom), Offset(loadX, bottom), strokeWidth = st, cap = StrokeCap.Round)
                drawLine(wire, Offset(srcX, top), Offset(srcX, midY - h * 0.1f), strokeWidth = st, cap = StrokeCap.Round)
                drawLine(wire, Offset(srcX, midY + h * 0.1f), Offset(srcX, bottom), strokeWidth = st, cap = StrokeCap.Round)
                drawLine(wire, Offset(loadX, top), Offset(loadX, midY - h * 0.12f), strokeWidth = st, cap = StrokeCap.Round)
                drawLine(wire, Offset(loadX, midY + h * 0.12f), Offset(loadX, bottom), strokeWidth = st, cap = StrokeCap.Round)
                // AC source: a circle with a sine wave
                drawCircle(amber, h * 0.1f, Offset(srcX, midY), style = Stroke(width = st * 1.4f))
                val sine = Path()
                for (i in 0..20) {
                    val px = srcX - h * 0.07f + h * 0.14f * i / 20f
                    val py = midY - Math.sin(i / 20.0 * Math.PI * 2.0).toFloat() * h * 0.04f
                    if (i == 0) sine.moveTo(px, py) else sine.lineTo(px, py)
                }
                drawPath(sine, amber, style = Stroke(width = st, cap = StrokeCap.Round, join = StrokeJoin.Round))
                // Load: a plain zigzag resistor
                val zig = Path()
                zig.moveTo(loadX, midY - h * 0.12f)
                for (i in 0 until 6) {
                    val py = midY - h * 0.12f + h * 0.24f * (i + 0.5f) / 6f
                    zig.lineTo(loadX + (if (i % 2 == 0) -1f else 1f) * h * 0.04f, py)
                }
                zig.lineTo(loadX, midY + h * 0.12f)
                drawPath(zig, Color(0xFFD9BC8F), style = Stroke(width = st * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                if (on && valid) {
                    // Flowing dots on both sides; the brightness follows the load
                    val glow = (0.35f + 0.65f * load.coerceIn(0.0, 1.0).toFloat())
                    for (side in 0..1) {
                        val x0 = if (side == 0) srcX else coreR
                        val x1 = if (side == 0) coreL else loadX
                        val len = (x1 - x0) * 2f + (bottom - top) * 2f
                        for (i in 0 until 10) {
                            var d = (i / 10f + dots) % 1f * len
                            val pos: Offset
                            if (d < x1 - x0) pos = Offset(x0 + d, top)
                            else { d -= x1 - x0; if (d < bottom - top) pos = Offset(x1, top + d)
                                else { d -= bottom - top; if (d < x1 - x0) pos = Offset(x1 - d, bottom) else { d -= x1 - x0; pos = Offset(x0, bottom - d) } } }
                            drawCircle(amber.copy(alpha = glow), radius = h * 0.016f + h * 0.01f * glow, center = pos)
                        }
                    }
                }
            }
            Box(Modifier.align(Alignment.Center).size(width = 100.dp, height = 84.dp)) {
                XfDrawing(Modifier.fillMaxWidth().height(84.dp), type.look)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            CircuitLabel(if (valid) xnum(vp) + " V" else "—", Modifier.weight(1f))
            CircuitLabel(if (valid) xnum(vp / vs) + " : 1" else "—", Modifier.weight(1f), strong = true)
            CircuitLabel(if (valid) xnum(vs) + " V" else "—", Modifier.weight(1f))
        }
        if (!on) XfInfo(t("It is off. Switch it on to watch the current flow.", "অফ আছে। চালু করলে কারেন্ট চলা দেখা যাবে।"))
        if (valid) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatBox(t("PRIMARY", "প্রাইমারি"), xnum(va / vp) + " A", xnum(vp) + " V", true, Modifier.weight(1f))
                StatBox(t("SECONDARY", "সেকেন্ডারি"), xnum(va / vs) + " A", xnum(vs) + " V", true, Modifier.weight(1f))
                StatBox(t("LOAD", "লোড"), xnum(load * 100.0) + " %", xnum(rating) + " VA", load <= 1.0, Modifier.weight(1f))
            }
            if (va > rating) WarnLine(
                t("the load is above the rating of the part", "লোড পার্টের রেটিংয়ের বেশি"),
                t("a rating of at least ", "কমপক্ষে ") + xnum(recommended) + t(" VA", " VA রেটিং"),
            )
            if (typeIndex == 0 && vs > vp) WarnLine(t("this kind steps the voltage down but the secondary is higher", "এই ধরন ভোল্টেজ কমায়, কিন্তু সেকেন্ডারি বেশি"), t("choose Step-up", "Step-up বেছে নিন"))
            if (typeIndex == 7 && vs < vp) WarnLine(t("this kind steps the voltage up but the secondary is lower", "এই ধরন ভোল্টেজ বাড়ায়, কিন্তু সেকেন্ডারি কম"), t("choose Step-down", "Step-down বেছে নিন"))
            if (XF_CURRENT_KINDS.contains(typeIndex)) WarnLine(
                t("a current transformer must never run with its secondary open: it can make a dangerous high voltage", "কারেন্ট ট্রান্সফরমারের সেকেন্ডারি খোলা রাখা যাবে না: বিপজ্জনক উচ্চ ভোল্টেজ হতে পারে"),
                t("keep the burden connected, or short the secondary before removing it", "বার্ডেন লাগানো রাখুন, খোলার আগে সেকেন্ডারি শর্ট করুন"),
            )
            if (XF_NO_ISOLATION.contains(typeIndex)) XfInfo(t("No isolation: input and output share one winding, so a touch can still shock.", "আইসোলেশন নেই: ইনপুট ও আউটপুট একই কয়েল ভাগ করে, তাই ছুঁলে শক লাগতে পারে।"))
            if (XF_HIGH_FREQ.contains(typeIndex)) XfInfo(t("Made for high frequency, not for 50/60 Hz mains.", "উচ্চ ফ্রিকোয়েন্সির জন্য, ৫০/৬০ Hz মেইনসের জন্য নয়।"))
            if (vp > 50.0 || vs > 50.0) XfInfo(t("Above 50 V is dangerous to touch: only a qualified person should wire it.", "৫০ V-এর বেশি ছুঁলে বিপজ্জনক: শুধু দক্ষ ব্যক্তি তার লাগাবেন।"))
            XfInfo(t("Ideal transformer: a real one loses a little and draws a bit more.", "আদর্শ ট্রান্সফরমার: আসল ট্রান্সফরমারে সামান্য লস হয়, একটু বেশি কারেন্ট টানে।"))
        }
    }
    if (pick == 1) {
        PickDialog(
            t("Transformer type", "ট্রান্সফরমারের ধরন"), null, XF_TYPES.size, typeIndex,
            { state.type = it; pick = 0 }, { pick = 0 },
            header = { i -> if (i == 0 || XF_TYPES[i].cat != XF_TYPES[i - 1].cat) xfCatName(XF_TYPES[i].cat) else null },
        ) { i ->
            val item = XF_TYPES[i]
            XfDrawing(Modifier.size(width = 46.dp, height = 30.dp), item.look)
            PickText(t(item.en, item.bn), t(item.noteEn, item.noteBn))
        }
    }
    if (pick == 2) {
        PickDialog(
            t("Rating", "রেটিং"), null, XF_RATINGS.size, XF_RATINGS.indexOf(rating).coerceAtLeast(0),
            { state.rating = XF_RATINGS[it]; pick = 0 }, { pick = 0 },
        ) { i ->
            PickText(xnum(XF_RATINGS[i]) + " VA", if (XF_RATINGS[i] == recommended) t("suits this load", "এই লোডে উপযুক্ত") else "")
        }
    }
}
