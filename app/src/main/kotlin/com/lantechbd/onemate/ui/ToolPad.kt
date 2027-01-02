package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.EqRow
import com.lantechbd.onemate.engine.Sci

/** Editing of the expressions that are typed in the function tools (Σ, ∫, d/dx, SOLVE, CALC, TABLE). */
internal object ExprEdit {
    private const val OPERATORS = "+−×÷"
    private const val RELATIONS = "=≠<>≤≥"
    private val VALUE_KEYS = setOf("π", "e", "X", "Y", "A", "B", "C", "D", "F", "n")

    /** True when the text ends with something that is a value (a number, a bracket, a constant, a variable). */
    fun endsWithValue(t: String): Boolean {
        if (t.isEmpty()) return false
        val c = t.last()
        return c.isDigit() || c in ".)!²³%πeXYABCDFn"
    }

    private fun open(t: String): Int = t.count { it == '(' } - t.count { it == ')' }

    /** The text with every missing closing bracket added, ready for the evaluator. */
    fun closed(t: String): String = t + ")".repeat(Math.max(0, open(t)))

    /** Deletes the last sign; a function name goes away with its opening bracket. */
    fun back(t: String): String {
        if (t.endsWith("(")) {
            val before = t.dropLast(1)
            val fn = Sci.functionAtEnd(before)
            if (fn != null) return before.dropLast(fn.length)
        }
        return t.dropLast(1)
    }

    private fun operator(t: String, op: String): String {
        if (t.isEmpty()) return if (op == "−") "−" else t
        val last = t.last()
        if (last == '(' || last in RELATIONS || last == '^') return if (op == "−") t + op else t
        if (last in OPERATORS) {
            // A minus after × or ÷ is the sign of the next number; otherwise the new operator takes the place of the old one
            if (op == "−" && (last == '×' || last == '÷')) return t + op
            var base = t.dropLast(1)
            while (base.isNotEmpty() && base.last() in OPERATORS) base = base.dropLast(1)
            if (base.isEmpty() || base.last() in "(=≠<>≤≥^") return t
            return base + op
        }
        return t + op
    }

    /** The text after the key [k] is pressed. A missing × between two values is added. */
    fun key(t: String, k: String): String {
        val value = endsWithValue(t)
        return when {
            k.length == 1 && k[0].isDigit() -> if (value && !t.last().isDigit() && t.last() != '.') "$t×$k" else t + k
            k == "." -> {
                val segment = t.takeLastWhile { it.isDigit() || it == '.' }
                if (segment.contains('.')) t else if (segment.isNotEmpty()) "$t." else if (value) "$t×0." else "${t}0."
            }
            k == "(" -> if (value) "$t×(" else "$t("
            k == ")" -> if (open(t) > 0 && value) "$t)" else t
            k == "x²" -> if (value) "$t²" else t
            k == "^" -> if (value) "$t^" else t
            k.length == 1 && k[0] in RELATIONS -> if (value && t.none { it in RELATIONS }) "$t$k" else t
            k.length == 1 && k[0] in OPERATORS -> operator(t, k)
            k == "," || k == ";" -> t + k
            k in VALUE_KEYS -> if (value) "$t×$k" else t + k
            else -> if (value) "$t×$k(" else "$t$k("
        }
    }
}

/**
 * Colours of the number keypads of the value boxes (v0.1.384, sample E95-B). In the light look the digits are white,
 * the edit keys light grey with red signs and Next soft blue; every other look keeps its old colours.
 */
internal object NumPadLook {
    val Red = Color(0xFFD93025)
    val NextSoft = Color(0xFFE3ECFD)
    private val Grip = Color(0xFFD6D9DE)

    fun digitBg(): Color = if (WhiteLook.on) WhiteLook.Num else GColors.KeyDigit
    fun digitInk(): Color = if (WhiteLook.on) WhiteLook.NumInk else GColors.Ink
    /** Grey of the edit keys; [dark] is the old colour of the dark look. */
    fun opBg(dark: Color): Color = if (WhiteLook.on) WhiteLook.Op else if (UiSettings.shownDark) dark else GColors.KeyOperator
    /** Sign of AC, CE and the delete key. */
    fun clearInk(): Color = if (WhiteLook.on) Red else GColors.AmberText
    /** Sign of the plus/minus key. */
    fun signInk(): Color = if (WhiteLook.on) WhiteLook.NumInk else GColors.TextPrimary
    /** Background and sign of the Next key; [oldBg] and [oldInk] are kept outside the light look. */
    fun nextBg(oldBg: Color): Color = if (WhiteLook.on) NextSoft else oldBg
    fun nextInk(oldInk: Color): Color = if (WhiteLook.on) WhiteLook.BlueDeep else oldInk
    /** Ring and sign of the last key (Solve, = and the like). */
    fun doneRing(): Color = if (WhiteLook.on) WhiteLook.Blue else GColors.Amber
    fun doneInk(): Color = if (WhiteLook.on) WhiteLook.BlueDeep else GColors.AmberText

    /**
     * In the light look the keypad sits on a light sheet with round top corners, a soft shadow and a small grip line.
     * [bleed] widens the sheet past the page padding on both sides; [inner] is the side padding inside it.
     * Outside the light look only [content] is drawn. v0.1.457: [onClose] draws the arrow at the top right that puts the keypad away.
     */
    @Composable
    fun Sheet(bleed: androidx.compose.ui.unit.Dp, inner: androidx.compose.ui.unit.Dp, bottom: androidx.compose.ui.unit.Dp, onClose: (() -> Unit)? = null, content: @Composable () -> Unit) {
        if (!WhiteLook.on) {
            if (onClose == null) content() else Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) { CloseArrow(onClose); content() }
            return
        }
        val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            Column(
                Modifier.requiredWidth(maxWidth + bleed * 2)
                    .shadow(14.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.10f))
                    .clip(shape).background(WhiteLook.Page)
                    .padding(start = inner, end = inner, top = if (onClose == null) 6.dp else 3.dp, bottom = bottom),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (onClose == null) Box(Modifier.padding(top = 2.dp, bottom = 8.dp).size(width = 36.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(Grip))
                else Box(Modifier.fillMaxWidth().padding(bottom = 3.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(width = 36.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(Grip))
                    Box(Modifier.align(Alignment.CenterEnd)) { CloseArrow(onClose) }
                }
                content()
            }
        }
    }

    @Composable
    private fun CloseArrow(onClose: () -> Unit) {
        Box(Modifier.size(width = 52.dp, height = 32.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClose).padding(end = 7.dp), contentAlignment = Alignment.CenterEnd) {
            SvgIcon(listOf("M6 9.5l6 6 6-6"), 24.dp, if (WhiteLook.on) WhiteLook.BlueDeep else GColors.AmberText, 2.3f)
        }
    }
}

/**
 * One key in two halves: AC on the left, backspace on the right. Holding backspace clears the whole box.
 * [weightValue] is the width in key cells; [height] the key height.
 */
@Composable
internal fun RowScope.SplitClearKey(
    weightValue: Float, height: androidx.compose.ui.unit.Dp, corner: androidx.compose.ui.unit.Dp,
    onClearAll: () -> Unit, onBack: () -> Unit, onClearField: (() -> Unit)? = null,
) {
    val ambText = NumPadLook.clearInk()
    val opBg = NumPadLook.opBg(Color(0xFF2A2A2A))
    Row(Modifier.weight(weightValue), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Key(modifier = Modifier.weight(1f), container = opBg, shape = RoundedCornerShape(topStart = corner, bottomStart = corner, topEnd = 3.dp, bottomEnd = 3.dp), height = height, onClick = onClearAll) {
            KeyLabel("AC", 15, FontWeight.Bold, ambText)
        }
        Key(modifier = Modifier.weight(1f), container = opBg, shape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = corner, bottomEnd = corner), height = height, onClick = onBack, onLongClick = onClearField) {
            KeyLabel("⌫", 18, FontWeight.Medium, if (WhiteLook.on) NumPadLook.Red else GColors.TextPrimary)
        }
    }
}

@Composable
internal fun RowScope.PadKey(label: String, container: Color, color: Color, size: Int, onClick: () -> Unit) {
    Key(modifier = Modifier.weight(1f), container = container, shape = RoundedCornerShape(10.dp), height = 38.dp, onClick = onClick) {
        KeyLabel(label, size, FontWeight.Medium, color)
    }
}

/**
 * Keypad for expressions: functions, digits and operators. [allowEquals] puts an "=" key in place of "abs" (for SOLVE);
 * [extraVariables] adds a row of variable keys (for CALC). The last key ([doneLabel]) is drawn with an amber ring.
 */
@Composable
internal fun ExprPad(
    onKey: (String) -> Unit, onBack: () -> Unit, onClear: () -> Unit, onDone: () -> Unit,
    doneLabel: String, allowEquals: Boolean, extraVariables: List<String> = emptyList(),
    onClearAll: (() -> Unit)? = null, userFunctions: Boolean = true,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    // Keys of the saved own functions (ƒ1 to ƒ7); the row appears only when at least one is defined
    FunctionStore.load(context)
    val own = if (userFunctions) com.lantechbd.onemate.engine.UserFunctions.NAMES.filter { !com.lantechbd.onemate.engine.UserFunctions.bodies[it].isNullOrBlank() } else emptyList()
    val ambText = GColors.AmberText
    val opBg = if (UiSettings.shownDark) Color(0xFF2A2A2A) else GColors.KeyOperator
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (extraVariables.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                extraVariables.forEach { v -> PadKey(v, GColors.SurfaceHigh, ambText, 16) { onKey(v) } }
            }
        }
        if (own.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                own.forEach { name -> PadKey(name, GColors.SurfaceHigh, ambText, 15) { onKey(name) } }
            }
        }
        val functionRows = listOf(
            listOf("sin", "cos", "tan", "ln", "log"),
            listOf("sin⁻¹", "cos⁻¹", "tan⁻¹", "√", if (allowEquals) "=" else "abs"),
            listOf("x²", "^", "π", "e", "X"),
        )
        functionRows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { k -> PadKey(k, GColors.SurfaceHigh, if (k == "=" || k == "X") ambText else GColors.TextPrimary, if (k.length >= 5) 12 else 15) { onKey(k) } }
            }
        }
        val rows = listOf(listOf("7", "8", "9", "(", ")"), listOf("4", "5", "6", "×", "÷"), listOf("1", "2", "3", "+", "−"))
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { k ->
                    when {
                        k[0].isDigit() -> PadKey(k, GColors.KeyDigit, GColors.Ink, 20) { onKey(k) }
                        k == "(" || k == ")" -> PadKey(k, opBg, GColors.TextPrimary, 18) { onKey(k) }
                        else -> PadKey(k, opBg, ambText, 20) { onKey(k) }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PadKey("0", GColors.KeyDigit, GColors.Ink, 20) { onKey("0") }
            PadKey(".", GColors.KeyDigit, GColors.Ink, 20) { onKey(".") }
            // One key in two halves: AC (left) clears every box, the backspace half (right) deletes one sign (held: the whole box)
            Row(Modifier.weight(2f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Key(modifier = Modifier.weight(1f), container = opBg, shape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 3.dp, bottomEnd = 3.dp), height = 38.dp, onClick = onClearAll ?: onClear) {
                    KeyLabel("AC", 15, FontWeight.Bold, ambText)
                }
                Key(modifier = Modifier.weight(1f), container = opBg, shape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 10.dp, bottomEnd = 10.dp), height = 38.dp, onClick = onBack, onLongClick = onClear) {
                    KeyLabel("⌫", 18, FontWeight.Medium, GColors.TextPrimary)
                }
            }
            Key(modifier = Modifier.weight(1f), container = GColors.Surface, shape = RoundedCornerShape(10.dp), height = 38.dp, onClick = onDone) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).chosen(true), contentAlignment = Alignment.Center) {
                    KeyLabel(doneLabel, 15, FontWeight.Bold, ambText)
                }
            }
        }
    }
}

/** A labelled box that shows a typed expression (scrolled to its end); [hint] is shown while it is empty. v0.1.454: with [demo] the hint is a sample, marked so. */
@Composable
internal fun ExprBox(label: String, text: String, hint: String, active: Boolean, modifier: Modifier = Modifier, light: Boolean = false, demo: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val scroll = rememberScrollState()
    LaunchedEffect(text) { scroll.scrollTo(scroll.maxValue) }
    Column(modifier) {
        BasicText(label, maxLines = 1, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp), style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
        Box(
            // v0.1.437: [light] = a white box with a blue ring (the Spreadsheet page in the light look)
            Modifier.fillMaxWidth().height(40.dp).then(if (light) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (light) Color.White else GColors.SurfaceHigh)
                .chosen(active)
                .clickable(onClick = onClick).padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(Modifier.wheelArea(sideways = true).horizontalScroll(scroll)) {
                BasicText(
                    if (text.isEmpty()) hint else text, maxLines = 1, softWrap = false,
                    style = TextStyle(
                        color = if (text.isNotEmpty()) GColors.TextPrimary else if (demo) GColors.TextPrimary.copy(alpha = 0.42f) else GColors.TextSecondary.copy(alpha = 0.6f),
                        fontSize = 18.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily,
                    ),
                )
            }
            if (demo && text.isEmpty() && hint.isNotEmpty()) DemoTag(Modifier.align(Alignment.CenterEnd))
        }
    }
}

/** A row of tabs (for example Input and Result); the chosen one has an amber ring. */
@Composable
internal fun ToolTabs(titles: List<String>, selected: Int, light: Boolean = false, onSelect: (Int) -> Unit) {
    val ambText = GColors.AmberText
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        titles.forEachIndexed { i, title ->
            val on = i == selected
            val shape = RoundedCornerShape(14.dp)
            Box(
                // v0.1.438: [light] = the chosen tab as a soft blue chip with no ring (Base-N in the light look)
                Modifier.height(30.dp).clip(shape).background(if (on) (if (light) WhiteLook.EqSoft else GColors.SurfaceHigh) else Color.Transparent)
                    .chosen(on && !light)
                    .clickable { onSelect(i) }.padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(title, maxLines = 1, style = TextStyle(color = if (on) (if (light) WhiteLook.BlueDeep else ambText) else GColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            }
        }
    }
}

/** One answer line: the name on the left, the number on the right; a tap sends a real number to the calculator. */
@Composable
internal fun ToolResultLine(row: EqRow, onUse: (String) -> Unit, big: Boolean = false) {
    val numeric = row.numeric
    if (numeric == null && row.text.length > 24) {
        // A long answer that is only text: the name above and the whole text under it, never cut short
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            BasicText(row.label, style = TextStyle(color = GColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            BasicText(row.text, style = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
        }
        return
    }
    Row(
        Modifier.fillMaxWidth().then(
            if (numeric != null) Modifier.clickable { onUse(if (numeric.startsWith(TOOL_MINUS)) "($numeric)" else numeric) } else Modifier,
        ).padding(vertical = if (big) 6.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(row.label, style = TextStyle(color = GColors.TextSecondary, fontSize = if (big) 22.sp else 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
        Box(Modifier.weight(1f).padding(start = 12.dp), contentAlignment = Alignment.CenterEnd) {
            val base = if (big) 44 else 24
            val len = row.text.length
            val size = if (len > 30) base * 0.45f else if (len > 20) base * 0.55f else if (len > 16) base * 0.6f else if (len > 10) base * 0.8f else base.toFloat()
            BasicText(row.text, maxLines = 2, style = TextStyle(color = GColors.TextPrimary, fontSize = size.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
        }
    }
}

/** A small round button with a plus or minus sign, and a number between two of them ("Rows − 2 +"). */
@Composable
internal fun ToolStepper(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    val ambText = GColors.AmberText
    val ring = GColors.TextSecondary.copy(alpha = 0.5f)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(label, style = TextStyle(color = GColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
        listOf(-1, 0, 1).forEach { step ->
            if (step == 0) {
                BasicText(value.toString(), style = TextStyle(color = GColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
            } else {
                val enabled = if (step < 0) value > min else value < max
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(GColors.Surface)
                        .then(if (enabled) Modifier.clickable { onChange(value + step) } else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(if (step < 0) "−" else "+", style = TextStyle(color = if (enabled) ambText else ambText.copy(alpha = 0.3f), fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                }
            }
        }
    }
}

/** A small round-cornered choice (for example one of the matrices A B C); the chosen one is filled amber. */
@Composable
internal fun ToolChoice(label: String, on: Boolean, onClick: () -> Unit) {
    val ring = GColors.TextSecondary.copy(alpha = 0.5f)
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier.height(30.dp).clip(shape).background(if (on) AccentFill else GColors.Surface)
            .then(if (on) Modifier else Modifier)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, maxLines = 1, style = TextStyle(color = if (on) AccentInk else GColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
    }
}
