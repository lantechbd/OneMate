package com.lantechbd.onemate.ui

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.CalendarStore
import com.lantechbd.onemate.data.Geo
import com.lantechbd.onemate.data.HadithStore
import com.lantechbd.onemate.data.IslamStore
import com.lantechbd.onemate.data.KhataAlerts
import com.lantechbd.onemate.data.Offline
import com.lantechbd.onemate.data.PrayerAlerts
import com.lantechbd.onemate.data.PrayerOnline
import com.lantechbd.onemate.data.QuranStore
import com.lantechbd.onemate.engine.AllahNames
import com.lantechbd.onemate.engine.Book
import com.lantechbd.onemate.engine.BookList
import com.lantechbd.onemate.engine.Districts
import com.lantechbd.onemate.engine.HadithBooks
import com.lantechbd.onemate.engine.IslamDays
import com.lantechbd.onemate.engine.IslamTexts
import com.lantechbd.onemate.engine.PrayerMath
import com.lantechbd.onemate.engine.QuranInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** The Everyday tiles that open the Islam page: the page itself and its list of prayers. */
internal val ISLAM_KEYS = setOf("ev_religion", "ev_prayer")

/**
 * v0.1.452 (samples OneMate-Islam-v3 to v5): the Islam page. It has one opening page and a page for each part; the parts are kept in
 * [stack] as short names ("qibla", "surah:2:255", "chapter:B:2"). Only the Quran and sahih hadith are used. Other religions can later
 * get a screen of their own next to this one without a change here.
 */
@Composable
internal fun IslamScreen(start: String, onBack: () -> Unit) {
    val context = LocalContext.current
    remember { IslamStore.ensure(context); CalendarStore.ensure(context); true }
    val page = rememberChromePage()
    // This page has no result picture; an older one from another tool is cleared
    ReportResult(null)
    val s = IslamStore.settings
    // v0.1.455: a shortcut can open any part at once
    var stack by remember { mutableStateOf(listOf(ToolPick.take()?.takeIf { islamPart(it) } ?: if (start == "ev_prayer") "prayers" else "home")) }
    // v0.1.457: once, before the opening page, the app offers to fetch everything that can be read without the internet
    remember { Offline.ensure(context); true }
    val at = if (!s.ready) "first" else if (stack.last() == "home" && !Offline.seen) "welcome" else stack.last()
    PagePart(if (at == "home" || at == "welcome") "" else at)
    val kept = rememberSaveableStateHolder()
    fun go(part: String) { stack = stack + part }
    fun back() { if (at == "welcome") Offline.sawFirst(context) else if (!s.ready || stack.size < 2) onBack() else stack = stack.dropLast(1) }
    BackHandler(enabled = s.ready && (stack.size > 1 || at == "welcome")) { back() }
    // The book that is open for reading lies over the page; what is ticked on the download page
    var book by remember { mutableStateOf<Book?>(null) }
    val pick = remember { OfflinePick() }

    // The clock of the place, for the next prayer
    var now by remember { mutableStateOf(IslamStore.now()) }
    LaunchedEffect(s) { while (true) { now = IslamStore.now(); delay(10_000L) } }
    LaunchedEffect(s.ready, s.district, s.asr + s.method * 10) { if (s.ready) PrayerOnline.refresh(context, s, false) }
    LaunchedEffect(Unit) { QuranStore.ensure(context); HadithStore.ensure(context); Offline.goOn(context) }

    val notifyAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) islamToast(context, t("Notifications are off for OneMate, so reminders cannot be shown.", "OneMate-এর নোটিফিকেশন বন্ধ, তাই রিমাইন্ডার দেখানো যাবে না।"))
    }
    val askNotify = {
        if (android.os.Build.VERSION.SDK_INT >= 33 && !KhataAlerts.allowed(context)) notifyAsk.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
    // v0.1.454: the district finds itself when the page opens
    val locate = rememberLocate(s.auto)

    val pages: (() -> Unit)? = if (WhiteLook.on) ({ PageChooser.show() }) else null
    val title = islamTitle(at)
    // The pages with long lists are built line by line; their download is what is seen on the screen (v0.1.455)
    val long = at == "quran" || at == "search" || at == "names" || at.startsWith("surah:") || at.startsWith("topic:") || at.startsWith("chapter:") || at.startsWith("group:")
    ChromePageHost(page, title, rootModifier = Modifier.imePadding().mouseRoom(), header = { onExport ->
        ToolHeader(
            islamHead(at, title), { back() }, null, onSearch = if (at == "first" || at == "welcome" || at == "search") null else ({ go("search") }), refIcon = false, onExport = onExport, onPages = pages, menu = true,
            // v0.1.457: where there is something to fetch, its sign stands in the header
            extra = if (at == "quran" || at == "hadith" || at == "books") ({ KIcon(BookIcons.load, Kc.blue, 21, 24, 2f) { go("offline") } }) else if (at.startsWith("bk:")) ({
                val mark = "b:" + at.substringAfter(':')
                val on = mark in IslamStore.marks
                KIcon(IslamIcons.mark, if (on) Kc.blue else Kc.ink, 21, 32, if (on) 3f else 2f) { IslamStore.toggleMark(context, mark) }
            }) else null,
            more = if (at == "first") emptyList() else listOf(
                HeaderAction(t("Read without the internet", "অফলাইনে পড়ুন"), BookIcons.load) { if (at != "offline") { Offline.sawFirst(context); go("offline") } },
                HeaderAction(t("Reading settings", "পড়ার সেটিংস"), IslamIcons.letters) { if (at != "reading") go("reading") },
                HeaderAction(t("Islamic settings", "ইসলামিক সেটিংস"), CalIcons.sliders) { if (at != "settings") go("settings") },
            ),
        )
    }) {
        // The lists keep their place while a part of them is open; a surah always opens at its own ayah
        val shown: @Composable () -> Unit = {
            if (long) Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    at == "quran" -> QuranListPage { go(it) }
                    at == "search" -> IslamSearchPage { go(it) }
                    at == "names" -> NamesPage { go(it) }
                    at.startsWith("surah:") -> at.split(':').let { SurahPage(it[1].toInt(), it[2].toInt(), { go("signs") }) { next -> stack = stack.dropLast(1) + next } }
                    else -> HadithListPage(at)
                }
            } else Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page).padding(top = 4.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (at) {
                    "first" -> FirstPage(locate) { askNotify() }
                    "welcome" -> OfflineFirstPage(
                        onAll = { Offline.sawFirst(context); Offline.add(context, Offline.essentials()); go("offline") }, onChoose = { Offline.sawFirst(context); go("offline") }, onLater = { Offline.sawFirst(context) },
                    )
                    "offline" -> OfflinePage(pick)
                    "prayers" -> PrayersPage(now, locate, askNotify) { go(it) }
                    "qibla" -> QiblaPage(locate)
                    "zikr" -> ZikrPage()
                    "duas" -> DuasPage()
                    "ramadan" -> RamadanPage(now.toLocalDate(), locate, askNotify) { go(it) }
                    "zakat" -> ZakatPage()
                    "days" -> DaysPage(now.toLocalDate())
                    "month" -> MonthPage(now.toLocalDate(), locate)
                    "settings" -> IslamSettingsPage(locate, askNotify) { go(it) }
                    "reading" -> ReadingPage({ go("signs") }) { go("offline") }
                    "signs" -> SignsPage()
                    "learn", "wudu", "night", "hajj" -> LessonPage(at, now) { go(it) }
                    "hadith" -> HadithHomePage(now.toLocalDate()) { go(it) }
                    "book:B" -> HadithBookPage('B') { go(it) }
                    "book:M" -> HadithBookPage('M') { go(it) }
                    "books" -> BooksPage({ go(it) }) { book = it }
                    else -> if (at.startsWith("bk:")) BookList.find(at.substringAfter(':'))?.let { b -> BookPage(b) { book = it } } else if (at.startsWith("bs:")) SubjectPage(at.substringAfter(':'), { go(it) }) { book = it } else if (at.startsWith("bw:")) WriterPage(at.substringAfter(':')) { go(it) } else if (at.startsWith("name:")) NamePage(at.substringAfter(':').toInt(), { go(it) }) { next -> stack = stack.dropLast(1) + next } else IslamHome(now, locate) { go(it) }
                }
            }
        }
        if (at.startsWith("surah:")) key(at) { shown() } else kept.SaveableStateProvider(at) { shown() }
    }
    if (at == "offline") Box(Modifier.fillMaxSize()) { OfflineFoot(pick) }
    book?.let { b -> key(b.id) { BookReader(b) { book = null } } }
}

/** v0.1.455: may a shortcut open this part? The numbers in it are looked at too, so a wrong one cannot close the app. */
internal fun islamPart(at: String): Boolean {
    val p = at.split(':')
    fun n(i: Int): Int = p.getOrNull(i)?.toIntOrNull() ?: -1
    return when (p[0]) {
        "prayers", "qibla", "zikr", "names", "learn", "wudu", "night", "hajj", "signs", "duas", "ramadan", "zakat", "days", "month", "settings", "reading", "books", "search", "quran", "hadith", "offline" -> p.size == 1
        "bk" -> p.size == 2 && BookList.find(p[1]) != null
        "bs" -> p.size == 2 && BookList.subject(p[1]) != null
        "bw" -> p.size == 2 && BookList.person(p[1]) != null
        "name" -> p.size == 2 && n(1) in AllahNames.all.indices
        "surah" -> p.size == 3 && n(1) in 1..QuranInfo.surahs.size && n(2) in 0..QuranInfo.surahs[n(1) - 1].ayahs
        "book" -> p.size == 2 && (p[1] == "B" || p[1] == "M")
        "chapter" -> p.size == 3 && (p[1] == "B" || p[1] == "M") && n(2) in 1..HadithBooks.chapters(p[1][0]).size
        "topic" -> p.size == 2 && HadithStore.TOPICS.any { it.key == p[1] }
        "group" -> p.size == 2 && p[1] in setOf("both", "other", "saved")
        else -> false
    }
}

/** The name in the header for a part of the page. */
internal fun islamTitle(at: String): String {
    val bn = calBn
    val p = at.split(':')
    return when (p[0]) {
        "prayers" -> t("Prayer times", "নামাজের সময়")
        "qibla" -> t("Qibla", "কিবলা")
        "zikr" -> t("Zikr", "জিকির")
        "names", "name" -> t("Names of Allah", "আল্লাহর নাম")
        "learn" -> t("Learn prayer", "নামাজ শিক্ষা")
        "wudu" -> t("Wudu", "অজু")
        "night" -> t("Night prayer", "রাতের নামাজ")
        "hajj" -> t("Hajj, Umrah", "হজ ও উমরাহ")
        "signs" -> t("Signs", "উচ্চারণের চিহ্ন")
        "duas" -> t("Duas", "দোয়া")
        "ramadan" -> t("Ramadan", "রমজান")
        "zakat" -> t("Zakat", "যাকাত")
        "days" -> t("Islamic days", "ইসলামি দিন")
        "month" -> t("Month table", "মাসের তালিকা")
        "settings" -> t("Islamic settings", "ইসলামিক সেটিংস")
        "reading" -> t("Reading settings", "পড়ার সেটিংস")
        "books" -> t("Books and answers", "বই ও প্রশ্নোত্তর")
        "bk" -> t("Book", "বই")
        "bs" -> BookList.subject(p[1])?.let { if (bn) it.bn else it.en } ?: ""
        "bw" -> BookList.person(p[1])?.first?.let { if (bn) it.shortBn else it.shortEn } ?: ""
        "offline" -> t("Download", "ডাউনলোড")
        "welcome" -> t("Read offline", "অফলাইনে পড়ুন")
        "search" -> t("Search", "খুঁজুন")
        "quran" -> t("Al-Quran", "আল-কুরআন")
        "surah" -> QuranInfo.surahs[p[1].toInt() - 1].let { if (bn) it.bn else it.en }
        "hadith" -> t("Al-Hadith", "আল-হাদিস")
        "book" -> if (p[1] == "B") t("Sahih al-Bukhari", "সহিহ বুখারি") else t("Sahih Muslim", "সহিহ মুসলিম")
        "chapter" -> HadithBooks.chapters(p[1][0])[p[2].toInt() - 1].let { if (bn) it.bn else it.en }
        "topic" -> HadithStore.TOPICS.firstOrNull { it.key == p[1] }?.let { if (bn) it.bn else it.en } ?: ""
        "group" -> if (p[1] == "both") t("In both books", "দুই কিতাবেই আছে") else if (p[1] == "saved") t("Saved hadith", "সংরক্ষিত হাদিস") else t("Other books", "অন্য কিতাব")
        else -> t("Islamic", "ইসলামিক")
    }
}

/**
 * v0.1.458: what stands in the header. A long name of a subject or a writer does not fit beside its signs, so the short word stands there
 * (the whole name is on the page and in the PDF). The vowel signs of Bangla take no room of their own and are not counted.
 */
private fun islamHead(at: String, title: String): String {
    val bn = calBn
    val letters = title.count { it.category != CharCategory.NON_SPACING_MARK && it.category != CharCategory.COMBINING_SPACING_MARK }
    return when {
        at == "books" -> t("Books", "বই ও প্রশ্নোত্তর")
        at.startsWith("bs:") && letters > (if (bn) 13 else 15) -> BookList.subject(at.substringAfter(':'))?.let { if (bn) it.wordBn else it.wordEn } ?: title
        at.startsWith("bw:") && letters > (if (bn) 14 else 15) -> t("Writer", "লেখক")
        else -> title
    }
}

/** The two questions of the first time: the district, and when Asr begins. */
@Composable
private fun FirstPage(locate: () -> Unit, askNotify: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val s = IslamStore.settings
    var open by remember { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 4.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CalTxt(t("Two questions, only once", "দুটি প্রশ্ন, শুধু একবার"), 20, weight = FontWeight.SemiBold)
        CalTxt(t("You can change both in the settings.", "দুটোই পরে সেটিংসে বদলানো যাবে।"), 13, CalInk.muted)
    }
    CalHead(t("1. YOUR DISTRICT", "১. আপনার জেলা"))
    val look = IslamStore.now(s).toLocalDate()
    if (s.known) CalCard { IslamPlaceButton(locate) }
    else CalCard { PlaceWait(islamDay(look, bn), { open = true }, locate) }
    if (open) DistrictDialog(s.district, s.phonePlace, { open = false }, { IslamStore.save(context, IslamStore.settings.copy(auto = true)); locate() }) { i -> open = false; IslamStore.pick(context, i) }
    CalHead(t("2. WHEN ASR BEGINS", "২. আসর কখন শুরু"))
    val today = IslamStore.now(s).toLocalDate()
    listOf(
        Triple(1, t("Shadow equal to height", "ছায়া বস্তুর সমান হলে"), t("One length", "এক গুণ")),
        Triple(2, t("Shadow twice the height", "ছায়া বস্তুর দ্বিগুণ হলে"), t("Two lengths, Hanafi", "দুই গুণ, হানাফি")),
    ).forEach { (n, name, under) ->
        val on = s.asr == n
        val shape = RoundedCornerShape(18.dp)
        Row(
            Modifier.fillMaxWidth().calBox(shape).background(if (on) CalInk.picked else CalInk.card).clickable { IslamStore.save(context, s.copy(asr = n)) }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(22.dp).then(if (WhiteLook.on) Modifier.calBox(CircleShape) else Modifier.clip(CircleShape).background(RestFill)), contentAlignment = Alignment.Center) { if (on) Box(Modifier.size(11.dp).clip(CircleShape).background(CalInk.accent)) }
            Column(Modifier.weight(1f)) {
                CalTxt(name, 15, weight = FontWeight.SemiBold)
                CalTxt(under, 12, CalInk.muted)
            }
            CalTxt(IslamStore.day(today, s.copy(asr = n))?.let { islamTime(it.asr, bn) } ?: "", 16, CalInk.accent, FontWeight.SemiBold, lines = 1)
        }
    }
    IslamNote(t("Times of today. Follow your mosque if you are not sure.", "আজকের সময়। নিশ্চিত না হলে আপনার মসজিদ অনুসরণ করুন।"))
    CalButton(t("Start", "শুরু করুন"), Modifier.fillMaxWidth(), height = 48) {
        // No district is guessed: without one the list opens
        if (s.known) IslamStore.save(context, s.copy(ready = true)) else open = true
    }
}

/** The prayer that comes next: [prayer] 0 Fajr to 4 Isha, the minutes until it and how much of the wait is over (0 to 1). */
internal class NextPrayer(val prayer: Int, val date: LocalDate, val minute: Int, val left: Int, val part: Float)

internal fun nextPrayer(now: ZonedDateTime): NextPrayer? {
    val date = now.toLocalDate()
    val m = now.hour * 60 + now.minute
    val day = IslamStore.day(date) ?: return null
    // The sunrise ends the time of Fajr but is not a prayer
    val which = intArrayOf(0, -1, 1, 2, 3, 4)
    for (i in 0..5) if (which[i] >= 0 && day.minutes[i] > m) {
        val from = if (i == 0) (IslamStore.day(date.minusDays(1))?.isha ?: 1200) - 1440 else day.minutes[i - 1]
        return NextPrayer(which[i], date, day.minutes[i], day.minutes[i] - m, ((m - from).toFloat() / (day.minutes[i] - from)).coerceIn(0f, 1f))
    }
    val next = IslamStore.day(date.plusDays(1)) ?: return null
    val span = next.fajr + 1440 - day.isha
    return NextPrayer(0, date.plusDays(1), next.fajr, next.fajr + 1440 - m, ((m - day.isha).toFloat() / span).coerceIn(0f, 1f))
}

/** "in 4 h 1 min". */
private fun waitText(minutes: Int, bn: Boolean): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (bn) listOfNotNull(if (h > 0) CalText.num(h, true) + " ঘণ্টা" else null, if (m > 0 || h == 0) CalText.num(m, true) + " মিনিট" else null).joinToString(" ") + " বাকি"
    else "in " + listOfNotNull(if (h > 0) "$h h" else null, if (m > 0 || h == 0) "$m min" else null).joinToString(" ")
}

/** A time of the day; minutes after midnight of the next day are allowed. */
internal fun islamTime(minute: Int, bn: Boolean): String {
    val m = Math.floorMod(minute, 1440)
    if (!bn) return CalText.time(m, false)
    // In Bangla the part of the day is said instead of AM and PM
    val part = when { m < 240 -> "রাত"; m < 360 -> "ভোর"; m < 720 -> "সকাল"; m < 900 -> "দুপুর"; m < 1035 -> "বিকাল"; m < 1140 -> "সন্ধ্যা"; else -> "রাত" }
    return part + " " + islamClock(m, true)
}
internal fun islamClock(minute: Int, bn: Boolean): String = CalText.time(Math.floorMod(minute, 1440), bn).substringBefore(' ')

/** "Friday, 1 January", short enough for the right side of a card. */
internal fun islamDay(d: LocalDate, bn: Boolean): String = if (bn) CalText.dayName(d.dayOfWeek.value, true) + ", " + CalText.num(d.dayOfMonth, true) + " " + CalText.month(d.monthValue, true) else CalText.dayLine(d, false)

/** The card with the place, the dates and the next prayer; [more] is drawn under it in the same card. */
@Composable
private fun NextCard(now: ZonedDateTime, locate: () -> Unit, more: @Composable () -> Unit = {}) {
    val bn = calBn
    val today = now.toLocalDate()
    val next = nextPrayer(now)
    val s = IslamStore.settings
    if (!s.known) {
        // v0.1.454: nothing is shown for a place that is not known yet
        val context = LocalContext.current
        var open by remember { mutableStateOf(false) }
        CalCard { PlaceWait(islamDay(today, bn), { open = true }, locate) }
        if (open) DistrictDialog(s.district, s.phonePlace, { open = false }, { IslamStore.save(context, IslamStore.settings.copy(auto = true)); locate() }) { i -> open = false; IslamStore.pick(context, i) }
        return
    }
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IslamPlaceButton(locate)
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                CalTxt(islamDay(today, bn), 12, weight = FontWeight.SemiBold, lines = 1)
                CalText.hijri(today, CalendarStore.shift, bn)?.let { CalTxt(it, 12, CalInk.violet, FontWeight.SemiBold, lines = 1) }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (next == null) CalTxt(t("The sun does not rise or set here today. Choose another place.", "আজ এখানে সূর্য ওঠে বা ডোবে না। অন্য জায়গা বেছে নিন।"), 14)
        else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    CalTxt(t("Next prayer", "পরের নামাজ"), 12, CalInk.muted)
                    CalTxt(PrayerAlerts.name(next.prayer, next.date, bn), 26, weight = FontWeight.SemiBold, lines = 1)
                }
                Column(horizontalAlignment = Alignment.End) {
                    CalTxt(islamTime(next.minute, bn), 24, CalInk.accent, FontWeight.SemiBold, lines = 1)
                    CalTxt(waitText(next.left, bn), 12, CalInk.muted, FontWeight.SemiBold, lines = 1)
                }
            }
            Spacer(Modifier.height(9.dp))
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(if (WhiteLook.on) Color(0xFFE9ECF1) else CalInk.line)) {
                Box(Modifier.fillMaxWidth(next.part.coerceAtLeast(0.02f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(CalInk.accent))
            }
        }
        more()
    }
}

/** The opening page. */
@Composable
private fun IslamHome(now: ZonedDateTime, locate: () -> Unit, go: (String) -> Unit) {
    val bn = calBn
    val s = IslamStore.settings
    val today = now.toLocalDate()
    val day = IslamStore.day(today)
    val next = nextPrayer(now)
    NextCard(now, locate) {
        if (day != null) Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).clickable { go("prayers") }, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            val ticked = IslamStore.ticks[today.toEpochDay()] ?: 0
            intArrayOf(0, 2, 3, 4, 5).forEachIndexed { i, at ->
                val on = next != null && next.prayer == i && next.date == today
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (on) CalInk.picked else Color.Transparent).padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    CalTxt(PrayerAlerts.name(i, today, bn), 12, if (on) CalInk.accent else CalInk.muted, FontWeight.SemiBold, lines = 1)
                    CalTxt(islamClock(day.minutes[at], bn), 16, weight = FontWeight.SemiBold, lines = 1)
                    if (ticked and (1 shl i) != 0) SvgIcon(CalIcons.tick, 15.dp, CalInk.green, 2.8f)
                    else SvgIcon(CalIcons.bell, 15.dp, if (s.bells and (1 shl i) != 0) CalInk.accent else Color(0xFFB4BAC3), 2f)
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(
            listOf("quran", t("Al-Quran", "আল-কুরআন"), t("114 surahs", "১১৪টি সূরা")) to (IslamIcons.book to CalInk.green),
            listOf("hadith", t("Al-Hadith", "আল-হাদিস"), t("Sahih only", "শুধু সহিহ")) to (IslamIcons.speech to CalInk.accent),
            listOf("books", t("Books", "বই"), t("and answers", "ও প্রশ্নোত্তর")) to (IslamIcons.books to islamAmber),
        ).forEach { (words, look) ->
            Column(
                Modifier.weight(1f).calBox(RoundedCornerShape(18.dp)).clickable { go(words[0]) }.padding(vertical = 12.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Box(Modifier.size(44.dp).calBox(RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { SvgIcon(look.first, 23.dp, look.second, 2f) }
                Spacer(Modifier.height(2.dp))
                CalTxt(words[1], 15, weight = FontWeight.SemiBold, lines = 1)
                CalTxt(words[2], 12, CalInk.muted, lines = 1)
            }
        }
    }
    AllahCard(today) { go("names") }
    CalCard {
        listOf(
            // v0.1.454 (sample B1): the prayer times come first; the settings went into the three-dot menu
            listOf("prayers" to (IslamIcons.minaret to CalInk.green), "qibla" to (IslamIcons.qibla to CalInk.accent), "zikr" to (IslamIcons.hand to CalInk.violet), "duas" to (IslamIcons.heart to CalInk.red)),
            listOf("learn" to (IslamIcons.mat to CalInk.green), "wudu" to (IslamIcons.drop to CalInk.accent), "night" to (IslamIcons.night to CalInk.violet), "ramadan" to (IslamIcons.moon to islamAmber)),
            listOf("zakat" to (IslamIcons.calculator to CalInk.green), "hajj" to (IslamIcons.kaaba to GColors.TextPrimary), "days" to (CalIcons.calendar to islamAmber), "month" to (IslamIcons.table to CalInk.accent)),
        ).forEachIndexed { n, row ->
            if (n > 0) Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                row.forEach { (part, look) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { go(part) }.padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(48.dp).calBox(RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) { SvgIcon(look.first, 24.dp, look.second, 2f) }
                        Spacer(Modifier.height(6.dp))
                        CalTxt(if (part == "prayers") t("Prayer", "নামাজ") else islamTitle(part), 12, weight = FontWeight.Medium, align = TextAlign.Center, lines = 1)
                    }
                }
            }
        }
    }
    IslamDays.ramadan(today, CalendarStore.shift)?.let { (first, year, length) ->
        val away = ChronoUnit.DAYS.between(today, first)
        CalCard(Modifier.clip(RoundedCornerShape(18.dp)).clickable { go("ramadan") }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (away > 0) {
                    Column(Modifier.weight(1f)) {
                        CalTxt(t("Ramadan $year, expected", "রমজান ${CalText.num(year, true)}, সম্ভাব্য"), 12, CalInk.muted)
                        CalTxt(CalText.dayName(first.dayOfWeek.value, bn) + ", " + CalText.num(first.dayOfMonth, bn) + " " + CalText.month(first.monthValue, bn), 16, weight = FontWeight.SemiBold)
                    }
                    CalTxt(if (bn) CalText.num(away.toInt(), true) + " দিন বাকি" else CalText.away(away, false), 15, CalInk.accent, FontWeight.SemiBold, lines = 1)
                } else {
                    val n = (-away).toInt() + 1
                    CalTxt(t("Ramadan $n of $length", "রমজান ${CalText.num(n, true)}"), 15, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    IslamStore.fast(today)?.let { CalTxt(t("Sehri ", "সেহরি ") + islamClock(it.first, bn) + "  ·  " + t("Iftar ", "ইফতার ") + islamClock(it.second, bn), 14, CalInk.accent, FontWeight.SemiBold) }
                }
            }
        }
    }
    val dua = remember(today) { IslamTexts.duas.filter { it.tab != 1 && it.arabic.length < 110 }.let { it[Math.floorMod(today.toEpochDay(), it.size.toLong()).toInt()] } }
    CalCard(Modifier.clip(RoundedCornerShape(18.dp)).clickable { go("duas") }) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CalTxt(if (bn) dua.bn else dua.en, 14, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            CalTxt(t("All duas", "সব দোয়া"), 13, CalInk.accent, FontWeight.SemiBold, lines = 1)
        }
        ArabicText(dua.arabic, 22, dua.fromQuran, Modifier.fillMaxWidth(), TextAlign.Center)
        CalTxt(if (bn) dua.meanBn else dua.meanEn, 13, CalInk.muted, modifier = Modifier.fillMaxWidth(), align = TextAlign.Center)
        SourceLine(dua.src, Modifier.fillMaxWidth().padding(top = 5.dp), centre = true)
    }
}

/** The six times of a day with a tick and a bell for each prayer; the arrows turn the day. */
@Composable
private fun PrayersPage(now: ZonedDateTime, locate: () -> Unit, askNotify: () -> Unit, go: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val s = IslamStore.settings
    val today = now.toLocalDate()
    var ahead by remember { mutableStateOf(0) }
    val date = today.plusDays(ahead.toLong())
    val next = nextPrayer(now)
    NextCard(now, locate)
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CalButton("", icon = CalIcons.left) { ahead-- }
            CalTxt(if (ahead == 0) t("Today", "আজ") else CalText.dayLine(date, bn), 15, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f).clickable { ahead = 0 }, align = TextAlign.Center, lines = 1)
            CalButton("", icon = CalIcons.right) { ahead++ }
        }
        Spacer(Modifier.height(4.dp))
        val day = IslamStore.day(date)
        val ticked = IslamStore.ticks[date.toEpochDay()] ?: 0
        if (day != null) intArrayOf(0, -1, 1, 2, 3, 4).forEachIndexed { at, prayer ->
            if (at > 0) CalDivider()
            val on = next != null && next.prayer == prayer && next.date == date
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (on) CalInk.picked else Color.Transparent).padding(vertical = 9.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (prayer < 0) Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) { SvgIcon(IslamIcons.sun, 21.dp, islamAmber, 1.9f) }
                else Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).clickable { IslamStore.toggleTick(context, date, prayer) }, contentAlignment = Alignment.Center) {
                    val done = ticked and (1 shl prayer) != 0
                    Box(Modifier.size(24.dp).calBox(RoundedCornerShape(8.dp)).background(if (done) CalInk.picked else CalInk.card), contentAlignment = Alignment.Center) { if (done) SvgIcon(CalIcons.tick, 16.dp, CalInk.accent, 2.6f) }
                }
                CalTxt(if (prayer < 0) t("Sunrise", "সূর্যোদয়") else PrayerAlerts.name(prayer, date, bn), 15, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f), lines = 1)
                CalTxt(islamTime(day.minutes[at], bn), 15, weight = FontWeight.SemiBold, lines = 1)
                if (prayer < 0) Spacer(Modifier.size(34.dp))
                else Box(Modifier.size(34.dp).clip(CircleShape).clickable {
                    val bells = s.bells xor (1 shl prayer)
                    IslamStore.save(context, s.copy(bells = bells))
                    if (bells and (1 shl prayer) != 0) askNotify()
                }, contentAlignment = Alignment.Center) { SvgIcon(CalIcons.bell, 20.dp, if (s.bells and (1 shl prayer) != 0) CalInk.accent else Color(0xFFB4BAC3), 2f) }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CalButton(t("Qibla", "কিবলা"), Modifier.weight(1f), height = 40) { go("qibla") }
        CalButton(t("Month", "মাস"), Modifier.weight(1f), height = 40) { go("month") }
        CalButton(t("Settings", "সেটিংস"), Modifier.weight(1f), height = 40) { go("settings") }
    }
    IslamNote(
        t("Tap a bell to be reminded, a box to tick a prayer.", "রিমাইন্ডারের জন্য ঘণ্টার চিহ্নে চাপুন। নামাজ পড়া হলে পাশের ঘরে চাপুন।") + "\n" +
            (if (!s.phonePlace && PrayerOnline.has(s, java.time.YearMonth.from(date))) t("Times from aladhan.com, saved for offline", "aladhan.com-এর সময়, অফলাইনের জন্য সংরক্ষিত") else t("Times counted in the app", "অ্যাপের নিজের হিসাবের সময়")),
    )
}

/** The direction of the Kaaba on a compass. It works without the internet. */
@Composable
private fun QiblaPage(locate: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val bn = calBn
    val s = IslamStore.settings
    val place = IslamStore.place(s)
    val qibla = PrayerMath.qibla(place.lat, place.lon)
    val km = PrayerMath.distanceKm(place.lat, place.lon, PrayerMath.KAABA_LAT, PrayerMath.KAABA_LON)
    val manager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember { manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }
    // The needle of a compass shows the magnetic north; this much is added to get the true north
    val offset = remember(place.lat, place.lon) { GeomagneticField(place.lat.toFloat(), place.lon.toFloat(), 0f, System.currentTimeMillis()).declination }
    var heading by remember { mutableStateOf(0f) }
    DisposableEffect(sensor) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val matrix = FloatArray(9)
                val angles = FloatArray(3)
                SensorManager.getRotationMatrixFromVector(matrix, event.values)
                SensorManager.getOrientation(matrix, angles)
                heading = ((Math.toDegrees(angles[0].toDouble()) + 360.0) % 360.0).toFloat()
            }
            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}
        }
        if (sensor != null) manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { manager.unregisterListener(listener) }
    }
    val facing = (heading + offset + 360f) % 360f
    val turn = Math.round(PrayerMath.turnBy(facing.toDouble(), qibla)).toInt()
    val right = sensor != null && Math.abs(turn) <= 3
    LaunchedEffect(right) { if (right && IslamStore.settings.buzz) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }

    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IslamPlaceButton(locate)
            Spacer(Modifier.weight(1f))
            CalTxt(t("Makkah ", "মক্কা "), 13, CalInk.muted)
            CalTxt(lakh(km, bn) + t(" km", " কিমি"), 13, weight = FontWeight.SemiBold, lines = 1)
        }
    }
    if (sensor != null) {
        val ring = CalInk.card
        val inner = if (WhiteLook.on) Color(0xFFF3F7FF) else GColors.Surface
        val ink = CalInk.muted
        val strong = GColors.TextPrimary
        val accent = if (right) CalInk.green else CalInk.accent
        val red = CalInk.red
        val measurer = rememberTextMeasurer(8)
        val letters = TextStyle(fontSize = with(LocalDensity.current) { 17.dp.toSp() }, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SvgIcon(listOf("M5 7h14l-7 10z"), 22.dp, accent, 1f, fill = true)
            Box(Modifier.size(272.dp).calBox(CircleShape)) {
                Canvas(Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.width / 2f
                    val dp = 1.dp.toPx()
                    drawCircle(ring, r, c)
                    drawCircle(inner, r * 0.78f, c)
                    rotate(-facing, c) {
                        for (i in 0 until 36) rotate(i * 10f, c) {
                            val big = i % 9 == 0
                            drawLine(if (big) strong else ink, Offset(c.x, c.y - r + 6 * dp), Offset(c.x, c.y - r + (if (big) 22 else 16) * dp), (if (big) 3 else 2) * dp, StrokeCap.Round)
                        }
                        listOf("N", "E", "S", "W").forEachIndexed { i, name ->
                            rotate(i * 90f, c) {
                                val laid = measurer.measure(name, letters)
                                drawText(laid, if (i == 0) red else strong, Offset(c.x - laid.size.width / 2f, c.y - r * 0.74f))
                            }
                        }
                        // The Kaaba on the ring and the needle that points to it
                        rotate(qibla.toFloat(), c) {
                            drawRoundRect(Color(0xFF1B1E23), Offset(c.x - 15 * dp, c.y - r + 3 * dp), Size(30 * dp, 26 * dp), CornerRadius(5 * dp, 5 * dp))
                            drawRoundRect(Color(0xFFE0A800), Offset(c.x - 15 * dp, c.y - r + 10 * dp), Size(30 * dp, 4 * dp), CornerRadius(0f, 0f))
                            val needle = Path().apply {
                                moveTo(c.x, c.y - r * 0.62f)
                                lineTo(c.x + 13 * dp, c.y + 8 * dp)
                                lineTo(c.x, c.y + 2 * dp)
                                lineTo(c.x - 13 * dp, c.y + 8 * dp)
                                close()
                            }
                            drawPath(needle, accent)
                        }
                    }
                    drawCircle(ring, 5 * dp, c)
                }
            }
        }
    }
    CalCard {
        val degrees = CalText.num(Math.round(qibla).toInt(), bn) + "°"
        CalTxt(
            when {
                sensor == null -> t("Qibla is at $degrees from north", "কিবলা উত্তর থেকে $degrees ডানে")
                right -> t("You are facing the qibla", "আপনি কিবলার দিকে আছেন")
                turn < 0 -> t("Turn left ${-turn}°", "বাঁয়ে ঘুরুন ${CalText.num(-turn, true)}°")
                else -> t("Turn right $turn°", "ডানে ঘুরুন ${CalText.num(turn, true)}°")
            },
            22, if (right) CalInk.green else GColors.TextPrimary, FontWeight.SemiBold, Modifier.fillMaxWidth(), TextAlign.Center,
        )
        CalTxt(
            if (sensor == null) t("This phone has no compass sensor. Turn $degrees to the right from the north.", "এই ফোনে কম্পাস সেন্সর নেই। উত্তর দিক থেকে ডানে $degrees ঘুরুন।") else t("Qibla is at $degrees from the true north", "কিবলা প্রকৃত উত্তর থেকে $degrees"),
            13, CalInk.muted, modifier = Modifier.fillMaxWidth(), align = TextAlign.Center,
        )
    }
    if (sensor != null) CalCard {
        CalLine(IslamIcons.info, CalInk.accent, t("Keep the phone flat", "ফোন সমতল করে রাখুন"), t("Away from metal, magnets and cars. If it is wrong, move the phone in the shape of 8.", "লোহা, চুম্বক ও গাড়ি থেকে দূরে। ভুল দেখালে ফোনটি ৮-এর মতো ঘোরান।"))
        CalDivider()
        CalLine(CalIcons.bell, CalInk.accent, t("Shake when it points right", "ঠিক দিকে এলে কাঁপবে"), "", onClick = { IslamStore.save(context, s.copy(buzz = !s.buzz)) }) { SettingSwitch(s.buzz) }
    }
    IslamNote(t("Works without the internet", "ইন্টারনেট ছাড়াই চলে"))
}
