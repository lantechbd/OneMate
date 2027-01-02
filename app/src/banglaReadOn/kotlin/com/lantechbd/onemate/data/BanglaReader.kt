package com.lantechbd.onemate.data

import android.content.Context
import android.graphics.Bitmap
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * v0.1.454: reads Bangla letters with Tesseract, on the phone and without the internet. This file is left out when onemate.banglaread=false
 * in gradle.properties (its library comes from jitpack.io, see settings.gradle.kts).
 */
internal object BanglaReader {
    /** Is the reader in this build? */
    const val HERE = true
    private const val SURE = 70f
    private val one = Mutex()

    /** The file with the shapes of the Bangla letters is copied out of the app once; the reader can only open real files. */
    private fun folder(context: Context): File {
        val dir = File(context.filesDir, "reader/tessdata").apply { mkdirs() }
        val f = File(dir, "ben.traineddata")
        if (!f.exists() || f.length() < 800_000L) {
            val fresh = File(dir, "ben.new")
            context.assets.open("ben.traineddata").use { from -> fresh.outputStream().use { from.copyTo(it) } }
            f.delete()
            fresh.renameTo(f)
        }
        return dir.parentFile ?: dir
    }

    /** The lines of a picture that was made even and straight; null when the reader could not start. */
    suspend fun lines(context: Context, page: Bitmap): List<TextRead.Line>? = one.withLock {
        // A phone with a rare processor for which the library has no part
        val api = try { TessBaseAPI() } catch (ex: LinkageError) { return@withLock null }
        try {
            if (!api.init(folder(context).absolutePath, "ben")) return@withLock null
            api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
            api.setImage(page)
            api.getUTF8Text()
            val out = ArrayList<TextRead.Line>()
            var now = ArrayList<TextRead.Word>()
            val word = TessBaseAPI.PageIteratorLevel.RIL_WORD
            val at = api.getResultIterator() ?: return@withLock emptyList()
            at.begin()
            do {
                if (at.isAtBeginningOf(TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE) && now.isNotEmpty()) { out.add(TextRead.Line(now)); now = ArrayList() }
                val t = at.getUTF8Text(word)?.trim().orEmpty()
                if (t.any { it.isLetterOrDigit() } || (t.isNotEmpty() && at.confidence(word) >= SURE)) now.add(TextRead.Word(t, at.confidence(word) >= SURE, at.getBoundingBox(word)))
            } while (at.next(word))
            if (now.isNotEmpty()) out.add(TextRead.Line(now))
            at.delete()
            out
        } finally { api.recycle() }
    }
}
