package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The rate a minute from [taps] taps of which the first came at [first] and the last at [last] (milliseconds); 0 until there are two taps. */
internal fun tapRate(taps: Int, first: Long, last: Long): Double = if (taps >= 2 && last > first) (taps - 1) * 60000.0 / (last - first) else 0.0

/**
 * Pulse and breathing counter: the user taps the big button once for every beat or breath and the rate a minute shows
 * at once. A pause of more than ten seconds starts a new count. Nothing is kept.
 */
@Composable
internal fun TapCountScreen(onBack: () -> Unit, help: String? = null) {
    var mode by remember { mutableStateOf(0) }
    var taps by remember { mutableStateOf(0) }
    var first by remember { mutableStateOf(0L) }
    var last by remember { mutableStateOf(0L) }
    val rate = tapRate(taps, first, last)
    val low = if (mode == 0) 60.0 else 12.0
    val high = if (mode == 0) 100.0 else 20.0
    // This page has no picture; an older one from another tool is cleared
    ReportResult(null)
    Column(
        modifier = Modifier.fillMaxSize().background(GColors.Background)
            .pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolHeader(t("Pulse and breathing", "নাড়ি ও শ্বাস"), onBack, help, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on)
        ToolChips(listOf(t("Pulse", "নাড়ি"), t("Breathing", "শ্বাস")), mode) { mode = it; taps = 0 }
        BasicText(
            if (mode == 0) t("Feel the pulse and tap the button once for every beat. Keep going for at least 15 beats.", "নাড়ি ধরুন, প্রতিটি স্পন্দনে একবার বোতাম চাপুন। অন্তত ১৫টা স্পন্দন পর্যন্ত চালিয়ে যান।")
            else t("Watch the chest and tap the button once for every breath in. Keep going for at least 10 breaths.", "বুকের ওঠানামা দেখুন, প্রতিটি শ্বাস নেওয়ায় একবার বোতাম চাপুন। অন্তত ১০টা শ্বাস পর্যন্ত চালিয়ে যান।"),
            style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily),
        )
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            BasicText(
                if (rate > 0.0) Math.round(rate).toString() else "–",
                style = TextStyle(color = GColors.TextPrimary, fontSize = 72.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
            )
            BasicText(t("a minute", "প্রতি মিনিটে"), style = TextStyle(color = GColors.TextSecondary, fontSize = 16.sp, fontFamily = InterFamily))
            BasicText(
                if (rate <= 0.0) t("Tap to start", "শুরু করতে চাপুন")
                else if (taps < 6) t("Keep tapping…", "চাপতে থাকুন…")
                else if (rate < low) t("Adult at rest: slow", "বিশ্রামে প্রাপ্তবয়স্ক: ধীর")
                else if (rate <= high) t("Adult at rest: normal", "বিশ্রামে প্রাপ্তবয়স্ক: স্বাভাবিক")
                else t("Adult at rest: fast", "বিশ্রামে প্রাপ্তবয়স্ক: দ্রুত"),
                modifier = Modifier.padding(top = 8.dp),
                style = TextStyle(color = GColors.AmberText, fontSize = 16.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
            )
            BasicText(
                t("Taps: ", "চাপ: ") + taps + (if (taps >= 2) "  ·  " + ((last - first) / 1000L) + " s" else ""),
                modifier = Modifier.padding(top = 4.dp),
                style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily),
            )
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(168.dp).clip(CircleShape).background(AccentFill).clickable {
                    val now = android.os.SystemClock.elapsedRealtime()
                    // A long pause means a new count
                    if (taps == 0 || now - last > 10000L) { taps = 1; first = now } else taps += 1
                    last = now
                },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(t("TAP", "চাপুন"), style = TextStyle(color = AccentInk, fontSize = 28.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
            }
        }
        Box(
            Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).clickable { taps = 0 },
            contentAlignment = Alignment.Center,
        ) {
            BasicText(t("Start again", "আবার শুরু"), style = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
        }
        BasicText(
            t("Normal at rest: pulse 60 to 100, breathing 12 to 20 a minute for an adult; children are faster. A reference only, not a diagnosis.", "বিশ্রামে স্বাভাবিক: প্রাপ্তবয়স্কের নাড়ি ৬০ থেকে ১০০, শ্বাস ১২ থেকে ২০ প্রতি মিনিটে; শিশুদের বেশি। শুধু রেফারেন্স, রোগ নির্ণয় নয়।"),
            style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
