package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.ChipGrid
import com.lantechbd.onemate.engine.EquationSolver
import java.math.BigDecimal

private const val MINUS_SIGN = "−"

/** Names and labels of the four kinds of equations. */
private fun kindTitles() = listOf("ax²+bx+c", "ax³+bx²+…", t("2 unknowns", "২ অজানা"), t("3 unknowns", "৩ অজানা"), t("4 unknowns", "৪ অজানা"))

/** Columns of the coefficient grid for each kind. */
private val KIND_COLUMNS = listOf(3, 4, 3, 4, 5)

/** v0.1.454: the faint sample of each kind, shown while its boxes are empty. */
private val SAMPLES = listOf(
    "1 −5 6", "1 −6 11 −6", "2 1 5 1 −1 1", "1 1 1 6 0 2 5 −4 2 5 −1 27",
    "1 1 1 1 10 2 −1 1 1 7 1 2 −1 1 6 1 1 1 −1 2",
).map { it.split(' ') }

private fun parseField(text: String): BigDecimal? {
    val clean = text.replace(MINUS_SIGN, "-")
    if (clean.isEmpty() || clean == "-" || clean == "." || clean == "-.") return null
    return try { BigDecimal(clean) } catch (e: NumberFormatException) { null }
}

private fun coef(text: String): String = if (parseField(text) == null) "0" else text

/** One term of the written equation: sign, number and unknown (a coefficient of 1 is left out). */
private fun term(text: String, unknown: String, first: Boolean): String {
    val c = coef(text)
    val negative = c.startsWith(MINUS_SIGN)
    val abs = c.removePrefix(MINUS_SIGN)
    val body = if (abs == "1" && unknown.isNotEmpty()) unknown else abs + unknown
    return if (first) (if (negative) MINUS_SIGN + body else body) else (if (negative) " $MINUS_SIGN $body" else " + $body")
}

/** The equation as text, for example "x² − 5x + 6 = 0". */
private fun equationText(kind: Int, v: List<String>): String = when (kind) {
    0 -> term(v[0], "x²", true) + term(v[1], "x", false) + term(v[2], "", false) + " = 0"
    1 -> term(v[0], "x³", true) + term(v[1], "x²", false) + term(v[2], "x", false) + term(v[3], "", false) + " = 0"
    2 -> (0..1).joinToString("     ") { r ->
        term(v[r * 3], "x", true) + term(v[r * 3 + 1], "y", false) + " = " + coef(v[r * 3 + 2])
    }
    3 -> (0..2).joinToString("   ") { r ->
        term(v[r * 4], "x", true) + term(v[r * 4 + 1], "y", false) + term(v[r * 4 + 2], "z", false) + " = " + coef(v[r * 4 + 3])
    }
    else -> (0..3).joinToString("   ") { r ->
        term(v[r * 5], "x", true) + term(v[r * 5 + 1], "y", false) + term(v[r * 5 + 2], "z", false) + term(v[r * 5 + 3], "t", false) + " = " + coef(v[r * 5 + 4])
    }
}

private fun fieldLabels(kind: Int): List<String> = when (kind) {
    0 -> listOf("a", "b", "c")
    1 -> listOf("a", "b", "c", "d")
    2 -> listOf("a1", "b1", "c1", "a2", "b2", "c2")
    3 -> listOf("a1", "b1", "c1", "d1", "a2", "b2", "c2", "d2", "a3", "b3", "c3", "d3")
    else -> (1..4).flatMap { r -> listOf("a$r", "b$r", "c$r", "d$r", "e$r") }
}

/**
 * The Equation tool: pick a kind, type the numbers with the small keypad and read the roots (or the unknowns).
 * Tapping a real answer sends it to the calculator through [onUse]; [onBack] closes the tool.
 */
@Composable
fun EquationScreen(onBack: () -> Unit, onUse: (String) -> Unit) {
    val ambText = GColors.AmberText
    val ring = GColors.TextSecondary.copy(alpha = 0.5f)
    var kind by remember { mutableStateOf(0) }
    var active by remember { mutableStateOf(0) }
    // Twenty text boxes are kept for every kind, so switching kind does not lose what was typed
    val values = remember { List(5) { mutableStateListOf<String>().apply { repeat(20) { add("") } } } }
    val current = values[kind]
    val count = EquationSolver.fieldCount(kind)
    val texts = current.take(count)
    // An empty box shows its sample number; the page then works out the sample, faint, until all numbers are typed
    val demoOn = texts.any { it.isEmpty() }
    val filled = texts.mapIndexed { i, s -> s.ifEmpty { SAMPLES[kind][i] } }
    val numbers = filled.map { parseField(it) }
    val result = if (numbers.all { it != null }) EquationSolver.solve(kind, numbers.map { it!! }) else null
    val opBg = NumPadLook.opBg(Color(0xFF2A2A2A))

    // The result picture: the curve of the polynomial with its real roots marked; systems get a board of the values only
    run {
        val title = t("Equation", "সমীকরণ")
        val data = if (demoOn || result == null || result.rows.isEmpty()) null else {
            val nums = numbers.map { it?.toDouble() ?: 0.0 }
            val roots = result.rows.mapNotNull { r -> r.numeric?.replace(MINUS_SIGN, "-")?.toDoubleOrNull() }
            val figs = if (kind <= 1) listOf<Pair<String, (Boolean) -> List<com.lantechbd.onemate.engine.Shape>?>>(
                t("Graph", "গ্রাফ") to { dark ->
                    val f: (Double) -> Double = { x -> if (kind == 0) (nums[0] * x + nums[1]) * x + nums[2] else ((nums[0] * x + nums[1]) * x + nums[2]) * x + nums[3] }
                    val lo = roots.minOrNull() ?: 0.0
                    val hi = roots.maxOrNull() ?: 0.0
                    val mid = if (kind == 0 && nums[0] != 0.0) -nums[1] / (2 * nums[0]) else (lo + hi) / 2
                    val span = maxOf(hi - lo, Math.abs(mid - lo) * 2, 4.0)
                    com.lantechbd.onemate.engine.MoreScenes.functionGraph(f, mid - span * 0.8, mid + span * 0.8, roots, dark)
                },
            ) else emptyList()
            val shown = fieldLabels(kind).zip(texts).filter { it.second.isNotBlank() }
            ResultData(title, kindTitles().getOrElse(kind) { "" } + ": " + equationText(kind, texts), shown, result.rows.map { it.label to it.text }, null, emptyList(), figs)
        }
        ReportResult(data) { clip ->
            val number = Regex("-?[0-9]+([.,][0-9]+)?").find(clip)?.value?.replace(',', '.')
            if (number != null) current[active] = number.replace("-", MINUS_SIGN)
        }
    }

    fun edit(change: (String) -> String) {
        val text = current[active]
        current[active] = change(text)
    }
    fun digit(d: String) = edit { text ->
        val digits = text.count { it.isDigit() }
        if (digits >= 12) text else if (text == "0" && d != "00") d else if (text.isEmpty() && d == "00") "0" else text + d
    }
    fun dot() = edit { text -> if (text.contains('.')) text else if (text.isEmpty() || text == MINUS_SIGN) "${text}0." else "$text." }
    fun sign() = edit { text -> if (text.startsWith(MINUS_SIGN)) text.removePrefix(MINUS_SIGN) else MINUS_SIGN + text }
    fun back() = edit { text -> text.dropLast(1) }
    val pad = rememberPadSwitch()
    fun next() { if (active < count - 1) active += 1 else pad.open = false }
    fun solveNow() { for (i in 0 until count) if (parseField(current[i]) == null) current[i] = "0" }

    fun pickKind(i: Int) {
        pad.open = false
        kind = i
        active = 0
    }

    val page = rememberChromePage()
    ChromePageHost(page, t("Equation", "সমীকরণ"), header = { onExport ->
        ToolHeader(t("Equation", "সমীকরণ"), onBack, toolHelp("equation"), refIcon = !ChipGrid.hasPicker(kindTitles().size), onExport = onExport, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on)
    }) {
        // The chips move up with the page (v0.1.258)
        ToolChips(kindTitles(), kind, compact = true) { pickKind(it) }

        // The boxes and under them the answer
        Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (demoOn) DemoLine()
            // v0.1.457: the number boxes stand under the note, so the keypad never covers them
            val columns = KIND_COLUMNS[kind]
            val labels = fieldLabels(kind)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (rowStart in 0 until count step columns) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (i in rowStart until minOf(rowStart + columns, count)) {
                            Column(Modifier.weight(1f)) {
                                BasicText(labels[i], style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily), modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
                                val shape = RoundedCornerShape(12.dp)
                                Box(
                                    Modifier.fillMaxWidth().height(if (count > 12) 36.dp else if (count > 6) 42.dp else 52.dp).clip(shape).background(GColors.SurfaceHigh)
                                        .chosen(pad.open && i == active)
                                        .padBox(pad, i == active) { active = i },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(filled[i], modifier = Modifier.faint(current[i].isEmpty()), maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                                }
                            }
                        }
                    }
                }
            }
            BasicText(equationText(kind, filled), modifier = Modifier.faint(demoOn), style = TextStyle(color = GColors.TextSecondary, fontSize = 17.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
            if (result == null) {
                BasicText(t("Type all the numbers", "সব সংখ্যা লিখুন"), style = TextStyle(color = GColors.TextSecondary, fontSize = 15.sp, fontFamily = InterFamily))
            } else {
                val big = if (result.rows.size <= 2) 56 else if (result.rows.size == 3) 44 else 34
                result.rows.forEach { row ->
                    val numeric = row.numeric
                    Row(
                        Modifier.fillMaxWidth().faint(demoOn).then(
                            if (numeric != null && !demoOn) Modifier.clickable { onUse(if (numeric.startsWith(MINUS_SIGN)) "($numeric)" else numeric) } else Modifier,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(row.label, style = TextStyle(color = GColors.TextSecondary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            // Long answers (complex roots) get a smaller size and may use two lines, so nothing is cut off
                            val size = if (row.text.length > 22) big * 0.38f else if (row.text.length > 16) big * 0.5f else if (row.text.length > 10) big * 0.7f else big.toFloat()
                            BasicText(row.text, maxLines = 2, style = TextStyle(color = GColors.TextPrimary, fontSize = size.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        }
                    }
                }
                val note = result.note
                if (note != null) BasicText(note, modifier = Modifier.faint(demoOn), style = TextStyle(color = ambText, fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                if (!demoOn && result.rows.any { it.numeric != null }) {
                    BasicText(t("Tap an answer to use it in the calculator", "উত্তরে ট্যাপ করলে ক্যালকুলেটরে বসবে"), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                }
            }
        }

        PicturePeek()
        // v0.1.457: the keys come from the bottom edge when a box is tapped
        PadDock(pad) { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val rows = listOf(listOf("7", "8", "9"), listOf("4", "5", "6"), listOf("1", "2", "3"), listOf("0", ".", "00"))
            rows.forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { k ->
                        EqKey(k, NumPadLook.digitBg(), NumPadLook.digitInk(), 24) { if (k == ".") dot() else digit(k) }
                    }
                    when (r) {
                        0 -> SplitClearKey(1f, 50.dp, 12.dp, onClearAll = { for (i in current.indices) current[i] = "" }, onBack = { back() }, onClearField = { edit { "" } })
                        1 -> EqKey("±", opBg, NumPadLook.signInk(), 24) { sign() }
                        2 -> EqKey(if (active == count - 1) t("Done", "শেষ") else t("Next", "পরের"), NumPadLook.nextBg(opBg), NumPadLook.nextInk(ambText), 16) { next() }
                        else -> Key(modifier = Modifier.weight(1f), container = if (WhiteLook.on) WhiteLook.Num else GColors.Surface, shape = RoundedCornerShape(12.dp), height = 50.dp, onClick = { solveNow(); pad.open = false }) {
                            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).chosen(true), contentAlignment = Alignment.Center) {
                                KeyLabel(t("Solve", "সমাধান"), 16, FontWeight.Bold, NumPadLook.doneInk())
                            }
                        }
                    }
                }
            }
        } }
    }
}

@Composable
private fun RowScope.EqKey(label: String, container: Color, color: Color, size: Int, onClick: () -> Unit) {
    Key(modifier = Modifier.weight(1f), container = container, shape = RoundedCornerShape(12.dp), height = 50.dp, onClick = onClick) {
        KeyLabel(label, size, FontWeight.Medium, color)
    }
}
