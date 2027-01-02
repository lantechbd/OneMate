package com.lantechbd.onemate.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.CalendarStore
import com.lantechbd.onemate.data.KhataAlerts
import com.lantechbd.onemate.engine.CalEvent
import com.lantechbd.onemate.engine.CalEvents
import com.lantechbd.onemate.engine.CalendarMath
import com.lantechbd.onemate.engine.EverydayMath
import com.lantechbd.onemate.engine.Holiday
import com.lantechbd.onemate.engine.Holidays
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** The Everyday tiles that open the calendar page. */
internal val CALENDAR_KEYS = setOf("ev_calendar", "ev_bangla", "ev_hijri", "ev_holidays")

/** Where the calendar comes back to after another tool was opened from its Date tools page. */
internal object CalendarReturn { var sub = "" }

/**
 * v0.1.451 (samples OneMate-Calendar-1 to 8): the calendar page with the tabs Month, Year, Events and Holidays, and from
 * the three-dot menu Go to a date, Date tools and Calendar settings. The entries live in OneMate only; the calendar of the
 * phone is not used and no calendar permission is asked for.
 */
@Composable
internal fun CalendarScreen(start: String, onBack: () -> Unit, onTool: (String) -> Unit) {
    val context = LocalContext.current
    remember { CalendarStore.ensure(context); true }
    val page = rememberChromePage()
    // This page has no result picture; an older one from another tool is cleared
    ReportResult(null)

    var today by remember { mutableStateOf(LocalDate.now()) }
    // The day changes at midnight while the page is open
    LaunchedEffect(today) {
        val now = LocalDateTime.now()
        delay(ChronoUnit.MILLIS.between(now, now.toLocalDate().plusDays(1).atStartOfDay()).coerceAtLeast(0L) + 500L)
        today = LocalDate.now()
    }
    // v0.1.455: a shortcut can open a tab or the date tools
    val asked = remember { ToolPick.take().orEmpty() }
    var tab by remember { mutableStateOf(if (start == "ev_holidays") 3 else when (asked) { "year" -> 1; "events" -> 2; else -> 0 }) }
    // v0.1.454: the month page can count in English, Bangla or Hijri months; the old Bangla and Hijri tiles open at theirs
    var kind by remember { mutableStateOf(when (start) { "ev_bangla" -> 1; "ev_hijri" -> 2; else -> 0 }) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var picked by remember { mutableStateOf(LocalDate.now()) }
    // "" the tabs, "form" a new or opened entry, "tools", "settings"
    var sub by remember { mutableStateOf(CalendarReturn.sub.also { CalendarReturn.sub = "" }.ifEmpty { if (asked == "tools") asked else "" }) }
    PagePart(if (sub.isNotEmpty()) sub else when (tab) { 1 -> "year"; 2 -> "events"; 3 -> "holidays"; else -> when (kind) { 1 -> "bangla"; 2 -> "hijri"; else -> "" } })
    var draft by remember { mutableStateOf<CalEvent?>(null) }
    var goTo by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    // The header forgets the page language when it leaves the screen; it is put back when a part of this page opens or closes
    var lang by remember { mutableStateOf<Boolean?>(null) }
    fun show(part: String) { lang = UiSettings.pageLang; sub = part }
    LaunchedEffect(sub) { lang?.let { UiSettings.pageLang = it } }
    DisposableEffect(Unit) { onDispose { UiSettings.pageLang = null } }

    val notifyAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Toast.makeText(context, t("Notifications are off for OneMate, so reminders cannot be shown.", "OneMate-এর নোটিফিকেশন বন্ধ, তাই রিমাইন্ডার দেখানো যাবে না।"), Toast.LENGTH_LONG).show()
    }
    fun askNotify() {
        if (android.os.Build.VERSION.SDK_INT >= 33 && !KhataAlerts.allowed(context)) notifyAsk.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
    fun openDay(day: LocalDate) { picked = day; month = YearMonth.from(day).kept(); tab = 0; search = false; query = "" }
    fun newEntry(day: LocalDate) { draft = newCalEvent(day); show("form") }
    fun openEntry(e: CalEvent) { draft = e; show("form") }

    BackHandler(enabled = sub.isNotEmpty() || search) {
        if (sub.isNotEmpty()) show("") else { search = false; query = "" }
    }

    val pages: (() -> Unit)? = if (WhiteLook.on) ({ PageChooser.show() }) else null
    val title = when (sub) {
        "form" -> if (CalendarStore.events.any { it.id == draft?.id }) t("Edit event", "ইভেন্ট বদলান") else t("New event", "নতুন ইভেন্ট")
        "tools" -> t("Date tools", "তারিখের টুল")
        "settings" -> t("Calendar settings", "ক্যালেন্ডার সেটিংস")
        else -> t("Calendar", "ক্যালেন্ডার")
    }
    ChromePageHost(page, title, rootModifier = Modifier.imePadding().mouseRoom(), header = { onExport ->
        if (sub == "form" || sub == "settings") CalSubHeader(title) { show("") }
        else ToolHeader(
            title, if (sub.isEmpty()) onBack else ({ show("") }), null, onSearch = if (sub.isEmpty()) ({ search = !search; query = "" }) else null,
            onExport = onExport, onPages = pages, menu = true,
            more = listOf(
                HeaderAction(t("Go to a date", "নির্দিষ্ট তারিখে যান"), CalIcons.goTo) { goTo = true },
                HeaderAction(t("Date tools", "তারিখের টুল"), CalIcons.swap) { show("tools") },
                HeaderAction(t("Calendar settings", "ক্যালেন্ডার সেটিংস"), CalIcons.sliders) { show("settings") },
            ),
        )
    }) {
        if (sub.isEmpty()) {
            if (search) CalField(query, t("Search events and holidays", "ইভেন্ট ও ছুটি খুঁজুন")) { query = it.take(60) }
            else CalTabs(listOf(t("Month", "মাস"), t("Year", "বছর"), t("Events", "ইভেন্ট"), t("Holidays", "ছুটি")), tab) { tab = it }
        }
        // Every part starts at its top
        key(sub, tab, search) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize().chromeScroll(page).padding(top = 4.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when {
                        sub == "form" -> draft?.let { d ->
                            CalEventForm(d, isNew = CalendarStore.events.none { it.id == d.id }, onClose = { show("") }, onDelete = {
                                val old = CalendarStore.events.firstOrNull { it.id == d.id }
                                CalendarStore.saveEvents(context, CalendarStore.events.filter { it.id != d.id }); show("")
                                // v0.1.455: for some seconds it can be brought back
                                if (old != null) Undo.say(t("The event was deleted", "ইভেন্ট মুছে গেছে")) { CalendarStore.saveEvents(context, CalendarStore.events.filter { it.id != old.id } + old) }
                            }) { e ->
                                CalendarStore.saveEvents(context, CalendarStore.events.filter { it.id != e.id } + e)
                                show("")
                                if (e.remind >= 0) askNotify()
                            }
                        }
                        sub == "tools" -> CalToolsPage(today) { target -> CalendarReturn.sub = "tools"; onTool(target) }
                        sub == "settings" -> CalSettingsPage { askNotify() }
                        search -> CalSearch(query, today, onDay = { openDay(it) }, onEntry = { openEntry(it) })
                        tab == 1 -> CalYear(month.year, today, onYear = { month = YearMonth.of(it, month.monthValue).kept() }) { m -> month = YearMonth.of(month.year, m); tab = 0 }
                        tab == 2 -> CalEventsPage(today, onEntry = { openEntry(it) }) { CalendarStore.toggleDone(context, it.first.id, it.second.toEpochDay()) }
                        tab == 3 -> CalHolidaysPage(today) { openDay(it) }
                        else -> CalMonth(kind, { kind = it }, month, picked, today, onMonth = { month = it.kept() }, onPick = { picked = it }, onGoTo = { goTo = true }, onEntry = { openEntry(it) }, onNew = { newEntry(it) })
                    }
                    if (sub.isEmpty() && !search && tab == 2) Spacer(Modifier.height(64.dp))
                }
                if (sub.isEmpty() && !search && tab == 2) {
                    val shape = RoundedCornerShape(18.dp)
                    Box(
                        Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 8.dp).size(54.dp).then(if (WhiteLook.on) Modifier.whiteLift(shape) else Modifier)
                            .clip(shape).background(AccentFill).clickable { newEntry(today) },
                        contentAlignment = Alignment.Center,
                    ) { SvgIcon(CalIcons.plus, 26.dp, AccentInk, 2.4f) }
                }
            }
        }
    }
    if (goTo) CalDateDialog(picked, onClose = { goTo = false }) { day -> goTo = false; if (sub.isNotEmpty()) show(""); openDay(day) }
}

/** The header of the form and of the settings: only the back arrow and the name. */
@Composable
private fun CalSubHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolArrowButton("M15 6l-6 6 6 6", GColors.TextPrimary, Color.Transparent, true, onBack)
        CalTxt(title, 20, weight = FontWeight.Bold, lines = 1)
    }
}

/** The four tabs: the open one in the accent colour with a line under it. */
@Composable
private fun CalTabs(names: List<String>, at: Int, onPick: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            names.forEachIndexed { i, name ->
                val on = i == at
                Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { onPick(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    CalTxt(name, 14, if (on) CalInk.accent else CalInk.muted, if (on) FontWeight.SemiBold else FontWeight.Medium, Modifier.padding(vertical = 9.dp), lines = 1)
                    Box(Modifier.fillMaxWidth().height(2.5.dp).background(if (on) CalInk.accent else Color.Transparent))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(if (WhiteLook.on) Color(0xFFE3E5E9) else CalInk.line))
    }
}

/** The holidays the user wants to see: the national ones, and the optional ones of the chosen group. */
internal fun calShownHolidays(): List<Holiday> {
    val s = CalendarStore.settings
    return CalendarStore.holidays.filter { h -> if (h.kind == 'O') s.optional == 6 || (s.optional != 0 && h.group == s.optional) else s.holidays }
}

/** The days on which the country is off, for the red numbers. */
internal fun calOffDays(): Set<LocalDate> = if (CalendarStore.settings.holidays) CalendarStore.holidays.filter { it.national }.map { it.date }.toSet() else emptySet()

/** The Bangla and the Hijri date of a day, as far as they are switched on. */
@Composable
internal fun CalOtherDates(day: LocalDate, stacked: Boolean = false) {
    val s = CalendarStore.settings
    val bangla = if (s.bangla) CalText.bangla(day) else null
    val hijri = if (s.hijri) CalText.hijri(day, CalendarStore.shift, calBn) else null
    val parts: @Composable () -> Unit = {
        if (bangla != null) CalTxt(bangla, 13, CalInk.green, FontWeight.SemiBold, lines = 1)
        if (hijri != null) CalTxt(hijri, 13, CalInk.violet, FontWeight.SemiBold, lines = 1)
    }
    if (stacked) Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { parts() }
    else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { parts() }
}

/** "পৌষ – মাঘ ১৪৩৩": the months of another calendar that meet the shown month. */
private fun span(a: String, yearA: String, b: String, yearB: String): String =
    if (a == b && yearA == yearB) "$a $yearA" else if (yearA == yearB) "$a – $b $yearA" else "$a $yearA – $b $yearB"

// ---- v0.1.454 (samples C1 to C3): the three ways to count a month: 0 English, 1 Bangla, 2 Hijri ----

/** The day number of [d] in its month. */
private fun dayIn(kind: Int, d: LocalDate, shift: Int): Int? = when (kind) { 1 -> EverydayMath.bangla(d).day; 2 -> CalendarMath.hijri(d, shift)?.day; else -> d.dayOfMonth }

/** The first day of the month that holds [d]; null when the Hijri table ends. */
private fun monthStart(kind: Int, d: LocalDate, shift: Int): LocalDate? = dayIn(kind, d, shift)?.let { d.minusDays(it - 1L) }

/** All days of the month that begins on [first]. */
private fun monthDays(kind: Int, first: LocalDate, shift: Int): List<LocalDate> {
    val out = ArrayList<LocalDate>()
    var d = first
    while (out.size < 32) { val n = dayIn(kind, d, shift); if (out.isNotEmpty() && (n == null || n == 1)) break; out.add(d); d = d.plusDays(1) }
    return out
}

private fun inkOf(kind: Int): Color = when (kind) { 1 -> CalInk.green; 2 -> CalInk.violet; else -> CalInk.accent }

/** A day written in one of the calendars, without the day of the week. */
private fun dateIn(kind: Int, d: LocalDate, shift: Int, bn: Boolean): String? = when (kind) {
    1 -> EverydayMath.bangla(d).let { CalText.num(it.day, bn) + " " + CalText.banglaMonths(bn)[it.month] + " " + CalText.num(it.year, bn) }
    2 -> CalText.hijri(d, shift, bn)
    else -> CalText.dateOnly(d, bn)
}

/** The months of a calendar between two days. */
private fun spanIn(kind: Int, from: LocalDate, to: LocalDate, shift: Int, bn: Boolean): String? = when (kind) {
    1 -> { val a = EverydayMath.bangla(from); val b = EverydayMath.bangla(to); span(CalText.banglaMonths(bn)[a.month], CalText.num(a.year, bn), CalText.banglaMonths(bn)[b.month], CalText.num(b.year, bn)) }
    2 -> { val a = CalendarMath.hijri(from, shift); val b = CalendarMath.hijri(to, shift); if (a == null || b == null) null else span(CalText.hijriMonths(bn)[a.month], CalText.num(a.year, bn), CalText.hijriMonths(bn)[b.month], CalText.num(b.year, bn)) }
    else -> span(CalText.month(from.monthValue, bn), CalText.num(from.year, bn), CalText.month(to.monthValue, bn), CalText.num(to.year, bn))
}

/** The other two calendars, as far as they are switched on in the settings. */
private fun others(kind: Int): List<Int> = listOf(0, 1, 2).filter { it != kind && (it == 0 || (it == 1 && CalendarStore.settings.bangla) || (it == 2 && CalendarStore.settings.hijri)) }

@Composable
private fun CalMonth(
    kind: Int, onKind: (Int) -> Unit, month: YearMonth, picked: LocalDate, today: LocalDate, onMonth: (YearMonth) -> Unit, onPick: (LocalDate) -> Unit, onGoTo: () -> Unit,
    onEntry: (CalEvent) -> Unit, onNew: (LocalDate) -> Unit,
) {
    val bn = calBn
    val s = CalendarStore.settings
    val shift = CalendarStore.shift
    val events = CalendarStore.events
    val weekend = CalendarStore.WEEKENDS[s.weekend]
    // The first day of the shown Bangla or Hijri month; the English one comes from [month], which the year page sets too
    var start by remember(kind, shift) { mutableStateOf(monthStart(kind, picked, shift) ?: picked.withDayOfMonth(1)) }
    val first = if (kind == 0) month.atDay(1) else start
    val days = remember(kind, first, shift) { monthDays(kind, first, shift) }
    // The holidays of the shown days; a year without an official list shows only those that never change their date
    val fixed = remember(days, CalendarStore.holidays, s.holidays) {
        if (!s.holidays) emptyList() else days.map { it.year }.distinct().filter { y -> CalendarStore.holidays.none { it.date.year == y } }.flatMap { Holidays.fixed(it) }
    }
    val off = remember(fixed, CalendarStore.holidays, s.holidays) { calOffDays() + fixed.map { it.date } }
    val shown = remember(fixed, CalendarStore.holidays, s.holidays, s.optional) { calShownHolidays() + fixed }
    // A day chosen elsewhere (Today, Go to a date, the lists) brings its month with it
    LaunchedEffect(picked) { if (kind != 0 && picked !in days) monthStart(kind, picked, shift)?.let { start = it } }
    fun turn(by: Int) {
        if (kind == 0) { onMonth(month.plusMonths(by.toLong())); return }
        val next = monthStart(kind, if (by > 0) days.last().plusDays(1) else first.minusDays(1), shift) ?: return
        if (next.year in CAL_FIRST_YEAR..CAL_LAST_YEAR) start = next
    }
    // What is on each day of the month: the colour numbers of its entries, 3 (red) for a holiday
    val marks = remember(days, events, shown, shift) {
        days.associateWith { day -> ((if (shown.any { it.date == day }) listOf(3) else emptyList()) + events.filter { CalEvents.occurs(it, day, shift) }.map { it.colour }).take(3) }
    }

    KSegment(listOf(t("English", "ইংরেজি"), t("Bangla", "বাংলা"), t("Hijri", "হিজরি")), kind, onPick = onKind)

    CalCard {
        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Tx(CalText.dayName(today.dayOfWeek.value, bn) + ", " + (dateIn(kind, today, shift, bn) ?: CalText.dateOnly(today, bn)), 18.0, 600, lines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { others(kind).forEach { k -> dateIn(k, today, shift, bn)?.let { Tx(it, 13.0, 600, inkOf(k), lines = 1) } } }
            }
            CalButton(t("Today", "আজ")) { onMonth(YearMonth.from(today)); monthStart(kind, today, shift)?.let { start = it }; onPick(today) }
        }
    }

    CalCard(
        // A swipe to the side turns the month
        Modifier.pointerInput(kind, first) {
            var total = 0f
            val limit = 56.dp.toPx()
            detectHorizontalDragGestures(
                onDragStart = { total = 0f },
                onDragEnd = { if (total < -limit) turn(1) else if (total > limit) turn(-1) },
                onHorizontalDrag = { _, dx -> total += dx },
            )
        },
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CalButton("", icon = CalIcons.left) { turn(-1) }
            Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable(onClick = onGoTo), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Tx(spanIn(kind, first, first, shift, bn) ?: "", 16.0, 600, lines = 1)
                    SvgIcon(CalIcons.down, 15.dp, GColors.TextPrimary, 2.2f)
                }
                val spans = others(kind).mapNotNull { k -> spanIn(k, days.first(), days.last(), shift, bn)?.let { it to inkOf(k) } }
                // The two names of an English month fit beside each other; with the long English names they stand in two lines
                if (kind == 0 && bn) Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) { spans.forEach { (x, c) -> Tx(x, 11.0, 600, c, lines = 1) } }
                else spans.forEach { (x, c) -> Tx(x, 11.0, 600, c, Modifier.padding(top = 2.dp), lines = 1) }
            }
            CalButton("", icon = CalIcons.right) { turn(1) }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            weekOrder(s.weekStart).forEach { d -> CalTxt(CalText.dayShort(d, bn), 11, if (d in weekend) CalInk.red else CalInk.muted, FontWeight.SemiBold, Modifier.weight(1f), TextAlign.Center, 1) }
        }
        Spacer(Modifier.height(4.dp))
        val lead = (days.first().dayOfWeek.value % 7 - s.weekStart + 7) % 7
        (List<LocalDate?>(lead) { null } + days).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day -> CalDay(kind, day, day == today, day == picked, day != null && (day.dayOfWeek.value in weekend || day in off), marks[day].orEmpty(), Modifier.weight(1f)) { if (day != null) onPick(day) } }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

    // The chosen day: its dates, holidays and entries
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalTxt(CalText.dateLong(picked, bn), 15, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f), lines = 2)
            CalTxt(CalText.away(ChronoUnit.DAYS.between(today, picked), bn), 12, CalInk.muted, FontWeight.SemiBold, lines = 1)
        }
        Spacer(Modifier.height(3.dp))
        CalOtherDates(picked)
        Spacer(Modifier.height(4.dp))
        shown.filter { it.date == picked }.forEach { h ->
            CalLine(if (h.moon) CalIcons.moon else CalIcons.flag, CalInk.red, if (bn) h.bn else h.en, calHolidayKind(h))
            CalDivider()
        }
        events.filter { CalEvents.occurs(it, picked, shift) }.sortedBy { it.minute }.forEach { e ->
            CalLine(CalIcons.type(e.type), CalInk.entry[e.colour], calTitle(e), calUnder(e, null), onClick = { onEntry(e) })
            CalDivider()
        }
        CalLine(CalIcons.note, CalInk.accent, t("Add a note or event", "নোট বা ইভেন্ট যোগ করুন"), t("For this day", "এই দিনের জন্য"), onClick = { onNew(picked) }) {
            SvgIcon(CalIcons.plus, 20.dp, CalInk.accent, 2.3f)
        }
    }
}

/** One day: the big number of the chosen calendar, under it the small ones of the other two, then the dots. */
@Composable
private fun CalDay(kind: Int, day: LocalDate?, today: Boolean, picked: Boolean, red: Boolean, marks: List<Int>, modifier: Modifier, onClick: () -> Unit) {
    val shift = CalendarStore.shift
    Column(
        modifier.height(50.dp).clip(RoundedCornerShape(12.dp)).background(if (today) CalInk.today else if (picked && day != null) CalInk.picked else Color.Transparent)
            .then(if (day != null) Modifier.clickable(onClick = onClick) else Modifier).padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (day == null) return@Column
        CalTxt(CalText.num(dayIn(kind, day, shift) ?: 0, calBn), 17, if (today) CalInk.onToday else if (red) CalInk.red else GColors.TextPrimary, FontWeight.SemiBold, lines = 1)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            others(kind).forEach { k ->
                // Each small number keeps the digits of its own calendar, so they are told apart without the colour too
                dayIn(k, day, shift)?.let { n -> CalTxt(when (k) { 0 -> n.toString(); 1 -> CalText.bnDigits(n); else -> CalText.arDigits(n) }, 10, if (today) CalInk.onToday else inkOf(k), FontWeight.Medium, lines = 1) }
            }
        }
        Row(Modifier.padding(top = 1.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            marks.forEach { c -> Box(Modifier.size(4.5.dp).clip(CircleShape).background(if (today) CalInk.onToday else CalInk.entry[c])) }
        }
    }
}

/** The twelve months of a year on one page; a tap opens the month. */
@Composable
private fun CalYear(year: Int, today: LocalDate, onYear: (Int) -> Unit, onMonth: (Int) -> Unit) {
    val bn = calBn
    val s = CalendarStore.settings
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        CalButton("", icon = CalIcons.left) { onYear((year - 1).coerceAtLeast(CAL_FIRST_YEAR)) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            CalTxt(CalText.num(year, bn), 18, weight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val first = LocalDate.of(year, 1, 1)
                val last = LocalDate.of(year, 12, 31)
                if (s.bangla) CalTxt(CalText.bnDigits(EverydayMath.bangla(first).year) + " – " + CalText.bnDigits(EverydayMath.bangla(last).year), 12, CalInk.green, FontWeight.SemiBold)
                val a = CalendarMath.hijri(first, CalendarStore.shift)
                val b = CalendarMath.hijri(last, CalendarStore.shift)
                if (s.hijri && a != null && b != null) CalTxt(CalText.num(a.year, bn) + " – " + CalText.num(b.year, bn), 12, CalInk.violet, FontWeight.SemiBold)
            }
        }
        CalButton("", icon = CalIcons.right) { onYear((year + 1).coerceAtMost(CAL_LAST_YEAR)) }
    }
    val off = remember(CalendarStore.holidays, s.holidays) { calOffDays() }
    val measurer = rememberTextMeasurer(cacheSize = 64)
    (1..12).chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { m -> CalMini(YearMonth.of(year, m), today, off, measurer, Modifier.weight(1f)) { onMonth(m) } }
        }
    }
    Row(Modifier.padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(Modifier.size(13.dp).clip(RoundedCornerShape(4.dp)).background(CalInk.today))
        CalTxt(t("Today", "আজ"), 12, CalInk.muted)
        Spacer(Modifier.size(4.dp))
        Box(Modifier.size(13.dp).clip(RoundedCornerShape(4.dp)).background(CalInk.holiday))
        CalTxt(t("Holiday", "ছুটি"), 12, CalInk.muted)
        Spacer(Modifier.size(4.dp))
        CalTxt(t("Tap a month to open it", "মাসে চাপলে খুলবে"), 12, CalInk.muted)
    }
}

/** One small month, drawn as one picture so the year opens at once. */
@Composable
private fun CalMini(month: YearMonth, today: LocalDate, off: Set<LocalDate>, measurer: TextMeasurer, modifier: Modifier, onClick: () -> Unit) {
    val bn = calBn
    val s = CalendarStore.settings
    val weekend = CalendarStore.WEEKENDS[s.weekend]
    // The letters keep their size when the phone uses large text, or they would run into each other
    val style = TextStyle(fontSize = with(LocalDensity.current) { 9.dp.toSp() }, fontWeight = FontWeight.Medium, fontFamily = InterFamily)
    val ink = GColors.TextPrimary
    val muted = CalInk.muted
    val red = CalInk.red
    val todayBox = CalInk.today
    val onToday = CalInk.onToday
    val holidayBox = CalInk.holiday
    Column(modifier.calBox(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 8.dp)) {
        CalTxt(CalText.month(month.monthValue, bn), 13, if (month == YearMonth.from(today)) CalInk.accent else ink, FontWeight.SemiBold, Modifier.padding(start = 3.dp, bottom = 3.dp), lines = 1)
        Canvas(Modifier.fillMaxWidth().height(105.dp)) {
            val w = size.width / 7f
            val h = size.height / 7f
            fun word(text: String, col: Int, row: Int, color: Color) {
                val laid = measurer.measure(text, style)
                drawText(laid, color = color, topLeft = Offset(col * w + (w - laid.size.width) / 2f, row * h + (h - laid.size.height) / 2f))
            }
            weekOrder(s.weekStart).forEachIndexed { i, d -> word(CalText.dayTiny(d, bn), i, 0, if (d in weekend) red else muted) }
            monthCells(month, s.weekStart).forEachIndexed { i, day ->
                if (day != null) {
                    val col = i % 7
                    val row = i / 7 + 1
                    if (day == today || day in off) drawRoundRect(
                        if (day == today) todayBox else holidayBox, Offset(col * w + 0.5f, row * h + 1f), Size(w - 1f, h - 2f), CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                    )
                    word(CalText.num(day.dayOfMonth, bn), col, row, if (day == today) onToday else if (day in off || day.dayOfWeek.value in weekend) red else ink)
                }
            }
        }
    }
}
