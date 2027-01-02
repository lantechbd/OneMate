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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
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
import com.lantechbd.onemate.engine.ChipGrid
import com.lantechbd.onemate.engine.BaseN
import com.lantechbd.onemate.engine.EqResult
import com.lantechbd.onemate.engine.EqRow

private val BASES = listOf(BaseN.DEC, BaseN.HEX, BaseN.BIN, BaseN.OCT)

/** Titles of the operations: the first shows A in all four bases, the others are the operations of the engine. */
private fun opTitles(): List<String> = listOf(t("Convert A", "A রূপান্তর")) + BaseN.OPS

/**
 * The Base-N tool: whole numbers in decimal, hexadecimal, binary and octal, with the logic operations.
 * The Input tab has two numbers (A and B) and a keypad; the Result tab shows the answer in all four bases.
 * Tapping the decimal answer sends it to the calculator through [onUse]; [onBack] closes the tool.
 */
@Composable
fun BaseNScreen(onBack: () -> Unit, onUse: (String) -> Unit) {
    val ambText = GColors.AmberText
    val opBg = NumPadLook.opBg(Color(0xFF2A2A2A))
    var base by remember { mutableStateOf(BaseN.DEC) }
    var textA by remember { mutableStateOf("") }
    var textB by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(0) }
    var tab by remember { mutableStateOf(0) }
    var op by remember { mutableStateOf(0) }

    // v0.1.454: with both boxes empty a sample (202 and 15, written in the chosen base) and its answer stand there, faint
    val demoOn = textA.isEmpty() && textB.isEmpty()
    val valueA = if (demoOn) 202 else BaseN.parse(textA, base)
    val valueB = if (demoOn) 15 else BaseN.parse(textB, base)

    // The answer is also kept in the history
    val histRows = if (textA.isEmpty() || valueA == null || valueB == null) null else try {
        (if (op == 0) EqResult(BaseN.rows(valueA), null) else BaseN.apply(op - 1, valueA, valueB)).rows
    } catch (ex: Exception) { null }
    RecordHistory(
        "Base-N", opTitles().getOrElse(op) { "" },
        if (demoOn || valueA == null) "" else "A = " + BaseN.format(valueA, BaseN.DEC) + (if (op != 0 && op != 10 && op != 11 && valueB != null) ", B = " + BaseN.format(valueB, BaseN.DEC) else ""),
        histRows?.joinToString(";  ") { it.label + " = " + it.text } ?: "",
    )

    val pad = rememberPadSwitch()
    fun edit(f: (String) -> String) {
        if (active == 0) textA = f(textA) else textB = f(textB)
    }

    fun digit(ch: Char) {
        if (!BaseN.allowed(ch, base)) return
        edit { text ->
            if (text.count { it.isLetterOrDigit() } >= BaseN.maxLength(base)) text
            else {
                val candidate = if (text == "0") ch.toString() else text + ch
                if (BaseN.parse(candidate, base) == null) text else candidate
            }
        }
    }

    fun negate() = edit { text ->
        val v = BaseN.parse(text, base)
        if (text.isEmpty() || v == null) text else BaseN.format(if (v == Int.MIN_VALUE) v else -v, base)
    }

    fun switchBase(newBase: Int) {
        // The numbers keep their value; only their writing changes
        fun convert(text: String): String {
            val v = BaseN.parse(text, base)
            return if (text.isEmpty() || v == null) "" else BaseN.format(v, newBase)
        }
        textA = convert(textA)
        textB = convert(textB)
        base = newBase
    }

    val page = rememberChromePage()
    ChromePageHost(page, "Base-N", header = { onExport ->
        ToolHeader("Base-N", onBack, toolHelp("basen"), refIcon = !ChipGrid.hasPicker(opTitles().size), onExport = onExport, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on)
    }) {
        // The base of the numbers that are typed
        // v0.1.438 (sample BASEN-KEYPAD): in the light look the four bases sit in one white block, the chosen one soft blue
        val lightLook = WhiteLook.on
        if (lightLook) Row(
            Modifier.fillMaxWidth().height(44.dp).whiteSoft(RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BASES.forEach { b ->
                val on = b == base
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(11.dp)).background(if (on) WhiteLook.EqSoft else Color.Transparent).clickable { switchBase(b) },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(BaseN.name(b), maxLines = 1, style = TextStyle(color = if (on) WhiteLook.BlueDeep else Color(0xFF5B616B), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                }
            }
        } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BASES.forEach { b ->
                val on = b == base
                val shape = RoundedCornerShape(16.dp)
                Box(
                    Modifier.weight(1f).height(32.dp).clip(shape).background(if (on) AccentFill else GColors.Surface)
                        .then(if (on) Modifier else Modifier)
                        .clickable { switchBase(b) },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(BaseN.name(b), maxLines = 1, style = TextStyle(color = if (on) AccentInk else GColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                }
            }
        }
        ToolTabs(listOf(t("Input", "ইনপুট"), t("Result", "ফল")), tab, light = lightLook) { tab = it }

        if (tab == 0) {
            Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("A" to textA, "B" to textB).forEachIndexed { i, (name, text) ->
                    val value = if (i == 0) valueA else valueB
                    Column(Modifier.fillMaxWidth()) {
                        BasicText(name, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp), style = TextStyle(color = if (lightLook && i == active) WhiteLook.BlueDeep else GColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        val shape = RoundedCornerShape(12.dp)
                        Box(
                            Modifier.fillMaxWidth().height(52.dp).then(if (lightLook) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (lightLook) Color.White else GColors.SurfaceHigh)
                                .chosen(pad.open && i == active)
                                .padBox(pad, i == active) { active = i }.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            val shown = if (demoOn) BaseN.grouped(BaseN.format(value ?: 0, base), base) else if (text.isEmpty()) "0" else BaseN.grouped(text, base)
                            BasicText(shown, modifier = Modifier.faint(demoOn), maxLines = 1, style = TextStyle(color = if (text.isEmpty() && !demoOn) GColors.TextSecondary else GColors.TextPrimary, fontSize = if (shown.length > 24) 14.sp else if (shown.length > 14) 18.sp else 24.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                        }
                        if (base != BaseN.DEC && value != null) {
                            BasicText("DEC  " + BaseN.format(value, BaseN.DEC), modifier = Modifier.padding(start = 4.dp, top = 2.dp).faint(demoOn), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                        }
                    }
                }
                if (demoOn) {
                    DemoLine()
                    Column(Modifier.fillMaxWidth().faint(true)) { BaseN.rows(202).filter { it.label != BaseN.name(base) }.forEach { row -> BaseLine(row) { } } }
                }
                BasicText(
                    t("32-bit numbers: −2147483648 to 2147483647", "৩২ বিটের সংখ্যা: −২১৪৭৪৮৩৬৪৮ থেকে ২১৪৭৪৮৩৬৪৭"),
                    modifier = Modifier.padding(start = 4.dp),
                    style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily),
                )
            }

            // Keypad: hexadecimal letters, digits and the right-hand column
            // v0.1.438: the light look uses the app's standard tool keypad (the Electrical page one) under the A to F row:
            // 00 in place of the dot, a long press on CE changes the sign, the Result tab takes the place of the equals key
            PadDock(pad) { if (lightLook) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    "ABCDEF".forEach { ch ->
                        val ok = BaseN.allowed(ch, base)
                        ToolKey(ch.toString(), if (ok) Color(0xFFF4F6FA) else Color(0xFFF4F6FA).copy(alpha = 0.6f), if (ok) GColors.TextPrimary else GColors.TextSecondary.copy(alpha = 0.4f), 20) { digit(ch) }
                    }
                }
                ToolKeypadCompact(
                    onDigit = { d -> if (d.isNotEmpty() && BaseN.allowed(d[0], base)) digit(d[0]) },
                    onDot = { if (BaseN.allowed('0', base)) { digit('0'); digit('0') } },
                    onBack = { edit { it.dropLast(1) } },
                    onNext = { if (active == 0) active = 1 else pad.open = false }, last = active == 1,
                    onClearAll = { textA = ""; textB = "" },
                    onClearField = { edit { "" } },
                    dotLabel = "00",
                    onSign = { negate() },
                )
            } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    "ABCDEF".forEach { ch ->
                        val ok = BaseN.allowed(ch, base)
                        ToolKey(ch.toString(), if (ok) GColors.SurfaceHigh else GColors.SurfaceHigh.copy(alpha = 0.35f), if (ok) GColors.TextPrimary else GColors.TextSecondary.copy(alpha = 0.4f), 20) { digit(ch) }
                    }
                }
                val rows = listOf(listOf("7", "8", "9"), listOf("4", "5", "6"), listOf("1", "2", "3"))
                rows.forEachIndexed { r, row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { k ->
                            val ok = BaseN.allowed(k[0], base)
                            ToolKey(k, if (ok) NumPadLook.digitBg() else NumPadLook.digitBg().copy(alpha = 0.35f), NumPadLook.digitInk().copy(alpha = if (ok) 1f else 0.4f), 24) { digit(k[0]) }
                        }
                        when (r) {
                            0 -> SplitClearKey(1f, 50.dp, 12.dp, onClearAll = { textA = ""; textB = "" }, onBack = { edit { it.dropLast(1) } }, onClearField = { edit { "" } })
                            1 -> ToolKey("±", opBg, NumPadLook.signInk(), 24) { negate() }
                            else -> ToolKey(if (active == 1) t("Done", "শেষ") else t("Next", "পরের"), NumPadLook.nextBg(opBg), NumPadLook.nextInk(ambText), 16) { if (active == 0) active = 1 else pad.open = false }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolKey("0", NumPadLook.digitBg(), NumPadLook.digitInk(), 24) { digit('0') }
                    val zeros = BaseN.allowed('0', base)
                    ToolKey("00", NumPadLook.digitBg(), NumPadLook.digitInk(), 24) { if (zeros) { digit('0'); digit('0') } }
                    // The old C key is gone (AC lives in the split key above), so the equals key spans two cells
                    Key(modifier = Modifier.weight(2f), container = if (WhiteLook.on) WhiteLook.Num else GColors.Surface, shape = RoundedCornerShape(12.dp), height = 50.dp, onClick = { pad.open = false; tab = 1 }) {
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).chosen(true), contentAlignment = Alignment.Center) {
                            KeyLabel("=", 20, FontWeight.Bold, NumPadLook.doneInk())
                        }
                    }
                }
            } }
        } else {
            ToolChips(opTitles(), op, compact = true) { op = it }
            if (demoOn) DemoLine(t("The answer of the sample. Type your numbers on the Input tab.", "এটি নমুনার ফল। \"ইনপুট\" ঘরে নিজের সংখ্যা লিখুন।"))
            Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page).faint(demoOn), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (valueA == null || valueB == null) {
                    BasicText(t("A number is outside the 32-bit range", "একটি সংখ্যা ৩২ বিটের সীমার বাইরে"), style = TextStyle(color = ambText, fontSize = 18.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                } else {
                    val result: EqResult = if (op == 0) EqResult(BaseN.rows(valueA), null) else BaseN.apply(op - 1, valueA, valueB)
                    BasicText(
                        "A = " + BaseN.format(valueA, BaseN.DEC) + (if (op != 0 && op != 10 && op != 11) "     B = " + BaseN.format(valueB, BaseN.DEC) else ""),
                        style = TextStyle(color = GColors.TextSecondary, fontSize = 15.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
                    )
                    val note = result.note
                    if (note != null) {
                        BasicText(note, style = TextStyle(color = ambText, fontSize = 18.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily), modifier = Modifier.padding(top = 4.dp))
                    }
                    result.rows.forEach { row -> BaseLine(row) { if (!demoOn) onUse(it) } }
                    if (result.rows.isNotEmpty() && !demoOn) {
                        BasicText(t("Tap the DEC line to use it in the calculator", "DEC লাইনে ট্যাপ করলে ক্যালকুলেটরে বসবে"), modifier = Modifier.padding(top = 6.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                    }
                }
            }
        }
    }
}

/** One line of the answer: the base on the left and the number, which may wrap, on the right. */
@Composable
private fun BaseLine(row: EqRow, onUse: (String) -> Unit) {
    val numeric = row.numeric
    Row(
        Modifier.fillMaxWidth().then(
            if (numeric != null) Modifier.clickable { onUse(if (numeric.startsWith(TOOL_MINUS)) "($numeric)" else numeric) } else Modifier,
        ).padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        BasicText(row.label, modifier = Modifier.padding(end = 14.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            val size = if (row.text.length > 24) 17 else if (row.text.length > 14) 22 else 30
            BasicText(row.text, maxLines = 2, style = TextStyle(color = GColors.TextPrimary, fontSize = size.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
        }
    }
}
