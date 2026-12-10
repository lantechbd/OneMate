package com.lantechbd.onemate

import com.lantechbd.onemate.engine.ModeFmt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** 0.1.160 is a clean-up build: the helpers that several modes now share must behave as their old copies did. */
class Version0160Test {
    @Test
    fun sharedDateHelperRejectsDaysThatDoNotExist() {
        assertNull(ModeFmt.date(30, 2, 2026))
        assertNull(ModeFmt.date(1, 13, 2026))
        assertNotNull(ModeFmt.date(29, 2, 2028))
    }

    @Test
    fun sharedDateHelperAddsDaysAcrossMonthsAndYears() {
        val c = ModeFmt.date(25, 12, 2026)!!
        assertEquals("25 Dec 2026", ModeFmt.dayText(c, 0))
        assertEquals("4 Jan 2027", ModeFmt.dayText(c, 10))
    }

    @Test
    fun nextStandardSizeCoversTheNeed() {
        val sizes = listOf(1.0, 1.5, 2.5, 4.0)
        assertEquals("2.5 mm²", ModeFmt.nextSize(sizes, 1.6, "mm²"))
        assertEquals("1.5 mm²", ModeFmt.nextSize(sizes, 1.5, "mm²"))
        assertEquals("> 4 mm²", ModeFmt.nextSize(sizes, 6.0, "mm²"))
    }
}
