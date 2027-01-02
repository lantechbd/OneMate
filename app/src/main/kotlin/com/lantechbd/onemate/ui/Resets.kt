package com.lantechbd.onemate.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import com.lantechbd.onemate.data.CalSettings
import com.lantechbd.onemate.data.CalendarStore
import com.lantechbd.onemate.data.CashStore
import com.lantechbd.onemate.data.ClockStore
import com.lantechbd.onemate.data.CodeSet
import com.lantechbd.onemate.data.CodeStore
import com.lantechbd.onemate.data.IslamSettings
import com.lantechbd.onemate.data.IslamStore
import com.lantechbd.onemate.data.MoneyStore
import com.lantechbd.onemate.data.NoteStore
import com.lantechbd.onemate.data.ScanStore
import com.lantechbd.onemate.data.TorchControl
import com.lantechbd.onemate.data.UnitStore
import com.lantechbd.onemate.data.WeatherStore
import com.lantechbd.onemate.engine.CashSettings
import com.lantechbd.onemate.engine.ClockMath
import com.lantechbd.onemate.engine.ShortcutList
import kotlinx.coroutines.delay

/*
 * v0.1.455 (approved samples D2 and D3; the owner's rule): every place that can be changed by the user can also be put back to how it was
 * at the start. One word for it everywhere: Reset. It always asks first and says what goes back and what stays, it never deletes what the
 * user wrote or saved, and for some seconds it can be taken back.
 */

/** The sign of Reset: an arrow that turns back. */
internal val RESET_ICON = listOf("M4 5v5h5", "M4.6 10a8 8 0 1 1-.5 4.5")

/**
 * One thing that can be put back. [back] is what goes to the start, [stay] what is left as it is, [changed] tells whether there is anything
 * to put back, and [run] does it and answers with the way to take it back.
 */
internal class ResetItem(
    val en: String, val bn: String, val place: Place, private val backEn: String, private val backBn: String, private val stayEn: String, private val stayBn: String,
    /** The question: "Reset the page Islamic?" for a page, "Reset the shortcut folder?" for the rest. */
    private val page: Boolean = true,
    val ready: (Context) -> Unit = {}, val changed: () -> Boolean, val run: (Context) -> (() -> Unit),
) {
    val name: String get() = t(en, bn)
    val question: String get() = if (page) t("Reset the page “$en”?", "$bn পেজ রিসেট করবেন?") else t("Reset “$en”?", "$bn রিসেট করবেন?")
    val back: String get() = t(backEn, backBn)
    val stay: String get() = t(stayEn, stayBn)
    val done: String get() = t("$en was reset", "$bn রিসেট হয়েছে")
}

internal object Resets {
    private fun sign(icon: List<String>, ink: Int, soft: List<Int>? = null) = Place("", "", "", icon = icon, ink = ink, soft = soft)
    private fun tile(id: String) = tilePlace(EVERY_TILES.first { it.id == id })

    // ---- home and shortcuts ----

    val home = ResetItem(
        "Home arrangement", "হোমের সাজানো", sign(listOf("M4 11l8-7 8 7", "M6 10v10h12V10", "M10 20v-6h4v6"), Places.BLUE, emptyList()),
        "The Everyday block is shown and opens on “All tools”", "প্রতিদিনের অংশ আবার দেখা যাবে, আর “সব টুল” দিয়ে খুলবে", "Your shortcuts, favorites and pins", "আপনার শর্টকাট, ফেভারিট ও পিন", page = false,
        ready = { EverydayFold.ensure(it) }, changed = { EverydayFold.hidden || EverydayFold.tab != 0 },
        run = { c -> val hide = EverydayFold.hidden; val tab = EverydayFold.tab; EverydayFold.put(c, false, 0); { EverydayFold.put(c, hide, tab) } },
    )
    val folder = ResetItem(
        "Shortcut folder", "শর্টকাট ফোল্ডার", sign(ShortcutIcon, Places.BLUE, emptyList()),
        if (Features.darkMode) "The first 8 pages are all back, in their places" else "The first 7 pages are all back, in their places", if (Features.darkMode) "শুরুর ৮টি পেজ আবার আসবে, আগের জায়গায়" else "শুরুর ৭টি পেজ আবার আসবে, আগের জায়গায়", "The shortcuts you added", "আপনার যোগ করা শর্টকাট", page = false,
        ready = { Shortcuts.ensure(it) }, changed = { ShortcutList.changed(Shortcuts.list, Places.hidden) },
        run = { c -> val old = Shortcuts.list; Shortcuts.keep(c, ShortcutList.reset(old)); { Shortcuts.keep(c, old) } },
    )
    val marks = ResetItem(
        "Favorites and pins", "ফেভারিট ও পিন", sign(STAR_ICON, Places.AMBER, emptyList()),
        "No tool is marked as Favorite or Pin", "সব ফেভারিট ও পিন উঠে যাবে", "The tools and everything in them", "টুল ও তার ভেতরের সব কিছু", page = false,
        ready = { ModeMarks.ensure(it) }, changed = { ModeMarks.favs.isNotEmpty() || ModeMarks.pins.isNotEmpty() },
        run = { c -> val f = ModeMarks.favs.toList(); val p = ModeMarks.pins.toList(); ModeMarks.put(c, emptyList(), emptyList()); { ModeMarks.put(c, f, p) } },
    )

    // ---- pages ----

    /** The place of the user and that the two first questions are answered: these are not settings that Reset touches. */
    private fun islamStart(s: IslamSettings) = IslamSettings(ready = s.ready, district = s.district, phonePlace = s.phonePlace, lat = s.lat, lon = s.lon, auto = s.auto, known = s.known)
    private val islam = ResetItem(
        "Islamic", "ইসলামিক", tile("religion"), "The languages for reading, the size of the letters, how the prayer times are counted, and the reminders",
        "পড়ার ভাষা, অক্ষরের আকার, নামাজের সময়ের হিসাব ও রিমাইন্ডার", "Your district, bookmarks, and the surahs and hadith you downloaded", "আপনার জেলা, বুকমার্ক, নামানো সূরা ও হাদিস",
        ready = { IslamStore.ensure(it) }, changed = { IslamStore.settings.let { it != islamStart(it) } },
        run = { c -> val old = IslamStore.settings; IslamStore.save(c, islamStart(old)); { IslamStore.save(c, old) } },
    )
    private val calendar = ResetItem(
        "Calendar", "ক্যালেন্ডার", tile("calendar"), "The first day of the week, the weekend, what is shown, and the reminder times", "সপ্তাহের শুরু, ছুটির দিন, কী কী দেখাবে ও রিমাইন্ডারের সময়",
        "Your events, birthdays and notes", "আপনার ইভেন্ট, জন্মদিন ও নোট",
        ready = { CalendarStore.ensure(it) }, changed = { CalendarStore.settings != CalSettings() },
        run = { c -> val old = CalendarStore.settings; CalendarStore.saveSettings(c, CalSettings()); { CalendarStore.saveSettings(c, old) } },
    )
    private val cashbook = ResetItem(
        "Cashbook", "ক্যাশবুক", tile("cashbook"), "The day a month begins, and the reminders", "মাস শুরুর দিন ও রিমাইন্ডার", "All entries, wallets, bills and budgets, and the PIN lock", "সব লেনদেন, ওয়ালেট, বিল ও বাজেট, আর পিনের তালা",
        ready = { CashStore.ensure(it) }, changed = { CashStore.data.settings.let { it != CashSettings(pin = it.pin) } },
        run = { c -> val old = CashStore.data.settings; CashStore.saveSettings(c, CashSettings(pin = old.pin)); { CashStore.saveSettings(c, old.copy(pin = CashStore.data.settings.pin)) } },
    )
    private val clock = ResetItem(
        "Clock", "ঘড়ি", tile("clock"), "The face of the clock and the list of cities", "ঘড়ির চেহারা ও শহরের তালিকা", "Your alarms and timers", "আপনার অ্যালার্ম ও টাইমার",
        ready = { ClockStore.ensure(it) }, changed = { ClockStore.digital || ClockStore.cities != ClockMath.FIRST_CITIES },
        run = { c -> val d = ClockStore.digital; val l = ClockStore.cities; ClockStore.setDigital(c, false); ClockStore.setCities(c, ClockMath.FIRST_CITIES); { ClockStore.setDigital(c, d); ClockStore.setCities(c, l) } },
    )
    private val currency = ResetItem(
        "Currency", "কারেন্সি", tile("currency"), "The two currencies, today's list, the stars, and what was typed under “You get”", "দুই মুদ্রা, আজকের তালিকা, তারা চিহ্ন ও “হাতে কত” ঘরের লেখা", "The rates and your rate alerts", "রেট ও আপনার রেট অ্যালার্ট",
        ready = { MoneyStore.ensure(it) }, changed = { MoneyStore.changed() }, run = { c -> MoneyStore.reset(c) },
    )
    private val convert = ResetItem(
        "Convert", "কনভার্ট", tile("convert"), "The measure, the chosen units and the number of figures", "মাপের ধরন, বাছাই করা একক ও কত অঙ্ক দেখাবে", "The units you used lately", "সম্প্রতি ব্যবহার করা একক",
        ready = { UnitStore.ensure(it) }, changed = { UnitStore.changed() }, run = { c -> UnitStore.reset(c) },
    )
    private val weather = ResetItem(
        "Weather", "আবহাওয়া", tile("weather"), "The place shown, the list of places and the notifications", "দেখানো জায়গা, জায়গার তালিকা ও নোটিফিকেশন", "The forecasts that were brought", "জমা থাকা আবহাওয়ার খবর",
        ready = { WeatherStore.ensure(it) }, changed = { WeatherStore.changed() }, run = { c -> WeatherStore.reset(c) },
    )
    private val torch = ResetItem(
        "Torch", "টর্চ", tile("torch"), "How long and how bright it shines, its speed, the Morse words and the beep", "কতক্ষণ ও কত জোরে জ্বলবে, গতি, মোর্সের লেখা ও শব্দ", "Nothing else is kept here", "আর কিছু এখানে জমা থাকে না",
        ready = { TorchControl.ensure(it) }, changed = { TorchControl.changed() }, run = { c -> TorchControl.reset(c) },
    )
    private val note = ResetItem(
        "Notes", "নোট", tile("note"), "How the notes are shown and their order", "নোট কীভাবে দেখাবে ও কোন ক্রমে", "All notes, folders, locks and reminders", "সব নোট, ফোল্ডার, তালা ও রিমাইন্ডার",
        ready = { NoteStore.ensure(it) }, changed = { !NoteStore.grid || NoteStore.sort != 0 },
        run = { c -> val g = NoteStore.grid; val s = NoteStore.sort; NoteStore.asGrid(c, true); NoteStore.order(c, 0); { NoteStore.asGrid(c, g); NoteStore.order(c, s) } },
    )
    private val scan = ResetItem(
        "Scan", "স্ক্যান", tile("scan"), "The kind of scan it opens with, the language that is read, and the order of the list", "কোন ধরন দিয়ে খুলবে, কোন ভাষা পড়বে ও তালিকার ক্রম", "All your scans", "আপনার সব স্ক্যান",
        ready = { ScanStore.ensure(it) }, changed = { ScanStore.mode != 0 || ScanStore.grid || ScanStore.sort != 0 || ScanStore.lang != 0 },
        run = { c ->
            val m = ScanStore.mode; val g = ScanStore.grid; val s = ScanStore.sort; val l = ScanStore.lang
            ScanStore.choose(c, 0); ScanStore.look(c, false, 0); ScanStore.speak(c, 0)
            ({ ScanStore.choose(c, m); ScanStore.look(c, g, s); ScanStore.speak(c, l) })
        },
    )
    /** How long codes are kept and the lock stay: a shorter time would delete codes, and no lock would show them. */
    private fun codeStart(s: CodeSet) = CodeSet(keep = s.keep, lock = s.lock)
    private val qrscan = ResetItem(
        "QR Scan", "QR স্ক্যান", tile("qrscan"), "What happens with each kind of code, the sound and the camera choices", "কোন কোডে কী হবে, শব্দ ও ক্যামেরার সেটিং", "Earlier codes, prices, how long codes are kept, and the lock", "আগের কোড, দাম, কোড কতদিন থাকবে ও তালা",
        ready = { CodeStore.ensure(it, UiSettings.qrStyle) }, changed = { CodeStore.set.let { it != codeStart(it) } },
        run = { c -> val old = CodeStore.set; CodeStore.settings(c, codeStart(old)); { CodeStore.settings(c, old.copy(lock = CodeStore.set.lock)) } },
    )
    private val qrcode = ResetItem(
        "QR Code", "QR কোড", tile("qrcode"), "The colours, shape and frame of the code", "কোডের রং, আকার ও ফ্রেম", "The codes you made and the designs you saved", "আপনার বানানো কোড ও জমা রাখা ডিজাইন",
        ready = { CodeStore.ensure(it, UiSettings.qrStyle) }, changed = { CodeStore.look != com.lantechbd.onemate.engine.QrLook() },
        run = { c -> val old = CodeStore.look; CodeStore.design(c, com.lantechbd.onemate.engine.QrLook()); { CodeStore.design(c, old) } },
    )

    /** The pages in the order of the Reset page. */
    val pages: List<ResetItem> = listOf(islam, calendar, cashbook, qrscan, clock, currency, convert, weather, note, scan, qrcode, torch)

    val app = ResetItem(
        "Look, language and keypad", "চেহারা, ভাষা ও কিপ্যাড", sign(CalIcons.sliders, Places.GREEN, emptyList()),
        "The look, the language, the keypad, the sounds, the results and the settings of single pages", "চেহারা, ভাষা, কিপ্যাড, শব্দ, ফলাফল ও একেকটা পেজের আলাদা সেটিং", "Your history, Khata and notes", "আপনার হিস্ট্রি, খাতা ও নোট", page = false,
        changed = { !UiSettings.allDefault() },
        run = { c -> val live = UiSettings.keepLive; UiSettings.resetAllSettings(c); { UiSettings.restorePrevious(c); UiSettings.setKeepLive(c, live) } },
    )

    private val every: List<ResetItem> get() = listOf(home, folder, marks) + pages + app

    /** Everything at once. */
    val all = ResetItem(
        "Everything", "সব", sign(RESET_ICON, Places.RED, emptyList()), "Home, shortcuts, favorites, the settings of every page and of the whole app", "হোম, শর্টকাট, ফেভারিট, সব পেজের সেটিং ও পুরো অ্যাপের সেটিং",
        "Khata, Cashbook, notes, alarms, scans and the history of sums", "খাতা, ক্যাশবুক, নোট, অ্যালার্ম, স্ক্যান ও হিসাবের ইতিহাস", page = false,
        ready = { c -> every.forEach { it.ready(c) } }, changed = { every.any { it.changed() } },
        run = { c -> every.forEach { it.ready(c) }; val undo = every.filter { it.changed() }.map { it.run(c) }; { undo.reversed().forEach { it() } } },
    )

    /** The one that belongs to the page that is open, or null when there is nothing to change on it. */
    fun here(): ResetItem? = PageNow.reset ?: when (PageNow.tool) {
        in ISLAM_KEYS -> islam
        in CALENDAR_KEYS -> calendar
        in CLOCK_KEYS -> clock
        "ev_cashbook" -> cashbook
        "ev_qrscan" -> qrscan
        "ev_weather" -> weather
        "ev_torch" -> torch
        "currency" -> currency
        "convert" -> convert
        "notebook" -> note
        "scan", "ev_pdf" -> scan
        "qr" -> qrcode
        else -> null
    }
}

/** A page whose numbers and units are only known to itself gives its own way to reset them, for the last line of its three-dot menu. */
@Composable
internal fun PageReset(item: ResetItem?) {
    SideEffect { PageNow.reset = item }
    DisposableEffect(Unit) { onDispose { PageNow.reset = null } }
}

/** The question before a Reset (sample D2), and the line that takes it back. */
internal object ResetAsk {
    fun open(context: Context, item: ResetItem, after: () -> Unit = {}) {
        item.ready(context)
        if (!item.changed()) { islamToast(context, t("It is as it was at the start already", "এটি আগে থেকেই শুরুর মতো আছে")); return }
        BottomSheet.open { close -> Ask(item, close, after) }
    }

    @Composable
    private fun ColumnScope.Ask(item: ResetItem, close: () -> Unit, after: () -> Unit) {
        val context = LocalContext.current
        Tx(item.question, 17.0, 600, line = 24.0)
        Fact(RESET_ICON, Kc.blue, t("Goes back to the start", "শুরুর মতো হবে"), item.back)
        Fact(listOf("M6 12.5l4 4 8-9"), Kc.green, t("Stays as it is", "আগের মতোই থাকবে"), item.stay)
        PillTwo(t("Cancel", "বাতিল"), t("Reset", "রিসেট"), top = 20.0, onNo = close) {
            close()
            val said = item.done
            val undo = item.run(context)
            after()
            Undo.say(said, RESET_ICON) { undo(); after() }
        }
    }
}

@Composable
private fun Fact(icon: List<String>, ink: Color, title: String, text: String) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SvgIcon(icon, 22.dp, ink, 2f, Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp))
        Column(Modifier.weight(1f)) {
            Tx(title, 14.0, 600, line = 20.0)
            Tx(text, 12.5, 500, Kc.muted, line = 19.0)
        }
    }
}

// ---- the page (D3) ----

/** The page "Reset" of the settings: home and shortcuts, each page, the app, and everything at once. */
@Composable
internal fun ResetScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)
    // Some of the stores are read here for the first time; the page is drawn first
    var ready by remember { mutableStateOf(false) }
    // Grows after a Reset, so the lines are looked at again
    var turn by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { delay(60); Resets.all.ready(context); ready = true }
    DisposableEffect(Unit) { onDispose { UiSettings.pageLang = null } }
    Column(Modifier.fillMaxSize().background(GColors.Background).windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            ToolArrowButton("M15 6l-6 6 6 6", GColors.TextPrimary, Color.Transparent, true, onBack)
            Tx(t("Reset", "রিসেট"), 20.0, 600, modifier = Modifier.weight(1f), line = 28.0, lines = 1)
            LangButton()
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 84.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            androidx.compose.runtime.key(turn, UiSettings.shownBangla) {
                val line: @Composable (ResetItem) -> Unit = { item -> ResetRow(item, ready) { ResetAsk.open(context, item) { turn += 1 } } }
                EveryCard(t("Home and shortcuts", "হোম ও শর্টকাট"), Places.BLUE) { listOf(Resets.home, Resets.folder, Resets.marks).forEach { line(it) } }
                EveryCard(t("Settings of the pages", "পেজের সেটিং"), Places.VIOLET) { Resets.pages.forEach { line(it) } }
                EveryCard(t("Settings of the app", "অ্যাপের সেটিং"), Places.GREEN) { line(Resets.app) }
            }
            Row(
                Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp)).background(Kc.redBg).clickable { ResetAsk.open(context, Resets.all) { turn += 1 } },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
            ) { SvgIcon(RESET_ICON, 19.dp, Kc.red, 2.1f); Tx(t("Reset everything", "সব রিসেট"), 14.5, 600, Kc.red, line = 20.0, lines = 1) }
            Tx(
                t("Khata, Cashbook, notes, alarms and the history of sums are not deleted.", "খাতা, ক্যাশবুক, নোট, অ্যালার্ম ও হিসাবের ইতিহাস মুছবে না।"), 12.0, 500, Kc.muted,
                Modifier.fillMaxWidth().padding(horizontal = 6.dp), line = 18.0, align = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ResetRow(item: ResetItem, ready: Boolean, onReset: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 11.dp, end = 10.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TileBox(item.place, 38, 12, 20)
        Tx(item.name, 14.0, 600, modifier = Modifier.weight(1f), line = 20.0, lines = 1)
        if (!ready) Spacer(Modifier.size(1.dp))
        else if (item.changed()) Box(Modifier.height(30.dp).clip(RoundedCornerShape(15.dp)).background(Kc.blueBg).clickable(onClick = onReset).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) { Tx(t("Reset", "রিসেট"), 12.5, 600, Kc.blueInk, lines = 1) }
        else Tx(t("As at the start", "ডিফল্ট আছে"), 12.0, 500, Kc.faint, Modifier.padding(end = 4.dp), lines = 1)
    }
}
