package com.lantechbd.onemate

import com.lantechbd.onemate.engine.Electrical
import com.lantechbd.onemate.engine.SettingsSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class Version0149Test {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun value(rows: List<com.lantechbd.onemate.engine.EqRow>, label: String) = rows.first { it.label == label }.text

    @Test fun moreButtonColourTravelsWithTheAccount() {
        assertEquals("0", SettingsSpec.defaults()["moreColor"])
        assertEquals("9", SettingsSpec.sanitize(mapOf("moreColor" to "99"))["moreColor"])
    }

    @Test fun cableComesFromTheVoltageDrop() {
        val r = Electrical.cableSize(n("32", "30", "230", "3"))
        assertEquals("6 mm²", value(r.rows, "Cu 1-phase use"))
        assertEquals("10 mm²", value(r.rows, "Al 1-phase use"))
        assertNotNull(r.note)
    }

    @Test fun breakerIsTheNextSizeAboveOneAndAQuarter() {
        assertEquals("20 A", value(Electrical.breaker(n("3000", "230", "0.9")).rows, "MCB 1-phase"))
        assertEquals(16.0, Electrical.nextSize(Electrical.BREAKER_SIZES, 16.0)!!, 0.0)
        assertTrue(Electrical.breaker(n("0", "230", "0.9")).rows.isEmpty())
    }

    @Test fun billBackupAndGenerator() {
        assertEquals("2295", value(Electrical.bill(n("1500", "6", "30", "8.5")).rows, "cost total"))
        assertEquals("5.44", value(Electrical.backup(n("12", "200", "2", "600", "85", "80")).rows, "backup (h)"))
        assertEquals("12", value(Electrical.generator(n("5000", "3000", "0.8", "20")).rows, "generator (kVA)"))
    }

    @Test fun wrongValuesGiveANote() {
        assertTrue(Electrical.pfCapacitor(n("100", "0.95", "0.7", "400", "50")).rows.isEmpty())
        assertTrue(Electrical.awg(n("50")).rows.isEmpty())
        assertTrue(Electrical.solar(n("10", "30", "20", "550", "0", "1")).rows.isEmpty())
    }
}
