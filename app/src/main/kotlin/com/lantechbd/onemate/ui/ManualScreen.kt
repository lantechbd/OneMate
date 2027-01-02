package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** The tools that have a help text, with the name shown in the manual. */
private val MANUAL_TOOLS = listOf(
    "equation" to "Equation", "inequality" to "Inequality", "poly" to "Poly 2–8", "quartic" to "Degree four", "calc" to "CALC", "solvex" to "SOLVE",
    "stats" to "Statistics", "statsplus" to "Stats+", "distribution" to "Distribution", "matrix" to "Matrix", "vector" to "Vector", "complex" to "Complex",
    "basen" to "Base-N", "number" to "Number", "numth" to "Number theory", "convert" to "Convert", "currency" to "Currency",
    "graph" to "Graph", "cas" to "Algebra", "finance" to "Finance", "geometry" to "Geometry", "date" to "Date", "eng" to "Engineer",
    "program" to "Program", "sheet" to "Sheet", "funcs" to "ƒ Define", "qr" to "QR code",
    "periodic" to "Periodic table", "formulas" to "Formulas", "chem" to "Chemistry", "notebook" to "Notebook", "scan" to (if (Features.draw) "Scan / Draw" else "Scan"), "measure" to "Measure",
).filter { Features.measure || it.first != "measure" }

private class ManualItem(val key: String, val heading: String, val text: String, val tool: Boolean)

private val MANUAL_ICON_PAGE = listOf("M6 3h9l4 4v14H6z", "M14 3v5h5M9 13h7M9 17h7")

/** A small outline icon for the general topics and for some tools; the rest use a page icon. */
private val MANUAL_ICONS: Map<String, List<String>> = mapOf(
    "start" to listOf("M5 4l14 8-14 8z"),
    "numbers" to listOf("M5 9h14M5 15h14M10 4L8 20M16 4l-2 16"),
    "complex" to listOf("M4 20h16M12 4v16", "M12 12l5-5"),
    "memory" to listOf("M4 7h16v10H4z", "M8 7V4M12 7V4M16 7V4M8 17v3M12 17v3M16 17v3"),
    "account" to listOf("M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z", "M12 2v3M12 19v3M2 12h3M19 12h3"),
    "equation" to listOf("M5 9h14M5 15h14"),
    "stats" to listOf("M4 20h16M7 20v-7M12 20V6M17 20v-10"),
    "graph" to listOf("M4 4v16h16", "M6 16c3-8 5 2 8-5s3-2 4-4"),
    "geometry" to listOf("M12 4l9 16H3z"),
    "convert" to listOf("M7 7h13M16 3l4 4-4 4M17 17H4M8 13l-4 4 4 4"),
    "qr" to listOf("M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4z", "M14 14h3v3h-3zM18 18h2v2h-2z"),
    "measure" to listOf("M3 15L15 3l6 6L9 21z", "M7 11l2 2M10 8l2 2M13 5l2 2"),
    "scan" to listOf("M4 8V5a1 1 0 0 1 1-1h3M16 4h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3M8 20H5a1 1 0 0 1-1-1v-3", "M8 12h8"),
    "matrix" to listOf("M8 4H5v16h3M16 4h3v16h-3"),
    "vector" to listOf("M4 20L20 4", "M13 4h7v7"),
    "periodic" to listOf("M4 4h16v16H4z", "M4 10h16M10 4v16"),
    "sheet" to listOf("M4 4h16v16H4z", "M4 9h16M9 4v16"),
    "date" to listOf("M4 6h16v14H4z", "M4 11h16M8 3v4M16 3v4"),
    "currency" to listOf("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", "M12 7v10M9.5 9.5a2.5 2 0 0 1 5 0c0 3-5 1.5-5 4.5a2.5 2 0 0 0 5 0"),
)

/**
 * The Application manual: how the calculator works, then one entry for each tool. The topics are tiles, three to a row,
 * each with an icon; a tile opens its text on the same page.
 */
@Composable
internal fun ManualScreen(onBack: () -> Unit) {
    var open by remember { mutableStateOf<String?>(null) }
    val items = ArrayList<ManualItem>()
    fun Entry(key: String, heading: String, text: String) { items.add(ManualItem(key, heading, text, false)) }

    Entry(
        "start", t("Getting started", "শুরু করার নিয়ম"),
        t(
            "Basic mode has the usual keys. Scientific mode adds a row of function keys: swipe it sideways for more pages (functions, constants, variables, tools, helpers, SI letters). INV (or a long press on a key) gives the second function shown in its corner. Press = for the answer; the result is kept as Ans, and PreAns is the result before it. To change between Basic and Scientific, swipe sideways over the number keys, or pick one on the More page. The key with three lines and the purple button open the More page; the key with the arrow opens your shortcuts. Type in its box to find modes, tools and calculators; Most used keeps the twelve you open most.",
            "বেসিক মোডে সাধারণ বাটন আছে। সায়েন্টিফিক মোডে ফাংশন বাটনের একটি সারি যোগ হয়: আরও পেজের জন্য (ফাংশন, ধ্রুবক, ভেরিয়েবল, টুল, হেল্পার, SI অক্ষর) সারিটি পাশে সরান। INV (বা বাটন চেপে ধরলে) কোণে লেখা দ্বিতীয় ফাংশন পাওয়া যায়। = চাপলে উত্তর আসে; ফলাফল Ans হিসেবে থাকে, আর তার আগেরটা PreAns। বেসিক ও সায়েন্টিফিক বদলাতে নম্বর কী-এর উপর পাশে সোয়াইপ করুন, অথবা মোর পাতা থেকে বেছে নিন। তিন দাগের কী ও বেগুনি বাটন মোর পাতা খোলে, তীর চিহ্নের কী আপনার শর্টকাট খোলে। সেখানকার বক্সে লিখে মোড, টুল ও ক্যালকুলেটর খুঁজুন; \"Most used\"-এ সবচেয়ে বেশি খোলা বারোটি থাকে।",
        ),
    )
    Entry(
        "numbers", t("Numbers and results", "সংখ্যা ও ফলাফল"),
        t(
            "SI letters: type a number then k, M, G, T, m, µ, n, p or f (5k = 5000). ÷R gives the whole quotient and the remainder (17 ÷R 5 = 3 R 2). Norm, Fix and Sci (on the helpers page) change how many digits the result shows; SI out writes results with SI letters; Rec. shows repeating decimals with an overline. S⇔D switches a result between a fraction and a decimal. ENG shows engineering notation.",
            "SI অক্ষর: সংখ্যা লিখে k, M, G, T, m, µ, n, p বা f লিখুন (5k = 5000)। ÷R পূর্ণ ভাগফল ও ভাগশেষ দেয় (17 ÷R 5 = 3 R 2)। Norm, Fix ও Sci (হেল্পার পেজে) ফলাফলে কয় অঙ্ক দেখাবে তা বদলায়; SI out ফলাফল SI অক্ষরে লেখে; Rec. আবর্তক দশমিকে ওভারলাইন দেখায়। S⇔D ফলাফল ভগ্নাংশ ও দশমিকের মধ্যে বদলায়। ENG ইঞ্জিনিয়ারিং ফরম্যাটে দেখায়।",
        ),
    )
    Entry(
        "complex", t("Complex numbers", "জটিল সংখ্যা"),
        t(
            "Use i in any expression, for example (3+4i)×(1−2i). r∠θ writes a number in polar form; conj, arg, Re and Im are on the helpers page. A complex answer is shown as a+bi.",
            "যেকোনো রাশিতে i ব্যবহার করুন, যেমন (3+4i)×(1−2i)। r∠θ দিয়ে পোলার রূপে লেখা যায়; conj, arg, Re ও Im হেল্পার পেজে আছে। জটিল উত্তর a+bi আকারে দেখায়।",
        ),
    )
    Entry(
        "memory", t("Variables and memory", "ভেরিয়েবল ও মেমোরি"),
        t(
            "STO stores the answer in a letter (press STO, then the letter); press the letter later to use its value. The memory keys add to or subtract from the memory. CALC asks for the letters of an expression and computes it; SOLVE finds X in an equation written with =.",
            "STO উত্তরকে একটি অক্ষরে জমা রাখে (STO চেপে অক্ষর চাপুন); পরে অক্ষর চাপলে তার মান বসে। মেমোরি বাটন মেমোরিতে যোগ-বিয়োগ করে। CALC রাশির অক্ষরগুলোর মান জিজ্ঞেস করে হিসাব করে; SOLVE = দিয়ে লেখা সমীকরণ থেকে X বের করে।",
        ),
    )
    Entry(
        "account", t("Settings", "সেটিং"),
        t(
            "The Account page is a list of folding cards (tap one to open it). Its Settings line opens every setting in groups: Look & language, Keypad, Mouse, Numbers & results, Picture stamp, Pages & top bar, and Backup & advanced. Search finds a setting by its name, and the Settings page can be shown as folding groups (standard), a list or tabs. The Account page also holds the PIN, the Recycle Bin and sign-in with Google. The key sound needs the phone's touch sounds to be on.",
            "অ্যাকাউন্ট পাতা ভাঁজ করা কার্ডের তালিকা (কার্ডে চাপলে খোলে)। এর সেটিংস লাইনে সব সেটিং ভাগে ভাগে আছে: চেহারা ও ভাষা, কিপ্যাড, মাউস, সংখ্যা ও ফলাফল, ছবির স্ট্যাম্প, পাতা ও উপরের বার, ব্যাকআপ ও অন্যান্য। সার্চে নাম লিখে সেটিং খোঁজা যায়, আর সেটিংস পাতা ভাঁজ করা ভাগ (ডিফল্ট), তালিকা বা ট্যাব হিসেবে দেখা যায়। অ্যাকাউন্ট পাতায় পিন, রিসাইকেল বিন ও Google লগইনও আছে। কী সাউন্ড চালাতে ফোনের টাচ সাউন্ড চালু থাকতে হবে।",
        ),
    )

    MANUAL_TOOLS.forEach { (id, name) ->
        val text = toolHelp(id)
        if (text.isNotEmpty()) items.add(ManualItem(id, name, text, true))
    }
    val chosen = items.firstOrNull { it.key == open }
    var query by remember { mutableStateOf("") }
    BackHandler(enabled = chosen != null) { open = null }
    // v0.1.431: download (the open topic or the list as a picture / PDF) and the page list, as on the Electronics page
    val exportPage = rememberChromePage()

    Column(
        Modifier.fillMaxSize().background(GColors.Background).exportPageRect(exportPage).pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolHeader(
            chosen?.heading ?: t("Application manual", "অ্যাপ ম্যানুয়াল"),
            { if (chosen != null) open = null else onBack() },
            if (chosen != null) null else t(
                "Tap a topic to read it. The search looks through the names of the topics. The globe switches the language of this page only.",
                "একটি বিষয়ে চাপলে লেখাটি খোলে। সার্চ বিষয়ের নামে খোঁজে। গ্লোব শুধু এই পাতার ভাষা বদলায়।",
            ),
            // v0.1.431: one box like the Electronics page: warning, download, pages, ?, globe, mouse
            onExport = { exportPage.exportOpen = true }, onPages = { PageChooser.show() }, oneBox = true, menu = true)
        if (chosen == null) CatalogSearch(query, { query = it }, Modifier.fillMaxWidth(), t("Search a topic", "বিষয় খুঁজুন"))
        if (chosen != null) {
            Column(Modifier.weight(1f).fillMaxWidth().exportScrollBody(exportPage).clip(RoundedCornerShape(16.dp)).background(GColors.Surface).padding(16.dp)) {
                androidx.compose.foundation.text.selection.SelectionContainer {
                    BasicText(chosen.text, style = label(15, GColors.TextPrimary))
                }
            }
        } else {
            Column(Modifier.weight(1f).exportScrollBody(exportPage), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                @Composable
                fun Rows(list: List<ManualItem>) {
                    list.chunked(3).forEach { row ->
                        // The tiles of a row take the height of the tallest one, so they stay level
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { it2 ->
                                PageTile(Modifier.weight(1f).fillMaxHeight(), { open = it2.key }) {
                                    // v0.1.431 (sample MN-2): light look: Mate blue icons with a thinner line (1.2)
                                    PageTileIcon(MANUAL_ICONS[it2.key] ?: MANUAL_ICON_PAGE, ink = if (WhiteLook.on) WhiteLook.BlueDeep else null, stroke = if (WhiteLook.on) 1.2f else null)
                                    PageTileName(it2.heading)
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                val shown = items.filter { query.isBlank() || it.heading.contains(query.trim(), ignoreCase = true) }
                if (shown.isEmpty()) BasicText(t("Nothing found", "কিছু পাওয়া যায়নি"), modifier = Modifier.padding(start = 4.dp), style = label(13, GColors.TextSecondary))
                Rows(shown.filter { !it.tool })
                if (shown.any { it.tool }) BasicText(t("Tools", "টুল"), modifier = Modifier.padding(start = 4.dp, top = 8.dp), style = label(13, if (WhiteLook.on) WhiteLook.BlueDeep else GColors.AmberText, FontWeight.SemiBold))
                Rows(shown.filter { it.tool })
            }
        }
    }
    PageExportLayer(exportPage, "OneMate Manual")
}
