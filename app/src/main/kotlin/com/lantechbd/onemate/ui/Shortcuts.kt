package com.lantechbd.onemate.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.lantechbd.onemate.engine.MoreSearch
import com.lantechbd.onemate.engine.ShortcutList

/**
 * v0.1.455: the shortcuts of the user, kept on the phone. One list for the whole app: what is added or taken away in the folder, in the
 * "Mine" tab of the home page or in the three-dot menu of a page is added or gone in all of them. The page itself and its data are never
 * touched.
 */
internal object Shortcuts {
    private const val KEY = "shortcuts"
    var list by mutableStateOf(ShortcutList.start)
        private set
    private var loaded = false

    private fun prefs(context: Context) = context.getSharedPreferences("ui_settings", Context.MODE_PRIVATE)
    fun ensure(context: Context) {
        if (loaded) return
        loaded = true
        list = ShortcutList.decode(prefs(context).getString(KEY, null))
    }

    fun keep(context: Context, next: List<ShortcutList.Item>) {
        list = next
        prefs(context).edit().putString(KEY, ShortcutList.encode(next)).apply()
    }

    fun has(id: String): Boolean = list.any { it.id == id }

    /** True the first four times the folder is opened: it then tells how a tile is moved or taken away. */
    fun hint(context: Context): Boolean {
        val n = prefs(context).getInt("folderOpened", 0)
        if (n < 4) prefs(context).edit().putInt("folderOpened", n + 1).apply()
        return n < 4
    }
    fun put(context: Context, id: String, own: String = "") = keep(context, ShortcutList.put(list, id, own))
    fun remove(context: Context, id: String) = keep(context, ShortcutList.without(list, id))

    /** Where the last new shortcut was put, so the two boxes of the sheet start the same way: in OneMate, on the phone. */
    var inside: Boolean = true
        private set
    var onPhone: Boolean = true
        private set
    fun where(context: Context) { inside = prefs(context).getBoolean("shortcutInside", true); onPhone = prefs(context).getBoolean("shortcutPhone", true) }
    fun where(context: Context, inApp: Boolean, phone: Boolean) { prefs(context).edit().putBoolean("shortcutInside", inApp).putBoolean("shortcutPhone", phone).apply() }
}

/** Which sheet of the shortcuts is open over the page. */
internal object ShortcutUi {
    /** 0 none, 1 the list that adds shortcuts, 2 the list that adds favorites. */
    var adding by mutableStateOf(0)
    /** The folder is being edited: a red minus on every tile. */
    var edit by mutableStateOf(false)
    /** Opens a page or a tool; set by the calculator, which knows how. */
    var pick: (String) -> Unit = { }
}

/** The name under a shortcut: the user's own one, or the name of the page in the language that is shown. */
internal fun nameOf(item: ShortcutList.Item, place: Place, bn: Boolean): String = item.own.ifEmpty { place.name(bn) }

private fun homeTile(round: Int, modifier: Modifier = Modifier): Modifier = RoundedCornerShape(round.dp).let { shape -> modifier.then(if (WhiteLook.on) Modifier.whiteTile(shape) else Modifier).clip(shape).background(if (WhiteLook.on) Color.White else GColors.Surface) }

// ---- the folder (C1 to C3) ----

/** The folder and the sheets that add things, above everything of the app; the shade reaches under the bars of the phone. */
@Composable
internal fun ShortcutHost() {
    val context = LocalContext.current
    remember { Shortcuts.ensure(context); ModeMarks.ensure(context); true }
    if (PageChooser.open) DisableSelection { Folder { ShortcutUi.pick(it) } }
    if (ShortcutUi.adding > 0) DisableSelection { AddSheet(ShortcutUi.adding == 2) { ShortcutUi.adding = 0 } }
}

@Composable
private fun Folder(onPick: (String) -> Unit) {
    val context = LocalContext.current
    val bn = UiSettings.shownBangla
    val edit = ShortcutUi.edit
    DisposableEffect(Unit) { onDispose { ShortcutUi.edit = false } }
    val hint = remember { Shortcuts.hint(context) }
    // The phone's Back key ends the editing first, then closes the folder
    BackHandler { if (edit) ShortcutUi.edit = false else PageChooser.open = false }
    val items = Shortcuts.list.filter { Places.find(context, it.id) != null }
    // The page that is open now is soft blue
    val here = PageNow.tool.let { if (it.isNotEmpty()) Places.idOf(it, PageNow.part) else if (UiSettings.sci) "page:sci" else if (ConvUi.active) "page:conv" else "page:basic" }
    BoxWithConstraints(
        Modifier.fillMaxSize().zIndex(6f).background(Color.Black.copy(alpha = 0.55f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (edit) ShortcutUi.edit = false else PageChooser.open = false }
            .windowInsetsPadding(WindowInsets.systemBars),
        contentAlignment = Alignment.Center,
    ) {
        val rows = (items.size + 3) / 3
        // Few rows have tall tiles, as in the sample of the start; more rows are a little lower, and lower again while they are edited
        val cell = if (edit) 92.dp else if (rows <= 3) 112.dp else 100.dp
        val scroll = rememberScrollState()
        Column(
            Modifier.width(318.dp).heightIn(max = maxHeight - 48.dp).clip(RoundedCornerShape(26.dp)).background(sheetBack())
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        ) {
            // v0.1.458: room for the shadow of the last row; the lines below give it back
            Box(Modifier.weight(1f, fill = false).verticalScroll(scroll).padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = if (edit) 14.dp else 10.dp)) {
                DragGrid(
                    items, { it.id }, 3, cell, 10.dp, 10.dp, hold = if (edit) 160L else 0L, corner = if (edit) 26.dp else 0.dp, scroll = scroll, onLift = { ShortcutUi.edit = true },
                    tail = { m -> PlusTile(m, 28, 18) { ShortcutUi.adding = 1 } },
                    onOrder = { next -> Shortcuts.keep(context, next + Shortcuts.list.filter { old -> next.none { it.id == old.id } }) },
                ) { item, m ->
                    val place = Places.find(context, item.id) ?: return@DragGrid
                    FolderTile(nameOf(item, place, bn), place, m, item.id == here && !edit, if (edit) ({ Shortcuts.remove(context, item.id) }) else null) {
                        if (edit) { if (item.id != "page:theme") openShortcutSheet(place) }
                        else { PageChooser.open = false; if (item.id != here) onPick(item.id) }
                    }
                }
            }
            if (edit) Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillBtn(t("Reset", "আগের মতো করুন"), Modifier.weight(1f)) { ResetAsk.open(context, Resets.folder) }
                PillBtn(t("Done", "শেষ"), Modifier.weight(1f), main = true) { ShortcutUi.edit = false }
            } else {
                // v0.1.457: the hint is shown the first few times only; after that the line for donations stands alone at the foot
                if (hint) Tx(t("Press and hold to remove or move", "চেপে ধরলে সরানো ও সাজানো যাবে"), 11.5, 500, Kc.muted, Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = if (DonateSetup.shown) 0.dp else 11.dp), line = 16.0, align = TextAlign.Center, lines = 1)
                if (DonateSetup.shown) DonateLine(if (hint) 14 else 4) { PageChooser.open = false; onPick("tool:ev_donate") } else if (!hint) Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun FolderTile(name: String, place: Place, modifier: Modifier, on: Boolean, onRemove: (() -> Unit)?, onClick: () -> Unit) {
    Box(modifier) {
        val shape = RoundedCornerShape(18.dp)
        Column(
            Modifier.fillMaxSize().then(if (WhiteLook.on && !on) Modifier.whiteTile(shape) else Modifier).clip(shape).background(if (on) Kc.blueBg else if (WhiteLook.on) Color.White else GColors.Surface).clickable(onClick = onClick).padding(horizontal = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterVertically),
        ) {
            PlaceIcon(place, 28.dp, if (on) Kc.blueInk else placeInk(place.ink))
            Tx(name, if (name.length > 13) 12.0 else 13.0, 600, if (on) Kc.blueInk else Kc.ink, line = if (name.length > 13) 15.0 else 18.0, align = TextAlign.Center, lines = if (name.length > 13) 2 else 1)
        }
        if (onRemove != null) Box(Modifier.align(Alignment.TopEnd).offset(x = 11.dp, y = (-11).dp).size(35.dp).clip(CircleShape).clickable(onClick = onRemove), contentAlignment = Alignment.Center) {
            Box(Modifier.shadow(3.dp, CircleShape, clip = false).size(23.dp).clip(CircleShape).background(Color(0xFFD93025)), contentAlignment = Alignment.Center) { SvgIcon(listOf("M7 12h10"), 15.dp, Color.White, 3f) }
        }
    }
}

/** The tile with the plus; it always stays. v0.1.458: white like the others, because soft blue means the page that is open now. */
@Composable
internal fun PlusTile(modifier: Modifier, icon: Int, round: Int, onClick: () -> Unit) {
    Column(
        homeTile(round, modifier).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterVertically),
    ) { SvgIcon(Ki.plus, icon.dp, Kc.blueInk, 2.2f); Tx(t("Add", "যোগ করুন"), 13.0, 600, Kc.blueInk, line = 18.0, lines = 1) }
}

// ---- the list that adds (C4) ----

@Composable
private fun AddSheet(favorites: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current
    val bn = UiSettings.shownBangla
    BackHandler(onBack = onClose)
    var query by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    val groups = Places.groups().filter { !favorites || it.first in setOf("", "every", "mode", "tool") }
    val pool = remember(favorites, UiSettings.dark) { if (favorites) markPlaces(context) else Places.listed(context).map { it to "" } }
    val found = remember(query, group, pool) {
        val part = if (group.isEmpty()) pool else pool.filter { it.first.group == group }
        if (query.isBlank()) part else MoreSearch.filter(query, part, { listOf(it.first.en, it.first.bn) }, { it.first.ofEn + " " + it.first.ofBn })
    }
    val state = rememberLazyListState()
    LaunchedEffect(query, group) { state.scrollToItem(0) }
    BoxWithConstraints(
        Modifier.fillMaxSize().zIndex(7f).background(Scrim).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.fillMaxWidth().height(maxHeight - 46.dp).clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(sheetBack())
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }.imePadding().windowInsetsPadding(WindowInsets.navigationBars).padding(start = 17.dp, end = 17.dp, top = 19.dp),
        ) {
            Tx(if (favorites) t("Add a favorite", "ফেভারিট যোগ করুন") else t("Add a shortcut", "শর্টকাট যোগ করুন"), 17.0, 600, line = 24.0, lines = 1)
            Row(Modifier.fillMaxWidth().padding(top = 13.dp, bottom = 7.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                BasicTextField(
                    query, { query = it.take(40) }, singleLine = true, textStyle = txStyle(13.5, 500), cursorBrush = SolidColor(Kc.blue), modifier = Modifier.weight(1f).height(42.dp).kShape(RoundedCornerShape(21.dp)),
                    decorationBox = { inner ->
                        Row(Modifier.fillMaxSize().padding(start = 14.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            SvgIcon(Ki.search, 17.dp, Kc.soft, 1.9f)
                            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { if (query.isEmpty()) Tx(t("Find a page or tool", "পেজ বা টুল খুঁজুন"), 13.0, 500, Kc.muted, lines = 1); inner() }
                            if (query.isNotEmpty()) KIcon(Ki.close, Kc.muted, 15, 28) { query = "" }
                        }
                    },
                )
                Box {
                    Row(Modifier.height(42.dp).kShape(RoundedCornerShape(21.dp)).clickable { menu = true }.padding(start = 15.dp, end = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Tx(groups.firstOrNull { it.first == group }?.second.orEmpty(), 13.0, 600, Kc.blue, lines = 1)
                        SvgIcon(Ki.down, 16.dp, Kc.blue, 2.2f)
                    }
                    KSheet(menu, { menu = false }, hug = true) { KOptions(groups.map { Opt(it.second) }, groups.indexOfFirst { it.first == group }) { i -> group = groups[i].first; menu = false } }
                }
            }
            if (found.isEmpty()) Tx(t("Nothing found", "কিছু পাওয়া যায়নি"), 14.0, color = Kc.muted, modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 26.dp), align = TextAlign.Center)
            else LazyColumn(Modifier.weight(1f).fillMaxWidth(), state) {
                items(found, key = { it.first.id + it.second }) { (place, mark) ->
                    val on = if (favorites) mark in ModeMarks.favs else Shortcuts.has(place.id)
                    PlaceRow(place, bn, on) { if (favorites) ModeMarks.toggleFav(context, mark) else if (on) Shortcuts.remove(context, place.id) else Shortcuts.put(context, place.id) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val n = if (favorites) ModeMarks.favs.size else Shortcuts.list.count { Places.find(context, it.id) != null }
                Tx(
                    if (favorites) (if (bn) "${dg(n, true)}টি ফেভারিট আছে" else if (n == 1) "1 favorite" else "$n favorites") else if (bn) "${dg(n, true)}টি শর্টকাট আছে" else if (n == 1) "1 shortcut" else "$n shortcuts",
                    13.0, 500, Kc.muted, Modifier.weight(1f), lines = 1,
                )
                PillBtn(t("Done", "শেষ"), Modifier.width(154.dp), main = true, onClick = onClose)
            }
        }
    }
}

/** One line of the list: the icon, the name, where it lies, and a plus that adds or a tick that takes away. */
@Composable
private fun PlaceRow(place: Place, bn: Boolean, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).clickable(onClick = onClick).padding(horizontal = 2.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(homeTile(13, Modifier.size(42.dp)), contentAlignment = Alignment.Center) { PlaceIcon(place, 22.dp) }
        Column(Modifier.weight(1f)) {
            Tx(place.name(bn), 14.5, 600, line = 20.0, lines = 1)
            Tx(place.of(bn), 11.5, 500, Kc.muted, line = 16.0, lines = 1)
        }
        Box(Modifier.size(32.dp).clip(CircleShape).background(if (on) (if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber) else RestFill), contentAlignment = Alignment.Center) {
            SvgIcon(if (on) listOf("M6 12.5l4 4 8-9") else Ki.plus, 18.dp, if (on) (if (WhiteLook.on) Color.White else GColors.Ink) else if (WhiteLook.on) Kc.blueInk else GColors.AmberText, 2.5f)
        }
    }
}

/** What can be a favorite: the whole tools and modes of the home page, each with the id its mark is kept under. */
internal fun markPlaces(context: Context): List<Pair<Place, String>> {
    val out = ArrayList<Pair<Place, String>>()
    HOME_TILES.filter { it.pick.isNotEmpty() }.forEach { out += tilePlace(it) to it.markId }
    homeModes().forEach { m -> Places.find(context, m.pick)?.let { out += it to "m:" + m.en } }
    homeTools().filter { '@' !in it.pick }.forEach { m -> Places.find(context, m.pick)?.let { out += it to "t:" + m.pick.removePrefix("tool:") } }
    return out.distinctBy { it.second }
}

/** A tile of the Everyday block as a place, with the icon it has there. */
internal fun tilePlace(t: EveryTile): Place = Place(t.pick, t.name, t.bn, icon = t.icon, glyph = t.glyph.orEmpty(), ink = Places.tileInk(t.id), group = "every", soft = Places.tileSoft(t.id))

/** The tool a mark of Favorite or Pin stands for, or null when this version does not have it. */
internal fun markPlace(context: Context, mark: String): Place? =
    EVERY_TILES.firstOrNull { it.pick.isNotEmpty() && it.markId == mark }?.let { tilePlace(it) } ?: if (mark.startsWith("m:")) Places.find(context, mark.removePrefix("m:")) else Places.find(context, "tool:" + mark.removePrefix("t:"))

/** The page a shortcut to this tile opens; for the three calculator tiles it is the page of the folder. */
internal fun shortcutPlace(context: Context, mark: String): Place? = when (mark) {
    "m:Basic" -> Places.find(context, "page:basic")
    "m:Scientific" -> Places.find(context, "page:sci")
    "m:Khata" -> Places.find(context, "page:khata")
    else -> markPlace(context, mark)?.let { Places.find(context, it.id) }
}

// ---- one shortcut: its name and where it stands (B2) ----

/** Opens the sheet for a new shortcut, or for the name and the place of one that is there. */
internal fun openShortcutSheet(place: Place) { BottomSheet.open { close -> ShortcutSheet(place, close) } }

private val PHONE = listOf("M8 2.5h8a2 2 0 0 1 2 2v15a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2v-15a2 2 0 0 1 2-2z", "M11 18.5h2")

@Composable
private fun ColumnScope.ShortcutSheet(place: Place, close: () -> Unit) {
    val context = LocalContext.current
    val old = remember { Shortcuts.ensure(context); Shortcuts.where(context); Shortcuts.list.firstOrNull { it.id == place.id } }
    val can = remember { PhoneShortcut.can(context) }
    val there = remember { can && PhoneShortcut.has(context, place.id) }
    var name by remember { mutableStateOf(old?.own.orEmpty().ifEmpty { place.name() }) }
    var inside by remember { mutableStateOf(old != null || Shortcuts.inside || !can) }
    var phone by remember { mutableStateOf(can && !there && old == null && Shortcuts.onPhone) }
    Tx(if (old == null) t("Add a shortcut", "শর্টকাট যোগ করুন") else t("Shortcut", "শর্টকাট"), 17.0, 600, line = 24.0, lines = 1)
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
        Box(homeTile(17, Modifier.size(54.dp)), contentAlignment = Alignment.Center) { PlaceIcon(place, 28.dp) }
        KField(t("Name", "নাম"), name, place.name(), Modifier.weight(1f), white = true, tag = false) { name = it.take(40) }
    }
    Tx(t("Where to keep it", "কোথায় রাখবেন"), 13.0, 600, Kc.muted, Modifier.padding(start = 2.dp, top = 17.dp), line = 18.0, lines = 1)
    val first = place.id in ShortcutList.PAGES
    Where(
        ShortcutIcon, t("Inside OneMate", "OneMate-এর ভেতরে"),
        if (first) t("In the folder of shortcuts", "শর্টকাট ফোল্ডারে থাকবে") else t("In the “Mine” tab of Home and in the folder", "হোমের “আমার” ট্যাবে ও ফোল্ডারে থাকবে"), inside,
    ) { inside = !inside }
    if (can) Where(PHONE, t("On the phone's home screen", "ফোনের হোম স্ক্রিনে"), if (there) t("It is there already", "আগে থেকেই আছে") else t("Beside the icons of other apps", "অন্য অ্যাপের আইকনের পাশে থাকবে"), phone || there) { if (!there) phone = !phone }
    PillTwo(t("Cancel", "বাতিল"), if (old == null) t("Add", "যোগ করুন") else t("Done", "ঠিক আছে"), onNo = close) {
        if (old == null && !inside && !phone) { islamToast(context, t("Choose at least one place", "অন্তত একটি জায়গা বেছে নিন")); return@PillTwo }
        close()
        val said = name.trim().ifEmpty { place.name() }
        val own = if (said == place.en || said == place.bn) "" else said
        if (old == null && can && !there) Shortcuts.where(context, inside, phone)
        if (inside) Shortcuts.put(context, place.id, own) else if (old != null) Shortcuts.remove(context, place.id)
        val full = inside && !Shortcuts.has(place.id)
        if (there && old != null && own != old.own) PhoneShortcut.rename(context, place, said)
        // The phone asks its own question now; a shortcut that is only inside OneMate is told about here
        if (phone && !there) { if (!PhoneShortcut.ask(context, place, said)) islamToast(context, t("This home screen does not take shortcuts", "এই হোম স্ক্রিনে শর্টকাট রাখা যায় না")) }
        else if (full) islamToast(context, t("The folder is full", "ফোল্ডারে আর জায়গা নেই")) else if (old == null && inside) islamToast(context, t("Shortcut added", "শর্টকাট যোগ হয়েছে"))
    }
}

/** One of the two places, with a box to tick. */
@Composable
private fun Where(icon: List<String>, title: String, sub: String, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp).kShape(RoundedCornerShape(16.dp), if (WhiteLook.on) Color.White else Kc.field).clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SvgIcon(icon, 23.dp, Kc.blue, 1.8f)
        Column(Modifier.weight(1f)) { Tx(title, 14.0, 600, line = 20.0, lines = 1); Tx(sub, 12.0, 500, Kc.muted, line = 17.0, lines = 2) }
        TickBox(on)
    }
}

/** The square box with a tick, 24 dp. */
@Composable
internal fun TickBox(on: Boolean, size: Int = 24) {
    Box(Modifier.size(size.dp).clip(RoundedCornerShape((size / 3).dp)).background(if (on) (if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber) else RestFill), contentAlignment = Alignment.Center) {
        if (on) SvgIcon(listOf("M6 12.5l4 4 8-9"), (size * 2 / 3).dp, if (WhiteLook.on) Color.White else GColors.Ink, 2.8f)
    }
}

// ---- Favorite, Pin and Shortcut in the three-dot menu of a page (B1) ----

/**
 * The first line of the menu. No box behind the three (the owner's rule): only the icon and its word, blue while it is on. The whole
 * third of the line takes the touch. [onDone] closes the menu.
 */
@Composable
internal fun MarkLine(onDone: () -> Unit) {
    val context = LocalContext.current
    val place = remember(PageNow.tool, PageNow.part) { Shortcuts.ensure(context); ModeMarks.ensure(context); Places.now(context) } ?: return
    val mark = remember(PageNow.tool, PageNow.part) { Places.markOf(PageNow.tool, PageNow.part) }
    Row(Modifier.fillMaxWidth().padding(start = 9.dp, end = 9.dp, top = 1.dp, bottom = 5.dp)) {
        if (mark != null) {
            val fav = mark in ModeMarks.favs
            val pin = mark in ModeMarks.pins
            MarkCell(STAR_ICON, t("Favorite", "ফেভারিট"), fav, Modifier.weight(1f), fill = true) { ModeMarks.toggleFav(context, mark) }
            MarkCell(PIN_ICON, t("Pin", "পিন"), pin, Modifier.weight(1f)) { ModeMarks.togglePin(context, mark) }
        }
        // The pages the folder begins with are always there; for them the sheet opens, where the home screen of the phone can be chosen
        val on = Shortcuts.has(place.id) && place.id !in ShortcutList.PAGES
        MarkCell(SHORTCUT_ICON, t("Shortcut", "শর্টকাট"), on, Modifier.weight(1f)) {
            onDone()
            if (on) dropShortcut(context, place) else openShortcutSheet(place)
        }
    }
}

/** Takes a shortcut away and lets the user bring it back at once. */
internal fun dropShortcut(context: Context, place: Place) {
    val before = Shortcuts.list
    Shortcuts.remove(context, place.id)
    Undo.say(t("Shortcut taken away", "শর্টকাট সরানো হয়েছে"), SHORTCUT_ICON) { Shortcuts.keep(context, before) }
}

@Composable
private fun MarkCell(icon: List<String>, word: String, on: Boolean, modifier: Modifier, fill: Boolean = false, onClick: () -> Unit) {
    val ink = if (on) Kc.blue else Kc.ink
    Column(modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        SvgIcon(icon, 24.dp, ink, 1.8f, fill = on && fill)
        Spacer(Modifier.height(7.dp))
        Tx(word, 12.5, 500, ink, line = 17.0, lines = 1)
    }
}
