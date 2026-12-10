package com.lantechbd.onemate

import com.lantechbd.onemate.engine.AmountShort
import org.junit.Assert.assertEquals
import org.junit.Test

class Version087Test {
    @Test fun smallTotalStaysAsItIs() {
        assertEquals("12500", AmountShort.compact("12500"))
        assertEquals("999999999", AmountShort.compact("999999999"))
    }

    @Test fun veryLongTotalIsShortened() {
        assertEquals("8.9 \u00D7 10\u00B9\u2078", AmountShort.compact("8900000000000000000"))
        assertEquals("1 \u00D7 10\u00B9\u2070", AmountShort.compact("10000000000"))
        assertEquals("1.23 \u00D7 10\u00B9\u00B9", AmountShort.compact("123456789012"))
    }

    @Test fun negativeAndOddInput() {
        assertEquals("\u22122.5 \u00D7 10\u2079", AmountShort.compact("-2500000000"))
        assertEquals("abc", AmountShort.compact("abc"))
    }
}
