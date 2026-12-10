package com.lantechbd.onemate

import com.lantechbd.onemate.engine.ArExport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Version01882Test {
    private val square = listOf(doubleArrayOf(0.0, 0.0), doubleArrayOf(1.0, 0.0), doubleArrayOf(1.0, 1.0), doubleArrayOf(0.0, 1.0))

    @Test fun dxfClosedShapeHasFourLinesInMillimetres() {
        val d = ArExport.dxf(square, true, listOf("a", "b", "c", "d"), "Area")
        assertEquals(4, Regex("\nLINE\n").findAll(d).count())
        assertEquals(4, Regex("\nCIRCLE\n").findAll(d).count())
        assertTrue(d.contains("1000.000"))
        assertTrue(d.trimEnd().endsWith("EOF"))
    }

    @Test fun dxfOpenShapeHasOneLessLine() {
        val d = ArExport.dxf(square, false, emptyList(), "")
        assertEquals(3, Regex("\nLINE\n").findAll(d).count())
    }

    @Test fun svgIsRealSize() {
        val s = ArExport.svg(square, true, listOf("1 m"), "T & U")
        assertTrue(s.contains("mm\""))
        assertTrue(s.contains("T &amp; U"))
        assertEquals(4, Regex("<line ").findAll(s).count())
    }

    @Test fun smallDrawingKeepsTrueSize() {
        val f = ArExport.fit(square)
        assertEquals(1, f.ratio)
        assertEquals("1:1", f.scaleText)
        assertTrue(f.widthPt > 100 && f.heightPt > f.widthPt - 1)
    }

    @Test fun hugeDrawingIsFittedToTheLargestPage() {
        val big = listOf(doubleArrayOf(0.0, 0.0), doubleArrayOf(40.0, 0.0), doubleArrayOf(40.0, 20.0))
        val f = ArExport.fit(big)
        assertTrue(f.ratio > 1)
        assertTrue(f.widthPt <= 14400 && f.heightPt <= 14400)
    }
}
