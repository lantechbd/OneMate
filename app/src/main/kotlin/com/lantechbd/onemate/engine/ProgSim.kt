package com.lantechbd.onemate.engine

import java.math.BigInteger
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

/**
 * Programmer mode learning tools (catalog P21 assembly, P29 CPU simulator, P30 logic lab, P32 AES/RSA/ECC): the open RISC-V
 * RV32I base instruction set, small logic circuits and toy cryptography. Everything runs on this phone only.
 */
object ProgSim {
    private fun fail(n: String) = ModeFmt.fail(n)
    private fun text(l: String, v: String) = ModeFmt.text(l, v)
    private fun hex8(v: Int) = "0x" + Integer.toHexString(v).uppercase().padStart(8, '0')

    // ---------- RV32I tables ----------
    private val ABI = listOf("zero", "ra", "sp", "gp", "tp", "t0", "t1", "t2", "s0", "s1", "a0", "a1", "a2", "a3", "a4", "a5", "a6", "a7",
        "s2", "s3", "s4", "s5", "s6", "s7", "s8", "s9", "s10", "s11", "t3", "t4", "t5", "t6")
    private fun reg(tok: String): Int? {
        val t = tok.trim().lowercase()
        if (t == "fp") return 8
        if (t.startsWith("x")) { val n = t.substring(1).toIntOrNull(); return if (n != null && n in 0..31) n else null }
        val k = ABI.indexOf(t); return if (k >= 0) k else null
    }
    private fun imm(tok: String): Long? {
        val t = tok.trim().lowercase()
        return try {
            if (t.startsWith("-0x")) -java.lang.Long.parseLong(t.substring(3), 16)
            else if (t.startsWith("0x")) java.lang.Long.parseLong(t.substring(2), 16)
            else if (t.startsWith("0b")) java.lang.Long.parseLong(t.substring(2), 2)
            else t.toLong()
        } catch (e: NumberFormatException) { null }
    }
    private val R_OPS = mapOf("add" to (0 to 0x00), "sub" to (0 to 0x20), "sll" to (1 to 0), "slt" to (2 to 0), "sltu" to (3 to 0),
        "xor" to (4 to 0), "srl" to (5 to 0), "sra" to (5 to 0x20), "or" to (6 to 0), "and" to (7 to 0))
    private val I_OPS = mapOf("addi" to 0, "slti" to 2, "sltiu" to 3, "xori" to 4, "ori" to 6, "andi" to 7)
    private val SH_OPS = mapOf("slli" to (1 to 0x00), "srli" to (5 to 0x00), "srai" to (5 to 0x20))
    private val L_OPS = mapOf("lb" to 0, "lh" to 1, "lw" to 2, "lbu" to 4, "lhu" to 5)
    private val S_OPS = mapOf("sb" to 0, "sh" to 1, "sw" to 2)
    private val B_OPS = mapOf("beq" to 0, "bne" to 1, "blt" to 4, "bge" to 5, "bltu" to 6, "bgeu" to 7)

    private class AsmErr(val msg: String) : Exception(msg)
    private fun e(m: String): Nothing = throw AsmErr(m)
    private fun r(tok: String?): Int = reg(tok ?: e("A register is missing")) ?: e("Unknown register: " + tok)
    private fun fit(v: Long, bits: Int, signed: Boolean = true): Int {
        val lo = if (signed) -(1L shl (bits - 1)) else 0L; val hi = if (signed) (1L shl (bits - 1)) - 1 else (1L shl bits) - 1
        if (v < lo || v > hi) e("The number $v does not fit in $bits bits ($lo to $hi)")
        return v.toInt()
    }
    private fun rType(f7: Int, rs2: Int, rs1: Int, f3: Int, rd: Int, op: Int) = (f7 shl 25) or (rs2 shl 20) or (rs1 shl 15) or (f3 shl 12) or (rd shl 7) or op
    private fun iType(i: Int, rs1: Int, f3: Int, rd: Int, op: Int) = ((i and 0xFFF) shl 20) or (rs1 shl 15) or (f3 shl 12) or (rd shl 7) or op
    private fun sType(i: Int, rs2: Int, rs1: Int, f3: Int, op: Int) = (((i shr 5) and 0x7F) shl 25) or (rs2 shl 20) or (rs1 shl 15) or (f3 shl 12) or ((i and 0x1F) shl 7) or op
    private fun bType(i: Int, rs2: Int, rs1: Int, f3: Int, op: Int) =
        (((i shr 12) and 1) shl 31) or (((i shr 5) and 0x3F) shl 25) or (rs2 shl 20) or (rs1 shl 15) or (f3 shl 12) or (((i shr 1) and 0xF) shl 8) or (((i shr 11) and 1) shl 7) or op
    private fun uType(i: Int, rd: Int, op: Int) = (i shl 12) or (rd shl 7) or op
    private fun jType(i: Int, rd: Int) =
        (((i shr 20) and 1) shl 31) or (((i shr 1) and 0x3FF) shl 21) or (((i shr 11) and 1) shl 20) or (((i shr 12) and 0xFF) shl 12) or (rd shl 7) or 0x6F

    /** Expands pseudo instructions to real ones (text form), so the sizes of lines are known before the labels are placed. */
    private fun expand(mn: String, a: List<String>): List<Pair<String, List<String>>> = when (mn) {
        "nop" -> listOf("addi" to listOf("x0", "x0", "0"))
        "mv" -> { if (a.size != 2) e("mv needs two registers"); listOf("addi" to listOf(a[0], a[1], "0")) }
        "j" -> { if (a.size != 1) e("j needs a label or an offset"); listOf("jal" to listOf("x0", a[0])) }
        "ret" -> listOf("jalr" to listOf("x0", "x1", "0"))
        "li" -> {
            if (a.size != 2) e("li needs a register and a number")
            val v = imm(a[1]) ?: e("li needs a number")
            if (v < -2048 || v > 2047) {
                if (v < Int.MIN_VALUE || v > 0xFFFFFFFFL) e("The number does not fit in 32 bits")
                val w = v.toInt(); val lo = (w shl 20) shr 20; val hi = (w - lo) ushr 12
                listOf("lui" to listOf(a[0], hi.toString()), "addi" to listOf(a[0], a[0], lo.toString()))
            } else listOf("addi" to listOf(a[0], "x0", v.toString()))
        }
        else -> listOf(mn to a)
    }

    private fun encode(mn: String, a: List<String>, pc: Int, labels: Map<String, Int>): Int {
        fun target(tok: String): Long = labels[tok.lowercase()]?.let { (it - pc).toLong() } ?: (imm(tok) ?: e("Unknown label or number: " + tok))
        R_OPS[mn]?.let { (f3, f7) -> if (a.size != 3) e("$mn needs rd, rs1, rs2"); return rType(f7, r(a[2]), r(a[1]), f3, r(a[0]), 0x33) }
        I_OPS[mn]?.let { f3 -> if (a.size != 3) e("$mn needs rd, rs1, imm"); return iType(fit(imm(a[2]) ?: e("Bad number: " + a[2]), 12), r(a[1]), f3, r(a[0]), 0x13) }
        SH_OPS[mn]?.let { (f3, f7) -> if (a.size != 3) e("$mn needs rd, rs1, shift"); return iType((f7 shl 5) or fit(imm(a[2]) ?: e("Bad number: " + a[2]), 5, false), r(a[1]), f3, r(a[0]), 0x13) }
        if (mn in L_OPS || mn in S_OPS) {
            if (a.size != 2) e("$mn needs a register and offset(base)")
            val m = Regex("^(-?\\w*)\\((\\w+)\\)$").find(a[1].replace(" ", "")) ?: e("Write the address as offset(register), for example 4(sp)")
            val off = fit(if (m.groupValues[1].isEmpty()) 0L else (imm(m.groupValues[1]) ?: e("Bad offset")), 12)
            val base = r(m.groupValues[2])
            return if (mn in L_OPS) iType(off, base, L_OPS.getValue(mn), r(a[0]), 0x03) else sType(off, r(a[0]), base, S_OPS.getValue(mn), 0x23)
        }
        B_OPS[mn]?.let { f3 ->
            if (a.size != 3) e("$mn needs rs1, rs2, target")
            val off = target(a[2]); if (off % 2 != 0L) e("A branch offset must be even")
            return bType(fit(off, 13), r(a[1]), r(a[0]), f3, 0x63)
        }
        when (mn) {
            "lui", "auipc" -> { if (a.size != 2) e("$mn needs rd and a 20-bit number"); return uType(fit(imm(a[1]) ?: e("Bad number: " + a[1]), 20, false), r(a[0]), if (mn == "lui") 0x37 else 0x17) }
            "jal" -> {
                val (rd, t) = if (a.size == 1) 1 to a[0] else if (a.size == 2) r(a[0]) to a[1] else e("jal needs rd and a target")
                val off = target(t); if (off % 2 != 0L) e("A jump offset must be even")
                return jType(fit(off, 21), rd)
            }
            "jalr" -> {
                if (a.size == 3) return iType(fit(imm(a[2]) ?: e("Bad number: " + a[2]), 12), r(a[1]), 0, r(a[0]), 0x67)
                if (a.size == 2) {
                    val m = Regex("^(-?\\w*)\\((\\w+)\\)$").find(a[1].replace(" ", "")) ?: e("Write jalr rd, offset(rs1)")
                    return iType(fit(if (m.groupValues[1].isEmpty()) 0L else (imm(m.groupValues[1]) ?: e("Bad offset")), 12), r(m.groupValues[2]), 0, r(a[0]), 0x67)
                }
                e("jalr needs rd, rs1, imm")
            }
            "ecall" -> return 0x00000073
            "ebreak" -> return 0x00100073
        }
        e("Unknown instruction: " + mn)
    }

    private class Line(val no: Int, val mn: String, val args: List<String>)

    /** Splits the program into instructions and labels; returns the instruction list and label addresses. */
    private fun parseProgram(src: String): Pair<List<Line>, Map<String, Int>> {
        val ins = ArrayList<Line>(); val labels = HashMap<String, Int>()
        var no = 0
        for (raw in src.lines()) {
            no++
            var ln = raw.substringBefore('#').substringBefore("//").trim()
            while (true) {
                val c = ln.indexOf(':'); if (c <= 0 || !ln.substring(0, c).all { it.isLetterOrDigit() || it == '_' || it == '.' }) break
                val name = ln.substring(0, c).lowercase()
                if (labels.containsKey(name)) e("Line $no: the label $name is used twice")
                labels[name] = ins.size * 4; ln = ln.substring(c + 1).trim()
            }
            if (ln.isEmpty()) continue
            val sp = ln.indexOfFirst { it.isWhitespace() }
            val mn = (if (sp < 0) ln else ln.substring(0, sp)).lowercase()
            val args = if (sp < 0) emptyList() else ln.substring(sp).split(',').map { it.trim() }.filter { it.isNotEmpty() }
            try { for ((m2, a2) in expand(mn, args)) ins += Line(no, m2, a2) } catch (x: AsmErr) { e("Line $no: " + x.msg) }
        }
        return ins to labels
    }

    private fun assemble(src: String): Pair<List<Line>, IntArray> {
        val (ins, labels) = parseProgram(src)
        if (ins.size > 2000) e("At most 2000 instructions")
        val words = IntArray(ins.size)
        for ((k, l) in ins.withIndex()) words[k] = try { encode(l.mn, l.args, k * 4, labels) } catch (x: AsmErr) { e("Line ${l.no}: " + x.msg) }
        return ins to words
    }

    // ---------- decoding ----------
    private fun sx(v: Int, bits: Int) = (v shl (32 - bits)) shr (32 - bits)
    private fun immI(w: Int) = w shr 20
    private fun immS(w: Int) = ((w shr 25) shl 5) or ((w shr 7) and 0x1F)
    private fun immB(w: Int) = sx((((w shr 31) and 1) shl 12) or (((w shr 7) and 1) shl 11) or (((w shr 25) and 0x3F) shl 5) or (((w shr 8) and 0xF) shl 1), 13)
    private fun immJ(w: Int) = sx((((w shr 31) and 1) shl 20) or (((w shr 12) and 0xFF) shl 12) or (((w shr 20) and 1) shl 11) or (((w shr 21) and 0x3FF) shl 1), 21)
    private fun x(n: Int) = "x$n"

    private fun disasm(w: Int): String? {
        val op = w and 0x7F; val rd = (w shr 7) and 31; val f3 = (w shr 12) and 7; val rs1 = (w shr 15) and 31; val rs2 = (w shr 20) and 31; val f7 = (w shr 25) and 0x7F
        return when (op) {
            0x33 -> R_OPS.entries.firstOrNull { it.value == (f3 to f7) }?.let { "${it.key} ${x(rd)}, ${x(rs1)}, ${x(rs2)}" }
            0x13 -> if (f3 == 1 || f3 == 5) SH_OPS.entries.firstOrNull { it.value == (f3 to f7) }?.let { "${it.key} ${x(rd)}, ${x(rs1)}, $rs2" }
                    else I_OPS.entries.firstOrNull { it.value == f3 }?.let { "${it.key} ${x(rd)}, ${x(rs1)}, ${immI(w)}" }
            0x03 -> L_OPS.entries.firstOrNull { it.value == f3 }?.let { "${it.key} ${x(rd)}, ${immI(w)}(${x(rs1)})" }
            0x23 -> S_OPS.entries.firstOrNull { it.value == f3 }?.let { "${it.key} ${x(rs2)}, ${immS(w)}(${x(rs1)})" }
            0x63 -> B_OPS.entries.firstOrNull { it.value == f3 }?.let { "${it.key} ${x(rs1)}, ${x(rs2)}, ${immB(w)}" }
            0x37 -> "lui ${x(rd)}, ${(w ushr 12)}"
            0x17 -> "auipc ${x(rd)}, ${(w ushr 12)}"
            0x6F -> "jal ${x(rd)}, ${immJ(w)}"
            0x67 -> if (f3 == 0) "jalr ${x(rd)}, ${immI(w)}(${x(rs1)})" else null
            0x73 -> if (w == 0x73) "ecall" else if (w == 0x00100073) "ebreak" else null
            else -> null
        }
    }

    private fun fields(w: Int): String {
        val b = Integer.toBinaryString(w).padStart(32, '0')
        return when (w and 0x7F) {
            0x33 -> "R-type: funct7 ${b.substring(0, 7)} · rs2 ${b.substring(7, 12)} · rs1 ${b.substring(12, 17)} · funct3 ${b.substring(17, 20)} · rd ${b.substring(20, 25)} · opcode ${b.substring(25)}"
            0x13, 0x03, 0x67, 0x73 -> "I-type: imm[11:0] ${b.substring(0, 12)} · rs1 ${b.substring(12, 17)} · funct3 ${b.substring(17, 20)} · rd ${b.substring(20, 25)} · opcode ${b.substring(25)}"
            0x23 -> "S-type: imm[11:5] ${b.substring(0, 7)} · rs2 ${b.substring(7, 12)} · rs1 ${b.substring(12, 17)} · funct3 ${b.substring(17, 20)} · imm[4:0] ${b.substring(20, 25)} · opcode ${b.substring(25)}"
            0x63 -> "B-type: imm[12|10:5] ${b.substring(0, 7)} · rs2 ${b.substring(7, 12)} · rs1 ${b.substring(12, 17)} · funct3 ${b.substring(17, 20)} · imm[4:1|11] ${b.substring(20, 25)} · opcode ${b.substring(25)}"
            0x37, 0x17 -> "U-type: imm[31:12] ${b.substring(0, 20)} · rd ${b.substring(20, 25)} · opcode ${b.substring(25)}"
            0x6F -> "J-type: imm[20|10:1|11|19:12] ${b.substring(0, 20)} · rd ${b.substring(20, 25)} · opcode ${b.substring(25)}"
            else -> "unknown format: $b"
        }
    }

    /** P21: assembly lines to machine code (hex), or a hex word back to assembly. RV32I base instructions. */
    fun assembly(s: String): EqResult {
        val t = s.trim()
        if (t.isEmpty()) return fail("Type an instruction such as addi x5, x0, 10, or a hex word such as 0x00A00293")
        if (t.length > 20_000) return fail("The text is too long")
        try {
            val single = Regex("^(0x)?[0-9a-fA-F]{8}$").matches(t.replace(" ", ""))
            if (single) {
                val w = java.lang.Long.parseLong(t.replace(" ", "").removePrefix("0x"), 16).toInt()
                val a = disasm(w) ?: return fail("This word is not an RV32I base instruction")
                return EqResult(listOf(text("assembly", a), text("fields", fields(w)), text("hex", hex8(w))), "RISC-V RV32I base instructions only; registers are shown as x0 to x31")
            }
            val (ins, words) = assemble(t)
            if (ins.isEmpty()) return fail("No instruction found")
            val rows = ArrayList<EqRow>()
            rows += text("machine code (hex)", words.joinToString("\n") { hex8(it) })
            if (words.size <= 8) for ((k, w) in words.withIndex()) rows += text("fields of " + (k + 1), fields(w))
            rows += text("instructions · bytes", "${words.size} · ${words.size * 4}")
            return EqResult(rows, "RISC-V RV32I base instructions with nop, mv, li, j, ret; labels work in branches and jumps")
        } catch (x: AsmErr) { return fail(x.msg) }
    }

    // ---------- P29 CPU simulator ----------
    /** P29: a program of RV32I lines is assembled and run from address 0 until ecall, the end, or 20000 steps. */
    fun cpu(s: String): EqResult {
        if (s.isBlank()) return fail("Type a small program, for example: li a0, 5 / li a1, 7 / add a2, a0, a1 / ecall")
        if (s.length > 20_000) return fail("The text is too long")
        val words: IntArray
        try { words = assemble(s).second } catch (x: AsmErr) { return fail(x.msg) }
        if (words.isEmpty()) return fail("No instruction found")
        val regs = IntArray(32); val mem = ByteArray(4096)
        var pc = 0; var steps = 0; var stop = "reached the end of the program"
        val trace = StringBuilder()
        fun rd(a: Int, n: Int, signed: Boolean): Int {
            if (a < 0 || a + n > mem.size) throw AsmErr("memory address $a is outside the 4096-byte data memory")
            var v = 0; for (i in n - 1 downTo 0) v = (v shl 8) or (mem[a + i].toInt() and 0xFF)
            return if (signed && n < 4) sx(v, n * 8) else v
        }
        fun wr(a: Int, n: Int, v: Int) {
            if (a < 0 || a + n > mem.size) throw AsmErr("memory address $a is outside the 4096-byte data memory")
            for (i in 0 until n) mem[a + i] = ((v shr (8 * i)) and 0xFF).toByte()
        }
        try {
            while (pc >= 0 && pc / 4 < words.size && pc % 4 == 0) {
                if (steps >= 20000) { stop = "stopped after 20000 steps (a loop that does not end?)"; break }
                val w = words[pc / 4]; steps++
                val op = w and 0x7F; val rdI = (w shr 7) and 31; val f3 = (w shr 12) and 7; val a = regs[(w shr 15) and 31]; val b = regs[(w shr 20) and 31]; val f7 = (w shr 25) and 0x7F
                var next = pc + 4; var res: Int? = null
                when (op) {
                    0x33 -> res = when (f3) {
                        0 -> if (f7 == 0x20) a - b else a + b
                        1 -> a shl (b and 31); 2 -> if (a < b) 1 else 0
                        3 -> if (Integer.compareUnsigned(a, b) < 0) 1 else 0
                        4 -> a xor b; 5 -> if (f7 == 0x20) a shr (b and 31) else a ushr (b and 31)
                        6 -> a or b; else -> a and b
                    }
                    0x13 -> { val i = immI(w); res = when (f3) {
                        0 -> a + i; 2 -> if (a < i) 1 else 0; 3 -> if (Integer.compareUnsigned(a, i) < 0) 1 else 0
                        4 -> a xor i; 6 -> a or i; 7 -> a and i
                        1 -> a shl ((w shr 20) and 31); else -> if (f7 == 0x20) a shr ((w shr 20) and 31) else a ushr ((w shr 20) and 31)
                    } }
                    0x03 -> res = when (f3) { 0 -> rd(a + immI(w), 1, true); 1 -> rd(a + immI(w), 2, true); 2 -> rd(a + immI(w), 4, false); 4 -> rd(a + immI(w), 1, false) and 0xFF; else -> rd(a + immI(w), 2, false) and 0xFFFF }
                    0x23 -> wr(a + immS(w), if (f3 == 0) 1 else if (f3 == 1) 2 else 4, b)
                    0x63 -> {
                        val take = when (f3) { 0 -> a == b; 1 -> a != b; 4 -> a < b; 5 -> a >= b; 6 -> Integer.compareUnsigned(a, b) < 0; else -> Integer.compareUnsigned(a, b) >= 0 }
                        if (take) next = pc + immB(w)
                    }
                    0x37 -> res = w and 0xFFFFF000.toInt()
                    0x17 -> res = pc + (w and 0xFFFFF000.toInt())
                    0x6F -> { res = pc + 4; next = pc + immJ(w) }
                    0x67 -> { res = pc + 4; next = (a + immI(w)) and 1.inv() }
                    0x73 -> { stop = if (w == 0x73) "ecall" else "ebreak"; if (steps <= 30) trace.append(String.format("%03X  %s\n", pc, stop)); pc = next; break }
                    else -> throw AsmErr("cannot run word " + hex8(w))
                }
                if (res != null && rdI != 0) regs[rdI] = res
                if (steps <= 30) trace.append(String.format("%03X  %-22s", pc, disasm(w) ?: "?")).append(if (res != null && rdI != 0) "  x$rdI = $res" else "").append("\n")
                pc = next
            }
        } catch (x: AsmErr) { return fail("Step $steps: " + x.msg) }
        val shown = StringBuilder()
        for (i in 1..31) if (regs[i] != 0) shown.append(String.format("x%-2d (%s)  %d  %s\n", i, ABI[i], regs[i], hex8(regs[i])))
        return EqResult(listOf(
            text("stopped", "$stop after $steps steps, pc = $pc"),
            text("registers that are not 0", if (shown.isEmpty()) "all 0" else shown.toString().trimEnd()),
            text("first steps", trace.toString().trimEnd().ifEmpty { "-" }),
        ), "A teaching model: RV32I base instructions, 4096 bytes of data memory from address 0, ecall stops the run")
    }

    // ---------- P30 logic lab ----------
    private fun bit(t: String): Int? = when (t) { "0" -> 0; "1" -> 1; else -> null }
    private fun bits(t: String, n: Int): List<Int>? = if (t.length == n && t.all { it == '0' || it == '1' }) t.map { it - '0' } else null
    private const val LOGIC_HELP = "Commands: ha a b · fa a b cin · add4 a b (4-bit) · mux2 d0 d1 s · mux4 d0d1d2d3 s (0-3) · dec2 s · enc4 d3d2d1d0 · cmp4 a b · d / t / sr / jk with the inputs for each clock, for example jk 10 01 11"

    /** P30: gates and small circuits: adders, multiplexers, decoder, encoder, comparator and flip-flops. */
    fun logicLab(s: String): EqResult {
        val w = s.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (w.isEmpty()) return fail(LOGIC_HELP)
        val a = w.drop(1)
        fun bad(): EqResult = fail("Check the inputs. " + LOGIC_HELP)
        when (w[0]) {
            "ha" -> { val x = bit(a.getOrNull(0) ?: ""); val y = bit(a.getOrNull(1) ?: ""); if (a.size != 2 || x == null || y == null) return bad()
                return EqResult(listOf(text("sum = a XOR b", (x xor y).toString()), text("carry = a AND b", (x and y).toString())), "Half adder: one XOR gate and one AND gate") }
            "fa" -> { val x = bit(a.getOrNull(0) ?: ""); val y = bit(a.getOrNull(1) ?: ""); val c = bit(a.getOrNull(2) ?: ""); if (a.size != 3 || x == null || y == null || c == null) return bad()
                val sum = x xor y xor c; val co = (x and y) or (c and (x xor y))
                return EqResult(listOf(text("sum = a XOR b XOR cin", sum.toString()), text("carry out = ab + cin(a XOR b)", co.toString()), text("as a number", (x + y + c).toString())), "Full adder: two half adders and an OR gate") }
            "add4" -> { val x = bits(a.getOrNull(0) ?: "", 4); val y = bits(a.getOrNull(1) ?: "", 4); if (a.size != 2 || x == null || y == null) return bad()
                var c = 0; val out = IntArray(4); val carries = StringBuilder()
                for (i in 3 downTo 0) { out[i] = x[i] xor y[i] xor c; c = (x[i] and y[i]) or (c and (x[i] xor y[i])); carries.insert(0, c) }
                val n = Integer.parseInt(a[0], 2) + Integer.parseInt(a[1], 2)
                return EqResult(listOf(text("sum (4 bits)", out.joinToString("")), text("carry out", c.toString()), text("carry after each stage (bit 3 to 0)", carries.toString()), text("as numbers", Integer.parseInt(a[0], 2).toString() + " + " + Integer.parseInt(a[1], 2) + " = " + n)), "Ripple-carry adder made of four full adders") }
            "mux2" -> { val d0 = bit(a.getOrNull(0) ?: ""); val d1 = bit(a.getOrNull(1) ?: ""); val sel = bit(a.getOrNull(2) ?: ""); if (a.size != 3 || d0 == null || d1 == null || sel == null) return bad()
                return EqResult(listOf(text("output", (if (sel == 0) d0 else d1).toString()), text("formula", "Y = d0·!s + d1·s")), null) }
            "mux4" -> { val d = bits(a.getOrNull(0) ?: "", 4); val sel = a.getOrNull(1)?.toIntOrNull(); if (a.size != 2 || d == null || sel == null || sel !in 0..3) return bad()
                return EqResult(listOf(text("output", d[sel].toString()), text("selected input", "d$sel")), "Inputs are typed as d0d1d2d3") }
            "dec2" -> { val sel = a.getOrNull(0)?.toIntOrNull(); if (a.size != 1 || sel == null || sel !in 0..3) return bad()
                return EqResult(listOf(text("outputs Y3 Y2 Y1 Y0", (3 downTo 0).joinToString("") { if (it == sel) "1" else "0" })), "2-to-4 decoder: one output is 1") }
            "enc4" -> { val d = bits(a.getOrNull(0) ?: "", 4); if (a.size != 1 || d == null) return bad()
                val hi = (0..3).filter { d[3 - it] == 1 }.maxOrNull()
                return EqResult(listOf(text("valid", if (hi == null) "0" else "1"), text("code (2 bits)", if (hi == null) "00" else Integer.toBinaryString(hi).padStart(2, '0'))), "Priority encoder: the highest input that is 1 wins; typed as d3d2d1d0") }
            "cmp4" -> { val x = bits(a.getOrNull(0) ?: "", 4); val y = bits(a.getOrNull(1) ?: "", 4); if (a.size != 2 || x == null || y == null) return bad()
                val p = Integer.parseInt(a[0], 2); val q = Integer.parseInt(a[1], 2)
                return EqResult(listOf(text("A > B · A = B · A < B", "${if (p > q) 1 else 0} · ${if (p == q) 1 else 0} · ${if (p < q) 1 else 0}"), text("as numbers", "$p and $q")), null) }
            "d", "t", "sr", "jk" -> {
                if (a.isEmpty() || a.size > 24) return bad()
                var q = 0; val seq = StringBuilder("clock · inputs → Q\n0 · start → 0\n")
                for ((i, tok) in a.withIndex()) {
                    val v = tok.map { it - '0' }
                    if (tok.any { it != '0' && it != '1' } || tok.length != (if (w[0] == "d" || w[0] == "t") 1 else 2)) return bad()
                    when (w[0]) {
                        "d" -> q = v[0]; "t" -> if (v[0] == 1) q = 1 - q
                        "sr" -> { if (v[0] == 1 && v[1] == 1) return fail("S = 1 and R = 1 together is not allowed in an SR flip-flop"); if (v[0] == 1) q = 1 else if (v[1] == 1) q = 0 }
                        else -> q = if (v[0] == 0 && v[1] == 0) q else if (v[0] == 1 && v[1] == 0) 1 else if (v[0] == 0) 0 else 1 - q
                    }
                    seq.append(i + 1).append(" · ").append(tok).append(" → ").append(q).append("\n")
                }
                return EqResult(listOf(text("Q after each clock", seq.toString().trimEnd()), text("final Q", q.toString())), "One input per clock edge (S then R, or J then K); Q starts at 0")
            }
        }
        return fail("Unknown command. " + LOGIC_HELP)
    }

    // ---------- P32 AES, RSA, ECC (toy) ----------
    private fun big(t: String?): BigInteger? = try { if (t == null) null else BigInteger(t) } catch (e: NumberFormatException) { null }

    /** RSA with small numbers: p q e m (all whole numbers). */
    fun rsaToy(s: String): EqResult {
        val w = s.trim().split(Regex("[\\s,]+")).filter { it.isNotEmpty() }
        val p = big(w.getOrNull(0)); val q = big(w.getOrNull(1)); val e = big(w.getOrNull(2)); val m = big(w.getOrNull(3))
        if (w.size != 4 || p == null || q == null || e == null || m == null) return fail("Type four whole numbers: p q e m, for example 61 53 17 65")
        if (p.bitLength() > 62 || q.bitLength() > 62) return fail("This toy uses primes under 2^62")
        if (!p.isProbablePrime(40) || !q.isProbablePrime(40)) return fail("p and q must be prime")
        if (p == q) return fail("p and q must be different")
        val n = p * q; val phi = (p - BigInteger.ONE) * (q - BigInteger.ONE)
        if (e < BigInteger.valueOf(2L) || e >= phi || e.gcd(phi) != BigInteger.ONE) return fail("e must be between 2 and φ and share no factor with φ = " + phi)
        if (m.signum() < 0 || m >= n) return fail("The message number m must be from 0 to n − 1 (n = $n)")
        val d = e.modInverse(phi); val c = m.modPow(e, n)
        return EqResult(listOf(
            text("n = p × q", n.toString()), text("φ = (p−1)(q−1)", phi.toString()), text("private d = e⁻¹ mod φ", d.toString()),
            text("public key (e, n)", "($e, $n)"), text("cipher c = m^e mod n", c.toString()), text("back: c^d mod n", c.modPow(d, n).toString()),
        ), "A toy to learn the steps; real RSA uses primes of 1024 bits or more, padding such as OAEP, and a tested library")
    }

    /** Elliptic curve over a small prime field: a b p Gx Gy k gives k·G. */
    fun eccToy(s: String): EqResult {
        val w = s.trim().split(Regex("[\\s,]+")).filter { it.isNotEmpty() }
        val v = w.map { it.toLongOrNull() }
        if (w.size != 6 || v.any { it == null }) return fail("Type six whole numbers: a b p Gx Gy k, for example 2 2 17 5 1 7 (curve y² = x³ + a·x + b mod p)")
        val n6 = v.map { it!! }
        val a = n6[0]; val b = n6[1]; val p = n6[2]; val gx = n6[3]; val gy = n6[4]; val k = n6[5]
        if (p < 5 || p > 100_000 || !BigInteger.valueOf(p).isProbablePrime(30)) return fail("p must be a prime from 5 to 100000")
        if (((4 * a * a % p * a % p + 27 * b % p * b) % p + p) % p == 0L) return fail("This curve is singular: 4a³ + 27b² must not be 0 mod p")
        val on = ((gy * gy - gx * gx % p * gx - a * gx - b) % p + p * p) % p == 0L
        if (!on) return fail("The point G is not on the curve y² = x³ + a·x + b mod p")
        if (k < 1 || k > 1_000_000_000L) return fail("k must be from 1 to 1000000000")
        fun inv(x: Long): Long = BigInteger.valueOf(((x % p) + p) % p).modInverse(BigInteger.valueOf(p)).toLong()
        // A point is (x, y), the point at infinity is null
        fun add(p1: Pair<Long, Long>?, p2: Pair<Long, Long>?): Pair<Long, Long>? {
            if (p1 == null) return p2; if (p2 == null) return p1
            val lam: Long
            if (p1.first == p2.first) {
                if ((p1.second + p2.second) % p == 0L) return null
                lam = (3 * p1.first % p * p1.first + a) % p * inv(2 * p1.second) % p
            } else lam = ((p2.second - p1.second) % p + p) % p * inv(p2.first - p1.first) % p
            val x3 = ((lam * lam - p1.first - p2.first) % p + 2 * p) % p
            return x3 to (((lam * (p1.first - x3) - p1.second) % p) + p) % p
        }
        val g = gx to gy
        var acc: Pair<Long, Long>? = null; var base: Pair<Long, Long>? = g; var kk = k
        while (kk > 0) { if (kk and 1L == 1L) acc = add(acc, base); base = add(base, base); kk = kk shr 1 }
        // The order of G, found by adding G until the point at infinity (the field is small)
        var order = 1L; var cur: Pair<Long, Long>? = g
        while (cur != null && order <= 300_000) { cur = add(cur, g); order++ }
        return EqResult(listOf(
            text("k·G", if (acc == null) "the point at infinity" else "(${acc.first}, ${acc.second})"),
            text("order of G", if (cur == null) order.toString() else "more than 300000"),
        ), "A toy over a tiny field to learn point addition; real curves such as P-256 or Curve25519 use 256-bit numbers and a tested library")
    }

    private fun hexBytes(t: String): ByteArray? {
        val c = t.replace(Regex("0[xX]|\\s"), "")
        if (c.length % 2 != 0 || c.isEmpty() || !c.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
        return ByteArray(c.length / 2) { c.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }

    /** One 16-byte block through AES: line 1 the key (16, 24 or 32 bytes in hex), line 2 the block in hex, an optional third line "decrypt". */
    fun aesBlock(s: String): EqResult {
        val lines = s.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val key = hexBytes(lines.getOrNull(0) ?: "")
        val blk = hexBytes(lines.getOrNull(1) ?: "")
        if (lines.size < 2 || key == null || blk == null || key.size !in listOf(16, 24, 32) || blk.size != 16)
            return fail("Line 1: the key as 32, 48 or 64 hex digits. Line 2: one block as 32 hex digits. Optional line 3: decrypt")
        val dec = lines.getOrNull(2)?.lowercase() == "decrypt"
        val c = Cipher.getInstance("AES/ECB/NoPadding")
        c.init(if (dec) Cipher.DECRYPT_MODE else Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"))
        val out = c.doFinal(blk).joinToString("") { String.format("%02X", it.toInt() and 0xFF) }
        val rounds = when (key.size) { 16 -> 10; 24 -> 12; else -> 14 }
        return EqResult(listOf(
            text(if (dec) "plain block" else "cipher block", out),
            text("key size · rounds · round keys", "${key.size * 8} bits · $rounds · ${rounds + 1}"),
            text("block size", "128 bits for every key size"),
        ), "One block in ECB form only to see the cipher work; never use ECB for real data, and keep real keys out of any notes")
    }
}
