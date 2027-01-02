package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.launch
import com.lantechbd.onemate.engine.ChipGrid
import com.lantechbd.onemate.engine.CalcException
import com.lantechbd.onemate.engine.EqResult
import java.math.BigDecimal

/**
 * One kind of a tool whose input is a few typed numbers: a title for its chip, the names of its boxes, a line that
 * writes the problem out, a short hint, the start values of the boxes and the function that gives the answer.
 */
internal class ToolKind(
    val title: String,
    val labels: List<String>,
    val solve: (List<BigDecimal>) -> EqResult,
    val line: (List<String>) -> String = { "" },
    val hint: String? = null,
    val defaults: List<String> = emptyList(),
    val columns: Int = Math.min(labels.size, 4),
    /** Name of the result drawing for this kind (see ResultScenes.diagram), or null when it has none. */
    val diagram: String? = null,
    /** Start of the name of the answer shown large in the result card; null means the first answer. */
    val mainRow: String? = null,
    /** False when the boxes never take a negative number: the keypad then has no plus/minus key. */
    val signed: Boolean = true,
    /** Name of an extra part drawn inside the result card ("resistor" on the Ohm page), or null. */
    val panel: String? = null,
    /** Units a box can be typed in: for each box a list of (name, factor to the base unit); empty when the box has none. */
    val units: List<List<Pair<String, String>>> = emptyList(),
    /** The unit each box starts with (index in its list of [units]). */
    val unitStart: List<Int> = emptyList(),
    /** v0.1.448: boxes whose number is only a code, picked from a list (box index to its list). */
    val picks: Map<Int, List<Pick>> = emptyMap(),
    /** v0.1.448: a pick list that depends on the other boxes (box index and all box texts), or null. */
    val pickFn: ((Int, List<String>) -> List<Pick>?)? = null,
) {
    /** The same kind with another answer shown large (v0.1.259: the Ohm page can show voltage or current as its answer). */
    fun withMain(main: String?): ToolKind = ToolKind(title, labels, solve, line, hint, defaults, columns, diagram, main, signed, panel, units, unitStart, picks, pickFn)
}

/** v0.1.259: the three quantities of the Ohm page: 0 voltage, 1 current, 2 resistance. */
private fun ohmName(q: Int): String = when (q) { 0 -> t("Voltage", "ভোল্টেজ"); 1 -> t("Current", "কারেন্ট"); else -> t("Resistance", "রোধ") }

private fun ohmUnits(q: Int): List<Pair<String, String>> = when (q) {
    0 -> listOf("µV" to "0.000001", "mV" to "0.001", "V" to "1", "kV" to "1000", "MV" to "1000000")
    1 -> listOf("nA" to "0.000000001", "µA" to "0.000001", "mA" to "0.001", "A" to "1", "kA" to "1000")
    else -> listOf("mΩ" to "0.001", "Ω" to "1", "kΩ" to "1000", "MΩ" to "1000000")
}

/** The unit a box starts with when it takes a quantity (V, A or Ω). */
private fun ohmUnitStart(q: Int): Int = when (q) { 0 -> 2; 1 -> 3; else -> 1 }

/** Turns the two typed boxes (in base units) into voltage and current: a typed resistance gives the missing one. */
private fun ohmCanonical(slots: List<Int>, typed: List<BigDecimal?>): List<BigDecimal?> {
    fun of(q: Int): BigDecimal? = if (slots[0] == q) typed.getOrNull(0) else if (slots[1] == q) typed.getOrNull(1) else null
    val volt = of(0); val amp = of(1); val res = of(2)
    return when {
        volt != null && amp != null -> listOf(volt, amp)
        res != null && amp != null -> listOf(amp.multiply(res), amp)
        res != null && volt != null && res.signum() != 0 -> listOf(volt, volt.divide(res, java.math.MathContext(15)))
        else -> listOf(null, null)
    }
}

/** What was typed in the boxes of each tool, kept while the app runs so a tool opens as it was left. */
internal object ToolMemory {
    val saved = HashMap<String, List<List<String>>>()
    private const val FILE = "onemate_toolmemory"

    /** Gives the values kept for a tool: from this run, or else from the phone's storage. */
    fun read(context: android.content.Context, key: String): List<List<String>>? {
        saved[key]?.let { return it }
        val text = try { context.getSharedPreferences(FILE, android.content.Context.MODE_PRIVATE).getString(key, null) } catch (e: Exception) { null } ?: return null
        val parsed = text.split("\u0002").map { it.split("\u0001") }
        saved[key] = parsed
        return parsed
    }

    /** Keeps the values in memory and on the phone. */
    fun write(context: android.content.Context, key: String, values: List<List<String>>) {
        saved[key] = values
        try {
            context.getSharedPreferences(FILE, android.content.Context.MODE_PRIVATE).edit()
                .putString(key, values.joinToString("\u0002") { it.joinToString("\u0001") }).apply()
        } catch (e: Exception) { /* storage problem: the in-memory copy still works */ }
    }
}

/** A problem sentence as the person should read it. */
private fun toolProblemText(raw: String): String = when (raw) {
    "Math error" -> t("Math error", "গণনার ভুল")
    "Cannot divide by zero" -> t("Cannot divide by zero", "শূন্য দিয়ে ভাগ করা যায় না")
    else -> raw
}

/**
 * v0.1.267: the numbers a standard page started with, so the page showed what it holds instead of empty boxes. Since v0.1.454 they are
 * only the faint sample of a page that has no better one in [ToolDemo].
 * Blank boxes get 1 (or 2, or 10) when the page then gives a real answer; a box the page itself fills (0 or a typed default)
 * is kept. Pages without a live panel, and the Ohm page, keep their own defaults.
 */
internal fun sampleOf(k: ToolKind): List<String> {
    if (k.panel == null || k.panel == "resistor" || k.labels.isEmpty()) return k.defaults
    // Pages that need real codes or choices (a plain 1 gives no answer there)
    val fixed = when (k.panel) {
        "gen:bands" -> listOf("4", "1", "0", "2", "10", "0")
        "gen:eseries" -> listOf("4700", "24")
        "gen:combine" -> listOf("1", "100", "220", "330", "0")
        "gen:smd" -> listOf("472")
        "gen:capcode" -> listOf("104")
        "gen:indcode" -> listOf("472")
        "gen:awg" -> listOf("1")
        "gen:colorcode" -> listOf("4700")
        "gen:pinout" -> listOf("3")
        "gen:kwflow" -> listOf("5", "230", "0.8", "90")
        "gen:cable" -> listOf("20", "30", "230", "3")
        "gen:vdrop" -> listOf("20", "30", "4", "230")
        "gen:mcb" -> listOf("3000", "230", "0.9")
        "gen:house" -> listOf("400", "300", "500", "1500", "70", "230")
        "gen:bill" -> listOf("100", "8", "30", "10")
        "gen:backup" -> listOf("12", "150", "2", "300", "85", "80")
        "gen:solar" -> listOf("10", "5", "25", "550", "48", "1")
        "gen:motor" -> listOf("5", "400", "0.85", "88")
        "gen:xfmr" -> listOf("230", "1000", "100", "5")
        "gen:pfcap" -> listOf("50", "0.7", "0.95", "400", "50")
        "gen:gensize" -> listOf("3000", "2000", "0.8", "20")
        "gen:awgmm" -> listOf("10")
        "gen:ptri" -> listOf("230", "10", "0.8")
        "gen:ptri3" -> listOf("400", "10", "0.8")
        else -> null
    }
    if (fixed != null && fixed.size >= k.labels.size) return fixed
    val base = List(k.labels.size) { k.defaults.getOrElse(it) { "" } }
    if (base.none { it.isBlank() }) return k.defaults
    for (fill in listOf("1", "2", "10", "100")) {
        val cand = base.map { if (it.isBlank()) fill else it }
        val ok = try { k.solve(cand.map { BigDecimal(it) }).rows.isNotEmpty() } catch (e: Exception) { false }
        if (ok) return cand
    }
    return k.defaults
}

/**
 * A tool with chips for its kinds, number boxes, a small keypad and the answer in the free room above the boxes.
 * Tapping a real answer sends it to the calculator through [onUse]; [onBack] closes the tool.
 */
@Composable
internal fun GenericToolScreen(title: String, kinds: List<ToolKind>, onBack: () -> Unit, onUse: (String) -> Unit, help: String? = null, initialKind: Int = 0, medical: Boolean = false, demoKey: String = "") {
    val ambText = GColors.AmberText
    var kind by remember { mutableStateOf(initialKind.coerceIn(0, (kinds.size - 1).coerceAtLeast(0))) }
    // v0.1.455: a shortcut can be made of one calculator of the page
    if (demoKey in BOX_PICK) PagePart(kind.toString())
    // The full list of options opens from the "More" key and from the search box in the header
    val pickerState = remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(0) }
    // v0.1.245: pages with a live panel keep the keypad hidden until a box is tapped
    var keyOpen by remember { mutableStateOf(false) }
    // Sixteen boxes are kept for every kind, so switching kind does not lose what was typed
    // v0.1.454: what each page starts with; an empty box shows a faint sample (see ToolDemo) until it gets a number of its own
    val samples = remember { kinds.map { kd -> List(kd.labels.size) { kd.defaults.getOrElse(it) { "" } } } }
    val values = remember {
        List(kinds.size) { i ->
            mutableStateListOf<String>().apply {
                repeat(16) { add("") }
                samples[i].forEachIndexed { j, d -> set(j, d) }
            }
        }
    }
    val memoryKey = title + "|" + kinds.joinToString("|") { it.title }
    val context = LocalContext.current
    // Put back what was typed the last time this tool was open
    remember {
        ToolMemory.read(context, memoryKey)?.let { old ->
            old.forEachIndexed { i, list ->
                // Before v0.1.454 the sample numbers stood in the boxes as typed ones and were saved like them: those are not put back
                val sample = kinds.getOrNull(i)?.let { sampleOf(it) } ?: return@forEachIndexed
                val onlySample = sample != kinds[i].defaults && kinds[i].labels.indices.all { list.getOrNull(it) == sample.getOrElse(it) { "" } }
                if (!onlySample) list.forEachIndexed { j, v -> if (j < values[i].size) values[i][j] = v }
            }
        }
        true
    }
    // The unit chosen in each box of each kind (v0.1.223); kept with the typed values so a number keeps its meaning
    val unitSel = remember {
        List(kinds.size) { i -> mutableStateListOf<Int>().apply { repeat(16) { j -> add(kinds[i].unitStart.getOrElse(j) { autoUnit(kinds[i], j)?.start ?: 0 }) } } }
    }
    val hasUnits = kinds.any { kd -> kd.units.isNotEmpty() || kd.labels.indices.any { autoUnit(kd, it) != null } }
    // v0.1.455: the last line of the three-dot menu puts the typed numbers and the chosen units back
    PageReset(remember {
        fun startOf(i: Int) = List(16) { j -> samples[i].getOrElse(j) { "" } }
        fun unitsOf(i: Int) = List(16) { j -> kinds[i].unitStart.getOrElse(j) { autoUnit(kinds[i], j)?.start ?: 0 } }
        ResetItem(
            title, title, Place("", title, title, icon = Ki.calc), "The numbers typed on this page and the chosen units", "এই পেজে লেখা সংখ্যা ও বাছাই করা একক", "Your history and saved results", "আপনার হিস্ট্রি ও সংরক্ষিত ফল",
            changed = { kinds.indices.any { i -> values[i].toList() != startOf(i) || unitSel[i].toList() != unitsOf(i) } },
            run = {
                val typed = values.map { it.toList() }
                val units = unitSel.map { it.toList() }
                fun put(v: (Int) -> List<String>, u: (Int) -> List<Int>) = kinds.indices.forEach { i -> v(i).forEachIndexed { j, x -> values[i][j] = x }; u(i).forEachIndexed { j, x -> unitSel[i][j] = x } }
                put({ startOf(it) }, { unitsOf(it) });
                { put({ typed[it] }, { units[it] }) }
            },
        )
    })
    remember {
        if (hasUnits) ToolMemory.read(context, memoryKey + "#units")?.let { old -> old.forEachIndexed { i, list -> if (i < unitSel.size) list.forEachIndexed { j, v -> if (j < unitSel[i].size) unitSel[i][j] = v.toIntOrNull() ?: 0 } } }
        true
    }
    // v0.1.259: on the Ohm page each of the two boxes can hold voltage (0), current (1) or resistance (2); the third one is the answer
    val ohmKind = kinds.indexOfFirst { it.panel == "resistor" }
    val slotQ = remember {
        val list = mutableStateListOf(0, 1)
        if (ohmKind >= 0) {
            val saved = ToolMemory.read(context, memoryKey + "#slots")?.firstOrNull()
            if (saved != null && saved.size >= 2) { list[0] = (saved[0].toIntOrNull() ?: 0).coerceIn(0, 2); list[1] = (saved[1].toIntOrNull() ?: 1).coerceIn(0, 2) }
            // An old save has no slots and the shorter unit lists: the saved unit numbers move one place on
            else if (hasUnits) ToolMemory.read(context, memoryKey + "#units")?.let {
                val units = unitSel[ohmKind]
                for (j in 0..1) units[j] = units[j] + 1
            }
            if (list[0] == list[1]) { list[0] = 0; list[1] = 1 }
        }
        list
    }
    DisposableEffect(memoryKey) {
        onDispose {
            if (ohmKind >= 0) ToolMemory.write(context, memoryKey + "#slots", listOf(slotQ.map { it.toString() }))
            ToolMemory.write(context, memoryKey, values.map { it.toList() })
            if (hasUnits) ToolMemory.write(context, memoryKey + "#units", unitSel.map { list -> list.map { it.toString() } })
        }
    }
    val clipboard = LocalClipboardManager.current
    val k = kinds[kind]
    val current = values[kind]
    val count = k.labels.size
    val texts = current.take(count)
    val unitNow = unitSel[kind]
    // v0.1.448: a box whose number is only a code is picked from a list; the list may follow another box (unit pages)
    fun picksOf(i: Int): List<Pick>? = if (i >= count) null else k.pickFn?.invoke(i, texts) ?: k.picks[i]
    fun typeable(i: Int): Boolean = picksOf(i) == null
    // v0.1.454: while nothing is typed the boxes show a faint sample and the page its answer, so no page looks dead. The sample is only
    // shown: it is not saved, not written to the history and cannot be sent to the calculator
    val demo = remember(kind, UiSettings.shownBangla) { ToolDemo.of(demoKey, kind, k) }
    val untouched = demo.whole && (0 until count).all { current[it] == samples[kind].getOrElse(it) { "" } && !(isSplitBox(k, it, count) && current[splitSlot(it)].isNotEmpty()) }
    fun demoOf(i: Int): String? = when {
        demo.values.isEmpty() -> null
        // The second part of a height (6 in of 5 ft 6 in)
        i >= count -> if (current[i].isBlank() && current[splitSlot(i)].isBlank()) "0" else null
        !typeable(i) || (isSplitBox(k, i, count) && current[splitSlot(i)].isNotBlank()) -> null
        untouched || current[i].isBlank() -> demo.values[i]
        else -> null
    }
    val demoOn = (0 until count).any { demoOf(it) != null }
    val filled = texts.mapIndexed { i, s -> demoOf(i) ?: s }
    // The box a code shows as its name, for the history and the exported page
    val textsShown = texts.mapIndexed { i, s -> picksOf(i)?.let { p -> p.getOrNull(pickIndex(p, s))?.name } ?: s }
    // A box with a unit gives its number in the base unit (50 mA becomes 0.05)
    val ohmPick = k.panel == "resistor"
    fun unitsOf(i: Int): List<Pair<String, String>>? = if (ohmPick) ohmUnits(slotQ[i]) else k.units.getOrNull(i)?.takeIf { it.isNotEmpty() } ?: autoUnit(k, i)?.options
    val typed = filled.mapIndexed { i, text ->
        val n = parseToolNumber(text)
        val options = unitsOf(i)
        val main = if (n == null || options.isNullOrEmpty()) n else n.multiply(BigDecimal(options[unitNow[i].coerceIn(0, options.size - 1)].second))
        // v0.1.447: a split height adds its second part (5 ft + 6 in) in the same base unit
        if (!options.isNullOrEmpty() && isSplitBox(k, i, count)) {
            val j = splitSlot(i)
            val extra = parseToolNumber(current[j])?.multiply(BigDecimal(options[unitNow[j].coerceIn(0, options.size - 1)].second))
            if (main == null && extra == null) null else (main ?: BigDecimal.ZERO).add(extra ?: BigDecimal.ZERO)
        } else main
    }
    // v0.1.447: the units of a box, the second part of a split height included
    fun optsFor(id: Int): List<Pair<String, String>>? = if (id < count) unitsOf(id) else unitsOf(splitSlot(id))
    // On the Ohm page the rest of the page always works with voltage and current; a typed resistance is turned into the missing one
    val ohmUnknown = if (ohmPick) 3 - slotQ[0] - slotQ[1] else 2
    val ohmZeroR = ohmPick && ohmUnknown == 1 && typed.getOrNull(if (slotQ[0] == 2) 0 else 1)?.signum() == 0
    val numbers: List<BigDecimal?> = if (ohmPick) ohmCanonical(slotQ.toList(), typed) else typed
    val kShown = if (ohmPick && ohmUnknown != 2) k.withMain(if (ohmUnknown == 0) "V" else "I") else k
    // v0.1.445: a box with an automatic unit is saved with the unit chosen ("weight lb"), so history and export stay true
    val labelsNow = if (ohmPick) slotQ.map { ohmName(it) } else k.labels.mapIndexed { i, l ->
        autoUnit(k, i)?.let { a -> a.label + " " + a.options[unitNow[i].coerceIn(0, a.options.size - 1)].first } ?: l
    }
    val result = remember(kind, filled.joinToString("|"), unitNow.take(count).joinToString(","), slotQ.joinToString(",")) {
        if (ohmZeroR) EqResult(emptyList(), "Resistance cannot be zero")
        else if (numbers.all { it != null }) {
            try {
                val base = k.solve(numbers.map { it!! })
                if (ohmPick && ohmUnknown != 2 && base.rows.isNotEmpty()) {
                    val unknownRow = if (ohmUnknown == 0) com.lantechbd.onemate.engine.ToolFmt.row("V (V)", numbers[0]!!.toDouble())
                        else com.lantechbd.onemate.engine.ToolFmt.row("I (A)", numbers[1]!!.toDouble())
                    EqResult(listOf(unknownRow) + base.rows, base.note)
                } else base
            } catch (e: ArithmeticException) {
                EqResult(emptyList(), "Math error")
            } catch (e: CalcException) {
                EqResult(emptyList(), e.message ?: "Math error")
            }
        } else null
    }

    // v0.1.248: typing into a block of the Circuit Lab (the same keypad writes into it while a block is chosen)
    // v0.1.254: the Default button raises this number; every state holder below starts again when it changes
    val resetTick = remember { mutableStateOf(0) }
    // v0.1.257: the Default icon of the Circuit Lab step restarts only the lab
    val labTick = remember { mutableStateOf(0) }
    val labEdit = remember(resetTick.value, labTick.value) { LabEdit() }
    // v0.1.250: choices of the safe-choice and cost sections of the Ohm page
    val safe = remember(resetTick.value) { SafeState() }
    fun edit(change: (String) -> String) {
        if (labEdit.key != null) labEdit.text = change(labEdit.text) else if (typeable(active)) current[active] = change(current[active])
    }
    // The resistor part of the Ohm page: its choices, and the resistance and power it draws from
    val resistor = remember(resetTick.value) { ResistorState() }
    val passive = remember(resetTick.value) { PassiveState() }
    val xf = remember(resetTick.value) { XfState() }
    val comp = remember(resetTick.value) { CompState() }
    // v0.1.254: puts the boxes, the units and every choice of this page back to what the page starts with
    fun resetPage() {
        for (j in 0 until current.size) current[j] = samples[kind].getOrElse(j) { "" }
        for (j in 0 until unitNow.size) unitNow[j] = k.unitStart.getOrElse(j) { autoUnit(k, j)?.start ?: 0 }
        slotQ[0] = 0; slotQ[1] = 1
        active = 0
        keyOpen = false
        resetTick.value = resetTick.value + 1
    }
    // v0.1.259: a name chosen for a box of the Ohm page; the same name in the other box swaps the two boxes, a new name clears the box
    fun pickSlot(i: Int, q: Int) {
        if (slotQ[i] == q) return
        val other = 1 - i
        if (slotQ[other] == q) {
            val text = current[i]; current[i] = current[other]; current[other] = text
            val unit = unitNow[i]; unitNow[i] = unitNow[other]; unitNow[other] = unit
            slotQ[other] = slotQ[i]
        } else {
            current[i] = ""
            unitNow[i] = ohmUnitStart(q)
        }
        slotQ[i] = q
    }
    // v0.1.446 (sample STANDARD-PAGE): in the light look every tool page works like the Ohm page (boxes on top, keypad on a tap,
    // numbered steps below); a kind with no panel of its own uses the plain answer panel
    val panelTool = k.panel != null || WhiteLook.on
    // v0.1.247: the Back key closes the keypad of a panel page first
    androidx.activity.compose.BackHandler(enabled = panelTool && (keyOpen || labEdit.key != null)) { keyOpen = false; labEdit.key = null; labEdit.text = "" }
    // v0.1.354.2: a tap on an empty place of the app closes the keypad of this page while it is open
    androidx.compose.runtime.DisposableEffect(keyOpen || labEdit.key != null) {
        val closer: () -> Unit = { keyOpen = false; labEdit.key = null; labEdit.text = "" }
        if (keyOpen || labEdit.key != null) KeypadGuard.add(closer)
        onDispose { KeypadGuard.remove(closer) }
    }
    val resOhms = if (k.panel == "resistor" && result != null && result.rows.isNotEmpty() && numbers.size >= 2) {
        val volt = numbers[0]?.toDouble() ?: Double.NaN
        val amp = numbers[1]?.toDouble() ?: Double.NaN
        Math.abs(volt / amp)
    } else Double.NaN
    val resWatts = if (!resOhms.isNaN()) Math.abs((numbers[0]?.toDouble() ?: 0.0) * (numbers[1]?.toDouble() ?: 0.0)) else 0.0
    val hasResistor = !resOhms.isNaN() && !resOhms.isInfinite() && resOhms > 0.0

    val picture = if (!demoOn && result != null && result.rows.isNotEmpty()) {
        ResultData(
            title, k.title,
            labelsNow.take(count).zip(textsShown).filter { it.second.isNotBlank() },
            result.rows.map { it.label to it.text },
            k.diagram, numbers.map { it?.toDouble() ?: Double.NaN },
            // Complex tools draw their numbers on the Argand plane
            if (title == t("Complex numbers", "জটিল সংখ্যা")) {
                val v = numbers.map { it?.toDouble() ?: Double.NaN }
                val z1 = v.getOrElse(0) { Double.NaN } to v.getOrElse(1) { Double.NaN }
                val z2 = v.getOrElse(2) { Double.NaN } to v.getOrElse(3) { Double.NaN }
                val twoNumbers = count == 4
                val sum = if (twoNumbers) when (k.title.first() to k.title.getOrNull(2)) {
                    'z' to '+' -> z1.first + z2.first to z1.second + z2.second
                    'z' to '−' -> z1.first - z2.first to z1.second - z2.second
                    'z' to '×' -> z1.first * z2.first - z1.second * z2.second to z1.first * z2.second + z1.second * z2.first
                    'z' to '÷' -> { val d = z2.first * z2.first + z2.second * z2.second; (z1.first * z2.first + z1.second * z2.second) / d to (z1.second * z2.first - z1.first * z2.second) / d }
                    else -> null
                } else null
                if (k.title.startsWith("r∠")) {
                    val r = v.getOrElse(0) { Double.NaN }; val th = v.getOrElse(1) { Double.NaN }
                    listOf<Pair<String, (Boolean) -> List<com.lantechbd.onemate.engine.Shape>?>>(
                        t("Plane", "তল") to { dark -> com.lantechbd.onemate.engine.MoreScenes.argand(listOf("z" to (r * Math.cos(Math.toRadians(th)) to r * Math.sin(Math.toRadians(th)))), dark) },
                    )
                } else listOf<Pair<String, (Boolean) -> List<com.lantechbd.onemate.engine.Shape>?>>(
                    t("Plane", "তল") to { dark ->
                        val list = ArrayList<Pair<String, Pair<Double, Double>>>()
                        list.add("z₁" to z1)
                        if (twoNumbers) list.add("z₂" to z2)
                        if (sum != null) list.add("z" to sum)
                        com.lantechbd.onemate.engine.MoreScenes.argand(list, dark)
                    },
                )
            } else emptyList(),
        )
    } else null
    // The picture bar and panel come from the tool area (PictureHost); this page only reports its result
    // v0.1.267: a sample is shown but not kept in the history
    ReportResult(picture, record = !demoOn, onPaste = { clip ->
        val number = Regex("-?[0-9]+([.,][0-9]+)?").find(clip)?.value?.replace(',', '.')
        if (number != null) current[active] = number
    })
    val probe = remember { PageProbe() }
    var exportOpen by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    val workScope = androidx.compose.runtime.rememberCoroutineScope()
    val bodyScroll = rememberScrollState()
    // v0.1.258: the OneMate row and the tool header row stay; the chips and everything under them move up as one page
    val collapse = remember { PageCollapse() }
    // v0.1.260: the numbered sections of the page, for choosing them in the export
    val sectionSink = remember { SectionSink() }
    // v0.1.279.8: tells the theme that a tool page is open (white page and design F in the plain Light look)
    androidx.compose.runtime.DisposableEffect(Unit) { ToolLook.count += 1; onDispose { ToolLook.count -= 1 } }
    androidx.compose.runtime.CompositionLocalProvider(LocalSectionSink provides sectionSink) {
    Box(
        Modifier.fillMaxSize().background(GColors.ToolPageBg)
            .placedInWindow { pos, _, _ -> collapse.rootTop = pos.y }
            .pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ },
    ) {
    Column(
        modifier = Modifier.fillMaxSize()
            .placedInWindow { pos, w, h -> probe.page = androidx.compose.ui.geometry.Rect(androidx.compose.ui.geometry.Offset(pos.x, Math.max(0f, pos.y - ToolChrome.topPx)), androidx.compose.ui.geometry.Size(w, h + Math.min(pos.y, ToolChrome.topPx.toFloat()))) }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // v0.1.433 (sample FINANCE-NEW): the light look uses the header of the mode pages: search, language and the three-dot
        // menu (page list, download, notes, video, mouse, help); the box beside the tool chip goes away
        val lightHead = WhiteLook.on
        ToolHeader(
            title, onBack, help, onSearch = if (kinds.size > 1) ({ pickerState.value = true }) else null,
            refIcon = lightHead || !ChipGrid.hasPicker(kinds.size),
            onExport = { exportOpen = true },
            plainBack = WhiteLook.on, onPages = if (lightHead) ({ PageChooser.show() }) else null, menu = lightHead,
        )
        // v0.1.284: every medical calculator page carries the "not a medical device" note
        if (medical) MedicalNoteLine()

        val inputBoxes: @Composable () -> Unit = {
        // Number boxes (v0.1.222): the name stands inside the box, above the typed number
        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            BasicText(t("INPUTS", "ইনপুট"), style = TextStyle(color = GColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, fontFamily = InterFamily))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (panelTool && keyOpen) {
                    BasicText(t("close keypad ✕", "কীবোর্ড বন্ধ ✕"), modifier = Modifier.clickable { keyOpen = false }.padding(vertical = 2.dp), style = TextStyle(color = ambText, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                } else {
                    BasicText(t("tap a box to edit", "বদলাতে বাক্সে চাপ দিন"), style = TextStyle(color = if (panelTool) GColors.TextSecondary else if (WhiteLook.on) WhiteLook.BlueDeep else ambText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                }
            }
        }
        val columns = Math.max(1, k.columns)
        val many = count > 6
        // v0.1.447 (sample BMI-3BOX): one box of the grid. [id] is the slot of the value (a split height uses a spare slot for
        // its second part); the unit chip sits beside the name so a long number is never covered
        val boxCell: @Composable (Int, String, Modifier) -> Unit = { id, name, mod ->
            val shape = RoundedCornerShape(12.dp)
            val on = id == active
            val pk = picksOf(id)
            val sex = pk != null
            Column(
                mod.then(if (sex) Modifier.heightIn(min = if (many) 48.dp else 56.dp) else Modifier.height(if (many) 48.dp else 56.dp))
                    .then(if (WhiteLook.on) Modifier.whiteSoft(shape).clip(shape).background(androidx.compose.ui.graphics.Color(0xFFFFFFFE)) else Modifier.clip(shape).background(GColors.SurfaceHigh))
                    .then(
                        if (on && !sex && (!panelTool || WhiteLook.on)) {
                            // v0.1.455: a soft fill in place of the ring
                            Modifier.chosen(true)
                        } else Modifier,
                    )
                    .then(if (sex) Modifier else Modifier.clickable { active = id; keyOpen = true; KeypadGuard.touched(); labEdit.key = null; labEdit.text = "" })
                    .padding(start = 10.dp, end = 6.dp, top = if (many) 4.dp else 6.dp, bottom = if (many) 4.dp else 6.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                val options = optsFor(id)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        if (ohmPick && id < count) NameMenu(ohmName(slotQ[id]), listOf(0, 1, 2).map { ohmName(it) }, slotQ[id], ambText) { pickSlot(id, it) }
                        else BasicText(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = GColors.TextSecondary, fontSize = 10.5.sp, fontFamily = InterFamily))
                    }
                    // The unit of the box: a tap opens a drop-down list of its units (v0.1.254); beside the name since v0.1.447
                    if (!options.isNullOrEmpty()) {
                        val at = unitNow[id].coerceIn(0, options.size - 1)
                        UnitMenuChip(options.map { it.first }, at, if (WhiteLook.on) WhiteLook.BlueDeep else ambText) { unitNow[id] = it }
                    }
                }
                if (pk != null) {
                    // v0.1.448 (from v0.1.447 sex): a code box is picked from its list, nothing to type; a box with no
                    // value of the list (empty, or a unit list that changed with its group) starts at the first one
                    val at = pickIndex(pk, current[id])
                    if (at < 0 && pk.isNotEmpty()) LaunchedEffect(kind, id, pk.size, current[id]) { current[id] = pk[0].value }
                    ChoiceMenu(pk.map { it.name }, at.coerceAtLeast(0)) { current[id] = pk[it].value }
                } else {
                    val ghost = demoOf(id)
                    val len = (ghost ?: current[id]).length
                    // v0.1.454: four or five boxes in a row are narrow, so a long number is written smaller there and is not cut
                    val size = when {
                        columns >= 5 -> when { len <= 4 -> 18; len == 5 -> 14; len == 6 -> 12; else -> 10 }
                        columns == 4 -> when { len <= 5 -> 18; len == 6 -> 16; len == 7 -> 14; len == 8 -> 12; else -> 10 }
                        len > 11 -> 12
                        len > 9 -> 14
                        len > 7 -> 16
                        else -> 18
                    }
                    val cursor = panelTool && on && keyOpen
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        // v0.1.454: the cursor stands before a faint sample, which goes away with the first digit
                        if (ghost != null && cursor) Box(Modifier.padding(end = 2.dp).width(2.dp).height((size + 4).dp).background(if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber))
                        BasicText(ghost ?: current[id], modifier = Modifier.faint(ghost != null), maxLines = 1, softWrap = false, style = TextStyle(color = GColors.TextPrimary, fontSize = size.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        // v0.1.248: panel pages show the box in typing by a small amber cursor
                        if (ghost == null && cursor) Box(Modifier.padding(start = 2.dp).width(2.dp).height((size + 4).dp).background(if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber))
                        if (ghost != null && id < count && columns <= 2) { Spacer(Modifier.weight(1f)); DemoTag() }
                    }
                }
            }
        }
        val gridIds = (0 until count).filter { !isSplitBox(k, it, count) }
        // v0.1.448: a pick box with long names takes a row of its own, so its name is never cut
        val fit = when { columns >= 4 -> 7; columns == 3 -> 10; columns == 2 -> 16; else -> 99 }
        val rows = ArrayList<List<Int>>()
        run {
            var row = ArrayList<Int>()
            for (i in gridIds) {
                val wide = picksOf(i)?.any { it.name.length > fit } == true
                if (wide) { if (row.isNotEmpty()) { rows.add(row); row = ArrayList() }; rows.add(listOf(i)) }
                else { row.add(i); if (row.size == columns) { rows.add(row); row = ArrayList() } }
            }
            if (row.isNotEmpty()) rows.add(row)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (rowIds in rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    for (i in rowIds) boxCell(i, if (ohmPick) "" else autoUnit(k, i)?.label ?: k.labels[i], Modifier.weight(1f))
                    // An unfinished last row keeps the box width of the full rows (a wide pick box fills its row)
                    if (!(rowIds.size == 1 && picksOf(rowIds[0])?.any { it.name.length > fit } == true)) repeat(columns - rowIds.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            // v0.1.447: a height box is two boxes side by side (5 ft + 6 in, 1 m + 65 cm), each with its own unit
            for (i in 0 until count) if (isSplitBox(k, i, count)) {
                val name = autoUnit(k, i)?.label ?: k.labels[i]
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (WhiteLook.on) androidx.compose.ui.graphics.Color(0xFFF6F8FB) else GColors.Surface).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BasicText(name, style = TextStyle(color = GColors.TextSecondary, fontSize = 11.sp, fontFamily = InterFamily))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        boxCell(i, "", Modifier.weight(1f))
                        BasicText("+", style = TextStyle(color = GColors.TextSecondary, fontSize = 18.sp, fontFamily = InterFamily))
                        boxCell(splitSlot(i), "", Modifier.weight(1f))
                    }
                    typed.getOrNull(i)?.let { total ->
                        val unitName = autoUnit(k, i)?.let { a -> a.options[a.start].first } ?: ""
                        BasicText(name + " = " + total.stripTrailingZeros().toPlainString().take(10) + " " + unitName, modifier = Modifier.faint(demoOf(i) != null), style = TextStyle(color = GColors.TextSecondary, fontSize = 11.5.sp, fontFamily = InterFamily))
                    }
                }
            }
        }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().collapseHost(collapse).placedInWindow { pos, _, _ -> collapse.contentTop = pos.y; probe.lead = pos.y },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
        ToolChips(kinds.map { it.title }, kind, pickerState, compact = true, omega = k.panel == "resistor", onExport = { exportOpen = true }, hideBox = WhiteLook.on) { kind = it; active = 0; keyOpen = false; labEdit.key = null; labEdit.text = "" }
        // v0.1.446: in the light look the boxes sit in card 1 "Your values", like the first card of the Electrical page
        if (panelTool) {
            if (WhiteLook.on) ProFold(t("Your values", "আপনার মান"), "", startOpen = true, num = "১") { inputBoxes() } else inputBoxes()
        }
        // v0.1.246.1: panel pages show no keypad until a box is tapped; a tap outside hides it again
        // v0.1.444.1: a scroll no longer hides it: the answer grows as a digit is typed, the page moves by itself and the
        // keypad closed after every digit. Only a tap outside (or Next on the last box) closes it now.
        // The answer takes all the free room between the chips and the number boxes
        Column(
            Modifier.weight(1f).fillMaxWidth()
                .placedInWindow { pos, w, h ->
                    probe.body = androidx.compose.ui.geometry.Rect(androidx.compose.ui.geometry.Offset(pos.x, pos.y), androidx.compose.ui.geometry.Size(w, h))
                    collapse.bodyPlaced(bodyScroll, pos.y, h)
                }
                .nestedScroll(collapse.nested).verticalScroll(bodyScroll)
                // v0.1.445: a tap outside the boxes hides the keypad on every tool page (before only on panel pages)
                .pointerInput(Unit) { detectTapGestures { keyOpen = false; labEdit.key = null; labEdit.text = "" } },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            androidx.compose.foundation.text.selection.SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // v0.1.242: quick supply, LED colour and current picks of the LED resistor tool
            if (k.panel == "ledr") LedQuickPicks(texts) { i, text -> current[i] = text }
            val line = k.line(filled)
            if (line.isNotEmpty()) {
                BasicText(line, modifier = Modifier.faint(demoOn), style = TextStyle(color = GColors.TextSecondary, fontSize = 17.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
            }
            if (demoOn) {
                if (untouched) DemoLine() else DemoLine(t("Type the faint ones too, then the answer is yours.", "আবছা ঘরগুলোও পূরণ করুন, তাহলেই উত্তরটি আপনার।"))
            }
            val hint = k.hint
            if (hint != null) {
                BasicText(hint, style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
            }
            if (result == null || (demoOn && result.rows.isEmpty())) {
                BasicText(if (panelTool) t("Tap a box and type the numbers", "বাক্সে চাপ দিয়ে সংখ্যা লিখুন") else t("Type all the numbers", "সব সংখ্যা লিখুন"), modifier = Modifier.padding(top = 6.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 15.sp, fontFamily = InterFamily))
            } else {
                // v0.1.222: the answers sit in one card, the main one large with a RESULT badge
                if (result.rows.isNotEmpty()) {
                    val mainOverride: Pair<String, String>? = if (hasResistor && ohmUnknown == 2) resistorMain(resOhms, resistor.unit) else null
                    val headerEnd: (@Composable () -> Unit)? = if (hasResistor && ohmUnknown == 2) ({ ResistorUnitSeg(resistor) }) else null
                    val cardExtra: (@Composable () -> Unit)? = if (hasResistor) ({ ResistorPanel(resistor, resOhms, resWatts) })
                        else if (k.panel == "ledr") ({ LedResistorPanel(numbers[0]?.toDouble() ?: Double.NaN, numbers[1]?.toDouble() ?: Double.NaN, numbers[2]?.toDouble() ?: Double.NaN, resistor) })
                        else if (k.panel == "cap" || k.panel == "ind") ({
                            RcRlPanel(
                                k.panel == "cap", numbers.getOrNull(0)?.toDouble() ?: Double.NaN, numbers.getOrNull(1)?.toDouble() ?: Double.NaN,
                                numbers.getOrNull(2)?.toDouble() ?: Double.NaN, numbers.getOrNull(3)?.toDouble() ?: Double.NaN, passive,
                            )
                        })
                        else if (k.panel != null && k.panel.startsWith("comp:")) ({
                            CompPanel(k.panel.removePrefix("comp:"), numbers.map { it?.toDouble() ?: Double.NaN }, comp) { i, text -> current[i] = text }
                        })
                        else if (isGenPanel(k.panel) && k.panel != "gen:plain") ({ GenSchematic(k.panel ?: "", k.labels.take(count), numbers.map { it?.toDouble() ?: Double.NaN }) })
                        else if (k.panel == "xf") ({
                            XfPanel(numbers.getOrNull(0)?.toDouble() ?: Double.NaN, numbers.getOrNull(1)?.toDouble() ?: Double.NaN, numbers.getOrNull(2)?.toDouble() ?: Double.NaN, xf)
                        })
                        else null
                    // v0.1.250: a warning above 50 V on the Ohm page
                    if (hasResistor && Math.abs(numbers[0]?.toDouble() ?: 0.0) > 50.0) OverVoltBanner()
                    if (panelTool) SectionHead("২", if (k.panel == "gen:plain" || k.panel == null) t("Answer", "উত্তর") else if (k.panel == "gen:ptri" || k.panel == "gen:ptri3") t("Power triangle", "পাওয়ার ত্রিভুজ") else if (k.panel == "gen:kwflow") t("From kW to amps", "kW থেকে অ্যাম্পিয়ার") else if (k.panel == "gen:cable") t("Cable and drop", "তার ও ড্রপ") else if (isChainPanel(k.panel)) t("Steps of the answer", "উত্তরের ধাপ") else t("Own circuit", "নিজের সার্কিট"))
                    // v0.1.247: on a panel page a tap on the answer no longer jumps to the calculator; a button below does it
                    Column(Modifier.fillMaxWidth().faint(demoOn)) { ToolResultCard(kShown, result, if (panelTool || demoOn) ({ _: String -> }) else onUse, mainOverride = mainOverride, headerEnd = headerEnd, extra = cardExtra) }
                }
                val note = result.note
                if (note != null) {
                    val problem = result.rows.isEmpty()
                    BasicText(
                        if (problem) toolProblemText(note) else note,
                        modifier = Modifier.padding(top = 4.dp).faint(demoOn),
                        style = TextStyle(color = ambText, fontSize = if (problem) 18.sp else 14.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
                    )
                }
                if (result.rows.isNotEmpty() && !demoOn) {
                    val whole = k.title + "\n" + result.rows.joinToString("\n") { (if (it.label.isEmpty()) "" else it.label + " = ") + it.text }
                    val useRow = result.rows.firstOrNull { kShown.mainRow != null && it.label.startsWith(kShown.mainRow) && it.numeric != null } ?: result.rows.firstOrNull { it.numeric != null }
                    val useNumber = useRow?.numeric
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (panelTool && useNumber != null) {
                            BasicText(t("Use in calculator", "ক্যালকুলেটরে বসান"), modifier = Modifier.clickable { onUse(if (useNumber.startsWith(TOOL_MINUS)) "($useNumber)" else useNumber) }.padding(vertical = 4.dp), style = TextStyle(color = if (panelTool) GColors.TextPrimary else ambText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        }
                        BasicText(t("Copy", "কপি"), modifier = Modifier.clickable { clipboard.setText(AnnotatedString(whole)) }.padding(vertical = 4.dp), style = TextStyle(color = if (panelTool) GColors.TextPrimary else ambText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        BasicText(t("Share", "শেয়ার"), modifier = Modifier.clickable {
                            val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, whole) }
                            context.startActivity(Intent.createChooser(send, null))
                        }.padding(vertical = 4.dp), style = TextStyle(color = if (panelTool) GColors.TextPrimary else ambText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                    }
                }
                if (!panelTool && !demoOn && result.rows.any { it.numeric != null }) {
                    BasicText(t("Tap an answer to use it in the calculator", "উত্তরে ট্যাপ করলে ক্যালকুলেটরে বসবে"), modifier = Modifier.padding(top = 6.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                }
                // v0.1.454: with sample numbers in the boxes the whole part below is as faint as they are
                if (panelTool) Column(Modifier.fillMaxWidth().faint(demoOn), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // v0.1.247: the standard sections of a component page after its own circuit
                    val panelName = k.panel ?: "gen:plain"
                    val nv = numbers.map { it?.toDouble() ?: Double.NaN }
                    // v0.1.262: a "gen:" page draws its circuit or part in step 2; it keeps only the steps that fit it, numbered in order
                    val gen = isGenPanel(panelName)
                    var stepAt = 3
                    if (!gen || genHasLab(panelName)) {
                        SectionHead(stepNo(stepAt++), "Circuit Lab", end = {
                            Box(
                                Modifier.size(width = 44.dp, height = 32.dp).clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh)
                                    .clickable { labTick.value = labTick.value + 1; labEdit.key = null; labEdit.text = "" },
                                contentAlignment = Alignment.Center,
                            ) { SvgIcon(listOf("M4 12a8 8 0 1 0 3-6.2", "M4 4v5h5"), 16.dp, ambText, 2.4f) }
                        })
                        androidx.compose.runtime.key(resetTick.value, labTick.value) {
                            LabPanel(labOwnFor(panelName, nv, if (hasResistor) resOhms else Double.NaN), labEdit) { box ->
                                labEdit.key = null; labEdit.text = ""; active = box; keyOpen = true; KeypadGuard.touched()
                            }
                        }
                    }
                    if (!gen) {
                        SectionHead(stepNo(stepAt++), t("Circuit diagram", "সার্কিট ডায়াগ্রাম"))
                        SchematicPanel(panelName, k.labels.take(count), nv)
                    }
                    if (!gen || genHasGraph(panelName)) {
                        SectionHead(stepNo(stepAt++), t("Graph", "গ্রাফ"))
                        if (gen) GenGraph(panelName, nv)
                        else GraphPanel(panelName, nv, if (panelName.startsWith("comp:")) compGauge(panelName.removePrefix("comp:"), nv, comp) else null)
                    }
                    // v0.1.248: the result picture is the last step, open, without a button or a Close key
                    // v0.1.446: in the light look the result picture is a closed card that opens with a tap
                    if (WhiteLook.on) ProFold(t("Result picture", "ফলাফলের ছবি"), t("the answer as a picture to save or share", "উত্তরটি ছবি হিসেবে রাখা বা শেয়ারের জন্য"), startOpen = false, num = stepNo(stepAt++)) {
                        val made = PictureBus.data
                        if (made != null) ResultPanel(made, onClose = {}, onPaste = PictureBus.paste, embedded = true)
                        else BasicText(t("The picture is made from your own numbers.", "নিজের সংখ্যা লিখলে ছবিটি তৈরি হবে।"), modifier = Modifier.padding(vertical = 6.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
                    } else {
                        SectionHead(stepNo(stepAt++), t("Result picture", "ফলাফলের ছবি"))
                        val made = PictureBus.data
                        if (made != null) ResultPanel(made, onClose = {}, onPaste = PictureBus.paste, embedded = true)
                        else BasicText(t("The picture is made from your own numbers.", "নিজের সংখ্যা লিখলে ছবিটি তৈরি হবে।"), modifier = Modifier.padding(vertical = 6.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
                    }
                    // v0.1.250: wire, fuse, split of the power, supply size and the running cost of the Ohm page
                    if (hasResistor) {
                        // v0.1.382: every step after the result picture is numbered in order, so a page that skips a step has no gap
                        SectionHead(stepNo(stepAt++), t("Safe choices", "নিরাপদ বাছাই"))
                        SafeChoicesPanel(numbers[0]?.toDouble() ?: 0.0, numbers[1]?.toDouble() ?: 0.0, resWatts, resOhms, safe, labEdit)
                        ReferenceNoteCard()
                        SectionHead(stepNo(stepAt++), t("Running cost", "চালানোর খরচ"))
                        CostPanel(resWatts, safe, labEdit)
                        SectionHead(stepNo(stepAt++), t("Protection devices", "প্রোটেকশন ডিভাইস"))
                        ProtectionPanel(resWatts, numbers[1]?.toDouble() ?: 0.0, safe)
                        ReferenceNoteCard()
                        SectionHead(stepNo(stepAt++), t("UPS / IPS and battery", "UPS / IPS ও ব্যাটারি"))
                        UpsPanel(resWatts, safe, labEdit)
                        ReferenceNoteCard()
                    }
                }
            }
            }
            }
        }
        }

        // The picture arrow sits above the value boxes
        // v0.1.248: panel pages show the result picture as step 6, so the pull handle is not needed there
        if (!panelTool) PicturePeek()
        if (!panelTool) inputBoxes()

        // v0.1.259: the extra close bar above the keypad is gone (it was pressed by mistake); "close keypad" in the INPUTS row and a tap outside still close it
        // v0.1.384: in the light look the keypad sits on its own sheet that reaches the screen sides (sample E95-B)
        // v0.1.445: plain tool pages open with the keypad shown; after a tap outside it comes back with a tap on a box
        LaunchedEffect(kind, panelTool) { if (!panelTool) keyOpen = true }
        // v0.1.448: the keypad never writes into a pick box; it starts on the first box that takes typing
        LaunchedEffect(kind, active) { if (active < count && !typeable(active)) (0 until count).firstOrNull { typeable(it) }?.let { active = it } }
        // v0.1.446.1: the whole keypad sheet (the gaps and the edge too) counts as part of the keypad, so a tap there does not close it
        // v0.1.457: an arrow at the top right puts the keypad away, and on the last box the large key says Done
        val lastBox = labEdit.key != null || (panelTool && (if (active >= count) splitSlot(active) == count - 1 else !isSplitBox(k, active, count) && (active + 1 until count).none { typeable(it) }))
        if (keyOpen || labEdit.key != null) Box(Modifier.fillMaxWidth().keypadTouch()) { NumPadLook.Sheet(bleed = 16.dp, inner = 16.dp, bottom = 0.dp, onClose = { keyOpen = false; labEdit.key = null; labEdit.text = "" }) { ToolKeypadCompact(
            last = lastBox,
            onDigit = { d -> edit { ToolEdit.digit(it, d) } },
            onDot = { edit { ToolEdit.dot(it) } },
            onBack = { edit { ToolEdit.back(it) } },
            onNext = {
                if (labEdit.key != null) { labEdit.key = null; labEdit.text = "" }
                // v0.1.447: from a split height Next goes to its second part, then on to the box after the height
                else if (active < count && isSplitBox(k, active, count)) active = splitSlot(active)
                else if (active >= count) { val owner = splitSlot(active); if (panelTool && owner == count - 1) keyOpen = false else active = (owner + 1) % count }
                else {
                    // v0.1.448: Next passes over the pick boxes (they take no typing)
                    var nx = active
                    var steps = 0
                    do { if (panelTool && nx == count - 1) { nx = -1; break }; nx = (nx + 1) % count; steps++ } while (!typeable(nx) && steps < count)
                    if (nx < 0 || !typeable(nx)) keyOpen = false else active = nx
                }
            },
            onClearAll = { if (labEdit.key != null) labEdit.text = "" else { for (i in 0 until count) { if (typeable(i)) current[i] = ""; if (isSplitBox(k, i, count)) current[splitSlot(i)] = "" }; active = (0 until count).firstOrNull { typeable(it) } ?: 0 } },
            onClearField = { edit { "" } },
            onSign = if (k.signed) ({ edit { ToolEdit.sign(it) } }) else null,
        ) } }
    }
    PageScrollBar(collapse)
    }
    }
    if (exportOpen) {
        PageExportSheet(
            canExpand = hasResistor,
            onDismiss = { exportOpen = false },
            sink = sectionSink,
        ) { kind0, expand, big, share ->
            exportOpen = false
            exporting = true
            workScope.launch {
                val savedFolds = safe.folded.toMap()
                runPageExport(
                    context, bodyScroll, probe, title, kind0, big, share,
                    prepare = {
                        collapse.reset()
                        keyOpen = false
                        if (expand) safe.folded.keys.toList().forEach { safe.folded[it] = false }
                    },
                    restore = {
                        if (expand) { safe.folded.clear(); safe.folded.putAll(savedFolds) }
                    },
                    sink = sectionSink,
                )
                exporting = false
            }
        }
    }
    if (exporting) PageExportBusy()
}

/** v0.1.445: the automatic unit menu of box [i], only when the kind gives that box no units of its own. */
private fun autoUnit(kind: ToolKind, i: Int): AutoUnits.Found? =
    if (kind.units.getOrNull(i)?.isNotEmpty() == true || kind.picks.containsKey(i)) null else kind.labels.getOrNull(i)?.let { AutoUnits.of(it) }

/** v0.1.448: the place of a box text in its pick list (1, 1.0 and 01 are the same value), or -1 when it is not there. */
private fun pickIndex(list: List<Pick>, text: String): Int {
    val n = text.trim().toBigDecimalOrNull() ?: return list.indexOfFirst { it.value == text.trim() }
    return list.indexOfFirst { p -> p.value.toBigDecimalOrNull()?.compareTo(n) == 0 }
}

/** v0.1.447: a height box with a length unit is typed in two parts; its second part lives in a spare slot at the end. */
private fun isSplitBox(kind: ToolKind, i: Int, count: Int): Boolean =
    i < count && count <= 8 && kind.labels[i].trim().lowercase().startsWith("height") &&
        autoUnit(kind, i)?.options?.any { it.first == "ft" } == true

/** The spare slot that holds the second part of split box [i] (and back again: the slot gives the box). */
private fun splitSlot(i: Int): Int = 15 - i
