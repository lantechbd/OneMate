package com.lantechbd.onemate

import com.lantechbd.onemate.engine.MenuLayout
import com.lantechbd.onemate.engine.ModKey
import com.lantechbd.onemate.engine.Modifiers
import com.lantechbd.onemate.engine.PadForm
import com.lantechbd.onemate.engine.PadKind
import com.lantechbd.onemate.engine.PadSheets
import com.lantechbd.onemate.engine.TextKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version0124Test {
    private fun Modifiers.tap(key: ModKey, at: Long) { down(key); up(key, at, 500L) }

    @Test
    fun oneTapWorksForOneAction() {
        val m = Modifiers()
        m.tap(ModKey.SHIFT, 1000)
        assertEquals(1, m.state(ModKey.SHIFT))
        assertTrue(m.active(ModKey.SHIFT))
        m.used()
        assertFalse(m.active(ModKey.SHIFT))
    }

    @Test
    fun doubleTapLocksAndNextTapFrees() {
        val m = Modifiers()
        m.tap(ModKey.CTRL, 1000)
        m.tap(ModKey.CTRL, 1300)
        assertEquals(2, m.state(ModKey.CTRL))
        m.used()
        m.used()
        assertTrue(m.active(ModKey.CTRL))
        m.tap(ModKey.CTRL, 5000)
        assertEquals(0, m.state(ModKey.CTRL))
    }

    @Test
    fun slowSecondTapTurnsOff() {
        val m = Modifiers()
        m.tap(ModKey.ALT, 1000)
        m.tap(ModKey.ALT, 3000)
        assertFalse(m.active(ModKey.ALT))
    }

    @Test
    fun heldKeyEndsWhenLifted() {
        val m = Modifiers()
        m.down(ModKey.SHIFT)
        assertTrue(m.active(ModKey.SHIFT))
        m.used()
        assertTrue(m.active(ModKey.SHIFT))
        m.up(ModKey.SHIFT, 2000, 500L)
        assertFalse(m.active(ModKey.SHIFT))
    }

    private val classic = PadSheets.sheet(PadForm.CLASSIC, 140f, 200f)

    @Test
    fun padZones() {
        assertEquals(PadKind.GRIP, classic.hit(60f, 10f))
        assertEquals(PadKind.CLOSE, classic.hit(125f, 12f))
        assertEquals(PadKind.LEFT, classic.hit(30f, 48f))
        assertEquals(PadKind.WHEEL, classic.hit(70f, 48f))
        assertEquals(PadKind.RIGHT, classic.hit(110f, 48f))
        assertEquals(PadKind.DOTS, classic.hit(70f, 120f))
        assertEquals(PadKind.SHIFT, classic.hit(28f, 180f))
        assertEquals(PadKind.CTRL, classic.hit(70f, 180f))
        assertEquals(PadKind.ALT, classic.hit(112f, 180f))
    }

    @Test
    fun arrowKeysSitOnTheEdgesOfTheDots() {
        assertEquals(PadKind.UP, classic.hit(70f, 91f))
        assertEquals(PadKind.DOWN, classic.hit(70f, 149f))
        assertEquals(PadKind.BACK, classic.hit(22f, 120f))
        assertEquals(PadKind.FORWARD, classic.hit(118f, 120f))
        // The middle and the corners only move the pointer (a double tap there is Enter)
        assertEquals(PadKind.DOTS, classic.hit(70f, 120f))
        assertEquals(PadKind.DOTS, classic.hit(20f, 85f))
        assertEquals(PadKind.DOTS, classic.hit(120f, 155f))
    }

    @Test
    fun arrowsMoveOneSignOrOneNumber() {
        val text = "125+5678×9"
        assertEquals(4, TextKeys.move(text, 3, true, false))
        assertEquals(0, TextKeys.move(text, 0, false, false))
        assertEquals(3, TextKeys.move(text, 0, true, true))
        assertEquals(8, TextKeys.move(text, 3, true, true))
        assertEquals(9, TextKeys.move(text, 10, false, true))
        assertEquals(4, TextKeys.move(text, 9, false, true))
    }

    @Test
    fun pickedNumbersAddUp() {
        assertEquals("1301.5", TextKeys.sum(listOf("1,250", "51.5")))
        assertEquals("−5", TextKeys.sum(listOf("= −10", "5")))
        assertEquals("0", TextKeys.sum(listOf("5", "−5")))
        assertNull(TextKeys.sum(listOf("5")))
        assertNull(TextKeys.sum(listOf("+", "×")))
    }

    @Test
    fun menuCellsAreFound() {
        val blocks = listOf(MenuLayout.Block(5, 5, 46), MenuLayout.Block(3, 2, 32))
        assertEquals(12 + 46 + 64 + 9, MenuLayout.height(blocks))
        assertEquals(0, MenuLayout.indexAt(blocks, 232, 10f, 10f))
        assertEquals(4, MenuLayout.indexAt(blocks, 232, 220f, 10f))
        assertEquals(5, MenuLayout.indexAt(blocks, 232, 10f, 65f))
        assertEquals(6, MenuLayout.indexAt(blocks, 232, 200f, 65f))
        assertEquals(7, MenuLayout.indexAt(blocks, 232, 10f, 95f))
        // The empty cell of the last row and the line between blocks
        assertEquals(-1, MenuLayout.indexAt(blocks, 232, 200f, 95f))
        assertEquals(-1, MenuLayout.indexAt(blocks, 232, 10f, 56f))
        assertEquals(-1, MenuLayout.indexAt(blocks, 232, 2f, 10f))
    }
}
