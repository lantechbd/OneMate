package com.lantechbd.onemate.engine

import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.CRC32

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples L2, L7, N7): a PDF whose pages are JPEG pictures as they are. The PDF maker of Android packs pictures again
// without loss, which makes a scanned page ten times larger; here the size of the file is the size of its pictures.
// Also writes the real size (dots to the inch) into PNG and JPEG files, so a printer takes them as large as they were made.
// ---------------------------------------------------------------------------------------------

/** One page: its [jpeg] of [w] x [h] dots, drawn over the whole page of [wide] x [tall] points (72 to the inch). */
class PdfPicture(val jpeg: ByteArray, val w: Int, val h: Int, val wide: Double, val tall: Double, val x: Double = 0.0, val y: Double = 0.0, val drawW: Double = wide, val drawH: Double = tall)

object PagePdf {
    private fun n(v: Double): String = String.format(Locale.US, "%.2f", v)

    fun write(pages: List<PdfPicture>, title: String = ""): ByteArray {
        val out = ByteArrayOutputStream()
        val at = ArrayList<Int>()
        fun put(s: String) = out.write(s.toByteArray(Charsets.ISO_8859_1))
        fun start() { at.add(out.size()); put("${at.size} 0 obj\n") }
        put("%PDF-1.4\n")
        out.write(byteArrayOf('%'.code.toByte(), 0xE2.toByte(), 0xE3.toByte(), 0xCF.toByte(), 0xD3.toByte(), '\n'.code.toByte()))
        start(); put("<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        start(); put("<< /Type /Pages /Count ${pages.size} /Kids [${pages.indices.joinToString(" ") { "${4 + it * 3} 0 R" }}] >>\nendobj\n")
        // A title with Bangla letters is written in UTF-16
        start(); put("<< /Producer (OneMate)"); if (title.isNotBlank()) put(" /Title <FEFF" + title.toByteArray(Charsets.UTF_16BE).joinToString("") { String.format("%02X", it) } + ">"); put(" >>\nendobj\n")
        pages.forEachIndexed { i, p ->
            val own = 4 + i * 3
            start(); put("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${n(p.wide)} ${n(p.tall)}] /Resources << /XObject << /P ${own + 1} 0 R >> >> /Contents ${own + 2} 0 R >>\nendobj\n")
            start(); put("<< /Type /XObject /Subtype /Image /Width ${p.w} /Height ${p.h} /ColorSpace ${if (grey(p.jpeg)) "/DeviceGray" else "/DeviceRGB"} /BitsPerComponent 8 /Filter /DCTDecode /Length ${p.jpeg.size} >>\nstream\n"); out.write(p.jpeg); put("\nendstream\nendobj\n")
            // The PDF counts from the lower left corner
            val draw = "q ${n(p.drawW)} 0 0 ${n(p.drawH)} ${n(p.x)} ${n(p.tall - p.y - p.drawH)} cm /P Do Q"
            start(); put("<< /Length ${draw.length} >>\nstream\n$draw\nendstream\nendobj\n")
        }
        val table = out.size()
        put("xref\n0 ${at.size + 1}\n0000000000 65535 f \n")
        at.forEach { put(String.format(Locale.US, "%010d 00000 n \n", it)) }
        put("trailer\n<< /Size ${at.size + 1} /Root 1 0 R /Info 3 0 R >>\nstartxref\n$table\n%%EOF\n")
        return out.toByteArray()
    }

    /** Has the JPEG only one colour part (grey)? Its frame header says so. */
    private fun grey(j: ByteArray): Boolean {
        var i = 2
        while (i + 9 < j.size) {
            if (j[i] != 0xFF.toByte()) return false
            val m = j[i + 1].toInt() and 255
            if (m == 0xFF) { i++; continue }
            if (m in 0xC0..0xCF && m != 0xC4 && m != 0xC8 && m != 0xCC) return j[i + 9].toInt() == 1
            i += 2 + ((j[i + 2].toInt() and 255) shl 8) + (j[i + 3].toInt() and 255)
        }
        return false
    }
}

object PictureSize {
    /** Puts the real size into a PNG, right after its first part. */
    fun png(data: ByteArray, dpi: Int): ByteArray {
        if (data.size < 33 || data[1] != 'P'.code.toByte()) return data
        val perMetre = Math.round(dpi / 0.0254).toInt()
        fun four(v: Int) = byteArrayOf((v ushr 24).toByte(), (v ushr 16).toByte(), (v ushr 8).toByte(), v.toByte())
        val body = "pHYs".toByteArray(Charsets.US_ASCII) + four(perMetre) + four(perMetre) + byteArrayOf(1)
        val sum = CRC32().apply { update(body) }.value.toInt()
        return data.copyOfRange(0, 33) + four(9) + body + four(sum) + data.copyOfRange(33, data.size)
    }

    /** The head of a JPEG made by Android holds "1 to 1"; it gets the dots to the inch. */
    fun jpg(data: ByteArray, dpi: Int): ByteArray {
        if (data.size < 20 || data[2] != 0xFF.toByte() || data[3] != 0xE0.toByte() || data[6] != 'J'.code.toByte()) return data
        val d = data.copyOf()
        d[13] = 1
        d[14] = (dpi ushr 8).toByte(); d[15] = dpi.toByte(); d[16] = (dpi ushr 8).toByte(); d[17] = dpi.toByte()
        return d
    }
}

/** v0.1.454 (sample N8): how many stickers of [cellW] x [cellH] fit on a page of [w] x [h] millimetres with [gap] between them, and where they stand. */
class StickerSheet(val w: Double, val h: Double, val cellW: Double, val cellH: Double, val gap: Double, val edge: Double = 6.0) {
    val cols: Int = Math.floor((w - 2 * edge + gap + 1e-6) / (cellW + gap)).toInt().coerceAtLeast(0)
    val rows: Int = Math.floor((h - 2 * edge + gap + 1e-6) / (cellH + gap)).toInt().coerceAtLeast(0)
    val count: Int get() = cols * rows
    /** The corners, row after row, the whole block in the middle of the page. */
    fun places(): List<Pair<Double, Double>> {
        val x0 = (w - cols * cellW - (cols - 1) * gap) / 2
        val y0 = (h - rows * cellH - (rows - 1) * gap) / 2
        return (0 until count).map { i -> x0 + (i % cols) * (cellW + gap) to y0 + (i / cols) * (cellH + gap) }
    }
}
