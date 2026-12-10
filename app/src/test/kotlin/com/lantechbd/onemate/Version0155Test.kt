package com.lantechbd.onemate

import com.lantechbd.onemate.engine.Agri
import com.lantechbd.onemate.engine.Medical
import com.lantechbd.onemate.engine.ProgText
import com.lantechbd.onemate.engine.Programmer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class Version0155Test {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun value(rows: List<com.lantechbd.onemate.engine.EqRow>, label: String) = rows.first { it.label == label }.text

    @Test fun farmNumbers() {
        assertEquals(0.1335462619, Agri.hectares(1.0, 2)!!, 1e-9)
        assertEquals("33", value(Agri.localUnits(n("1", "1")).rows, "decimal"))
        assertEquals("100", value(Agri.npk(n("1", "4", "100", "46", "60")).rows, "TSP (kg)"))
        assertEquals("500", value(Agri.pumping(n("1", "4", "50", "10", "60")).rows, "water on the field (m³)"))
        assertEquals("20", value(Agri.sprayMix(n("33", "1", "400", "16", "500")).rows, "product per tank (mL or g)"))
        assertEquals(13.7, Agri.wetBulb(20.0, 50.0), 0.05)
        assertEquals("1.7", value(Agri.fcr(n("3400", "1000", "2.0", "35", "96")).rows, "FCR"))
        assertEquals("11 Oct 2026", value(Agri.dueDate(n("1", "1", "1", "2026")).rows, "due"))
        assertEquals("10", value(Agri.timber(n("1", "48", "0", "10", "1")).rows, "quarter-girth volume (cft)"))
        assertEquals("crop 2", value(Agri.compareCrops(n("60000", "5000", "28", "4", "90000", "25000", "12", "3", "0", "0", "0", "0")).rows, "most profit"))
        assertTrue(Agri.seed(n("1", "9", "40", "80", "98")).rows.isEmpty())
        assertTrue(Agri.splitDoses(n("100", "50", "25", "20", "0")).rows.isEmpty())
    }

    @Test fun medicalScores() {
        assertEquals("normal", value(Medical.bmi(n("70", "170", "1")).rows, "WHO class"))
        assertEquals("1617.5", value(Medical.bmr(n("70", "170", "30", "1", "2")).rows, "BMR, Mifflin-St Jeor (kcal/day)"))
        assertEquals("91.6915", value(Medical.egfr(n("1.0", "50", "1", "70")).rows, "eGFR, CKD-EPI 2021 (mL/min/1.73 m²)"))
        assertEquals("120", value(Medical.sugarFat(n("0", "0", "0", "200", "50", "150")).rows, "LDL, Friedewald (mg/dL)"))
        assertEquals("12", value(Medical.gcs(n("3", "4", "5")).rows, "GCS"))
        assertEquals(listOf(2, 1, 0, 1, 2, 0, 1), Medical.news2Parts(22.0, 94.0, false, 105.0, 112.0, true, 38.5))
        assertEquals("8 Jun 2027", value(Medical.pregnancy(n("1", "9", "2026", "8", "12", "2026")).rows, "due date"))
        assertEquals("7", value(Medical.apgar(n("2", "1", "2", "1", "1")).rows, "APGAR"))
        assertTrue(Medical.muac(n("12", "70")).rows.isEmpty())
        // Every medical answer carries the caution
        assertTrue(Medical.gcs(n("4", "5", "6")).note!!.contains("not a diagnosis"))
    }

    @Test fun programmerTools() {
        assertEquals("1111 1110", value(Programmer.bitBoard(n("-2", "8")).rows, "bits"))
        assertEquals("3  0x03", value(Programmer.shiftRotate(n("129", "1", "8")).rows, "rotate left"))
        assertEquals("192.168.1.191", value(Programmer.subnet(n("192", "168", "1", "130", "26")).rows, "broadcast"))
        assertEquals("62", value(Programmer.subnet(n("192", "168", "1", "130", "26")).rows, "usable hosts"))
        assertEquals("2023-11-14 22:13:20", value(Programmer.unixToDate(n("1700000000", "6")).rows, "UTC"))
        assertEquals("1700000000", value(Programmer.dateToUnix(n("2023", "11", "15", "4", "13", "20", "6")).rows, "Unix time (s)"))
        assertEquals("#FFB020", value(Programmer.rgb(n("255", "176", "32")).rows, "hex"))
        assertEquals("SGVsbG8=", value(ProgText.encode("Hello").rows, "Base64"))
        assertEquals("Hello", value(ProgText.decode("SGVsbG8=").rows, "from Base64"))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", value(ProgText.hash("abc").rows, "SHA-256"))
        assertEquals("352441c2", value(ProgText.hash("abc").rows, "CRC-32"))
        assertEquals("255, 176, 32", value(ProgText.hexColour("#FFB020").rows, "RGB"))
        assertTrue(ProgText.hexColour("#GG").rows.isEmpty())
    }
}
