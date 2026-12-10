package com.lantechbd.onemate.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exports calculation history as a PDF (several pages) or as one tall JPG picture.
 * Each entry shows its name, the calculation, the result, the labels of single numbers, and when / where it was made.
 * The file is written to the cache and can then be shared or saved to the phone by the caller.
 */
object HistoryExport {
    private const val W = 595
    private const val H = 842
    private const val M = 40f
    private const val BOTTOM = H - 60f
    private const val JPG_SCALE = 2f
    private const val JPG_MAX_PX = 16000

    private enum class Kind(val h: Float) { Name(20f), Expr(17f), Result(26f), Note(16f), Meta(14f) }

    private class Styles {
        val base = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(17, 17, 17); textSize = 12f }
        val name = Paint(base).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textSize = 14f }
        val expr = Paint(base).apply { color = Color.rgb(90, 90, 90); textSize = 12f }
        val result = Paint(base).apply { color = Color.rgb(196, 111, 0); typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textSize = 18f }
        val note = Paint(base).apply { color = Color.rgb(70, 63, 46); textSize = 11f }
        val meta = Paint(base).apply { color = Color.rgb(130, 130, 130); textSize = 9f }
        val rule = Paint().apply { color = Color.rgb(225, 225, 225); strokeWidth = 1f }
        val title = Paint(base).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textSize = 18f }
        fun of(k: Kind) = when (k) { Kind.Name -> name; Kind.Expr -> expr; Kind.Result -> result; Kind.Note -> note; Kind.Meta -> meta }
    }

    private fun wrap(text: String, paint: Paint, maxW: Float): List<String> {
        val out = ArrayList<String>()
        var rest = text
        while (rest.isNotEmpty()) {
            val n = paint.breakText(rest, true, maxW, null).coerceAtLeast(1)
            out.add(rest.substring(0, n))
            rest = rest.substring(n)
        }
        return out.ifEmpty { listOf("") }
    }

    private fun linesOf(e: HistoryEntry, st: Styles, bangla: Boolean): List<Pair<Kind, String>> {
        val maxW = W - 2 * M
        val out = ArrayList<Pair<Kind, String>>()
        if (e.name.isNotBlank()) wrap(e.name, st.name, maxW).forEach { out.add(Kind.Name to it) }
        wrap(e.expression, st.expr, maxW).forEach { out.add(Kind.Expr to it) }
        out.add(Kind.Result to "= ${e.result}")
        e.notes.lines().filter { it.contains('\t') }.forEach { n ->
            wrap(com.lantechbd.onemate.calc.numberKeyTitle(n.substringBefore('\t'), e.expression) + "  →  " + n.substringAfter('\t'), st.note, maxW - 12f).forEach { out.add(Kind.Note to it) }
        }
        val locale = if (bangla) Locale("bn", "BD") else Locale.getDefault()
        val time = SimpleDateFormat("d MMM yyyy, h:mm a", locale).format(Date(e.createdAt))
        val place = Geo.placeOf(e.geo)
        out.add(Kind.Meta to (if (place.isNotBlank()) "$time  ·  $place" else time))
        return out
    }

    private fun blockHeight(lines: List<Pair<Kind, String>>) = lines.sumOf { it.first.h.toDouble() }.toFloat() + 16f

    private fun drawBlock(c: Canvas, lines: List<Pair<Kind, String>>, y0: Float, st: Styles): Float {
        var y = y0
        for ((k, text) in lines) {
            y += k.h
            c.drawText(text, if (k == Kind.Note) M + 12f else M, y - 4f, st.of(k))
        }
        y += 8f
        c.drawLine(M, y, W - M, y, st.rule)
        return y + 8f
    }

    private fun dir(context: Context) = File(context.cacheDir, "reports").apply { mkdirs() }

    fun createPdf(context: Context, entries: List<HistoryEntry>, bangla: Boolean): File {
        val st = Styles()
        val doc = PdfDocument()
        var pageNo = 0
        var page: PdfDocument.Page? = null
        var y = 0f
        fun closePage() {
            page?.let {
                it.canvas.drawText("OneMate", M, H - 24f, st.meta)
                val n = (if (bangla) "পৃষ্ঠা " else "Page ") + pageNo
                it.canvas.drawText(n, W - M - st.meta.measureText(n), H - 24f, st.meta)
                doc.finishPage(it)
            }
            page = null
        }
        fun newPage() {
            closePage()
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNo).create())
            y = M
            if (pageNo == 1) {
                page!!.canvas.drawText(if (bangla) "OneMate হিস্টোরি" else "OneMate history", M, y + 18f, st.title)
                y += 36f
            }
        }
        for (e in entries) {
            val lines = linesOf(e, st, bangla)
            val h = blockHeight(lines)
            if (page == null || y + h > BOTTOM) newPage()
            y = drawBlock(page!!.canvas, lines, y, st)
        }
        if (page == null) newPage()
        closePage()
        val file = File(dir(context), "onemate-history.pdf")
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    /** One tall JPG. Returns the file and how many entries fitted (very long lists are cut at the picture size limit). */
    fun createJpg(context: Context, entries: List<HistoryEntry>, bangla: Boolean, png: Boolean = false): Pair<File, Int> {
        val st = Styles()
        val maxUnits = JPG_MAX_PX / JPG_SCALE
        var total = M + 40f
        val blocks = ArrayList<List<Pair<Kind, String>>>()
        for (e in entries) {
            val lines = linesOf(e, st, bangla)
            val h = blockHeight(lines)
            if (total + h + M > maxUnits) break
            blocks.add(lines)
            total += h
        }
        total += M
        val bmp = Bitmap.createBitmap((W * JPG_SCALE).toInt(), (total * JPG_SCALE).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        c.scale(JPG_SCALE, JPG_SCALE)
        c.drawText(if (bangla) "OneMate হিস্টোরি" else "OneMate history", M, M + 18f, st.title)
        var y = M + 40f
        for (b in blocks) y = drawBlock(c, b, y, st)
        val file = File(dir(context), if (png) "onemate-history.png" else "onemate-history.jpg")
        file.outputStream().use { bmp.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 92, it) }
        bmp.recycle()
        return file to blocks.size
    }

    /** Whole history as one table (for Excel, Word, CSV and SVG): name, calculation, result, number labels, time, place. */
    fun table(entries: List<HistoryEntry>, bangla: Boolean): ExportTable {
        fun tr(en: String, bn: String) = if (bangla) bn else en
        val locale = if (bangla) Locale("bn", "BD") else Locale.getDefault()
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", locale)
        val rows = entries.map { e ->
            val labels = e.notes.lines().filter { it.contains('\t') }.joinToString("\n") {
                com.lantechbd.onemate.calc.numberKeyTitle(it.substringBefore('\t'), e.expression) + " \u2192 " + it.substringAfter('\t')
            }
            listOf(e.name, e.expression, e.result, labels, fmt.format(Date(e.createdAt)), Geo.placeOf(e.geo))
        }
        return ExportTable(
            tr("OneMate history", "OneMate হিস্টোরি"),
            listOf(tr("Name", "নাম"), tr("Calculation", "হিসাব"), tr("Result", "ফলাফল"), tr("Number labels", "সংখ্যার লেবেল"), tr("Date", "তারিখ"), tr("Place", "স্থান")),
            rows,
        )
    }

    /** Creates the file for [format]: PDF / JPG / PNG keep the rich page layout, the other formats use the table. */
    fun createAny(context: Context, entries: List<HistoryEntry>, format: ExportFormat, bangla: Boolean): Pair<File, Int> = when (format) {
        ExportFormat.PDF -> createPdf(context, entries, bangla) to entries.size
        ExportFormat.JPG -> createJpg(context, entries, bangla)
        ExportFormat.PNG -> createJpg(context, entries, bangla, png = true)
        else -> TableExport.create(context, table(entries, bangla), format, "onemate-history") to entries.size
    }

    /**
     * Shares one file or many files at once. Some apps refuse the SVG type, so SVG goes out as a generic file;
     * the content URI is also put into ClipData so the receiving app really gets the read permission.
     */
    fun share(context: Context, file: File, mime: String, title: String) = shareMany(context, listOf(file to mime), title)

    fun shareMany(context: Context, files: List<Pair<File, String>>, title: String) {
        if (files.isEmpty()) return
        val uris = ArrayList<android.net.Uri>(files.map { (f, _) -> FileProvider.getUriForFile(context, context.packageName + ".fileprovider", f) })
        // One file keeps its own type (an SVG stays image/svg+xml); several files use a general type
        // An SVG goes out as a generic file: WhatsApp and similar apps cannot show it as a picture and then report a false "no internet"
        val type = if (files.size == 1) shareType(files[0].first, files[0].second) else "*/*"
        ProblemLog.add(context, "share", "names=${files.map { it.first.name }} type=$type")
        val send = if (uris.size == 1) Intent(Intent.ACTION_SEND).apply { putExtra(Intent.EXTRA_STREAM, uris[0]) }
        else Intent(Intent.ACTION_SEND_MULTIPLE).apply { putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris) }
        send.type = type
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val clip = android.content.ClipData.newRawUri("", uris[0])
        uris.drop(1).forEach { clip.addItem(android.content.ClipData.Item(it)) }
        send.clipData = clip
        context.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }

    /** Type used when sharing: SVG is sent as a generic file, everything else keeps its own type. */
    private fun shareType(file: File, mime: String): String =
        if (file.name.endsWith(".svg", ignoreCase = true)) "application/octet-stream" else mime

    /** Copies every file into the folder the user picked (several files) and returns how many were saved. */
    fun saveMany(context: Context, files: List<Pair<File, String>>, folder: android.net.Uri): Int {
        val resolver = context.contentResolver
        val parent = android.provider.DocumentsContract.buildDocumentUriUsingTree(folder, android.provider.DocumentsContract.getTreeDocumentId(folder))
        var saved = 0
        for ((file, mime) in files) {
            try {
                val target = android.provider.DocumentsContract.createDocument(resolver, parent, mime, file.name) ?: continue
                val ok = resolver.openOutputStream(target)?.use { out -> file.inputStream().use { it.copyTo(out) } } != null
                // Some storage providers change the name (for example "x.svg" becomes "x.svg.1"); put the right name back
                try {
                    val shown = resolver.query(target, arrayOf(android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                    if (shown != null && shown != file.name) android.provider.DocumentsContract.renameDocument(resolver, target, file.name)
                } catch (ex: Exception) { /* keep the name the provider chose */ }
                ProblemLog.add(context, "save", "name=${file.name} mime=$mime ok=$ok uri=$target")
                if (ok) saved++
            } catch (ex: Exception) {
                ProblemLog.add(context, "save", "name=${file.name} mime=$mime error=${ex.message ?: ex.javaClass.simpleName}")
            }
        }
        return saved
    }
}

/** "Save as" screen that asks for the real file type, so the provider keeps the extension (an SVG stays .svg). */
class CreateAnyDocument : androidx.activity.result.contract.ActivityResultContract<Pair<String, String>, android.net.Uri?>() {
    override fun createIntent(context: Context, input: Pair<String, String>): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(input.second).putExtra(Intent.EXTRA_TITLE, input.first)
    override fun parseResult(resultCode: Int, intent: Intent?): android.net.Uri? =
        if (resultCode == android.app.Activity.RESULT_OK) intent?.data else null
}
