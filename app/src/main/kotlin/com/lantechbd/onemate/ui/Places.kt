package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import com.lantechbd.onemate.engine.BookList
import com.lantechbd.onemate.engine.Catalog

/*
 * v0.1.455 (approved samples B1 to B4 and C1 to C4): everything a shortcut can open.
 *
 * The id of a place is the link the home page already understands:
 *   "page:elec"                 one of the eight pages the folder begins with
 *   "Medical"                   a mode of the home page
 *   "tool:stats"                a tool
 *   "tool:elec@3"               a tool and its part (here its fourth calculator)
 *   "tool:ev_religion@qibla"    an inner page of an Everyday tool
 */

/** The four signs + - x = of the Basic calculator (sample "Basic icon 1": a lone plus looked like "add"). */
internal val BASIC_ICON = listOf("M7 3.8v6.4M3.8 7h6.4", "M13.8 7h6.4", "M4.7 14.7l4.6 4.6M9.3 14.7l-4.6 4.6", "M13.8 15.4h6.4M13.8 18.6h6.4")

/** A page with an arrow that leaves it: the sign of a shortcut. */
internal val SHORTCUT_ICON = listOf("M13 4H5v15h15v-8", "M15 4h5v5", "M20 4l-9 9")

/** One page or tool a shortcut can open. [ofEn] and [ofBn] name the tool it lies in; empty = a page of its own. */
internal class Place(
    val id: String, val en: String, val bn: String, val ofEn: String = "", val ofBn: String = "",
    val icon: List<String> = emptyList(), val glyph: String = "", val ink: Int = Places.BLUE, val group: String = "",
    /** The lines of the icon that get the soft fill; null = the first closed one. */
    val soft: List<Int>? = null,
) {
    fun name(bangla: Boolean = UiSettings.shownBangla): String = if (bangla) bn else en
    fun of(bangla: Boolean = UiSettings.shownBangla): String =
        if (ofEn.isEmpty()) (if (bangla) "মূল পেজ" else "Main page") else if (bangla) ofBn else ofEn
}

/** The page that is open now. The calculator screen tells the tool, the pages with parts of their own tell the part. */
internal object PageNow {
    var tool by mutableStateOf("")
    var part by mutableStateOf("")
    /** The page's own Reset, for a page that is not one of the list in [Resets]. */
    var reset: ResetItem? = null
}

/** A page asked for from outside the app: a shortcut on the home screen of the phone. */
internal object PlaceAsk {
    var id by mutableStateOf("")
}

/** Tells which part of a tool is open, so the three-dot menu can make a shortcut of exactly this page. */
@Composable
internal fun PagePart(part: String) {
    SideEffect { PageNow.part = part }
    DisposableEffect(Unit) { onDispose { PageNow.part = "" } }
}

internal object Places {
    const val BLUE = 0
    const val GREEN = 1
    const val VIOLET = 2
    const val TEAL = 3
    const val AMBER = 4
    const val RED = 5

    /** The colours of the kinds: blue sums, green money and electricity, violet time, teal counting and religion, amber paper and light, red danger. */
    private val TILE_INK = mapOf(
        "basic" to BLUE, "sci" to BLUE, "convert" to BLUE, "weather" to BLUE, "translator" to BLUE,
        "khata" to GREEN, "cashbook" to GREEN, "currency" to GREEN, "discount" to GREEN, "bazaar" to GREEN,
        "calendar" to VIOLET, "clock" to VIOLET, "holidays" to VIOLET, "age" to VIOLET, "bangla" to VIOLET, "hijri" to VIOLET, "alarm" to VIOLET, "timer" to VIOLET,
        "stopwatch" to VIOLET, "reminder" to VIOLET,
        "religion" to TEAL, "prayer" to TEAL, "counter" to TEAL, "compass" to TEAL, "password" to TEAL, "magnifier" to TEAL,
        "torch" to AMBER, "note" to AMBER, "scan" to AMBER, "qrscan" to AMBER, "qrcode" to AMBER, "resize" to AMBER,
        "emergency" to RED, "pdf" to RED, "recorder" to RED, "health" to RED,
    )
    fun tileInk(id: String): Int = TILE_INK[id] ?: BLUE

    /** The lines of a tile's icon that are filled softly, where it is not simply the first closed line. */
    private val TILE_SOFT: Map<String, List<Int>> = mapOf("qrcode" to listOf(0, 1, 2), "discount" to listOf(1, 2), "prayer" to listOf(0), "qrscan" to emptyList())
    fun tileSoft(id: String): List<Int>? = TILE_SOFT[id]

    private fun tile(t: EveryTile, id: String = t.pick): Place = Place(
        id, t.name, t.bn, if (t.home) "" else if (t.id == "prayer") "Islamic" else if (t.id in setOf("bangla", "hijri")) "Calendar" else "Clock",
        if (t.home) "" else if (t.id == "prayer") "ইসলামিক" else if (t.id in setOf("bangla", "hijri")) "ক্যালেন্ডার" else "ঘড়ি",
        t.icon, t.glyph.orEmpty(), tileInk(t.id), if (t.id == "prayer" || t.id == "religion") "islam" else "every", tileSoft(t.id),
    )

    private fun inner(tool: String, part: String, en: String, bn: String, icon: List<String>, ink: Int, soft: List<Int>? = null): Place {
        val own = EVERY_TILES.first { it.pick == "tool:$tool" }
        return Place("tool:$tool@$part", en, bn, own.name, own.bn, icon, "", ink, if (own.id == "religion") "islam" else "every", soft)
    }

    /** The pages inside the Everyday tools, each after the tile of its tool. */
    private fun innerOf(tileId: String): List<Place> = when (tileId) {
        "religion" -> listOf(
            tile(EVERY_TILES.first { it.id == "prayer" }),
            inner("ev_religion", "qibla", "Qibla", "কিবলা", IslamIcons.qibla, BLUE),
            inner("ev_religion", "quran", "Al-Quran", "আল-কুরআন", IslamIcons.book, GREEN),
            inner("ev_religion", "hadith", "Al-Hadith", "আল-হাদিস", IslamIcons.speech, BLUE),
            inner("ev_religion", "duas", "Duas", "দোয়া", IslamIcons.heart, RED),
            inner("ev_religion", "zikr", "Zikr", "জিকির", IslamIcons.hand, VIOLET, emptyList()),
            inner("ev_religion", "names", "Names of Allah", "আল্লাহর নাম", IslamIcons.star, GREEN),
            inner("ev_religion", "learn", "Learn prayer", "নামাজ শিক্ষা", IslamIcons.mat, GREEN),
            inner("ev_religion", "wudu", "Wudu", "অজু", IslamIcons.drop, BLUE),
            inner("ev_religion", "night", "Night prayer", "রাতের নামাজ", IslamIcons.night, VIOLET),
            inner("ev_religion", "ramadan", "Ramadan", "রমজান", IslamIcons.moon, AMBER),
            inner("ev_religion", "zakat", "Zakat", "যাকাত", IslamIcons.calculator, GREEN),
            inner("ev_religion", "hajj", "Hajj, Umrah", "হজ ও উমরাহ", IslamIcons.kaaba, TEAL),
            inner("ev_religion", "days", "Islamic days", "ইসলামি দিন", CalIcons.calendar, AMBER),
            inner("ev_religion", "month", "Month table", "মাসের তালিকা", IslamIcons.table, BLUE),
            inner("ev_religion", "books", "Books and answers", "বই ও প্রশ্নোত্তর", IslamIcons.books, AMBER),
        )
        "cashbook" -> listOf(
            inner("ev_cashbook", "report", "Report", "রিপোর্ট", CashIcons.chart, GREEN),
            inner("ev_cashbook", "budget", "Budget", "বাজেট", CashIcons.tags, GREEN),
            inner("ev_cashbook", "bills", "Bills", "বিল", CashIcons.bill, GREEN),
            inner("ev_cashbook", "wallets", "Wallets", "ওয়ালেট", CashIcons.cash, GREEN),
        )
        "calendar" -> listOf(
            inner("ev_calendar", "year", "Year", "বছর", Ki.grid, VIOLET),
            inner("ev_calendar", "events", "Events", "ইভেন্ট", CalIcons.flag, VIOLET),
            inner("ev_calendar", "tools", "Date tools", "তারিখের টুল", CalIcons.swap, VIOLET),
        ) + EVERY_TILES.filter { it.id == "bangla" || it.id == "hijri" }.map { tile(it) }
        "clock" -> EVERY_TILES.filter { it.id == "alarm" || it.id == "timer" || it.id == "stopwatch" }.map { tile(it) } +
            inner("ev_clock", "compare", "Compare times", "সময় মেলান", ClockIc.swap, VIOLET)
        "currency" -> listOf(
            inner("currency", "tab1", "Today's rates", "আজকের রেট", Ki.list, GREEN),
            inner("currency", "tab2", "You get", "হাতে কত", CashIcons.cash, GREEN),
            inner("currency", "tab3", "Chart", "গ্রাফ", ClockIc.rising, GREEN),
        )
        "weather" -> listOf(
            inner("ev_weather", "tab1", "Hourly", "ঘণ্টায়", Ki.clock, BLUE),
            inner("ev_weather", "tab2", "9 days", "৯ দিন", Ki.calendar, BLUE),
        )
        "emergency" -> listOf(
            inner("ev_emergency", "all", "All numbers", "সব নম্বর", Ki.phone, RED),
            inner("ev_emergency", "mine", "My information", "আমার তথ্য", Ki.person, RED),
        )
        "torch" -> listOf(inner("ev_torch", "sos", "SOS", "SOS", Ki.warn, AMBER))
        "note" -> listOf(inner("notebook", "new", "New note", "নতুন নোট", Ki.edit, AMBER))
        "scan" -> listOf(
            inner("scan", "kind1", "Math", "অঙ্ক", Qi.calc, AMBER),
            inner("scan", "kind3", "Text from a photo", "ছবি থেকে লেখা", Ki.text, AMBER),
            inner("scan", "kind4", "Receipt", "রসিদ", Si.receipt, AMBER),
            inner("scan", "kind5", "ID card", "আইডি কার্ড", Qi.card, AMBER),
            inner("scan", "all", "All scans", "সব স্ক্যান", Ki.list, AMBER),
        )
        "qrcode" -> listOf(inner("qr", "mine", "My QR", "আমার QR", Qi.qr, AMBER))
        else -> emptyList()
    }

    private val CNC = listOf("M12 9a3 3 0 1 0 0.01 0", "M12 3v3", "M12 18v3", "M3 12h3", "M18 12h3", "M5.6 5.6l2.1 2.1", "M16.3 16.3l2.1 2.1", "M5.6 18.4l2.1-2.1", "M16.3 7.7l2.1-2.1")
    private val CHIP = listOf("M8 8h8v8H8z", "M10 4v4", "M14 4v4", "M10 16v4", "M14 16v4", "M4 10h4", "M4 14h4", "M16 10h4", "M16 14h4")

    /** The eight pages the folder begins with, in their order (the page for the look of the app is drawn by [theme]). */
    private val first: List<Place> = listOf(
        Place("page:basic", "Basic", "বেসিক", "Calculator", "ক্যালকুলেটর", BASIC_ICON, ink = BLUE, group = "every"),
        Place("page:sci", "Scientific", "সায়েন্টিফিক", "Calculator", "ক্যালকুলেটর", listOf("M3 13l4 6 5-14h9"), ink = BLUE, group = "every"),
        Place("page:conv", "Convert", "কনভার্ট", "Calculator", "ক্যালকুলেটর", listOf("M4 8h14", "M14 4l4 4-4 4", "M20 16H6", "M10 12l-4 4 4 4"), ink = BLUE, group = "every"),
        Place("page:elec", "Electrical", "ইলেকট্রিক্যাল", icon = listOf("M13 2L5 14h7l-1 8 8-12h-7z"), ink = GREEN, group = "mode"),
        Place("page:elcn", "Electronics", "ইলেকট্রনিক্স", icon = CHIP, ink = GREEN, group = "mode"),
        Place("page:cnc", "CNC", "CNC", icon = CNC, ink = GREEN, group = "mode"),
        Place("page:khata", "Khata", "খাতা", icon = EVERY_TILES.first { it.id == "khata" }.icon, ink = GREEN, group = "every"),
    )

    /** v0.1.456: shortcuts of the start that are not shown now: the switch of the look while the dark look is switched off. They keep their place in the kept list. */
    val hidden: Set<String> get() = if (Features.darkMode) emptySet() else setOf("page:theme")

    /** The switch of the look: it names the look a tap changes to. */
    fun theme(): Place =
        if (UiSettings.dark) Place("page:theme", "Light", "লাইট", "Look of the app", "অ্যাপের চেহারা", listOf("M12 8a4 4 0 1 0 0.01 0", "M12 2v2.5", "M12 19.5V22", "M2 12h2.5", "M19.5 12H22", "M4.9 4.9l1.8 1.8", "M17.3 17.3l1.8 1.8", "M4.9 19.1l1.8-1.8", "M17.3 6.7l1.8-1.8"), ink = VIOLET, group = "mode")
        else Place("page:theme", "Dark", "ডার্ক", "Look of the app", "অ্যাপের চেহারা", listOf("M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z"), ink = VIOLET, group = "mode")

    @Volatile private var kept: List<Place>? = null
    private var byId: Map<String, Place> = emptyMap()

    /** Every place, in the order of the home page: the Everyday tools each with its inner pages, the modes, the tools, the calculators. */
    fun all(context: Context): List<Place> = kept ?: build(context).also { l -> byId = l.associateBy { it.id }; kept = l }

    private fun build(context: Context): List<Place> {
        val out = ArrayList<Place>()
        HOME_TILES.filter { it.pick.isNotEmpty() }.forEach { t ->
            when (t.id) {
                "basic" -> out += first[0]
                "sci" -> out += first[1]
                "khata" -> out += first[6]
                "convert" -> { out += tile(t); out += first[2] }
                else -> { out += tile(t); out += innerOf(t.id) }
            }
        }
        out += first.subList(3, 6)
        homeModes().forEach { m -> out += Place(m.pick, m.en, m.bn, "List of calculators".takeIf { CATALOG_MODES.any { c -> c.en == m.en } }.orEmpty(), "ক্যালকুলেটরের তালিকা".takeIf { CATALOG_MODES.any { c -> c.en == m.en } }.orEmpty(), m.icon.orEmpty(), m.glyph.orEmpty(), homeInk(m.owner), "mode") }
        val catalog = CatalogStore.get(context)
        val modeOf = HashMap<String, String>()
        catalog.sections.forEach { s -> (s.basic + s.more).forEach { code -> if (code !in modeOf) modeOf[code] = s.mode } }
        val sums = Catalog.shown(catalog.items.values.toList()).filter { it.target.isNotEmpty() && (Features.measure || !it.target.startsWith("measure")) }.map { c ->
            val mode = CATALOG_MODES.firstOrNull { it.key == modeOf[c.code] } ?: CATALOG_MODES.last()
            val ohm = c.target == "eng@0"
            val bmi = c.target == "med@0"
            Place(
                "tool:" + c.target, if (bmi) "BMI" else c.en, if (bmi) "BMI" else if (ohm) "ওহমের সূত্র" else c.bn, mode.en, mode.bn,
                if (bmi) listOf("M5 4h14v16H5z", "M8.5 9a5 5 0 0 1 7 0", "M12 10.5l1.5-2.5") else if (ohm) emptyList() else CatalogIcons.of(c.icon), if (ohm) "Ω" else "", homeInk(mode.en), mode.key,
            )
        }
        val sumIds = sums.mapTo(HashSet()) { it.id }
        homeTools().filter { it.pick !in sumIds || '@' !in it.pick }.forEach { m ->
            out += Place(m.pick, m.en, m.bn, m.owner, m.ownerBn, m.icon.orEmpty(), m.glyph.orEmpty(), homeInk(m.owner), if (m.pick.startsWith("tool:formulas") || m.pick.startsWith("tool:physics")) "formula" else "tool")
        }
        out += sums
        return out.distinctBy { it.id }
    }

    /** What the sheet that adds shortcuts lists: every place, with the switch of the look after the pages of the folder. */
    fun listed(context: Context): List<Place> = if (!Features.darkMode) all(context) else all(context).let { l -> val i = l.indexOfFirst { it.id == "page:cnc" }; l.subList(0, i + 1) + theme() + l.subList(i + 1, l.size) }

    /** The kinds of the drop-down list of the sheet that adds shortcuts; "" = every kind. */
    fun groups(): List<Pair<String, String>> = listOf(
        "" to t("All kinds", "সব ধরন"), "every" to t("Everyday", "প্রতিদিনের"), "islam" to t("Islamic", "ইসলামিক"), "mode" to t("Modes", "মোড"), "tool" to t("Tools", "টুল"),
        "formula" to t("Formulas", "সূত্র"),
    ) + CATALOG_MODES.map { it.key to t(it.en, it.bn) }

    /** The place with this id, or null when there is none (any more). Also the pages that are not in the list: a surah, a department. */
    fun find(context: Context, id: String): Place? {
        if (id == "page:theme") return theme().takeIf { Features.darkMode }
        // The folder of a new user opens without the whole list being read
        if (id.startsWith("page:")) return first.firstOrNull { it.id == id }
        all(context)
        byId[id]?.let { return it }
        val link = id.removePrefix("tool:")
        if (link == id) return null
        if (link.startsWith("ev_religion@")) {
            val at = link.substringAfter('@')
            if (!islamPart(at)) return null
            // v0.1.458: a shortcut to a book bears the name of the book
            val name = if (at.startsWith("bk:")) BookList.find(at.substringAfter(':'))?.let { if (calBn) it.shortBn else it.shortEn } ?: islamTitle(at) else islamTitle(at)
            val (icon, ink) = when (at.substringBefore(':')) {
                "bk", "bs", "bw" -> IslamIcons.books to AMBER
                "surah" -> IslamIcons.book to GREEN
                "name" -> IslamIcons.star to GREEN
                "settings", "reading" -> CalIcons.sliders to TEAL
                "signs" -> IslamIcons.letters to TEAL
                "search" -> Ki.search to TEAL
                else -> IslamIcons.speech to BLUE
            }
            return Place(id, name, name, "Islamic", "ইসলামিক", icon, "", ink, "islam")
        }
        if (link.startsWith(CATALOG_TOOL)) {
            val path = link.removePrefix(CATALOG_TOOL).split('/')
            val mode = CATALOG_MODES.firstOrNull { it.key == path[0] } ?: return null
            val sub = path.getOrNull(1) ?: return null
            val c = CatalogStore.get(context)
            val (en, bn) = (if (mode.key == "eng") c.depts.firstOrNull { it.id == sub }?.let { it.en to it.bn } ?: c.divisions.firstOrNull { it.id == sub }?.let { it.en to it.bn }
            else c.section(mode.key, sub)?.let { it.en to it.bn }) ?: return null
            return Place(id, en, bn, mode.en, mode.bn, homeModes().firstOrNull { it.en == mode.en }?.icon.orEmpty().ifEmpty { Ki.list }, "", homeInk(mode.en), mode.key)
        }
        return null
    }

    /** May this link be opened? The activity can be started by any app on the phone, so only links that are known are used. */
    fun opens(context: Context, id: String): Boolean = id.length < 120 && find(context, id) != null

    /** The id of a page that is open: [tool] as the navigation knows it, [part] as the page tells it. */
    fun idOf(tool: String, part: String): String = when {
        tool == "elechome" -> "page:elec"
        tool == "elcnboard" -> "page:elcn"
        tool == "cnchome" -> "page:cnc"
        tool.startsWith(CATALOG_TOOL) -> CATALOG_MODES.firstOrNull { it.key == tool.removePrefix(CATALOG_TOOL) }?.en ?: "tool:$tool"
        tool in CLOCK_KEYS -> when (part) { "tab1" -> "tool:ev_alarm"; "tab2" -> "tool:ev_timer"; "tab3" -> "tool:ev_stopwatch"; "compare" -> "tool:ev_clock@compare"; else -> "tool:ev_clock" }
        tool in ISLAM_KEYS -> if (part == "prayers" || (part.isEmpty() && tool == "ev_prayer")) "tool:ev_prayer" else if (part.isEmpty()) "tool:ev_religion" else "tool:ev_religion@$part"
        tool in CALENDAR_KEYS -> when (part) { "bangla" -> "tool:ev_bangla"; "hijri" -> "tool:ev_hijri"; "holidays" -> "tool:ev_holidays"; "" -> "tool:ev_calendar"; else -> "tool:ev_calendar@$part" }
        tool == "ev_pdf" -> if (part.startsWith("kind") && part != "kind0") "tool:scan@$part" else "tool:ev_pdf"
        part.isEmpty() -> "tool:$tool"
        else -> "tool:$tool@$part"
    }

    /** The page that is open now; where a part of it has no shortcut of its own, the page it belongs to. Null outside the tools. */
    fun now(context: Context): Place? {
        val tool = PageNow.tool.ifEmpty { return null }
        return find(context, idOf(tool, PageNow.part)) ?: find(context, idOf(tool, "")) ?: toolPageName(tool).let { Place("tool:$tool", it, it, icon = Ki.calc) }.takeIf { tool !in setOf("calc", "solvex") }
    }

    /** The id Favorite and Pin use for the tool that is open (they always mean the whole tool); null = it has no tile. */
    fun markOf(tool: String, part: String): String? {
        if (tool == "elechome") return "m:Electrical"
        if (tool == "elcnboard") return "m:Electronics"
        if (tool.startsWith(CATALOG_TOOL)) return CATALOG_MODES.firstOrNull { it.key == tool.removePrefix(CATALOG_TOOL).substringBefore('/') }?.let { "m:" + it.en }
        EVERY_TILES.firstOrNull { part.isNotEmpty() && it.pick == "tool:$tool@$part" }?.let { return it.markId }
        val tools = homeTools()
        tools.firstOrNull { part.isNotEmpty() && it.pick == "tool:$tool@$part" }?.let { return "t:$tool@$part" }
        val whole = when (tool) { "ev_prayer" -> "ev_religion"; "ev_alarm", "ev_timer", "ev_stopwatch" -> "ev_clock"; "ev_bangla", "ev_hijri" -> "ev_calendar"; else -> tool }
        if (EVERY_TILES.any { it.pick == "tool:$whole" } || tools.any { it.pick == "tool:$whole" }) return "t:$whole"
        return when (tool) {
            "elec" -> "m:Electrical"; "elcn" -> "m:Electronics"; "med", "tapcount" -> "m:Medical"; "agri" -> "m:Agriculture"; "eng" -> "m:Engineering"
            "prog", "progtext", "oled", "algoanim", "netlab", "devinfo", "flashquiz" -> "m:Programmer"
            "formulas" -> "m:Math formulas"; "physics" -> "m:Physics formulas"; "manual" -> "m:Manual"; "measure" -> "m:Measure"
            else -> null
        }
    }
}

/** The colour of a place in the look that is shown. */
internal fun placeInk(ink: Int): Color = when (ink) {
    Places.GREEN -> Kc.green
    Places.VIOLET -> Kc.violet
    Places.TEAL -> Kc.teal
    Places.AMBER -> Kc.amber
    Places.RED -> Kc.red
    else -> Kc.blue
}

/** The line of an icon that gets the soft fill: the first one that is closed (a shape that ends with z, or a whole circle). */
internal fun softOf(icon: List<String>): List<Int> =
    icon.indexOfFirst { 'z' in it || 'Z' in it || Regex("1 0 0?\\.01 0").containsMatchIn(it) }.let { if (it < 0) emptyList() else listOf(it) }

/** An icon of lines whose main shape is filled with 17 % of its own colour. */
@Composable
internal fun SoftIcon(icon: List<String>, size: Dp, ink: Color, width: Float = 1.8f, soft: List<Int>? = null, modifier: Modifier = Modifier) {
    val lines = remember(icon) { icon.map { PathParser().parsePathString(it).toPath() } }
    val filled = remember(icon, soft) { soft ?: softOf(icon) }
    Canvas(modifier.size(size)) {
        val k = this.size.width / 24f
        withTransform({ scale(k, k, Offset.Zero) }) {
            lines.forEachIndexed { i, line ->
                if (i in filled) drawPath(line, ink.copy(alpha = 0.17f))
                drawPath(line, ink, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/** The icon of a place, or the sign that stands for it (π, Ω). */
@Composable
internal fun PlaceIcon(place: Place, size: Dp, ink: Color = placeInk(place.ink), width: Float = 1.8f) {
    if (place.glyph.isNotEmpty()) Tx(place.glyph, (size.value - 1f) * (if (place.glyph.length > 1) 0.62 else 1.0), 600, ink, lines = 1)
    else SoftIcon(place.icon, size, ink, width, place.soft)
}
