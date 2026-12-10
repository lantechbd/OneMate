package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.BigInteger

/** Number tools of the Programmer mode (catalog P1, P2, P10, P12, P13): bits, shifts, subnets, Unix time and colours. */
object Programmer {
    private fun fail(n: String) = ModeFmt.fail(n)
    private fun r(l: String, d: Double) = ModeFmt.r(l, d)
    private fun text(l: String, v: String) = ModeFmt.text(l, v)
    private fun whole(x: BigDecimal): BigInteger? = try { x.toBigIntegerExact() } catch (e: ArithmeticException) { null }
    private fun big(l: String, x: BigInteger) = ToolFmt.row(l, BigDecimal(x))

    private fun width(x: BigDecimal): Int? = when (x.toInt()) { 8 -> 8; 16 -> 16; 32 -> 32; 64 -> 64; else -> null }
    private const val BAD_WIDTH = "Bits must be 8, 16, 32 or 64"
    private fun mask(bits: Int): BigInteger = BigInteger.ONE.shiftLeft(bits).subtract(BigInteger.ONE)
    private fun hex(x: BigInteger, bits: Int) = "0x" + x.toString(16).uppercase().padStart(bits / 4, '0')
    private fun signed(x: BigInteger, bits: Int): BigInteger = if (x.testBit(bits - 1)) x.subtract(BigInteger.ONE.shiftLeft(bits)) else x

    /** A value as bits in groups of four, most significant first. */
    fun bitText(x: BigInteger, bits: Int): String = x.toString(2).padStart(bits, '0').chunked(4).joinToString(" ")

    /** P1: the bits of a whole number (v = value, bits). */
    fun bitBoard(v: List<BigDecimal>): EqResult {
        val n = whole(v[0]) ?: return fail("Type a whole number")
        val bits = width(v[1]) ?: return fail(BAD_WIDTH)
        val lo = BigInteger.ONE.shiftLeft(bits - 1).negate()
        if (n < lo || n > mask(bits)) return fail("The number does not fit in $bits bits")
        val u = n.and(mask(bits))
        val rows = arrayListOf(text("bits", bitText(u, bits)), text("hex", hex(u, bits)), text("octal", "0o" + u.toString(8)), big("unsigned", u), big("signed", signed(u, bits)), r("bits set", u.bitCount().toDouble()))
        if (u.signum() != 0) { rows += r("highest set bit", (u.bitLength() - 1).toDouble()); rows += r("lowest set bit", u.lowestSetBit.toDouble()) }
        return EqResult(rows, "Bit 0 is the rightmost bit. A minus number is shown in two's complement")
    }

    /** P2: shifts and rotations (v = value, places, bits). */
    fun shiftRotate(v: List<BigDecimal>): EqResult {
        val n = whole(v[0]) ?: return fail("Type a whole number")
        val k = v[1].toInt()
        val bits = width(v[2]) ?: return fail(BAD_WIDTH)
        if (n < BigInteger.ONE.shiftLeft(bits - 1).negate() || n > mask(bits)) return fail("The number does not fit in $bits bits")
        if (k < 0 || k >= bits) return fail("Places must be from 0 to ${bits - 1}")
        val m = mask(bits)
        val u = n.and(m)
        fun line(l: String, x: BigInteger) = text(l, x.toString() + "  " + hex(x, bits))
        val rol = u.shiftLeft(k).or(u.shiftRight(bits - k)).and(m)
        val ror = u.shiftRight(k).or(u.shiftLeft(bits - k)).and(m)
        return EqResult(
            listOf(
                line("<< $k", u.shiftLeft(k).and(m)), line(">>> $k (zero fill)", u.shiftRight(k)), line(">> $k (keeps the sign)", signed(u, bits).shiftRight(k).and(m)),
                line("rotate left", rol), line("rotate right", ror), text("bits", bitText(u, bits)),
            ),
            "Answers are shown unsigned with their hex form; bits that leave the width are dropped",
        )
    }

    /** P2: bit masks of two numbers (v = A, B, bit number, bits). */
    fun bitMask(v: List<BigDecimal>): EqResult {
        val a0 = whole(v[0]) ?: return fail("Type whole numbers")
        val b0 = whole(v[1]) ?: return fail("Type whole numbers")
        val k = v[2].toInt()
        val bits = width(v[3]) ?: return fail(BAD_WIDTH)
        val m = mask(bits)
        if (a0.signum() < 0 || b0.signum() < 0 || a0 > m || b0 > m) return fail("A and B must be from 0 to ${m}")
        if (k < 0 || k >= bits) return fail("The bit number must be from 0 to ${bits - 1}")
        fun line(l: String, x: BigInteger) = text(l, x.toString() + "  " + hex(x, bits))
        val bit = BigInteger.ONE.shiftLeft(k)
        return EqResult(
            listOf(
                line("A AND B", a0.and(b0)), line("A OR B", a0.or(b0)), line("A XOR B", a0.xor(b0)), line("NOT A", a0.xor(m)), line("A AND NOT B", a0.and(b0.xor(m))),
                text("bit $k of A", if (a0.testBit(k)) "1" else "0"), line("A with bit $k set", a0.or(bit)), line("A with bit $k cleared", a0.and(bit.xor(m))), line("A with bit $k flipped", a0.xor(bit)),
            ),
            null,
        )
    }

    private fun ip(x: Long) = "${(x shr 24) and 255}.${(x shr 16) and 255}.${(x shr 8) and 255}.${x and 255}"

    /** P10: an IPv4 subnet (v = the four parts of the address, prefix length). */
    fun subnet(v: List<BigDecimal>): EqResult {
        val p = (0..3).map { v[it].toInt() }; val len = v[4].toInt()
        if (p.any { it !in 0..255 } || (0..3).any { v[it].scale() > 0 && v[it].stripTrailingZeros().scale() > 0 }) return fail("Each part of the address is a whole number from 0 to 255")
        if (len !in 0..32) return fail("The prefix is from 0 to 32")
        val addr = (p[0].toLong() shl 24) or (p[1].toLong() shl 16) or (p[2].toLong() shl 8) or p[3].toLong()
        val maskBits = if (len == 0) 0L else (0xFFFFFFFFL shl (32 - len)) and 0xFFFFFFFFL
        val net = addr and maskBits
        val bc = net or (maskBits xor 0xFFFFFFFFL)
        val total = 1L shl (32 - len)
        val hosts = when (len) { 32 -> 1L; 31 -> 2L; else -> total - 2 }
        val first = when (len) { 32, 31 -> net; else -> net + 1 }
        val last = when (len) { 32 -> net; 31 -> bc; else -> bc - 1 }
        val kind = when {
            p[0] == 10 || (p[0] == 172 && p[1] in 16..31) || (p[0] == 192 && p[1] == 168) -> "private"
            p[0] == 127 -> "loopback"; p[0] == 169 && p[1] == 254 -> "link-local"; p[0] == 100 && p[1] in 64..127 -> "carrier NAT (shared)"; p[0] in 224..239 -> "multicast"; p[0] >= 240 -> "reserved"; else -> "public"
        }
        return EqResult(
            listOf(
                text("network", ip(net) + "/" + len), text("mask", ip(maskBits)), text("wildcard", ip(maskBits xor 0xFFFFFFFFL)), text("broadcast", ip(bc)),
                text("first host", ip(first)), text("last host", ip(last)), r("usable hosts", hosts.toDouble()), r("addresses", total.toDouble()), text("kind", kind),
            ),
            if (len >= 31) "A /31 is a point-to-point link with two addresses; a /32 is one host" else null,
        )
    }

    private val DAYS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    /** P12: a Unix time as a date (v = Unix time in seconds or milliseconds, hours ahead of UTC). */
    fun unixToDate(v: List<BigDecimal>): EqResult {
        val raw = whole(v[0]) ?: return fail("Type the Unix time as a whole number")
        val off = v[1].toDouble()
        if (off < -12.0 || off > 14.0) return fail("The UTC offset is from −12 to 14 hours")
        if (raw.abs() > BigInteger.valueOf(99_999_999_999_999L)) return fail("That number is too large")
        val millis = Math.abs(raw.toLong()) >= 100_000_000_000L
        val sec = if (millis) Math.floorDiv(raw.toLong(), 1000L) else raw.toLong()
        val utc = java.time.LocalDateTime.ofEpochSecond(sec, 0, java.time.ZoneOffset.UTC)
        val local = utc.plusSeconds(Math.round(off * 3600.0))
        fun show(t: java.time.LocalDateTime) = "%04d-%02d-%02d %02d:%02d:%02d".format(java.util.Locale.ROOT, t.year, t.monthValue, t.dayOfMonth, t.hour, t.minute, t.second)
        return EqResult(listOf(text("UTC", show(utc)), text("local", show(local)), text("day", DAYS[local.dayOfWeek.value - 1]), r("seconds", sec.toDouble()), r("days since 1970", Math.floorDiv(sec, 86400L).toDouble())), if (millis) "Read as milliseconds (13 digits)" else "Local time uses the offset you typed (Bangladesh is 6)")
    }

    /** P12: a date as a Unix time (v = year, month, day, hour, minute, second, hours ahead of UTC). */
    fun dateToUnix(v: List<BigDecimal>): EqResult {
        val off = v[6].toDouble()
        if (off < -12.0 || off > 14.0) return fail("The UTC offset is from −12 to 14 hours")
        val t = try { java.time.LocalDateTime.of(v[0].toInt(), v[1].toInt(), v[2].toInt(), v[3].toInt(), v[4].toInt(), v[5].toInt()) } catch (e: java.time.DateTimeException) { return fail("That date or time does not exist") }
        if (t.year < 1 || t.year > 9999) return fail("The year is from 1 to 9999")
        val sec = t.toEpochSecond(java.time.ZoneOffset.UTC) - Math.round(off * 3600.0)
        return EqResult(listOf(big("Unix time (s)", BigInteger.valueOf(sec)), big("Unix time (ms)", BigInteger.valueOf(sec).multiply(BigInteger.valueOf(1000L))), text("hex", "0x" + java.lang.Long.toHexString(sec).uppercase()), text("day", DAYS[t.dayOfWeek.value - 1])), "Seconds since 1970-01-01 00:00:00 UTC; a signed 32-bit counter ends on 2038-01-19")
    }

    private fun pct(x: Double) = ModeFmt.num(Math.round(x * 10.0) / 10.0)

    /** HSL of an RGB colour: hue in degrees, saturation and lightness in percent. */
    fun rgbToHsl(r: Int, g: Int, b: Int): Triple<Double, Double, Double> {
        val rf = r / 255.0; val gf = g / 255.0; val bf = b / 255.0
        val max = Math.max(rf, Math.max(gf, bf)); val min = Math.min(rf, Math.min(gf, bf))
        val l = (max + min) / 2.0
        val dlt = max - min
        if (dlt == 0.0) return Triple(0.0, 0.0, l * 100.0)
        val s = dlt / (1.0 - Math.abs(2.0 * l - 1.0))
        var h = when (max) { rf -> ((gf - bf) / dlt) % 6.0; gf -> (bf - rf) / dlt + 2.0; else -> (rf - gf) / dlt + 4.0 } * 60.0
        if (h < 0.0) h += 360.0
        return Triple(h, s * 100.0, l * 100.0)
    }

    private fun luminance(r: Int, g: Int, b: Int): Double {
        fun lin(c: Int): Double { val x = c / 255.0; return if (x <= 0.03928) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4) }
        return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
    }

    /** The answer lines of one colour, shared by the number and the text tool. */
    fun colourRows(r0: Int, g0: Int, b0: Int): List<EqRow> {
        val (h, s, l) = rgbToHsl(r0, g0, b0)
        val max = Math.max(r0, Math.max(g0, b0)) / 255.0; val min = Math.min(r0, Math.min(g0, b0)) / 255.0
        val sv = if (max == 0.0) 0.0 else (max - min) / max * 100.0
        val k = 1.0 - max
        val cmyk = if (max == 0.0) "0, 0, 0, 100" else listOf(1 - r0 / 255.0 - k, 1 - g0 / 255.0 - k, 1 - b0 / 255.0 - k).joinToString(", ") { pct(it / (1 - k) * 100.0) } + ", " + pct(k * 100.0)
        val lum = luminance(r0, g0, b0)
        val onWhite = 1.05 / (lum + 0.05); val onBlack = (lum + 0.05) / 0.05
        return listOf(
            text("hex", "#%02X%02X%02X".format(java.util.Locale.ROOT, r0, g0, b0)), text("RGB", "$r0, $g0, $b0"), text("HSL", "${pct(h)}°, ${pct(s)} %, ${pct(l)} %"), text("HSV", "${pct(h)}°, ${pct(sv)} %, ${pct(max * 100.0)} %"),
            text("CMYK (%)", cmyk), text("Android", "0xFF%02X%02X%02X".format(java.util.Locale.ROOT, r0, g0, b0)),
            text("contrast with white", pct(onWhite) + " : 1"), text("contrast with black", pct(onBlack) + " : 1"), text("text on it", if (onBlack >= onWhite) "black reads better" else "white reads better"),
        )
    }

    /** P13: an RGB colour in the other forms (v = red, green, blue, each 0-255). */
    fun rgb(v: List<BigDecimal>): EqResult {
        val c = (0..2).map { v[it].toInt() }
        if (c.any { it !in 0..255 }) return fail("Red, green and blue are from 0 to 255")
        return EqResult(colourRows(c[0], c[1], c[2]), "Contrast of 4.5 : 1 or more is needed for normal text (WCAG AA)")
    }

    /** P13: an HSL colour as RGB (v = hue °, saturation %, lightness %). */
    fun hsl(v: List<BigDecimal>): EqResult {
        val h = v[0].toDouble(); val s = v[1].toDouble() / 100.0; val l = v[2].toDouble() / 100.0
        if (h < 0.0 || h > 360.0 || s < 0.0 || s > 1.0 || l < 0.0 || l > 1.0) return fail("Hue is 0 to 360°, saturation and lightness 0 to 100 %")
        val c = (1.0 - Math.abs(2.0 * l - 1.0)) * s
        val x = c * (1.0 - Math.abs((h / 60.0) % 2.0 - 1.0))
        val m = l - c / 2.0
        val (rf, gf, bf) = when { h < 60.0 -> Triple(c, x, 0.0); h < 120.0 -> Triple(x, c, 0.0); h < 180.0 -> Triple(0.0, c, x); h < 240.0 -> Triple(0.0, x, c); h < 300.0 -> Triple(x, 0.0, c); else -> Triple(c, 0.0, x) }
        fun ch(f: Double) = Math.round((f + m) * 255.0).toInt().coerceIn(0, 255)
        return EqResult(colourRows(ch(rf), ch(gf), ch(bf)), null)
    }
}

/** Text tools of the Programmer mode (catalog P6, P7, P8 and the hex side of P13). Each takes the typed text and gives answer lines. */
object ProgText {
    private fun fail(n: String) = ModeFmt.fail(n)
    private fun text(l: String, v: String) = ModeFmt.text(l, v)
    private const val LIMIT = 100_000
    private fun tooLong(s: String) = s.length > LIMIT
    private const val TOO_LONG = "The text is too long (the limit is 100,000 characters)"
    private fun cut(s: String, n: Int = 4000) = if (s.length <= n) s else s.substring(0, n) + " …"

    /** P6: the characters of a text as code points and UTF-8 bytes. */
    fun codes(s: String): EqResult {
        if (s.isEmpty()) return fail("Type some text")
        if (tooLong(s)) return fail(TOO_LONG)
        val cps = s.codePoints().toArray()
        val bytes = s.toByteArray(Charsets.UTF_8)
        return EqResult(
            listOf(
                text("characters (code points)", cps.size.toString()), text("UTF-8 bytes", bytes.size.toString()), text("UTF-16 units", s.length.toString()),
                text("code points", cut(cps.take(400).joinToString(" ") { "U+" + it.toString(16).uppercase().padStart(4, '0') })),
                text("decimal", cut(cps.take(400).joinToString(" "))),
                text("UTF-8 hex", cut(bytes.take(1200).joinToString(" ") { "%02X".format(java.util.Locale.ROOT, it) })),
                text("ASCII only", if (cps.all { it < 128 }) "yes" else "no"),
            ),
            if (cps.size > 400) "Only the first 400 characters are listed" else null,
        )
    }

    /** P6: code numbers back to text ("72 105", "0x48 0x69" or "U+0048 U+0069"). */
    fun fromCodes(s: String): EqResult {
        val parts = s.trim().split(Regex("[\\s,;]+")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return fail("Type code numbers, for example 72 105 or U+09AC")
        if (parts.size > 5000) return fail("Too many numbers")
        val sb = StringBuilder()
        for (p in parts) {
            val cp = try {
                when { p.startsWith("U+", true) -> p.substring(2).toInt(16); p.startsWith("0x", true) -> p.substring(2).toInt(16); else -> p.toInt() }
            } catch (e: NumberFormatException) { return fail("Cannot read \"$p\" as a number") }
            if (cp < 0 || cp > 0x10FFFF || cp in 0xD800..0xDFFF) return fail("$p is not a character code")
            sb.appendCodePoint(cp)
        }
        return EqResult(listOf(text("text", sb.toString())), "Plain numbers are decimal; write hex as 0x41 or U+0041")
    }

    /** P7: text to Base64, hex and URL form. */
    fun encode(s: String): EqResult {
        if (s.isEmpty()) return fail("Type some text")
        if (tooLong(s)) return fail(TOO_LONG)
        val bytes = s.toByteArray(Charsets.UTF_8)
        return EqResult(
            listOf(
                text("Base64", java.util.Base64.getEncoder().encodeToString(bytes)), text("Base64, URL-safe", java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)),
                text("hex", bytes.joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }), text("URL", java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")),
            ),
            "The text is taken as UTF-8",
        )
    }

    /** P7: Base64, hex or URL text back to plain text; every form that fits is shown. */
    fun decode(s0: String): EqResult {
        val s = s0.trim()
        if (s.isEmpty()) return fail("Type the encoded text")
        if (tooLong(s)) return fail(TOO_LONG)
        val rows = ArrayList<EqRow>()
        fun asText(b: ByteArray): String? {
            val dec = Charsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT).onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
            return try { dec.decode(java.nio.ByteBuffer.wrap(b)).toString() } catch (e: java.nio.charset.CharacterCodingException) { null }
        }
        val compact = s.replace(Regex("\\s+"), "")
        // Base64 that is not text is only shown when nothing else fits
        var rawBytes: ByteArray? = null
        try {
            val b = if (compact.contains('-') || compact.contains('_')) java.util.Base64.getUrlDecoder().decode(compact) else java.util.Base64.getDecoder().decode(compact)
            if (b.isNotEmpty()) { val t = asText(b); if (t != null) rows += text("from Base64", t) else rawBytes = b }
        } catch (e: IllegalArgumentException) { /* not Base64 */ }
        val hex = compact.removePrefix("0x").replace(":", "")
        if (hex.isNotEmpty() && hex.length % 2 == 0 && hex.all { it in "0123456789abcdefABCDEF" }) {
            val b = ByteArray(hex.length / 2) { hex.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
            rows += text("from hex", asText(b) ?: "not text (${b.size} bytes)")
        }
        if (s.contains('%') || s.contains('+')) {
            try { rows += text("from URL", java.net.URLDecoder.decode(s, "UTF-8")) } catch (e: IllegalArgumentException) { /* a broken % escape */ }
        }
        val raw = rawBytes
        if (rows.isEmpty() && raw != null) rows += text("from Base64 (bytes, not text)", raw.take(64).joinToString(" ") { "%02X".format(java.util.Locale.ROOT, it) })
        if (rows.isEmpty()) return fail("This is not Base64, hex or URL-encoded text")
        return EqResult(rows, if (rows.size > 1) "The text fits more than one form; pick the line that makes sense" else null)
    }

    /** P8: hashes and checksums of a text (UTF-8). */
    fun hash(s: String): EqResult {
        if (tooLong(s)) return fail(TOO_LONG)
        val bytes = s.toByteArray(Charsets.UTF_8)
        fun digest(name: String) = java.security.MessageDigest.getInstance(name).digest(bytes).joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }
        val crc = java.util.zip.CRC32().apply { update(bytes) }.value
        val adler = java.util.zip.Adler32().apply { update(bytes) }.value
        return EqResult(
            listOf(text("CRC-32", "%08x".format(java.util.Locale.ROOT, crc)), text("Adler-32", "%08x".format(java.util.Locale.ROOT, adler)), text("MD5", digest("MD5")), text("SHA-1", digest("SHA-1")), text("SHA-256", digest("SHA-256")), text("SHA-512", digest("SHA-512")), text("bytes", bytes.size.toString())),
            "Of the text as UTF-8, with no line end added. MD5 and SHA-1 are broken for security; use SHA-256 or better",
        )
    }

    /** P13: a hex colour (#RGB, #RRGGBB or #AARRGGBB) in the other forms. */
    fun hexColour(s0: String): EqResult {
        val s = s0.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
        if (s.isEmpty()) return fail("Type a colour such as #FFB020")
        if (!s.all { it in "0123456789abcdefABCDEF" } || s.length !in listOf(3, 6, 8)) return fail("Use 3, 6 or 8 hex digits, for example #FFB020")
        val full = when (s.length) { 3 -> s.map { "$it$it" }.joinToString(""); 8 -> s.substring(2); else -> s }
        val r = full.substring(0, 2).toInt(16); val g = full.substring(2, 4).toInt(16); val b = full.substring(4, 6).toInt(16)
        val rows = ArrayList(Programmer.colourRows(r, g, b))
        if (s.length == 8) { val a = s.substring(0, 2).toInt(16); rows.add(0, text("alpha", "$a (" + ModeFmt.num(Math.round(a / 255.0 * 1000.0) / 10.0) + " %)")) }
        return EqResult(rows, if (s.length == 8) "Eight digits are read the Android way: AARRGGBB" else null)
    }
}
