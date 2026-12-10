package com.lantechbd.onemate

import com.lantechbd.onemate.engine.MeasureMath
import com.lantechbd.onemate.engine.ScanClean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version071Test {
    @Test fun bengaliDigitsBecomeOrdinaryDigits() {
        assertEquals("25×3", ScanClean.clean("২৫×৩"))
        assertEquals("12+7", ScanClean.clean("১২ + ৭"))
        assertEquals("0123456789", ScanClean.bengaliDigits("০১২৩৪৫৬৭৮৯"))
    }

    @Test fun readingsOfTwoModelsAreMerged() {
        // Both models give their best reading first; the Bengali figures are turned into ordinary digits
        val merged = ScanClean.mergeReadings(listOf(listOf("2S+3x", "25+3"), listOf("২৫+৩", "abc")))
        assertTrue(merged.contains("25+3"))
        // A reading that calculates comes before one that does not
        val withBroken = ScanClean.mergeReadings(listOf(listOf("5+", "6+1")))
        assertEquals("6+1", withBroken.first())
        assertTrue(merged.distinct().size == merged.size)
        // A reading without a digit is dropped
        assertTrue(merged.none { r -> r.none { it.isDigit() } })
    }

    @Test fun referenceMeasure() {
        // A card of 85.6 mm seen as 400 px; the target is 1000 px long
        assertEquals(214.0, MeasureMath.fromReference(85.6, 400.0, 1000.0)!!, 1e-9)
        assertNull(MeasureMath.fromReference(85.6, 0.0, 100.0))
        assertNull(MeasureMath.fromReference(0.0, 100.0, 100.0))
        assertEquals(5.0, MeasureMath.pixels(0.0, 0.0, 3.0, 4.0), 1e-9)
    }

    @Test fun tiltFromAccelerometer() {
        // Phone upright, camera level: gravity along +y
        assertEquals(0.0, MeasureMath.elevationDegrees(0.0, 9.81, 0.0), 1e-6)
        // Camera pointing straight up: the screen faces down, up-vector along -z
        assertEquals(90.0, MeasureMath.elevationDegrees(0.0, 0.0, -9.81), 1e-6)
        // Camera pointing straight down
        assertEquals(-90.0, MeasureMath.elevationDegrees(0.0, 0.0, 9.81), 1e-6)
        // 30 degrees up
        val g = 9.81
        val a = Math.toRadians(30.0)
        assertEquals(30.0, MeasureMath.elevationDegrees(0.0, g * Math.cos(a), -g * Math.sin(a)), 1e-6)
    }

    @Test fun heightAndDistanceFromAngles() {
        // 20 m away, top at 45 degrees, bottom level with the eye: 20 m
        assertEquals(20.0, MeasureMath.heightFromAngles(20.0, 45.0, 0.0)!!, 1e-9)
        // The bottom below the horizon adds its part
        val h = MeasureMath.heightFromAngles(10.0, 45.0, -45.0)!!
        assertEquals(20.0, h, 1e-9)
        // The top must be above the bottom
        assertNull(MeasureMath.heightFromAngles(10.0, 10.0, 20.0))
        // Distance of a 20 m object seen from 45 degrees to level is 20 m
        assertEquals(20.0, MeasureMath.distanceFromAngles(20.0, 45.0, 0.0)!!, 1e-9)
        assertNotNull(MeasureMath.groundDistance(1.6, -45.0))
        assertEquals(1.6, MeasureMath.groundDistance(1.6, -45.0)!!, 1e-9)
        assertNull(MeasureMath.groundDistance(1.6, 10.0))
        assertEquals(45.0, MeasureMath.slopeDegrees(5.0, 5.0)!!, 1e-9)
    }

    @Test fun unitConversion() {
        assertEquals(8.56, MeasureMath.inUnit(85.6, 1), 1e-9)
        assertEquals(1.0, MeasureMath.inUnit(25.4, MeasureMath.unitIndex("in")), 1e-9)
    }
}
