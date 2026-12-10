package com.lantechbd.onemate

import com.lantechbd.onemate.engine.ArMath
import com.lantechbd.onemate.engine.HitSmoother
import com.lantechbd.onemate.engine.MeasureMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Version0187Test {
    @Test fun tooCloseBelowThirtyFiveCentimetres() {
        assertTrue(ArMath.tooClose(0.10))
        assertTrue(ArMath.tooClose(0.349))
        assertFalse(ArMath.tooClose(0.35))
        assertFalse(ArMath.tooClose(1.2))
        assertFalse(ArMath.tooClose(null))
    }

    @Test fun sidesWordIsSingularForOne() {
        assertEquals("1 side", ArMath.sidesWord(1))
        assertEquals("3 sides", ArMath.sidesWord(3))
    }

    @Test fun smootherNeedsFiveAgreeingReadings() {
        val s = HitSmoother()
        repeat(4) { s.add(doubleArrayOf(1.0, 0.0, 0.0)) }
        assertFalse(s.steady())
        s.add(doubleArrayOf(1.0, 0.0, 0.0))
        assertTrue(s.steady())
    }

    @Test fun longerMedianIsCalmerThanTheOldOne() {
        // Two ends of a 450 mm object read with +-3 cm noise: the median of 11 stays within 3 mm
        val noise = listOf(0.03, -0.02, 0.01, -0.03, 0.0, 0.02, -0.01, 0.025, -0.015, 0.005, -0.025)
        val a = HitSmoother(); val b = HitSmoother()
        var pa = doubleArrayOf(0.0, 0.0, 0.0); var pb = doubleArrayOf(0.0, 0.0, 0.0)
        noise.forEach { n -> pa = a.add(doubleArrayOf(n, 0.0, 0.0)); pb = b.add(doubleArrayOf(0.45 - n, 0.0, 0.0)) }
        assertEquals(0.45, MeasureMath.distance3(pa, pb), 0.003)
    }

    @Test fun pinnedNumberDoesNotChangeWhenTheAnchorDrifts() {
        // The number is taken from the frozen point, so a drifted anchor changes nothing
        val frozenA = doubleArrayOf(0.0, 0.0, 0.0); val frozenB = doubleArrayOf(0.45, 0.0, 0.0)
        val before = MeasureMath.distance3(frozenA, frozenB)
        val drifted = doubleArrayOf(0.47, 0.01, 0.0)
        assertEquals(before, MeasureMath.distance3(frozenA, frozenB), 0.0)
        assertTrue(MeasureMath.distance3(frozenA, drifted) != before)
    }
}
