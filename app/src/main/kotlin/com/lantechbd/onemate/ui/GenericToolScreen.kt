package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
)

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
 * A tool with chips for its kinds, number boxes, a small keypad and the answer in the free room above the boxes.
 * Tapping a real answer sends it to the calculator through [onUse]; [onBack] closes the tool.
 */
@Composable
internal fun GenericToolScreen(title: String, kinds: List<ToolKind>, onBack: () -> Unit, onUse: (String) -> Unit, help: String? = null, initialKind: Int = 0) {
    val ambText = GColors.AmberText
    var kind by remember { mutableStateOf(initialKind.coerceIn(0, (kinds.size - 1).coerceAtLeast(0))) }
    // The full list of options opens from the "More" key and from the search box in the header
    val pickerState = remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(0) }
    // v0.1.245: pages with a live panel keep the keypad hidden until a box is tapped
    var keyOpen by remember { mutableStateOf(false) }
    // Sixteen boxes are kept for every kind, so switching kind does not lose what was typed
    val values = remember {
        List(kinds.size) { i ->
            mutableStateListOf<String>().apply {
                repeat(16) { add("") }
                kinds[i].defaults.forEachIndexed { j, d -> set(j, d) }
            }
        }
    }
    val memoryKey = title + "|" + kinds.joinToString("|") { it.title }
    val context = LocalContext.current
    // Put back what was typed the last time this tool was open
    remember {
        ToolMemory.read(context, memoryKey)?.let { old -> old.forEachIndexed { i, list -> if (i < values.size) list.forEachIndexed { j, v -> if (j < values[i].size) values[i][j] = v } } }
        true
    }
    // The unit chosen in each box of each kind (v0.1.223); kept with the typed values so a number keeps its meaning
    val unitSel = remember {
        List(kinds.size) { i -> mutableStateListOf<Int>().apply { repeat(16) { j -> add(kinds[i].unitStart.getOrElse(j) { 0 }) } } }
    }
    val hasUnits = kinds.any { it.units.isNotEmpty() }
    remember {
        if (hasUnits) ToolMemory.read(context, memoryKey + "#units")?.let { old -> old.forEachIndexed { i, list -> if (i < unitSel.size) list.forEachIndexed { j, v -> if (j < unitSel[i].size) unitSel[i][j] = v.toIntOrNull() ?: 0 } } }
        true
    }
    DisposableEffect(memoryKey) {
        onDispose {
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
    // A box with a unit gives its number in the base unit (50 mA becomes 0.05)
    val numbers = texts.mapIndexed { i, text ->
        val n = parseToolNumber(text)
        val options = k.units.getOrNull(i)
        if (n == null || options.isNullOrEmpty()) n else n.multiply(BigDecimal(options[unitNow[i].coerceIn(0, options.size - 1)].second))
    }
    val result = remember(kind, texts.joinToString("|"), unitNow.take(count).joinToString(",")) {
        if (numbers.all { it != null }) {
            try {
                k.solve(numbers.map { it!! })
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
    val labEdit = remember(resetTick.value) { LabEdit() }
    // v0.1.250: choices of the safe-choice and cost sections of the Ohm page
    val safe = remember(resetTick.value) { SafeState() }
    fun edit(change: (String) -> String) {
        if (labEdit.key != null) labEdit.text = change(labEdit.text) else current[active] = change(current[active])
    }
    // The resistor part of the Ohm page: its choices, and the resistance and power it draws from
    val resistor = remember(resetTick.value) { ResistorState() }
    val passive = remember(resetTick.value) { PassiveState() }
    val xf = remember(resetTick.value) { XfState() }
    val comp = remember(resetTick.value) { CompState() }
    // v0.1.254: puts the boxes, the units and every choice of this page back to what the page starts with
    fun resetPage() {
        for (j in 0 until current.size) current[j] = k.defaults.getOrElse(j) { "" }
        for (j in 0 until unitNow.size) unitNow[j] = k.unitStart.getOrElse(j) { 0 }
        active = 0
        keyOpen = false
        resetTick.value = resetTick.value + 1
    }
    val panelTool = k.panel != null
    // v0.1.247: the Back key closes the keypad of a panel page first
    androidx.activity.compose.BackHandler(enabled = panelTool && (keyOpen || labEdit.key != null)) { keyOpen = false; labEdit.key = null; labEdit.text = "" }
    val resOhms = if (k.panel == "resistor" && result != null && result.rows.isNotEmpty() && numbers.size >= 2) {
        val volt = numbers[0]?.toDouble() ?: Double.NaN
        val amp = numbers[1]?.toDouble() ?: Double.NaN
        Math.abs(volt / amp)
    } else Double.NaN
    val resWatts = if (!resOhms.isNaN()) Math.abs((numbers[0]?.toDouble() ?: 0.0) * (numbers[1]?.toDouble() ?: 0.0)) else 0.0
    val hasResistor = !resOhms.isNaN() && !resOhms.isInfinite() && resOhms > 0.0

    val picture = if (result != null && result.rows.isNotEmpty()) {
        ResultData(
            title, k.title,
            k.labels.take(count).zip(texts).filter { it.second.isNotBlank() },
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
    ReportResult(picture, onPaste = { clip ->
        val number = Regex("-?[0-9]+([.,][0-9]+)?").find(clip)?.value?.replace(',', '.')
        if (number != null) current[active] = number
    })
    // v0.1.255: the header block (tool header and chips) is drawn on top and can slide away or float; this Spacer keeps its room
    val probe = remember { PageProbe() }
    var exportOpen by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    val workScope = androidx.compose.runtime.rememberCoroutineScope()
    val bodyScroll = rememberScrollState()
    val dens = androidx.compose.ui.platform.LocalDensity.current
    val chrome = rememberChromeAnim()
    DisposableEffect(Unit) {
        ToolChrome.reset()
        ToolChrome.enabled = true
        onDispose { ToolChrome.enabled = false; ToolChrome.reset() }
    }
    // A scroll up (finger up) hides the header; a short drag down shows it over the page; at the page top it comes back in place
    val chromeNested = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            var acc = 0f
            override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
                val dy = available.y
                if (dy == 0f) return androidx.compose.ui.geometry.Offset.Zero
                if (dy * acc < 0f) acc = 0f
                acc += dy
                val d = dens.density
                if (!ToolChrome.collapsed) {
                    if (acc < -56f * d && bodyScroll.maxValue > (ToolChrome.topPx + ToolChrome.headPx) * 1.2f) {
                        ToolChrome.collapsed = true; ToolChrome.floating = false; acc = 0f
                    }
                } else if (acc > 28f * d) {
                    if (bodyScroll.value <= 0) { ToolChrome.collapsed = false; ToolChrome.floating = false } else ToolChrome.floating = true
                    acc = 0f
                } else if (acc < -28f * d) {
                    ToolChrome.floating = false; acc = 0f
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    Box(
        Modifier.fillMaxSize().background(GColors.Background)
            .pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ },
    ) {
    Column(
        modifier = Modifier.fillMaxSize()
            .placedInWindow { pos, w, h -> probe.page = androidx.compose.ui.geometry.Rect(androidx.compose.ui.geometry.Offset(pos.x, Math.max(0f, pos.y - ToolChrome.topPx)), androidx.compose.ui.geometry.Size(w, h + Math.min(pos.y, ToolChrome.topPx.toFloat()))) }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Spacer(Modifier.height(with(dens) { (chrome.space * ToolChrome.headPx).toDp() }))

        val inputBoxes: @Composable () -> Unit = {
        // Number boxes (v0.1.222): the name stands inside the box, above the typed number
        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            BasicText(t("INPUTS", "ইনপুট"), style = TextStyle(color = GColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, fontFamily = InterFamily))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (panelTool && keyOpen) {
                    BasicText(t("close keypad ✕", "কীবোর্ড বন্ধ ✕"), modifier = Modifier.clickable { keyOpen = false }.padding(vertical = 2.dp), style = TextStyle(color = ambText, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                } else {
                    BasicText(t("tap a box to edit", "বদলাতে বাক্সে চাপ দিন"), style = TextStyle(color = if (panelTool) GColors.TextSecondary else ambText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                }
                // v0.1.254: Default puts the page back to its start values
                Row(
                    Modifier.clip(RoundedCornerShape(10.dp)).background(GColors.SurfaceHigh).clickable { resetPage() }.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SvgIcon(listOf("M4 12a8 8 0 1 0 3-6.2", "M4 4v5h5"), 12.dp, ambText, 2.4f)
                    BasicText(t("Default", "ডিফল্ট"), style = TextStyle(color = ambText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                }
            }
        }
        val columns = Math.max(1, k.columns)
        val many = count > 6
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (rowStart in 0 until count step columns) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    for (i in rowStart until Math.min(rowStart + columns, count)) {
                        val shape = RoundedCornerShape(12.dp)
                        val on = i == active
                        Row(
                            Modifier.weight(1f).height(if (many) 44.dp else 50.dp).clip(shape).background(GColors.SurfaceHigh)
                                .then(if (on && !panelTool) Modifier.background(GColors.Amber.copy(alpha = 0.12f)).border(1.5.dp, GColors.Amber, shape) else Modifier)
                                .clickable { active = i; keyOpen = true; labEdit.key = null; labEdit.text = "" }
                                .padding(start = 10.dp, end = 6.dp, top = if (many) 4.dp else 6.dp, bottom = if (many) 4.dp else 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                                BasicText(k.labels[i], maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = GColors.TextSecondary, fontSize = 10.5.sp, fontFamily = InterFamily))
                                val len = current[i].length
                                val size = if (len > 11) 12 else if (len > 9) 14 else if (len > 7) 16 else 18
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    BasicText(current[i], maxLines = 1, softWrap = false, style = TextStyle(color = GColors.TextPrimary, fontSize = size.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                                    // v0.1.248: panel pages show the box in typing by a small amber cursor, not by a different box colour
                                    if (panelTool && on && keyOpen) Box(Modifier.padding(start = 2.dp).width(2.dp).height((size + 4).dp).background(GColors.Amber))
                                }
                            }
                            // The unit of the box: a tap opens a drop-down list of its units (v0.1.254)
                            val options = k.units.getOrNull(i)
                            if (!options.isNullOrEmpty()) {
                                val at = unitNow[i].coerceIn(0, options.size - 1)
                                UnitMenuChip(options.map { it.first }, at, ambText) { unitNow[i] = it }
                            }
                        }
                    }
                    // An unfinished last row keeps the box width of the full rows
                    val used = Math.min(rowStart + columns, count) - rowStart
                    repeat(columns - used) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        }
        if (panelTool) inputBoxes()
        // v0.1.246.1: panel pages show no keypad until a box is tapped; a tap outside or a scroll hides it again
        LaunchedEffect(bodyScroll.isScrollInProgress) { if (panelTool && bodyScroll.isScrollInProgress) keyOpen = false }
        // The answer takes all the free room between the chips and the number boxes
        Column(
            Modifier.weight(1f).fillMaxWidth()
                .placedInWindow { pos, w, h -> probe.body = androidx.compose.ui.geometry.Rect(androidx.compose.ui.geometry.Offset(pos.x, pos.y), androidx.compose.ui.geometry.Size(w, h)) }
                .nestedScroll(chromeNested).verticalScroll(bodyScroll)
                .then(if (panelTool) Modifier.pointerInput(Unit) { detectTapGestures { keyOpen = false; labEdit.key = null; labEdit.text = "" } } else Modifier),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            androidx.compose.foundation.text.selection.SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // v0.1.242: quick supply, LED colour and current picks of the LED resistor tool
            if (k.panel == "ledr") LedQuickPicks(texts) { i, text -> current[i] = text }
            val line = k.line(texts)
            if (line.isNotEmpty()) {
                BasicText(line, style = TextStyle(color = GColors.TextSecondary, fontSize = 17.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
            }
            val hint = k.hint
            if (hint != null) {
                BasicText(hint, style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
            }
            if (result == null) {
                BasicText(if (panelTool) t("Tap a box and type the numbers", "বাক্সে চাপ দিয়ে সংখ্যা লিখুন") else t("Type all the numbers", "সব সংখ্যা লিখুন"), modifier = Modifier.padding(top = 6.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 15.sp, fontFamily = InterFamily))
            } else {
                // v0.1.222: the answers sit in one card, the main one large with a RESULT badge
                if (result.rows.isNotEmpty()) {
                    val mainOverride: Pair<String, String>? = if (hasResistor) resistorMain(resOhms, resistor.unit) else null
                    val headerEnd: (@Composable () -> Unit)? = if (hasResistor) ({ ResistorUnitSeg(resistor) }) else null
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
                        else if (k.panel == "xf") ({
                            XfPanel(numbers.getOrNull(0)?.toDouble() ?: Double.NaN, numbers.getOrNull(1)?.toDouble() ?: Double.NaN, numbers.getOrNull(2)?.toDouble() ?: Double.NaN, xf)
                        })
                        else null
                    // v0.1.250: a warning above 50 V on the Ohm page
                    if (hasResistor && Math.abs(numbers[0]?.toDouble() ?: 0.0) > 50.0) OverVoltBanner()
                    if (panelTool) SectionHead("২", t("Own circuit", "নিজের সার্কিট"))
                    // v0.1.247: on a panel page a tap on the answer no longer jumps to the calculator; a button below does it
                    ToolResultCard(k, result, if (panelTool) ({ _: String -> }) else onUse, mainOverride = mainOverride, headerEnd = headerEnd, extra = cardExtra)
                }
                val note = result.note
                if (note != null) {
                    val problem = result.rows.isEmpty()
                    BasicText(
                        if (problem) toolProblemText(note) else note,
                        modifier = Modifier.padding(top = 4.dp),
                        style = TextStyle(color = ambText, fontSize = if (problem) 18.sp else 14.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
                    )
                }
                if (result.rows.isNotEmpty()) {
                    val whole = k.title + "\n" + result.rows.joinToString("\n") { (if (it.label.isEmpty()) "" else it.label + " = ") + it.text }
                    val useRow = result.rows.firstOrNull { k.mainRow != null && it.label.startsWith(k.mainRow) && it.numeric != null } ?: result.rows.firstOrNull { it.numeric != null }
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
                if (!panelTool && result.rows.any { it.numeric != null }) {
                    BasicText(t("Tap an answer to use it in the calculator", "উত্তরে ট্যাপ করলে ক্যালকুলেটরে বসবে"), modifier = Modifier.padding(top = 6.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                }
                if (panelTool) {
                    // v0.1.247: the standard sections of a component page after its own circuit
                    val panelName = k.panel ?: ""
                    val nv = numbers.map { it?.toDouble() ?: Double.NaN }
                    SectionHead("৩", "Circuit Lab")
                    androidx.compose.runtime.key(resetTick.value) {
                        LabPanel(labOwnFor(panelName, nv, if (hasResistor) resOhms else Double.NaN), labEdit) { box ->
                            labEdit.key = null; labEdit.text = ""; active = box; keyOpen = true
                        }
                    }
                    SectionHead("৪", t("Circuit diagram", "সার্কিট ডায়াগ্রাম"))
                    SchematicPanel(panelName, k.labels.take(count), nv)
                    SectionHead("৫", t("Graph", "গ্রাফ"))
                    GraphPanel(panelName, nv, if (panelName.startsWith("comp:")) compGauge(panelName.removePrefix("comp:"), nv, comp) else null)
                    // v0.1.248: the result picture is the last step, open, without a button or a Close key
                    SectionHead("৬", t("Result picture", "ফলাফলের ছবি"))
                    PictureBus.data?.let { ResultPanel(it, onClose = {}, onPaste = PictureBus.paste, embedded = true) }
                    // v0.1.250: wire, fuse, split of the power, supply size and the running cost of the Ohm page
                    if (hasResistor) {
                        SectionHead("৭", t("Safe choices", "নিরাপদ বাছাই"))
                        SafeChoicesPanel(numbers[0]?.toDouble() ?: 0.0, numbers[1]?.toDouble() ?: 0.0, resWatts, resOhms, safe, labEdit)
                        ReferenceNoteCard()
                        SectionHead("৮", t("Running cost", "চালানোর খরচ"))
                        CostPanel(resWatts, safe, labEdit)
                        SectionHead("৯", t("Protection devices", "প্রোটেকশন ডিভাইস"))
                        ProtectionPanel(resWatts, numbers[1]?.toDouble() ?: 0.0, safe)
                        ReferenceNoteCard()
                        SectionHead("১০", t("UPS / IPS and battery", "UPS / IPS ও ব্যাটারি"))
                        UpsPanel(resWatts, safe, labEdit)
                        ReferenceNoteCard()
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

        // Close bar of the keypad (panel pages only): a cross closes it
        if (panelTool && (keyOpen || labEdit.key != null)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            BasicText(
                "✕",
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(GColors.Amber.copy(alpha = 0.16f))
                    .border(1.dp, GColors.Amber, RoundedCornerShape(10.dp))
                    .clickable { keyOpen = false; labEdit.key = null; labEdit.text = "" }.padding(horizontal = 20.dp, vertical = 6.dp),
                style = TextStyle(color = ambText, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily),
            )
        }
        if (!panelTool || keyOpen || labEdit.key != null) ToolKeypadCompact(
            onDigit = { d -> edit { ToolEdit.digit(it, d) } },
            onDot = { edit { ToolEdit.dot(it) } },
            onBack = { edit { ToolEdit.back(it) } },
            onNext = {
                if (labEdit.key != null) { labEdit.key = null; labEdit.text = "" }
                else if (panelTool && active == count - 1) keyOpen = false else active = (active + 1) % count
            },
            onClearAll = { if (labEdit.key != null) labEdit.text = "" else { for (i in 0 until count) current[i] = ""; active = 0 } },
            onClearField = { edit { "" } },
            onSign = if (k.signed) ({ edit { ToolEdit.sign(it) } }) else null,
        )
    }
    // v0.1.255: the header block, drawn over the page; it slides up and away on scroll and floats back on a short drag down
    val extra16 = with(dens) { 16.dp.toPx() }
    Column(
        Modifier.align(Alignment.TopStart).fillMaxWidth()
            .graphicsLayer {
                val shift = (1f - chrome.visible) * (ToolChrome.topPx + ToolChrome.headPx + extra16)
                translationY = (1f - chrome.space) * ToolChrome.topPx - shift
            }
            .then(if (chrome.space < 0.99f) Modifier.shadow(10.dp) else Modifier)
            .background(GColors.Background)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
            .onSizeChanged { ToolChrome.headPx = it.height },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolHeader(title, onBack, help, onSearch = if (kinds.size > 1) ({ pickerState.value = true }) else null, refIcon = !ChipGrid.hasPicker(kinds.size), onExport = if (ChipGrid.hasPicker(kinds.size)) null else ({ exportOpen = true }))
        ToolChips(kinds.map { it.title }, kind, pickerState, compact = true, omega = k.panel == "resistor", onExport = { exportOpen = true }) { kind = it; active = 0; keyOpen = false; labEdit.key = null; labEdit.text = "" }
    }
    }
    if (exportOpen) {
        PageExportSheet(
            canExpand = hasResistor,
            onDismiss = { exportOpen = false },
        ) { kind0, expand, big, share ->
            exportOpen = false
            exporting = true
            workScope.launch {
                val savedFolds = safe.folded.toMap()
                runPageExport(
                    context, bodyScroll, probe, title, kind0, big, share,
                    prepare = {
                        ToolChrome.reset()
                        keyOpen = false
                        if (expand) safe.folded.keys.toList().forEach { safe.folded[it] = false }
                    },
                    restore = {
                        if (expand) { safe.folded.clear(); safe.folded.putAll(savedFolds) }
                    },
                )
                exporting = false
            }
        }
    }
    if (exporting) PageExportBusy()
}
