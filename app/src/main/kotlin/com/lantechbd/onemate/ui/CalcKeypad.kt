package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcReducer
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.engine.NumberFormat

// The upright Basic keypad of the calculator screen and its memory sheet.

@Composable
internal fun Keypad(onAction: (CalcAction) -> Unit, onMemory: () -> Unit, tools: KeyTools, state: CalcState? = null) {
    // Basic: the result box is as high as in Scientific; the editing keys are twelve small keys in 3 rows of 4, the number keys a little smaller
    val rowGap = Arrangement.spacedBy(KeyGap + 4.dp)
    val faces = FaceSize(18, 29, 24, 26.dp)
    val pillH = 69.dp
    androidx.compose.runtime.CompositionLocalProvider(LocalKeyBoost provides BASIC_KEY_BOOST) {
    Column(verticalArrangement = rowGap) {
        // Twelve small editing keys, 3 rows of 4 (the other key styles keep their two pill rows)
        if (BarStyles.current.earlier && KeyStyles.basic.k1 == null) {
            FnGrid(faces, onAction, onMemory, tools, state)
        } else {
            PillRow(listOf(FnId.SWITCH, FnId.UNDO, FnId.REDO, FnId.TAG, FnId.OPEN, FnId.CLOSE), pillH, faces, onAction, onMemory, tools, Modifier.fillMaxWidth())
            PillRow(listOf(FnId.AC, FnId.MEM, FnId.SIGN, FnId.PERCENT, FnId.CE, FnId.BACK), pillH, faces, onAction, onMemory, tools, Modifier.fillMaxWidth())
        }
        // A sideways move over the number keys turns the page to the Scientific keypad.
        // v0.1.230: on the Convert page the number keys give their place to that page's own small keyboard
        if (ConvUi.active) ConvKeys(onAction, Modifier.flipZone()) else Column(Modifier.flipZone(), verticalArrangement = rowGap) {
        KeyRow {
            DigitKey('7', onAction); DigitKey('8', onAction); DigitKey('9', onAction)
            OperatorKey(CalcReducer.DIVIDE, onAction)
        }
        KeyRow {
            DigitKey('4', onAction); DigitKey('5', onAction); DigitKey('6', onAction)
            OperatorKey(CalcReducer.TIMES, onAction)
        }
        KeyRow {
            DigitKey('1', onAction); DigitKey('2', onAction); DigitKey('3', onAction)
            OperatorKey(CalcReducer.MINUS, onAction)
        }
        KeyRow {
            DigitKey('0', onAction)
            SingleKey(GColors.KeyDigit, { onAction(CalcAction.Dot) }) { KeyLabel(".", (30 * (labelScale() * BASIC_KEY_BOOST)).toInt(), FontWeight.Medium, KeyStyles.digitInk(KeyStyles.basic, GColors.Ink)) }
            EqualsKey { onAction(CalcAction.Equals) }
            OperatorKey(CalcReducer.PLUS, onAction)
        }
        }
    }
    }
}

/** Size factor of the Basic number keys (1.0 = the standard key size). */
private const val BASIC_KEY_BOOST = 1.02f

/** The twelve small editing keys of the Basic keypad: 3 rows of 4 rounded keys, each a button of its own. */
@Composable
internal fun FnBasicPage(faces: FaceSize, onAction: (CalcAction) -> Unit, onMemory: () -> Unit, tools: KeyTools) {
    val view = androidx.compose.ui.platform.LocalView.current
    val rows = listOf(
        listOf(FnId.SWITCH, FnId.UNDO, FnId.REDO, FnId.TAG),
        listOf(FnId.SIGN, FnId.OPEN, FnId.CLOSE, FnId.PERCENT),
        listOf(FnId.AC, FnId.MEM, FnId.CE, FnId.BACK),
    )
    // v0.1.225: the first row is one capsule with an amber first key; the other keys are pills of their own,
    // the signs in amber and AC on a red ground
    val pill = RoundedCornerShape(50)
    val fill = KeyStyles.pillFill(KeyStyles.basic)
    val dark = UiSettings.shownDark
    val amberInk = GColors.AmberText
    val acFill = if (dark) Color(0xFF3A1D1B) else Color(0xFFFBE0DC)
    val acInk = if (dark) Color(0xFFFF7A6E) else Color(0xFFD43D3D)
    val keyHeight = 54.dp
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        rows.forEachIndexed { r, ids ->
            if (r == 0) {
                Row(Modifier.fillMaxWidth().height(keyHeight).clip(pill).background(fill).padding(4.dp)) {
                    ids.forEachIndexed { i, id ->
                        val act = fnAction(id, onAction, onMemory, tools)
                        val interaction = remember { MutableInteractionSource() }
                        val pressed by interaction.collectIsPressedAsState()
                        val ground = if (i == 0) (if (pressed) GColors.Amber.copy(alpha = 0.8f) else GColors.Amber) else if (pressed) GColors.SurfaceHigh else Color.Transparent
                        Box(
                            Modifier.weight(1f).fillMaxHeight().clip(pill).background(ground)
                                .clickable(interactionSource = interaction, indication = null) { keyTap(view); act() },
                            contentAlignment = Alignment.Center,
                        ) {
                            // The mode key: four small squares in the dark ink of the amber key
                            if (id == FnId.SWITCH) SvgIcon(listOf("M4 4h6v6h-6z", "M14 4h6v6h-6z", "M4 14h6v6h-6z", "M14 14h6v6h-6z"), faces.icon * 0.85f, GColors.Ink, 2f)
                            else FnFace(id, faces, tools.tagOn, inkColor = GColors.TextPrimary.copy(alpha = 0.85f))
                        }
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ids.forEach { id ->
                        val act = fnAction(id, onAction, onMemory, tools)
                        val interaction = remember { MutableInteractionSource() }
                        val pressed by interaction.collectIsPressedAsState()
                        val ink = when (id) {
                            FnId.AC -> acInk
                            FnId.SIGN, FnId.OPEN, FnId.CLOSE, FnId.PERCENT -> amberInk
                            else -> GColors.TextPrimary
                        }
                        Box(
                            Modifier.weight(1f).height(keyHeight).clip(pill).background(if (pressed) GColors.SurfaceHigh else if (id == FnId.AC) acFill else fill)
                                .clickable(interactionSource = interaction, indication = null) { keyTap(view); act() },
                            contentAlignment = Alignment.Center,
                        ) { FnFace(id, faces, tools.tagOn, inkColor = ink) }
                    }
                }
            }
        }
    }
}

/** A row of four big keys. */
@Composable
private fun KeyRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(KeyGap), content = content)
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.DigitKey(d: Char, onAction: (CalcAction) -> Unit) {
    SingleKey(GColors.KeyDigit, { onAction(CalcAction.Digit(d)) }) { KeyLabel(d.toString(), (30 * (labelScale() * BASIC_KEY_BOOST)).toInt(), FontWeight.Medium, KeyStyles.digitInk(KeyStyles.basic, GColors.Ink)) }
}

/** "=": dark key with an amber ring and an amber glyph. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.EqualsKey(onClick: () -> Unit) {
    val look = KeyStyles.basic
    // The ring look keeps the dark key with the amber ring; the other looks fill the key as their style says
    CircleKey(container = KeyStyles.eqBase(look), ring = if (KeyStyles.eqRing(look)) GColors.Amber else null, rounded = true, onClick = onClick) { OpGlyph('=', KeyStyles.eqInk(look), (22 * (labelScale() * BASIC_KEY_BOOST)).dp) }
}

/**
 * Operator symbol drawn as vector strokes so it is exactly centred in the key
 * (font glyphs of + - x / = sit low because of font metrics).
 */
@Composable
internal fun OpGlyph(symbol: Char, color: androidx.compose.ui.graphics.Color, size: androidx.compose.ui.unit.Dp = 22.dp) {
    androidx.compose.foundation.Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension
        val c = s / 2f
        val sw = 3.2.dp.toPx()
        val cap = androidx.compose.ui.graphics.StrokeCap.Round
        val a = 0.12f * s
        val b = 0.88f * s
        when (symbol) {
            '+' -> {
                drawLine(color, Offset(a, c), Offset(b, c), sw, cap)
                drawLine(color, Offset(c, a), Offset(c, b), sw, cap)
            }
            CalcReducer.MINUS, '-' -> drawLine(color, Offset(a, c), Offset(b, c), sw, cap)
            CalcReducer.TIMES -> {
                val d = 0.2f * s
                drawLine(color, Offset(d, d), Offset(s - d, s - d), sw, cap)
                drawLine(color, Offset(s - d, d), Offset(d, s - d), sw, cap)
            }
            CalcReducer.DIVIDE -> {
                drawLine(color, Offset(a, c), Offset(b, c), sw, cap)
                drawCircle(color, radius = sw * 0.62f, center = Offset(c, c - 0.3f * s))
                drawCircle(color, radius = sw * 0.62f, center = Offset(c, c + 0.3f * s))
            }
            else -> { // "="
                drawLine(color, Offset(a, c - 0.17f * s), Offset(b, c - 0.17f * s), sw, cap)
                drawLine(color, Offset(a, c + 0.17f * s), Offset(b, c + 0.17f * s), sw, cap)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.OperatorKey(op: Char, onAction: (CalcAction) -> Unit) {
    SingleKey(GColors.Amber, { onAction(CalcAction.Operator(op)) }) { OpGlyph(op, KeyStyles.opInk(KeyStyles.basic), (22 * (labelScale() * BASIC_KEY_BOOST)).dp) }
}

@Composable
internal fun MemorySheet(state: CalcState, onAction: (CalcAction) -> Unit, onDismiss: () -> Unit) {
    val noRipple = remember { MutableInteractionSource() }
    Box(modifier = Modifier.fillMaxSize()) {
        // Scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(interactionSource = noRipple, indication = null, onClick = onDismiss),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {})
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(GColors.TextSecondary),
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(t("MEMORY", "মেমোরি"), style = TextStyle(color = GColors.TabText, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily, letterSpacing = 1.sp))
                    BasicText(
                        state.memory?.let { NumberFormat.format(it) } ?: "0",
                        maxLines = 1,
                        style = TextStyle(color = GColors.Amber, fontSize = 36.sp, fontWeight = FontWeight.Bold, fontFamily = MonoFamily),
                    )
                }
                BasicText(
                    "${t("Current", "বর্তমান")}: ${if (state.expression.isEmpty()) "0" else state.result}",
                    maxLines = 1,
                    style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily),
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(KeyGap)) {
                MemoryButton("MC", t("Clear", "মুছুন"), GColors.KeyFunction) { onAction(CalcAction.MemoryClear) }
                MemoryButton("MR", t("Recall", "দেখান"), GColors.KeyDigit) { onAction(CalcAction.MemoryRecall); onDismiss() }
                MemoryButton("M+", t("Add", "যোগ"), GColors.KeyDigit) { onAction(CalcAction.MemoryAdd) }
                MemoryButton("M−", t("Subtract", "বিয়োগ"), GColors.KeyDigit) { onAction(CalcAction.MemorySubtract) }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.MemoryButton(
    label: String, caption: String, container: Color, onClick: () -> Unit,
) {
    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Key(modifier = Modifier.fillMaxWidth(), container = container, height = 56.dp, onClick = onClick) {
            KeyLabel(label, 18, FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        BasicText(caption, style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
    }
}
