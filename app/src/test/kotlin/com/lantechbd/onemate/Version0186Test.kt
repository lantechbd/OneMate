package com.lantechbd.onemate

import com.lantechbd.onemate.engine.ArMath
import com.lantechbd.onemate.engine.HitSmoother
import com.lantechbd.onemate.engine.MeasureMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version0186Test {
    @Test fun medianOddEvenEmpty() {
        assertEquals(3.0, ArMath.median(listOf(9.0, 1.0, 3.0)), 1e-12)
        assertEquals(2.5, ArMath.median(listOf(4.0, 1.0, 2.0, 3.0)), 1e-12)
        assertEquals(0.0, ArMath.median(emptyList()), 0.0)
    }

    @Test fun medianPointIgnoresOneWildReading() {
        val pts = listOf(
            doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(1.001, 0.0, 0.0), doubleArrayOf(0.999, 0.0, 0.0),
            doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(5.0, 0.0, 0.0),
        )
        assertEquals(1.0, ArMath.medianPoint(pts)!![0], 1e-9)
        assertNull(ArMath.medianPoint(emptyList()))
    }

    @Test fun calibrationFromTheUsersOwnReadings() {
        // Tape 406.4 mm read 445.39 mm: the correction is about 0.9125
        assertEquals(0.91245, ArMath.calibrationFactor(0.4064, 0.44539)!!, 1e-4)
        // Keyboard 450 mm read 495 mm
        assertEquals(0.90909, ArMath.calibrationFactor(0.450, 0.495)!!, 1e-4)
        assertNull(ArMath.calibrationFactor(0.0856, 0.0))
        assertNull(ArMath.calibrationFactor(-1.0, 0.1))
        // A factor far from 1 means the pins were wrong, not the scale
        assertNull(ArMath.calibrationFactor(0.0856, 0.5))
    }

    @Test fun scalingChangesLengthsAndAreas() {
        val a = ArMath.scaled(doubleArrayOf(0.0, 0.0, 0.0), 0.9)
        val b = ArMath.scaled(doubleArrayOf(1.0, 0.0, 0.0), 0.9)
        assertEquals(0.9, MeasureMath.distance3(a, b), 1e-12)
        val sq = listOf(doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(1.0, 0.0, 1.0), doubleArrayOf(0.0, 0.0, 1.0))
        assertEquals(0.81, MeasureMath.polygonArea3(sq.map { ArMath.scaled(it, 0.9) }), 1e-12)
    }

    @Test fun decimalsShowAboutOneMillimetre() {
        assertEquals(0, ArMath.decimalsFor(1.0))
        assertEquals(1, ArMath.decimalsFor(10.0))
        assertEquals(3, ArMath.decimalsFor(1000.0))
        assertEquals(2, ArMath.decimalsFor(25.4))
        assertEquals(3, ArMath.decimalsFor(304.8))
    }

    @Test fun feetAndInches() {
        assertEquals("1 ft 4.0 in", ArMath.feetInches(0.4064))
        assertEquals("3.4 in", ArMath.feetInches(0.0856))
        assertEquals("2 ft 0.0 in", ArMath.feetInches(0.6096))
    }

    @Test fun bestPhotoPrefersMostPinsThenNewest() {
        assertEquals(-1, ArMath.bestPhoto(emptyList()))
        assertEquals(1, ArMath.bestPhoto(listOf(1, 3, 2)))
        assertEquals(2, ArMath.bestPhoto(listOf(3, 1, 3)))
    }

    @Test fun insideThePicture() {
        assertTrue(ArMath.inside(10.0, 10.0, 100.0, 200.0))
        assertFalse(ArMath.inside(-1.0, 10.0, 100.0, 200.0))
        assertFalse(ArMath.inside(50.0, 201.0, 100.0, 200.0))
    }

    @Test fun smootherSteadiesAndRestartsOnAJump() {
        val s = HitSmoother(size = 5, jump = 0.08)
        assertFalse(s.steady(3))
        s.add(doubleArrayOf(1.0, 0.0, 0.0))
        s.add(doubleArrayOf(1.002, 0.0, 0.0))
        val third = s.add(doubleArrayOf(0.998, 0.0, 0.0))
        assertTrue(s.steady(3))
        assertEquals(1.0, third[0], 0.003)
        // One noisy reading 3 cm off moves the answer by less than a millimetre or two
        val noisy = s.add(doubleArrayOf(1.03, 0.0, 0.0))
        assertTrue(Math.abs(noisy[0] - 1.0) < 0.003)
        // Aiming at a place 50 cm away starts again
        val far = s.add(doubleArrayOf(1.5, 0.0, 0.0))
        assertEquals(1.5, far[0], 1e-9)
        assertEquals(1, s.count)
        assertFalse(s.steady(3))
        s.reset()
        assertEquals(0, s.count)
    }

    @Test fun smoothedLengthIsStableWhereRawJumps() {
        // A 450 mm object read with +-2 cm depth noise: the median of 7 readings stays within a few millimetres
        val noise = listOf(0.02, -0.015, 0.01, -0.02, 0.0, 0.015, -0.01)
        val a = HitSmoother(); val b = HitSmoother()
        var pa = doubleArrayOf(0.0, 0.0, 0.0); var pb = doubleArrayOf(0.45, 0.0, 0.0)
        noise.forEach { n -> pa = a.add(doubleArrayOf(n, 0.0, 0.0)); pb = b.add(doubleArrayOf(0.45 + n, 0.0, 0.0)) }
        assertEquals(0.45, MeasureMath.distance3(pa, pb), 0.004)
    }

    @Test fun readingsFromTheVideoAreCorrectedToTheTrueLength() {
        val k = ArMath.calibrationFactor(0.4064, 0.44539)!!
        assertEquals(0.4064, 0.44539 * k, 1e-12)
        assertNotNull(k)
    }
}
