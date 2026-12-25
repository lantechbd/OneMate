package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.BoxWithConstraints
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
    // v0.1.358.1: holding a key must not start text selection (the app is one selection area)
    androidx.compose.foundation.text.selection.DisableSelection {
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
        // v0.1.236: the Convert page keeps the Basic number keys (they write into the Convert line); only "abc" shows letters
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val act: (CalcAction) -> Unit = if (ConvUi.active) convAction(ctx, onAction) else onAction
        if (ConvUi.active && ConvUi.letters) ConvKeys(onAction, Modifier.flipZone()) else Column(Modifier.flipZone(), verticalArrangement = rowGap) {
        KeyRow {
            DigitKey('7', act); DigitKey('8', act); DigitKey('9', act)
            OperatorKey(CalcReducer.DIVIDE, act)
        }
        KeyRow {
            DigitKey('4', act); DigitKey('5', act); DigitKey('6', act)
            OperatorKey(CalcReducer.TIMES, act)
        }
        KeyRow {
            DigitKey('1', act); DigitKey('2', act); DigitKey('3', act)
            OperatorKey(CalcReducer.MINUS, act)
        }
        KeyRow {
            DigitKey('0', act)
            SingleKey(GColors.KeyDigit, { act(CalcAction.Dot) }) { KeyLabel(".", (30 * (labelScale() * BASIC_KEY_BOOST)).toInt(), FontWeight.Medium, KeyStyles.digitInk(KeyStyles.basic, GColors.Ink)) }
            EqualsKey { act(CalcAction.Equals) }
            OperatorKey(CalcReducer.PLUS, act)
        }
        }
    }
    }
    }
}

/** Size factor of the Basic number keys (1.0 = the standard key size). */
private const val BASIC_KEY_BOOST = 1.02f

/** The twelve small editing keys of the Basic keypad: 3 rows of 4 rounded keys, each a button of its own. */
@Composable
internal fun FnBasicPage(
    faces: FaceSize, onAction: (CalcAction) -> Unit, onMemory: () -> Unit, tools: KeyTools, state: CalcState? = null,
    // v0.1.391 (sample E116): the one-hand keyboard draws these keys smaller ([scale]) and, for the left hand, rows 2 and 3 mirrored
    scale: Float = 1f, mirror: Boolean = false,
) {
    val view = androidx.compose.ui.platform.LocalView.current
    val rows = if (mirror) listOf(
        listOf(FnId.TAG, FnId.UNDO, FnId.REDO, FnId.SWITCH),
        listOf(FnId.OPEN, FnId.CLOSE, FnId.PERCENT, FnId.SIGN),
        listOf(FnId.BACK, FnId.CE, FnId.MEM, FnId.AC),
    ) else listOf(
        listOf(FnId.SWITCH, FnId.UNDO, FnId.REDO, FnId.TAG),
        listOf(FnId.SIGN, FnId.OPEN, FnId.CLOSE, FnId.PERCENT),
        listOf(FnId.AC, FnId.MEM, FnId.CE, FnId.BACK),
    )
    // v0.1.235: twelve low keys of one kind, each a soft rounded square on the same ground (no capsule, no amber or red
    // grounds): the mode key has only its sign in amber, the signs are amber, AC is red. Being lower, they leave their
    // room to the answer box.
    // v0.1.297: the corners are half as round as at first (13 dp to 6.5 dp, the same as the Convert keys), chosen by the owner
    val shape = RoundedCornerShape(if (WhiteLook.on) 6.dp else 6.5.dp)
    val fill = KeyStyles.pillFill(KeyStyles.basic)
    val amberInk = GColors.AmberText
    val acInk = if (UiSettings.shownDark) Color(0xFFFF7A6E) else Color(0xFFD43D3D)
    val small = FaceSize((16 * scale).toInt(), (25 * scale).toInt(), (21 * scale).toInt(), 22.dp * scale)
    Column(verticalArrangement = Arrangement.spacedBy(7.dp * scale)) {
        // v0.1.386 (samples E99, E101-B, E103): the light look has its own first row: four squares, undo, redo,
        // cursor left, cursor right and four squares again (the mode list), like the Convert page; no mouse key here
        if (WhiteLook.on) BasicLightTopRow(onAction, state, shape, small, scale)
        (if (WhiteLook.on) rows.drop(1) else rows).forEach { ids ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp * scale)) {
                ids.forEach { id ->
                    val act = fnAction(id, onAction, onMemory, tools)
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    // v0.1.295 (sample D, chosen by the owner): soft solid keys with white signs, the same in dark and
                    // light: tools steel blue, signs dark gold, AC red, memory and CE teal, backspace violet
                    // v0.1.362 (simple light look, sample M1): white keys with a soft shadow; AC and backspace red, the signs
                    // (plus-minus, brackets, percent) amber-brown, the other signs dark grey
                    val wl = WhiteLook.on
                    val ink = if (wl) when (id) {
                        FnId.AC, FnId.BACK -> WhiteLook.Red
                        FnId.SIGN, FnId.OPEN, FnId.CLOSE, FnId.PERCENT -> WhiteLook.SignInk
                        else -> WhiteLook.SoftInk
                    } else Color.White
                    val tone = if (wl) WhiteLook.Num else when (id) {
                        FnId.AC -> Color(0xFFD93F3F)
                        FnId.SIGN, FnId.OPEN, FnId.CLOSE, FnId.PERCENT -> Color(0xFFB57A12)
                        FnId.MEM, FnId.CE -> Color(0xFF2F7F78)
                        FnId.BACK -> Color(0xFF5B4B9A)
                        else -> Color(0xFF3D5A80)
                    }
                    Box(
                        Modifier.weight(1f).height(38.dp * scale).then(if (wl) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (pressed) (if (wl) WhiteLook.Op else tone.copy(alpha = 0.7f)) else tone)
                            .clickable(interactionSource = interaction, indication = null) { keyTap(view); act() },
                        contentAlignment = Alignment.Center,
                    ) {
                        // The mode key: four small squares, in amber
                        if (id == FnId.SWITCH) SvgIcon(listOf("M4 4h6v6h-6z", "M14 4h6v6h-6z", "M4 14h6v6h-6z", "M14 14h6v6h-6z"), small.icon * 0.85f, ink, 2f)
                        else FnFace(id, small, tools.tagOn, inkColor = ink)
                    }
                }
            }
        }
    }
}

/** Cursor arrows of the Basic light row (the same signs as the expanded Scientific keyboard). */
private val BasicArrowLeft = listOf("M20 12H4", "M10 6l-6 6 6 6")
private val BasicArrowRight = listOf("M4 12h16", "M14 6l6 6-6 6")

/**
 * First row of the Basic small keys in the light look. The two four-squares keys are as wide as the four-squares key
 * of the Convert page (one seventh of the row after its four 7 dp gaps); the four keys between share the rest.
 * Left: the page chooser; right: the mode list. The arrows move the cursor one sign; held, they keep moving.
 */
@Composable
private fun BasicLightTopRow(onAction: (CalcAction) -> Unit, state: CalcState?, shape: androidx.compose.ui.graphics.Shape, small: FaceSize, scale: Float = 1f) {
    val now by rememberUpdatedState(state)
    val move: (Boolean) -> Unit = { right ->
        now?.let { st -> onAction(CalcAction.SetCursor(com.lantechbd.onemate.engine.TextKeys.move(st.expression, st.cursor, right, false))) }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 8.dp * scale
        val side = (maxWidth - 7.dp * scale * 4) / 7
        val mid = (maxWidth - gap * 5 - side * 2) / 4
        val h = 38.dp * scale
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            BasicLightKey(side, shape, h, onClick = { PageChooser.show() }) { SvgIcon(GridIcon, 25.dp * scale, WhiteLook.SoftInk, 1.5f) }
            BasicLightKey(mid, shape, h, onClick = { onAction(CalcAction.Undo) }) { FnFace(FnId.UNDO, small, inkColor = WhiteLook.SoftInk) }
            BasicLightKey(mid, shape, h, onClick = { onAction(CalcAction.Redo) }) { FnFace(FnId.REDO, small, inkColor = WhiteLook.SoftInk) }
            BasicLightKey(mid, shape, h, repeat = true, onClick = { move(false) }) { SvgIcon(BasicArrowLeft, 20.dp * scale, WhiteLook.SoftInk, 1.4f) }
            BasicLightKey(mid, shape, h, repeat = true, onClick = { move(true) }) { SvgIcon(BasicArrowRight, 20.dp * scale, WhiteLook.SoftInk, 1.4f) }
            // v0.1.422 (sample P1): the More key at the right end in Mate blue
            BasicLightKey(side, shape, h, onClick = { ConvUi.openModes?.invoke() }) { SvgIcon(GridIcon, 25.dp * scale, WhiteLook.BlueDeep, 1.5f) }
        }
    }
}

/** One white key of [BasicLightTopRow]; with [repeat] a held key runs [onClick] again and again. */
@Composable
private fun BasicLightKey(width: Dp, shape: androidx.compose.ui.graphics.Shape, height: Dp = 38.dp, repeat: Boolean = false, onClick: () -> Unit, content: @Composable () -> Unit) {
    val view = androidx.compose.ui.platform.LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val click by rememberUpdatedState(onClick)
    LaunchedEffect(pressed) {
        if (repeat && pressed) {
            kotlinx.coroutines.delay(420)
            while (true) { click(); kotlinx.coroutines.delay(70) }
        }
    }
    Box(
        Modifier.width(width).height(height).whiteSoft(shape).clip(shape).background(if (pressed) WhiteLook.Op else WhiteLook.Num)
            .clickable(interactionSource = interaction, indication = null) { keyTap(view); click() },
        contentAlignment = Alignment.Center,
    ) { content() }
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
