package com.lantechbd.onemate.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.CashStore
import com.lantechbd.onemate.data.ExportFormat
import com.lantechbd.onemate.data.ExportTable
import com.lantechbd.onemate.data.KhataReport
import com.lantechbd.onemate.data.TableExport
import com.lantechbd.onemate.engine.CashBill
import com.lantechbd.onemate.engine.CashBook
import com.lantechbd.onemate.engine.CashCats
import com.lantechbd.onemate.engine.CashEntry
import com.lantechbd.onemate.engine.CashKinds
import com.lantechbd.onemate.engine.CashMath
import com.lantechbd.onemate.engine.CashWallet
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// ---------------------------------------------------------------------------------------------
// v0.1.453: the report, the budget, the bills, the wallets, the settings and the Recycle Bin of the cashbook
// ---------------------------------------------------------------------------------------------

// ---- report ---------------------------------------------------------------------------------------------------------

@Composable
internal fun CashReportPage(b: CashBook, lines: List<CashEntry>, today: LocalDate) {
    val bn = calBn
    var which by remember { mutableStateOf(0) }
    var from by remember { mutableStateOf(today.withDayOfMonth(1)) }
    var to by remember { mutableStateOf(today) }
    var income by remember { mutableStateOf(false) }
    var all by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    val (a, z) = when (which) {
        0 -> cashPeriod(today, 0)
        1 -> cashPeriod(today, -1)
        2 -> today.withDayOfYear(1) to LocalDate.of(today.year, 12, 31)
        else -> from to to
    }
    val (got, spent) = remember(lines, a, z) { CashMath.sums(lines, a.toEpochDay(), z.toEpochDay()) }
    val parts = remember(lines, a, z, income) { CashMath.byCat(lines, a.toEpochDay(), z.toEpochDay(), income) }
    val sum = parts.sumOf { it.second }
    val percents = CashMath.percents(parts.map { it.second })

    IslamChips(listOf(t("This month", "এই মাস"), t("Last month", "গত মাস"), t("Year", "বছর"), t("Dates", "তারিখ")), which) { which = it }
    if (which == 3) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CalValueBox(CalText.dateBox(from, bn), Modifier.weight(1f), CalIcons.calendar) { picking = 1 }
        CalValueBox(CalText.dateBox(to, bn), Modifier.weight(1f), CalIcons.calendar) { picking = 2 }
    }
    CalCard {
        Row(Modifier.fillMaxWidth()) {
            listOf(Triple(t("Income", "আয়"), got, CashInk.income), Triple(t("Expense", "খরচ"), spent, CashInk.expense), Triple(t("Saved", "জমা"), got - spent, if (got < spent) CashInk.expense else CalInk.accent)).forEach { (name, v, ink) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    CalTxt(name, 12, CalInk.muted, lines = 1)
                    CalTxt(CashText.money(v, bn), 17, ink, FontWeight.SemiBold, lines = 1)
                }
            }
        }
    }
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CalTxt(if (income) t("Where the money came from", "টাকা কোথা থেকে এলো") else t("Where the money went", "টাকা কোথায় গেল"), 15, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f), lines = 1)
            CalPick(listOf(t("Expense", "খরচ"), t("Income", "আয়")), if (income) 1 else 0, plain = true) { income = it == 1; all = false }
        }
        if (parts.isEmpty()) CalTxt(t("Nothing in these days.", "এই দিনগুলোতে কিছু নেই।"), 14, CalInk.muted, modifier = Modifier.padding(vertical = 12.dp))
        else Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            val inks = parts.map { CashInk.of(catOf(it.first).colour) }
            val gap = CalInk.card
            Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(112.dp)) {
                    val wide = 18.dp.toPx()
                    val corner = Offset(wide / 2f, wide / 2f)
                    val box = Size(size.width - wide, size.height - wide)
                    var at = -90f
                    parts.forEachIndexed { i, (_, v) ->
                        val turn = (v * 360.0 / sum).toFloat()
                        drawArc(inks[i], at, turn, false, corner, box, style = Stroke(wide))
                        at += turn
                    }
                    // Thin gaps between the parts
                    if (parts.size > 1) parts.forEach { (_, v) ->
                        drawArc(gap, at - 0.9f, 1.8f, false, corner, box, style = Stroke(wide + 2f))
                        at += (v * 360.0 / sum).toFloat()
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CalTxt(t("Total", "মোট"), 11, CalInk.muted, lines = 1)
                    CalTxt(CashText.money(sum, bn), if (sum >= 100_000_00L) 12 else 14, weight = FontWeight.SemiBold, lines = 1)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                parts.take(6).forEachIndexed { i, (cat, _) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(9.dp).clip(RoundedCornerShape(3.dp)).background(inks[i]))
                        CalTxt(catName(cat), 13, modifier = Modifier.weight(1f), lines = 1)
                        CalTxt(CashText.num(percents[i], bn) + "%", 13, weight = FontWeight.SemiBold, lines = 1)
                    }
                }
            }
        }
    }
    if (parts.isNotEmpty()) CalCard {
        (if (all) parts else parts.take(5)).forEachIndexed { i, (cat, v) ->
            if (i > 0) CalDivider()
            val c = catOf(cat)
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                CashBox(CashIcons.cats.getOrElse(c.icon) { CashIcons.cats[17] }, CashInk.of(c.colour), 32, 11)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        CalTxt(CashCats.name(c, bn), 14, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f), lines = 1)
                        CalTxt(CashText.money(v, bn), 14, weight = FontWeight.SemiBold, lines = 1)
                    }
                    CashBar(v.toFloat() / parts[0].second, CashInk.of(c.colour))
                }
            }
        }
        if (parts.size > 5) CalTxt(
            if (all) t("Show fewer", "কম দেখুন") else t("Show all ${parts.size}", "সব ${CashText.num(parts.size, true)}টি দেখুন"), 13, CalInk.accent, FontWeight.SemiBold,
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { all = !all }.padding(8.dp), TextAlign.Center,
        )
    }
    SixMonths(lines, today)
    if (which == 0) SameDays(lines, today)
    CashWide(t("Download: PDF, Excel, picture", "নামান: PDF, Excel, ছবি"), 2, Modifier.fillMaxWidth(), height = 46) { saving = true }

    if (picking != 0) CalDateDialog(if (picking == 1) from else to, { picking = 0 }) { d ->
        if (picking == 1) { from = d; if (to.isBefore(d)) to = d } else { to = d; if (from.isAfter(d)) from = d }
        picking = 0
    }
    if (saving) SaveReport(b, lines.filter { it.day in a.toEpochDay()..z.toEpochDay() }, a, z) { saving = false }
}

/** Income and expense of the last six months. */
@Composable
private fun SixMonths(lines: List<CashEntry>, today: LocalDate) {
    val bn = calBn
    val months = remember(lines, today, CashStore.data.settings.monthStart) { (-5..0).map { n -> cashPeriod(today, n).let { (a, z) -> a to CashMath.sums(lines, a.toEpochDay(), z.toEpochDay()) } } }
    val top = months.maxOf { Math.max(it.second.first, it.second.second) }
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CalTxt(t("Six months", "ছয় মাস"), 15, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            listOf(t("Income", "আয়") to CashInk.income, t("Expense", "খরচ") to CashInk.expense).forEach { (name, ink) ->
                Box(Modifier.size(9.dp).clip(RoundedCornerShape(3.dp)).background(ink.copy(alpha = 0.75f)))
                CalTxt(name, 12, CalInk.muted, lines = 1)
            }
        }
        Row(Modifier.fillMaxWidth().height(112.dp).padding(top = 10.dp), verticalAlignment = Alignment.Bottom) {
            months.forEach { (_, v) ->
                Row(Modifier.weight(1f).height(102.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)) {
                    listOf(v.first to CashInk.income, v.second to CashInk.expense).forEach { (x, ink) ->
                        val h = if (top <= 0L) 0f else 102f * x / top
                        Box(Modifier.width(14.dp).height(Math.max(h, if (x > 0L) 3f else 1f).dp).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)).background(if (x > 0L) ink.copy(alpha = 0.75f) else CashInk.track))
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(CalInk.line))
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            months.forEachIndexed { i, (a, v) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    CalTxt(CashText.monthShort(a.monthValue, bn), 11, if (i == 5) CalInk.accent else CalInk.muted, if (i == 5) FontWeight.SemiBold else FontWeight.Normal, lines = 1)
                    CalTxt(if (v.second == 0L) "–" else thousands(v.second, bn), 10, CashInk.expense, lines = 1)
                }
            }
        }
    }
}

/** 2758000 coins as "27.6k" or "২৭.৬ হা.", so it fits under a bar. */
private fun thousands(v: Long, bn: Boolean): String {
    val n = v / 100.0
    val text = if (n < 1000) Math.round(n).toString() else if (n < 100_000) String.format(java.util.Locale.US, "%.1f", n / 1000).removeSuffix(".0") else if (bn) String.format(java.util.Locale.US, "%.1f", n / 100_000).removeSuffix(".0") else Math.round(n / 1000).toString()
    val unit = if (n < 1000) "" else if (bn) (if (n < 100_000) " হা." else " লাখ") else "k"
    return (if (bn) text.map { if (it in '0'..'9') '০' + (it - '0') else it }.joinToString("") else text) + unit
}

/** This month beside the same days of the last one. */
@Composable
private fun SameDays(lines: List<CashEntry>, today: LocalDate) {
    val bn = calBn
    val (a, _) = cashPeriod(today, 0)
    val (p, pEnd) = cashPeriod(today, -1)
    val until = p.plusDays(ChronoUnit.DAYS.between(a, today)).let { if (it.isAfter(pEnd)) pEnd else it }
    val now = CashMath.sums(lines, a.toEpochDay(), today.toEpochDay()).second
    val before = CashMath.sums(lines, p.toEpochDay(), until.toEpochDay()).second
    if (before == 0L) return
    val less = before - now
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            CashBox(CashIcons.chart, if (less >= 0L) CashInk.income else CashInk.expense)
            Column(Modifier.weight(1f)) {
                CalTxt(t("By ${CashText.dayMonth(until, false)} you had spent ${CashText.money(before, false)}.", "গত মাসে ${CashText.num(until.dayOfMonth, true)} তারিখ পর্যন্ত খরচ ছিল ${CashText.money(before, true)}।"), 13)
                CalTxt(
                    if (less == 0L) t("The same this month.", "এ মাসেও একই।") else if (less > 0L) t("${CashText.money(less, false)} less this month.", "এ মাসে ${CashText.money(less, true)} টাকা কম।")
                    else t("${CashText.money(-less, false)} more this month.", "এ মাসে ${CashText.money(-less, true)} টাকা বেশি।"),
                    13, if (less >= 0L) CashInk.income else CashInk.expense, FontWeight.SemiBold,
                )
            }
        }
    }
}

/** The days of the report as a file: kept on the phone or shared. */
@Composable
private fun SaveReport(b: CashBook, lines: List<CashEntry>, from: LocalDate, to: LocalDate, onClose: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var format by remember { mutableStateOf(ExportFormat.PDF) }
    var file by remember { mutableStateOf<java.io.File?>(null) }
    fun make(): java.io.File? = try {
        // Excel gets plain numbers so that it can add them up
        val plain = format == ExportFormat.XLSX
        fun m(v: Long) = if (v == 0L) "" else if (plain) CashMath.typed(v) else CashText.money(v, bn)
        val (income, expense) = CashMath.sums(lines, from.toEpochDay(), to.toEpochDay())
        val rows = lines.sortedWith(compareBy<CashEntry> { it.day }.thenBy { it.id }).map { e ->
            listOf(
                if (plain) LocalDate.ofEpochDay(e.day).toString() else CalText.dateBox(LocalDate.ofEpochDay(e.day), bn), e.note,
                if (e.type == 2) t("Transfer", "টাকা সরানো") + (if (plain) " " + CashMath.typed(e.amount) else " " + CashText.money(e.amount, bn)) else catName(e.cat),
                if (e.type == 2) entryUnder(e, b) else walletName(b.wallets.firstOrNull { it.id == e.wallet }), if (e.type == 1) m(e.amount) else "", if (e.type == 0) m(e.amount) else "",
            )
        }
        val end = listOf(
            listOf("", "", "", t("Total", "মোট"), m(income), m(expense)),
            listOf("", "", "", t("Saved", "জমা"), if (income >= expense) m(income - expense) else "", if (income < expense) m(expense - income) else ""),
        )
        val days = CalText.dateBox(from, bn) + " – " + CalText.dateBox(to, bn)
        TableExport.create(
            context, ExportTable(t("Cashbook", "ক্যাশবুক") + " · " + b.name + " · " + days, listOf(t("Date", "তারিখ"), t("Note", "বিবরণ"), t("Category", "খাত"), t("Wallet", "ওয়ালেট"), t("Income", "আয়"), t("Expense", "খরচ")), rows + end),
            format, "OneMate-Cashbook-$from-to-$to",
        )
    } catch (ex: Exception) {
        com.lantechbd.onemate.data.ProblemLog.add(context, "export", "cashbook: " + ex.message)
        Toast.makeText(context, t("Could not make the file.", "ফাইলটি বানানো যায়নি।"), Toast.LENGTH_LONG).show()
        null
    }
    val saver = rememberLauncherForActivityResult(com.lantechbd.onemate.data.CreateAnyDocument()) { uri ->
        val f = file
        if (uri != null && f != null) {
            val ok = KhataReport.save(context, f, uri)
            Toast.makeText(context, if (ok) t("File saved.", "ফাইল সেভ হয়েছে।") else t("Could not save the file.", "ফাইল সেভ করা যায়নি।"), Toast.LENGTH_LONG).show()
            if (ok) onClose()
        }
    }
    CalDialog(onClose) {
        CalTxt(t("Download the report", "রিপোর্ট নামান"), 17, weight = FontWeight.SemiBold)
        CalTxt(CalText.dateBox(from, bn) + " – " + CalText.dateBox(to, bn) + " · " + CashText.num(lines.size, bn) + t(" entries", "টি লেনদেন"), 13, CalInk.muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(ExportFormat.PDF to "PDF", ExportFormat.XLSX to "Excel", ExportFormat.PNG to t("Picture", "ছবি")).forEach { (f, name) -> CalChip(name, format == f) { format = f } }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CalButton(t("Share", "শেয়ার"), Modifier.weight(1f), height = 44) { make()?.let { shareMade(context, it, format.mime) } }
            CalButton(t("Save on the phone", "ফোনে রাখুন"), Modifier.weight(1f), height = 44) {
                val f = make()
                if (f != null) {
                    file = f
                    try { saver.launch(f.name to format.mime) } catch (ex: Exception) { Toast.makeText(context, t("Could not open the save screen.", "সেভ করার স্ক্রিন খোলা যায়নি।"), Toast.LENGTH_LONG).show() }
                }
            }
        }
    }
}

private fun shareMade(context: Context, file: java.io.File, mime: String) {
    try {
        val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply { type = mime; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        context.startActivity(Intent.createChooser(send, "OneMate"))
    } catch (ex: Exception) { Toast.makeText(context, t("Could not share the file.", "ফাইল শেয়ার করা যায়নি।"), Toast.LENGTH_SHORT).show() }
}

// ---- budget ---------------------------------------------------------------------------------------------------------

@Composable
internal fun CashBudgetPage(b: CashBook, lines: List<CashEntry>, today: LocalDate, onNotify: () -> Unit, onEdit: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val whole = CashMath.budget(b)
    if (whole <= 0L) {
        CalCard {
            Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CashBox(CashIcons.chart, CalInk.accent, 54, 18)
                CalTxt(t("How much may be spent in a month?", "মাসে কত খরচ করবেন?"), 17, weight = FontWeight.SemiBold, align = TextAlign.Center)
                CalTxt(t("Set an amount for the month and for each category. You see what is left, and you are told when one is nearly used.", "পুরো মাসের ও প্রতিটি খাতের টাকা ঠিক করুন। কত বাকি তা দেখা যাবে, আর প্রায় শেষ হলে জানানো হবে।"), 13, CalInk.muted, align = TextAlign.Center)
            }
        }
        CashWide(t("Set the budget", "বাজেট ঠিক করুন"), 2, Modifier.fillMaxWidth(), onClick = onEdit)
        return
    }
    val (from, to) = cashPeriod(today, 0)
    val spent = CashMath.sums(lines, from.toEpochDay(), to.toEpochDay()).second
    val parts = CashMath.byCat(lines, from.toEpochDay(), to.toEpochDay(), false).toMap()
    val left = whole - spent
    val days = ChronoUnit.DAYS.between(today, to) + 1L
    fun ink(used: Long, limit: Long) = if (used > limit) CashInk.expense else if (used * 100L >= limit * 80L && used < limit) CashInk.of(2) else if (used == limit) CashInk.of(0) else CashInk.income
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CalTxt(if (from.dayOfMonth == 1) t("Budget of ${CalText.month(from.monthValue, false)}", "${CalText.month(from.monthValue, true)} মাসের বাজেট") else CashText.period(from, to, bn), 13, CalInk.muted, modifier = Modifier.weight(1f), lines = 1)
            Row(Modifier.clip(RoundedCornerShape(9.dp)).clickable(onClick = onEdit).padding(5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                SvgIcon(CashIcons.pen, 15.dp, CalInk.accent, 2f)
                CalTxt(t("Change", "বদলান"), 13, CalInk.accent, FontWeight.SemiBold)
            }
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalTxt(CashText.taka(Math.abs(left), bn), 28, if (left < 0L) CashInk.expense else GColors.TextPrimary, FontWeight.SemiBold, lines = 1)
            CalTxt(if (left < 0L) t("over", "বেশি") else t("left", "বাকি"), 15, CalInk.muted, modifier = Modifier.padding(bottom = 5.dp))
        }
        Spacer(Modifier.height(9.dp))
        CashBar(spent.toFloat() / whole, if (left < 0L) CashInk.expense else CashInk.income, height = 9)
        Row(Modifier.fillMaxWidth().padding(top = 7.dp)) {
            CalTxt(CashText.money(spent, bn), 13, weight = FontWeight.SemiBold)
            CalTxt(t(" of ", " / ") + CashText.money(whole, bn), 13, CalInk.muted, modifier = Modifier.weight(1f))
            CalTxt(CashText.num(CashText.percent(spent, whole), bn) + t("% used", "% খরচ হয়েছে"), 13, CalInk.muted)
        }
        if (left > 0L && days > 0L) {
            Spacer(Modifier.height(9.dp))
            CalDivider()
            Row(Modifier.fillMaxWidth().padding(top = 9.dp)) {
                CalTxt(t("You can spend each day", "দিনে খরচ করা যাবে"), 13, CalInk.muted, modifier = Modifier.weight(1f))
                CalTxt(t("${CashText.money(left / days / 100L * 100L, false)} for $days days", "${CashText.money(left / days / 100L * 100L, true)} টাকা, ${CashText.num(days.toInt(), true)} দিন"), 13, CalInk.accent, FontWeight.SemiBold)
            }
        }
    }
    if (b.budgets.isNotEmpty()) CalCard {
        b.budgets.entries.sortedByDescending { (parts[it.key] ?: 0L).toDouble() / it.value }.forEachIndexed { i, (id, limit) ->
            if (i > 0) CalDivider()
            val c = catOf(id)
            val used = parts[id] ?: 0L
            Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                CashBox(CashIcons.cats.getOrElse(c.icon) { CashIcons.cats[17] }, CashInk.of(c.colour))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        CalTxt(CashCats.name(c, bn), 14, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f), lines = 1)
                        CalTxt(CashText.money(used, bn), 14, weight = FontWeight.SemiBold)
                        CalTxt(" / " + CashText.money(limit, bn), 14, CalInk.muted)
                    }
                    CashBar(used.toFloat() / limit, ink(used, limit))
                    Row(Modifier.fillMaxWidth()) {
                        CalTxt(
                            if (used > limit) t("${CashText.money(used - limit, false)} over", "${CashText.money(used - limit, true)} বেশি") else if (used == limit) t("all used", "সব শেষ") else t("${CashText.money(limit - used, false)} left", "${CashText.money(limit - used, true)} বাকি"),
                            12, if (used > limit) CashInk.expense else CalInk.muted, if (used > limit) FontWeight.SemiBold else FontWeight.Normal, Modifier.weight(1f),
                        )
                        CalTxt(CashText.num(CashText.percent(used, limit), bn) + "%", 12, CalInk.muted)
                    }
                }
            }
        }
    }
    val s = CashStore.data.settings
    CalCard { IslamSwitch(t("Tell me at 80%", "৮০% হলে জানান"), t("A notification when a budget is nearly used", "বাজেট প্রায় শেষ হলে নোটিফিকেশন আসবে"), s.budgetTell) { CashStore.saveSettings(context, s.copy(budgetTell = it)); if (it) onNotify() } }
}

// ---- bills ----------------------------------------------------------------------------------------------------------

@Composable
internal fun CashBillsPage(b: CashBook, today: LocalDate, onNotify: () -> Unit, onEntry: (CashEntry) -> Unit, onOpen: (CashBill) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val now = CashMath.monthIndex(today)
    var paying by remember { mutableStateOf<Pair<CashBill, Int>?>(null) }
    val open = b.bills.filter { !it.income }.flatMap { x -> CashMath.unpaid(x, today).map { x to it } }.sortedBy { CashMath.due(it.first, it.second) }
    val paid = b.bills.filter { !it.income && now in it.paid }
    val comes = b.bills.filter { it.income && CashMath.falls(it, now) }
    val later = b.bills.filter { x -> !CashMath.falls(x, now) && CashMath.unpaid(x, today).isEmpty() }
    fun fresh() = onOpen(CashBill(CashStore.newId(), false, "", "bills", 0L, (b.wallets.firstOrNull { !it.hidden } ?: b.wallets.first()).id, today.dayOfMonth, 1, now))
    val month = CalText.month(today.monthValue, bn)
    if (b.bills.isEmpty()) CalCard {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CashBox(CashIcons.bill, CalInk.accent, 54, 18)
            CalTxt(t("Bills that come every month", "যে বিল প্রতি মাসে আসে"), 17, weight = FontWeight.SemiBold, align = TextAlign.Center)
            CalTxt(t("Gas, electricity, rent, school fee. Press Paid and the expense is written by itself.", "গ্যাস, বিদ্যুৎ, বাড়ি ভাড়া, স্কুলের বেতন। দিয়ে “দিয়েছি” চাপলে খরচ নিজে থেকেই লেখা হবে।"), 13, CalInk.muted, align = TextAlign.Center)
        }
    } else CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                CalTxt(t("Still to pay in $month", "$month মাসে আরও দিতে হবে"), 13, CalInk.muted)
                CalTxt(CashText.taka(open.sumOf { it.first.amount }, bn), 24, if (open.isEmpty()) CashInk.income else CashInk.expense, FontWeight.SemiBold, lines = 1)
            }
            Column(horizontalAlignment = Alignment.End) {
                CalTxt(CashText.num(open.size, bn) + t(if (open.size == 1) " bill" else " bills", "টি বিল"), 13, CalInk.muted)
                open.firstOrNull { !CashMath.due(it.first, it.second).isBefore(today) }?.let { CalTxt(t("next ", "পরেরটি ") + CalText.away(ChronoUnit.DAYS.between(today, CashMath.due(it.first, it.second)), bn), 13, CalInk.accent, FontWeight.SemiBold) }
            }
        }
    }
    if (open.isNotEmpty()) CalHead(t("TO PAY", "যা দিতে হবে"))
    if (open.isNotEmpty()) CalCard {
        open.forEachIndexed { i, (x, m) ->
            if (i > 0) CalDivider()
            val due = CashMath.due(x, m)
            val c = catOf(x.cat)
            CalLine(CashIcons.cats.getOrElse(c.icon) { CashIcons.cats[17] }, if (due.isBefore(today)) CashInk.expense else CashInk.of(c.colour), x.name, CalText.dayLine(due, bn) + " · " + CalText.away(ChronoUnit.DAYS.between(today, due), bn), onClick = { onOpen(x) }) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CalTxt(CashText.money(x.amount, bn), 15, weight = FontWeight.SemiBold, lines = 1)
                    CalButton(t("Mark paid", "দিয়েছি"), height = 30) { paying = x to m }
                }
            }
        }
    }
    if (paid.isNotEmpty()) CalHead(t("PAID THIS MONTH", "এ মাসে দেওয়া হয়েছে"))
    if (paid.isNotEmpty()) CalCard {
        paid.forEachIndexed { i, x ->
            if (i > 0) CalDivider()
            val e = b.entries.firstOrNull { it.id == x.paid[now] }
            val c = catOf(x.cat)
            CalLine(CashIcons.cats.getOrElse(c.icon) { CashIcons.cats[17] }, CashInk.of(c.colour), x.name, if (e == null) "" else CashText.dayMonth(LocalDate.ofEpochDay(e.day), bn) + " · " + walletName(b.wallets.firstOrNull { it.id == e.wallet }), onClick = { if (e != null) onEntry(e) else onOpen(x) }) {
                Column(horizontalAlignment = Alignment.End) { CalTxt(CashText.money(e?.amount ?: x.amount, bn), 15, weight = FontWeight.SemiBold, lines = 1); Ticked(t("Paid", "দেওয়া হয়েছে")) }
            }
        }
    }
    if (comes.isNotEmpty()) CalHead(t("REGULAR INCOME", "নিয়মিত আয়"))
    if (comes.isNotEmpty()) CalCard {
        comes.forEachIndexed { i, x ->
            if (i > 0) CalDivider()
            val e = b.entries.firstOrNull { it.id == x.paid[now] }
            val c = catOf(x.cat)
            CalLine(CashIcons.cats.getOrElse(c.icon) { CashIcons.cats[17] }, CashInk.of(c.colour), x.name, CashText.dayMonth(CashMath.due(x, now), bn) + " · " + walletName(b.wallets.firstOrNull { it.id == x.wallet }), onClick = { onOpen(x) }) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CalTxt(CashText.signed(e?.amount ?: x.amount, bn), 15, CashInk.income, FontWeight.SemiBold, lines = 1)
                    if (now in x.paid) Ticked(t("Received", "পেয়েছি")) else CalButton(t("Received", "পেয়েছি"), height = 30) { paying = x to now }
                }
            }
        }
    }
    if (later.isNotEmpty()) CalHead(t("LATER", "পরে"))
    if (later.isNotEmpty()) CalCard {
        later.forEachIndexed { i, x ->
            if (i > 0) CalDivider()
            val c = catOf(x.cat)
            CalLine(CashIcons.cats.getOrElse(c.icon) { CashIcons.cats[17] }, CashInk.of(c.colour), x.name, CashMath.nextDue(x, today)?.let { CalText.dateOnly(it, bn) } ?: "", onClick = { onOpen(x) }) { CalTxt(CashText.money(x.amount, bn), 15, weight = FontWeight.SemiBold, lines = 1) }
        }
    }
    val s = CashStore.data.settings
    if (b.bills.isNotEmpty()) CalCard { IslamSwitch(t("Remind me", "মনে করিয়ে দিন"), t("A day before, at ", "এক দিন আগে, ") + islamTime(s.billAt, bn), s.billRemind) { CashStore.saveSettings(context, s.copy(billRemind = it)); if (it) onNotify() } }
    CashWide("+  " + t("Add a bill or regular income", "বিল বা নিয়মিত আয় যোগ করুন"), 2, Modifier.fillMaxWidth(), height = 48) { fresh() }
    paying?.let { (x, m) -> PayDialog(x, m, b, today) { paying = null } }
}

@Composable
private fun Ticked(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        SvgIcon(CalIcons.tick, 13.dp, CashInk.income, 2.8f)
        CalTxt(text, 12, CashInk.income, FontWeight.SemiBold, lines = 1)
    }
}

/** How much was paid and from where; the amount of a bill can be another one each month. */
@Composable
private fun PayDialog(x: CashBill, month: Int, b: CashBook, today: LocalDate, onClose: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var amount by remember { mutableStateOf(if (x.amount == 0L) "" else CashMath.typed(x.amount)) }
    var wallet by remember { mutableStateOf(x.wallet) }
    var day by remember { mutableStateOf(today) }
    var dateOpen by remember { mutableStateOf(false) }
    CalDialog(onClose) {
        CalTxt(x.name, 17, weight = FontWeight.SemiBold)
        CashNumber(amount, Modifier.fillMaxWidth()) { amount = it }
        CalHead(if (x.income) t("Came into", "কোথায় জমা হলো") else t("Paid from", "কোথা থেকে দিলেন"))
        WalletChips(b.wallets.filter { !it.hidden }, wallet) { wallet = it }
        CalValueBox((if (day == today) t("Today, ", "আজ, ") else "") + CashText.dayMonth(day, bn), icon = CalIcons.calendar) { dateOpen = true }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CalButton(t("Cancel", "বাতিল"), Modifier.weight(1f), height = 44, onClick = onClose)
            CashWide(if (x.income) t("Received", "পেয়েছি") else t("Paid", "দিয়েছি"), 1, Modifier.weight(1f), height = 44) {
                val coins = CashMath.coins(amount) ?: 0L
                if (coins <= 0L) Toast.makeText(context, t("Type the amount.", "টাকার অঙ্ক লিখুন।"), Toast.LENGTH_SHORT).show() else { CashStore.pay(context, x, month, coins, wallet, day); onClose() }
            }
        }
    }
    if (dateOpen) CalDateDialog(day, { dateOpen = false }) { day = it; dateOpen = false }
}

// ---- wallets --------------------------------------------------------------------------------------------------------

@Composable
internal fun CashWalletsPage(b: CashBook, lines: List<CashEntry>, today: LocalDate, onTransfer: () -> Unit, onEntry: (CashEntry) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val now = today.toEpochDay()
    var open by remember { mutableStateOf<CashWallet?>(null) }
    var fresh by remember { mutableStateOf(false) }
    val shown = b.wallets.filter { !it.hidden }
    val hidden = b.wallets.filter { it.hidden }
    CalCard {
        CalTxt(t("All together", "সব মিলিয়ে"), 13, CalInk.muted)
        CalTxt(CashText.taka(b.wallets.sumOf { CashMath.balance(it, lines, now) }, bn), 28, weight = FontWeight.SemiBold, lines = 1)
    }
    CalCard {
        (shown + hidden).forEachIndexed { i, w ->
            if (i > 0) CalDivider()
            val has = CashMath.balance(w, lines, now)
            CalLine(CashIcons.wallet(w.kind), if (w.hidden) CalInk.muted else CashInk.wallet(w.kind), walletName(w), if (w.hidden) t("Hidden", "লুকানো") else CashKinds.under(w.kind, bn), onClick = { open = w }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CalTxt(CashText.money(has, bn), 15, if (has < 0L) CashInk.expense else GColors.TextPrimary, FontWeight.SemiBold, lines = 1)
                    SvgIcon(CalIcons.right, 17.dp, CalInk.muted, 2.1f)
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CalButton("⇄  " + t("Transfer", "টাকা সরানো"), Modifier.weight(1f), height = 44, onClick = onTransfer)
        CalButton("+  " + t("New wallet", "নতুন ওয়ালেট"), Modifier.weight(1f), height = 44) { fresh = true }
    }
    shown.firstOrNull { it.kind == 0 }?.let { w ->
        var counted by remember { mutableStateOf("") }
        val has = CashMath.balance(w, lines, now)
        val diff = CashMath.coins(counted)?.let { it - has }
        CalHead(t("COUNT THE CASH", "হাতের টাকা মেলান"))
        CalCard {
            CalTxt(t("Count the money in your hand and see if it agrees with the book.", "হাতের টাকা গুনে দেখুন, হিসাবের সাথে মেলে কি না।"), 13, CalInk.muted)
            Row(Modifier.fillMaxWidth().padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    CalTxt(t("In the book", "হিসাবে আছে"), 12, CalInk.muted)
                    CalTxt(CashText.money(has, bn), 18, weight = FontWeight.SemiBold, lines = 1)
                }
                Column(Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    CalTxt(t("You counted", "গুনে পেলেন"), 12, CalInk.muted)
                    CashNumber(counted, Modifier.fillMaxWidth()) { counted = it }
                }
            }
            if (diff != null) Row(Modifier.fillMaxWidth().padding(top = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    CalTxt(t("Difference", "পার্থক্য"), 12, CalInk.muted)
                    CalTxt(if (diff == 0L) t("None, it agrees", "নেই, মিলে গেছে") else CashText.signed(diff, bn), 17, if (diff == 0L) CashInk.income else CashInk.expense, FontWeight.SemiBold, lines = 1)
                }
                if (diff != 0L) CalButton(t("Save the difference", "পার্থক্য লিখে রাখুন"), height = 40) {
                    CashStore.saveEntry(context, CashEntry(CashStore.newId(), if (diff > 0L) 1 else 0, Math.abs(diff), if (diff > 0L) "adjustin" else "adjust", w.id, 0L, now), 0)
                    counted = ""
                }
            }
        }
    }
    val moves = lines.filter { it.type == 2 }.take(10)
    if (moves.isNotEmpty()) {
        CalHead(t("TRANSFERS", "টাকা সরানো"))
        CalCard { moves.forEachIndexed { i, e -> if (i > 0) CalDivider(); EntryLine(e, b, CashText.dayMonth(LocalDate.ofEpochDay(e.day), bn) + " · " + entryUnder(e, b)) { onEntry(e) } } }
        IslamNote(t("Money that only moves between wallets is neither income nor expense.", "এক ওয়ালেট থেকে আরেকটিতে সরানো টাকা আয়ও নয়, খরচও নয়।"))
    }
    if (fresh) WalletDialog(null, b, { fresh = false }) { w -> CashStore.updateBook(context) { it.copy(wallets = it.wallets + w) }; fresh = false }
    open?.let { w -> WalletDialog(w, b, { open = null }) { n -> CashStore.updateBook(context) { k -> k.copy(wallets = k.wallets.map { if (it.id == n.id) n else it }) }; open = null } }
}

@Composable
private fun WalletDialog(old: CashWallet?, b: CashBook, onClose: () -> Unit, onDone: (CashWallet) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var kind by remember { mutableStateOf(old?.kind ?: 3) }
    var name by remember { mutableStateOf(old?.let { CashKinds.name(it, UiSettings.shownBangla) } ?: "") }
    var start by remember { mutableStateOf(old?.let { if (it.start == 0L) "" else CashMath.typed(Math.abs(it.start)) } ?: "") }
    fun done(hide: Boolean) {
        val same = name.isBlank() || name.trim() == CashKinds.name(CashWallet(0L, kind), UiSettings.shownBangla)
        onDone(CashWallet(old?.id ?: CashStore.newId(), kind, if (same) "" else name.trim(), CashMath.coins(start) ?: 0L, old?.since ?: CashMath.today(), hide))
    }
    CalDialog(onClose) {
        CalTxt(if (old == null) t("New wallet", "নতুন ওয়ালেট") else walletName(old), 17, weight = FontWeight.SemiBold)
        CalPick(CashKinds.all.map { if (bn) it.second else it.first }, kind) { if (name == CashKinds.name(CashWallet(0L, kind), UiSettings.shownBangla)) name = ""; kind = it }
        CalField(name, t("Name, for example the bank's", "নাম, যেমন ব্যাংকের নাম")) { name = it.take(20) }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CalHead(if (old == null) t("How much is in it now", "এখন এতে কত আছে") else t("Amount at the start, ", "শুরুর টাকা, ") + CalText.dateBox(LocalDate.ofEpochDay(old.since), bn))
            CashNumber(start, Modifier.fillMaxWidth()) { start = it }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CalButton(t("Cancel", "বাতিল"), Modifier.weight(1f), height = 42, onClick = onClose)
            CalButton(t("Save", "সেভ"), Modifier.weight(1f), height = 42) { done(old?.hidden ?: false) }
        }
        if (old != null) {
            val used = b.entries.any { it.wallet == old.id || it.to == old.id } || b.bills.any { it.wallet == old.id } || b.repeats.any { it.wallet == old.id || it.to == old.id }
            val last = b.wallets.count { !it.hidden } <= 1 && !old.hidden
            // A wallet with entries is only hidden, so no amount is lost
            if (!last) CalTxt(
                if (old.hidden) t("Show this wallet again", "আবার দেখান") else if (used) t("Hide this wallet", "এই ওয়ালেট লুকান") else t("Delete this wallet", "এই ওয়ালেট মুছুন"), 14, if (old.hidden) CalInk.accent else CashInk.expense, FontWeight.SemiBold,
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { if (old.hidden) done(false) else if (used) done(true) else { CashStore.updateBook(context) { k -> k.copy(wallets = k.wallets.filter { it.id != old.id }) }; onClose() } }.padding(9.dp), TextAlign.Center,
            )
        }
    }
}

// ---- settings -------------------------------------------------------------------------------------------------------

@Composable
internal fun CashSettingsPage(b: CashBook, gate: PinGate, onNotify: () -> Unit, go: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val data = CashStore.data
    val s = data.settings
    var naming by remember { mutableStateOf<CashBook?>(null) }
    var removing by remember { mutableStateOf<CashBook?>(null) }
    var time by remember { mutableStateOf(0) }
    val saver = rememberLauncherForActivityResult(com.lantechbd.onemate.data.CreateAnyDocument()) { uri ->
        if (uri != null) {
            val ok = try { context.contentResolver.openOutputStream(uri)?.use { CashStore.backup(context, it) } != null } catch (ex: Exception) { false }
            Toast.makeText(context, if (ok) t("File saved.", "ফাইল সেভ হয়েছে।") else t("Could not save the file.", "ফাইল সেভ করা যায়নি।"), Toast.LENGTH_LONG).show()
        }
    }
    val loader = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val n = try { context.contentResolver.openInputStream(uri)?.use { CashStore.restore(context, it) } ?: -1 } catch (ex: Exception) { -1 }
            Toast.makeText(context, if (n < 0) t("This is not a OneMate cashbook file.", "এটি OneMate ক্যাশবুকের ফাইল নয়।") else t("Brought back: $n entries", "ফিরিয়ে আনা হয়েছে: ${CashText.num(n, true)}টি লেনদেন"), Toast.LENGTH_LONG).show()
        }
    }
    val arrow: @Composable () -> Unit = { SvgIcon(CalIcons.right, 17.dp, CalInk.muted, 2.1f) }

    CalHead(t("BOOKS", "আলাদা হিসাব"))
    CalCard {
        data.books.forEach { k ->
            val on = k.id == b.id
            CalLine(CashIcons.book(k.kind), if (k.kind == 1) CashInk.of(2) else CalInk.accent, k.name, if (on) t("In use now. Tap to rename", "এখন চলছে। নাম বদলাতে চাপুন") else t("Tap to open", "খুলতে চাপুন"), onClick = { if (on) naming = k else CashStore.open(context, k.id) }) {
                if (on) SvgIcon(CalIcons.tick, 19.dp, CalInk.accent, 2.6f) else arrow()
            }
            CalDivider()
        }
        CalLine(CalIcons.plus, CalInk.accent, t("New book", "নতুন হিসাব খুলুন"), t("Its own income, expense and wallets", "আয়, খরচ ও ওয়ালেট আলাদা"), onClick = { go("book") }) { arrow() }
    }
    CalHead(t("HOW IT COUNTS", "হিসাবের নিয়ম"))
    CalCard {
        CalLine(CashIcons.tags, CalInk.violet, t("Categories", "খাত"), t("Add, rename, change the order", "যোগ করুন, নাম বা ক্রম বদলান"), onClick = { go("cats") }) { arrow() }
        CalDivider()
        CalLine(CalIcons.calendar, CalInk.accent, t("Month starts on", "মাস শুরু"), t("For example the day of your salary", "যেমন বেতনের তারিখ")) {
            CalPick((1..28).map { CalText.num(it, bn) + t("", " তারিখ") }, s.monthStart - 1, plain = true) { CashStore.saveSettings(context, s.copy(monthStart = it + 1)) }
        }
        CalDivider()
        CalLine(CashIcons.khata, CalInk.green, t("Bring payments from Khata", "খাতার টাকা এখানে আনুন"), t("What customers pay from now on, and what you pay suppliers", "এখন থেকে কাস্টমার যা দেয়, আর সাপ্লায়ারকে যা দেন"), onClick = {
            CashStore.updateBook(context) { it.copy(khata = !it.khata, khataSince = if (!it.khata && it.khataSince == 0L) System.currentTimeMillis() else it.khataSince) }
        }) { SettingSwitch(b.khata) }
    }
    CalHead(t("REMINDERS", "রিমাইন্ডার"))
    CalCard {
        CalLine(CalIcons.bell, CalInk.accent, t("Write today's costs", "আজকের খরচ লিখুন"), t("Every day, ", "প্রতিদিন ") + islamTime(s.dailyAt, bn) + t(" (tap to change)", " (বদলাতে চাপুন)"), onClick = { time = 1 }) {
            Box(Modifier.clickable { CashStore.saveSettings(context, s.copy(daily = !s.daily)); if (!s.daily) onNotify() }) { SettingSwitch(s.daily) }
        }
        CalDivider()
        CalLine(CashIcons.bill, CashInk.of(2), t("Bills", "বিল"), t("A day before, ", "এক দিন আগে, ") + islamTime(s.billAt, bn) + t(" (tap to change)", " (বদলাতে চাপুন)"), onClick = { time = 2 }) {
            Box(Modifier.clickable { CashStore.saveSettings(context, s.copy(billRemind = !s.billRemind)); if (!s.billRemind) onNotify() }) { SettingSwitch(s.billRemind) }
        }
    }
    CalHead(t("SAFETY", "নিরাপত্তা"))
    CalCard {
        CalLine(CashIcons.lock, CalInk.accent, t("Open with the app PIN", "অ্যাপের PIN দিয়ে খুলুন"), t("Nobody else can read it", "অন্য কেউ দেখতে পারবে না"), onClick = { gate.require { CashStore.saveSettings(context, s.copy(pin = !s.pin)) } }) { SettingSwitch(s.pin) }
        CalDivider()
        CalLine(CalIcons.save, CalInk.accent, t("Save a backup file", "ব্যাকআপ ফাইল রাখুন"), t("On your phone or Drive, with the receipts", "ফোনে বা Drive-এ, রসিদের ছবিসহ"), onClick = {
            try { saver.launch("OneMate-Cashbook-" + LocalDate.now() + ".zip" to "application/zip") } catch (ex: Exception) { Toast.makeText(context, t("Could not open the save screen.", "সেভ করার স্ক্রিন খোলা যায়নি।"), Toast.LENGTH_LONG).show() }
        }) { arrow() }
        CalDivider()
        CalLine(CalIcons.load, CalInk.accent, t("Bring back from a file", "ফাইল থেকে ফিরিয়ে আনুন"), t("Nothing you have now is removed", "এখন যা আছে তা মুছবে না"), onClick = { loader.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed")) }) { arrow() }
        CalDivider()
        CalLine(CalIcons.bin, CalInk.red, t("Recycle Bin", "রিসাইকেল বিন"), t("Deleted entries stay 90 days", "মোছা লেনদেন ৯০ দিন থাকে"), onClick = { go("bin") }) { arrow() }
    }
    IslamNote(t("The cashbook stays on this phone. Save a backup now and then.", "ক্যাশবুক শুধু এই ফোনেই থাকে। মাঝে মাঝে ব্যাকআপ রাখুন।"))

    if (time != 0) CalTimeDialog(if (time == 1) s.dailyAt else s.billAt, { time = 0 }) { m -> CashStore.saveSettings(context, if (time == 1) s.copy(dailyAt = m, daily = true) else s.copy(billAt = m, billRemind = true)); time = 0; onNotify() }
    naming?.let { k ->
        var name by remember(k) { mutableStateOf(k.name) }
        CalDialog({ naming = null }) {
            CalTxt(t("Name of the book", "হিসাবের নাম"), 17, weight = FontWeight.SemiBold)
            CalField(name, k.name) { name = it.take(24) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalButton(t("Cancel", "বাতিল"), Modifier.weight(1f), height = 42) { naming = null }
                CalButton(t("Save", "সেভ"), Modifier.weight(1f), height = 42) { if (name.isNotBlank()) { CashStore.update(context) { d -> d.copy(books = d.books.map { if (it.id == k.id) it.copy(name = name.trim()) else it }) }; naming = null } }
            }
            if (data.books.size > 1) CalTxt(t("Delete this book", "এই হিসাব মুছুন"), 14, CashInk.expense, FontWeight.SemiBold, Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { removing = k; naming = null }.padding(9.dp), TextAlign.Center)
        }
    }
    removing?.let { k ->
        CashAsk(t("Delete “${k.name}”?", "“${k.name}” মুছবেন?"), t("All its ${k.entries.size} entries, bills and wallets go for good. Save a backup first.", "এর সব ${CashText.num(k.entries.size, true)}টি লেনদেন, বিল ও ওয়ালেট চিরতরে মুছে যাবে। আগে ব্যাকআপ রাখুন।"), t("Delete", "মুছুন"), { removing = null }) {
            gate.require { k.entries.filter { it.photo }.forEach { CashStore.photoFile(context, it.id).delete() }; CashStore.update(context) { d -> d.copy(books = d.books.filter { it.id != k.id }) } }
        }
    }
}

// ---- Recycle Bin ----------------------------------------------------------------------------------------------------

@Composable
internal fun CashBinPage(b: CashBook) {
    val context = LocalContext.current
    val bn = calBn
    var open by remember { mutableStateOf<CashEntry?>(null) }
    var all by remember { mutableStateOf(false) }
    val gone = b.entries.filter { it.gone > 0L }.sortedByDescending { it.gone }
    if (gone.isEmpty()) { IslamNote(t("The Recycle Bin is empty.", "রিসাইকেল বিন খালি।")); return }
    CalCard {
        gone.forEachIndexed { i, e ->
            if (i > 0) CalDivider()
            val left = (CashStore.KEEP_DAYS - (System.currentTimeMillis() - e.gone) / 86_400_000L).coerceAtLeast(0L).toInt()
            EntryLine(e, b, CashText.dayMonth(LocalDate.ofEpochDay(e.day), bn) + " · " + t("$left days left", "আর ${CashText.num(left, true)} দিন থাকবে")) { open = e }
        }
    }
    CashWide(t("Empty the bin", "বিন খালি করুন"), 0, Modifier.fillMaxWidth(), height = 44) { all = true }
    open?.let { e ->
        CalDialog({ open = null }) {
            CalTxt(entryTitle(e), 17, weight = FontWeight.SemiBold)
            CalTxt(CashText.taka(e.amount, bn) + " · " + CalText.dateOnly(LocalDate.ofEpochDay(e.day), bn), 14, CalInk.muted)
            CashWide(t("Bring back", "ফিরিয়ে আনুন"), 1, Modifier.fillMaxWidth(), height = 44) { CashStore.restoreEntry(context, e.id); open = null }
            CashWide(t("Delete for good", "চিরতরে মুছুন"), 0, Modifier.fillMaxWidth(), height = 44) { CashStore.removeForever(context, setOf(e.id)); open = null }
        }
    }
    if (all) CashAsk(t("Delete all of these for good?", "সবগুলো চিরতরে মুছবেন?"), t("They cannot be brought back.", "এগুলো আর ফেরানো যাবে না।"), t("Delete", "মুছুন"), { all = false }) { CashStore.removeForever(context, gone.map { it.id }.toSet()) }
}
