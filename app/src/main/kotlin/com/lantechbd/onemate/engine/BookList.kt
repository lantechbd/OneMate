package com.lantechbd.onemate.engine

/**
 * v0.1.457: a book of the page "Books and answers". Only its name and its cover are in the app; the book itself is fetched from the
 * publisher's own address ([pdf]) when the user presses Download, and is then read from the phone.
 * [cover] = the picture in assets/books, else a cover is drawn with the sign [sign] and the colours [top] and [foot]. [pages] = 0 while it is not known.
 * v0.1.458: [subject] is its shelf; [translator] is set for a translation.
 */
class Book(
    val id: String, val bn: String, val en: String, val shortBn: String, val shortEn: String, val writer: BookPerson, val subject: String,
    val pdf: String, val page: String, val pages: Int = 0,
    val cover: Boolean = false, val sign: String = "book", val top: Long = 0xFF157A63, val foot: Long = 0xFF0A4438,
    val translator: BookPerson? = null, val english: Boolean = false,
    /** A table of one page (a picture) in place of a book. */
    val chart: Boolean = false,
    /** The publisher gives the first pages of this book only. */
    val sample: Boolean = false,
    /** Under whom the publisher lists it: the one who brought it into Bangla, else the writer. */
    val under: BookPerson = translator ?: writer,
) {
    val writerBn: String get() = writer.bn
    val writerEn: String get() = writer.en
    val translatorBn: String get() = translator?.bn ?: ""
    val translatorEn: String get() = translator?.en ?: ""
}

object BookList {
    const val PUBLISHER_BN = "হাদীছ ফাউণ্ডেশন বাংলাদেশ"
    const val PUBLISHER_EN = "Hadeeth Foundation Bangladesh"

    /** Every book and every table, subject after subject (see BookCatalog). */
    val all: List<Book> get() = BookCatalog.books
    val subjects: List<BookSubject> get() = BookCatalog.subjects

    /** The first shelf, in the order the owner gave. */
    val chosen: List<Book> by lazy { listOf("salatur_rasool_sm", "salatur_rasool_sm_english", "khelafot").mapNotNull { find(it) } }

    private val byId: Map<String, Book> by lazy { all.associateBy { it.id } }
    fun find(id: String): Book? = byId[id]

    // ---- by subject and by writer ----

    private val bySubject: Map<String, List<Book>> by lazy { all.groupBy { it.subject }.mapValues { (_, l) -> coversFirst(l) } }
    fun subject(key: String): BookSubject? = subjects.firstOrNull { it.key == key }

    /** The books of a subject, those with their real cover first. */
    fun inSubject(key: String): List<Book> = bySubject[key].orEmpty()
    fun coversFirst(list: List<Book>): List<Book> = list.sortedBy { if (it.cover) 0 else 1 }

    /** A writer or translator with the books, the one with the most first. A translated book stands with its writer and with its translator. */
    val people: List<Pair<BookPerson, List<Book>>> by lazy {
        BookCatalog.people.map { p -> p to all.filter { it.writer === p || it.translator === p } }.filter { it.second.isNotEmpty() }.sortedByDescending { it.second.size }
    }
    fun person(key: String): Pair<BookPerson, List<Book>>? = people.firstOrNull { it.first.key == key }

    private val order: Map<BookPerson, Int> by lazy { people.withIndex().associate { (i, p) -> p.first to i } }

    /** The books of one subject under the names the publisher lists them with, in the order of [people]; each book stands once. */
    fun byPerson(list: List<Book>): List<Pair<BookPerson, List<Book>>> = list.groupBy { it.under }.toList().sortedBy { order[it.first] ?: Int.MAX_VALUE }

    /** How many of [books] did [p] only translate? */
    fun translated(p: BookPerson, books: List<Book>): Int = books.count { it.translator === p }

    // ---- looking for a book ----

    private class Words(text: String) { val plain = text; val name = BanglaFind.name(text) }
    private val names: Map<String, List<Words>> by lazy {
        all.associate { b ->
            val s = subject(b.subject)
            b.id to listOf(Words(listOf(b.bn, b.shortBn, b.en, b.shortEn).distinct().joinToString(" ")), Words(listOf(b.writerBn, b.translatorBn, b.writerEn, b.translatorEn).joinToString(" ")), Words(s?.bn + " " + s?.en))
        }
    }

    /** The words of a question, each ready for looking: as it is, and as people write names (Aqida and Aqeeda in Bangla letters). */
    private class Asked(query: String) {
        private val parts = query.trim().split(Regex("\\s+")).map { BanglaFind.key(it) to BanglaFind.name(it).takeIf { n -> n.length > 1 } }.filter { it.first.isNotEmpty() }
        val empty: Boolean get() = parts.isEmpty()
        private fun isIn(part: Pair<String, String?>, w: Words): Boolean = BanglaFind.has(w.plain, part.first) || part.second.let { it != null && it in w.name }

        private fun begins(part: Pair<String, String?>, w: Words): Boolean = part.second.let { it == null || (" " + w.name).contains(" $it") }

        /**
         * Every word must be somewhere in [list]; the answer is small when they stand in front, and -1 when one is missing. Letters in the middle of
         * another word count last: who looks for হজ does not mean সহজ.
         */
        fun rank(list: List<Words>): Int {
            var sum = 0
            for (p in parts) sum += list.indices.filter { isIn(p, list[it]) }.minOfOrNull { if (begins(p, list[it])) it else it + list.size } ?: return -1
            return sum
        }
    }

    /** The books that belong to [query], the best first: by their own name, then by the writer or translator, then by the subject. */
    fun look(query: String, from: List<Book> = all): List<Book> {
        val q = Asked(query)
        if (q.empty) return emptyList()
        return from.map { b -> b to q.rank(names[b.id].orEmpty()) }.filter { it.second >= 0 }.sortedBy { it.second }.map { it.first }
    }

    /** The writers and translators whose name has [query]. */
    fun lookPeople(query: String): List<Pair<BookPerson, List<Book>>> {
        val q = Asked(query)
        return if (q.empty) emptyList() else people.filter { (p, _) -> q.rank(listOf(Words(p.bn + " " + p.en))) >= 0 }
    }

    // ---- the pages of a book ----

    /** With the phone sideways two pages stand side by side, as in an open book: the cover alone, then 2 and 3, then 4 and 5. */
    fun spread(page: Int, pages: Int): List<Int> = if (page <= 0) listOf(0) else {
        val left = if (page % 2 == 1) page else page - 1
        listOf(left, left + 1).filter { it < pages }
    }

    /** The page that opens when one turns from [page] by [step] (1 or -1); null at the ends of the book. */
    fun turned(page: Int, step: Int, pages: Int, two: Boolean): Int? {
        val next = if (!two) page + step else {
            val now = spread(page, pages)
            if (step > 0) now.last() + 1 else if (now.first() == 0) -1 else spread(now.first() - 1, pages).first()
        }
        return next.takeIf { it in 0 until pages }
    }

    /** What a file begins with: a page of an error in place of the book is not taken for a book. */
    fun looksRight(head: ByteArray, chart: Boolean): Boolean =
        if (chart) head.size >= 3 && head[0] == 0xFF.toByte() && head[1] == 0xD8.toByte()
        else String(head, Charsets.ISO_8859_1).contains("%PDF-")

    /** "8.4 MB", "640 KB"; "" while the size is not known. */
    fun size(bytes: Long): String = when {
        bytes <= 0L -> ""
        bytes < 1_000_000L -> (bytes / 1000L).coerceAtLeast(1L).toString() + " KB"
        bytes < 10_000_000L -> (Math.round(bytes / 100_000.0) / 10.0).toString().removeSuffix(".0") + " MB"
        else -> Math.round(bytes / 1_000_000.0).toString() + " MB"
    }
}
