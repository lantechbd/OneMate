package com.lantechbd.onemate.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.R
import com.lantechbd.onemate.data.IslamStore
import com.lantechbd.onemate.engine.IslamTexts
import com.lantechbd.onemate.engine.QuranInfo

// ---------------------------------------------------------------------------------------------
// v0.1.452: the fonts, icons and small parts of the Islam page
// ---------------------------------------------------------------------------------------------

/** Amiri Quran for the Quran, Noto Naskh Arabic for hadith and duas (both SIL Open Font License, from Google Fonts). */
internal val QuranFamily = FontFamily(Font(R.font.amiri_quran))
internal val NaskhFamily = FontFamily(Font(R.font.noto_naskh_arabic))

/** The icons of the page (24 x 24 grid). */
internal object IslamIcons {
    val book = listOf("M4 5c3-1 6-1 8 1 2-2 5-2 8-1v13c-3-1-6-1-8 1-2-2-5-2-8-1z", "M12 6v13")
    val speech = listOf("M5 5h14v11h-8l-4 3.5V16H5z")
    val books = listOf("M6 4h11a1 1 0 0 1 1 1v15H7a2 2 0 0 1-2-2V5a1 1 0 0 1 1-1z", "M5 18a2 2 0 0 1 2-2h11", "M9 8h5")
    val qibla = listOf("M12 3a9 9 0 1 0 .01 0", "M15.5 8.5l-2 5-5 2 2-5z")
    val hand = listOf(
        "M18 11V6a2 2 0 0 0-4 0", "M14 10V4a2 2 0 0 0-4 0v2", "M10 10.5V6a2 2 0 0 0-4 0v8",
        "M18 8a2 2 0 1 1 4 0v6a8 8 0 0 1-8 8h-2c-2.8 0-4.5-.86-5.99-2.34l-3.6-3.6a2 2 0 0 1 2.83-2.82L7 15",
    )
    val heart = listOf("M12 20S4 15 4 9a4 4 0 0 1 8-2 4 4 0 0 1 8 2c0 6-8 11-8 11z")
    val moon = listOf("M19 14.5A8 8 0 1 1 10 4.5a6.5 6.5 0 0 0 9 10z")
    val calculator = listOf("M6 3h12v18H6z", "M9 7h6M9 12h.01M12 12h.01M15 12h.01M9 16h.01M12 16h.01M15 16h.01")
    val table = listOf("M4 5h16v14H4z", "M4 10h16M4 14.5h16M10 5v14")
    val pin = listOf("M12 21s7-6.5 7-11.5a7 7 0 0 0-14 0C5 14.5 12 21 12 21z", "M12 7a2.5 2.5 0 1 0 .01 0")
    val sun = listOf("M12 8a4 4 0 1 0 .01 0", "M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6l1.5 1.5M16.9 16.9l1.5 1.5M18.4 5.6l-1.5 1.5M7.1 16.9l-1.5 1.5")
    val copy = listOf("M9 9h11v11H9z", "M5 15H4V4h11v1")
    val share = listOf("M12 15V4", "M8 8l4-4 4 4", "M5 13v7h14v-7")
    val mark = listOf("M7 4h10v16l-5-4-5 4z")
    val letters = listOf("M4 18L9 6l5 12M6 14h6", "M15 18l3-7 3 7M16 15.5h4")
    val outside = listOf("M14 5h5v5", "M19 5l-8 8", "M17 14v5H5V7h5")
    val question = listOf("M12 3a9 9 0 1 0 .01 0", "M9.5 9.5a2.5 2.5 0 1 1 3.5 2.3c-.7.3-1 .8-1 1.7", "M12 16.8v.01")
    val info = listOf("M12 3a9 9 0 1 0 .01 0", "M12 11v5M12 8v.01")
    val up = listOf("M7 14l5-5 5 5")
    val two = listOf("M9 7a5 5 0 1 0 .01 0", "M15 7a5 5 0 1 0 .01 0")
    val lamp = listOf("M12 3a6 6 0 0 1 3 11v3H9v-3a6 6 0 0 1 3-11z", "M10 20h4")
    /** The mosque of the home tile, for the prayer times (sample B1). */
    val minaret = listOf("M4 21h16M6 21v-7c0-3 3-4 6-7 3 3 6 4 6 7v7", "M10 21v-3a2 2 0 0 1 4 0v3", "M12 3v2")
    val mosque = listOf("M4 20V11l8-6 8 6v9z", "M10 20v-5a2 2 0 0 1 4 0v5")
    val star = listOf("M12 4l2.4 5 5.6.7-4 3.9 1 5.4-5-2.7L7 19l1-5.4-4-3.9 5.6-.7z")
    val people = listOf("M8 5a2.5 2.5 0 1 0 .01 0M16 5a2.5 2.5 0 1 0 .01 0", "M4 19v-3a4 4 0 0 1 8 0v3M12 16a4 4 0 0 1 8 0v3")
    val bag = listOf("M6 8h12l1 12H5z", "M9 8a3 3 0 0 1 6 0")
    val mat = listOf("M7 3h10v18H7z", "M9.5 18v-7.5a2.5 3 0 0 1 5 0V18z")
    val drop = listOf("M12 3.5c3.2 4.2 5.5 7 5.5 10.2a5.5 5.5 0 0 1-11 0C6.5 10.5 8.8 7.7 12 3.5z")
    val kaaba = listOf("M5 8l7-3 7 3v9l-7 3-7-3z", "M5 8l7 3 7-3", "M12 11v9", "M5 11.5l7 3 7-3")
    val night = listOf("M16.5 14.5A7 7 0 1 1 9.5 5a5.5 5.5 0 0 0 7 9.5z", "M17 4v5M14.5 6.5h5")
    val leaf = listOf("M5 20c0-8 5-13 14-15-1 9-5 14-12 13", "M9 15l5-5")
}

/** An orange for the page, readable in the light and the dark look. */
internal val islamAmber: Color get() = CalInk.entry[2]

/** A line in Arabic letters, written from the right. */
@Composable
internal fun ArabicText(text: String, size: Int, quran: Boolean, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) {
    BasicText(
        text, modifier = modifier,
        style = TextStyle(
            color = GColors.TextPrimary, fontSize = size.sp, fontFamily = if (quran) QuranFamily else NaskhFamily, textAlign = align,
            // Amiri Quran has room for its marks above and below by itself
            lineHeight = (size * (if (quran) 2.45f else 1.95f)).sp, textDirection = TextDirection.Rtl,
        ),
    )
}

/** The words of a translation; the numbers of its foot notes stand a little higher. */
@Composable
internal fun MeaningText(text: String, size: Int, soft: Boolean, modifier: Modifier = Modifier) {
    val accent = CalInk.accent
    val pieces = remember(text) { QuranInfo.pieces(text) }
    BasicText(
        buildAnnotatedString {
            pieces.forEach { p ->
                if (p is Int) withStyle(SpanStyle(color = accent, fontSize = (size - 4).coerceAtLeast(8).sp, fontWeight = FontWeight.SemiBold, baselineShift = BaselineShift.Superscript)) { append(CalText.num(p, calBn)) }
                else append(p.toString())
            }
        },
        modifier = modifier,
        style = TextStyle(color = if (soft && WhiteLook.on) Color(0xFF4A4F57) else GColors.TextPrimary, fontSize = size.sp, lineHeight = (size * 1.6f).sp, fontFamily = InterFamily),
    )
}

/** "Sahih · Bukhari 6324" in green, or "Quran · 17:24" in the accent colour. */
@Composable
internal fun SourceLine(src: String, modifier: Modifier = Modifier, centre: Boolean = false, more: String = "") {
    // A lesson can name an ayah and hadith together
    val groups = src.split(' ').filter { it.isNotEmpty() }.partition { it.startsWith("Q") }.toList()
    val names = listOf(t("Quran", "কুরআন") to CalInk.accent, t("Sahih", "সহিহ") to CalInk.green)
    val bn = calBn
    BasicText(
        buildAnnotatedString {
            groups.forEachIndexed { i, g ->
                if (g.isNotEmpty()) {
                    if (i == 1 && groups[0].isNotEmpty()) append("  ")
                    withStyle(SpanStyle(color = names[i].second, fontWeight = FontWeight.SemiBold)) { append(names[i].first) }
                    append(" · " + IslamTexts.source(g.joinToString(" "), bn))
                }
            }
            append(more)
        },
        modifier = modifier, style = TextStyle(color = CalInk.muted, fontSize = 12.sp, fontFamily = InterFamily, textAlign = if (centre) TextAlign.Center else TextAlign.Start),
    )
}

/** A row of chips that can be moved to the side. */
@Composable
internal fun IslamChips(names: List<String>, at: Int, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 3.dp, horizontal = 2.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        names.forEachIndexed { i, n -> CalChip(n, i == at) { onPick(i) } }
    }
}

/**
 * What a reading page shows: Arabic, how to say it, Bangla and English. Each can be switched off, but the last language stays. On the
 * pages of the Quran ([quran]) the pronunciation is in Bangla letters, so it is there on a Bangla page only and never without the Arabic.
 */
@Composable
internal fun LanguageChips(quran: Boolean = false, say: Boolean = true) {
    val context = LocalContext.current
    val s = IslamStore.settings
    val on = listOf(s.showArabic, if (quran) s.quranSay && s.showArabic else s.showSay, s.showBangla, s.showEnglish)
    val lastOne = listOf(s.showArabic, s.showBangla, s.showEnglish).count { it } == 1
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        listOf(t("Arabic", "আরবি"), t("Say", "উচ্চারণ"), "বাংলা", "English").forEachIndexed { i, name ->
            if (i == 1 && (!say || quran && !calBn)) return@forEachIndexed
            val shape = RoundedCornerShape(11.dp)
            Row(
                Modifier.weight(1f).height(32.dp).then(if (WhiteLook.on) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (on[i]) AccentFill else CalInk.card).clickable {
                    if (!on[i] || i == 1 || !lastOne) IslamStore.save(
                        context,
                        when (i) {
                            0 -> s.copy(showArabic = !s.showArabic)
                            1 -> if (!quran) s.copy(showSay = !s.showSay) else if (on[1]) s.copy(quranSay = false) else s.copy(quranSay = true, showArabic = true)
                            2 -> s.copy(showBangla = !s.showBangla)
                            else -> s.copy(showEnglish = !s.showEnglish)
                        },
                    )
                },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                if (on[i]) { SvgIcon(CalIcons.tick, 13.dp, AccentInk, 2.8f); Spacer(Modifier.size(4.dp)) }
                CalTxt(name, 13, if (on[i]) AccentInk else CalInk.muted, if (on[i]) FontWeight.SemiBold else FontWeight.Medium, lines = 1)
            }
        }
    }
}

/** A small square button with an icon; [lit] fills it with the accent colour. */
@Composable
internal fun IslamAct(icon: List<String>, lit: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier.size(38.dp).then(if (WhiteLook.on) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (lit) CalInk.today else AccentFill).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { SvgIcon(icon, 19.dp, if (lit) CalInk.onToday else AccentInk, 2f) }
}

/** Copy, share and keep, for one text. */
@Composable
internal fun IslamActs(mark: String, centre: Boolean = false, text: () -> String) {
    val context = LocalContext.current
    Row(Modifier.then(if (centre) Modifier.fillMaxWidth() else Modifier), horizontalArrangement = if (centre) Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally) else Arrangement.spacedBy(9.dp)) {
        IslamAct(IslamIcons.copy) { ExportKit.copyText(context, text()) }
        IslamAct(IslamIcons.share) { shareText(context, text()) }
        IslamAct(if (mark.startsWith("d:") || mark.startsWith("n:")) IslamIcons.heart else IslamIcons.mark, lit = mark in IslamStore.marks) { IslamStore.toggleMark(context, mark) }
    }
}

/** A name with its value or control at the right end, for the settings. */
@Composable
internal fun IslamRow(title: String, under: String = "", onClick: (() -> Unit)? = null, right: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            CalTxt(title, 14, weight = FontWeight.Medium)
            if (under.isNotEmpty()) CalTxt(under, 12, CalInk.muted)
        }
        right()
    }
}

/** A switch line. */
@Composable
internal fun IslamSwitch(title: String, under: String, on: Boolean, onChange: (Boolean) -> Unit) {
    IslamRow(title, under, onClick = { onChange(!on) }) { SettingSwitch(on) }
}

/** A number with a minus and a plus button. */
@Composable
internal fun IslamStep(value: String, less: String, more: String, onLess: () -> Unit, onMore: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CalButton(less, onClick = onLess)
        CalTxt(value, 15, weight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 4.dp), lines = 1)
        CalButton(more, onClick = onMore)
    }
}

/** The grey words in the middle under a page. */
@Composable
internal fun IslamNote(text: String) { CalTxt(text, 12, CalInk.muted, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), align = TextAlign.Center) }

internal fun islamToast(context: Context, text: String) { Toast.makeText(context, text, Toast.LENGTH_LONG).show() }

/** 850000 as "8,50,000" (or with Bangla digits), without the part after the point. */
internal fun lakh(value: Double, bn: Boolean): String {
    val n = Math.round(Math.abs(value)).toString()
    val head = n.dropLast(3)
    val text = if (head.isEmpty()) n else head.reversed().chunked(2).joinToString(",").reversed() + "," + n.takeLast(3)
    return (if (value < -0.5) "-" else "") + if (bn) text.map { if (it in '0'..'9') '০' + (it - '0') else it }.joinToString("") else text
}
