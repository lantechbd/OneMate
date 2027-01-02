package com.lantechbd.onemate.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import com.lantechbd.onemate.engine.CopyRules
import com.lantechbd.onemate.engine.ExportIndex
import com.lantechbd.onemate.engine.Scene
import com.lantechbd.onemate.engine.SceneCodec
import com.lantechbd.onemate.engine.SceneSvg
import com.lantechbd.onemate.engine.SavedItem
import com.lantechbd.onemate.engine.Shape
import java.io.ByteArrayOutputStream
import java.io.File

/** The file kinds a result can be written as. */
internal enum class ExportFormat(val label: String, val ext: String, val mime: String, val picture: Boolean) {
    PNG("PNG", "png", "image/png", true),
    JPG("JPG", "jpg", "image/jpeg", true),
    SVG("SVG", "svg", "image/svg+xml", true),
    PDF("PDF", "pdf", "application/pdf", true),
    CSV("CSV", "csv", "text/csv", false),
    TXT("TXT", "txt", "text/plain", false),
}

/** Draws a [Scene] on an Android canvas; the screen, the picture files and the PDF all use this, so they look the same. */
internal object SceneDraw {
    private fun fill(c: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = c }

    private fun stroke(c: Int, w: Double) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; color = c; strokeWidth = w.toFloat(); strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }

    fun draw(canvas: Canvas, scene: Scene, scale: Float) {
        canvas.save()
        canvas.scale(scale, scale)
        canvas.drawColor(scene.bg)
        for (s in scene.items) {
            when (s) {
                is Shape.Box -> {
                    val r = RectF(s.x.toFloat(), s.y.toFloat(), (s.x + s.w).toFloat(), (s.y + s.h).toFloat())
                    if (s.fill != 0) canvas.drawRoundRect(r, s.radius.toFloat(), s.radius.toFloat(), fill(s.fill))
                    if (s.stroke != 0 && s.strokeW > 0) canvas.drawRoundRect(r, s.radius.toFloat(), s.radius.toFloat(), stroke(s.stroke, s.strokeW))
                }
                is Shape.Line -> {
                    val p = stroke(s.color, s.w)
                    if (s.dashed) p.pathEffect = DashPathEffect(floatArrayOf((s.w * 3).toFloat(), (s.w * 2).toFloat()), 0f)
                    canvas.drawLine(s.x1.toFloat(), s.y1.toFloat(), s.x2.toFloat(), s.y2.toFloat(), p)
                }
                is Shape.Dot -> {
                    if (s.fill != 0) canvas.drawCircle(s.cx.toFloat(), s.cy.toFloat(), s.r.toFloat(), fill(s.fill))
                    if (s.stroke != 0 && s.strokeW > 0) canvas.drawCircle(s.cx.toFloat(), s.cy.toFloat(), s.r.toFloat(), stroke(s.stroke, s.strokeW))
                }
                is Shape.Poly -> {
                    val path = Path()
                    s.xs.indices.forEach { i -> if (i == 0) path.moveTo(s.xs[i].toFloat(), s.ys[i].toFloat()) else path.lineTo(s.xs[i].toFloat(), s.ys[i].toFloat()) }
                    path.close()
                    if (s.fill != 0) canvas.drawPath(path, fill(s.fill))
                    if (s.stroke != 0 && s.strokeW > 0) canvas.drawPath(path, stroke(s.stroke, s.strokeW))
                }
                is Shape.Arc -> {
                    val r = RectF((s.cx - s.r).toFloat(), (s.cy - s.r).toFloat(), (s.cx + s.r).toFloat(), (s.cy + s.r).toFloat())
                    canvas.drawArc(r, s.start.toFloat(), s.sweep.toFloat(), false, stroke(s.color, s.w))
                }
                is Shape.Label -> {
                    val p = fill(s.color).apply {
                        textSize = s.size.toFloat()
                        typeface = if (s.bold) Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) else Typeface.SANS_SERIF
                        textAlign = when (s.anchor) { 1 -> Paint.Align.CENTER; 2 -> Paint.Align.RIGHT; else -> Paint.Align.LEFT }
                    }
                    canvas.drawText(s.text, s.x.toFloat(), s.y.toFloat(), p)
                }
            }
        }
        canvas.restore()
    }

    /** A picture of the scene, [width] pixels wide (the height follows). */
    fun bitmap(scene: Scene, width: Int): Bitmap {
        val scale = width / scene.width.toFloat()
        val bmp = Bitmap.createBitmap(width, Math.max(1, Math.round(scene.height * scale).toInt()), Bitmap.Config.ARGB_8888)
        draw(Canvas(bmp), scene, scale)
        return bmp
    }
}

/** Makes the bytes of each export format, shares or saves them, and keeps the list of what was made. */
internal object ExportKit {
    /** Width of exported pictures in pixels (HD). */
    const val PICTURE_WIDTH = 2000

    fun bytes(format: ExportFormat, scene: Scene, csv: String, text: String): ByteArray = when (format) {
        ExportFormat.SVG -> SceneSvg.toSvg(scene).toByteArray(Charsets.UTF_8)
        ExportFormat.CSV -> ("﻿" + csv).toByteArray(Charsets.UTF_8)
        ExportFormat.TXT -> text.toByteArray(Charsets.UTF_8)
        ExportFormat.PNG, ExportFormat.JPG -> {
            val bmp = SceneDraw.bitmap(scene, PICTURE_WIDTH)
            val out = ByteArrayOutputStream()
            if (format == ExportFormat.PNG) bmp.compress(Bitmap.CompressFormat.PNG, 100, out) else bmp.compress(Bitmap.CompressFormat.JPEG, 95, out)
            bmp.recycle()
            out.toByteArray()
        }
        ExportFormat.PDF -> {
            val doc = PdfDocument()
            // One page as wide as an A4 page in points; the board is fitted to it
            val pageW = 595
            val scale = pageW / scene.width.toFloat()
            val pageH = Math.max(1, Math.round(scene.height * scale).toInt())
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
            SceneDraw.draw(page.canvas, scene, scale)
            doc.finishPage(page)
            val out = ByteArrayOutputStream()
            doc.writeTo(out)
            doc.close()
            out.toByteArray()
        }
    }

    private fun fileName(title: String, format: ExportFormat): String {
        val base = title.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifEmpty { "OneMate" }.take(40)
        return "OneMate_${base}_${System.currentTimeMillis() / 1000}.${format.ext}"
    }

    /** Opens the phone's share sheet with the file. */
    fun share(context: Context, title: String, format: ExportFormat, data: ByteArray) {
        try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, fileName(title, format))
            file.writeBytes(data)
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = format.mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, null))
        } catch (ex: Exception) {
            Toast.makeText(context, t("Could not share the file.", "ফাইল শেয়ার করা যায়নি।"), Toast.LENGTH_SHORT).show()
        }
    }

    /** v0.1.455: several files at once, each with its own name, and a text beside them. */
    fun shareMany(context: Context, files: List<Pair<String, ByteArray>>, format: ExportFormat, text: String = "") {
        if (files.size == 1 && text.isEmpty()) { share(context, files[0].first, format, files[0].second); return }
        try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val uris = ArrayList<android.net.Uri>()
            files.forEachIndexed { i, (title, data) ->
                val file = File(dir, fileName(title, format).replace(".${format.ext}", "_${i + 1}.${format.ext}"))
                file.writeBytes(data)
                uris.add(FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file))
            }
            val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = format.mime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                if (text.isNotEmpty()) putExtra(Intent.EXTRA_TEXT, text)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, null))
        } catch (ex: Exception) {
            Toast.makeText(context, t("Could not share the file.", "ফাইল শেয়ার করা যায়নি।"), Toast.LENGTH_SHORT).show()
        }
    }

    /** Saves the file in the Downloads folder (in a OneMate folder). Returns true when it worked. */
    @android.annotation.SuppressLint("NewApi")
    fun saveToDownloads(context: Context, title: String, format: ExportFormat, data: ByteArray): Boolean {
        if (Build.VERSION.SDK_INT < 29) {
            Toast.makeText(context, t("On this Android version use Share to save the file.", "এই অ্যান্ড্রয়েড সংস্করণে ফাইল রাখতে শেয়ার ব্যবহার করুন।"), Toast.LENGTH_LONG).show()
            return false
        }
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName(title, format))
                put(MediaStore.Downloads.MIME_TYPE, format.mime)
                put(MediaStore.Downloads.RELATIVE_PATH, "Download/OneMate")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
            context.contentResolver.openOutputStream(uri)?.use { it.write(data) }
            true
        } catch (ex: Exception) {
            false
        }
    }

    /**
     * Says "Copied" on Android 12 and older. Android 13 and newer shows its own confirmation after every copy, so the app
     * stays quiet there (see CopyRules).
     */
    fun saidCopied(context: Context, message: String = t("Copied", "কপি হয়েছে")) {
        if (CopyRules.appSaysCopied(android.os.Build.VERSION.SDK_INT)) android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
    }

    /** Puts plain text on the phone's clipboard. */
    fun copyText(context: Context, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("OneMate", text))
    }

    /** Copies the picture itself (as a file link) so other apps can paste it. */
    fun copyPicture(context: Context, title: String, scene: Scene): Boolean = try {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName(title, ExportFormat.PNG))
        file.writeBytes(bytes(ExportFormat.PNG, scene, "", ""))
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newUri(context.contentResolver, "OneMate", uri))
        true
    } catch (ex: Exception) {
        false
    }

    /** The text now on the clipboard, or null. */
    fun pasteText(context: Context): String? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()?.takeIf { it.isNotBlank() }
    }
}

/** The list of everything the person made or exported, with the picture kept so it can be exported again. */
internal object ExportStore {
    private const val PREFS = "onemate_exports"
    private const val KEY = "index"

    private fun dir(context: Context) = File(context.filesDir, "exports").apply { mkdirs() }

    fun list(context: Context): List<SavedItem> =
        ExportIndex.decode(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: "")

    private fun write(context: Context, items: List<SavedItem>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, ExportIndex.encode(items)).apply()
    }

    /** Remembers a result (its picture, CSV and text) and what was done with it ([how]: Shared, Saved, Copied...). */
    fun record(context: Context, title: String, kind: String, how: String, scene: Scene, csv: String, text: String) {
        try {
            val id = System.currentTimeMillis().toString()
            val d = dir(context)
            File(d, "$id.scene").writeText(SceneCodec.encode(scene))
            File(d, "$id.csv").writeText(csv)
            File(d, "$id.txt").writeText(text)
            write(context, ExportIndex.add(list(context), SavedItem(id, System.currentTimeMillis(), title, kind, how)))
        } catch (ex: Exception) { /* the list is a convenience; the export itself already worked */ }
    }

    /** The kept parts of an item, or null when its files are gone. */
    fun load(context: Context, id: String): Triple<Scene, String, String>? = try {
        val d = dir(context)
        val scene = SceneCodec.decode(File(d, "$id.scene").readText())
        if (scene == null) null else Triple(scene, File(d, "$id.csv").readText(), File(d, "$id.txt").readText())
    } catch (ex: Exception) {
        null
    }

    fun delete(context: Context, id: String) {
        val d = dir(context)
        listOf("scene", "csv", "txt").forEach { File(d, "$id.$it").delete() }
        write(context, list(context).filter { it.id != id })
    }
}
