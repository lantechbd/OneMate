package com.lantechbd.onemate

import com.lantechbd.onemate.engine.ArMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Version0194Test {
    @Test fun cropHoldsEveryPointWithAMargin() {
        val r = ArMath.cropRect(listOf(300.0, 700.0), listOf(400.0, 500.0), 1000.0, 800.0, 0.12)
        assertTrue(r[0] < 300.0 && r[2] > 700.0 && r[1] < 400.0 && r[3] > 500.0)
        assertTrue(r[0] >= 0.0 && r[1] >= 0.0 && r[2] <= 1000.0 && r[3] <= 800.0)
    }

    @Test fun cropOfNoPointsIsTheWholePicture() {
        val r = ArMath.cropRect(emptyList(), emptyList(), 640.0, 480.0, 0.12)
        assertEquals(0.0, r[0], 1e-9); assertEquals(0.0, r[1], 1e-9)
        assertEquals(640.0, r[2], 1e-9); assertEquals(480.0, r[3], 1e-9)
    }

    @Test fun cropNeverLeavesThePicture() {
        val r = ArMath.cropRect(listOf(5.0, 995.0), listOf(5.0, 795.0), 1000.0, 800.0, 0.5)
        assertEquals(0.0, r[0], 1e-9); assertEquals(0.0, r[1], 1e-9)
        assertEquals(1000.0, r[2], 1e-9); assertEquals(800.0, r[3], 1e-9)
    }

    @Test fun cropOfOnePointKeepsAUsableSize() {
        val r = ArMath.cropRect(listOf(500.0), listOf(400.0), 1000.0, 800.0, 0.12)
        assertTrue(r[2] - r[0] >= 40.0 && r[3] - r[1] >= 40.0)
    }

    @Test fun loupeSourceStaysInsideThePicture() {
        val a = ArMath.loupeSource(5.0, 5.0, 100.0, 1000.0, 800.0)
        assertEquals(0.0, a[0], 1e-9); assertEquals(0.0, a[1], 1e-9); assertEquals(100.0, a[2], 1e-9)
        val b = ArMath.loupeSource(995.0, 795.0, 100.0, 1000.0, 800.0)
        assertEquals(1000.0, b[2], 1e-9); assertEquals(800.0, b[3], 1e-9)
    }

    @Test fun loupeSitsAboveTheFinger() {
        val p = ArMath.loupePlace(500.0, 900.0, 120.0, 60.0, 1000.0, 1800.0)
        assertEquals(440.0, p[0], 1e-9); assertEquals(720.0, p[1], 1e-9)
    }

    @Test fun loupeMovesBesideTheFingerNearTheTop() {
        val p = ArMath.loupePlace(800.0, 100.0, 120.0, 60.0, 1000.0, 1800.0)
        assertTrue(p[1] >= 0.0)
        assertTrue(p[0] + 120.0 <= 1000.0 && p[0] >= 0.0)
        // finger on the right half: the bubble goes to its left
        assertTrue(p[0] + 120.0 <= 800.0)
    }

    @Test fun loupeStaysOnTheScreenAtTheCorners() {
        val p = ArMath.loupePlace(2.0, 5.0, 120.0, 60.0, 1000.0, 1800.0)
        assertTrue(p[0] >= 0.0 && p[1] >= 0.0)
    }
}
