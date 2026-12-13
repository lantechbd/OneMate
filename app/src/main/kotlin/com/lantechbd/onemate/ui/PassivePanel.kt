package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.ToolFmt
import kotlin.math.exp

private fun num(d: Double): String = ToolFmt.text(ToolFmt.fromDouble(d, 4))

private fun timeOf(s: Double): String = when {
    s >= 1.0 -> num(s) + " s"
    s >= 1e-3 -> num(s * 1e3) + " ms"
    s >= 1e-6 -> num(s * 1e6) + " µs"
    else -> num(s * 1e9) + " ns"
}

private val RATING_VOLTS = listOf(2.7, 5.5, 6.3, 10.0, 16.0, 25.0, 35.0, 50.0, 63.0, 100.0, 250.0, 400.0, 630.0, 1000.0, 2000.0)
private val RATING_AMPS = listOf(0.1, 0.3, 0.5, 1.0, 2.0, 3.0, 5.0, 10.0, 20.0, 50.0)

@Composable
private fun InfoLine(text: String) {
    BasicText(text, style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
}

/**
 * v0.1.244: live circuit of the RC transient (capacitor) and RL transient (inductor) pages.
 * Inputs follow the boxes of the tool: [volts], [ohms], [value] (µF or mH) and [tMs], the time shown while the switch is off.
 * The drawing at the right of the loop is the chosen kind of capacitor or inductor.
 */
@Composable
internal fun RcRlPanel(isCap: Boolean, volts: Double, ohms: Double, value: Double, tMs: Double, state: PassiveState) {
    var on by remember { mutableStateOf(false) }
    var simX by remember { mutableStateOf(0f) }
    var dots by remember { mutableStateOf(0f) }
    var pick by remember { mutableStateOf(0) }
    val valid = !(volts.isNaN() || ohms.isNaN() || value.isNaN()) && volts > 0.0 && ohms > 0.0 && value > 0.0
    val types = if (isCap) CAP_TYPES else IND_TYPES
    val typeIndex = (if (isCap) state.capType else state.indType).coerceIn(0, types.size - 1)
    val type = types[typeIndex]
    val tau = if (!valid) Double.NaN else if (isCap) ohms * value * 1e-6 else value * 1e-3 / ohms
    val finalValue = if (!valid) 0.0 else if (isCap) volts else volts / ohms
    val peak = if (valid) volts / ohms else 0.0
    // Ratings: volts of a capacitor, amps of an inductor; a supercapacitor only comes in low volts
    val ratings = if (isCap) { if (type.look == 7) listOf(2.7, 3.0, 5.5) else RATING_VOLTS } else RATING_AMPS
    val need = if (isCap) volts * 1.5 else finalValue * 1.3
    val recommended = ratings.firstOrNull { it >= need } ?: ratings.last()
    val stored = if (isCap) state.capRating else state.indRating
    val rating = if (stored > 0.0 && ratings.contains(stored)) stored else recommended
    val unitR = if (isCap) " V" else " A"
    // The time shown: sweeping 0 to 5 time constants while on, the typed time while off
    val staticX = if (valid && !tMs.isNaN() && tMs >= 0.0) (tMs / 1000.0 / tau).toFloat().coerceIn(0f, 6f) else 0f
    val x = if (on) simX else staticX
    val frac = (1.0 - exp(-x.toDouble())).toFloat()
    // Current relative to its largest value: it falls on a capacitor and rises on an inductor
    val flow = if (isCap) (1f - frac) else frac
    LaunchedEffect(on) {
        if (on) {
            var last = 0L
            while (true) {
                androidx.compose.runtime.withFrameNanos { now ->
                    if (last != 0L) {
                        val dt = (now - last) / 1_000_000_000f
                        simX += dt * 0.9f
                        if (simX > 5.4f) simX = 0f
                        dots = (dots + dt * (0.06f + 0.5f * (if (isCap) (1f - (1f - exp(-simX.toDouble())).toFloat()) else (1f - exp(-simX.toDouble())).toFloat()))) % 1f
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
            CapLabel(if (isCap) t("RATING", "রেটিং") else t("RATING", "রেটিং"))
            DropChip(num(rating) + unitR) { pick = 2 }
        }
        Box(Modifier.fillMaxWidth().height(136.dp)) {
            Canvas(Modifier.fillMaxWidth().height(136.dp)) {
                val w = size.width
                val h = size.height
                val left = w * 0.08f
                val right = w - 40.dp.toPx()
                val top = h * 0.26f
                val bottom = h * 0.86f
                val midY = (top + bottom) / 2f
                val st = h * 0.03f
                val gap = h * 0.17f
                // Wires: the top has a resistor, the left a battery, the right the part (drawn by the overlay)
                drawLine(wire, Offset(left, top), Offset(w * 0.30f, top), strokeWidth = st, cap = StrokeCap.Round)
                drawLine(wire, Offset(w * 0.62f, top), Offset(right, top), strokeWidth = st, cap = StrokeCap.Round)
                drawLine(wire, Offset(left, bottom), Offset(right, bottom), strokeWidth = st, cap = StrokeCap.Round)
                drawLine(wire, Offset(left, top), Offset(left, midY - gap * 0.9f), strokeWidth = st, cap = StrokeCap.Round)
                drawLine(wire, Offset(left, midY + gap * 0.9f), Offset(left, bottom), strokeWidth = st, cap = StrokeCap.Round)
                drawLine(wire, Offset(right, top), Offset(right, midY - h * 0.2f), strokeWidth = st, cap = StrokeCap.Round)
                drawLine(wire, Offset(right, midY + h * 0.2f), Offset(right, bottom), strokeWidth = st, cap = StrokeCap.Round)
                // Battery plates
                drawLine(amber, Offset(left - w * 0.035f, midY - gap * 0.9f), Offset(left + w * 0.035f, midY - gap * 0.9f), strokeWidth = st * 1.6f, cap = StrokeCap.Round)
                drawLine(amber, Offset(left - w * 0.02f, midY - gap * 0.3f), Offset(left + w * 0.02f, midY - gap * 0.3f), strokeWidth = st * 1.6f, cap = StrokeCap.Round)
                drawLine(amber, Offset(left - w * 0.035f, midY + gap * 0.3f), Offset(left + w * 0.035f, midY + gap * 0.3f), strokeWidth = st * 1.6f, cap = StrokeCap.Round)
                drawLine(amber, Offset(left - w * 0.02f, midY + gap * 0.9f), Offset(left + w * 0.02f, midY + gap * 0.9f), strokeWidth = st * 1.6f, cap = StrokeCap.Round)
                // The series resistor as a plain zigzag (the picture of this page is the capacitor or inductor)
                val zig = Path()
                val zx0 = w * 0.30f
                val zx1 = w * 0.62f
                zig.moveTo(zx0, top)
                for (i in 0 until 6) {
                    val px = zx0 + (zx1 - zx0) * (i + 0.5f) / 6f
                    zig.lineTo(px, top + (if (i % 2 == 0) -1f else 1f) * h * 0.07f)
                }
                zig.lineTo(zx1, top)
                drawPath(zig, Color(0xFFD9BC8F), style = Stroke(width = st * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                if (on) {
                    // Flowing dots around the loop; speed and brightness follow the current
                    val loop = (right - left) * 2f + (bottom - top) * 2f
                    for (i in 0 until 16) {
                        var d = (i / 16f + dots) % 1f * loop
                        val pos: Offset
                        if (d < right - left) pos = Offset(left + d, top)
                        else { d -= right - left; if (d < bottom - top) pos = Offset(right, top + d)
                            else { d -= bottom - top; if (d < right - left) pos = Offset(right - d, bottom) else { d -= right - left; pos = Offset(left, bottom - d) } } }
                        drawCircle(amber.copy(alpha = 0.25f + 0.75f * flow), radius = h * 0.016f + h * 0.014f * flow, center = pos)
                    }
                }
            }
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 2.dp, top = 6.dp).size(width = 76.dp, height = 70.dp)) {
                PassiveDrawing(Modifier.fillMaxWidth().height(70.dp), type, isCap)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            CircuitLabel(if (valid) num(volts) + " V" else "—", Modifier.weight(1f))
            CircuitLabel(if (valid) num(ohms) + " Ω" else "—", Modifier.weight(1f))
            CircuitLabel(if (valid) (if (isCap) num(value) + " µF" else num(value) + " mH") else "—", Modifier.weight(1f), strong = true)
        }
        if (!on) {
            InfoLine(t("It is off: the numbers show the typed time. Switch it on to watch it.", "অফ আছে: লেখা সময়ের মান দেখাচ্ছে। চলতে দেখতে অন করুন।"))
        }
        if (valid) {
            // The curve with a marker at the shown time
            Canvas(Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(12.dp)).background(GColors.Background)) {
                val w = size.width
                val h = size.height
                val l = w * 0.04f
                val r = w * 0.96f
                val tp = h * 0.1f
                val bt = h * 0.88f
                drawLine(Color(0x33FFFFFF), Offset(l, tp), Offset(r, tp), strokeWidth = 1.dp.toPx())
                drawLine(Color(0x55FFFFFF), Offset(l, bt), Offset(r, bt), strokeWidth = 1.5.dp.toPx())
                val p = Path()
                for (i in 0..60) {
                    val xx = 5.4f * i / 60f
                    val yy = (1.0 - exp(-xx.toDouble())).toFloat()
                    val px = l + (r - l) * xx / 6f
                    val py = bt - (bt - tp) * (if (isCap) yy else yy)
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                drawPath(p, amber, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                val mx = l + (r - l) * x.coerceAtMost(6f) / 6f
                val my = bt - (bt - tp) * frac
                drawLine(Color(0x55FFFFFF), Offset(mx, bt), Offset(mx, my), strokeWidth = 1.dp.toPx())
                drawCircle(Color.White, 4.dp.toPx(), Offset(mx, my))
            }
            val now = finalValue * frac
            val energy = if (isCap) 0.5 * value * 1e-6 * now * now else 0.5 * value * 1e-3 * now * now
            val shownNow = if (isCap) num(now) + " V" else num(now) + " A"
            val energyText = if (energy >= 1.0) num(energy) + " J" else if (energy >= 1e-3) num(energy * 1e3) + " mJ" else num(energy * 1e6) + " µJ"
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatBox(if (isCap) "τ = R·C" else "τ = L/R", timeOf(tau), t("full at ", "পূর্ণ ") + timeOf(tau * 5.0), true, Modifier.weight(1f))
                StatBox(if (isCap) t("CAP VOLTAGE", "ক্যাপের ভোল্ট") else t("COIL CURRENT", "কয়েলের কারেন্ট"), shownNow, num(frac * 100f.toDouble()) + "% · " + timeOf(x * tau), true, Modifier.weight(1f))
                StatBox(t("STORED", "জমা শক্তি"), energyText, if (isCap) "½CV²" else "½LI²", true, Modifier.weight(1f))
            }
            if (isCap) InfoLine(t("Start current ", "শুরুতে কারেন্ট ") + num(peak) + " A (V / R)")
            else InfoLine(t("Final current ", "শেষে কারেন্ট ") + num(finalValue) + " A (V / R)")
            // Warnings: what is wrong and what is needed
            if (isCap) {
                if (volts > rating) WarnLine(t("the supply is above the rating of the part", "সাপ্লাই পার্টের রেটিংয়ের বেশি"), t("a rating of at least ", "রেটিং কমপক্ষে ") + num(recommended) + " V")
                if (type.look == 7 && volts > 5.5) WarnLine(t("one supercapacitor cell takes about 5.5 V at most", "একটি সুপারক্যাপ সেল বড়জোর প্রায় ৫.৫ V সহে"), t("cells in series with balancing", "ব্যালান্সিংসহ কয়েকটি সিরিজে"))
                if (type.polar) InfoLine(t("Polar part: the + leg goes to the + side of the supply.", "পোলার পার্ট: + পা সাপ্লাইয়ের + দিকে লাগান।"))
                if (type.look == 8 || type.look == 9) InfoLine(t("A variable part: set it to the value first.", "বদলানো যায় এমন পার্ট: আগে মান সেট করুন।"))
                if (type.look == 12 || type.look == 14) InfoLine(t("Its value is not fixed in the way this formula assumes, so the numbers are approximate.", "এর মান সূত্রের ধরা-মানের মতো স্থির নয়, তাই সংখ্যা আনুমানিক।"))
                if (type.look == 13) InfoLine(t("A flash capacitor works at hundreds of volts and can shock; never open a charged one.", "ফ্ল্যাশ ক্যাপাসিটর শত শত ভোল্টে চলে, শক দেয়; চার্জ থাকলে কখনো খুলবেন না।"))
            } else {
                if (finalValue > rating) WarnLine(t("the current reaches ", "কারেন্ট পৌঁছাবে ") + num(finalValue) + t(" A, above the rating", " A, রেটিংয়ের বেশি"), t("a rating of at least ", "রেটিং কমপক্ষে ") + num(recommended) + " A")
                if (type.look == 6 && finalValue > 3.0) WarnLine(t("a ferrite bead is not for large current", "ফেরাইট বিড বড় কারেন্টের জন্য নয়"), t("a power choke or toroid", "পাওয়ার চোক বা টরয়েড"))
                if (type.look == 8 || type.look == 7 || type.look == 16) InfoLine(t("This part has more than one coil; one coil is taken here as a plain series inductor.", "এই পার্টে একাধিক কয়েল; এখানে একটি কয়েলকে সাধারণ সিরিজ ইন্ডাক্টর ধরা হয়েছে।"))
                if (type.look == 15 || type.look == 14) InfoLine(t("A tunable part: set it to the value first.", "টিউনযোগ্য পার্ট: আগে মান সেট করুন।"))
            }
        }
    }
    if (pick == 1) {
        PickDialog(
            t(if (isCap) "Capacitor type" else "Inductor type", if (isCap) "ক্যাপাসিটরের ধরন" else "ইন্ডাক্টরের ধরন"), null, types.size, typeIndex,
            { if (isCap) state.capType = it else state.indType = it; pick = 0 }, { pick = 0 },
            header = { i -> if (i == 0 || types[i].cat != types[i - 1].cat) passiveCatName(types[i].cat) else null },
        ) { i ->
            val item = types[i]
            PassiveDrawing(Modifier.size(width = 46.dp, height = 26.dp), item, isCap)
            PickText(t(item.en, item.bn), t(item.noteEn, item.noteBn))
        }
    }
    if (pick == 2) {
        PickDialog(
            t("Rating", "রেটিং"), null, ratings.size, ratings.indexOf(rating).coerceAtLeast(0),
            { if (isCap) state.capRating = ratings[it] else state.indRating = ratings[it]; pick = 0 }, { pick = 0 },
        ) { i ->
            PickText(num(ratings[i]) + unitR, if (ratings[i] == recommended) t("suits this circuit", "এই সার্কিটে উপযুক্ত") else "")
        }
    }
}
