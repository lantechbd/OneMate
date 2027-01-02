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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.data.AyahText
import com.lantechbd.onemate.data.Hadith
import com.lantechbd.onemate.data.HadithStore
import com.lantechbd.onemate.data.IslamStore
import com.lantechbd.onemate.data.QuranStore
import com.lantechbd.onemate.engine.AllahNames
import com.lantechbd.onemate.engine.BanglaFind
import com.lantechbd.onemate.engine.HadithBooks
import com.lantechbd.onemate.engine.IslamText
import com.lantechbd.onemate.engine.IslamTexts
import com.lantechbd.onemate.engine.QuranInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

// ---------------------------------------------------------------------------------------------
// v0.1.452: the reading pages of the Islam page: zikr, duas, the Quran, hadith and the search
// ---------------------------------------------------------------------------------------------

/** A dua or zikr as plain text for copying and sharing, in the languages that are switched on. */
private fun plainText(d: IslamText): String {
    val s = IslamStore.settings
    val bn = calBn
    return listOfNotNull(
        if (bn) d.bn else d.en, d.arabic, if (s.showSay) (if (bn) d.sayBn else d.sayEn) else null, if (s.showBangla) d.meanBn else null, if (s.showEnglish) d.meanEn else null,
        (if (d.fromQuran) t("Quran ", "কুরআন ") else t("Sahih, ", "সহিহ, ")) + IslamTexts.source(d.src, bn), "OneMate",
    ).joinToString("\n")
}

/** How to say it and what it means, for an opened dua or zikr. */
@Composable
private fun ColumnScope.SayAndMean(d: IslamText) {
    val s = IslamStore.settings
    val middle = Modifier.fillMaxWidth()
    if (s.showSay) SayTxt(if (calBn) d.sayBn else d.sayEn, s.textSize + 1, middle.padding(top = 2.dp), TextAlign.Center)
    if (s.showBangla) CalTxt(d.meanBn, s.textSize, modifier = middle.padding(top = 6.dp), align = TextAlign.Center)
    if (s.showEnglish) CalTxt(d.meanEn, s.textSize, CalInk.muted, modifier = middle.padding(top = 4.dp), align = TextAlign.Center)
}

/** Zikr with how many times it is said. There is no counter: it is counted on the fingers. */
@Composable
internal fun ZikrPage() {
    val bn = calBn
    val s = IslamStore.settings
    var tab by rememberSaveable { mutableStateOf(0) }
    var open by rememberSaveable { mutableStateOf("") }
    IslamChips(listOf(t("After prayer", "নামাজের পরে"), t("Morning", "সকাল"), t("Evening", "সন্ধ্যা"), t("Any time", "যেকোনো সময়")), tab) { tab = it; open = "" }
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).calBox(RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) { SvgIcon(IslamIcons.hand, 22.dp, CalInk.violet, 1.9f) }
            Column(Modifier.weight(1f)) {
                CalTxt(t("Count on your fingers", "আঙুলে গুনুন"), 14, weight = FontWeight.SemiBold)
                CalTxt(t("The Prophet ﷺ was seen counting tasbih on his fingers.", "নবী ﷺ-কে আঙুলে তাসবিহ গুনতে দেখা গেছে।"), 12, CalInk.muted)
                SourceLine("D1502")
            }
        }
    }
    CalCard {
        IslamTexts.zikr.filter { it.tab == tab }.forEachIndexed { i, z ->
            if (i > 0) CalDivider()
            val on = open == z.id
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { open = if (on) "" else z.id }.padding(vertical = 9.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (z.count.isNotEmpty()) {
                            CalTxt(z.count.map { if (bn && it in '0'..'9') '০' + (it - '0') else it }.joinToString(""), 20, CalInk.accent, FontWeight.SemiBold, lines = 1)
                            CalTxt(if (z.count == "1") t("time", "বার") else t("times", "বার"), 11, CalInk.muted, FontWeight.SemiBold, lines = 1)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        CalTxt(if (bn) z.bn else z.en, 14, weight = FontWeight.SemiBold)
                        SourceLine(z.src)
                    }
                    SvgIcon(if (on) IslamIcons.up else CalIcons.down, 18.dp, CalInk.muted, 2.2f)
                }
                if (s.showArabic) ArabicText(z.arabic, (s.arabicSize - 4).coerceAtLeast(17), false, Modifier.fillMaxWidth())
                if (on) {
                    SayAndMean(z)
                    Spacer(Modifier.height(10.dp))
                    IslamActs("d:" + z.id, centre = true) { plainText(z) }
                }
            }
        }
    }
    IslamNote(t("Tap a line to see how to say it and its meaning.", "উচ্চারণ ও অর্থ দেখতে লাইনে চাপুন।"))
}

/** The duas by group; the favourites have their own tab. */
@Composable
internal fun DuasPage() {
    var tab by rememberSaveable { mutableStateOf(0) }
    var open by rememberSaveable { mutableStateOf("sleep") }
    IslamChips(listOf(t("Daily", "প্রতিদিন"), t("From the Quran", "কুরআন থেকে"), t("Prayer", "নামাজ"), "♡"), tab) { tab = it; open = "" }
    LanguageChips()
    val marks = IslamStore.marks
    val list = when (tab) {
        3 -> (IslamTexts.duas + IslamTexts.zikr).filter { "d:" + it.id in marks }
        else -> IslamTexts.duas.filter { it.tab == intArrayOf(0, 2, 1)[tab] }
    }
    if (list.isEmpty()) { IslamNote(t("Press the heart under a dua to keep it here.", "দোয়ার নিচের হার্ট চিহ্নে চাপলে এখানে থাকবে।")); return }
    CalCard { list.forEachIndexed { i, d -> if (i > 0) CalDivider(); DuaLine(d, open == d.id) { open = if (open == d.id) "" else d.id } } }
    IslamNote(t("Only the Quran and sahih hadith. Every line shows where it comes from.", "শুধু আল-কুরআন ও সহিহ হাদিস। প্রতিটির সূত্র দেওয়া আছে।"))
}

@Composable
private fun DuaLine(d: IslamText, on: Boolean, onToggle: () -> Unit) {
    val s = IslamStore.settings
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onToggle).padding(vertical = 11.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                CalTxt(if (calBn) d.bn else d.en, 14, weight = FontWeight.SemiBold)
                if (!on) SourceLine(d.src)
            }
            SvgIcon(if (on) IslamIcons.up else CalIcons.down, 18.dp, CalInk.muted, 2.2f)
        }
        if (on) {
            if (s.showArabic) ArabicText(d.arabic, s.arabicSize, d.fromQuran, Modifier.fillMaxWidth().padding(top = 4.dp), TextAlign.Center)
            SayAndMean(d)
            SourceLine(d.src, Modifier.fillMaxWidth().padding(top = 7.dp), centre = true)
            Spacer(Modifier.height(11.dp))
            IslamActs("d:" + d.id, centre = true) { plainText(d) }
        }
    }
}

// ---- the Quran ------------------------------------------------------------------------------------------------------

/** The surahs, the paras and the kept ayahs. */
@Composable
internal fun QuranListPage(go: (String) -> Unit) {
    val bn = calBn
    var tab by rememberSaveable { mutableStateOf(0) }
    val last = IslamStore.lastRead
    val marks = IslamStore.marks.filter { it.startsWith("a:") }.mapNotNull { m -> m.split(':').mapNotNull { it.toIntOrNull() }.takeIf { it.size == 2 && it[0] in 1..114 } }.reversed()
    fun name(surah: Int) = QuranInfo.surahs[surah - 1].let { if (bn) it.bn else it.en }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (last != null) item {
            CalCard(Modifier.padding(top = 4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(42.dp).calBox(RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { SvgIcon(IslamIcons.book, 22.dp, CalInk.green, 2f) }
                    Column(Modifier.weight(1f)) {
                        CalTxt(t("Where you stopped", "যেখানে থেমেছিলেন"), 12, CalInk.muted)
                        CalTxt(name(last.first) + t(", ayah ", ", আয়াত ") + CalText.num(last.second, bn), 15, weight = FontWeight.SemiBold)
                    }
                    CalButton(t("Read", "পড়ুন")) { go("surah:${last.first}:${last.second}") }
                }
            }
        }
        item { IslamChips(listOf(t("Surah", "সূরা"), t("Para", "পারা"), t("Saved", "সংরক্ষিত")), tab) { tab = it } }
        when (tab) {
            0 -> items(114) { i ->
                val x = QuranInfo.surahs[i]
                QuranRow(CalText.num(x.number, bn), name(x.number), CalText.num(x.ayahs, bn) + t(" ayahs", " আয়াত") + " · " + if (x.meccan) t("Makki", "মাক্কি") else t("Madani", "মাদানি"), x.arabic) { go("surah:${x.number}:1") }
            }
            1 -> items(30) { i ->
                val p = QuranInfo.paras[i]
                QuranRow(CalText.num(p.number, bn), if (bn) p.bn else p.en, name(p.surah) + " " + CalText.num(p.surah, bn) + ":" + CalText.num(p.ayah, bn), "") { go("surah:${p.surah}:${p.ayah}") }
            }
            else -> if (marks.isEmpty()) item { IslamNote(t("Tap an ayah, then the small mark, to keep it here.", "আয়াতে চাপুন, তারপর ছোট চিহ্নে চাপলে এখানে থাকবে।")) }
            else items(marks.size) { i ->
                val (surah, ayah) = marks[i]
                QuranRow(CalText.num(i + 1, bn), name(surah) + ", " + CalText.num(ayah, bn), "", QuranStore.ayahs(surah).getOrElse(ayah - 1) { "" }.split(' ').take(3).joinToString(" ")) { go("surah:$surah:$ayah") }
            }
        }
        item { IslamNote(t("114 surahs · 6,236 ayahs", "১১৪টি সূরা · ৬,২৩৬টি আয়াত") + if (tab == 1) "\n" + t("The paras begin as in the prints of Bangladesh.", "পারা বাংলাদেশের ছাপা কুরআনের মতো ভাগ করা।") else ""); Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun QuranRow(number: String, name: String, under: String, arabic: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().calBox(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        NumberBox(number, false)
        Column(Modifier.weight(1f)) {
            CalTxt(name, 15, weight = FontWeight.SemiBold, lines = 1)
            if (under.isNotEmpty()) CalTxt(under, 12, CalInk.muted, lines = 1)
        }
        if (arabic.isNotEmpty()) ArabicText(arabic, 18, true)
    }
}

@Composable
private fun NumberBox(number: String, lit: Boolean) {
    Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(if (lit) CalInk.today else CalInk.picked), contentAlignment = Alignment.Center) {
        CalTxt(number, if (number.length > 2) 12 else 13, if (lit) CalInk.onToday else CalInk.accent, FontWeight.SemiBold, lines = 1)
    }
}

/** One surah in the chosen languages. It opens at [start]; the place is kept when the page is left. */
@Composable
internal fun SurahPage(surah: Int, start: Int, onSigns: () -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val s = IslamStore.settings
    val info = QuranInfo.surahs[surah - 1]
    val arabic = remember(surah, QuranStore.arabic) { QuranStore.ayahs(surah) }
    var bangla by remember(surah) { mutableStateOf<List<AyahText>?>(null) }
    var english by remember(surah) { mutableStateOf<List<AyahText>?>(null) }
    var missing by remember(surah) { mutableStateOf(false) }
    var again by remember { mutableStateOf(0) }
    val saying = bn && s.quranSay && s.showArabic
    val say = remember(surah, QuranStore.say) { QuranStore.sayings(surah) }
    LaunchedEffect(saying) { if (saying) QuranStore.ensureSay(context) }
    LaunchedEffect(surah, s.showBangla, s.showEnglish to again) {
        missing = false
        if (s.showBangla && bangla == null) { bangla = QuranStore.surah(context, 0, surah); if (bangla == null) missing = true }
        if (s.showEnglish && english == null) { english = QuranStore.surah(context, 1, surah); if (english == null) missing = true }
        if (!missing) QuranStore.learnVersion(context)
    }
    var open by remember(surah) { mutableStateOf(start) }
    // Two items stand before the first ayah
    val list = rememberLazyListState(if (start > 1) start + 1 else 0)
    DisposableEffect(surah) { onDispose { IslamStore.keepRead(context, surah, (list.firstVisibleItemIndex - 1).coerceIn(1, info.ayahs)) } }
    fun text(i: Int): String = listOfNotNull(
        if (s.showArabic) arabic.getOrNull(i) else null, if (saying) say.getOrNull(i) else null, if (s.showBangla) bangla?.getOrNull(i)?.text else null, if (s.showEnglish) english?.getOrNull(i)?.text else null,
        (if (bn) info.bn else info.en) + " " + CalText.num(surah, bn) + ":" + CalText.num(i + 1, bn) + (if (s.showBangla || s.showEnglish) " · QuranEnc.com" else ""),
    ).joinToString("\n")

    LazyColumn(Modifier.fillMaxSize(), state = list, verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item { LanguageChips(quran = true) }
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalTxt(CalText.num(info.ayahs, bn) + t(" ayahs", " আয়াত") + " · " + if (info.meccan) t("Makki", "মাক্কি") else t("Madani", "মাদানি"), 12, CalInk.muted)
                    if (saying) CalTxt("উচ্চারণের চিহ্ন ›", 12, CalInk.accent, FontWeight.SemiBold, Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onSigns).padding(4.dp))
                }
                if (surah != 1 && surah != 9) ArabicText(QuranInfo.BISMILLAH, s.arabicSize, true, align = TextAlign.Center)
                if (!missing && (s.showBangla && bangla == null || s.showEnglish && english == null)) CalTxt(t("The translation is coming…", "অনুবাদ আসছে…"), 12, CalInk.muted)
                if (missing) Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalTxt(t("The translation needs the internet once.", "অনুবাদের জন্য একবার ইন্টারনেট লাগবে।"), 12, CalInk.red)
                    CalButton(t("Try again", "আবার চেষ্টা")) { again++ }
                }
            }
        }
        items(info.ayahs) { i ->
            val on = open == i + 1
            val mark = "a:$surah:${i + 1}"
            Column(Modifier.fillMaxWidth().calBox(RoundedCornerShape(16.dp)).clickable { open = if (on) 0 else i + 1 }.padding(horizontal = 13.dp, vertical = 10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.padding(top = 8.dp)) { NumberBox(CalText.num(i + 1, bn), mark in IslamStore.marks) }
                    if (s.showArabic) ArabicText(arabic.getOrElse(i) { "" }, s.arabicSize, true, Modifier.weight(1f))
                    else Spacer(Modifier.weight(1f))
                }
                if (saying) say.getOrNull(i)?.let { SayTxt(it, s.textSize + 1, Modifier.fillMaxWidth().padding(top = 4.dp)) }
                if (s.showBangla) bangla?.getOrNull(i)?.let { a -> Translation(a, s.textSize, false, on) }
                if (s.showEnglish) english?.getOrNull(i)?.let { a -> Translation(a, s.textSize, true, on) }
                if (on) { Spacer(Modifier.height(10.dp)); IslamActs(mark) { text(i) } }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (surah > 1) CalButton("‹ " + QuranInfo.surahs[surah - 2].let { if (bn) it.bn else it.en }, Modifier.weight(1f), height = 42) { onOpen("surah:${surah - 1}:1") }
                    if (surah < 114) CalButton(QuranInfo.surahs[surah].let { if (bn) it.bn else it.en } + " ›", Modifier.weight(1f), height = 42) { onOpen("surah:${surah + 1}:1") }
                }
                if (saying) SayNote { onSigns() }
                IslamNote(t("Translation: Rowwad Translation Center, QuranEnc.com", "অনুবাদ: Rowwad Translation Center, QuranEnc.com") + "\n" +
                    listOf("বাংলা" to QuranStore.versions[0], "English" to QuranStore.versions[1]).filter { it.second.isNotEmpty() }.joinToString(" · ") { it.first + " " + it.second })
            }
        }
    }
}

/** A translation; its foot notes are shown while the ayah is open. */
@Composable
private fun Translation(a: AyahText, size: Int, soft: Boolean, open: Boolean) {
    MeaningText(a.text, size, soft, Modifier.fillMaxWidth().padding(top = 7.dp))
    if (open && a.notes.isNotEmpty()) CalTxt(a.notes, (size - 2).coerceAtLeast(10), CalInk.muted, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
}

// ---- hadith ---------------------------------------------------------------------------------------------------------

/** "Bukhari 13, Muslim 45"; a book without a known number is named alone. */
private fun hadithSource(h: Hadith, bn: Boolean): String {
    val named = h.refs.toMutableList()
    val extra = if (!h.both) emptyList() else listOf('B', 'M').filter { h.number(it) == null }.map { if (it == 'B') (if (bn) "বুখারি" else "Bukhari") else if (bn) "মুসলিম" else "Muslim" }
    val text = (listOf(IslamTexts.source(named.joinToString(" "), bn)) + extra).filter { it.isNotBlank() }.joinToString(", ")
    return text.ifEmpty { if (bn) h.fromBn else h.fromEn.ifEmpty { h.fromBn } }
}

@Composable
private fun HadithSourceLine(h: Hadith, modifier: Modifier = Modifier) {
    val green = CalInk.green
    BasicText(
        buildAnnotatedString {
            withStyle(SpanStyle(color = green, fontWeight = FontWeight.SemiBold)) { append(t("Sahih", "সহিহ")) }
            append(" · " + hadithSource(h, calBn))
        },
        modifier = modifier, style = TextStyle(color = CalInk.muted, fontSize = 12.sp, fontFamily = InterFamily),
    )
}

private fun hadithText(h: Hadith): String {
    val s = IslamStore.settings
    return listOfNotNull(
        if (s.showArabic) h.arabic else null, if (s.showBangla) h.bangla else null, if (s.showEnglish && h.english.isNotEmpty()) h.english else null,
        t("Sahih, ", "সহিহ, ") + hadithSource(h, calBn) + " · HadeethEnc.com",
    ).joinToString("\n\n")
}

/** One hadith: closed it is its title and source, open the full text. */
@Composable
private fun HadithCard(h: Hadith, open: Boolean, onToggle: () -> Unit) {
    val s = IslamStore.settings
    val bn = calBn
    Column(Modifier.fillMaxWidth().calBox(RoundedCornerShape(16.dp)).clickable(onClick = onToggle).padding(horizontal = 14.dp, vertical = 12.dp)) {
        if (!open) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                CalTxt(if (bn) h.titleBn.ifEmpty { h.bangla } else h.titleEn.ifEmpty { h.english.ifEmpty { h.titleBn } }, 14, weight = FontWeight.Medium, lines = 4)
                HadithSourceLine(h)
            }
            SvgIcon(CalIcons.down, 18.dp, CalInk.muted, 2.2f)
        } else {
            if (s.showArabic) ArabicText(h.arabic, (s.arabicSize - 3).coerceAtLeast(17), false, Modifier.fillMaxWidth())
            if (s.showBangla) MeaningText(h.bangla, s.textSize, false, Modifier.fillMaxWidth().padding(top = 8.dp))
            if (s.showEnglish) {
                if (h.english.isNotEmpty()) MeaningText(h.english, s.textSize, true, Modifier.fillMaxWidth().padding(top = 8.dp))
                else if (!s.showBangla) CalTxt(t("No English translation yet.", "ইংরেজি অনুবাদ এখনও নেই।"), 12, CalInk.muted)
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HadithSourceLine(h, Modifier.weight(1f))
                IslamActs("h:" + h.id) { hadithText(h) }
            }
        }
    }
}

/** What is being downloaded, with a stop button; or the button that starts it. */
@Composable
private fun DownloadCard() {
    val context = LocalContext.current
    val bn = calBn
    if (HadithStore.allComplete()) return
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                CalTxt(t("Read without the internet", "ইন্টারনেট ছাড়া পড়ুন"), 14, weight = FontWeight.SemiBold)
                CalTxt(
                    when {
                        HadithStore.allRunning -> t("Downloading, ", "নামছে, ") + CalText.num(HadithStore.items.size, bn) + t(" hadith saved", "টি হাদিস সংরক্ষিত")
                        HadithStore.failed -> t("It stopped. What is saved stays; press again to go on.", "থেমে গেছে। যা নেমেছে তা আছে, আবার চাপলে বাকিটা নামবে।")
                        else -> t("All topics once, better on Wi-Fi. ", "সব বিষয় একবারে, ওয়াই-ফাইয়ে ভালো। ") + CalText.num(HadithStore.items.size, bn) + t(" saved.", "টি আছে।")
                    },
                    12, CalInk.muted,
                )
            }
            if (HadithStore.allRunning) CalButton(t("Stop", "থামান")) { HadithStore.stop() } else CalButton(t("Download", "নামান")) { HadithStore.downloadAll(context) }
        }
    }
}

/** The opening page of the hadith: the two Sahih books first, then the topics. */
@Composable
internal fun HadithHomePage(today: LocalDate, go: (String) -> Unit) {
    val bn = calBn
    val day = remember(today, HadithStore.items.size) { HadithStore.ofDay(today.toEpochDay()) }
    var open by remember { mutableStateOf(false) }
    CalHead(t("HADITH OF THE DAY", "আজকের হাদিস"))
    HadithCard(day, open) { open = !open }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(
            listOf("book:B", t("Sahih al-Bukhari", "সহিহ বুখারি"), "صحيح البخاري", "97") to CalInk.green,
            listOf("book:M", t("Sahih Muslim", "সহিহ মুসলিম"), "صحيح مسلم", "56") to CalInk.accent,
        ).forEach { (w, ink) ->
            Column(
                Modifier.weight(1f).calBox(RoundedCornerShape(18.dp)).clickable { go(w[0]) }.padding(vertical = 14.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(Modifier.height(52.dp).clip(RoundedCornerShape(8.dp)).background(ink.copy(alpha = 0.12f)), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(5.dp).height(52.dp).background(ink))
                    Box(Modifier.width(40.dp), contentAlignment = Alignment.Center) { SvgIcon(IslamIcons.book, 22.dp, ink, 2f) }
                }
                Spacer(Modifier.height(5.dp))
                CalTxt(w[1], 15, weight = FontWeight.SemiBold, lines = 1)
                ArabicText(w[2], 14, false)
                CalTxt(CalText.num(w[3].toInt(), bn) + t(" chapters", "টি অধ্যায়"), 12, CalInk.muted, lines = 1)
            }
        }
    }
    DownloadCard()
    CalCard {
        CalLine(IslamIcons.two, CalInk.violet, t("In both books", "দুই কিতাবেই আছে"), t("Muttafaqun alayh", "মুত্তাফাকুন আলাইহি"), onClick = { go("group:both") }) { SvgIcon(CalIcons.right, 17.dp, CalInk.muted, 2.2f) }
        CalDivider()
        CalLine(IslamIcons.books, islamAmber, t("Sahih hadith of other books", "অন্য কিতাবের সহিহ হাদিস"), t("Abu Dawud, Tirmidhi, Nasai, Ibn Majah", "আবু দাউদ, তিরমিযি, নাসাঈ, ইবনে মাজাহ"), onClick = { go("group:other") }) { SvgIcon(CalIcons.right, 17.dp, CalInk.muted, 2.2f) }
        CalDivider()
        CalLine(IslamIcons.mark, CalInk.accent, t("Saved", "সংরক্ষিত"), "", onClick = { go("group:saved") }) { SvgIcon(CalIcons.right, 17.dp, CalInk.muted, 2.2f) }
    }
    CalHead(t("BY TOPIC", "বিষয় ধরে"))
    CalCard {
        val looks = mapOf(
            "faith" to (IslamIcons.lamp to islamAmber), "worship" to (IslamIcons.mosque to CalInk.accent), "quran" to (IslamIcons.book to CalInk.green), "dua" to (IslamIcons.heart to CalInk.red),
            "manners" to (IslamIcons.star to CalInk.violet), "virtues" to (IslamIcons.leaf to CalInk.green), "family" to (IslamIcons.people to CalInk.entry[5]), "trade" to (IslamIcons.bag to islamAmber), "life" to (CalIcons.note to CalInk.accent),
        )
        HadithStore.TOPICS.forEachIndexed { i, x ->
            if (i > 0) CalDivider()
            val (icon, ink) = looks[x.key] ?: (IslamIcons.book to CalInk.accent)
            CalLine(icon, ink, if (bn) x.bn else x.en, if (bn) x.underBn else x.underEn, onClick = { go("topic:" + x.key) }) { SvgIcon(CalIcons.right, 17.dp, CalInk.muted, 2.2f) }
        }
    }
    IslamNote(t("Only hadith graded sahih. Source: HadeethEnc.com", "শুধু সহিহ মানের হাদিস। সূত্র: HadeethEnc.com"))
}

/** The chapters of Bukhari or Muslim. */
@Composable
internal fun HadithBookPage(book: Char, go: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var query by rememberSaveable { mutableStateOf("") }
    val digits = query.trim().map { if (it in '০'..'৯') '0' + (it - '০') else it }.joinToString("").toIntOrNull()
    val all = HadithBooks.chapters(book)
    val key = BanglaFind.key(query)
    val shown = remember(query) { all.filter { c -> query.isBlank() || (if (digits != null) digits in c.from..c.to else BanglaFind.has(c.en, key) || BanglaFind.has(c.bn, key)) } }
    val counts = remember(HadithStore.items) { all.associate { it.number to HadithStore.chapter(book, it.from, it.to).size } }
    CalField(query, t("Chapter name or hadith number", "অধ্যায় বা হাদিস নম্বর লিখুন")) { query = it.take(40) }
    if (digits != null && shown.isNotEmpty()) CalButton(t("Open hadith $digits on sunnah.com", "sunnah.com-এ হাদিস ${CalText.num(digits, true)} খুলুন"), Modifier.fillMaxWidth(), height = 42) { context.openUrl(HadithBooks.hadithUrl(book, digits)) }
    DownloadCard()
    if (shown.isEmpty()) { IslamNote(t("Nothing found", "কিছু পাওয়া যায়নি")); return }
    CalCard {
        shown.forEachIndexed { i, c ->
            if (i > 0) CalDivider()
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { go("chapter:$book:${c.number}") }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                NumberBox(CalText.num(c.number, bn), false)
                Column(Modifier.weight(1f)) {
                    CalTxt(if (bn) c.bn else c.en, 14, weight = FontWeight.SemiBold, lines = 2)
                    CalTxt(
                        t("Hadith ", "হাদিস ") + CalText.num(c.from, bn) + " – " + CalText.num(c.to, bn) + ((counts[c.number] ?: 0).let { n -> if (n > 0) " · " + t("$n in the app", "অ্যাপে ${CalText.num(n, true)}টি") else "" }), 12, CalInk.muted, lines = 1,
                    )
                }
                SvgIcon(CalIcons.right, 17.dp, CalInk.muted, 2.2f)
            }
        }
    }
}

/** A list of hadith: a topic, a chapter of a book, or a group. */
@Composable
internal fun HadithListPage(at: String) {
    val context = LocalContext.current
    val bn = calBn
    val p = at.split(':')
    val topic = if (p[0] == "topic") HadithStore.TOPICS.firstOrNull { it.key == p[1] } else null
    val book = if (p[0] == "chapter") p[1][0] else ' '
    val chapter = if (p[0] == "chapter") HadithBooks.chapters(book)[p[2].toInt() - 1] else null
    var part by rememberSaveable { mutableStateOf(0) }
    var open by rememberSaveable { mutableStateOf(0) }
    val partId = topic?.parts?.get(part)?.id ?: -1
    LaunchedEffect(partId, HadithStore.ready) { if (partId > 0 && HadithStore.ready && !HadithStore.allRunning) HadithStore.open(context, partId) }
    val marks = IslamStore.marks
    val list: List<Hadith> = when {
        topic != null -> HadithStore.inPart(partId)
        chapter != null -> HadithStore.chapter(book, chapter.from, chapter.to)
        p[1] == "both" -> HadithStore.items.values.filter { it.both }.sortedBy { it.number('B') ?: 99999 }
        p[1] == "saved" -> HadithStore.items.values.filter { "h:" + it.id in marks }
        else -> HadithStore.items.values.filter { !it.inBook('B') && !it.inBook('M') }
    }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        if (topic != null && topic.parts.size > 1) item { IslamChips(topic.parts.map { if (bn) it.bn else it.en }, part) { part = it; open = 0 } }
        item { LanguageChips(say = false) }
        if (topic != null && !HadithStore.complete(partId)) item {
            val busy = HadithStore.busy == partId
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalTxt(
                    when {
                        busy && HadithStore.total > 0 -> t("Coming from HadeethEnc.com: ", "HadeethEnc.com থেকে আসছে: ") + CalText.num(HadithStore.done, bn) + " / " + CalText.num(HadithStore.total, bn)
                        busy || HadithStore.allRunning -> t("Coming from HadeethEnc.com…", "HadeethEnc.com থেকে আসছে…")
                        else -> t("This topic needs the internet once.", "এই বিষয়ের জন্য একবার ইন্টারনেট লাগবে।")
                    },
                    12, if (busy || HadithStore.allRunning) CalInk.muted else CalInk.red, modifier = Modifier.weight(1f),
                )
                if (!busy && !HadithStore.allRunning) CalButton(t("Try again", "আবার চেষ্টা")) { HadithStore.open(context, partId) }
            }
        }
        items(list.size, key = { list[it].id }) { i -> HadithCard(list[i], open == list[i].id || (chapter != null && open == 0 && i == 0)) { open = if (open == list[i].id || (chapter != null && open == 0 && i == 0)) -1 else list[i].id } }
        item {
            Column(Modifier.fillMaxWidth().padding(bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (list.isEmpty() && topic == null) IslamNote(if (p.getOrNull(1) == "saved") t("Open a hadith and press the small mark to keep it here.", "হাদিস খুলে ছোট চিহ্নে চাপলে এখানে থাকবে।") else t("No hadith of this part is in the app yet.", "এই অংশের হাদিস এখনও অ্যাপে নেই।"))
                if (topic == null && p.getOrNull(1) != "saved") DownloadCard()
                if (chapter != null) {
                    CalButton(t("Read the whole chapter on sunnah.com", "পুরো অধ্যায় sunnah.com-এ পড়ুন"), Modifier.fillMaxWidth(), height = 46) { context.openUrl(HadithBooks.chapterUrl(book, chapter.number)) }
                    IslamNote(t("The app holds selected hadith of the chapter.", "অ্যাপে এই অধ্যায়ের বাছাই করা হাদিস আছে।") + if (book == 'B') "\n" + t("Bangla can be chosen there.", "সেখানে বাংলা বেছে নেওয়া যায়।") else "")
                }
                IslamNote("HadeethEnc.com")
            }
        }
    }
}

// ---- search and reading settings --------------------------------------------------------------------------------------

/** Searches the surahs, the duas and zikr, the saved hadith and the saved translation of the Quran. */
@Composable
internal fun IslamSearchPage(go: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var query by rememberSaveable { mutableStateOf("") }
    var ayahs by remember { mutableStateOf<List<Triple<Int, Int, String>>>(emptyList()) }
    var open by rememberSaveable { mutableStateOf("") }
    val q = query.trim()
    LaunchedEffect(q, bn) {
        ayahs = emptyList()
        if (q.length >= 3) { delay(400L); ayahs = QuranStore.find(context, if (bn) 0 else 1, q, 30) }
    }
    val plain = q.map { if (it in '০'..'৯') '0' + (it - '০') else it }.joinToString("")
    // "2:255" goes straight to an ayah
    val place = Regex("^(\\d{1,3})\\s*[:.]\\s*(\\d{1,3})$").find(plain)?.let { m -> val a = m.groupValues[1].toInt(); val b = m.groupValues[2].toInt(); if (a in 1..114 && b in 1..QuranInfo.surahs[a - 1].ayahs) a to b else null }
    val key = BanglaFind.key(q)
    val surahKey = BanglaFind.name(q)
    val surahs = remember(q) { if (q.isEmpty()) emptyList() else QuranInfo.surahs.filter { it.number.toString() == plain || (surahKey.length > 1 && (surahKey in BanglaFind.name(it.bn) || it.number == 93 && surahKey in BanglaFind.name("আদ-দুহা"))) || BanglaFind.has(it.en, key) } }
    val names = remember(q) { if (key.length < 2) emptyList() else AllahNames.all.indices.filter { i -> AllahNames.all[i].let { n -> surahKey.length > 1 && (surahKey in BanglaFind.name(n.bn) || BanglaFind.said(n.exact).any { surahKey in it }) } || AllahNames.all[i].let { BanglaFind.has(it.meanBn, key) || BanglaFind.has(it.en, key) || BanglaFind.has(it.meanEn, key) } }.take(8) }
    val texts = remember(q) { if (q.length < 2) emptyList() else (IslamTexts.duas + IslamTexts.zikr).filter { d -> listOf(d.bn, d.en, d.sayBn, d.sayEn, d.meanBn, d.meanEn).any { BanglaFind.has(it, key) } || (surahKey.length > 2 && BanglaFind.said(d.sayBn).any { surahKey in it }) } }
    val hadith = remember(q, HadithStore.items) { if (q.length < 3) emptyList() else HadithStore.items.values.filter { BanglaFind.has(it.bangla, key) || BanglaFind.has(it.english, key) }.take(40) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CalField(query, t("A word, a surah, or 2:255", "একটি শব্দ, সূরা, বা ২:২৫৫")) { query = it.take(60) }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (place != null) item { QuranRow(CalText.num(place.first, bn), QuranInfo.surahs[place.first - 1].let { if (bn) it.bn else it.en } + ", " + CalText.num(place.second, bn), t("Open the ayah", "আয়াতটি খুলুন"), "") { go("surah:${place.first}:${place.second}") } }
            if (names.isNotEmpty()) item { CalHead(t("NAMES OF ALLAH", "আল্লাহর নাম")) }
            items(names.size) { i -> AllahNames.all[names[i]].let { x -> QuranRow(CalText.num(names[i] + 1, bn), if (bn) x.bn else x.en, if (bn) x.meanBn else x.meanEn, x.arabic) { go("name:${names[i]}") } } }
            if (surahs.isNotEmpty()) item { CalHead(t("SURAHS", "সূরা")) }
            items(surahs.size) { i -> surahs[i].let { x -> QuranRow(CalText.num(x.number, bn), if (bn) x.bn else x.en, CalText.num(x.ayahs, bn) + t(" ayahs", " আয়াত"), x.arabic) { go("surah:${x.number}:1") } } }
            if (texts.isNotEmpty()) item { CalHead(t("DUAS AND ZIKR", "দোয়া ও জিকির")) }
            items(texts.size) { i -> Column(Modifier.fillMaxWidth().calBox(RoundedCornerShape(14.dp)).padding(horizontal = 12.dp)) { DuaLine(texts[i], open == texts[i].id) { open = if (open == texts[i].id) "" else texts[i].id } } }
            if (ayahs.isNotEmpty()) item { CalHead(t("QURAN", "কুরআন")) }
            items(ayahs.size) { i ->
                val (surah, ayah, text) = ayahs[i]
                Column(Modifier.fillMaxWidth().calBox(RoundedCornerShape(14.dp)).clickable { go("surah:$surah:$ayah") }.padding(12.dp)) {
                    MeaningText(text, 14, false)
                    CalTxt(QuranInfo.surahs[surah - 1].let { if (bn) it.bn else it.en } + " " + CalText.num(surah, bn) + ":" + CalText.num(ayah, bn), 12, CalInk.accent, FontWeight.SemiBold)
                }
            }
            if (hadith.isNotEmpty()) item { CalHead(t("HADITH", "হাদিস")) }
            items(hadith.size) { i -> HadithCard(hadith[i], open == "h" + hadith[i].id) { open = if (open == "h" + hadith[i].id) "" else "h" + hadith[i].id } }
            item {
                val none = q.length >= 3 && place == null && surahs.isEmpty() && texts.isEmpty() && ayahs.isEmpty() && hadith.isEmpty()
                IslamNote((if (none) t("Nothing found.", "কিছু পাওয়া যায়নি।") + "\n" else "") + t("The Quran translation and hadith are searched as far as they are saved on the phone.", "কুরআনের অনুবাদ ও হাদিস ফোনে যতটুকু সংরক্ষিত, ততটুকুতেই খোঁজা হয়।"))
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** What is shown, how large, and what is saved for reading without the internet. */
@Composable
internal fun ReadingPage(onSigns: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bn = calBn
    val s = IslamStore.settings
    var busy by remember { mutableStateOf(false) }
    CalHead(t("SHOW", "যা দেখাবে"))
    CalCard {
        val lastOne = listOf(s.showArabic, s.showBangla, s.showEnglish).count { it } == 1
        IslamSwitch(t("Arabic", "আরবি"), "", s.showArabic) { if (it || !lastOne) IslamStore.save(context, s.copy(showArabic = it)) }
        CalDivider()
        IslamSwitch(t("Pronunciation in duas and zikr", "দোয়া ও জিকিরের উচ্চারণ"), "", s.showSay) { IslamStore.save(context, s.copy(showSay = it)) }
        if (bn) {
            CalDivider()
            IslamSwitch("কুরআনের উচ্চারণ", "বাংলা অক্ষরে, সব সময় আরবির নিচে", s.quranSay) { IslamStore.save(context, s.copy(quranSay = it)) }
            CalDivider()
            IslamRow("উচ্চারণের চিহ্ন", onClick = onSigns) { SvgIcon(CalIcons.right, 17.dp, CalInk.muted, 2.2f) }
        }
        CalDivider()
        IslamSwitch(t("Bangla translation", "বাংলা অনুবাদ"), "", s.showBangla) { if (it || !lastOne) IslamStore.save(context, s.copy(showBangla = it)) }
        CalDivider()
        IslamSwitch(t("English translation", "ইংরেজি অনুবাদ"), "", s.showEnglish) { if (it || !lastOne) IslamStore.save(context, s.copy(showEnglish = it)) }
    }
    CalHead(t("LETTER SIZE", "অক্ষরের আকার"))
    CalCard {
        IslamRow(t("Arabic", "আরবি")) { IslamStep(CalText.num(s.arabicSize, bn), "A−", "A+", { IslamStore.save(context, s.copy(arabicSize = (s.arabicSize - 2).coerceAtLeast(18))) }, { IslamStore.save(context, s.copy(arabicSize = (s.arabicSize + 2).coerceAtMost(44))) }) }
        CalDivider()
        IslamRow(t("Translation", "অনুবাদ")) { IslamStep(CalText.num(s.textSize, bn), "A−", "A+", { IslamStore.save(context, s.copy(textSize = (s.textSize - 1).coerceAtLeast(11))) }, { IslamStore.save(context, s.copy(textSize = (s.textSize + 1).coerceAtMost(24))) }) }
        CalDivider()
        ArabicText(QuranInfo.BISMILLAH, s.arabicSize, true, Modifier.fillMaxWidth(), TextAlign.Center)
    }
    CalHead(t("WITHOUT THE INTERNET", "ইন্টারনেট ছাড়া পড়া"))
    CalCard {
        IslamRow(t("Quran, Arabic", "কুরআন, আরবি"), t("Always in the app", "অ্যাপের ভেতরেই থাকে")) { SavedSign() }
        listOf(t("Quran, Bangla", "কুরআন, বাংলা"), t("Quran, English", "কুরআন, ইংরেজি")).forEachIndexed { l, name ->
            CalDivider()
            val n = QuranStore.saved[l]
            IslamRow(name, "QuranEnc.com " + QuranStore.versions[l] + if (n in 1..113) " · " + CalText.num(n, bn) + " / " + CalText.num(114, bn) else "") {
                when {
                    n >= 114 -> SavedSign()
                    QuranStore.loading == l -> CalButton(t("Stop", "থামান")) { QuranStore.stop() }
                    else -> CalButton(t("Download", "নামান")) { if (QuranStore.loading >= 0) islamToast(context, t("One download at a time.", "একবারে একটি নামানো যাবে।")) else QuranStore.download(context, l) }
                }
            }
        }
        CalDivider()
        IslamRow(t("Hadith, Bangla and English", "হাদিস, বাংলা ও ইংরেজি"), "HadeethEnc.com · " + CalText.num(HadithStore.items.size, bn) + t(" saved", "টি সংরক্ষিত")) {
            when {
                HadithStore.allComplete() -> SavedSign()
                HadithStore.allRunning -> CalButton(t("Stop", "থামান")) { HadithStore.stop() }
                else -> CalButton(t("Download", "নামান")) { HadithStore.downloadAll(context) }
            }
        }
        if (QuranStore.failed || HadithStore.failed) CalTxt(t("The download stopped. Check the internet and press Download again.", "নামানো থেমে গেছে। ইন্টারনেট দেখে আবার নামান চাপুন।"), 12, CalInk.red, modifier = Modifier.padding(bottom = 6.dp))
    }
    CalButton(if (busy) t("Looking…", "দেখা হচ্ছে…") else t("Look for a newer version", "নতুন সংস্করণ আছে কি না দেখুন"), Modifier.fillMaxWidth(), height = 42) {
        if (!busy) {
            busy = true
            scope.launch {
                val r = QuranStore.update(context)
                busy = false
                islamToast(context, when (r) { 0 -> t("The internet could not be reached.", "ইন্টারনেট পাওয়া যায়নি।"); 1 -> t("You have the newest version.", "আপনার কাছে নতুন সংস্করণই আছে।"); else -> t("A newer version is being downloaded.", "নতুন সংস্করণ নামানো হচ্ছে।") })
            }
        }
    }
}

@Composable
private fun SavedSign() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        SvgIcon(CalIcons.tick, 15.dp, CalInk.green, 2.8f)
        CalTxt(t("Saved", "সংরক্ষিত"), 13, CalInk.green, FontWeight.SemiBold, lines = 1)
    }
}
