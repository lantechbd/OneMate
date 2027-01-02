package com.lantechbd.onemate.ui

import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.width
import com.lantechbd.onemate.engine.GraphHandOff
import com.lantechbd.onemate.engine.DisplayTuning
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.CalcException
import com.lantechbd.onemate.engine.EqRow
import com.lantechbd.onemate.engine.Evaluator
import com.lantechbd.onemate.engine.GraphMath
import com.lantechbd.onemate.engine.ToolFmt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.math.MathContext

/** An expression of X as a function of a double; a value that cannot be found is NaN. */
internal fun exprAsFunction(expr: String, angle: Int, ans: BigDecimal?, memory: Map<String, BigDecimal>): (Double) -> Double {
    if (expr.isBlank()) return { Double.NaN }
    val closed = ExprEdit.closed(expr)
    return { x ->
        try {
            Evaluator.evaluate(closed, angle == 0, ans, angle == 2, memory + ("X" to BigDecimal(x, MathContext(17)))).toDouble()
        } catch (e: CalcException) {
            Double.NaN
        } catch (e: ArithmeticException) {
            Double.NaN
        } catch (e: NumberFormatException) {
            Double.NaN
        }
    }
}

private val GRAPH_COLORS = listOf(Color(0xFFFFB020), Color(0xFF4FC3F7), Color(0xFF81C784))
private const val SAMPLES = 420

/**
 * The Graph tool: up to three functions of X drawn in a window that can be moved with a finger, zoomed with two
 * fingers or with the keys, traced with a tap, and searched for roots, lowest and highest points and crossings.
 */
@Composable
fun GraphScreen(angle: Int, ans: BigDecimal?, memory: Map<String, BigDecimal>, onBack: () -> Unit, onUse: (String) -> Unit) {
    val ambText = GColors.AmberText
    // A curve sent from the Statistics tool is drawn at once
    val handed = remember { GraphHandOff.take() }
    var tab by remember { mutableStateOf(if (handed != null) 1 else 0) }
    var active by remember { mutableStateOf(0) }
    val texts = remember { mutableStateListOf(handed?.expr ?: "", "", "", "", "", "", "") }
    var xMin by remember { mutableStateOf(handed?.xMin ?: -10.0) }
    var xMax by remember { mutableStateOf(handed?.xMax ?: 10.0) }
    var yMin by remember { mutableStateOf(handed?.yMin ?: -6.0) }
    var yMax by remember { mutableStateOf(handed?.yMax ?: 6.0) }
    var traceX by remember { mutableStateOf<Double?>(null) }
    var samples by remember { mutableStateOf<List<DoubleArray>>(emptyList()) }
    var found by remember { mutableStateOf<List<EqRow>>(emptyList()) }
    var info by remember { mutableStateOf("") }
    // 0 = y = f(x), 1 = polar r = f(θ), 2 = parametric x(t), y(t), 3 = implicit f(x, y) = 0
    var gmode by remember { mutableStateOf(0) }
    // Value of the variable A for the slider (null = use the memory value)
    var aSlider by remember { mutableStateOf<Double?>(null) }
    // Range of the angle (polar) or the parameter t (parametric): index into spanChoices, a multiple of 2π
    var spanIndex by remember { mutableStateOf(1) }
    var shade by remember { mutableStateOf(false) }
    var curves by remember { mutableStateOf<List<DoubleArray>>(emptyList()) }
    val scope = rememberCoroutineScope()
    val liveMemory = if (aSlider != null) memory + ("A" to BigDecimal(aSlider!!, MathContext(12))) else memory

    // v0.1.454: until a function is typed the page draws a sample, faint
    val demoOn = texts.take(3).all { it.isBlank() }
    val sample = when (gmode) {
        1 -> listOf("2+2×cos(X)", "", "")
        2 -> listOf("X²÷4−4", "X", "")
        3 -> listOf("X²+Y²−16", "", "")
        4 -> listOf("(X²−Y²)÷12", "", "")
        else -> listOf("X²−4", "X+1", "")
    }
    val exprs: List<String> = if (demoOn) sample else texts.take(3)

    // The result picture: the first function drawn with the same range (y = f(x) mode), with the special points found
    run {
        val first = texts[0]
        val data = if (demoOn || first.isBlank()) null else {
            val range = com.lantechbd.onemate.engine.ResultScenes.fmt(xMin) + " … " + com.lantechbd.onemate.engine.ResultScenes.fmt(xMax)
            ResultData(
                t("Graph", "গ্রাফ"), t("Function graph", "ফাংশনের গ্রাফ"),
                texts.take(3).mapIndexedNotNull { i, e -> if (e.isBlank()) null else "f" + (i + 1) to e },
                listOf(t("x range", "x সীমা") to range) + found.map { it.label to it.text },
                null, emptyList(),
                if (gmode == 0) listOf<Pair<String, (Boolean) -> List<com.lantechbd.onemate.engine.Shape>?>>(
                    t("Graph", "গ্রাফ") to { dark ->
                        val f = exprAsFunction(first, angle, ans, liveMemory)
                        com.lantechbd.onemate.engine.MoreScenes.functionGraph({ x -> f(x) }, xMin, xMax, emptyList(), dark)
                    },
                ) else emptyList(),
            )
        }
        ReportResult(data)
    }

    val key = exprs.joinToString("\u0001") + "|" + xMin + "|" + xMax + "|" + angle + "|" + gmode + "|" + aSlider + "|" + spanIndex + (if (gmode == 3) "|" + yMin + "|" + yMax else "")
    LaunchedEffect(key, tab) {
        if (tab == 1 || demoOn) {
            val lo = xMin
            val hi = xMax
            val list = exprs
            val mem = liveMemory
            val mode = gmode
            val yLo = yMin
            val yHi = yMax
            if (mode == 4) {
                samples = emptyList()
                curves = emptyList()
            } else if (mode == 0) {
                samples = withContext(Dispatchers.Default) { list.map { e -> GraphMath.sample(exprAsFunction(e, angle, ans, mem), lo, hi, SAMPLES) } }
                curves = emptyList()
            } else {
                samples = emptyList()
                curves = withContext(Dispatchers.Default) { buildCurves(mode, list, angle, ans, mem, lo, hi, yLo, yHi, spanChoices[spanIndex]) }
            }
        }
    }

    fun fn(i: Int) = exprAsFunction(exprs[i], angle, ans, liveMemory)
    fun fmt(d: Double) = ToolFmt.text(ToolFmt.fromDouble(d, 8))

    fun applyWindow() {
        fun num(i: Int): Double? = if (texts[i].isBlank()) null else try { Evaluator.evaluate(ExprEdit.closed(texts[i]), true, ans, false, memory).toDouble() } catch (e: Exception) { null }
        val a = num(3) ?: xMin
        val b = num(4) ?: xMax
        val c = num(5) ?: yMin
        val d = num(6) ?: yMax
        if (a < b) { xMin = a; xMax = b }
        if (c < d) { yMin = c; yMax = d }
    }

    fun zoom(factor: Double) {
        val cx = (xMin + xMax) / 2
        val cy = (yMin + yMax) / 2
        val hx = (xMax - xMin) / 2 * factor
        val hy = (yMax - yMin) / 2 * factor
        xMin = cx - hx; xMax = cx + hx; yMin = cy - hy; yMax = cy + hy
    }

    fun areaBetween() {
        val lo = xMin
        val hi = xMax
        val f = fn(0)
        val g = if (exprs[1].isNotBlank()) fn(1) else { _: Double -> 0.0 }
        val signed = GraphMath.area({ x -> f(x) - g(x) }, lo, hi)
        val total = GraphMath.area({ x -> Math.abs(f(x) - g(x)) }, lo, hi)
        found = listOf(ToolFmt.row("∫", ToolFmt.fromDouble(signed, 9)), ToolFmt.row(t("Area", "ক্ষেত্র"), ToolFmt.fromDouble(total, 9)))
        info = ""
        shade = true
    }

    fun fitY() {
        var lo = Double.POSITIVE_INFINITY
        var hi = Double.NEGATIVE_INFINITY
        samples.forEachIndexed { i, arr ->
            if (exprs[i].isNotBlank()) arr.forEach { v -> if (!v.isNaN() && Math.abs(v) < 1e9) { lo = Math.min(lo, v); hi = Math.max(hi, v) } }
        }
        if (lo.isFinite() && hi.isFinite()) {
            val pad = Math.max((hi - lo) * 0.1, 0.5)
            yMin = lo - pad; yMax = hi + pad
        }
    }

    val pad = rememberPadSwitch()
    fun search(kind: Int) {
        val lo = xMin
        val hi = xMax
        val i = active.coerceIn(0, 2)
        val j = if (i == 0) 1 else 0
        scope.launch {
            val result: List<EqRow> = withContext(Dispatchers.Default) {
                when (kind) {
                    0 -> GraphMath.roots(fn(i), lo, hi).take(6).mapIndexed { n, r -> ToolFmt.row("x${"₁₂₃₄₅₆"[n]}", ToolFmt.fromDouble(ToolFmt.snap(r, hi - lo))) }
                    1, 2 -> GraphMath.extreme(fn(i), lo, hi, kind == 2)?.let { (x, y) -> listOf(ToolFmt.row("x", ToolFmt.fromDouble(x, 9)), ToolFmt.row("y", ToolFmt.fromDouble(y, 9))) } ?: emptyList()
                    else -> {
                        val f = fn(i)
                        val g = fn(j)
                        GraphMath.roots({ x -> f(x) - g(x) }, lo, hi).take(4).flatMap { x ->
                            listOf(ToolFmt.row("x", ToolFmt.fromDouble(x, 9)), ToolFmt.row("y", ToolFmt.fromDouble(f(x), 9)))
                        }
                    }
                }
            }
            found = result
            info = if (result.isEmpty()) t("Nothing found in this window", "এই উইন্ডোতে কিছু পাওয়া যায়নি") else ""
        }
    }

    // v0.1.264: the page exports like every standard page
    val page = rememberChromePage()
    ChromePageHost(page, t("Graph", "গ্রাফ"), header = { onExport -> ToolHeader(t("Graph", "গ্রাফ"), onBack, toolHelp("graph"), onExport = onExport, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on) }) {
        ToolTabs(listOf(t("Functions", "ফাংশন"), t("Graph", "গ্রাফ")), tab) { tab = it }
        if (tab == 0) ToolChips(listOf("y = f(x)", "r = f(θ)", "x(t), y(t)", "f(x, y) = 0", "z = f(x, y)"), gmode) { gmode = it }

        if (tab == 0) {
            val labels = when (gmode) {
                1 -> listOf("r1(θ) =", "r2(θ) =", "r3(θ) =", "X min", "X max", "Y min", "Y max")
                2 -> listOf("x(t) =", "y(t) =", "(not used)", "X min", "X max", "Y min", "Y max")
                3 -> listOf("f(X, Y) =", "g(X, Y) =", "h(X, Y) =", "X min", "X max", "Y min", "Y max")
                4 -> listOf("z = f(X, Y)", "(not used)", "(not used)", "X min", "X max", "Y min", "Y max")
                else -> listOf("Y1 =", "Y2 =", "Y3 =", "X min", "X max", "Y min", "Y max")
            }
            Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0..2) ExprBox(labels[i], texts[i], if (demoOn && sample[i].isNotEmpty()) sample[i] else if (gmode == 4 && i > 0 || gmode == 2 && i == 2) "—" else t("may stay empty", "না দিলেও চলে"), pad.open && i == active, Modifier.fillMaxWidth().keypadTouch(), demo = demoOn && sample[i].isNotEmpty()) { active = i; pad.open = true }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExprBox(labels[3], texts[3], fmt(xMin), pad.open && active == 3, Modifier.weight(1f).keypadTouch()) { active = 3; pad.open = true }
                    ExprBox(labels[4], texts[4], fmt(xMax), pad.open && active == 4, Modifier.weight(1f).keypadTouch()) { active = 4; pad.open = true }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExprBox(labels[5], texts[5], fmt(yMin), pad.open && active == 5, Modifier.weight(1f).keypadTouch()) { active = 5; pad.open = true }
                    ExprBox(labels[6], texts[6], fmt(yMax), pad.open && active == 6, Modifier.weight(1f).keypadTouch()) { active = 6; pad.open = true }
                }
                BasicText(
                    t("Type a function of X, for example X²−4 or sin(X). The window boxes are optional. Angles follow DEG/RAD: use RAD for the usual sine curve.",
                        "X এর একটা ফাংশন লিখুন, যেমন X²−4 বা sin(X)। উইন্ডোর ঘরগুলো না দিলেও চলে। কোণ DEG/RAD অনুযায়ী চলে: সাধারণ সাইন রেখার জন্য RAD দিন।"),
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                    style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily),
                )
                if (demoOn) {
                    DemoLine(t("The faint text is a sample. Type your own function.", "আবছা লেখাটি নমুনা। নিজের ফাংশন লিখুন।"))
                    if (gmode != 4) SamplePicture(samples, curves, xMin, xMax, yMin, yMax)
                }
            }
            PicturePeek()
            PadDock(pad) { ExprPad(
                onKey = { k -> texts[active] = ExprEdit.key(texts[active], k) },
                onBack = { texts[active] = ExprEdit.back(texts[active]) },
                onClear = { texts[active] = "" },
                onClearAll = { for (i in texts.indices) texts[i] = "" },
                onDone = { pad.open = false; applyWindow(); traceX = null; found = emptyList(); info = ""; tab = 1 },
                doneLabel = t("Graph", "গ্রাফ"),
                allowEquals = false,
            ) }
        } else if (gmode == 4) {
            if (demoOn) DemoLine(t("This is a sample. Type your own function on the Functions tab.", "এটি নমুনা। \"ফাংশন\" ঘরে নিজের ফাংশন লিখুন।"))
            Graph3D(
                f = twoVar(exprs[0], angle, ans, liveMemory), key = exprs[0] + "|" + angle + "|" + aSlider,
                xMin = xMin, xMax = xMax, yMin = yMin, yMax = yMax,
                modifier = Modifier.weight(1f).fillMaxWidth().faint(demoOn).clip(RoundedCornerShape(12.dp)).background(GColors.Surface),
            )
            if (DisplayTuning.usesVariableA(texts[0])) SliderOfA(aSlider ?: memory["A"]?.toDouble() ?: 0.0) { aSlider = it }
        } else {
            if (demoOn) DemoLine(t("This is a sample. Type your own function on the Functions tab.", "এটি নমুনা। \"ফাংশন\" ঘরে নিজের ফাংশন লিখুন।"))
            Box(Modifier.weight(1f).fillMaxWidth().faint(demoOn).clip(RoundedCornerShape(12.dp)).background(GColors.Surface)) {
                Canvas(
                    Modifier.fillMaxSize()
                        // Mouse wheel: zoom about the point under the pointer
                        .wheelArea(onWheel = { dp, at ->
                            val zoom = com.lantechbd.onemate.engine.MouseWheel.zoom(dp)
                            val sx = xMax - xMin
                            val sy = yMax - yMin
                            val px = xMin + sx * at.x
                            val py = yMax - sy * at.y
                            val nsx = sx / zoom
                            val nsy = sy / zoom
                            val nx0 = px - nsx * at.x
                            val ny1 = py + nsy * at.y
                            xMin = nx0; xMax = nx0 + nsx; yMax = ny1; yMin = ny1 - nsy
                        })
                        .mouseGrab()
                        .ownsPinch()
                        .pointerInput(Unit) {
                            detectTransformGestures { centroid, pan, zoom, _ ->
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                val sx = xMax - xMin
                                val sy = yMax - yMin
                                // The point under the fingers stays where it is while the window zooms
                                val px = xMin + sx * centroid.x / w
                                val py = yMax - sy * centroid.y / h
                                val nsx = sx / zoom
                                val nsy = sy / zoom
                                val nx0 = px - nsx * centroid.x / w - pan.x / w * nsx
                                val ny1 = py + nsy * centroid.y / h + pan.y / h * nsy
                                xMin = nx0; xMax = nx0 + nsx; yMax = ny1; yMin = ny1 - nsy
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures { p -> traceX = xMin + (xMax - xMin) * p.x / size.width }
                        },
                ) {
                    val w = size.width
                    val h = size.height
                    val sx = xMax - xMin
                    val sy = yMax - yMin
                    fun px(x: Double) = ((x - xMin) / sx * w).toFloat()
                    fun py(y: Double) = (h - (y - yMin) / sy * h).toFloat()
                    val grid = Color(0x22888888)
                    val axis = Color(0x99888888)
                    val gx = GraphMath.niceStep(sx)
                    var x = Math.ceil(xMin / gx) * gx
                    var guard = 0
                    while (x <= xMax && guard++ < 60) { drawLine(grid, Offset(px(x), 0f), Offset(px(x), h), 1f); x += gx }
                    val gy = GraphMath.niceStep(sy)
                    var y = Math.ceil(yMin / gy) * gy
                    guard = 0
                    while (y <= yMax && guard++ < 60) { drawLine(grid, Offset(0f, py(y)), Offset(w, py(y)), 1f); y += gy }
                    if (yMin <= 0 && yMax >= 0) drawLine(axis, Offset(0f, py(0.0)), Offset(w, py(0.0)), 2.5f)
                    if (xMin <= 0 && xMax >= 0) drawLine(axis, Offset(px(0.0), 0f), Offset(px(0.0), h), 2.5f)
                    samples.forEachIndexed { k, arr ->
                        if (k >= 3 || exprs[k].isBlank()) return@forEachIndexed
                        for (i in 1 until arr.size) {
                            val a = arr[i - 1]
                            val b = arr[i]
                            if (a.isNaN() || b.isNaN()) continue
                            // A very tall step is a jump (a pole), not a line
                            if (Math.abs(b - a) > sy * 3) continue
                            val x0 = xMin + sx * (i - 1) / (arr.size - 1)
                            val x1 = xMin + sx * i / (arr.size - 1)
                            drawLine(GRAPH_COLORS[k], Offset(px(x0), py(a)), Offset(px(x1), py(b)), 4f)
                        }
                    }
                    if (shade && gmode == 0 && samples.isNotEmpty()) {
                        // Colour the strip between Y1 and Y2 (or Y1 and the axis when Y2 is empty)
                        val a1 = samples[0]
                        val a2 = if (exprs[1].isNotBlank()) samples[1] else null
                        for (i in a1.indices step 2) {
                            val va = a1[i]
                            val vb = a2?.get(i) ?: 0.0
                            if (va.isNaN() || vb.isNaN()) continue
                            val xx = xMin + sx * i / (a1.size - 1)
                            drawLine(Color(0x33FFB020), Offset(px(xx), py(va)), Offset(px(xx), py(vb)), 3f)
                        }
                    }
                    if (shade && gmode == 3 && exprs[0].isNotBlank()) {
                        // Inequality f(X, Y) < 0: colour the squares where the first equation is negative
                        val fz = twoVar(exprs[0], angle, ans, liveMemory)
                        val cols = 60
                        val rows = 45
                        for (i in 0 until cols) for (j in 0 until rows) {
                            val xx = xMin + sx * (i + 0.5) / cols
                            val yy = yMin + sy * (j + 0.5) / rows
                            val v = try { fz(xx, yy) } catch (e: Exception) { Double.NaN }
                            if (!v.isNaN() && v < 0) drawRect(Color(0x33FFB020), Offset(px(xMin + sx * i / cols), py(yMin + sy * (j + 1) / rows)), androidx.compose.ui.geometry.Size(w / cols + 1f, h / rows + 1f))
                        }
                    }
                    curves.forEachIndexed { k, flat ->
                        var i = 0
                        while (i + 3 < flat.size) {
                            val ax = flat[i]; val ay = flat[i + 1]; val bx = flat[i + 2]; val by = flat[i + 3]
                            i += 4
                            if (ax.isNaN() || ay.isNaN() || bx.isNaN() || by.isNaN()) continue
                            drawLine(GRAPH_COLORS[k % 3], Offset(px(ax), py(ay)), Offset(px(bx), py(by)), 4f)
                        }
                    }
                    traceX?.let { tx ->
                        drawLine(Color(0x88FFFFFF), Offset(px(tx), 0f), Offset(px(tx), h), 1.5f)
                    }
                }
            }
            val tr = traceX
            val traceText = if (tr == null) "" else "x = " + fmt(tr) + (0..2).filter { exprs[it].isNotBlank() }.joinToString("") { k -> "    Y${k + 1} = " + fn(k)(tr).let { v -> if (v.isNaN()) "—" else fmt(v) } }
            BasicText(
                if (traceText.isNotEmpty()) traceText else t("Window: x ", "উইন্ডো: x ") + fmt(xMin) + " … " + fmt(xMax) + ",  y " + fmt(yMin) + " … " + fmt(yMax),
                maxLines = 2,
                style = TextStyle(color = if (traceText.isNotEmpty()) GColors.TextPrimary else GColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
            )
            if (found.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    found.take(4).forEach { row ->
                        Box(Modifier.weight(1f)) { ToolResultLine(row, { if (!demoOn) onUse(it) }) }
                    }
                }
            } else if (info.isNotEmpty()) {
                BasicText(info, style = TextStyle(color = ambText, fontSize = 13.sp, fontFamily = InterFamily))
            }
            // A slider for the variable A, shown when a drawn expression uses it
            if (texts.take(3).any { DisplayTuning.usesVariableA(it) }) SliderOfA(aSlider ?: memory["A"]?.toDouble() ?: 0.0) { aSlider = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PadKey("+", GColors.SurfaceHigh, GColors.TextPrimary, 20) { zoom(0.5) }
                PadKey("−", GColors.SurfaceHigh, GColors.TextPrimary, 20) { zoom(2.0) }
                PadKey(t("Reset", "রিসেট"), GColors.SurfaceHigh, GColors.TextPrimary, 13) { xMin = -10.0; xMax = 10.0; yMin = -6.0; yMax = 6.0; traceX = null }
                PadKey(t("Fit Y", "Y ফিট"), GColors.SurfaceHigh, ambText, 13) { fitY() }
                if (gmode == 1 || gmode == 2) PadKey(spanLabels[spanIndex], GColors.SurfaceHigh, ambText, 13) { spanIndex = (spanIndex + 1) % spanChoices.size }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PadKey("A −", GColors.SurfaceHigh, GColors.TextPrimary, 14) { aSlider = (aSlider ?: memory["A"]?.toDouble() ?: 0.0) - 0.5 }
                PadKey("A +", GColors.SurfaceHigh, GColors.TextPrimary, 14) { aSlider = (aSlider ?: memory["A"]?.toDouble() ?: 0.0) + 0.5 }
                PadKey(t("Area", "ক্ষেত্র"), GColors.SurfaceHigh, ambText, 13) { areaBetween() }
                PadKey(if (shade) t("Shade ✓", "ছায়া ✓") else t("Shade", "ছায়া"), GColors.SurfaceHigh, ambText, 13) { shade = !shade }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PadKey(t("Root", "মূল"), GColors.SurfaceHigh, ambText, 13) { search(0) }
                PadKey("Min", GColors.SurfaceHigh, ambText, 13) { search(1) }
                PadKey("Max", GColors.SurfaceHigh, ambText, 13) { search(2) }
                PadKey("Y1∩Y2", GColors.SurfaceHigh, ambText, 13) { search(3) }
            }
        }
    }
}


/** v0.1.454: the small faint picture of the sample under the function boxes. */
@Composable
private fun SamplePicture(samples: List<DoubleArray>, curves: List<DoubleArray>, xMin: Double, xMax: Double, yMin: Double, yMax: Double) {
    Canvas(Modifier.fillMaxWidth().height(150.dp).faint(true).clip(RoundedCornerShape(12.dp)).background(GColors.Surface)) {
        val sx = xMax - xMin
        val sy = yMax - yMin
        fun px(x: Double) = ((x - xMin) / sx * size.width).toFloat()
        fun py(y: Double) = (size.height - (y - yMin) / sy * size.height).toFloat()
        val axis = Color(0x99888888)
        if (yMin <= 0 && yMax >= 0) drawLine(axis, Offset(0f, py(0.0)), Offset(size.width, py(0.0)), 2f)
        if (xMin <= 0 && xMax >= 0) drawLine(axis, Offset(px(0.0), 0f), Offset(px(0.0), size.height), 2f)
        samples.forEachIndexed { k, arr ->
            for (i in 1 until arr.size) {
                val a = arr[i - 1]
                val b = arr[i]
                if (a.isNaN() || b.isNaN() || a !in yMin..yMax && b !in yMin..yMax) continue
                drawLine(GRAPH_COLORS[k % GRAPH_COLORS.size], Offset(px(xMin + sx * (i - 1) / (arr.size - 1)), py(a)), Offset(px(xMin + sx * i / (arr.size - 1)), py(b)), 4f)
            }
        }
        curves.forEachIndexed { k, flat ->
            var i = 0
            while (i + 3 < flat.size) {
                drawLine(GRAPH_COLORS[k % GRAPH_COLORS.size], Offset(px(flat[i]), py(flat[i + 1])), Offset(px(flat[i + 2]), py(flat[i + 3])), 4f)
                i += 4
            }
        }
    }
}

/** The live value of A with a bar from -10 to 10. */
@Composable
private fun SliderOfA(value: Double, onValue: (Double) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(
            "A = " + String.format(java.util.Locale.US, "%.1f", value), maxLines = 1, modifier = Modifier.width(72.dp),
            style = TextStyle(color = GColors.AmberText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
        )
        DragBar(DisplayTuning.sliderFraction(value), { onValue(DisplayTuning.sliderValue(it)) }, {}, Modifier.weight(1f), tick = 0.5f)
    }
}

/** Half-range choices of the polar angle and the parameter t, in multiples of π (the angle runs from 0 to twice this, t from minus this to plus this). */
private val spanChoices = listOf(1.0, 2.0, 4.0, 6.0)
private val spanLabels = listOf("θ/t 2π", "θ/t 4π", "θ/t 8π", "θ/t 12π")

/** Line segments (x1, y1, x2, y2 repeated) of every curve of the polar, parametric and implicit modes. */
internal fun buildCurves(mode: Int, exprs: List<String>, angle: Int, ans: BigDecimal?, memory: Map<String, BigDecimal>, xLo: Double, xHi: Double, yLo: Double, yHi: Double, span: Double = 2.0): List<DoubleArray> {
    val out = ArrayList<DoubleArray>()
    when (mode) {
        1 -> {
            // The angle is a number of radians; the evaluator wants it in the unit of the calculator
            val toUnit = when (angle) { 0 -> 180.0 / Math.PI; 2 -> 200.0 / Math.PI; else -> 1.0 }
            for (e in exprs) {
                if (e.isBlank()) { out.add(DoubleArray(0)); continue }
                val f = exprAsFunction(e, angle, ans, memory)
                val n = 720
                val seg = ArrayList<Double>()
                var px = Double.NaN; var py = Double.NaN
                for (i in 0..n) {
                    val th = 2 * span * Math.PI * i / n
                    val r = f(th * toUnit)
                    val x = if (r.isNaN()) Double.NaN else r * Math.cos(th)
                    val y = if (r.isNaN()) Double.NaN else r * Math.sin(th)
                    if (!px.isNaN() && !x.isNaN()) { seg.add(px); seg.add(py); seg.add(x); seg.add(y) }
                    px = x; py = y
                }
                out.add(seg.toDoubleArray())
            }
        }
        2 -> {
            if (exprs[0].isNotBlank() && exprs[1].isNotBlank()) {
                val fx = exprAsFunction(exprs[0], angle, ans, memory)
                val fy = exprAsFunction(exprs[1], angle, ans, memory)
                val seg = ArrayList<Double>()
                var px = Double.NaN; var py = Double.NaN
                val n = 800
                for (i in 0..n) {
                    val tt = -span * Math.PI + 2 * span * Math.PI * i / n
                    val x = fx(tt); val y = fy(tt)
                    if (!px.isNaN() && !x.isNaN() && !y.isNaN() && !py.isNaN()) { seg.add(px); seg.add(py); seg.add(x); seg.add(y) }
                    px = x; py = y
                }
                out.add(seg.toDoubleArray())
            }
        }
        else -> {
            for (e in exprs) {
                if (e.isBlank()) { out.add(DoubleArray(0)); continue }
                val f = twoVar(e, angle, ans, memory)
                val cols = 120
                val rows = 90
                fun v(i: Int, j: Int): Double = try { f(xLo + (xHi - xLo) * i / cols, yLo + (yHi - yLo) * j / rows) } catch (ex: Exception) { Double.NaN }
                val grid = Array(cols + 1) { i -> DoubleArray(rows + 1) { j -> v(i, j) } }
                val seg = ArrayList<Double>()
                for (i in 0 until cols) for (j in 0 until rows) {
                    // Marching squares: join the points where the value crosses zero on the edges of the cell
                    val c = doubleArrayOf(grid[i][j], grid[i + 1][j], grid[i + 1][j + 1], grid[i][j + 1])
                    if (c.any { it.isNaN() }) continue
                    val xs = doubleArrayOf(xLo + (xHi - xLo) * i / cols, xLo + (xHi - xLo) * (i + 1) / cols)
                    val ys = doubleArrayOf(yLo + (yHi - yLo) * j / rows, yLo + (yHi - yLo) * (j + 1) / rows)
                    val pts = ArrayList<DoubleArray>()
                    fun edge(a: Int, b: Int, ax: Double, ay: Double, bx: Double, by: Double) {
                        if ((c[a] < 0) != (c[b] < 0)) {
                            val tt = c[a] / (c[a] - c[b])
                            pts.add(doubleArrayOf(ax + (bx - ax) * tt, ay + (by - ay) * tt))
                        }
                    }
                    edge(0, 1, xs[0], ys[0], xs[1], ys[0]); edge(1, 2, xs[1], ys[0], xs[1], ys[1])
                    edge(3, 2, xs[0], ys[1], xs[1], ys[1]); edge(0, 3, xs[0], ys[0], xs[0], ys[1])
                    if (pts.size >= 2) { seg.add(pts[0][0]); seg.add(pts[0][1]); seg.add(pts[1][0]); seg.add(pts[1][1]) }
                    if (pts.size == 4) { seg.add(pts[2][0]); seg.add(pts[2][1]); seg.add(pts[3][0]); seg.add(pts[3][1]) }
                }
                out.add(seg.toDoubleArray())
            }
        }
    }
    return out
}
