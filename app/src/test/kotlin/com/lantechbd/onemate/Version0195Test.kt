package com.lantechbd.onemate

import com.lantechbd.onemate.engine.TiltMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version0195Test {
    @Test fun flatTiltLyingAndUpright() {
        assertEquals(0.0, TiltMath.flatTilt(0.0, 0.0, 9.81), 0.01)
        assertEquals(90.0, TiltMath.flatTilt(0.0, 9.81, 0.0), 0.01)
        assertEquals(45.0, TiltMath.flatTilt(0.0, 6.937, 6.937), 0.05)
    }

    @Test fun slopeForms() {
        assertEquals(100.0, TiltMath.percent(45.0)!!, 0.01)
        assertEquals(12.0, TiltMath.riseIn12(45.0)!!, 0.01)
        assertEquals(1.0, TiltMath.runPerRise(45.0)!!, 0.001)
        assertNull(TiltMath.percent(89.5))
        assertNull(TiltMath.runPerRise(0.0))
    }

    @Test fun heightWithEyeHeight() {
        // 10 m away, top at 45 degrees, eye 1.6 m -> 11.6 m
        assertEquals(11.6, TiltMath.heightWithEye(10.0, 45.0, 1.6)!!, 0.001)
        assertNull(TiltMath.heightWithEye(10.0, 90.0, 1.6))
    }

    @Test fun heightRangeBracketsTheValue() {
        val r = TiltMath.heightRange(10.0, 40.0, -5.0, 0.5)!!
        assertTrue(r[0] < r[1] && r[1] < r[2])
        assertEquals(MeasureMathHelper.h(10.0, 40.0, -5.0), r[1], 1e-9)
    }

    @Test fun feetInchesText() {
        assertEquals("1 ft 0 in", TiltMath.feetInches(304.8))
        assertEquals("5 ft 7 1/2 in", TiltMath.feetInches(1714.5))
        assertEquals("0 in", TiltMath.feetInches(0.0))
    }

    @Test fun steadyMeter() {
        val m = TiltMath.SteadyMeter(5, 0.3)
        repeat(4) { m.add(10.0) }
        assertFalse(m.steady)
        m.add(10.1)
        assertTrue(m.steady)
        assertEquals(10.02, m.average, 0.001)
        m.add(12.0)
        assertFalse(m.steady)
        assertNotNull(m.quality)
    }
}

private object MeasureMathHelper {
    fun h(d: Double, top: Double, bottom: Double): Double =
        d * (Math.tan(Math.toRadians(top)) - Math.tan(Math.toRadians(bottom)))
}

class Version0195SideTest {
    @Test fun riseAndSlopeOfASide() {
        val a = doubleArrayOf(0.0, 0.0, 0.0)
        val b = doubleArrayOf(1.0, 1.0, 0.0)
        assertEquals(1.0, TiltMath.riseOfSide(a, b), 1e-9)
        assertEquals(45.0, TiltMath.slopeOfSide(a, b), 1e-6)
        assertEquals(0.0, TiltMath.slopeOfSide(a, doubleArrayOf(2.0, 0.0, 1.0)), 1e-9)
    }
}

class Version0196Test {
    @Test fun medianOddAndEven() {
        assertEquals(0.9, com.lantechbd.onemate.engine.CalibMath.median(listOf(1.0, 0.8, 0.9))!!, 1e-9)
        assertEquals(0.85, com.lantechbd.onemate.engine.CalibMath.median(listOf(0.8, 0.9))!!, 1e-9)
        assertNull(com.lantechbd.onemate.engine.CalibMath.median(emptyList()))
    }

    @Test fun samplesKeepLastFiveAndRejectWrongOnes() {
        var l = emptyList<Double>()
        for (v in listOf(0.9, 0.91, 0.92, 0.93, 0.94, 0.95)) l = com.lantechbd.onemate.engine.CalibMath.addSample(l, v)
        assertEquals(listOf(0.91, 0.92, 0.93, 0.94, 0.95), l)
        assertEquals(l, com.lantechbd.onemate.engine.CalibMath.addSample(l, 3.0))
        assertEquals(l, com.lantechbd.onemate.engine.CalibMath.addSample(l, Double.NaN))
    }

    @Test fun oneBadCheckDoesNotMoveTheMedianMuch() {
        val l = listOf(0.91, 0.90, 0.92, 0.91, 1.60)
        assertEquals(0.91, com.lantechbd.onemate.engine.CalibMath.median(l)!!, 1e-9)
    }

    @Test fun lengthUnitsToMm() {
        assertEquals(203.2, com.lantechbd.onemate.engine.CalibMath.toMm(8.0, "in")!!, 1e-9)
        assertEquals(300.0, com.lantechbd.onemate.engine.CalibMath.toMm(30.0, "cm")!!, 1e-9)
        assertNull(com.lantechbd.onemate.engine.CalibMath.toMm(1.0, "ft2"))
    }

    @Test fun wallZeroAndCorrection() {
        // Phone reads +0.8 against the wall and -0.4 turned round: the zero error is 0.6 degrees
        val z = com.lantechbd.onemate.engine.CalibMath.wallZero(0.8, -0.4)
        assertEquals(0.6, z, 1e-9)
        assertEquals(0.2, com.lantechbd.onemate.engine.CalibMath.corrected(0.8, z), 1e-9)
    }

    @Test fun tenInchesOnTheScreenEightOnTheRulerGivesPointEight() {
        val f = ArMathAlias.factor(8.0 * 25.4 / 1000.0, 10.0 * 25.4 / 1000.0)
        assertEquals(0.8, f!!, 1e-9)
    }
}

private object ArMathAlias {
    fun factor(known: Double, measured: Double): Double? = com.lantechbd.onemate.engine.ArMath.calibrationFactor(known, measured)
}

class Version01962Test {
    @org.junit.Test
    fun loupeNeverCrashesOnTinyScreen() {
        // Before the first layout the box is 1 x 1 px: the bubble must still be placed without an exception
        val p = com.lantechbd.onemate.engine.ArMath.loupePlace(0.0, 0.0, 300.0, 170.0, 1.0, 1.0)
        org.junit.Assert.assertEquals(0.0, p[0], 0.0)
        org.junit.Assert.assertEquals(0.0, p[1], 0.0)
    }

    @org.junit.Test
    fun loupeStaysOnNormalScreen() {
        val p = com.lantechbd.onemate.engine.ArMath.loupePlace(500.0, 900.0, 300.0, 170.0, 1080.0, 2000.0)
        org.junit.Assert.assertTrue(p[0] in 0.0..780.0 && p[1] in 0.0..1700.0)
    }
}
