package com.lantechbd.onemate.ui

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.DisplayTuning
import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcReducer
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.engine.DisplayFmt
import com.lantechbd.onemate.engine.NumberFormat
import com.lantechbd.onemate.engine.StatMemory
import com.lantechbd.onemate.engine.toExpressionText
import com.lantechbd.onemate.engine.Sci

/**
 * One key of the function panel. [alt] is the inverse shown in the corner; INV or a long press runs [altAction].
 * Constants show their value on a long press ([info]).
 */
internal class SciKey(
    val label: String,
    val action: CalcAction,
    val alt: String? = null,
    val altAction: CalcAction? = null,
    val info: String? = null,
    /** For toggle keys (STO, ENG): true while the key is switched on, so it is drawn amber. */
    val isOn: ((CalcState) -> Boolean)? = null,
    /** For the launcher keys of the Tools page: the name of the tool that opens. */
    val tool: String? = null,
    /** Small line icon drawn before the label (the tool keys of the compact keypad). */
    val icon: List<String>? = null,
    /** Relative width of the key in its row (the launcher keys are wider). */
    val span: Float = 1f,
    /** A label that follows the state (for example "Fix 2"); null means the fixed [label]. */
    val dynLabel: ((CalcState) -> String)? = null,
    /** Statistics keys: the name of the value they read from the data of the Statistics tool. */
    val stat: String? = null,
)

private const val INV = "⁻¹"

private fun fn(name: String) = CalcAction.Func(name)
private fun co(name: String) = CalcAction.Const(name)
private fun bin(token: String) = CalcAction.Binary(token)
private fun post(token: String) = CalcAction.Postfix(token)

/** e to the power (e^) and ten to the power (10^): constant, power sign and an open bracket. */
private val eToPower = CalcAction.Seq(listOf(co("e"), bin("^"), CalcAction.OpenBracket))
private val tenToPower = CalcAction.Seq(listOf(co("10"), bin("^"), CalcAction.OpenBracket))

private fun vari(name: String) = SciKey(name, CalcAction.Variable(name))

/** Two to the power: constant, power sign and an open bracket. */
private val twoToPower = CalcAction.Seq(listOf(co("2"), bin("^"), CalcAction.OpenBracket))

private fun constant(name: String, label: String = name) = SciKey(label, co(name), info = Sci.constantInfo(name))

private val pageFunctions = listOf(
    listOf(
        SciKey("sin", fn("sin"), "sin$INV", fn("sin$INV")),
        SciKey("cos", fn("cos"), "cos$INV", fn("cos$INV")),
        SciKey("tan", fn("tan"), "tan$INV", fn("tan$INV")),
        SciKey("π", co("π")),
        SciKey("e", co("e")),
    ),
    listOf(
        SciKey("ln", fn("ln"), "eˣ", eToPower),
        SciKey("log", fn("log"), "10ˣ", tenToPower),
        SciKey("√", fn("√"), "∛", fn("∛")),
        SciKey("x²", post("²")),
        SciKey("xʸ", bin("^"), "ʸ√", bin("ʸ√")),
    ),
    listOf(
        SciKey("n!", post("!")),
        SciKey("1/x", post("⁻¹")),
        SciKey("|x|", fn("abs")),
        SciKey("EXP", CalcAction.Exp),
        SciKey("Ans", co("Ans")),
    ),
)

private val pageMore = listOf(
    listOf(
        SciKey("sinh", fn("sinh"), "sinh$INV", fn("sinh$INV")),
        SciKey("cosh", fn("cosh"), "cosh$INV", fn("cosh$INV")),
        SciKey("tanh", fn("tanh"), "tanh$INV", fn("tanh$INV")),
        SciKey("nPr", bin("P")),
        SciKey("nCr", bin("C")),
    ),
    listOf(
        SciKey("10ˣ", tenToPower),
        SciKey("eˣ", eToPower),
        SciKey("∛", fn("∛")),
        SciKey("ʸ√", bin("ʸ√")),
        SciKey("mod", bin("mod")),
    ),
    listOf(
        SciKey("Rand", CalcAction.Rand),
        SciKey("DMS", fn("dms")),
        SciKey("x³", post("³")),
        SciKey("⌊x⌋", fn("floor")),
        SciKey("⌈x⌉", fn("ceil")),
    ),
)

private fun constantAlt(name: String, alt: String) = SciKey(name, co(name), alt, co(alt), info = Sci.constantInfo(name))

/** Constants page: 15 keys, and with INV 15 more (the keys show the other name in amber). */
/** The constant h-bar as a key of its own. */
private val hBar = SciKey("ħ", co("ħ"), info = Sci.constantInfo("ħ"))

private val pageConstants = listOf(
    listOf(constantAlt("g", "Fd"), constantAlt("c", "mn"), constantAlt("h", "ħ"), constantAlt("G", "a₀"), constantAlt("q", "rₑ")),
    listOf(constantAlt("NA", "u"), constantAlt("kB", "μB"), constantAlt("R", "μN"), constantAlt("ε₀", "α"), constantAlt("μ₀", "R∞")),
    listOf(constantAlt("me", "mμ"), constantAlt("mp", "Vm"), constantAlt("σ", "Z₀"), constantAlt("atm", "Φ₀"), constantAlt("T₀", "G₀")),
)

/** Second page of constants: the remaining physical constants of the list. */
private val pageConstants2 = listOf(
    listOf(constantAlt("λc", "λcp"), constantAlt("λcn", "γp"), constantAlt("μp", "μe"), constantAlt("μn", "μμ"), constantAlt("c₁", "c₂")),
    listOf(constantAlt("ke", "bW"), constantAlt("Rk", "Kj"), SciKey("Mu", co("Mu"), info = Sci.constantInfo("Mu")), null, null),
    listOf(null, null, null, null, null),
)

private val pageExtra = listOf(
    listOf(
        SciKey("sec", fn("sec"), "sec$INV", fn("sec$INV")),
        SciKey("csc", fn("csc"), "csc$INV", fn("csc$INV")),
        SciKey("cot", fn("cot"), "cot$INV", fn("cot$INV")),
        SciKey("logb", bin("logb")),
        SciKey("2ˣ", twoToPower),
    ),
    listOf(
        SciKey("GCD", bin("gcd")),
        SciKey("LCM", bin("lcm")),
        SciKey("RanInt", bin("ranint")),
        SciKey("Pol r", bin("Polr"), "Pol θ", bin("Polθ")),
        SciKey("Rec x", bin("Recx"), "Rec y", bin("Recy")),
    ),
    listOf(
        SciKey("°", post("°")),
        SciKey("′", post("′")),
        SciKey("″", post("″")),
        SciKey("ENG", CalcAction.ToggleEng, isOn = { it.eng }),
        SciKey("a b/c", bin("⁄"), "⇄ d/c", CalcAction.ToggleMixed),
    ),
)

private val pageVariables = listOf(
    listOf(
        SciKey("STO", CalcAction.StoreArm, isOn = { it.storeArmed }),
        vari("A"), vari("B"), vari("D"), vari("F"),
    ),
    listOf(vari("X"), vari("Y"), SciKey("Clr", CalcAction.ClearVars), SciKey("ƒ1", fn("ƒ1")), SciKey("ƒ2", fn("ƒ2"))),
    listOf(SciKey("ƒ3", fn("ƒ3")), SciKey("ƒ4", fn("ƒ4")), SciKey("ƒ5", fn("ƒ5")), SciKey("ƒ6", fn("ƒ6")), SciKey("ƒ7", fn("ƒ7"))),
)

/** Line icons (24 x 24 grid) that tell the tool keys apart; tools that are clear from their label have none. */
internal val TOOL_ICONS: Map<String, List<String>> = mapOf(
    "equation" to listOf("M5 9h14M5 15h14"),
    "stats" to listOf("M5 20v-8M12 20V5M19 20v-11"),
    "matrix" to listOf("M8 4H5v16h3M16 4h3v16h-3", "M10 9h.01M14 9h.01M10 15h.01M14 15h.01"),
    "vector" to listOf("M5 19L19 5M10 5h9v9"),
    "complex" to listOf("M12 5v.01M12 9v11M9 20h6"),
    "solve" to listOf("M4 8h9M4 14h9M16 7l4 8M20 7l-4 8"),
    "basen" to listOf("M8 7l-4 5 4 5M16 7l4 5-4 5"),
    "distribution" to listOf("M3 19c4 0 4-14 9-14s5 14 9 14M3 19h18"),
    "convert" to listOf("M7 8h12l-3-3M17 16H5l3 3"),
    "verify" to listOf("M5 12l5 5 9-10"),
    "sheet" to listOf("M4 5h16v14H4zM4 11h16M10 5v14"),
    "qr" to listOf("M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h2v2h-2zM18 18h2v2h-2z"),
    "graph" to listOf("M4 4v16h16M7 15l4-5 3 3 5-7"),
    "cas" to listOf("M6 6l12 12M18 6L6 18"),
    "finance" to listOf("M12 3v18M16 7.5c0-1.5-1.8-2.5-4-2.5s-4 1-4 2.5 1.8 2.5 4 2.5 4 1 4 2.5-1.8 2.5-4 2.5-4-1-4-2.5"),
    "geometry" to listOf("M12 4l8 15H4z"),
    "date" to listOf("M5 6h14v14H5zM5 10h14M9 3v4M15 3v4"),
    "program" to listOf("M4 5h16v14H4zM8 10l2 2-2 2M13 14h3"),
    "eng" to listOf("M12 9a3 3 0 1 0 0.01 0M12 3v3M12 18v3M3 12h3M18 12h3M5.6 5.6l2.1 2.1M16.3 16.3l2.1 2.1M18.4 5.6l-2.1 2.1M7.7 16.3l-2.1 2.1"),
    "periodic" to listOf("M4 5h4v4H4zM10 5h4v4h-4zM16 5h4v4h-4zM4 11h4v4H4zM10 11h4v4h-4z"),
    "formulas" to listOf("M9 4c-2 0-3 1-3 3v10c0 2-1 3-3 3M5 11h5M13 11l6 7M19 11l-6 7"),
    "physics" to listOf("M12 3c3 3 3 15 0 18M3 12c3-3 15-3 18 0M12 12h.01"),
    "chem" to listOf("M9 3h6M10 3v6l-5 9a2 2 0 0 0 2 3h10a2 2 0 0 0 2-3l-5-9V3"),
    "currency" to listOf("M12 4a8 8 0 1 0 0.01 0M12 8v8"),
    "notebook" to listOf("M6 3h12v18H6zM9 8h6M9 12h6"),
    "manual" to listOf("M4 5c3-1 6-1 8 1 2-2 5-2 8-1v13c-3-1-6-1-8 1-2-2-5-2-8-1zM12 6v13"),
    "calculus" to listOf("M10 3c-2 0-2 1-2 3v12c0 2 0 3-2 3M13 9h7M13 15h7"),
    "table" to listOf("M4 5h16v14H4zM4 10h16M4 15h16M10 5v14M15 5v14"),
    "number" to listOf("M8 4l-2 16M17 4l-2 16M4 9h16M3 15h16"),
    "inequality" to listOf("M18 6L6 11l12 5M6 19h12"),
    "quartic" to listOf("M3 17c3 0 3-12 6-12s3 12 6 12 3-6 6-6"),
    "statsplus" to listOf("M4 20v-7M10 20V8M16 20v-9M19 3v6M16 6h6"),
    "poly" to listOf("M3 18c3 0 4-12 8-12s4 12 10 12"),
    "numth" to listOf("M6 6h.01M12 6h.01M18 6h.01M6 12h.01M12 12h.01M18 12h.01M6 18h.01M12 18h.01M18 18h.01"),
    "funcs" to listOf("M14 4c-3 0-4 1-4 4v12M7 11h8"),
    "scan" to Icons.Camera,
)

private fun launcher(label: String, tool: String, span: Float) = SciKey(label, CalcAction.Seq(emptyList()), tool = tool, span = span, icon = TOOL_ICONS[tool])

/** Page of tools that open their own screen. */
private val pageTools = listOf(
    listOf(launcher("Equation", "equation", 1.25f), launcher("Statistics", "stats", 1.25f), launcher("Matrix", "matrix", 1.25f), launcher("Vector", "vector", 1.25f)),
    listOf(launcher("Complex", "complex", 1.25f), launcher("Σ ∫ d/dx", "calculus", 1.25f), launcher("Solve", "solve", 1.25f), launcher("Table", "table", 1.25f)),
    listOf(launcher("Base-N", "basen", 1.25f), launcher("Distrib.", "distribution", 1.25f), launcher("Number", "number", 1.25f), launcher("Inequality", "inequality", 1.25f)),
)

/** Second page of tools: conversion, quartic, verify, sheet, QR, graph, algebra, finance, statistics, geometry, date, program. */
private val pageTools2 = listOf(
    listOf(launcher("ax⁴+…", "quartic", 1.25f), launcher("Verify", "verify", 1.25f), launcher("Sheet", "sheet", 1.25f)),
    listOf(launcher("QR code", "qr", 1.25f), launcher("Graph", "graph", 1.25f), launcher("Algebra", "cas", 1.25f), launcher("Finance", "finance", 1.25f)),
    listOf(launcher("Stats+", "statsplus", 1.25f), launcher("Geometry", "geometry", 1.25f), launcher("Date", "date", 1.25f), launcher("Program", "program", 1.25f)),
)

/** Third page of tools: equations of high degree, number theory, engineering, my functions, and the reference tools (periodic table, formulas, chemistry, currency, notebook, manual). */
private val pageTools3 = listOf(
    listOf(launcher("Poly 2–8", "poly", 1.25f), launcher("Number", "numth", 1.25f), launcher("ƒ Define", "funcs", 1.25f)),
    listOf(launcher("Periodic", "periodic", 1.25f), launcher("Chemistry", "chem", 1.25f)),
    listOf(launcher("Currency", "currency", 1.25f), launcher("Notebook", "notebook", 1.25f), launcher("Scan/Draw", "scan", 1.25f)),
)

/** Short explanation shown by a long press on the keys of the helper pages. */
private fun siKey(prefix: Char, name: String, power: String) = SciKey(prefix.toString(), CalcAction.Si(prefix), info = "$prefix = $name ($power)")

/** Helpers: quotient and remainder, PreAns, CALC and SOLVE, the equals sign, complex numbers and the style of the results. */
private val pageHelpers = listOf(
    listOf(
        SciKey("÷R", bin("÷ʀ"), info = "17 ÷R 5 = 3 R 2"),
        SciKey("PreAns", co("PreAns"), info = "PreAns = the result before the last one"),
        launcher("CALC", "calc", 1f),
        launcher("SOLVE", "solvex", 1f),
        SciKey("=", bin("="), info = "Equals sign for SOLVE, for example X²−4=0"),
    ),
    listOf(
        SciKey("i", co("i"), info = "i = imaginary unit, i² = −1"),
        SciKey("∠", bin("∠"), info = "r∠θ = polar form of a complex number"),
        SciKey("conj", fn("conj"), info = "conj(a+bi) = a−bi"),
        SciKey("arg", fn("arg"), info = "arg = angle of a complex number"),
        SciKey("Re", fn("Re"), "Im", fn("Im"), info = "Re = real part; INV: Im = imaginary part"),
    ),
    listOf(
        SciKey("Norm", CalcAction.SetNorm, isOn = { it.fmt.mode == DisplayFmt.NORM }),
        SciKey("Fix", CalcAction.CycleFix, isOn = { it.fmt.mode == DisplayFmt.FIX }, dynLabel = { if (it.fmt.mode == DisplayFmt.FIX) "Fix " + it.fmt.digits else "Fix" }, info = "Fix: each press shows one more decimal place"),
        SciKey("Sci", CalcAction.CycleSci, isOn = { it.fmt.mode == DisplayFmt.SCI }, dynLabel = { if (it.fmt.mode == DisplayFmt.SCI) "Sci " + it.fmt.digits else "Sci" }, info = "Sci: each press shows one more significant digit"),
        SciKey("SI out", CalcAction.ToggleSi, isOn = { it.fmt.si }, info = "Write results with SI letters, for example 12.5k"),
        SciKey("Rec.", CalcAction.ToggleRecur, isOn = { it.recur }, info = "Show repeating decimals with an overline"),
    ),
)

/** SI prefix letters: type a number, then the letter (5 k = 5000). */
private val pageSi = listOf(
    listOf(siKey('k', "kilo", "×10³"), siKey('M', "mega", "×10⁶"), siKey('G', "giga", "×10⁹"), siKey('T', "tera", "×10¹²"), siKey('m', "milli", "×10⁻³")),
    listOf(siKey('µ', "micro", "×10⁻⁶"), siKey('n', "nano", "×10⁻⁹"), siKey('p', "pico", "×10⁻¹²"), siKey('f', "femto", "×10⁻¹⁵"), null),
    listOf(null, null, null, null, null),
)

// ---- Compact keypad (default): smaller keys, six columns, four rows in every page ----

private const val COMPACT_ROWS = 4
private const val CLASSIC_COLS = 5
private const val CLASSIC_ROWS = 3

/** Re-flows the keys of several pages into pages of [cols] columns, one after another; only the very last page can be short. */
private fun reflow(source: List<List<List<SciKey?>>>, cols: Int, perPage: Int = COMPACT_ROWS): List<List<List<SciKey?>>> {
    val keys: List<SciKey> = source.flatMap { page -> page.flatMap { row -> row.filterNotNull() } }
    return reflowKeys(keys, cols, perPage)
}

private fun reflowKeys(keys: List<SciKey>, cols: Int, perPage: Int = COMPACT_ROWS): List<List<List<SciKey?>>> {
    val rows: List<List<SciKey?>> = keys.chunked(cols).map { r -> r + List<SciKey?>(cols - r.size) { null } }
    return rows.chunked(perPage).map { p -> p + List(perPage - p.size) { List<SciKey?>(cols) { null } } }
}

/** Every key of the classic pages, found by its label (the five compact pages are built from these). */
internal val keysByLabel: Map<String, SciKey> =
    (pageFunctions + pageMore + pageExtra + pageVariables + pageHelpers).flatten().filterNotNull().associateBy { it.label }
internal val constKeysByLabel: Map<String, SciKey> = (pageConstants + pageConstants2).flatten().filterNotNull().associateBy { it.label }
internal val siKeysByLabel: Map<String, SciKey> = pageSi.flatten().filterNotNull().associateBy { it.label }

private fun pickFrom(map: Map<String, SciKey>, labels: Array<out String>): List<SciKey?> = labels.map { l -> if (l == "ħ") hBar else map[l] ?: error("Missing key: $l") }
private fun pick(vararg labels: String): List<SciKey?> = pickFrom(keysByLabel, labels)
private fun pickConst(vararg labels: String): List<SciKey?> = pickFrom(constKeysByLabel, labels)
private fun pickSi(vararg labels: String): List<SciKey?> = pickFrom(siKeysByLabel, labels)

/** Statistics keys: each types its value, worked out from the data of the Statistics tool. */
internal fun statKey(label: String) = SciKey(label, CalcAction.Seq(emptyList()), info = "$label: from the data in Statistics", stat = label)
private fun statRow(vararg labels: String): List<SciKey?> = labels.map { statKey(it) }

/** The five compact pages (six columns, four rows each), in the order the user laid them out. */
private val compactFive: List<List<List<SciKey?>>> = listOf(
    // Page 1: trigonometry, angles, powers
    listOf(
        pick("sin", "cos", "tan", "sec", "csc", "cot"),
        pick("sinh", "cosh", "tanh", "π", "e", "Ans"),
        pick("DMS", "°", "′", "″", "Pol r", "Rec x"),
        pick("√", "∛", "x²", "xʸ", "x³", "ʸ√"),
    ),
    // Page 2: logarithms, algebra, number theory
    listOf(
        pick("ln", "log", "EXP", "10ˣ", "eˣ", "2ˣ"),
        pick("n!", "nPr", "nCr", "mod", "1/x", "|x|"),
        pick("⌊x⌋", "⌈x⌉", "GCD", "LCM", "RanInt", "Rand"),
        pick("logb", "ENG", "a b/c", "STO", "A", "B"),
    ),
    // Page 3: variables, user functions, statistics
    listOf(
        pick("D", "F", "X", "Y", "Clr", "ƒ1"),
        pick("ƒ2", "ƒ3", "ƒ4", "ƒ5", "ƒ6", "ƒ7"),
        statRow("n", "Σx", "Σx²", "x̄", "σx", "sx"),
        statRow("minX", "maxX", "Σy", "Σy²", "Σxy", "ȳ"),
    ),
    // Page 4: physical constants (h and the barred h are two keys)
    listOf(
        pickConst("g", "c", "h", "G", "q", "NA"),
        pickConst("kB", "R", "ε₀", "μ₀", "me", "mp"),
        pickConst("σ", "atm", "T₀", "λc", "λcn", "μp"),
        pickConst("μn", "c₁", "ke", "Rk", "Mu", "ħ"),
    ),
    // Page 5: complex numbers, solver, result style, SI letters
    listOf(
        pick("÷R", "PreAns", "CALC", "SOLVE", "=", "i"),
        pick("∠", "conj", "arg", "Re", "Norm", "Fix"),
        pick("Sci", "SI out", "Rec.") + pickSi("k", "M", "G"),
        pickSi("T", "m", "µ", "n", "p", "f"),
    ),
)

/** Upright Scientific keypad: five columns by four rows; the keys flow on one after another (six pages). */
private const val PORTRAIT_COLS = 5
private const val PORTRAIT_ROWS = 4
private val compactPortrait: List<List<List<SciKey?>>> = reflow(compactFive, PORTRAIT_COLS, PORTRAIT_ROWS)

/** Compact pages: the five pages, then the tool pages (three to a row, each with an icon) when they are switched on. */
private val compactPages: List<List<List<SciKey?>>> = compactPortrait + reflow(listOf(pageTools, pageTools2, pageTools3), 3, PORTRAIT_ROWS)

/** Full-screen Scientific keyboard (Expand): the same keys in the same order, five columns by eight rows, three pages. */
private val sciFullPages: List<List<List<SciKey?>>> = reflow(compactFive, 5, 8)

/** Compact pages without the tool keys. */
private val compactPagesNoTools: List<List<List<SciKey?>>> = compactPortrait

private val TRIG_LABELS = setOf("sin", "cos", "tan", "sec", "csc", "cot")
private val HYPER_LABELS = setOf("sinh", "cosh", "tanh")
private val LOG_LABELS = setOf("ln", "log", "10ˣ", "eˣ", "EXP")
private val POWER_LABELS = setOf("√", "x²", "xʸ", "∛", "x³", "ʸ√")
private val COUNT_LABELS = setOf("n!", "nPr", "nCr", "mod")
private val GOLD_LABELS = setOf("π", "e", "Ans", "STO", "A", "B", "C", "D", "F", "X", "Y", "ħ")
private val constantLabels: Set<String> = (pageConstants + pageConstants2).flatten().filterNotNull().map { it.label }.toSet()

/** The classic keyboard (five columns, three rows): the same keys, one page after another. */
private val sciPages: List<List<List<SciKey?>>> = reflowKeys(
    listOf(pageFunctions, pageMore, pageConstants, pageConstants2, pageExtra, pageVariables, pageTools, pageTools2, pageTools3, pageHelpers, pageSi).flatten().flatten().filterNotNull(),
    CLASSIC_COLS, CLASSIC_ROWS,
)
/** The same without the tool keys (the default; the tools are in the More sheet). */
private val sciPagesNoTools: List<List<List<SciKey?>>> = reflowKeys(
    listOf(pageFunctions, pageMore, pageConstants, pageConstants2, pageExtra, pageVariables, pageHelpers, pageSi).flatten().flatten().filterNotNull(),
    CLASSIC_COLS, CLASSIC_ROWS,
)

/** The Keyboard 1 colour group of a function key: trigonometry, hyperbolic, constants, powers and roots, or the plain grey. */
private fun k1GroupOf(label: String): K1.Group = when {
    label in TRIG_LABELS -> K1.trig
    label in HYPER_LABELS -> K1.hyp
    label in GOLD_LABELS || label in constantLabels -> K1.consts
    label in POWER_LABELS -> K1.root
    else -> K1.misc
}

/** Background and text colour that tell the groups of keys apart in the compact keypad (null = the plain key colour). */
private fun tintOf(label: String): Pair<Color, Color>? {
    if (K1.active) return k1GroupOf(label).let { it.fill to it.ink }
    // v0.1.362: the simple light look gives every function key one soft tint with a dark sign (sample M2.4)
    if (WhiteLook.on) return WhiteLook.Fn to WhiteLook.NumInk
    val d = UiSettings.shownDark
    // v0.1.361 (sample "S2.1 Solid"): in the light theme every function key is a solid colour with a white sign,
    // so the groups stand out on the white page; the keys of no group are charcoal
    val w = Color.White
    return when {
        label in TRIG_LABELS -> if (d) Color(0xFF1A2638) to Color(0xFF96C8FF) else Color(0xFF2F6FD6) to w
        label in HYPER_LABELS -> if (d) Color(0xFF1A3028) to Color(0xFF82E1AF) else Color(0xFF1F9460) to w
        label in LOG_LABELS -> if (d) Color(0xFF271D38) to Color(0xFFC9A8FF) else Color(0xFF5A4FCF) to w
        label in POWER_LABELS -> if (d) Color(0xFF14302F) to Color(0xFF7FE0D6) else Color(0xFF12877B) to w
        label in COUNT_LABELS -> if (d) Color(0xFF38201F) to Color(0xFFFF9C94) else Color(0xFFC2504A) to w
        label in GOLD_LABELS || label in constantLabels -> if (d) Color(0xFF3A2F1A) to Color(0xFFFFC86E) else Color(0xFFC47F08) to w
        else -> if (d) null else Color(0xFF3A3F49) to w
    }
}

/** What a press on a function key does (the same on the upright and the sideways keyboard). */
internal fun pressSciKey(
    context: android.content.Context, state: CalcState, key: SciKey, long: Boolean, inv: Boolean,
    onAction: (CalcAction) -> Unit, onTool: (String) -> Unit, clearInv: () -> Unit,
) {
    val variable = (key.action as? CalcAction.Variable)?.name
    val useAlt = inv || long
    when {
        key.stat != null -> {
            if (long) {
                // v0.1.387 (sample E108-B): the note shows in the pill with copy and close, not as a short message
                if (key.info != null) InfoPill.show(key.info)
            } else {
                val value = StatMemory.value(key.stat)
                if (value != null) onAction(CalcAction.Const(value.toExpressionText()))
                else {
                    Toast.makeText(context, t("Type the data in Statistics first (pairs for the y keys)", "আগে Statistics-এ ডেটা দিন (y-এর কীগুলোর জন্য জোড়া ডেটা)"), Toast.LENGTH_LONG).show()
                    onTool("stats")
                }
            }
        }
        key.tool != null -> if (!long) onTool(key.tool)
        variable != null && long -> {
            val v = state.vars[variable]
            InfoPill.show(variable + " = " + (if (v == null) "0" else NumberFormat.format(v, true)))
        }
        useAlt && key.alt != null && key.altAction != null -> {
            onAction(key.altAction)
            if (key.altAction == CalcAction.ToggleMixed) {
                Toast.makeText(context, if (state.mixed) t("Fractions: d/c", "ভগ্নাংশ: d/c") else t("Fractions: a b/c", "ভগ্নাংশ: a b/c"), Toast.LENGTH_SHORT).show()
            }
            if (!long) clearInv()
        }
        long && key.info != null -> InfoPill.show(key.info)
        !long -> {
            onAction(key.action)
            if (variable != null && state.storeArmed) Toast.makeText(context, t("Stored in ", "জমা হলো: ") + variable, Toast.LENGTH_SHORT).show()
        }
    }
}

/** The keys of the tool pages, in the order of the pages. */
private val toolKeys: List<SciKey> = listOf(pageTools, pageTools2, pageTools3).flatten().flatten().filterNotNull()

/**
 * Keyboard of the Scientific mode (top to bottom): the function panel (angle unit / INV / S-D strip and the key pages,
 * swiped sideways), two pill rows of editing keys and the four number rows.
 */
@Composable
internal fun SciKeypad(
    state: CalcState, onAction: (CalcAction) -> Unit, onMemory: () -> Unit, tools: KeyTools, panelShown: Boolean,
    onPanelBounds: (Rect) -> Unit, onTool: (String) -> Unit = {}, onMore: () -> Unit = {},
    onPageState: (Int, Int) -> Unit = { _, _ -> },
    onExpand: () -> Unit = {}, full: Boolean = false,
) {
    // v0.1.281: the full-screen (Expand) keyboard is the one-page keyboard with two functions on every key
    // v0.1.358.1: the whole app is one text-selection area; a key that is held must not start selecting its label
    androidx.compose.foundation.text.selection.DisableSelection {
        // v0.1.387: the value pill of a key held for 2 s (both keyboards)
        InfoPillHost()
        if (full) SciFullKeypad(state, onAction, onMemory, tools, onTool)
        else SciSmallKeypad(state, onAction, onMemory, tools, panelShown, onPanelBounds, onTool, onMore, onPageState, onExpand, full)
    }
}

@Composable
private fun SciSmallKeypad(
    state: CalcState, onAction: (CalcAction) -> Unit, onMemory: () -> Unit, tools: KeyTools, panelShown: Boolean,
    onPanelBounds: (Rect) -> Unit, onTool: (String) -> Unit = {}, onMore: () -> Unit = {},
    // Tells the screen which page is shown and how many there are, so it can draw the page marks beside the block
    onPageState: (Int, Int) -> Unit = { _, _ -> },
    // Expand opens the full-screen keyboard (eight rows, three pages); [full] is that keyboard
    onExpand: () -> Unit = {}, full: Boolean = false,
) {
    val context = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) { FunctionStore.load(context) }
    // INV is shared with the full-screen bar, so it lives in SciUi
    val inv = SciUi.inv
    var page by rememberSaveable { mutableStateOf(0) }
    // Compact (default) or the classic keypad; the choice is in the Settings
    val compact = UiSettings.keypadStyle == 0 || full
    val pages = if (full) sciFullPages else if (compact) (if (UiSettings.sciTools) compactPages else compactPagesNoTools) else (if (UiSettings.sciTools) sciPages else sciPagesNoTools)
    val shownPage = page.coerceIn(0, pages.size - 1)
    androidx.compose.runtime.SideEffect { onPageState(shownPage, pages.size) }
    val ambText = GColors.AmberText
    val ring = GColors.TextSecondary.copy(alpha = 0.5f)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // The fold arrow stands outside the block, on the right; the calculator screen draws it from the bounds given here
        Box(Modifier.onGloballyPositioned { onPanelBounds(it.boundsInRoot()) }) {
            FunctionPanel(
                state = state, pages = pages, compact = compact, page = shownPage, inv = inv, ambText = ambText, ring = ring, shown = panelShown,
                onMore = onMore, full = full, onExpand = onExpand,
                // v0.1.223: the pages go round: after the last page comes the first, before the first comes the last
                onPage = { page = ((it % pages.size) + pages.size) % pages.size },
                onAngle = { onAction(CalcAction.SetAngle(it)) },
                onInv = { SciUi.inv = !SciUi.inv },
                onFraction = { onAction(CalcAction.ToggleFraction) },
                onKey = { key, long -> pressSciKey(context, state, key, long, inv, onAction, onTool) { SciUi.inv = false } },
            )
        }
        val faces = FaceSize(18, 27, 23, 25.dp)
        // v0.1.423 (sample SC1): light look: no mouse key, brackets one place to the left, the More key above backspace
        if (WhiteLook.on) PillRow(listOf(FnId.SWITCH, FnId.UNDO, FnId.REDO, FnId.OPEN, FnId.CLOSE, FnId.SWITCH), SCI_PILL_H, faces, onAction, onMemory, tools, Modifier.fillMaxWidth(), sci = true, moreLast = true)
        else PillRow(listOf(FnId.SWITCH, FnId.UNDO, FnId.REDO, FnId.TAG, FnId.OPEN, FnId.CLOSE), SCI_PILL_H, faces, onAction, onMemory, tools, Modifier.fillMaxWidth(), sci = true)
        PillRow(listOf(FnId.AC, FnId.MEM, FnId.SIGN, FnId.PERCENT, FnId.CE, FnId.BACK), SCI_PILL_H, faces, onAction, onMemory, tools, Modifier.fillMaxWidth(), sci = true)
        NumberRows(onAction, Modifier.padding(top = 3.dp))
    }
}

private val SCI_PILL_H: Dp get() = if (SciUi.full) 37.dp else 39.dp

/** Key height of the upright compact panel (gap between keys 6 dp). The room that the lower keys free is not shared out: the panel is shorter and the display above it grows. */
private val PORTRAIT_FN_KEY_H: Dp get() = if (SciUi.full) 35.75.dp else 37.75.dp

/** DEG | RAD | GRAD switch (same look as the language switch). */
@Composable
private fun AngleSwitch(angle: Int, ring: Color, modifier: Modifier = Modifier, h: Dp = 38.dp, fs: androidx.compose.ui.unit.TextUnit = 13.sp, lift: Boolean = false, onChange: (Int) -> Unit) {
    val k1 = K1.active
    val shape = RoundedCornerShape(if (k1) 99.dp else if (WhiteLook.on) 6.dp else 18.dp)
    Row(
        modifier = modifier.height(h).then(if (lift) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (k1) Color(0x0D000000) else (if (BarPal.live().dark) Color(0xFF2C2C2C) else if (WhiteLook.on) WhiteLook.Chip else GColors.SurfaceHigh)).padding(if (k1) 2.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf("DEG", "RAD", "GRAD").forEachIndexed { unit, label ->
            val selected = angle == unit
            Box(
                modifier = Modifier.weight(1f).height(if (k1) h - 4.dp else h - 6.dp).clip(RoundedCornerShape(if (k1) 99.dp else 16.dp))
                    // v0.1.373: simple light look: no box behind the unit that is on; its word is blue with a short blue line under it (sample E40, choice 3)
                    .background(if (selected) (if (k1) K1.design.accent else if (WhiteLook.on) Color.Transparent else GColors.Amber) else Color.Transparent)
                    .clickable { onChange(unit) },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    label, maxLines = 1,
                    style = TextStyle(color = if (selected) (if (k1) Color.White else if (WhiteLook.on) WhiteLook.Blue else GColors.Ink) else (if (k1) Color(0xFF6C727C) else GColors.TextSecondary), fontSize = fs, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                )
                if (selected && WhiteLook.on && !k1) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 2.5.dp).width((label.length * 8).dp).height(1.5.dp).clip(RoundedCornerShape(1.dp)).background(WhiteLook.Blue))
            }
        }
    }
}

/** Round-ended button of the strip; filled amber while it is switched on. */
@Composable
private fun SciPill(label: String, on: Boolean, ring: Color, modifier: Modifier = Modifier, h: Dp = 38.dp, fs: androidx.compose.ui.unit.TextUnit = 13.sp, onClick: () -> Unit) {
    val k1 = K1.active
    val shape = RoundedCornerShape(if (k1) 99.dp else if (WhiteLook.on) 6.dp else 18.dp)
    Box(
        modifier = modifier.height(h).then(if (WhiteLook.on && !on) Modifier.whiteSoft(shape) else Modifier).clip(shape)
            .background(if (on) (if (k1) K1.design.accent else if (WhiteLook.on) WhiteLook.Blue else GColors.Amber) else if (k1) Color(0xCCFFFFFF) else (if (BarPal.live().dark) Color(0xFF2C2C2C) else if (WhiteLook.on) WhiteLook.Num else GColors.SurfaceHigh))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            label, maxLines = 1,
            style = TextStyle(color = if (on) (if (k1 || WhiteLook.on) Color.White else GColors.Ink) else if (k1) Color(0xFF2B3038) else if (WhiteLook.on) WhiteLook.NumInk else GColors.TextPrimary, fontSize = fs,
                // v0.1.377 (sample E55): INV and S-D in the normal weight in the simple light look
                fontWeight = if (WhiteLook.on) FontWeight.Normal else FontWeight.SemiBold, fontFamily = InterFamily),
        )
    }
}

/** Purple "More" box: solid purple, white name, and a white round badge with two purple down arrows. */
@Composable
internal fun MorePill(
    modifier: Modifier, h: Dp, onClick: () -> Unit, fs: androidx.compose.ui.unit.TextUnit = 13.sp,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(h / 2), badge: Dp = minOf(h - 6.dp, 18.dp),
) {
    // v0.1.422 (sample S3): simple light look = soft blue box of the equals key with a Mate blue name; purple otherwise
    val fill = if (WhiteLook.on) WhiteLook.EqSoft else MorePurple
    val ink = if (WhiteLook.on) WhiteLook.BlueDeep else MorePurple
    Row(
        modifier = modifier.height(h).clip(shape).background(fill).clickable(onClick = onClick).padding(start = 9.dp, end = (h - badge) / 2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(
            tApp("More", "মোর"), maxLines = 1,
            style = TextStyle(color = if (WhiteLook.on) ink else Color.White, fontSize = fs, fontWeight = FontWeight.Bold, fontFamily = InterFamily),
        )
        Box(Modifier.size(badge).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
            SvgIcon(MoreArrowPaths, (badge - 6.dp).coerceAtLeast(10.dp), ink, 2.6f)
        }
    }
}

/** Purple box without a name: only the two white arrows (sideways Scientific strip). */
@Composable
private fun ChevronPill(modifier: Modifier, h: Dp, onClick: () -> Unit) {
    Box(
        modifier = modifier.height(h).clip(RoundedCornerShape(h / 2))
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF8F3BA5), Color(0xFF69217D))))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { SvgIcon(MoreArrowPaths, 15.dp, Color.White, 2.8f) }
}

/**
 * Card above the keys. The header row holds DEG | RAD, INV, S-D, the page dots and the fold arrow; it stays visible
 * when the key rows are folded away. The key rows swipe sideways between three pages.
 */
@Composable
private fun FunctionPanel(
    state: CalcState, pages: List<List<List<SciKey?>>>, compact: Boolean, page: Int, inv: Boolean, ambText: Color, ring: Color, shown: Boolean,
    onMore: () -> Unit = {},
    full: Boolean = false, onExpand: () -> Unit = {},
    onPage: (Int) -> Unit, onAngle: (Int) -> Unit, onInv: () -> Unit, onFraction: () -> Unit,
    onKey: (SciKey, Boolean) -> Unit,
) {
    val headerH = if (compact) 28.dp else 32.dp
    val keyH = if (compact) PORTRAIT_FN_KEY_H else 38.dp
    val gap = if (compact) 6.dp else 6.dp
    Box(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(if (K1.active) 14.dp else 12.dp)).background(if (K1.active) Color(0x9EFFFFFF) else if (WhiteLook.on) Color.Transparent else GColors.Surface)
            .wheelPages { onPage(page + it) }
            .pointerInput(page) {
                var total = 0f
                val threshold = 48.dp.toPx()
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (total < -threshold) onPage(page + 1) else if (total > threshold) onPage(page - 1)
                        total = 0f
                    },
                    onDragCancel = { total = 0f },
                    onHorizontalDrag = { _, dx -> total += dx },
                )
            },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = if (WhiteLook.on) 0.dp else if (compact) 8.dp else 10.dp, end = if (WhiteLook.on) 0.dp else if (compact) 8.dp else 10.dp, top = if (compact) 7.dp else 8.dp, bottom = if (compact) 8.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            // The gap under the strip is twice the gap between the key rows
            // In the full-screen keyboard the strip is not drawn: DEG, RAD, GRAD, INV and S-D are words above the result
            if (!full) Row(Modifier.fillMaxWidth().padding(bottom = if (shown) (9.5.dp - gap).coerceAtLeast(2.dp) else 0.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // Boxes without outlines, a little lighter than the panel. DEG|RAD|GRAD is wide, INV and S-D are slim,
                // and Expand stands apart on the right (extra gap), away from the edge dot
                AngleSwitch(state.angle, ring, Modifier.weight(3.3f), headerH, onChange = onAngle)
                SciPill("INV", inv, ring, Modifier.weight(0.92f), headerH, onClick = onInv)
                SciPill("S⇔D", state.fractionBig, ring, Modifier.weight(1.02f), headerH, onClick = onFraction)
                Spacer(Modifier.width(3.dp))
                // Expand: opens the full-screen Scientific keyboard
                Box(
                    Modifier.weight(0.76f).height(headerH).clip(RoundedCornerShape(if (WhiteLook.on) 6.dp else 18.dp)).background(if (K1.active) Color.Transparent else (if (BarPal.live().dark) Color(0xFF2C2C2C) else if (WhiteLook.on) WhiteLook.Num else GColors.SurfaceHigh)).clickable(onClick = onExpand),
                    contentAlignment = Alignment.Center,
                ) { SvgIcon(ExpandPaths, 16.dp, WhiteLook.Accent, 2f) }
                // The purple More box is hidden until the user adds it in Settings (the four-square key opens More too)
                if (UiSettings.sciMore) {
                    // Extra room before the box, so it stands apart from the pills on its left
                    Spacer(Modifier.width(8.dp))
                    MorePill(Modifier.weight(1.45f), headerH, onMore)
                }
            }
            if (shown) pages[page].forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 6.dp)) {
                    row.forEach { key ->
                        if (key == null) Spacer(Modifier.weight(1f).height(keyH))
                        else FnKey(key, inv, ambText, key.isOn?.invoke(state) == true, key.dynLabel?.invoke(state), compact, onKey)
                    }
                }
            }
        }
        // The classic keypad keeps its page dots on the lower edge of the card, inside its padding, so they need no room of their own.
        // The compact keypad shows its page marks as a column of dots beside the block (drawn by the screen) and as small arrows in the side padding.
        if (shown && !compact) PageDots(pages.size, page, 3.5.dp, 3.dp, Modifier.align(Alignment.BottomCenter), round = true, onPage = onPage)
        if (shown && compact && pages.size > 1) {
            // Tiny round dots (like a decimal point), one per page, centred in the gap between the last key row and the bottom edge
            // of the block (8 dp high: a 3 dp dot with 2.5 dp above and below). Only the shown page is coloured; the others are faint.
            Row(
                // v0.1.370: simple light look: the dots stand in the middle between the last key row and the small keys under the block (3 dp lower)
                Modifier.align(Alignment.BottomCenter).padding(bottom = if (WhiteLook.on) 0.dp else 2.5.dp).offset(y = if (WhiteLook.on) 0.5.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                for (i in 0 until pages.size) {
                    Box(
                        Modifier.size(3.dp).clip(CircleShape)
                            .background(if (i == page) GColors.Amber else GColors.TextSecondary.copy(alpha = 0.28f)),
                    )
                }
            }
        }
    }
}

/** Thin page marks; the touch area of each is taller than the mark. */
@Composable
private fun PageDots(count: Int, page: Int, h: Dp, pad: Dp, modifier: Modifier, round: Boolean = false, onPage: (Int) -> Unit) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until count) {
            Box(Modifier.clickable { onPage(i) }.padding(horizontal = 2.5.dp, vertical = pad)) {
                Box(
                    Modifier.size(width = if (round) (if (i == page) 14.dp else 6.dp) else (if (i == page) 20.dp else 7.dp), height = if (round) 6.dp else h)
                        .clip(CircleShape).background(if (i == page) GColors.Amber else GColors.TextSecondary.copy(alpha = 0.5f)),
                )
            }
        }
    }
}

@Composable
private fun RowScope.FnKey(key: SciKey, inv: Boolean, ambText: Color, on: Boolean, dynLabel: String?, compact: Boolean, onKey: (SciKey, Boolean) -> Unit, fill: Boolean = false, smallText: Boolean = false, textScale: Float = 1f) {
    val view = LocalView.current
    val look = KeyStyles.sci
    val k1 = look.k1
    val shape = if (k1 != null) RoundedCornerShape(if (k1.code.startsWith("B")) 9.dp else 7.dp)
    else if (WhiteLook.on) RoundedCornerShape(6.dp)
    else RoundedCornerShape(if (compact) 8.dp else if (look.classic) 12.dp else 12.dp)
    val alt = key.alt
    val showAlt = inv && alt != null
    val label = if (showAlt && alt != null) alt else (dynLabel ?: key.label)
    // The compact keypad colours the groups of keys (trigonometry, hyperbolic, constants)
    val tint = if ((compact || k1 != null) && !on) tintOf(key.label) else null
    // Keyboard 1: every function key has a 2 dp lower edge in the colour of its group
    val k1Edge = if (k1 != null && !on) k1GroupOf(key.label).border else null
    // v0.1.361: a solid coloured key of the light theme (white sign): its small amber texts are the light amber
    val solid = tint != null && k1 == null && !UiSettings.shownDark && (look.tinted || look.classic)
    val amb = if (solid) (if (WhiteLook.on) WhiteLook.CornerGrey else Color(0xFFFFE3A8)) else ambText
    val plainInk = KeyStyles.sciInk(look, tint, GColors.TextPrimary)
    Box(
        modifier = Modifier.weight(1f).then(if (fill) Modifier.fillMaxHeight() else Modifier.height(if (compact) PORTRAIT_FN_KEY_H else 38.dp))
            .then(if (k1Edge != null) Modifier.drawBehind { drawRoundRect(k1Edge, Offset(0f, 2.dp.toPx()), size, androidx.compose.ui.geometry.CornerRadius(if (k1!!.code.startsWith("B")) 9.dp.toPx() else 7.dp.toPx())) } else Modifier)
            // v0.1.422 (sample S3): sideways keys of the light look stand as white boxes with a soft shadow on the page colour
            .then(if (fill && WhiteLook.on && k1 == null) Modifier.whiteSoft(shape) else Modifier)
            .clip(shape)
            .background(KeyStyles.sciFill(look, on, tint))
            // v0.1.387: tap = the key; held 1 s = its second function; held 2 s or more = its value in the pill (as on the expanded keyboard)
            .holdKey(
                onTap = { keyTap(view); onKey(key, false) },
                onHold = if ((key.alt != null && key.altAction != null) || key.info == null) ({ onKey(key, true) }) else null,
                onLongHold = key.info?.let { info -> { InfoPill.show(info) } },
            ),
        contentAlignment = Alignment.Center,
    ) {
        val icon = key.icon
        if (compact && icon != null && smallText) {
            // Narrow sideways keys: the icon above the name
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                SvgIcon(icon, 14.dp, if (solid) amb else GColors.AmberText, 1.8f)
                BasicText(label, maxLines = 1, style = TextStyle(color = if (solid) plainInk else GColors.TextPrimary, fontSize = (9f * textScale).sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
            }
        } else if (compact && icon != null) {
            // Tool key of the compact keypad: icon on the left, name on the right
            Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SvgIcon(icon, 16.dp, if (solid) amb else GColors.AmberText, 1.8f)
                BasicText(label, maxLines = 1, style = TextStyle(color = if (solid) plainInk else GColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
            }
        } else {
            BasicText(
                label, maxLines = 1,
                modifier = Modifier.padding(top = if (alt != null && !inv) (if (compact) 6.dp else 7.dp) else 0.dp),
                style = TextStyle(
                    // v0.1.397 (sample E134-A): light look: softer ink, normal weight, a little smaller
                    color = if (on) GColors.Ink else if (showAlt) amb else if (WhiteLook.on) WhiteLook.SoftInk else plainInk,
                    // Longer labels (RanInt, Pol r, a b/c) get a smaller size so they fit the key
                    fontSize = (if (compact) {
                        if (fill && !smallText) (if (key.tool != null) 13.sp else if (label.length >= 5) 14.sp else if (label.length >= 3) 17.sp else 20.sp)
                        else if (key.tool != null) 11.sp else if (label.length >= 5) 11.sp else if (label.length >= 3) 13.sp else 15.sp
                    } else {
                        if (key.tool != null) 12.sp else if (label.length >= 5) 13.sp else if (label.length == 4) 15.sp else 17.sp
                    }) * textScale * (if (WhiteLook.on) WhiteLook.FnWordScale else 1f),
                    fontWeight = if (WhiteLook.on && !on) FontWeight.Normal else FontWeight.Medium, fontFamily = InterFamily,
                ),
            )
        }
        if (alt != null && !inv) {
            BasicText(
                alt, maxLines = 1,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = if (compact) 4.dp else 1.dp, end = if (compact) 6.dp else 5.dp),
                style = TextStyle(color = if (on) ambText else amb, fontSize = (if (compact) 8.sp else 10.sp) * textScale, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
            )
        }
    }
}

/** Digits, dot, operators and equals: four rows of four round-cornered keys with amber operators. */
@Composable
private fun NumberRows(onAction: (CalcAction) -> Unit, modifier: Modifier = Modifier) {
    val gap = 5.dp
    // A sideways move over the number keys turns the page to the Basic keypad
    Column(modifier.flipZone(sci = true), verticalArrangement = Arrangement.spacedBy(gap)) {
        listOf("789", "456", "123").forEachIndexed { i, digits ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                digits.forEach { d -> NumKey(d.toString()) { onAction(CalcAction.Digit(d)) } }
                val op = listOf(CalcReducer.DIVIDE, CalcReducer.TIMES, CalcReducer.MINUS)[i]
                OpKey(op) { onAction(CalcAction.Operator(op)) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            NumKey("0") { onAction(CalcAction.Digit('0')) }
            NumKey(".") { onAction(CalcAction.Dot) }
            OpKey('=') { onAction(CalcAction.Equals) }
            OpKey(CalcReducer.PLUS) { onAction(CalcAction.Operator(CalcReducer.PLUS)) }
        }
    }
}

private val COMPACT_KEY_H_NORMAL = 49.dp
/** Number and operator key height: shorter in the full-screen keyboard so the result box gets room. */
private val COMPACT_KEY_H: androidx.compose.ui.unit.Dp get() = if (SciUi.full) 38.dp else COMPACT_KEY_H_NORMAL
private val COMPACT_KEY_R = 11.dp

/** Corner radius of the number and operator keys of the compact keypad in the chosen style. */
private fun sciKeyRadius(look: KeyStyle): androidx.compose.ui.unit.Dp =
    if (look.k1 != null) (if (look.k1.circle) 22.dp else look.k1.keyR.dp) else if (WhiteLook.on) 7.dp else 8.dp

@Composable
private fun RowScope.NumKey(label: String, onClick: () -> Unit) {
    // Dark tiles in the dark theme, the plain key colour in the light theme
    val dark = UiSettings.shownDark
    val look = KeyStyles.sci
    // v0.1.358: the number keys are blue (as in the Expand keyboard); no role and style, so the key is drawn plain with this colour
    Key(
        modifier = Modifier.weight(1f), container = kindFill('d', dark), shape = RoundedCornerShape(sciKeyRadius(look)), height = COMPACT_KEY_H,
        onClick = onClick,
    ) {
        KeyLabel(label, 24, FontWeight.Medium, if (dark) GColors.TextPrimary else if (WhiteLook.on) WhiteLook.NumInk else Color.White)
    }
}

@Composable
private fun RowScope.OpKey(op: Char, onClick: () -> Unit) {
    val look = KeyStyles.sci
    val isEq = op == '='
    // Equals is solid amber in the scientific keyboard even in the ring look, so the ink is dark there
    val ink = if (isEq) (if (look.classic || look.eq == EqFill.RING) GColors.Ink else KeyStyles.eqInk(look)) else KeyStyles.opInk(look)
    Key(
        modifier = Modifier.weight(1f), container = GColors.Amber, shape = RoundedCornerShape(sciKeyRadius(look)), height = COMPACT_KEY_H,
        role = if (isEq) KeyRole.EQUALS else KeyRole.OP, style = look, onClick = onClick,
    ) {
        OpGlyph(op, ink, 20.dp)
    }
}

// ---------------------------------------------------------------------------------------------
// Sideways (landscape) screens
// ---------------------------------------------------------------------------------------------

/** Every key of the five compact pages in one list, in the user's order; the sideways keypad flows them into pages of its own size. */
private val landKeys: List<SciKey> = compactFive.flatMap { page -> page.flatMap { row -> row.filterNotNull() } }

private const val LAND_COLS = 5
private const val LAND_ROWS = 6
private const val LAND_PER_PAGE = LAND_ROWS * LAND_COLS

/** Sideways Scientific screen: gap between the two halves and the share of the width (without that gap) of the function block. */
private val LAND_SCI_GAP = 8.dp
private const val LAND_PANEL_SHARE = 0.4828f
/** Sideways Basic screen: gap between the two halves and the width of the number keys against the display side. */
private val LAND_BASIC_GAP = 10.dp
private const val LAND_BASIC_PAD = 0.95f

/** Width of the right-hand column of the sideways Scientific screen; the top row lines up with it. */
internal fun landSciRightWidth(width: Dp, panelAtStart: Boolean): Dp {
    val panel = (width - LAND_SCI_GAP) * LAND_PANEL_SHARE
    return if (panelAtStart) width - LAND_SCI_GAP - panel else panel
}

/** Width of the right-hand column of the sideways Basic screen; the top row lines up with it. */
internal fun landBasicRightWidth(width: Dp, keysAtStart: Boolean): Dp {
    val pad = (width - LAND_BASIC_GAP) * (LAND_BASIC_PAD / (LAND_BASIC_PAD + 1f))
    return if (keysAtStart) width - LAND_BASIC_GAP - pad else pad
}

/** A key that fills the box it is given (the sideways screens work out the sizes themselves). */
@Composable
private fun FillKey(
    modifier: Modifier, container: Color, r: Dp, onClick: () -> Unit,
    role: KeyRole? = null, style: KeyStyle? = null,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val view = LocalView.current
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bg = if (pressed) androidx.compose.ui.graphics.lerp(container, Color.Black, 0.18f) else container
    val shape = RoundedCornerShape(r)
    // A key that names its role and style is drawn in that keyboard style; the others keep their plain look
    val face = if (role != null && style != null) KeyStyles.face(modifier, style, role, shape, container, pressed) else modifier.clip(shape).background(bg)
    Box(
        face.clickable(interactionSource = interaction, indication = null) { keyTap(view); onClick() },
        contentAlignment = Alignment.Center, content = content,
    )
}

/** Number keys of the sideways Scientific screen with the scientific keys on the left (characters are number keys). */
private val SCI_PAD_RIGHT_SIDE: List<List<Any>> = listOf(
    listOf(FnId.SWITCH, FnId.UNDO, FnId.REDO, '7', '8', '9', CalcReducer.DIVIDE),
    listOf(FnId.CE, FnId.AC, FnId.BACK, '4', '5', '6', CalcReducer.TIMES),
    listOf(FnId.PERCENT, FnId.OPEN, FnId.CLOSE, '1', '2', '3', CalcReducer.MINUS),
    listOf(FnId.MEM, FnId.TAG, FnId.SIGN, '0', '.', '=', CalcReducer.PLUS),
)

/** The same for the scientific keys on the right (left hand): every row in the opposite order, digits still 7 8 9. */
private val SCI_PAD_LEFT_SIDE: List<List<Any>> = listOf(
    listOf(CalcReducer.DIVIDE, '7', '8', '9', FnId.UNDO, FnId.REDO, FnId.SWITCH),
    listOf(CalcReducer.TIMES, '4', '5', '6', FnId.BACK, FnId.AC, FnId.CE),
    listOf(CalcReducer.MINUS, '1', '2', '3', FnId.OPEN, FnId.CLOSE, FnId.PERCENT),
    listOf(CalcReducer.PLUS, '=', '.', '0', FnId.SIGN, FnId.TAG, FnId.MEM),
)

/** Marker of the More key in the light layouts below (blue four squares, opens the More page). */
private const val PAD_MORE = "more"

/** v0.1.422 (samples S2, T1): light look, scientific keys on the left: More, CE/AC swapped, no mouse key, page chooser beside M. */
private val SCI_PAD_RIGHT_LIGHT: List<List<Any>> = listOf(
    listOf(PAD_MORE, FnId.UNDO, FnId.REDO, '7', '8', '9', CalcReducer.DIVIDE),
    listOf(FnId.AC, FnId.CE, FnId.BACK, '4', '5', '6', CalcReducer.TIMES),
    listOf(FnId.PERCENT, FnId.OPEN, FnId.CLOSE, '1', '2', '3', CalcReducer.MINUS),
    listOf(FnId.SWITCH, FnId.MEM, FnId.SIGN, '0', '.', '=', CalcReducer.PLUS),
)

/** The same for the scientific keys on the right (left hand). */
private val SCI_PAD_LEFT_LIGHT: List<List<Any>> = listOf(
    listOf(CalcReducer.DIVIDE, '7', '8', '9', FnId.UNDO, FnId.REDO, PAD_MORE),
    listOf(CalcReducer.TIMES, '4', '5', '6', FnId.BACK, FnId.CE, FnId.AC),
    listOf(CalcReducer.MINUS, '1', '2', '3', FnId.OPEN, FnId.CLOSE, FnId.PERCENT),
    listOf(CalcReducer.PLUS, '=', '.', '0', FnId.SIGN, FnId.MEM, FnId.SWITCH),
)

/** Seven columns and four rows of keys filling the given box; the editing keys are narrower than the number keys. */
@Composable
private fun SciPad(
    layout: List<List<Any>>, mirrorBack: Boolean, onAction: (CalcAction) -> Unit, onMemory: () -> Unit, tools: KeyTools, modifier: Modifier,
) {
    val dark = UiSettings.shownDark
    val look = KeyStyles.sci
    val digitBg = KeyStyles.digitBg(look, if (dark) GColors.SurfaceHigh else GColors.KeyDigit)
    val digitFg = KeyStyles.digitInk(look, if (dark) GColors.TextPrimary else GColors.Ink)
    val wl = WhiteLook.on
    // v0.1.422 (sample S2): white editing keys with a soft shadow in the simple light look
    val editBg = if (wl) WhiteLook.Num else if (dark) GColors.SurfaceHigh else Color(0xFFDDE0E6)
    val faces = FaceSize(17, 25, 22, 22.dp)
    val gap = 4.5.dp
    val r = if (look.classic) 9.dp else (look.radius / 2).coerceIn(8, 14).dp
    val opInk = KeyStyles.opInk(look)
    val eqInk = if (look.classic || look.eq == EqFill.RING) GColors.Ink else KeyStyles.eqInk(look)
    val rows = if (!wl) layout else if (layout === SCI_PAD_LEFT_SIDE) SCI_PAD_LEFT_LIGHT else if (layout === SCI_PAD_RIGHT_SIDE) SCI_PAD_RIGHT_LIGHT else layout
    val editMod: (Modifier) -> Modifier = { m -> if (wl) m.whiteSoft(RoundedCornerShape(r)) else m }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { cell ->
                    if (cell == PAD_MORE) {
                        FillKey(editMod(Modifier.weight(0.74f).fillMaxHeight()), editBg, r, { tools.onMore() }) { SvgIcon(GridIcon, faces.icon, WhiteLook.BlueDeep, 1.5f) }
                    } else if (cell is FnId) {
                        val act = fnAction(cell, onAction, onMemory, tools)
                        val ink = if (wl) when (cell) {
                            FnId.AC, FnId.BACK -> WhiteLook.Red
                            FnId.SIGN, FnId.OPEN, FnId.CLOSE, FnId.PERCENT -> WhiteLook.SignInk
                            else -> WhiteLook.SoftInk
                        } else null
                        FillKey(editMod(Modifier.weight(0.74f).fillMaxHeight()), editBg, r, act) { FnFace(cell, faces, tools.tagOn, mirrorBack, inkColor = ink) }
                    } else {
                        val c = cell as Char
                        val m = Modifier.weight(1f).fillMaxHeight()
                        when {
                            c.isDigit() -> FillKey(m, digitBg, r, { onAction(CalcAction.Digit(c)) }, KeyRole.DIGIT, look) { KeyLabel(c.toString(), 25, FontWeight.Medium, digitFg) }
                            c == '.' -> FillKey(m, digitBg, r, { onAction(CalcAction.Dot) }, KeyRole.DIGIT, look) { KeyLabel(".", 25, FontWeight.Medium, digitFg) }
                            c == '=' -> FillKey(m, GColors.Amber, r, { onAction(CalcAction.Equals) }, KeyRole.EQUALS, look) { OpGlyph('=', eqInk, 22.dp) }
                            else -> FillKey(m, GColors.Amber, r, { onAction(CalcAction.Operator(c)) }, KeyRole.OP, look) { OpGlyph(c, opInk, 22.dp) }
                        }
                    }
                }
            }
        }
    }
}

/** One round pad key. When [wide], a rounded rectangle with an amber outline that fills the cell sideways. */
@Composable
private fun RowScope.PadKey(container: Color, onClick: () -> Unit, wide: Boolean = false, role: KeyRole = KeyRole.DIGIT, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    val look = KeyStyles.basic
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
        val d = if (maxWidth < maxHeight) maxWidth else maxHeight
        // The round styles keep the circle; the other styles give the key their own corners
        val corner = if (look.classic || look.round) d / 2 else look.radius.dp.coerceAtMost(d / 2)
        if (wide) {
            val r = if (look.classic || look.round) d * 0.24f else corner
            if (KeyStyles.eqRing(look)) {
                FillKey(Modifier.fillMaxWidth().height(d), GColors.Surface, r, onClick) {
                    Box(Modifier.fillMaxSize().border(2.dp, GColors.Amber, RoundedCornerShape(r)), contentAlignment = Alignment.Center, content = content)
                }
            } else {
                FillKey(Modifier.fillMaxWidth().height(d), KeyStyles.eqBase(look), r, onClick, KeyRole.EQUALS, look, content)
            }
        } else if (look.classic || look.round) {
            FillKey(Modifier.size(d), container, corner, onClick, role, look, content)
        } else {
            // A rectangular key fills the cell it is given, so the keys keep their places
            FillKey(Modifier.fillMaxWidth().height(d), container, corner, onClick, role, look, content)
        }
    }
}

/** Big round number keys of the sideways Basic screen; [mirrored] puts the operators in the first column (digits stay 7 8 9). */
@Composable
private fun LandNumberPad(onAction: (CalcAction) -> Unit, mirrored: Boolean, modifier: Modifier) {
    val gap = 5.dp
    @Composable
    fun RowScope.digit(d: Char) {
        PadKey(GColors.KeyDigit, { onAction(CalcAction.Digit(d)) }) { KeyLabel(d.toString(), 40, FontWeight.Medium, KeyStyles.digitInk(KeyStyles.basic, GColors.Ink)) }
    }
    @Composable
    fun RowScope.operator(op: Char) {
        PadKey(GColors.Amber, { onAction(CalcAction.Operator(op)) }, role = KeyRole.OP) { OpGlyph(op, KeyStyles.opInk(KeyStyles.basic), 26.dp) }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        listOf("789", "456", "123").forEachIndexed { i, digits ->
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                val op = listOf(CalcReducer.DIVIDE, CalcReducer.TIMES, CalcReducer.MINUS)[i]
                if (mirrored) operator(op)
                digits.forEach { d -> digit(d) }
                if (!mirrored) operator(op)
            }
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
            val dot: @Composable RowScope.() -> Unit = {
                PadKey(GColors.KeyDigit, { onAction(CalcAction.Dot) }) { KeyLabel(".", 40, FontWeight.Medium, KeyStyles.digitInk(KeyStyles.basic, GColors.Ink)) }
            }
            val eqKey: @Composable RowScope.() -> Unit = {
                PadKey(GColors.Amber, { onAction(CalcAction.Equals) }, wide = true, role = KeyRole.EQUALS) { OpGlyph('=', KeyStyles.eqInk(KeyStyles.basic), 26.dp) }
            }
            if (mirrored) {
                operator(CalcReducer.PLUS); eqKey(); dot(); digit('0')
            } else {
                digit('0'); dot(); eqKey(); operator(CalcReducer.PLUS)
            }
        }
    }
}

/** A sideways move over [this]: right = true, left = false (the sides of a sideways screen follow it). */
private fun Modifier.sideSwipe(onSwipe: (Boolean) -> Unit): Modifier = this.pointerInput(Unit) {
    var total = 0f
    val threshold = 56.dp.toPx()
    detectHorizontalDragGestures(
        onDragStart = { total = 0f },
        onDragEnd = { if (total > threshold) onSwipe(true) else if (total < -threshold) onSwipe(false); total = 0f },
        onDragCancel = { total = 0f },
        onHorizontalDrag = { _, dx -> total += dx },
    )
}

/**
 * Sideways Scientific screen. On one side the function block (five columns, six rows in every page), on the other the display
 * with seven columns of number and editing keys under it; the keys begin level with the third row of function keys.
 * [displayRight] puts the display side on the right; a sideways swipe over the display moves it ([onSwipe]).
 */
@Composable
internal fun LandSciScreen(
    state: CalcState, onAction: (CalcAction) -> Unit, onMemory: () -> Unit, tools: KeyTools, onMore: () -> Unit, onTool: (String) -> Unit,
    displayRight: Boolean, onSwipe: (Boolean) -> Unit, display: @Composable (Modifier) -> Unit,
) {
    val context = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) { FunctionStore.load(context) }
    var inv by remember { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf(0) }
    val allKeys = if (UiSettings.sciTools) landKeys + toolKeys else landKeys
    val pageCount = (allKeys.size + LAND_PER_PAGE - 1) / LAND_PER_PAGE
    val shownPage = page.coerceIn(0, pageCount - 1)
    val ambText = GColors.AmberText
    val ring = GColors.TextSecondary.copy(alpha = 0.5f)
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val full = maxHeight
        val panelW = (maxWidth - LAND_SCI_GAP) * LAND_PANEL_SHARE
        val padW = maxWidth - panelW - LAND_SCI_GAP
        val gap = 7.dp
        val padTop = 7.dp
        val headerH = 22.dp
        val headerGap = 13.dp
        val padBottom = 13.dp
        val rowH = ((full - padTop - headerH - headerGap - gap * (LAND_ROWS - 1) - padBottom) / LAND_ROWS).coerceAtLeast(20.dp)
        // The number keys start level with the third row of function keys; the display ends a little above them
        val keysTop = padTop + headerH + headerGap + (rowH + gap) * 2
        val displayH = keysTop - 9.dp
        val panelAtStart = displayRight
        val shape = RoundedCornerShape(16.dp)
        val pageKeys = allKeys.drop(shownPage * LAND_PER_PAGE).take(LAND_PER_PAGE)
        // Function block: strip and key grid; swipe sideways changes the page
        Box(
            Modifier.align(if (panelAtStart) Alignment.TopStart else Alignment.TopEnd).width(panelW).fillMaxHeight()
                .clip(shape).background(if (WhiteLook.on) Color.Transparent else GColors.Surface)
                .wheelPages { page = ((shownPage + it) % pageCount + pageCount) % pageCount }
                .pointerInput(shownPage, pageCount) {
                    var total = 0f
                    val threshold = 48.dp.toPx()
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = {
                            // The pages go round in both directions
                            if (total < -threshold) page = (shownPage + 1) % pageCount else if (total > threshold) page = (shownPage - 1 + pageCount) % pageCount
                            total = 0f
                        },
                        onDragCancel = { total = 0f },
                        onHorizontalDrag = { _, dx -> total += dx },
                    )
                },
        ) {
            Column(Modifier.fillMaxSize().padding(start = 8.dp, end = 8.dp, top = padTop)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 3.dp).height(headerH), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AngleSwitch(state.angle, ring, Modifier.weight(2.4f), headerH, 10.sp, lift = WhiteLook.on) { onAction(CalcAction.SetAngle(it)) }
                    SciPill("INV", inv, ring, Modifier.weight(1f), headerH, 11.sp) { inv = !inv }
                    SciPill("S⇔D", state.fractionBig, ring, Modifier.weight(1.1f), headerH, 11.sp) { onAction(CalcAction.ToggleFraction) }
                    if (UiSettings.sciMore) {
                        Spacer(Modifier.weight(0.6f))
                        ChevronPill(Modifier.weight(0.75f), headerH, onMore)
                    }
                }
                Spacer(Modifier.height(headerGap))
                for (r in 0 until LAND_ROWS) {
                    if (r > 0) Spacer(Modifier.height(gap))
                    Row(Modifier.fillMaxWidth().height(rowH), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        for (c in 0 until LAND_COLS) {
                            val key = pageKeys.getOrNull(r * LAND_COLS + c)
                            if (key == null) Spacer(Modifier.weight(1f).fillMaxHeight())
                            else FnKey(
                                key, inv, ambText, key.isOn?.invoke(state) == true, key.dynLabel?.invoke(state), true,
                                { k, long -> pressSciKey(context, state, k, long, inv, onAction, onTool) { inv = false } }, fill = true, smallText = true,
                                textScale = DisplayTuning.keyTextFactor(UiSettings.landKeyText),
                            )
                        }
                    }
                }
            }
            // v0.1.422 (sample S3): the light look shows the track of the upright keyboard, lying down (ECEEF1 with a C7D9FB part)
            if (pageCount > 1 && WhiteLook.on) {
                val trackW = 14.dp + 11.dp * (pageCount - 1)
                val seg = trackW / pageCount
                Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp).size(width = trackW, height = 6.dp).clip(CircleShape).background(Color(0xFFECEEF1))) {
                    Box(Modifier.offset(x = seg * shownPage).size(width = seg, height = 6.dp).clip(CircleShape).background(Color(0xFFC7D9FB)))
                }
            } else if (pageCount > 1) PageDots(pageCount, shownPage, 4.dp, 3.dp, Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp)) { page = it }
        }
        val otherSide = if (panelAtStart) Alignment.TopEnd else Alignment.TopStart
        // Display, then the keys under it
        Box(
            Modifier.align(otherSide).width(padW).height(displayH)
                .clip(shape)
                .sideSwipe(onSwipe),
        ) { display(Modifier.fillMaxSize()) }
        SciPad(
            // v0.1.430.1: light look: the backspace points left on the left-hand side too, as on the right-hand side
            if (panelAtStart) SCI_PAD_RIGHT_SIDE else SCI_PAD_LEFT_SIDE, mirrorBack = !panelAtStart && !WhiteLook.on,
            onAction = onAction, onMemory = onMemory, tools = tools,
            modifier = Modifier.align(otherSide).padding(top = keysTop).width(padW).height((full - keysTop - 5.dp).coerceAtLeast(80.dp)),
        )
    }
}

/**
 * Sideways Basic screen: the big round number keys on one side; on the other the display and three rows of four editing keys.
 * [displayRight] puts the display side on the right; a sideways swipe over the display moves it ([onSwipe]).
 */
@Composable
internal fun LandBasicScreen(
    onAction: (CalcAction) -> Unit, onMemory: () -> Unit, tools: KeyTools,
    displayRight: Boolean, onSwipe: (Boolean) -> Unit, display: @Composable (Modifier) -> Unit,
) {
    // Display on the right = number keys on the left; each side has its own key order
    // v0.1.421 (sample L4): simple light look, keys moved only (same rows, same sizes): no mouse key, the four squares at both ends,
    // CE and AC change places, M and backspace change places, percent stands where M was
    val wl = WhiteLook.on
    val rows = if (wl && displayRight) listOf(
        listOf(FnId.SWITCH, FnId.UNDO, FnId.REDO, FnId.SWITCH),
        listOf(FnId.MEM, FnId.AC, FnId.CE, FnId.BACK),
        listOf(FnId.PERCENT, FnId.SIGN, FnId.OPEN, FnId.CLOSE),
    ) else if (wl) listOf(
        listOf(FnId.SWITCH, FnId.UNDO, FnId.REDO, FnId.SWITCH),
        listOf(FnId.BACK, FnId.CE, FnId.AC, FnId.MEM),
        listOf(FnId.OPEN, FnId.CLOSE, FnId.SIGN, FnId.PERCENT),
    ) else if (displayRight) listOf(
        listOf(FnId.SWITCH, FnId.TAG, FnId.UNDO, FnId.REDO),
        listOf(FnId.PERCENT, FnId.CE, FnId.AC, FnId.BACK),
        listOf(FnId.MEM, FnId.SIGN, FnId.OPEN, FnId.CLOSE),
    ) else listOf(
        listOf(FnId.UNDO, FnId.REDO, FnId.TAG, FnId.SWITCH),
        listOf(FnId.BACK, FnId.AC, FnId.CE, FnId.PERCENT),
        listOf(FnId.OPEN, FnId.CLOSE, FnId.SIGN, FnId.MEM),
    )
    val side: @Composable (Modifier) -> Unit = { m ->
        androidx.compose.foundation.layout.BoxWithConstraints(m) {
            val keyGap = 6.dp
            val rowH = (maxHeight * 0.153f).coerceAtLeast(32.dp)
            // v0.1.421 (sample L1): white keys with a soft shadow in the simple light look
            val bg = if (wl) WhiteLook.Num else if (UiSettings.shownDark) GColors.Surface else Color(0xFFDDE0E6)
            val faces = FaceSize(18, 26, 22, 22.dp)
            Column(Modifier.fillMaxSize()) {
                Box(
                    Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(16.dp)).sideSwipe(onSwipe),
                ) { display(Modifier.fillMaxSize()) }
                Spacer(Modifier.height(LAND_BASIC_GAP))
                rows.forEachIndexed { i, ids ->
                    if (i > 0) Spacer(Modifier.height(keyGap))
                    Row(Modifier.fillMaxWidth().height(rowH), horizontalArrangement = Arrangement.spacedBy(keyGap)) {
                        ids.forEachIndexed { j, id ->
                            // v0.1.422 (sample P1): in the light look the outer four squares of the first row open More, in Mate blue
                            val more = wl && i == 0 && id == FnId.SWITCH && j == (if (displayRight) 0 else ids.size - 1)
                            val act = if (more) ({ tools.onMore() }) else fnAction(id, onAction, onMemory, tools)
                            // Light look: AC and backspace red, the signs Mate blue, the others dark grey; backspace points left as upright
                            val ink = if (wl) when (id) {
                                FnId.AC, FnId.BACK -> WhiteLook.Red
                                FnId.SIGN, FnId.OPEN, FnId.CLOSE, FnId.PERCENT -> WhiteLook.SignInk
                                else -> WhiteLook.SoftInk
                            } else null
                            val keyMod = Modifier.weight(1f).fillMaxHeight().then(if (wl) Modifier.whiteSoft(RoundedCornerShape(12.dp)) else Modifier)
                            FillKey(keyMod, bg, 12.dp, act) {
                                if (more) SvgIcon(GridIcon, faces.icon * 1.34f, WhiteLook.BlueDeep, 1.15f)
                                else FnFace(id, faces, tools.tagOn, if (wl) false else !displayRight, inkColor = ink)
                            }
                        }
                    }
                }
            }
        }
    }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(LAND_BASIC_GAP)) {
        if (displayRight) {
            LandNumberPad(onAction, mirrored = true, modifier = Modifier.weight(LAND_BASIC_PAD).fillMaxHeight())
            side(Modifier.weight(1f).fillMaxHeight())
        } else {
            side(Modifier.weight(1f).fillMaxHeight())
            LandNumberPad(onAction, mirrored = false, modifier = Modifier.weight(LAND_BASIC_PAD).fillMaxHeight())
        }
    }
}
