package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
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

@Composable
private fun Fact(name: String, value: String) {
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
                Fact(t("CURVE", "কার্ভ"), t("B for heaters and resistors · C for general use and small motors · D for big inrush", "B হিটার ও রেজিস্টরে · C সাধারণ ও ছোট মোটরে · D বড় স্টার্টিং কারেন্টে"))
                Fact(t("BREAKING CAPACITY", "ব্রেকিং ক্যাপাসিটি"), t("6 kA for a home; it must be above the fault current at your point", "বাসায় 6 kA; আপনার জায়গার ফল্ট কারেন্টের চেয়ে বেশি হতে হবে"))
                Fact(t("POLES", "পোল"), poles)
                if (!mcb.isNaN()) {
                    val air = SafeChoice.wire(mcb, false, false, 0.0)
                    val con = SafeChoice.wire(mcb, false, true, 0.0)
                    val good = SafeChoice.wire(Math.abs(amps).let { if (safe.phase3) current else it }, false, safe.conduit, 0.0)
                    if (air != null && con != null && !air.tooBig && !con.tooBig) {
                        BasicText(
                            t("Wire for this MCB: at least ", "এই MCB-র জন্য তার: কমপক্ষে ") + sf(air.minArea) + " mm² " + t("(open air) or ", "(ফাঁকা) বা ") + sf(con.minArea) + " mm² " + t("(conduit).", "(কন্ডুইট)।") +
                                (if (good != null && !good.tooBig && mcb > good.goodAmps) " " + t("This MCB is bigger than a wire chosen for the load alone can carry (step 7).", "শুধু লোডের জন্য বাছা তার (ধাপ ৭) এই MCB-র চেয়ে কম বহন করে।") else ""),
                            style = slabel(11, if (good != null && !good.tooBig && mcb > good.goodAmps) RedText else GColors.TextSecondary),
                        )
                    }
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
            Fact(t("SENSITIVITY", "সংবেদনশীলতা"), t("30 mA for people · 100 / 300 mA for fire and equipment", "মানুষের জন্য 30 mA · আগুন ও যন্ত্রের জন্য 100 / 300 mA"))
            Fact(t("RATING FOR YOU", "আপনার জন্য রেটিং"), if (rcd.isNaN()) t("same as the breaker before it or bigger", "আগের ব্রেকারের সমান বা বড়") else sf(rcd) + " A, " + poles + " " + t("(not below the breaker before it)", "(আগের ব্রেকারের নিচে নয়)"))
            Fact(t("TYPE", "ধরন"), t("A is the safe default · AC only for plain resistive loads · F or B for drives and inverters", "A নিরাপদ ডিফল্ট · AC শুধু সাধারণ রেজিস্টিভ লোডে · F বা B ড্রাইভ ও ইনভার্টারে"))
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
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                        SvgIcon(icon, 21.dp, c, 1.8f)
                    }
                    // The line that joins the devices
                    if (i < items.size - 1) Box(Modifier.width(2.dp).weight(1f).background(Color(0xFFE4E6EA)))
                }
                Column(Modifier.weight(1f).padding(bottom = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicText(text[0], modifier = Modifier.weight(1f), style = slabel(14, ink, FontWeight.SemiBold))
                        BasicText(text[1], maxLines = 1, style = slabel(13, c, FontWeight.Bold))
                    }
                    BasicText(text[2], style = slabel(11, grey))
                }
            }
        }
        BasicText(
            t("Load · ", "লোড · ") + sf(Math.round(watts).toDouble()) + " W · " + sf(Math.round(current * 10.0) / 10.0) + " A",
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFF3F5F8)).padding(horizontal = 12.dp, vertical = 9.dp),
            style = slabel(13, ink, FontWeight.SemiBold),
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
