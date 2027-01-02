package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.ChipGrid
import com.lantechbd.onemate.engine.CalcException
import com.lantechbd.onemate.engine.EqResult
import com.lantechbd.onemate.engine.Evaluator
import com.lantechbd.onemate.engine.FunctionTools
import com.lantechbd.onemate.engine.Sci
import com.lantechbd.onemate.engine.TableRow
import com.lantechbd.onemate.engine.ToolFmt
import com.lantechbd.onemate.engine.toExpressionText
import java.math.BigDecimal
import java.math.MathContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Kinds of the function tool, in the order of the chips. */
private const val K_SUM = 0
private const val K_PRODUCT = 1
private const val K_INTEGRAL = 2
private const val K_DERIVATIVE = 3
private const val K_SOLVE = 4
private const val K_CALC = 5
private const val K_TABLE = 6
private const val K_VERIFY = 7

/** Number of the kind that opens from the launcher key with this name. */
internal fun functionKindOf(tool: String): Int = when (tool) {
    "solve" -> K_SOLVE
    "table" -> K_TABLE
    "verify" -> K_VERIFY
    else -> K_SUM
}

private fun functionKindTitles() = listOf("Σ", "Π", "∫", "d/dx", "SOLVE", "CALC", "TABLE", "VERIFY")

/** The order in which the variables of CALC are offered. */
private val VARIABLE_ORDER = listOf("X", "Y", "A", "B", "D", "F")

/** The memory variables that an expression uses. */
private fun variablesIn(text: String): List<String> {
    val found = LinkedHashSet<String>()
    var i = 0
    while (i < text.length) {
        val name = Sci.matchName(text, i)
        if (name != null) {
            if (name in Sci.VARIABLES) found.add(name)
            i += name.length
        } else {
            i++
        }
    }
    return VARIABLE_ORDER.filter { it in found }
}

private fun functionFieldLabels(kind: Int, vars: List<String>): List<String> = when (kind) {
    K_SUM, K_PRODUCT -> listOf(t("Expression f(X)", "রাশি f(X)"), t("From X =", "X শুরু"), t("To X =", "X শেষ"))
    K_INTEGRAL -> listOf("f(X)", t("Lower limit", "নিচের সীমা"), t("Upper limit", "উপরের সীমা"))
    K_DERIVATIVE -> listOf("f(X)", t("At X =", "X এর মান"))
    K_SOLVE -> listOf(t("Equation: f(X) or left = right", "সমীকরণ: f(X) বা বাম = ডান"), t("Guess for X", "X এর আন্দাজ"))
    K_CALC -> listOf(t("Expression", "রাশি")) + vars.map { "$it =" }
    K_VERIFY -> listOf(t("Left = Right, or use < > ≤ ≥ ≠", "বাম = ডান, বা < > ≤ ≥ ≠ ব্যবহার করুন"))
    else -> listOf("f(X)", "g(X) " + t("(optional)", "(ঐচ্ছিক)"), t("Start", "শুরু"), t("End", "শেষ"), t("Step", "ধাপ"))
}

private fun defaults(kind: Int): List<String> = when (kind) {
    K_SUM, K_PRODUCT -> listOf("", "1", "10")
    K_INTEGRAL -> listOf("", "0", "1")
    K_DERIVATIVE, K_SOLVE -> listOf("", "0")
    K_VERIFY -> listOf("")
    K_CALC -> emptyList()
    else -> listOf("", "", "0", "10", "1")
}

/** v0.1.454: the faint sample of each kind while its first box is empty (the other boxes of the sample only where they are empty too). */
private fun fnSample(kind: Int): List<String> = when (kind) {
    K_SUM -> listOf("X²", "1", "10")
    K_PRODUCT -> listOf("X", "1", "5")
    K_INTEGRAL -> listOf("X²", "0", "1")
    K_DERIVATIVE -> listOf("X²+3×X", "2")
    K_SOLVE -> listOf("X²−5×X+6=0", "0")
    K_VERIFY -> listOf("2+3×4=14")
    K_CALC -> listOf("X²+2×X", "3")
    else -> listOf("X²", "2×X+1", "0", "10", "1")
}

/** Which boxes stand side by side in one line. */
private fun groups(kind: Int, count: Int): List<List<Int>> = when (kind) {
    K_SUM, K_PRODUCT, K_INTEGRAL -> listOf(listOf(0), listOf(1, 2))
    K_TABLE -> listOf(listOf(0), listOf(1), listOf(2, 3, 4))
    K_CALC -> listOf(listOf(0)) + (1 until count).chunked(3)
    else -> (0 until count).map { listOf(it) }
}

/** What the result tab shows: a heading, the answer lines or a table, and a note or a problem. */
private class FnOutcome(val heading: String, val result: EqResult?, val table: List<TableRow>?, val hasG: Boolean, val note: String?)

private fun diff(left: (Double) -> Double, right: (Double) -> Double): (Double) -> Double = { x -> left(x) - right(x) }

/** Runs the chosen tool on the typed texts. Runs off the main thread. */
private fun compute(
    kind: Int, texts: List<String>, vars: List<String>, angle: Int, ans: BigDecimal?, memory: Map<String, BigDecimal>,
): FnOutcome {
    val deg = angle == 0
    val grad = angle == 2
    fun ev(expr: String, x: BigDecimal?): BigDecimal {
        val scope = if (x == null) memory else memory + ("X" to x)
        return Evaluator.evaluate(ExprEdit.closed(expr), deg, ans, grad, scope)
    }
    fun num(text: String): BigDecimal = ev(text, null)
    fun fb(expr: String): (BigDecimal) -> BigDecimal = { x -> ev(expr, x) }
    fun fd(expr: String): (Double) -> Double = { x -> ev(expr, BigDecimal(x, MathContext(17))).toDouble() }
    return try {
        when (kind) {
            K_SUM, K_PRODUCT -> {
                val sym = if (kind == K_SUM) "Σ" else "Π"
                val r = FunctionTools.series(kind == K_SUM, fb(texts[0]), num(texts[1]), num(texts[2]))
                FnOutcome("$sym  X = ${texts[1]} → ${texts[2]}\n${texts[0]}", r, null, false, r.note)
            }
            K_INTEGRAL -> {
                val r = FunctionTools.integral(fd(texts[0]), num(texts[1]).toDouble(), num(texts[2]).toDouble())
                FnOutcome("∫ ${texts[0]} dX\n${texts[1]} → ${texts[2]}", r, null, false, r.note)
            }
            K_DERIVATIVE -> {
                val r = FunctionTools.derivative(fd(texts[0]), num(texts[1]).toDouble())
                FnOutcome("d/dX ${texts[0]}\nX = ${texts[1]}", r, null, false, r.note)
            }
            K_SOLVE -> {
                val eq = texts[0]
                val f: (Double) -> Double = if (eq.contains('=')) {
                    val left = eq.substringBefore('=')
                    val right = eq.substringAfter('=')
                    if (left.isEmpty() || right.isEmpty()) throw CalcException("Empty")
                    diff(fd(left), fd(right))
                } else {
                    fd(eq)
                }
                val r = FunctionTools.solve(f, num(texts[1]).toDouble())
                FnOutcome(eq, r, null, false, r.note)
            }
            K_VERIFY -> {
                val eq = texts[0]
                val at = eq.indexOfFirst { it in "=≠<>≤≥" }
                if (at < 0) throw CalcException("Empty")
                val sign = eq[at]
                val leftText = eq.substring(0, at)
                val rightText = eq.substring(at + 1)
                if (leftText.isEmpty() || rightText.isEmpty()) throw CalcException("Empty")
                val left = ev(leftText, null)
                val right = ev(rightText, null)
                // Equal when the two sides agree to about 12 digits
                val gap = left.subtract(right).abs()
                val size = left.abs().max(right.abs()).max(BigDecimal.ONE)
                val same = gap.compareTo(size.multiply(BigDecimal("1e-12"))) <= 0
                val less = !same && left < right
                val truth = when (sign) {
                    '=' -> same
                    '≠' -> !same
                    '<' -> less
                    '>' -> !same && !less
                    '≤' -> same || less
                    else -> same || !less
                }
                val rows = listOf(
                    ToolFmt.note(t("The statement is", "বক্তব্যটি"), if (truth) t("TRUE", "সত্য") else t("FALSE", "মিথ্যা")),
                    ToolFmt.row(t("Left", "বাম"), left), ToolFmt.row(t("Right", "ডান"), right),
                )
                FnOutcome(eq, EqResult(rows, null), null, false, null)
            }
            K_CALC -> {
                val values = HashMap<String, BigDecimal>(memory)
                vars.forEachIndexed { i, name ->
                    val s = texts[1 + i]
                    if (s.isNotEmpty()) values[name] = num(s)
                }
                val v = Evaluator.evaluate(ExprEdit.closed(texts[0]), deg, ans, grad, values)
                FnOutcome(texts[0], EqResult(listOf(ToolFmt.row("=", v)), null), null, false, null)
            }
            else -> {
                if (texts[0].isEmpty()) throw CalcException("Empty")
                val g = if (texts[1].isEmpty()) null else fb(texts[1])
                val (rows, note) = FunctionTools.table(fb(texts[0]), g, num(texts[2]), num(texts[3]), num(texts[4]))
                FnOutcome("f(X) = ${texts[0]}" + (if (g != null) "\ng(X) = ${texts[1]}" else ""), null, rows, g != null, note)
            }
        }
    } catch (e: CalcException) {
        FnOutcome("", null, null, false, e.message ?: "Math error")
    } catch (e: ArithmeticException) {
        FnOutcome("", null, null, false, "Math error")
    }
}

/** A problem as a short sentence for the person. */
private fun functionProblemText(raw: String): String = when {
    raw == "Empty" || raw == "Unexpected end" -> t("Fill in all the boxes", "সব ঘর পূরণ করুন")
    raw == "Math error" || raw == "Divide by zero" -> t("Math error", "গণনার ভুল")
    raw.startsWith("Unexpected") || raw.startsWith("Missing") || raw.startsWith("Bad") -> t("Check the expression", "রাশিটি দেখে নিন")
    raw == "The limits must be whole numbers" -> t("The limits must be whole numbers", "সীমা পূর্ণসংখ্যা হতে হবে")
    raw == "Cannot solve this equation" -> t("Could not find a solution. Try another guess.", "সমাধান পাওয়া গেল না। অন্য আন্দাজ দিন।")
    else -> raw
}

/**
 * The function tool: Σ, Π, ∫, d/dx, SOLVE, CALC and TABLE for an expression of X. The Input tab has the boxes and a
 * keypad; the Result tab has the whole screen for the answer. Tapping an answer sends it to the calculator through
 * [onUse]; [onBack] closes the tool.
 */
@Composable
fun FunctionScreen(
    startKind: Int, angle: Int, ans: BigDecimal?, memory: Map<String, BigDecimal>,
    onBack: () -> Unit, onUse: (String) -> Unit,
) {
    val ambText = GColors.AmberText
    var kind by remember { mutableStateOf(startKind) }
    var tab by remember { mutableStateOf(0) }
    var active by remember { mutableStateOf(0) }
    // Seven boxes are kept for every kind, so switching kind does not lose what was typed
    val values = remember {
        List(8) { k ->
            mutableStateListOf<String>().apply {
                repeat(7) { add("") }
                defaults(k).forEachIndexed { i, d -> set(i, d) }
            }
        }
    }
    val current = values[kind]
    val sample = fnSample(kind)
    // v0.1.454: until an expression is typed the page works with its sample, faint
    val demoOn = current[0].isEmpty()
    val vars = if (kind == K_CALC) variablesIn(current[0].ifEmpty { sample[0] }) else emptyList()
    val labels = functionFieldLabels(kind, vars)
    if (active >= labels.size) active = 0

    // An empty limit, guess or step counts as its sample; an empty variable keeps the value of the calculator, an empty g(X) is left out
    fun ghost(i: Int): String = if (demoOn) sample.getOrElse(i) { "" } else if (i == 0 || kind == K_CALC || (kind == K_TABLE && i == 1)) "" else sample.getOrElse(i) { "" }
    var running by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<FnOutcome?>(null) }
    val key = kind.toString() + "|" + current.joinToString("\u0001")
    LaunchedEffect(tab, key) {
        if (tab == 1 || demoOn) {
            running = true
            outcome = null
            val texts = current.mapIndexed { i, s -> s.ifEmpty { ghost(i) } }
            outcome = withContext(Dispatchers.Default) { compute(kind, texts, vars, angle, ans, memory) }
            running = false
        }
    }

    // The result picture: a board with the typed expressions and the answers
    run {
        val o = outcome
        val rows = o?.result?.rows.orEmpty()
        val data = if (demoOn || tab != 1 || running || o == null || rows.isEmpty()) null else ResultData(
            t("Function tools", "ফাংশন টুল"), functionKindTitles().getOrElse(kind) { "" },
            labels.zip(current.take(labels.size)).filter { it.second.isNotBlank() },
            rows.map { it.label to it.text },
        )
        ReportResult(data)
    }

    val pad = rememberPadSwitch()
    fun edit(change: (String) -> String) {
        current[active] = change(current[active])
    }

    val page = rememberChromePage()
    ChromePageHost(page, t("Function tools", "ফাংশন টুল"), header = { onExport ->
        ToolHeader(t("Function tools", "ফাংশন টুল"), onBack, toolHelp("function"), refIcon = !ChipGrid.hasPicker(functionKindTitles().size), onExport = onExport, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on)
    }) {
        // The chips move up with the page (v0.1.258)
        ToolChips(functionKindTitles(), kind, compact = true) { kind = it; active = 0; tab = 0 }
        ToolTabs(listOf(t("Input", "ইনপুট"), t("Result", "ফল")), tab) { tab = it }

        if (tab == 0) {
            Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                groups(kind, labels.size).forEach { group ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        group.forEach { i ->
                            val hint = when {
                                demoOn -> ghost(i)
                                kind == K_CALC && i > 0 -> ToolFmt.text(memory[vars[i - 1]] ?: BigDecimal.ZERO)
                                kind == K_TABLE && i == 1 -> t("may stay empty", "না দিলেও চলে")
                                else -> ghost(i)
                            }
                            ExprBox(labels[i], current[i], hint, pad.open && i == active, Modifier.weight(1f).keypadTouch(), demo = demoOn && (i == 0 || group.size == 1)) { active = i; pad.open = true }
                        }
                    }
                }
                val help = when (kind) {
                    K_SUM -> t("Adds f(X) for X = from, from+1, … to", "X এর প্রতিটি পূর্ণসংখ্যা মানের f(X) যোগ করে")
                    K_PRODUCT -> t("Multiplies f(X) for X = from, from+1, … to", "X এর প্রতিটি পূর্ণসংখ্যা মানের f(X) গুণ করে")
                    K_INTEGRAL -> t("Definite integral, to about 10 digits", "নির্দিষ্ট ইন্টিগ্রাল, প্রায় ১০ অঙ্ক পর্যন্ত")
                    K_DERIVATIVE -> t("Slope of f at the point X", "X বিন্দুতে f এর ঢাল")
                    K_SOLVE -> t("Finds X that makes the two sides equal (use the = key)", "যে X দিলে দুই পাশ সমান হয় সেটা খোঁজে (= চাপুন)")
                    K_VERIFY -> t("Says whether the statement is true: use = ≠ < > ≤ ≥ between two values", "দুই মানের মাঝে = ≠ < > ≤ ≥ দিয়ে বললে সত্য না মিথ্যা বলে দেয়")
                    K_CALC -> t("A blank variable uses the value stored in the calculator", "খালি ভ্যারিয়েবল হলে ক্যালকুলেটরে জমানো মান ধরা হয়")
                    else -> t("A table of values; the second function is optional", "মানের তালিকা; দ্বিতীয় ফাংশন না দিলেও চলে")
                }
                BasicText(help, modifier = Modifier.padding(start = 4.dp, top = 4.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                if (angle != 1) {
                    val unit = if (angle == 0) t("degrees", "ডিগ্রি") else t("grads", "গ্রেড")
                    BasicText(t("Angles are in $unit (as in the calculator)", "কোণ $unit এককে (ক্যালকুলেটরের মতো)"), modifier = Modifier.padding(start = 4.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                }
                // The answer of the sample, so the page shows what it does before anything is typed
                val o = outcome
                if (demoOn && o != null) {
                    DemoLine(t("The faint text is a sample. Type your own expression.", "আবছা লেখাটি নমুনা। নিজের রাশি লিখুন।"))
                    Column(Modifier.fillMaxWidth().faint(true)) {
                        o.result?.rows?.take(3)?.forEach { row -> ToolResultLine(row, { }) }
                        o.table?.let { TableView(it.take(4), o.hasG) { } }
                    }
                }
            }
            PicturePeek()
            PadDock(pad) { ExprPad(
                onKey = { k -> edit { ExprEdit.key(it, k) } },
                onBack = { edit { ExprEdit.back(it) } },
                onClear = { edit { "" } },
                onClearAll = { for (i in current.indices) current[i] = "" },
                onDone = { pad.open = false; tab = 1 },
                doneLabel = "=",
                allowEquals = kind == K_SOLVE,
                extraVariables = if (kind == K_CALC) listOf("Y", "A", "B", "D", "F") else if (kind == K_VERIFY) listOf("=", "≠", "<", ">", "≤", "≥") else emptyList(),
            ) }
        } else {
            if (demoOn) DemoLine(t("The answer of the sample. Type your own on the Input tab.", "এটি নমুনার ফল। \"ইনপুট\" ঘরে নিজেরটা লিখুন।"))
            Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page).faint(demoOn), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val o = outcome
                val use: (String) -> Unit = { if (!demoOn) onUse(it) }
                if (running || o == null) {
                    BasicText("…", style = TextStyle(color = GColors.TextSecondary, fontSize = 28.sp, fontFamily = InterFamily))
                } else {
                    if (o.heading.isNotEmpty()) {
                        BasicText(o.heading, style = TextStyle(color = GColors.TextSecondary, fontSize = 16.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily), modifier = Modifier.padding(bottom = 6.dp))
                    }
                    val result = o.result
                    if (result != null) {
                        val big = result.rows.size <= 1
                        result.rows.forEach { row -> ToolResultLine(row, use, big = big) }
                    }
                    val note = o.note
                    if (note != null) {
                        val isProblem = result == null || result.rows.isEmpty()
                        BasicText(
                            if (isProblem) functionProblemText(note) else note,
                            style = TextStyle(color = if (isProblem) ambText else GColors.TextSecondary, fontSize = if (isProblem) 18.sp else 14.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    val table = o.table
                    if (table != null && table.isNotEmpty()) TableView(table, o.hasG, use)
                    if (!demoOn && (result != null && result.rows.any { it.numeric != null } || table != null && table.isNotEmpty())) {
                        BasicText(t("Tap an answer to use it in the calculator", "উত্তরে ট্যাপ করলে ক্যালকুলেটরে বসবে"), modifier = Modifier.padding(top = 8.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                    }
                }
            }
            PicturePeek()
        }
    }
}

/** The table of X, f(X) and g(X); a tap on a number sends it to the calculator. */
@Composable
private fun TableView(rows: List<TableRow>, hasG: Boolean, onUse: (String) -> Unit) {
    val head = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp)) {
        BasicText("X", modifier = Modifier.weight(1f), style = head)
        BasicText("f(X)", modifier = Modifier.weight(1f), style = head)
        if (hasG) BasicText("g(X)", modifier = Modifier.weight(1f), style = head)
    }
    rows.forEach { row ->
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            TableCell(row.x, Modifier.weight(1f), onUse)
            TableCell(row.f, Modifier.weight(1f), onUse)
            if (hasG) TableCell(row.g, Modifier.weight(1f), onUse)
        }
    }
}

@Composable
private fun TableCell(value: BigDecimal?, modifier: Modifier, onUse: (String) -> Unit) {
    val text = if (value == null) "—" else ToolFmt.text(value)
    val click = if (value == null) modifier else modifier.clickable {
        val numeric = ToolFmt.clean(value).toExpressionText()
        onUse(if (numeric.startsWith(TOOL_MINUS)) "($numeric)" else numeric)
    }
    Box(click, contentAlignment = Alignment.CenterStart) {
        BasicText(text, maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
    }
}
