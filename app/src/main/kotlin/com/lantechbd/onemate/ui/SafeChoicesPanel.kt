package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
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
    /** v0.1.401 (sample E157-B): the open tab of Safe choices in the light look (s_wire, s_fuse, s_supply or s_split). */
    var tab by mutableStateOf("s_wire")
    /** v0.1.401 (sample E158-2): where the circuit is: 0 home, 1 bath or outdoor, 2 shop. */
    var place by mutableStateOf(0)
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
        // v0.1.401 (sample E157): soft green for GOOD, soft amber for NOT BELOW
        Column(modifier.clip(RoundedCornerShape(12.dp)).background(if (good) Color(0xFFE6F4EA) else Color(0xFFFFF3E0)).padding(horizontal = 11.dp, vertical = 8.dp)) {
            BasicText((if (good) "✓ " else "") + name, style = slabel(10, if (good) Color(0xFF1E8E3E) else Color(0xFFC77700), FontWeight.SemiBold))
            BasicText(value, maxLines = 1, style = slabel(16, Color(0xFF22252B), FontWeight.Bold))
            if (note.isNotEmpty()) BasicText(note, maxLines = 1, style = slabel(10, Color(0xFF6B7079)))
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
    // v0.1.401 (sample E157-B): in the light look the four cards of Safe choices are tabs; only the open one shows, on a white card
    if (WhiteLook.on && key in SAFE_TABS) {
        if (safe.tab != key) return
        val shape = RoundedCornerShape(18.dp)
        Column(Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
        return
    }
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
    // v0.1.409 (owner picture E157-A): in the light look one "what to buy" card and a card for each answer
    if (WhiteLook.on) { SafeChoicesLight(current, v, watts, ohms, safe, edit); return }
    val light = WhiteLook.on
    Column(
        if (light) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().toolCardShadow(RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(GColors.Surface).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(if (light) 10.dp else 8.dp),
    ) {
        if (light) SafeLightTabs(current, v, watts, ohms, safe) else FoldBar(listOf("s_wire", "s_fuse", "s_split", "s_supply"), safe)
        // ---- Wire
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
        if (light) SafeLightGlance(current, watts, ohms, safe)
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// v0.1.401 (sample E157-B): Safe choices in the light look. Four tabs; the open tab starts with its GOOD answer in big
// type; under the card the other answers at a glance, a tap opens their tab.
// ---------------------------------------------------------------------------------------------------------------------

private val SAFE_TABS = listOf("s_wire", "s_fuse", "s_supply", "s_split")
private val SafeInk = Color(0xFF22252B)
private val SafeGrey = Color(0xFF6B7079)
private val SafeOk = Color(0xFF1E8E3E)
private val SafeOkSoft = Color(0xFFE6F4EA)

/** The answer of each tab in a few words: its name, the GOOD value and a line under it, or null when there is none. */
private fun safeAnswer(key: String, current: Double, watts: Double, ohms: Double, safe: SafeState): Triple<String, String, String>? = when (key) {
    "s_wire" -> SafeChoice.wire(current, false, safe.conduit, 0.0)?.takeIf { !it.tooBig }?.let {
        Triple(t("Wire", "তার"), sf(it.goodArea) + " mm²", t("copper", "তামা") + (shopRm(it.goodArea)?.let { r -> " · " + r } ?: ""))
    }
    "s_fuse" -> SafeChoice.fuse(current).takeIf { !it.isNaN() }?.let { f ->
        val cu = SafeChoice.wire(current, false, safe.conduit, 0.0)
        val mcb = if (cu != null && !cu.tooBig) SafeChoice.mcb(current, cu.goodAmps) else Double.NaN
        Triple(t("Fuse", "ফিউজ"), sf(f) + " A", if (mcb.isNaN()) "" else "MCB " + sf(mcb) + " A")
    }
    "s_supply" -> SafeChoice.supplyVa(watts).takeIf { !it.isNaN() }?.let { Triple(t("Supply", "সাপ্লাই"), sf(it) + " VA", t("load + 25 %", "লোড + ২৫%")) }
    else -> SafeChoice.split(watts)?.let { sp ->
        val std = ResistorMath.nearest(ohms * sp.count, 5.0, 2)
        if (std.isNaN()) null else Triple(t("Split", "ভাগ"), sp.count.toString() + " × " + Electronics.ohmText(std), sf(sp.rating) + " W " + t("each", "প্রতিটি"))
    }
}

/** The tab row and the big GOOD answer of the open tab. */
@Composable
private fun SafeLightTabs(current: Double, v: Double, watts: Double, ohms: Double, safe: SafeState) {
    // Split is shown only when the power needs it
    val tabs = SAFE_TABS.filter { it != "s_split" || safeAnswer(it, current, watts, ohms, safe) != null }
    LaunchedEffect(tabs) { if (safe.tab !in tabs) safe.tab = "s_wire" }
    val names = mapOf("s_wire" to t("Wire", "তার"), "s_fuse" to t("Fuse", "ফিউজ"), "s_supply" to t("Supply", "সাপ্লাই"), "s_split" to t("Split", "ভাগ"))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFF3F5F8)).padding(3.dp)) {
        tabs.forEach { key ->
            val on = safe.tab == key
            Box(
                Modifier.weight(1f).then(if (on) Modifier.whiteSoft(RoundedCornerShape(9.dp)) else Modifier).clip(RoundedCornerShape(9.dp))
                    .background(if (on) Color(0xFFFFFFFE) else Color.Transparent).clickable { safe.tab = key }.padding(vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) { BasicText(names[key] ?: key, maxLines = 1, style = slabel(13, if (on) WhiteLook.BlueDeep else SafeGrey, FontWeight.SemiBold)) }
        }
    }
    val answer = safeAnswer(safe.tab, current, watts, ohms, safe) ?: return
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(26.dp)).background(SafeOkSoft), contentAlignment = Alignment.Center) {
            SvgIcon(listOf("M20 6L9 17l-5-5"), 26.dp, SafeOk, 2.4f)
        }
        Column {
            BasicText(t("GOOD ", "ভালো ") + answer.first.uppercase(), style = slabel(10, SafeOk, FontWeight.SemiBold))
            BasicText(answer.second, maxLines = 1, style = slabel(26, SafeInk, FontWeight.Bold))
            if (answer.third.isNotEmpty()) BasicText(answer.third, maxLines = 1, style = slabel(12, SafeGrey))
        }
    }
}

/** The other answers at a glance; a tap opens their tab. */
@Composable
private fun SafeLightGlance(current: Double, watts: Double, ohms: Double, safe: SafeState) {
    val others = SAFE_TABS.filter { it != safe.tab }.mapNotNull { k -> safeAnswer(k, current, watts, ohms, safe)?.let { k to it } }
    if (others.isEmpty()) return
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(horizontal = 14.dp, vertical = 10.dp)) {
        BasicText(t("THE REST AT A GLANCE", "বাকিগুলো এক নজরে"), modifier = Modifier.padding(bottom = 4.dp), style = slabel(10, SafeGrey, FontWeight.SemiBold))
        others.forEachIndexed { i, (key, a) ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF0F1F3)))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { safe.tab = key }.padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(SafeOkSoft), contentAlignment = Alignment.Center) {
                    SvgIcon(listOf("M20 6L9 17l-5-5"), 16.dp, SafeOk, 2.2f)
                }
                BasicText(a.first, modifier = Modifier.weight(1f), style = slabel(14, SafeInk, FontWeight.SemiBold))
                BasicText(a.second, maxLines = 1, style = slabel(15, SafeInk, FontWeight.Bold))
                SvgIcon(listOf("M9 6l6 6-6 6"), 16.dp, Color(0xFFB0B4BC), 2f)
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
    // v0.1.401 (sample E158-1): the light look
    if (WhiteLook.on) { CostLight(watts, perHour, perDay, perMonth, safe, edit); return }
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


// ---------------------------------------------------------------------------------------------------------------------
// v0.1.401 (sample E158-1): Running cost in the light look. The cost of a month in big type, the hour, day and month
// tiles, hours a day with − and + and quick chips, the rate, and how much one hour less a day saves.
// ---------------------------------------------------------------------------------------------------------------------

@Composable
private fun CostLight(watts: Double, perHour: Double, perDay: Double, perMonth: Double, safe: SafeState, edit: LabEdit) {
    val shape = RoundedCornerShape(18.dp)
    val rate = safe.rate
    fun money(d: Double): String = "৳ " + String.format(java.util.Locale.US, "%,.0f", d)
    fun money1(d: Double): String = "৳ " + sf(Math.round(d * 10.0) / 10.0)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BasicText(t("COST / MONTH", "মাসে খরচ"), style = slabel(10, SafeGrey, FontWeight.SemiBold))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicText(if (rate > 0.0) money(perMonth * rate) else "—", style = slabel(32, SafeInk, FontWeight.Bold))
                BasicText(if (rate > 0.0) t("30 days", "৩০ দিন") else t("type your rate below", "নিচে দাম লিখুন"), modifier = Modifier.padding(bottom = 6.dp), style = slabel(12, SafeGrey))
            }
            BasicText(
                sf(Math.round(watts).toDouble()) + " W × " + sf(safe.hours) + t(" h a day", " ঘণ্টা দিনে") + (if (rate > 0.0) " × ৳ " + sf(rate) + t(" per unit", " প্রতি ইউনিট") else ""),
                style = slabel(12, SafeGrey),
            )
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple(t("Per hour", "প্রতি ঘণ্টা"), perHour, 3), Triple(t("Per day", "প্রতি দিন"), perDay, 2), Triple(t("Per month", "প্রতি মাস"), perMonth, 0),
                ).forEach { (name, kwh, digits) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF3F5F8)).padding(horizontal = 10.dp, vertical = 8.dp)) {
                        BasicText(name, maxLines = 1, style = slabel(10, SafeGrey))
                        val k = Math.pow(10.0, digits.toDouble())
                        BasicText(sf(Math.round(kwh * k) / k) + " kWh", maxLines = 1, style = slabel(13, SafeInk, FontWeight.Bold))
                        if (rate > 0.0) BasicText(if (digits == 0) money(kwh * rate) else money1(kwh * rate), maxLines = 1, style = slabel(11, WhiteLook.BlueDeep, FontWeight.SemiBold))
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("Use a day", "দিনে চলে"), modifier = Modifier.weight(1f), style = slabel(14, SafeInk, FontWeight.Medium))
                listOf(false, true).forEachIndexed { i, up ->
                    if (i == 1) BasicText(sf(safe.hours) + " h", modifier = Modifier.width(70.dp), style = slabel(16, SafeInk, FontWeight.Bold).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center))
                    Box(
                        Modifier.size(34.dp).clip(RoundedCornerShape(17.dp)).background(WhiteLook.EqSoft).clickable {
                            safe.hours = if (up) Math.min(24.0, safe.hours + 1.0) else Math.max(0.5, safe.hours - 1.0)
                        },
                        contentAlignment = Alignment.Center,
                    ) { SvgIcon(if (up) listOf("M12 5v14", "M5 12h14") else listOf("M5 12h14"), 16.dp, WhiteLook.BlueDeep, 2.2f) }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF0F1F3)))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("Rate per unit", "প্রতি ইউনিটের দাম"), modifier = Modifier.weight(1f), style = slabel(14, SafeInk, FontWeight.Medium))
                NumBox(safe.rate, "৳/kWh", "rate", edit, 88.dp)
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1.0, 3.0, 6.0, 12.0, 24.0).forEach { h -> Chip(sf(h) + " h", safe.hours == h) { safe.hours = h } }
            }
        }
        // How much one hour less a day saves in a month
        if (rate > 0.0 && safe.hours > 1.0) Column(
            Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(t("HOW TO SAVE", "কীভাবে বাঁচাবেন"), style = slabel(10, SafeGrey, FontWeight.SemiBold))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(SafeOkSoft), contentAlignment = Alignment.Center) {
                    SvgIcon(listOf("M12 5v14", "M6 13l6 6 6-6"), 16.dp, SafeOk, 2.2f)
                }
                BasicText(
                    t("1 hour less a day saves ", "দিনে ১ ঘণ্টা কম চালালে মাসে বাঁচে ") + money(watts / 1000.0 * 30.0 * rate) + t(" a month", ""),
                    modifier = Modifier.weight(1f), style = slabel(13, SafeInk, FontWeight.Medium),
                )
            }
        }
    }
}


// ---------------------------------------------------------------------------------------------------------------------
// v0.1.409 (owner picture E157-A): Safe choices in the light look. WHAT TO BUY on top (wire, MCB, supply), then one card
// each: Wire (open air / conduit, strands / solid, GOOD and NOT BELOW, voltage drop bar with the limit mark), Fuse and
// MCB (GOOD and NOT BELOW, a blue line when the MCB fits the wire), Transformer / supply, and Split when the power needs it.
// ---------------------------------------------------------------------------------------------------------------------

private val SafeAmber = Color(0xFFC77700)
private val SafeAmberSoft = Color(0xFFFFF3E0)
private val IconWire = listOf("M4 17c2.5 0 3-9 8-9s5.5 9 8 9", "M4 17m-1.6 0a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0-3.2 0", "M20 17m-1.6 0a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0-3.2 0")
private val IconMcb = listOf("M7 3h10a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z", "M9.5 7h5v5h-5z", "M12 15v3")
private val IconFuse = listOf("M5 9h14a3 3 0 0 1 0 6H5a3 3 0 0 1 0-6z", "M7 12h10")
private val IconSupply = listOf("M8 4c3 0 3 4 0 4c3 0 3 4 0 4c3 0 3 4 0 4c3 0 3 4 0 4", "M16 4c-3 0-3 4 0 4c-3 0-3 4 0 4c-3 0-3 4 0 4c-3 0-3 4 0 4", "M11 3v18M13 3v18")
private val IconSplit = listOf("M12 3v6", "M12 9l-7 6M12 9v6M12 9l7 6")

@Composable
private fun SafeIcon(icon: List<String>, size: Int = 44) = Box(
    Modifier.size(size.dp).clip(RoundedCornerShape(14.dp)).background(WhiteLook.EqSoft), contentAlignment = Alignment.Center,
) { SvgIcon(icon, (size / 2).dp, WhiteLook.BlueDeep, 1.8f) }

@Composable
private fun SafeCardLight(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
}

@Composable
private fun SafeHead(icon: List<String>, title: String, sub: String) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    SafeIcon(icon)
    Column {
        BasicText(title, style = slabel(17, SafeInk, FontWeight.Bold))
        BasicText(sub, style = slabel(12, SafeGrey))
    }
}

/** GOOD (soft green) and NOT BELOW (soft amber) side by side. */
@Composable
private fun SafeGoodNot(good: String, goodSub: String, notBelow: String, notSub: String) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(SafeOkSoft).padding(horizontal = 13.dp, vertical = 10.dp)) {
        BasicText("✓ " + t("GOOD", "ভালো"), style = slabel(11, SafeOk, FontWeight.SemiBold))
        BasicText(good, maxLines = 1, style = slabel(20, SafeInk, FontWeight.Bold))
        if (goodSub.isNotEmpty()) BasicText(goodSub, maxLines = 1, style = slabel(12, SafeGrey))
    }
    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(SafeAmberSoft).padding(horizontal = 13.dp, vertical = 10.dp)) {
        BasicText(t("NOT BELOW", "এর নিচে নয়"), style = slabel(11, SafeAmber, FontWeight.SemiBold))
        BasicText(notBelow, maxLines = 1, style = slabel(20, SafeInk, FontWeight.Bold))
        if (notSub.isNotEmpty()) BasicText(notSub, maxLines = 1, style = slabel(12, SafeGrey))
    }
}

/** A row of two choices: a grey track, the chosen one white with blue text. */
@Composable
private fun SafeSeg(a: String, b: String, firstOn: Boolean, onFirst: () -> Unit, onSecond: () -> Unit) = Row(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFF3F5F8)).padding(3.dp)) {
    listOf(a to firstOn, b to !firstOn).forEachIndexed { i, (name, on) ->
        BasicText(
            name, maxLines = 1,
            modifier = Modifier.then(if (on) Modifier.whiteSoft(RoundedCornerShape(9.dp)) else Modifier).clip(RoundedCornerShape(9.dp))
                .background(if (on) Color(0xFFFFFFFE) else Color.Transparent).clickable { if (i == 0) onFirst() else onSecond() }.padding(horizontal = 12.dp, vertical = 6.dp),
            style = slabel(13, if (on) WhiteLook.BlueDeep else SafeGrey, FontWeight.SemiBold),
        )
    }
}

@Composable
private fun SafeChoicesLight(current: Double, v: Double, watts: Double, ohms: Double, safe: SafeState, edit: LabEdit) {
    fun kva(va: Double) = if (va >= 1000.0) sf(Math.round(va / 100.0) / 10.0) + " kVA" else sf(Math.round(va).toDouble()) + " VA"
    val dropCu = SafeChoice.dropAreaNeed(current, safe.length, v, safe.dropPct, false)
    val cu = SafeChoice.wire(current, false, safe.conduit, dropCu)
    val wireOk = cu != null && !cu.tooBig
    val fuse = SafeChoice.fuse(current)
    val mcb = if (wireOk) SafeChoice.mcb(current, cu!!.goodAmps) else Double.NaN
    val va = SafeChoice.supplyVa(watts)
    val strandText = if (wireOk && safe.strands > 1) " · " + safe.strands + "/" + sf(Math.round(SafeChoice.strandDiameter(cu!!.goodArea, safe.strands) * 100.0) / 100.0) else ""
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!wireOk) {
            SafeCardLight {
                BasicText(
                    if (cu == null) t("Type a voltage and a current to see the wire.", "তার দেখতে ভোল্টেজ ও কারেন্ট লিখুন।")
                    else t("This current is above the table. Use several wires in parallel and ask an electrician.", "এই কারেন্ট টেবিলের উপরে। কয়েকটা তার সমান্তরালে নিন এবং ইলেকট্রিশিয়ানের পরামর্শ নিন।"),
                    style = slabel(13, SafeGrey),
                )
            }
            return@Column
        }
        val w = cu!!
        val fits = !fuse.isNaN() && fuse <= w.goodAmps
        // ---- What to buy
        SafeCardLight {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("WHAT TO BUY", "যা কিনবেন"), modifier = Modifier.weight(1f), style = slabel(11, SafeGrey, FontWeight.SemiBold))
                BasicText(if (fits) "● " + t("all safe", "সব নিরাপদ") else "● " + t("check the fuse", "ফিউজ দেখুন"), style = slabel(13, if (fits) SafeOk else SafeAmber, FontWeight.SemiBold))
            }
            val rows = listOf(
                Triple(IconWire, t("Wire", "তার") to (t("copper · not below ", "তামা · এর নিচে নয় ") + sf(w.minArea)), sf(w.goodArea) + " mm²"),
                Triple(IconMcb, "MCB" to (if (fuse.isNaN()) "" else t("fuse ", "ফিউজ ") + sf(fuse) + " A"), if (mcb.isNaN()) "—" else sf(mcb) + " A"),
                Triple(IconSupply, t("Supply", "সাপ্লাই") to (t("not below ", "এর নিচে নয় ") + kva(watts * 1.25)), if (va.isNaN()) "—" else kva(va)),
            )
            rows.forEachIndexed { i, (icon, text, value) ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF0F1F3)))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SafeIcon(icon)
                    Column(Modifier.weight(1f)) {
                        BasicText(text.first, style = slabel(16, SafeInk, FontWeight.SemiBold))
                        if (text.second.isNotEmpty()) BasicText(text.second, style = slabel(12, SafeGrey))
                    }
                    BasicText(value, maxLines = 1, style = slabel(20, SafeInk, FontWeight.Bold))
                }
            }
        }
        // ---- Wire
        SafeCardLight {
            SafeHead(IconWire, t("Wire", "তার"), t("copper or aluminium, by the current", "কারেন্ট অনুযায়ী তামা বা অ্যালুমিনিয়াম"))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SafeSeg(t("Open air", "ফাঁকা"), t("Conduit", "কন্ডুইট"), !safe.conduit, { safe.conduit = false }, { safe.conduit = true })
                SafeSeg(t("Strands", "সুতা"), t("Solid", "সলিড"), safe.strands > 1, { if (safe.strands <= 1) safe.strands = 7 }, { safe.strands = 1 })
            }
            SafeGoodNot(sf(w.goodArea) + " mm²", t("copper", "তামা") + strandText, sf(w.minArea) + " mm²", t("copper", "তামা"))
            // Voltage drop over the length (go and return), against the limit
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicText(t("VOLTAGE DROP · ", "ভোল্টেজ ড্রপ · "), style = slabel(11, SafeGrey, FontWeight.SemiBold))
                NumBox(safe.length, "m", "len", edit)
                Spacer(Modifier.weight(1f))
                if (safe.length > 0.0 && v > 0.0) {
                    val dv = SafeChoice.dropVolts(current, safe.length, w.goodArea, false)
                    val pct = dv / v * 100.0
                    BasicText(sf(Math.round(dv * 10.0) / 10.0) + " V · " + sf(Math.round(pct * 10.0) / 10.0) + "%", style = slabel(14, if (pct <= safe.dropPct) SafeOk else SafeAmber, FontWeight.Bold))
                }
            }
            if (safe.length > 0.0 && v > 0.0) {
                val pct = SafeChoice.dropVolts(current, safe.length, w.goodArea, false) / v * 100.0
                val color = if (pct <= safe.dropPct) SafeOk else SafeAmber
                Box(Modifier.fillMaxWidth().height(14.dp)) {
                    Box(Modifier.fillMaxWidth().height(8.dp).align(Alignment.Center).clip(RoundedCornerShape(4.dp)).background(Color(0xFFEEF0F3))) {
                        Box(Modifier.fillMaxWidth((pct / 5.0).toFloat().coerceIn(0.02f, 1f)).height(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
                    }
                    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(14.dp)) {
                        val x = size.width * (safe.dropPct / 5.0).toFloat().coerceIn(0f, 1f)
                        drawLine(SafeAmber, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), 2.dp.toPx())
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    BasicText("0%", modifier = Modifier.weight(1f), style = slabel(11, SafeGrey))
                    BasicText(sf(safe.dropPct) + t("% limit", "% সীমা"), modifier = Modifier.weight(1f), style = slabel(11, SafeGrey))
                    BasicText("5%", style = slabel(11, SafeGrey))
                }
            }
        }
        // ---- Fuse and MCB
        SafeCardLight {
            SafeHead(IconFuse, t("Fuse and MCB", "ফিউজ ও MCB"), t("1.25 × load, next size", "১.২৫ × লোড, পরের সাইজ"))
            if (fuse.isNaN()) BasicText(t("This current is above the fuse list.", "এই কারেন্ট ফিউজের তালিকার উপরে।"), style = slabel(13, SafeGrey))
            else {
                SafeGoodNot(sf(fuse) + " A", t("fuse", "ফিউজ"), sf(Math.round(current * 1.25 * 100.0) / 100.0) + " A", t("fuse", "ফিউজ"))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (mcb.isNaN() || !fits) SafeAmberSoft else WhiteLook.EqSoft).padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val good = !mcb.isNaN() && fits
                    SvgIcon(if (good) listOf("M20 6L9 17l-5-5") else listOf("M12 8v5", "M12 16h.01"), 18.dp, if (good) WhiteLook.BlueDeep else SafeAmber, 2.2f)
                    BasicText(
                        if (mcb.isNaN()) t("No MCB fits this wire (the smallest common MCB is 6 A). Use a fuse or a thicker wire.", "এই তারের জন্য কোনো MCB মেলে না (সবচেয়ে ছোট প্রচলিত MCB ৬ A)। ফিউজ বা মোটা তার নিন।")
                        else if (!fits) t("This fuse is bigger than the GOOD copper wire can carry. Take a thicker wire.", "এই ফিউজ ভালো মানের তামার তারের ক্ষমতার চেয়ে বড়। মোটা তার নিন।")
                        else "MCB " + sf(mcb) + t(" A, type B · fits the ", " A, টাইপ B · মানায় ") + sf(w.goodArea) + t(" mm² wire", " mm² তারের সাথে"),
                        style = slabel(14, if (good) WhiteLook.BlueDeep else SafeAmber, FontWeight.SemiBold),
                    )
                }
            }
        }
        // ---- Split of the power (only when one resistor would be too big)
        SafeChoice.split(watts)?.let { sp ->
            val std = ResistorMath.nearest(ohms * sp.count, 5.0, 2)
            if (!std.isNaN()) SafeCardLight {
                SafeHead(IconSplit, t("Split the power", "পাওয়ার ভাগ করা"), t("several small resistors share the heat", "কয়েকটা ছোট রেজিস্টর তাপ ভাগ করে"))
                SafeGoodNot(sp.count.toString() + " × " + Electronics.ohmText(std), t("in parallel", "সমান্তরালে"), sf(sp.rating) + " W", t("each", "প্রতিটি"))
            }
        }
        // ---- Transformer / supply
        SafeCardLight {
            SafeHead(IconSupply, t("Transformer / supply", "ট্রান্সফর্মার / সাপ্লাই"), t("load + 25 %, next standard size", "লোড + ২৫%, পরের স্ট্যান্ডার্ড সাইজ"))
            if (va.isNaN()) BasicText(t("This power is above the size list.", "এই পাওয়ার সাইজের তালিকার উপরে।"), style = slabel(13, SafeGrey))
            else SafeGoodNot(kva(va), t("standard size", "স্ট্যান্ডার্ড সাইজ"), kva(watts * 1.25), t("load + 25 %", "লোড + ২৫%"))
        }
    }
}
