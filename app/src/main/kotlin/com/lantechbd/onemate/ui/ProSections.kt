package com.lantechbd.onemate.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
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
    Popup(popupPositionProvider = BottomEdgePosition, properties = PopupProperties(focusable = false, clippingEnabled = false)) {
        Box(Modifier.fillMaxWidth().background(GColors.Background).padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 22.dp)) {
            ToolKeypadCompact(
                onDigit = { d -> edit.text = ToolEdit.digit(edit.text, d) },
                onDot = { edit.text = ToolEdit.dot(edit.text) },
                onBack = { edit.text = ToolEdit.back(edit.text) },
                onNext = { edit.key = null; edit.text = "" },
                onClearAll = { edit.text = "" },
                onClearField = { edit.text = "" },
            )
        }
    }
}

/** A card whose body opens with a tap on its head; [note] is the small grey line in the head. */
@Composable
internal fun ProFold(title: String, note: String, startOpen: Boolean = false, content: @Composable () -> Unit) {
    var open by remember { mutableStateOf(startOpen) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(GColors.Surface)) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(title, maxLines = 1, style = label(15, GColors.TextPrimary, FontWeight.Bold))
                if (note.isNotEmpty()) BasicText(note, maxLines = 2, style = label(11, GColors.TextSecondary))
            }
            BasicText(if (open) "▾" else "▸", style = label(16, GColors.Amber, FontWeight.Bold))
        }
        if (open) Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

/**
 * The four sections of the Ohm page for a load of [watts] on [volts] taking [amps] ([ohms] is the load as a resistance).
 * [cost] adds the running cost section; [from] says in a few words what the numbers belong to.
 */
@Composable
internal fun ProSections(volts: Double, amps: Double, watts: Double, ohms: Double, safe: SafeState, edit: LabEdit, from: String, cost: Boolean = true, safeChoices: Boolean = true) {
    // The typing of the number boxes of all these panels is taken here, so it works whichever card is open
    SafeTyping(safe, edit)
    if (safeChoices) ProFold(t("Safe choices", "নিরাপদ বাছাই"), from + " · " + t("wire, fuse, MCB, supply size", "তার, ফিউজ, MCB, সাপ্লাই সাইজ")) {
        SafeChoicesPanel(volts, amps, watts, ohms, safe, edit)
    }
    if (cost) ProFold(t("Running cost", "চালানোর খরচ"), from + " · " + t("units and bill", "ইউনিট ও বিল")) { CostPanel(watts, safe, edit) }
    ProFold(t("Protection devices", "প্রোটেকশন ডিভাইস"), from + " · " + t("MCB, RCD, RCBO, SPD", "MCB, RCD, RCBO, SPD")) { ProtectionPanel(watts, amps, safe) }
    ProFold(t("UPS / IPS and battery", "UPS / IPS ও ব্যাটারি"), from + " · " + t("size, battery, charger", "সাইজ, ব্যাটারি, চার্জার")) { UpsPanel(watts, safe, edit) }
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
private fun BatteryLifeCard(volts: Double, watts: Double, edit: LabEdit) {
    var cap by remember { mutableStateOf(2000.0) }
    LaunchedEffect(edit.text, edit.key) {
        val d = edit.text.toDoubleOrNull() ?: return@LaunchedEffect
        if (edit.key == "board_cap" && d > 0.0 && d <= 10_000_000.0) cap = d
    }
    val amps = if (volts > 0.0) watts / volts else 0.0
    val hours = if (amps > 0.0) cap / 1000.0 * 0.8 / amps else 0.0
    ProFold(t("Battery life", "ব্যাটারি কতক্ষণ চলবে"), t("how long a battery lasts on this board", "এই বোর্ডে ব্যাটারি কতক্ষণ চলবে")) {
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

/**
 * The Electronics page: what the Ohm page gives for the part that is picked on the board (a resistor: colour bands,
 * the market value and the watt rating) and for the power of the whole board (the supplies: batteries and AC sources).
 */
@Composable
internal fun BoardProCards(parts: List<BoardPart>, state: BoardState, selectedId: Int?) {
    val edit = remember { LabEdit() }
    val safe = remember { SafeState() }
    val resistor = remember { ResistorState() }
    val picked = parts.firstOrNull { it.id == selectedId }
    if (picked != null && picked.kind == BoardKind.RESISTOR) {
        val w = state.parts[picked.id]?.watts ?: 0.0
        ProFold(t("This resistor", "এই রেজিস্টর"), t("colour bands, market value, watt rating", "রঙের ব্যান্ড, বাজারের মান, ওয়াট রেটিং"), startOpen = true) {
            ResistorPanel(resistor, picked.first, w)
        }
    }
    val sources = parts.filter { it.kind == BoardKind.BATTERY || it.kind == BoardKind.AC }
    val watts = sources.sumOf { state.parts[it.id]?.watts ?: 0.0 }
    val volts = sources.firstOrNull()?.first ?: 0.0
    if (sources.isNotEmpty() && watts > 0.0 && volts > 0.0) {
        val amps = watts / volts
        BatteryLifeCard(volts, watts, edit)
        ProSections(volts, amps, watts, volts / amps, safe, edit, t("Board power ", "বোর্ডের পাওয়ার ") + sf(Math.round(watts * 1000.0) / 1000.0) + " W")
        ProCopyShare(
            t("OneMate board: supply ", "OneMate বোর্ড: সাপ্লাই ") + sf(volts) + " V, " + sf(Math.round(amps * 1000.0 * 100.0) / 100.0) + " mA, " + sf(Math.round(watts * 1000.0) / 1000.0) + " W (" +
                parts.groupBy { it.kind }.filter { it.key != BoardKind.GROUND && it.key != BoardKind.NETTAG }.entries.joinToString(", ") { it.value.size.toString() + " × " + it.key.name } + ")",
        )
    }
    LabEditPad(edit)
}
