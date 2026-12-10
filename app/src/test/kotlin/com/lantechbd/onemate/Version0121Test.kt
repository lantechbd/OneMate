package com.lantechbd.onemate

import com.lantechbd.onemate.engine.DisplayTuning
import com.lantechbd.onemate.engine.Evaluator
import com.lantechbd.onemate.engine.GraphHandOff
import com.lantechbd.onemate.engine.Statistics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.MathContext

class Version0121Test {
    private val third = BigDecimal.ONE.divide(BigDecimal(3), MathContext(30))

    @Test
    fun decimalsFillTheLine() {
        assertEquals("0.3333333333", DisplayTuning.fitDecimals("0.333333", third, 12))
        assertEquals("-0.333333333", DisplayTuning.fitDecimals("-0.333333", third.negate(), 12))
        // The whole part stays complete, decimals come back when there is room
        assertEquals("100000.3333", DisplayTuning.fitDecimals("100000", BigDecimal("100000.33333333"), 11))
        // Never more than 15 significant digits
        assertEquals("0.333333333333333", DisplayTuning.fitDecimals("0.333333", third, 40))
    }

    @Test
    fun decimalsNeverShortenOrChangeOtherWritings() {
        assertEquals("0.3333333333", DisplayTuning.fitDecimals("0.3333333333", third, 8))
        assertEquals("0.5", DisplayTuning.fitDecimals("0.5", BigDecimal("0.5"), 20))
        assertEquals("12", DisplayTuning.fitDecimals("12", BigDecimal(12), 20))
        assertEquals("1.5E+20", DisplayTuning.fitDecimals("1.5E+20", BigDecimal("1.5E+20"), 20))
        assertEquals("Error", DisplayTuning.fitDecimals("Error", third, 20))
        assertEquals("0", DisplayTuning.fitDecimals("0", BigDecimal.ZERO, 20))
        assertEquals("1", DisplayTuning.fitDecimals("1", BigDecimal("0.99999999999999999999"), 20))
    }

    @Test
    fun sizeBarsStartAtTheStandardSize() {
        assertEquals(1f, DisplayTuning.resultSizeFactor(50f), 0.001f)
        assertEquals(1f, DisplayTuning.keyTextFactor(50f), 0.001f)
        assertEquals(1.5f, DisplayTuning.keyTextFactor(100f), 0.001f)
        assertEquals(0.7f, DisplayTuning.resultSizeFactor(0f), 0.001f)
    }

    @Test
    fun graphSliderAndWindow() {
        assertTrue(DisplayTuning.usesVariableA("A×X^2"))
        assertTrue(!DisplayTuning.usesVariableA("Ans+PreAns+abs(X)"))
        assertEquals(-10.0, DisplayTuning.sliderValue(0f), 0.0)
        assertEquals(0.0, DisplayTuning.sliderValue(0.5f), 0.0)
        assertEquals(10.0, DisplayTuning.sliderValue(1f), 0.0)
        assertEquals(0.5f, DisplayTuning.sliderFraction(0.0), 0.001f)
        val c = GraphHandOff.around("X", listOf(1.0, 11.0), listOf(5.0, 5.0))
        assertEquals(-0.5, c.xMin, 1e-9)
        assertEquals(12.5, c.xMax, 1e-9)
        assertEquals(4.0, c.yMin, 1e-9)
        assertEquals(6.0, c.yMax, 1e-9)
        GraphHandOff.send(c, 3)
        assertEquals("X", GraphHandOff.take()?.expr)
        assertEquals(null, GraphHandOff.take())
        assertEquals(3, GraphHandOff.takeKind())
        assertEquals(null, GraphHandOff.takeKind())
    }

    @Test
    fun fittedCurvesCanBeDrawnByTheGraph() {
        val x = listOf(1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0)
        val data = mapOf(
            "line" to x.map { 3.0 - 2.0 * it },
            "curve" to x.map { 1.0 + 0.5 * it * it - 0.1 * it * it * it },
            "grow" to x.map { 2.0 * Math.exp(0.3 * it) },
            "fall" to x.map { 5.0 + 4.0 / it },
            "wave" to x.map { 2.0 * Math.sin(0.9 * it + 0.4) + 1.0 },
            "s" to x.map { 10.0 / (1.0 + 8.0 * Math.exp(-0.9 * it)) },
        )
        var checked = 0
        val kinds = mutableSetOf<Int>()
        for (kind in 1..20) for ((name, y) in data) {
            val m = Statistics.fit(kind, x, y) ?: continue
            // A logistic curve forced onto other shapes gives huge exponents that no screen could draw
            if (kind == Statistics.LOGISTIC && name != "s") continue
            kinds.add(kind)
            for (angle in 0..2) {
                val text = Statistics.graphExpression(m, angle)
                for (at in listOf(1.5, 4.0)) {
                    val want = m.predictY(at) ?: continue
                    val got = try {
                        Evaluator.evaluate(text, angle == 0, null, angle == 2, mapOf("X" to BigDecimal(at))).toDouble()
                    } catch (ex: Exception) {
                        throw AssertionError("$name kind $kind angle $angle at $at: $text", ex)
                    }
                    assertEquals("$name kind $kind angle $angle: $text", want, got, 1e-6 * maxOf(1.0, Math.abs(want)))
                    checked++
                }
            }
        }
        println("graph checks: $checked, kinds: $kinds")
        assertTrue(checked > 100)
        assertTrue(kinds.size >= 10)
    }
}
