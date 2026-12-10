package com.lantechbd.onemate

import com.lantechbd.onemate.engine.EqResult
import com.lantechbd.onemate.engine.ProgAdv
import com.lantechbd.onemate.engine.ProgText2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** Value checks and example runs of the Programmer tools added in v0.1.176. */
class Version0176Test {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun txt(r: EqResult, label: String) = r.rows.firstOrNull { it.label.startsWith(label) }?.text ?: throw AssertionError("no row $label in " + r.rows.map { it.label } + " " + r.note)
    private fun num(r: EqResult, label: String) = r.rows.first { it.label.startsWith(label) }.numeric!!.toDouble()
    private fun ok(code: String, r: EqResult) = assertTrue(code + " " + r.note, r.rows.isNotEmpty())

    @Test fun floatBits() {
        assertEquals("0x3DCCCCCD", txt(ProgAdv.ieee(n("0.1", "32")), "hex"))
        assertEquals("0x3FB999999999999A", txt(ProgAdv.ieee(n("0.1", "64")), "hex"))
        assertEquals("0x3C00", txt(ProgAdv.ieee(n("1", "16")), "hex"))
        assertEquals("0xC000", txt(ProgAdv.ieee(n("-2", "16")), "hex"))
        assertEquals("0x7C00", txt(ProgAdv.ieee(n("70000", "16")), "hex"))
    }

    @Test fun numberCodesAndFixed() {
        val c = ProgAdv.numberCodes(n("-37", "8"))
        assertTrue(txt(c, "two's").startsWith("1101 1011"))
        assertTrue(txt(c, "one's").startsWith("1101 1010"))
        assertEquals("0011 0111", txt(c, "BCD"))
        assertEquals("0x2666", txt(ProgAdv.fixedPoint(n("0.3", "0", "15")), "hex"))
        assertTrue(ProgAdv.numberCodes(n("200", "8")).rows.isEmpty())
    }

    @Test fun mcuMath() {
        val u = ProgAdv.uartBaud(n("16", "115200"))
        assertEquals(8.0, num(u, "normal (16 samples): UBRR"), 0.0)
        assertEquals(1024.0, num(ProgAdv.adc(n("10", "5", "0", "0")), "steps"), 0.0)
        assertEquals(0.0048828125, num(ProgAdv.adc(n("10", "5", "0", "0")), "one step (V)"), 1e-12)
        assertTrue(txt(ProgAdv.canBit(n("16", "500", "87.5")), "best").contains("sample point 87.5"))
        assertEquals(10.0, num(ProgAdv.uartFrame(n("9600", "8", "0", "1", "10")), "bits in one frame"), 0.0)
    }

    @Test fun tablesAndSizes() {
        assertTrue(txt(ProgAdv.cacheSplit(n("32", "32", "64", "4", "123456")), "tag value").startsWith("15"))
        assertEquals(200.0, num(ProgAdv.downloadTime(n("500", "20", "0")), "seconds"), 1e-9)
        assertTrue(txt(ProgAdv.screenSize(n("1080", "2400", "6.5")), "aspect ratio").contains("9 : 20"))
        assertEquals("OK", txt(ProgAdv.httpCode(n("200")), "meaning"))
    }

    @Test fun expressionAndFlags() {
        val r = ProgText2.expression("u8: 200 + 100")
        assertEquals("44", txt(r, "in u8")); assertEquals("1", txt(r, "carry"))
        assertEquals("8", txt(ProgText2.expression("0xFF & (1 << 3)"), "exact result"))
        assertEquals("1", txt(ProgText2.expression("i8: 100 + 100"), "overflow"))
        assertTrue(ProgText2.expression("1 / 0").rows.isEmpty())
    }

    @Test fun ipv6AndChmodAndCron() {
        val r = ProgText2.ipv6("2001:0db8:0000:0000:0000:0000:0000:0001/64")
        assertEquals("2001:db8::1", txt(r, "shortest")); assertEquals("2001:db8::/64", txt(r, "network"))
        assertEquals("rwxr-xr-x", txt(ProgText2.chmod("755"), "symbolic")); assertEquals("640", txt(ProgText2.chmod("rw-r-----"), "octal"))
        assertTrue(txt(ProgText2.cron("*/15 9-17 * * 1-5"), "minute").contains("15"))
        assertTrue(ProgText2.cron("* * * *").rows.isEmpty())
    }

    @Test fun logicAndNumbers() {
        val t = ProgText2.truthTable("a & !b | c")
        assertEquals("1, 3, 4, 5, 7", txt(t, "minterms"))
        assertEquals("AB' + C", txt(t, "smallest").split(" + ").sorted().joinToString(" + "))
        assertEquals("2 × 3 × 7", txt(ProgText2.bigNumber("42"), "prime factors"))
        assertTrue(txt(ProgText2.bigNumber("600851475143"), "prime factors").contains("6857"))
        assertTrue(txt(ProgText2.bigNumber("1000000007"), "prime").startsWith("yes"))
    }

    @Test fun checksumsAndEncodings() {
        assertTrue(txt(ProgText2.checksums("01 03 00 00 00 0A"), "Modbus RTU frame").endsWith("C5 CD"))
        assertEquals("0x29B1", txt(ProgText2.checksums("31 32 33 34 35 36 37 38 39"), "CRC-16 CCITT-FALSE"))
        assertEquals("0xCBF43926", txt(ProgText2.checksums("31 32 33 34 35 36 37 38 39"), "CRC-32"))
        assertEquals("0110011", txt(ProgText2.hamming("1011"), "code word"))
        assertEquals("MZXW6===", txt(ProgText2.base32Html("foo"), "Base32 of the text"))
        assertEquals("00:1A:2B:3C:4D:5E", txt(ProgText2.mac("001a.2b3c.4d5e"), "colon"))
        assertEquals("f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8", txt(ProgText2.hmac("key\nThe quick brown fox jumps over the lazy dog"), "HMAC-SHA256"))
    }

    @Test fun everyExampleAnswers() {
        ok("jwt", ProgText2.jwt("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIiwiZXhwIjoxNzAwMDAwMDAwfQ.abc"))
        ok("gen", ProgText2.generate("")); ok("gen2", ProgText2.generate("24"))
        ok("json", ProgText2.json("{\"a\":[1,2,{\"b\":null}],\"c\":\"x\"}")); assertTrue(ProgText2.json("{\"a\":").rows.isEmpty())
        ok("pw", ProgText2.passwordStrength("Tr0ub4dor&3")); ok("csv", ProgText2.csvToJson("name,age\nRahim,30\n\"Karim, K\",25"))
        ok("typelimits", ProgAdv.typeLimits(n("32"))); ok("port", ProgAdv.portName(n("443"))); ok("sine", ProgAdv.sineTable(n("32", "8", "0")))
        ok("bigo", ProgAdv.bigO(n("1000000", "1000000000"))); ok("timer", ProgAdv.timerPwm(n("16", "1000", "16", "1"))); ok("bus", ProgAdv.busTiming(n("400000", "4", "3.3", "100", "300", "8")))
    }
}
