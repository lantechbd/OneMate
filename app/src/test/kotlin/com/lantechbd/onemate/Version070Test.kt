package com.lantechbd.onemate

import com.lantechbd.onemate.engine.ChipGrid
import com.lantechbd.onemate.engine.Features
import com.lantechbd.onemate.engine.HistoryFilter
import com.lantechbd.onemate.engine.HistoryFilter.Field
import com.lantechbd.onemate.engine.HistoryFilter.Kind
import com.lantechbd.onemate.engine.HistoryFilter.Query
import com.lantechbd.onemate.engine.HistoryFilter.Sort
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version070Test {
    private val zone = TimeZone.getTimeZone("Asia/Dhaka")

    private fun at(y: Int, m: Int, d: Int, h: Int = 12): Long =
        Calendar.getInstance(zone).apply { clear(); set(y, m - 1, d, h, 0, 0) }.timeInMillis

    private fun row(id: String, ms: Long, name: String = "", notes: String = "", place: String = "", expr: String = "1+1", result: String = "2", star: Boolean = false) =
        HistoryFilter.makeRow(id, ms, name, notes, place, expr, result, star, false, false)

    private val rows = listOf(
        row("a", at(2026, 11, 25), name = "Mango bill", notes = "5\tmango price\n3\tbox", place = "Rajshahi, Bangladesh", expr = "5*3", result = "1,500"),
        row("b", at(2026, 11, 20), name = "Rice", notes = "2\tbag", place = "Dhaka, Bangladesh", expr = "2*50", result = "100", star = true),
        row("c", at(2026, 10, 3), name = "", notes = "", place = "", expr = "7/2", result = "3.5"),
    )

    @Test fun chipGridShowsFourColumnsTwoRows() {
        assertEquals(listOf(0, 1, 2), ChipGrid.visible(3, 0))
        assertEquals(1, ChipGrid.rows(4))
        assertEquals(1, ChipGrid.rows(7))
        assertFalse(ChipGrid.hasPicker(4))
        assertTrue(ChipGrid.hasPicker(5))
        assertEquals(1, ChipGrid.rows(30))
        // The chosen option stays visible when it is beyond the seventh
        assertEquals(listOf(0, 1, 20), ChipGrid.visible(30, 20))
        assertEquals(listOf(0, 1, 2), ChipGrid.visible(30, 2))
    }

    @Test fun premiumIsOffUntilEnforced() {
        val cfg = Features.parse("false", "ai,history_filter")
        assertTrue(Features.allowed(Features.AI, cfg, premium = false))
        assertTrue(Features.isPremiumCategory(Features.AI, cfg))
        val on = Features.parse(" TRUE ", "AI; themes")
        assertFalse(Features.allowed(Features.AI, on, premium = false))
        assertTrue(Features.allowed(Features.AI, on, premium = true))
        assertTrue(Features.allowed(Features.HISTORY_FILTER, on, premium = false))
        assertFalse(Features.allowed(Features.THEMES, on, premium = false))
        assertTrue(Features.allowed(Features.AI, Features.parse(null, null), premium = false))
    }

    @Test fun nameSearchFindsTheTotalNotTheSubItems() {
        val byName = HistoryFilter.apply(rows, Query(text = "mango", scope = Field.NAME), zone)
        assertEquals(listOf("a"), byName.rows.map { it.id })
        val bySub = HistoryFilter.apply(rows, Query(text = "bag", scope = Field.SUBNAME), zone)
        assertEquals(listOf("b"), bySub.rows.map { it.id })
        // A sub-name word is not found when searching names only
        assertEquals(0, HistoryFilter.apply(rows, Query(text = "box", scope = Field.NAME), zone).count)
    }

    @Test fun placeAndDateSearch() {
        assertEquals(listOf("a"), HistoryFilter.apply(rows, Query(text = "rajshahi", scope = Field.PLACE), zone).rows.map { it.id })
        assertEquals(listOf("a"), HistoryFilter.apply(rows, Query(text = "25/11/2026"), zone).rows.map { it.id })
        assertEquals(listOf("a"), HistoryFilter.apply(rows, Query(text = "২৫-১১-২০২৬"), zone).rows.map { it.id })
        assertEquals(listOf("a", "b"), HistoryFilter.apply(rows, Query(text = "11/2026"), zone).rows.map { it.id })
        assertEquals(3, HistoryFilter.apply(rows, Query(text = "2026"), zone).count)
        assertEquals(listOf("c"), HistoryFilter.apply(rows, Query(text = "3 oct 2026"), zone).rows.map { it.id })
    }

    @Test fun parseDateRejectsNonDates() {
        assertNull(HistoryFilter.parseDate("mango", zone))
        assertNull(HistoryFilter.parseDate("32/13/2026", zone))
        assertNotNull(HistoryFilter.parseDate("1.12.25", zone))
    }

    @Test fun amountKindSortAndTotals() {
        val big = HistoryFilter.apply(rows, Query(min = 100.0, max = 2000.0), zone)
        assertEquals(listOf("a", "b"), big.rows.map { it.id })
        assertEquals(1600.0, big.total, 1e-9)
        assertEquals(listOf("b"), HistoryFilter.apply(rows, Query(kind = Kind.STARRED), zone).rows.map { it.id })
        assertEquals(listOf("a", "b", "c"), HistoryFilter.apply(rows, Query(sort = Sort.LARGEST), zone).rows.map { it.id })
        assertEquals(listOf("c", "b", "a"), HistoryFilter.apply(rows, Query(sort = Sort.OLDEST), zone).rows.map { it.id })
        assertTrue(Query(text = "x").active)
        assertFalse(Query().active)
    }

    @Test fun presetsAndValues() {
        val now = at(2026, 11, 25, 15)
        val today = HistoryFilter.preset(0, now, zone)
        assertTrue(at(2026, 11, 25) in today[0] until today[1])
        val week = HistoryFilter.preset(1, now, zone)
        assertTrue(at(2026, 11, 20) in week[0] until week[1])
        assertFalse(at(2026, 10, 3) in week[0] until week[1])
        assertEquals(1234.5, HistoryFilter.valueOf("1,234.5 kg")!!, 1e-9)
        assertEquals(-4.0, HistoryFilter.valueOf("−4")!!, 1e-9)
        assertNull(HistoryFilter.valueOf("Math error"))
    }

    @Test fun largeListIsFast() {
        val many = List(300_000) { i -> row("r$i", 1_700_000_000_000L + i * 1000L, name = if (i % 1000 == 0) "special" else "", result = "$i") }
        val t0 = System.nanoTime()
        val out = HistoryFilter.apply(many, Query(text = "special", scope = Field.NAME), zone)
        val ms = (System.nanoTime() - t0) / 1_000_000
        assertEquals(300, out.count)
        assertTrue("took $ms ms", ms < 3000)
    }
}

class Version070CropTest {
    @org.junit.Test fun cropFrameBehaves() {
        // A smaller frame inside the picture (the default frame is the whole picture)
        val f = com.lantechbd.onemate.engine.CropRect(0.08f, 0.08f, 0.92f, 0.92f)
        // Dragging the top left corner far past the opposite corner keeps the minimum size
        val a = f.withCorner(0, 2f, 2f)
        org.junit.Assert.assertTrue(a.r - a.l >= com.lantechbd.onemate.engine.CropRect.MIN - 1e-6f)
        org.junit.Assert.assertEquals(0.92f, a.r, 1e-6f)
        // The frame never leaves the picture
        val m = f.moved(5f, -5f)
        org.junit.Assert.assertEquals(0f, m.t, 1e-6f)
        org.junit.Assert.assertEquals(1f, m.r, 1e-6f)
        org.junit.Assert.assertEquals(0.84f, m.r - m.l, 1e-5f)
        org.junit.Assert.assertEquals(3, f.nearestCorner(0.93f, 0.9f, 0.1f))
        org.junit.Assert.assertEquals(-1, f.nearestCorner(0.5f, 0.5f, 0.1f))
        val p = f.pixels(1000, 2000)
        org.junit.Assert.assertEquals(80, p[0]); org.junit.Assert.assertEquals(160, p[1])
        org.junit.Assert.assertEquals(840, p[2]); org.junit.Assert.assertEquals(1680, p[3])
    }
}

class Version090CropTest {
    @org.junit.Test fun frameStartsAsWholePicture() {
        val f = com.lantechbd.onemate.engine.CropRect()
        org.junit.Assert.assertEquals(0f, f.l, 1e-6f); org.junit.Assert.assertEquals(0f, f.t, 1e-6f)
        org.junit.Assert.assertEquals(1f, f.r, 1e-6f); org.junit.Assert.assertEquals(1f, f.b, 1e-6f)
        val p = f.pixels(1000, 2000)
        org.junit.Assert.assertEquals(0, p[0]); org.junit.Assert.assertEquals(0, p[1])
        org.junit.Assert.assertEquals(1000, p[2]); org.junit.Assert.assertEquals(2000, p[3])
    }
}
