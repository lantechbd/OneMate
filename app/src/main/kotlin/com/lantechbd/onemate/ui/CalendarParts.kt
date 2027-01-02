package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import com.lantechbd.onemate.data.CalendarStore
import com.lantechbd.onemate.engine.CalendarMath
import com.lantechbd.onemate.engine.EverydayMath
import java.time.LocalDate
import java.time.YearMonth

// ---------------------------------------------------------------------------------------------
// v0.1.451: the words, colours and small parts of the calendar page
// ---------------------------------------------------------------------------------------------

/** Dates and times as words. [bn] chooses Bangla; the reminders use it too, so it is passed in. */
internal object CalText {
    private val MONTHS_EN = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    private val MONTHS_BN = listOf("জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর")
    private val DAYS_EN = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    private val DAYS_BN = listOf("সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার", "রবিবার")
    private val SHORT_BN = listOf("সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি", "রবি")
    private val TINY_BN = listOf("সো", "ম", "বু", "বৃ", "শু", "শ", "র")
    private val HIJRI_EN = listOf("Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Awwal", "Jumada al-Thani", "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhu al-Qadah", "Dhu al-Hijjah")
    private val HIJRI_BN = listOf("মুহাররম", "সফর", "রবিউল আউয়াল", "রবিউস সানি", "জমাদিউল আউয়াল", "জমাদিউস সানি", "রজব", "শাবান", "রমজান", "শাওয়াল", "জিলকদ", "জিলহজ")

    private fun swap(s: String, zero: Char): String = s.map { if (it in '0'..'9') zero + (it - '0') else it }.joinToString("")
    fun bnDigits(n: Int): String = swap(n.toString(), '০')
    fun arDigits(n: Int): String = swap(n.toString(), '٠')
    fun num(n: Int, bn: Boolean): String = if (bn) bnDigits(n) else n.toString()

    /** [month] 1 to 12. */
    fun month(month: Int, bn: Boolean): String = (if (bn) MONTHS_BN else MONTHS_EN)[month - 1]
    fun months(bn: Boolean): List<String> = if (bn) MONTHS_BN else MONTHS_EN
    fun banglaMonths(bn: Boolean): List<String> = if (bn) EverydayMath.BANGLA_MONTHS_BN else EverydayMath.BANGLA_MONTHS_EN
    fun hijriMonths(bn: Boolean): List<String> = if (bn) HIJRI_BN else HIJRI_EN

    /** [day] 1 Monday to 7 Sunday. */
    fun dayName(day: Int, bn: Boolean): String = (if (bn) DAYS_BN else DAYS_EN)[day - 1]
    fun dayShort(day: Int, bn: Boolean): String = if (bn) SHORT_BN[day - 1] else DAYS_EN[day - 1].take(3)
    fun dayTiny(day: Int, bn: Boolean): String = if (bn) TINY_BN[day - 1] else DAYS_EN[day - 1].take(1)

    fun dateLong(d: LocalDate, bn: Boolean): String = dayName(d.dayOfWeek.value, bn) + ", " + dateOnly(d, bn)
    fun dateOnly(d: LocalDate, bn: Boolean): String = num(d.dayOfMonth, bn) + " " + month(d.monthValue, bn) + " " + num(d.year, bn)
    fun dateBox(d: LocalDate, bn: Boolean): String = num(d.dayOfMonth, bn) + " " + (if (bn) month(d.monthValue, true) else month(d.monthValue, false).take(3)) + " " + num(d.year, bn)
    fun dayLine(d: LocalDate, bn: Boolean): String = dayShort(d.dayOfWeek.value, bn) + ", " + num(d.dayOfMonth, bn) + " " + (if (bn) month(d.monthValue, true) else month(d.monthValue, false).take(3))

    /** The Bangla date is always in Bangla letters, as on a printed calendar. */
    fun bangla(d: LocalDate): String = EverydayMath.bangla(d).let { bnDigits(it.day) + " " + EverydayMath.BANGLA_MONTHS_BN[it.month] + " " + bnDigits(it.year) }
    fun hijri(d: LocalDate, shift: Int, bn: Boolean): String? = CalendarMath.hijri(d, shift)?.let { num(it.day, bn) + " " + hijriMonths(bn)[it.month] + " " + num(it.year, bn) }

    fun time(minute: Int, bn: Boolean): String {
        val h = minute / 60
        val m = minute % 60
        val text = (if (h % 12 == 0) 12 else h % 12).toString() + ":" + m.toString().padStart(2, '0')
        return (if (bn) swap(text, '০') else text) + if (h < 12) " AM" else " PM"
    }

    /** How far a day is from today. */
    fun away(days: Long, bn: Boolean): String {
        val n = num(Math.abs(days).toInt(), bn)
        return when {
            days == 0L -> if (bn) "আজ" else "today"
            days == 1L -> if (bn) "কাল" else "tomorrow"
            days == -1L -> if (bn) "গতকাল" else "yesterday"
            days > 0L -> if (bn) "$n দিন পরে" else "in $n days"
            else -> if (bn) "$n দিন আগে" else "$n days ago"
        }
    }
}

/** The language of the page now (the globe in the header can change it for this page). */
internal val calBn: Boolean get() = UiSettings.shownBangla

/** The colours of the page, for the light look and for the dark ones. */
internal object CalInk {
    private val light: Boolean get() = WhiteLook.on
    val green: Color get() = if (light) Color(0xFF1E8E3E) else Color(0xFF7BD194)
    val violet: Color get() = if (light) Color(0xFF7C4DDB) else Color(0xFFBDA2FF)
    val red: Color get() = if (light) Color(0xFFD93025) else Color(0xFFFF8A80)
    val muted: Color get() = if (light) Color(0xFF7A808A) else GColors.TextSecondary
    val line: Color get() = if (light) Color(0xFFEEF0F3) else GColors.TextSecondary.copy(alpha = 0.2f)
    val card: Color get() = if (light) Color(0xFFFFFFFE) else GColors.SurfaceHigh
    val accent: Color get() = if (light) WhiteLook.BlueDeep else GColors.AmberText
    val today: Color get() = if (light) WhiteLook.BlueDeep else GColors.Amber
    val onToday: Color get() = if (light) Color.White else GColors.Ink
    val picked: Color get() = if (light) WhiteLook.EqSoft else GColors.Surface
    val holiday: Color get() = if (light) Color(0xFFFDE7E5) else Color(0xFF5A2A28)

    /** The six colours an entry can have. */
    val entry: List<Color> get() = listOf(
        if (light) Color(0xFF2F6FDB) else Color(0xFF8AB4F8), green, if (light) Color(0xFFE08600) else Color(0xFFFFB74D), red, violet,
        if (light) Color(0xFF0E9F8E) else Color(0xFF5ED3C4),
    )
}

/** The icons of the page (24 x 24 grid). */
internal object CalIcons {
    val left = listOf("M15 6l-6 6 6 6")
    val right = listOf("M9 6l6 6-6 6")
    val down = listOf("M7 10l5 5 5-5")
    val plus = listOf("M12 5v14M5 12h14")
    val tick = listOf("M5 12.5l4.5 4.5L19 7.5")
    val calendar = listOf("M4 6h16v14H4z", "M4 11h16M8 3v5M16 3v5")
    val goTo = listOf("M4 6h16v14H4z", "M4 11h16M8 3v5M16 3v5", "M9 15.5h6", "M12.5 13l2.5 2.5-2.5 2.5")
    val swap = listOf("M7 7h13M16 3l4 4-4 4M17 17H4M8 13l-4 4 4 4")
    val sliders = listOf("M4 7h9M17 7h3M4 17h3M11 17h9", "M15 5a2 2 0 1 0 .01 0", "M9 15a2 2 0 1 0 .01 0")
    val moon = listOf("M20 14.5A8.5 8.5 0 1 1 9.5 4a7 7 0 0 0 10.5 10.5z")
    val flag = listOf("M6 21V4", "M6 5h12l-3 4 3 4H6")
    val bell = listOf("M6 16v-5a6 6 0 0 1 12 0v5l2 2H4z", "M10 21h4")
    val bin = listOf("M5 7h14M10 4h4M7 7l1 13h8l1-13")
    val save = listOf("M12 4v11", "M7 11l5 5 5-5", "M5 20h14")
    val load = listOf("M12 16V5", "M7 9l5-5 5 5", "M5 20h14")
    private val clock = listOf("M12 3a9 9 0 1 0 .01 0", "M12 7v5l3 2")
    private val cake = listOf("M4 20h16v-7a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2z", "M4 16c2 1.5 4-1.5 8 0s6-1.5 8 0", "M12 11V8M12 4.5v.5")
    private val bill = listOf("M6 3h12v18l-3-2-3 2-3-2-3 2z", "M9 8h6M9 12h6")
    val note = listOf("M5 4h14v16H5z", "M9 9h6M9 13h6")
    val age: List<String> get() = cake

    /** By the type of an entry. */
    fun type(type: Int): List<String> = when (type) { 1 -> cake; 2 -> bill; 3 -> tick; 4 -> note; else -> clock }
}

@Composable
internal fun CalTxt(
    text: String, size: Int = 14, color: Color = GColors.TextPrimary, weight: FontWeight = FontWeight.Normal, modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start, lines: Int = Int.MAX_VALUE,
) {
    BasicText(
        text, modifier = modifier, maxLines = lines, overflow = TextOverflow.Ellipsis,
        style = TextStyle(color = color, fontSize = size.sp, fontWeight = weight, fontFamily = InterFamily, textAlign = align),
    )
}

/** A white box with a soft shadow in the light look, a plain filled box in the others. */
@Composable
internal fun Modifier.calBox(shape: Shape): Modifier =
    (if (WhiteLook.on) this.whiteSoft(shape) else this).clip(shape).background(CalInk.card)

@Composable
internal fun CalCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().calBox(RoundedCornerShape(18.dp)).padding(12.dp), content = content)
}

/** The soft blue button of the design rules; with an [icon] and no [label] it is a small square. */
@Composable
internal fun CalButton(label: String, modifier: Modifier = Modifier, icon: List<String>? = null, height: Int = 34, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier.height(height.dp).then(if (label.isEmpty()) Modifier.width(height.dp) else Modifier)
            .then(if (WhiteLook.on) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(AccentFill).clickable(onClick = onClick)
            .then(if (label.isEmpty()) Modifier else Modifier.padding(horizontal = 14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) SvgIcon(icon, 17.dp, AccentInk, 2.4f)
        else CalTxt(label, if (height > 40) 15 else 13, AccentInk, FontWeight.SemiBold, lines = 1)
    }
}

/** One choice of a row of chips. */
@Composable
internal fun CalChip(label: String, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(11.dp)
    Box(
        Modifier.height(32.dp).then(if (WhiteLook.on) Modifier.whiteSoft(shape) else Modifier).clip(shape)
            .background(if (on) AccentFill else CalInk.card).clickable(onClick = onClick).padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center,
    ) { CalTxt(label, 13, if (on) AccentInk else CalInk.muted, if (on) FontWeight.SemiBold else FontWeight.Medium, lines = 1) }
}

/** The grey heading over a card. */
@Composable
internal fun CalHead(text: String) {
    CalTxt(text, 12, CalInk.muted, FontWeight.SemiBold, Modifier.padding(start = 4.dp, top = 2.dp))
}

@Composable
internal fun CalDivider() { Box(Modifier.fillMaxWidth().height(1.dp).background(CalInk.line)) }

/** One line of a card: an icon box, a name with a smaller line under it, and something at the right end. */
@Composable
internal fun CalLine(
    icon: List<String>?, ink: Color, title: String, under: String, onClick: (() -> Unit)? = null, right: @Composable () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        if (icon != null) Box(Modifier.size(36.dp).calBox(RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { SvgIcon(icon, 20.dp, ink, 1.9f) }
        Column(Modifier.weight(1f)) {
            CalTxt(title, 14, weight = FontWeight.SemiBold, lines = 2)
            if (under.isNotEmpty()) CalTxt(under, 12, CalInk.muted, lines = 2)
        }
        right()
    }
}

/** A value box: the value and a small arrow; a tap calls [onClick]. */
@Composable
internal fun CalValueBox(value: String, modifier: Modifier = Modifier, icon: List<String>? = null, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().height(44.dp).calBox(RoundedCornerShape(13.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) SvgIcon(icon, 18.dp, CalInk.accent, 1.9f)
        CalTxt(value, 14, weight = FontWeight.Medium, modifier = Modifier.weight(1f), lines = 1)
        SvgIcon(CalIcons.down, 17.dp, CalInk.muted, 2f)
    }
}

/**
 * A drop-down list: nothing is typed. The closed form is a value box, or with [plain] only the chosen word in the accent
 * colour (the lines of the settings page). The list opens at the chosen line.
 */
@Composable
internal fun CalPick(names: List<String>, at: Int, modifier: Modifier = Modifier, icon: List<String>? = null, plain: Boolean = false, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val shown = names.getOrElse(at) { "" }
    Box(modifier) {
        if (plain) Row(
            Modifier.clip(RoundedCornerShape(8.dp)).clickable { open = true }.padding(vertical = 6.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            CalTxt(shown, 13, CalInk.accent, FontWeight.SemiBold, lines = 1)
            SvgIcon(CalIcons.down, 15.dp, CalInk.accent, 2.2f)
        } else CalValueBox(shown, icon = icon) { open = true }
        if (open) {
            val density = LocalDensity.current
            val gap = with(density) { 6.dp.roundToPx() }
            val row = with(density) { 42.dp.roundToPx() }
            AppPopup(popupPositionProvider = BelowAnchor(gap), onDismissRequest = { open = false }, properties = PopupProperties(focusable = true)) {
                val scroll = rememberScrollState(((at - 3) * row).coerceAtLeast(0))
                val shape = RoundedCornerShape(14.dp)
                Column(
                    Modifier.widthIn(min = 120.dp, max = 300.dp).heightIn(max = 340.dp).shadow(12.dp, shape, clip = false).clip(shape)
                        .background(CalInk.card).verticalScroll(scroll).padding(6.dp),
                ) {
                    names.forEachIndexed { i, name ->
                        val on = i == at
                        Box(
                            Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(10.dp)).background(if (on) AccentFill else Color.Transparent)
                                .clickable { open = false; onPick(i) }.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) { CalTxt(name, 15, if (on) AccentInk else GColors.TextPrimary, FontWeight.SemiBold, lines = 1) }
                    }
                }
            }
        }
    }
}

/** A box for words (title, note, search). */
@Composable
internal fun CalField(value: String, hint: String, modifier: Modifier = Modifier, tall: Boolean = false, onChange: (String) -> Unit) {
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = !tall,
        textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontFamily = InterFamily),
        cursorBrush = SolidColor(CalInk.accent),
        modifier = modifier.fillMaxWidth().calBox(RoundedCornerShape(13.dp)),
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().heightIn(min = if (tall) 76.dp else 44.dp).padding(horizontal = 12.dp, vertical = 12.dp), contentAlignment = Alignment.TopStart) {
                if (value.isEmpty()) CalTxt(hint, 14, CalInk.muted)
                inner()
            }
        },
    )
}

/** A white sheet in the middle of the screen. */
@Composable
internal fun CalDialog(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AppDialog(onDismissRequest = onClose) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(if (WhiteLook.on) Color(0xFFFFFFFE) else GColors.Surface).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), content = content,
        )
    }
}

/** The days of a month with empty places before the first; [weekStart] 0 Sunday, 1 Monday, 6 Saturday. */
internal fun monthCells(month: YearMonth, weekStart: Int): List<LocalDate?> {
    val lead = (month.atDay(1).dayOfWeek.value % 7 - weekStart + 7) % 7
    return List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
}

/** The days of the week from [weekStart] on, 1 Monday to 7 Sunday. */
internal fun weekOrder(weekStart: Int): List<Int> = (0..6).map { i -> ((weekStart + i) % 7).let { if (it == 0) 7 else it } }

internal const val CAL_FIRST_YEAR = 1900
internal const val CAL_LAST_YEAR = 2100

/** Keeps a month inside the years of the page. */
internal fun YearMonth.kept(): YearMonth = if (year < CAL_FIRST_YEAR) YearMonth.of(CAL_FIRST_YEAR, 1) else if (year > CAL_LAST_YEAR) YearMonth.of(CAL_LAST_YEAR, 12) else this

/** Picks a day: month and year from lists, then a tap on the day. */
@Composable
internal fun CalDateDialog(start: LocalDate, onClose: () -> Unit, onPick: (LocalDate) -> Unit) {
    val bn = calBn
    val weekStart = CalendarStore.settings.weekStart
    var month by remember { mutableStateOf(YearMonth.from(start).kept()) }
    CalDialog(onClose) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalPick(CalText.months(bn), month.monthValue - 1, Modifier.weight(1.3f)) { month = YearMonth.of(month.year, it + 1) }
            CalPick((CAL_FIRST_YEAR..CAL_LAST_YEAR).map { CalText.num(it, bn) }, month.year - CAL_FIRST_YEAR, Modifier.weight(1f)) { month = YearMonth.of(CAL_FIRST_YEAR + it, month.monthValue) }
        }
        Column {
            Row(Modifier.fillMaxWidth()) {
                weekOrder(weekStart).forEach { CalTxt(CalText.dayShort(it, bn), 11, CalInk.muted, FontWeight.SemiBold, Modifier.weight(1f), TextAlign.Center, 1) }
            }
            Spacer(Modifier.height(4.dp))
            monthCells(month, weekStart).chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        Box(
                            Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp)).background(if (day == start) AccentFill else Color.Transparent)
                                .then(if (day != null) Modifier.clickable { onPick(day) } else Modifier),
                            contentAlignment = Alignment.Center,
                        ) { if (day != null) CalTxt(CalText.num(day.dayOfMonth, bn), 15, if (day == start) AccentInk else GColors.TextPrimary, FontWeight.Medium) }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CalButton(t("Today", "আজ"), Modifier.weight(1f), height = 42) { onPick(LocalDate.now()) }
            CalButton(t("Cancel", "বাতিল"), Modifier.weight(1f), height = 42, onClick = onClose)
        }
    }
}

/** Picks a time of the day from lists. */
@Composable
internal fun CalTimeDialog(start: Int, onClose: () -> Unit, onPick: (Int) -> Unit) {
    val bn = calBn
    var hour by remember { mutableStateOf((start / 60 + 11) % 12) }
    var minute by remember { mutableStateOf(start % 60) }
    var late by remember { mutableStateOf(start >= 720) }
    CalDialog(onClose) {
        CalTxt(t("Time", "সময়"), 16, weight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalPick((1..12).map { CalText.num(it, bn) }, hour, Modifier.weight(1f)) { hour = it }
            CalPick((0..59).map { (if (it < 10) CalText.num(0, bn) else "") + CalText.num(it, bn) }, minute, Modifier.weight(1f)) { minute = it }
            CalPick(listOf("AM", "PM"), if (late) 1 else 0, Modifier.weight(1f)) { late = it == 1 }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CalButton(t("Cancel", "বাতিল"), Modifier.weight(1f), height = 42, onClick = onClose)
            // [hour] is the place in the list 1 to 12, and 12 o'clock is hour 0 of its half day
            CalButton(t("Done", "ঠিক আছে"), Modifier.weight(1f), height = 42) { onPick((hour + 1) % 12 * 60 + minute + if (late) 720 else 0) }
        }
    }
}
