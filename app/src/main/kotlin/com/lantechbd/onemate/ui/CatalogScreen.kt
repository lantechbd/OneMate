package com.lantechbd.onemate.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.Catalog
import com.lantechbd.onemate.engine.CatalogDept
import com.lantechbd.onemate.engine.CatalogDivision
import com.lantechbd.onemate.engine.CatalogItem
import com.lantechbd.onemate.engine.CatalogSection

/** The catalog of the modes, read from the app's own file once. */
internal object CatalogStore {
    private var cache: Catalog? = null

    fun get(context: android.content.Context): Catalog = cache ?: Catalog.parse(
        try { context.assets.open("catalog.tsv").bufferedReader(Charsets.UTF_8).use { it.readText() } } catch (e: java.io.IOException) { "" },
    ).also { if (it.items.isNotEmpty()) cache = it }
}

/** A mode that opens a catalog: the name used by the More sheet, its page key and its Bengali name. */
internal class CatalogMode(val key: String, val en: String, val bn: String)

internal val CATALOG_MODES = listOf(
    CatalogMode("prog", "Programmer", "প্রোগ্রামার"),
    CatalogMode("med", "Medical", "মেডিকেল"),
    CatalogMode("elec", "Electrical", "ইলেকট্রিক্যাল"),
    CatalogMode("elcn", "Electronics", "ইলেকট্রনিক্স"),
    CatalogMode("mech", "Mechanical", "মেকানিক্যাল"),
    CatalogMode("civil", "Civil", "সিভিল"),
    CatalogMode("agri", "Agriculture", "কৃষি"),
    CatalogMode("eng", "Engineering", "ইঞ্জিনিয়ারিং"),
)

/** The tool name under which the catalog pages are open, e.g. "cat:elec" or "cat:eng/A1". */
internal const val CATALOG_TOOL = "cat:"

/** What each catalog page showed last, kept while the app runs, so Back returns to the page as it was left. */
internal object CatalogMemory {
    val tab = HashMap<String, Int>()
    val together = HashMap<String, Boolean>()
    val query = HashMap<String, String>()
    val scroll = HashMap<String, Pair<Int, Int>>()

    /** A mode picked on the More sheet starts at the top with an empty search; the chosen tab stays. */
    fun fresh(path: String) {
        query.remove(path)
        scroll.remove(path)
    }
}

/** Icons of the 22 engineering calculators that already work, in the order of their kinds. */
private val ENGINEERING_TOOL_ICONS = listOf(
    "resistor", "wave", "resistor", "capacitor", "coil", "palette", "beam", "gear", "gears", "column", "concrete",
    "ruler", "mountain", "bolt", "circuit", "bulb", "transformer", "battery", "wind", "flame", "column", "drop",
)

/** Headings of the code families, used where one list mixes several of them. */
private fun familyName(family: String): String = when (family) {
    "E" -> t("Electrical", "ইলেকট্রিক্যাল")
    "EL" -> t("Electronics", "ইলেকট্রনিক্স")
    "EX" -> t("More electronics", "বাড়তি ইলেকট্রনিক্স")
    "P" -> t("Programming", "প্রোগ্রামিং")
    "O" -> t("Computer basics", "কম্পিউটারের মূল টুল")
    "AD" -> t("AI, data and computing", "এআই, ডেটা ও কম্পিউটিং")
    "MC" -> t("Mechanical", "মেকানিক্যাল")
    "IP" -> t("Industrial", "ইন্ডাস্ট্রিয়াল")
    "AS" -> t("Aerospace", "এরোস্পেস")
    "MR" -> t("Marine", "মেরিন")
    "CV" -> t("Civil", "সিভিল")
    "AR" -> t("Architecture and planning", "আর্কিটেকচার ও পরিকল্পনা")
    "CH" -> t("Chemical", "কেমিক্যাল")
    "MT" -> t("Materials", "ম্যাটেরিয়ালস")
    "TX" -> t("Textile", "টেক্সটাইল")
    "PG" -> t("Petroleum and mining", "পেট্রোলিয়াম ও খনি")
    "BM" -> t("Biomedical", "বায়োমেডিক্যাল")
    "AF" -> t("Agriculture and food", "কৃষি ও খাদ্য")
    "AG" -> t("Agriculture", "কৃষি")
    "AX" -> t("Our own features", "আমাদের নিজস্ব ফিচার")
    "M" -> t("Medical", "মেডিকেল")
    "NS" -> t("Nuclear", "নিউক্লিয়ার")
    "SF" -> t("Safety and fire", "সেফটি ও ফায়ার")
    "EM" -> t("Management", "ম্যানেজমেন্ট")
    else -> family
}

private val CatGold: Color get() = GColors.Amber.copy(alpha = 0.85f)
private val CatTileBg: Color get() = if (GColors.Surface.luminance() < 0.5f) Color(0xFF0F131B) else GColors.SurfaceHigh
private val CatTileEdge: Color get() = if (GColors.Surface.luminance() < 0.5f) Color(0xFF1D2533) else Color.Transparent

private fun catText(size: Int, color: Color, weight: FontWeight = FontWeight.Normal, align: TextAlign = TextAlign.Start) =
    TextStyle(color = color, fontSize = size.sp, fontWeight = weight, fontFamily = InterFamily, textAlign = align)

/**
 * A page of the calculator catalog. [path] is "mode", "mode/section", "eng/division" or "eng/department".
 * Basic and Advanced stand side by side as tabs; a calculator that is not built yet carries a "Soon" tag.
 * [onPage] opens another catalog page, [onTool] a working tool of the app, [onSoon] tells that it is not ready.
 */
@Composable
internal fun CatalogScreen(path: String, onBack: () -> Unit, onPage: (String) -> Unit, onTool: (String) -> Unit, onSoon: () -> Unit) {
    val context = LocalContext.current
    val catalog = remember { CatalogStore.get(context) }
    val parts = path.split('/')
    val modeKey = parts[0]
    val sub = parts.getOrNull(1)
    val mode = CATALOG_MODES.firstOrNull { it.key == modeKey } ?: CATALOG_MODES.last()
    val engineering = modeKey == "eng"
    val division = if (engineering && sub != null && sub.length == 1) catalog.divisions.firstOrNull { it.id == sub } else null
    val dept = if (engineering && sub != null && sub.length > 1) catalog.depts.firstOrNull { it.id == sub } else null
    // The list shown by this page: one department or one sub-category (null for a mode or a division)
    val section: CatalogSection? = when {
        dept != null -> catalog.section("eng", dept.page)
        !engineering && sub != null -> catalog.section(modeKey, sub)
        else -> null
    }
    val modeSections = remember(path) { catalog.sectionsOf(modeKey) }
    // Everything the search of this page looks through
    val pool = remember(path) {
        Catalog.shown(when {
            section != null -> catalog.allOf(listOf(section))
            division != null -> catalog.allOf(catalog.deptsOf(division.id).mapNotNull { catalog.section("eng", it.page) })
            else -> catalog.allOf(modeSections)
        })
    }
    var tab by remember { mutableStateOf(CatalogMemory.tab[path] ?: 0) }
    var together by remember { mutableStateOf(CatalogMemory.together[path] ?: false) }
    var query by remember { mutableStateOf(CatalogMemory.query[path] ?: "") }
    val saved = CatalogMemory.scroll[path]
    val list = rememberLazyListState(saved?.first ?: 0, saved?.second ?: 0)
    DisposableEffect(path) {
        onDispose { CatalogMemory.scroll[path] = list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset }
    }
    fun setQuery(q: String) {
        query = q
        CatalogMemory.query[path] = q
    }
    // Back first clears the search words, then leaves the page
    BackHandler(enabled = query.isNotEmpty()) { setQuery("") }

    val landscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    // v0.1.432 (sample MP-4, two columns): the light look shows two cards in a row upright, four sideways
    val cols = if (WhiteLook.on) (if (landscape) 4 else 2) else if (landscape) 6 else 3
    val title = when {
        dept != null -> t(dept.en, dept.bn)
        division != null -> t(division.en, division.bn)
        section != null -> t(section.en, section.bn)
        else -> t(mode.en, mode.bn)
    }
    val parent = when {
        dept != null -> t(mode.en, mode.bn) + "  ›  " + (catalog.divisions.firstOrNull { it.id == dept.division }?.let { t(it.en, it.bn) } ?: "")
        division != null || section != null -> t(mode.en, mode.bn)
        else -> null
    }
    // Tabs: on a mode page, and on a department that has more than its basic list
    val basicList: List<CatalogItem>? = when {
        dept != null && section != null && section.more.isNotEmpty() -> Catalog.shown(catalog.basicOf(listOf(section)))
        sub == null && !engineering -> Catalog.shown(catalog.basicOf(modeSections))
        else -> null
    }
    val help = if (Catalog.SHOW_UNBUILT) t(
        "A calculator marked Soon is not built yet; it is listed so you can see what is coming. Open means it works now, Partial means a tool already covers part of it. Basic holds the most used ones, Advanced holds everything. The small letters on a tile are its list number.",
        "যে ক্যালকুলেটরে \"শীঘ্রই\" লেখা, সেটা এখনো তৈরি হয়নি; কী আসছে তা দেখানোর জন্য নাম রাখা হয়েছে। \"চালু\" মানে এখনই কাজ করে, \"আংশিক\" মানে একটা টুল তার কিছু অংশ করে। বেসিকে বেশি ব্যবহৃতগুলো, অ্যাডভান্সে সবগুলো। টাইলের ছোট অক্ষর-নম্বরটা তালিকার নম্বর।",
    ) else t(
        "Every calculator listed here works. Partial means a tool covers part of the topic. Basic holds the most used ones, Advanced holds everything. The small letters on a tile are its list number.",
        "এখানে থাকা সব ক্যালকুলেটর কাজ করে। \"আংশিক\" মানে একটা টুল বিষয়টির কিছু অংশ করে। বেসিকে বেশি ব্যবহৃতগুলো, অ্যাডভান্সে সবগুলো। টাইলের ছোট অক্ষর-নম্বরটা তালিকার নম্বর।",
    )
    val open: (CatalogItem) -> Unit = { item -> if (item.target.isEmpty()) onSoon() else onTool(item.target) }

    // v0.1.381 (sample E85): the simple light look shows the tiles in one light block with tinted icon boxes in the colour of the mode
    val light = WhiteLook.on
    var showSearch by remember { mutableStateOf(false) }
    // v0.1.432: the light look's three-dot menu has Download (picture / PDF) and the page list, as on the Electrical page
    val exportPage = rememberChromePage()
    val lightTint: Pair<Color, Color>? = if (!light) null else when (modeKey) {
        "prog" -> Color(0xFFF1EBFD) to Color(0xFF7C4DDB)
        "med" -> Color(0xFFFDECEA) to Color(0xFFD93025)
        "agri" -> Color(0xFFE4F6F3) to Color(0xFF0E9F8E)
        else -> Color(0xFFE9F6EC) to Color(0xFF1E8E3E)
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalLightTile provides lightTint) {
    Column(
        modifier = Modifier.fillMaxSize().background(GColors.Background).then(if (light) Modifier.exportPageRect(exportPage) else Modifier)
            .pointerInput(Unit) { /* the page covers the calculator: touches stop here */ }
            .padding(start = if (light) 12.dp else 16.dp, end = if (light) 12.dp else 16.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(if (light) 4.dp else 8.dp),
    ) {
        // v0.1.432 (samples MENU-2COL): light look: the search icon and a three-dot menu, both without a box
        ToolHeader(
            title, onBack, help, onSearch = if (light) ({ showSearch = !showSearch }) else null, plainBack = light,
            onExport = if (light) ({ exportPage.exportOpen = true }) else null, onPages = if (light) ({ PageChooser.show() }) else null,
            menu = light,
        )
        if (parent != null) BasicText(parent, style = catText(12, GColors.TextSecondary))
        val searching = query.isNotBlank()
        val tabs: @Composable (Modifier) -> Unit = { m ->
            if (basicList != null) CatalogTabs(tab, basicList.size, pool.size, m) {
                tab = it
                CatalogMemory.tab[path] = it
                list.requestScrollToItem(0)
            }
        }
        // A sideways screen is low, so the search and the tabs share one row there
        if (landscape) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CatalogSearch(query, ::setQuery, Modifier.weight(1f))
                if (!searching) tabs(Modifier.width(320.dp))
            }
        } else {
            if (!light || showSearch || searching) CatalogSearch(query, ::setQuery, Modifier.fillMaxWidth(), lightPill = light)
            if (!searching) tabs(Modifier.fillMaxWidth())
        }
        LazyColumn(
            state = list,
            // v0.1.432: no big light block any more; each calculator is its own white card on the page
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = if (light) androidx.compose.foundation.layout.PaddingValues(start = 2.dp, end = 2.dp, top = 6.dp) else androidx.compose.foundation.layout.PaddingValues(0.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (modeKey == "med") item(key = "note") { CatalogNote() }
            if (searching) {
                val found = catalog.search(pool, query)
                val tools = if (engineering && sub == null) {
                    engineeringKinds().mapIndexed { i, k -> i to k.title }.filter { it.second.contains(query.trim(), ignoreCase = true) }
                } else emptyList()
                item(key = "found") { CatalogLine(if (found.isEmpty() && tools.isEmpty()) t("Nothing found", "কিছু পাওয়া যায়নি") else t("Found: ", "পাওয়া গেছে: ") + (found.size + tools.size)) }
                engineeringTools(tools, cols, onTool)
                calculators("s", found, cols, open)
            } else if (engineering && sub == null) {
                val tools = engineeringKinds().mapIndexed { i, k -> i to k.title }
                item(key = "toolsHead") { CatalogHeading(t("Calculators that work now", "এখনই চালু ক্যালকুলেটর"), tools.size) }
                engineeringTools(tools, cols, onTool)
                val divisions = liveDivisions(catalog)
                item(key = "divHead") { CatalogHeading(t("Divisions", "বিভাগ"), divisions.size) }
                groups("v", divisions, cols) { v, m ->
                    val under = liveDepts(catalog, v.id)
                    val all = Catalog.shown(catalog.allOf(under.mapNotNull { catalog.section("eng", it.page) }))
                    GroupTile(v.icon, t(v.en, v.bn), under.size.toString() + t(" departments", " ডিপার্টমেন্ট"), all.count { it.target.isNotEmpty() }, m) { onPage("eng/" + v.id) }
                }
            } else if (division != null) {
                groups("d", liveDepts(catalog, division.id), cols) { d, m ->
                    val all = Catalog.shown(catalog.section("eng", d.page)?.let { catalog.allOf(listOf(it)) } ?: emptyList())
                    GroupTile(catalog.section("eng", d.page)?.icon ?: division.icon, t(d.en, d.bn), countText(all.size), all.count { it.target.isNotEmpty() }, m) { onPage("eng/" + d.id) }
                }
            } else if (basicList != null && tab == 0) {
                item(key = "count") { CatalogLine(summary(basicList)) }
                // v0.1.233: the Basic tab is one plain list on every page: no sub-category headings, the tiles simply
                // follow each other (three in a row upright), in the order of the sub-categories
                calculators("b", basicList, cols, open)
            } else if (dept != null) {
                item(key = "count") { CatalogLine(summary(pool) + if (basicList == null) "  ·  " + t("one list", "একটাই তালিকা") else "") }
                // v0.1.234: Advanced is one plain list too, without headings between the calculators
                calculators("a", pool, cols, open)
            } else if (section != null) {
                item(key = "count") { CatalogLine(summary(pool)) }
                calculators("a", pool, cols, open)
            } else {
                // v0.1.234: no sub-categories on the Advanced tab. There are only two lists on a page: Basic holds the
                // basic calculators, Advanced holds every calculator of the page, all as plain tiles in rows
                item(key = "count") { CatalogLine(summary(pool)) }
                calculators("a", pool, cols, open)
            }
            item(key = "end") { Spacer(Modifier.height(24.dp)) }
        }
    }
    }
    if (light) PageExportLayer(exportPage, "OneMate " + title)
}

/** The departments of a division that may be shown: all of them, or (v0.1.284) only those with a working calculator. */
private fun liveDepts(catalog: Catalog, division: String): List<CatalogDept> =
    catalog.deptsOf(division).filter { d ->
        Catalog.SHOW_UNBUILT || Catalog.shown(catalog.section("eng", d.page)?.let { catalog.allOf(listOf(it)) } ?: emptyList()).isNotEmpty()
    }

/** The divisions that still have a department to show. */
private fun liveDivisions(catalog: Catalog): List<CatalogDivision> =
    catalog.divisions.filter { Catalog.SHOW_UNBUILT || liveDepts(catalog, it.id).isNotEmpty() }

private fun countText(n: Int): String = n.toString() + t(" calculators", "টি ক্যালকুলেটর")

/** "42 calculators · open 3 · partial 2". */
private fun summary(items: List<CatalogItem>): String {
    val ready = items.count { it.ready }
    val partial = items.count { it.partial }
    return countText(items.size) +
        (if (ready > 0) "  ·  " + t("open ", "চালু ") + ready else "") +
        (if (partial > 0) "  ·  " + t("partial ", "আংশিক ") + partial else "")
}

/** Rows of [cols] equal tiles; the tiles of one row get the height of the tallest. */
private fun <T> LazyListScope.tileRows(prefix: String, data: List<T>, cols: Int, tile: @Composable (T, Modifier) -> Unit) {
    val chunks = data.chunked(cols)
    items(chunks.size, key = { prefix + it }) { i ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            chunks[i].forEach { tile(it, Modifier.weight(1f).fillMaxHeight()) }
            // Keep the tiles of a short last row as wide as the others
            repeat(cols - chunks[i].size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

private fun LazyListScope.calculators(prefix: String, data: List<CatalogItem>, cols: Int, onOpen: (CatalogItem) -> Unit) =
    tileRows(prefix, data, cols) { item, m ->
        if (WhiteLook.on) {
            val live = item.target.isNotEmpty()
            LightCard(
                item.icon, t(item.en, item.bn), item.code,
                when { item.ready -> openTag(); item.partial -> t("Partial", "আংশিক"); else -> t("Soon", "শীঘ্রই") },
                live, m,
            ) { onOpen(item) }
        } else ItemTile(item, m) { onOpen(item) }
    }

private fun <T> LazyListScope.groups(prefix: String, data: List<T>, cols: Int, tile: @Composable (T, Modifier) -> Unit) =
    tileRows(prefix, data, cols, tile)

/** A long list with a heading over each code family, when there is more than one. */
private fun LazyListScope.families(data: List<CatalogItem>, cols: Int, onOpen: (CatalogItem) -> Unit) {
    val byFamily = data.groupBy { Catalog.familyOf(it.code) }
    if (byFamily.size < 2) {
        calculators("f", data, cols, onOpen)
        return
    }
    byFamily.forEach { (family, own) ->
        item(key = "fh$family") { CatalogHeading(familyName(family), own.size) }
        calculators("f$family-", own, cols, onOpen)
    }
}

/** The engineering calculators that already work, given as kind number and title. */
private fun LazyListScope.engineeringTools(tools: List<Pair<Int, String>>, cols: Int, onTool: (String) -> Unit) =
    tileRows("t", tools, cols) { (index, title), m ->
        if (WhiteLook.on) LightCard(ENGINEERING_TOOL_ICONS.getOrElse(index) { "calc" }, title, null, null, true, m) { onTool("eng@$index") }
        else TileFrame(m, onClick = { onTool("eng@$index") }) {
            TileCorner(null, openTag(), true)
            PageTileIcon(CatalogIcons.of(ENGINEERING_TOOL_ICONS.getOrElse(index) { "calc" }))
            TileName(title)
        }
    }

/** The frame all tiles share: the look of the Application manual, with a thin line of small texts on top. */
@Composable
private fun TileFrame(modifier: Modifier, onClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) =
    PageTile(modifier, onClick, content = content)

/** The top line of a tile: the list number on the left and the tag on the right. */
@Composable
private fun TileCorner(code: String?, tag: String?, tagStrong: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BasicText(code ?: "", maxLines = 1, style = catText(9, GColors.TextSecondary.copy(alpha = 0.75f)), modifier = Modifier.weight(1f))
        if (tag != null) BasicText(
            tag, maxLines = 1,
            style = catText(9, if (tagStrong) GColors.AmberText else GColors.TextSecondary, FontWeight.SemiBold),
            modifier = Modifier.clip(RoundedCornerShape(6.dp))
                .background(if (tagStrong) GColors.Amber.copy(alpha = 0.16f) else GColors.TextSecondary.copy(alpha = 0.14f))
                .padding(horizontal = 5.dp, vertical = 1.dp),
        )
    }
}

/** The "Open" tag of a working calculator; null (not drawn) while the setting keeps it hidden. */
private fun openTag(): String? = if (UiSettings.openTags) t("Open", "চালু") else null

@Composable
private fun TileName(name: String) = PageTileName(name, 3)

@Composable
internal fun ItemTile(item: CatalogItem, modifier: Modifier, onClick: () -> Unit) {
    val live = item.target.isNotEmpty()
    TileFrame(modifier, onClick = onClick) {
        TileCorner(
            item.code,
            when {
                item.ready -> openTag()
                item.partial -> t("Partial", "আংশিক")
                else -> t("Soon", "শীঘ্রই")
            },
            live,
        )
        PageTileIcon(CatalogIcons.of(item.icon), dim = !live)
        TileName(t(item.en, item.bn))
    }
}

/** A sub-category, division or department: it says "Soon" while nothing inside works. */
@Composable
private fun GroupTile(icon: String, name: String, count: String, working: Int, modifier: Modifier, onClick: () -> Unit) {
    if (WhiteLook.on) {
        LightCard(icon, name, count, if (working > 0) null else t("Soon", "শীঘ্রই"), working > 0, modifier, onClick)
        return
    }
    TileFrame(modifier, onClick = onClick) {
        TileCorner(null, if (working > 0) t("Open ", "চালু ") + working else t("Soon", "শীঘ্রই"), working > 0)
        PageTileIcon(CatalogIcons.of(icon))
        TileName(name)
        BasicText(count, maxLines = 1, style = catText(10, GColors.TextSecondary, align = TextAlign.Center))
    }
}

/**
 * v0.1.432 (sample MP-4, two columns): one calculator of the light look: a white card with a soft shadow, a thin Mate blue
 * icon on the left, the name in one size (it wraps to more lines, it never gets smaller), and the list number with its tag under it.
 */
@Composable
private fun LightCard(icon: String, name: String, code: String?, tag: String?, live: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SvgIcon(CatalogIcons.of(icon), 22.dp, if (live) WhiteLook.BlueDeep else WhiteLook.BlueDeep.copy(alpha = 0.45f), 1.3f)
        Column(Modifier.weight(1f)) {
            BasicText(
                name, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                style = catText(13, if (live) GColors.TextPrimary else GColors.TextSecondary, FontWeight.Medium),
            )
            if (!code.isNullOrEmpty() || tag != null) Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!code.isNullOrEmpty()) BasicText(code, maxLines = 1, style = catText(10, Color(0xFF9AA0A8)))
                if (tag != null) {
                    if (!code.isNullOrEmpty()) Spacer(Modifier.width(5.dp))
                    BasicText(
                        tag, maxLines = 1, style = catText(9, if (live) Color(0xFFB86200) else GColors.TextSecondary, FontWeight.SemiBold),
                        modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(if (live) Color(0xFFFCEBD2) else Color(0xFFECEEF1)).padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogHeading(name: String, count: Int) {
    if (WhiteLook.on) {
        // v0.1.432: Mate blue name, the count in grey, a thin line to the end
        Row(Modifier.fillMaxWidth().padding(top = 6.dp, start = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(name, maxLines = 1, style = catText(13, WhiteLook.BlueDeep, FontWeight.SemiBold))
            BasicText(count.toString(), maxLines = 1, style = catText(12, GColors.TextSecondary))
            Box(Modifier.weight(1f).height(1.dp).background(Color(0xFFDADDE2)))
        }
        return
    }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, start = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(name + "  ($count)", style = catText(13, CatGold, FontWeight.SemiBold))
        Box(Modifier.weight(1f).height(1.dp).background(GColors.TextSecondary.copy(alpha = 0.25f)))
    }
}

@Composable
private fun CatalogLine(text: String) {
    BasicText(text, style = catText(12, GColors.TextSecondary), modifier = Modifier.padding(start = 2.dp))
}

/** Shown over the medical lists. */
@Composable
private fun CatalogNote() {
    val shape = RoundedCornerShape(if (WhiteLook.on) 14.dp else 12.dp)
    Row(
        // v0.1.432: its own white card in the light look
        Modifier.fillMaxWidth().then(if (WhiteLook.on) Modifier.whiteSoft(shape) else Modifier).clip(shape)
            .then(if (WhiteLook.on) Modifier.background(Color(0xFFFFFFFE)) else Modifier).padding(if (WhiteLook.on) 12.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SvgIcon(CatalogIcons.of("warning"), 20.dp, CatGold, 1.7f)
        BasicText(
            t(medicalNoteEn(), medicalNoteBn()),
            style = catText(12, GColors.TextPrimary), modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun CatalogSearch(
    query: String, onChange: (String) -> Unit, modifier: Modifier,
    hint: String = t("Search by name or number", "নাম বা নম্বর দিয়ে খুঁজুন"), height: androidx.compose.ui.unit.Dp = 44.dp,
    // The home looks pass their own style here: a fully round box in the card colour of that look
    homeLook: HomeStyle? = null,
    // v0.1.381: a round grey field (the simple light look, samples E81 and E84)
    lightPill: Boolean = false,
) {
    val focus = LocalFocusManager.current
    val shape = if (homeLook != null || lightPill) RoundedCornerShape(height / 2) else RoundedCornerShape(14.dp)
    // v0.1.429 (sample M2): the light search box is white with a soft shadow
    val boxBg = if (lightPill) Color(0xFFFFFFFE) else if (homeLook != null) HomeStyles.cardBg(homeLook) else CatTileBg
    val boxEdge = if (homeLook != null) HomeStyles.edge(homeLook) else CatTileEdge
    val req = androidx.compose.runtime.remember { androidx.compose.ui.focus.FocusRequester() }
    BasicTextField(
        value = query, onValueChange = { onChange(it.take(60)) }, singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        textStyle = catText(15, GColors.TextPrimary),
        cursorBrush = SolidColor(GColors.Amber),
        modifier = modifier.height(height).then(if (lightPill) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(boxBg).focusRequester(req),
        decorationBox = { inner ->
            // v0.1.396: no click handler over the field: the field fills the whole box, so any tap on it is the field's own tap
            Row(Modifier.fillMaxSize().padding(start = if (homeLook != null || lightPill) 16.dp else 12.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SvgIcon(Icons.Search, 18.dp, GColors.TextSecondary, 1.8f)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) BasicText(hint, maxLines = 1, style = catText(14, GColors.TextSecondary))
                    inner()
                }
                if (query.isNotEmpty()) Box(Modifier.size(32.dp).clip(CircleShape).clickable { onChange("") }, contentAlignment = Alignment.Center) {
                    SvgIcon(Icons.Close, 15.dp, GColors.TextPrimary, 2f)
                }
            }
        },
    )
}

/** Basic | Advanced, side by side, each with the number of calculators in it. */
@Composable
private fun CatalogTabs(selected: Int, basic: Int, all: Int, modifier: Modifier, onSelect: (Int) -> Unit) {
    if (WhiteLook.on) {
        // v0.1.432 (sample MP-4): one white block with a soft shadow; the chosen tab soft blue with blue words
        val block = RoundedCornerShape(14.dp)
        Row(
            modifier.height(46.dp).whiteSoft(block).clip(block).background(Color(0xFFFFFFFE)).padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(t("Basic", "বেসিক") to basic, t("Advanced", "অ্যাডভান্স") to all).forEachIndexed { i, (name, n) ->
                val on = i == selected
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(10.dp)).background(if (on) WhiteLook.EqSoft else Color.Transparent).clickable { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicText(name, maxLines = 1, style = catText(14, if (on) WhiteLook.BlueDeep else Color(0xFF6B7079), if (on) FontWeight.SemiBold else FontWeight.Medium))
                        Spacer(Modifier.width(6.dp))
                        BasicText(n.toString(), maxLines = 1, style = catText(13, if (on) WhiteLook.BlueDeep else Color(0xFF8A9099), if (on) FontWeight.SemiBold else FontWeight.Normal))
                    }
                }
            }
        }
        return
    }
    val shape = RoundedCornerShape(14.dp)
    Row(modifier.height(44.dp).clip(shape).background(CatTileBg).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        listOf(t("Basic", "বেসিক") + "  ($basic)", t("Advanced", "অ্যাডভান্স") + "  ($all)").forEachIndexed { i, name ->
            val on = i == selected
            Box(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(11.dp))
                    .background(if (on) AccentFill else Color.Transparent).clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { BasicText(name, maxLines = 1, style = catText(14, if (on) GColors.Ink else GColors.TabText, FontWeight.SemiBold)) }
        }
    }
}

@Composable
private fun CatalogChip(name: String, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    BasicText(
        name, maxLines = 1,
        style = catText(13, if (on) GColors.AmberText else GColors.TextSecondary, FontWeight.Medium),
        modifier = Modifier.clip(shape).background(if (on) accentTint(0.18f) else CatTileBg)
            .border(1.dp, if (on && !WhiteLook.on) CatGold else Color.Transparent, shape).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}
