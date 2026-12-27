package com.lantechbd.onemate.ui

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** v0.1.252: the "reference only" text shown by the warning icon and under the advice steps of the Ohm page. */
internal fun referenceEn() =
    "These figures are general guidance for learning and quick estimating. They are not professional, engineering or legal advice, " +
        "and not a design or a certificate. Rules differ by country and site. The app and its developer are not responsible for any loss, " +
        "damage or injury from using them. Always follow the local electrical code, and have a licensed electrician check and do the work."

internal fun referenceBn() =
    "এই মানগুলো শেখা ও দ্রুত আন্দাজের জন্য সাধারণ নির্দেশনা। এটা পেশাদার, ইঞ্জিনিয়ারিং বা আইনি পরামর্শ নয়, কোনো ডিজাইন বা সনদও নয়। " +
        "নিয়ম দেশ ও জায়গাভেদে আলাদা। এই মান ব্যবহারে কোনো ক্ষতি, দুর্ঘটনা বা আঘাতের দায় অ্যাপ বা ডেভেলপারের নয়। " +
        "সবসময় স্থানীয় বৈদ্যুতিক নিয়ম মানুন এবং কাজ লাইসেন্সপ্রাপ্ত ইলেকট্রিশিয়ানকে দিয়ে দেখিয়ে নিন ও করান।"

/** v0.1.414 (sample E188-1): the warning sign is warning yellow in the light look, the amber otherwise. */
internal val WarnInk: androidx.compose.ui.graphics.Color get() = if (WhiteLook.on) androidx.compose.ui.graphics.Color(0xFFF2A900) else GColors.Amber

/** A small warning triangle without a box; a tap opens the reference-only note. Sits on the Ohm / More row or in the tool header. */
@Composable
internal fun RefNoteIcon(boxed: Boolean = false, tint: androidx.compose.ui.graphics.Color = WarnInk, cell: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    // v0.1.255: on the Ohm / More row the icon sits in a small rounded box like the chips (no outline)
    val shapeMod = if (cell) Modifier.size(width = 38.dp, height = 36.dp) else if (boxed) Modifier.size(width = 44.dp, height = 40.dp).clip(RoundedCornerShape(14.dp)).background(GColors.Surface) else Modifier.size(36.dp)
    Box(shapeMod.clickable { open = true }, contentAlignment = Alignment.Center) {
        SvgIcon(listOf("M12 4L21.5 20H2.5z", "M12 10v4.5", "M12 17.4h.01"), if (cell) 22.dp else 26.dp, tint, if (WhiteLook.on) 1.8f else 2f) // v0.1.412 (E171): blue, stroke 1.8 in the light look
    }
    if (open) RefNoteDialog { open = false }
}

/** v0.1.432: the reference-only note on its own, so a menu can open it too. */
@Composable
internal fun RefNoteDialog(onClose: () -> Unit) {
    run {
        MouseDialog(onClose, sidePadding = 14.dp) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(GColors.Surface).blockTaps().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SvgIcon(listOf("M12 4L21.5 20H2.5z", "M12 10v4.5", "M12 17.4h.01"), 28.dp, GColors.Amber, 2f)
                    BasicText(t("Reference only", "শুধু রেফারেন্সের জন্য"), style = slabel(18, GColors.Amber, FontWeight.Bold))
                }
                BasicText(t(referenceEn(), referenceBn()), style = slabel(13, GColors.TextPrimary))
                Box(
                    Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(14.dp)).background(AccentFill).clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) { BasicText(t("Got it", "বুঝেছি"), style = slabel(15, AccentInk, FontWeight.Bold)) }
            }
        }
    }
}

/** The same note as a small card below the advice steps (not foldable, so it cannot be hidden). */
@Composable
internal fun ReferenceNoteCard() {
    if (WhiteLook.on) {
        // v0.1.382 (sample E92): one short line; a tap opens the full text and a second tap folds it again
        var open by remember { mutableStateOf(false) }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { open = !open }.padding(horizontal = 4.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SvgIcon(listOf("M12 4L21.5 20H2.5z", "M12 10v4.5", "M12 17.4h.01"), 15.dp, GColors.Amber, 2f)
                BasicText(
                    androidx.compose.ui.text.buildAnnotatedString {
                        withStyle(androidx.compose.ui.text.SpanStyle(color = Color(0xFFB86200), fontWeight = FontWeight.Medium)) { append(t("Reference only", "শুধু রেফারেন্সের জন্য")) }
                        if (!open) withStyle(androidx.compose.ui.text.SpanStyle(color = Color(0xFF8A9099))) { append(t(" · general guidance, not professional advice. Tap to read.", " · সাধারণ ধারণা, পেশাদার পরামর্শ নয়। পড়তে চাপুন।")) }
                    },
                    style = slabel(11, Color(0xFF8A9099)),
                )
            }
            if (open) BasicText(t(referenceEn(), referenceBn()), modifier = Modifier.padding(top = 4.dp), style = slabel(11, GColors.TextSecondary))
        }
        return
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SvgIcon(listOf("M12 4L21.5 20H2.5z", "M12 10v4.5", "M12 17.4h.01"), 18.dp, GColors.Amber, 2f)
            BasicText(t("Reference only", "শুধু রেফারেন্সের জন্য"), style = slabel(13, GColors.Amber, FontWeight.Bold))
        }
        BasicText(t(referenceEn(), referenceBn()), style = slabel(11, GColors.TextSecondary))
    }
}

/** v0.1.284: the wording Google Play asks of an app with medical calculators that is not a regulated medical device. */
internal fun medicalNoteEn() =
    "For reference and learning only. OneMate is not a medical device and does not diagnose, treat, cure, or prevent any medical condition. " +
        "Always consult a qualified healthcare professional for medical advice, diagnosis or treatment."

internal fun medicalNoteBn() =
    "শুধু তথ্য ও শেখার জন্য। OneMate কোনো চিকিৎসা-যন্ত্র নয় এবং কোনো রোগ নির্ণয়, চিকিৎসা, নিরাময় বা প্রতিরোধ করে না। " +
        "চিকিৎসা-সংক্রান্ত পরামর্শ, রোগ নির্ণয় বা চিকিৎসার জন্য সবসময় যোগ্য স্বাস্থ্য-পেশাজীবীর পরামর্শ নিন।"

/** The medical note as a small line under the header of every medical calculator page. */
@Composable
internal fun MedicalNoteLine() {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(GColors.SurfaceHigh).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SvgIcon(listOf("M12 4L21.5 20H2.5z", "M12 10v4.5", "M12 17.4h.01"), 16.dp, GColors.Amber, 2f)
        BasicText(t(medicalNoteEn(), medicalNoteBn()), style = slabel(10, GColors.TextSecondary), modifier = Modifier.weight(1f))
    }
}
