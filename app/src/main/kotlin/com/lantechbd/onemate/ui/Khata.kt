package com.lantechbd.onemate.ui

import androidx.compose.ui.focus.focusRequester
import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.mutableStateListOf
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lantechbd.onemate.data.Country
import com.lantechbd.onemate.data.Countries
import com.lantechbd.onemate.data.KhataCustomer
import com.lantechbd.onemate.data.KhataEntry
import com.lantechbd.onemate.data.KhataMath
import com.lantechbd.onemate.data.KhataReport
import com.lantechbd.onemate.data.ReportItem
import com.lantechbd.onemate.data.KhataViewModel
import com.lantechbd.onemate.data.KhataBackup
import com.lantechbd.onemate.data.KhataInsights
import com.lantechbd.onemate.data.KhataShop
import com.lantechbd.onemate.data.KhataSort
import com.lantechbd.onemate.data.KhataStat
import com.lantechbd.onemate.data.KhataTab
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

/** An amount and note coming from the calculator ("add to khata" from a history line). */
data class KhataPrefill(val amount: String, val note: String = "", val detail: String = "")

/** v0.1.430: what the customer dialog gives back. [kind] 0 = customer, 1 = supplier. */
private data class CustomerForm(val name: String, val phone: String, val photo: String, val kind: Int, val limit: String, val tag: String)

/** What the entry sheet is editing. [entry] is null for a new entry. */
private data class EntryDraft(
    val customerId: String,
    val entry: KhataEntry?,
    val gave: Boolean,
    val amount: String = "",
    val note: String = "",
    val detail: String = "",
)

private val moneyFormat = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))
private val lakhCountries = setOf("BD", "IN", "NP", "PK", "LK")
private fun lakhStyle(): Boolean = UiSettings.country in lakhCountries

/** Full amount. Bangladesh / India style groups as 12,34,567.89; other countries as 1,234,567.89. */
internal fun money(v: BigDecimal): String {
    if (!lakhStyle()) return moneyFormat.format(v)
    val plain = moneyFormat.format(v.abs()).replace(",", "")
    val dot = plain.indexOf('.')
    val int = if (dot >= 0) plain.substring(0, dot) else plain
    val frac = if (dot >= 0) plain.substring(dot) else ""
    val grouped = if (int.length <= 3) int else {
        val head = int.substring(0, int.length - 3)
        val tail = int.substring(int.length - 3)
        head.reversed().chunked(2).joinToString(",").reversed() + "," + tail
    }
    return (if (v.signum() < 0) "-" else "") + grouped + frac
}

/**
 * Short amount for tight places (lists, cards). Below 100 crore (or 1 billion) the full amount is shown;
 * above that it becomes e.g. "12,565.17 Cr" (or "1.26T"), so the customer name never gets squeezed out.
 */
/** v0.1.424 (sample K9-C): a short amount for the light Khata page: lakh/crore in South Asia, K/M/B elsewhere. */
private fun moneyCompact(v: BigDecimal): String {
    val a = v.abs()
    val sign = if (v.signum() < 0) "-" else ""
    fun cut(div: String, unit: String) = sign + money(a.divide(BigDecimal(div), 2, java.math.RoundingMode.DOWN)) + unit
    return if (lakhStyle()) when {
        a >= BigDecimal("10000000") -> cut("10000000", t(" Cr", " কোটি"))
        a >= BigDecimal("100000") -> cut("100000", t(" L", " লাখ"))
        else -> money(v)
    } else when {
        a >= BigDecimal("1000000000") -> cut("1000000000", " B")
        a >= BigDecimal("1000000") -> cut("1000000", " M")
        else -> money(v)
    }
}

private fun moneyShort(v: BigDecimal): String {
    val a = v.abs()
    val limit = BigDecimal("1000000000")
    if (a < limit) return money(v)
    val sign = if (v.signum() < 0) "-" else ""
    return if (lakhStyle()) {
        sign + money(a.divide(BigDecimal("10000000"), 2, java.math.RoundingMode.DOWN)) + t(" Cr", " কোটি")
    } else {
        val (div, unit) = when {
            a >= BigDecimal("1000000000000000") -> BigDecimal("1000000000000000") to "Q"
            a >= BigDecimal("1000000000000") -> BigDecimal("1000000000000") to "T"
            else -> BigDecimal("1000000000") to "B"
        }
        sign + moneyFormat.format(a.divide(div, 2, java.math.RoundingMode.DOWN)) + unit
    }
}

private fun dateText(ms: Long): String =
    SimpleDateFormat("d MMM yyyy", if (UiSettings.bangla) Locale("bn", "BD") else Locale.getDefault()).format(Date(ms))

internal fun startOfToday(): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

/** Keeps digits and one decimal point only. */
private fun cleanNumber(text: String): String {
    var dot = false
    return text.filter { if (it == '.') { if (dot) false else { dot = true; true } } else it.isDigit() }.take(14)
}

/** Result text from the calculator (for example "5,600" or "-3.5") as a plain positive number, or empty. */
fun khataAmountFrom(result: String): String {
    val v = result.replace(",", "").replace('−', '-').trim().toBigDecimalOrNull() ?: return ""
    return v.abs().stripTrailingZeros().toPlainString()
}

/** One history line as stored in an entry's details: "date TAB expression TAB result". */
fun khataDetailLine(ms: Long, expression: String, result: String): String {
    val locale = if (UiSettings.bangla) Locale("bn", "BD") else Locale.getDefault()
    return SimpleDateFormat("d MMM, h:mm a", locale).format(Date(ms)) + "\t" + expression + "\t" + result
}

/**
 * Combines history lines into one khata entry: the amount is the sum of the results and the details keep every
 * line exactly as it was in the history (oldest first), so it can be seen later how the amount was made.
 */
fun khataCombine(lines: List<com.lantechbd.onemate.data.HistoryEntry>): KhataPrefill {
    var total = BigDecimal.ZERO
    val rows = lines.sortedBy { it.createdAt }.map { l ->
        total += khataAmountFrom(l.result).toBigDecimalOrNull() ?: BigDecimal.ZERO
        khataDetailLine(l.createdAt, l.expression, l.result)
    }
    // The khata keeps up to 2,500 characters of details; the oldest lines go first if there are more.
    var detail = rows.joinToString("\n")
    var dropped = 0
    while (detail.length > 2400 && dropped < rows.size - 1) { dropped++; detail = rows.drop(dropped).joinToString("\n") }
    // A single named line gives its name as the note of the khata entry
    val note = lines.singleOrNull()?.name.orEmpty()
    return KhataPrefill(total.stripTrailingZeros().toPlainString(), note, detail)
}

@Composable
fun KhataScreen(onBack: () -> Unit, prefill: KhataPrefill?, vm: KhataViewModel = viewModel()) {
    val context = LocalContext.current
    val customers by vm.customers.collectAsState()
    val entries by vm.entries.collectAsState()
    var openId by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf(prefill) }
    var draft by remember { mutableStateOf<EntryDraft?>(null) }
    var customerDialog by remember { mutableStateOf<KhataCustomer?>(null) }
    var showNewCustomer by remember { mutableStateOf(false) }
    // v0.1.430: the kind of person the New button adds (0 = customer, 1 = supplier)
    var newKind by remember { mutableStateOf(0) }
    var deleteCustomer by remember { mutableStateOf<KhataCustomer?>(null) }
    var deleteMany by remember { mutableStateOf<List<KhataCustomer>?>(null) }
    var showBin by remember { mutableStateOf(false) }
    var showReports by remember { mutableStateOf(false) }
    var showShop by remember { mutableStateOf(false) }
    var showBackup by remember { mutableStateOf(false) }
    var reminderFor by remember { mutableStateOf<KhataStat?>(null) }
    // Statement period: ids waiting for the period choice, and the chosen period (0 = no limit)
    var rangeAsk by remember { mutableStateOf<List<String>?>(null) }
    var rangeFrom by remember { mutableStateOf(0L) }
    var rangeTo by remember { mutableStateOf(0L) }
    // A backup file read from the phone, waiting for the person to confirm
    var restoreData by remember { mutableStateOf<Pair<List<KhataCustomer>, List<KhataEntry>>?>(null) }
    if (showBin) {
        RecycleBinScreen(onBack = { showBin = false }, initialFilter = 2)
        return
    }
    // PDF request: customer ids and whether it is the full "A to Z" export
    var reportReq by remember { mutableStateOf<Pair<List<String>, Boolean>?>(null) }
    var downloadFile by remember { mutableStateOf<java.io.File?>(null) }
    val saver = rememberLauncherForActivityResult(com.lantechbd.onemate.data.CreateAnyDocument()) { uri ->
        val f = downloadFile
        downloadFile = null
        if (uri != null && f != null) {
            val ok = KhataReport.save(context, f, uri)
            com.lantechbd.onemate.data.ProblemLog.add(context, "save", "name=${f.name} ok=$ok uri=$uri")
            Toast.makeText(context, if (ok) t("File saved.", "ফাইল সেভ হয়েছে।") else t("Could not save the file.", "ফাইল সেভ করা যায়নি।"), Toast.LENGTH_LONG).show()
        }
    }
    // Several files at once: the user picks a folder and every file is written into it
    var downloadFiles by remember { mutableStateOf<List<Pair<java.io.File, String>>>(emptyList()) }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { folder ->
        val list = downloadFiles
        downloadFiles = emptyList()
        if (folder != null && list.isNotEmpty()) {
            val n = com.lantechbd.onemate.data.HistoryExport.saveMany(context, list, folder)
            if (n < list.size) com.lantechbd.onemate.data.ProblemLog.add(context, "save", "folder: $n of ${list.size} saved")
            Toast.makeText(context, t("$n of ${list.size} files saved.", "${list.size}টির মধ্যে ${n}টি ফাইল সেভ হয়েছে।"), Toast.LENGTH_LONG).show()
        }
    }
    fun makeReport(ids: List<String>, full: Boolean, format: com.lantechbd.onemate.data.ExportFormat): java.io.File? = try {
        val items = ids.mapNotNull { id -> customers.firstOrNull { it.id == id }?.let { c -> ReportItem(c, entries.filter { it.customerId == c.id }) } }
        if (format == com.lantechbd.onemate.data.ExportFormat.PDF) KhataReport.create(context, items, full, UiSettings.bangla, KhataShop.load(context), rangeFrom, rangeTo)
        else com.lantechbd.onemate.data.TableExport.create(context, KhataReport.table(items, full, UiSettings.bangla, rangeFrom, rangeTo), format, "onemate-khata")
    } catch (ex: Exception) {
        val why = "${format.label}: ${ex.message ?: ex.javaClass.simpleName}"
        com.lantechbd.onemate.data.ProblemLog.add(context, "export", why)
        Toast.makeText(context, why, Toast.LENGTH_LONG).show()
        null
    }

    // Every change (add, edit, delete) needs the PIN, so nobody else can alter the khata on an unlocked phone.
    val gate = rememberPinGate()

    fun askReport(ids: List<String>, full: Boolean) {
        if (full) { rangeFrom = 0L; rangeTo = 0L; reportReq = ids to true } else rangeAsk = ids
    }

    fun saveBackup() {
        try {
            val file = java.io.File(java.io.File(context.cacheDir, "backups").apply { mkdirs() }, "onemate-khata-backup.json")
            file.writeText(KhataBackup.toJson(customers, entries, System.currentTimeMillis()))
            downloadFile = file
            saver.launch(file.name to "application/json")
        } catch (ex: Exception) {
            Toast.makeText(context, t("Could not make the backup.", "ব্যাকআপ বানানো যায়নি।"), Toast.LENGTH_LONG).show()
        }
    }
    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = try {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }?.takeIf { it.size < 30_000_000 }?.toString(Charsets.UTF_8)
            } catch (ex: Exception) { null }
            val parsed = text?.let { KhataBackup.parse(it) }
            if (parsed == null) Toast.makeText(context, t("This is not an OneMate khata backup.", "এটি OneMate খাতার ব্যাকআপ ফাইল নয়।"), Toast.LENGTH_LONG).show()
            else restoreData = parsed
        }
    }

    fun open(id: String) {
        openId = id
        pending?.let { p -> gate.require { draft = EntryDraft(id, null, true, p.amount, p.note, p.detail) }; pending = null }
    }

    val current = customers.firstOrNull { it.id == openId }
    val summaries = remember(customers, entries) {
        val byCustomer = entries.groupBy { it.customerId }
        customers.map { c -> KhataInsights.stat(c, byCustomer[c.id].orEmpty()) }
    }
    // v0.1.430: what the khata notifications will show (return dates today and tomorrow, today's totals)
    val shownBn = UiSettings.shownBangla
    LaunchedEffect(summaries, entries, shownBn) {
        val today = startOfToday()
        val due = summaries.filter { it.balance.signum() > 0 && it.dueDate > 0L && !it.customer.isSupplier }
            .map { com.lantechbd.onemate.data.KhataAlerts.Due(it.customer.name, UiSettings.currency + " " + money(it.balance), it.dueDate) }
        val days = entries.filter { it.date >= today - 2 * 86_400_000L }.groupBy { it.date }.mapValues { (_, list) ->
            val g = list.filter { it.gave }.fold(BigDecimal.ZERO) { a, e -> a + (e.amount.toBigDecimalOrNull() ?: BigDecimal.ZERO) }
            val r = list.filter { !it.gave }.fold(BigDecimal.ZERO) { a, e -> a + (e.amount.toBigDecimalOrNull() ?: BigDecimal.ZERO) }
            (UiSettings.currency + " " + money(g)) to (UiSettings.currency + " " + money(r))
        }
        val newToday = customers.count { KhataInsights.dayStart(it.createdAt) == today }
        com.lantechbd.onemate.data.KhataAlerts.writeSnapshot(context, due, days, newToday, today, shownBn)
    }
    if (current == null && showReports) {
        KhataReportsPage(
            stats = summaries, entries = entries,
            onBack = { showReports = false },
            onShop = { showShop = true },
            onBackup = { gate.require { showBackup = true } },
            onOpen = { id -> showReports = false; open(id) },
        )
    } else if (current == null) {
        HomePage(
            summaries = summaries, pending = pending,
            onBack = onBack, onOpen = ::open, onNew = { newKind = 0; gate.require { showNewCustomer = true } },
            onNewOf = { k -> newKind = k; gate.require { showNewCustomer = true } },
            onShop = { showShop = true },
            shopName = remember(showShop) { KhataShop.load(context).name },
            onDelete = { deleteCustomer = it },
            onBin = { showBin = true },
            onDeleteMany = { deleteMany = it },
            onReportMany = { list, full -> gate.require { askReport(list.map { it.id }, full) } },
            onReports = { showReports = true },
        )
    } else {
        val list = remember(entries, current.id) { entries.filter { it.customerId == current.id } }
        LedgerPage(
            customer = current, entries = list,
            onBack = { openId = null },
            onAdd = { gave -> gate.require { draft = EntryDraft(current.id, null, gave) } },
            onEdit = { e -> gate.require { draft = EntryDraft(current.id, e, e.gave) } },
            onEditCustomer = { gate.require { customerDialog = current } },
            onDeleteCustomer = { deleteCustomer = current },
            onReport = { full -> gate.require { askReport(listOf(current.id), full) } },
            onRemind = {
                val st = KhataInsights.stat(current, list)
                if (st.balance.signum() > 0) reminderFor = st
                else Toast.makeText(context, t("Nothing is owed by this customer.", "এই কাস্টমারের কাছে এখন কিছু পাওনা নেই।"), Toast.LENGTH_SHORT).show()
            },
        )
    }

    if (showNewCustomer) {
        CustomerDialog(
            initial = null, startKind = newKind, tags = customers.map { it.tag }.filter { it.isNotBlank() }.distinct().sorted(),
            onSave = { f ->
                showNewCustomer = false
                open(vm.addCustomer(f.name, f.phone, f.photo, f.kind, f.limit, f.tag))
            },
            onDismiss = { showNewCustomer = false },
        )
    }
    customerDialog?.let { c ->
        CustomerDialog(
            initial = c, startKind = c.kind, tags = customers.map { it.tag }.filter { it.isNotBlank() }.distinct().sorted(),
            onSave = { f -> vm.updateCustomer(c.copy(name = f.name, phone = f.phone, photo = f.photo, kind = f.kind, limit = f.limit, tag = f.tag)); customerDialog = null },
            onDismiss = { customerDialog = null },
        )
    }
    deleteCustomer?.let { c ->
        val n = entries.count { it.customerId == c.id }
        ThreeStepDialog(
            title1 = t("Delete ${c.name}?", "${c.name} কে মুছবেন?"),
            body1 = t(
                "This customer and all $n of their entries are taken out of your khata.",
                "এই কাস্টমার ও তার সব $n টি লেনদেন আপনার খাতা থেকে সরে যাবে।",
            ),
            title2 = t("Please read this carefully", "ভালো করে পড়ুন"),
            body2 = t(
                "The customer and the entries wait in the Recycle Bin for 90 days, then they are removed for good. To bring them back you must type a picture code again. Your app PIN is needed at the end.",
                "কাস্টমার ও লেনদেন ৯০ দিন রিসাইকেল বিনে থাকবে, তারপর চিরতরে মুছে যাবে। ফিরিয়ে আনতে আবার ছবির কোড লিখতে হবে। শেষে অ্যাপ পিন লাগবে।",
            ),
            confirmLabel = t("Delete", "মুছুন"),
            onConfirm = { gate.require(hard = true) { vm.deleteCustomer(c.id); deleteCustomer = null; openId = null } },
            onDismiss = { deleteCustomer = null },
        )
    }
    deleteMany?.let { list ->
        val count = entries.count { e -> list.any { it.id == e.customerId } }
        ThreeStepDialog(
            title1 = t("Delete ${list.size} customers?", "${list.size} জন কাস্টমার মুছবেন?"),
            body1 = t(
                "The ${list.size} marked customers and all $count of their entries are taken out of your khata.",
                "মার্ক করা ${list.size} জন কাস্টমার ও তাদের সব $count টি লেনদেন আপনার খাতা থেকে সরে যাবে।",
            ),
            title2 = t("Please read this carefully", "ভালো করে পড়ুন"),
            body2 = t(
                "They wait in the Recycle Bin for 90 days, then they are removed for good. To bring a customer back you must type a picture code again. Your app PIN is needed at the end.",
                "এরা ৯০ দিন রিসাইকেল বিনে থাকবে, তারপর চিরতরে মুছে যাবে। কাস্টমার ফিরিয়ে আনতে আবার ছবির কোড লিখতে হবে। শেষে অ্যাপ পিন লাগবে।",
            ),
            confirmLabel = t("Delete", "মুছুন"),
            onConfirm = { gate.require { list.forEach { vm.deleteCustomer(it.id) }; deleteMany = null; openId = null } },
            onDismiss = { deleteMany = null },
        )
    }
    reportReq?.let { (ids, full) ->
        ShareDownloadDialog(
            title = (if (full) t("Export all details", "সব তথ্য এক্সপোর্ট") else t("Statement", "বিবরণ")) +
                if (ids.size > 1) " · ${ids.size}" else "",
            onShare = { formats ->
                reportReq = null
                val files = formats.mapNotNull { fmt -> makeReport(ids, full, fmt)?.let { it to fmt.mime } }
                try { com.lantechbd.onemate.data.HistoryExport.shareMany(context, files, "OneMate") } catch (ex: Exception) { com.lantechbd.onemate.data.ProblemLog.add(context, "share", ex.toString()) }
            },
            onDownload = { formats ->
                reportReq = null
                val files = formats.mapNotNull { fmt -> makeReport(ids, full, fmt)?.let { it to fmt.mime } }
                try {
                    if (files.size == 1) { downloadFile = files[0].first; saver.launch(files[0].first.name to files[0].second) }
                    else if (files.size > 1) { downloadFiles = files; folderPicker.launch(null) }
                } catch (ex: Exception) {
                    Toast.makeText(context, t("Could not open the save screen.", "সেভ করার স্ক্রিন খোলা যায়নি।"), Toast.LENGTH_LONG).show()
                }
            },
            onDismiss = { reportReq = null },
        )
    }
    draft?.let { d ->
        val who = customers.firstOrNull { it.id == d.customerId }
        EntrySheet(
            draft = d,
            customerName = who?.name.orEmpty(),
            supplier = who?.isSupplier == true,
            limit = if (who?.isSupplier == true) null else who?.limit?.toBigDecimalOrNull()?.takeIf { it.signum() > 0 },
            balanceBefore = KhataMath.balance(entries.filter { it.customerId == d.customerId && it.id != d.entry?.id }),
            onSave = { vm.saveEntry(it); draft = null },
            onDelete = { id -> gate.require { vm.deleteEntry(id); draft = null } },
            onDismiss = { draft = null },
        )
    }
    rangeAsk?.let { ids ->
        RangeDialog(
            onPick = { a, b -> rangeFrom = a; rangeTo = b; rangeAsk = null; reportReq = ids to false },
            onDismiss = { rangeAsk = null },
        )
    }
    reminderFor?.let { st -> ReminderDialog(st.customer, st.balance, st.dueDate) { reminderFor = null } }
    if (showShop) ShopDialog { showShop = false }
    if (showBackup) {
        BackupDialog(
            customers = customers.size, entries = entries.size,
            onSave = { showBackup = false; saveBackup() },
            onRestore = { showBackup = false; restorePicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
            onDismiss = { showBackup = false },
        )
    }
    restoreData?.let { (cs, es) ->
        val haveC = customers.map { it.id }.toSet()
        val haveE = entries.map { it.id }.toSet()
        val addC = cs.count { it.id !in haveC }
        val addE = es.count { it.id !in haveE }
        ConfirmDialog(
            title = t("Restore from this backup?", "এই ব্যাকআপ থেকে ফেরাবেন?"),
            message = t(
                "$addC customers and $addE entries that are missing here will be added. Nothing you have now is changed or removed.",
                "এখানে নেই এমন $addC জন কাস্টমার ও $addE টি লেনদেন যোগ হবে। এখন যা আছে তা বদলাবে না, মুছবেও না।",
            ),
            confirmLabel = t("Restore", "ফেরান"),
            onConfirm = { gate.require { vm.importMissing(cs, es); restoreData = null } },
            onDismiss = { restoreData = null },
        )
    }
    PinGateDialogs(gate)
}

// ---- Home: customer list ----

@Composable
private fun HomePage(
    summaries: List<KhataStat>, pending: KhataPrefill?,
    onBack: () -> Unit, onOpen: (String) -> Unit, onNew: () -> Unit, onDelete: (KhataCustomer) -> Unit, onBin: () -> Unit,
    onDeleteMany: (List<KhataCustomer>) -> Unit, onReportMany: (List<KhataCustomer>, Boolean) -> Unit, onReports: () -> Unit,
    onNewOf: (Int) -> Unit, onShop: () -> Unit, shopName: String,
) {
    // v0.1.377: the simple light look has its own, lighter page (samples E60-E63)
    if (WhiteLook.on) {
        HomePageLight(summaries, pending, onBack, onOpen, onNewOf, onBin, onDeleteMany, onReportMany, onReports, onShop, shopName)
        return
    }
    // Marking mode: mark customers, then delete, PDF or export them together
    var selectMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    fun endSelect() { selectMode = false; selected = emptySet() }
    androidx.activity.compose.BackHandler(enabled = selectMode) { endSelect() }
    var query by remember { mutableStateOf("") }
    var helpOpen by remember { mutableStateOf(false) }
    val receive = summaries.filter { it.balance.signum() > 0 }.fold(BigDecimal.ZERO) { a, s -> a + s.balance }
    val give = summaries.filter { it.balance.signum() < 0 }.fold(BigDecimal.ZERO) { a, s -> a + s.balance.abs() }
    // Tabs, sorting and the "due today / overdue" filter of the list
    val today = remember { startOfToday() }
    var tab by remember { mutableStateOf(KhataTab.ALL) }
    var sortBy by remember { mutableStateOf(KhataSort.MOST_DUE) }
    var dueOnly by remember { mutableStateOf(false) }
    var howOpen by remember { mutableStateOf(false) }
    val shown = KhataInsights.sort(KhataInsights.filter(summaries, tab, query, dueOnly, today), sortBy)

    Page(
        title = t("Khata", "খাতা"), onBack = onBack,
        action = {
            // The ? button shows or hides the help text of the khata
            if (!selectMode) Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(if (helpOpen) AccentFill else Color.Transparent).clickable { helpOpen = !helpOpen },
                contentAlignment = Alignment.Center,
            ) { BasicText("?", style = label(18, if (helpOpen) AccentInk else GColors.AmberText, FontWeight.Bold)) }
            // The how-to video of the khata (drawn in code)
            if (!selectMode) Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable { howOpen = true }, contentAlignment = Alignment.Center) {
                SvgIcon(listOf("M12 3a9 9 0 1 0 0.01 0", "M10 8.5l5.5 3.5-5.5 3.5z"), 20.dp, GColors.AmberText, 1.8f)
            }
            if (howOpen) HowListDialog(howFor("khata")) { howOpen = false }
            if (!selectMode) Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onReports), contentAlignment = Alignment.Center) {
                SvgIcon(KhataChartIcon, 20.dp, GColors.TextSecondary, 1.8f)
            }
            if (!selectMode) Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onBin), contentAlignment = Alignment.Center) {
                SvgIcon(Icons.Trash, 20.dp, GColors.TextSecondary, 1.8f)
            }
            if (summaries.isNotEmpty()) {
                if (selectMode) {
                    BasicText(
                        t("All", "সব"),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { selected = shown.map { it.customer.id }.toSet() }.padding(10.dp),
                        style = label(14, GColors.Amber, FontWeight.SemiBold),
                    )
                    BasicText(
                        t("Cancel", "বাতিল"),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { endSelect() }.padding(10.dp),
                        style = label(14, GColors.Amber, FontWeight.SemiBold),
                    )
                } else {
                    BasicText(
                        t("Select", "বাছাই"),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { selectMode = true }.padding(10.dp),
                        style = label(14, GColors.Amber, FontWeight.SemiBold),
                    )
                }
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (helpOpen) {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(GColors.Surface).padding(12.dp)) {
                        BasicText(toolHelp("khata"), style = label(14, GColors.TextPrimary))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TotalCard(t("You will get", "মোট পাবো"), receive, GColors.Receive, Modifier.weight(1f))
                    TotalCard(t("You will give", "মোট দেবো"), give, GColors.Give, Modifier.weight(1f))
                }
                DueStrip(KhataInsights.dueTodayCount(summaries, today), KhataInsights.overdueCount(summaries, today), dueOnly) { dueOnly = !dueOnly }
                if (pending != null) {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AccentFill).padding(14.dp),
                    ) {
                        BasicText(
                            t("Choose a customer to add ${UiSettings.currency} ${pending.amount.ifEmpty { "…" }} to the khata", "${UiSettings.currency} ${pending.amount.ifEmpty { "…" }} খাতায় রাখতে একজন কাস্টমার বেছে নিন"),
                            style = label(14, GColors.Ink, FontWeight.SemiBold),
                        )
                    }
                }
                KhataInput(
                    value = query, onChange = { query = it }, hint = t("Search customer", "কাস্টমার খুঁজুন"),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (summaries.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KChip(t("All", "সব") + " " + KhataInsights.count(summaries, KhataTab.ALL), tab == KhataTab.ALL, { tab = KhataTab.ALL })
                        KChip(t("Get", "পাবো") + " " + KhataInsights.count(summaries, KhataTab.GET), tab == KhataTab.GET, { tab = KhataTab.GET })
                        KChip(t("Give", "দেবো") + " " + KhataInsights.count(summaries, KhataTab.GIVE), tab == KhataTab.GIVE, { tab = KhataTab.GIVE })
                        KChip(t("Settled", "মিটেছে") + " " + KhataInsights.count(summaries, KhataTab.SETTLED), tab == KhataTab.SETTLED, { tab = KhataTab.SETTLED })
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(t("Sort:", "সাজানো:"), style = label(12, GColors.TextSecondary, FontWeight.Medium))
                        KChip(t("Most due", "বেশি বাকি আগে"), sortBy == KhataSort.MOST_DUE, { sortBy = KhataSort.MOST_DUE })
                        KChip(t("Oldest due", "পুরনো বাকি আগে"), sortBy == KhataSort.OLDEST_DUE, { sortBy = KhataSort.OLDEST_DUE })
                        KChip(t("Name", "নাম"), sortBy == KhataSort.NAME, { sortBy = KhataSort.NAME })
                        KChip(t("Recent", "সাম্প্রতিক লেনদেন"), sortBy == KhataSort.RECENT, { sortBy = KhataSort.RECENT })
                    }
                }
                if (summaries.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                        BasicText(
                            t("No customers yet. Tap “+ New customer” to start your khata.", "এখনো কোনো কাস্টমার নেই। খাতা শুরু করতে “+ নতুন কাস্টমার” চাপুন।"),
                            style = label(15), modifier = Modifier.padding(24.dp),
                        )
                    }
                } else {
                    PullToRefresh(Modifier.fillMaxSize()) {
                    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp)) {
                        if (shown.isEmpty()) item {
                            BasicText(t("No customer matches.", "মেলে এমন কাস্টমার নেই।"), style = label(14), modifier = Modifier.padding(16.dp))
                        }
                        items(shown, key = { it.customer.id }) { s ->
                            val id = s.customer.id
                            CustomerRow(
                                s, selectMode = selectMode, marked = id in selected, today = today,
                                onDelete = { onDelete(s.customer) },
                                onLongPress = { selectMode = true; selected = selected + id },
                            ) {
                                if (selectMode) selected = if (id in selected) selected - id else selected + id else onOpen(id)
                            }
                        }
                    }
                    }
                }
            }
            if (selectMode) {
                // Actions for the marked customers
                val chosen = summaries.filter { it.customer.id in selected }.map { it.customer }
                val on = chosen.isNotEmpty()
                Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectAction(t("Statement", "বিবরণ") + if (on) " (${chosen.size})" else "", on, GColors.Amber, Modifier.weight(1f)) { onReportMany(chosen, false); endSelect() }
                    SelectAction(t("Export", "এক্সপোর্ট") + if (on) " (${chosen.size})" else "", on, AccentFill, Modifier.weight(1f)) { onReportMany(chosen, true); endSelect() }
                    SelectAction(t("Delete", "ডিলিট") + if (on) " (${chosen.size})" else "", on, GColors.Give, Modifier.weight(1f)) { onDeleteMany(chosen); endSelect() }
                }
            } else {
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(bottom = 16.dp)
                        .clip(RoundedCornerShape(28.dp)).background(AccentFill).clickable(onClick = onNew)
                        .padding(horizontal = 22.dp, vertical = 17.dp),
                ) { BasicText(t("+ New customer", "+ নতুন কাস্টমার"), style = label(14, GColors.Ink, FontWeight.Bold)) }
            }
        }
    }
}

@Composable
private fun SelectAction(text: String, enabled: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(54.dp).clip(RoundedCornerShape(16.dp)).background(if (enabled) color else GColors.SurfaceHigh).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { BasicText(text, maxLines = 1, style = label(14, if (enabled) (if (WhiteLook.on && color == WhiteLook.EqSoft) WhiteLook.BlueDeep else GColors.Ink) else GColors.TextSecondary, FontWeight.Bold)) }
}

/**
 * Asks for the file formats (one or many can be marked) and whether the files should be shared or saved
 * ("downloaded") to the phone.
 */
@Composable
internal fun ShareDownloadDialog(
    title: String,
    onShare: (List<com.lantechbd.onemate.data.ExportFormat>) -> Unit,
    onDownload: (List<com.lantechbd.onemate.data.ExportFormat>) -> Unit,
    onDismiss: () -> Unit,
) {
    val noRipple = remember { MutableInteractionSource() }
    val all = com.lantechbd.onemate.data.ExportFormat.values().toList()
    var marked by remember { mutableStateOf(setOf(com.lantechbd.onemate.data.ExportFormat.PDF)) }
    val chosen = all.filter { it in marked }
    val ready = chosen.isNotEmpty()
    BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)).clickable(interactionSource = noRipple, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(title, style = label(18, GColors.TextPrimary, FontWeight.SemiBold))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("Mark the file formats", "ফাইলের ধরন মার্ক করুন"), modifier = Modifier.weight(1f), style = label(13, GColors.TextSecondary, FontWeight.Medium))
                BasicText(
                    t("Mark all", "সব মার্ক"),
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { marked = all.toSet() }.padding(horizontal = 8.dp, vertical = 6.dp),
                    style = label(13, if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber, FontWeight.SemiBold),
                )
                BasicText(
                    t("Clear", "মুছুন"),
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { marked = emptySet() }.padding(horizontal = 8.dp, vertical = 6.dp),
                    style = label(13, GColors.TextSecondary, FontWeight.SemiBold),
                )
            }
            // Format chips: two rows (4 + 3); tap toggles the mark
            all.chunked(4).forEach { rowFormats ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowFormats.forEach { f ->
                        val on = f in marked
                        Box(
                            Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).background(if (on) AccentFill else GColors.SurfaceHigh)
                                .then(if (on) Modifier else Modifier)
                                .clickable { marked = if (on) marked - f else marked + f },
                            contentAlignment = Alignment.Center,
                        ) {
                            // v0.1.394 (sample E123): a small tick on a marked format in the light look
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (on && WhiteLook.on) { SvgIcon(listOf("M5 12.5l4.5 4.5L19 7.5"), 13.dp, AccentInk, 2.6f); Spacer(Modifier.width(3.dp)) }
                                BasicText(f.label, maxLines = 1, style = label(13, if (on) AccentInk else GColors.TextPrimary, FontWeight.SemiBold))
                            }
                        }
                    }
                    repeat(4 - rowFormats.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            val many = chosen.size > 1
            // Download and Share side by side: same height, filled amber vs outlined
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // v0.1.394 (sample E123): in the light look both are the pinned soft blue button, no border
                val wl = WhiteLook.on
                val shp = RoundedCornerShape(14.dp)
                Row(
                    Modifier.weight(1f).height(52.dp).then(if (wl && ready) Modifier.whiteSoft(shp) else Modifier).clip(shp)
                        .background(if (ready) AccentFill else GColors.SurfaceHigh)
                        .clickable(enabled = ready) { onDownload(chosen) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SvgIcon(Icons.Download, 18.dp, if (ready) AccentInk else GColors.TextSecondary, 2.2f)
                    Spacer(Modifier.width(6.dp))
                    BasicText(
                        if (many) t("Download (${chosen.size})", "ডাউনলোড (${chosen.size})") else t("Download", "ডাউনলোড"),
                        maxLines = 1, style = label(15, if (ready) AccentInk else GColors.TextSecondary, FontWeight.Bold),
                    )
                }
                Row(
                    Modifier.weight(1f).height(52.dp).then(if (wl && ready) Modifier.whiteSoft(shp) else Modifier).clip(shp)
                        .then(if (wl) Modifier.background(if (ready) AccentFill else GColors.SurfaceHigh) else Modifier.clip(shp).chosen(ready))
                        .clickable(enabled = ready) { onShare(chosen) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SvgIcon(
                        if (wl) listOf("M16 6l-4-4-4 4", "M12 2v13", "M5 12v7a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-7") else Icons.Share,
                        18.dp, if (!ready) GColors.TextSecondary else if (wl) AccentInk else GColors.Amber, 2f,
                    )
                    Spacer(Modifier.width(6.dp))
                    BasicText(
                        if (many) t("Share (${chosen.size})", "শেয়ার (${chosen.size})") else t("Share", "শেয়ার"),
                        maxLines = 1, style = label(15, if (!ready) GColors.TextSecondary else if (wl) AccentInk else GColors.TextPrimary, FontWeight.Bold),
                    )
                }
            }
            BasicText(
                t("Cancel", "বাতিল"),
                modifier = Modifier.fillMaxWidth().clickable(onClick = onDismiss).padding(8.dp),
                style = label(14, GColors.TextSecondary, FontWeight.Medium).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            )
        }
    }
}

@Composable
private fun TotalCard(title: String, amount: BigDecimal, color: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(GColors.Surface).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText(title, style = label(13, GColors.TextSecondary, FontWeight.Medium))
        BasicText(UiSettings.currency + " " + moneyShort(amount), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, style = label(22, color, FontWeight.Bold))
    }
}

@Composable
private fun CustomerRow(s: KhataStat, selectMode: Boolean, marked: Boolean, today: Long, onDelete: () -> Unit, onLongPress: () -> Unit, onClick: () -> Unit) {
    val color = when { s.balance.signum() > 0 -> GColors.Receive; s.balance.signum() < 0 -> GColors.Give; else -> GColors.TextSecondary }
    val tag = when {
        s.balance.signum() > 0 -> t("You will get", "পাবো")
        s.balance.signum() < 0 -> t("You will give", "দেবো")
        else -> t("Settled", "মিটে গেছে")
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (marked) GColors.SurfaceHigh else GColors.Surface)
            .chosen(marked)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KhataAvatar(s.customer, 44)
        Column(Modifier.weight(1f).widthIn(min = 96.dp)) {
            BasicText(s.customer.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(16, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(t("Last: ", "শেষ: ") + agoText(KhataInsights.days(KhataInsights.dayStart(s.last), today)), style = label(12))
            if (s.dueDate > 0L) BasicText(t("Return: ", "ফেরত: ") + dateText(s.dueDate), style = label(12, GColors.AmberText))
            KhataInsights.badge(s, today)?.let { b -> Spacer(Modifier.height(3.dp)); StatusBadge(b) }
        }
        Column(horizontalAlignment = Alignment.End) {
            BasicText(UiSettings.currency + " " + moneyShort(s.balance.abs()), maxLines = 1, softWrap = false, style = label(17, color, FontWeight.Bold))
            BasicText(tag, style = label(12, GColors.TextSecondary, FontWeight.Medium))
        }
        // One tap on the bin asks to confirm, then needs the app PIN (deleting a customer removes all entries)
        if (selectMode) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(if (marked) GColors.Amber else RestFill),
                contentAlignment = Alignment.Center,
            ) { if (marked) SvgIcon(listOf("M5 12.5l4.5 4.5L19 7.5"), 16.dp, GColors.Ink, 3f) }
        } else {
            Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onDelete), contentAlignment = Alignment.Center) {
                SvgIcon(Icons.Trash, 19.dp, GColors.Give, 1.9f)
            }
        }
    }
}

// ---- Ledger of one customer ----

/** "Today", "Yesterday" or "N days ago". */
private fun agoText(days: Int): String = when {
    days <= 0 -> t("today", "আজ")
    days == 1 -> t("yesterday", "গতকাল")
    else -> t("$days days ago", "$days দিন আগে")
}

private data class LedgerRow(val entry: KhataEntry, val balance: BigDecimal)

@Composable
private fun LedgerPage(
    customer: KhataCustomer, entries: List<KhataEntry>,
    onBack: () -> Unit, onAdd: (Boolean) -> Unit, onEdit: (KhataEntry) -> Unit,
    onEditCustomer: () -> Unit, onDeleteCustomer: () -> Unit, onReport: (full: Boolean) -> Unit, onRemind: () -> Unit,
) {
    val pageContext = LocalContext.current
    val balance = KhataMath.balance(entries)
    val dueDate = remember(entries) { KhataInsights.stat(customer, entries).dueDate }
    val rows = remember(entries) {
        var run = BigDecimal.ZERO
        entries.sortedWith(compareBy<KhataEntry>({ it.date }, { it.createdAt }))
            .map { run += it.signed; LedgerRow(it, run) }
            .reversed()
    }
    var detailFor by remember { mutableStateOf<KhataEntry?>(null) }
    val color = when { balance.signum() > 0 -> GColors.Receive; balance.signum() < 0 -> GColors.Give; else -> GColors.TextSecondary }
    val headline = when {
        balance.signum() > 0 -> t("You will get from ${customer.name}", "${customer.name} আপনাকে দেবে")
        balance.signum() < 0 -> t("You will give to ${customer.name}", "আপনি ${customer.name} কে দেবেন")
        else -> t("All settled", "হিসাব মেটানো")
    }
    Page(
        title = customer.name, onBack = onBack,
        action = {
            // v0.1.428 (sample KD-A): light look: two small white buttons with an icon, Mate blue
            if (WhiteLook.on) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LedgerTopButton(t("Export", "এক্সপোর্ট"), listOf("M12 4v11", "M7 10l5 5 5-5", "M5 19h14")) { onReport(true) }
                LedgerTopButton(t("Statement", "বিবরণ"), KhataDocIcon) { onReport(false) }
            } else {
            BasicText(
                t("Export", "এক্সপোর্ট"),
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { onReport(true) }.padding(10.dp),
                style = label(14, GColors.Amber, FontWeight.Bold),
            )
            BasicText(
                t("Statement", "বিবরণ"),
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { onReport(false) }.padding(10.dp),
                style = label(14, GColors.Amber, FontWeight.Bold),
            )
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            PullToRefresh(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp)) {
                item {
                    Column(Modifier.fillMaxWidth().then(if (WhiteLook.on) Modifier.whiteSoft(RoundedCornerShape(20.dp)) else Modifier).clip(RoundedCornerShape(20.dp)).background(GColors.Surface).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            KhataAvatar(customer, 52)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(headline, style = label(13, GColors.TextSecondary, FontWeight.Medium))
                                BasicText(UiSettings.currency + " " + moneyShort(balance.abs()), maxLines = 1, softWrap = false, style = label(26, color, FontWeight.Bold))
                                if (moneyShort(balance.abs()) != money(balance.abs())) BasicText(UiSettings.currency + " " + money(balance.abs()), style = label(13, GColors.TextSecondary))
                            }
                        }
                        PlaceNote(t("Added: ", "যোগ: "), customer.geo, customer.createdAt)
                        if (customer.editedAt > 0L) PlaceNote(t("Edited: ", "এডিট: "), customer.editGeo, customer.editedAt)
                        // v0.1.430: group name, supplier mark and the credit limit
                        val lim = customer.limit.toBigDecimalOrNull()?.takeIf { it.signum() > 0 && !customer.isSupplier }
                        if (customer.tag.isNotBlank() || customer.isSupplier || lim != null) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (customer.isSupplier) KhataTagPill(t("Supplier", "সাপ্লায়ার"))
                            if (customer.tag.isNotBlank()) KhataTagPill(customer.tag)
                            if (lim != null) BasicText(t("Limit ", "সীমা ") + UiSettings.currency + " " + money(lim), style = label(12, GColors.TextSecondary))
                        }
                        if (customer.phones.isNotEmpty()) {
                            val context = LocalContext.current
                            Row(Modifier.wheelArea(sideways = true).horizontalScroll(rememberScrollState()).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                customer.phones.forEach { number ->
                                    // v0.1.428 (sample KD-A): light look: no grey box, a small phone sign before the number
                                    Row(
                                        Modifier.clip(RoundedCornerShape(10.dp)).background(if (WhiteLook.on) Color.Transparent else GColors.SurfaceHigh)
                                            .clickable {
                                                try {
                                                    context.startActivity(android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + android.net.Uri.encode(Countries.dialable(number)))))
                                                } catch (ex: Exception) {
                                                    Toast.makeText(context, t("No dialer app found.", "ফোন অ্যাপ পাওয়া যায়নি।"), Toast.LENGTH_SHORT).show()
                                                }
                                            }.padding(horizontal = if (WhiteLook.on) 2.dp else 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (WhiteLook.on) { SvgIcon(KhataPhoneIcon, 15.dp, KL.Soft, 1.8f); Spacer(Modifier.width(6.dp)) }
                                        BasicText(Countries.display(number), style = label(if (WhiteLook.on) 14 else 13, if (number == customer.phones.first() && customer.phones.size > 1) (if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber) else GColors.TextPrimary, FontWeight.Medium))
                                    }
                                }
                            }
                        }
                        if (dueDate > 0L && balance.signum() > 0) {
                            val late = dueDate < startOfToday()
                            BasicText(
                                (if (late) t("Overdue since ", "অতিক্রান্ত, তারিখ ছিল ") else t("Return date: ", "ফেরতের তারিখ: ")) + dateText(dueDate),
                                style = label(13, if (late) GColors.Give else GColors.AmberText, FontWeight.SemiBold),
                            )
                        }
                        // Call, WhatsApp, SMS and reminder text (the phone's own apps do the sending)
                        val firstPhone = customer.phones.firstOrNull()
                        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val noNumber = { Toast.makeText(pageContext, t("Add a phone number first.", "আগে ফোন নম্বর যোগ করুন।"), Toast.LENGTH_SHORT).show() }
                            ActionTile(KhataPhoneIcon, t("Call", "কল"), Modifier.weight(1f)) { if (firstPhone != null) openDial(pageContext, firstPhone) else noNumber() }
                            ActionTile(Icons.Chat, "WhatsApp", Modifier.weight(1f)) { if (firstPhone != null) openWhatsApp(pageContext, firstPhone, "") else noNumber() }
                            ActionTile(Icons.Mail, "SMS", Modifier.weight(1f)) { if (firstPhone != null) openSms(pageContext, firstPhone, "") else noNumber() }
                            if (!customer.isSupplier) ActionTile(KhataBellIcon, t("Remind", "তাগাদা"), Modifier.weight(1f), onClick = onRemind)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.padding(top = 4.dp)) {
                            BasicText(t("Edit", "সম্পাদনা"), modifier = Modifier.clickable(onClick = onEditCustomer), style = label(13, if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber, FontWeight.SemiBold))
                            BasicText(if (customer.isSupplier) t("Delete supplier", "সাপ্লায়ার মুছুন") else t("Delete customer", "কাস্টমার মুছুন"), modifier = Modifier.clickable(onClick = onDeleteCustomer), style = label(13, GColors.Give, FontWeight.SemiBold))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                if (rows.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(top = 32.dp), contentAlignment = Alignment.Center) {
                            BasicText(t("No entries yet. Use the buttons below.", "এখনো কোনো লেনদেন নেই। নিচের বোতাম চাপুন।"), style = label(14))
                        }
                    }
                }
                var lastDay = -1L
                rows.forEach { r ->
                    val day = r.entry.date
                    if (day != lastDay) {
                        lastDay = day
                        item(key = "d$day-${r.entry.id}") {
                            BasicText(dateText(day), style = label(12, GColors.TextSecondary, FontWeight.SemiBold).copy(letterSpacing = 0.5.sp), modifier = Modifier.padding(top = 8.dp, start = 4.dp))
                        }
                    }
                    item(key = r.entry.id) { EntryRow(r, onDetails = { detailFor = r.entry }) { onEdit(r.entry) } }
                }
            }
            }
            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (WhiteLook.on && customer.isSupplier) {
                    // v0.1.430: a supplier: goods taken on credit (the shop owes more) and money paid to them
                    LedgerSoftButton(t("Bought on credit", "বাকিতে নিলাম"), t("আমি নিলাম", ""), listOf("M12 5v14", "M6 13l6 6 6-6"), Color(0xFFFDECEA), Color(0xFFC5221F), Modifier.weight(1f)) { onAdd(false) }
                    LedgerSoftButton(t("Paid", "টাকা দিলাম"), t("আমি দিলাম", ""), listOf("M12 19V5", "M6 11l6-6 6 6"), Color(0xFFE6F4EA), Color(0xFF137333), Modifier.weight(1f)) { onAdd(true) }
                } else if (WhiteLook.on) {
                    // v0.1.428 (sample KD-A): soft red and soft green buttons with an arrow in a white circle
                    LedgerSoftButton(t("Gave credit", "বাকি দিলাম"), t("আমি দিলাম", ""), listOf("M12 19V5", "M6 11l6-6 6 6"), Color(0xFFFDECEA), Color(0xFFC5221F), Modifier.weight(1f)) { onAdd(true) }
                    LedgerSoftButton(t("Got payment", "টাকা পেলাম"), t("আমি পেলাম", ""), listOf("M12 5v14", "M6 13l6 6 6-6"), Color(0xFFE6F4EA), Color(0xFF137333), Modifier.weight(1f)) { onAdd(false) }
                } else {
                BigButton(t("Gave credit", "বাকি দিলাম"), GColors.Give, Modifier.weight(1f)) { onAdd(true) }
                BigButton(t("Got payment", "টাকা পেলাম"), GColors.Receive, Modifier.weight(1f)) { onAdd(false) }
                }
            }
            detailFor?.let { DetailDialog(it) { detailFor = null } }
        }
    }
}

/** Lines of an entry's details: date on top, then "expression = result" as in the history. */
@Composable
private fun DetailLines(detail: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        detail.split('\n').filter { it.isNotBlank() }.forEach { line ->
            val p = line.split('\t')
            if (p.size >= 3) {
                Column {
                    BasicText(p[0], style = label(11))
                    BasicText(p[1], style = label(15, GColors.TextSecondary))
                    BasicText("= " + p[2], style = label(19, GColors.Amber, FontWeight.SemiBold))
                }
            } else BasicText(line, style = label(14, GColors.TextPrimary))
        }
    }
}

@Composable
private fun DetailDialog(entry: KhataEntry, onDismiss: () -> Unit) {
    val noRipple = remember { MutableInteractionSource() }
    BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)).clickable(interactionSource = noRipple, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth().heightIn(max = 560.dp).clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(t("How this amount was made", "এই টাকা কীভাবে হয়েছে"), style = label(17, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(UiSettings.currency + " " + money(entry.amount.toBigDecimalOrNull() ?: BigDecimal.ZERO), style = label(26, if (entry.gave) GColors.Give else GColors.Receive, FontWeight.Bold))
            DetailLines(entry.detail, Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()))
            Box(
                Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) { BasicText(t("Close", "বন্ধ"), style = label(15, GColors.TextPrimary, FontWeight.Medium)) }
        }
    }
}

/** v0.1.428 (sample KD-A): one small white button of the ledger header: icon and word in Mate blue. */
@Composable
private fun LedgerTopButton(text: String, icon: List<String>, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier.height(34.dp).whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).clickable(onClick = onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SvgIcon(icon, 15.dp, WhiteLook.BlueDeep, 1.8f)
        Spacer(Modifier.width(5.dp))
        BasicText(text, maxLines = 1, style = label(13, WhiteLook.BlueDeep, FontWeight.SemiBold))
    }
}

/** v0.1.428 (sample KD-A): a soft coloured ledger button: arrow in a white circle, the name and a small second line. */
@Composable
private fun LedgerSoftButton(text: String, note: String, icon: List<String>, fill: Color, ink: Color, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(60.dp).clip(RoundedCornerShape(18.dp)).background(fill).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { SvgIcon(icon, 17.dp, ink, 2.2f) }
        Spacer(Modifier.width(10.dp))
        Column {
            BasicText(text, maxLines = 1, style = label(16, ink, FontWeight.Bold))
            if (note.isNotEmpty()) BasicText(note, maxLines = 1, style = label(11, ink.copy(alpha = 0.85f), FontWeight.Medium))
        }
    }
}

@Composable
private fun BigButton(text: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(58.dp).clip(RoundedCornerShape(18.dp)).background(color).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { BasicText(text, style = label(16, GColors.Ink, FontWeight.Bold)) }
}

@Composable
private fun EntryRow(r: LedgerRow, onDetails: () -> Unit, onClick: () -> Unit) {
    val e = r.entry
    val color = if (e.gave) GColors.Give else GColors.Receive
    val title = buildString {
        if (e.item.isNotBlank()) {
            append(e.item)
            if (e.qty.isNotBlank()) append(" ").append(e.qty)
            if (e.rate.isNotBlank()) append(" × ").append(UiSettings.currency).append(e.rate)
        }
        if (isEmpty()) append(if (e.gave) t("Credit given", "বাকি দেওয়া") else t("Payment received", "টাকা পাওয়া"))
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(GColors.Surface).clickable(onClick = onClick).padding(end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.padding(vertical = 14.dp).size(width = 4.dp, height = 44.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Column(Modifier.weight(1f).padding(start = 14.dp, top = 12.dp, bottom = 12.dp)) {
            BasicText(title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = label(15, GColors.TextPrimary, FontWeight.SemiBold))
            if (e.note.isNotBlank()) BasicText(e.note, maxLines = 2, overflow = TextOverflow.Ellipsis, style = label(12))
            if (e.dueDate > 0L) BasicText(t("Return: ", "ফেরত: ") + dateText(e.dueDate), style = label(12, GColors.AmberText))
            if (e.receipt.isNotEmpty() || e.history.isNotBlank()) {
                BasicText(
                    listOfNotNull(if (e.receipt.isNotEmpty()) t("Receipt attached", "রসিদ আছে") else null, if (e.history.isNotBlank()) t("Edited", "এডিট হয়েছে") else null).joinToString(" · "),
                    style = label(11),
                )
            }
            if (e.detail.isNotBlank()) {
                // Tap to see how the amount was made, as it was in the history
                BasicText(
                    t("Details ›", "বিস্তারিত ›"),
                    modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onDetails).padding(vertical = 2.dp, horizontal = 2.dp),
                    style = label(12, GColors.Amber, FontWeight.SemiBold),
                )
            }
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 10.dp)) {
            BasicText((if (e.gave) "+ " else "− ") + UiSettings.currency + " " + money(e.amount.toBigDecimalOrNull() ?: BigDecimal.ZERO), style = label(16, color, FontWeight.Bold))
            BasicText(t("Balance ", "ব্যালেন্স ") + money(r.balance), style = label(11))
        }
    }
}

// ---- Entry sheet ----

@Composable
private fun EntrySheet(
    draft: EntryDraft, customerName: String,
    supplier: Boolean = false, limit: BigDecimal? = null, balanceBefore: BigDecimal = BigDecimal.ZERO,
    onSave: (KhataEntry) -> Unit, onDelete: (String) -> Unit, onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val noRipple = remember { MutableInteractionSource() }
    val old = draft.entry
    var gave by remember { mutableStateOf(draft.gave) }
    var item by remember { mutableStateOf(old?.item.orEmpty()) }
    var qty by remember { mutableStateOf(old?.qty.orEmpty()) }
    var rate by remember { mutableStateOf(old?.rate.orEmpty()) }
    var amount by remember { mutableStateOf(old?.amount ?: draft.amount) }
    var amountTouched by remember { mutableStateOf(old != null || draft.amount.isNotEmpty()) }
    var note by remember { mutableStateOf(old?.note ?: draft.note) }
    var date by remember { mutableStateOf(old?.date ?: startOfToday()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var dueDate by remember { mutableStateOf(old?.dueDate ?: 0L) }
    var receipt by remember { mutableStateOf(old?.receipt.orEmpty()) }
    var historyOpen by remember { mutableStateOf(false) }
    // v0.1.430: instalment parts of this entry (0 = none) and an entry waiting while the credit limit warning is open
    var parts by remember { mutableStateOf(old?.parts ?: 0) }
    var overLimit by remember { mutableStateOf<KhataEntry?>(null) }
    // Goods side: credit given to a customer, or goods bought on credit from a supplier
    val goods = if (supplier) !gave else gave
    val red = goods

    fun autoAmount() {
        if (amountTouched) return
        val q = qty.toBigDecimalOrNull(); val r = rate.toBigDecimalOrNull()
        if (q != null && r != null) amount = (q * r).stripTrailingZeros().toPlainString()
    }

    BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f))
            .clickable(interactionSource = noRipple, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().mouseRoom().heightIn(max = 640.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(GColors.Background)
                .clickable(interactionSource = noRipple, indication = null, onClick = {})
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(if (old == null) t("New entry", "নতুন লেনদেন") else t("Edit entry", "লেনদেন সম্পাদনা"), modifier = Modifier.weight(1f), style = label(19, GColors.TextPrimary, FontWeight.Bold))
                BasicText(customerName, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(13))
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (supplier) {
                    KindTab(t("Bought on credit", "বাকিতে নিলাম"), !gave, GColors.Give, Modifier.weight(1f)) { gave = false }
                    KindTab(t("Paid", "টাকা দিলাম"), gave, GColors.Receive, Modifier.weight(1f)) { gave = true }
                } else {
                    KindTab(t("Gave credit", "বাকি দিলাম"), gave, GColors.Give, Modifier.weight(1f)) { gave = true }
                    KindTab(t("Got payment", "টাকা পেলাম"), !gave, GColors.Receive, Modifier.weight(1f)) { gave = false }
                }
            }
            if (goods) {
                KhataField(t("Product", "পণ্যের নাম"), item, { item = it }, demo = t("Rice", "চাল"))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KhataField(t("Quantity", "পরিমাণ"), qty, { qty = it; autoAmount() }, Modifier.weight(1f), demo = "5")
                    KhataField(t("Rate (per unit)", "দর (প্রতি একক)"), rate, { rate = cleanNumber(it); autoAmount() }, Modifier.weight(1f), KeyboardType.Decimal, demo = "70")
                }
            }
            KhataField(
                t("Amount (${UiSettings.currency})", "মোট টাকা (${UiSettings.currency})"), amount, { amount = cleanNumber(it); amountTouched = true },
                keyboard = KeyboardType.Decimal, big = true, demo = if (goods) "350" else "500",
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BasicText(t("Date", "তারিখ"), style = label(12, GColors.TextSecondary, FontWeight.Medium))
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface)
                            .clickable {
                                val cal = Calendar.getInstance().apply { timeInMillis = date }
                                DatePickerDialog(context, dateBoxTheme, { _, y, m, d ->
                                    date = Calendar.getInstance().apply {
                                        set(y, m, d, 0, 0, 0); set(Calendar.MILLISECOND, 0)
                                    }.timeInMillis
                                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                            }.padding(14.dp),
                    ) { BasicText(dateText(date), style = label(15, GColors.TextPrimary)) }
                }
            }
            DueDateRow(dueDate) { dueDate = it }
            if (goods) InstalmentBox(amount) { text, first, n ->
                note = (if (note.isBlank()) text else note.trim() + " · " + text).take(300)
                dueDate = first
                parts = n
            }
            if (goods && parts > 1) BasicText(t("Instalments: $parts parts (progress shows on the list)", "কিস্তি: $parts ভাগ (অগ্রগতি তালিকায় দেখাবে)"), style = label(12, GColors.TextSecondary))
            KhataField(t("Who took it / note", "কে নিয়েছে / নোট"), note, { note = it.take(300) }, singleLine = false, demo = t("His son took it", "ছেলে এসে নিয়ে গেছে"))
            ReceiptField(receipt) { receipt = it }
            // How the amount was made (copied from the history), shown exactly as it was there
            val detail = old?.detail ?: draft.detail
            if (detail.isNotBlank()) {
                BasicText(t("Details from history", "হিস্টোরির বিস্তারিত"), style = label(12, GColors.TextSecondary, FontWeight.Medium))
                DetailLines(detail, Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).padding(12.dp))
            }
            val canSave = (amount.toBigDecimalOrNull() ?: BigDecimal.ZERO).signum() > 0
            Box(
                Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(18.dp))
                    .background(if (red) GColors.Give else GColors.Receive).clickable {
                        if (!canSave) {
                            Toast.makeText(context, t("Enter an amount.", "টাকার পরিমাণ লিখুন।"), Toast.LENGTH_SHORT).show()
                        } else {
                            val now = System.currentTimeMillis()
                            val e = KhataEntry(
                                id = old?.id ?: UUID.randomUUID().toString(), customerId = draft.customerId, gave = gave,
                                amount = amount.trimEnd('.'), item = if (goods) item.trim() else "", qty = if (goods) qty.trim() else "",
                                rate = if (goods) rate.trim() else "", note = note.trim(), date = date, createdAt = old?.createdAt ?: now,
                                detail = old?.detail ?: draft.detail,
                                dueDate = dueDate, receipt = receipt, history = old?.history.orEmpty(),
                                parts = if (goods) parts else 0,
                            )
                            // v0.1.430: credit over the customer's limit asks first
                            if (limit != null && gave && balanceBefore + e.signed > limit) overLimit = e else onSave(e)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    when {
                        supplier && !gave -> t("Save purchase", "বাকিতে নেওয়া লিখে রাখুন")
                        supplier -> t("Save payment", "দেওয়া লিখে রাখুন")
                        gave -> t("Save credit", "বাকি লিখে রাখুন")
                        else -> t("Save payment", "জমা লিখে রাখুন")
                    },
                    style = label(16, GColors.Ink, FontWeight.Bold),
                )
            }
            if (old != null) {
                BasicText(
                    t("Delete this entry", "এই লেনদেন মুছুন"),
                    modifier = Modifier.fillMaxWidth().clickable { confirmDelete = true }.padding(8.dp),
                    style = label(14, GColors.Give, FontWeight.SemiBold).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                )
            }
            if (old != null && old.history.isNotBlank()) {
                SmallPill(t("Edit history (${KhataInsights.historyRows(old.history).size})", "এডিটের ইতিহাস (${KhataInsights.historyRows(old.history).size})")) { historyOpen = true }
            }
            if (old != null) {
                // Where and when this entry was added and last edited
                PlaceNote(t("Added: ", "যোগ: "), old.geo, old.createdAt)
                if (old.editedAt > 0L) PlaceNote(t("Edited: ", "এডিট: "), old.editGeo, old.editedAt)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    if (historyOpen && old != null) HistoryDialog(old) { historyOpen = false }
    overLimit?.let { e ->
        val lim = limit ?: BigDecimal.ZERO
        ConfirmDialog(
            title = t("Over the credit limit", "বাকির সীমা পার হবে"),
            message = t(
                "With this the balance becomes ${UiSettings.currency} ${money(balanceBefore + e.signed)}; the limit is ${UiSettings.currency} ${money(lim)}.",
                "এটা দিলে মোট বাকি হবে ${UiSettings.currency} ${money(balanceBefore + e.signed)}; সীমা ${UiSettings.currency} ${money(lim)}।",
            ),
            confirmLabel = t("Give anyway", "তবুও দিন"),
            onConfirm = { overLimit = null; onSave(e) },
            onDismiss = { overLimit = null },
        )
    }
    if (confirmDelete && old != null) {
        ConfirmDialog(
            title = t("Delete this entry?", "এই লেনদেন মুছবেন?"),
            message = t("The balance will be recalculated.", "ব্যালেন্স আবার হিসাব হবে।"),
            confirmLabel = t("Delete", "মুছুন"), danger = true,
            onConfirm = { confirmDelete = false; onDelete(old.id) },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun KindTab(text: String, selected: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(44.dp).clip(RoundedCornerShape(11.dp)).background(if (selected) color else Color.Transparent).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { BasicText(text, style = label(14, if (selected) GColors.Ink else GColors.TextSecondary, FontWeight.Bold)) }
}

// ---- Customer avatar and dialog ----

/** Round photo of the customer, or the first letter when there is no photo. */
@Composable
private fun KhataAvatar(c: KhataCustomer, size: Int) {
    val bitmap = remember(c.photo) { if (c.photo.isEmpty()) null else PhotoUtil.decode(c.photo) }
    // v0.1.419 (sample K1): light look: the initials in a soft circle of a colour picked from the name
    val tint = khataTint(c.name)
    Box(Modifier.size(size.dp).clip(CircleShape).background(if (WhiteLook.on) tint.copy(alpha = 0.12f) else GColors.SurfaceHigh), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(bitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else if (WhiteLook.on) {
            BasicText(khataInitials(c.name), style = label((size * 0.34f).toInt(), tint, FontWeight.Bold))
        } else {
            BasicText(c.name.take(1).uppercase(), style = label((size * 0.4f).toInt(), GColors.Amber, FontWeight.Bold))
        }
    }
}

@Composable
private fun CustomerDialog(initial: KhataCustomer?, startKind: Int = 0, tags: List<String> = emptyList(), onSave: (CustomerForm) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val noRipple = remember { MutableInteractionSource() }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    // v0.1.430: customer or supplier, credit limit and group name
    var kind by remember { mutableStateOf(startKind) }
    var limit by remember { mutableStateOf(initial?.limit.orEmpty()) }
    var tag by remember { mutableStateOf(initial?.tag.orEmpty()) }
    val phones = remember {
        mutableStateListOf<PhoneRow>().apply {
            val stored = initial?.phones.orEmpty()
            if (stored.isEmpty()) add(PhoneRow(UiSettings.country, ""))
            else stored.forEach { s ->
                val parsed = Countries.parse(s)
                add(if (parsed != null) PhoneRow(parsed.first, parsed.second) else PhoneRow(UiSettings.country, s.filter { it.isDigit() }))
            }
        }
    }
    var pickerFor by remember { mutableStateOf(-1) }
    // The system contact picker returns only the contact the user taps, so no contacts permission is needed.
    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        try {
            context.contentResolver.query(
                uri, arrayOf(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER, android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME),
                null, null, null,
            )?.use { c ->
                if (c.moveToFirst()) {
                    val raw = c.getString(0).orEmpty().filter { it.isDigit() || it == '+' }
                    val row = when {
                        raw.startsWith("+") -> Countries.parse(raw)?.let { PhoneRow(it.first, it.second) }
                        raw.startsWith("00") -> Countries.parse("+" + raw.drop(2))?.let { PhoneRow(it.first, it.second) }
                        else -> null
                    } ?: PhoneRow(UiSettings.country, raw.filter { it.isDigit() })
                    if (phones.size == 1 && phones[0].national.isEmpty()) phones[0] = row else phones.add(row)
                    if (name.isBlank()) name = c.getString(1).orEmpty().take(100)
                }
            }
        } catch (ex: Exception) {
            Toast.makeText(context, t("Could not read the contact.", "কন্টাক্ট পড়া যায়নি।"), Toast.LENGTH_SHORT).show()
        }
    }
    var photo by remember { mutableStateOf(initial?.photo.orEmpty()) }
    val preview = KhataCustomer("", name, "", 0L, photo)

    BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().imePadding().background(Color.Black.copy(alpha = 0.62f))
            .clickable(interactionSource = noRipple, indication = null, onClick = onDismiss).mouseRoom(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth().heightIn(max = 600.dp).clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {})
                .verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(
                when {
                    initial == null && kind == 1 -> t("New supplier", "নতুন সাপ্লায়ার")
                    initial == null -> t("New customer", "নতুন কাস্টমার")
                    kind == 1 -> t("Edit supplier", "সাপ্লায়ার সম্পাদনা")
                    else -> t("Edit customer", "কাস্টমার সম্পাদনা")
                },
                style = label(19, GColors.TextPrimary, FontWeight.SemiBold),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KChip(t("Customer", "কাস্টমার"), kind == 0, { kind = 0 })
                KChip(t("Supplier", "সাপ্লায়ার"), kind == 1, { kind = 1 })
            }
            // Photo: take one with the camera or pick one from the gallery
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                KhataAvatar(preview, 72)
                // The same take / choose / edit / remove buttons as the account photo
                PhotoActions(photo) { photo = it }
            }
            KhataField(t("Name", "নাম"), name, { name = it.take(100) }, onSurface = true, demo = t("Rahim Uddin", "রহিম উদ্দিন"))
            KhataField(t("Area or group (optional)", "এলাকা বা দল (ঐচ্ছিক)"), tag, { tag = it.take(40) }, onSurface = true, demo = t("North side", "উত্তরপাড়া"))
            val hints = tags.filter { it != tag.trim() && (tag.isBlank() || it.contains(tag.trim(), true)) }.take(8)
            if (hints.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                hints.forEach { h -> KChip(h, false, { tag = h }) }
            }
            if (kind == 0) KhataField(
                t("Credit limit (optional)", "বাকির সীমা (ঐচ্ছিক)") + " " + UiSettings.currency, limit,
                { limit = cleanNumber(it).take(15) }, onSurface = true, keyboard = KeyboardType.Decimal, demo = "5000",
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("Mobile numbers (optional)", "মোবাইল নম্বর (ঐচ্ছিক)"), modifier = Modifier.weight(1f), style = label(12, GColors.TextSecondary, FontWeight.Medium))
                SmallPill(t("From contacts", "কন্টাক্ট থেকে")) {
                    try {
                        contactPicker.launch(android.content.Intent(android.content.Intent.ACTION_PICK, android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
                    } catch (ex: Exception) {
                        Toast.makeText(context, t("No contacts app found.", "কন্টাক্ট অ্যাপ পাওয়া যায়নি।"), Toast.LENGTH_SHORT).show()
                    }
                }
            }
            phones.forEachIndexed { index, row ->
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Country code: starts with the country found by GPS; tap to change
                        Row(
                            Modifier.height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.Surface).clickable { pickerFor = index }.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            BasicText(Country(row.region, "", "").flag + " +" + Countries.dialOf(row.region), maxLines = 1, style = label(14, GColors.TextPrimary, FontWeight.Medium))
                            SvgIcon(Icons.ChevronDown, 14.dp, GColors.TextSecondary, 2.2f)
                        }
                        KhataInput(
                            value = row.national, onChange = { v -> row.national = v.filter { c -> c.isDigit() || c == ' ' || c == '-' }.take(18) },
                            hint = "1700 000000".takeIf { row.region == "BD" } ?: t("Number", "নম্বর"), modifier = Modifier.weight(1f), sample = row.region == "BD", tag = false,
                            keyboard = KeyboardType.Phone, background = GColors.Surface,
                        )
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).clickable { if (phones.size > 1) phones.removeAt(index) else row.national = "" },
                            contentAlignment = Alignment.Center,
                        ) { SvgIcon(Icons.Close, 16.dp, GColors.TextSecondary, 2.2f) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (index == 0) {
                            Box(Modifier.clip(RoundedCornerShape(10.dp)).background(AccentFill).padding(horizontal = 12.dp, vertical = 7.dp)) {
                                BasicText(t("★ Default", "★ ডিফল্ট"), style = label(12, AccentInk, FontWeight.Bold))
                            }
                        } else {
                            Box(
                                Modifier.clip(RoundedCornerShape(10.dp)).background(GColors.Surface).clickable { phones.add(0, phones.removeAt(index)) }.padding(horizontal = 12.dp, vertical = 7.dp),
                            ) { BasicText(t("Make default", "ডিফল্ট করুন"), style = label(12, GColors.TextPrimary, FontWeight.Medium)) }
                        }
                        Spacer(Modifier.weight(1f))
                        // Move this number up or down in the list
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(GColors.Surface).clickable(enabled = index > 0) { phones.add(index - 1, phones.removeAt(index)) },
                            contentAlignment = Alignment.Center,
                        ) { SvgIcon(Icons.ChevronDown, 16.dp, if (index > 0) GColors.TextPrimary else GColors.SurfaceHigh, 2.4f, Modifier.rotate(180f)) }
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(GColors.Surface).clickable(enabled = index < phones.lastIndex) { phones.add(index + 1, phones.removeAt(index)) },
                            contentAlignment = Alignment.Center,
                        ) { SvgIcon(Icons.ChevronDown, 16.dp, if (index < phones.lastIndex) GColors.TextPrimary else GColors.SurfaceHigh, 2.4f) }
                    }
                }
            }
            BasicText(
                t("+ Add another number", "+ আরেকটি নম্বর যোগ করুন"),
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { if (phones.size < 20) phones.add(PhoneRow(phones.lastOrNull()?.region ?: UiSettings.country, "")) }.padding(vertical = 6.dp, horizontal = 2.dp),
                style = label(14, GColors.Amber, FontWeight.SemiBold),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { BasicText(t("Cancel", "বাতিল"), style = label(15, GColors.TextPrimary, FontWeight.Medium)) }
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(AccentFill).clickable {
                        if (name.isBlank()) Toast.makeText(context, t("Enter a name.", "নাম লিখুন।"), Toast.LENGTH_SHORT).show()
                        else onSave(
                            CustomerForm(
                                name.trim(), phones.map { Countries.build(it.region, it.national) }.filter { it.isNotEmpty() }.joinToString("\n").take(300), photo,
                                kind, if (kind == 0) limit.trimEnd('.') else "", tag.trim(),
                            ),
                        )
                    },
                    contentAlignment = Alignment.Center,
                ) { BasicText(t("Save", "সেভ"), style = label(15, AccentInk, FontWeight.SemiBold)) }
            }
        }
        if (pickerFor >= 0) {
            CountryPicker(
                onPick = { c -> if (pickerFor in phones.indices) phones[pickerFor].region = c.region; pickerFor = -1 },
                onDismiss = { pickerFor = -1 },
            )
        }
    }
}


/** Editable phone number row: country plus the digits typed after the country code. */
private class PhoneRow(region: String, national: String) {
    var region by mutableStateOf(region)
    var national by mutableStateOf(national)
}

/** Searchable list of countries with flag and dial code. */
@Composable
private fun CountryPicker(onPick: (Country) -> Unit, onDismiss: () -> Unit) {
    val noRipple = remember { MutableInteractionSource() }
    val display = if (UiSettings.bangla) Locale("bn") else Locale.ENGLISH
    val all = remember(display) { Countries.all(display) }
    var query by remember { mutableStateOf("") }
    val shown = remember(query, all) {
        if (query.isBlank()) all else all.filter { it.name.contains(query.trim(), true) || it.dial.startsWith(query.trim().removePrefix("+")) || it.region.equals(query.trim(), true) }
    }
    BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)).clickable(interactionSource = noRipple, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(20.dp).fillMaxWidth().heightIn(max = 560.dp).clip(RoundedCornerShape(22.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BasicText(t("Country code", "দেশের কোড"), style = label(17, GColors.TextPrimary, FontWeight.SemiBold))
            KhataInput(query, { query = it.take(30) }, t("Search country or code", "দেশ বা কোড খুঁজুন"), Modifier.fillMaxWidth(), background = GColors.SurfaceHigh)
            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                items(shown, key = { it.region }) { c ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onPick(c) }.padding(horizontal = 6.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BasicText(c.flag, style = label(20))
                        BasicText(c.name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), style = label(15, GColors.TextPrimary, FontWeight.Medium))
                        BasicText("+" + c.dial, style = label(14, GColors.TextSecondary))
                    }
                }
            }
        }
    }
}

@Composable
internal fun SmallPill(text: String, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(10.dp)).background(GColors.SurfaceHigh).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp)) {
        BasicText(text, style = label(13, GColors.TextPrimary, FontWeight.Medium))
    }
}

// ---- Inputs ----

@Composable
internal fun KhataField(
    title: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text, singleLine: Boolean = true, big: Boolean = false, onSurface: Boolean = false, demo: String = "",
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText(title, style = label(12, GColors.TextSecondary, FontWeight.Medium))
        KhataInput(value, onChange, demo, Modifier.fillMaxWidth(), keyboard, singleLine, big, if (onSurface) GColors.SurfaceHigh else GColors.Surface, highlight = big, sample = demo.isNotEmpty())
    }
}

@Composable
internal fun KhataInput(
    value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text, singleLine: Boolean = true, big: Boolean = false,
    background: Color = GColors.Surface, highlight: Boolean = false, sample: Boolean = false, tag: Boolean = true,
) {
    // v0.1.333: a number box takes its digits from the tools' keypad, the phone keyboard stays shut
    val pad = rememberNumberPad()
    val padOn = isNumberKeyboard(keyboard)
    NumberPadHost(pad, padOn, value, onChange, allowDot = keyboard == KeyboardType.Decimal)
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = singleLine, readOnly = padOn,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        textStyle = TextStyle(color = if (big) GColors.Amber else GColors.TextPrimary, fontSize = if (big) 24.sp else 15.sp, fontWeight = if (big) FontWeight.Bold else FontWeight.Normal, fontFamily = InterFamily),
        cursorBrush = SolidColor(GColors.Amber),
        modifier = modifier.numberPadFocus(pad, padOn).clip(RoundedCornerShape(14.dp)).background(background)
            .chosen(highlight),
        decorationBox = { inner ->
            // v0.1.396: the inner space is part of the field, so a tap anywhere on the box opens it
            Box(Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
                // v0.1.454: [sample] marks the hint as a sample value: faint, with the word Demo at the end of the box ([tag] false where the box is narrow)
                if (value.isEmpty() && hint.isNotEmpty()) {
                    if (sample) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(hint, modifier = Modifier.weight(1f).faint(true), maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(if (big) 24 else 15, if (big) GColors.Amber else GColors.TextPrimary, if (big) FontWeight.Bold else FontWeight.Normal))
                        if (tag) DemoTag()
                    } else BasicText(hint, style = label(15, GColors.TextSecondary))
                }
                inner()
            }
        },
    )
}


// ---- v0.1.377: Khata home page in the simple light look (samples E60-E63) ----
// Like Google Drive: no bright white cards, the blocks are a shade lighter than the page and stand 2 dp apart; thin words,
// one row of filters with the sort menu at its end, no bin on each row (long press marks, the three-dot menu holds the rest).

private object KL {
    val Block = Color(0xFFF8F8FA)
    val Gap = Color(0xFFF3F3F5)
    val Search = Color(0xFFE9E9EC)
    val Ink = Color(0xFF1F1F1F)
    val Soft = Color(0xFF5F6368)
    val Mute = Color(0xFF9AA0AA)
    val Get = Color(0xFF188038)
    // v0.1.395 (sample E129): "You will give" in the blue of New customer, not red
    val Give = Color(0xFF2F6FDB)
    val Blue = Color(0xFF2F6FDB)
    val BlueLine = Color(0xFF4D8DF7)
    val BlueSoft = Color(0xFFE8EFFD)
    val FabFill = Color(0xFFFCE6C2)
    val FabInk = Color(0xFF8A5200)
}

/**
 * v0.1.419 (sample K1): ten demo customers, shown only while the khata has no customer of its own. They are never saved
 * or uploaded; they go away for good when the first real customer is added (the flag is kept on the phone).
 */
private fun khataDemo(): List<KhataStat> {
    val day = 86_400_000L
    val today = KhataInsights.dayStart(System.currentTimeMillis())
    // name, phone, balance (+ the customer owes, - the shop owes), days since the last entry
    val rows = listOf(
        Triple(t("Rahim Uddin", "রহিম উদ্দিন"), "01711-234567", 1250 to 0),
        Triple(t("Karim Store", "করিম স্টোর"), "01819-552210", 3400 to 1),
        Triple(t("Nasrin Akter", "নাসরিন আক্তার"), "01912-778899", -600 to 2),
        Triple(t("Jamal Hossain", "জামাল হোসেন"), "01556-120034", 2150 to 3),
        Triple(t("Shapla Begum", "শাপলা বেগম"), "01633-901122", -450 to 4),
        Triple(t("Babul Mia", "বাবুল মিয়া"), "01744-667788", 980 to 5),
        Triple(t("Mitu Enterprise", "মিতু এন্টারপ্রাইজ"), "01866-445566", 5200 to 7),
        Triple(t("Sohel Rana", "সোহেল রানা"), "01977-332211", -1500 to 8),
        Triple(t("Ruma Khatun", "রুমা খাতুন"), "01522-998877", 320 to 10),
        Triple(t("Anwar Traders", "আনোয়ার ট্রেডার্স"), "01688-110022", 0 to 13),
    )
    return rows.mapIndexed { i, (name, phone, money) ->
        val at = today - money.second * day
        KhataStat(KhataCustomer(KHATA_DEMO_PREFIX + i, name, phone, at), BigDecimal(money.first), at, if (money.first > 0) at else 0L, 0L)
    }
}

private const val KHATA_DEMO_PREFIX = "demo_"

/** v0.1.419: the colour of a customer's initials circle, picked from the name so it stays the same. */
private val KhataTints = listOf(
    Color(0xFF2F6FDB), Color(0xFF1E8E3E), Color(0xFFB86200), Color(0xFF7B3FBF), Color(0xFFD93025),
    Color(0xFF16A3A3), Color(0xFFC040C0), Color(0xFFE8641B),
)

private fun khataTint(name: String): Color = KhataTints[Math.floorMod(name.hashCode(), KhataTints.size)]

/** The initials of a name: the first letters of its first two words. */
private fun khataInitials(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2).joinToString("") { it.take(1).uppercase() }.ifEmpty { "?" }

/** A numbered section head of the light khata page: the number in blue, the title and a grey note. */
@Composable
private fun KhataSectionHead(num: String, title: String, note: String) {
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(sectionNumberShown(num), modifier = Modifier.width(34.dp), style = label(20, WhiteLook.BlueDeep, FontWeight.Bold))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(title, maxLines = 1, style = label(17, KL.Ink, FontWeight.SemiBold))
            BasicText(note, maxLines = 2, style = label(12, KL.Soft))
        }
    }
}

/** A white pill of the light khata page (Mark, Report, Deleted). */
@Composable
private fun KhataWhitePill(text: String, icon: List<String>, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(40.dp).whiteLift(RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(Color(0xFFFFFFFE)).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        SvgIcon(icon, 16.dp, WhiteLook.BlueDeep, 1.9f)
        Spacer(Modifier.width(6.dp))
        BasicText(text, maxLines = 1, style = label(13, KL.Ink, FontWeight.SemiBold))
    }
}

@Composable
private fun HomePageLight(
    summaries: List<KhataStat>, pending: KhataPrefill?,
    onBack: () -> Unit, onOpen: (String) -> Unit, onNew: (Int) -> Unit, onBin: () -> Unit,
    onDeleteMany: (List<KhataCustomer>) -> Unit, onReportMany: (List<KhataCustomer>, Boolean) -> Unit, onReports: () -> Unit,
    onShop: () -> Unit, shopName: String,
) {
    val context = LocalContext.current
    var selectMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    fun endSelect() { selectMode = false; selected = emptySet() }
    androidx.activity.compose.BackHandler(enabled = selectMode) { endSelect() }
    var query by remember { mutableStateOf("") }
    var helpOpen by remember { mutableStateOf(false) }
    var howOpen by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    var sortOpen by remember { mutableStateOf(false) }
    // v0.1.419 (sample K1): the demo customers stay until the first real customer is added, then never come back
    val prefs = remember { context.getSharedPreferences("onemate_khata_ui", android.content.Context.MODE_PRIVATE) }
    var demoGone by remember { mutableStateOf(prefs.getBoolean("demoGone", false)) }
    LaunchedEffect(summaries.isNotEmpty()) {
        if (summaries.isNotEmpty() && !demoGone) { demoGone = true; prefs.edit().putBoolean("demoGone", true).apply() }
    }
    val demo = summaries.isEmpty() && !demoGone
    val everyone = if (demo) remember { khataDemo() } else summaries
    // v0.1.430 (sample CS-1): customers or suppliers, picked with the switch beside the khata name; then a group chip
    var kindTab by remember { mutableStateOf(prefs.getInt("kindTab", 0)) }
    var tagSel by remember { mutableStateOf<String?>(null) }
    val ofKind = everyone.filter { it.customer.kind == kindTab }
    val tagsHere = ofKind.map { it.customer.tag }.filter { it.isNotBlank() }.groupingBy { it }.eachCount().toSortedMap()
    // A chosen group that no longer has anyone counts as no choice
    val tagNow = tagSel?.takeIf { tagsHere.containsKey(it) }
    val list = if (tagNow == null) ofKind else ofKind.filter { it.customer.tag == tagNow }
    val signedIn = (context.applicationContext as com.lantechbd.onemate.OneMateApp).auth.user.collectAsState().value != null
    val demoTap = { InstantToast.show(context, t("A demo customer. Tap “New customer” to start your own khata; the demos then go away.", "এটি ডেমো কাস্টমার। নিজের খাতা শুরু করতে “নতুন কাস্টমার” চাপুন; তখন ডেমোগুলো চলে যাবে।")) }
    val receive = list.filter { it.balance.signum() > 0 }.fold(BigDecimal.ZERO) { a, s -> a + s.balance }
    val give = list.filter { it.balance.signum() < 0 }.fold(BigDecimal.ZERO) { a, s -> a + s.balance.abs() }
    val today = remember { startOfToday() }
    var tab by remember { mutableStateOf(KhataTab.ALL) }
    var sortBy by remember { mutableStateOf(KhataSort.MOST_DUE) }
    var dueOnly by remember { mutableStateOf(false) }
    val shown = KhataInsights.sort(KhataInsights.filter(list, tab, query, dueOnly, today), sortBy)
    val sortNames = listOf(
        KhataSort.MOST_DUE to t("Most due", "বেশি বাকি আগে"),
        KhataSort.OLDEST_DUE to t("Oldest due", "পুরনো বাকি আগে"),
        KhataSort.NAME to t("Name (A–Z)", "নাম (ক–হ)"),
        KhataSort.RECENT to t("Recent", "সাম্প্রতিক লেনদেন"),
    )
    // The language chosen with the globe belongs to this page only, as on the tool pages
    DisposableEffect(Unit) { onDispose { UiSettings.pageLang = null } }

    // v0.1.394 (sample E124): a visible Mark button; mark mode shows the count, a hint line, a close mark and Mark all
    val allIds = shown.map { it.customer.id }.toSet()
    val allMarked = allIds.isNotEmpty() && selected.containsAll(allIds)
    val card = RoundedCornerShape(22.dp)
    // v0.1.424 (sample K8): the Khata title row is gone; it comes back only in mark mode (count, Mark all, close)
    Page(
        title = if (selectMode) t("${selected.size} marked", "${selected.size}টি মার্ক") else t("Khata", "খাতা"),
        showHead = selectMode,
        onBack = if (selectMode) ({ endSelect() }) else onBack, plain = true,
        subtitle = if (selectMode) t("Tap a customer to mark or unmark", "মার্ক বা আনমার্ক করতে কাস্টমারে চাপুন") else null,
        close = selectMode,
        action = {
            if (selectMode) {
                KhataPill(
                    if (allMarked) t("Unmark all", "সব আনমার্ক") else t("Mark all", "সব মার্ক"),
                    listOf("M3 12l4 4 8-8", "M11 16l8-8"),
                ) { selected = if (allMarked) selected - allIds else selected + allIds }
            } else {
                // v0.1.419 (sample K1): one white box of icons with thin lines between them, as on the tool pages
                val cut = Color(0xFFC9CDD3)
                Row(Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFFFFFFFE)).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    RefNoteIcon(tint = WarnInk, cell = true)
                    Box(Modifier.width(1.dp).height(18.dp).background(cut))
                    Box(Modifier.size(width = 36.dp, height = 36.dp).clickable(onClick = onReports), contentAlignment = Alignment.Center) {
                        SvgIcon(KhataChartIcon, 19.dp, WhiteLook.BlueDeep, 1.8f)
                    }
                    Box(Modifier.width(1.dp).height(18.dp).background(cut))
                    Box(Modifier.size(width = 32.dp, height = 36.dp).clickable { helpOpen = !helpOpen }, contentAlignment = Alignment.Center) {
                        BasicText("?", style = label(17, KL.Ink, FontWeight.Bold))
                    }
                    Box(Modifier.width(1.dp).height(18.dp).background(cut))
                    // v0.1.454: the language button in place of the globe
                    LangButton()
                    Box(Modifier.width(1.dp).height(18.dp).background(cut))
                    Box(
                        Modifier.size(width = 32.dp, height = 36.dp).clickable {
                            if (!MouseUi.on) UiSettings.noteMouseOpened(context)
                            MouseUi.on = !MouseUi.on
                        },
                        contentAlignment = Alignment.Center,
                    ) { MouseGlyph(19.dp, if (MouseUi.on) WhiteLook.BlueDeep else KL.Ink, 1.8f) }
                    Box(Modifier.width(1.dp).height(18.dp).background(cut))
                    Box(Modifier.size(width = 30.dp, height = 36.dp).clickable { moreOpen = true }, contentAlignment = Alignment.Center) {
                        SvgIcon(listOf("M12 5.2v0.1", "M12 12v0.1", "M12 18.8v0.1"), 19.dp, KL.Ink, 3.2f)
                    }
                }
            }
            if (howOpen) HowListDialog(howFor("khata")) { howOpen = false }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            PullToRefresh(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 4.dp, bottom = 96.dp)) {
                    if (helpOpen) item {
                        Box(Modifier.fillMaxWidth().whiteBox(RoundedCornerShape(16.dp)).clickable { helpOpen = false }.padding(12.dp)) {
                            BasicText(toolHelp("khata"), style = label(14, KL.Ink))
                        }
                    }
                    if (pending != null) item {
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(WhiteLook.EqSoft).padding(14.dp)) {
                            BasicText(
                                t("Choose a customer to add ${UiSettings.currency} ${pending.amount.ifEmpty { "…" }} to the khata", "${UiSettings.currency} ${pending.amount.ifEmpty { "…" }} খাতায় যোগ করতে একজন কাস্টমার বাছুন"),
                                style = label(14, WhiteLook.BlueDeep, FontWeight.Medium),
                            )
                        }
                    }
                    // v0.1.424 (sample K9-C): search with Report, Mark and Deleted inside it; the totals stand in the filter chips
                    item {
                        Column(Modifier.fillMaxWidth()) {
                            // v0.1.430 (sample CS-1): the khata (shop) name, a cloud mark when it is kept in the account, and the customer / supplier switch
                            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                val pill = RoundedCornerShape(12.dp)
                                Box(Modifier.weight(1f)) {
                                Row(
                                    Modifier.height(38.dp).whiteSoft(pill).clip(pill).background(Color(0xFFFFFFFE)).clickable(onClick = onShop).padding(horizontal = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SvgIcon(KhataShopIcon, 17.dp, WhiteLook.BlueDeep, 1.8f)
                                    Spacer(Modifier.width(7.dp))
                                    BasicText(shopName.ifBlank { t("My shop", "আমার দোকান") }, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false), style = label(14, KL.Ink, FontWeight.SemiBold))
                                    if (signedIn) { Spacer(Modifier.width(6.dp)); SvgIcon(KhataCloudIcon, 16.dp, KL.Get, 1.9f) }
                                    Spacer(Modifier.width(4.dp))
                                    SvgIcon(Icons.ChevronDown, 14.dp, KL.Soft, 2.2f)
                                }
                                }
                                Spacer(Modifier.width(10.dp))
                                val sw = RoundedCornerShape(12.dp)
                                Row(Modifier.height(38.dp).whiteSoft(sw).clip(sw).background(Color(0xFFFFFFFE)).padding(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    listOf(0 to KhataPersonIcon, 1 to KhataTruckIcon).forEach { (k, icon) ->
                                        val on = kindTab == k
                                        val n = everyone.count { it.customer.kind == k }
                                        Row(
                                            Modifier.fillMaxHeight().clip(RoundedCornerShape(9.dp)).background(if (on) WhiteLook.EqSoft else Color.Transparent)
                                                .clickable { kindTab = k; tagSel = null; prefs.edit().putInt("kindTab", k).apply() }.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            SvgIcon(icon, 17.dp, if (on) WhiteLook.BlueDeep else KL.Soft, 1.9f)
                                            Spacer(Modifier.width(5.dp))
                                            BasicText(n.toString(), maxLines = 1, style = label(13, if (on) WhiteLook.BlueDeep else KL.Soft, if (on) FontWeight.Bold else FontWeight.Medium))
                                        }
                                    }
                                }
                            }
                            if (demo) Row(
                                Modifier.fillMaxWidth().padding(bottom = 9.dp).clip(RoundedCornerShape(14.dp)).background(WhiteLook.EqSoft).padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SvgIcon(listOf("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M12 8h.01", "M11 12h1v5h1"), 19.dp, WhiteLook.BlueDeep, 2f)
                                BasicText(
                                    t("Demo customers. These 10 show how the khata works. They go away by themselves when you add your first customer.", "ডেমো কাস্টমার। এই ১০ জন দেখায় খাতা কীভাবে কাজ করে। আপনি প্রথম কাস্টমার যোগ করলে এরা নিজে থেকেই চলে যাবে।"),
                                    modifier = Modifier.weight(1f), style = label(13, WhiteLook.BlueDeep),
                                )
                            }
                            DueStrip(KhataInsights.dueTodayCount(list, today), KhataInsights.overdueCount(list, today), dueOnly) { dueOnly = !dueOnly }
                            Row(Modifier.fillMaxWidth().height(46.dp).whiteBox(RoundedCornerShape(16.dp)), verticalAlignment = Alignment.CenterVertically) {
                                SearchBoxField(
                                    query, { query = it }, t("Search customer", "কাস্টমার খুঁজুন"),
                                    Modifier.weight(1f).fillMaxHeight(),
                                    textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontFamily = InterFamily),
                                    hintStyle = label(15, GColors.TextSecondary), iconTint = KL.Soft,
                                )
                                Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onReports), contentAlignment = Alignment.Center) {
                                    SvgIcon(KhataChartIcon, 18.dp, WhiteLook.BlueDeep, 1.8f)
                                }
                                Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).clickable { if (demo) demoTap() else if (summaries.isNotEmpty()) selectMode = true }, contentAlignment = Alignment.Center) {
                                    SvgIcon(KhataMarkIcon, 18.dp, WhiteLook.BlueDeep, 1.8f)
                                }
                                Box(Modifier.padding(end = 4.dp).size(38.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onBin), contentAlignment = Alignment.Center) {
                                    SvgIcon(KhataBinIcon, 18.dp, WhiteLook.BlueDeep, 1.8f)
                                }
                            }
                            if (list.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                KhataChip(t("All", "সব"), KhataInsights.count(list, KhataTab.ALL).toString(), KL.Blue, tab == KhataTab.ALL) { tab = KhataTab.ALL }
                                KhataChip(t("Get", "পাবো"), UiSettings.currency + moneyCompact(receive), KL.Get, tab == KhataTab.GET) { tab = if (tab == KhataTab.GET) KhataTab.ALL else KhataTab.GET }
                                KhataChip(t("Give", "দেবো"), UiSettings.currency + moneyCompact(give), KL.Give, tab == KhataTab.GIVE) { tab = if (tab == KhataTab.GIVE) KhataTab.ALL else KhataTab.GIVE }
                                Spacer(Modifier.weight(1f))
                                Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).clickable { sortOpen = true }, contentAlignment = Alignment.Center) {
                                    SvgIcon(listOf("M7 5v14", "M4 16l3 3 3-3", "M14 7h7", "M14 12h5", "M14 17h3"), 16.dp, if (sortOpen) KL.Blue else KL.Soft, 1.8f)
                                }
                            }
                            if (tagsHere.isNotEmpty()) Row(
                                Modifier.fillMaxWidth().padding(top = 9.dp).horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                tagsHere.forEach { (name, n) -> KhataChip(name, n.toString(), KL.Soft, tagNow == name) { tagSel = if (tagNow == name) null else name } }
                            }
                            if (list.isEmpty() && kindTab == 1) BasicText(
                                t("No suppliers yet. Tap “+ New supplier” to add the people you buy from on credit.", "এখনো কোনো সাপ্লায়ার নেই। যাদের কাছ থেকে বাকিতে মাল নেন, তাদের যোগ করতে “+ নতুন সাপ্লায়ার” চাপুন।"),
                                style = label(14, KL.Soft), modifier = Modifier.padding(top = 16.dp, start = 4.dp, end = 4.dp, bottom = 6.dp),
                            ) else if (list.isEmpty()) BasicText(
                                t("No customers yet. Tap “+ New customer” to start your khata.", "এখনো কোনো কাস্টমার নেই। খাতা শুরু করতে “+ নতুন কাস্টমার” চাপুন।"),
                                style = label(14, KL.Soft), modifier = Modifier.padding(top = 16.dp, start = 4.dp, end = 4.dp, bottom = 6.dp),
                            ) else if (shown.isEmpty()) BasicText(t("No customer matches.", "মেলে এমন কাস্টমার নেই।"), style = label(14, KL.Soft), modifier = Modifier.padding(top = 12.dp, start = 4.dp))
                        }
                    }
                    itemsIndexed(shown, key = { _, s -> s.customer.id }) { _, s ->
                        val id = s.customer.id
                        LightCustomerRow(s, last = true, selectMode = selectMode, marked = id in selected, today = today, onLongPress = { if (demo) demoTap() else { selectMode = true; selected = selected + id } }) {
                            if (demo) demoTap() else if (selectMode) selected = if (id in selected) selected - id else selected + id else onOpen(id)
                        }
                    }
                }
            }
            if (selectMode) {
                val chosen = summaries.filter { it.customer.id in selected }.map { it.customer }
                val on = chosen.isNotEmpty()
                // v0.1.394 (sample E124): a white panel with three icon buttons; Delete in soft red
                val n = if (on) " (${chosen.size})" else ""
                Row(
                    Modifier.align(Alignment.BottomCenter).padding(horizontal = 0.dp).fillMaxWidth()
                        .shadow(10.dp, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp), false, Color(0x14000000), Color(0x1F000000))
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(WhiteLook.Num)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                        .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MarkAction(t("Statement", "বিবরণ") + n, KhataDocIcon, on, false, Modifier.weight(1f)) { onReportMany(chosen, false); endSelect() }
                    MarkAction(t("Export", "এক্সপোর্ট") + n, Icons.Download, on, false, Modifier.weight(1f)) { onReportMany(chosen, true); endSelect() }
                    MarkAction(t("Delete", "ডিলিট") + n, KhataBinIcon, on, true, Modifier.weight(1f)) { onDeleteMany(chosen); endSelect() }
                }
            } else {
                // v0.1.419 (sample K1): New customer in the Mate blue with white words
                Row(
                    Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 16.dp)
                        .shadow(8.dp, RoundedCornerShape(18.dp), false, Color(0x402F6FDB), Color(0x592F6FDB))
                        .clip(RoundedCornerShape(18.dp)).background(WhiteLook.BlueDeep).clickable { onNew(kindTab) }.padding(start = 18.dp, end = 22.dp, top = 15.dp, bottom = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SvgIcon(listOf("M12 5v14", "M5 12h14"), 18.dp, Color.White, 2.2f)
                    Spacer(Modifier.width(8.dp))
                    BasicText(if (kindTab == 1) t("New supplier", "নতুন সাপ্লায়ার") else t("New customer", "নতুন কাস্টমার"), style = label(15, Color.White, FontWeight.SemiBold))
                }
            }
            // The three-dot menu (help, how-to video, deleted customers)
            if (moreOpen) LightMenu(
                null,
                listOf(
                    t("Help", "সাহায্য") to { helpOpen = !helpOpen },
                    t("How to use (video)", "কীভাবে ব্যবহার করবেন (ভিডিও)") to { howOpen = true },
                    t("Deleted customers", "মুছে ফেলা কাস্টমার") to onBin,
                ),
                null, top = 0.dp,
            ) { moreOpen = false }
            // The sort menu
            if (sortOpen) LightMenu(
                t("Sort by", "সাজানো"),
                sortNames.map { (k, name) -> name to { sortBy = k } },
                sortNames.indexOfFirst { it.first == sortBy }, top = 100.dp,
            ) { sortOpen = false }
        }
    }
}

/** v0.1.424 (sample K9-C): a filter chip with its value (count or total); white with shadow, soft blue when chosen. */
@Composable
private fun KhataChip(name: String, value: String, valueInk: Color, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier.height(32.dp).then(if (on) Modifier else Modifier.whiteSoft(shape)).clip(shape)
            .background(if (on) WhiteLook.EqSoft else Color(0xFFFFFFFE)).clickable(onClick = onClick).padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(name, maxLines = 1, style = label(13, if (on) KL.Blue else KL.Ink, if (on) FontWeight.SemiBold else FontWeight.Medium))
        Spacer(Modifier.width(5.dp))
        BasicText(value, maxLines = 1, style = label(13, if (on && valueInk == KL.Blue) KL.Blue else valueInk, FontWeight.SemiBold))
    }
}

private val KhataShopIcon = listOf("M4 9l1.5-5h13L20 9", "M4 9h16v2a3 3 0 0 1-5.3 1.8A3 3 0 0 1 12 14a3 3 0 0 1-2.7-1.2A3 3 0 0 1 4 11z", "M5 13v7h14v-7")
private val KhataCloudIcon = listOf("M7 18a4 4 0 0 1 0-8 6 6 0 0 1 11.3 2A3.5 3.5 0 0 1 18 18z", "M9.5 14l1.8 1.8 3.5-3.5")
private val KhataPersonIcon = listOf("M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8z", "M4 21a8 8 0 0 1 16 0")
private val KhataTruckIcon = listOf("M3 6h11v10H3z", "M14 10h4l3 3v3h-7", "M7 20a2 2 0 1 0 0-4 2 2 0 0 0 0 4z", "M17 20a2 2 0 1 0 0-4 2 2 0 0 0 0 4z")

/** v0.1.430: a small soft blue label (group name, Supplier). */
@Composable
private fun KhataTagPill(text: String) {
    Box(Modifier.clip(RoundedCornerShape(6.dp)).background(if (WhiteLook.on) WhiteLook.EqSoft else GColors.SurfaceHigh).padding(horizontal = 7.dp, vertical = 1.dp)) {
        BasicText(text, maxLines = 1, style = label(11, if (WhiteLook.on) WhiteLook.BlueDeep else GColors.TextSecondary, FontWeight.Medium))
    }
}

private val KhataMarkIcon = listOf("M4 5h4v4H4z", "M4.9 7.2l.9.9 1.4-1.6", "M11 7h9", "M4 15h4v4H4z", "M11 17h9")
private val KhataDocIcon = listOf("M7 3h7l5 5v13H7z", "M14 3v5h5", "M10 13h6", "M10 17h6")
private val KhataBinIcon = listOf("M5 7h14", "M10 7V4h4v3", "M7 7l1 13h8l1-13")
private val KhataRedSoft = Color(0xFFFDECEA)
private val KhataRedInk = Color(0xFFD93025)

/** A small soft blue pill with an icon and a word (pinned button style): Mark, Mark all. */
@Composable
private fun KhataPill(text: String, icon: List<String>, onClick: () -> Unit) {
    Row(
        Modifier.height(34.dp).whiteSoft(RoundedCornerShape(17.dp)).clip(RoundedCornerShape(17.dp)).background(WhiteLook.EqSoft)
            .clickable(onClick = onClick).padding(start = 10.dp, end = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SvgIcon(icon, 17.dp, WhiteLook.BlueDeep, 2f)
        Spacer(Modifier.width(6.dp))
        BasicText(text, maxLines = 1, style = label(14, WhiteLook.BlueDeep, FontWeight.SemiBold))
    }
}

/** One button of the mark-mode panel: icon over the word. [danger] gives the soft red Delete look. */
@Composable
private fun MarkAction(text: String, icon: List<String>, enabled: Boolean, danger: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val bg = when { !enabled -> KL.Gap; danger -> KhataRedSoft; else -> WhiteLook.EqSoft }
    val ink = when { !enabled -> KL.Mute; danger -> KhataRedInk; else -> WhiteLook.BlueDeep }
    Column(
        modifier.height(60.dp).clip(RoundedCornerShape(16.dp)).background(bg).clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        SvgIcon(icon, 20.dp, ink, 1.9f)
        Spacer(Modifier.height(3.dp))
        BasicText(text, maxLines = 1, style = label(12, ink, FontWeight.SemiBold))
    }
}

@Composable
private fun LightTotal(title: String, amount: BigDecimal, color: Color, people: Int, modifier: Modifier) {
    val text = UiSettings.currency + " " + moneyShort(amount)
    // v0.1.419 (sample K1): a white tile with a light shadow, the number of customers under the amount
    Column(modifier.whiteLift(RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFFFFE)).padding(horizontal = 14.dp, vertical = 13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(6.dp))
            BasicText(title, style = label(12, KL.Soft))
        }
        Spacer(Modifier.height(5.dp))
        BasicText(text, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, style = label(if (text.length > 12) 17 else 19, color, FontWeight.SemiBold))
        BasicText(t("$people customers", "$people জন"), maxLines = 1, style = label(11, KL.Soft))
    }
}

@Composable
private fun LightTab(name: String, count: Int, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick)) {
        Row(Modifier.padding(horizontal = 9.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(name, maxLines = 1, style = label(13, if (on) KL.Blue else KL.Soft, if (on) FontWeight.SemiBold else FontWeight.Medium))
            Spacer(Modifier.width(4.dp))
            BasicText(count.toString(), maxLines = 1, style = label(12, if (on) KL.Blue.copy(alpha = 0.6f) else KL.Mute))
        }
        // v0.1.378.1: the underline keeps the width of the tab; fillMaxWidth made the first tab take the whole row
        if (on) Box(Modifier.matchParentSize().wrapContentHeight(Alignment.Bottom).padding(horizontal = 4.dp).height(2.5.dp).clip(RoundedCornerShape(2.dp)).background(KL.BlueLine))
    }
}

@Composable
private fun LightCustomerRow(s: KhataStat, last: Boolean, selectMode: Boolean, marked: Boolean, today: Long, onLongPress: () -> Unit, onClick: () -> Unit) {
    val color = when { s.balance.signum() > 0 -> KL.Get; s.balance.signum() < 0 -> KL.Give; else -> KL.Soft }
    val tag = when {
        s.balance.signum() > 0 -> t("You will get", "পাবো")
        s.balance.signum() < 0 -> t("You will give", "দেবো")
        else -> t("Settled", "মিটে গেছে")
    }
    // v0.1.419 (sample K1): each customer on its own white card with a light shadow
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().whiteSoft(shape).clip(shape).background(if (marked) KL.BlueSoft else Color(0xFFFFFFFE))
            .combinedClickable(onClick = onClick, onLongClick = onLongPress).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KhataAvatar(s.customer, 42)
        Column(Modifier.weight(1f).widthIn(min = 80.dp)) {
            BasicText(s.customer.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(15, KL.Ink, FontWeight.SemiBold))
            val phone = s.customer.phones.firstOrNull()
            BasicText((if (phone != null) "$phone · " else "") + agoText(KhataInsights.days(KhataInsights.dayStart(s.last), today)), maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(12, KL.Soft))
            if (s.dueDate > 0L) BasicText(t("Return: ", "ফেরত: ") + dateText(s.dueDate), style = label(12, KL.FabInk))
            KhataInsights.badge(s, today)?.let { b -> Spacer(Modifier.height(3.dp)); StatusBadge(b) }
            if (s.customer.tag.isNotBlank()) { Spacer(Modifier.height(3.dp)); KhataTagPill(s.customer.tag) }
            // v0.1.430: instalments paid of the open plan
            s.inst?.let { (done, all) ->
                Spacer(Modifier.height(6.dp))
                Box(Modifier.width(130.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFE9ECEF))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(done / all.toFloat()).clip(RoundedCornerShape(3.dp)).background(KL.Get))
                }
                BasicText(t("Instalment $done/$all", "কিস্তি $done/$all"), style = label(11, KL.Soft), modifier = Modifier.padding(top = 2.dp))
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            BasicText(UiSettings.currency + " " + (if (WhiteLook.on) moneyCompact(s.balance.abs()) else moneyShort(s.balance.abs())), maxLines = 1, softWrap = false, style = label(16, color, FontWeight.SemiBold))
            BasicText(tag, style = label(11, color))
        }
        if (selectMode) Box(
            Modifier.size(24.dp).clip(CircleShape).background(if (marked) KL.BlueLine else RestFill),
            contentAlignment = Alignment.Center,
        ) { if (marked) SvgIcon(listOf("M5 12.5l4.5 4.5L19 7.5"), 15.dp, Color.White, 3f) }
    }
}

/** A small menu at the upper right of the page; a tap outside closes it. [checked] marks the item that is on. */
@Composable
private fun LightMenu(title: String?, items: List<Pair<String, () -> Unit>>, checked: Int?, top: androidx.compose.ui.unit.Dp, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose)) {
        Column(
            Modifier.align(Alignment.TopEnd).padding(top = top, end = 2.dp).width(200.dp).shadow(8.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFFFFE)).padding(vertical = 6.dp),
        ) {
            if (title != null) BasicText(title, modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 4.dp), style = label(12, KL.Soft))
            items.forEachIndexed { i, (name, act) ->
                val on = i == checked
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 6.dp).height(42.dp).clip(RoundedCornerShape(10.dp)).background(if (on) KL.BlueSoft else Color.Transparent)
                        .clickable { act(); onClose() }.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(name, modifier = Modifier.weight(1f), maxLines = 1, style = label(14, if (on) KL.Blue else KL.Ink, if (on) FontWeight.Medium else FontWeight.Normal))
                    if (on) SvgIcon(listOf("M5 12.5l4.5 4.5L19 7.5"), 18.dp, KL.Blue, 2f)
                }
            }
        }
    }
}
