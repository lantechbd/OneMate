package com.lantechbd.onemate

import com.lantechbd.onemate.data.BadgeKind
import com.lantechbd.onemate.data.KhataCustomer
import com.lantechbd.onemate.data.KhataEntry
import com.lantechbd.onemate.data.KhataInsights
import com.lantechbd.onemate.data.KhataMessages
import com.lantechbd.onemate.data.KhataSort
import com.lantechbd.onemate.data.KhataTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.util.Calendar

class Version0199Test {
    private fun day(y: Int, m: Int, d: Int): Long = Calendar.getInstance().apply { set(y, m - 1, d, 0, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    private val today = day(2026, 12, 9)
    private fun customer(id: String, name: String = id) = KhataCustomer(id, name, "", day(2026, 1, 1))
    private fun entry(id: String, c: String, gave: Boolean, amount: String, date: Long, due: Long = 0L, created: Long = date) =
        KhataEntry(id, c, gave, amount, "", "", "", "", date, created, dueDate = due)

    @Test fun balanceAndOwingSince() {
        val es = listOf(
            entry("1", "a", true, "1000", day(2026, 10, 1)),
            entry("2", "a", false, "1000", day(2026, 10, 5)),
            entry("3", "a", true, "500", day(2026, 11, 1)),
            entry("4", "a", false, "100", day(2026, 11, 20)),
        )
        val s = KhataInsights.stat(customer("a"), es)
        assertEquals(BigDecimal("400"), s.balance)
        // The first debt was cleared on 5 Oct, the new one began on 1 Nov
        assertEquals(day(2026, 11, 1), s.owingSince)
        assertEquals(day(2026, 11, 20), s.last)
        assertEquals(38, KhataInsights.owingDays(s, today))
    }

    @Test fun settledCustomerOwesNothing() {
        val es = listOf(entry("1", "a", true, "50", day(2026, 12, 1)), entry("2", "a", false, "50", day(2026, 12, 2)))
        val s = KhataInsights.stat(customer("a"), es)
        assertEquals(0, s.balance.signum())
        assertEquals(0L, s.owingSince)
        assertTrue(KhataInsights.inTab(s, KhataTab.SETTLED))
        assertNull(KhataInsights.badge(s, today))
    }

    @Test fun badgesFollowDueDateThenAge() {
        val overdue = KhataInsights.stat(customer("o"), listOf(entry("1", "o", true, "10", day(2026, 12, 1), due = day(2026, 12, 6))))
        assertEquals(BadgeKind.OVERDUE, KhataInsights.badge(overdue, today)!!.kind)
        assertEquals(3, KhataInsights.badge(overdue, today)!!.days)
        val dueToday = KhataInsights.stat(customer("t"), listOf(entry("1", "t", true, "10", day(2026, 12, 1), due = today)))
        assertEquals(BadgeKind.DUE_TODAY, KhataInsights.badge(dueToday, today)!!.kind)
        val old30 = KhataInsights.stat(customer("x"), listOf(entry("1", "x", true, "10", day(2026, 11, 1))))
        assertEquals(BadgeKind.OLD_30, KhataInsights.badge(old30, today)!!.kind)
        val old60 = KhataInsights.stat(customer("y"), listOf(entry("1", "y", true, "10", day(2026, 9, 1))))
        assertEquals(BadgeKind.OLD_60, KhataInsights.badge(old60, today)!!.kind)
        val fresh = KhataInsights.stat(customer("f"), listOf(entry("1", "f", true, "10", day(2026, 12, 5))))
        assertNull(KhataInsights.badge(fresh, today))
    }

    @Test fun latestPromiseWinsAndPaidOffDropsIt() {
        val es = listOf(
            entry("1", "a", true, "100", day(2026, 12, 1), due = day(2026, 12, 5), created = 1L),
            entry("2", "a", false, "20", day(2026, 12, 3), due = day(2026, 12, 20), created = 2L),
        )
        assertEquals(day(2026, 12, 20), KhataInsights.stat(customer("a"), es).dueDate)
        val paid = es + entry("3", "a", false, "80", day(2026, 12, 4), created = 3L)
        assertEquals(0L, KhataInsights.stat(customer("a"), paid).dueDate)
    }

    @Test fun tabsFilterAndSort() {
        val a = KhataInsights.stat(customer("a", "Rahim"), listOf(entry("1", "a", true, "300", day(2026, 11, 1))))
        val b = KhataInsights.stat(customer("b", "Karim"), listOf(entry("2", "b", true, "900", day(2026, 12, 8))))
        val c = KhataInsights.stat(customer("c", "Salma"), listOf(entry("3", "c", false, "50", day(2026, 12, 2))))
        val d = KhataInsights.stat(customer("d", "Jabbar"), emptyList())
        val all = listOf(a, b, c, d)
        assertEquals(2, KhataInsights.count(all, KhataTab.GET))
        assertEquals(1, KhataInsights.count(all, KhataTab.GIVE))
        assertEquals(1, KhataInsights.count(all, KhataTab.SETTLED))
        assertEquals(listOf("b", "a", "d", "c"), KhataInsights.sort(all, KhataSort.MOST_DUE).map { it.customer.id })
        assertEquals(listOf("a", "b"), KhataInsights.sort(all, KhataSort.OLDEST_DUE).map { it.customer.id }.take(2))
        assertEquals(listOf("d", "b", "a", "c"), KhataInsights.sort(all, KhataSort.NAME).map { it.customer.id })
        assertEquals("b", KhataInsights.sort(all, KhataSort.RECENT).first().customer.id)
        assertEquals(listOf("b"), KhataInsights.filter(all, KhataTab.GET, "kar", false, today).map { it.customer.id })
    }

    @Test fun agingBuckets() {
        val a = KhataInsights.stat(customer("a"), listOf(entry("1", "a", true, "100", day(2026, 12, 1))))
        val b = KhataInsights.stat(customer("b"), listOf(entry("2", "b", true, "200", day(2026, 10, 25))))
        val c = KhataInsights.stat(customer("c"), listOf(entry("3", "c", true, "400", day(2026, 8, 1))))
        val g = KhataInsights.aging(listOf(a, b, c), today)
        assertEquals(BigDecimal("100"), g.d0to30)
        assertEquals(BigDecimal("200"), g.d31to60)
        assertEquals(BigDecimal("400"), g.d61plus)
        assertEquals(BigDecimal("700"), g.total)
    }

    @Test fun monthAndDayTotals() {
        val es = listOf(
            entry("1", "a", true, "100", day(2026, 12, 1)), entry("2", "a", false, "30", day(2026, 12, 9)),
            entry("3", "a", true, "999", day(2026, 11, 30)), entry("4", "a", true, "5", day(2026, 12, 9)),
        )
        val m = KhataInsights.month(es, 2026, Calendar.DECEMBER)
        assertEquals(BigDecimal("105"), m.gave)
        assertEquals(BigDecimal("30"), m.got)
        val t = KhataInsights.day(es, today)
        assertEquals(BigDecimal("5"), t.gave)
        assertEquals(BigDecimal("30"), t.got)
    }

    @Test fun topDebtorsAreBiggestFirst() {
        val s = (1..12).map { KhataInsights.stat(customer("c$it"), listOf(entry("e$it", "c$it", true, (it * 10).toString(), day(2026, 12, 1)))) }
        val top = KhataInsights.topDebtors(s, 10)
        assertEquals(10, top.size)
        assertEquals("c12", top.first().customer.id)
        assertEquals("c3", top.last().customer.id)
    }

    @Test fun instalmentsAddUpExactly() {
        val plan = KhataInsights.instalments(BigDecimal("1000"), 3, 30, day(2026, 12, 9))
        assertEquals(3, plan.size)
        assertEquals(BigDecimal("1000.00"), plan.fold(BigDecimal.ZERO) { a, p -> a + p.second })
        assertEquals(BigDecimal("333.33"), plan[0].second)
        assertEquals(BigDecimal("333.34"), plan[2].second)
        assertEquals(day(2027, 1, 8), plan[0].first)
        assertTrue(KhataInsights.instalments(BigDecimal.ZERO, 3, 30, today).isEmpty())
    }

    @Test fun editHistoryKeepsOldVersionsOnlyWhenChanged() {
        val old = entry("1", "a", true, "100", day(2026, 12, 1))
        assertEquals("", KhataInsights.addHistory(old, old.copy(geo = "x"), 5L))
        val h1 = KhataInsights.addHistory(old, old.copy(amount = "150"), 111L)
        val rows = KhataInsights.historyRows(h1)
        assertEquals(1, rows.size)
        assertEquals("100", rows[0].amount)
        assertEquals(111L, rows[0].at)
        val h2 = KhataInsights.addHistory(old.copy(amount = "150", history = h1), old.copy(amount = "175"), 222L)
        assertEquals(listOf("150", "100"), KhataInsights.historyRows(h2).map { it.amount })
        // Only the newest 20 stay
        var h = ""
        for (i in 1..25) h = KhataInsights.addHistory(old.copy(amount = i.toString(), history = h), old.copy(amount = "x"), i.toLong())
        assertEquals(20, KhataInsights.historyRows(h).size)
    }

    @Test fun reminderTextsCarryNameAmountAndDate() {
        for (tone in 0..2) {
            val bn = KhataMessages.reminder(tone, true, "করিম", "৳ 8,500", "১০ ডিসেম্বর", "রহমান স্টোর")
            assertTrue(bn.contains("করিম") && bn.contains("8,500") && bn.contains("১০ ডিসেম্বর") && bn.contains("রহমান স্টোর"))
            val en = KhataMessages.reminder(tone, false, "Karim", "৳ 8,500", "", "")
            assertTrue(en.contains("Karim") && en.contains("8,500") && !en.contains("return date"))
        }
        assertEquals("8801712345678", KhataMessages.waNumber("+8801712345678"))
    }
}
