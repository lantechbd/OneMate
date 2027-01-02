package com.lantechbd.onemate

import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcReducer
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.calc.NumberHints
import com.lantechbd.onemate.engine.BlinkSchedule
import com.lantechbd.onemate.engine.MouseWheel
import com.lantechbd.onemate.engine.PageTurn
import com.lantechbd.onemate.engine.WheelSpeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version0123Test {
    private var state = CalcState()
    private var target: Pair<Long?, String>? = null

    private fun press(vararg actions: CalcAction) {
        for (a in actions) {
            val old = state
            state = CalcReducer.reduce(old, a)
            target = NumberHints.target(a, old, state)
        }
    }

    private fun type(digits: String) = digits.forEach { press(CalcAction.Digit(it)) }

    @Test
    fun operatorBlinksTheNumberBeforeIt() {
        type("125")
        assertNull(target)
        press(CalcAction.Operator(CalcReducer.PLUS))
        assertEquals(null to "125", target)
        type("5678")
        assertNull(target)
        press(CalcAction.Operator(CalcReducer.TIMES))
        assertEquals(null to "5678", target)
        // Changing the operator blinks the same number again
        press(CalcAction.Operator(CalcReducer.MINUS))
        assertEquals(null to "5678", target)
    }

    @Test
    fun sameNumberTwiceGetsItsOwnKey() {
        type("5")
        press(CalcAction.Operator(CalcReducer.PLUS))
        type("5")
        press(CalcAction.Operator(CalcReducer.PLUS))
        assertEquals(null to "5#2", target)
    }

    @Test
    fun functionAndPercentBlinkToo() {
        type("30")
        press(CalcAction.Operator(CalcReducer.PLUS))
        press(CalcAction.Func("sin"))
        assertEquals(null to "30", target)
        type("45")
        press(CalcAction.CloseBracket)
        assertEquals(null to "45", target)
    }

    @Test
    fun equalsBlinksTheLastNumberOfTheNewLine() {
        type("2")
        press(CalcAction.Operator(CalcReducer.PLUS))
        type("3")
        press(CalcAction.Equals)
        assertEquals(state.lines.last().id to "3", target)
        // Going on from the result
        press(CalcAction.Operator(CalcReducer.PLUS))
        assertEquals(null to "5", target)
    }

    @Test
    fun otherKeysDoNotBlink() {
        press(CalcAction.Operator(CalcReducer.MINUS))
        assertNull(target)
        press(CalcAction.AllClear)
        type("12")
        press(CalcAction.Backspace)
        assertNull(target)
        assertFalse(NumberHints.asks(CalcAction.AllClear))
        assertTrue(NumberHints.asks(CalcAction.Seq(listOf(CalcAction.Digit('1'), CalcAction.Percent))))
    }

    @Test
    fun moreButtonBlinksAtMostTenTimesAnHour() {
        val hour = 3_600_000L
        var now = 1_000_000_000L
        val end = now + hour
        var last = 0L
        var count = 0
        while (now < end) {
            val wait = BlinkSchedule.waitMs(last, now)
            if (wait > 0L) now += wait else { last = now; count++ }
        }
        assertEquals(10, count)
        // A clock set back does not silence the button
        assertEquals(0L, BlinkSchedule.waitMs(5000L, 1000L))
    }

    @Test
    fun wheelTurnsTicksAndSlowsDown() {
        assertEquals(30f, MouseWheel.scrollDistance(10f, 50f), 0.001f)
        assertEquals(-30f, MouseWheel.scrollDistance(-10f, 50f), 0.001f)
        assertTrue(MouseWheel.turned(10f, -10f) in 0f..360f)
        assertEquals(0, MouseWheel.notch(7f))
        assertEquals(1, MouseWheel.notch(9f))
        assertEquals(-1, MouseWheel.notch(-1f))
        var speed = 1.5f
        var travel = 0f
        var steps = 0
        while (MouseWheel.spinning(speed) && steps < 1000) {
            travel += MouseWheel.spinDistance(speed, 16f)
            speed = MouseWheel.spinSpeed(speed, 16f)
            steps++
        }
        assertTrue(steps in 20..200)
        assertTrue(travel in 300f..500f)
        assertTrue(MouseWheel.zoom(-20f) > 1f)
        assertTrue(MouseWheel.zoom(20f) < 1f)
    }

    @Test
    fun wheelSpeedNeedsAMovingFinger() {
        val s = WheelSpeed()
        s.start(0)
        for (i in 1..6) s.add(i * 16L, 8f)
        assertTrue(s.speed(100) > MouseWheel.FLING_START)
        // Resting before the lift stops the wheel
        assertEquals(0f, s.speed(300), 0f)
    }

    @Test
    fun pageTurnRules() {
        assertEquals(0f, PageTurn.progress(100f, 1000f, true), 0f)
        assertEquals(0.5f, PageTurn.progress(-255f, 1000f, true), 0.001f)
        assertEquals(0.5f, PageTurn.progress(255f, 1000f, false), 0.001f)
        // Since v0.1.236 a fast flick does not count: the finger has to travel half of the width
        assertFalse(PageTurn.completes(0.1f, 1f))
        assertFalse(PageTurn.completes(0.9f, -1f))
        assertFalse(PageTurn.completes(0.6f, 0f))
        assertTrue(PageTurn.completes(1f, 0f))
    }

    @Test
    fun foldStartsAtOneEdgeAndEndsAtTheOther() {
        val (a, b) = PageTurn.fold(0f, 720f, true)
        assertEquals(720f, a, 0.01f)
        assertEquals(720f, b, 0.01f)
        val (c, d) = PageTurn.fold(1f, 720f, true)
        assertEquals(0f, c, 0.01f)
        assertEquals(0f, d, 0.01f)
        val (e, f) = PageTurn.fold(0f, 720f, false)
        assertEquals(0f, e, 0.01f)
        assertEquals(0f, f, 0.01f)
        // Halfway the lower corner leads
        val (g, h) = PageTurn.fold(0.5f, 720f, true)
        assertTrue(h < g)
    }

    @Test
    fun flapIsTheMirrorOfTheTurnedPart() {
        // A straight fold in the middle: the right half lands on the left half
        val flap = PageTurn.flap(50f, 50f, 100f, 80f, true)
        assertEquals(4, flap.size)
        assertTrue(flap.all { it.first in -0.01f..50.01f })
        assertEquals(0f, flap.minOf { it.first }, 0.01f)
        // Nothing turned yet: no flap
        assertTrue(PageTurn.flap(100f, 100f, 100f, 80f, true).isEmpty())
        // Points on the fold line stay where they are
        val (x, y) = PageTurn.reflect(60f, 80f, 40f, 60f, 80f)
        assertEquals(60f, x, 0.001f)
        assertEquals(80f, y, 0.001f)
    }
}
