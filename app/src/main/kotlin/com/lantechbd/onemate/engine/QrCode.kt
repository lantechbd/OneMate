package com.lantechbd.onemate.engine

/**
 * A small QR code maker (byte mode, error correction level L, M, Q or H, versions 1 to 10: up to 271 bytes of text at level L,
 * 122 at level H). [encode] gives the square of dark modules; null when the text is too long for the chosen level.
 */
object QrCode {
    /** Error correction codewords per block and block counts for the levels L, M, Q, H (versions 1 to 10). */
    private val ECC_TABLE = arrayOf(
        intArrayOf(7, 10, 15, 20, 26, 18, 20, 24, 30, 18),
        intArrayOf(10, 16, 26, 18, 24, 16, 18, 22, 22, 26),
        intArrayOf(13, 22, 18, 26, 18, 24, 18, 22, 20, 24),
        intArrayOf(17, 28, 22, 16, 22, 28, 26, 26, 24, 28),
    )
    private val BLOCK_TABLE = arrayOf(
        intArrayOf(1, 1, 1, 1, 1, 2, 2, 2, 2, 4),
        intArrayOf(1, 1, 1, 2, 2, 4, 4, 4, 5, 5),
        intArrayOf(1, 1, 2, 2, 4, 4, 6, 6, 8, 8),
        intArrayOf(1, 1, 2, 4, 4, 4, 5, 6, 8, 8),
    )
    /** Format-bit indicator of the levels L, M, Q, H. */
    private val LEVEL_BITS = intArrayOf(1, 0, 3, 2)
    private val TOTAL_CODEWORDS = intArrayOf(26, 44, 70, 100, 134, 172, 196, 242, 292, 346)
    private val ALIGN = arrayOf(
        intArrayOf(), intArrayOf(6, 18), intArrayOf(6, 22), intArrayOf(6, 26), intArrayOf(6, 30),
        intArrayOf(6, 34), intArrayOf(6, 22, 38), intArrayOf(6, 24, 42), intArrayOf(6, 26, 46), intArrayOf(6, 28, 50),
    )

    private fun dataCodewords(v: Int, level: Int) = TOTAL_CODEWORDS[v - 1] - ECC_TABLE[level][v - 1] * BLOCK_TABLE[level][v - 1]

    /** [level] is 0 = L, 1 = M, 2 = Q, 3 = H. */
    fun encode(text: String, level: Int = 0): Array<BooleanArray>? {
        val lv = level.coerceIn(0, 3)
        val bytes = text.toByteArray(Charsets.UTF_8)
        var version = 0
        for (v in 1..10) {
            // 4 bits mode + 8 bits count (versions 1 to 9) or 16 bits (version 10) + data
            val countBits = if (v <= 9) 8 else 16
            if (4 + countBits + bytes.size * 8 <= dataCodewords(v, lv) * 8) { version = v; break }
        }
        if (version == 0) return null
        val bits = ArrayList<Boolean>()
        fun put(value: Int, len: Int) { for (i in len - 1 downTo 0) bits.add(((value ushr i) and 1) == 1) }
        put(4, 4)
        put(bytes.size, if (version <= 9) 8 else 16)
        for (b in bytes) put(b.toInt() and 0xFF, 8)
        val capacity = dataCodewords(version, lv) * 8
        put(0, Math.min(4, capacity - bits.size))
        while (bits.size % 8 != 0) bits.add(false)
        var pad = 0xEC
        while (bits.size < capacity) { put(pad, 8); pad = pad xor (0xEC xor 0x11) }
        val data = IntArray(bits.size / 8)
        for (i in bits.indices) if (bits[i]) data[i / 8] = data[i / 8] or (1 shl (7 - i % 8))

        // Split into blocks and add the error correction
        val nBlocks = BLOCK_TABLE[lv][version - 1]
        val ecc = ECC_TABLE[lv][version - 1]
        val total = TOTAL_CODEWORDS[version - 1]
        val shortLen = total / nBlocks - ecc
        val numShort = nBlocks - total % nBlocks
        val divisor = reedSolomonDivisor(ecc)
        val blocks = ArrayList<IntArray>()
        var k = 0
        for (i in 0 until nBlocks) {
            val len = shortLen + (if (i < numShort) 0 else 1)
            val chunk = data.copyOfRange(k, k + len)
            k += len
            val e = reedSolomonRemainder(chunk, divisor)
            blocks.add(chunk + e)
        }
        val result = ArrayList<Int>()
        for (i in 0..shortLen) {
            for (j in blocks.indices) {
                // The data part of a short block has no byte at index shortLen
                if (i != shortLen || j >= numShort) result.add(blocks[j][i])
            }
        }
        for (i in 0 until ecc) for (j in blocks.indices) result.add(blocks[j][shortLen + (if (j < numShort) 0 else 1) + i])
        val codewords = result.toIntArray()

        // Draw
        val size = version * 4 + 17
        val modules = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }
        fun setFn(x: Int, y: Int, dark: Boolean) { modules[y][x] = dark; isFunction[y][x] = true }
        for (i in 0 until size) { setFn(6, i, i % 2 == 0); setFn(i, 6, i % 2 == 0) }
        fun finder(cx: Int, cy: Int) {
            for (dy in -4..4) for (dx in -4..4) {
                val x = cx + dx; val y = cy + dy
                if (x in 0 until size && y in 0 until size) {
                    val dist = Math.max(Math.abs(dx), Math.abs(dy))
                    setFn(x, y, dist != 2 && dist != 4)
                }
            }
        }
        finder(3, 3); finder(size - 4, 3); finder(3, size - 4)
        val pos = ALIGN[version - 1]
        for (i in pos.indices) for (j in pos.indices) {
            if ((i == 0 && j == 0) || (i == 0 && j == pos.size - 1) || (i == pos.size - 1 && j == 0)) continue
            for (dy in -2..2) for (dx in -2..2) setFn(pos[i] + dx, pos[j] + dy, Math.max(Math.abs(dx), Math.abs(dy)) != 1)
        }
        drawFormat(modules, isFunction, size, 0, lv)
        if (version >= 7) {
            var rem = version
            for (i in 0 until 12) rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
            val bitsV = (version shl 12) or rem
            for (i in 0 until 18) {
                val bit = ((bitsV ushr i) and 1) == 1
                val a = size - 11 + i % 3
                val b = i / 3
                setFn(a, b, bit); setFn(b, a, bit)
            }
        }
        // Data bits in the zigzag order
        var idx = 0
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until size) {
                for (j in 0 until 2) {
                    val x = right - j
                    val upward = ((right + 1) and 2) == 0
                    val y = if (upward) size - 1 - vert else vert
                    if (!isFunction[y][x] && idx < codewords.size * 8) {
                        modules[y][x] = ((codewords[idx ushr 3] ushr (7 - (idx and 7))) and 1) == 1
                        idx++
                    }
                }
            }
            right -= 2
        }
        // Choose the mask with the lowest penalty
        var best = 0
        var bestScore = Int.MAX_VALUE
        for (m in 0 until 8) {
            applyMask(modules, isFunction, size, m)
            drawFormat(modules, isFunction, size, m, lv)
            val score = penalty(modules, size)
            if (score < bestScore) { bestScore = score; best = m }
            applyMask(modules, isFunction, size, m)
        }
        applyMask(modules, isFunction, size, best)
        drawFormat(modules, isFunction, size, best, lv)
        return modules
    }

    private fun drawFormat(modules: Array<BooleanArray>, isFunction: Array<BooleanArray>, size: Int, mask: Int, level: Int) {
        val data = (LEVEL_BITS[level] shl 3) or mask
        var rem = data
        for (i in 0 until 10) rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        val bits = ((data shl 10) or rem) xor 0x5412
        fun bit(i: Int) = ((bits ushr i) and 1) == 1
        fun set(x: Int, y: Int, d: Boolean) { modules[y][x] = d; isFunction[y][x] = true }
        for (i in 0..5) set(8, i, bit(i))
        set(8, 7, bit(6)); set(8, 8, bit(7)); set(7, 8, bit(8))
        for (i in 9..14) set(14 - i, 8, bit(i))
        for (i in 0..7) set(size - 1 - i, 8, bit(i))
        for (i in 8..14) set(8, size - 15 + i, bit(i))
        set(8, size - 8, true)
    }

    private fun applyMask(modules: Array<BooleanArray>, isFunction: Array<BooleanArray>, size: Int, mask: Int) {
        for (y in 0 until size) for (x in 0 until size) {
            val invert = when (mask) {
                0 -> (x + y) % 2 == 0
                1 -> y % 2 == 0
                2 -> x % 3 == 0
                3 -> (x + y) % 3 == 0
                4 -> (x / 3 + y / 2) % 2 == 0
                5 -> x * y % 2 + x * y % 3 == 0
                6 -> (x * y % 2 + x * y % 3) % 2 == 0
                else -> ((x + y) % 2 + x * y % 3) % 2 == 0
            }
            if (invert && !isFunction[y][x]) modules[y][x] = !modules[y][x]
        }
    }

    private fun penalty(m: Array<BooleanArray>, size: Int): Int {
        var result = 0
        // Runs in rows and columns
        for (pass in 0..1) {
            for (a in 0 until size) {
                var run = 1
                for (b in 1 until size) {
                    val cur = if (pass == 0) m[a][b] else m[b][a]
                    val prev = if (pass == 0) m[a][b - 1] else m[b - 1][a]
                    if (cur == prev) { run++; if (run == 5) result += 3 else if (run > 5) result++ } else run = 1
                }
            }
        }
        // 2x2 blocks
        for (y in 0 until size - 1) for (x in 0 until size - 1) {
            val c = m[y][x]
            if (c == m[y][x + 1] && c == m[y + 1][x] && c == m[y + 1][x + 1]) result += 3
        }
        // Balance of dark and light
        var dark = 0
        for (row in m) for (c in row) if (c) dark++
        val total = size * size
        val k = (Math.abs(dark * 20 - total * 10) + total - 1) / total - 1
        result += k * 10
        return result
    }

    private fun reedSolomonDivisor(degree: Int): IntArray {
        val result = IntArray(degree)
        result[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                result[j] = multiply(result[j], root)
                if (j + 1 < degree) result[j] = result[j] xor result[j + 1]
            }
            root = multiply(root, 0x02)
        }
        return result
    }

    private fun reedSolomonRemainder(data: IntArray, divisor: IntArray): IntArray {
        val result = IntArray(divisor.size)
        for (b in data) {
            val factor = b xor result[0]
            System.arraycopy(result, 1, result, 0, result.size - 1)
            result[result.size - 1] = 0
            for (i in result.indices) result[i] = result[i] xor multiply(divisor[i], factor)
        }
        return result
    }

    private fun multiply(x: Int, y: Int): Int {
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11D)
            z = z xor (((y ushr i) and 1) * x)
        }
        return z
    }
}
