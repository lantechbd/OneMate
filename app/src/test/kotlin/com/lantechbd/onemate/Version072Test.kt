package com.lantechbd.onemate

import com.lantechbd.onemate.engine.ExportIndex
import com.lantechbd.onemate.engine.MeasureMath
import com.lantechbd.onemate.engine.QrCode
import com.lantechbd.onemate.engine.SavedItem
import com.lantechbd.onemate.engine.ResultScenes
import com.lantechbd.onemate.engine.SettingsSpec
import com.lantechbd.onemate.engine.SceneCodec
import com.lantechbd.onemate.engine.SceneSvg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version072Test {
    private val rows = listOf("Area" to "6", "Perimeter" to "12")
    private val inputs = listOf("a" to "3", "b" to "4", "c" to "5")

    @Test fun triangleDiagramExistsForValidSides() {
        assertNotNull(ResultScenes.diagram("tri_sss", listOf(3.0, 4.0, 5.0), false))
        assertNull(ResultScenes.diagram("tri_sss", listOf(1.0, 2.0, 10.0), false))
    }

    @Test fun boardWritesValidLookingSvg() {
        val d = ResultScenes.diagram("tri_sss", listOf(3.0, 4.0, 5.0), false)
        val svg = SceneSvg.toSvg(ResultScenes.board("Triangle", "Three sides", inputs, rows, d, false, "now"))
        assertTrue(svg.startsWith("<svg"))
        assertTrue(svg.trim().endsWith("</svg>"))
        assertTrue(svg.contains("Area"))
        assertTrue(svg.contains("#FFFFFF"))
    }

    @Test fun darkBoardIsBlack() {
        val svg = SceneSvg.toSvg(ResultScenes.board("T", "", emptyList(), rows, null, true, "now"))
        assertTrue(svg.contains("#000000"))
    }

    @Test fun svgEscapesText() {
        val svg = SceneSvg.toSvg(ResultScenes.board("a<b & c", "", emptyList(), listOf("x" to "1"), null, false, "s"))
        assertTrue(svg.contains("a&lt;b &amp; c"))
    }

    @Test fun sceneSurvivesEncodeDecode() {
        val d = ResultScenes.diagram("circle", listOf(2.5), false)
        val sc = ResultScenes.board("Circle", "", inputs, rows, d, false, "now")
        val back = SceneCodec.decode(SceneCodec.encode(sc))
        assertNotNull(back)
        assertEquals(SceneSvg.toSvg(sc), SceneSvg.toSvg(back!!))
    }

    @Test fun csvQuotesAndHasHeader() {
        val csv = ResultScenes.csv("T", "k", listOf("a" to "1,5"), listOf("r" to "say \"hi\""))
        assertTrue(csv.startsWith("Tool,Kind,Part,Name,Value"))
        assertTrue(csv.contains("\"1,5\""))
        assertTrue(csv.contains("\"say \"\"hi\"\"\""))
    }

    @Test fun numbersAreTrimmed() {
        assertEquals("3.5", ResultScenes.fmt(3.5))
        assertEquals("0", ResultScenes.fmt(-0.00001))
        assertEquals("12", ResultScenes.fmt(12.0))
    }

    @Test fun otherDiagramsBuild() {
        assertNotNull(ResultScenes.diagram("sector", listOf(5.0, 90.0), true))
        assertNotNull(ResultScenes.diagram("polygon", listOf(6.0, 2.0), false))
        assertNotNull(ResultScenes.diagram("two_points", listOf(0.0, 0.0, 3.0, 4.0), false))
        assertNotNull(ResultScenes.diagram("three_points", listOf(0.0, 0.0, 3.0, 0.0, 0.0, 4.0), false))
        assertNull(ResultScenes.diagram("unknown", listOf(1.0), false))
    }

    @Test fun unitsCoverAllLengths() {
        assertEquals(0, MeasureMath.unitIndex("mm"))
        assertEquals(3, MeasureMath.unitIndex("km"))
        assertEquals(0, MeasureMath.unitIndex("nonsense"))
        assertEquals(1.0, MeasureMath.inUnit(1_609_344.0, MeasureMath.unitIndex("mi")), 1e-12)
        assertEquals(12.0, MeasureMath.inUnit(304.8, MeasureMath.unitIndex("in")), 1e-9)
    }

    @Test fun lengthUnitSettingDefaultsToMillimetre() {
        assertEquals("mm", SettingsSpec.defaults("units")["lengthUnit"])
        assertEquals("mm", SettingsSpec.sanitize(mapOf("lengthUnit" to "parsec"))["lengthUnit"])
        assertEquals("ft", SettingsSpec.sanitize(mapOf("lengthUnit" to "ft"))["lengthUnit"])
    }

    @Test fun pathAndAreaInSpace() {
        val sq = listOf(doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(2.0, 0.0, 0.0), doubleArrayOf(2.0, 0.0, 3.0), doubleArrayOf(0.0, 0.0, 3.0))
        assertEquals(10.0, MeasureMath.pathLength(sq, true), 1e-9)
        assertEquals(7.0, MeasureMath.pathLength(sq, false), 1e-9)
        assertEquals(6.0, MeasureMath.polygonArea3(sq), 1e-9)
        // The same rectangle stood up on a wall
        val wall = listOf(doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(2.0, 0.0, 0.0), doubleArrayOf(2.0, 3.0, 0.0), doubleArrayOf(0.0, 3.0, 0.0))
        assertEquals(6.0, MeasureMath.polygonArea3(wall), 1e-9)
        assertEquals(0.0, MeasureMath.polygonArea3(sq.take(2)), 0.0)
    }

    @Test fun heightAndGround() {
        val a = doubleArrayOf(0.0, 1.0, 0.0); val b = doubleArrayOf(3.0, 3.5, 4.0)
        assertEquals(2.5, MeasureMath.verticalDelta(a, b), 1e-9)
        assertEquals(5.0, MeasureMath.horizontalDistance(a, b), 1e-9)
    }

    @Test fun haversineKnownDistance() {
        // One degree of latitude is about 111.2 km
        assertEquals(111_195.0, MeasureMath.haversine(0.0, 0.0, 1.0, 0.0), 200.0)
        assertEquals(0.0, MeasureMath.haversine(24.37, 88.6, 24.37, 88.6), 1e-6)
    }

    @Test fun projectionIdentityAndBehind() {
        val id = floatArrayOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f)
        val p = MeasureMath.project(id, 0.0, 0.0, 0.0, 1000.0, 2000.0)!!
        assertEquals(500.0, p[0], 1e-9)
        assertEquals(1000.0, p[1], 1e-9)
        val behind = floatArrayOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, -1f, 0f, 0f, 0f, 0f)
        assertNull(MeasureMath.project(behind, 0.0, 0.0, 1.0, 100.0, 100.0))
    }

    @Test fun exportIndexRoundTripAndFilter() {
        val a = SavedItem("1", 1000L, "Triangle", "PNG", "Shared")
        val b = SavedItem("2", 2000L, "Circle\tarea", "SVG", "Saved to Downloads")
        val list = ExportIndex.add(ExportIndex.add(emptyList(), a), b)
        assertEquals(listOf("2", "1"), list.map { it.id })
        val back = ExportIndex.decode(ExportIndex.encode(list))
        assertEquals(2, back.size)
        assertEquals("Circle area", back[0].title)
        assertEquals(1, ExportIndex.filter(back, "tri").size)
        assertEquals(2, ExportIndex.filter(back, " ").size)
        // The same id replaces the old line
        assertEquals(2, ExportIndex.add(list, a.copy(how = "Copied")).size)
        assertEquals(3, ExportIndex.add(list, SavedItem("3", 3L, "x", "y", "z"), 3).size)
        assertEquals(2, ExportIndex.add(list, SavedItem("3", 3L, "x", "y", "z"), 2).size)
    }

    @Test fun qrBoardHasModulesAndText() {
        val m = QrCode.encode("https://lantechbd.com")!!
        val svg = SceneSvg.toSvg(ResultScenes.qrBoard(m, "https://lantechbd.com", false))
        assertTrue(svg.contains("#000000"))
        assertTrue(svg.contains("lantechbd.com"))
        assertTrue(svg.length > 1000)
    }
}
