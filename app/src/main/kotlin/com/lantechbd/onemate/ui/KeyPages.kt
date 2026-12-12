package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.engine.UnitExpr

// v0.1.228: the twelve small Basic keys are two sideways pages: Basic, and Convert.
// Convert has two boxes: one to write in (a number or a sum such as "10 ft + 11 in + 10 mm"), typed with the phone's own
// keyboard, and one row to choose the units and press "=". There are no calculator number keys on that page.
// The pages go round, and the page marks are drawn by the calculator screen, the same dots as the Scientific pages.

/** Where the twelve small keys are and which page they show, read by the calculator screen to draw the page marks. */
internal object BasicPagesUi {
    const val COUNT = 2
    var page by mutableStateOf(0)
    var bounds by mutableStateOf<Rect?>(null)
}

/** State of the Convert page; it lives here so a page turn does not lose what was typed. */
internal object ConvUi {
    var field by mutableStateOf(TextFieldValue(""))
    var from by mutableStateOf(UnitExpr.Sel("Length", "in"))
    var to by mutableStateOf(UnitExpr.Sel("Length", UnitExpr.FT_IN))

    /** True while the Convert page is the shown page: the calculator screen hides the number keys and lifts the page above the phone keyboard. */
    var active by mutableStateOf(false)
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
    Box(
        Modifier.fillMaxWidth().onGloballyPositioned {
            BasicPagesUi.bounds = it.boundsInRoot()
        },
    ) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth(), pageSpacing = 8.dp) { p ->
            when (p % n) {
                0 -> FnBasicPage(faces, onAction, onMemory, tools)
                else -> ConvertPage(onAction, shown = pager.settledPage % n == 1)
            }
        }
    }
}

private fun problemText(e: UnitExpr.Result.Err): String = when (e.code) {
    UnitExpr.Code.EMPTY -> t("Write a number or a sum first", "আগে সংখ্যা বা যোগ লিখুন")
    UnitExpr.Code.UNKNOWN_UNIT -> t("Unknown unit: ${e.a}", "অচেনা একক: ${e.a}")
    UnitExpr.Code.CANNOT_READ -> t("Cannot read: ${e.a}", "পড়তে পারছি না: ${e.a}")
    UnitExpr.Code.DIV0 -> t("Divide by zero", "শূন্য দিয়ে ভাগ করা যায় না")
    UnitExpr.Code.MIXED -> t("Cannot add ${e.a} and ${e.b}", "${e.a} আর ${e.b} যোগ করা যায় না")
    UnitExpr.Code.NO_ADD -> t("These units cannot be added", "এই এককগুলো যোগ করা যায় না")
    UnitExpr.Code.KIND -> t("Cannot convert ${e.a} to ${e.b}", "${e.a} থেকে ${e.b} করা যায় না")
    UnitExpr.Code.NEED_RATES -> t("Open the Currency tool once to load the rates", "রেট আনতে একবার মুদ্রা টুল খুলুন")
    UnitExpr.Code.MATH -> t("Math error", "গণনায় ভুল")
}

/**
 * The Convert page: a box to write in (it grows upward as the text gets longer), and under it one row:
 * the unit to convert from, a swap key, the unit to convert to, and the "=" key. The phone's own keyboard opens by itself.
 */
@Composable
private fun ConvertPage(onAction: (CalcAction) -> Unit, shown: Boolean) {
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    var menuFor by remember { mutableStateOf(-1) }
    val pill = RoundedCornerShape(50)
    val fill = KeyStyles.pillFill(KeyStyles.basic)

    // The phone keyboard comes up when this page is shown and goes away when another page is shown
    LaunchedEffect(shown) {
        if (shown) {
            try { focus.requestFocus() } catch (e: Exception) { /* the box is not on the screen yet; a tap opens the keyboard */ }
            keyboard?.show()
        } else {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }

    fun runEquals() {
        val rates = readCache(context)
        when (val r = UnitExpr.evaluate(ConvUi.field.text, ConvUi.from, ConvUi.to, rates)) {
            is UnitExpr.Result.Ok -> {
                val tool = if (ConvUi.to.group == UnitExpr.CURRENCY) "currency" else "convert"
                onAction(CalcAction.Seq(listOf(CalcAction.LogLine(tool, r.log), CalcAction.LoadExpression(r.load))))
                focusManager.clearFocus()
                keyboard?.hide()
            }
            is UnitExpr.Result.Err -> android.widget.Toast.makeText(context, problemText(r), android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        // The writing box: one line at first, more lines (up to five) as the text grows
        Box(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = 54.dp).clip(RoundedCornerShape(24.dp)).background(fill)
                .padding(horizontal = 18.dp, vertical = 15.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = ConvUi.field,
                onValueChange = { ConvUi.field = it.copy(text = it.text.replace('\n', ' ')) },
                textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
                cursorBrush = SolidColor(GColors.Amber),
                minLines = 1,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { runEquals() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                decorationBox = { inner ->
                    if (ConvUi.field.text.isEmpty()) {
                        BasicText(
                            t("e.g. 10 ft + 11 in, or just 63", "যেমন 10 ft + 11 in, বা শুধু 63"),
                            style = TextStyle(color = GColors.TextSecondary, fontSize = 16.sp, lineHeight = 22.sp),
                        )
                    }
                    inner()
                },
            )
        }
        // The units row: from, swap, to, equals
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            UnitChip(ConvUi.from.unit, Modifier.weight(1f), pill, fill) { keyTap(view); menuFor = 0 }
            RoundKey("⇄", fill, GColors.Amber) {
                keyTap(view)
                val f = ConvUi.from
                ConvUi.from = ConvUi.to.let { if (it.unit == UnitExpr.FT_IN) it.copy(unit = "ft") else it }
                ConvUi.to = f
            }
            UnitChip(ConvUi.to.unit, Modifier.weight(1f), pill, fill) { keyTap(view); menuFor = 1 }
            Box(
                Modifier.width(68.dp).height(54.dp).clip(pill).background(GColors.Amber).clickable { keyTap(view); runEquals() },
                contentAlignment = Alignment.Center,
            ) { BasicText("=", style = TextStyle(color = GColors.Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)) }
        }
    }

    if (menuFor >= 0) {
        val side = menuFor
        UnitPickDialog(
            current = if (side == 0) ConvUi.from else ConvUi.to,
            onPick = { group, unit ->
                val chosen = UnitExpr.Sel(group, unit)
                val other = if (side == 0) ConvUi.to else ConvUi.from
                // A unit of another kind of measure: the other box gets a unit of that kind too
                val partner = if (other.group == group) other else UnitExpr.Sel(group, UnitExpr.partnerOf(group, unit))
                if (side == 0) { ConvUi.from = chosen; ConvUi.to = partner } else { ConvUi.to = chosen; ConvUi.from = partner }
                menuFor = -1
            },
            onClose = { menuFor = -1 },
        )
    }
}

/** A key-sized chip that shows a unit and a small arrow; a tap opens the list of units. */
@Composable
private fun UnitChip(label: String, modifier: Modifier, shape: RoundedCornerShape, fill: Color, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier.height(54.dp).clip(shape).background(if (pressed) GColors.SurfaceHigh else fill)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(label, style = TextStyle(color = GColors.AmberText, fontSize = 16.sp, fontWeight = FontWeight.Bold), maxLines = 1)
            Spacer(Modifier.width(4.dp))
            BasicText("▾", style = TextStyle(color = GColors.AmberText, fontSize = 11.sp))
        }
    }
}

/** A small round key (the swap key). */
@Composable
private fun RoundKey(label: String, fill: Color, ink: Color, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(if (pressed) GColors.SurfaceHigh else fill)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { BasicText(label, style = TextStyle(color = ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)) }
}

private sealed class MenuRow {
    class Head(val title: String) : MenuRow()
    class Item(val group: String, val unit: String) : MenuRow()
}

/** The list of every unit, kinds of measure A to Z, with a search box on top. */
@Composable
private fun UnitPickDialog(current: UnitExpr.Sel, onPick: (String, String) -> Unit, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val rows = remember(query) {
        val q = query.trim().lowercase()
        buildList<MenuRow> {
            for (title in UnitExpr.titles()) {
                val units = UnitExpr.unitsOf(title).filter { q.isEmpty() || it.lowercase().contains(q) || title.lowercase().contains(q) }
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
