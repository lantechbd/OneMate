package com.lantechbd.onemate

import com.lantechbd.onemate.engine.Electronics
import com.lantechbd.onemate.engine.Medical
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class Version0157Test {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun value(rows: List<com.lantechbd.onemate.engine.EqRow>, label: String) = rows.first { it.label == label }.text

    @Test fun whoWeightForAge() {
        // WHO simplified field tables: boys at birth and at 60 months, girls at 12 months
        assertEquals(listOf(2.1, 2.5, 3.3, 4.4, 5.0), Medical.weightForAgeRow(0, 1))
        assertEquals(listOf(12.4, 14.1, 18.3, 24.2, 27.9), Medical.weightForAgeRow(60, 1))
        assertEquals(listOf(6.3, 7.0, 8.9, 11.5, 13.1), Medical.weightForAgeRow(12, 2))
        assertEquals("underweight (below −2 SD)", value(Medical.weightForAge(n("24", "1", "9.5")).rows, "weight-for-age"))
        assertEquals("in the normal range (−2 SD to +2 SD)", value(Medical.weightForAge(n("24", "2", "11.5")).rows, "weight-for-age"))
        assertTrue(Medical.weightForAge(n("61", "1", "15")).rows.isEmpty())
    }

    @Test fun whoHeightAndWeightForHeight() {
        assertEquals(listOf(44.2, 46.1, 49.9, 53.7, 55.6), Medical.heightForAgeRow(0, 1))
        assertEquals(listOf(95.2, 99.9, 109.4, 118.9, 123.7), Medical.heightForAgeRow(60, 2))
        assertEquals(listOf(7.5, 8.1, 9.5, 11.3, 12.3), Medical.weightForHeightRow(75.0, 1, false))
        assertEquals(listOf(17.3, 18.9, 22.8, 28.0, 31.2), Medical.weightForHeightRow(120.0, 2, true))
        assertTrue(Medical.weightForHeightRow(44.0, 1, false) == null)
        assertEquals("stunted (below −2 SD)", value(Medical.heightForAge(n("24", "1", "80", "2")).rows, "height-for-age"))
        assertEquals("wasting (below −2 SD)", value(Medical.weightForHeight(n("1", "75", "7.8", "1")).rows, "weight-for-length"))
        assertEquals("in the normal range (−2 SD to +2 SD)", value(Medical.weightForHeight(n("2", "100.2", "15", "2")).rows, "weight-for-height"))
        assertTrue(Medical.weightForHeight(n("1", "130", "20", "2")).rows.isEmpty())
    }

    @Test fun electronicsInFull() {
        assertEquals("4.7 kΩ ± 5 %", value(Electronics.colourBands(n("4", "4", "7", "2", "10", "0")).rows, "value"))
        assertEquals("10 kΩ ± 1 %", value(Electronics.colourBands(n("5", "1", "0", "0", "2", "1")).rows, "value"))
        assertTrue(Electronics.colourBands(n("4", "0", "7", "2", "10", "0")).rows.isEmpty())
        assertEquals("50", value(Electronics.combine(n("1", "100", "100", "0", "0")).rows, "parallel"))
        assertEquals("200", value(Electronics.combine(n("2", "100", "100", "0", "0")).rows, "parallel"))
        assertEquals("1", value(Electronics.rcRl(n("1000", "1", "0")).rows, "RC: τ (ms)"))
        assertEquals("11.1", value(Electronics.batteryPack(n("3.7", "2000", "3", "2", "500", "85")).rows, "pack voltage (V)"))
        assertEquals("6.8", value(Electronics.batteryPack(n("3.7", "2000", "3", "2", "500", "85")).rows, "run time (hours)"))
    }
}
