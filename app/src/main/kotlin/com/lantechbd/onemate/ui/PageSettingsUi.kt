package com.lantechbd.onemate.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.engine.PageStyle
import com.lantechbd.onemate.engine.PageStyles

/** The name of a page, for the box of its own settings and for the list on the Settings page. */
internal fun pageName(id: String): String {
    val tool = PageStyles.toolOf(id)
    return when {
        tool != null -> toolPageName(tool)
        id == PageStyles.SCIENTIFIC -> t("Scientific calculator", "সায়েন্টিফিক ক্যালকুলেটর")
        id == PageStyles.HISTORY -> t("History", "হিস্ট্রি")
        id == PageStyles.KHATA -> t("Khata", "খাতা")
        id == PageStyles.ACCOUNT -> t("Account", "অ্যাকাউন্ট")
        else -> t("Basic calculator", "বেসিক ক্যালকুলেটর")
    }
}

/** What a page has of its own, as one short line. */
private fun pageSummary(s: PageStyle): String {
    val parts = ArrayList<String>()
    val skin = s.skin
    if (skin != null) {
        val sk = SKINS.getOrNull(skin)
        parts.add(if (sk == null) t("Standard skin", "স্ট্যান্ডার্ড স্কিন") else t(sk.name, sk.bn))
    }
    s.dark?.let { parts.add(if (it) t("Dark", "ডার্ক") else t("Light", "লাইট")) }
    s.accent?.let { i -> ACCENTS.getOrNull(i)?.let { parts.add(t("Colour ", "রঙ ") + it.name) } }
    s.text?.let { parts.add(t("Text ", "লেখা ") + "$it%") }
    s.bangla?.let { parts.add(if (it) "বাংলা" else "English") }
    s.full?.let { parts.add(if (it) t("Full screen on", "ফুল স্ক্রিন চালু") else t("Full screen off", "ফুল স্ক্রিন বন্ধ")) }
    if (s.awake) parts.add(t("Screen stays on", "স্ক্রিন জ্বলে থাকবে"))
    return parts.joinToString(" · ")
}

/**
 * The box of the gear in the top bar: how this one page looks and behaves. Every choice starts as "Same as all", is applied
 * at once and is saved on the phone and in the account.
 */
@Composable
internal fun PageSettingsSheet(onAllSettings: () -> Unit) {
    val id = UiSettings.pageSheet ?: return
    // Another page was opened (for example from the mouse menu): the box leaves
    if (UiSettings.pageId != id) {
        SideEffect { UiSettings.pageSheet = null }
        return
    }
    val context = LocalContext.current
    val style = UiSettings.pages[id] ?: PageStyle()
    fun save(next: PageStyle) = UiSettings.setPage(context, id, next)
    val close = { UiSettings.pageSheet = null }
    BackHandler(onBack = close)
    val quiet = remember { MutableInteractionSource() }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).clickable(interactionSource = quiet, indication = null, onClick = close),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val inner = remember { MutableInteractionSource() }
        Column(
            Modifier.fillMaxWidth().fillMaxHeight(0.74f).clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(GColors.Background)
                .clickable(interactionSource = inner, indication = null, onClick = {})
                .windowInsetsPadding(WindowInsets.systemBars).padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SvgIcon(Icons.Gear, 20.dp, SetAmberText, 1.8f)
                BasicText(pageName(id), modifier = Modifier.weight(1f), maxLines = 1, style = label(18, GColors.TextPrimary, FontWeight.SemiBold))
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).background(GColors.Surface).clickable(onClick = close),
                    contentAlignment = Alignment.Center,
                ) { SvgIcon(Icons.Close, 16.dp, GColors.TextPrimary, 2.2f) }
            }
            BasicText(
                t("These choices are for this page only. Settings for all pages are in Account.", "এখানকার পছন্দ শুধু এই পাতার জন্য। সব পাতার সেটিং অ্যাকাউন্টে।"),
                style = label(12, GColors.TextSecondary),
            )
            val same = t("Same as all", "সবগুলোর মতো")
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (Features.darkMode) {
                    ChoiceRow(t("Brightness", "উজ্জ্বলতা"), listOf(same, t("Dark", "ডার্ক"), t("Light", "লাইট")), style.dark?.let { if (it) 1 else 2 } ?: 0) {
                        save(style.copy(dark = if (it == 0) null else it == 1, skin = null))
                    }
                    SettingLine()
                }
                BasicText(t("Skin", "স্কিন"), style = label(13, GColors.TextSecondary, FontWeight.Medium))
                RefChip(same, style.skin == null && style.dark == null) { save(style.copy(skin = null, dark = null)) }
                SkinPicker(chosenIndex = style.skin ?: -1) { save(style.copy(skin = it, dark = null)) }
                SettingLine()
                BasicText(t("Colour", "রঙ"), style = label(13, GColors.TextSecondary, FontWeight.Medium))
                RefChip(same, style.accent == null) { save(style.copy(accent = null)) }
                AccentPicker(chosenIndex = style.accent ?: -1) { save(style.copy(accent = it)) }
                SettingLine()
                val sizes = PageStyles.TEXT_SIZES
                ChoiceRow(
                    t("Text size", "লেখার সাইজ"), sizes.map { if (it == 100) t("Usual", "স্বাভাবিক") else "$it%" },
                    sizes.indexOf(style.text ?: 100).coerceAtLeast(0),
                ) { i -> save(style.copy(text = sizes[i].takeIf { it != 100 })) }
                SettingLine()
                ChoiceRow(t("Language", "ভাষা"), listOf(same, "English", "বাংলা"), style.bangla?.let { if (it) 2 else 1 } ?: 0) {
                    save(style.copy(bangla = if (it == 0) null else it == 2))
                }
                SettingLine()
                ChoiceRow(t("Keep the screen on", "স্ক্রিন জ্বালিয়ে রাখা"), listOf(t("Off", "বন্ধ"), t("On", "চালু")), if (style.awake) 1 else 0) {
                    save(style.copy(awake = it == 1))
                }
                SettingLine()
                ChoiceRow(t("Full screen", "ফুল স্ক্রিন"), listOf(same, t("On", "চালু"), t("Off", "বন্ধ")), style.full?.let { if (it) 1 else 2 } ?: 0) {
                    save(style.copy(full = if (it == 0) null else it == 1))
                }
            }
            RefButton(t("Reset this page", "এই পাতা রিসেট"), { save(PageStyle()) }, enabled = !style.isEmpty, filled = false)
            RefButton(t("All settings (in Account)", "সব সেটিং (অ্যাকাউন্টে)"), { close(); onAllSettings() })
        }
    }
}

/** The list on the Settings page: every page that has settings of its own, each with a button that removes them. */
@Composable
internal fun PageSettingsList() {
    val context = LocalContext.current
    val pages = UiSettings.pages
    if (pages.isEmpty()) {
        BasicText(
            t("No page has settings of its own. Turn the gear on above, open a page and tap the gear in the top bar.", "কোনো পাতার আলাদা সেটিং নেই। উপরে গিয়ার চালু করুন, তারপর যে পাতায় চান উপরের বারের গিয়ার চাপুন।"),
            style = label(13, GColors.TextSecondary),
        )
        return
    }
    pages.entries.sortedBy { it.key }.forEachIndexed { i, (id, style) ->
        if (i > 0) SettingLine()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(pageName(id), style = label(14, GColors.TextPrimary, FontWeight.SemiBold))
                BasicText(pageSummary(style), style = label(12, GColors.TextSecondary))
            }
            RefChip(t("Reset", "রিসেট"), false) { UiSettings.setPage(context, id, PageStyle()) }
        }
    }
}
