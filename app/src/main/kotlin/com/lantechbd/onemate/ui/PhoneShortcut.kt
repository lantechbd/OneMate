package com.lantechbd.onemate.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.IconCompat
import com.lantechbd.onemate.MainActivity
import com.lantechbd.onemate.R

/**
 * v0.1.455 (samples B2 and B4): a shortcut on the home screen of the phone. Android asks the user itself before it is put there, and only
 * the user can take it away again, on the home screen. No permission is needed.
 */
internal object PhoneShortcut {
    /** The word MainActivity looks for in the intent of a shortcut. */
    const val EXTRA = "openPlace"

    private fun idOf(place: String) = "place_$place"

    /** False where the home screen of the phone does not take shortcuts; the choice is not shown there. */
    fun can(context: Context): Boolean = try { ShortcutManagerCompat.isRequestPinShortcutSupported(context) } catch (e: RuntimeException) { false }

    /** Is there one on the home screen already? */
    fun has(context: Context, place: String): Boolean = try {
        ShortcutManagerCompat.getShortcuts(context, ShortcutManagerCompat.FLAG_MATCH_PINNED).any { it.id == idOf(place) }
    } catch (e: RuntimeException) { false }

    /** Asks Android to put it there; true when the question could be asked. */
    fun ask(context: Context, place: Place, name: String): Boolean = try {
        val open = Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW).putExtra(EXTRA, place.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val info = ShortcutInfoCompat.Builder(context, idOf(place.id)).setShortLabel(name.take(40)).setLongLabel(name.take(60)).setIcon(IconCompat.createWithAdaptiveBitmap(picture(context, place))).setIntent(open).build()
        ShortcutManagerCompat.requestPinShortcut(context, info, null)
    } catch (e: RuntimeException) { false }

    /** Another name for one that is on the home screen. */
    fun rename(context: Context, place: Place, name: String) {
        if (!has(context, place.id)) return
        try {
            val open = Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW).putExtra(EXTRA, place.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            ShortcutManagerCompat.updateShortcuts(context, listOf(ShortcutInfoCompat.Builder(context, idOf(place.id)).setShortLabel(name.take(40)).setLongLabel(name.take(60)).setIcon(IconCompat.createWithAdaptiveBitmap(picture(context, place))).setIntent(open).build()))
        } catch (e: RuntimeException) { }
    }

    /** The colours of the light look; the tile itself is always white. */
    private val INK = intArrayOf(0xFF2F6FDB.toInt(), 0xFF1E8E3E.toInt(), 0xFF7C4DDB.toInt(), 0xFF0E9F8E.toInt(), 0xFFE08600.toInt(), 0xFFD93025.toInt())

    /** The white tile with the icon of the page: 108 dp, of which the launcher shows the middle 72 dp in its own shape. */
    fun picture(context: Context, place: Place): Bitmap {
        val dp = context.resources.displayMetrics.density.coerceIn(1f, 4f)
        val side = (108 * dp).toInt()
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(android.graphics.Color.WHITE)
        val ink = INK[place.ink.coerceIn(0, INK.size - 1)]
        val icon = 37f * dp
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
        if (place.glyph.isNotEmpty()) {
            line.typeface = ResourcesCompat.getFont(context, R.font.inter_semibold)
            line.textSize = icon * (if (place.glyph.length > 1) 0.62f else 0.96f)
            line.textAlign = Paint.Align.CENTER
            val m = line.fontMetrics
            canvas.drawText(place.glyph, side / 2f, side / 2f - (m.ascent + m.descent) / 2f, line)
            return out
        }
        canvas.translate((side - icon) / 2f, (side - icon) / 2f)
        canvas.scale(icon / 24f, icon / 24f)
        val soft = place.soft ?: softOf(place.icon)
        place.icon.forEachIndexed { i, d ->
            val path = PathParser().parsePathString(d).toPath().asAndroidPath()
            if (i in soft) { line.style = Paint.Style.FILL; line.alpha = 43; canvas.drawPath(path, line) }
            line.style = Paint.Style.STROKE
            line.alpha = 255
            line.strokeWidth = 1.8f
            line.strokeCap = Paint.Cap.ROUND
            line.strokeJoin = Paint.Join.ROUND
            canvas.drawPath(path, line)
        }
        return out
    }
}
