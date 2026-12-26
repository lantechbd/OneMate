package com.lantechbd.onemate.data

import java.math.BigDecimal
import java.util.Calendar

/** One customer with the figures the khata home page and reports need. */
data class KhataStat(
    val customer: KhataCustomer,
    /** Positive: the customer owes the shop. Negative: the shop owes the customer. */
    val balance: BigDecimal,
    /** Day of the latest entry (or the day the customer was added). */
    val last: Long,
    /** Day the current debt began (balance last went above zero), or 0 when nothing is owed. */
    val owingSince: Long,
    /** Promised return day of the latest entry that has one, or 0. Only kept while something is owed. */
    val dueDate: Long,
    /** v0.1.430: instalments paid and planned (done, parts) of the latest open plan, or null. */
    val inst: Pair<Int, Int>? = null,
)

enum class KhataTab { ALL, GET, GIVE, SETTLED }

enum class KhataSort { MOST_DUE, OLDEST_DUE, NAME, RECENT }

enum class BadgeKind { OVERDUE, DUE_TODAY, OLD_60, OLD_30 }

data class KhataBadge(val kind: BadgeKind, val days: Int)

data class KhataAging(val d0to30: BigDecimal, val d31to60: BigDecimal, val d61plus: BigDecimal) {
    val total: BigDecimal get() = d0to30 + d31to60 + d61plus
}

data class KhataMonth(val gave: BigDecimal, val got: BigDecimal)

/** Pure calculations for the khata lists and reports (no Android classes, so they can be tested). */
object KhataInsights {
    private const val DAY = 86_400_000L

    fun dayStart(ms: Long): Long = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** Whole days from [from] to [to] (both day starts). */
    fun days(from: Long, to: Long): Int = Math.round((to - from) / DAY.toDouble()).toInt()

    fun stat(customer: KhataCustomer, entries: List<KhataEntry>): KhataStat {
        val sorted = entries.sortedWith(compareBy<KhataEntry>({ it.date }, { it.createdAt }))
        var run = BigDecimal.ZERO
        var since = 0L
        for (e in sorted) {
            val before = run
            run += e.signed
            if (run.signum() > 0 && before.signum() <= 0) since = e.date
            if (run.signum() <= 0) since = 0L
        }
        val due = entries.filter { it.dueDate > 0L }.maxByOrNull { it.createdAt }?.dueDate ?: 0L
        val owed = run.signum() > 0
        return KhataStat(customer, run, sorted.maxOfOrNull { it.date } ?: customer.createdAt, if (owed) since else 0L, if (owed) due else 0L, instalments(entries))
    }

    /**
     * v0.1.430: progress of the latest instalment plan: the entry that was split into parts, and the
     * payments in the other direction made on or after its day. Null when there is no open plan.
     */
    fun instalments(entries: List<KhataEntry>): Pair<Int, Int>? {
        val plan = entries.filter { it.parts > 1 }.maxByOrNull { it.createdAt } ?: return null
        val total = plan.amount.toBigDecimalOrNull() ?: return null
        if (total.signum() <= 0) return null
        val paid = entries.filter { it.gave != plan.gave && it.date >= plan.date }
            .fold(BigDecimal.ZERO) { a, e -> a + (e.amount.toBigDecimalOrNull() ?: BigDecimal.ZERO) }
        val per = total.divide(BigDecimal(plan.parts), 6, java.math.RoundingMode.HALF_UP)
        val done = if (per.signum() > 0) paid.divide(per, 0, java.math.RoundingMode.DOWN).toInt().coerceIn(0, plan.parts) else 0
        return if (done >= plan.parts) null else done to plan.parts
    }

    fun owingDays(s: KhataStat, today: Long): Int = if (s.owingSince > 0L) days(s.owingSince, today).coerceAtLeast(0) else 0

    fun isOverdue(s: KhataStat, today: Long): Boolean = s.balance.signum() > 0 && s.dueDate > 0L && s.dueDate < today

    fun isDueToday(s: KhataStat, today: Long): Boolean = s.balance.signum() > 0 && s.dueDate > 0L && s.dueDate == today

    /** The one tag shown on a customer row: overdue first, then due today, then long unpaid. */
    fun badge(s: KhataStat, today: Long): KhataBadge? {
        if (isOverdue(s, today)) return KhataBadge(BadgeKind.OVERDUE, days(s.dueDate, today))
        if (isDueToday(s, today)) return KhataBadge(BadgeKind.DUE_TODAY, 0)
        val d = owingDays(s, today)
        return when {
            s.balance.signum() <= 0 -> null
            d >= 60 -> KhataBadge(BadgeKind.OLD_60, d)
            d >= 30 -> KhataBadge(BadgeKind.OLD_30, d)
            else -> null
        }
    }

    fun inTab(s: KhataStat, tab: KhataTab): Boolean = when (tab) {
        KhataTab.ALL -> true
        KhataTab.GET -> s.balance.signum() > 0
        KhataTab.GIVE -> s.balance.signum() < 0
        KhataTab.SETTLED -> s.balance.signum() == 0
    }

    fun count(stats: List<KhataStat>, tab: KhataTab): Int = stats.count { inTab(it, tab) }

    fun dueTodayCount(stats: List<KhataStat>, today: Long): Int = stats.count { isDueToday(it, today) }

    fun overdueCount(stats: List<KhataStat>, today: Long): Int = stats.count { isOverdue(it, today) }

    fun filter(stats: List<KhataStat>, tab: KhataTab, query: String, dueOnly: Boolean, today: Long): List<KhataStat> =
        stats.filter { s ->
            inTab(s, tab) &&
                (query.isBlank() || s.customer.name.contains(query, true) || s.customer.phone.contains(query) || s.customer.tag.contains(query, true)) &&
                (!dueOnly || isDueToday(s, today) || isOverdue(s, today))
        }

    fun sort(stats: List<KhataStat>, how: KhataSort): List<KhataStat> = when (how) {
        KhataSort.MOST_DUE -> stats.sortedByDescending { it.balance }
        KhataSort.OLDEST_DUE -> stats.sortedWith(
            compareBy<KhataStat>({ if (it.balance.signum() > 0 && it.owingSince > 0L) 0 else 1 }, { if (it.owingSince > 0L) it.owingSince else Long.MAX_VALUE }),
        )
        KhataSort.NAME -> stats.sortedBy { it.customer.name.lowercase() }
        KhataSort.RECENT -> stats.sortedByDescending { it.last }
    }

    /** What is owed to the shop, grouped by how long the debt has lasted (0-30, 31-60, 61+ days). */
    fun aging(stats: List<KhataStat>, today: Long): KhataAging {
        var a = BigDecimal.ZERO; var b = BigDecimal.ZERO; var c = BigDecimal.ZERO
        for (s in stats) {
            if (s.balance.signum() <= 0) continue
            val d = owingDays(s, today)
            when {
                d <= 30 -> a += s.balance
                d <= 60 -> b += s.balance
                else -> c += s.balance
            }
        }
        return KhataAging(a, b, c)
    }

    fun topDebtors(stats: List<KhataStat>, n: Int): List<KhataStat> =
        stats.filter { it.balance.signum() > 0 }.sortedByDescending { it.balance }.take(n)

    /** Credit given and money received on entries dated inside the month ([month] is 0-11). */
    fun month(entries: List<KhataEntry>, year: Int, month: Int): KhataMonth {
        var gave = BigDecimal.ZERO; var got = BigDecimal.ZERO
        val cal = Calendar.getInstance()
        for (e in entries) {
            cal.timeInMillis = e.date
            if (cal.get(Calendar.YEAR) != year || cal.get(Calendar.MONTH) != month) continue
            val v = e.amount.toBigDecimalOrNull() ?: continue
            if (e.gave) gave += v else got += v
        }
        return KhataMonth(gave, got)
    }

    /** Credit given and money received on one day ([dayStart] is the local midnight of that day). */
    fun day(entries: List<KhataEntry>, dayStart: Long): KhataMonth {
        var gave = BigDecimal.ZERO; var got = BigDecimal.ZERO
        for (e in entries) {
            if (e.date != dayStart) continue
            val v = e.amount.toBigDecimalOrNull() ?: continue
            if (e.gave) gave += v else got += v
        }
        return KhataMonth(gave, got)
    }

    /** Adds the old version of an entry to its history when something that matters was changed. */
    fun addHistory(old: KhataEntry, edited: KhataEntry, at: Long): String {
        val changed = old.gave != edited.gave || old.amount != edited.amount || old.item != edited.item ||
            old.qty != edited.qty || old.rate != edited.rate || old.note != edited.note || old.date != edited.date || old.dueDate != edited.dueDate
        if (!changed) return old.history
        val line = listOf(at.toString(), if (old.gave) "gave" else "got", old.amount, old.item, old.note, old.date.toString(), old.dueDate.toString())
            .joinToString("\t") { it.replace('\t', ' ').replace('\n', ' ') }
        // Keep the newest 20 changes
        return (old.history.lines().filter { it.isNotBlank() } + line).takeLast(20).joinToString("\n")
    }

    /** One history row split into its parts, or null for a damaged row. */
    data class HistoryRow(val at: Long, val gave: Boolean, val amount: String, val item: String, val note: String, val date: Long, val due: Long)

    fun historyRows(history: String): List<HistoryRow> = history.lines().filter { it.isNotBlank() }.mapNotNull { l ->
        val p = l.split('\t')
        if (p.size < 5) null else HistoryRow(
            p[0].toLongOrNull() ?: 0L, p[1] == "gave", p[2], p[3], p[4],
            p.getOrNull(5)?.toLongOrNull() ?: 0L, p.getOrNull(6)?.toLongOrNull() ?: 0L,
        )
    }.reversed()

    /**
     * Splits [total] into [parts] equal instalments (the last one takes the rounding leftover) and gives the day of each,
     * [everyDays] days apart, the first one [everyDays] days after [start]. Money is kept to 2 decimals.
     */
    fun instalments(total: BigDecimal, parts: Int, everyDays: Int, start: Long): List<Pair<Long, BigDecimal>> {
        if (parts < 1 || everyDays < 1 || total.signum() <= 0) return emptyList()
        val each = total.divide(BigDecimal(parts), 2, java.math.RoundingMode.DOWN)
        val out = ArrayList<Pair<Long, BigDecimal>>()
        var paid = BigDecimal.ZERO
        for (i in 1..parts) {
            val amount = if (i == parts) total - paid else each
            paid += amount
            val cal = Calendar.getInstance().apply { timeInMillis = start; add(Calendar.DAY_OF_MONTH, everyDays * i) }
            out += cal.timeInMillis to amount
        }
        return out
    }
}
