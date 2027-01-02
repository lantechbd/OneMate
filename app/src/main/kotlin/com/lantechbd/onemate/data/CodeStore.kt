package com.lantechbd.onemate.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.CodeKind
import com.lantechbd.onemate.engine.CodeRead
import com.lantechbd.onemate.engine.QrLook
import com.lantechbd.onemate.engine.QrMake
import com.lantechbd.onemate.engine.QrRead
import com.lantechbd.onemate.engine.QrStyle
import com.lantechbd.onemate.engine.SavedCells
import com.lantechbd.onemate.engine.SavedRow
import java.io.File
import java.math.BigDecimal
import java.time.LocalDate

/** A code that was read with the camera, from a picture or typed. [format] is the number of its kind in ML Kit (256 QR, 32 EAN-13 and so on). */
class ScanCode(val id: Long, val at: Long, val raw: String, val format: Int = 256, val name: String = "", val star: Boolean = false) {
    val shop: Boolean get() = format in SHOP
    val read: CodeRead by lazy { QrRead.read(raw, shop) }
    fun copy(at: Long = this.at, name: String = this.name, star: Boolean = this.star) = ScanCode(id, at, raw, format, name, star)

    companion object { /** EAN-13, EAN-8, UPC-A and UPC-E. */ val SHOP = setOf(32, 64, 512, 1024) }
}

/** What a thing cost: the [code] of its bars, the shop and the day. */
class PriceLine(val id: Long, val code: String, val shop: String, val price: BigDecimal, val day: Long)

/** A code that was made: its kind, what was typed, and its design. */
class MadeCode(val id: Long, val at: Long, val kind: Int, val name: String, val fields: Map<String, String>, val look: QrLook)

/** An own design. */
class OwnLook(val id: Long, val name: String, val look: QrLook)

/** One line of "many at once". */
class ManyLine(val id: Long, val code: String, val count: Int)

/**
 * What happens with a code (sample M7). [what] the kinds to look for, [after] 0 show it, 1 open at once, 2 only copy, 3 the next one.
 * [link] and [wifi] 0 show first, 1 at once. [goods] 0 the price book, 1 search at once. [phone] 0 the page to call, 1 show first.
 * [sound] 0 a short beep, 1 two beeps, 2 none. [keep] months, 0 = always.
 */
data class CodeSet(
    val what: Int = 0, val after: Int = 0, val link: Int = 0, val wifi: Int = 0, val goods: Int = 0, val phone: Int = 0, val sound: Int = 0, val site: Int = 0,
    val zoom: Boolean = true, val shake: Boolean = true, val copy: Boolean = false, val keep: Int = 6, val lock: Boolean = false, val job: Int = 0, val again: Int = 0, val file: Int = 0,
) {
    fun row(): String = SavedRow.row(what, after, link, wifi, goods, phone, sound, site, zoom, shake, copy, keep, lock, job, again, file)
    companion object {
        fun read(s: String): CodeSet { val c = SavedCells(s); return CodeSet(c.int(0), c.int(1), c.int(2), c.int(3), c.int(4), c.int(5), c.int(6), c.int(7), c.on(8, true), c.on(9, true), c.on(10), c.int(11, 6), c.on(12), c.int(13), c.int(14), c.int(15)) }
    }
}

/** v0.1.455: a code that was deleted; like a deleted scan it can be brought back for some days (see [ScanStore.BIN_DAYS]). */
class GoneCode(val code: ScanCode, val gone: Long)

/** v0.1.454 (samples L4, M1 to M8, N1 to N10): codes that were read and made, prices, own designs. All of it stays on this phone. */
object CodeStore {
    private const val PREFS = "onemate_codes"
    const val MOST = 2000

    var set by mutableStateOf(CodeSet())
        private set
    /** Newest first. */
    var scans by mutableStateOf<List<ScanCode>>(emptyList())
        private set
    /** v0.1.455: the codes that were deleted in the last days, the newest first. */
    var bin by mutableStateOf<List<GoneCode>>(emptyList())
        private set
    var prices by mutableStateOf<List<PriceLine>>(emptyList())
        private set
    /** Names of goods by the number of their bars. */
    var goods by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var many by mutableStateOf<List<ManyLine>>(emptyList())
        private set
    var made by mutableStateOf<List<MadeCode>>(emptyList())
        private set
    var looks by mutableStateOf<List<OwnLook>>(emptyList())
        private set

    /** The page "QR code" as it was left: the kind, what was typed for each kind ("kind.name"), and the design. */
    var kind by mutableStateOf(QrMake.WEB)
        private set
    var typed by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var look by mutableStateOf(QrLook())
        private set

    private var loaded = false
    private var lastId = 0L
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun file(context: Context, name: String) = File(File(context.filesDir, "codes").apply { mkdirs() }, name)
    fun newId(): Long { lastId = maxOf(lastId + 1L, System.currentTimeMillis()); return lastId }

    /** [old] is the design of the older page; it is taken over once. */
    fun ensure(context: Context, old: QrStyle? = null) {
        if (loaded) return
        loaded = true
        val p = prefs(context)
        set = CodeSet.read(p.getString("set", "") ?: "")
        fun rows(name: String): List<SavedCells> = try { file(context, name).let { f -> if (f.exists()) f.readText().split('\n').filter { it.isNotEmpty() }.map { SavedCells(it) } else emptyList() } } catch (ex: java.io.IOException) { emptyList() }
        scans = rows("scans.txt").map { ScanCode(it.long(0), it.long(1), it.text(2), it.int(3, 256), it.text(4), it.on(5)) }.filter { it.raw.isNotEmpty() }
        bin = rows("gone.txt").map { GoneCode(ScanCode(it.long(1), it.long(2), it.text(3), it.int(4, 256), it.text(5), it.on(6)), it.long(0)) }.filter { it.code.raw.isNotEmpty() }
        prices = rows("prices.txt").mapNotNull { c -> c.text(3).toBigDecimalOrNull()?.let { PriceLine(c.long(0), c.text(1), c.text(2), it, c.long(4)) } }
        goods = rows("goods.txt").associate { it.text(0) to it.text(1) }
        many = rows("many.txt").map { ManyLine(it.long(0), it.text(1), it.int(2, 1)) }
        made = rows("made.txt").map { MadeCode(it.long(0), it.long(1), it.int(2), it.text(3), unpack(it.text(4)), QrLook.read(it.text(5))) }
        looks = rows("looks.txt").map { OwnLook(it.long(0), it.text(1), QrLook.read(it.text(2))) }
        kind = p.getInt("kind", QrMake.WEB).coerceIn(0, QrMake.STORE)
        typed = unpack(p.getString("typed", "") ?: "")
        look = p.getString("look", null)?.let { QrLook.read(it) } ?: old?.takeIf { it != QrStyle() }?.let { QrLook.from(it) } ?: QrLook()
        lastId = listOf(scans.maxOfOrNull { it.id }, bin.maxOfOrNull { it.code.id }, prices.maxOfOrNull { it.id }, made.maxOfOrNull { it.id }, looks.maxOfOrNull { it.id }, many.maxOfOrNull { it.id }).mapNotNull { it }.maxOrNull() ?: 0L
        purge(context)
        val late = System.currentTimeMillis() - ScanStore.BIN_DAYS * 86_400_000L
        if (bin.any { it.gone < late }) { bin = bin.filter { it.gone >= late }; keepBin(context) }
    }

    private fun pack(m: Map<String, String>): String = m.entries.filter { it.value.isNotEmpty() }.joinToString("\n") { SavedRow.row(it.key, it.value) }
    private fun unpack(s: String): Map<String, String> = s.split('\n').filter { it.isNotEmpty() }.map { SavedCells(it) }.associate { it.text(0) to it.text(1) }

    /** The new file is complete before it takes the place of the old one. */
    private fun write(context: Context, name: String, rows: List<String>) {
        try {
            val f = file(context, name)
            val fresh = file(context, "$name.new")
            fresh.writeText(rows.joinToString("\n"))
            if (!fresh.renameTo(f)) { f.delete(); if (!fresh.renameTo(f)) f.writeText(rows.joinToString("\n")) }
        } catch (ex: java.io.IOException) { ProblemLog.add(context, "Codes", "Save $name: $ex") }
    }
    private fun keepScans(context: Context) = write(context, "scans.txt", scans.map { SavedRow.row(it.id, it.at, it.raw, it.format, it.name, it.star) })

    private fun keepBin(context: Context) = write(context, "gone.txt", bin.map { SavedRow.row(it.gone, it.code.id, it.code.at, it.code.raw, it.code.format, it.code.name, it.code.star) })

    fun settings(context: Context, s: CodeSet) { set = s; prefs(context).edit().putString("set", s.row()).apply(); purge(context) }

    /** Codes older than the chosen time go away; the favourites stay. */
    private fun purge(context: Context) {
        if (set.keep <= 0) return
        val first = System.currentTimeMillis() - set.keep * 30.44 * 86_400_000.0
        val left = scans.filter { it.star || it.at >= first }
        if (left.size != scans.size) { scans = left; keepScans(context) }
    }

    // ---- codes that were read ----

    /** The same code again only moves to the head of the list and keeps its name. */
    fun add(context: Context, text: String, format: Int): ScanCode {
        ensure(context)
        val raw = text.replace("\r\n", "\n").replace('\r', '\n')
        val now = System.currentTimeMillis()
        val old = scans.firstOrNull { it.raw == raw }
        val c = old?.copy(at = now) ?: ScanCode(newId(), now, raw, format)
        scans = (listOf(c) + scans.filter { it.raw != raw }).let { l -> if (l.size <= MOST) l else l.filterIndexed { i, x -> i < MOST || x.star } }
        keepScans(context)
        return c
    }
    fun scan(id: Long): ScanCode? = scans.firstOrNull { it.id == id }
    fun put(context: Context, c: ScanCode) { scans = scans.map { if (it.id == c.id) c else it }; keepScans(context) }
    /** Deletes codes; for some days they can be brought back. */
    fun remove(context: Context, ids: Set<Long>) {
        ensure(context)
        val now = System.currentTimeMillis()
        val gone = scans.filter { it.id in ids }
        if (gone.isEmpty()) return
        // The same code is kept once, and not more codes than the list itself may hold
        bin = (gone.map { GoneCode(it, now) } + bin.filter { b -> gone.none { it.raw == b.code.raw } }).take(MOST)
        keepBin(context)
        scans = scans.filter { it.id !in ids }
        keepScans(context)
    }
    fun remove(context: Context, id: Long) = remove(context, setOf(id))
    /** Empties the list; the favourites stay. Answers with the ids of what went away. */
    fun clear(context: Context): Set<Long> = scans.filter { !it.star }.mapTo(HashSet()) { it.id }.also { remove(context, it) }

    /** Brings deleted codes back; one that was scanned again in between is not put there twice. */
    fun bring(context: Context, ids: Set<Long>) {
        val back = bin.filter { it.code.id in ids }.map { it.code }
        if (back.isEmpty()) return
        scans = (back.filter { b -> scans.none { it.raw == b.raw } } + scans).sortedByDescending { it.at }
        keepScans(context)
        wipe(context, ids)
    }
    /** Takes codes out of the bin for good. */
    fun wipe(context: Context, ids: Set<Long>) { bin = bin.filter { it.code.id !in ids }; keepBin(context) }

    /** The word for a code in a list. */
    fun title(c: ScanCode, bn: Boolean): String = c.name.ifEmpty {
        val r = c.read
        when (r.kind) {
            CodeKind.LINK -> com.lantechbd.onemate.engine.LinkCheck(r["url"]).main
            CodeKind.WIFI -> r["name"]
            CodeKind.CONTACT -> r["name"].ifEmpty { r["phone"] }
            CodeKind.PHONE, CodeKind.SMS -> r["phone"]
            CodeKind.EMAIL -> r["to"]
            CodeKind.PLACE -> r["name"].ifEmpty { r["lat"] + ", " + r["lon"] }
            CodeKind.EVENT -> r["title"]
            CodeKind.PRODUCT, CodeKind.BOOK -> goods[c.raw] ?: c.raw
            CodeKind.APP -> r["id"].ifEmpty { "Play Store" }
            CodeKind.MONEY -> r["name"].ifEmpty { if (bn) "টাকা দেওয়ার কোড" else "Payment code" }
            else -> c.raw.replace('\n', ' ').trim().take(60)
        }
    }

    // ---- goods and prices ----

    fun nameGoods(context: Context, code: String, name: String) {
        goods = if (name.isBlank()) goods - code else goods + (code to name.trim().take(80))
        write(context, "goods.txt", goods.map { SavedRow.row(it.key, it.value) })
    }
    /** All prices of one thing, oldest first. */
    fun pricesOf(code: String): List<PriceLine> = prices.filter { it.code == code }.sortedWith(compareBy({ it.day }, { it.id }))
    private fun keepPrices(context: Context) = write(context, "prices.txt", prices.map { SavedRow.row(it.id, it.code, it.shop, it.price.toPlainString(), it.day) })
    fun addPrice(context: Context, code: String, shop: String, price: BigDecimal, day: LocalDate) { prices = prices + PriceLine(newId(), code, shop.trim().take(40), price, day.toEpochDay()); keepPrices(context) }
    fun removePrice(context: Context, id: Long) { prices = prices.filter { it.id != id }; keepPrices(context) }
    /** v0.1.455: puts a price, a made code or a design back that was just deleted. */
    fun bring(context: Context, p: PriceLine) { if (prices.none { it.id == p.id }) { prices = prices + p; keepPrices(context) } }

    // ---- many at once ----

    private fun keepMany(context: Context) = write(context, "many.txt", many.map { SavedRow.row(it.id, it.code, it.count) })
    /** Adds a code; the same one again counts up, is left out or gets its own line, as it was chosen. */
    fun addMany(context: Context, code: String) {
        ensure(context)
        val old = many.firstOrNull { it.code == code }
        many = when {
            old == null || set.again == 2 -> many + ManyLine(newId(), code, 1)
            set.again == 1 -> many
            else -> many.map { if (it.id == old.id) ManyLine(it.id, it.code, it.count + 1) else it }
        }
        keepMany(context)
    }
    /** A count of 0 takes the line away. */
    fun countMany(context: Context, id: Long, count: Int) { many = if (count <= 0) many.filter { it.id != id } else many.map { if (it.id == id) ManyLine(it.id, it.code, count.coerceAtMost(99_999)) else it }; keepMany(context) }
    fun clearMany(context: Context) { many = emptyList(); keepMany(context) }
    /** v0.1.455: puts the list back that was just emptied, before anything scanned since. */
    fun bringMany(context: Context, list: List<ManyLine>) { many = list + many.filter { m -> list.none { it.id == m.id || it.code == m.code } }; keepMany(context) }

    // ---- codes that were made ----

    fun setKind(context: Context, k: Int) { kind = k; prefs(context).edit().putInt("kind", k).apply() }
    /** What was typed for the kind that is open now. */
    fun fields(k: Int = kind): Map<String, String> { val head = "$k."; return typed.filterKeys { it.startsWith(head) }.mapKeys { it.key.removePrefix(head) } }
    fun type(context: Context, name: String, value: String, k: Int = kind) { typed = if (value.isEmpty()) typed - "$k.$name" else typed + ("$k.$name" to value.take(3000)); prefs(context).edit().putString("typed", pack(typed)).apply() }
    fun fill(context: Context, k: Int, f: Map<String, String>) { val head = "$k."; kind = k; typed = typed.filterKeys { !it.startsWith(head) } + f.filterValues { it.isNotEmpty() }.mapKeys { head + it.key }; prefs(context).edit().putInt("kind", k).putString("typed", pack(typed)).apply() }
    fun design(context: Context, l: QrLook) { look = l; prefs(context).edit().putString("look", l.row()).apply() }

    private fun keepMade(context: Context) = write(context, "made.txt", made.map { SavedRow.row(it.id, it.at, it.kind, it.name, pack(it.fields), it.look.row()) })
    /** The text inside a code; a phone number without a country gets the one of the app. */
    fun payload(kind: Int, f: Map<String, String>): String = QrMake.payload(kind, f, Countries.dialOf(com.lantechbd.onemate.ui.UiSettings.country).ifEmpty { "880" })

    /** Keeps the code of the page; the same text again only gets the new design. */
    fun keep(context: Context, name: String) {
        val f = fields()
        val text = payload(kind, f)
        val old = made.firstOrNull { it.kind == kind && payload(it.kind, it.fields) == text }
        made = listOf(MadeCode(old?.id ?: newId(), System.currentTimeMillis(), kind, old?.name ?: name, f, look)) + made.filter { it.id != old?.id }
        keepMade(context)
    }
    fun rename(context: Context, id: Long, name: String) { made = made.map { if (it.id == id) MadeCode(it.id, it.at, it.kind, name.trim().take(60), it.fields, it.look) else it }; keepMade(context) }
    fun removeMade(context: Context, id: Long) { made = made.filter { it.id != id }; keepMade(context) }
    fun bring(context: Context, m: MadeCode) { if (made.none { it.id == m.id }) { made = (made + m).sortedByDescending { it.at }; keepMade(context) } }

    fun keepLook(context: Context, name: String) { looks = listOf(OwnLook(newId(), name.trim().take(40), look)) + looks; write(context, "looks.txt", looks.map { SavedRow.row(it.id, it.name, it.look.row()) }) }
    fun removeLook(context: Context, id: Long) { looks = looks.filter { it.id != id }; writeLooks(context) }
    fun bring(context: Context, l: OwnLook) { if (looks.none { it.id == l.id }) { looks = (looks + l).sortedByDescending { it.id }; writeLooks(context) } }
    private fun writeLooks(context: Context) = write(context, "looks.txt", looks.map { SavedRow.row(it.id, it.name, it.look.row()) })

    /** Puts something on the shopping list of the Bazaar page. */
    fun toBazaar(context: Context, thing: String) {
        val p = context.getSharedPreferences("everyday_tools", Context.MODE_PRIVATE)
        val now = (p.getString("bazaar", "") ?: "").split('\n').filter { it.length > 2 }
        p.edit().putString("bazaar", (now + ("0|" + thing.replace('\n', ' ').trim())).joinToString("\n")).apply()
    }
}
