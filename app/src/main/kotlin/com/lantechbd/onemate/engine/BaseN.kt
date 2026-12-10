package com.lantechbd.onemate.engine


/**
 * Whole numbers in decimal, hexadecimal, binary and octal with the logic operations of a scientific calculator.
 * Values are 32-bit two's complement numbers: −2147483648 to 2147483647, written in the other bases as 32-bit patterns.
 */
object BaseN {
    const val DEC = 0
    const val HEX = 1
    const val BIN = 2
    const val OCT = 3

    fun radix(base: Int): Int = when (base) { DEC -> 10; HEX -> 16; BIN -> 2; else -> 8 }

    fun name(base: Int): String = when (base) { DEC -> "DEC"; HEX -> "HEX"; BIN -> "BIN"; else -> "OCT" }

    /** Longest text a number may have in a base (a hexadecimal number has 8 digits, a binary one 32). */
    fun maxLength(base: Int): Int = when (base) { DEC -> 11; HEX -> 8; BIN -> 32; else -> 11 }

    /** True when [digit] (a character 0-9 or A-F) can be typed in [base]. */
    fun allowed(digit: Char, base: Int): Boolean = Character.digit(digit, radix(base)) >= 0

    /** The value of the typed [text] in [base], or null when it is out of range. An empty text is 0. */
    fun parse(text: String, base: Int): Int? {
        if (text.isEmpty() || text == "−" || text == "-") return 0
        val negative = text.startsWith("−") || text.startsWith("-")
        val digits = if (negative) text.substring(1) else text
        return try {
            if (base == DEC) {
                val v = digits.toLong(10) * (if (negative) -1 else 1)
                if (v < Int.MIN_VALUE || v > Int.MAX_VALUE) null else v.toInt()
            } else {
                if (negative) return null
                val v = digits.toLong(radix(base))
                if (v > 0xFFFFFFFFL) null else v.toInt()
            }
        } catch (e: NumberFormatException) {
            null
        }
    }

    /** [value] written in [base] (negative values as 32-bit patterns in the non-decimal bases). */
    fun format(value: Int, base: Int): String = when (base) {
        DEC -> value.toString().replace('-', '−')
        HEX -> Integer.toHexString(value).uppercase()
        BIN -> Integer.toBinaryString(value)
        else -> Integer.toOctalString(value)
    }

    /** The same text with the digits of a binary or hexadecimal number grouped by four, for reading. */
    fun grouped(text: String, base: Int): String {
        if (base != BIN && base != HEX) return text
        return text.reversed().chunked(4).joinToString(" ").reversed()
    }

    /** The lines that show [value] in the four bases; only the decimal line can be used in the calculator. */
    fun rows(value: Int): List<EqRow> = listOf(
        EqRow("DEC", format(value, DEC), value.toString().replace('-', '−')),
        EqRow("HEX", grouped(format(value, HEX), HEX), null),
        EqRow("BIN", grouped(format(value, BIN), BIN), null),
        EqRow("OCT", format(value, OCT), null),
    )

    /** Titles of the operations. */
    val OPS = listOf("A + B", "A − B", "A × B", "A ÷ B", "A mod B", "A and B", "A or B", "A xor B", "A xnor B", "not A", "neg A", "A shl B", "A shr B")

    /** One operation. A result outside the 32-bit range is a math error. */
    fun apply(op: Int, a: Int, b: Int): EqResult {
        val x = a.toLong()
        val y = b.toLong()
        val value: Long = when (op) {
            0 -> x + y
            1 -> x - y
            2 -> x * y
            3 -> { if (y == 0L) return EqResult(emptyList(), "Cannot divide by zero"); x / y }
            4 -> { if (y == 0L) return EqResult(emptyList(), "Cannot divide by zero"); x % y }
            5 -> (a and b).toLong()
            6 -> (a or b).toLong()
            7 -> (a xor b).toLong()
            8 -> (a xor b).inv().toLong()
            9 -> a.inv().toLong()
            10 -> -x
            11 -> { if (y < 0 || y > 31) return EqResult(emptyList(), "Shift by 0 to 31"); (a shl b).toLong() }
            else -> { if (y < 0 || y > 31) return EqResult(emptyList(), "Shift by 0 to 31"); (a shr b).toLong() }
        }
        if (value < Int.MIN_VALUE || value > Int.MAX_VALUE) return EqResult(emptyList(), "Math error (outside the 32-bit range)")
        return EqResult(rows(value.toInt()), null)
    }

}
