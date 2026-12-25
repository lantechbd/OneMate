package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import com.lantechbd.onemate.engine.PadForm
import com.lantechbd.onemate.engine.SettingsSpec
import com.lantechbd.onemate.engine.PadOptions
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.abs

// ---------------------------------------------------------------------------------------------
// The keyboard lab: the light and the dark picture of the calculator side by side, alive. A sideways drag changes the keyboard style,
// an up or down drag changes the row and answer style, and both pictures change at once. Nothing has to be closed to try the next one.
// ---------------------------------------------------------------------------------------------

private fun labText(size: Int, color: Color, weight: FontWeight = FontWeight.Medium) =
    TextStyle(color = color, fontSize = size.sp, fontWeight = weight, fontFamily = InterFamily, textAlign = TextAlign.Center)

private const val LAB_W = 300f
private fun labH(sci: Boolean, answer: Boolean = true) = (if (sci) 462f else 484f) - (if (answer) 0f else (if (sci) 104f else 138f))

/** The calculator in the look of keyboard style [s], row style [bar] and answer box [card], drawn with the colours of [pal]; nothing in it can be pressed. It is 300 dp wide, or, with [fill], as large as the room it is given (real sizes). */
@Composable
internal fun KeyLabMock(s: KeyStyle, bar: BarStyle, card: AnswerCard, pal: BarPal, sci: Boolean, showAnswer: Boolean = true, fill: Boolean = false) {
    val shapeOf: (KeyRole) -> Shape = { if (s.round && it != KeyRole.EQUALS) CircleShape else RoundedCornerShape(if (s.classic || s.round) 14.dp else s.radius.dp) }
    Column(
        (if (fill) Modifier.fillMaxSize() else Modifier.requiredSize(LAB_W.dp, labH(sci, showAnswer).dp)).background(pal.bg).padding(if (fill) 8.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // The answer, with the box of the chosen style around it
        if (showAnswer) {
            val cardOn = card != AnswerCard.NONE
            Box(
                Modifier.fillMaxWidth().height(if (fill) (if (sci) 100.dp else 148.dp) else (if (sci) 96.dp else 130.dp)).then(BarStyles.cardModifier(card, pal)).padding(horizontal = if (cardOn) 14.dp else 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.BottomEnd,
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    BasicText("12 × (3 + 4)", style = labText(13, pal.sub, FontWeight.Normal))
                    BasicText("84", style = labText(if (fill) 52 else 46, pal.ink, FontWeight.Medium))
                }
            }
        }
        if (sci) {
            val fn = listOf("sin", "cos", "tan", "π", "sinh", "cosh", "tanh", "e")
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.card).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    fn.chunked(4).forEach { rowKeys ->
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            rowKeys.forEach { k ->
                                val tint: Pair<Color, Color> = when (k) {
                                    "sin", "cos", "tan" -> if (pal.dark) Color(0xFF1A2638) to Color(0xFF96C8FF) else Color(0xFFDCE8FA) to Color(0xFF1F5FA8)
                                    "sinh", "cosh", "tanh" -> if (pal.dark) Color(0xFF1A3028) to Color(0xFF82E1AF) else Color(0xFFD9F0E3) to Color(0xFF186B3F)
                                    else -> if (pal.dark) Color(0xFF3A2F1A) to Color(0xFFFFC86E) else Color(0xFFFBEBCB) to Color(0xFF8A5600)
                                }
                                val fill = if (s.classic || s.tinted) tint.first else if (s.digit == DigitFill.CARD || s.digit == DigitFill.BRIGHT || s.digit == DigitFill.NONE) pal.high else KeyStyles.digitFill(s, pal)
                                val ink = if (s.classic || s.tinted) tint.second else pal.ink
                                Box(Modifier.weight(1f).height(26.dp).clip(RoundedCornerShape(9.dp)).background(fill), contentAlignment = Alignment.Center) {
                                    BasicText(k, maxLines = 1, style = labText(11, ink))
                                }
                            }
                        }
                    }
                }
            }
        }
        // The two rows of small keys
        val rowH = 38.dp
        val top = listOf<@Composable () -> Unit>(
            { SvgIcon(GridIcon, 18.dp, pal.amber, 1.8f) }, { SvgIcon(UndoIcon, 18.dp, pal.ink, 2f) }, { SvgIcon(RedoIcon, 18.dp, pal.ink, 2f) },
            { MouseGlyph(18.dp, pal.ink, 2f) }, { BasicText("(", style = labText(16, pal.ink)) }, { BasicText(")", style = labText(16, pal.ink)) },
        )
        val bottom = listOf("AC", "M", "±", "%", "CE", "⌫").map<String, @Composable () -> Unit> { w -> { BasicText(w, style = labText(12, pal.ink, FontWeight.SemiBold)) } }
        listOf(top, bottom).forEachIndexed { r, cells ->
            if (bar.earlier) {
                val pillFill = if (s.classic) pal.card else if (s.digit == DigitFill.SOFT || s.digit == DigitFill.GLASS || s.digit == DigitFill.CREAM) KeyStyles.digitFill(s, pal) else pal.card
                val pillShape: Shape = RoundedCornerShape(if (s.classic || s.round) rowH / 2 else s.radius.dp.coerceAtMost(rowH / 2))
                Row(Modifier.fillMaxWidth().height(rowH).clip(pillShape).background(pillFill)) {
                    cells.forEachIndexed { i, cell ->
                        if (i > 0) Box(Modifier.size(width = 1.5.dp, height = rowH).background(pal.bg))
                        Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) { cell() }
                    }
                }
            } else {
                BarStyles.KeyRow(bar, pal, r == 0, rowH, Modifier.fillMaxWidth(), cells.size) { i -> cells[i]() }
            }
        }
        val rows = listOf(listOf("7", "8", "9", "÷"), listOf("4", "5", "6", "×"), listOf("1", "2", "3", "−"), listOf("0", ".", "=", "+"))
        val keyH = if (sci) 34.dp else 50.dp
        Column(if (fill) Modifier.weight(1f).fillMaxWidth() else Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { row ->
                Row(if (fill) Modifier.fillMaxWidth().weight(1f) else Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { k ->
                        val role = if (k == "=") KeyRole.EQUALS else if (k in listOf("÷", "×", "−", "+")) KeyRole.OP else KeyRole.DIGIT
                        val ink = when (role) {
                            KeyRole.DIGIT -> KeyStyles.digitInk(s, if (pal.dark) pal.ink else pal.onAccent, pal)
                            KeyRole.OP -> KeyStyles.opInk(s, pal)
                            KeyRole.EQUALS -> KeyStyles.eqInk(s, pal)
                        }
                        val shape = if (role == KeyRole.EQUALS && !s.round) RoundedCornerShape(if (s.classic) 14.dp else s.radius.dp) else shapeOf(role)
                        val cell = Modifier.weight(1f).then(if (fill) Modifier.fillMaxHeight() else Modifier.height(keyH))
                        val keyText: @Composable () -> Unit = { BasicText(k, style = labText(if (fill) (if (sci) 18 else 24) else (if (sci) 15 else 20), ink)) }
                        if (s.round && role != KeyRole.EQUALS) {
                            // A round key is a true circle: its diameter is the smaller of the cell's width and height
                            BoxWithConstraints(cell, contentAlignment = Alignment.Center) {
                                val dia = minOf(maxWidth, maxHeight)
                                Box(KeyStyles.face(Modifier.size(dia), s, role, shape, KeyStyles.eqBase(s, pal), false, pal), contentAlignment = Alignment.Center) { keyText() }
                            }
                        } else {
                            var m = cell
                            m = KeyStyles.face(m, s, role, shape, KeyStyles.eqBase(s, pal), false, pal)
                            if (role == KeyRole.EQUALS && KeyStyles.eqRing(s)) m = m.border(1.5.dp, pal.amber, shape)
                            Box(m, contentAlignment = Alignment.Center) { keyText() }
                        }
                    }
                }
            }
        }
    }
}

/** Reads what the two themes have now: light keys, rows, answer, then dark keys, rows, answer. The dark keys follow the light ones until they got their own. */
private fun readSel(sci: Boolean): IntArray {
    val lightKey = if (sci) UiSettings.sciKeys else UiSettings.basicKeys
    val darkKey = (if (sci) UiSettings.sciKeysDark else UiSettings.basicKeysDark).let { if (it >= 0) it else lightKey }
    return intArrayOf(lightKey, UiSettings.barLight, UiSettings.cardLight, darkKey, UiSettings.barDark, UiSettings.cardDark)
}

/** A part of the picture: a touch gives the next style, a drag one step in the direction it goes (left or up: next; right or down: earlier). */
@Composable
private fun LabZoneBox(modifier: Modifier, stepPx: Float, onStep: (Int) -> Unit) {
    val step by rememberUpdatedState(onStep)
    Box(
        modifier
            .pointerInput(Unit) { detectTapGestures { step(1) } }
            .pointerInput(stepPx) {
                var dx = 0f
                var dy = 0f
                detectDragGestures(onDragEnd = { dx = 0f; dy = 0f }, onDragCancel = { dx = 0f; dy = 0f }) { change, amount ->
                    change.consume()
                    dx += amount.x
                    dy += amount.y
                    if (abs(dx) >= stepPx || abs(dy) >= stepPx) {
                        val along = if (abs(dx) >= abs(dy)) dx else dy
                        step(if (along < 0) 1 else -1)
                        dx = 0f; dy = 0f
                    }
                }
            },
    )
}

/** One choice chip of a selector. */
@Composable
private fun LabChip(text: String, on: Boolean, modifier: Modifier, size: Int = 13, onClick: () -> Unit) {
    Box(
        modifier.height(38.dp).clip(RoundedCornerShape(12.dp)).background(if (on) GColors.Amber else GColors.SurfaceHigh).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { BasicText(text, maxLines = 1, style = labText(size, if (on) GColors.Ink else GColors.TextPrimary, FontWeight.SemiBold)) }
}

/** The four choices that say which page is shown: Basic or Scientific, and Light or Dark. */
@Composable
internal fun ModeThemeSelector(sci: Boolean, dark: Boolean, onSci: (Boolean) -> Unit, onDark: (Boolean) -> Unit) {
    // One row of four columns; a wider gap between the two pairs (Basic / Scientific and Light / Dark)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        LabChip(tApp("Basic", "বেসিক"), !sci, Modifier.weight(1f), 11) { onSci(false) }
        LabChip(tApp("Scientific", "সায়েন্টিফিক"), sci, Modifier.weight(1f), 11) { onSci(true) }
        Spacer(Modifier.width(3.dp))
        LabChip(tApp("Light", "লাইট"), !dark, Modifier.weight(1f), 11) { onDark(false) }
        LabChip(tApp("Dark", "ডার্ক"), dark, Modifier.weight(1f), 11) { onDark(true) }
    }
}

/** Saves keyboard style [key] for the Basic or Scientific keyboard of one theme, and leaves everything else of the lab as it was. */
internal fun pickKeyStyle(context: android.content.Context, sci: Boolean, dark: Boolean, key: Int) {
    val sel = readSel(sci)
    val b = if (dark) 3 else 0
    UiSettings.saveKeyLab(context, sci, key, sel[b + 1], sel[b + 2], light = !dark, dark = dark)
}

/** The keyboard style a theme has now for the Basic or Scientific keyboard. */
internal fun keyStyleOf(sci: Boolean, dark: Boolean): Int = readSel(sci)[if (dark) 3 else 0]

/** A bare arrow that floats over the picture; it has no box of its own. Amber on dark, a deep orange with a white glow on light. */
@Composable
private fun LabArrow(sign: String, dark: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val ink = if (dark) GColors.Amber else Color(0xFFE65100)
    val glow = if (dark) Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 2f), 8f) else Shadow(Color.White.copy(alpha = 0.95f), Offset(0f, 1f), 10f)
    Box(modifier.size(width = 36.dp, height = 56.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        BasicText(sign, style = labText(42, ink, FontWeight.Light).copy(shadow = glow))
    }
}

/** Shows the name of a choice for a moment (a long press on it); the lab provides it. */
private val LocalLabHint = androidx.compose.runtime.compositionLocalOf<(String) -> Unit> { {} }

/** A tap clicks; holding the finger down shows the [name] of the choice. */
@Composable
private fun Modifier.labPress(name: String, onClick: () -> Unit): Modifier {
    val hint = LocalLabHint.current
    val latest = rememberUpdatedState(onClick)
    return this.pointerInput(name) {
        detectTapGestures(onLongPress = { hint(name) }, onTap = { latest.value() })
    }
}

/** Which part the lower row of the lab is for. */
private enum class LabTab { SCREEN, MOUSE, PAD }

private val BasicIcon = listOf(
    "M7 2.5h10a2 2 0 0 1 2 2v15a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-15a2 2 0 0 1 2-2z", "M8 7h8",
    "M8 12h.01", "M12 12h.01", "M16 12h.01", "M8 16h.01", "M12 16h.01", "M16 16h.01",
)
private val SciIcon = listOf("M4 9l3 6 3-9h10", "M4 19h16")
private val SunIcon = listOf(
    "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z", "M12 2.5v2.5", "M12 19v2.5", "M2.5 12H5", "M19 12h2.5",
    "M5.3 5.3l1.8 1.8", "M16.9 16.9l1.8 1.8", "M5.3 18.7l1.8-1.8", "M16.9 7.1l1.8-1.8",
)
private val MoonIcon = listOf("M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z")
private val PadTabIcon = listOf("M6 5h12a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3z", "M3 14h18", "M12 14v5")

/** Small pictures of the seven touch pad designs, in the order of PadForm. */
private val PadDesignIcons = listOf(
    listOf("M6 8h12a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2z", "M8 20h8"),
    listOf("M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M3 14h18"),
    listOf("M8 6h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2z", "M12 1.5v2", "M12 20.5v2", "M1.5 12h2", "M20.5 12h2"),
    listOf("M5 4h14a2.5 2.5 0 0 1 2.5 2.5v6A2.5 2.5 0 0 1 19 15H5a2.5 2.5 0 0 1-2.5-2.5v-6A2.5 2.5 0 0 1 5 4z", "M5 17h14v4H5z"),
    listOf("M9 5h6a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z", "M3.5 8h1.5v8H3.5z", "M19 8h1.5v8H19z"),
    listOf("M5 9h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2z", "M9 5.5h6"),
    listOf("M7 5h10a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3z"),
)

/** One icon button of the top row. [on] = it is the chosen one of its pair (filled amber); [open] = its options are showing (amber frame). */
@Composable
private fun LabIcon(modifier: Modifier, on: Boolean, open: Boolean, name: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(11.dp)
    val frame = when {
        open -> Modifier.border(2.dp, GColors.Amber, shape)
        on -> Modifier
        else -> Modifier
    }
    Box(
        modifier.height(38.dp).clip(shape).background(if (on) GColors.Amber else GColors.Surface).then(frame).labPress(name, onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** The top row: Basic, Scientific | Light, Dark | Screen, Mouse, Touch pad, all as pictures, in one line. */
@Composable
private fun LabIconRow(sci: Boolean, dark: Boolean, tab: LabTab, onSci: (Boolean) -> Unit, onDark: (Boolean) -> Unit, onTab: (LabTab) -> Unit) {
    val ink = GColors.TextPrimary
    val onInk = Color(0xFF0A0A0A)
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        LabIcon(Modifier.weight(1f), !sci, false, tApp("Basic", "বেসিক"), { onSci(false) }) { SvgIcon(BasicIcon, 20.dp, if (!sci) onInk else ink, 1.8f) }
        LabIcon(Modifier.weight(1f), sci, false, tApp("Scientific", "সায়েন্টিফিক"), { onSci(true) }) { SvgIcon(SciIcon, 20.dp, if (sci) onInk else ink, 1.8f) }
        Spacer(Modifier.width(5.dp))
        LabIcon(Modifier.weight(1f), !dark, false, tApp("Light", "লাইট"), { onDark(false) }) { SvgIcon(SunIcon, 20.dp, if (!dark) onInk else ink, 1.8f) }
        LabIcon(Modifier.weight(1f), dark, false, tApp("Dark", "ডার্ক"), { onDark(true) }) { SvgIcon(MoonIcon, 20.dp, if (dark) onInk else ink, 1.8f) }
        Spacer(Modifier.width(5.dp))
        LabIcon(Modifier.weight(1f), false, tab == LabTab.SCREEN, tApp("Screen", "স্ক্রিন"), { onTab(LabTab.SCREEN) }) {
            Box(
                Modifier.size(18.dp).clip(CircleShape).background(
                    androidx.compose.ui.graphics.Brush.sweepGradient(listOf(Color(0xFFF59E0B), Color(0xFF60A5FA), Color(0xFFA78BFA), Color(0xFF34D399), Color(0xFFF59E0B))),
                ),
            )
        }
        LabIcon(Modifier.weight(1f), false, tab == LabTab.MOUSE, tApp("Mouse", "মাউস"), { onTab(LabTab.MOUSE) }) { MouseGlyph(20.dp, ink, 1.8f) }
        LabIcon(Modifier.weight(1f), false, tab == LabTab.PAD, tApp("Touch pad", "টাচ প্যাড"), { onTab(LabTab.PAD) }) { SvgIcon(PadTabIcon, 20.dp, ink, 1.8f) }
    }
}

/**
 * The lower row of the lab: an arrow at each end and, between them, the choices of the open part. With [scroll] the choices slide sideways
 * (there are more than fit) and the arrows move them a page.
 */
@Composable
private fun LabOptionRow(onPrev: () -> Unit, onNext: () -> Unit, scroll: ScrollState? = null, content: @Composable () -> Unit) {
    val frame = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(46.dp).clip(frame).background(GColors.Surface)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(GColors.SurfaceHigh).clickable(onClick = onPrev), contentAlignment = Alignment.Center) {
            BasicText("‹", style = labText(16, GColors.TextPrimary, FontWeight.SemiBold))
        }
        Row(
            Modifier.weight(1f).then(if (scroll != null) Modifier.horizontalScroll(scroll) else Modifier),
            horizontalArrangement = if (scroll != null) Arrangement.spacedBy(6.dp) else Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
        Box(Modifier.size(28.dp).clip(CircleShape).background(GColors.SurfaceHigh).clickable(onClick = onNext), contentAlignment = Alignment.Center) {
            BasicText("›", style = labText(16, GColors.TextPrimary, FontWeight.SemiBold))
        }
    }
}

/** One choice in the lower row: a picture with an amber frame while chosen. */
@Composable
private fun LabChoice(on: Boolean, width: Int, name: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(9.dp)
    Box(
        Modifier.size(width = width.dp, height = 30.dp).clip(shape).background(GColors.SurfaceHigh)
            .border(if (on) 2.dp else 1.dp, if (on) GColors.Amber else Color.Transparent, shape).labPress(name, onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** The screen colour: the standard look and the skins of the brightness shown, as a row of dots. [onPick] gets a place in [skinList]. */
@Composable
private fun LabScreenOptions(dark: Boolean, skinList: List<Int>, skinPos: Int, onPick: (Int) -> Unit) {
    val n = skinList.size
    // Every colour has a fixed place in one scrolling row, so a touch never moves the dot under the finger
    val scroll = rememberScrollState()
    val step = with(LocalDensity.current) { 38.dp.toPx() }
    var byTouch by remember { mutableStateOf(false) }
    LaunchedEffect(skinPos) {
        if (byTouch) byTouch = false else scroll.animateScrollTo((skinPos * step - step * 2f).toInt().coerceAtLeast(0))
    }
    LabOptionRow({ onPick(Math.floorMod(skinPos - 1, n)) }, { onPick(Math.floorMod(skinPos + 1, n)) }, scroll) {
        for (k in 0 until n) {
            val colour = SKINS.getOrNull(skinList[k])?.background ?: if (dark) Color(0xFF0A0A0A) else Color(0xFFF3F4F6)
            val on = k == skinPos
            val skinInfo = SKINS.getOrNull(skinList[k])
            // A 32 dp touch place around a 24 dp dot
            Box(Modifier.size(32.dp).labPress(if (skinInfo == null) tApp("Standard", "স্ট্যান্ডার্ড") else tApp(skinInfo.name, skinInfo.bn)) { byTouch = true; onPick(k) }, contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(24.dp).clip(CircleShape).background(colour)
                        .border(if (on) 2.dp else 1.dp, if (on) GColors.Amber else Color.Transparent, CircleShape),
                )
            }
        }
    }
}

/** The first choice of a scrolling row: with stroke (a ring) or without (a filled disc). */
@Composable
private fun LabStrokeChoice(solid: Boolean, onToggle: () -> Unit) {
    val name = if (solid) tApp("Without stroke", "স্ট্রোক ছাড়া") else tApp("With stroke", "স্ট্রোক সহ")
    LabChoice(false, 34, name, onToggle) { SvgIcon(listOf("M12 4a8 8 0 1 0 0 16 8 8 0 0 0 0-16z"), 20.dp, GColors.TextPrimary, 1.8f, fill = solid) }
}

/** A thin line between two groups of choices. */
@Composable
private fun LabDivider() {
    Box(Modifier.size(width = 1.dp, height = 22.dp).background(GColors.TextSecondary.copy(alpha = 0.35f)))
}

/** The mouse and touch pad choices of the lab as one list, so Reset can be undone: icon, solid, blink, design, colour, stroke, typing bar, wheel. */
private fun labSnapshot(): List<Int> = listOf(
    UiSettings.mouseIcon, if (UiSettings.mouseIconSolid) 1 else 0, UiSettings.mouseBlink, UiSettings.padDesign,
    UiSettings.padColor, if (UiSettings.padStroke) 1 else 0, UiSettings.padTyping, UiSettings.wheelStyle,
)

private val LabDefaults = listOf(0, 0, 0, 6, 1, 1, 0, 0)

private fun labRestore(v: List<Int>, context: android.content.Context) {
    UiSettings.mouseIcon = v[0]
    UiSettings.mouseIconSolid = v[1] == 1
    UiSettings.mouseBlink = v[2]
    UiSettings.padDesign = v[3]
    UiSettings.padColor = v[4]
    UiSettings.padStroke = v[5] == 1
    UiSettings.padTyping = v[6]
    UiSettings.wheelStyle = v[7]
    UiSettings.saveMouse(context)
}

private val ResetIcon = listOf("M4 12a8 8 0 1 0 2.6-5.9", "M4 4v4.5h4.5")
private val LabUndoIcon = listOf("M9 14L4 9l5-5", "M4 9h10a6 6 0 0 1 0 12h-3")

private fun mouseIconName(i: Int): String = when (i) {
    0 -> tApp("Classic mouse", "ক্লাসিক মাউস")
    1 -> tApp("Wheel mouse", "চাকা-মাউস")
    2 -> tApp("Arrow cursor", "তীর-কার্সার")
    3 -> tApp("Hand", "হাত")
    4 -> tApp("Trackpad", "ট্র্যাকপ্যাড")
    5 -> tApp("Trackball", "ট্র্যাকবল")
    6 -> tApp("Wireless", "ওয়্যারলেস")
    7 -> tApp("Gaming", "গেমিং")
    8 -> tApp("Cursor + click", "কার্সার + ক্লিক")
    9 -> tApp("Wired", "তারযুক্ত")
    10 -> tApp("Pill mouse", "পিল মাউস")
    11 -> tApp("Cursor in circle", "বৃত্তে কার্সার")
    12 -> tApp("Vertical mouse", "ভার্টিক্যাল মাউস")
    13 -> tApp("Click-wave mouse", "ক্লিক-ঢেউ মাউস")
    else -> tApp("Target cursor", "লক্ষ্য-কার্সার")
}

/** Small pictures of the four typing bars: wide and low, slim, moving up, bubble. */
private val TypingIcons = listOf(
    listOf("M3 13h18a1.5 1.5 0 0 1 1.5 1.5v3a1.5 1.5 0 0 1-1.5 1.5H3a1.5 1.5 0 0 1-1.5-1.5v-3A1.5 1.5 0 0 1 3 13z"),
    listOf("M3 15h18v2H3z"),
    listOf("M5 10h14v9H5z", "M12 7V3", "M9.5 5.5L12 3l2.5 2.5"),
    listOf("M12 7a6 6 0 1 0 0 12 6 6 0 0 0 0-12z"),
)

/** Small pictures of the three wheel looks. */
private val WheelIcons = listOf(
    listOf("M12 4a8 8 0 1 0 0 16 8 8 0 0 0 0-16z"),
    listOf("M12 4a8 8 0 1 0 0 16 8 8 0 0 0 0-16z", "M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z", "M12 2v2M12 20v2M2 12h2M20 12h2"),
    listOf("M12 4a8 8 0 1 0 0 16 8 8 0 0 0 0-16z", "M8 12h8", "M9.5 8.5h5", "M9.5 15.5h5"),
)

/** The mouse signs, first the stroke switch, last the two blink looks; choosing one changes the mouse key of the calculator at once. */
@Composable
private fun LabMouseOptions(onChange: (Int) -> Unit, onSolid: (Boolean) -> Unit, onBlink: (Int) -> Unit) {
    val count = MouseIcons.all.size
    val cur = UiSettings.mouseIcon
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val page = with(LocalDensity.current) { 120.dp.toPx().toInt() }
    LabOptionRow(
        { scope.launch { scroll.animateScrollTo((scroll.value - page).coerceAtLeast(0)) } },
        { scope.launch { scroll.animateScrollTo((scroll.value + page).coerceAtMost(scroll.maxValue)) } },
        scroll,
    ) {
        LabStrokeChoice(UiSettings.mouseIconSolid) { onSolid(!UiSettings.mouseIconSolid) }
        LabDivider()
        for (i in 0 until count) LabChoice(i == cur, 34, mouseIconName(i), { onChange(i) }) { MouseGlyph(20.dp, GColors.TextPrimary, 1.8f, index = i) }
        LabDivider()
        // The blink of the mouse key: a ring, or a purple circle behind the sign
        for (i in 0..SettingsSpec.MOUSE_BLINK_MAX) LabChoice(UiSettings.mouseBlink == i, 34, tApp("Blink: ", "ব্লিঙ্ক: ") + mouseBlinkName(i), { onBlink(i) }) {
            if (i == 0) {
                Box(Modifier.size(18.dp).border(1.8.dp, GColors.TextPrimary, CircleShape))
            } else {
                Box(Modifier.size(18.dp).clip(CircleShape).background(Color(0xFF8E5CF0)))
            }
        }
    }
}

/** The touch pad: the stroke switch, the seven designs, the twelve looks, the four typing bars and the three wheels; each change shows at once. */
@Composable
private fun LabPadOptions(onDesign: (Int) -> Unit, onColour: (Int) -> Unit, onStroke: (Boolean) -> Unit, onTyping: (Int) -> Unit, onWheel: (Int) -> Unit) {
    val designs = PadDesignIcons.size
    val curDesign = UiSettings.padDesign.coerceIn(0, designs - 1)
    val curColour = UiSettings.padIndex().coerceIn(0, PAD_PALETTES.size - 1)
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val page = with(LocalDensity.current) { 120.dp.toPx().toInt() }
    LabOptionRow(
        { scope.launch { scroll.animateScrollTo((scroll.value - page).coerceAtLeast(0)) } },
        { scope.launch { scroll.animateScrollTo((scroll.value + page).coerceAtMost(scroll.maxValue)) } },
        scroll,
    ) {
        LabStrokeChoice(!UiSettings.padStroke) { onStroke(!UiSettings.padStroke) }
        LabDivider()
        for (i in 0 until designs) LabChoice(i == curDesign, 27, padDesignName(i), { onDesign(i) }) { SvgIcon(PadDesignIcons[i], 19.dp, GColors.TextPrimary, 1.6f) }
        LabDivider()
        for (i in PAD_PALETTES.indices) {
            val look = PAD_PALETTES[i]
            val on = i == curColour
            val swatch = RoundedCornerShape(8.dp)
            Box(
                Modifier.size(26.dp).clip(swatch).background(look.panelTop)
                    .border(if (on) 2.dp else 1.5.dp, if (on) GColors.Amber else Color.Transparent, swatch).labPress(padColourName(i)) { onColour(i) },
            )
        }
        LabDivider()
        for (i in TypingIcons.indices) LabChoice(UiSettings.padTyping == i, 30, tApp("Typing bar: ", "টাইপিং বার: ") + typingName(i), { onTyping(i) }) { SvgIcon(TypingIcons[i], 19.dp, GColors.TextPrimary, 1.6f) }
        LabDivider()
        for (i in WheelIcons.indices) LabChoice(UiSettings.wheelStyle == i, 30, tApp("Wheel: ", "চাকা: ") + wheelName(i), { onWheel(i) }) { SvgIcon(WheelIcons[i], 19.dp, if (i == 1) GColors.Amber else GColors.TextPrimary, 1.6f) }
    }
}

/**
 * The keyboard lab, full screen. On top: Basic or Scientific, Light or Dark, and the screen colour. Below, the calculator fills the rest of the
 * screen, edge to edge. Touch or drag the answer box, the two rows of small keys or the number keys, or press the arrows floating over them;
 * only that part changes, at once, in the picture and (for the theme that is on) in the calculator itself.
 */
@Composable
internal fun KeyLabDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    var sci by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(UiSettings.shownDark) }
    var sel by remember(sci) { mutableStateOf(readSel(sci)) }
    var tab by remember { mutableStateOf(LabTab.SCREEN) }
    var flash by remember { mutableStateOf(-1) }
    var hint by remember { mutableStateOf<String?>(null) }
    var hintTick by remember { mutableStateOf(0) }
    LaunchedEffect(hintTick) {
        delay(1600)
        hint = null
    }
    // Reset: ask first; after a reset the earlier choices can be brought back for 30 seconds
    var resetAsk by remember { mutableStateOf(false) }
    var undoTo by remember { mutableStateOf<List<Int>?>(null) }
    LaunchedEffect(undoTo) {
        if (undoTo != null) {
            delay(30_000)
            undoTo = null
        }
    }
    var flashTick by remember { mutableStateOf(0) }
    LaunchedEffect(flashTick) {
        delay(600)
        flash = -1
    }
    val counts = intArrayOf(KeyStyles.all.size, BarStyles.all.size, BarStyles.cards.size)
    val stepPx = with(LocalDensity.current) { 56.dp.toPx() }
    val b = if (dark) 3 else 0
    // axis 0 keys, 1 rows, 2 answer
    fun move(axis: Int, d: Int) {
        val n = sel.copyOf()
        n[b + axis] = Math.floorMod(n[b + axis] + d, counts[axis])
        sel = n
        flash = axis
        flashTick++
        UiSettings.saveKeyLab(context, sci, n[b], n[b + 1], n[b + 2], light = !dark, dark = dark)
    }
    // The screen colour is one choice for the whole app: the standard look or one of the skins of the brightness shown
    val skinList = listOf(0) + SKINS.indices.filter { SKINS[it]?.dark == dark }
    val skinPos = skinList.indexOf(UiSettings.skin).coerceAtLeast(0)
    val skin = SKINS.getOrNull(skinList[skinPos])
    fun pickSkin(pos: Int) {
        val next = skinList[pos.coerceIn(0, skinList.size - 1)]
        if (next == 0) UiSettings.setDark(context, dark) else UiSettings.setSkin(context, next)
    }
    val keyStyle = KeyStyles.all[sel[b].coerceIn(0, counts[0] - 1)]
    val rowStyle = BarStyles.all[sel[b + 1].coerceIn(0, counts[1] - 1)]
    val cardStyle = BarStyles.cards[sel[b + 2].coerceIn(0, counts[2] - 1)]
    // Heights (dp) of the three parts of the picture, as the picture lays them out: answer box, two rows of small keys, number keys
    val answerH = if (sci) 112.dp else 160.dp
    val fnH = 77.dp
    val rowsH = 92.dp
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
      androidx.compose.runtime.CompositionLocalProvider(LocalLabHint provides { text: String -> hint = text; hintTick++ }) {
        Column(Modifier.fillMaxSize().background(GColors.Background).systemBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BasicText(
                        tApp("Live keyboard change", "লাইভ কিবোর্ড বদল"),
                        style = labText(18, GColors.TextPrimary, FontWeight.SemiBold).copy(textAlign = TextAlign.Start),
                    )
                    BasicText(
                        tApp("Touch or swipe a part to change it at once", "কোনো অংশে ছুঁন বা টানুন, সাথে সাথে বদলে যাবে"),
                        style = labText(12, GColors.TextSecondary, FontWeight.Normal).copy(textAlign = TextAlign.Start),
                    )
                }
                Box(Modifier.size(34.dp).clip(CircleShape).background(GColors.SurfaceHigh).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                    SvgIcon(Icons.Close, 16.dp, GColors.TextPrimary, 2.2f)
                }
            }
            LabIconRow(sci, dark, tab, { sci = it }, { dark = it }, { tab = it })
            when (tab) {
                LabTab.SCREEN -> LabScreenOptions(dark, skinList, skinPos) { pickSkin(it) }
                LabTab.MOUSE -> LabMouseOptions(
                    { UiSettings.mouseIcon = it; UiSettings.saveMouse(context) },
                    { UiSettings.mouseIconSolid = it; UiSettings.saveMouse(context) },
                    { UiSettings.mouseBlink = it; UiSettings.saveMouse(context) },
                )
                LabTab.PAD -> LabPadOptions(
                    { UiSettings.padDesign = it; UiSettings.saveMouse(context) },
                    { UiSettings.padColor = it; UiSettings.padColorSet = true; UiSettings.saveMouse(context) },
                    { UiSettings.padStroke = it; UiSettings.saveMouse(context) },
                    { UiSettings.padTyping = it; UiSettings.saveMouse(context) },
                    { UiSettings.wheelStyle = it; UiSettings.saveMouse(context) },
                )
            }
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))) {
                KeyLabMock(keyStyle, rowStyle, cardStyle.card, BarPal.of(dark, skin), sci, fill = true)
                @Composable
                fun Part(axis: Int, modifier: Modifier, arrows: Boolean) {
                    Box(modifier.then(if (flash == axis) Modifier.background(GColors.Amber.copy(alpha = 0.12f)) else Modifier)) {
                        LabZoneBox(Modifier.fillMaxSize(), stepPx) { d -> move(axis, d) }
                        if (arrows) {
                            LabArrow("‹", dark, Modifier.align(Alignment.CenterStart)) { move(axis, -1) }
                            LabArrow("›", dark, Modifier.align(Alignment.CenterEnd)) { move(axis, 1) }
                        }
                    }
                }
                if (tab == LabTab.PAD) {
                    Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 50.dp)) {
                        PadPicture(PadForm.values()[UiSettings.padDesign.coerceIn(0, PadForm.PLAIN.ordinal)], 0.5f, PadOptions(drawerOpen = UiSettings.padDesign == PadForm.DRAWER.ordinal))
                    }
                }
                Column(Modifier.fillMaxSize()) {
                    Part(2, Modifier.fillMaxWidth().height(answerH), true)
                    if (sci) Part(0, Modifier.fillMaxWidth().height(fnH), false)
                    Part(1, Modifier.fillMaxWidth().height(rowsH), true)
                    Part(0, Modifier.fillMaxWidth().weight(1f), true)
                }
                // The name of the choice that was held down
                hint?.let { text ->
                    Box(
                        Modifier.align(Alignment.TopCenter).padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).background(GColors.Amber)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) { BasicText(text, maxLines = 1, style = labText(13, Color(0xFF0A0A0A), FontWeight.SemiBold)) }
                }
                // Reset (or Undo after a reset): floating, see-through, at the very bottom of the keyboard
                val glass = Color.White.copy(alpha = 0.16f)
                val undo = undoTo
                if (undo == null) {
                    Box(
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp).size(34.dp).clip(CircleShape).background(glass)
                            .labPress(tApp("Reset", "রিসেট")) { resetAsk = true },
                        contentAlignment = Alignment.Center,
                    ) { SvgIcon(ResetIcon, 16.dp, Color.White, 1.9f) }
                } else {
                    Row(
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp).height(34.dp).clip(RoundedCornerShape(17.dp))
                            .background(GColors.Amber.copy(alpha = 0.30f)).border(1.dp, GColors.Amber.copy(alpha = 0.7f), RoundedCornerShape(17.dp))
                            .labPress(tApp("Undo the reset", "রিসেট আনডু")) { labRestore(undo, context); undoTo = null }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SvgIcon(LabUndoIcon, 15.dp, Color(0xFFFFD68A), 1.9f)
                        BasicText(tApp("Go back to before", "আগের অবস্থায় ফিরুন"), maxLines = 1, style = labText(12, Color(0xFFFFD68A), FontWeight.SemiBold))
                    }
                }
                if (resetAsk) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).pointerInput(Unit) { detectTapGestures { } }, contentAlignment = Alignment.Center) {
                        Column(
                            Modifier.padding(horizontal = 24.dp).clip(RoundedCornerShape(18.dp)).background(GColors.SurfaceHigh)
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BasicText(tApp("Go back to the default?", "ডিফল্টে ফিরবেন?"), style = labText(15, GColors.TextPrimary, FontWeight.SemiBold))
                            BasicText(
                                tApp(
                                    "The mouse icon, touch pad look and its options go back to the default. You can bring them back right after.",
                                    "মাউস আইকন, প্যাড থিম ও লুক আগের ডিফল্ট অবস্থায় যাবে। পরে চাইলে ফিরিয়ে আনতে পারবেন।",
                                ),
                                style = labText(12, GColors.TextSecondary),
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).background(GColors.Surface).clickable { resetAsk = false },
                                    contentAlignment = Alignment.Center,
                                ) { BasicText(tApp("Cancel", "বাতিল"), style = labText(13, GColors.TextPrimary, FontWeight.SemiBold)) }
                                Box(
                                    Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).background(GColors.Amber).clickable {
                                        undoTo = labSnapshot()
                                        labRestore(LabDefaults, context)
                                        resetAsk = false
                                    },
                                    contentAlignment = Alignment.Center,
                                ) { BasicText(tApp("Reset", "রিসেট করুন"), style = labText(13, Color(0xFF0A0A0A), FontWeight.SemiBold)) }
                            }
                        }
                    }
                }
            }
        }
      }
    }
}

/**
 * The key styles in the Settings, live: choose Basic or Scientific and Light or Dark on top, and the one grid shows the keys of that page.
 * Touching a picture turns that style on at once for that page.
 */
@Composable
internal fun KeyStyleLive() {
    val context = LocalContext.current
    var sci by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(UiSettings.shownDark) }
    val chosen = keyStyleOf(sci, dark)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModeThemeSelector(sci, dark, { sci = it }, { dark = it })
        KeyStyles.all.chunked(3).forEachIndexed { r, line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                line.forEachIndexed { c, s ->
                    val idx = r * 3 + c
                    val on = chosen == idx
                    val shape = RoundedCornerShape(12.dp)
                    Column(
                        Modifier.weight(1f).clip(shape).clickable { pickKeyStyle(context, sci, dark, idx) },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        ScaledBox(
                            LAB_W, labH(sci, false),
                            Modifier.fillMaxWidth().aspectRatio(LAB_W / labH(sci, false)).clip(shape).border(if (on) 2.5.dp else 1.dp, if (on) GColors.Amber else Color.Transparent, shape),
                        ) { KeyLabMock(s, BarStyles.all[BarStyles.DEFAULT], AnswerCard.NONE, BarPal.of(dark), sci, showAnswer = false) }
                        BasicText(
                            (if (s.classic) "" else s.code + " · ") + tApp(s.en, s.bn), maxLines = 2, overflow = TextOverflow.Ellipsis,
                            style = labText(11, if (on) GColors.TextPrimary else GColors.TextSecondary, FontWeight.Medium),
                        )
                    }
                }
                repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        BasicText(
            tApp(
                "Touch a picture and it is on at once for the page chosen above. No key changes its place.",
                "একটি ছবিতে ছুঁলেই ওপরে বাছা পেজে সাথে সাথে চালু হয়ে যায়। কোনো কি নিজের জায়গা থেকে সরে না।",
            ),
            style = labText(12, GColors.TextSecondary, FontWeight.Normal).copy(textAlign = TextAlign.Start),
        )
    }
}

/** The button in the Settings that opens the live keyboard change. */
@Composable
internal fun KeyLabButton() {
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp)).background(GColors.Amber).clickable { open = true }.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
        SvgIcon(BasicIcon, 26.dp, GColors.Ink, 1.8f)
        Column {
            BasicText(tApp("Change the keyboard live", "লাইভে কিবোর্ড বদলান"), style = labText(16, GColors.Ink, FontWeight.Bold).copy(textAlign = TextAlign.Start))
            BasicText(tApp("See every change at once", "প্রতিটি বদল সাথে সাথে দেখুন"), style = labText(11, GColors.Ink.copy(alpha = 0.75f), FontWeight.Medium).copy(textAlign = TextAlign.Start))
        }
    }
    if (open) KeyLabDialog { open = false }
}
