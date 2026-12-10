package com.lantechbd.onemate

import com.lantechbd.onemate.engine.CivilAdvGround
import com.lantechbd.onemate.engine.CivilAdvSite
import com.lantechbd.onemate.engine.CivilAdvStructure
import com.lantechbd.onemate.engine.CivilAdvWater
import com.lantechbd.onemate.engine.EqResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** Value checks for the advanced Civil calculators. */
class Version0175Test {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun num(r: EqResult, label: String): Double {
        val row = r.rows.firstOrNull { it.label.startsWith(label) } ?: throw AssertionError("no row $label in " + r.rows.map { it.label })
        return row.numeric!!.toDouble()
    }
    private fun near(a: Double, b: Double, tol: Double) = assertEquals(b, a, tol)

    @Test fun barWeightAndStock() {
        val r = CivilAdvSite.bbs(n("12", "3200", "40", "12"))
        near(num(r, "weight per metre"), 0.8878, 0.0005)
        near(num(r, "stock bars"), 14.0, 0.0)
    }

    @Test fun mixAndRate() {
        val r = CivilAdvSite.mixDesign(n("25", "4", "0.5", "186", "62", "2", "3.15"))
        near(num(r, "target mean"), 31.6, 1e-9); near(num(r, "cement (kg"), 372.0, 1e-9)
        near(num(CivilAdvSite.boq(n("100", "4500", "1200", "300", "10", "10", "5")), "rate per unit"), 7260.0, 1e-6)
    }

    @Test fun beamSteelByIndependentCheck() {
        // 0.87 fy Ast d (1 - Ast fy / (b d fck)) must give back Mu
        val r = CivilAdvStructure.beam(n("250", "450", "25", "500", "120", "16"))
        val ast = num(r, "steel Ast needed")
        val mu = 0.87 * 500 * ast * 450 * (1 - ast * 500 / (250.0 * 450 * 25)) / 1e6
        near(mu, 120.0, 0.01)
    }

    @Test fun footingSizeAndTimberDeflection() {
        near(num(CivilAdvStructure.footing(n("600", "150", "300", "25", "500")), "side of the square"), 2.1, 1e-9)
        near(num(CivilAdvStructure.timberBeam(n("75", "200", "3", "2", "9000", "10", "1")), "deflection (mm)"), 4.6875, 0.01)
    }

    @Test fun soilAndBearing() {
        val s = CivilAdvGround.soilProps(n("1850", "1000", "1600", "2.65"))
        near(num(s, "water content"), 15.625, 1e-6); near(num(s, "void ratio"), 0.65625, 1e-6)
        val b = CivilAdvGround.bearing(n("0", "30", "18", "1", "1", "1", "3", "0"))
        near(num(b, "Nq"), 18.4, 0.05); near(num(b, "Nc"), 30.14, 0.05)
    }

    @Test fun utmOfRajshahiAndEarthPressure() {
        val u = CivilAdvGround.utm(n("24.3745", "88.6042"))
        assertEquals("45R", u.rows.first { it.label == "zone" }.text)
        near(num(u, "easting"), 662703.0, 5.0)
        near(num(CivilAdvGround.earthPressure(n("30", "18", "3", "0", "0")), "active thrust"), 27.0, 1e-9)
    }

    @Test fun settlementAndCurve() {
        near(num(CivilAdvGround.settlement(n("0.3", "0.9", "4", "60", "40", "2", "2", "0", "0", "0", "0.3", "0.8")), "consolidation"), 140.1, 0.3)
        near(num(CivilAdvGround.curve(n("200", "40", "1250")), "tangent"), 72.794, 0.001)
    }

    @Test fun waterAndRoad() {
        near(num(CivilAdvWater.pipeFlow(n("10", "100", "200", "130", "0")), "friction loss (m)"), 3.8034, 0.01)
        near(num(CivilAdvWater.channel(n("2", "0.025", "0.001", "1.5", "1.5")), "normal depth"), 0.867, 0.005)
        near(num(CivilAdvWater.roadGeometry(n("80", "2.5", "0.35", "0", "0.07", "0.14", "4")), "stopping sight"), 127.6, 0.1)
        near(num(CivilAdvWater.pavement(n("2000000", "5", "-1.282", "0.45", "2", "0.44", "0.14", "0.11", "100", "200")), "required structural"), 3.75, 0.05)
    }

    @Test fun wrongInputsGiveNoRows() {
        assertTrue(CivilAdvStructure.beam(n("250", "450", "25", "500", "0", "16")).rows.isEmpty())
        assertTrue(CivilAdvGround.soilProps(n("1000", "1000", "1600", "2.65")).rows.isEmpty())
        assertTrue(CivilAdvWater.culvert(n("0", "0.013", "0.005", "1", "0", "0")).rows.isEmpty())
    }
}
