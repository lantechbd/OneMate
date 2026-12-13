package com.lantechbd.onemate.ui

import com.lantechbd.onemate.engine.ChipGrid
import com.lantechbd.onemate.engine.GraphHandOff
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
    val xs = ArrayList<Double>()
    val ys = ArrayList<Double>()
    for (cell in rows) {
        val x = parseToolNumber(cell.x)?.toDouble() ?: continue
        if (kind == 0) {
            val f = if (cell.y.isEmpty()) 1.0 else (parseToolNumber(cell.y)?.toDouble() ?: continue)
            if (f <= 0.0) continue
            xs.add(x); ys.add(f)
        } else {
            val y = parseToolNumber(cell.y)?.toDouble() ?: continue
            xs.add(x); ys.add(y)
        }
    }
    // Remember the data for the next visit and for the statistics keys of the Scientific keyboard
    androidx.compose.runtime.SideEffect {
        val memory = com.lantechbd.onemate.engine.StatMemory
        memory.pairedLast = kind != 0
        val cells = rows.map { it.x to it.y }
        if (kind == 0) { memory.oneCells = cells; memory.oneX = xs.toList(); memory.oneF = ys.toList() }
        else { memory.pairCells = cells; memory.pairX = xs.toList(); memory.pairY = ys.toList() }
    }
    val result = if (kind == 0) Statistics.oneVar(xs, ys) else Statistics.regression(kind, xs, ys)
    val model = if (kind == 0) null else Statistics.fit(kind, xs, ys)
    val estimate = if (model == null) emptyList() else Statistics.predict(model, parseToolNumber(estX)?.toDouble(), parseToolNumber(estY)?.toDouble())

    // The result picture of the page: histogram and box plot of the values, or the points with the fitted curve
    run {
        val title = t("Statistics", "পরিসংখ্যান")
        val kindName = statKindTitles().getOrElse(kind) { "" }
        val data = if (result.rows.isEmpty()) null else {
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
    fun next() {
        when (tab) {
            0 -> if (activeCol == 0) activeCol = 1 else {
                if (activeRow == rows.lastIndex) rows.add(StatCell())
                activeRow += 1
                activeCol = 0
            }
            2 -> estActive = 1 - estActive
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

    Column(
        modifier = Modifier.fillMaxSize().background(GColors.Background)
            .pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolHeader(t("Statistics", "পরিসংখ্যান"), onBack, toolHelp("stats"), refIcon = !ChipGrid.hasPicker(statKindTitles().size))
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
                        .then(if (on) Modifier.border(1.5.dp, GColors.Amber, shape) else Modifier)
                        .clickable { tab = i }.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(title, maxLines = 1, style = TextStyle(color = if (on) ambText else GColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                }
            }
        }

        when (tab) {
            0 -> {
                // Column titles
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.width(28.dp))
                    val second = if (kind == 0) t("Frequency (blank = 1)", "ঘনত্ব (খালি = ১)") else "y"
                    BasicText("x", modifier = Modifier.weight(1f).padding(start = 4.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                    BasicText(second, modifier = Modifier.weight(1f).padding(start = 4.dp), maxLines = 1, style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                }
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(tableScroll), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEachIndexed { r, cell ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            BasicText((r + 1).toString(), modifier = Modifier.width(28.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
                            listOf(cell.x, cell.y).forEachIndexed { c, text ->
                                val shape = RoundedCornerShape(12.dp)
                                val on = r == activeRow && c == activeCol
                                Box(
                                    Modifier.weight(1f).height(40.dp).clip(shape).background(GColors.SurfaceHigh)
                                        .then(if (on) Modifier.border(2.dp, GColors.Amber, shape) else Modifier)
                                        .clickable { activeRow = r; activeCol = c },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(text, maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicText(
                        (if (kind == 0) t("Values: ", "মান: ") else t("Pairs: ", "জোড়া: ")) + xs.size,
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
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val note = result.note
                    if (result.rows.isEmpty()) {
                        BasicText(note ?: t("Enter the data first", "আগে তথ্য দিন"), style = TextStyle(color = GColors.TextSecondary, fontSize = 15.sp, fontFamily = InterFamily))
                    } else {
                        if (note != null) BasicText(note, style = TextStyle(color = ambText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily), modifier = Modifier.padding(bottom = 6.dp))
                        result.rows.forEach { row -> ResultLine(row, onUse) }
                        BasicText(t("Tap an answer to use it in the calculator", "উত্তরে ট্যাপ করলে ক্যালকুলেটরে বসবে"), modifier = Modifier.padding(top = 8.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                    }
                }
            }
            3 -> {
                StatPlot(kind == 0, xs, ys, model, Modifier.weight(1f).fillMaxWidth())
                if (model != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    ToolPill(t("Open in Graph", "Graph টুলে খুলুন")) {
                        GraphHandOff.send(GraphHandOff.around(Statistics.graphExpression(model, angle), xs.toList(), ys.toList()), kind)
                        onGraph()
                    }
                }
            }
            else -> {
                // Estimate tab
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (model == null) {
                        BasicText(result.note ?: t("Enter the data first", "আগে তথ্য দিন"), style = TextStyle(color = GColors.TextSecondary, fontSize = 15.sp, fontFamily = InterFamily))
                    } else {
                        BasicText(Statistics.formula(model), style = TextStyle(color = ambText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        if (estimate.isEmpty()) {
                            BasicText(t("Type an x or a y below", "নিচে একটা x বা y লিখুন"), style = TextStyle(color = GColors.TextSecondary, fontSize = 15.sp, fontFamily = InterFamily))
                        }
                        estimate.forEach { row -> ResultLine(row, onUse, big = true) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("x" to estX, "y" to estY).forEachIndexed { i, (label, text) ->
                        Column(Modifier.weight(1f)) {
                            BasicText(label, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                            val shape = RoundedCornerShape(12.dp)
                            Box(
                                Modifier.fillMaxWidth().height(48.dp).clip(shape).background(GColors.SurfaceHigh)
                                    .then(if (i == estActive) Modifier.border(2.dp, GColors.Amber, shape) else Modifier)
                                    .clickable { estActive = i },
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(text, maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                            }
                        }
                    }
                }
            }
        }

        PicturePeek()
        // The number keys are for typing data and estimates; the result tab has the whole screen
        if (tab != 1 && tab != 3) {
            ToolKeypad(
                onDigit = { d -> edit { ToolEdit.digit(it, d) } },
                onDot = { edit { ToolEdit.dot(it) } },
                onBack = { edit { ToolEdit.back(it) } },
                onSign = { edit { ToolEdit.sign(it) } },
                onNext = { next() },
                lastLabel = t("Result", "ফল"),
                onLast = { tab = 1 },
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
private fun ResultLine(row: EqRow, onUse: (String) -> Unit, big: Boolean = false) {
    val numeric = row.numeric
    Row(
        Modifier.fillMaxWidth().then(
            if (numeric != null) Modifier.clickable { onUse(if (numeric.startsWith(TOOL_MINUS)) "($numeric)" else numeric) } else Modifier,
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
