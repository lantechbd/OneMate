package com.lantechbd.onemate.engine

/**
 * Catalog P25: a picture turned into the bytes of a small monochrome display. The gray values come from the phone's
 * picture; this part only scales, thresholds and packs them, so it can be tested without a screen.
 */
object OledBytes {
    val SIZES = listOf(128 to 64, 128 to 32, 96 to 16, 84 to 48, 64 to 48, 32 to 32, 16 to 16)

    /** Gray values (0 dark to 255 light, one per pixel, row by row) fitted inside w x h keeping the shape: true = lit pixel. */
    fun toMono(gray: IntArray, sw: Int, sh: Int, w: Int, h: Int, threshold: Int, invert: Boolean): BooleanArray {
        require(gray.size == sw * sh && sw > 0 && sh > 0 && w > 0 && h > 0)
        val out = BooleanArray(w * h)
        val scale = minOf(w.toDouble() / sw, h.toDouble() / sh)
        val dw = maxOf(1, Math.round(sw * scale).toInt()).coerceAtMost(w)
        val dh = maxOf(1, Math.round(sh * scale).toInt()).coerceAtMost(h)
        val ox = (w - dw) / 2; val oy = (h - dh) / 2
        for (y in 0 until dh) for (x in 0 until dw) {
            // The average of the source box that this pixel covers
            val x0 = x * sw / dw; val x1 = maxOf(x0 + 1, (x + 1) * sw / dw)
            val y0 = y * sh / dh; val y1 = maxOf(y0 + 1, (y + 1) * sh / dh)
            var sum = 0L; var n = 0
            for (yy in y0 until minOf(y1, sh)) for (xx in x0 until minOf(x1, sw)) { sum += gray[yy * sw + xx]; n++ }
            out[(oy + y) * w + ox + x] = n > 0 && sum / n >= threshold
        }
        if (invert) for (i in out.indices) out[i] = !out[i]
        return out
    }

    /** SSD1306 page order: 8 pixels of a column per byte, lowest bit on top, page by page. */
    fun pages(p: BooleanArray, w: Int, h: Int): ByteArray {
        val pageCount = (h + 7) / 8
        val out = ByteArray(w * pageCount)
        for (pg in 0 until pageCount) for (x in 0 until w) {
            var b = 0
            for (bit in 0 until 8) { val y = pg * 8 + bit; if (y < h && p[y * w + x]) b = b or (1 shl bit) }
            out[pg * w + x] = b.toByte()
        }
        return out
    }

    /** Row by row, the leftmost pixel in the highest bit (the Adafruit drawBitmap layout). */
    fun rowsMsb(p: BooleanArray, w: Int, h: Int): ByteArray {
        val bw = (w + 7) / 8
        val out = ByteArray(bw * h)
        for (y in 0 until h) for (x in 0 until w) if (p[y * w + x]) out[y * bw + x / 8] = (out[y * bw + x / 8].toInt() or (0x80 shr (x % 8))).toByte()
        return out
    }

    /** Row by row, the leftmost pixel in the lowest bit (the XBM layout). */
    fun rowsLsb(p: BooleanArray, w: Int, h: Int): ByteArray {
        val bw = (w + 7) / 8
        val out = ByteArray(bw * h)
        for (y in 0 until h) for (x in 0 until w) if (p[y * w + x]) out[y * bw + x / 8] = (out[y * bw + x / 8].toInt() or (1 shl (x % 8))).toByte()
        return out
    }

    /** The bytes as a C array. */
    fun cArray(name: String, bytes: ByteArray, w: Int, h: Int, perLine: Int = 12): String {
        val id = name.replace(Regex("[^A-Za-z0-9_]"), "_").ifEmpty { "image" }
        val sb = StringBuilder("// ${w}x$h pixels, ${bytes.size} bytes\nconst unsigned char $id[] PROGMEM = {\n")
        for (i in bytes.indices step perLine) {
            sb.append("  ")
            for (j in i until minOf(i + perLine, bytes.size)) { sb.append("0x").append(String.format("%02X", bytes[j].toInt() and 0xFF)); if (j < bytes.size - 1) sb.append(", ") }
            sb.append("\n")
        }
        return sb.append("};\n").toString()
    }
}
