package com.lantechbd.onemate

import com.lantechbd.onemate.engine.RingMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v0.1.458: when the box of the home page turns under the finger. A screen of 1080 pixels, a slop of 24. */
class RingMathTest {
    private fun turns(at: Float, speed: Float) = RingMath.turns(at, speed, 1080f, 24f)

    @Test fun bothWaysAreTheSame() {
        for (at in listOf(20f, 60f, 200f, 357f, 400f, 900f)) for (v in listOf(-2f, -0.5f, -0.1f, 0f, 0.3f, 1f, 3f)) assertEquals(turns(at, v), turns(-at, -v))
    }

    @Test fun aThirdOfTheWay() {
        assertFalse(turns(300f, 0f))
        assertTrue(turns(400f, 0f))
        assertTrue(turns(-400f, 0f))
        // The finger went back before it was lifted
        assertFalse(turns(400f, -1f))
        assertFalse(turns(-400f, 1f))
    }

    @Test fun aQuickStroke() {
        assertTrue(turns(-90f, -1.5f))
        assertTrue(turns(90f, 1.5f))
        assertFalse(turns(30f, 1.5f))
        assertFalse(turns(90f, 0.4f))
        assertFalse(turns(90f, -1.5f))
    }

    @Test fun thePageStillScrolls() {
        assertNull(RingMath.sideways(10f, 5f, 24f))
        assertEquals(true, RingMath.sideways(30f, 8f, 24f))
        assertEquals(true, RingMath.sideways(-30f, -8f, 24f))
        assertEquals(false, RingMath.sideways(8f, 30f, 24f))
        assertEquals(false, RingMath.sideways(30f, 30f, 24f))
        // Between the two it waits until the way is clear
        assertNull(RingMath.sideways(28f, 23f, 24f))
        // The page takes the touch at the same slop, so a slanting stroke never moves both
        assertEquals(false, RingMath.sideways(30f, 24f, 24f))
    }

    @Test fun heightBetweenTheTwo() {
        assertEquals(500, RingMath.height(500, 900, 0f))
        assertEquals(700, RingMath.height(500, 900, 0.5f))
        assertEquals(900, RingMath.height(500, 900, 1.2f))
    }
}
