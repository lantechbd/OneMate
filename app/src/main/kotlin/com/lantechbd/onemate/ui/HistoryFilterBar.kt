package com.lantechbd.onemate.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.Features
import com.lantechbd.onemate.engine.HistoryFilter
import com.lantechbd.onemate.engine.HistoryFilter.Field
import com.lantechbd.onemate.engine.HistoryFilter.Kind
import com.lantechbd.onemate.engine.HistoryFilter.Query
import com.lantechbd.onemate.engine.HistoryFilter.Sort
import java.text.DecimalFormat

/**
 * The filter bar at the top of the History page: one search box and a panel with the other filters
 * (what to search in, dates, amounts, kind of line, order). [count] and [total] describe what is listed now.
 */
@Composable
internal fun HistoryFilterBar(query: Query, onQuery: (Query) -> Unit, count: Int, total: Double, counted: Int, loading: Boolean) {
    var open by remember { mutableStateOf(false) }
    var preset by remember { mutableStateOf(-1) }
    var minText by remember { mutableStateOf("") }
    var maxText by remember { mutableStateOf("") }
    val locked = !Features.allowed(Features.HISTORY_FILTER)
    val shape = RoundedCornerShape(14.dp)
    val ring = GColors.TextSecondary.copy(alpha = 0.5f)
    fun clearAll() { preset = -1; minText = ""; maxText = ""; onQuery(Query()) }

    Column(Modifier.fillMaxWidth().background(GColors.Background), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (locked) {
                BasicText(
                    t("History filter is a premium feature", "হিস্টোরি ফিল্টার প্রিমিয়াম ফিচার"),
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                    style = TextStyle(color = GColors.AmberText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                )
            } else {
                // v0.1.392: a tap anywhere on the box opens the field
                val req = remember { androidx.compose.ui.focus.FocusRequester() }
                Box(
                    Modifier.weight(1f).height(44.dp).clip(shape).background(GColors.SurfaceHigh).focusOnTap(req).padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicTextField(
                        value = query.text, onValueChange = { onQuery(query.copy(text = it)) }, singleLine = true,
                        textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp, fontFamily = InterFamily),
                        cursorBrush = SolidColor(GColors.Amber),
                        modifier = Modifier.fillMaxWidth().focusRequester(req),
                        decorationBox = { inner ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) {
                                    if (query.text.isEmpty()) {
                                        BasicText(
                                            t("Name, sub-name, place or date (25/11/2026)", "নাম, সাবনাম, জায়গা বা তারিখ (২৫/১১/২০২৬)"), maxLines = 1,
                                            style = TextStyle(color = GColors.TextSecondary.copy(alpha = 0.7f), fontSize = 14.sp, fontFamily = InterFamily),
                                        )
                                    }
                                    inner()
                                }
                                if (query.text.isNotEmpty()) {
                                    Box(Modifier.size(28.dp).clip(CircleShape).clickable { onQuery(query.copy(text = "")) }, contentAlignment = Alignment.Center) {
                                        SvgIcon(Icons.Close, 16.dp, GColors.TextSecondary, 2f)
                                    }
                                }
                            }
                        },
                    )
                }
                val others = query.copy(text = "").active
                Box(
                    Modifier.size(44.dp).clip(shape).background(if (open) AccentFill else GColors.Surface)
                        .then(if (open) Modifier else Modifier.border(1.5.dp, if (others) GColors.Amber else Color.Transparent, shape))
                        .clickable { open = !open },
                    contentAlignment = Alignment.Center,
                ) {
                    // Funnel icon
                    SvgIcon(listOf("M4 5h16l-6 8v6l-4-2v-4z"), 22.dp, if (open) AccentInk else GColors.AmberText, 2f)
                }
            }
        }
        if (query.active && !locked) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val df = DecimalFormat("#,##0.##")
                val sum = if (counted > 0) "  ·  " + t("Total ", "মোট ") + df.format(total) else ""
                BasicText(
                    if (loading) t("Searching…", "খোঁজা হচ্ছে…") else "$count " + t("lines", "টি লাইন") + sum,
                    modifier = Modifier.weight(1f),
                    style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily),
                )
                ToolPill(t("Clear filters", "ফিল্টার মুছুন")) { clearAll() }
            }
        }
        if (open && !locked) {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 270.dp).clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(10.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterGroup(t("Search in", "কোথায় খুঁজবে")) {
                    listOf(
                        Field.ALL to t("All", "সব"), Field.NAME to t("Name", "নাম"), Field.SUBNAME to t("Sub-name", "সাবনাম"),
                        Field.PLACE to t("Place", "জায়গা"), Field.EXPRESSION to t("Calculation", "হিসাব"),
                    ).forEach { (f, label) -> ToolChoice(label, query.scope == f) { onQuery(query.copy(scope = f)) } }
                }
                FilterGroup(t("Date", "তারিখ")) {
                    val names = listOf(t("Today", "আজ"), t("7 days", "৭ দিন"), t("This month", "এই মাস"), t("This year", "এই বছর"))
                    names.forEachIndexed { i, label ->
                        ToolChoice(label, preset == i) {
                            val r = HistoryFilter.preset(i, System.currentTimeMillis())
                            preset = i
                            onQuery(query.copy(fromMs = r[0], toMs = r[1]))
                        }
                    }
                    ToolChoice(t("Any time", "সব সময়"), preset == -1 && query.fromMs == 0L) { preset = -1; onQuery(query.copy(fromMs = 0L, toMs = Long.MAX_VALUE)) }
                }
                FilterGroup(t("Amount", "অঙ্ক")) {
                    AmountBox(minText, t("From", "থেকে")) { minText = it; onQuery(query.copy(min = HistoryFilter.valueOf(it))) }
                    AmountBox(maxText, t("To", "পর্যন্ত")) { maxText = it; onQuery(query.copy(max = HistoryFilter.valueOf(it))) }
                }
                FilterGroup(t("Lines", "লাইন")) {
                    listOf(Kind.ALL to t("All", "সব"), Kind.STARRED to t("Starred", "স্টার"), Kind.PINNED to t("Pinned", "পিন"), Kind.LOCKED to t("Locked", "লক"))
                        .forEach { (k, label) -> ToolChoice(label, query.kind == k) { onQuery(query.copy(kind = k)) } }
                }
                FilterGroup(t("Order", "সাজানো")) {
                    listOf(
                        Sort.NEWEST to t("Newest first", "নতুন আগে"), Sort.OLDEST to t("Oldest first", "পুরোনো আগে"),
                        Sort.LARGEST to t("Largest", "বড় অঙ্ক"), Sort.SMALLEST to t("Smallest", "ছোট অঙ্ক"),
                    ).forEach { (s, label) -> ToolChoice(label, query.sort == s) { onQuery(query.copy(sort = s)) } }
                }
            }
        }
    }
}

/** A titled row of small choices that can slide sideways. */
@Composable
private fun FilterGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BasicText(title, style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
        Row(Modifier.wheelArea(sideways = true).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { content() }
    }
}

@Composable
private fun AmountBox(value: String, hint: String, onChange: (String) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    // v0.1.333: the digits come from the tools' keypad
    val pad = rememberNumberPad()
    val clean: (String) -> Unit = { onChange(it.filter { c -> c.isDigit() || c == '.' || c == '-' }.take(14)) }
    NumberPadHost(pad, true, value, clean, allowDot = true, signed = true)
    Box(Modifier.size(width = 120.dp, height = 34.dp).clip(shape).background(GColors.SurfaceHigh).padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
        BasicTextField(
            value = value, onValueChange = clean, singleLine = true, readOnly = true,
            modifier = Modifier.numberPadFocus(pad, true),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontFamily = InterFamily),
            cursorBrush = SolidColor(GColors.Amber),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) BasicText(hint, style = TextStyle(color = GColors.TextSecondary.copy(alpha = 0.7f), fontSize = 14.sp, fontFamily = InterFamily))
                    inner()
                }
            },
        )
    }
}
