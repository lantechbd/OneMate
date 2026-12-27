package com.lantechbd.onemate.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.UnitConvert

/** The groups the person starred, kept on the phone. */
private object ConvertFavorites {
    private const val FILE = "onemate_convert_fav"
    private const val KEY = "groups"

    fun read(context: android.content.Context): List<String> {
        val text = try { context.getSharedPreferences(FILE, android.content.Context.MODE_PRIVATE).getString(KEY, "") } catch (e: Exception) { "" } ?: ""
        return text.split("\u0001").filter { it.isNotEmpty() }
    }

    fun write(context: android.content.Context, groups: List<String>) {
        try {
            context.getSharedPreferences(FILE, android.content.Context.MODE_PRIVATE).edit().putString(KEY, groups.joinToString("\u0001")).apply()
        } catch (e: Exception) { /* storage problem: the list still works while the screen is open */ }
    }
}

/** A heading of the list and the titles of the unit groups under it. */
private class ConvertSection(val en: String, val bn: String, val groups: List<String>)

private val CONVERT_SECTIONS = listOf(
    ConvertSection("Dimension", "মাত্রা", listOf("Length", "Area", "Volume")),
    ConvertSection("Useful", "প্রয়োজনীয়", listOf("Time", "Fuel")),
    ConvertSection("Mechanics", "বলবিদ্যা", listOf("Pressure", "Mass", "Force", "Torque")),
    ConvertSection("Motion", "গতি", listOf("Speed", "Acceleration", "Angular speed", "Flow", "Frequency")),
    ConvertSection("Chemistry", "রসায়ন", listOf("Density", "Dynamic viscosity", "Kinematic viscosity", "Mineralization")),
    ConvertSection("Computing", "কম্পিউটিং", listOf("Data", "Data (1KB=1000B)", "Data transfer")),
    ConvertSection("Energy", "শক্তি", listOf("Energy", "Power", "Temperature")),
    ConvertSection("Electricity", "বিদ্যুৎ", listOf("Charge", "Current", "Resistance", "Voltage", "Capacitance")),
    ConvertSection("Photometry", "আলোকবিজ্ঞান", listOf("Luminance", "Illuminance")),
    ConvertSection("Radioactivity", "তেজস্ক্রিয়তা", listOf("Radiation", "Radioactivity")),
    ConvertSection("Magnetism", "চুম্বকত্ব", listOf("Magnetic flux density")),
    ConvertSection("Mathematics", "গণিত", listOf("Angle", "Units and fractions", "SI prefixes", "Astronomical distance")),
    ConvertSection("Other", "অন্যান্য", listOf("Typography")),
)

private val CONVERT_ICON_DEFAULT = listOf("M7 7h13M16 3l4 4-4 4M17 17H4M8 13l-4 4 4 4")
private val CONVERT_ICON_LIGHT = listOf("M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z", "M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M5 19l2-2M17 7l2-2")
private val CONVERT_ICON_BOLT = listOf("M13 2L4 14h7l-1 8 9-12h-7z")

/** A simple outline icon for each group, drawn on the 24 x 24 grid of SvgIcon. */
private val CONVERT_ICONS: Map<String, List<String>> = mapOf(
    "Length" to listOf("M3 12h18M3 8v8M21 8v8M8 12v-2M12 12v-3M16 12v-2"),
    "Area" to listOf("M4 4h16v16H4z", "M4 12h16M12 4v16"),
    "Volume" to listOf("M7 4h10l-1 16H8z", "M8 10h8"),
    "Mass" to listOf("M12 5v14M6 19h12M5 8h14", "M5 8l-2 6h4zM19 8l-2 6h4z"),
    "Time" to listOf("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", "M12 7v5l3 2"),
    "Fuel" to listOf("M12 3c3 4 6 7 6 11a6 6 0 0 1-12 0c0-4 3-7 6-11z"),
    "Pressure" to listOf("M12 3v6M9 6l3 3 3-3M12 21v-6M9 18l3-3 3 3M4 12h16"),
    "Force" to listOf("M3 12h14M13 7l5 5-5 5"),
    "Torque" to listOf("M20 12a8 8 0 1 1-2.4-5.7", "M20 4v5h-5"),
    "Speed" to listOf("M4 18a8 8 0 1 1 16 0", "M12 18l4-6"),
    "Acceleration" to listOf("M4 20L20 4", "M12 4h8v8"),
    "Angular speed" to listOf("M12 3a9 9 0 1 0 9 9", "M21 5v5h-5"),
    "Flow" to listOf("M3 9c3-3 6 3 9 0s6 3 9 0", "M3 15c3-3 6 3 9 0s6 3 9 0"),
    "Frequency" to listOf("M2 12c2-6 4-6 6 0s4 6 6 0 4-6 6 0"),
    "Density" to listOf("M4 4h7v7H4z", "M13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z"),
    "Dynamic viscosity" to listOf("M7 3h10l-2 8v4a3 3 0 0 1-6 0v-4z", "M12 18v3"),
    "Kinematic viscosity" to listOf("M4 4h16l-6 8v7l-4 2v-9z"),
    "Mineralization" to listOf("M12 3c3 4 6 7 6 11a6 6 0 0 1-12 0c0-4 3-7 6-11z", "M10 14h.01M13.5 16h.01M13 12h.01"),
    "Data" to listOf("M4 6h16v5H4zM4 13h16v5H4z", "M7 8.5h.01M7 15.5h.01"),
    "Data (1KB=1000B)" to listOf("M4 6h16v5H4zM4 13h16v5H4z", "M7 8.5h.01M7 15.5h.01"),
    "Data transfer" to listOf("M4 8h14M14 4l4 4-4 4M20 16H6M10 12l-4 4 4 4"),
    "Energy" to CONVERT_ICON_BOLT,
    "Power" to listOf("M12 3v8", "M7 6a8 8 0 1 0 10 0"),
    "Temperature" to listOf("M10 4a2 2 0 0 1 4 0v9a4 4 0 1 1-4 0z", "M12 9v7"),
    "Charge" to listOf("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", "M8 12h8M12 8v8"),
    "Current" to CONVERT_ICON_BOLT,
    "Resistance" to listOf("M2 12h4l2-5 4 10 4-10 2 5h4"),
    "Voltage" to listOf("M12 21V3M7 8l5-5 5 5"),
    "Capacitance" to listOf("M3 12h6M15 12h6M9 5v14M15 5v14"),
    "Luminance" to CONVERT_ICON_LIGHT,
    "Illuminance" to CONVERT_ICON_LIGHT,
    "Radiation" to listOf("M12 10a2 2 0 1 0 0 4 2 2 0 0 0 0-4z", "M7 7a7 7 0 0 0 0 10M17 7a7 7 0 0 1 0 10"),
    "Radioactivity" to listOf("M12 10a2 2 0 1 0 0 4 2 2 0 0 0 0-4z", "M7 7a7 7 0 0 0 0 10M17 7a7 7 0 0 1 0 10"),
    "Magnetic flux density" to listOf("M6 3v8a6 6 0 0 0 12 0V3", "M6 7h3M15 7h3"),
    "Angle" to listOf("M4 19h16M4 19L16 7", "M9 19a5 5 0 0 0-1.5-3.5"),
    "Units and fractions" to listOf("M12 3a9 9 0 1 0 9 9h-9z", "M15 3.5A9 9 0 0 1 20.5 9H15z"),
    "SI prefixes" to listOf("M4 20h3v-4H4zM9.5 20h3v-8h-3zM15 20h3V8h-3z"),
    "Astronomical distance" to listOf("M4 12h.01M20 12a2 2 0 1 0-4 0 2 2 0 0 0 4 0z", "M6 12h8"),
    "Typography" to listOf("M5 5h14M12 5v14M9 19h6"),
)

private const val STAR_PATH = "M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z"

/**
 * The Convert tool: a list of unit groups under headings, with a search box and a star to keep favourites on top.
 * Opening a group shows the usual number boxes; [onUse] sends an answer to the calculator, [onBack] closes the tool.
 */
@Composable
internal fun ConvertScreen(onBack: () -> Unit, onUse: (String) -> Unit) {
    val context = LocalContext.current
    val groupKinds = remember { convertKinds() }
    val extraKinds = remember { listOf(unitArithmeticKind(), unitProductKind()) }
    var open by remember { mutableStateOf<ToolKind?>(null) }
    var query by remember { mutableStateOf("") }
    val favorites = remember { mutableStateListOf<String>().apply { addAll(ConvertFavorites.read(context)) } }
    val groups = UnitConvert.GROUPS

    val opened = open
    if (opened != null) {
        BackHandler { open = null }
        GenericToolScreen(title = opened.title, kinds = listOf(opened), help = toolHelp("convert"), onBack = { open = null }, onUse = onUse)
        return
    }

    fun toggleFavorite(title: String) {
        if (title in favorites) favorites.remove(title) else favorites.add(title)
        ConvertFavorites.write(context, favorites.toList())
    }

    // A tile: an icon, a name, and (for a group) a star to keep it as a favourite
    @Composable
    fun Tile(modifier: Modifier, icon: List<String>, name: String, sub: String?, star: String?, onClick: () -> Unit) {
        // v0.1.434 (sample CONVERT-NEW): light look: a white card, a thin Mate blue icon on the left, the name and its small line beside it
        if (WhiteLook.on) {
            val shape = RoundedCornerShape(16.dp)
            Box(modifier.whiteSoft(shape).clip(shape).background(androidx.compose.ui.graphics.Color(0xFFFFFFFE)).clickable(onClick = onClick)) {
                Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = if (star != null) 30.dp else 12.dp, top = 11.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SvgIcon(icon, 22.dp, WhiteLook.BlueDeep, 1.3f)
                    Column(Modifier.weight(1f)) {
                        BasicText(name, maxLines = 3, style = label(13, GColors.TextPrimary, FontWeight.Medium))
                        if (sub != null) BasicText(sub, maxLines = 1, style = label(10, androidx.compose.ui.graphics.Color(0xFF9AA0A8)), modifier = Modifier.padding(top = 2.dp))
                    }
                }
                if (star != null) {
                    val fav = star in favorites
                    Box(Modifier.align(Alignment.TopEnd).size(30.dp).clip(RoundedCornerShape(10.dp)).clickable { toggleFavorite(star) }, contentAlignment = Alignment.Center) {
                        SvgIcon(listOf(STAR_PATH), 15.dp, if (fav) GColors.Amber else GColors.TextSecondary, if (fav) 2.6f else 1.4f)
                    }
                }
            }
            return
        }
        Box(modifier.height(108.dp).clip(RoundedCornerShape(16.dp)).background(GColors.Surface).clickable(onClick = onClick).padding(8.dp)) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                SvgIcon(icon, 30.dp, GColors.AmberText, 1.7f)
                BasicText(name, maxLines = 2, style = label(13, GColors.TextPrimary, FontWeight.SemiBold), modifier = Modifier.padding(top = 6.dp))
                if (sub != null) BasicText(sub, maxLines = 1, style = label(10, GColors.TextSecondary))
            }
            if (star != null) {
                val fav = star in favorites
                Box(Modifier.align(Alignment.TopEnd).size(32.dp).clip(RoundedCornerShape(10.dp)).clickable { toggleFavorite(star) }, contentAlignment = Alignment.Center) {
                    SvgIcon(listOf(STAR_PATH), 18.dp, if (fav) GColors.Amber else GColors.TextSecondary, if (fav) 2.6f else 1.5f)
                }
            }
        }
    }

    // Tiles in rows of exactly three (an empty cell keeps a short last row aligned)
    @Composable
    fun Grid(cells: List<@Composable (Modifier) -> Unit>) {
        // v0.1.434: two cards in a row in the light look (same height in a row), three tiles otherwise
        val n = if (WhiteLook.on) 2 else 3
        cells.chunked(n).forEach { row ->
            Row(Modifier.fillMaxWidth().then(if (WhiteLook.on) Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Max) else Modifier), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { cell -> cell(Modifier.weight(1f).then(if (WhiteLook.on) Modifier.fillMaxHeight() else Modifier)) }
                repeat(n - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

    val groupCell: (Int) -> (@Composable (Modifier) -> Unit) = { i ->
        { m -> Tile(m, CONVERT_ICONS[groups[i].title] ?: CONVERT_ICON_DEFAULT, groups[i].title, groups[i].units.take(3).joinToString(", ") { it.name }, groups[i].title) { open = groupKinds[i] } }
    }

    val search = query.trim().lowercase()
    val shown = if (search.isEmpty()) emptyList() else groups.indices.filter { i ->
        groups[i].title.lowercase().contains(search) || groups[i].units.any { it.name.lowercase().contains(search) }
    }
    // The categories: those of the sections that have groups, with the starred groups first
    val sectionGroups = CONVERT_SECTIONS.map { sec -> sec to groups.indices.filter { groups[it].title in sec.groups } }.filter { it.second.isNotEmpty() }
    val placed = sectionGroups.flatMap { it.second }.toSet()
    val restGroups = groups.indices.filter { it !in placed }
    val starred = groups.indices.filter { groups[it].title in favorites }
    // 0 = categories, 1 = a category, 2 = favourites
    var category by remember { mutableStateOf<Int?>(null) }
    BackHandler(enabled = category != null) { category = null }
    val searchFocus = remember { androidx.compose.ui.focus.FocusRequester() }

    Column(
        modifier = Modifier.fillMaxSize().background(GColors.Background)
            .pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolHeader(
            if (category == null) t("Convert", "একক রূপান্তর") else if (category == -1) t("Favourites", "প্রিয়") else if (category == -2) t("More", "আরও") else t(sectionGroups[category!!].first.en, sectionGroups[category!!].first.bn),
            { if (category != null) category = null else onBack() }, toolHelp("convert"),
            // v0.1.434: light look: search, language and the three-dot menu, as on the mode pages
            onSearch = if (WhiteLook.on) ({ try { searchFocus.requestFocus() } catch (ex: Exception) { } }) else null,
            onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, plainBack = WhiteLook.on, menu = WhiteLook.on,
        )
        BasicTextField(
            value = query, onValueChange = { query = it.take(40) }, singleLine = true,
            textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontFamily = InterFamily),
            cursorBrush = SolidColor(GColors.Amber),
            // v0.1.396: the side space is inside the field, so a tap there opens the keyboard too
            // v0.1.434: light look: a round white field with a soft shadow and a search sign
            modifier = Modifier.fillMaxWidth().height(46.dp).then(
                if (WhiteLook.on) Modifier.whiteSoft(RoundedCornerShape(23.dp)).clip(RoundedCornerShape(23.dp)).background(androidx.compose.ui.graphics.Color(0xFFFFFFFE))
                else Modifier.clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh),
            ).focusRequester(searchFocus),
            decorationBox = { inner ->
                Row(Modifier.fillMaxSize().padding(horizontal = if (WhiteLook.on) 16.dp else 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (WhiteLook.on) { SvgIcon(Icons.Search, 18.dp, GColors.TextSecondary, 1.8f); Spacer(Modifier.width(10.dp)) }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) BasicText(t("Search a group or a unit", "গ্রুপ বা একক খুঁজুন"), style = label(15, GColors.TextSecondary))
                        inner()
                    }
                }
            },
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (search.isNotEmpty()) {
                if (shown.isEmpty()) BasicText(t("Nothing found", "কিছু পাওয়া যায়নি"), modifier = Modifier.padding(8.dp), style = label(14, GColors.TextSecondary))
                Grid(shown.map { groupCell(it) })
            } else if (category == null) {
                // Level 1: the categories, three to a row, each with an icon
                val cells = ArrayList<@Composable (Modifier) -> Unit>()
                if (starred.isNotEmpty()) cells.add { m -> Tile(m, listOf(STAR_PATH), t("Favourites", "প্রিয়"), starred.size.toString(), null) { category = -1 } }
                sectionGroups.forEachIndexed { idx, (sec, list) ->
                    cells.add { m -> Tile(m, CONVERT_ICONS[groups[list[0]].title] ?: CONVERT_ICON_DEFAULT, t(sec.en, sec.bn), list.size.toString() + (if (list.size == 1) t(" group", "টি গ্রুপ") else t(" groups", "টি গ্রুপ")), null) { category = idx } }
                }
                if (restGroups.isNotEmpty()) cells.add { m -> Tile(m, CONVERT_ICON_DEFAULT, t("More", "আরও"), restGroups.size.toString(), null) { category = -2 } }
                cells.add { m -> Tile(m, CONVERT_ICON_DEFAULT, t("Add or subtract", "যোগ বা বিয়োগ"), t("5 km + 300 m", "৫ কিমি + ৩০০ মি"), null) { open = extraKinds[0] } }
                cells.add { m -> Tile(m, CONVERT_ICON_DEFAULT, t("Multiply or divide", "গুণ বা ভাগ"), t("km ÷ h = speed", "কিমি ÷ ঘণ্টা = গতি"), null) { open = extraKinds[1] } }
                Grid(cells)
            } else {
                // Level 2: the groups (sub-categories) of the chosen category, three to a row
                val list = when (category) { -1 -> starred; -2 -> restGroups; else -> sectionGroups[category!!].second }
                Grid(list.map { groupCell(it) })
            }
        }
    }
}
