package com.lantechbd.onemate

import com.lantechbd.onemate.engine.EqRow
import com.lantechbd.onemate.engine.MechAdvDesign
import com.lantechbd.onemate.engine.MechAdvFluid
import com.lantechbd.onemate.engine.MechAdvGeneral
import com.lantechbd.onemate.engine.MechAdvShop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class Version0174Test {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun v(rows: List<EqRow>, label: String) = rows.first { it.label == label }.text
    private fun dv(rows: List<EqRow>, label: String) = rows.first { it.label == label }.numeric!!.toDouble()
    private fun near(a: Double, b: Double, tol: Double = 0.01) = assertTrue("$a vs $b", Math.abs(a - b) <= Math.abs(b) * tol + 1e-9)

    @Test fun machineDesign() {
        val b = MechAdvDesign.beams(n("2", "4", "10", "200", "8000", "0")).rows
        near(dv(b, "max moment at the middle (kN·m)"), 20.0); near(dv(b, "deflection, largest (mm)"), 5.0 * 10000 * 256 / (384 * 200e9 * 8000e-8) * 1000)
        val s = MechAdvDesign.section(n("1", "100", "200", "0", "0")).rows
        near(dv(s, "Ixx (mm⁴)"), 100.0 * 200 * 200 * 200 / 12)
        val t = MechAdvDesign.torsion(n("500", "40", "0", "1000", "80")).rows
        near(dv(t, "shear stress, outer (MPa)"), 16 * 500000.0 / (Math.PI * 64000))
        val m = MechAdvDesign.mohr(n("80", "20", "30")).rows
        near(dv(m, "max shear τmax (MPa)"), Math.sqrt(900.0 + 900)); near(dv(m, "principal σ1 (MPa)"), 50 + Math.sqrt(1800.0))
        near(dv(MechAdvDesign.buckling(n("1", "200", "80", "2", "1200", "250")).rows, "Euler critical load (kN)"), Math.PI * Math.PI * 200e9 * 80e-8 / 4 / 1000)
        near(dv(MechAdvDesign.weld(n("50", "6", "110", "0")).rows, "length needed (mm)"), 50000 / (0.707 * 6 * 110))
        near(dv(MechAdvDesign.bearing(n("30", "5", "2", "0.56", "1.6", "1450", "1", "20000")).rows, "equivalent load P (kN)"), 6.0)
        near(dv(MechAdvDesign.gearDesign(n("3", "20", "50", "30", "5", "1450")).rows, "centre distance (mm)"), 105.0)
        assertTrue(MechAdvDesign.beams(n("9", "4", "10", "200", "8000", "0")).rows.isEmpty())
        assertEquals("yes: shortest + longest ≤ the other two, one link can turn fully", v(MechAdvDesign.camLinkage(n("20", "90", "300", "50", "120", "90", "100")).rows, "Grashof"))
    }

    @Test fun workshop() {
        val c = MechAdvShop.chipThinning(n("10", "1", "0.05", "4", "8000")).rows
        near(dv(c, "chip thinning factor"), 1 / Math.sin(Math.acos(0.8)))
        near(dv(MechAdvShop.sineTaper(n("200", "30", "0", "0", "0")).rows, "gauge block stack for the angle (mm)"), 100.0)
        near(dv(MechAdvShop.sheetMetal(n("2", "2", "90", "0.33", "50", "40", "400", "16", "1000")).rows, "bend allowance (mm)"), Math.PI / 2 * (2 + 0.66))
        near(dv(MechAdvShop.stepsPerMm(n("200", "16", "1", "2", "20", "0", "1")).rows, "steps per mm"), 80.0)
        assertEquals("Deep-hole peck drilling cycle", v(MechAdvShop.codes(n("1", "83")).rows, "G83"))
        near(dv(MechAdvShop.machiningCost(n("100", "40", "0.2", "150", "30", "5", "30", "20")).rows, "spindle speed (rpm)"), 1000 * 150 / (Math.PI * 40))
    }

    @Test fun fluidsAndHeat() {
        val st = MechAdvFluid.steam(n("1", "100")).rows
        near(dv(st, "saturation pressure (kPa)"), 101.42, 0.002); near(dv(st, "latent heat hfg (kJ/kg)"), 2257.0, 0.01)
        near(dv(MechAdvFluid.steam(n("2", "101.325")).rows, "saturation temperature (°C)"), 100.0, 0.001)
        val p = MechAdvFluid.psychrometry(n("30", "60", "101.325")).rows
        near(dv(p, "dew point (°C)"), 21.4, 0.02); near(dv(p, "humidity ratio (kg/kg dry air)"), 0.0163, 0.03)
        near(dv(MechAdvFluid.reynolds(n("50", "2", "1000", "1", "0.045", "30", "3")).rows, "Reynolds number"), 100000.0)
        near(dv(MechAdvFluid.valveKv(n("10", "0.5", "1", "15")).rows, "Kv needed"), 14.142)
        near(dv(MechAdvFluid.cycles(n("9", "2", "8", "1.4", "900", "300")).rows, "Carnot efficiency (%)"), 66.667)
        near(dv(MechAdvFluid.exchanger(n("2", "4.18", "80", "50", "20", "40", "4.18", "800", "1")).rows, "heat duty (kW)"), 250.8)
    }

    @Test fun generalTools() {
        near(dv(MechAdvGeneral.motion(n("0", "2", "10", "0", "0")).rows, "distance (m)"), 100.0)
        near(dv(MechAdvGeneral.engine(n("86", "86", "4", "50", "6000", "150", "1")).rows, "engine displacement (cc)"), 1998.2, 0.01)
        near(dv(MechAdvGeneral.oee(n("480", "60", "30", "700", "680", "800")).rows, "availability (%)"), 87.5)
        near(dv(MechAdvGeneral.gauges(n("1", "18")).rows, "diameter (mm)"), 1.024, 0.01)
        near(dv(MechAdvGeneral.sizes(n("1", "10")).rows, "stress area As (mm²)"), 58.0, 0.005)
        near(dv(MechAdvGeneral.boardFeet(n("1", "6", "8", "10", "4")).rows, "board feet in all"), 40.0)
        near(dv(MechAdvGeneral.conePattern(n("300", "150", "200", "1")).rows, "slant height (mm)"), Math.sqrt(40000.0 + 5625))
        val cl = MechAdvGeneral.cutList(n("2400", "3", "800", "3", "600", "4", "450", "2", "0", "0", "0", "0")).rows
        assertEquals("3", v(cl, "stock pieces needed"))
        val rb = MechAdvGeneral.robotArm(n("300", "200", "0", "0", "500", "0", "0")).rows
        near(dv(rb, "forward: x of the tip (mm)"), 500.0)
        near(dv(MechAdvGeneral.viscosity(n("46", "870", "0")).rows, "kinematic viscosity (cSt = mm²/s)"), 52.87, 0.01)
        assertEquals("mild steel (A36, S235 type)", v(MechAdvGeneral.materials(n("1")).rows, "material"))
        assertTrue(MechAdvGeneral.symbols(n("0")).rows.size == 30)
    }
}
