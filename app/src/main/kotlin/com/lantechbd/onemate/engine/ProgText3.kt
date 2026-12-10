package com.lantechbd.onemate.engine

import java.util.zip.CRC32
import java.util.zip.Deflater

/**
 * Programmer mode text tools, part 3 (catalog P19, P22, P36, P37, P42, P43). Each takes one typed text and works on this
 * phone only; nothing is sent or kept.
 */
object ProgText3 {
    private fun fail(n: String) = ModeFmt.fail(n)
    private fun text(l: String, v: String) = ModeFmt.text(l, v)
    private const val LIMIT = 100_000
    private fun cut(s: String, n: Int = 3000) = if (s.length <= n) s else s.substring(0, n) + " …"
    private fun hex(v: Long, bits: Int) = "0x" + java.lang.Long.toHexString(v).uppercase().padStart(bits / 4, '0') + (if (bits >= 64) "ull" else "u")

    // ---------- P19 register designer ----------
    /** First line: register name and width (8, 16, 32 or 64); then one field per line: name and number of bits (name _ for reserved). */
    fun registerDesigner(s: String): EqResult {
        val lines = s.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size < 2) return fail("First line: register name and width (for example CTRL 32); then one field per line: name bits")
        val head = lines[0].split(Regex("[\\s:,]+"))
        val width = head.getOrNull(1)?.toIntOrNull() ?: return fail("First line needs the register width: 8, 16, 32 or 64")
        if (width !in listOf(8, 16, 32, 64)) return fail("Width must be 8, 16, 32 or 64")
        val reg = head[0].uppercase().replace(Regex("[^A-Z0-9_]"), "_")
        class F(val name: String, val bits: Int, val lo: Int)
        val fields = ArrayList<F>()
        var pos = 0
        for (ln in lines.drop(1)) {
            val p = ln.split(Regex("[\\s:,]+"))
            val bits = p.getOrNull(1)?.toIntOrNull() ?: return fail("Each field line needs a name and a bit count: \"" + ln + "\"")
            if (bits < 1 || bits > width) return fail("A field has 1 to $width bits")
            val nm = p[0].uppercase().replace(Regex("[^A-Z0-9_]"), "_")
            fields += F(nm, bits, pos); pos += bits
            if (pos > width) return fail("The fields need $pos bits but the register has only $width")
        }
        val names = fields.filter { it.name != "_" }.map { it.name }
        if (names.size != names.toSet().size) return fail("Two fields have the same name")
        val layout = StringBuilder()
        for (f in fields.reversed()) layout.append("[").append(f.lo + f.bits - 1).append(":").append(f.lo).append("]  ").append(if (f.name == "_") "reserved" else f.name).append("  (").append(f.bits).append(if (f.bits == 1) " bit)" else " bits)").append("\n")
        if (pos < width) layout.insert(0, "[" + (width - 1) + ":" + pos + "]  unused (" + (width - pos) + " bits)\n")
        val defs = StringBuilder()
        for (f in fields) {
            if (f.name == "_") continue
            val mask = (if (f.bits >= 64) -1L else (1L shl f.bits) - 1L) shl f.lo
            defs.append("#define ").append(reg).append("_").append(f.name).append("_Pos  ").append(f.lo).append("u\n")
            defs.append("#define ").append(reg).append("_").append(f.name).append("_Msk  ").append(hex(mask, width)).append("\n")
        }
        return EqResult(listOf(
            text("layout (high bit first)", layout.toString().trimEnd()),
            text("bits used · free", "$pos · ${width - pos}"),
            text("C masks and shifts", cut(defs.toString().trimEnd())),
            text("use", "value = (reg & ${reg}_NAME_Msk) >> ${reg}_NAME_Pos;  reg = (reg & ~${reg}_NAME_Msk) | (v << ${reg}_NAME_Pos);"),
        ), "Fields are placed from bit 0 upwards in the order typed; check the datasheet for the real register map")
    }

    // ---------- P22 file inspector (magic numbers) ----------
    private class Sig(val name: String, val ext: String, val offset: Int, val bytes: IntArray)
    private fun sig(name: String, ext: String, offset: Int, vararg b: Int) = Sig(name, ext, offset, b)
    private val SIGS = listOf(
        sig("PNG image", "png", 0, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
        sig("JPEG image", "jpg", 0, 0xFF, 0xD8, 0xFF),
        sig("GIF image", "gif", 0, 0x47, 0x49, 0x46, 0x38),
        sig("PDF document", "pdf", 0, 0x25, 0x50, 0x44, 0x46),
        sig("ZIP archive (also docx, xlsx, apk, jar)", "zip", 0, 0x50, 0x4B, 0x03, 0x04),
        sig("gzip", "gz", 0, 0x1F, 0x8B),
        sig("7-Zip archive", "7z", 0, 0x37, 0x7A, 0xBC, 0xAF, 0x27, 0x1C),
        sig("RAR archive", "rar", 0, 0x52, 0x61, 0x72, 0x21, 0x1A, 0x07),
        sig("bzip2", "bz2", 0, 0x42, 0x5A, 0x68),
        sig("XZ", "xz", 0, 0xFD, 0x37, 0x7A, 0x58, 0x5A, 0x00),
        sig("Zstandard", "zst", 0, 0x28, 0xB5, 0x2F, 0xFD),
        sig("BMP image", "bmp", 0, 0x42, 0x4D),
        sig("TIFF image (little endian)", "tif", 0, 0x49, 0x49, 0x2A, 0x00),
        sig("TIFF image (big endian)", "tif", 0, 0x4D, 0x4D, 0x00, 0x2A),
        sig("WebP image", "webp", 8, 0x57, 0x45, 0x42, 0x50),
        sig("WAV audio", "wav", 8, 0x57, 0x41, 0x56, 0x45),
        sig("AVI video", "avi", 8, 0x41, 0x56, 0x49, 0x20),
        sig("MP3 audio (ID3 tag)", "mp3", 0, 0x49, 0x44, 0x33),
        sig("MP3 audio (frame)", "mp3", 0, 0xFF, 0xFB),
        sig("MP4 / MOV video", "mp4", 4, 0x66, 0x74, 0x79, 0x70),
        sig("Ogg", "ogg", 0, 0x4F, 0x67, 0x67, 0x53),
        sig("FLAC audio", "flac", 0, 0x66, 0x4C, 0x61, 0x43),
        sig("Matroska / WebM", "mkv", 0, 0x1A, 0x45, 0xDF, 0xA3),
        sig("ELF executable", "elf", 0, 0x7F, 0x45, 0x4C, 0x46),
        sig("Windows executable (MZ)", "exe", 0, 0x4D, 0x5A),
        sig("Java class", "class", 0, 0xCA, 0xFE, 0xBA, 0xBE),
        sig("Mach-O (64-bit)", "macho", 0, 0xCF, 0xFA, 0xED, 0xFE),
        sig("SQLite database", "db", 0, 0x53, 0x51, 0x4C, 0x69, 0x74, 0x65, 0x20, 0x66, 0x6F, 0x72, 0x6D, 0x61, 0x74, 0x20, 0x33, 0x00),
        sig("Photoshop document", "psd", 0, 0x38, 0x42, 0x50, 0x53),
        sig("Icon", "ico", 0, 0x00, 0x00, 0x01, 0x00),
        sig("XML text", "xml", 0, 0x3C, 0x3F, 0x78, 0x6D, 0x6C),
        sig("HTML text", "html", 0, 0x3C, 0x21, 0x44, 0x4F, 0x43),
        sig("HTML text", "html", 0, 0x3C, 0x68, 0x74, 0x6D, 0x6C),
        sig("RTF document", "rtf", 0, 0x7B, 0x5C, 0x72, 0x74, 0x66),
        sig("OLE2 (old doc, xls, ppt)", "doc", 0, 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1),
        sig("TrueType font", "ttf", 0, 0x00, 0x01, 0x00, 0x00, 0x00),
        sig("OpenType font", "otf", 0, 0x4F, 0x54, 0x54, 0x4F),
        sig("WOFF font", "woff", 0, 0x77, 0x4F, 0x46, 0x46),
        sig("WOFF2 font", "woff2", 0, 0x77, 0x4F, 0x46, 0x32),
    )

    /** Hex bytes (any separators, 0x allowed) from the start of a file: the kind of file by its magic number. */
    fun fileInspector(s: String): EqResult {
        val cleaned = s.replace(Regex("0[xX]"), " ").replace(Regex("[^0-9A-Fa-f]+"), " ").trim()
        if (cleaned.isEmpty()) return fail("Paste the first bytes of the file in hex, for example 89 50 4E 47 0D 0A 1A 0A")
        val bytes = ArrayList<Int>()
        for (tok in cleaned.split(" ")) {
            // A long run of hex digits is read two digits at a time
            if (tok.length % 2 != 0) return fail("Each byte needs two hex digits: \"" + tok + "\"")
            var i = 0
            while (i < tok.length) { bytes += tok.substring(i, i + 2).toInt(16); i += 2 }
        }
        if (bytes.size > 4096) return fail("Paste at most the first 4096 bytes")
        val hits = SIGS.filter { sg -> sg.offset + sg.bytes.size <= bytes.size && sg.bytes.indices.all { bytes[sg.offset + it] == sg.bytes[it] } }
        // RIFF containers need the 4 bytes at offset 8 to tell WAV, WebP and AVI apart
        val riff = bytes.size >= 4 && bytes[0] == 0x52 && bytes[1] == 0x49 && bytes[2] == 0x46 && bytes[3] == 0x46
        val ascii = bytes.take(32).joinToString("") { if (it in 32..126) it.toChar().toString() else "." }
        val rows = ArrayList<EqRow>()
        if (hits.isEmpty()) {
            rows += text("type", if (riff) "RIFF container (too few bytes to tell WAV, WebP or AVI: paste at least 12)" else "not recognised from these bytes")
            val printable = bytes.take(256).count { it in 32..126 || it == 10 || it == 13 || it == 9 }
            if (bytes.isNotEmpty() && printable * 100 / minOf(bytes.size, 256) > 95) rows += text("hint", "Looks like plain text")
        } else {
            rows += text("type", hits.joinToString(" / ") { it.name })
            rows += text("usual extension", hits.map { it.ext }.distinct().joinToString(", "))
            rows += text("matched at byte", hits.joinToString(", ") { it.offset.toString() })
        }
        rows += text("bytes read", bytes.size.toString())
        rows += text("first bytes as text", ascii)
        return EqResult(rows, "Judged from the first bytes only; a renamed or damaged file can still carry another type")
    }

    // ---------- P36 text diff ----------
    /** Two texts separated by a line holding only --- ; compared line by line. */
    fun diff(s: String): EqResult {
        if (s.length > LIMIT) return fail("The text is too long")
        val all = s.replace("\r\n", "\n").split("\n")
        val sep = all.indexOfFirst { it.trim() == "---" }
        if (sep < 0) return fail("Type the first text, a line with only ---, then the second text")
        val a = all.subList(0, sep); val b = all.subList(sep + 1, all.size)
        if (a.size > 1500 || b.size > 1500) return fail("At most 1500 lines in each text")
        val n = a.size; val m = b.size
        val l = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) for (j in m - 1 downTo 0) l[i][j] = if (a[i] == b[j]) l[i + 1][j + 1] + 1 else maxOf(l[i + 1][j], l[i][j + 1])
        val out = StringBuilder(); var i = 0; var j = 0; var same = 0; var del = 0; var add = 0
        while (i < n || j < m) {
            if (i < n && j < m && a[i] == b[j]) { out.append("  ").append(a[i]).append("\n"); i++; j++; same++ }
            else if (j < m && (i >= n || l[i][j + 1] >= l[i + 1][j])) { out.append("+ ").append(b[j]).append("\n"); j++; add++ }
            else { out.append("- ").append(a[i]).append("\n"); i++; del++ }
        }
        val total = same + del + add
        val sim = if (total == 0) 100.0 else 2.0 * same / (n + m).coerceAtLeast(1) * 100.0
        return EqResult(listOf(
            text("same · removed · added", "$same · $del · $add"),
            text("similarity (%)", ModeFmt.num(sim, 4)),
            text("difference (- first only, + second only)", cut(out.toString().trimEnd(), 6000)),
        ), if (del == 0 && add == 0) "The two texts are the same, line by line" else null)
    }

    // ---------- P37 CSS generator ----------
    private fun px(x: String): String? { val d = x.removeSuffix("px").toDoubleOrNull() ?: return null; return (if (d == Math.floor(d)) d.toLong().toString() else d.toString()) + "px" }

    /** One setting per line (or separated by ;): radius, shadow, gradient, border, glass, text-shadow, transition. */
    fun css(s: String): EqResult {
        val parts = s.split('\n', ';').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return fail("Type settings such as: radius 12 / shadow 0 4 12 0 #00000040 / gradient #FFB020 #FF6B5E 135")
        val css = ArrayList<String>()
        for (p in parts) {
            val w = p.split(Regex("\\s+")); val key = w[0].lowercase(); val a = w.drop(1)
            when (key) {
                "radius" -> { if (a.isEmpty()) return fail("radius needs a size, for example radius 12"); val sizes = a.map { px(it) ?: return fail("Bad size: " + it) }; css += "border-radius: " + sizes.joinToString(" ") + ";" }
                "shadow" -> {
                    if (a.size < 5) return fail("shadow needs x y blur spread colour, for example shadow 0 4 12 0 #00000040")
                    val n = (0..3).map { px(a[it]) ?: return fail("Bad size: " + a[it]) }
                    css += "box-shadow: ${n.joinToString(" ")} ${a.drop(4).joinToString(" ")};"
                }
                "text-shadow" -> {
                    if (a.size < 4) return fail("text-shadow needs x y blur colour")
                    val n = (0..2).map { px(a[it]) ?: return fail("Bad size: " + a[it]) }
                    css += "text-shadow: ${n.joinToString(" ")} ${a.drop(3).joinToString(" ")};"
                }
                "gradient" -> {
                    if (a.size < 2) return fail("gradient needs two colours and an angle, for example gradient #FFB020 #FF6B5E 135")
                    val angle = a.last().toDoubleOrNull()
                    val colours = if (angle != null) a.dropLast(1) else a
                    css += "background: linear-gradient(${(angle ?: 180.0).let { if (it == Math.floor(it)) it.toLong().toString() else it.toString() }}deg, ${colours.joinToString(", ")});"
                }
                "border" -> {
                    if (a.size < 2) return fail("border needs a width and a colour, for example border 2 #FFB020")
                    css += "border: ${px(a[0]) ?: return fail("Bad size: " + a[0])} solid ${a.drop(1).joinToString(" ")};"
                }
                "glass" -> {
                    val blur = a.getOrNull(0)?.let { px(it) } ?: "12px"; val al = a.getOrNull(1)?.toDoubleOrNull() ?: 0.2
                    if (al < 0.0 || al > 1.0) return fail("glass opacity is between 0 and 1")
                    css += "background: rgba(255, 255, 255, $al);"; css += "backdrop-filter: blur($blur);"; css += "-webkit-backdrop-filter: blur($blur);"
                }
                "transition" -> {
                    val ms = a.getOrNull(0)?.removeSuffix("ms")?.toDoubleOrNull() ?: return fail("transition needs a time in ms, for example transition 200")
                    css += "transition: all ${ms.let { if (it == Math.floor(it)) it.toLong().toString() else it.toString() }}ms ease;"
                }
                else -> return fail("Unknown setting \"" + key + "\". Use radius, shadow, text-shadow, gradient, border, glass or transition")
            }
        }
        return EqResult(listOf(text("CSS", ".box {\n" + css.joinToString("\n") { "  $it" } + "\n}"), text("lines", css.size.toString())), "Check the result in a browser; colours can be #hex, rgb() or names")
    }

    // ---------- P42 gzip and ZIP ----------
    private fun deflated(b: ByteArray, level: Int): Int {
        val d = Deflater(level, true); d.setInput(b); d.finish()
        val buf = ByteArray(8192); var total = 0
        while (!d.finished()) total += d.deflate(buf)
        d.end(); return total
    }

    /** The text as UTF-8 bytes: size after deflate at levels 1, 6 and 9, as gzip and as a one-file ZIP. */
    fun compress(s: String): EqResult {
        if (s.length > LIMIT) return fail("The text is too long")
        val b = s.toByteArray(Charsets.UTF_8)
        if (b.isEmpty()) return fail("Type or paste some text")
        val l1 = deflated(b, 1); val l6 = deflated(b, 6); val l9 = deflated(b, 9)
        val crc = CRC32(); crc.update(b)
        val gz = l6 + 18; val zip = l6 + 30 + 8 + 46 + 8 + 22
        fun pct(x: Int) = ModeFmt.num(x * 100.0 / b.size, 4)
        return EqResult(listOf(
            text("original (bytes)", b.size.toString()),
            text("deflate level 1 · 6 · 9 (bytes)", "$l1 · $l6 · $l9"),
            text("size at level 6 (% of original)", pct(l6)),
            text("gzip file (bytes)", "$gz  (" + pct(gz) + " %)"),
            text("ZIP with one file named file.txt (bytes)", "$zip  (" + pct(zip) + " %)"),
            text("CRC-32", "0x" + java.lang.Long.toHexString(crc.value).uppercase().padStart(8, '0')),
        ), "Small texts can grow: headers cost 18 bytes in gzip and about 114 in a ZIP")
    }

    // ---------- P43 meta tags ----------
    private fun esc(x: String) = x.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;")

    /** Lines of key: value (title, description, url, image, site, lang, author, keywords, theme, type): the head tags of a page. */
    fun metaTags(s: String): EqResult {
        val m = LinkedHashMap<String, String>()
        for (ln in s.lines()) {
            val k = ln.indexOf(':'); if (k <= 0) continue
            m[ln.substring(0, k).trim().lowercase()] = ln.substring(k + 1).trim()
        }
        val title = m["title"] ?: return fail("Add a line  title: Your page title")
        val desc = m["description"]; val url = m["url"]; val img = m["image"]; val site = m["site"]
        val sb = StringBuilder()
        sb.append("<meta charset=\"utf-8\">\n<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n")
        sb.append("<title>").append(esc(title)).append("</title>\n")
        if (desc != null) sb.append("<meta name=\"description\" content=\"").append(esc(desc)).append("\">\n")
        m["keywords"]?.let { sb.append("<meta name=\"keywords\" content=\"").append(esc(it)).append("\">\n") }
        m["author"]?.let { sb.append("<meta name=\"author\" content=\"").append(esc(it)).append("\">\n") }
        m["theme"]?.let { sb.append("<meta name=\"theme-color\" content=\"").append(esc(it)).append("\">\n") }
        url?.let { sb.append("<link rel=\"canonical\" href=\"").append(esc(it)).append("\">\n") }
        sb.append("<meta property=\"og:type\" content=\"").append(esc(m["type"] ?: "website")).append("\">\n")
        sb.append("<meta property=\"og:title\" content=\"").append(esc(title)).append("\">\n")
        if (desc != null) sb.append("<meta property=\"og:description\" content=\"").append(esc(desc)).append("\">\n")
        url?.let { sb.append("<meta property=\"og:url\" content=\"").append(esc(it)).append("\">\n") }
        img?.let { sb.append("<meta property=\"og:image\" content=\"").append(esc(it)).append("\">\n") }
        site?.let { sb.append("<meta property=\"og:site_name\" content=\"").append(esc(it)).append("\">\n") }
        sb.append("<meta name=\"twitter:card\" content=\"").append(if (img != null) "summary_large_image" else "summary").append("\">\n")
        sb.append("<meta name=\"twitter:title\" content=\"").append(esc(title)).append("\">\n")
        if (desc != null) sb.append("<meta name=\"twitter:description\" content=\"").append(esc(desc)).append("\">\n")
        img?.let { sb.append("<meta name=\"twitter:image\" content=\"").append(esc(it)).append("\">\n") }
        val checks = ArrayList<String>()
        checks += "title " + title.length + " characters" + (if (title.length > 60) " (long: search results cut near 60)" else " (ok)")
        if (desc == null) checks += "description missing" else checks += "description " + desc.length + " characters" + (if (desc.length < 70) " (short)" else if (desc.length > 160) " (long: cut near 160)" else " (ok)")
        if (url == null) checks += "no url: canonical and og:url left out"
        if (img == null) checks += "no image: the share card has no picture"
        return EqResult(listOf(text("head tags", cut(sb.toString().trimEnd())), text("checks", checks.joinToString("\n"))), "Put these inside <head> of the page; the length limits are common guidance, not rules")
    }
}
