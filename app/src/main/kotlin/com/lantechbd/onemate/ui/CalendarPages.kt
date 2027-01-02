package com.lantechbd.onemate.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.CalSettings
import com.lantechbd.onemate.data.CalendarOnline
import com.lantechbd.onemate.data.CalendarStore
import com.lantechbd.onemate.engine.CalEvent
import com.lantechbd.onemate.engine.CalEvents
import com.lantechbd.onemate.engine.CalendarMath
import com.lantechbd.onemate.engine.EverydayMath
import com.lantechbd.onemate.engine.Holiday
import com.lantechbd.onemate.engine.Holidays
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

// ---------------------------------------------------------------------------------------------
// v0.1.451: the Events, Holidays, form, Date tools, settings and search parts of the calendar page
// ---------------------------------------------------------------------------------------------

private fun typeNames(): List<String> = listOf(t("Event", "ইভেন্ট"), t("Birthday", "জন্মদিন"), t("Bill", "বিল"), t("Task", "কাজ"), t("Note", "নোট"))
private fun groupNames(): List<String> = listOf(t("Muslim", "মুসলিম"), t("Hindu", "হিন্দু"), t("Christian", "খ্রিষ্টান"), t("Buddhist", "বৌদ্ধ"), t("Ethnic minorities", "ক্ষুদ্র নৃগোষ্ঠী"))

internal fun calTitle(e: CalEvent): String = e.title.ifBlank { typeNames()[e.type] }

/** The small line under an entry: the day (when given), the time, and how it repeats. */
internal fun calUnder(e: CalEvent, day: LocalDate?): String = listOfNotNull(
    day?.let { CalText.dayLine(it, calBn) },
    if (e.minute >= 0) CalText.time(e.minute, calBn) else null,
    when (e.repeat) {
        1 -> t("every day", "প্রতিদিন")
        2 -> t("every week", "প্রতি সপ্তাহে")
        3 -> t("every month", "প্রতি মাসে")
        4 -> t("every year", "প্রতি বছর")
        else -> null
    },
    if (e.note.isNotBlank()) e.note.lineSequence().first().take(60) else null,
).joinToString(" · ").ifEmpty { typeNames()[e.type] }

/** The small line under a holiday: what kind it is, for whom, and whether it depends on the moon. */
internal fun calHolidayKind(h: Holiday): String = listOfNotNull(
    when (h.kind) { 'P' -> t("Public holiday", "সাধারণ ছুটি"); 'E' -> t("Executive holiday", "নির্বাহী আদেশে ছুটি"); else -> t("Optional", "ঐচ্ছিক ছুটি") },
    if (h.group == 6) t("three hill districts only", "শুধু তিন পার্বত্য জেলা") else groupNames().getOrNull(h.group - 1),
    if (h.moon) t("by the moon", "চাঁদ অনুযায়ী") else null,
).joinToString(" · ")

/** A new entry with an id no other entry has. */
internal fun newCalEvent(day: LocalDate): CalEvent = calDefaults(CalEvent(id = System.currentTimeMillis(), day = day.toEpochDay()), 0)

/** What a new entry of a type starts with; the user can change every part. */
private fun calDefaults(e: CalEvent, type: Int): CalEvent = when (type) {
    1 -> e.copy(type = 1, minute = -1, repeat = 4, remind = 1440, colour = 5)
    2 -> e.copy(type = 2, minute = -1, repeat = 3, remind = 1440, colour = 2)
    3 -> e.copy(type = 3, minute = -1, repeat = 0, remind = 0, colour = 1)
    4 -> e.copy(type = 4, minute = -1, repeat = 0, remind = -1, colour = 4)
    // An event of today starts at the next full hour, so its reminder is still ahead
    else -> e.copy(type = 0, minute = if (e.day == LocalDate.now().toEpochDay()) minOf((java.time.LocalTime.now().hour + 1) * 60, 1380) else 600, repeat = 0, remind = 30, colour = 0)
}

@Composable
private fun ChipRow(names: List<String>, at: Int, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEachIndexed { i, name -> CalChip(name, i == at) { onPick(i) } }
    }
}

@Composable
private fun TickBox(on: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Box(Modifier.size(24.dp).calBox(RoundedCornerShape(8.dp)).background(if (on) AccentFill else Color.Transparent), contentAlignment = Alignment.Center) {
            if (on) SvgIcon(CalIcons.tick, 16.dp, AccentInk, 2.6f)
        }
    }
}

// ---------- Events ----------

/** The entries by nearness. [onTick] gets the entry and the day whose tick changes. */
@Composable
internal fun CalEventsPage(today: LocalDate, onEntry: (CalEvent) -> Unit, onTick: (Pair<CalEvent, LocalDate>) -> Unit) {
    var filter by remember { mutableStateOf(0) }
    val events = CalendarStore.events
    val shift = CalendarStore.shift
    ChipRow(listOf(t("All", "সব"), t("Events", "ইভেন্ট"), t("Birthdays", "জন্মদিন"), t("Bills", "বিল"), t("Tasks", "কাজ"), t("Notes", "নোট")), filter) { filter = it }
    val list = if (filter == 0) events else events.filter { it.type == filter - 1 }
    if (list.isEmpty()) {
        CalTxt(
            t("Nothing here yet. Tap + to add an event, a birthday, a bill, a task or a note.", "এখনও কিছু নেই। + চেপে ইভেন্ট, জন্মদিন, বিল, কাজ বা নোট যোগ করুন।"),
            14, CalInk.muted, modifier = Modifier.fillMaxWidth().padding(top = 30.dp), align = TextAlign.Center,
        )
        return
    }
    // The next day of every entry, and the unticked bills and tasks of the days before
    val ahead = remember(list, today, shift) { list.mapNotNull { e -> CalEvents.next(e, today, shift)?.let { e to it } }.sortedWith(compareBy({ it.second }, { it.first.minute })) }
    val late = remember(list, today, shift) {
        list.filter { it.ticks }.mapNotNull { e -> CalEvents.previous(e, today, shift)?.takeIf { it.toEpochDay() !in e.done }?.let { e to it } }.sortedByDescending { it.second }
    }
    val before = remember(list, today, shift) {
        list.filter { e -> e.repeat == 0 && e.day < today.toEpochDay() && (!e.ticks || e.day in e.done) }.map { it to it.first }.sortedByDescending { it.second }.take(50)
    }
    val month = YearMonth.from(today)
    val groups = listOf(
        t("NOT DONE", "বাকি আছে") to late,
        t("TODAY", "আজ") + " · " + CalText.num(today.dayOfMonth, calBn) + " " + CalText.month(today.monthValue, calBn).uppercase() to ahead.filter { it.second == today },
        t("THIS MONTH", "এই মাসে") to ahead.filter { it.second != today && YearMonth.from(it.second) == month },
        t("LATER", "পরে") to ahead.filter { YearMonth.from(it.second) > month },
        t("EARLIER", "আগের") to before,
    )
    groups.forEach { (name, part) ->
        if (part.isNotEmpty()) {
            CalHead(name)
            CalCard {
                part.forEachIndexed { i, (e, day) ->
                    if (i > 0) CalDivider()
                    val days = ChronoUnit.DAYS.between(today, day)
                    CalLine(CalIcons.type(e.type), CalInk.entry[e.colour], calTitle(e), calUnder(e, if (days == 0L) null else day), onClick = { onEntry(e) }) {
                        if (e.ticks) TickBox(day.toEpochDay() in e.done) { onTick(e to day) }
                        else if (days > 0L) CalTxt(CalText.away(days, calBn), 12, CalInk.accent, FontWeight.SemiBold, lines = 1)
                    }
                }
            }
        }
    }
}

// ---------- Holidays ----------

@Composable
internal fun CalHolidaysPage(today: LocalDate, onDay: (LocalDate) -> Unit) {
    val bn = calBn
    val all = CalendarStore.holidays
    val years = remember(all) { all.map { it.date.year }.distinct().sorted() }
    var year by remember { mutableStateOf(today.year) }
    var filter by remember { mutableStateOf(0) }
    val next = all.firstOrNull { it.national && !it.date.isBefore(today) }
    if (next != null) CalCard(Modifier.clip(RoundedCornerShape(18.dp)).clickable { onDay(next.date) }) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                CalTxt(t("Next holiday", "পরের ছুটি"), 12, CalInk.muted)
                CalTxt(if (bn) next.bn else next.en, 18, weight = FontWeight.SemiBold)
                CalTxt(CalText.dateLong(next.date, bn), 13, CalInk.muted)
            }
            val days = ChronoUnit.DAYS.between(today, next.date)
            if (days == 0L) CalTxt(t("Today", "আজ"), 20, CalInk.accent, FontWeight.SemiBold)
            else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CalTxt(CalText.num(days.toInt(), bn), 30, CalInk.accent, FontWeight.SemiBold)
                CalTxt(if (days == 1L) t("day left", "দিন বাকি") else t("days left", "দিন বাকি"), 12, CalInk.accent, FontWeight.SemiBold)
            }
        }
    }
    // More than one list: the year is picked first
    if (years.size > 1 || (years.size == 1 && years[0] != year)) ChipRow((years + today.year).distinct().sorted().map { CalText.num(it, bn) }, (years + today.year).distinct().sorted().indexOf(year)) {
        year = (years + today.year).distinct().sorted()[it]
    }
    val ofYear = all.filter { it.date.year == year }
    if (ofYear.isEmpty()) {
        CalCard {
            CalTxt(t("The holiday list of ", "ছুটির তালিকা এখনও আসেনি: ") + CalText.num(year, bn) + t(" is not here yet.", ""), 15, weight = FontWeight.SemiBold)
            CalTxt(t("Use Update in Calendar settings when the phone is online.", "ফোনে ইন্টারনেট থাকলে ক্যালেন্ডার সেটিংস থেকে আপডেট চাপুন।"), 13, CalInk.muted)
        }
        return
    }
    val public = ofYear.filter { it.kind == 'P' }
    val order = ofYear.filter { it.kind == 'E' }
    val optional = ofYear.filter { it.kind == 'O' }
    fun count(n: Int) = " " + CalText.num(n, bn)
    ChipRow(
        listOf(t("All", "সব") + count(public.size + order.size), t("Public", "সাধারণ") + count(public.size), t("Executive", "নির্বাহী") + count(order.size), t("Optional", "ঐচ্ছিক")),
        filter,
    ) { filter = it }
    val list = when (filter) { 1 -> public; 2 -> order; 3 -> optional; else -> ofYear.filter { it.kind != 'O' } }
    list.groupBy { it.date.monthValue }.toSortedMap().forEach { (m, part) ->
        CalHead(CalText.month(m, bn).uppercase())
        CalCard {
            part.forEachIndexed { i, h ->
                if (i > 0) CalDivider()
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onDay(h.date) }.padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CalTxt(CalText.num(h.date.dayOfMonth, bn), 20, if (h.national) CalInk.red else GColors.TextPrimary, FontWeight.SemiBold)
                        CalTxt(CalText.dayShort(h.date.dayOfWeek.value, bn), 11, CalInk.muted, FontWeight.SemiBold)
                    }
                    Column(Modifier.weight(1f)) {
                        CalTxt(if (bn) h.bn else h.en, 14, weight = FontWeight.SemiBold)
                        CalTxt(calHolidayKind(h), 12, CalInk.muted)
                    }
                    CalTxt(CalText.away(ChronoUnit.DAYS.between(today, h.date), bn), 11, CalInk.muted, FontWeight.SemiBold, lines = 1)
                }
            }
        }
    }
    CalTxt(
        t("Bangladesh government list. Dates that depend on the moon may change.", "বাংলাদেশ সরকারের তালিকা। চাঁদের ওপর নির্ভরশীল তারিখ বদলাতে পারে।"),
        12, CalInk.muted, modifier = Modifier.fillMaxWidth(), align = TextAlign.Center,
    )
}

// ---------- The form ----------

@Composable
internal fun CalEventForm(start: CalEvent, isNew: Boolean, onClose: () -> Unit, onDelete: () -> Unit, onSave: (CalEvent) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var e by remember { mutableStateOf(start) }
    var dateOpen by remember { mutableStateOf(false) }
    var timeOpen by remember { mutableStateOf(false) }
    var sure by remember { mutableStateOf(false) }

    // A new entry takes the usual choices of its type; an old one only changes its type
    ChipRow(typeNames(), e.type) { e = if (isNew) calDefaults(e, it) else e.copy(type = it) }
    Labelled(t("Title", "শিরোনাম")) { CalField(e.title, typeNames()[e.type]) { e = e.copy(title = it.take(120)) } }
    if (e.minute < 0) Labelled(t("Date", "তারিখ")) { CalValueBox(CalText.dateLong(e.first, bn), icon = CalIcons.calendar) { dateOpen = true } }
    else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Labelled(t("Date", "তারিখ"), Modifier.weight(1f)) { CalValueBox(CalText.dateBox(e.first, bn)) { dateOpen = true } }
        Labelled(t("Time", "সময়"), Modifier.weight(1f)) { CalValueBox(CalText.time(e.minute, bn)) { timeOpen = true } }
    }
    CalOtherDates(e.first)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
            // The reminder choices are different for a whole day, so the nearest one is taken
            e = if (e.minute < 0) e.copy(minute = 600, remind = if (e.remind in TIMED) e.remind else 1440) else e.copy(minute = -1, remind = if (e.remind in WHOLE) e.remind else 0)
        }.padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CalTxt(t("All day", "সারা দিন"), 14, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
        SettingSwitch(e.minute < 0)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Labelled(t("Repeat", "পুনরাবৃত্তি"), Modifier.weight(1f)) {
            CalPick(listOf(t("Never", "একবারই"), t("Every day", "প্রতিদিন"), t("Every week", "প্রতি সপ্তাহে"), t("Every month", "প্রতি মাসে"), t("Every year", "প্রতি বছর")), e.repeat) { e = e.copy(repeat = it) }
        }
        // A month or a year can be counted in any of the three calendars
        if (e.repeat >= 3) Labelled(t("Repeat by", "কোন তারিখে"), Modifier.weight(1f)) {
            CalPick(listOf(t("English date", "ইংরেজি তারিখ"), t("Bangla date", "বাংলা তারিখ"), t("Hijri date", "হিজরি তারিখ")), e.by) { e = e.copy(by = it) }
        } else Spacer(Modifier.weight(1f))
    }
    Labelled(t("Reminder", "রিমাইন্ডার")) {
        val codes = if (e.minute < 0) WHOLE else TIMED
        CalPick(codes.map { remindName(it, e.minute < 0) }, codes.indexOf(e.remind).coerceAtLeast(0), icon = CalIcons.bell) { e = e.copy(remind = codes[it]) }
    }
    Labelled(t("Colour", "রং")) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            CalInk.entry.forEachIndexed { i, c ->
                Box(Modifier.size(28.dp).clip(CircleShape).background(c).clickable { e = e.copy(colour = i) }, contentAlignment = Alignment.Center) {
                    if (i == e.colour) SvgIcon(CalIcons.tick, 15.dp, Color.White, 3f)
                }
            }
        }
    }
    Labelled(t("Note", "নোট")) { CalField(e.note, t("Write something if you like", "চাইলে কিছু লিখুন"), tall = true) { e = e.copy(note = it.take(2000)) } }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (isNew) PlainButton(t("Cancel", "বাতিল"), CalInk.accent, Modifier.weight(1f), onClose)
        else PlainButton(t("Delete", "মুছুন"), CalInk.red, Modifier.weight(1f)) { sure = true }
        CalButton(t("Save", "সংরক্ষণ"), Modifier.weight(1f), height = 46) {
            if (e.title.isBlank() && e.note.isBlank()) Toast.makeText(context, t("Write a title first.", "আগে একটা শিরোনাম লিখুন।"), Toast.LENGTH_SHORT).show()
            else onSave(e.copy(title = e.title.trim()))
        }
    }
    CalTxt(t("Saved in OneMate only, not in the phone calendar", "শুধু OneMate-এ থাকবে, ফোনের ক্যালেন্ডারে নয়"), 12, CalInk.muted, modifier = Modifier.fillMaxWidth(), align = TextAlign.Center)

    if (dateOpen) CalDateDialog(e.first, onClose = { dateOpen = false }) { dateOpen = false; e = e.copy(day = it.toEpochDay()) }
    if (timeOpen) CalTimeDialog(e.minute.coerceAtLeast(0), onClose = { timeOpen = false }) { timeOpen = false; e = e.copy(minute = it) }
    if (sure) CalDialog(onClose = { sure = false }) {
        CalTxt(t("Delete this?", "এটা মুছবেন?"), 17, weight = FontWeight.SemiBold)
        CalTxt(calTitle(start) + if (start.repeat > 0) " · " + t("all its repeats go too", "সব পুনরাবৃত্তিও মুছে যাবে") else "", 14, CalInk.muted)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CalButton(t("Keep", "থাক"), Modifier.weight(1f), height = 44) { sure = false }
            PlainButton(t("Delete", "মুছুন"), CalInk.red, Modifier.weight(1f)) { sure = false; onDelete() }
        }
    }
}

/** The reminder choices in minutes before (-1 none): for an entry with a time, and for a whole day. */
private val TIMED = listOf(-1, 0, 10, 30, 60, 1440)
private val WHOLE = listOf(-1, 0, 1440, 2880, 10080)

private fun remindName(code: Int, whole: Boolean): String {
    val at = if (whole) ", " + CalText.time(CalendarStore.settings.usual, calBn) else ""
    return when (code) {
        -1 -> t("No reminder", "রিমাইন্ডার নেই")
        0 -> if (whole) t("On the day", "সেই দিনই") + at else t("At the time", "ঠিক সময়ে")
        10 -> t("10 minutes before", "১০ মিনিট আগে")
        30 -> t("30 minutes before", "৩০ মিনিট আগে")
        60 -> t("1 hour before", "১ ঘণ্টা আগে")
        1440 -> t("1 day before", "১ দিন আগে") + at
        2880 -> t("2 days before", "২ দিন আগে") + at
        else -> t("1 week before", "১ সপ্তাহ আগে") + at
    }
}

@Composable
private fun Labelled(name: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CalTxt(name, 12, CalInk.muted, FontWeight.Medium, Modifier.padding(start = 2.dp), lines = 1)
        content()
    }
}

/** A white button with coloured words, beside the soft blue one. */
@Composable
private fun PlainButton(label: String, ink: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.height(46.dp).calBox(RoundedCornerShape(12.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        CalTxt(label, 15, ink, FontWeight.SemiBold, lines = 1)
    }
}

// ---------- Date tools ----------

@Composable
private fun ResultLine(name: String, value: String, ink: Color = GColors.TextPrimary) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CalTxt(name, 14, CalInk.muted)
        CalTxt(value, 14, ink, FontWeight.SemiBold, Modifier.weight(1f), TextAlign.End)
    }
}

/** Date converter and days between two dates; the two other tools open the Date page that is already in the app. */
@Composable
internal fun CalToolsPage(today: LocalDate, onTool: (String) -> Unit) {
    val bn = calBn
    val shift = CalendarStore.shift
    var from by remember { mutableStateOf(0) }
    var date by remember { mutableStateOf(today) }
    CalCard {
        CalTxt(t("Date converter", "তারিখ বদল"), 16, weight = FontWeight.SemiBold)
        ChipRow(listOf(t("English", "ইংরেজি"), t("Bangla", "বাংলা"), t("Hijri", "হিজরি")), from) { from = it }
        Spacer(Modifier.height(4.dp))
        // The chosen day, month (0 = first) and year in the chosen calendar; a day past the end of a month becomes its last day
        val hijri = CalendarMath.hijri(date, shift)
        val parts = when (from) {
            1 -> EverydayMath.bangla(date).let { Triple(it.day, it.month, it.year) }
            2 -> hijri?.let { Triple(it.day, it.month, it.year) }
            else -> Triple(date.dayOfMonth, date.monthValue - 1, date.year)
        } ?: Triple(1, 0, CalendarMath.HIJRI_FIRST_YEAR)
        fun length(m: Int, y: Int): Int = when (from) {
            1 -> EverydayMath.banglaMonthLength(m, y)
            2 -> CalendarMath.hijriMonthLength(m, y)
            else -> YearMonth.of(y, m + 1).lengthOfMonth()
        }
        fun set(d: Int, m: Int, y: Int) {
            val day = minOf(d, length(m, y))
            val made = when (from) {
                1 -> CalendarMath.fromBangla(day, m, y)
                2 -> CalendarMath.fromHijri(day, m, y, shift)
                else -> LocalDate.of(y, m + 1, day)
            }
            if (made != null) date = made
        }
        val years = when (from) {
            1 -> (CAL_FIRST_YEAR - 594)..(CAL_LAST_YEAR - 593)
            2 -> CalendarMath.HIJRI_FIRST_YEAR..CalendarMath.HIJRI_LAST_YEAR
            else -> CAL_FIRST_YEAR..CAL_LAST_YEAR
        }
        val monthNames = when (from) { 1 -> CalText.banglaMonths(bn); 2 -> CalText.hijriMonths(bn); else -> CalText.months(bn) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Labelled(t("Day", "দিন"), Modifier.weight(0.85f)) { CalPick((1..length(parts.second, parts.third)).map { CalText.num(it, bn) }, parts.first - 1) { set(it + 1, parts.second, parts.third) } }
            Labelled(t("Month", "মাস"), Modifier.weight(1.5f)) { CalPick(monthNames, parts.second) { set(parts.first, it, parts.third) } }
            Labelled(t("Year", "বছর"), Modifier.weight(1.05f)) { CalPick(years.map { CalText.num(it, bn) }, parts.third - years.first) { set(parts.first, parts.second, years.first + it) } }
        }
        Spacer(Modifier.height(6.dp))
        ResultLine(t("Day of the week", "বার"), CalText.dayName(date.dayOfWeek.value, bn))
        if (from != 0) ResultLine(t("English", "ইংরেজি"), CalText.dateOnly(date, bn), CalInk.accent)
        if (from != 1) ResultLine(t("Bangla", "বাংলা"), CalText.bangla(date), CalInk.green)
        if (from != 2) ResultLine(t("Hijri", "হিজরি"), CalText.hijri(date, shift, bn) ?: t("Before 1945 or after 2077", "১৯৪৫-এর আগে বা ২০৭৭-এর পরে"), CalInk.violet)
        CalendarStore.holidays.filter { it.date == date && it.national }.forEach { ResultLine(t("Holiday", "ছুটি"), if (bn) it.bn else it.en, CalInk.red) }
        CalTxt(t("The Hijri date can differ by a day with the moon sighting.", "চাঁদ দেখার কারণে হিজরি তারিখ এক দিন এদিক-ওদিক হতে পারে।"), 11, CalInk.muted)
    }

    var a by remember { mutableStateOf(today) }
    var b by remember { mutableStateOf(today.plusDays(30)) }
    // 0 closed, 1 the first date, 2 the second
    var picking by remember { mutableStateOf(0) }
    CalCard {
        CalTxt(t("Days between two dates", "দুই তারিখের মাঝের দিন"), 16, weight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Labelled(t("From", "শুরু"), Modifier.weight(1f)) { CalValueBox(CalText.dateBox(a, bn)) { picking = 1 } }
            Labelled(t("To", "শেষ"), Modifier.weight(1f)) { CalValueBox(CalText.dateBox(b, bn)) { picking = 2 } }
        }
        Spacer(Modifier.height(6.dp))
        val weekend = CalendarStore.settings.weekend
        val first = minOf(a, b)
        val last = maxOf(a, b)
        val (all, ends, work) = remember(first, last, weekend, CalendarStore.holidays) { Holidays.workingDays(first, last, CalendarStore.WEEKENDS[weekend], CalendarStore.holidays) }
        fun days(n: Int) = CalText.num(n, bn) + if (n == 1) t(" day", " দিন") else t(" days", " দিন")
        ResultLine(t("Total", "মোট"), days(all), CalInk.accent)
        ResultLine(t("Weeks", "সপ্তাহ"), CalText.num(all / 7, bn) + (if (all / 7 == 1) t(" week ", " সপ্তাহ ") else t(" weeks ", " সপ্তাহ ")) + days(all % 7))
        ResultLine(t("Weekend days", "সাপ্তাহিক ছুটি"), days(ends))
        ResultLine(t("Working days", "কর্মদিবস"), days(work), CalInk.green)
        CalTxt(t("The last day is not counted. Government holidays are left out.", "শেষের দিন ধরা হয়নি। সরকারি ছুটি বাদ দেওয়া হয়েছে।"), 11, CalInk.muted)
        val known = CalendarStore.holidays.map { it.date.year }.toSet()
        val missing = (first.year..last.year).filter { it !in known }
        if (missing.isNotEmpty()) CalTxt(
            t("No holiday list for ", "ছুটির তালিকা নেই: ") + (if (missing.size > 2) CalText.num(missing.first(), bn) + " – " + CalText.num(missing.last(), bn) else missing.joinToString(", ") { CalText.num(it, bn) }) +
                t(", so only weekends are left out there.", "। সেখানে শুধু সাপ্তাহিক ছুটি বাদ গেছে।"),
            11, CalInk.red,
        )
    }
    if (picking != 0) CalDateDialog(if (picking == 1) a else b, onClose = { picking = 0 }) { if (picking == 1) a = it else b = it; picking = 0 }

    CalCard {
        CalLine(CalIcons.plus, CalInk.accent, t("Add or take away days", "দিন যোগ বা বিয়োগ"), t("Which date comes after 90 days", "৯০ দিন পরে কোন তারিখ"), onClick = { onTool("date@1") }) { SvgIcon(CalIcons.right, 18.dp, CalInk.muted, 2f) }
        CalDivider()
        CalLine(CalIcons.age, CalInk.accent, t("Age", "বয়স"), t("Years, months and days", "বছর, মাস ও দিন"), onClick = { onTool("date@3") }) { SvgIcon(CalIcons.right, 18.dp, CalInk.muted, 2f) }
    }
}

// ---------- Settings ----------

@Composable
private fun SetLine(name: String, under: String = "", onClick: (() -> Unit)? = null, right: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            CalTxt(name, 14, weight = FontWeight.Medium)
            if (under.isNotEmpty()) CalTxt(under, 12, CalInk.muted)
        }
        right()
    }
}

@Composable
internal fun CalSettingsPage(onNotify: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val s = CalendarStore.settings
    fun set(value: CalSettings) = CalendarStore.saveSettings(context, value)
    var timeOpen by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }

    val saver = rememberLauncherForActivityResult(com.lantechbd.onemate.data.CreateAnyDocument()) { uri ->
        if (uri != null) {
            val ok = try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(CalEvents.encode(CalendarStore.events).toByteArray(Charsets.UTF_8)) } != null
            } catch (ex: Exception) { false }
            Toast.makeText(context, if (ok) t("File saved.", "ফাইল সেভ হয়েছে।") else t("Could not save the file.", "ফাইল সেভ করা যায়নি।"), Toast.LENGTH_LONG).show()
        }
    }
    val loader = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = try {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }?.takeIf { it.size < 10_000_000 }?.toString(Charsets.UTF_8)
            } catch (ex: Exception) { null }
            val list = text?.let { CalEvents.decode(it) }
            if (list == null) Toast.makeText(context, t("This is not a OneMate calendar file.", "এটি OneMate ক্যালেন্ডারের ফাইল নয়।"), Toast.LENGTH_LONG).show()
            else {
                // Nothing on the phone is removed: new entries are added, the same ones are replaced
                CalendarStore.saveEvents(context, CalEvents.merge(CalendarStore.events, list))
                Toast.makeText(context, t("Brought back: ", "ফিরিয়ে আনা হয়েছে: ") + CalText.num(list.size, calBn), Toast.LENGTH_LONG).show()
            }
        }
    }

    CalHead(t("VIEW", "দেখানো"))
    CalCard {
        val starts = listOf(0, 1, 6)
        SetLine(t("Week starts on", "সপ্তাহ শুরু")) {
            CalPick(listOf(CalText.dayName(7, bn), CalText.dayName(1, bn), CalText.dayName(6, bn)), starts.indexOf(s.weekStart).coerceAtLeast(0), plain = true) { set(s.copy(weekStart = starts[it])) }
        }
        CalDivider()
        SetLine(t("Weekend", "সাপ্তাহিক ছুটি"), t("Shown in red", "লাল রঙে দেখায়")) {
            CalPick(CalendarStore.WEEKENDS.map { days -> days.joinToString(", ") { CalText.dayShort(it, bn) } }, s.weekend, plain = true) { set(s.copy(weekend = it)) }
        }
        CalDivider()
        SetLine(t("Bangla date", "বাংলা তারিখ"), onClick = { set(s.copy(bangla = !s.bangla)) }) { SettingSwitch(s.bangla) }
        CalDivider()
        SetLine(t("Hijri date", "হিজরি তারিখ"), onClick = { set(s.copy(hijri = !s.hijri)) }) { SettingSwitch(s.hijri) }
        CalDivider()
        SetLine(t("Hijri adjustment", "হিজরি সমন্বয়"), t("To match the moon sighting", "চাঁদ দেখার সাথে মেলাতে")) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                CalButton("", icon = listOf("M6 12h12")) { set(s.copy(adjust = (s.adjust - 1).coerceAtLeast(-2))) }
                CalTxt((if (s.adjust > 0) "+" else if (s.adjust < 0) "−" else "") + CalText.num(Math.abs(s.adjust), bn), 15, weight = FontWeight.SemiBold, modifier = Modifier.width(24.dp), align = TextAlign.Center)
                CalButton("", icon = CalIcons.plus) { set(s.copy(adjust = (s.adjust + 1).coerceAtMost(2))) }
            }
        }
    }
    CalHead(t("HOLIDAYS", "ছুটি"))
    CalCard {
        SetLine(t("Government holidays", "সরকারি ছুটি"), onClick = { set(s.copy(holidays = !s.holidays)) }) { SettingSwitch(s.holidays) }
        CalDivider()
        SetLine(t("Optional holidays", "ঐচ্ছিক ছুটি"), t("Choose by religion", "ধর্ম অনুযায়ী বাছুন")) {
            CalPick(listOf(t("None", "কোনোটি নয়")) + groupNames() + t("All", "সব"), s.optional, plain = true) { set(s.copy(optional = it)) }
        }
        CalDivider()
        SetLine(t("Update from the internet", "ইন্টারনেট থেকে আপডেট"), t("Saved list is used when offline", "ইন্টারনেট না থাকলে সেভ করা তালিকা চলে"), onClick = {
            if (!asking) {
                asking = true
                CalendarOnline.refresh(context) { got ->
                    asking = false
                    Toast.makeText(
                        context, when (got) {
                            2 -> t("The list is updated.", "তালিকা আপডেট হয়েছে।")
                            1 -> t("Nothing newer yet. The saved list is used.", "নতুন কিছু নেই। সেভ করা তালিকাই চলবে।")
                            else -> t("Could not reach the internet. The saved list is used.", "ইন্টারনেট পাওয়া যায়নি। সেভ করা তালিকাই চলবে।")
                        }, Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }) { CalTxt(if (asking) t("Wait…", "অপেক্ষা…") else t("Update", "আপডেট"), 13, CalInk.accent, FontWeight.SemiBold) }
    }
    CalHead(t("REMINDERS", "রিমাইন্ডার"))
    CalCard {
        SetLine(t("Event reminders", "ইভেন্টের রিমাইন্ডার"), t("Can come a few minutes late", "কয়েক মিনিট দেরিতে আসতে পারে"), onClick = { set(s.copy(remindOn = !s.remindOn)); if (!s.remindOn) onNotify() }) { SettingSwitch(s.remindOn) }
        CalDivider()
        SetLine(t("Tell me a day before a holiday", "ছুটির আগের দিন জানাও"), onClick = { set(s.copy(holidayRemind = !s.holidayRemind)); if (!s.holidayRemind) onNotify() }) { SettingSwitch(s.holidayRemind) }
        CalDivider()
        SetLine(t("Usual reminder time", "রিমাইন্ডারের সময়"), t("For all-day events", "সারা দিনের ইভেন্টে"), onClick = { timeOpen = true }) {
            CalTxt(CalText.time(s.usual, bn), 13, CalInk.accent, FontWeight.SemiBold)
        }
    }
    CalHead(t("YOUR EVENTS", "আপনার ইভেন্ট"))
    CalCard {
        SetLine(t("Save a backup file", "ব্যাকআপ ফাইল সেভ করুন"), onClick = { saver.launch("OneMate-Calendar-" + LocalDate.now() + ".txt" to "text/plain") }) { SvgIcon(CalIcons.save, 20.dp, CalInk.accent, 1.9f) }
        CalDivider()
        SetLine(t("Bring back from a file", "ফাইল থেকে ফিরিয়ে আনুন"), onClick = { loader.launch(arrayOf("text/plain", "application/octet-stream")) }) { SvgIcon(CalIcons.load, 20.dp, CalInk.accent, 1.9f) }
    }
    if (timeOpen) CalTimeDialog(s.usual, onClose = { timeOpen = false }) { timeOpen = false; set(s.copy(usual = it)) }
}

// ---------- Search ----------

@Composable
internal fun CalSearch(query: String, today: LocalDate, onDay: (LocalDate) -> Unit, onEntry: (CalEvent) -> Unit) {
    val words = query.trim()
    if (words.isEmpty()) return
    val bn = calBn
    val events = CalendarStore.events.filter { it.title.contains(words, ignoreCase = true) || it.note.contains(words, ignoreCase = true) }.take(50)
    val days = CalendarStore.holidays.filter { it.en.contains(words, ignoreCase = true) || it.bn.contains(words, ignoreCase = true) }.take(50)
    if (events.isEmpty() && days.isEmpty()) CalTxt(t("Nothing found", "কিছু পাওয়া যায়নি"), 14, CalInk.muted, modifier = Modifier.fillMaxWidth().padding(top = 24.dp), align = TextAlign.Center)
    if (events.isNotEmpty()) CalCard {
        events.forEachIndexed { i, e ->
            if (i > 0) CalDivider()
            CalLine(CalIcons.type(e.type), CalInk.entry[e.colour], calTitle(e), calUnder(e, CalEvents.next(e, today, CalendarStore.shift) ?: e.first), onClick = { onEntry(e) })
        }
    }
    if (days.isNotEmpty()) CalCard {
        days.forEachIndexed { i, h ->
            if (i > 0) CalDivider()
            CalLine(if (h.moon) CalIcons.moon else CalIcons.flag, CalInk.red, if (bn) h.bn else h.en, CalText.dateLong(h.date, bn) + " · " + calHolidayKind(h), onClick = { onDay(h.date) })
        }
    }
}
