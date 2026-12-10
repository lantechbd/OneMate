package com.lantechbd.onemate

import com.lantechbd.onemate.engine.AgriAdv4
import com.lantechbd.onemate.engine.EqResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** Value checks and example runs of the safe Agriculture leftovers added in v0.1.182. */
class Version0182Test {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun num(r: EqResult, label: String) = (r.rows.firstOrNull { it.label.startsWith(label) } ?: throw AssertionError("no row $label in " + r.rows.map { it.label } + " " + r.note)).numeric!!.toDouble()
    private fun has(r: EqResult, label: String) = r.rows.any { it.label.startsWith(label) }

    @Test fun animals() {
        val f = AgriAdv4.fleece(n("120", "60", "30", "500", "60"))
        assertEquals(50.0, num(f, "clean yield"), 1e-9)
        assertEquals(2.0, num(f, "clean per head"), 1e-9)
        assertEquals(28200.0, num(f, "net after"), 1e-6)
        assertTrue(AgriAdv4.fleece(n("50", "60", "3", "1", "1")).rows.isEmpty())
        val g = AgriAdv4.growth(n("30", "75", "120", "270", "35"))
        assertEquals(0.375, num(g, "daily gain"), 1e-9)
        assertEquals(6.0, num(g, "feed conversion"), 1e-9)
        assertEquals(210.0, num(g, "feed cost per kg gain"), 1e-6)
        assertTrue(AgriAdv4.growth(n("80", "75", "120", "270", "35")).rows.isEmpty())
        val w = (180 / 2.54) * (180 / 2.54) * (150 / 2.54) / 330.0 * 0.45359237
        assertEquals(w, num(AgriAdv4.tapeWeight(n("180", "150")), "estimated weight (kg)"), 1e-6)
        val rb = AgriAdv4.rabbit(n("10", "5", "6", "300", "3000"))
        assertEquals(300.0, num(rb, "kits weaned"), 1e-9)
        assertEquals(60000.0, num(rb, "income less"), 1e-6)
        val fl = AgriAdv4.flock(n("100", "30", "2400", "300", "200", "170"))
        assertEquals(80.0, num(fl, "hen-day"), 1e-9)
        assertEquals(125.0, num(fl, "feed per egg"), 1e-9)
        assertEquals(1.5, num(fl, "feed per dozen"), 1e-9)
        assertEquals(85.0, num(fl, "hatch"), 1e-9)
        assertTrue(!has(AgriAdv4.flock(n("100", "30", "2400", "300", "0", "0")), "hatch"))
        assertTrue(AgriAdv4.flock(n("100", "30", "2400", "300", "100", "120")).rows.isEmpty())
    }

    @Test fun sumsAndBooks() {
        val b = AgriAdv4.batchIncome(n("10", "5", "200", "300"))
        assertEquals(7000.0, num(b, "profit"), 1e-6)
        assertEquals(60.0, num(b, "break-even price"), 1e-9)
        assertEquals(1.5, num(b, "break-even yield"), 1e-9)
        assertTrue(!has(AgriAdv4.batchIncome(n("10", "5", "0", "300")), "break-even yield"))
        val ie = AgriAdv4.incomeExpense(n("5000", "0", "0", "0", "0", "1200", "800", "0", "0", "0", "0"))
        assertEquals(3000.0, num(ie, "balance"), 1e-9)
        assertEquals(40.0, num(ie, "expense share"), 1e-9)
        val st = AgriAdv4.stock(n("100", "50", "90", "2", "30", "40"))
        assertEquals(58.0, num(st, "closing stock"), 1e-9)
        assertEquals(2320.0, num(st, "value of closing"), 1e-6)
        assertEquals(58.0 / 3.0, num(st, "days the stock"), 1e-6)
        assertTrue(AgriAdv4.stock(n("10", "0", "90", "2", "30", "40")).rows.isEmpty())
        val du = AgriAdv4.dues(n("1000", "500", "0", "0", "0", "400", "500", "0", "0", "0"))
        assertEquals(600.0, num(du, "customer 1"), 1e-9)
        assertEquals(600.0, num(du, "total due"), 1e-9)
        assertEquals(60.0, num(du, "collected"), 1e-9)
        val sh = AgriAdv4.shopping(n("2", "500", "1", "300", "0", "0", "0", "0", "0", "0", "0", "0"))
        assertEquals(1300.0, num(sh, "total"), 1e-9)
    }

    @Test fun moneyAndWater() {
        val c = AgriAdv4.compareTwo(n("1", "5000", "60000", "1", "5400", "70000", "30"))
        assertEquals(2000.0, num(c, "B minus A"), 1e-6)
        val i = AgriAdv4.instalment(n("100000", "10", "24", "20000", "12000"))
        assertEquals(4614.49, num(i, "monthly instalment"), 0.01)
        assertEquals(8000.0 / 4614.49 * 100000.0, num(i, "largest loan"), 5.0)
        assertEquals(100.0, num(AgriAdv4.instalment(n("1200", "0", "12", "500", "100")), "monthly instalment"), 1e-9)
        val bl = AgriAdv4.blend(n("1000", "20", "500", "0.5", "10"))
        assertEquals(13.5, num(bl, "mixed salinity"), 1e-9)
        assertEquals(1000.0 * 10.0 / 9.5, num(bl, "fresh water to add"), 1e-6)
        val o = AgriAdv4.organicVsChemical(n("4000", "45", "80000", "5000", "30", "90000"))
        assertEquals(40000.0, num(o, "organic minus"), 1e-6)
        assertEquals(35.0, num(o, "organic price that"), 1e-9)
        val p = AgriAdv4.priceCompare(n("1500", "1300", "10"))
        assertEquals(200.0 / 1300.0 * 100.0, num(p, "change (%"), 1e-6)
        assertEquals(2000.0, num(p, "extra cost"), 1e-6)
        val lu = AgriAdv4.localUnit(n("5", "40", "1200"))
        assertEquals(200.0, num(lu, "in kg"), 1e-9)
        assertEquals(30.0, num(lu, "price per kg"), 1e-9)
        val fd = AgriAdv4.lossFlood(n("1", "5000", "30", "60", "15000", "500"))
        assertEquals(3000.0, num(fd, "lost yield"), 1e-9)
        assertEquals(75000.0, num(fd, "net loss"), 1e-6)
        assertTrue(AgriAdv4.lossFlood(n("1", "5000", "30", "160", "0", "0")).rows.isEmpty())
    }
}

/** Value checks of the engineering extras added in v0.1.182. */
class Version0182EngTest {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun num(r: EqResult, label: String) = (r.rows.firstOrNull { it.label.startsWith(label) } ?: throw AssertionError("no row $label in " + r.rows.map { it.label } + " " + r.note)).numeric!!.toDouble()

    @Test fun extras() {
        val m = com.lantechbd.onemate.engine.EngExtra.decisionMatrix(n("5", "3", "2", "8", "6", "7", "6", "9", "5", "7", "7", "7"))
        assertEquals(7.2, num(m, "option A"), 1e-9)
        assertEquals(6.7, num(m, "option B"), 1e-9)
        assertEquals(7.0, num(m, "option C"), 1e-9)
        assertEquals("option A", m.rows.first { it.label.startsWith("highest") }.text)
        assertTrue(com.lantechbd.onemate.engine.EngExtra.decisionMatrix(n("0", "0", "0", "1", "1", "1", "1", "1", "1", "1", "1", "1")).rows.isEmpty())
        val l = com.lantechbd.onemate.engine.EngExtra.learningCurve(n("100", "80", "8"))
        assertEquals(51.2, num(l, "time or cost of unit n"), 1e-6)
        assertTrue(com.lantechbd.onemate.engine.EngExtra.learningCurve(n("100", "80", "2.5")).rows.isEmpty())
        val t = com.lantechbd.onemate.engine.EngExtra.teamCapacity(n("4", "8", "20", "75", "400"))
        assertEquals(24.0, num(t, "useful hours per day"), 1e-9)
        assertEquals(480.0, num(t, "capacity"), 1e-9)
        assertEquals(400.0 / 24.0, num(t, "days needed"), 1e-6)
        val b = com.lantechbd.onemate.engine.EngExtra.bomTotal(n("10", "10", "2", "5", "1", "20", "4", "1.5", "0", "0", "0", "0", "0", "0"))
        assertEquals(36.0, num(b, "one board"), 1e-9)
        assertEquals(396.0, num(b, "with spare"), 1e-9)
    }
}
