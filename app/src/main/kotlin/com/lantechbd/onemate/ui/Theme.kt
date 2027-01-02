package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.lantechbd.onemate.R
import com.lantechbd.onemate.engine.MouseTuning
import com.lantechbd.onemate.engine.PageStyle
import com.lantechbd.onemate.engine.PageStyles
import com.lantechbd.onemate.engine.SettingsSpec
import java.util.Locale

/** One accent colour: its look in the dark theme, in the light theme, and the darker shade used for text on the light background. */
class AccentSet(val name: String, val dark: Color, val light: Color, val lightText: Color)

/** The accent colours to choose from (the first one is the original amber). */
val ACCENTS = listOf(
    AccentSet("Amber", Color(0xFFFFB020), Color(0xFFE08600), Color(0xFFA85A00)),
    AccentSet("Sky", Color(0xFF5BC0FF), Color(0xFF1E9BE8), Color(0xFF0B6FA8)),
    AccentSet("Green", Color(0xFF4ADE80), Color(0xFF1FB35B), Color(0xFF117A3E)),
    AccentSet("Rose", Color(0xFFFF6FA5), Color(0xFFE63E7E), Color(0xFFB3175A)),
    AccentSet("Violet", Color(0xFFB68CFF), Color(0xFF8E5CF0), Color(0xFF6B3BC4)),
    AccentSet("Teal", Color(0xFF2DD4BF), Color(0xFF14B8A6), Color(0xFF0B7A6E)),
    AccentSet("Red", Color(0xFFF0514C), Color(0xFFE8322C), Color(0xFFA0120D)),
    AccentSet("Crimson", Color(0xFFF04C6D), Color(0xFFE82C51), Color(0xFFA00D2A)),
    AccentSet("Ruby", Color(0xFFF04C90), Color(0xFFE72374), Color(0xFFA00D4A)),
    AccentSet("Pink", Color(0xFFF04CB4), Color(0xFFE6199B), Color(0xFFA00D6A)),
    AccentSet("Magenta", Color(0xFFF04CF0), Color(0xFFE619E5), Color(0xFFA00DA0)),
    AccentSet("Orchid", Color(0xFFC74CF0), Color(0xFFBC35E9), Color(0xFF7C0DA0)),
    AccentSet("Purple", Color(0xFFA35FF2), Color(0xFF9E5AED), Color(0xFF520DA0)),
    AccentSet("Indigo", Color(0xFF7C71F4), Color(0xFF776CEF), Color(0xFF190DA0)),
    AccentSet("Blue", Color(0xFF4C83F0), Color(0xFF3E77EA), Color(0xFF0D3EA0)),
    AccentSet("Azure", Color(0xFF4CA4F0), Color(0xFF1986E6), Color(0xFF0D5CA0)),
    AccentSet("Cyan", Color(0xFF4CDDF0), Color(0xFF19CEE6), Color(0xFF0B7684)),
    AccentSet("Aqua", Color(0xFF4CF0D5), Color(0xFF19E6C4), Color(0xFF0A7B68)),
    AccentSet("Emerald", Color(0xFF4CF09E), Color(0xFF19E680), Color(0xFF0A7B42)),
    AccentSet("Lime", Color(0xFF90F04C), Color(0xFF6EE619), Color(0xFF397B0A)),
    AccentSet("Olive", Color(0xFFD5F04C), Color(0xFFC3E619), Color(0xFF607109)),
    AccentSet("Yellow", Color(0xFFF0D54C), Color(0xFFE6C419), Color(0xFF84700B)),
    AccentSet("Gold", Color(0xFFF0C24C), Color(0xFFE6AC19), Color(0xFF8E690B)),
    AccentSet("Orange", Color(0xFFF0994C), Color(0xFFE67919), Color(0xFFA0520D)),
    AccentSet("Coral", Color(0xFFF06D4C), Color(0xFFE64219), Color(0xFFA02A0D)),
    AccentSet("Brick", Color(0xFFF0624C), Color(0xFFE63519), Color(0xFFA0210D)),
    AccentSet("Peach", Color(0xFFF0834C), Color(0xFFE65E19), Color(0xFFA03E0D)),
    AccentSet("Mint", Color(0xFF4CF0BA), Color(0xFF19E6A2), Color(0xFF0A7B55)),
    AccentSet("Sea", Color(0xFF4CC7F0), Color(0xFF19B3E6), Color(0xFF0C7497)),
    AccentSet("Ice", Color(0xFF4CBAF0), Color(0xFF19A1E6), Color(0xFF0D6FA0)),
    AccentSet("Lavender", Color(0xFF9271F4), Color(0xFF8663EE), Color(0xFF320DA0)),
    AccentSet("Grape", Color(0xFFBD55F1), Color(0xFFB447EB), Color(0xFF6F0DA0)),
    AccentSet("Berry", Color(0xFFF04C9E), Color(0xFFE61980), Color(0xFFA00D57)),
    AccentSet("Salmon", Color(0xFFF0594C), Color(0xFFE73323), Color(0xFFA0190D)),
    AccentSet("Sunset", Color(0xFFF0AC4C), Color(0xFFE69019), Color(0xFFA0630D)),
    AccentSet("Honey", Color(0xFFF0CA4C), Color(0xFFE6B619), Color(0xFF84680B)),
    AccentSet("Fern", Color(0xFF4CF059), Color(0xFF19E62B), Color(0xFF0A7B13)),
    AccentSet("Jade", Color(0xFF4CF0B4), Color(0xFF19E69B), Color(0xFF0A7B51)),
    AccentSet("Ocean", Color(0xFF4C90F0), Color(0xFF2C7AE8), Color(0xFF0D4AA0)),
    AccentSet("Steel", Color(0xFF4C9EF0), Color(0xFF197FE6), Color(0xFF0D57A0)),
    AccentSet("Slate", Color(0xFF557CF1), Color(0xFF4770EB), Color(0xFF0D32A0)),
    AccentSet("Mauve", Color(0xFFF04CD5), Color(0xFFE619C3), Color(0xFFA00D88)),
)

/** Colours the More chip can blink in (the first one, sky blue, is the default). */
val BLINK_COLORS = listOf(
    Color(0xFF38BDF8), Color(0xFF06B6D4), Color(0xFF14B8A6), Color(0xFF22C55E), Color(0xFFFFB020),
    Color(0xFFF97316), Color(0xFFF43F5E), Color(0xFFEC4899), Color(0xFF8B5CF6), Color(0xFF94A3B8),
)

/** A whole-app colour skin. Index 0 of [SKINS] is the standard look that follows the dark / light switch. */
class Skin(
    val name: String, val bn: String, val dark: Boolean,
    val background: Color, val surface: Color, val surfaceHigh: Color,
    val keyDigit: Color, val keyOperator: Color, val keyFunction: Color,
    val textPrimary: Color, val textSecondary: Color, val tabText: Color,
    val tabActive: Color, val tabActiveText: Color,
)

/** Ready-made skins. The standard look (palette null) is handled by [GColors] itself. */
val SKINS: List<Skin?> = listOf(
    null,
    Skin("AMOLED", "অ্যামোলেড", true, Color(0xFF000000), Color(0xFF111111), Color(0xFF1C1C1C), Color(0xFFEDEDED), Color(0xFFC9C9C9), Color(0xFF9A9A9A), Color(0xFFF5F5F5), Color(0xFF8A8A8A), Color(0xFFC8C8C8), Color(0xFFF5F5F5), Color(0xFF000000)),
    Skin("Midnight", "মধ্যরাত", true, Color(0xFF0B1220), Color(0xFF152036), Color(0xFF1E2C47), Color(0xFFE8EEF8), Color(0xFFC3CEE0), Color(0xFF93A3C0), Color(0xFFEAF0FA), Color(0xFF8493AE), Color(0xFFBFCBE0), Color(0xFFEAF0FA), Color(0xFF0B1220)),
    Skin("Forest", "অরণ্য", true, Color(0xFF0A130E), Color(0xFF14231A), Color(0xFF1D3326), Color(0xFFE9F2EA), Color(0xFFC4D6C7), Color(0xFF93AC98), Color(0xFFEAF4EC), Color(0xFF86A08C), Color(0xFFBDD0C1), Color(0xFFEAF4EC), Color(0xFF0A130E)),
    Skin("Paper", "কাগজ", false, Color(0xFFF6F0E4), Color(0xFFFFFBF2), Color(0xFFEBE2D0), Color(0xFFFFFFFF), Color(0xFFE6DCC8), Color(0xFFE6DCC8), Color(0xFF2A2418), Color(0xFF7A6F58), Color(0xFF4A402C), Color(0xFF2A2418), Color(0xFFF6F0E4)),
    Skin("Lavender", "ল্যাভেন্ডার", false, Color(0xFFF1EEFA), Color(0xFFFFFFFF), Color(0xFFE4DFF5), Color(0xFFFFFFFF), Color(0xFFDDD6F0), Color(0xFFDDD6F0), Color(0xFF1D1830), Color(0xFF6E6890), Color(0xFF3D3660), Color(0xFF1D1830), Color(0xFFF1EEFA)),
    Skin("Mint", "পুদিনা", false, Color(0xFFEAF6F1), Color(0xFFFFFFFF), Color(0xFFD7EBE3), Color(0xFFFFFFFF), Color(0xFFCFE5DB), Color(0xFFCFE5DB), Color(0xFF10261E), Color(0xFF5F8174), Color(0xFF2E5245), Color(0xFF10261E), Color(0xFFEAF6F1)),
    Skin("Graphite", "গ্রাফাইট", true, Color(0xFF0D0E0F), Color(0xFF18191B), Color(0xFF26282B), Color(0xFFE6E9F0), Color(0xFFC3C9D5), Color(0xFF929AAA), Color(0xFFEEF1F6), Color(0xFF9099AD), Color(0xFFC2C9D6), Color(0xFFEEF1F6), Color(0xFF0D0E0F)),
    Skin("Charcoal", "কয়লা", true, Color(0xFF0F0E0D), Color(0xFF1B1A18), Color(0xFF2B2927), Color(0xFFF0EBE6), Color(0xFFD5CCC3), Color(0xFFAA9E92), Color(0xFFF6F2EE), Color(0xFFAD9E90), Color(0xFFD6CCC2), Color(0xFFF6F2EE), Color(0xFF0F0E0D)),
    Skin("Slate", "স্লেট", true, Color(0xFF0C0E10), Color(0xFF16191D), Color(0xFF23282F), Color(0xFFE6EAF0), Color(0xFFC3CAD5), Color(0xFF929CAA), Color(0xFFEEF2F6), Color(0xFF909CAD), Color(0xFFC2CAD6), Color(0xFFEEF2F6), Color(0xFF0C0E10)),
    Skin("Obsidian", "অবসিডিয়ান", true, Color(0xFF0E0D0F), Color(0xFF19171C), Color(0xFF27252D), Color(0xFFE9E6F0), Color(0xFFC9C3D5), Color(0xFF9A92AA), Color(0xFFF1EEF6), Color(0xFF9990AD), Color(0xFFC9C2D6), Color(0xFFF1EEF6), Color(0xFF0E0D0F)),
    Skin("Deep Ocean", "গভীর সাগর", true, Color(0xFF081014), Color(0xFF0E1D25), Color(0xFF162F3B), Color(0xFFE6ECF0), Color(0xFFC3CFD5), Color(0xFF92A2AA), Color(0xFFEEF4F6), Color(0xFF90A3AD), Color(0xFFC2CFD6), Color(0xFFEEF4F6), Color(0xFF081014)),
    Skin("Pine", "পাইন", true, Color(0xFF09130E), Color(0xFF11221A), Color(0xFF1B3729), Color(0xFFE6F0EB), Color(0xFFC3D5CC), Color(0xFF92AA9E), Color(0xFFEEF6F2), Color(0xFF90AD9E), Color(0xFFC2D6CC), Color(0xFFEEF6F2), Color(0xFF09130E)),
    Skin("Moss", "শ্যাওলা", true, Color(0xFF0D120A), Color(0xFF182112), Color(0xFF27341D), Color(0xFFEAF0E6), Color(0xFFCAD5C3), Color(0xFF9CAA92), Color(0xFFF2F6EE), Color(0xFF9CAD90), Color(0xFFCAD6C2), Color(0xFFF2F6EE), Color(0xFF0D120A)),
    Skin("Jungle", "জঙ্গল", true, Color(0xFF08140B), Color(0xFF0F2414), Color(0xFF183921), Color(0xFFE6F0E8), Color(0xFFC3D5C7), Color(0xFF92AA98), Color(0xFFEEF6F0), Color(0xFF90AD97), Color(0xFFC2D6C7), Color(0xFFEEF6F0), Color(0xFF08140B)),
    Skin("Night Sky", "রাতের আকাশ", true, Color(0xFF080A14), Color(0xFF0F1324), Color(0xFF181E39), Color(0xFFE6E7F0), Color(0xFFC3C6D5), Color(0xFF9296AA), Color(0xFFEEF0F6), Color(0xFF9094AD), Color(0xFFC2C5D6), Color(0xFFEEF0F6), Color(0xFF080A14)),
    Skin("Twilight", "গোধূলি", true, Color(0xFF0E0A12), Color(0xFF191221), Color(0xFF291D35), Color(0xFFEBE6F0), Color(0xFFCCC3D5), Color(0xFF9E92AA), Color(0xFFF2EEF6), Color(0xFF9E90AD), Color(0xFFCCC2D6), Color(0xFFF2EEF6), Color(0xFF0E0A12)),
    Skin("Plum", "বরই", true, Color(0xFF120A12), Color(0xFF211221), Color(0xFF341D34), Color(0xFFF0E6F0), Color(0xFFD5C3D5), Color(0xFFAA92AA), Color(0xFFF6EEF6), Color(0xFFAD90AD), Color(0xFFD6C2D6), Color(0xFFF6EEF6), Color(0xFF120A12)),
    Skin("Wine", "ওয়াইন", true, Color(0xFF13090C), Color(0xFF221115), Color(0xFF371B22), Color(0xFFF0E6E8), Color(0xFFD5C3C7), Color(0xFFAA9298), Color(0xFFF6EEF0), Color(0xFFAD9097), Color(0xFFD6C2C7), Color(0xFFF6EEF0), Color(0xFF13090C)),
    Skin("Ember", "অঙ্গার", true, Color(0xFF130C09), Color(0xFF221511), Color(0xFF37221B), Color(0xFFF0E8E6), Color(0xFFD5C7C3), Color(0xFFAA9892), Color(0xFFF6F0EE), Color(0xFFAD9790), Color(0xFFD6C7C2), Color(0xFFF6F0EE), Color(0xFF130C09)),
    Skin("Coffee", "কফি", true, Color(0xFF120D0A), Color(0xFF211812), Color(0xFF35271D), Color(0xFFF0EAE6), Color(0xFFD5CAC3), Color(0xFFAA9C92), Color(0xFFF6F2EE), Color(0xFFAD9C90), Color(0xFFD6CAC2), Color(0xFFF6F2EE), Color(0xFF120D0A)),
    Skin("Teal Night", "টিল রাত", true, Color(0xFF081413), Color(0xFF0F2422), Color(0xFF183936), Color(0xFFE6F0EF), Color(0xFFC3D5D4), Color(0xFF92AAA8), Color(0xFFEEF6F5), Color(0xFF90ADAA), Color(0xFFC2D6D4), Color(0xFFEEF6F5), Color(0xFF081413)),
    Skin("Ink Blue", "কালো নীল", true, Color(0xFF070D15), Color(0xFF0D1726), Color(0xFF14253D), Color(0xFFE6EAF0), Color(0xFFC3CAD5), Color(0xFF929CAA), Color(0xFFEEF2F6), Color(0xFF909CAD), Color(0xFFC2CAD6), Color(0xFFEEF2F6), Color(0xFF070D15)),
    Skin("Cloud", "মেঘ", false, Color(0xFFEFF1F3), Color(0xFFFBFBFC), Color(0xFFE0E2E6), Color(0xFFFFFFFF), Color(0xFFD7DBE0), Color(0xFFD7DBE0), Color(0xFF0E1520), Color(0xFF49596E), Color(0xFF2A3646), Color(0xFF0E1520), Color(0xFFEFF1F3)),
    Skin("Snow", "তুষার", false, Color(0xFFF0F1F2), Color(0xFFFBFBFB), Color(0xFFE1E4E5), Color(0xFFFFFFFF), Color(0xFFD8DCDE), Color(0xFFD8DCDE), Color(0xFF0E1A20), Color(0xFF49626E), Color(0xFF2A3D46), Color(0xFF0E1A20), Color(0xFFF0F1F2)),
    Skin("Sand", "বালি", false, Color(0xFFF6F3EC), Color(0xFFFCFCFA), Color(0xFFEDE6D9), Color(0xFFFFFFFF), Color(0xFFE8DFCF), Color(0xFFE8DFCF), Color(0xFF201A0E), Color(0xFF6E6249), Color(0xFF463D2A), Color(0xFF201A0E), Color(0xFFF6F3EC)),
    Skin("Cream", "ক্রিম", false, Color(0xFFF7F5EB), Color(0xFFFCFCFA), Color(0xFFF0EBD6), Color(0xFFFFFFFF), Color(0xFFEBE5CB), Color(0xFFEBE5CB), Color(0xFF201C0E), Color(0xFF6E6749), Color(0xFF46412A), Color(0xFF201C0E), Color(0xFFF7F5EB)),
    Skin("Peach", "পীচ", false, Color(0xFFF9EEE9), Color(0xFFFCFBFA), Color(0xFFF4DDD2), Color(0xFFFFFFFF), Color(0xFFF1D4C6), Color(0xFFF1D4C6), Color(0xFF20140E), Color(0xFF6E5649), Color(0xFF46332A), Color(0xFF20140E), Color(0xFFF9EEE9)),
    Skin("Rose Petal", "গোলাপ পাপড়ি", false, Color(0xFFF8EAED), Color(0xFFFCFAFB), Color(0xFFF1D5DC), Color(0xFFFFFFFF), Color(0xFFEDC9D2), Color(0xFFEDC9D2), Color(0xFF200E12), Color(0xFF6E4953), Color(0xFF462A31), Color(0xFF200E12), Color(0xFFF8EAED)),
    Skin("Blush", "লালচে আভা", false, Color(0xFFF6ECEE), Color(0xFFFCFAFA), Color(0xFFEDD9DC), Color(0xFFFFFFFF), Color(0xFFE8CFD3), Color(0xFFE8CFD3), Color(0xFF200E11), Color(0xFF6E4950), Color(0xFF462A2F), Color(0xFF200E11), Color(0xFFF6ECEE)),
    Skin("Sky", "আকাশ", false, Color(0xFFE9F4F9), Color(0xFFFAFCFC), Color(0xFFD4E8F2), Color(0xFFFFFFFF), Color(0xFFC8E2EF), Color(0xFFC8E2EF), Color(0xFF0E1A20), Color(0xFF49626E), Color(0xFF2A3D46), Color(0xFF0E1A20), Color(0xFFE9F4F9)),
    Skin("Ice", "বরফ", false, Color(0xFFEBF5F7), Color(0xFFFAFCFC), Color(0xFFD8EAEE), Color(0xFFFFFFFF), Color(0xFFCDE5EA), Color(0xFFCDE5EA), Color(0xFF0E1D20), Color(0xFF49686E), Color(0xFF2A4146), Color(0xFF0E1D20), Color(0xFFEBF5F7)),
    Skin("Sage", "সেজ", false, Color(0xFFEEF4EE), Color(0xFFFAFCFA), Color(0xFFDDE9DD), Color(0xFFFFFFFF), Color(0xFFD4E2D4), Color(0xFFD4E2D4), Color(0xFF0E200E), Color(0xFF496E49), Color(0xFF2A462A), Color(0xFF0E200E), Color(0xFFEEF4EE)),
    Skin("Meadow", "তৃণভূমি", false, Color(0xFFEFF6EC), Color(0xFFFBFCFA), Color(0xFFE0EDD9), Color(0xFFFFFFFF), Color(0xFFD7E8CF), Color(0xFFD7E8CF), Color(0xFF14200E), Color(0xFF566E49), Color(0xFF33462A), Color(0xFF14200E), Color(0xFFEFF6EC)),
    Skin("Lilac", "লাইল্যাক", false, Color(0xFFF1EBF7), Color(0xFFFBFAFC), Color(0xFFE3D6F0), Color(0xFFFFFFFF), Color(0xFFDBCBEB), Color(0xFFDBCBEB), Color(0xFF170E20), Color(0xFF5C496E), Color(0xFF382A46), Color(0xFF170E20), Color(0xFFF1EBF7)),
    Skin("Lemon", "লেবু", false, Color(0xFFF9F7E9), Color(0xFFFCFCFA), Color(0xFFF2F0D4), Color(0xFFFFFFFF), Color(0xFFEFECC8), Color(0xFFEFECC8), Color(0xFF201F0E), Color(0xFF6E6B49), Color(0xFF46442A), Color(0xFF201F0E), Color(0xFFF9F7E9)),
    Skin("Aqua", "অ্যাকোয়া", false, Color(0xFFEBF7F5), Color(0xFFFAFCFC), Color(0xFFD8EEEA), Color(0xFFFFFFFF), Color(0xFFCDEAE5), Color(0xFFCDEAE5), Color(0xFF0E201D), Color(0xFF496E68), Color(0xFF2A4641), Color(0xFF0E201D), Color(0xFFEBF7F5)),
    Skin("Stone", "পাথর", false, Color(0xFFF2F1F0), Color(0xFFFCFBFB), Color(0xFFE6E3E0), Color(0xFFFFFFFF), Color(0xFFDFDCD8), Color(0xFFDFDCD8), Color(0xFF20180E), Color(0xFF6E5F49), Color(0xFF463A2A), Color(0xFF20180E), Color(0xFFF2F1F0)),
    Skin("Coral", "প্রবাল", false, Color(0xFFF9EBE9), Color(0xFFFCFAFA), Color(0xFFF2D8D4), Color(0xFFFFFFFF), Color(0xFFEFCDC8), Color(0xFFEFCDC8), Color(0xFF20100E), Color(0xFF6E4E49), Color(0xFF462E2A), Color(0xFF20100E), Color(0xFFF9EBE9)),
)

/** v0.1.456: the look of the phone's own date box: light like the app, and dark only while the app itself is dark (it was always black). */
internal val dateBoxTheme: Int get() = if (UiSettings.shownDark) android.R.style.Theme_Material_Dialog else android.R.style.Theme_Material_Light_Dialog

/** A page without settings of its own. */
private val NO_STYLE = PageStyle()

/** User choices that change the whole UI: colour theme, accent colour and language. Saved on the device. */
object UiSettings {
    private var keptDark by mutableStateOf(false)
    private var keptSkin by mutableStateOf(0)

    /** v0.1.456: may this skin be shown? The dark skins are switched off together with the dark look ([Features.darkMode]). */
    internal fun skinShown(index: Int): Boolean = Features.darkMode || SKINS.getOrNull(index)?.dark != true

    // v0.1.361: the app starts in the light theme (the white light look)
    // v0.1.456: while the dark look is switched off it is light whatever was chosen earlier, here or on another phone of the account
    var dark: Boolean
        get() = Features.darkMode && keptDark
        set(value) { keptDark = value }
    /** Index of the chosen skin in [SKINS] (0 = standard look that follows [dark]). Changes apply at once, no restart. */
    var skin: Int
        get() = if (skinShown(keptSkin)) keptSkin else 0
        set(value) { keptSkin = value }

    /** v0.1.456: the settings of single pages without the dark look while that is switched off; a page that had nothing else of its own is left out. */
    private fun lightPages(all: Map<String, PageStyle>): Map<String, PageStyle> =
        if (Features.darkMode) all
        else all.mapValues { (_, s) -> s.copy(dark = s.dark?.takeIf { !it }, skin = s.skin?.takeIf { skinShown(it) }) }.filterValues { !it.isEmpty }

    /** v0.1.456: settings that come from outside (the account, a backup, Remote Config) without the dark look while that is switched off. */
    fun lightOnly(values: Map<String, String>): Map<String, String> = if (Features.darkMode) values else values.mapValues { (key, value) ->
        when (key) {
            "dark" -> "false"
            "skin" -> if (skinShown(value.toIntOrNull() ?: 0)) value else "0"
            SettingsSpec.PAGES_KEY -> PageStyles.encode(lightPages(PageStyles.decode(value)))
            else -> value
        }
    }
    /** Index of the accent colour in [ACCENTS]. */
    var accent by mutableStateOf(0)
    var bangla by mutableStateOf(false)
    /** Language of the open tool page only (null = follow the app language). Reset when the page closes or the app language changes. */
    var pageLang by mutableStateOf<Boolean?>(null)
    /** True when the texts on screen should be Bangla: the page language if one is set, else the app language. */
    val shownBangla: Boolean get() = pageLang ?: here.bangla ?: bangla

    // ---- Settings of single pages (the gear in the top bar) ----

    /** The settings of the pages that differ from the whole app, by page name (see [PageStyles]). */
    var pages by mutableStateOf<Map<String, PageStyle>>(emptyMap())
    /** Where the user is; set by the calculator screen. */
    var nav by mutableStateOf<AppNav?>(null)
    /** True while the page with all settings is shown: it follows the whole app only. */
    var allSettingsOpen by mutableStateOf(false)
    /** The page whose own settings are being changed (null = that box is closed). */
    var pageSheet by mutableStateOf<String?>(null)

    /** The name of the page now shown. */
    val pageId: String
        get() = nav?.let { PageStyles.idOf(it.screen.name, it.tool, sci) } ?: PageStyles.HOME
    /** The own settings of the page now shown (nothing own while all settings are open). */
    val here: PageStyle get() = if (allSettingsOpen) NO_STYLE else pages[pageId] ?: NO_STYLE

    /** What is really shown: the settings of the page, else those of the whole app. */
    // While an app theme is on, the skins are not used (the theme brings both a light and a dark version)
    val shownSkin: Int get() = if (appTheme > 0) 0 else here.skinFor(skin).coerceIn(0, SKINS.size - 1).let { if (skinShown(it)) it else 0 }
    val shownDark: Boolean get() = Features.darkMode && (SKINS[shownSkin]?.dark ?: here.dark ?: dark)
    val shownAccent: Int get() = (here.accent ?: accent).coerceIn(0, ACCENTS.size - 1)
    val shownFullScreen: Boolean get() = here.full ?: fullScreen
    /** How much larger or smaller the texts of this page are (1 = usual). */
    val textFactor: Float get() = (here.text ?: 100) / 100f

    /** Saves the settings of one page on the phone and in the account. */
    fun setPage(context: Context, id: String, style: PageStyle) {
        pages = PageStyles.put(pages, id, style)
        // A language chosen for the page takes over from the one chosen with the globe
        pageLang = null
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(SettingsSpec.PAGES_KEY, PageStyles.encode(pages)).apply()
        changed()
    }
    /** The unit lengths are shown in by default (a name from MeasureMath.UNITS; millimetre unless changed). */
    var lengthUnit by mutableStateOf("mm")

    /** The stamp line under result pictures (name, version, date... as chosen in the Settings). Kept on this phone only. */
    var stamp by mutableStateOf(com.lantechbd.onemate.engine.StampOptions())

    /** The last look chosen for QR code pictures (box size, padding, border, colours...). Kept on this phone only. */
    var qrStyle by mutableStateOf(com.lantechbd.onemate.engine.QrStyle())

    fun saveStamp(context: Context, value: com.lantechbd.onemate.engine.StampOptions) {
        stamp = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("stamp", value.encode()).apply()
    }

    fun saveQrStyle(context: Context, value: com.lantechbd.onemate.engine.QrStyle) {
        qrStyle = value.clamped()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("qrStyle", qrStyle.encode()).apply()
    }
    /** Colour of the pull handles (ARGB); 0 = follow the accent colour. Kept on this phone only. */
    var handleColor by mutableStateOf(0)
    /** Developer mode: tapping a design part opens its colour editor. Turned on in Settings after a check; kept on this phone only. */
    var devMode by mutableStateOf(false)

    /** Tool keys (Equation, Matrix, Graph, ...) on the Scientific keypad; off by default because the More sheet has them. */
    var sciTools by mutableStateOf(false)
    /** True when the purple More box also stands on the Scientific keyboard. */
    var sciMore by mutableStateOf(false)
    /** True when the More page opens with every group already open. */
    var moreOpenAll by mutableStateOf(false)
    /** True when the small Favorite and Pin icons show on the tiles of the More page; off by default (a long press opens the same choices). */
    var markIcons by mutableStateOf(false)
    /** True when a working calculator shows the small "Open" tag on its tile in the lists; off by default ("Partial" and "Soon" always show). */
    var openTags by mutableStateOf(false)
    /** The look of the More page chosen for the light theme and for the dark theme (numbers of HomeStyles.all). Kept on this phone only. */
    /** Look of the Settings page (0 to 19, see SettingsThemes), kept for the light and the dark theme apart; 1 = Grouped list. */
    var setThemeLight by mutableStateOf(SettingsThemes.DEFAULT)
    var setThemeDark by mutableStateOf(SettingsThemes.DEFAULT)
    val setTheme: Int get() = if (shownDark) setThemeDark else setThemeLight
    /** The app theme that is on (0 = the standard look, n = AppThemes.all[n - 1]). A theme sets colours, accent, key styles and the home style. */
    var appTheme by mutableStateOf(0)
    var homeStyleLight by mutableStateOf(HomeStyles.DEFAULT_LIGHT)
    var homeStyleDark by mutableStateOf(HomeStyles.DEFAULT_DARK)

    /** The look of the More page that is shown now: the one chosen for the theme that is on. */
    val homeStyle: Int get() = HomeStyles.lightTwin(if (shownDark) homeStyleDark else homeStyleLight)

    /** The keyboard styles of the Basic and of the Scientific keyboard (numbers of KeyStyles.all). Kept on this phone only. */
    var basicKeys by mutableStateOf(KeyStyles.DEFAULT_BASIC)
    var sciKeys by mutableStateOf(KeyStyles.DEFAULT_SCI)
    /** The dark theme's own keyboard styles; -1 while it follows the choice above. */
    var basicKeysDark by mutableStateOf(-1)
    var sciKeysDark by mutableStateOf(-1)
    /** The look of the two rows of small keys and of the box around the answer (numbers of BarStyles.all), for the light and the dark theme. */
    var barLight by mutableStateOf(BarStyles.DEFAULT)
    var barDark by mutableStateOf(BarStyles.DEFAULT)
    /** The box around the answer (numbers of BarStyles.cards), for the light and the dark theme. */
    var cardLight by mutableStateOf(DEFAULT_CARD)
    var cardDark by mutableStateOf(DEFAULT_CARD)
    /** The grey box (number 11 of BarStyles.cards) is the standard box around the answer. */
    const val DEFAULT_CARD = 1
    /** True once the first-run guide was finished or skipped. It starts true so nothing flashes before [load]. */
    var guideSeen by mutableStateOf(true)

    /** On-screen mouse, each as a bar from 0 to 100 % (50 % = standard): pointer speed and acceleration. */
    var mouseSpeed by mutableStateOf(50f)
    var mouseAccel by mutableStateOf(50f)
    /** Double-click speed: higher = the two clicks must come quicker. */
    var mouseDouble by mutableStateOf(50f)
    /** Two-finger scroll speed. */
    var mouseScroll by mutableStateOf(50f)
    /** Pointer size. */
    var mouseSize by mutableStateOf(50f)
    /** True = a short tap on the dotted pad is a click. */
    var mouseTap by mutableStateOf(false)
    /** True = the right button is the main button (left hand). */
    var mouseRight by mutableStateOf(false)

    /** Pad design (see PadForm: 0 small, 1 bigger body, 2 arrows outside, 3 wide, 4 wings, 5 drawer). */
    var padDesign by mutableStateOf(6)
    /** Pad size bars and its place as a share of the free screen room (padY 100 = at the bottom). */
    var padWide by mutableStateOf(50f)
    var padTall by mutableStateOf(50f)
    var padX by mutableStateOf(50f)
    var padY by mutableStateOf(100f)
    /** While the phone keyboard is open: 0 wide low pad, 1 slim bar, 2 pad moves up, 3 bubble. */
    var padTyping by mutableStateOf(0)
    /** A key that swaps the phone keyboard and a large pad. */
    var padSwap by mutableStateOf(true)
    /** Look of the wheel: 0 grey ribs, 1 amber gear, 2 light lines. */
    var wheelStyle by mutableStateOf(0)
    var padFold by mutableStateOf(true)
    var padKeyRow by mutableStateOf(false)
    var padEditRow by mutableStateOf(true)
    var padLoupe by mutableStateOf(false)
    var padFade by mutableStateOf(false)
    var padTuck by mutableStateOf(false)
    var padTwoTap by mutableStateOf(true)
    var padMagnet by mutableStateOf(false)
    /** Colours of the mouse pad: 0 porcelain white, 1 graphite black, 2 white with amber buttons. */
    var padColor by mutableStateOf(1)
    /** v0.1.413: true once the owner of the phone has chosen a pad colour; until then the light look shows Paper (9). */
    var padColorSet by mutableStateOf(false)
    /** v0.1.413: the pad colour in use: the chosen one, or Paper in the light look while none was chosen. */
    // v0.1.419 (owner, sample M1): Midnight blue (4) is the pad of the light look until the user picks one
    fun padIndex(): Int = if (!padColorSet && WhiteLook.on) 4 else padColor
    /** The animation of a keypad swipe (see FlipMath): 1 the light sweep (standard), 0 the page turn. */
    var flipStyle by mutableStateOf(1)
    /** The look of the Settings page: 0 list, 1 tabs, 2 fold (see SettingsLayout). */
    var settingsStyle by mutableStateOf(com.lantechbd.onemate.engine.SettingsLayout.FOLD)
    /** True when the gear of single pages is shown in the top bar. */
    var pageGear by mutableStateOf(false)
    /** Look of the blinking mouse key: 0 a ring, 1 a ring on a purple circle. */
    var mouseBlink by mutableStateOf(0)
    /** Which mouse sign the key in the small-key row shows (see MouseIcons). */
    var mouseIcon by mutableStateOf(0)
    /** The mouse sign without stroke: a filled body instead of lines. */
    var mouseIconSolid by mutableStateOf(false)
    /** The touch pad with its outlines (frames of the pad, area and buttons); off = no outlines. */
    var padStroke by mutableStateOf(false)

    /** Text size of the big result, 0..100 % (50 = standard). */
    var resultSize by mutableStateOf(50f)
    /** Text size of the key names on the sideways Scientific keypad, 0..100 % (50 = standard). */
    var landKeyText by mutableStateOf(50f)

    fun saveTextSizes(context: Context) {
        resultSize = MouseTuning.snap(resultSize)
        landKeyText = MouseTuning.snap(landKeyText)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat("resultSizePct", resultSize).putFloat("landKeyTextPct", landKeyText).apply()
    }

    /** True = the phone's status and navigation bars are hidden while the app is on the screen. */
    var fullScreen by mutableStateOf(false)

    fun saveFullScreen(context: Context, value: Boolean) {
        fullScreen = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("fullScreen", value).apply()
    }

    /** Saves all mouse settings on this phone and in the account (values are held inside their limits). */
    fun saveMouse(context: Context) {
        storeMouse(context)
        changed()
    }

    private fun storeMouse(context: Context) {
        mouseSpeed = MouseTuning.snap(mouseSpeed)
        mouseAccel = MouseTuning.snap(mouseAccel)
        mouseDouble = MouseTuning.snap(mouseDouble)
        mouseScroll = MouseTuning.snap(mouseScroll)
        mouseSize = MouseTuning.snap(mouseSize)
        padWide = MouseTuning.snap(padWide)
        padTall = MouseTuning.snap(padTall)
        padX = MouseTuning.snap(padX)
        padY = MouseTuning.snap(padY)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat("mouseSpeedPct", mouseSpeed).putFloat("mouseAccelPct", mouseAccel).putFloat("mouseDoublePct", mouseDouble)
            .putFloat("mouseScrollPct", mouseScroll).putFloat("mouseSizePct", mouseSize)
            .putBoolean("mouseTap", mouseTap).putBoolean("mouseRight", mouseRight)
            .putInt("padDesign", padDesign).putFloat("padWide", padWide).putFloat("padTall", padTall)
            .putFloat("padX", padX).putFloat("padY", padY).putInt("padTyping", padTyping).putBoolean("padSwap", padSwap)
            .putInt("wheelStyle", wheelStyle).putBoolean("padFold", padFold).putBoolean("padKeyRow", padKeyRow)
            .putBoolean("padEditRow", padEditRow).putBoolean("padLoupe", padLoupe).putBoolean("padFade", padFade)
            .putBoolean("padTuck", padTuck).putBoolean("padTwoTap", padTwoTap).putBoolean("padMagnet", padMagnet)
            .putInt("mouseBlink", mouseBlink).putInt("padColor", padColor).putBoolean("padColorSet", padColorSet).putInt("mouseIcon", mouseIcon).putBoolean("mouseIconSolid", mouseIconSolid).putBoolean("padStroke", padStroke)
            .apply()
    }

    private fun loadPad(p: android.content.SharedPreferences) {
        padDesign = p.getInt("padDesign", 6).coerceIn(0, SettingsSpec.PAD_DESIGN_MAX)
        // The plain pad (no key rows) became the standard design: switch to it once, then the choice is the user's again
        if (!p.getBoolean("padPlainSeen", false)) {
            padDesign = 6
            p.edit().putInt("padDesign", 6).putBoolean("padPlainSeen", true).apply()
        }
        padWide = MouseTuning.snap(p.getFloat("padWide", 50f))
        padTall = MouseTuning.snap(p.getFloat("padTall", 50f))
        padX = MouseTuning.snap(p.getFloat("padX", 50f))
        padY = MouseTuning.snap(p.getFloat("padY", 100f))
        padTyping = p.getInt("padTyping", 0).coerceIn(0, SettingsSpec.PAD_TYPING_MAX)
        padSwap = p.getBoolean("padSwap", true)
        wheelStyle = p.getInt("wheelStyle", 0).coerceIn(0, SettingsSpec.WHEEL_STYLE_MAX)
        padFold = p.getBoolean("padFold", true)
        padKeyRow = p.getBoolean("padKeyRow", false)
        padEditRow = p.getBoolean("padEditRow", true)
        padLoupe = p.getBoolean("padLoupe", false)
        padFade = p.getBoolean("padFade", false)
        padTuck = p.getBoolean("padTuck", false)
        padTwoTap = p.getBoolean("padTwoTap", true)
        padMagnet = p.getBoolean("padMagnet", false)
        mouseBlink = p.getInt("mouseBlink", 0).coerceIn(0, SettingsSpec.MOUSE_BLINK_MAX)
        mouseIcon = p.getInt("mouseIcon", 0).coerceIn(0, MouseIcons.all.size - 1)
        mouseIconSolid = p.getBoolean("mouseIconSolid", false)
        padStroke = p.getBoolean("padStroke", false)
        padColor = p.getInt("padColor", 1).coerceIn(0, SettingsSpec.PAD_COLOR_MAX)
        padColorSet = p.getBoolean("padColorSet", false)
        // v0.1.368: the graphite pad without outlines is the standard look, the same in the light and the dark theme: switch to it once,
        // then the choice is the user's again
        if (!p.getBoolean("padLookSeen368", false)) {
            padStroke = false
            padColor = 1
            p.edit().putBoolean("padStroke", false).putInt("padColor", 1).putBoolean("padLookSeen368", true).apply()
        }
    }

    /** The pad goes back to its standard size and place. */
    fun resetPadSize(context: Context) {
        padWide = 50f; padTall = 50f; padX = 50f; padY = 100f
        saveMouse(context)
    }

    fun saveSciTools(context: Context, value: Boolean) {
        sciTools = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("sciTools", value).apply()
    }

    fun saveSciMore(context: Context, value: Boolean) {
        sciMore = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("sciMore", value).apply()
    }

    /** Chooses the look of the Settings page for the theme that is on now (light and dark keep their own choice). */
    fun saveSetTheme(context: Context, value: Int) {
        val v = value.coerceIn(0, SettingsThemes.COUNT - 1)
        val e = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (shownDark) { setThemeDark = v; e.putInt("setThemeD", v) } else { setThemeLight = v; e.putInt("setThemeL", v) }
        e.apply()
    }

    /** Chooses the look of the More page for the theme that is on now (light and dark keep their own choice). */
    fun saveHomeStyle(context: Context, value: Int) {
        val v = value.coerceIn(0, HomeStyles.all.size - 1)
        val e = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (shownDark) { homeStyleDark = v; e.putInt("homeStyleD", v) } else { homeStyleLight = v; e.putInt("homeStyleL", v) }
        e.apply()
    }

    /** Switches an app theme on (0 = the standard look). The theme also chooses the keyboard styles and the More page look that go with it. */
    fun saveAppTheme(context: Context, value: Int) {
        val v = value.coerceIn(0, AppThemes.all.size)
        appTheme = v
        val th = AppThemes.all.getOrNull(v - 1)
        val e = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        e.putInt("appTheme", v)
        // Corner of the More page: the grid look uses D (and its dark twin), the section look uses L (and its dark twin)
        homeStyleLight = if (th == null || th.grid) HomeStyles.DEFAULT_LIGHT else 11
        homeStyleDark = if (th == null || th.grid) HomeStyles.DEFAULT_DARK else 17
        e.putInt("homeStyleL", homeStyleLight).putInt("homeStyleD", homeStyleDark)
        basicKeys = th?.basicKeys ?: KeyStyles.DEFAULT_BASIC
        sciKeys = th?.sciKeys ?: KeyStyles.DEFAULT_SCI
        e.putInt("basicKeys", basicKeys).putInt("sciKeys", sciKeys)
        // A theme brings one look for both the light and the dark side
        basicKeysDark = -1; sciKeysDark = -1; barLight = BarStyles.DEFAULT; barDark = BarStyles.DEFAULT; cardLight = DEFAULT_CARD; cardDark = DEFAULT_CARD
        e.putInt("basicKeysD", -1).putInt("sciKeysD", -1).putInt("barL", BarStyles.DEFAULT).putInt("barD", BarStyles.DEFAULT).putInt("cdL", DEFAULT_CARD).putInt("cdD", DEFAULT_CARD)
        // The Settings page follows the theme too: tiles in two columns for a tile theme, the grouped list otherwise
        val setLook = if (th != null && th.tileSettings) SettingsThemes.TILES else SettingsThemes.DEFAULT
        setThemeLight = setLook; setThemeDark = setLook
        e.putInt("setThemeL", setLook).putInt("setThemeD", setLook)
        e.apply()
        changed()
    }

    fun saveBasicKeys(context: Context, value: Int) {
        basicKeys = value.coerceIn(0, KeyStyles.all.size - 1)
        basicKeysDark = -1
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("basicKeys", basicKeys).putInt("basicKeysD", -1).apply()
    }

    fun saveSciKeys(context: Context, value: Int) {
        sciKeys = value.coerceIn(0, KeyStyles.all.size - 1)
        sciKeysDark = -1
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("sciKeys", sciKeys).putInt("sciKeysD", -1).apply()
    }

    /**
     * Saves what the keyboard lab shows: keyboard style [key] for the Basic ([sci] false) or the Scientific keyboard, and the row and answer
     * look [bar], for the light theme, the dark theme or both. The theme that is not chosen keeps what it had.
     */
    fun saveKeyLab(context: Context, sci: Boolean, key: Int, bar: Int, card: Int, light: Boolean, dark: Boolean) {
        val k = key.coerceIn(0, KeyStyles.all.size - 1)
        val b = bar.coerceIn(0, BarStyles.all.size - 1)
        if (sci) {
            val keepDark = if (sciKeysDark >= 0) sciKeysDark else sciKeys
            if (light) sciKeys = k
            sciKeysDark = if (dark) k else keepDark
        } else {
            val keepDark = if (basicKeysDark >= 0) basicKeysDark else basicKeys
            if (light) basicKeys = k
            basicKeysDark = if (dark) k else keepDark
        }
        val c = card.coerceIn(0, BarStyles.cards.size - 1)
        if (light) { barLight = b; cardLight = c }
        if (dark) { barDark = b; cardDark = c }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("basicKeys", basicKeys).putInt("sciKeys", sciKeys).putInt("basicKeysD", basicKeysDark).putInt("sciKeysD", sciKeysDark)
            .putInt("barL", barLight).putInt("barD", barDark).putInt("cdL", cardLight).putInt("cdD", cardDark).apply()
    }

    fun saveOpenTags(context: Context, value: Boolean) {
        openTags = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("openTags", value).apply()
    }

    fun saveMarkIcons(context: Context, value: Boolean) {
        markIcons = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("markIcons", value).apply()
    }

    fun saveMoreOpenAll(context: Context, value: Boolean) {
        moreOpenAll = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("moreOpenAll", value).apply()
    }

    /** False shows the first-run guide (again). */
    fun saveGuideSeen(context: Context, value: Boolean) {
        guideSeen = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("guideSeen", value).apply()
    }

    fun saveHandleColor(context: Context, value: Int) {
        handleColor = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("handleColor", value).apply()
    }

    fun saveDevMode(context: Context, value: Boolean) {
        devMode = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("devMode", value).apply()
    }

    /** Rising bubbles above the More chip (can be switched off). */
    var bubbles by mutableStateOf(false)
    /** Landscape Scientific screen: false = scientific keys on the left, display and number keys on the right; true = swapped. */
    var landSwap by mutableStateOf(false)
    /** Sideways Basic screen: false = display and small keys on the left, number keys on the right; true = swapped. */
    var landSwapBasic by mutableStateOf(false)
    /** The calculator turns with the phone (even when the phone's own auto-rotate is off). The top-bar icon switches it. */
    var autoRotate by mutableStateOf(true)
    /** Significant digits of a shown result (6 to 15). */
    var digits by mutableStateOf(10)
    /** How often the More button was opened and when last (milliseconds): the attention animation of the top-bar button follows them. */
    var moreOpens by mutableStateOf(0)
    var moreLastOpen by mutableStateOf(0L)
    /** Time of the newest blink of the More button; every More button on the screen animates when it changes. */
    var moreBlinkAt by mutableStateOf(0L)
    var rotateTaps by mutableStateOf(0)
    /** How many Undo and Redo steps are kept (0 to 1000 each). */
    var undoLimit by mutableStateOf(200)
    var redoLimit by mutableStateOf(200)
    var rotateLastTap by mutableStateOf(0L)
    /** Gentle colour blink of the whole More chip (can be switched off). */
    var blink by mutableStateOf(true)
    /** v0.1.429: off = only "=" puts a calculation in the history; on = a finished calculation is also kept on AC or on leaving. */
    var keepLive by mutableStateOf(false)
    /** Number of the blink colour in [BLINK_COLORS]. */
    var blinkColor by mutableStateOf(0)
    /** Number of the background colour of the More button in [MORE_COLORS]. */
    var moreColor by mutableStateOf(0)
    /** Country of the user (two letters) and its money symbol. Follows the GPS position, then the SIM. */
    var country by mutableStateOf("BD")
    var currency by mutableStateOf("\u09F3")
    /** Keyboard size factor (1.0 = standard). Changed by dragging the handle above the keys. */
    var keyScale by mutableStateOf(DEFAULT_KEY_SCALE)
    /** One-hand mode: OFF = standard keypad; LEFT / RIGHT = keypad smaller and fixed on that side of the screen. */
    var handSide by mutableStateOf(HandSide.OFF)
    /** Key click sound (follows the phone's own touch-sound setting too). Off by default. */
    var sound by mutableStateOf(false)
    /** Scientific mode on (true) or Basic mode (false). Not saved: a new start of the app always opens the Basic mode. */
    var sci by mutableStateOf(false)
    /** Angle unit the Scientific mode starts with: 0 = degrees, 1 = radians, 2 = gradians. */
    var angle by mutableStateOf(0)
    /** Result style the Scientific mode starts with: 0 = Norm, 1 = Fix, 2 = Sci. */
    var resultStyle by mutableStateOf(0)
    /** Scientific keypad: 0 = compact (small keys, 30 functions on the first page), 1 = classic (the earlier, larger keys). */
    var keypadStyle by mutableStateOf(0)
    /** Scientific mode starts with SI letters on (12.5k). */
    var si by mutableStateOf(false)
    /** True while the language follows the phone's language (no hand-made choice saved). */
    var langAuto by mutableStateOf(true)
    /** Called after any saved setting changed; the account sync listens here. */
    var onChanged: (() -> Unit)? = null
    private var batching = false
    private fun changed() { if (!batching) onChanged?.invoke() }
    /** Standard keyboard size: the four key rows plus the function row are about 360dp high. Cannot be made smaller. */
    const val DEFAULT_KEY_SCALE = 1.0859f

    private const val PREFS = "ui_settings"

    /**
     * The group (a category name or "all") whose Default button was pressed last, or null. Its settings from before that press
     * are kept on the phone (one level), so a Previous button can bring them back.
     */
    var previousScope by mutableStateOf<String?>(null)

    private fun encodeMap(m: Map<String, String>): String = m.entries.joinToString(";") { it.key + "=" + it.value }
    private fun decodeMap(s: String): Map<String, String> =
        s.split(";").mapNotNull { e -> e.indexOf('=').takeIf { it > 0 }?.let { e.substring(0, it) to e.substring(it + 1) } }.toMap()

    /** Before the name of a phone-only setting kept for the Previous button. */
    private const val PREV_LOCAL = "prevLocal_"

    /** The value now of a setting that stays on this phone (see [applyLocal]). */
    private fun localValue(key: String): String = when (key) {
        "fullScreen" -> fullScreen.toString()
        "handleColor" -> handleColor.toString()
        "sciTools" -> sciTools.toString()
        "sciMore" -> sciMore.toString()
        "moreOpenAll" -> moreOpenAll.toString()
        "markIcons" -> markIcons.toString()
        "openTags" -> openTags.toString()
        "setThemeL" -> setThemeLight.toString()
        "setThemeD" -> setThemeDark.toString()
        "appTheme" -> appTheme.toString()
        "homeStyleL" -> homeStyleLight.toString()
        "homeStyleD" -> homeStyleDark.toString()
        "basicKeys" -> basicKeys.toString()
        "sciKeys" -> sciKeys.toString()
        "basicKeysD" -> basicKeysDark.toString()
        "sciKeysD" -> sciKeysDark.toString()
        "barL" -> barLight.toString()
        "barD" -> barDark.toString()
        "cdL" -> cardLight.toString()
        "cdD" -> cardDark.toString()
        "stamp" -> stamp.encode()
        "resultSize" -> resultSize.toString()
        "landKeyText" -> landKeyText.toString()
        "undoLimit" -> undoLimit.toString()
        "redoLimit" -> redoLimit.toString()
        else -> ""
    }

    /** Sets and saves settings that stay on this phone; a missing name is left as it is. */
    private fun applyLocal(context: Context, values: Map<String, String>) {
        values["fullScreen"]?.let { saveFullScreen(context, it.toBoolean()) }
        values["handleColor"]?.toIntOrNull()?.let { saveHandleColor(context, it) }
        values["sciTools"]?.let { saveSciTools(context, it.toBoolean()) }
        values["sciMore"]?.let { saveSciMore(context, it.toBoolean()) }
        values["moreOpenAll"]?.let { saveMoreOpenAll(context, it.toBoolean()) }
        values["markIcons"]?.let { saveMarkIcons(context, it.toBoolean()) }
        values["openTags"]?.let { saveOpenTags(context, it.toBoolean()) }
        // The look of the More page is kept for the light and the dark theme apart
        val e = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        values["setThemeL"]?.toIntOrNull()?.let { setThemeLight = it.coerceIn(0, SettingsThemes.COUNT - 1); e.putInt("setThemeL", setThemeLight) }
        values["setThemeD"]?.toIntOrNull()?.let { setThemeDark = it.coerceIn(0, SettingsThemes.COUNT - 1); e.putInt("setThemeD", setThemeDark) }
        values["appTheme"]?.toIntOrNull()?.let { appTheme = it.coerceIn(0, AppThemes.all.size); e.putInt("appTheme", appTheme) }
        values["homeStyleL"]?.toIntOrNull()?.let { homeStyleLight = it.coerceIn(0, HomeStyles.all.size - 1); e.putInt("homeStyleL", homeStyleLight) }
        values["homeStyleD"]?.toIntOrNull()?.let { homeStyleDark = it.coerceIn(0, HomeStyles.all.size - 1); e.putInt("homeStyleD", homeStyleDark) }
        e.apply()
        values["basicKeys"]?.toIntOrNull()?.let { saveBasicKeys(context, it) }
        values["sciKeys"]?.toIntOrNull()?.let { saveSciKeys(context, it) }
        // The dark theme's own choices and the row looks come after the two lines above, which reset the dark side
        values["basicKeysD"]?.toIntOrNull()?.let { basicKeysDark = it.coerceIn(-1, KeyStyles.all.size - 1) }
        values["sciKeysD"]?.toIntOrNull()?.let { sciKeysDark = it.coerceIn(-1, KeyStyles.all.size - 1) }
        values["barL"]?.toIntOrNull()?.let { barLight = it.coerceIn(0, BarStyles.all.size - 1) }
        values["barD"]?.toIntOrNull()?.let { barDark = it.coerceIn(0, BarStyles.all.size - 1) }
        values["cdL"]?.toIntOrNull()?.let { cardLight = it.coerceIn(0, BarStyles.cards.size - 1) }
        values["cdD"]?.toIntOrNull()?.let { cardDark = it.coerceIn(0, BarStyles.cards.size - 1) }
        if (listOf("basicKeysD", "sciKeysD", "barL", "barD", "cdL", "cdD").any { it in values }) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt("basicKeysD", basicKeysDark).putInt("sciKeysD", sciKeysDark).putInt("barL", barLight).putInt("barD", barDark).putInt("cdL", cardLight).putInt("cdD", cardDark).apply()
        }
        values["stamp"]?.let { saveStamp(context, com.lantechbd.onemate.engine.StampOptions.decode(it)) }
        val sizes = values["resultSize"] != null || values["landKeyText"] != null
        values["resultSize"]?.toFloatOrNull()?.let { resultSize = it }
        values["landKeyText"]?.toFloatOrNull()?.let { landKeyText = it }
        if (sizes) saveTextSizes(context)
        val undo = values["undoLimit"]?.toIntOrNull()
        val redo = values["redoLimit"]?.toIntOrNull()
        if (undo != null || redo != null) setEditLimits(context, undo ?: undoLimit, redo ?: redoLimit)
    }

    /** Remembers the current settings before a Default press; nothing is kept when the press would change nothing. */
    private fun rememberBeforeDefault(context: Context, scope: String, target: Map<String, String>, local: Map<String, String> = emptyMap()) {
        val now = toMap()
        if (SettingsSpec.differences(now, target).isEmpty() && local.all { localValue(it.key) == it.value }) return
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val e = p.edit()
        p.all.keys.filter { it.startsWith(PREV_LOCAL) }.forEach { e.remove(it) }
        local.keys.forEach { e.putString(PREV_LOCAL + it, localValue(it)) }
        e.putString("prevMap", encodeMap(now)).putString("prevScope", scope).apply()
        previousScope = scope
    }

    /** Brings back the settings from before the last Default press (the whole state of that moment). */
    fun restorePrevious(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = p.getString("prevMap", null)?.let { decodeMap(it) } ?: return
        val local = p.all.entries.filter { it.key.startsWith(PREV_LOCAL) }.associate { it.key.removePrefix(PREV_LOCAL) to (it.value as? String).orEmpty() }
        val e = p.edit().remove("prevMap").remove("prevScope")
        local.keys.forEach { e.remove(PREV_LOCAL + it) }
        e.apply()
        previousScope = null
        apply(context, saved)
        applyLocal(context, local)
    }

    fun load(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        pages = lightPages(PageStyles.decode(p.getString(SettingsSpec.PAGES_KEY, "") ?: ""))
        previousScope = if (p.getString("prevMap", null) != null) p.getString("prevScope", null) else null
        // v0.1.361: the white light look is the standard look. A phone that ran an earlier build moves to it once
        // (light theme, standard look, Keyboard 2 with its standard key styles); after that the user's own choice is kept.
        if (!p.getBoolean("whiteLook361", false)) {
            p.edit().putBoolean("whiteLook361", true).putBoolean("dark", false).putInt("skin", 0).putInt("appTheme", 0)
                .putInt("basicKeys", KeyStyles.DEFAULT_BASIC).putInt("sciKeys", KeyStyles.DEFAULT_SCI)
                .putInt("barL", BarStyles.DEFAULT).putInt("cdL", DEFAULT_CARD)
                // v0.1.426.1: the box number written here already uses the new numbering, so the 0.1.225 renumbering
                // (which moved 1 to 2, the white "Soft card") and the 0.1.205 step must not run after it
                .putBoolean("cardOrder225", true).putBoolean("greyBoxSet", true).apply()
            K1.setOn(context, false)
        }
        // v0.1.426.1, once: phones that got the "Soft card" (2) from that renumbering on a new install go back to the
        // standard box (1), which shows no box in the simple light look, the same as after "Default all"
        if (!p.getBoolean("cardFix4261", false)) {
            val e = p.edit().putBoolean("cardFix4261", true)
            if (p.getInt("cdL", DEFAULT_CARD) == 2) e.putInt("cdL", DEFAULT_CARD)
            if (p.getInt("cdD", DEFAULT_CARD) == 2) e.putInt("cdD", DEFAULT_CARD)
            e.apply()
        }
        // Keyboard 1 keeps its own two settings (on, design)
        K1.load(context)
        dark = p.getBoolean("dark", false)
        skin = p.getInt("skin", 0).coerceIn(0, SKINS.size - 1)
        SKINS[skin]?.let { dark = it.dark }
        accent = p.getInt("accent", 0).coerceIn(0, ACCENTS.size - 1)
        // The Scientific / Basic choice is not kept between starts of the app (minimising keeps it, closing the app does not)
        sci = false
        angle = p.getInt("angle", 0).coerceIn(0, 2)
        resultStyle = p.getInt("resultStyle", 0).coerceIn(0, 2)
        si = p.getBoolean("si", false)
        keypadStyle = p.getInt("keypadStyle", 0).coerceIn(0, 1)
        langAuto = !p.contains("bangla")
        bubbles = p.getBoolean("bubbles", false)
        landSwap = p.getBoolean("landSwap", false)
        landSwapBasic = p.getBoolean("landSwapBasic", false)
        autoRotate = p.getBoolean("autoRotate", true)
        digits = p.getInt("digits", 10).coerceIn(6, 15)
        com.lantechbd.onemate.engine.NumberFormat.displayDigits = digits
        moreOpens = p.getInt("moreOpens", 0)
        moreLastOpen = p.getLong("moreLastOpen", 0L)
        rotateTaps = p.getInt("rotateTaps", 0)
        undoLimit = p.getInt("undoLimit", 200).coerceIn(0, 1000)
        redoLimit = p.getInt("redoLimit", 200).coerceIn(0, 1000)
        rotateLastTap = p.getLong("rotateLastTap", 0L)
        handleColor = p.getInt("handleColor", 0)
        devMode = p.getBoolean("devMode", false)
        sciTools = p.getBoolean("sciTools", false)
        sciMore = p.getBoolean("sciMore", false)
        moreOpenAll = p.getBoolean("moreOpenAll", false)
        markIcons = p.getBoolean("markIcons", false)
        openTags = p.getBoolean("openTags", false)
        setThemeLight = p.getInt("setThemeL", SettingsThemes.DEFAULT).coerceIn(0, SettingsThemes.COUNT - 1)
        setThemeDark = p.getInt("setThemeD", SettingsThemes.DEFAULT).coerceIn(0, SettingsThemes.COUNT - 1)
        appTheme = p.getInt("appTheme", 0).coerceIn(0, AppThemes.all.size)
        homeStyleLight = p.getInt("homeStyleL", HomeStyles.DEFAULT_LIGHT).coerceIn(0, HomeStyles.all.size - 1)
        homeStyleDark = p.getInt("homeStyleD", HomeStyles.DEFAULT_DARK).coerceIn(0, HomeStyles.all.size - 1)
        basicKeys = p.getInt("basicKeys", KeyStyles.DEFAULT_BASIC).coerceIn(0, KeyStyles.all.size - 1)
        sciKeys = p.getInt("sciKeys", KeyStyles.DEFAULT_SCI).coerceIn(0, KeyStyles.all.size - 1)
        basicKeysDark = p.getInt("basicKeysD", -1).coerceIn(-1, KeyStyles.all.size - 1)
        sciKeysDark = p.getInt("sciKeysD", -1).coerceIn(-1, KeyStyles.all.size - 1)
        barLight = p.getInt("barL", BarStyles.DEFAULT).coerceIn(0, BarStyles.all.size - 1)
        barDark = p.getInt("barD", BarStyles.DEFAULT).coerceIn(0, BarStyles.all.size - 1)
        // Once (0.1.225): the standard box moved from number 11 to number 1 of the list, so a saved number follows its box
        if (!p.getBoolean("cardOrder225", false)) {
            val oldLight = p.getInt("cdL", 11)
            val oldDark = p.getInt("cdD", 11)
            val newLight = if (oldLight == 11) 1 else if (oldLight in 1..10) oldLight + 1 else oldLight
            val newDark = if (oldDark == 11) 1 else if (oldDark in 1..10) oldDark + 1 else oldDark
            p.edit().putBoolean("cardOrder225", true).putInt("cdL", newLight).putInt("cdD", newDark).apply()
        }
        cardLight = p.getInt("cdL", DEFAULT_CARD).coerceIn(0, BarStyles.cards.size - 1)
        cardDark = p.getInt("cdD", DEFAULT_CARD).coerceIn(0, BarStyles.cards.size - 1)
        // Once (0.1.205): a phone that still has "no box" gets the new grey box; later choices are kept as they are
        if (!p.getBoolean("greyBoxSet", false)) {
            if (cardLight == 0) cardLight = DEFAULT_CARD
            if (cardDark == 0) cardDark = DEFAULT_CARD
            p.edit().putBoolean("greyBoxSet", true).putInt("cdL", cardLight).putInt("cdD", cardDark).apply()
        }
        guideSeen = p.getBoolean("guideSeen", false)
        mouseSpeed = MouseTuning.snap(p.getFloat("mouseSpeedPct", MouseTuning.DEFAULT))
        mouseAccel = MouseTuning.snap(p.getFloat("mouseAccelPct", MouseTuning.DEFAULT))
        mouseDouble = MouseTuning.snap(p.getFloat("mouseDoublePct", MouseTuning.DEFAULT))
        mouseScroll = MouseTuning.snap(p.getFloat("mouseScrollPct", MouseTuning.DEFAULT))
        mouseSize = MouseTuning.snap(p.getFloat("mouseSizePct", MouseTuning.DEFAULT))
        resultSize = MouseTuning.snap(p.getFloat("resultSizePct", MouseTuning.DEFAULT))
        landKeyText = MouseTuning.snap(p.getFloat("landKeyTextPct", MouseTuning.DEFAULT))
        fullScreen = p.getBoolean("fullScreen", false)
        mouseTap = p.getBoolean("mouseTap", false)
        mouseRight = p.getBoolean("mouseRight", false)
        loadPad(p)
        lengthUnit = p.getString("lengthUnit", "mm") ?: "mm"
        stamp = com.lantechbd.onemate.engine.StampOptions.decode(p.getString("stamp", "") ?: "")
        qrStyle = com.lantechbd.onemate.engine.QrStyle.decode(p.getString("qrStyle", "") ?: "")
        blink = p.getBoolean("blink", true)
        keepLive = p.getBoolean("keepLive", false)
        flipStyle = p.getInt("flip", com.lantechbd.onemate.engine.FlipMath.SWEEP).coerceIn(0, com.lantechbd.onemate.engine.FlipMath.MAX)
        settingsStyle = p.getInt("setLook", com.lantechbd.onemate.engine.SettingsLayout.FOLD).coerceIn(0, com.lantechbd.onemate.engine.SettingsLayout.MAX)
        pageGear = p.getBoolean("pageGear", false)
        mouseOpens = p.getInt("mouseOpens", 0)
        blinkColor = p.getInt("blinkColor", 0).coerceIn(0, BLINK_COLORS.size - 1)
        moreColor = p.getInt("moreColor", 0).coerceIn(0, MORE_COLORS.size - 1)
        sound = p.getBoolean("sound", false)
        keyScale = p.getFloat("keyScale", DEFAULT_KEY_SCALE).coerceIn(DEFAULT_KEY_SCALE, 2.4f)
        handSide = HandSide.values().getOrElse(p.getInt("handSide", 0)) { HandSide.OFF }
        bangla = if (p.contains("bangla")) p.getBoolean("bangla", false)
        else systemIsBangla()
    }

    /** True when the phone's own language is Bengali. */
    fun systemIsBangla(): Boolean = Locale.getDefault().language == "bn"

    /** Adapts to the country: only the money symbol. The language follows the phone's language or the user's own choice. */
    fun applyCountry(context: Context, cc: String) {
        if (cc.length != 2) return
        country = cc.uppercase()
        currency = com.lantechbd.onemate.data.Countries.currencySymbol(cc).ifEmpty { "\u09F3" }
    }

    fun saveKeyScale(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putFloat("keyScale", keyScale).apply()
        changed()
    }

    fun saveHand(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("handSide", handSide.ordinal).apply()
        changed()
    }

    /** Double tap anywhere: every change goes back to the standard layout and key size. */
    fun resetAll(context: Context) {
        keyScale = DEFAULT_KEY_SCALE
        handSide = HandSide.OFF
        saveKeyScale(context)
        saveHand(context)
    }

    /** Switches Scientific / Basic. The choice only lives while the app is open. */
    fun setSci(@Suppress("UNUSED_PARAMETER") context: Context, value: Boolean) {
        sci = value
    }

    fun setSound(context: Context, value: Boolean) {
        sound = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("sound", value).apply()
        changed()
    }

    fun setLandSwap(context: Context, value: Boolean) {
        landSwap = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("landSwap", value).apply()
    }

    fun setLandSwapBasic(context: Context, value: Boolean) {
        landSwapBasic = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("landSwapBasic", value).apply()
    }

    fun setAutoRotate(context: Context, value: Boolean) {
        autoRotate = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("autoRotate", value).apply()
        changed()
    }

    fun setEditLimits(context: Context, undo: Int, redo: Int) {
        undoLimit = undo.coerceIn(0, 1000)
        redoLimit = redo.coerceIn(0, 1000)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("undoLimit", undoLimit).putInt("redoLimit", redoLimit).apply()
    }

    fun setDigits(context: Context, value: Int) {
        digits = value.coerceIn(6, 15)
        com.lantechbd.onemate.engine.NumberFormat.displayDigits = digits
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("digits", digits).apply()
        changed()
    }

    /** The user opened the More menu: counted, so the attention animation of the top-bar button calms down. */
    /** The auto-rotate switch was used: the hint blink rests for a day, and comes back rarely after that. */
    fun noteRotateUsed(context: Context) {
        rotateTaps += 1
        rotateLastTap = System.currentTimeMillis()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("rotateTaps", rotateTaps).putLong("rotateLastTap", rotateLastTap).apply()
    }

    fun noteMoreOpened(context: Context) {
        moreOpens += 1
        moreLastOpen = System.currentTimeMillis()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("moreOpens", moreOpens).putLong("moreLastOpen", moreLastOpen).apply()
    }

    /** Time of the newest blink of the mouse key (like [moreBlinkAt]). */
    var mouseBlinkAt by mutableStateOf(0L)
    /** How often the mouse was taken out on this phone: the word "Mouse" shows with the blink until the second time. */
    var mouseOpens by mutableStateOf(0)

    fun noteMouseBlink(context: Context) {
        mouseBlinkAt = System.currentTimeMillis()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong("mouseBlinkAt", mouseBlinkAt).apply()
    }

    fun noteMouseOpened(context: Context) {
        mouseOpens += 1
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("mouseOpens", mouseOpens).apply()
    }

    fun noteMoreBlink(context: Context) {
        moreBlinkAt = System.currentTimeMillis()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong("moreBlinkAt", moreBlinkAt).apply()
    }

    fun setBubbles(context: Context, value: Boolean) {
        bubbles = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("bubbles", value).apply()
        changed()
    }

    /**
     * A choice for the whole app made while a page with its own settings is on the screen: the page gives up that own setting,
     * so that the choice is seen at once.
     */
    private fun dropOwn(context: Context, change: (PageStyle) -> PageStyle) {
        val own = here
        if (!own.isEmpty && change(own) != own) setPage(context, pageId, change(own))
    }

    /** The sun / moon switch: goes back to the standard look in the chosen brightness. */
    fun setDark(context: Context, value: Boolean) {
        dropOwn(context) { it.copy(dark = null, skin = null) }
        dark = value
        skin = 0
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("dark", dark).putInt("skin", 0).apply()
        changed()
    }

    /** Picks a skin; the brightness follows the skin so the status bar and all text stay readable. */
    fun setSkin(context: Context, index: Int) {
        dropOwn(context) { it.copy(dark = null, skin = null) }
        skin = index.coerceIn(0, SKINS.size - 1)
        val sk = SKINS[skin]
        if (sk != null) dark = sk.dark
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("skin", skin).putBoolean("dark", dark).apply()
        changed()
    }

    fun setAccent(context: Context, index: Int) {
        dropOwn(context) { it.copy(accent = null) }
        accent = index.coerceIn(0, ACCENTS.size - 1)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("accent", accent).apply()
        changed()
    }

    fun setBangla(context: Context, value: Boolean) {
        dropOwn(context) { it.copy(bangla = null) }
        pageLang = null
        bangla = value
        langAuto = false
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("bangla", value).apply()
        changed()
    }

    fun setAngle(context: Context, value: Int) {
        angle = value.coerceIn(0, 2)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("angle", angle).apply()
        changed()
    }

    fun setResultStyle(context: Context, value: Int) {
        resultStyle = value.coerceIn(0, 2)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("resultStyle", resultStyle).apply()
        changed()
    }

    fun setKeepLive(context: Context, value: Boolean) {
        keepLive = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("keepLive", value).apply()
    }

    fun setBlink(context: Context, value: Boolean) {
        blink = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("blink", value).apply()
        changed()
    }

    fun setFlipStyle(context: Context, value: Int) {
        flipStyle = value.coerceIn(0, com.lantechbd.onemate.engine.FlipMath.MAX)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("flip", flipStyle).apply()
        changed()
    }

    fun setSettingsStyle(context: Context, value: Int) {
        settingsStyle = value.coerceIn(0, com.lantechbd.onemate.engine.SettingsLayout.MAX)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("setLook", settingsStyle).apply()
        changed()
    }

    fun setPageGear(context: Context, value: Boolean) {
        pageGear = value
        if (!value) pageSheet = null
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("pageGear", value).apply()
        changed()
    }

    fun setMoreColor(context: Context, value: Int) {
        moreColor = value.coerceIn(0, MORE_COLORS.size - 1)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("moreColor", moreColor).apply()
        changed()
    }

    fun setBlinkColor(context: Context, value: Int) {
        blinkColor = value.coerceIn(0, BLINK_COLORS.size - 1)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("blinkColor", blinkColor).apply()
        changed()
    }

    fun setKeypadStyle(context: Context, value: Int) {
        keypadStyle = value.coerceIn(0, 1)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("keypadStyle", keypadStyle).apply()
        changed()
    }

    fun setSi(context: Context, value: Boolean) {
        si = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("si", value).apply()
        changed()
    }

    /** The language follows the phone's language again. */
    fun setLanguageAuto(context: Context) {
        langAuto = true
        bangla = systemIsBangla()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove("bangla").apply()
        changed()
    }

    /** Every account-linked setting as text (see [SettingsSpec]). */
    fun toMap(): Map<String, String> = mapOf(
        "dark" to dark.toString(), "skin" to skin.toString(), "accent" to accent.toString(),
        "bangla" to if (langAuto) "system" else bangla.toString(),
        "keyScale" to keyScale.toString(), "handSide" to handSide.ordinal.toString(), "bubbles" to bubbles.toString(), "blink" to blink.toString(), "blinkColor" to blinkColor.toString(), "moreColor" to moreColor.toString(),
        "keypadStyle" to keypadStyle.toString(), "sound" to sound.toString(), "angle" to angle.toString(), "resultStyle" to resultStyle.toString(), "si" to si.toString(),
        "lengthUnit" to lengthUnit, "autoRotate" to autoRotate.toString(), "digits" to digits.toString(),
        SettingsSpec.MOUSE_KEY to SettingsSpec.pack(mouseMap()),
        SettingsSpec.PAGES_KEY to PageStyles.encode(pages),
        "flip" to flipStyle.toString(), "pageGear" to pageGear.toString(), "setLook" to settingsStyle.toString(),
    )

    private fun mouseMap(): Map<String, String> = mapOf(
        "mouseSpeed" to mouseSpeed.toString(), "mouseAccel" to mouseAccel.toString(), "mouseDouble" to mouseDouble.toString(),
        "mouseScroll" to mouseScroll.toString(), "mouseSize" to mouseSize.toString(), "mouseTap" to mouseTap.toString(), "mouseRight" to mouseRight.toString(),
        "padDesign" to padDesign.toString(), "padWide" to padWide.toString(), "padTall" to padTall.toString(), "padX" to padX.toString(), "padY" to padY.toString(),
        "padTyping" to padTyping.toString(), "padSwap" to padSwap.toString(), "wheelStyle" to wheelStyle.toString(),
        "padFold" to padFold.toString(), "padKeyRow" to padKeyRow.toString(), "padEditRow" to padEditRow.toString(), "padLoupe" to padLoupe.toString(),
        "padFade" to padFade.toString(), "padTuck" to padTuck.toString(), "padTwoTap" to padTwoTap.toString(), "padMagnet" to padMagnet.toString(), "mouseBlink" to mouseBlink.toString(), "padColor" to padColor.toString(),
        "mouseIcon" to mouseIcon.toString(), "mouseIconSolid" to mouseIconSolid.toString(), "padStroke" to padStroke.toString(),
    )

    private fun applyMouse(v: Map<String, String>) {
        v["mouseSpeed"]?.let { mouseSpeed = it.toFloat() }
        v["mouseAccel"]?.let { mouseAccel = it.toFloat() }
        v["mouseDouble"]?.let { mouseDouble = it.toFloat() }
        v["mouseScroll"]?.let { mouseScroll = it.toFloat() }
        v["mouseSize"]?.let { mouseSize = it.toFloat() }
        v["mouseTap"]?.let { mouseTap = it.toBoolean() }
        v["mouseRight"]?.let { mouseRight = it.toBoolean() }
        v["padDesign"]?.let { padDesign = it.toInt() }
        v["padWide"]?.let { padWide = it.toFloat() }
        v["padTall"]?.let { padTall = it.toFloat() }
        v["padX"]?.let { padX = it.toFloat() }
        v["padY"]?.let { padY = it.toFloat() }
        v["padTyping"]?.let { padTyping = it.toInt() }
        v["padSwap"]?.let { padSwap = it.toBoolean() }
        v["wheelStyle"]?.let { wheelStyle = it.toInt() }
        v["padFold"]?.let { padFold = it.toBoolean() }
        v["padKeyRow"]?.let { padKeyRow = it.toBoolean() }
        v["padEditRow"]?.let { padEditRow = it.toBoolean() }
        v["padLoupe"]?.let { padLoupe = it.toBoolean() }
        v["padFade"]?.let { padFade = it.toBoolean() }
        v["padTuck"]?.let { padTuck = it.toBoolean() }
        v["padTwoTap"]?.let { padTwoTap = it.toBoolean() }
        v["padMagnet"]?.let { padMagnet = it.toBoolean() }
        v["mouseBlink"]?.let { mouseBlink = it.toInt() }
        v["padColor"]?.let { padColor = it.toInt() }
        v["mouseIcon"]?.let { mouseIcon = it.toInt().coerceIn(0, SettingsSpec.MOUSE_ICON_MAX) }
        v["mouseIconSolid"]?.let { mouseIconSolid = it.toBoolean() }
        v["padStroke"]?.let { padStroke = it.toBoolean() }
    }

    /** Applies a map of settings (checked first), saves them on the phone and reports one change to the sync. */
    fun apply(context: Context, values: Map<String, String>) {
        val v = lightOnly(SettingsSpec.sanitize(values))
        batching = true
        try {
            v["skin"]?.let { skin = it.toInt().coerceIn(0, SKINS.size - 1) }
            v["dark"]?.let { dark = it.toBoolean() }
            // A skin decides the brightness itself
            SKINS[skin]?.let { dark = it.dark }
            v["accent"]?.let { accent = it.toInt().coerceIn(0, ACCENTS.size - 1) }
            v["bangla"]?.let {
                if (it == "system") { langAuto = true; bangla = systemIsBangla() } else { langAuto = false; bangla = it.toBoolean() }
            }
            v["keyScale"]?.let { keyScale = it.toFloat() }
            v["handSide"]?.let { handSide = HandSide.values().getOrElse(it.toInt()) { HandSide.OFF } }
            v["bubbles"]?.let { bubbles = it.toBoolean() }
            v["blink"]?.let { blink = it.toBoolean() }
            v["blinkColor"]?.let { blinkColor = it.toInt().coerceIn(0, BLINK_COLORS.size - 1) }
            v["moreColor"]?.let { moreColor = it.toInt().coerceIn(0, MORE_COLORS.size - 1) }
            v["keypadStyle"]?.let { keypadStyle = it.toInt() }
            v["sound"]?.let { sound = it.toBoolean() }
            v["angle"]?.let { angle = it.toInt() }
            v["resultStyle"]?.let { resultStyle = it.toInt() }
            v["si"]?.let { si = it.toBoolean() }
            v["lengthUnit"]?.let { lengthUnit = it }
            v["autoRotate"]?.let { autoRotate = it.toBoolean() }
            v["flip"]?.let { flipStyle = it.toInt() }
            v["setLook"]?.let { settingsStyle = it.toInt() }
            v["pageGear"]?.let { pageGear = it.toBoolean(); if (!pageGear) pageSheet = null }
            v["digits"]?.let { digits = it.toInt().coerceIn(6, 15); com.lantechbd.onemate.engine.NumberFormat.displayDigits = digits }
            v[SettingsSpec.MOUSE_KEY]?.let { applyMouse(SettingsSpec.unpack(it)) }
            v[SettingsSpec.PAGES_KEY]?.let {
                pages = PageStyles.decode(it)
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(SettingsSpec.PAGES_KEY, it).apply()
            }
            storeMouse(context)
            val e = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            e.putBoolean("dark", dark).putInt("skin", skin).putInt("accent", accent)
            if (langAuto) e.remove("bangla") else e.putBoolean("bangla", bangla)
            e.putFloat("keyScale", keyScale).putInt("handSide", handSide.ordinal).putBoolean("bubbles", bubbles).putBoolean("blink", blink).putInt("blinkColor", blinkColor).putInt("moreColor", moreColor)
                .putBoolean("sound", sound).putInt("keypadStyle", keypadStyle).putInt("angle", angle).putInt("resultStyle", resultStyle).putBoolean("si", si).putString("lengthUnit", lengthUnit).putBoolean("autoRotate", autoRotate).putInt("digits", digits)
                .putInt("flip", flipStyle).putBoolean("pageGear", pageGear).putInt("setLook", settingsStyle).apply()
        } finally {
            batching = false
        }
        changed()
    }

    /**
     * The Reset button of one group of the Settings page: the account-linked [categories] and the [local] settings of that
     * group go back to their defaults, and Previous can bring both back.
     */
    fun resetGroup(context: Context, group: String, categories: List<String>, local: Map<String, String>) {
        val target = categories.fold(emptyMap<String, String>()) { all, c -> all + SettingsSpec.defaults(c) }
        rememberBeforeDefault(context, group, target, local)
        if (target.isNotEmpty()) apply(context, target)
        applyLocal(context, local)
    }

    /** Every account-linked setting goes back to its defaults. */
    /**
     * v0.1.427: values sent by the owner through Firebase Remote Config (RemoteSettings). Settings of the settings list
     * go through [apply]; the ones that stay on the phone (answer box, key styles, row looks, ...) through [applyLocal].
     */
    fun applyRemote(context: Context, values: Map<String, String>) {
        val known = SettingsSpec.sanitize(values)
        if (known.isNotEmpty()) apply(context, known)
        val local = values.filterKeys { it !in known }
        if (local.isNotEmpty()) applyLocal(context, local)
    }

    /** The settings that stay on the phone, as "Default all" puts them. */
    private fun allLocal(): Map<String, String> = mapOf(
            "resultSize" to MouseTuning.DEFAULT.toString(), "landKeyText" to MouseTuning.DEFAULT.toString(), "fullScreen" to "false",
            "sciMore" to "false", "moreOpenAll" to "false", "markIcons" to "false", "openTags" to "false",
            "appTheme" to "0",
            "homeStyleL" to HomeStyles.DEFAULT_LIGHT.toString(), "homeStyleD" to HomeStyles.DEFAULT_DARK.toString(),
            "setThemeL" to SettingsThemes.DEFAULT.toString(), "setThemeD" to SettingsThemes.DEFAULT.toString(),
            "basicKeys" to KeyStyles.DEFAULT_BASIC.toString(), "sciKeys" to KeyStyles.DEFAULT_SCI.toString(),
            "basicKeysD" to "-1", "sciKeysD" to "-1", "barL" to BarStyles.DEFAULT.toString(), "barD" to BarStyles.DEFAULT.toString(),
            // v0.1.225: "Default all" brings back the standard answer box (it used to switch the box off)
            "cdL" to DEFAULT_CARD.toString(), "cdD" to DEFAULT_CARD.toString(),
        )

    /** v0.1.455: is there anything "Default all" would change? */
    fun allDefault(): Boolean = !keepLive && SettingsSpec.differences(toMap(), SettingsSpec.defaults()).isEmpty() && allLocal().all { localValue(it.key) == it.value }

    fun resetAllSettings(context: Context) {
        // v0.1.429: "Default all" also turns the history-without-= switch back off
        setKeepLive(context, false)
        val target = SettingsSpec.defaults()
        val local = allLocal()
        rememberBeforeDefault(context, "all", target, local)
        apply(context, target)
        applyLocal(context, local)
    }
}

/** Purple of the More boxes (top row and the Scientific strip), so people see that a whole menu is behind them. */
val MorePurple = Color(0xFF7B2D8E)

/** Background colours the More button of the top row can have (the first one, purple, is the default). */
val MORE_COLORS = listOf(
    MorePurple, Color(0xFF2563EB), Color(0xFF0891B2), Color(0xFF16A34A), Color(0xFFE08A00),
    Color(0xFFEA580C), Color(0xFFDC2626), Color(0xFFDB2777), Color(0xFF475569), Color(0xFF1F2937),
)

/** Two small arrows pointing down (24 x 24 grid): "more is hidden here". */
val MoreArrowPaths: List<String> = listOf("M7 5l5 5 5-5", "M7 12l5 5 5-5")

/** Picks the English or Bengali text for the current language setting. */
fun t(en: String, bn: String): String = if (UiSettings.shownBangla) bn else en

/** Like [t] but always follows the app language: the top bar and the More sheet are not part of a tool page, so a page language never reaches them. */
fun tApp(en: String, bn: String): String = if (UiSettings.bangla) bn else en

/** OneMate design tokens. Every colour follows the dark/light setting. */
/**
 * v0.1.279.8: counts the open tool pages. While one is open on the plain Light look, the tool page gets the clean white
 * background, filled cards and blue heading bars (design F). The Dark theme and every other look are never touched.
 */
object ToolLook {
    var count by mutableStateOf(0)
    /** True only while a tool page is the page on screen (a page over it, such as Account, switches it off). */
    val on: Boolean get() = count > 0 && UiSettings.nav?.screen == Screen.Calc
}

object GColors {
    private val d get() = UiSettings.shownDark
    private val sk get() = SKINS[UiSettings.shownSkin]
    /** The colours of the app theme that is on (null while the standard look is on). */
    private val th get() = AppThemes.active?.palFor(d)
    val Background get() = th?.bg ?: sk?.background ?: if (d) Color(0xFF0A0A0A) else Color(0xFFF3F4F6)
    val Surface get() = th?.card ?: sk?.surface ?: if (d) Color(0xFF1A1A1A) else if (ToolLook.on) Color(0xFFF1F4F9) else Color(0xFFFFFFFF)
    /** True on a tool page of the plain Light look (white page, filled cards, blue heading bars). */
    val PlainLightTool: Boolean get() = !d && th == null && sk == null && ToolLook.on
    /** Page background of the tool pages: clean white in the plain Light look, the usual background everywhere else. */
    val ToolPageBg: Color get() = if (PlainLightTool) Color(0xFFFFFFFF) else Background
    val SurfaceHigh get() = th?.chip ?: sk?.surfaceHigh ?: if (d) Color(0xFF242424) else Color(0xFFE7E9ED)
    /** Digit keys and light panels. Light theme: clean white (cool grey-white background, white cards and keys). */
    val KeyDigit get() = th?.key ?: sk?.keyDigit ?: if (d) Color(0xFFF2F2EE) else Color(0xFFFFFFFF)
    val KeyOperator get() = th?.op ?: sk?.keyOperator ?: if (d) Color(0xFFD6D6D1) else Color(0xFFDDE0E6)
    val KeyFunction get() = th?.chip ?: sk?.keyFunction ?: if (d) Color(0xFFA8A8A3) else Color(0xFFDDE0E6)
    private val accentSet get() = ACCENTS[UiSettings.shownAccent]
    /** The accent colour (amber unless the user chose another one in Account). */
    val Amber get() = th?.accent ?: if (d) accentSet.dark else accentSet.light
    /** The accent colour for text and thin lines: the same in the dark theme, a darker shade in the light theme. */
    val AmberText get() = th?.opInk ?: if (d) accentSet.dark else accentSet.lightText
    /** Text and icons placed on keys and on amber (always dark). */
    val Ink get() = th?.onAccent ?: Color(0xFF0A0A0A)
    /** Main text on the screen background. */
    val TextPrimary get() = th?.fg ?: sk?.textPrimary ?: if (d) Color(0xFFF2F2EE) else Color(0xFF101114)
    val TextSecondary get() = th?.sub ?: sk?.textSecondary ?: if (d) Color(0xFF8E8E8A) else Color(0xFF6B7280)
    val TabText get() = th?.fg ?: sk?.tabText ?: if (d) Color(0xFFC8C8C4) else Color(0xFF3F4350)
    val TooltipMuted = Color(0xFF4A4A46)
    /** Khata: money to receive (green) and money to give / credit given (red). */
    val Receive get() = th?.pos ?: if (d) Color(0xFF5FD38D) else Color(0xFF1E8E4E)
    val Give get() = th?.neg ?: if (d) Color(0xFFFF6B5E) else Color(0xFFC0392B)
}

/** The Inter files bundled with the app; the standard look and every theme without a font of its own use them. */
internal val BaseInterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

/** UI font: Inter, or the font of the app theme that is on (Bengali text uses the system Bengali font). */
val InterFamily: FontFamily get() = ThemeFonts.forTheme(UiSettings.appTheme)

/**
 * Display font. Inter is used here as well (plain zero, no dot); tabular figures keep digits aligned.
 * Name kept for existing call sites.
 */
val MonoFamily: FontFamily get() = InterFamily

/** OpenType feature string for tabular numbers. */
const val TABULAR = "tnum"

/** Which hand the one-hand keypad is set for. OFF = standard layout. */
enum class HandSide { OFF, LEFT, RIGHT }
