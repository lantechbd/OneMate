package com.lantechbd.onemate.ui

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.BadgeKind
import com.lantechbd.onemate.data.Countries
import com.lantechbd.onemate.data.KhataBadge
import com.lantechbd.onemate.data.KhataCustomer
import com.lantechbd.onemate.data.KhataEntry
import com.lantechbd.onemate.data.KhataInsights
import com.lantechbd.onemate.data.KhataMessages
import com.lantechbd.onemate.data.KhataShop
import com.lantechbd.onemate.data.KhataStat
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Small icons that the shared Icons list does not have
internal val KhataPhoneIcon = listOf("M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2z")
internal val KhataBellIcon = listOf("M10 5a2 2 0 1 1 4 0 7 7 0 0 1 4 6v3a4 4 0 0 0 2 3H4a4 4 0 0 0 2-3v-3a7 7 0 0 1 4-6", "M9 17v1a3 3 0 0 0 6 0v-1")
internal val KhataChartIcon = listOf("M4 20V10M10 20V4M16 20v-8M22 20H2")

// ---- Small building blocks ----

/** A rounded chip for tabs, sorting and quick choices. */
@Composable
internal fun KChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(16.dp)).background(if (selected) AccentFill else GColors.SurfaceHigh)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) { BasicText(text, maxLines = 1, softWrap = false, style = label(13, if (selected) AccentInk else GColors.TextPrimary, FontWeight.SemiBold)) }
}

/** The tag on a customer row: overdue, due today or owing for a long time. */
@Composable
internal fun StatusBadge(badge: KhataBadge) {
    val (text, color) = when (badge.kind) {
        BadgeKind.OVERDUE -> t("Overdue ${badge.days} days", "${badge.days} দিন অতিক্রান্ত") to GColors.Give
        BadgeKind.DUE_TODAY -> t("Due today", "আজ দেবে") to GColors.Amber
        BadgeKind.OLD_60 -> t("60+ days owing", "৬০+ দিন বাকি") to GColors.Give
        BadgeKind.OLD_30 -> t("30+ days owing", "৩০+ দিন বাকি") to GColors.Amber
    }
    Box(Modifier.clip(RoundedCornerShape(7.dp)).background(color.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 2.dp)) {
        BasicText(text, maxLines = 1, style = label(11, color, FontWeight.SemiBold))
    }
}

/** v0.1.393: ink of the due bar: in the light look blue on soft blue, white on the deep blue of the active bar. */
private fun dueInk(active: Boolean): Color = if (WhiteLook.on) (if (active) Color.White else WhiteLook.BlueDeep) else if (active) GColors.Ink else GColors.AmberText

/** The bar above the list: how many customers are due today or overdue. Tap to show only them. */
@Composable
internal fun DueStrip(dueToday: Int, overdue: Int, active: Boolean, onClick: () -> Unit) {
    if (dueToday == 0 && overdue == 0) return
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (WhiteLook.on) (if (active) WhiteLook.BlueDeep else WhiteLook.EqSoft) else if (active) GColors.Amber else GColors.Amber.copy(alpha = 0.16f))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SvgIcon(KhataBellIcon, 19.dp, dueInk(active), 1.9f)
        BasicText(
            t("Due today: $dueToday · Overdue: $overdue", "আজ ফেরতের কথা: $dueToday জন · অতিক্রান্ত: $overdue জন"),
            modifier = Modifier.weight(1f), style = label(13, dueInk(active), FontWeight.SemiBold),
        )
        BasicText(if (active) t("Show all", "সব দেখান") else "›", style = label(13, dueInk(active), FontWeight.Bold))
    }
}

/** A round action button with an icon and a short name under it. */
@Composable
internal fun ActionTile(icon: List<String>, name: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        // v0.1.428 (sample KD-A): light look: white tile with a soft shadow, icon and word in Mate blue
        modifier.then(if (WhiteLook.on) Modifier.whiteSoft(RoundedCornerShape(14.dp)) else Modifier).clip(RoundedCornerShape(14.dp))
            .background(if (WhiteLook.on) Color(0xFFFFFFFE) else GColors.SurfaceHigh).clickable(onClick = onClick).padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        SvgIcon(icon, 20.dp, if (WhiteLook.on) WhiteLook.BlueDeep else GColors.AmberText, 1.8f)
        BasicText(name, maxLines = 1, style = label(11, if (WhiteLook.on) WhiteLook.BlueDeep else GColors.TextSecondary, if (WhiteLook.on) FontWeight.SemiBold else FontWeight.Medium))
    }
}

private fun shortDate(ms: Long): String = SimpleDateFormat("d MMM yyyy", if (UiSettings.shownBangla) Locale("bn", "BD") else Locale.getDefault()).format(Date(ms))

// ---- Contact actions (no extra permission: the phone's own apps do the sending) ----

internal fun openWhatsApp(context: android.content.Context, phone: String, text: String) {
    val number = KhataMessages.waNumber(Countries.dialable(phone))
    try {
        if (number.isEmpty()) throw IllegalStateException("no number")
        val url = "https://wa.me/$number" + if (text.isNotEmpty()) "?text=" + Uri.encode(text) else ""
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (ex: Exception) {
        Toast.makeText(context, t("Could not open WhatsApp.", "WhatsApp খোলা যায়নি।"), Toast.LENGTH_SHORT).show()
    }
}

internal fun openSms(context: android.content.Context, phone: String, text: String) {
    try {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(Countries.dialable(phone)))).apply { putExtra("sms_body", text) }
        context.startActivity(intent)
    } catch (ex: Exception) {
        Toast.makeText(context, t("No message app found.", "মেসেজ অ্যাপ পাওয়া যায়নি।"), Toast.LENGTH_SHORT).show()
    }
}

internal fun openDial(context: android.content.Context, phone: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(Countries.dialable(phone)))))
    } catch (ex: Exception) {
        Toast.makeText(context, t("No dialer app found.", "ফোন অ্যাপ পাওয়া যায়নি।"), Toast.LENGTH_SHORT).show()
    }
}

internal fun shareText(context: android.content.Context, text: String) {
    try {
        val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
        context.startActivity(Intent.createChooser(send, "OneMate"))
    } catch (ex: Exception) {
        Toast.makeText(context, t("Could not share.", "শেয়ার করা যায়নি।"), Toast.LENGTH_SHORT).show()
    }
}

// ---- Reminder message ----

/** Pick a tone, check or change the text, then send it with WhatsApp, SMS, any app, or copy it. */
@Composable
internal fun ReminderDialog(customer: KhataCustomer, balance: BigDecimal, dueDate: Long, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val noRipple = remember { MutableInteractionSource() }
    val shop = remember { KhataShop.load(context) }
    val amountText = UiSettings.currency + " " + money(balance.abs())
    val dueText = if (dueDate > 0L) shortDate(dueDate) else ""
    var tone by remember { mutableStateOf(0) }
    var english by remember { mutableStateOf(!UiSettings.shownBangla) }
    fun build() = KhataMessages.reminder(tone, !english, customer.name, amountText, dueText, shop.name, shop.payLines)
    var text by remember { mutableStateOf(build()) }
    val phone = customer.phones.firstOrNull().orEmpty()
    BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().imePadding().background(Color.Black.copy(alpha = 0.62f)).clickable(interactionSource = noRipple, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 640.dp).clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(GColors.Background)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(t("Reminder to ${customer.name}", "${customer.name} কে তাগাদা"), style = label(19, GColors.TextPrimary, FontWeight.Bold))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KChip(t("Gentle", "নরম"), tone == 0, { tone = 0; text = build() })
                KChip(t("Plain", "সাধারণ"), tone == 1, { tone = 1; text = build() })
                KChip(t("Urgent", "জরুরি"), tone == 2, { tone = 2; text = build() })
                KChip(if (english) "বাংলা" else "English", false, { english = !english; text = build() })
            }
            KhataInput(text, { text = it.take(600) }, t("Write the message here", "বার্তাটি এখানে লিখুন"), Modifier.fillMaxWidth(), singleLine = false)
            if (phone.isEmpty()) BasicText(t("This customer has no phone number. You can still share or copy the text.", "এই কাস্টমারের ফোন নম্বর নেই। তবু লেখাটি শেয়ার বা কপি করতে পারবেন।"), style = label(12))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionTile(Icons.Chat, "WhatsApp", Modifier.weight(1f)) { if (phone.isEmpty()) shareText(context, text) else openWhatsApp(context, phone, text) }
                ActionTile(Icons.Mail, "SMS", Modifier.weight(1f)) { if (phone.isEmpty()) shareText(context, text) else openSms(context, phone, text) }
                ActionTile(Icons.Share, t("Share", "শেয়ার"), Modifier.weight(1f)) { shareText(context, text) }
                ActionTile(Icons.Copy, t("Copy", "কপি"), Modifier.weight(1f)) {
                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("OneMate", text))
                    Toast.makeText(context, t("Copied.", "কপি হয়েছে।"), Toast.LENGTH_SHORT).show()
                }
            }
            BasicText(t("The message is sent by your own app. OneMate never sends it by itself.", "বার্তা আপনার নিজের অ্যাপ থেকে যায়। OneMate নিজে থেকে কিছু পাঠায় না।"), style = label(11))
            Spacer(Modifier.height(6.dp))
        }
    }
}

// ---- Statement date range ----

/** Choose the period of a statement. Calls [onPick] with from / to (0 = no limit). */
@Composable
internal fun RangeDialog(onPick: (Long, Long) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val noRipple = remember { MutableInteractionSource() }
    fun monthStart(offset: Int): Long = Calendar.getInstance().apply {
        add(Calendar.MONTH, offset); set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val today = startOfToday()
    fun daysAgo(n: Int): Long = Calendar.getInstance().apply { timeInMillis = today; add(Calendar.DAY_OF_MONTH, -n) }.timeInMillis
    fun pickDate(initial: Long, done: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply { timeInMillis = initial }
        DatePickerDialog(context, dateBoxTheme, { _, y, m, d ->
            done(Calendar.getInstance().apply { set(y, m, d, 0, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis)
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }
    BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)).clickable(interactionSource = noRipple, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(t("Statement period", "বিবরণের সময়কাল"), style = label(18, GColors.TextPrimary, FontWeight.SemiBold))
            val items = listOf(
                t("All time", "পুরো সময়") to { onPick(0L, 0L) },
                t("This month", "এই মাস") to { onPick(monthStart(0), 0L) },
                t("Last month", "গত মাস") to { onPick(monthStart(-1), monthStart(0) - 86_400_000L) },
                t("Last 30 days", "গত ৩০ দিন") to { onPick(daysAgo(30), 0L) },
                t("Last 90 days", "গত ৯০ দিন") to { onPick(daysAgo(90), 0L) },
                t("Choose dates", "নিজের তারিখ") to { pickDate(daysAgo(30)) { a -> pickDate(today) { b -> onPick(a, b) } } },
            )
            items.forEach { (name, action) ->
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).clickable(onClick = action).padding(14.dp)) {
                    BasicText(name, style = label(15, GColors.TextPrimary, FontWeight.Medium))
                }
            }
        }
    }
}

// ---- Shop profile ----

@Composable
internal fun ShopDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val noRipple = remember { MutableInteractionSource() }
    val start = remember { KhataShop.load(context) }
    var name by remember { mutableStateOf(start.name) }
    var phone by remember { mutableStateOf(start.phone) }
    var address by remember { mutableStateOf(start.address) }
    // v0.1.430: wallet numbers for reminders, and the two khata notifications
    var bkash by remember { mutableStateOf(start.bkash) }
    var nagad by remember { mutableStateOf(start.nagad) }
    var rocket by remember { mutableStateOf(start.rocket) }
    var dueOn by remember { mutableStateOf(com.lantechbd.onemate.data.KhataAlerts.dueOn(context)) }
    var nightOn by remember { mutableStateOf(com.lantechbd.onemate.data.KhataAlerts.nightOn(context)) }
    // Which switch asked for the notification permission: 1 = return date, 2 = night summary
    var asking by remember { mutableStateOf(0) }
    val notifyAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (asking == 1) { dueOn = true; com.lantechbd.onemate.data.KhataAlerts.setDueOn(context, true) }
            if (asking == 2) { nightOn = true; com.lantechbd.onemate.data.KhataAlerts.setNightOn(context, true) }
        } else Toast.makeText(context, t("Notifications are off for OneMate in the phone settings.", "ফোনের সেটিংসে OneMate-এর নোটিফিকেশন বন্ধ আছে।"), Toast.LENGTH_LONG).show()
        asking = 0
    }
    fun switchAlert(which: Int, on: Boolean) {
        if (on && !com.lantechbd.onemate.data.KhataAlerts.allowed(context) && android.os.Build.VERSION.SDK_INT >= 33) {
            asking = which
            notifyAsk.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        if (which == 1) { dueOn = on; com.lantechbd.onemate.data.KhataAlerts.setDueOn(context, on) }
        else { nightOn = on; com.lantechbd.onemate.data.KhataAlerts.setNightOn(context, on) }
    }
    BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().imePadding().background(Color.Black.copy(alpha = 0.62f)).clickable(interactionSource = noRipple, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(t("Shop profile", "দোকানের প্রোফাইল"), style = label(19, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(t("Printed at the top of khata statements and in reminders. Kept on this phone only.", "খাতার বিবরণের মাথায় ও তাগাদার বার্তায় থাকবে। শুধু এই ফোনে জমা থাকে।"), style = label(12))
            KhataField(t("Shop name", "দোকানের নাম"), name, { name = it.take(80) }, onSurface = true, demo = t("Rahim Store", "রহিম স্টোর"))
            KhataField(t("Phone", "ফোন"), phone, { phone = it.take(40) }, onSurface = true, keyboard = androidx.compose.ui.text.input.KeyboardType.Phone, demo = "01700 000000")
            KhataField(t("Address", "ঠিকানা"), address, { address = it.take(160) }, onSurface = true, singleLine = false, demo = t("Station Road, Rajshahi", "স্টেশন রোড, রাজশাহী"))
            BasicText(t("Payment numbers (added to reminders)", "পেমেন্ট নম্বর (তাগাদার বার্তায় যোগ হবে)"), style = label(13, GColors.TextPrimary, FontWeight.SemiBold))
            KhataField("bKash", bkash, { bkash = it.filter { c -> c.isDigit() || c == '-' || c == '+' || c == ' ' }.take(20) }, onSurface = true, keyboard = androidx.compose.ui.text.input.KeyboardType.Phone, demo = "01700 000000")
            KhataField("Nagad", nagad, { nagad = it.filter { c -> c.isDigit() || c == '-' || c == '+' || c == ' ' }.take(20) }, onSurface = true, keyboard = androidx.compose.ui.text.input.KeyboardType.Phone, demo = "01700 000000")
            KhataField("Rocket", rocket, { rocket = it.filter { c -> c.isDigit() || c == '-' || c == '+' || c == ' ' }.take(20) }, onSurface = true, keyboard = androidx.compose.ui.text.input.KeyboardType.Phone, demo = "01700 000000")
            BasicText(t("Notifications", "নোটিফিকেশন"), style = label(13, GColors.TextPrimary, FontWeight.SemiBold))
            KhataSwitchRow(t("Return date reminder", "ফেরতের তারিখে মনে করানো"), t("On the day, at 9 in the morning", "তারিখের দিন সকাল ৯টায়"), dueOn) { switchAlert(1, it) }
            KhataSwitchRow(t("Night summary", "রাতের সারসংক্ষেপ"), t("Every day at 9 at night", "প্রতিদিন রাত ৯টায়"), nightOn) { switchAlert(2, it) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                    BasicText(t("Cancel", "বাতিল"), style = label(15, GColors.TextPrimary, FontWeight.Medium))
                }
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(AccentFill)
                        .clickable { KhataShop.save(context, KhataShop.Info(name, phone, address, bkash, nagad, rocket)); onDismiss() },
                    contentAlignment = Alignment.Center,
                ) { BasicText(t("Save", "সংরক্ষণ"), style = label(15, AccentInk, FontWeight.Bold)) }
            }
        }
    }
}

/** v0.1.430: a line with a name, a small note and an on / off switch (Mate blue when on). */
@Composable
internal fun KhataSwitchRow(title: String, note: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (WhiteLook.on) Color(0xFFFFFFFE) else GColors.SurfaceHigh)
            .clickable { onChange(!on) }.padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(title, style = label(14, GColors.TextPrimary, FontWeight.Medium))
            BasicText(note, style = label(12, GColors.TextSecondary))
        }
        Box(
            Modifier.size(width = 42.dp, height = 24.dp).clip(RoundedCornerShape(12.dp))
                .background(if (on) WhiteLook.BlueDeep else Color(0xFFD5D9DF)).padding(3.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) { Box(Modifier.size(18.dp).clip(RoundedCornerShape(9.dp)).background(Color.White)) }
    }
}

// ---- Reports page ----

@Composable
private fun BarLine(title: String, value: String, fraction: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row {
            BasicText(title, modifier = Modifier.weight(1f), maxLines = 1, style = label(13, GColors.TextPrimary))
            BasicText(value, maxLines = 1, style = label(13, color, FontWeight.SemiBold))
        }
        Box(Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(5.dp)).background(GColors.SurfaceHigh)) {
            Box(Modifier.fillMaxWidth(fraction.coerceIn(0.02f, 1f)).height(9.dp).clip(RoundedCornerShape(5.dp)).background(color))
        }
    }
}

@Composable
private fun ReportCard(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(GColors.Surface).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BasicText(title, style = label(14, GColors.TextPrimary, FontWeight.SemiBold))
        content()
    }
}

/** Month totals, today's cash, how old the debts are, and the biggest debtors. */
@Composable
internal fun KhataReportsPage(
    stats: List<KhataStat>, entries: List<KhataEntry>,
    onBack: () -> Unit, onShop: () -> Unit, onBackup: () -> Unit, onOpen: (String) -> Unit,
) {
    val today = remember { startOfToday() }
    var offset by remember { mutableStateOf(0) }
    val cal = Calendar.getInstance().apply { timeInMillis = today; add(Calendar.MONTH, offset) }
    val month = KhataInsights.month(entries, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    val todayTotals = KhataInsights.day(entries, today)
    val aging = KhataInsights.aging(stats, today)
    val top = KhataInsights.topDebtors(stats, 10)
    val monthName = SimpleDateFormat("MMMM yyyy", if (UiSettings.shownBangla) Locale("bn", "BD") else Locale.getDefault()).format(cal.time)
    val cur = UiSettings.currency
    Page(
        title = t("Khata reports", "খাতার রিপোর্ট"), onBack = onBack, download = true,
        action = {
            BasicText(t("Shop", "দোকান"), modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onShop).padding(horizontal = 8.dp, vertical = 10.dp), maxLines = 1, style = label(14, if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber, FontWeight.Bold))
            BasicText(t("Backup", "ব্যাকআপ"), modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onBackup).padding(horizontal = 8.dp, vertical = 10.dp), maxLines = 1, style = label(14, if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber, FontWeight.Bold))
        },
    ) {
        Column(Modifier.fillMaxSize().pageScroll(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ReportCard(t("Today's cash", "আজকের নগদ")) {
                Row {
                    Column(Modifier.weight(1f)) {
                        BasicText(t("Collected", "আদায়"), style = label(12))
                        BasicText("$cur ${money(todayTotals.got)}", style = label(18, GColors.Receive, FontWeight.Bold))
                    }
                    Column(Modifier.weight(1f)) {
                        BasicText(t("Credit given", "বাকি দেওয়া"), style = label(12))
                        BasicText("$cur ${money(todayTotals.gave)}", style = label(18, GColors.Give, FontWeight.Bold))
                    }
                }
            }
            ReportCard(t("Month summary", "মাসের সারাংশ")) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KChip("‹", false, { offset -= 1 })
                    BasicText(monthName, modifier = Modifier.weight(1f), style = label(15, GColors.TextPrimary, FontWeight.SemiBold))
                    KChip("›", false, { if (offset < 0) offset += 1 })
                }
                Row {
                    Column(Modifier.weight(1f)) {
                        BasicText(t("Credit given", "বাকি দেওয়া"), style = label(12))
                        BasicText("$cur ${money(month.gave)}", style = label(18, GColors.Give, FontWeight.Bold))
                    }
                    Column(Modifier.weight(1f)) {
                        BasicText(t("Received", "জমা পেয়েছি"), style = label(12))
                        BasicText("$cur ${money(month.got)}", style = label(18, GColors.Receive, FontWeight.Bold))
                    }
                }
            }
            ReportCard(t("How long debts have lasted", "কত দিনের বাকি")) {
                val max = maxOf(aging.d0to30, aging.d31to60, aging.d61plus, BigDecimal.ONE)
                fun frac(v: BigDecimal): Float = v.divide(max, 4, java.math.RoundingMode.HALF_UP).toFloat()
                BarLine(t("0–30 days", "০–৩০ দিন"), "$cur ${money(aging.d0to30)}", frac(aging.d0to30), GColors.Receive)
                BarLine(t("31–60 days", "৩১–৬০ দিন"), "$cur ${money(aging.d31to60)}", frac(aging.d31to60), GColors.Amber)
                BarLine(t("61+ days", "৬১+ দিন"), "$cur ${money(aging.d61plus)}", frac(aging.d61plus), GColors.Give)
                BasicText(t("Counted from the day each customer's debt began.", "প্রতি কাস্টমারের বাকি শুরুর দিন থেকে গোনা।"), style = label(11))
            }
            ReportCard(t("Top debtors", "শীর্ষ দেনাদার")) {
                if (top.isEmpty()) BasicText(t("Nobody owes you right now.", "এখন কেউ আপনার কাছে বাকি নেই।"), style = label(13))
                val big = top.firstOrNull()?.balance ?: BigDecimal.ONE
                top.forEachIndexed { i, s ->
                    Column(Modifier.clip(RoundedCornerShape(8.dp)).clickable { onOpen(s.customer.id) }) {
                        BarLine("${i + 1}. ${s.customer.name}", "$cur ${money(s.balance)}", s.balance.divide(big, 4, java.math.RoundingMode.HALF_UP).toFloat(), if (i == 0) GColors.Give else GColors.Amber)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

// ---- Backup ----

@Composable
internal fun BackupDialog(customers: Int, entries: Int, onSave: () -> Unit, onRestore: () -> Unit, onDismiss: () -> Unit) {
    val noRipple = remember { MutableInteractionSource() }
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
            BasicText(t("Khata backup", "খাতার ব্যাকআপ"), style = label(19, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(t("$customers customers, $entries entries.", "$customers জন কাস্টমার, $entries টি লেনদেন।"), style = label(13))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AccentFill).clickable(onClick = onSave).padding(15.dp), contentAlignment = Alignment.Center) {
                BasicText(t("Save a backup file", "ব্যাকআপ ফাইল সেভ করুন"), style = label(15, AccentInk, FontWeight.Bold))
            }
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onRestore).padding(15.dp), contentAlignment = Alignment.Center) {
                BasicText(t("Restore from a backup file", "ব্যাকআপ ফাইল থেকে ফেরান"), style = label(15, GColors.TextPrimary, FontWeight.SemiBold))
            }
            BasicText(
                t("Restoring only adds what is missing. Nothing you have now is replaced or removed. The file holds names, phone numbers and amounts, so keep it safe.", "ফেরানোর সময় শুধু যা নেই তা যোগ হয়। এখন যা আছে তা বদলায় না, মোছেও না। ফাইলে নাম, ফোন নম্বর ও টাকার হিসাব থাকে, তাই নিরাপদে রাখুন।"),
                style = label(11),
            )
        }
    }
}

// ---- Entry sheet pieces ----

/** Quick choices for the promised return date of an entry. [due] is 0 for none. */
@Composable
internal fun DueDateRow(due: Long, onChange: (Long) -> Unit) {
    val context = LocalContext.current
    val today = remember { startOfToday() }
    fun after(days: Int): Long = Calendar.getInstance().apply { timeInMillis = today; add(Calendar.DAY_OF_MONTH, days) }.timeInMillis
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText(t("Return date (optional)", "ফেরতের তারিখ (ঐচ্ছিক)") + if (due > 0L) ": " + shortDate(due) else "", style = label(12, GColors.TextSecondary, FontWeight.Medium))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KChip(t("None", "নেই"), due == 0L, { onChange(0L) })
            KChip(t("7 days", "৭ দিন"), due == after(7), { onChange(after(7)) })
            KChip(t("15 days", "১৫ দিন"), due == after(15), { onChange(after(15)) })
            KChip(t("30 days", "৩০ দিন"), due == after(30), { onChange(after(30)) })
            KChip(t("Pick a date", "তারিখ বাছুন"), false, {
                val cal = Calendar.getInstance().apply { timeInMillis = if (due > 0L) due else after(7) }
                DatePickerDialog(context, dateBoxTheme, { _, y, m, d ->
                    onChange(Calendar.getInstance().apply { set(y, m, d, 0, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis)
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
            })
        }
    }
}

/** Splits an amount into equal instalments and writes the plan into the note. The first instalment date becomes the return date. */
@Composable
internal fun InstalmentBox(amount: String, onApply: (note: String, firstDue: Long, parts: Int) -> Unit) {
    var parts by remember { mutableStateOf(3) }
    var every by remember { mutableStateOf(30) }
    val total = amount.toBigDecimalOrNull()
    val plan = if (total != null) KhataInsights.instalments(total, parts, every, startOfToday()) else emptyList()
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(t("Instalments", "কিস্তিতে ভাগ"), style = label(13, GColors.TextPrimary, FontWeight.SemiBold))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(2, 3, 4, 6).forEach { n -> KChip(t("$n parts", "$n কিস্তি"), parts == n, { parts = n }) }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KChip(t("Weekly", "সাপ্তাহিক"), every == 7, { every = 7 })
            KChip(t("Every 15 days", "১৫ দিন পরপর"), every == 15, { every = 15 })
            KChip(t("Monthly", "মাসিক"), every == 30, { every = 30 })
        }
        if (plan.isEmpty()) {
            BasicText(t("Enter the amount first.", "আগে টাকার পরিমাণ লিখুন।"), style = label(12))
        } else {
            val fmt = SimpleDateFormat("d MMM", if (UiSettings.shownBangla) Locale("bn", "BD") else Locale.getDefault())
            plan.forEachIndexed { i, (day, v) -> BasicText("${i + 1}. ${fmt.format(Date(day))} — ${UiSettings.currency} ${money(v)}", style = label(13, GColors.TextPrimary)) }
            SmallPill(t("Write the plan in the note", "পরিকল্পনা নোটে লিখুন")) {
                val text = t("Instalments: ", "কিস্তি: ") + plan.joinToString(", ") { (day, v) -> SimpleDateFormat("d/M", Locale.US).format(Date(day)) + " " + money(v) }
                onApply(text, plan.first().first, parts)
            }
        }
    }
}

/** The receipt picture of an entry: take or choose one, look at it, remove it. */
@Composable
internal fun ReceiptField(receipt: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    var captureUri by remember { mutableStateOf<Uri?>(null) }
    var viewing by remember { mutableStateOf(false) }
    fun take(uri: Uri) {
        val b = PhotoUtil.loadBitmap(context, uri)
        if (b == null) Toast.makeText(context, t("Could not read the picture.", "ছবিটি পড়া যায়নি।"), Toast.LENGTH_SHORT).show() else onChange(PhotoUtil.finishFit(b))
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> val u = captureUri; if (ok && u != null) take(u) }
    val openCamera = rememberCameraOpener(camera)
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) take(uri) }
    val bitmap = remember(receipt) { if (receipt.isEmpty()) null else PhotoUtil.decode(receipt) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText(t("Receipt picture (optional)", "রসিদের ছবি (ঐচ্ছিক)"), style = label(12, GColors.TextSecondary, FontWeight.Medium))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (bitmap != null) {
                Image(
                    bitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)).clickable { viewing = true },
                )
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallPill(t("Take photo", "ছবি তুলুন")) {
                    try {
                        val dir = java.io.File(context.cacheDir, "photos").apply { mkdirs() }
                        val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", java.io.File(dir, "receipt.jpg"))
                        captureUri = uri
                        openCamera(uri)
                    } catch (ex: Exception) {
                        Toast.makeText(context, t("No camera app found.", "ক্যামেরা অ্যাপ পাওয়া যায়নি।"), Toast.LENGTH_SHORT).show()
                    }
                }
                SmallPill(t("Gallery", "গ্যালারি")) { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                if (receipt.isNotEmpty()) SmallPill(t("Remove", "মুছুন")) { onChange("") }
            }
        }
    }
    if (viewing && bitmap != null) {
        BackHandler { viewing = false }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.92f)).clickable { viewing = false }, contentAlignment = Alignment.Center) {
            Image(bitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().padding(12.dp))
        }
    }
}

/** Earlier versions of an entry after it was edited (newest first). */
@Composable
internal fun HistoryDialog(entry: KhataEntry, onDismiss: () -> Unit) {
    val noRipple = remember { MutableInteractionSource() }
    val rows = remember(entry.history) { KhataInsights.historyRows(entry.history) }
    val stamp = SimpleDateFormat("d MMM yyyy, h:mm a", if (UiSettings.shownBangla) Locale("bn", "BD") else Locale.getDefault())
    BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)).clickable(interactionSource = noRipple, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth().heightIn(max = 560.dp).clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BasicText(t("Edit history", "এডিটের ইতিহাস"), style = label(18, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(t("What this entry was before each edit.", "প্রতিটি এডিটের আগে এই লেনদেন কেমন ছিল।"), style = label(12))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { h ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(t("Changed ", "বদলেছে ") + stamp.format(Date(h.at)), style = label(11))
                        BasicText(
                            (if (h.gave) t("Credit ", "বাকি ") else t("Payment ", "জমা ")) + UiSettings.currency + " " + money(h.amount.toBigDecimalOrNull() ?: BigDecimal.ZERO),
                            style = label(15, if (h.gave) GColors.Give else GColors.Receive, FontWeight.Bold),
                        )
                        if (h.item.isNotBlank()) BasicText(h.item, style = label(13, GColors.TextPrimary))
                        if (h.note.isNotBlank()) BasicText(h.note, style = label(12))
                        if (h.date > 0L) BasicText(t("Date: ", "তারিখ: ") + shortDate(h.date), style = label(11))
                        if (h.due > 0L) BasicText(t("Return date: ", "ফেরতের তারিখ: ") + shortDate(h.due), style = label(11))
                    }
                }
                if (rows.isEmpty()) BasicText(t("No earlier versions.", "আগের কোনো রূপ নেই।"), style = label(13))
            }
            Box(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                BasicText(t("Close", "বন্ধ"), style = label(15, GColors.TextPrimary, FontWeight.Medium))
            }
        }
    }
}
