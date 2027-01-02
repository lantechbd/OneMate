package com.lantechbd.onemate.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.lantechbd.onemate.engine.NumberWords

// ---------------------------------------------------------------------------------------------
// v0.1.454: the shared parts of the new everyday pages (Clock, Currency, Convert, Weather, Emergency, Torch, Notes, Scan, QR).
// Sizes and colours are those of the approved samples (notes/samples-0.1.454). Rules: white boxes with a soft shadow and no
// outline, choices in drop-down lists, and no empty box: an empty one shows a faint sample value (see [DemoTag]).
// ---------------------------------------------------------------------------------------------

/** The colours of the pages, for the light look and for the dark ones. */
internal object Kc {
    private val light: Boolean get() = WhiteLook.on
    private fun of(day: Long, night: Long): Color = Color(if (light) day else night)
    val ink: Color get() = if (light) Color(0xFF22252B) else GColors.TextPrimary
    val soft: Color get() = of(0xFF5F6368, 0xFFB9BEC7)
    val muted: Color get() = CalInk.muted
    val faint: Color get() = of(0xFF9AA0A8, 0xFF7D838C)
    val line: Color get() = CalInk.line
    val card: Color get() = CalInk.card
    val blue: Color get() = CalInk.accent
    val red: Color get() = CalInk.red
    val green: Color get() = CalInk.green
    val violet: Color get() = CalInk.violet
    val amber: Color get() = of(0xFFE08600, 0xFFFFB74D)
    val teal: Color get() = of(0xFF0E9F8E, 0xFF5ED3C4)
    val pink: Color get() = of(0xFFC2255C, 0xFFF48FB1)
    val blueBg: Color get() = AccentFill
    val blueInk: Color get() = AccentInk
    val greenBg: Color get() = of(0xFFE6F4EA, 0xFF1F3A28)
    val violetBg: Color get() = of(0xFFF1EBFD, 0xFF33284D)
    val amberBg: Color get() = of(0xFFFDF1E0, 0xFF473315)
    val redBg: Color get() = of(0xFFFCE8E6, 0xFF4A2422)
    val tealBg: Color get() = of(0xFFE1F4F1, 0xFF173A36)
    /** The fill of a box inside a card. */
    val field: Color get() = of(0xFFF3F5F8, 0xFF2B2F36)
    val pale: Color get() = of(0xFFF6F8FB, 0xFF272B31)
    val track: Color get() = of(0xFFE3E7ED, 0xFF3A3F47)
    val line2: Color get() = of(0xFFE3E5E9, 0xFF3A3F47)
}

/** Icons that several of the pages use (24 x 24 grid). */
internal object Ki {
    val plus = listOf("M12 5v14M5 12h14")
    val down = listOf("M7 10l5 5 5-5")
    val up = listOf("M7 14l5-5 5 5")
    val right = listOf("M9 6l6 6-6 6")
    val left = listOf("M15 6l-6 6 6 6")
    val tick = listOf("M5 12.5l4.5 4.5L19 7.5")
    val close = listOf("M6 6l12 12M18 6L6 18")
    val search = listOf("M11 4a7 7 0 1 0 .01 0", "M20 20l-4-4")
    val share = listOf("M12 14V4", "M8 7.5L12 3.5l4 4", "M6 11v9h12v-9")
    val copy = listOf("M8 8h11v12H8z", "M5 16V4h11")
    val edit = listOf("M4 20l1-4L16 5l3 3L8 19z")
    val bin = listOf("M5 7h14M10 4h4M7 7l1 13h8l1-13M10 11v5M14 11v5")
    val save = listOf("M12 4v11M7.5 11l4.5 4.5L16.5 11M5 20h14")
    val bell = CalIcons.bell
    val clock = listOf("M12 3a9 9 0 1 0 .01 0", "M12 7v5l3 2")
    val photo = listOf("M4 5h16v14H4z", "M4 16l5-5 4 4 3-3 4 4", "M15.5 8.5h.01")
    val camera = listOf("M4 8h3l2-2.5h6L17 8h3v11H4z", "M12 10.2a3.2 3.2 0 1 0 .01 0")
    val lock = listOf("M6 11h12v9H6z", "M8.5 11V8a3.5 3.5 0 0 1 7 0v3M12 15v2")
    val pin = listOf("M9 4h6l-1 6 3 3H7l3-3z", "M12 13v7")
    val note = listOf("M6 3h8l4 4v14H6z", "M14 3v4h4M9 12h6M9 16h6")
    val text = listOf("M5 6h14M12 6v13M9 19h6")
    val list = listOf("M9 6h11M9 12h11M9 18h11M4.5 6h.01M4.5 12h.01M4.5 18h.01")
    val check = listOf("M4 5h6v6H4z", "M5.5 8l1.2 1.2L9 7", "M13 8h7M4 15h6v5H4zM13 17.5h7")
    val calc = listOf("M6 3h12v18H6z", "M9 6.5h6M9 11h.01M12 11h.01M15 11h.01M9 14h.01M12 14h.01M15 14h.01M9 17h.01M12 17h.01M15 17h.01")
    val cart = listOf("M4 9h16l-2 11H6z", "M8 9l3-5M16 9l-3-5")
    val people = listOf("M9 5a3 3 0 1 0 .01 0", "M3 19c0-4 3-6 6-6s6 2 6 6", "M16 6a3 3 0 0 1 0 6M17.5 13.5c2 .8 3.5 2.5 3.5 5.5")
    val person = listOf("M12 5a3.5 3.5 0 1 0 .01 0M5 20c.5-4 3.5-6 7-6s6.5 2 7 6")
    val phone = listOf("M6 4h3l1.5 4-2 1.5a11 11 0 0 0 6 6l1.5-2 4 1.5v3a2 2 0 0 1-2 2A15 15 0 0 1 4 6a2 2 0 0 1 2-2z")
    val folder = listOf("M3 6h6l2 2h10v11H3z")
    val shield = listOf("M12 3l7 3v5c0 5-3 8-7 10-4-2-7-5-7-10V6z", "M9 12l2 2 4-4")
    val warn = listOf("M12 4l9 16H3z", "M12 10v4M12 17h.01")
    val star = listOf("M12 3.5l2.6 5.4 5.9.8-4.3 4.1 1 5.9L12 16.9 6.8 19.7l1-5.9L3.5 9.7l5.9-.8z")
    val grip = listOf("M9 7h.01M15 7h.01M9 12h.01M15 12h.01M9 17h.01M15 17h.01")
    val history = listOf("M4 12a8 8 0 1 0 2.5-5.8L4 8.5", "M4 4v4.5h4.5M12 8v4.5l3 2")
    val repeat = listOf("M4 11a8 8 0 0 1 14-4l2 2M20 4v5h-5", "M20 13a8 8 0 0 1-14 4l-2-2M4 20v-5h5")
    val sound = listOf("M5 10v4h3l4 4V6l-4 4z", "M16 9.5a4 4 0 0 1 0 5")
    val mic = listOf("M12 3a3 3 0 0 0-3 3v5a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3z", "M6 11a6 6 0 0 0 12 0M12 17v4")
    val calendar = listOf("M4 6h16v14H4z", "M4 10h16M8 3v4M16 3v4M8 14h.01M12 14h.01M16 14h.01M8 17h.01M12 17h.01")
    val swap = listOf("M8 4v16M8 20l-3.5-3.5M8 20l3.5-3.5", "M16 20V4M16 4l-3.5 3.5M16 4l3.5 3.5")
    val sort = listOf("M7 5v14M4 16l3 3 3-3M13 6h7M13 12h5M13 18h3")
    val grid = listOf("M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z")
    val eye = listOf("M2 12c3-5 6-7 10-7s7 2 10 7c-3 5-6 7-10 7s-7-2-10-7z", "M12 9a3 3 0 1 0 .01 0")
    val web = listOf("M12 3a9 9 0 1 0 .01 0M3 12h18M12 3c3 3 3.5 6 3.5 9s-.5 6-3.5 9c-3-3-3.5-6-3.5-9s.5-6 3.5-9z")
    val place = listOf("M12 21c-4-5-7-8-7-11a7 7 0 0 1 14 0c0 3-3 6-7 11z", "M12 7.5a2.5 2.5 0 1 0 .01 0")
    val print = listOf("M7 9V4h10v5M7 17H4v-7h16v7h-3", "M7 14h10v6H7z")
    val wallet = listOf("M4 8h15v11H4z", "M4 8l12-4v4", "M9.5 11v5M7 13.5h5M15 13.5h1.5")
    val sliders = listOf("M4 7h9M17 7h3M4 17h3M11 17h9", "M15 5a2 2 0 1 0 .01 0M9 15a2 2 0 1 0 .01 0")
}

/** Bangla digits when Bangla is shown. */
internal fun dg(s: String, bn: Boolean = calBn): String = if (bn) s.map { if (it in '0'..'9') '০' + (it - '0') else it }.joinToString("") else s
internal fun dg(n: Int, bn: Boolean = calBn): String = dg(n.toString(), bn)

/** English digits out of a typed text that may hold Bangla ones. */
internal fun en(s: String): String = s.map { if (it in '০'..'৯') '0' + (it - '০') else it }.joinToString("")

/** One text of a page. [line] is the height of a line in sp, 0 for the height of the font. */
@Composable
internal fun Tx(
    text: String, size: Double = 14.0, weight: Int = 400, color: Color = Kc.ink, modifier: Modifier = Modifier, line: Double = 0.0,
    align: TextAlign = TextAlign.Start, lines: Int = Int.MAX_VALUE, strike: Boolean = false, spacing: Double = 0.0, steady: Boolean = false,
) {
    BasicText(text, modifier = modifier, style = txStyle(size, weight, color, line, align, strike, spacing, steady), maxLines = lines, overflow = if (lines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis)
}

internal fun txStyle(size: Double, weight: Int = 400, color: Color = Kc.ink, line: Double = 0.0, align: TextAlign = TextAlign.Start, strike: Boolean = false, spacing: Double = 0.0, steady: Boolean = false): TextStyle = TextStyle(
    color = color, fontSize = size.sp, fontWeight = when (weight) { 500 -> FontWeight.Medium; 600 -> FontWeight.SemiBold; 700 -> FontWeight.Bold; else -> FontWeight.Normal }, fontFamily = InterFamily,
    textAlign = align, lineHeight = if (line > 0.0) line.sp else TextUnit.Unspecified, textDecoration = if (strike) TextDecoration.LineThrough else null, letterSpacing = if (spacing != 0.0) spacing.sp else TextUnit.Unspecified,
    // Digits of the same width, so a running time does not shake
    fontFeatureSettings = if (steady) "tnum" else null,
)

/** A piece of a text with its own size; see [Mix]. */
internal class Bit(val text: String, val size: Double, val weight: Int = 400, val ink: Color? = null)

/** Pieces of different size on one line, standing on the same base line ("সকাল" small and "৭:৩০" large). */
@Composable
internal fun Mix(vararg bits: Bit, modifier: Modifier = Modifier, line: Double = 0.0, align: TextAlign = TextAlign.Start, ink: Color = Kc.ink, steady: Boolean = false) {
    BasicText(
        androidx.compose.ui.text.buildAnnotatedString {
            bits.filter { it.text.isNotEmpty() }.forEach { b ->
                pushStyle(androidx.compose.ui.text.SpanStyle(color = b.ink ?: ink, fontSize = b.size.sp, fontWeight = when (b.weight) { 500 -> FontWeight.Medium; 600 -> FontWeight.SemiBold; 700 -> FontWeight.Bold; else -> FontWeight.Normal }))
                append(b.text)
                pop()
            }
        },
        modifier = modifier, style = txStyle(bits.maxOf { it.size }, 400, ink, line, align, steady = steady), maxLines = 1, softWrap = false,
    )
}

/** White with a soft shadow in the light look, plain filled in the others. */
internal fun Modifier.kBox(round: Int, fill: Color? = null): Modifier = kShape(RoundedCornerShape(round.dp), fill)
internal fun Modifier.kShape(shape: Shape, fill: Color? = null): Modifier = (if (WhiteLook.on) this.whiteSoft(shape) else this).clip(shape).background(fill ?: Kc.card)

/** The faint look of a sample value and of a result that was worked out from it. */
internal fun Modifier.faint(on: Boolean): Modifier = if (on) this.alpha(0.42f) else this

/** The small word that marks a sample value. */
@Composable
internal fun DemoTag(modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(7.dp)).background(if (WhiteLook.on) Color(0xFFEAF0FB) else Kc.field).padding(horizontal = 7.dp, vertical = 2.dp)) { Tx(t("Demo", "ডেমো"), 11.0, 600, Kc.blue, lines = 1) }
}

/**
 * v0.1.454 (samples A1 to A3): the language of this page only. It names the language it changes to: "বাংলা" while English is
 * shown and "Eng" while Bangla is shown.
 */
@Composable
internal fun LangButton(modifier: Modifier = Modifier) {
    Box(
        modifier.padding(start = 6.dp, end = 4.dp).size(width = 52.dp, height = 30.dp).clip(RoundedCornerShape(15.dp)).background(Kc.blueBg).clickable { UiSettings.pageLang = !UiSettings.shownBangla },
        contentAlignment = Alignment.Center,
    ) { Tx(if (UiSettings.shownBangla) "Eng" else "বাংলা", 13.0, 600, Kc.blueInk, lines = 1) }
}

/**
 * A whole page: the header, then one scrolling column. [scroll] = false for a page that scrolls by itself (a long list, the camera).
 * A scrolling page can be downloaded as a picture or PDF from its three-dot menu, unless [export] is false.
 */
@Composable
internal fun KPage(
    title: String, onBack: () -> Unit, onSearch: (() -> Unit)? = null, more: List<HeaderAction> = emptyList(), help: String? = null, scroll: Boolean = true, export: Boolean = true,
    header: (@Composable () -> Unit)? = null, bottom: (@Composable () -> Unit)? = null, over: (@Composable BoxScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit,
) {
    // The header of the app is 4 dp higher than the one of the samples; its empty foot is made that much shorter
    val head: @Composable ((() -> Unit)?) -> Unit = { onExport -> if (header != null) header() else ToolHeader(title, onBack, help, onSearch = onSearch, onExport = onExport, refIcon = false, onPages = { PageChooser.show() }, menu = true, more = more, foot = 4) }
    Box(Modifier.fillMaxSize()) {
        if (scroll) {
            val page = rememberChromePage()
            ChromePageHost(page, title, rootModifier = Modifier.imePadding().mouseRoom(), header = { onExport -> head(if (export) onExport else null) }) {
                Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page).padding(bottom = 24.dp), content = content)
                bottom?.invoke()
            }
        } else Box(Modifier.fillMaxSize().background(GColors.Background).pointerInput(Unit) { /* the page covers the calculator: touches stop here */ }) {
            Column(Modifier.fillMaxSize().imePadding().padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
                head(null)
                Column(Modifier.weight(1f).fillMaxWidth(), content = content)
                bottom?.invoke()
            }
        }
        over?.invoke(this)
    }
}

/** The parts of one page that open over each other; the language of the page stays while they change. */
internal class KNav(start: String) {
    private var stack by mutableStateOf(listOf(start))
    internal var lang: Boolean? = null
    val at: String get() = stack.last()
    val depth: Int get() = stack.size
    private fun keep() { lang = UiSettings.pageLang }
    fun go(part: String) { keep(); stack = stack + part }
    fun swap(part: String) { keep(); stack = stack.dropLast(1) + part }
    fun back(): Boolean { if (stack.size == 1) return false; keep(); stack = stack.dropLast(1); return true }
}

/** [parts] = the parts a shortcut may open at once (v0.1.455); Back then leaves the page, as the user came straight to that part. */
@Composable
internal fun rememberKNav(start: String, parts: Set<String> = emptySet()): KNav {
    val nav = remember { KNav(if (parts.isEmpty()) start else ToolPick.take()?.takeIf { it in parts } ?: start) }
    PagePart(nav.at)
    // The header of the part that closes forgets the language of the page; it is put back here
    LaunchedEffect(nav.at, nav.depth) { nav.lang?.let { UiSettings.pageLang = it } }
    DisposableEffect(Unit) { onDispose { UiSettings.pageLang = null } }
    BackHandler(enabled = nav.depth > 1) { nav.back() }
    return nav
}

@Composable
internal fun Gap(h: Double) { Spacer(Modifier.height(h.dp)) }

/** A white card; [gap] is the room under it. */
@Composable
internal fun KCard(modifier: Modifier = Modifier, h: Double = 14.0, v: Double = 14.0, gap: Double = 12.0, round: Int = 18, fill: Color? = null, onClick: (() -> Unit)? = null, centre: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().padding(bottom = gap.dp).kBox(round, fill).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = h.dp, vertical = v.dp),
        horizontalAlignment = if (centre) Alignment.CenterHorizontally else Alignment.Start, content = content,
    )
}

@Composable
internal fun KLine() { Box(Modifier.fillMaxWidth().height(1.dp).background(Kc.line)) }

/** The grey heading over a card, with an optional word at the right end. */
@Composable
internal fun KHead(text: String, right: String = "", rightInk: Color = Kc.blue, icon: List<String>? = null, top: Double = 4.0, onRight: (() -> Unit)? = null, extra: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = top.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { SvgIcon(icon, 14.dp, Kc.muted, 2f); Spacer(Modifier.width(6.dp)) }
        Tx(text, 13.0, 600, Kc.muted, Modifier.weight(1f), lines = 1)
        if (right.isNotEmpty()) Tx(right, 13.0, 600, rightInk, if (onRight != null) Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onRight) else Modifier, lines = 1)
        extra?.invoke()
    }
}

/** A wide button: soft blue, or white with [white]. */
@Composable
internal fun KBtn(
    text: String, modifier: Modifier = Modifier, icon: List<String>? = null, white: Boolean = false, height: Int = 50, size: Double = 15.5, round: Int = 16, ink: Color? = null, fill: Color? = null,
    after: List<String>? = null, on: Boolean = true, weight: Int = 600, onClick: () -> Unit,
) {
    val c = ink ?: if (white) Kc.ink else Kc.blueInk
    val shape = RoundedCornerShape(round.dp)
    Row(
        modifier.height(height.dp).then(if (white && WhiteLook.on) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(fill ?: if (white) Kc.card else Kc.blueBg)
            .then(if (on) Modifier.clickable(onClick = onClick) else Modifier.alpha(0.5f)).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) SvgIcon(icon, (size + 3).dp, c, 2f)
        if (text.isNotEmpty()) Tx(text, size, weight, c, Modifier.weight(1f, fill = false), lines = 1)
        if (after != null) SvgIcon(after, 16.dp, c, 2.3f)
    }
}

/** Two things side by side with the same width. */
@Composable
internal fun KTwo(gap: Double = 12.0, space: Double = 9.0, a: @Composable RowScope.(Modifier) -> Unit, b: @Composable RowScope.(Modifier) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = gap.dp), horizontalArrangement = Arrangement.spacedBy(space.dp)) { a(Modifier.weight(1f)); b(Modifier.weight(1f)) }
}

/** The small soft blue word at the end of a line. */
@Composable
internal fun KPill(text: String, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Kc.blueBg).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp)) { Tx(text, 13.0, 600, Kc.blueInk, line = 20.0, lines = 1) }
}

@Composable
internal fun KTag(text: String, ink: Color, fill: Color) { Box(Modifier.clip(RoundedCornerShape(8.dp)).background(fill).padding(horizontal = 8.dp, vertical = 2.dp)) { Tx(text, 11.5, 600, ink, line = 18.0, lines = 1) } }

/** An icon on a tinted square. */
@Composable
internal fun KIconBox(icon: List<String>, ink: Color, fill: Color, size: Int = 38, round: Int = 12) {
    Box(Modifier.size(size.dp).clip(RoundedCornerShape(round.dp)).background(fill), contentAlignment = Alignment.Center) { SvgIcon(icon, (size * 0.53f).dp, ink, 1.9f) }
}

/** A line of a card: something at the left, a name with a smaller line under it, something at the right end. */
@Composable
internal fun KRow(
    title: String, sub: String = "", icon: List<String>? = null, ink: Color = Kc.blue, line: Boolean = true, pad: Double = 9.5, gap: Double = 12.0, weight: Int = 500, size: Double = 14.5,
    lead: (@Composable () -> Unit)? = null, onClick: (() -> Unit)? = null, right: (@Composable () -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth()) {
        if (line) KLine()
        Row(
            Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = pad.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap.dp),
        ) {
            if (lead != null) lead() else if (icon != null) SvgIcon(icon, 21.dp, ink, 1.8f)
            Column(Modifier.weight(1f)) {
                Tx(title, size, weight, line = 20.0, lines = 2)
                if (sub.isNotEmpty()) Tx(sub, 12.0, color = Kc.muted, line = 16.0, lines = 3)
            }
            if (right != null) right() else if (onClick != null) SvgIcon(Ki.right, 16.dp, Kc.faint, 2.2f)
        }
    }
}

/** The blue word and the small arrow at the right end of a line that can be changed. */
@Composable
internal fun KValue(value: String, demo: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Tx(value, 13.5, 600, Kc.blue, Modifier.widthIn(max = 170.dp).faint(demo), lines = 1)
        if (demo) DemoTag()
        SvgIcon(Ki.right, 15.dp, Kc.faint, 2.2f)
    }
}

/** A line that opens a drop-down list of its choices. */
@Composable
internal fun KPickRow(title: String, opts: List<Opt>, at: Int, icon: List<String>? = null, sub: String = "", ink: Color = Kc.blue, line: Boolean = true, pad: Double = 11.0, gap: Double = 11.0, value: String? = null, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        KRow(title, sub, icon, ink, line, pad, gap, onClick = { open = true }) { KValue(value ?: opts.getOrNull(at)?.name ?: "") }
        Box(Modifier.align(Alignment.BottomEnd)) { KSheet(open, { open = false }, 250.dp) { KOptions(opts, at) { open = false; onPick(it) } } }
    }
}

/** A line with a switch. */
@Composable
internal fun KSwitchRow(title: String, sub: String = "", on: Boolean, line: Boolean = true, icon: List<String>? = null, ink: Color = Kc.blue, onChange: (Boolean) -> Unit) {
    KRow(title, sub, icon, ink, line, pad = 10.0, onClick = { onChange(!on) }) { SettingSwitch(on) }
}

/** The blue-line tabs at the top of a page. */
@Composable
internal fun KTabs(names: List<String>, at: Int, onPick: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(Kc.line2))
        Row(Modifier.fillMaxWidth()) {
            names.forEachIndexed { i, n ->
                val on = i == at
                Column(Modifier.weight(1f).clickable { onPick(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Tx(n, 14.0, if (on) 600 else 500, if (on) Kc.blue else Kc.soft, Modifier.padding(vertical = 9.dp), lines = 1)
                    Box(Modifier.fillMaxWidth().height(2.5.dp).background(if (on) (if (WhiteLook.on) Color(0xFF4D8DF7) else Kc.blue) else Color.Transparent))
                }
            }
        }
    }
}

/** A row of chips that can be pushed sideways. */
internal class KChip(val name: String, val icon: List<String>? = null, val ink: Color? = null, val dot: Color? = null)

@Composable
internal fun KChips(chips: List<KChip>, at: Int, gap: Double = 13.0, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = gap.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        chips.forEachIndexed { i, c ->
            val on = i == at
            Row(
                Modifier.height(35.dp).kBox(12, if (on) Kc.blueBg else null).clickable { onPick(i) }.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (c.dot != null) Box(Modifier.size(8.dp).clip(CircleShape).background(c.dot))
                if (c.icon != null) SvgIcon(c.icon, 15.dp, c.ink ?: Kc.muted, 2f)
                Tx(c.name, 13.0, if (on) 600 else 500, if (on) Kc.blueInk else Kc.ink, lines = 1)
            }
        }
    }
}

/** A white tile: an icon, a word and a smaller line. */
@Composable
internal fun KTile(name: String, icon: List<String>, ink: Color, modifier: Modifier = Modifier, sub: String = "", size: Double = 13.5, weight: Int = 600, icons: Int = 26, top: Double = 14.0, end: Double = 12.0, round: Int = 18, onClick: () -> Unit) {
    Column(modifier.kBox(round).clickable(onClick = onClick).padding(start = 4.dp, end = 4.dp, top = top.dp, bottom = end.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        SvgIcon(icon, icons.dp, ink, 1.8f)
        Gap(8.0)
        Tx(name, size, weight, line = size * 1.4, align = TextAlign.Center, lines = 1)
        if (sub.isNotEmpty()) Tx(sub, 11.5, color = Kc.muted, line = 16.0, align = TextAlign.Center, lines = 1)
    }
}

/** Tiles in rows of [n] with the same width. */
@Composable
internal fun KGrid(count: Int, n: Int, space: Double = 9.0, gap: Double = 12.0, cell: @Composable RowScope.(Int, Modifier) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = gap.dp), verticalArrangement = Arrangement.spacedBy(space.dp)) {
        (0 until count).chunked(n).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(space.dp)) {
                row.forEach { cell(it, Modifier.weight(1f)) }
                repeat(n - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
internal fun KBar(part: Float, ink: Color = Kc.blue, height: Int = 5, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape((height / 2f + 0.5f).dp)
    Box(modifier.fillMaxWidth().height(height.dp).clip(shape).background(Kc.track)) {
        if (part > 0f) Box(Modifier.fillMaxWidth(part.coerceIn(0.01f, 1f)).height(height.dp).clip(shape).background(ink))
    }
}

/** A name, its value and a line to push; [part] and the answer go from 0 to 1. */
@Composable
internal fun KSlider(name: String, value: String, part: Float, gap: Double = 12.0, on: Boolean = true, onPart: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = gap.dp).then(if (on) Modifier else Modifier.alpha(0.4f))) {
        if (name.isNotEmpty() || value.isNotEmpty()) Row(Modifier.fillMaxWidth()) {
            Tx(name, 13.5, 500, modifier = Modifier.weight(1f), lines = 1)
            Tx(value, 13.5, 600, Kc.blue, lines = 1)
        }
        KTrack(part, on, onPart)
    }
}

@Composable
internal fun KTrack(part: Float, on: Boolean = true, onPart: (Float) -> Unit) {
    val now by rememberUpdatedState(onPart)
    var wide by remember { mutableStateOf(1f) }
    androidx.compose.foundation.layout.BoxWithConstraints(
        Modifier.fillMaxWidth().height(22.dp).then(
            if (!on) Modifier else Modifier.pointerInput(Unit) { detectTapGestures { now((it.x / size.width).coerceIn(0f, 1f)) } }
                .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> change.consume(); now((change.position.x / size.width).coerceIn(0f, 1f)) } },
        ),
        contentAlignment = Alignment.CenterStart,
    ) {
        wide = maxWidth.value
        val p = part.coerceIn(0f, 1f)
        Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Kc.track))
        Box(Modifier.width((wide * p).dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Kc.blue))
        Box(Modifier.offset(x = (wide * p - 10f).coerceIn(0f, maxOf(0f, wide - 20f)).dp).size(20.dp).shadow(3.dp, CircleShape).clip(CircleShape).background(Color.White))
    }
}

/** Minus, a number, plus. */
@Composable
internal fun KStep(value: String, onLess: () -> Unit, onMore: () -> Unit) {
    Row(Modifier.height(32.dp).clip(RoundedCornerShape(11.dp)).background(Kc.field), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 32.dp, height = 32.dp).clickable(onClick = onLess), contentAlignment = Alignment.Center) { Tx("−", 17.0, 600, Kc.blue) }
        Tx(value, 14.0, 600, modifier = Modifier.widthIn(min = 20.dp), align = TextAlign.Center, lines = 1)
        Box(Modifier.size(width = 32.dp, height = 32.dp).clickable(onClick = onMore), contentAlignment = Alignment.Center) { Tx("+", 17.0, 600, Kc.blue) }
    }
}

/** A few words side by side in one box, the chosen one lit. */
@Composable
internal fun KSegment(names: List<String>, at: Int, inner: Boolean = false, gap: Double = 0.0, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = gap.dp).then(if (inner) Modifier.clip(RoundedCornerShape(13.dp)).background(Kc.field) else Modifier.kBox(14)).padding(4.dp)) {
        names.forEachIndexed { i, n ->
            val on = i == at
            val shape = RoundedCornerShape(if (inner) 10.dp else 11.dp)
            Box(
                Modifier.weight(1f).height(if (inner) 34.dp else 36.dp).then(if (on && inner && WhiteLook.on) Modifier.whiteSoft(shape) else Modifier).clip(shape)
                    .background(if (on) (if (inner) Kc.card else Kc.blueBg) else Color.Transparent).clickable { onPick(i) },
                contentAlignment = Alignment.Center,
            ) { Tx(n, 13.5, if (on) 600 else 500, if (on) (if (inner) Kc.blue else Kc.blueInk) else Kc.soft, lines = 1) }
        }
    }
}

/** The round button over the lower right corner of a page. */
@Composable
internal fun KFab(icon: List<String> = Ki.plus, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(modifier.size(54.dp).shadow(7.dp, shape, clip = false).clip(shape).background(Kc.blueBg).clickable(onClick = onClick), contentAlignment = Alignment.Center) { SvgIcon(icon, 26.dp, Kc.blueInk, 2.4f) }
}

/** A tick box. */
@Composable
internal fun KTick(on: Boolean, size: Int = 19, round: Int = 6, onClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(round.dp)
    Box(
        Modifier.size(size.dp).then(if (on) Modifier.clip(shape).background(Kc.blue) else Modifier.clip(shape).background(if (WhiteLook.on) Color(0xFFC3C8D0) else Kc.muted).padding(1.6.dp).clip(RoundedCornerShape((round - 1).dp)).background(Kc.card))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { if (on) SvgIcon(Ki.tick, (size * 0.66f).dp, Color.White, 4f) }
}

// ---- drop-down lists ----

/** One line of a drop-down list; [head] starts a new part of the list with a grey heading. */
internal class Opt(val name: String, val sub: String = "", val icon: List<String>? = null, val ink: Color? = null, val right: String = "", val head: String = "")

/** Puts a list under its box, on the side where the box is, and keeps it off the edges; flips above when there is no room. */
private class MenuSpot(private val gap: Int, private val edge: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val left = anchorBounds.left + anchorBounds.width / 2 <= windowSize.width / 2
        val x = (if (left) anchorBounds.left else anchorBounds.right - popupContentSize.width).coerceIn(edge, maxOf(edge, windowSize.width - popupContentSize.width - edge))
        var y = anchorBounds.bottom + gap
        if (y + popupContentSize.height > windowSize.height) y = anchorBounds.top - gap - popupContentSize.height
        if (y < 0) y = maxOf(0, windowSize.height - popupContentSize.height - gap)
        return IntOffset(x, y)
    }
}

/** A white sheet that opens under the thing it stands in; shown while [open]. [hug] = as wide as its longest line, only for plain lists. */
@Composable
internal fun KSheet(open: Boolean, onClose: () -> Unit, width: Dp? = null, pad: Int = 6, hug: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    if (!open) return
    val density = LocalDensity.current
    val gap = with(density) { 8.dp.roundToPx() }
    val edge = with(density) { 14.dp.roundToPx() }
    val shape = RoundedCornerShape(18.dp)
    AppPopup(popupPositionProvider = remember(gap) { MenuSpot(gap, edge) }, onDismissRequest = onClose, properties = PopupProperties(focusable = true)) { CompositionLocalProvider(LocalDensity provides density) {
        Column(
            Modifier.then(if (width != null) Modifier.width(width) else if (hug) Modifier.widthIn(min = 150.dp, max = 332.dp).width(IntrinsicSize.Max) else Modifier.widthIn(min = 150.dp, max = 332.dp)).heightIn(max = 680.dp).shadow(16.dp, shape, clip = false).clip(shape)
                .background(if (WhiteLook.on) Color(0xFFFFFFFE) else GColors.SurfaceHigh).verticalScroll(rememberScrollState()).padding(pad.dp),
            content = content,
        )
    } }
}

/** The whole screen without the bars of the phone, for the night clock and the light of the screen. [bright] 0 to 1, null = as the phone is set. */
@Composable
internal fun KFull(onClose: () -> Unit, back: Color, bright: Float? = null, content: @Composable BoxScope.() -> Unit) {
    val density = LocalDensity.current
    AppDialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        val window = (view.parent as? DialogWindowProvider)?.window
        DisposableEffect(window) {
            if (window != null) {
                window.setLayout(android.view.WindowManager.LayoutParams.MATCH_PARENT, android.view.WindowManager.LayoutParams.MATCH_PARENT)
                window.setDimAmount(0f)
                androidx.core.view.WindowInsetsControllerCompat(window, view).apply {
                    hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                    systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            }
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = false }
        }
        LaunchedEffect(window, bright) { window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = bright?.coerceIn(0.01f, 1f) ?: android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE } } }
        CompositionLocalProvider(LocalDensity provides density) { Box(Modifier.fillMaxSize().background(back), content = content) }
    }
}

/** The lines of a drop-down list. */
@Composable
internal fun ColumnScope.KOptions(opts: List<Opt>, at: Int, columns: Int = 1, onPick: (Int) -> Unit) {
    var i = 0
    while (i < opts.size) {
        if (opts[i].head.isNotEmpty()) Tx(opts[i].head, 11.5, 600, Kc.muted, Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 3.dp), lines = 1)
        val row = ArrayList<Int>()
        do { row.add(i); i++ } while (row.size < columns && i < opts.size && opts[i].head.isEmpty())
        Row(Modifier.fillMaxWidth()) {
            row.forEach { k -> KOption(opts[k], k == at, Modifier.weight(1f), columns > 1) { onPick(k) } }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun KOption(o: Opt, on: Boolean, modifier: Modifier, small: Boolean, onClick: () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(12.dp)).background(if (on) Kc.blueBg else Color.Transparent).clickable(onClick = onClick).padding(horizontal = if (small) 9.dp else 10.dp, vertical = if (o.sub.isEmpty()) 10.5.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (small) 10.dp else 12.dp),
    ) {
        if (o.icon != null) SvgIcon(o.icon, if (small) 20.dp else 21.dp, if (on) Kc.blueInk else o.ink ?: Kc.soft, 1.8f)
        Column(Modifier.weight(1f)) {
            Tx(o.name, if (small) 14.0 else 14.5, if (on) 600 else 500, if (on) Kc.blueInk else Kc.ink, line = 20.0, lines = 1)
            if (o.sub.isNotEmpty()) Tx(o.sub, 11.5, color = Kc.muted, line = 15.0, lines = 1)
        }
        if (o.right.isNotEmpty()) Tx(o.right, 14.0, 600, if (on) Kc.blueInk else Kc.ink, lines = 1)
        if (on) SvgIcon(Ki.tick, if (small) 15.dp else 17.dp, Kc.blueInk, 2.4f) else if (o.right.isNotEmpty()) Spacer(Modifier.width(17.dp))
    }
}

/** The closed box of a drop-down list: a small name, the chosen word and an arrow. [inner] = it stands inside a card. */
@Composable
internal fun KDropBox(name: String, value: String, icon: List<String>?, modifier: Modifier = Modifier, open: Boolean = false, inner: Boolean = false, size: Double = 14.5, tight: Boolean = false, onClick: () -> Unit) {
    val fill = if (open) Kc.blueBg else if (inner) Kc.field else Kc.card
    val shape = RoundedCornerShape(if (inner) 14.dp else 16.dp)
    Row(
        modifier.height(if (inner) 54.dp else 58.dp).then(if (inner || !WhiteLook.on) Modifier else Modifier.whiteSoft(shape)).clip(shape).background(fill).clickable(onClick = onClick).padding(start = if (tight) 11.dp else 13.dp, end = if (tight) 8.dp else 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (tight) 7.dp else 10.dp),
    ) {
        if (icon != null) SvgIcon(icon, 21.dp, if (open) Kc.blueInk else Kc.blue, 1.6f)
        Column(Modifier.weight(1f)) {
            Tx(name, 11.0, 500, Kc.muted, line = 15.0, lines = 1)
            Tx(value, size, 600, if (open) Kc.blueInk else Kc.ink, line = 22.0, lines = 1)
        }
        SvgIcon(if (open) Ki.up else Ki.down, 17.dp, if (open) Kc.blueInk else Kc.muted, 2.3f)
    }
}

/** A drop-down list with its box. [width] null = as wide as its words. */
@Composable
internal fun KDrop(
    name: String, opts: List<Opt>, at: Int, modifier: Modifier = Modifier, icon: List<String>? = null, inner: Boolean = false, size: Double = 14.5, width: Dp? = null, columns: Int = 1,
    value: String? = null, tight: Boolean = false, note: String = "", onPick: (Int) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        KDropBox(name, value ?: opts.getOrNull(at)?.name ?: "", icon, Modifier.fillMaxWidth(), open, inner, size, tight) { open = true }
        KSheet(open, { open = false }, width, hug = width == null) {
            KOptions(opts, at, columns) { open = false; onPick(it) }
            if (note.isNotEmpty()) Box(Modifier.fillMaxWidth().padding(4.dp).clip(RoundedCornerShape(12.dp)).background(Kc.pale).padding(horizontal = 12.dp, vertical = 9.dp)) { Tx(note, 12.5, color = Kc.soft, line = 18.0) }
        }
    }
}

internal fun opts(vararg names: String): List<Opt> = names.map { Opt(it) }

// ---- boxes to type in ----

/**
 * A box to type in: its name above, the typed value under it. While nothing is typed the box shows [demo] faintly with the
 * word Demo, so the page never looks dead; the first letter typed takes its place. Numbers use the keypad of the app.
 */
@Composable
internal fun KField(
    name: String, value: String, demo: String, modifier: Modifier = Modifier, keyboard: KeyboardType = KeyboardType.Text, secret: Boolean = false, tall: Boolean = false, white: Boolean = false,
    unit: String = "", tag: Boolean = true, size: Double = 15.0, right: (@Composable () -> Unit)? = null, onChange: (String) -> Unit,
) {
    val pad = rememberNumberPad()
    val number = keyboard == KeyboardType.Decimal || keyboard == KeyboardType.Number
    NumberPadHost(pad, number, value, onChange, allowDot = keyboard == KeyboardType.Decimal)
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = !tall, readOnly = number, keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        textStyle = txStyle(size, 600, line = 23.0), cursorBrush = SolidColor(Kc.blue),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = modifier.numberPadFocus(pad, number).then(if (white) Modifier.kBox(14) else Modifier.clip(RoundedCornerShape(14.dp)).background(Kc.field)),
        decorationBox = { inner ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    if (name.isNotEmpty()) {
                        // Where small buttons stand at the end, the word Demo goes up beside the name, so the sample is seen in full
                        if (value.isEmpty() && demo.isNotEmpty() && tag && right != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Tx(name, 11.0, 500, Kc.muted, line = 15.0, lines = 1); Tx(t("Demo", "ডেমো"), 10.5, 600, Kc.blue, line = 15.0, lines = 1) }
                        else Tx(name, 11.0, 500, Kc.muted, line = 15.0, lines = 1)
                    }
                    Box(Modifier.fillMaxWidth().heightIn(min = if (tall) 46.dp else 23.dp)) {
                        if (value.isEmpty()) Tx(demo, size, 600, Kc.ink, Modifier.faint(true), line = 23.0, lines = if (tall) 3 else 1)
                        inner()
                    }
                }
                if (value.isEmpty() && demo.isNotEmpty() && tag && (right == null || name.isEmpty())) DemoTag()
                if (unit.isNotEmpty()) Tx(unit, 13.5, 500, Kc.muted, lines = 1)
                right?.invoke()
            }
        },
    )
}

/**
 * A small white box with a number that is typed with the keypad of the app; the answer holds English digits and at most one point.
 * While it is empty [demo] stands there faintly. [lead] is a small picture before the number, [tail] a word or sign after it.
 */
@Composable
internal fun KNum(value: String, demo: String, modifier: Modifier = Modifier, tail: String = "", lead: (@Composable () -> Unit)? = null, dot: Boolean = true, max: Int = 14, height: Int = 38, size: Double = 15.0, onChange: (String) -> Unit) {
    val pad = rememberNumberPad()
    val put: (String) -> Unit = { v -> var seen = false; onChange(en(v).filter { c -> c.isDigit() || (c == '.' && dot && !seen).also { if (it) seen = true } }.take(max)) }
    NumberPadHost(pad, true, value, put, allowDot = dot)
    BasicTextField(
        value = value, onValueChange = put, singleLine = true, readOnly = true, textStyle = txStyle(size, 600), cursorBrush = SolidColor(Color.Transparent), modifier = modifier.numberPadFocus(pad, true),
        decorationBox = { inner ->
            Row(
                Modifier.height(height.dp).then(if (pad.focused) Modifier.clip(RoundedCornerShape(12.dp)).background(Kc.blueBg) else Modifier.kBox(12)).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                lead?.invoke()
                // The box of the system holds the plain digits; what is seen is written by the page: commas, and Bangla digits in Bangla
                Box(contentAlignment = Alignment.CenterEnd) {
                    Box(Modifier.size(1.dp).alpha(0f)) { inner() }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Tx(NumberWords.group(value.ifEmpty { demo }, calBn) + tail, size, 600, if (pad.focused) Kc.blueInk else Kc.ink, Modifier.faint(value.isEmpty()), lines = 1)
                        if (pad.focused) Box(Modifier.padding(start = 2.dp).size(width = 2.dp, height = (size + 4).dp).background(Kc.blue))
                    }
                }
                if (value.isEmpty() && !pad.focused && demo != "0") DemoTag()
            }
        },
    )
}

/** The size of letters at which [text] fits in [room] (dp): [top] or smaller. */
internal fun fit(text: String, top: Double, room: Double): Double {
    val wide = text.sumOf { c -> if (c.isDigit() || c in '০'..'৯') 0.62 else if (c in ".,:' ") 0.28 else 0.62 }
    return if (wide * top <= room) top else (room / wide).coerceAtLeast(11.0)
}

/** The keys of a number page: digits, delete, CE, AC and one large blue key. [onKey] gets "0".."9", ".", "<", "CE" or "AC". */
@Composable
internal fun KKeys(word: String, icon: List<String>, onBig: () -> Unit, onKey: (String) -> Unit) {
    val view = LocalView.current
    val key: @Composable (Modifier, String) -> Unit = { m, k ->
        val grey = k == "<" || k == "CE" || k == "AC"
        val round = RoundedCornerShape(14.dp)
        Box(
            m.height(46.dp).then(if (WhiteLook.on) Modifier.whiteSoft(round) else Modifier).clip(round).background(if (grey) (if (WhiteLook.on) Color(0xFFE4E6EA) else Kc.field) else Kc.card)
                .clickable { view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP); onKey(k) },
            contentAlignment = Alignment.Center,
        ) { if (k == "<") SvgIcon(listOf("M9 5h12v14H9l-6-7z", "M12 9.5l5 5M17 9.5l-5 5"), 22.dp, Kc.red, 1.9f) else Tx(k, if (grey) 15.0 else 22.0, if (grey) 600 else 400, if (grey) Kc.red else Kc.ink, lines = 1) }
    }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val one = (maxWidth - 24.dp) / 4
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (row in listOf("7 8 9 <", "4 5 6 CE")) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.split(' ').forEach { key(Modifier.width(one), it) } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { for (row in listOf("1 2 3", "0 . AC")) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.split(' ').forEach { key(Modifier.width(one), it) } } }
                Column(
                    Modifier.size(width = one, height = 100.dp).then(if (WhiteLook.on) Modifier.whiteSoft(RoundedCornerShape(14.dp)) else Modifier).clip(RoundedCornerShape(14.dp)).background(Kc.blueBg)
                        .clickable { view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP); onBig() },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                ) { SvgIcon(icon, 22.dp, Kc.blueInk, 2f); Tx(word, 13.0, 600, Kc.blueInk, lines = 1) }
            }
        }
    }
}

/** What a key does to a typed number. */
internal fun typed(now: String, key: String, max: Int = 12): String = when (key) {
    "<" -> now.dropLast(1)
    "CE", "AC" -> ""
    "." -> if ('.' in now) now else now.ifEmpty { "0" } + "."
    else -> if (now == "0") key else if (now.count { it.isDigit() } >= max) now else now + key
}

/** Small chips of the same width in one row. */
@Composable
internal fun KPicks(names: List<String>, at: Int, gap: Double = 12.0, size: Double = 13.5, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = gap.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        names.forEachIndexed { i, n ->
            val on = i == at
            Box(Modifier.weight(1f).height(34.dp).then(if (on) Modifier.clip(RoundedCornerShape(11.dp)).background(Kc.blueBg) else Modifier.kBox(11)).clickable { onPick(i) }, contentAlignment = Alignment.Center) { Tx(n, size, if (on) 600 else 500, if (on) Kc.blueInk else Kc.ink, lines = 1) }
        }
    }
}

/** The round button between two rows of a card. */
@Composable
internal fun KTurn(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.size(38.dp).shadow(3.dp, CircleShape, clip = false).clip(CircleShape).background(Kc.blueBg).clickable(onClick = onClick), contentAlignment = Alignment.Center) { SvgIcon(listOf("M8 4v15M4 15l4 4 4-4", "M16 20V5M12 9l4-4 4 4"), 20.dp, Kc.blueInk, 2f) }
}

/** The round white search box. */
@Composable
internal fun KSearch(value: String, hint: String, gap: Double = 12.0, top: Double = 2.0, right: (@Composable () -> Unit)? = null, focus: FocusRequester? = null, onChange: (String) -> Unit) {
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = true, textStyle = txStyle(14.0, 500), cursorBrush = SolidColor(Kc.blue),
        modifier = Modifier.fillMaxWidth().padding(top = top.dp, bottom = gap.dp).then(if (focus != null) Modifier.focusRequester(focus) else Modifier).height(46.dp).kBox(23),
        decorationBox = { inner ->
            Row(Modifier.fillMaxSize().padding(start = 14.dp, end = if (right != null) 6.dp else 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SvgIcon(Ki.search, 18.dp, if (value.isEmpty()) Kc.muted else Kc.blue, 1.8f)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { if (value.isEmpty()) Tx(hint, 14.0, color = Kc.muted, lines = 1); inner() }
                if (value.isNotEmpty()) Box(Modifier.size(30.dp).clip(CircleShape).clickable { onChange("") }, contentAlignment = Alignment.Center) { SvgIcon(Ki.close, 16.dp, Kc.muted, 2.2f) }
                right?.invoke()
            }
        },
    )
}

/** A small icon that can be pressed. */
@Composable
internal fun KIcon(icon: List<String>, ink: Color = Kc.ink, size: Int = 20, box: Int = 34, width: Float = 1.9f, onClick: () -> Unit) {
    Box(Modifier.size(box.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) { SvgIcon(icon, size.dp, ink, width) }
}

/** A quiet line in the middle. */
@Composable
internal fun KNote(text: String, icon: List<String>? = null, ink: Color = Kc.green, top: Double = 2.0, gap: Double = 4.0) {
    Row(Modifier.fillMaxWidth().padding(top = top.dp, bottom = gap.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) SvgIcon(icon, 16.dp, ink, 1.9f)
        Tx(text, 12.5, color = Kc.muted, line = 18.0, align = TextAlign.Center, modifier = Modifier.weight(1f, fill = false))
    }
}

/** Asks one thing in the middle of the screen. */
@Composable
internal fun KAsk(title: String, text: String, yes: String, danger: Boolean = false, onClose: () -> Unit, onYes: () -> Unit) {
    CalDialog(onClose) {
        Tx(title, 17.0, 600)
        if (text.isNotEmpty()) Tx(text, 14.0, color = Kc.muted, line = 20.0)
        KTwo(gap = 0.0, a = { KBtn(t("Cancel", "বাতিল"), it, white = true, height = 44, size = 14.5, onClick = onClose) },
            b = { KBtn(yes, it, height = 44, size = 14.5, ink = if (danger) Kc.red else null, fill = if (danger) Kc.redBg else null) { onClose(); onYes() } })
    }
}

/** One question with a box for words. */
@Composable
internal fun KAskText(title: String, start: String, demo: String, name: String = "", keyboard: KeyboardType = KeyboardType.Text, max: Int = 60, onClose: () -> Unit, onDone: (String) -> Unit) {
    var text by remember { mutableStateOf(start) }
    CalDialog(onClose) {
        Tx(title, 17.0, 600)
        KField(name, text, demo, Modifier.fillMaxWidth(), keyboard) { text = it.take(max) }
        KTwo(gap = 0.0, a = { KBtn(t("Cancel", "বাতিল"), it, white = true, height = 44, size = 14.5, onClick = onClose) },
            b = { KBtn(t("Done", "ঠিক আছে"), it, height = 44, size = 14.5) { if (text.isNotBlank()) { onClose(); onDone(text.trim()) } } })
    }
}
