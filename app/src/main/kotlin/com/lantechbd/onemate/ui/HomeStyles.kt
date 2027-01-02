package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties

// ---------------------------------------------------------------------------------------------
// Home styles: the look of the More page (the mode grid). The page keeps all its behaviour (Favorite, Pin, Most used, search,
// the arrows that open a tile); a style only changes how tiles, headings, tabs and the top card are drawn.
// Every style follows the chosen brightness and skin, so it works in the dark and in the light theme.
// ---------------------------------------------------------------------------------------------

/** How a tile is laid out: V = icon above the name, H = icon on the left, C = icon in the top left corner and the name at the bottom. */
internal enum class TileKind { V, H, C }

/** How the icon of a tile is drawn. */
/** SOFT and CIRCLE_SOFT are the pale box with a deeper picture of the light boards L and N (in the dark theme they are drawn like TINT). */
internal enum class IconKind { PLAIN, TINT, GRADIENT, CIRCLE_TINT, CIRCLE_WHITE, NEUTRAL, SOFT, CIRCLE_SOFT }

/** How the body of a tile is drawn. */
/** SHADOW is a white card with a soft shadow and no line (in the dark theme it is drawn like FILLED). */
internal enum class CardKind { FILLED, OUTLINE, FLAT, GLASS, TINTED, PASTEL, SHADOW }

/** Tabs over the tiles: none, a segmented bar, or an underlined row. */
internal enum class TabsKind { NONE, SEGMENT, UNDERLINE }

/**
 * One look of the More page. [box] is the size of the icon box in dp, [height] the height of a tile.
 * [hero] 0 none, 1 an amber card for Basic, 2 a card for Basic with a small calculator picture.
 * [headStyle] 0 a dot and a bold name, 1 small capitals, 2 a lower case name after two slashes.
 * [layout] 0 the plain grid, 1 the Bento board, 2 rows that swipe sideways, 3 the Hero board with Quick access (see HomeLayouts).
 */
internal class HomeStyle(
    val code: String, val en: String, val bn: String,
    val cols: Int, val tile: TileKind, val icon: IconKind, val card: CardKind,
    val radius: Int, val height: Int, val box: Int,
    val grouped: Boolean = false, val tabs: TabsKind = TabsKind.NONE, val tabsAll: Boolean = false,
    val hero: Int = 0, val glow: Boolean = false, val index: Boolean = false, val headStyle: Int = 0,
    val classic: Boolean = false, val darkTone: Boolean = false, val layout: Int = 0,
) {
    /** The dark twin of this look: the same layout with the deeper colours of the dark boards (D2, J2 ...). */
    fun darkTwin(): HomeStyle = HomeStyle(
        code + "2", en + " (Dark)", bn + " (ডার্ক)", cols, tile, icon, card, radius, height, box,
        grouped, tabs, tabsAll, hero, glow, index, headStyle, classic = false, darkTone = true, layout = layout,
    )

    /** The same look with another tile size (and, when given, another tile layout, corner and icon box); used for the bigger tiles of the boards. */
    fun sized(height: Int, tile: TileKind = this.tile, radius: Int = this.radius, box: Int = this.box): HomeStyle = HomeStyle(
        code, en, bn, cols, tile, icon, card, radius, height, box,
        grouped, tabs, tabsAll, hero, glow, index, headStyle, classic, darkTone, layout,
    )
}

/** The three groups of the page, by the name of the tile. */
internal val HOME_GROUPS: List<List<String>> = listOf(
    listOf("Basic", "Scientific", "Khata", "Finance", "Converters", "Utilities", "Productivity"),
    listOf("Mathematics", "Math formulas", "Physics formulas", "Chemistry", "Medical", "Manual"),
    listOf("Electrical", "Electronics", "Mechanical", "Civil", "Engineering", "Measure", "Programmer", "Programming", "Agriculture"),
)

/** The group (0, 1 or 2) a tile belongs to; a tile not in the list goes to the first group. */
internal fun homeGroupOf(name: String): Int {
    val i = HOME_GROUPS.indexOfFirst { name in it }
    return if (i < 0) 0 else i
}

/** Position of a tile inside its group, used to keep the order of the designs. */
internal fun homeOrderOf(name: String): Int {
    val g = homeGroupOf(name)
    val i = HOME_GROUPS[g].indexOf(name)
    return if (i < 0) 99 else i
}

/** Running number of a tile over all groups (0 is the first), shown in the looks that number their tiles. */
internal fun homeNumberOf(name: String): Int = HOME_GROUPS.take(homeGroupOf(name)).sumOf { it.size } + homeOrderOf(name).coerceAtMost(98)

/** Colour number of a tile: 0 amber, 1 blue, 2 green, 3 rose, 4 violet. */
internal fun homeColorOf(name: String): Int = when (name) {
    "Medical", "Manual" -> 3
    "Programmer", "Programming" -> 4
    else -> homeGroupOf(name)
}

/** The name of a group in the language of the app. */
internal fun homeGroupName(group: Int): String = when (group) {
    0 -> tApp("Everyday", "প্রতিদিনের")
    1 -> tApp("Science & Math", "বিজ্ঞান ও গণিত")
    else -> tApp("Engineering & Field", "ইঞ্জিনিয়ারিং ও মাঠ")
}

internal object HomeStyles {
    /** Until the user chooses: D (clean, number 3) for the light theme and its dark twin D2 (number 14) for the dark theme. */
    const val DEFAULT_LIGHT = 3
    const val DEFAULT_DARK = 14

    private val lightBoards: List<HomeStyle> = listOf(
        HomeStyle("A", "Sectioned", "সেকশনযুক্ত", 4, TileKind.V, IconKind.TINT, CardKind.FLAT, 18, 108, 52, grouped = true),
        HomeStyle("B", "Bento hero", "বেন্টো হিরো", 3, TileKind.V, IconKind.TINT, CardKind.FILLED, 22, 100, 46, layout = 1),
        HomeStyle("C", "Cards and tabs", "কার্ড ও ট্যাব", 2, TileKind.H, IconKind.TINT, CardKind.FILLED, 20, 72, 40, tabs = TabsKind.UNDERLINE, tabsAll = true),
        HomeStyle("D", "Clean", "ক্লিন", 3, TileKind.V, IconKind.GRADIENT, CardKind.FILLED, 22, 103, 50),
        HomeStyle("E", "Aurora glass", "অরোরা গ্লাস", 2, TileKind.H, IconKind.GRADIENT, CardKind.GLASS, 22, 72, 40, glow = true),
        HomeStyle("F", "Grouped list", "গ্রুপ তালিকা", 1, TileKind.H, IconKind.TINT, CardKind.FILLED, 14, 56, 34, grouped = true, headStyle = 1),
        HomeStyle("G", "Tinted cards", "রঙিন কার্ড", 3, TileKind.C, IconKind.TINT, CardKind.TINTED, 22, 112, 40, grouped = true, layout = 2),
        HomeStyle("H", "Mono console", "মনো কনসোল", 3, TileKind.V, IconKind.PLAIN, CardKind.OUTLINE, 16, 112, 56, grouped = true, index = true, headStyle = 2),
        HomeStyle("I", "Playful pastel", "প্লেফুল প্যাস্টেল", 2, TileKind.C, IconKind.CIRCLE_WHITE, CardKind.PASTEL, 28, 100, 44),
        HomeStyle("J", "Icon sheet", "আইকন শিট", 4, TileKind.V, IconKind.NEUTRAL, CardKind.FLAT, 18, 108, 52, grouped = true, headStyle = 1),
        HomeStyle("K", "Arrow cards", "অ্যারো কার্ড", 2, TileKind.C, IconKind.TINT, CardKind.FILLED, 22, 100, 40),
        HomeStyle("L", "Hero preview", "হিরো প্রিভিউ", 3, TileKind.V, IconKind.SOFT, CardKind.SHADOW, 24, 96, 42, hero = 2, layout = 3),
        HomeStyle("M", "Segmented tabs", "সেগমেন্ট ট্যাব", 3, TileKind.V, IconKind.GRADIENT, CardKind.FILLED, 26, 116, 50, tabs = TabsKind.SEGMENT),
        HomeStyle("N", "Pill list", "পিল তালিকা", 2, TileKind.H, IconKind.CIRCLE_SOFT, CardKind.SHADOW, 20, 66, 40, grouped = true),
    )

    /** All 20 designs, then the page as it was before the styles came. A to N, then the dark twins of D, J, K, L, M and N. */
    val all: List<HomeStyle> = lightBoards + listOf("D", "J", "K", "L", "M", "N").map { c -> lightBoards.first { it.code == c }.darkTwin() } + listOf(
        HomeStyle("-", "Classic (earlier look)", "ক্লাসিক (আগের চেহারা)", 3, TileKind.V, IconKind.PLAIN, CardKind.FILLED, 14, 84, 48, classic = true),
    )

    /** The look now chosen (D unless the user chose another one). */
    val current: HomeStyle get() = all.getOrElse(UiSettings.homeStyle) { all[if (UiSettings.shownDark) DEFAULT_DARK else DEFAULT_LIGHT] }

    val dark: Boolean get() = GColors.Surface.luminance() < 0.5f

    /** v0.1.456: the looks that can be chosen. The dark twins are left out while the dark look is switched off ([Features.darkMode]). */
    val open: List<Int> get() = all.indices.filter { Features.darkMode || !all[it].darkTone }

    /** v0.1.456: while the dark look is switched off a dark twin is shown as the look it was made from. */
    fun lightTwin(index: Int): Int {
        val style = all.getOrNull(index) ?: return index
        return if (Features.darkMode || !style.darkTone) index else all.indexOfFirst { !it.darkTone && it.code + "2" == style.code }.coerceAtLeast(0)
    }

    /** The colour of a tile group: 0 amber (the accent), 1 blue, 2 green, 3 rose, 4 violet; brighter in the dark theme. */
    fun tint(i: Int): Color = if (dark) when (i) {
        0 -> GColors.Amber
        1 -> Color(0xFF6FB0FF)
        2 -> Color(0xFF4FD6A5)
        3 -> Color(0xFFFF8A9A)
        else -> Color(0xFFB79CFF)
    } else when (i) {
        0 -> GColors.AmberText
        1 -> Color(0xFF2F6FE0)
        2 -> Color(0xFF16875E)
        3 -> Color(0xFFC93550)
        else -> Color(0xFF6A47CF)
    }

    /** Top and bottom colour of a gradient icon box. */
    fun gradient(i: Int): Pair<Color, Color> = when (i) {
        0 -> GColors.Amber to lerp(GColors.Amber, Color(0xFF8A3A00), 0.30f)
        1 -> Color(0xFF4C9AFF) to Color(0xFF2563D6)
        2 -> Color(0xFF2FC08A) to Color(0xFF16875E)
        3 -> Color(0xFFF2677D) to Color(0xFFC93550)
        else -> Color(0xFF9B7BF0) to Color(0xFF6A47CF)
    }

    /** Pale box colour and deeper picture colour of the light boards L and N: 0 amber, 1 blue, 2 green, 3 rose, 4 violet. */
    fun soft(i: Int): Pair<Color, Color> = when (i) {
        0 -> Color(0xFFFFF0D6) to Color(0xFFB86A00)
        1 -> Color(0xFFE2EEFF) to Color(0xFF1F58C2)
        2 -> Color(0xFFDDF5EA) to Color(0xFF13794F)
        3 -> Color(0xFFFFE3E8) to Color(0xFFB42A45)
        else -> Color(0xFFECE5FF) to Color(0xFF5A38BD)
    }

    private val pastelLight = listOf(Color(0xFFFFE3B8), Color(0xFFD5ECFF), Color(0xFFD3F5E4), Color(0xFFFFD9E2), Color(0xFFE6DEFF), Color(0xFFF3F6B8))
    private val pastelDark = listOf(Color(0xFF3A2E15), Color(0xFF182A3E), Color(0xFF173628), Color(0xFF3C1D26), Color(0xFF2A2340), Color(0xFF33361A))

    /** Soft colour of a pastel tile; [i] only picks one of six. */
    fun pastel(i: Int): Color = (if (dark) pastelDark else pastelLight)[i % 6]

    /** The page behind the tiles; the dark twins use the deeper colour of the dark boards. */
    fun pageBg(style: HomeStyle = current): Color = if (dark && style.darkTone) Color(0xFF0E0F12) else if (!dark && style.card == CardKind.SHADOW) Color(0xFFF2F3F6) else GColors.Background

    /** The body of a tile. */
    fun cardBg(style: HomeStyle = current): Color = if (dark && style.darkTone) Color(0xFF1B1D22) else GColors.Surface

    /** The thin line round a tile. */
    fun edge(style: HomeStyle = current): Color = if (dark && style.darkTone) Color(0xFF282B31) else if (dark) Color(0xFF26262B) else Color(0xFFE4E6EB)

    /** The page of the dark theme gets a soft glow at the top in the looks that ask for it. */
    fun glow(style: HomeStyle): Modifier = if (style.glow) Modifier.background(Brush.verticalGradient(0f to GColors.Amber.copy(alpha = if (dark) 0.20f else 0.10f), 0.30f to Color.Transparent)) else Modifier
}

private fun hsText(size: Int, color: Color, weight: FontWeight = FontWeight.Medium, align: TextAlign = TextAlign.Start) =
    TextStyle(color = color, fontSize = size.sp, fontWeight = weight, fontFamily = InterFamily, textAlign = align)

/** The icon box of a tile: the picture (or the glyph, like the pi and the omega) in the look of the style. */
@Composable
private fun TileIcon(icon: List<String>?, glyph: String?, box: Int, style: HomeStyle, colorNo: Int, selected: Boolean, tint: Color) {
    val shape = if (style.icon == IconKind.CIRCLE_TINT || style.icon == IconKind.CIRCLE_WHITE || style.icon == IconKind.CIRCLE_SOFT) CircleShape else RoundedCornerShape((box * 0.34f).dp)
    val g = HomeStyles.gradient(colorNo)
    val bg: Modifier = when (style.icon) {
        IconKind.PLAIN -> Modifier
        IconKind.TINT, IconKind.CIRCLE_TINT -> Modifier.background(tint.copy(alpha = 0.15f), shape)
        IconKind.GRADIENT -> Modifier.background(Brush.linearGradient(listOf(g.first, g.second)), shape)
        IconKind.CIRCLE_WHITE -> Modifier.background(if (HomeStyles.dark) Color.White.copy(alpha = 0.12f) else Color.White, shape)
        IconKind.NEUTRAL -> Modifier.background(if (selected) GColors.Amber else GColors.SurfaceHigh, shape)
        IconKind.SOFT, IconKind.CIRCLE_SOFT -> Modifier.background(if (HomeStyles.dark) tint.copy(alpha = 0.15f) else HomeStyles.soft(colorNo).first, shape)
    }
    val ink: Color = when (style.icon) {
        IconKind.GRADIENT -> Color.White
        IconKind.NEUTRAL -> if (selected) GColors.Ink else GColors.TextPrimary
        IconKind.CIRCLE_WHITE -> GColors.TextPrimary
        IconKind.SOFT, IconKind.CIRCLE_SOFT -> if (HomeStyles.dark) tint else HomeStyles.soft(colorNo).second
        else -> tint
    }
    val glyphSize = box * 0.5f
    Box(Modifier.size(box.dp).then(bg), contentAlignment = Alignment.Center) {
        if (icon != null) SvgIcon(icon, glyphSize.dp, ink, 1.8f)
        else BasicText(
            glyph.orEmpty(),
            style = TextStyle(color = ink, fontSize = (glyphSize * 0.9f).sp, lineHeight = glyphSize.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily, textAlign = TextAlign.Center),
        )
    }
}

/**
 * One tile of the More page in the look of [style]. [color] is the colour number of the tile (see [homeColorOf]) and [index] its
 * place in the list. [compact] is the smaller tile used for the tools inside an open tile.
 * The Favorite, Pin and arrow icons are drawn over the top right corner by the caller.
 */
@Composable
internal fun StyledTile(
    label: String, icon: List<String>?, glyph: String?, color: Int, index: Int, selected: Boolean, live: Boolean,
    modifier: Modifier, compact: Boolean = false, style: HomeStyle = HomeStyles.current, onLongClick: (() -> Unit)? = null, onClick: () -> Unit,
) {
    val tint = if (style.classic) GColors.Amber.copy(alpha = 0.78f) else HomeStyles.tint(color)
    val shape = RoundedCornerShape(style.radius.dp)
    val h = if (compact) (if (style.tile == TileKind.H) 64 else 92) else style.height
    val box = if (compact) (if (style.box > 40) 38 else 34) else style.box
    val line = if (selected) GColors.Amber else Color.Transparent
    val shell = modifier.height(h.dp).clip(shape)
    val body: Modifier = when (style.card) {
        CardKind.FILLED -> shell.background(HomeStyles.cardBg(style))
        CardKind.OUTLINE -> shell.background(if (selected) tint.copy(alpha = 0.10f) else Color.Transparent).chosen(selected)
        CardKind.FLAT -> shell.background(if (selected) tint.copy(alpha = 0.10f) else Color.Transparent)
        CardKind.GLASS -> shell.background(if (HomeStyles.dark) Color.White.copy(alpha = 0.06f) else HomeStyles.cardBg(style))
            .chosen(selected)
        CardKind.TINTED -> shell.background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.24f), tint.copy(alpha = 0.05f))))
            .chosen(selected)
        CardKind.SHADOW -> if (HomeStyles.dark) shell.background(HomeStyles.cardBg(style))
            else modifier.height(h.dp).shadow(3.dp, shape, clip = false).clip(shape).background(HomeStyles.cardBg(style)).chosen(selected)
        CardKind.PASTEL -> shell.background(HomeStyles.pastel(index)).chosen(selected)
    }
    val fade = if (live) 1f else 0.38f
    // A tile that is not ready is only dimmed; the tap still reaches the caller, which shows the notice
    // Text selection is off on a tile: a long press must not start it
    DisableSelection {
    Box(body.combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        when (style.tile) {
            TileKind.V -> Column(
                Modifier.fillMaxSize().padding(start = 3.dp, end = 3.dp).graphicsLayer { alpha = fade },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                TileIcon(icon, glyph, box, style, color, selected, tint)
                Spacer(Modifier.height(8.dp))
                BasicText(label, maxLines = 2, overflow = TextOverflow.Ellipsis, style = hsText(if (compact) 12 else 13, GColors.TextPrimary, FontWeight.Medium, TextAlign.Center))
            }
            TileKind.H -> Row(
                Modifier.fillMaxSize().padding(start = 12.dp, end = 4.dp, top = 4.dp).graphicsLayer { alpha = fade },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TileIcon(icon, glyph, box, style, color, selected, tint)
                BasicText(label, maxLines = 2, overflow = TextOverflow.Ellipsis, style = hsText(13, GColors.TextPrimary, FontWeight.Medium), modifier = Modifier.weight(1f))
            }
            TileKind.C -> Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade }) {
                Box(Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 12.dp)) { TileIcon(icon, glyph, box, style, color, selected, tint) }
                BasicText(
                    label, maxLines = 2, overflow = TextOverflow.Ellipsis, style = hsText(14, GColors.TextPrimary, FontWeight.SemiBold),
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, end = 8.dp, bottom = 11.dp),
                )
            }
        }
        if (style.index && !compact) BasicText(
            (if (index + 1 < 10) "0" else "") + (index + 1).toString(),
            style = hsText(10, GColors.TextSecondary), modifier = Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 8.dp),
        )
        if (!live) BasicText(
            tApp("Soon", "শীঘ্রই"), style = hsText(9, GColors.TextSecondary),
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 8.dp).graphicsLayer { alpha = 0.7f },
        )
    }
    }
}

/** The name of a group over its tiles. */
@Composable
internal fun HomeHeading(style: HomeStyle, group: Int) {
    val tint = HomeStyles.tint(group)
    val name = homeGroupName(group)
    val text = when (style.headStyle) {
        1 -> name.uppercase()
        2 -> "// " + name.lowercase()
        else -> name
    }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (style.headStyle == 0) Box(Modifier.size(8.dp).clip(CircleShape).background(tint))
        BasicText(
            text,
            style = if (style.headStyle == 0) hsText(15, GColors.TextPrimary, FontWeight.SemiBold)
            else TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily, letterSpacing = if (style.headStyle == 1) 0.8.sp else 0.sp),
        )
    }
}

/** Tabs over the tiles: [labels] with the chosen one marked. */
@Composable
internal fun HomeTabs(style: HomeStyle, labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    if (style.tabs == TabsKind.SEGMENT) {
        val track = if (HomeStyles.dark) GColors.Surface else GColors.SurfaceHigh
        val active = if (HomeStyles.dark) Color(0xFF2E3038) else GColors.Surface
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(track).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            labels.forEachIndexed { i, l ->
                Box(
                    Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(16.dp)).background(if (i == selected) active else Color.Transparent).clickable { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) { BasicText(l, maxLines = 1, style = hsText(13, if (i == selected) GColors.TextPrimary else GColors.TextSecondary, FontWeight.Medium)) }
            }
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            labels.forEachIndexed { i, l ->
                Column(Modifier.clickable { onSelect(i) }.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    BasicText(l, maxLines = 1, style = hsText(14, if (i == selected) GColors.Amber else GColors.TextSecondary, FontWeight.SemiBold))
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.width(28.dp).height(2.dp).background(if (i == selected) GColors.Amber else Color.Transparent))
                }
            }
        }
    }
}

/** The card for Basic at the top of the page in the looks that have one. */
@Composable
internal fun HomeHero(style: HomeStyle, title: String, sub: String, icon: List<String>, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    if (style.hero == 1) {
        Row(
            modifier.height(104.dp).clip(shape)
                .background(Brush.linearGradient(listOf(GColors.Amber, lerp(GColors.Amber, Color(0xFFFF6A00), 0.55f))))
                .clickable(onClick = onClick).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(18.dp)).background(Color.Black.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                SvgIcon(icon, 28.dp, GColors.Ink, 2f)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(title, style = hsText(22, GColors.Ink, FontWeight.SemiBold))
                BasicText(sub, maxLines = 1, style = hsText(12, GColors.Ink.copy(alpha = 0.75f)))
            }
        }
    } else {
        val lift = if (HomeStyles.dark) Modifier else Modifier.shadow(6.dp, RoundedCornerShape(30.dp), clip = false)
        Row(
            modifier.then(lift).clip(RoundedCornerShape(30.dp)).background(HomeStyles.cardBg(style)).chosen(selected)
                .clickable(onClick = onClick).padding(18.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BasicText(tApp("PINNED", "পিন করা"), style = hsText(13, GColors.AmberText, FontWeight.SemiBold))
                BasicText(title, style = hsText(24, GColors.TextPrimary, FontWeight.Bold))
                BasicText(sub, maxLines = 2, style = hsText(13, GColors.TextSecondary))
            }
            // A small calculator picture: a dark display and two rows of keys
            Column(
                Modifier.width(150.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF14171D)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicText("1,248.50", maxLines = 1, style = hsText(22, Color.White, FontWeight.Bold, TextAlign.End), modifier = Modifier.fillMaxWidth())
                listOf(listOf("7", "8", "9", "÷"), listOf("4", "5", "6", "×")).forEach { keys ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        keys.forEachIndexed { i, k ->
                            Box(
                                Modifier.weight(1f).height(16.dp).clip(RoundedCornerShape(5.dp)).background(if (i == 3) GColors.Amber else Color(0xFF2B2F39)),
                                contentAlignment = Alignment.Center,
                            ) { BasicText(k, style = hsText(9, if (i == 3) GColors.Ink else Color.White, FontWeight.SemiBold)) }
                        }
                    }
                }
            }
        }
    }
}

/** The tall amber Basic card of the Bento board: the picture at the top, the name and a line under it at the bottom. */
@Composable
internal fun HomeBentoBasic(title: String, sub: String, icon: List<String>, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier.clip(shape).background(Brush.linearGradient(listOf(GColors.Amber, lerp(GColors.Amber, Color(0xFFFF6A00), 0.55f)))).clickable(onClick = onClick).padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(Modifier.size(50.dp).clip(RoundedCornerShape(17.dp)).background(Color.Black.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            SvgIcon(icon, 28.dp, GColors.Ink, 2f)
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            BasicText(title, style = hsText(20, GColors.Ink, FontWeight.Bold))
            BasicText(sub, maxLines = 2, style = hsText(12, GColors.Ink.copy(alpha = 0.8f)))
        }
    }
}

/** A heading over a part of the page; [hint] is a small word on the right ("Swipe"). */
@Composable
internal fun HomeSectionTitle(text: String, hint: String = "", size: Int = 17) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp, start = 4.dp, end = 4.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
        BasicText(text, style = hsText(size, GColors.TextPrimary, FontWeight.SemiBold))
        if (hint.isNotEmpty()) BasicText(hint, style = hsText(12, GColors.TextSecondary))
    }
}

/** One round Quick access button: a gradient circle with the picture and the name under it. */
@Composable
internal fun HomeQuickItem(label: String, icon: List<String>?, glyph: String?, color: Int, modifier: Modifier, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    val g = HomeStyles.gradient(color)
    Column(
        modifier.width(64.dp).combinedClickable(onClick = onClick, onLongClick = onLongClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(Brush.linearGradient(listOf(g.first, g.second))), contentAlignment = Alignment.Center) {
            if (icon != null) SvgIcon(icon, 25.dp, Color.White, 1.9f)
            else BasicText(glyph.orEmpty(), style = TextStyle(color = Color.White, fontSize = 24.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily, textAlign = TextAlign.Center))
        }
        BasicText(label, maxLines = 2, overflow = TextOverflow.Ellipsis, style = hsText(12, GColors.TextPrimary, FontWeight.SemiBold, TextAlign.Center))
    }
}

// ---------------------------------------------------------------------------------------------
// The picker in Settings: a small picture of every style; a tap opens a bigger preview with the Enable button.
// ---------------------------------------------------------------------------------------------

private class SampleTile(val name: String, val icon: List<String>?, val glyph: String?)

private val SAMPLE_GROUPS: List<List<SampleTile>> = listOf(
    listOf(
        SampleTile("Basic", listOf("M12 4v8M8 8h8M8 17h8"), null), SampleTile("Scientific", null, "π"),
        SampleTile("Khata", listOf("M6 3h11a2 2 0 0 1 2 2v16H8a2 2 0 0 1-2-2z", "M6 19a2 2 0 0 1 2-2h11", "M10 8h6M10 12h6"), null),
        SampleTile("Finance", listOf("M12 3v18M16 7.5c0-1.5-1.8-2.5-4-2.5s-4 1-4 2.5 1.8 2.5 4 2.5 4 1 4 2.5-1.8 2.5-4 2.5-4-1-4-2.5"), null),
    ),
    listOf(
        SampleTile("Mathematics", listOf("M5 12h14M12 5v14M6 19l12-14"), null),
        SampleTile("Math formulas", listOf("M9 4c-2 0-3 1-3 3v10c0 2-1 3-3 3M5 11h5M13 11l6 7M19 11l-6 7"), null),
        SampleTile("Chemistry", listOf("M9 3h6M10 3v6l-5 9a2 2 0 0 0 2 3h10a2 2 0 0 0 2-3l-5-9V3"), null),
        SampleTile("Medical", listOf("M9 3h6v6h6v6h-6v6H9v-6H3V9h6z"), null),
    ),
    listOf(
        SampleTile("Electrical", listOf("M13 2L4 14h7l-1 8 9-12h-7z"), null), SampleTile("Electronics", null, "Ω"),
        SampleTile("Civil", listOf("M3 21h18M5 21V9l7-5 7 5v12M10 21v-6h4v6"), null),
        SampleTile("Agriculture", CatalogIcons.of("sprout"), null),
    ),
)

/** A page in the look of [style] with a few sample tiles. Nothing in it can be pressed. It is drawn 390 dp wide. */
@Composable
internal fun HomeMock(style: HomeStyle, modifier: Modifier = Modifier) {
    val groups = SAMPLE_GROUPS
    var tab by remember { mutableStateOf(0) }
    val flat = style.tabs != TabsKind.NONE && style.tabsAll
    Column(
        modifier.requiredSize(390.dp, 760.dp).background(HomeStyles.pageBg(style)).then(HomeStyles.glow(style)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row {
                BasicText("One", style = hsText(24, GColors.TextPrimary, FontWeight.SemiBold))
                BasicText("Mate", style = hsText(24, GColors.Amber, FontWeight.SemiBold))
            }
            Box(Modifier.size(36.dp).clip(CircleShape).background(HomeStyles.cardBg(style)))
        }
        Box(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(22.dp)).background(HomeStyles.cardBg(style))) {
            BasicText(tApp("Search modes and tools", "মোড ও টুল খুঁজুন"), style = hsText(14, GColors.TextSecondary), modifier = Modifier.align(Alignment.CenterStart).padding(start = 18.dp))
        }
        // The three looks with their own arrangement of the page (Bento, rows, hero) are drawn the way the real page is
        if (style.layout != 0) HomeMockLayout(style) else {
        if (style.tabs != TabsKind.NONE) {
            val labels = (if (style.tabsAll) listOf(tApp("All", "সব")) else emptyList()) + listOf(0, 1, 2).map { homeGroupName(it) }
            HomeTabs(style, labels.map { if (it.length > 12) it.take(11) + "…" else it }, tab) { tab = it }
        }
        if (style.hero != 0) HomeHero(style, tApp("Basic", "বেসিক"), tApp("Quick everyday math", "দৈনন্দিন হিসাব"), groups[0][0].icon.orEmpty(), true, Modifier.fillMaxWidth()) {}
        val shown = if (style.tabs != TabsKind.NONE && !flat) listOf(tab.coerceIn(0, 2)) else if (style.tabs != TabsKind.NONE && tab > 0) listOf(tab - 1) else listOf(0, 1, 2)
        var n = 0
        shown.forEach { g ->
            if (style.grouped) HomeHeading(style, g)
            val items = groups[g].filter { !(style.hero != 0 && it.name == "Basic") }.let { if (style.cols == 1) it.take(3) else it }
            items.chunked(style.cols).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { s ->
                        StyledTile(
                            s.name, s.icon, s.glyph, homeColorOf(s.name), n, s.name == "Basic", true, Modifier.weight(1f), false, style,
                        ) {}
                        n += 1
                    }
                    repeat(style.cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        }
    }
}

/** The sample tiles of [items] as a grid in the look of [style]. */
@Composable
private fun HomeMockGrid(style: HomeStyle, items: List<SampleTile>) {
    items.chunked(style.cols).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { s -> StyledTile(s.name, s.icon, s.glyph, homeColorOf(s.name), 0, false, true, Modifier.weight(1f), false, style) {} }
            repeat(style.cols - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** One row of sample cards of a fixed width (the rows that swipe sideways on the real page). */
@Composable
private fun HomeMockRow(title: String, hint: String, items: List<SampleTile>, style: HomeStyle, width: Int) {
    HomeSectionTitle(title, hint, 16)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { s -> StyledTile(s.name, s.icon, s.glyph, homeColorOf(s.name), 0, false, true, Modifier.width(width.dp), false, style) {} }
    }
}

/** The sample page of the looks that arrange the page themselves: 1 Bento, 2 rows of cards, 3 hero with Quick access. */
@Composable
private fun HomeMockLayout(style: HomeStyle) {
    val all = SAMPLE_GROUPS.flatten()
    val basic = all[0]
    when (style.layout) {
        1 -> {
            val mini = style.sized(height = 93, tile = TileKind.H, radius = 24, box = 40)
            Row(Modifier.fillMaxWidth().height(196.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeBentoBasic(tApp("Basic", "বেসিক"), tApp("Quick everyday math", "দৈনন্দিন হিসাব"), basic.icon.orEmpty(), Modifier.weight(1f).fillMaxHeight()) {}
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    all.subList(1, 3).forEach { s -> StyledTile(s.name, s.icon, s.glyph, homeColorOf(s.name), 0, false, true, Modifier.fillMaxWidth(), false, mini) {} }
                }
            }
            HomeSectionTitle(tApp("All modes", "সব মোড"), size = 15)
            HomeMockGrid(style, all.drop(3))
        }
        2 -> {
            HomeMockRow(tApp("Pinned", "পিন করা"), tApp("Your top 3", "আপনার সেরা ৩"), all.take(3), style.sized(height = 116), 152)
            listOf(0, 1, 2).forEach { g -> HomeMockRow(homeGroupName(g), tApp("Swipe", "সোয়াইপ"), SAMPLE_GROUPS[g].filter { it.name != "Basic" && it.name != "Scientific" && it.name != "Khata" }.ifEmpty { SAMPLE_GROUPS[g] }, style, 118) }
        }
        else -> {
            HomeHero(style, tApp("Basic", "বেসিক"), tApp("Tap to open the calculator", "ক্যালকুলেটর খুলতে চাপুন"), basic.icon.orEmpty(), true, Modifier.fillMaxWidth()) {}
            HomeSectionTitle(tApp("Quick access", "দ্রুত অ্যাক্সেস"))
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                all.subList(1, 6).forEach { s -> HomeQuickItem(s.name, s.icon, s.glyph, homeColorOf(s.name), Modifier) {} }
            }
            HomeSectionTitle(tApp("All modes", "সব মোড"))
            HomeMockGrid(style, all.drop(6))
        }
    }
}

/**
 * Draws [content] as it would look [designW] by [designH] dp and makes it as wide as the box it is given
 * (the pictures of the home styles and of the keyboard styles in the Settings).
 */
@Composable
internal fun ScaledBox(designW: Float, designH: Float, modifier: Modifier, content: @Composable () -> Unit) {
    BoxWithConstraints(modifier.clipToBounds()) {
        val s = maxWidth.value / designW
        Box(
            Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).graphicsLayer {
                scaleX = s; scaleY = s; transformOrigin = TransformOrigin(0f, 0f)
            },
        ) { content() }
    }
}

/** A picture of a home style: the page is drawn 390 dp wide and made smaller. */
@Composable
private fun ScaledMock(style: HomeStyle, modifier: Modifier) {
    ScaledBox(390f, 760f, modifier) { HomeMock(style) }
}

/** The big preview of one style with the Enable button. */
@Composable
private fun HomePreviewDialog(index: Int, onEnable: () -> Unit, onClose: () -> Unit) {
    val style = HomeStyles.all[index]
    val enabled = UiSettings.homeStyle == index
    AppDialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxSize().background(GColors.Background).systemBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BasicText((if (style.classic) "" else style.code + " · ") + tApp(style.en, style.bn), style = hsText(18, GColors.TextPrimary, FontWeight.SemiBold))
                    BasicText(
                        tApp("Preview of the More page", "মোর পাতার প্রিভিউ") + if (!Features.darkMode) "" else " \u00B7 " + if (HomeStyles.dark) tApp("for the dark theme", "ডার্ক থিমের জন্য") else tApp("for the light theme", "লাইট থিমের জন্য"),
                        style = hsText(12, GColors.TextSecondary),
                    )
                }
                Box(Modifier.size(34.dp).clip(CircleShape).background(GColors.SurfaceHigh).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                    SvgIcon(Icons.Close, 16.dp, GColors.TextPrimary, 2.2f)
                }
            }
            ScaledMock(
                style,
                Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(18.dp)),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) { BasicText(tApp("Close", "বন্ধ"), style = hsText(15, GColors.TextPrimary, FontWeight.Medium)) }
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(if (enabled) GColors.SurfaceHigh else GColors.Amber)
                        .then(if (enabled) Modifier else Modifier.clickable(onClick = onEnable)),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        if (enabled) tApp("Enabled", "চালু আছে") else tApp("Enable", "চালু করুন"),
                        style = hsText(15, if (enabled) GColors.TextSecondary else GColors.Ink, FontWeight.SemiBold),
                    )
                }
            }
        }
    }
}

/** The choice of the look of the More page, for the Settings: pictures, three to a line; a tap opens the preview. */
@Composable
internal fun HomeStylePicker() {
    val context = LocalContext.current
    var preview by remember { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HomeStyles.open.chunked(3).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                line.forEach { idx ->
                    val style = HomeStyles.all[idx]
                    val on = UiSettings.homeStyle == idx
                    val shape = RoundedCornerShape(12.dp)
                    Column(
                        Modifier.weight(1f).clip(shape).clickable { preview = idx },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        // The tiles inside the picture have their own (empty) tap handlers, which used to swallow the tap;
                        // a clear layer on top takes every tap, so the whole picture opens the preview
                        Box(Modifier.fillMaxWidth().height(150.dp)) {
                            ScaledMock(
                                style,
                                Modifier.fillMaxSize().clip(shape)
                                    .chosenTick(on),
                            )
                            Box(Modifier.matchParentSize().clickable { preview = idx })
                        }
                        BasicText(
                            (if (style.classic) "" else style.code + " · ") + tApp(style.en, style.bn), maxLines = 2, overflow = TextOverflow.Ellipsis,
                            style = hsText(11, if (on) GColors.TextPrimary else GColors.TextSecondary, FontWeight.Medium, TextAlign.Center),
                        )
                    }
                }
                repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        BasicText(
            if (!Features.darkMode) tApp("Tap a picture to see the whole page, then press Enable.", "একটি ছবিতে চাপলে পুরো পাতার প্রিভিউ দেখা যাবে, তারপর \"চালু করুন\" চাপুন।")
            else tApp(
                "Tap a picture to see the whole page, then press Enable. The light and the dark theme each keep their own choice.",
                "একটি ছবিতে চাপলে পুরো পাতার প্রিভিউ দেখা যাবে, তারপর \"চালু করুন\" চাপুন। লাইট ও ডার্ক থিম আলাদা আলাদা পছন্দ মনে রাখে।",
            ),
            style = hsText(12, GColors.TextSecondary, FontWeight.Normal),
        )
    }
    preview?.let { i ->
        HomePreviewDialog(i, onEnable = { UiSettings.saveHomeStyle(context, i); preview = null }, onClose = { preview = null })
    }
}

/** The name of the look with the number [i] in HomeStyles.all, for the lines in the Settings. */
internal fun homeStyleNameOf(i: Int): String {
    val s = HomeStyles.all.getOrElse(i) { HomeStyles.all[HomeStyles.DEFAULT_LIGHT] }
    return (if (s.classic) "" else s.code + " \u00B7 ") + tApp(s.en, s.bn)
}

/** The name of the look now chosen. */
internal fun homeStyleName(): String = homeStyleNameOf(UiSettings.homeStyle)
