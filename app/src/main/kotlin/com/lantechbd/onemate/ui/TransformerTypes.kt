package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * v0.1.245: kinds of transformer for the transformer page, in the same way as the resistor, capacitor and inductor kinds.
 * [look] picks the drawing: 0 laminated E-I core, 1 ring (toroid), 2 three legs, 3 small ferrite part.
 * [cat] is the group of the list: 0 popular, 1 less used, 2 rare and industrial.
 */
internal class XfType(val en: String, val bn: String, val noteEn: String, val noteBn: String, val look: Int, val cat: Int)

internal val XF_TYPES = listOf(
    XfType("Step-down E-I (laminated)", "Step-down E-I (laminated)", "Common 50/60 Hz", "সাধারণ ৫০/৬০ Hz", 0, 0),
    XfType("Toroidal", "Toroidal", "Low hum, audio and power", "কম গুঞ্জন, অডিও/পাওয়ার", 1, 0),
    XfType("Encapsulated PCB (potted)", "Encapsulated PCB (potted)", "Small, on the board", "বোর্ডে বসানো, ছোট", 3, 0),
    XfType("Center-tapped", "Center-tapped", "Middle tap, rectifier", "মাঝখানে ট্যাপ, রেকটিফায়ার", 0, 0),
    XfType("Isolation", "Isolation", "1:1, safety separation", "১:১, নিরাপত্তা বিচ্ছিন্ন", 0, 0),
    XfType("SMPS / ferrite (high-frequency)", "SMPS / ferrite (high-frequency)", "Small, light, kHz", "ছোট, হালকা, kHz", 3, 0),
    XfType("Wall adapter / doorbell", "Wall adapter / doorbell", "Small plug-in", "ছোট প্লাগ-ইন", 0, 0),
    XfType("Step-up", "Step-up", "Raises the voltage", "ভোল্টেজ বাড়ায়", 0, 0),
    XfType("Autotransformer / Variac", "Autotransformer / Variac", "Voltage can be changed, no isolation", "ভোল্টেজ বদলানো যায়, আইসোলেশন নেই", 1, 1),
    XfType("Audio transformer", "Audio transformer", "Audio matching", "অডিও ম্যাচিং", 0, 1),
    XfType("Current transformer (CT)", "Current transformer (CT)", "Measures current", "কারেন্ট মাপা", 1, 1),
    XfType("Potential transformer (PT/VT)", "Potential transformer (PT/VT)", "Measures voltage", "ভোল্টেজ মাপা", 0, 1),
    XfType("Three-phase", "Three-phase", "Three phases", "তিন ফেজ", 2, 1),
    XfType("Control transformer", "Control transformer", "Control panels", "কন্ট্রোল প্যানেল", 0, 1),
    XfType("Split-bobbin", "Split-bobbin", "More isolation", "বেশি আইসোলেশন", 0, 1),
    XfType("R-core", "R-core", "Low leakage", "কম লিকেজ", 0, 1),
    XfType("Flyback", "Flyback", "SMPS and old CRT", "SMPS/পুরোনো CRT", 3, 1),
    XfType("Shell-type core", "Shell-type core", "Three-leg core, coil in the middle", "তিন বাহুর কোর, মাঝে কয়েল", 0, 1),
    XfType("Core-type", "Core-type", "Coils on two legs", "দুই বাহুতে কয়েল", 0, 1),
    XfType("C-core / cut-core", "C-core / cut-core", "Cut core, fitted around", "কেটে বসানো কোর", 0, 1),
    XfType("Forward converter", "Forward converter", "SMPS forward", "SMPS-এর ফরোয়ার্ড", 3, 1),
    XfType("Current-sense (small)", "Current-sense (small)", "Current sensing in SMPS", "SMPS কারেন্ট মাপা", 3, 1),
    XfType("Distribution (pole-mounted)", "Distribution (pole-mounted)", "Street line", "পাড়ার লাইন", 2, 2),
    XfType("Power (oil-immersed)", "Power (oil-immersed)", "Power transmission", "বিদ্যুৎ সঞ্চালন", 2, 2),
    XfType("Dry-type (cast resin)", "Dry-type (cast resin)", "Indoors, fire-safe", "ঘরের ভেতর, আগুন-নিরাপদ", 2, 2),
    XfType("Welding transformer", "Welding transformer", "Large current, low volts", "বড় কারেন্ট, কম ভোল্ট", 0, 2),
    XfType("Rectifier transformer", "Rectifier transformer", "DC drives, electrolysis", "DC ড্রাইভ/ইলেকট্রোলাইসিস", 2, 2),
    XfType("Pulse / gate-drive", "Pulse / gate-drive", "Drive and isolation", "ড্রাইভ ও আইসোলেশন", 3, 2),
    XfType("RF / balun", "RF / balun", "Radio matching", "রেডিও ম্যাচিং", 1, 2),
    XfType("Amorphous-core", "Amorphous-core", "Very low loss", "খুব কম লস", 0, 2),
    XfType("Planar (PCB)", "Planar (PCB)", "Thin, high frequency", "পাতলা, উচ্চ ফ্রিকোয়েন্সি", 3, 2),
    XfType("Zero-sequence CT (core-balance)", "Zero-sequence CT (core-balance)", "Earth leakage sensing", "আর্থ লিকেজ মাপা", 1, 2),
    XfType("Bushing CT", "Bushing CT", "On large transformers", "বড় ট্রান্সফরমারের গায়ে", 1, 2),
    XfType("Phase-shifting", "Phase-shifting", "Changes the phase angle", "ফেজ কোণ বদলায়", 2, 2),
    XfType("Zig-zag (earthing)", "Zig-zag (earthing)", "Makes a neutral", "নিউট্রাল তৈরি", 2, 2),
    XfType("Scott-T", "Scott-T", "3 phase to 2 phase", "৩ ফেজ ↔ ২ ফেজ", 2, 2),
    XfType("Auto-booster / regulating", "Auto-booster / regulating", "Small voltage boost or cut", "ভোল্টেজ সামান্য বাড়ায়/কমায়", 1, 2),
    XfType("Traction (railway)", "Traction (railway)", "Railway engines", "রেল ইঞ্জিন", 2, 2),
    XfType("Marine", "Marine", "Ships", "জাহাজ", 0, 2),
    XfType("Line / mic input", "Line / mic input", "Audio line", "অডিও লাইন", 0, 2),
    XfType("Output (valve amp)", "Output (valve amp)", "Valve amplifier", "ভাল্ভ অ্যামপ্লিফায়ার", 0, 2),
    XfType("Telephone / data-line", "Telephone / data-line", "Ethernet magnetics", "Ethernet magnetics", 3, 2),
    XfType("Medical-grade isolation", "Medical-grade isolation", "Hospital isolation", "হাসপাতাল আইসোলেশন", 0, 2),
    XfType("Hospital IT-system", "Hospital IT-system", "Operation theatre", "অপারেশন থিয়েটার", 0, 2),
    XfType("VFD isolation", "VFD isolation", "Drive isolation", "ড্রাইভ আইসোলেশন", 2, 2),
    XfType("Pad-mount", "Pad-mount", "Box on the ground", "মাটির উপর বাক্স", 2, 2),
    XfType("Submersible", "Submersible", "Under water", "পানির নিচে", 2, 2),
    XfType("Solar inverter", "Solar inverter", "Solar", "সোলার", 0, 2),
    XfType("Wireless-charging coil pair", "Wireless-charging coil pair", "Two coils, no core", "দুটি কয়েল, কোর ছাড়া", 3, 2),
)

/** Names of the groups of the transformer list. */
internal fun xfCatName(cat: Int): String = when (cat) {
    0 -> t("POPULAR", "বহুল ব্যবহৃত")
    1 -> t("LESS USED · SPECIFIC JOBS", "কম ব্যবহৃত · নির্দিষ্ট কাজ")
    else -> t("RARE · SPECIAL AND INDUSTRIAL", "বিরল · বিশেষ ও শিল্প")
}

/** State of the transformer page: the chosen kind and the VA rating (0 means automatic). */
internal class XfState {
    var type by mutableStateOf(0)
    var rating by mutableStateOf(0.0)
}

/** Places of kinds in [XF_TYPES] that need a special line on the page. */
internal val XF_CURRENT_KINDS = setOf(10, 31, 32)
internal val XF_NO_ISOLATION = setOf(8, 36)
internal val XF_HIGH_FREQ = setOf(5, 16, 20, 21, 27, 28, 30, 41, 48)

/** Draws one transformer of the given look inside the area of the modifier. */
@androidx.compose.runtime.Composable
internal fun XfDrawing(modifier: Modifier, look: Int) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val iron = Color(0xFF8A8F98)
        val ironDark = Color(0xFF5E636B)
        val copper = Color(0xFFD98A3A)
        val st = h * 0.07f
        when (look) {
            1 -> {
                // Ring core with two windings
                val cx = w / 2f
                val cy = h / 2f
                val rr = Math.min(w, h) * 0.36f
                drawCircle(iron, rr, Offset(cx, cy), style = Stroke(width = rr * 0.5f))
                for (i in 0 until 9) {
                    val a = Math.PI * 2.0 * i / 9.0
                    val p = Offset(cx + (rr * Math.cos(a)).toFloat(), cy + (rr * Math.sin(a)).toFloat())
                    drawCircle(if (i < 5) copper else Color(0xFFE8B070), rr * 0.2f, p)
                }
            }
            2 -> {
                // Three legs, a coil on each
                drawRoundRect(iron, Offset(w * 0.1f, h * 0.08f), Size(w * 0.8f, h * 0.84f), CornerRadius(h * 0.06f))
                drawRoundRect(Color(0xFF14161A), Offset(w * 0.2f, h * 0.22f), Size(w * 0.14f, h * 0.56f))
                drawRoundRect(Color(0xFF14161A), Offset(w * 0.43f, h * 0.22f), Size(w * 0.14f, h * 0.56f))
                drawRoundRect(Color(0xFF14161A), Offset(w * 0.66f, h * 0.22f), Size(w * 0.14f, h * 0.56f))
                for (c in listOf(0.2f, 0.43f, 0.66f)) {
                    drawRoundRect(copper, Offset(w * (c - 0.04f), h * 0.3f), Size(w * 0.22f, h * 0.4f), CornerRadius(h * 0.05f))
                }
            }
            3 -> {
                // Small ferrite part with pins
                drawRoundRect(ironDark, Offset(w * 0.2f, h * 0.18f), Size(w * 0.6f, h * 0.56f), CornerRadius(h * 0.08f))
                drawRoundRect(copper, Offset(w * 0.3f, h * 0.28f), Size(w * 0.4f, h * 0.36f), CornerRadius(h * 0.06f))
                for (i in 0 until 4) {
                    val x = w * (0.28f + 0.15f * i)
                    drawLine(Color(0xFFC9CCD1), Offset(x, h * 0.74f), Offset(x, h * 0.92f), strokeWidth = st * 0.6f, cap = StrokeCap.Round)
                }
            }
            else -> {
                // Laminated E-I core, primary on the left leg and secondary on the right leg
                drawRoundRect(iron, Offset(w * 0.1f, h * 0.08f), Size(w * 0.8f, h * 0.84f), CornerRadius(h * 0.06f))
                drawRoundRect(Color(0xFF14161A), Offset(w * 0.24f, h * 0.2f), Size(w * 0.2f, h * 0.6f))
                drawRoundRect(Color(0xFF14161A), Offset(w * 0.56f, h * 0.2f), Size(w * 0.2f, h * 0.6f))
                drawRoundRect(copper, Offset(w * 0.2f, h * 0.28f), Size(w * 0.28f, h * 0.44f), CornerRadius(h * 0.05f))
                drawRoundRect(Color(0xFFE8B070), Offset(w * 0.52f, h * 0.28f), Size(w * 0.28f, h * 0.44f), CornerRadius(h * 0.05f))
                val gap = Path()
                gap.moveTo(w * 0.5f, h * 0.1f)
                gap.lineTo(w * 0.5f, h * 0.9f)
                drawPath(gap, ironDark, style = Stroke(width = 1f))
            }
        }
    }
}
