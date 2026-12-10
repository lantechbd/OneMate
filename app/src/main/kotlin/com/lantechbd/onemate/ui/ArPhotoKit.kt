package com.lantechbd.onemate.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.opengl.GLES20
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import com.lantechbd.onemate.engine.ArMath
import com.lantechbd.onemate.engine.MeasureMath
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** A picture taken at one pin, with the camera's view-projection matrix of that moment so pins can be drawn on it later. */
internal class ArPhoto(val bitmap: Bitmap, val viewProj: FloatArray)

/** Taking, annotating and saving the pictures of the camera measure. Nothing leaves the phone unless the person shares it. */
internal object ArPhotoKit {
    private const val LONG_SIDE = 1600

    /** Reads the camera picture just drawn on the GL surface (GL thread only), flips it upright and shrinks it to [LONG_SIDE]. */
    fun capture(width: Int, height: Int, viewProj: FloatArray): ArPhoto? {
        if (width <= 0 || height <= 0) return null
        return try {
            val buf = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
            GLES20.glReadPixels(0, 0, width, height, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf)
            buf.position(0)
            val raw = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            raw.copyPixelsFromBuffer(buf)
            // OpenGL rows run bottom to top, so flip while shrinking
            val k = minOf(1f, LONG_SIDE.toFloat() / maxOf(width, height))
            val flip = Matrix().apply { postScale(k, -k) }
            val out = Bitmap.createBitmap(raw, 0, 0, width, height, flip, true)
            if (out !== raw) raw.recycle()
            ArPhoto(out, viewProj.copyOf())
        } catch (ex: Throwable) {
            null
        }
    }

    /** Where [pins] (raw world positions) fall on [photo], in picture pixels; null for a pin behind the camera. */
    fun screenOf(photo: ArPhoto, pins: List<DoubleArray>): List<DoubleArray?> =
        pins.map { MeasureMath.project(photo.viewProj, it[0], it[1], it[2], photo.bitmap.width.toDouble(), photo.bitmap.height.toDouble()) }

    /** The first crop frame for [photo]: every pin with a margin (see ArMath.cropRect). */
    fun autoCrop(photo: ArPhoto, pins: List<DoubleArray>): DoubleArray {
        val s = screenOf(photo, pins).filterNotNull()
        return ArMath.cropRect(s.map { it[0] }, s.map { it[1] }, photo.bitmap.width.toDouble(), photo.bitmap.height.toDouble(), 0.12)
    }

    /** How many pins are inside the picture. */
    fun visibleCount(photo: ArPhoto, pins: List<DoubleArray>): Int =
        screenOf(photo, pins).count { it != null && ArMath.inside(it[0], it[1], photo.bitmap.width.toDouble(), photo.bitmap.height.toDouble()) }

    /**
     * Draws the measurement over a copy of the picture: white lines, a label for each side, amber pins. [rawPins] place the
     * pins in the picture; [lengths] are the side lengths already written in the chosen unit (calibrated).
     */
    fun annotate(photo: ArPhoto, rawPins: List<DoubleArray>, lengths: List<String>, closed: Boolean, total: String, crop: DoubleArray? = null, bar: Boolean = true): Bitmap {
        val out = photo.bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        val w = out.width.toFloat()
        val unitPx = w / 360f
        val screen = screenOf(photo, rawPins)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; strokeWidth = 3f * unitPx; strokeCap = Paint.Cap.ROUND; setShadowLayer(3f * unitPx, 0f, unitPx, Color.BLACK) }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 15f * unitPx; isFakeBoldText = true; textAlign = Paint.Align.CENTER }
        val back = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC000000.toInt() }
        val dotOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val dotInner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFB300.toInt() }
        fun side(a: DoubleArray?, b: DoubleArray?, label: String?) {
            if (a == null || b == null) return
            c.drawLine(a[0].toFloat(), a[1].toFloat(), b[0].toFloat(), b[1].toFloat(), line)
            if (label != null) {
                val mx = ((a[0] + b[0]) / 2).toFloat(); val my = ((a[1] + b[1]) / 2).toFloat()
                val tw = text.measureText(label)
                c.drawRoundRect(mx - tw / 2 - 6f * unitPx, my - 24f * unitPx, mx + tw / 2 + 6f * unitPx, my - 2f * unitPx, 8f * unitPx, 8f * unitPx, back)
                c.drawText(label, mx, my - 8f * unitPx, text)
            }
        }
        for (i in 1 until screen.size) side(screen[i - 1], screen[i], lengths.getOrNull(i - 1))
        if (closed && screen.size >= 3) side(screen.last(), screen.first(), lengths.getOrNull(screen.size - 1))
        screen.forEach { p -> if (p != null) drawPinMarkNative(c, ArPrefs.pinStyle, p[0].toFloat(), p[1].toFloat(), 7f * unitPx, Color.WHITE, unitPx) }
        return finish(out, crop, bar, total, unitPx)
    }

    /** The crop (picture pixels) and the total bar, shared by every annotated picture. */
    private fun finish(out: Bitmap, crop: DoubleArray?, bar: Boolean, total: String, unitPx: Float): Bitmap {
        val back = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC000000.toInt() }
        // A crop frame (picture pixels) keeps only that part of the picture
        val result = if (crop != null && crop.size == 4) {
            val l = crop[0].toInt().coerceIn(0, out.width - 2)
            val t = crop[1].toInt().coerceIn(0, out.height - 2)
            val r = crop[2].toInt().coerceIn(l + 1, out.width)
            val b = crop[3].toInt().coerceIn(t + 1, out.height)
            Bitmap.createBitmap(out, l, t, r - l, b - t)
        } else out
        if (!bar) return result
        // The total in a bar at the bottom, so it reads even if the pins are out of the picture
        val target = if (result === out) result else result.copy(Bitmap.Config.ARGB_8888, true)
        val tc = Canvas(target)
        val rw = target.width.toFloat()
        val big = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 26f * unitPx; isFakeBoldText = true; textAlign = Paint.Align.CENTER }
        // A narrow crop gets a smaller text so the total still fits
        val fitW = rw * 0.92f
        val tw = big.measureText(total)
        if (tw > fitW) big.textSize = big.textSize * fitW / tw
        val barH = big.textSize * 1.75f
        tc.drawRect(0f, target.height - barH, rw, target.height.toFloat(), back)
        tc.drawText(total, rw / 2f, target.height - barH / 2f + big.textSize * 0.34f, big)
        return target
    }

    /**
     * A copy of [source] with the photo measure drawn on it: the known pair of points (amber) and the target pair (blue) with
     * their labels, the pins in the chosen look, an optional crop and the answer in a bar. [pts] are x, y in picture pixels.
     */
    fun annotateFlat(source: Bitmap, pts: List<FloatArray>, refLabel: String, tgtLabel: String, total: String, crop: DoubleArray?, bar: Boolean = true): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        val unitPx = out.width / 360f
        val amber = 0xFFFFB300.toInt()
        val blue = 0xFF4FC3F7.toInt()
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 3f * unitPx; strokeCap = Paint.Cap.ROUND; setShadowLayer(3f * unitPx, 0f, unitPx, Color.BLACK) }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 15f * unitPx; isFakeBoldText = true; textAlign = Paint.Align.CENTER }
        val back = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC000000.toInt() }
        fun seg(a: FloatArray, b: FloatArray, color: Int, label: String) {
            line.color = color
            c.drawLine(a[0], a[1], b[0], b[1], line)
            if (label.isNotEmpty()) {
                val mx = (a[0] + b[0]) / 2f
                val my = (a[1] + b[1]) / 2f
                text.color = color
                val tw = text.measureText(label)
                c.drawRoundRect(mx - tw / 2 - 6f * unitPx, my - 28f * unitPx, mx + tw / 2 + 6f * unitPx, my - 6f * unitPx, 8f * unitPx, 8f * unitPx, back)
                c.drawText(label, mx, my - 12f * unitPx, text)
            }
        }
        if (pts.size >= 2) seg(pts[0], pts[1], amber, refLabel)
        if (pts.size >= 4) seg(pts[2], pts[3], blue, tgtLabel)
        pts.forEachIndexed { i, p -> drawPinMarkNative(c, ArPrefs.pinStyle, p[0], p[1], 7f * unitPx, if (i < 2) amber else blue, unitPx) }
        return finish(out, crop, bar, total, unitPx)
    }

    /**
     * Saves a picture as a JPEG in Pictures/OneMate (Android 10 and newer, no storage permission needed); on older Android
     * it opens the share sheet instead. Returns true when it was saved.
     */
    @android.annotation.SuppressLint("NewApi")
    fun save(context: Context, bitmap: Bitmap): Boolean {
        val bytes = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }.toByteArray()
        val name = "OneMate_measure_" + System.currentTimeMillis() / 1000 + ".jpg"
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/OneMate")
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                Toast.makeText(context, t("Saved in Pictures/OneMate", "Pictures/OneMate-এ রাখা হয়েছে"), Toast.LENGTH_SHORT).show()
            } else {
                val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = File(dir, name).apply { writeBytes(bytes) }
                val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(send, null))
            }
            true
        } catch (ex: Exception) {
            Toast.makeText(context, t("Could not save the picture.", "ছবি রাখা যায়নি।"), Toast.LENGTH_SHORT).show()
            false
        }
    }
}
