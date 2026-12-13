package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.ChipGrid
import com.lantechbd.onemate.engine.EqResult

/** One kind of a tool whose input is a piece of typed text: the chip title, a hint and the function that gives the answer lines. */
internal class TextKind(val title: String, val hint: String, val solve: (String) -> EqResult, val allowEmpty: Boolean = false)

/**
 * A tool with chips for its kinds, one box where text is typed with the phone's own keyboard, and the answer lines
 * under it. A tap on an answer copies it. Nothing typed here is kept in the history.
 */
@Composable
internal fun TextToolScreen(title: String, kinds: List<TextKind>, onBack: () -> Unit, help: String? = null, initialKind: Int = 0) {
    val ambText = GColors.AmberText
    var kind by remember { mutableStateOf(initialKind.coerceIn(0, (kinds.size - 1).coerceAtLeast(0))) }
    // Every kind keeps its own text, so switching kind does not lose what was typed
    val inputs = remember { mutableStateListOf<String>().apply { repeat(kinds.size) { add("") } } }
    var copied by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val k = kinds[kind]
    val typed = inputs[kind]
    val result = remember(kind, typed) {
        if (typed.isEmpty() && !k.allowEmpty) null
        else try { k.solve(typed) } catch (e: Exception) { EqResult(emptyList(), "Cannot work this out") }
    }
    // This page has no picture; an older one from another tool is cleared
    ReportResult(null)
    Column(
        modifier = Modifier.fillMaxSize().background(GColors.Background)
            .pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ }
            .imePadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolHeader(title, onBack, help, refIcon = !ChipGrid.hasPicker(kinds.size))
        ToolChips(kinds.map { it.title }, kind, compact = true) { kind = it; copied = "" }
        BasicText(k.hint, style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
        val shape = RoundedCornerShape(12.dp)
        BasicTextField(
            value = typed,
            onValueChange = { inputs[kind] = it; copied = "" },
            textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp, fontFamily = InterFamily),
            cursorBrush = SolidColor(GColors.Amber),
            modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp, max = 180.dp).clip(shape).background(GColors.SurfaceHigh),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.TopStart) {
                    if (typed.isEmpty()) BasicText(t("Type or paste here", "এখানে লিখুন বা পেস্ট করুন"), style = TextStyle(color = GColors.TextSecondary, fontSize = 16.sp, fontFamily = InterFamily))
                    inner()
                }
            },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            BasicText(
                t("Paste", "পেস্ট"),
                modifier = Modifier.clickable { clipboard.getText()?.text?.let { inputs[kind] = it.take(100000); copied = "" } }.padding(vertical = 4.dp),
                style = TextStyle(color = ambText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
            )
            BasicText(
                t("Clear", "মুছুন"),
                modifier = Modifier.clickable { inputs[kind] = ""; copied = "" }.padding(vertical = 4.dp),
                style = TextStyle(color = ambText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
            )
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (result != null) {
                result.rows.forEach { row ->
                    Column(Modifier.fillMaxWidth().clickable { clipboard.setText(AnnotatedString(row.text)); copied = row.label }) {
                        BasicText(
                            row.label + (if (copied == row.label) "  ✓ " + t("copied", "কপি হয়েছে") else ""),
                            style = TextStyle(color = if (copied == row.label) ambText else GColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                        )
                        BasicText(row.text, style = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                    }
                }
                val note = result.note
                if (note != null) {
                    BasicText(note, style = TextStyle(color = ambText, fontSize = if (result.rows.isEmpty()) 16.sp else 13.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                }
                if (result.rows.isNotEmpty()) {
                    BasicText(t("Tap an answer to copy it", "উত্তরে ট্যাপ করলে কপি হবে"), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                }
            }
        }
    }
}
