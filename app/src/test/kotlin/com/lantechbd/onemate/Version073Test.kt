package com.lantechbd.onemate

import com.lantechbd.onemate.engine.GeoFix
import com.lantechbd.onemate.engine.MeasureMath
import com.lantechbd.onemate.engine.MoreScenes
import com.lantechbd.onemate.engine.QrCode
import com.lantechbd.onemate.engine.QrScenes
import com.lantechbd.onemate.engine.QrStyle
import com.lantechbd.onemate.engine.cornerOutline
import com.lantechbd.onemate.engine.QrLogoMask
import com.lantechbd.onemate.engine.ResultScenes
import com.lantechbd.onemate.engine.SceneCodec
import com.lantechbd.onemate.engine.SceneSvg
import com.lantechbd.onemate.engine.SettingsSpec
import com.lantechbd.onemate.engine.Shape
import com.lantechbd.onemate.engine.StampOptions
import com.lantechbd.onemate.engine.VectorArrows
import com.lantechbd.onemate.engine.WalkRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Version073Test {
    @Test fun unitListHasEverythingAndKeepsOldIndexes() {
        val names = MeasureMath.UNITS.map { it.first }
        assertEquals(listOf("mm", "cm", "m", "km", "in", "ft", "yd", "mi"), names.take(8))
        assertTrue(names.containsAll(listOf("µm", "nm", "Å", "mil", "dm", "fathom", "chain", "furlong", "nmi", "AU", "ly", "pc", "হাত", "গজ")))
        assertEquals(names.size, names.toSet().size)
        assertEquals(457.2, MeasureMath.UNITS[MeasureMath.unitIndex("হাত")].second, 1e-9)
        assertEquals(names, SettingsSpec.ITEMS.first { it.key == "lengthUnit" }.choices)
    }

    @Test fun histogramBarsCountEveryValue() {
        val v = (1..40).map { it.toDouble() }
        val counts = MoreScenes.histogramCounts(v, MoreScenes.binCount(v.size))
        assertEquals(40, counts.sum())
        assertNotNull(MoreScenes.histogram(v, false))
        assertNull(MoreScenes.histogram(listOf(1.0), false))
    }

    @Test fun quantilesAndNiceSteps() {
        assertEquals(2.5, MoreScenes.quantile(listOf(1.0, 2.0, 3.0, 4.0), 0.5), 1e-9)
        assertEquals(1.75, MoreScenes.quantile(listOf(1.0, 2.0, 3.0, 4.0), 0.25), 1e-9)
        assertEquals(2.0, MoreScenes.niceStep(10.0, 5), 1e-9)
        assertEquals(1.0, MoreScenes.niceStep(0.0), 1e-9)
    }

    @Test fun boxPlotMarksOutliers() {
        val shapes = MoreScenes.boxPlot(listOf(1.0, 2.0, 3.0, 4.0, 5.0, 100.0), false)!!
        assertTrue(shapes.any { it is Shape.Dot })
        assertTrue(shapes.filterIsInstance<Shape.Label>().any { it.text == "median" })
    }

    @Test fun scatterDrawsFitLine() {
        val shapes = MoreScenes.scatter(listOf(1.0, 2.0, 3.0, 4.0), listOf(2.0, 4.0, 6.0, 8.0), false)!!
        assertTrue(shapes.filterIsInstance<Shape.Label>().any { it.text.startsWith("y = 2x") })
        assertNull(MoreScenes.scatter(listOf(1.0), listOf(1.0), false))
    }

    @Test fun functionGraphMarksRoots() {
        val shapes = MoreScenes.functionGraph({ x -> x * x - 4 }, -4.0, 4.0, listOf(-2.0, 2.0), true)!!
        assertEquals(2, shapes.count { it is Shape.Dot })
        assertNull(MoreScenes.functionGraph({ it }, 1.0, 1.0, emptyList(), false))
    }

    @Test fun vectorArrowsFollowTheOperation() {
        val x = Triple(1.0, 2.0, 3.0); val y = Triple(4.0, 5.0, 6.0); val r = Triple(5.0, 7.0, 9.0)
        assertEquals(3, VectorArrows.arrows("X + Y", x, y, r).size)
        assertEquals(2, VectorArrows.arrows("unit X", x, y, r).size)
        val shapes = MoreScenes.vectors(VectorArrows.arrows("X + Y", x, y, r), false)!!
        assertTrue(shapes.filterIsInstance<Shape.Label>().any { it.text.startsWith("R = (5, 7, 9)") })
    }

    @Test fun trackLabelsEveryLeg() {
        val path = listOf(0.0 to 0.0, 30.0 to 0.0, 30.0 to 40.0)
        assertEquals(70.0, MoreScenes.trackLength(path), 1e-9)
        val shapes = MoreScenes.track(path, false)!!
        val labels = shapes.filterIsInstance<Shape.Label>().map { it.text }
        assertTrue(labels.contains("30 m")); assertTrue(labels.contains("40 m"))
        assertTrue(labels.contains("Start")); assertTrue(labels.contains("End"))
        assertNull(MoreScenes.track(listOf(0.0 to 0.0), false))
    }

    @Test fun stampLineFollowsTheOptions() {
        val o = StampOptions(on = true, name = "My Shop", showVersion = true, showDate = true, showTool = true, showPlace = true, custom = "0171")
        assertEquals("My Shop  ·  Geometry  ·  v0.1.73  ·  25 Nov 2026  ·  Rajshahi  ·  0171", StampOptions.line(o, "Geometry", "0.1.73", "25 Nov 2026", "Rajshahi"))
        assertEquals("", StampOptions.line(o.copy(on = false), "G", "1", "d", "p"))
        assertEquals("25 Nov", StampOptions.line(StampOptions(name = "", showDate = true), "G", "1", "25 Nov", ""))
        assertEquals(o, StampOptions.decode(o.encode()))
        assertEquals(StampOptions(), StampOptions.decode("broken"))
    }

    @Test fun boardUsesTheStampAsGiven() {
        val rows = listOf("x" to "1")
        val none = SceneSvg.toSvg(ResultScenes.board("T", "", emptyList(), rows, null, false, ""))
        assertTrue(!none.contains("OneMate"))
        val some = SceneSvg.toSvg(ResultScenes.board("T", "", emptyList(), rows, null, false, "My Shop", stampPos = 2))
        assertTrue(some.contains("My Shop") && some.contains("text-anchor=\"end\""))
    }

    @Test fun qrStyleRoundTripsAndWarns() {
        val s = QrStyle(boxW = 500.0, boxH = 400.0, padding = 10.0, borderOn = true, borderW = 12.0, level = 0, logo = "LT")
        assertEquals(s.clamped(), QrStyle.decode(s.encode()))
        val w = s.warnings(25)
        assertTrue(w.contains("padding")); assertTrue(w.contains("logo"))
        assertTrue(QrStyle(fg = 0xFFCCCCCC.toInt()).warnings(25).contains("contrast"))
        assertTrue(QrStyle().warnings(25).isEmpty())
        assertEquals(QrStyle(), QrStyle.decode("x"))
        assertEquals(2400.0, QrStyle(boxW = 99999.0).clamped().boxW, 1e-9)
    }

    @Test fun qrCornersCanDiffer() {
        val m = QrCode.encode("hello", 1)!!
        val mixed = QrScenes.scene(m, QrStyle(radius = 40.0, radiusBR = 0.0, cornerKind = 2), "hello", false, "")
        assertTrue(mixed.items.first() is Shape.Poly)
        val same = QrScenes.scene(m, QrStyle(radius = 40.0), "hello", false, "")
        assertTrue(same.items.first() is Shape.Box)
        val s = QrStyle(radius = 30.0, radiusTR = 5.0, radiusBL = 12.0, cornerKind = 1)
        assertEquals(s.clamped(), QrStyle.decode(s.encode()))
        assertEquals(listOf(30.0, 5.0, 30.0, 12.0), s.corners())
        val (xs, ys) = cornerOutline(0.0, 0.0, 100.0, 100.0, listOf(20.0, 20.0, 20.0, 20.0), 0)
        assertTrue(xs.all { it in -1e-6..100.0 + 1e-6 } && ys.all { it in -1e-6..100.0 + 1e-6 })
        assertEquals(4 * 17, xs.size)
    }

    @Test fun qrPictureAndTextSwitches() {
        val dark = BooleanArray(QrLogoMask.SIDE * QrLogoMask.SIDE) { it % 7 == 0 }
        val hex = QrLogoMask.encode(dark)
        assertEquals(1024, hex.length)
        assertTrue(QrLogoMask.decode(hex)!!.contentEquals(dark))
        assertNull(QrLogoMask.decode("zz"))
        val s = QrStyle(showStamp = false, showCaption = false, logoBits = hex, level = 3)
        assertEquals(s.clamped(), QrStyle.decode(s.encode()))
        val m = QrCode.encode("hello", 3)!!
        val withPic = QrScenes.scene(m, s, "hello", false, "stamp")
        assertTrue(withPic.items.size > QrScenes.scene(m, QrStyle(level = 3), "hello", false, "stamp").items.size - 2)
        assertTrue(withPic.items.filterIsInstance<Shape.Label>().isEmpty())
        val plain = QrScenes.scene(m, QrStyle(level = 3), "hello", false, "stamp")
        assertEquals(2, plain.items.filterIsInstance<Shape.Label>().size)
        assertTrue(QrStyle(logoBits = hex, level = 1).warnings(25).contains("logo"))
    }

    @Test fun qrLevelsChangeCapacity() {
        val text = "x".repeat(200)
        assertNotNull(QrCode.encode(text, 0))
        assertNull(QrCode.encode(text, 3))
        assertNotNull(QrCode.encode("https://lantechbd.com", 3))
        val a = QrCode.encode("hello", 0)!!; val b = QrCode.encode("hello", 3)!!
        assertEquals(21, a.size)
        assertTrue(b.size >= a.size)
    }

    @Test fun qrSceneFollowsTheBoxAndStyle() {
        val m = QrCode.encode("hello", 1)!!
        val rect = QrScenes.scene(m, QrStyle(boxW = 600.0, boxH = 400.0, borderOn = true, borderW = 10.0), "hello", false, "stamp")
        val box = rect.items.first() as Shape.Box
        assertEquals(600.0, box.w, 1e-9); assertEquals(400.0, box.h, 1e-9); assertEquals(10.0, box.strokeW, 1e-9)
        val round = QrScenes.scene(m, QrStyle(roundDots = true, logo = "LT", level = 3), "hello", true, "")
        assertTrue(round.items.any { it is Shape.Dot })
        assertTrue(round.items.filterIsInstance<Shape.Label>().any { it.text == "LT" })
        assertNotNull(SceneCodec.decode(SceneCodec.encode(round)))
    }

    @Test fun dumpQrForDecoder() {
        val dir = File("/tmp/qrdump"); dir.mkdirs()
        val texts = listOf("hello", "https://lantechbd.com/shop?a=1&b=2", "বাংলা লেখা OneMate 0.1.73", "x".repeat(60))
        for (lv in 0..3) for ((i, t) in texts.withIndex()) {
            val m = QrCode.encode(t, lv) ?: continue
            File(dir, "q_${lv}_$i.txt").writeText(t + "\n" + m.joinToString("\n") { r -> r.joinToString("") { if (it) "1" else "0" } })
        }
    }

    @Test fun walkRecordMeasuresAndExports() {
        val t0 = 1_700_000_000_000L
        val fixes = listOf(GeoFix(24.3745, 88.6042, t0, 5.0), GeoFix(24.3750, 88.6042, t0 + 60_000, 6.0), GeoFix(24.3750, 88.6048, t0 + 120_000, 4.0))
        val d = WalkRecord.distance(fixes)
        assertTrue(d > 100.0 && d < 200.0)
        assertEquals(120_000L, WalkRecord.durationMs(fixes))
        assertTrue(WalkRecord.speedKmh(fixes) > 0.0)
        val path = WalkRecord.localPath(fixes)
        assertEquals(0.0, path[0].first, 1e-9)
        assertEquals(d, MoreScenes.trackLength(path), d * 0.01)
        assertEquals(fixes, WalkRecord.fromCsv(WalkRecord.csv(fixes)))
        val gpx = WalkRecord.gpx(fixes, "Walk <1>")
        assertTrue(gpx.contains("<trkpt lat=\"24.3745\"") && gpx.contains("Walk &lt;1&gt;"))
        assertEquals("2 min 05 s", WalkRecord.durationText(125_000))
        assertEquals(60, WalkRecord.thin((0..500).map { it.toDouble() to 0.0 }, 60).size)
        assertEquals(6.0, WalkRecord.errorMetres(fixes), 1e-9)
    }
}
