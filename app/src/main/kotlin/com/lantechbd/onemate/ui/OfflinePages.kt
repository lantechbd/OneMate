package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.BookStore
import com.lantechbd.onemate.data.HadithStore
import com.lantechbd.onemate.data.Offline
import com.lantechbd.onemate.data.QuranStore
import com.lantechbd.onemate.engine.BookList
import com.lantechbd.onemate.engine.OfflineMath
import com.lantechbd.onemate.engine.QuranInfo

// ---------------------------------------------------------------------------------------------
// v0.1.457 (samples OneMate-Offline-1 and 2): read without the internet. The page of the first time, the page "Download" with everything that can
// be fetched (all at once, several, or one by one), what is coming now and what is on the phone.
// ---------------------------------------------------------------------------------------------

internal fun thingName(id: String): String {
    val rest = id.substringAfter(':')
    val bn = calBn
    return when (id.substringBefore(':')) {
        "quran" -> if (rest == "0") t("Bangla translation", "বাংলা অনুবাদ") else t("English translation", "ইংরেজি অনুবাদ")
        "surah" -> QuranInfo.surahs[rest.toInt() - 1].let { if (bn) it.bn else it.en }
        "hadith" -> HadithStore.TOPICS.firstOrNull { it.key == rest }?.let { if (bn) it.bn else it.en } ?: ""
        else -> BookList.find(rest)?.let { if (bn) it.shortBn else it.shortEn } ?: ""
    }
}

private fun thingUnder(id: String, short: Boolean = false): String {
    val rest = id.substringAfter(':')
    val bn = calBn
    return when (id.substringBefore(':')) {
        "quran" -> QuranStore.saved[rest.toInt()].let { n -> if (n in 1..113) dg(n, bn) + " / " + dg(114, bn) + t(" surahs", " সূরা") else t("114 surahs", "১১৪ সূরা") }
        "surah" -> t("Surah", "সূরা")
        "hadith" -> if (short) t("Hadith", "হাদিস") else HadithStore.TOPICS.firstOrNull { it.key == rest }?.let { if (bn) it.underBn else it.underEn } ?: ""
        else -> BookList.find(rest)?.let { b ->
            val n = BookStore.counts[b.id] ?: b.pages
            if (b.chart) (if (b.subject == "doa") t("Table of duas, one page", "দোয়ার চার্ট, এক পাতা") else t("One page", "এক পাতা"))
            else (if (b.sample) t("Sample, ", "নমুনা, ") else "") + if (n > 0) dg(n, bn) + t(" pages", " পৃষ্ঠা") else if (bn) b.writerBn else b.writerEn
        } ?: ""
    }
}

@Composable
private fun ThingSign(id: String) {
    when (id.substringBefore(':')) {
        "quran", "surah" -> SvgIcon(IslamIcons.book, 22.dp, Kc.green, 1.9f)
        "hadith" -> SvgIcon(IslamIcons.books, 22.dp, Kc.blue, 1.9f)
        else -> BookList.find(id.substringAfter(':'))?.let { b -> Box(Modifier.width(31.dp), contentAlignment = Alignment.Center) { BookCover(b, 28.dp) } }
    }
}

/** "১৪ MB-এর মধ্যে ৯ MB". */
internal fun doneOf(done: Long, all: Long): String = if (calBn) sizeText(all) + "-এর মধ্যে " + sizeText(done) else sizeText(done) + " of " + sizeText(all)

/** Why something stands still. */
internal fun waitWord(): String = when (Offline.why) {
    Offline.PAUSED -> t("Stopped", "থামানো আছে")
    Offline.NO_NET -> t("Waits for the internet", "ইন্টারনেটের অপেক্ষায়")
    Offline.WAITS_WIFI -> t("Waits for Wi-Fi", "ওয়াই-ফাইয়ের অপেক্ষায়")
    Offline.NO_ROOM -> t("Not enough room on the phone", "ফোনে জায়গা কম")
    Offline.NO_ANSWER -> t("Does not come now", "এখন নামছে না")
    else -> t("Waits", "অপেক্ষায়")
}

// ---- the first time ----

@Composable
internal fun OfflineFirstPage(onAll: () -> Unit, onChoose: () -> Unit, onLater: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 10.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(13.dp, Alignment.CenterHorizontally)) {
        listOf("tafseer_30" to 62, "salatur_rasool_sm" to 82, "nobider_1" to 62).forEach { (id, w) -> BookList.find(id)?.let { BookCover(it, w.dp) } }
    }
    Tx(t("Download once,\nread without the internet", "একবার নামিয়ে নিন,\nপরে ইন্টারনেট লাগবে না"), 21.0, 600, modifier = Modifier.fillMaxWidth(), line = 30.0, align = TextAlign.Center)
    Tx(
        t("The translations of the Quran, the hadith and the chosen books stay on the phone. The other books can be taken later.", "কুরআনের অনুবাদ, হাদিস আর বাছাই করা বই ফোনে থেকে যাবে। বাকি বই পরে ইচ্ছামতো নামানো যাবে।"),
        13.5, 500, Kc.soft, Modifier.fillMaxWidth().padding(horizontal = 8.dp), line = 21.0, align = TextAlign.Center,
    )
    Column(Modifier.fillMaxWidth().padding(start = 5.dp, end = 5.dp, top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        DeepBtn(t("Download these at once", "এগুলো একবারে নামান"), Modifier.fillMaxWidth(), BookIcons.load, onClick = onAll)
        DeepBtn(t("Choose one by one", "একটা একটা করে বেছে নিন"), Modifier.fillMaxWidth().padding(top = 11.dp), soft = true, onClick = onChoose)
        Tx(t("Not now", "এখন না"), 14.0, 600, Kc.muted, Modifier.padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onLater).padding(horizontal = 18.dp, vertical = 9.dp), line = 20.0)
    }
    PartHead(t("Always in the app", "যা নামাতে হয় না"))
    Column(Modifier.fillMaxWidth().kBox(20).padding(vertical = 5.dp)) {
        CardRow(t("Quran, Arabic and pronunciation", "কুরআন, আরবি ও উচ্চারণ"), t("114 surahs inside the app", "১১৪ সূরা অ্যাপের ভেতরেই"), 50, null, { SvgIcon(IslamIcons.book, 22.dp, Kc.green, 1.9f) })
        CardRow(t("Duas, zikr and learning prayer", "দোয়া, জিকির ও নামাজ শিক্ষা"), "", 44, null, { SvgIcon(IslamIcons.speech, 22.dp, Kc.violet, 1.9f) })
        CardRow(t("Prayer times and qibla", "নামাজের সময় ও কিবলা"), t("Counted by the phone itself", "ফোন নিজেই হিসাব করে"), 50, null, { SvgIcon(IslamIcons.minaret, 22.dp, Kc.amber, 1.9f) })
    }
}

// ---- the page "Download" ----

/** What is ticked; kept outside the page, because the blue button at the foot of the screen needs it too. */
internal class OfflinePick {
    var ids by mutableStateOf<Set<String>>(emptySet())
    var word by mutableStateOf(0)
    fun flip(id: String) { ids = if (id in ids) ids - id else ids + id }
}

@Composable
internal fun OfflinePage(pick: OfflinePick) {
    val context = LocalContext.current
    remember { Offline.ensure(context); true }
    LaunchedEffect(Unit) { QuranStore.ensure(context); HadithStore.ensure(context) }
    // v0.1.458: only the sizes of the chosen books are asked for, as the library is long
    LaunchedEffect(pick.ids) { BookStore.askSizes(context, pick.ids.filter { it.startsWith("book:") }.mapNotNull { BookList.find(it.substringAfter(':')) }) }
    WordRow(listOf(t("All", "সব"), t("To download", "নামানো বাকি"), t("On the phone", "ফোনে আছে")), pick.word) { pick.word = it }
    if (Offline.queue.isNotEmpty()) Running() else if (Offline.finished.isNotEmpty()) AllCame()
    val free = Offline.everything().filter { !Offline.has(it) && it !in Offline.queue }
    val ready = Offline.everything().filter { Offline.has(it) }
    if (pick.word != 2 && free.isNotEmpty()) {
        val all = free.all { it in pick.ids }
        Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { pick.ids = if (all) emptySet() else free.toSet() }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PickBox(all)
                Tx(t("Choose all", "সব বাছুন"), 14.0, 600, line = 20.0, lines = 1)
            }
            Row(Modifier.clip(RoundedCornerShape(10.dp)).clickable { Offline.setWifiOnly(context, !Offline.wifiOnly) }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tx(t("Wi-Fi only", "শুধু ওয়াই-ফাইয়ে"), 13.0, 500, Kc.soft, line = 19.0, lines = 1)
                SettingSwitch(Offline.wifiOnly)
            }
        }
    }
    if (pick.word != 2) {
        Group(t("Quran", "কুরআন"), "QuranEnc.com", listOf("quran:0", "quran:1").filter { it in free }, pick, 9, "")
        Group(t("Hadith", "হাদিস"), "HadeethEnc.com", HadithStore.TOPICS.map { "hadith:" + it.key }.filter { it in free }, pick, 2, t(" more topics", "টি বিষয়"))
        BookGroups(free.toSet(), pick)
        if (free.isEmpty() && Offline.queue.isEmpty()) IslamNote(t("Everything is on the phone.", "সবকিছু ফোনে নামানো আছে।"))
    }
    if (pick.word != 1) {
        if (ready.isEmpty()) { if (pick.word == 2) IslamNote(t("Nothing has been downloaded yet.", "এখনো কিছু নামানো হয়নি।")) }
        else {
            PartHead(t("On the phone", "নামানো শেষ"), sizeText(ready.sumOf { Offline.size(it) }))
            LongCard(ready, 12) { id ->
                CardRow(thingName(id), thingUnder(id, true), 52, null, { ThingSign(id) }) {
                    // v0.1.458: the tick alone; the word beside it cut the names of the books, and the heading says it already
                    SvgIcon(Ki.tick, 17.dp, Kc.green, 2.8f)
                    KIcon(Ki.bin, Kc.muted, 19, 30, 1.8f) { takeAway(context, id) }
                }
            }
        }
    }
    if (pick.ids.any { it in free }) Spacer(Modifier.height(74.dp))
}

/** The blue button at the foot of the screen while something is ticked. */
@Composable
internal fun BoxScope.OfflineFoot(pick: OfflinePick) {
    val context = LocalContext.current
    val list = Offline.everything().filter { it in pick.ids && !Offline.has(it) && it !in Offline.queue }
    if (list.isEmpty()) return
    val sheet = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    Box(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().shadow(14.dp, sheet, clip = false, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.10f)).clip(sheet).background(Kc.card)
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 17.dp),
    ) {
        val sum = sizeText(OfflineMath.sum(list.map { Offline.size(it) }))
        DeepBtn(t("Download the chosen ${list.size}", "বাছাই করা ${dg(list.size, true)}টি নামান") + if (sum.isEmpty()) "" else " · $sum", Modifier.fillMaxWidth(), BookIcons.load) { Offline.add(context, list); pick.ids = emptySet() }
    }
}

/** The box that is ticked; [half] = a part of what stands under it is chosen. */
@Composable
private fun PickBox(on: Boolean, half: Boolean = false) {
    Box(Modifier.width(22.dp).height(22.dp).clip(RoundedCornerShape(7.dp)).background(if (on || half) Kc.blue else if (WhiteLook.on) Color(0xFFE4E8EE) else Kc.track), contentAlignment = Alignment.Center) {
        if (on) SvgIcon(Ki.tick, 15.dp, Color.White, 3f) else if (half) SvgIcon(HALF, 15.dp, Color.White, 3f)
    }
}

private val HALF = listOf("M6 12h12")

/** A white card with a long list: the first lines at once, the others after a tap. */
@Composable
private fun LongCard(ids: List<String>, first: Int, line: @Composable (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val cut = ids.size > first + 2
    Column(Modifier.fillMaxWidth().kBox(20).padding(vertical = 5.dp)) {
        (if (open || !cut) ids else ids.take(first)).forEach { id -> key(id) { line(id) } }
        if (cut) MoreLine(open, if (calBn) "আরও ${dg(ids.size - first, true)}টি দেখান" else "Show ${ids.size - first} more") { open = !open }
    }
}

/** The blue line at the end of a card that shows more or fewer lines. */
@Composable
private fun MoreLine(open: Boolean, more: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 49.dp, end = 15.dp, top = 6.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Tx(if (open) t("Show fewer", "কম দেখান") else more, 13.0, 600, Kc.blue, line = 19.0, lines = 1)
        SvgIcon(if (open) Ki.up else Ki.down, 16.dp, Kc.blue, 2.2f)
    }
}

/**
 * v0.1.458: the books stand under their subjects, as the whole library would be one long list. The box takes or leaves a whole subject, a tap on its
 * name shows its books, and each of them can be taken by itself. The size of a book is asked from the site when its subject is opened.
 */
@Composable
private fun BookGroups(free: Set<String>, pick: OfflinePick) {
    val context = LocalContext.current
    val bn = calBn
    var open by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(open) { if (open.isNotEmpty()) BookStore.askSizes(context, BookList.inSubject(open)) }
    val parts = BookList.subjects.map { s -> s to BookList.inSubject(s.key).map { "book:" + it.id }.filter { it in free } }.filter { it.second.isNotEmpty() }
    if (parts.isEmpty()) return
    PartHead(t("Books", "বই"), dg(BookList.all.size, bn) + t("", "টি"))
    Column(Modifier.fillMaxWidth().kBox(20).padding(vertical = 5.dp)) {
        parts.forEach { (s, ids) ->
            key(s.key) {
                val taken = ids.count { it in pick.ids }
                val on = open == s.key
                val sum = sizeText(OfflineMath.sum(ids.map { Offline.size(it) }))
                CardRow(if (bn) s.bn else s.en, dg(ids.size, bn) + t(if (ids.size == 1) " book" else " books", "টি বই") + if (sum.isEmpty()) "" else " · $sum", 52, { open = if (on) "" else s.key }, {
                    Box(Modifier.clip(RoundedCornerShape(7.dp)).clickable { pick.ids = if (taken == ids.size) pick.ids - ids.toSet() else pick.ids + ids }) { PickBox(taken == ids.size, taken > 0) }
                }) { SvgIcon(if (on) Ki.up else Ki.down, 18.dp, Kc.muted, 2.1f) }
                if (on) Column(Modifier.fillMaxWidth().padding(start = 22.dp, bottom = 4.dp)) { ids.forEach { id -> key(id) { PickRow(id, pick) } } }
            }
        }
    }
}

/** One thing to take: its box, for a book its cover, and the size. */
@Composable
private fun PickRow(id: String, pick: OfflinePick) {
    val book = id.startsWith("book:")
    CardRow(thingName(id), thingUnder(id), if (book) 58 else 50, { pick.flip(id) }, {
        PickBox(id in pick.ids)
        if (book) ThingSign(id)
    }) { Tx(if (book) sizeText(Offline.size(id)) else "", 12.0, 500, Kc.muted, line = 17.0, lines = 1) }
}

@Composable
private fun Group(name: String, right: String, ids: List<String>, pick: OfflinePick, first: Int, more: String) {
    if (ids.isEmpty()) return
    var open by rememberSaveable { mutableStateOf(false) }
    PartHead(name, right)
    Column(Modifier.fillMaxWidth().kBox(20).padding(vertical = 5.dp)) {
        (if (open || ids.size <= first + 1) ids else ids.take(first)).forEach { id -> PickRow(id, pick) }
        if (ids.size > first + 1) MoreLine(open, if (calBn) "আরও " + dg(ids.size - first, true) + more else (ids.size - first).toString() + more) { open = !open }
    }
}

/** What is coming now: how many are done, the running one with its bar and those that wait. */
@Composable
private fun Running() {
    val context = LocalContext.current
    val bn = calBn
    val all = Offline.finished.size + Offline.queue.size
    val still = Offline.why != Offline.RUNS && !Offline.running
    Column(Modifier.fillMaxWidth().kBox(20).padding(start = 17.dp, end = 17.dp, top = 15.dp, bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Tx(t("${Offline.finished.size} of $all done", "${dg(all, true)}টির ${dg(Offline.finished.size, true)}টি নামানো শেষ"), 17.0, 600, line = 25.0, lines = 1)
                val sizes = (Offline.finished + Offline.queue).map { Offline.size(it) }
                val whole = OfflineMath.sum(sizes)
                Tx(if (still) waitWord() else if (whole > 0L) doneOf(Offline.finished.sumOf { Offline.size(it) } + Offline.bytes, whole) else t("Downloading", "নামছে"), 12.0, 500, if (still) Kc.amber else Kc.muted, line = 17.0, lines = 1)
            }
            if (still) DeepBtn(t("Go on", "চালিয়ে যান"), soft = true, height = 36, size = 13.5) { Offline.resume(context) } else DeepBtn(t("Stop", "থামান"), soft = true, height = 36, size = 13.5) { Offline.stop(context) }
        }
        KBar(OfflineMath.part(Offline.finished.size, Offline.queue.size, if (Offline.running) Offline.part else 0f), height = 7, modifier = Modifier.padding(top = 13.dp))
        Tx(
            if (Offline.why == Offline.NO_ANSWER) t("The site does not answer for this one. Press Go on later, or take it out with the cross.", "সাইট থেকে এটা এখন আসছে না। পরে চালিয়ে যান চাপুন, অথবা ক্রস চেপে বাদ দিন।")
            else if (Offline.why == Offline.NO_ROOM) t("Make some room on the phone, then press Go on.", "ফোনে একটু জায়গা খালি করে চালিয়ে যান চাপুন।")
            else t("It goes on when you open another page. After a lost connection the rest comes later.", "অন্য পেজে গেলেও নামতে থাকবে। ইন্টারনেট কেটে গেলে পরে বাকিটুকু নামবে।"),
            12.0, 500, Kc.muted, Modifier.padding(top = 9.dp), line = 17.5,
        )
    }
    PartHead(if (Offline.running) t("Coming now", "এখন নামছে") else t("Waiting", "অপেক্ষায়"))
    LongCard(Offline.queue, 8) { id ->
        if (id == Offline.now) Row(Modifier.fillMaxWidth().padding(start = 15.dp, end = 9.dp, top = 8.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ThingSign(id)
            Column(Modifier.weight(1f)) {
                Row { Tx(thingName(id), 14.0, 600, modifier = Modifier.weight(1f), line = 20.0, lines = 1); Tx(dg((Offline.part * 100).toInt(), bn) + "%", 14.0, 600, Kc.blue, line = 20.0, lines = 1) }
                val size = BookStore.sizes[id.substringAfter(':')] ?: 0L
                Tx(if (id.startsWith("book:") && size > 0L && Offline.bytes > 0L) doneOf(Offline.bytes, size) else thingUnder(id), 11.5, 500, Kc.muted, line = 16.0, lines = 1)
                KBar(Offline.part, modifier = Modifier.padding(top = 6.dp))
            }
            KIcon(BookIcons.close, Kc.muted, 18, 32, 2.1f) { Offline.cancel(context, id) }
        } else CardRow(thingName(id), if (id.startsWith("book:")) sizeText(Offline.size(id)).ifEmpty { thingUnder(id) } else thingUnder(id), 52, null, { ThingSign(id) }) {
            Tx(t("waits", "অপেক্ষায়"), 12.0, 500, Kc.muted, line = 17.0, lines = 1)
            KIcon(BookIcons.close, Kc.muted, 18, 32, 2.1f) { Offline.cancel(context, id) }
        }
    }
}

@Composable
private fun AllCame() {
    Row(Modifier.fillMaxWidth().kBox(20).padding(horizontal = 17.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SvgIcon(Ki.tick, 22.dp, Kc.green, 2.6f)
        Column(Modifier.weight(1f)) {
            Tx(t("All ${Offline.finished.size} downloaded", "${dg(Offline.finished.size, true)}টিই নামানো শেষ"), 15.0, 600, line = 22.0, lines = 1)
            Tx(t("They now open without the internet", "এখন ইন্টারনেট ছাড়াই খুলবে"), 12.0, 500, Kc.muted, line = 17.0, lines = 1)
        }
    }
}

/** A short card over a list: what of it is on the phone, and a button for the rest. [ids] = the whole of the list. */
@Composable
internal fun OfflineCard(title: String, have: Int, all: Int, wordEn: String, wordBn: String, ids: List<String>) {
    val context = LocalContext.current
    remember { Offline.ensure(context); true }
    if (have >= all) return
    val coming = Offline.queue.count { it in ids }
    Row(Modifier.fillMaxWidth().kBox(20).padding(start = 15.dp, end = 13.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Tx(title, 14.0, 600, line = 20.0, lines = 1)
            Tx(t("$have of $all $wordEn on the phone", "${dg(all, true)} $wordBn ${dg(have, true)}টি ফোনে আছে"), 11.5, 500, Kc.muted, line = 16.0, lines = 1)
        }
        if (coming == 0) DeepBtn(t("Download all", "সব নামান"), icon = BookIcons.load, height = 36, size = 13.5) { Offline.add(context, ids) }
        else if (Offline.why != Offline.RUNS && !Offline.running) DeepBtn(t("Go on", "চালিয়ে যান"), soft = true, height = 36, size = 13.5) { Offline.resume(context) }
        else DeepBtn(t("Stop", "থামান"), soft = true, height = 36, size = 13.5) { Offline.stop(context) }
    }
}
