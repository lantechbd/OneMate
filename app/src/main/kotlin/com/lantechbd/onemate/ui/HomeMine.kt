package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.CalendarStore
import com.lantechbd.onemate.data.CashStore
import com.lantechbd.onemate.data.ClockStore
import com.lantechbd.onemate.data.IslamStore
import com.lantechbd.onemate.data.PrayerAlerts
import com.lantechbd.onemate.data.TorchControl
import com.lantechbd.onemate.engine.CashBill
import com.lantechbd.onemate.engine.CashMath
import com.lantechbd.onemate.engine.ClockAlarm
import com.lantechbd.onemate.engine.ClockMath
import com.lantechbd.onemate.engine.ShortcutList
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay

/*
 * v0.1.455 (approved samples A2, A3 and B3): the tab "Mine" of the EVERYDAY block. "On now" comes and goes by itself: the alarms, timers
 * and the stopwatch of OneMate, its torch, its prayer reminders and the bills of the Cashbook that wait to be paid. Under it stand the
 * shortcuts and the favorites of the user.
 */

/** True once the stores behind "On now" are read. They are read a moment after the page is shown, so Home itself opens at once. */
@Composable
internal fun rememberLiveReady(): Boolean {
    val context = LocalContext.current
    var ready by remember { mutableStateOf(liveRead) }
    LaunchedEffect(Unit) {
        if (!liveRead) {
            delay(320)
            ClockStore.ensure(context)
            CalendarStore.ensure(context)
            IslamStore.ensure(context)
            delay(30)
            TorchControl.ensure(context)
            CashStore.ensure(context)
            liveRead = true
        }
        ready = true
    }
    return ready
}

private var liveRead = false

/** The bills that are late or fall due within a week, the earliest first: the bill and the month it is for. */
private fun dueBills(today: LocalDate): List<Pair<CashBill, Int>> = CashStore.data.books.flatMap { b ->
    b.bills.filter { !it.income }.flatMap { x -> CashMath.unpaid(x, today).map { x to it } }
}.filter { (x, m) -> !CashMath.due(x, m).isAfter(today.plusDays(7)) }.sortedBy { (x, m) -> CashMath.due(x, m) }

private fun alarmsOn(): List<ClockAlarm> = ClockStore.alarms.filter { it.on }
private fun prayerOn(): Boolean = IslamStore.settings.let { it.ready && it.bells != 0 }

/** How many things are on now. */
internal fun liveCount(): Int = alarmsOn().size + ClockStore.timers.count { it.end > 0L } + (if (ClockStore.watch.start > 0L) 1 else 0) + (if (TorchControl.on) 1 else 0) +
    (if (prayerOn()) 1 else 0) + dueBills(LocalDate.now()).size

/** A day in few words: nothing for today and tomorrow when the time says it, else the name of the day. */
private fun dayWord(at: ZonedDateTime, now: ZonedDateTime, bn: Boolean): String =
    if (ChronoUnit.DAYS.between(now.toLocalDate(), at.toLocalDate()) <= 1L && ChronoUnit.HOURS.between(now, at) < 24L) "" else CalText.dayName(at.dayOfWeek.value, bn) + ", "

@Composable
internal fun MineTab(ready: Boolean, onPick: (String) -> Unit) {
    val bn = UiSettings.bangla
    EveryBox(gap = 16) {
        OnNow(ready, bn, onPick)
        MyShortcuts(bn, onPick)
        MyFavorites(bn, onPick)
    }
}

// ---- on now ----

/** One line: the icon of its tool, what it is, its time or state, and the switch or button that ends it. A tap on the line opens the tool. */
@Composable
private fun LiveRow(place: Place, title: String, value: String, onOpen: () -> Unit, end: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onOpen).padding(start = 10.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TileBox(place, 42, 13, 22)
        Column(Modifier.weight(1f)) {
            Tx(title, 11.5, 500, Kc.muted, line = 16.0, lines = 1)
            Tx(value, 15.0, 600, line = 21.0, lines = 1, steady = true)
        }
        end()
    }
}

/** The soft word at the end of a line that ends something. */
@Composable
private fun LiveWord(word: String, onClick: () -> Unit) {
    Box(Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(Kc.blueBg).clickable(onClick = onClick).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) { Tx(word, 12.5, 600, Kc.blueInk, lines = 1) }
}

@Composable
private fun LiveSwitch(onOff: () -> Unit) { Box(Modifier.clip(RoundedCornerShape(13.dp)).clickable(onClick = onOff)) { SettingSwitch(true) } }

private fun placeOf(tile: String): Place = tilePlace(EVERY_TILES.first { it.id == tile })
private val BILL = Place("", "", "", icon = listOf("M6 3h12v18l-2-1.5-2 1.5-2-1.5-2 1.5-2-1.5L6 21z", "M9.5 8h5M9.5 12h5"), ink = Places.GREEN)

@Composable
private fun OnNow(ready: Boolean, bn: Boolean, onPick: (String) -> Unit) {
    val context = LocalContext.current
    val n = if (ready) liveCount() else 0
    EveryPart(tApp("On now", "এখন চালু"), Places.BLUE, if (n == 0) "" else if (bn) "${dg(n, true)}টি" else n.toString()) {
        if (n == 0) {
            Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 12.dp, top = 3.dp, bottom = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TileBox(placeOf("alarm"), 42, 13, 22, Modifier.alpha(0.5f))
                Column(Modifier.weight(1f)) {
                    Tx(tApp("Nothing is on now", "এখন কিছু চালু নেই"), 13.5, 600, Kc.soft, line = 20.0)
                    Tx(tApp("An alarm, a timer or the torch shows up here while it is on.", "অ্যালার্ম, টাইমার বা টর্চ চালু করলে এখানে দেখাবে।"), 12.0, 500, Kc.muted, line = 18.0)
                }
            }
            return@EveryPart
        }
        val counting = ClockStore.timers.any { it.end > 0L } || ClockStore.watch.start > 0L
        val ms = rememberNow(if (counting) 1000L else 20_000L)
        val zone = ZoneId.systemDefault()
        val now = Instant.ofEpochMilli(ms).atZone(zone)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Alarms(context, now, bn, onPick)
            ClockStore.timers.filter { it.end > 0L }.forEach { x ->
                LiveRow(placeOf("timer"), x.name.ifBlank { tApp("Timer", "টাইমার") }, ClockMath.clock((x.end - ClockStore.beat(context)).coerceAtLeast(0L)).let { if (bn) dg(it, true) + " বাকি" else "$it left" }, { onPick("tool:ev_timer") }) {
                    LiveWord(tApp("Stop", "থামান")) { ClockStore.pauseTimer(context, x.id) }
                }
            }
            val w = ClockStore.watch
            if (w.start > 0L) LiveRow(placeOf("stopwatch"), tApp("Stopwatch", "স্টপওয়াচ"), dg(ClockMath.clock(w.total(ClockStore.beat(context))), bn), { onPick("tool:ev_stopwatch") }) {
                LiveWord(tApp("Stop", "থামান")) { ClockStore.setWatch(context, ClockStore.Watch(0L, w.total(ClockStore.beat(context)), w.laps)) }
            }
            if (TorchControl.on) LiveRow(placeOf("torch"), tApp("Torch", "টর্চ"), tApp("Shining", "জ্বলছে"), { onPick("tool:ev_torch") }) { LiveWord(tApp("Put out", "নেভান")) { TorchControl.off(context) } }
            if (prayerOn()) Prayers(context, now, bn, onPick)
            Bills(now.toLocalDate(), bn, onPick)
        }
    }
}

@Composable
private fun Alarms(context: Context, now: ZonedDateTime, bn: Boolean, onPick: (String) -> Unit) {
    val all = alarmsOn().map { a -> a to ClockMath.next(a, now, prayer = ClockStore::prayer) }.sortedBy { it.second?.toInstant()?.toEpochMilli() ?: Long.MAX_VALUE }
    // The three that ring first; the others are one line, so the card never fills the whole page
    val few = if (all.size > 4) all.take(3) else all
    few.forEach { (a, at) ->
        val time = if (at == null) islamTime(a.hour * 60 + a.minute, bn) else dayWord(at, now, bn) + islamTime(at.hour * 60 + at.minute, bn)
        LiveRow(placeOf("alarm"), a.name.ifBlank { tApp("Alarm", "অ্যালার্ম") }, time, { onPick("tool:ev_alarm") }) {
            LiveSwitch {
                ClockStore.put(context, a.copy(on = false))
                Undo.say(tApp("The alarm is off", "অ্যালার্ম বন্ধ হয়েছে"), ClockIc.alarm) { ClockStore.put(context, a) }
            }
        }
    }
    val rest = all.size - few.size
    if (rest > 0) LiveRow(placeOf("alarm"), tApp("Alarms", "অ্যালার্ম"), if (bn) "আরও ${dg(rest, true)}টি চালু" else "$rest more on", { onPick("tool:ev_alarm") }) { LiveWord(tApp("See", "দেখুন")) { onPick("tool:ev_alarm") } }
}

@Composable
private fun Prayers(context: Context, now: ZonedDateTime, bn: Boolean, onPick: (String) -> Unit) {
    val s = IslamStore.settings
    val here = now.withZoneSameInstant(IslamStore.place().zone)
    // The next of the prayers that have a reminder
    val next = (0L..1L).asSequence().flatMap { d -> val date = here.toLocalDate().plusDays(d); (0..4).asSequence().filter { s.bells and (1 shl it) != 0 }.mapNotNull { i -> ClockStore.prayer(date, i)?.let { Triple(date, i, it) } } }
        .firstOrNull { (date, _, minute) -> date.atStartOfDay().plusMinutes(minute.toLong()).isAfter(here.toLocalDateTime()) }
    LiveRow(
        placeOf("prayer"), tApp("Prayer reminder", "নামাজের রিমাইন্ডার"),
        next?.let { (date, i, minute) -> PrayerAlerts.name(i, date, bn) + " " + islamClock(minute, bn) } ?: tApp("On", "চালু"), { onPick("tool:ev_prayer") },
    ) {
        LiveSwitch {
            IslamStore.save(context, IslamStore.settings.copy(bells = 0))
            Undo.say(tApp("Prayer reminders are off", "নামাজের রিমাইন্ডার বন্ধ হয়েছে"), CalIcons.bell) { IslamStore.save(context, IslamStore.settings.copy(bells = s.bells)) }
        }
    }
}

@Composable
private fun Bills(today: LocalDate, bn: Boolean, onPick: (String) -> Unit) {
    val due = dueBills(today)
    if (due.isEmpty()) return
    val open = { onPick("tool:ev_cashbook@bills") }
    // A Cashbook that is locked does not show what its bills are
    if (CashStore.data.settings.pin || due.size > 3) LiveRow(BILL, tApp("Bills to pay", "বিল বাকি"), if (bn) "${dg(due.size, true)}টি" else due.size.toString(), open) { LiveWord(tApp("See", "দেখুন"), open) }
    else due.forEach { (x, m) ->
        val d = CashMath.due(x, m)
        val day = if (d == today) tApp("today", "আজ") else CalText.num(d.dayOfMonth, bn) + " " + CalText.month(d.monthValue, bn)
        LiveRow(BILL, if (d.isBefore(today)) tApp("Bill is late", "বিলের দিন পার") else tApp("Bill to pay", "বিল বাকি"), x.name.ifBlank { catName(x.cat) } + ", " + day, open) { LiveWord(tApp("See", "দেখুন"), open) }
    }
}

// ---- shortcuts and favorites ----

@Composable
private fun MyShortcuts(bn: Boolean, onPick: (String) -> Unit) {
    val context = LocalContext.current
    val mine = ShortcutList.mine(Shortcuts.list).mapNotNull { s -> Places.find(context, s.id)?.let { s to it } }
    EveryPart(tApp("Shortcuts", "শর্টকাট"), Places.TEAL, if (mine.isEmpty()) tApp("Demo", "ডেমো") else if (mine.size > 1) tApp("Hold and drag to order", "টেনে সাজানো যাবে") else "") {
        if (mine.isEmpty()) {
            // Before the first shortcut faint samples show what will stand here
            Row(Modifier.fillMaxWidth()) {
                listOf("tool:ev_religion@qibla", "tool:ev_alarm", "tool:med@0").mapNotNull { Places.find(context, it) }.forEach { p -> EveryTileView(p, p.name(bn), Modifier.weight(1f).faint(true), sub = p.of(bn), arrow = true) { ShortcutUi.adding = 1 } }
                EveryPlus(Modifier.weight(1f)) { ShortcutUi.adding = 1 }
            }
            Tx(
                tApp("Open any page, press the three dots and then Shortcut.", "যেকোনো পেজ খুলে ৩ ডট, তারপর শর্টকাট চাপুন।"), 12.0, 500, Kc.muted,
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 9.dp), line = 18.0, align = TextAlign.Center,
            )
            return@EveryPart
        }
        DragGrid(
            mine, { it.first.id }, 4, 86.dp, 0.dp, 9.dp, onHeld = { (item, place) -> ShortcutMenu.target = item to place },
            tail = { m -> EveryPlus(m) { ShortcutUi.adding = 1 } },
            onOrder = { next -> Shortcuts.keep(context, ShortcutList.orderMine(Shortcuts.list, next.map { it.first } + ShortcutList.mine(Shortcuts.list).filter { old -> next.none { it.first.id == old.id } })) },
        ) { (item, place), m -> EveryTileView(place, nameOf(item, place, bn), m, sub = place.of(bn), arrow = true) { onPick(item.id) } }
    }
    ShortcutMenuHost()
}

@Composable
private fun MyFavorites(bn: Boolean, onPick: (String) -> Unit) {
    val context = LocalContext.current
    remember { ModeMarks.ensure(context); true }
    val order = EVERY_ORDER.map { id -> EVERY_TILES.first { it.id == id }.markId }
    val favs = ModeMarks.favs.toList().mapNotNull { mark -> markPlace(context, mark)?.let { mark to it } }.sortedBy { order.indexOf(it.first).let { i -> if (i < 0) 999 else i } }
    EveryPart(tApp("Favorites", "পছন্দের"), Places.AMBER, if (favs.isEmpty()) tApp("Demo", "ডেমো") else tApp("Hold to take away", "চেপে ধরলে সরানো যাবে")) {
        // Before the first favorite faint samples show what will stand here
        val shown: List<Pair<String, Place>> = favs.ifEmpty { listOf("khata", "calendar", "weather").map { "" to placeOf(it) } }
        (shown + null).chunked(4).forEachIndexed { r, row ->
            Row(Modifier.fillMaxWidth().padding(top = if (r > 0) 9.dp else 0.dp)) {
                row.forEach { x ->
                    if (x == null) EveryPlus(Modifier.weight(1f)) { ShortcutUi.adding = 2 }
                    else if (x.first.isEmpty()) EveryTileView(x.second, x.second.name(bn), Modifier.weight(1f).faint(true)) { ShortcutUi.adding = 2 }
                    else EveryTileView(x.second, x.second.name(bn), Modifier.weight(1f).markHold(x.first, x.second.name(bn))) { onPick(x.second.id) }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (favs.isEmpty()) Tx(
            tApp("Hold any icon of “All tools” and mark it as Favorite.", "“সব টুল” থেকে যেকোনো আইকন চেপে ধরে পছন্দের করুন।"), 12.0, 500, Kc.muted,
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 11.dp), line = 18.0, align = TextAlign.Center,
        )
    }
}

/** The shortcut whose small menu is open (it was held, but not moved). */
internal object ShortcutMenu { var target by mutableStateOf<Pair<ShortcutList.Item, Place>?>(null) }

@Composable
private fun ShortcutMenuHost() {
    val (item, place) = ShortcutMenu.target ?: return
    val context = LocalContext.current
    val close = { ShortcutMenu.target = null }
    CalDialog(close) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PlaceIcon(place, 24.dp)
            Column { Tx(nameOf(item, place, UiSettings.bangla), 16.0, 600, line = 22.0, lines = 1); Tx(place.of(UiSettings.bangla), 12.0, 500, Kc.muted, line = 17.0, lines = 1) }
        }
        Column {
            MenuWordRow(Ki.edit, tApp("Name, and the phone's home screen", "নাম ও ফোনের হোম স্ক্রিন")) { close(); openShortcutSheet(place) }
            MenuWordRow(Ki.close, tApp("Take the shortcut away", "শর্টকাট সরান"), danger = true) { close(); dropShortcut(context, place) }
        }
    }
}

/** One line of a small menu: an icon and its word, no box. */
@Composable
internal fun MenuWordRow(icon: List<String>, word: String, danger: Boolean = false, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        SvgIcon(icon, 20.dp, if (danger) Kc.red else Kc.blue, 1.9f)
        Tx(word, 15.0, 500, if (danger) Kc.red else Kc.ink, line = 21.0)
    }
}
