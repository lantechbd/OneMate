package com.lantechbd.onemate

import com.lantechbd.onemate.engine.ElectricalAdv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class Version0156Test {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun value(rows: List<com.lantechbd.onemate.engine.EqRow>, label: String) = rows.first { it.label == label }.text

    @Test fun circuits() {
        assertEquals("10", value(ElectricalAdv.deltaToStar(n("30", "30", "30")).rows, "Ra (Ω)"))
        assertEquals("30", value(ElectricalAdv.starToDelta(n("10", "10", "10")).rows, "Rab (Ω)"))
        assertEquals("4", value(ElectricalAdv.thevenin(n("12", "6", "3", "2")).rows, "Vth (V)"))
        assertEquals("100", value(ElectricalAdv.rcTransient(n("12", "1000", "100", "100")).rows, "time constant τ (ms)"))
        assertEquals("20", value(ElectricalAdv.unbalance(n("10", "12", "8")).rows, "unbalance (%)"))
    }

    @Test fun machinesAndProtection() {
        assertEquals("1500", value(ElectricalAdv.motorSpeed(n("4", "50", "1440", "7.5", "0", "0", "0")).rows, "synchronous speed (rpm)"))
        assertEquals("4", value(ElectricalAdv.motorSpeed(n("4", "50", "1440", "7.5", "0", "0", "0")).rows, "slip (%)"))
        assertEquals("5.5 kW", value(ElectricalAdv.pumpMotor(n("10", "30", "65", "88", "15")).rows, "motor to use"))
        assertEquals("12.5", value(ElectricalAdv.shortCircuit(n("500", "400", "4", "0", "0")).rows, "fault level (MVA)"))
        assertEquals("50 mm²", value(ElectricalAdv.cableHeat(n("10000", "0.2", "115", "0", "1", "1")).rows, "use"))
        assertEquals("1.4375", value(ElectricalAdv.earthLoop(n("230", "32", "5", "0", "0", "0")).rows, "largest loop impedance (Ω)"))
        assertEquals(0.297, ElectricalAdv.idmt(n("100", "1000", "0.1", "1")).rows.first { it.label == "operating time (s)" }.text.toDouble(), 0.001)
        assertTrue(ElectricalAdv.idmt(n("100", "90", "0.1", "1")).rows.isEmpty())
    }

    @Test fun energyAndSystem() {
        assertEquals("12", value(ElectricalAdv.lighting(n("6", "5", "300", "2000", "0.5", "0.8", "18")).rows, "lamps"))
        assertEquals("use 6 to 11 panels", value(ElectricalAdv.strings(n("600", "200", "49.5", "41.5", "-0.28", "5", "70")).rows, "string"))
        assertEquals("4", value(ElectricalAdv.batteryBank(n("1000", "5", "24", "80", "90", "12", "200")).rows, "batteries"))
        assertEquals("1.21", value(ElectricalAdv.perUnit(n("100", "11", "0", "0", "0")).rows, "base impedance (Ω)"))
        assertEquals(3.46, ElectricalAdv.loadFlow(n("11", "1", "2", "2000", "1000")).rows.first { it.label == "voltage drop (%)" }.text.toDouble(), 0.01)
        // A load the line cannot carry gives a note, not a wrong voltage
        assertTrue(ElectricalAdv.loadFlow(n("0.4", "1", "2", "2000", "1000")).rows.isEmpty())
        assertEquals("5", value(ElectricalAdv.scaling(n("12", "4", "20", "0", "10", "7.5")).rows, "value"))
        assertEquals("IP65", value(ElectricalAdv.ipCode(n("6", "5")).rows, "code"))
    }
}
