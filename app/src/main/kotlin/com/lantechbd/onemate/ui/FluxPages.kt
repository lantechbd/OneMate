package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.engine.UnitExpr

// ---------------------------------------------------------------------------------------------------------------------
// v0.1.404 (samples E161 and E161-S): the pages of the light look built new, after the Flux Studio design the owner gave:
// white page, white cards with the soft blue-grey shadow, #EDF2F9 wells, accent #3F74DE, IBM Plex Sans text and Barlow
// Semi Condensed headings and numbers, the ONEMATE word with the icon pill at the top and the floating bar at the bottom.
// ---------------------------------------------------------------------------------------------------------------------

internal object Flux {
    val Ink = Color(0xFF142033)
    val Grey = Color(0xFF52627A)
    val Well = Color(0xFFEDF2F9)
    val Soft = Color(0xFFE8F0FE)
    val SoftEdge = Color(0xFFC9D8F6)
    val Edge = Color(0xFFE1E9F4)
    val Card = Color(0xFFFFFFFF)
    val Acc: Color get() = WhiteLook.BlueDeep
    val Green = Color(0xFF0AA896)

    fun head(size: Int, color: Color = Ink, weight: FontWeight = FontWeight.SemiBold) =
        TextStyle(color = color, fontSize = size.sp, fontWeight = weight, fontFamily = BarlowFamily)
    fun text(size: Int, color: Color = Ink, weight: FontWeight = FontWeight.Normal) =
        TextStyle(color = color, fontSize = size.sp, fontWeight = weight, fontFamily = PlexFamily)

    val ICON_HISTORY = listOf("M3 12a9 9 0 1 0 3-6.7L3 8", "M3 3v5h5", "M12 7v5l3 2")
    val ICON_KHATA = listOf("M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3z", "M9 9h6", "M9 13h6")
    val ICON_CAMERA = listOf("M4 8h3l2-3h6l2 3h3v11H4z", "M12 13m-3 0a3 3 0 1 0 6 0a3 3 0 1 0-6 0")
    val ICON_USER = listOf("M12 4a4 4 0 1 0 0.01 0", "M4 21c1-4 4-6 8-6s7 2 8 6")
    val ICON_BACK = listOf("M9 5h11v14H9l-6-7z", "M13 10l4 4", "M17 10l-4 4")
    val ICON_SWAP = listOf("M7 4v16", "M3 8l4-4 4 4", "M17 20V4", "M13 16l4 4 4-4")
    val ICON_CHEV = listOf("M9 6l6 6-6 6")
    val ICON_MORE = listOf("M4 4h6v6H4z", "M14 4h6v6h-6z", "M4 14h6v6H4z", "M14 14h6v6h-6z")
    val ICON_EXPAND = listOf("M4 14v6h6", "M20 10V4h-6", "M4 20l7-7", "M20 4l-7 7")
}

/** A white card with the soft shadow, as every box of the sample. */
@Composable
internal fun FluxCard(modifier: Modifier = Modifier, radius: Dp = 16.dp, padding: Dp = 14.dp, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(radius)
    Column(modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(Flux.Card).padding(padding), content = content)
}

/** The top bar: ONEMATE on the left, the white pill with History, Khata and Camera, and the round account button. */
@Composable
internal fun FluxTopBar(onHistory: () -> Unit, onKhata: () -> Unit, onCamera: () -> Unit, onAccount: () -> Unit, onMore: () -> Unit, right: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Row {
            BasicText("ONE", style = Flux.head(16).copy(letterSpacing = 2.sp))
            BasicText("MATE", style = Flux.head(16, Flux.Acc).copy(letterSpacing = 2.sp))
        }
        Spacer(Modifier.weight(1f))
        val pill = RoundedCornerShape(12.dp)
        Row(Modifier.whiteSoft(pill).clip(pill).background(Flux.Card).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            // The grid opens the list of all calculators (More); then History, Khata and Camera as in the sample
            listOf(Flux.ICON_MORE to onMore, Flux.ICON_HISTORY to onHistory, Flux.ICON_KHATA to onKhata, Flux.ICON_CAMERA to onCamera).forEach { (icon, act) ->
                Box(Modifier.size(width = 34.dp, height = 30.dp).clip(RoundedCornerShape(9.dp)).clickable { act() }, contentAlignment = Alignment.Center) {
                    SvgIcon(icon, 18.dp, Flux.Grey, 1.7f)
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        if (right != null) right() else Box(
            Modifier.size(36.dp).whiteSoft(RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Flux.Card).clickable { onAccount() },
            contentAlignment = Alignment.Center,
        ) { SvgIcon(Flux.ICON_USER, 18.dp, Flux.Acc, 1.7f) }
    }
}

/** The big page title and its grey line under it. */
@Composable
internal fun FluxTitle(title: String, sub: String = "", inset: Dp = 18.dp) {
    Column(Modifier.fillMaxWidth().padding(start = inset, end = inset, top = 8.dp, bottom = 2.dp)) {
        BasicText(title, style = Flux.head(27))
        if (sub.isNotEmpty()) BasicText(sub, modifier = Modifier.padding(top = 2.dp), style = Flux.text(12, Flux.Grey))
    }
}

/** A row of choices: grey track, the chosen one a white card with dark words. */
@Composable
internal fun FluxTabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEachIndexed { i, o ->
            val on = i == selected
            val shape = RoundedCornerShape(10.dp)
            BasicText(
                o, maxLines = 1,
                modifier = Modifier.then(if (on) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (on) Flux.Card else Flux.Well)
                    .clickable { onSelect(i) }.padding(horizontal = 13.dp, vertical = 6.dp),
                style = Flux.text(12, if (on) Flux.Ink else Flux.Grey, FontWeight.SemiBold),
            )
        }
    }
}

/** Kinds of keys: number (white card), operator (well with blue sign), equals (soft blue with a thin edge), function (white, grey word). */
internal enum class FluxKeyKind { NUM, OP, EQ, FN }

@Composable
internal fun RowScope.FluxKey(
    label: String, kind: FluxKeyKind, height: Dp, onClick: () -> Unit, weight: Float = 1f, icon: List<String>? = null, onLong: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(if (height < 44.dp) 11.dp else 14.dp)
    val bg = when (kind) { FluxKeyKind.NUM, FluxKeyKind.FN -> Flux.Card; FluxKeyKind.OP -> Flux.Well; FluxKeyKind.EQ -> Flux.Soft }
    val ink = when (kind) { FluxKeyKind.NUM -> Flux.Ink; FluxKeyKind.FN -> Flux.Grey; else -> Flux.Acc }
    val view = androidx.compose.ui.platform.LocalView.current
    Box(
        Modifier.weight(weight).height(height)
            .then(if (kind == FluxKeyKind.NUM || kind == FluxKeyKind.FN) Modifier.whiteSoft(shape) else Modifier)
            .clip(shape).background(bg)
            .then(if (kind == FluxKeyKind.EQ) Modifier.border(1.dp, Flux.SoftEdge, shape) else Modifier)
            .then(
                if (onLong != null) Modifier.combinedClickableCompat({ keyTap(view); onClick() }, onLong)
                else Modifier.clickable { keyTap(view); onClick() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) SvgIcon(icon, 22.dp, ink, 1.5f)
        else BasicText(
            label, maxLines = 1,
            style = Flux.text(if (kind == FluxKeyKind.FN) 13 else if (height < 44.dp) 17 else 21, ink, FontWeight.Medium),
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCompat(onClick: () -> Unit, onLong: () -> Unit): Modifier =
    this.combinedClickable(onClick = onClick, onLongClick = onLong)

/** The display card: the typed line in grey, the result big, and small chips under them. */
@Composable
private fun FluxDisplay(state: CalcState, chips: List<Pair<String, () -> Unit>>, modifier: Modifier = Modifier, big: Int = 46) {
    FluxCard(modifier, padding = 14.dp) {
        // The number stands at the bottom of the card, over the chips
        Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth()) {
            val line = if (state.showExpression || state.seeded) state.expression else ""
            BasicText(
                line.ifEmpty { " " }, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth(),
                style = Flux.text(15, Flux.Grey).copy(textAlign = TextAlign.End),
            )
            val bigText = state.bigText
            val size = when { bigText.length > 16 -> big * 0.55f; bigText.length > 11 -> big * 0.72f; else -> big.toFloat() }
            BasicText(
                bigText, maxLines = 1, modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                style = TextStyle(color = Flux.Ink, fontSize = size.sp, fontWeight = FontWeight.SemiBold, fontFamily = BarlowFamily, textAlign = TextAlign.End),
            )
        }
        if (chips.isNotEmpty()) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            chips.forEach { (name, act) ->
                BasicText(
                    name, maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Flux.Well).clickable { act() }.padding(horizontal = 9.dp, vertical = 3.dp),
                    style = Flux.text(11, Flux.Grey, FontWeight.Medium),
                )
            }
        }
    }
}

/**
 * The Basic and the Scientific page. [sci] picks the page; [onPage] switches between "basic" and "sci"; [onFull] opens
 * the full Scientific page. [top] is the top bar.
 */
@Composable
internal fun FluxCalcPage(
    state: CalcState, onAction: (CalcAction) -> Unit, sci: Boolean, onPage: (String) -> Unit, onFull: () -> Unit, onMemory: () -> Unit,
    top: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Color.White)) {
        top()
        FluxTitle(t("Calculator", "ক্যালকুলেটর"))
        FluxTabs(listOf(t("Basic", "বেসিক"), t("Scientific", "সায়েন্টিফিক")), if (sci) 1 else 0, { onPage(if (it == 1) "sci" else "basic") }, Modifier.padding(start = 16.dp, top = 8.dp))
        val angleName = when (state.angle) { 1 -> "RAD"; 2 -> "GRAD"; else -> "DEG" }
        val chips: List<Pair<String, () -> Unit>> = if (sci) listOf(
            angleName to { onAction(CalcAction.SetAngle((state.angle + 1) % 3)) },
            "M+" to { onAction(CalcAction.MemoryAdd) },
            t("Full", "ফুল") to onFull,
        ) else listOf(
            "M+" to { onAction(CalcAction.MemoryAdd) },
            "MR" to { onAction(CalcAction.MemoryRecall) },
            t("Memory", "মেমোরি") to onMemory,
        )
        FluxDisplay(state, chips, Modifier.weight(1f).padding(start = 14.dp, end = 14.dp, top = 10.dp))
        val back = Flux.ICON_BACK
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 10.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            val h = if (sci) 50.dp else 56.dp
            if (sci) {
                val fh = 42.dp
                // The keys of the Scientific keypad itself; a long press runs the second function (sin⁻¹, ∛ …)
                listOf(listOf("sin", "cos", "tan", "ln", "log"), listOf("x²", "√", "π", "(", ")")).forEach { line ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        line.forEach { name ->
                            val key = keysByLabel[name]
                            val act: CalcAction = key?.action ?: when (name) { "(" -> CalcAction.OpenBracket; ")" -> CalcAction.CloseBracket; else -> CalcAction.Func(name) }
                            val alt = key?.altAction
                            FluxKey(name, FluxKeyKind.FN, fh, { onAction(act) }, onLong = if (alt != null) ({ onAction(alt) }) else null)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                FluxKey("AC", FluxKeyKind.OP, h, { onAction(CalcAction.AllClear) })
                FluxKey("", FluxKeyKind.OP, h, { onAction(CalcAction.Backspace) }, icon = back, onLong = { onAction(CalcAction.AllClear) })
                FluxKey("%", FluxKeyKind.OP, h, { onAction(CalcAction.Percent) })
                FluxKey("÷", FluxKeyKind.OP, h, { onAction(CalcAction.Operator('÷')) })
            }
            listOf(listOf('7', '8', '9') to '×', listOf('4', '5', '6') to '−', listOf('1', '2', '3') to '+').forEach { (digits, op) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    digits.forEach { d -> FluxKey(d.toString(), FluxKeyKind.NUM, h, { onAction(CalcAction.Digit(d)) }) }
                    FluxKey(op.toString(), FluxKeyKind.OP, h, { onAction(CalcAction.Operator(op)) })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                FluxKey("0", FluxKeyKind.NUM, h, { onAction(CalcAction.Digit('0')) }, weight = 2f, onLong = { onAction(CalcAction.Digit('0')); onAction(CalcAction.Digit('0')) })
                FluxKey(".", FluxKeyKind.NUM, h, { onAction(CalcAction.Dot) })
                FluxKey("=", FluxKeyKind.EQ, h, { onAction(CalcAction.Equals) })
            }
        }
        Spacer(Modifier.height(FluxBar.room + 6.dp))
    }
}

/** The full Scientific page (sample E161-S): every key with two functions, SHIFT and the mode keys, the number pad under them. */
@Composable
internal fun FluxSciFullPage(
    state: CalcState, onAction: (CalcAction) -> Unit, onTool: (String) -> Unit, onNormal: () -> Unit, top: @Composable (@Composable () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) { FunctionStore.load(context) }
    val rows = remember { buildFullRows() }
    val shift = SciUi.inv
    Column(Modifier.fillMaxSize().background(Color.White)) {
        top {
            Row(
                Modifier.height(34.dp).whiteSoft(RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(Flux.Card).clickable { onNormal() }.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SvgIcon(Flux.ICON_EXPAND, 15.dp, Flux.Acc, 2f)
                BasicText(t("Normal", "সাধারণ"), style = Flux.text(12, Flux.Acc, FontWeight.SemiBold))
            }
        }
        // The display card, smaller than on the other pages
        FluxCard(Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp), padding = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    (if (state.showExpression || state.seeded) state.expression else "").ifEmpty { " " }, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f), style = Flux.text(14, Flux.Grey),
                )
                BasicText(
                    when (state.angle) { 1 -> "RAD"; 2 -> "GRAD"; else -> "DEG" },
                    modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(Flux.Well).padding(horizontal = 8.dp, vertical = 2.dp),
                    style = Flux.text(10, Flux.Grey, FontWeight.SemiBold),
                )
            }
            BasicText(
                state.bigText, maxLines = 1, modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                style = TextStyle(color = Flux.Ink, fontSize = (if (state.bigText.length > 14) 28 else 40).sp, fontWeight = FontWeight.SemiBold, fontFamily = BarlowFamily, textAlign = TextAlign.End),
            )
        }
        // SHIFT and the mode keys
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(
                Triple("SHIFT", shift, { SciUi.inv = !SciUi.inv }),
                Triple(when (state.angle) { 1 -> "RAD"; 2 -> "GRAD"; else -> "DEG" }, false, { onAction(CalcAction.SetAngle((state.angle + 1) % 3)) }),
                Triple("Norm", false, { onAction(CalcAction.SetNorm) }),
                Triple("S⇔D", false, { onAction(CalcAction.ToggleFraction) }),
                Triple("↶", false, { onAction(CalcAction.Undo) }),
                Triple("↷", false, { onAction(CalcAction.Redo) }),
            ).forEach { (name, on, act) ->
                val shape = RoundedCornerShape(9.dp)
                Box(
                    Modifier.weight(1f).height(32.dp).clip(shape).background(if (on) Flux.Soft else Flux.Well)
                        .then(if (on) Modifier.border(1.dp, Flux.SoftEdge, shape) else Modifier).clickable { act() },
                    contentAlignment = Alignment.Center,
                ) { BasicText(name, maxLines = 1, style = Flux.text(12, if (on) Flux.Acc else Flux.Grey, FontWeight.SemiBold)) }
            }
        }
        // The function keys (all 13 rows), scrolled when the phone is short
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    row.forEach { fk ->
                        if (fk == null) Spacer(Modifier.weight(1f)) else {
                            val altLabel = fk.alt?.label ?: fk.main.alt
                            val shape = RoundedCornerShape(9.dp)
                            Box(
                                Modifier.weight(1f).height(36.dp).whiteSoft(shape).clip(shape).background(Flux.Card).clickable {
                                    val key = if (shift && fk.alt != null) fk.alt else fk.main
                                    pressFull(context, state, key, shift && fk.alt == null, onAction, onTool)
                                    if (shift) SciUi.inv = false
                                },
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(
                                    fk.main.label, maxLines = 1,
                                    style = Flux.text(if (fk.main.label.length > 5) 10 else 13, if (shift && fk.alt != null) Flux.Grey else Flux.Ink, FontWeight.Medium),
                                )
                                if (altLabel != null) BasicText(
                                    altLabel, maxLines = 1, modifier = Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 4.dp),
                                    style = Flux.text(8, if (shift) Flux.Acc else Flux.Acc.copy(alpha = 0.85f), FontWeight.SemiBold),
                                )
                            }
                        }
                    }
                }
            }
        }
        // The number pad
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            val h = 44.dp
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf('7', '8', '9').forEach { d -> FluxKey(d.toString(), FluxKeyKind.NUM, h, { onAction(CalcAction.Digit(d)) }) }
                FluxKey("", FluxKeyKind.OP, h, { onAction(CalcAction.Backspace) }, icon = Flux.ICON_BACK, onLong = { onAction(CalcAction.AllClear) })
                FluxKey("AC", FluxKeyKind.OP, h, { onAction(CalcAction.AllClear) })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf('4', '5', '6').forEach { d -> FluxKey(d.toString(), FluxKeyKind.NUM, h, { onAction(CalcAction.Digit(d)) }) }
                FluxKey("×", FluxKeyKind.OP, h, { onAction(CalcAction.Operator('×')) })
                FluxKey("÷", FluxKeyKind.OP, h, { onAction(CalcAction.Operator('÷')) })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf('1', '2', '3').forEach { d -> FluxKey(d.toString(), FluxKeyKind.NUM, h, { onAction(CalcAction.Digit(d)) }) }
                FluxKey("+", FluxKeyKind.OP, h, { onAction(CalcAction.Operator('+')) })
                FluxKey("−", FluxKeyKind.OP, h, { onAction(CalcAction.Operator('−')) })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                FluxKey("0", FluxKeyKind.NUM, h, { onAction(CalcAction.Digit('0')) })
                FluxKey(".", FluxKeyKind.NUM, h, { onAction(CalcAction.Dot) })
                FluxKey("(", FluxKeyKind.OP, h, { onAction(CalcAction.OpenBracket) })
                FluxKey(")", FluxKeyKind.OP, h, { onAction(CalcAction.CloseBracket) })
                FluxKey("=", FluxKeyKind.EQ, h, { onAction(CalcAction.Equals) })
            }
        }
    }
}

/** The Convert page (sample E161): kinds as chips, From and To cards with the swap button, the same value in other units, number keys. */
@Composable
internal fun FluxConvertPage(onAction: (CalcAction) -> Unit, top: @Composable () -> Unit) {
    val context = LocalContext.current
    val rates = remember { readCache(context) }
    var pick by remember { mutableStateOf(0) }
    val group = ConvUi.from.group
    val read = remember(ConvUi.text, rates, ConvUi.from) { UnitExpr.read(ConvUi.text, rates, ConvUi.from) }
    val total = (read as? UnitExpr.Read.Ok)?.total
    val shown = if (total != null) UnitExpr.show(total, ConvUi.to, rates) else null
    Column(Modifier.fillMaxSize().background(Color.White)) {
        top()
        FluxTitle(t("Convert", "কনভার্ট"), group + " · " + ConvUi.from.unit + t(" to ", " থেকে ") + ConvUi.to.unit)
        // The kinds of measure as chips; the open one is a white card
        val kinds = remember { UnitExpr.titles().take(14) }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            kinds.forEach { k ->
                val on = k == group
                val shape = RoundedCornerShape(12.dp)
                BasicText(
                    k, maxLines = 1,
                    modifier = Modifier.then(if (on) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (on) Flux.Card else Flux.Well).clickable {
                        val units = UnitExpr.unitsOf(k)
                        if (units.isNotEmpty() && k != group) {
                            ConvUi.from = UnitExpr.Sel(k, units[0])
                            ConvUi.to = UnitExpr.Sel(k, UnitExpr.partnerOf(k, units[0]))
                        }
                    }.padding(horizontal = 13.dp, vertical = 8.dp),
                    style = Flux.text(13, if (on) Flux.Ink else Flux.Grey, FontWeight.SemiBold),
                )
            }
        }
        // From and To
        Box(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 8.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FluxUnitBox(t("From", "থেকে"), ConvUi.text.ifEmpty { "0" }, ConvUi.from.unit, true) { pick = 1 }
                FluxUnitBox(t("To", "তে"), shown?.parts?.joinToString(" ") { it.first }?.ifEmpty { null } ?: (if (ConvUi.text.isEmpty()) "0" else "–"), ConvUi.to.unit, false) { pick = 2 }
            }
            Box(
                Modifier.align(Alignment.CenterEnd).offset(x = (-16).dp).size(36.dp).whiteSoft(RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Flux.Card)
                    .clickable {
                        val f = ConvUi.from
                        ConvUi.from = ConvUi.to
                        ConvUi.to = f
                        if (shown != null) ConvUi.text = shown.load
                    },
                contentAlignment = Alignment.Center,
            ) { SvgIcon(Flux.ICON_SWAP, 18.dp, Flux.Acc, 1.7f) }
        }
        // The same value in other units of the kind
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            if (total != null) {
                val others = UnitExpr.unitsOf(group).filter { it != ConvUi.from.unit && it != ConvUi.to.unit }.take(5)
                if (others.isNotEmpty()) FluxCard(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp)) {
                    BasicText(t("Same ", "একই ") + group.lowercase() + t(" in", " অন্য এককে"), style = Flux.head(16), modifier = Modifier.padding(bottom = 4.dp))
                    others.forEachIndexed { i, u ->
                        val s = UnitExpr.show(total, UnitExpr.Sel(group, u), rates)
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Flux.Edge))
                        Row(Modifier.fillMaxWidth().clickable { ConvUi.to = UnitExpr.Sel(group, u) }.padding(vertical = 8.dp)) {
                            BasicText(u, modifier = Modifier.weight(1f), style = Flux.text(13, Flux.Grey))
                            BasicText(s?.parts?.joinToString(" ") { it.first } ?: "–", style = Flux.text(13, Flux.Ink, FontWeight.SemiBold))
                        }
                    }
                }
            } else if (read is UnitExpr.Read.Err && ConvUi.text.isNotEmpty()) {
                BasicText(t("This line cannot be read yet.", "এই লাইন এখনো পড়া যাচ্ছে না।"), modifier = Modifier.padding(18.dp), style = Flux.text(12, Flux.Grey))
            }
        }
        // Number keys
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val h = 48.dp
            fun type(s: String) { ConvUi.problem = null; ConvUi.text = ConvUi.text + s }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("7", "8", "9").forEach { d -> FluxKey(d, FluxKeyKind.NUM, h, { type(d) }) }
                FluxKey("", FluxKeyKind.OP, h, { ConvUi.text = ConvUi.text.dropLast(1) }, icon = Flux.ICON_BACK, onLong = { ConvUi.text = "" })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("4", "5", "6").forEach { d -> FluxKey(d, FluxKeyKind.NUM, h, { type(d) }) }
                FluxKey("AC", FluxKeyKind.OP, h, { ConvUi.text = "" })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("1", "2", "3").forEach { d -> FluxKey(d, FluxKeyKind.NUM, h, { type(d) }) }
                FluxKey("+", FluxKeyKind.OP, h, { type("+") })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FluxKey("0", FluxKeyKind.NUM, h, { type("0") })
                FluxKey(".", FluxKeyKind.NUM, h, { type(".") })
                FluxKey("−", FluxKeyKind.OP, h, { type("-") })
                FluxKey("=", FluxKeyKind.EQ, h, { convertNow(context, onAction) })
            }
        }
        Spacer(Modifier.height(FluxBar.room + 6.dp))
    }
    if (pick != 0) {
        val units = UnitExpr.unitsOf(group)
        val current = if (pick == 1) ConvUi.from.unit else ConvUi.to.unit
        androidx.compose.ui.window.Dialog(onDismissRequest = { pick = 0 }) {
            FluxCard(Modifier.heightIn(max = 520.dp), radius = 18.dp, padding = 10.dp) {
                BasicText(if (pick == 1) t("From unit", "থেকে একক") else t("To unit", "যে এককে"), style = Flux.head(18), modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 6.dp))
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    units.forEach { u ->
                        val on = u == current
                        BasicText(
                            u, maxLines = 1,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (on) Flux.Soft else Color.Transparent).clickable {
                                if (pick == 1) ConvUi.from = UnitExpr.Sel(group, u) else ConvUi.to = UnitExpr.Sel(group, u)
                                pick = 0
                            }.padding(horizontal = 12.dp, vertical = 10.dp),
                            style = Flux.text(14, if (on) Flux.Acc else Flux.Ink, if (on) FontWeight.SemiBold else FontWeight.Normal),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FluxUnitBox(label: String, value: String, unit: String, from: Boolean, onUnit: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.fillMaxWidth().then(if (from) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (from) Flux.Card else Flux.Well)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        BasicText(label, style = Flux.text(11, Flux.Grey))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                value, maxLines = 1, modifier = Modifier.weight(1f),
                style = TextStyle(color = Flux.Ink, fontSize = (if (value.length > 12) 24 else 34).sp, fontWeight = FontWeight.SemiBold, fontFamily = BarlowFamily),
            )
            Spacer(Modifier.width(64.dp))
            BasicText(
                "$unit ▾", maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(if (from) Flux.Well else Flux.Card).clickable { onUnit() }.padding(horizontal = 10.dp, vertical = 5.dp),
                style = Flux.text(12, Flux.Acc, FontWeight.SemiBold),
            )
        }
    }
}

/** A big card of a full page (sample E161): icon in a well, title, one line, small tags with dots between them. */
@Composable
internal fun FluxBigCard(icon: List<String>, title: String, about: String, tags: List<String>, onClick: () -> Unit, iconColor: Color = Flux.Acc, inset: Dp = 14.dp) {
    FluxCard(Modifier.padding(start = inset, end = inset, top = 10.dp).clickable { onClick() }) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Flux.Well), contentAlignment = Alignment.Center) { SvgIcon(icon, 21.dp, iconColor, 1.7f) }
            Column(Modifier.weight(1f)) {
                BasicText(title, style = Flux.head(18))
                BasicText(about, modifier = Modifier.padding(top = 2.dp), style = Flux.text(12, Flux.Grey))
                if (tags.isNotEmpty()) Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    tags.forEachIndexed { i, tag ->
                        if (i > 0) Box(Modifier.size(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF8FB4F7)))
                        BasicText(tag, maxLines = 1, style = Flux.text(11, Flux.Ink, FontWeight.Medium))
                    }
                }
            }
            SvgIcon(Flux.ICON_CHEV, 16.dp, Color(0xFFB9C7DC), 2f)
        }
    }
}

/** The back line of a section opened from a big card: "‹ Electrical" in blue. */
@Composable
internal fun FluxBackLine(text: String, onBack: () -> Unit, inset: Dp = 12.dp) {
    Row(
        Modifier.padding(start = inset, top = 6.dp).clip(RoundedCornerShape(10.dp)).clickable { onBack() }.padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SvgIcon(listOf("M15 5l-7 7 7 7"), 16.dp, Flux.Acc, 2.2f)
        BasicText(text, style = Flux.text(13, Flux.Acc, FontWeight.SemiBold))
    }
}

/** A heading between the cards of a page. */
@Composable
internal fun FluxSection(text: String, inset: Dp = 18.dp) {
    BasicText(text, modifier = Modifier.padding(start = inset, end = inset, top = 16.dp, bottom = 2.dp), style = Flux.head(16))
}

/** The title of a full page (Electrical, Electronics, CNC) with the help and the save-page buttons on its right. */
@Composable
internal fun FluxPageHead(title: String, sub: String, help: String?, onExport: (() -> Unit)?, warn: Boolean = false) {
    var helpOpen by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) { FluxTitle(title, sub, inset = 2.dp) }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (help != null) FluxRoundIcon(listOf("M12 4a8 8 0 1 0 0.01 0", "M9.5 9.5a2.5 2.5 0 1 1 3.5 2.3c-.6.3-1 .9-1 1.6v.6", "M12 17h.01"), if (warn) Color(0xFFD97706) else Flux.Acc) { helpOpen = true }
            if (onExport != null) FluxRoundIcon(listOf("M12 4v11", "M7 10l5 5 5-5", "M5 20h14"), Flux.Acc) { onExport() }
        }
    }
    if (helpOpen && help != null) androidx.compose.ui.window.Dialog(onDismissRequest = { helpOpen = false }) {
        FluxCard(Modifier.heightIn(max = 560.dp), radius = 18.dp, padding = 16.dp) {
            BasicText(title, style = Flux.head(19), modifier = Modifier.padding(bottom = 6.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { BasicText(help, style = Flux.text(13, Flux.Grey)) }
            BasicText(
                t("Close", "বন্ধ"), modifier = Modifier.align(Alignment.End).padding(top = 10.dp).clip(RoundedCornerShape(10.dp)).background(Flux.Soft)
                    .clickable { helpOpen = false }.padding(horizontal = 16.dp, vertical = 7.dp),
                style = Flux.text(13, Flux.Acc, FontWeight.SemiBold),
            )
        }
    }
}

@Composable
private fun FluxRoundIcon(icon: List<String>, color: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(17.dp)
    Box(Modifier.size(34.dp).whiteSoft(shape).clip(shape).background(Flux.Card).clickable { onClick() }, contentAlignment = Alignment.Center) { SvgIcon(icon, 17.dp, color, 1.8f) }
}
