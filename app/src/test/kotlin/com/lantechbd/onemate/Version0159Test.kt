package com.lantechbd.onemate

import com.lantechbd.onemate.engine.ElectronicsAdv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class Version0159Test {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun value(rows: List<com.lantechbd.onemate.engine.EqRow>, label: String) = rows.first { it.label == label }.text
    private fun number(rows: List<com.lantechbd.onemate.engine.EqRow>, label: String) = rows.first { it.label == label }.numeric!!.replace("−", "-").toDouble()

    @Test fun partsAndPower() {
        assertEquals("820 Ω", value(ElectronicsAdv.bjtSwitch(n("100", "100", "5", "5", "12")).rows, "use (E24, next lower)"))
        assertEquals(0.238, number(ElectronicsAdv.schmitt(n("5", "10", "10", "100")).rows, "hysteresis (V)"), 0.001)
        assertEquals(0.7071, number(ElectronicsAdv.activeFilter(n("10", "10", "20", "10", "0")).rows, "Q"), 0.0001)
        assertEquals("buck (step-down)", value(ElectronicsAdv.buckBoost(n("12", "5", "2", "500", "30", "0")).rows, "converter"))
        assertEquals(41.667, number(ElectronicsAdv.buckBoost(n("12", "5", "2", "500", "30", "0")).rows, "duty (%)"), 0.001)
        assertEquals(6.5, number(ElectronicsAdv.heatsink(n("10", "125", "40", "1.5", "0.5", "0")).rows, "heatsink, at most (°C/W)"), 1e-9)
        // 0.33 µF on 230 V, 50 Hz gives about 20 mA: the dropper answer for 20 mA must be near that
        assertEquals(0.32, number(ElectronicsAdv.dropper(n("230", "50", "20", "12")).rows, "dropper capacitor (µF)"), 0.02)
    }

    @Test fun boardAndRadio() {
        assertEquals(1.367, number(ElectronicsAdv.traceWidth(n("3", "10", "1", "1")).rows, "width (mm)"), 0.001)
        assertEquals(49.0, number(ElectronicsAdv.impedance(n("1", "3", "1.6", "35", "4.5")).rows, "Z₀ (Ω)"), 0.1)
        assertEquals(16.61, number(ElectronicsAdv.attenuator(n("6", "50")).rows, "T pad: each series arm (Ω)"), 0.01)
        assertEquals(2.0, number(ElectronicsAdv.matching(n("100", "0", "50", "0")).rows, "VSWR"), 1e-9)
        assertEquals(105.19, number(ElectronicsAdv.linkBudget(n("14", "2", "2", "868", "5", "3", "-120")).rows, "free-space loss (dB)"), 0.01)
        assertEquals(56.576, number(ElectronicsAdv.lora(n("7", "125", "20", "1", "8", "1")).rows, "time on air (ms)"), 0.001)
        assertEquals(1318.912, number(ElectronicsAdv.lora(n("12", "125", "20", "1", "8", "1")).rows, "time on air (ms)"), 0.001)
    }

    @Test fun logicAndSensors() {
        assertEquals("BC + AC + AB", ElectronicsAdv.minimise(listOf(0, 0, 0, 1, 0, 1, 1, 1)))
        assertEquals("A'C' + AC", ElectronicsAdv.minimise(listOf(1, 1, 0, 0, 1, 1, 0, 0, 0, 0, 1, 1, 0, 0, 1, 1)))
        assertEquals("0", ElectronicsAdv.minimise(List(8) { 0 }))
        assertEquals("1", ElectronicsAdv.minimise(List(16) { 1 }))
        assertEquals("0x5B", value(ElectronicsAdv.sevenSegment(n("2", "5", "2", "10")).rows, "common cathode (bit 0 = a)"))
        assertEquals(100.0, number(ElectronicsAdv.pt100(n("100", "138.5055", "0")).rows, "temperature of the measured resistance (°C)"), 0.001)
        assertEquals(25.0, number(ElectronicsAdv.ntc(n("10000", "3950", "10000", "25")).rows, "temperature of the measured resistance (°C)"), 1e-6)
        assertEquals(6.0, number(ElectronicsAdv.pid(n("10", "2")).rows, "PID: Kp"), 1e-9)
        assertTrue(ElectronicsAdv.kmap3(n("0", "2", "0", "0", "0", "0", "0", "0")).rows.isEmpty())
    }
}
