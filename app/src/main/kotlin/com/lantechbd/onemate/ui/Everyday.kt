package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * One tile of the EVERYDAY block (v0.1.450). [name] is the short name under the icon, [full] the name inside the page.
 * [pick] is what the home page is told when the tile is pressed; an empty pick is a tool that is not built yet.
 */
internal class EveryTile(
    val id: String, val name: String, val bn: String, val full: String, val fullBn: String,
    val pick: String, val icon: List<String>,
    /** A sign drawn in place of the icon (π, বাং). */
    val glyph: String? = null,
    /**
     * v0.1.454 (samples A1, A2): false = the tool has no tile of its own on the home page because it is reached through another
     * tile; the search, an old Favorite or Pin still open it at the right place.
     */
    val home: Boolean = true,
)

private fun tile(id: String, name: String, bn: String, pick: String, vararg icon: String, full: String = name, fullBn: String = bn, glyph: String? = null, home: Boolean = true) =
    EveryTile(id, name, bn, full, fullBn, pick, icon.toList(), glyph, home)

/** The tiles in the order of importance. */
internal val EVERY_TILES: List<EveryTile> = listOf(
    // v0.1.455: the four signs; a lone plus looked like "add"
    tile("basic", "Basic", "বেসিক", "Basic", *BASIC_ICON.toTypedArray()),
    tile("sci", "Scientific", "সায়েন্টিফিক", "Scientific", glyph = "π"),
    // v0.1.452: Islam only for now; the tile gets its old name Religion back when another religion is added
    tile("religion", "Islamic", "ইসলামিক", "tool:ev_religion", "M19 14.5A8 8 0 1 1 10 4.5a6.5 6.5 0 0 0 9 10z", "M17.5 3.5l.9 1.9 2 .3-1.5 1.4.4 2-1.8-1-1.8 1 .4-2-1.5-1.4 2-.3z"),
    tile("khata", "Khata", "খাতা", "Khata", "M6 3h11a2 2 0 0 1 2 2v16H8a2 2 0 0 1-2-2z", "M6 19a2 2 0 0 1 2-2h11", "M10 8h6M10 12h6"),
    tile("cashbook", "Cashbook", "ক্যাশবুক", "tool:ev_cashbook", "M4 7h16v13H4zM4 7l12-4v4", "M16 13h4", "M8 13h4M10 11v4"),
    tile("calendar", "Calendar", "ক্যালেন্ডার", "tool:ev_calendar", "M4 5h16v15H4zM4 10h16M8 3v4M16 3v4", "M8 14h.01M12 14h.01M16 14h.01M8 17h.01M12 17h.01"),
    tile("bangla", "Bangla", "বাংলা", "tool:ev_bangla", glyph = "বাং", full = "Bangla Date", fullBn = "বাংলা তারিখ", home = false),
    tile("hijri", "Hijri", "হিজরি", "tool:ev_hijri", "M20 14.5A8.5 8.5 0 1 1 9.5 4a7 7 0 0 0 10.5 10.5z", "M16.5 5v4M14.5 7h4", full = "Hijri Date", fullBn = "হিজরি তারিখ", home = false),
    tile("prayer", "Prayer", "নামাজ", "tool:ev_prayer", "M4 21h16M6 21v-7c0-3 3-4 6-7 3 3 6 4 6 7v7", "M10 21v-3a2 2 0 0 1 4 0v3", "M12 3v2", full = "Prayer Times", fullBn = "নামাজের সময়", home = false),
    tile("clock", "Clock", "ঘড়ি", "tool:ev_clock", "M12 3a9 9 0 1 0 .01 0", "M12 7v5l4 2"),
    tile("alarm", "Alarm", "অ্যালার্ম", "tool:ev_alarm", "M12 6a7 7 0 1 0 .01 0", "M12 10v3l2 2", "M5 3L2.5 5.5M19 3l2.5 2.5M7 19l-2 2M17 19l2 2", home = false),
    tile("currency", "Currency", "কারেন্সি", "tool:currency", "M12 3a9 9 0 1 0 .01 0", "M12 7v10M14.5 9.5c0-2-5-2-5 .3s5 1.8 5 4.4-5 2.4-5 .3"),
    tile("convert", "Convert", "কনভার্ট", "tool:convert", "M7 7h13M16 3l4 4-4 4M17 17H4M8 13l-4 4 4 4", full = "Convert", fullBn = "কনভার্ট"),
    tile("weather", "Weather", "আবহাওয়া", "tool:ev_weather", "M8.5 18.5h8.3a3.6 3.6 0 0 0 .4-7.2 5.2 5.2 0 0 0-10-.5 3.9 3.9 0 0 0 1.3 7.7z", "M4.2 9.2A4 4 0 0 1 10 4.6", "M6.8 1.6v.9M1.6 6.8h.9M3.1 3.1l.6.6M11.2 2.6l-.6.7"),
    tile("emergency", "Emergency", "জরুরি", "tool:ev_emergency", "M6 4h4l2 5-2.5 1.5a11 11 0 0 0 4 4L15 12l5 2v4a2 2 0 0 1-2 2C10 20 4 14 4 6a2 2 0 0 1 2-2z", "M17 3v6M14 6h6", full = "Emergency Numbers", fullBn = "জরুরি নম্বর"),
    tile("torch", "Torch", "টর্চ", "tool:ev_torch", "M7 3h10v4l-2 3v11H9V10L7 7z", "M7 7h10", "M12 13v2"),
    tile("note", "Note", "নোট", "tool:notebook", "M5 3h10l4 4v14H5z", "M15 3v4h4", "M8 12h8M8 16h5", full = "Notes", fullBn = "নোট"),
    tile("scan", "Scan", "স্ক্যান", "tool:scan", "M4 8V4h4M16 4h4v4M20 16v4h-4M8 20H4v-4", "M4 12h16"),
    tile("qrscan", "QR Scan", "QR স্ক্যান", "tool:ev_qrscan", "M3 8V3h5M16 3h5v5M21 16v5h-5M8 21H3v-5", "M8 8h3v3H8zM13 13h3v3h-3zM13 8h3M8 16h.01", full = "QR Scanner", fullBn = "QR স্ক্যানার"),
    tile("qrcode", "QR Code", "QR কোড", "tool:qr", "M4 4h6v6H4z", "M14 4h6v6h-6z", "M4 14h6v6H4z", "M14 14h2v2M20 14v.01M14 20h.01M18 18h2v2"),
    // v0.1.454: opens the paper part of the Scan page
    tile("pdf", "PDF Maker", "PDF তৈরি", "tool:ev_pdf", "M5 3h10l4 4v14H5z", "M7 17l3.5-4 2.5 3 2-2 2 3", "M9 8h.01", full = "Image to PDF", fullBn = "ছবি থেকে PDF"),
    tile("resize", "Resize", "ছবি ছোট", "", "M3 3h18v18H3z", "M3 13h8v8", "M14 10l4-4M14 6h4v4", full = "Photo Resize", fullBn = "ছবির সাইজ কমানো"),
    tile("translator", "Translator", "অনুবাদ", "", "M3 5h10M8 3v2M11 5c-1 5-4 8-8 9M5 8c1 3 4 5 7 6", "M12 21l4.5-10L21 21M14 18h5"),
    tile("reminder", "Reminder", "রিমাইন্ডার", "", "M6 16v-5a6 6 0 0 1 12 0v5l2 2H4z", "M10 21h4"),
    tile("bazaar", "Bazaar", "বাজার", "tool:ev_bazaar", "M3 9h18l-2 11H5z", "M8 9l3-6M16 9l-3-6", "M9 13v3M15 13v3", full = "Bazaar List", fullBn = "বাজারের ফর্দ"),
    tile("age", "Age", "বয়স", "tool:date@3", "M4 20h16v-7a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2z", "M4 16c2 1.5 4-1.5 8 0s6-1.5 8 0", "M12 11V8M12 4.5v.5", full = "Age Calculator", fullBn = "বয়স গণনা"),
    tile("discount", "Discount", "ছাড়", "tool:ev_discount", "M19 5L5 19", "M7.5 5a2.5 2.5 0 1 0 .01 0", "M16.5 14a2.5 2.5 0 1 0 .01 0", full = "Discount and Split", fullBn = "ছাড় ও ভাগ"),
    tile("holidays", "Holidays", "ছুটি", "tool:ev_holidays", "M12 3v3M5 12a7 7 0 0 1 14 0z", "M12 12v7a2 2 0 0 1-4 0"),
    tile("recorder", "Recorder", "রেকর্ডার", "", "M12 3a3 3 0 0 0-3 3v5a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3z", "M6 11a6 6 0 0 0 12 0M12 17v4M9 21h6", full = "Voice Recorder", fullBn = "ভয়েস রেকর্ডার"),
    tile("timer", "Timer", "টাইমার", "tool:ev_timer", "M6 3h12M6 21h12M7 3v3c0 3 5 4 5 6s-5 3-5 6v3M17 3v3c0 3-5 4-5 6s5 3 5 6v3", home = false),
    tile("stopwatch", "Stopwatch", "স্টপওয়াচ", "tool:ev_stopwatch", "M12 7a7 7 0 1 0 .01 0", "M10 3h4M12 3v4M12 14l3-3M18 7l1.5-1.5", home = false),
    tile("health", "Health", "স্বাস্থ্য", "", "M12 20S3.5 15 3.5 9a4.5 4.5 0 0 1 8.5-2 4.5 4.5 0 0 1 8.5 2c0 6-8.5 11-8.5 11z", "M6.5 12h3l1.5-2.5 2 4.5 1.5-2h2.5"),
    tile("counter", "Counter", "কাউন্টার", "tool:ev_counter", "M12 5a8 8 0 1 0 .01 0", "M12 9v8M8 13h8", "M10 2h4"),
    tile("compass", "Compass", "কম্পাস", "tool:ev_compass", "M12 3a9 9 0 1 0 .01 0", "M15.5 8.5l-2 5-5 2 2-5z"),
    tile("magnifier", "Magnifier", "ম্যাগনিফায়ার", "", "M10 3a7 7 0 1 0 .01 0", "M15 15l6 6", "M7 10h6M10 7v6"),
    tile("password", "Password", "পাসওয়ার্ড", "tool:progtext@9", "M8 11a4 4 0 1 0 .01 0", "M12 15h9M18 15v3M21 15v2", full = "Password Generator", fullBn = "পাসওয়ার্ড তৈরি"),
)

/** The tiles that stand on the home page (30 since v0.1.454). */
internal val HOME_TILES: List<EveryTile> = EVERY_TILES.filter { it.home }

/** The tool key of a tile: "ev_torch" for the new pages, "ev_resize" for a page not built yet, else the key in its pick. */
internal val EveryTile.toolKey: String?
    get() = when {
        pick.isEmpty() -> "ev_$id"
        pick.startsWith("tool:") -> pick.removePrefix("tool:").substringBefore('@')
        else -> null
    }

/** The id used by Favorite, Pin and the long press: a mode tile is "m:", a tool tile is "t:" and its link ("t:date@3" for Age, v0.1.455). */
internal val EveryTile.markId: String
    get() = when {
        pick.isEmpty() -> "t:ev_$id"
        pick.startsWith("tool:") -> "t:" + pick.removePrefix("tool:")
        else -> "m:$pick"
    }

/** What the user chose for the EVERYDAY block, kept on the phone: hidden or not, and which of its two tabs is open. */
internal object EverydayFold {
    var hidden by mutableStateOf(false)
        private set
    /** v0.1.455: 0 = all tools (also the first time), 1 = mine. */
    var tab by mutableStateOf(0)
        private set
    private var loaded = false

    fun ensure(context: Context) {
        if (loaded) return
        loaded = true
        val p = context.getSharedPreferences("ui_settings", Context.MODE_PRIVATE)
        hidden = p.getBoolean("everydayHidden", false)
        tab = p.getInt("everydayTab", 0).coerceIn(0, 1)
    }

    fun put(context: Context, hide: Boolean = hidden, open: Int = tab) {
        hidden = hide
        tab = open
        context.getSharedPreferences("ui_settings", Context.MODE_PRIVATE).edit().putBoolean("everydayHidden", hide).putInt("everydayTab", open).apply()
    }

    fun toggle(context: Context) = put(context, hide = !hidden)
}

/** One card of the EVERYDAY block: its heading, the colour of the small bar before it, and its eight tiles. */
private class EveryGroup(val en: String, val bn: String, val ink: Int, val ids: List<String>)

private val EVERY_GROUPS = listOf(
    EveryGroup("Sums and money", "হিসাব ও টাকা", Places.GREEN, listOf("basic", "sci", "khata", "cashbook", "currency", "convert", "bazaar", "discount")),
    EveryGroup("Days and needs", "দিন ও দরকার", Places.VIOLET, listOf("religion", "calendar", "clock", "weather", "emergency", "note", "holidays", "age")),
    EveryGroup("Scan and tools", "স্ক্যান ও টুল", Places.AMBER, listOf("scan", "qrscan", "qrcode", "pdf", "torch", "counter", "compass", "password")),
)

/** The tiles in the order they stand in the cards, for the favorites of the tab "Mine". */
internal val EVERY_ORDER: List<String> = EVERY_GROUPS.flatMap { it.ids }

/** A white card of the block with its heading; [right] is a quiet word at the end of the heading. */
@Composable
internal fun EveryCard(title: String, ink: Int, right: String = "", content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().then(if (WhiteLook.on) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(Kc.card).padding(start = 4.dp, end = 4.dp, top = 13.dp, bottom = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 4.dp, height = 14.dp).clip(RoundedCornerShape(2.dp)).background(placeInk(ink)))
            Tx(title, 13.0, 600, modifier = Modifier.padding(start = 7.dp).weight(1f), line = 18.0, lines = 1)
            if (right.isNotEmpty()) Tx(right, 11.5, 500, Kc.muted, line = 16.0, lines = 1)
        }
        content()
    }
}

/** The white box of a tile with its icon. */
@Composable
internal fun TileBox(place: Place, box: Int = 48, round: Int = 15, icon: Int = 24, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(round.dp)
    Box(modifier.size(box.dp).then(if (WhiteLook.on) Modifier.whiteTile(shape) else Modifier).clip(shape).background(if (WhiteLook.on) Color(0xFFFFFFFE) else GColors.Surface), contentAlignment = Alignment.Center) { PlaceIcon(place, icon.dp) }
}

/** One tile: the box, the name and, for a shortcut, where the page lies. */
@Composable
internal fun EveryTileView(place: Place, name: String, modifier: Modifier = Modifier, sub: String = "", arrow: Boolean = false, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            TileBox(place)
            if (arrow) Box(Modifier.align(Alignment.BottomStart).offset(x = (-4).dp, y = 4.dp).size(18.dp).clip(RoundedCornerShape(6.dp)).background(Kc.blueBg), contentAlignment = Alignment.Center) { SvgIcon(listOf("M8 16L16 8", "M9.5 8H16v6.5"), 13.dp, Kc.blueInk, 2.8f) }
        }
        Spacer(Modifier.height(6.dp))
        Tx(name, 12.0, 500, modifier = Modifier.padding(horizontal = 1.dp), line = 17.0, lines = 1, align = TextAlign.Center)
        if (sub.isNotEmpty()) Tx(sub, 10.5, 500, Kc.muted, modifier = Modifier.padding(horizontal = 1.dp), line = 14.0, lines = 1, align = TextAlign.Center)
    }
}

/** The tile with the plus at the end of a row of tiles. */
@Composable
internal fun EveryPlus(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(Kc.blueBg), contentAlignment = Alignment.Center) { SvgIcon(Ki.plus, 22.dp, Kc.blueInk, 2.2f) }
        Spacer(Modifier.height(6.dp))
        Tx(tApp("Add", "যোগ করুন"), 12.0, 500, Kc.blue, line = 17.0, lines = 1)
    }
}

/**
 * v0.1.455 (approved samples A1 to A3 and B3): the EVERYDAY block. Two tabs: "All tools", three cards of eight tiles, four in a row, with
 * the colours of their kinds, and "Mine": what is on now, the shortcuts and the favorites. The number beside "Mine" counts what is on.
 * [onPick] is told the link of what was pressed, an empty one for a tool that is not built yet.
 */
@Composable
internal fun EverydayBlock(onPick: (String) -> Unit) {
    val context = LocalContext.current
    remember { EverydayFold.ensure(context); Shortcuts.ensure(context); true }
    val hidden = EverydayFold.hidden
    val bn = UiSettings.bangla
    val live = rememberLiveReady()
    Row(Modifier.fillMaxWidth().padding(start = 3.dp, top = 1.dp), verticalAlignment = Alignment.CenterVertically) {
        Tx(tApp("Everyday", "প্রতিদিনের"), 13.0, 600, Kc.muted, Modifier.weight(1f), line = 18.0, lines = 1)
        if (!hidden) {
            val shape = RoundedCornerShape(17.dp)
            Row(Modifier.padding(end = 9.dp).then(if (WhiteLook.on) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(Kc.card).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf(tApp("All tools", "সব টুল"), tApp("Mine", "আমার")).forEachIndexed { i, word ->
                    val on = EverydayFold.tab == i
                    Row(
                        Modifier.height(28.dp).clip(RoundedCornerShape(14.dp)).background(if (on) Kc.blueBg else Color.Transparent).clickable { EverydayFold.put(context, open = i) }.padding(horizontal = 13.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Tx(word, 13.0, 600, if (on) Kc.blueInk else Kc.soft, line = 18.0, lines = 1)
                        val n = if (i == 1 && live) liveCount() else 0
                        if (n > 0) Box(Modifier.heightIn(min = 17.dp).widthIn(min = 17.dp).clip(RoundedCornerShape(9.dp)).background(if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                            Tx(dg(n, bn), 11.0, 600, if (WhiteLook.on) Color.White else GColors.Ink, line = 17.0, lines = 1)
                        }
                    }
                }
            }
        }
        Box(Modifier.size(30.dp).clip(CircleShape).background(Kc.blueBg).clickable { EverydayFold.toggle(context) }, contentAlignment = Alignment.Center) {
            SvgIcon(listOf(if (hidden) "M7 10l5 5 5-5" else "M7 14l5-5 5 5"), 18.dp, Kc.blueInk, 2.4f)
        }
    }
    if (hidden) return
    if (EverydayFold.tab == 1) { MineTab(live, onPick); return }
    EVERY_GROUPS.forEach { g ->
        EveryCard(tApp(g.en, g.bn), g.ink) {
            g.ids.map { id -> EVERY_TILES.first { it.id == id } }.chunked(4).forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth().padding(top = if (r > 0) 9.dp else 0.dp)) {
                    row.forEach { tile -> EveryTileView(tilePlace(tile), if (bn) tile.bn else tile.name, Modifier.weight(1f).markHold(tile.markId, if (bn) tile.bn else tile.name)) { onPick(tile.pick) } }
                }
            }
        }
    }
    // The tools that are still being made stand in one quiet line
    val soon = HOME_TILES.filter { it.pick.isEmpty() }
    if (soon.isNotEmpty()) {
        val shape = RoundedCornerShape(20.dp)
        Row(
            Modifier.fillMaxWidth().then(if (WhiteLook.on) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(Kc.card).clickable { onPick("") }.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            Tx(tApp("Coming soon", "শিগগির আসছে"), 12.5, 500, Kc.muted, Modifier.weight(1f), lines = 1)
            soon.forEach { Box(Modifier.faint(true)) { PlaceIcon(tilePlace(it), 18.dp) } }
        }
    }
}
