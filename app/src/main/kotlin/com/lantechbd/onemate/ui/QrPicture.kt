package com.lantechbd.onemate.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import com.lantechbd.onemate.engine.QrLogoMask

/** Turns a picture (PNG, JPG or SVG) into the small dot picture that sits in the middle of a QR code: black and white, or in colour. */
internal object QrPicture {
    /** The hex text of the black and white dots (see [QrLogoMask]), or null when the picture could not be read. */
    fun toMask(context: Context, uri: Uri): String? {
        val small = render(context, uri) ?: return null
        val side = QrLogoMask.SIDE
        val dark = BooleanArray(side * side)
        for (y in 0 until side) for (x in 0 until side) {
            val c = small.getPixel(x, y)
            val lum = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
            dark[y * side + x] = lum < 128
        }
        return QrLogoMask.encode(dark)
    }

    /** The hex text of the colour picture (up to 15 colours, see [QrLogoMask.encodeColour]), or null when the picture could not be read. */
    fun toColour(context: Context, uri: Uri): String? {
        val small = render(context, uri) ?: return null
        val side = QrLogoMask.SIDE
        val rgb = IntArray(side * side)
        small.getPixels(rgb, 0, side, 0, 0, side, side)
        return QrLogoMask.encodeColour(rgb)
    }

    /** The picture drawn into a small square bitmap on a white ground (transparent parts count as white), or null when it could not be read. */
    private fun render(context: Context, uri: Uri): Bitmap? {
        return try {
            val side = QrLogoMask.SIDE
            val small = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(small)
            canvas.drawColor(Color.WHITE)
            val type = context.contentResolver.getType(uri).orEmpty().lowercase()
            val name = uri.lastPathSegment.orEmpty().lowercase()
            if (type.contains("svg") || name.endsWith(".svg")) {
                val picture = context.contentResolver.openInputStream(uri)?.use { com.caverock.androidsvg.SVG.getFromInputStream(it).renderToPicture() }
                if (picture == null || picture.width <= 0 || picture.height <= 0) return null
                val k = Math.min(side.toFloat() / picture.width, side.toFloat() / picture.height)
                canvas.save()
                canvas.translate((side - picture.width * k) / 2f, (side - picture.height * k) / 2f)
                canvas.scale(k, k)
                canvas.drawPicture(picture)
                canvas.restore()
            } else {
                // Read a reduced copy first, so a big photo does not fill the memory
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= 512 && bounds.outHeight / (sample * 2) >= 512) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val src = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
                val k = Math.min(side.toFloat() / src.width, side.toFloat() / src.height)
                val w = (src.width * k).toInt().coerceAtLeast(1)
                val h = (src.height * k).toInt().coerceAtLeast(1)
                val left = (side - w) / 2
                val top = (side - h) / 2
                canvas.drawBitmap(src, null, Rect(left, top, left + w, top + h), Paint(Paint.FILTER_BITMAP_FLAG))
            }
            small
        } catch (ex: Exception) {
            null
        }
    }
}
