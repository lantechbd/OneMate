package com.lantechbd.onemate.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcReducer
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.engine.MainTools
import com.lantechbd.onemate.engine.Sci
import java.math.BigDecimal

/**
 * The CALC and SOLVE keys of the Scientific mode. Both work on the expression of the main line, which stays as it is:
 * CALC asks for a value of every letter (A B D F X Y) in it and shows the answer; SOLVE finds the value of one letter that
 * makes "left = right" true. Tapping an answer keeps the values in the memory letters and writes a history line.
 */
@Composable
internal fun MainToolScreen(solve: Boolean, state: CalcState, onAction: (CalcAction) -> Unit, onBack: () -> Unit) {
    // The expression and the starting values are fixed while the tool is open
    val closed = remember { CalcReducer.autoClose(state.expression) }
    val names = remember { Sci.variablesIn(closed) }
    val unknown = remember { if ("X" in names) "X" else (names.firstOrNull() ?: "X") }
    val others = remember { names.filter { it != unknown } }
    val scope = remember { MainTools.Scope(state.degrees, state.angle == 2, state.ans, state.preAns, state.vars) }
    // The values of the letters the last time an answer was worked out (kept when an answer is tapped)
    val typed = remember { HashMap<String, BigDecimal>() }
    val kind = remember {
        if (solve) ToolKind(
            title = unknown,
            labels = listOf("$unknown ≈") + others,
            solve = { v ->
                typed.clear()
                others.forEachIndexed { i, n -> typed[n] = v[i + 1] }
                MainTools.solve(closed, unknown, v[0].toDouble(), HashMap<String, BigDecimal>(typed), scope)
            },
            line = { closed },
            hint = t(
                "The first box is a start value for the unknown; the answer is the root nearest to it. Tap an answer to keep it in the letter.",
                "প্রথম ঘরে অজানার একটা শুরুর মান দিন; উত্তর হবে তার সবচেয়ে কাছের মূল। উত্তরে ট্যাপ করলে মানটি অক্ষরে জমা হবে।",
            ),
            defaults = listOf(state.vars[unknown]?.toPlainString() ?: "1") + others.map { state.vars[it]?.toPlainString() ?: "0" },
        ) else ToolKind(
            title = names.joinToString(" "),
            labels = names,
            solve = { v ->
                typed.clear()
                names.forEachIndexed { i, n -> typed[n] = v[i] }
                MainTools.calc(closed, HashMap<String, BigDecimal>(typed), scope, state.fmt, state.sci, state.eng)
            },
            line = { closed },
            hint = t(
                "Type a value for each letter. Tap the answer to keep the values in the letters.",
                "প্রতিটি অক্ষরের মান লিখুন। উত্তরে ট্যাপ করলে মানগুলো অক্ষরে জমা হবে।",
            ),
            defaults = names.map { state.vars[it]?.toPlainString() ?: "0" },
        )
    }
    GenericToolScreen(
        title = if (solve) "SOLVE" else "CALC",
        kinds = listOf(kind),
        help = toolHelp(if (solve) "solvex" else "calc"),
        onBack = onBack,
        onUse = { text ->
            // A negative answer arrives in brackets
            val shown = text.trim('(', ')')
            val value = parseToolNumber(shown)
            val set = HashMap<String, BigDecimal>(typed)
            if (solve && value != null) set[unknown] = value
            if (set.isNotEmpty()) onAction(CalcAction.SetVars(set))
            val line = if (solve) unknown + " = " + shown
            else names.joinToString(" ") { n -> n + "=" + (typed[n]?.stripTrailingZeros()?.toPlainString() ?: "0") } + " → " + shown
            onAction(CalcAction.LogLine(if (solve) "solvex" else "calc", line))
            onBack()
        },
    )
}

/** Small grey line under the result: a repeating decimal with an overline over the repeating digits (= 0.1 6 with the line over the 6). */
@Composable
internal fun RecurringLine(prefix: String, repeating: String) {
    val style = TextStyle(color = GColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily)
    val lineColor = GColors.TextSecondary
    Row(modifier = Modifier.padding(end = 8.dp, top = 2.dp), verticalAlignment = Alignment.Bottom) {
        BasicText("= $prefix", maxLines = 1, style = style)
        BasicText(
            repeating, maxLines = 1, style = style,
            modifier = Modifier.drawBehind {
                drawLine(color = lineColor, start = Offset(0f, 1.dp.toPx()), end = Offset(size.width, 1.dp.toPx()), strokeWidth = 1.5.dp.toPx())
            },
        )
    }
}
