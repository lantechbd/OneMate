package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    DisposableEffect(memoryKey) { onDispose { ToolMemory.write(context, memoryKey, values.map { it.toList() }) } }
    val clipboard = LocalClipboardManager.current
    val k = kinds[kind]
    val current = values[kind]
    val count = k.labels.size
    val texts = current.take(count)
    val numbers = texts.map { parseToolNumber(it) }
    val result = remember(kind, texts.joinToString("|")) {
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

    fun edit(change: (String) -> String) {
        current[active] = change(current[active])
    }
    fun fillBlanks() {
        for (i in 0 until count) if (parseToolNumber(current[i]) == null) current[i] = "0"
    }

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
    Column(
        modifier = Modifier.fillMaxSize().background(GColors.Background)
            .pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolHeader(title, onBack, help, onSearch = if (kinds.size > 1) ({ pickerState.value = true }) else null)
        ToolChips(kinds.map { it.title }, kind, pickerState) { kind = it; active = 0 }

        // The answer takes all the free room between the chips and the number boxes
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            androidx.compose.foundation.text.selection.SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val line = k.line(texts)
            if (line.isNotEmpty()) {
                BasicText(line, style = TextStyle(color = GColors.TextSecondary, fontSize = 17.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
            }
            val hint = k.hint
            if (hint != null) {
                BasicText(hint, style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
            }
            if (result == null) {
                BasicText(t("Type all the numbers", "সব সংখ্যা লিখুন"), modifier = Modifier.padding(top = 6.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 15.sp, fontFamily = InterFamily))
            } else {
                val big = result.rows.size <= 2
                result.rows.forEach { row -> ToolResultLine(row, onUse, big = big) }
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
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        BasicText(t("Copy", "কপি"), modifier = Modifier.clickable { clipboard.setText(AnnotatedString(whole)) }.padding(vertical = 4.dp), style = TextStyle(color = ambText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        BasicText(t("Share", "শেয়ার"), modifier = Modifier.clickable {
                            val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, whole) }
                            context.startActivity(Intent.createChooser(send, null))
                        }.padding(vertical = 4.dp), style = TextStyle(color = ambText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                    }
                }
                if (result.rows.any { it.numeric != null }) {
                    BasicText(t("Tap an answer to use it in the calculator", "উত্তরে ট্যাপ করলে ক্যালকুলেটরে বসবে"), modifier = Modifier.padding(top = 6.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                }
            }
            }
            }
        }

        // The picture arrow sits above the value boxes
        PicturePeek()
        // Number boxes
        val columns = Math.max(1, k.columns)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (rowStart in 0 until count step columns) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in rowStart until Math.min(rowStart + columns, count)) {
                        Column(Modifier.weight(1f)) {
                            BasicText(k.labels[i], maxLines = 1, style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily), modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
                            val shape = RoundedCornerShape(12.dp)
                            Box(
                                Modifier.fillMaxWidth().height(if (count > 6) 42.dp else 52.dp).clip(shape).background(GColors.SurfaceHigh)
                                    .then(if (i == active) Modifier.border(2.dp, GColors.Amber, shape) else Modifier)
                                    .clickable { active = i },
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(current[i], maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                            }
                        }
                    }
                }
            }
        }

        ToolKeypad(
            onDigit = { d -> edit { ToolEdit.digit(it, d) } },
            onDot = { edit { ToolEdit.dot(it) } },
            onBack = { edit { ToolEdit.back(it) } },
            onSign = { edit { ToolEdit.sign(it) } },
            onNext = { active = (active + 1) % count },
            lastLabel = "=",
            onLast = { fillBlanks() },
            onClearAll = { for (i in 0 until count) current[i] = ""; active = 0 },
            onClearField = { edit { "" } },
        )
    }
}
