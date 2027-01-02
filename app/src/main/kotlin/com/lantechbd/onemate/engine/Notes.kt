package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.Normalizer

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples K1 to K8): what a note is, how it is saved, the sums inside it, the search and the templates. No Android here.
// ---------------------------------------------------------------------------------------------

/** The kinds of a part of a note. */
object NoteKind { const val TEXT = 0; const val HEAD = 1; const val BULLET = 2; const val TASK = 3; const val SUM = 4; const val PHOTO = 5 }

/** A stretch of a text from [from] up to but not with [to]; [style] 1 bold, 2 slanted, 4 yellow, or several of them added. */
data class NoteMark(val from: Int, val to: Int, val style: Int)

/** One part: some lines of text, a heading, a point, a task, a sum or a photo. */
data class NoteBlock(val kind: Int, val text: String = "", val marks: List<NoteMark> = emptyList(), val done: Boolean = false, val photo: Long = 0L)

/**
 * A note. [type] 0 text, 1 a list of tasks, 2 a calculation. [remind] is the time of its reminder (ms, 0 = none), [event] the entry in the
 * calendar that stands for it (0 = none), [weekly] a list whose ticks go away every week and [week] the week they went last.
 * [gone] is when it was moved to the Recycle Bin, or 0.
 */
data class NoteDoc(
    val id: Long, val type: Int = 0, val title: String = "", val blocks: List<NoteBlock> = emptyList(), val folder: Int = 0, val pinned: Boolean = false, val locked: Boolean = false,
    val made: Long = 0L, val changed: Long = 0L, val remind: Long = 0L, val event: Long = 0L, val weekly: Boolean = false, val week: Long = 0L, val gone: Long = 0L,
) {
    val blank: Boolean get() = title.isBlank() && blocks.all { it.text.isBlank() && it.photo == 0L }
    val tasks: List<NoteBlock> get() = blocks.filter { it.kind == NoteKind.TASK && it.text.isNotBlank() }
    val photos: List<Long> get() = blocks.filter { it.kind == NoteKind.PHOTO && it.photo > 0L }.map { it.photo }
}

/** A folder; [ink] is the place of its colour in the list of the page. */
data class NoteFolder(val id: Int, val name: String, val ink: Int)

object NoteCodec {
    fun row(n: NoteDoc): String = SavedRow.row(
        n.id, n.type, n.title, n.folder, n.pinned, n.locked, n.made, n.changed, n.remind, n.event, n.weekly, n.week, n.gone,
        n.blocks.joinToString("\n") { b -> SavedRow.row(b.kind, b.text, b.marks.joinToString(",") { "${it.from}-${it.to}-${it.style}" }, b.done, b.photo) },
    )

    fun read(line: String): NoteDoc? {
        val c = SavedCells(line)
        val id = c.long(0)
        if (id == 0L) return null
        val blocks = c.text(13).split('\n').filter { it.isNotEmpty() }.map { SavedCells(it) }.map { b ->
            val text = b.text(1)
            NoteBlock(b.int(0), text, b.text(2).split(',').mapNotNull { m -> m.split('-').mapNotNull { it.toIntOrNull() }.takeIf { it.size == 3 && it[0] in 0 until it[1] && it[1] <= text.length }?.let { NoteMark(it[0], it[1], it[2]) } }, b.on(3), b.long(4))
        }
        return NoteDoc(id, c.int(1), c.text(2), blocks, c.int(3), c.on(4), c.on(5), c.long(6), c.long(7), c.long(8), c.long(9), c.on(10), c.long(11), c.long(12))
    }
}

/** Bold, slanted and yellow parts while the text around them changes. */
object NoteMarks {
    const val BOLD = 1
    const val SLANT = 2
    const val YELLOW = 4

    private fun mask(length: Int, marks: List<NoteMark>): IntArray { val m = IntArray(length); marks.forEach { k -> for (i in k.from.coerceAtLeast(0) until k.to.coerceAtMost(length)) m[i] = m[i] or k.style }; return m }

    private fun of(m: IntArray): List<NoteMark> {
        val out = ArrayList<NoteMark>()
        var i = 0
        while (i < m.size) { val s = m[i]; var j = i + 1; while (j < m.size && m[j] == s) j++; if (s != 0) out.add(NoteMark(i, j, s)); i = j }
        return out
    }

    /** The marks after [old] became [new]; [cursor] is where the cursor stands now and [typing] the style of letters that were typed. */
    fun shift(old: String, new: String, cursor: Int, marks: List<NoteMark>, typing: Int): List<NoteMark> {
        if (marks.isEmpty() && typing == 0) return marks
        val a = mask(old.length, marks)
        val grown = new.length - old.length
        // The cursor tells where letters came in; without that the same start and end of both texts do
        var head: Int
        var tail: Int
        if (grown > 0 && cursor >= grown && cursor <= new.length && new.startsWith(old.substring(0, cursor - grown)) && new.endsWith(old.substring(cursor - grown))) { head = cursor - grown; tail = old.length - head }
        else {
            head = 0
            val least = minOf(old.length, new.length)
            while (head < least && old[head] == new[head]) head++
            tail = 0
            while (tail < least - head && old[old.length - 1 - tail] == new[new.length - 1 - tail]) tail++
        }
        val b = IntArray(new.length) { i -> if (i < head) a[i] else if (i >= new.length - tail) a[i - new.length + old.length] else typing }
        return of(b)
    }

    /** Gives [style] to a stretch, or takes it away when all of it has it. */
    fun toggle(length: Int, marks: List<NoteMark>, from: Int, to: Int, style: Int): List<NoteMark> {
        val m = mask(length, marks)
        val range = from.coerceAtLeast(0) until to.coerceAtMost(length)
        val all = range.all { m[it] and style != 0 }
        for (i in range) m[i] = if (all) m[i] and style.inv() else m[i] or style
        return of(m)
    }

    /** The style of the letter before [at] (of the first letter at the very beginning). */
    fun at(marks: List<NoteMark>, at: Int): Int { val i = if (at > 0) at - 1 else 0; return marks.filter { i >= it.from && i < it.to }.fold(0) { s, m -> s or m.style } }

    /** The style that all letters from [from] to [to] have. */
    fun over(length: Int, marks: List<NoteMark>, from: Int, to: Int): Int { val m = mask(length, marks); return if (from >= to) at(marks, from) else (from until to.coerceAtMost(length)).fold(7) { s, i -> s and m[i] } }

    /** The marks of a piece of the text, counted from its beginning. */
    fun cut(marks: List<NoteMark>, from: Int, to: Int): List<NoteMark> = marks.mapNotNull { m -> val a = maxOf(m.from, from); val b = minOf(m.to, to); if (a < b) NoteMark(a - from, b - from, m.style) else null }

    fun moved(marks: List<NoteMark>, by: Int): List<NoteMark> = marks.map { NoteMark(it.from + by, it.to + by, it.style) }
}

/**
 * The sums of a note: "রং ১২ লিটার × ৪৫০" is 5400, "ব্রাশ ৬৫০" is 650, "ছাড় ৫%" takes 5% off the sum above it. A line that can be
 * understood in two ways gives no answer ("চিনি ২ কেজি", "১০-১২ জন", a date, a phone number).
 */
object NoteSum {
    /** [value] is what the line adds (or takes, below zero); [percent] belongs to the sum of the lines above it. */
    class Read(val value: BigDecimal? = null, val percent: BigDecimal? = null, val sum: Boolean = false)
    private val NOTHING = Read()

    private val MONEY = setOf("টাকা", "টাকার", "টাকায়", "টাকা।", "৳", "tk", "taka", "bdt", "rs", "rupee", "rupees", "usd", "dollar", "dollars", "$", "টাকাা", "পয়সা", "eur", "€", "£", "₹", "রুপি", "ডলার", "রিয়াল", "দিরহাম", "রিঙ্গিত").map { nfc(it) }.toSet()
    private val LESS = setOf("ছাড়", "ছাড়ে", "বাদ", "বাদে", "ডিসকাউন্ট", "discount", "less", "minus", "off", "rebate").map { nfc(it) }.toSet()
    private val MORE = setOf("ভ্যাট", "কর", "ট্যাক্স", "চার্জ", "সার্ভিস", "বাড়তি", "যোগ", "লাভ", "vat", "tax", "charge", "service", "tip", "tips", "extra", "plus", "markup", "profit", "gst").map { nfc(it) }.toSet()
    private val WHOLE = setOf("মোট", "সর্বমোট", "যোগফল", "total", "sum", "subtotal").map { nfc(it) }.toSet()
    private val ORDER = setOf("ম", "য়", "র্থ", "ষ্ঠ", "শে", "ই", "লা", "রা", "ঠা", "st", "nd", "rd", "th").map { nfc(it) }.toSet()
    private val OF = setOf("এর", "র", "of", "-এর").map { nfc(it) }.toSet()

    fun nfc(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFC)

    private const val NUM = 'n'
    private const val OP = 'o'
    private const val WORD = 'w'
    /** [unit] 0 none, 1 money, 2 another word; [glued] a number that hangs on a word with a hyphen; [space] a blank stands after the sign. */
    private class Tok(val kind: Char, val text: String, val num: BigDecimal? = null, var unit: Int = 0, var percent: Boolean = false, val glued: Boolean = false, val space: Boolean = false, val before: Boolean = false)

    private val DATE = Regex("(?<!\\d)\\d{1,2}[/.-]\\d{1,2}[/.-]\\d{2,4}(?!\\d)")
    private val TIME = Regex("(?<!\\d)\\d{1,2}:\\d{2}(?!\\d)")
    private val PHONE = Regex("(?<!\\d)(\\+?\\d{11,}|0\\d{3,5}[- ]?\\d{5,})(?!\\d)")
    private val COMMA = Regex("(?<![\\d.,])\\d{1,3}(?:,\\d{2,3})+(?![\\d,])")

    private fun tokens(line: String): List<Tok> {
        var s = nfc(line).map { if (it in '০'..'৯') '0' + (it - '০') else it }.joinToString("")
        s = COMMA.replace(s) { it.value.replace(",", "") }
        s = s.replace(Regex("(\\d)\\s*/-"), "$1 টাকা ")
        s = DATE.replace(s, " ~ "); s = TIME.replace(s, " ~ "); s = PHONE.replace(s, " ~ ")
        val out = ArrayList<Tok>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || (c == '.' && i + 1 < s.length && s[i + 1].isDigit() && (i == 0 || !s[i - 1].isLetterOrDigit())) -> {
                    var j = i
                    var dot = false
                    while (j < s.length && (s[j].isDigit() || (s[j] == '.' && !dot && j + 1 < s.length && s[j + 1].isDigit()))) { if (s[j] == '.') dot = true; j++ }
                    // 1st, 2nd, ১ম, ২য়: a word, not an amount
                    var k = j
                    while (k < s.length && (s[k].isLetter() || isSign(s[k]))) k++
                    if (k > j && s.substring(j, k).lowercase() in ORDER) { out.add(Tok(WORD, s.substring(i, k))); i = k; continue }
                    val glued = i > 1 && s[i - 1] == '-' && (s[i - 2].isLetter() || isSign(s[i - 2]))
                    out.add(Tok(NUM, s.substring(i, j), s.substring(i, j).toBigDecimal(), glued = glued))
                    i = j
                }
                c == '%' || c == '٪' -> { val last = out.lastOrNull(); if (last != null && last.kind == NUM) last.percent = true else out.add(Tok(WORD, "%")); i++ }
                c in "+-−–—×÷*/()=:" -> { out.add(Tok(OP, (when (c) { '−', '–', '—' -> '-'; '×' -> '*'; '÷' -> '/'; ':' -> ':'; else -> c }).toString(), space = i + 1 < s.length && s[i + 1].isWhitespace(), before = i == 0 || s[i - 1].isWhitespace())); i++ }
                c.isLetter() || c == '~' || c in "৳$€£₹" || isSign(c) -> {
                    // 3 x 4, 3x4: a sign, not a letter
                    val after = s.drop(i + 1).trimStart().firstOrNull()
                    if ((c == 'x' || c == 'X') && (i + 1 >= s.length || !s[i + 1].isLetter()) && after != null && after.isDigit() && out.lastOrNull()?.kind != OP && out.isNotEmpty() && (s[i - 1].isWhitespace() || s[i - 1].isDigit())) { out.add(Tok(OP, "*")); i++; continue }
                    var j = i + 1
                    if (c !in "৳$€£₹~") while (j < s.length && (s[j].isLetterOrDigit() || isSign(s[j]))) j++
                    out.add(Tok(WORD, s.substring(i, j).lowercase()))
                    i = j
                }
                else -> i++
            }
        }
        return out
    }

    /** Vowel signs and other marks that belong to the letter before them. */
    private fun isSign(c: Char): Boolean = Character.getType(c).let { it == Character.NON_SPACING_MARK.toInt() || it == Character.COMBINING_SPACING_MARK.toInt() } || c == '\u200C' || c == '\u200D'

    fun read(line: String): Read {
        if (line.none { it.isDigit() }) return NOTHING
        val all = tokens(line)
        if (all.none { it.kind == NUM }) return NOTHING
        val first = all.first { it.kind != OP }
        if (first.kind == WORD && first.text in WHOLE) return NOTHING
        // The word right after a number is its unit
        for (i in all.indices) if (all[i].kind == NUM && !all[i].percent) { val w = all.getOrNull(i + 1); if (w != null && w.kind == WORD && w.text !in OF) all[i].unit = if (w.text in MONEY) 1 else 2; val p = all.getOrNull(i - 1); if (all[i].unit == 0 && p != null && p.kind == WORD && p.text in MONEY) all[i].unit = 1 }
        val eq = all.indexOfFirst { it.kind == OP && it.text == "=" }
        if (eq >= 0) { val left = solve(all.subList(0, eq)); return if (left.value != null && left.sum) left else solve(all.subList(eq + 1, all.size).let { r -> if (r.any { it.kind == NUM }) r else return left }) }
        return solve(all)
    }

    private fun solve(all0: List<Tok>): Read {
        // "বাড়ি-২ ভাড়া ৮০০০": the number that hangs on a word is part of a name when another number follows
        val all = if (all0.count { it.kind == NUM } > 1) all0.filterIndexed { i, t -> !(t.kind == NUM && t.glued && all0.drop(i + 1).any { it.kind == NUM }) && !(t.kind == OP && t.text == "-" && all0.getOrNull(i + 1)?.glued == true && all0.drop(i + 2).any { it.kind == NUM }) } else all0
        val nums = all.filter { it.kind == NUM }
        if (nums.isEmpty()) return NOTHING
        val words = all.filter { it.kind == WORD }.map { it.text }
        val less = words.any { it in LESS }
        val more = words.any { it in MORE }
        if (nums.size == 1) {
            val n = nums[0]
            val at = all.indexOf(n)
            val sign = all.getOrNull(at - 1)?.takeIf { it.kind == OP && it.text in "+-" }
            // A dash with room on both sides only stands between a name and its amount
            val minus = sign?.text == "-" && (at == 1 || (sign.before && !sign.space))
            if (n.percent) return if (less || minus) Read(percent = n.num!!.negate()) else if (more || sign?.text == "+") Read(percent = n.num) else NOTHING
            if (n.unit == 2) return NOTHING
            val v = n.num!!
            return Read(value = if (minus || less) v.negate() else v)
        }
        // 5% of 1000, 1000-এর 5%
        if (nums.size == 2 && nums.count { it.percent } == 1 && words.any { it in OF } && all.none { it.kind == OP && it.text in "*/+" }) { val p = nums.first { it.percent }; val w = nums.first { !it.percent }; return Read(value = round(w.num!! * p.num!! / BigDecimal(100)), sum = true) }
        // Only numbers and signs are left; words between two numbers must come with a sign
        val line = ArrayList<Tok>()
        for (t in all) when (t.kind) {
            WORD -> if (t.text == "~") return NOTHING
            OP -> if (t.text == ":") { if (line.any { it.kind == NUM }) return NOTHING } else if (line.isEmpty() && t.text in "+-*/") { if (t.text == "-" && (t === all.first() || (t.before && !t.space))) line.add(t) } else line.add(t)
            else -> { if (line.lastOrNull()?.let { it.kind == NUM || it.text == ")" } == true) return NOTHING; line.add(t) }
        }
        while (line.isNotEmpty() && line.last().kind == OP && line.last().text != ")") line.removeAt(line.size - 1)
        // "চিনি ২ কেজি - ২৪০": an amount and its price with a dash between them
        if (nums.size == 2 && line.size == 3 && line[1].text == "-" && line[0].unit == 2) return if (line[2].unit == 2) NOTHING else Read(value = line[2].num)
        // "১০-১২ জন"
        for (i in 1 until line.size - 1) if (line[i].text == "-" && !line[i].space && !line[i].before && line[i - 1].kind == NUM && line[i + 1].kind == NUM && line[i - 1].num!! < line[i + 1].num!!) return NOTHING
        // Kilos plus kilos are no money; with a times sign one side must be a plain number or a price
        if (line.any { it.kind == OP && it.text in "+-" } && line.any { it.kind == NUM && it.unit == 2 } && line.none { it.kind == OP && it.text in "*/" }) return NOTHING
        if (line.none { it.kind == OP && it.text in "+-" } && nums.all { it.unit == 2 }) return NOTHING
        val p = Parser(line)
        val v = try { p.sum() } catch (ex: ArithmeticException) { null }
        if (v == null || p.at != line.size) return NOTHING
        return Read(value = round(if (less && v.signum() > 0) v.negate() else v), sum = true)
    }

    private fun round(v: BigDecimal): BigDecimal = v.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().let { if (it.scale() < 0) it.setScale(0) else it }

    private class Parser(val t: List<Tok>) {
        var at = 0
        private fun op(signs: String): String? = t.getOrNull(at)?.takeIf { it.kind == OP && it.text in signs && it.text.length == 1 }?.text?.also { at++ }
        fun sum(): BigDecimal? {
            var v = product() ?: return null
            while (true) {
                val o = op("+-") ?: return v
                val next = t.getOrNull(at)
                // 1000 + 5% means 5% of the 1000
                if (next?.kind == NUM && next.percent && t.getOrNull(at + 1)?.let { it.kind == OP && it.text in "*/" } != true) { at++; val part = v * next.num!! / BigDecimal(100); v = if (o == "+") v + part else v - part }
                else { val b = product() ?: return null; v = if (o == "+") v + b else v - b }
            }
        }
        private fun product(): BigDecimal? {
            var v = factor() ?: return null
            while (true) { val o = op("*/") ?: return v; val b = factor() ?: return null; v = if (o == "*") v * b else v.divide(b, MathContext(24)) }
        }
        private fun factor(): BigDecimal? {
            if (op("-") != null) return factor()?.negate()
            if (op("(") != null) { val v = sum(); return if (op(")") != null) v else null }
            val n = t.getOrNull(at)?.takeIf { it.kind == NUM } ?: return null
            at++
            return if (n.percent) n.num!! / BigDecimal(100) else n.num
        }
        private operator fun BigDecimal.div(o: BigDecimal): BigDecimal = this.divide(o, MathContext(24))
    }

    /** A line of the answer: [amount] what it gives, [before] the sum above it when a percentage follows for the first time. */
    class Row(val amount: BigDecimal?, val percent: Boolean, val before: BigDecimal?)
    class Sum(val rows: List<Row>, val total: BigDecimal, val count: Int)

    fun sum(lines: List<String>): Sum {
        var total = BigDecimal.ZERO
        var count = 0
        var told = false
        val rows = lines.map { l ->
            val r = read(l)
            if (r.percent != null && count > 0) { val before = if (!told && count > 1) total else null; told = true; val part = round(total.multiply(r.percent).divide(BigDecimal(100), MathContext(24))); total += part; Row(part, true, before) }
            else if (r.value != null) { total += r.value; count++; Row(r.value, false, null) } else Row(null, false, null)
        }
        return Sum(rows, total, count)
    }

    private val INCOME = setOf("আয়", "আয়।", "বেতন", "জমা", "income", "earnings", "salary", "in").map { nfc(it) }.toSet()
    private val COST = setOf("খরচ", "ব্যয়", "expense", "expenses", "cost", "costs", "spending", "out").map { nfc(it) }.toSet()

    /** All sums of a note: [rows] by the place of the block; [left] is true when there is an income part and a cost part, and [total] is what is left. */
    class Whole(val rows: Map<Int, Row>, val total: BigDecimal, val count: Int, val left: Boolean)

    fun whole(blocks: List<NoteBlock>): Whole {
        val rows = HashMap<Int, Row>()
        val parts = ArrayList<Pair<String, BigDecimal>>()
        var count = 0
        var head = ""
        var at = 0
        while (at <= blocks.size) {
            var end = at
            while (end < blocks.size && blocks[end].kind != NoteKind.HEAD) end++
            val here = (at until end).filter { blocks[it].kind == NoteKind.SUM }
            val s = sum(here.map { blocks[it].text })
            here.forEachIndexed { i, b -> rows[b] = s.rows[i] }
            if (s.count > 0) parts.add(head to s.total)
            count += s.count
            if (end >= blocks.size) break
            head = nfc(blocks[end].text).trim().trimEnd(':', '।').lowercase()
            at = end + 1
        }
        val income = parts.filter { p -> p.first.split(' ').any { it in INCOME } }
        val cost = parts.filter { p -> p !in income && p.first.split(' ').any { it in COST } }
        if (income.isNotEmpty() && cost.isNotEmpty()) return Whole(rows, income.fold(BigDecimal.ZERO) { a, b -> a + b.second } - parts.filter { it !in income }.fold(BigDecimal.ZERO) { a, b -> a + b.second }, count, true)
        return Whole(rows, parts.fold(BigDecimal.ZERO) { a, b -> a + b.second }, count, false)
    }

    /** The name in a line: what stands before the first number ("রং ১২ লিটার × ৪৫০" is "রং"), or the words after it. */
    fun name(line: String): String {
        val i = line.indexOfFirst { it.isDigit() || it in '০'..'৯' }
        if (i < 0) return line.trim()
        val head = line.substring(0, i).trim().trimEnd('-', '–', ':', '=', '+', '−', '×', '(').trim()
        if (head.isNotEmpty()) return head
        return line.substring(i).replace(Regex("[0-9০-৯.,×*/+=%()−-]+"), " ").split(' ').filter { it.isNotEmpty() && nfc(it).lowercase() !in MONEY && !NoteQty.isUnit(it) }.joinToString(" ").ifEmpty { line.trim() }
    }

    /** Lines of text that hold a clear sum with a sign; the answer stands beside them. */
    fun inText(line: String): BigDecimal? = read(line).takeIf { it.sum }?.value
}

/** A thing and how much of it: "সেমাই ৪ প্যাকেট" is সেমাই and ৪ প্যাকেট. */
object NoteQty {
    private val UNITS = ("কেজি গ্রাম লিটার মিলি মিলিলিটার প্যাকেট প্যাকেট। টি টা খানা পিস ডজন হালি বোতল বক্স ব্যাগ আঁটি মণ সের পোয়া ফুট মিটার গজ জোড়া কৌটা বস্তা পাতা রোল কাপ চামচ ট্যাবলেট জন দিন বার " +
        "kg g gm gram grams l ltr litre liter ml pcs pc piece pieces pack packs packet packets dozen box boxes bag bags bottle bottles ft m pair pairs cup cups tablets").split(' ').filter { it.isNotEmpty() }.map { NoteSum.nfc(it) }.toSet()
    fun isUnit(word: String): Boolean = NoteSum.nfc(word).lowercase() in UNITS
    private val HOURS = setOf("সকাল", "দুপুর", "বিকাল", "বিকেল", "সন্ধ্যা", "রাত", "ভোর", "at")
    private val END = Regex("^(.*\\S)\\s+([0-9০-৯][0-9০-৯.,/½¼¾]*)\\s*([^\\s0-9০-৯]{0,12})$")

    fun split(text: String): Pair<String, String> {
        val m = END.find(text.trim()) ?: return text.trim() to ""
        val (name, n, unit) = m.destructured
        val u = NoteSum.nfc(unit).lowercase()
        if (unit.isNotEmpty() && u !in UNITS) return text.trim() to ""
        if (unit.isEmpty() && name.last() in "-−×x*+/=,") return text.trim() to ""
        if (u == "টা" && name.substringAfterLast(' ') in HOURS) return text.trim() to ""
        return name.trimEnd(',', '-', ':', ' ') to (if (unit.isEmpty()) n else if (u == "টি" || u == "টা") n + unit else "$n $unit")
    }
}

/** Counting, sharing and looking through notes. */
object NoteText {
    fun body(n: NoteDoc): String = n.blocks.filter { it.kind != NoteKind.PHOTO && it.text.isNotBlank() }.joinToString("\n") { it.text.trim() }

    /** The body without its headings, for the list; only headings when there is nothing else. */
    fun first(n: NoteDoc): String = n.blocks.filter { it.kind != NoteKind.PHOTO && it.kind != NoteKind.HEAD && it.text.isNotBlank() }.joinToString("\n") { it.text.trim() }.ifEmpty { body(n) }

    fun words(s: String): Int = s.split(Regex("\\s+")).count { w -> w.any { it.isLetterOrDigit() } }

    /** Letters as they are seen: a consonant with its vowel sign counts as one, a joined letter too. */
    fun letters(s: String): Int {
        var n = 0
        var join = false
        for (c in s) {
            if (c.isWhitespace()) { join = false; continue }
            val t = Character.getType(c)
            val mark = t == Character.NON_SPACING_MARK.toInt() || t == Character.COMBINING_SPACING_MARK.toInt()
            if (c == '\u09CD' || c == '\u094D') { join = true; continue }
            if (mark || c == '\u200C' || c == '\u200D') continue
            if (!join) n++
            join = false
        }
        return n
    }

    fun minutes(words: Int): Int = ((words + 149) / 150).coerceAtLeast(1)

    /** The whole note as plain text, for sharing and copying. [amount] writes a sum with its digits. */
    fun plain(n: NoteDoc, bn: Boolean, amount: (BigDecimal) -> String): String {
        val w = NoteSum.whole(n.blocks)
        val out = ArrayList<String>()
        if (n.title.isNotBlank()) { out.add(n.title.trim()); out.add("") }
        n.blocks.forEachIndexed { i, b ->
            val s = b.text.trim()
            if (s.isEmpty()) return@forEachIndexed
            when (b.kind) {
                NoteKind.HEAD -> { if (out.isNotEmpty() && out.last().isNotEmpty()) out.add(""); out.add(s) }
                NoteKind.BULLET -> out.add("• $s")
                NoteKind.TASK -> out.add((if (b.done) "☑ " else "☐ ") + s)
                NoteKind.SUM -> { val r = w.rows[i]; if (r?.before != null) out.add((if (bn) "যোগফল = " else "Sum = ") + amount(r.before)); out.add(if (r?.amount == null || s.trim() == amount(r.amount)) s else if (NoteSum.read(s).sum || r.percent) "$s = ${amount(r.amount)}" else s) }
                else -> out.add(b.text.trimEnd())
            }
        }
        if (w.count > 1) { out.add(""); out.add((if (w.left) (if (bn) "বাকি = " else "Left = ") else if (bn) "মোট = " else "Total = ") + amount(w.total)) }
        return out.joinToString("\n").trim()
    }

    /** What a note shows after a search: its title and a piece of its text with the places of the words. */
    class Hit(val title: String, val titleAt: List<IntRange>, val text: String, val textAt: List<IntRange>)

    private fun places(text: String, words: List<String>): List<IntRange> {
        val low = text.lowercase()
        // Some letters change their length as small letters; then nothing is coloured
        if (low.length != text.length) return emptyList()
        val out = ArrayList<IntRange>()
        words.forEach { w -> var i = low.indexOf(w); while (i >= 0) { out.add(i until i + w.length); i = low.indexOf(w, i + w.length) } }
        return out.sortedBy { it.first }.fold(ArrayList<IntRange>()) { l, r -> if (l.isNotEmpty() && r.first <= l.last().last + 1) l[l.size - 1] = l.last().first..maxOf(l.last().last, r.last) else l.add(r); l }
    }

    /** All words of [query] must stand in the note; of a locked note only the title is looked at. */
    fun find(n: NoteDoc, query: String): Hit? {
        val words = NoteSum.nfc(query).lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return null
        val title = NoteSum.nfc(n.title)
        val body = if (n.locked) "" else NoteSum.nfc(body(n)).replace('\n', ' ')
        val all = (title + " " + body).lowercase()
        if (!words.all { it in all }) return null
        val first = places(body, words).firstOrNull()?.first ?: 0
        // From the beginning of a sentence or word a little before the first place
        var from = 0
        if (first > 60) { from = body.lastIndexOfAny(charArrayOf('।', '.', '?', '!'), first).let { if (it >= 0 && first - it < 60) it + 1 else body.indexOf(' ', first - 40).coerceAtLeast(0) + 1 } }
        val piece = (if (from > 1) "… " else "") + body.substring(from.coerceAtMost(body.length)).trim().let { if (it.length > 150) it.take(150).substringBeforeLast(' ') + " …" else it }
        return Hit(title, places(title, words), piece, places(piece, words))
    }

    /** The week a day is in; [start] 0 Sunday, 1 Monday, 6 Saturday. */
    fun week(epochDay: Long, start: Int): Long = Math.floorDiv(epochDay + 4L - start, 7L)
}

/** The ready notes that only have to be filled in. */
object NoteTemplates {
    private fun h(s: String) = NoteBlock(NoteKind.HEAD, s)
    private fun p(s: String = "") = NoteBlock(NoteKind.BULLET, s)
    private fun k(s: String = "") = NoteBlock(NoteKind.TASK, s)
    private fun s(s: String) = NoteBlock(NoteKind.SUM, s)

    /** [which] 0 shopping, 1 meeting, 2 costs of the month, 3 journey, 4 study, 5 medicines; [month] is the name of this month. */
    fun make(which: Int, bn: Boolean, month: String): NoteDoc = if (bn) when (which) {
        0 -> NoteDoc(0, 1, "বাজারের ফর্দ", listOf("চাল ", "ডাল ", "তেল ", "পেঁয়াজ ", "আলু ", "ডিম ", "মাছ ", "সবজি ").map { k(it) }, 2)
        1 -> NoteDoc(0, 0, "মিটিং", listOf(h("কে ছিলেন"), p(), h("কী ঠিক হলো"), p(), h("কার কী কাজ"), k()), 1)
        2 -> NoteDoc(0, 2, "$month মাসের খরচ", listOf(h("আয়"), s("বেতন "), h("খরচ")) + listOf("বাড়ি ভাড়া ", "বাজার ", "বিদ্যুৎ ", "গ্যাস ", "পানি ", "মোবাইল ও ইন্টারনেট ", "যাতায়াত ", "বাচ্চার পড়া ", "ওষুধ ").map { s(it) }, 3)
        3 -> NoteDoc(0, 0, "ভ্রমণের প্রস্তুতি", listOf(h("টিকিট"), p(), h("থাকার জায়গা"), p(), h("যা যা নেব")) + listOf("জাতীয় পরিচয়পত্র", "টাকা ও কার্ড", "কাপড়", "ফোনের চার্জার", "ওষুধ", "ব্রাশ ও পেস্ট").map { k(it) }, 2)
        4 -> NoteDoc(0, 0, "পড়ার নোট", listOf(h("মূল কথা"), p(), h("প্রশ্ন"), p(), h("মনে রাখার বিষয়"), p()), 4)
        else -> NoteDoc(0, 0, "ওষুধের তালিকা", listOf(h("সকালে"), k(), h("দুপুরে"), k(), h("রাতে"), k(), h("কত দিন চলবে"), NoteBlock(NoteKind.TEXT)), 2)
    } else when (which) {
        0 -> NoteDoc(0, 1, "Shopping list", listOf("Rice ", "Lentils ", "Oil ", "Onions ", "Potatoes ", "Eggs ", "Fish ", "Vegetables ").map { k(it) }, 2)
        1 -> NoteDoc(0, 0, "Meeting", listOf(h("Who was there"), p(), h("What was agreed"), p(), h("Who does what"), k()), 1)
        2 -> NoteDoc(0, 2, "Costs of $month", listOf(h("Income"), s("Salary "), h("Costs")) + listOf("House rent ", "Shopping ", "Electricity ", "Gas ", "Water ", "Phone and internet ", "Travel ", "School ", "Medicine ").map { s(it) }, 3)
        3 -> NoteDoc(0, 0, "Packing for a trip", listOf(h("Tickets"), p(), h("Where we stay"), p(), h("What to take")) + listOf("ID card", "Money and cards", "Clothes", "Phone charger", "Medicine", "Toothbrush and paste").map { k(it) }, 2)
        4 -> NoteDoc(0, 0, "Study note", listOf(h("Main points"), p(), h("Questions"), p(), h("To remember"), p()), 4)
        else -> NoteDoc(0, 0, "Medicines", listOf(h("Morning"), k(), h("Noon"), k(), h("Night"), k(), h("For how many days"), NoteBlock(NoteKind.TEXT)), 2)
    }

    /** The faint example in an empty line under a heading. */
    fun example(head: String, kind: Int, bn: Boolean): String = when (head.trim()) {
        "কে ছিলেন" -> "যেমন: রাশেদ, সুমি"; "কী ঠিক হলো" -> "যেমন: শুক্রবারে কাজ শুরু"; "কার কী কাজ" -> "যেমন: রাশেদ নকশা পাঠাবেন"; "টিকিট" -> "যেমন: বাস, শুক্রবার রাত ১০টা"; "থাকার জায়গা" -> "যেমন: হোটেলের নাম ও ফোন"
        "মূল কথা" -> "যেমন: অধ্যায়ের মূল বিষয়"; "প্রশ্ন" -> "যেমন: কেন এমন হয়?"; "মনে রাখার বিষয়" -> "যেমন: সূত্র, সাল, নাম"; "সকালে", "দুপুরে", "রাতে" -> "যেমন: ওষুধের নাম, খাবারের পরে"; "কত দিন চলবে" -> "যেমন: ৭ দিন, ১ থেকে ৭ জানুয়ারি"
        "Who was there" -> "e.g. Rashed, Sumi"; "What was agreed" -> "e.g. work starts on Friday"; "Who does what" -> "e.g. Rashed sends the drawing"; "Tickets" -> "e.g. bus, Friday 10 PM"; "Where we stay" -> "e.g. name and phone of the hotel"
        "Main points" -> "e.g. what the chapter is about"; "Questions" -> "e.g. why is it so?"; "To remember" -> "e.g. formula, year, name"; "Morning", "Noon", "Night" -> "e.g. name of the medicine, after food"; "For how many days" -> "e.g. 7 days, 1 to 7 January"
        else -> when (kind) {
            NoteKind.HEAD -> if (bn) "শিরোনাম লিখুন" else "Write a heading"
            NoteKind.TASK -> if (bn) "কাজ লিখুন" else "Write a task"
            NoteKind.SUM -> if (bn) "পরের লাইন লিখুন" else "Write the next line"
            NoteKind.BULLET -> if (bn) "এখানে লিখুন" else "Write here"
            else -> if (bn) "এখানে লিখুন" else "Write here"
        }
    }
}
