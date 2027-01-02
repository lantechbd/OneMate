package com.lantechbd.onemate.ui

import com.lantechbd.onemate.engine.ChipGrid
import com.lantechbd.onemate.engine.GraphHandOff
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.EqRow
import com.lantechbd.onemate.engine.Statistics

/** One line of the data table: the first column (x) and the second (frequency or y). */
private data class StatCell(val x: String = "", val y: String = "")

/** v0.1.454: the faint sample while the table is empty: values with how often they came, or pairs that fit the chosen curve. */
private fun statSample(kind: Int): List<StatCell> = when (kind) {
    0 -> "12 2 15 5 18 4 20 3 25 1"
    3 -> "1 2.7 2 4.1 3 6.2 4 9.1 5 13.6"
    6 -> "1 3 2 6.1 3 11.8 4 24.3 5 47.9"
    7 -> "1 9.1 2 5.2 3 3.9 4 3.1 5 2.8"
    8 -> "−2 −9 −1 0 0 1 1 0 2 3 3 16"
    9 -> "−2 9 −1 1 0 2 1 1 2 9 3 65"
    10 -> "0 2 1 5 2 12 3 24 4 36 5 44 6 48"
    11 -> "0 2 1 3.7 2 3.8 3 2.3 4 0.5 5 0.1 6 1.4 7 3.3"
    else -> "1 2.1 2 3.9 3 6.2 4 7.8 5 10.1"
}.split(' ').chunked(2).map { StatCell(it[0], it[1]) }

private fun statKindTitles() = listOf(t("1-Var", "১ চলক"), "a+bx", "a+bx+cx²", "a·e^bx", "a·x^b", "a+b·ln x", "a·b^x", "a+b/x", "ax³+…", "ax⁴+…", "c/(1+ae^-bx)", "a·sin(bx+c)+d")

/**
 * The Statistics tool. Data tab: a table of values (with a frequency column) or of x and y pairs.
 * Result tab: mean, deviations, median and quartiles, or the fitted curve and its numbers.
 * Estimate tab (curves only): the y for a typed x and the x for a typed y.
 * Tapping a real answer sends it to the calculator through [onUse]; [onBack] closes the tool.
 */
@Composable
fun StatisticsScreen(onBack: () -> Unit, angle: Int = 0, onGraph: () -> Unit = {}, onUse: (String) -> Unit) {
    val ambText = GColors.AmberText
    val ring = GColors.TextSecondary.copy(alpha = 0.5f)
    // Coming back from the Graph tool shows the same curve kind again, on its plot
    val cameBack = remember { GraphHandOff.takeKind() }
    var kind by remember { mutableStateOf(cameBack ?: 0) }
    // 0 = data, 1 = result, 2 = estimate, 3 = plot
    var tab by remember { mutableStateOf(if (cameBack != null) 3 else 0) }
    // The one-variable data and the pair data are kept apart, so switching does not lose either
    // The tables start with the data typed last time (kept while the app is open)
    val lists = remember {
        listOf(com.lantechbd.onemate.engine.StatMemory.oneCells, com.lantechbd.onemate.engine.StatMemory.pairCells).map { saved ->
            if (saved.isEmpty()) mutableStateListOf(StatCell()) else mutableStateListOf<StatCell>().apply { addAll(saved.map { StatCell(it.first, it.second) }) }
        }
    }
    val rows = lists[if (kind == 0) 0 else 1]
    var activeRow by remember { mutableStateOf(0) }
    var activeCol by remember { mutableStateOf(0) }
    var estX by remember { mutableStateOf("") }
    var estY by remember { mutableStateOf("") }
    var estActive by remember { mutableStateOf(0) }
    val tableScroll = rememberScrollState()
    val rowPx = with(LocalDensity.current) { 46.dp.toPx() }

    if (activeRow > rows.lastIndex) activeRow = rows.lastIndex

    // Values of the table
    fun numbersOf(cells: List<StatCell>): Pair<List<Double>, List<Double>> {
        val a = ArrayList<Double>()
        val b = ArrayList<Double>()
        for (cell in cells) {
            val x = parseToolNumber(cell.x)?.toDouble() ?: continue
            if (kind == 0) {
                val f = if (cell.y.isEmpty()) 1.0 else (parseToolNumber(cell.y)?.toDouble() ?: continue)
                if (f <= 0.0) continue
                a.add(x); b.add(f)
            } else {
                val y = parseToolNumber(cell.y)?.toDouble() ?: continue
                a.add(x); b.add(y)
            }
        }
        return a to b
    }
    val (ownX, ownY) = numbersOf(rows)
    // v0.1.454: an empty table shows a sample and its answer, faint; nothing of it is kept or used
    val demoOn = rows.all { it.x.isEmpty() && it.y.isEmpty() }
    val sample = remember(kind) { statSample(kind) }
    val (xs, ys) = if (demoOn) numbersOf(sample) else ownX to ownY
    // Remember the data for the next visit and for the statistics keys of the Scientific keyboard
    androidx.compose.runtime.SideEffect {
        val memory = com.lantechbd.onemate.engine.StatMemory
        memory.pairedLast = kind != 0
        val cells = rows.map { it.x to it.y }
        if (kind == 0) { memory.oneCells = cells; memory.oneX = ownX; memory.oneF = ownY }
        else { memory.pairCells = cells; memory.pairX = ownX; memory.pairY = ownY }
    }
    val result = if (kind == 0) Statistics.oneVar(xs, ys) else Statistics.regression(kind, xs, ys)
    val model = if (kind == 0) null else Statistics.fit(kind, xs, ys)
    val estDemo = estX.isEmpty() && estY.isEmpty()
    val estimate = if (model == null) emptyList() else if (estDemo) Statistics.predict(model, 6.0, null) else Statistics.predict(model, parseToolNumber(estX)?.toDouble(), parseToolNumber(estY)?.toDouble())

    // The result picture of the page: histogram and box plot of the values, or the points with the fitted curve
    run {
        val title = t("Statistics", "পরিসংখ্যান")
        val kindName = statKindTitles().getOrElse(kind) { "" }
        val data = if (demoOn || result.rows.isEmpty()) null else {
            // A value with a frequency counts as that many values (at most 2000 in all)
            val expanded = if (kind == 0) xs.indices.flatMap { i -> List(ys[i].toInt().coerceIn(1, 2000)) { xs[i] } }.take(2000) else emptyList()
            val figs = if (kind == 0) listOf<Pair<String, (Boolean) -> List<com.lantechbd.onemate.engine.Shape>?>>(
                t("Histogram", "হিস্টোগ্রাম") to { dark -> com.lantechbd.onemate.engine.MoreScenes.histogram(expanded, dark) },
                t("Box plot", "বক্স-প্লট") to { dark -> com.lantechbd.onemate.engine.MoreScenes.boxPlot(expanded, dark) },
            ) else listOf<Pair<String, (Boolean) -> List<com.lantechbd.onemate.engine.Shape>?>>(
                t("Scatter", "বিন্দুচিত্র") to { dark -> com.lantechbd.onemate.engine.MoreScenes.scatter(xs.toList(), ys.toList(), dark) },
            )
            val shown = xs.indices.take(12).map { i -> (if (kind == 0) "x" else "x") + (i + 1) to (xs[i].let { com.lantechbd.onemate.engine.ResultScenes.fmt(it) } + (if (kind == 0 && ys[i] != 1.0) " ×" + com.lantechbd.onemate.engine.ResultScenes.fmt(ys[i]) else if (kind != 0) ", " + com.lantechbd.onemate.engine.ResultScenes.fmt(ys[i]) else "")) }
            ResultData(title, kindName, shown, result.rows.map { it.label to it.text }, null, emptyList(), figs)
        }
        ReportResult(data)
    }

    // Keep the active line in view
    LaunchedEffect(activeRow, rows.size) {
        tableScroll.animateScrollTo((activeRow * rowPx - 2 * rowPx).toInt().coerceAtLeast(0))
    }

    fun changeCell(change: (String) -> String) {
        val c = rows[activeRow]
        rows[activeRow] = if (activeCol == 0) c.copy(x = change(c.x)) else c.copy(y = change(c.y))
    }
    fun edit(change: (String) -> String) {
        when (tab) {
            0 -> changeCell(change)
            2 -> if (estActive == 0) estX = change(estX) else estY = change(estY)
        }
    }
    val pad = rememberPadSwitch()
    LaunchedEffect(tab) { pad.open = false }
    fun next() {
        when (tab) {
            0 -> if (activeCol == 0) activeCol = 1 else {
                if (activeRow == rows.lastIndex) rows.add(StatCell())
                activeRow += 1
                activeCol = 0
            }
            2 -> if (estActive == 0) estActive = 1 else pad.open = false
        }
    }
    fun pickKind(i: Int) {
        kind = i
        activeRow = 0
        activeCol = 0
        // The estimate tab only exists for curves
        if (i == 0 && tab == 2) tab = 0
        // A kind with no data yet has nothing to show on the other tabs: go back to the data table
        val target = lists[if (i == 0) 0 else 1]
        val have = target.count { c -> parseToolNumber(c.x) != null && (i == 0 || parseToolNumber(c.y) != null) }
        if (have < (if (i == 0) 1 else 2)) tab = 0
    }

    val page = rememberChromePage()
    ChromePageHost(page, t("Statistics", "পরিসংখ্যান"), header = { onExport ->
        ToolHeader(t("Statistics", "পরিসংখ্যান"), onBack, toolHelp("stats"), refIcon = !ChipGrid.hasPicker(statKindTitles().size), onExport = onExport, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on)
    }) {
        // The chips move up with the page (v0.1.258)
        ToolChips(statKindTitles(), kind, compact = true, onSelect = ::pickKind)

        // Tabs
        val tabs = if (kind == 0) listOf(t("Data", "তথ্য") to 0, t("Result", "ফল") to 1, t("Plot", "চিত্র") to 3)
            else listOf(t("Data", "তথ্য") to 0, t("Result", "ফল") to 1, t("Estimate", "অনুমান") to 2, t("Plot", "চিত্র") to 3)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tabs.forEach { (title, i) ->
                val on = i == tab
                val shape = RoundedCornerShape(14.dp)
                Box(
                    Modifier.height(30.dp).clip(shape).background(if (on) GColors.SurfaceHigh else Color.Transparent)
                        .chosen(on)
                        .clickable { tab = i }.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(title, maxLines = 1, style = TextStyle(color = if (on) ambText else GColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                }
            }
        }

        when (tab) {
            0 -> {
                if (demoOn) DemoLine()
                // Column titles
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.width(28.dp))
                    val second = if (kind == 0) t("Frequency (blank = 1)", "ঘনত্ব (খালি = ১)") else "y"
                    BasicText("x", modifier = Modifier.weight(1f).padding(start = 4.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                    BasicText(second, modifier = Modifier.weight(1f).padding(start = 4.dp), maxLines = 1, style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                }
                Column(Modifier.weight(1f).fillMaxWidth().chromeBody(page, tableScroll).verticalScroll(tableScroll), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // With an empty table the lines of the sample stand below the line that waits for the first number
                    (rows + if (demoOn) sample.drop(rows.size) else emptyList()).forEachIndexed { r, cell ->
                        val own = r < rows.size
                        val ghost = if (demoOn) sample.getOrNull(r) else null
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            BasicText((r + 1).toString(), modifier = Modifier.width(28.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
                            listOf(cell.x, cell.y).forEachIndexed { c, text ->
                                val shape = RoundedCornerShape(12.dp)
                                val on = r == activeRow && c == activeCol
                                Box(
                                    Modifier.weight(1f).height(40.dp).clip(shape).background(GColors.SurfaceHigh)
                                        .chosen(pad.open && on)
                                        .padBox(pad, on) { activeRow = if (own) r else 0; activeCol = c },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    // A frequency that is left empty counts as 1
                                    val faint = ghost != null || (text.isEmpty() && kind == 0 && c == 1)
                                    BasicText(ghost?.let { if (c == 0) it.x else it.y } ?: if (faint) "1" else text, modifier = Modifier.faint(faint), maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicText(
                        (if (kind == 0) t("Values: ", "মান: ") else t("Pairs: ", "জোড়া: ")) + ownX.size,
                        modifier = Modifier.weight(1f), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily),
                    )
                    ToolPill(t("Delete row", "লাইন মুছুন")) {
                        if (rows.size > 1) { rows.removeAt(activeRow); activeRow = activeRow.coerceAtMost(rows.lastIndex) } else rows[0] = StatCell()
                        activeCol = 0
                    }
                    ToolPill(t("Clear all", "সব মুছুন")) { rows.clear(); rows.add(StatCell()); activeRow = 0; activeCol = 0 }
                }
            }
            1 -> {
                Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val note = result.note
                    if (result.rows.isEmpty()) {
                        BasicText(note ?: t("Enter the data first", "আগে তথ্য দিন"), style = TextStyle(color = GColors.TextSecondary, fontSize = 15.sp, fontFamily = InterFamily))
                    } else {
                        if (demoOn) DemoLine(t("The answer of the sample. Type your data on the Data tab.", "এটি নমুনার ফল। \"তথ্য\" ঘরে নিজের সংখ্যা লিখুন।"))
                        if (note != null) BasicText(note, style = TextStyle(color = ambText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily), modifier = Modifier.padding(bottom = 6.dp).faint(demoOn))
                        result.rows.forEach { row -> ResultLine(row, onUse, demo = demoOn) }
                        if (!demoOn) BasicText(t("Tap an answer to use it in the calculator", "উত্তরে ট্যাপ করলে ক্যালকুলেটরে বসবে"), modifier = Modifier.padding(top = 8.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                    }
                }
            }
            3 -> {
                if (demoOn) DemoLine(t("The picture of the sample. Type your data on the Data tab.", "এটি নমুনার চিত্র। \"তথ্য\" ঘরে নিজের সংখ্যা লিখুন।"))
                StatPlot(kind == 0, xs, ys, model, Modifier.weight(1f).fillMaxWidth().faint(demoOn))
                if (model != null && !demoOn) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    ToolPill(t("Open in Graph", "Graph টুলে খুলুন")) {
                        GraphHandOff.send(GraphHandOff.around(Statistics.graphExpression(model, angle), xs.toList(), ys.toList()), kind)
                        onGraph()
                    }
                }
            }
            else -> {
                // Estimate tab
                Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (model == null) {
                        BasicText(result.note ?: t("Enter the data first", "আগে তথ্য দিন"), style = TextStyle(color = GColors.TextSecondary, fontSize = 15.sp, fontFamily = InterFamily))
                    } else {
                        if (demoOn || estDemo) DemoLine(if (demoOn) t("The sample is used. Type your data on the Data tab first.", "নমুনার তথ্য দিয়ে দেখানো। আগে \"তথ্য\" ঘরে নিজের সংখ্যা লিখুন।") else t("The faint x is a sample. Type your own x or y.", "আবছা x নমুনা। নিজের x বা y লিখুন।"))
                        BasicText(Statistics.formula(model), modifier = Modifier.faint(demoOn), style = TextStyle(color = ambText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        if (estimate.isEmpty()) {
                            BasicText(t("Type an x or a y below", "নিচে একটা x বা y লিখুন"), style = TextStyle(color = GColors.TextSecondary, fontSize = 15.sp, fontFamily = InterFamily))
                        }
                        estimate.forEach { row -> ResultLine(row, onUse, big = true, demo = demoOn || estDemo) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("x" to estX, "y" to estY).forEachIndexed { i, (label, text) ->
                        Column(Modifier.weight(1f)) {
                            BasicText(label, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                            val shape = RoundedCornerShape(12.dp)
                            Box(
                                Modifier.fillMaxWidth().height(48.dp).clip(shape).background(GColors.SurfaceHigh)
                                    .chosen(pad.open && i == estActive)
                                    .padBox(pad, i == estActive) { estActive = i },
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(text.ifEmpty { if (!estDemo) "" else if (i == 0) "6" else estimate.firstOrNull()?.text.orEmpty() }, modifier = Modifier.faint(text.isEmpty()), maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                            }
                        }
                    }
                }
            }
        }

        PicturePeek()
        // The number keys are for typing data and estimates; the result tab has the whole screen
        if (tab != 1 && tab != 3) PadDock(pad) {
            ToolKeypad(
                onDigit = { d -> edit { ToolEdit.digit(it, d) } },
                onDot = { edit { ToolEdit.dot(it) } },
                onBack = { edit { ToolEdit.back(it) } },
                onSign = { edit { ToolEdit.sign(it) } },
                onNext = { next() },
                lastLabel = t("Result", "ফল"),
                onLast = { pad.open = false; tab = 1 }, last = tab == 2 && estActive == 1,
                // AC empties the whole table (or both estimate boxes)
                onClearAll = {
                    if (tab == 2) { estX = ""; estY = "" } else { rows.clear(); rows.add(StatCell()); activeRow = 0; activeCol = 0 }
                },
                onClearField = { edit { "" } },
            )
        }
    }
}

/** One answer line: the name on the left, the number on the right; a tap sends a real number to the calculator. */
@Composable
private fun ResultLine(row: EqRow, onUse: (String) -> Unit, big: Boolean = false, demo: Boolean = false) {
    val numeric = row.numeric
    Row(
        Modifier.fillMaxWidth().faint(demo).then(
            if (numeric != null && !demo) Modifier.clickable { onUse(if (numeric.startsWith(TOOL_MINUS)) "($numeric)" else numeric) } else Modifier,
        ).padding(vertical = if (big) 6.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(row.label, style = TextStyle(color = GColors.TextSecondary, fontSize = if (big) 22.sp else 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            val base = if (big) 44 else 24
            val size = if (row.text.length > 16) base * 0.6f else if (row.text.length > 10) base * 0.8f else base.toFloat()
            BasicText(row.text, maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = size.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
        }
    }
}
