package com.lantechbd.onemate.data

import android.content.Context
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.CashBill
import com.lantechbd.onemate.engine.CashBook
import com.lantechbd.onemate.engine.CashCats
import com.lantechbd.onemate.engine.CashCodec
import com.lantechbd.onemate.engine.CashData
import com.lantechbd.onemate.engine.CashEntry
import com.lantechbd.onemate.engine.CashMath
import com.lantechbd.onemate.engine.CashRepeat
import com.lantechbd.onemate.engine.CashSettings
import com.lantechbd.onemate.engine.CashWallet
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.Executors
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * v0.1.453: the cashbook. Everything stays in one file of this app on this phone (files/cashbook/book.json) with the copy before it
 * (book.bak); receipt pictures are small files beside it. Nothing is sent anywhere.
 */
object CashStore {
    /** Deleted entries can be brought back for this many days. */
    const val KEEP_DAYS = 90L
    private const val DAY_MS = 86_400_000L

    var data by mutableStateOf(CashData())
        private set
    private var loaded = false
    private var lastId = 0L

    // One after another, so an older state is never written over a newer one
    private val writer = Executors.newSingleThreadExecutor()

    private fun folder(context: Context) = File(context.filesDir, "cashbook").apply { mkdirs() }
    private fun prefs(context: Context) = context.getSharedPreferences("onemate_cash", Context.MODE_PRIVATE)

    /** True when a book was made on this phone; lets the start of the app skip the file. */
    fun active(context: Context): Boolean = prefs(context).getBoolean("active", false)

    fun newId(): Long { lastId = Math.max(lastId + 1L, System.currentTimeMillis() * 1000L); return lastId }

    fun ensure(context: Context) {
        if (loaded) return
        loaded = true
        val dir = folder(context)
        val main = File(dir, "book.json")
        val before = File(dir, "book.bak")
        fun read(f: File): CashData? = try { if (f.exists()) CashCodec.decode(f.readText()) else null } catch (e: java.io.IOException) { null }
        val newest = read(main)
        val got = newest ?: read(before)
        // A file that cannot be read is put aside, never written over
        if (newest == null && main.exists()) main.renameTo(File(dir, "book-unread-" + System.currentTimeMillis() + ".json"))
        data = (got ?: CashData()).let { if (it.cats.isEmpty()) it.copy(cats = CashCats.first) else it }
        purge(context)
        catchUp(context)
    }

    private fun write(context: Context) {
        val dir = folder(context)
        val now = data
        writer.execute {
            try {
                val part = File(dir, "book.part")
                part.writeText(CashCodec.encode(now))
                val main = File(dir, "book.json")
                if (main.exists()) { File(dir, "book.bak").delete(); main.renameTo(File(dir, "book.bak")) }
                part.renameTo(main)
            } catch (e: java.io.IOException) { ProblemLog.add(context, "cashbook", "save: " + e.message) }
        }
    }

    fun update(context: Context, change: (CashData) -> CashData) {
        ensure(context)
        val next = change(data)
        if (next == data) return
        data = next
        if (next.books.isNotEmpty() && !active(context)) prefs(context).edit().putBoolean("active", true).apply()
        write(context)
        CashAlerts.schedule(context)
    }

    /** Changes the open book. */
    fun updateBook(context: Context, change: (CashBook) -> CashBook) = update(context) { d ->
        val at = d.book?.id ?: return@update d
        d.copy(books = d.books.map { if (it.id == at) change(it) else it })
    }

    fun saveSettings(context: Context, s: CashSettings) = update(context) { it.copy(settings = s) }

    fun open(context: Context, id: Long) = update(context) { it.copy(open = id) }

    fun addBook(context: Context, name: String, kind: Int, wallets: List<CashWallet>): Long {
        val id = newId()
        update(context) { it.copy(books = it.books + CashBook(id, name, kind, wallets), open = id) }
        return id
    }

    /** Writes the entries that repeat and are due by now. */
    fun catchUp(context: Context) {
        val today = LocalDate.now()
        if (data.books.any { b -> b.repeats.any { it.next <= today.toEpochDay() } }) update(context) { d -> d.copy(books = d.books.map { CashMath.writeRepeats(it, today) { newId() } }) }
    }

    /** Takes away what has been in the Recycle Bin for more than [KEEP_DAYS]. */
    private fun purge(context: Context) {
        val limit = System.currentTimeMillis() - KEEP_DAYS * DAY_MS
        val old = data.books.flatMap { it.entries }.filter { it.gone in 1 until limit }
        if (old.isEmpty()) return
        old.filter { it.photo }.forEach { photoFile(context, it.id).delete() }
        update(context) { d -> d.copy(books = d.books.map { b -> b.copy(entries = b.entries.filter { it.gone !in 1 until limit }) }) }
    }

    // ---- entries ---------------------------------------------------------------------------------------------------

    /** Adds or replaces an entry. [every] 0 once, 1 day, 2 week, 3 month, 4 year: how often it is written again from now on. */
    fun saveEntry(context: Context, e: CashEntry, every: Int) = updateBook(context) { b ->
        val day = LocalDate.ofEpochDay(e.day)
        val had = b.repeats.firstOrNull { it.id == e.rep }
        val repId = if (every == 0) 0L else had?.id ?: newId()
        val rest = b.repeats.filter { it.id != e.rep }
        val repeats = if (every == 0) rest else {
            // A repeat that only changed its words keeps its own next day
            val next = if (had != null && had.every == every) had.next else CashMath.following(day, every, day.dayOfMonth).toEpochDay()
            rest + CashRepeat(repId, every, next, had?.takeIf { it.every == every }?.anchor ?: day.dayOfMonth, e.type, e.amount, e.cat, e.wallet, e.to, e.note)
        }
        val saved = e.copy(rep = repId)
        b.copy(entries = b.entries.filter { it.id != e.id } + saved, repeats = repeats)
    }.also { catchUp(context) }

    fun deleteEntry(context: Context, id: Long) = updateBook(context) { b ->
        val e = b.entries.firstOrNull { it.id == id } ?: return@updateBook b
        b.copy(
            entries = b.entries.map { if (it.id == id) it.copy(gone = System.currentTimeMillis()) else it },
            bills = if (e.bill == 0L) b.bills else b.bills.map { x -> if (x.id == e.bill && x.paid[e.billMonth] == id) x.copy(paid = x.paid - e.billMonth) else x },
        )
    }

    fun restoreEntry(context: Context, id: Long) = updateBook(context) { b ->
        val e = b.entries.firstOrNull { it.id == id } ?: return@updateBook b
        b.copy(
            entries = b.entries.map { if (it.id == id) it.copy(gone = 0L) else it },
            bills = if (e.bill == 0L) b.bills else b.bills.map { x -> if (x.id == e.bill && e.billMonth !in x.paid) x.copy(paid = x.paid + (e.billMonth to id)) else x },
        )
    }

    fun removeForever(context: Context, ids: Set<Long>) {
        ids.forEach { photoFile(context, it).delete() }
        updateBook(context) { b -> b.copy(entries = b.entries.filter { it.id !in ids || it.gone == 0L }) }
    }

    /** Writes the entry that pays [bill] for [month] and ticks the month. */
    fun pay(context: Context, bill: CashBill, month: Int, amount: Long, wallet: Long, day: LocalDate) = updateBook(context) { b ->
        val id = newId()
        b.copy(
            entries = b.entries + CashEntry(id, if (bill.income) 1 else 0, amount, bill.cat, wallet, 0L, day.toEpochDay(), bill.name, bill = bill.id, billMonth = month),
            bills = b.bills.map { if (it.id == bill.id) it.copy(paid = it.paid + (month to id)) else it },
        )
    }

    // ---- receipt pictures ------------------------------------------------------------------------------------------

    fun photoFile(context: Context, id: Long) = File(File(folder(context), "photos").apply { mkdirs() }, "$id.jpg")

    /** Keeps a receipt (Base64 JPEG) for an entry, or takes it away when [picture] is empty. */
    fun keepPhoto(context: Context, id: Long, picture: String) {
        try {
            if (picture.isEmpty()) photoFile(context, id).delete() else photoFile(context, id).writeBytes(Base64.decode(picture, Base64.NO_WRAP))
        } catch (e: java.io.IOException) { ProblemLog.add(context, "cashbook", "photo: " + e.message) }
    }

    fun photo(context: Context, id: Long): String = try { photoFile(context, id).let { if (it.exists()) Base64.encodeToString(it.readBytes(), Base64.NO_WRAP) else "" } } catch (e: java.io.IOException) { "" }

    // ---- Khata -----------------------------------------------------------------------------------------------------

    /**
     * The money that moved in Khata, as lines of this book: what customers paid is income, what was paid to suppliers is an expense.
     * They are read from Khata each time, so a change there is seen here and nothing is counted twice. They belong to the first wallet.
     */
    fun khataLines(b: CashBook, customers: List<KhataCustomer>, entries: List<KhataEntry>): List<CashEntry> {
        if (!b.khata) return emptyList()
        val wallet = (b.wallets.firstOrNull { it.kind == 0 && !it.hidden } ?: b.wallets.firstOrNull() ?: return emptyList()).id
        val who = customers.associateBy { it.id }
        return entries.mapNotNull { e ->
            val c = who[e.customerId] ?: return@mapNotNull null
            if (e.createdAt < b.khataSince || e.archived || c.isSupplier != e.gave) return@mapNotNull null
            val amount = e.amount.toBigDecimalOrNull()?.movePointRight(2)?.toLong() ?: return@mapNotNull null
            val day = Instant.ofEpochMilli(e.date).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
            CashEntry(-Math.abs(e.id.hashCode().toLong()) - 1L, if (c.isSupplier) 0 else 1, amount, if (c.isSupplier) "khataout" else "khata", wallet, 0L, day, c.name)
        }
    }

    // ---- backup ----------------------------------------------------------------------------------------------------

    /** Writes a backup: a zip with the book and the receipt pictures. */
    fun backup(context: Context, out: OutputStream) {
        ensure(context)
        ZipOutputStream(out.buffered()).use { z ->
            z.putNextEntry(ZipEntry("book.json"))
            z.write(CashCodec.encode(data).toByteArray(Charsets.UTF_8))
            z.closeEntry()
            data.books.flatMap { it.entries }.filter { it.photo }.forEach { e ->
                val f = photoFile(context, e.id)
                if (f.exists()) { z.putNextEntry(ZipEntry("photos/${e.id}.jpg")); f.inputStream().use { it.copyTo(z) }; z.closeEntry() }
            }
        }
    }

    /** Brings a backup back: missing lines are added and the same lines replaced. Gives the number of entries, or -1 when it is not a backup. */
    fun restore(context: Context, input: InputStream): Int {
        ensure(context)
        var got: CashData? = null
        val photos = ArrayList<Pair<Long, ByteArray>>()
        ZipInputStream(input.buffered()).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (e.name == "book.json") got = CashCodec.decode(z.readBytes().toString(Charsets.UTF_8))
                else e.name.substringAfter("photos/", "").removeSuffix(".jpg").toLongOrNull()?.let { photos += it to z.readBytes() }
            }
        }
        val from = got ?: return -1
        photos.forEach { (id, bytes) -> photoFile(context, id).writeBytes(bytes) }
        update(context) { CashCodec.merge(it, from) }
        return from.books.sumOf { it.entries.size }
    }
}
