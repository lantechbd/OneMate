package com.lantechbd.onemate.engine

import java.net.URLDecoder
import java.net.URLEncoder

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples L4, M1 to M8, N1 to N3): what stands in a scanned code, what an address looks like before it is opened, and the
// texts that are written into a new code. No Android here.
// ---------------------------------------------------------------------------------------------

object CodeKind {
    const val LINK = 0; const val WIFI = 1; const val CONTACT = 2; const val PHONE = 3; const val SMS = 4; const val EMAIL = 5; const val PLACE = 6
    const val EVENT = 7; const val PRODUCT = 8; const val BOOK = 9; const val APP = 10; const val MONEY = 11; const val TEXT = 12
}

/** A code that was read: its [kind], the whole text, and its parts by name. */
class CodeRead(val kind: Int, val raw: String, val parts: Map<String, String> = emptyMap()) { operator fun get(k: String): String = parts[k].orEmpty() }

object QrRead {
    /** [shop] is true for the bars of a shop (EAN, UPC). */
    fun read(raw0: String, shop: Boolean = false): CodeRead {
        val raw = raw0.trim()
        val low = raw.lowercase()
        if (shop && raw.all { it.isDigit() }) return CodeRead(if (raw.length == 13 && (raw.startsWith("978") || raw.startsWith("979"))) CodeKind.BOOK else CodeKind.PRODUCT, raw, mapOf("number" to raw))
        return when {
            low.startsWith("wifi:") -> { val f = fields(raw.substring(5)); CodeRead(CodeKind.WIFI, raw, mapOf("name" to f["S"].orEmpty(), "pass" to f["P"].orEmpty(), "type" to (f["T"].orEmpty().ifEmpty { if (f["P"].isNullOrEmpty()) "nopass" else "WPA" }), "hidden" to f["H"].orEmpty())) }
            low.startsWith("begin:vcard") -> CodeRead(CodeKind.CONTACT, raw, card(raw))
            low.startsWith("mecard:") -> { val f = fields(raw.substring(7)); CodeRead(CodeKind.CONTACT, raw, mapOf("name" to f["N"].orEmpty().split(',').reversed().joinToString(" ") { it.trim() }.trim(), "phone" to f["TEL"].orEmpty(), "email" to f["EMAIL"].orEmpty(), "address" to f["ADR"].orEmpty(), "web" to f["URL"].orEmpty(), "company" to f["ORG"].orEmpty())) }
            low.contains("begin:vevent") -> CodeRead(CodeKind.EVENT, raw, event(raw))
            low.startsWith("tel:") -> CodeRead(CodeKind.PHONE, raw, mapOf("phone" to decode(raw.substring(4))))
            low.startsWith("smsto:") || low.startsWith("sms:") || low.startsWith("mmsto:") -> {
                val rest = raw.substringAfter(':')
                val number = rest.substringBefore(':').substringBefore('?')
                CodeRead(CodeKind.SMS, raw, mapOf("phone" to number, "text" to decode(if ("body=" in rest) rest.substringAfter("body=").substringBefore('&') else rest.substringAfter(':', ""))))
            }
            low.startsWith("mailto:") -> { val rest = raw.substring(7); val q = query(rest.substringAfter('?', "")); CodeRead(CodeKind.EMAIL, raw, mapOf("to" to decode(rest.substringBefore('?')), "subject" to q["subject"].orEmpty(), "text" to q["body"].orEmpty())) }
            low.startsWith("matmsg:") -> { val f = fields(raw.substring(7)); CodeRead(CodeKind.EMAIL, raw, mapOf("to" to f["TO"].orEmpty(), "subject" to f["SUB"].orEmpty(), "text" to f["BODY"].orEmpty())) }
            low.startsWith("geo:") -> { val rest = raw.substring(4); val at = rest.substringBefore('?').split(','); CodeRead(CodeKind.PLACE, raw, mapOf("lat" to at.getOrElse(0) { "" }, "lon" to at.getOrElse(1) { "" }, "name" to query(rest.substringAfter('?', ""))["q"].orEmpty())) }
            low.startsWith("market://") || low.startsWith("https://play.google.com/store/apps") -> CodeRead(CodeKind.APP, raw, mapOf("id" to (query(raw.substringAfter('?', ""))["id"] ?: "")))
            // The codes of banks and mobile banking (EMVCo) begin with 0002 and end with a check number in field 63
            low.startsWith("0002") && raw.length > 40 && Regex("6304[0-9A-Fa-f]{4}$").containsMatchIn(raw) -> CodeRead(CodeKind.MONEY, raw, mapOf("name" to emv(raw)["59"].orEmpty(), "city" to emv(raw)["60"].orEmpty()))
            low.startsWith("upi:") || low.startsWith("bitcoin:") || low.startsWith("ethereum:") -> CodeRead(CodeKind.MONEY, raw, mapOf("name" to query(raw.substringAfter('?', ""))["pn"].orEmpty()))
            low.startsWith("http://") || low.startsWith("https://") -> CodeRead(CodeKind.LINK, raw, mapOf("url" to raw))
            !raw.contains(Regex("\\s")) && Regex("^(www\\.)?[a-zA-Z0-9][a-zA-Z0-9-]*(\\.[a-zA-Z0-9-]+)*\\.[a-zA-Z]{2,12}([/?#].*)?$").matches(raw) && !Regex("\\.(txt|pdf|jpg|png|doc)$").containsMatchIn(low) -> CodeRead(CodeKind.LINK, raw, mapOf("url" to "http://$raw"))
            Regex("^\\+?[0-9][0-9 ()-]{8,17}$").matches(raw) && raw.count { it.isDigit() } in 10..15 && (raw.startsWith("+") || raw.startsWith("01") || raw.startsWith("00")) -> CodeRead(CodeKind.PHONE, raw, mapOf("phone" to raw))
            else -> CodeRead(CodeKind.TEXT, raw)
        }
    }

    private fun decode(s: String): String = try { URLDecoder.decode(s.replace("+", "%2B"), "UTF-8") } catch (ex: Exception) { s }
    internal fun query(q: String): Map<String, String> = q.substringBefore('#').split('&').filter { it.isNotEmpty() }.associate { p -> p.substringBefore('=').lowercase() to try { URLDecoder.decode(p.substringAfter('=', ""), "UTF-8") } catch (ex: Exception) { p.substringAfter('=', "") } }

    /** "T:WPA;S:Home;P:a\;b;;" by its letters; a backslash keeps the next sign as it is. */
    private fun fields(s: String): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        val now = StringBuilder()
        var key: String? = null
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c == '\\' && i + 1 < s.length -> { now.append(s[i + 1]); i++ }
                c == ':' && key == null -> { key = now.toString().trim().uppercase(); now.clear() }
                c == ';' -> { if (key != null && key.isNotEmpty() && key !in out) out[key] = now.toString(); key = null; now.clear() }
                else -> now.append(c)
            }
            i++
        }
        if (key != null && key.isNotEmpty() && key !in out) out[key] = now.toString()
        return out.mapValues { (_, v) -> if (v.length > 1 && v.first() == '"' && v.last() == '"') v.substring(1, v.length - 1) else v }
    }

    /** Lines of a card or event; a line that begins with a blank belongs to the one before it. */
    private fun lines(raw: String): List<Pair<String, String>> {
        val l = ArrayList<String>()
        raw.replace("\r\n", "\n").replace('\r', '\n').split('\n').forEach { if ((it.startsWith(" ") || it.startsWith("\t")) && l.isNotEmpty()) l[l.size - 1] = l.last() + it.substring(1) else l.add(it) }
        return l.filter { ':' in it }.map { val head = it.substringBefore(':'); head.substringBefore(';').substringAfterLast('.').uppercase() to soft(it.substringAfter(':'), "QUOTED-PRINTABLE" in head.uppercase()) }
    }
    private fun soft(s: String, quoted: Boolean): String {
        val t = if (!quoted) s else { val b = java.io.ByteArrayOutputStream(); var i = 0; while (i < s.length) { if (s[i] == '=' && i + 2 < s.length) { val v = s.substring(i + 1, i + 3).toIntOrNull(16); if (v != null) { b.write(v); i += 3; continue } }; b.write(s[i].toString().toByteArray()); i++ }; b.toString("UTF-8") }
        return t.replace("\\n", "\n").replace("\\N", "\n").replace("\\,", ",").replace("\\;", ";").replace("\\\\", "\\").trim()
    }

    private fun card(raw: String): Map<String, String> {
        val l = lines(raw)
        fun all(k: String) = l.filter { it.first == k }.map { it.second }.filter { it.isNotBlank() }
        val n = all("N").firstOrNull().orEmpty().split(';').map { it.trim() }
        return mapOf(
            "name" to (all("FN").firstOrNull() ?: listOf(n.getOrElse(1) { "" }, n.getOrElse(0) { "" }).filter { it.isNotEmpty() }.joinToString(" ")), "phone" to all("TEL").joinToString(", ") { it.removePrefix("tel:") }, "email" to all("EMAIL").firstOrNull().orEmpty(),
            "company" to all("ORG").firstOrNull().orEmpty().split(';').filter { it.isNotBlank() }.joinToString(", "), "job" to all("TITLE").firstOrNull().orEmpty(), "web" to all("URL").firstOrNull().orEmpty(), "address" to all("ADR").firstOrNull().orEmpty().split(';').filter { it.isNotBlank() }.joinToString(", ") { it.trim() }, "note" to all("NOTE").firstOrNull().orEmpty(),
        )
    }

    private fun event(raw: String): Map<String, String> {
        val l = lines(raw)
        fun one(k: String) = l.firstOrNull { it.first == k }?.second.orEmpty()
        return mapOf("title" to one("SUMMARY"), "start" to one("DTSTART"), "end" to one("DTEND"), "place" to one("LOCATION"), "note" to one("DESCRIPTION"))
    }

    /** "20270108T200000" or "...Z": the moment as year, month, day, minute of the day (-1 = the whole day) and true when it is world time. */
    fun moment(s: String): IntArray? { val m = Regex("^(\\d{4})(\\d{2})(\\d{2})(?:T(\\d{2})(\\d{2})\\d{0,2}(Z?))?").find(s.trim()) ?: return null; val g = m.groupValues; return intArrayOf(g[1].toInt(), g[2].toInt(), g[3].toInt(), if (g[4].isEmpty()) -1 else g[4].toInt() * 60 + g[5].toInt(), if (g[6] == "Z") 1 else 0) }

    private fun emv(s: String): Map<String, String> { val out = LinkedHashMap<String, String>(); var i = 0; while (i + 4 <= s.length) { val n = s.substring(i + 2, i + 4).toIntOrNull() ?: break; if (i + 4 + n > s.length) break; out[s.substring(i, i + 2)] = s.substring(i + 4, i + 4 + n); i += 4 + n }; return out }
}

/** What can be seen from an address alone. It does not say that the page behind it is safe. */
class LinkCheck(raw: String) {
    private val at = if ("://" in raw) raw else "http://$raw"
    val url: String = at.trim()
    val https: Boolean = url.startsWith("https://", ignoreCase = true)
    private val rest = url.substringAfter("://")
    private val site = rest.substringBefore('/').substringBefore('?').substringBefore('#')
    val host: String = site.substringAfterLast('@').substringBefore(':').lowercase().removePrefix("www.")
    /** The part of the name that is bought: example.com of shop.example.com, or example.com.bd. */
    val main: String = run { val p = host.split('.'); if (p.size > 2 && p.last().length == 2 && p[p.size - 2] in setOf("com", "co", "gov", "edu", "org", "net", "ac", "mil", "info")) p.takeLast(3).joinToString(".") else if (p.size > 2 && p.any { c -> c.any { !it.isDigit() } }) p.takeLast(2).joinToString(".") else host }
    val path: String = rest.drop(site.length).substringBefore('?').substringBefore('#')
    private val pairs: List<String> = rest.substringAfter('?', "").substringBefore('#').split('&').filter { it.isNotEmpty() }
    private fun isTrack(p: String): Boolean = p.substringBefore('=').lowercase().let { it.startsWith("utm_") || it in TRACKS }
    val tracks: List<String> = pairs.filter { isTrack(it) }
    /** The rest of the question part, without what is only there to follow the visitor. */
    val asks: List<String> = pairs.filter { !isTrack(it) }
    val clean: String = url.substringBefore('?').substringBefore('#') + (if (asks.isEmpty()) "" else "?" + asks.joinToString("&")) + (if ('#' in url) "#" + url.substringAfter('#') else "")
    /** No letters of other alphabets, no 0 for o or 1 for l between letters, no number instead of a name, no name before an @. */
    val plainName: Boolean = host.all { it.code < 128 } && !host.contains("xn--") && '@' !in site && !Regex("[a-z][01][a-z]|[a-z][01]{1,2}[a-z]").containsMatchIn(host.substringBeforeLast('.')) && !Regex("^[0-9.]+$").matches(host)
    val short: Boolean = main in SHORT || host in SHORT
    val file: Boolean = Regex("\\.(apk|xapk|apks|zip|rar|7z|exe|msi|dmg|jar|bat|scr|iso)$", RegexOption.IGNORE_CASE).containsMatchIn(path)
    val good: Int = listOf(https, plainName, !short, !file, tracks.isEmpty()).count { it }

    private companion object {
        val TRACKS = setOf("fbclid", "gclid", "igshid", "igsh", "mc_eid", "mc_cid", "yclid", "dclid", "msclkid", "ttclid", "twclid", "_ga", "ref_src", "spm", "gbraid", "wbraid", "srsltid", "_hsenc", "_hsmi", "vero_id", "oly_anon_id")
        val SHORT = setOf("bit.ly", "t.co", "goo.gl", "tinyurl.com", "is.gd", "ow.ly", "buff.ly", "cutt.ly", "rb.gy", "rebrand.ly", "shorturl.at", "t.ly", "tiny.cc", "s.id", "bl.ink", "qr.io", "qrco.de", "shorte.st", "adf.ly", "lnkd.in", "fb.me", "v.gd", "soo.gd", "bit.do", "short.io", "qr.page", "me-qr.com", "scnv.io", "l.ead.me")
    }
}

/** The text of a new code for each kind of the page. */
object QrMake {
    const val WEB = 0; const val TEXT = 1; const val WIFI = 2; const val ANSWER = 3; const val CARD = 4; const val PHONE = 5; const val SMS = 6; const val WHATSAPP = 7; const val EMAIL = 8; const val SOCIAL = 9
    const val PLACE = 10; const val EVENT = 11; const val APP = 12; const val NOTE = 13; const val EAN = 14; const val STORE = 15
    val NETS = listOf("Facebook", "YouTube", "Instagram", "TikTok", "LinkedIn", "X", "Telegram", "Messenger")
    private val NET_URL = listOf("https://www.facebook.com/", "https://www.youtube.com/@", "https://www.instagram.com/", "https://www.tiktok.com/@", "https://www.linkedin.com/in/", "https://x.com/", "https://t.me/", "https://m.me/")

    private fun esc(s: String) = s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace(":", "\\:").replace("\"", "\\\"")
    private fun line(s: String) = s.trim().replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n")
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
    private fun digits(s: String): String = s.map { if (it in '০'..'৯') '0' + (it - '০') else it }.joinToString("")

    /** A number with its country: 01700-000000 becomes +8801700000000 with [dial] 880. Short numbers such as 999 stay. */
    fun phone(s: String, dial: String): String {
        val d = digits(s).filter { it.isDigit() || it == '+' }
        return when { d.startsWith("+") -> "+" + d.filter { it.isDigit() }; d.startsWith("00") -> "+" + d.drop(2); d.startsWith("0") && d.length in 9..12 -> "+" + dial + d.drop(1); else -> d }
    }

    fun link(s: String): String { val t = s.trim(); return if (t.isEmpty() || "://" in t || Regex("^(mailto|tel|sms|smsto|geo|market):", RegexOption.IGNORE_CASE).containsMatchIn(t)) t else "https://$t" }

    /** [f] holds what was typed, by name. The answer is empty while the most important box is empty. */
    fun payload(kind: Int, f: Map<String, String>, dial: String = "880"): String {
        fun g(k: String) = f[k].orEmpty().trim()
        return when (kind) {
            WEB -> link(g("url"))
            WIFI -> if (g("name").isEmpty()) "" else { val sec = g("sec").toIntOrNull() ?: 0; "WIFI:T:" + listOf("WPA", "SAE", "WEP", "nopass")[sec.coerceIn(0, 3)] + ";S:" + esc(f["name"].orEmpty().trim()) + ";" + (if (sec == 3) "" else "P:" + esc(f["pass"].orEmpty()) + ";") + (if (g("hidden") == "1") "H:true;" else "") + ";" }
            CARD -> if (g("name").isEmpty() && g("phone").isEmpty()) "" else {
                val name = g("name")
                val last = name.substringAfterLast(' ', "")
                listOfNotNull(
                    "BEGIN:VCARD", "VERSION:3.0", "N:" + line(if (last.isEmpty()) "" else last) + ";" + line(if (last.isEmpty()) name else name.substringBeforeLast(' ')), "FN:" + line(name.ifEmpty { g("phone") }), g("company").takeIf { it.isNotEmpty() }?.let { "ORG:" + line(it) }, g("job").takeIf { it.isNotEmpty() }?.let { "TITLE:" + line(it) },
                    g("phone").takeIf { it.isNotEmpty() }?.let { "TEL:" + phone(it, dial) }, g("email").takeIf { it.isNotEmpty() }?.let { "EMAIL:$it" }, g("web").takeIf { it.isNotEmpty() }?.let { "URL:" + link(it) }, g("address").takeIf { it.isNotEmpty() }?.let { "ADR:;;" + line(it) + ";;;;" }, "END:VCARD",
                ).joinToString("\n")
            }
            PHONE -> if (g("phone").isEmpty()) "" else "tel:" + phone(g("phone"), dial)
            SMS -> if (g("phone").isEmpty()) "" else "SMSTO:" + phone(g("phone"), dial) + ":" + g("text")
            WHATSAPP -> if (g("phone").isEmpty()) "" else "https://wa.me/" + phone(g("phone"), dial).removePrefix("+") + if (g("text").isEmpty()) "" else "?text=" + enc(g("text"))
            EMAIL -> if (g("to").isEmpty()) "" else "mailto:" + g("to") + listOfNotNull(g("subject").takeIf { it.isNotEmpty() }?.let { "subject=" + enc(it) }, g("text").takeIf { it.isNotEmpty() }?.let { "body=" + enc(it) }).joinToString("&").let { if (it.isEmpty()) "" else "?$it" }
            SOCIAL -> { val h = g("name"); if (h.isEmpty()) "" else if ("://" in h || Regex("^(www\\.|m\\.)?[a-z]+\\.(com|me)/").containsMatchIn(h)) link(h) else NET_URL[(g("net").toIntOrNull() ?: 0).coerceIn(0, NET_URL.size - 1)] + h.removePrefix("@").replace(" ", "") }
            PLACE -> if (g("lat").isNotEmpty() && g("lon").isNotEmpty()) "https://maps.google.com/?q=" + digits(g("lat")) + "," + digits(g("lon")) else if (g("place").isEmpty()) "" else if ("://" in g("place")) g("place") else "https://www.google.com/maps/search/?api=1&query=" + enc(g("place"))
            EVENT -> if (g("title").isEmpty()) "" else listOfNotNull("BEGIN:VCALENDAR", "VERSION:2.0", "BEGIN:VEVENT", "SUMMARY:" + line(g("title")), "DTSTART:" + g("start"), g("end").takeIf { it.isNotEmpty() }?.let { "DTEND:$it" }, g("place").takeIf { it.isNotEmpty() }?.let { "LOCATION:" + line(it) }, g("note").takeIf { it.isNotEmpty() }?.let { "DESCRIPTION:" + line(it) }, "END:VEVENT", "END:VCALENDAR").joinToString("\n")
            APP -> { val a = g("app"); if (a.isEmpty()) "" else if ("://" in a) a else if (Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$").matches(a) && !a.lowercase().let { it.endsWith(".com") || it.startsWith("www.") || it.endsWith(".net") || it.endsWith(".org") }) "https://play.google.com/store/apps/details?id=$a" else if ('.' in a && ' ' !in a) link(a) else "https://play.google.com/store/search?c=apps&q=" + enc(a) }
            EAN -> digits(g("number")).filter { it.isDigit() }.let { if (it.length == 12) it + Bars.check(it) else it }
            STORE -> g("code")
            else -> f["text"].orEmpty()
        }
    }
}
