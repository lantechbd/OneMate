package com.lantechbd.onemate

import com.lantechbd.onemate.engine.FlipMath
import com.lantechbd.onemate.engine.SettingsSpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Version0128Test {
    private val w = 1080f
    private val h = 1500f
    private val both = listOf(true, false)

    // ---- The three new settings ----

    @Test
    fun newSettingsKeepTheOldLookAsStandard() {
        val standard = SettingsSpec.defaults()
        assertEquals("1", standard["flip"])
        assertEquals("false", standard["pageGear"])
        assertEquals("1", SettingsSpec.unpack(standard[SettingsSpec.MOUSE_KEY]!!)["padColor"])
        assertEquals("1", SettingsSpec.defaults(SettingsSpec.KEYPAD)["flip"])
        assertEquals("false", SettingsSpec.defaults(SettingsSpec.PAGES)["pageGear"])
        // The account's settings rule takes at most 30 values
        assertTrue(SettingsSpec.ITEMS.size <= 30)
    }

    @Test
    fun everyAnimationHasANumber() {
        assertEquals(6, FlipMath.MAX)
        assertFalse(FlipMath.needsNewPicture(FlipMath.PAGE))
        assertEquals(listOf(FlipMath.TILES, FlipMath.CUBE, FlipMath.CARDS), (0..FlipMath.MAX).filter { FlipMath.needsNewPicture(it) })
    }

    // ---- Each animation starts with the old keypad and ends with the new one ----

    @Test
    fun theLightCrossesTheWholeKeypad() {
        for ((cw, ch) in listOf(w to h, 2400f to 700f)) for (y in listOf(0f, ch / 2f, ch)) {
            assertTrue(FlipMath.sweepEdge(0f, y, cw, ch) > cw)
            assertTrue(FlipMath.sweepEdge(1f, y, cw, ch) < 0f)
        }
        assertEquals(0f, FlipMath.sweepLift(0f), 0f)
        assertEquals(1f, FlipMath.sweepLift(0.5f), 0.001f)
    }

    @Test
    fun theWaveGoesFromOneSideToTheOther() {
        for (y in listOf(0f, 700f, h)) {
            assertEquals(w, FlipMath.waveEdge(0f, y, w, h, 900f), 0.001f)
            assertEquals(0f, FlipMath.waveEdge(1f, y, w, h, 900f), 0.001f)
            assertEquals(0f, FlipMath.waveBand(1f, y, w, h), 0f)
        }
        // It bulges furthest where the finger is
        assertTrue(FlipMath.waveEdge(0.5f, 900f, w, h, 900f) < FlipMath.waveEdge(0.5f, 100f, w, h, 900f))
    }

    @Test
    fun allTilesStartFlatAndEndTurned() {
        for (forward in both) for ((cw, ch) in listOf(w to h, 2400f to 700f)) {
            val columns = FlipMath.tileColumns(cw, ch)
            val rows = FlipMath.tileRows(cw, ch)
            for (c in 0 until columns) for (r in 0 until rows) {
                val delay = FlipMath.tileDelay(c, r, columns, rows, forward)
                assertEquals(0f, FlipMath.tileTime(0f, delay), 0f)
                assertEquals(1f, FlipMath.tileTime(1f, delay), 0.001f)
            }
        }
        // The wave starts on the side the finger comes from
        assertEquals(0f, FlipMath.tileDelay(3, 0, 4, 7, true), 0f)
        assertEquals(0f, FlipMath.tileDelay(0, 0, 4, 7, false), 0f)
        assertArrayEquals(floatArrayOf(0f, 0f, 100f, 0f, 100f, 50f, 0f, 50f), FlipMath.tileQuad(0f, 50f, 25f, 100f, 50f, true), 0.001f)
    }

    @Test
    fun theCubeTurnsFromOneFlatSideToTheOther() {
        val full = floatArrayOf(0f, 0f, w, 0f, w, h, 0f, h)
        for (forward in both) {
            assertArrayEquals(full, FlipMath.cubeFaces(0f, w, h, forward).first, 0.1f)
            assertArrayEquals(full, FlipMath.cubeFaces(1f, w, h, forward).second, 0.1f)
            // The side that is not yet (or no longer) seen faces away, so it is left out
            val hidden = FlipMath.cubeFaces(0f, w, h, forward).second
            assertTrue(hidden[2] - hidden[0] < 1.5f)
            val left = FlipMath.cubeFaces(1f, w, h, forward).first
            assertTrue(left[2] - left[0] < 1.5f)
        }
        // A backward turn is the mirror picture of a forward one, with the picture itself not mirrored
        val a = FlipMath.cubeFaces(0.4f, w, h, true).second
        val b = FlipMath.cubeFaces(0.4f, w, h, false).second
        assertEquals(w - a[2], b[0], 0.1f)
        assertTrue(b[0] < b[2])
    }

    @Test
    fun theOldCardLeavesAndTheNewOneComesForward() {
        for (forward in both) {
            val start = FlipMath.newCard(0f, w, h, forward)
            val end = FlipMath.newCard(1f, w, h, forward)
            assertEquals(1f, end.scale, 0.001f)
            assertEquals(1f, end.light, 0.001f)
            assertEquals(0f, end.shift, 0.001f)
            assertTrue(start.scale < 1f)
            val old = FlipMath.oldCard(0f, w, h, forward)
            assertEquals(1f, old.scale, 0.001f)
            assertEquals(0f, old.shift, 0f)
            // Gone beyond the side it was swiped to
            val gone = FlipMath.oldCard(1f, w, h, forward)
            assertTrue(Math.abs(gone.shift) > w)
            assertEquals(forward, gone.shift < 0f)
        }
    }

    @Test
    fun allDustLeavesBeforeTheEnd() {
        for (forward in both) for (i in 0 until 5000) {
            val across = (i % 48 + 0.5f) / 48f
            val random = FlipMath.random(i, 11)
            assertTrue(random >= 0f && random < 1f)
            val start = FlipMath.dustStart(across, random, forward)
            assertTrue(FlipMath.dustAge(0f, start) <= 0f)
            assertTrue(start + FlipMath.DUST_LIFE <= 1f)
            assertEquals(1f, FlipMath.dustAge(1f, start), 0f)
            assertTrue(start >= FlipMath.dustEarliest(across, forward) && start <= FlipMath.dustLatest(across, forward))
        }
    }
}
