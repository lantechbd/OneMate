package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.CircuitLab
import com.lantechbd.onemate.engine.LabInput
import com.lantechbd.onemate.engine.ToolFmt

private fun fm(d: Double): String = ToolFmt.text(ToolFmt.fromDouble(d, 4))

/**
 * v0.1.247: the page's own part inside the Circuit Lab. [key] names its block ("" when the part is not in the chain),
 * [value] replaces the block's value when it is a real number, [absent] tells that the part has no place in the chain.
 */
internal class LabOwn(val key: String, val value: Double, val absent: Boolean = false)

private class Opt(val label: String, val a: Double, val b: Double = 0.0)

/** The blocks that can be tapped, in this order: transformer, fuse, bridge, capacitor, inductor, resistor, relay, lamp. */
private val LAB_KEYS = listOf("xf", "fuse", "br", "cap", "ind", "res", "relay", "lamp")

private val LAB_OPTS: List<List<Opt>> = listOf(
    listOf(6.0, 9.0, 12.0, 15.0, 18.0, 24.0).map { Opt(it.toInt().toString() + " V", it) },
    listOf(Opt("0.5 A", 0.5), Opt("1 A", 1.0), Opt("2 A", 2.0)),
    listOf(Opt("Silicon", 1.4), Opt("Schottky", 0.8)),
    listOf(100.0, 470.0, 1000.0, 2200.0, 4700.0, 10000.0).map { Opt(it.toInt().toString() + " µF", it) },
    listOf(Opt("1 mH", 1.0), Opt("4.7 mH", 4.7), Opt("10 mH", 10.0), Opt("47 mH", 47.0), Opt("100 mH", 100.0)),
    listOf(Opt("1 Ω", 1.0), Opt("4.7 Ω", 4.7), Opt("10 Ω", 10.0), Opt("22 Ω", 22.0), Opt("47 Ω", 47.0), Opt("100 Ω", 100.0)),
    listOf(Opt("5 A", 5.0), Opt("10 A", 10.0), Opt("16 A", 16.0)),
    listOf(Opt("12 V 5 W", 12.0, 5.0), Opt("12 V 10 W", 12.0, 10.0), Opt("12 V 21 W", 12.0, 21.0), Opt("6 V 3 W", 6.0, 3.0)),
)

/** The unit written after a value that comes from the page's own box. */
private val LAB_UNITS = listOf(" V", " A", " V", " µF", " mH", " Ω", " A", "")

/** A numbered heading of a section of a component page. */
@Composable
internal fun SectionHead(number: String, title: String) {
    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(22.dp).clip(RoundedCornerShape(11.dp)).background(GColors.Amber), contentAlignment = Alignment.Center) {
            BasicText(number, style = TextStyle(color = GColors.Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
        }
        BasicText(title, style = TextStyle(color = GColors.AmberText, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
    }
}

/** The small picture of one part inside its block. */
private fun DrawScope.drawLabSymbol(kind: String, glow: Float, amber: Color, metal: Color) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val sw = h * 0.08f
    when (kind) {
        "ac" -> {
            drawCircle(amber, h * 0.38f, Offset(cx, cy), style = Stroke(sw))
            val p = Path()
            val s = h * 0.24f
            for (i in 0..20) {
                val x = cx - s + 2f * s * i / 20f
                val y = cy - Math.sin(Math.PI * 2.0 * i / 20.0).toFloat() * h * 0.12f
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            drawPath(p, amber, style = Stroke(sw * 0.8f, cap = StrokeCap.Round))
        }
        "fuse" -> {
            drawLine(metal, Offset(cx - w * 0.3f, cy), Offset(cx + w * 0.3f, cy), sw, StrokeCap.Round)
            drawRoundRect(metal, Offset(cx - w * 0.17f, cy - h * 0.16f), Size(w * 0.34f, h * 0.32f), CornerRadius(h * 0.06f), style = Stroke(sw))
        }
        "xf" -> {
            val r = h * 0.1f
            for (k in -1..1) {
                drawCircle(amber, r, Offset(cx - w * 0.17f, cy + k * 2f * r), style = Stroke(sw * 0.8f))
                drawCircle(amber, r, Offset(cx + w * 0.17f, cy + k * 2f * r), style = Stroke(sw * 0.8f))
            }
            drawLine(metal, Offset(cx - w * 0.03f, cy - h * 0.38f), Offset(cx - w * 0.03f, cy + h * 0.38f), sw * 0.7f)
            drawLine(metal, Offset(cx + w * 0.03f, cy - h * 0.38f), Offset(cx + w * 0.03f, cy + h * 0.38f), sw * 0.7f)
        }
        "br" -> {
            val p = Path()
            p.moveTo(cx, cy - h * 0.38f)
            p.lineTo(cx + h * 0.38f, cy)
            p.lineTo(cx, cy + h * 0.38f)
            p.lineTo(cx - h * 0.38f, cy)
            p.close()
            drawPath(p, amber, style = Stroke(sw))
        }
        "cap" -> {
            drawLine(metal, Offset(cx - w * 0.3f, cy), Offset(cx - w * 0.05f, cy), sw, StrokeCap.Round)
            drawLine(metal, Offset(cx + w * 0.05f, cy), Offset(cx + w * 0.3f, cy), sw, StrokeCap.Round)
            drawLine(metal, Offset(cx - w * 0.05f, cy - h * 0.32f), Offset(cx - w * 0.05f, cy + h * 0.32f), sw * 1.6f, StrokeCap.Round)
            drawLine(metal, Offset(cx + w * 0.05f, cy - h * 0.32f), Offset(cx + w * 0.05f, cy + h * 0.32f), sw * 1.6f, StrokeCap.Round)
        }
        "ind" -> {
            val r = h * 0.12f
            val x0 = cx - 2f * r * 2f
            for (i in 0 until 4) {
                drawArc(amber, 180f, 180f, false, Offset(x0 + i * 2f * r, cy - r), Size(2f * r, 2f * r), style = Stroke(sw))
            }
        }
        "res" -> {
            val p = Path()
            val x0 = cx - w * 0.3f
            val x1 = cx + w * 0.3f
            p.moveTo(x0, cy)
            for (i in 0 until 6) {
                val x = x0 + (x1 - x0) * (i + 0.5f) / 6f
                p.lineTo(x, cy + (if (i % 2 == 0) -h * 0.2f else h * 0.2f))
            }
            p.lineTo(x1, cy)
            drawPath(p, amber, style = Stroke(sw, cap = StrokeCap.Round))
        }
        "relay" -> {
            drawRoundRect(metal, Offset(cx - w * 0.28f, cy - h * 0.32f), Size(w * 0.56f, h * 0.64f), CornerRadius(h * 0.08f), style = Stroke(sw * 0.8f))
            val p = Path()
            p.moveTo(cx - w * 0.12f, cy - h * 0.2f)
            p.lineTo(cx - w * 0.04f, cy - h * 0.07f)
            p.lineTo(cx - w * 0.12f, cy + h * 0.05f)
            p.lineTo(cx - w * 0.04f, cy + h * 0.2f)
            drawPath(p, amber, style = Stroke(sw * 0.8f, cap = StrokeCap.Round))
            drawLine(metal, Offset(cx + w * 0.1f, cy + h * 0.2f), Offset(cx + w * 0.1f, cy - h * 0.2f), sw * 0.8f, StrokeCap.Round)
            drawLine(metal, Offset(cx + w * 0.1f, cy - h * 0.2f), Offset(cx + w * 0.2f, cy - h * 0.24f), sw * 0.8f, StrokeCap.Round)
        }
        "lamp" -> {
            val gold = Color(0xFFFFD24A)
            if (glow > 0f) drawCircle(gold.copy(alpha = 0.18f + 0.3f * glow.coerceAtMost(1f)), h * 0.62f, Offset(cx, cy))
            drawCircle(gold.copy(alpha = 0.2f + 0.45f * glow.coerceAtMost(1f)), h * 0.34f, Offset(cx, cy))
            drawCircle(gold, h * 0.34f, Offset(cx, cy), style = Stroke(sw))
            val d = h * 0.19f
            drawLine(gold, Offset(cx - d, cy - d), Offset(cx + d, cy + d), sw * 0.8f, StrokeCap.Round)
            drawLine(gold, Offset(cx - d, cy + d), Offset(cx + d, cy - d), sw * 0.8f, StrokeCap.Round)
        }
    }
}

/** One block of the circuit: its picture, its name and its value. A tap changes the value when [onClick] is given. */
@Composable
private fun LabBlock(kind: String, name: String, value: String, selected: Boolean, glow: Float, onClick: (() -> Unit)?, modifier: Modifier) {
    val shape = RoundedCornerShape(10.dp)
    val amber = GColors.Amber
    val metal = GColors.TextPrimary
    Column(
        modifier.clip(shape)
            .background(if (selected) amber.copy(alpha = 0.14f) else GColors.Background)
            .border(if (selected) 2.dp else 1.dp, if (selected) amber else GColors.TextSecondary.copy(alpha = 0.3f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.fillMaxWidth().height(34.dp)) { drawLabSymbol(kind, glow, amber, metal) }
        BasicText(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = GColors.TextSecondary, fontSize = 9.sp, fontFamily = InterFamily))
        BasicText(value, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = GColors.AmberText, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
    }
}

/** A short wire between two blocks with a dot of current running along it. */
@Composable
private fun LabWire(phase: Float, reverse: Boolean, modifier: Modifier) {
    val wire = GColors.TextSecondary
    val dot = GColors.Amber
    Canvas(modifier) {
        val y = size.height / 2f
        drawLine(wire, Offset(0f, y), Offset(size.width, y), 2.dp.toPx(), StrokeCap.Round)
        val p = if (reverse) 1f - phase else phase
        drawCircle(dot, 2.6.dp.toPx(), Offset(size.width * p, y))
    }
}

/** The wire that goes down from the end of the first row to the start of the second row. */
@Composable
private fun LabDrop(phase: Float, modifier: Modifier) {
    val wire = GColors.TextSecondary
    val dot = GColors.Amber
    Canvas(modifier) {
        val gap = 10.dp.toPx()
        val block = (size.width - 4f * gap) / 5f
        val x = size.width - block / 2f
        drawLine(wire, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx(), StrokeCap.Round)
        drawCircle(dot, 2.6.dp.toPx(), Offset(x, size.height * phase))
    }
}

/**
 * v0.1.247: the standard chain of every component page. The page's own part sits in it with the page's own value;
 * a tap on any other block moves it to its next typical value. Below the chain: output, load of each part and warnings.
 */
@Composable
internal fun LabPanel(own: LabOwn) {
    val pick = remember { mutableStateListOf(2, 1, 0, 4, 2, 2, 1, 0) }
    var phase by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                if (last != 0L) phase = (phase + (now - last) / 1_000_000_000f * 0.5f) % 1f
                last = now
            }
        }
    }
    val ownIndex = LAB_KEYS.indexOf(own.key)
    val ownReal = ownIndex >= 0 && !own.value.isNaN() && !own.value.isInfinite() && own.value > 0.0
    fun value(i: Int): Double = if (ownReal && i == ownIndex) own.value else LAB_OPTS[i][pick[i]].a
    fun shown(i: Int): String = if (ownReal && i == ownIndex) fm(own.value) + LAB_UNITS[i] else LAB_OPTS[i][pick[i]].label
    val lamp = LAB_OPTS[7][pick[7]]
    val out = CircuitLab.solve(LabInput(230.0, value(0), 50.0, value(2), 1.0, value(3), 25.0, value(4), 1.0, value(5), 5.0, value(6), value(1), lamp.a, lamp.b))
    val lampGlow = if (out == null) 0f else (out.lampWatts / lamp.b).toFloat().coerceIn(0.1f, 1.2f)
    val names = mapOf(
        "ac" to t("Mains", "উৎস"), "fuse" to t("Fuse", "ফিউজ"), "xf" to t("Transformer", "ট্রান্সফর্মার"),
        "br" to t("Bridge", "ব্রিজ"), "cap" to t("Capacitor", "ক্যাপাসিটর"), "ind" to t("Inductor", "ইন্ডাক্টর"),
        "res" to t("Resistor", "রেজিস্টর"), "relay" to t("Relay", "রিলে"), "lamp" to t("Lamp", "বাতি"),
    )
    val block: @Composable (String, Modifier) -> Unit = { key, m ->
        val i = LAB_KEYS.indexOf(key)
        val tap: (() -> Unit)? = if (i < 0 || (ownReal && i == ownIndex)) null else ({ pick[i] = (pick[i] + 1) % LAB_OPTS[i].size })
        val text = if (key == "ac") "230 V" else if (key == "xf") "230:" + fm(value(0)) else shown(i)
        LabBlock(key, names[key] ?: key, text, key == own.key, if (key == "lamp") lampGlow else 0f, tap, m)
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val note = if (own.absent) t(
            "This part is not in the standard circuit, so it does not change the output. Tap a block to change its value.",
            "এই যন্ত্র স্ট্যান্ডার্ড সার্কিটে নেই, তাই আউটপুট বদলায় না। যেকোনো ব্লকে চাপলে তার মান বদলায়।",
        ) else if (ownReal) t(
            "The value of this page sits in the circuit. Tap another block to change its value.",
            "এই পেজের মান সার্কিটে বসেছে। অন্য ব্লকে চাপলে তার মান বদলায়।",
        ) else t("Tap a block to change its value.", "ব্লকে চাপলে তার মান বদলায়।")
        BasicText(note, style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Row(Modifier.fillMaxWidth()) {
                listOf("ac", "fuse", "xf", "br", "cap").forEachIndexed { n, key ->
                    if (n > 0) LabWire(phase, false, Modifier.width(10.dp).padding(top = 6.dp).height(34.dp))
                    block(key, Modifier.weight(1f))
                }
            }
            LabDrop(phase, Modifier.fillMaxWidth().height(16.dp))
            Row(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(GColors.Receive.copy(alpha = 0.16f)).padding(horizontal = 2.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BasicText(t("Output", "আউটপুট"), maxLines = 1, style = TextStyle(color = GColors.Receive, fontSize = 9.sp, fontFamily = InterFamily))
                    BasicText(if (out == null) "—" else fm(out.lampVolts) + " V", maxLines = 1, modifier = Modifier.padding(top = 10.dp, bottom = 10.dp), style = TextStyle(color = GColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                }
                listOf("lamp", "relay", "res", "ind").forEach { key ->
                    LabWire(phase, true, Modifier.width(10.dp).padding(top = 6.dp).height(34.dp))
                    block(key, Modifier.weight(1f))
                }
            }
        }
        if (out == null) {
            BasicText(
                t("These numbers cannot make a working circuit (check the secondary voltage and the values).", "এই মানে সার্কিট চলে না (সেকেন্ডারি ভোল্টেজ ও মানগুলো দেখুন)।"),
                style = TextStyle(color = GColors.Give, fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
            )
        } else {
            val over = out.lampVolts > lamp.a * 1.05
            val dim = out.lampVolts < lamp.a * 0.8
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBox(t("OUTPUT", "আউটপুট"), fm(out.lampVolts) + " V", if (over) t("above the lamp", "বাতির সীমার উপরে") else if (dim) t("dim", "ম্লান") else t("good", "ঠিক"), !over, Modifier.weight(1f))
                StatBox(t("CURRENT", "কারেন্ট"), fm(out.amps) + " A", "", true, Modifier.weight(1f))
                StatBox(t("LAMP", "বাতি"), fm(out.lampWatts) + " W", fm(out.lampWatts / lamp.b * 100.0) + "%", out.lampWatts <= lamp.b * 1.05, Modifier.weight(1f))
            }
            val loadNames = listOf(
                t("Fuse", "ফিউজ"), t("Transformer", "ট্রান্সফর্মার"), t("Bridge", "ব্রিজ"), t("Capacitor", "ক্যাপাসিটর"),
                t("Inductor", "ইন্ডাক্টর"), t("Resistor", "রেজিস্টর"), t("Relay contact", "রিলে কন্টাক্ট"), t("Lamp", "বাতি"),
            )
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                BasicText(t("LOAD OF EACH PART (of its rating)", "প্রতিটি অংশের লোড (রেটিংয়ের)"), style = TextStyle(color = GColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, fontFamily = InterFamily))
                out.loads.forEachIndexed { n, load ->
                    val color = if (load > 1.0) GColors.Give else if (load > 0.8) GColors.Amber else GColors.Receive
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BasicText(loadNames[n], maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(92.dp), style = TextStyle(color = GColors.TextPrimary, fontSize = 12.sp, fontFamily = InterFamily))
                        Box(Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(4.dp)).background(GColors.Background)) {
                            Box(Modifier.fillMaxWidth(load.toFloat().coerceIn(0.02f, 1f)).height(7.dp).background(color))
                        }
                        BasicText(Math.round(load * 100.0).toString() + "%", maxLines = 1, modifier = Modifier.width(48.dp), style = TextStyle(color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily, textAlign = TextAlign.End))
                    }
                }
            }
            out.loads.forEachIndexed { n, load ->
                if (load > 1.0 && n < loadNames.size) {
                    WarnLine(loadNames[n] + " " + Math.round(load * 100.0) + "%", t("a bigger rating or a smaller load", "বড় রেটিং বা কম লোড"))
                }
            }
            BasicText(
                t("Ripple at the lamp is about ", "বাতিতে রিপল প্রায় ") + fm(out.rippleVolts) + " V. " +
                    t("Ripple, bridge drop and transformer current are rough textbook figures.", "রিপল, ব্রিজের ড্রপ ও ট্রান্সফর্মারের কারেন্ট প্রচলিত সূত্রের প্রায় মান।"),
                style = TextStyle(color = GColors.TextSecondary, fontSize = 11.sp, fontFamily = InterFamily),
            )
        }
    }
}

/** Which block of the Circuit Lab is the part of this page, and the value it brings from the page's own boxes. */
internal fun labOwnFor(panel: String, v: List<Double>, resOhms: Double): LabOwn {
    fun at(i: Int): Double = if (i < v.size) v[i] else Double.NaN
    return when (panel) {
        "cap" -> LabOwn("cap", at(2))
        "ind" -> LabOwn("ind", at(2))
        "xf" -> LabOwn("xf", at(1))
        "resistor" -> LabOwn("res", resOhms)
        "ledr" -> {
            val volts = at(0) - at(1)
            val amps = at(2) / 1000.0
            LabOwn("res", if (volts > 0.0 && amps > 0.0) volts / amps else Double.NaN)
        }
        "comp:diode" -> LabOwn("br", 2.0 * at(2))
        "comp:prot" -> LabOwn("fuse", Double.NaN)
        "comp:relay" -> LabOwn("relay", Double.NaN)
        else -> LabOwn("", Double.NaN, true)
    }
}
