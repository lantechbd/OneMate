package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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

/** v0.1.451: one line a page adds to the three-dot menu of its header. */
internal class HeaderAction(val label: String, val icon: List<String>, val act: () -> Unit)

/**
 * Header of a tool: a back button, the title and, when [help] is given, a ? button that shows or hides the help text.
 * With [onSearch] a small box with only a search icon sits before the capture/help/language box, on the title line.
 */
@Composable
internal fun ToolHeader(title: String, onBack: () -> Unit, help: String? = null, onSearch: (() -> Unit)? = null, howTo: List<HowEntry>? = null, refIcon: Boolean = true, onExport: (() -> Unit)? = null, showBack: Boolean = true, extra: (@Composable () -> Unit)? = null, onPages: (() -> Unit)? = null, oneBox: Boolean = false, warnLit: Boolean = false, plainBack: Boolean = false, menu: Boolean = false, more: List<HeaderAction> = emptyList(), foot: Int = 8) {
    val ambText = GColors.AmberText
    val ring = GColors.TextSecondary.copy(alpha = 0.5f)
    // v0.1.455: search, language and the three dots in every look, so Favorite, Pin, Shortcut and Reset are there too. The dark looks had up to
    // six small boxes on this line, which left two letters of the title. Electrical, Electronics and CNC keep their own line (oneBox)
    @Suppress("NAME_SHADOWING") val menu = menu || !oneBox
    @Suppress("NAME_SHADOWING") val onPages = onPages ?: if (menu) ({ PageChooser.show() }) else null
    var open by remember { mutableStateOf(false) }
    var videoOpen by remember { mutableStateOf(false) }
    // A tool without its own how-to list gets the shared one found from its help text
    val videos = howTo ?: howFor(howKeyOf(help))
    // The language chosen with the globe belongs to this page only: leaving the page puts the app language back
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { UiSettings.pageLang = null } }
    // v0.1.455 (the owner's rule): every page can be saved as a picture or PDF. A page without a download of its own gives what it shows
    val ownPage = remember { ChromePage() }
    val headTop = remember { FloatArray(1) }
    val download: () -> Unit = onExport ?: { ownPage.exportOpen = true }
    if (onExport == null) ScreenExport(ownPage, title) { headTop[0] }
    // The extra bottom padding doubles the gap between the header and the first row of the page ([foot], in dp)
    Column(Modifier.placedInWindow { pos, _, _ -> headTop[0] = pos.y }.padding(bottom = foot.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // v0.1.222: the back arrow and the icons of the box use the text colour (white on the dark theme)
            val iconInk = GColors.TextPrimary
            // v0.1.309: the three pages with the row of page words have no arrow; the title stands at the left
            // v0.1.379: [plainBack] (Scan page, simple light look, sample E72): a bare arrow and a Medium title
            if (showBack && plainBack) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                    SvgIcon(listOf("M15 5l-7 7 7 7"), 22.dp, iconInk, 1.8f)
                }
            } else if (showBack) ToolArrowButton("M15 6l-6 6 6 6", iconInk, ring, true, onBack)
            // The title always stays on one line: a long name gets smaller letters, then an ellipsis
            val titleSize = if (title.length <= 12) 20 else if (title.length <= 16) 18 else 16
            BasicText(
                title, modifier = Modifier.weight(1f), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                style = TextStyle(color = GColors.TextPrimary, fontSize = (if (plainBack) 21 else titleSize).sp, fontWeight = if (plainBack) FontWeight.Medium else FontWeight.Bold, fontFamily = InterFamily),
            )
            // Optional extra control (for example the language switch) just before the icon box
            extra?.invoke()
            // v0.1.432 (samples MENU-2COL): [menu] = the search icon and a three-dot menu, both without a box. The menu holds
            // v0.1.432.2: Page list, Download (picture / PDF), Notes and warnings, How-to video, Mouse and Help, in that order;
            // the language switch sits outside, between the search and the three dots.
            if (menu) {
                var menuOpen by remember { mutableStateOf(false) }
                var refOpen by remember { mutableStateOf(false) }
                val menuContext = androidx.compose.ui.platform.LocalContext.current
                val drop = with(androidx.compose.ui.platform.LocalDensity.current) { 40.dp.roundToPx() }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // v0.1.432.2: search, language and the three dots side by side, half the earlier gap between them
                    // v0.1.442: a page without its own search uses the page list (it has a search box) so the search icon is always there
                    val searchAct = onSearch ?: onPages
                    if (searchAct != null) Box(Modifier.size(width = 30.dp, height = 40.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = searchAct), contentAlignment = Alignment.Center) {
                        SvgIcon(listOf("M11 4a7 7 0 1 0 0.01 0", "M20 20l-4-4"), 20.dp, iconInk, 1.8f)
                    }
                    // v0.1.454: the language button in place of the globe
                    LangButton()
                    Box(Modifier.size(width = 26.dp, height = 40.dp).clip(RoundedCornerShape(10.dp)).clickable { menuOpen = true }, contentAlignment = Alignment.Center) {
                        androidx.compose.foundation.Canvas(Modifier.size(20.dp)) {
                            val r = 1.9.dp.toPx()
                            for (i in 0..2) drawCircle(iconInk, r, androidx.compose.ui.geometry.Offset(size.width / 2f, size.height * (0.2f + 0.3f * i)))
                        }
                        if (menuOpen) AppPopup(
                            alignment = Alignment.TopEnd, offset = androidx.compose.ui.unit.IntOffset(0, drop),
                            onDismissRequest = { menuOpen = false }, properties = androidx.compose.ui.window.PopupProperties(focusable = true),
                        ) {
                            val shape = RoundedCornerShape(18.dp)
                            // v0.1.455: the paper of the menu follows the look (white letters stood on white in the dark looks)
                            Column(
                                Modifier.widthIn(min = 232.dp).width(androidx.compose.foundation.layout.IntrinsicSize.Max).shadow(14.dp, shape, clip = false).clip(shape)
                                    .background(if (WhiteLook.on) Color.White else GColors.SurfaceHigh).verticalScroll(rememberScrollState()).padding(top = 9.dp, bottom = 7.dp),
                            ) {
                                val pick: (() -> Unit) -> () -> Unit = { act -> { menuOpen = false; act() } }
                                val blue = Kc.blue
                                // v0.1.455 (sample B1): Favorite, Pin and Shortcut stand side by side on top
                                MarkLine { menuOpen = false }
                                // v0.1.451: then the page's own lines
                                more.forEach { a -> ToolMenuRow(a.label, { SvgIcon(a.icon, 20.dp, blue, 1.8f) }, pick(a.act)) }
                                // v0.1.456: the page list is the folder of shortcuts, so it has the sign of the shortcuts
                                if (onPages != null) ToolMenuRow(t("Page list", "পেজের তালিকা"), { SvgIcon(ShortcutIcon, 20.dp, if (WhiteLook.on) WhiteLook.BlueDeep else iconInk, 1.8f) }, pick(onPages))
                                ToolMenuRow(t("Download (picture / PDF)", "ডাউনলোড (ছবি / PDF)"), { SvgIcon(listOf("M12 4v11", "M7 11l5 5 5-5", "M5 20h14"), 20.dp, blue, 1.8f) }, pick(download))
                                if (refIcon) ToolMenuRow(t("Notes and warnings", "নোট ও সতর্কতা"), { SvgIcon(listOf("M12 4L21.5 20H2.5z", "M12 10v4.5", "M12 17.4h.01"), 20.dp, WarnInk, 1.8f) }, pick { refOpen = true })
                                // v0.1.432.1: the how-to videos of the page, when it has any (they were in the old icon box)
                                if (videos.isNotEmpty()) ToolMenuRow(t("How-to video", "ভিডিও"), {
                                    SvgIcon(listOf("M12 3a9 9 0 1 0 0.01 0", "M10 8.5l5.5 3.5-5.5 3.5z"), 20.dp, iconInk, 1.8f)
                                }, pick { videoOpen = true })
                                ToolMenuRow(t("Mouse", "মাউস"), { MouseGlyph(20.dp, if (MouseUi.on) GColors.Amber else iconInk, 1.8f) }, pick {
                                    if (!MouseUi.on) UiSettings.noteMouseOpened(menuContext)
                                    MouseUi.on = !MouseUi.on
                                })
                                if (!help.isNullOrEmpty()) ToolMenuRow(t("Help", "সাহায্য"), {
                                    BasicText("?", style = TextStyle(color = iconInk, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                                }, pick { open = !open })
                                // v0.1.455: the last line, only where there is something to put back
                                Resets.here()?.let { item -> ToolMenuRow(t("Reset this page", "এই পেজ রিসেট"), { SvgIcon(RESET_ICON, 20.dp, blue, 1.8f) }, pick { ResetAsk.open(menuContext, item) }) }
                            }
                        }
                    }
                }
                if (refOpen) RefNoteDialog { refOpen = false }
            }
            // v0.1.252: pages with the Ohm / More row carry the warning icon there; all others carry it here
            if (refIcon && !oneBox && !menu) RefNoteIcon(boxed = true)
            if (!oneBox && !menu) ExportButton(download)
            // v0.1.317: the sign right of the download icon opens the folder of shortcuts (the pages without the row of page words)
            if (onPages != null && !oneBox && !menu) PagesButton(onPages)
            // One box with the search, the how-to videos, the help (?) and the language switch, thin lines between them.
            // The page capture button (FullSnapPart) left this row in v0.1.222; its code stays in ScreenSnap.kt.
            val boxShape = RoundedCornerShape(14.dp)
            val line = GColors.TextSecondary.copy(alpha = 0.5f)
            val hasSearch = onSearch != null
            val hasVideo = videos.isNotEmpty()
            val hasHelp = !help.isNullOrEmpty()
            val cut = GColors.TextSecondary.copy(alpha = 0.5f)
            if (!menu) Row(
                Modifier.height(36.dp).clip(boxShape).background(GColors.Surface),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // v0.1.323: [oneBox] puts the warning, the download and the pages icons (all amber since v0.1.325) into this box with the ? and the globe
                if (oneBox) {
                    if (refIcon) {
                        RefNoteIcon(tint = WarnInk, cell = true)
                        Box(Modifier.width(1.dp).height(18.dp).background(cut))
                    }
                    run {
                        Box(Modifier.size(width = 38.dp, height = 36.dp).clickable(onClick = download), contentAlignment = Alignment.Center) {
                            SvgIcon(listOf("M12 4v11", "M7 11l5 5 5-5", "M5 20h14"), 20.dp, WhiteLook.Accent, if (WhiteLook.on) 1.8f else 2f)
                        }
                        Box(Modifier.width(1.dp).height(18.dp).background(cut))
                    }
                    if (onPages != null) {
                        Box(Modifier.size(width = 38.dp, height = 36.dp).clickable(onClick = onPages), contentAlignment = Alignment.Center) {
                            SvgIcon(ShortcutIcon, 20.dp, if (WhiteLook.on) WhiteLook.BlueDeep else WhiteLook.Accent, if (WhiteLook.on) SHORTCUT_LINE else 2f) // v0.1.456: the sign of the shortcuts
                        }
                        Box(Modifier.width(1.dp).height(18.dp).background(cut))
                    }
                }
                if (onSearch != null) {
                    Box(Modifier.size(width = 32.dp, height = 36.dp).clickable(onClick = onSearch), contentAlignment = Alignment.Center) {
                        SvgIcon(listOf("M11 4a7 7 0 1 0 0.01 0", "M20 20l-4-4"), 19.dp, iconInk, if (WhiteLook.on) 1.8f else 2f)
                    }
                }
                // The how-to videos of this page (drawn in code)
                if (hasVideo) {
                    if (hasSearch) Box(Modifier.width(1.dp).height(18.dp).background(line))
                    Box(Modifier.size(width = 32.dp, height = 36.dp).clickable { videoOpen = true }, contentAlignment = Alignment.Center) {
                        SvgIcon(listOf("M12 3a9 9 0 1 0 0.01 0", "M10 8.5l5.5 3.5-5.5 3.5z"), 19.dp, iconInk, 1.8f)
                    }
                }
                if (hasHelp) {
                    if (hasSearch || hasVideo) Box(Modifier.width(1.dp).height(18.dp).background(line))
                    Box(
                        Modifier.size(width = 32.dp, height = 36.dp).background(if (open) AccentFill else Color.Transparent).clickable { open = !open },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText("?", style = TextStyle(color = if (open) AccentInk else iconInk, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                    }
                }
                if (hasSearch || hasVideo || hasHelp) Box(Modifier.width(1.dp).height(18.dp).background(line))
                // Switches the language of this page only, between English and Bangla
                Box(
                    Modifier.size(width = 32.dp, height = 36.dp).clickable { UiSettings.pageLang = !UiSettings.shownBangla },
                    contentAlignment = Alignment.Center,
                ) {
                    SvgIcon(listOf("M12 3a9 9 0 1 0 0.01 0", "M3 12h18", "M12 3c3 3.5 3 14.5 0 18", "M12 3c-3 3.5-3 14.5 0 18"), 19.dp, iconInk, 1.8f)
                }
                // v0.1.334: the on-screen mouse comes out with one tap on every tool page, and goes away with the next tap
                Box(Modifier.width(1.dp).height(18.dp).background(line))
                val mouseContext = androidx.compose.ui.platform.LocalContext.current
                Box(
                    Modifier.size(width = 32.dp, height = 36.dp).clickable {
                        if (!MouseUi.on) UiSettings.noteMouseOpened(mouseContext)
                        MouseUi.on = !MouseUi.on
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    MouseGlyph(19.dp, if (MouseUi.on) GColors.Amber else iconInk, 1.8f)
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

/** v0.1.432: one line of the header's three-dot menu: an icon in a 22 dp box and the words. */
@Composable
private fun ToolMenuRow(label: String, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(44.dp).clickable(onClick = onClick).padding(start = 14.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) { icon() }
        BasicText(label, maxLines = 1, softWrap = false, style = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontFamily = InterFamily))
    }
}

/**
 * The options of a tool as one row of four columns. With more than four options the last column is the More
 * button that opens the full list; the chosen option always stays visible.
 */
@Composable
internal fun ToolChips(titles: List<String>, selected: Int, picker: MutableState<Boolean>? = null, compact: Boolean = false, omega: Boolean = false, onExport: (() -> Unit)? = null, hideBox: Boolean = false, onSelect: (Int) -> Unit) {
    // The state of the full list can be owned by the page (its header search icon opens it too)
    val own = remember { mutableStateOf(false) }
    val pickerState = picker ?: own
    val pickerOpen = pickerState.value
    val onPicker: (Boolean) -> Unit = { pickerState.value = it }
    val ring = GColors.TextSecondary.copy(alpha = 0.5f)
    var pickQuery by remember { mutableStateOf("") }
    val cells = ChipGrid.visible(titles.size, selected)
    // v0.1.222: the options sit together in one capsule; the full list opens from a separate icon button
    // v0.1.248: [compact] pages with a long list show only the open tool's name and one wide "More" button
    // v0.1.249: the selected-tool name and the More button are light blue
    val ChipBlue = androidx.compose.ui.graphics.Color(0xFF7CC4FF)
    val compactRow = compact && ChipGrid.hasPicker(titles.size)
    // v0.1.255: on a narrow screen the small icon inside More goes first; on a very narrow one the export button moves into the list
    val screenDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val tight = screenDp < 350
    val veryTight = screenDp < 310
    if (compactRow && WhiteLook.on) {
        // v0.1.382 (samples E87 to E90): the open tool's name in a soft blue chip on the left; the warning, the export and the
        // menu sign (three lines) of the tool list together in one light box on the right (no "More" word)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.widthIn(min = 72.dp, max = 210.dp).height(38.dp).clip(RoundedCornerShape(19.dp)).background(Color(0xFFE3ECFD))
                    .clickable { onPicker(true) }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (omega) BasicText("Ω", style = TextStyle(color = Color(0xFF2F6FDB), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                BasicText(
                    titles.getOrElse(selected) { "" }, modifier = Modifier.weight(1f, fill = false), maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    style = TextStyle(color = Color(0xFF2F6FDB), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                )
            }
            Spacer(Modifier.weight(1f))
            val divider: @Composable () -> Unit = { Box(Modifier.width(1.dp).height(16.dp).background(Color(0xFFE3E6EA))) }
            // v0.1.433: [hideBox] = the header's three-dot menu already holds the warning, the download and the list
            if (!hideBox) Row(
                Modifier.height(38.dp).clip(RoundedCornerShape(19.dp)).background(Color(0xFFFBFBFC)).padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RefNoteIcon(cell = true)
                if (onExport != null) {
                    divider()
                    Box(Modifier.size(width = 38.dp, height = 36.dp).clickable(onClick = onExport), contentAlignment = Alignment.Center) {
                        SvgIcon(listOf("M12 4v11", "M7 11l5 5 5-5", "M5 20h14"), 20.dp, WhiteLook.Accent, if (WhiteLook.on) 1.8f else 2f)
                    }
                }
                divider()
                Box(Modifier.size(width = 38.dp, height = 36.dp).clickable { onPicker(true) }, contentAlignment = Alignment.Center) {
                    SvgIcon(listOf("M4 3h7v8H4z", "M13 3h7v8h-7z", "M4 13h7v8H4z", "M13 13h7v8h-7z"), 19.dp, Color(0xFF4A4F59), 1.4f)
                }
            }
        }
    } else if (compactRow) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val box = RoundedCornerShape(14.dp)
            // The name box takes the free room; a long name gets an ellipsis
            Box(Modifier.weight(1f)) {
                Box(
                    Modifier.widthIn(min = 72.dp, max = 210.dp).height(40.dp).clip(box).background(GColors.Surface)
                        .clickable { onPicker(true) }.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // v0.1.253: the Ohm page shows an omega sign before the name
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (omega) BasicText("Ω", style = TextStyle(color = ChipBlue, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                        BasicText(
                            titles.getOrElse(selected) { "" }, modifier = Modifier.weight(1f, fill = false), maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            style = TextStyle(color = ChipBlue, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                        )
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            // v0.1.255: the reference-only warning icon and the export icon, each in a small rounded box (no outline)
            RefNoteIcon(boxed = true)
            if (onExport != null && !veryTight) {
                Spacer(Modifier.width(6.dp))
                ExportButton(onExport)
            }
            Spacer(Modifier.width(6.dp))
            Row(
                Modifier.widthIn(min = if (tight) 72.dp else 104.dp).height(40.dp).clip(box).background(GColors.Surface).clickable { onPicker(true) }.padding(horizontal = if (tight) 12.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            ) {
                BasicText(t("More", "আরও"), style = TextStyle(color = ChipBlue, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                if (!tight) SvgIcon(listOf("M4 4h6v6h-6z", "M14 4h6v6h-6z", "M4 14h6v6h-6z", "M14 14h6v6h-6z"), 18.dp, ChipBlue, 2f)
            }
        }
    } else if (cells.isNotEmpty()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val capsule = RoundedCornerShape(14.dp)
            Row(
                // v0.1.435: in the light look the tab row is a white block with a soft shadow (sample QR-DATE-NEW)
                (if (WhiteLook.on) Modifier.weight(1f).height(44.dp).whiteSoft(capsule).clip(capsule).background(Color.White).padding(4.dp)
                else Modifier.weight(1f).height(40.dp).clip(capsule).background(GColors.Surface).padding(3.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                cells.forEach { idx ->
                    val on = idx == selected
                    val shape = RoundedCornerShape(11.dp)
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(shape).background(if (on) (if (WhiteLook.on) WhiteLook.EqSoft else AccentFill) else Color.Transparent)
                            .clickable { onSelect(idx) }
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            titles[idx], maxLines = 2,
                            style = TextStyle(
                                color = if (on) (if (WhiteLook.on) WhiteLook.BlueDeep else AccentInk) else GColors.TextPrimary.copy(alpha = 0.8f), fontSize = 12.sp, lineHeight = 13.sp,
                                fontWeight = FontWeight.SemiBold, fontFamily = InterFamily, textAlign = TextAlign.Center,
                            ),
                        )
                    }
                }
            }
            if (ChipGrid.hasPicker(titles.size)) {
                // "More": four small squares, opens the full list
                Box(
                    Modifier.size(40.dp).clip(capsule).background(GColors.Surface).clickable { onPicker(true) },
                    contentAlignment = Alignment.Center,
                ) {
                    SvgIcon(listOf("M4 4h6v6h-6z", "M14 4h6v6h-6z", "M4 14h6v6h-6z", "M14 14h6v6h-6z"), 18.dp, if (WhiteLook.on) WhiteLook.Accent else GColors.AmberText, if (WhiteLook.on) 1.8f else 2f)
                }
            }
        }
    }
    if (pickerOpen) {
        // The full list as a grid: four columns, as many rows as the options need
        MouseDialog({ onPicker(false); pickQuery = "" }, sidePadding = 12.dp) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(if (WhiteLook.on) 22.dp else 18.dp)).background(if (WhiteLook.on) Color(0xFFF6F8FB) else GColors.Surface).blockTaps().padding(if (WhiteLook.on) 14.dp else 10.dp)) {
                if (veryTight && onExport != null) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).clickable { onPicker(false); pickQuery = ""; onExport() }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SvgIcon(listOf("M12 4v11", "M7 11l5 5 5-5", "M5 20h14"), 20.dp, WhiteLook.Accent, if (WhiteLook.on) 1.8f else 2.2f)
                        BasicText(t("Export page", "পেজ এক্সপোর্ট"), style = TextStyle(color = GColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                    }
                    Spacer(Modifier.height(8.dp))
                }
                // Search the long list by name, the same box as the calculator lists
                CatalogSearch(pickQuery, { pickQuery = it.take(40) }, Modifier.fillMaxWidth(), t("Search a calculator", "ক্যালকুলেটর খুঁজুন"), lightPill = WhiteLook.on)
                Spacer(Modifier.height(if (WhiteLook.on) 12.dp else 8.dp))
                val found = titles.indices.filter { pickQuery.isBlank() || titles[it].contains(pickQuery.trim(), ignoreCase = true) }
                if (found.isEmpty()) BasicText(t("Nothing found", "কিছু পাওয়া যায়নি"), modifier = Modifier.padding(8.dp), style = label(13, GColors.TextSecondary))
                Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // v0.1.443 (sample PICKER-NEW): light look = two white cards to a row, a soft blue icon box and the name;
                    // the chosen one is soft blue with a blue name
                    if (WhiteLook.on) found.chunked(2).forEach { rowIdx ->
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowIdx.forEach { i ->
                                val on = i == selected
                                val card = RoundedCornerShape(14.dp)
                                Row(
                                    Modifier.weight(1f).fillMaxHeight().heightIn(min = 52.dp).then(if (on) Modifier else Modifier.whiteSoft(card)).clip(card)
                                        .background(if (on) WhiteLook.EqSoft else Color.White).clickable { onPicker(false); pickQuery = ""; onSelect(i) }.padding(11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(if (on) Color.White else WhiteLook.EqSoft), contentAlignment = Alignment.Center) {
                                        SvgIcon(kindIcon(titles[i]), 17.dp, WhiteLook.BlueDeep, 1.5f)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    // The name wraps (never smaller)
                                    BasicText(titles[i], maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = TextStyle(color = if (on) WhiteLook.BlueDeep else Color(0xFF22252B), fontSize = 13.sp, lineHeight = 16.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, fontFamily = InterFamily))
                                }
                            }
                            if (rowIdx.size < 2) Spacer(Modifier.weight(1f))
                        }
                    } else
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
    onClearAll: (() -> Unit)? = null, onClearField: (() -> Unit)? = null, last: Boolean = false,
) {
    val ambText = NumPadLook.clearInk()
    val opBg = NumPadLook.opBg(Color(0xFF2A2A2A))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val rows = listOf(listOf("7", "8", "9"), listOf("4", "5", "6"), listOf("1", "2", "3"), listOf("0", ".", "00"))
        rows.forEachIndexed { r, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k -> ToolKey(k, NumPadLook.digitBg(), NumPadLook.digitInk(), 24) { if (k == ".") onDot() else onDigit(k) } }
                when (r) {
                    0 -> if (onClearAll == null) ToolKey("⌫", opBg, if (WhiteLook.on) NumPadLook.Red else GColors.TextPrimary, 20, onBack) else
                        // One key in two halves: AC clears every box, the backspace half deletes one sign (held: the whole box)
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Key(modifier = Modifier.weight(1f), container = opBg, shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 3.dp, bottomEnd = 3.dp), height = 50.dp, onClick = onClearAll) {
                                KeyLabel("AC", 15, FontWeight.Bold, ambText)
                            }
                            Key(modifier = Modifier.weight(1f), container = opBg, shape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 12.dp, bottomEnd = 12.dp), height = 50.dp, onClick = onBack, onLongClick = onClearField) {
                                KeyLabel("⌫", 18, FontWeight.Medium, if (WhiteLook.on) NumPadLook.Red else GColors.TextPrimary)
                            }
                        }
                    1 -> ToolKey("±", opBg, NumPadLook.signInk(), 24, onSign)
                    // v0.1.457: on the last box the key puts the keypad away
                    2 -> ToolKey(if (last) t("Done", "শেষ") else t("Next", "পরের"), NumPadLook.nextBg(opBg), NumPadLook.nextInk(GColors.AmberText), 16, onNext)
                    else -> Key(modifier = Modifier.weight(1f), container = if (WhiteLook.on) WhiteLook.Num else GColors.Surface, shape = RoundedCornerShape(12.dp), height = 50.dp, onClick = onLast) {
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).chosen(true), contentAlignment = Alignment.Center) {
                            KeyLabel(lastLabel, 16, FontWeight.Bold, NumPadLook.doneInk())
                        }
                    }
                }
            }
        }
    }
}

/**
 * The lower number keypad of the typed-number tools (v0.1.222): digits, dot and 00 in three columns and a fourth column
 * with delete, AC and a tall Next key. With [onSign] the AC key shares its place with a plus/minus key.
 * The keys are laid out column by column, so all four columns get exactly the same width.
 */
@Composable
internal fun ToolKeypadCompact(
    onDigit: (String) -> Unit, onDot: () -> Unit, onBack: () -> Unit, onNext: () -> Unit,
    onClearAll: () -> Unit, onClearField: () -> Unit, dotLabel: String = ".", onSign: (() -> Unit)? = null, last: Boolean = false,
) {
    val light = WhiteLook.on
    val ambText = NumPadLook.clearInk()
    val opBg = NumPadLook.opBg(Color(0xFF1E1E1E))
    val keyHeight = 46.dp
    val gap = 8.dp
    // v0.1.384: rounder keys in the light look (sample E95-B)
    val shape = RoundedCornerShape(if (light) 14.dp else 12.dp)
    // v0.1.259: no 00 key; AC sits at the bottom of the third digit column, CE under the delete key, and the page has no extra close bar
    // v0.1.446.1: keypadTouch keeps the keypad open while its keys are pressed
    Row(Modifier.fillMaxWidth().keypadTouch(), horizontalArrangement = Arrangement.spacedBy(gap)) {
        // v0.1.438: [dotLabel] names the key under 2 ("00" on Base-N, which has no decimals); it still calls onDot
        listOf(listOf("7", "4", "1", "0"), listOf("8", "5", "2", dotLabel), listOf("9", "6", "3", "AC")).forEach { column ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
                column.forEach { key ->
                    if (key == "AC") {
                        Key(modifier = Modifier.fillMaxWidth(), container = opBg, shape = shape, height = keyHeight, onClick = onClearAll) {
                            KeyLabel("AC", 15, FontWeight.Bold, ambText)
                        }
                    } else {
                        Key(modifier = Modifier.fillMaxWidth(), container = NumPadLook.digitBg(), shape = shape, height = keyHeight, onClick = { if (key == dotLabel) onDot() else onDigit(key) }) {
                            KeyLabel(key, 22, if (light) FontWeight.Normal else FontWeight.Medium, NumPadLook.digitInk())
                        }
                    }
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
            // Delete one sign; held: the whole box
            Key(modifier = Modifier.fillMaxWidth(), container = opBg, shape = shape, height = keyHeight, onClick = onBack, onLongClick = onClearField) {
                if (light) SvgIcon(listOf("M21 5H9l-6 7 6 7h12z", "M17 9l-6 6", "M11 9l6 6"), 22.dp, NumPadLook.Red, 1.8f)
                else KeyLabel("⌫", 18, FontWeight.Medium, ambText)
            }
            // CE clears the box that is being typed in; AC (bottom of the digits) clears every box
            // v0.1.433: the light look keeps the one CE key of the Electrical page; on a page with negative numbers a long
            // press on CE changes the sign (the ± key is no longer drawn there)
            if (onSign == null || light) {
                Key(modifier = Modifier.fillMaxWidth(), container = opBg, shape = shape, height = keyHeight, onClick = onClearField, onLongClick = onSign) {
                    KeyLabel("CE", 15, FontWeight.Bold, ambText)
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Key(modifier = Modifier.weight(1f), container = opBg, shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 3.dp, bottomEnd = 3.dp), height = keyHeight, onClick = onClearField) {
                        KeyLabel("CE", 14, FontWeight.Bold, ambText)
                    }
                    Key(modifier = Modifier.weight(1f), container = opBg, shape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 12.dp, bottomEnd = 12.dp), height = keyHeight, onClick = onSign) {
                        KeyLabel("±", 20, FontWeight.Medium, NumPadLook.signInk())
                    }
                }
            }
            // Next: as tall as two keys and the gap between them
            Key(modifier = Modifier.fillMaxWidth(), container = if (light) NumPadLook.NextSoft else GColors.Amber, shape = shape, height = keyHeight * 2 + gap, onClick = onNext) {
                // v0.1.457: [last] = there is no box after this one: the key puts the keypad away and says so
                if (light && last) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SvgIcon(listOf("M5 12.5l4.5 4.5L19 7.5"), 22.dp, WhiteLook.BlueDeep, 2.2f)
                    KeyLabel(t("Done", "শেষ"), 15, FontWeight.SemiBold, WhiteLook.BlueDeep)
                } else if (light) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    KeyLabel(t("Next", "পরের"), 16, FontWeight.SemiBold, WhiteLook.BlueDeep)
                    SvgIcon(listOf("M5 12h14", "M13 6l6 6-6 6"), 16.dp, WhiteLook.BlueDeep, 2f)
                } else KeyLabel(if (last) t("Done", "শেষ") else t("Next", "পরের"), 16, FontWeight.Bold, GColors.Ink)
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
