package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDate

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples L3, L5, L6): what is made of a text that was read from a picture: sums with their steps, phone numbers and dates,
// and the shop, the things and the total of a receipt. No Android here.
// ---------------------------------------------------------------------------------------------

/** One sum of a page. [written] is the answer that stood behind the equals sign, [value] the right one. */
class ScanSum(val text: String, val value: BigDecimal, val written: BigDecimal?) { val right: Boolean get() = written != null && written.compareTo(value) == 0 }

object ScanMath {
    class Step(val text: String, val value: BigDecimal)

    private fun num(v: BigDecimal): String = v.setScale(6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

    /** All lines of [raw] that are sums; a lone number is none. */
    fun sums(raw: String): List<ScanSum> = raw.lines().mapNotNull { line -> sum(line) }

    fun sum(line: String): ScanSum? {
        val left = ScanClean.clean(line)
        if (left.count { it.isDigit() } < 2 || left.none { it in "+−×÷^√%!" || it.isLetter() } || left.last() in "+−×÷^") return null
        // A phone number or a date with dashes is no sum
        if (Regex("^0\\d{4,}−\\d{5,}$|^\\d{1,2}[−÷]\\d{1,2}[−÷]\\d{2,4}$").matches(left)) return null
        val v = try { Evaluator.evaluate(left) } catch (ex: Exception) { null } ?: return null
        val said = if ('=' in line) ScanClean.clean(line.substringAfter('=').substringAfterLast('=')).replace('−', '-').toBigDecimalOrNull() else null
        return ScanSum(pretty(left), v.setScale(10, RoundingMode.HALF_UP).stripTrailingZeros(), said)
    }

    /** With a blank on both sides of each sign. */
    fun pretty(s: String): String = Regex("\\s*([+−×÷])\\s*").replace(s) { " " + it.groupValues[1] + " " }.replace(Regex("(^|\\() − "), "$1−").trim()

    /** How the answer comes, one sign after the other; empty when the sum has roots, powers or functions. */
    fun steps(text: String): List<Step> {
        val t = text.replace(" ", "")
        if (t.any { it !in "0123456789.+−×÷()" }) return emptyList()
        val out = ArrayList<Step>()
        var at = 0
        fun work(a: BigDecimal, o: Char, b: BigDecimal): BigDecimal { val v = when (o) { '+' -> a + b; '−' -> a - b; '×' -> a * b; else -> a.divide(b, MathContext(20)) }; out.add(Step(num(a).replace('-', '−') + " $o " + num(b).let { if (it.startsWith("-")) "(−${it.drop(1)})" else it }, v)); return v }
        fun sum(): BigDecimal {
            fun factor(): BigDecimal {
                if (at < t.length && t[at] == '−') { at++; return factor().negate() }
                if (at < t.length && t[at] == '(') { at++; val v = sum(); if (at < t.length && t[at] == ')') at++ else throw IllegalArgumentException(); return v }
                val from = at
                while (at < t.length && (t[at].isDigit() || t[at] == '.')) at++
                return t.substring(from, at).toBigDecimal()
            }
            fun product(): BigDecimal { var v = factor(); while (at < t.length && t[at] in "×÷(") { val o = if (t[at] == '(') '×' else t[at++]; v = work(v, o, factor()) }; return v }
            var v = product()
            while (at < t.length && t[at] in "+−") { val o = t[at++]; v = work(v, o, product()) }
            return v
        }
        return try { sum(); if (at != t.length || out.size > 12) emptyList() else out } catch (ex: Exception) { emptyList() }
    }
}

/** Something useful inside a text. [kind] 0 phone number, 1 date, 2 email, 3 address of a site; [value] is ready to use (a date as 2027-01-10). [last] a last day for something. */
class Found(val kind: Int, val text: String, val value: String, val last: Boolean = false)

object TextFind {
    private val MONTHS = listOf(
        listOf("জানুয়ারি", "জানুয়ারী", "january", "jan"), listOf("ফেব্রুয়ারি", "ফেব্রুয়ারী", "february", "feb"), listOf("মার্চ", "march", "mar"), listOf("এপ্রিল", "april", "apr"), listOf("মে", "may"), listOf("জুন", "june", "jun"), listOf("জুলাই", "july", "jul"), listOf("আগস্ট", "আগষ্ট", "august", "aug"),
        listOf("সেপ্টেম্বর", "september", "sept", "sep"), listOf("অক্টোবর", "october", "oct"), listOf("নভেম্বর", "november", "nov"), listOf("ডিসেম্বর", "december", "dec"),
    ).map { l -> l.map { NoteSum.nfc(it) } }
    private fun en(s: String): String = s.map { if (it in '০'..'৯') '0' + (it - '০') else it }.joinToString("")
    private val PHONE = Regex("(?<![\\d.])(\\+?\\d[\\d -]{8,16}\\d)(?![\\d.])")
    private val EMAIL = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}")
    private val SITE = Regex("(https?://[^\\s]+|www\\.[^\\s]+\\.[a-z]{2,}[^\\s]*)", RegexOption.IGNORE_CASE)
    private val DATE = Regex("(?<!\\d)(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{4}|\\d{2})(?!\\d)")
    private val LAST = listOf("মধ্যে", "শেষ", "জমা", "আগে", "deadline", "last date", "due", "before", "within", "by ", "until", "expires", "expiry", "মেয়াদ").map { NoteSum.nfc(it) }

    /** [today] is for dates without a year: the next such day. */
    fun all(text0: String, today: LocalDate): List<Found> {
        val text = NoteSum.nfc(text0)
        val plain = en(text)
        val out = ArrayList<Found>()
        PHONE.findAll(plain).forEach { m ->
            val d = m.value.filter { it.isDigit() || it == '+' }
            val n = d.count { it.isDigit() }
            // Phone numbers of Bangladesh, or with a country in front; not a date or an account number
            if ((d.startsWith("01") && n == 11) || (d.startsWith("+") && n in 10..15) || (d.startsWith("8801") && n == 13) || (d.startsWith("0") && n in 9..11 && ('-' in m.value || ' ' in m.value))) out.add(Found(0, text.substring(m.range).trim(), d))
        }
        EMAIL.findAll(text).forEach { out.add(Found(2, it.value, it.value)) }
        SITE.findAll(text).forEach { m -> val s = m.value.trimEnd('.', ',', ')', '।', ';'); out.add(Found(3, s, if (s.startsWith("www", ignoreCase = true)) "https://$s" else s)) }
        fun near(r: IntRange): Boolean { val p = text.substring((r.first - 26).coerceAtLeast(0), (r.last + 30).coerceAtMost(text.length)).lowercase(); return LAST.any { it in p } }
        DATE.findAll(plain).forEach { m ->
            val (a, b, y0) = m.destructured
            val y = y0.toInt().let { if (it < 100) 2000 + it else it }
            // Day first, as it is written here; the other way only when it cannot be a day
            val d = date(y, b.toInt(), a.toInt()) ?: date(y, a.toInt(), b.toInt())
            if (d != null && y in 1950..2100) out.add(Found(1, text.substring(m.range), d.toString(), near(m.range)))
        }
        val low = plain.lowercase()
        MONTHS.forEachIndexed { i, names ->
            val name = names.joinToString("|") { Regex.escape(it) }
            Regex("(?<!\\d)(\\d{1,2})(?:st|nd|rd|th|ই|শে|লা|রা|ঠা)?\\s+(?:$name)(?![a-z])(?:[a-zঀ-৿]*)?,?(?:\\s+(\\d{4}))?").findAll(low).forEach { m -> add(out, text, m.range, m.groupValues[2], i + 1, m.groupValues[1].toInt(), today, near(m.range)) }
            Regex("(?<![a-z])(?:$name)\\.?\\s+(\\d{1,2})(?:st|nd|rd|th)?(?!\\d)(?:,?\\s+(\\d{4}))?").findAll(low).forEach { m -> if (out.none { it.kind == 1 && it.text.isNotEmpty() && text.indexOf(it.text).let { p -> p >= 0 && p <= m.range.first && p + it.text.length >= m.range.first } }) add(out, text, m.range, m.groupValues[2], i + 1, m.groupValues[1].toInt(), today, near(m.range)) }
        }
        return out.distinctBy { it.kind to it.value }.sortedBy { it.kind }
    }
    private fun date(y: Int, m: Int, d: Int): LocalDate? = try { LocalDate.of(y, m, d) } catch (ex: Exception) { null }
    private fun add(out: ArrayList<Found>, text: String, at: IntRange, year: String, month: Int, day: Int, today: LocalDate, last: Boolean) {
        val d = if (year.isNotEmpty()) date(year.toInt(), month, day) else date(today.year, month, day)?.let { if (it.isBefore(today)) date(today.year + 1, month, day) else it }
        if (d != null) out.add(Found(1, text.substring(at).trim().trimEnd(','), d.toString(), last))
    }
}

/** A receipt: the shop, the day (or null), what was bought, and the total. [other] is VAT, discount and the like (below zero takes away). */
class Receipt(val shop: String, val day: LocalDate?, val items: List<Pair<String, BigDecimal>>, val other: BigDecimal, val total: BigDecimal?) {
    val sum: BigDecimal get() = items.fold(BigDecimal.ZERO) { a, b -> a + b.second }
    /** Do the things come to the total? */
    val fits: Boolean get() = total != null && items.isNotEmpty() && ((sum + other) - total).abs() < BigDecimal("0.06")
}

object ReceiptRead {
    private val TOTAL = listOf("grand total", "net total", "net payable", "total payable", "amount payable", "net amount", "total amount", "total", "payable", "সর্বমোট", "মোট", "প্রদেয়").map { NoteSum.nfc(it) }
    private val PART = listOf("sub total", "subtotal", "sub-total", "উপমোট", "total item", "total qty", "item total").map { NoteSum.nfc(it) }
    private val PLUS = listOf("vat", "tax", "service", "charge", "sd ", "ভ্যাট", "কর ").map { NoteSum.nfc(it) }
    private val MINUS = listOf("discount", "less", "ছাড়", "saving").map { NoteSum.nfc(it) }
    private val SKIP = listOf("cash", "change", "paid", "tender", "card", "bkash", "nagad", "visa", "due", "balance", "invoice", "bill no", "phone", "tel", "mobile", "bin", "mushak", "counter", "cashier", "time", "date", "ref", "point", "নগদ", "ফেরত", "ফোন", "মোবাইল", "তারিখ", "রসিদ নং").map { NoteSum.nfc(it) }
    private val AMOUNT = Regex("(-?\\d{1,3}(?:,\\d{2,3})+(?:\\.\\d{1,2})?|-?\\d+(?:\\.\\d{1,2})?)\\s*(?:/-|tk\\.?|টাকা|৳)?\\s*$", RegexOption.IGNORE_CASE)

    fun read(raw: String, today: LocalDate): Receipt {
        val lines = NoteSum.nfc(raw).lines().map { it.trim() }.filter { it.isNotEmpty() }
        val plain = lines.map { l -> l.map { if (it in '০'..'৯') '0' + (it - '০') else it }.joinToString("") }
        val day = TextFind.all(raw, today).firstOrNull { it.kind == 1 }?.let { try { LocalDate.parse(it.value) } catch (ex: Exception) { null } }?.takeIf { !it.isAfter(today.plusDays(1)) }
        val shop = lines.take(6).firstOrNull { l -> l.count { it.isLetter() } >= 3 && l.count { it.isDigit() } <= 2 && SKIP.none { l.lowercase().startsWith(it) } && !l.lowercase().let { "receipt" in it || "invoice" in it || "welcome" in it || "রসিদ" in it } }.orEmpty()
        val items = ArrayList<Pair<String, BigDecimal>>()
        var other = BigDecimal.ZERO
        var total: BigDecimal? = null
        var strong = 99
        plain.forEachIndexed { i, l ->
            val low = l.lowercase()
            val m = AMOUNT.find(l) ?: return@forEachIndexed
            val v = m.groupValues[1].replace(",", "").toBigDecimalOrNull() ?: return@forEachIndexed
            val name = lines[i].let { s -> s.substring(0, m.range.first.coerceAtMost(s.length)) }.trim().trimEnd(':', '-', '.', '=', '৳').trim()
            val at = TOTAL.indexOfFirst { it in low }
            when {
                PART.any { it in low } -> Unit
                // "Grand total" counts more than "total"
                at >= 0 && name.isNotEmpty() -> if (at <= strong) { strong = at; total = v }
                MINUS.any { it in low } -> other -= v.abs()
                PLUS.any { it in "$low " } && total == null -> other += v
                SKIP.any { it in low } || TextFind.all(l, today).isNotEmpty() -> Unit
                total == null && name.count { it.isLetter() } >= 2 && v.signum() > 0 && v < BigDecimal(1_000_000) -> items.add(tidy(name, v) to v)
            }
        }
        return Receipt(shop.trim(), day, items, other, total ?: if (items.isNotEmpty()) items.fold(BigDecimal.ZERO) { a, b -> a + b.second } + other else null)
    }

    /** "Rice 5 kg 2 x 185.00" without the price of one: the name and how much. */
    private fun tidy(name: String, v: BigDecimal): String {
        val m = Regex("^(.*?[^\\d\\s].*?)\\s+(\\d+(?:\\.\\d+)?)\\s*[xX×*@]\\s*(\\d+(?:\\.\\d+)?)$").find(name) ?: Regex("^(.*?[^\\d\\s].*?)\\s+(\\d+(?:\\.\\d+)?)\\s+(\\d+(?:\\.\\d+)?)$").find(name) ?: return name
        val a = m.groupValues[2].toBigDecimal()
        val b = m.groupValues[3].toBigDecimal()
        return if ((a * b - v).abs() < BigDecimal("0.06")) { val n = if (a < b || a.stripTrailingZeros().scale() > 0) a else b; m.groupValues[1].trim() + if (n.compareTo(BigDecimal.ONE) == 0) "" else " × " + n.stripTrailingZeros().toPlainString() } else name
    }
}
