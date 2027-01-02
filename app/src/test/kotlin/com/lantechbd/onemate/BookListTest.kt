package com.lantechbd.onemate

import com.lantechbd.onemate.engine.BookList
import com.lantechbd.onemate.engine.OfflineMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

/** v0.1.457: the shelf of books, the pages of a book and the download page. */
class BookListTest {
    @Test fun everyBookStandsOnOneShelf() {
        // v0.1.458: 135 titles have a file in the publisher's library; four of them are tables of one page
        assertEquals(135, BookList.all.size)
        assertEquals(4, BookList.all.count { it.chart })
        assertEquals(135, BookList.all.map { it.id }.toSet().size)
        assertEquals(BookList.all.map { it.id }.toSet(), BookList.subjects.flatMap { s -> BookList.inSubject(s.key) }.map { it.id }.toSet())
        assertEquals(135, BookList.subjects.sumOf { BookList.inSubject(it.key).size })
        assertEquals(13, BookList.subjects.size)
        assertTrue(BookList.subjects.all { BookList.inSubject(it.key).isNotEmpty() })
        // The order the owner gave for the first shelf: the book about leadership on the third place
        assertEquals(listOf("salatur_rasool_sm", "salatur_rasool_sm_english", "khelafot"), BookList.chosen.map { it.id })
        // The two books about the Prophets are side by side, and a real cover stands before a drawn one
        assertEquals(listOf("nobider_1", "nobider_2"), BookList.inSubject("life").take(2).map { it.id })
        for (s in BookList.subjects) assertTrue(s.key, BookList.inSubject(s.key).dropWhile { it.cover }.none { it.cover })
    }

    @Test fun theBooksOfTheEarlierVersionAreStillThere() {
        // Their names are the names of files and of marks on the phones of the users, so they must never change
        val old = "salatur_rasool_sm salatur_rasool_sm_english khelafot tafseer_30 tafseer_29 tafseer_26_28 nobider_1 nobider_2 allahke_dorshon torjomatul-quran hadeeth_shonkolon_for_students " +
            "stories_of_hadeeth_compiled siyam_o_qiyam zakat_o_sadaka hajj_omrah tajweed_sikkha nine_questions doa_in_salat dua_after_salat doinondin_pothitobbo_dua"
        for (id in old.split(' ')) assertTrue(id, BookList.find(id) != null)
        assertEquals(10, BookList.all.count { it.cover })
    }

    @Test fun everyAddressIsThePublishersOwn() {
        for (b in BookList.all) {
            assertEquals(b.id, "library.hadeethfoundationbd.com", URI(b.pdf).host)
            assertTrue(b.id, b.pdf.startsWith("https://") && b.page.startsWith("https://") && ' ' !in b.pdf && ' ' !in b.page)
            assertTrue(b.id, if (b.chart) b.pdf.endsWith(".jpg") else b.pdf.endsWith(".pdf"))
            assertTrue(b.id, b.writerBn.isNotEmpty() && b.writerEn.isNotEmpty() && b.shortBn.isNotEmpty() && b.shortEn.isNotEmpty() && b.en.isNotEmpty())
            // The name of a file must never lead out of the folder, and "," parts the names in the queue
            assertTrue(b.id, b.id.all { it.isLetterOrDigit() || it == '_' || it == '-' })
            // The names under the books are short enough for a third of the screen
            assertTrue(b.shortBn, b.shortBn.length <= 24)
            assertTrue(b.shortEn, b.shortEn.length <= 22)
            if (b.sample) assertTrue(b.id, b.pages in 1..20)
        }
        assertEquals(135, BookList.all.map { it.pdf }.toSet().size)
        assertEquals(135, BookList.all.map { it.page }.toSet().size)
        assertEquals(10, BookList.all.count { it.sample })
        // The publisher's pages of the two collections of fatwas carry each other's file
        assertTrue(BookList.find("fatwa_1")!!.pdf.contains("shonkolon_1_19_year"))
        assertTrue(BookList.find("fatwa_2")!!.pdf.contains("sonkolon_2_"))
    }

    @Test fun writersAndTranslators() {
        val people = BookList.people
        assertEquals(36, people.size)
        assertEquals(32, people.count { !it.first.office })
        assertEquals("gh", people[0].first.key)
        assertEquals(66, people[0].second.size)
        assertTrue(people.zipWithNext().all { (a, b) -> a.second.size >= b.second.size })
        assertEquals(36, people.map { it.first.key }.toSet().size)
        // A translation stands with its writer and with its translator
        val (albani, his) = BookList.person("albani")!!
        assertEquals(setOf("sotontro_dolil", "tasfiyah", "nine_questions"), his.map { it.id }.toSet())
        assertEquals(0, BookList.translated(albani, his))
        val (malek, all) = BookList.person("malek")!!
        assertEquals(12, all.size)
        assertEquals(12, BookList.translated(malek, all))
        // In a subject each book stands once, under the name the publisher lists it with
        for (s in BookList.subjects) assertEquals(s.key, BookList.inSubject(s.key).map { it.id }.sorted(), BookList.byPerson(BookList.inSubject(s.key)).flatMap { it.second }.map { it.id }.sorted())
        assertEquals("gh", BookList.find("what_and_why")!!.under.key)
        assertEquals("gh", BookList.find("nine_questions")!!.under.key)
        assertNull(BookList.person("nobody"))
    }

    @Test fun lookingForABook() {
        fun ids(q: String) = BookList.look(q).map { it.id }
        assertEquals("hingsha", ids("হিংসা").first())
        // As people write it: without the small b, with another i, with s for chh
        assertTrue("aqeedah_islamiah" in ids("আকিদা"))
        assertEquals("salatur_rasool_sm", ids("সালাতুর রাসুল").first())
        // Letters in the middle of another word come last
        assertTrue(ids("হজ").let { it.first() == "hajj_omrah" && it.last() == "sohoj_urdu" })
        // The subject counts too, but a book with the word in its own name comes first
        assertTrue(ids("নামাজ").containsAll(BookList.inSubject("ibadat").map { it.id }))
        assertTrue(ids("কুরআন").let { it.indexOf("quran_onudhabon") < it.indexOf("tajweed_sikkha") })
        // The writer, and two words of different kinds
        assertTrue(ids("মুনাজ্জিদ").containsAll(listOf("ikhlas", "halka_haram")))
        assertEquals(listOf("hajj_omrah"), ids("গালিব ওমরাহ"))
        assertTrue("interest" in ids("habibur"))
        assertEquals(emptyList<String>(), ids("   "))
        assertEquals(emptyList<String>(), ids("zzzz"))
        assertEquals(listOf("ikhlas"), BookList.look("ইখলাস", BookList.inSubject("heart")).map { it.id })
        assertEquals("gh", BookList.lookPeople("আসাদুল্লাহ গালিব").first().first.key)
        assertEquals(listOf("sharifa"), BookList.lookPeople("শরিফা").map { it.first.key })
        assertTrue(BookList.lookPeople("").isEmpty())
    }

    @Test fun onePageAfterTheOther() {
        assertEquals(1, BookList.turned(0, 1, 5, false))
        assertNull(BookList.turned(4, 1, 5, false))
        assertNull(BookList.turned(0, -1, 5, false))
        assertEquals(3, BookList.turned(4, -1, 5, false))
    }

    @Test fun twoPagesLikeAnOpenBook() {
        assertEquals(listOf(0), BookList.spread(0, 6))
        assertEquals(listOf(1, 2), BookList.spread(1, 6))
        assertEquals(listOf(1, 2), BookList.spread(2, 6))
        assertEquals(listOf(5), BookList.spread(5, 6))
        // From the cover to the end and back again, every page is seen once
        for (pages in 1..9) {
            val seen = ArrayList<Int>()
            var at: Int? = 0
            while (at != null) { seen.addAll(BookList.spread(at, pages)); at = BookList.turned(at, 1, pages, true) }
            assertEquals((0 until pages).toList(), seen)
            var back: Int? = pages - 1
            val down = ArrayList<Int>()
            while (back != null) { down.addAll(0, BookList.spread(back, pages)); back = BookList.turned(back, -1, pages, true) }
            assertEquals((0 until pages).toList(), down)
        }
    }

    @Test fun anErrorPageIsNoBook() {
        assertTrue(BookList.looksRight("%PDF-1.7 ...".toByteArray(), false))
        assertFalse(BookList.looksRight("<!DOCTYPE html><html>".toByteArray(), false))
        assertFalse(BookList.looksRight(ByteArray(0), false))
        assertTrue(BookList.looksRight(byteArrayOf(-1, -40, -1), true))
        assertFalse(BookList.looksRight("%PDF-".toByteArray(), true))
    }

    @Test fun sizesAreShort() {
        assertEquals("", BookList.size(0))
        assertEquals("640 KB", BookList.size(640_500))
        assertEquals("8.2 MB", BookList.size(8_150_001))
        assertEquals("3 MB", BookList.size(3_000_000))
        assertEquals("12 MB", BookList.size(12_300_000))
    }

    @Test fun theQueueTellsTheTruth() {
        assertEquals(0, OfflineMath.state(true, true, true))
        assertEquals(3, OfflineMath.state(true, false, true))
        assertEquals(0, OfflineMath.state(true, false, false))
        assertEquals(2, OfflineMath.state(false, false, false))
        assertEquals(0.5f, OfflineMath.part(2, 2, 0f), 0.001f)
        assertEquals(0.625f, OfflineMath.part(2, 2, 0.5f), 0.001f)
        assertEquals(0f, OfflineMath.part(0, 0, 0f), 0.001f)
        // One unknown size makes the sum unknown
        assertEquals(0L, OfflineMath.sum(listOf(5L, 0L)))
        assertEquals(12L, OfflineMath.sum(listOf(5L, 7L)))
    }
}
