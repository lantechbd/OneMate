package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.MouseTuning

// ---------------------------------------------------------------------------------------------
// The parts of the Settings page: every setting is described once as a row, and the three looks
// of the page (list, tabs, fold) draw the same rows
// ---------------------------------------------------------------------------------------------

/** A name in both languages: shown in the chosen one, searched in both. */
internal class Words(val en: String, val bn: String) {
    val text: String get() = t(en, bn)
}

/** One setting (or one line of a group). */
internal sealed class SetRow(val id: String, val name: Words?) {
    /** On or off. */
    class Toggle(id: String, name: Words, val on: Boolean, val note: String? = null, val set: (Boolean) -> Unit) : SetRow(id, name)

    /** A few choices side by side. */
    class Options(id: String, name: Words, val options: List<String>, val chosen: Int, val note: String? = null, val select: (Int) -> Unit) : SetRow(id, name)

    /** A 0-100 % bar. */
    class Bar(id: String, name: Words, val percent: Float, val change: (Float) -> Unit, val save: () -> Unit, val note: String? = null) : SetRow(id, name)

    /** A line that shows the value; a tap opens the choices. */
    class Pick(id: String, name: Words, val value: String, val note: String? = null, val content: @Composable () -> Unit) : SetRow(id, name)

    /** Pictures or colours that are always shown (in the Tabs look they open from a line). */
    class Block(id: String, name: Words, val value: String, val note: String? = null, val dot: Color? = null, val content: @Composable () -> Unit) : SetRow(id, name)

    /** A line that does something. */
    class Action(id: String, name: Words, val danger: Boolean = false, val enabled: Boolean = true, val run: () -> Unit) : SetRow(id, name)

    /** An explanation. */
    class Info(id: String, val text: String) : SetRow(id, null)

    /** Anything else, shown as it is in every look. */
    class Custom(id: String, name: Words, val content: @Composable () -> Unit) : SetRow(id, name)
}

/** True for the rows whose choices open in the sheet of the Tabs look. */
internal fun SetRow.opensSheet(): Boolean = this is SetRow.Options || this is SetRow.Bar || this is SetRow.Pick || this is SetRow.Block

internal class SetSection(val title: Words?, val rows: List<SetRow>)

/** One group of settings: its name, a line that tells the current values, its picture and its Reset button. */
internal class SetGroup(
    val id: String, val title: Words, val summary: String, val icon: List<String>, val color: Color,
    val reset: (() -> Unit)?, val sections: List<SetSection>,
) {
    val rows: List<SetRow> get() = sections.flatMap { it.rows }
}

/**
 * How the rows are drawn now. [short] = one line per setting, whose choices open in a sheet; [open] is the row whose choices
 * are open and [info] the row whose explanation is open.
 */
internal class RowLook(val short: Boolean, val open: String?, val info: String?, val onOpen: (String) -> Unit, val onInfo: (String) -> Unit)

internal object SettingsIcons {
    val Look = listOf(
        "M12 3a9 9 0 1 0 0 18c1.4 0 2-.8 2-1.7 0-1.4-1.2-1.6-1.2-2.7 0-.8.7-1.5 1.6-1.5H17a4 4 0 0 0 4-4c0-4.5-4-8.1-9-8.1z",
        "M7.5 11h.01", "M10 7.2h.01", "M14.6 7.2h.01",
    )
    val Keypad = listOf(
        "M4 3h5a1 1 0 0 1 1 1v5a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z", "M15 3h5a1 1 0 0 1 1 1v5a1 1 0 0 1-1 1h-5a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z",
        "M4 14h5a1 1 0 0 1 1 1v5a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1v-5a1 1 0 0 1 1-1z", "M15 14h5a1 1 0 0 1 1 1v5a1 1 0 0 1-1 1h-5a1 1 0 0 1-1-1v-5a1 1 0 0 1 1-1z",
    )
    val Measure = listOf("M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z", "M12 3v4M12 17v4M3 12h4M17 12h4")
    val Mouse = listOf("M12 3a6 6 0 0 1 6 6v6a6 6 0 0 1-12 0V9a6 6 0 0 1 6-6z", "M12 7v4")
    val Results = listOf("M5 9h14", "M5 15h14")
    val Stamp = listOf("M9 13c0-2-2-3-2-5.5a5 5 0 0 1 10 0C17 10 15 11 15 13z", "M4 17v-2a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v2z", "M5 21h14")
    val Pages = listOf("M7 3h10a3 3 0 0 1 3 3v12a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V6a3 3 0 0 1 3-3z", "M4 8h16")
    val Cloud = listOf("M7 18a4.5 4.5 0 0 1-.5-9A6 6 0 0 1 18 10a4 4 0 0 1-.5 8z")
    val Next = listOf("M9 6l6 6-6 6")
    val Down = listOf("M6 9l6 6 6-6")
    val Up = listOf("M6 15l6-6 6 6")
}

/** The coloured square with the picture of a group. */
@Composable
internal fun GroupTile(group: SetGroup, side: Int = 38) {
    Box(
        Modifier.size(side.dp).clip(RoundedCornerShape(12.dp)).background(group.color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) { SvgIcon(group.icon, (side * 0.53f).dp, group.color, 1.8f) }
}

/** The small amber heading above a card. */
@Composable
internal fun SectionCaption(text: String) {
    BasicText(
        text.uppercase(), modifier = Modifier.padding(start = 6.dp, top = 6.dp),
        style = TextStyle(color = GColors.AmberText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily, letterSpacing = 0.8.sp),
    )
}

/** A rounded card that holds rows. */
@Composable
internal fun SettingsCard(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(GColors.Surface).padding(vertical = 2.dp)) { content() }
}

/** The thin line between two rows. */
@Composable
internal fun RowDivider() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(GColors.TextSecondary.copy(alpha = 0.16f)))
}

@Composable
private fun RowNote(text: String) {
    BasicText(text, modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp), style = label(12, GColors.TextSecondary))
}

/** The small round "i" that opens the explanation of a row. */
@Composable
private fun InfoDot(on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(22.dp).clip(CircleShape).background(if (on) GColors.Amber else GColors.SurfaceHigh).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { BasicText("i", style = label(13, if (on) GColors.Ink else GColors.AmberText, FontWeight.SemiBold)) }
}

/** An on/off switch picture; the whole row is the button. */
@Composable
internal fun SettingSwitch(on: Boolean) {
    Box(
        Modifier.width(44.dp).height(26.dp).clip(RoundedCornerShape(13.dp)).background(if (on) GColors.Amber else GColors.SurfaceHigh).padding(3.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) { Box(Modifier.size(20.dp).clip(CircleShape).background(if (on) GColors.Ink else GColors.TextSecondary)) }
}

/** A few choices side by side in one bar; a longer name gets more room. */
@Composable
internal fun Segmented(options: List<String>, chosen: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(GColors.Background).padding(3.dp)) {
        options.forEachIndexed { i, text ->
            val here = i == chosen
            Box(
                Modifier.weight(text.length.coerceAtLeast(6).toFloat()).height(34.dp).clip(RoundedCornerShape(9.dp))
                    .background(if (here) AccentFill else Color.Transparent).clickable { onSelect(i) }.padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center,
            ) { BasicText(text, maxLines = 1, style = label(13, if (here) GColors.Ink else GColors.TextSecondary, FontWeight.SemiBold)) }
        }
    }
}

/** A list of choices, one per line (used where there are many, and in the sheet). */
@Composable
internal fun ChoiceList(options: List<String>, chosen: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().heightIn(max = 330.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { i, text ->
            val here = i == chosen
            Row(
                Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp)).background(if (here) AccentFill else GColors.SurfaceHigh)
                    .clickable { onSelect(i) }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) { BasicText(text, maxLines = 1, style = label(14, if (here) AccentInk else GColors.TextPrimary, FontWeight.SemiBold)) }
        }
    }
}

/** The name of a setting with its "i", and the current value at the right when there is one. */
@Composable
private fun NameLine(name: String, value: String?, note: String?, infoOpen: Boolean, onInfo: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(name, modifier = Modifier.weight(1f, fill = false), style = label(14, GColors.TextPrimary, FontWeight.Medium))
            if (note != null) InfoDot(infoOpen, onInfo)
        }
        if (value != null) {
            BasicText(value, modifier = Modifier.widthIn(max = 160.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(13, GColors.AmberText, FontWeight.SemiBold))
        }
    }
}

/** A line with a name, the current value and an arrow. */
@Composable
private fun ValueLine(name: String, value: String, arrow: List<String>, dot: Color? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 50.dp).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BasicText(name, modifier = Modifier.weight(1f), style = label(14, GColors.TextPrimary, FontWeight.Medium))
        if (dot != null) Box(Modifier.size(16.dp).clip(CircleShape).background(dot))
        if (value.isNotEmpty()) {
            BasicText(value, modifier = Modifier.widthIn(max = 150.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(13, GColors.TextSecondary))
        }
        SvgIcon(arrow, 16.dp, GColors.TextSecondary, 2f)
    }
}

/** Draws one row in the way [look] asks for. */
@Composable
internal fun SettingRow(row: SetRow, look: RowLook) {
    val name = row.name?.text.orEmpty()
    val info = look.info == row.id
    val flipInfo = { look.onInfo(row.id) }
    when (row) {
        is SetRow.Toggle -> Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 50.dp).clickable { row.set(!row.on) }.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicText(name, modifier = Modifier.weight(1f, fill = false), style = label(14, GColors.TextPrimary, FontWeight.Medium))
                    if (row.note != null) InfoDot(info, flipInfo)
                }
                SettingSwitch(row.on)
            }
            if (info && row.note != null) RowNote(row.note)
        }
        is SetRow.Options -> if (look.short) {
            ValueLine(name, row.options.getOrElse(row.chosen) { "" }, SettingsIcons.Next) { look.onOpen(row.id) }
        } else {
            Column(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    NameLine(name, null, row.note, info, flipInfo)
                    Segmented(row.options, row.chosen, row.select)
                }
                if (info && row.note != null) RowNote(row.note)
            }
        }
        is SetRow.Bar -> if (look.short) {
            ValueLine(name, MouseTuning.percentText(row.percent), SettingsIcons.Next) { look.onOpen(row.id) }
        } else {
            Column(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    NameLine(name, MouseTuning.percentText(row.percent), row.note, info, flipInfo)
                    DragBar(row.percent / 100f, { row.change(MouseTuning.snap(it * 100f)) }, row.save, tick = MouseTuning.DEFAULT / 100f)
                }
                if (info && row.note != null) RowNote(row.note)
            }
        }
        is SetRow.Pick -> if (look.short) {
            ValueLine(name, row.value, SettingsIcons.Next) { look.onOpen(row.id) }
        } else {
            val open = look.open == row.id
            Column(Modifier.fillMaxWidth()) {
                ValueLine(name, row.value, if (open) SettingsIcons.Up else SettingsIcons.Down) { look.onOpen(row.id) }
                if (open) {
                    Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.content()
                        if (row.note != null) BasicText(row.note, style = label(12, GColors.TextSecondary))
                    }
                }
            }
        }
        is SetRow.Block -> if (look.short) {
            ValueLine(name, row.value, SettingsIcons.Next, row.dot) { look.onOpen(row.id) }
        } else {
            Column(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NameLine(name, row.value.takeIf { it.isNotEmpty() }, row.note, info, flipInfo)
                    row.content()
                }
                if (info && row.note != null) RowNote(row.note)
            }
        }
        is SetRow.Action -> Row(
            Modifier.fillMaxWidth().heightIn(min = 50.dp).alpha(if (row.enabled) 1f else 0.35f).clickable(enabled = row.enabled, onClick = row.run).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(name, modifier = Modifier.weight(1f), style = label(14, if (row.danger) GColors.Give else GColors.AmberText, FontWeight.SemiBold))
            SvgIcon(SettingsIcons.Next, 16.dp, GColors.TextSecondary, 2f)
        }
        is SetRow.Info -> BasicText(row.text, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), style = label(13, GColors.TextSecondary))
        is SetRow.Custom -> Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) { row.content() }
    }
}

/** All sections of a group. With [boxed] every section stands in its own card. */
@Composable
internal fun SettingSections(group: SetGroup, look: RowLook, boxed: Boolean) {
    group.sections.forEach { section ->
        key(group.id, section.title?.en) {
            if (section.title != null) SectionCaption(section.title.text)
            if (boxed) SettingsCard { SectionRows(section, look) } else Column(Modifier.fillMaxWidth()) { SectionRows(section, look) }
        }
    }
}

@Composable
private fun SectionRows(section: SetSection, look: RowLook) {
    section.rows.forEachIndexed { i, row ->
        key(row.id) {
            if (i > 0) RowDivider()
            SettingRow(row, look)
        }
    }
}

/** The search box at the top of the Settings page. */
@Composable
internal fun SettingsSearchBox(value: String, onChange: (String) -> Unit) {
    // v0.1.392: a tap anywhere on the box opens the field
    val req = androidx.compose.runtime.remember { androidx.compose.ui.focus.FocusRequester() }
    Row(
        Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(GColors.Surface).focusOnTap(req).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SvgIcon(Icons.Search, 18.dp, GColors.TextSecondary, 1.8f)
        BasicTextField(
            value = value, onValueChange = onChange, singleLine = true,
            textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontFamily = InterFamily),
            cursorBrush = SolidColor(GColors.Amber),
            modifier = Modifier.weight(1f).focusRequester(req),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) BasicText(t("Search a setting", "সেটিং খুঁজুন"), style = label(15, GColors.TextSecondary))
                    inner()
                }
            },
        )
        if (value.isNotEmpty()) {
            Box(Modifier.size(28.dp).clip(CircleShape).clickable { onChange("") }, contentAlignment = Alignment.Center) {
                SvgIcon(Icons.Close, 14.dp, GColors.TextSecondary, 2.2f)
            }
        }
    }
}
