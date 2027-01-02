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
import com.lantechbd.onemate.engine.CalcException
import com.lantechbd.onemate.engine.MatrixExtra
import com.lantechbd.onemate.engine.MatrixFactor
import com.lantechbd.onemate.engine.MatrixOps
import com.lantechbd.onemate.engine.Mx
import com.lantechbd.onemate.engine.MxAnswer
import com.lantechbd.onemate.engine.ToolFmt
import com.lantechbd.onemate.engine.VectorOps
import com.lantechbd.onemate.engine.toExpressionText
import java.math.BigDecimal

/** Titles of the operations; the number says how many matrices (or vectors) an operation takes. */
private val MATRIX_OPS = listOf(
    "X + Y" to 2, "X − Y" to 2, "X × Y" to 2, "k·X" to 1, "det X" to 1, "Xᵀ" to 1,
    "X⁻¹" to 1, "Xⁿ" to 1, "rank X" to 1, "rref X" to 1, "trace X" to 1, "eig X" to 1,
    "L of LU" to 1, "U of LU" to 1, "Q of QR" to 1, "R of QR" to 1,
    "σ (SVD)" to 1, "norms" to 1, "cond X" to 1, "X·v = Y" to 2, "U of SVD" to 1, "V of SVD" to 1,
)
private val VECTOR_OPS = listOf(
    "X + Y" to 2, "X − Y" to 2, "X · Y" to 2, "X × Y" to 2, "k·X" to 1, "|X|" to 1,
    "unit X" to 1, "angle" to 2, "proj" to 2, "area" to 2, "X·(Y×Z)" to 3,
)

private val NAMES = listOf("A", "B", "C")

/** Problem sentences of the engine as the person should read them. */
private fun matrixProblemText(raw: String): String = when (raw) {
    "Sizes do not match" -> t("The sizes do not match", "আকার মেলে না")
    "Square matrix needed" -> t("This needs a square matrix", "বর্গ ম্যাট্রিক্স লাগবে")
    "Singular matrix (no inverse)" -> t("The matrix has no inverse (determinant is 0)", "এর বিপরীত নেই (ডিটারমিন্যান্ট ০)")
    "The vectors must have the same size" -> t("The vectors must have the same size", "ভেক্টরের আকার সমান হতে হবে")
    else -> raw
}

/** v0.1.454: the faint sample while nothing is typed in A, B and C: small whole numbers of any size, and A has an inverse. */
private fun matrixSample(slot: Int, r: Int, c: Int): String = when (slot) {
    0 -> if (r == c) r + 2 else (r * 3 + c * 2 + 1) % 4
    1 -> (r + 2 * c + 1) % 5
    else -> (r * 2 + c + 1) % 3
}.toString()

private val VECTOR_SAMPLE = listOf(listOf("1", "2", "3", "4"), listOf("4", "0", "−1", "2"), listOf("2", "1", "0", "1"))

/**
 * The Matrix tool and the Vector tool (one screen, two looks). Tabs A, B and C hold the numbers, tab k holds a
 * number for k·X and Xⁿ, and the Result tab runs an operation and shows the answer on the whole screen.
 * Tapping a real answer sends it to the calculator through [onUse]; [onBack] closes the tool.
 */
@Composable
fun MatrixScreen(vector: Boolean, angle: Int, onBack: () -> Unit, onUse: (String) -> Unit) {
    val ambText = GColors.AmberText
    val ops = if (vector) VECTOR_OPS else MATRIX_OPS
    // Rows and columns of the three: a vector is one row of 2 to 4 numbers
    val dims = remember { mutableStateListOf(*(if (vector) arrayOf(1, 3, 1, 3, 1, 3) else arrayOf(2, 2, 2, 2, 2, 2))) }
    // Each matrix keeps its numbers in a grid of 8 × 8 boxes (row r, column c is at r * 8 + c)
    val cells = remember { List(3) { mutableStateListOf<String>().apply { repeat(64) { add("") } } } }
    var kText by remember { mutableStateOf(if (vector) "2" else "2") }
    // 0 to 2 = matrices A B C, 3 = k, 4 = result
    var tab by remember { mutableStateOf(0) }
    var activeR by remember { mutableStateOf(0) }
    var activeC by remember { mutableStateOf(0) }
    var op by remember { mutableStateOf(0) }
    var opX by remember { mutableStateOf(0) }
    var opY by remember { mutableStateOf(1) }
    var opZ by remember { mutableStateOf(2) }

    fun rowsOf(i: Int) = dims[2 * i]
    fun colsOf(i: Int) = dims[2 * i + 1]

    // v0.1.454: with nothing typed anywhere the boxes show a sample and the Result tab its answer, both faint; later an empty box counts as 0
    val demoOn = cells.all { list -> list.all { it.isEmpty() } }
    fun ghost(i: Int, r: Int, c: Int): String = if (!demoOn) "0" else if (vector) VECTOR_SAMPLE[i][c % 4] else matrixSample(i, r, c)
    fun numberOf(i: Int, r: Int, c: Int): BigDecimal = parseToolNumber(cells[i][r * 8 + c].ifEmpty { ghost(i, r, c) }) ?: BigDecimal.ZERO

    fun matrixOf(i: Int): Mx {
        val m = Mx.zero(rowsOf(i), colsOf(i))
        for (r in 0 until rowsOf(i)) for (c in 0 until colsOf(i)) m.a[r][c] = numberOf(i, r, c)
        return m
    }
    fun vectorOf(i: Int): List<BigDecimal> = (0 until colsOf(i)).map { numberOf(i, 0, it) }

    fun store(slot: Int, m: Mx) {
        dims[2 * slot] = m.rows
        dims[2 * slot + 1] = m.cols
        for (r in 0 until m.rows) for (c in 0 until m.cols) cells[slot][r * 8 + c] = m.a[r][c].toExpressionText()
    }

    fun clampActive() {
        if (tab in 0..2) {
            if (activeR >= rowsOf(tab)) activeR = rowsOf(tab) - 1
            if (activeC >= colsOf(tab)) activeC = colsOf(tab) - 1
        }
    }
    clampActive()

    fun edit(change: (String) -> String) {
        if (tab in 0..2) {
            val i = activeR * 8 + activeC
            cells[tab][i] = change(cells[tab][i])
        } else if (tab == 3) {
            kText = change(kText)
        }
    }
    val pad = rememberPadSwitch()
    androidx.compose.runtime.LaunchedEffect(tab) { pad.open = false }
    fun next() {
        if (tab !in 0..2) { pad.open = false; return }
        if (activeC < colsOf(tab) - 1) activeC += 1
        else if (activeR < rowsOf(tab) - 1) { activeR += 1; activeC = 0 }
        else { activeR = 0; activeC = 0; pad.open = false }
    }
    fun lastBox(): Boolean = tab !in 0..2 || (activeC == colsOf(tab) - 1 && activeR == rowsOf(tab) - 1)

    fun answer(): MxAnswer {
        val k = parseToolNumber(kText) ?: BigDecimal.ZERO
        return try {
            if (vector) {
                when (op) {
                    0 -> VectorOps.add(vectorOf(opX), vectorOf(opY), 1)
                    1 -> VectorOps.add(vectorOf(opX), vectorOf(opY), -1)
                    2 -> VectorOps.dot(vectorOf(opX), vectorOf(opY))
                    3 -> VectorOps.cross(vectorOf(opX), vectorOf(opY))
                    4 -> VectorOps.scale(k, vectorOf(opX))
                    5 -> VectorOps.norm(vectorOf(opX))
                    6 -> VectorOps.unit(vectorOf(opX))
                    7 -> VectorOps.angle(vectorOf(opX), vectorOf(opY), angle)
                    8 -> VectorOps.projection(vectorOf(opX), vectorOf(opY))
                    9 -> VectorOps.area(vectorOf(opX), vectorOf(opY))
                    else -> VectorOps.triple(vectorOf(opX), vectorOf(opY), vectorOf(opZ))
                }
            } else {
                val a = matrixOf(opX)
                when (op) {
                    0 -> MatrixOps.add(a, matrixOf(opY), 1)
                    1 -> MatrixOps.add(a, matrixOf(opY), -1)
                    2 -> MatrixOps.multiply(a, matrixOf(opY))
                    3 -> MatrixOps.scale(k, a)
                    4 -> MatrixOps.determinant(a)
                    5 -> MatrixOps.transpose(a)
                    6 -> MatrixOps.inverse(a)
                    7 -> if (k.signum() == 0 || k.stripTrailingZeros().scale() <= 0) MatrixOps.power(a, k.toInt()) else MxAnswer(null, emptyList(), "n (the k box) must be a whole number")
                    8 -> MatrixOps.rank(a)
                    9 -> MatrixOps.rref(a)
                    10 -> MatrixOps.trace(a)
                    11 -> MatrixOps.eigenvalues(a)
                    12 -> MatrixFactor.lu(a, true)
                    13 -> MatrixFactor.lu(a, false)
                    14 -> MatrixFactor.qr(a, true)
                    15 -> MatrixFactor.qr(a, false)
                    16 -> MatrixExtra.svd(a)
                    17 -> MatrixExtra.norms(a)
                    18 -> MatrixExtra.condition(a)
                    19 -> MatrixExtra.solve(a, matrixOf(opY))
                    20 -> MatrixExtra.svdFactor(a, true)
                    else -> MatrixExtra.svdFactor(a, false)
                }
            }
        } catch (e: ArithmeticException) {
            MxAnswer(null, emptyList(), "Math error")
        } catch (e: CalcException) {
            MxAnswer(null, emptyList(), e.message ?: "Math error")
        }
    }

    // The result picture: arrows of the vectors (with the answer), or a board with the matrices and the answer
    run {
        val title = if (vector) t("Vector", "ভেক্টর") else t("Matrix", "ম্যাট্রিক্স")
        val a = answer()
        val opName = ops[op.coerceIn(0, ops.lastIndex)].first
        val rows = ArrayList<Pair<String, String>>()
        a.matrix?.let { m ->
            for (r in 0 until m.rows) rows.add((if (r == 0) t("Result", "ফল") else "") to (0 until m.cols).joinToString(if (vector) ", " else "   ") { c -> m.a[r][c].toExpressionText() }.let { if (vector && m.rows == 1) "($it)" else it })
        }
        a.rows.forEach { rows.add(it.label to it.text) }
        val slots = ops[op.coerceIn(0, ops.lastIndex)].second
        val used = listOf(opX, opY, opZ).take(slots)
        val inputs = used.mapIndexed { i, slot ->
            val m = matrixOf(slot)
            val text = (0 until m.rows).joinToString("  |  ") { r -> (0 until m.cols).joinToString(" ") { c -> m.a[r][c].toExpressionText() } }
            listOf("X", "Y", "Z")[i] + " = " + NAMES[slot] to text
        }
        val data = if (demoOn || a.note != null || rows.isEmpty()) null else {
            val figs = if (vector) listOf<Pair<String, (Boolean) -> List<com.lantechbd.onemate.engine.Shape>?>>(
                t("Arrows", "তীর") to { dark ->
                    fun v3(l: List<BigDecimal>) = Triple(l.getOrElse(0) { BigDecimal.ZERO }.toDouble(), l.getOrElse(1) { BigDecimal.ZERO }.toDouble(), l.getOrElse(2) { BigDecimal.ZERO }.toDouble())
                    val res = a.matrix?.let { m -> if (m.rows >= 1) v3((0 until m.cols).map { c -> m.a[0][c] }) else null }
                    val x = v3(vectorOf(opX))
                    val y = if (slots >= 2) v3(vectorOf(opY)) else Triple(0.0, 0.0, 0.0)
                    com.lantechbd.onemate.engine.MoreScenes.vectors(com.lantechbd.onemate.engine.VectorArrows.arrows(opName, x, y, res), dark)
                },
            ) else emptyList()
            ResultData(title, opName, inputs, rows, null, emptyList(), figs)
        }
        ReportResult(data)
    }

    // v0.1.263: the page exports like every standard page
    val page = rememberChromePage()
    val pageTitle = if (vector) t("Vector", "ভেক্টর") else t("Matrix", "ম্যাট্রিক্স")
    ChromePageHost(page, pageTitle, header = { onExport -> ToolHeader(pageTitle, onBack, toolHelp(if (vector) "vector" else "matrix"), onExport = onExport, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on) }) {
        ToolTabs(listOf("A", "B", "C", "k", t("Result", "ফল")), tab) { tab = it; clampActive() }

        if (tab in 0..2) {
            // Size
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                if (vector) {
                    ToolStepper(t("Size", "আকার"), colsOf(tab), 2, 4) { dims[2 * tab + 1] = it; clampActive() }
                } else {
                    ToolStepper(t("Rows", "সারি"), rowsOf(tab), 1, 8) { dims[2 * tab] = it; clampActive() }
                    ToolStepper(t("Columns", "কলাম"), colsOf(tab), 1, 8) { dims[2 * tab + 1] = it; clampActive() }
                }
            }
            if (demoOn) DemoLine()
            // The grid takes the free room
            Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until rowsOf(tab)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (c in 0 until colsOf(tab)) {
                            val shape = RoundedCornerShape(12.dp)
                            val on = r == activeR && c == activeC
                            Box(
                                Modifier.weight(1f).height(if (colsOf(tab) > 5) 40.dp else 48.dp).clip(shape).background(GColors.SurfaceHigh)
                                    .chosen(pad.open && on)
                                    .padBox(pad, on) { activeR = r; activeC = c },
                                contentAlignment = Alignment.Center,
                            ) {
                                val own = cells[tab][r * 8 + c]
                                val text = own.ifEmpty { ghost(tab, r, c) }
                                BasicText(text, modifier = Modifier.faint(own.isEmpty()), maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = if (colsOf(tab) > 5) (if (text.length > 4) 11.sp else 15.sp) else if (text.length > 7) 14.sp else 20.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                            }
                        }
                    }
                }
                BasicText(
                    t("Empty boxes count as 0", "খালি ঘর ০ ধরা হয়"),
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                    style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily),
                )
            }
        } else if (tab == 3) {
            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicText("k", modifier = Modifier.padding(start = 4.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                val shape = RoundedCornerShape(12.dp)
                Box(
                    Modifier.fillMaxWidth().height(60.dp).clip(shape).background(GColors.SurfaceHigh).chosen(pad.open).padBox(pad) { },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(kText.ifEmpty { "0" }, modifier = Modifier.faint(kText.isEmpty()), maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                }
                BasicText(
                    if (vector) t("The number for k·X", "k·X এর সংখ্যা k")
                    else t("The number for k·X, and the power n of Xⁿ (a whole number from −20 to 20)", "k·X এর সংখ্যা k, আর Xⁿ এর ঘাত n (−২০ থেকে ২০ পর্যন্ত পূর্ণসংখ্যা)"),
                    modifier = Modifier.padding(start = 4.dp),
                    style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily),
                )
            }
        } else {
            val arity = ops[op].second
            ToolChips(ops.map { it.first }, op) { op = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                val picks = listOf("X" to opX, "Y" to opY, "Z" to opZ)
                for (p in 0 until arity) {
                    BasicText(picks[p].first, style = TextStyle(color = GColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                    for (n in 0 until 3) {
                        ToolChoice(NAMES[n], picks[p].second == n) { when (p) { 0 -> opX = n; 1 -> opY = n; else -> opZ = n } }
                    }
                    if (p < arity - 1) BasicText("  ", style = TextStyle(fontSize = 8.sp))
                }
            }
            if (demoOn) DemoLine(t("The answer of the sample. Type your numbers on the tabs A, B and C.", "এটি নমুনার ফল। A, B ও C ঘরে নিজের সংখ্যা লিখুন।"))
            Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page).faint(demoOn), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val a = answer()
                val note = a.note
                if (note != null) {
                    BasicText(matrixProblemText(note), style = TextStyle(color = ambText, fontSize = 18.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                }
                val m = a.matrix
                if (m != null) {
                    for (r in 0 until m.rows) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (c in 0 until m.cols) {
                                val x = m.a[r][c]
                                val shape = RoundedCornerShape(12.dp)
                                val text = ToolFmt.text(x)
                                Box(
                                    Modifier.weight(1f).height(54.dp).clip(shape).background(GColors.SurfaceHigh).clickable {
                                        val numeric = x.toExpressionText()
                                        if (!demoOn) onUse(if (numeric.startsWith(TOOL_MINUS)) "($numeric)" else numeric)
                                    },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(text, maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = if (m.cols > 5) (if (text.length > 5) 10.sp else 14.sp) else if (text.length > 9) 14.sp else if (text.length > 6) 18.sp else 24.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                                }
                            }
                        }
                    }
                }
                a.rows.forEach { row -> ToolResultLine(row, { if (!demoOn) onUse(it) }, big = m == null && a.rows.size <= 2) }
                if (m != null && !demoOn) {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(t("Save as", "রাখুন"), style = TextStyle(color = GColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        for (n in 0 until 3) ToolChoice("→ " + NAMES[n], false) { store(n, m) }
                    }
                }
                if (!demoOn && (m != null || a.rows.any { it.numeric != null })) {
                    BasicText(t("Tap a number to use it in the calculator", "সংখ্যায় ট্যাপ করলে ক্যালকুলেটরে বসবে"), modifier = Modifier.padding(top = 6.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                }
            }
        }

        PicturePeek()
        if (tab != 4) PadDock(pad) {
            ToolKeypad(
                onDigit = { d -> edit { ToolEdit.digit(it, d) } },
                onDot = { edit { ToolEdit.dot(it) } },
                onBack = { edit { ToolEdit.back(it) } },
                onSign = { edit { ToolEdit.sign(it) } },
                onNext = { next() },
                lastLabel = "=",
                onLast = { pad.open = false; tab = 4 }, last = lastBox(),
                // AC empties every box of the matrix that is open (or the number k)
                onClearAll = {
                    if (tab in 0..2) { for (j in 0 until 64) cells[tab][j] = ""; activeR = 0; activeC = 0 } else if (tab == 3) kText = ""
                },
                onClearField = { edit { "" } },
            )
        }
    }
}
