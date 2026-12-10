package com.lantechbd.onemate

import com.lantechbd.onemate.engine.EquationSolver
import com.lantechbd.onemate.engine.Inequality
import com.lantechbd.onemate.engine.UnitConvert
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version063Test {
    private fun d(vararg v: Int) = v.map { BigDecimal(it) }

    private fun group(title: String) = UnitConvert.GROUPS.indexOfFirst { it.title == title }

    /** Value of the unit with the given name in the answer of a conversion. */
    private fun conv(title: String, value: Double, from: String, to: String, show: String): Double {
        val g = group(title)
        assertTrue("group $title", g >= 0)
        val names = UnitConvert.GROUPS[g].units.map { it.name }
        val r = UnitConvert.convert(g, value, names.indexOf(from) + 1, names.indexOf(to) + 1)
        assertEquals(null, r.note)
        return r.rows.first { it.label == show }.numeric!!.toDouble()
    }

    @Test fun fuelConsumptionIsInverse() {
        assertEquals(10.0, conv("Fuel", 10.0, "L/100km", "km/L", "km/L"), 1e-9) // 10 L/100km = 10 km/L
        assertEquals(5.0, conv("Fuel", 20.0, "km/L", "L/100km", "L/100km"), 1e-9)
        assertEquals(235.215 / 30.0, conv("Fuel", 30.0, "mpg (US)", "L/100km", "L/100km"), 0.01)
    }

    @Test fun fuelZeroIsError() {
        val g = group("Fuel")
        assertNotNull(UnitConvert.convert(g, 0.0, 2, 1).note)
    }

    @Test fun electricalGroups() {
        assertEquals(4700.0, conv("Resistance", 4.7, "kΩ", "Ω", "Ω"), 1e-9)
        assertEquals(0.0005, conv("Current", 0.5, "mA", "A", "A"), 1e-12)
        assertEquals(1e-6, conv("Capacitance", 1.0, "µF", "F", "F"), 1e-15)
        assertEquals(0.005, conv("Voltage", 5.0, "mV", "V", "V"), 1e-12)
    }

    @Test fun otherGroups() {
        assertEquals(60.0, conv("Angular speed", 2 * Math.PI, "rad/s", "rpm", "rpm"), 1e-9)
        assertEquals(1000.0, conv("Dynamic viscosity", 1.0, "Pa·s", "cP", "cP"), 1e-9)
        assertEquals(1e6, conv("Kinematic viscosity", 1.0, "m²/s", "cSt", "cSt"), 1e-6)
        assertEquals(1024.0, conv("Data (1KB=1000B)", 1.0, "KiB", "B", "B"), 1e-9)
        assertEquals(1000.0, conv("Data (1KB=1000B)", 1.0, "KB", "B", "B"), 1e-9)
        assertEquals(1.0, conv("Data transfer", 8.0, "bit/s", "B/s", "B/s"), 1e-12)
        assertEquals(37e9, conv("Radioactivity", 1.0, "Ci", "Bq", "Bq"), 1e3)
        assertEquals(1e4, conv("Magnetic flux density", 1.0, "T", "G", "G"), 1e-6)
        assertEquals(12.0, conv("Units and fractions", 1.0, "dozen", "unit", "unit"), 1e-12)
        assertEquals(1e9, conv("SI prefixes", 1.0, "giga", "unit", "unit"), 1e-3)
        assertEquals(63241.077, conv("Astronomical distance", 1.0, "ly", "AU", "AU"), 0.01)
        assertEquals(72.0, conv("Typography", 1.0, "in", "pt", "pt"), 1e-9)
    }

    @Test fun voltageCombos() {
        // Current x resistance gives voltage
        val gi = group("Current") + 1; val gr = group("Resistance") + 1
        val r = UnitConvert.product(d(gi, 2, 1, 1, gr, 5, 1))
        assertEquals("V", r.rows.last { it.numeric != null }.label.let { if (it == "MV" || it == "kV" || it == "mV" || it == "µV") "V" else it })
        assertTrue(r.rows.any { it.label == "V" && it.numeric!!.toDouble() == 10.0 })
    }

    @Test fun fuelCannotBeAdded() {
        val g = group("Fuel") + 1
        assertNotNull(UnitConvert.arithmetic(d(g, 1, 1, 1, 1, 1, 1)).note)
    }

    @Test fun fourUnknowns() {
        // x + y + z + t = 10 ; 2x - y = 0 ; y + z = 5 ; t - x = 1  => x=1? check below with a known solution (1, 2, 3, 4)
        val rows = listOf(
            listOf(1, 1, 1, 1, 10),
            listOf(2, -1, 0, 0, 0),
            listOf(0, 1, 1, 0, 5),
            listOf(-1, 0, 0, 1, 3),
        )
        val r = EquationSolver.solve(4, rows.flatten().map { BigDecimal(it) })
        assertEquals(null, r.note)
        val got = r.rows.map { it.numeric!!.toDouble() }
        assertEquals(listOf(1.0, 2.0, 3.0, 4.0), got.map { Math.round(it * 1e9) / 1e9 })
        assertEquals(20, EquationSolver.fieldCount(4))
    }

    @Test fun fourUnknownsNeedsPivot() {
        // First pivot is zero: the rows must be swapped
        val rows = listOf(
            listOf(0, 1, 0, 0, 2),
            listOf(1, 0, 0, 0, 1),
            listOf(0, 0, 1, 0, 3),
            listOf(0, 0, 0, 1, 4),
        )
        val r = EquationSolver.solve(4, rows.flatten().map { BigDecimal(it) })
        assertEquals(listOf(1.0, 2.0, 3.0, 4.0), r.rows.map { it.numeric!!.toDouble() })
    }

    @Test fun fourUnknownsSingular() {
        val rows = listOf(
            listOf(1, 1, 0, 0, 1),
            listOf(2, 2, 0, 0, 2),
            listOf(0, 0, 1, 0, 3),
            listOf(0, 0, 0, 1, 4),
        )
        val r = EquationSolver.solve(4, rows.flatten().map { BigDecimal(it) })
        assertNotNull(r.note)
    }

    @Test fun quarticInequality() {
        // (x-1)(x-2)(x-3)(x-4) = x^4 - 10x^3 + 35x^2 - 50x + 24 > 0 : outside 1..2 and 3..4
        val r = Inequality.solve(0, d(1, -10, 35, -50, 24))
        val text = r.rows.first().text
        assertTrue(text, text.contains("1") && text.contains("4") && text.contains(" or "))
        // x^4 + 1 < 0 has no solution
        assertEquals("No solution", Inequality.solve(1, d(1, 0, 0, 0, 1)).rows.first().text)
        // x^4 + 1 > 0 is true everywhere
        assertEquals("All real numbers", Inequality.solve(0, d(1, 0, 0, 0, 1)).rows.first().text)
    }
}
