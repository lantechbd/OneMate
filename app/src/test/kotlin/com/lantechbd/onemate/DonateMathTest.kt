package com.lantechbd.onemate

import com.lantechbd.onemate.engine.DonateMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** v0.1.457: the donation page. */
class DonateMathTest {
    @Test fun anyAmountCanBeTyped() {
        var s = ""
        for (k in listOf("0", "3", "3", "7")) s = DonateMath.typed(s, k)
        assertEquals("337", s)
        assertEquals(337L, DonateMath.amount(s))
        assertEquals("33", DonateMath.typed(s, "<"))
        assertEquals("", DonateMath.typed(s, "AC"))
        assertEquals("33700", DonateMath.typed(s, "00"))
        assertNull(DonateMath.amount(""))
        assertNull(DonateMath.amount("0"))
        assertEquals(7, (1..12).fold("") { a, _ -> DonateMath.typed(a, "9") }.length)
    }

    @Test fun onlyRealNumbersAreShown() {
        assertEquals("01712345678", DonateMath.number(" 01712-345678 "))
        assertEquals("01712345678", DonateMath.number("+8801712345678"))
        assertEquals("017123456789", DonateMath.number("017123456789"))
        assertNull(DonateMath.number(""))
        assertNull(DonateMath.number("12345"))
        assertEquals("01712-345678", DonateMath.shown("01712345678"))
    }

    @Test fun theAddressHoldsTheAmount() {
        assertEquals("https://a.com/d/?amount=337&method=bkash", DonateMath.address("https://a.com/d/?amount={amount}&method={method}", 337, "bkash"))
        assertEquals("https://a.com/d?amount=50", DonateMath.address("https://a.com/d", 50, "card"))
        assertEquals("https://a.com/d?x=1&amount=50", DonateMath.address("https://a.com/d?x=1", 50, "card"))
        assertNull(DonateMath.address("http://a.com/d", 50, "card"))
        assertNull(DonateMath.address("", 50, "card"))
        assertNull(DonateMath.address("https://a b.com", 50, "card"))
    }
}
