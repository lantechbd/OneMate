package com.lantechbd.onemate.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.lantechbd.onemate.engine.PageClean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * v0.1.454 (samples L3, L5, L6): reads the words of a picture on the phone itself. English and digits come from ML Kit, Bangla from
 * [BanglaReader] with its own small file of Bangla inside the app. No picture leaves the phone.
 */
object TextRead {
    /** One word; [sure] is false when the reader had doubts. [box] is left, top, right, bottom in the picture. */
    class Word(val text: String, val sure: Boolean, val box: IntArray)
    class Line(val words: List<Word>) {
        val text: String get() = words.joinToString(" ") { it.text }
        val box: IntArray get() = intArrayOf(words.minOf { it.box[0] }, words.minOf { it.box[1] }, words.maxOf { it.box[2] }, words.maxOf { it.box[3] })
    }

    /** A running text with the places of the doubtful words in it. */
    class Text(val text: String, val doubts: List<IntRange>)

    const val BANGLA = 0
    const val ENGLISH = 1
    const val BOTH = 2

    /** The lines of a picture from top to bottom; null when the reader could not work. */
    suspend fun lines(context: Context, picture: Bitmap, lang: Int): List<Line>? = withContext(Dispatchers.Default) {
        try {
            if (lang == ENGLISH) return@withContext latin(picture)
            val page = ready(picture)
            val bangla = BanglaReader.lines(context, page)
            if (lang == BANGLA) return@withContext bangla ?: latin(picture)
            join(bangla, latin(page))
        } catch (ex: CancellationException) { throw ex } catch (ex: Exception) { ProblemLog.add(context, "Reader", ex.toString()); null } catch (ex: OutOfMemoryError) { null }
    }

    /** ML Kit: Latin letters, digits and signs. */
    suspend fun latin(picture: Bitmap): List<Line>? = try {
        val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val found = client.process(InputImage.fromBitmap(picture, 0)).await()
        client.close()
        found.textBlocks.flatMap { it.lines }.mapNotNull { l ->
            val w = l.elements.mapNotNull { e -> e.boundingBox?.let { b -> Word(e.text, e.confidence == 0f || e.confidence >= 0.55f, intArrayOf(b.left, b.top, b.right, b.bottom)) } }
            if (w.isEmpty()) null else Line(w)
        }.let { rows(it) }
    } catch (ex: CancellationException) { throw ex } catch (ex: Exception) { null }

    /** Pieces that stand side by side (the name of a thing and its price) become one line. */
    private fun rows(l: List<Line>): List<Line> {
        val out = ArrayList<Line>()
        l.sortedBy { it.box[1] + it.box[3] }.forEach { x ->
            val b = x.box
            val last = out.lastOrNull()
            val lb = last?.box
            val high = b[3] - b[1]
            if (last != null && lb != null && minOf(b[3], lb[3]) - maxOf(b[1], lb[1]) > 0.6 * minOf(high, lb[3] - lb[1]) && (b[0] >= lb[2] - high / 2 || b[2] <= lb[0] + high / 2)) out[out.size - 1] = Line((last.words + x.words).sortedBy { it.box[0] })
            else out.add(x)
        }
        return out
    }

    /** Even light, dark letters of a good size, lines that lie straight. */
    private fun ready(src: Bitmap): Bitmap {
        val long = maxOf(src.width, src.height)
        val k = if (long > 2600) 2600f / long else if (long < 1500) minOf(2f, 1500f / long) else 1f
        val w = Math.round(src.width * k)
        val h = Math.round(src.height * k)
        val b = if (k == 1f && src.config == Bitmap.Config.ARGB_8888) src.copy(Bitmap.Config.ARGB_8888, true) else Bitmap.createScaledBitmap(src, w, h, true).copy(Bitmap.Config.ARGB_8888, true)
        val px = IntArray(w * h)
        b.getPixels(px, 0, w, 0, 0, w, h)
        PageClean.clean(px, w, h, PageClean.READ)
        b.setPixels(px, 0, w, 0, 0, w, h)
        val lean = PageClean.lean(px, w, h)
        if (Math.abs(lean) < 0.3) return b
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(out).apply { drawColor(-1); drawBitmap(b, Matrix().apply { setRotate(-lean.toFloat(), w / 2f, h / 2f) }, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)) }
        b.recycle()
        return out
    }

    private fun isBangla(c: Char) = c in 'ঀ'..'৿'
    private fun over(a: IntArray, b: IntArray, i: Int): Int = minOf(a[i + 2], b[i + 2]) - maxOf(a[i], b[i])

    /** Bangla lines keep their Bangla words; what is Latin in them, and lines without Bangla, come from the other reader. */
    private fun join(bn: List<Line>?, en: List<Line>?): List<Line>? {
        if (bn == null) return en
        if (en == null) return bn
        val used = HashSet<Word>()
        val latin = en.flatMap { it.words }.filter { w -> w.text.count { it in 'A'..'Z' || it in 'a'..'z' } >= 2 || w.text.any { it.isDigit() } }
        val out = bn.mapNotNull { l ->
            val letters = l.words.sumOf { w -> w.text.count { it.isLetter() } }
            val own = l.words.sumOf { w -> w.text.count { isBangla(it) && it.isLetter() } }
            val beside = latin.filter { w -> l.words.any { b -> over(w.box, b.box, 1) > 0.5 * (w.box[3] - w.box[1]) } }
            // A whole line of Latin words or plain digits
            if (own * 2 < letters || letters == 0) { if (beside.isNotEmpty()) { used.addAll(beside); return@mapNotNull Line(beside.sortedBy { it.box[0] }) } else return@mapNotNull l }
            val words = ArrayList<Word>()
            l.words.forEach { b ->
                val better = if (b.text.any { isBangla(it) } && b.sure) null else beside.filter { w -> w !in used && over(w.box, b.box, 0) > 0.5 * (w.box[2] - w.box[0]) && w.text.count { it in 'A'..'Z' || it in 'a'..'z' } >= 2 }.takeIf { it.isNotEmpty() }
                if (better != null) { used.addAll(better); words.addAll(better) } else if (words.lastOrNull() !== b) words.add(b)
            }
            used.addAll(beside)
            Line(words)
        }
        val rest = en.filter { l -> l.words.none { it in used } && l.words.any { it in latin } && out.none { o -> over(l.box, o.box, 1) > 0.4 * (l.box[3] - l.box[1]) } }
        return (out + rest).sortedBy { it.box[1] }
    }

    /** The lines as one running text: a line that reaches the right edge goes on in the next one. */
    fun flow(lines: List<Line>): Text {
        val out = StringBuilder()
        val doubts = ArrayList<IntRange>()
        val right = lines.maxOfOrNull { it.box[2] } ?: 0
        val left = lines.minOfOrNull { it.box[0] } ?: 0
        val edge = right - (right - left) * 0.13
        lines.forEachIndexed { i, l ->
            if (i > 0) {
                val b = lines[i - 1]
                val high = (b.box[3] - b.box[1]).coerceAtLeast(1)
                val far = l.box[1] - b.box[3] > high * 1.1
                // A long line that does not end a sentence, or a full one, is not the end of a paragraph
                val goes = b.box[2] >= edge && !far && l.words.first().text.let { f -> f != "-" && f != "•" && !Regex("^[0-9০-৯]{1,2}[.)।]$").matches(f) }
                out.append(if (goes) " " else "\n")
            }
            l.words.forEachIndexed { k, w -> if (k > 0) out.append(' '); if (!w.sure) doubts.add(out.length until out.length + w.text.length); out.append(w.text) }
        }
        return Text(out.toString(), doubts)
    }
}
