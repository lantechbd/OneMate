package com.lantechbd.onemate.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.CalendarStore
import com.lantechbd.onemate.data.IslamStore
import com.lantechbd.onemate.data.PrayerAlerts
import com.lantechbd.onemate.data.PrayerOnline
import com.lantechbd.onemate.engine.IslamDay
import com.lantechbd.onemate.engine.IslamDays
import com.lantechbd.onemate.engine.PrayerMath
import com.lantechbd.onemate.engine.ZakatMath
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

// ---------------------------------------------------------------------------------------------
// v0.1.452: Ramadan, zakat, Islamic days, the month table, books and the settings of the Islam page
// ---------------------------------------------------------------------------------------------

/** The days of Ramadan with the end of sehri and the iftar. */
@Composable
internal fun RamadanPage(today: LocalDate, locate: () -> Unit, askNotify: () -> Unit, go: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val s = IslamStore.settings
    val (first, year, length) = IslamDays.ramadan(today, CalendarStore.shift) ?: return
    val away = ChronoUnit.DAYS.between(today, first)
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                CalTxt(t("Ramadan $year, expected", "রমজান ${CalText.num(year, true)}, সম্ভাব্য"), 12, CalInk.muted)
                CalTxt(CalText.dateLong(first, bn), 17, weight = FontWeight.SemiBold)
                CalTxt(t("The moon decides", "চাঁদ দেখার ওপর নির্ভর করে"), 12, CalInk.muted)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CalTxt(CalText.num(if (away > 0) away.toInt() else (-away).toInt() + 1, bn), 28, CalInk.accent, FontWeight.SemiBold, lines = 1)
                CalTxt(if (away > 0) t("days left", "দিন বাকি") else t("day now", "তম দিন"), 12, CalInk.accent, FontWeight.SemiBold, lines = 1)
            }
        }
    }
    CalCard {
        IslamSwitch(t("Wake me for sehri", "সেহরিতে জাগিয়ে দিন"), t("${s.sehriBefore} minutes before it ends, with the alarm sound", "শেষ সময়ের ${CalText.num(s.sehriBefore, true)} মিনিট আগে, অ্যালার্মের শব্দে"), s.sehri) {
            IslamStore.save(context, s.copy(sehri = it)); if (it) askNotify()
        }
        if (s.sehri) Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(30, 45, 60, 90).forEach { m -> CalChip(CalText.num(m, bn) + t(" min", " মিনিট"), s.sehriBefore == m) { IslamStore.save(context, s.copy(sehriBefore = m)) } }
        }
        CalDivider()
        IslamSwitch(t("Tell me at iftar", "ইফতারের সময় জানান"), "", s.iftar) { IslamStore.save(context, s.copy(iftar = it)); if (it) askNotify() }
        if ((s.sehri || s.iftar) && !(s.exact && IslamStore.exactAllowed(context))) {
            CalDivider()
            IslamRow(t("It can come a few minutes late", "কয়েক মিনিট দেরিতে আসতে পারে"), t("Switch on Exact time in the settings", "ঠিক সময়ে পেতে সেটিংসে “একদম ঠিক সময়ে” চালু করুন"), onClick = { go("settings") }) { SvgIcon(CalIcons.right, 17.dp, CalInk.muted, 2.2f) }
        }
    }
    val rows = remember(s, first, length) { (0 until length).mapNotNull { n -> first.plusDays(n.toLong()).let { d -> IslamStore.fast(d, s)?.let { f -> Triple(n + 1, d, f) } } } }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IslamPlaceButton(locate)
        Spacer(Modifier.weight(1f))
        CalButton(t("Share table", "তালিকা শেয়ার")) {
            val head = t("Ramadan $year, ", "রমজান ${CalText.num(year, true)}, ") + IslamStore.place(s).let { if (bn) it.bn else it.en } + "\n" + t("Day · Date · Sehri ends · Iftar", "দিন · তারিখ · সেহরির শেষ · ইফতার")
            shareText(context, head + "\n" + rows.joinToString("\n") { (n, d, f) -> CalText.num(n, bn) + " · " + CalText.dayLine(d, bn) + " · " + islamTime(f.first, bn) + " · " + islamTime(f.second, bn) } + "\n" + t("Expected, by the moon. OneMate", "সম্ভাব্য, চাঁদ অনুযায়ী। OneMate"))
        }
    }
    CalCard {
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            CalTxt(t("Day", "দিন"), 12, CalInk.muted, FontWeight.SemiBold, Modifier.width(34.dp))
            CalTxt(t("Date", "তারিখ"), 12, CalInk.muted, FontWeight.SemiBold, Modifier.weight(1f))
            CalTxt(t("Sehri ends", "সেহরির শেষ"), 12, CalInk.muted, FontWeight.SemiBold, Modifier.width(84.dp), TextAlign.End, 1)
            CalTxt(t("Iftar", "ইফতার"), 12, CalInk.muted, FontWeight.SemiBold, Modifier.width(78.dp), TextAlign.End, 1)
        }
        rows.forEachIndexed { i, (n, d, f) ->
            if (i > 0) CalDivider()
            Row(Modifier.fillMaxWidth().background(if (d == today) CalInk.picked else Color.Transparent).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CalTxt(CalText.num(n, bn), 14, CalInk.accent, FontWeight.SemiBold, Modifier.width(34.dp))
                CalTxt(CalText.dayLine(d, bn), 14, modifier = Modifier.weight(1f), lines = 1)
                CalTxt(islamTime(f.first, bn), 14, weight = FontWeight.SemiBold, modifier = Modifier.width(92.dp), align = TextAlign.End, lines = 1)
                CalTxt(islamTime(f.second, bn), 14, weight = FontWeight.SemiBold, modifier = Modifier.width(92.dp), align = TextAlign.End, lines = 1)
            }
        }
    }
    IslamNote(
        if (s.official) t("As in the official table: iftar about two minutes after the sunset.", "সরকারি তালিকার নিয়মে: ইফতার সূর্যাস্তের প্রায় দুই মিনিট পরে।")
        else t("Iftar is at the sunset (Bukhari 1957). The official table can be chosen in the settings.", "ইফতার সূর্যাস্তের সাথে সাথে (বুখারি ১৯৫৭)। সেটিংসে সরকারি তালিকার নিয়মও বেছে নেওয়া যায়।"),
    )
}

/** Keeps digits and one point of what was typed. */
private fun cleanNumber(text: String): String {
    val t = text.map { if (it in '০'..'৯') '0' + (it - '০') else it }.filter { it in '0'..'9' || it == '.' }.joinToString("")
    val i = t.indexOf('.')
    return (if (i < 0) t else t.substring(0, i + 1) + t.substring(i + 1).replace(".", "")).take(14)
}

/** The yearly zakat. Nothing typed here is saved but the two prices. */
@Composable
internal fun ZakatPage() {
    val context = LocalContext.current
    val bn = calBn
    // Weights and prices are for one bhori or one gram
    var bhori by remember { mutableStateOf(IslamStore.price(context, "unit") != "gram") }
    val unit = if (bhori) ZakatMath.BHORI else 1.0
    var gold by remember { mutableStateOf("") }
    var silver by remember { mutableStateOf("") }
    fun shown(name: String): String = IslamStore.price(context, name).toDoubleOrNull()?.let { p -> (p * unit).let { v -> if (Math.abs(v - Math.round(v)) < 0.005) Math.round(v).toString() else String.format(java.util.Locale.US, "%.2f", v) } } ?: ""
    var goldPrice by remember { mutableStateOf(shown("gold")) }
    var silverPrice by remember { mutableStateOf(shown("silver")) }
    var cash by remember { mutableStateOf("") }
    var goods by remember { mutableStateOf("") }
    var owed by remember { mutableStateOf("") }
    var debts by remember { mutableStateOf("") }
    var bySilver by remember { mutableStateOf(true) }
    var weight by remember { mutableStateOf(0) }
    fun n(x: String) = x.toDoubleOrNull() ?: 0.0
    fun keep(name: String, typed: String) { IslamStore.keepPrice(context, name, if (n(typed) > 0) (n(typed) / unit).toString() else "") }

    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            CalTxt(t("What you have", "আপনার যা আছে"), 15, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            CalChip(t("Bhori", "ভরি"), bhori) { bhori = true; IslamStore.keepPrice(context, "unit", "bhori"); goldPrice = ""; silverPrice = ""; gold = ""; silver = "" }
            CalChip(t("Gram", "গ্রাম"), !bhori) { bhori = false; IslamStore.keepPrice(context, "unit", "gram"); goldPrice = ""; silverPrice = ""; gold = ""; silver = "" }
        }
        val each = if (bhori) t("bhori", "ভরি") else t("gram", "গ্রাম")
        ZakatPair(t("Gold, $each", "সোনা, $each"), gold, { gold = it }, t("Gold price, 1 $each", "সোনার দাম, ১ $each"), goldPrice, { goldPrice = it; keep("gold", it) })
        ZakatPair(t("Silver, $each", "রুপা, $each"), silver, { silver = it }, t("Silver price, 1 $each", "রুপার দাম, ১ $each"), silverPrice, { silverPrice = it; keep("silver", it) })
        ZakatPair(t("Cash and bank", "নগদ ও ব্যাংক"), cash, { cash = it }, t("Business goods", "ব্যবসার পণ্য"), goods, { goods = it })
        ZakatPair(t("Money others owe you", "অন্যের কাছে পাওনা"), owed, { owed = it }, t("Your debts", "আপনার ঋণ"), debts, { debts = it })
    }
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            CalTxt(t("Nisab by", "নিসাব ধরা হবে"), 15, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            CalChip(t("Silver", "রুপা"), bySilver) { bySilver = true }
            CalChip(t("Gold", "সোনা"), !bySilver) { bySilver = false }
        }
        Spacer(Modifier.height(8.dp))
        CalTxt(t("Silver, 5 uqiyah (200 dirhams)", "রুপা, ৫ উকিয়া (২০০ দিরহাম)"), 12, CalInk.muted)
        SourceLine("B1447")
        Spacer(Modifier.height(4.dp))
        CalTxt(t("Gold, 20 dinars", "সোনা, ২০ দিনার"), 12, CalInk.muted)
        SourceLine("D1573")
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            CalTxt(t("Weight used today", "আজকের ওজনে"), 13, CalInk.muted, modifier = Modifier.weight(1f))
            CalPick(ZakatMath.SILVER.indices.map { i -> (ZakatMath.SILVER[i].toString().removeSuffix(".0") + " g / " + ZakatMath.GOLD[i].toString().removeSuffix(".0") + " g").let { w -> if (bn) w.map { c -> if (c in '0'..'9') '০' + (c - '0') else c }.joinToString("").replace("g", "গ্রাম") else w } }, weight, plain = true) { weight = it }
        }
    }
    val r = ZakatMath.count(n(gold) * unit, n(goldPrice) / unit, n(silver) * unit, n(silverPrice) / unit, n(cash), n(goods), n(owed), n(debts), bySilver, weight)
    CalCard {
        val priced = r.nisab > 0
        listOf(t("Your wealth", "আপনার সম্পদ") to lakh(r.wealth, bn), t("Nisab", "নিসাব") to if (priced) lakh(r.nisab, bn) else "-").forEach { (name, value) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                CalTxt(name, 14, CalInk.muted, modifier = Modifier.weight(1f))
                CalTxt(if (value == "-") value else "৳ $value", 15, weight = FontWeight.SemiBold, lines = 1)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            CalTxt(t("Zakat, 2.5%", "যাকাত, ২.৫%"), 15, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            CalTxt(
                if (!priced) "-" else if (r.reached) "৳ " + lakh(r.due, bn) else t("Not due", "ফরজ হয়নি"), if (priced && !r.reached) 17 else 24, if (r.reached) CalInk.green else CalInk.muted, FontWeight.SemiBold, lines = 1,
            )
        }
        if (!priced) CalTxt(if (bySilver) t("Type today's silver price to find the nisab.", "নিসাব জানতে আজকের রুপার দাম লিখুন।") else t("Type today's gold price to find the nisab.", "নিসাব জানতে আজকের সোনার দাম লিখুন।"), 12, CalInk.muted)
    }
    IslamNote(t("Zakat is due on wealth held for one lunar year.\nFor your own case, ask a trusted scholar.", "সম্পদ এক চান্দ্র বছর থাকলে যাকাত ফরজ হয়।\nনিজের বিষয়ে বিশ্বস্ত আলেমকে জিজ্ঞেস করুন।"))
}

/** Two number boxes side by side with their names. */
@Composable
private fun ZakatPair(a: String, aValue: String, onA: (String) -> Unit, b: String, bValue: String, onB: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(Triple(a, aValue, onA), Triple(b, bValue, onB)).forEach { (name, value, change) ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                CalTxt(name, 12, CalInk.muted, FontWeight.Medium, Modifier.padding(start = 2.dp), lines = 1)
                KhataInput(value, { change(cleanNumber(it)) }, "0", if (WhiteLook.on) Modifier.fillMaxWidth().whiteSoft(RoundedCornerShape(14.dp)) else Modifier.fillMaxWidth(), KeyboardType.Decimal, background = CalInk.card)
            }
        }
    }
}

/** The days the Quran and sahih hadith speak of. */
@Composable
internal fun DaysPage(today: LocalDate) {
    val bn = calBn
    CalHead(t("ALL YEAR", "সারা বছর"))
    CalCard {
        val monday = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY))
        DayLine(t("Mon", "সোম"), t("weekly", "প্রতি সপ্তাহে"), t("Fasting on Monday", "সোমবারের রোজা"), "M1162", "", CalText.away(ChronoUnit.DAYS.between(today, monday), bn))
        CalDivider()
        DayLine(CalText.num(3, bn), t("a month", "মাসে"), t("Three days of every month", "প্রতি মাসে তিন দিন রোজা"), "M1162", "", "")
    }
    val days = remember(today, CalendarStore.shift) { IslamDays.coming(today, CalendarStore.shift) }
    CalHead(t("EXPECTED, BY THE MOON", "সম্ভাব্য, চাঁদ অনুযায়ী"))
    CalCard {
        days.forEachIndexed { i, d: IslamDay ->
            if (i > 0) CalDivider()
            DayLine(
                CalText.num(d.date.dayOfMonth, bn), CalText.month(d.date.monthValue, bn).let { if (bn) it else it.take(3) }, if (bn) d.bn else d.en, d.src, if (bn) d.underBn else d.underEn,
                CalText.away(ChronoUnit.DAYS.between(today, d.date), bn),
            )
        }
    }
    IslamNote(t("Government holidays are in the Calendar.", "সরকারি ছুটি ক্যালেন্ডারে আছে।"))
}

@Composable
private fun DayLine(big: String, small: String, title: String, src: String, under: String, right: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.width(56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            CalTxt(big, 19, weight = FontWeight.SemiBold, lines = 1)
            CalTxt(small, 11, CalInk.muted, FontWeight.SemiBold, align = TextAlign.Center, lines = 1)
        }
        Column(Modifier.weight(1f)) {
            CalTxt(title, 14, weight = FontWeight.SemiBold)
            if (src.isNotEmpty()) SourceLine(src) else if (under.isNotEmpty()) CalTxt(under, 12, CalInk.muted)
        }
        CalTxt(right, 11, CalInk.muted, FontWeight.SemiBold, lines = 1)
    }
}

/** The times of a whole month. */
@Composable
internal fun MonthPage(today: LocalDate, locate: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val s = IslamStore.settings
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    val names = listOf(t("Fajr", "ফজর"), t("Sunrise", "উদয়"), t("Dhuhr", "যোহর"), t("Asr", "আসর"), t("Maghrib", "মাগরিব"), t("Isha", "এশা"))
    val rows = remember(month, s) { (1..month.lengthOfMonth()).mapNotNull { d -> month.atDay(d).let { date -> IslamStore.day(date, s)?.let { date to it } } } }
    val title = CalText.month(month.monthValue, bn) + " " + CalText.num(month.year, bn)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IslamPlaceButton(locate)
        Spacer(Modifier.weight(1f))
        CalButton(t("Share table", "তালিকা শেয়ার")) {
            shareText(context, title + ", " + IslamStore.place(s).let { if (bn) it.bn else it.en } + "\n" + names.joinToString(" · ") + "\n" +
                rows.joinToString("\n") { (d, p) -> CalText.num(d.dayOfMonth, bn) + ") " + p.minutes.joinToString(" · ") { islamClock(it, bn) } } + "\nOneMate")
        }
    }
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CalButton("", icon = CalIcons.left) { month = month.minusMonths(1).kept() }
            CalTxt(title, 16, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f), align = TextAlign.Center, lines = 1)
            CalButton("", icon = CalIcons.right) { month = month.plusMonths(1).kept() }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)) {
            CalTxt("", 10, modifier = Modifier.width(30.dp))
            names.forEach { CalTxt(it, 10, CalInk.muted, FontWeight.SemiBold, Modifier.weight(1f), TextAlign.Center, 1) }
        }
        rows.forEach { (d, p) ->
            CalDivider()
            Row(Modifier.fillMaxWidth().background(if (d == today) CalInk.picked else Color.Transparent).padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                CalTxt(CalText.num(d.dayOfMonth, bn), 13, if (d.dayOfWeek == DayOfWeek.FRIDAY) CalInk.green else CalInk.accent, FontWeight.SemiBold, Modifier.width(30.dp), TextAlign.Center, 1)
                p.minutes.forEachIndexed { i, m -> CalTxt(islamClock(m, bn), 12, if (i == 1) CalInk.muted else GColors.TextPrimary, FontWeight.Medium, Modifier.weight(1f), TextAlign.Center, 1) }
            }
        }
    }
    IslamNote(t("Friday is in green.", "শুক্রবার সবুজ।"))
}

/** The choices of the page. */
@Composable
internal fun IslamSettingsPage(locate: () -> Unit, askNotify: () -> Unit, go: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bn = calBn
    val s = IslamStore.settings
    fun save(v: com.lantechbd.onemate.data.IslamSettings) = IslamStore.save(context, v)
    var busy by remember { mutableStateOf(false) }
    CalHead(t("PLACE", "জায়গা"))
    CalCard {
        IslamRow(t("District", "জেলা"), t("All 64 districts are in the app", "৬৪ জেলাই অ্যাপে আছে")) { IslamPlaceButton(locate) }
        CalDivider()
        val auto = s.auto && com.lantechbd.onemate.data.Geo.hasPermission(context)
        IslamSwitch(t("Automatic place", "অটো লোকেশন"), t("The district is found when the page opens. About 1 km, kept on the phone only.", "পেজ খুললে নিজে জেলা খুঁজবে। প্রায় ১ কিমি ধরে, শুধু ফোনেই থাকে।"), auto) { on -> save(s.copy(auto = on)); if (on) locate() }
    }
    CalHead(t("PRAYER TIMES", "নামাজের সময়"))
    CalCard {
        IslamRow(t("Method", "পদ্ধতি"), PrayerMath.METHODS[s.method].let { m -> t("Fajr ", "ফজর ") + deg(m.fajr, bn) + ", " + t("Isha ", "এশা ") + if (m.ishaMinutes > 0) CalText.num(m.ishaMinutes, bn) + t(" min after Maghrib", " মিনিট, মাগরিবের পরে") else deg(m.isha, bn) }) {
            CalPick(PrayerMath.METHODS.map { if (bn) it.bn else it.en }, s.method, plain = true) { save(s.copy(method = it)) }
        }
        CalDivider()
        IslamRow(t("Asr", "আসর"), t("The shadow of a thing", "বস্তুর ছায়া")) { CalPick(listOf(t("One length", "এক গুণ"), t("Two lengths, Hanafi", "দুই গুণ, হানাফি")), s.asr - 1, plain = true) { save(s.copy(asr = it + 1)) } }
        CalDivider()
        IslamRow(t("Move all times", "সময় আগে-পরে করুন"), t("In minutes, to match your mosque", "মিনিটে, আপনার মসজিদের সাথে মেলাতে")) {
            IslamStep((if (s.move > 0) "+" else if (s.move < 0) "-" else "") + CalText.num(Math.abs(s.move), bn), "−", "+", { save(s.copy(move = (s.move - 1).coerceAtLeast(-30))) }, { save(s.copy(move = (s.move + 1).coerceAtMost(30))) })
        }
        CalDivider()
        IslamRow(t("Sehri and iftar", "সেহরি ও ইফতার"), t("At the sunset, or as in the official table", "সূর্যাস্তে, অথবা সরকারি তালিকার নিয়মে")) { CalPick(listOf(t("Sunset", "সূর্যাস্ত"), t("Official", "সরকারি")), if (s.official) 1 else 0, plain = true) { save(s.copy(official = it == 1)) } }
        CalDivider()
        IslamRow(t("Update from the internet", "ইন্টারনেট থেকে হালনাগাদ"), t("Saved times are used when offline", "অফলাইনে সংরক্ষিত সময় চলবে"), onClick = {
            if (s.phonePlace) islamToast(context, t("Your own place is counted in the app only.", "নিজের জায়গার সময় শুধু অ্যাপেই হিসাব হয়।"))
            else if (!busy) { busy = true; scope.launch {
                val ok = PrayerOnline.refresh(context, s, true)
                busy = false
                islamToast(context, if (ok) t("The times of two months are saved.", "দুই মাসের সময় সংরক্ষিত হয়েছে।") else t("The internet could not be reached. The app counts the times itself.", "ইন্টারনেট পাওয়া যায়নি। অ্যাপ নিজেই সময় হিসাব করছে।"))
            } }
        }) { CalTxt(if (busy) t("Wait…", "অপেক্ষা…") else t("Update", "হালনাগাদ"), 13, CalInk.accent, FontWeight.SemiBold) }
    }
    CalHead(t("REMINDERS", "রিমাইন্ডার"))
    CalCard {
        val steps = listOf(0, 5, 10, 15, 20, 30)
        IslamRow(t("Prayer reminder", "নামাজের রিমাইন্ডার"), t("Choose each prayer with its bell", "ঘণ্টার চিহ্নে চেপে নামাজ বেছে নিন"), onClick = { go("prayers") }) {
            CalPick(steps.map { if (it == 0) t("On time", "ঠিক সময়ে") else CalText.num(it, bn) + t(" min before", " মিনিট আগে") }, steps.indexOf(s.before).coerceAtLeast(0), plain = true) { save(s.copy(before = steps[it])) }
        }
        CalDivider()
        IslamSwitch(t("Sound", "শব্দ"), t("The notification sound of the phone", "ফোনের নোটিফিকেশনের শব্দ"), s.sound) { save(s.copy(sound = it)) }
        CalDivider()
        val exact = s.exact && IslamStore.exactAllowed(context)
        IslamSwitch(t("Exact time", "একদম ঠিক সময়ে"), t("The phone asks for your permission", "ফোন আপনার অনুমতি চাইবে"), exact) { on ->
            save(s.copy(exact = on))
            if (on && !IslamStore.exactAllowed(context)) askExact(context)
        }
        CalDivider()
        IslamSwitch(t("Special days", "বিশেষ দিন"), t("The evening before, 8 PM", "আগের দিন রাত ৮টায়"), s.special) { save(s.copy(special = it)); if (it) askNotify() }
        CalDivider()
        IslamRow(t("Sehri alarm and iftar", "সেহরির অ্যালার্ম ও ইফতার"), "", onClick = { go("ramadan") }) { SvgIcon(CalIcons.right, 17.dp, CalInk.muted, 2.2f) }
    }
    CalCard { IslamRow(t("Reading settings", "পড়ার সেটিংস"), t("Languages, letter size, offline", "ভাষা, অক্ষরের আকার, অফলাইন"), onClick = { go("reading") }) { SvgIcon(CalIcons.right, 17.dp, CalInk.muted, 2.2f) } }
    IslamNote(
        t("Everything here comes from the Quran and sahih hadith, with its source.\nQuran: QuranEnc.com · Hadith: HadeethEnc.com · Times: aladhan.com", "এখানকার সব তথ্য আল-কুরআন ও সহিহ হাদিস থেকে, সূত্রসহ।\nকুরআন: QuranEnc.com · হাদিস: HadeethEnc.com · সময়: aladhan.com"),
    )
}

private fun deg(v: Double, bn: Boolean): String = v.toString().removeSuffix(".0").let { x -> if (bn) x.map { c -> if (c in '0'..'9') '০' + (c - '0') else c }.joinToString("") else x } + "°"

/** Opens the page of Android on which exact alarms are allowed for this app. */
private fun askExact(context: Context) {
    if (android.os.Build.VERSION.SDK_INT < 31) return
    runCatching { context.startActivity(Intent("android.settings.REQUEST_SCHEDULE_EXACT_ALARM", Uri.parse("package:" + context.packageName))) }
}

/** A book, a page of answers or a magazine on the site of its publisher. [note] is the writer or publisher. */
private class IslamLink(val id: String, val title: String, val note: String, val noteEn: String, val url: String)

private const val HFB = "হাদীছ ফাউণ্ডেশন বাংলাদেশ"
private const val HFB_EN = "Hadeeth Foundation Bangladesh"
private const val LIB = "https://library.hadeethfoundationbd.com/read-online/"

private val PRAYER_BOOKS = listOf(
    IslamLink("salatur_rasool_sm", "ছালাতুর রাসূল (ছাঃ)", "মুহাম্মাদ আসাদুল্লাহ আল-গালিব", "Muhammad Asadullah Al-Ghalib", LIB + "salatur_rasool_sm"),
    IslamLink("salatur_rasool_sm_english", "Salatur Rasool (sm), English", "মুহাম্মাদ আসাদুল্লাহ আল-গালিব", "Muhammad Asadullah Al-Ghalib", LIB + "salatur_rasool_sm_english"),
    IslamLink("doa_in_salat", "ছালাতের মধ্যে পঠিতব্য দো‘আ সমূহ", HFB, HFB_EN, LIB + "doa_in_salat"),
    IslamLink("dua_after_salat", "ছালাতের পর পঠিতব্য দো‘আ সমূহ", HFB, HFB_EN, LIB + "dua_after_salat"),
)
private val DUA_BOOKS = listOf(
    IslamLink("doinondin_pothitobbo_dua", "দৈনন্দিন পঠিতব্য দো‘আ সমূহ", HFB, HFB_EN, LIB + "doinondin_pothitobbo_dua"),
    IslamLink("masnun-doha-o-zikr", "মাসনূন দোআ ও যিকর", HFB, HFB_EN, LIB + "masnun-doha-o-zikr"),
)
private val FAST_BOOKS = listOf(
    IslamLink("siyam_o_qiyam", "ছিয়াম ও ক্বিয়াম", HFB, HFB_EN, LIB + "siyam_o_qiyam"),
    IslamLink("zakat_o_sadaka", "যাকাত ও ছাদাক্বা", HFB, HFB_EN, LIB + "zakat_o_sadaka"),
    IslamLink("hajj_omrah", "হজ্জ ও ওমরাহ", HFB, HFB_EN, LIB + "hajj_omrah"),
)
private val QURAN_BOOKS = listOf(
    IslamLink("torjomatul-quran", "তরজমাতুল কুরআন", HFB, HFB_EN, LIB + "torjomatul-quran"),
    IslamLink("hadeeth_shonkolon_for_students", "হাদীছ সংকলন", HFB, HFB_EN, LIB + "hadeeth_shonkolon_for_students"),
    IslamLink("stories_of_hadeeth_compiled", "হাদীছের গল্প", HFB, HFB_EN, LIB + "stories_of_hadeeth_compiled"),
)
private val MORE_BOOKS = listOf(
    IslamLink("hfb_library", "হাদীছ ফাউণ্ডেশন লাইব্রেরি", "সব বই", "All books", "https://library.hadeethfoundationbd.com/"),
    IslamLink("jamiyat_books", "বাংলাদেশ জমঈয়তে আহলে হাদীস", "প্রকাশিত বইয়ের তালিকা", "List of published books", "https://jamiyat.org.bd/published-books/"),
    IslamLink("nirf_books", "নিবরাস ইসলামিক রিসার্চ ফাউন্ডেশন", "বই", "Books", "https://nirf.org.bd/books"),
)
private val ANSWERS = listOf(
    IslamLink("qa_tahreek", "মাসিক আত-তাহরীক", "রাজশাহী · প্রশ্নোত্তর বিভাগ", "Rajshahi · questions and answers", "https://at-tahreek.com/category_archive/8"),
    IslamLink("qa_ikhlas", "মাসিক আল-ইখলাছ", "প্রশ্নোত্তর বিভাগ", "Questions and answers", "https://ikhlasbd.com/category_archive/8"),
    IslamLink("qa_jamiyat", "বাংলাদেশ জমঈয়তে আহলে হাদীস", "ফাতাওয়া ও প্রশ্নোত্তর", "Fatawa and answers", "https://jamiyat.org.bd/fatawa-q-a/"),
)
private val ASK = listOf(
    IslamLink("ask_tahreek", "আত-তাহরীক", "প্রশ্ন পাঠানোর পেজ", "Page for sending a question", "https://at-tahreek.com/qa"),
    IslamLink("ask_ikhlas", "আল-ইখলাছ", "প্রশ্ন পাঠানোর পেজ", "Page for sending a question", "https://ikhlasbd.com/qa"),
)
private val MAGAZINES = listOf(
    IslamLink("mag_tahreek", "মাসিক আত-তাহরীক", "সব সংখ্যা", "All issues", "https://at-tahreek.com/monthly_archive"),
    IslamLink("mag_ikhlas", "মাসিক আল-ইখলাছ", "সব সংখ্যা", "All issues", "https://ikhlasbd.com/monthly_archive"),
    IslamLink("mag_arafat", "সাপ্তাহিক আরাফাত", "বাংলাদেশ জমঈয়তে আহলে হাদীস", "Bangladesh Jamiyat Ahl-Al-Hadith", "https://jamiyat.org.bd/saptahik-arafat/"),
    IslamLink("mag_tarjuman", "মাসিক তর্জুমানুল হাদীস", "বাংলাদেশ জমঈয়তে আহলে হাদীস", "Bangladesh Jamiyat Ahl-Al-Hadith", "https://jamiyat.org.bd/masik-tarjumanul-hadith/"),
)

/**
 * Books, answers and magazines. Only their names are in the app: a tap opens them on the site of the publisher, because their text
 * may not be copied without the publisher's written permission.
 */
@Composable
internal fun BooksPage() {
    var tab by remember { mutableStateOf(0) }
    IslamChips(listOf(t("Books", "বই"), t("Answers", "প্রশ্নোত্তর"), t("Magazines", "পত্রিকা"), t("Saved", "সংরক্ষিত")), tab) { tab = it }
    when (tab) {
        0 -> {
            LinkGroup(t("PRAYER", "নামাজ"), PRAYER_BOOKS, CalInk.green, IslamIcons.book)
            LinkGroup(t("DUA", "দোয়া"), DUA_BOOKS, CalInk.violet, IslamIcons.book)
            LinkGroup(t("FASTING, ZAKAT, HAJJ", "রোজা, যাকাত, হজ"), FAST_BOOKS, islamAmber, IslamIcons.book)
            LinkGroup(t("QURAN AND HADITH", "কুরআন ও হাদিস"), QURAN_BOOKS, CalInk.accent, IslamIcons.book)
            LinkGroup(t("MORE BOOKS", "আরও বই"), MORE_BOOKS, CalInk.muted, IslamIcons.books)
            IslamNote(t("Most of these books are in Bangla. They open on the site of the publisher.", "বই প্রকাশকের নিজের সাইটে খুলবে।"))
        }
        1 -> {
            LinkGroup(t("READ ANSWERS", "উত্তর পড়ুন"), ANSWERS, CalInk.green, IslamIcons.question)
            LinkGroup(t("ASK A QUESTION", "নিজে প্রশ্ন করুন"), ASK, CalInk.accent, CalIcons.note)
            IslamNote(t("The answers are on their own sites. OneMate gives no rulings itself.", "উত্তর তাদের নিজের সাইটে খুলবে। OneMate নিজে কোনো ফতোয়া দেয় না।"))
        }
        2 -> LinkGroup("", MAGAZINES, islamAmber, CalIcons.note)
        else -> {
            val kept = (PRAYER_BOOKS + DUA_BOOKS + FAST_BOOKS + QURAN_BOOKS + MORE_BOOKS + ANSWERS + ASK + MAGAZINES).filter { "b:" + it.id in IslamStore.marks }
            if (kept.isEmpty()) IslamNote(t("Press the small mark beside a name to keep it here.", "নামের পাশের ছোট চিহ্নে চাপলে এখানে থাকবে।"))
            else LinkGroup("", kept, CalInk.accent, IslamIcons.book)
        }
    }
}

@Composable
private fun LinkGroup(title: String, links: List<IslamLink>, ink: Color, icon: List<String>) {
    val context = LocalContext.current
    if (title.isNotEmpty()) CalHead(title)
    CalCard {
        links.forEachIndexed { i, l ->
            if (i > 0) CalDivider()
            CalLine(icon, ink, l.title, if (calBn) l.note else l.noteEn, onClick = { context.openUrl(l.url) }) {
                val kept = "b:" + l.id in IslamStore.marks
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).clickable { IslamStore.toggleMark(context, "b:" + l.id) }, contentAlignment = Alignment.Center) {
                    SvgIcon(IslamIcons.mark, 18.dp, if (kept) CalInk.accent else Color(0xFFB4BAC3), if (kept) 2.6f else 1.9f)
                }
                SvgIcon(IslamIcons.outside, 18.dp, CalInk.accent, 2f)
            }
        }
    }
}
