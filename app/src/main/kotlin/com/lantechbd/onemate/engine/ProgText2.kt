package com.lantechbd.onemate.engine

import java.math.BigInteger
import java.time.LocalDateTime
import java.time.ZoneOffset

/**
 * Programmer mode text tools, part 2 (catalog P5, P7, P8, P9, P11, P14, P15, P16, P23, P24, P27, P33, P39, P41): every
 * tool takes one typed text and runs on this phone only, nothing is sent or kept.
 */
object ProgText2 {
    private fun fail(n: String) = ModeFmt.fail(n)
    private fun text(l: String, v: String) = ModeFmt.text(l, v)
    private const val LIMIT = 100_000
    private fun cut(s: String, n: Int = 3000) = if (s.length <= n) s else s.substring(0, n) + " …"

    // ---------- P5 expression with flags ----------
    private class Parser(val s: String) {
        var i = 0
        fun ws() { while (i < s.length && s[i].isWhitespace()) i++ }
        fun peek(): String { ws(); return if (i < s.length) s[i].toString() else "" }
        fun startsWith(t: String): Boolean { ws(); return s.startsWith(t, i) }
        fun orE(): BigInteger { var a = xorE(); while (peek() == "|") { i++; a = a.or(xorE()) }; return a }
        fun xorE(): BigInteger { var a = andE(); while (peek() == "^") { i++; a = a.xor(andE()) }; return a }
        fun andE(): BigInteger { var a = shiftE(); while (peek() == "&") { i++; a = a.and(shiftE()) }; return a }
        fun shiftE(): BigInteger {
            var a = addE()
            while (true) {
                if (startsWith("<<")) { i += 2; val n = addE().toInt(); if (n < 0 || n > 512) throw IllegalArgumentException("shift"); a = a.shiftLeft(n) }
                else if (startsWith(">>")) { i += 2; val n = addE().toInt(); if (n < 0 || n > 512) throw IllegalArgumentException("shift"); a = a.shiftRight(n) }
                else return a
            }
        }
        fun addE(): BigInteger { var a = mulE(); while (true) { val c = peek(); if (c == "+") { i++; a = a.add(mulE()) } else if (c == "-") { i++; a = a.subtract(mulE()) } else return a } }
        fun mulE(): BigInteger {
            var a = unary()
            while (true) { val c = peek()
                if (c == "*") { i++; a = a.multiply(unary()) }
                else if (c == "/") { i++; val b = unary(); if (b.signum() == 0) throw ArithmeticException("division by zero"); a = a.divide(b) }
                else if (c == "%") { i++; val b = unary(); if (b.signum() == 0) throw ArithmeticException("division by zero"); a = a.mod(b.abs()) }
                else return a }
        }
        fun unary(): BigInteger {
            val c = peek()
            if (c == "~") { i++; return unary().not() }
            if (c == "-") { i++; return unary().negate() }
            if (c == "+") { i++; return unary() }
            if (c == "(") { i++; val a = orE(); if (peek() != ")") throw IllegalArgumentException("missing )"); i++; return a }
            return number()
        }
        fun number(): BigInteger {
            ws(); val st = i
            if (s.startsWith("0x", i) || s.startsWith("0X", i)) { i += 2; val b = i; while (i < s.length && (s[i].isLetterOrDigit() || s[i] == '_')) i++; return BigInteger(s.substring(b, i).replace("_", ""), 16) }
            if (s.startsWith("0b", i) || s.startsWith("0B", i)) { i += 2; val b = i; while (i < s.length && (s[i] == '0' || s[i] == '1' || s[i] == '_')) i++; return BigInteger(s.substring(b, i).replace("_", ""), 2) }
            while (i < s.length && (s[i].isDigit() || s[i] == '_')) i++
            if (st == i) throw IllegalArgumentException("a number is expected at position ${st + 1}")
            return BigInteger(s.substring(st, i).replace("_", ""))
        }
    }

    /** P5: one-line expression with flags. */
    fun expression(s0: String): EqResult {
        if (s0.isBlank()) return fail("Type an expression such as u8: 200 + 100, or 0xFF & (1 << 3)")
        if (s0.length > 500) return fail("The expression is too long")
        var s = s0.trim(); var bits = 32; var signed = true
        val m = Regex("^([iuIU])(8|16|32|64)\\s*:").find(s)
        if (m != null) { signed = m.groupValues[1].lowercase() == "i"; bits = m.groupValues[2].toInt(); s = s.substring(m.value.length) }
        val p = Parser(s)
        val x = try { val a = p.orE(); p.ws(); if (p.i < s.length) return fail("Cannot read the text from position ${p.i + 1}"); a } catch (e: ArithmeticException) { return fail("Division by zero") } catch (e: Exception) { return fail("Cannot read this: " + (e.message ?: "bad expression")) }
        val mod = BigInteger.ONE.shiftLeft(bits); val wrapped = x.mod(mod); val sv = if (wrapped.testBit(bits - 1)) wrapped.subtract(mod) else wrapped
        val carry = x.signum() < 0 || x >= mod; val over = x < BigInteger.ONE.shiftLeft(bits - 1).negate() || x >= BigInteger.ONE.shiftLeft(bits - 1)
        val shown = if (signed) sv else wrapped
        fun b(y: BigInteger) = y.toString(2).padStart(bits, '0').chunked(4).joinToString(" ")
        return EqResult(listOf(text("exact result", x.toString()), text("in ${if (signed) "i" else "u"}$bits", shown.toString()), text("hex", "0x" + wrapped.toString(16).uppercase().padStart(bits / 4, '0')), text("binary", b(wrapped)), text("zero flag Z", if (wrapped.signum() == 0) "1" else "0"), text("negative flag N (top bit)", if (wrapped.testBit(bits - 1)) "1" else "0"), text("carry flag C (outside 0 to 2^$bits − 1)", if (carry) "1" else "0"), text("overflow flag V (outside the signed range)", if (over) "1" else "0")), "Operators: ( ) ~ - * / % + - << >> & ^ |, numbers in decimal, 0x hex or 0b binary. Start with i8: u16: i32: u64: and so on to choose the width (default i32). Flags compare the exact result with the width: they are the flags of the whole expression, not of one instruction")
    }

    // ---------- P11 IPv6 ----------
    private fun parseV6(a0: String): IntArray? {
        var a = a0.trim().lowercase(); if (a.startsWith("[")) a = a.removePrefix("[").substringBefore("]")
        if (a.isEmpty() || a.count { it == ':' } < 2 || a.contains(":::")) return null
        val dbl = a.indexOf("::"); if (dbl != a.lastIndexOf("::")) return null
        fun groups(p: String): List<Int>? { if (p.isEmpty()) return emptyList(); val r = ArrayList<Int>(); for (g in p.split(":")) { if (g.isEmpty() || g.length > 4 || !g.all { it in "0123456789abcdef" }) return null; r += g.toInt(16) }; return r }
        val res = IntArray(8)
        if (dbl >= 0) { val l = groups(a.substring(0, dbl)) ?: return null; val rr = groups(a.substring(dbl + 2)) ?: return null; if (l.size + rr.size > 7) return null; for (k in l.indices) res[k] = l[k]; for (k in rr.indices) res[8 - rr.size + k] = rr[k] }
        else { val g = groups(a) ?: return null; if (g.size != 8) return null; for (k in 0..7) res[k] = g[k] }
        return res
    }
    private fun compress(g: IntArray): String {
        var bs = -1; var bl = 0; var k = 0
        while (k < 8) { if (g[k] == 0) { var e = k; while (e < 8 && g[e] == 0) e++; if (e - k > bl) { bl = e - k; bs = k }; k = e } else k++ }
        if (bl < 2) return g.joinToString(":") { it.toString(16) }
        return g.take(bs).joinToString(":") { it.toString(16) } + "::" + g.drop(bs + bl).joinToString(":") { it.toString(16) }
    }

    /** P11: an IPv6 address with an optional prefix. */
    fun ipv6(s: String): EqResult {
        val a = s.trim(); if (a.isEmpty()) return fail("Type an IPv6 address such as 2001:db8::1/64")
        val pre = if (a.contains("/")) a.substringAfter("/").trim().toIntOrNull() else null
        if (a.contains("/") && (pre == null || pre !in 0..128)) return fail("The prefix must be 0 to 128")
        val g = parseV6(a.substringBefore("/")) ?: return fail("This is not a valid IPv6 address")
        var n = BigInteger.ZERO; for (x in g) n = n.shiftLeft(16).or(BigInteger.valueOf(x.toLong()))
        val rows = arrayListOf(text("full form", g.joinToString(":") { it.toString(16).padStart(4, '0') }), text("shortest form", compress(g)))
        val kind = when { n.signum() == 0 -> "unspecified (::)"; n == BigInteger.ONE -> "loopback (::1)"; g[0] and 0xFFC0 == 0xFE80 -> "link-local (fe80::/10)"; g[0] and 0xFE00 == 0xFC00 -> "unique local (fc00::/7)"; g[0] and 0xFF00 == 0xFF00 -> "multicast (ff00::/8)"; g[0] == 0x2001 && g[1] == 0x0db8 -> "documentation (2001:db8::/32)"; g[0] and 0xE000 == 0x2000 -> "global unicast (2000::/3)"; else -> "other or reserved" }
        rows += text("type", kind)
        if (pre != null) {
            val host = 128 - pre; val mask = BigInteger.ONE.shiftLeft(128).subtract(BigInteger.ONE).xor(BigInteger.ONE.shiftLeft(host).subtract(BigInteger.ONE))
            fun asV6(x: BigInteger): String { val arr = IntArray(8) { k -> x.shiftRight(16 * (7 - k)).and(BigInteger.valueOf(0xFFFF)).toInt() }; return compress(arr) }
            val net = n.and(mask)
            rows += text("network", asV6(net) + "/" + pre); rows += text("first address", asV6(net)); rows += text("last address", asV6(net.or(BigInteger.ONE.shiftLeft(host).subtract(BigInteger.ONE)))); rows += text("addresses", BigInteger.ONE.shiftLeft(host).toString() + "  (2^$host)")
            if (pre <= 64) rows += text("/64 subnets inside", BigInteger.ONE.shiftLeft(64 - pre).toString())
        }
        return EqResult(rows, "Shortest form follows RFC 5952 (the longest run of zero groups, at least two, becomes ::). Port list and download time: see the number tools")
    }

    // ---------- P9 JWT, generator ----------
    private fun b64url(s: String): String? = try { String(java.util.Base64.getUrlDecoder().decode(s.trim()), Charsets.UTF_8) } catch (e: Exception) { null }

    /** P9: reads a JWT without checking its signature. */
    fun jwt(s: String): EqResult {
        val parts = s.trim().split(".")
        if (parts.size != 3 && parts.size != 2) return fail("A JWT has three parts separated by dots: header.payload.signature")
        val h = b64url(parts[0]) ?: return fail("The header is not valid Base64"); val p = b64url(parts[1]) ?: return fail("The payload is not valid Base64")
        val rows = arrayListOf(text("header", h), text("payload", p))
        for (k in listOf("iat", "nbf", "exp")) { val m = Regex("\"$k\"\\s*:\\s*(\\d{9,11})").find(p); if (m != null) { val t = LocalDateTime.ofEpochSecond(m.groupValues[1].toLong(), 0, ZoneOffset.UTC); rows += text("$k (UTC)", t.toString().replace('T', ' ')) } }
        val exp = Regex("\"exp\"\\s*:\\s*(\\d{9,11})").find(p)
        if (exp != null) rows += text("expiry", if (exp.groupValues[1].toLong() < System.currentTimeMillis() / 1000) "expired" else "not yet expired")
        rows += text("signature", if (parts.size == 3 && parts[2].isNotEmpty()) "present (${parts[2].length} characters), NOT checked here" else "none")
        return EqResult(rows, "Only reads the token: the signature is not verified, so never trust a token because it reads well. A token is a secret: it stays on this phone")
    }

    /** P9: UUID, password and random bytes (the text is the password length, or empty for 16). */
    fun generate(s: String): EqResult {
        val len = if (s.isBlank()) 16 else s.trim().toIntOrNull() ?: return fail("Type a length from 8 to 128, or leave empty")
        if (len !in 8..128) return fail("Length 8 to 128")
        val rnd = java.security.SecureRandom()
        val all = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789!@#$%^&*-_+="
        val sets = listOf("abcdefghijkmnopqrstuvwxyz", "ABCDEFGHJKLMNPQRSTUVWXYZ", "23456789", "!@#$%^&*-_+=")
        val chars = ArrayList<Char>(); for (st in sets) chars += st[rnd.nextInt(st.length)]
        while (chars.size < len) chars += all[rnd.nextInt(all.length)]
        chars.shuffle(rnd)
        val bytes = ByteArray(16).also { rnd.nextBytes(it) }
        return EqResult(listOf(text("UUID (version 4)", java.util.UUID.randomUUID().toString()), text("password, $len characters", chars.joinToString("")), text("16 random bytes (hex)", bytes.joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }), text("password strength", "about " + Math.round(len * Math.log(all.length.toDouble()) / Math.log(2.0)) + " bits")), "Made with the phone's secure random generator and shown only here. The look-alike letters (0 O 1 l I) are left out. Open this tool again for new values")
    }

    // ---------- P14 JSON ----------
    private fun jsonOut(v: Any?, ind: String, sb: StringBuilder, pretty: Boolean) {
        when (v) {
            null -> sb.append("null")
            is Map<*, *> -> { if (v.isEmpty()) { sb.append("{}"); return }; sb.append("{"); var first = true; for ((k, x) in v) { if (!first) sb.append(","); first = false; if (pretty) sb.append("\n").append(ind).append("  "); sb.append(quote(k.toString())).append(if (pretty) ": " else ":"); jsonOut(x, "$ind  ", sb, pretty) }; if (pretty) sb.append("\n").append(ind); sb.append("}") }
            is List<*> -> { if (v.isEmpty()) { sb.append("[]"); return }; sb.append("["); var first = true; for (x in v) { if (!first) sb.append(","); first = false; if (pretty) sb.append("\n").append(ind).append("  "); jsonOut(x, "$ind  ", sb, pretty) }; if (pretty) sb.append("\n").append(ind); sb.append("]") }
            is String -> sb.append(quote(v))
            is Double -> sb.append(if (v == Math.floor(v) && Math.abs(v) < 1e15) v.toLong().toString() else v.toString())
            else -> sb.append(v.toString())
        }
    }
    private fun quote(s: String): String { val sb = StringBuilder("\""); for (c in s) when (c) { '"' -> sb.append("\\\""); '\\' -> sb.append("\\\\"); '\n' -> sb.append("\\n"); '\r' -> sb.append("\\r"); '\t' -> sb.append("\\t"); else -> if (c < ' ') sb.append("\\u%04x".format(java.util.Locale.ROOT, c.code)) else sb.append(c) }; return sb.append('"').toString() }
    private fun jsonStats(v: Any?): Triple<Int, Int, Int> { // objects, arrays, depth
        return when (v) { is Map<*, *> -> { var o = 1; var a = 0; var d = 0; for (x in v.values) { val t = jsonStats(x); o += t.first; a += t.second; d = maxOf(d, t.third) }; Triple(o, a, d + 1) }
            is List<*> -> { var o = 0; var a = 1; var d = 0; for (x in v) { val t = jsonStats(x); o += t.first; a += t.second; d = maxOf(d, t.third) }; Triple(o, a, d + 1) }
            else -> Triple(0, 0, 0) }
    }

    /** P14: checks, formats and shrinks JSON. */
    fun json(s: String): EqResult {
        if (s.isBlank()) return fail("Paste some JSON")
        if (s.length > LIMIT) return fail("The text is too long")
        val t = s.trim()
        val v = Json.parse(t)
        if (v == null && t != "null") return fail("This is not valid JSON (check commas, quotes and brackets)")
        val pretty = StringBuilder(); jsonOut(v, "", pretty, true); val mini = StringBuilder(); jsonOut(v, "", mini, false)
        val st = jsonStats(v)
        return EqResult(listOf(text("valid", "yes"), text("objects · arrays · depth", "${st.first} · ${st.second} · ${st.third}"), text("formatted", cut(pretty.toString())), text("minified (${mini.length} characters)", cut(mini.toString()))), "Numbers are read as decimals, so integers above 2^53 lose their last digits in the formatted copy. Regex testing is not in this tool")
    }

    // ---------- P15 cron, chmod ----------
    private val MONTHS = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    private val DAYS = listOf("sun", "mon", "tue", "wed", "thu", "fri", "sat")
    private fun cronSet(f: String, lo: Int, hi: Int, names: List<String>?, nameBase: Int): Set<Int>? {
        val out = HashSet<Int>()
        for (part in f.lowercase().split(",")) {
            val seg = part.split("/"); if (seg.size > 2) return null
            val step = if (seg.size == 2) seg[1].toIntOrNull() ?: return null else 1; if (step < 1) return null
            fun num(x: String): Int? { x.toIntOrNull()?.let { return it }; val k = names?.indexOf(x) ?: -1; return if (k >= 0) k + nameBase else null }
            val (a, b) = when { seg[0] == "*" -> lo to hi; seg[0].contains("-") -> { val r = seg[0].split("-"); if (r.size != 2) return null; (num(r[0]) ?: return null) to (num(r[1]) ?: return null) }
                else -> { val x = num(seg[0]) ?: return null; x to (if (seg.size == 2) hi else x) } }
            if (a < lo || b > hi || a > b) return null
            var x = a; while (x <= b) { out += x; x += step }
        }
        return out
    }
    private fun cronWords(f: String, unit: String, all: Set<Int>?): String = when { f == "*" -> "every $unit"; f.startsWith("*/") -> "every ${f.substring(2)} ${unit}s"; else -> "$unit " + f }

    /** P15: explains a five-field cron line and lists the next runs. */
    fun cron(s: String): EqResult {
        val p = s.trim().split(Regex("\\s+")); if (p.size != 5) return fail("A cron line has 5 fields: minute hour day-of-month month day-of-week, for example */15 9-17 * * 1-5")
        val mi = cronSet(p[0], 0, 59, null, 0); val ho = cronSet(p[1], 0, 23, null, 0); val dm = cronSet(p[2], 1, 31, null, 1); val mo = cronSet(p[3], 1, 12, MONTHS, 1)
        val dwRaw = cronSet(p[4].replace("7", "0").let { if (p[4].contains("-") || p[4].contains("/")) p[4] else it }, 0, 7, DAYS, 0)
        if (mi == null || ho == null || dm == null || mo == null || dwRaw == null) return fail("One field is not valid: check the ranges (minute 0-59, hour 0-23, day 1-31, month 1-12, weekday 0-7)")
        val dw = dwRaw.map { it % 7 }.toSet()
        val dayRestricted = p[2] != "*"; val wdRestricted = p[4] != "*"
        val rows = arrayListOf(text("minute", cronWords(p[0], "minute", mi)), text("hour", cronWords(p[1], "hour", ho)), text("day of month", cronWords(p[2], "day", dm)), text("month", cronWords(p[3], "month", mo)), text("day of week (0 = Sunday)", cronWords(p[4], "weekday", dw)))
        var t = LocalDateTime.now(ZoneOffset.UTC).withSecond(0).withNano(0).plusMinutes(1); var found = 0; var guard = 0
        val runs = ArrayList<String>()
        while (found < 5 && guard < 600_000) { guard++
            val dayOk = if (dayRestricted && wdRestricted) (t.dayOfMonth in dm || t.dayOfWeek.value % 7 in dw) else (t.dayOfMonth in dm && t.dayOfWeek.value % 7 in dw)
            if (t.monthValue in mo && dayOk && t.hour in ho && t.minute in mi) { runs += t.toString().replace('T', ' '); found++ }
            t = t.plusMinutes(1) }
        rows += text("next runs (UTC)", if (runs.isEmpty()) "none in the next year" else runs.joinToString(" · "))
        return EqResult(rows, "Fields: minute hour day month weekday. * any, a-b range, */n step, a,b list, names like mon or jan. When both day of month and weekday are set, cron runs on either. The server's time zone decides the real time; the next runs are shown in UTC")
    }

    /** P15: chmod, from 755 or rwxr-xr-x. */
    fun chmod(s: String): EqResult {
        var t = s.trim(); if (t.isEmpty()) return fail("Type a mode such as 755, or rwxr-xr-x")
        val sym = "rwxrwxrwx"
        val mode: Int
        if (Regex("^[0-7]{3,4}$").matches(t)) { mode = t.toInt(8) }
        else { if (t.length == 10 && t[0] in "-dl") t = t.substring(1); if (t.length != 9) return fail("Use 3 or 4 octal digits (755) or nine letters (rwxr-xr-x)")
            var m = 0; for (k in 0..8) { val c = t[k]; val on = when (c) { '-' -> false; sym[k], 's', 'S', 't', 'T' -> true; else -> return fail("Not a valid symbolic mode") }; if (on) { if (c == sym[k] || c == 's' || c == 't' ) m = m or (1 shl (8 - k)) }; if (c == 's' || c == 'S') m = m or (if (k == 2) 0x800 else if (k == 5) 0x400 else 0); if (c == 't' || c == 'T') m = m or 0x200 }
            mode = m }
        val bits = mode and 0x1FF
        val sb = StringBuilder(); for (k in 0..8) sb.append(if (bits and (1 shl (8 - k)) != 0) sym[k] else '-')
        if (mode and 0x800 != 0) sb[2] = if (sb[2] == 'x') 's' else 'S'; if (mode and 0x400 != 0) sb[5] = if (sb[5] == 'x') 's' else 'S'; if (mode and 0x200 != 0) sb[8] = if (sb[8] == 'x') 't' else 'T'
        fun cls(sh: Int) = listOf("r" to 4, "w" to 2, "x" to 1).filter { (bits shr sh) and it.second != 0 }.joinToString("") { it.first }
        return EqResult(listOf(text("octal", (if (mode > 0x1FF) (mode shr 9).toString() else "") + Integer.toOctalString(bits).padStart(3, '0')), text("symbolic", sb.toString()), text("chmod command", "chmod u=${cls(6)},g=${cls(3)},o=${cls(0)}"), text("umask that gives this to new files (base 666)", Integer.toOctalString(0x1B6 and bits.inv() and 0x1FF).padStart(3, '0') + (if (bits and 0x49 != 0) "  (execute bits cannot come from the umask on files)" else "")), text("umask that gives this to new folders (base 777)", Integer.toOctalString(0x1FF and bits.inv()).padStart(3, '0'))), "Owner, group, others: r = 4, w = 2, x = 1. A fourth leading digit is the special bits (4 setuid, 2 setgid, 1 sticky)")
    }

    // ---------- P16 truth table ----------
    private class Bool(val s: String) {
        val vars = sortedSetOf<Char>(); var i = 0
        init { for (c in s.lowercase()) if (c in 'a'..'h') vars += c }
        fun ws() { while (i < s.length && s[i].isWhitespace()) i++ }
        fun parse(): (Map<Char, Boolean>) -> Boolean { val f = orE(); ws(); if (i < s.length) throw IllegalArgumentException("Cannot read from position ${i + 1}"); return f }
        fun orE(): (Map<Char, Boolean>) -> Boolean { var a = xorE(); while (true) { ws(); if (i < s.length && (s[i] == '|' || s[i] == '+')) { i++; val x = a; val b = xorE(); a = { m -> x(m) || b(m) } } else return a } }
        fun xorE(): (Map<Char, Boolean>) -> Boolean { var a = andE(); while (true) { ws(); if (i < s.length && s[i] == '^') { i++; val x = a; val b = andE(); a = { m -> x(m) != b(m) } } else return a } }
        fun andE(): (Map<Char, Boolean>) -> Boolean { var a = notE(); while (true) { ws(); if (i < s.length && (s[i] == '&' || s[i] == '*' || s[i] == '.')) { i++; val x = a; val b = notE(); a = { m -> x(m) && b(m) } } else if (i < s.length && (s[i].isLetter() || s[i] == '(' || s[i] == '!' || s[i] == '~')) { val x = a; val b = notE(); a = { m -> x(m) && b(m) } } else return a } }
        fun notE(): (Map<Char, Boolean>) -> Boolean {
            ws(); if (i >= s.length) throw IllegalArgumentException("The expression ends too early")
            val c = s[i]
            if (c == '!' || c == '~') { i++; val x = notE(); return { m -> !x(m) } }
            if (c == '(') { i++; val x = orE(); ws(); if (i >= s.length || s[i] != ')') throw IllegalArgumentException("Missing )"); i++; return postfix(x) }
            if (c == '0') { i++; return { _ -> false } }
            if (c == '1') { i++; return { _ -> true } }
            if (c.lowercaseChar() in 'a'..'h') { i++; val v = c.lowercaseChar(); return postfix { m -> m[v] == true } }
            throw IllegalArgumentException("Cannot read '" + c + "' (use letters a to h, 0, 1, ! & | ^ and brackets)")
        }
        fun postfix(f: (Map<Char, Boolean>) -> Boolean): (Map<Char, Boolean>) -> Boolean { var x = f; while (i < s.length && s[i] == '\'') { i++; val y = x; x = { m -> !y(m) } }; return x }
    }

    private fun minimize(ones: List<Int>, n: Int): List<Pair<Int, Int>> {
        var cur = ones.map { it to 0 }.toSet(); val primes = HashSet<Pair<Int, Int>>()
        while (cur.isNotEmpty()) {
            val used = HashSet<Pair<Int, Int>>(); val next = HashSet<Pair<Int, Int>>(); val l = cur.toList()
            for (a in l.indices) for (b in a + 1 until l.size) { val x = l[a]; val y = l[b]; if (x.second == y.second) { val diff = x.first xor y.first; if (diff != 0 && (diff and (diff - 1)) == 0) { next += (x.first and diff.inv()) to (x.second or diff); used += x; used += y } } }
            primes += cur.filter { it !in used }; cur = next
        }
        fun covers(p: Pair<Int, Int>, m: Int) = (m and p.second.inv()) == p.first
        val left = ones.toMutableSet(); val chosen = ArrayList<Pair<Int, Int>>(); val pl = primes.toList()
        for (m in ones) { val c = pl.filter { covers(it, m) }; if (c.size == 1 && c[0] !in chosen) { chosen += c[0]; left.removeAll(ones.filter { x -> covers(c[0], x) }.toSet()) } }
        while (left.isNotEmpty()) { val b = pl.maxByOrNull { p -> left.count { covers(p, it) } }!!; chosen += b; left.removeAll(left.filter { covers(b, it) }.toSet()) }
        return chosen
    }

    /** P16: truth table and the smallest sum of products. */
    fun truthTable(s: String): EqResult {
        if (s.isBlank()) return fail("Type an expression such as a & !b | c")
        if (s.length > 300) return fail("The expression is too long")
        val bl = Bool(s)
        val f = try { bl.parse() } catch (e: IllegalArgumentException) { return fail(e.message ?: "Cannot read this") }
        val vs = bl.vars.toList(); val n = vs.size
        if (n == 0) return EqResult(listOf(text("value", if (f(emptyMap())) "1" else "0")), "A constant expression")
        val ones = ArrayList<Int>()
        val rows = ArrayList<EqRow>()
        for (k in 0 until (1 shl n)) { val m = vs.indices.associate { i -> vs[i] to ((k shr (n - 1 - i)) and 1 == 1) }; if (f(m)) ones += k; if (n <= 5) rows += text(vs.joinToString("") { if (m[it]!!) "1" else "0" }, if (f(m)) "1" else "0") }
        val head = text("variables", vs.joinToString(" ")); rows.add(0, head)
        rows += text("minterms (output 1)", if (ones.isEmpty()) "none" else ones.joinToString(", "))
        val sop = when { ones.isEmpty() -> "0"; ones.size == (1 shl n) -> "1"; else -> minimize(ones, n).joinToString(" + ") { p -> vs.indices.filter { (p.second shr (n - 1 - it)) and 1 == 0 }.joinToString("") { i -> val up = vs[i].uppercaseChar(); if ((p.first shr (n - 1 - i)) and 1 == 1) "$up" else "$up'" } } }
        rows += text("smallest sum of products", sop)
        rows += text("kind", if (ones.isEmpty()) "always 0 (contradiction)" else if (ones.size == (1 shl n)) "always 1 (tautology)" else "depends on the inputs")
        return EqResult(rows, "Letters a to h are the inputs. ! or ~ or ' is NOT, & or * is AND (two letters side by side also mean AND), | or + is OR, ^ is XOR. Simplifying uses Quine-McCluskey with a greedy cover, which is minimal in most small cases. Karnaugh map drawing and state machines are not in this tool")
    }

    // ---------- P27 big numbers ----------
    private fun rho(n: BigInteger): BigInteger? {
        if (n.mod(BigInteger.valueOf(2L)).signum() == 0) return BigInteger.valueOf(2L)
        val rnd = java.util.Random(12345)
        for (attempt in 0 until 6) {
            var x = BigInteger(n.bitLength(), rnd).mod(n); var y = x; val c = BigInteger(n.bitLength(), rnd).mod(n).add(BigInteger.ONE); var d = BigInteger.ONE; var steps = 0
            while (d == BigInteger.ONE && steps < 200_000) { x = x.multiply(x).add(c).mod(n); y = y.multiply(y).add(c).mod(n); y = y.multiply(y).add(c).mod(n); d = x.subtract(y).abs().gcd(n); steps++ }
            if (d != BigInteger.ONE && d != n) return d
        }
        return null
    }
    private fun factor(n0: BigInteger, out: MutableList<BigInteger>, rest: MutableList<BigInteger>) {
        if (n0 == BigInteger.ONE) return
        if (n0.isProbablePrime(40)) { out += n0; return }
        val d = rho(n0)
        if (d == null) { rest += n0; return }
        factor(d, out, rest); factor(n0.divide(d), out, rest)
    }

    /** P27: size, primality, next prime and prime factors of a big integer. */
    fun bigNumber(s: String): EqResult {
        val t = s.trim().replace(",", "").replace(" ", "").replace("_", "")
        if (t.isEmpty()) return fail("Type a whole number (up to 1000 digits), for example 600851475143")
        if (t.length > 1000) return fail("The number is too long (limit 1000 digits)")
        val n = try { if (t.startsWith("0x") || t.startsWith("0X")) BigInteger(t.substring(2), 16) else BigInteger(t) } catch (e: NumberFormatException) { return fail("This is not a whole number") }
        if (n.signum() <= 0) return fail("Type a number above zero")
        val rows = arrayListOf(text("digits", n.toString().length.toString()), text("bits", n.bitLength().toString()), text("hex", cut("0x" + n.toString(16).uppercase(), 300)), text("mod 2, 3, 5, 7, 11", listOf(2, 3, 5, 7, 11).joinToString(" · ") { (n.mod(BigInteger.valueOf(it.toLong()))).toString() }))
        val prime = n.isProbablePrime(50)
        rows += text("prime", if (n == BigInteger.ONE) "no (1 is neither prime nor composite)" else if (prime) "yes (very probably; error less than 2^-50)" else "no")
        rows += text("next prime", cut(n.nextProbablePrime().toString(), 400))
        if (!prime && n > BigInteger.ONE) {
            var m = n; val small = ArrayList<BigInteger>()
            var p = 2L; while (p < 10000 && m.bitLength() > 1) { val bp = BigInteger.valueOf(p); while (m.mod(bp).signum() == 0) { small += bp; m = m.divide(bp) }; p += if (p == 2L) 1 else 2 }
            val big = ArrayList<BigInteger>(); val rest = ArrayList<BigInteger>(); factor(m, big, rest)
            val all = (small + big).sorted()
            val grouped = all.groupBy { it }.entries.joinToString(" × ") { (k, v) -> if (v.size == 1) k.toString() else "$k^${v.size}" }
            rows += text("prime factors", cut(grouped + (if (rest.isNotEmpty()) " × (not split: " + rest.joinToString(" × ") + ")" else ""), 1500))
            if (rest.isNotEmpty()) rows += text("note", "Part of the number is too hard to split on a phone")
        }
        return EqResult(rows, "Exact integers of any size. Primality is the Miller-Rabin test; factors by trial division and Pollard's rho, which is quick up to about 30 digits")
    }

    // ---------- P41 MAC ----------
    /** P41: a MAC address in every common form. */
    fun mac(s: String): EqResult {
        val h = s.trim().replace(Regex("[:\\-. ]"), "").lowercase()
        if (h.length != 12 || !h.all { it in "0123456789abcdef" }) return fail("Type 12 hex digits, for example 00:1A:2B:3C:4D:5E or 001a.2b3c.4d5e")
        val b = (0 until 6).map { h.substring(2 * it, 2 * it + 2).toInt(16) }
        val eui = (b[0] xor 2).let { listOf(it, b[1], b[2], 0xFF, 0xFE, b[3], b[4], b[5]) }
        val v6 = "fe80::" + (0 until 4).joinToString(":") { ((eui[2 * it] shl 8) or eui[2 * it + 1]).toString(16) }
        return EqResult(listOf(text("colon", h.chunked(2).joinToString(":").uppercase()), text("dash", h.chunked(2).joinToString("-").uppercase()), text("Cisco dots", h.chunked(4).joinToString(".")), text("plain", h.uppercase()), text("OUI (maker part)", h.substring(0, 6).uppercase()), text("kind", if (b[0] and 1 == 1) "multicast (group) address" else "unicast address"), text("administration", if (b[0] and 2 == 2) "locally administered (often a random or virtual address)" else "universal (assigned by the maker)"), text("IPv6 link-local from this MAC", v6)), "Maker names need a registry list that is not stored here. Wi-Fi join QR codes are not in this tool")
    }

    // ---------- P23 / P24 checksums ----------
    private fun hexBytes(s: String): ByteArray? { val h = s.replace(Regex("(?i)0x"), "").replace(Regex("[\\s,:-]"), ""); if (h.isEmpty() || h.length % 2 != 0 || !h.all { it in "0123456789abcdefABCDEF" }) return null; return ByteArray(h.length / 2) { h.substring(2 * it, 2 * it + 2).toInt(16).toByte() } }
    private fun crc16(data: ByteArray, poly: Int, init: Int, refl: Boolean): Int {
        var c = init
        for (bt in data) {
            if (refl) { c = c xor (bt.toInt() and 0xFF); repeat(8) { c = if (c and 1 != 0) (c ushr 1) xor poly else c ushr 1 } }
            else { c = c xor ((bt.toInt() and 0xFF) shl 8); repeat(8) { c = if (c and 0x8000 != 0) (c shl 1) xor poly else c shl 1; c = c and 0xFFFF } }
        }
        return c and 0xFFFF
    }

    /** P23, P24: Modbus CRC and common checksums of hex bytes. */
    fun checksums(s: String): EqResult {
        val d = hexBytes(s) ?: return fail("Type bytes in hex, for example 01 03 00 00 00 0A")
        if (d.size > 4000) return fail("Too many bytes (limit 4000)")
        fun h(x: Int, n: Int) = "0x" + Integer.toHexString(x).uppercase().padStart(n, '0')
        val modbus = crc16(d, 0xA001, 0xFFFF, true); val ccitt = crc16(d, 0x1021, 0xFFFF, false); val xmodem = crc16(d, 0x1021, 0, false); val kermit = crc16(d, 0x8408, 0, true)
        var c8 = 0; for (bt in d) { c8 = c8 xor (bt.toInt() and 0xFF); repeat(8) { c8 = if (c8 and 0x80 != 0) ((c8 shl 1) xor 0x07) and 0xFF else (c8 shl 1) and 0xFF } }
        val crc32 = java.util.zip.CRC32().also { it.update(d) }.value
        val sum = d.sumOf { it.toInt() and 0xFF } and 0xFF; val xor = d.fold(0) { a, b -> a xor (b.toInt() and 0xFF) }; val lrc = (-d.sumOf { it.toInt() and 0xFF }) and 0xFF
        val frame = d.joinToString(" ") { "%02X".format(java.util.Locale.ROOT, it) } + " %02X %02X".format(java.util.Locale.ROOT, modbus and 0xFF, modbus ushr 8)
        return EqResult(listOf(text("bytes", d.size.toString()), text("CRC-16 Modbus", h(modbus, 4) + "  (sent low byte first: %02X %02X)".format(java.util.Locale.ROOT, modbus and 0xFF, modbus ushr 8)), text("Modbus RTU frame with CRC", frame), text("CRC-16 CCITT-FALSE", h(ccitt, 4)), text("CRC-16 XMODEM", h(xmodem, 4)), text("CRC-16 KERMIT", h(kermit, 4)), text("CRC-8 (poly 07)", h(c8, 2)), text("CRC-32", h(crc32.toInt(), 8)), text("sum of bytes (8 bit)", h(sum, 2)), text("XOR of bytes", h(xor, 2)), text("Modbus ASCII LRC", h(lrc, 2))), "Polynomial, start value and bit order of each CRC are the usual published ones. A custom polynomial with generated C code is not in this tool")
    }

    /** P24: Hamming (7,4): 4 data bits give the code word, 7 bits are checked and corrected. */
    fun hamming(s: String): EqResult {
        val t = s.trim().replace(" ", "")
        if (!t.all { it == '0' || it == '1' } || (t.length != 4 && t.length != 7)) return fail("Type 4 data bits (1011) to encode, or 7 bits to check")
        val b = t.map { it - '0' }
        if (b.size == 4) {
            val d1 = b[0]; val d2 = b[1]; val d3 = b[2]; val d4 = b[3]
            val p1 = d1 xor d2 xor d4; val p2 = d1 xor d3 xor d4; val p3 = d2 xor d3 xor d4
            val w = listOf(p1, p2, d1, p3, d2, d3, d4)
            return EqResult(listOf(text("code word (p1 p2 d1 p3 d2 d3 d4)", w.joinToString("")), text("parity bits", "p1 = $p1, p2 = $p2, p3 = $p3")), "Hamming (7,4): bit positions 1 to 7 are p1 p2 d1 p3 d2 d3 d4; each parity bit makes its group even. It can correct any single wrong bit")
        }
        val s1 = b[0] xor b[2] xor b[4] xor b[6]; val s2 = b[1] xor b[2] xor b[5] xor b[6]; val s3 = b[3] xor b[4] xor b[5] xor b[6]
        val pos = s1 + 2 * s2 + 4 * s3; val fixed = b.toMutableList(); if (pos > 0) fixed[pos - 1] = fixed[pos - 1] xor 1
        return EqResult(listOf(text("syndrome", "$s3$s2$s1 = $pos"), text("result", if (pos == 0) "no single-bit error found" else "bit $pos is wrong and was flipped"), text("corrected code word", fixed.joinToString("")), text("data bits (d1 d2 d3 d4)", "${fixed[2]}${fixed[4]}${fixed[5]}${fixed[6]}")), "Two wrong bits cannot be told from one: the plain (7,4) code corrects one error only")
    }

    // ---------- P7 Base32, HTML ----------
    private const val B32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    private fun base32(d: ByteArray): String { val sb = StringBuilder(); var buf = 0; var bits = 0; for (x in d) { buf = (buf shl 8) or (x.toInt() and 0xFF); bits += 8; while (bits >= 5) { sb.append(B32[(buf shr (bits - 5)) and 31]); bits -= 5 }; buf = buf and ((1 shl bits) - 1) }; if (bits > 0) sb.append(B32[(buf shl (5 - bits)) and 31]); while (sb.length % 8 != 0) sb.append('='); return sb.toString() }
    private fun unbase32(s: String): ByteArray? { val t = s.trim().uppercase().trimEnd('='); if (t.isEmpty() || !t.all { it in B32 }) return null; val out = java.io.ByteArrayOutputStream(); var buf = 0; var bits = 0; for (c in t) { buf = (buf shl 5) or B32.indexOf(c); bits += 5; if (bits >= 8) { out.write((buf shr (bits - 8)) and 0xFF); bits -= 8; buf = buf and ((1 shl bits) - 1) } }; return out.toByteArray() }

    /** P7: Base32 and HTML escapes, both ways. */
    fun base32Html(s: String): EqResult {
        if (s.isEmpty()) return fail("Type some text")
        if (s.length > LIMIT) return fail("The text is too long")
        val esc = StringBuilder(); for (c in s) when (c) { '&' -> esc.append("&amp;"); '<' -> esc.append("&lt;"); '>' -> esc.append("&gt;"); '"' -> esc.append("&quot;"); '\'' -> esc.append("&#39;"); else -> esc.append(c) }
        val unesc = s.replace(Regex("&#(\\d{1,6});")) { m -> String(Character.toChars(m.groupValues[1].toInt().coerceIn(1, 0x10FFFF))) }.replace(Regex("&#[xX]([0-9a-fA-F]{1,6});")) { m -> String(Character.toChars(m.groupValues[1].toInt(16).coerceIn(1, 0x10FFFF))) }.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&nbsp;", " ").replace("&amp;", "&")
        val rows = arrayListOf(text("Base32 of the text", cut(base32(s.toByteArray(Charsets.UTF_8)))), text("HTML-escaped text", cut(esc.toString())), text("HTML entities turned back", cut(unesc)))
        unbase32(s)?.let { d -> val tx = String(d, Charsets.UTF_8); if (tx.none { it == '�' || (it < ' ' && it != '\n' && it != '\t') }) rows += text("the text read as Base32", cut(tx)) }
        return EqResult(rows, "Base32 is the RFC 4648 form (A to Z and 2 to 7), used in one-time password keys. Base64, hex and URL forms are in Encode")
    }

    // ---------- P33 password strength ----------
    private val COMMON = setOf("password", "123456", "12345678", "qwerty", "abc123", "111111", "letmein", "admin", "welcome", "iloveyou", "monkey", "dragon", "123456789", "1234567", "password1", "qwerty123", "000000", "123123", "sunshine", "football")

    /** P33: strength of a password, judged on this phone only. */
    fun passwordStrength(s: String): EqResult {
        if (s.isEmpty()) return fail("Type a password to test (it never leaves this phone)")
        if (s.length > 200) return fail("The password is too long to test (limit 200)")
        var pool = 0; if (s.any { it.isLowerCase() }) pool += 26; if (s.any { it.isUpperCase() }) pool += 26; if (s.any { it.isDigit() }) pool += 10; if (s.any { !it.isLetterOrDigit() }) pool += 33
        var bits = s.length * Math.log(maxOf(pool, 1).toDouble()) / Math.log(2.0)
        val notes = ArrayList<String>()
        if (s.lowercase() in COMMON) { bits = minOf(bits, 10.0); notes += "it is one of the most common passwords" }
        if (Regex("(.)\\1{2,}").containsMatchIn(s)) { bits -= 8; notes += "repeated characters" }
        val low = s.lowercase(); val seq = "abcdefghijklmnopqrstuvwxyz0123456789qwertyuiopasdfghjklzxcvbnm"
        if ((0..low.length - 4).any { low.substring(it, it + 4) in seq || low.substring(it, it + 4).reversed() in seq }) { bits -= 8; notes += "a keyboard or alphabet run" }
        if (s.length < 8) notes += "shorter than 8 characters"
        bits = maxOf(bits, 0.0)
        val grade = when { bits < 28 -> "very weak"; bits < 36 -> "weak"; bits < 60 -> "fair"; bits < 80 -> "strong"; else -> "very strong" }
        fun time(rate: Double): String { val secs = Math.pow(2.0, bits) / 2 / rate; return when { secs < 1 -> "instant"; secs < 3600 -> "${Math.round(secs / 60)} minutes or less"; secs < 86400 * 365 -> "${Math.round(secs / 86400)} days"; secs < 86400.0 * 365 * 1e6 -> "${ModeFmt.num(secs / (86400.0 * 365), 3)} years"; else -> "longer than anyone will wait" } }
        return EqResult(listOf(text("length", s.length.toString()), text("alphabet size used", pool.toString()), text("strength", grade + " (about ${Math.round(bits)} bits)"), text("found in a fast offline attack (10 billion/s)", time(1e10)), text("found by guessing online (1000/s)", time(1e3)), text("problems", if (notes.isEmpty()) "none found" else notes.joinToString(", "))), "A rough estimate from length and character types, minus a few known weak patterns. A long passphrase of random words beats a short password full of symbols. PEM certificate reading is not in this tool")
    }

    // ---------- P39 CSV ----------
    /** P39: CSV with a header row to JSON. */
    fun csvToJson(s: String): EqResult {
        if (s.isBlank()) return fail("Paste CSV text with the column names in the first line")
        if (s.length > LIMIT) return fail("The text is too long")
        val rows = ArrayList<List<String>>(); var cur = ArrayList<String>(); val f = StringBuilder(); var q = false; var i = 0
        val sep = if (s.lineSequence().first().count { it == ';' } > s.lineSequence().first().count { it == ',' }) ';' else ','
        while (i < s.length) { val c = s[i]
            if (q) { if (c == '"') { if (i + 1 < s.length && s[i + 1] == '"') { f.append('"'); i++ } else q = false } else f.append(c) }
            else when (c) { '"' -> q = true; sep -> { cur += f.toString(); f.setLength(0) }; '\r' -> {}; '\n' -> { cur += f.toString(); f.setLength(0); rows += cur; cur = ArrayList() }; else -> f.append(c) }
            i++ }
        if (q) return fail("A quote is not closed")
        if (f.isNotEmpty() || cur.isNotEmpty()) { cur += f.toString(); rows += cur }
        val data = rows.filter { r -> r.any { it.isNotEmpty() } }
        if (data.size < 2) return fail("Give a header line and at least one data line")
        val head = data[0]; val sb = StringBuilder("[")
        for ((k, r) in data.drop(1).withIndex()) { if (k > 0) sb.append(","); sb.append("\n  {"); head.indices.forEach { j -> if (j > 0) sb.append(", "); val v = r.getOrElse(j) { "" }; sb.append(quote(head[j])).append(": ").append(if (Regex("-?\\d+(\\.\\d+)?").matches(v) && !(v.length > 1 && v.startsWith("0") && !v.startsWith("0."))) v else quote(v)) }; sb.append("}") }
        sb.append("\n]")
        return EqResult(listOf(text("records", (data.size - 1).toString()), text("columns", head.joinToString(", ")), text("JSON", cut(sb.toString()))), "The separator (comma or semicolon) is found from the first line; quoted fields may hold commas and line breaks. Numbers stay numbers, but values with a leading zero stay text. XML and YAML are not in this tool")
    }

    // ---------- P8 HMAC ----------
    /** P8: HMAC of a message (first line the key, the rest the message). */
    fun hmac(s: String): EqResult {
        val nl = s.indexOf('\n')
        if (nl < 0) return fail("Type the key on the first line and the message below it")
        val key = s.substring(0, nl).trimEnd('\r'); val msg = s.substring(nl + 1)
        if (key.isEmpty() || msg.isEmpty()) return fail("The key and the message must not be empty")
        if (s.length > LIMIT) return fail("The text is too long")
        fun mac(alg: String): String { val m = javax.crypto.Mac.getInstance(alg); m.init(javax.crypto.spec.SecretKeySpec(key.toByteArray(Charsets.UTF_8), alg)); return m.doFinal(msg.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(java.util.Locale.ROOT, it) } }
        return EqResult(listOf(text("HMAC-SHA1", mac("HmacSHA1")), text("HMAC-SHA256", mac("HmacSHA256")), text("HMAC-SHA512", cut(mac("HmacSHA512")))), "The key is the first line (text, UTF-8) and the message is everything below. Worked on this phone only")
    }
}
