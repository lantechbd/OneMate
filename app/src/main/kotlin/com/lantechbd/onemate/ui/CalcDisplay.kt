package com.lantechbd.onemate.ui

import android.widget.Toast
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.imePadding
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.StartOffset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.text.TextLayoutResult
import com.lantechbd.onemate.engine.DisplayFmt
import com.lantechbd.onemate.engine.DisplayTuning
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.numberKeyTitle
import com.lantechbd.onemate.calc.numberSpans
import com.lantechbd.onemate.calc.NumSpan
import com.lantechbd.onemate.calc.NumberHints
import androidx.compose.foundation.text.selection.DisableSelection
import com.lantechbd.onemate.calc.CalcState
import androidx.compose.foundation.combinedClickable
import com.lantechbd.onemate.calc.HistoryLine
import com.lantechbd.onemate.calc.CheckState
import com.lantechbd.onemate.engine.NumberFormat
import java.math.BigDecimal

// The display of the calculator screen: history lines, the expression being typed, the big result, paste and the check panel.

@Composable
internal fun DisplayArea(
    state: CalcState,
    onAction: (CalcAction) -> Unit,
    labels: Map<String, String>,
    onLabelNumber: (String) -> Unit,
    lineLabels: Map<Long, Map<String, String>>,
    lineNames: Map<Long, String>,
    onLineNumber: (Long, String) -> Unit,
    onAskRemove: (Long) -> Unit,
    onLineMenu: (HistoryLine) -> Unit,
    modifier: Modifier,
    cardGap: androidx.compose.ui.unit.Dp = 0.dp,
    cardGapBottom: androidx.compose.ui.unit.Dp = cardGap,
) {
    // The gap under the big number (to the keypad) is measured, and the same gap is left above it, so the number sits in the middle
    var boxBottom by remember { mutableStateOf(0f) }
    var numberBottom by remember { mutableStateOf(0f) }
    val gapPx = if (boxBottom > 0f && numberBottom > 0f) (boxBottom - numberBottom).coerceAtLeast(0f) else 0f
    val gapBelowDp = with(androidx.compose.ui.platform.LocalDensity.current) { gapPx.toDp() }
    // The box around the answer comes from the row and answer style chosen for the theme that is on (none in the earlier look)
    // Keyboard 1 gives the answer its own display window
    val k1Window = K1.active
    val answerCard0 = if (k1Window) AnswerCard.LCD else BarStyles.currentCard.card
    // v0.1.362: the simple light look has no box around the answer (the number stands on the page)
    val answerCard = if (WhiteLook.on && answerCard0 == AnswerCard.GREY) AnswerCard.NONE else answerCard0
    // Scientific: the grey box has 12 dp corners (the same fillet as the key panel); the other looks keep their own shape
    val cardLook = if (k1Window) K1.design.lcdModifier() else if (answerCard == AnswerCard.NONE) Modifier
    else if (answerCard == AnswerCard.GREY && UiSettings.sci) Modifier.clip(RoundedCornerShape(12.dp)).background(if (BarPal.live().dark) Color(0xFF000000) else Color(0xFFE9EAEE))
    // Basic, dark theme: the black box has 14 dp corners and no edge line (v0.1.227: the thin light edge of v0.1.225 is removed)
    else if (answerCard == AnswerCard.GREY && BarPal.live().dark) Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFF000000))
    else BarStyles.cardModifier(answerCard, BarPal.live())
    // Grey box in the Basic calculator: only the lines sit in the box, the big number stays under it
    // After "=" the answer moves into the box (the whole area becomes one card, as in the other looks)
    val splitBox = false
    // While an expression is being typed the box shrinks to its lines; the live answer stands under it
    val shrinkBox = splitBox && state.showExpression
    Box(modifier = modifier.padding(top = if (answerCard == AnswerCard.NONE) 0.dp else cardGap, bottom = if (answerCard == AnswerCard.NONE) 0.dp else cardGapBottom).onGloballyPositioned { boxBottom = it.positionInRoot().y + it.size.height }.then(if (splitBox) Modifier else cardLook).padding(horizontal = if (answerCard == AnswerCard.NONE) 8.dp else if (splitBox) 0.dp else if (UiSettings.sci && SciUi.full) 0.dp else 14.dp, vertical = if (answerCard == AnswerCard.NONE) 4.dp else 0.dp).padding(bottom = if (answerCard == AnswerCard.NONE || splitBox) 0.dp else if (UiSettings.sci && SciUi.full) 0.5.dp else 8.dp)) {
        // With the answer box on, the history uses the whole white area and scrolls away under its top edge; the number sits low (8 dp above the bottom edge)
        Column(
            modifier = Modifier.fillMaxSize().padding(top = if (UiSettings.sci && SciUi.full) 0.dp else if (answerCard == AnswerCard.NONE) 4.dp else 0.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End,
        ) {
            state.check?.let { check ->
                CheckPanel(check = check, onClose = { onAction(CalcAction.CheckClose) })
                Spacer(Modifier.height(12.dp))
            }

            // Finished lines and the current expression stack upwards; scroll up to see older lines.
            val scroll = rememberScrollState()
            // Set when a history line is tapped: the list keeps its scroll position instead of jumping to the bottom.
            var keepScrollFor by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(state.lines.size, state.expression) {
                if (keepScrollFor != null && keepScrollFor == state.expression) {
                    keepScrollFor = null
                } else {
                    keepScrollFor = null
                    if (state.cursor >= state.expression.length) scroll.scrollTo(Int.MAX_VALUE)
                }
            }
            // Scientific mode: two finished lines show at all times; pulling the grip down shows three at once.
            // Typing folds it back. Basic mode keeps the earlier behaviour (as many lines as fit).
            var historyOpen by remember { mutableStateOf(false) }
            LaunchedEffect(state.expression) { historyOpen = false }
            // Every mode: at most three finished lines are in view; older ones scroll away upwards and come back when the list is
            // pulled down. Some history always peeks out (half a line) so there is something to take hold of.
            val sciHistory = false
            val revealScope = rememberCoroutineScope()
            var viewTop by remember { mutableStateOf(0f) }
            var viewBottom by remember { mutableStateOf(0f) }
            SideEffect {
                MouseUi.reveal = { top, bottom ->
                    val by = if (top < viewTop) top - viewTop else if (bottom > viewBottom) bottom - viewBottom else 0f
                    if (by != 0f) revealScope.launch { scroll.scrollTo((scroll.value + by.roundToInt()).coerceIn(0, scroll.maxValue)) }
                    Unit
                }
            }
            // Full-screen Scientific: the box is small, so the typed line is shown whole and old lines scroll away above it
            val tinyBox = UiSettings.sci && SciUi.full
            val exprDp = if (state.showExpression) HISTORY_LINE_DP else 0
            val historyMax: androidx.compose.ui.unit.Dp? = if (tinyBox) 90.dp else (HISTORY_LINE_DP * HISTORY_VISIBLE_LINES + exprDp).dp
            val historyMin: androidx.compose.ui.unit.Dp = if (tinyBox) (if (state.showExpression) 30.dp else 0.dp) else if (state.lines.isNotEmpty()) (exprDp + HISTORY_LINE_DP / 2).dp else 0.dp
            val historyBlock: @Composable ColumnScope.() -> Unit = {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .then(if (historyMax != null) Modifier.heightIn(min = historyMin, max = historyMax) else Modifier)
                    .onGloballyPositioned { viewTop = it.positionInRoot().y; viewBottom = viewTop + it.size.height }
                    .scrollbar(scroll),
            ) {
                // No arrow is drawn: drag down on the top edge of the history to show a third line, drag up to fold it
                if (sciHistory) HistoryGrip(open = historyOpen, onChange = { historyOpen = it }, modifier = Modifier.align(Alignment.TopCenter))
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(scroll).padding(end = 8.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    state.lines.forEach { line ->
                        HistoryLineRow(line, lineNames[line.id].orEmpty(), lineLabels[line.id].orEmpty(), onRemove = {
                            // A line whose main name (the save icon at the end) is not saved asks first, even when single
                            // numbers are already named, so a slip of the finger does not lose it from the screen
                            val saved = lineNames[line.id].orEmpty().isNotEmpty()
                            if (saved) onAction(CalcAction.RemoveLine(line.id)) else onAskRemove(line.id)
                        }, onNumber = { onLineNumber(line.id, it) }, onMenu = { onLineMenu(line) }) {
                            val raw = line.expression.filter { !it.isWhitespace() }
                            keepScrollFor = raw
                            onAction(CalcAction.LoadExpression(raw))
                        }
                    }
                    // Space between the last history divider and the current calculation (9dp = 3/4 of the earlier 12dp)
                    if (state.lines.isNotEmpty()) Spacer(Modifier.height(9.dp))
                    if (state.showExpression) ExpressionText(state, labels, onAction, onLabelNumber)
                }
            }
            }
            if (splitBox) {
                // Basic with the grey box: the box holds the finished lines and the expression; the big number (0) stands under it
                Box(Modifier.then(if (shrinkBox) Modifier.weight(1f, fill = false).heightIn(min = 84.dp) else Modifier.weight(1f)).fillMaxWidth().then(cardLook).padding(horizontal = 14.dp).padding(bottom = 8.dp)) {
                    Column(if (shrinkBox) Modifier.fillMaxWidth() else Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.End) { historyBlock() }
                }
            } else historyBlock()
            // Scientific mode with history lines: the space above the number equals the space below it (never less than before, at most 28 dp more)
            val above = if (UiSettings.sci && SciUi.full) 0.dp else if (splitBox) 16.dp else if (UiSettings.sci && state.lines.isNotEmpty()) (gapBelowDp - 9.dp).coerceIn(8.dp, 36.dp) else 8.dp
            Spacer(Modifier.height(above))
            // One row only: the result shrinks while it gets longer, and past the smallest size it scrolls left.
            // v0.1.367: light look: the number stands as high as the 0 of the Convert page (28 dp above the bottom edge)
            // v0.1.369: the gap under the number is halved: Basic 5 dp (was 24), Scientific 2.5 dp; on the expanded keyboard the number
            // stands 6 dp above the lower dashed line (the text line itself is moved 4.6 dp down)
            val whiteFull = WhiteLook.on && UiSettings.sci && SciUi.full
            val whiteGap = if (!(WhiteLook.on && LocalBigFontScale.current >= 0.7f) || whiteFull) 0.dp else if (UiSettings.sci) 2.5.dp else 5.dp
            Box(Modifier.padding(horizontal = if (splitBox) 14.dp else 0.dp).padding(bottom = whiteGap).offset(y = if (whiteFull && LocalBigFontScale.current >= 0.7f) 4.6.dp else 0.dp)) {
            BigResult(
                onBottom = { numberBottom = it },
                rawText = state.bigText,
                // A plain number has no expression line, so the big number itself is edited: tap to move the caret
                editable = !state.showExpression && state.expression.isNotEmpty(),
                labels = labels,
                onLabelNumber = onLabelNumber,
                cursor = state.cursor,
                onCursor = { onAction(CalcAction.SetCursor(it)) },
                onPasteText = { onAction(CalcAction.Paste(it)) },
                onReplace = { a, b, pasted ->
                    val from = a.coerceIn(0, state.expression.length)
                    val left = state.expression.removeRange(from, b.coerceIn(from, state.expression.length))
                    onAction(CalcAction.Seq(listOfNotNull(CalcAction.LoadExpression(left), CalcAction.SetCursor(from), pasted?.let { CalcAction.Paste(it) })))
                },
                // After "=" the big number belongs to the last finished line, so Rename names that line
                onRename = state.lines.lastOrNull()?.takeIf { state.seeded }?.let { last -> { onLineMenu(last) } },
                // Full value of the result (up to 30 digits), shown when the result is tapped
                fullValue = state.resultValue?.takeIf { state.showExpression && state.expression.isNotEmpty() }
                    ?.let { v -> runCatching { v.round(java.math.MathContext(30)).stripTrailingZeros().toPlainString() }.getOrNull() },
                // Only a result written the normal way may get more decimals when the line has room (Fix, Sci, SI and fractions stay as chosen)
                exact = state.resultValue?.takeIf { v ->
                    state.showExpression && state.expression.isNotEmpty() && !state.fractionBig && state.divRemText == null &&
                        (!state.sci || (state.fmt.mode == DisplayFmt.NORM && !state.fmt.si)) &&
                        state.result == NumberFormat.format(v, state.sci, false)
                },
            )
            }
            // Scientific mode: the same result as a fraction (or as a decimal while S-D shows the fraction big)
            val frac = state.fraction
            if (UiSettings.sci && frac != null && state.showExpression) {
                Text2("= " + (if (state.fractionBig) state.result else frac))
            }
            // Scientific mode: repeating decimal with an overline (when switched on with the Rec. key)
            val repeating = state.recurring
            if (UiSettings.sci && repeating != null) RecurringLine(repeating.first, repeating.second)
        }
        // v0.1.318: the "New card" chip is removed; every result gets its own history entry
    }
}

/** Height of one history line in the Scientific mode (used to show 2 lines, or 3 when opened). */
private const val HISTORY_LINE_DP = 56

/** Finished lines that show at once above the current calculation. */
private const val HISTORY_VISIBLE_LINES = 3

/**
 * Invisible drag strip on the top edge of the history in the Scientific mode: drag it down to show three lines
 * and up to fold back to two. Nothing is drawn.
 */
@Composable
private fun HistoryGrip(open: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    var drag by remember { mutableStateOf(0f) }
    Box(
        modifier.fillMaxWidth(0.5f).height(22.dp)
            .pointerInput(open) {
                detectVerticalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragEnd = { if (drag > 12f) onChange(true) else if (drag < -12f) onChange(false) },
                    onDragCancel = { drag = 0f },
                ) { change, amount -> change.consume(); drag += amount }
            },
    )
}

/** Small grey line under the big result (the fraction form in the Scientific mode). */
@Composable
private fun Text2(text: String) {
    BasicText(
        text, maxLines = 1,
        modifier = Modifier.padding(end = 8.dp, top = 2.dp),
        style = TextStyle(color = if (K1.active) K1.design.lcdDim else GColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
    )
}

/** Extra size factor of the big result number (v0.1.212: 74 % of the earlier size, Basic and Scientific). */
private const val BIG_SHRINK = 0.744f

/** Single-line result. Font size follows the length; beyond the minimum size older digits move out to the left. */
@Composable
private fun BigResult(onBottom: (Float) -> Unit = {}, rawText: String, editable: Boolean, labels: Map<String, String>, onLabelNumber: (String) -> Unit, cursor: Int, onCursor: (Int) -> Unit, onPasteText: (String) -> Unit, onReplace: (Int, Int, String?) -> Unit, fullValue: String? = null, onRename: (() -> Unit)? = null, exact: java.math.BigDecimal? = null) {
    val context = LocalContext.current
    val tagPick = LocalTagPick.current
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().onGloballyPositioned { PasteUi.anchorY = it.positionInWindow().y; onBottom(it.positionInRoot().y + it.size.height) }) {
        val fullWidth = maxWidth
        val avail = fullWidth - 8.dp
        val fontScale = LocalBigFontScale.current
        val sciOn = UiSettings.sci
        // The "Result text size" bar of the settings page (50 % = standard)
        val userScale = DisplayTuning.resultSizeFactor(UiSettings.resultSize)
        // Normal size: Basic 0.775, Scientific (the expression stands above, on its own line) 0.70 of the old size
        // v0.1.367: in the simple light look the big number of Basic, Scientific and the expanded Scientific keyboard is the same as the 0 of
        // the Convert page: 44 sp, line 50 sp, normal weight, the system font (not on the sideways screens, which show it at half size)
        val whiteBig = WhiteLook.on && fontScale >= 0.7f
        // v0.1.369: three quarters of that size on the expanded Scientific keyboard
        val whiteSp = if (UiSettings.sci && SciUi.full) 33f else 44f
        val normalSp = if (whiteBig) whiteSp * userScale else BIG_FONT_SP * 0.70f * BIG_SHRINK * fontScale * userScale
        // One step smaller: used when the text does not fit
        val smallSp = if (whiteBig) whiteSp * userScale * (0.60f / 0.70f) else BIG_FONT_SP * 0.60f * BIG_SHRINK * fontScale * userScale
        // A wide screen shows more decimals than the "Shown digits" minimum; the whole-number part is always complete
        // The phone's own font size makes every sign wider, so it counts when digits are added
        val phoneFont = androidx.compose.ui.platform.LocalDensity.current.fontScale
        val text = if (exact == null) rawText else DisplayTuning.fitDecimals(rawText, exact, (avail.value / (smallSp * 0.60f * phoneFont)).toInt())
        val widened = if (text == rawText) 1f else phoneFont
        val fit = avail.value / (text.length.coerceAtLeast(1) * 0.60f * widened)
        val size = when {
            fit >= normalSp -> normalSp
            fit >= smallSp -> smallSp
            else -> fit.coerceAtLeast(BIG_MIN_SP * fontScale * userScale)
        }
        val scroll = rememberScrollState()
        LaunchedEffect(text) { scroll.scrollTo(Int.MAX_VALUE) }
        val fade = if (WhiteLook.on) WhiteLook.Page else GColors.Background
        var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
        var tip by remember { mutableStateOf<String?>(null) }
        var picked by remember { mutableStateOf<IntOffset?>(null) }
        val blink = rememberInfiniteTransition(label = "bigCaret")
        val caretAlpha by blink.animateFloat(1f, 0f, infiniteRepeatable(tween(530), RepeatMode.Reverse), label = "bigCaretAlpha")
        // The on-screen mouse on the big number
        val mouse = rememberMouseText()
        SideEffect {
            mouse.shows(text)
            mouse.click = { off ->
                if (editable) {
                    if (labels.containsKey(text)) tip = labels[text]
                    onCursor(off.coerceIn(0, text.length))
                } else if (fullValue != null) Toast.makeText(context, fullValue, Toast.LENGTH_LONG).show()
            }
            // Only a number being typed can be cut; text can be pasted into a finished result too
            mouse.cut = ({ a: Int, b: Int -> onReplace(a, b, null) }).takeIf { editable }
            mouse.paste = { a, b, pasted -> if (editable) onReplace(a, b, pasted) else onPasteText(pasted) }
            mouse.tag = ({ _: NumSpan -> onLabelNumber(rawText) }).takeIf { text.any { it.isDigit() } }
            mouse.rename = onRename
            mouse.onIcon = { false }
            // The arrow keys move the caret of a number being typed
            mouse.keys = if (editable) TextCursor(text, cursor.coerceIn(0, text.length), { onCursor(it) }, { it }) else null
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    if (scroll.value > 0) {
                        drawRect(
                            brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                listOf(fade, Color.Transparent), startX = 0f, endX = 56.dp.toPx(),
                            ),
                            size = Size(56.dp.toPx(), this.size.height),
                        )
                    }
                }
                .wheelArea(sideways = true).horizontalScroll(scroll),
        ) {
            DisableSelection {
BasicText(
                text = text,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    color = if (K1.active) K1.design.lcdInk else if (WhiteLook.on) WhiteLook.LcdInk else GColors.TextPrimary,
                    fontSize = size.sp,
                    fontFamily = if (whiteBig) androidx.compose.ui.text.font.FontFamily.Default else MonoFamily,
                    fontWeight = if (whiteBig) FontWeight.Normal else FontWeight.Medium,
                    textAlign = TextAlign.End,
                    letterSpacing = if (whiteBig) 0.sp else (-1).sp,
                    fontFeatureSettings = if (whiteBig) null else TABULAR,
                    lineHeight = if (whiteBig) (size * 50f / 44f).sp else androidx.compose.ui.unit.TextUnit.Unspecified,
                ),
                onTextLayout = { layout = it; mouse.layout = it },
                modifier = Modifier.widthIn(min = fullWidth).padding(end = if (UiSettings.sci && SciUi.full) 6.dp else 8.dp).mouseText(mouse)
                    .then(
                        if (editable) Modifier
                            .pointerInput(text, labels, tagPick) {
                                // Press and hold picks the whole number: a bar offers Copy / Save
                                detectTapGestures(
                                    onLongPress = { pos -> picked = IntOffset(pos.x.toInt().coerceAtLeast(0), (pos.y - 130f).toInt()) },
                                    onTap = { pos ->
                                        if (tagPick && text.any { it.isDigit() }) onLabelNumber(text)
                                        else {
                                            if (labels.containsKey(text)) tip = labels[text]
                                            layout?.let { onCursor(it.getOffsetForPosition(pos).coerceIn(0, text.length)) }
                                            PasteUi.open(context, true) { text -> onPasteText(text) }
                                        }
                                    },
                                )
                            }
                            .drawWithContent {
                                drawContent()
                                layout?.let { l ->
                                    val r = l.getCursorRect(cursor.coerceIn(0, text.length))
                                    drawRoundRect(
                                        color = BlinkInk.copy(alpha = caretAlpha),
                                        topLeft = Offset(r.left - 1.dp.toPx(), r.top),
                                        size = Size(2.5.dp.toPx(), r.height),
                                        cornerRadius = CornerRadius(1.5.dp.toPx()),
                                    )
                                }
                            }
                        else Modifier.pointerInput(fullValue, tagPick) {
                            // A finished result: tap shows its full value. Nothing typed yet: tap offers Paste when the clipboard holds text
                            // v0.1.364: a plain tap no longer offers Paste; hold the 0 for one second to get it
                            detectTapGestures(
                                onTap = { pos ->
                                    if (tagPick) Toast.makeText(context, t("Tap a number in the line above", "উপরের লাইনের কোনো সংখ্যায় চাপ দিন"), Toast.LENGTH_SHORT).show()
                                    else if (fullValue != null) Toast.makeText(context, fullValue, Toast.LENGTH_LONG).show()
                                },
                            )
                        }.then(
                            if (!tagPick && fullValue == null) Modifier.holdOneSecond { PasteUi.open(context, true) { text -> onPasteText(text) } } else Modifier,
                        ),
                    ),
            )
}
            tip?.let { TipPopup(it, IntOffset(0, -110)) { tip = null } }
            picked?.let { at -> PickBar(text, text, at, onSave = if (text.any { it.isDigit() }) { { onLabelNumber(rawText) } } else null) { picked = null } }
            // Small disk at the top-left: name (save) this number. Press and hold stays free for selecting and copying.
            if (editable && text.any { it.isDigit() }) {
                val saved = labels.containsKey(text)
                Box(
                    // Full-screen Scientific: the disk sits just above the second digit from the right (the collapse arrow owns the left corner)
                    (if (UiSettings.sci && SciUi.full) Modifier.align(Alignment.TopEnd).offset(x = (-15).dp, y = (-14).dp) else Modifier.align(Alignment.TopStart))
                        .size(24.dp).clip(RoundedCornerShape(8.dp)).clickable { onLabelNumber(text) },
                    contentAlignment = Alignment.Center,
                ) {
                    SvgIcon(listOf("M5 3h11l4 4v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z", "M7 3v5h8V3", "M7 21v-7h10v7"), 14.dp, if (saved) GColors.Amber else GColors.TextSecondary.copy(alpha = 0.7f), if (saved) 2.6f else 1.8f)
                }
            }
        }
    }
}

private const val BIG_FONT_SP = 64

/** True while the calculator waits for a tap on a number that should get a note (tag key). */
internal val LocalTagPick = androidx.compose.runtime.compositionLocalOf { false }

/** Scale of the big result font: the sideways screens show the number at half size so the lines above it have room. */
internal val LocalBigFontScale = androidx.compose.runtime.compositionLocalOf { 1f }
private const val BIG_MIN_SP = 32

/** Phone with two turning arrows (24 x 24 grid): the auto-rotate switch of the top row. */
internal val RotateIconPaths: List<String> = listOf(
    "M10 8h4a1 1 0 0 1 1 1v6a1 1 0 0 1-1 1h-4a1 1 0 0 1-1-1V9a1 1 0 0 1 1-1z",
    "M4 12a8 8 0 0 1 13-6.2M17.5 2.5v4h-4",
    "M20 12a8 8 0 0 1-13 6.2M6.5 21.5v-4h4",
)

/** All chips in the top row share this height. */
internal val ChipHeight = 40.dp

/** After the user has used a hinted button, its blink rests this long (90 minutes). */
internal const val HINT_REST_MS = 90L * 60 * 1000

/**
 * More chip. Pressing and holding it shows a red cross for 4 seconds, drawn over the chip; tapping the cross
 * switches the bubbles off (Account switches them on again).
 */
@Composable
internal fun MoreSlot(modifier: Modifier, onClick: () -> Unit) {
    var showCross by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    LaunchedEffect(showCross) { if (showCross) { kotlinx.coroutines.delay(4000); showCross = false } }
    Box(modifier, contentAlignment = Alignment.Center) {
        MoreChip(Modifier.fillMaxSize(), onClick = onClick, onLongClick = { if (UiSettings.bubbles) showCross = true })
        if (showCross && UiSettings.bubbles) {
            Box(
                Modifier.size(28.dp).clip(androidx.compose.foundation.shape.CircleShape).background(GColors.Give)
                    .clickable { UiSettings.setBubbles(ctx, false); showCross = false },
                contentAlignment = Alignment.Center,
            ) {
                SvgIcon(listOf("M7 7l10 10M17 7L7 17"), 16.dp, Color.White, 2.6f)
            }
        }
    }
}

/** One chip of the top row: dark rounded box with centred content. */
@Composable
internal fun TopChip(
    modifier: Modifier, onClick: (() -> Unit)?,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(12.dp), bg: Color = GColors.Surface, edge: Color? = null, height: Dp = ChipHeight,
    content: @Composable () -> Unit,
) {
    Box(
        // v0.1.362: a see-through chip (the simple light look) has no shadow
        modifier = modifier.height(height).then(if (bg == Color.Transparent) Modifier else Modifier.softShadow(shape)).clip(shape).background(bg)
            .then(if (edge != null) Modifier else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Editing pill rows of the upright Basic keypad (52 dp since 0.1.110). */
internal val FunctionKeyHeight = 52.dp

/** Thin scrollbar on the right edge, shown only when the content is taller than the box. */
private fun Modifier.scrollbar(scroll: androidx.compose.foundation.ScrollState): Modifier = drawWithContent {
    drawContent()
    val max = scroll.maxValue
    if (max > 0) {
        val h = size.height
        val thumb = (h * h / (h + max)).coerceAtLeast(24.dp.toPx())
        val top = (h - thumb) * (scroll.value.toFloat() / max)
        drawRoundRect(
            color = GColors.KeyFunction,
            topLeft = Offset(size.width - 3.dp.toPx(), top),
            size = Size(3.dp.toPx(), thumb),
            cornerRadius = CornerRadius(2.dp.toPx()),
        )
    }
}

/**
 * A finished calculation: expression on the left, "= result" in amber on the right, save icon at the end.
 * Tap a number to name it ("889 = book"); a named number is underlined and shows its name as a tooltip when tapped
 * (press and hold it to change the name). Tap anywhere else on the line to load it again.
 */
@Composable
private fun HistoryLineRow(line: HistoryLine, name: String, labels: Map<String, String>, onRemove: () -> Unit, onNumber: (String) -> Unit, onMenu: () -> Unit, onClick: () -> Unit) {
    val tagPick = LocalTagPick.current
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var tip by remember { mutableStateOf<Pair<String, IntOffset>?>(null) }
    // A number picked with a long press (shown highlighted, with the Copy / Save bar); null range = the whole expression
    var picked by remember { mutableStateOf<Pair<NumSpan?, IntOffset>?>(null) }
    // A line is always one row. When the calculation is longer, an arrow opens the full details below it.
    var expanded by remember(line.id) { mutableStateOf(false) }
    var canExpand by remember(line.id) { mutableStateOf(false) }
    // On the calculator page a result shows at most 3 decimals; the open details show every digit
    val shownResult = if (expanded) line.result else shortDecimals(line.result)
    val resultCut = shortDecimals(line.result) != line.result || line.result.length > 14
    val numbers = remember(line.expression) { numberSpans(line.expression) }
    fun numberAt(off: Int) = numbers.firstOrNull { off >= it.range.first && off <= it.range.last + 1 }
    // Just finished with "=": first the last number blinks (a tap writes its note); when it is saved, or left alone,
    // the result blinks (a tap opens the save box of the line)
    val hint = LocalNumberHint.current?.takeIf { it.lineId == line.id }
    val pulse = rememberHintPulse(hint)
    val hintKey = if (pulse != null) hint?.takeIf { !it.result }?.key?.takeIf { !labels.containsKey(it) } else null
    val saveBlink = pulse != null && NumberHints.asksToSave(hint, line.id, name)
    val resultModifier = if (saveBlink) Modifier.savePulse(pulse ?: 0f).clickable(onClick = onMenu) else Modifier
    val styled = remember(line.expression, labels, picked, hintKey, pulse) {
        androidx.compose.ui.text.buildAnnotatedString {
            append(line.expression)
            numbers.firstOrNull { it.key == hintKey }?.let {
                addStyle(androidx.compose.ui.text.SpanStyle(background = BlinkInk.copy(alpha = (if (WhiteLook.on) 0.05f + 0.16f * (pulse ?: 0f) else 0.08f + 0.34f * (pulse ?: 0f)))), it.range.first, it.range.last + 1)
            }
            numbers.filter { labels.containsKey(it.key) }.forEach {
                addStyle(androidx.compose.ui.text.SpanStyle(color = GColors.Amber, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline), it.range.first, it.range.last + 1)
            }
            val pk = picked
            if (pk != null) {
                val r = pk.first?.range
                addStyle(androidx.compose.ui.text.SpanStyle(background = GColors.Amber.copy(alpha = 0.35f)), r?.first ?: 0, (r?.last ?: (line.expression.length - 1)) + 1)
            }
        }
    }
    // The on-screen mouse: click = load the line (after the double-click time), right click = copy, rename, tag
    val mouseLine = rememberMouseText()
    val mouseResult = rememberMouseText()
    val dens = LocalDensity.current
    SideEffect {
        mouseLine.shows(line.expression)
        mouseLine.slowClick = true
        mouseLine.click = { off ->
            val hit = numberAt(off)
            if (hit != null && labels.containsKey(hit.key)) {
                tip = labels.getValue(hit.key) to IntOffset(0, with(dens) { -40.dp.roundToPx() })
            } else if (hit != null && hit.key == hintKey) {
                onNumber(hit.key)
            } else {
                onClick()
            }
            Unit
        }
        mouseLine.rename = onMenu
        mouseLine.tag = { span -> onNumber(span.key) }
        mouseLine.onIcon = { p ->
            val l = layout
            l != null && numbers.any { m ->
                if (m.range.last >= l.layoutInput.text.length) false else {
                    val a = l.getBoundingBox(m.range.first)
                    val b = l.getBoundingBox(m.range.last)
                    val half = with(dens) { 10.dp.toPx() }
                    val cx = (a.left + b.right) / 2f
                    p.x >= cx - half && p.x <= cx + half && p.y >= a.top && p.y <= a.top + with(dens) { 19.dp.toPx() }
                }
            }
        }
        mouseResult.click = { if (saveBlink) onMenu() else onClick() }
        mouseResult.slowClick = true
        mouseResult.rename = onMenu
        mouseLine.lineId = line.id
        mouseLine.enter = onClick
        mouseResult.lineId = line.id
    }
    Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
              Column {
                // Saved name of this calculation
                if (name.isNotEmpty()) BasicText(name, maxLines = 1, style = TextStyle(color = GColors.Amber, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                Box(Modifier.fillMaxWidth()) {
                DisableSelection {
BasicText(
                    text = styled,
                    maxLines = if (expanded) Int.MAX_VALUE else 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    onTextLayout = { layout = it; mouseLine.layout = it; if (!expanded) canExpand = it.hasVisualOverflow },
                    modifier = Modifier.fillMaxWidth().mouseText(mouseLine).pointerInput(line.expression, labels, tagPick, hintKey) {
                        // Press and hold picks that one number (or the whole line): a bar offers Copy / Save
                        detectTapGestures(
                            onLongPress = { pos ->
                                val hit = layout?.let { numberAt(it.getOffsetForPosition(pos)) }
                                picked = hit to IntOffset(pos.x.toInt(), (pos.y - 130f).toInt())
                            },
                            onTap = { pos ->
                                // A tap close to the blinking number counts as a tap on it
                                val near = numbers.firstOrNull { it.key == hintKey }?.takeIf { m -> layout?.let { nearNumber(it, m, pos, 12.dp.toPx()) } == true }
                                val hit = near ?: layout?.let { numberAt(it.getOffsetForPosition(pos)) }
                                when {
                                    hit == null -> onClick()
                                    labels.containsKey(hit.key) && !tagPick -> tip = labels.getValue(hit.key) to IntOffset(pos.x.toInt(), (pos.y - 100f).toInt())
                                    else -> onNumber(hit.key)
                                }
                            },
                        )
                    },
                    // Extra height above every line (extra space goes on top) leaves room for the tiny save icons
                    style = TextStyle(
                        color = if (K1.active) K1.design.lcdDim else GColors.TextSecondary, fontSize = 19.sp, fontFamily = MonoFamily, fontFeatureSettings = TABULAR,
                        lineHeight = 40.sp,
                        lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                            alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Bottom,
                            trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.None,
                        ),
                    ),
                )
}
                // A tiny disk above every number: grey = not saved, amber = saved. Tap it to name (or rename) that number.
                layout?.let { l ->
                    // Collapsed: only the numbers that are really visible get an icon
                    val visibleEnd = if (expanded) Int.MAX_VALUE else l.getLineEnd(0, visibleEnd = true)
                    numbers.filter { it.range.last < visibleEnd && it.range.last < l.layoutInput.text.length }.forEach { m ->
                        val first = l.getBoundingBox(m.range.first)
                        val last = l.getBoundingBox(m.range.last)
                        val saved = labels.containsKey(m.key)
                        if (m.key == hintKey) HashBubble(
                            pulse ?: 0f,
                            Modifier.offset { IntOffset(((first.left + last.right) / 2f).roundToInt() - 11.dp.roundToPx(), first.top.roundToInt()) },
                        ) { onNumber(m.key) }
                        else Box(
                            Modifier
                                .offset { IntOffset(((first.left + last.right) / 2f).roundToInt() - 10.dp.roundToPx(), first.top.roundToInt() + 1.dp.roundToPx()) }
                                .size(20.dp).clip(RoundedCornerShape(6.dp)).clickable { onNumber(m.key) },
                            contentAlignment = Alignment.Center,
                        ) {
                            SvgIcon(
                                listOf("M5 3h11l4 4v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z", "M7 3v5h8V3", "M7 21v-7h10v7"),
                                13.dp, if (saved) GColors.Amber else GColors.TextSecondary.copy(alpha = 0.7f), if (saved) 2.6f else 1.8f,
                            )
                        }
                    }
                }
                }
              }
                tip?.let { (text, at) -> TipPopup(text, at) { tip = null } }
                picked?.let { (span, at) ->
                    PickBar(span?.text ?: line.expression, line.expression, at, onSave = span?.let { sp -> { onNumber(sp.key) } }) { picked = null }
                }
            }
            // Arrow: open / close the full calculation (only when it does not fit in one row)
            if (canExpand || resultCut) {
                Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).clickable { expanded = !expanded }, contentAlignment = Alignment.Center) {
                    SvgIcon(listOf(if (expanded) "M6 15l6-6 6 6" else "M6 9l6 6 6-6"), 18.dp, GColors.Amber, 2.4f)
                }
            }
            // Closed: a short one-line result. Open: the full result goes on its own line below, so a very long result
            // never squeezes the calculation or pushes the save and cross icons out of the screen.
            if (!expanded) BasicText(
                text = "= $shownResult",
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                onTextLayout = { mouseResult.layout = it; mouseResult.shows("= $shownResult") },
                modifier = Modifier.widthIn(max = 150.dp).mouseText(mouseResult).then(resultModifier),
                style = TextStyle(color = GColors.Amber, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, fontFamily = MonoFamily, fontFeatureSettings = TABULAR),
            )
            // Save icon (disk): name this calculation and save it, or add it to the khata (press and hold on the line does the same)
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onMenu), contentAlignment = Alignment.Center) {
                SvgIcon(
                    listOf("M5 3h11l4 4v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z", "M7 3v5h8V3", "M7 21v-7h10v7"),
                    20.dp, if (name.isNotEmpty()) GColors.Amber else GColors.TextSecondary, 1.7f,
                )
            }
            // Cross: remove this line from the calculator screen (it stays in History)
            Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onRemove), contentAlignment = Alignment.Center) {
                SvgIcon(listOf("M6 6l12 12M18 6L6 18"), 14.dp, GColors.TextSecondary, 2.2f)
            }
        }
        if (expanded) BasicText(
            text = "= ${line.result}",
            onTextLayout = { mouseResult.layout = it; mouseResult.shows("= ${line.result}") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).mouseText(mouseResult).then(resultModifier),
            style = TextStyle(color = GColors.Amber, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, fontFamily = MonoFamily, fontFeatureSettings = TABULAR),
        )
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(GColors.SurfaceHigh))
    }
}

/** The pulsing amber box around a fresh result: it asks to be saved. Drawn outside the text, so nothing moves. */
internal fun Modifier.savePulse(pulse: Float): Modifier = drawBehind {
    val dx = 5.dp.toPx()
    val dy = 3.dp.toPx()
    val topLeft = Offset(-dx, -dy)
    val box = Size(size.width + 2 * dx, size.height + 2 * dy)
    val corner = CornerRadius(7.dp.toPx())
    drawRoundRect(color = BlinkInk.copy(alpha = 0.06f + 0.24f * pulse), topLeft = topLeft, size = box, cornerRadius = corner)
    drawRoundRect(color = BlinkInk.copy(alpha = 0.25f + 0.75f * pulse), topLeft = topLeft, size = box, cornerRadius = corner, style = Stroke(width = 1.5.dp.toPx()))
}

/** True when [pos] is on the number [m] of a laid-out text, or within [slack] pixels of it. */
private fun nearNumber(l: TextLayoutResult, m: NumSpan, pos: Offset, slack: Float): Boolean {
    if (m.range.last >= l.layoutInput.text.length) return false
    val a = l.getBoundingBox(m.range.first)
    val b = l.getBoundingBox(m.range.last)
    return pos.x >= a.left - slack && pos.x <= b.right + slack && pos.y >= minOf(a.top, b.top) - slack && pos.y <= maxOf(a.bottom, b.bottom) + slack
}

/** Raw expression -> display text (spaces around binary operators) with a caret position map. */
private class DisplayMap(val text: String, private val rawToDisplay: IntArray) {
    fun displayOffset(raw: Int) = rawToDisplay[raw.coerceIn(0, rawToDisplay.lastIndex)]

    /** Closest raw caret position for a text offset in the display text. */
    fun rawOffset(display: Int): Int {
        var best = 0
        var bestDist = Int.MAX_VALUE
        for (i in rawToDisplay.indices) {
            val d = kotlin.math.abs(rawToDisplay[i] - display)
            if (d <= bestDist) { best = i; bestDist = d }
        }
        return best
    }

    companion object {
        fun of(e: String): DisplayMap {
            val sb = StringBuilder()
            val map = IntArray(e.length + 1)
            for (i in e.indices) {
                map[i] = sb.length
                val c = e[i]
                val binary = c in "+\u2212\u00D7\u00F7" && i > 0 && (e[i - 1].isDigit() || e[i - 1] in ").%")
                if (binary) sb.append(' ').append(c).append(' ') else sb.append(c)
            }
            map[e.length] = sb.length
            return DisplayMap(sb.toString(), map)
        }
    }
}

/** Current expression: constant size, wraps onto more lines, tap anywhere to place the caret. */
@Composable
private fun ExpressionText(state: CalcState, labels: Map<String, String>, onAction: (CalcAction) -> Unit, onLabelNumber: (String) -> Unit) {
    val tagPick = LocalTagPick.current
    val pins = LocalTagPinState.current
    val dens = LocalDensity.current
    var exprOrigin by remember { mutableStateOf(Offset.Zero) }
    val map = remember(state.expression) { DisplayMap.of(state.expression) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var tip by remember { mutableStateOf<Pair<String, IntOffset>?>(null) }
    val context = LocalContext.current
    val blink = rememberInfiniteTransition(label = "caret")
    val alpha by blink.animateFloat(
        initialValue = 1f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(530), RepeatMode.Reverse), label = "caretAlpha",
    )
    val numbers = remember(map.text) { numberSpans(map.text) }
    /** The number under a display offset, or null. */
    fun numberAt(off: Int) = numbers.firstOrNull { off >= it.range.first && off <= it.range.last + 1 }
    // A number picked with a long press (highlighted; a bar offers Copy / Save)
    var picked by remember { mutableStateOf<Pair<NumSpan?, IntOffset>?>(null) }
    // After an operator or function the number before it blinks for a moment: a tap on it writes a note
    val hint = LocalNumberHint.current?.takeIf { h -> h.lineId == null && !labels.containsKey(h.key) && numbers.any { it.key == h.key } }
    val pulse = rememberHintPulse(hint)
    val hintKey = if (pulse != null) hint?.key else null
    // Numbers that carry a label are underlined in amber
    val hoverKey = pins?.hover
    val styled = remember(map.text, labels, picked, hoverKey, hintKey, pulse) {
        androidx.compose.ui.text.buildAnnotatedString {
            append(map.text)
            numbers.firstOrNull { it.key == hintKey }?.let {
                addStyle(androidx.compose.ui.text.SpanStyle(background = BlinkInk.copy(alpha = (if (WhiteLook.on) 0.05f + 0.16f * (pulse ?: 0f) else 0.08f + 0.34f * (pulse ?: 0f)))), it.range.first, it.range.last + 1)
            }
            // The number under the tag pin is highlighted
            if (hoverKey != null) numbers.firstOrNull { it.key == hoverKey }?.let {
                addStyle(androidx.compose.ui.text.SpanStyle(background = GColors.Amber.copy(alpha = 0.35f)), it.range.first, it.range.last + 1)
            }
            numbers.filter { labels.containsKey(it.key) }.forEach {
                addStyle(androidx.compose.ui.text.SpanStyle(color = GColors.Amber, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline), it.range.first, it.range.last + 1)
            }
            val pk = picked
            if (pk != null && map.text.isNotEmpty()) {
                val r = pk.first?.range
                addStyle(androidx.compose.ui.text.SpanStyle(background = GColors.Amber.copy(alpha = 0.35f)), r?.first ?: 0, ((r?.last ?: (map.text.length - 1)) + 1).coerceAtMost(map.text.length))
            }
        }
    }
    // While the tag pin is out, tell it where every number is (window coordinates)
    val textTopPad = with(dens) { 6.dp.toPx() }
    SideEffect {
        if (pins != null) {
            val l = layout
            pins.rects = if (!tagPick || l == null) emptyList() else numbers.filter { it.range.last < l.layoutInput.text.length }.map { m ->
                val a = l.getBoundingBox(m.range.first)
                val b = l.getBoundingBox(m.range.last)
                m.key to Rect(exprOrigin.x + a.left, exprOrigin.y + textTopPad + minOf(a.top, b.top), exprOrigin.x + b.right, exprOrigin.y + textTopPad + maxOf(a.bottom, b.bottom))
            }
        }
    }
    // The on-screen mouse: place the cursor, select, cut, copy, paste and tag
    val mouse = rememberMouseText()
    SideEffect {
        mouse.shows(map.text)
        mouse.click = { off ->
            val hit = numberAt(off)
            if (hit != null && labels.containsKey(hit.key)) tip = labels.getValue(hit.key) to IntOffset(0, with(dens) { -40.dp.roundToPx() })
            if (hit != null && hit.key == hintKey) onLabelNumber(hit.key) else onAction(CalcAction.SetCursor(map.rawOffset(off)))
        }
        /** Replaces a part of the expression (given in display offsets) and, when asked, types the pasted text there. */
        fun replace(start: Int, end: Int, insert: String?) {
            val a = map.rawOffset(start)
            val b = map.rawOffset(end).coerceAtLeast(a)
            val left = state.expression.removeRange(a, b)
            onAction(CalcAction.Seq(listOfNotNull(CalcAction.LoadExpression(left), CalcAction.SetCursor(a), insert?.let { CalcAction.Paste(it) })))
        }
        mouse.cut = { a, b -> replace(a, b, null) }
        mouse.paste = { a, b, text -> replace(a, b, text) }
        mouse.tag = { span -> onLabelNumber(span.key) }
        mouse.keys = TextCursor(state.expression, state.cursor.coerceIn(0, state.expression.length), { onAction(CalcAction.SetCursor(it)) }, { map.displayOffset(it) })
        mouse.onIcon = { p ->
            val l = layout
            l != null && numbers.any { m ->
                if (m.range.last >= l.layoutInput.text.length) false else {
                    val a = l.getBoundingBox(m.range.first)
                    val b = l.getBoundingBox(m.range.last)
                    val half = with(dens) { 9.dp.toPx() }
                    val cx = (a.left + b.right) / 2f
                    p.x >= cx - half && p.x <= cx + half && p.y >= a.top && p.y <= a.top + with(dens) { 19.dp.toPx() }
                }
            }
        }
    }
    Box(Modifier.fillMaxWidth().onGloballyPositioned { exprOrigin = it.positionInRoot() }) {
        DisableSelection {
BasicText(
            text = styled,
            onTextLayout = { layout = it; mouse.layout = it },
            style = TextStyle(
                color = GColors.TabText, fontSize = 22.sp, fontFamily = MonoFamily,
                textAlign = TextAlign.End, fontFeatureSettings = TABULAR, lineHeight = 38.sp,
                lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                    alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Bottom,
                    trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.None,
                ),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .mouseText(mouse)
                .pointerInput(map, labels, tagPick, hintKey) {
                    // Press and hold picks that number (or the whole line): a bar offers Copy / Save. Naming also has the disk icon.
                    detectTapGestures(
                        onLongPress = { pos ->
                            layout?.let { l ->
                                val hit = numberAt(l.getOffsetForPosition(pos))
                                picked = hit to IntOffset(pos.x.toInt(), (pos.y - 130f).toInt())
                            }
                        },
                        onTap = { pos ->
                            layout?.let { l ->
                                // A tap close to the blinking number writes its note
                                val blinking = numbers.firstOrNull { it.key == hintKey }
                                if (blinking != null && nearNumber(l, blinking, pos, 12.dp.toPx())) { onLabelNumber(blinking.key); return@let }
                                val off = l.getOffsetForPosition(pos)
                                val hit = numberAt(off)
                                // Tag mode: the tapped number gets the note
                                if (tagPick && hit != null) { onLabelNumber(hit.key); return@let }
                                // A labelled number shows its label as a tooltip; the caret still moves there
                                if (hit != null && labels.containsKey(hit.key)) tip = labels.getValue(hit.key) to IntOffset(pos.x.toInt(), (pos.y - 90f).toInt())
                                onAction(CalcAction.SetCursor(map.rawOffset(off)))
                                // Tap shows Paste when something is copied
                                PasteUi.open(context, false) { text -> onAction(CalcAction.Paste(text)) }
                            }
                        },
                    )
                }
                .drawWithContent {
                    drawContent()
                    layout?.let { l ->
                        val off = map.displayOffset(state.cursor).coerceIn(0, map.text.length)
                        val r = l.getCursorRect(off)
                        drawRoundRect(
                            color = BlinkInk.copy(alpha = alpha),
                            topLeft = Offset(r.left - 1.dp.toPx(), r.top),
                            size = Size(2.5.dp.toPx(), r.height),
                            cornerRadius = CornerRadius(1.5.dp.toPx()),
                        )
                    }
                },
        )
}
        // A tiny disk above every number: tap it to name (save) that number
        layout?.let { l ->
            // The layout lags one frame behind the text while typing: skip numbers beyond it (it would crash)
            numbers.filter { it.range.last < l.layoutInput.text.length }.forEach { m ->
                val first = l.getBoundingBox(m.range.first)
                val last = l.getBoundingBox(m.range.last)
                val saved = labels.containsKey(m.key)
                if (m.key == hintKey) {
                    HashBubble(
                        pulse ?: 0f,
                        Modifier.offset { IntOffset(((first.left + last.right) / 2f).roundToInt() - 11.dp.roundToPx(), first.top.roundToInt() + 4.dp.roundToPx()) },
                    ) { onLabelNumber(m.key) }
                } else if (saved) {
                    // A number with a note carries its note in small grey letters (no box) a little above it; tap it to read or change the note.
                    // The note sits inside the line's own top room, so the line does not get taller (history lines keep their height).
                    val noteW = with(dens) { ((last.right - first.left) + 16.dp.toPx()).coerceAtLeast(44.dp.toPx()).toDp() }
                    Box(
                        Modifier
                            .offset { IntOffset(((first.left + last.right) / 2f).roundToInt() - noteW.roundToPx() / 2, first.top.roundToInt() + 6.dp.roundToPx() + 1.dp.roundToPx() - 6.dp.roundToPx()) }
                            .width(noteW).height(16.dp).clip(RoundedCornerShape(8.dp)).clickable { onLabelNumber(m.key) },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            labels.getValue(m.key), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 2.dp),
                            style = TextStyle(color = GColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
                        )
                    }
                } else
                Box(
                    Modifier
                        .offset { IntOffset(((first.left + last.right) / 2f).roundToInt() - 9.dp.roundToPx(), first.top.roundToInt() + 6.dp.roundToPx() + 1.dp.roundToPx()) }
                        .size(18.dp).clip(RoundedCornerShape(6.dp)).clickable { onLabelNumber(m.key) },
                    contentAlignment = Alignment.Center,
                ) {
                    SvgIcon(listOf("M5 3h11l4 4v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z", "M7 3v5h8V3", "M7 21v-7h10v7"), 11.dp, if (saved) GColors.Amber else GColors.TextSecondary.copy(alpha = 0.7f), if (saved) 2.6f else 1.8f)
                }
            }
        }
        tip?.let { (text, at) -> TipPopup(text, at) { tip = null } }
        picked?.let { (span, at) ->
            PickBar(span?.text ?: map.text, map.text, at, onSave = span?.let { sp -> { onLabelNumber(sp.key) } }) { picked = null }
        }
    }
}

/** True when the clipboard holds text (only the type is checked, so no clipboard access message appears). */
private fun clipHasText(context: android.content.Context): Boolean {
    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    return cm.hasPrimaryClip() && cm.primaryClipDescription?.hasMimeType("text/*") == true
}

/** The text on the clipboard, or an empty string. */
private fun clipText(context: android.content.Context): String {
    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    return cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
}

/** Empties the phone's clipboard when it still holds exactly [text] (the paste list stores a trimmed, shortened copy). */
private fun clearClipIfSame(context: android.content.Context, text: String) {
    try {
        if (!clipHasText(context) || clipText(context).trim().take(200) != text) return
        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        if (android.os.Build.VERSION.SDK_INT >= 28) cm.clearPrimaryClip()
        else cm.setPrimaryClip(android.content.ClipData.newPlainText("", ""))
    } catch (ex: Exception) { /* the clipboard may not be reachable */ }
}

/** Adds the text on the clipboard (if any) to the paste history and returns the history, newest first. */
private fun openPaste(context: android.content.Context): List<String> {
    if (clipHasText(context)) com.lantechbd.onemate.data.PasteHistory.add(context, clipText(context))
    return com.lantechbd.onemate.data.PasteHistory.list(context)
}

/**
 * Shared state of the paste list. It lives outside the display parts, so it works every time, however the display redraws.
 * Two steps: a tap shows a small "Paste" chip above the cursor (stage 1); a tap on the chip opens the list (stage 2).
 */
internal object PasteUi {
    var items by mutableStateOf(emptyList<String>())
    /** 0 = hidden, 1 = small "Paste" chip, 2 = the list. */
    var stage by mutableIntStateOf(0)
    val visible: Boolean get() = stage != 0
    /** Top of the big result line and of the screen root, in window pixels. */
    var anchorY by mutableFloatStateOf(0f)
    var rootY by mutableFloatStateOf(0f)
    /** Where the last finger touched, in pixels inside the screen root (not updated while the chip or list is open). */
    var touchX = 0f
    var touchY = 0f
    /** True when the cursor is in the big result line (then the list sits above that line). */
    private var bigLine = true
    private var target: ((String) -> Unit)? = null

    /** Shows the chip for [onPick]; does nothing when there is nothing to paste. */
    fun open(context: android.content.Context, big: Boolean, onPick: (String) -> Unit) {
        val list = openPaste(context)
        if (list.isEmpty()) return
        items = list; target = onPick; bigLine = big; stage = 1
    }

    /** Bottom edge (root pixels) for the chip and the list: just above the cursor line. */
    fun bottomY(lineOffsetPx: Float): Float = if (bigLine) anchorY - rootY else (touchY - lineOffsetPx).coerceAtLeast(0f)

    fun pick(context: android.content.Context, text: String) {
        com.lantechbd.onemate.data.PasteHistory.add(context, text)
        stage = 0
        target?.invoke(text)
        target = null
    }

    /** Removes one text from the list; the list closes when it becomes empty. */
    fun remove(context: android.content.Context, text: String) {
        com.lantechbd.onemate.data.PasteHistory.remove(context, text)
        // The cross also takes the text out of the phone's clipboard when that is what it still holds
        clearClipIfSame(context, text)
        items = com.lantechbd.onemate.data.PasteHistory.list(context)
        if (items.isEmpty()) close()
    }

    fun close() { stage = 0; target = null }
}

/** Small amber "Paste" chip just above the cursor. Tap it to open the full list; tap anywhere else to close. */
@Composable
private fun PasteChipStage() {
    val noRipple = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    BackHandler(onBack = { PasteUi.close() })
    Box(Modifier.fillMaxSize().clickable(interactionSource = noRipple, indication = null) { PasteUi.close() }) {
        Box(
            Modifier
                .layout { measurable, c ->
                    val p = measurable.measure(c.copy(minWidth = 0, minHeight = 0))
                    val margin = 8.dp.roundToPx()
                    val x = (PasteUi.touchX - p.width / 2f).toInt().coerceIn(margin, (c.maxWidth - p.width - margin).coerceAtLeast(margin))
                    val y = (PasteUi.bottomY(30.dp.toPx()).toInt() - 4.dp.roundToPx() - p.height).coerceAtLeast(0)
                    layout(c.maxWidth, c.maxHeight) { p.place(x, y) }
                }
                .clip(RoundedCornerShape(14.dp)).background(AccentFill)
                .clickable { PasteUi.stage = 2 }.padding(horizontal = 20.dp, vertical = 11.dp),
        ) {
            BasicText(t("Paste", "পেস্ট"), style = TextStyle(color = GColors.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
        }
    }
}

/**
 * Paste list: two columns of separate chips that sit right above the cursor line (never below it, never under the
 * status bar), at most three rows tall. Oldest copy is first (top), newest is last (bottom, next to the line). Drag to see the rest; the ends fade
 * out softly. Each chip has a cross to remove it. Tap outside to close.
 */
@Composable
internal fun PasteOverlay() {
    if (!PasteUi.visible) return
    val context = LocalContext.current
    if (PasteUi.stage == 1) { PasteChipStage(); return }
    val noRipple = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    BackHandler(onBack = { PasteUi.close() })
    val scroll = rememberScrollState(Int.MAX_VALUE)
    val statusBars = WindowInsets.statusBars
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f))
            .clickable(interactionSource = noRipple, indication = null) { PasteUi.close() },
    ) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.LocalOverscrollFactory provides null) {
            Column(
                Modifier.padding(horizontal = 16.dp)
                    .layout { measurable, c ->
                        val bottom = PasteUi.bottomY(30.dp.toPx()).toInt() - 4.dp.roundToPx()
                        val minTop = (statusBars.getTop(this) - PasteUi.rootY.toInt()).coerceAtLeast(0) + 8.dp.roundToPx()
                        val maxH = (bottom - minTop).coerceAtLeast(120.dp.roundToPx()).coerceAtMost(212.dp.roundToPx()).coerceAtMost(c.maxHeight)
                        val placeable = measurable.measure(c.copy(minHeight = 0, maxHeight = maxH))
                        layout(c.maxWidth, c.maxHeight) { placeable.place(0, (bottom - placeable.height).coerceAtLeast(minTop)) }
                    }
                    // Soft fade at the top and bottom edge of the visible part
                    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        val f = (26.dp.toPx() / size.height).coerceIn(0f, 0.45f)
                        drawRect(
                            Brush.verticalGradient(0f to Color.Transparent, f to Color.Black, (1f - f) to Color.Black, 1f to Color.Transparent),
                            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                        )
                    }
                    .verticalScroll(scroll)
                    .padding(top = 26.dp, bottom = 22.dp)
                    .clickable(interactionSource = noRipple, indication = null) { },
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Oldest first, two per row; the newest ends up at the bottom
                PasteUi.items.reversed().chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { text ->
                            Row(
                                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(AccentFill),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.weight(1f).clickable { PasteUi.pick(context, text) }.padding(start = 14.dp, top = 13.dp, bottom = 13.dp, end = 4.dp)) {
                                    BasicText(
                                        text.replace('\n', ' '), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        style = TextStyle(color = AccentInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                                    )
                                }
                                Box(Modifier.clickable { PasteUi.remove(context, text) }.padding(horizontal = 11.dp, vertical = 13.dp)) {
                                    SvgIcon(listOf("M6 6l12 12", "M18 6L6 18"), 14.dp, AccentInk, 2.6f)
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** A number (or a whole line) chosen by pressing and holding it: a small bar with Copy, Copy all and Save. */
@Composable
private fun PickBar(number: String, whole: String, at: IntOffset, onSave: (() -> Unit)?, onDone: () -> Unit) {
    val context = LocalContext.current
    fun copy(text: String) {
        ExportKit.copyText(context, text)
        ExportKit.saidCopied(context)
        onDone()
    }
    androidx.compose.ui.window.Popup(alignment = Alignment.TopStart, offset = at, onDismissRequest = onDone) {
        MousePopupTarget(onDone)
        Row(
            Modifier.clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).border(1.dp, GColors.Amber, RoundedCornerShape(14.dp)).padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val btn = TextStyle(color = GColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)
            BasicText(t("Copy", "কপি"), modifier = Modifier.clip(RoundedCornerShape(11.dp)).clickable { copy(number) }.padding(horizontal = 12.dp, vertical = 8.dp), style = btn)
            if (whole != number) BasicText(t("Copy all", "সব কপি"), modifier = Modifier.clip(RoundedCornerShape(11.dp)).clickable { copy(whole) }.padding(horizontal = 12.dp, vertical = 8.dp), style = btn)
            if (onSave != null) BasicText(t("Save", "সেভ"), modifier = Modifier.clip(RoundedCornerShape(11.dp)).clickable { onSave(); onDone() }.padding(horizontal = 12.dp, vertical = 8.dp), style = btn.copy(color = GColors.Amber))
        }
    }
}

/** Small tooltip bubble with a number's label. Tap anywhere to close it. */
@Composable
private fun TipPopup(text: String, at: IntOffset, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Popup(alignment = Alignment.TopStart, offset = at, onDismissRequest = onDismiss) {
        MousePopupTarget(onDismiss)
        Box(Modifier.clip(RoundedCornerShape(10.dp)).background(AccentFill).padding(horizontal = 12.dp, vertical = 8.dp)) {
            BasicText(text, style = TextStyle(color = AccentInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
        }
    }
}

/** Asks for the label of one number of the running calculation. */
@Composable
internal fun LabelDialog(token: String, expression: String, existing: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val noRipple = remember { MutableInteractionSource() }
    // The whole old text is selected when the box opens, so typing replaces it
    var field by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(existing, androidx.compose.ui.text.TextRange(0, existing.length))) }
    val text = field.text
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier.fillMaxSize().imePadding().background(Color.Black.copy(alpha = 0.62f))
            .clickable(interactionSource = noRipple, indication = null, onClick = onDismiss).mouseRoom(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier.padding(24.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(t("What is this number?", "এই সংখ্যাটি কিসের?"), style = TextStyle(color = GColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            BasicText(numberKeyTitle(token, expression), style = TextStyle(color = GColors.Amber, fontSize = 26.sp, fontWeight = FontWeight.Bold, fontFamily = MonoFamily))
            androidx.compose.foundation.text.BasicTextField(
                value = field, onValueChange = { v -> field = if (v.text.length > 60) v.copy(text = v.text.take(60)) else v }, singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onSave(field.text) }),
                textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp, fontFamily = InterFamily),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(GColors.Amber),
                modifier = Modifier.focusRequester(focus).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).padding(horizontal = 16.dp),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                        if (text.isEmpty()) BasicText(t("e.g. 100 Taka notes", "যেমন ১০০ টাকার নোট"), style = TextStyle(color = GColors.TextSecondary, fontSize = 15.sp, fontFamily = InterFamily))
                        inner()
                    }
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { BasicText(t("Cancel", "বাতিল"), style = TextStyle(color = GColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily)) }
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(AccentFill).clickable { onSave(text) },
                    contentAlignment = Alignment.Center,
                ) { BasicText(if (text.isBlank() && existing.isNotEmpty()) t("Remove", "মুছুন") else t("Save", "সেভ"), style = TextStyle(color = AccentInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)) }
            }
        }
    }
}

/**
 * More button of the top row: 36 dp wide and as high as the icon strip (corner 12 dp), in the strip colour with a thin amber edge and two amber down arrows (no text).
 * Attention animation (while the blink setting is on): the arrows nudge down three times and a soft ring spreads out, at most
 * 10 times an hour, whether More is opened or not. Until More was opened twice a small "More" label also pops up under the button.
 * Only the switch in the settings turns it off.
 */
@Composable
private fun MoreChip(modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit) {
    val bubbles = rememberInfiniteTransition(label = "bubbles")
    val p1 by bubbles.animateFloat(0f, 1f, infiniteRepeatable(tween(2800, easing = LinearEasing)), label = "b1")
    val p2 by bubbles.animateFloat(0f, 1f, infiniteRepeatable(tween(3400, easing = LinearEasing), initialStartOffset = StartOffset(900)), label = "b2")
    val p3 by bubbles.animateFloat(0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing), initialStartOffset = StartOffset(1800)), label = "b3")
    // The tooltip word "More" is shown only until the sheet has been opened twice
    val calm = UiSettings.moreOpens >= 2
    val pulse = remember { androidx.compose.animation.core.Animatable(0f) }
    val blinkContext = LocalContext.current
    LaunchedEffect(UiSettings.blink) {
        if (!UiSettings.blink) return@LaunchedEffect
        while (true) {
            // One blink every two minutes, at its own point of the cycle (the mouse key and the grid key blink at other points)
            kotlinx.coroutines.delay(com.lantechbd.onemate.engine.BlinkSchedule.cycleWaitMs(System.currentTimeMillis(), com.lantechbd.onemate.engine.BlinkSchedule.MORE_AT_MS))
            UiSettings.noteMoreBlink(blinkContext)
        }
    }
    LaunchedEffect(UiSettings.blink, UiSettings.moreBlinkAt) {
        pulse.snapTo(0f)
        if (!UiSettings.blink || System.currentTimeMillis() - UiSettings.moreBlinkAt > 500L) return@LaunchedEffect
        pulse.animateTo(1f, tween(1600, easing = LinearEasing))
        pulse.snapTo(0f)
    }
    val p = pulse.value
    val ringColor = BLINK_COLORS[UiSettings.blinkColor.coerceIn(0, BLINK_COLORS.size - 1)]
    // Three small nudges of the arrows in the first part of the pulse
    val nudge = if (p in 0f..0.6f) kotlin.math.sin(p / 0.6f * 3f * 3.14159f).let { if (it < 0f) 0f else it } * 3f else 0f
    val tipAlpha = if (calm) 0f else when {
        p < 0.25f -> 0f
        p < 0.4f -> (p - 0.25f) / 0.15f
        p < 0.85f -> 1f
        else -> ((1f - p) / 0.15f).coerceIn(0f, 1f)
    }
    Box(
        modifier = Modifier
            .then(modifier).fillMaxSize()
            .drawWithContent {
                val d = density
                // Soft ring that spreads out around the button
                if (p > 0f && p < 0.9f) {
                    val q = p / 0.9f
                    drawCircle(ringColor.copy(alpha = (1f - q) * 0.75f), size.minDimension / 2f + 12.dp.toPx() * q, center, style = Stroke(width = 2.dp.toPx()))
                }
                drawContent()
                if (!UiSettings.bubbles) return@drawWithContent
                fun bubble(pp: Float, color: Color, xFrac: Float, dx: Float, rise: Float, r0: Float, wobble: Float) {
                    val e = 1f - (1f - pp) * (1f - pp)
                    val a = (pp * 6f).coerceAtMost(1f) * (1f - pp) * 0.95f
                    val x = size.width * xFrac + (dx * pp + wobble * kotlin.math.sin(pp * 6.28f)) * d
                    val y = size.height * 0.5f - rise * e * d
                    val r = r0 * (0.6f + 0.4f * pp) * d
                    drawCircle(color.copy(alpha = a), r, Offset(x, y))
                    drawCircle(Color.White.copy(alpha = a * 0.9f), r, Offset(x, y), style = Stroke(width = 1.2f * d))
                }
                bubble(p1, Color(0xFFFFB020), 0.60f, 0f, 36f, 6.0f, 2.0f)
                bubble((p1 + 0.5f) % 1f, Color(0xFF2E8B74), 0.45f, 0f, 33f, 4.0f, 2.5f)
                bubble(p2, Color(0xFF4FC3F7), 0.75f, 34f, 32f, 5.0f, 1.5f)
                bubble((p2 + 0.5f) % 1f, Color(0xFFFF6B2C), 0.85f, 24f, 29f, 3.6f, 1.5f)
                bubble(p3, Color(0xFF7BE0A4), 0.25f, -34f, 34f, 5.6f, 1.5f)
                bubble((p3 + 0.5f) % 1f, Color(0xFFFFD54F), 0.15f, -22f, 28f, 3.8f, 1.5f)
            },
        contentAlignment = Alignment.Center,
    ) {
        // Look: the amber four-squares icon on its own (no box); the touch area is the same as before
        Box(
            Modifier.fillMaxSize().combinedClickable(onClick = onClick, onLongClick = onLongClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.offset(y = nudge.dp)) { if (WhiteLook.on) SvgIcon(HeaderIcons.Grid, 24.dp, WhiteLook.Accent, 1.4f) /* v0.1.422 (sample H1): thinner line, 1.8 -> 1.4 */ else SvgIcon(GridIcon, 24.dp, GColors.Amber, 1.7f) }
        }
        if (tipAlpha > 0f) Box(
            Modifier.align(Alignment.BottomCenter).offset(y = 30.dp).wrapContentWidth(unbounded = true).graphicsLayer { alpha = tipAlpha }
                .clip(RoundedCornerShape(10.dp)).background(Color(0xFF2E1E3E))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            BasicText(tApp("More", "মোর"), maxLines = 1, style = TextStyle(color = Color(0xFFEBD7FA), fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
        }
    }
}

/**
 * CHECK panel: all steps in order, newest at the bottom. Scroll up for older steps (scrollbar shown).
 * Drag the handle down, or tap x, to close.
 */
@Composable
private fun CheckPanel(check: CheckState, onClose: () -> Unit) {
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val scroll = rememberScrollState()
    LaunchedEffect(check.entries.size) { scroll.scrollTo(Int.MAX_VALUE) }
    val lastIndex = check.entries.lastIndex
    Column(
        modifier = Modifier
            .offset { IntOffset(0, dragOffset.roundToInt()) }
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(GColors.KeyDigit)
            .padding(start = 16.dp, end = 12.dp, bottom = 10.dp),
    ) {
        // Drag handle and close button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .mouseGrab()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { if (dragOffset > 60f) onClose() else dragOffset = 0f },
                        onDragCancel = { dragOffset = 0f },
                    ) { _, delta -> dragOffset = (dragOffset + delta).coerceAtLeast(0f) }
                },
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(GColors.KeyFunction),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(GColors.KeyOperator)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                SvgIcon(Icons.Close, 12.dp, GColors.Ink, 2.6f)
            }
        }
        Box(
            modifier = Modifier
                .heightIn(max = 300.dp)
                .scrollbar(scroll),
        ) {
            Column(modifier = Modifier.verticalScroll(scroll).padding(end = 10.dp)) {
                check.entries.forEachIndexed { i, row ->
                    val newest = i == lastIndex
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BasicText(
                            text = row.label,
                            style = TextStyle(
                                color = GColors.Ink, fontSize = if (newest) 20.sp else 17.sp,
                                fontWeight = if (newest) FontWeight.SemiBold else FontWeight.Medium,
                                fontFamily = MonoFamily, fontFeatureSettings = TABULAR,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        BasicText(
                            text = "= ${row.total}",
                            maxLines = 1,
                            style = TextStyle(
                                color = if (newest) GColors.Ink else GColors.TooltipMuted, fontSize = 17.sp,
                                fontWeight = if (newest) FontWeight.SemiBold else FontWeight.Normal,
                                fontFamily = MonoFamily, fontFeatureSettings = TABULAR,
                            ),
                        )
                    }
                }
            }
        }
    }
}

/**
 * v0.1.364: calls [onHold] when a finger stays on the same place for one second (no move, no lift). A shorter touch does
 * nothing here, so a plain tap on the empty 0 never opens the Paste chip by itself.
 */
internal fun Modifier.holdOneSecond(onHold: () -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var held = true
        withTimeoutOrNull(1000L) {
            waitForUpOrCancellation()
            held = false
        }
        if (held) {
            onHold()
            waitForUpOrCancellation()
        }
    }
}

/** v0.1.428 (sample BL1): the blinking number and the text cursor are Mate blue in the simple light look, amber otherwise. */
internal val BlinkInk: Color get() = if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber
