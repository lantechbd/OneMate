package com.lantechbd.onemate.engine

import java.time.LocalDate
import java.time.YearMonth

/*
 * v0.1.453: the cashbook: income, expenses and where the money is. Every amount is a whole number of the smallest coin (paisa), so
 * sums are always exact. Days are epoch days. Nothing in this file needs Android, so it can be tested anywhere.
 */

/** Where money is kept. [kind] is a place in [CashKinds.all]; an empty [name] means the usual name of that kind. */
data class CashWallet(
    val id: Long, val kind: Int, val name: String = "", val start: Long = 0L,
    /** The day the amount [start] was true; entries of earlier days do not change what is in hand. */
    val since: Long = 0L, val hidden: Boolean = false,
)

/** What money is spent on or comes from. [icon] and [colour] are places in the lists of the page; an empty [name] is a built-in one. */
data class CashCat(val id: String, val income: Boolean, val icon: Int, val colour: Int, val name: String = "", val hidden: Boolean = false)

/** One line of the book. [type] 0 expense, 1 income, 2 moved from [wallet] to [to]. */
data class CashEntry(
    val id: Long, val type: Int, val amount: Long, val cat: String, val wallet: Long, val to: Long = 0L, val day: Long, val note: String = "",
    /** The [CashRepeat] that made it or goes on from it, 0 for none. */
    val rep: Long = 0L,
    /** The [CashBill] it paid and the month it paid (see [CashMath.monthIndex]). */
    val bill: Long = 0L, val billMonth: Int = 0,
    /** True when a receipt picture is kept for it. */
    val photo: Boolean = false,
    /** When it was moved to the Recycle Bin, or 0. */
    val gone: Long = 0L,
)

/** An entry that is written again by itself. [every] 1 day, 2 week, 3 month, 4 year; [anchor] is the day of the month it began on. */
data class CashRepeat(
    val id: Long, val every: Int, val next: Long, val anchor: Int, val type: Int, val amount: Long, val cat: String, val wallet: Long, val to: Long, val note: String,
)

/** A bill to pay, or with [income] a regular income, on [day] of the month, every [every] months from the month [first] on. */
data class CashBill(
    val id: Long, val income: Boolean, val name: String, val cat: String, val amount: Long, val wallet: Long, val day: Int, val every: Int, val first: Int,
    /** The months that are paid, each with the entry that paid it. */
    val paid: Map<Int, Long> = emptyMap(),
)

/** One book with its own wallets, entries, bills and budget. [kind] 0 home, 1 shop, 2 other. */
data class CashBook(
    val id: Long, val name: String, val kind: Int, val wallets: List<CashWallet>, val entries: List<CashEntry> = emptyList(),
    val repeats: List<CashRepeat> = emptyList(), val bills: List<CashBill> = emptyList(),
    /** Category to the amount of a month. */
    val budgets: Map<String, Long> = emptyMap(),
    /** The budget of the whole month; 0 means the sum of the categories. */
    val budget: Long = 0L,
    /** Payments of Khata that were written after [khataSince] (epoch milliseconds) are shown in this book. */
    val khata: Boolean = false, val khataSince: Long = 0L,
)

data class CashSettings(
    /** The day a month begins on, 1 to 28. */
    val monthStart: Int = 1, val daily: Boolean = false, val dailyAt: Int = 1260, val billRemind: Boolean = true, val billAt: Int = 540,
    val budgetTell: Boolean = true, val pin: Boolean = false,
)

data class CashData(val books: List<CashBook> = emptyList(), val open: Long = 0L, val cats: List<CashCat> = emptyList(), val settings: CashSettings = CashSettings()) {
    val book: CashBook? get() = books.firstOrNull { it.id == open } ?: books.firstOrNull()
}

/** The usual names of the wallets. The kinds 1, 2 and 4 are phone wallets, 3 is a bank account. */
object CashKinds {
    val all: List<Pair<String, String>> = listOf(
        "Cash" to "ক্যাশ", "bKash" to "বিকাশ", "Nagad" to "নগদ", "Bank" to "ব্যাংক", "Rocket" to "রকেট", "Card" to "কার্ড", "Savings" to "সঞ্চয়", "Other" to "অন্য",
    )
    fun name(w: CashWallet, bn: Boolean): String = w.name.ifEmpty { all.getOrElse(w.kind) { all.last() }.let { if (bn) it.second else it.first } }
    fun under(kind: Int, bn: Boolean): String = when (kind) {
        0 -> if (bn) "হাতের টাকা" else "Money in hand"
        1, 2, 4 -> if (bn) "মোবাইল ব্যাংকিং" else "Mobile wallet"
        3 -> if (bn) "ব্যাংক হিসাব" else "Bank account"
        5 -> if (bn) "ব্যাংক কার্ড" else "Bank card"
        6 -> if (bn) "জমানো টাকা" else "Money put aside"
        else -> ""
    }
}

/** The categories every book begins with. */
object CashCats {
    private val NAMES: Map<String, Pair<String, String>> = linkedMapOf(
        "bazaar" to ("Bazaar" to "বাজার"), "transport" to ("Transport" to "যাতায়াত"), "bills" to ("Bills" to "বিল"), "food" to ("Food" to "খাওয়া"),
        "rent" to ("Rent" to "বাড়ি ভাড়া"), "health" to ("Health" to "চিকিৎসা"), "clothes" to ("Clothes" to "পোশাক"), "school" to ("School" to "পড়াশোনা"),
        "family" to ("Family" to "পরিবার"), "house" to ("House" to "ঘরের জিনিস"), "phone" to ("Phone" to "মোবাইল"), "gift" to ("Gift" to "উপহার"),
        "charity" to ("Charity" to "দান-সদকা"), "loan" to ("Loan paid" to "ঋণ শোধ"), "travel" to ("Travel" to "ভ্রমণ"), "goods" to ("Goods" to "মাল কেনা"),
        "staff" to ("Staff" to "কর্মচারী"), "other" to ("Other" to "অন্যান্য"),
        "salary" to ("Salary" to "বেতন"), "work" to ("Work" to "কাজ"), "sales" to ("Sales" to "বিক্রি"), "business" to ("Business" to "ব্যবসা"),
        "rentin" to ("Rent got" to "ভাড়া পাওয়া"), "farm" to ("Farm" to "কৃষি"), "giftin" to ("Gift got" to "উপহার পাওয়া"), "loanin" to ("Loan taken" to "ঋণ নেওয়া"),
        "otherin" to ("Other" to "অন্যান্য"),
        "khata" to ("From Khata" to "খাতা থেকে"), "khataout" to ("From Khata" to "খাতা থেকে"), "adjust" to ("Difference" to "পার্থক্য"), "adjustin" to ("Difference" to "পার্থক্য"),
    )

    /** In the order of the page; the icon and the colour are places in its lists. */
    val first: List<CashCat> = listOf(
        CashCat("bazaar", false, 0, 1), CashCat("transport", false, 1, 2), CashCat("bills", false, 2, 4), CashCat("food", false, 3, 6), CashCat("rent", false, 4, 0),
        CashCat("health", false, 5, 3), CashCat("clothes", false, 6, 5), CashCat("school", false, 7, 7), CashCat("family", false, 8, 6), CashCat("house", false, 9, 2),
        CashCat("phone", false, 10, 0), CashCat("gift", false, 11, 3), CashCat("charity", false, 12, 1), CashCat("loan", false, 13, 3), CashCat("travel", false, 14, 7),
        CashCat("goods", false, 15, 5), CashCat("staff", false, 16, 4), CashCat("other", false, 17, 8),
        CashCat("salary", true, 18, 1), CashCat("work", true, 19, 0), CashCat("sales", true, 15, 2), CashCat("business", true, 20, 4), CashCat("rentin", true, 4, 7),
        CashCat("farm", true, 21, 1), CashCat("giftin", true, 11, 3), CashCat("loanin", true, 13, 5), CashCat("otherin", true, 17, 8),
    )

    /** Written by the app only, so they are not offered in the form. */
    private val own = listOf(CashCat("khata", true, 22, 1), CashCat("khataout", false, 22, 3), CashCat("adjust", false, 23, 8), CashCat("adjustin", true, 23, 8))

    fun find(cats: List<CashCat>, id: String): CashCat = cats.firstOrNull { it.id == id } ?: own.firstOrNull { it.id == id } ?: first.firstOrNull { it.id == id } ?: CashCat(id, false, 17, 8)
    fun name(c: CashCat, bn: Boolean): String = c.name.ifEmpty { NAMES[c.id]?.let { if (bn) it.second else it.first } ?: (if (bn) "অন্যান্য" else "Other") }
}

/** Sums and days of the cashbook. */
object CashMath {
    fun today(): Long = LocalDate.now().toEpochDay()

    /** A month as one number, so months can be counted. */
    fun monthIndex(d: LocalDate): Int = d.year * 12 + d.monthValue - 1
    fun monthOf(index: Int): YearMonth = YearMonth.of(Math.floorDiv(index, 12), Math.floorMod(index, 12) + 1)

    /** The first and the last day of the money month that holds [day]. */
    fun period(day: LocalDate, monthStart: Int): Pair<LocalDate, LocalDate> {
        val s = monthStart.coerceIn(1, 28)
        val from = if (day.dayOfMonth >= s) day.withDayOfMonth(s) else day.minusMonths(1).withDayOfMonth(s)
        return from to from.plusMonths(1).minusDays(1)
    }

    fun live(b: CashBook): List<CashEntry> = b.entries.filter { it.gone == 0L }

    /** What is in a wallet on [upTo]; later entries are not counted yet. */
    fun balance(w: CashWallet, entries: List<CashEntry>, upTo: Long): Long {
        var sum = w.start
        for (e in entries) {
            if (e.gone != 0L || e.day < w.since || e.day > upTo) continue
            if (e.wallet == w.id) sum += if (e.type == 1) e.amount else -e.amount
            if (e.type == 2 && e.to == w.id) sum += e.amount
        }
        return sum
    }

    /** Income and expense from [from] to [to], both days included. Money that only moved between wallets is neither. */
    fun sums(entries: List<CashEntry>, from: Long, to: Long): Pair<Long, Long> {
        var income = 0L
        var expense = 0L
        for (e in entries) if (e.gone == 0L && e.day in from..to) { if (e.type == 1) income += e.amount else if (e.type == 0) expense += e.amount }
        return income to expense
    }

    /** What each category took (or with [income] brought), the largest first. */
    fun byCat(entries: List<CashEntry>, from: Long, to: Long, income: Boolean): List<Pair<String, Long>> =
        entries.filter { it.gone == 0L && it.day in from..to && it.type == (if (income) 1 else 0) }.groupBy { it.cat }.map { (c, l) -> c to l.sumOf { it.amount } }.sortedByDescending { it.second }

    /** Whole percents that add up to 100, for a ring and its list. */
    fun percents(parts: List<Long>): List<Int> {
        val all = parts.sum()
        if (all <= 0L) return parts.map { 0 }
        val exact = parts.map { it * 100.0 / all }
        val out = exact.map { Math.floor(it).toInt() }.toMutableList()
        val rest = 100 - out.sum()
        exact.indices.sortedByDescending { exact[it] - out[it] }.take(rest).forEach { out[it]++ }
        return out
    }

    // ---- entries that repeat ----

    fun following(day: LocalDate, every: Int, anchor: Int): LocalDate = when (every) {
        1 -> day.plusDays(1)
        2 -> day.plusWeeks(1)
        3 -> day.plusMonths(1).let { it.withDayOfMonth(Math.min(anchor, it.lengthOfMonth())) }
        else -> day.plusYears(1).let { it.withDayOfMonth(Math.min(anchor, it.lengthOfMonth())) }
    }

    /** Writes every repeat that is due up to [today]. [newId] gives a new number each time. The same book comes back when nothing was due. */
    fun writeRepeats(b: CashBook, today: LocalDate, newId: () -> Long): CashBook {
        if (b.repeats.none { it.next <= today.toEpochDay() }) return b
        val added = ArrayList<CashEntry>()
        val repeats = b.repeats.map { r ->
            var next = LocalDate.ofEpochDay(r.next)
            var left = 800
            while (!next.isAfter(today) && left-- > 0) {
                added += CashEntry(newId(), r.type, r.amount, r.cat, r.wallet, r.to, next.toEpochDay(), r.note, rep = r.id)
                next = following(next, r.every, r.anchor)
            }
            r.copy(next = next.toEpochDay())
        }
        return b.copy(entries = b.entries + added, repeats = repeats)
    }

    // ---- bills ----

    fun due(bill: CashBill, month: Int): LocalDate = monthOf(month).let { it.atDay(Math.min(bill.day, it.lengthOfMonth())) }
    fun falls(bill: CashBill, month: Int): Boolean = month >= bill.first && (month - bill.first) % bill.every.coerceAtLeast(1) == 0

    /** The months of a bill that are not paid yet: this month and up to three before it. */
    fun unpaid(bill: CashBill, today: LocalDate): List<Int> {
        val now = monthIndex(today)
        return (now - 3..now).filter { falls(bill, it) && it !in bill.paid }
    }

    /** The next unpaid day of a bill after [after], looked for over two years. */
    fun nextDue(bill: CashBill, after: LocalDate): LocalDate? =
        (monthIndex(after)..monthIndex(after) + 24).firstOrNull { falls(bill, it) && it !in bill.paid && due(bill, it).isAfter(after) }?.let { due(bill, it) }

    // ---- budget ----

    fun budget(b: CashBook): Long = if (b.budget > 0L) b.budget else b.budgets.values.sum()

    /** Text of a typed amount to coins; null when it is not an amount. */
    fun coins(text: String): Long? {
        val t = text.trim().trimEnd('.')
        if (t.isEmpty() || t.count { it == '.' } > 1 || t.any { it !in '0'..'9' && it != '.' }) return null
        val whole = t.substringBefore('.').ifEmpty { "0" }
        val part = t.substringAfter('.', "").take(2).padEnd(2, '0')
        return if (whole.length > 13) null else whole.toLong() * 100L + part.toLong()
    }

    /** Coins as the plain text of a number box: 95000 is "950", 1050 is "10.5". */
    fun typed(v: Long): String = (v / 100L).toString() + (v % 100L).let { if (it == 0L) "" else "." + it.toString().padStart(2, '0').trimEnd('0') }
}

/** The whole cashbook as one text (JSON), for the file on the phone and the backup. */
object CashCodec {
    private const val KIND = "onemate-cashbook"

    private fun q(s: String): String = buildString {
        append('"')
        for (c in s) when {
            c == '"' || c == '\\' -> { append('\\'); append(c) }
            c == '\n' -> append("\\n")
            c.code < 0x20 -> append("\\u" + c.code.toString(16).padStart(4, '0'))
            else -> append(c)
        }
        append('"')
    }

    private fun obj(vararg parts: Pair<String, Any?>): String = parts.filter { it.second != null }.joinToString(",", "{", "}") { (k, v) ->
        "\"$k\":" + when (v) { is String -> q(v); is Raw -> v.text; else -> v.toString() }
    }

    private class Raw(val text: String)
    private fun <T> list(l: List<T>, one: (T) -> String) = Raw(l.joinToString(",", "[", "]") { one(it) })

    // Numbers that are 0 and empty words are left out, which keeps the file small
    private fun n(v: Long): Long? = v.takeIf { it != 0L }
    private fun n(v: Int): Int? = v.takeIf { it != 0 }
    private fun w(v: String): String? = v.takeIf { it.isNotEmpty() }
    private fun b(v: Boolean): Boolean? = v.takeIf { it }

    fun encode(d: CashData): String = obj(
        "kind" to KIND, "version" to 1, "open" to d.open,
        "cats" to list(d.cats) { obj("i" to it.id, "in" to b(it.income), "c" to it.icon, "k" to it.colour, "n" to w(it.name), "h" to b(it.hidden)) },
        "set" to Raw(d.settings.let { obj("ms" to it.monthStart, "d" to it.daily, "da" to it.dailyAt, "b" to it.billRemind, "ba" to it.billAt, "bt" to it.budgetTell, "p" to it.pin) }),
        "books" to list(d.books) { k ->
            obj(
                "i" to k.id, "n" to k.name, "k" to n(k.kind), "bg" to n(k.budget), "kh" to b(k.khata), "ks" to n(k.khataSince),
                "bs" to Raw(k.budgets.entries.joinToString(",", "{", "}") { q(it.key) + ":" + it.value }),
                "w" to list(k.wallets) { obj("i" to it.id, "k" to n(it.kind), "n" to w(it.name), "s" to n(it.start), "f" to n(it.since), "h" to b(it.hidden)) },
                "e" to list(k.entries) {
                    obj(
                        "i" to it.id, "t" to n(it.type), "a" to it.amount, "c" to w(it.cat), "w" to it.wallet, "o" to n(it.to), "d" to it.day, "n" to w(it.note), "r" to n(it.rep),
                        "b" to n(it.bill), "m" to n(it.billMonth), "p" to b(it.photo), "g" to n(it.gone),
                    )
                },
                "r" to list(k.repeats) {
                    obj("i" to it.id, "v" to it.every, "x" to it.next, "q" to it.anchor, "t" to n(it.type), "a" to it.amount, "c" to w(it.cat), "w" to it.wallet, "o" to n(it.to), "n" to w(it.note))
                },
                "b" to list(k.bills) {
                    obj(
                        "i" to it.id, "in" to b(it.income), "n" to it.name, "c" to w(it.cat), "a" to it.amount, "w" to it.wallet, "d" to it.day, "v" to it.every, "f" to it.first,
                        "p" to Raw(it.paid.entries.joinToString(",", "{", "}") { e -> "\"" + e.key + "\":" + e.value }),
                    )
                },
            )
        },
    )

    private fun Map<*, *>.num(k: String): Long = (this[k] as? Double)?.toLong() ?: 0L
    private fun Map<*, *>.int(k: String, other: Int = 0): Int = (this[k] as? Double)?.toInt() ?: other
    private fun Map<*, *>.word(k: String): String = this[k] as? String ?: ""
    private fun Map<*, *>.yes(k: String, other: Boolean = false): Boolean = this[k] as? Boolean ?: other
    private fun Map<*, *>.maps(k: String): List<Map<*, *>> = (this[k] as? List<*>)?.mapNotNull { it as? Map<*, *> } ?: emptyList()

    /** Reads a text made by [encode]; null when it is something else or is broken. */
    fun decode(text: String): CashData? {
        val m = Json.parse(text) as? Map<*, *> ?: return null
        if (m["kind"] != KIND) return null
        val s = m["set"] as? Map<*, *> ?: emptyMap<String, Any?>()
        return CashData(
            books = m.maps("books").map { k ->
                CashBook(
                    k.num("i"), k.word("n"), k.int("k"),
                    wallets = k.maps("w").map { CashWallet(it.num("i"), it.int("k"), it.word("n"), it.num("s"), it.num("f"), it.yes("h")) },
                    entries = k.maps("e").map {
                        CashEntry(
                            it.num("i"), it.int("t"), it.num("a"), it.word("c"), it.num("w"), it.num("o"), it.num("d"), it.word("n"), it.num("r"),
                            it.num("b"), it.int("m"), it.yes("p"), it.num("g"),
                        )
                    },
                    repeats = k.maps("r").map { CashRepeat(it.num("i"), it.int("v", 3), it.num("x"), it.int("q", 1), it.int("t"), it.num("a"), it.word("c"), it.num("w"), it.num("o"), it.word("n")) },
                    bills = k.maps("b").map {
                        CashBill(
                            it.num("i"), it.yes("in"), it.word("n"), it.word("c"), it.num("a"), it.num("w"), it.int("d", 1), it.int("v", 1), it.int("f"),
                            (it["p"] as? Map<*, *>)?.entries?.mapNotNull { e -> (e.key as? String)?.toIntOrNull()?.let { at -> at to ((e.value as? Double)?.toLong() ?: 0L) } }?.toMap() ?: emptyMap(),
                        )
                    },
                    budgets = (k["bs"] as? Map<*, *>)?.entries?.mapNotNull { e -> (e.value as? Double)?.toLong()?.let { v -> e.key.toString() to v } }?.toMap() ?: emptyMap(),
                    budget = k.num("bg"), khata = k.yes("kh"), khataSince = k.num("ks"),
                )
            },
            open = m.num("open"),
            cats = m.maps("cats").map { CashCat(it.word("i"), it.yes("in"), it.int("c"), it.int("k"), it.word("n"), it.yes("h")) },
            settings = CashSettings(s.int("ms", 1).coerceIn(1, 28), s.yes("d"), s.int("da", 1260), s.yes("b", true), s.int("ba", 540), s.yes("bt", true), s.yes("p")),
        )
    }

    /** Puts a backup into what is here: what is missing is added and the same lines are replaced; nothing is taken away. */
    fun merge(now: CashData, from: CashData): CashData {
        fun <T> both(a: List<T>, b: List<T>, id: (T) -> Any): List<T> = b.associateBy(id).let { new -> a.map { new[id(it)] ?: it } + b.filter { x -> a.none { id(it) == id(x) } } }
        val books = both(now.books, from.books.map { f ->
            val h = now.books.firstOrNull { it.id == f.id } ?: return@map f
            f.copy(
                wallets = both(h.wallets, f.wallets) { it.id }, entries = both(h.entries, f.entries) { it.id }, repeats = both(h.repeats, f.repeats) { it.id },
                bills = both(h.bills, f.bills) { it.id }, budgets = h.budgets + f.budgets,
            )
        }) { it.id }
        return now.copy(books = books, open = if (books.any { it.id == now.open }) now.open else from.open, cats = both(now.cats, from.cats) { it.id })
    }
}
