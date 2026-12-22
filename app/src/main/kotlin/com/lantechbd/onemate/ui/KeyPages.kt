package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.calc.HistoryLine
import com.lantechbd.onemate.calc.NumberHint
import com.lantechbd.onemate.calc.NumberHints
import com.lantechbd.onemate.engine.UnitExpr

// v0.1.231: the Convert page has its "from" and "to" units back, in one long box under the answer box, so a plain number
// is converted at once (1, in -> mm, gives 25.4 mm). The keyboard is a big number pad with the signs and a row of unit keys;
// the letters a-z are on a second face of the pad ("abc"). The answer box is smaller and the keys are bigger.
// v0.1.230: the Convert page is made new. What is typed and the result are shown in the answer box (with the words
// Basic, Convert, Scientific on top), the result comes while typing, and the page has a small keyboard of its own
// (signs, 0-9, a-z), so the phone's keyboard is not used. There are no unit boxes: the units are written in the line,
// and the result can be seen in other units with one tap.
// v0.1.228: the twelve small Basic keys are two sideways pages: Basic, and Convert.
// The pages go round, and the page marks are drawn by the calculator screen, the same dots as the Scientific pages.

/** Where the twelve small keys are and which page they show, read by the calculator screen to draw the page marks. */
internal object BasicPagesUi {
    const val COUNT = 2
    var page by mutableStateOf(0)
    var bounds by mutableStateOf<Rect?>(null)
}

/** State of the Convert page; it lives here so a page turn does not lose what was typed. */
/** v0.1.240: one blink of the Convert page: the term (or -1), whether it is the result's turn, and whether the result follows. */
internal data class ConvHint(val serial: Int, val at: Long, val term: Int, val result: Boolean, val thenResult: Boolean)

internal object ConvUi {
    /** The typed line. New letters go to its end. */
    var text by mutableStateOf("")

    /** The unit a plain number counts in, and the unit the result is shown in. */
    var from by mutableStateOf(UnitExpr.Sel("Length", "in"))
    var to by mutableStateOf(UnitExpr.Sel("Length", "mm"))

    /** The pad shows the letters instead of the numbers. */
    var letters by mutableStateOf(false)

    /** The next letter is a capital. */
    var caps by mutableStateOf(false)

    /** What was wrong when "=" was pressed; cleared by the next key. */
    var problem by mutableStateOf<String?>(null)

    /** The last line that could be read, shown pale while the line is not complete. */
    var lastGood by mutableStateOf<UnitExpr.Total?>(null)

    /** Which list of units is open: 0 none, 1 for "from", 2 for "to". */
    var pick by mutableStateOf(0)

    /** Counts the asks for the Basic page (the word "Basic", a move to the right); the pager turns back when it changes. */
    var basicAsks by mutableStateOf(0)

    /** Counts the asks for the Convert page (the word "Convert", a move to the left over the Basic number keys). */
    var convertAsks by mutableStateOf(0)

    /** v0.1.279.1: the next ask for Basic or Convert moves the small pager at once (a turning page covers the change). */
    var snap = false

    /** Convert was asked for from Scientific: the Basic keypad opens on its Convert page. */
    var wantConvert = false

    /** Double tap on the empty place: standard layout and size; when the one-hand keyboard was on Convert, Convert stays shown (v0.1.242). */
    fun resetKeys(context: android.content.Context) {
        if (oneHand) { wantConvert = true; oneHand = false }
        UiSettings.resetAll(context)
    }

    /** True while the Convert page is the shown page: the calculator screen shows the Convert box and keyboard. */
    var active by mutableStateOf(false)

    /** v0.1.241: opens the list of modes (set by the calculator screen); used by the menu key of the Convert page. */
    var openModes: (() -> Unit)? = null

    /** v0.1.243: the six field tiles (Electrical, Electronics, ...) float over the answer box while this is true. */
    var fields by mutableStateOf(false)

    /** Opens the page of a field by its catalog key ("elec", "elcn", "mech", "civil", "med", "agri"); set by the calculator screen. */
    var openMode: ((String) -> Unit)? = null

    /** v0.1.241: the one-hand keyboard shows the Convert page, not the Basic one. */
    var oneHand by mutableStateOf(false)

    /** v0.1.240: the blinking hint of the Convert line (a number, then the result), like the one of the Basic page. */
    var hint by mutableStateOf<ConvHint?>(null)
    private var hintSerial = 0

    /** Notes the user wrote for the terms of the typed line, by the number of the term (0 = the first). */
    val notes = androidx.compose.runtime.mutableStateMapOf<Int, String>()

    /** The term whose note box is open (shown by the calculator screen), or null. */
    var noteFor by mutableStateOf<Int?>(null)

    /** The line text that was last converted with "=", and the id of the history line made for it. */
    var loggedText: String? = null
    var loggedId by mutableStateOf<Long?>(null)

    /** A converted line is on its way to the history: its id is taken when it arrives; [wantMenu] opens its save box then. */
    var pendingLog = false
    var wantMenu = false

    private val signs = Regex(" [+−×÷] ")

    /** The terms of the typed line (the pieces between the signs); the last one may be empty. */
    fun terms(): List<String> = text.split(signs)

    /** Starts a blink: term [term] (-1 for none) or the result; [thenResult] lets the result follow the number. */
    fun startHint(term: Int, result: Boolean, thenResult: Boolean) {
        hintSerial++
        hint = ConvHint(hintSerial, android.os.SystemClock.uptimeMillis(), term, result, thenResult)
    }

    /** Saves (or removes, when blank) the note of term [i]; the blink moves on to the result. */
    fun saveNote(i: Int, note: String) {
        if (note.isBlank()) notes.remove(i) else notes[i] = note.trim()
        noteFor = null
        val h = hint
        if (h != null && !h.result && h.thenResult) startHint(-1, true, false)
    }

    /** Drops the notes of terms that are no longer in the line. */
    private fun trimNotes() {
        val n = terms().size
        notes.keys.filter { it >= n }.forEach { notes.remove(it) }
    }

    fun type(piece: String) {
        problem = null
        text += piece
    }

    /** A sign between two terms, with one space on each side. */
    fun sign(c: Char) {
        problem = null
        val before = text.trimEnd()
        text = before + " " + c + " "
        // The number written before the sign blinks, so a note can be added (not after another sign, nor on an empty line)
        if (before.isNotEmpty() && before.last() !in "+−×÷" && before.any { it.isDigit() }) startHint(terms().size - 2, false, false)
    }

    fun back() {
        problem = null
        val t = text
        if (t.isEmpty()) return
        // A sign goes away together with its spaces
        text = if (t.length >= 3 && t.endsWith(" ") && t[t.length - 2] in "+−×÷" && t[t.length - 3] == ' ') t.dropLast(3) else t.dropLast(1)
        trimNotes()
    }

    /** CE: takes away the last piece of the line (a number, a unit or a sign), the one just written. */
    fun clearEntry() {
        problem = null
        val t = text.trimEnd()
        val i = t.lastIndexOf(' ')
        text = if (i < 0) "" else t.substring(0, i + 1)
        trimNotes()
    }

    /** AC: clears the whole line and what was shown for it. */
    fun clearAll() {
        problem = null
        text = ""
        lastGood = null
        notes.clear()
        hint = null
        noteFor = null
        loggedText = null
        loggedId = null
    }

    /** Writes a unit after the number at the end of the line. */
    fun unit(name: String) {
        problem = null
        val t = text.trimEnd()
        text = if (t.isEmpty()) name else "$t $name"
    }

    /** Puts a chosen unit in the box [side] (0 = from, 1 = to); a unit of another kind of measure gives the other box a unit of that kind. */
    fun choose(side: Int, group: String, unit: String) {
        val chosen = UnitExpr.Sel(group, unit)
        val other = if (side == 0) to else from
        val partner = if (other.group == group) other else UnitExpr.Sel(group, UnitExpr.partnerOf(group, unit))
        if (side == 0) { from = chosen; to = partner } else { to = chosen; from = partner }
    }

    fun swap() {
        val a = from
        from = if (to.unit == UnitExpr.FT_IN) to.copy(unit = "ft") else to
        to = a
    }

    /** The unit to show [total] in: the "to" unit, or a fitting one when the line was written in another kind of measure. */
    fun target(total: UnitExpr.Total): UnitExpr.Sel? = if (total.group == to.group) to else UnitExpr.choices(total, null).firstOrNull()
}

/** The twelve small keys with their pages. */
@Composable
@Suppress("UNUSED_PARAMETER")
internal fun FnGrid(faces: FaceSize, onAction: (CalcAction) -> Unit, onMemory: () -> Unit, tools: KeyTools, state: CalcState?) {
    val n = BasicPagesUi.COUNT
    // The pager has a huge page count and starts in the middle, so it can be turned either way without an end
    // v0.1.236: opens on the Convert page when it was asked for from Scientific (no flash of the Basic page)
    val start = remember { (Int.MAX_VALUE / 2).let { it - it % n + (if (ConvUi.wantConvert) 1 else 0) } }
    val pager = rememberPagerState(initialPage = start, pageCount = { Int.MAX_VALUE })
    // v0.1.236: the first value is set at once; later changes are followed as state, not on a chance recomposition
    remember { ConvUi.active = start % n == 1; ConvUi.wantConvert = false; true }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage % n == 1 }.collect { ConvUi.active = it }
    }
    LaunchedEffect(pager) {
        snapshotFlow { pager.currentPage % n }.collect { BasicPagesUi.page = it }
    }
    DisposableEffect(Unit) { onDispose { BasicPagesUi.bounds = null; ConvUi.active = false } }
    // A tap on the word "Basic" in the Convert box turns the page back, the same way a swipe does
    val seen = remember { intArrayOf(ConvUi.basicAsks) }
    LaunchedEffect(ConvUi.basicAsks) {
        if (ConvUi.basicAsks != seen[0]) {
            seen[0] = ConvUi.basicAsks
            // v0.1.231.1: always the Basic page itself (the nearest page whose number divides by the count), never
            // "one page back": a second tap while the page was moving went one more page back, to Convert again
            val now = pager.currentPage
            val basic = now - now % n
            if (ConvUi.snap) { ConvUi.snap = false; pager.scrollToPage(basic) } else pager.animateScrollToPage(basic)
            // If the move was cut short the page is put in its place, so no half page stays on the screen
            if (pager.currentPage != basic || pager.currentPageOffsetFraction != 0f) pager.scrollToPage(basic)
        }
    }
    val seenConvert = remember { intArrayOf(ConvUi.convertAsks) }
    LaunchedEffect(ConvUi.convertAsks) {
        if (ConvUi.convertAsks != seenConvert[0]) {
            seenConvert[0] = ConvUi.convertAsks
            val now = pager.currentPage
            val convert = now - now % n + 1
            if (ConvUi.snap) { ConvUi.snap = false; pager.scrollToPage(convert) } else pager.animateScrollToPage(convert)
            if (pager.currentPage != convert || pager.currentPageOffsetFraction != 0f) pager.scrollToPage(convert)
        }
    }
    Box(
        Modifier.fillMaxWidth().onGloballyPositioned {
            BasicPagesUi.bounds = it.boundsInRoot()
        },
    ) {
        // v0.1.236: a move over these small keys no longer turns the page (the big keys below do that)
        HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth(), pageSpacing = 8.dp, userScrollEnabled = false) { p ->
            when (p % n) {
                0 -> FnBasicPage(faces, onAction, onMemory, tools)
                else -> ConvTop()
            }
        }
    }
}

private fun problemText(e: UnitExpr.Read.Err): String = when (e.code) {
    UnitExpr.Code.EMPTY -> t("Write a number or a sum first", "আগে সংখ্যা বা যোগ লিখুন")
    UnitExpr.Code.UNKNOWN_UNIT -> t("Unknown unit: ${e.a}", "অচেনা একক: ${e.a}")
    UnitExpr.Code.CANNOT_READ -> t("Cannot read: ${e.a}", "পড়তে পারছি না: ${e.a}")
    UnitExpr.Code.DIV0 -> t("Divide by zero", "শূন্য দিয়ে ভাগ করা যায় না")
    UnitExpr.Code.MIXED -> t("Cannot add ${e.a} and ${e.b}", "${e.a} আর ${e.b} যোগ করা যায় না")
    UnitExpr.Code.NO_ADD -> t("These units cannot be added", "এই এককগুলো যোগ করা যায় না")
    UnitExpr.Code.TIMES -> t("Multiply or divide by a plain number only", "গুণ বা ভাগ শুধু সাধারণ সংখ্যা দিয়ে")
    UnitExpr.Code.NEED_RATES -> t("Open the Currency tool once to load the rates", "রেট আনতে একবার মুদ্রা টুল খুলুন")
    UnitExpr.Code.MATH -> t("Math error", "গণনায় ভুল")
}

private val ConvGap = 8.dp
private val PadKeyHeight = 64.dp
private val LetterKeyHeight = 50.dp
private val ConvKeyShape = RoundedCornerShape(22.dp)
// v0.1.362: the simple light look gives the unit keys the same corners as the other small keys
private val UnitKeyShape: Shape get() = if (WhiteLook.on) RoundedCornerShape(6.dp) else RoundedCornerShape(4.5.dp)

/** The face of one key of the Convert keyboard; its place and size come from [modifier]. */
@Composable
private fun ConvKeyBox(
    modifier: Modifier, label: String, ink: Color = GColors.TextPrimary, fill: Color = KeyStyles.pillFill(KeyStyles.basic),
    size: Int = 26, icon: List<String>? = null, shape: Shape = ConvKeyShape, onClick: () -> Unit,
) {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier.then(if (WhiteLook.on) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (pressed) GColors.SurfaceHigh else fill)
            .clickable(interactionSource = interaction, indication = null) { keyTap(view); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        // v0.1.376 (sample E52): simple light look: thinner lines, Medium words and a small open arrow after a unit name
        // v0.1.385 (sample E98.1): in the light look the four squares and the swap arrows match the Basic page keys
        if (icon != null && WhiteLook.on && icon === MenuIcon) SvgIcon(LightGridIcon, 20.dp, ink, 1.5f)
        else if (icon != null && WhiteLook.on && icon === SwapIcon) SvgIcon(icon, 22.dp, ink, 1.4f)
        else if (icon != null) SvgIcon(icon, 24.dp, ink, if (WhiteLook.on) 1.4f else 2f)
        else if (WhiteLook.on && label.endsWith(" ▾")) BasicText(
            buildAnnotatedString {
                append(label.removeSuffix(" ▾"))
                withStyle(SpanStyle(fontSize = (size * 0.5f).sp)) { append("  ▾") }
            },
            // v0.1.385: the words use the font of the Basic keys (they were drawn in the system font, which looked heavier)
            style = TextStyle(color = ink, fontSize = size.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily), maxLines = 1,
        )
        else BasicText(label, style = TextStyle(color = ink, fontSize = size.sp, fontWeight = if (WhiteLook.on) FontWeight.Medium else FontWeight.SemiBold, fontFamily = if (WhiteLook.on) InterFamily else null), maxLines = 1)
    }
}

/** One key in a row of keys of the same width. */
@Composable
private fun RowScope.ConvKey(
    label: String, height: Dp = PadKeyHeight, ink: Color = GColors.TextPrimary, fill: Color = KeyStyles.pillFill(KeyStyles.basic),
    size: Int = 26, icon: List<String>? = null, shape: Shape = ConvKeyShape, onClick: () -> Unit,
) = ConvKeyBox(Modifier.weight(1f).height(height), label, ink, fill, size, icon, shape, onClick)

private val SwapIcon = listOf("M4 8h15l-4-4", "M20 16H5l4 4")
private val ShiftIcon = listOf("M12 4l-7 8h4v7h6v-7h4z")
private val BackIcon = listOf("M9 5h11v14H9l-6-7z", "M13 10l4 4", "M17 10l-4 4")

/** The unit keys of a kind of measure. Length has a fixed row, the biggest unit first; other kinds show the chosen units, then the everyday ones. */
private fun quickUnits(from: UnitExpr.Sel, to: UnitExpr.Sel): List<String> {
    if (from.group == "Length") return listOf("m", "ft", "in", "cm", "mm", "mil")
    val order = ArrayList<String>()
    order.add(from.unit)
    if (to.group == from.group) order.add(to.unit)
    order.addAll(UnitExpr.unitsOf(from.group))
    return order.filter { it != UnitExpr.FT_IN }.distinct().take(6)
}

/**
 * v0.1.236: the Convert page takes the place of the twelve small Basic keys, in the same three low rows.
 * v0.1.241: the top row is four keys of their own (menu, "from" unit, swap, "to" unit, no words); the unit row holds six
 * units and the fraction line. [rowH] is the height of a row (smaller on the one-hand keyboard); [mirror] puts the last
 * row in the order of the left hand.
 */
@Composable
internal fun ConvTop(rowH: Dp = 38.dp, mirror: Boolean = false) {
    val fill = KeyStyles.pillFill(KeyStyles.basic)
    val red = if (UiSettings.shownDark) Color(0xFFFF7A6E) else Color(0xFFD43D3D)
    // v0.1.286: half of the earlier corner rounding (13 dp, and 9 dp on the unit row)
    val soft = RoundedCornerShape(if (WhiteLook.on) 6.dp else 6.5.dp)
    val unitInk = GColors.TextPrimary
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            // The menu key opens the same list of modes as the four squares in the top bar
            // v0.1.295.1 (sample round 6, chosen by the owner): the two corner keys are solid black with an amber sign,
            // in the dark and in the light theme
            // v0.1.297: the left one opens the chooser of pages, the right one the home menu (as the home button of the top bar)
            ConvKeyBoxW(Modifier.weight(1f).height(rowH), "", if (WhiteLook.on) WhiteLook.SoftInk else GColors.Amber, if (WhiteLook.on) WhiteLook.Num else Color.Black, 15, MenuIcon, soft) { PageChooser.show() }
            ConvKeyBoxW(Modifier.weight(2f).height(rowH), ConvUi.from.unit + " ▾", convTone('b').second, convTone('b').first, 16, null, soft) { ConvUi.pick = 1 }
            ConvKeyBoxW(Modifier.weight(1f).height(rowH), "", convTone('c').second, convTone('c').first, 15, SwapIcon, soft) { ConvUi.swap() }
            ConvKeyBoxW(Modifier.weight(2f).height(rowH), ConvUi.to.unit + " ▾", convTone('g').second, convTone('g').first, 16, null, soft) { ConvUi.pick = 2 }
            // v0.1.243: the same four squares, over the "/" key; it floats the field tiles (only the fields) over the answer box
            val lit = ConvUi.fields
            // v0.1.297: it does not float the field tiles any more; it opens the home menu
            ConvKeyBoxW(Modifier.weight(1f).height(rowH), "", if (WhiteLook.on) WhiteLook.SoftInk else GColors.Amber, if (WhiteLook.on) WhiteLook.Num else Color.Black, 15, MenuIcon, soft) { if (lit) ConvUi.fields = false; ConvUi.openModes?.invoke() }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (rowH < 38.dp) 5.dp else 7.dp)) {
            val small = if (rowH < 38.dp) 13 else 15
            val unitTones = "btgosm"
            for ((ui, u) in quickUnits(ConvUi.from, ConvUi.to).withIndex()) {
                val tone = convTone(unitTones[ui % unitTones.length])
                ConvKey(u, height = rowH, ink = tone.second, fill = tone.first, size = small, shape = UnitKeyShape) { ConvUi.unit(u) }
            }
            ConvKey("/", height = rowH, ink = convTone('p').second, fill = convTone('p').first, size = 18, shape = UnitKeyShape) { ConvUi.type("/") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!mirror) {
                ConvKey("AC", height = rowH, ink = convRedInk(), fill = ConvAcFill, size = 16, shape = soft) { ConvUi.clearAll() }
                ConvKey("abc", height = rowH, ink = convTone('v').second, fill = convTone('v').first, size = 15, shape = soft) { ConvUi.letters = true }
                ConvKey("CE", height = rowH, ink = convTone(if (WhiteLook.on) 'e' else 'c').second, fill = convTone(if (WhiteLook.on) 'e' else 'c').first, size = 16, shape = soft) { ConvUi.clearEntry() }
                ConvKey("", height = rowH, ink = convRedInk(), fill = ConvBackFill, icon = BackIcon, shape = soft) { ConvUi.back() }
            } else {
                ConvKey("", height = rowH, ink = convRedInk(), fill = ConvBackFill, icon = BackIcon, shape = soft) { ConvUi.back() }
                ConvKey("CE", height = rowH, ink = convTone(if (WhiteLook.on) 'e' else 'c').second, fill = convTone(if (WhiteLook.on) 'e' else 'c').first, size = 16, shape = soft) { ConvUi.clearEntry() }
                ConvKey("abc", height = rowH, ink = convTone('v').second, fill = convTone('v').first, size = 15, shape = soft) { ConvUi.letters = true }
                ConvKey("AC", height = rowH, ink = convRedInk(), fill = ConvAcFill, size = 16, shape = soft) { ConvUi.clearAll() }
            }
        }
    }
}

/**
 * v0.1.286: colour of one Convert key group (fill, ink): solid keys with white ink, the same in the dark and the light
 * theme, so the Convert page is told from Basic at a glance. Groups: b blue, g green, t teal, v violet, o lime,
 * m magenta, s sand, c cyan, p the fraction line (deep orange).
 */
private fun convTone(g: Char): Pair<Color, Color> {
    // v0.1.362: the simple light look has white keys; the unit and swap signs are the amber-brown of the Basic signs, abc and CE are dark
    if (WhiteLook.on) return if (g == 'v' || g == 'e') WhiteLook.Num to WhiteLook.SoftInk else WhiteLook.Num to WhiteLook.SignInk
    val fill = when (g) {
        'b' -> Color(0xFF2F6FE0)
        'g' -> Color(0xFF1E9E58)
        't' -> Color(0xFF0E9E94)
        'v' -> Color(0xFF6D45D1)
        'o' -> Color(0xFF6E9A12)
        'm' -> Color(0xFFC03FB6)
        's' -> Color(0xFFB78A1E)
        'c' -> Color(0xFF0E8FB0)
        else -> Color(0xFFE8641B)
    }
    return fill to Color.White
}

/** v0.1.282: the solid keys of the bottom row: AC (red) and backspace (violet), white ink. */
private val ConvAcFill: Color get() = if (WhiteLook.on) WhiteLook.Num else Color(0xFFD93F3F)
private val ConvBackFill: Color get() = if (WhiteLook.on) WhiteLook.Num else Color(0xFF7C5CE0)

/** The sign on the AC and backspace keys: red on a white key, white on the solid ones. */
private fun convRedInk(): Color = if (WhiteLook.on) WhiteLook.Red else Color.White

private val MenuIcon = listOf("M4 4h6v6H4z", "M14 4h6v6h-6z", "M4 14h6v6H4z", "M14 14h6v6h-6z")
/** The four squares of the light look: smaller squares with round corners and a wider gap, like the Basic page key (v0.1.385). */
private val LightGridIcon = listOf(
    "M4.2 5.2a1 1 0 0 1 1-1h3.7a1 1 0 0 1 1 1v3.7a1 1 0 0 1-1 1H5.2a1 1 0 0 1-1-1z",
    "M14.1 5.2a1 1 0 0 1 1-1h3.7a1 1 0 0 1 1 1v3.7a1 1 0 0 1-1 1h-3.7a1 1 0 0 1-1-1z",
    "M4.2 15.1a1 1 0 0 1 1-1h3.7a1 1 0 0 1 1 1v3.7a1 1 0 0 1-1 1H5.2a1 1 0 0 1-1-1z",
    "M14.1 15.1a1 1 0 0 1 1-1h3.7a1 1 0 0 1 1 1v3.7a1 1 0 0 1-1 1h-3.7a1 1 0 0 1-1-1z",
)

/** A key of the Convert page whose width comes from [modifier] (a weight in a row). */
@Composable
private fun ConvKeyBoxW(modifier: Modifier, label: String, ink: Color, fill: Color, size: Int, icon: List<String>?, shape: Shape, onClick: () -> Unit) =
    ConvKeyBox(modifier, label, ink, fill, size, icon, shape, onClick)

/** "=" on the Convert page: reads the line and puts the result in the answer box (and a line in the history). */
internal fun convertNow(context: android.content.Context, onAction: (CalcAction) -> Unit) {
    val rates = readCache(context)
    when (val r = UnitExpr.read(ConvUi.text, rates, ConvUi.from)) {
        is UnitExpr.Read.Err -> ConvUi.problem = problemText(r)
        is UnitExpr.Read.Ok -> {
            val total = r.total
            val shown = UnitExpr.show(total, ConvUi.target(total), rates)
            if (shown == null) ConvUi.problem = t("Math error", "গণনায় ভুল")
            else if (ConvUi.pendingLog || (ConvUi.loggedId != null && ConvUi.loggedText == ConvUi.text)) {
                // v0.1.261.1: the same line is already in the history; a second "=" must not write it again
                ConvUi.problem = null
            } else {
                ConvUi.problem = null
                val tool = if (total.group == UnitExpr.CURRENCY) "currency" else "convert"
                // A plain number is written with its "from" unit in the history line
                val line = if (ConvUi.text.any { it.isLetter() }) total.expr else total.expr + " " + ConvUi.from.unit
                ConvUi.loggedText = ConvUi.text
                ConvUi.loggedId = null
                ConvUi.pendingLog = true
                onAction(CalcAction.Seq(listOf(CalcAction.LogLine(tool, line + " = " + shown.text), CalcAction.LoadExpression(shown.load))))
                // The last number blinks first (when it has no note yet), then the result; a tap on the result asks to save it
                val last = ConvUi.terms().lastIndex
                val needsNote = ConvUi.terms().lastOrNull().orEmpty().any { it.isDigit() } && ConvUi.notes[last].isNullOrEmpty()
                if (needsNote) ConvUi.startHint(last, false, true) else ConvUi.startHint(-1, true, false)
            }
        }
    }
}

/**
 * v0.1.236: on the Convert page the Basic number keys write into the Convert line, not into the calculator. Digits, the
 * point and the four signs are written there, "=" converts; any other action is left out.
 */
internal fun convAction(context: android.content.Context, onAction: (CalcAction) -> Unit): (CalcAction) -> Unit = { a ->
    when (a) {
        is CalcAction.Digit -> ConvUi.type(a.digit.toString())
        is CalcAction.Dot -> ConvUi.type(".")
        is CalcAction.Operator -> ConvUi.sign(a.symbol)
        is CalcAction.Equals -> convertNow(context, onAction)
        else -> Unit
    }
}

/** The letters a-z of the Convert page (the "abc" key of its small keys), in the place of the Basic number keys. */
@Composable
internal fun ConvKeys(onAction: (CalcAction) -> Unit, modifier: Modifier = Modifier) {
    val gap = Arrangement.spacedBy(ConvGap)
    val soft = GColors.Surface
    val amber = GColors.AmberText
    fun letter(c: Char) {
        ConvUi.type(if (ConvUi.caps) c.uppercaseChar().toString() else c.toString())
        ConvUi.caps = false
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = gap) {
        for (row in listOf("abcdef", "ghijkl", "mnopqr", "stuvwx")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
                for (c in row) ConvKey(if (ConvUi.caps) c.uppercaseChar().toString() else c.toString(), height = LetterKeyHeight, size = 22) { letter(c) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
            for (c in "yz") ConvKey(if (ConvUi.caps) c.uppercaseChar().toString() else c.toString(), height = LetterKeyHeight, size = 22) { letter(c) }
            ConvKey("", height = LetterKeyHeight, ink = if (ConvUi.caps) amber else GColors.TextSecondary, fill = soft, icon = ShiftIcon) { ConvUi.caps = !ConvUi.caps }
            ConvKey(t("space", "স্পেস"), height = LetterKeyHeight, ink = GColors.TextSecondary, fill = soft, size = 12) { ConvUi.type(" ") }
            ConvKey("", height = LetterKeyHeight, ink = GColors.TextSecondary, fill = soft, icon = BackIcon) { ConvUi.back() }
            ConvKey("123", height = LetterKeyHeight, ink = amber, fill = soft, size = 16) { ConvUi.letters = false; ConvUi.caps = false }
        }
    }
}

/**
 * The answer box of the Convert page, drawn over the calculator's own box: the typed line, and the result in the "to"
 * unit (it follows the typing). The three words that change the page float over it, drawn by the calculator screen.
 */
@Composable
internal fun ConvertDisplay(
    modifier: Modifier = Modifier,
    lines: List<HistoryLine> = emptyList(),
    lineNames: Map<Long, String> = emptyMap(),
    onAction: (CalcAction) -> Unit = {},
    onSaveLine: (HistoryLine) -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val rates = remember { readCache(context) }
    val text = ConvUi.text
    val from = ConvUi.from
    val read = remember(text, rates, from) { UnitExpr.read(text, rates, from) }
    val good = (read as? UnitExpr.Read.Ok)?.total
    SideEffect {
        if (good != null) ConvUi.lastGood = good else if (text.isBlank()) ConvUi.lastGood = null
        // A line written in another kind of measure moves the two unit boxes to that kind
        val g = good?.group
        if (good != null && g != null && g != ConvUi.to.group && good.written.isNotEmpty()) {
            val fit = UnitExpr.choices(good, null).firstOrNull()
            if (fit != null) { ConvUi.from = UnitExpr.Sel(g, good.written[0]); ConvUi.to = fit }
        }
    }
    val total = if (text.isBlank()) null else good ?: ConvUi.lastGood
    val pale = good == null
    val main = if (total == null) null else UnitExpr.show(total, ConvUi.target(total), rates, 8)
    // v0.1.362: the simple light look has no box on the Convert page either (the grey box of 0.1.361 is gone)
    // v0.1.362.1: the "box" is painted in the page colour (not see-through), so the 0 of the calculator display under it does not show through
    val ground = if (WhiteLook.on) WhiteLook.Page else if (UiSettings.shownDark) Color(0xFF000000) else Color(0xFFE9EAEE)
    val quiet = GColors.TextSecondary
    val still = remember { MutableInteractionSource() }
    // v0.1.305: the download of the box (the typed line and the result) goes through the same page export as the tool pages
    val exportPage = rememberChromePage()
    PageExportLayer(exportPage, "OneMate Convert")

    // v0.1.240: the history line made by "=" for this text (its id arrives a moment after the key), and its name
    val lastId = lines.lastOrNull()?.id
    LaunchedEffect(lastId) {
        if (ConvUi.pendingLog && lastId != null) {
            ConvUi.pendingLog = false
            ConvUi.loggedId = lastId
            if (ConvUi.wantMenu) { ConvUi.wantMenu = false; lines.lastOrNull()?.let(onSaveLine) }
        }
    }
    val logged = ConvUi.loggedId?.takeIf { ConvUi.loggedText == text }
    val named = logged != null && lineNames[logged].orEmpty().isNotEmpty()

    // The save icon: converts the line like "=" when that was not done yet, then opens the save box of its history line
    fun saveNow() {
        val id = ConvUi.loggedId
        val line = if (id != null && ConvUi.loggedText == text) lines.firstOrNull { it.id == id } else null
        if (line != null) onSaveLine(line)
        else {
            convertNow(context, onAction)
            if (ConvUi.problem == null) ConvUi.wantMenu = true
        }
    }

    // v0.1.240: blinking like the Basic page. First the number before a sign (a tap writes its note), after "=" the last
    // number and then the result (a tap on it opens the save box).
    val hint = ConvUi.hint
    val pulse = rememberHintPulse(remember(hint?.serial) { hint?.let { NumberHint(it.serial, it.at, null, "", it.result) } })
    val termCount = ConvUi.terms().size
    val numberTerm = if (pulse != null && hint != null && !hint.result && hint.term in 0 until termCount && ConvUi.notes[hint.term].isNullOrEmpty()) hint.term else -1
    val resultBlink = pulse != null && hint != null && hint.result && logged != null && !named
    LaunchedEffect(hint?.serial) {
        val h = hint
        if (h != null && !h.result && h.thenResult) {
            kotlinx.coroutines.delay(NumberHints.SHOW_MS)
            if (ConvUi.hint?.serial == h.serial) ConvUi.startHint(-1, true, false)
        }
    }

    Box(
        modifier.placedInWindow { pos, w, h -> exportPage.probe.page = Rect(pos, androidx.compose.ui.geometry.Size(w, h)) }
            .clip(RoundedCornerShape(14.dp)).background(ground)
            // A tap on the box itself does nothing (and does not reach the calculator's box under it)
            .clickable(interactionSource = still, indication = null) { },
    ) {
    // v0.1.364: in the simple light look the box reaches the bottom of the calculator's display, so the Basic 0 behind it cannot peek out
    Column(Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = if (WhiteLook.on) 9.dp else 12.dp)) {
        // Room for the three floating words
        Spacer(Modifier.height(22.dp))
        ConvUi.problem?.let {
            BasicText(it, modifier = Modifier.padding(start = 8.dp, top = 2.dp), style = TextStyle(color = Color(0xFFFF8A7A), fontSize = 14.sp, fontWeight = FontWeight.SemiBold))
        }
        Spacer(Modifier.weight(1f))
        // v0.1.261.1: the last lines made by "=" stand above the typed line, so the user sees that the line went to the history
        lines.filter { it.expression == "Convert" || it.expression == "Currency" }.takeLast(2).forEach { past ->
            BasicText(
                past.result, modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                style = TextStyle(color = quiet.copy(alpha = 0.6f), fontSize = 13.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        // The typed line, with the mark of the writing place at its end
        val line = buildAnnotatedString {
            // v0.1.363: the simple light look shows a big 0 like the Basic page (no "Write a number" hint)
            if (text.isEmpty()) { if (WhiteLook.on) append("0") else withStyle(SpanStyle(color = quiet.copy(alpha = 0.6f))) { append(t("Write a number", "সংখ্যা লিখুন")) } }
            else {
                var pos = 0
                var index = 0
                fun term(piece: String, i: Int) {
                    if (i == numberTerm) withStyle(SpanStyle(color = GColors.TextPrimary, background = GColors.Amber.copy(alpha = 0.08f + 0.34f * (pulse ?: 0f)))) { append(piece) }
                    else append(piece)
                    // A written note stands small and amber after its term
                    ConvUi.notes[i]?.takeIf { it.isNotEmpty() && piece.isNotBlank() }?.let { n ->
                        withStyle(SpanStyle(color = GColors.Amber, fontSize = 13.sp)) { append(" «$n»") }
                    }
                }
                for (m in Regex(" [+−×÷] ").findAll(text)) {
                    term(text.substring(pos, m.range.first), index)
                    append(m.value)
                    pos = m.range.last + 1
                    index++
                }
                term(text.substring(pos), index)
            }
            if (!(WhiteLook.on && text.isEmpty())) withStyle(SpanStyle(color = if (WhiteLook.on) WhiteLook.Blue else GColors.Amber)) { append("|") }
        }
        val bigZero = WhiteLook.on && text.isEmpty()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // The amber "#" while a number blinks: a tap writes its note
            if (numberTerm >= 0) HashBubble(pulse ?: 0f, Modifier.padding(end = 8.dp)) { ConvUi.noteFor = numberTerm }
            BasicText(
                line, modifier = Modifier.weight(1f).then(if (numberTerm >= 0) Modifier.clickable { ConvUi.noteFor = numberTerm } else Modifier),
                style = TextStyle(
                    color = if (bigZero) WhiteLook.LcdInk else if (WhiteLook.on) WhiteLook.NumInk else quiet,
                    fontSize = if (bigZero) 44.sp else if (WhiteLook.on) 22.sp else 19.sp,
                    lineHeight = if (bigZero) 50.sp else 26.sp,
                    fontWeight = if (bigZero) FontWeight.Normal else FontWeight.Medium, textAlign = TextAlign.End,
                ),
                maxLines = 3, overflow = TextOverflow.Ellipsis,
            )
        }
        if (main != null) {
            val letters = main.text.length
            val big = if (letters <= 12) 44 else if (letters <= 17) 34 else 26
            val ink = if (pale) quiet.copy(alpha = 0.55f) else GColors.TextPrimary
            val result = buildAnnotatedString {
                main.parts.forEachIndexed { i, part ->
                    if (i > 0) append("  ")
                    append(part.first)
                    if (part.second.isNotEmpty()) withStyle(SpanStyle(fontSize = (big * 0.52f).sp, color = if (pale) ink else quiet)) { append(" " + part.second) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                BasicText(
                    result,
                    modifier = if (resultBlink) Modifier.savePulse(pulse ?: 0f).clickable { saveNow() } else Modifier,
                    style = TextStyle(color = ink, fontSize = big.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    // The save icon in the top right corner of the box: grey, amber when the line has a name or its result asks to be saved
    // v0.1.372: shown only when something is written (an empty box has nothing to save)
    if (text.isNotBlank()) Box(
        Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp).size(44.dp).clip(RoundedCornerShape(12.dp)).clickable { saveNow() },
        contentAlignment = Alignment.Center,
    ) {
        val lit = named || resultBlink
        SvgIcon(
            listOf("M5 3h11l4 4v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z", "M7 3v5h8V3", "M7 21v-7h10v7"),
            22.dp, if (lit) GColors.Amber else if (WhiteLook.on) WhiteLook.Muted else GColors.TextSecondary, 1.7f,
        )
    }
        // v0.1.321: the download icon of this page was taken away (the owner did not want it)
        if (ConvUi.fields) FieldTiles()
    }
    when (ConvUi.pick) {
        1 -> UnitPickDialog(feetInch = false, current = ConvUi.from, onPick = { g, unit -> ConvUi.choose(0, g, unit); ConvUi.pick = 0 }, onClose = { ConvUi.pick = 0 })
        2 -> UnitPickDialog(feetInch = true, current = ConvUi.to, onPick = { g, unit -> ConvUi.choose(1, g, unit); ConvUi.pick = 0 }, onClose = { ConvUi.pick = 0 })
    }
}

/**
 * v0.1.235: Basic, Convert, Scientific as small words in the look of the word row of the expanded Scientific keyboard.
 * v0.1.286: the row stands above the answer box (the box starts under it) and has two more words, Electrical and
 * Electronics, which open the lists of those modes through [onMode] (the catalog key "elec" or "elcn").
 * The word of the open page is bright; a tap on another word opens that page. [onTurn] switches Basic and Scientific.
 */
@Composable
internal fun ModeWords(modifier: Modifier, onMode: (String) -> Unit = {}, onTurn: () -> Unit) {
    val view = LocalView.current
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // Pages: 0 Basic, 1 Convert, 2 Scientific. v0.1.236: the words stand in the order Basic, Scientific, Convert
    val here = if (UiSettings.sci) 2 else if (ConvUi.active) 1 else 0
    val ids = listOf(0, 2, 1)
    val names = listOf(t("Basic", "বেসিক"), t("Convert", "কনভার্ট"), t("Scientific", "সায়েন্টিফিক"))
    // v0.1.298: CNC stands to the right of Electronics
    val modes = listOf("elec" to t("Electrical", "ইলেকট্রিক্যাল"), "elcn" to t("Electronics", "ইলেকট্রনিক্স"), "cnc" to "CNC")
    // Five words can be wider than a narrow screen (Bangla names are longer), so the row may be moved sideways
    Row(modifier.height(30.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
        ids.forEach { id ->
            val name = names[id]
            val interaction = remember { MutableInteractionSource() }
            Box(
                Modifier.fillMaxHeight().clickable(interactionSource = interaction, indication = null) {
                    if (id != here) {
                        keyTap(view)
                        when {
                            here == 0 && id == 1 -> FlipUi.turnNow(context, scope, route = 1, forward = false)
                            here == 1 && id == 0 -> FlipUi.turnNow(context, scope, route = 2, forward = true)
                            here == 2 && id == 1 -> { ConvUi.wantConvert = true; onTurn() }
                            else -> { ConvUi.wantConvert = false; onTurn() }
                        }
                    }
                }.padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                // v0.1.294: the word of the page that is open is amber (no background behind it)
                // v0.1.362 (simple light look): only the open page word is black, the others stay grey
                BasicText(name, style = TextStyle(color = if (WhiteLook.on) (if (id == here) WhiteLook.PageOpen else WhiteLook.PageOther) else if (id == here) GColors.Amber else GColors.TabText.copy(alpha = 0.5f), fontSize = 11.sp, fontWeight = if (WhiteLook.on && id == here) FontWeight.SemiBold else null, fontFamily = InterFamily), maxLines = 1)
            }
        }
        modes.forEach { (key, name) ->
            val interaction = remember { MutableInteractionSource() }
            Box(
                Modifier.fillMaxHeight().clickable(interactionSource = interaction, indication = null) { keyTap(view); onMode(key) }.padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(name, style = TextStyle(color = if (WhiteLook.on) WhiteLook.PageOther else GColors.TabText.copy(alpha = 0.5f), fontSize = 11.sp, fontFamily = InterFamily), maxLines = 1)
            }
        }
    }
}

private sealed class MenuRow {
    class Head(val title: String) : MenuRow()
    class Item(val group: String, val unit: String) : MenuRow()
}

/**
 * The list of every unit, kinds of measure A to Z, with a search box on top. Feet and inches together is a way to show
 * a result, so it is listed only for the "to" unit ([feetInch]).
 */
@Composable
private fun UnitPickDialog(feetInch: Boolean, current: UnitExpr.Sel, onPick: (String, String) -> Unit, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val rows = remember(query, feetInch) {
        val q = query.trim().lowercase()
        buildList<MenuRow> {
            for (title in UnitExpr.titles()) {
                val units = UnitExpr.unitsOf(title).filter { (feetInch || it != UnitExpr.FT_IN) && (q.isEmpty() || it.lowercase().contains(q) || title.lowercase().contains(q)) }
                if (units.isEmpty()) continue
                add(MenuRow.Head(title))
                for (u in units) add(MenuRow.Item(title, u))
            }
        }
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth(0.92f).heightIn(max = 520.dp).clip(RoundedCornerShape(22.dp)).background(GColors.Surface).padding(12.dp),
        ) {
            Box(
                Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(50)).background(GColors.SurfaceHigh).padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp),
                    cursorBrush = SolidColor(GColors.Amber),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (query.isEmpty()) BasicText(t("Search unit…", "একক খুঁজুন…"), style = TextStyle(color = GColors.TextSecondary, fontSize = 16.sp))
                        inner()
                    },
                )
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn {
                items(rows) { row ->
                    when (row) {
                        is MenuRow.Head -> BasicText(
                            row.title.uppercase(),
                            modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 4.dp),
                            style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        )
                        is MenuRow.Item -> {
                            val selected = row.group == current.group && row.unit == current.unit
                            Box(
                                Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) GColors.SurfaceHigh else Color.Transparent)
                                    .clickable { onPick(row.group, row.unit) }.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                BasicText(
                                    row.unit,
                                    style = TextStyle(color = if (selected) GColors.AmberText else GColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One field of the floating tiles: its catalog key, names, icon paths or glyph, and whether it uses the red tile. */
private class FieldTile(val key: String, val en: String, val bn: String, val icon: List<String>?, val glyph: String?, val red: Boolean = false)

private val FIELD_TILES get() = listOf(
    FieldTile("elec", "Electrical", "ইলেকট্রিক্যাল", listOf("M13 2L4 14h7l-1 8 9-12h-7z"), null),
    FieldTile("elcn", "Electronics", "ইলেকট্রনিক্স", null, "\u03A9"),
    FieldTile("mech", "Mechanical", "মেকানিক্যাল", listOf("M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z", "M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1M4.9 19.1L7 17M17 7l2.1-2.1"), null),
    FieldTile("civil", "Civil", "সিভিল", listOf("M3 21h18M5 21V9l7-5 7 5v12M10 21v-6h4v6"), null),
    FieldTile("med", "Medical", "মেডিকেল", listOf("M9 3h6v6h6v6h-6v6H9v-6H3V9h6z"), null, red = true),
    FieldTile("agri", "Agriculture", "কৃষি", CatalogIcons.of("sprout"), null),
)

/**
 * v0.1.243: six field tiles (three columns, two rows) floating over the answer box, in the look of the modes page: a dark
 * tile, a green (red for Medical) rounded icon box with a white icon, the name under it. A tap on a tile opens the page of
 * that field; a tap outside the tiles closes them.
 */
@Composable
private fun FieldTiles() {
    val tileFill = if (UiSettings.shownDark) Color(0xFF1D1E23) else Color(0xFFFFFFFF)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (UiSettings.shownDark) 0.78f else 0.45f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { ConvUi.fields = false },
    )
    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
        FIELD_TILES.chunked(3).forEach { rowTiles ->
            Row(Modifier.fillMaxWidth().weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowTiles.forEach { tile ->
                    Column(
                        Modifier.weight(1f).heightIn(min = 84.dp).clip(RoundedCornerShape(20.dp)).background(tileFill)
                            .clickable { ConvUi.fields = false; ConvUi.openMode?.invoke(tile.key) }.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                    ) {
                        val brush = if (tile.red) androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFF1667C), Color(0xFFC8324F)))
                        else androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF33C48D), Color(0xFF178E63)))
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(brush), contentAlignment = Alignment.Center) {
                            if (tile.icon != null) SvgIcon(tile.icon, 22.dp, Color.White, 1.9f)
                            else BasicText(tile.glyph ?: "", style = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold))
                        }
                        BasicText(t(tile.en, tile.bn), maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = GColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
                    }
                }
            }
        }
    }
}
