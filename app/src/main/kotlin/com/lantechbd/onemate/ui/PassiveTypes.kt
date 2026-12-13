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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.ToolFmt
import kotlin.math.exp

/**
 * v0.1.244: capacitor and inductor kinds for the RC / RL pages, in the same way as the resistor kinds.
 * [look] picks the drawing (see [PassiveDrawing]); [cat] is the group of the list: 0 popular, 1 less used, 2 rare and industrial.
 */
internal class PassiveType(
    val en: String, val bn: String, val noteEn: String, val noteBn: String, val look: Int, val body: Long, val cat: Int, val polar: Boolean,
)

internal val CAP_TYPES = listOf(
    PassiveType("Ceramic MLCC (SMD)", "Ceramic MLCC (SMD)", "Most used · pF–100 µF", "সবচেয়ে বেশি · pF–100 µF", 0, 0xFFB5873F, 0, false),
    PassiveType("Ceramic disc", "Ceramic disc", "Leaded · code 104", "তার-পা · কোড 104", 1, 0xFFD08A2E, 0, false),
    PassiveType("Electrolytic (Al) radial", "Electrolytic (Al) radial", "Polar · µF–mF", "polar · µF–mF", 2, 0xFF26323F, 0, true),
    PassiveType("Film (polyester / PET)", "Film (polyester / PET)", "Stable, reliable", "স্থির, নির্ভরযোগ্য", 3, 0xFFD6483B, 0, false),
    PassiveType("Tantalum (dip)", "Tantalum (dip)", "Polar · small and stable", "polar · ছোট ও স্থির", 4, 0xFFE8B020, 0, true),
    PassiveType("SMD electrolytic", "SMD electrolytic", "On the board", "বোর্ডে বসানো", 5, 0xFF2B2B2B, 0, true),
    PassiveType("Ceramic Class 2 (X7R/X5R)", "Ceramic Class 2 (X7R/X5R)", "General use, value drifts with heat", "সাধারণ কাজ, তাপে মান বদলায়", 0, 0xFF6B4A2A, 0, false),
    PassiveType("Ceramic Class 1 (C0G/NP0)", "Ceramic Class 1 (C0G/NP0)", "Stable value, filters/RF", "স্থির মান, ফিল্টার/RF", 0, 0xFF8A6A3A, 0, false),
    PassiveType("Film polypropylene (PP)", "Film polypropylene (PP)", "Low loss, audio/power", "কম লস, অডিও/পাওয়ার", 3, 0xFFE0A030, 1, false),
    PassiveType("Metallized film (MKT/MKP)", "Metallized film (MKT/MKP)", "Self-healing", "সেল্ফ-হিলিং", 3, 0xFF4AA38F, 1, false),
    PassiveType("Safety X2", "Safety X2", "Across the mains", "মেইনস লাইন জুড়ে", 3, 0xFFD9D34A, 1, false),
    PassiveType("Safety Y1 / Y2", "Safety Y1 / Y2", "Mains to earth", "মেইনস থেকে মাটি", 1, 0xFF3A6FB5, 1, false),
    PassiveType("Snap-in / screw-terminal", "Snap-in / screw-terminal", "Power supply filter", "পাওয়ার সাপ্লাই ফিল্টার", 6, 0xFFC9CDD3, 1, true),
    PassiveType("Aluminium polymer", "Aluminium polymer", "Low ESR, long life", "কম ESR, দীর্ঘ জীবন", 2, 0xFF1F6A4A, 1, true),
    PassiveType("Tantalum polymer", "Tantalum polymer", "Low ESR, safer", "কম ESR, নিরাপদ", 4, 0xFF2C3F9A, 1, true),
    PassiveType("Supercapacitor (EDLC)", "Supercapacitor (EDLC)", "0.1–3000 F · 2.7–5.5 V", "০.১–৩০০০ F · ২.৭–৫.৫ V", 7, 0xFF1F6A4A, 1, true),
    PassiveType("Trimmer", "Trimmer", "Set with a screw", "স্ক্রু দিয়ে সেট", 8, 0xFF58A6D9, 1, false),
    PassiveType("Motor run / start", "Motor run / start", "AC motor", "AC মোটর", 3, 0xFFD6483B, 1, false),
    PassiveType("Silver mica", "Silver mica", "Very precise, RF", "খুব নিখুঁত, RF", 3, 0xFF8F6BD1, 1, false),
    PassiveType("High-voltage ceramic", "High-voltage ceramic", "1–30 kV", "১–৩০ kV", 1, 0xFF3A6FB5, 1, false),
    PassiveType("Bipolar (non-polar) electrolytic", "Bipolar (non-polar) electrolytic", "For AC signals", "AC সিগন্যাল", 2, 0xFF3A4A8A, 2, false),
    PassiveType("Hybrid (polymer + liquid)", "Hybrid (polymer + liquid)", "Low ESR + large value", "কম ESR + বেশি মান", 2, 0xFF2A2A2A, 2, true),
    PassiveType("Niobium oxide", "Niobium oxide", "Alternative to tantalum", "ট্যানটালামের বিকল্প", 4, 0xFF7A5B2A, 2, true),
    PassiveType("Lithium-ion capacitor (LIC)", "Lithium-ion capacitor (LIC)", "Supercap + battery", "সুপারক্যাপ + ব্যাটারি", 7, 0xFF7A3A8A, 2, true),
    PassiveType("PTFE / Teflon", "PTFE / Teflon", "High heat, RF", "উচ্চ তাপ, RF", 3, 0xFFC98A5A, 2, false),
    PassiveType("Polystyrene", "Polystyrene", "Old, precise", "পুরোনো, নিখুঁত", 3, 0xFFCFA84A, 2, false),
    PassiveType("Polycarbonate", "Polycarbonate", "Old, stable", "পুরোনো, স্থির", 3, 0xFFB0B0B0, 2, false),
    PassiveType("Paper / oil-paper", "Paper / oil-paper", "Old radios", "পুরোনো রেডিও", 3, 0xFF9A8A6A, 2, false),
    PassiveType("Oil-filled / PFC", "Oil-filled / PFC", "Power factor", "পাওয়ার ফ্যাক্টর", 6, 0xFF555555, 2, false),
    PassiveType("DC-link film", "DC-link film", "Inverters", "ইনভার্টার", 11, 0xFF2A6AA8, 2, false),
    PassiveType("Snubber / pulse", "Snubber / pulse", "High-current pulses", "উচ্চ কারেন্ট ঝাপটা", 11, 0xFFC9853A, 2, false),
    PassiveType("Glass capacitor", "Glass capacitor", "Very stable, RF", "অতি স্থির, RF", 10, 0xFF7EC8E3, 2, false),
    PassiveType("Vacuum variable", "Vacuum variable", "High-power transmitters", "উচ্চ পাওয়ার ট্রান্সমিটার", 10, 0xFFE8E8E8, 2, false),
    PassiveType("Variable (tuning, air)", "Variable (tuning, air)", "Radio tuning", "রেডিও টিউনিং", 9, 0xFFD9D9D9, 2, false),
    PassiveType("Feedthrough", "Feedthrough", "High-frequency noise", "উচ্চ ফ্রিকোয়েন্সি নয়েজ", 12, 0xFFCCD2DA, 2, false),
    PassiveType("Photoflash", "Photoflash", "Camera flash", "ক্যামেরা ফ্ল্যাশ", 13, 0xFFE8D84A, 2, true),
    PassiveType("MOS / varactor", "MOS / varactor", "Value changes with voltage", "ভোল্টে মান বদলায়", 14, 0xFF9EC7FF, 2, false),
    PassiveType("Chip array / network", "Chip array / network", "Several in one chip", "এক চিপে কয়েকটি", 0, 0xFF9A7A3A, 2, false),
)

internal val IND_TYPES = listOf(
    PassiveType("Drum / bobbin core", "Drum / bobbin core", "Common power inductor", "সাধারণ পাওয়ার ইন্ডাক্টর", 0, 0xFFC9853A, 0, false),
    PassiveType("SMD power inductor", "SMD power inductor", "On the board, code 4R7", "বোর্ডে বসানো, কোড 4R7", 1, 0xFF1C1C1C, 0, false),
    PassiveType("Toroid (ferrite / powder)", "Toroid (ferrite / powder)", "DC-DC, filters", "DC-DC, ফিল্টার", 2, 0xFF2F6F9F, 0, false),
    PassiveType("Axial (like a resistor)", "Axial (like a resistor)", "Small leaded, colour bands", "ছোট তার-পা, রঙিন দাগ", 3, 0xFF5AA05A, 0, false),
    PassiveType("Air-core", "Air-core", "RF, no core", "RF, কোনো কোর নেই", 4, 0xFFD98A3A, 0, false),
    PassiveType("Power choke (shielded)", "Power choke (shielded)", "Large current", "বড় কারেন্ট", 5, 0xFF444444, 0, false),
    PassiveType("Ferrite bead", "Ferrite bead", "High-frequency noise", "উচ্চ ফ্রিকোয়েন্সি নয়েজ", 6, 0xFF555555, 0, false),
    PassiveType("Common-mode choke", "Common-mode choke", "Mains / USB noise", "মেইনস/USB নয়েজ", 7, 0xFF2B2B2B, 0, false),
    PassiveType("Multilayer chip inductor", "Multilayer chip inductor", "Very small, RF/signal", "খুব ছোট, RF/সিগন্যাল", 1, 0xFF2A2A2A, 0, false),
    PassiveType("Transformer (E-I core)", "Transformer (E-I core)", "Changes voltage, two coils", "ভোল্ট বদল, দুই কয়েল", 8, 0xFF8A8F98, 1, false),
    PassiveType("Wire-wound chip", "Wire-wound chip", "RF, high Q", "RF, উচ্চ Q", 1, 0xFF3A3A3A, 1, false),
    PassiveType("Molded / flat-wire power", "Molded / flat-wire power", "DC-DC, large current", "DC-DC, বড় কারেন্ট", 1, 0xFF555555, 1, false),
    PassiveType("Iron powder toroid", "Iron powder toroid", "Cheap power filter", "সস্তা পাওয়ার ফিল্টার", 2, 0xFF6B6B6B, 1, false),
    PassiveType("Sendust / MPP / High-flux", "Sendust / MPP / High-flux", "Low loss, good with DC", "কম লস, DC-bias ভালো", 2, 0xFF7A5AA8, 1, false),
    PassiveType("Ferrite (Mn-Zn / Ni-Zn)", "Ferrite (Mn-Zn / Ni-Zn)", "Noise and SMPS", "নয়েজ ও SMPS", 2, 0xFF3A8A5A, 1, false),
    PassiveType("Coupled inductor", "Coupled inductor", "Two coils on one core", "দুই কয়েল এক কোরে", 16, 0xFF2F6F9F, 1, false),
    PassiveType("Variable / tunable", "Variable / tunable", "Turn the core", "কোর ঘুরিয়ে", 15, 0xFFD98A3A, 1, false),
    PassiveType("Slug-tuned (RF)", "Slug-tuned (RF)", "Radio coil", "রেডিও কয়েল", 14, 0xFF888888, 1, false),
    PassiveType("Bead array", "Bead array", "Several beads in one pack", "কয়েকটি বিড এক প্যাকে", 17, 0xFF333333, 1, false),
    PassiveType("Planar (PCB coil)", "Planar (PCB coil)", "Thin, high frequency", "পাতলা, উচ্চ ফ্রিকোয়েন্সি", 9, 0xFF1D6B4F, 2, false),
    PassiveType("Nanocrystalline", "Nanocrystalline", "Large current, low loss", "বড় কারেন্ট, কম লস", 2, 0xFF1E1E1E, 2, false),
    PassiveType("Laminated steel (iron core)", "Laminated steel (iron core)", "50/60 Hz choke", "৫০/৬০ Hz চোক", 10, 0xFF9AA0A8, 2, false),
    PassiveType("Line reactor", "Line reactor", "Motor drive input", "মোটর ড্রাইভ ইনপুট", 11, 0xFF3D4A5A, 2, false),
    PassiveType("Smoothing choke", "Smoothing choke", "Large DC filter", "বড় DC ফিল্টার", 11, 0xFF3D4A5A, 2, false),
    PassiveType("Saturable reactor", "Saturable reactor", "Current control", "কারেন্ট নিয়ন্ত্রণ", 11, 0xFF3D4A5A, 2, false),
    PassiveType("Pulse transformer", "Pulse transformer", "Gate drive, isolation", "গেট ড্রাইভ, আইসোলেশন", 12, 0xFF2D2D2D, 2, false),
    PassiveType("Flyback transformer", "Flyback transformer", "SMPS / old CRT", "SMPS / পুরোনো CRT", 8, 0xFF8A8F98, 2, false),
    PassiveType("Rod / loopstick antenna", "Rod / loopstick antenna", "AM radio", "AM রেডিও", 13, 0xFF6B5B45, 2, false),
    PassiveType("Loading coil", "Loading coil", "Tunes antenna length", "অ্যান্টেনা দৈর্ঘ্য ঠিক", 13, 0xFF6B5B45, 2, false),
    PassiveType("Thin-film RF inductor", "Thin-film RF inductor", "Microwave, very precise", "মাইক্রোওয়েভ, খুব নিখুঁত", 1, 0xFF2C4A6A, 2, false),
    PassiveType("Spiral / PCB-trace", "Spiral / PCB-trace", "Coil drawn on the board", "বোর্ডে আঁকা কয়েল", 4, 0xFFD98A3A, 2, false),
)

/** State of the two pages: the chosen kinds and the rating (volts for a capacitor, amps for an inductor; 0 means automatic). */
internal class PassiveState {
    var capType by mutableStateOf(0)
    var indType by mutableStateOf(0)
    var capRating by mutableStateOf(0.0)
    var indRating by mutableStateOf(0.0)
}

private val CAP_VOLTS = listOf(2.7, 5.5, 6.3, 10.0, 16.0, 25.0, 35.0, 50.0, 63.0, 100.0, 250.0, 400.0, 630.0, 1000.0, 2000.0)
private val IND_AMPS = listOf(0.1, 0.3, 0.5, 1.0, 2.0, 3.0, 5.0, 10.0, 20.0, 50.0)

internal fun passiveCatName(cat: Int): String = when (cat) {
    0 -> t("POPULAR", "বহুল ব্যবহৃত")
    1 -> t("LESS USED · SPECIFIC JOBS", "কম ব্যবহৃত · নির্দিষ্ট কাজ")
    else -> t("RARE · SPECIAL AND INDUSTRIAL", "বিরল · বিশেষ ও শিল্প")
}

private fun pn(d: Double): String = ToolFmt.text(ToolFmt.fromDouble(d, 4))

/** A time in seconds as text with a fitting unit. */
private fun timeText(s: Double): String = when {
    s >= 1.0 -> pn(s) + " s"
    s >= 1e-3 -> pn(s * 1e3) + " ms"
    s >= 1e-6 -> pn(s * 1e6) + " µs"
    else -> pn(s * 1e9) + " ns"
}

private fun DrawScope.legsDown(xs: List<Float>, top: Float, color: Color) {
    xs.forEach { x -> drawLine(color, Offset(x, top), Offset(x, size.height), strokeWidth = size.height * 0.07f, cap = StrokeCap.Round) }
}

private fun DrawScope.coilPath(x0: Float, x1: Float, y: Float, n: Int, r: Float, color: Color, width: Float) {
    val step = (x1 - x0) / n
    val p = Path()
    p.moveTo(x0, y)
    for (i in 0 until n) {
        p.cubicTo(x0 + step * i, y - r * 1.35f, x0 + step * (i + 1), y - r * 1.35f, x0 + step * (i + 1), y)
    }
    drawPath(p, color, style = Stroke(width = width, cap = StrokeCap.Round))
}

/**
 * Drawing of one capacitor ([isCap]) or inductor in the look of its kind. Everything is drawn in code.
 * [level] 0..1 shows a charge bar on a capacitor body; a negative value hides it.
 */
@Composable
internal fun PassiveDrawing(modifier: Modifier, type: PassiveType, isCap: Boolean) {
    val lead = GColors.TextSecondary
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val body = Color(type.body)
        val metal = Color(0xFFC9CDD3)
        val dark = Color(0xFF141414)
        val copper = Color(0xFFD98A3A)
        val r = CornerRadius(h * 0.12f)
        if (isCap) when (type.look) {
            0 -> {
                drawRoundRect(body, Offset(w * 0.2f, h * 0.2f), Size(w * 0.6f, h * 0.6f), CornerRadius(h * 0.1f))
                drawRect(metal, Offset(w * 0.2f, h * 0.2f), Size(w * 0.12f, h * 0.6f))
                drawRect(metal, Offset(w * 0.68f, h * 0.2f), Size(w * 0.12f, h * 0.6f))
            }
            1 -> {
                legsDown(listOf(cx - w * 0.07f, cx + w * 0.07f), h * 0.6f, lead)
                drawCircle(body, h * 0.36f, Offset(cx, h * 0.38f))
            }
            2 -> {
                legsDown(listOf(cx - w * 0.07f, cx + w * 0.07f), h * 0.75f, lead)
                drawRoundRect(body, Offset(w * 0.3f, h * 0.04f), Size(w * 0.4f, h * 0.74f), CornerRadius(h * 0.1f))
                drawRect(metal, Offset(w * 0.6f, h * 0.06f), Size(w * 0.08f, h * 0.7f))
            }
            3 -> {
                legsDown(listOf(cx - w * 0.1f, cx + w * 0.1f), h * 0.7f, lead)
                drawRoundRect(body, Offset(w * 0.2f, h * 0.1f), Size(w * 0.6f, h * 0.62f), CornerRadius(h * 0.08f))
            }
            4 -> {
                legsDown(listOf(cx - w * 0.07f, cx + w * 0.07f), h * 0.7f, lead)
                drawArc(body, 180f, 180f, true, Offset(w * 0.3f, h * 0.06f), Size(w * 0.4f, h * 0.8f))
                drawRect(body, Offset(w * 0.3f, h * 0.45f), Size(w * 0.4f, h * 0.25f))
            }
            5 -> {
                drawCircle(body, h * 0.38f, Offset(cx, h * 0.45f))
                drawArc(metal, -90f, 180f, true, Offset(cx - h * 0.38f, h * 0.07f), Size(h * 0.76f, h * 0.76f))
                drawRect(metal, Offset(w * 0.3f, h * 0.84f), Size(w * 0.4f, h * 0.14f))
            }
            6 -> {
                drawRoundRect(body, Offset(w * 0.08f, h * 0.12f), Size(w * 0.84f, h * 0.76f), CornerRadius(h * 0.2f))
                drawCircle(Color(0xFF555555), h * 0.07f, Offset(w * 0.2f, h * 0.5f))
                drawCircle(Color(0xFF555555), h * 0.07f, Offset(w * 0.8f, h * 0.5f))
            }
            7 -> {
                legsDown(listOf(cx - w * 0.1f, cx + w * 0.1f), h * 0.78f, lead)
                drawRoundRect(body, Offset(w * 0.16f, h * 0.06f), Size(w * 0.68f, h * 0.72f), CornerRadius(h * 0.18f))
            }
            8 -> {
                legsDown(listOf(cx - w * 0.07f, cx + w * 0.07f), h * 0.7f, lead)
                drawRoundRect(body, Offset(w * 0.28f, h * 0.1f), Size(w * 0.44f, h * 0.6f), CornerRadius(h * 0.08f))
                drawCircle(Color(0xFFE8E8E8), h * 0.17f, Offset(cx, h * 0.4f))
                drawLine(Color(0xFF333333), Offset(cx - h * 0.12f, h * 0.4f), Offset(cx + h * 0.12f, h * 0.4f), strokeWidth = h * 0.05f)
            }
            9 -> {
                drawLine(lead, Offset(0f, h * 0.5f), Offset(w * 0.28f, h * 0.5f), strokeWidth = h * 0.06f, cap = StrokeCap.Round)
                drawLine(lead, Offset(w * 0.72f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = h * 0.06f, cap = StrokeCap.Round)
                drawLine(Color(0xFFD9D9D9), Offset(w * 0.34f, h * 0.2f), Offset(w * 0.34f, h * 0.8f), strokeWidth = h * 0.09f)
                drawLine(Color(0xFFD9D9D9), Offset(w * 0.66f, h * 0.2f), Offset(w * 0.66f, h * 0.8f), strokeWidth = h * 0.09f)
                drawLine(GColors.Amber, Offset(w * 0.26f, h * 0.9f), Offset(w * 0.74f, h * 0.06f), strokeWidth = h * 0.07f, cap = StrokeCap.Round)
            }
            10 -> {
                drawRoundRect(body.copy(alpha = 0.9f), Offset(w * 0.1f, h * 0.28f), Size(w * 0.8f, h * 0.44f), CornerRadius(h * 0.22f))
                drawRect(metal, Offset(w * 0.1f, h * 0.28f), Size(w * 0.12f, h * 0.44f))
                drawRect(metal, Offset(w * 0.78f, h * 0.28f), Size(w * 0.12f, h * 0.44f))
            }
            11 -> {
                drawRoundRect(body, Offset(w * 0.12f, h * 0.1f), Size(w * 0.76f, h * 0.8f), CornerRadius(h * 0.08f))
                drawCircle(dark, h * 0.06f, Offset(w * 0.22f, h * 0.22f))
                drawCircle(dark, h * 0.06f, Offset(w * 0.78f, h * 0.22f))
            }
            12 -> {
                drawLine(lead, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = h * 0.06f, cap = StrokeCap.Round)
                drawRoundRect(Color(type.body), Offset(w * 0.3f, h * 0.25f), Size(w * 0.4f, h * 0.5f), CornerRadius(h * 0.06f))
                for (i in 1..3) drawLine(Color(0xFF7A8089), Offset(w * (0.3f + 0.1f * i), h * 0.25f), Offset(w * (0.3f + 0.1f * i), h * 0.75f), strokeWidth = h * 0.04f)
            }
            13 -> {
                drawRoundRect(body, Offset(w * 0.12f, h * 0.12f), Size(w * 0.76f, h * 0.76f), CornerRadius(h * 0.14f))
                drawLine(Color(0xFF4A4600), Offset(cx - h * 0.12f, h * 0.55f), Offset(cx + h * 0.02f, h * 0.2f), strokeWidth = h * 0.08f, cap = StrokeCap.Round)
                drawLine(Color(0xFF4A4600), Offset(cx + h * 0.02f, h * 0.2f), Offset(cx + h * 0.02f, h * 0.55f), strokeWidth = h * 0.08f, cap = StrokeCap.Round)
                drawLine(Color(0xFF4A4600), Offset(cx + h * 0.02f, h * 0.55f), Offset(cx + h * 0.14f, h * 0.8f), strokeWidth = h * 0.08f, cap = StrokeCap.Round)
            }
            else -> {
                drawLine(lead, Offset(0f, h * 0.5f), Offset(w * 0.4f, h * 0.5f), strokeWidth = h * 0.06f, cap = StrokeCap.Round)
                drawLine(lead, Offset(w * 0.6f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = h * 0.06f, cap = StrokeCap.Round)
                drawLine(body, Offset(w * 0.4f, h * 0.2f), Offset(w * 0.4f, h * 0.8f), strokeWidth = h * 0.1f)
                drawLine(body, Offset(w * 0.6f, h * 0.2f), Offset(w * 0.6f, h * 0.8f), strokeWidth = h * 0.1f)
            }
        } else when (type.look) {
            0 -> {
                legsDown(listOf(w * 0.3f, w * 0.7f), h * 0.74f, lead)
                drawRoundRect(Color(0xFF3A3A3A), Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.58f), CornerRadius(h * 0.1f))
                drawRect(body, Offset(w * 0.26f, h * 0.24f), Size(w * 0.48f, h * 0.46f))
            }
            1 -> {
                drawRoundRect(body, Offset(w * 0.2f, h * 0.2f), Size(w * 0.6f, h * 0.6f), CornerRadius(h * 0.1f))
                drawRect(metal, Offset(w * 0.2f, h * 0.2f), Size(w * 0.14f, h * 0.6f))
                drawRect(metal, Offset(w * 0.66f, h * 0.2f), Size(w * 0.14f, h * 0.6f))
            }
            2 -> {
                legsDown(listOf(cx - w * 0.1f, cx + w * 0.1f), h * 0.8f, lead)
                drawCircle(body, h * 0.42f, Offset(cx, h * 0.42f))
                drawCircle(dark, h * 0.17f, Offset(cx, h * 0.42f))
            }
            3 -> {
                drawLine(lead, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = h * 0.07f, cap = StrokeCap.Round)
                drawRoundRect(body, Offset(w * 0.2f, h * 0.18f), Size(w * 0.6f, h * 0.64f), CornerRadius(h * 0.3f))
                drawRect(Color(0xFF222222), Offset(w * 0.36f, h * 0.18f), Size(w * 0.07f, h * 0.64f))
                drawRect(Color(0xFFC0392B), Offset(w * 0.5f, h * 0.18f), Size(w * 0.07f, h * 0.64f))
            }
            4 -> {
                drawLine(lead, Offset(0f, h * 0.7f), Offset(w * 0.15f, h * 0.7f), strokeWidth = h * 0.07f, cap = StrokeCap.Round)
                drawLine(lead, Offset(w * 0.85f, h * 0.7f), Offset(w, h * 0.7f), strokeWidth = h * 0.07f, cap = StrokeCap.Round)
                coilPath(w * 0.15f, w * 0.85f, h * 0.7f, 5, h * 0.3f, copper, h * 0.09f)
            }
            5 -> {
                drawRoundRect(body, Offset(w * 0.14f, h * 0.08f), Size(w * 0.72f, h * 0.84f), CornerRadius(h * 0.14f))
                drawCircle(copper, h * 0.3f, Offset(cx, h * 0.5f))
                drawCircle(dark, h * 0.12f, Offset(cx, h * 0.5f))
            }
            6 -> {
                drawLine(lead, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = h * 0.07f, cap = StrokeCap.Round)
                drawRoundRect(body, Offset(w * 0.22f, h * 0.22f), Size(w * 0.56f, h * 0.56f), CornerRadius(h * 0.08f))
            }
            7 -> {
                drawCircle(Color(0xFF2B2B2B), h * 0.46f, Offset(cx, h * 0.5f))
                drawArc(copper, 180f, 180f, false, Offset(cx - h * 0.38f, h * 0.3f), Size(h * 0.76f, h * 0.4f), style = Stroke(width = h * 0.1f))
                drawArc(Color(0xFFE5C07A), 0f, 180f, false, Offset(cx - h * 0.38f, h * 0.3f), Size(h * 0.76f, h * 0.4f), style = Stroke(width = h * 0.1f))
            }
            8 -> {
                drawRoundRect(body, Offset(w * 0.22f, h * 0.06f), Size(w * 0.56f, h * 0.88f), CornerRadius(h * 0.08f))
                drawRect(copper, Offset(w * 0.38f, h * 0.22f), Size(w * 0.24f, h * 0.56f))
            }
            9 -> {
                drawRoundRect(body, Offset(w * 0.14f, h * 0.12f), Size(w * 0.72f, h * 0.76f), CornerRadius(h * 0.1f))
                coilPath(w * 0.26f, w * 0.74f, h * 0.6f, 3, h * 0.2f, Color(0xFFD9A441), h * 0.07f)
            }
            10 -> {
                drawRoundRect(body, Offset(w * 0.22f, h * 0.06f), Size(w * 0.56f, h * 0.88f), CornerRadius(h * 0.04f))
                drawRect(copper, Offset(w * 0.36f, h * 0.24f), Size(w * 0.28f, h * 0.52f))
                for (i in 1..4) drawLine(Color(0xFF777777), Offset(w * 0.22f, h * (0.06f + 0.176f * i)), Offset(w * 0.78f, h * (0.06f + 0.176f * i)), strokeWidth = h * 0.03f)
            }
            11 -> {
                drawRoundRect(body, Offset(w * 0.1f, h * 0.1f), Size(w * 0.8f, h * 0.8f), CornerRadius(h * 0.1f))
                coilPath(w * 0.2f, w * 0.8f, h * 0.55f, 4, h * 0.22f, copper, h * 0.08f)
            }
            12 -> {
                drawRoundRect(body, Offset(w * 0.2f, h * 0.1f), Size(w * 0.6f, h * 0.8f), CornerRadius(h * 0.08f))
                drawCircle(Color(0xFF6AA0D6), h * 0.24f, Offset(cx, h * 0.5f))
                drawCircle(dark, h * 0.09f, Offset(cx, h * 0.5f))
            }
            13 -> {
                drawRoundRect(body, Offset(w * 0.06f, h * 0.32f), Size(w * 0.88f, h * 0.36f), CornerRadius(h * 0.18f))
                coilPath(w * 0.12f, w * 0.88f, h * 0.5f, 7, h * 0.16f, copper, h * 0.06f)
            }
            14 -> {
                drawRoundRect(body, Offset(w * 0.22f, h * 0.06f), Size(w * 0.56f, h * 0.88f), CornerRadius(h * 0.1f))
                drawCircle(Color(0xFFB87333), h * 0.24f, Offset(cx, h * 0.5f))
                drawLine(Color(0xFF222222), Offset(cx - h * 0.14f, h * 0.5f), Offset(cx + h * 0.14f, h * 0.5f), strokeWidth = h * 0.05f)
            }
            15 -> {
                drawLine(lead, Offset(0f, h * 0.7f), Offset(w * 0.15f, h * 0.7f), strokeWidth = h * 0.07f, cap = StrokeCap.Round)
                drawLine(lead, Offset(w * 0.85f, h * 0.7f), Offset(w, h * 0.7f), strokeWidth = h * 0.07f, cap = StrokeCap.Round)
                coilPath(w * 0.15f, w * 0.85f, h * 0.7f, 5, h * 0.25f, copper, h * 0.08f)
                drawLine(GColors.Amber, Offset(w * 0.2f, h * 0.95f), Offset(w * 0.8f, h * 0.1f), strokeWidth = h * 0.07f, cap = StrokeCap.Round)
            }
            16 -> {
                drawRoundRect(body, Offset(w * 0.12f, h * 0.1f), Size(w * 0.76f, h * 0.8f), CornerRadius(h * 0.1f))
                drawCircle(dark, h * 0.22f, Offset(w * 0.36f, h * 0.5f))
                drawCircle(dark, h * 0.22f, Offset(w * 0.64f, h * 0.5f))
            }
            else -> {
                drawRoundRect(body, Offset(w * 0.1f, h * 0.25f), Size(w * 0.8f, h * 0.5f), CornerRadius(h * 0.08f))
                for (i in 0 until 5) drawRect(Color(0xFF777777), Offset(w * (0.16f + 0.15f * i), h * 0.32f), Size(w * 0.1f, h * 0.36f))
            }
        }
    }
}
