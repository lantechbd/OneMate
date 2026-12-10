package com.lantechbd.onemate

import com.lantechbd.onemate.data.KhataEntry
import com.lantechbd.onemate.data.KhataMath
import com.lantechbd.onemate.ui.khataAmountFrom
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class KhataMathTest {
    private fun entry(gave: Boolean, amount: String) =
        KhataEntry("id", "c", gave, amount, "", "", "", "", 0L, 0L)

    @Test fun creditAddsAndPaymentSubtracts() {
        val list = listOf(entry(true, "3000"), entry(true, "2600.50"), entry(false, "2000"))
        assertEquals(0, BigDecimal("3600.50").compareTo(KhataMath.balance(list)))
    }

    @Test fun overpaymentGivesNegativeBalance() {
        assertEquals(-1, KhataMath.balance(listOf(entry(true, "100"), entry(false, "150"))).signum())
    }

    @Test fun calculatorResultBecomesPlainAmount() {
        assertEquals("5600", khataAmountFrom("5,600"))
        assertEquals("3.5", khataAmountFrom("−3.5"))
        assertEquals("", khataAmountFrom("Error"))
    }
}
