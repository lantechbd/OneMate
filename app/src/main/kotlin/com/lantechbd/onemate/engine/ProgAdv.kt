package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.BigInteger
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sqrt

/**
 * Programmer mode number tools, part 2 (catalog P3, P4, P11, P17, P18, P20, P23, P26, P31, P38): float formats, number
 * codes, microcontroller timing, bus timing, cache split, tables and screen sizes. All offline, textbook formulas.
 */
object ProgAdv {
    private fun fail(n: String) = ModeFmt.fail(n)
    private fun r(l: String, d: Double) = ModeFmt.r(l, d)
    private fun text(l: String, v: String) = ModeFmt.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = v[i].toDouble()
    private fun hex(x: Long, digits: Int) = "0x" + java.lang.Long.toHexString(x).uppercase().padStart(digits, '0').takeLast(digits)
    private fun bin(x: Long, bits: Int) = java.lang.Long.toBinaryString(x).padStart(bits, '0').takeLast(bits)

    private fun toHalf(f: Float): Int {
        val b = java.lang.Float.floatToIntBits(f); val sign = (b ushr 16) and 0x8000
        val ex = (b ushr 23) and 0xFF; val m = b and 0x7FFFFF
        if (ex == 0xFF) return sign or 0x7C00 or (if (m != 0) 0x200 else 0)
        val e = ex - 127 + 15
        if (e >= 31) return sign or 0x7C00
        if (e <= 0) {
            if (e < -10) return sign
            val mm = m or 0x800000; val shift = 14 - e
            var hm = mm ushr shift; val rem = mm and ((1 shl shift) - 1); val half = 1 shl (shift - 1)
            if (rem > half || (rem == half && (hm and 1) == 1)) hm++
            return sign or hm
        }
        var hm = m ushr 13; val rem = m and 0x1FFF
        if (rem > 0x1000 || (rem == 0x1000 && (hm and 1) == 1)) hm++
        return sign or ((e shl 10) + hm)
    }

    private fun fromHalf(h: Int): Double {
        val s = if (h and 0x8000 != 0) -1.0 else 1.0; val e = (h ushr 10) and 0x1F; val m = h and 0x3FF
        return when (e) { 0 -> s * m * 2.0.pow(-24); 31 -> if (m == 0) s * Double.POSITIVE_INFINITY else Double.NaN; else -> s * (1 + m / 1024.0) * 2.0.pow(e - 15) }
    }

    /** P3: a number in half, single or double precision (v = value, bits 16, 32 or 64). */
    fun ieee(v: List<BigDecimal>): EqResult {
        val x = v[0]; val bits = v[1].toInt()
        if (bits != 16 && bits != 32 && bits != 64) return fail("Bits must be 16, 32 or 64")
        val dv = x.toDouble()
        val raw: Long; val stored: Double; val eb: Int; val mb: Int
        when (bits) {
            16 -> { val h = toHalf(dv.toFloat()); raw = h.toLong(); stored = fromHalf(h); eb = 5; mb = 10 }
            32 -> { val f = dv.toFloat(); raw = java.lang.Float.floatToIntBits(f).toLong() and 0xFFFFFFFFL; stored = f.toDouble(); eb = 8; mb = 23 }
            else -> { raw = java.lang.Double.doubleToLongBits(dv); stored = dv; eb = 11; mb = 52 }
        }
        val sign = (raw ushr (bits - 1)) and 1; val ex = (raw ushr mb) and ((1L shl eb) - 1); val mant = raw and ((1L shl mb) - 1)
        val kind = when { ex == (1L shl eb) - 1 -> if (mant == 0L) "infinity" else "not a number"; ex == 0L -> if (mant == 0L) "zero" else "subnormal"; else -> "normal" }
        val rows = arrayListOf(text("hex", hex(raw, bits / 4)), text("bits (sign | exponent | fraction)", "$sign | ${bin(ex, eb)} | ${bin(mant, mb)}"), text("kind", kind), r("exponent stored", ex.toDouble()), r("bias", ((1L shl (eb - 1)) - 1).toDouble()), if (stored.isInfinite() || stored.isNaN()) text("value stored", stored.toString()) else r("value stored", stored))
        if (!stored.isInfinite() && !stored.isNaN()) { val err = BigDecimal(stored).subtract(x); rows += text("error (stored − typed)", err.round(java.math.MathContext(6)).toString()); if (x.signum() != 0) rows += r("relative error (%)", err.divide(x, java.math.MathContext(10)).abs().toDouble() * 100) }
        rows += r("decimal digits that are safe", when (bits) { 16 -> 3.0; 32 -> 7.0; else -> 15.0 })
        return EqResult(rows, "IEEE-754 binary16, binary32 and binary64, rounding to the nearest even value. The typed number is read as a double first, so 64-bit shows its own rounding of the typed digits")
    }

    /** P4: signed number codes (v = value, bits 4 to 64). */
    fun numberCodes(v: List<BigDecimal>): EqResult {
        val x = try { v[0].toBigIntegerExact() } catch (e: ArithmeticException) { return fail("Type a whole number") }
        val bits = v[1].toInt()
        if (bits !in 4..64) return fail("Bits must be 4 to 64")
        val lo = BigInteger.ONE.shiftLeft(bits - 1).negate(); val hi = BigInteger.ONE.shiftLeft(bits - 1).subtract(BigInteger.ONE)
        if (x < lo || x > hi) return fail("The value does not fit in $bits bits (range $lo to $hi)")
        val mask = BigInteger.ONE.shiftLeft(bits).subtract(BigInteger.ONE)
        val twos = x.and(mask); val neg = x.signum() < 0; val mag = x.abs()
        val ones = if (neg) mag.not().and(mask) else mag
        val sm = if (neg) mag.setBit(bits - 1) else mag
        val gray = mag.xor(mag.shiftRight(1))
        val bcd = mag.toString().map { (it - '0').toString(2).padStart(4, '0') }.joinToString(" ")
        fun b(y: BigInteger) = y.toString(2).padStart(bits, '0').chunked(4).joinToString(" ")
        return EqResult(listOf(text("two's complement", b(twos) + "  0x" + twos.toString(16).uppercase()), text("one's complement", b(ones)), text("sign and magnitude", b(sm)), text("Gray code of the size", gray.toString(2) + "  (binary of " + mag + " is " + mag.toString(2) + ")"), text("BCD of the size", bcd), text("range for $bits bits", "$lo to $hi")), "The size means the value without its sign. Base 2 to 36 conversion is in the Base-N tool")
    }

    /** P4: fixed point Q format (v = value, integer bits, fraction bits). */
    fun fixedPoint(v: List<BigDecimal>): EqResult {
        val x = d(v, 0); val m = v[1].toInt(); val n = v[2].toInt()
        if (m < 0 || n < 0 || m + n < 1 || m + n > 62) return fail("Integer plus fraction bits must be 1 to 62 (the sign bit is extra)")
        val scale = 2.0.pow(n); val maxv = 2.0.pow(m) - 1 / scale; val minv = -2.0.pow(m)
        if (x > maxv || x < minv) return fail("Out of range: $minv to $maxv")
        val raw = (x * scale).roundToLong(); val back = raw / scale; val w = m + n + 1
        return EqResult(listOf(text("format", "Q$m.$n (sign + $m integer + $n fraction bits = $w bits)"), r("raw integer", raw.toDouble()), text("hex ($w bits)", hex(raw, (w + 3) / 4)), r("value stored", back), r("error", back - x), r("step (resolution)", 1 / scale), text("range", "$minv to $maxv")), "Value = raw ÷ 2^n, rounded to nearest. Q15 is Q0.15 in 16 bits, Q31 is Q0.31 in 32 bits")
    }

    /** P17: UART baud setting (v = clock MHz, baud). */
    fun uartBaud(v: List<BigDecimal>): EqResult {
        val f = d(v, 0) * 1e6; val b = d(v, 1)
        if (f <= 0 || b <= 0) return fail("Clock and baud above zero")
        val rows = ArrayList<EqRow>()
        for ((name, div) in listOf("normal (16 samples)" to 16.0, "double speed (8 samples)" to 8.0)) {
            val u = Math.round(f / (div * b) - 1).toDouble()
            if (u < 0) { rows += text(name, "baud too high for this clock"); continue }
            val act = f / (div * (u + 1)); rows += r("$name: UBRR", u); rows += r("$name: actual baud", act); rows += r("$name: error (%)", (act - b) / b * 100)
        }
        val best = Math.round(f / b).toDouble()
        rows += r("integer divider (clock ÷ baud) for 32-bit style UARTs", best); rows += r("error with that divider (%)", (f / best - b) / b * 100)
        return EqResult(rows, "AVR formula UBRR = clock/(16·baud) − 1 (8 for double speed). Keep the error under about 2 % (under 1 % is safer). Other chips use a divider: the last two rows")
    }

    /** P17: timer compare value and PWM (v = clock MHz, wanted Hz, timer bits 8 or 16, 1 toggle (CTC) · 2 fast PWM). */
    fun timerPwm(v: List<BigDecimal>): EqResult {
        val f = d(v, 0) * 1e6; val t = d(v, 1); val bits = v[2].toInt(); val mode = v[3].toInt()
        if (f <= 0 || t <= 0 || (bits != 8 && bits != 16) || mode !in 1..2) return fail("Clock and frequency above zero; bits 8 or 16; mode 1 or 2")
        val maxTop = 2.0.pow(bits) - 1
        val rows = ArrayList<EqRow>(); var best = -1.0; var bestErr = Double.MAX_VALUE
        for (p in listOf(1, 8, 64, 256, 1024)) {
            val top = if (mode == 1) Math.round(f / (2.0 * p * t) - 1).toDouble() else Math.round(f / (p * t) - 1).toDouble()
            if (top < 1 || top > maxTop) { rows += text("prescaler $p", if (top < 1) "too fast for this prescaler" else "does not fit in $bits bits"); continue }
            val act = if (mode == 1) f / (2.0 * p * (top + 1)) else f / (p * (top + 1)); val err = abs(act - t) / t * 100
            rows += text("prescaler $p", "top = ${top.toLong()}, actual ${ModeFmt.num(act, 7)} Hz, error ${ModeFmt.num(err, 4)} %")
            if (err < bestErr - 1e-12) { bestErr = err; best = p.toDouble() }
        }
        if (best < 0) return fail("No prescaler gives this frequency in $bits bits")
        rows += r("best prescaler", best)
        return EqResult(rows, if (mode == 1) "CTC toggle output: f = clock/(2·N·(1 + OCR)). Smaller prescaler gives the finer step" else "Fast PWM: f = clock/(N·(1 + TOP)); duty = (compare + 1)/(TOP + 1)")
    }

    /** P17: ADC (v = bits, reference volts, count, volts). */
    fun adc(v: List<BigDecimal>): EqResult {
        val b = v[0].toInt(); val vr = d(v, 1); val cnt = d(v, 2); val vin = d(v, 3)
        if (b !in 4..24 || vr <= 0) return fail("Bits 4 to 24; reference above zero")
        val steps = 2.0.pow(b); val lsb = vr / steps
        val rows = arrayListOf(r("steps", steps), r("one step (V)", lsb), r("one step (mV)", lsb * 1000))
        if (cnt > 0) rows += r("volts for the count", cnt * lsb)
        if (vin > 0) { rows += r("count for the volts", Math.floor(vin / lsb).coerceAtMost(steps - 1)); rows += r("percent of full scale", vin / vr * 100) }
        return EqResult(rows, "Volts = count × Vref ÷ 2^bits (full scale count is 2^bits − 1, so the top code is one step below Vref). Count or volts 0 skips that part")
    }

    /** P17: I2C and SPI timing and pull-up (v = I2C Hz, bytes, supply V, bus pF, rise ns, SPI MHz). */
    fun busTiming(v: List<BigDecimal>): EqResult {
        val hz = d(v, 0); val n = d(v, 1); val vcc = d(v, 2); val cb = d(v, 3); val tr = d(v, 4); val spi = d(v, 5)
        if (hz <= 0 || n < 1 || vcc <= 0 || cb <= 0 || tr <= 0 || spi <= 0) return fail("All values above zero")
        val clocks = 9 * (n + 1) + 2
        val rmax = tr * 1e-9 / (0.8473 * cb * 1e-12); val rmin = (vcc - 0.4) / 0.003
        return EqResult(listOf(r("I2C: clock pulses (address + data + ACKs + start/stop)", clocks), r("I2C: time (µs)", clocks / hz * 1e6), r("I2C: data rate (bytes/s)", n / (clocks / hz)), r("SPI: time for the bytes (µs)", 8 * n / (spi * 1e6) * 1e6), r("pull-up, largest for the rise time (Ω)", rmax), r("pull-up, smallest for 3 mA sink (Ω)", rmin), text("pull-up check", if (rmax >= rmin) "choose a value between the two" else "bus capacitance too high for this rise time: lower the speed or the capacitance")), "I2C: 9 clocks per byte plus the address byte, start and stop (about 2). Pull-up limits: Rmax = tr/(0.8473·Cb), Rmin = (Vcc − 0.4 V)/3 mA. Rise time limits: standard 1000 ns, fast 300 ns, fast+ 120 ns")
    }

    /** P23: CAN bit timing (v = clock MHz, baud kbps, wanted sample point %). */
    fun canBit(v: List<BigDecimal>): EqResult {
        val f = d(v, 0) * 1e6; val br = d(v, 1) * 1000; val sp = d(v, 2)
        if (f <= 0 || br <= 0 || sp < 50 || sp > 95) return fail("Clock and baud above zero; sample point 50 to 95 %")
        var best: Triple<Int, Int, Double>? = null; var bestE = 1e9
        val rows = ArrayList<EqRow>()
        for (n in 8..25) {
            val brp = f / (br * n); val bi = Math.round(brp).toInt()
            if (bi < 1 || bi > 1024 || abs(brp - bi) > 1e-9) continue
            val t1 = Math.round(sp / 100 * n).toInt() - 1; val t2 = n - 1 - t1
            if (t1 < 1 || t2 < 1 || t1 > 16 || t2 > 8) continue
            val act = (1 + t1) * 100.0 / n; val e = abs(act - sp)
            rows += text("$n quanta", "prescaler $bi, TSEG1 $t1, TSEG2 $t2, sample point ${ModeFmt.num(act, 4)} %")
            if (e < bestE) { bestE = e; best = Triple(n, bi, act) }
        }
        if (best == null) return fail("No exact setting: change the clock or the baud rate")
        rows.add(0, text("best", "${best.first} time quanta, prescaler ${best.second}, sample point ${ModeFmt.num(best.third, 4)} %"))
        return EqResult(rows, "Bit time = 1 sync quantum + TSEG1 + TSEG2 quanta; SJW 1 to 4. Common aims: 87.5 % for 500 kbit/s, 75 to 80 % for 1 Mbit/s. Only exact (no error) settings are listed")
    }

    /** P23: UART frame (v = baud, data bits, parity 0 none 1 even or odd, stop bits, bytes). */
    fun uartFrame(v: List<BigDecimal>): EqResult {
        val b = d(v, 0); val db = d(v, 1); val par = d(v, 2); val st = d(v, 3); val n = d(v, 4)
        if (b <= 0 || db < 5 || db > 9 || (par != 0.0 && par != 1.0) || st < 1 || st > 2 || n < 1) return fail("Baud above zero; data bits 5 to 9; parity 0 or 1; stop bits 1 to 2")
        val bits = 1 + db + par + st
        return out("A frame is a start bit, the data bits, an optional parity bit and the stop bits", "bits in one frame" to bits, "time of one bit (µs)" to 1e6 / b, "time of one byte (µs)" to bits / b * 1e6, "bytes per second" to b / bits, "data share of the line (%)" to db / bits * 100, "time for the bytes (ms)" to n * bits / b * 1000)
    }
    private fun out(note: String, vararg p: Pair<String, Double>) = EqResult(p.map { r(it.first, it.second) }, note)

    /** P20: cache address split (v = address bits, cache KB, line bytes, ways, address). */
    fun cacheSplit(v: List<BigDecimal>): EqResult {
        val ab = v[0].toInt(); val kb = d(v, 1); val line = d(v, 2); val ways = d(v, 3); val addr = try { v[4].toBigIntegerExact() } catch (e: ArithmeticException) { return fail("Address must be a whole number") }
        fun pow2(x: Double) = x >= 1 && x == Math.floor(x) && (x.toLong() and (x.toLong() - 1)) == 0L
        if (ab !in 8..64 || !pow2(kb) || !pow2(line) || !pow2(ways)) return fail("Address bits 8 to 64; cache size, line and ways must be powers of two")
        val sets = kb * 1024 / line / ways
        if (sets < 1) return fail("The cache is too small for this line size and ways")
        val ob = (ln(line) / ln(2.0)).roundToLong().toInt(); val ib = (ln(sets) / ln(2.0)).roundToLong().toInt(); val tb = ab - ob - ib
        if (tb < 0) return fail("The address has too few bits for this cache")
        if (addr.signum() < 0 || addr.bitLength() > ab) return fail("The address does not fit in $ab bits")
        val offset = addr.and(BigInteger.ONE.shiftLeft(ob).subtract(BigInteger.ONE)); val index = addr.shiftRight(ob).and(BigInteger.ONE.shiftLeft(ib).subtract(BigInteger.ONE)); val tag = addr.shiftRight(ob + ib)
        return EqResult(listOf(r("sets", sets), r("offset bits", ob.toDouble()), r("index bits", ib.toDouble()), r("tag bits", tb.toDouble()), text("offset value", offset.toString()), text("index value", index.toString()), text("tag value", tag.toString() + "  (0x" + tag.toString(16).uppercase() + ")"), r("tag memory (bits, no valid bits)", sets * ways * tb)), "Address = tag | index | offset. Type the address in decimal. Struct padding is not in this tool")
    }

    /** P26: sine lookup table (v = points, DAC bits, 0 unsigned · 1 signed). */
    fun sineTable(v: List<BigDecimal>): EqResult {
        val n = v[0].toInt(); val bits = v[1].toInt(); val sg = v[2].toInt()
        if (n < 4 || n > 256 || bits !in 2..16 || sg !in 0..1) return fail("Points 4 to 256; bits 2 to 16; signed 0 or 1")
        val amp = if (sg == 1) 2.0.pow(bits - 1) - 1 else (2.0.pow(bits) - 1) / 2
        val vals = (0 until n).map { Math.round(amp * Math.sin(2 * Math.PI * it / n) + (if (sg == 1) 0.0 else amp)) }
        val rows = vals.chunked(8).mapIndexed { i, c -> text("${i * 8}…${i * 8 + c.size - 1}", c.joinToString(", ")) }.toMutableList()
        rows += text("as a C array", "const int16_t sine[$n] = {" + vals.joinToString(", ") + "};")
        rows += r("output frequency = update rate ÷ points (update rate 1000 Hz gives)", 1000.0 / n)
        return EqResult(rows, "One full sine cycle in $n steps, rounded to ${bits}-bit codes. Filter and FFT design are not in this tool")
    }

    private fun human(sec: Double): String {
        if (sec.isInfinite() || sec > 1e30) return "longer than the age of the universe"
        val u = listOf(1e-9 to "ns", 1e-6 to "µs", 1e-3 to "ms", 1.0 to "s", 60.0 to "min", 3600.0 to "hours", 86400.0 to "days", 31557600.0 to "years")
        var best = u[0]; for (x in u) if (sec >= x.first) best = x
        return ModeFmt.num(sec / best.first, 4) + " " + best.second + (if (sec >= 31557600.0 * 1e6) "  (" + ModeFmt.num(sec / 31557600.0, 3) + " years)" else "")
    }

    /** P31: time for n steps (v = n, steps per second). */
    fun bigO(v: List<BigDecimal>): EqResult {
        val n = d(v, 0); val sps = d(v, 1)
        if (n < 1 || sps <= 0 || n > 1e12) return fail("n from 1 to 10^12; steps per second above zero")
        fun t(steps: Double) = human(steps / sps)
        val l2 = log2(n)
        return EqResult(listOf(text("O(1)", t(1.0)), text("O(log n)  = ${ModeFmt.num(l2, 5)} steps", t(l2)), text("O(n)", t(n)), text("O(n log n)", t(n * l2)), text("O(n²)", t(n * n)), text("O(n³)", t(n * n * n)), text("O(2ⁿ)", if (n > 1000) "never" else t(2.0.pow(n))), text("O(n!)", if (n > 170) "never" else t(Math.exp((1..n.toInt()).sumOf { ln(it.toDouble()) })))), "Time for n steps at the given speed; real code has constants and caches. A phone does about 10^8 to 10^9 simple steps per second")
    }

    /** P38: screen size (v = width px, height px, diagonal inch). */
    fun screenSize(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val h = d(v, 1); val dg = d(v, 2)
        if (w <= 0 || h <= 0 || dg <= 0) return fail("All values above zero")
        val ppi = sqrt(w * w + h * h) / dg
        val bucket = listOf(120 to "ldpi", 160 to "mdpi", 240 to "hdpi", 320 to "xhdpi", 480 to "xxhdpi", 640 to "xxxhdpi")
        val nb = bucket.minByOrNull { abs(it.first - ppi) }!!
        val g = BigInteger.valueOf(w.toLong()).gcd(BigInteger.valueOf(h.toLong())).toDouble()
        val dens = nb.first / 160.0
        return EqResult(listOf(r("pixels per inch (PPI)", ppi), text("nearest Android density", "${nb.second} (${nb.first} dpi, scale ${ModeFmt.num(dens, 4)})"), r("width in dp", w / dens), r("height in dp", h / dens), text("aspect ratio", "${(w / g).toLong()} : ${(h / g).toLong()}"), r("width (cm)", w / ppi * 2.54), r("1 dp in pixels", dens), r("1 sp = 1 dp at normal font size, pixels", dens)), "dp = pixels ÷ (dpi ÷ 160). The real density of a phone is the maker's bucket, which can differ a little from the measured PPI")
    }

    /** P11: download time (v = size MB, speed Mbit/s, overhead %). */
    fun downloadTime(v: List<BigDecimal>): EqResult {
        val mb = d(v, 0); val sp = d(v, 1); val oh = d(v, 2)
        if (mb <= 0 || sp <= 0 || oh < 0 || oh >= 100) return fail("Size and speed above zero; overhead 0 to under 100 %")
        val s = mb * 8 / (sp * (1 - oh / 100))
        return EqResult(listOf(text("time", human(s)), r("seconds", s), r("real speed (MB/s)", sp * (1 - oh / 100) / 8), r("speed in Mbit/s ÷ 8 (MB/s, no overhead)", sp / 8)), "Size in megabytes (1 MB = 8 megabits) over the line speed; overhead is the share lost to protocol headers and retries (about 5 to 10 %)")
    }

    private val PORTS = mapOf(20 to "FTP data", 21 to "FTP control", 22 to "SSH, SFTP", 23 to "Telnet", 25 to "SMTP mail", 53 to "DNS", 67 to "DHCP server", 68 to "DHCP client", 69 to "TFTP", 80 to "HTTP", 110 to "POP3", 119 to "NNTP", 123 to "NTP time", 143 to "IMAP", 161 to "SNMP", 389 to "LDAP", 443 to "HTTPS", 445 to "SMB file sharing", 465 to "SMTPS", 502 to "Modbus TCP", 514 to "Syslog", 587 to "SMTP submission", 636 to "LDAPS", 993 to "IMAPS", 995 to "POP3S", 1433 to "SQL Server", 1883 to "MQTT", 3306 to "MySQL", 3389 to "Remote Desktop", 5060 to "SIP", 5432 to "PostgreSQL", 5672 to "AMQP", 5900 to "VNC", 6379 to "Redis", 8080 to "HTTP alternate", 8883 to "MQTT over TLS", 27017 to "MongoDB")

    /** P11: port number (v = port). */
    fun portName(v: List<BigDecimal>): EqResult {
        val p = v[0].toInt()
        if (p !in 0..65535 || v[0].stripTrailingZeros().scale() > 0) return fail("Port 0 to 65535")
        val range = if (p < 1024) "well-known (system) port" else if (p < 49152) "registered port" else "dynamic or private port"
        return EqResult(listOf(text("service", PORTS[p] ?: "no common service in this list"), text("range", range)), "About 40 common ports. A port number only says what usually runs there, not what is running")
    }

    /** P18: limits of integer types (v = bits). */
    fun typeLimits(v: List<BigDecimal>): EqResult {
        val b = v[0].toInt()
        if (b !in 1..128) return fail("Bits 1 to 128")
        val u = BigInteger.ONE.shiftLeft(b).subtract(BigInteger.ONE)
        val rows = arrayListOf(text("unsigned range", "0 to $u"), text("unsigned hex", "0x" + u.toString(16).uppercase()), r("digits of the largest", u.toString().length.toDouble()), r("bytes", ceil(b / 8.0)))
        if (b >= 2) { val hi = BigInteger.ONE.shiftLeft(b - 1).subtract(BigInteger.ONE); rows += text("signed range (two's complement)", "-" + hi.add(BigInteger.ONE) + " to " + hi) }
        return EqResult(rows, "Usual C types: char 8, short 16, int 32, long long 64 bits (long is 32 or 64). Operator precedence tables and command lists are not in this tool")
    }

    private val HTTP = mapOf(100 to "Continue", 101 to "Switching protocols", 200 to "OK", 201 to "Created", 202 to "Accepted", 204 to "No content", 206 to "Partial content", 301 to "Moved permanently", 302 to "Found (temporary redirect)", 303 to "See other", 304 to "Not modified", 307 to "Temporary redirect", 308 to "Permanent redirect", 400 to "Bad request", 401 to "Unauthorized (login needed)", 403 to "Forbidden", 404 to "Not found", 405 to "Method not allowed", 408 to "Request timeout", 409 to "Conflict", 410 to "Gone", 413 to "Payload too large", 415 to "Unsupported media type", 418 to "I am a teapot", 422 to "Unprocessable content", 429 to "Too many requests", 500 to "Internal server error", 501 to "Not implemented", 502 to "Bad gateway", 503 to "Service unavailable", 504 to "Gateway timeout")

    /** P18: HTTP status codes (v = code). */
    fun httpCode(v: List<BigDecimal>): EqResult {
        val c = v[0].toInt()
        if (c !in 100..599) return fail("Code 100 to 599")
        val cls = when (c / 100) { 1 -> "informational"; 2 -> "success"; 3 -> "redirect"; 4 -> "client error"; else -> "server error" }
        return EqResult(listOf(text("meaning", HTTP[c] ?: "not in this list"), text("class", cls)), "Common HTTP status codes")
    }
}
