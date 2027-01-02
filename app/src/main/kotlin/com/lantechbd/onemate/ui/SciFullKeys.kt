package com.lantechbd.onemate.ui

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcReducer
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.engine.Sci
import com.lantechbd.onemate.engine.TextKeys

/**
 * Full-screen Scientific keyboard (Expand): one page, 77 keys of six columns, every key with two functions.
 * The big label runs normally; the small amber label in the corner runs while SHIFT (or INV) is locked on.
 * [group] picks the colour of the key.
 */
internal class FullKey(val main: SciKey, val alt: SciKey?, val group: Char)

// ---- Key builders (every key is built from the keys of the classic pages, so the actions stay the same) ----

/** A copy of [k] without its own second function (the second function is a key of its own here). */
private fun fkPlain(k: SciKey) = SciKey(
    k.label, k.action, info = k.info, isOn = k.isOn, tool = k.tool, icon = k.icon, span = k.span, dynLabel = k.dynLabel, stat = k.stat,
)

/** The built-in second function of [k] (for example sin and sin-1) as a key of its own; null when it has none. */
private fun fkInnerAlt(k: SciKey): SciKey? {
    val label = k.alt
    val act = k.altAction
    if (label == null || act == null) return null
    val info = if (act is CalcAction.Const) Sci.constantInfo(act.name) else null
    return SciKey(label, act, info = info)
}

/** A key whose second function is built into the key. */
private fun fkDual(k: SciKey, g: Char) = FullKey(fkPlain(k), fkInnerAlt(k), g)

/** Two separate keys of the classic pages shared on one key. */
private fun fkPair(a: SciKey, b: SciKey, g: Char) = FullKey(fkPlain(a), fkPlain(b), g)

/** A dead key keeps the keyboard alive if a label is ever missing (it does nothing). */
private fun fkDead(label: String) = SciKey(label, CalcAction.Seq(emptyList()))

private fun fkP(label: String): SciKey = keysByLabel[label] ?: fkDead(label)
private fun fkConst(label: String): SciKey = constKeysByLabel[label] ?: fkDead(label)
private fun fkSi(label: String): SciKey = siKeysByLabel[label] ?: fkDead(label)
private fun fkStat(label: String): SciKey = statKey(label)

/** The 13 rows of the keyboard. Colour letters: b trig, g hyperbolic, t powers, v logs, r counting, o constants and variables, m angles and complex, s statistics, c SI letters, p functions and solver. */
// v0.1.374: keys sorted into groups (sample E45): trigonometry and powers (rows 1-3), logs and number tools (4-5), memory,
// functions, solve and complex numbers (6-7), statistics (8), constants with Norm, Sci and backspace (9-13)
private fun buildFullRows(): List<List<FullKey?>> = listOf(
    listOf(fkDual(fkP("sin"), 'b'), fkDual(fkP("cos"), 'b'), fkDual(fkP("tan"), 'b'), fkDual(fkP("sec"), 'b'), fkDual(fkP("csc"), 'b'), fkDual(fkP("cot"), 'b')),
    listOf(fkDual(fkP("sinh"), 'g'), fkDual(fkP("cosh"), 'g'), fkDual(fkP("tanh"), 'g'), fkPair(fkP("π"), fkP("e"), 'o'), fkPair(fkP("Ans"), fkP("PreAns"), 'o'), fkPair(fkP("°"), fkP("′"), 'm')),
    listOf(fkPair(fkP("DMS"), fkP("″"), 'm'), fkDual(fkP("Pol r"), 'm'), fkDual(fkP("Rec x"), 'm'), fkDual(fkP("√"), 't'), fkPair(fkP("x²"), fkP("x³"), 't'), fkDual(fkP("xʸ"), 't')),
    listOf(fkDual(fkP("ln"), 'v'), fkDual(fkP("log"), 'v'), fkPair(fkP("EXP"), fkP("2ˣ"), 'v'), fkPair(fkP("logb"), fkP("ENG"), 'p'), fkPair(fkP("n!"), fkP("1/x"), 'r'), fkPair(fkP("nPr"), fkP("nCr"), 'r')),
    listOf(fkPair(fkP("mod"), fkP("|x|"), 'r'), fkPair(fkP("⌊x⌋"), fkP("⌈x⌉"), 'p'), fkPair(fkP("GCD"), fkP("LCM"), 'p'), fkPair(fkP("RanInt"), fkP("Rand"), 'p'), fkDual(fkP("a b/c"), 'p'), fkPair(fkP("÷R"), fkP("="), 'p')),
    listOf(fkPair(fkP("STO"), fkP("Clr"), 'o'), fkPair(fkP("A"), fkP("B"), 'o'), fkPair(fkP("D"), fkP("F"), 'o'), fkPair(fkP("X"), fkP("Y"), 'o'), fkPair(fkP("ƒ1"), fkP("ƒ2"), 'p'), fkPair(fkP("ƒ3"), fkP("ƒ4"), 'p')),
    listOf(fkPair(fkP("ƒ5"), fkP("ƒ6"), 'p'), fkPair(fkP("ƒ7"), fkConst("Mu"), 'p'), fkPair(fkP("CALC"), fkP("SOLVE"), 'p'), fkDual(fkP("Re"), 'm'), fkPair(fkP("i"), fkP("∠"), 'm'), fkPair(fkP("conj"), fkP("arg"), 'm')),
    listOf(fkPair(fkStat("n"), fkStat("Σx"), 's'), fkPair(fkStat("Σx²"), fkStat("x̄"), 's'), fkPair(fkStat("σx"), fkStat("sx"), 's'), fkPair(fkStat("minX"), fkStat("maxX"), 's'), fkPair(fkStat("Σy"), fkStat("Σy²"), 's'), fkPair(fkStat("Σxy"), fkStat("ȳ"), 's')),
    listOf(fkPair(fkSi("k"), fkSi("M"), 'c'), fkPair(fkSi("G"), fkSi("T"), 'c'), fkPair(fkSi("m"), fkSi("µ"), 'c'), fkPair(fkSi("n"), fkSi("p"), 'c'), fkPair(fkSi("f"), fkP("Rec."), 'c'), fkDual(fkConst("g"), 's')),
    listOf(fkDual(fkConst("c"), 'b'), fkDual(fkConst("h"), 'v'), fkDual(fkConst("G"), 's'), fkDual(fkConst("q"), 'm'), fkDual(fkConst("NA"), 't'), fkDual(fkConst("kB"), 'r')),
    listOf(fkDual(fkConst("R"), 'r'), fkDual(fkConst("ε₀"), 'b'), fkDual(fkConst("μ₀"), 'b'), fkDual(fkConst("me"), 'g'), fkDual(fkConst("mp"), 'g'), fkDual(fkConst("σ"), 'v')),
    listOf(fkDual(fkConst("atm"), 't'), fkDual(fkConst("T₀"), 'r'), fkDual(fkConst("λc"), 'm'), fkDual(fkConst("λcn"), 'c'), fkDual(fkConst("μp"), 'g'), fkDual(fkConst("μn"), 'p')),
    // The sixth cell of the last row is the backspace key
    listOf(fkDual(fkConst("c₁"), 'b'), fkDual(fkConst("ke"), 'v'), fkDual(fkConst("Rk"), 'm'), fkPair(fkP("Norm"), fkP("Fix"), 'p'), fkPair(fkP("Sci"), fkP("SI out"), 'p'), null),
)

// ---- Look ----

// v0.1.358: the gap between two keys is the same sideways and up-down (8.4 dp). The row pitch (key height + gap) stays 33.5 dp as in v0.1.355,
// so the keys are lower (25.1 dp) and, with the wider gap, about 6 % narrower, and the result box keeps its size
private val FULL_PITCH: Dp = 33.5.dp
private val FULL_GAP: Dp = 8.4.dp
private val FULL_KEY_H: Dp = FULL_PITCH - FULL_GAP
// v0.1.359: corners of all keys halved (7 and 8 dp before)
private val FULL_KEY_R: Dp = 3.5.dp

/** v0.1.362: the keys of the simple light look are pills. */
// v0.1.370: half as round (3 dp, was 6 dp; sample E34)
private fun keyR(): Dp = if (WhiteLook.on) 3.dp else FULL_KEY_R
/** v0.1.362: the small corner labels stand a fixed distance further left in the pill keys, so they stay inside the rounded end. */
private fun cornerEnd(): Dp = if (WhiteLook.on) 5.dp else 4.dp
private fun cornerTop(): Dp = if (WhiteLook.on) 1.5.dp else 2.dp
/** v0.1.362: a white key of the simple light look has a soft shadow. */
private fun Modifier.keyShadow(): Modifier = if (WhiteLook.on) this.whiteSoft(RoundedCornerShape(keyR())) else this

/** v0.1.283: fill of a key whose function is switched on (Norm, Fix, ENG, STO): violet, not amber, because amber is for the operators. */
private val FULL_ON_FILL = Color(0xFF6D45D1)

/** Key colour and text colour of a colour group. */
private fun groupColors(g: Char, dark: Boolean): Pair<Color, Color> = if (dark) when (g) {
    'b' -> Color(0xFF1B2740) to Color(0xFF8FB4F0)
    'g' -> Color(0xFF173326) to Color(0xFF5FD09A)
    't' -> Color(0xFF17343A) to Color(0xFF4FD0C0)
    'v' -> Color(0xFF2A1F45) to Color(0xFFB794F6)
    'r' -> Color(0xFF3A201F) to Color(0xFFF08A80)
    'o' -> Color(0xFF2C3318) to Color(0xFFB8E04A)
    'm' -> Color(0xFF3A1F36) to Color(0xFFE48BE0)
    's' -> Color(0xFF352F24) to Color(0xFFE8D5A8)
    'c' -> Color(0xFF13343D) to Color(0xFF6FDCF0)
    else -> Color(0xFF232B33) to Color(0xFFA9B8C6)
} else if (WhiteLook.on) {
    // v0.1.362 (sample "Expand M2.4"): every function key is one soft tint with a dark sign
    WhiteLook.Fn to WhiteLook.NumInk
} else when (g) {
    // v0.1.361 (sample "Expand White"): solid keys with white signs on the white page
    'b' -> Color(0xFF2F6FD6) to Color.White
    'g' -> Color(0xFF1F9460) to Color.White
    't' -> Color(0xFF12877B) to Color.White
    'v' -> Color(0xFF5A4FCF) to Color.White
    'r' -> Color(0xFFC2504A) to Color.White
    'o' -> Color(0xFF9A8510) to Color.White
    'm' -> Color(0xFFB0489A) to Color.White
    's' -> Color(0xFFA8692A) to Color.White
    'c' -> Color(0xFF1483A8) to Color.White
    else -> Color(0xFF3A3F49) to Color.White
}

/** Plain keys (AC, brackets, CE, digits): one dark tile on the panel, as in the sample. */
/** v0.1.356: fill of the editing keys and the number pad. e = arrows, brackets, CE (teal); a = AC (red); p = % (brown); d = digits and dot (blue); v = backspace (violet, as Norm). */
internal fun kindFill(kind: Char, dark: Boolean): Color = if (dark) when (kind) {
    'e' -> Color(0xFF184642)
    'a' -> Color(0xFF602426)
    'p' -> Color(0xFF5C421C)
    'v' -> FULL_ON_FILL
    else -> Color(0xFF283862)
} else if (WhiteLook.on) {
    // v0.1.362: editing keys and the number pad are white keys (sample M2.4)
    WhiteLook.Num
} else when (kind) {
    // v0.1.361: solid keys with white signs in the light theme
    'e' -> Color(0xFF2E7D73)
    'a' -> Color(0xFFDA423F)
    'p' -> Color(0xFFB87A10)
    'v' -> FULL_ON_FILL
    else -> Color(0xFF2B3A6B)
}

/** v0.1.361: sign colour on the solid keys of the Expand keyboard: white in the light theme, the text colour in the dark one. */
private fun solidInk(dark: Boolean): Color = if (dark) GColors.TextPrimary else if (WhiteLook.on) WhiteLook.NumInk else Color.White
/** Small amber texts on those keys: the accent in the dark theme, a light amber on the solid keys of the light theme. */
private fun solidAmber(dark: Boolean, text: Boolean): Color = if (!dark) (if (WhiteLook.on) WhiteLook.CornerGrey else Color(0xFFFFE3A8)) else if (text) GColors.AmberText else GColors.Amber

private fun plainKeyColor(dark: Boolean): Color = if (dark) Color(0xFF1F1F1F) else Color(0xFFF8F9FB)
// v0.1.361: no panel behind the keys in the light theme (the keys stand on the white page)
private fun panelColor(dark: Boolean): Color = if (dark) Color(0xFF1B1B1B) else Color.Transparent

/** Line icons on a 24 x 24 grid. */
private val ArrowRightIcon = listOf("M4 12h16", "M14 6l6 6-6 6")
private val ArrowLeftIcon = listOf("M20 12H4", "M10 6l-6 6 6 6")

/** What one press does: runs [key] (its main or its second function). A long press shows the note of the key. */
private fun pressFull(context: android.content.Context, state: CalcState, key: SciKey, long: Boolean, onAction: (CalcAction) -> Unit, onTool: (String) -> Unit) {
    pressSciKey(context, state, key, long, false, onAction, onTool) { }
    if (!long && key.action == CalcAction.ToggleMixed) {
        Toast.makeText(context, if (state.mixed) t("Fractions: d/c", "ভগ্নাংশ: d/c") else t("Fractions: a b/c", "ভগ্নাংশ: a b/c"), Toast.LENGTH_SHORT).show()
    }
}

/**
 * The full-screen Scientific keyboard: 13 rows of function keys, then the editing keys and the number pad,
 * all on one dark panel. SHIFT (locked on with one press, off with the next) and the INV word above share one state.
 */
@Composable
internal fun SciFullKeypad(
    state: CalcState, onAction: (CalcAction) -> Unit, onMemory: () -> Unit, tools: KeyTools, onTool: (String) -> Unit,
) {
    val context = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) { FunctionStore.load(context) }
    val dark = UiSettings.shownDark
    val shift = SciUi.inv
    val rows = remember { buildFullRows() }
    val onKey: (SciKey, Boolean) -> Unit = { key, long -> pressFull(context, state, key, long, onAction, onTool) }
    Column(
        // Light theme: no side padding, so the keys line up with the answer box above them
        // v0.1.362: in the light theme the panel is not clipped, so the four corner keys are not cut at their corners
        Modifier.fillMaxWidth().then(if (dark) Modifier.clip(RoundedCornerShape(14.dp)) else Modifier).background(panelColor(dark)).padding(horizontal = if (dark) 6.dp else 0.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(FULL_GAP),
    ) {
        rows.forEachIndexed { ri, row ->
            // v0.1.383 (samples E93, E94): no extra room between the groups any more; every row has the same gap as the keys side by side
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FULL_GAP)) {
                row.forEach { fk ->
                    if (fk != null) FullKeyBox(fk, state, shift, dark, onKey)
                    else if (ri == rows.lastIndex) FullBackspaceKey(shift, dark, onAction, onMemory)
                    else Spacer(Modifier.weight(1f).height(FULL_KEY_H))
                }
            }
        }
        // v0.1.374: the number pad in the usual order (sample E45): 7 8 9 AC CE divide / 4 5 6 ( ) times / 1 2 3 right left minus /
        // SHIFT 0 . % = plus. The second functions of the arrows and brackets stay with their keys.
        // v0.1.383 (sample E94): above the number pad two thirds of the former room (13.2 dp instead of 19.8 dp)
        // v0.1.286: this block is the place where a sideways move of one finger turns the page (Basic, Convert), as on the small keyboard
        Column(Modifier.fillMaxWidth().then(if (WhiteLook.on) Modifier.padding(top = 4.8.dp) else Modifier).flipZone(sci = true), verticalArrangement = Arrangement.spacedBy(FULL_GAP)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FULL_GAP)) {
                "789".forEach { d -> FullDigitKey(d.toString(), dark) { onAction(CalcAction.Digit(d)) } }
                FullEditKey(shift, dark, { word("AC", 14.sp, bold = true, red = true) }, { onAction(CalcAction.AllClear) }, kind = 'a')
                // v0.1.362: CE has no second function any more (the mouse sign is gone from this keyboard)
                FullEditKey(shift, dark, { word("CE", 14.sp, bold = true, red = true) }, { onAction(CalcAction.ClearEntry) })
                FullOperatorKey(CalcReducer.DIVIDE) { onAction(CalcAction.Operator(CalcReducer.DIVIDE)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FULL_GAP)) {
                "456".forEach { d -> FullDigitKey(d.toString(), dark) { onAction(CalcAction.Digit(d)) } }
                FullEditKey(shift, dark, { word("(", 19.4.sp) }, { onAction(CalcAction.OpenBracket) },
                    shiftFace = { icon(UndoIcon, amber = true) }, shiftTap = { onAction(CalcAction.Undo) }, cornerFace = { cornerIcon(UndoIcon) })
                FullEditKey(shift, dark, { word(")", 19.4.sp) }, { onAction(CalcAction.CloseBracket) },
                    shiftFace = { icon(RedoIcon, amber = true) }, shiftTap = { onAction(CalcAction.Redo) }, cornerFace = { cornerIcon(RedoIcon) })
                FullOperatorKey(CalcReducer.TIMES) { onAction(CalcAction.Operator(CalcReducer.TIMES)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FULL_GAP)) {
                "123".forEach { d -> FullDigitKey(d.toString(), dark) { onAction(CalcAction.Digit(d)) } }
                FullEditKey(shift, dark, { icon(ArrowRightIcon) }, { TextKeys.move(state.expression, state.cursor, true, false).let { onAction(CalcAction.SetCursor(it)) } },
                    // v0.1.369: SHIFT + this key opens the list of pages (Basic, Scientific, Convert, Electrical, Electronics, CNC)
                    // v0.1.456: the sign of the shortcuts in Mate blue, small in the corner and large while SHIFT is on
                    shiftFace = { if (WhiteLook.on) icon(ShortcutIcon, ink = WhiteLook.BlueDeep, stroke = SHORTCUT_LINE) else icon(ShortcutIcon, amber = true) }, shiftTap = { PageChooser.show() },
                    cornerFace = { if (WhiteLook.on) cornerIcon(ShortcutIcon, WhiteLook.BlueDeep) else cornerIcon(ShortcutIcon) })
                FullEditKey(shift, dark, { icon(ArrowLeftIcon) }, { TextKeys.move(state.expression, state.cursor, false, false).let { onAction(CalcAction.SetCursor(it)) } },
                    shiftFace = { word("M", 15.sp, bold = true, amber = true) }, shiftTap = { onMemory() }, cornerFace = { cornerWord("M") })
                FullOperatorKey(CalcReducer.MINUS) { onAction(CalcAction.Operator(CalcReducer.MINUS)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FULL_GAP)) {
                FullShiftKey(shift, dark)
                FullDigitKey("0", dark) { onAction(CalcAction.Digit('0')) }
                FullDigitKey(".", dark) { onAction(CalcAction.Dot) }
                FullEditKey(shift, dark, { word("%", 17.6.sp) }, { onAction(CalcAction.Percent) }, kind = 'p')
                FullOperatorKey('=') { onAction(CalcAction.Equals) }
                FullOperatorKey(CalcReducer.PLUS) { onAction(CalcAction.Operator(CalcReducer.PLUS)) }
            }
        }
    }
}

/** v0.1.374: rows that start a new group of keys (see buildFullRows). */

// ---- Keys ----

// v0.1.358: all key texts about 12 % smaller; v0.1.360: the small corner labels are 10 sp again (bigger than before), fixed to the top right so they grow left and down
private fun labelSize(label: String): TextUnit = if (label.length >= 5) 9.7.sp else if (label.length == 4) 10.6.sp else if (label.length == 3) 11.4.sp else 13.2.sp

/**
 * v0.1.356.1: tap / hold gesture of a two-function key. Released before 1 s = [onTap]; held 1 s to 3 s = [onHold] (the second
 * function alone); held 3 s or more = [onLongHold] (the note of the key). A small buzz marks 1 s and 3 s while the finger stays down.
 * A hold on a key without that handler does nothing when a longer one exists, otherwise it counts as a tap. Moving the finger cancels.
 */
@Composable
internal fun Modifier.holdKey(onTap: () -> Unit, onHold: (() -> Unit)?, onLongHold: (() -> Unit)?): Modifier {
    val view = LocalView.current
    val tapNow by rememberUpdatedState(onTap)
    val holdNow by rememberUpdatedState(onHold)
    val longNow by rememberUpdatedState(onLongHold)
    return this.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val startNs = System.nanoTime()
            var oneBuzz = false
            var threeBuzz = false
            var result = 0 // 1 = finger lifted, 2 = finger moved away
            while (result == 0) {
                val usedMs = (System.nanoTime() - startNs) / 1_000_000L
                val wait = if (!oneBuzz) 1000L - usedMs else if (!threeBuzz) 2000L - usedMs else 60_000L
                val event = withTimeoutOrNull(wait.coerceAtLeast(1L)) { awaitPointerEvent() }
                if (event == null) {
                    if (!oneBuzz) { oneBuzz = true; if (holdNow != null) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
                    else if (!threeBuzz) { threeBuzz = true; if (longNow != null) view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
                    continue
                }
                val c = event.changes.firstOrNull { it.id == down.id } ?: continue
                if (!c.pressed) result = 1
                else if ((c.position - down.position).getDistance() > viewConfiguration.touchSlop * 2) result = 2
            }
            if (result == 1) {
                val ms = (System.nanoTime() - startNs) / 1_000_000L
                val long = longNow
                val hold = holdNow
                when {
                    // v0.1.387: the value comes after 2 s (was 3 s)
                    ms >= 2000L && long != null -> long()
                    ms >= 1000L && hold != null -> hold()
                    // Held between 1 s and 2 s on a key that has only a note: nothing happens (the note needs 2 s)
                    ms >= 1000L && long != null -> Unit
                    else -> tapNow()
                }
            }
        }
    }
}

/** One function key: the main label big, the second function small and amber in the corner (big and amber while SHIFT is on). */
@Composable
private fun RowScope.FullKeyBox(fk: FullKey, state: CalcState, shift: Boolean, dark: Boolean, onKey: (SciKey, Boolean) -> Unit) {
    val view = LocalView.current
    val showAlt = shift && fk.alt != null
    val active = if (showAlt && fk.alt != null) fk.alt else fk.main
    val on = active.isOn?.invoke(state) == true
    val (fill, ink) = groupColors(fk.group, dark)
    val mainLabel = fk.main.dynLabel?.invoke(state) ?: fk.main.label
    // The corner label stays amber on every key, also on a key that is switched on (violet)
    val cornerInk = solidAmber(dark, false)
    val altLabel = (fk.alt?.dynLabel?.invoke(state) ?: fk.alt?.label)?.removePrefix("⇄ ")
    val shownLabel = if (showAlt && altLabel != null) altLabel else mainLabel
    Box(
        Modifier.weight(1f).height(FULL_KEY_H).clip(RoundedCornerShape(keyR()))
            // v0.1.369: a switched-on key (Norm, Fix, Sci ...) has the blue of the equals key in the simple light look
            // v0.1.389 (sample E113): the soft blue of the equals key with a blue label
            .background(if (on) (if (WhiteLook.on) WhiteLook.EqSoft else FULL_ON_FILL) else fill)
            .holdKey(
                onTap = { keyTap(view); onKey(active, false) },
                // 1 s: the second function of this key alone (SHIFT stays off); 2 s: the note or value of the key
                onHold = if (!showAlt && fk.alt != null) ({ fk.alt?.let { onKey(it, false) } }) else null,
                onLongHold = { onKey(active, true) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            shownLabel, maxLines = 1,
            // v0.1.360: the main text stands lower when a corner label is shown, so the bigger corner label never covers it
            modifier = Modifier.padding(top = if (altLabel != null && !showAlt) 9.dp else 0.dp),
            style = TextStyle(
                // v0.1.397 (sample E134-A): light look: softer ink, normal weight, a little smaller
                color = if (on) (if (WhiteLook.on) WhiteLook.BlueDeep else Color.White) else if (showAlt) (if (WhiteLook.on) WhiteLook.Blue else solidAmber(dark, true)) else if (WhiteLook.on) WhiteLook.SoftInk else ink,
                fontSize = labelSize(shownLabel) * (if (WhiteLook.on) WhiteLook.FnWordScale else 1f), fontWeight = if (WhiteLook.on && !on) FontWeight.Normal else FontWeight.Medium, fontFamily = InterFamily,
            ),
        )
        if (altLabel != null && !showAlt) {
            BasicText(
                altLabel, maxLines = 1,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = cornerTop(), end = cornerEnd()),
                // v0.1.364: smaller and lighter in the simple light look, so it does not crowd the main label
                style = TextStyle(color = if (on && WhiteLook.on) WhiteLook.BlueDeep.copy(alpha = 0.85f) else if (WhiteLook.on) WhiteLook.CornerBlue else cornerInk, fontSize = if (WhiteLook.on) 7.8.sp else 10.sp, fontWeight = if (WhiteLook.on) FontWeight.Medium else FontWeight.SemiBold, fontFamily = InterFamily),
            )
        }
    }
}

/** Backspace. v0.1.362: M (the memory sheet) moved to the left-arrow key, so this key only deletes. */
@Composable
private fun RowScope.FullBackspaceKey(shift: Boolean, dark: Boolean, onAction: (CalcAction) -> Unit, onMemory: () -> Unit) {
    val view = LocalView.current
    Box(
        Modifier.weight(1f).height(FULL_KEY_H).keyShadow().clip(RoundedCornerShape(keyR()))
            // v0.1.369: blue as the equals key, white sign (simple light look)
            // v0.1.389 (sample E113): the soft blue of the equals key with a blue sign
            .background(if (WhiteLook.on) WhiteLook.EqSoft else kindFill('v', dark))
            .holdKey(
                onTap = { keyTap(view); onAction(CalcAction.Backspace) },
                onHold = null,
                onLongHold = null,
            ),
        contentAlignment = Alignment.Center,
    ) {
        SvgIcon(Icons.Backspace, 17.6.dp, if (WhiteLook.on) WhiteLook.BlueDeep else Color.White, 1.9f)
    }
}

/**
 * An editing key (AC, %, arrows, brackets, CE). With [shiftTap] it has a second function: the corner shows [cornerFace],
 * and while SHIFT is on the key shows [shiftFace] and runs [shiftTap] instead.
 */
@Composable
private fun RowScope.FullEditKey(
    shift: Boolean, dark: Boolean, face: @Composable BoxScope2.() -> Unit, tap: () -> Unit,
    shiftFace: (@Composable BoxScope2.() -> Unit)? = null, shiftTap: (() -> Unit)? = null, cornerFace: (@Composable BoxScope2.() -> Unit)? = null,
    kind: Char = 'e',
) {
    val view = LocalView.current
    val second = shift && shiftTap != null
    Box(
        Modifier.weight(1f).height(FULL_KEY_H).keyShadow().clip(RoundedCornerShape(keyR())).background(kindFill(kind, dark))
            .holdKey(
                onTap = { keyTap(view); if (second && shiftTap != null) shiftTap() else tap() },
                // v0.1.356.1: held 1 s = the second function of the key alone
                onHold = if (shiftTap != null && !second) ({ shiftTap() }) else null,
                onLongHold = null,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (second && shiftFace != null) BoxScope2.shiftFace() else BoxScope2.face()
        if (!second && cornerFace != null) Box(Modifier.align(Alignment.TopEnd).padding(top = if (WhiteLook.on) 2.dp else 3.dp, end = cornerEnd())) { BoxScope2.cornerFace() }
    }
}

/** Helper scope so a key face can be written as a short lambda. */
private object BoxScope2 {
    @Composable
    fun icon(paths: List<String>, amber: Boolean = false, ink: Color? = null, stroke: Float = 2f) {
        SvgIcon(paths, 17.6.dp, ink ?: if (amber) solidAmber(UiSettings.shownDark, false) else solidInk(UiSettings.shownDark), stroke)
    }

    @Composable
    fun word(text: String, size: TextUnit, bold: Boolean = false, amber: Boolean = false, red: Boolean = false) {
        BasicText(
            text, maxLines = 1,
            style = TextStyle(color = if (red && WhiteLook.on) WhiteLook.Red else if (amber) solidAmber(UiSettings.shownDark, false) else solidInk(UiSettings.shownDark), fontSize = size, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium, fontFamily = InterFamily),
        )
    }

    @Composable
    fun cornerIcon(paths: List<String>, ink: Color? = null, stroke: Float = 2.6f) {
        SvgIcon(paths, 11.dp, ink ?: if (WhiteLook.on) WhiteLook.CornerBlue else solidAmber(UiSettings.shownDark, true), stroke)
    }

    @Composable
    fun cornerWord(text: String) {
        BasicText(text, maxLines = 1, style = TextStyle(color = if (WhiteLook.on) WhiteLook.CornerBlue else solidAmber(UiSettings.shownDark, true), fontSize = if (WhiteLook.on) 7.8.sp else 10.sp, fontWeight = if (WhiteLook.on) FontWeight.Medium else FontWeight.SemiBold, fontFamily = InterFamily))
    }
}

@Composable
private fun RowScope.FullDigitKey(label: String, dark: Boolean, onClick: () -> Unit) {
    val view = LocalView.current
    Box(
        Modifier.weight(1f).height(FULL_KEY_H).keyShadow().clip(RoundedCornerShape(keyR())).background(kindFill('d', dark))
            .combinedClickable(onClick = { keyTap(view); onClick() }),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, maxLines = 1, style = TextStyle(color = solidInk(dark), fontSize = 19.4.sp, fontWeight = FontWeight.Normal, fontFamily = InterFamily))
    }
}

@Composable
private fun RowScope.FullOperatorKey(symbol: Char, onClick: () -> Unit) {
    val view = LocalView.current
    Box(
        Modifier.weight(1f).height(FULL_KEY_H).then(if (WhiteLook.on && symbol == '=') Modifier.whiteSoft(RoundedCornerShape(keyR())) else Modifier).clip(RoundedCornerShape(keyR()))
            // v0.1.362: the equals key is blue, the other operators light grey (sample M2.4)
            .background(if (WhiteLook.on) (if (symbol == '=') WhiteLook.EqSoft else WhiteLook.Op) else GColors.Amber)
            .combinedClickable(onClick = { keyTap(view); onClick() }),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(symbol.toString(), maxLines = 1, style = TextStyle(color = if (WhiteLook.on) (if (symbol == '=') WhiteLook.BlueDeep else WhiteLook.NumInk) else GColors.Ink, fontSize = 19.4.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
    }
}

/** SHIFT: one press locks it on (amber), the next press unlocks it. The INV word above the result is the same switch. */
@Composable
private fun RowScope.FullShiftKey(shift: Boolean, dark: Boolean) {
    val view = LocalView.current
    Box(
        Modifier.weight(1f).height(FULL_KEY_H).keyShadow().clip(RoundedCornerShape(keyR()))
            // v0.1.358: off = the violet of a switched-on Norm key (as backspace); on = amber. v0.1.362: white, and blue when on
            // v0.1.369: simple light look: always the blue of the equals key, a deeper blue while SHIFT is on
            // v0.1.389 (sample E113): off = the soft blue of the equals key with a blue word; on = deep blue with a white word
            .background(if (WhiteLook.on) (if (shift) WhiteLook.BlueDeep else WhiteLook.EqSoft) else if (shift) GColors.Amber else kindFill('v', dark))
            .combinedClickable(onClick = { keyTap(view); SciUi.inv = !SciUi.inv }),
        contentAlignment = Alignment.Center,
    ) {
        BasicText("SHIFT", maxLines = 1, style = TextStyle(color = if (WhiteLook.on) (if (shift) Color.White else WhiteLook.BlueDeep) else if (shift) GColors.Ink else Color.White, fontSize = 10.6.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
    }
}
