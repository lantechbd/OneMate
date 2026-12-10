package com.lantechbd.onemate.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** File formats the app can export data to. */
enum class ExportFormat(val ext: String, val mime: String, val label: String) {
    PDF("pdf", "application/pdf", "PDF"),
    PNG("png", "image/png", "PNG"),
    JPG("jpg", "image/jpeg", "JPG"),
    SVG("svg", "image/svg+xml", "SVG"),
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "Excel"),
    DOCX("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "Word"),
    CSV("csv", "text/csv", "CSV"),
}

/** Plain table: a title, the column names and text rows. History and khata data are turned into this for export. */
class ExportTable(val title: String, val headers: List<String>, val rows: List<List<String>>)

/**
 * Writes an [ExportTable] as PDF, PNG, JPG, SVG, Excel (.xlsx), Word (.docx) or CSV.
 * Everything is built by hand with the Android framework and java.util.zip, so no extra library is needed.
 * Image, PDF and SVG share one layout: columns sized by content, long text wrapped (nothing is cut off).
 */
object TableExport {
    private const val W = 1000f
    private const val M = 28f
    private const val IMG_MAX_PX = 16000f

    fun create(context: Context, table: ExportTable, format: ExportFormat, baseName: String): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "$baseName.${format.ext}")
        when (format) {
            ExportFormat.CSV -> file.writeBytes(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + csv(table).toByteArray(Charsets.UTF_8))
            ExportFormat.XLSX -> writeZip(file, xlsxParts(table))
            ExportFormat.DOCX -> writeZip(file, docxParts(table))
            ExportFormat.SVG -> file.writeText(svg(table), Charsets.UTF_8)
            ExportFormat.PNG -> image(table, file, Bitmap.CompressFormat.PNG)
            ExportFormat.JPG -> image(table, file, Bitmap.CompressFormat.JPEG)
            ExportFormat.PDF -> pdf(table, file)
        }
        return file
    }

    // ---- text based formats ----

    private fun csv(t: ExportTable): String {
        fun q(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
        val sb = StringBuilder()
        sb.append(t.headers.joinToString(",") { q(it) }).append("\r\n")
        t.rows.forEach { r -> sb.append(r.joinToString(",") { q(it) }).append("\r\n") }
        return sb.toString()
    }

    /** Escapes text for XML and drops characters XML cannot carry. */
    private fun esc(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            when {
                ch == '&' -> sb.append("&amp;")
                ch == '<' -> sb.append("&lt;")
                ch == '>' -> sb.append("&gt;")
                ch == '"' -> sb.append("&quot;")
                ch.code < 0x20 && ch != '\n' && ch != '\t' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun writeZip(file: File, parts: List<Pair<String, String>>) {
        ZipOutputStream(file.outputStream().buffered()).use { z ->
            parts.forEach { (name, text) ->
                z.putNextEntry(ZipEntry(name))
                z.write(text.toByteArray(Charsets.UTF_8))
                z.closeEntry()
            }
        }
    }

    private const val XML = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"

    private fun colName(i: Int): String {
        var n = i
        val sb = StringBuilder()
        do { sb.insert(0, ('A' + n % 26)); n = n / 26 - 1 } while (n >= 0)
        return sb.toString()
    }

    /** Plain numbers (no leading zero, so phone numbers stay text) are stored as numbers, so Excel can sum them. */
    private val numberRe = Regex("^-?(0|[1-9][0-9]*)(\\.[0-9]+)?$")

    private fun xlsxParts(t: ExportTable): List<Pair<String, String>> {
        val sheet = StringBuilder(XML)
        sheet.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews><sheetData>")
        fun row(r: Int, cells: List<String>, header: Boolean) {
            sheet.append("<row r=\"$r\">")
            cells.forEachIndexed { c, v ->
                val ref = colName(c) + r
                if (!header && numberRe.matches(v) && v.length < 16) sheet.append("<c r=\"$ref\"><v>$v</v></c>")
                else sheet.append("<c r=\"$ref\" t=\"inlineStr\"${if (header) " s=\"1\"" else ""}><is><t xml:space=\"preserve\">${esc(v)}</t></is></c>")
            }
            sheet.append("</row>")
        }
        row(1, t.headers, true)
        t.rows.forEachIndexed { i, r -> row(i + 2, r, false) }
        sheet.append("</sheetData></worksheet>")
        val sheetName = esc(t.title.replace(Regex("[\\[\\]:*?/\\\\]"), " ").trim().take(30).ifEmpty { "OneMate" })
        return listOf(
            "[Content_Types].xml" to XML + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/><Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/><Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/></Types>",
            "_rels/.rels" to XML + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>",
            "xl/workbook.xml" to XML + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets><sheet name=\"$sheetName\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>",
            "xl/_rels/workbook.xml.rels" to XML + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/><Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/></Relationships>",
            "xl/styles.xml" to XML + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font><font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts><fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill></fills><borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders><cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs><cellXfs count=\"2\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/><xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/></cellXfs></styleSheet>",
            "xl/worksheets/sheet1.xml" to sheet.toString(),
        )
    }

    private fun docxParts(t: ExportTable): List<Pair<String, String>> {
        fun cell(text: String, bold: Boolean, w: Int): String {
            val paras = text.split('\n').joinToString("") { line ->
                "<w:p><w:pPr><w:spacing w:after=\"0\"/></w:pPr><w:r><w:rPr>${if (bold) "<w:b/>" else ""}<w:sz w:val=\"18\"/></w:rPr><w:t xml:space=\"preserve\">${esc(line)}</w:t></w:r></w:p>"
            }
            return "<w:tc><w:tcPr><w:tcW w:w=\"$w\" w:type=\"dxa\"/>${if (bold) "<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"F2F2EE\"/>" else ""}</w:tcPr>$paras</w:tc>"
        }
        val n = t.headers.size.coerceAtLeast(1)
        val colW = 15000 / n
        val body = StringBuilder()
        body.append("<w:p><w:r><w:rPr><w:b/><w:sz w:val=\"32\"/></w:rPr><w:t xml:space=\"preserve\">${esc(t.title)}</w:t></w:r></w:p>")
        body.append("<w:tbl><w:tblPr><w:tblW w:w=\"0\" w:type=\"auto\"/><w:tblBorders>")
        listOf("top", "left", "bottom", "right", "insideH", "insideV").forEach { body.append("<w:$it w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"BBBBBB\"/>") }
        body.append("</w:tblBorders></w:tblPr><w:tblGrid>")
        repeat(n) { body.append("<w:gridCol w:w=\"$colW\"/>") }
        body.append("</w:tblGrid>")
        body.append("<w:tr><w:trPr><w:tblHeader/></w:trPr>${t.headers.joinToString("") { cell(it, true, colW) }}</w:tr>")
        t.rows.forEach { r -> body.append("<w:tr>${r.joinToString("") { cell(it, false, colW) }}</w:tr>") }
        body.append("</w:tbl><w:sectPr><w:pgSz w:w=\"16838\" w:h=\"11906\" w:orient=\"landscape\"/><w:pgMar w:top=\"850\" w:right=\"850\" w:bottom=\"850\" w:left=\"850\" w:header=\"400\" w:footer=\"400\" w:gutter=\"0\"/></w:sectPr>")
        return listOf(
            "[Content_Types].xml" to XML + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>",
            "_rels/.rels" to XML + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>",
            "word/document.xml" to XML + "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>$body</w:body></w:document>",
        )
    }

    // ---- shared layout for PNG / JPG / PDF / SVG ----

    private class Laid(val colX: List<Float>, val colW: List<Float>, val head: List<List<String>>, val rows: List<List<List<String>>>, val rowH: List<Float>, val headH: Float)

    private const val LINE = 15f
    private const val PAD = 6f

    private fun paints(): Pair<Paint, Paint> {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(17, 17, 17); textSize = 11f }
        val b = Paint(p).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        return p to b
    }

    private fun wrap(text: String, paint: Paint, maxW: Float): List<String> {
        val out = ArrayList<String>()
        for (para in text.split('\n')) {
            var rest = para
            if (rest.isEmpty()) { out.add(""); continue }
            while (rest.isNotEmpty()) {
                val n = paint.breakText(rest, true, maxW, null).coerceAtLeast(1)
                out.add(rest.substring(0, n))
                rest = rest.substring(n)
            }
        }
        return out.ifEmpty { listOf("") }
    }

    private fun layout(t: ExportTable, width: Float, p: Paint, b: Paint): Laid {
        val avail = width - 2 * M
        val n = t.headers.size.coerceAtLeast(1)
        // Natural width of each column (longest text, capped), then scaled to the page width
        val natural = List(n) { c ->
            val longest = (t.rows.map { p.measureText(it.getOrElse(c) { "" }.lines().maxByOrNull { l -> l.length } ?: "") } + b.measureText(t.headers.getOrElse(c) { "" })).maxOrNull() ?: 0f
            (longest + 2 * PAD).coerceIn(40f, 260f)
        }
        val sum = natural.sum()
        val widths = natural.map { it / sum * avail }
        val xs = ArrayList<Float>()
        var x = M
        widths.forEach { xs.add(x); x += it }
        val head = t.headers.mapIndexed { c, h -> wrap(h, b, widths[c] - 2 * PAD) }
        val rows = t.rows.map { r -> List(n) { c -> wrap(r.getOrElse(c) { "" }, p, widths[c] - 2 * PAD) } }
        val rowH = rows.map { cells -> cells.maxOf { it.size } * LINE + 2 * PAD }
        val headH = head.maxOf { it.size } * LINE + 2 * PAD
        return Laid(xs, widths, head, rows, rowH, headH)
    }

    private const val TITLE_H = 46f

    private fun drawRow(c: Canvas, y: Float, cells: List<List<String>>, h: Float, laid: Laid, paint: Paint, fill: Int?, line: Paint) {
        if (fill != null) c.drawRect(M, y, W - M, y + h, Paint().apply { color = fill })
        cells.forEachIndexed { i, lines -> lines.forEachIndexed { k, s -> c.drawText(s, laid.colX[i] + PAD, y + PAD + LINE * (k + 1) - 4f, paint) } }
        c.drawLine(M, y + h, W - M, y + h, line)
    }

    private fun image(t: ExportTable, file: File, fmt: Bitmap.CompressFormat) {
        val (p, b) = paints()
        val laid = layout(t, W, p, b)
        val total = TITLE_H + laid.headH + laid.rowH.sum() + 2 * M
        val scale = minOf(2f, IMG_MAX_PX / total)
        val bmp = Bitmap.createBitmap((W * scale).toInt().coerceAtLeast(1), (total * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        c.scale(scale, scale)
        val title = Paint(b).apply { textSize = 18f }
        c.drawText(t.title, M, M + 18f, title)
        val line = Paint().apply { color = Color.rgb(220, 220, 220); strokeWidth = 1f }
        var y = M + TITLE_H - 10f
        drawRow(c, y, laid.head, laid.headH, laid, b, Color.rgb(242, 242, 238), line)
        y += laid.headH
        laid.rows.forEachIndexed { i, r -> drawRow(c, y, r, laid.rowH[i], laid, p, null, line); y += laid.rowH[i] }
        file.outputStream().use { bmp.compress(fmt, 92, it) }
        bmp.recycle()
    }

    private fun pdf(t: ExportTable, file: File) {
        val (p, b) = paints()
        val pw = 842f
        val ph = 595f
        val laid = layout(t, pw, p, b)
        // Same layout, laid out for the landscape A4 page width
        val doc = PdfDocument()
        val line = Paint().apply { color = Color.rgb(220, 220, 220); strokeWidth = 1f }
        var pageNo = 0
        var page: PdfDocument.Page? = null
        var y = 0f
        fun closePage() { page?.let { pg -> pg.canvas.drawText("OneMate", M, ph - 16f, Paint(p).apply { textSize = 8f; color = Color.GRAY }); doc.finishPage(pg) }; page = null }
        fun newPage(): Canvas {
            closePage()
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pw.toInt(), ph.toInt(), pageNo).create())
            y = M
            if (pageNo == 1) { page!!.canvas.drawText(t.title, M, y + 14f, Paint(b).apply { textSize = 16f }); y += 30f }
            return page!!.canvas
        }
        fun header(c: Canvas) { drawRowPdf(c, y, laid.head, laid.headH, laid, b, true, line); y += laid.headH }
        var c = newPage()
        header(c)
        laid.rows.forEachIndexed { i, r ->
            if (y + laid.rowH[i] > ph - 34f) { c = newPage(); header(c) }
            drawRowPdf(c, y, r, laid.rowH[i], laid, p, false, line)
            y += laid.rowH[i]
        }
        closePage()
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
    }

    private fun drawRowPdf(c: Canvas, y: Float, cells: List<List<String>>, h: Float, laid: Laid, paint: Paint, head: Boolean, line: Paint) {
        val right = laid.colX.last() + laid.colW.last()
        if (head) c.drawRect(M, y, right, y + h, Paint().apply { color = Color.rgb(242, 242, 238) })
        cells.forEachIndexed { i, lines -> lines.forEachIndexed { k, s -> c.drawText(s, laid.colX[i] + PAD, y + PAD + LINE * (k + 1) - 4f, paint) } }
        c.drawLine(M, y + h, right, y + h, line)
    }

    private fun svg(t: ExportTable): String {
        val (p, b) = paints()
        val laid = layout(t, W, p, b)
        val total = TITLE_H + laid.headH + laid.rowH.sum() + 2 * M
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"${W.toInt()}\" height=\"${total.toInt()}\" viewBox=\"0 0 ${W.toInt()} ${total.toInt()}\" font-family=\"Arial, Helvetica, sans-serif\" font-size=\"11\">\n")
        sb.append("<rect width=\"100%\" height=\"100%\" fill=\"#ffffff\"/>\n")
        sb.append("<text x=\"$M\" y=\"${M + 18f}\" font-size=\"18\" font-weight=\"bold\" fill=\"#111111\">${esc(t.title)}</text>\n")
        var y = M + TITLE_H - 10f
        fun row(cells: List<List<String>>, h: Float, bold: Boolean, fill: String?) {
            if (fill != null) sb.append("<rect x=\"$M\" y=\"$y\" width=\"${W - 2 * M}\" height=\"$h\" fill=\"$fill\"/>\n")
            cells.forEachIndexed { i, lines -> lines.forEachIndexed { k, s ->
                if (s.isNotEmpty()) sb.append("<text x=\"${laid.colX[i] + PAD}\" y=\"${y + PAD + LINE * (k + 1) - 4f}\" fill=\"#111111\"${if (bold) " font-weight=\"bold\"" else ""} xml:space=\"preserve\">${esc(s)}</text>\n")
            } }
            sb.append("<line x1=\"$M\" y1=\"${y + h}\" x2=\"${W - M}\" y2=\"${y + h}\" stroke=\"#dcdcdc\"/>\n")
            y += h
        }
        row(laid.head, laid.headH, true, "#f2f2ee")
        laid.rows.forEachIndexed { i, r -> row(r, laid.rowH[i], false, null) }
        sb.append("</svg>\n")
        return sb.toString()
    }
}
