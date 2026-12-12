package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.engine.UnitExpr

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
internal object ConvUi {
    /** The typed line. New letters go to its end. */
    var text by mutableStateOf("")

    /** The next letter is a capital. */
    var caps by mutableStateOf(false)

    /** The unit the person chose to see each kind of measure in; kept while the app is open. */
    val kept = mutableStateMapOf<String, String>()

    /** What was wrong when "=" was pressed; cleared by the next key. */
    var problem by mutableStateOf<String?>(null)

    /** The last line that could be read, shown pale while the line is not complete. */
    var lastGood by mutableStateOf<UnitExpr.Total?>(null)

    /** Which list is open: 0 none, 1 a unit to write into the line, 2 the unit to show the result in. */
    var pick by mutableStateOf(0)

    /** Counts the taps on the word "Basic"; the pager turns back when it changes. */
    var basicAsks by mutableStateOf(0)

    /** True while the Convert page is the shown page: the calculator screen shows the Convert box and keyboard. */
    var active by mutableStateOf(false)

    fun type(piece: String) {
        problem = null
        text += piece
    }

    /** A sign between two terms, with one space on each side. */
    fun sign(c: Char) {
        problem = null
        text = text.trimEnd() + " " + c + " "
    }

    fun back() {
        problem = null
        val t = text
        if (t.isEmpty()) return
        // A sign goes away together with its spaces
        text = if (t.length >= 3 && t.endsWith(" ") && t[t.length - 2] in "+−×÷" && t[t.length - 3] == ' ') t.dropLast(3) else t.dropLast(1)
    }

    /** Writes a unit chosen from the list after the number at the end of the line. */
    fun unit(name: String) {
        problem = null
        val t = text.trimEnd()
        text = if (t.isEmpty()) name else "$t $name"
    }
}

/** The twelve small keys with their pages. */
@Composable
@Suppress("UNUSED_PARAMETER")
internal fun FnGrid(faces: FaceSize, onAction: (CalcAction) -> Unit, onMemory: () -> Unit, tools: KeyTools, state: CalcState?) {
    val n = BasicPagesUi.COUNT
    // The pager has a huge page count and starts in the middle, so it can be turned either way without an end
    val start = remember { (Int.MAX_VALUE / 2).let { it - it % n } }
    val pager = rememberPagerState(initialPage = start, pageCount = { Int.MAX_VALUE })
    SideEffect {
        BasicPagesUi.page = pager.currentPage % n
        ConvUi.active = pager.settledPage % n == 1
    }
    DisposableEffect(Unit) { onDispose { BasicPagesUi.bounds = null; ConvUi.active = false } }
    // A tap on the word "Basic" in the Convert box turns the page back, the same way a swipe does
    val seen = remember { intArrayOf(ConvUi.basicAsks) }
    LaunchedEffect(ConvUi.basicAsks) {
        if (ConvUi.basicAsks != seen[0]) {
            seen[0] = ConvUi.basicAsks
            pager.animateScrollToPage(pager.currentPage - 1)
        }
    }
    Box(
        Modifier.fillMaxWidth().onGloballyPositioned {
            BasicPagesUi.bounds = it.boundsInRoot()
        },
    ) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth(), pageSpacing = 8.dp) { p ->
            when (p % n) {
                0 -> FnBasicPage(faces, onAction, onMemory, tools)
                else -> ConvSignRow()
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

private val ConvKeyHeight = 44.dp
private val ConvKeyShape = RoundedCornerShape(14.dp)

/** One key of the Convert keyboard. [weight] is its width against a letter key. */
@Composable
private fun RowScope.ConvKey(
    label: String, weight: Float = 1f, ink: Color = GColors.TextPrimary, fill: Color = KeyStyles.pillFill(KeyStyles.basic),
    size: Int = 18, icon: List<String>? = null, onClick: () -> Unit,
) {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        Modifier.weight(weight).height(ConvKeyHeight).clip(ConvKeyShape).background(if (pressed) GColors.SurfaceHigh else fill)
            .clickable(interactionSource = interaction, indication = null) { keyTap(view); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) SvgIcon(icon, 20.dp, ink, 2f)
        else BasicText(label, style = TextStyle(color = ink, fontSize = size.sp, fontWeight = FontWeight.SemiBold), maxLines = 1)
    }
}

/** The Convert page of the small keys: the signs, the fraction line, the point, and the list of units. */
@Composable
private fun ConvSignRow() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        ConvKey("+", ink = GColors.AmberText, size = 22) { ConvUi.sign('+') }
        ConvKey("−", ink = GColors.AmberText, size = 22) { ConvUi.sign('−') }
        ConvKey("×", ink = GColors.AmberText, size = 22) { ConvUi.sign('×') }
        ConvKey("÷", ink = GColors.AmberText, size = 22) { ConvUi.sign('÷') }
        ConvKey("/") { ConvUi.type("/") }
        ConvKey(".") { ConvUi.type(".") }
        ConvKey(t("unit ▾", "একক ▾"), weight = 1.9f, ink = GColors.AmberText, size = 15) { ConvUi.pick = 1 }
    }
}

private val ShiftIcon = listOf("M12 4l-7 8h4v7h6v-7h4z")
private val BackIcon = listOf("M9 5h11v14H9l-6-7z", "M13 10l4 4", "M17 10l-4 4")

/**
 * The keyboard of the Convert page, in the place of the Basic number keys: 0-9, a-z, capital, delete, space and "=".
 * A sideways move over it turns the page to Scientific, the same as over the number keys.
 */
@Composable
internal fun ConvKeys(onAction: (CalcAction) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val gap = Arrangement.spacedBy(5.dp)
    fun letter(c: Char) {
        ConvUi.type(if (ConvUi.caps) c.uppercaseChar().toString() else c.toString())
        ConvUi.caps = false
    }
    fun finish() {
        val rates = readCache(context)
        when (val r = UnitExpr.read(ConvUi.text, rates)) {
            is UnitExpr.Read.Err -> ConvUi.problem = problemText(r)
            is UnitExpr.Read.Ok -> {
                val total = r.total
                val main = UnitExpr.choices(total, total.group?.let { ConvUi.kept[it] }).firstOrNull()
                val shown = UnitExpr.show(total, main, rates)
                if (shown == null) ConvUi.problem = t("Math error", "গণনায় ভুল")
                else {
                    ConvUi.problem = null
                    val tool = if (total.group == UnitExpr.CURRENCY) "currency" else "convert"
                    onAction(CalcAction.Seq(listOf(CalcAction.LogLine(tool, total.expr + " = " + shown.text), CalcAction.LoadExpression(shown.load))))
                }
            }
        }
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
            for (c in "1234567890") ConvKey(c.toString(), fill = GColors.SurfaceHigh) { ConvUi.type(c.toString()) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
            for (c in "qwertyuiop") ConvKey(if (ConvUi.caps) c.uppercaseChar().toString() else c.toString()) { letter(c) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
            Spacer(Modifier.weight(0.5f))
            for (c in "asdfghjkl") ConvKey(if (ConvUi.caps) c.uppercaseChar().toString() else c.toString()) { letter(c) }
            Spacer(Modifier.weight(0.5f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
            ConvKey("", weight = 1.5f, ink = if (ConvUi.caps) GColors.AmberText else GColors.TextSecondary, icon = ShiftIcon) { ConvUi.caps = !ConvUi.caps }
            for (c in "zxcvbnm") ConvKey(if (ConvUi.caps) c.uppercaseChar().toString() else c.toString()) { letter(c) }
            ConvKey("", weight = 1.5f, ink = GColors.TextSecondary, icon = BackIcon) { ConvUi.back() }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
            ConvKey("", weight = 5f) { ConvUi.type(" ") }
            ConvKey("=", weight = 1.6f, ink = GColors.Ink, fill = GColors.Amber, size = 26) { finish() }
        }
    }
}

/**
 * The answer box of the Convert page, drawn over the calculator's own box: the three words to change the page, the typed
 * line, the result (it follows the typing), and the same result in two more units.
 */
@Composable
internal fun ConvertDisplay(modifier: Modifier = Modifier, onScientific: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val rates = remember { readCache(context) }
    val text = ConvUi.text
    val read = remember(text, rates) { UnitExpr.read(text, rates) }
    val good = (read as? UnitExpr.Read.Ok)?.total
    SideEffect {
        if (good != null) ConvUi.lastGood = good else if (text.isBlank()) ConvUi.lastGood = null
    }
    val total = if (text.isBlank()) null else good ?: ConvUi.lastGood
    val pale = good == null
    val options = if (total == null) emptyList() else UnitExpr.choices(total, total.group?.let { ConvUi.kept[it] })
    val main = if (total == null) null else UnitExpr.show(total, options.firstOrNull(), rates, 8)
    val ground = if (UiSettings.shownDark) Color(0xFF000000) else Color(0xFFE9EAEE)
    val quiet = GColors.TextSecondary
    val still = remember { MutableInteractionSource() }
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(ground)
            // A tap on the box itself does nothing (and does not reach the calculator's box under it)
            .clickable(interactionSource = still, indication = null) { }
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val word = TextStyle(color = quiet, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            BasicText(
                t("Basic", "বেসিক"),
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { keyTap(view); ConvUi.basicAsks += 1 }.padding(horizontal = 8.dp, vertical = 6.dp),
                style = word,
            )
            BasicText(t("Convert", "কনভার্ট"), modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), style = word.copy(color = GColors.AmberText))
            BasicText(
                t("Scientific", "সায়েন্টিফিক"),
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { keyTap(view); onScientific() }.padding(horizontal = 8.dp, vertical = 6.dp),
                style = word,
            )
        }
        ConvUi.problem?.let {
            BasicText(it, modifier = Modifier.padding(start = 8.dp, top = 2.dp), style = TextStyle(color = Color(0xFFFF8A7A), fontSize = 14.sp, fontWeight = FontWeight.SemiBold))
        }
        Spacer(Modifier.weight(1f))
        // The typed line, with the mark of the writing place at its end
        val line = buildAnnotatedString {
            if (text.isEmpty()) withStyle(SpanStyle(color = quiet.copy(alpha = 0.6f))) { append(t("Write, e.g. 10 ft + 11 in", "লিখুন, যেমন 10 ft + 11 in")) }
            else append(text)
            withStyle(SpanStyle(color = GColors.Amber)) { append("|") }
        }
        BasicText(
            line, modifier = Modifier.fillMaxWidth(),
            style = TextStyle(color = quiet, fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End),
            maxLines = 4, overflow = TextOverflow.Ellipsis,
        )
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
            BasicText(
                result, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                style = TextStyle(color = ink, fontSize = big.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        // The same result in two more units; a tap makes that unit the main one. "more" opens every unit of this kind.
        val group = total?.group
        if (total != null && group != null && options.size > 1) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                val chip = Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(GColors.Surface)
                for (o in options.drop(1)) {
                    val shown = UnitExpr.show(total, o, rates, 6)
                    if (shown != null) Box(chip.clickable { keyTap(view); ConvUi.kept[group] = o.unit }.padding(horizontal = 13.dp), contentAlignment = Alignment.Center) {
                        BasicText(shown.text, style = TextStyle(color = GColors.TextPrimary.copy(alpha = if (pale) 0.5f else 0.85f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold), maxLines = 1)
                    }
                }
                Box(chip.clickable { keyTap(view); ConvUi.pick = 2 }.padding(horizontal = 13.dp), contentAlignment = Alignment.Center) {
                    BasicText(t("more ▾", "আরও ▾"), style = TextStyle(color = GColors.AmberText, fontSize = 14.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                }
            }
        }
    }
    val resultGroup = total?.group
    when {
        ConvUi.pick == 1 -> UnitPickDialog(only = null, current = null, onPick = { _, unit -> ConvUi.unit(unit); ConvUi.pick = 0 }, onClose = { ConvUi.pick = 0 })
        ConvUi.pick == 2 && resultGroup != null -> UnitPickDialog(
            only = resultGroup, current = options.firstOrNull()?.unit,
            onPick = { g, unit -> ConvUi.kept[g] = unit; ConvUi.pick = 0 }, onClose = { ConvUi.pick = 0 },
        )
        ConvUi.pick != 0 -> SideEffect { ConvUi.pick = 0 }
    }
}

private sealed class MenuRow {
    class Head(val title: String) : MenuRow()
    class Item(val group: String, val unit: String) : MenuRow()
}

/**
 * A list of units with a search box on top. With [only] it lists the units of that kind of measure (to show the result in);
 * without it, every unit, kinds of measure A to Z (to write into the line).
 */
@Composable
private fun UnitPickDialog(only: String?, current: String?, onPick: (String, String) -> Unit, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val rows = remember(query, only) {
        val q = query.trim().lowercase()
        buildList<MenuRow> {
            for (title in UnitExpr.titles()) {
                if (only != null && title != only) continue
                // Feet and inches together is a way to show a result, not a unit to write
                val units = UnitExpr.unitsOf(title).filter { (only != null || it != UnitExpr.FT_IN) && (q.isEmpty() || it.lowercase().contains(q) || title.lowercase().contains(q)) }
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
                            val selected = current != null && row.unit == current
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
