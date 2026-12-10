package com.lantechbd.onemate

import com.lantechbd.onemate.engine.AgriAdv
import com.lantechbd.onemate.engine.AgriAdv2
import com.lantechbd.onemate.engine.AgriAdv3
import com.lantechbd.onemate.engine.EqResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** Value checks of the advanced Agriculture tools added in v0.1.178. */
class Version0178Test {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun num(r: EqResult, label: String) = (r.rows.firstOrNull { it.label.startsWith(label) } ?: throw AssertionError("no row $label in " + r.rows.map { it.label } + " " + r.note)).numeric!!.toDouble()
    private fun txt(r: EqResult, label: String) = r.rows.firstOrNull { it.label.startsWith(label) }?.text ?: throw AssertionError("no row $label in " + r.rows.map { it.label } + " " + r.note)

    @Test fun dairyAndMeat() {
        val f = AgriAdv2.fcm(n("20", "4.2", "3.3"))
        assertEquals(20.6, num(f, "4 % fat"), 1e-3)
        assertEquals(22.17, num(f, "energy-corrected"), 1e-3)
        val d = AgriAdv2.dressing(n("400", "220", "70", "700"))
        assertEquals(55.0, num(d, "dressing"), 1e-6)
        assertEquals(154.0, num(d, "boneless meat"), 1e-6)
        val p = AgriAdv2.pearson(n("9", "40", "16"))
        assertEquals(77.419, num(p, "feed A (%"), 1e-2)
        assertEquals(22.581, num(p, "feed B (%"), 1e-2)
        assertEquals(3.5, num(AgriAdv2.calf(n("35", "1")), "colostrum in the first"), 1e-6)
        assertEquals(2.5, num(AgriAdv2.calf(n("35", "1")), "still to give"), 1e-6)
    }

    @Test fun fishAndPoultry() {
        assertEquals(2.6824, num(AgriAdv2.fishGrowth(n("20", "500", "120", "650", "1000", "10")), "specific growth"), 1e-3)
        assertEquals(96.0 * 2.1 * 100.0 / (35.0 * 1.6), num(AgriAdv2.epef(n("96", "2.1", "35", "1.6")), "EPEF"), 1e-3)
        val a = AgriAdv2.ammonia(n("1.5", "8.2", "30"))
        val pka = 0.09018 + 2729.92 / 303.15
        assertEquals(1.5 / (1.0 + Math.pow(10.0, pka - 8.2)), num(a, "toxic NH"), 1e-3)
        assertEquals(92.0, num(AgriAdv2.hatch(n("100", "8", "78")), "fertility"), 1e-6)
        assertEquals(84.78, num(AgriAdv2.hatch(n("100", "8", "78")), "hatchability"), 1e-2)
    }

    @Test fun postHarvest() {
        val x = AgriAdv2.driedYield(n("100", "85", "12"))
        assertEquals(17.0455, num(x, "dried product"), 1e-3)
        assertEquals(82.9545, num(x, "water removed"), 1e-3)
    }

    @Test fun moneyAndTrees() {
        val b = AgriAdv3.breakEven(n("90000", "5000", "28"))
        assertEquals(18.0, num(b, "break-even price"), 1e-6)
        assertEquals(3214.29, num(b, "break-even yield"), 1e-2)
        assertEquals(50000.0, num(b, "profit per ha"), 1e-6)
        val l = AgriAdv3.logVolume(n("30", "36", "42", "4"))
        assertEquals(0.40715, num(l, "Huber"), 1e-4)
        assertEquals(0.41846, num(l, "Smalian"), 1e-4)
        assertEquals(0.41092, num(l, "Newton"), 1e-4)
        assertEquals(14000.0, num(AgriAdv3.partialBudget(n("20000", "5000", "3000", "8000")), "net change"), 1e-6)
        assertEquals(5.0, num(AgriAdv3.sawmill(n("10", "50", "50", "150", "3")), "sawn timber"), 1e-6)
    }

    @Test fun cropAndSoil() {
        assertEquals(37.515, num(AgriAdv.seedRate1000(n("100", "25", "85", "98", "20")), "seed rate (kg/ha)"), 0.5)
        val w = AgriAdv.weightMoisture(n("1000", "20", "14"))
        assertEquals(930.23, num(w, "weight at"), 0.5)
        val t = AgriAdv.texture(n("40", "40", "20"))
        assertTrue(t.rows.any { it.text.contains("loam", true) })
    }

    @Test fun badInputIsRefused() {
        assertTrue(AgriAdv2.pearson(n("40", "9", "16")).rows.isEmpty())
        assertTrue(AgriAdv2.dressing(n("100", "200", "70", "1")).rows.isEmpty())
        assertTrue(AgriAdv3.logVolume(n("0", "36", "42", "4")).rows.isEmpty())
        assertTrue(AgriAdv2.incubation(n("1", "31", "2", "2026")).rows.isEmpty())
    }
}
