package com.lantechbd.onemate.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The 20 looks of the Settings page (from the OneMate Settings design sheet); each one has a dark and a light form. */
internal object SettingsThemes {
    const val COUNT = 20
    /** Number 2, "Grouped list", for both the dark and the light theme. */
    const val DEFAULT = 1
    /** Number 13, "Two-column cards", the look that goes with the themes that show Settings as tiles. */
    const val TILES = 12

    private val names = listOf(
        "Profile hub" to "প্রোফাইল হাব", "Grouped list" to "গ্রুপড লিস্ট", "Control centre" to "কন্ট্রোল সেন্টার", "Bento grid" to "Bento গ্রিড",
        "Side rail" to "সাইড রেল", "Setup dashboard" to "সেটআপ ড্যাশবোর্ড", "Tab layout" to "ট্যাব লেআউট", "Accordion" to "অ্যাকর্ডিয়ন",
        "Live preview" to "লাইভ প্রিভিউ", "Favorites + All" to "Favorites + All", "Category carousel" to "ক্যাটাগরি ক্যারোসেল", "Search first" to "সার্চ-ফার্স্ট",
        "Two-column cards" to "দুই কলাম কার্ড", "Timeline" to "টাইমলাইন", "Category cards" to "ক্যাটাগরি কার্ড", "Round icon grid" to "গোল আইকন গ্রিড",
        "Coloured tiles" to "রঙিন টাইল", "Joined list" to "জোড়া লিস্ট", "Bottom sheet" to "বটম শিট", "Minimal text" to "মিনিমাল টেক্সট",
    )

    /** Name with its number, e.g. "2. Grouped list". */
    fun name(i: Int): String {
        val k = i.coerceIn(0, COUNT - 1)
        return t("${k + 1}. ${names[k].first}", "${bnDigits(k + 1)}. ${names[k].second}")
    }

    private fun bnDigits(n: Int): String = n.toString().map { c -> if (c in '0'..'9') '০' + (c - '0') else c }.joinToString("")
}

/** One entry of the Settings page: the app's own icon and gradient colours. */
internal class SetTileInfo(val id: String, val name: String, val icon: List<String>, val from: Long, val to: Long)

/** What the page knows about the user, for the looks that show a state (on/off, setup steps, values). */
internal class SetThemeState(
    val values: Map<String, String>,
    val signedIn: Boolean,
    val hasPin: Boolean,
    val hasProfile: Boolean,
    // v0.1.380: who is signed in, for the profile card of the light look
    val name: String = "",
    val photo: String = "",
    val status: String = "",
)

/** The colours of the design sheet: card, line and the three tints; text and accent follow the app. */
private class SetPal(val dark: Boolean) {
    private val skinned = SKINS[UiSettings.shownSkin] != null
    val card: Color = if (skinned) GColors.Surface else if (dark) Color(0xFF1C1D22) else Color.White
    val line: Color = if (skinned) GColors.SurfaceHigh else if (dark) Color(0xFF2E3037) else Color(0xFFE1E3EA)
    val fg: Color = GColors.TextPrimary
    val sub: Color = if (skinned) GColors.TextSecondary else if (dark) Color(0xFFA9ABB3) else Color(0xFF5D606B)
    val accent: Color = SetAmberText
    val tintA: Color = if (dark) Color(0xFF2A2118) else Color(0xFFFDF0DA)
    val tintB: Color = if (dark) Color(0xFF241D38) else Color(0xFFEEE7FD)
    val tintC: Color = if (dark) Color(0xFF12302D) else Color(0xFFE0F4F0)
}

private val VIOLET = Color(0xFF7C3AED)

/** The six groups of the design sheet, by tile id. */
private val SET_GROUPS: List<Pair<Words, List<String>>> = listOf(
    Words("ACCOUNT", "অ্যাকাউন্ট") to listOf("account", "saved"),
    Words("PERSONALIZE", "পার্সোনালাইজ") to listOf("look", "theme", "language", "homeStyle", "pages", "stamp"),
    Words("INPUT", "ইনপুট") to listOf("keyStyle", "keypad", "mouse") + (if (Features.measure) listOf("measure") else emptyList()) + "results",
    Words("SECURITY & DATA", "সিকিউরিটি ও ডেটা") to listOf("pin", "backup", "sync", "data"),
    Words("HELP", "সাহায্য") to listOf("support", "feedback", "about"),
    Words("MORE", "আরও") to listOf("log", "bin", "defaultAll", "developer"),
)
private val SET_ALL: List<String> = SET_GROUPS.flatMap { it.second }


private const val SET_ARROW = "›"

/** What the building blocks of the looks share: the colours, the entries by id and the tap action. */
private class SetCtx(
    val p: SetPal, val byId: Map<String, SetTileInfo>, val onTap: (String) -> Unit,
    val openIds: Set<String>, val panel: @Composable (String) -> Unit,
) {
    fun info(id: String): SetTileInfo? = byId[id]
}

/** True inside a grid line: the open settings then go under the whole line, not under the narrow cell. */
private val LocalInGrid = staticCompositionLocalOf { false }

/** The settings of the open tiles among [ids]; they slide open under the entry. */
@Composable
private fun SetCtx.Panel(ids: List<String>) {
    // Every open tile keeps its own panel: opening another one closes nothing
    ids.filter { it in openIds }.forEach { id ->
        key(id) {
            val shown = remember { MutableTransitionState(false).apply { targetState = true } }
            AnimatedVisibility(visibleState = shown, enter = expandVertically() + fadeIn()) {
                Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp)) { panel(id) }
            }
        }
    }
}

/** Items in a line of a grid: no settings under a cell; they open under the whole line. */
@Composable
private fun SetCtx.GridLine(ids: List<String>, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalInGrid provides true) { content() }
    Panel(ids)
}

@Composable
private fun SetCtx.Head(text: String) {
    BasicText(text, modifier = Modifier.padding(top = 3.dp, bottom = 5.dp), style = TextStyle(color = p.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
}

@Composable
private fun SetCtx.Badge(i: SetTileInfo, size: Dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(Color(i.from), Color(i.to)))),
        contentAlignment = Alignment.Center,
    ) { SvgIcon(i.icon, 19.dp, Color.White, 1.9f) }
}

/** A line: icon box, name and a value at the right end. */
@Composable
private fun SetCtx.Line(
    id: String, h: Dp, modifier: Modifier = Modifier, value: String = SET_ARROW, name: String? = null, bg: Color = p.card, edge: Color = p.line,
    radius: Dp = 14.dp, font: Int = 14, gap: Dp = 10.dp, padH: Dp = 12.dp, bold: Boolean = false, onClick: (() -> Unit)? = null,
) {
    val open = id.isNotEmpty() && id in openIds
    if (id.isEmpty() || LocalInGrid.current) {
        LineRow(id, h, modifier, if (open) "⌄" else value, name, bg, if (open) SetAmber else edge, radius, font, gap, padH, bold, onClick)
    } else Column(modifier) {
        LineRow(id, h, Modifier.fillMaxWidth(), if (open) "⌄" else value, name, bg, if (open) SetAmber else edge, radius, font, gap, padH, bold, onClick)
        Panel(listOf(id))
    }
}

@Composable
private fun SetCtx.LineRow(
    id: String, h: Dp, modifier: Modifier, value: String, name: String?, bg: Color, edge: Color,
    radius: Dp, font: Int, gap: Dp, padH: Dp, bold: Boolean, onClick: (() -> Unit)?,
) {
    val i = info(id)
    val shape = RoundedCornerShape(radius)
    // With an icon box the gap above and below it is the same as the gap at its left (rows up to 56 dp tall)
    val hasBadge = i != null && name == null
    val rowH = if (hasBadge) maxOf(h, 30.dp + padH * 2).let { if (it > 56.dp) h else it } else h
    val sideGap = if (hasBadge && rowH <= 56.dp) (rowH - 30.dp) / 2 else padH
    Row(
        modifier.height(rowH).clip(shape).background(bg).then(if (edge == p.line) Modifier else Modifier).clickable { if (onClick != null) onClick() else onTap(id) }.padding(horizontal = sideGap),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        if (i != null && name == null) Badge(i, 30.dp)
        BasicText(
            name ?: i?.name.orEmpty(), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = TextStyle(color = p.fg, fontSize = font.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontFamily = InterFamily),
        )
        if (value.isNotEmpty()) BasicText(value, maxLines = 1, style = TextStyle(color = p.sub, fontSize = 12.sp, fontFamily = InterFamily))
    }
}

/** A tile: icon box above the name. */
@Composable
private fun SetCtx.Tile(
    id: String, h: Dp, modifier: Modifier = Modifier, bg: Color = p.card, edge: Color = p.line, radius: Dp = 16.dp,
    font: Int = 13, fg: Color = p.fg, big: Boolean = false,
) {
    val open = id in openIds
    val edgeNow = if (open) SetAmber else edge
    if (LocalInGrid.current) TileBox(id, h, modifier, bg, edgeNow, radius, font, fg, big)
    else Column(modifier) {
        TileBox(id, h, Modifier.fillMaxWidth(), bg, edgeNow, radius, font, fg, big)
        Panel(listOf(id))
    }
}

@Composable
private fun SetCtx.TileBox(id: String, h: Dp, modifier: Modifier, bg: Color, edge: Color, radius: Dp, font: Int, fg: Color, big: Boolean) {
    val i = info(id) ?: return
    val shape = RoundedCornerShape(radius)
    Column(
        modifier.height(h).clip(shape).background(bg).then(if (edge == p.line) Modifier else Modifier).clickable { onTap(id) }.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        Badge(i, 34.dp)
        BasicText(
            i.name, maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = TextStyle(color = fg, fontSize = (if (big) 17 else font).sp, fontFamily = InterFamily, textAlign = TextAlign.Center),
        )
    }
}

/** A rounded word without an icon; [on] fills it with the accent. */
@Composable
private fun SetCtx.Chip(text: String, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    BasicText(
        text,
        modifier = Modifier.clip(shape).background(if (on) (if (WhiteLook.on) WhiteLook.EqSoft else SetAmber) else p.card).border(1.dp, setEdge(if (on) SetAmber else Color.Transparent), shape)
            .clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 9.dp),
        maxLines = 1,
        style = TextStyle(color = if (on) (if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Ink) else p.fg, fontSize = 13.sp, fontFamily = InterFamily),
    )
}

/** Items laid out in [cols] equal columns. */
@Composable
private fun SetCtx.Grid(ids: List<String>, cols: Int, gap: Dp, item: @Composable (String, Modifier) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
        ids.chunked(cols).forEach { line ->
            GridLine(line) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    line.forEach { id -> item(id, Modifier.weight(1f)) }
                    repeat(cols - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetCtx.Wrap(content: @Composable () -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun SetCtx.Stack(gap: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) { content() }
}


/**
 * The Settings page below the search bar in the chosen look ([theme] 0 to 19). [minHeight] is the visible height, used by
 * the looks that push a part to the bottom. Every entry calls [onTap] with its tile id.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsThemeBody(
    theme: Int,
    tiles: List<SetTileInfo>,
    state: SetThemeState,
    minHeight: Dp,
    openIds: Set<String>,
    panel: @Composable (String) -> Unit,
    onTap: (String) -> Unit,
) {
    val context = LocalContext.current
    val dark = UiSettings.shownDark
    val p = SetPal(dark)
    val ctx = SetCtx(p, tiles.associateBy { it.id }, onTap, openIds, panel)
    val arrow = SET_ARROW

    fun value(id: String): String = state.values[id]?.let { "$it $arrow" } ?: arrow

    if (WhiteLook.on) {
        with(ctx) { LightSettings(state) }
        return
    }

    with(ctx) { when (theme.coerceIn(0, SettingsThemes.COUNT - 1)) {
        // 1. Profile hub
        0 -> Stack(8.dp) {
            Tile("account", 140.dp, Modifier.fillMaxWidth(), bg = p.tintA, big = true)
            SET_GROUPS.forEach { (name, ids) ->
                Column { Head(name.text); Grid(ids.filter { it != "account" }, 2, 6.dp) { id, m -> Line(id, 50.dp, m, font = 13, gap = 8.dp, padH = 8.dp) } }
            }
        }
        // 2. Grouped list (standard)
        1 -> Stack(4.dp) {
            SET_GROUPS.forEach { (name, ids) ->
                Column { Head(name.text); Stack(4.dp) { ids.forEach { Line(it, 43.dp, Modifier.fillMaxWidth(), value = value(it)) } } }
            }
        }
        // 3. Control centre
        2 -> Stack(8.dp) {
            val quick = listOf("look", "sync", "pin", "backup")
            val on = mapOf("look" to dark, "sync" to state.signedIn, "pin" to state.hasPin, "backup" to state.signedIn)
            Column {
                Head(t("QUICK CONTROLS", "দ্রুত কন্ট্রোল"))
                Grid(quick, 2, 8.dp) { id, m ->
                    val yes = on[id] == true
                    Line(id, 76.dp, m, value = if (yes) t("ON", "চালু") else t("OFF", "বন্ধ"), bg = if (yes) p.tintB else p.card, edge = if (yes) VIOLET else p.line)
                }
            }
            Column { Head(t("ALL CONTROLS", "সব কন্ট্রোল")); Grid(SET_ALL.filter { it !in quick }, 2, 8.dp) { id, m -> Tile(id, 92.dp, m) } }
        }
        // 4. Bento grid
        3 -> Stack(8.dp) {
            Line("account", 100.dp, Modifier.fillMaxWidth(), bg = p.tintA, font = 17)
            val rest = SET_ALL.drop(1)
            Stack(8.dp) {
                // Saved results and Language beside the tall Look tile
                GridLine(rest.take(3)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Stack(8.dp, Modifier.weight(1f)) { Tile(rest[0], 84.dp, Modifier.fillMaxWidth()); Tile(rest[2], 84.dp, Modifier.fillMaxWidth()) }
                        Tile(rest[1], 176.dp, Modifier.weight(1f), bg = p.tintB)
                    }
                }
                // The rest two by two; Backup takes a whole line
                val lines = mutableListOf<List<String>>()
                var buf = mutableListOf<String>()
                rest.drop(3).forEach { id ->
                    if (id == "backup") {
                        if (buf.isNotEmpty()) { lines.add(buf); buf = mutableListOf() }
                        lines.add(listOf(id))
                    } else {
                        buf.add(id)
                        if (buf.size == 2) { lines.add(buf); buf = mutableListOf() }
                    }
                }
                if (buf.isNotEmpty()) lines.add(buf)
                lines.forEach { line ->
                    GridLine(line) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (line == listOf("backup")) Tile("backup", 84.dp, Modifier.weight(1f), bg = p.tintC)
                            else {
                                line.forEach { Tile(it, 84.dp, Modifier.weight(1f)) }
                                if (line.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
        // 5. Side rail: the chosen group comes first in the list
        4 -> {
            var chosen by remember { mutableStateOf(0) }
            val rail = listOf(t("Account", "অ্যাকাউন্ট"), t("Style", "স্টাইল"), t("Input", "ইনপুট"), t("Safety", "সুরক্ষা"), t("Help", "সাহায্য"), t("More", "আরও"))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Stack(8.dp, Modifier.width(76.dp)) {
                    rail.forEachIndexed { k, name ->
                        val on = k == chosen
                        val shape = RoundedCornerShape(16.dp)
                        Box(
                            Modifier.fillMaxWidth().height(72.dp).clip(shape).background(if (on) (if (WhiteLook.on) WhiteLook.EqSoft else SetAmber) else p.card).border(1.dp, setEdge(if (on) SetAmber else Color.Transparent), shape).clickable { chosen = k },
                            contentAlignment = Alignment.Center,
                        ) { BasicText(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = if (on) (if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Ink) else p.fg, fontSize = 13.sp, fontFamily = InterFamily)) }
                    }
                }
                val order = SET_GROUPS[chosen].second + SET_GROUPS.filterIndexed { k, _ -> k != chosen }.flatMap { it.second }
                Stack(5.dp, Modifier.weight(1f)) { order.forEach { Line(it, 47.dp, Modifier.fillMaxWidth()) } }
            }
        }
        // 6. Setup dashboard
        5 -> Stack(8.dp) {
            val steps = listOf(true, true, state.hasProfile, state.signedIn, state.hasPin)
            val done = steps.count { it }
            Column {
                Head(t("SETUP PROGRESS", "সেটআপের অগ্রগতি"))
                Line("account", 70.dp, Modifier.fillMaxWidth(), name = t("$done of 5 steps done", "৫টির মধ্যে ${done}টি ধাপ শেষ"), value = "${done * 20}%", bg = p.tintA)
            }
            val todo = listOfNotNull(
                if (!state.signedIn) "backup" to t("Turn on", "চালু করুন") else null,
                if (!state.hasPin) "pin" to t("Set", "সেট করুন") else null,
            )
            if (todo.isNotEmpty()) Column {
                Head(t("TO DO", "করণীয়"))
                Stack(6.dp) { todo.forEach { (id, v) -> Line(id, 50.dp, Modifier.fillMaxWidth(), value = "$v $arrow") } }
            }
            val skip = todo.map { it.first }
            SET_GROUPS.forEach { (name, ids) ->
                val left = ids.filter { it !in skip }
                if (left.isNotEmpty()) Column { Head(name.text); Grid(left, 3, 6.dp) { id, m -> Tile(id, 78.dp, m) } }
            }
        }
        // 7. Tab layout
        6 -> Stack(8.dp) {
            var tab by remember { mutableStateOf(0) }
            val tabs = listOf(t("All", "সব"), t("Personalize", "পার্সোনালাইজ"), t("Input", "ইনপুট"), t("Security", "সিকিউরিটি"), t("Help", "সাহায্য"), t("More", "আরও"))
            Wrap { tabs.forEachIndexed { k, name -> Chip(name, k == tab) { tab = k } } }
            Grid(if (tab == 0) SET_ALL else SET_GROUPS[tab].second, 3, 8.dp) { id, m -> Tile(id, 104.dp, m) }
        }
        // 8. Accordion
        7 -> Stack(8.dp) {
            var open by remember { mutableStateOf(setOf(1, 2)) }
            val order = listOf(1, 2, 0, 3, 4, 5)
            val heads = listOf(t("Account", "অ্যাকাউন্ট"), t("Personalize", "পার্সোনালাইজ"), t("Input", "ইনপুট"), t("Security & Data", "সিকিউরিটি ও ডেটা"), t("Help & About", "সাহায্য ও সম্পর্কে"), t("More", "আরও"))
            order.forEach { g ->
                val isOpen = g in open
                Line(
                    "", 50.dp, Modifier.fillMaxWidth(), name = heads[g], value = if (isOpen) "－" else "＋", bold = true,
                    edge = if (isOpen) SetAmber else p.line, onClick = { open = if (isOpen) open - g else open + g },
                )
                if (isOpen) Stack(4.dp, Modifier.padding(start = 14.dp)) { SET_GROUPS[g].second.forEach { Line(it, 45.dp, Modifier.fillMaxWidth()) } }
                else Column(Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp)) {
                    Wrap { SET_GROUPS[g].second.forEach { id -> Chip(info(id)?.name.orEmpty(), id in openIds) { onTap(id) } } }
                    Panel(SET_GROUPS[g].second)
                }
            }
        }
        // 9. Live preview
        8 -> Stack(8.dp) {
            val preview = listOf("look", "keyStyle", "stamp", "pages", "results", "mouse")
            Column {
                Head(t("LIVE PREVIEW", "লাইভ প্রিভিউ"))
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(p.tintB).padding(16.dp)) {
                    Grid(preview, 3, 10.dp) { id, m -> Tile(id, 78.dp, m) }
                }
            }
            Column {
                Head(t("THEME", "থিম"))
                Wrap {
                    Chip(t("Dark", "ডার্ক"), dark) { UiSettings.setDark(context, true) }
                    Chip(t("Light", "লাইট"), !dark) { UiSettings.setDark(context, false) }
                    Chip(t("Auto", "অটো"), false) {
                        val night = (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
                        UiSettings.setDark(context, night)
                    }
                }
            }
            Column {
                Head(t("HOME STYLE", "হোম স্টাইল"))
                Wrap {
                    Chip(t(HomeStyles.current.en, HomeStyles.current.bn), true) { onTap("homeStyle") }
                    Chip(t("All styles", "সব স্টাইল"), false) { onTap("homeStyle") }
                }
                Panel(listOf("homeStyle"))
            }
            Column { Head(t("MORE SETTINGS", "আরও সেটিংস")); Grid(SET_ALL.filter { it !in preview }, 2, 6.dp) { id, m -> Line(id, 50.dp, m, font = 13, gap = 8.dp, padH = 8.dp) } }
        }
        // 10. Favorites + All
        9 -> Stack(8.dp) {
            val fav = listOf("look", "sync", "pin", "backup")
            Column { Head(t("FAVORITES", "প্রিয়")); Grid(fav, 4, 8.dp) { id, m -> Tile(id, 86.dp, m, radius = 43.dp, font = 12) } }
            Column { Head(t("ALL SETTINGS", "সব সেটিংস")); Stack(6.dp) { SET_ALL.filter { it !in fav }.forEach { Line(it, 48.dp, Modifier.fillMaxWidth()) } } }
        }
        // 11. Category carousel
        10 -> Stack(8.dp) {
            SET_GROUPS.forEach { (name, ids) ->
                Column {
                    Head(name.text)
                    GridLine(ids) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ids.forEach { Tile(it, 130.dp, Modifier.width(132.dp)) }
                        }
                    }
                }
            }
        }
        // 12. Search first
        11 -> Stack(8.dp) {
            Column {
                Head(t("SUGGESTED", "পরামর্শ"))
                Wrap {
                    Chip(if (dark) t("Light mode", "লাইট মোড") else t("Dark mode", "ডার্ক মোড"), false) { UiSettings.setDark(context, !dark) }
                    Chip(t("Change language", "ভাষা বদলান"), false) { onTap("language") }
                    Chip(t("Set PIN", "পিন সেট"), false) { onTap("pin") }
                    Chip(t("Backup now", "এখনই ব্যাকআপ"), false) { onTap("backup") }
                }
                Panel(listOf("language", "backup"))
            }
            SET_GROUPS.forEach { (name, ids) ->
                Column {
                    Head(name.text)
                    Wrap {
                        ids.forEach { id ->
                            val i = info(id)
                            if (i != null) {
                                val shape = RoundedCornerShape(24.dp)
                                Row(
                                    Modifier.clip(shape).background(p.card).border(1.dp, setEdge(if (id in openIds) SetAmber else Color.Transparent), shape).clickable { onTap(id) }.padding(start = 9.dp, end = 14.dp, top = 9.dp, bottom = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Badge(i, 30.dp)
                                    BasicText(i.name, maxLines = 1, style = TextStyle(color = p.fg, fontSize = 14.sp, fontFamily = InterFamily))
                                }
                            }
                        }
                    }
                    Panel(ids)
                }
            }
        }
        // 13. Two-column cards
        12 -> Stack(8.dp) {
            SET_GROUPS.forEach { (name, ids) -> Column { Head(name.text); Grid(ids, 2, 8.dp) { id, m -> Line(id, 72.dp, m, font = 13, gap = 8.dp, padH = 8.dp) } } }
        }
        // 14. Timeline
        13 -> Stack(6.dp) {
            SET_GROUPS.forEach { (name, ids) ->
                Column {
                    Head(name.text)
                    Stack(
                        4.dp,
                        Modifier.padding(start = 8.dp).drawBehind { drawLine(p.accent, Offset(1.5.dp.toPx(), 0f), Offset(1.5.dp.toPx(), size.height), 3.dp.toPx()) }.padding(start = 16.dp),
                    ) { ids.forEach { Line(it, 42.dp, Modifier.fillMaxWidth(), radius = 22.dp) } }
                }
            }
        }
        // 15. Category cards
        14 -> Stack(12.dp) {
            val tints = listOf(p.tintA, p.tintB, p.tintC)
            SET_GROUPS.forEachIndexed { k, (name, ids) ->
                val shape = RoundedCornerShape(22.dp)
                Column(Modifier.fillMaxWidth().clip(shape).background(tints[k % 3]).padding(14.dp)) {
                    Head(name.text)
                    Wrap { ids.forEach { id -> Chip(info(id)?.name.orEmpty(), id in openIds) { onTap(id) } } }
                    Panel(ids)
                }
            }
        }
        // 16. Round icon grid
        15 -> Stack(8.dp) {
            SET_GROUPS.forEach { (name, ids) ->
                Column { Head(name.text); Grid(ids, 4, 6.dp) { id, m -> Tile(id, 90.dp, m, bg = Color.Transparent, edge = Color.Transparent, font = 12) } }
            }
        }
        // 17. Coloured tiles
        16 -> Stack(8.dp) {
            val colours = listOf(0xFF92400E, 0xFF5B21B6, 0xFF1E40AF, 0xFF115E59, 0xFF9D174D, 0xFF9A3412)
            SET_GROUPS.forEachIndexed { k, (name, ids) ->
                Column { Head(name.text); Grid(ids, 3, 8.dp) { id, m -> Tile(id, 96.dp, m, bg = Color(colours[k]), edge = Color.Transparent, fg = Color.White) } }
            }
        }
        // 18. Joined list
        17 -> Stack(8.dp) {
            SET_GROUPS.forEach { (name, ids) ->
                Column {
                    Head(name.text)
                    val shape = RoundedCornerShape(16.dp)
                    Column(Modifier.fillMaxWidth().clip(shape)) {
                        ids.forEachIndexed { k, id ->
                            Line(id, 43.dp, Modifier.fillMaxWidth(), value = value(id), radius = 0.dp, edge = Color.Transparent)
                            if (k < ids.size - 1) Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
                        }
                    }
                }
            }
        }
        // 19. Bottom sheet: the list of all settings sits at the bottom of the page
        18 -> Column(Modifier.fillMaxWidth().heightIn(min = minHeight), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Stack(8.dp) {
                Line("account", 90.dp, Modifier.fillMaxWidth(), bg = p.tintA)
                Line("saved", 60.dp, Modifier.fillMaxWidth())
            }
            Spacer(Modifier.weight(1f))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.tintB).padding(horizontal = 10.dp, vertical = 14.dp)) {
                Head(t("ALL SETTINGS", "সব সেটিংস"))
                Grid(SET_ALL.drop(2), 3, 8.dp) { id, m -> Tile(id, 100.dp, m) }
            }
        }
        // 20. Minimal text
        else -> Stack(14.dp) {
            SET_GROUPS.forEach { (name, ids) ->
                Column {
                    Head(name.text)
                    Grid(ids, 2, 0.dp) { id, m ->
                        BasicText(
                            info(id)?.name.orEmpty(),
                            modifier = m.clickable { onTap(id) }.drawBehind { drawLine(p.line, Offset(0f, size.height - 0.5.dp.toPx()), Offset(size.width, size.height - 0.5.dp.toPx()), 1.dp.toPx()) }
                                .padding(horizontal = 4.dp, vertical = 15.dp),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = TextStyle(color = p.fg, fontSize = 18.sp, fontFamily = InterFamily),
                        )
                    }
                }
            }
        }
    }
    }
}

/** The 20 looks as a list to choose from; the choice is kept for the theme that is on now (dark or light). */
@Composable
internal fun SettingsThemeList(onChosen: () -> Unit = {}) {
    val context = LocalContext.current
    val chosen = UiSettings.setTheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText(
            t(
                "Kept apart for the dark and the light theme. Now: " + (if (UiSettings.shownDark) "Dark" else "Light") + ".",
                "ডার্ক ও লাইট থিমে আলাদা থাকে। এখন: " + (if (UiSettings.shownDark) "ডার্ক" else "লাইট") + "।",
            ),
            style = label(12, GColors.TextSecondary),
        )
        for (i in 0 until SettingsThemes.COUNT) {
            val on = i == chosen
            val shape = RoundedCornerShape(14.dp)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 46.dp).then(if (WhiteLook.on && !on) Modifier.whiteLift(shape) else Modifier).clip(shape)
                    .background(if (WhiteLook.on) (if (on) WhiteLook.EqSoft else Color(0xFFFFFFFE)) else if (on) SetAmber.copy(alpha = 0.16f) else GColors.SurfaceHigh)
                    .border(if (on) 1.5.dp else 0.dp, setEdge(if (on) SetAmber else Color.Transparent), shape)
                    .clickable { UiSettings.saveSetTheme(context, i); onChosen() }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BasicText(SettingsThemes.name(i), modifier = Modifier.weight(1f), maxLines = 1, style = label(14, GColors.TextPrimary, if (on) FontWeight.SemiBold else FontWeight.Normal))
                if (i == SettingsThemes.DEFAULT) BasicText(t("Default", "ডিফল্ট"), style = label(11, GColors.TextSecondary))
                if (on) SvgIcon(listOf("M5 12l5 5 9-10"), 18.dp, SetAmberText, 2.4f)
            }
        }
    }
}

/** The colours of the design sheet for the parts around the looks (search bar, footer). */
internal object SetColors {
    val card: Color get() = SetPal(UiSettings.shownDark).card
    val line: Color get() = SetPal(UiSettings.shownDark).line
    val sub: Color get() = SetPal(UiSettings.shownDark).sub
}

/**
 * v0.1.380 (sample E81): the Settings page of the simple light look. A profile card on top (opens Account), then the groups,
 * each one block of rows with thin lines between them; soft-tinted icon tiles, grey headings and grey values.
 */
@Composable
private fun SetCtx.LightSettings(state: SetThemeState) {
    // v0.1.419 (sample ST2): white blocks with a light shadow, no grey
    val block = Color(0xFFFFFFFE)
    val ink = Color(0xFF22252B)
    val soft = Color(0xFF6B7079)
    val mute = Color(0xFF8A9099)
    val chevron = Color(0xFFB5BAC2)
    val divider = Color(0xFFEEF0F3)
    Column(Modifier.fillMaxWidth()) {
        // Profile card
        Row(
            Modifier.fillMaxWidth().whiteSoft(RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(block).clickable { onTap("account") }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val name = state.name.ifBlank { t("My account", "আমার অ্যাকাউন্ট") }
            PhotoAvatar(state.photo, (state.name.firstOrNull() ?: 'G').uppercaseChar().toString(), 52)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                BasicText(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                if (state.status.isNotEmpty()) BasicText(state.status, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = soft, fontSize = 12.sp, fontFamily = InterFamily))
            }
            Spacer(Modifier.width(8.dp))
            BasicText(
                t("Manage", "ম্যানেজ"), maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFFE3ECFD)).padding(horizontal = 12.dp, vertical = 7.dp),
                style = TextStyle(color = Color(0xFF2F6FDB), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
            )
        }
        if ("account" in openIds) { Spacer(Modifier.height(8.dp)); panel("account") }
        SET_GROUPS.forEach { (head, ids) ->
            val list = ids.filter { it != "account" && byId[it] != null }
            if (list.isEmpty()) return@forEach
            BasicText(head.text, modifier = Modifier.padding(start = 12.dp, top = 16.dp, bottom = 6.dp), style = TextStyle(color = mute, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily, letterSpacing = 0.4.sp))
            Column(Modifier.fillMaxWidth().whiteSoft(RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(block)) {
                list.forEachIndexed { k, id ->
                    val tile = byId.getValue(id)
                    if (k > 0) Box(Modifier.padding(start = 62.dp).fillMaxWidth().height(1.dp).background(divider))
                    Row(
                        Modifier.fillMaxWidth().clickable { onTap(id) }.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // v0.1.419: the amber tiles (Account, Keyboard, Support) take the Mate blue
                        val tileInk = if (tile.to == 0xFFD9820A) WhiteLook.BlueDeep else Color(tile.to)
                        Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(tileInk.copy(alpha = 0.13f)), contentAlignment = Alignment.Center) {
                            SvgIcon(tile.icon, 19.dp, tileInk, 1.8f)
                        }
                        Spacer(Modifier.width(14.dp))
                        BasicText(tile.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = ink, fontSize = 15.sp, fontFamily = InterFamily))
                        // The theme name is shown short ("Clean" for "V1 · Clean (standard)")
                        val v = state.values[id]?.let { if (id == "theme") it.substringAfterLast("· ").substringBefore(" (") else it }.orEmpty()
                        if (v.isNotEmpty()) BasicText(v, maxLines = 1, modifier = Modifier.padding(start = 8.dp), style = TextStyle(color = mute, fontSize = 13.sp, fontFamily = InterFamily))
                        Spacer(Modifier.width(6.dp))
                        SvgIcon(listOf(if (id in openIds) "M6 9l6 6 6-6" else "M9 6l6 6-6 6"), 16.dp, chevron, 2f)
                    }
                    if (id in openIds) Box(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) { panel(id) }
                }
            }
        }
    }
}
