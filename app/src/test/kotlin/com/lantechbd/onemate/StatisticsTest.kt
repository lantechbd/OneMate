package com.lantechbd.onemate

import com.lantechbd.onemate.engine.Statistics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StatisticsTest {
    private fun one(x: List<Double>, f: List<Double> = x.map { 1.0 }) =
        Statistics.oneVar(x, f).rows.associate { it.label to it.text }

    @Test fun oneVariableBasics() {
        val r = one(listOf(1.0, 2.0, 3.0, 4.0, 5.0))
        assertEquals("5", r["n"])
        assertEquals("15", r["Σx"])
        assertEquals("55", r["Σx²"])
        assertEquals("3", r["Mean"])
        assertEquals("1.41421356237", r["σx (population)"])
        assertEquals("1.58113883008", r["sx (sample)"])
        assertEquals("1", r["Min"])
        assertEquals("5", r["Max"])
    }

    @Test fun medianAndQuartilesOddCount() {
        val r = one(listOf(1.0, 2.0, 3.0, 4.0, 5.0))
        assertEquals("3", r["Median"])
        assertEquals("1.5", r["Q1"])
        assertEquals("4.5", r["Q3"])
    }

    @Test fun medianAndQuartilesEvenCount() {
        val r = one(listOf(1.0, 2.0, 3.0, 4.0, 5.0, 6.0))
        assertEquals("3.5", r["Median"])
        assertEquals("2", r["Q1"])
        assertEquals("5", r["Q3"])
    }

    @Test fun frequenciesCountAsRepeatedValues() {
        // 1, 1, 1, 5 -> mean 2
        val r = one(listOf(1.0, 5.0), listOf(3.0, 1.0))
        assertEquals("4", r["n"])
        assertEquals("2", r["Mean"])
        assertEquals("1", r["Median"])
    }

    @Test fun linearRegression() {
        val m = Statistics.fit(Statistics.LINEAR, listOf(1.0, 2.0, 3.0, 4.0), listOf(3.0, 5.0, 7.0, 9.0))
        assertNotNull(m)
        assertEquals("1", Statistics.show(m!!.a))
        assertEquals("2", Statistics.show(m.b))
        assertEquals("1", Statistics.show(m.r!!))
        assertEquals("y = 1 + 2x", Statistics.formula(m))
        assertEquals("11", Statistics.show(m.predictY(5.0)!!))
        assertEquals("4", Statistics.show(m.predictX(9.0)[0]))
    }

    @Test fun quadraticRegression() {
        // y = 1 + x^2
        val m = Statistics.fit(Statistics.QUADRATIC, listOf(0.0, 1.0, 2.0, 3.0), listOf(1.0, 2.0, 5.0, 10.0))
        assertNotNull(m)
        assertEquals("1", Statistics.show(m!!.a))
        assertEquals("0", Statistics.show(m.b))
        assertEquals("1", Statistics.show(m.c))
        assertNull(m.r)
        assertEquals(listOf("3", "-3"), m.predictX(10.0).map { Statistics.show(it).replace('−', '-') })
    }

    @Test fun exponentialRegression() {
        // y = 2 * e^(0.5 x)
        val xs = listOf(0.0, 1.0, 2.0, 3.0)
        val ys = xs.map { 2.0 * Math.exp(0.5 * it) }
        val m = Statistics.fit(Statistics.EXPONENTIAL, xs, ys)!!
        assertEquals("2", Statistics.show(m.a))
        assertEquals("0.5", Statistics.show(m.b))
    }

    @Test fun powerRegression() {
        // y = 3 * x^2
        val xs = listOf(1.0, 2.0, 3.0, 4.0)
        val m = Statistics.fit(Statistics.POWER, xs, xs.map { 3.0 * it * it })!!
        assertEquals("3", Statistics.show(m.a))
        assertEquals("2", Statistics.show(m.b))
    }

    @Test fun logarithmicRegression() {
        // y = 1 + 2 ln x
        val xs = listOf(1.0, 2.0, 4.0, 8.0)
        val m = Statistics.fit(Statistics.LOG, xs, xs.map { 1.0 + 2.0 * Math.log(it) })!!
        assertEquals("1", Statistics.show(m.a))
        assertEquals("2", Statistics.show(m.b))
    }

    @Test fun curvesThatNeedPositiveValues() {
        assertNull(Statistics.fit(Statistics.EXPONENTIAL, listOf(1.0, 2.0), listOf(-1.0, 2.0)))
        assertNull(Statistics.fit(Statistics.LOG, listOf(0.0, 2.0), listOf(1.0, 2.0)))
    }

    @Test fun regressionNeedsVaryingX() {
        assertNull(Statistics.fit(Statistics.LINEAR, listOf(2.0, 2.0, 2.0), listOf(1.0, 2.0, 3.0)))
        assertEquals(true, Statistics.regression(Statistics.LINEAR, listOf(2.0, 2.0), listOf(1.0, 2.0)).rows.isEmpty())
    }

    @Test fun regressionRowsStartWithTheCoefficients() {
        val r = Statistics.regression(Statistics.LINEAR, listOf(1.0, 2.0, 3.0), listOf(2.0, 4.0, 6.0))
        assertEquals(listOf("a", "b", "r", "r²"), r.rows.take(4).map { it.label })
        assertEquals("y = 2x", r.note!!.replace("0 + ", ""))
    }
}
