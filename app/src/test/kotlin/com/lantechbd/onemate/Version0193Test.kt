package com.lantechbd.onemate

import com.lantechbd.onemate.engine.ArMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Version0193Test {
    private fun p(x: Double, y: Double, z: Double) = doubleArrayOf(x, y, z)

    @Test fun phoneLookingStraightAheadIsLevel() {
        // Looking along -z, screen up is +y, right is +x
        val t = ArMath.tilt(p(0.0, 0.0, -1.0), p(0.0, 1.0, 0.0), p(1.0, 0.0, 0.0))
        assertEquals(0.0, t[0], 1e-6)
        assertEquals(0.0, t[1], 1e-6)
    }

    @Test fun phonePointingAtTheFloorIsMinus90() {
        val t = ArMath.tilt(p(0.0, -1.0, 0.0), p(0.0, 0.0, -1.0), p(1.0, 0.0, 0.0))
        assertEquals(-90.0, t[0], 1e-6)
    }

    @Test fun rollOfAPhoneTwisted10Degrees() {
        val r = Math.toRadians(10.0)
        val t = ArMath.tilt(p(0.0, 0.0, -1.0), p(-Math.sin(r), Math.cos(r), 0.0), p(Math.cos(r), Math.sin(r), 0.0))
        assertEquals(10.0, t[1], 1e-6)
    }

    @Test fun slopeAndCorner() {
        assertEquals(45.0, ArMath.slopeDeg(p(0.0, 0.0, 0.0), p(1.0, 1.0, 0.0)), 1e-6)
        assertEquals(-30.0, ArMath.slopeDeg(p(0.0, 0.0, 0.0), p(Math.sqrt(3.0), -1.0, 0.0)), 1e-6)
        assertEquals(90.0, ArMath.cornerDeg(p(1.0, 0.0, 0.0), p(0.0, 0.0, 0.0), p(0.0, 0.0, 1.0)), 1e-6)
        assertEquals(180.0, ArMath.cornerDeg(p(-1.0, 0.0, 0.0), p(0.0, 0.0, 0.0), p(1.0, 0.0, 0.0)), 1e-6)
    }

    @Test fun deviationFromTheStraightLine() {
        val straight = listOf(p(0.0, 0.0, 0.0), p(0.5, 0.0, 0.0), p(1.0, 0.0, 0.0))
        assertEquals(0.0, ArMath.maxDeviation(straight), 1e-9)
        val bent = listOf(p(0.0, 0.0, 0.0), p(0.5, 0.0, 0.03), p(1.0, 0.0, 0.0))
        assertEquals(0.03, ArMath.maxDeviation(bent), 1e-9)
        assertEquals(0.0, ArMath.maxDeviation(listOf(p(0.0, 0.0, 0.0), p(1.0, 0.0, 0.0))), 1e-9)
    }

    @Test fun spreadBetweenTwoReadings() {
        assertEquals(20.0, ArMath.angleSpread(doubleArrayOf(-30.0, 2.0), doubleArrayOf(-50.0, 5.0)), 1e-9)
        assertTrue(ArMath.angleSpread(doubleArrayOf(0.0, 0.0), doubleArrayOf(1.0, 2.0)) < 15.0)
    }
}
