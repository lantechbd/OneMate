package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.Electronics
import com.lantechbd.onemate.engine.SafeChoice
import com.lantechbd.onemate.engine.ToolFmt

internal fun sf(d: Double): String = ToolFmt.text(ToolFmt.fromDouble(d, 4))
/** Whole numbers (Int or Long) are shown the same way as a Double. */
internal fun sf(n: Long): String = sf(n.toDouble())
internal fun sf(n: Int): String = sf(n.toDouble())

/** v0.1.250: the choices of the safe-choice and cost sections of the Ohm page. */
internal class SafeState {
    /** True when the wire runs in a conduit or a bundle, false in free air. */
    var conduit by mutableStateOf(false)
    /** Number of strands of the wire, 1 for a solid wire. */
    var strands by mutableStateOf(1)
    var moreUnits by mutableStateOf(false)
    /** Length of the run in metres, 0 when not given. */
    var length by mutableStateOf(0.0)
    /** Allowed voltage drop in percent. */
    var dropPct by mutableStateOf(3.0)
    /** Hours of use per day. */
    var hours by mutableStateOf(8.0)
    /** Price of one kWh, 0 when not given. */
    var rate by mutableStateOf(0.0)
    /** v0.1.251: cards the user has folded away; the key is true when folded. All cards start open. */
    val folded = mutableStateMapOf<String, Boolean>()
    /** True for a three-phase supply in the protection section. */
    var phase3 by mutableStateOf(false)
    /** Power factor of the load for the UPS section: 1.0, 0.8 or 0.6. */
    var pf by mutableStateOf(1.0)
    /** Hours the UPS must run on the battery. */
    var backup by mutableStateOf(2.0)
    /** True for a lithium battery, false for lead-acid. */
    var lithium by mutableStateOf(false)
}

internal val RedText = Color(0xFFE5645A)
internal val GoodGreen: Color get() = if (UiSettings.shownDark) Color(0xFF5ED08A) else Color(0xFF1E8E4E)

internal fun slabel(size: Int, color: Color, weight: FontWeight = FontWeight.Normal) =
    TextStyle(color = color, fontSize = size.sp, fontWeight = weight, fontFamily = InterFamily)

/** A red line above the page when the voltage is above 50 V. */
@Composable
internal fun OverVoltBanner() {
    if (WhiteLook.on) {
        // v0.1.382 (sample E87): a soft red card with a lightning mark
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFDF1F0)).padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SvgIcon(listOf("M13 2L4 14h7l-1 8 9-12h-7z"), 18.dp, Color(0xFFD93025), 1.8f)
            BasicText(
                t("Above 50 V. Shock danger. Switch off the supply before you touch the circuit.", "৫০ ভোল্টের উপরে। শকের ঝুঁকি আছে। সার্কিট ধরার আগে সাপ্লাই বন্ধ করুন।"),
                modifier = Modifier.weight(1f), style = slabel(13, Color(0xFFA12A22), FontWeight.Medium),
            )
        }
        return
    }
    BasicText(
        t("Above 50 V. Shock danger. Switch off the supply before you touch the circuit.", "৫০ ভোল্টের উপরে। শকের ঝুঁকি আছে। সার্কিট ধরার আগে সাপ্লাই বন্ধ করুন।"),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (UiSettings.shownDark) Color(0xFF3A1614) else Color(0xFFFDE7E4)).padding(horizontal = 12.dp, vertical = 10.dp),
        style = slabel(13, if (UiSettings.shownDark) Color(0xFFFF8A80) else Color(0xFF9B1C14), FontWeight.SemiBold),
    )
}

@Composable
internal fun Chip(text: String, on: Boolean, onClick: () -> Unit) {
    BasicText(
        text,
        // v0.1.382: soft blue when chosen in the simple light look
        modifier = Modifier.clip(RoundedCornerShape(if (WhiteLook.on) 14.dp else 10.dp))
            .background(if (WhiteLook.on) (if (on) Color(0xFFE3ECFD) else Color(0xFFF1F3F6)) else if (on) GColors.Amber else GColors.SurfaceHigh).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        style = slabel(if (WhiteLook.on) 12 else 13, if (WhiteLook.on) (if (on) Color(0xFF2F6FDB) else Color(0xFF4A4F59)) else if (on) GColors.Ink else GColors.TextPrimary, if (WhiteLook.on && !on) FontWeight.Medium else FontWeight.SemiBold),
    )
}

/** A box that shows a number the page's keypad types into while [edit] holds [key]. */
@Composable
internal fun NumBox(value: Double, unit: String, key: String, edit: LabEdit, minWidth: Dp = 64.dp) {
    val active = edit.key == key
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).background(GColors.SurfaceHigh)
            .clickable { edit.key = key; edit.text = "" }.padding(horizontal = 10.dp, vertical = 5.dp).width(minWidth),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val typed = active && edit.text.isNotEmpty()
        BasicText(
            if (typed) edit.text else if (value > 0.0) sf(value) else "—", maxLines = 1,
            style = slabel(14, if (typed || !active) GColors.TextPrimary else GColors.TextSecondary, FontWeight.Bold),
        )
        if (active) Box(Modifier.padding(start = 2.dp).width(2.dp).height(16.dp).background(GColors.Amber))
        BasicText(" " + unit, maxLines = 1, style = slabel(12, GColors.TextSecondary))
    }
}

@Composable
internal fun Cell(name: String, value: String, note: String, good: Boolean, modifier: Modifier) {
    if (WhiteLook.on) {
        // v0.1.382 (sample E92): a white box; the value green for GOOD, dark amber for NOT BELOW
        Column(modifier.clip(RoundedCornerShape(10.dp)).background(Color.White).padding(horizontal = 9.dp, vertical = 6.dp)) {
            BasicText(name, style = slabel(10, Color(0xFF8A9099)))
            BasicText(value, maxLines = 1, style = slabel(14, if (good) Color(0xFF1E8E3E) else Color(0xFFB86200), FontWeight.SemiBold))
            if (note.isNotEmpty()) BasicText(note, maxLines = 1, style = slabel(9, Color(0xFFA3A8B1)))
        }
        return
    }
    Row(modifier.clip(RoundedCornerShape(10.dp)).background(GColors.Surface)) {
        Box(Modifier.width(3.dp).height(46.dp).background(if (good) GoodGreen else RedText))
        Column(Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
            BasicText(name, style = slabel(10, GColors.TextSecondary))
            BasicText(value, maxLines = 1, style = slabel(15, GColors.TextPrimary, FontWeight.Bold))
            if (note.isNotEmpty()) BasicText(note, maxLines = 1, style = slabel(10, GColors.TextSecondary))
        }
    }
}

/** A card whose body can be folded away with a tap on its head; [key] keeps the choice while the page is open. */
@Composable
internal fun SubCard(title: String, key: String, safe: SafeState, content: @Composable () -> Unit) {
    val shut = safe.folded[key] == true
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(if (WhiteLook.on) 14.dp else 12.dp)).background(if (WhiteLook.on) Color(0xFFF3F5F9) else GColors.SurfaceHigh).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable { safe.folded[key] = !shut },
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(title, modifier = Modifier.weight(1f, fill = false), style = slabel(14, GColors.TextPrimary, FontWeight.Bold))
            FoldMark(shut)
        }
        if (!shut) content()
    }
}

/** v0.1.254: the fold button of a card: a round-ended pill with a chevron (up while open, down while folded). */
@Composable
internal fun FoldMark(shut: Boolean) {
    if (WhiteLook.on) {
        // v0.1.382: a small grey chevron in the simple light look
        Box(Modifier.padding(start = 8.dp).size(24.dp), contentAlignment = Alignment.Center) {
            SvgIcon(listOf(if (shut) "M6 9l6 6 6-6" else "M6 15l6-6 6 6"), 14.dp, Color(0xFF8A9099), 2f)
        }
        return
    }
    Box(
        Modifier.padding(start = 8.dp).size(width = 46.dp, height = 36.dp).clip(RoundedCornerShape(18.dp)).background(GColors.Surface),
        contentAlignment = Alignment.Center,
    ) {
        SvgIcon(listOf(if (shut) "M6 9l6 6 6-6" else "M6 15l6-6 6 6"), 20.dp, GColors.TextPrimary, 2.4f)
    }
}

/** Two pill buttons, in the look of the home page chips, that fold away or open every card named in [keys]. */
@Composable
internal fun FoldBar(keys: List<String>, safe: SafeState) {
    if (WhiteLook.on) {
        // v0.1.382 (sample E92): two small blue words at the right instead of the two big buttons
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            listOf(true, false).forEachIndexed { i, hide ->
                if (i == 1) BasicText(" · ", style = slabel(11, Color(0xFF8A9099)))
                BasicText(
                    if (hide) t("Hide all", "সব লুকান") else t("Show all", "সব দেখান"),
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { keys.forEach { safe.folded[it] = hide } }.padding(horizontal = 4.dp, vertical = 4.dp),
                    style = slabel(11, Color(0xFF2F6FDB), FontWeight.Medium),
                )
            }
        }
        return
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(true, false).forEach { hide ->
            Row(
                Modifier.clip(RoundedCornerShape(22.dp)).background(GColors.SurfaceHigh).clickable { keys.forEach { safe.folded[it] = hide } }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SvgIcon(
                    listOf(if (hide) "M6 17l6-6 6 6" else "M6 7l6 6 6-6", if (hide) "M6 11l6-6 6 6" else "M6 13l6 6 6-6"),
                    20.dp, GColors.TextPrimary, 2.2f,
                )
                BasicText(if (hide) t("Hide all", "সব লুকান") else t("Show all", "সব দেখান"), style = slabel(15, GColors.TextPrimary, FontWeight.Bold))
            }
        }
    }
}

private fun gauge(area: Double): String = "AWG " + SafeChoice.awg(area) + " · SWG " + SafeChoice.swg(area)

/** The typed numbers of this section go into [safe] while the keypad types into [edit]. */
@Composable
internal fun SafeTyping(safe: SafeState, edit: LabEdit) {
    LaunchedEffect(edit.text, edit.key) {
        val d = edit.text.toDoubleOrNull() ?: return@LaunchedEffect
        if (d.isNaN() || d.isInfinite() || d < 0.0) return@LaunchedEffect
        when (edit.key) {
            "len" -> safe.length = d
            "hours" -> if (d > 0.0 && d <= 24.0) safe.hours = d
            "rate" -> safe.rate = d
            "backup" -> if (d > 0.0 && d <= 240.0) safe.backup = d
        }
    }
}

/**
 * Step 7 of the Ohm page: wire, fuse, split of the power and supply size for a load of [watts] taking [amps] at [volts].
 * [ohms] is the resistance of the load. Every number is a careful general value, said so on the page.
 */
@Composable
internal fun SafeChoicesPanel(volts: Double, amps: Double, watts: Double, ohms: Double, safe: SafeState, edit: LabEdit) {
    SafeTyping(safe, edit)
    val current = Math.abs(amps)
    val v = Math.abs(volts)
    Column(Modifier.fillMaxWidth().toolCardShadow(RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(GColors.Surface).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // ---- Wire
        FoldBar(listOf("s_wire", "s_fuse", "s_split", "s_supply"), safe)
        SubCard(t("Wire", "তার") + " (" + sf(current) + " A)", "s_wire", safe) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip(t("Open air", "ফাঁকা জায়গা"), !safe.conduit) { safe.conduit = false }
                Chip(t("In conduit", "কন্ডুইটে"), safe.conduit) { safe.conduit = true }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("STRANDS", "সুতা"), style = slabel(10, GColors.TextSecondary))
                listOf(1, 3, 7, 19, 26, 27, 76).forEach { n -> Chip(if (n == 1) t("Solid", "সলিড") else n.toString(), safe.strands == n) { safe.strands = n } }
            }
            val dropCu = SafeChoice.dropAreaNeed(current, safe.length, v, safe.dropPct, false)
            val dropAl = SafeChoice.dropAreaNeed(current, safe.length, v, safe.dropPct, true)
            val cu = SafeChoice.wire(current, false, safe.conduit, dropCu)
            val al = SafeChoice.wire(current, true, safe.conduit, dropAl)
            if (cu == null || al == null) {
                BasicText(t("Type a voltage and a current to see the wire.", "তার দেখতে ভোল্টেজ ও কারেন্ট লিখুন।"), style = slabel(12, GColors.TextSecondary))
            } else if (cu.tooBig || al.tooBig) {
                BasicText(
                    t("This current is above the table. Use several wires in parallel and ask an electrician.", "এই কারেন্ট টেবিলের উপরে। কয়েকটা তার সমান্তরালে নিন এবং ইলেকট্রিশিয়ানের পরামর্শ নিন।"),
                    style = slabel(12, RedText),
                )
            } else {
                listOf(t("Copper", "তামা") to cu, t("Alum.", "অ্যালু.") to al).forEach { (name, w) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(name, modifier = Modifier.width(54.dp), style = slabel(12, GColors.TextPrimary, FontWeight.Bold))
                        Cell(t("GOOD", "ভালো"), sf(w.goodArea) + " mm²", gauge(w.goodArea), true, Modifier.weight(1f))
                        Cell(t("NOT BELOW", "এর নিচে নয়"), sf(w.minArea) + " mm²", gauge(w.minArea), false, Modifier.weight(1f))
                    }
                }
                if (safe.strands > 1) {
                    listOf(t("Copper", "তামা") to cu, t("Alum.", "অ্যালু.") to al).forEach { (name, w) ->
                        val d = SafeChoice.strandDiameter(w.goodArea, safe.strands)
                        val swg = SafeChoice.swgNearest(d)
                        BasicText(
                            name + ": " + safe.strands + " × " + sf(Math.round(d * 100.0) / 100.0) + " mm" + t(" each (about SWG ", " প্রতিটি (প্রায় SWG ") + swg + "), " + safe.strands + "/" + swg + " SWG",
                            style = slabel(11, GColors.TextSecondary),
                        )
                    }
                    BasicText(
                        t("Shops round the strand size, so check that the total area of the real cable is not below the GOOD value.", "দোকানের তারে সুতার মাপ গোল করা থাকে, তাই আসল তারের মোট ক্ষেত্রফল ভালো মানের নিচে নয় কি না মিলিয়ে নিন।"),
                        style = slabel(11, GColors.TextSecondary),
                    )
                }
                // v0.1.259: the size a shop sells it by (RM): the smallest common shop size that is not below the GOOD area
                val rmCu = shopRm(cu.goodArea)
                val rmAl = shopRm(al.goodArea)
                BasicText(
                    t("Shop size: ", "দোকানের সাইজ: ") + t("Copper ", "তামা ") + (rmCu ?: t("above 95 RM, ask the supplier", "৯৫ RM-এর উপরে, সরবরাহকারীকে জিজ্ঞেস করুন")) +
                        "  ·  " + t("Alum. ", "অ্যালু. ") + (rmAl ?: t("above 95 RM, ask the supplier", "৯৫ RM-এর উপরে, সরবরাহকারীকে জিজ্ঞেস করুন")),
                    style = slabel(13, GColors.TextPrimary, FontWeight.SemiBold),
                )
                BasicText(
                    t(
                        "RM is the size marked on the cable, about its area in mm². Brands differ a little, so check that the total area of the real cable is not below the GOOD value.",
                        "RM হলো তারের গায়ে লেখা সাইজ, মোটামুটি mm² ক্ষেত্রফল। ব্র্যান্ডভেদে সামান্য আলাদা, তাই আসল তারের মোট ক্ষেত্রফল ভালো মানের নিচে নয় তা দেখে নিন।",
                    ),
                    style = slabel(11, GColors.TextSecondary),
                )
                Row(Modifier.clickable { safe.moreUnits = !safe.moreUnits }.padding(vertical = 2.dp)) {
                    BasicText((if (safe.moreUnits) "▾ " else "▸ ") + t("More units", "আরও একক"), style = slabel(12, GColors.TextPrimary, FontWeight.SemiBold))
                }
                if (safe.moreUnits) {
                    listOf(t("Copper", "তামা") to cu, t("Alum.", "অ্যালু.") to al).forEach { (name, w) ->
                        val mm = SafeChoice.diameter(w.goodArea)
                        BasicText(
                            name + ": " + t("diameter ", "ব্যাস ") + sf(Math.round(mm * 100.0) / 100.0) + " mm = " + sf(Math.round(mm / 25.4 * 1000.0) / 1000.0) + " in · " + sf(Math.round(SafeChoice.kcmil(w.goodArea) * 100.0) / 100.0) + " kcmil",
                            style = slabel(11, GColors.TextSecondary),
                        )
                    }
                }
                BasicText(
                    t(
                        "Careful general values. In a conduit, a bundle or a hot place the wire is one size thicker. Aluminium is not advised in such small sizes.",
                        "সাবধানি সাধারণ মান। কন্ডুইট, বান্ডিল বা গরম জায়গায় তার এক ধাপ মোটা নিন। এত ছোট সাইজে অ্যালুমিনিয়াম তার সাধারণত ব্যবহার করা হয় না।",
                    ),
                    style = slabel(11, GColors.TextSecondary),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(t("Length", "দৈর্ঘ্য"), style = slabel(12, GColors.TextSecondary))
                    NumBox(safe.length, "m", "len", edit)
                    BasicText(t("Drop", "ড্রপ"), style = slabel(12, GColors.TextSecondary))
                    listOf(1.0, 3.0, 5.0).forEach { p -> Chip(sf(p) + "%", safe.dropPct == p) { safe.dropPct = p } }
                }
                if (safe.length > 0.0 && v > 0.0) {
                    val dv = SafeChoice.dropVolts(current, safe.length, cu.goodArea, false)
                    BasicText(
                        t("Copper at the GOOD size: drop ", "তামা ভালো সাইজে: ড্রপ ") + sf(Math.round(dv * 1000.0) / 1000.0) + " V (" + sf(Math.round(dv / v * 10000.0) / 100.0) + " %), " +
                            t("go and return run, at 20 °C.", "যাওয়া-আসার তার, ২০ °C-এ।"),
                        style = slabel(11, GColors.TextSecondary),
                    )
                }
            }
        }
        // ---- Fuse
        run {
            val fuse = SafeChoice.fuse(current)
            val cuWire = SafeChoice.wire(current, false, safe.conduit, 0.0)
            SubCard(t("Fuse", "ফিউজ"), "s_fuse", safe) {
                if (fuse.isNaN()) {
                    BasicText(t("This current is above the fuse list.", "এই কারেন্ট ফিউজের তালিকার উপরে।"), style = slabel(12, RedText))
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Cell(t("GOOD", "ভালো"), sf(fuse) + " A", "", true, Modifier.weight(1f))
                        Cell(t("NOT BELOW", "এর নিচে নয়"), sf(Math.round(current * 1.25 * 100.0) / 100.0) + " A", "", false, Modifier.weight(1f))
                    }
                    BasicText(
                        t("A fuse of the same size as the load blows at the normal load.", "লোডের সমান ফিউজ স্বাভাবিক লোডেই পুড়ে যাবে।"),
                        style = slabel(11, GColors.TextSecondary),
                    )
                    if (cuWire != null && !cuWire.tooBig) {
                        if (fuse > cuWire.goodAmps) {
                            BasicText(t("This fuse is bigger than the GOOD copper wire can carry. Take a thicker wire.", "এই ফিউজ ভালো মানের তামার তারের ক্ষমতার চেয়ে বড়। মোটা তার নিন।"), style = slabel(11, RedText))
                        }
                        val mcb = SafeChoice.mcb(current, cuWire.goodAmps)
                        BasicText(
                            if (mcb.isNaN()) t("No MCB fits this wire (the smallest common MCB is 6 A). Use a fuse or a thicker wire.", "এই তারের জন্য কোনো MCB মেলে না (সবচেয়ে ছোট প্রচলিত MCB ৬ A)। ফিউজ বা মোটা তার নিন।")
                            else t("MCB: ", "MCB: ") + sf(mcb) + " A",
                            style = slabel(11, GColors.TextSecondary),
                        )
                    }
                }
            }
        }
        // ---- Split of the power
        SafeChoice.split(watts)?.let { s ->
            val each = ohms * s.count
            val std = ResistorMath.nearest(each, 5.0, 2)
            if (!std.isNaN()) {
                val total = std / s.count
                val off = Math.abs(total - ohms) / ohms * 100.0
                SubCard(t("Split the power", "পাওয়ার ভাগ করা"), "s_split", safe) {
                    BasicText(s.count.toString() + " × " + Electronics.ohmText(std) + t(" in parallel", " সমান্তরালে"), style = slabel(15, GColors.TextPrimary, FontWeight.Bold))
                    BasicText("= " + Electronics.ohmText(total) + "  (" + t("off by ", "পার্থক্য ") + sf(Math.round(off * 10.0) / 10.0) + " %)", style = slabel(11, GColors.TextSecondary))
                    BasicText(
                        t("Each takes ", "প্রতিটি নেয় ") + sf(Math.round(s.eachWatts * 10.0) / 10.0) + " W, " + t("so ", "তাই ") + sf(s.rating) + " W " +
                            t("resistors are enough (", "রেজিস্টর যথেষ্ট (") + sf(Math.round(s.rating / s.eachWatts * 10.0) / 10.0) + "× " + t("margin).", "গুণ মার্জিন)।") + " " +
                            t("One big resistor of this power is heavy and hot; several small ones share the heat.", "এত পাওয়ারের একটা বড় রেজিস্টর ভারী ও গরম হয়; কয়েকটা ছোট রেজিস্টর তাপ ভাগ করে নেয়।"),
                        style = slabel(11, GColors.TextSecondary),
                    )
                }
            }
        }
        // ---- Supply size
        run {
            val va = SafeChoice.supplyVa(watts)
            SubCard(t("Transformer / supply", "ট্রান্সফর্মার / সাপ্লাই"), "s_supply", safe) {
                if (va.isNaN()) {
                    BasicText(t("This power is above the size list.", "এই পাওয়ার সাইজের তালিকার উপরে।"), style = slabel(12, RedText))
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Cell(t("GOOD", "ভালো"), sf(va) + " VA", "", true, Modifier.weight(1f))
                        Cell(t("NOT BELOW", "এর নিচে নয়"), sf(Math.round(watts * 10.0) / 10.0) + " VA", "", false, Modifier.weight(1f))
                    }
                    BasicText(t("Load plus 25 % margin, next standard size.", "লোড আর ২৫% মার্জিন, পরের স্ট্যান্ডার্ড সাইজ।"), style = slabel(11, GColors.TextSecondary))
                }
            }
        }
    }
}

/** Step 8 of the Ohm page: what the load costs to run. The price of a unit is typed by the user. */
@Composable
internal fun CostPanel(watts: Double, safe: SafeState, edit: LabEdit) {
    val perHour = watts / 1000.0
    val perDay = perHour * safe.hours
    val perMonth = perDay * 30.0
    Column(Modifier.fillMaxWidth().toolCardShadow(RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(GColors.Surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("Use", "ব্যবহার"), style = slabel(12, GColors.TextSecondary))
            NumBox(safe.hours, t("h/day", "ঘণ্টা/দিন"), "hours", edit, 88.dp)
            BasicText(t("Rate", "দাম"), style = slabel(12, GColors.TextSecondary))
            NumBox(safe.rate, "৳/kWh", "rate", edit, 88.dp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Cell(t("PER HOUR", "প্রতি ঘণ্টা"), sf(Math.round(perHour * 1000.0) / 1000.0) + " kWh", "", true, Modifier.weight(1f))
            Cell(t("PER DAY", "প্রতি দিন"), sf(Math.round(perDay * 1000.0) / 1000.0) + " kWh", "", true, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Cell(t("PER MONTH (30 d)", "প্রতি মাস (৩০ দিন)"), sf(Math.round(perMonth * 100.0) / 100.0) + " kWh", "", true, Modifier.weight(1f))
            Cell(
                t("COST / MONTH", "মাসে খরচ"),
                if (safe.rate > 0.0) sf(Math.round(perMonth * safe.rate)) + " ৳" else "—",
                if (safe.rate > 0.0) "" else t("type your rate", "আপনার দাম লিখুন"), true, Modifier.weight(1f),
            )
        }
    }
}

/** v0.1.259: common shop sizes of house and power wire (RM, about mm²). */
private val SHOP_RM = listOf(1.0, 1.3, 1.5, 2.0, 3.0, 4.0, 6.0, 10.0, 16.0, 25.0, 35.0, 50.0, 70.0, 95.0)

/** The smallest common shop size that is not below [area] (mm²), written like "1.5 RM"; null above the list. */
private fun shopRm(area: Double): String? {
    val size = SHOP_RM.firstOrNull { it >= area - 1e-9 } ?: return null
    return (if (size == Math.floor(size)) size.toInt().toString() else size.toString()) + " RM"
}
