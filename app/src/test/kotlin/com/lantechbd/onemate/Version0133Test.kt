package com.lantechbd.onemate

import com.lantechbd.onemate.engine.Catalog
import com.lantechbd.onemate.engine.PageStyle
import com.lantechbd.onemate.engine.PageStyles
import com.lantechbd.onemate.ui.CatalogIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Version0133Test {
    private val catalog: Catalog by lazy {
        val file = listOf("src/main/assets/catalog.tsv", "app/src/main/assets/catalog.tsv").map { File(it) }.first { it.exists() }
        Catalog.parse(file.readText(Charsets.UTF_8))
    }

    private fun count(family: String) = catalog.items.keys.count { Catalog.familyOf(it) == family }

    @Test
    fun everyListIsComplete() {
        val expected = mapOf(
            "P" to 46, "O" to 5, "M" to 42, "E" to 61, "EL" to 109, "MC" to 88, "CV" to 116, "AG" to 309, "AX" to 36,
            "EX" to 12, "AD" to 12, "IP" to 14, "AS" to 8, "MR" to 6, "CH" to 14, "MT" to 11, "TX" to 10, "PG" to 10,
            "BM" to 14, "AR" to 9, "AF" to 9, "NS" to 5, "SF" to 9, "EM" to 4,
        )
        expected.forEach { (family, n) -> assertEquals(family, n, count(family)) }
        assertEquals(959, catalog.items.size)
    }

    @Test
    fun namesAndIconsAreFilled() {
        catalog.items.values.forEach {
            assertTrue(it.code, it.en.isNotBlank() && it.bn.isNotBlank())
            assertTrue(it.code + " " + it.icon, it.icon in CatalogIcons.names)
        }
        catalog.sections.forEach { assertTrue(it.mode + it.key + " " + it.icon, it.icon in CatalogIcons.names) }
        catalog.divisions.forEach { assertTrue(it.id, it.icon in CatalogIcons.names) }
    }

    @Test
    fun everyListedCodeExists() {
        catalog.sections.forEach { s -> (s.basic + s.more).forEach { assertTrue(s.mode + s.key + " " + it, it in catalog.items) } }
    }

    @Test
    fun theModesHaveTheirBasicAndAllLists() {
        val basics = mapOf("prog" to 11, "med" to 12, "elec" to 12, "elcn" to 31, "mech" to 18, "civil" to 18, "agri" to 81)
        val totals = mapOf("prog" to 50, "med" to 42, "elec" to 61, "elcn" to 109, "mech" to 88, "civil" to 116, "agri" to 345)
        basics.forEach { (mode, n) -> assertEquals(mode, n, catalog.basicOf(catalog.sectionsOf(mode)).size) }
        totals.forEach { (mode, n) -> assertEquals(mode, n, catalog.modeItems(mode).size) }
        // Serial order inside a family
        val civil = catalog.modeItems("civil").map { Catalog.numberOf(it.code) }
        assertEquals(civil.sorted(), civil)
    }

    @Test
    fun engineeringDepartmentsOpenAList() {
        assertEquals(8, catalog.divisions.size)
        assertEquals(94, catalog.sectionsOf("eng").size)
        assertEquals(102, catalog.depts.size)
        catalog.depts.forEach { assertNotNull(it.id, catalog.section("eng", it.page)) }
        catalog.divisions.forEach { assertTrue(it.id, catalog.deptsOf(it.id).isNotEmpty()) }
        // A page name never mixes up a division (one letter) and a department
        assertTrue(catalog.depts.all { it.id.length > 1 })
    }

    @Test
    fun linksPointAtToolsOfTheApp() {
        val tools = setOf("eng", "finance", "convert", "geometry", "basen", "program", "numth", "qr", "stats", "chem", "agri", "med", "prog", "progtext", "measure", "elec", "tapcount", "elcn", "flashquiz", "oled", "algoanim", "netlab", "devinfo")
        val linked = catalog.items.values.filter { it.link.isNotEmpty() }
        assertTrue(linked.size > 30)
        linked.forEach {
            assertTrue(it.code + " " + it.link, it.target.substringBefore('@') in tools)
            if (it.target.startsWith("eng@")) assertTrue(it.link, it.target.substringAfter('@').toInt() in 0..256)
            if (it.target.startsWith("finance@")) assertTrue(it.link, it.target.substringAfter('@').toInt() in 0..12)
        }
        assertTrue(catalog.items.getValue("E1").ready)
        assertTrue(catalog.items.getValue("MC8").partial)
        assertEquals("med@0", catalog.items.getValue("M1").target)
        // A calculator that is not built yet has no link
        assertTrue(catalog.items.values.any { !it.ready && it.target.isEmpty() })
    }

    @Test
    fun searchFindsByNumberAndByEitherLanguage() {
        val pool = catalog.modeItems("agri")
        assertEquals("AG10", catalog.search(pool, "ag10").first().code)
        assertTrue(catalog.search(pool, "মাশরুম").any { it.code == "AG73" })
        assertTrue(catalog.search(pool, "mushroom").any { it.code == "AG73" })
        assertTrue(catalog.search(pool, "  ").isEmpty())
        assertTrue(catalog.search(pool, "zzzz").isEmpty())
    }

    @Test
    fun allCatalogPagesShareOnePageSetting() {
        val id = PageStyles.idOf("Calc", "cat:eng/A1", false)
        assertEquals("t.cat", id)
        assertEquals(id, PageStyles.idOf("Calc", "cat:agri", false))
        assertEquals(1, PageStyles.put(emptyMap(), id, PageStyle(text = 115)).size)
    }
}
