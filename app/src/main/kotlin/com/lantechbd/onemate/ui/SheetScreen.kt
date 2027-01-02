package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.CalcException
import com.lantechbd.onemate.engine.Evaluator
import com.lantechbd.onemate.engine.SheetEngine
import com.lantechbd.onemate.engine.ToolFmt
import com.lantechbd.onemate.engine.toExpressionText
import java.math.BigDecimal

/** One shown cell: the text and whether it is an error. */
private class CellShown(val text: String, val error: Boolean, val numeric: String? = null)

/**
 * The Spreadsheet tool: 8 columns (A to H) and 30 rows. Tap a cell, type a number or an expression that may use other
 * cells (A1+B2) and SUM, AVG, MIN, MAX, CNT of a range (SUM(A1:A5)), IF(A1>5,1,0) and VLOOKUP(x,A1:B9,2). The key "Use" sends the chosen cell to the calculator.
 */
/** The sheet is kept in the preferences file, so it is still there next time. */
internal object SheetStore {
    fun load(context: android.content.Context): Map<String, String> {
        val raw = context.getSharedPreferences("onemate_sheet", android.content.Context.MODE_PRIVATE).getString("cells", "") ?: ""
        val out = HashMap<String, String>()
        for (part in raw.split('\u0002')) { val i = part.indexOf('\u0001'); if (i > 0) out[part.substring(0, i)] = part.substring(i + 1) }
        return out
    }

    fun save(context: android.content.Context, cells: Map<String, String>) {
        val raw = cells.entries.joinToString("\u0002") { it.key + "\u0001" + it.value }
        context.getSharedPreferences("onemate_sheet", android.content.Context.MODE_PRIVATE).edit().putString("cells", raw).apply()
    }
}

/** v0.1.454: the faint sample of an empty sheet: prices, numbers, their products and the sums. */
private val SHEET_SAMPLE = mapOf(
    "A1" to "120", "A2" to "80", "A3" to "45", "A4" to "SUM(A1:A3)",
    "B1" to "2", "B2" to "3", "B3" to "1", "B4" to "SUM(B1:B3)",
    "C1" to "A1×B1", "C2" to "A2×B2", "C3" to "A3×B3", "C4" to "SUM(C1:C3)",
)

@Composable
fun SheetScreen(angle: Int, ans: BigDecimal?, memory: Map<String, BigDecimal>, onBack: () -> Unit, onUse: (String) -> Unit) {
    // v0.1.437 (sample SHEET-NEW): the light look uses Mate blue where the dark look uses amber
    val lightLook = WhiteLook.on
    val ambText = if (lightLook) WhiteLook.BlueDeep else GColors.AmberText
    val opBg = if (UiSettings.shownDark) Color(0xFF2A2A2A) else GColors.KeyOperator
    val context = androidx.compose.ui.platform.LocalContext.current
    var cells by remember { mutableStateOf(SheetStore.load(context)) }
    var chart by remember { mutableStateOf(false) }
    var col by remember { mutableStateOf(0) }
    var row by remember { mutableStateOf(0) }
    val selected = SheetEngine.ref(col, row)

    // v0.1.454: while nothing is typed the sheet shows a sample; it is not saved and the key "Use" does not take it
    val demoOn = cells.isEmpty()
    fun work(cells: Map<String, String>): Map<String, CellShown> {
        val engine = SheetEngine(cells) { expr -> Evaluator.evaluate(ExprEdit.closed(expr), angle == 0, ans, angle == 2, memory) }
        val out = HashMap<String, CellShown>()
        for (r in 0 until SheetEngine.ROWS) for (c in 0 until SheetEngine.COLUMNS) {
            val ref = SheetEngine.ref(c, r)
            if (cells[ref].isNullOrBlank()) continue
            out[ref] = try {
                engine.value(ref).let { v -> CellShown(if (v == null) "" else ToolFmt.text(v), false, v?.let { ToolFmt.clean(it).toExpressionText() }) }
            } catch (e: CalcException) {
                CellShown(if (e.message == "Circular reference") "⟲" else "Err", true)
            } catch (e: ArithmeticException) {
                CellShown("Err", true)
            }
        }
        return out
    }
    val shown: Map<String, CellShown> = remember(cells, angle) { work(cells) }
    val sample: Map<String, CellShown> = remember(demoOn) { if (demoOn) work(SHEET_SAMPLE) else emptyMap() }

    // The result picture: the numbers of the chosen column with their total, drawn as points by row
    run {
        val colName = SheetEngine.COLUMN_NAMES[col]
        val pairs = (0 until SheetEngine.ROWS).mapNotNull { r ->
            shown[SheetEngine.ref(col, r)]?.numeric?.let { n -> parseToolNumber(n)?.toDouble() }?.let { v -> (r + 1).toDouble() to v }
        }
        val data = if (pairs.isEmpty()) null else {
            val total = pairs.sumOf { it.second }
            ResultData(
                t("Spreadsheet", "স্প্রেডশিট"), t("Column ", "কলাম ") + colName,
                pairs.take(12).map { colName + it.first.toInt() to com.lantechbd.onemate.engine.ResultScenes.fmt(it.second) },
                listOf(t("Count", "সংখ্যা") to pairs.size.toString(), t("Total", "যোগফল") to com.lantechbd.onemate.engine.ResultScenes.fmt(total),
                    t("Average", "গড়") to com.lantechbd.onemate.engine.ResultScenes.fmt(total / pairs.size)),
                null, emptyList(),
                if (pairs.size >= 2) listOf<Pair<String, (Boolean) -> List<com.lantechbd.onemate.engine.Shape>?>>(
                    t("Points", "বিন্দু") to { dark -> com.lantechbd.onemate.engine.MoreScenes.scatter(pairs.map { it.first }, pairs.map { it.second }, dark) },
                ) else emptyList(),
            )
        }
        ReportResult(data)
    }

    fun edit(change: (String) -> String) {
        val next = change(cells[selected].orEmpty())
        cells = if (next.isEmpty()) cells - selected else cells + (selected to next)
        SheetStore.save(context, cells)
    }

    Column(
        modifier = Modifier.fillMaxSize().background(GColors.Background)
            .pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolHeader(t("Spreadsheet", "স্প্রেডশিট"), onBack, toolHelp("sheet"), onPages = if (lightLook) ({ PageChooser.show() }) else null, menu = lightLook)
        if (lightLook) {
            // A white chip with a small blue icon (bars for the chart, a grid for the cells)
            val chipShape = RoundedCornerShape(12.dp)
            Row(
                Modifier.whiteSoft(chipShape).clip(chipShape).background(Color.White).clickable { chart = !chart }.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SvgIcon(if (chart) listOf("M4 4h7v7H4z", "M13 4h7v7h-7z", "M4 13h7v7H4z", "M13 13h7v7h-7z") else listOf("M5 20V10", "M10 20V4", "M15 20v-8", "M20 20V7"), 17.dp, ambText, 1.6f)
                Box(Modifier.width(8.dp))
                BasicText(
                    if (chart) t("Show cells", "ঘর দেখান") else t("Chart of column ", "চার্ট, কলাম ") + SheetEngine.COLUMN_NAMES[col],
                    style = TextStyle(color = ambText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                )
            }
        } else BasicText(
            if (chart) t("▦ Show cells", "▦ ঘর দেখান") else t("▮▮ Chart of column ", "▮▮ চার্ট, কলাম ") + SheetEngine.COLUMN_NAMES[col],
            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(GColors.SurfaceHigh).clickable { chart = !chart }.padding(horizontal = 12.dp, vertical = 6.dp),
            style = TextStyle(color = ambText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
        )
        if (demoOn) DemoLine(t("The faint numbers are a sample. Tap a box and type your own number or formula.", "আবছা সংখ্যাগুলো নমুনা। ঘরে চাপ দিয়ে নিজের সংখ্যা বা সূত্র লিখুন।"))
        // Header of the columns
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.width(28.dp))
            SheetEngine.COLUMN_NAMES.forEachIndexed { i, name ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    BasicText(name, style = TextStyle(color = if (i == col) ambText else GColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                }
            }
        }
        if (chart) {
            // Bars of the numbers in the chosen column (rows 1 to 30)
            val values = (0 until SheetEngine.ROWS).map { r -> (if (demoOn) sample else shown)[SheetEngine.ref(col, r)]?.numeric?.let { n -> parseToolNumber(n)?.toDouble() } }
            val barColor = if (lightLook) WhiteLook.BlueDeep else GColors.Amber
            val axisColor = GColors.TextSecondary
            Box(Modifier.weight(1f).fillMaxWidth().then(if (lightLook) Modifier.whiteSoft(RoundedCornerShape(12.dp)) else Modifier).clip(RoundedCornerShape(12.dp)).background(if (lightLook) Color.White else GColors.Surface).padding(12.dp)) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize().faint(demoOn)) {
                    val nums = values.filterNotNull()
                    if (nums.isEmpty()) return@Canvas
                    val hi = Math.max(nums.maxOrNull() ?: 0.0, 0.0)
                    val lo = Math.min(nums.minOrNull() ?: 0.0, 0.0)
                    val span = if (hi - lo == 0.0) 1.0 else hi - lo
                    val slot = size.width / SheetEngine.ROWS
                    val zero = size.height * (hi / span).toFloat()
                    drawLine(axisColor, androidx.compose.ui.geometry.Offset(0f, zero), androidx.compose.ui.geometry.Offset(size.width, zero), 2f)
                    values.forEachIndexed { i, v ->
                        if (v == null) return@forEachIndexed
                        val h = (Math.abs(v) / span * size.height).toFloat()
                        val top = if (v >= 0) zero - h else zero
                        drawRect(barColor, androidx.compose.ui.geometry.Offset(i * slot + slot * 0.15f, top), androidx.compose.ui.geometry.Size(slot * 0.7f, Math.max(h, 1f)))
                    }
                }
                BasicText(t("Column ", "কলাম ") + SheetEngine.COLUMN_NAMES[col], style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
            }
        } else
        Column(Modifier.weight(1f).fillMaxWidth().pageScroll(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (r in 0 until SheetEngine.ROWS) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
                        BasicText("${r + 1}", style = TextStyle(color = if (r == row) ambText else GColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                    }
                    for (c in 0 until SheetEngine.COLUMNS) {
                        val on = c == col && r == row
                        val cell = if (demoOn) sample[SheetEngine.ref(c, r)] else shown[SheetEngine.ref(c, r)]
                        val shape = RoundedCornerShape(8.dp)
                        Box(
                            Modifier.weight(1f).height(34.dp).then(if (lightLook) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (lightLook) Color.White else GColors.SurfaceHigh)
                                .chosen(on)
                                .clickable { col = c; row = r }.padding(horizontal = 4.dp),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            BasicText(
                                cell?.text ?: "", modifier = Modifier.faint(demoOn), maxLines = 1, softWrap = false,
                                style = TextStyle(color = if (cell?.error == true) (if (lightLook) Color(0xFFD93025) else ambText) else GColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
                            )
                        }
                    }
                }
            }
        }
        PicturePeek()
        ExprBox(selected, cells[selected].orEmpty(), (if (demoOn) SHEET_SAMPLE[selected] else null) ?: t("Type a number or a formula", "সংখ্যা বা সূত্র লিখুন"), true, light = lightLook, demo = demoOn && selected in SHEET_SAMPLE) { }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val keyRows = listOf(
                listOf("A", "B", "C", "D", "E", "F", "G", "H"),
                listOf("SUM", "AVG", "MIN", "MAX", "CNT"),
                listOf("IF", "VLOOKUP", ",", "<", ">"),
                listOf("7", "8", "9", "(", ")"),
                listOf("4", "5", "6", "×", "÷"),
                listOf("1", "2", "3", "+", "−"),
            )
            keyRows.forEach { keys ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    keys.forEach { k ->
                        // Light look: names and functions on white, brackets and the four signs soft blue, the rest light grey
                        val soft = WhiteLook.EqSoft
                        val grey = Color(0xFFF4F6FA)
                        if (lightLook) when {
                            k[0].isDigit() -> PadKey(k, GColors.KeyDigit, GColors.Ink, 20) { edit { it + k } }
                            k.length > 1 -> PadKey(k, Color.White, ambText, 13) { edit { it + k + "(" } }
                            k in SheetEngine.COLUMN_NAMES -> PadKey(k, Color.White, ambText, 16) { edit { it + k } }
                            k in listOf("(", ")", "×", "÷", "+", "−") -> PadKey(k, soft, ambText, 18) { edit { it + k } }
                            else -> PadKey(k, grey, GColors.TextPrimary, 18) { edit { it + k } }
                        } else when {
                            k[0].isDigit() -> PadKey(k, GColors.KeyDigit, GColors.Ink, 20) { edit { it + k } }
                            k.length > 1 -> PadKey(k, GColors.SurfaceHigh, ambText, 13) { edit { it + k + "(" } }
                            k == "(" || k == ")" -> PadKey(k, opBg, GColors.TextPrimary, 18) { edit { it + k } }
                            k in SheetEngine.COLUMN_NAMES -> PadKey(k, GColors.SurfaceHigh, ambText, 16) { edit { it + k } }
                            else -> PadKey(k, opBg, ambText, 20) { edit { it + k } }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PadKey("0", GColors.KeyDigit, GColors.Ink, 20) { edit { it + "0" } }
                PadKey(".", GColors.KeyDigit, GColors.Ink, 20) { edit { it + "." } }
                PadKey(":", if (lightLook) Color(0xFFF4F6FA) else opBg, GColors.TextPrimary, 18) { edit { it + ":" } }
                // One key in two halves; here AC clears only the chosen cell, so a whole sheet is never lost by a slip
                SplitClearKey(2f, 38.dp, 10.dp, onClearAll = { edit { "" } }, onBack = { edit { if (it.isEmpty()) it else it.dropLast(1) } }, onClearField = { edit { "" } })
                PadKey("↓", if (lightLook) Color(0xFFF4F6FA) else opBg, if (lightLook) GColors.TextPrimary else ambText, 18) { if (row < SheetEngine.ROWS - 1) row += 1 }
                Key(modifier = Modifier.weight(1.3f), container = if (lightLook) WhiteLook.BlueDeep else GColors.Surface, shape = RoundedCornerShape(10.dp), height = 38.dp, onClick = {
                    val numeric = shown[selected]?.numeric
                    if (numeric != null) onUse(if (numeric.startsWith(TOOL_MINUS)) "($numeric)" else numeric)
                }) {
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).chosen(!lightLook), contentAlignment = Alignment.Center) {
                        KeyLabel(t("Use", "নিন"), 15, FontWeight.Bold, if (lightLook) Color.White else ambText)
                    }
                }
            }
        }
    }
}
