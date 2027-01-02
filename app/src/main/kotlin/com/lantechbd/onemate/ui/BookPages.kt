package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.BookStore
import com.lantechbd.onemate.data.IslamStore
import com.lantechbd.onemate.data.Offline
import com.lantechbd.onemate.engine.Book
import com.lantechbd.onemate.engine.BookList
import com.lantechbd.onemate.engine.BookPerson

// ---------------------------------------------------------------------------------------------
// v0.1.457 (samples OneMate-Books-1, 4, 8 and 10): "Books and answers". The books stand on shelves and are read inside the app; before the first
// reading a book is fetched from the publisher's own address. Links to websites stand at the foot of the page only.
// v0.1.458 (samples OneMate-Books-11 and 12): the whole library of the publisher, by subject and by writer: a subject opens with its books under their
// writers, a writer opens with the books under their subjects. What is being read, kept or on the phone stands under "My books".
// ---------------------------------------------------------------------------------------------

/** An address on the web: a page of answers, a magazine or more books. */
private class WebLink(val bn: String, val en: String, val noteBn: String, val noteEn: String, val url: String)
private class WebGroup(val bn: String, val en: String, val noteBn: String, val noteEn: String, val icon: List<String>, val ink: () -> Color, val links: List<WebLink>)

private val WEB = listOf(
    WebGroup("প্রশ্নোত্তর", "Answers", "আত-তাহরীক, আল-ইখলাছ, জমঈয়ত", "At-Tahreek, Al-Ikhlas, Jamiyat", IslamIcons.question, { Kc.green }, listOf(
        WebLink("মাসিক আত-তাহরীক", "Monthly At-Tahreek", "রাজশাহী · প্রশ্নোত্তর বিভাগ", "Rajshahi · questions and answers", "https://at-tahreek.com/category_archive/8"),
        WebLink("মাসিক আল-ইখলাছ", "Monthly Al-Ikhlas", "প্রশ্নোত্তর বিভাগ", "Questions and answers", "https://ikhlasbd.com/category_archive/8"),
        WebLink("বাংলাদেশ জমঈয়তে আহলে হাদীস", "Bangladesh Jamiyat Ahl-Al-Hadith", "ফাতাওয়া ও প্রশ্নোত্তর", "Fatawa and answers", "https://jamiyat.org.bd/fatawa-q-a/"),
    )),
    WebGroup("নিজে প্রশ্ন করুন", "Ask a question", "আত-তাহরীক, আল-ইখলাছ", "At-Tahreek, Al-Ikhlas", BookIcons.pen, { Kc.blue }, listOf(
        WebLink("আত-তাহরীক", "At-Tahreek", "প্রশ্ন পাঠানোর পেজ", "Page for sending a question", "https://at-tahreek.com/qa"),
        WebLink("আল-ইখলাছ", "Al-Ikhlas", "প্রশ্ন পাঠানোর পেজ", "Page for sending a question", "https://ikhlasbd.com/qa"),
    )),
    WebGroup("পত্রিকা", "Magazines", "আত-তাহরীক, আল-ইখলাছ, আরাফাত", "At-Tahreek, Al-Ikhlas, Arafat", BookIcons.paper, { Kc.amber }, listOf(
        WebLink("মাসিক আত-তাহরীক", "Monthly At-Tahreek", "সব সংখ্যা", "All issues", "https://at-tahreek.com/monthly_archive"),
        WebLink("মাসিক আল-ইখলাছ", "Monthly Al-Ikhlas", "সব সংখ্যা", "All issues", "https://ikhlasbd.com/monthly_archive"),
        WebLink("সাপ্তাহিক আরাফাত", "Weekly Arafat", "বাংলাদেশ জমঈয়তে আহলে হাদীস", "Bangladesh Jamiyat Ahl-Al-Hadith", "https://jamiyat.org.bd/saptahik-arafat/"),
        WebLink("মাসিক তর্জুমানুল হাদীস", "Monthly Tarjumanul Hadith", "বাংলাদেশ জমঈয়তে আহলে হাদীস", "Bangladesh Jamiyat Ahl-Al-Hadith", "https://jamiyat.org.bd/masik-tarjumanul-hadith/"),
    )),
    WebGroup("আরও বই", "More books", "হাদীছ ফাউণ্ডেশন, জমঈয়ত, নিবরাস", "Hadeeth Foundation, Jamiyat, Nibras", IslamIcons.books, { Kc.violet }, listOf(
        WebLink("হাদীছ ফাউণ্ডেশন লাইব্রেরি", "Hadeeth Foundation library", "সব বই", "All books", "https://library.hadeethfoundationbd.com/"),
        WebLink("মাসনূন দোআ ও যিকর", "Masnun dua and zikr", BookList.PUBLISHER_BN, BookList.PUBLISHER_EN, "https://library.hadeethfoundationbd.com/read-online/masnun-doha-o-zikr"),
        WebLink("বাংলাদেশ জমঈয়তে আহলে হাদীস", "Bangladesh Jamiyat Ahl-Al-Hadith", "প্রকাশিত বইয়ের তালিকা", "List of published books", "https://jamiyat.org.bd/published-books/"),
        WebLink("নিবরাস ইসলামিক রিসার্চ ফাউন্ডেশন", "Nibras Islamic Research Foundation", "বই", "Books", "https://nirf.org.bd/books"),
    )),
)

/** The name of a mark of a book in the list of everything that was saved. */
private fun markOf(b: Book) = "b:" + b.id

private fun title(b: Book): String = if (calBn) b.bn else b.en
private fun short(b: Book): String = if (calBn) b.shortBn else b.shortEn
private fun pageWord(n: Int): String = t("Page ", "পৃষ্ঠা ") + dg(n, calBn)

@Composable
internal fun BooksPage(go: (String) -> Unit, read: (Book) -> Unit) {
    val context = LocalContext.current
    remember { Offline.ensure(context); true }
    val bn = calBn
    var tab by rememberSaveable { mutableStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    BarWords(listOf(t("Subjects", "বিষয়"), t("Writers", "লেখক"), t("My books", "আমার বই")), tab) { tab = it; query = "" }
    if (tab == 2) { MyBooks(go, read); return }
    FindField(query, if (tab == 0) t("Name of a book or a writer", "বই বা লেখকের নাম") else t("Name of a writer", "লেখকের নাম")) { query = it }
    if (query.isNotBlank()) { Found(if (tab == 0) BookList.look(query) else emptyList(), BookList.lookPeople(query), go, read); return }
    if (tab == 1) {
        val (offices, people) = BookList.people.partition { it.first.office }
        PartHead(t("Writers and translators", "লেখক ও অনুবাদক"), dg(people.size, bn) + t("", " জন"))
        Writers(people, go)
        PartHead(t("Institutions", "প্রতিষ্ঠান"), dg(offices.size, bn) + t("", "টি"))
        Writers(offices, go)
        return
    }
    val open = { b: Book -> go("bk:" + b.id) }
    BookStore.opened.mapNotNull { BookList.find(it) }.firstOrNull { it.id in BookStore.have && !it.chart }?.let { Reading(it, read) }
    Shelf(t("Chosen books", "বাছাই করা বই"), BookList.chosen, onOpen = open)
    val n = grown(BookList.subjects.size, 3, 2)
    BookList.subjects.take(n).forEach { s -> Shelf(if (bn) s.bn else s.en, BookList.inSubject(s.key), onMore = { go("bs:" + s.key) }, onOpen = open) }
    if (n >= BookList.subjects.size) Websites()
}

/** What the user has: the books that are being read, the marked ones and those on the phone. */
@Composable
private fun MyBooks(go: (String) -> Unit, read: (Book) -> Unit) {
    val reading = BookStore.opened.mapNotNull { BookList.find(it) }.filter { it.id in BookStore.have && !it.chart }
    var word by rememberSaveable { mutableStateOf(if (reading.isEmpty() && BookStore.have.isNotEmpty()) 2 else 0) }
    WordRow(listOf(t("Reading", "পড়া চলছে"), t("Saved", "সংরক্ষিত"), t("On the phone", "ফোনে আছে")), word) { word = it }
    val list = when (word) {
        0 -> reading
        1 -> BookList.all.filter { markOf(it) in IslamStore.marks }
        else -> BookList.all.filter { it.id in BookStore.have }
    }
    if (list.isEmpty()) {
        IslamNote(
            when (word) {
                0 -> t("The books you read stand here, with the page where you stopped.", "যে বই পড়ছেন তা এখানে থাকবে, যে পৃষ্ঠায় থেমেছেন সেটাসহ।")
                1 -> t("Open a book and press the mark at its top right to keep it here.", "বই খুলে ওপরের ডান পাশের চিহ্নে চাপলে এখানে থাকবে।")
                else -> t("No book is on the phone yet. Open one and press Download.", "এখনো কোনো বই ফোনে নেই। একটা বই খুলে ডাউনলোড করুন চাপুন।")
            },
        )
        return
    }
    BookLines(list, go, read)
}

@Composable
private fun BookLines(list: List<Book>, go: (String) -> Unit, read: (Book) -> Unit) {
    Column(Modifier.fillMaxWidth().kBox(20).padding(vertical = 5.dp)) { list.forEach { b -> key(b.id) { BookLine(b, read) { go("bk:" + b.id) } } } }
}

/** What was found for the words that were written: first the writers, then the books. */
@Composable
private fun Found(books: List<Book>, people: List<Pair<BookPerson, List<Book>>>, go: (String) -> Unit, read: (Book) -> Unit) {
    if (books.isEmpty() && people.isEmpty()) { IslamNote(t("Nothing found. Try one word of the name.", "কিছু পাওয়া যায়নি। নামের একটা শব্দ লিখে দেখুন।")); return }
    if (people.isNotEmpty()) {
        PartHead(t("Writers", "লেখক"), dg(people.size, calBn) + t("", " জন"))
        Writers(people, go)
    }
    if (books.isNotEmpty()) {
        PartHead(t("Books", "বই"), dg(books.size, calBn) + t("", "টি"))
        BookLines(books.take(60), go, read)
    }
}

// ---- one subject, one writer ----

/** "৮টি বই", or "৮টি অনুবাদ" when the person only translated them. */
private fun countWord(p: BookPerson?, books: List<Book>): String {
    val n = books.size
    return if (p != null && BookList.translated(p, books) == n) dg(n, calBn) + t(if (n == 1) " translation" else " translations", "টি অনুবাদ") else dg(n, calBn) + t(if (n == 1) " book" else " books", "টি বই")
}

private fun subjectWord(n: Int): String = dg(n, calBn) + t(if (n == 1) " subject" else " subjects", "টি বিষয়")

/** All books of a subject, under the names the publisher lists them with. */
@Composable
internal fun SubjectPage(key: String, go: (String) -> Unit, read: (Book) -> Unit) {
    val context = LocalContext.current
    remember { Offline.ensure(context); true }
    val bn = calBn
    val all = BookList.inSubject(key)
    var query by rememberSaveable { mutableStateOf("") }
    FindField(query, t("Look in the ${all.size} books of this subject", "এই বিষয়ের ${dg(all.size, true)}টি বইয়ে খুঁজুন")) { query = it }
    if (query.isNotBlank()) { Found(BookList.look(query, all), emptyList(), go, read); return }
    val groups = BookList.byPerson(all)
    groups.take(grown(groups.size, 2, 2)).forEach { (p, books) -> Shelf(if (bn) p.bn else p.en, books, countWord(p, books), whole = true) { go("bk:" + it.id) } }
}

/** All books of a writer, subject after subject; the words over the shelves show one subject alone. */
@Composable
internal fun WriterPage(key: String, go: (String) -> Unit) {
    val context = LocalContext.current
    remember { Offline.ensure(context); true }
    val bn = calBn
    val (p, all) = BookList.person(key) ?: return
    val subjects = BookList.subjects.filter { s -> all.any { it.subject == s.key } }
    var at by rememberSaveable { mutableStateOf("") }
    Row(Modifier.fillMaxWidth().kBox(20).padding(horizontal = 15.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BookFan(all)
        Column(Modifier.weight(1f)) {
            Tx(if (bn) p.bn else p.en, 14.5, 600, line = 21.0, lines = 2)
            val some = BookList.translated(p, all)
            Tx(countWord(p, all) + " · " + subjectWord(subjects.size) + if (some in 1 until all.size) " · " + dg(some, bn) + t(" translated", "টি অনুবাদ") else "", 12.0, 500, Kc.muted, line = 18.0, lines = 1)
        }
    }
    if (subjects.size > 1) WordRow(
        listOf(t("All ", "সব ") + dg(all.size, bn)) + subjects.map { s -> (if (bn) s.wordBn else s.wordEn) + " " + dg(all.count { it.subject == s.key }, bn) }, subjects.indexOfFirst { it.key == at } + 1, slides = true,
    ) { at = if (it == 0) "" else subjects[it - 1].key }
    val shown = subjects.filter { at.isEmpty() || at == it.key }
    shown.take(grown(shown.size, 3, 2)).forEach { s ->
        Shelf(if (bn) s.bn else s.en, BookList.coversFirst(all.filter { it.subject == s.key }), whole = at.isNotEmpty() || subjects.size == 1, onMore = { at = s.key }) { go("bk:" + it.id) }
    }
}

/** The list of writers: a fan of their books, the name, how many books and on what. */
@Composable
private fun Writers(list: List<Pair<BookPerson, List<Book>>>, go: (String) -> Unit) {
    val bn = calBn
    Column(Modifier.fillMaxWidth().kBox(20).padding(vertical = 5.dp)) {
        list.take(grown(list.size, 9, 6)).forEach { (p, books) ->
            key(p.key) {
                Row(Modifier.fillMaxWidth().clickable { go("bw:" + p.key) }.height(66.dp).padding(start = 14.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BookFan(books)
                    Column(Modifier.weight(1f)) {
                        // A long name takes two lines; it is never cut
                        Tx(if (bn) p.bn else p.en, 14.0, 600, line = 19.0, lines = 2)
                        val on = books.map { it.subject }.distinct()
                        Tx(countWord(p, books) + " · " + (if (on.size == 1) BookList.subject(on[0])?.let { if (bn) it.bn else it.wordEn } ?: "" else subjectWord(on.size)), 11.5, 500, Kc.muted, line = 17.0, lines = 1)
                    }
                    SvgIcon(Ki.right, 17.dp, Kc.faint, 2.1f)
                }
            }
        }
    }
}

/** The card of the book that is being read. */
@Composable
private fun Reading(b: Book, read: (Book) -> Unit) {
    val at = BookStore.places[b.id] ?: 0
    val pages = BookStore.counts[b.id] ?: b.pages
    Row(Modifier.fillMaxWidth().kBox(20).clickable { read(b) }.padding(start = 15.dp, end = 15.dp, top = 12.dp, bottom = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(15.dp)) {
        BookCover(b, 50.dp)
        Column(Modifier.weight(1f)) {
            Tx(t("Reading", "পড়া চলছে"), 11.5, 600, Kc.blue, line = 16.0, lines = 1)
            Tx(title(b), 15.0, 600, line = 21.0, lines = 2)
            Tx(pageWord(at + 1) + if (pages > 0) " / " + dg(pages, calBn) else "", 11.5, 500, Kc.muted, line = 16.0, lines = 1)
            KBar(if (pages > 0) (at + 1f) / pages else 0f, modifier = Modifier.padding(top = 7.dp))
        }
        DeepBtn(t("Read", "পড়ুন"), soft = true, height = 34, size = 13.5) { read(b) }
    }
}

/**
 * A shelf: its name and a plank with three books. With more books "All 7" opens the rest ([onMore]); a shelf that is [whole] has a plank for every
 * three. [right] = other words in place of the number of books.
 */
@Composable
private fun Shelf(name: String, books: List<Book>, right: String = "", whole: Boolean = false, onMore: (() -> Unit)? = null, onOpen: (Book) -> Unit) {
    val more = !whole && books.size > 3 && onMore != null
    Column(Modifier.fillMaxWidth()) {
        if (more) Row(Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(10.dp)).clickable { onMore?.invoke() }.padding(start = 4.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Tx(name, 15.0, 600, modifier = Modifier.weight(1f), line = 21.0, lines = 1)
            Tx(t("All ${books.size}", "সব ${dg(books.size, true)}টি"), 12.5, 600, Kc.blueInk, line = 18.0, lines = 1)
            SvgIcon(Ki.right, 16.dp, Kc.blueInk, 2.3f)
        } else PartHead(name, right.ifEmpty { countWord(null, books) })
        Spacer(Modifier.height(12.dp))
        (if (whole) books.chunked(3) else listOf(books.take(3))).forEachIndexed { i, row -> if (i > 0) Spacer(Modifier.height(10.dp)); Plank(row, onOpen) }
    }
}

/** A plank with up to three books; with fewer the rest of it stays free. */
@Composable
private fun Plank(books: List<Book>, onOpen: (Book) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.Bottom) {
            for (i in 0..2) Box(Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) { books.getOrNull(i)?.let { b -> BookCover(b, 90.dp, Modifier.clickable { onOpen(b) }) } }
        }
        Box(
            Modifier.fillMaxWidth().height(11.dp).shadow(6.dp, RoundedCornerShape(4.dp), clip = false, ambientColor = Color(0x66463214), spotColor = Color(0x66463214))
                .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                .background(Brush.verticalGradient(0f to Color(0xFFF3E6CF), 0.28f to Color(0xFFE3CFAB), 1f to Color(0xFFCDB286))),
        )
        Row(Modifier.fillMaxWidth().padding(top = 9.dp, bottom = 6.dp)) {
            for (i in 0..2) Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) { books.getOrNull(i)?.let { b -> Tx(short(b), if (short(b).first() < 'z') 10.8 else 11.5, 600, modifier = Modifier.clickable { onOpen(b) }.padding(horizontal = 1.dp), line = 17.0, lines = 1, align = TextAlign.Center) } }
        }
    }
}

@Composable
private fun Websites() {
    val context = LocalContext.current
    val bn = calBn
    var open by rememberSaveable { mutableStateOf(-1) }
    PartHead(t("Websites", "ওয়েবসাইট"), t("opens on their own site", "প্রকাশকের নিজের সাইটে খুলবে"), top = 12.0)
    Column(Modifier.fillMaxWidth().kBox(20).padding(vertical = 6.dp)) {
        WEB.forEachIndexed { i, g ->
            CardRow(if (bn) g.bn else g.en, if (bn) g.noteBn else g.noteEn, 56, { open = if (open == i) -1 else i }, { SvgIcon(g.icon, 21.dp, g.ink(), 1.9f) }) {
                Tx(dg(g.links.size, bn), 12.0, 600, Kc.muted, lines = 1)
                SvgIcon(if (open == i) Ki.up else Ki.down, 18.dp, Kc.muted, 2.1f)
            }
            if (open == i) g.links.forEach { l ->
                Row(Modifier.fillMaxWidth().clickable { context.openUrl(l.url) }.padding(start = 48.dp, end = 17.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Tx(if (bn) l.bn else l.en, 13.5, 500, line = 19.0, lines = 1)
                        Tx(if (bn) l.noteBn else l.noteEn, 11.5, 500, Kc.muted, line = 16.0, lines = 1)
                    }
                    SvgIcon(IslamIcons.outside, 17.dp, Kc.blue, 2f)
                }
            }
        }
    }
    IslamNote(t("The answers are on their own sites. OneMate gives no rulings itself.", "উত্তর তাদের নিজের সাইটে। OneMate নিজে কোনো ফতোয়া দেয় না।"))
}

@Composable
private fun BookLine(b: Book, read: (Book) -> Unit, onOpen: () -> Unit) {
    val at = BookStore.places[b.id]
    CardRow(
        title(b), if (b.chart) t("One page", "এক পাতা") else if (at != null && b.id in BookStore.have) pageWord(at + 1) else (if (b.sample) t("Sample · ", "নমুনা · ") else "") + if (calBn) b.writerBn else b.writerEn, 64, onOpen,
        { Box(Modifier.width(34.dp)) { BookCover(b, 30.dp) } }, lines = 2,
    ) { if (b.id in BookStore.have) DeepBtn(t("Read", "পড়ুন"), soft = true, height = 32, size = 13.0) { read(b) } else LoadSign("book:" + b.id) }
}

// ---- one book ----

@Composable
internal fun ColumnScope.BookPage(b: Book, read: (Book) -> Unit) {
    val context = LocalContext.current
    remember { Offline.ensure(context); true }
    LaunchedEffect(b.id) { BookStore.askSizes(context, listOf(b)) }
    val bn = calBn
    val id = "book:" + b.id
    val has = b.id in BookStore.have
    val at = BookStore.places[b.id] ?: 0
    val pages = BookStore.counts[b.id] ?: b.pages
    val marks = BookStore.marks[b.id].orEmpty().sorted()
    BookCover(b, if (b.chart) 170.dp else 166.dp, Modifier.align(Alignment.CenterHorizontally))
    Column(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // A long title is a little smaller, so that it does not fill the page
        val long = title(b).length > 40
        Tx(title(b), if (long) 17.5 else 21.0, 600, modifier = Modifier.padding(horizontal = 14.dp), line = if (long) 26.0 else 30.0, align = TextAlign.Center)
        Tx(if (bn) b.writerBn else b.writerEn, 13.0, 500, Kc.soft, Modifier.padding(top = 2.dp), line = 19.0, align = TextAlign.Center)
        if (b.translatorBn.isNotEmpty()) Tx(t("Translated by ", "অনুবাদ: ") + if (bn) b.translatorBn else b.translatorEn, 12.5, 500, Kc.soft, line = 19.0, align = TextAlign.Center)
        if (!b.chart) Tx((if (bn) BookList.PUBLISHER_BN else BookList.PUBLISHER_EN) + if (pages > 0) " · " + dg(pages, bn) + t(" pages", " পৃষ্ঠা") else "", 12.5, 500, Kc.muted, line = 19.0, align = TextAlign.Center)
        // v0.1.458: some books the publisher shows in part only; the reader is told before the download
        if (b.sample) Tx(t("A sample: the publisher gives only these pages", "নমুনা: প্রকাশক শুধু এই কয়েক পৃষ্ঠাই দিয়েছেন"), 12.5, 600, Kc.amber, Modifier.padding(top = 2.dp), line = 19.0, align = TextAlign.Center)
    }
    if (has && !b.chart && at > 0) {
        Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
            listOf(
                dg(at + 1, bn) to t("page reached", "পৃষ্ঠা পড়েছেন"), dg(marks.size, bn) to t("bookmarks", "বুকমার্ক"), (if (b.english) t("English", "ইংরেজি") else t("Bangla", "বাংলা")) to t("language", "ভাষা"),
            ).forEach { (v, n) -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Tx(v, 15.0, 600, line = 21.0, lines = 1); Tx(n, 11.5, 500, Kc.muted, line = 16.0, lines = 1) } }
        }
        KBar(if (pages > 0) (at + 1f) / pages else 0f)
    }
    val wide = Modifier.fillMaxWidth()
    when {
        has -> {
            DeepBtn(if (b.chart) t("Open", "খুলুন") else if (at > 0) t("Read from page ${at + 1}", "পৃষ্ঠা ${dg(at + 1, true)} থেকে পড়ুন") else t("Read", "পড়ুন"), wide, IslamIcons.book) { read(b) }
            if (b.chart || at == 0) {
                Row(wide, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) { SvgIcon(Ki.tick, 15.dp, Kc.green, 2.8f); Tx(t("On the phone, no internet needed", "ফোনে আছে, ইন্টারনেট লাগবে না"), 12.5, 500, Kc.green, line = 18.0, lines = 1) }
                Row(Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(12.dp)).clickable { takeAway(context, id) }.padding(horizontal = 12.dp, vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) { SvgIcon(Ki.bin, 16.dp, Kc.muted, 1.8f); Tx(t("Remove from the phone", "ফোন থেকে সরান"), 13.0, 500, Kc.soft, line = 18.0, lines = 1) }
            } else Column(wide.kBox(20).padding(vertical = 5.dp)) {
                CardRow(t("Read from the start", "শুরু থেকে পড়ুন"), t("From the cover", "কভার থেকে"), 54, { BookStore.at(context, b.id, 0); read(b) }, { SvgIcon(IslamIcons.book, 21.dp, Kc.green, 1.9f) })
                if (marks.isNotEmpty()) CardRow(
                    t("My bookmarks", "আমার বুকমার্ক"), t("Page ", "পৃষ্ঠা ") + marks.take(6).joinToString(", ") { dg(it + 1, bn) } + if (marks.size > 6) " …" else "", 54,
                    { BottomSheet.open { close -> MarkSheet(b, close, read) } }, { SvgIcon(IslamIcons.mark, 21.dp, Kc.blue, 1.9f) },
                ) { SvgIcon(Ki.right, 17.dp, Kc.faint, 2.1f) }
                CardRow(t("Kept on the phone", "ফোনে রাখা আছে"), sizeText(BookStore.have[b.id] ?: 0L).let { if (it.isEmpty()) "" else "$it · " } + t("opens without the internet", "ইন্টারনেট ছাড়াই খুলবে"), 54, null, { SvgIcon(Ki.tick, 21.dp, Kc.green, 2.3f) }) {
                    Tx(t("Remove", "সরান"), 13.0, 600, Kc.blue, Modifier.clip(RoundedCornerShape(10.dp)).clickable { takeAway(context, id) }.padding(horizontal = 8.dp, vertical = 6.dp), lines = 1)
                }
            }
        }
        id in Offline.queue -> Column(wide.padding(top = 4.dp)) {
            val runs = Offline.now == id
            Row(wide) {
                Tx(if (runs) t("Downloading", "ডাউনলোড হচ্ছে") else waitWord(), 14.0, 600, modifier = Modifier.weight(1f), line = 20.0, lines = 1)
                if (runs) Tx(dg((Offline.part * 100).toInt(), bn) + "%", 14.0, 600, Kc.blue, line = 20.0, lines = 1)
            }
            KBar(if (runs) Offline.part else 0f, height = 7, modifier = Modifier.padding(top = 9.dp))
            Row(wide.padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                val all = BookStore.sizes[b.id] ?: 0L
                Tx(if (runs && all > 0L && Offline.bytes > 0L) doneOf(Offline.bytes, all) else "", 12.5, 500, Kc.muted, Modifier.weight(1f), line = 18.0, lines = 1)
                if (Offline.why != Offline.RUNS) Tx(t("Go on", "চালিয়ে যান"), 13.0, 600, Kc.blue, Modifier.clip(RoundedCornerShape(10.dp)).clickable { Offline.resume(context) }.padding(horizontal = 9.dp, vertical = 6.dp), lines = 1)
                Tx(t("Cancel", "বাতিল"), 13.0, 600, Kc.blue, Modifier.clip(RoundedCornerShape(10.dp)).clickable { Offline.cancel(context, id) }.padding(horizontal = 9.dp, vertical = 6.dp), lines = 1)
            }
        }
        else -> {
            DeepBtn(t("Download", "ডাউনলোড করুন"), wide, BookIcons.load) { Offline.add(context, listOf(id)) }
            val size = sizeText(BookStore.sizes[b.id] ?: 0L)
            Tx((if (size.isEmpty()) "" else "$size, ") + t("once; afterwards no internet is needed", "একবার ডাউনলোড করলেই হবে, পরে ইন্টারনেট লাগবে না"), 12.0, 500, Kc.muted, wide, line = 17.0, align = TextAlign.Center)
        }
    }
    Row(Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp).clip(RoundedCornerShape(12.dp)).clickable { context.openUrl(b.page) }.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        Tx(t("The publisher's page", "প্রকাশকের পাতা দেখুন"), 13.0, 600, Kc.blue, line = 18.0, lines = 1)
        SvgIcon(IslamIcons.outside, 15.dp, Kc.blue, 2f)
    }
    Tx(t("The book belongs to its publisher; the app fetches it from the publisher's own address.", "বইয়ের সর্বস্বত্ব প্রকাশকের। বইটা প্রকাশকের নিজের ঠিকানা থেকেই নামে।"), 11.5, 500, Kc.muted, wide.padding(horizontal = 14.dp), line = 17.0, align = TextAlign.Center)
}

/** Removes a thing from the phone and offers to bring it back. */
internal fun takeAway(context: android.content.Context, id: String) {
    val name = thingName(id)
    val back = Offline.remove(context, id)
    Undo.say(name + t(" was removed", " সরানো হয়েছে")) { back() }
}

/** The bookmarks of a book; a tap opens the page. */
@Composable
private fun ColumnScope.MarkSheet(b: Book, close: () -> Unit, read: (Book) -> Unit) {
    val context = LocalContext.current
    Tx(t("My bookmarks", "আমার বুকমার্ক"), 17.0, 600, modifier = Modifier.padding(bottom = 10.dp), line = 24.0)
    BookStore.marks[b.id].orEmpty().sorted().forEach { p ->
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { BookStore.at(context, b.id, p); close(); read(b) }.padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SvgIcon(IslamIcons.mark, 19.dp, Kc.blue, 1.9f)
            Tx(pageWord(p + 1), 15.0, 500, modifier = Modifier.weight(1f), line = 22.0, lines = 1)
            KIcon(Ki.bin, Kc.muted, 18) { BookStore.toggleMark(context, b.id, p); if (BookStore.marks[b.id].isNullOrEmpty()) close() }
        }
    }
}
