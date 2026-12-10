package com.lantechbd.onemate

import com.lantechbd.onemate.engine.Catalog
import com.lantechbd.onemate.engine.ChipGrid
import com.lantechbd.onemate.engine.MoreSearch
import com.lantechbd.onemate.engine.UsageRank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Version0134Test {
    @Test fun oneRowOfChipsWithMoreLast() {
        assertEquals(listOf(0, 1, 2, 3), ChipGrid.visible(4, 3))
        assertEquals(listOf(0, 1, 2), ChipGrid.visible(7, 0))
        assertEquals(listOf(0, 1, 6), ChipGrid.visible(7, 6))
        for (n in 1..40) for (s in 0 until n) {
            val shown = ChipGrid.visible(n, s)
            assertTrue(s in shown)
            assertTrue(shown.size + (if (ChipGrid.hasPicker(n)) 1 else 0) <= ChipGrid.COLUMNS)
        }
    }

    @Test fun oneLetterFitsOnlyTheStartOfAWord() {
        assertEquals(0, MoreSearch.rank("e", listOf("Equation")))
        assertEquals(1, MoreSearch.rank("c", listOf("Unit Converter")))
        assertNull(MoreSearch.rank("q", listOf("Equation")))
        assertEquals(2, MoreSearch.rank("qua", listOf("Equation")))
        assertEquals(0, MoreSearch.rank("সমী", listOf("Equation", "সমীকরণ")))
        assertNull(MoreSearch.rank("  ", listOf("Equation")))
        assertNull(MoreSearch.rank("zzz", listOf("Equation")))
    }

    @Test fun aToolIsFoundByItsGroupAndBestMatchesComeFirst() {
        assertEquals(2, MoreSearch.rank("chem", listOf("Periodic Table"), "Chemistry"))
        val names = listOf("Wheatstone bridge", "Simple beam", "Beam", "Date")
        assertEquals(listOf("Beam", "Simple beam"), MoreSearch.filter("beam", names, { listOf(it) }))
        assertTrue(MoreSearch.filter("", names, { listOf(it) }).isEmpty())
    }

    @Test fun calculatorsAreFoundByNameAndNumber() {
        val file = listOf("src/main/assets/catalog.tsv", "app/src/main/assets/catalog.tsv").map { File(it) }.first { it.exists() }
        val all = Catalog.parse(file.readText()).items.values.toList()
        val names = { c: com.lantechbd.onemate.engine.CatalogItem -> listOf(c.code, c.en, c.bn) }
        assertEquals("E5", MoreSearch.filter("e5", all, names).first().code)
        assertTrue(MoreSearch.filter("beam", all, names).any { it.code == "CV18" })
        assertTrue(MoreSearch.filter("a", all, names).size > 50)
    }

    @Test fun mostUsedCountsFromTheFirstUseAndKeepsTheOftenUsed() {
        var list = emptyList<Pair<String, Int>>()
        for (i in 1..14) list = UsageRank.used(list, "t:$i")
        list = UsageRank.used(list, "t:1")
        val ids = (1..14).map { "t:$it" }.toSet()
        val top = UsageRank.top(list, ids, 12, minUses = 1)
        assertEquals(12, top.size)
        assertEquals("t:1", top[0])
        // Among those opened once, the newer ones keep a place
        assertEquals("t:14", top[1])
        assertTrue("t:2" !in top && "t:3" !in top)
        assertTrue(UsageRank.top(list, ids, 12).isEmpty())
    }

    @Test fun financePagesCountAsTheFinanceTool() {
        assertEquals("finance", UsageRank.toolKey("finance@7"))
        assertEquals("eng@3", UsageRank.toolKey("eng@3"))
        assertEquals("qr", UsageRank.toolKey("qr"))
    }
}
