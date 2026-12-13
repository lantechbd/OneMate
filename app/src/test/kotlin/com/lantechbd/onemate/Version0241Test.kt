package com.lantechbd.onemate

import com.lantechbd.onemate.engine.UnitExpr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 0.1.241: the unit menu lists everyday kinds and units first, and Length has the mil. */
class Version0241Test {
    @Test
    fun everydayKindsComeFirstAndRareOnesLast() {
        val titles = UnitExpr.titles()
        assertEquals(listOf("Length", "Mass", "Currency", "Temperature"), titles.take(4))
        assertTrue(titles.indexOf("Area") < titles.indexOf("Typography"))
        assertEquals("Typography", titles.last())
    }

    @Test
    fun everydayUnitsComeFirst() {
        assertEquals(listOf("in", "m", "km", "ft"), UnitExpr.unitsOf("Length").take(4))
        assertEquals(listOf("kg", "lb", "g"), UnitExpr.unitsOf("Mass").take(3))
        assertTrue("mil" in UnitExpr.unitsOf("Length"))
    }

    @Test
    fun milIsAThousandthOfAnInch() {
        val read = UnitExpr.read("1000 mil", null, UnitExpr.Sel("Length", "in")) as UnitExpr.Read.Ok
        assertEquals("1 in", UnitExpr.show(read.total, UnitExpr.Sel("Length", "in"), null)?.text)
    }
}
