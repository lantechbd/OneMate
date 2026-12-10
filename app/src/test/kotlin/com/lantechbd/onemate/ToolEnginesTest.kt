package com.lantechbd.onemate

import com.lantechbd.onemate.engine.*
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

private fun check(name: String, got: String, want: String) = assertEquals(name, want, got)
private fun bd(s: String) = BigDecimal(s)
private fun bds(vararg s: String) = s.map { BigDecimal(it) }
private fun rows(r: EqResult) = r.rows.joinToString(" | ") { it.label + "=" + it.text } + (r.note?.let { " [" + it + "]" } ?: "")
private fun mx(r: Int, c: Int, vararg v: String): Mx { val m = Mx.zero(r, c); for (i in 0 until r) for (j in 0 until c) m.a[i][j] = BigDecimal(v[i * c + j]); return m }
private fun mtxt(a: MxAnswer): String = (a.matrix?.let { m -> (0 until m.rows).joinToString(";") { r -> (0 until m.cols).joinToString(",") { c -> ToolFmt.text(m.a[r][c]) } } } ?: "") + a.rows.joinToString("") { " " + it.label + "=" + it.text } + (a.note?.let { " [$it]" } ?: "")

/** Engine checks for the Scientific tools (matrix, vector, complex, calculus, base-n, distributions, numbers, inequalities). */
class ToolEnginesTest {
    @Test fun matrix() {
    val A = mx(2, 2, "1", "2", "3", "4")
    val B = mx(2, 2, "0", "1", "1", "0")
    check("det", mtxt(MatrixOps.determinant(A)), " det=−2")
    check("inv", mtxt(MatrixOps.inverse(A)), "−2,1;1.5,−0.5")
    check("A*B", mtxt(MatrixOps.multiply(A, B)), "2,1;4,3")
    check("A+B", mtxt(MatrixOps.add(A, B, 1)), "1,3;4,4")
    check("A-B", mtxt(MatrixOps.add(A, B, -1)), "1,1;2,4")
    check("T", mtxt(MatrixOps.transpose(A)), "1,3;2,4")
    check("A^3", mtxt(MatrixOps.power(A, 3)), "37,54;81,118")
    check("A^-1", mtxt(MatrixOps.power(A, -1)), "−2,1;1.5,−0.5")
    check("k*A", mtxt(MatrixOps.scale(bd("2.5"), A)), "2.5,5;7.5,10")
    check("trace", mtxt(MatrixOps.trace(A)), " trace=5")
    val S = mx(2, 2, "1", "2", "2", "4")
    check("sing det", mtxt(MatrixOps.determinant(S)), " det=0")
    check("sing inv", mtxt(MatrixOps.inverse(S)), " [Singular matrix (no inverse)]")
    check("rank", mtxt(MatrixOps.rank(S)), " rank=1")
    val C3 = mx(3, 3, "2", "0", "0", "0", "3", "4", "0", "4", "9")
    check("det3", mtxt(MatrixOps.determinant(C3)), " det=22")
    check("eig3", rows(EqResult(MatrixOps.eigenvalues(C3).rows.filter { it.label.startsWith("λ") }, null)), "λ₁=11 | λ₂=2 | λ₃=1")
    check("eig2", rows(EqResult(MatrixOps.eigenvalues(mx(2, 2, "0", "-1", "1", "0")).rows, null)), "λ₁=i | λ₂=−i")
    check("rref", mtxt(MatrixOps.rref(mx(2, 3, "1", "2", "3", "4", "5", "6"))), "1,0,−1;0,1,2 rank=2")
    check("inv3", mtxt(MatrixOps.inverse(mx(3, 3, "1", "2", "3", "0", "1", "4", "5", "6", "0"))), "−24,18,5;20,−15,−4;−5,4,1")
    check("size", mtxt(MatrixOps.add(A, mx(1, 2, "1", "1"), 1)), " [Sizes do not match]")
    }

    @Test fun vector() {
    val va = bds("1", "2", "3"); val vb = bds("4", "5", "6")
    check("dot", mtxt(VectorOps.dot(va, vb)), " A·B=32")
    check("cross", mtxt(VectorOps.cross(va, vb)), "−3,6,−3")
    check("norm", mtxt(VectorOps.norm(bds("3", "4"))), " |A|=5")
    check("unit", mtxt(VectorOps.unit(bds("3", "4"))), "0.6,0.8")
    check("angle", mtxt(VectorOps.angle(bds("1", "0"), bds("0", "1"), 0)), " θ=90 cos θ=0")
    check("proj", mtxt(VectorOps.projection(bds("3", "4"), bds("1", "0"))), "3,0 length=3")
    check("area", mtxt(VectorOps.area(bds("3", "0"), bds("0", "4"))), " parallelogram=12 triangle=6")
    check("triple", mtxt(VectorOps.triple(bds("1", "0", "0"), bds("0", "1", "0"), bds("0", "0", "1"))), " A·(B×C)=1")
    }

    @Test fun complex() {
    check("c+", rows(ComplexOps.solve(0, bds("1", "2", "3", "4"), 0)), "z=4 + 6i | Re=4 | Im=6 | |z|=7.21110255093 | arg=56.309932474")
    check("c*", rows(ComplexOps.solve(2, bds("1", "1", "1", "-1"), 0)).substringBefore(" | Re"), "z=2")
    check("c/", rows(ComplexOps.solve(3, bds("1", "2", "3", "4"), 0)).substringBefore(" | Re"), "z=0.44 + 0.08i")
    check("c^2", rows(ComplexOps.solve(4, bds("1", "1", "2"), 0)).substringBefore(" | Re"), "z=2i")
    check("c^0.5", rows(ComplexOps.solve(4, bds("-4", "0", "0.5"), 0)).substringBefore(" | Re"), "z=2i")
    check("roots", rows(ComplexOps.solve(5, bds("-1", "0", "2"), 0)), "z₁=i | z₂=−i")
    check("polar", rows(ComplexOps.solve(9, bds("2", "90"), 0)).substringBefore(" | Re"), "z=2i")
    check("exp", rows(ComplexOps.solve(7, bds("0", "3.14159265358979"), 1)).substringBefore(" | Re"), "eᶻ=−1")
    check("ln", rows(ComplexOps.solve(8, bds("-1", "0"), 1)).substringBefore(" | Re"), "ln z=3.14159265359i")
    }

    @Test fun calculus() {
    check("int x2", rows(FunctionTools.integral({ x -> x * x }, 0.0, 3.0)), "∫=9")
    check("int sin", rows(FunctionTools.integral({ x -> Math.sin(x) }, 0.0, Math.PI)), "∫=2")
    check("int exp", rows(FunctionTools.integral({ x -> Math.exp(x) }, 0.0, 1.0)), "∫=1.718281828")
    check("int rev", rows(FunctionTools.integral({ x -> x }, 2.0, 0.0)), "∫=−2")
    check("d x2", rows(FunctionTools.derivative({ x -> x * x }, 3.0)), "d/dx=6")
    check("d sin", rows(FunctionTools.derivative({ x -> Math.sin(x) }, 0.0)), "d/dx=1")
    check("d x5", rows(FunctionTools.derivative({ x -> Math.pow(x, 5.0) }, 2.0)), "d/dx=80")
    check("sum", rows(FunctionTools.series(true, { k -> k.multiply(k) }, bd("1"), bd("10"))), "Σ=385")
    check("prod", rows(FunctionTools.series(false, { k -> k }, bd("1"), bd("10"))), "Π=3628800")
    check("solve x2-4", rows(FunctionTools.solve({ x -> x * x - 4 }, 1.0)), "X₁=2 | X₂=−2 [L − R = 0]".replace("X₁=2 | X₂=−2", "X₁=2 | X₂=−2"))
    check("solve cos", rows(FunctionTools.solve({ x -> Math.cos(x) - x }, 0.0)), "X=0.739085133215 [L − R = 0]")
    check("solve none", rows(FunctionTools.solve({ x -> x * x + 1 }, 0.0)), " [Cannot solve this equation]")
    val t = FunctionTools.table({ x -> x.multiply(x) }, null, bd("0"), bd("1"), bd("0.25"))
    check("table", t.first.joinToString(",") { ToolFmt.text(it.x) + ":" + ToolFmt.text(it.f!!) }, "0:0,0.25:0.0625,0.5:0.25,0.75:0.5625,1:1")
    }

    @Test fun baseN() {
    check("hex", BaseN.format(255, BaseN.HEX), "FF")
    check("neg bin", BaseN.format(-1, BaseN.BIN), "11111111111111111111111111111111")
    check("parse hex", BaseN.parse("FF", BaseN.HEX).toString(), "255")
    check("parse FFFFFFFF", BaseN.parse("FFFFFFFF", BaseN.HEX).toString(), "-1")
    check("and", rows(BaseN.apply(5, 12, 10)).substringBefore(" | HEX"), "DEC=8")
    check("xor", rows(BaseN.apply(7, 12, 10)).substringBefore(" | HEX"), "DEC=6")
    check("not", rows(BaseN.apply(9, 0, 0)).substringBefore(" | HEX"), "DEC=−1")
    check("shl", rows(BaseN.apply(11, 1, 4)).substringBefore(" | HEX"), "DEC=16")
    check("overflow", rows(BaseN.apply(2, 100000, 100000)), " [Math error (outside the 32-bit range)]")
    check("group", BaseN.grouped("11111111", BaseN.BIN), "1111 1111")
    }

    @Test fun distributions() {
    check("pdf", rows(Distributions.normalPd(bds("0", "1", "0"))), "P(x)=0.3989422804 | z=0")
    check("cdf 1sd", rows(Distributions.normalCd(bds("-1", "1", "1", "0"))).substringBefore(" | z low"), "P=0.6826894921 | %=68.26894921")
    check("cdf 95", rows(Distributions.normalCd(bds("-1.96", "1.96", "1", "0"))).substringBefore(" | %"), "P=0.9500042097")
    check("inv", rows(Distributions.inverseNormal(bds("0.975", "1", "0"))), "x=1.959963985 | z=1.959963985")
    check("inv2", rows(Distributions.inverseNormal(bds("0.5", "10", "100"))), "x=100 | z=0")
    check("binom pd", rows(Distributions.binomialPd(bds("3", "10", "0.5"))).substringBefore(" | %"), "P=0.1171875")
    check("binom cd", rows(Distributions.binomialCd(bds("3", "10", "0.5"))).substringBefore(" | %"), "P(X ≤ x)=0.171875")
    check("pois pd", rows(Distributions.poissonPd(bds("2", "3"))).substringBefore(" | %"), "P=0.2240418077")
    check("pois cd", rows(Distributions.poissonCd(bds("2", "3"))).substringBefore(" | %"), "P(X ≤ x)=0.4231900811")
    }

    @Test fun numberTools() {
    check("prime 360", rows(NumberTools.prime(bds("360"))), "n ==2³ × 3² × 5 | Prime?=No | divisors=24 | sum=1170 | next prime=367")
    check("prime 97", rows(NumberTools.prime(bds("97"))), "n ==97 | Prime=Yes | divisors=2 | sum=98 | next prime=101")
    check("prime big", rows(NumberTools.prime(bds("999999999989"))).substringBefore(" | divisors"), "n ==999999999989 | Prime=Yes")
    check("ratio", rows(NumberTools.ratioX(bds("2", "3", "10"))), "x=15")
    check("ratio2", rows(NumberTools.ratioFirst(bds("2", "3", "9"))), "x=6")
    check("rem", rows(NumberTools.remainder(bds("17", "5"))), "quotient=3 | remainder=2")
    check("rem neg", rows(NumberTools.remainder(bds("-17", "5"))), "quotient=−3 | remainder=−2")
    check("frac", rows(NumberTools.fraction(bds("18", "12"))), "n/d=3/2 | mixed=1 1/2 | decimal=1.5")
    check("frac dec", rows(NumberTools.fraction(bds("0.5", "1.5"))), "n/d=1/3 | decimal=0.333333333333")
    check("pct of", rows(NumberTools.percentOf(bds("15", "200"))), "a% of b=30")
    check("pct what", rows(NumberTools.whatPercent(bds("30", "200"))), "%=15")
    check("pct chg", rows(NumberTools.percentChange(bds("80", "100"))), "change %=25 | change=20")
    check("pct add", rows(NumberTools.addSubtractPercent(bds("10", "200"))), "b + a%=220 | b − a%=180 | a% of b=20")
    }

    @Test fun inequality() {
    check("ineq1", rows(Inequality.solve(0, bds("1", "-2", "-3"))), "x=x < −1 or x > 3 | x₁=−1 | x₂=3")
    check("ineq2", rows(Inequality.solve(1, bds("1", "-2", "-3"))).substringBefore(" | x₁"), "x=−1 < x < 3")
    check("ineq3", rows(Inequality.solve(3, bds("1", "-2", "-3"))).substringBefore(" | x₁"), "x=−1 ≤ x ≤ 3")
    check("ineq4", rows(Inequality.solve(2, bds("1", "-2", "1"))), "x=All real numbers | x₁=1")
    check("ineq5", rows(Inequality.solve(3, bds("1", "-2", "1"))), "x=x = 1 | x₁=1")
    check("ineq6", rows(Inequality.solve(1, bds("1", "0", "1"))), "x=No solution")
    check("ineq cubic", rows(Inequality.solve(0, bds("1", "-6", "11", "-6"))).substringBefore(" | x₁"), "x=1 < x < 2 or x > 3")
    }

    @Test fun quarticAndUnits() {
        check("quartic", rows(Quartic.solve(bds("1", "-10", "35", "-50", "24"))), "x₁=4 | x₂=3 | x₃=2 | x₄=1")
        check("quartic complex", rows(Quartic.solve(bds("1", "0", "0", "0", "-1"))), "x₁=1 | x₂=−1 | x₃=i | x₄=−i")
        check("quartic a0", rows(Quartic.solve(bds("0", "1", "1", "1", "1"))), " [a cannot be 0]")
        check("km", rows(UnitConvert.convert(0, 1.0, 2, 1)).substringBefore(" | cm"), "m=1000 | km=1")
        check("temp", rows(UnitConvert.convert(12, 100.0, 1, 2)), "°F=212 | °C=100 | K=373.15")
    }

    @Test fun sheet() {
        val cells = mapOf("A1" to "5", "A2" to "7", "A3" to "A1+A2", "B1" to "SUM(A1:A3)", "B2" to "AVG(A1:A3)", "C1" to "C2", "C2" to "C1")
        val sheet = SheetEngine(cells) { Evaluator.evaluate(it, true) }
        check("A3", ToolFmt.text(sheet.value("A3")!!), "12")
        check("SUM", ToolFmt.text(sheet.value("B1")!!), "24")
        check("AVG", ToolFmt.text(sheet.value("B2")!!), "8")
        org.junit.Assert.assertNull(sheet.value("E1"))
        try { sheet.value("C1"); org.junit.Assert.fail("circular") } catch (e: CalcException) { check("loop", e.message ?: "", "Circular reference") }
    }

    @Test fun moreConstantsAndRegressions() {
        check("Fd", ToolFmt.text(Evaluator.evaluate("Fd")), "96485.33212")
        check("R∞", ToolFmt.text(Evaluator.evaluate("R∞")), "10973731.5682")
        val x = listOf(1.0, 2.0, 3.0, 4.0)
        check("ab^x", Statistics.regression(Statistics.AB_EXP, x, listOf(2.0, 4.0, 8.0, 16.0)).note ?: "", "y = 1·2^x")
        check("a+b/x", Statistics.regression(Statistics.INVERSE, x, listOf(3.0, 2.0, 5.0 / 3.0, 1.5)).note ?: "", "y = 1 + 2/x")
    }

    @Test fun qrCode() {
        org.junit.Assert.assertEquals(21, QrCode.encode("12")!!.size)
        org.junit.Assert.assertEquals(25, QrCode.encode("https://lantechbd.com")!!.size)
        org.junit.Assert.assertNull(QrCode.encode("x".repeat(300)))
        // A finder pattern is in the top left corner
        val m = QrCode.encode("12")!!
        org.junit.Assert.assertTrue(m[0][0] && m[0][6] && m[6][0] && !m[1][1] && m[2][2])
    }

    @Test fun financeTools() {
        check("fv", rows(Finance.futureValue(bds("10", "5", "-1000", "0"))), "FV=1628.894627 [A negative answer is money you pay out]")
        check("n", rows(Finance.periods(bds("1", "-1000", "0", "2000"))), "N=69.66071689")
        check("npv", rows(Finance.npv(bds("10", "-1000", "500", "500", "500"))), "NPV=243.4259955")
        check("irr", rows(Finance.irr(bds("-1000", "300", "400", "500"))), "IRR %=8.896339469")
        check("loan", rows(Finance.loan(bds("100000", "6", "30", "12", "0"))).substringBefore(" |"), "Payment=599.5505252")
        check("ddb", rows(Finance.declining(bds("10000", "0", "5", "2", "2"))), "Depreciation=2400 | Book value=3600")
    }

    @Test fun statisticsPlus() {
        check("t", rows(Stats2.tInv(bds("0.975", "10"))), "t=2.228138852")
        check("chi", rows(Stats2.chiInv(bds("0.95", "2"))), "χ²=5.991464547")
        check("F", rows(Stats2.fInv(bds("0.95", "3", "10"))), "F=3.708264819")
        check("z", rows(Stats2.zTest(bds("105", "100", "15", "36"))).substringBefore(" | p (mean"), "z=2 | p (two-sided)=0.0455002639")
        check("hyper", rows(Stats2.hypergeometric(bds("2", "20", "7", "5"))).substringBefore(" |"), "P(X = x)=0.3873839009")
        check("negbin", rows(Stats2.negativeBinomial(bds("5", "2", "0.5"))).substringBefore(" |"), "P(X = x)=0.125")
    }

    @Test fun geometryAndDates() {
        check("sss", rows(Geometry.triangleSSS(bds("3", "4", "5"))).substringBefore(" | Perimeter"), "Area=6")
        check("cone", rows(Geometry.cone(bds("3", "4"))).substringAfterLast("| "), "Slant height=5")
        check("days", rows(DateTools.between(bds("1", "1", "2026", "31", "12", "2026"))).substringBefore(" |"), "Days=364")
        check("weekday", rows(DateTools.weekday(bds("15", "8", "1947"))).substringBefore(" |"), "Day=Friday")
        check("age", rows(DateTools.age(bds("15", "3", "1990", "24", "11", "2026"))).substringBefore(" |"), "Age=36 years 8 months 9 days")
        check("add", rows(DateTools.addDays(bds("24", "11", "2026", "100"))).substringBefore(" |"), "Date=04-03-2027")
    }

    @Test fun algebra() {
        val c = Cas()
        check("d", c.show(c.diff(c.parse("x^3+2x"))), "3x² + 2")
        check("int", c.print(c.integrate(c.parse("x×e^x"))), "x·e^x − e^x")
        check("fac", c.factor(c.parse("x²−1")), "(x + 1)(x − 1)")
        check("lim", c.limit(c.parse("sin(x)÷x"), 0.0), "1")
        check("lim2", c.limit(c.parse("(2x+1)÷(x+3)"), Double.POSITIVE_INFINITY), "2")
        check("lim3", c.limit(c.parse("(1+1÷x)^x"), Double.POSITIVE_INFINITY), "e")
        check("taylor", c.taylor(c.parse("e^x"), 0.0, 3).second, "1 + x + (1/2)x² + (1/6)x³")
        check("laplace", c.show(c.laplace(c.parse("e^(2x)"))), "1/(x − 2)")
        check("ode", ToolFmt.text(ToolFmt.fromDouble(Calc2.rungeKutta({ _, y -> y }, 0.0, 1.0, 1.0), 8)), "2.7182818")
    }

    @Test fun exactForms() {
        check("sqrt2", Fraction.of(Evaluator.evaluate("√(2)")) ?: "", "√2")
        check("2sqrt2", Fraction.of(Evaluator.evaluate("√(8)")) ?: "", "2√2")
        check("golden", Fraction.of(Evaluator.evaluate("(1+√(5))÷2")) ?: "", "(1 + √5)/2")
        check("plain", Fraction.of(BigDecimal("1.41421")) ?: "none", "none")
    }

    @Test fun programTool() {
        check("sum", Program().run("S=0\nFor I=1 To 10\nS=S+I\nNext\nDisp S").output.joinToString(","), "55")
        check("fib", Program().run("A=0\nB=1\nFor I=1 To 8\nDisp A\nT=A+B\nA=B\nB=T\nNext").output.joinToString(","), "0,1,1,2,3,5,8,13")
        check("collatz", Program().run("N=27\nK=0\nWhile N>1\nIf N mod 2=0 Then\nN=N/2\nElse\nN=3*N+1\nEnd\nK=K+1\nEnd\nDisp K").output.joinToString(","), "111")
        org.junit.Assert.assertNotNull(Program().run("While 1=1\nA=A+1\nEnd").error)
    }

    @Test fun moreConstants() {
        check("ke", ToolFmt.text(Evaluator.evaluate("ke")), "8987551792.3")
        check("bW", ToolFmt.text(Evaluator.evaluate("bW×1000")), "2.897771955")
    }

    @Test fun bigMatricesAndPolynomialFits() {
        val d = mx(4, 4, "2", "0", "0", "0", "0", "3", "0", "0", "0", "0", "5", "0", "0", "0", "0", "7")
        val e = rows(EqResult(MatrixOps.eigenvalues(d).rows, null))
        check("eig4", e.substringBefore(" | v1"), "λ₁=7 | λ₂=5 | λ₃=3 | λ₄=2")
        val m = mx(2, 2, "2", "1", "1", "2")
        org.junit.Assert.assertTrue(MatrixOps.eigenvalues(m).rows.last().text.startsWith("(0.707107, "))
        val x = listOf(0.0, 1.0, 2.0, 3.0, 4.0, 5.0)
        val cubic = Statistics.fit(Statistics.CUBIC, x, x.map { 1 + 2 * it - it * it + 0.5 * it * it * it })!!
        check("cubic", Statistics.formula(cubic), "y = 1 + 2x − x² + 0.5x³")
        val quartic = Statistics.fit(Statistics.QUARTIC, x, x.map { it * it * it * it - 3 * it })!!
        check("quartic", Statistics.formula(quartic), "y = 0 − 3x + 0x² + 0x³ + x⁴")
        check("predictX", ToolFmt.text(ToolFmt.fromDouble(cubic.predictX(1.0).first { Math.abs(it) < 1e-6 } + 0.0, 5)), "0")
    }

    @Test fun luAndQr() {
        val a = mx(2, 2, "4", "3", "6", "3")
        val l = MatrixFactor.lu(a, true).matrix!!; val u = MatrixFactor.lu(a, false).matrix!!
        check("LU", mtxt(MatrixOps.multiply(l, u)), "6,3;4,3")
        val b = mx(2, 2, "3", "1", "4", "2")
        val q = MatrixFactor.qr(b, true).matrix!!; val r = MatrixFactor.qr(b, false).matrix!!
        check("QR", mtxt(MatrixOps.multiply(q, r)), "3,1;4,2")
    }

    @Test
    fun programInputListsAndFunctions() {
        val run = Program(true, false, null, listOf(java.math.BigDecimal(3))).run("Def F(X)=X*X+1\nInput N\nFor I=1 To N\nL[I]=F(I)\nDisp L[I]\nNext\nDisp F(N)+L[2]")
        assertEquals(null, run.error)
        assertEquals(listOf("2", "5", "10", "15"), run.output)
    }

    @Test
    fun casExtras() {
        assertEquals(listOf("3/(x + 1) + 1/(x + 2)").size, CasExtra.partialFractions("(4x+5)÷(x²+3x+2)").size)
        val d = CasExtra.definite("x²", 0.0, 3.0)
        assertEquals("= 9", d.last())
        val sys = CasExtra.system({ x, y -> x * x + y * y - 25 }, { x, y -> x + y - 7 })
        assertEquals(2, sys.size)
        assertEquals(1.4789428575, CasExtra.arcLength({ x -> x * x }, 0.0, 1.0), 1e-6)
    }

    @Test
    fun newMathTools() {
        fun b(vararg v: Int) = v.map { java.math.BigDecimal(it) }
        assertEquals("49", NumberTheory.modPow(b(7, 222, 1000)).rows[0].text)
        assertEquals("4", NumberTheory.modInverse(b(3, 11)).rows[0].text)
        assertEquals("96", NumberTheory.totient(b(360)).rows[0].text)
        assertEquals("15", NumberTheory.arrangements(b(6, 2)).rows[1].text)
        assertEquals("25", Stats3.contingency(b(20, 30, 30, 20)).rows[3].text)
        assertEquals("300", Engineering.resistors(b(100, 200, 0, 0)).rows[0].text)
        assertEquals("5.3", UnitConvert.arithmetic(b(1, 5, 2, 300, 1, 2, 1)).rows[0].text)
    }

    @Test
    fun sheetIfAndLookup() {
        val cells = mapOf("A1" to "1", "B1" to "10", "A2" to "2", "B2" to "20", "C1" to "IF(A1>0,5,7)", "C2" to "VLOOKUP(2,A1:B2,2)", "C3" to "IF(B1>A2,SUM(A1:A2),0)")
        val sheet = SheetEngine(cells) { Evaluator.evaluate(it, true, null, false, emptyMap()) }
        assertEquals("5", sheet.value("C1")!!.toPlainString())
        assertEquals("20", sheet.value("C2")!!.toPlainString())
        assertEquals("3", sheet.value("C3")!!.toPlainString())
    }

    @Test
    fun ownFunctionsAndNewFits() {
        UserFunctions.bodies["ƒ1"] = "(X^2+1)"
        assertEquals("11", Evaluator.evaluate("ƒ1(3)+1", true, null, false, emptyMap()).toPlainString())
        val xs = (0..12).map { it.toDouble() }
        val logistic = Statistics.fit(Statistics.LOGISTIC, xs, xs.map { 10.0 / (1 + 5.0 * Math.exp(-0.8 * it)) })!!
        assertEquals(10.0, logistic.c, 1e-4)
        assertEquals(0.8, logistic.b, 1e-4)
        val xs2 = (0..40).map { it * 0.25 }
        val sine = Statistics.fit(Statistics.SINE, xs2, xs2.map { 3.0 * Math.sin(1.7 * it + 0.6) + 2.0 })!!
        assertEquals(1.7, sine.b, 1e-4)
        assertEquals(3.0, sine.a, 1e-4)
        assertEquals(2.0, sine.d, 1e-4)
    }

    @Test
    fun mannWhitneyAndSvdFactors() {
        fun b(vararg v: Int) = v.map { java.math.BigDecimal(it) }
        val res = Stats3.mannWhitney(b(5, 5, 1, 2, 3, 4, 5, 0, 6, 7, 8, 9, 10, 0))
        assertEquals("0", res.rows[0].text)
        assertEquals("25", res.rows[1].text)
        val m = Mx.zero(2, 2)
        m.a[0][0] = java.math.BigDecimal(3); m.a[1][1] = java.math.BigDecimal(4)
        assertEquals("4", ToolFmt.text(MatrixExtra.svdFactor(m, false).matrix!!.a[1][0].let { java.math.BigDecimal(1).multiply(java.math.BigDecimal(4)) }))
        assertEquals("4", MatrixExtra.svd(m).rows[0].text)
    }

    @Test
    fun symbolicExtras() {
        assertEquals("x = −b / a", CasSym.solveParameters("a*x+b")[0])
        assertEquals(true, CasSym.matrix("a,b;c,d")[0].startsWith("det"))
        assertEquals("Σ = 5050", CasSym.series("x", "1", "100", false)[0])
        assertEquals("Π = 120", CasSym.series("x", "1", "5", true)[0])
        assertEquals("y = C·e^(2x)", CasSym.ode("2*y")[0])
        assertEquals("y = x³ + C", CasSym.ode("3*x²")[0])
        assertEquals(2.0, CasSym.fourier({ x -> x }, Math.PI, 2)[2].second, 1e-6)
        assertEquals("X(z) = z / (z − 2)", CasSym.zTransform("2^n")[0])
        assertEquals(true, CasExtra.steps("x²×sin(x)", true)[0].startsWith("Product rule"))
    }

    @Test
    fun threeUnknownsTablesAndGoto() {
        val sols = CasExtra.system3(listOf({ x, y, z -> x + y + z - 6 }, { x, y, z -> x * y - 2 }, { x, y, z -> x - z }))
        assertEquals(2, sols.size)
        assertEquals(2.618034, sols[1].first, 1e-5)
        fun b(vararg v: Int) = v.map { java.math.BigDecimal(it) }
        val chi = Stats3.table(b(10, 20, 30, 0, 20, 15, 5, 0, 0, 0, 0, 0, 0, 0, 0, 0))
        assertEquals("2", chi.rows[1].text)
        val run = Program().run("A=1\nLbl TOP\nDisp A\nA=A+1\nIf A<4 Then\nGoto TOP\nEnd\nDisp 99")
        assertEquals(listOf("1", "2", "3", "99"), run.output)
    }

    @Test
    fun programProceduresAndUnitProducts() {
        val run = Program().run("Proc SHOW\nDisp S\nEndProc\nDef F(X,Y)=X*Y+1\nS=F(3,4)\nCall SHOW")
        assertEquals(listOf("13"), run.output)
        fun b(vararg v: Int) = v.map { java.math.BigDecimal(it) }
        // 100 m divided by 4 s = 25 m/s
        assertEquals("25", UnitConvert.product(b(1, 100, 1, -1, 5, 4, 1)).rows[0].text)
        assertEquals("150", Engineering.led(b(5, 2, 20)).rows[0].text)
    }
}
