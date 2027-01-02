package com.lantechbd.onemate.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.res.ResourcesCompat
import com.lantechbd.onemate.R
import com.lantechbd.onemate.data.CodeReader
import com.lantechbd.onemate.engine.Art
import com.lantechbd.onemate.engine.ArtPath
import com.lantechbd.onemate.engine.ArtSvg
import com.lantechbd.onemate.engine.PictureSize
import com.lantechbd.onemate.engine.QrArt
import com.lantechbd.onemate.engine.QrLook
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** v0.1.454: an [Art] made ready once for the canvas of Android: its paths and paints are kept while it is drawn again and again. */
internal class ArtDraw(context: Context, private val art: Art) {
    private val fonts: List<Typeface> = listOf(own(context), Typeface.create(Typeface.SERIF, Typeface.BOLD), Typeface.create(Typeface.MONOSPACE, Typeface.BOLD), Typeface.create("casual", Typeface.BOLD))
    private val paths: List<Triple<ArtPath, Path, Paint>> = art.paths.map { p ->
        val path = PathParser().parsePathString(p.d).toPath().apply { if (p.evenOdd) fillType = PathFillType.EvenOdd }.asAndroidPath()
        Triple(p, path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            val f = p.fill
            if (f == null) {
                style = Paint.Style.STROKE; color = p.line; strokeWidth = p.lineW.toFloat(); strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
                if (p.dash > 0) { strokeCap = Paint.Cap.BUTT; pathEffect = DashPathEffect(floatArrayOf(p.dash.toFloat(), p.dash.toFloat()), 0f) }
            } else { style = Paint.Style.FILL; color = f.a; if (f.two) shader = LinearGradient(f.x1.toFloat(), f.y1.toFloat(), f.x2.toFloat(), f.y2.toFloat(), f.a, f.b, Shader.TileMode.CLAMP) }
        })
    }
    private val words = art.texts.map { t -> t to Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { color = t.ink; textSize = t.size.toFloat(); textAlign = Paint.Align.CENTER; typeface = if (t.bold) fonts[t.font.coerceIn(0, 3)] else Typeface.create(fonts[t.font.coerceIn(0, 3)], Typeface.NORMAL) } }

    /** Draws it [scale] times larger with its corner at the corner of the canvas. */
    fun on(c: Canvas, scale: Float) {
        c.save()
        c.scale(scale, scale)
        if (art.back != 0) c.drawRect(0f, 0f, art.w.toFloat(), art.h.toFloat(), Paint().apply { color = art.back })
        paths.forEach { (p, path, paint) ->
            c.save()
            c.translate(p.dx.toFloat(), p.dy.toFloat())
            c.scale(p.k.toFloat(), p.k.toFloat())
            c.drawPath(path, paint)
            c.restore()
        }
        words.forEach { (t, paint) -> c.drawText(t.text, t.x.toFloat(), t.y.toFloat(), paint) }
        c.restore()
    }

    companion object {
        private var mine: Typeface? = null
        private fun own(context: Context): Typeface = mine ?: (try { ResourcesCompat.getFont(context, R.font.inter_semibold) } catch (ex: Exception) { null } ?: Typeface.DEFAULT_BOLD).also { mine = it }

        /** A picture [width] dots wide; [ground] is the colour under it, 0 = see-through. */
        fun bitmap(context: Context, art: Art, width: Int, ground: Int = 0): Bitmap {
            val w = width.coerceIn(16, 8000)
            val b = Bitmap.createBitmap(w, Math.round(w * art.h / art.w).toInt().coerceIn(1, 12_000), Bitmap.Config.ARGB_8888)
            val c = Canvas(b)
            if (ground != 0) c.drawColor(ground)
            ArtDraw(context, art).on(c, (w / art.w).toFloat())
            return b
        }

        /** The file of a picture that is [mm] wide in print. */
        fun bytes(context: Context, art: Art, format: ExportFormat, mm: Double, dpi: Int): ByteArray = when (format) {
            ExportFormat.SVG -> ArtSvg.write(art, mm).toByteArray(Charsets.UTF_8)
            ExportFormat.PDF -> {
                val doc = PdfDocument()
                val wide = (mm / 25.4 * 72).coerceAtLeast(20.0)
                val page = doc.startPage(PdfDocument.PageInfo.Builder(Math.ceil(wide).toInt(), Math.ceil(wide * art.h / art.w).toInt(), 1).create())
                ArtDraw(context, art).on(page.canvas, (wide / art.w).toFloat())
                doc.finishPage(page)
                ByteArrayOutputStream().also { doc.writeTo(it); doc.close() }.toByteArray()
            }
            else -> {
                val b = bitmap(context, art, Math.round(mm / 25.4 * dpi).toInt(), if (format == ExportFormat.JPG) -1 else 0)
                val out = ByteArrayOutputStream()
                if (format == ExportFormat.JPG) b.compress(Bitmap.CompressFormat.JPEG, 96, out) else b.compress(Bitmap.CompressFormat.PNG, 100, out)
                b.recycle()
                if (format == ExportFormat.JPG) PictureSize.jpg(out.toByteArray(), dpi) else PictureSize.png(out.toByteArray(), dpi)
            }
        }

        /**
         * Sheets with many small pictures: [page] and the cell are in millimetres, [at] gives the corner of each place. [cut] draws the
         * lines to cut along, [names] stand under the pictures (empty = none).
         */
        fun sheets(context: Context, arts: List<Art>, pageW: Double, pageH: Double, cellW: Double, cellH: Double, at: List<Pair<Double, Double>>, cut: Boolean, names: List<String>): ByteArray {
            val k = 72 / 25.4
            val doc = PdfDocument()
            val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = 0xFFB4BAC3.toInt(); strokeWidth = 0.5f; pathEffect = DashPathEffect(floatArrayOf(3f, 2.4f), 0f) }
            val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF3A3E46.toInt(); textAlign = Paint.Align.CENTER; typeface = own(context) }
            val ready = HashMap<Art, ArtDraw>()
            arts.indices.chunked(at.size.coerceAtLeast(1)).forEachIndexed { n, group ->
                val page = doc.startPage(PdfDocument.PageInfo.Builder(Math.round(pageW * k).toInt(), Math.round(pageH * k).toInt(), n + 1).create())
                val c = page.canvas
                group.forEachIndexed { i, a ->
                    val art = arts[a]
                    val x = at[i].first * k
                    val y = at[i].second * k
                    val w = cellW * k
                    val h = cellH * k
                    if (cut) c.drawRoundRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), 4f, 4f, line)
                    val name = names.getOrNull(a).orEmpty()
                    val under = if (name.isEmpty()) 0.0 else minOf(9.0, h * 0.13)
                    val edge = if (cut) w * 0.035 else 0.0
                    val s = minOf((w - 2 * edge) / art.w, (h - 2 * edge - under * 1.25) / art.h)
                    c.save()
                    c.translate((x + (w - art.w * s) / 2).toFloat(), (y + edge + (h - 2 * edge - under * 1.25 - art.h * s) / 2).toFloat())
                    ready.getOrPut(art) { ArtDraw(context, art) }.on(c, s.toFloat())
                    c.restore()
                    if (name.isNotEmpty()) {
                        small.textSize = under.toFloat()
                        var t = name
                        while (t.length > 4 && small.measureText(t) > w - 6) t = t.dropLast(2).trimEnd() + "…"
                        c.drawText(t, (x + w / 2).toFloat(), (y + h - edge - under * 0.25).toFloat(), small)
                    }
                }
                doc.finishPage(page)
            }
            return ByteArrayOutputStream().also { doc.writeTo(it); doc.close() }.toByteArray()
        }
    }
}

/** Shows an [Art] as large as its place allows. */
@Composable
internal fun ArtView(art: Art, modifier: Modifier) {
    val context = LocalContext.current
    val ready = remember(art) { ArtDraw(context, art) }
    androidx.compose.foundation.Canvas(modifier) {
        val k = minOf(size.width / art.w.toFloat(), size.height / art.h.toFloat())
        drawIntoCanvas { c ->
            c.nativeCanvas.save()
            c.nativeCanvas.translate((size.width - art.w.toFloat() * k) / 2f, (size.height - art.h.toFloat() * k) / 2f)
            ready.on(c.nativeCanvas, k)
            c.nativeCanvas.restore()
        }
    }
}

/** Reads the finished picture with the scanner of this phone after every change: 0 while it is tried, 1 it scans, 2 it does not. */
@Composable
internal fun rememberCodeCheck(art: Art, text: String, look: QrLook): Int {
    val context = LocalContext.current
    var state by remember { mutableStateOf(0) }
    LaunchedEffect(art, text) {
        state = 0
        // While a finger still pushes a slider nothing is tested
        delay(450L)
        val said = try { withContext(Dispatchers.Default) { ArtDraw.bitmap(context, art, 620, -1) }.let { b -> CodeReader.check(b, text).also { b.recycle() } } } catch (ex: OutOfMemoryError) { null }
        // Without the reader of Google the colours decide: dark enough on a light ground
        state = if (said ?: (QrArt.ease(look) > 0.45)) 1 else 2
    }
    return state
}
