package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.engine.BoardPart
import com.lantechbd.onemate.engine.BoardState
import com.lantechbd.onemate.engine.BoardWire
import com.lantechbd.onemate.engine.Dmm

// v0.1.354: the digital multimeter of the Electronics page. The readings come from engine/Dmm.kt; this file is the face of the meter.

private val LcdBack = Color(0xFFB7C6A3)
private val LcdInk = Color(0xFF1E2A14)

/** The words of the dial, in the order of [Dmm.Fn]. */
private fun fnName(fn: Dmm.Fn): String = when (fn) {
    Dmm.Fn.VDC -> "V DC"
    Dmm.Fn.VAC -> "V AC"
    Dmm.Fn.MVDC -> "mV DC"
    Dmm.Fn.ADC -> "A DC"
    Dmm.Fn.AAC -> "A AC"
    Dmm.Fn.MADC -> "mA DC"
    Dmm.Fn.MAAC -> "mA AC"
    Dmm.Fn.OHM -> "Ω"
    Dmm.Fn.CONT -> t("Cont.", "কন্টি.")
    Dmm.Fn.DIODE -> t("Diode", "ডায়োড")
    Dmm.Fn.CAP -> t("Cap", "ক্যাপ")
    Dmm.Fn.HZ -> "Hz"
    Dmm.Fn.DUTY -> t("Duty %", "ডিউটি %")
    Dmm.Fn.TEMP -> t("Temp", "তাপ")
}

private fun noteText(code: Int): String = when (code) {
    Dmm.N_NO_PROBE -> t("A probe is not on a wire or on a pin of a part.", "একটি প্রোব তার বা পার্টের পিনের উপর নেই।")
    Dmm.N_SHORT -> t("A voltage position with the red lead in a current jack: the meter shorts the circuit.", "ভোল্টের অবস্থানে লাল তার কারেন্ট জ্যাকে: মিটার সার্কিট শর্ট করছে।")
    Dmm.N_JACK -> t("Put the red lead in the matching jack: mA for mA, 10 A for A, V Ω for the rest. No current passes the meter now.", "লাল তার সঠিক জ্যাকে দিন: mA-র জন্য mA, A-র জন্য 10 A, বাকিগুলোর জন্য V Ω। এখন মিটারের ভেতর দিয়ে কারেন্ট যাচ্ছে না।")
    Dmm.N_FUSE_OPEN -> t("The fuse of this jack is blown. Press New fuse.", "এই জ্যাকের ফিউজ পুড়ে গেছে। নতুন ফিউজ চাপুন।")
    Dmm.N_FUSE_BLOWN -> t("Too much current: the fuse of this jack blew. Current is measured in series: open the circuit and put the probes on the two ends.", "বেশি কারেন্ট: এই জ্যাকের ফিউজ পুড়ে গেছে। কারেন্ট মাপতে হয় সিরিজে: সার্কিট খুলে দুই প্রান্তে প্রোব ধরুন।")
    Dmm.N_FLOATING -> t("The two probes touch parts that are not joined: no voltage between them.", "দুই প্রোব এমন জায়গায় যা জোড়া নেই: মাঝখানে ভোল্টেজ নেই।")
    Dmm.N_AC_ON_DC -> t("No AC here: this part of the circuit is DC (the board has no ripple).", "এখানে AC নেই: সার্কিটের এই অংশ DC (বোর্ডে রিপল ধরা হয় না)।")
    Dmm.N_DC_ON_AC -> t("No DC part here: this part is AC. Use the AC positions.", "এখানে DC অংশ নেই: এই অংশ AC। AC অবস্থান ব্যবহার করুন।")
    Dmm.N_NO_CAP -> t("No capacitor stands between the two probes.", "দুই প্রোবের মাঝখানে কোনো ক্যাপাসিটর নেই।")
    Dmm.N_NO_SENSOR -> t("Put a probe on a thermistor: the temperature probe reads it.", "একটি প্রোব থার্মিস্টরে ধরুন: তাপমাত্রার প্রোব সেটা পড়ে।")
    Dmm.N_NO_SIGNAL -> t("No clock, controller pin or AC source under the probes: 0 Hz (steady).", "প্রোবের নিচে ক্লক, কন্ট্রোলার পিন বা AC সোর্স নেই: ০ Hz (স্থির)।")
    Dmm.N_OPEN -> t("Open circuit, or too high to read.", "খোলা সার্কিট, বা পড়ার জন্য অনেক বেশি।")
    else -> ""
}

@Composable
private fun DmmChip(text: String, lit: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) = Box(
    modifier.height(34.dp).clip(RoundedCornerShape(10.dp)).background(if (lit) GColors.Amber else GColors.SurfaceHigh).clickable { onClick() }.padding(horizontal = 4.dp),
    contentAlignment = Alignment.Center,
) { BasicText(text, maxLines = 1, style = label(12, if (lit) GColors.Ink else GColors.TextPrimary, FontWeight.SemiBold)) }

/**
 * The multimeter. [red] and [black] are the grid points of the probes. [live] changes whenever the board is solved
 * again (so the reading follows the running circuit). [solve] solves a list of parts and wires the way the board is solved now.
 */
@Composable
internal fun DmmPanel(
    parts: List<BoardPart>, wires: List<BoardWire>, red: Pair<Int, Int>?, black: Pair<Int, Int>?, live: BoardState,
    solve: (List<BoardPart>, List<BoardWire>) -> BoardState, onClearProbes: () -> Unit,
) {
    var fn by remember { mutableStateOf(Dmm.Fn.VDC) }
    var jack by remember { mutableStateOf(Dmm.JACK_V) }
    var fuseMa by remember { mutableStateOf(false) }
    var fuseA by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf<Int?>(null) }
    var hold by remember { mutableStateOf<Dmm.Shown?>(null) }
    var rel by remember { mutableStateOf<Double?>(null) }
    var mm by remember { mutableStateOf(0) }          // 0 off, 1 MAX, 2 MIN
    var mmMax by remember { mutableStateOf(Double.NEGATIVE_INFINITY) }
    var mmMin by remember { mutableStateOf(Double.POSITIVE_INFINITY) }
    var fahrenheit by remember { mutableStateOf(false) }

    val result = remember(parts, wires, red, black, fn, jack, fuseMa, fuseA, live) {
        Dmm.measure(fn, jack, fuseMa, fuseA, parts, wires, red, black, solve)
    }
    // A fuse that blew stays blown until a new one is put in
    LaunchedEffect(result.blow) {
        if (result.blow == 1) fuseMa = true
        if (result.blow == 2) fuseA = true
    }
    // MAX and MIN follow the reading while they are on
    LaunchedEffect(result.value, result.blank, mm) {
        if (mm != 0 && !result.blank && !result.over) {
            if (result.value > mmMax) mmMax = result.value
            if (result.value < mmMin) mmMin = result.value
        }
    }
    fun clearMinMax() { mmMax = Double.NEGATIVE_INFINITY; mmMin = Double.POSITIVE_INFINITY }

    val usedResult = when {
        mm == 1 && mmMax > Double.NEGATIVE_INFINITY -> Dmm.Result(mmMax)
        mm == 2 && mmMin < Double.POSITIVE_INFINITY -> Dmm.Result(mmMin)
        else -> result
    }
    val liveShown = Dmm.show(fn, usedResult, manual, fahrenheit, rel ?: 0.0)
    val shown = hold ?: liveShown
    val listSize = Dmm.ranges(fn).size

    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(GColors.Surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(t("Digital multimeter", "ডিজিটাল মাল্টিমিটার"), style = label(15, GColors.TextPrimary, FontWeight.Bold))
        if (red == null || black == null) BasicText(
            if (red == null) t("Tap a point of the board for the RED probe, then another for the BLACK probe.", "বোর্ডের একটা বিন্দুতে ট্যাপ করুন (লাল প্রোব), তারপর আরেকটায় (কালো প্রোব)।")
            else t("Now tap the second point for the BLACK probe.", "এবার দ্বিতীয় বিন্দুতে ট্যাপ করুন (কালো প্রোব)।"),
            style = label(12, GColors.AmberText, FontWeight.SemiBold),
        )

        // The screen
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(LcdBack).padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText(if (manual == null) "AUTO" else "MANUAL", style = label(10, LcdInk, FontWeight.Bold))
                if (hold != null) BasicText("HOLD", style = label(10, LcdInk, FontWeight.Bold))
                if (rel != null) BasicText("REL Δ", style = label(10, LcdInk, FontWeight.Bold))
                if (mm == 1) BasicText("MAX", style = label(10, LcdInk, FontWeight.Bold))
                if (mm == 2) BasicText("MIN", style = label(10, LcdInk, FontWeight.Bold))
                if (result.beep) BasicText("))) BEEP", style = label(10, LcdInk, FontWeight.Bold))
                if (fuseMa || fuseA) BasicText("FUSE", style = label(10, LcdInk, FontWeight.Bold))
                Spacer(Modifier.weight(1f))
                BasicText(fnName(fn), style = label(10, LcdInk, FontWeight.Bold))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Spacer(Modifier.weight(1f))
                BasicText(shown.text, maxLines = 1, style = label(40, LcdInk, FontWeight.Bold))
                BasicText(" " + shown.unit, maxLines = 1, style = label(18, LcdInk, FontWeight.Bold), modifier = Modifier.padding(bottom = 6.dp))
            }
            // The bar graph: 40 small blocks, lit up to the share of the range
            Canvas(Modifier.fillMaxWidth().height(8.dp)) {
                val n = 40
                val gap = 2.dp.toPx()
                val w = (size.width - gap * (n - 1)) / n
                val lit = (shown.bar * n).toInt()
                for (k in 0 until n) drawRoundRect(if (k < lit) LcdInk else LcdInk.copy(alpha = 0.12f), Offset(k * (w + gap), 0f), Size(w, size.height), CornerRadius(1.5.dp.toPx()))
            }
        }
        val note = noteText(result.note)
        if (note.isNotEmpty()) BasicText(note, style = label(11, if (result.note == Dmm.N_SHORT || result.note == Dmm.N_FUSE_BLOWN) Color(0xFFF0553F) else GColors.TextSecondary, FontWeight.SemiBold))

        // The dial: tapping a word moves the dial there
        val all = Dmm.Fn.entries
        for (line in all.chunked(4)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (f in line) DmmChip(fnName(f), fn == f, Modifier.weight(1f)) {
                fn = f; manual = null; hold = null; rel = null; mm = 0; clearMinMax()
                // The red lead is put in the jack the position needs
                jack = Dmm.jackOf(f)
            }
            repeat(4 - line.size) { Spacer(Modifier.weight(1f)) }
        }
        // The red lead jack: wrong jacks do what they do on a real meter
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("Red lead in", "লাল তার"), style = label(11, GColors.TextSecondary), modifier = Modifier.width(74.dp))
            DmmChip("V Ω", jack == Dmm.JACK_V, Modifier.weight(1f)) { jack = Dmm.JACK_V }
            DmmChip("mA" + if (fuseMa) " ✕" else "", jack == Dmm.JACK_MA, Modifier.weight(1f)) { jack = Dmm.JACK_MA }
            DmmChip("10 A" + if (fuseA) " ✕" else "", jack == Dmm.JACK_A, Modifier.weight(1f)) { jack = Dmm.JACK_A }
        }
        // The buttons
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DmmChip("HOLD", hold != null, Modifier.weight(1f)) { hold = if (hold != null) null else liveShown }
            DmmChip("REL", rel != null, Modifier.weight(1f)) { rel = if (rel != null) null else (if (result.blank || result.over) null else result.value) }
            DmmChip(if (mm == 1) "MAX" else if (mm == 2) "MIN" else "MAX/MIN", mm != 0, Modifier.weight(1f)) { mm = (mm + 1) % 3; clearMinMax() }
            DmmChip(if (manual == null) "AUTO" else t("RANGE ", "রেঞ্জ ") + (manual!! + 1) + "/" + listSize, manual != null, Modifier.weight(1f)) {
                // A tap goes to the next range by hand; after the last it goes back to auto
                manual = when { manual == null -> liveShown.range; manual!! + 1 >= listSize -> null; else -> manual!! + 1 }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (fn == Dmm.Fn.TEMP) DmmChip(if (fahrenheit) "°F" else "°C", false, Modifier.weight(1f)) { fahrenheit = !fahrenheit }
            if (fuseMa || fuseA) DmmChip(t("New fuse", "নতুন ফিউজ"), true, Modifier.weight(1f)) { fuseMa = false; fuseA = false }
            DmmChip(t("Clear probes", "প্রোব সরান"), false, Modifier.weight(1f)) { onClearProbes() }
        }
        if (red != null && black != null) BasicText(
            t("Red probe ", "লাল প্রোব ") + red.first + "," + red.second + t("   ·   Black probe ", "   ·   কালো প্রোব ") + black.first + "," + black.second,
            style = label(11, GColors.TextSecondary),
        )
        BasicText(
            when (fn) {
                Dmm.Fn.ADC, Dmm.Fn.AAC, Dmm.Fn.MADC, Dmm.Fn.MAAC -> t("Current is measured in series: open the circuit (cut a wire or open a switch) and put the probes on the two ends. Red lead in the mA or 10 A jack.", "কারেন্ট মাপা হয় সিরিজে: সার্কিট খুলুন (তার কাটুন বা সুইচ খুলুন) এবং দুই প্রান্তে প্রোব ধরুন। লাল তার mA বা 10 A জ্যাকে।")
                Dmm.Fn.OHM, Dmm.Fn.CONT, Dmm.Fn.DIODE -> t("The circuit must be off: the sources of the board are taken out while the meter measures. Diode test: red on the anode.", "সার্কিট বন্ধ থাকতে হবে: মাপার সময় বোর্ডের সোর্সগুলো সরিয়ে রাখা হয়। ডায়োড টেস্ট: লাল প্রোব অ্যানোডে।")
                Dmm.Fn.CAP -> t("Put the probes on the two pins of a capacitor.", "দুই প্রোব ক্যাপাসিটরের দুই পিনে ধরুন।")
                Dmm.Fn.HZ, Dmm.Fn.DUTY -> t("Put a probe on the output of a clock, a pin D1 to D4 of a controller board with a program, or the AC source.", "একটি প্রোব ক্লকের আউটপুটে, প্রোগ্রামসহ কন্ট্রোলারের D1–D4 পিনে, বা AC সোর্সে ধরুন।")
                Dmm.Fn.TEMP -> t("Put a probe on a thermistor.", "একটি প্রোব থার্মিস্টরে ধরুন।")
                else -> t("Voltage is measured across: the two probes on the two points. The meter takes 10 MΩ from the circuit.", "ভোল্টেজ মাপা হয় আড়াআড়ি: দুই প্রোব দুই বিন্দুতে। মিটার সার্কিট থেকে 10 MΩ নেয়।")
            },
            style = label(11, GColors.TextSecondary),
        )
        BasicText(
            t("Meter model: mA jack 1 Ω, fuse 1 A; 10 A jack 0.01 Ω, fuse 10 A. AC is the steady RMS value the board solves; ripple, waveform and transistor gain are not modelled.", "মিটারের মডেল: mA জ্যাক 1 Ω, ফিউজ 1 A; 10 A জ্যাক 0.01 Ω, ফিউজ 10 A। AC হলো বোর্ডের হিসাব করা স্থির RMS মান; রিপল, তরঙ্গরূপ ও ট্রানজিস্টরের গেইন ধরা হয় না।"),
            style = label(10, GColors.TextSecondary),
        )
    }
}
