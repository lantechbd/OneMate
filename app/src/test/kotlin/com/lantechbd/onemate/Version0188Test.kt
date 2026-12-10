package com.lantechbd.onemate

import com.lantechbd.onemate.engine.ArMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class Version0188Test {
    @Test fun alongAStraightLine() {
        val line = listOf(doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(1.0, 0.0, 0.0))
        val a = ArMath.along(line, false, doubleArrayOf(0.3, 0.05, 0.0))!!
        assertEquals(0.3, a.travelled, 1e-9)
        assertEquals(1.0, a.total, 1e-9)
        assertEquals(0.05, a.offset, 1e-9)
    }

    @Test fun alongABentLineCountsTheEarlierSide() {
        val bent = listOf(doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(1.0, 0.0, 0.5))
        val a = ArMath.along(bent, false, doubleArrayOf(1.0, 0.0, 0.2))!!
        assertEquals(1.2, a.travelled, 1e-9)
        assertEquals(1.5, a.total, 1e-9)
    }

    @Test fun alongIsNullFarFromTheLineAndClampsAtTheEnds() {
        val line = listOf(doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(1.0, 0.0, 0.0))
        assertNull(ArMath.along(line, false, doubleArrayOf(0.5, 0.0, 0.6)))
        assertEquals(1.0, ArMath.along(line, false, doubleArrayOf(1.1, 0.0, 0.0))!!.travelled, 1e-9)
        assertNull(ArMath.along(listOf(doubleArrayOf(0.0, 0.0, 0.0)), false, doubleArrayOf(0.0, 0.0, 0.0)))
    }

    @Test fun closedShapeAddsTheClosingSide() {
        val tri = listOf(doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 1.0))
        val a = ArMath.along(tri, true, doubleArrayOf(0.0, 0.0, 0.5))
        assertNotNull(a)
        assertEquals(2.0 + Math.sqrt(2.0), a!!.total, 1e-9)
    }

    @Test fun zoomKeepsTheCentreAndScalesAroundIt() {
        assertEquals(0.2f, ArMath.zoomSource(0.2f, 0.2f, 3f), 1e-6f)
        assertEquals(0.2f + 0.8f / 2f, ArMath.zoomSource(1.0f, 0.2f, 2f), 1e-6f)
        assertEquals(0.5f, ArMath.zoomSource(0.5f, 0.0f, 1f), 1e-6f)
    }

    @Test fun unitsCommonFirstThenAToZ() {
        val all = listOf("mm", "cm", "m", "km", "in", "ft", "yd", "AU", "ly", "Å", "হাত", "গজ")
        val o = ArMath.orderUnits(all, listOf("mm", "cm", "m", "in", "ft", "হাত", "গজ"))
        assertEquals(listOf("mm", "cm", "m", "in", "ft", "হাত", "গজ"), o.take(7))
        assertEquals(listOf("AU", "km", "ly", "yd"), o.drop(7).filter { it != "Å" })
        assertEquals(all.size, o.size)
    }

    @Test fun ringAndPinSizesFollowThePercent() {
        assertEquals(12f, ArMath.ringRadiusDp(0), 1e-6f)
        assertEquals(40f, ArMath.ringRadiusDp(100), 1e-6f)
        assertEquals(19f, ArMath.ringRadiusDp(25), 1e-6f)
        assertEquals(6f, ArMath.pinRadiusDp(0), 1e-6f)
        assertEquals(16f, ArMath.pinRadiusDp(200), 1e-6f)
    }
}
