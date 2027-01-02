package com.lantechbd.onemate.ui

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.CashStore
import com.lantechbd.onemate.engine.CashBook
import com.lantechbd.onemate.engine.CashCat
import com.lantechbd.onemate.engine.CashCats
import com.lantechbd.onemate.engine.CashEntry
import com.lantechbd.onemate.engine.CashKinds
import com.lantechbd.onemate.engine.CashMath
import com.lantechbd.onemate.engine.CashWallet
import java.math.BigDecimal
import java.time.LocalDate

// ---------------------------------------------------------------------------------------------
// v0.1.453 (samples OneMate-Cashbook-v2): the words, icons, colours and small parts of the cashbook
// ---------------------------------------------------------------------------------------------

/** Amounts and days as words; [bn] is passed in because the reminders use them too. */
internal object CashText {
    private fun digits(s: String, bn: Boolean): String = if (bn) s.map { if (it in '0'..'9') '০' + (it - '0') else it }.joinToString("") else s

    /** 8692000 coins as "86,920". */
    fun money(v: Long, bn: Boolean): String = (if (v < 0L) "−" else "") + digits(money(BigDecimal.valueOf(Math.abs(v), 2).stripTrailingZeros()), bn)
    fun signed(v: Long, bn: Boolean): String = (if (v > 0L) "+" else "") + money(v, bn)
    fun taka(v: Long, bn: Boolean): String = (if (v < 0L) "−" else "") + UiSettings.currency + " " + money(Math.abs(v), bn)
    fun num(n: Int, bn: Boolean): String = CalText.num(n, bn)
    fun percent(part: Long, all: Long): Int = if (all <= 0L) 0 else Math.round(part * 100.0 / all).toInt()

    /** "January 2027", or the two ends when the month of the user begins in the middle. */
    fun period(from: LocalDate, to: LocalDate, bn: Boolean): String =
        if (from.dayOfMonth == 1) CalText.month(from.monthValue, bn) + " " + CalText.num(from.year, bn) else short(from, bn) + " – " + short(to, bn)
    fun short(d: LocalDate, bn: Boolean): String = CalText.num(d.dayOfMonth, bn) + " " + monthShort(d.monthValue, bn)
    fun monthShort(m: Int, bn: Boolean): String = if (bn) listOf("জানু.", "ফেব্রু.", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টে.", "অক্টো.", "নভে.", "ডিসে.")[m - 1] else CalText.month(m, false).take(3)
    fun dayMonth(d: LocalDate, bn: Boolean): String = CalText.num(d.dayOfMonth, bn) + " " + CalText.month(d.monthValue, bn)
}

/** The icons of the cashbook (24 x 24 grid). */
internal object CashIcons {
    private val people = listOf("M8 5a2.5 2.5 0 1 0 .01 0M16 5a2.5 2.5 0 1 0 .01 0", "M4 19v-3a4 4 0 0 1 8 0v3M12 16a4 4 0 0 1 8 0v3")
    val phone = listOf("M7 3h10v18H7z", "M11 18h2")
    val cash = listOf("M3 7h18v11H3z", "M12 10a2.5 2.5 0 1 0 .01 0", "M6 10v.01M18 15v.01")
    val bank = listOf("M4 10l8-6 8 6z", "M6 10v8M10 10v8M14 10v8M18 10v8", "M4 20h16")
    val card = listOf("M3 6h18v13H3z", "M3 10h18", "M6 15h4")
    val home = listOf("M4 11l8-7 8 7", "M6 10v10h12V10", "M10 20v-5h4v5")
    val shop = listOf("M4 9l2-5h12l2 5", "M4 9a2.7 2.7 0 0 0 5.3 0 2.7 2.7 0 0 0 5.4 0A2.7 2.7 0 0 0 20 9", "M5 12v8h14v-8")
    val khata = listOf("M6 3h11a2 2 0 0 1 2 2v16H8a2 2 0 0 1-2-2z", "M6 19a2 2 0 0 1 2-2h11", "M10 8h6M10 12h6")
    val pen = listOf("M4 20l1-4L16 5l3 3L8 19z")
    val photo = listOf("M4 7h4l2-2h4l2 2h4v12H4z", "M12 10a3 3 0 1 0 .01 0")
    val lock = listOf("M6 11h12v9H6z", "M8 11V8a4 4 0 0 1 8 0v3")
    val into = listOf("M12 5v14", "M6 13l6 6 6-6")
    val outOf = listOf("M12 19V5", "M6 11l6-6 6 6")
    val tags = listOf("M4 4h8l8 8-8 8-8-8z", "M8 8h.01")
    val chart = listOf("M5 20V10M12 20V4M19 20v-7")
    val repeat = listOf("M4 11a8 8 0 0 1 14-4l2 2M20 4v5h-5", "M20 13a8 8 0 0 1-14 4l-2-2M4 20v-5h5")
    val bill = listOf("M6 3h12v18l-3-2-3 2-3-2-3 2z", "M9 8h6M9 12h6")
    val saved = listOf("M4 8h16v12H4z", "M4 8l3-4h10l3 4", "M10 13h4")

    /** The icon of a category by its number; the later ones are for the user's own categories. */
    val cats: List<List<String>> = listOf(
        listOf("M4 9h16l-2 11H6z", "M8 9l3-5M16 9l-3-5"), listOf("M5 5h14v12H5z", "M5 11h14", "M8 17v2M16 17v2M8 14h.01M16 14h.01"),
        listOf("M12 3a6 6 0 0 1 3 11v3H9v-3a6 6 0 0 1 3-11z", "M10 20h4"), listOf("M6 3v7a2 2 0 0 0 4 0V3M8 12v9", "M17 3c-2 1-3 4-3 7h3zM17 10v11"), home,
        listOf("M9.5 4h5v5.5H20v5h-5.5V20h-5v-5.5H4v-5h5.5z"), listOf("M8 4l-5 3 2 4 2-1v10h10V10l2 1 2-4-5-3a4 4 0 0 1-8 0z"), listOf("M4 5c3-1 6-1 8 1 2-2 5-2 8-1v13c-3-1-6-1-8 1-2-2-5-2-8-1z", "M12 6v13"),
        people, listOf("M5 11V8a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v3", "M3 12a2 2 0 0 1 4 0v3h10v-3a2 2 0 0 1 4 0v6H3z", "M6 18v2M18 18v2"), phone,
        listOf("M4 9h16v4H4z", "M6 13v7h12v-7M12 9v11", "M12 9C9 9 7 7.5 8 5.5S12 6 12 9c0-3 3-5.5 4-3.5S15 9 12 9"), listOf("M12 20S4 15 4 9a4 4 0 0 1 8-2 4 4 0 0 1 8 2c0 6-8 11-8 11z"),
        listOf("M9 4a5 5 0 1 0 .01 0", "M15.5 9.5A5 5 0 1 1 11 17.5"), listOf("M5 8h14v11H5z", "M9 8V5h6v3", "M9 12v4M15 12v4"), listOf("M12 3l8 4v10l-8 4-8-4V7z", "M4 7l8 4 8-4M12 11v10"),
        listOf("M12 4a3.5 3.5 0 1 0 .01 0", "M5 20a7 7 0 0 1 14 0"), listOf("M6 12h.01M12 12h.01M18 12h.01"), listOf("M4 8h16v11H4z", "M9 8V5h6v3", "M4 13h16"),
        listOf("M5 5h14v10H5z", "M3 19h18"), shop, listOf("M5 20c0-8 5-13 14-15-1 9-5 14-12 13", "M9 15l5-5"), khata, listOf("M12 4v16M8 20h8", "M5 7h14", "M5 7l-2.5 6h5zM19 7l-2.5 6h5z"),
        listOf("M5 8h12v6a5 5 0 0 1-5 5h-2a5 5 0 0 1-5-5z", "M17 10h2a2 2 0 0 1 0 4h-2"), listOf("M4 10a12 12 0 0 1 16 0", "M7 13.5a7.5 7.5 0 0 1 10 0", "M12 18h.01"),
        listOf("M4 13l2-6h12l2 6v5H4z", "M4 13h16M7.5 15.5h.01M16.5 15.5h.01", "M6 18v2M18 18v2"), listOf("M12 3.5c3.2 4.2 5.5 7 5.5 10.2a5.5 5.5 0 0 1-11 0C6.5 10.5 8.8 7.7 12 3.5z"),
        listOf("M12 3c1 4 5 5 5 10a5 5 0 0 1-10 0c0-2 1-3 2-4 .5 1.5 1.5 2 2 2 0-3-1-5 1-8z"), listOf("M12 4l2.4 5 5.6.7-4 3.9 1 5.4-5-2.7L7 19l1-5.4-4-3.9 5.6-.7z"),
        listOf("M12 3a9 9 0 1 0 .01 0", "M9 10h.01M15 10h.01", "M8.5 14.5a5 5 0 0 0 7 0"), listOf("M14 6a4 4 0 0 0-5 5l-5 5 4 4 5-5a4 4 0 0 0 5-5l-3 2-2-2z"),
        listOf("M4 9h16v8a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2z", "M8 12v3M6.5 13.5h3M15 13h.01M17 15h.01"), listOf("M3 18V7M3 14h18v4M21 14v-2a3 3 0 0 0-3-3h-7v5", "M7 9a1.5 1.5 0 1 0 .01 0"),
    )

    fun wallet(kind: Int): List<String> = when (kind) { 0 -> cash; 1, 2, 4 -> phone; 3 -> bank; 5 -> card; 6 -> saved; else -> cash }
    fun book(kind: Int): List<String> = when (kind) { 0 -> home; 1 -> shop; else -> khata }
}

/** The colours of the cashbook. */
internal object CashInk {
    private val light: Boolean get() = WhiteLook.on
    val income: Color get() = CalInk.green
    val expense: Color get() = CalInk.red
    val incomeFill: Color get() = if (light) Color(0xFFE6F4EA) else Color(0xFF1F3A28)
    val expenseFill: Color get() = if (light) Color(0xFFFDECEA) else Color(0xFF4A2422)
    val incomeDeep: Color get() = if (light) Color(0xFF137333) else CalInk.green
    val expenseDeep: Color get() = if (light) Color(0xFFC5221F) else CalInk.red
    val track: Color get() = if (light) Color(0xFFEEF1F5) else CalInk.line

    /** Blue, green, amber, red, violet, teal, pink, sky, grey. */
    val all: List<Color> get() = CalInk.entry.let { listOf(it[0], it[1], it[2], it[3], it[4], it[5], if (light) Color(0xFFC2185B) else Color(0xFFF48FB1), if (light) Color(0xFF4CA3E8) else Color(0xFF90CAF9), CalInk.muted) }
    fun of(n: Int): Color = all.let { it.getOrElse(n) { all.last() } }
    fun wallet(kind: Int): Color = of(when (kind) { 0 -> 1; 1 -> 6; 2 -> 2; 3 -> 0; 4 -> 4; 5 -> 0; 6 -> 5; else -> 8 })
    fun typeFill(type: Int): Color = when (type) { 0 -> expenseFill; 1 -> incomeFill; else -> AccentFill }
    fun typeInk(type: Int): Color = when (type) { 0 -> expenseDeep; 1 -> incomeDeep; else -> AccentInk }
}

internal fun catOf(id: String): CashCat = CashCats.find(CashStore.data.cats, id)
internal fun catName(id: String): String = CashCats.name(catOf(id), calBn)
internal fun walletName(w: CashWallet?): String = if (w == null) "–" else CashKinds.name(w, calBn)

/** What a line of the list is called: its note, or its category. */
internal fun entryTitle(e: CashEntry): String = e.note.ifBlank { if (e.type == 2) t("Transfer", "টাকা সরানো") else catName(e.cat) }

/** "Food · Cash", or "Bank → Cash" for moved money. */
internal fun entryUnder(e: CashEntry, b: CashBook): String {
    fun w(id: Long) = walletName(b.wallets.firstOrNull { it.id == id })
    return if (e.type == 2) w(e.wallet) + " → " + w(e.to) else catName(e.cat) + " · " + w(e.wallet)
}

/** The icon in its white box. */
@Composable
internal fun CashBox(icon: List<String>, ink: Color, size: Int = 36, round: Int = 12) {
    Box(Modifier.size(size.dp).calBox(RoundedCornerShape(round.dp)), contentAlignment = Alignment.Center) { SvgIcon(icon, (size * 0.53f).dp, ink, 1.9f) }
}

/** A line of a list of entries. */
@Composable
internal fun EntryLine(e: CashEntry, b: CashBook, under: String = "", onClick: () -> Unit) {
    val cat = catOf(e.cat)
    CalLine(
        if (e.type == 2) CalIcons.swap else CashIcons.cats.getOrElse(cat.icon) { CashIcons.cats[17] }, if (e.type == 2) CalInk.accent else CashInk.of(cat.colour),
        entryTitle(e), under.ifEmpty { entryUnder(e, b) }, onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (e.photo) SvgIcon(CashIcons.photo, 15.dp, CalInk.muted, 1.8f)
            if (e.rep != 0L) SvgIcon(CashIcons.repeat, 14.dp, CalInk.muted, 1.8f)
            CalTxt(
                when (e.type) { 0 -> CashText.signed(-e.amount, calBn); 1 -> CashText.signed(e.amount, calBn); else -> CashText.money(e.amount, calBn) }, 15,
                when (e.type) { 0 -> CashInk.expense; 1 -> CashInk.income; else -> GColors.TextPrimary }, FontWeight.SemiBold, lines = 1,
            )
        }
    }
}

/** A bar that is [part] (0 to 1) full. */
@Composable
internal fun CashBar(part: Float, ink: Color, modifier: Modifier = Modifier, height: Int = 7) {
    val shape = RoundedCornerShape((height / 2f).dp)
    Box(modifier.fillMaxWidth().height(height.dp).clip(shape).background(CashInk.track)) {
        if (part > 0f) Box(Modifier.fillMaxWidth(part.coerceIn(0.02f, 1f)).height(height.dp).clip(shape).background(ink))
    }
}

/** A number box with the keypad of the tools. */
@Composable
internal fun CashNumber(value: String, modifier: Modifier = Modifier, hint: String = "0", onChange: (String) -> Unit) {
    KhataInput(
        value, { onChange(cashTyped(it)) }, hint, (if (WhiteLook.on) modifier.whiteSoft(RoundedCornerShape(14.dp)) else modifier), KeyboardType.Decimal, background = CalInk.card,
    )
}

/** Keeps a typed amount to digits, one point and two places after it. */
internal fun cashTyped(text: String): String {
    val t = text.map { if (it in '০'..'৯') '0' + (it - '০') else it }.filter { it in '0'..'9' || it == '.' }.joinToString("")
    val i = t.indexOf('.')
    return if (i < 0) t.take(11) else t.take(Math.min(i, 11)) + "." + t.substring(i + 1).replace(".", "").take(2)
}

/** The chips of the wallets, four in a row. */
@Composable
internal fun WalletChips(wallets: List<CashWallet>, at: Long, onPick: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        wallets.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { w ->
                    val on = w.id == at
                    val shape = RoundedCornerShape(12.dp)
                    Box(
                        Modifier.weight(1f).height(36.dp).then(if (WhiteLook.on) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (on) AccentFill else CalInk.card).clickable { onPick(w.id) }.padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) { CalTxt(walletName(w), 13, if (on) AccentInk else CalInk.muted, if (on) FontWeight.SemiBold else FontWeight.Medium, align = TextAlign.Center, lines = 1) }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Expense, income and transfer side by side. */
@Composable
internal fun CashSegments(names: List<String>, at: Int, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().height(44.dp).calBox(RoundedCornerShape(14.dp)).padding(4.dp)) {
        names.forEachIndexed { i, n ->
            val on = i == at
            Box(Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(11.dp)).background(if (on) CashInk.typeFill(i) else Color.Transparent).clickable { onPick(i) }, contentAlignment = Alignment.Center) {
                CalTxt(n, 14, if (on) CashInk.typeInk(i) else CalInk.muted, FontWeight.SemiBold, lines = 1)
            }
        }
    }
}

/** A wide button in the colour of its kind: 0 expense, 1 income, 2 blue. */
@Composable
internal fun CashWide(label: String, type: Int, modifier: Modifier = Modifier, icon: List<String>? = null, height: Int = 50, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.height(height.dp).then(if (WhiteLook.on) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(CashInk.typeFill(type)).clickable(onClick = onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(14.dp)).background(CalInk.card), contentAlignment = Alignment.Center) { SvgIcon(icon, 16.dp, CashInk.typeInk(type), 2.4f) }
            Spacer(Modifier.width(9.dp))
        }
        CalTxt(label, 15, CashInk.typeInk(type), FontWeight.SemiBold, lines = 1)
    }
}

/** Asks before something is taken away. */
@Composable
internal fun CashAsk(title: String, text: String, yes: String, onClose: () -> Unit, onYes: () -> Unit) {
    CalDialog(onClose) {
        CalTxt(title, 17, weight = FontWeight.SemiBold)
        if (text.isNotEmpty()) CalTxt(text, 14, CalInk.muted)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CalButton(t("Cancel", "বাতিল"), Modifier.weight(1f), height = 42, onClick = onClose)
            CashWide(yes, 0, Modifier.weight(1f), height = 42) { onClose(); onYes() }
        }
    }
}

/** One question with a box for words. */
@Composable
internal fun CashWordDialog(title: String, start: String, hint: String, onClose: () -> Unit, onDone: (String) -> Unit) {
    var text by remember { mutableStateOf(start) }
    CalDialog(onClose) {
        CalTxt(title, 17, weight = FontWeight.SemiBold)
        CalField(text, hint) { text = it.take(30) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CalButton(t("Cancel", "বাতিল"), Modifier.weight(1f), height = 42, onClick = onClose)
            CalButton(t("Done", "ঠিক আছে"), Modifier.weight(1f), height = 42) { if (text.isNotBlank()) onDone(text.trim()) }
        }
    }
}

/** The days of the open money month, moved by [away] months. */
internal fun cashPeriod(today: LocalDate, away: Int): Pair<LocalDate, LocalDate> {
    val s = CashStore.data.settings.monthStart
    val (from, _) = CashMath.period(today, s)
    return CashMath.period(from.plusMonths(away.toLong()), s)
}
