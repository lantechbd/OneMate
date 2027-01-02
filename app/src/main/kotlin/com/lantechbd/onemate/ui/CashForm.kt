package com.lantechbd.onemate.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.CashStore
import com.lantechbd.onemate.engine.CashBill
import com.lantechbd.onemate.engine.CashBook
import com.lantechbd.onemate.engine.CashCat
import com.lantechbd.onemate.engine.CashCats
import com.lantechbd.onemate.engine.CashEntry
import com.lantechbd.onemate.engine.CashMath
import java.time.LocalDate

// ---------------------------------------------------------------------------------------------
// v0.1.453: the forms of the cashbook: an entry, a bill, a category, the budget
// ---------------------------------------------------------------------------------------------

/** One category as an icon with its name under it. */
@Composable
private fun CatTile(icon: List<String>, ink: Color, name: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(42.dp).then(if (WhiteLook.on) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (on) AccentFill else CalInk.card), contentAlignment = Alignment.Center) { SvgIcon(icon, 22.dp, ink, 1.9f) }
        Spacer(Modifier.height(5.dp))
        CalTxt(name, 12, if (on) CalInk.accent else GColors.TextPrimary, if (on) FontWeight.SemiBold else FontWeight.Medium, align = TextAlign.Center, lines = 1)
    }
}

/** [count] tiles in rows of five; [tile] draws one of them. */
@Composable
private fun CatRows(count: Int, tile: @Composable (Int, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        (0 until count).chunked(5).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                row.forEach { tile(it, Modifier.weight(1f)) }
                repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * The form of an entry. The keypad and the save button stand under the page and never move, so an amount can be typed at once; while the
 * phone keyboard is open for the note, the keypad gives its place to it.
 */
@Composable
internal fun ColumnScope.CashForm(d: CashDraft, b: CashBook, today: LocalDate, page: ChromePage, onSave: (CashEntry, Int, String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val first = d.entry
    var type by remember(d) { mutableStateOf(first.type) }
    var amount by remember(d) { mutableStateOf(if (first.amount == 0L) "" else CashMath.typed(first.amount)) }
    var cat by remember(d) { mutableStateOf(first.cat) }
    var wallet by remember(d) { mutableStateOf(first.wallet) }
    var to by remember(d) { mutableStateOf(first.to) }
    var day by remember(d) { mutableStateOf(LocalDate.ofEpochDay(first.day)) }
    var every by remember(d) { mutableStateOf(d.every) }
    var note by remember(d) { mutableStateOf(first.note) }
    var picture by remember(d) { mutableStateOf(d.picture) }
    var more by remember { mutableStateOf(false) }
    var fresh by remember { mutableStateOf(false) }
    var dateOpen by remember { mutableStateOf(false) }
    var photoOpen by remember { mutableStateOf(false) }
    val wallets = b.wallets.filter { !it.hidden || it.id == first.wallet || it.id == first.to }
    val cats = CashStore.data.cats.filter { it.income == (type == 1) && !it.hidden }
    val noteFocus = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    // v0.1.457: the form opens without keys; a tap on the amount brings them from the bottom edge
    val pad = rememberPadSwitch()

    Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page).padding(top = 4.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
    CashSegments(listOf(t("Expense", "খরচ"), t("Income", "আয়"), t("Transfer", "টাকা সরানো")), type) {
        if (type != it) { type = it; cat = "" }
        if (it == 2 && (to == 0L || to == wallet)) to = wallets.firstOrNull { w -> w.id != wallet }?.id ?: 0L
    }
    Row(
        Modifier.fillMaxWidth().height(58.dp).calBox(RoundedCornerShape(16.dp)).padBox(pad) { focus.clearFocus() }.padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        CalTxt(UiSettings.currency, 23, CalInk.muted, FontWeight.Medium)
        val coins = CashMath.coins(amount)
        // The digits are grouped while the part after the point stays as it is typed
        val shown = if (coins == null) "0" else CashText.money(coins / 100L * 100L, bn) + (if ('.' in amount) "." + amount.substringAfter('.').map { if (bn) '০' + (it - '0') else it }.joinToString("") else "")
        CalTxt(shown, 30, if (coins == null) CalInk.muted else CashInk.typeInk(type), FontWeight.SemiBold, lines = 1)
        if (pad.open) Box(Modifier.width(2.dp).height(30.dp).background(CalInk.accent))
    }
    if (type != 2) CalCard {
        // The chosen one is always among the first eight
        val head = cats.take(8).let { l -> if (cat.isEmpty() || l.any { it.id == cat }) l else cats.take(7) + catOf(cat) }
        CatRows(head.size + 2) { i, m ->
            when (i) {
                head.size -> CatTile(CashIcons.cats[17], CalInk.muted, t("More", "আরও"), false, m) { more = true }
                head.size + 1 -> CatTile(CalIcons.plus, CalInk.accent, t("New", "নতুন"), false, m) { fresh = true }
                else -> head[i].let { c -> CatTile(CashIcons.cats.getOrElse(c.icon) { CashIcons.cats[17] }, CashInk.of(c.colour), CashCats.name(c, bn), c.id == cat, m) { cat = c.id } }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CalHead(when (type) { 0 -> t("Paid from", "কোথা থেকে দিলেন"); 1 -> t("Came into", "কোথায় জমা হলো"); else -> t("From", "কোথা থেকে") })
        WalletChips(wallets, wallet) { wallet = it; if (type == 2 && to == it) to = wallets.firstOrNull { w -> w.id != it }?.id ?: 0L }
    }
    if (type == 2) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CalHead(t("To", "কোথায়"))
        WalletChips(wallets.filter { it.id != wallet }, to) { to = it }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CalValueBox((if (day == today) t("Today, ", "আজ, ") else "") + CashText.short(day, bn) + (if (day.year != today.year) " " + CalText.num(day.year, bn) else ""), Modifier.weight(1f), CalIcons.calendar) { dateOpen = true }
        CalPick(listOf(t("One time", "একবার"), t("Every day", "প্রতিদিন"), t("Every week", "প্রতি সপ্তাহে"), t("Every month", "প্রতি মাসে"), t("Every year", "প্রতি বছর")), every, Modifier.weight(1f), CashIcons.repeat) { every = it }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CalField(note, t("Note, for example vegetables", "বিবরণ, যেমন সবজি ও ডিম"), Modifier.weight(1f).focusRequester(noteFocus)) { note = it.take(80) }
        val shape = RoundedCornerShape(13.dp)
        Box(Modifier.size(44.dp).then(if (WhiteLook.on) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (picture.isNotEmpty()) AccentFill else CalInk.card).clickable { photoOpen = true }, contentAlignment = Alignment.Center) { SvgIcon(CashIcons.photo, 21.dp, CalInk.accent, 1.9f) }
    }
    }
    fun save() {
        val coins = CashMath.coins(amount) ?: 0L
        when {
            coins <= 0L -> Toast.makeText(context, t("Type the amount.", "টাকার অঙ্ক লিখুন।"), Toast.LENGTH_SHORT).show()
            type == 2 && (to == 0L || to == wallet) -> Toast.makeText(context, t("Another wallet is needed. Add one in Wallets.", "আরেকটি ওয়ালেট লাগবে। ওয়ালেট পেজে যোগ করুন।"), Toast.LENGTH_LONG).show()
            else -> onSave(
                first.copy(
                    type = type, amount = coins, cat = if (type == 2) "" else cat.ifEmpty { if (type == 1) "otherin" else "other" }, wallet = wallet, to = if (type == 2) to else 0L,
                    day = day.toEpochDay(), note = note.trim(),
                ), every, picture,
            )
        }
    }
    Spacer(Modifier.height(9.dp))
    CashWide(when (type) { 0 -> t("Save expense", "খরচ লিখে রাখুন"); 1 -> t("Save income", "আয় লিখে রাখুন"); else -> t("Save transfer", "সরানো লিখে রাখুন") }, type, Modifier.fillMaxWidth()) { save() }
    Spacer(Modifier.height(8.dp))
    PadDock(pad) {
        ToolKeypadCompact(
            onDigit = { amount = cashTyped(ToolEdit.digit(amount, it)) }, onDot = { amount = cashTyped(ToolEdit.dot(amount)) }, onBack = { amount = ToolEdit.back(amount) },
            onNext = { pad.open = false }, onClearAll = { amount = ""; note = "" }, onClearField = { amount = "" }, last = true,
        )
    }

    if (more) CalDialog({ more = false }) {
        CalTxt(t("Categories", "খাত"), 17, weight = FontWeight.SemiBold)
        Column(Modifier.heightIn(max = 430.dp).verticalScroll(rememberScrollState())) {
            CatRows(cats.size) { i, m -> cats[i].let { c -> CatTile(CashIcons.cats.getOrElse(c.icon) { CashIcons.cats[17] }, CashInk.of(c.colour), CashCats.name(c, bn), c.id == cat, m) { cat = c.id; more = false } } }
        }
    }
    if (fresh) CatDialog(null, type == 1, { fresh = false }) { c -> CashStore.update(context) { it.copy(cats = it.cats + c) }; cat = c.id; fresh = false }
    if (dateOpen) CalDateDialog(day, { dateOpen = false }) { day = it; dateOpen = false }
    if (photoOpen) PhotoDialog(picture, { photoOpen = false }) { picture = it }
}

/** The receipt: take a photo, choose one, look at it or take it away. */
@Composable
private fun PhotoDialog(picture: String, onClose: () -> Unit, onChange: (String) -> Unit) {
    val context = LocalContext.current
    var target by remember { mutableStateOf<Uri?>(null) }
    fun take(uri: Uri) {
        val got = PhotoUtil.loadBitmap(context, uri)
        if (got == null) Toast.makeText(context, t("Could not read the picture.", "ছবিটি পড়া যায়নি।"), Toast.LENGTH_SHORT).show() else onChange(PhotoUtil.finishFit(got))
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> val u = target; if (ok && u != null) take(u) }
    val openCamera = rememberCameraOpener(camera)
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) take(uri) }
    val shown = remember(picture) { if (picture.isEmpty()) null else PhotoUtil.decode(picture) }
    CalDialog(onClose) {
        CalTxt(t("Receipt", "রসিদ"), 17, weight = FontWeight.SemiBold)
        if (shown != null) Image(shown.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).clip(RoundedCornerShape(12.dp)))
        else CalTxt(t("Keep a picture of the receipt with this entry. It stays on this phone.", "এই লেনদেনের সাথে রসিদের ছবি রাখুন। ছবি এই ফোনেই থাকবে।"), 14, CalInk.muted)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CalButton(t("Camera", "ক্যামেরা"), Modifier.weight(1f), height = 42) {
                try {
                    val dir = java.io.File(context.cacheDir, "photos").apply { mkdirs() }
                    val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", java.io.File(dir, "receipt.jpg"))
                    target = uri
                    openCamera(uri)
                } catch (ex: Exception) { Toast.makeText(context, t("No camera app found.", "ক্যামেরা অ্যাপ পাওয়া যায়নি।"), Toast.LENGTH_SHORT).show() }
            }
            CalButton(t("Gallery", "গ্যালারি"), Modifier.weight(1f), height = 42) { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (shown != null) CashWide(t("Remove", "মুছুন"), 0, Modifier.weight(1f), height = 42) { onChange("") }
            CalButton(t("Done", "ঠিক আছে"), Modifier.weight(1f), height = 42, onClick = onClose)
        }
    }
}

/** A new category, or a change of [old]. */
@Composable
internal fun CatDialog(old: CashCat?, income: Boolean, onClose: () -> Unit, onDone: (CashCat) -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(if (old == null) "" else CashCats.name(old, UiSettings.shownBangla)) }
    var icon by remember { mutableStateOf(old?.icon ?: 29) }
    var colour by remember { mutableStateOf(old?.colour ?: 0) }
    CalDialog(onClose) {
        CalTxt(if (old == null) t("New category", "নতুন খাত") else t("Change category", "খাত বদলান"), 17, weight = FontWeight.SemiBold)
        CalField(name, t("Name", "নাম")) { name = it.take(18) }
        Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // 17, 22 and 23 are the dots, Khata and the scales, which the app uses itself
            CashIcons.cats.indices.filter { it !in setOf(17, 22, 23) }.chunked(7).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { i ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(if (i == icon) AccentFill else Color.Transparent).clickable { icon = i }, contentAlignment = Alignment.Center) { SvgIcon(CashIcons.cats[i], 21.dp, CashInk.of(colour), 1.9f) }
                        }
                    }
                    repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            CashInk.all.forEachIndexed { i, c ->
                Box(Modifier.size(26.dp).clip(RoundedCornerShape(13.dp)).background(c).clickable { colour = i }, contentAlignment = Alignment.Center) { if (i == colour) SvgIcon(CalIcons.tick, 15.dp, Color.White, 3f) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CalButton(t("Cancel", "বাতিল"), Modifier.weight(1f), height = 42, onClick = onClose)
            CalButton(t("Save", "সেভ"), Modifier.weight(1f), height = 42) {
                if (name.isBlank()) Toast.makeText(context, t("Type a name.", "একটি নাম লিখুন।"), Toast.LENGTH_SHORT).show()
                else {
                    // A built-in category keeps its name in both languages while the name was not changed
                    val same = old != null && old.name.isEmpty() && name.trim() == CashCats.name(old, UiSettings.shownBangla)
                    onDone(CashCat(old?.id ?: ("u" + CashStore.newId()), income, icon, colour, if (same) "" else name.trim(), old?.hidden ?: false))
                }
            }
        }
    }
}

/** The categories: change, order, hide, and new ones. */
@Composable
internal fun CashCatsPage() {
    val context = LocalContext.current
    val bn = calBn
    var income by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<CashCat?>(null) }
    var fresh by remember { mutableStateOf(false) }
    val cats = CashStore.data.cats
    val shown = cats.filter { it.income == income }
    fun up(c: CashCat) = CashStore.update(context) { d ->
        // Moves over the one before it of the same kind
        val at = d.cats.indexOfFirst { it.id == c.id }
        val before = (at - 1 downTo 0).firstOrNull { d.cats[it].income == c.income } ?: return@update d
        d.copy(cats = d.cats.toMutableList().also { it[at] = d.cats[before]; it[before] = d.cats[at] })
    }
    CashSegments(listOf(t("Expense", "খরচ"), t("Income", "আয়")), if (income) 1 else 0) { income = it == 1 }
    CalCard {
        shown.forEachIndexed { i, c ->
            if (i > 0) CalDivider()
            CalLine(CashIcons.cats.getOrElse(c.icon) { CashIcons.cats[17] }, if (c.hidden) CalInk.muted else CashInk.of(c.colour), CashCats.name(c, bn), if (c.hidden) t("Hidden", "লুকানো") else "", onClick = { open = c }) {
                if (i > 0) CalButton("", icon = IslamIcons.up, height = 32) { up(c) }
            }
        }
        CalDivider()
        CalLine(CalIcons.plus, CalInk.accent, t("New category", "নতুন খাত"), "", onClick = { fresh = true })
    }
    IslamNote(t("The first eight stand in the form. Tap one to change or hide it.", "প্রথম আটটি লেখার পেজে থাকে। বদলাতে বা লুকাতে চাপুন।"))
    if (fresh) CatDialog(null, income, { fresh = false }) { c -> CashStore.update(context) { it.copy(cats = it.cats + c) }; fresh = false }
    open?.let { c ->
        var change by remember(c) { mutableStateOf(false) }
        val used = CashStore.data.books.any { b -> b.entries.any { it.cat == c.id } || b.bills.any { it.cat == c.id } || b.repeats.any { it.cat == c.id } }
        if (change) CatDialog(c, c.income, { open = null }) { n -> CashStore.update(context) { d -> d.copy(cats = d.cats.map { if (it.id == n.id) n else it }) }; open = null }
        else CalDialog({ open = null }) {
            CalTxt(CashCats.name(c, bn), 17, weight = FontWeight.SemiBold)
            CalButton(t("Change name, icon or colour", "নাম, আইকন বা রং বদলান"), Modifier.fillMaxWidth(), height = 44) { change = true }
            CalButton(if (c.hidden) t("Show again", "আবার দেখান") else t("Hide", "লুকান"), Modifier.fillMaxWidth(), height = 44) { CashStore.update(context) { d -> d.copy(cats = d.cats.map { if (it.id == c.id) it.copy(hidden = !it.hidden) else it }) }; open = null }
            // One that is used stays, so no entry loses its name
            if (c.name.isNotEmpty() && c.id.startsWith("u") && !used) CashWide(t("Delete", "মুছুন"), 0, Modifier.fillMaxWidth(), height = 44) { CashStore.update(context) { d -> d.copy(cats = d.cats.filter { it.id != c.id }) }; open = null }
        }
    }
}

/** A bill or a regular income. */
@Composable
internal fun CashBillForm(start: CashBill, b: CashBook, today: LocalDate, onDone: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val isNew = b.bills.none { it.id == start.id }
    var income by remember(start) { mutableStateOf(start.income) }
    var name by remember(start) { mutableStateOf(start.name) }
    var amount by remember(start) { mutableStateOf(if (start.amount == 0L) "" else CashMath.typed(start.amount)) }
    var cat by remember(start) { mutableStateOf(start.cat) }
    var wallet by remember(start) { mutableStateOf(start.wallet) }
    var day by remember(start) { mutableStateOf(start.day) }
    var every by remember(start) { mutableStateOf(start.every) }
    var first by remember(start) { mutableStateOf(start.first) }
    var ask by remember { mutableStateOf(false) }
    val cats = CashStore.data.cats.filter { it.income == income && !it.hidden }
    val steps = listOf(1, 2, 3, 6, 12)
    val now = CashMath.monthIndex(today)
    val months = (Math.min(now, first)..now + 12).toList()
    CashSegments(listOf(t("Bill to pay", "বিল"), t("Regular income", "নিয়মিত আয়")), if (income) 1 else 0) { income = it == 1; cat = if (income) "salary" else "bills" }
    CalField(name, if (income) t("Name, for example salary", "নাম, যেমন বেতন") else t("Name, for example gas bill", "নাম, যেমন গ্যাস বিল")) { name = it.take(40) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CalHead(t("Amount (can be changed when you pay)", "টাকা (দেওয়ার সময় বদলানো যাবে)"))
        CashNumber(amount, Modifier.fillMaxWidth()) { amount = it }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CalHead(t("Day of the month", "মাসের কত তারিখে"))
            CalPick((1..31).map { CalText.num(it, bn) + t("", " তারিখ") }, day - 1) { day = it + 1 }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CalHead(t("How often", "কত দিন পর পর"))
            CalPick(listOf(t("Every month", "প্রতি মাসে"), t("Every 2 months", "২ মাস পর পর"), t("Every 3 months", "৩ মাস পর পর"), t("Every 6 months", "৬ মাস পর পর"), t("Once a year", "বছরে একবার")), steps.indexOf(every).coerceAtLeast(0)) { every = steps[it] }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CalHead(t("From the month", "কোন মাস থেকে"))
            CalPick(months.map { m -> CashMath.monthOf(m).let { CashText.monthShort(it.monthValue, bn) + " " + CalText.num(it.year, bn) } }, months.indexOf(first).coerceAtLeast(0)) { first = months[it] }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CalHead(t("Category", "খাত"))
            CalPick(cats.map { CashCats.name(it, bn) }, cats.indexOfFirst { it.id == cat }.coerceAtLeast(0)) { cat = cats[it].id }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CalHead(if (income) t("Comes into", "কোথায় জমা হয়") else t("Paid from", "কোথা থেকে দেন"))
        WalletChips(b.wallets.filter { !it.hidden }, wallet) { wallet = it }
    }
    CashWide(t("Save", "সেভ করুন"), 2, Modifier.fillMaxWidth()) {
        if (name.isBlank()) Toast.makeText(context, t("Type a name.", "একটি নাম লিখুন।"), Toast.LENGTH_SHORT).show()
        else {
            val next = start.copy(income = income, name = name.trim(), cat = if (cats.any { it.id == cat }) cat else cats.firstOrNull()?.id ?: cat, amount = CashMath.coins(amount) ?: 0L, wallet = wallet, day = day, every = every, first = first)
            CashStore.updateBook(context) { k -> k.copy(bills = k.bills.filter { it.id != next.id } + next) }
            onDone()
        }
    }
    if (!isNew) CashWide(t("Delete this bill", "এই বিল মুছুন"), 0, Modifier.fillMaxWidth(), height = 44) { ask = true }
    if (ask) CashAsk(t("Delete this bill?", "এই বিল মুছবেন?"), t("What was already paid stays among the entries.", "আগে যা দিয়েছেন তা লেনদেনে থাকবে।"), t("Delete", "মুছুন"), { ask = false }) {
        CashStore.updateBook(context) { k -> k.copy(bills = k.bills.filter { it.id != start.id }) }
        onDone()
    }
}

/** The amounts of the budget: the whole month and each category. */
@Composable
internal fun CashBudgetEdit(b: CashBook, onDone: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var whole by remember { mutableStateOf(if (b.budget == 0L) "" else CashMath.typed(b.budget)) }
    val cats = CashStore.data.cats.filter { !it.income && (!it.hidden || it.id in b.budgets) }
    var typed by remember { mutableStateOf(b.budgets.mapValues { CashMath.typed(it.value) }) }
    val sum = typed.values.sumOf { CashMath.coins(it) ?: 0L }
    CalCard {
        CalTxt(t("The whole month", "পুরো মাস"), 15, weight = FontWeight.SemiBold)
        CalTxt(t("Leave it empty to use the sum of the categories.", "খালি রাখলে নিচের খাতগুলোর যোগফল ধরা হবে।"), 12, CalInk.muted, modifier = Modifier.padding(bottom = 8.dp))
        CashNumber(whole, Modifier.fillMaxWidth(), if (sum == 0L) "0" else CashMath.typed(sum)) { whole = it }
    }
    CalHead(t("CATEGORIES", "খাত"))
    CalCard {
        cats.forEachIndexed { i, c ->
            if (i > 0) CalDivider()
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                CashBox(CashIcons.cats.getOrElse(c.icon) { CashIcons.cats[17] }, CashInk.of(c.colour))
                CalTxt(CashCats.name(c, bn), 15, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f), lines = 1)
                CashNumber(typed[c.id] ?: "", Modifier.width(130.dp)) { v -> typed = typed + (c.id to v) }
            }
        }
    }
    CashWide(t("Save", "সেভ করুন") + if (sum > 0L) "  ·  " + CashText.taka(CashMath.coins(whole)?.takeIf { it > 0L } ?: sum, bn) else "", 2, Modifier.fillMaxWidth()) {
        CashStore.updateBook(context) { k -> k.copy(budget = CashMath.coins(whole) ?: 0L, budgets = typed.mapNotNull { (id, v) -> CashMath.coins(v)?.takeIf { it > 0L }?.let { id to it } }.toMap()) }
        onDone()
    }
}
