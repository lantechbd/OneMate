package com.lantechbd.onemate.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.lantechbd.onemate.ui.PhotoUtil
import com.lantechbd.onemate.ui.UiSettings
import java.io.File
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** A customer with their entries, for the PDF. */
data class ReportItem(val customer: KhataCustomer, val entries: List<KhataEntry>)

/**
 * Builds PDF files for one or many customers, in two kinds:
 *  - statement: the ledger table with running balance and totals;
 *  - full export ("A to Z"): the statement plus phone numbers, photo, where and when everything was added or
 *    edited, notes in full and the history details of each entry.
 * Many customers go into one PDF (one section each) followed by a summary page. The file can be shared or saved.
 */
object KhataReport {
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 40f
    private const val ROW_H = 22f
    private const val BOTTOM = PAGE_H - 70f

    private val money = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))

    fun create(
        context: Context, items: List<ReportItem>, full: Boolean, bangla: Boolean,
        shop: KhataShop.Info? = null, from: Long = 0L, to: Long = 0L,
    ): File {
        val locale = if (bangla) Locale("bn", "BD") else Locale.getDefault()
        val dateFmt = SimpleDateFormat("d MMM yyyy", locale)
        val dateTimeFmt = SimpleDateFormat("d MMM yyyy, h:mm a", locale)
        fun tr(en: String, bn: String) = if (bangla) bn else en
        val cur = UiSettings.currency

        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(17, 17, 17); textSize = 11f }
        val bold = Paint(ink).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val muted = Paint(ink).apply { color = Color.rgb(110, 110, 110); textSize = 10f }
        val small = Paint(muted).apply { textSize = 9f }
        val red = Paint(bold).apply { color = Color.rgb(192, 57, 43) }
        val green = Paint(bold).apply { color = Color.rgb(30, 142, 78) }
        val rule = Paint().apply { color = Color.rgb(225, 225, 225); strokeWidth = 1f }

        val xDate = MARGIN
        val xText = MARGIN + 84f
        val xGave = 360f
        val xGot = 440f
        val xBal = PAGE_W - MARGIN

        val doc = PdfDocument()
        var pageNo = 0
        var page: PdfDocument.Page? = null
        var y = 0f

        fun closePage() {
            page?.let {
                it.canvas.drawText("OneMate", MARGIN, PAGE_H - 24f, muted)
                val n = tr("Page ", "পৃষ্ঠা ") + pageNo
                it.canvas.drawText(n, PAGE_W - MARGIN - muted.measureText(n), PAGE_H - 24f, muted)
                doc.finishPage(it)
            }
            page = null
        }
        fun blank() {
            closePage()
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
            y = MARGIN + 10f
        }
        fun tableHeader() {
            val c = page!!.canvas
            c.drawLine(MARGIN, y, PAGE_W - MARGIN, y, rule)
            y += 16f
            c.drawText(tr("Date", "তারিখ"), xDate, y, muted)
            c.drawText(tr("Details", "বিবরণ"), xText, y, muted)
            c.drawText(tr("Credit", "বাকি"), xGave + 50f - muted.measureText(tr("Credit", "বাকি")), y, muted)
            c.drawText(tr("Paid", "জমা"), xGot + 50f - muted.measureText(tr("Paid", "জমা")), y, muted)
            c.drawText(tr("Balance", "ব্যালেন্স"), xBal - muted.measureText(tr("Balance", "ব্যালেন্স")), y, muted)
            y += 10f
            c.drawLine(MARGIN, y, PAGE_W - MARGIN, y, rule)
            y += 16f
        }
        fun wrap(text: String, paint: Paint, width: Float): List<String> {
            val out = mutableListOf<String>()
            for (para in text.split('\n')) {
                var rest = para
                if (rest.isEmpty()) { out += ""; continue }
                while (rest.isNotEmpty()) {
                    val n = paint.breakText(rest, true, width, null).coerceAtLeast(1)
                    out += rest.substring(0, n)
                    rest = rest.substring(n)
                }
            }
            return out
        }
        fun placeLine(label: String, stamp: String, ms: Long): String? {
            if (stamp.isEmpty() && ms <= 0L) return null
            val where = Geo.placeOf(stamp)
            return label + (if (ms > 0L) dateTimeFmt.format(Date(ms)) else "") + (if (where.isNotEmpty()) "  ·  $where" else "")
        }

        var grandGave = BigDecimal.ZERO
        var grandGot = BigDecimal.ZERO
        val summary = mutableListOf<Triple<String, BigDecimal, Int>>()

        for (item in items) {
            val customer = item.customer
            val everything = item.entries.sortedWith(compareBy<KhataEntry>({ it.date }, { it.createdAt }))
            // A date range keeps the entries inside it; what came before becomes the opening balance
            val opening = if (from > 0L) everything.filter { it.date < from }.fold(BigDecimal.ZERO) { a, e -> a + e.signed } else BigDecimal.ZERO
            val sorted = everything.filter { (from <= 0L || it.date >= from) && (to <= 0L || it.date <= to) }
            blank()
            var c = page!!.canvas
            c.drawText(if (full) tr("Customer details (full)", "কাস্টমারের সম্পূর্ণ তথ্য") else tr("Account statement", "হিসাবের বিবরণ"), MARGIN, y + 8f, Paint(bold).apply { textSize = 20f })
            val asOf = tr("As of ", "তারিখ: ") + dateFmt.format(Date())
            c.drawText(asOf, PAGE_W - MARGIN - muted.measureText(asOf), y + 6f, muted)
            y += 34f
            // Shop header and the chosen date range
            if (shop != null && !shop.isBlank) {
                if (shop.name.isNotBlank()) { c.drawText(shop.name, MARGIN, y, Paint(bold).apply { textSize = 13f }); y += 15f }
                val contact = listOf(shop.phone, shop.address).filter { it.isNotBlank() }.joinToString("  ·  ")
                if (contact.isNotBlank()) wrap(contact, muted, PAGE_W - 2 * MARGIN).forEach { l -> c.drawText(l, MARGIN, y, muted); y += 12f }
                y += 6f
            }
            if (from > 0L || to > 0L) {
                val a = if (from > 0L) dateFmt.format(Date(from)) else tr("start", "শুরু")
                val b = if (to > 0L) dateFmt.format(Date(to)) else tr("today", "আজ")
                c.drawText(tr("Period: ", "সময়কাল: ") + a + " – " + b, MARGIN, y, muted)
                y += 16f
            }

            // Customer block: photo (full export only), name, phone numbers
            val photo: Bitmap? = if (full && customer.photo.isNotEmpty()) PhotoUtil.decode(customer.photo) else null
            if (photo != null) {
                c.drawBitmap(Bitmap.createScaledBitmap(photo, 56, 56, true), MARGIN, y - 4f, null)
            }
            val textX = if (photo != null) MARGIN + 68f else MARGIN
            c.drawText(customer.name, textX, y + 12f, Paint(bold).apply { textSize = 15f })
            var lineY = y + 30f
            if (customer.phones.isNotEmpty()) {
                c.drawText(customer.phones.joinToString("   "), textX, lineY, ink)
                lineY += 14f
            }
            if (full) {
                placeLine(tr("Added: ", "যোগ: "), customer.geo, customer.createdAt)?.let {
                    wrap(it, small, PAGE_W - MARGIN - textX).forEach { l -> c.drawText(l, textX, lineY, small); lineY += 11f }
                }
                placeLine(tr("Last edit: ", "শেষ এডিট: "), customer.editGeo, customer.editedAt)?.let {
                    wrap(it, small, PAGE_W - MARGIN - textX).forEach { l -> c.drawText(l, textX, lineY, small); lineY += 11f }
                }
            }
            y = maxOf(lineY, if (photo != null) y + 62f else y) + 8f
            tableHeader()

            var running = opening
            var totalGave = BigDecimal.ZERO
            var totalGot = BigDecimal.ZERO
            if (from > 0L) {
                c = page!!.canvas
                c.drawText(tr("Balance brought forward", "পূর্বের জের"), xText, y, muted)
                val ob = money.format(opening)
                c.drawText(ob, xBal - ink.measureText(ob), y, ink)
                y += ROW_H
            }
            for (e in sorted) {
                val amount = e.amount.toBigDecimalOrNull() ?: BigDecimal.ZERO
                running += e.signed
                if (e.gave) totalGave += amount else totalGot += amount
                val details = buildString {
                    if (e.item.isNotBlank()) {
                        append(e.item)
                        if (e.qty.isNotBlank()) append(" ").append(e.qty)
                        if (e.rate.isNotBlank()) append(" × ").append(e.rate)
                    }
                    if (e.note.isNotBlank() && !full) { if (isNotEmpty()) append(" · "); append(e.note) }
                    if (isEmpty() && (!full || e.note.isBlank())) append(if (e.gave) tr("Credit given", "বাকি দেওয়া") else tr("Payment received", "টাকা পাওয়া"))
                }
                // Extra lines of the full export: note, history details, place stamps
                val extra = mutableListOf<String>()
                if (full) {
                    if (e.note.isNotBlank()) extra += wrap(tr("Note: ", "নোট: ") + e.note, small, PAGE_W - MARGIN - xText)
                    if (e.detail.isNotBlank()) {
                        extra += tr("How this amount was made:", "এই টাকা যেভাবে হয়েছে:")
                        e.detail.split('\n').filter { it.isNotBlank() }.forEach { line ->
                            val p = line.split('\t')
                            val text = if (p.size >= 3) "${p[0]}   ${p[1]} = ${p[2]}" else line
                            extra += wrap("   $text", small, PAGE_W - MARGIN - xText)
                        }
                    }
                    placeLine(tr("Added: ", "যোগ: "), e.geo, e.createdAt)?.let { extra += wrap(it, small, PAGE_W - MARGIN - xText) }
                    placeLine(tr("Edited: ", "এডিট: "), e.editGeo, e.editedAt)?.let { extra += wrap(it, small, PAGE_W - MARGIN - xText) }
                    if (e.dueDate > 0L) extra += tr("Return date: ", "ফেরতের তারিখ: ") + dateFmt.format(Date(e.dueDate))
                    KhataInsights.historyRows(e.history).forEach { h ->
                        val kind = if (h.gave) tr("credit", "বাকি") else tr("payment", "জমা")
                        extra += wrap(tr("Earlier version (", "আগের রূপ (") + dateTimeFmt.format(Date(h.at)) + "): " + kind + " " + h.amount + (if (h.item.isNotBlank()) ", " + h.item else ""), small, PAGE_W - MARGIN - xText)
                    }
                } else if (e.dueDate > 0L) {
                    extra += tr("Return date: ", "ফেরতের তারিখ: ") + dateFmt.format(Date(e.dueDate))
                }
                val need = ROW_H + extra.size * 11f
                if (y + need > BOTTOM) { blank(); tableHeader() }
                c = page!!.canvas
                c.drawText(dateFmt.format(Date(e.date)), xDate, y, ink)
                val fit = ink.breakText(details, true, xGave - xText - 8f, null)
                c.drawText(details.substring(0, fit), xText, y, ink)
                val a = money.format(amount)
                if (e.gave) c.drawText(a, xGave + 50f - red.measureText(a), y, red)
                else c.drawText(a, xGot + 50f - green.measureText(a), y, green)
                val b = money.format(running)
                c.drawText(b, xBal - ink.measureText(b), y, ink)
                y += 12f
                extra.forEach { c.drawText(it, xText, y, small); y += 11f }
                y -= 6f
                c.drawLine(MARGIN, y, PAGE_W - MARGIN, y, rule)
                y += ROW_H - 6f
            }

            if (y > BOTTOM - 80f) blank()
            c = page!!.canvas
            y += 14f
            c.drawText(tr("Total credit given", "মোট বাকি দেওয়া") + ":  " + money.format(totalGave), MARGIN, y, red); y += 20f
            c.drawText(tr("Total received", "মোট জমা") + ":  " + money.format(totalGot), MARGIN, y, green); y += 26f
            val net = running
            val label = when {
                net.signum() > 0 -> tr("You will get", "আপনি পাবেন")
                net.signum() < 0 -> tr("You will give", "আপনি দেবেন")
                else -> tr("Settled", "হিসাব মেটানো")
            }
            c.drawRoundRect(MARGIN, y - 18f, PAGE_W - MARGIN, y + 24f, 10f, 10f, Paint().apply { color = Color.rgb(244, 244, 242) })
            c.drawText(label, MARGIN + 14f, y + 8f, Paint(bold).apply { textSize = 13f })
            val netText = cur + " " + money.format(net.abs())
            val netPaint = Paint(if (net.signum() < 0) red else green).apply { textSize = 16f }
            c.drawText(netText, PAGE_W - MARGIN - 14f - netPaint.measureText(netText), y + 9f, netPaint)

            grandGave += totalGave
            grandGot += totalGot
            summary += Triple(customer.name, net, sorted.size)
        }

        // Several customers: one summary page at the end
        if (items.size > 1) {
            blank()
            var c = page!!.canvas
            c.drawText(tr("Summary of customers", "কাস্টমারদের সারসংক্ষেপ"), MARGIN, y + 8f, Paint(bold).apply { textSize = 20f })
            y += 40f
            c.drawLine(MARGIN, y, PAGE_W - MARGIN, y, rule); y += 16f
            c.drawText(tr("Customer", "কাস্টমার"), MARGIN, y, muted)
            val h = tr("Balance", "ব্যালেন্স")
            c.drawText(h, PAGE_W - MARGIN - muted.measureText(h), y, muted)
            y += 12f
            for ((name, net, count) in summary) {
                if (y > BOTTOM) { blank(); c = page!! .canvas }
                c = page!!.canvas
                val txt = name + "  (" + count + ")"
                c.drawText(txt.take(48), MARGIN, y + 6f, ink)
                val v = (if (net.signum() >= 0) tr("get ", "পাবো ") else tr("give ", "দেবো ")) + cur + " " + money.format(net.abs())
                val p = if (net.signum() >= 0) green else red
                c.drawText(v, PAGE_W - MARGIN - p.measureText(v), y + 6f, p)
                y += 8f
                c.drawLine(MARGIN, y, PAGE_W - MARGIN, y, rule)
                y += ROW_H - 8f
            }
            y += 12f
            c = page!!.canvas
            c.drawText(tr("Total credit given", "মোট বাকি দেওয়া") + ":  " + money.format(grandGave), MARGIN, y, red); y += 18f
            c.drawText(tr("Total received", "মোট জমা") + ":  " + money.format(grandGot), MARGIN, y, green)
        }

        closePage()
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        // Old reports are removed so the cache does not grow.
        dir.listFiles()?.forEach { it.delete() }
        val base = if (items.size == 1) items[0].customer.name.filter { it.isLetterOrDigit() }.ifEmpty { "khata" }.take(24) else "${items.size}-customers"
        val file = File(dir, "khata-" + (if (full) "full-" else "") + base + ".pdf")
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun share(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, title))
    }

    /** Copies [file] to the place the person chose in the system "save as" screen. */
    fun save(context: Context, file: File, target: Uri): Boolean = try {
        context.contentResolver.openOutputStream(target)?.use { out -> file.inputStream().use { it.copyTo(out) } } != null
    } catch (ex: Exception) {
        false
    }

    /**
     * The ledger as one table for Excel / Word / CSV / SVG / images: one row per entry with the running balance of its
     * customer. The "full" kind adds phone numbers, where and when it was added or edited, and the history details.
     */
    fun table(items: List<ReportItem>, full: Boolean, bangla: Boolean, from: Long = 0L, to: Long = 0L): ExportTable {
        fun tr(en: String, bn: String) = if (bangla) bn else en
        val locale = if (bangla) Locale("bn", "BD") else Locale.getDefault()
        val day = SimpleDateFormat("yyyy-MM-dd", locale)
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", locale)
        val headers = mutableListOf(tr("Customer", "কাস্টমার"), tr("Date", "তারিখ"), tr("Type", "ধরন"), tr("Item", "বিবরণ"), tr("Qty", "পরিমাণ"), tr("Rate", "দর"), tr("Gave", "দিয়েছি"), tr("Got", "পেয়েছি"), tr("Balance", "ব্যালেন্স"), tr("Note", "নোট"))
        if (full) headers += listOf(tr("Phone", "ফোন"), tr("Added", "যোগ"), tr("Edited", "এডিট"), tr("History details", "হিস্টোরির তথ্য"))
        val rows = ArrayList<List<String>>()
        for (it in items) {
            // Entries before the start of a date range only make the opening balance
            var bal = if (from > 0L) it.entries.filter { x -> x.date < from }.fold(BigDecimal.ZERO) { a, x -> a + x.signed } else BigDecimal.ZERO
            val inRange = it.entries.filter { x -> (from <= 0L || x.date >= from) && (to <= 0L || x.date <= to) }
            for (e in inRange.sortedWith(compareBy({ x -> x.date }, { x -> x.createdAt }))) {
                bal += e.signed
                val r = mutableListOf(
                    it.customer.name, day.format(Date(e.date)), if (e.gave) tr("Gave", "দিয়েছি") else tr("Got", "পেয়েছি"),
                    e.item, e.qty, e.rate,
                    if (e.gave) e.amount else "", if (e.gave) "" else e.amount,
                    bal.stripTrailingZeros().toPlainString(), e.note,
                )
                if (full) {
                    val place = Geo.placeOf(e.geo)
                    val edit = if (e.editedAt > 0L) stamp.format(Date(e.editedAt)) + Geo.placeOf(e.editGeo).let { p -> if (p.isNotBlank()) " · $p" else "" } else ""
                    r += listOf(
                        it.customer.phones.joinToString(", "),
                        stamp.format(Date(e.createdAt)) + if (place.isNotBlank()) " · $place" else "",
                        edit,
                        e.detail.lines().filter { l -> l.isNotBlank() }.joinToString("\n") { l -> l.replace('\t', ' ') },
                    )
                }
                rows.add(r)
            }
        }
        return ExportTable(tr("OneMate khata", "OneMate খাতা"), headers, rows)
    }
}
