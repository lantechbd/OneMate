package com.lantechbd.onemate.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.lantechbd.onemate.engine.BoardKind
import com.lantechbd.onemate.engine.BoardPart
import com.lantechbd.onemate.engine.BoardState

/*
 * v0.1.342: the sections of the Ohm page (safe choices, running cost, protection devices, UPS / IPS and battery) on the
 * Electrical and the Electronics pages. The panels are the ones of the Ohm page; here they are folded until a tap.
 */

/** The keypad of the boxes that use [LabEdit] (the number boxes of these panels); it sits on the bottom edge while a box is being typed in. */
@Composable
internal fun LabEditPad(edit: LabEdit) {
    if (edit.key == null) return
    BackHandler(true) { edit.key = null; edit.text = "" }
    // A tap on an empty place of the app closes this keypad (see KeypadGuard)
    androidx.compose.runtime.DisposableEffect(edit) {
        val closer: () -> Unit = { edit.key = null; edit.text = "" }
        KeypadGuard.add(closer)
        onDispose { KeypadGuard.remove(closer) }
    }
    AppPopup(popupPositionProvider = BottomEdgePosition, properties = PopupProperties(focusable = false, clippingEnabled = false)) {
        // v0.1.384: the light look draws its own sheet (rounded top, grip line) around the keypad
        Box(if (WhiteLook.on) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().background(GColors.Background).padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 22.dp)) {
            NumPadLook.Sheet(bleed = 0.dp, inner = 16.dp, bottom = 22.dp, onClose = { edit.key = null; edit.text = "" }) { ToolKeypadCompact(
                last = true,
                onDigit = { d -> edit.text = ToolEdit.digit(edit.text, d) },
                onDot = { edit.text = ToolEdit.dot(edit.text) },
                onBack = { edit.text = ToolEdit.back(edit.text) },
                onNext = { edit.key = null; edit.text = "" },
                onClearAll = { edit.text = "" },
                onClearField = { edit.text = "" },
            ) }
        }
    }
}

/**
 * v0.1.418: lists a numbered section [num] (with its [title]) for the section choice of the export, at the place of the
 * element it is put on. Nothing without a number, outside the light look or on a page with no section list.
 */
@Composable
internal fun Modifier.sectionMark(num: String, title: String): Modifier {
    val sink = LocalSectionSink.current
    if (sink == null || num.isEmpty() || !WhiteLook.on) return this
    val mark = remember(num) { SectionMark(num) }
    mark.title = title
    androidx.compose.runtime.DisposableEffect(sink, mark) {
        sink.marks.add(mark)
        onDispose { sink.marks.remove(mark) }
    }
    return this.onGloballyPositioned { mark.y = it.positionInWindow().y }
}

/** A card whose body opens with a tap on its head; [note] is the small grey line in the head. */
@Composable
internal fun ProFold(title: String, note: String, startOpen: Boolean = false, headCard: Boolean = false, num: String = "", content: @Composable () -> Unit) {
    var open by remember { mutableStateOf(startOpen) }
    // v0.1.411 (samples E164-B, E165): a section with a number [num] (Bangla digits, as the section heads) is a white card
    // with a soft shadow, the number in blue on the left and a blue chevron in a soft blue circle; it is listed for the export
    if (WhiteLook.on && num.isNotEmpty()) {
        val sink = LocalSectionSink.current
        val mark = remember(num) { SectionMark(num) }
        mark.title = title
        if (sink != null) androidx.compose.runtime.DisposableEffect(sink, mark) {
            sink.marks.add(mark)
            onDispose { sink.marks.remove(mark) }
        }
        val cardShape = RoundedCornerShape(22.dp)
        Column(
            Modifier.fillMaxWidth().onGloballyPositioned { mark.y = it.positionInWindow().y }
                .whiteSoft(cardShape).clip(cardShape).background(Color(0xFFFFFFFE)),
        ) {
            Row(
                Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                BasicText(sectionNumberShown(num), modifier = Modifier.width(34.dp), style = label(20, WhiteLook.BlueDeep, FontWeight.Bold))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BasicText(title, maxLines = 1, style = label(17, Color(0xFF22252B), FontWeight.SemiBold))
                    if (note.isNotEmpty()) BasicText(note, maxLines = 3, style = label(12, Color(0xFF6B7079)))
                }
                androidx.compose.foundation.layout.Box(
                    Modifier.padding(start = 8.dp).size(30.dp).clip(RoundedCornerShape(15.dp)).background(WhiteLook.EqSoft), contentAlignment = androidx.compose.ui.Alignment.Center,
                ) { SvgIcon(listOf(if (open) "M6 15l6-6 6 6" else "M6 9l6 6 6-6"), 16.dp, WhiteLook.BlueDeep, 2.4f) }
            }
            if (open) Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
        }
        return
    }
    // v0.1.407 (owner pictures): in the light look a pale grey panel with a soft shadow, the title bigger, a plain grey chevron
    val light = WhiteLook.on
    val shape = RoundedCornerShape(if (light) 24.dp else 18.dp)
    Column(Modifier.fillMaxWidth().then(if (light) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (light) Color(0xFFF5F6F9) else GColors.Surface)) {
        // v0.1.409 (owner pictures E158, E159): [headCard] puts the head on its own white card with a blue chevron in a soft blue circle
        val card = light && headCard
        val headShape = RoundedCornerShape(20.dp)
        Row(
            Modifier.fillMaxWidth().then(if (card) Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp).whiteSoft(headShape).clip(headShape).background(Color(0xFFFFFFFE)) else Modifier)
                .clickable { open = !open }.padding(horizontal = if (light) 18.dp else 14.dp, vertical = if (card) 16.dp else 14.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(title, maxLines = 1, style = label(if (light) 18 else 15, GColors.TextPrimary, FontWeight.Bold))
                if (note.isNotEmpty()) BasicText(note, maxLines = 2, style = label(if (light) 13 else 11, GColors.TextSecondary))
            }
            if (card) androidx.compose.foundation.layout.Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).background(WhiteLook.EqSoft), contentAlignment = androidx.compose.ui.Alignment.Center,
            ) { SvgIcon(listOf(if (open) "M6 15l6-6 6 6" else "M6 9l6 6 6-6"), 18.dp, WhiteLook.BlueDeep, 2.2f) }
            else if (light) SvgIcon(listOf(if (open) "M6 15l6-6 6 6" else "M6 9l6 6 6-6"), 20.dp, Color(0xFF6B7079), 2f)
            else BasicText(if (open) "▾" else "▸", style = label(16, GColors.Amber, FontWeight.Bold))
        }
        if (open) Column(Modifier.fillMaxWidth().padding(top = if (card) 12.dp else 0.dp, start = if (light) 14.dp else 8.dp, end = if (light) 14.dp else 8.dp, bottom = if (light) 16.dp else 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

/**
 * The four sections of the Ohm page for a load of [watts] on [volts] taking [amps] ([ohms] is the load as a resistance).
 * [cost] adds the running cost section; [from] says in a few words what the numbers belong to.
 */
@Composable
internal fun ProSections(
    volts: Double, amps: Double, watts: Double, ohms: Double, safe: SafeState, edit: LabEdit, from: String,
    cost: Boolean = true, safeChoices: Boolean = true, extras: Boolean = true, resistorCard: Boolean = false, numFrom: Int = 0,
): Int {
    // v0.1.411: with [numFrom] above zero (light look) the shown sections are numbered from it, open at the start;
    // the number after the last one is returned for the next section of the page
    var nextNum = numFrom
    val numbered = numFrom > 0 && WhiteLook.on
    fun num(): String = if (numbered) sectionDigits(nextNum++) else ""
    // The typing of the number boxes of all these panels is taken here, so it works whichever card is open
    SafeTyping(safe, edit)
    val ok = volts > 0.0 && amps > 0.0 && !volts.isNaN() && !amps.isNaN() && !volts.isInfinite() && !amps.isInfinite()
    // v0.1.346: the warning above 50 V, as on the Ohm page
    if (ok && volts > 50.0) OverVoltBanner()
    val resistor = remember { ResistorState() }
    val nv = listOf(volts, amps, ohms, watts)
    @Composable
    fun resistorFold() {
        if (extras && resistorCard && ok && ohms > 0.0 && !ohms.isInfinite()) ProFold(t("Load as a resistor", "লোড রেজিস্টর হিসেবে"), from + " · " + t("colour bands, market value, watt rating", "রঙের ব্যান্ড, বাজারের মান, ওয়াট রেটিং"), startOpen = numbered, num = num()) {
            ResistorPanel(resistor, ohms, watts)
        }
    }
    // v0.1.346: the circuit diagram, the graph and the result picture of the Ohm page (V, A, ohm, W of the load)
    @Composable
    fun diagramFold() {
        if (extras && ok) ProFold(t("Source and load diagram", "উৎস ও লোডের ডায়াগ্রাম"), from + " · " + t("source and load with the numbers", "উৎস ও লোড, সংখ্যাসহ"), startOpen = numbered, num = num()) {
            SchematicPanel("resistor", listOf("V", "A", "Ω", "W"), nv)
        }
    }
    @Composable
    fun graphFold() {
        if (extras && ok) ProFold(t("Graph", "গ্রাফ"), from + " · " + t("V-I line of the load", "লোডের V-I রেখা"), startOpen = numbered, num = num()) {
            GraphPanel("resistor", nv, null)
        }
    }
    @Composable
    fun safeFold() {
        if (safeChoices) ProFold(t("Safe choices", "নিরাপদ বাছাই"), from + " · " + t("wire, fuse, MCB, supply size", "তার, ফিউজ, MCB, সাপ্লাই সাইজ"), startOpen = numbered, num = num()) {
            SafeChoicesPanel(volts, amps, watts, ohms, safe, edit)
        }
    }
    @Composable
    fun costFold() {
        if (cost) ProFold(t("Running cost", "চালানোর খরচ"), from + " · " + t("units and bill", "ইউনিট ও বিল"), headCard = true, startOpen = numbered, num = num()) { CostPanel(watts, safe, edit) }
    }
    @Composable
    fun protectFold() {
        ProFold(t("Protection devices", "প্রোটেকশন ডিভাইস"), from + " · " + t("MCB, RCD, RCBO, SPD", "MCB, RCD, RCBO, SPD"), headCard = true, startOpen = numbered, num = num()) {
            ProtectionPanel(watts, amps, safe)
        }
    }
    @Composable
    fun upsFold() {
        ProFold(t("UPS / IPS and battery", "UPS / IPS ও ব্যাটারি"), from + " · " + t("size, battery, charger", "সাইজ, ব্যাটারি, চার্জার"), headCard = true, startOpen = numbered, num = num()) {
            UpsPanel(watts, safe, edit)
        }
    }
    if (numbered) {
        // v0.1.413 (owner): the order of the work: draw the circuit, see its line, choose the part, then the wire, the
        // protection, the cost and the backup; the result picture is placed by the page at its end (ProResultFold)
        diagramFold(); graphFold(); resistorFold(); safeFold(); protectFold(); costFold(); upsFold()
    } else {
        resistorFold(); diagramFold(); graphFold()
        if (extras && ok) ProResultFold(volts, amps, watts, ohms, from, "")
        safeFold(); costFold(); protectFold(); upsFold()
    }
    return nextNum
}

/**
 * The result picture of a load as a section of its own; [num] is its number on a page that numbers its sections
 * ("" = no number). Shown only for numbers above zero.
 */
@Composable
internal fun ProResultFold(volts: Double, amps: Double, watts: Double, ohms: Double, from: String, num: String) {
    val ok = volts > 0.0 && amps > 0.0 && !volts.isNaN() && !amps.isNaN() && !volts.isInfinite() && !amps.isInfinite()
    if (!ok) return
    ProFold(t("Result picture", "ফলাফলের ছবি"), from + " · " + t("a picture of the numbers to save or share", "সংখ্যার ছবি, সেভ বা শেয়ারের জন্য"), startOpen = num.isNotEmpty(), num = num) {
        val data = remember(volts, amps, watts, ohms, from) {
            ResultData(
                t("Ohm's law", "ওহমের সূত্র"), "Electrical",
                listOf(t("Source", "উৎস") to from),
                listOf("V" to sf(Math.round(volts * 1000.0) / 1000.0), "A" to sf(Math.round(amps * 10000.0) / 10000.0), "Ω" to sf(Math.round(ohms * 1000.0) / 1000.0), "W" to sf(Math.round(watts * 1000.0) / 1000.0)),
            )
        }
        ResultPanel(data, onClose = {}, embedded = true)
    }
}

/** v0.1.343: Copy and Share of a short text with the numbers of a page. */
@Composable
internal fun ProCopyShare(text: String) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RefButton(t("Copy numbers", "সংখ্যা কপি"), { clipboard.setText(AnnotatedString(text)) }, Modifier.weight(1f), filled = false)
        RefButton(t("Share", "শেয়ার"), {
            val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
            context.startActivity(Intent.createChooser(send, null))
        }, Modifier.weight(1f), filled = false)
    }
}

/** v0.1.343: how long a battery of [capMah] lasts under a load of [watts] on [volts] (80 % of the capacity is taken as usable). */
@Composable
private fun BatteryLifeCard(volts: Double, watts: Double, edit: LabEdit, num: String = "") {
    var cap by remember { mutableStateOf(2000.0) }
    LaunchedEffect(edit.text, edit.key) {
        val d = edit.text.toDoubleOrNull() ?: return@LaunchedEffect
        if (edit.key == "board_cap" && d > 0.0 && d <= 10_000_000.0) cap = d
    }
    val amps = if (volts > 0.0) watts / volts else 0.0
    val hours = if (amps > 0.0) cap / 1000.0 * 0.8 / amps else 0.0
    ProFold(t("Battery life", "ব্যাটারি কতক্ষণ চলবে"), t("how long a battery lasts on this board", "এই বোর্ডে ব্যাটারি কতক্ষণ চলবে"), startOpen = num.isNotEmpty(), num = num) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(t("Battery capacity", "ব্যাটারির ক্ষমতা"), modifier = Modifier.weight(1f), style = label(12, GColors.TextPrimary))
            NumBox(cap, "mAh", "board_cap", edit, 96.dp)
        }
        BasicText(
            t("Load now ", "এখন লোড ") + sf(Math.round(amps * 1000.0 * 10.0) / 10.0) + " mA  ·  " + t("lasts about ", "চলবে প্রায় ") + sf(Math.round(hours * 10.0) / 10.0) + t(" h", " ঘণ্টা") +
                (if (hours >= 48.0) " (" + sf(Math.round(hours / 24.0 * 10.0) / 10.0) + t(" days)", " দিন)") else ""),
            modifier = Modifier.padding(horizontal = 6.dp), style = label(14, GColors.AmberText, FontWeight.Bold),
        )
        BasicText(t("Hours = capacity × 0.8 (usable part) ÷ current. Real cells give less when they are cold, old or drained fast.", "ঘণ্টা = ক্ষমতা × ০.৮ (ব্যবহারযোগ্য অংশ) ÷ কারেন্ট। ঠান্ডা, পুরনো বা দ্রুত খালি করা সেলে আসল সময় কম হয়।"), modifier = Modifier.padding(horizontal = 6.dp), style = label(11, GColors.TextSecondary))
    }
}

/** v0.1.345: the values of the board for the blocks of the Circuit Lab: the first part of each kind counts. */
private fun labFromBoard(parts: List<BoardPart>): Map<String, Double> {
    val out = LinkedHashMap<String, Double>()
    fun first(k: BoardKind) = parts.filter { it.kind == k }.minByOrNull { it.id }
    val source = first(BoardKind.AC) ?: first(BoardKind.BATTERY)
    if (source != null) out["ac"] = source.first
    first(BoardKind.FUSE)?.let { out["fuse"] = it.first }
    first(BoardKind.TRANSFORMER)?.let { x ->
        val ac = out["ac"]
        if (ac != null && x.first > 0.0) out["xf"] = ac / x.first
    }
    first(BoardKind.BRIDGE)?.let { out["br"] = it.first }
    first(BoardKind.CAPACITOR)?.let { out["cap"] = it.first }
    first(BoardKind.INDUCTOR)?.let { out["ind"] = it.first }
    first(BoardKind.RESISTOR)?.let { out["res"] = it.first }
    first(BoardKind.LAMP)?.let { out["lampV"] = it.first; out["lampW"] = it.second }
    return out
}

private fun labName(key: String): String = when (key) {
    "ac" -> t("Mains V", "উৎস V"); "fuse" -> t("Fuse A", "ফিউজ A"); "xf" -> t("Secondary V", "সেকেন্ডারি V"); "br" -> t("Bridge drop V", "ব্রিজ ড্রপ V")
    "cap" -> "µF"; "ind" -> "mH"; "res" -> "Ω"; "lampV" -> t("Lamp V", "বাতি V"); else -> t("Lamp W", "বাতি W")
}

/** One row of the stress card: a part, how much of its limit it carries (1.0 = the limit), and the words. */
private class StressRow(val name: String, val load: Double, val detail: String)

/**
 * v0.1.344: how much every part of the board carries against its limit: resistor watts, LED mA, lamp and motor volts,
 * fuse amps, controller pins, diodes and small transistors. Below 70 % green, up to 100 % amber, above red.
 */
private fun stressRows(parts: List<BoardPart>, state: BoardState): List<StressRow> {
    val rows = ArrayList<StressRow>()
    for (p in parts) {
        val st = state.parts[p.id] ?: continue
        val name = p.kind.name.lowercase().replaceFirstChar { it.uppercase() } + " #" + p.id
        when (p.kind) {
            BoardKind.RESISTOR -> if (p.second > 0.0) rows.add(StressRow(name, st.watts / p.second, sf(Math.round(st.watts * 1000.0) / 1000.0) + " W / " + sf(p.second) + " W"))
            BoardKind.LED -> if (p.second > 0.0) rows.add(StressRow(name, Math.abs(st.amps) * 1000.0 / p.second, sf(Math.round(Math.abs(st.amps) * 10000.0) / 10.0) + " mA / " + sf(p.second) + " mA"))
            BoardKind.LAMP, BoardKind.MOTOR, BoardKind.BUZZER, BoardKind.SPEAKER -> if (p.first > 0.0) rows.add(StressRow(name, Math.abs(st.volts) / p.first, sf(Math.round(Math.abs(st.volts) * 100.0) / 100.0) + " V / " + sf(p.first) + " V"))
            BoardKind.FUSE -> if (p.first > 0.0 && !st.lit) rows.add(StressRow(name, Math.abs(st.amps) / p.first, sf(Math.round(Math.abs(st.amps) * 1000.0) / 1000.0) + " A / " + sf(p.first) + " A"))
            BoardKind.DIODE, BoardKind.ZENER -> rows.add(StressRow(name, Math.abs(st.amps) / 1.0, sf(Math.round(Math.abs(st.amps) * 10000.0) / 10.0) + " mA / 1000 mA"))
            BoardKind.NPN, BoardKind.PNP, BoardKind.NMOS -> rows.add(StressRow(name, Math.abs(st.amps) / 0.1, sf(Math.round(Math.abs(st.amps) * 10000.0) / 10.0) + " mA / 100 mA"))
            BoardKind.CONTROLLER -> state.pinAmps[p.id]?.let { each ->
                val worst = each.maxOfOrNull { Math.abs(it) } ?: 0.0
                rows.add(StressRow(name + " pin", worst / 0.04, sf(Math.round(worst * 10000.0) / 10.0) + " mA / 40 mA"))
            }
            else -> Unit
        }
    }
    rows.sortByDescending { it.load }
    return rows
}

@Composable
private fun BoardStressCard(rows: List<StressRow>, num: String = "") {
    if (rows.isEmpty()) return
    ProFold(t("Load on every part", "প্রতিটা পার্টের উপর চাপ"), t("how much of its limit each part carries, the biggest first", "প্রতিটা পার্ট তার সীমার কতটুকু বইছে, বেশিটা আগে"), startOpen = true, num = num) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { r ->
                val color = if (r.load > 1.0) androidx.compose.ui.graphics.Color(0xFFE5484D) else if (r.load > 0.7) GColors.Amber else androidx.compose.ui.graphics.Color(0xFF2FB36B)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        BasicText(r.name, modifier = Modifier.weight(1f), maxLines = 1, style = label(12, GColors.TextPrimary, FontWeight.SemiBold))
                        BasicText(sf(Math.round(r.load * 1000.0) / 10.0) + " %", style = label(12, color, FontWeight.Bold))
                    }
                    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(6.dp)) {
                        drawRoundRect(GColors.SurfaceHigh, size = size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f))
                        drawRoundRect(color, size = androidx.compose.ui.geometry.Size(size.width * r.load.toFloat().coerceIn(0.02f, 1f), size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f))
                    }
                    BasicText(r.detail, maxLines = 1, style = label(10, GColors.TextSecondary))
                }
            }
            BasicText(t("Limits: the rating typed for the part; diode 1 A, small transistor 100 mA and controller pin 40 mA are common data-sheet values.", "সীমা: পার্টে লেখা রেটিং; ডায়োড ১ A, ছোট ট্রানজিস্টর ১০০ mA ও কন্ট্রোলার পিন ৪০ mA সাধারণ ডেটা-শিট মান।"), style = label(10, GColors.TextSecondary))
        }
    }
}

/**
 * The Electronics page: what the Ohm page gives for the part that is picked on the board (a resistor: colour bands,
 * the market value and the watt rating) and for the power of the whole board (the supplies: batteries and AC sources).
 */
@Composable
internal fun BoardProCards(parts: List<BoardPart>, wires: List<com.lantechbd.onemate.engine.BoardWire>, state: BoardState, selectedId: Int?, edit: LabEdit) {
    val safe = remember { SafeState() }
    val resistor = remember { ResistorState() }
    val picked = parts.firstOrNull { it.id == selectedId }
    // v0.1.418 (sample X2): in the light look the sections go on from 2 (the board is 1), each open at the start
    val light = WhiteLook.on
    var nextNum = 2
    fun num(): String = if (light) sectionDigits(nextNum++) else ""
    if (picked != null && picked.kind == BoardKind.RESISTOR) {
        val w = state.parts[picked.id]?.watts ?: 0.0
        ProFold(t("This resistor", "এই রেজিস্টর"), t("colour bands, market value, watt rating", "রঙের ব্যান্ড, বাজারের মান, ওয়াট রেটিং"), startOpen = true, num = num()) {
            ResistorPanel(resistor, picked.first, w)
        }
    }
    val stress = stressRows(parts, state)
    BoardStressCard(stress, if (stress.isEmpty()) "" else num())
    // v0.1.353: the circuit diagram of what is drawn on the board
    ProFold(t("Circuit diagram of the board", "বোর্ডের সার্কিট ডায়াগ্রাম"), t("the parts and wires you drew, numbered, with their values", "আপনার আঁকা পার্ট ও তার, নম্বর ও মানসহ"), startOpen = light, num = num()) {
        com.lantechbd.onemate.ui.BoardDiagramCard(parts, wires, state)
    }
    // v0.1.344: the Circuit Lab of the Ohm page: the standard supply chain with every block typed in
    var imported by remember { mutableStateOf<LabImport?>(null) }
    var importNote by remember { mutableStateOf("") }
    ProFold(t("Circuit Lab", "সার্কিট ল্যাব"), t("mains, fuse, transformer, bridge, capacitor and the load: tap a block and type its value, or import the values of the board", "উৎস, ফিউজ, ট্রান্সফর্মার, ব্রিজ, ক্যাপাসিটর ও লোড: ব্লকে চাপ দিয়ে মান লিখুন, বা বোর্ডের মান ইমপোর্ট করুন"), startOpen = light, num = num()) {
        RefButton(t("Import the values of the board", "বোর্ডের মান ইমপোর্ট করুন"), {
            val got = labFromBoard(parts)
            imported = LabImport(got)
            importNote = if (got.isEmpty()) t("Nothing to import: the board has none of the parts of the Lab.", "ইমপোর্ট করার কিছু নেই: বোর্ডে ল্যাবের কোনো পার্ট নেই।")
            else t("Imported: ", "ইমপোর্ট হয়েছে: ") + got.entries.joinToString(", ") { labName(it.key) + " " + sf(Math.round(it.value * 1000.0) / 1000.0) }
        }, filled = light)
        if (importNote.isNotEmpty()) BasicText(importNote, modifier = Modifier.padding(horizontal = 6.dp), style = label(11, GColors.TextSecondary))
        LabPanel(LabOwn("", Double.NaN), edit, imported) { }
    }
    val sources = parts.filter { it.kind == BoardKind.BATTERY || it.kind == BoardKind.AC }
    val watts = sources.sumOf { state.parts[it.id]?.watts ?: 0.0 }
    val volts = sources.firstOrNull()?.first ?: 0.0
    if (sources.isNotEmpty() && watts > 0.0 && volts > 0.0) {
        val amps = watts / volts
        BatteryLifeCard(volts, watts, edit, num())
        val boardFrom = t("Board power ", "বোর্ডের পাওয়ার ") + sf(Math.round(watts * 1000.0) / 1000.0) + " W"
        val afterNum = ProSections(volts, amps, watts, volts / amps, safe, edit, boardFrom, numFrom = if (light) nextNum else 0)
        if (light) ProResultFold(volts, amps, watts, volts / amps, boardFrom, sectionDigits(afterNum))
        ProCopyShare(
            t("OneMate board: supply ", "OneMate বোর্ড: সাপ্লাই ") + sf(volts) + " V, " + sf(Math.round(amps * 1000.0 * 100.0) / 100.0) + " mA, " + sf(Math.round(watts * 1000.0) / 1000.0) + " W (" +
                parts.groupBy { it.kind }.filter { it.key != BoardKind.GROUND && it.key != BoardKind.NETTAG }.entries.joinToString(", ") { it.value.size.toString() + " × " + it.key.name } + ")",
        )
        // v0.1.346.1: the "Reference only" note stands once, at the very end of the page
        ReferenceNoteCard()
    }
    LabEditPad(edit)
}

/** v0.1.411: a section number in the Bangla digits the section marks use (shown in the page language by [sectionNumberShown]). */
internal fun sectionDigits(n: Int): String = n.toString().map { c -> ('\u09E6' + (c - '0')) }.joinToString("")
