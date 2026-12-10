package com.lantechbd.onemate

import com.lantechbd.onemate.engine.NumberFormat
import com.lantechbd.onemate.engine.SettingsSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Version097Test {
    @Test fun autoRotateAndDigitsAreKnownSettings() {
        val keys = SettingsSpec.ITEMS.map { it.key }
        assertTrue("autoRotate" in keys)
        assertTrue("digits" in keys)
    }

    @Test fun displayDigitsLimitsResult() {
        val old = NumberFormat.displayDigits
        try {
            NumberFormat.displayDigits = 10
            val shown = NumberFormat.format(java.math.BigDecimal.ONE.divide(java.math.BigDecimal(3), java.math.MathContext(30)))
            assertEquals(10, shown.count { it.isDigit() } - 1)
        } finally { NumberFormat.displayDigits = old }
    }
}
