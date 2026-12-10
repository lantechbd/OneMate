package com.lantechbd.onemate

import com.lantechbd.onemate.engine.Electronics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class Version0153Test {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun value(rows: List<com.lantechbd.onemate.engine.EqRow>, label: String) = rows.first { it.label == label }.text

    @Test fun chipCodesAreRead() {
        assertEquals("4700", value(Electronics.smdResistor(n("472")).rows, "Ω"))
        assertEquals("1 %", value(Electronics.smdResistor(n("1002")).rows, "usual tolerance"))
        assertEquals("100", value(Electronics.capacitorCode(n("104")).rows, "nF"))
        assertEquals("4.7", value(Electronics.capacitorCode(n("479")).rows, "pF"))
        assertEquals("4.7", value(Electronics.inductorCode(n("472")).rows, "mH"))
        assertTrue(Electronics.smdResistor(n("12345")).rows.isEmpty())
    }

    @Test fun eSeriesGivesNeighbours() {
        assertEquals("4.7 kΩ", value(Electronics.eSeries(n("4800", "24")).rows, "nearest"))
        assertEquals("5.1 kΩ", value(Electronics.eSeries(n("4800", "24")).rows, "next higher"))
        assertEquals(96, Electronics.series(96)!!.size)
        assertEquals(9.76, Electronics.series(96)!!.last(), 0.0)
        assertTrue(Electronics.eSeries(n("100", "7")).rows.isEmpty())
    }

    @Test fun timerOpAmpRegulatorAndZener() {
        assertEquals("11", value(Electronics.timer555(n("1", "10", "10")).rows, "monostable pulse (ms)"))
        assertEquals("11", value(Electronics.opAmp(n("100", "10", "0.5")).rows, "non-inverting gain"))
        assertEquals("5.036", value(Electronics.regulator(n("240", "720", "0", "0", "0")).rows, "LM317 Vout (V)"))
        assertEquals("1488", value(Electronics.regulator(n("240", "0", "9", "0", "0")).rows, "R2 for wanted V (Ω)"))
        assertEquals("430 Ω", value(Electronics.zener(n("12", "5.1", "10", "5")).rows, "Rs to use (E24)"))
        assertTrue(Electronics.zener(n("3", "5.1", "10", "5")).rows.isEmpty())
    }

    @Test fun gaugeAndPinout() {
        assertEquals("24", value(Electronics.wireGauge(n("0.5")).rows, "nearest AWG"))
        assertEquals("25", value(Electronics.wireGauge(n("0.5")).rows, "nearest SWG"))
        assertEquals("orange", value(Electronics.pinout(n("4")).rows, "pin 2"))
        assertNotNull(Electronics.pinout(n("99")).note)
    }
}
