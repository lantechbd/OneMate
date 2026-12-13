package com.lantechbd.onemate

import com.lantechbd.onemate.engine.UnitExpr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 0.1.242: a number may start with the point in Convert (.5 in = 12.7 mm). */
class Version0242Test {
    @Test
    fun leadingPointNumberIsRead() {
        val read = UnitExpr.read(".5 in", null, UnitExpr.Sel("Length", "mm"))
        assertTrue(read is UnitExpr.Read.Ok)
        assertEquals("12.7 mm", UnitExpr.show((read as UnitExpr.Read.Ok).total, UnitExpr.Sel("Length", "mm"), null)?.text)
    }

    @Test
    fun leadingPointInASum() {
        val read = UnitExpr.read("1 in + .5 in", null, UnitExpr.Sel("Length", "in")) as UnitExpr.Read.Ok
        assertEquals("1.5 in", UnitExpr.show(read.total, UnitExpr.Sel("Length", "in"), null)?.text)
    }
}
