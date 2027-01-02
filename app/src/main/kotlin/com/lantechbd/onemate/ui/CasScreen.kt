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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.ChipGrid
import com.lantechbd.onemate.engine.Calc2
import com.lantechbd.onemate.engine.CalcException
import com.lantechbd.onemate.engine.Cas
import com.lantechbd.onemate.engine.CasExtra
import com.lantechbd.onemate.engine.CasSym
import com.lantechbd.onemate.engine.GraphMath
import com.lantechbd.onemate.engine.Polynomial
import com.lantechbd.onemate.engine.EqRow
import com.lantechbd.onemate.engine.Evaluator
import com.lantechbd.onemate.engine.laplace
import com.lantechbd.onemate.engine.limit
import com.lantechbd.onemate.engine.taylor
import com.lantechbd.onemate.engine.toExpressionText
import com.lantechbd.onemate.engine.ToolFmt
import java.math.BigDecimal
import java.math.MathContext

/** One mode of the Algebra tool: its chip title, the names of its extra boxes and their starting values. */
private class CasMode(val title: String, val params: List<String>, val defaults: List<String>, val hint: String)

private val casModes: List<CasMode>
    get() = listOf(
        CasMode(t("Simplify", "সরল"), emptyList(), emptyList(), t("Expands and tidies an expression of X, for example (X+1)²", "X এর রাশি খুলে সরল করে, যেমন (X+1)²")),
        CasMode(t("Factor", "উৎপাদক"), emptyList(), emptyList(), t("Splits a polynomial into factors, for example X²−1", "বহুপদীকে উৎপাদকে ভাঙে, যেমন X²−1")),
        CasMode("d/dx", emptyList(), emptyList(), t("Derivative, for example sin(X)×X²", "অন্তরজ, যেমন sin(X)×X²")),
        CasMode("∫dx", emptyList(), emptyList(), t("Indefinite integral, for example X×e^X", "অনির্দিষ্ট যোজন, যেমন X×e^X")),
        CasMode(t("Solve", "সমাধান"), emptyList(), emptyList(), t("Roots of the expression = 0, for example X²−X−1", "রাশি = 0 এর মূল, যেমন X²−X−1")),
        CasMode("Laplace", emptyList(), emptyList(), t("Laplace transform in s, for example X×e^(−X)", "s এ ল্যাপলাস রূপান্তর, যেমন X×e^(−X)")),
        CasMode("Taylor", listOf("a", "n"), listOf("0", "5"), t("Taylor series around X = a up to order n", "X = a এর চারপাশে n ঘাত পর্যন্ত টেলর শ্রেণি")),
        CasMode(t("Limit", "সীমা"), listOf("X →"), listOf("0"), t("Limit as X goes to a number (use +∞ or −∞ keys)", "X যে সংখ্যার দিকে যায় তার সীমা (+∞ বা −∞ চাপুন)")),
        CasMode("ODE", listOf("X₀", "Y₀", "X end"), listOf("0", "1", "1"), t("Solves Y′ = f(X, Y) from the start point; type f using X and Y", "Y′ = f(X, Y) সমাধান করে; f এ X ও Y ব্যবহার করুন")),
        CasMode(t("Sequence", "ক্রম"), listOf("n start", "first", "count"), listOf("1", "1", "10"), t("Each term from X = n and Y = the previous term", "প্রতিটি পদ X = n ও Y = আগের পদ থেকে")),
        CasMode("∫ a→b", listOf("a", "b"), listOf("0", "1"), t("Definite integral: exact when possible, plus the number", "নির্দিষ্ট যোজন: সম্ভব হলে সঠিক মান ও সংখ্যামান")),
        CasMode(t("Partial fr.", "আংশিক ভগ্নাংশ"), emptyList(), emptyList(), t("Type (top)÷(bottom), for example (3X+5)÷(X²+3X+2)", "(লব)÷(হর) লিখুন, যেমন (3X+5)÷(X²+3X+2)")),
        CasMode(t("Arc length", "চাপের দৈর্ঘ্য"), listOf("a", "b"), listOf("0", "1"), t("Length of the curve Y = f(X) from a to b", "Y = f(X) বক্ররেখার a থেকে b পর্যন্ত দৈর্ঘ্য")),
        CasMode(t("Volume", "আয়তন"), listOf("a", "b"), listOf("0", "1"), t("Solid made by turning Y = f(X) around the X axis (π∫f²)", "Y = f(X) কে X অক্ষের চারপাশে ঘোরালে যে ঘনবস্তু (π∫f²)")),
        CasMode(t("Between", "মাঝের ক্ষেত্র"), listOf("g(X)", "a", "b"), listOf("0", "0", "1"), t("Area between f(X) and g(X) from a to b", "f(X) ও g(X) এর মাঝের ক্ষেত্রফল, a থেকে b")),
        CasMode(t("System", "জোট"), listOf("g(X,Y) ="), listOf("X−Y−1"), t("Finds every solution of f(X,Y) = 0 and g(X,Y) = 0", "f(X,Y) = 0 ও g(X,Y) = 0 এর সব সমাধান")),
        CasMode(t("Gradient", "গ্রেডিয়েন্ট"), listOf("X =", "Y ="), listOf("1", "1"), t("∂f/∂X, ∂f/∂Y and the gradient length at a point", "একটি বিন্দুতে ∂f/∂X, ∂f/∂Y ও গ্রেডিয়েন্টের মান")),
        CasMode(t("Double ∫", "দ্বি-যোজন"), listOf("X a..b", "Y c..d"), listOf("0,1", "0,1"), t("Double integral of f(X,Y) over the box; write each range as a,b", "বাক্সের উপর f(X,Y) এর দ্বি-যোজন; প্রতিটি সীমা a,b আকারে লিখুন")),
        CasMode("GCD · LCM", emptyList(), emptyList(), t("Two polynomials separated by ;  for example (X²−1);(X²−X)", "দুটি বহুপদী ; দিয়ে আলাদা করে লিখুন, যেমন (X²−1);(X²−X)")),
        CasMode(t("Sym matrix", "সিম্বলিক ম্যাট্রিক্স"), emptyList(), emptyList(), t("2×2 or 3×3 with letters: rows with ;  entries with ,  for example A,B;C,D", "অক্ষরসহ ২×২ বা ৩×৩: সারি ; দিয়ে, ঘর , দিয়ে, যেমন A,B;C,D")),
        CasMode("Σ", listOf("from", "to"), listOf("1", "n"), t("Sum of f(X) for X from … to …; the end can be n for a formula", "f(X) এর যোগ, X এর সীমা … থেকে …; শেষ সীমায় n দিলে সূত্র পাবেন")),
        CasMode("Π", listOf("from", "to"), listOf("1", "5"), t("Product of f(X) for X from … to …", "f(X) এর গুণফল, X এর সীমা … থেকে …")),
        CasMode(t("ODE y′", "ODE y′"), emptyList(), emptyList(), t("Exact solution of Y′ = p(X)·Y + g(X), for example 2Y or Y+X", "Y′ = p(X)·Y + g(X) এর সঠিক সমাধান, যেমন 2Y বা Y+X")),
        CasMode(t("ODE y″", "ODE y″"), listOf("p", "q"), listOf("3", "2"), t("Exact solution of y″ + p·y′ + q·y = 0 (type 0 in the top box)", "y″ + p·y′ + q·y = 0 এর সঠিক সমাধান (উপরের ঘরে 0 লিখুন)")),
        CasMode(t("Fourier", "ফুরিয়ার"), listOf("L", "terms"), listOf("π", "3"), t("Fourier series coefficients of f(X) on −L … L", "−L … L এ f(X) এর ফুরিয়ার শ্রেণির সহগ")),
        CasMode(t("Z-trans.", "Z রূপান্তর"), emptyList(), emptyList(), t("Table: 1, n, n², 2^n, n×2^n, or a list like 1,2,3 (X is n)", "ছক: 1, n, n², 2^n, n×2^n, বা তালিকা যেমন 1,2,3 (X হলো n)")),
        CasMode(t("System 3", "জোট ৩"), listOf("g =", "h ="), listOf("X−Y−A", "X+Y+A−3"), t("Three equations f = g = h = 0 in X, Y and the letter A (third unknown)", "তিনটি সমীকরণ f = g = h = 0, অজানা X, Y ও অক্ষর A")),
    )

/** v0.1.454: the faint sample of each mode while the top box is empty (the values of the other boxes are the ones they start with). */
private val casSamples = listOf(
    "(X+1)²", "X²−1", "X³+2X", "3X²+2X", "X²−X−6", "X×e^(−X)", "e^X", "sin(X)÷X", "X+Y", "Y+2", "X²", "(3X+5)÷(X²+3X+2)", "X²", "X", "X",
    "X²+Y²−25", "X²×Y", "X×Y", "(X²−1);(X²−X)", "A,B;C,D", "X²", "X", "2Y", "0", "X", "n", "X×Y−A",
)

private fun plainX(text: String): String = text.replace('X', 'x').replace('Y', 'y').replace('A', 'a').replace('B', 'b').replace('C', 'c').replace('D', 'd').replace('F', 'f')

private fun lines(vararg s: String): List<EqRow> = s.map { ToolFmt.note("", it) }

/** Evaluates an expression of X and Y with the calculator evaluator. */
internal fun twoVar(expr: String, angle: Int, ans: BigDecimal?, memory: Map<String, BigDecimal>): (Double, Double) -> Double {
    val closed = ExprEdit.closed(expr)
    return { x, y ->
        Evaluator.evaluate(closed, angle == 0, ans, angle == 2, memory + mapOf("X" to BigDecimal(x, MathContext(17)), "Y" to BigDecimal(y, MathContext(17)))).toDouble()
    }
}

private fun number(text: String, ans: BigDecimal?, memory: Map<String, BigDecimal>): Double? {
    if (text == "∞") return Double.POSITIVE_INFINITY
    if (text == "−∞") return Double.NEGATIVE_INFINITY
    if (text.isBlank()) return null
    return try { Evaluator.evaluate(ExprEdit.closed(text), true, ans, false, memory).toDouble() } catch (e: Exception) { null }
}

/** Runs one mode and gives the answer lines (the plain text of each is shown; numeric ones can be sent to the calculator). */
private fun runMode(mode: Int, expr: String, params: List<String>, angle: Int, ans: BigDecimal?, memory: Map<String, BigDecimal>): List<EqRow> {
    if (expr.isBlank() && mode != 23) return emptyList()
    try {
        val cas = Cas()
        when (mode) {
            0 -> return lines(cas.show(cas.parse(plainX(expr))))
            1 -> return lines(cas.factor(cas.parse(plainX(expr))))
            2 -> return lines(cas.show(cas.diff(cas.parse(plainX(expr))))) + CasExtra.steps(plainX(expr), true).map { ToolFmt.note("", it) }
            3 -> return lines(cas.print(cas.integrate(cas.parse(plainX(expr)))) + " + C") + CasExtra.steps(plainX(expr), false).map { ToolFmt.note("", it) }
            4 -> {
                if (expr.any { it in "ABCDF" }) return CasSym.solveParameters(plainX(expr)).map { ToolFmt.note("", it) }
                val roots = cas.solveText(cas.parse(plainX(expr)))
                val steps = CasExtra.quadraticSteps(plainX(expr)).map { ToolFmt.note("", it) }
                // Numeric values of the real roots, so they can be sent to the calculator
                val numbers = ArrayList<EqRow>()
                cas.uni(cas.parse(plainX(expr)))?.let { poly ->
                    if (poly.size in 2..9 && !poly.last().isZero()) {
                        Polynomial.roots(poly.map { it.toDouble() }).first.sorted().forEachIndexed { i, v -> numbers.add(ToolFmt.row("x${i + 1} ≈", ToolFmt.snap(v, 1.0), 10)) }
                    }
                }
                return if (roots.isEmpty()) lines(t("No answer found", "উত্তর পাওয়া যায়নি")) else steps + roots.mapIndexed { i, s -> ToolFmt.note("x${i + 1}", s) } + numbers
            }
            5 -> {
                val p = cas.laplace(cas.parse(plainX(expr)))
                cas.varName = "s"
                return lines(cas.show(p))
            }
            6 -> {
                val a = number(params[0], ans, memory) ?: 0.0
                val n = (number(params[1], ans, memory) ?: 5.0).toInt().coerceIn(1, 12)
                val (_, text) = cas.taylor(cas.parse(plainX(expr)), a, n)
                return lines(text)
            }
            7 -> {
                val a = number(params[0], ans, memory) ?: return lines(t("Type the number X goes to", "X যে সংখ্যার দিকে যায় তা লিখুন"))
                val text = cas.limit(cas.parse(plainX(expr)), a)
                val numeric = text.toBigDecimalOrNull()?.let { ToolFmt.clean(it).toExpressionText() }
                return listOf(EqRow("", text, numeric))
            }
            8 -> {
                val x0 = number(params[0], ans, memory) ?: 0.0
                val y0 = number(params[1], ans, memory) ?: 0.0
                val xe = number(params[2], ans, memory) ?: return lines(t("Type where X ends", "X কোথায় শেষ তা লিখুন"))
                val f = twoVar(expr, angle, ans, memory)
                val y = Calc2.rungeKutta(f, x0, y0, xe)
                return listOf(ToolFmt.row("Y(" + ToolFmt.text(ToolFmt.fromDouble(xe, 8)) + ")", y))
            }
            10 -> {
                val a = number(params[0], ans, memory) ?: 0.0
                val b = number(params[1], ans, memory) ?: 1.0
                return CasExtra.definite(plainX(expr), a, b).map { ToolFmt.note("", it) }
            }
            11 -> return CasExtra.partialFractions(plainX(expr)).map { ToolFmt.note("", it) }
            12 -> {
                val a = number(params[0], ans, memory) ?: 0.0
                val b = number(params[1], ans, memory) ?: 1.0
                val f = exprAsFunction(expr, angle, ans, memory)
                return listOf(ToolFmt.row("L", CasExtra.arcLength(f, a, b), 9))
            }
            13 -> {
                val a = number(params[0], ans, memory) ?: 0.0
                val b = number(params[1], ans, memory) ?: 1.0
                val f = exprAsFunction(expr, angle, ans, memory)
                val v = Math.PI * GraphMath.area({ x -> val y = f(x); y * y }, a, b)
                return listOf(ToolFmt.row("V", v, 9))
            }
            14 -> {
                val a = number(params[1], ans, memory) ?: 0.0
                val b = number(params[2], ans, memory) ?: 1.0
                val f = exprAsFunction(expr, angle, ans, memory)
                val g = exprAsFunction(params[0], angle, ans, memory)
                val total = GraphMath.area({ x -> Math.abs(f(x) - g(x)) }, a, b)
                val signed = GraphMath.area({ x -> f(x) - g(x) }, a, b)
                return listOf(ToolFmt.row(t("Area", "ক্ষেত্র"), total, 9), ToolFmt.row("∫(f−g)", signed, 9))
            }
            15 -> {
                val f = twoVar(expr, angle, ans, memory)
                val g = twoVar(params[0], angle, ans, memory)
                val sols = CasExtra.system(f, g)
                if (sols.isEmpty()) return lines(t("No solution found", "সমাধান পাওয়া যায়নি"))
                val rows = ArrayList<EqRow>()
                sols.forEachIndexed { i, (x, y) ->
                    rows.add(ToolFmt.row("x" + (i + 1), ToolFmt.snap(x, 1.0), 9))
                    rows.add(ToolFmt.row("y" + (i + 1), ToolFmt.snap(y, 1.0), 9))
                }
                return rows
            }
            16 -> {
                val x0 = number(params[0], ans, memory) ?: 0.0
                val y0 = number(params[1], ans, memory) ?: 0.0
                val f = twoVar(expr, angle, ans, memory)
                val h = 1e-5
                val fx = (f(x0 + h, y0) - f(x0 - h, y0)) / (2 * h)
                val fy = (f(x0, y0 + h) - f(x0, y0 - h)) / (2 * h)
                return listOf(ToolFmt.row("∂f/∂X", ToolFmt.snap(fx, 1.0), 8), ToolFmt.row("∂f/∂Y", ToolFmt.snap(fy, 1.0), 8), ToolFmt.row("|∇f|", Math.sqrt(fx * fx + fy * fy), 8))
            }
            26 -> {
                fun three(text: String): (Double, Double, Double) -> Double {
                    val closed = ExprEdit.closed(text)
                    return { x, y, z -> Evaluator.evaluate(closed, angle == 0, ans, angle == 2, memory + mapOf("X" to BigDecimal(x, MathContext(17)), "Y" to BigDecimal(y, MathContext(17)), "A" to BigDecimal(z, MathContext(17)))).toDouble() }
                }
                val sols = CasExtra.system3(listOf(three(expr), three(params[0]), three(params[1])))
                if (sols.isEmpty()) return lines(t("No solution found", "সমাধান পাওয়া যায়নি"))
                val rows = ArrayList<EqRow>()
                sols.forEachIndexed { i, (x, y, z) ->
                    rows.add(ToolFmt.row("x" + (i + 1), ToolFmt.snap(x, 1.0), 9))
                    rows.add(ToolFmt.row("y" + (i + 1), ToolFmt.snap(y, 1.0), 9))
                    rows.add(ToolFmt.row("a" + (i + 1), ToolFmt.snap(z, 1.0), 9))
                }
                return rows
            }
            18 -> return CasExtra.polyGcdLcm(plainX(expr)).map { ToolFmt.note("", it) }
            19 -> return CasSym.matrix(plainX(expr)).map { ToolFmt.note("", it) }
            20, 21 -> return CasSym.series(plainX(expr), params[0], params[1], mode == 21).map { ToolFmt.note("", it) }
            22 -> return CasSym.ode(plainX(expr)).map { ToolFmt.note("", it) }
            23 -> return CasSym.ode2(number(params[0], ans, memory) ?: 0.0, number(params[1], ans, memory) ?: 0.0).map { ToolFmt.note("", it) }
            24 -> {
                val f = exprAsFunction(expr, angle, ans, memory)
                val half = number(params[0], ans, memory) ?: Math.PI
                val terms = (number(params[1], ans, memory) ?: 3.0).toInt().coerceIn(1, 6)
                return CasSym.fourier(f, half, terms).map { (label, v) -> ToolFmt.row(label, v, 9) }
            }
            25 -> return CasSym.zTransform(plainX(expr)).map { ToolFmt.note("", it) }
            17 -> {
                fun range(text: String): Pair<Double, Double> {
                    val parts = text.split(",", ";")
                    val lo = number(parts.getOrElse(0) { "0" }, ans, memory) ?: 0.0
                    val hi = number(parts.getOrElse(1) { "1" }, ans, memory) ?: 1.0
                    return lo to hi
                }
                val (xa, xb) = range(params[0])
                val (ya, yb) = range(params[1])
                val f = twoVar(expr, angle, ans, memory)
                val n = 120
                val hx = (xb - xa) / n
                val hy = (yb - ya) / n
                var sum = 0.0
                for (i in 0..n) for (j in 0..n) {
                    val wx = if (i == 0 || i == n) 1 else if (i % 2 == 1) 4 else 2
                    val wy = if (j == 0 || j == n) 1 else if (j % 2 == 1) 4 else 2
                    sum += wx * wy * f(xa + i * hx, ya + j * hy)
                }
                return listOf(ToolFmt.row("∬", sum * hx * hy / 9, 9))
            }
            else -> {
                val start = (number(params[0], ans, memory) ?: 1.0).toInt()
                val first = number(params[1], ans, memory) ?: 0.0
                val count = (number(params[2], ans, memory) ?: 10.0).toInt().coerceIn(1, 40)
                val f = twoVar(expr, angle, ans, memory)
                val terms = Calc2.sequence(f, start, first, count)
                val rows = ArrayList<EqRow>()
                terms.forEachIndexed { i, v -> rows.add(ToolFmt.row("a(" + (start + i) + ")", v, 10)) }
                rows.add(ToolFmt.row("Σ", terms.sum(), 10))
                return rows
            }
        }
    } catch (e: CalcException) {
        return lines(e.message ?: "Math error")
    } catch (e: ArithmeticException) {
        return lines(t("Math error", "গণনার ভুল"))
    } catch (e: NumberFormatException) {
        return lines(t("Math error", "গণনার ভুল"))
    }
}

/** The Algebra tool: symbolic work (simplify, factor, derivative, integral, solve, Laplace, Taylor, limit) plus ODE and sequences. */
@Composable
internal fun CasScreen(angle: Int, ans: BigDecimal?, memory: Map<String, BigDecimal>, onBack: () -> Unit, onUse: (String) -> Unit) {
    val ambText = GColors.AmberText
    var mode by remember { mutableStateOf(0) }
    var active by remember { mutableStateOf(0) }
    // Box 0 is the expression; the rest are the parameters of the chosen mode
    val texts = remember { mutableStateListOf("", "", "", "") }
    val m = casModes[mode]

    fun selectMode(i: Int) {
        mode = i; active = 0
        val d = casModes[i].defaults
        for (k in 1..3) texts[k] = d.getOrElse(k - 1) { "" }
    }

    var shown by remember { mutableStateOf<List<EqRow>>(emptyList()) }
    fun paramsNow(): List<String> = m.params.indices.map { i -> texts[i + 1].ifEmpty { m.defaults.getOrElse(i) { "" } } }
    val pad = rememberPadSwitch()
    fun compute() { shown = runMode(mode, texts[0], paramsNow(), angle, ans, memory) }
    // v0.1.454: until an expression is typed the page shows a sample with its answer, faint
    val demoOn = texts[0].isEmpty() && shown.isEmpty()
    var demoRows by remember { mutableStateOf<List<EqRow>>(emptyList()) }
    val demoKey = if (demoOn) mode.toString() + "|" + paramsNow().joinToString("|") else ""
    androidx.compose.runtime.LaunchedEffect(demoKey) {
        demoRows = emptyList()
        if (demoKey.isNotEmpty()) {
            val p = paramsNow()
            demoRows = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { runMode(mode, casSamples.getOrElse(mode) { "X" }, p, angle, ans, memory) }
        }
    }
    // The answer is also kept in the history
    RecordHistory(
        t("Algebra", "বীজগণিত"), m.title,
        texts[0] + (if (m.params.isEmpty()) "" else "  " + m.params.mapIndexed { i, l -> l + " " + texts[i + 1] }.joinToString(", ")),
        shown.joinToString(";  ") { it.label + " = " + it.text },
    )

    val page = rememberChromePage()
    ChromePageHost(page, t("Algebra", "বীজগণিত"), header = { onExport ->
        ToolHeader(t("Algebra", "বীজগণিত"), onBack, toolHelp("cas"), refIcon = !ChipGrid.hasPicker(casModes.size), onExport = onExport, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on)
    }) {
        // The chips move up with the page (v0.1.258)
        ToolChips(casModes.map { it.title }, mode, compact = true) { selectMode(it); shown = emptyList() }
        Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val exprLabel = when (mode) { 8 -> "Y′ ="; 9, 15, 16, 17 -> "f(X, Y) ="; 26 -> "f(X, Y, A) ="; 18 -> "(p);(q)"; 19 -> "matrix"; 22 -> "Y′ ="; 23 -> "0"; 25 -> "x(n) ="; 11 -> "(top)÷(bottom)"; else -> "f(X) =" }
            ExprBox(exprLabel, texts[0], if (texts[0].isEmpty()) casSamples.getOrElse(mode) { "" } else "", pad.open && active == 0, Modifier.fillMaxWidth().keypadTouch(), demo = true) { active = 0; pad.open = true }
            if (m.params.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    m.params.forEachIndexed { i, label -> ExprBox(label, texts[i + 1], m.defaults.getOrElse(i) { "" }, pad.open && active == i + 1, Modifier.weight(1f).keypadTouch()) { active = i + 1; pad.open = true } }
                }
            }
            if (mode == 7) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (label in listOf("+∞", "−∞")) {
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(GColors.Surface).clickable { texts[1] = label.replace("+", ""); active = 1 }.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) { BasicText(label, style = TextStyle(color = ambText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)) }
                    }
                }
            }
            BasicText(m.hint, modifier = Modifier.padding(start = 4.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
            if (demoOn) {
                DemoLine(t("The faint text is a sample. Type your own, then press =.", "আবছা লেখাটি নমুনা। নিজেরটা লিখে = চাপুন।"))
                for (row in demoRows.take(4)) {
                    Box(Modifier.fillMaxWidth().faint(true).clip(RoundedCornerShape(12.dp)).background(GColors.Surface).padding(horizontal = 12.dp, vertical = 8.dp)) {
                        ToolResultLine(row, { }, big = true)
                    }
                }
            }
            for (row in shown) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(GColors.Surface).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    ToolResultLine(row, onUse, big = true)
                }
            }
        }
        PadDock(pad) { ExprPad(
            userFunctions = false,
            onKey = { k ->
                // Only the plain value boxes take the infinity text; the pad keys edit normally
                texts[active] = if (texts[active] == "∞" || texts[active] == "−∞") ExprEdit.key("", k) else ExprEdit.key(texts[active], k)
            },
            onBack = { texts[active] = if (texts[active] == "∞" || texts[active] == "−∞") "" else ExprEdit.back(texts[active]) },
            onClear = { texts[active] = "" },
            onClearAll = { for (i in texts.indices) texts[i] = "" },
            onDone = { compute(); pad.open = false },
            doneLabel = "=",
            allowEquals = false,
            extraVariables = when (mode) {
                0, 1, 2, 3, 4, 10, 11, 18, 19, 20, 21, 25 -> listOf("A", "B", "C", "D", "n", ",", ";")
                22 -> listOf("Y", "A", "B", "C", "D")
                8, 9, 15, 16, 17 -> listOf("Y")
                26 -> listOf("Y", "A")
                else -> emptyList()
            },
        ) }
    }
}
