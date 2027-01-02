package com.lantechbd.onemate.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lantechbd.onemate.data.CashAlerts
import com.lantechbd.onemate.data.CashStore
import com.lantechbd.onemate.data.KhataAlerts
import com.lantechbd.onemate.data.KhataViewModel
import com.lantechbd.onemate.engine.BanglaFind
import com.lantechbd.onemate.engine.CashBill
import com.lantechbd.onemate.engine.CashBook
import com.lantechbd.onemate.engine.CashEntry
import com.lantechbd.onemate.engine.CashMath
import com.lantechbd.onemate.engine.CashWallet
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** An entry that is being written or changed: how often it repeats and its receipt picture are kept beside it until it is saved. */
internal class CashDraft(val entry: CashEntry, val isNew: Boolean, val every: Int = 0, val picture: String = "")

/** v0.1.454: an expense that another page hands over (a note, a receipt): it opens the form with these values already in it. */
internal class CashStart(val amount: java.math.BigDecimal, val note: String = "", val day: LocalDate? = null, val cat: String = "", val picture: String = "")

/** The names of the four tabs for a shortcut (v0.1.455). */
private val CASH_TABS = listOf("", "report", "budget", "bills")

/**
 * v0.1.453 (samples OneMate-Cashbook-v2-1 to 8): the cashbook with the tabs Entries, Report, Budget and Bills; the wallets, the
 * settings and the Recycle Bin are in the three-dot menu. Everything is kept on this phone by [CashStore].
 */
@Composable
internal fun CashScreen(start: CashStart? = null, onStarted: () -> Unit = {}, onBack: () -> Unit) {
    val context = LocalContext.current
    remember { CashStore.ensure(context); CashStore.catchUp(context); true }
    val page = rememberChromePage()
    // This page has no result picture; an older one from another tool is cleared
    ReportResult(null)
    val data = CashStore.data
    val book = data.book

    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(today) {
        val now = LocalDateTime.now()
        delay(ChronoUnit.MILLIS.between(now, now.toLocalDate().plusDays(1).atStartOfDay()).coerceAtLeast(0L) + 500L)
        today = LocalDate.now()
        CashStore.catchUp(context)
    }

    val gate = rememberPinGate()
    // Only kept while the page is open, never saved, so it is asked again each time
    var unlocked by remember { mutableStateOf(!data.settings.pin) }
    val locked = data.settings.pin && !unlocked
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner) {
        var leftAt = 0L
        val watch = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) leftAt = android.os.SystemClock.elapsedRealtime()
            // Away for more than two minutes: the lock comes back (a receipt photo takes less)
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START && leftAt > 0L && android.os.SystemClock.elapsedRealtime() - leftAt > 120_000L && CashStore.data.settings.pin) unlocked = false
        }
        owner.lifecycle.addObserver(watch)
        onDispose { owner.lifecycle.removeObserver(watch) }
    }
    LaunchedEffect(locked) { if (locked) gate.require { unlocked = true } }

    // v0.1.455: a shortcut can open a tab or the wallets
    val asked = remember { ToolPick.take().orEmpty() }
    var tab by rememberSaveable { mutableStateOf(CASH_TABS.indexOf(asked).coerceAtLeast(0)) }
    // "" the tabs, else "form", "wallets", "settings", "bin", "cats", "budget", "bill" or "book"; the last one is shown
    var stack by remember { mutableStateOf(listOf(if (asked == "wallets") asked else "")) }
    var away by rememberSaveable { mutableStateOf(0) }
    var draft by remember { mutableStateOf<CashDraft?>(null) }
    var bill by remember { mutableStateOf<CashBill?>(null) }
    var search by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val sub = if (book == null) "first" else stack.last()
    PagePart(if (sub.isEmpty()) CASH_TABS[tab] else sub)

    // The header forgets the page language when it leaves the screen; it is put back when a part of this page opens or closes
    var lang by remember { mutableStateOf<Boolean?>(null) }
    fun show(next: List<String>) { lang = UiSettings.pageLang; stack = next }
    fun go(part: String) = show(stack + part)
    fun back() = show(if (stack.size > 1) stack.dropLast(1) else listOf(""))
    LaunchedEffect(stack) { lang?.let { UiSettings.pageLang = it } }
    DisposableEffect(Unit) { onDispose { UiSettings.pageLang = null } }
    BackHandler(enabled = !locked && (stack.size > 1 || search)) { if (stack.size > 1) back() else { search = false; query = "" } }

    val notifyAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Toast.makeText(context, t("Notifications are off for OneMate, so reminders cannot be shown.", "OneMate-এর নোটিফিকেশন বন্ধ, তাই রিমাইন্ডার দেখানো যাবে না।"), Toast.LENGTH_LONG).show()
    }
    fun askNotify() {
        if (android.os.Build.VERSION.SDK_INT >= 33 && !KhataAlerts.allowed(context)) notifyAsk.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    // The payments of Khata stand among the entries but are changed in Khata only
    val khata: KhataViewModel = viewModel()
    val customers by khata.customers.collectAsState()
    val ledger by khata.entries.collectAsState()
    val lines = remember(book, customers, ledger) {
        if (book == null) emptyList() else (CashMath.live(book) + CashStore.khataLines(book, customers, ledger)).sortedWith(compareByDescending<CashEntry> { it.day }.thenByDescending { it.id })
    }

    fun newEntry(type: Int, from: CashStart? = null) {
        val b = book ?: return
        val wallets = b.wallets.filter { !it.hidden }
        val last = lines.firstOrNull { it.type == type && it.id > 0L }
        val wallet = wallets.firstOrNull { it.id == last?.wallet } ?: wallets.firstOrNull() ?: return
        val to = if (type == 2) wallets.firstOrNull { it.id != wallet.id }?.id ?: 0L else 0L
        draft = CashDraft(
            if (from == null) CashEntry(CashStore.newId(), type, 0L, "", wallet.id, to, today.toEpochDay())
            else CashEntry(
                CashStore.newId(), type, from.amount.multiply(java.math.BigDecimal(100)).setScale(0, java.math.RoundingMode.HALF_UP).toLong(), data.cats.firstOrNull { it.id == from.cat && !it.hidden }?.id.orEmpty(), wallet.id, to,
                (from.day ?: today).toEpochDay(), from.note.take(200),
            ),
            true, 0, from?.picture.orEmpty(),
        )
        go("form")
    }
    // What another page handed over opens once the lock is off and there is a book
    LaunchedEffect(start, book?.id, locked) { if (start != null && book != null && !locked) { newEntry(0, start); onStarted() } }
    fun openEntry(e: CashEntry) {
        if (e.id < 0L) { Toast.makeText(context, t("This line comes from Khata. Change it there.", "এই লাইনটি খাতা থেকে এসেছে। বদলাতে হলে খাতায় বদলান।"), Toast.LENGTH_LONG).show(); return }
        draft = CashDraft(e, false, book?.repeats?.firstOrNull { it.id == e.rep }?.every ?: 0, if (e.photo) CashStore.photo(context, e.id) else "")
        go("form")
    }

    val pages: (() -> Unit)? = if (WhiteLook.on) ({ PageChooser.show() }) else null
    val title = when (sub) {
        "form" -> if (draft?.isNew == false) t("Change entry", "লেনদেন বদলান") else t("New entry", "নতুন লেনদেন")
        "wallets" -> t("Wallets", "ওয়ালেট")
        "settings" -> t("Cashbook settings", "ক্যাশবুক সেটিংস")
        "bin" -> t("Recycle Bin", "রিসাইকেল বিন")
        "cats" -> t("Categories", "খাত")
        "budget" -> t("Budget of a month", "মাসের বাজেট")
        "bill" -> if (book?.bills?.any { it.id == bill?.id } == true) t("Change bill", "বিল বদলান") else t("New bill", "নতুন বিল")
        "book" -> t("New book", "নতুন হিসাব")
        else -> t("Cashbook", "ক্যাশবুক")
    }
    val plain = sub != "" && sub != "wallets" && sub != "first"
    ChromePageHost(page, title, rootModifier = Modifier.imePadding().mouseRoom(), header = { onExport ->
        if (plain && !locked) CashSubHeader(title, onDelete = if (sub == "form" && draft?.isNew == false) ({
            val e = draft?.entry
            if (e != null) { CashStore.deleteEntry(context, e.id); back(); Toast.makeText(context, t("Moved to the Recycle Bin", "রিসাইকেল বিনে গেছে"), Toast.LENGTH_SHORT).show() }
        }) else null) { back() }
        else ToolHeader(
            title, if (stack.size > 1 && !locked) ({ back() }) else onBack, null, onSearch = if (sub.isEmpty() && !locked) ({ search = !search; query = "" }) else null,
            onExport = if (locked) null else onExport, onPages = pages, menu = true,
            more = if (locked || book == null) emptyList() else listOf(
                HeaderAction(t("Wallets", "ওয়ালেট"), CashIcons.cash) { if (sub != "wallets") go("wallets") },
                HeaderAction(t("Cashbook settings", "ক্যাশবুক সেটিংস"), CalIcons.sliders) { go("settings") },
                HeaderAction(t("Recycle Bin", "রিসাইকেল বিন"), CalIcons.bin) { go("bin") },
            ),
        )
    }) {
        if (locked) { CashLocked { gate.require { unlocked = true } }; return@ChromePageHost }
        if (sub.isEmpty()) {
            if (search) CalField(query, t("Search by words or amount", "শব্দ বা টাকার অঙ্ক দিয়ে খুঁজুন")) { query = it.take(60) }
            else CashTabs(listOf(t("Entries", "লেনদেন"), t("Report", "রিপোর্ট"), t("Budget", "বাজেট"), t("Bills", "বিল")), tab) { tab = it }
        }
        // Every part starts at its top
        key(sub, tab, search) {
            if (sub == "form" && book != null) draft?.let { d ->
                CashForm(d, book, today, page) { e, every, picture ->
                    val before = lines
                    CashStore.keepPhoto(context, e.id, picture)
                    CashStore.saveEntry(context, e.copy(photo = picture.isNotEmpty()), every)
                    if (e.type == 0) tellBudget(context, book, before.filter { it.id != e.id }, e)
                    // The list shows the month of the entry
                    val (from, _) = CashMath.period(LocalDate.ofEpochDay(e.day), CashStore.data.settings.monthStart)
                    away = ChronoUnit.MONTHS.between(cashPeriod(today, 0).first, from).toInt()
                    tab = 0
                    back()
                }
            }
            else Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page).padding(top = 4.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    sub == "first" -> CashStartPage(true) { name, kind, wallets -> CashStore.addBook(context, name, kind, wallets); show(listOf("")) }
                    sub == "book" -> CashStartPage(false) { name, kind, wallets -> CashStore.addBook(context, name, kind, wallets); away = 0; tab = 0; show(listOf("")) }
                    book == null -> Unit
                    sub == "wallets" -> CashWalletsPage(book, lines, today, onTransfer = { newEntry(2) }, onEntry = { openEntry(it) })
                    sub == "settings" -> CashSettingsPage(book, gate, onNotify = { askNotify() }) { go(it) }
                    sub == "bin" -> CashBinPage(book)
                    sub == "cats" -> CashCatsPage()
                    sub == "budget" -> CashBudgetEdit(book) { askNotify(); back() }
                    sub == "bill" -> bill?.let { CashBillForm(it, book, today) { back(); askNotify() } }
                    search -> CashFound(query, lines, book) { openEntry(it) }
                    tab == 1 -> CashReportPage(book, lines, today)
                    tab == 2 -> CashBudgetPage(book, lines, today, onNotify = { askNotify() }) { go("budget") }
                    tab == 3 -> CashBillsPage(book, today, onNotify = { askNotify() }, onEntry = { openEntry(it) }) { bill = it; go("bill") }
                    else -> CashEntriesPage(book, lines, today, away, onAway = { away = it }, onEntry = { openEntry(it) }) { go(it) }
                }
            }
        }
        if (sub.isEmpty() && !search && tab == 0) Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CashWide(t("Income", "আয়"), 1, Modifier.weight(1f), CashIcons.into, 54) { newEntry(1) }
            CashWide(t("Expense", "খরচ"), 0, Modifier.weight(1f), CashIcons.outOf, 54) { newEntry(0) }
        }
    }
    PinGateDialogs(gate)
}

/** Tells when this expense took a budget over 80% or used it up. */
private fun tellBudget(context: android.content.Context, b: CashBook, before: List<CashEntry>, e: CashEntry) {
    if (!CashStore.data.settings.budgetTell) return
    val bn = UiSettings.shownBangla
    val (from, to) = CashMath.period(LocalDate.ofEpochDay(e.day), CashStore.data.settings.monthStart)
    fun crossed(name: String, limit: Long, had: Long): Boolean {
        if (limit <= 0L) return false
        val now = had + e.amount
        val text = when {
            had <= limit && now > limit -> t("$name: over the budget by ", "$name: বাজেটের চেয়ে বেশি ") + CashText.taka(now - limit, bn)
            had < limit && now == limit -> t("$name: the budget is used up", "$name: বাজেট শেষ")
            had * 100L < limit * 80L && now * 100L >= limit * 80L -> t("$name: ", "$name: ") + CashText.num(CashText.percent(now, limit), bn) + t("% of the budget is used, left ", "% খরচ হয়েছে, বাকি ") + CashText.taka(limit - now, bn)
            else -> return false
        }
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
        CashAlerts.budget(context, t("Budget", "বাজেট"), if (CashStore.data.settings.pin) t("A budget is nearly used", "একটি বাজেট প্রায় শেষ") else text)
        return true
    }
    val month = before.filter { it.type == 0 && it.day in from.toEpochDay()..to.toEpochDay() }
    if (!crossed(catName(e.cat), b.budgets[e.cat] ?: 0L, month.filter { it.cat == e.cat }.sumOf { it.amount })) crossed(t("This month", "এই মাস"), CashMath.budget(b), month.sumOf { it.amount })
}

/** The header of a form or a list: the back arrow, the name and sometimes a bin. */
@Composable
private fun CashSubHeader(title: String, onDelete: (() -> Unit)?, onBack: () -> Unit) {
    var ask by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolArrowButton("M15 6l-6 6 6 6", GColors.TextPrimary, Color.Transparent, true, onBack)
        CalTxt(title, 20, weight = FontWeight.Bold, modifier = Modifier.weight(1f), lines = 1)
        if (onDelete != null) Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).clickable { ask = true }, contentAlignment = Alignment.Center) { SvgIcon(CalIcons.bin, 21.dp, CalInk.red, 1.9f) }
    }
    if (ask && onDelete != null) CashAsk(t("Delete this entry?", "এই লেনদেন মুছবেন?"), t("It stays in the Recycle Bin for 90 days.", "৯০ দিন রিসাইকেল বিনে থাকবে।"), t("Delete", "মুছুন"), { ask = false }) { onDelete() }
}

/** The tabs: the open one in the accent colour with a line under it. */
@Composable
private fun CashTabs(names: List<String>, at: Int, onPick: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            names.forEachIndexed { i, name ->
                val on = i == at
                Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { onPick(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    CalTxt(name, 14, if (on) CalInk.accent else CalInk.muted, if (on) FontWeight.SemiBold else FontWeight.Medium, Modifier.padding(vertical = 9.dp), lines = 1)
                    Box(Modifier.fillMaxWidth().height(2.5.dp).background(if (on) CalInk.accent else Color.Transparent))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(if (WhiteLook.on) Color(0xFFE3E5E9) else CalInk.line))
    }
}

@Composable
private fun CashLocked(onOpen: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 90.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        CashBox(CashIcons.lock, CalInk.accent, 68, 22)
        CalTxt(t("The cashbook is locked", "ক্যাশবুক লক করা আছে"), 17, weight = FontWeight.SemiBold)
        CalButton(t("Open with the PIN", "PIN দিয়ে খুলুন"), Modifier.width(190.dp), height = 46, onClick = onOpen)
    }
}

// ---- the first page and a new book ----------------------------------------------------------------------------------

/** What you have now, wallet by wallet; the book begins from these amounts. */
@Composable
private fun CashStartPage(first: Boolean, onDone: (String, Int, List<CashWallet>) -> Unit) {
    val bn = calBn
    var kind by remember { mutableStateOf(if (first) 0 else 1) }
    var name by remember { mutableStateOf("") }
    // bKash and Nagad are known in Bangladesh only
    var wallets by remember { mutableStateOf((if (UiSettings.country == "BD") listOf(0, 1, 2, 3) else listOf(0, 3, 5)).map { it to "" }) }
    var more by remember { mutableStateOf(false) }
    fun make(empty: Boolean): List<CashWallet> {
        val day = LocalDate.now().toEpochDay()
        return wallets.map { (k, typed) -> CashWallet(CashStore.newId(), k, "", if (empty) 0L else CashMath.coins(typed) ?: 0L, day) }
    }
    fun named(): String = name.trim().ifEmpty { if (kind == 1) t("My shop", "আমার দোকান") else t("My home", "আমার বাড়ি") }
    if (!first) {
        CalField(name, t("Name of the book", "হিসাবের নাম")) { name = it.take(24) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalChip(t("Home", "বাড়ি"), kind == 0) { kind = 0 }
            CalChip(t("Shop", "দোকান"), kind == 1) { kind = 1 }
            CalChip(t("Other", "অন্য"), kind == 2) { kind = 2 }
        }
    }
    Column(Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
        CalTxt(if (first) t("How much do you have now?", "এখন আপনার কাছে কত আছে?") else t("How much is in this book now?", "এই হিসাবে এখন কত আছে?"), 20, weight = FontWeight.SemiBold)
        CalTxt(t("Only once. The book starts from here, so what it says you have is right.", "শুধু একবার লিখুন। এখান থেকেই হিসাব শুরু হবে, তাই বাকি টাকা সব সময় ঠিক দেখাবে।"), 13, CalInk.muted, modifier = Modifier.padding(top = 3.dp))
    }
    CalCard {
        wallets.forEachIndexed { i, (k, typed) ->
            if (i > 0) CalDivider()
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                CashBox(CashIcons.wallet(k), CashInk.wallet(k))
                CalTxt(walletName(CashWallet(0L, k)), 15, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f), lines = 1)
                CashNumber(typed, Modifier.width(140.dp)) { v -> wallets = wallets.mapIndexed { n, w -> if (n == i) w.first to v else w } }
            }
        }
        CalDivider()
        CalLine(CalIcons.plus, CalInk.accent, t("Another wallet", "আরেকটি ওয়ালেট"), "", onClick = { more = true })
    }
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CalTxt(t("All together", "সব মিলিয়ে"), 14, CalInk.muted, modifier = Modifier.weight(1f))
            CalTxt(CashText.taka(wallets.sumOf { CashMath.coins(it.second) ?: 0L }, bn), 20, weight = FontWeight.SemiBold, lines = 1)
        }
    }
    CashWide(t("Start", "শুরু করুন"), 2, Modifier.fillMaxWidth()) { onDone(named(), kind, make(false)) }
    CalTxt(t("Skip, start from zero", "বাদ দিন, শূন্য থেকে শুরু"), 14, CalInk.muted, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onDone(named(), kind, make(true)) }.padding(10.dp), align = TextAlign.Center)
    if (more) CalDialog({ more = false }) {
        CalTxt(t("Another wallet", "আরেকটি ওয়ালেট"), 17, weight = FontWeight.SemiBold)
        Column {
            listOf(4, 5, 6, 7, 0, 3).forEach { k -> CalLine(CashIcons.wallet(k), CashInk.wallet(k), walletName(CashWallet(0L, k)), com.lantechbd.onemate.engine.CashKinds.under(k, bn), onClick = { wallets = wallets + (k to ""); more = false }) }
        }
    }
}

// ---- entries --------------------------------------------------------------------------------------------------------

@Composable
private fun CashEntriesPage(b: CashBook, lines: List<CashEntry>, today: LocalDate, away: Int, onAway: (Int) -> Unit, onEntry: (CashEntry) -> Unit, go: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val books = CashStore.data.books
    val (from, to) = cashPeriod(today, away)
    val now = today.toEpochDay()
    val wallets = b.wallets.filter { !it.hidden }
    val inHand = remember(lines, b.wallets, now) { b.wallets.sumOf { CashMath.balance(it, lines, now) } }
    val (income, expense) = remember(lines, from, to) { CashMath.sums(lines, from.toEpochDay(), to.toEpochDay()) }
    CalCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SvgIcon(CashIcons.book(b.kind), 18.dp, CalInk.accent, 1.9f)
                CalPick(books.map { it.name } + t("+ New book", "+ নতুন হিসাব"), books.indexOfFirst { it.id == b.id }.coerceAtLeast(0), plain = true) { i -> if (i < books.size) { CashStore.open(context, books[i].id); onAway(0) } else go("book") }
            }
            CalButton("", icon = CalIcons.left, height = 28) { onAway(away - 1) }
            CalTxt(CashText.period(from, to, bn), 13, weight = FontWeight.SemiBold, modifier = Modifier.clickable { onAway(0) }.padding(horizontal = 7.dp), lines = 1)
            CalButton("", icon = CalIcons.right, height = 28) { onAway(away + 1) }
        }
        CalTxt(t("In hand now", "এখন হাতে আছে"), 12, CalInk.muted, modifier = Modifier.padding(top = 11.dp))
        CalTxt(CashText.taka(inHand, bn), 30, if (inHand < 0L) CalInk.red else GColors.TextPrimary, FontWeight.SemiBold, lines = 1)
        Row(Modifier.fillMaxWidth().padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(Triple(t("Income", "আয়"), income, true), Triple(t("Expense", "খরচ"), expense, false)).forEach { (name, sum, good) ->
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    CashBox(if (good) CashIcons.into else CashIcons.outOf, if (good) CashInk.income else CashInk.expense, 34)
                    Column {
                        CalTxt(name, 12, CalInk.muted, lines = 1)
                        CalTxt(CashText.money(sum, bn), 16, if (good) CashInk.income else CashInk.expense, FontWeight.SemiBold, lines = 1)
                    }
                }
            }
        }
    }
    wallets.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { w ->
                val has = CashMath.balance(w, lines, now)
                Column(
                    Modifier.weight(1f).calBox(RoundedCornerShape(15.dp)).clickable { go("wallets") }.padding(horizontal = 4.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    SvgIcon(CashIcons.wallet(w.kind), 20.dp, CashInk.wallet(w.kind), 1.9f)
                    CalTxt(CashText.money(has, bn), if (has >= 100_000_00L) 12 else 13, if (has < 0L) CalInk.red else GColors.TextPrimary, FontWeight.SemiBold, lines = 1)
                    CalTxt(walletName(w), 12, CalInk.muted, lines = 1)
                }
            }
            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    val shown = remember(lines, from, to) { lines.filter { it.day in from.toEpochDay()..to.toEpochDay() } }
    if (shown.isEmpty()) CalCard {
        CalTxt(t("Nothing written in this month yet.", "এই মাসে এখনো কিছু লেখা হয়নি।"), 15, weight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), align = TextAlign.Center)
        CalTxt(t("Press Income or Expense below.", "নিচের আয় বা খরচ চাপুন।"), 13, CalInk.muted, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), align = TextAlign.Center)
    }
    shown.groupBy { it.day }.forEach { (day, list) ->
        val date = LocalDate.ofEpochDay(day)
        val sum = list.sumOf { when (it.type) { 0 -> -it.amount; 1 -> it.amount; else -> 0L } }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                val near = when (ChronoUnit.DAYS.between(today, date)) { 0L -> t("TODAY · ", "আজ · "); -1L -> t("YESTERDAY · ", "গতকাল · "); else -> "" }
                val name = CalText.dayName(date.dayOfWeek.value, bn) + ", " + CashText.dayMonth(date, bn)
                CalTxt(near + if (bn) name else name.uppercase(), 12, CalInk.muted, FontWeight.SemiBold, Modifier.weight(1f), lines = 1)
                if (sum != 0L) CalTxt(CashText.signed(sum, bn), 12, CalInk.muted, FontWeight.SemiBold, lines = 1)
            }
            CalCard { list.forEachIndexed { i, e -> if (i > 0) CalDivider(); EntryLine(e, b) { onEntry(e) } } }
        }
    }
}

/** What the search found, in every month of the book. */
@Composable
private fun CashFound(query: String, lines: List<CashEntry>, b: CashBook, onEntry: (CashEntry) -> Unit) {
    val bn = calBn
    val q = query.trim()
    if (q.isEmpty()) return
    val key = BanglaFind.key(q)
    val amount = CashMath.coins(q.map { if (it in '০'..'৯') '0' + (it - '০') else it }.filter { it != ',' }.joinToString(""))
    val found = remember(q, lines) { lines.filter { e -> (amount != null && e.amount == amount) || BanglaFind.has(entryTitle(e), key) || BanglaFind.has(entryUnder(e, b), key) } }
    if (found.isEmpty()) { CalTxt(t("Nothing found", "কিছু পাওয়া যায়নি"), 14, CalInk.muted, modifier = Modifier.fillMaxWidth().padding(top = 24.dp), align = TextAlign.Center); return }
    val (income, expense) = CashMath.sums(found, Long.MIN_VALUE, Long.MAX_VALUE)
    CalHead(CashText.num(found.size, bn) + t(" ENTRIES", "টি লেনদেন") + " · " + t("Income ", "আয় ") + CashText.money(income, bn) + " · " + t("Expense ", "খরচ ") + CashText.money(expense, bn))
    CalCard {
        found.take(100).forEachIndexed { i, e ->
            if (i > 0) CalDivider()
            EntryLine(e, b, CalText.dateOnly(LocalDate.ofEpochDay(e.day), bn) + " · " + entryUnder(e, b)) { onEntry(e) }
        }
    }
    if (found.size > 100) IslamNote(t("The newest 100 are shown.", "সবচেয়ে নতুন ১০০টি দেখানো হচ্ছে।"))
}
