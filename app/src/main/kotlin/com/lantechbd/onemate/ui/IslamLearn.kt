package com.lantechbd.onemate.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.R
import com.lantechbd.onemate.data.AyahText
import com.lantechbd.onemate.data.IslamStore
import com.lantechbd.onemate.data.QuranStore
import com.lantechbd.onemate.engine.AllahName
import com.lantechbd.onemate.engine.AllahNames
import com.lantechbd.onemate.engine.IslamLessons
import com.lantechbd.onemate.engine.IslamTexts
import com.lantechbd.onemate.engine.LessonStep
import java.time.LocalDate
import java.time.ZonedDateTime

// ---------------------------------------------------------------------------------------------
// v0.1.453 (samples OneMate-Islam-v7 and v8): the names of Allah, the lessons and the signs of the pronunciation
// ---------------------------------------------------------------------------------------------

/** Amiri Bold (SIL Open Font License, from Google Fonts), cut down to the letters of the names. */
private val NamesFamily = FontFamily(Font(R.font.amiri_names))

/** The green of Arabic words written in Bangla letters. */
internal val sayInk: Color get() = if (WhiteLook.on) Color(0xFF1E6B34) else CalInk.green

/** A name of Allah in large Arabic letters. */
@Composable
internal fun NameText(text: String, size: Int, color: Color, modifier: Modifier = Modifier) {
    BasicText(
        text, modifier = modifier, maxLines = 1, softWrap = false,
        style = TextStyle(color = color, fontSize = size.sp, fontFamily = NamesFamily, textAlign = TextAlign.Center, lineHeight = (size * 1.75f).sp, textDirection = TextDirection.Rtl),
    )
}

/** The name of a day; the list is gone through in order, one name a day. */
internal fun nameOfDay(day: LocalDate): AllahName = AllahNames.all.let { it[Math.floorMod(day.toEpochDay() - 42L, it.size.toLong()).toInt()] }

/** The mark of a name for the favourites. */
private fun nameMark(n: AllahName): String = "n:" + n.en

/** The card of the opening page: the name Allah, and the name of today. */
@Composable
internal fun AllahCard(day: LocalDate, onOpen: () -> Unit) {
    val bn = calBn
    val name = nameOfDay(day)
    CalCard(Modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onOpen)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(76.dp).calBox(RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) { NameText("الله", 40, CalInk.green) }
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CalTxt(t("Names of Allah", "আল্লাহর নাম"), 17, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f), lines = 1)
                    SvgIcon(CalIcons.right, 17.dp, CalInk.muted, 2.1f)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        CalTxt(t("Name of today", "আজকের নাম"), 12, CalInk.muted, lines = 1)
                        CalTxt(if (bn) name.bn else name.en, 15, CalInk.green, FontWeight.SemiBold, lines = 1)
                        CalTxt(if (bn) name.meanBn else name.meanEn, 12, CalInk.muted, lines = 2)
                    }
                    NameText(name.arabic, 26, GColors.TextPrimary)
                }
            }
        }
    }
}

/** All names, two in a row. */
@Composable
internal fun NamesPage(go: (String) -> Unit) {
    val bn = calBn
    var tab by rememberSaveable { mutableStateOf(0) }
    val marks = IslamStore.marks
    val all = AllahNames.all
    val shown = when (tab) {
        1 -> all.indices.filter { all[it].fromQuran }
        2 -> all.indices.filter { !all[it].fromQuran }
        3 -> all.indices.filter { nameMark(all[it]) in marks }
        else -> all.indices.toList()
    }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item {
            CalCard(Modifier.padding(top = 4.dp)) {
                // The words of Quran 7:180 up to the first rest
                ArabicText("وَلِلَّهِ ٱلْأَسْمَآءُ ٱلْحُسْنَىٰ", 22, true, Modifier.fillMaxWidth(), TextAlign.Center)
                CalTxt(t("To Allah belong the most beautiful names.", "আর আল্লাহর জন্যই রয়েছে সুন্দরতম নামসমূহ।"), 14, modifier = Modifier.fillMaxWidth(), align = TextAlign.Center)
                SourceLine("Q7:180", Modifier.fillMaxWidth().padding(top = 3.dp), centre = true)
            }
        }
        item {
            val q = AllahNames.quran
            IslamChips(listOf(t("All ", "সব ") + CalText.num(all.size, bn), t("Quran ", "কুরআন ") + CalText.num(q, bn), t("Hadith ", "হাদিস ") + CalText.num(all.size - q, bn), "♡"), tab) { tab = it }
        }
        if (shown.isEmpty()) item { IslamNote(t("Open a name and press the heart to keep it here.", "নাম খুলে হার্ট চিহ্নে চাপলে এখানে থাকবে।")) }
        val rows = shown.chunked(2)
        items(rows.size) { r ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rows[r].forEach { i ->
                    val n = all[i]
                    Column(
                        Modifier.weight(1f).calBox(RoundedCornerShape(16.dp)).clickable { go("name:$i") }.padding(horizontal = 6.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        NameText(n.arabic, 28, if (i == 0) CalInk.green else GColors.TextPrimary)
                        CalTxt(if (bn) n.bn else n.en, 15, weight = FontWeight.SemiBold, align = TextAlign.Center, lines = 1)
                        CalTxt(if (bn) n.meanBn else n.meanEn, 12, CalInk.muted, align = TextAlign.Center, lines = 1)
                        SourceLine(n.src, centre = true)
                    }
                }
                if (rows[r].size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item { Spacer(Modifier.height(22.dp)) }
    }
}

/** One name: its meaning and the ayah or hadith in which it stands. */
@Composable
internal fun NamePage(at: Int, go: (String) -> Unit, swap: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val s = IslamStore.settings
    val all = AllahNames.all
    val n = all[at.coerceIn(0, all.size - 1)]
    CalCard {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            NameText(n.arabic, 52, CalInk.green)
            CalTxt(if (bn) n.bn else n.en, 20, weight = FontWeight.SemiBold, align = TextAlign.Center)
            // v0.1.455: how it is said, with the signs of tajweed
            if (bn && s.showSay && n.exact.isNotEmpty()) SayTxt("উচ্চারণ: " + n.exact, 15, Modifier.padding(vertical = 2.dp), TextAlign.Center)
            CalTxt(if (bn) n.meanBn else n.meanEn, 15, align = TextAlign.Center)
            CalTxt(if (bn) n.en + " · " + n.meanEn else n.bn + " · " + n.meanBn, 12, CalInk.muted, align = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            IslamActs(nameMark(n), centre = true) {
                listOf(n.arabic, if (bn) n.bn + ": " + n.meanBn else n.en + ": " + n.meanEn, (if (n.fromQuran) t("Quran ", "কুরআন ") else t("Sahih, ", "সহিহ, ")) + IslamTexts.source(n.src, bn), "OneMate").joinToString("\n")
            }
        }
    }
    if (n.fromQuran) {
        val (surah, ayah) = n.src.drop(1).split(':').map { it.toInt() }
        var bangla by remember(n.src) { mutableStateOf<AyahText?>(null) }
        var english by remember(n.src) { mutableStateOf<AyahText?>(null) }
        LaunchedEffect(n.src, s.showBangla, s.showEnglish) {
            if (bn) QuranStore.ensureSay(context)
            if (s.showBangla) bangla = QuranStore.surah(context, 0, surah)?.getOrNull(ayah - 1)
            if (s.showEnglish) english = QuranStore.surah(context, 1, surah)?.getOrNull(ayah - 1)
        }
        CalHead(t("IN THE QURAN", "কুরআনে"))
        CalCard {
            ArabicText(QuranStore.ayahs(surah).getOrElse(ayah - 1) { "" }, s.arabicSize, true, Modifier.fillMaxWidth(), TextAlign.Center)
            if (bn && s.quranSay) QuranStore.sayings(surah).getOrNull(ayah - 1)?.let { SayTxt(it, s.textSize + 1, Modifier.fillMaxWidth().padding(top = 4.dp), TextAlign.Center) }
            bangla?.let { MeaningText(it.text, s.textSize, false, Modifier.fillMaxWidth().padding(top = 7.dp)) }
            english?.let { MeaningText(it.text, s.textSize, true, Modifier.fillMaxWidth().padding(top = 7.dp)) }
            Row(Modifier.fillMaxWidth().padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SourceLine(n.src)
                    if (bangla != null || english != null) CalTxt("Rowwad Translation Center · QuranEnc.com", 11, CalInk.muted, lines = 1)
                }
                CalButton(t("Open the ayah", "আয়াতটি খুলুন")) { go("surah:$surah:$ayah") }
            }
        }
    } else {
        CalHead(t("IN THE HADITH", "হাদিসে"))
        CalCard {
            ArabicText(n.hadith, s.arabicSize - 2, false, Modifier.fillMaxWidth(), TextAlign.Center)
            if (bn && s.showSay) SayTxt(n.sayBn, s.textSize + 1, Modifier.fillMaxWidth().padding(top = 4.dp), TextAlign.Center)
            CalTxt(if (bn) n.textBn else n.textEn, s.textSize, modifier = Modifier.fillMaxWidth().padding(top = 7.dp), align = TextAlign.Center)
            SourceLine(n.src, Modifier.fillMaxWidth().padding(top = 7.dp), centre = true)
        }
    }
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(36.dp).calBox(RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { SvgIcon(IslamIcons.speech, 20.dp, CalInk.accent, 2f) }
            Column(Modifier.weight(1f)) {
                CalTxt(t("Allah has ninety-nine names. Whoever keeps them in mind enters Paradise.", "আল্লাহর নিরানব্বইটি নাম আছে। যে সেগুলো মুখস্থ রাখবে, সে জান্নাতে যাবে।"), 13)
                SourceLine("B7392 M2677", Modifier.padding(top = 2.dp))
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (at > 0) CalButton("‹  " + all[at - 1].let { if (bn) it.bn else it.en }, Modifier.weight(1f), height = 44) { swap("name:${at - 1}") }
        if (at < all.size - 1) CalButton(all[at + 1].let { if (bn) it.bn else it.en } + "  ›", Modifier.weight(1f), height = 44) { swap("name:${at + 1}") }
    }
}

// ---- lessons --------------------------------------------------------------------------------------------------------

/** Learn the prayer, wudu, the night prayer, hajj and umrah: numbered steps, every one with its source. */
@Composable
internal fun LessonPage(which: String, now: ZonedDateTime, go: (String) -> Unit) {
    val bn = calBn
    val parts = IslamLessons.parts[which] ?: return
    var tab by rememberSaveable { mutableStateOf(0) }
    val part = parts[tab.coerceIn(0, parts.size - 1)]
    IslamChips(parts.map { if (bn) it.bn else it.en }, tab) { tab = it }
    if (which == "night" && tab == 0) NightCard(now)
    if (part.steps.isEmpty()) RakatTable(go)
    else CalCard { part.steps.forEachIndexed { i, step -> if (i > 0) CalDivider(); StepLine(i + 1, step, go) } }
    IslamNote(t("Only the Quran and sahih hadith. For your own case ask a scholar you trust.", "শুধু কুরআন ও সহিহ হাদিস থেকে। নিজের বিষয়ে বিশ্বস্ত আলেমকে জিজ্ঞেস করুন।"))
}

@Composable
private fun StepLine(number: Int, x: LessonStep, go: (String) -> Unit) {
    val bn = calBn
    val s = IslamStore.settings
    var open by rememberSaveable(x.en) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(CalInk.picked), contentAlignment = Alignment.Center) { CalTxt(CalText.num(number, bn), 13, CalInk.accent, FontWeight.SemiBold, lines = 1) }
        Column(Modifier.weight(1f)) {
            CalTxt(if (bn) x.bn else x.en, 15, weight = FontWeight.SemiBold)
            CalTxt(if (bn) x.textBn else x.textEn, s.textSize, modifier = Modifier.padding(top = 2.dp))
            if (x.arabic.isNotEmpty()) Said(x.arabic, if (bn) x.sayBn else x.sayEn, x.meanBn, x.meanEn, false)
            val dua = if (x.link.startsWith("d:")) (IslamTexts.duas + IslamTexts.zikr).firstOrNull { "d:" + it.id == x.link } else null
            if (dua != null && open) Said(dua.arabic, if (bn) dua.sayBn else dua.sayEn, dua.meanBn, dua.meanEn, dua.fromQuran)
            Row(Modifier.fillMaxWidth().padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                SourceLine(x.src, Modifier.weight(1f))
                if (dua != null) CalButton(if (open) t("Close", "বন্ধ") else t("Show the dua", "দোয়াটি দেখুন")) { open = !open }
                else if (x.link.startsWith("surah:")) CalButton(t("Open the surah", "সূরাটি খুলুন")) { go(x.link) }
            }
        }
    }
}

/** Words to say: the Arabic, how to say it and the meaning, by the reading settings. */
@Composable
private fun Said(arabic: String, say: String, meanBn: String, meanEn: String, quran: Boolean) {
    val s = IslamStore.settings
    val wide = Modifier.fillMaxWidth()
    ArabicText(arabic, (s.arabicSize - 2).coerceAtLeast(18), quran, wide.padding(top = 4.dp), TextAlign.Center)
    if (s.showSay) SayTxt(say, s.textSize + 1, wide.padding(top = 2.dp), TextAlign.Center)
    if (s.showBangla) CalTxt(meanBn, s.textSize, modifier = wide.padding(top = 5.dp), align = TextAlign.Center)
    if (s.showEnglish) CalTxt(meanEn, s.textSize, CalInk.muted, modifier = wide.padding(top = 4.dp), align = TextAlign.Center)
}

/** When the last third of this night begins, from the prayer times of the place. */
@Composable
private fun NightCard(now: ZonedDateTime) {
    val bn = calBn
    val today = now.toLocalDate()
    val day = IslamStore.day(today) ?: return
    val early = now.hour * 60 + now.minute < day.fajr
    // Before Fajr it is still the night of yesterday
    val from = if (early) (IslamStore.day(today.minusDays(1)) ?: return).minutes[4] else day.minutes[4]
    val to = (if (early) day.fajr else (IslamStore.day(today.plusDays(1)) ?: return).fajr) + 1440
    val third = to - (to - from) / 3
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).calBox(RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { SvgIcon(IslamIcons.night, 23.dp, CalInk.violet, 2f) }
            Column(Modifier.weight(1f)) {
                CalTxt(t("Last third of this night", "এ রাতের শেষ তৃতীয়াংশ"), 12, CalInk.muted)
                CalTxt(islamTime(third, bn) + " – " + islamTime(to, bn), 17, CalInk.accent, FontWeight.SemiBold)
                CalTxt(IslamStore.place().let { if (bn) it.bn else it.en }, 12, CalInk.muted, lines = 1)
            }
        }
    }
}

/** The rakats of the five prayers and of Jumu'ah. */
@Composable
private fun RakatTable(go: (String) -> Unit) {
    val bn = calBn
    fun n(v: Int) = if (v == 0) "–" else CalText.num(v, bn)
    CalCard {
        @Composable fun line(name: String, a: String, b: String, c: String, head: Boolean) = Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            CalTxt(name, if (head) 12 else 15, if (head) CalInk.muted else GColors.TextPrimary, FontWeight.SemiBold, Modifier.weight(1.3f), lines = 1)
            listOf(a, b, c).forEachIndexed { i, v ->
                CalTxt(v, if (head) 12 else if (i == 1) 18 else 15, if (head) CalInk.muted else if (i == 1) CalInk.accent else GColors.TextPrimary, if (i == 1 || head) FontWeight.SemiBold else FontWeight.Medium, Modifier.weight(1f), TextAlign.Center, 1)
            }
        }
        line("", t("Sunnah before", "আগে সুন্নত"), t("Fard", "ফরজ"), t("Sunnah after", "পরে সুন্নত"), true)
        listOf(
            t("Fajr", "ফজর") to intArrayOf(2, 2, 0), t("Dhuhr", "যোহর") to intArrayOf(4, 4, 2), t("Asr", "আসর") to intArrayOf(0, 4, 0),
            t("Maghrib", "মাগরিব") to intArrayOf(0, 3, 2), t("Isha", "এশা") to intArrayOf(0, 4, 2), t("Jumu'ah", "জুমা") to intArrayOf(0, 2, 4),
        ).forEach { (name, v) -> CalDivider(); line(name, n(v[0]), n(v[1]), n(v[2]), false) }
    }
    CalCard {
        listOf(
            Triple(t("Fard", "ফরজ"), t("Two rakats were made four at home; Maghrib is three.", "বাড়িতে থাকলে দুই রাকাত চার করা হয়েছে, মাগরিব তিন।"), "B3935 M1288 N1420"),
            Triple(t("Twelve sunnah rakats", "বারো রাকাত সুন্নত"), t("A house in Paradise is built for the one who prays them every day.", "যে প্রতিদিন এগুলো পড়ে, তার জন্য জান্নাতে ঘর বানানো হয়।"), "M728 B1180 B1182"),
            Triple(t("After Jumu'ah", "জুমার পরে"), t("Four rakats, or two at home.", "চার রাকাত, অথবা বাড়িতে দুই রাকাত।"), "M881 B937"),
        ).forEachIndexed { i, (title, text, src) ->
            if (i > 0) CalDivider()
            Column(Modifier.fillMaxWidth().padding(vertical = 9.dp)) {
                CalTxt(title, 14, weight = FontWeight.SemiBold)
                CalTxt(text, 13, modifier = Modifier.padding(top = 1.dp))
                SourceLine(src, Modifier.padding(top = 2.dp))
            }
        }
    }
    CalCard(Modifier.clip(RoundedCornerShape(18.dp)).clickable { go("night") }) {
        IslamRow(t("Witr and the night prayer", "বিতর ও রাতের নামাজ"), t("After Isha, one, three or five rakats", "এশার পরে, এক, তিন বা পাঁচ রাকাত")) { SvgIcon(CalIcons.right, 17.dp, CalInk.muted, 2.2f) }
    }
}

// ---- the signs of the pronunciation ---------------------------------------------------------------------------------

/** v0.1.456: the dashes of a long vowel belong to the word, so a line never ends in the middle of them. Only for drawing: copied text keeps the plain dash. */
internal fun oneWord(say: String): String = say.replace('-', '\u2011')

/** Arabic words in Bangla letters. */
@Composable
internal fun SayTxt(say: String, size: Int, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) {
    CalTxt(oneWord(say), size, sayInk, FontWeight.Medium, modifier, align)
}

/** v0.1.455: one sign of the pronunciation: the Arabic letter, the sign, how it is made, and a word with it. */
private class SaySign(val arabic: String, val sign: String, val how: String, val word: String)

/** v0.1.456: one of the seventeen places of the mouth from which the letters come (makhraj). */
private class SayPlace(val number: Int, val place: String, val letters: List<SaySign>)

/**
 * v0.1.456: the letters by their place. The places, the thick and the thin letters follow the books that the owner of the app gave for
 * this: Arabi Qaida 1 and 2 and Tajweed Shikkha, Dr. Muhammad Asadullah Al-Ghalib, Hadeeth Foundation Bangladesh (words of our own).
 * Every Arabic letter has a sign of its own.
 */
private val SAY_PLACES: List<Pair<String, List<SayPlace>>> = listOf(
    "মাখরাজ: মুখের ভেতরের ফাঁকা জায়গা" to listOf(
        SayPlace(1, "মুখের ফাঁকা জায়গা থেকে, বাতাসের সাথে", listOf(SaySign("ا و ي", "আ- ঊ ঈ", "টানের হরফ, এক আলিফ", "মা-লিকি, নূর, দীন"))),
    ),
    "মাখরাজ: গলা" to listOf(
        SayPlace(2, "গলার শুরু থেকে, একদম নিচের দিক", listOf(
            SaySign("ء", "’", "একটু ধাক্কা দিয়ে; শব্দের শুরুতে শুধু আ, ই, উ", "মু’মিন, আহ়াদ্"),
            SaySign("ه", "হ", "হালকা শ্বাসে", "হুওয়া, আল্ল-হ"),
        )),
        SayPlace(3, "গলার মাঝখান থেকে", listOf(
            SaySign("ع", "‘", "গলা চেপে", "‘আ-লামীন, না‘বুদু"),
            SaySign("ح", "হ়", "পরিষ্কার শ্বাস ঘষে", "রহ়ীম, আহ়াদ্"),
        )),
        SayPlace(4, "গলার শেষ থেকে, ওপরের দিক", listOf(
            SaySign("غ", "গ", "মোটা", "গফূর, গ-সিক্বিন"),
            SaySign("خ", "খ", "মোটা", "খলাক্ব্, খইর"),
        )),
    ),
    "মাখরাজ: জিহ্বা" to listOf(
        SayPlace(5, "জিহ্বার গোড়া ও ঠিক তার ওপরের তালু", listOf(SaySign("ق", "ক্ব", "মোটা", "ক্ব-লা, ক্বদীর"))),
        SayPlace(6, "তার একটু সামনে, ওপরের তালু", listOf(SaySign("ك", "ক", "পাতলা", "কাওছার, লাকা"))),
        SayPlace(7, "জিহ্বার মাঝখান ও ঠিক তার ওপরের তালু", listOf(
            SaySign("ج", "জ", "পাতলা", "জান্না-তি, জা----আ"),
            SaySign("ش", "শ", "বাতাস ছড়িয়ে", "শাকূর, মিঁন শার্‌রি"),
            SaySign("ي", "ইয়, ই", "পাতলা", "ইয়াওম, বাইত"),
        )),
        SayPlace(8, "জিহ্বার গোড়ার দিকের কিনারা ও ওপরের মাড়ির দাঁত", listOf(
            SaySign("ض", "য্ব", "মোটা, জ্ব-এর কাছাকাছি। “দ” পড়বেন না।", "আর্‌য্ব, য্ব----ল্লীন"),
        )),
        SayPlace(9, "জিহ্বার সামনের দিক ও ওপরের দাঁতের মাড়ি", listOf(SaySign("ل", "ল", "পাতলা, শুধু “আল্লাহ” শব্দে মোটা হয়", "লাকুম, ক্বুল"))),
        SayPlace(10, "একই জায়গা, নাকের সুরসহ", listOf(SaySign("ن", "ন", "পাতলা", "না-স, নূর"))),
        SayPlace(11, "জিহ্বার ডগা ও ওপরের দাঁতের মাড়ি", listOf(SaySign("ر", "র", "যবর ও পেশে মোটা, যেরে পাতলা", "রব্বি, রিজ়্‌ক্ব্"))),
        SayPlace(12, "জিহ্বার সামনের দিক ও ওপরের সামনের দাঁতের গোড়া", listOf(
            SaySign("ط", "ত্ব", "মোটা", "ত্বইয়্যিব্, স়ির-ত্ব্"),
            SaySign("د", "দ", "পাতলা", "দীন, আহ়াদ্"),
            SaySign("ت", "ত", "পাতলা", "তিল্‌কা, আঁন্‌তা"),
        )),
        SayPlace(13, "জিহ্বার আগা ও ওপরের সামনের দাঁতের আগা, নরম করে", listOf(
            SaySign("ظ", "জ্ব", "মোটা", "‘আজ্বীম, জ্ব-লিমীন"),
            SaySign("ذ", "য", "পাতলা", "যা-লিকা, আ‘ঊযু"),
            SaySign("ث", "ছ", "পাতলা", "ছুম্মা, কাওছার"),
        )),
        SayPlace(14, "জিহ্বার আগা ও নিচের সামনের দাঁতের কিনারা, শিসের মতো", listOf(
            SaySign("ص", "স়", "মোটা", "স়মাদ্, নাস়ীর"),
            SaySign("ز", "জ়", "পাতলা", "জ়াকা-হ, ‘আজ়ীজ়"),
            SaySign("س", "স", "পাতলা", "সালা-ম, না-স"),
        )),
    ),
    "মাখরাজ: ঠোঁট" to listOf(
        SayPlace(15, "নিচের ঠোঁটের ভেতরের দিক ও ওপরের সামনের দাঁতের আগা", listOf(SaySign("ف", "ফ", "পাতলা", "ফালাক্ব্, ফীহি"))),
        SayPlace(16, "দুই ঠোঁট", listOf(
            SaySign("ب", "ব", "ঠোঁটের ভেজা অংশ মিলিয়ে", "বিস্‌মি, রব্বি"),
            SaySign("م", "ম", "ঠোঁটের শুকনো অংশ মিলিয়ে", "মা-লিকি, লাহুম"),
            SaySign("و", "ওয়, ও", "ঠোঁট গোল করে, মাঝে একটু ফাঁক রেখে। “ভ” নয়।", "ওয়ালা-, ইয়াওম"),
        )),
    ),
    "মাখরাজ: নাক" to listOf(
        SayPlace(17, "নাকের ভেতরের বাঁশি", listOf(SaySign("نّ مّ", "ন্ন, ম্ম", "গুন্নাহ: নাকের সুর পুরো এক আলিফ", "ইন্না, ছুম্মা"))),
    ),
)

/**
 * v0.1.455, made complete in v0.1.456 after the three books: the rules by which the texts are written. The texts are made by these rules
 * from the marked Arabic text and compared with a separate tajweed marking of the whole Quran.
 */
private val SAY_SIGNS: List<Pair<String, List<SaySign>>> = listOf(
    "মোটা ও পাতলা (পোর ও বারীক)" to listOf(
        SaySign("خ ص ض ط\nظ غ ق", "৭টি", "এই হরফগুলো সব সময় মোটা। যবর বা আলিফ থাকলে আ-কার লেখা হয় না।", "ক্ব-লা, স়ির-ত্ব্, খলাক্ব্"),
        SaySign("رَ رُ", "র, রু", "র: যবর বা পেশে মোটা", "রহ়্‌মা-ন, রসূল"),
        SaySign("رِ", "রি", "র: যেরে পাতলা", "রিজ়্‌ক্ব্, ক্বরীব্"),
        SaySign("رْ", "র্", "সাকিন র: আগে যবর বা পেশ থাকলে মোটা, যের থাকলে পাতলা। যেরের পরে একই শব্দে মোটা হরফ এলে, আর সাময়িক যেরের পরেও মোটা।", "আর্‌য্ব, ফির্‌‘আওন, মির্‌স়-দা-"),
        SaySign("خَيْرْ", "র", "থামার সময়: আগে সাকিন ইয়া থাকলে পাতলা। অন্য সাকিন থাকলে তারও আগের স্বর দেখুন: যবর বা পেশে মোটা, যেরে পাতলা।", "খইর, ওয়াল ‘আস়্‌র, যিক্‌র"),
        SaySign("هُوَ الله", "ল্ল-", "“আল্লাহ” শব্দের লাম: আগে যবর বা পেশ থাকলে মোটা, আ-কার ছাড়া", "আল্ল-হু, হুওয়াল্ল-হু"),
        SaySign("بِالله", "ল্লা-", "আগে যের থাকলে পাতলা", "বিল্লা-হি, লিল্লা-হি"),
    ),
    "টান (মদ): যত দাগ, তত আলিফ" to listOf(
        SaySign("ا", "-", "এক আলিফ", "মা-লিকি, রব্বানা-"),
        SaySign("و ي", "ঊ, ঈ", "ঊ-কার ও ঈ-কার: এগুলোও এক আলিফ, দাগ ছাড়া", "রসূল, রহ়ীম"),
        SaySign("لَآ إِ", "---", "তিন আলিফ: টানের পরে আলাদা শব্দে হামযা (মুনফাসিল)", "লা--- ইলা-হা, ইন্না--- আ‘ত্বইনা-কাল"),
        SaySign("جَآءَ", "----", "চার আলিফ: একই শব্দে হামযা (মুত্তাসিল)", "জা----আ, উলা----ইকা"),
        SaySign("ضَآلّ", "----", "চার আলিফ: টানের পরে সাকিন বা তাশদীদ (লাযিম)", "য্ব----ল্লীন, আলিফ লা----ম মী----ম"),
        SaySign("ـَوْ ـَيْ", "ও, ই", "লীন: মাঝে টান নেই, থামলে এক বা দুই আলিফ", "ক্বুরাইশ, খওফ"),
        SaySign("ـِينْ", "ঈ, ঊ", "আয়াতের শেষে থামলে শেষের টান এক থেকে তিন আলিফ। পুরো পড়ায় মাপ একরকম রাখুন।", "‘আ-লামীন, নাস্‌তা‘ঈন"),
    ),
    "নূন সাকিন ও তানভীন" to listOf(
        SaySign("ت ث ج د\nذ ز س ش\nف ك", "আঁন", "ইখফা: নূন নাকের ভেতরে লুকিয়ে পড়ুন। অনুস্বর নয়।", "আঁন্‌তা, মিঁন শার্‌রি"),
        SaySign("ص ض ط\nظ ق", "আঁন", "ইখফা, নাকের সুর মোটা", "মিঁন ক্বব্‌লি, ইয়াঁন্‌স়ুরু"),
        SaySign("ب", "ম", "ইক্বলাব: নূন বদলে মীম, হালকা নাকের সুরে", "মিম বা‘দি"),
        SaySign("ي و", "ইঁ, ওঁ", "ইদগাম: নাকের সুরে মিলিয়ে পড়ুন", "মাইঁ ইয়া‘মাল, মিওঁ ওয়া-ক্ব্"),
        SaySign("م ن", "ম, ন", "ইদগাম: পরের হরফে মিলিয়ে, নাকের সুরে", "মিম মাসাদ্, মিন না-র"),
        SaySign("ل ر", "ল, র", "ইদগাম: পরের হরফে মিলিয়ে, নাকের সুর ছাড়া", "মির রব্বিহিম, মিল লাদুন্না-"),
        SaySign("ء ه ع\nح غ خ", "ন", "ইযহার: নূন স্পষ্ট করে, নাকের সুর ছাড়া", "মিন খওফ, আন্‌‘আম্‌তা"),
        SaySign("دُنْيَا", "ন্", "একই শব্দের ভেতরে ইয়া বা ওয়াও এলে মেলে না", "দুন্‌ইয়া-, স়িন্‌ওয়া-নুওঁ"),
        SaySign("ـٌ ٱ", "নি", "তানভীনের পরে সাকিন হরফ এলে ছোট “নি” দিয়ে মেলে। থামলে লাগে না।", "খইরুনিত্ব্‌মাআন্না"),
    ),
    "মীম সাকিন ও গুন্নাহ" to listOf(
        SaySign("مْ ب", "ম ব", "ইখফা: হালকা নাকের সুরে", "তার্‌মীহিম বিহ়িজা-রতিম"),
        SaySign("مْ م", "ম ম", "ইদগাম: মিলিয়ে, নাকের সুরে", "লাহুম মা-"),
        SaySign("مْ", "ম", "বাকি সব হরফে ইযহার: স্পষ্ট। পরে ওয়াও বা ফা এলে বেশি খেয়াল রাখুন।", "লাকুম দীনুকুম, লাহুম ফীহা-"),
        SaySign("غُنّة", "আঁ", "ন্ন ও ম্ম-তে নাকের সুর পুরো এক আলিফ। ইখফা, ইক্বলাব ও ইদগামে তার চেয়ে একটু কম।", "ইন্না, আঁন্‌তা"),
    ),
    "সাকিন, ক্বলক্বলা ও তাশদীদ" to listOf(
        SaySign("سْ", "স্", "সাকিন: স্বর ছাড়া, আগের হরফের সাথে মিলিয়ে", "নাস্‌তা‘ঈন"),
        SaySign("ق ط", "ক্ব্, ত্ব্", "ক্বলক্বলা, মোটা: সাকিনে ও থামলে হালকা প্রতিধ্বনি", "ফালাক্ব্, মুহ়ীত্ব্"),
        SaySign("ب ج د", "ব্, জ্, দ্", "ক্বলক্বলা, পাতলা", "আহ়াদ্, হ়াত্বাব্"),
        SaySign("حَقّ", "ক্‌ক্ব্", "তাশদীদওয়ালা হরফে থামলে প্রতিধ্বনি সবচেয়ে জোরে", "হ়াক্‌ক্ব্, তাব্ব্"),
        SaySign("بّ", "ব্ব", "তাশদীদ: হরফটি দুইবার", "রব্বি, ইয়্যা-কা"),
    ),
    "থামা" to listOf(
        SaySign("ۚ", ",", "এখানে থামা যায়। থামলে শেষের ছোট স্বর পড়বেন না।", "রহ়ীম, ফীহ"),
        SaySign("ة", "হ", "গোল তা থামলে হ হয়", "রহ়্‌মাহ, ক্ব-রি‘আহ"),
        SaySign("ـًا", "-", "দুই যবরে থামলে নূন পড়ে না, এক আলিফ টান", "তাওওয়া-বা-, আফ্‌ওয়া-জা-"),
        SaySign("سكتة", "(সাকতা)", "শ্বাস না ছেড়ে একটু থেমে আবার পড়ুন। কুরআনে চার জায়গায়।", "মান (সাকতা) র-ক্ব্"),
        SaySign("إشمام", "(ইশমাম)", "নাকের সুরের সময় ঠোঁট পেশের মতো গোল করুন। শুধু সূরা ইউসুফের ১১ আয়াতে।", "তা’মান্না- (ইশমাম)"),
    ),
)

/** One line of the page of signs: the Arabic, the sign, a word with it, and how it is made. */
@Composable
private fun SignLine(x: SaySign) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ArabicText(x.arabic, if ('\n' in x.arabic) 14 else if (x.arabic.length > 8) 16 else 20, false, Modifier.width(72.dp), TextAlign.Center)
        CalTxt(oneWord(x.sign), if (x.sign.length > 7) 12 else if (x.sign.length > 5) 15 else 18, sayInk, FontWeight.SemiBold, Modifier.width(56.dp), TextAlign.Center, 1)
        Column(Modifier.weight(1f)) {
            SayTxt(x.word, 15)
            CalTxt(x.how, 12, CalInk.muted)
        }
    }
}

@Composable
internal fun SignsPage() {
    SAY_PLACES.forEach { (head, places) ->
        CalHead(head)
        CalCard {
            places.forEachIndexed { i, p ->
                if (i > 0) { Spacer(Modifier.height(4.dp)); CalDivider(); Spacer(Modifier.height(8.dp)) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    CalTxt(CalText.num(p.number, true), 13, CalInk.accent, FontWeight.SemiBold)
                    CalTxt(p.place, 13, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
                }
                p.letters.forEach { SignLine(it) }
            }
        }
    }
    SAY_SIGNS.forEachIndexed { n, (head, signs) ->
        CalHead(head)
        CalCard { signs.forEachIndexed { i, x -> if (i > 0) CalDivider(); SignLine(x) } }
        if (n == 0) IslamNote("মোটা পড়তে মুখ গোল করবেন না, স্বাভাবিক রেখে ভারী স্বরে পড়ুন।\nশব্দের ভেতরে ছোট স্বর বাদ পড়ার ভয় থাকলে মোটা হরফেও আ-কার দেওয়া আছে: খলাক্বা, বারাকা-ত, নূরাঁন। সেটিও মোটা, টান ছাড়া।")
        if (n == 1) IslamNote("এক আলিফ একটি স্বাভাবিক শ্বাসের সমান।\nআরব ক্বারীরা মুনফাসিল ও মুত্তাসিল ৪ থেকে ৫ হরকত, লাযিম ৬ হরকত টানেন (২ হরকতে এক আলিফ)। যাঁর কাছে শুনে শিখছেন, তাঁর মাপেই পড়ুন।")
    }
    IslamNote("নিয়মগুলো মিলিয়ে নেওয়া হয়েছে “আরবী ক্বায়েদা” ১ম ও ২য় ভাগ এবং “তাজবীদ শিক্ষা” বই থেকে: ড. মুহাম্মাদ আসাদুল্লাহ আল-গালিব, হাদীছ ফাউণ্ডেশন বাংলাদেশ। বাংলা চিহ্নগুলো এই অ্যাপের।")
    IslamNote("বাংলা অক্ষরে আরবির সব উচ্চারণ হুবহু আসে না। তাই আরবি দেখে, শিক্ষকের কাছে শুনে পড়া শিখুন।")
}

/** The card under a surah that says what the pronunciation is for; a tap opens the signs. */
@Composable
internal fun SayNote(onSigns: () -> Unit) {
    CalCard(Modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onSigns)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            SvgIcon(IslamIcons.info, 20.dp, CalInk.accent, 2f)
            CalTxt("উচ্চারণ শুধু শেখার সাহায্যে। বাংলা অক্ষরে আরবির সব উচ্চারণ ঠিকমতো আসে না, তাই আরবি দেখে পড়া শিখুন।", 12, CalInk.muted, modifier = Modifier.weight(1f))
            SvgIcon(CalIcons.right, 17.dp, CalInk.muted, 2.1f)
        }
    }
}
