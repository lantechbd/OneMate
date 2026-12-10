package com.lantechbd.onemate

import com.lantechbd.onemate.engine.EqResult
import com.lantechbd.onemate.engine.MechAdvDesign
import com.lantechbd.onemate.engine.MechAdvFluid
import com.lantechbd.onemate.engine.MechAdvGeneral
import com.lantechbd.onemate.engine.MechAdvShop
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** Every advanced Mechanical calculator opens with its example numbers and gives an answer. */
class Version0174DefaultsTest {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun run(code: String, r: EqResult) { assertTrue(code + " " + r.note, r.rows.isNotEmpty()) }

    @Test fun everyToolAnswersItsExample() {
        run("MC19", MechAdvDesign.beams(n("2", "4", "10", "200", "8000", "0")))
        run("MC20", MechAdvDesign.section(n("5", "100", "200", "8", "5")))
        run("MC21", MechAdvDesign.torsion(n("500", "40", "0", "1000", "80")))
        run("MC22", MechAdvDesign.mohr(n("80", "20", "30")))
        run("MC23", MechAdvDesign.buckling(n("1", "200", "80", "2", "1200", "250")))
        run("MC24", MechAdvDesign.fatigue(n("600", "400", "1.5", "120", "80", "0.7")))
        run("MC25", MechAdvDesign.pressureVessel(n("2", "500", "6", "138", "0.85")))
        run("MC26", MechAdvDesign.thermalFit(n("12", "1000", "40", "200", "50", "90", "40", "60", "0.15")))
        run("MC27", MechAdvDesign.weld(n("50", "6", "110", "0")))
        run("MC28", MechAdvDesign.fasteners(n("2", "200", "40", "12", "8", "110", "100")))
        run("MC29", MechAdvDesign.gearDesign(n("3", "20", "50", "30", "5", "1450")))
        run("MC30", MechAdvDesign.bearing(n("30", "5", "2", "0.56", "1.6", "1450", "1", "20000")))
        run("MC31", MechAdvDesign.clutch(n("0.3", "2000", "100", "60", "2", "1500")))
        run("MC32", MechAdvDesign.screw(n("5000", "20", "4", "0.15", "90", "300")))
        run("MC33", MechAdvDesign.flywheel(n("200", "1000", "0.05", "50", "7850", "10", "40000", "100")))
        run("MC34", MechAdvDesign.camLinkage(n("20", "90", "300", "50", "120", "90", "100")))
        run("MC35", MechAdvDesign.oRing(n("20", "3", "2.4", "4.2", "20.5")))
        run("MC36", MechAdvShop.chipThinning(n("10", "1", "0.05", "4", "8000")))
        run("MC37", MechAdvShop.spindle(n("3", "5", "600", "2000", "80", "10", "8000", "35", "600")))
        run("MC38", MechAdvShop.machiningCost(n("100", "40", "0.2", "150", "30", "5", "30", "20")))
        run("MC39", MechAdvShop.threadMilling(n("10", "1.5", "6", "300", "1", "15")))
        run("MC40", MechAdvShop.codes(n("1", "83")))
        run("MC41", MechAdvShop.sineTaper(n("200", "15", "30", "20", "50")))
        run("MC42", MechAdvShop.finish(n("0.2", "0.8", "1.6", "200")))
        run("MC43", MechAdvShop.position(n("0.05", "0.03", "0.2", "10", "10.1", "1")))
        run("MC44", MechAdvShop.sheetMetal(n("2", "2", "90", "0.33", "50", "40", "400", "16", "1000")))
        run("MC45", MechAdvShop.laserRouter(n("12", "3000", "20", "1", "40", "18000", "2", "0.05")))
        run("MC46", MechAdvShop.weldCost(n("24", "200", "300", "80", "6", "2", "10", "90", "15")))
        run("MC47", MechAdvShop.casting(n("500", "300", "3", "7.2", "1", "60", "10", "30")))
        run("MC48", MechAdvShop.print3d(n("120", "20", "6", "150", "0.15", "1", "5", "1")))
        run("MC49", MechAdvShop.stepsPerMm(n("200", "16", "1", "2", "20", "0", "1")))
        run("MC50", MechAdvFluid.reynolds(n("50", "2", "1000", "1", "0.045", "30", "3")))
        run("MC51", MechAdvFluid.orifice(n("100", "50", "20", "1000", "0.61", "200", "2", "0", "4", "0")))
        run("MC52", MechAdvFluid.pump(n("50", "20", "5", "0", "1000", "65", "101.3", "2.3", "2", "1", "3")))
        run("MC53", MechAdvFluid.fan(n("5000", "400", "60", "1450", "1200")))
        run("MC54", MechAdvFluid.valveKv(n("10", "0.5", "1", "15")))
        run("MC55", MechAdvFluid.hydraulicCircuit(n("16", "1500", "92", "90", "150", "63", "36")))
        run("MC56", MechAdvFluid.compressor(n("1.5", "8", "6", "0.5", "1", "75")))
        run("MC57", MechAdvFluid.wallHeat(n("10", "22", "5", "7.7", "25", "230", "0.8", "50", "0.035", "0", "0")))
        run("MC58", MechAdvFluid.exchanger(n("2", "4.18", "80", "50", "20", "40", "4.18", "800", "1")))
        run("MC59", MechAdvFluid.cycles(n("9", "2", "8", "1.4", "900", "300")))
        run("MC60", MechAdvFluid.steam(n("1", "100")))
        run("MC61", MechAdvFluid.psychrometry(n("30", "60", "101.325")))
        run("MC62", MechAdvFluid.coolingLoad(n("30", "4", "300", "600", "25", "1.5", "12", "4", "150", "10")))
        run("MC63", MechAdvFluid.duct(n("0.5", "6", "20", "400", "250")))
        run("MC64", MechAdvFluid.refrigeration(n("10", "3", "5", "40")))
        run("MC65", MechAdvFluid.boiler(n("1000", "2780", "420", "80", "42000", "30", "30", "250")))
        run("MC66", MechAdvGeneral.motion(n("0", "2", "10", "20", "45")))
        run("MC67", MechAdvGeneral.engine(n("86", "86", "4", "50", "6000", "150", "1")))
        run("MC68", MechAdvGeneral.crane(n("20", "2", "60", "12", "1770", "0.356", "5")))
        run("MC69", MechAdvGeneral.conveyor(n("200", "2", "50", "5", "0.025", "20", "10", "85")))
        run("MC70", MechAdvGeneral.oee(n("480", "60", "30", "700", "680", "800")))
        run("MC71", MechAdvGeneral.maintenance(n("8000", "4", "16", "500", "1.5", "3000")))
        run("MC72", MechAdvGeneral.materials(n("7")))
        run("MC73", MechAdvGeneral.sizes(n("1", "10")))
        run("MC74", MechAdvGeneral.gauges(n("1", "18")))
        run("MC75", MechAdvGeneral.symbols(n("18")))
        run("MC76", MechAdvGeneral.quiz(n("1", "2")))
        run("MC77", MechAdvGeneral.vehicle(n("80", "0.7", "1.5", "205", "55", "16", "450", "30", "1.2")))
        run("MC78", MechAdvGeneral.servo(n("5", "0.5", "3000", "0.1", "0.5", "0.1", "0.3", "0.5", "1")))
        run("MC79", MechAdvGeneral.pneumatic(n("50", "20", "200", "20", "6", "0.5", "15")))
        run("MC80", MechAdvGeneral.inertia(n("1", "10", "200", "0", "0", "1500")))
        run("MC81", MechAdvGeneral.dragLift(n("25", "1.2", "0.3", "0", "2.2", "1500")))
        run("MC82", MechAdvGeneral.turbine(n("3", "8", "0.35", "1.2", "0.2", "10", "80", "200")))
        run("MC83", MechAdvGeneral.boardFeet(n("1", "6", "8", "10", "4")))
        run("MC84", MechAdvGeneral.cutList(n("2400", "3", "800", "3", "600", "4", "450", "2", "0", "0", "0", "0")))
        run("MC85", MechAdvGeneral.conePattern(n("300", "150", "200", "1")))
        run("MC86", MechAdvGeneral.viscosity(n("46", "870", "0")))
        run("MC87", MechAdvGeneral.reading(n("1", "23", "7", "0.02", "0")))
        run("MC88", MechAdvGeneral.robotArm(n("300", "200", "30", "45", "0", "0", "2")))
    }
}
