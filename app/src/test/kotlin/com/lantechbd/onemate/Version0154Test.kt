package com.lantechbd.onemate

import com.lantechbd.onemate.engine.Civil
import com.lantechbd.onemate.engine.Mechanical
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class Version0154Test {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun value(rows: List<com.lantechbd.onemate.engine.EqRow>, label: String) = rows.first { it.label == label }.text

    @Test fun mechanicalShopNumbers() {
        assertEquals("2.7", value(Mechanical.metalWeight(n("3", "3", "100", "10", "1000", "2")).rows, "kg per metre"))
        assertEquals("720", value(Mechanical.beltDrive(n("1440", "100", "200", "400")).rows, "driven rpm"))
        assertEquals("106", value(Mechanical.chainDrive(n("17", "34", "12.7", "500", "1000")).rows, "chain links to use (even)"))
        assertEquals("6.75", value(Mechanical.thread(n("8", "1.25")).rows, "tap drill (mm)"))
        assertEquals("50", value(Mechanical.boltCircle(n("100", "6", "0")).rows, "chord between holes (mm)"))
        assertEquals("clearance fit", value(Mechanical.fit(n("25", "0.021", "0", "25", "-0.007", "-0.020")).rows, "fit"))
        assertEquals("1", value(Mechanical.acTonnage(n("20", "2", "200", "100", "140")).rows, "size to use (ton)"))
        assertTrue(Mechanical.metalWeight(n("9", "1", "20", "0", "1000", "1")).rows.isEmpty())
    }

    @Test fun civilQuantities() {
        assertEquals("1300", value(Civil.bricks(n("10", "3", "240", "115", "70", "10", "4", "5")).rows, "bricks"))
        assertEquals("1.92", value(Civil.members(n("4", "0.4", "0.4", "3", "1", "2", "4")).rows, "concrete total (m³)"))
        assertEquals("37", value(Civil.tiles(n("4", "3", "600", "600", "3", "10", "4")).rows, "tiles with waste"))
        assertEquals("3000", value(Civil.waterTank(n("1", "2", "1.5", "1", "100", "5", "135")).rows, "water (litres)"))
        assertEquals("18", value(Civil.stairs(n("3000", "170", "0")).rows, "risers"))
        assertEquals("4880", value(Civil.barCutting(n("5000", "12", "0", "2", "2", "0")).rows, "cutting length (mm)"))
        assertEquals("5000", value(Civil.irregularLand(n("4", "2", "0", "0", "100", "0", "100", "50", "0", "50", "0", "0", "0", "0", "0", "0")).rows, "area (ft²)"))
        assertEquals("8 ft 3 in", value(Civil.feetInches(n("5", "8", "2", "7")).rows, "feet and inches"))
        assertNotNull(Civil.irregularLand(n("2", "1", "0", "0", "1", "0", "0", "0", "0", "0", "0", "0", "0", "0", "0", "0")).note)
    }
}
