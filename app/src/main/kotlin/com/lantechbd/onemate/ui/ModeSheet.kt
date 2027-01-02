package com.lantechbd.onemate.ui

import androidx.compose.foundation.layout.imePadding
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.horizontalScroll
import com.lantechbd.onemate.engine.MoreSearch
import com.lantechbd.onemate.engine.UsageRank
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// The More sheet: mode tiles, the tools under them, favourites and pins, and the routes of the number-box tools.

private data class ModeItem(
    val name: String,
    val bn: String,
    val icon: List<String>? = null,
    val glyph: String? = null,
    val available: Boolean = false,
)

private val modeItemsAll = listOf(
    ModeItem("Basic", "বেসিক", icon = BASIC_ICON, available = true),
    ModeItem("Scientific", "সায়েন্টিফিক", glyph = "\u03C0", available = true),
    ModeItem("Khata", "হিসাব", icon = listOf("M6 3h11a2 2 0 0 1 2 2v16H8a2 2 0 0 1-2-2z", "M6 19a2 2 0 0 1 2-2h11", "M10 8h6M10 12h6"), available = true),
    ModeItem("Measure", "মাপ", icon = listOf("M3 17L17 3l4 4L7 21z", "M7 13l2 2M10 10l2 2M13 7l2 2"), available = true),
    ModeItem("Programmer", "প্রোগ্রামার", icon = listOf("M8 7l-5 5 5 5M16 7l5 5-5 5"), available = true),
    ModeItem("Medical", "মেডিকেল", icon = listOf("M9 3h6v6h6v6h-6v6H9v-6H3V9h6z"), available = true),
    ModeItem("Electrical", "ইলেকট্রিক্যাল", icon = listOf("M13 2L4 14h7l-1 8 9-12h-7z"), available = true),
    ModeItem("Electronics", "ইলেকট্রনিক্স", glyph = "\u03A9", available = true),
    ModeItem("Mechanical", "মেকানিক্যাল", icon = listOf("M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z", "M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1M4.9 19.1L7 17M17 7l2.1-2.1"), available = true),
    ModeItem("Civil", "সিভিল", icon = listOf("M3 21h18M5 21V9l7-5 7 5v12M10 21v-6h4v6"), available = true),
    ModeItem("Agriculture", "কৃষি", icon = CatalogIcons.of("sprout"), available = true),
    ModeItem("Engineering", "ইঞ্জিনিয়ারিং", icon = listOf("M12 9a3 3 0 1 0 0.01 0M12 3v3M12 18v3M3 12h3M18 12h3M5.6 5.6l2.1 2.1M16.3 16.3l2.1 2.1M18.4 5.6l-2.1 2.1M7.7 16.3l-2.1 2.1"), available = true),
    ModeItem("Math formulas", "গণিতের সূত্র", icon = listOf("M9 4c-2 0-3 1-3 3v10c0 2-1 3-3 3M5 11h5M13 11l6 7M19 11l-6 7"), available = true),
    ModeItem("Physics formulas", "পদার্থবিজ্ঞানের সূত্র", icon = listOf("M12 3c3 3 3 15 0 18M3 12c3-3 15-3 18 0M12 12h.01"), available = true),
    ModeItem("Manual", "ম্যানুয়াল", icon = listOf("M4 5c3-1 6-1 8 1 2-2 5-2 8-1v13c-3-1-6-1-8 1-2-2-5-2-8-1zM12 6v13"), available = true),
)

/** The modes shown: Measure only when this build has it. */
private val modeItems: List<ModeItem> get() = modeItemsAll.filter { Features.measure || it.name != "Measure" }

/** One tool inside a category: the name shown, its Bengali name and the key the tool screen opens with. */
private data class CatTool(val name: String, val bn: String, val key: String)

/** A category of the "More" sheet with the tools under it. */
private data class ToolCategory(val name: String, val bn: String, val icon: List<String>, val tools: List<CatTool>)

private val toolCategories = listOf(
    ToolCategory("Mathematics", "গণিত", listOf("M5 12h14M12 5v14M6 19l12-14"), listOf(
        CatTool("Equation", "সমীকরণ", "equation"), CatTool("Statistics", "পরিসংখ্যান", "stats"), CatTool("Matrix", "ম্যাট্রিক্স", "matrix"),
        CatTool("Vector", "ভেক্টর", "vector"), CatTool("Complex", "জটিল সংখ্যা", "complex"), CatTool("Calculus", "ক্যালকুলাস", "calculus"),
        CatTool("Solve", "সলভ", "solve"), CatTool("Table", "টেবিল", "table"), CatTool("Number theory", "সংখ্যাতত্ত্ব", "numth"),
        CatTool("Distribution", "ডিস্ট্রিবিউশন", "distribution"), CatTool("Number", "সংখ্যা", "number"), CatTool("Inequality", "অসমতা", "inequality"),
        CatTool("Polynomial", "বহুপদী", "poly"), CatTool("Algebra", "বীজগণিত", "cas"), CatTool("Graph", "গ্রাফ", "graph"),
        CatTool("Geometry", "জ্যামিতি", "geometry"), CatTool("Function", "ফাংশন", "funcs"), CatTool("Verify", "যাচাই", "verify"),
    )),
    ToolCategory("Chemistry", "রসায়ন", listOf("M9 3h6M10 3v6l-5 9a2 2 0 0 0 2 3h10a2 2 0 0 0 2-3l-5-9V3"), listOf(
        CatTool("Chemistry", "রসায়ন", "chem"), CatTool("Periodic Table", "পর্যায় সারণি", "periodic"),
    )),
    ToolCategory("Finance", "ফাইন্যান্স", listOf("M12 3v18M16 7.5c0-1.5-1.8-2.5-4-2.5s-4 1-4 2.5 1.8 2.5 4 2.5 4 1 4 2.5-1.8 2.5-4 2.5-4-1-4-2.5"), listOf(
        CatTool("Finance", "ফাইন্যান্স", "finance"),
    )),
    ToolCategory("Converters", "কনভার্টার", listOf("M7 7h13M16 3l4 4-4 4M17 17H4M8 13l-4 4 4 4"), listOf(
        CatTool("Unit Converter", "ইউনিট কনভার্টার", "convert"), CatTool("Currency", "মুদ্রা", "currency"),
    )),
    ToolCategory("Utilities", "ইউটিলিটি", listOf("M4 4h6v6H4z", "M4 14h6v6H4z", "M14 14h6v6h-6z", "M14 7h6M17 4v6"), listOf(
        CatTool("QR Code", "কিউআর কোড", "qr"), CatTool("Date", "তারিখ", "date"), CatTool("Scan/Draw", "স্ক্যান/ড্র", "scan"),
    )),
    ToolCategory("Productivity", "প্রোডাক্টিভিটি", listOf("M5 4h14v16H5zM9 9h6M9 13h6"), listOf(
        CatTool("Notebook", "নোটবুক", "notebook"), CatTool("Sheet", "শিট", "sheet"),
    )),
    ToolCategory("Programming", "প্রোগ্রামিং", listOf("M8 7l-5 5 5 5M16 7l5 5-5 5"), listOf(
        // v0.1.224: Base-N moved here from Mathematics; Number theory took its place there
        CatTool("Base-N", "বেস-এন", "basen"), CatTool("Program", "প্রোগ্রাম", "program"),
    )),
)

/** The name of a tool page, as the box of its own settings calls it. */
internal fun toolPageName(key: String): String {
    toolCategories.flatMap { it.tools }.firstOrNull { it.key == key }?.let { return t(it.name, it.bn) }
    EVERY_TILES.firstOrNull { "ev_" + it.id == key }?.let { return t(it.full, it.fullBn) }
    return when (key) {
        "measure" -> t("Measure", "মাপ")
        "ev_donate" -> t("Stay with us", "পাশে থাকুন")
        "cat" -> t("Calculator lists", "ক্যালকুলেটরের তালিকা")
        "eng" -> t("Engineering", "ইঞ্জিনিয়ারিং")
        "formulas" -> t("Math formulas", "গণিতের সূত্র")
        "physics" -> t("Physics formulas", "পদার্থবিজ্ঞানের সূত্র")
        "manual" -> t("Manual", "ম্যানুয়াল")
        "calc" -> "CALC"
        "solvex" -> "SOLVE"
        "quartic" -> t("Degree four", "চতুর্ঘাত")
        "statsplus" -> t("Statistics+", "পরিসংখ্যান+")
        "numth" -> t("Number theory", "সংখ্যাতত্ত্ব")
        "agri" -> t("Agriculture", "কৃষি")
        "elec" -> t("Electrical", "ইলেকট্রিক্যাল")
        "elcn" -> t("Electronics", "ইলেকট্রনিক্স")
        "med" -> t("Medical", "মেডিকেল")
        "prog" -> t("Programmer", "প্রোগ্রামার")
        "progtext" -> t("Text and codes", "লেখা ও কোড")
        "tapcount" -> t("Pulse and breathing", "নাড়ি ও শ্বাস")
        "flashquiz" -> t("Flashcards and quiz", "ফ্ল্যাশকার্ড ও কুইজ")
        "oled" -> t("Image to OLED bytes", "ছবি থেকে OLED বাইট")
        "algoanim" -> t("Algorithm animation", "অ্যালগরিদম অ্যানিমেশন")
        "netlab" -> t("API · DNS · SSL", "API · DNS · SSL")
        "devinfo" -> t("Device info", "ডিভাইস তথ্য")
        else -> key.replaceFirstChar { it.uppercaseChar() }
    }
}

/** The calculators of a tool that is made only of number boxes, or null for a tool with a screen of its own. */
internal fun boxKinds(id: String, angle: Int): List<ToolKind>? = when (id) {
    "complex" -> complexKinds(angle)
    "distribution" -> distributionKinds()
    "number" -> numberKinds()
    "quartic" -> quarticKinds()
    "finance" -> financeKinds()
    "statsplus" -> statsPlusKinds()
    "geometry" -> geometryKinds()
    "date" -> dateKinds()
    "poly" -> polynomialKinds()
    "numth" -> numberTheoryKinds()
    "eng" -> engineeringKinds()
    "inequality" -> inequalityKinds()
    "agri" -> agriKinds()
    "med" -> medicalKinds()
    "prog" -> programmerKinds()
    "elec" -> electricalKinds()
    "elcn" -> electronicsKinds()
    else -> null
}

/** Number-box tools that a catalog link may open on a chosen calculator ("eng@3"). */
internal val BOX_PICK = setOf("finance", "eng", "agri", "med", "prog", "elec", "elcn", "date")

/** The heading of a number-box tool page. */
internal fun boxTitle(id: String): String = when (id) {
    "complex" -> t("Complex numbers", "জটিল সংখ্যা")
    "distribution" -> t("Distribution", "বন্টন")
    "number" -> t("Number tools", "সংখ্যার টুল")
    "quartic" -> t("Degree four", "চতুর্ঘাত সমীকরণ")
    "finance" -> t("Finance", "আর্থিক হিসাব")
    "geometry" -> t("Geometry", "জ্যামিতি")
    "date" -> t("Date", "তারিখ")
    "poly" -> t("Polynomial", "বহুপদী সমীকরণ")
    "eng" -> t("Engineering", "প্রকৌশল")
    "inequality" -> t("Inequality", "অসমতা")
    else -> toolPageName(id)
}

/** The entry the More sheet asked for inside a tool (a kind of Engineering, a group of formulas), taken once by the tool when it opens. */
internal object ToolPick {
    var arg: String? = null
    fun take(): String? { val a = arg; arg = null; return a }
}

/** A tile of the More sheet with what opens under it with its plus (empty for a plain mode). */
private data class ModeEntry(val item: ModeItem, val subs: List<CatTool>)

/** The tools inside a mode of the More sheet: the kinds of Engineering and the groups of the two formula lists. */
private fun subToolsOf(mode: String): List<CatTool> = when (mode) {
    "Engineering" -> engineeringKinds().mapIndexed { i, k -> CatTool(k.title, k.title, "eng@$i") }
    "Math formulas" -> com.lantechbd.onemate.engine.Formulas.MATH.map { g -> CatTool(g.title, g.bn, "formulas@" + g.title) }
    "Physics formulas" -> com.lantechbd.onemate.engine.Formulas.PHYSICS.map { g -> CatTool(g.title, g.bn, "physics@" + g.title) }
    else -> emptyList()
}

/** All tiles in one grid: the working modes, then the categories of tools, and last the modes that are not ready yet. */
private val modeEntries: List<ModeEntry> get() =
    modeItems.filter { it.available }.map { ModeEntry(it, subToolsOf(it.name)) } +
        toolCategories.map { c -> ModeEntry(ModeItem(c.name, c.bn, icon = c.icon, available = true), c.tools) } +
        modeItems.filter { !it.available }.map { ModeEntry(it, emptyList()) }

// Soft gold of the More sheet icons and the colour of an open tile, its pointer and its panel border
private val SoftGold: Color get() = GColors.Amber.copy(alpha = 0.78f)
private val OpenGold: Color get() = GColors.Amber.copy(alpha = 0.92f)
// Tile background of the More sheet: darker than the sheet in the dark theme
private val TileBg: Color get() = if (!HomeStyles.current.classic) HomeStyles.cardBg() else if (GColors.Surface.luminance() < 0.5f) Color(0xFF0F131B) else GColors.SurfaceHigh
// The sheet itself is almost black in the dark theme; the badges take the same colour with a gold ring
// Same black as the Basic keypad / home page
private val SheetBg: Color get() = if (!HomeStyles.current.classic) HomeStyles.pageBg() else if (GColors.Surface.luminance() < 0.5f) GColors.Background else GColors.Surface
// A thin light edge around a tile in the dark theme
// No outline strokes on the home page tiles, search bar, chips and avatar (v0.1.204); the chosen tile keeps its amber ring
private val TileEdge: Color get() = Color.Transparent

// Double arrows of the More sheet badges (24 x 24 grid)
private val DOUBLE_DOWN = listOf("M7 7l5 5 5-5", "M7 13l5 5 5-5")
private val DOUBLE_UP = listOf("M7 17l5-5 5 5", "M7 11l5-5 5 5")

// Most used: three tiles of four small buttons each
private const val MOST_SLOTS = 12
private val MOST_ICON = listOf("M5 20v-8M12 20V5M19 20v-11")

// Favorite star and Pin icons of the More sheet (24 x 24 grid)
internal val STAR_ICON = listOf("M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z")
internal val PIN_ICON = listOf("M9 4h6l-1 6 3 3v2H7v-2l3-3z", "M12 15v6")

/** Favorites and pins of the More sheet tiles. An id is "m:" + mode name or "t:" + tool key. Saved on the phone only. */
internal object ModeMarks {
    val favs = androidx.compose.runtime.mutableStateListOf<String>()
    val pins = androidx.compose.runtime.mutableStateListOf<String>()
    private var loaded = false

    fun ensure(context: android.content.Context) {
        if (loaded) return
        loaded = true
        val p = context.getSharedPreferences("ui_settings", android.content.Context.MODE_PRIVATE)
        favs.addAll((p.getString("modeFavs", "") ?: "").split("|").filter { it.isNotEmpty() })
        pins.addAll((p.getString("modePins", "") ?: "").split("|").filter { it.isNotEmpty() })
        // v0.1.455: the Password tile was kept under the name of its whole page and so never came up under Favorite or Pin
        listOf(favs, pins).forEach { l -> val i = l.indexOf("t:progtext"); if (i >= 0) l[i] = "t:progtext@9" }
    }

    /** v0.1.455: puts both lists in place at once (Reset, and bringing back what was there before it). */
    fun put(context: android.content.Context, favorites: List<String>, pinned: List<String>) {
        favs.clear(); favs.addAll(favorites)
        pins.clear(); pins.addAll(pinned)
        context.getSharedPreferences("ui_settings", android.content.Context.MODE_PRIVATE).edit().putString("modeFavs", favs.joinToString("|")).putString("modePins", pins.joinToString("|")).apply()
    }

    private fun flip(list: androidx.compose.runtime.snapshots.SnapshotStateList<String>, id: String) { if (!list.remove(id)) list.add(id) }

    fun toggleFav(context: android.content.Context, id: String) {
        flip(favs, id)
        context.getSharedPreferences("ui_settings", android.content.Context.MODE_PRIVATE).edit().putString("modeFavs", favs.joinToString("|")).apply()
    }

    fun togglePin(context: android.content.Context, id: String) {
        flip(pins, id)
        context.getSharedPreferences("ui_settings", android.content.Context.MODE_PRIVATE).edit().putString("modePins", pins.joinToString("|")).apply()
    }
}

/** How often each tile of the More sheet was used, kept on the phone only. */
internal object ModeUse {
    private fun prefs(context: android.content.Context) = context.getSharedPreferences("ui_settings", android.content.Context.MODE_PRIVATE)
    fun read(context: android.content.Context): List<Pair<String, Int>> = UsageRank.decode(prefs(context).getString("modeUse", ""))
    fun note(context: android.content.Context, id: String) {
        prefs(context).edit().putString("modeUse", UsageRank.encode(UsageRank.used(read(context), id))).apply()
    }
}

/** The pinned tiles stand first, the rest keep their order. */
private fun <T> List<T>.pinFirst(id: (T) -> String): List<T> = sortedBy { if (id(it) in ModeMarks.pins) 0 else 1 }

/** What the long-press menu is about: the tile id, its name and, for a tile with tools inside, how to show or hide them. */
internal class MarkTarget(val id: String, val title: String, val canOpen: Boolean, val isOpen: Boolean, val onToggleOpen: () -> Unit)

/** The tile whose long-press menu is open (null = none). */
internal object MarkMenu {
    var target by androidx.compose.runtime.mutableStateOf<MarkTarget?>(null)
}

/**
 * A touch and hold on the tile opens the Favorite / Pin menu. The hold is watched before the children see the touch, so a
 * normal tap still reaches the tile; when the hold fires the rest of the touch is eaten so the tile does not open.
 */
@Composable
internal fun Modifier.markHold(id: String, title: String, canOpen: Boolean = false, isOpen: Boolean = false, onToggleOpen: () -> Unit = {}): Modifier {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val toggle = androidx.compose.runtime.rememberUpdatedState(onToggleOpen)
    val titleNow = androidx.compose.runtime.rememberUpdatedState(title)
    return this.pointerInput(id, canOpen, isOpen) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val released = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!c.pressed) break
                    if ((c.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                }
                true
            }
            if (released == null) {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                MarkMenu.target = MarkTarget(id, titleNow.value, canOpen, isOpen) { toggle.value() }
                // Eat the rest of this touch so the tile under the finger does not open
                do {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    ev.changes.forEach { it.consume() }
                } while (ev.changes.any { it.pressed })
            }
        }
    }
}

/** One row of the long-press menu. */
@Composable
private fun MarkMenuRow(icon: List<String>, label: String, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SvgIcon(icon, 22.dp, if (on) (if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber) else GColors.TextPrimary, 1.9f, fill = on && icon === STAR_ICON)
        BasicText(label, style = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
    }
}

/** The long-press menu of a tile: Favorite, Pin and, for a tile with tools inside, show or hide them. */
@Composable
private fun MarkMenuHost() {
    val t = MarkMenu.target ?: return
    val context = LocalContext.current
    val fav = t.id in ModeMarks.favs
    val pin = t.id in ModeMarks.pins
    val shape = RoundedCornerShape(22.dp)
    AppDialog(onDismissRequest = { MarkMenu.target = null }) {
        Column(Modifier.fillMaxWidth().clip(shape).background(SheetBg).padding(vertical = 8.dp)) {
            BasicText(
                t.title, maxLines = 1,
                style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
            )
            MarkMenuRow(STAR_ICON, if (fav) tApp("Remove from Favorite", "ফেভারিট থেকে সরান") else tApp("Add to Favorite", "ফেভারিটে যোগ করুন"), fav) {
                ModeMarks.toggleFav(context, t.id); MarkMenu.target = null
            }
            MarkMenuRow(PIN_ICON, if (pin) tApp("Unpin", "পিন খুলুন") else tApp("Pin to the top", "উপরে পিন করুন"), pin) {
                ModeMarks.togglePin(context, t.id); MarkMenu.target = null
            }
            // v0.1.455: the same three choices as in the three-dot menu of a page
            shortcutPlace(context, t.id)?.let { place ->
                val on = Shortcuts.has(place.id) && place.id !in com.lantechbd.onemate.engine.ShortcutList.PAGES
                MarkMenuRow(SHORTCUT_ICON, if (on) tApp("Take the shortcut away", "শর্টকাট সরান") else tApp("Add a shortcut", "শর্টকাট যোগ করুন"), false) {
                    MarkMenu.target = null
                    if (on) dropShortcut(context, place) else openShortcutSheet(place)
                }
            }
            if (t.canOpen) MarkMenuRow(
                if (t.isOpen) DOUBLE_UP else DOUBLE_DOWN,
                if (t.isOpen) tApp("Hide what is inside", "ভেতরের টুল লুকান") else tApp("Show what is inside", "ভেতরের টুল দেখান"), false,
            ) { t.onToggleOpen(); MarkMenu.target = null }
        }
    }
}

/**
 * The small icons in the top right corner of a More sheet tile: Favorite star and Pin, all white (filled when on), and, on a
 * collapsed tile, the double arrow that opens what is inside (no circle around it).
 */
@Composable
private fun MarkRow(id: String, modifier: Modifier, arrow: Boolean = false, isOpen: Boolean = false, arrowOn: Boolean = true, onArrow: () -> Unit = {}) {
    val context = LocalContext.current
    val fav = id in ModeMarks.favs
    val pin = id in ModeMarks.pins
    if (!HomeStyles.current.classic) {
        // Hidden unless Settings > Home style > Tile marks is on (a long press on the tile gives the same choices)
        if (!UiSettings.markIcons) return
        // The new looks: Pin above Favorite at the right edge of the tile, always shown; grey when off, filled amber when on
        Column(modifier.padding(top = 18.dp, end = 3.dp), verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(24.dp).clip(CircleShape).clickable { ModeMarks.togglePin(context, id) }, contentAlignment = Alignment.Center) {
                SvgIcon(PIN_ICON, 17.dp, if (pin) GColors.Amber else GColors.TextSecondary, 2f, fill = pin)
            }
            Box(Modifier.size(24.dp).clip(CircleShape).clickable { ModeMarks.toggleFav(context, id) }, contentAlignment = Alignment.Center) {
                SvgIcon(STAR_ICON, 17.dp, if (fav) GColors.Amber else GColors.TextSecondary, 2f, fill = fav)
            }
        }
        return
    }
    Row(modifier.padding(top = 4.dp, end = 3.dp), horizontalArrangement = Arrangement.spacedBy(0.dp), verticalAlignment = Alignment.CenterVertically) {
        if (UiSettings.markIcons) {
            Box(Modifier.size(22.dp).clip(CircleShape).clickable { ModeMarks.toggleFav(context, id) }, contentAlignment = Alignment.Center) {
                SvgIcon(STAR_ICON, 15.dp, if (fav) GColors.Amber else Color(0xFFB4B4B0).copy(alpha = 0.75f), 1.6f, fill = fav)
            }
            Box(Modifier.size(22.dp).clip(CircleShape).clickable { ModeMarks.togglePin(context, id) }, contentAlignment = Alignment.Center) {
                SvgIcon(PIN_ICON, 15.dp, if (pin) GColors.Amber else Color(0xFFB4B4B0).copy(alpha = 0.75f), 1.6f, fill = pin)
            }
        }
        if (arrow) Box(Modifier.size(22.dp).clip(CircleShape).clickable(onClick = onArrow), contentAlignment = Alignment.Center) {
            SvgIcon(if (isOpen) DOUBLE_UP else DOUBLE_DOWN, 15.dp, if (isOpen) GColors.Amber else Color(0xFFB4B4B0).copy(alpha = if (arrowOn) 0.75f else 0.35f), 2f)
        }
    }
}

/** "More" sheet: drops down from the top over the whole screen. A tile with tools inside has a double arrow that opens a panel under its row. */
@Composable
internal fun ModeSheet(
    onDismiss: () -> Unit, onUnavailable: () -> Unit, onSelect: (String) -> Unit, initialState: String = "",
    // The menu row shown above the title
    topBar: @Composable (Int) -> Unit = { _ -> },
    onState: (String) -> Unit = {},
) {
    // Same tile size as the upright screen: a sideways screen simply holds more tiles in a row (six instead of three)
    val homeStyle = HomeStyles.current
    val cols = if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp > androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp) 6 else homeStyle.cols
    // The new looks draw the top of the page like the samples: name and Account, the search, then the tools; the sideways screen keeps the old rows
    val sampleTop = !homeStyle.classic && cols != 6
    val noRipple = remember { MutableInteractionSource() }
    val markContext = LocalContext.current
    remember { ModeMarks.ensure(markContext); true }
    // Read once when the sheet opens, so the row does not move while it is on the screen
    val useCounts = remember { ModeUse.read(markContext) }
    // The Favorite and Pin filters at the top: with one or both on, only the marked tiles are listed
    var favOnly by remember { mutableStateOf(false) }
    var pinOnly by remember { mutableStateOf(false) }
    val filtering = favOnly || pinOnly
    fun marked(id: String) = (favOnly && id in ModeMarks.favs) || (pinOnly && id in ModeMarks.pins)
    // Names of the tiles that are open
    // v0.1.432.3: only the last one of a saved state comes back open
    // v0.1.439: pinned open tiles come back too
    val open = remember { androidx.compose.runtime.mutableStateListOf<String>().apply {
        if (initialState.startsWith("c")) {
            val saved = initialState.drop(1).split("|").filter { it.isNotEmpty() }
            addAll(saved.filter { ("m:" + it) in ModeMarks.pins })
            saved.lastOrNull()?.let { if (it !in this) add(it) }
        }
    } }
    // True when everything is open: the category tiles go away and every tool is listed under its category name.
    // A sheet opened afresh follows the setting (closed unless the user chose to keep everything open)
    var flat by remember { mutableStateOf(if (initialState.isEmpty()) UiSettings.moreOpenAll else initialState == "f") }
    // The words in the search box; while there are some, only what fits them is listed
    var query by remember { mutableStateOf("") }
    // The Most used chip shows or hides the small buttons of the most used tools
    var mostOn by remember { mutableStateOf(false) }
    // The tab chosen in the looks that have tabs over the tiles
    var homeTab by remember { mutableStateOf(0) }
    // Back first clears the search words
    BackHandler(enabled = query.isNotEmpty()) { query = "" }
    // The state of the sheet goes to the navigation, so Back brings the sheet back exactly as it was left
    val stateCode = if (flat) "f" else "c" + open.joinToString("|")
    LaunchedEffect(stateCode) { onState(stateCode) }
    val appear = remember { androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true } }
    val small = TextStyle(color = GColors.TabText, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily, letterSpacing = 1.sp)
    // One tap on a tile: a mode with tools opens them under its row, a ready one opens its page, the others show the notice
    // v0.1.432.3: one open tile at a time; opening a tile closes the one opened before (Finance shows only Finance)
    // v0.1.439: a pinned tile (long press, Pin) stays open when another tile opens, so the user can keep two open on purpose
    // v0.1.441: a tile with only one tool (Finance) goes straight to that tool's page instead of opening a list of one
    val entryToggle: (ModeEntry) -> Unit = { e ->
        if (e.subs.size == 1) { onSelect("tool:" + e.subs[0].key); onDismiss() }
        else if (e.item.name in open) open.remove(e.item.name)
        else { open.removeAll { ("m:" + it) !in ModeMarks.pins }; open.add(e.item.name) }
    }
    val entryClick: (ModeEntry) -> Unit = { e ->
        when {
            // A mode with a catalog opens its page; its double arrow still opens the tools under the row
            e.subs.isNotEmpty() && CATALOG_MODES.none { it.en == e.item.name } -> entryToggle(e)
            e.item.available -> { onSelect(e.item.name); onDismiss() }
            else -> onUnavailable()
        }
    }
    // One tile with its Favorite, Pin and arrow icons; [st] is the look it is drawn in
    val entryCell: @Composable (ModeEntry, Modifier, HomeStyle) -> Unit = { e, cellMod, st ->
        val isOpen = e.item.name in open
        Box(if (e.item.available) cellMod.markHold("m:" + e.item.name, tApp(e.item.name, e.item.bn), e.subs.isNotEmpty(), isOpen) { entryToggle(e) } else cellMod) {
            ModeTile(
                e.item, if (e.subs.isEmpty()) e.item.name == (if (UiSettings.sci) "Scientific" else "Basic") else isOpen, Modifier.fillMaxWidth(),
                onArrow = if (e.subs.isNotEmpty()) { { entryToggle(e) } } else null, isOpen = isOpen, style = st,
            ) { entryClick(e) }
            if (e.item.available) MarkRow(
                "m:" + e.item.name, Modifier.align(Alignment.TopEnd), arrow = true, isOpen = isOpen, arrowOn = e.subs.isNotEmpty(),
                onArrow = { if (e.subs.isNotEmpty()) entryToggle(e) },
            )
        }
    }
    // What is inside an open tile, over the full width; [column] is the place of the tile in its row (-1 draws no pointer)
    val openPanel: @Composable (ModeEntry, Int) -> Unit = { e, column ->
                    // v0.1.440 (samples FX-PANEL / ALL-PANELS, FX-1): in the light look the open part is a soft panel with a
                    // blue heading and the tool count, and the tools sit two to a row as white cards with a blue icon on the left
                    if (WhiteLook.on) Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFF6F8FB)).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            e.item.icon?.let { SvgIcon(it, 18.dp, WhiteLook.BlueDeep, 1.5f) }
                            Spacer(Modifier.width(8.dp))
                            BasicText(tApp(e.item.name, e.item.bn), modifier = Modifier.weight(1f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = TextStyle(color = WhiteLook.BlueDeep, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                            val count = e.subs.size
                            BasicText(if (count == 1) t("1 tool", "১টি টুল") else t("$count tools", "${count}টি টুল"), style = TextStyle(color = Color(0xFF8A9099), fontSize = 12.sp, fontFamily = InterFamily))
                        }
                        e.subs.pinFirst { "t:" + it.key }.chunked(2).forEach { rowTools ->
                            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowTools.forEach { tool ->
                                    val card = RoundedCornerShape(14.dp)
                                    Box(Modifier.weight(1f).fillMaxHeight().markHold("t:" + tool.key, tApp(tool.name, tool.bn))) {
                                        Row(
                                            Modifier.fillMaxWidth().fillMaxHeight().heightIn(min = 56.dp).whiteSoft(card).clip(card).background(Color.White)
                                                .clickable { onSelect("tool:" + tool.key); onDismiss() }.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(WhiteLook.EqSoft), contentAlignment = Alignment.Center) {
                                                SvgIcon(catToolIcon(tool), 18.dp, WhiteLook.BlueDeep, 1.5f)
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            // The name wraps (never smaller): up to three lines
                                            BasicText(tApp(tool.name, tool.bn), maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = TextStyle(color = Color(0xFF22252B), fontSize = 13.sp, lineHeight = 16.sp, fontFamily = InterFamily))
                                        }
                                        MarkRow("t:" + tool.key, Modifier.align(Alignment.TopEnd))
                                    }
                                }
                                if (rowTools.size < 2) Spacer(Modifier.weight(1f))
                            }
                        }
                    } else Column {
                        if (column >= 0) Row(Modifier.fillMaxWidth().height(9.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            repeat(cols) { c ->
                                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                                    if (c == column) {
                                        val gold = SoftGold
                                        androidx.compose.foundation.Canvas(Modifier.size(width = 16.dp, height = 9.dp)) {
                                            val tip = androidx.compose.ui.graphics.Path().apply {
                                                moveTo(0f, size.height); lineTo(size.width / 2f, 0f); lineTo(size.width, size.height); close()
                                            }
                                            drawPath(tip, gold)
                                        }
                                    }
                                }
                            }
                        }
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(SheetBg)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(Modifier.padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                e.item.icon?.let { SvgIcon(it, 18.dp, OpenGold, 1.8f) }
                                BasicText(tApp(e.item.name, e.item.bn), style = TextStyle(color = OpenGold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                            }
                            e.subs.pinFirst { "t:" + it.key }.chunked(cols).forEach { rowTools ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowTools.forEach { tool ->
                                        Box(Modifier.weight(1f).markHold("t:" + tool.key, tApp(tool.name, tool.bn))) {
                                            CatToolTile(tool, Modifier.fillMaxWidth()) { onSelect("tool:" + tool.key); onDismiss() }
                                            MarkRow("t:" + tool.key, Modifier.align(Alignment.TopEnd))
                                        }
                                    }
                                    repeat(cols - rowTools.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
    }
    // The tiles (with what is inside the open ones under their row) of a list of entries
    val entryGrid: @Composable (List<ModeEntry>) -> Unit = { entries ->
        entries.chunked(cols).forEach { rowEntries ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowEntries.forEach { e ->
                        entryCell(e, Modifier.weight(1f), homeStyle)
                    }
                    // Keep the tiles of a short last row the same width as the others
                    repeat(cols - rowEntries.size) { Spacer(Modifier.weight(1f)) }
                }
                // What is inside the open tiles of this row, over the full width under the row; a small pointer shows which tile it belongs to
                rowEntries.filter { it.item.name in open }.forEach { e ->
                    openPanel(e, rowEntries.indexOf(e))
                }
        }
    }
    Column(Modifier.fillMaxSize()) {
    MarkMenuHost()
    // The menu row stays where it is on every page; the sheet drops down under it
    Box(Modifier.fillMaxWidth().background(SheetBg).clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(start = 16.dp, end = 16.dp, top = if (sampleTop) 4.dp else 0.dp).zIndex(1f)) { topBar(if (sampleTop) 1 else 0) }
    Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
    androidx.compose.animation.AnimatedVisibility(
        visibleState = appear,
        modifier = Modifier.fillMaxSize(),
        enter = androidx.compose.animation.slideInVertically(initialOffsetY = { -it }) + androidx.compose.animation.fadeIn(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(SheetBg)
                .then(HomeStyles.glow(homeStyle))
                .clickable(interactionSource = noRipple, indication = null, onClick = {}),
        ) {
            // The search box, the button that opens or closes everything at once, and Close; this row stays in place while the tiles scroll
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CatalogSearch(query, { query = it }, Modifier.weight(1f), hint = tApp("Search modes and tools", "মোড ও টুল খুঁজুন"), height = if (WhiteLook.on) 44.dp else if (homeStyle.classic) 38.dp else if (sampleTop) 52.dp else 48.dp, homeLook = if (homeStyle.classic) null else homeStyle, lightPill = WhiteLook.on)
                if (!sampleTop) {
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(if (homeStyle.classic) 32.dp else 40.dp).clip(CircleShape).background(if (homeStyle.classic) SheetBg else TileBg).clickable {
                        open.clear()
                        flat = !flat
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    SvgIcon(if (flat) DOUBLE_UP else DOUBLE_DOWN, 18.dp, GColors.TextPrimary, 2f)
                }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.size(if (homeStyle.classic) 32.dp else 40.dp).clip(CircleShape).background(TileBg).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                    SvgIcon(Icons.Close, 16.dp, GColors.TextPrimary, 2.2f)
                }
                }
            }
            // v0.1.385 (sample E96-B): the light look has tabs like the Khata page: All, Favorite, Pin, Top with a small icon,
            // the one that is on in blue with a blue underline, the others grey, a thin line under the row, the open-all arrows at the end
            if (WhiteLook.on) Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val none = !favOnly && !pinOnly && !mostOn
                listOf(
                    Triple(tApp("All", "সব"), null, none), Triple(tApp("Favorite", "ফেভারিট"), STAR_ICON, favOnly),
                    Triple(tApp("Pin", "পিন"), PIN_ICON, pinOnly), Triple(tApp("Top", "টপ"), MOST_ICON, mostOn),
                ).forEachIndexed { i, (name, icon, on) ->
                    val ink = if (on) Color(0xFF2F6FDB) else Color(0xFF5F6368)
                    Box(
                        Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                            when (i) {
                                0 -> { favOnly = false; pinOnly = false; mostOn = false }
                                1 -> favOnly = !favOnly
                                2 -> pinOnly = !pinOnly
                                else -> mostOn = !mostOn
                            }
                            query = ""
                        },
                    ) {
                        Row(
                            Modifier.padding(start = 9.dp, end = 9.dp, top = 10.dp, bottom = 11.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (icon != null) SvgIcon(icon, 15.dp, ink, 1.8f, fill = on && i in 1..2)
                            BasicText(name, maxLines = 1, softWrap = false, style = TextStyle(color = ink, fontSize = 13.5.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, fontFamily = InterFamily))
                        }
                        // The underline keeps the width of the tab (see the Khata tabs)
                        if (on) Box(Modifier.matchParentSize().wrapContentHeight(Alignment.Bottom).padding(horizontal = 4.dp).height(2.5.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF4D8DF7)))
                    }
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.size(32.dp).clip(CircleShape).clickable { open.clear(); flat = !flat },
                    contentAlignment = Alignment.Center,
                ) { SvgIcon(if (flat) DOUBLE_UP else DOUBLE_DOWN, 16.dp, Color(0xFF5F6368), 2f) }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE3E5E9)))
            } else
            // Filters: Favorite and Pin; the third chip shows the most used tools
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(if (homeStyle.classic) 8.dp else 10.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(
                    Triple(tApp("Favorite", "ফেভারিট"), STAR_ICON, favOnly), Triple(tApp("Pin", "পিন"), PIN_ICON, pinOnly),
                    Triple(tApp("Top", "টপ"), MOST_ICON, mostOn),
                ).forEachIndexed { i, (name, icon, on) ->
                    // The new looks fill the chosen chip with the accent colour (dark text) and keep the others quiet, so the chips read well in the light theme too
                    val chipInk = if (homeStyle.classic) Color.White else if (on) GColors.Ink else GColors.TextPrimary
                    // New looks (with the arrow button): Pin and Top share the rest of the width 1:1, so the arrow button ends at
                    // the right edge of the tiles; Favorite keeps its own width
                    val wide = sampleTop && i > 0
                    Row(
                        Modifier.then(if (wide) Modifier.weight(1f) else Modifier).clip(RoundedCornerShape(if (homeStyle.classic) 16.dp else 19.dp))
                            .background(if (homeStyle.classic) (if (on) OpenGold.copy(alpha = 0.22f) else TileBg) else if (on) GColors.Amber else TileBg)
                            .clickable {
                                when (i) {
                                    0 -> favOnly = !favOnly
                                    1 -> pinOnly = !pinOnly
                                    else -> mostOn = !mostOn
                                }
                                // A chip shows its own list, so the search words give way
                                query = ""
                            }
                            .then(if (homeStyle.classic) Modifier.padding(horizontal = 12.dp, vertical = 6.dp) else Modifier.height(38.dp).padding(horizontal = 14.dp)),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (homeStyle.classic) 6.dp else 8.dp, if (wide) Alignment.CenterHorizontally else Alignment.Start),
                    ) {
                        SvgIcon(icon, if (homeStyle.classic) 16.dp else 18.dp, chipInk, if (homeStyle.classic) 1.6f else 2f, fill = on && i < 2)
                        BasicText(name, maxLines = 1, softWrap = false, style = TextStyle(color = chipInk, fontSize = if (homeStyle.classic) 13.sp else 15.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                    }
                }
                // The new looks keep the button that opens or closes everything at once here, beside Most used
                if (sampleTop) Box(
                    Modifier.width(28.dp).height(38.dp).clip(RoundedCornerShape(19.dp)).background(TileBg).clickable {
                        open.clear()
                        flat = !flat
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    SvgIcon(if (flat) DOUBLE_UP else DOUBLE_DOWN, 18.dp, GColors.TextPrimary, 2f)
                }
            }
            if (query.isNotBlank()) {
                MoreResults(
                    query, cols, Modifier.weight(1f), onUnavailable = onUnavailable,
                    onPick = { name -> onSelect(name); onDismiss() },
                )
            } else Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
            // The tools opened most often, shown only while the Most used chip is on
            if (mostOn) {
                MostUsedPanel(useCounts, cols) { name -> onSelect(name); onDismiss() }
                if (!WhiteLook.on) Box(Modifier.fillMaxWidth().height(1.dp).background(GColors.TextSecondary.copy(alpha = 0.25f)))
            }
            if (filtering) {
                // Marked tiles only: marked modes and categories first (they open like on the collapsed sheet), then marked tools
                val shownEntries = modeEntries.filter { it.item.available && marked("m:" + it.item.name) }.pinFirst { "m:" + it.item.name }
                val allTools = toolCategories.flatMap { it.tools } + listOf("Engineering", "Math formulas", "Physics formulas").flatMap { subToolsOf(it) } + everydayTools()
                val shownTools = allTools.filter { marked("t:" + it.key) }.pinFirst { "t:" + it.key }
                if (shownEntries.isEmpty() && shownTools.isEmpty()) {
                    BasicText(
                        tApp("Nothing here yet. Tap the star or the pin on a tile to add it.", "এখানে কিছু নেই। কোনো টাইলের স্টার বা পিন চাপুন।"),
                        style = TextStyle(color = GColors.TextSecondary, fontSize = 14.sp, fontFamily = InterFamily), modifier = Modifier.padding(top = 20.dp),
                    )
                }
                entryGrid(shownEntries)
                shownTools.chunked(cols).forEach { rowTools ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowTools.forEach { tool ->
                            Box(Modifier.weight(1f).markHold("t:" + tool.key, tApp(tool.name, tool.bn))) {
                                CatToolTile(tool, Modifier.fillMaxWidth()) { onSelect("tool:" + tool.key); onDismiss() }
                                MarkRow("t:" + tool.key, Modifier.align(Alignment.TopEnd))
                            }
                        }
                        repeat(cols - rowTools.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else if (flat && WhiteLook.on) {
                // v0.1.390 (sample E115): the open-all view in the light look: the same small tinted tiles, four in a row,
                // in light blocks with a heading over each group (the modes, each tool category, the three lists of tools)
                LightSectionHead(tApp("ALL MODES", "সব মোড"), GridIcon, Color(0xFF8A9099))
                LightTileBlock {
                    modeItems.filter { it.available }.chunked(4).forEach { rowItems ->
                        Row(Modifier.fillMaxWidth()) {
                            rowItems.forEach { item ->
                                LightToolTile(
                                    tApp(item.name, item.bn), item.icon, item.glyph, item.name,
                                    Modifier.weight(1f).markHold("m:" + item.name, tApp(item.name, item.bn)),
                                ) { onSelect(item.name); onDismiss() }
                            }
                            repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                val groups: List<Triple<String, List<String>?, List<CatTool>>> =
                    toolCategories.map { Triple(it.name, it.icon, it.tools) } +
                        listOf("Engineering", "Math formulas", "Physics formulas").map { m -> Triple(m, modeItems.first { it.name == m }.icon, subToolsOf(m)) }
                groups.forEach { (groupName, groupIcon, tools) ->
                    val words = toolCategories.firstOrNull { it.name == groupName }?.let { tApp(it.name.uppercase(), it.bn) }
                        ?: modeItems.first { it.name == groupName }.let { tApp(it.name.uppercase(), it.bn) }
                    LightSectionHead(words, groupIcon, lightTileColors(groupName).second)
                    LightTileBlock {
                        tools.pinFirst { "t:" + it.key }.chunked(4).forEach { rowTools ->
                            Row(Modifier.fillMaxWidth()) {
                                rowTools.forEach { tool ->
                                    LightToolTile(
                                        tApp(tool.name, tool.bn), catToolIcon(tool), null, groupName,
                                        Modifier.weight(1f).markHold("t:" + tool.key, tApp(tool.name, tool.bn)),
                                    ) { onSelect("tool:" + tool.key); onDismiss() }
                                }
                                repeat(4 - rowTools.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                // The modes that are not ready yet, faded
                val waiting = modeItems.filter { !it.available }
                if (waiting.isNotEmpty()) LightTileBlock {
                    waiting.chunked(4).forEach { rowItems ->
                        Row(Modifier.fillMaxWidth()) {
                            rowItems.forEach { item -> LightToolTile(tApp(item.name, item.bn), item.icon, item.glyph, item.name, Modifier.weight(1f), faded = true) { onUnavailable() } }
                            repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            } else if (flat) {
                // Working modes first, then each category with its name over its tools, and last the modes that are not ready yet
                modeItems.filter { it.available }.chunked(cols).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowItems.forEach { item ->
                            Box(Modifier.weight(1f).markHold("m:" + item.name, tApp(item.name, item.bn))) {
                                ModeTile(item, item.name == (if (UiSettings.sci) "Scientific" else "Basic"), Modifier.fillMaxWidth()) {
                                    if (item.available) { onSelect(item.name); onDismiss() } else onUnavailable()
                                }
                                if (item.available) MarkRow("m:" + item.name, Modifier.align(Alignment.TopEnd))
                            }
                        }
                        repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                toolCategories.forEach { c ->
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SvgIcon(c.icon, 16.dp, OpenGold, 1.8f)
                        BasicText(tApp(c.name.uppercase(), c.bn), style = TextStyle(color = OpenGold, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily, letterSpacing = 0.6.sp))
                        Box(Modifier.weight(1f).height(1.dp).background(GColors.TextSecondary.copy(alpha = 0.25f)))
                    }
                    c.tools.pinFirst { "t:" + it.key }.chunked(cols).forEach { rowTools ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowTools.forEach { tool ->
                                Box(Modifier.weight(1f).markHold("t:" + tool.key, tApp(tool.name, tool.bn))) {
                                    CatToolTile(tool, Modifier.fillMaxWidth()) { onSelect("tool:" + tool.key); onDismiss() }
                                    MarkRow("t:" + tool.key, Modifier.align(Alignment.TopEnd))
                                }
                            }
                            repeat(cols - rowTools.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                // The tools inside Engineering and the two formula lists, shown the same way as the categories above
                listOf("Engineering", "Math formulas", "Physics formulas").forEach { modeName ->
                    val mode = modeItems.first { it.name == modeName }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        mode.icon?.let { SvgIcon(it, 16.dp, OpenGold, 1.8f) }
                        BasicText(tApp(mode.name.uppercase(), mode.bn), style = TextStyle(color = OpenGold, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily, letterSpacing = 0.6.sp))
                        Box(Modifier.weight(1f).height(1.dp).background(GColors.TextSecondary.copy(alpha = 0.25f)))
                    }
                    subToolsOf(modeName).pinFirst { "t:" + it.key }.chunked(cols).forEach { rowTools ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowTools.forEach { tool ->
                                Box(Modifier.weight(1f).markHold("t:" + tool.key, tApp(tool.name, tool.bn))) {
                                    CatToolTile(tool, Modifier.fillMaxWidth()) { onSelect("tool:" + tool.key); onDismiss() }
                                    MarkRow("t:" + tool.key, Modifier.align(Alignment.TopEnd))
                                }
                            }
                            repeat(cols - rowTools.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                modeItems.filter { !it.available }.chunked(cols).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowItems.forEach { item -> ModeTile(item, false, Modifier.weight(1f)) {} }
                        repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else if (WhiteLook.on) {
                // v0.1.381 (sample E84): the modes in four named groups, each group one light block of small tinted tiles
                LightModeGroups(modeEntries.pinFirst { "m:" + it.item.name }, open, openPanel, entryClick, entryToggle) { pick ->
                    if (pick.isEmpty()) onUnavailable() else { onSelect(pick); onDismiss() }
                }
            } else {
                // v0.1.455: the EVERYDAY block in the dark looks too; until now its tools could only be found there with the search
                EverydayBlock { pick -> if (pick.isEmpty()) onUnavailable() else { onSelect(pick); onDismiss() } }
                val all = modeEntries.pinFirst { "m:" + it.item.name }
                if (!homeStyle.classic && homeStyle.layout != 0) HomeLayouts(
                    homeStyle, all, open, entryGrid, entryCell, openPanel, entryClick, entryToggle,
                    { onSelect("Basic"); onDismiss() },
                )
                else if (homeStyle.classic || (!homeStyle.grouped && homeStyle.tabs == TabsKind.NONE && homeStyle.hero == 0)) entryGrid(all)
                else {
                    // The looks with groups, tabs or a card for Basic: pinned tiles first, then the order of the designs
                    val sorted = all.sortedWith(compareBy<ModeEntry>({ if (("m:" + it.item.name) in ModeMarks.pins) 0 else 1 }, { homeOrderOf(it.item.name) }))
                    val rest = if (homeStyle.hero != 0) sorted.filter { it.item.name != "Basic" } else sorted
                    if (homeStyle.hero != 0) {
                        val basic = modeItems.first { it.name == "Basic" }
                        Box(Modifier.fillMaxWidth().markHold("m:Basic", tApp("Basic", "বেসিক"))) {
                            HomeHero(homeStyle, tApp(basic.name, basic.bn), tApp("Quick everyday math", "দৈনন্দিন হিসাব"), basic.icon.orEmpty(), !UiSettings.sci, Modifier.fillMaxWidth()) { onSelect("Basic"); onDismiss() }
                            MarkRow("m:Basic", Modifier.align(Alignment.TopEnd))
                        }
                    }
                    if (homeStyle.tabs != TabsKind.NONE) {
                        val labels = (if (homeStyle.tabsAll) listOf(tApp("All", "সব")) else emptyList()) + listOf(0, 1, 2).map { homeGroupName(it) }
                        val pick = homeTab.coerceIn(0, labels.size - 1)
                        HomeTabs(homeStyle, labels, pick) { homeTab = it }
                        if (homeStyle.tabsAll && pick == 0) entryGrid(rest)
                        else {
                            val g = if (homeStyle.tabsAll) pick - 1 else pick
                            entryGrid(rest.filter { homeGroupOf(it.item.name) == g })
                        }
                    } else listOf(0, 1, 2).forEach { g ->
                        val part = rest.filter { homeGroupOf(it.item.name) == g }
                        if (part.isNotEmpty()) {
                            if (homeStyle.grouped) HomeHeading(homeStyle, g)
                            entryGrid(part)
                        }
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
 * The three looks that arrange the page in their own way: 1 the Bento board (a tall Basic card beside two tiles), 2 rows that swipe sideways
 * (a Pinned row of big cards, then one row for each group), 3 the Hero board (the Basic card with the calculator picture, a row of round
 * Quick access buttons, then the grid of the rest).
 */
@Composable
private fun HomeLayouts(
    style: HomeStyle, all: List<ModeEntry>, open: List<String>,
    grid: @Composable (List<ModeEntry>) -> Unit,
    cell: @Composable (ModeEntry, Modifier, HomeStyle) -> Unit,
    panel: @Composable (ModeEntry, Int) -> Unit,
    click: (ModeEntry) -> Unit, toggle: (ModeEntry) -> Unit, openBasic: () -> Unit,
) {
    val sorted = all.sortedWith(compareBy<ModeEntry>({ if (("m:" + it.item.name) in ModeMarks.pins) 0 else 1 }, { homeOrderOf(it.item.name) }))
    val basicItem = modeItems.first { it.name == "Basic" }
    val gap = Arrangement.spacedBy(10.dp)
    when (style.layout) {
        1 -> {
            val sci = sorted.firstOrNull { it.item.name == "Scientific" }
            val khata = sorted.firstOrNull { it.item.name == "Khata" }
            val mini = style.sized(height = 93, tile = TileKind.H, radius = 24, box = 40)
            Row(Modifier.fillMaxWidth().height(196.dp), horizontalArrangement = gap) {
                Box(Modifier.weight(1f).fillMaxHeight().markHold("m:Basic", tApp("Basic", "বেসিক"))) {
                    HomeBentoBasic(tApp(basicItem.name, basicItem.bn), tApp("Quick everyday math", "দৈনন্দিন হিসাব"), basicItem.icon.orEmpty(), Modifier.fillMaxSize(), openBasic)
                    MarkRow("m:Basic", Modifier.align(Alignment.TopEnd))
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = gap) {
                    listOfNotNull(sci, khata).forEach { e -> cell(e, Modifier.fillMaxWidth(), mini) }
                }
            }
            listOfNotNull(sci, khata).filter { it.item.name in open }.forEach { panel(it, -1) }
            HomeSectionTitle(tApp("All modes", "সব মোড"), size = 15)
            grid(sorted.filter { it.item.name != "Basic" && it.item.name != "Scientific" && it.item.name != "Khata" })
        }
        2 -> {
            val pins = sorted.filter { ("m:" + it.item.name) in ModeMarks.pins }
            val top = (if (pins.isNotEmpty()) pins else sorted.filter { it.item.name == "Basic" || it.item.name == "Scientific" || it.item.name == "Khata" }).take(3)
            HomeCarouselRow(tApp("Pinned", "পিন করা"), tApp("Your top 3", "আপনার সেরা ৩"), top, style.sized(height = 116), 152, open, cell, panel)
            listOf(0, 1, 2).forEach { g ->
                val part = sorted.filter { homeGroupOf(it.item.name) == g && it !in top }
                if (part.isNotEmpty()) HomeCarouselRow(homeGroupName(g), tApp("Swipe", "সোয়াইপ"), part, style, 118, open, cell, panel)
            }
        }
        else -> {
            Box(Modifier.fillMaxWidth().markHold("m:Basic", tApp("Basic", "বেসিক"))) {
                HomeHero(style, tApp(basicItem.name, basicItem.bn), tApp("Tap to open the calculator", "ক্যালকুলেটর খুলতে চাপুন"), basicItem.icon.orEmpty(), !UiSettings.sci, Modifier.fillMaxWidth(), openBasic)
                MarkRow("m:Basic", Modifier.align(Alignment.TopEnd))
            }
            val quickNames = listOf("Scientific", "Khata", "Measure", "Finance", "Converters")
            val quick = quickNames.mapNotNull { n -> sorted.firstOrNull { it.item.name == n } }
            HomeSectionTitle(tApp("Quick access", "দ্রুত অ্যাক্সেস"))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                quick.forEach { e ->
                    HomeQuickItem(
                        tApp(e.item.name, e.item.bn), e.item.icon, e.item.glyph, homeColorOf(e.item.name),
                        if (e.item.available) Modifier.markHold("m:" + e.item.name, tApp(e.item.name, e.item.bn), e.subs.isNotEmpty(), e.item.name in open) { toggle(e) } else Modifier,
                    ) { click(e) }
                }
            }
            quick.filter { it.item.name in open }.forEach { panel(it, -1) }
            HomeSectionTitle(tApp("All modes", "সব মোড"))
            grid(sorted.filter { it.item.name != "Basic" && it.item.name !in quickNames })
        }
    }
}

/** One row of tiles that swipes sideways, with its name and a hint over it. */
@Composable
private fun HomeCarouselRow(
    title: String, hint: String, entries: List<ModeEntry>, st: HomeStyle, width: Int, open: List<String>,
    cell: @Composable (ModeEntry, Modifier, HomeStyle) -> Unit, panel: @Composable (ModeEntry, Int) -> Unit,
) {
    HomeSectionTitle(title, hint, 16)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        entries.forEach { e -> cell(e, Modifier.width(width.dp), st) }
    }
    entries.filter { it.item.name in open }.forEach { panel(it, -1) }
}

/** Common icon of the Engineering kinds in the More sheet (a gear). */
private val ENG_TILE_ICON = listOf("M12 9a3 3 0 1 0 0.01 0M12 3v3M12 18v3M3 12h3M18 12h3M5.6 5.6l2.1 2.1M16.3 16.3l2.1 2.1M18.4 5.6l-2.1 2.1M7.7 16.3l-2.1 2.1")

/** The icon of a tool of the More sheet. */
private fun catToolIcon(tool: CatTool): List<String> = EVERY_TILES.firstOrNull { "ev_" + it.id == tool.key || ('@' in tool.key && it.pick == "tool:" + tool.key) }?.let { it.icon.ifEmpty { CalIcons.calendar } }
    ?: TOOL_ICONS[tool.key]
    ?: if (tool.key.startsWith("eng@")) ENG_TILE_ICON else if (tool.key.contains('@')) formulaGroupIcon(tool.name) else listOf("M12 12h.01")

/** One small button of the Most used panel; [pick] is what the More sheet is told when it is pressed. */
private class MostEntry(val pick: String, val name: String, val bn: String, val icon: List<String>?, val glyph: String?)

/** Three tiles, each cut into four small buttons: the twelve tools opened most often, the most used one first. */
@Composable
private fun MostUsedPanel(useCounts: List<Pair<String, Int>>, cols: Int, onPick: (String) -> Unit) {
    val subTools = toolCategories.flatMap { it.tools } + listOf("Engineering", "Math formulas", "Physics formulas").flatMap { subToolsOf(it) } + everydayTools()
    // The two calculators are always at hand, so they take no place here
    val plainModes = modeItems.filter { it.available && it.name != "Basic" && it.name != "Scientific" }
    val valid = (subTools.map { "t:" + it.key } + plainModes.map { "m:" + it.name }).toSet()
    val entries = UsageRank.top(useCounts, valid, MOST_SLOTS, minUses = 1).mapNotNull { id ->
        subTools.firstOrNull { "t:" + it.key == id }?.let { MostEntry("tool:" + it.key, it.name, it.bn, catToolIcon(it), null) }
            ?: plainModes.firstOrNull { "m:" + it.name == id }?.let { MostEntry(it.name, it.name, it.bn, it.icon, it.glyph) }
    }
    // v0.1.390 (sample E114-A): the light look shows the tools as the small tinted tiles of the mode page, four in a row,
    // in one light block under a heading; the three used most carry a small blue number
    if (WhiteLook.on) {
        LightSectionHead(tApp("MOST USED", "সবচেয়ে বেশি ব্যবহৃত"), null, Color(0xFF8A9099))
        if (entries.isEmpty()) BasicText(
            tApp("The tools you open will gather here.", "আপনি যে টুল খুলবেন, সেগুলো এখানে জমা হবে।"),
            modifier = Modifier.padding(start = 4.dp),
            style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily),
        ) else LightTileBlock {
            entries.chunked(4).forEachIndexed { r, rowEntries ->
                Row(Modifier.fillMaxWidth()) {
                    rowEntries.forEachIndexed { c, entry ->
                        val owner = if (entry.pick.startsWith("tool:")) toolTintOwner(entry.pick.removePrefix("tool:")) else entry.name
                        LightToolTile(tApp(entry.name, entry.bn), entry.icon, entry.glyph, owner, Modifier.weight(1f), rank = r * 4 + c + 1) { onPick(entry.pick) }
                    }
                    repeat(4 - rowEntries.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        return
    }
    val line = if (GColors.Surface.luminance() < 0.5f) Color(0xFF2A3446) else GColors.TextSecondary.copy(alpha = 0.25f)
    val shape = RoundedCornerShape(14.dp)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(MOST_SLOTS / 4) { tile ->
            // The gaps between the four buttons show the line colour behind them
            Column(
                Modifier.weight(1f).height(92.dp).clip(shape).background(line).padding(1.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                repeat(2) { r ->
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        repeat(2) { c ->
                            val entry = entries.getOrNull(tile * 4 + r * 2 + c)
                            Column(
                                Modifier.weight(1f).fillMaxHeight().background(TileBg)
                                    .then(if (entry != null) Modifier.clickable { onPick(entry.pick) } else Modifier)
                                    .padding(horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                            ) {
                                if (entry != null) {
                                    Box(Modifier.size(19.dp), contentAlignment = Alignment.Center) {
                                        if (entry.icon != null) SvgIcon(entry.icon, 19.dp, SoftGold, 1.8f)
                                        else BasicText(entry.glyph.orEmpty(), style = TextStyle(color = SoftGold, fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    BasicText(
                                        tApp(entry.name, entry.bn), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        style = TextStyle(color = GColors.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        // A sideways screen has room for six in a row: the three tiles keep their upright width
        repeat((cols - MOST_SLOTS / 4).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
    }
    if (entries.isEmpty()) BasicText(
        tApp("The tools you open will gather here.", "আপনি যে টুল খুলবেন, সেগুলো এখানে জমা হবে।"),
        style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily),
    )
}

/** One line over a group of search results. */
@Composable
private fun ResultHeading(text: String) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(text, style = TextStyle(color = OpenGold, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily, letterSpacing = 0.6.sp))
        Box(Modifier.weight(1f).height(1.dp).background(GColors.TextSecondary.copy(alpha = 0.25f)))
    }
}

/** What fits the words of the search box, updated with every letter: modes and tools first, then the calculators of the lists. */
@Composable
private fun MoreResults(query: String, cols: Int, modifier: Modifier, onUnavailable: () -> Unit, onPick: (String) -> Unit) {
    val context = LocalContext.current
    val calculators = remember { com.lantechbd.onemate.engine.Catalog.shown(CatalogStore.get(context).items.values.toList()) }
    val modes = remember(query) { MoreSearch.filter(query, modeItems.filter { it.available }, { listOf(it.name, it.bn) }) }
    val tools = remember(query) {
        // A tool is also found by the name of its group
        val groups = toolCategories.flatMap { c -> c.tools.map { it to c.name + " " + c.bn } } +
            listOf("Engineering", "Math formulas", "Physics formulas").flatMap { m -> subToolsOf(m).map { it to m } } +
            // The full names of the Everyday tiles are searchable too
            everydayTools().map { tool -> tool to EVERY_TILES.first { it.pick == "tool:" + tool.key }.let { it.full + " " + it.fullBn } }
        MoreSearch.filter(query, groups, { listOf(it.first.name, it.first.bn) }, { it.second }).map { it.first }
    }
    val found = remember(query) { MoreSearch.filter(query, calculators, { listOf(it.code, it.en, it.bn) }) }
    val top: List<Any> = modes + tools
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    // A new letter shows the best matches again
    LaunchedEffect(query) { list.scrollToItem(0) }
    androidx.compose.foundation.lazy.LazyColumn(
        state = list,
        modifier = modifier.fillMaxWidth().imePadding().padding(start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (top.isEmpty() && found.isEmpty()) item(key = "none") { ResultHeading(tApp("Nothing found", "কিছু পাওয়া যায়নি")) }
        if (top.isNotEmpty()) {
            item(key = "th") { ResultHeading(tApp("MODES AND TOOLS", "মোড ও টুল")) }
            val rows = top.chunked(cols)
            items(rows.size, key = { "t$it" }) { r ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows[r].forEach { entry ->
                        val holdId = if (entry is ModeItem) "m:" + entry.name else "t:" + (entry as CatTool).key
                        val holdName = if (entry is ModeItem) tApp(entry.name, entry.bn) else tApp((entry as CatTool).name, (entry as CatTool).bn)
                        Box(Modifier.weight(1f).markHold(holdId, holdName)) {
                            if (entry is ModeItem) {
                                ModeTile(entry, false, Modifier.fillMaxWidth()) { onPick(entry.name) }
                                MarkRow("m:" + entry.name, Modifier.align(Alignment.TopEnd))
                            } else if (entry is CatTool) {
                                CatToolTile(entry, Modifier.fillMaxWidth()) { onPick("tool:" + entry.key) }
                                MarkRow("t:" + entry.key, Modifier.align(Alignment.TopEnd))
                            }
                        }
                    }
                    repeat(cols - rows[r].size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (found.isNotEmpty()) {
            item(key = "ch") { ResultHeading(tApp("CALCULATORS", "ক্যালকুলেটর") + " (" + found.size + ")") }
            val rows = found.chunked(cols)
            items(rows.size, key = { "c$it" }) { r ->
                Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows[r].forEach { item ->
                        ItemTile(item, Modifier.weight(1f).fillMaxHeight()) { if (item.target.isEmpty()) onUnavailable() else onPick("tool:" + item.target) }
                    }
                    repeat(cols - rows[r].size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        item(key = "end") { Spacer(Modifier.height(18.dp)) }
    }
}

/** The Everyday tiles that have their own page, as tools for search, Favorite, Pin and Most used. */
private fun everydayTools(): List<CatTool> =
    // v0.1.455: Age and Password too; they open a part of another page ("date@3", "progtext@9") and were not found here
    EVERY_TILES.filter { it.pick.startsWith("tool:ev_") || (it.pick.startsWith("tool:") && '@' in it.pick) }.map { CatTool(it.name, it.bn, it.pick.removePrefix("tool:")) }

/** v0.1.455: a mode or a tool of the home page, for the list of everything a shortcut can open (see [Places]). [owner] = its group. */
internal class HomeTool(val pick: String, val en: String, val bn: String, val icon: List<String>?, val glyph: String?, val owner: String, val ownerBn: String)

internal fun homeModes(): List<HomeTool> =
    modeItems.filter { it.available && it.name != "Basic" && it.name != "Scientific" && it.name != "Khata" }.map { HomeTool(it.name, it.name, it.bn, it.icon, it.glyph, it.name, it.bn) }

internal fun homeTools(): List<HomeTool> =
    toolCategories.flatMap { c -> c.tools.map { HomeTool("tool:" + it.key, it.name, it.bn, catToolIcon(it), null, c.name, c.bn) } } +
        listOf("Engineering", "Math formulas", "Physics formulas").flatMap { m ->
            val own = modeItems.first { it.name == m }
            subToolsOf(m).map { HomeTool("tool:" + it.key, it.name, it.bn, catToolIcon(it), null, own.name, own.bn) }
        }

/** The colour of a mode or a group of tools on the home page, as a number of [Places]. */
internal fun homeInk(owner: String): Int = when (if (owner == "Agriculture") 9 else homeColorOf(owner)) { 1 -> Places.BLUE; 2 -> Places.GREEN; 3 -> Places.RED; 4 -> Places.VIOLET; 9 -> Places.TEAL; else -> Places.AMBER }

/** One tool of a category: its icon above its name. */
@Composable
private fun CatToolTile(tool: CatTool, modifier: Modifier, bg: Color = TileBg, onClick: () -> Unit) {
    val homeStyle = HomeStyles.current
    if (!homeStyle.classic) {
        StyledTile(
            // Same size, icon box and name size as a mode tile, so every button of the page looks alike
            tApp(tool.name, tool.bn), catToolIcon(tool), null, 0, 0, false, true, modifier, false, homeStyle,
            onClick = onClick,
        )
        return
    }
    Column(
        modifier.height(84.dp).clip(RoundedCornerShape(14.dp)).background(bg).clickable(onClick = onClick).padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        SvgIcon(catToolIcon(tool), 24.dp, SoftGold, 1.8f)
        Spacer(Modifier.height(5.dp))
        BasicText(
            tApp(tool.name, tool.bn), maxLines = 2,
            style = TextStyle(color = GColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun ModeTile(item: ModeItem, selected: Boolean, modifier: Modifier, onArrow: (() -> Unit)? = null, isOpen: Boolean = false, style: HomeStyle = HomeStyles.current, onClick: () -> Unit) {
    val homeStyle = style
    if (!homeStyle.classic) {
        StyledTile(
            tApp(item.name, item.bn), item.icon, item.glyph, homeColorOf(item.name), homeNumberOf(item.name), selected, item.available, modifier, false, homeStyle,
            // A long press is taken by the Favorite / Pin menu (see markHold)
            onClick = onClick,
        )
        return
    }
    val shape = RoundedCornerShape(14.dp)
    // A tile that is not ready is faded and does nothing when pressed
    val live = item.available
    val fade = if (live) 1f else 0.38f
    Box(
        modifier = modifier
            .height(84.dp)
            .clip(shape)
            .background(TileBg)
            
            .then(if (live) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(
            Modifier.fillMaxSize().padding(top = 24.dp).graphicsLayer { alpha = fade },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // The icon and the glyph share one 24 dp slot so every name sits on the same line
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                if (item.icon != null) {
                    SvgIcon(item.icon, 24.dp, SoftGold, 1.8f)
                } else {
                    BasicText(
                        item.glyph.orEmpty(),
                        style = TextStyle(color = SoftGold, fontSize = 21.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            BasicText(
                tApp(item.name, item.bn),
                maxLines = 2,
                style = TextStyle(color = GColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        // The chosen or open tile has a short gold bar along its bottom edge
        if (selected) Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth(0.4f).height(3.dp)
                .background(SoftGold, RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)),
        )
        if (!live) {
            // Small label in the corner where the arrow would be
            BasicText(
                tApp("Soon", "শীঘ্রই"),
                style = TextStyle(color = GColors.TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 8.dp).graphicsLayer { alpha = 0.7f },
            )
        }
    }
}

/** The four groups of the light Home page (sample E84); a mode not named here goes by its design group. */
private val LIGHT_GROUPS: List<Pair<Words, List<String>>> = listOf(
    // v0.1.450: the first block is drawn by EverydayBlock; its three modes are listed here so they are not repeated below
    Words("EVERYDAY", "প্রতিদিনের") to listOf("Basic", "Scientific", "Khata"),
    Words("ENGINEERING", "ইঞ্জিনিয়ারিং") to listOf("Electrical", "Electronics", "Mechanical", "Civil", "Engineering", "CNC"),
    Words("SCIENCE & FORMULAS", "বিজ্ঞান ও সূত্র") to listOf("Math formulas", "Physics formulas", "Mathematics"),
    Words("LIFE & WORK", "জীবন ও কাজ") to listOf("Programmer", "Measure", "Finance", "Utilities", "Productivity", "Medical", "Agriculture", "Manual"),
)

/** Light tint and ink of a mode tile, by its colour group (amber, blue, green, red, violet). */
private fun lightTileColors(name: String): Pair<Color, Color> = when (if (name == "Agriculture") 9 else homeColorOf(name)) {
    1 -> Color(0xFFEAF1FE) to Color(0xFF2F6FDB)
    2 -> Color(0xFFE9F6EC) to Color(0xFF1E8E3E)
    3 -> Color(0xFFFDECEA) to Color(0xFFD93025)
    4 -> Color(0xFFF1EBFD) to Color(0xFF7C4DDB)
    9 -> Color(0xFFE4F6F3) to Color(0xFF0E9F8E)
    else -> Color(0xFFFFF3E0) to Color(0xFFE08600)
}

/** The group whose colour a tool takes: its tool category, or the mode whose list holds it (v0.1.390). */
private fun toolTintOwner(key: String): String =
    toolCategories.firstOrNull { c -> c.tools.any { it.key == key } }?.name
        ?: listOf("Engineering", "Math formulas", "Physics formulas").firstOrNull { m -> subToolsOf(m).any { it.key == key } }
        ?: "Basic"

/** A heading over one light block: an optional small icon, the words and a thin line to the right edge (v0.1.390). */
@Composable
private fun LightSectionHead(text: String, icon: List<String>?, ink: Color) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (icon != null) SvgIcon(icon, 14.dp, ink, 1.8f)
        BasicText(text, maxLines = 1, style = TextStyle(color = ink, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily, letterSpacing = 0.4.sp))
        Box(Modifier.weight(1f).height(1.dp).background(Color(0xFFE3E5E9)))
    }
}

/** One light block that holds rows of [LightToolTile] (v0.1.390). */
@Composable
private fun LightTileBlock(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().whiteSoft(RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Color(0xFFFFFFFE)) /* v0.1.429 (M2): white card with soft shadow */.padding(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

/**
 * One small tile of the light look (v0.1.390): a soft box in the colour of [tintOf] with the icon (or [glyph]) and the name
 * under it. [rank] 1 to 3 puts a small blue number in the top left corner; [faded] draws a mode that is not ready yet.
 */
@Composable
private fun LightToolTile(name: String, icon: List<String>?, glyph: String?, tintOf: String, modifier: Modifier, rank: Int = 0, faded: Boolean = false, onClick: () -> Unit) {
    val (tint, ink) = lightTileColors(tintOf)
    Box(modifier) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 2.dp)
                .graphicsLayer { alpha = if (faded) 0.5f else 1f },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // v0.1.429 (sample M2): white tile with a soft shadow, a bolder icon in the group colour
            Box(Modifier.size(46.dp).whiteSoft(RoundedCornerShape(15.dp)).clip(RoundedCornerShape(15.dp)).background(Color(0xFFFFFFFE)), contentAlignment = Alignment.Center) {
                if (icon != null) SvgIcon(icon, 24.dp, ink, 2.1f)
                else BasicText(glyph.orEmpty(), maxLines = 1, style = TextStyle(color = ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            }
            Spacer(Modifier.height(6.dp))
            BasicText(
                name, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                style = TextStyle(color = Color(0xFF22252B), fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            )
        }
        if (rank in 1..3) Box(
            Modifier.align(Alignment.TopStart).padding(start = 8.dp).size(16.dp).clip(CircleShape).background(Color(0xFF2F6FDB)),
            contentAlignment = Alignment.Center,
        ) { BasicText(rank.toString(), style = TextStyle(color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily)) }
    }
}

@Composable
private fun LightModeGroups(
    all: List<ModeEntry>, open: List<String>, panel: @Composable (ModeEntry, Int) -> Unit,
    click: (ModeEntry) -> Unit, toggle: (ModeEntry) -> Unit, onEveryday: (String) -> Unit,
) {
    val cols = 4
    // A mode in none of the four lists joins the group that fits its design group
    fun groupOf(name: String): Int {
        val i = LIGHT_GROUPS.indexOfFirst { name in it.second }
        if (i >= 0) return i
        return when (homeGroupOf(name)) { 0 -> 0; 1 -> 2; 2 -> 1; else -> 3 }
    }
    EverydayBlock(onEveryday)
    LIGHT_GROUPS.forEachIndexed { g, (head, _) ->
        if (g == 0) return@forEachIndexed
        // Unit Converter and Currency are direct tiles of Everyday, so their category tile is left out here
        val part = all.filter { groupOf(it.item.name) == g && it.item.name != "Converters" }
        if (part.isEmpty()) return@forEachIndexed
        BasicText(
            head.text, modifier = Modifier.padding(start = 4.dp, top = 8.dp),
            style = TextStyle(color = Color(0xFF8A9099), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily, letterSpacing = 0.4.sp),
        )
        Column(
            Modifier.fillMaxWidth().whiteSoft(RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Color(0xFFFFFFFE)) /* v0.1.429 (M2): white card with soft shadow */.padding(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            part.chunked(cols).forEach { rowEntries ->
                Row(Modifier.fillMaxWidth()) {
                    rowEntries.forEach { e ->
                        val isOpen = e.item.name in open
                        val (tint, ink) = lightTileColors(e.item.name)
                        Box(
                            Modifier.weight(1f).then(
                                if (e.item.available) Modifier.markHold("m:" + e.item.name, tApp(e.item.name, e.item.bn), e.subs.isNotEmpty(), isOpen) { toggle(e) } else Modifier,
                            ),
                        ) {
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { click(e) }.padding(vertical = 2.dp)
                                    .graphicsLayer { alpha = if (e.item.available) 1f else 0.5f },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    // v0.1.429 (sample M2): white tile with a soft shadow (soft group colour while open), a bolder icon
                                    Modifier.size(46.dp).whiteSoft(RoundedCornerShape(15.dp)).clip(RoundedCornerShape(15.dp)).background(if (isOpen) tint else Color(0xFFFFFFFE)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val icon = e.item.icon
                                    if (icon != null) SvgIcon(icon, 24.dp, ink, 2.1f)
                                    else BasicText(e.item.glyph.orEmpty(), maxLines = 1, style = TextStyle(color = ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                                }
                                Spacer(Modifier.height(6.dp))
                                BasicText(
                                    tApp(e.item.name, e.item.bn), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    style = TextStyle(color = Color(0xFF22252B), fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                                )
                            }
                            // The small star or pin of a marked tile
                            val fav = ("m:" + e.item.name) in ModeMarks.favs
                            val pin = ("m:" + e.item.name) in ModeMarks.pins
                            if (fav || pin) Box(
                                Modifier.align(Alignment.TopEnd).padding(end = 8.dp).size(16.dp).clip(CircleShape).background(Color.White),
                                contentAlignment = Alignment.Center,
                            ) { SvgIcon(if (fav) STAR_ICON else PIN_ICON, 10.dp, GColors.Amber, 2.2f, fill = true) }
                        }
                    }
                    repeat(cols - rowEntries.size) { Spacer(Modifier.weight(1f)) }
                }
                rowEntries.filter { it.item.name in open }.forEach { e -> panel(e, -1) }
            }
        }
    }
}
