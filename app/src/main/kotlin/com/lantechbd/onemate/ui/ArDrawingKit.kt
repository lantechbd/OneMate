package com.lantechbd.onemate.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.lantechbd.onemate.engine.ArExport
import java.io.ByteArrayOutputStream
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

/** Saves the real-size drawing of a measurement (PDF, SVG, DXF, PNG or JPG) in Downloads/OneMate, or opens the share sheet on old phones. */
internal object ArDrawingKit {
    private fun name(ext: String) = "OneMate_Measure_" + (System.currentTimeMillis() / 1000) + "." + ext

    @android.annotation.SuppressLint("NewApi")
    fun save(context: Context, ext: String, mime: String, text: String) = saveBytes(context, ext, mime, text.toByteArray(Charsets.UTF_8))

    @android.annotation.SuppressLint("NewApi")
    fun saveBytes(context: Context, ext: String, mime: String, data: ByteArray) {
        val ok = if (Build.VERSION.SDK_INT >= 29) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name(ext))
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, "Download/OneMate")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri == null) false else { context.contentResolver.openOutputStream(uri)?.use { it.write(data) }; true }
            } catch (ex: Exception) { false }
        } else false
        if (ok) {
            Toast.makeText(context, t("Saved in Downloads/OneMate", "Downloads/OneMate-এ রাখা হয়েছে"), Toast.LENGTH_LONG).show()
            return
        }
        // Old phone or a failed save: let the person send the file somewhere
        try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, name(ext)).apply { writeBytes(data) }
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, null))
        } catch (ex: Exception) {
            Toast.makeText(context, t("Could not save the drawing.", "ড্রয়িং রাখা যায়নি।"), Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Draws the drawing with canvas calls (lines, circles, text), so a PDF keeps it as vector. [pxPerMm] is the scale of the
     * canvas: points per mm for a PDF page, pixels per mm for a picture. [points] are in screen coordinates (metres, y down).
     */
    private fun render(c: Canvas, fit: ArExport.Fit, pxPerMm: Double, points: List<DoubleArray>, closed: Boolean, sides: List<String>, title: String) {
        val k = pxPerMm.toFloat()
        fun px(xMetres: Double) = ((xMetres * 1000.0 - fit.originX) * k).toFloat()
        fun py(yMetres: Double) = ((yMetres * 1000.0 - fit.originY) * k).toFloat()
        val th = fit.textMm.toFloat()
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1E88E5.toInt(); style = Paint.Style.STROKE; strokeWidth = th * 0.15f * k; strokeCap = Paint.Cap.ROUND }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF111111.toInt(); textSize = th * k; textAlign = Paint.Align.CENTER; typeface = Typeface.SANS_SERIF }
        val n = points.size
        val segs = if (closed && n >= 3) n else n - 1
        for (i in 0 until segs) {
            val a = points[i]; val b = points[(i + 1) % n]
            c.drawLine(px(a[0]), py(a[1]), px(b[0]), py(b[1]), line)
            sides.getOrNull(i)?.let { c.drawText(it, px((a[0] + b[0]) / 2), py((a[1] + b[1]) / 2) - th * 0.4f * k, ink) }
        }
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        points.forEachIndexed { i, p ->
            dot.color = if (i == 0) 0xFF2E7D32.toInt() else if (i == n - 1 && !closed) 0xFFE65100.toInt() else 0xFFFFB300.toInt()
            c.drawCircle(px(p[0]), py(p[1]), th * 0.3f * k, dot)
        }
        if (title.isNotBlank()) {
            val big = Paint(ink).apply { textSize = th * 1.3f * k; textAlign = Paint.Align.LEFT }
            c.drawText(title + (if (fit.ratio > 1) "   (" + fit.scaleText + ")" else "   (1:1)"), 0.5f * th * 4 * k, (fit.heightMm * k).toFloat() - th * 1.0f * k, big)
        }
    }

    /** A vector PDF: one page, as big as the drawing plus an even offset (not A4). */
    fun pdf(points: List<DoubleArray>, closed: Boolean, sides: List<String>, title: String): ByteArray {
        val fit = ArExport.fit(points)
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(fit.widthPt, fit.heightPt, 1).create())
        render(page.canvas, fit, fit.pointsPerMm, points, closed, sides, title)
        doc.finishPage(page)
        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()
        return out.toByteArray()
    }

    /** An HD picture (2000 px wide; the height follows the drawing, at most 8000 px), PNG or JPG. */
    fun picture(points: List<DoubleArray>, closed: Boolean, sides: List<String>, title: String, jpg: Boolean): ByteArray {
        val fit = ArExport.fit(points)
        val perMm = minOf(2000.0 / fit.widthMm, 8000.0 / fit.heightMm)
        val bmp = Bitmap.createBitmap(maxOf(1, Math.round(fit.widthMm * perMm).toInt()), maxOf(1, Math.round(fit.heightMm * perMm).toInt()), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFFFFFFF.toInt())
        render(c, fit, perMm, points, closed, sides, title)
        val out = ByteArrayOutputStream()
        if (jpg) bmp.compress(Bitmap.CompressFormat.JPEG, 95, out) else bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        bmp.recycle()
        return out.toByteArray()
    }
}
