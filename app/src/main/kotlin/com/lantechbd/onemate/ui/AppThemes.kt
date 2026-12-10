package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

// ---------------------------------------------------------------------------------------------
// App themes: ten complete looks (colours, accent, key shape, home layout) chosen in Settings > Theme.
// Every theme has a light and a dark version. Choosing one switches the whole app at once; the Theme page shows
// every page of the app in the chosen look before it is enabled (swipe through the pages in the preview).
// ---------------------------------------------------------------------------------------------

/** The colours of one theme in one brightness. [tint] holds five (box colour, ink) pairs for icon boxes. */
class ThemePal(
    val bg: Color, val card: Color, val chip: Color, val line: Color, val fg: Color, val sub: Color,
    val key: Color, val op: Color, val opInk: Color, val tint: List<Pair<Color, Color>>,
    val pos: Color, val posBg: Color, val neg: Color, val negBg: Color,
    val accent: Color, val accent2: Color, val onAccent: Color,
)

/**
 * One theme. [basicKeys] and [sciKeys] are the keyboard styles (numbers of KeyStyles.all) it switches on, [grid] chooses the
 * home page layout (true: tile grid, false: sections), [keyShape] is 0 circle, 1 square, 2 wide key (only used in the preview),
 * [raise] is 0 flat, 1 soft shadow, 2 hard lower edge.
 */
class AppTheme(
    val code: String, val en: String, val bn: String, val font: String,
    val light: ThemePal, val dark: ThemePal,
    val basicKeys: Int, val sciKeys: Int, val grid: Boolean, val tileSettings: Boolean,
    val radius: Int, val keyShape: Int, val keyRadius: Int, val keyHeight: Int, val raise: Int,
) {
    fun palFor(isDark: Boolean): ThemePal = if (isDark) dark else light
}

internal object AppThemes {
    /** The standard look of the app (what the app had before the themes), used for the first entry of the list. */
    val standard: AppTheme = AppTheme(
        "V1", "Clean (standard)", "ক্লিন (স্ট্যান্ডার্ড)", "Inter",
        light = ThemePal(
            Color(0xFFF3F4F6), Color(0xFFFFFFFF), Color(0xFFE7E9ED), Color(0xFFE2E4E9), Color(0xFF101114), Color(0xFF6B7280),
            Color(0xFFFFFFFF), Color(0xFFFFF0D4), Color(0xFFA85A00),
            listOf(
                Color(0xFFFFF0D6) to Color(0xFFA85A00), Color(0xFFE4EEFF) to Color(0xFF1F58C2), Color(0xFFDCF4EA) to Color(0xFF13794F),
                Color(0xFFFFE4E9) to Color(0xFFB42A45), Color(0xFFECE6FF) to Color(0xFF5A38BD),
            ),
            Color(0xFF1E8E4E), Color(0xFFDCF4EA), Color(0xFFC0392B), Color(0xFFFFE4E9),
            Color(0xFFE08600), Color(0xFFC77300), Color(0xFF0A0A0A),
        ),
        dark = ThemePal(
            Color(0xFF0A0A0A), Color(0xFF1A1A1A), Color(0xFF242424), Color(0xFF2C2C2C), Color(0xFFF2F2EE), Color(0xFF8E8E8A),
            Color(0xFF1E1E1E), Color(0xFF2E2414), Color(0xFFFFC25E),
            listOf(
                Color(0xFF2B2214) to Color(0xFFFFC25E), Color(0xFF16243A) to Color(0xFF8DBBFF), Color(0xFF12302A) to Color(0xFF6FDDB0),
                Color(0xFF3A1C24) to Color(0xFFFF8FA3), Color(0xFF251F3D) to Color(0xFFBBA6FF),
            ),
            Color(0xFF5FD38D), Color(0xFF12302A), Color(0xFFFF6B5E), Color(0xFF3A1C24),
            Color(0xFFFFB020), Color(0xFFE08600), Color(0xFF0A0A0A),
        ),
        basicKeys = KeyStyles.DEFAULT_BASIC, sciKeys = KeyStyles.DEFAULT_SCI, grid = true, tileSettings = false,
        radius = 22, keyShape = 0, keyRadius = 0, keyHeight = 0, raise = 0,
    )

    /** The ten themes after the standard one. The theme number n (n >= 1) is all[n - 1]; 0 is the standard look. */
    val all: List<AppTheme> = AppThemeData.all

    /** Every entry of the picker: the standard look first. */
    val picker: List<AppTheme> = listOf(standard) + all

    /** The theme that is on now, or null while the standard look is on. */
    val active: AppTheme? get() = all.getOrNull(UiSettings.appTheme - 1)

    fun nameOf(i: Int): String {
        val th = picker.getOrElse(i) { standard }
        return th.code + " · " + tApp(th.en, th.bn)
    }
}

// ---------------------------------------------------------------------------------------------
// The pages of the preview
// ---------------------------------------------------------------------------------------------

private val TM_PAGES = listOf(
    "Home" to "হোম", "Basic keyboard" to "বেসিক কিবোর্ড", "Scientific keyboard" to "সায়েন্টিফিক কিবোর্ড", "Settings" to "সেটিংস",
    "Tool page" to "টুল পেজ", "History" to "হিস্টোরি", "Account" to "অ্যাকাউন্ট", "Khata" to "খাতা",
)

private object TmI {
    const val Basic = "M12 4v8M8 8h8M8 18h8"
    const val Sci = "M5 7h14M9 7v11M15 7v8a3 3 0 0 0 3 3"
    const val Khata = "M6 4h11a1 1 0 0 1 1 1v15H7a1 1 0 0 1-1-1zM9 9h6M9 13h6"
    const val Finance = "M12 3v18M16 7c-1-1-2-1.5-4-1.5-2.5 0-4 1-4 3s1.5 2.5 4 3 4 1 4 3-1.5 3-4 3c-2 0-3.5-.5-4.5-1.5"
    const val Math = "M12 4v16M5 8l14 8M19 8 5 16"
    const val Physics = "M3 12a9 3.6 0 1 0 18 0 9 3.6 0 1 0-18 0M12 3a3.6 9 0 1 0 0 18 3.6 9 0 1 0 0-18"
    const val Chem = "M9 3h6M10 3v6l-5 9a2 2 0 0 0 2 3h10a2 2 0 0 0 2-3l-5-9V3"
    const val Bolt = "M13 3 5 14h6l-1 7 8-11h-6z"
    const val Electronics = "M4 19h5a7 7 0 1 1 6 0h5"
    const val Gear = "M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM12 3v3M12 18v3M3 12h3M18 12h3M5.6 5.6l2.1 2.1M16.3 16.3l2.1 2.1M18.4 5.6l-2.1 2.1M7.7 16.3l-2.1 2.1"
    const val Civil = "M4 11 12 4l8 7v9H4zM10 20v-6h4v6"
    const val Agri = "M12 20v-9M12 11c0-4 3-6 7-6 0 4-3 6-7 6zM12 14c0-3-2-5-6-5 0 3 2 5 6 5z"
    const val Medical = "M9 4h6v5h5v6h-5v5H9v-5H4V9h5z"
    const val User = "M12 4a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM5 20c0-4 3-6 7-6s7 2 7 6"
    const val Back = "M15 5l-7 7 7 7"
    const val Search = "M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM20 20l-4-4"
    const val Star = "M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z"
    const val Pin = "M9 4h6l-1 6 3 3H7l3-3zM12 13v7"
    const val Mouse = "M8 3h8a4 4 0 0 1 4 4v10a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4V7a4 4 0 0 1 4-4zM12 3v7"
    const val Key = "M4 7h16v10H4zM7 10h2M11 10h2M15 10h2M8 14h8"
    const val Look = "M12 3a9 9 0 1 0 0 18 3 3 0 0 0 0-6 3 3 0 0 1 0-6h5a9 9 0 0 0-5-6z"
    const val Lang = "M4 5h9M8 3v2M6 5c0 4 3 7 6 8M12 5c0 4-3 7-7 9M13 21l4-10 4 10M14.5 18h5"
    const val Lock = "M6 11h12v9H6zM9 11V8a3 3 0 0 1 6 0v3"
    const val Cloud = "M7 18a4 4 0 0 1 0-8 5 5 0 0 1 9.6-1A4.5 4.5 0 0 1 17 18z"
    const val Info = "M12 8h.01M11 12h1v5h1M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z"
    const val Trash = "M5 7h14M9 7V4h6v3M7 7l1 13h8l1-13"
    const val Hist = "M4 12a8 8 0 1 0 3-6M4 4v4h4M12 8v4l3 2"
    const val Dl = "M12 4v11M7 11l5 5 5-5M5 20h14"
    const val Plus = "M12 5v14M5 12h14"
    const val Copy = "M8 8h11v12H8zM5 16V4h11"
    const val Share = "M12 15V4M8 8l4-4 4 4M5 13v7h14v-7"
    const val Chevron = "M9 5l7 7-7 7"
    const val Down = "M7 7l5 5 5-5M7 13l5 5 5-5"
}

/** One tile of the home page of the preview: name, icon and the colour group 0 to 4. */
private class TmTile(val name: String, val icon: String, val k: Int)

private val TM_TILES = listOf(
    TmTile("Scientific", TmI.Sci, 0), TmTile("Khata", TmI.Khata, 0), TmTile("Finance", TmI.Finance, 0),
    TmTile("Mathematics", TmI.Math, 1), TmTile("Physics", TmI.Physics, 1), TmTile("Chemistry", TmI.Chem, 1),
    TmTile("Electrical", TmI.Bolt, 2), TmTile("Electronics", TmI.Electronics, 2), TmTile("Mechanical", TmI.Gear, 2),
    TmTile("Civil", TmI.Civil, 2), TmTile("Agriculture", TmI.Agri, 2), TmTile("Medical", TmI.Medical, 3),
)

@Composable
private fun TmT(text: String, size: Int, color: Color, weight: FontWeight = FontWeight.Medium, align: TextAlign = TextAlign.Start, modifier: Modifier = Modifier) {
    BasicText(
        text, modifier, maxLines = 1, overflow = TextOverflow.Clip,
        style = TextStyle(color = color, fontSize = size.sp, fontWeight = weight, fontFamily = InterFamily, textAlign = align),
    )
}

/** A box with the theme's corners, its border and its kind of lift (flat, soft shadow or a hard lower edge). */
private fun Modifier.tmBox(th: AppTheme, p: ThemePal, fill: Color, radius: Dp, border: Boolean = true, lowerEdge: Color = p.line): Modifier {
    val shape = RoundedCornerShape(radius)
    var m: Modifier = this
    if (th.raise == 1) m = m.shadow(5.dp, shape, clip = false)
    if (th.raise == 2) {
        m = m.drawBehind {
            drawRoundRect(lowerEdge, topLeft = Offset(0f, 3.dp.toPx()), size = size, cornerRadius = CornerRadius(radius.toPx(), radius.toPx()))
        }
    }
    m = m.clip(shape).background(fill)
    if (border) m = m
    return m
}

@Composable
private fun TmIcon(path: String, size: Int, color: Color) = SvgIcon(listOf(path), size.dp, color, 1.8f)

@Composable
private fun TmChip(p: ThemePal, path: String, k: Int, size: Int = 36) {
    val tn = p.tint[k.coerceIn(0, 4)]
    Box(Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.32f).dp)).background(tn.first), contentAlignment = Alignment.Center) {
        TmIcon(path, (size * 0.52f).toInt(), tn.second)
    }
}

@Composable
private fun TmRound(p: ThemePal, path: String, size: Int = 38) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(p.card), contentAlignment = Alignment.Center) {
        TmIcon(path, 18, p.fg)
    }
}

@Composable
private fun TmTop(p: ThemePal, title: String, right: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TmRound(p, TmI.Back)
        TmT(title, 19, p.fg, FontWeight.SemiBold, modifier = Modifier.weight(1f))
        right()
    }
}

@Composable
private fun TmLogo(p: ThemePal) {
    Row {
        TmT("One", 22, p.fg, FontWeight.SemiBold)
        TmT("Mate", 22, p.accent, FontWeight.SemiBold)
    }
}

@Composable
private fun TmSearch(th: AppTheme, p: ThemePal, label: String) {
    Row(
        Modifier.fillMaxWidth().height(48.dp).tmBox(th, p, p.card, 24.dp).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TmIcon(TmI.Search, 18, p.sub)
        TmT(label, 14, p.sub)
    }
}

@Composable
private fun TmPill(p: ThemePal, text: String, on: Boolean = false) {
    Box(
        Modifier.clip(RoundedCornerShape(18.dp)).background(if (on) p.accent else p.card)
            .then(if (on) Modifier else Modifier).padding(horizontal = 16.dp, vertical = 8.dp),
    ) { TmT(text, 13, if (on) p.onAccent else p.fg, FontWeight.SemiBold) }
}

@Composable
private fun TmAccentBox(th: AppTheme, p: ThemePal, modifier: Modifier, radius: Dp, content: @Composable () -> Unit) {
    Box(
        modifier.tmBox(th, p, Color.Transparent, radius, border = false, lowerEdge = p.accent2)
            .background(Brush.linearGradient(listOf(p.accent, p.accent2))),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun TmGroup(th: AppTheme, p: ThemePal, title: String, rows: List<Triple<String, String, String>>, ks: List<Int>) {
    Column {
        TmT(title, 11, p.sub, FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp, bottom = 7.dp))
        Column(Modifier.fillMaxWidth().tmBox(th, p, p.card, th.radius.dp)) {
            rows.forEachIndexed { i, r ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
                Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TmChip(p, r.second, ks[i])
                    TmT(r.first, 15, p.fg, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (r.third.isNotEmpty()) TmT(r.third, 13, p.sub)
                    TmIcon(TmI.Chevron, 16, p.sub)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.TmHome(th: AppTheme, p: ThemePal) {
    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        TmLogo(p)
        TmRound(p, TmI.User)
    }
    TmSearch(th, p, "Search modes and tools")
    TmAccentBox(th, p, Modifier.fillMaxWidth().height(106.dp), th.radius.dp + 4.dp) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                TmT("Basic", 24, p.onAccent, FontWeight.SemiBold)
                TmT("Quick everyday math", 12, p.onAccent)
            }
            Column(Modifier.width(98.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF17181C)).padding(9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TmT("1,248.50", 14, Color.White, FontWeight.SemiBold, TextAlign.End, Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.weight(1f).height(15.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xFF3A3C44)))
                    Box(Modifier.weight(1f).height(15.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xFF3A3C44)))
                    Box(Modifier.weight(1f).height(15.dp).clip(RoundedCornerShape(7.dp)).background(p.accent))
                }
            }
        }
    }
    if (th.grid) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { TmPill(p, "Favorite"); TmPill(p, "Pin"); TmPill(p, "Top") }
        TM_TILES.chunked(3).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                line.forEach { tl ->
                    Column(
                        Modifier.weight(1f).height(92.dp).tmBox(th, p, p.card, 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                    ) {
                        TmChip(p, tl.icon, tl.k, 40)
                        TmT(tl.name, 12, p.fg, FontWeight.SemiBold)
                    }
                }
            }
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(TM_TILES[0], TM_TILES[1], TM_TILES[2], TmTile("Convert", TmI.Math, 1)).forEach { tl ->
                val tn = p.tint[tl.k]
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(60.dp).tmBox(th, p, tn.first, 30.dp, border = false), contentAlignment = Alignment.Center) { TmIcon(tl.icon, 26, tn.second) }
                    TmT(tl.name, 11, p.fg, FontWeight.SemiBold)
                }
            }
        }
        listOf("MATH AND SCIENCE" to TM_TILES.subList(3, 6), "ENGINEERING" to TM_TILES.subList(6, 10), "LIFE" to TM_TILES.subList(10, 12)).forEach { (name, items) ->
            Column {
                TmT(name, 11, p.sub, FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp, bottom = 7.dp))
                items.chunked(2).forEach { line ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        line.forEach { tl ->
                            Row(
                                Modifier.weight(1f).height(56.dp).tmBox(th, p, p.card, 20.dp).padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                TmChip(p, tl.icon, tl.k, 36)
                                TmT(tl.name, 13, p.fg, FontWeight.SemiBold)
                            }
                        }
                        if (line.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.TmKeys(th: AppTheme, p: ThemePal, sci: Boolean) {
    Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TmLogo(p)
        Box(Modifier.size(32.dp).clip(CircleShape).background(Color(0xFF7B3FA8)), contentAlignment = Alignment.Center) { TmIcon(TmI.Down, 15, Color.White) }
        Spacer(Modifier.weight(1f))
        TmRound(p, TmI.User, 34)
    }
    Column(Modifier.fillMaxWidth().height(if (sci) 80.dp else 128.dp).padding(horizontal = 6.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Bottom) {
        TmT("1,248 × 3.5", 14, p.sub, modifier = Modifier.padding(bottom = 2.dp))
        TmT("4,368", if (sci) 46 else 60, p.fg, FontWeight.SemiBold)
    }
    if (sci) {
        val names = listOf("sin", "cos", "tan", "π", "sinh", "cosh", "tanh", "e")
        val ks = listOf(1, 1, 1, 0, 2, 2, 2, 0)
        Column(Modifier.fillMaxWidth().tmBox(th, p, p.card, 20.dp).padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            names.chunked(4).forEachIndexed { r, line ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    line.forEachIndexed { c, n ->
                        val tn = p.tint[ks[r * 4 + c]]
                        Box(Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(12.dp)).background(tn.first), contentAlignment = Alignment.Center) {
                            TmT(n, 13, tn.second, FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth().height(42.dp).tmBox(th, p, p.card, 21.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf("AC", "M", "±", "%", "CE", "⌫").forEach { TmT(it, 14, p.fg, FontWeight.SemiBold, TextAlign.Center, Modifier.weight(1f)) }
    }
    Spacer(Modifier.weight(1f))
    val rows = listOf(listOf("7", "8", "9", "÷"), listOf("4", "5", "6", "×"), listOf("1", "2", "3", "−"), listOf("0", ".", "=", "+"))
    Column(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                line.forEach { k ->
                    val isEq = k == "="
                    val isOp = k in listOf("÷", "×", "−", "+")
                    val fill = if (isEq) p.accent else if (isOp) p.op else p.key
                    val ink = if (isEq) p.onAccent else if (isOp) p.opInk else p.fg
                    val h = if (sci) 58 else th.keyHeight
                    val radius: Dp = if (sci) (if (th.keyShape == 1) minOf(th.keyRadius, 20) else 29).dp
                    else if (th.keyShape == 0) 60.dp else th.keyRadius.dp
                    val size = if (sci || th.keyShape == 2) Modifier.weight(1f).height((if (sci) 58 else h).dp)
                    else Modifier.weight(1f).aspectRatio(1f)
                    Box(
                        size.tmBox(th, p, fill, radius, border = !isEq && !isOp, lowerEdge = if (isEq) p.accent2 else p.line),
                        contentAlignment = Alignment.Center,
                    ) { TmT(k, if (sci) 24 else 28, ink, FontWeight.Medium) }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.TmSettings(th: AppTheme, p: ThemePal) {
    TmTop(p, "Settings")
    Row(
        Modifier.fillMaxWidth().height(48.dp).tmBox(th, p, p.card, 24.dp).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TmIcon(TmI.Search, 18, p.sub)
        TmT("Search settings", 14, p.sub, modifier = Modifier.weight(1f))
    }
    if (th.tileSettings) {
        val items = listOf(
            Triple("Display", TmI.Look, "Auto"), Triple("Language", TmI.Lang, "English"), Triple("Keyboard style", TmI.Key, "Soft"),
            Triple("Mouse", TmI.Mouse, ""), Triple("Numbers", TmI.Gear, ""), Triple("PIN and lock", TmI.Lock, "On"),
            Triple("Backup", TmI.Cloud, ""), Triple("Recycle Bin", TmI.Trash, ""),
        )
        val ks = listOf(0, 1, 3, 2, 4, 0, 1, 3)
        items.chunked(2).forEachIndexed { r, line ->
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                line.forEachIndexed { c, itm ->
                    val tn = p.tint[ks[r * 2 + c]]
                    Column(Modifier.weight(1f).height(104.dp).tmBox(th, p, p.card, 24.dp).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Box(Modifier.size(42.dp).clip(CircleShape).background(tn.first), contentAlignment = Alignment.Center) { TmIcon(itm.second, 22, tn.second) }
                        Column {
                            TmT(itm.first, 15, p.fg, FontWeight.SemiBold)
                            TmT(itm.third.ifEmpty { " " }, 12, p.sub)
                        }
                    }
                }
            }
        }
    } else {
        TmGroup(th, p, "DISPLAY", listOf(Triple("Display", TmI.Look, "Auto"), Triple("Language", TmI.Lang, "English"), Triple("Keyboard style", TmI.Key, "Soft")), listOf(0, 1, 0))
        TmGroup(th, p, "INPUT", listOf(Triple("Mouse", TmI.Mouse, ""), Triple("Numbers and pages", TmI.Gear, "")), listOf(2, 4))
        TmGroup(
            th, p, "ACCOUNT AND SAFETY",
            listOf(Triple("PIN and lock", TmI.Lock, "On"), Triple("Backup and sync", TmI.Cloud, ""), Triple("Recycle Bin", TmI.Trash, ""), Triple("Meet the Developer", TmI.Info, "")),
            listOf(4, 1, 3, 2),
        )
    }
}

@Composable
private fun TmField(th: AppTheme, p: ThemePal, label: String, value: String, unit: String, modifier: Modifier) {
    Column(modifier.tmBox(th, p, p.card, 18.dp).padding(horizontal = 14.dp, vertical = 10.dp)) {
        TmT(label, 11, p.sub, FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            TmT(value, 24, p.fg, FontWeight.SemiBold)
            TmT(unit, 13, p.sub, FontWeight.SemiBold)
        }
    }
}

@Composable
private fun TmResult(th: AppTheme, p: ThemePal, label: String, value: String, hot: Boolean) {
    val m = Modifier.fillMaxWidth().height(56.dp)
    if (hot) {
        TmAccentBox(th, p, m, 18.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TmT(label, 14, p.onAccent, FontWeight.SemiBold)
                TmT(value, 22, p.onAccent, FontWeight.SemiBold)
            }
        }
    } else {
        Row(m.tmBox(th, p, p.card, 18.dp).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TmT(label, 14, p.fg, FontWeight.SemiBold)
            TmT(value, 22, p.fg, FontWeight.SemiBold)
        }
    }
}

@Composable
private fun TmButton(th: AppTheme, p: ThemePal, text: String, icon: String, hot: Boolean, modifier: Modifier) {
    if (hot) {
        TmAccentBox(th, p, modifier.height(52.dp), 26.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TmIcon(icon, 18, p.onAccent); TmT(text, 15, p.onAccent, FontWeight.SemiBold)
            }
        }
    } else {
        Row(
            modifier.height(52.dp).tmBox(th, p, p.card, 26.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) { TmIcon(icon, 18, p.fg); TmT(text, 15, p.fg, FontWeight.SemiBold) }
    }
}

@Composable
private fun ColumnScope.TmTool(th: AppTheme, p: ThemePal) {
    TmTop(p, "Cable size") { TmRound(p, TmI.Star); TmRound(p, TmI.Pin) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TmField(th, p, "CURRENT", "32", "A", Modifier.weight(1f)); TmField(th, p, "LENGTH", "30", "m", Modifier.weight(1f))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TmField(th, p, "VOLTAGE", "230", "V", Modifier.weight(1f)); TmField(th, p, "ALLOWED DROP", "3", "%", Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { TmPill(p, "Copper", true); TmPill(p, "Aluminium") }
    TmResult(th, p, "Copper", "6 mm²", true)
    TmResult(th, p, "Aluminium", "10 mm²", false)
    TmT("By voltage drop only. Check the current rating too.", 12, p.sub, modifier = Modifier.padding(horizontal = 6.dp))
    Spacer(Modifier.weight(1f))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TmButton(th, p, "Copy", TmI.Copy, false, Modifier.weight(1f)); TmButton(th, p, "Share", TmI.Share, true, Modifier.weight(1f))
    }
}

@Composable
private fun ColumnScope.TmHistory(th: AppTheme, p: ThemePal) {
    TmTop(p, "History") { TmRound(p, TmI.Dl); TmRound(p, TmI.Trash) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { TmPill(p, "All", true); TmPill(p, "Starred"); TmPill(p, "Pinned") }
    listOf(
        Triple("1,248 × 3.5", "4,368", "10:42"), Triple("sin(30°) + 2²", "4.5", "10:31"), Triple("Cable size · 32 A, 30 m", "6 mm²", "09:58"),
        Triple("18% of 2,450", "441", "Yesterday"), Triple("√144 ÷ 3", "4", "Yesterday"), Triple("1,000 ÷ 7", "142.857143", "Yesterday"),
    ).forEachIndexed { i, r ->
        Row(Modifier.fillMaxWidth().tmBox(th, p, p.card, 18.dp).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                TmT(r.first, 12, p.sub, FontWeight.SemiBold)
                TmT(r.second, 22, p.fg, FontWeight.SemiBold)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TmT(r.third, 11, p.sub, FontWeight.SemiBold)
                TmIcon(TmI.Star, 17, if (i == 0 || i == 2) p.accent else p.sub)
            }
        }
    }
}

@Composable
private fun ColumnScope.TmAccount(th: AppTheme, p: ThemePal) {
    TmTop(p, "Account")
    Row(Modifier.fillMaxWidth().tmBox(th, p, p.card, th.radius.dp).padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        TmAccentBox(th, p, Modifier.size(60.dp), 30.dp) { TmT("K", 24, p.onAccent, FontWeight.SemiBold) }
        Column(Modifier.weight(1f)) {
            TmT("Your name", 18, p.fg, FontWeight.SemiBold)
            TmT("you@example.com", 13, p.sub)
        }
        Box(Modifier.clip(RoundedCornerShape(14.dp)).background(p.posBg).padding(horizontal = 12.dp, vertical = 6.dp)) { TmT("Synced", 12, p.pos, FontWeight.SemiBold) }
    }
    TmGroup(th, p, "YOUR DATA", listOf(Triple("Backup now", TmI.Cloud, "Today"), Triple("Saved results", TmI.Hist, "12"), Triple("Recycle Bin", TmI.Trash, "3")), listOf(1, 0, 2))
    TmGroup(th, p, "SAFETY", listOf(Triple("PIN and lock", TmI.Lock, "On"), Triple("Privacy and terms", TmI.Info, "")), listOf(4, 0))
    Spacer(Modifier.weight(1f))
    Box(Modifier.fillMaxWidth().height(52.dp).tmBox(th, p, p.card, 26.dp), contentAlignment = Alignment.Center) { TmT("Sign out", 15, p.neg, FontWeight.SemiBold) }
}

@Composable
private fun ColumnScope.TmKhata(th: AppTheme, p: ThemePal) {
    TmTop(p, "Khata") { TmRound(p, TmI.Search) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(p.posBg).padding(14.dp)) {
            TmT("TO GET", 11, p.pos, FontWeight.SemiBold)
            TmT("৳ 18,400", 24, p.pos, FontWeight.SemiBold)
        }
        Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(p.negBg).padding(14.dp)) {
            TmT("TO GIVE", 11, p.neg, FontWeight.SemiBold)
            TmT("৳ 6,250", 24, p.neg, FontWeight.SemiBold)
        }
    }
    listOf(Triple("Rahim Store", "12,000", true), Triple("Karim", "6,400", true), Triple("Supplier A", "4,250", false), Triple("Jamal", "2,000", false)).forEach { r ->
        val c = if (r.third) p.pos else p.neg
        val b = if (r.third) p.posBg else p.negBg
        Row(Modifier.fillMaxWidth().tmBox(th, p, p.card, 18.dp).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(b), contentAlignment = Alignment.Center) { TmT(r.first.take(1), 16, c, FontWeight.SemiBold) }
            Column(Modifier.weight(1f)) {
                TmT(r.first, 15, p.fg, FontWeight.SemiBold)
                TmT(if (r.third) "You will get" else "You will give", 12, p.sub)
            }
            TmT("৳ " + r.second, 17, c, FontWeight.SemiBold)
        }
    }
    Spacer(Modifier.weight(1f))
    TmButton(th, p, "Add entry", TmI.Plus, true, Modifier.fillMaxWidth())
}

/** One page of the app drawn in a theme, 390 x 844 dp (the preview makes it smaller). */
@Composable
internal fun ThemePage(th: AppTheme, p: ThemePal, page: Int) {
    Column(
        Modifier.size(390.dp, 844.dp).background(p.bg).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (page) {
            0 -> TmHome(th, p)
            1 -> TmKeys(th, p, false)
            2 -> TmKeys(th, p, true)
            3 -> TmSettings(th, p)
            4 -> TmTool(th, p)
            5 -> TmHistory(th, p)
            6 -> TmAccount(th, p)
            else -> TmKhata(th, p)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The picker in Settings and the full preview
// ---------------------------------------------------------------------------------------------

@Composable
private fun ThemePreviewDialog(index: Int, onEnable: () -> Unit, onClose: () -> Unit) {
    val th = AppThemes.picker[index]
    val enabled = UiSettings.appTheme == index
    var showDark by remember { mutableStateOf(UiSettings.shownDark) }
    val pager = rememberPagerState(pageCount = { TM_PAGES.size })
    val p = th.palFor(showDark)
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxSize().background(GColors.Background).systemBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BasicText(th.code + " · " + tApp(th.en, th.bn), style = TextStyle(color = GColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                    BasicText(
                        tApp(TM_PAGES[pager.currentPage].first, TM_PAGES[pager.currentPage].second) + " · " + tApp("swipe to see every page", "সোয়াইপ করে সব পেজ দেখুন"),
                        style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily),
                    )
                }
                Box(Modifier.size(34.dp).clip(CircleShape).background(GColors.SurfaceHigh).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                    SvgIcon(Icons.Close, 16.dp, GColors.TextPrimary, 2.2f)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false to tApp("Light", "লাইট"), true to tApp("Dark", "ডার্ক")).forEach { (d, label) ->
                    val on = showDark == d
                    Box(
                        Modifier.clip(RoundedCornerShape(16.dp)).background(if (on) GColors.Amber else GColors.SurfaceHigh).clickable { showDark = d }.padding(horizontal = 16.dp, vertical = 7.dp),
                    ) { BasicText(label, style = TextStyle(color = if (on) GColors.Ink else GColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily)) }
                }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth(), pageSpacing = 12.dp) { page ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ScaledBox(
                        390f, 844f,
                        Modifier.fillMaxHeight().aspectRatio(390f / 844f).clip(RoundedCornerShape(18.dp)),
                    ) { ThemePage(th, p, page) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) { BasicText(tApp("Close", "বন্ধ"), style = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily)) }
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(if (enabled) GColors.SurfaceHigh else GColors.Amber)
                        .then(if (enabled) Modifier else Modifier.clickable(onClick = onEnable)),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        if (enabled) tApp("Enabled", "চালু আছে") else tApp("Enable", "চালু করুন"),
                        style = TextStyle(color = if (enabled) GColors.TextSecondary else GColors.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                    )
                }
            }
        }
    }
}

/** The list of the themes for Settings > Theme: a colour strip, the name and a mark on the one that is on; a tap opens the preview. */
@Composable
internal fun ThemePicker() {
    val context = LocalContext.current
    var preview by remember { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppThemes.picker.forEachIndexed { i, th ->
            val on = UiSettings.appTheme == i
            val p = th.palFor(UiSettings.shownDark)
            val shape = RoundedCornerShape(14.dp)
            Row(
                Modifier.fillMaxWidth().clip(shape).background(GColors.SurfaceHigh)
                    .border(if (on) 2.dp else 1.dp, if (on) GColors.Amber else Color.Transparent, shape)
                    .clickable { preview = i }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.clip(RoundedCornerShape(10.dp))) {
                    listOf(p.bg, p.card, p.accent, p.op).forEach { Box(Modifier.size(width = 14.dp, height = 40.dp).background(it)) }
                }
                Column(Modifier.weight(1f)) {
                    BasicText(th.code + " · " + tApp(th.en, th.bn), maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                    BasicText(th.font, maxLines = 1, style = TextStyle(color = GColors.TextSecondary, fontSize = 11.sp, fontFamily = InterFamily))
                }
                if (on) BasicText(tApp("On", "চালু"), style = TextStyle(color = GColors.AmberText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            }
        }
        BasicText(
            tApp(
                "Tap a theme to see every page of the app in it (swipe through the pages), then press Enable. The change applies to the whole app at once.",
                "একটি থিমে চাপলে অ্যাপের সব পেজ সেই থিমে দেখা যাবে (সোয়াইপ করুন), তারপর \"চালু করুন\" চাপুন। পুরো অ্যাপে একসাথে বদলে যাবে।",
            ),
            style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily),
        )
    }
    preview?.let { i ->
        ThemePreviewDialog(i, onEnable = { UiSettings.saveAppTheme(context, i); preview = null }, onClose = { preview = null })
    }
}
