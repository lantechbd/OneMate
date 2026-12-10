package com.lantechbd.onemate

import com.lantechbd.onemate.engine.Fraction
import org.junit.Assert.assertTrue
import com.lantechbd.onemate.engine.CalcException
import com.lantechbd.onemate.engine.Evaluator
import com.lantechbd.onemate.engine.NumberFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class EvaluatorTest {
    private fun calc(expr: String) = NumberFormat.format(Evaluator.evaluate(expr), true)

    @Test fun precedence() = assertEquals("14", calc("2+3×4"))
    @Test fun brackets() = assertEquals("20", calc("(2+3)×4"))
    @Test fun decimalExact() = assertEquals("0.3", calc("0.1+0.2"))
    @Test fun division() = org.junit.Assert.assertTrue(calc("1÷3").startsWith("0.333333333333"))
    @Test fun unaryMinus() = assertEquals("-2", calc("−5+3"))
    @Test fun negativeInBrackets() = assertEquals("8", calc("5+(−3)×−1+0"))
    @Test fun designExample() = assertEquals("220", calc("125+80+45−30"))
    @Test fun percentOfNumber() = assertEquals("0.5", calc("50%"))
    @Test fun addPercent() = assertEquals("220", calc("200+10%"))
    @Test fun subtractPercent() = assertEquals("180", calc("200−10%"))
    @Test fun multiplyPercent() = assertEquals("20", calc("200×10%"))
    @Test fun trailingDot() = assertEquals("5", calc("5."))
    @Test fun scientificLarge() = assertEquals("1E+15", calc("1000000000000000"))

    private fun sci(expr: String, degrees: Boolean = true) = NumberFormat.format(Evaluator.evaluate(expr, degrees))

    @Test fun sineDegrees() = assertEquals("0.5", sci("sin(30)"))
    @Test fun cosineDegrees() = assertEquals("0.5", sci("cos(60)"))
    @Test fun tangentDegrees() = assertEquals("1", sci("tan(45)"))
    @Test fun sineOfStraightAngleIsZero() = assertEquals("0", sci("sin(180)"))
    @Test fun inverseSine() = assertEquals("30", sci("sin\u207B\u00B9(0.5)"))
    @Test fun sineRadians() = assertEquals("0.5", sci("sin(\u03C0\u00F76)", degrees = false))
    @Test fun squareRoot() = assertEquals("12", sci("\u221A(144)"))
    @Test fun factorial() = assertEquals("120", sci("5!"))
    @Test fun powerAndNegativeExponent() {
        assertEquals("1024", sci("2^10"))
        assertEquals("0.25", sci("2^\u22122"))
    }
    @Test fun logarithms() {
        assertEquals("0", sci("ln(1)"))
        assertEquals("3", sci("log(1000)"))
    }
    @Test fun permutationsAndCombinations() {
        assertEquals("720", sci("10P3"))
        assertEquals("120", sci("10C3"))
    }
    @Test fun moduloAndAbsolute() {
        assertEquals("2", sci("17mod5"))
        assertEquals("5", sci("abs(\u22125)"))
    }
    @Test fun exponentNotation() {
        assertEquals("2000", sci("2E3"))
        assertEquals("0.002", sci("2E\u22123"))
    }
    @Test fun degreesMinutesSeconds() = assertEquals("30.5125", sci("dms(30.3045)"))
    @Test fun answerConstant() = assertEquals("6", NumberFormat.format(Evaluator.evaluate("Ans+1", true, java.math.BigDecimal(5))))
    @Test fun squareAndReciprocal() {
        assertEquals("9", sci("3\u00B2"))
        assertEquals("0.25", sci("4\u207B\u00B9"))
    }

    @Test fun mathErrors() {
        for (bad in listOf("\u221A(\u22124)", "ln(0)", "tan(90)", "sin\u207B\u00B9(2)", "(\u22121)!")) {
            try { Evaluator.evaluate(bad); fail(bad) } catch (e: CalcException) { }
        }
    }

    @Test fun divideByZero() {
        try { Evaluator.evaluate("5÷0"); fail() } catch (e: CalcException) { }
    }

    @Test fun badSyntax() {
        try { Evaluator.evaluate("5+"); fail() } catch (e: CalcException) { }
    }

    // ---- Gradians, extra trigonometry, word operators, fractions, angle signs, variables ----

    private fun grad(expr: String) = NumberFormat.format(Evaluator.evaluate(expr, degrees = false, grad = true))

    @Test fun gradians() {
        assertEquals("1", grad("sin(100)"))
        assertEquals("0", grad("cos(100)"))
        assertEquals("100", grad("sin\u207B\u00B9(1)"))
    }

    @Test fun secantCosecantCotangent() {
        assertEquals("2", sci("sec(60)"))
        assertEquals("2", sci("csc(30)"))
        assertEquals("1", sci("cot(45)"))
    }

    @Test fun inverseSecantCosecantCotangent() {
        assertEquals("60", sci("sec\u207B\u00B9(2)"))
        assertEquals("30", sci("csc\u207B\u00B9(2)"))
        assertEquals("45", sci("cot\u207B\u00B9(1)"))
    }

    @Test fun secantOfRightAngleIsError() {
        try { Evaluator.evaluate("sec(90)"); fail() } catch (e: CalcException) { }
    }

    @Test fun logarithmToABase() {
        assertEquals("3", sci("2logb8"))
        assertEquals("2", sci("10logb100"))
    }

    @Test fun gcdAndLcm() {
        assertEquals("6", sci("12gcd18"))
        assertEquals("12", sci("4lcm6"))
    }

    @Test fun randomIntegerStaysInRange() {
        repeat(50) {
            val v = Evaluator.evaluate("3ranint5").toInt()
            assertTrue(v in 3..5)
        }
    }

    @Test fun polarAndRectangular() {
        assertEquals("5", sci("3Polr4"))
        assertEquals("45", sci("1Pol\u03B81"))
        assertEquals("1", sci("2Recx60"))
        assertEquals("1", sci("2Recy30"))
    }

    @Test fun fractionsTypedWithTheFractionSign() {
        assertEquals("0.5", sci("1\u20442"))
        assertEquals("3.5", sci("3\u20441\u20442"))
        assertEquals("2", sci("1\u20442\u20442"))
    }

    @Test fun degreesMinutesSecondsSigns() {
        assertEquals("30", sci("30\u00B0"))
        assertEquals("1.5", sci("1\u00B030\u2032"))
        assertEquals("1.51", sci("1\u00B030\u203236\u2033"))
        assertEquals("0.5", sci("sin(30\u00B0)"))
    }

    @Test fun degreeSignFollowsTheAngleUnit() {
        assertTrue(sci("180\u00B0", degrees = false).startsWith("3.141592653589793"))
        assertEquals("200", grad("180\u00B0"))
    }

    @Test fun variablesUseStoredValues() {
        val v = mapOf("A" to java.math.BigDecimal(5))
        assertEquals("7", NumberFormat.format(Evaluator.evaluate("A+2", vars = v)))
        assertEquals("1", NumberFormat.format(Evaluator.evaluate("B+1", vars = v)))
    }

    @Test fun engineeringNotation() {
        assertEquals("12.345E+3", NumberFormat.format(java.math.BigDecimal("12345"), engineering = true))
        assertEquals("120E-6", NumberFormat.format(java.math.BigDecimal("0.00012"), engineering = true))
        assertEquals("5", NumberFormat.format(java.math.BigDecimal("5"), engineering = true))
    }

    @Test fun mixedFraction() {
        assertEquals("13/2", Fraction.of(java.math.BigDecimal("6.5")))
        assertEquals("6 1/2", Fraction.of(java.math.BigDecimal("6.5"), mixed = true))
        assertEquals("\u22126 1/2", Fraction.of(java.math.BigDecimal("-6.5"), mixed = true))
    }
}
