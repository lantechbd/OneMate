package com.lantechbd.onemate

import com.lantechbd.onemate.engine.EquationSolver
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EquationSolverTest {
    private fun solve(kind: Int, vararg v: Int) = EquationSolver.solve(kind, v.map { BigDecimal(it) })
    private fun texts(kind: Int, vararg v: Int) = solve(kind, *v).rows.map { it.text }

    @Test fun quadraticTwoRealRoots() {
        val r = solve(0, 1, -5, 6)
        assertEquals(listOf("3", "2"), r.rows.map { it.text })
        assertEquals("Δ = 1  ·  two real roots", r.note)
    }

    @Test fun quadraticRepeatedRoot() = assertEquals(listOf("2"), texts(0, 1, -4, 4))

    @Test fun quadraticComplexRoots() = assertEquals(listOf("−1 + 2i", "−1 − 2i"), texts(0, 1, 2, 5))

    @Test fun quadraticWithZeroLeadingCoefficientIsLinear() = assertEquals(listOf("2"), texts(0, 0, 3, -6))

    @Test fun notAnEquation() {
        val r = solve(0, 0, 0, 5)
        assertEquals(true, r.rows.isEmpty())
    }

    @Test fun cubicThreeRealRoots() = assertEquals(listOf("3", "2", "1"), texts(1, 1, -6, 11, -6))

    @Test fun cubicOneRealRoot() {
        val r = solve(1, 1, 0, 0, -8)
        assertEquals("2", r.rows[0].text)
        assertNull(r.rows[1].numeric)
    }

    @Test fun twoUnknowns() = assertEquals(listOf("2", "1"), texts(2, 2, 1, 5, 1, -1, 1))

    @Test fun twoUnknownsWithoutASingleAnswer() = assertEquals(true, solve(2, 1, 1, 2, 2, 2, 4).rows.isEmpty())

    @Test fun threeUnknowns() = assertEquals(listOf("1", "2", "3"), texts(3, 1, 1, 1, 6, 2, -1, 1, 3, 1, 2, -1, 2))

    @Test fun realAnswersCarryAValueToReuse() = assertEquals("−3", solve(0, 1, 0, -9).rows[1].numeric)
}
