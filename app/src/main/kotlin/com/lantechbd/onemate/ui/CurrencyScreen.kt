package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.WebFetch
import com.lantechbd.onemate.engine.Currency
import com.lantechbd.onemate.engine.CurrencyRates
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val CURRENCY_FILE = "onemate_currency"
private const val STALE_SECONDS = 6 * 3600L

internal fun readCache(context: android.content.Context): CurrencyRates? {
    val text = try { context.getSharedPreferences(CURRENCY_FILE, android.content.Context.MODE_PRIVATE).getString("json", null) } catch (e: Exception) { null } ?: return null
    return Currency.parse(text)
}

private fun writeCache(context: android.content.Context, json: String) {
    try { context.getSharedPreferences(CURRENCY_FILE, android.content.Context.MODE_PRIVATE).edit().putString("json", json).apply() } catch (e: Exception) { /* the rates still work for this visit */ }
}

/** A money amount for the screen: grouped digits, 2 decimals for normal sizes and more for tiny ones. */
private fun money(x: Double): String {
    val digits = if (x != 0.0 && Math.abs(x) < 0.01) 6 else if (Math.abs(x) < 1) 4 else 2
    return String.format(Locale.US, "%,." + digits + "f", x)
}

/** The same number without grouping, for the calculator. */
private fun plain(x: Double): String = java.math.BigDecimal(x).round(java.math.MathContext(10)).stripTrailingZeros().toPlainString()

/**
 * The Currency tool: rates come from the internet once in a while and are kept on the phone, so it also works offline
 * with the last rates. Without any rates, the person can type a rate by hand. [onUse] sends the result to the calculator.
 */
@Composable
internal fun CurrencyScreen(onBack: () -> Unit, onUse: (String) -> Unit) {
    val context = LocalContext.current
    var rates by remember { mutableStateOf(readCache(context)) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("1") }
    var from by remember { mutableStateOf("USD") }
    var to by remember { mutableStateOf(if (UiSettings.country == "BD") "BDT" else "EUR") }
    var manual by remember { mutableStateOf("") }
    var picking by remember { mutableStateOf<Int?>(null) }
    var refresh by remember { mutableStateOf(0) }

    // Load the rates when the tool opens (if the kept ones are old) and when Refresh is pressed
    LaunchedEffect(refresh) {
        val now = System.currentTimeMillis() / 1000
        val cached = rates
        if (refresh == 0 && cached != null && now - cached.updated < STALE_SECONDS) return@LaunchedEffect
        busy = true
        failed = false
        val answer = withContext(Dispatchers.IO) { WebFetch.get(Currency.URL) }
        val parsed = if (answer != null && answer.code in 200..299) Currency.parse(answer.body) else null
        if (parsed != null) { rates = parsed; writeCache(context, answer!!.body) } else failed = true
        busy = false
    }

    val value = amount.replace(',', '.').toDoubleOrNull()
    val r = rates
    val result = if (value == null) null else if (r != null) Currency.convert(r, value, from, to) else manual.replace(',', '.').toDoubleOrNull()?.let { Currency.convertManual(value, it) }

    // The answer is also kept in the history
    RecordHistory(t("Currency", "মুদ্রা রূপান্তর"), "", if (value == null) "" else "$amount $from \u2192 $to", if (result == null) "" else money(result) + " " + to)

    // v0.1.263: the page exports like every standard page (one-page scroll, scrollbar, export button)
    val page = rememberChromePage()
    Box(Modifier.fillMaxSize()) {
        ChromePageHost(page, t("Currency", "মুদ্রা রূপান্তর"), header = { onExport ->
            // v0.1.434 (sample CONVERT-NEW): light look: search (opens the currency list), language and the three-dot menu
            ToolHeader(
                t("Currency", "মুদ্রা রূপান্তর"), onBack, toolHelp("currency"), onExport = onExport,
                onSearch = if (WhiteLook.on) ({ picking = 0 }) else null, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null,
                plainBack = WhiteLook.on, menu = WhiteLook.on,
            )
        }) {
            Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RefField(amount, { amount = it.take(15) }, t("Amount", "পরিমাণ"), keyboard = KeyboardType.Decimal)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CodeBox(from, Modifier.weight(1f)) { picking = 0 }
                    Box(
                        Modifier.height(46.dp).width(if (WhiteLook.on) 52.dp else 46.dp).then(lightBox(RoundedCornerShape(14.dp))).clickable { val x = from; from = to; to = x },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (WhiteLook.on) SvgIcon(listOf("M17 4l3 3-3 3", "M4 7h16", "M7 20l-3-3 3-3", "M20 17H4"), 20.dp, WhiteLook.BlueDeep, 1.8f)
                        else BasicText("⇄", style = label(20, GColors.TextPrimary))
                    }
                    CodeBox(to, Modifier.weight(1f)) { picking = 1 }
                }
                if (r == null) {
                    RefField(manual, { manual = it.take(15) }, t("1 $from = ? $to (type the rate)", "১ $from = ? $to (রেট লিখুন)"), keyboard = KeyboardType.Decimal)
                }
                if (result != null) {
                    RefCard {
                        BasicText(
                            money(result) + " " + to,
                            modifier = Modifier.clickable { onUse(plain(result)) },
                            style = label(26, GColors.TextPrimary, FontWeight.Bold),
                        )
                        BasicText(t("Tap the result to use it in the calculator", "ফলাফলে ট্যাপ করলে ক্যালকুলেটরে বসবে"), style = label(11, GColors.TextSecondary))
                        if (r != null) {
                            val unit = Currency.convert(r, 1.0, from, to)
                            if (unit != null) BasicText("1 $from = " + (if (unit < 1) String.format(Locale.US, "%.6f", unit) else String.format(Locale.US, "%,.4f", unit)) + " $to", style = label(13, GColors.TextSecondary))
                        }
                    }
                } else if (r != null && value != null) {
                    RefCard { BasicText(t("This currency is not in the list.", "এই মুদ্রা তালিকায় নেই।"), style = label(14, GColors.TextSecondary)) }
                }
                if (r != null) {
                    val date = if (r.updated > 0) DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(r.updated * 1000)) else ""
                    BasicText(t("Rates updated: ", "রেট হালনাগাদ: ") + date, style = label(12, GColors.TextSecondary))
                } else {
                    BasicText(t("No rates yet. Connect to the internet and press Refresh, or type a rate above.", "এখনো রেট নেই। ইন্টারনেট চালু করে Refresh চাপুন, অথবা ওপরে রেট লিখুন।"), style = label(12, GColors.TextSecondary))
                }
                if (failed) BasicText(t("Could not load new rates. The kept rates are shown.", "নতুন রেট আনা যায়নি। আগের রেট দেখানো হচ্ছে।"), style = label(12, GColors.AmberText))
                if (WhiteLook.on) {
                    // v0.1.434: a soft blue button with a turning arrow
                    Row(
                        Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(16.dp)).background(WhiteLook.EqSoft).clickable(enabled = !busy) { refresh += 1 },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                    ) {
                        SvgIcon(listOf("M20 11a8 8 0 1 0-2 5.3", "M20 5v6h-6"), 18.dp, WhiteLook.BlueDeep, 1.8f)
                        Box(Modifier.width(8.dp))
                        BasicText(if (busy) t("Loading…", "লোড হচ্ছে…") else t("Refresh rates", "রেট রিফ্রেশ"), style = label(15, WhiteLook.BlueDeep, FontWeight.SemiBold))
                    }
                } else RefButton(if (busy) t("Loading…", "লোড হচ্ছে…") else t("Refresh rates", "রেট রিফ্রেশ"), { refresh += 1 }, enabled = !busy, filled = false)
                BasicText(t("Rates: exchangerate-api.com. They show the market rate, not a bank's selling rate.", "রেট: exchangerate-api.com। এটা বাজারের রেট, ব্যাংকের বিক্রয় রেট নয়।"), style = label(11, GColors.TextSecondary))
            }
        }

        val which = picking
        if (which != null) {
            val codes = remember(r) { if (r == null) Currency.POPULAR else Currency.POPULAR + r.rates.keys.filter { it !in Currency.POPULAR }.sorted() }
            CodePicker(codes, onPick = { code -> if (which == 0) from = code else to = code; picking = null }, onClose = { picking = null })
        }
    }
}

/** v0.1.434: white with a soft shadow in the light look, the raised grey of the dark look otherwise. */
private fun lightBox(shape: androidx.compose.ui.graphics.Shape): Modifier =
    if (WhiteLook.on) Modifier.whiteSoft(shape).clip(shape).background(androidx.compose.ui.graphics.Color(0xFFFFFFFE))
    else Modifier.clip(shape).background(GColors.SurfaceHigh)

@Composable
private fun CodeBox(code: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.height(46.dp).then(lightBox(RoundedCornerShape(14.dp))).clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        BasicText(code, maxLines = 1, style = label(16, GColors.TextPrimary, FontWeight.Bold))
    }
}

/** A list of currency codes with a search box, shown over the tool. */
@Composable
private fun CodePicker(codes: List<String>, onPick: (String) -> Unit, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val shown = if (q.isEmpty()) codes else codes.filter { it.lowercase().contains(q) || (Currency.NAMES[it] ?: "").lowercase().contains(q) }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable(onClick = onClose))
    Column(
        Modifier.fillMaxSize().padding(top = 60.dp).clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(GColors.Surface)
            .clickable(enabled = false) {}.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CatalogSearch(query, { query = it.take(20) }, Modifier.fillMaxWidth(), t("Search a currency", "মুদ্রা খুঁজুন"))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            shown.forEach { code ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onPick(code) }.padding(horizontal = 8.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BasicText(code, modifier = Modifier.width(52.dp), style = label(15, GColors.TextPrimary, FontWeight.Bold))
                    BasicText(Currency.NAMES[code] ?: "", maxLines = 1, style = label(14, GColors.TextSecondary))
                }
            }
        }
        RefButton(t("Close", "বন্ধ করুন"), onClose, filled = false)
    }
}
