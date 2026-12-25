package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.lantechbd.onemate.engine.Protect
import com.lantechbd.onemate.engine.SafeChoice

private enum class Tag { NEEDED, GOOD, OPTION, NO, OLD, MOTOR }

@Composable
private fun TagChip(tag: Tag) {
    // v0.1.382 (sample E92): soft colours in the simple light look
    val light = WhiteLook.on
    val (text, bg, fg) = if (light) when (tag) {
        Tag.NEEDED -> Triple(t("NEEDED", "দরকার"), Color(0xFFEAF1FE), Color(0xFF2F6FDB))
        Tag.GOOD -> Triple(t("GOOD CHOICE", "ভালো বিকল্প"), Color(0xFFE9F6EC), Color(0xFF1E8E3E))
        Tag.OPTION -> Triple(t("OPTION", "ঐচ্ছিক"), Color(0xFFFFF3E0), Color(0xFFB86200))
        Tag.NO -> Triple(t("NOT NEEDED", "লাগবে না"), Color(0xFFF1F3F6), Color(0xFF6B7079))
        Tag.OLD -> Triple(t("OLD · AVOID", "পুরনো · এড়ান"), Color(0xFFFDECEA), Color(0xFFD93025))
        Tag.MOTOR -> Triple(t("MOTORS ONLY", "শুধু মোটরে"), Color(0xFFFDECEA), Color(0xFFD93025))
    } else when (tag) {
        Tag.NEEDED -> Triple(t("NEEDED", "দরকার"), Color(0xFF1F3A2A), Color(0xFF5ED08A))
        Tag.GOOD -> Triple(t("GOOD CHOICE", "ভালো বিকল্প"), Color(0xFF1F3A2A), Color(0xFF5ED08A))
        Tag.OPTION -> Triple(t("OPTION", "ঐচ্ছিক"), Color(0xFF2A2A2A), Color(0xFF9A9A9A))
        Tag.NO -> Triple(t("NOT NEEDED", "লাগবে না"), Color(0xFF3A1614), Color(0xFFFF8A80))
        Tag.OLD -> Triple(t("OLD · AVOID", "পুরনো · এড়ান"), Color(0xFF3A1614), Color(0xFFFF8A80))
        Tag.MOTOR -> Triple(t("MOTORS ONLY", "শুধু মোটরে"), Color(0xFF3A1614), Color(0xFFFF8A80))
    }
    BasicText(text, maxLines = 1, softWrap = false, modifier = Modifier.clip(RoundedCornerShape(if (light) 6.dp else 8.dp)).background(bg).padding(horizontal = if (light) 6.dp else 8.dp, vertical = if (light) 3.dp else 2.dp), style = slabel(if (light) 9 else 10, fg, if (light) FontWeight.Bold else FontWeight.SemiBold))
}

@Composable
private fun Device(title: String, key: String, safe: SafeState, tag: Tag, about: String, content: @Composable () -> Unit = {}) {
    val shut = safe.folded[key] == true
    // v0.1.410 (sample E163-C): the light look puts each device on a white card with a soft shadow and a blue chevron
    if (WhiteLook.on) {
        val shape = RoundedCornerShape(20.dp)
        // v0.1.412 (sample E170-A): a pale card (no shadow) so the white rows with their shadows stand out
        Column(Modifier.fillMaxWidth().clip(shape).background(Color(0xFFF7F9FC)).padding(horizontal = 16.dp, vertical = 16.dp)) {
            Row(Modifier.fillMaxWidth().clickable { safe.folded[key] = !shut }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicText(title, modifier = Modifier.weight(1f), style = slabel(16, Color(0xFF22252B), FontWeight.SemiBold))
                TagChip(tag)
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(15.dp)).background(WhiteLook.EqSoft), contentAlignment = Alignment.Center) {
                    SvgIcon(listOf(if (shut) "M6 9l6 6 6-6" else "M6 15l6-6 6 6"), 16.dp, WhiteLook.BlueDeep, 2.4f)
                }
            }
            if (!shut) {
                BasicText(about, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp), style = slabel(13, Color(0xFF6B7079)))
                content()
            }
        }
        return
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth().clickable { safe.folded[key] = !shut }, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText(title, modifier = Modifier.weight(1f, fill = false), style = slabel(14, GColors.TextPrimary, FontWeight.Bold))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TagChip(tag)
                FoldMark(shut)
            }
        }
        if (!shut) {
            BasicText(about, style = slabel(11, GColors.TextSecondary))
            content()
        }
    }
}

/** v0.1.412: the small icon of a fact, by its name (English or Bangla). */
private fun factIcon(name: String): List<String> = when {
    "CURVE" in name || "কার্ভ" in name -> listOf("M3 17c4 0 5-10 9-10s5 10 9 10")
    "BREAKING" in name || "ব্রেকিং" in name -> listOf("M13 3L5 14h6l-1 7 8-11h-6z")
    "POLES" in name || "পোল" in name -> listOf("M9 3v5", "M15 3v5", "M6 8h12v4a6 6 0 0 1-12 0z", "M12 18v3")
    "SENSITIVITY" in name || "সংবেদন" in name -> listOf("M12 3s6 7 6 11a6 6 0 0 1-12 0c0-4 6-11 6-11z")
    "TYPE" in name || "ধরন" in name -> listOf("M4 7h16", "M4 12h10", "M4 17h13")
    else -> listOf("M4 15a8 8 0 0 1 16 0", "M12 15l4-5")
}

@Composable
private fun Fact(name: String, value: String, big: String? = null, sub: String? = null) {
    // v0.1.412 (sample E170-A): in the light look each fact is a white row with a soft shadow: an icon in a soft blue
    // square, the name, the main value big ([big], or the part before the brackets / semicolon / first dot) and the rest small
    if (WhiteLook.on) {
        val shape = RoundedCornerShape(16.dp)
        // [big] and [sub] are for the light rows only; the dark look keeps the whole [value]
        var main: String? = big
        var rest = sub ?: value
        if (main == null) {
            val br = value.lastIndexOf(" (")
            val semi = value.indexOf("; ")
            val dot = value.indexOf(" · ")
            when {
                br > 0 && value.endsWith(")") -> { main = value.substring(0, br); rest = value.substring(br + 2, value.length - 1) }
                semi > 0 -> { main = value.substring(0, semi); rest = value.substring(semi + 2) }
                dot in 1..10 -> { main = value.substring(0, dot); rest = value.substring(dot + 3) }
                value.length <= 14 -> { main = value; rest = "" }
            }
        }
        Row(
            Modifier.padding(top = 9.dp).fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(WhiteLook.EqSoft), contentAlignment = Alignment.Center) {
                SvgIcon(factIcon(name), 18.dp, WhiteLook.BlueDeep, 2f)
            }
            Column(Modifier.weight(1f)) {
                BasicText(name, style = slabel(10, Color(0xFF6B7079), FontWeight.SemiBold))
                if (main != null) {
                    BasicText(main, modifier = Modifier.padding(top = 2.dp), style = slabel(18, Color(0xFF22252B), FontWeight.Bold))
                    if (rest.isNotEmpty()) BasicText(rest, modifier = Modifier.padding(top = 2.dp), style = slabel(12, Color(0xFF6B7079)))
                } else BasicText(value, modifier = Modifier.padding(top = 2.dp), style = slabel(14, Color(0xFF22252B), FontWeight.SemiBold))
            }
        }
        return
    }
    Column(Modifier.padding(top = 4.dp)) {
        BasicText(name, style = slabel(10, GColors.TextSecondary))
        BasicText(value, style = slabel(13, GColors.TextPrimary, FontWeight.SemiBold))
    }
}

/**
 * Step 9 of the Ohm page: the protection devices for the load, with the size that fits it. [watts] is the load, [amps] the
 * current on the page. A three-phase supply is figured from the power at 400 V, power factor 1.
 */
@Composable
internal fun ProtectionPanel(watts: Double, amps: Double, safe: SafeState) {
    val current = if (safe.phase3) Protect.threePhaseAmps(watts, 400.0) else Math.abs(amps)
    val mcb = Protect.mcb(current)
    val rcd = if (mcb.isNaN()) Double.NaN else Protect.rcd(mcb)
    val big = Protect.needsMccb(current)
    val mccb = if (big) Protect.mccb(current) else Double.NaN
    val fuse = SafeChoice.fuse(current)
    val poles = if (safe.phase3) "4P (3P+N)" else "2P (1P+N)"
    val volt = if (safe.phase3) "400 V" else "220 V"
    Column(
        if (WhiteLook.on) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(GColors.Surface).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(if (WhiteLook.on) 10.dp else 8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip(t("1-phase 220 V", "একক-ফেজ ২২০ V"), !safe.phase3) { safe.phase3 = false }
            Chip(t("3-phase 400 V", "তিন-ফেজ ৪০০ V"), safe.phase3) { safe.phase3 = true }
        }
        BasicText(
            t("For your load: ", "আপনার লোডের জন্য: ") + volt + ", " + sf(Math.round(current * 1000.0) / 1000.0) + " A, " + sf(Math.round(watts * 10.0) / 10.0) + " W.",
            style = slabel(12, GColors.TextSecondary),
        )
        val chain = if (big) t("Isolator → MCCB ", "আইসোলেটর → MCCB ") + (if (mccb.isNaN()) "" else sf(mccb) + " A") + " → RCD 30 mA → " + t("Load", "লোড")
        else t("Isolator → MCB ", "আইসোলেটর → MCB ") + (if (mcb.isNaN()) "" else sf(mcb) + " A") + " → RCBO / RCCB 30 mA → " + t("Load", "লোড")
        // v0.1.401 (sample E158-2): the light look shows the chain as cards from the meter to the load
        if (WhiteLook.on) ProtectChainLight(watts, current, if (big) mccb else mcb, big, rcd, poles, safe)
        else BasicText(chain, style = slabel(14, GColors.Amber, FontWeight.Bold))
        FoldBar(listOf("p_mcb", "p_mccb", "p_rcd", "p_rcbo", "p_fuse", "p_mccb2", "p_elcb", "p_spd", "p_relay", "p_iso"), safe)
        BasicText(t("An SPD (surge protector) sits at the main board, before these.", "মেইন বোর্ডে এগুলোর আগে SPD (সার্জ প্রটেক্টর) থাকে।"), style = slabel(11, GColors.TextSecondary))

        if (!big) {
            Device(
                t("MCB (miniature breaker)", "MCB (মিনিয়েচার ব্রেকার)"), "p_mcb", safe, Tag.NEEDED,
                t("Cuts the supply on overload and on short circuit. Resets by hand. Does not protect against earth leakage.", "ওভারলোড ও শর্ট সার্কিটে সাপ্লাই কেটে দেয়। হাতে রিসেট হয়। আর্থ লিকেজ থেকে রক্ষা করে না।"),
            ) {
                Fact(t("RATING FOR YOU", "আপনার জন্য রেটিং"), if (mcb.isNaN()) t("above the list", "তালিকার উপরে") else sf(mcb) + " A " + t("(sizes 6, 10, 16, 20, 25, 32, 40, 50, 63, 80, 100, 125 A)", "(সাইজ ৬, ১০, ১৬, ২০, ২৫, ৩২, ৪০, ৫০, ৬৩, ৮০, ১০০, ১২৫ A)"))
                Fact(t("CURVE", "কার্ভ"), t("B for heaters and resistors · C for general use and small motors · D for big inrush", "B হিটার ও রেজিস্টরে · C সাধারণ ও ছোট মোটরে · D বড় স্টার্টিং কারেন্টে"), big = "B · C · D")
                Fact(t("BREAKING CAPACITY", "ব্রেকিং ক্যাপাসিটি"), t("6 kA for a home; it must be above the fault current at your point", "বাসায় 6 kA; আপনার জায়গার ফল্ট কারেন্টের চেয়ে বেশি হতে হবে"), big = "6 kA", sub = t("for a home; it must be above the fault current at your point", "বাসায়; আপনার জায়গার ফল্ট কারেন্টের চেয়ে বেশি হতে হবে"))
                Fact(t("POLES", "পোল"), poles)
                if (!mcb.isNaN()) {
                    val air = SafeChoice.wire(mcb, false, false, 0.0)
                    val con = SafeChoice.wire(mcb, false, true, 0.0)
                    val good = SafeChoice.wire(Math.abs(amps).let { if (safe.phase3) current else it }, false, safe.conduit, 0.0)
                    if (air != null && con != null && !air.tooBig && !con.tooBig) {
                        val warn = good != null && !good.tooBig && mcb > good.goodAmps
                        BasicText(
                            modifier = if (WhiteLook.on) Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(if (warn) Color(0xFFFDECEA) else WhiteLook.EqSoft).padding(horizontal = 12.dp, vertical = 9.dp) else Modifier,
                            text = t("Wire for this MCB: at least ", "এই MCB-র জন্য তার: কমপক্ষে ") + sf(air.minArea) + " mm² " + t("(open air) or ", "(ফাঁকা) বা ") + sf(con.minArea) + " mm² " + t("(conduit).", "(কন্ডুইট)।") +
                                (if (good != null && !good.tooBig && mcb > good.goodAmps) " " + t("This MCB is bigger than a wire chosen for the load alone can carry (step 7).", "শুধু লোডের জন্য বাছা তার (ধাপ ৭) এই MCB-র চেয়ে কম বহন করে।") else ""),
                            style = if (WhiteLook.on) slabel(13, if (warn) Color(0xFFD93025) else WhiteLook.BlueDeep, FontWeight.Medium) else slabel(11, if (warn) RedText else GColors.TextSecondary),
                        )
                    }
                    // v0.1.414 (samples E188-2, E189): what is written on the front of this MCB, and what each mark means
                    if (WhiteLook.on) McbFaceLight("C" + sf(mcb), if (safe.phase3) "4P" else "2P")
                }
            }
        } else {
            Device(
                t("MCCB (moulded case)", "MCCB (মোল্ডেড কেস)"), "p_mccb", safe, Tag.NEEDED,
                t("For big loads. Adjustable overload and short-circuit trip.", "বড় লোডের জন্য। ওভারলোড ও শর্ট সার্কিটের ট্রিপ অ্যাডজাস্ট করা যায়।"),
            ) {
                Fact(t("RATING FOR YOU", "আপনার জন্য রেটিং"), if (mccb.isNaN()) t("above the list", "তালিকার উপরে") else sf(mccb) + " A " + t("(160, 200, 250, 400, 630, 800, 1000, 1250, 1600 A)", "(১৬০, ২০০, ২৫০, ৪০০, ৬৩০, ৮০০, ১০০০, ১২৫০, ১৬০০ A)"))
                Fact(t("BREAKING CAPACITY", "ব্রেকিং ক্যাপাসিটি"), t("16 to 100 kA; above the fault current at your point", "১৬ থেকে ১০০ kA; আপনার জায়গার ফল্ট কারেন্টের উপরে"))
                Fact(t("POLES", "পোল"), if (safe.phase3) "3P / 4P" else "2P")
            }
        }
        Device(
            t("RCCB / RCD (leakage breaker)", "RCCB / RCD (লিকেজ ব্রেকার)"), "p_rcd", safe, Tag.NEEDED,
            t("Cuts the supply when current leaks to earth (a person or a damaged wire). It has no overload or short-circuit protection, so an MCB or fuse goes before it.", "আর্থে কারেন্ট লিক করলে (মানুষ বা নষ্ট তার) সাপ্লাই কেটে দেয়। ওভারলোড বা শর্ট সার্কিট সুরক্ষা নেই, তাই আগে MCB বা ফিউজ লাগে।"),
        ) {
            Fact(t("SENSITIVITY", "সংবেদনশীলতা"), t("30 mA for people · 100 / 300 mA for fire and equipment", "মানুষের জন্য 30 mA · আগুন ও যন্ত্রের জন্য 100 / 300 mA"), big = "30 mA", sub = t("for people · 100 / 300 mA for fire and equipment", "মানুষের জন্য · আগুন ও যন্ত্রের জন্য 100 / 300 mA"))
            Fact(t("RATING FOR YOU", "আপনার জন্য রেটিং"), if (rcd.isNaN()) t("same as the breaker before it or bigger", "আগের ব্রেকারের সমান বা বড়") else sf(rcd) + " A, " + poles + " " + t("(not below the breaker before it)", "(আগের ব্রেকারের নিচে নয়)"))
            Fact(t("TYPE", "ধরন"), t("A is the safe default · AC only for plain resistive loads · F or B for drives and inverters", "A নিরাপদ ডিফল্ট · AC শুধু সাধারণ রেজিস্টিভ লোডে · F বা B ড্রাইভ ও ইনভার্টারে"), big = "A", sub = t("safe default · AC only for plain resistive loads · F or B for drives and inverters", "নিরাপদ ডিফল্ট · AC শুধু সাধারণ রেজিস্টিভ লোডে · F বা B ড্রাইভ ও ইনভার্টারে"))
        }
        if (!big) {
            Device(
                "RCBO", "p_rcbo", safe, Tag.GOOD,
                t("MCB and RCD in one unit. One device protects against overload, short circuit and leakage.", "MCB ও RCD একসাথে। একটাই ডিভাইস ওভারলোড, শর্ট সার্কিট ও লিকেজ থেকে রক্ষা করে।"),
            ) {
                Fact(t("FOR YOU", "আপনার জন্য"), (if (mcb.isNaN()) "—" else sf(mcb) + " A") + " · " + t("curve B or C", "কার্ভ B বা C") + " · 30 mA · 6 kA · " + poles)
            }
        }
        Device(
            t("Fuse", "ফিউজ"), "p_fuse", safe, Tag.OPTION,
            t("Burns once and must be replaced. Good for small loads and equipment.", "একবার পুড়লে বদলাতে হয়। ছোট লোড ও যন্ত্রের জন্য ভালো।"),
        ) {
            Fact(t("FOR YOU", "আপনার জন্য"), (if (fuse.isNaN()) "—" else sf(fuse) + " A") + " · " + t("fast for electronics, slow-blow (T) for motors and lamps", "ইলেকট্রনিক্সে ফাস্ট, মোটর ও বাতিতে স্লো-ব্লো (T)"))
        }
        if (!big) {
            Device(
                t("MCCB (moulded case)", "MCCB (মোল্ডেড কেস)"), "p_mccb2", safe, Tag.NO,
                t("For big loads, from 100 A up to 1600 A. Adjustable trip, 16 to 100 kA breaking capacity, 3P or 4P.", "বড় লোডের জন্য, ১০০ A থেকে ১৬০০ A পর্যন্ত। ট্রিপ অ্যাডজাস্ট করা যায়, ব্রেকিং ক্যাপাসিটি ১৬ থেকে ১০০ kA, 3P বা 4P।"),
            )
        }
        Device(
            t("ELCB (voltage type)", "ELCB (ভোল্টেজ টাইপ)"), "p_elcb", safe, Tag.OLD,
            t("An old earth-leakage breaker that senses the earth voltage. Replaced by the RCD, which senses the leakage current.", "পুরনো আর্থ-লিকেজ ব্রেকার, আর্থের ভোল্টেজ ধরে। এর জায়গায় এখন RCD, যা লিকেজ কারেন্ট ধরে।"),
        )
        Device(
            t("SPD (surge protector)", "SPD (সার্জ প্রটেক্টর)"), "p_spd", safe, Tag.OPTION,
            t("Takes the spike of lightning and switching away from the load.", "বজ্রপাত ও সুইচিংয়ের স্পাইক লোড থেকে সরিয়ে দেয়।"),
        ) {
            Fact(t("FOR YOU", "আপনার জন্য"), t("Type 2 · In about 20 kA · Up 1.5 kV or less on 230 V · ", "Type 2 · In প্রায় 20 kA · ২৩০ V-এ Up ১.৫ kV বা কম · ") + (if (safe.phase3) "3P+N" else "1P+N"))
        }
        Device(
            t("Overload relay / motor breaker", "ওভারলোড রিলে / মোটর ব্রেকার"), "p_relay", safe, Tag.MOTOR,
            t("For motors only: set to the motor's rated current, with a contactor.", "শুধু মোটরের জন্য: মোটরের রেটেড কারেন্টে সেট করা হয়, কন্ট্যাক্টর সহ।"),
        )
        Device(
            t("Isolator (switch-disconnector)", "আইসোলেটর (সুইচ-ডিসকানেক্টর)"), "p_iso", safe, Tag.OPTION,
            t("A switch that safely separates the circuit for work. It gives no protection by itself. Rate it equal to or above the breaker.", "কাজের সময় সার্কিট নিরাপদে আলাদা করার সুইচ। নিজে কোনো সুরক্ষা দেয় না। ব্রেকারের সমান বা বড় রেটিং নিন।"),
        )
        BasicText(
            t(
                "Careful general guidance for a typical home or workshop. The exact choice depends on the supply, earthing and the local rules. Have a licensed electrician check it before you fit it.",
                "সাধারণ বাসা বা ওয়ার্কশপের জন্য সাবধানি নির্দেশনা। সঠিক বাছাই সাপ্লাই, আর্থিং ও স্থানীয় নিয়মের ওপর নির্ভর করে। লাগানোর আগে লাইসেন্সপ্রাপ্ত ইলেকট্রিশিয়ানকে দেখিয়ে নিন।",
            ),
            style = slabel(11, GColors.TextSecondary),
        )
    }
}

/** Step 10 of the Ohm page: UPS or IPS size, battery, charger, and the cable and fuse of the battery. */
@Composable
internal fun UpsPanel(watts: Double, safe: SafeState, edit: LabEdit) {
    LaunchedEffect(edit.text, edit.key) {
        val d = edit.text.toDoubleOrNull() ?: return@LaunchedEffect
        if (edit.key == "backup" && d > 0.0 && d <= 240.0) safe.backup = d
    }
    val u = Protect.ups(watts, safe.pf, safe.backup, safe.lithium)
    // v0.1.402 (sample E159): the light look
    if (WhiteLook.on) { UpsLight(watts, u, safe, edit); return }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(GColors.Surface).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(
            t("Load ", "লোড ") + sf(Math.round(watts * 10.0) / 10.0) + " W" + t(" from the page. Choose what it is and how long it must run on the battery.", " পেজ থেকে। এটা কী ধরনের লোড আর ব্যাটারিতে কতক্ষণ চলবে, বেছে নিন।"),
            style = slabel(12, GColors.TextSecondary),
        )
        BasicText(t("LOAD TYPE (power factor)", "লোডের ধরন (পাওয়ার ফ্যাক্টর)"), style = slabel(10, GColors.TextSecondary))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip(t("Resistive 1.0", "রেজিস্টিভ ১.০"), safe.pf == 1.0) { safe.pf = 1.0 }
            Chip(t("Electronics 0.8", "ইলেকট্রনিক্স ০.৮"), safe.pf == 0.8) { safe.pf = 0.8 }
            Chip(t("Motor 0.6", "মোটর ০.৬"), safe.pf == 0.6) { safe.pf = 0.6 }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("BACKUP", "ব্যাকআপ"), style = slabel(10, GColors.TextSecondary))
            NumBox(safe.backup, t("h", "ঘণ্টা"), "backup", edit, 76.dp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip(t("Lead-acid (tubular)", "লেড-অ্যাসিড (টিউবুলার)"), !safe.lithium) { safe.lithium = false }
            Chip(t("Lithium (LiFePO4)", "লিথিয়াম (LiFePO4)"), safe.lithium) { safe.lithium = true }
        }
        FoldBar(listOf("u_size", "u_batt", "u_chg", "u_cable", "u_type"), safe)
        if (u == null) {
            BasicText(t("Type a voltage and a current to see the sizes.", "সাইজ দেখতে ভোল্টেজ ও কারেন্ট লিখুন।"), style = slabel(12, GColors.TextSecondary))
        } else if (u.tooBig) {
            BasicText(
                t("This load is above the size lists. Use several units or ask an engineer.", "এই লোড সাইজের তালিকার উপরে। কয়েকটা ইউনিট নিন বা ইঞ্জিনিয়ারের পরামর্শ নিন।"),
                style = slabel(12, RedText),
            )
        } else {
            SubCard(t("UPS / IPS size", "UPS / IPS সাইজ"), "u_size", safe) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Cell(t("GOOD", "ভালো"), sf(u.goodVa) + " VA", "", true, Modifier.weight(1f))
                    Cell(t("NOT BELOW", "এর নিচে নয়"), sf(Math.round(u.needVa * 10.0) / 10.0) + " VA", "", false, Modifier.weight(1f))
                }
                BasicText(
                    t(
                        "Load ÷ power factor, plus 25 % margin, next common size (500, 650, 850, 1000, 1200, 1500, 2000, 3000 VA). A motor or fridge pulls about 3 times its rating for a moment when it starts; check the surge rating of the unit.",
                        "লোড ÷ পাওয়ার ফ্যাক্টর, সাথে ২৫% মার্জিন, পরের প্রচলিত সাইজ (৫০০, ৬৫০, ৮৫০, ১০০০, ১২০০, ১৫০০, ২০০০, ৩০০০ VA)। মোটর বা ফ্রিজ চালু হওয়ার মুহূর্তে প্রায় ৩ গুণ টানে; ইউনিটের সার্জ রেটিং দেখে নিন।",
                    ),
                    style = slabel(11, GColors.TextSecondary),
                )
            }
            SubCard(t("Battery", "ব্যাটারি"), "u_batt", safe) {
                BasicText(t("SYSTEM VOLTAGE", "সিস্টেম ভোল্টেজ"), style = slabel(10, GColors.TextSecondary))
                BasicText(u.systemVolts.toString() + " V", style = slabel(15, GColors.TextPrimary, FontWeight.Bold))
                BasicText(t("Common rule: up to 1000 VA 12 V, up to 2000 VA 24 V, above that 48 V.", "প্রচলিত নিয়ম: ১০০০ VA পর্যন্ত 12 V, ২০০০ VA পর্যন্ত 24 V, তার উপরে 48 V।"), style = slabel(11, GColors.TextSecondary))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Cell(t("GOOD", "ভালো"), sf(u.batteryGoodAh) + " Ah", "", true, Modifier.weight(1f))
                    Cell(t("NOT BELOW", "এর নিচে নয়"), sf(Math.ceil(u.batteryMinAh)) + " Ah", "", false, Modifier.weight(1f))
                }
                val dodText = if (safe.lithium) "80" else "50"
                BasicText(
                    t("For ", "") + sf(safe.backup) + t(" h: ", " ঘণ্টার জন্য: ") + sf(Math.round(watts * 10.0) / 10.0) + " W ÷ 0.85 " + t("inverter loss = ", "ইনভার্টার লস = ") + sf(Math.round(u.whNeeded)) + " Wh. " +
                        (if (safe.lithium) t("Lithium is used down to ", "লিথিয়াম ব্যবহার করা হয় ") else t("Tubular lead-acid should be used only down to ", "টিউবুলার লেড-অ্যাসিড ব্যবহার করা উচিত মাত্র ")) + dodText + t(" %, so ", "% পর্যন্ত, তাই ") +
                        sf(Math.round(u.whNeeded / (if (safe.lithium) 0.8 else 0.5))) + " Wh ÷ " + u.systemVolts + " V = " + sf(Math.round(u.batteryMinAh * 10.0) / 10.0) + " Ah. " +
                        t("A ", "একটা ") + sf(u.batteryGoodAh) + t(" Ah battery runs this load about ", " Ah ব্যাটারি এই লোড চালায় প্রায় ") + sf(Math.round(u.runHours * 10.0) / 10.0) + t(" h when new.", " ঘণ্টা (নতুন অবস্থায়)।"),
                    style = slabel(11, GColors.TextSecondary),
                )
            }
            SubCard(t("Charger", "চার্জার"), "u_chg", safe) {
                BasicText(sf(Math.round(u.chargerAmps * 10.0) / 10.0) + " A", style = slabel(15, GColors.TextPrimary, FontWeight.Bold))
                BasicText(
                    if (safe.lithium) t("About 20 % of the battery Ah for lithium, if the maker allows it.", "লিথিয়ামে ব্যাটারি Ah-র প্রায় ২০%, প্রস্তুতকারক অনুমতি দিলে।")
                    else t("About 10 % of the battery Ah for lead-acid. A full charge takes around 10 to 12 hours.", "লেড-অ্যাসিডে ব্যাটারি Ah-র প্রায় ১০%। পুরো চার্জ হতে প্রায় ১০ থেকে ১২ ঘণ্টা লাগে।"),
                    style = slabel(11, GColors.TextSecondary),
                )
            }
            val cable = SafeChoice.wire(u.batteryAmps, false, false, 0.0)
            val fuse = SafeChoice.fuse(u.batteryAmps)
            SubCard(t("Battery cable and fuse", "ব্যাটারির তার ও ফিউজ"), "u_cable", safe) {
                BasicText(t("Battery current about ", "ব্যাটারির কারেন্ট প্রায় ") + sf(Math.round(u.batteryAmps * 10.0) / 10.0) + " A.", style = slabel(11, GColors.TextSecondary))
                if (cable != null && !cable.tooBig) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Cell(t("CABLE GOOD", "তার ভালো"), sf(cable.goodArea) + " mm²", "", true, Modifier.weight(1f))
                        Cell(t("NOT BELOW", "এর নিচে নয়"), sf(cable.minArea) + " mm²", "", false, Modifier.weight(1f))
                    }
                }
                if (!fuse.isNaN()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Cell(t("FUSE GOOD", "ফিউজ ভালো"), sf(fuse) + " A", "", true, Modifier.weight(1f))
                        Cell(t("NOT BELOW", "এর নিচে নয়"), sf(Math.ceil(u.batteryAmps * 1.25)) + " A", "", false, Modifier.weight(1f))
                    }
                }
                BasicText(
                    t("Keep the battery cable short (under 1 m) and put the fuse near the battery plus terminal. Careful general values, as in step 7.", "ব্যাটারির তার ছোট (১ মিটারের কম) রাখুন, আর ফিউজ ব্যাটারির প্লাস টার্মিনালের কাছে বসান। ধাপ ৭-এর মতো সাবধানি সাধারণ মান।"),
                    style = slabel(11, GColors.TextSecondary),
                )
            }
            SubCard(t("UPS or IPS?", "UPS না IPS?"), "u_type", safe) {
                BasicText(
                    t(
                        "UPS: switches in a few milliseconds, small battery, for computers and electronics. IPS: a home inverter and charger with a big outside battery, switches slower, for fans, lights and TV. Computers and routers are safer on a UPS.",
                        "UPS: কয়েক মিলিসেকেন্ডে সুইচ করে, ছোট ব্যাটারি, কম্পিউটার ও ইলেকট্রনিক্সের জন্য। IPS: বাসার ইনভার্টার ও চার্জার, বড় বাইরের ব্যাটারি, সুইচ করতে ধীর, ফ্যান, বাতি ও টিভির জন্য। কম্পিউটার ও রাউটার UPS-এ বেশি নিরাপদ।",
                    ),
                    style = slabel(11, GColors.TextSecondary),
                )
            }
            BasicText(
                t("Careful general figures. Battery age, heat and the real efficiency of the unit change the result. Have a technician check big systems.", "সাবধানি সাধারণ হিসাব। ব্যাটারির বয়স, তাপ ও ইউনিটের আসল দক্ষতায় ফল বদলায়। বড় সিস্টেম টেকনিশিয়ানকে দিয়ে দেখিয়ে নিন।"),
                style = slabel(11, GColors.TextSecondary),
            )
        }
    }
}


// ---------------------------------------------------------------------------------------------------------------------
// v0.1.401 (sample E158-2): the protection chain in the light look: isolator, breaker, leakage breaker and surge
// protector one under the other on a line, each with its size and what it does, then the load. Under it where the
// circuit is (home, bath or outdoor, shop) and whether the breaker fits the wire.
// ---------------------------------------------------------------------------------------------------------------------

@Composable
private fun ProtectChainLight(watts: Double, current: Double, breaker: Double, big: Boolean, rcd: Double, poles: String, safe: SafeState) {
    val ink = Color(0xFF22252B)
    val grey = Color(0xFF6B7079)
    val shape = RoundedCornerShape(18.dp)
    val bRating = if (breaker.isNaN()) "—" else sf(breaker) + " A"
    val items = listOf(
        listOf(t("Main isolator", "মেইন আইসোলেটর"), (if (breaker.isNaN()) "" else "≥ " + bRating + " · ") + poles, t("turns the whole line off", "পুরো লাইন বন্ধ করে")) to (WhiteLook.BlueDeep to listOf("M6 3h12v18H6z", "M12 7v6")),
        listOf(if (big) "MCCB" else "MCB", bRating + (if (big) "" else " · " + t("type B or C", "টাইপ B বা C")), t("trips on overload and short circuit", "ওভারলোড ও শর্ট সার্কিটে ট্রিপ করে")) to (Color(0xFF1E8E3E) to listOf("M6 3h12v18H6z", "M9 7h6v5H9z", "M12 15v3")),
        listOf(if (big) "RCD" else "RCBO / RCCB", "30 mA" + (if (rcd.isNaN()) "" else " · " + sf(rcd) + " A"), t("stops an electric shock", "বিদ্যুৎ শক থেকে বাঁচায়")) to (Color(0xFFD93025) to listOf("M12 3l8 4v5c0 5-3.5 8-8 9-4.5-1-8-4-8-9V7z", "M13 8l-3 5h4l-3 5")),
        listOf("SPD", "Type 2 · " + (if (safe.phase3) "3P+N" else "1P+N"), t("guards against lightning surges", "বজ্রপাতের সার্জ থেকে রক্ষা করে")) to (Color(0xFF7B3FB5) to listOf("M13 2L5 14h7l-1 8 8-12h-7z")),
    )
    Column(Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(14.dp)) {
        BasicText(t("FROM THE METER TO THE LOAD", "মিটার থেকে লোড পর্যন্ত"), modifier = Modifier.padding(bottom = 10.dp), style = slabel(10, grey, FontWeight.SemiBold))
        items.forEachIndexed { i, (text, look) ->
            val (c, icon) = look
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    // v0.1.413 (sample E180): smaller icon boxes with space round them, so they do not touch
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(c.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                        SvgIcon(icon, 18.dp, c, 1.8f)
                    }
                    // The thin line that joins the devices, with a gap above and below it
                    if (i < items.size - 1) Box(Modifier.padding(vertical = 4.dp).width(2.dp).weight(1f).background(Color(0xFFE6E8EC)))
                }
                Column(Modifier.weight(1f).padding(bottom = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicText(text[0], modifier = Modifier.weight(1f), style = slabel(15, ink, FontWeight.SemiBold))
                        BasicText(text[1], maxLines = 1, style = slabel(13, c, FontWeight.Bold))
                    }
                    BasicText(text[2], modifier = Modifier.padding(top = 1.dp), style = slabel(12, grey))
                }
            }
        }
        BasicText(
            t("Load · ", "লোড · ") + sf(Math.round(watts).toDouble()) + " W · " + sf(Math.round(current * 10.0) / 10.0) + " A",
            modifier = Modifier.fillMaxWidth().whiteSoft(RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFFFFE)).padding(horizontal = 12.dp, vertical = 10.dp),
            style = slabel(14, ink, FontWeight.SemiBold),
        )
    }
    Column(Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("Where", "কোথায়"), modifier = Modifier.weight(1f), style = slabel(14, ink, FontWeight.Medium))
            Row(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFF3F5F8)).padding(3.dp)) {
                listOf(t("Home", "বাসা"), t("Bath / outdoor", "বাথ / বাইরে"), t("Shop", "দোকান")).forEachIndexed { n, name ->
                    val on = safe.place == n
                    BasicText(
                        name, maxLines = 1,
                        modifier = Modifier.then(if (on) Modifier.whiteSoft(RoundedCornerShape(9.dp)) else Modifier).clip(RoundedCornerShape(9.dp))
                            .background(if (on) Color(0xFFFFFFFE) else Color.Transparent).clickable { safe.place = n }.padding(horizontal = 9.dp, vertical = 5.dp),
                        style = slabel(12, if (on) WhiteLook.BlueDeep else grey, FontWeight.SemiBold),
                    )
                }
            }
        }
        BasicText(
            when (safe.place) {
                1 -> t("Bathroom and outdoor sockets: a 30 mA RCD is a must, and the fittings should be splash proof (IP44 or better).", "বাথরুম ও বাইরের সকেট: 30 mA RCD অবশ্যই লাগবে, আর ফিটিং পানি-ছিটা প্রতিরোধী (IP44 বা ভালো) হওয়া উচিত।")
                2 -> t("Shop or workshop: 30 mA on the socket circuits, a 100 or 300 mA RCD at the main board for fire, and curve C for motors.", "দোকান বা ওয়ার্কশপ: সকেট সার্কিটে 30 mA, আগুনের জন্য মেইন বোর্ডে 100 বা 300 mA RCD, আর মোটরে কার্ভ C।")
                else -> t("Home: 30 mA on every socket circuit; curve B for lights and heaters, C for fans and pumps.", "বাসা: প্রতিটি সকেট সার্কিটে 30 mA; বাতি ও হিটারে কার্ভ B, ফ্যান ও পাম্পে C।")
            },
            style = slabel(12, grey),
        )
        if (!breaker.isNaN()) {
            val wire = SafeChoice.wire(breaker, false, safe.conduit, 0.0)
            if (wire != null && !wire.tooBig) Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(WhiteLook.EqSoft).padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SvgIcon(listOf("M20 6L9 17l-5-5"), 16.dp, WhiteLook.BlueDeep, 2.2f)
                BasicText(
                    (if (big) "MCCB " else "MCB ") + bRating + t(" needs at least ", " এর জন্য কমপক্ষে ") + sf(wire.minArea) + t(" mm² copper wire", " mm² তামার তার"),
                    style = slabel(12, WhiteLook.BlueDeep, FontWeight.SemiBold),
                )
            }
        }
    }
}


// ---------------------------------------------------------------------------------------------------------------------
// v0.1.402 (sample E159): UPS / IPS and battery in the light look. The backup kit on top (IPS, battery, charger,
// cable and fuse), the setup (load type, backup time, battery kind), the backup of other battery sizes, then the
// size, battery (with the bank drawn and the charge used), charger, cable and fuse, and UPS or IPS.
// ---------------------------------------------------------------------------------------------------------------------

private val UpInk = Color(0xFF22252B)
private val UpGrey = Color(0xFF6B7079)
private val UpTile = Color(0xFFF3F5F8)
private val UpCard = Color(0xFFFFFFFE)
private val UpGreen = Color(0xFF1E8E3E)
private val UpAmber = Color(0xFFC77700)
private val UpPurple = Color(0xFF7B3FB5)
private val UpOrange = Color(0xFFE8641B)
private val UP_ICON_UPS = listOf("M4 3h16v18H4z", "M13 7l-3 5h4l-3 5")
private val UP_ICON_BAT = listOf("M3 7h16v11H3z", "M19 11h2v3h-2", "M7 12.5h4", "M9 10.5v4")
private val UP_ICON_CHG = listOf("M12 2v6", "M8 8h8v4a4 4 0 0 1-8 0z", "M12 16v6")
private val UP_ICON_CAB = listOf("M4 18c4 0 4-12 8-12s4 12 8 12")

@Composable
private fun UpBox(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(UpCard).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
}

@Composable
private fun UpHead(icon: List<String>, c: Color, title: String, sub: String, right: String = "") {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) { SvgIcon(icon, 20.dp, c, 1.8f) }
        Column(Modifier.weight(1f)) {
            BasicText(title, style = slabel(15, UpInk, FontWeight.Bold))
            if (sub.isNotEmpty()) BasicText(sub, style = slabel(11, UpGrey))
        }
        if (right.isNotEmpty()) BasicText(right, style = slabel(17, UpInk, FontWeight.Bold))
    }
}

/** A row of choices: a grey track, the chosen one white with blue text, all of the same width. */
@Composable
private fun UpSeg(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(UpTile).padding(3.dp)) {
        options.forEachIndexed { i, o ->
            val on = i == selected
            Box(
                Modifier.weight(1f).then(if (on) Modifier.whiteSoft(RoundedCornerShape(9.dp)) else Modifier).clip(RoundedCornerShape(9.dp))
                    .background(if (on) UpCard else Color.Transparent).clickable { onSelect(i) }.padding(vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) { BasicText(o, maxLines = 1, style = slabel(12, if (on) WhiteLook.BlueDeep else UpGrey, FontWeight.SemiBold)) }
        }
    }
}

@Composable
private fun UpGoodNot(good: String, goodSub: String, not: String, notSub: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Cell(t("GOOD", "ভালো"), good, goodSub, true, Modifier.weight(1f))
        Cell(t("NOT BELOW", "এর নিচে নয়"), not, notSub, false, Modifier.weight(1f))
    }
}

@Composable
private fun UpsLight(watts: Double, u: Protect.Ups?, safe: SafeState, edit: LabEdit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val cable = if (u != null) SafeChoice.wire(u.batteryAmps, false, false, 0.0) else null
        val fuse = if (u != null) SafeChoice.fuse(u.batteryAmps) else Double.NaN
        val count = if (u != null) Math.max(1, u.systemVolts / 12) else 1
        // ---- The backup kit
        if (u != null && !u.tooBig) UpBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("YOUR BACKUP KIT", "আপনার ব্যাকআপ কিট"), modifier = Modifier.weight(1f), style = slabel(10, UpGrey, FontWeight.SemiBold))
                BasicText("● " + sf(Math.round(u.runHours * 10.0) / 10.0) + t(" h backup", " ঘণ্টা ব্যাকআপ"), style = slabel(12, UpGreen, FontWeight.SemiBold))
            }
            val kit = listOf(
                Triple(UP_ICON_UPS, WhiteLook.BlueDeep, listOf("IPS · " + u.systemVolts + " V", sf(u.goodVa) + " VA")),
                Triple(UP_ICON_BAT, UpGreen, listOf(t("Battery", "ব্যাটারি"), (if (count > 1) count.toString() + " × " else "") + sf(u.batteryGoodAh) + " Ah")),
                Triple(UP_ICON_CHG, UpPurple, listOf(t("Charger", "চার্জার"), sf(Math.round(u.chargerAmps * 10.0) / 10.0) + " A")),
                Triple(UP_ICON_CAB, UpOrange, listOf(t("Cable · fuse", "তার · ফিউজ"), (if (cable != null && !cable.tooBig) sf(cable.goodArea) + " mm²" else "—") + (if (!fuse.isNaN()) " · " + sf(fuse) + " A" else ""))),
            )
            kit.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (icon, c, text) ->
                        Row(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(UpTile).padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(c.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) { SvgIcon(icon, 16.dp, c, 1.9f) }
                            Column {
                                BasicText(text[0], maxLines = 1, style = slabel(10, UpGrey))
                                BasicText(text[1], maxLines = 1, style = slabel(13, UpInk, FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }
        // ---- The setup
        UpBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("What is the load?", "লোড কী ধরনের?"), modifier = Modifier.weight(1f), style = slabel(13, UpInk, FontWeight.Medium))
                BasicText(t("power factor ", "পাওয়ার ফ্যাক্টর ") + sf(safe.pf), style = slabel(11, UpGrey))
            }
            val pfs = listOf(1.0, 0.8, 0.6)
            UpSeg(listOf(t("Resistive", "রেজিস্টিভ"), t("Electronic", "ইলেকট্রনিক"), t("Motor", "মোটর")), pfs.indexOf(safe.pf).coerceAtLeast(0)) { safe.pf = pfs[it] }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("Backup time", "ব্যাকআপ সময়"), modifier = Modifier.weight(1f), style = slabel(13, UpInk, FontWeight.Medium))
                listOf(false, true).forEachIndexed { i, up ->
                    if (i == 1) NumBox(safe.backup, t("h", "ঘণ্টা"), "backup", edit, 52.dp)
                    Box(
                        Modifier.padding(horizontal = 4.dp).size(34.dp).clip(RoundedCornerShape(17.dp)).background(WhiteLook.EqSoft).clickable {
                            safe.backup = if (up) Math.min(240.0, safe.backup + 0.5) else Math.max(0.5, safe.backup - 0.5)
                        },
                        contentAlignment = Alignment.Center,
                    ) { SvgIcon(if (up) listOf("M12 5v14", "M5 12h14") else listOf("M5 12h14"), 16.dp, WhiteLook.BlueDeep, 2.2f) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.5, 1.0, 2.0, 4.0, 8.0).forEach { h -> Chip(if (h < 1.0) t("30 min", "৩০ মিনিট") else sf(h) + " h", safe.backup == h) { safe.backup = h } }
            }
            BasicText(t("Battery", "ব্যাটারি"), style = slabel(13, UpInk, FontWeight.Medium))
            UpSeg(listOf(t("Lead-acid tubular", "লেড-অ্যাসিড টিউবুলার"), t("Lithium LiFePO4", "লিথিয়াম LiFePO4")), if (safe.lithium) 1 else 0) { safe.lithium = it == 1 }
        }
        if (u == null) {
            BasicText(t("Type a voltage and a current to see the sizes.", "সাইজ দেখতে ভোল্টেজ ও কারেন্ট লিখুন।"), style = slabel(12, UpGrey))
            return@Column
        }
        if (u.tooBig) {
            BasicText(t("This load is above the size lists. Use several units or ask an engineer.", "এই লোড সাইজের তালিকার উপরে। কয়েকটা ইউনিট নিন বা ইঞ্জিনিয়ারের পরামর্শ নিন।"), style = slabel(12, RedText))
            return@Column
        }
        val dod = if (safe.lithium) 0.8 else 0.5
        // ---- Backup of other battery sizes at the same system voltage
        UpBox {
            BasicText(t("BACKUP BY BATTERY SIZE · ", "ব্যাটারির মাপে ব্যাকআপ · ") + u.systemVolts + " V", style = slabel(10, UpGrey, FontWeight.SemiBold))
            val sizes = listOf(100.0, 150.0, 200.0, 250.0, 300.0).let { base -> if (u.batteryGoodAh in base) base else (base + u.batteryGoodAh).sorted() }
            val runs = sizes.map { it * u.systemVolts * dod * 0.85 / watts }
            val top = Math.max(runs.maxOrNull() ?: 1.0, safe.backup) * 1.15
            sizes.forEachIndexed { i, ah ->
                val mine = ah == u.batteryGoodAh
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicText(sf(ah) + " Ah", modifier = Modifier.width(58.dp), style = slabel(12, if (mine) WhiteLook.BlueDeep else UpInk, if (mine) FontWeight.Bold else FontWeight.Medium))
                    Box(Modifier.weight(1f).height(16.dp), contentAlignment = Alignment.CenterStart) {
                        Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFFEEF0F3))) {
                            Box(Modifier.fillMaxWidth((runs[i] / top).toFloat().coerceIn(0.02f, 1f)).height(10.dp).clip(RoundedCornerShape(5.dp)).background(if (mine) WhiteLook.BlueDeep else Color(0xFFB9CDF3)))
                        }
                        // The mark of the backup time asked for
                        Box(Modifier.fillMaxWidth((safe.backup / top).toFloat().coerceIn(0.01f, 1f)), contentAlignment = Alignment.CenterEnd) {
                            Box(Modifier.width(2.dp).height(16.dp).background(UpInk))
                        }
                    }
                    BasicText(sf(Math.round(runs[i] * 10.0) / 10.0) + " h", modifier = Modifier.width(40.dp), style = slabel(12, if (mine) WhiteLook.BlueDeep else UpInk, FontWeight.Bold).copy(textAlign = androidx.compose.ui.text.style.TextAlign.End))
                }
            }
            BasicText(t("The dark line marks your ", "কালো দাগ আপনার চাওয়া ") + sf(safe.backup) + t(" h. Blue is the size worked out above.", " ঘণ্টা। নীলটা ওপরের হিসাবের মাপ।"), style = slabel(11, UpGrey))
        }
        // ---- UPS / IPS size
        UpBox {
            UpHead(UP_ICON_UPS, WhiteLook.BlueDeep, t("UPS / IPS size", "UPS / IPS সাইজ"), t("load ÷ power factor + 25 %", "লোড ÷ পাওয়ার ফ্যাক্টর + ২৫%"))
            UpGoodNot(sf(u.goodVa) + " VA", t("standard size", "প্রচলিত সাইজ"), sf(Math.round(u.needVa * 1.25)) + " VA", sf(Math.round(watts).toDouble()) + " W ÷ " + sf(safe.pf) + " × 1.25")
            BasicText(
                t("System voltage ", "সিস্টেম ভোল্টেজ ") + u.systemVolts + " V · " + t("up to 1000 VA 12 V, up to 2000 VA 24 V, above 48 V", "১০০০ VA পর্যন্ত 12 V, ২০০০ VA পর্যন্ত 24 V, তার উপরে 48 V"),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(WhiteLook.EqSoft).padding(horizontal = 12.dp, vertical = 9.dp),
                style = slabel(12, WhiteLook.BlueDeep, FontWeight.SemiBold),
            )
            BasicText(t("A motor or fridge pulls about 3 times its rating for a moment when it starts; check the surge rating of the unit.", "মোটর বা ফ্রিজ চালু হওয়ার মুহূর্তে প্রায় ৩ গুণ টানে; ইউনিটের সার্জ রেটিং দেখে নিন।"), style = slabel(11, UpGrey))
        }
        // ---- Battery
        UpBox {
            UpHead(UP_ICON_BAT, UpGreen, t("Battery", "ব্যাটারি"), t("for ", "") + sf(safe.backup) + t(" h, ", " ঘণ্টার জন্য, ") + (if (safe.lithium) t("lithium down to 80 %", "লিথিয়াম ৮০% পর্যন্ত") else t("lead-acid down to 50 %", "লেড-অ্যাসিড ৫০% পর্যন্ত")))
            // The bank: 12 V blocks in series
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                repeat(Math.min(count, 4)) { i ->
                    if (i > 0) BasicText(" + ", style = slabel(12, UpGrey, FontWeight.SemiBold))
                    Box(Modifier.padding(top = 6.dp)) {
                        Box(Modifier.size(width = 84.dp, height = 42.dp).clip(RoundedCornerShape(9.dp)).background(UpTile), contentAlignment = Alignment.Center) {
                            BasicText("12 V " + sf(u.batteryGoodAh) + " Ah", maxLines = 1, style = slabel(11, UpInk, FontWeight.Bold))
                        }
                        Box(Modifier.offset(x = 12.dp, y = (-5).dp).size(width = 12.dp, height = 6.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFD93025)))
                        Box(Modifier.offset(x = 60.dp, y = (-5).dp).size(width = 12.dp, height = 6.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF3A3F47)))
                    }
                }
            }
            if (count > 1) BasicText(count.toString() + t(" in series = ", "টি সিরিজে = ") + u.systemVolts + " V", modifier = Modifier.fillMaxWidth(), style = slabel(11, UpGrey).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center))
            UpGoodNot(sf(u.batteryGoodAh) + " Ah", (if (count > 1) count.toString() + " × 12 V" else "12 V") + if (safe.lithium) " LiFePO4" else t(" tubular", " টিউবুলার"), sf(Math.ceil(u.batteryMinAh)) + " Ah", t("energy ", "শক্তি ") + sf(Math.round(u.whNeeded).toDouble()) + " Wh")
            val used = (u.whNeeded / (u.batteryGoodAh * u.systemVolts)).coerceIn(0.0, 1.0)
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("CHARGE USED AT ", "ব্যবহৃত চার্জ ") + sf(safe.backup) + " h", modifier = Modifier.weight(1f), style = slabel(10, UpGrey, FontWeight.SemiBold))
                BasicText(Math.round(used * 100.0).toString() + " %", style = slabel(13, if (used <= dod) UpGreen else Color(0xFFD93025), FontWeight.Bold))
            }
            Box(Modifier.fillMaxWidth().height(14.dp), contentAlignment = Alignment.CenterStart) {
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFEEF0F3))) {
                    Box(Modifier.fillMaxWidth(used.toFloat().coerceIn(0.02f, 1f)).height(8.dp).clip(RoundedCornerShape(4.dp)).background(if (used <= dod) UpGreen else Color(0xFFD93025)))
                }
                Box(Modifier.fillMaxWidth(dod.toFloat()), contentAlignment = Alignment.CenterEnd) { Box(Modifier.width(2.dp).height(14.dp).background(UpAmber)) }
            }
            BasicText(sf(Math.round(dod * 100.0).toDouble()) + t(" % limit · a ", "% সীমা · ") + sf(u.batteryGoodAh) + t(" Ah bank runs this load about ", " Ah ব্যাটারি এই লোড চালায় প্রায় ") + sf(Math.round(u.runHours * 10.0) / 10.0) + t(" h when new.", " ঘণ্টা (নতুন অবস্থায়)।"), style = slabel(11, UpGrey))
        }
        // ---- Charger
        UpBox {
            UpHead(UP_ICON_CHG, UpPurple, t("Charger", "চার্জার"), if (safe.lithium) t("20 % of the battery Ah", "ব্যাটারি Ah-র ২০%") else t("10 % of the battery Ah", "ব্যাটারি Ah-র ১০%"), sf(Math.round(u.chargerAmps * 10.0) / 10.0) + " A")
            BasicText(
                if (safe.lithium) t("Only if the maker of the battery allows it.", "শুধু ব্যাটারির প্রস্তুতকারক অনুমতি দিলে।") else t("A full charge takes about 10 to 12 hours.", "পুরো চার্জ হতে প্রায় ১০ থেকে ১২ ঘণ্টা লাগে।"),
                style = slabel(12, UpGrey),
            )
        }
        // ---- Battery cable and fuse
        UpBox {
            UpHead(UP_ICON_CAB, UpOrange, t("Battery cable and fuse", "ব্যাটারির তার ও ফিউজ"), t("battery current about ", "ব্যাটারির কারেন্ট প্রায় ") + sf(Math.round(u.batteryAmps).toDouble()) + " A")
            if (cable != null && !cable.tooBig && !fuse.isNaN()) UpGoodNot(
                sf(cable.goodArea) + " mm² · " + sf(fuse) + " A", t("cable · fuse", "তার · ফিউজ"),
                sf(cable.minArea) + " mm² · " + sf(Math.ceil(u.batteryAmps * 1.25)) + " A", t("cable · fuse", "তার · ফিউজ"),
            )
            BasicText(t("Keep the cable under 1 m; put the fuse next to the battery plus.", "তার ১ মিটারের কম রাখুন; ফিউজ ব্যাটারির প্লাসের কাছে বসান।"), style = slabel(12, UpGrey))
        }
        // ---- UPS or IPS
        UpBox {
            BasicText(t("UPS OR IPS?", "UPS না IPS?"), style = slabel(10, UpGrey, FontWeight.SemiBold))
            // Electronics (power factor 0.8) with a short backup suit a UPS; the rest an IPS
            val ups = safe.pf == 0.8 && safe.backup <= 1.0
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple("UPS", t("no break · for computers and routers · short backup", "বিরতি নেই · কম্পিউটার ও রাউটারে · অল্প ব্যাকআপ"), ups),
                    Triple("IPS", t("fans, lights, TV · big outside battery · hours of backup", "ফ্যান, বাতি, টিভি · বড় বাইরের ব্যাটারি · ঘণ্টার পর ঘণ্টা"), !ups),
                ).forEach { (name, about, pick) ->
                    Column(
                        // v0.1.412: no line round the chosen one; soft blue, the other white with the soft shadow
                        Modifier.weight(1f).fillMaxHeight().then(if (pick) Modifier else Modifier.whiteSoft(RoundedCornerShape(12.dp))).clip(RoundedCornerShape(12.dp))
                            .background(if (pick) WhiteLook.EqSoft else UpCard).padding(10.dp),
                    ) {
                        BasicText(name + if (pick) " ✓" else "", style = slabel(13, if (pick) WhiteLook.BlueDeep else UpInk, FontWeight.Bold))
                        BasicText(about, style = slabel(11, UpGrey))
                    }
                }
            }
        }
        BasicText(
            t("Careful general figures. Battery age, heat and the real efficiency of the unit change the result. Have a technician check big systems.", "সাবধানি সাধারণ হিসাব। ব্যাটারির বয়স, তাপ ও ইউনিটের আসল দক্ষতায় ফল বদলায়। বড় সিস্টেম টেকনিশিয়ানকে দিয়ে দেখিয়ে নিন।"),
            style = slabel(11, UpGrey),
        )
    }
}


// ---------------------------------------------------------------------------------------------------------------------
// v0.1.414 (samples E188-2, E189): the front of an MCB as it is printed (IEC 60898-1 marks) and what each mark means.
// [code] is the curve letter and the rating (C10), [poles] 2P or 4P. Light look only; white boxes with the soft shadow.
// ---------------------------------------------------------------------------------------------------------------------

@Composable
private fun McbFaceLight(code: String, poles: String) {
    val ink = Color(0xFF22252B)
    val grey = Color(0xFF6B7079)
    val blue = WhiteLook.BlueDeep
    BasicText(t("ON THE FRONT OF YOUR MCB", "আপনার MCB-র গায়ে যা লেখা থাকে"), modifier = Modifier.padding(top = 14.dp, bottom = 8.dp), style = slabel(10, grey, FontWeight.SemiBold))
    // The face of the breaker
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.width(190.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF4F5F7)).padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFE9EBEE)))
            BasicText(code, style = slabel(22, ink, FontWeight.ExtraBold))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText("6000", modifier = Modifier.whiteSoft(RoundedCornerShape(4.dp)).clip(RoundedCornerShape(4.dp)).background(Color(0xFFFFFFFE)).padding(horizontal = 12.dp, vertical = 2.dp), style = slabel(14, ink, FontWeight.Bold))
                BasicText("3", modifier = Modifier.whiteSoft(RoundedCornerShape(4.dp)).clip(RoundedCornerShape(4.dp)).background(Color(0xFFFFFFFE)).padding(horizontal = 7.dp, vertical = 2.dp), style = slabel(14, ink, FontWeight.Bold))
            }
            BasicText("230/400 V~  50/60 Hz", style = slabel(11, ink))
            Column(
                Modifier.width(112.dp).whiteSoft(RoundedCornerShape(8.dp)).clip(RoundedCornerShape(8.dp)).background(Color(0xFFFFFFFE)).padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicText("I  ON", modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).background(blue).padding(vertical = 5.dp), style = slabel(11, Color.White, FontWeight.Bold).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center))
                BasicText("O  OFF", style = slabel(11, grey, FontWeight.SemiBold))
            }
            BasicText("IEC/EN 60898-1", style = slabel(10, ink))
            BasicText("$poles · 30 °C", style = slabel(10, ink))
            Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFE9EBEE)))
        }
    }
    // What each mark means
    val rating = code.drop(1)
    listOf(
        code to (t("Curve and rating", "কার্ভ ও রেটিং") to t("C curve, $rating A. B$rating = B curve, D$rating = D curve.", "C কার্ভ, $rating A। B$rating = B কার্ভ, D$rating = D কার্ভ।")),
        "6000" to (t("Breaking capacity (in a box)", "ব্রেকিং ক্যাপাসিটি (ঘরের ভেতরে)") to t("It can safely cut 6000 A = 6 kA of short-circuit current.", "৬০০০ A = 6 kA শর্ট-সার্কিট কারেন্ট নিরাপদে কাটতে পারে।")),
        "3" to (t("Energy class (in a square)", "এনার্জি ক্লাস (চার-কোণা ঘরে)") to t("Class 3 lets the least energy through a fault; the best for homes.", "ক্লাস ৩ ফল্টে সবচেয়ে কম শক্তি যেতে দেয়; বাসার জন্য সবচেয়ে ভালো।")),
        "230/400 V~" to (t("Rated voltage", "রেটেড ভোল্টেজ") to t("230 V for one phase, 400 V for three phase; ~ means AC.", "একক-ফেজে ২৩০ V, তিন-ফেজে ৪০০ V; ~ মানে AC।")),
        "50/60 Hz" to (t("Frequency", "ফ্রিকোয়েন্সি") to t("Works on 50 Hz (Bangladesh) and 60 Hz mains.", "৫০ Hz (বাংলাদেশ) ও ৬০ Hz দুই সাপ্লাইয়ে চলে।")),
        "IEC/EN 60898-1" to (t("Standard", "মান") to t("The safety standard for home and shop MCBs; look for it.", "বাসা ও দোকানের MCB-র নিরাপত্তা মান; কেনার সময় দেখে নিন।")),
        poles to (t("Poles", "পোল") to (if (poles == "4P") t("4P cuts the three phases and N.", "4P তিন ফেজ ও N কাটে।") else t("2P cuts both L and N (1P+N); 1P cuts only L.", "2P L ও N দুটোই কাটে (1P+N); 1P শুধু L কাটে।"))),
        "I ON · O OFF" to (t("Handle", "হ্যান্ডেল") to t("I = on, O = off; the handle drops by itself on a fault.", "I = চালু, O = বন্ধ; ফল্টে হ্যান্ডেল নিজেই নেমে যায়।")),
        "30 °C" to (t("Reference temperature", "রেফারেন্স তাপমাত্রা") to t("The rating holds at 30 °C; in a hot board it carries a little less.", "৩০ °C-এ রেটিং ঠিক থাকে; গরম বোর্ডে একটু কম বহন করে।")),
    ).forEach { (key, words) ->
        val shape = RoundedCornerShape(14.dp)
        Row(
            Modifier.padding(top = 8.dp).fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(key, modifier = Modifier.width(78.dp), style = slabel(13, blue, FontWeight.ExtraBold))
            Column(Modifier.weight(1f)) {
                BasicText(words.first, style = slabel(13, ink, FontWeight.SemiBold))
                BasicText(words.second, modifier = Modifier.padding(top = 1.dp), style = slabel(12, grey))
            }
        }
    }
    BasicText(
        t("Ask the shop for: ", "দোকানে চাইবেন: ") + code + ", " + poles + ", 6000 (6 kA), class 3, IEC 60898-1",
        modifier = Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(WhiteLook.EqSoft).padding(horizontal = 12.dp, vertical = 9.dp),
        style = slabel(12, blue, FontWeight.Medium),
    )
}
