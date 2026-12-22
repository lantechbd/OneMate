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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * v0.1.319: the date filter of the History page: All, the last 7, 15 or 30 days, or a range of dates the user picks.
 * No frames or outlines anywhere: the chosen word is amber, the boxes of the date box are plain fills.
 */
internal class HistoryRange {
    /** 0 = all, 7 / 15 / 30 = the last days, -1 = a range picked by the user. */
    var mode by mutableStateOf(0)
    var from by mutableStateOf(0L)
    var to by mutableStateOf(0L)
    var calOpen by mutableStateOf(false)

    private fun dayStart(ms: Long): Calendar = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }

    /** True when an entry made at [created] stays in the list. */
    fun keeps(created: Long, now: Long): Boolean = when {
        mode == 0 -> true
        mode > 0 -> created >= dayStart(now).apply { add(Calendar.DAY_OF_YEAR, -(mode - 1)) }.timeInMillis
        else -> created >= dayStart(from).timeInMillis && created < dayStart(to).apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
    }

    fun customLabel(): String {
        val f = SimpleDateFormat("d MMM", Locale.getDefault())
        return f.format(Date(from)) + " – " + f.format(Date(to))
    }
}

/** The small words between "Synced" and "Clear all". */
@Composable
internal fun HistoryDateWords(range: HistoryRange) {
    val words = listOf(
        0 to t("All", "সব"), 7 to t("7 days", "৭ দিন"), 15 to t("15 days", "১৫ দিন"), 30 to t("30 days", "৩০ দিন"),
        -1 to (if (range.mode == -1) range.customLabel() else t("Custom", "কাস্টম")),
    )
    val hang = with(LocalDensity.current) { 26.dp.roundToPx() }
    Box {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            words.forEach { (mode, text) ->
                val on = range.mode == mode
                BasicText(
                    text, maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .clickable { if (mode == -1) range.calOpen = true else { range.mode = mode; range.calOpen = false } }
                        .padding(horizontal = 5.dp, vertical = 4.dp),
                    style = label(11, if (on) GColors.Amber else GColors.TabText.copy(alpha = 0.7f), if (on) FontWeight.Bold else FontWeight.Medium),
                )
            }
        }
        if (range.calOpen) Popup(
            alignment = Alignment.TopEnd, offset = IntOffset(0, hang),
            onDismissRequest = { range.calOpen = false },
            properties = PopupProperties(focusable = true),
        ) { HistoryDateBox(range) }
    }
}

/** The small box under the row: From and To, and a month to pick days from. */
@Composable
private fun HistoryDateBox(range: HistoryRange) {
    val day = 24L * 3600L * 1000L
    var month by remember { mutableStateOf(Calendar.getInstance().apply { timeInMillis = if (range.mode == -1) range.to else System.currentTimeMillis(); set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis) }
    var pickFrom by remember { mutableStateOf<Long?>(if (range.mode == -1) range.from else null) }
    var pickTo by remember { mutableStateOf<Long?>(if (range.mode == -1) range.to else null) }
    val full = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
    fun startOf(ms: Long): Long = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    fun tap(d: Long) {
        val a = pickFrom
        if (a == null || pickTo != null) { pickFrom = d; pickTo = null; return }
        val lo = minOf(a, d); val hi = maxOf(a, d)
        pickFrom = lo; pickTo = hi
        range.from = lo; range.to = hi; range.mode = -1; range.calOpen = false
    }
    Column(
        Modifier.width(300.dp).clip(RoundedCornerShape(16.dp)).background(GColors.SurfaceHigh).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // From and To: plain fills, the one being picked is a little lighter
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val fromNow = pickFrom == null || pickTo != null
            listOf(t("From", "থেকে") to pickFrom, t("To", "পর্যন্ত") to pickTo).forEachIndexed { i, (name, value) ->
                val active = if (i == 0) fromNow else !fromNow
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (active) GColors.Surface.copy(alpha = 0.9f) else GColors.Surface.copy(alpha = 0.45f)).padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    BasicText(name, style = label(10, GColors.TextSecondary))
                    BasicText(if (value == null) "–" else full.format(Date(value)), maxLines = 1, style = label(13, GColors.TextPrimary, FontWeight.SemiBold))
                }
            }
        }
        // The month, with arrows to older and newer months
        val cal = Calendar.getInstance().apply { timeInMillis = month }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText("‹", modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { month = Calendar.getInstance().apply { timeInMillis = month; add(Calendar.MONTH, -1) }.timeInMillis }.padding(horizontal = 12.dp, vertical = 2.dp), style = label(20, GColors.Amber, FontWeight.Bold))
            BasicText(SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(month)), modifier = Modifier.weight(1f), style = label(14, GColors.TextPrimary, FontWeight.SemiBold).copy(textAlign = TextAlign.Center))
            BasicText("›", modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { month = Calendar.getInstance().apply { timeInMillis = month; add(Calendar.MONTH, 1) }.timeInMillis }.padding(horizontal = 12.dp, vertical = 2.dp), style = label(20, GColors.Amber, FontWeight.Bold))
        }
        Row(Modifier.fillMaxWidth()) {
            "MTWTFSS".forEach { c -> BasicText(c.toString(), modifier = Modifier.weight(1f), style = label(10, GColors.TextSecondary).copy(textAlign = TextAlign.Center)) }
        }
        val offset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val length = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val first = startOf(month)
        for (week in 0 until 6) {
            if (week * 7 - offset >= length) break
            Row(Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val n = week * 7 + col - offset + 1
                    if (n < 1 || n > length) { Spacer(Modifier.weight(1f).height(32.dp)); continue }
                    val ms = Calendar.getInstance().apply { timeInMillis = first; add(Calendar.DAY_OF_MONTH, n - 1) }.timeInMillis
                    val a = pickFrom; val b = pickTo
                    val end = (a != null && startOf(a) == ms) || (b != null && startOf(b) == ms)
                    val inside = a != null && b != null && ms > startOf(a) && ms < startOf(b)
                    Box(
                        Modifier.weight(1f).height(32.dp).padding(1.dp).clip(RoundedCornerShape(if (end) 16.dp else 6.dp))
                            .background(if (end) GColors.Amber else if (inside) GColors.Amber.copy(alpha = 0.22f) else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { tap(ms) },
                        contentAlignment = Alignment.Center,
                    ) { BasicText(n.toString(), style = label(12, if (end) GColors.Ink else GColors.TextPrimary, if (end) FontWeight.Bold else FontWeight.Medium)) }
                }
            }
        }
        BasicText(t("Tap the first day, then the last day", "প্রথম দিন, তারপর শেষ দিন ট্যাপ করুন"), style = label(10, GColors.TextSecondary).copy(textAlign = TextAlign.Center), modifier = Modifier.fillMaxWidth())
    }
}

/** v0.1.380 (sample E80): the date filters of the light look as tabs in one block; the chosen one is blue with a blue line. */
@Composable
internal fun HistoryLightTabs(range: HistoryRange, trailing: (@Composable () -> Unit)? = null) {
    val words = listOf(
        // v0.1.396 (sample E130): no "7 days"; Custom moves left, the sync state stays at the right end
        0 to t("All", "সব"), 15 to t("15 days", "১৫ দিন"), 30 to t("30 days", "৩০ দিন"),
        -1 to (if (range.mode == -1) range.customLabel() else t("Custom", "কাস্টম")),
    )
    // A range of 7 days chosen before v0.1.396 goes back to All, so no hidden filter stays on
    androidx.compose.runtime.SideEffect { if (range.mode == 7) range.mode = 0 }
    val hang = with(LocalDensity.current) { 44.dp.roundToPx() }
    Box(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                .background(HistLight.Block).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            words.forEach { (mode, text) ->
                val on = range.mode == mode
                Box(Modifier.clip(RoundedCornerShape(10.dp)).clickable { if (mode == -1) range.calOpen = true else { range.mode = mode; range.calOpen = false } }) {
                    BasicText(
                        text, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                        style = label(13, if (on) HistLight.Blue else HistLight.Soft, if (on) FontWeight.SemiBold else FontWeight.Medium),
                    )
                    if (on) Box(Modifier.matchParentSize().wrapContentHeight(Alignment.Bottom).padding(start = 6.dp, end = 6.dp, bottom = 4.dp).height(2.5.dp).clip(RoundedCornerShape(2.dp)).background(HistLight.Line))
                }
            }
            // v0.1.388: what the caller puts at the right end of the row (the sync state of the History page)
            if (trailing != null) {
                Spacer(Modifier.weight(1f))
                trailing()
            }
        }
        if (range.calOpen) Popup(
            alignment = Alignment.TopEnd, offset = IntOffset(0, hang),
            onDismissRequest = { range.calOpen = false },
            properties = PopupProperties(focusable = true),
        ) { HistoryDateBox(range) }
    }
}
