package com.lantechbd.onemate.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import android.provider.ContactsContract
import android.provider.Settings
import androidx.compose.ui.graphics.Color
import com.lantechbd.onemate.data.CalendarStore
import com.lantechbd.onemate.data.CodeReader
import com.lantechbd.onemate.data.CodeStore
import com.lantechbd.onemate.data.ExportTable
import com.lantechbd.onemate.data.NoteStore
import com.lantechbd.onemate.data.ScanCode
import com.lantechbd.onemate.data.TableExport
import com.lantechbd.onemate.engine.Art
import com.lantechbd.onemate.engine.Bars
import com.lantechbd.onemate.engine.CodeKind
import com.lantechbd.onemate.engine.LinkCheck
import com.lantechbd.onemate.engine.NoteBlock
import com.lantechbd.onemate.engine.NoteDoc
import com.lantechbd.onemate.engine.NoteKind
import com.lantechbd.onemate.engine.QrArt
import com.lantechbd.onemate.engine.QrLook
import com.lantechbd.onemate.engine.QrMake
import com.lantechbd.onemate.engine.QrRead
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples L4, M1 to M6): the words, pictures and actions of a code that was read.
// ---------------------------------------------------------------------------------------------

/** How one kind of code looks in a list: its name, sign and colours, and the word of its button. */
internal class CodeFace(val en: String, val bn: String, val icon: List<String>, val ink: () -> Color, val fill: () -> Color, val doEn: String, val doBn: String, val dots: Int) {
    val name: String get() = t(en, bn)
    val word: String get() = t(doEn, doBn)
}

internal fun codeFace(kind: Int): CodeFace = FACES[kind]
private val FACES: List<CodeFace> = listOf(
    CodeFace("Website", "ওয়েবসাইট", Qi.link, { Kc.blue }, { Kc.blueBg }, "Open", "খুলুন", 0xFF22252B.toInt()),
    CodeFace("Wi-Fi", "ওয়াইফাই", Qi.wifi, { Kc.teal }, { Kc.tealBg }, "Join", "যুক্ত হোন", 0xFF0B7A6B.toInt()),
    CodeFace("Contact", "ভিজিটিং কার্ড", Ki.person, { Kc.violet }, { Kc.violetBg }, "Save", "সেভ", 0xFF5B2BB5.toInt()),
    CodeFace("Phone number", "ফোন নম্বর", Ki.phone, { Kc.green }, { Kc.greenBg }, "Call", "কল", 0xFF0B7A53.toInt()),
    CodeFace("SMS", "SMS", Qi.message, { Kc.blue }, { Kc.blueBg }, "Write", "লিখুন", 0xFF1F3C88.toInt()),
    CodeFace("Email", "ইমেইল", Qi.mail, { Kc.red }, { Kc.redBg }, "Write", "লিখুন", 0xFF9C1C1C.toInt()),
    CodeFace("Map place", "ম্যাপের জায়গা", Ki.place, { Kc.red }, { Kc.redBg }, "Map", "ম্যাপ", 0xFF9C1C1C.toInt()),
    CodeFace("Event", "অনুষ্ঠান", Qi.calendar, { Kc.red }, { Kc.redBg }, "Calendar", "ক্যালেন্ডারে", 0xFF9C1C1C.toInt()),
    CodeFace("Product barcode", "পণ্যের বারকোড", Qi.bars, { Kc.amber }, { Kc.amberBg }, "Search", "খুঁজুন", 0xFF22252B.toInt()),
    CodeFace("Book", "বই", Qi.book, { Kc.violet }, { Kc.violetBg }, "Search", "খুঁজুন", 0xFF22252B.toInt()),
    CodeFace("App", "অ্যাপ", Qi.app, { Kc.blue }, { Kc.blueBg }, "See", "দেখুন", 0xFF1F3C88.toInt()),
    CodeFace("Payment code", "টাকা দেওয়ার কোড", Ki.wallet, { Kc.amber }, { Kc.amberBg }, "See", "দেখুন", 0xFF7A4B00.toInt()),
    CodeFace("Text", "লেখা", Ki.text, { Kc.ink }, { Kc.field }, "Copy", "কপি", 0xFF22252B.toInt()),
)

/** The places where a product can be looked up. */
internal val CODE_SITES: List<Pair<String, String>> = listOf(
    "Google" to "https://www.google.com/search?q=", "Bing" to "https://www.bing.com/search?q=", "DuckDuckGo" to "https://duckduckgo.com/?q=", "YouTube" to "https://www.youtube.com/results?search_query=", "Daraz" to "https://www.daraz.com.bd/catalog/?q=", "Amazon" to "https://www.amazon.com/s?k=",
)

internal object CodeDo {
    /** Draws the code again from its text: bars for bars, else a QR code in the colour of its kind. */
    fun art(c: ScanCode): Art? {
        if (c.shop) bars(c.raw)?.let { return it }
        if (c.format == 1 || c.format == 2) Bars.code128(c.raw)?.let { return Bars.picture(it, c.raw, false) }
        val face = codeFace(c.read.kind)
        val plain = c.read.kind == CodeKind.LINK
        val (look, m) = QrArt.make(c.raw, QrLook(dot = if (plain) 0 else 1, eye = if (plain) 0 else 1, ink = face.dots, ink2 = 0, mark = 0, level = 1)) ?: return null
        return QrArt.plain(m, look, emptyList())
    }
    /** The bars of a shop number. */
    fun bars(n: String): Art? = Bars.ean13(if (n.length == 12) "0$n" else n)?.let { Bars.picture(it, if (n.length == 12) "0$n" else n, true) } ?: Bars.code128(n)?.let { Bars.picture(it, n, false) }

    fun start(context: Context, i: Intent, no: String): Boolean = try { context.startActivity(i); true } catch (ex: Exception) { islamToast(context, no); false }

    /** What the button of a code does. */
    fun act(context: Context, c: ScanCode) {
        val r = c.read
        val none = t("No app on this phone can do this.", "এই কাজের কোনো অ্যাপ এই ফোনে নেই।")
        when (r.kind) {
            CodeKind.LINK -> context.openUrl(LinkCheck(r["url"]).clean)
            CodeKind.WIFI -> join(context, r["name"], r["pass"], r["type"], r["hidden"].equals("true", true))
            CodeKind.CONTACT -> start(context, Intent(Intent.ACTION_INSERT).setType(ContactsContract.Contacts.CONTENT_TYPE).putExtra(ContactsContract.Intents.Insert.NAME, r["name"]).putExtra(ContactsContract.Intents.Insert.PHONE, r["phone"].substringBefore(", "))
                .putExtra(ContactsContract.Intents.Insert.EMAIL, r["email"]).putExtra(ContactsContract.Intents.Insert.COMPANY, r["company"]).putExtra(ContactsContract.Intents.Insert.JOB_TITLE, r["job"]).putExtra(ContactsContract.Intents.Insert.POSTAL, r["address"])
                .putExtra(ContactsContract.Intents.Insert.NOTES, listOf(r["web"], r["note"]).filter { it.isNotEmpty() }.joinToString("\n")).apply { r["phone"].split(", ").getOrNull(1)?.let { putExtra(ContactsContract.Intents.Insert.SECONDARY_PHONE, it) } }, none)
            CodeKind.PHONE -> call(context, r["phone"])
            CodeKind.SMS -> start(context, Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(r["phone"]))).putExtra("sms_body", r["text"]), none)
            CodeKind.EMAIL -> start(context, Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Uri.encode(r["to"], "@"))).putExtra(Intent.EXTRA_EMAIL, arrayOf(r["to"])).putExtra(Intent.EXTRA_SUBJECT, r["subject"]).putExtra(Intent.EXTRA_TEXT, r["text"]), none)
            CodeKind.PLACE -> { val at = r["lat"] + "," + r["lon"]; try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$at?q=" + Uri.encode(at + if (r["name"].isNotEmpty() && r["name"] != at) "(${r["name"]})" else "")))) } catch (ex: Exception) { context.openUrl("https://maps.google.com/?q=$at") } }
            CodeKind.EVENT -> toCalendar(context, c)
            CodeKind.PRODUCT, CodeKind.BOOK -> search(context, c)
            CodeKind.APP -> try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + Uri.encode(r["id"])))) } catch (ex: Exception) { context.openUrl("https://play.google.com/store/apps/details?id=" + Uri.encode(r["id"])) }
            CodeKind.MONEY -> islamToast(context, t("Scan this with the app of your bank or mobile bank.", "এটা আপনার ব্যাংক বা মোবাইল ব্যাংকিং অ্যাপ দিয়ে স্ক্যান করুন।"))
            else -> copy(context, c.raw)
        }
    }

    fun call(context: Context, number: String) { start(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(en(number)))), t("No dialler app found.", "ফোন করার অ্যাপ পাওয়া যায়নি।")) }
    fun copy(context: Context, text: String) { ExportKit.copyText(context, text); ExportKit.saidCopied(context) }

    fun search(context: Context, c: ScanCode) {
        val site = CODE_SITES.getOrElse(CodeStore.set.site) { CODE_SITES[0] }
        val name = CodeStore.goods[c.raw].orEmpty()
        // Shops know the name better, the search sites the number
        val what = if (c.read.kind == CodeKind.BOOK) "ISBN " + c.raw else if (c.read.kind == CodeKind.PRODUCT && CodeStore.set.site >= 3 && name.isNotEmpty()) name else c.raw
        context.openUrl(site.second + Uri.encode(what))
    }

    /** The phone itself asks whether the network may be kept; older phones get the password in the clipboard and the list of networks. */
    fun join(context: Context, name: String, pass: String, type: String, hidden: Boolean) {
        if (Build.VERSION.SDK_INT >= 30 && !type.equals("WEP", true)) try {
            val b = WifiNetworkSuggestion.Builder().setSsid(name).setIsHiddenSsid(hidden)
            if (pass.isNotEmpty()) { if (type.equals("SAE", true) || type.equals("WPA3", true)) b.setWpa3Passphrase(pass) else b.setWpa2Passphrase(pass) }
            context.startActivity(Intent(Settings.ACTION_WIFI_ADD_NETWORKS).putParcelableArrayListExtra(Settings.EXTRA_WIFI_NETWORK_LIST, arrayListOf(b.build())))
            return
        } catch (ex: Exception) { /* a password that Android does not take, or no such page: go on by hand */ }
        if (pass.isNotEmpty()) ExportKit.copyText(context, pass)
        if (start(context, Intent(Settings.ACTION_WIFI_SETTINGS), t("The Wi-Fi page could not be opened.", "ওয়াইফাই পেজ খোলা যায়নি।")))
            islamToast(context, if (pass.isEmpty()) t("Choose \"$name\" in the list.", "তালিকা থেকে \"$name\" বেছে নিন।") else t("Choose \"$name\" and paste the password, it is copied.", "\"$name\" বেছে নিয়ে পাসওয়ার্ড পেস্ট করুন, কপি করা আছে।"))
    }

    /** When the event of a code begins: its day and its minute, -1 for the whole day. */
    fun eventAt(s: String): Pair<LocalDate, Int>? {
        val m = QrRead.moment(s) ?: return null
        val day = try { LocalDate.of(m[0], m[1], m[2]) } catch (ex: Exception) { return null }
        if (m[3] < 0) return day to -1
        if (m[4] == 0) return day to m[3]
        val here = day.atStartOfDay().plusMinutes(m[3].toLong()).toInstant(ZoneOffset.UTC).atZone(ZoneId.systemDefault())
        return here.toLocalDate() to here.hour * 60 + here.minute
    }

    private fun toCalendar(context: Context, c: ScanCode) {
        val r = c.read
        val (day, minute) = eventAt(r["start"]) ?: return islamToast(context, t("This code has no day.", "এই কোডে দিন লেখা নেই।"))
        CalendarStore.ensure(context)
        val title = r["title"].ifEmpty { t("Event", "অনুষ্ঠান") }
        if (CalendarStore.events.none { it.title == title && it.day == day.toEpochDay() && it.minute == minute })
            CalendarStore.saveEvents(context, CalendarStore.events + newCalEvent(day).copy(title = title, minute = minute, note = listOf(r["place"], r["note"]).filter { it.isNotEmpty() }.joinToString("\n")))
        islamToast(context, t("It is in the calendar: ", "ক্যালেন্ডারে রাখা হয়েছে: ") + CalText.dateOnly(day, calBn))
    }

    /** The text of a code becomes a note. */
    fun toNote(context: Context, title: String, text: String) {
        NoteStore.ensure(context)
        val now = System.currentTimeMillis()
        NoteStore.put(context, NoteDoc(NoteStore.newId(), 0, title, listOf(NoteBlock(NoteKind.TEXT, text)), made = now, changed = now))
        islamToast(context, t("Kept in Notes", "নোটে রাখা হয়েছে"))
    }

    /** What is in the code, in the boxes of the page that makes codes. */
    fun toMake(context: Context, c: ScanCode) {
        val r = c.read
        when (r.kind) {
            CodeKind.LINK -> CodeStore.fill(context, QrMake.WEB, mapOf("url" to r["url"]))
            CodeKind.WIFI -> CodeStore.fill(context, QrMake.WIFI, mapOf("name" to r["name"], "pass" to r["pass"], "sec" to when (r["type"].uppercase()) { "SAE", "WPA3" -> "1"; "WEP" -> "2"; "NOPASS" -> "3"; else -> "" }, "hidden" to if (r["hidden"].equals("true", true)) "1" else ""))
            CodeKind.CONTACT -> CodeStore.fill(context, QrMake.CARD, mapOf("name" to r["name"], "phone" to r["phone"].substringBefore(", "), "email" to r["email"], "company" to r["company"], "job" to r["job"], "web" to r["web"], "address" to r["address"]))
            CodeKind.PHONE -> CodeStore.fill(context, QrMake.PHONE, mapOf("phone" to r["phone"]))
            CodeKind.SMS -> CodeStore.fill(context, QrMake.SMS, mapOf("phone" to r["phone"], "text" to r["text"]))
            CodeKind.EMAIL -> CodeStore.fill(context, QrMake.EMAIL, mapOf("to" to r["to"], "subject" to r["subject"], "text" to r["text"]))
            CodeKind.PLACE -> CodeStore.fill(context, QrMake.PLACE, mapOf("lat" to r["lat"], "lon" to r["lon"]))
            CodeKind.EVENT -> CodeStore.fill(context, QrMake.EVENT, mapOf("title" to r["title"], "start" to r["start"], "place" to r["place"], "note" to r["note"]))
            CodeKind.PRODUCT, CodeKind.BOOK -> if (c.raw.length == 13 || c.raw.length == 12) CodeStore.fill(context, QrMake.EAN, mapOf("number" to if (c.raw.length == 12) "0" + c.raw else c.raw)) else CodeStore.fill(context, QrMake.STORE, mapOf("code" to c.raw))
            CodeKind.APP -> CodeStore.fill(context, QrMake.APP, mapOf("app" to r["id"].ifEmpty { c.raw }))
            else -> CodeStore.fill(context, QrMake.TEXT, mapOf("text" to c.raw))
        }
    }

    /** "আজ ১১:০২", "গতকাল", "৩ নভেম্বর". */
    fun whenRead(ms: Long, bn: Boolean): String = noteChanged(ms, bn)
    fun dayOf(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

    /** The whole list as an Excel, CSV or PDF file, handed to the share list of the phone. */
    fun shareTable(context: Context, title: String, head: List<String>, rows: List<List<String>>, format: com.lantechbd.onemate.data.ExportFormat, file: String) {
        try {
            val f = TableExport.create(context, ExportTable(title, head, rows), format, file)
            val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", f)
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = format.mime; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }, null))
        } catch (ex: Exception) { islamToast(context, t("The file could not be made.", "ফাইলটা বানানো যায়নি।")) }
    }

    fun shareScans(context: Context, list: List<ScanCode>, format: com.lantechbd.onemate.data.ExportFormat) {
        val bn = calBn
        val rows = list.map { c -> listOf(LocalDateTime.ofInstant(Instant.ofEpochMilli(c.at), ZoneId.systemDefault()).let { CalText.dateOnly(it.toLocalDate(), bn) + " " + islamTime(it.hour * 60 + it.minute, bn) }, codeFace(c.read.kind).name, CodeReader.name(c.format), CodeStore.title(c, bn), c.raw) }
        shareTable(context, t("Scanned codes", "স্ক্যান করা কোড"), listOf(t("When", "কখন"), t("Kind", "ধরন"), t("Code", "কোড"), t("Name", "নাম"), t("Text", "ভেতরের লেখা")), rows, format, "OneMate-codes")
    }
}
