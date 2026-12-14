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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.EqResult
import com.lantechbd.onemate.engine.EqRow

/** Splits an answer name such as "run time (hours)" into the name and the unit written in its brackets. */
internal fun splitRowLabel(label: String): Pair<String, String> {
    val open = label.lastIndexOf(" (")
    return if (open > 0 && label.endsWith(")")) label.substring(0, open) to label.substring(open + 2, label.length - 1) else label to ""
}

/** A number of hours as days, hours and minutes ("1 d 12 h 50 min"), or null when it is not a usable number. */
internal fun hoursAsDuration(text: String?): String? {
    val hours = text?.replace(TOOL_MINUS, "-")?.toDoubleOrNull() ?: return null
    if (hours.isNaN() || hours <= 0.0 || hours > 1.0e6) return null
    val minutes = Math.round(hours * 60.0)
    val d = minutes / 1440
    val h = (minutes % 1440) / 60
    val m = minutes % 60
    val parts = ArrayList<String>()
    if (d > 0) parts.add(d.toString() + " " + t("d", "দিন"))
    if (h > 0) parts.add(h.toString() + " " + t("h", "ঘ"))
    if (m > 0 || parts.isEmpty()) parts.add(m.toString() + " " + t("min", "মি"))
    return "≈ " + parts.joinToString(" ")
}

/**
 * The answer card of a typed-number tool (v0.1.222): a RESULT badge with the name of the main answer, the main answer
 * in large amber digits, an optional extra part of the tool ([extra]) and the other answers under a thin line.
 * Short answers stand side by side; long ones keep the old one-per-line look. A tap on a real number sends it to
 * the calculator through [onUse]. [mainOverride] replaces the shown text and unit of the main answer.
 */
@Composable
internal fun ToolResultCard(
    kind: ToolKind, result: EqResult, onUse: (String) -> Unit,
    mainOverride: Pair<String, String>? = null,
    headerEnd: (@Composable () -> Unit)? = null,
    extra: (@Composable () -> Unit)? = null,
) {
    val rows = result.rows
    if (rows.isEmpty()) return
    val wanted = kind.mainRow
    val found = if (wanted == null) 0 else rows.indexOfFirst { it.label.startsWith(wanted) }
    val mainIndex = if (found < 0) 0 else found
    val main = rows[mainIndex]
    val others = rows.filterIndexed { i, _ -> i != mainIndex }
    val parts = splitRowLabel(main.label)
    val mainText = mainOverride?.first ?: main.text
    val mainUnit = mainOverride?.second ?: parts.second
    val amber = GColors.AmberText
    Column(
        Modifier.fillMaxWidth().toolCardShadow(RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(GColors.Surface).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.clip(RoundedCornerShape(6.dp)).background(GColors.Amber).padding(horizontal = 8.dp, vertical = 3.dp)) {
                BasicText(t("RESULT", "ফলাফল"), style = TextStyle(color = GColors.Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, fontFamily = InterFamily))
            }
            BasicText(
                parts.first.uppercase(), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TextStyle(color = GColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, fontFamily = InterFamily),
            )
            headerEnd?.invoke()
        }
        val numeric = main.numeric
        if (numeric == null && mainText.length > 24) {
            // A long answer that is only text is written whole, never cut short
            BasicText(mainText, style = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
        } else {
            Row(
                Modifier.fillMaxWidth().then(
                    if (numeric != null) Modifier.clickable { onUse(if (numeric.startsWith(TOOL_MINUS)) "($numeric)" else numeric) } else Modifier,
                ),
                verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val len = mainText.length
                val size = if (len > 20) 20 else if (len > 14) 26 else if (len > 10) 32 else 40
                BasicText(mainText, maxLines = 2, style = TextStyle(color = amber, fontSize = size.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
                if (mainUnit.isNotEmpty()) {
                    BasicText(mainUnit, modifier = Modifier.padding(bottom = 5.dp), maxLines = 1, style = TextStyle(color = amber, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                }
                // A time in hours is also written as days, hours and minutes
                val duration = if (mainOverride == null && (parts.second == "hours" || parts.second == "h")) hoursAsDuration(numeric) else null
                if (duration != null) {
                    Spacer(Modifier.weight(1f))
                    BasicText(duration, modifier = Modifier.padding(bottom = 6.dp), maxLines = 1, style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily))
                }
            }
        }
        extra?.invoke()
        if (others.isNotEmpty()) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(GColors.TextSecondary.copy(alpha = 0.25f)))
            val short = others.all { it.text.length <= 9 }
            if (short && others.size <= 8) {
                // Up to four short answers stand in one row; more of them go three to a row
                val perRow = if (others.size <= 4) others.size else 3
                others.chunked(perRow).forEach { line ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        line.forEach { row -> ToolResultCell(row, onUse, Modifier.weight(1f)) }
                        repeat(perRow - line.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else {
                others.forEach { row -> ToolResultLine(row, onUse) }
            }
        }
    }
}

/** One small answer of the card: the name above, the number with its unit under it. */
@Composable
private fun ToolResultCell(row: EqRow, onUse: (String) -> Unit, modifier: Modifier) {
    val parts = splitRowLabel(row.label)
    val numeric = row.numeric
    Column(
        modifier.then(if (numeric != null) Modifier.clickable { onUse(if (numeric.startsWith(TOOL_MINUS)) "($numeric)" else numeric) } else Modifier)
            .padding(vertical = 2.dp),
    ) {
        BasicText(parts.first, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = GColors.TextSecondary, fontSize = 10.sp, fontFamily = InterFamily))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            BasicText(row.text, maxLines = 1, style = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            if (parts.second.isNotEmpty()) {
                BasicText(parts.second, modifier = Modifier.padding(bottom = 1.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = GColors.TextSecondary, fontSize = 10.sp, fontFamily = InterFamily))
            }
        }
    }
}
