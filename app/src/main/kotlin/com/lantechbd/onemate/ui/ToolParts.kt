package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextAlign
import com.lantechbd.onemate.engine.ChipGrid
import java.math.BigDecimal

/** The minus sign used in the number boxes of the tools. */
internal const val TOOL_MINUS = "−"

/** A typed number as a value, or null when the text is empty or only a sign or a dot. */
internal fun parseToolNumber(text: String): BigDecimal? {
    val clean = text.replace(TOOL_MINUS, "-")
    if (clean.isEmpty() || clean == "-" || clean == "." || clean == "-.") return null
    return try { BigDecimal(clean) } catch (e: NumberFormatException) { null }
}

/** Editing of a typed number: the new text after a digit, a dot, a sign change or a delete. */
internal object ToolEdit {
    fun digit(text: String, d: String): String {
        if (text.count { it.isDigit() } >= 12) return text
        return if (text == "0" && d != "00") d else if (text.isEmpty() && d == "00") "0" else text + d
    }
    fun dot(text: String): String =
        if (text.contains('.')) text else if (text.isEmpty() || text == TOOL_MINUS) "${text}0." else "$text."
    fun sign(text: String): String = if (text.startsWith(TOOL_MINUS)) text.removePrefix(TOOL_MINUS) else TOOL_MINUS + text
    fun back(text: String): String = text.dropLast(1)
}

/** Round outlined button with an arrow; dimmed and not clickable when [enabled] is false. */
@Composable
internal fun ToolArrowButton(path: String, color: Color, ring: Color, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).background(GColors.Surface)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        SvgIcon(listOf(path), 18.dp, if (enabled) color else color.copy(alpha = 0.3f), 2.4f)
    }
}

/**
 * Header of a tool: a back button, the title and, when [help] is given, a ? button that shows or hides the help text.
 * With [onSearch] a small box with only a search icon sits before the capture/help/language box, on the title line.
 */
@Composable
internal fun ToolHeader(title: String, onBack: () -> Unit, help: String? = null, onSearch: (() -> Unit)? = null, howTo: List<HowEntry>? = null, extra: (@Composable () -> Unit)? = null) {
    val ambText = GColors.AmberText
    val ring = GColors.TextSecondary.copy(alpha = 0.5f)
    var open by remember { mutableStateOf(false) }
    var videoOpen by remember { mutableStateOf(false) }
    // A tool without its own how-to list gets the shared one found from its help text
    val videos = howTo ?: howFor(howKeyOf(help))
    // The language chosen with the globe belongs to this page only: leaving the page puts the app language back
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { UiSettings.pageLang = null } }
    // The extra bottom padding doubles the gap between the header and the first row of the page
    Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ToolArrowButton("M15 6l-6 6 6 6", ambText, ring, true, onBack)
            BasicText(title, modifier = Modifier.weight(1f), style = TextStyle(color = GColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
            // Optional extra control (for example the language switch) just before the crop button
            extra?.invoke()
            if (onSearch != null) {
                val searchShape = RoundedCornerShape(14.dp)
                Box(
                    Modifier.size(36.dp).clip(searchShape).background(GColors.Surface).clickable(onClick = onSearch),
                    contentAlignment = Alignment.Center,
                ) { SvgIcon(listOf("M11 4a7 7 0 1 0 0.01 0", "M20 20l-4-4"), 19.dp, ambText, 2f) }
            }
            // One box with the page capture, the help (?) and the language switch, thin lines between them
            val boxShape = RoundedCornerShape(14.dp)
            val line = GColors.TextSecondary.copy(alpha = 0.5f)
            Row(
                Modifier.height(36.dp).clip(boxShape).background(GColors.Surface),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FullSnapPart(Modifier.size(width = 32.dp, height = 36.dp))
                // The how-to videos of this page (drawn in code): between the capture button and the help (?)
                if (videos.isNotEmpty()) {
                    Box(Modifier.width(1.dp).height(18.dp).background(line))
                    Box(Modifier.size(width = 32.dp, height = 36.dp).clickable { videoOpen = true }, contentAlignment = Alignment.Center) {
                        SvgIcon(listOf("M12 3a9 9 0 1 0 0.01 0", "M10 8.5l5.5 3.5-5.5 3.5z"), 19.dp, ambText, 1.8f)
                    }
                }
                if (!help.isNullOrEmpty()) {
                    Box(Modifier.width(1.dp).height(18.dp).background(line))
                    Box(
                        Modifier.size(width = 32.dp, height = 36.dp).background(if (open) GColors.Amber else Color.Transparent).clickable { open = !open },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText("?", style = TextStyle(color = if (open) GColors.Ink else ambText, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                    }
                }
                Box(Modifier.width(1.dp).height(18.dp).background(line))
                // Switches the language of this page only, between English and Bangla
                Box(
                    Modifier.size(width = 32.dp, height = 36.dp).clickable { UiSettings.pageLang = !UiSettings.shownBangla },
                    contentAlignment = Alignment.Center,
                ) {
                    SvgIcon(listOf("M12 3a9 9 0 1 0 0.01 0", "M3 12h18", "M12 3c3 3.5 3 14.5 0 18", "M12 3c-3 3.5-3 14.5 0 18"), 19.dp, ambText, 1.8f)
                }
            }
        }
        if (videoOpen && videos.isNotEmpty()) HowListDialog(videos) { videoOpen = false }
        if (open && !help.isNullOrEmpty()) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(GColors.Surface).padding(12.dp)) {
                BasicText(help, style = TextStyle(color = GColors.TextPrimary, fontSize = 14.sp, fontFamily = InterFamily))
            }
        }
    }
}

/**
 * The options of a tool as one row of four columns. With more than four options the last column is the More
 * button that opens the full list; the chosen option always stays visible.
 */
@Composable
internal fun ToolChips(titles: List<String>, selected: Int, picker: MutableState<Boolean>? = null, onSelect: (Int) -> Unit) {
    // The state of the full list can be owned by the page (its header search icon opens it too)
    val own = remember { mutableStateOf(false) }
    val pickerState = picker ?: own
    val pickerOpen = pickerState.value
    val onPicker: (Boolean) -> Unit = { pickerState.value = it }
    val ring = GColors.TextSecondary.copy(alpha = 0.5f)
    var pickQuery by remember { mutableStateOf("") }
    val cells = ChipGrid.visible(titles.size, selected) + (if (ChipGrid.hasPicker(titles.size)) listOf(-1) else emptyList())
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        cells.chunked(ChipGrid.COLUMNS).forEach { rowCells ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowCells.forEach { idx ->
                    val shape = RoundedCornerShape(12.dp)
                    if (idx < 0) {
                        Box(
                            Modifier.weight(1f).height(36.dp).clip(shape).background(GColors.Surface).border(1.5.dp, GColors.Amber, shape)
                                .clickable { onPicker(true) },
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                t("More", "আরও"), maxLines = 1,
                                style = TextStyle(color = GColors.AmberText, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily, textAlign = TextAlign.Center),
                            )
                        }
                    } else {
                        val on = idx == selected
                        Box(
                            Modifier.weight(1f).height(36.dp).clip(shape).background(if (on) GColors.Amber else GColors.Surface)
                                .then(if (on) Modifier else Modifier)
                                .clickable { onSelect(idx) }
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                titles[idx], maxLines = 2,
                                style = TextStyle(
                                    color = if (on) GColors.Ink else GColors.TextPrimary, fontSize = 12.sp, lineHeight = 13.sp,
                                    fontWeight = FontWeight.SemiBold, fontFamily = InterFamily, textAlign = TextAlign.Center,
                                ),
                            )
                        }
                    }
                }
                repeat(ChipGrid.COLUMNS - rowCells.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    if (pickerOpen) {
        // The full list as a grid: four columns, as many rows as the options need
        MouseDialog({ onPicker(false); pickQuery = "" }, sidePadding = 12.dp) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(GColors.Surface).blockTaps().padding(10.dp)) {
                // Search the long list by name, the same box as the calculator lists
                CatalogSearch(pickQuery, { pickQuery = it.take(40) }, Modifier.fillMaxWidth(), t("Search a calculator", "ক্যালকুলেটর খুঁজুন"))
                Spacer(Modifier.height(8.dp))
                val found = titles.indices.filter { pickQuery.isBlank() || titles[it].contains(pickQuery.trim(), ignoreCase = true) }
                if (found.isEmpty()) BasicText(t("Nothing found", "কিছু পাওয়া যায়নি"), modifier = Modifier.padding(8.dp), style = label(13, GColors.TextSecondary))
                Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Tiles in the look of the Application manual: an icon over the name, three to a row
                    found.chunked(3).forEach { rowIdx ->
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowIdx.forEach { i ->
                                PageTile(Modifier.weight(1f).fillMaxHeight(), { onPicker(false); pickQuery = ""; onSelect(i) }, selected = i == selected) {
                                    PageTileIcon(kindIcon(titles[i]))
                                    PageTileName(titles[i])
                                }
                            }
                            repeat(3 - rowIdx.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun RowScope.ToolKey(label: String, container: Color, color: Color, size: Int, onClick: () -> Unit) {
    Key(modifier = Modifier.weight(1f), container = container, shape = RoundedCornerShape(12.dp), height = 50.dp, onClick = onClick) {
        KeyLabel(label, size, FontWeight.Medium, color)
    }
}

/**
 * Small number keypad of the tools: digits, dot, 00 and a right column with delete, plus/minus, next and one
 * more key ([lastLabel], drawn with an amber ring).
 */
@Composable
internal fun ToolKeypad(
    onDigit: (String) -> Unit, onDot: () -> Unit, onBack: () -> Unit, onSign: () -> Unit, onNext: () -> Unit,
    lastLabel: String, onLast: () -> Unit,
    onClearAll: (() -> Unit)? = null, onClearField: (() -> Unit)? = null,
) {
    val ambText = GColors.AmberText
    val opBg = if (UiSettings.shownDark) Color(0xFF2A2A2A) else GColors.KeyOperator
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val rows = listOf(listOf("7", "8", "9"), listOf("4", "5", "6"), listOf("1", "2", "3"), listOf("0", ".", "00"))
        rows.forEachIndexed { r, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k -> ToolKey(k, GColors.KeyDigit, GColors.Ink, 24) { if (k == ".") onDot() else onDigit(k) } }
                when (r) {
                    0 -> if (onClearAll == null) ToolKey("⌫", opBg, GColors.TextPrimary, 20, onBack) else
                        // One key in two halves: AC clears every box, the backspace half deletes one sign (held: the whole box)
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Key(modifier = Modifier.weight(1f), container = opBg, shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 3.dp, bottomEnd = 3.dp), height = 50.dp, onClick = onClearAll) {
                                KeyLabel("AC", 15, FontWeight.Bold, ambText)
                            }
                            Key(modifier = Modifier.weight(1f), container = opBg, shape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 12.dp, bottomEnd = 12.dp), height = 50.dp, onClick = onBack, onLongClick = onClearField) {
                                KeyLabel("⌫", 18, FontWeight.Medium, GColors.TextPrimary)
                            }
                        }
                    1 -> ToolKey("±", opBg, GColors.TextPrimary, 24, onSign)
                    2 -> ToolKey(t("Next", "পরের"), opBg, ambText, 16, onNext)
                    else -> Key(modifier = Modifier.weight(1f), container = GColors.Surface, shape = RoundedCornerShape(12.dp), height = 50.dp, onClick = onLast) {
                        Box(Modifier.fillMaxSize().border(2.dp, GColors.Amber, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            KeyLabel(lastLabel, 16, FontWeight.Bold, ambText)
                        }
                    }
                }
            }
        }
    }
}

/** A small outlined text button (for example "Delete row"). */
@Composable
internal fun ToolPill(label: String, onClick: () -> Unit) {
    val ring = GColors.TextSecondary.copy(alpha = 0.5f)
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier.height(28.dp).clip(shape).clickable(onClick = onClick).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
    }
}
