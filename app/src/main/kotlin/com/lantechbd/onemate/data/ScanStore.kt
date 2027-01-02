package com.lantechbd.onemate.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.PageClean
import com.lantechbd.onemate.engine.PagePdf
import com.lantechbd.onemate.engine.PdfPicture
import com.lantechbd.onemate.engine.SavedCells
import com.lantechbd.onemate.engine.SavedRow
import java.io.ByteArrayOutputStream
import java.io.File

/** One page of a scan: the number of its picture and how often it was turned to the right. */
class ScanPage(val file: Long, val turn: Int = 0)

/**
 * One scan. [kind] 0 papers, 1 sums, 3 text, 4 a receipt, 5 a copy of an ID card; 2 are codes, which stand in [CodeStore]. [colour] is a
 * mode of [PageClean], [size] 0 large, 1 medium, 2 small. [info] holds what belongs to one kind only (the shop of a receipt and so on).
 */
class ScanItem(
    val id: Long, val at: Long, val kind: Int, val name: String = "", val text: String = "", val pages: List<ScanPage> = emptyList(), val colour: Int = PageClean.BRIGHT, val size: Int = 1, val locked: Boolean = false, val info: Map<String, String> = emptyMap(),
) {
    fun copy(at: Long = this.at, name: String = this.name, text: String = this.text, pages: List<ScanPage> = this.pages, colour: Int = this.colour, size: Int = this.size, locked: Boolean = this.locked, info: Map<String, String> = this.info) = ScanItem(id, at, kind, name, text, pages, colour, size, locked, info)
    operator fun get(k: String): String = info[k].orEmpty()
}

/** v0.1.455 (sample E4): a scan that was deleted. It waits [ScanStore.BIN_DAYS] days with its pictures; [gone] is when it was deleted. */
class GoneScan(val item: ScanItem, val gone: Long)

/** v0.1.454 (samples L1 to L9): everything that was scanned. It stays on this phone, in the folder of the app. */
object ScanStore {
    const val PAPER = 0
    const val SUM = 1
    const val CODE = 2
    const val TEXT = 3
    const val RECEIPT = 4
    const val CARD = 5
    private const val PREFS = "onemate_scans"
    /** So many days a deleted scan or code can be brought back. */
    const val BIN_DAYS = 30
    private const val DAY_MS = 86_400_000L
    /** The longest side of a page and the quality of its picture: for printing, for WhatsApp and mail, for forms on the web. */
    val SIZES: List<Pair<Int, Int>> = listOf(3300 to 88, 2000 to 74, 1300 to 52)

    /** Newest first. */
    var items by mutableStateOf<List<ScanItem>>(emptyList())
        private set
    /** v0.1.455: what was deleted in the last days, the newest first. */
    var bin by mutableStateOf<List<GoneScan>>(emptyList())
        private set
    var mode by mutableStateOf(0)
        private set
    var grid by mutableStateOf(false)
        private set
    /** 0 newest first, 1 oldest first, 2 by name, 3 largest first. */
    var sort by mutableStateOf(0)
        private set
    /** The reader for text: 0 Bangla, 1 English, 2 both. */
    var lang by mutableStateOf(0)
        private set

    private var loaded = false
    private var lastId = 0L
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun dir(context: Context) = File(context.filesDir, "scans").apply { mkdirs() }
    fun newId(): Long { lastId = maxOf(lastId + 1L, System.currentTimeMillis()); return lastId }
    fun item(id: Long): ScanItem? = items.firstOrNull { it.id == id }
    fun file(context: Context, id: Long): File = File(dir(context), "p$id.jpg")

    fun ensure(context: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(context)
        mode = p.getInt("mode", 0).coerceIn(0, 5)
        grid = p.getBoolean("grid", false)
        sort = p.getInt("sort", 0)
        lang = p.getInt("lang", 0).coerceIn(0, 2)
        items = try { File(dir(context), "list.txt").let { f -> if (f.exists()) f.readText().split('\n').filter { it.isNotEmpty() }.map { read(SavedCells(it)) } else emptyList() } } catch (ex: java.io.IOException) { emptyList() }
        bin = try { File(dir(context), "bin.txt").let { f -> if (f.exists()) f.readText().split('\n').filter { it.isNotEmpty() }.map { l -> SavedCells(l).let { GoneScan(read(SavedCells(it.text(1))), it.long(0)) } } else emptyList() } } catch (ex: java.io.IOException) { emptyList() }
        lastId = (items + bin.map { it.item }).flatMap { i -> i.pages.map { it.file } + i.id }.maxOrNull() ?: 0L
        // What has waited long enough goes away for good
        val late = System.currentTimeMillis() - BIN_DAYS * DAY_MS
        val old = bin.filter { it.gone < late }
        if (old.isNotEmpty()) wipe(context, old.mapTo(HashSet()) { it.item.id })
    }

    /** The days a deleted thing still has. */
    fun daysLeft(gone: Long, now: Long = System.currentTimeMillis()): Int = (BIN_DAYS - ((now - gone).coerceAtLeast(0L) / DAY_MS).toInt()).coerceIn(1, BIN_DAYS)

    private fun read(c: SavedCells) = ScanItem(
        c.long(0), c.long(1), c.int(2), c.text(3), c.text(4), c.text(5).split(' ').filter { ':' in it }.mapNotNull { x -> x.substringBefore(':').toLongOrNull()?.let { ScanPage(it, x.substringAfter(':').toIntOrNull() ?: 0) } }, c.int(6, PageClean.BRIGHT), c.int(7, 1), c.on(8),
        c.text(9).split('\n').filter { it.isNotEmpty() }.map { SavedCells(it) }.associate { it.text(0) to it.text(1) },
    )
    private fun row(i: ScanItem) = SavedRow.row(i.id, i.at, i.kind, i.name, i.text, i.pages.joinToString(" ") { "${it.file}:${it.turn}" }, i.colour, i.size, i.locked, i.info.entries.filter { it.value.isNotEmpty() }.joinToString("\n") { SavedRow.row(it.key, it.value) })

    /** The new file is complete before it takes the place of the old one. */
    private fun keep(context: Context) = write(context, "list", items.joinToString("\n") { row(it) })
    private fun keepBin(context: Context) = write(context, "bin", bin.joinToString("\n") { SavedRow.row(it.gone, row(it.item)) })
    private fun write(context: Context, name: String, text: String) {
        try {
            val f = File(dir(context), "$name.txt")
            val fresh = File(dir(context), "$name.new")
            fresh.writeText(text)
            if (!fresh.renameTo(f)) { f.delete(); fresh.renameTo(f) }
        } catch (ex: java.io.IOException) { ProblemLog.add(context, "Scan", "Save: $ex") }
    }

    fun put(context: Context, i: ScanItem) { ensure(context); items = if (items.any { it.id == i.id }) items.map { if (it.id == i.id) i else it } else listOf(i) + items; keep(context) }
    /** Deletes scans: they go to [bin] with their pictures. The bin is written first, so nothing is lost when the app is closed in between. */
    fun remove(context: Context, ids: Set<Long>) {
        ensure(context)
        val now = System.currentTimeMillis()
        val gone = items.filter { it.id in ids }
        if (gone.isEmpty()) return
        bin = gone.map { GoneScan(it, now) } + bin
        keepBin(context)
        items = items.filter { it.id !in ids }
        keep(context)
    }
    fun remove(context: Context, id: Long) = remove(context, setOf(id))

    /** Brings deleted scans back to where they were. */
    fun bring(context: Context, ids: Set<Long>) {
        val back = bin.filter { it.item.id in ids }
        if (back.isEmpty()) return
        items = (back.map { it.item }.filter { b -> items.none { it.id == b.id } } + items).sortedByDescending { it.at }
        keep(context)
        bin = bin.filter { it.item.id !in ids }
        keepBin(context)
    }

    /** Takes scans out of the bin for good, with their pictures. */
    fun wipe(context: Context, ids: Set<Long>) {
        val gone = bin.filter { it.item.id in ids }
        if (gone.isEmpty()) return
        bin = bin.filter { it.item.id !in ids }
        keepBin(context)
        gone.forEach { g -> g.item.pages.forEach { dropPicture(context, it.file) } }
    }

    /** The picture of a page goes away when no scan uses it any more, also none that waits in the bin. */
    fun dropPicture(context: Context, file: Long) { if (items.none { i -> i.pages.any { it.file == file } } && bin.none { g -> g.item.pages.any { it.file == file } }) file(context, file).delete() }

    fun choose(context: Context, m: Int) { mode = m; prefs(context).edit().putInt("mode", m).apply() }
    fun look(context: Context, grid: Boolean = this.grid, sort: Int = this.sort) { this.grid = grid; this.sort = sort; prefs(context).edit().putBoolean("grid", grid).putInt("sort", sort).apply() }
    fun speak(context: Context, lang: Int) { this.lang = lang; prefs(context).edit().putInt("lang", lang).apply() }

    fun bytes(context: Context, i: ScanItem): Long = i.pages.sumOf { file(context, it.file).length() }
    fun used(context: Context): Long = dir(context).listFiles()?.sumOf { it.length() } ?: 0L

    // ---- pictures ----

    /** Keeps a picture for a page; it is made smaller when it is larger than a page needs. */
    fun keepPicture(context: Context, b: Bitmap): Long {
        val long = maxOf(b.width, b.height)
        val k = minOf(1f, 3300f / long)
        val s = if (k < 1f) Bitmap.createScaledBitmap(b, Math.round(b.width * k), Math.round(b.height * k), true) else b
        val id = newId()
        file(context, id).outputStream().use { s.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        return id
    }

    /** The picture of a page as it was kept, not larger than about [long] on its longest side, turned upright. */
    fun picture(context: Context, p: ScanPage, long: Int): Bitmap? = try {
        val f = file(context, p.file)
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        var sample = 1
        while (maxOf(o.outWidth, o.outHeight) / (sample * 2) >= long) sample *= 2
        val b = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 })
        if (b == null) null else {
            val k = minOf(1f, long.toFloat() / maxOf(b.width, b.height))
            if (k == 1f && p.turn % 4 == 0) b else Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postScale(k, k); postRotate(90f * (p.turn % 4)) }, true)
        }
    } catch (ex: Exception) { null } catch (ex: OutOfMemoryError) { null }

    /** The same with its colours set. */
    fun page(context: Context, p: ScanPage, colour: Int, long: Int): Bitmap? {
        val b = picture(context, p, long) ?: return null
        if (colour == PageClean.ORIGINAL) return b
        val out = if (b.isMutable && b.config == Bitmap.Config.ARGB_8888) b else b.copy(Bitmap.Config.ARGB_8888, true)
        val px = IntArray(out.width * out.height)
        out.getPixels(px, 0, out.width, 0, 0, out.width, out.height)
        PageClean.clean(px, out.width, out.height, colour)
        out.setPixels(px, 0, out.width, 0, 0, out.width, out.height)
        return out
    }

    fun jpeg(b: Bitmap, quality: Int): ByteArray = ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()

    /** All pages as a PDF of A4 pages; a page that lies on its side gets a page that lies on its side. */
    fun pdf(context: Context, i: ScanItem, size: Int = i.size): ByteArray {
        if (i.kind == CARD) return card(context, i, size)
        val (long, quality) = SIZES[size.coerceIn(0, 2)]
        val pages = i.pages.mapNotNull { p ->
            val b = page(context, p, i.colour, long) ?: return@mapNotNull null
            val flat = b.width > b.height
            val w = if (flat) 842.0 else 595.0
            val h = if (flat) 595.0 else 842.0
            val ratio = b.width.toDouble() / b.height
            // A page that is nearly A4 fills it; others stand in the middle
            val near = Math.abs(ratio / (w / h) - 1) < 0.06
            val k = minOf(w / b.width, h / b.height)
            val dw = if (near) w else b.width * k
            val dh = if (near) h else b.height * k
            PdfPicture(jpeg(b, quality), b.width, b.height, w, h, (w - dw) / 2, (h - dh) / 2, dw, dh).also { b.recycle() }
        }
        return PagePdf.write(pages, i.name)
    }

    // ---- both sides of an ID card on one page (L7) ----

    /** The A4 page with both sides in their real size (85.6 x 54 mm) and the words over them; [long] is its height in dots. */
    fun cardPage(context: Context, i: ScanItem, long: Int): Bitmap {
        val k = long / 297f
        val out = Bitmap.createBitmap(Math.round(210 * k), long, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(-1)
        val w = 85.6f * k
        val left = (out.width - w) / 2
        val tops = listOf(38.6f, 150f)
        i.pages.take(2).forEachIndexed { n, p ->
            val b = page(context, p, i.colour, 1400) ?: return@forEachIndexed
            val h = minOf(w * b.height / b.width, 100f * k)
            val dw = h * b.width / b.height
            val box = RectF(left + (w - dw) / 2, tops[n] * k, left + (w + dw) / 2, tops[n] * k + h)
            val r = 3.2f * k
            c.save()
            c.clipPath(Path().apply { addRoundRect(box, r, r, Path.Direction.CW) })
            c.drawBitmap(b, null, box, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            c.restore()
            c.drawRoundRect(box, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = 0xFFC6CEDA.toInt(); strokeWidth = 0.3f * k })
            b.recycle()
        }
        if (i["mark"] != "0" && i["words"].isNotBlank()) words(c, i["words"], out.width.toFloat(), out.height.toFloat(), k)
        return out
    }

    /** The purpose of the copy, slanting over the whole page again and again. */
    fun words(c: Canvas, text: String, w: Float, h: Float, k: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x6B2F6FDB; textSize = 11.2f * k; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val step = 38f * k
        val long = p.measureText(text) + 16f * k
        c.save()
        c.rotate(-28f, w / 2, h / 2)
        var y = -h * 0.35f
        var odd = false
        while (y < h * 1.4f) { var x = -w * 0.7f - if (odd) long / 2 else 0f; while (x < w * 1.7f) { c.drawText(text, x, y, p); x += long }; y += step; odd = !odd }
        c.restore()
    }

    private fun card(context: Context, i: ScanItem, size: Int): ByteArray {
        val (long, quality) = listOf(3508 to 90, 2339 to 82, 1654 to 70)[size.coerceIn(0, 2)]
        val b = cardPage(context, i, long)
        return PagePdf.write(listOf(PdfPicture(jpeg(b, quality), b.width, b.height, 595.0, 842.0)), i.name).also { b.recycle() }
    }
}
