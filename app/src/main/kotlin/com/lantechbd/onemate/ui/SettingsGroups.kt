package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.engine.FlipMath
import com.lantechbd.onemate.engine.MeasureMath
import com.lantechbd.onemate.engine.MouseTuning
import com.lantechbd.onemate.engine.SettingsLayout
import com.lantechbd.onemate.engine.SettingsSpec
import com.lantechbd.onemate.engine.StampOptions

// ---------------------------------------------------------------------------------------------
// Every setting of the app, group by group. The three looks of the Settings page all use this list.
// ---------------------------------------------------------------------------------------------

/** What the Settings page itself has to do for some rows. */
internal class SettingsActions(val signedIn: Boolean, val restoreSaved: () -> Unit, val defaultAll: () -> Unit, val askDevMode: () -> Unit)

/** The unit code followed by its full name, for the list of length units. */
private fun lengthUnitLabel(code: String): String {
    val name = when (code) {
        "mm" -> t("Millimetre", "মিলিমিটার")
        "cm" -> t("Centimetre", "সেন্টিমিটার")
        "m" -> t("Metre", "মিটার")
        "km" -> t("Kilometre", "কিলোমিটার")
        "in" -> t("Inch", "ইঞ্চি")
        "ft" -> t("Foot", "ফুট")
        "yd" -> t("Yard", "ইয়ার্ড")
        "mi" -> t("Mile", "মাইল")
        "µm" -> t("Micrometre", "মাইক্রোমিটার")
        "nm" -> t("Nanometre", "ন্যানোমিটার")
        "Å" -> t("Angstrom", "অ্যাংস্ট্রম")
        "mil" -> t("Mil (thou)", "মিল")
        "dm" -> t("Decimetre", "ডেসিমিটার")
        "fathom" -> t("Fathom", "ফ্যাদম")
        "chain" -> t("Chain", "চেইন")
        "furlong" -> t("Furlong", "ফার্লং")
        "nmi" -> t("Nautical mile", "নটিক্যাল মাইল")
        "AU" -> t("Astronomical unit", "জ্যোতির্বিদ্যার একক")
        "ly" -> t("Light year", "আলোকবর্ষ")
        "pc" -> t("Parsec", "পারসেক")
        "হাত" -> t("Haat (cubit)", "হাত")
        "গজ" -> t("Goj (yard)", "গজ")
        else -> code
    }
    return if (name == code) code else "$code  ·  $name"
}

/** A number box for 0 to 1000: typing keeps only digits and the value is cut to the range. */
@Composable
private fun LimitField(value: Int, onValue: (Int) -> Unit) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    RefField(
        text,
        { raw ->
            val digits = raw.filter { it.isDigit() }.take(4)
            val n = (digits.toIntOrNull() ?: 0).coerceIn(0, 1000)
            text = if (digits.isEmpty()) "" else n.toString()
            onValue(n)
        },
        "0 - 1000", keyboard = androidx.compose.ui.text.input.KeyboardType.Number,
    )
}

private fun onOff(on: Boolean): String = if (on) t("On", "চালু") else t("Off", "বন্ধ")

// ---- Keypad change animation ----

private fun animationName(style: Int): String = when (style) {
    FlipMath.SWEEP -> t("T1 Light sweep", "T1 আলোর ঝলক")
    FlipMath.WAVE -> t("T2 Liquid wave", "T2 তরল ঢেউ")
    FlipMath.TILES -> t("T3 Key tiles", "T3 বোতামের ঢেউ")
    FlipMath.CUBE -> t("T4 3D cube", "T4 ৩ডি ঘনক")
    FlipMath.CARDS -> t("T5 Cards", "T5 কার্ডের স্তর")
    FlipMath.DUST -> t("T6 Light dust", "T6 আলোর কণা")
    else -> t("Page turn", "পাতা উল্টানো")
}

private fun animationShortName(style: Int): String = when (style) {
    FlipMath.SWEEP -> t("T1 Light", "T1 আলো")
    FlipMath.WAVE -> t("T2 Wave", "T2 ঢেউ")
    FlipMath.TILES -> t("T3 Tiles", "T3 বোতাম")
    FlipMath.CUBE -> t("T4 Cube", "T4 ঘনক")
    FlipMath.CARDS -> t("T5 Cards", "T5 কার্ড")
    FlipMath.DUST -> t("T6 Dust", "T6 কণা")
    else -> t("Page", "পাতা")
}

/** A small still picture that stands for one animation. */
@Composable
private fun AnimationPicture(style: Int, modifier: Modifier) {
    val dark = Color(0xFF17171A)
    val mid = Color(0xFF2E2E36)
    val amber = Color(0xFFFFB020)
    val purple = Color(0xFF8E2FA8)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val u = h / 56f
        drawRect(dark)
        when (style) {
            FlipMath.SWEEP -> drawRect(Brush.linearGradient(listOf(dark, dark, purple, amber, Color(0xFFFFF6DC), mid, mid)))
            FlipMath.PAGE -> {
                drawRect(mid, Offset(w * 0.42f, 0f), Size(w * 0.58f, h))
                drawRect(Brush.horizontalGradient(listOf(Color(0xFF8A8A93), mid), startX = w * 0.42f, endX = w * 0.68f), Offset(w * 0.42f, 0f), Size(w * 0.26f, h))
            }
            FlipMath.WAVE -> {
                drawCircle(amber, radius = w * 0.62f, center = Offset(w, h * 0.6f))
                drawCircle(purple, radius = w * 0.48f, center = Offset(w, h * 0.6f))
            }
            FlipMath.TILES -> for (row in 0 until 3) {
                for (column in 0 until 4) {
                    val lit = row + column == 3
                    drawRoundRect(
                        if (lit) amber else mid, Offset(w * column / 4f + 2f * u, h * row / 3f + 2f * u),
                        Size(w / 4f - 4f * u, h / 3f - 4f * u), CornerRadius(4f * u, 4f * u),
                    )
                }
            }
            FlipMath.CUBE -> {
                drawRect(mid, Offset(w * 0.52f, 6f * u), Size(w * 0.48f, h - 12f * u))
                drawRect(amber, Offset(w * 0.49f, 3f * u), Size(3f * u, h - 6f * u))
            }
            FlipMath.CARDS -> {
                drawRoundRect(Color(0xFF45454F), Offset(w * 0.34f, 8f * u), Size(w * 0.56f, h - 16f * u), CornerRadius(6f * u, 6f * u))
                drawRoundRect(amber, Offset(w * 0.12f, 14f * u), Size(w * 0.52f, h - 20f * u), CornerRadius(6f * u, 6f * u))
                drawRoundRect(mid, Offset(w * 0.15f, 17f * u), Size(w * 0.52f, h - 20f * u), CornerRadius(6f * u, 6f * u))
            }
            else -> for (i in 0 until 42) {
                val x = w * 0.4f + (i * 37 % 100) / 100f * w * 0.58f
                val y = (i * 61 % 100) / 100f * h
                drawCircle(if (i % 3 == 0) Color(0xFFFFF6DC) else amber, radius = (0.8f + i % 3 * 0.5f) * u, center = Offset(x, y))
            }
        }
    }
}

/** The pictures of the animations, four to a line; the standard one (light sweep) comes first. */
@Composable
private fun AnimationChooser() {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsLayout.ANIMATIONS.chunked(4).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                line.forEach { style ->
                    val chosen = UiSettings.flipStyle == style
                    val shape = RoundedCornerShape(12.dp)
                    Column(
                        Modifier.weight(1f).clip(shape).background(if (chosen && WhiteLook.on) WhiteLook.EqSoft else Color.Transparent).clickable { UiSettings.setFlipStyle(context, style) }.padding(if (WhiteLook.on) 4.dp else 0.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        AnimationPicture(
                            style,
                            Modifier.fillMaxWidth().height(56.dp).clip(shape)
                                .chosenTick(chosen && !WhiteLook.on),
                        )
                        BasicText(animationShortName(style), maxLines = 1, style = label(11, if (chosen) GColors.TextPrimary else GColors.TextSecondary, FontWeight.Medium))
                    }
                }
                repeat(4 - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        BasicText(
            t("Swipe sideways on the number keys to see it. T6 draws the most and may be slow on an older phone.", "সংখ্যার কী-তে পাশে টানলে দেখা যাবে। T6-এ আঁকার কাজ সবচেয়ে বেশি, পুরোনো ফোনে ধীর হতে পারে।"),
            style = label(12, GColors.TextSecondary),
        )
    }
}

/** How the on-screen mouse is used. */
@Composable
private fun MouseHelp() {
    val lines = listOf(
        t("The mouse key on the keypad (or the switch at the top) takes it out, and it stays on every page until you turn it off. 50% is the standard value of every bar.", "কিপ্যাডের মাউস কী (বা উপরের সুইচ) চাপলে বের হয়, আর বন্ধ না করা পর্যন্ত সব পাতায় থাকে। প্রতিটি বারে ৫০% হলো সাধারণ (ডিফল্ট) মান।"),
        t("To drag or select: hold the main button with one finger and move another finger on the pad.", "ড্র্যাগ বা সিলেক্ট করতে: এক আঙুলে প্রধান বোতাম চেপে ধরে অন্য আঙুল প্যাডে সরান।"),
        t("Wheel: roll it down or up to scroll what is under the pointer; flick to spin. Over a sideways row it scrolls sideways, over a graph it zooms, over the function keys it turns the page.", "হুইল: নিচে বা উপরে ঘোরালে পয়েন্টারের নিচের জিনিস স্ক্রল হয়; জোরে টানলে ঘুরতে থাকে। পাশাপাশি সারিতে পাশে স্ক্রল, গ্রাফে জুম, ফাংশন কী-তে পাতা বদল।"),
        t("Close: the cross on the pad, or the mouse key with the red cross.", "বন্ধ করতে: প্যাডের কোণার ক্রস, অথবা লাল ক্রস লাগানো মাউস কী।"),
        t("Enter: tap the dotted pad twice. In the calculator it works like =, or loads the chosen history line.", "Enter: ডটওয়ালা প্যাডে দুইবার টোকা দিন। ক্যালকুলেটরে এটা = এর মতো, অথবা বাছাই করা হিস্ট্রি লাইন তুলে আনে।"),
        t("Grab: double click a bar, handle, point or graph, move the pointer, and click once to drop it.", "ধরে টানা: বার, হাতল, বিন্দু বা গ্রাফে ডাবল ক্লিক করুন, পয়েন্টার সরান, ছাড়তে একবার ক্লিক করুন।"),
        t("Arrows: left and right move the cursor, up and down go through the history or scroll the page.", "অ্যারো: বাম-ডান কার্সর সরায়, উপর-নিচ হিস্ট্রিতে চলে বা পাতা স্ক্রল করে।"),
        t("Shift, Ctrl, Alt: one tap works for the next action, two quick taps keep it on, one more tap frees it.", "Shift, Ctrl, Alt: একবার চাপলে পরের কাজটিতে, তাড়াতাড়ি দুইবার চাপলে চালু থাকে, আবার চাপলে বন্ধ।"),
        t("Shift + arrows or click: select. Ctrl + left or right: jump a whole number. Ctrl + click: pick several numbers. Shift + wheel: sideways. Ctrl + wheel: bigger or smaller result. Alt + left: back.", "Shift + অ্যারো বা ক্লিক: সিলেক্ট। Ctrl + বাম/ডান: পুরো সংখ্যা টপকে যায়। Ctrl + ক্লিক: একাধিক সংখ্যা বাছাই। Shift + হুইল: পাশে স্ক্রল। Ctrl + হুইল: ফলাফল বড়-ছোট। Alt + বাম: পেছনে।"),
        t("Resize: drag the amber key at the top left of the pad. Left or right changes the width, up or down the height. The size is saved by itself. After the cross, the pad opens again at the bottom, in the middle.", "সাইজ বদলাতে: প্যাডের উপরে বাঁ কোণের হলুদ কী ধরে টানুন। ডানে-বামে টানলে চওড়া, উপরে-নিচে টানলে লম্বা বদলায়। সাইজ নিজে থেকেই সেভ হয়। ক্রস করে আবার চালু করলে প্যাড নিচে মাঝখানে আসে।"),
        t("The keys work inside OneMate only.", "কী-গুলো শুধু OneMate-এর ভিতরে কাজ করে।"),
    )
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        lines.forEach { BasicText(it, style = label(12, GColors.TextSecondary)) }
    }
}

/** The choice of the look of the Settings page itself. [onPick] runs after the look has changed. */
@Composable
internal fun settingsStyleRow(onPick: () -> Unit): SetRow.Options {
    val context = LocalContext.current
    return SetRow.Options(
        "style", Words("Settings page style", "সেটিংস পাতার ধরন"),
        listOf(t("A · List", "A · তালিকা"), t("B · Tabs", "B · ট্যাব"), t("C · Fold", "C · ভাঁজ")), UiSettings.settingsStyle,
    ) { UiSettings.setSettingsStyle(context, it); onPick() }
}

@Composable
private fun lookGroup(): SetGroup {
    val context = LocalContext.current
    val skinName = SKINS.getOrNull(UiSettings.skin)?.let { t(it.name, it.bn) } ?: t("Standard", "স্ট্যান্ডার্ড")
    val brightness = if (UiSettings.dark) t("Dark", "ডার্ক") else t("Light", "লাইট")
    return SetGroup(
        "look", Words("Display", "ডিসপ্লে"), if (Features.darkMode) "$brightness · $skinName" else skinName, SettingsIcons.Look, Color(0xFFFFB020),
        reset = {
            UiSettings.resetGroup(context, "look", listOf(SettingsSpec.LOOK), mapOf("fullScreen" to "false", "handleColor" to "0", "setThemeL" to SettingsThemes.DEFAULT.toString(), "setThemeD" to SettingsThemes.DEFAULT.toString()))
        },
        sections = listOf(
            SetSection(
                Words("Display", "ডিসপ্লে"),
                listOfNotNull(
                    if (!Features.darkMode) null else SetRow.Options("dark", Words("Brightness", "উজ্জ্বলতা"), listOf(t("Dark", "ডার্ক"), t("Light", "লাইট")), if (UiSettings.dark) 0 else 1) { UiSettings.setDark(context, it == 0) },
                    SetRow.Block("accent", Words("Colour", "রঙ"), "", dot = SetAmber) { AccentPicker() },
                    SetRow.Block("skin", Words("Skin", "স্কিন"), skinName) { SkinPicker() },
                    SetRow.Pick(
                        "setTheme", Words("Settings theme", "সেটিংস থিম"), SettingsThemes.name(UiSettings.setTheme),
                        note = t("The look of the Settings page. The sliders button in its search bar opens this list too.", "সেটিংস পেজের চেহারা। সার্চ বারের স্লাইডার বোতাম চাপলেও এই তালিকা খোলে।"),
                    ) { SettingsThemeList() },
                    SetRow.Block(
                        "handle", Words("Pull handle colour", "হাতলের রং"), if (UiSettings.handleColor == 0) t("Accent", "অ্যাকসেন্ট") else "",
                        note = t("The arrow bar above the value boxes. A means the accent colour.", "মান-বক্সের উপরের তীর-বার। A মানে অ্যাকসেন্ট রং।"), dot = handleTint(),
                    ) { HandleColorPicker() },
                ),
            ),
            SetSection(
                Words("Screen", "পর্দা"),
                listOf(
                    SetRow.Toggle(
                        "full", Words("Full screen", "ফুল স্ক্রিন"), UiSettings.fullScreen,
                        note = t("Hides the phone's top and bottom bars. Swipe from an edge to see them for a moment.", "ফোনের উপরের ও নিচের বার লুকায়। কিনারা থেকে টানলে কিছুক্ষণের জন্য দেখা যায়।"),
                    ) { UiSettings.saveFullScreen(context, it) },
                ),
            ),
        ),
    )
}

/** The language of the app (split from the earlier "Look & language" group). */
@Composable
private fun languageGroup(): SetGroup {
    val context = LocalContext.current
    val language = if (UiSettings.langAuto) t("Phone's language", "ফোনের ভাষা") else if (UiSettings.bangla) "বাংলা" else "English"
    return SetGroup(
        "language", Words("Language", "ভাষা"), language, Icons.Globe, Color(0xFF4DA3FF),
        reset = { UiSettings.resetGroup(context, "language", listOf(SettingsSpec.LANGUAGE), emptyMap()) },
        sections = listOf(
            SetSection(
                null,
                listOf(
                    SetRow.Options(
                        "language", Words("App language", "অ্যাপের ভাষা"), listOf(t("Phone's", "ফোনের"), "English", "বাংলা"),
                        if (UiSettings.langAuto) 0 else if (UiSettings.bangla) 2 else 1,
                        note = t("\"Phone's\" follows the language of your phone.", "\"ফোনের\" মানে ফোনের ভাষা অনুযায়ী চলবে।"),
                    ) { if (it == 0) UiSettings.setLanguageAuto(context) else UiSettings.setBangla(context, it == 2) },
                ),
            ),
        ),
    )
}

/** The group for the app themes: ten complete looks; a tap shows every page in the theme, Enable switches the whole app. */
@Composable
private fun themeGroup(): SetGroup {
    val context = LocalContext.current
    val icon = listOf("M12 3a9 9 0 1 0 0 18 3 3 0 0 0 0-6 3 3 0 0 1 0-6h5a9 9 0 0 0-5-6z")
    return SetGroup(
        "theme", Words("Theme", "থিম"), AppThemes.nameOf(UiSettings.appTheme), icon, Color(0xFFE8586F),
        reset = { UiSettings.saveAppTheme(context, 0) },
        sections = listOf(
            SetSection(
                Words("All themes", "সব থিম"),
                listOf(
                    SetRow.Block(
                        "theme", Words("App theme", "অ্যাপ থিম"), AppThemes.nameOf(UiSettings.appTheme),
                        note = t(
                            "A theme changes the colours, the accent, the keyboard keys and the More page together. Open one to see every page in it before you enable it.",
                            "থিম বদলালে রং, অ্যাকসেন্ট, কিবোর্ডের বাটন আর মোর পাতা একসাথে বদলায়। চালু করার আগে একটি খুলে তার সব পেজ দেখে নিন।",
                        ),
                    ) { ThemePicker() },
                ),
            ),
        ),
    )
}

/** The group for the look of the More (home) page: 20 designs and the earlier look; the light and the dark theme keep their own choice. */
@Composable
private fun homeStyleGroup(): SetGroup {
    val context = LocalContext.current
    val icon = listOf("M4 11l8-7 8 7v9H4z", "M10 20v-6h4v6")
    val light = homeStyleNameOf(HomeStyles.lightTwin(UiSettings.homeStyleLight))
    val dark = homeStyleNameOf(UiSettings.homeStyleDark)
    return SetGroup(
        "homeStyle", Words("Home style", "হোম স্টাইল"), if (!Features.darkMode) light else t("Light", "লাইট") + " " + light + " · " + t("Dark", "ডার্ক") + " " + dark, icon, Color(0xFF3DDC97),
        reset = {
            UiSettings.resetGroup(
                context, "homeStyle", emptyList(),
                mapOf("homeStyleL" to HomeStyles.DEFAULT_LIGHT.toString(), "homeStyleD" to HomeStyles.DEFAULT_DARK.toString(), "markIcons" to "false", "openTags" to "false"),
            )
        },
        sections = listOf(
            SetSection(
                Words("More page", "মোর পাতা"),
                listOf(
                    SetRow.Block(
                        "homeStyle", Words("Style of the More page", "মোর পাতার স্টাইল"), homeStyleName(),
                        note = if (!Features.darkMode) t("Choose how the More page looks. Tap a picture for a preview, then Enable.", "মোর পাতা দেখতে কেমন হবে তা বাছুন। ছবিতে চাপলে প্রিভিউ দেখা যাবে, তারপর চালু করুন।")
                        else t(
                            "Choose how the More page looks. Tap a picture for a preview, then Enable. The light and the dark theme each keep their own choice; this one is for the theme that is on now.",
                            "মোর পাতা দেখতে কেমন হবে তা বাছুন। ছবিতে চাপলে প্রিভিউ দেখা যাবে, তারপর চালু করুন। লাইট ও ডার্ক থিম আলাদা আলাদা পছন্দ মনে রাখে; এই পছন্দ এখন চালু থিমের জন্য।",
                        ),
                    ) { HomeStylePicker() },
                ),
            ),
            SetSection(
                Words("Tile marks", "টাইলের চিহ্ন"),
                listOf(
                    SetRow.Toggle(
                        "markIcons", Words("Show Favorite and Pin icons on tiles", "টাইলে ফেভারিট ও পিন আইকন দেখান"), UiSettings.markIcons,
                        note = t(
                            "Off: the icons are hidden. Touch and hold any tile to get Favorite and Pin.",
                            "বন্ধ থাকলে আইকন লুকানো থাকবে। যেকোনো টাইলে চেপে ধরলে ফেভারিট ও পিন অপশন আসবে।",
                        ),
                    ) { UiSettings.saveMarkIcons(context, it) },
                    SetRow.Toggle(
                        "openTags", Words("Show the \"Open\" tag on working calculators", "চালু ক্যালকুলেটরে \"চালু\" লেখা দেখান"), UiSettings.openTags,
                        note = t(
                            "Off: the tag is hidden. \"Partial\" and \"Soon\" always show.",
                            "বন্ধ থাকলে লেখাটি লুকানো থাকবে। \"আংশিক\" ও \"শীঘ্রই\" সবসময় দেখা যাবে।",
                        ),
                    ) { UiSettings.saveOpenTags(context, it) },
                ),
            ),
        ),
    )
}

/** The group for the look of the keys of the Basic and of the Scientific keyboard. */
@Composable
private fun keyboardStyleGroup(): SetGroup {
    val context = LocalContext.current
    return SetGroup(
        "keyStyle", Words("Keyboard style", "কিবোর্ড স্টাইল"),
        if (K1.on) t("Keyboard 1 · ", "কিবোর্ড ১ · ") + K1.design.code + " " + tApp(K1.design.en, K1.design.bn)
        else t("Keyboard 2 · Basic ", "কিবোর্ড ২ · বেসিক ") + keyStyleName(false) + " · " + t("Scientific ", "সায়েন্টিফিক ") + keyStyleName(true),
        SettingsIcons.Keypad, Color(0xFFB57BFF),
        reset = {
            K1.setOn(context, true)
            K1.setDesign(context, K1.DEFAULT)
            UiSettings.resetGroup(
                context, "keyStyle", emptyList(),
                mapOf(
                    "basicKeys" to KeyStyles.DEFAULT_BASIC.toString(), "sciKeys" to KeyStyles.DEFAULT_SCI.toString(),
                    "basicKeysD" to "-1", "sciKeysD" to "-1", "barL" to BarStyles.DEFAULT.toString(), "barD" to BarStyles.DEFAULT.toString(),
                    "cdL" to UiSettings.DEFAULT_CARD.toString(), "cdD" to UiSettings.DEFAULT_CARD.toString(),
                ),
            )
        },
        sections = listOf(
            SetSection(
                Words("Keyboard", "কিবোর্ড"),
                listOf(
                    SetRow.Block(
                        "k1Pick", Words("Keyboard 1 or Keyboard 2", "কিবোর্ড ১ না কিবোর্ড ২"), if (K1.on) t("Keyboard 1", "কিবোর্ড ১") else t("Keyboard 2", "কিবোর্ড ২"),
                        note = t(
                            "Only one keyboard is on at a time. Each keyboard keeps its own settings, and a change in one never touches the other.",
                            "একসাথে একটি কিবোর্ড চালু থাকে। প্রতিটি কিবোর্ডের সেটিং আলাদা; একটির বদল অন্যটিকে ছোঁয় না।",
                        ),
                    ) { K1Picker() },
                ),
            ),
        ) + (if (K1.on) emptyList() else listOf(
            SetSection(
                Words("Live change", "লাইভ বদল"),
                listOf(
                    SetRow.Block(
                        "keyLab", Words("Live keyboard change", "লাইভ কিবোর্ড বদল"), t("Keys, rows and answer box", "বাটন, সারি ও উত্তর-ঘর"),
                        note = if (!Features.darkMode) t(
                            "Choose Basic or Scientific, then touch, drag or use the arrows on the keys, the rows of small keys and the answer box. Each changes on its own and works at once.",
                            "বেসিক বা সায়েন্টিফিক বেছে নিন, তারপর বাটন, ছোট বাটনের সারি ও উত্তর-ঘরে ছুঁন, টানুন বা তীর চাপুন। প্রতিটি আলাদা বদলায় এবং সাথে সাথে চালু হয়।",
                        ) else t(
                            "Choose Basic or Scientific and Light or Dark, then touch, drag or use the arrows on the keys, the rows of small keys and the answer box. Each changes on its own and works at once.",
                            "বেসিক/সায়েন্টিফিক এবং লাইট/ডার্ক বেছে নিন, তারপর বাটন, ছোট বাটনের সারি ও উত্তর-ঘরে ছুঁন, টানুন বা তীর চাপুন। প্রতিটি আলাদা বদলায় এবং সাথে সাথে চালু হয়।",
                        ),
                    ) { KeyLabButton() },
                ),
            ),
            SetSection(
                Words("Key style", "কি-র স্টাইল"),
                listOf(
                    SetRow.Block(
                        "keyStyles", Words("Style of the keys", "কি-র স্টাইল"), t("Basic ", "বেসিক ") + keyStyleName(false) + " · " + t("Scientific ", "সায়েন্টিফিক ") + keyStyleName(true),
                        note = t("Only the look of the keys changes; every key stays where it is, and the 0 key never moves.", "শুধু কি-র চেহারা বদলায়; প্রতিটি কি নিজের জায়গায় থাকে, ০ কি কখনো সরে না।"),
                    ) { KeyStyleLive() },
                ),
            ),
        )),
    )
}

@Composable
private fun keypadGroup(): SetGroup {
    val context = LocalContext.current
    val sizes = listOf(UiSettings.DEFAULT_KEY_SCALE, 1.5f, 2.0f)
    val sizeNames = listOf(t("Standard", "স্ট্যান্ডার্ড"), t("Large", "বড়"), t("Larger", "আরও বড়"))
    val sizeIndex = sizes.indices.minByOrNull { Math.abs(sizes[it] - UiSettings.keyScale) } ?: 0
    val animation = animationName(UiSettings.flipStyle)
    val standard = if (UiSettings.flipStyle == FlipMath.SWEEP) " · " + t("Default", "ডিফল্ট") else ""
    return SetGroup(
        "keypad", Words("Keypad", "কিপ্যাড"),
        sizeNames[sizeIndex] + " · " + animation + " · " + t("Sound ", "শব্দ ") + onOff(UiSettings.sound), SettingsIcons.Keypad, Color(0xFF4DA3FF),
        reset = {
            UiSettings.resetGroup(
                context, "keypad", listOf(SettingsSpec.KEYPAD, SettingsSpec.SOUND, SettingsSpec.SCIKEYPAD),
                mapOf(
                    "sciTools" to "false", "sciMore" to "false", "moreOpenAll" to "false",
                    "landKeyText" to MouseTuning.DEFAULT.toString(), "undoLimit" to "200", "redoLimit" to "200",
                ),
            )
        },
        sections = listOf(
            SetSection(
                Words("Animation", "অ্যানিমেশন"),
                listOf(SetRow.Block("flip", Words("Keypad change animation", "কিপ্যাড বদলের অ্যানিমেশন"), animation + standard) { AnimationChooser() }),
            ),
            SetSection(
                Words("Size and layout", "আকার ও সাজ"),
                listOf(
                    SetRow.Options("size", Words("Key size", "কী-এর আকার"), sizeNames, sizeIndex) { UiSettings.keyScale = sizes[it]; UiSettings.saveKeyScale(context) },
                    SetRow.Options("hand", Words("One-hand keypad", "এক হাতের কিপ্যাড"), listOf(t("Off", "বন্ধ"), t("Left", "বাম"), t("Right", "ডান")), UiSettings.handSide.ordinal) {
                        UiSettings.handSide = HandSide.values()[it]; UiSettings.saveHand(context)
                    },
                    // v0.1.429: history without "=" (off: only "=" saves a calculation)
                    SetRow.Toggle(
                        "keepLive", Words("Keep calculations without =", "= ছাড়া হিসাবও রাখুন"), UiSettings.keepLive,
                        note = t("Off: only = puts a calculation in the history. On: a finished calculation (like 231 + 50) is also kept when you press AC or leave the page; an unfinished one (like 231 +) never is.", "বন্ধ থাকলে শুধু = চাপলে হিসাব হিস্টোরিতে ওঠে। চালু থাকলে AC চাপলে বা পেজ ছাড়লে পূর্ণ হিসাবও (যেমন 231 + 50) থাকে; অসমাপ্ত হিসাব (যেমন 231 +) কখনো ওঠে না।"),
                    ) { UiSettings.setKeepLive(context, it) },
                    SetRow.Toggle(
                        "rotate", Words("Auto-rotate (Basic and Scientific)", "অটো-রোটেট (বেসিক ও সায়েন্টিফিক)"), UiSettings.autoRotate,
                        note = t("On: the calculator turns with the phone even when the phone's own auto-rotate is off. The same switch is the rotate icon in the top bar.", "চালু থাকলে ফোনের নিজের অটো-রোটেট বন্ধ থাকলেও ফোন কাত করলে ক্যালকুলেটর ঘুরবে। টপ বারের রোটেট আইকনও একই সুইচ।"),
                    ) { UiSettings.setAutoRotate(context, it) },
                ),
            ),
            SetSection(
                Words("Sound and effects", "শব্দ ও ইফেক্ট"),
                listOf(
                    SetRow.Toggle(
                        "sound", Words("Key sound", "কী সাউন্ড"), UiSettings.sound,
                        note = t("The phone's touch sounds must be on too.", "ফোনের টাচ সাউন্ডও চালু থাকতে হবে।"),
                    ) { UiSettings.setSound(context, it) },
                    SetRow.Toggle("bubbles", Words("Rising bubbles", "ভেসে ওঠা বাবল"), UiSettings.bubbles) { UiSettings.setBubbles(context, it) },
                    SetRow.Toggle(
                        "blink", Words("Blinking (More, grid and mouse key)", "ব্লিঙ্কিং (মোর, গ্রিড ও মাউস)"), UiSettings.blink,
                        note = t("The More button, the grid key and the mouse key each blink once every two minutes, one after the other.", "মোর বাটন, গ্রিড কী ও মাউস আইকন প্রতিটি দুই মিনিটে একবার করে, একটার পর একটা ব্লিঙ্ক করে।"),
                    ) { UiSettings.setBlink(context, it) },
                    SetRow.Block("blinkColor", Words("Blink colour", "ব্লিঙ্কের রং"), "", dot = BLINK_COLORS[UiSettings.blinkColor.coerceIn(0, BLINK_COLORS.size - 1)]) { BlinkColorPicker() },
                    SetRow.Block("moreColor", Words("More button colour", "মোর বাটনের রং"), "", dot = MORE_COLORS[UiSettings.moreColor.coerceIn(0, MORE_COLORS.size - 1)]) { MoreColorPicker() },
                ),
            ),
            SetSection(
                Words("Scientific keypad", "সায়েন্টিফিক কিপ্যাড"),
                listOf(
                    SetRow.Options("sciStyle", Words("Keypad style", "কিপ্যাডের ধরন"), listOf(t("Compact (Default)", "কমপ্যাক্ট (ডিফল্ট)"), t("Classic", "ক্লাসিক")), UiSettings.keypadStyle) {
                        UiSettings.setKeypadStyle(context, it)
                    },
                    SetRow.Toggle(
                        "sciTools", Words("Tool keys on the keypad", "কিপ্যাডে টুলের কী"), UiSettings.sciTools,
                        note = t("The tools (Equation, Matrix, Graph, ...) are in the More sheet under their categories. Turn this on to also have their keys on the Scientific keypad pages.", "টুলগুলো (Equation, Matrix, Graph, ...) More শিটে নিজ নিজ ক্যাটাগরির নিচে আছে। সায়েন্টিফিক কিপ্যাডের পাতাতেও তাদের কী চাইলে এটি চালু করুন।"),
                    ) { UiSettings.saveSciTools(context, it) },
                    SetRow.Toggle(
                        "sciMore", Words("More button on the Scientific keyboard", "সায়েন্টিফিক কিপ্যাডে মোর বাটন"), UiSettings.sciMore,
                        note = t("Off: the key with three lines opens More. Turn this on to also have the purple More button above the function keys.", "বন্ধ থাকলে তিন দাগের কী দিয়ে মোর খোলে। ফাংশন কী-এর উপরে বেগুনি মোর বাটনও চাইলে এটি চালু করুন।"),
                    ) { UiSettings.saveSciMore(context, it) },
                    SetRow.Bar(
                        "landText", Words("Key name size when sideways", "ফোন কাত করলে কী-লেখার সাইজ"), UiSettings.landKeyText,
                        { UiSettings.landKeyText = it }, { UiSettings.saveTextSizes(context) },
                        note = t("50% is the standard size.", "৫০% হলো সাধারণ (ডিফল্ট) সাইজ।"),
                    ),
                ),
            ),
            SetSection(
                Words("More page and guide", "মোর পাতা ও গাইড"),
                listOf(
                    SetRow.Toggle(
                        "moreOpenAll", Words("Keep everything open on the More page", "মোর পাতায় সব খোলা রাখুন"), UiSettings.moreOpenAll,
                        note = t("Off: the groups start closed. The double arrow at the top opens or closes all at once.", "বন্ধ থাকলে ভাগগুলো বন্ধ অবস্থায় থাকবে। উপরের জোড়া তীর দিয়ে একবারে সব খোলা বা বন্ধ করা যায়।"),
                    ) { UiSettings.saveMoreOpenAll(context, it) },
                    SetRow.Action("guide", Words("Show the guide again", "গাইড আবার দেখুন")) { UiSettings.saveGuideSeen(context, false) },
                ),
            ),
            SetSection(
                Words("Editing", "সম্পাদনা"),
                listOf(
                    SetRow.Pick("undo", Words("Undo steps kept", "Undo ধাপ"), UiSettings.undoLimit.toString(), note = t("0 to 1000", "০ থেকে ১০০০")) {
                        LimitField(UiSettings.undoLimit) { UiSettings.setEditLimits(context, it, UiSettings.redoLimit) }
                    },
                    SetRow.Pick("redo", Words("Redo steps kept", "Redo ধাপ"), UiSettings.redoLimit.toString(), note = t("0 to 1000", "০ থেকে ১০০০")) {
                        LimitField(UiSettings.redoLimit) { UiSettings.setEditLimits(context, UiSettings.undoLimit, it) }
                    },
                ),
            ),
        ),
    )
}

@Composable
private fun mouseGroup(): SetGroup {
    val context = LocalContext.current
    val save = { UiSettings.saveMouse(context) }
    val seconds = String.format(java.util.Locale.US, "%.2f", MouseTuning.doubleClickMs(UiSettings.mouseDouble) / 1000.0)
    val colour = UiSettings.padIndex().coerceIn(0, SettingsSpec.PAD_COLOR_MAX)
    return SetGroup(
        "mouse", Words("Mouse", "মাউস"),
        onOff(MouseUi.on) + " · " + padColourName(colour) + " · " + t("Speed ", "গতি ") + MouseTuning.percentText(UiSettings.mouseSpeed),
        SettingsIcons.Mouse, Color(0xFFB58CFF),
        reset = { UiSettings.resetGroup(context, "mouse", listOf(SettingsSpec.MOUSE), emptyMap()) },
        sections = listOf(
            SetSection(null, listOf(SetRow.Toggle("on", Words("Mouse on the screen", "স্ক্রিনে মাউস"), MouseUi.on) { MouseUi.on = it })),
            SetSection(
                Words("Pad look", "প্যাডের চেহারা"),
                listOf(
                    SetRow.Block("padColour", Words("Pad colour", "প্যাডের রং"), padColourName(colour)) { PadColourTiles() },
                    SetRow.Pick("padDesign", Words("Pad design", "প্যাডের ডিজাইন"), padDesignName(UiSettings.padDesign)) { PadDesignTiles() },
                    SetRow.Pick("wheel", Words("Wheel look", "হুইলের চেহারা"), wheelName(UiSettings.wheelStyle)) { WheelTiles() },
                    SetRow.Pick(
                        "mouseBlink", Words("Blink of the mouse key", "মাউস আইকনের ব্লিঙ্ক"), mouseBlinkName(UiSettings.mouseBlink),
                        note = t("It blinks half way between two blinks of More. Switching blinking off (Keypad) stops both.", "মোর-এর দুই ব্লিঙ্কের মাঝখানে এটি ব্লিঙ্ক করে। কিপ্যাড অংশে ব্লিঙ্ক বন্ধ করলে দুইটাই বন্ধ হয়।"),
                    ) { MouseBlinkTiles() },
                ),
            ),
            SetSection(
                Words("Pointer", "পয়েন্টার"),
                listOf(
                    SetRow.Bar("speed", Words("Pointer speed", "পয়েন্টারের গতি"), UiSettings.mouseSpeed, { UiSettings.mouseSpeed = it }, save),
                    SetRow.Bar(
                        "accel", Words("Acceleration", "অ্যাক্সেলারেশন"), UiSettings.mouseAccel, { UiSettings.mouseAccel = it }, save,
                        note = t("0% = the same at any finger speed. Higher: a quick finger moves the pointer much farther.", "০% = আঙুল ধীরে বা জোরে সরালেও একই। বেশি দিলে জোরে সরালে পয়েন্টার অনেক দূর যায়।"),
                    ),
                    SetRow.Bar("pointerSize", Words("Pointer size", "পয়েন্টারের আকার"), UiSettings.mouseSize, { UiSettings.mouseSize = it }, save),
                    SetRow.Bar("scroll", Words("Scroll speed (wheel and two fingers)", "স্ক্রলের গতি (হুইল ও দুই আঙুল)"), UiSettings.mouseScroll, { UiSettings.mouseScroll = it }, save),
                ),
            ),
            SetSection(
                Words("Clicks", "ক্লিক"),
                listOf(
                    SetRow.Options("main", Words("Main button", "প্রধান বোতাম"), listOf(t("Left", "বাম"), t("Right", "ডান")), if (UiSettings.mouseRight) 1 else 0) {
                        UiSettings.mouseRight = it == 1; save()
                    },
                    SetRow.Toggle("tap", Words("Tap on the pad = click", "প্যাডে টোকা = ক্লিক"), UiSettings.mouseTap) { UiSettings.mouseTap = it; save() },
                    SetRow.Bar(
                        "double", Words("Double-click speed", "ডাবল ক্লিকের গতি"), UiSettings.mouseDouble, { UiSettings.mouseDouble = it }, save,
                        note = t("Two clicks within $seconds s count as a double click. Higher % = click twice quicker.", "$seconds সেকেন্ডের মধ্যে দুই ক্লিক দিলে ডাবল ক্লিক ধরা হবে। বেশি % = আরও তাড়াতাড়ি দিতে হবে।"),
                    ),
                ),
            ),
            SetSection(
                Words("Pad size", "প্যাডের সাইজ"),
                listOf(
                    SetRow.Bar("wide", Words("Pad width", "প্যাড কতটা চওড়া"), UiSettings.padWide, { UiSettings.padWide = it }, save),
                    SetRow.Bar(
                        "tall", Words("Pad height", "প্যাড কতটা লম্বা"), UiSettings.padTall, { UiSettings.padTall = it }, save,
                        note = t("50% is the standard size. A size too big for this screen is shown as large as fits.", "৫০% হলো সাধারণ সাইজ। এই স্ক্রিনে না ধরলে যতটা ধরে ততটা দেখাবে।"),
                    ),
                    SetRow.Action("padStandard", Words("Standard size and place", "ডিফল্ট সাইজ ও জায়গা")) { UiSettings.resetPadSize(context) },
                ),
            ),
            SetSection(
                Words("More", "আরও"),
                listOf(
                    SetRow.Pick("typing", Words("While typing (phone keyboard open)", "লেখার সময় (ফোনের কিবোর্ড খোলা)"), typingName(UiSettings.padTyping)) { TypingTiles() },
                    SetRow.Toggle("swap", Words("Key that swaps the keyboard for a large pad", "কিবোর্ডের জায়গায় বড় প্যাড আনার কী"), UiSettings.padSwap) { UiSettings.padSwap = it; save() },
                    SetRow.Pick("features", Words("Extra features", "বাড়তি সুবিধা"), t("${padFeaturesOn()} of 8 on", "৮টির ${padFeaturesOn()}টি চালু")) { PadFeatureList() },
                    SetRow.Pick("help", Words("How to use the mouse", "মাউস ব্যবহারের নিয়ম"), "") { MouseHelp() },
                ),
            ),
        ),
    )
}

@Composable
private fun resultsGroup(): SetGroup {
    val context = LocalContext.current
    val angles = listOf(t("Degrees", "ডিগ্রি"), t("Radians", "রেডিয়ান"), t("Gradians", "গ্রেডিয়ান"))
    val styles = listOf("Norm", "Fix 2", "Sci 3")
    val digitChoices = listOf(6, 8, 10, 12, 15)
    val digitIndex = digitChoices.indices.minByOrNull { Math.abs(digitChoices[it] - UiSettings.digits) } ?: 2
    val angle = UiSettings.angle.coerceIn(0, 2)
    val style = UiSettings.resultStyle.coerceIn(0, 2)
    return SetGroup(
        "results", Words("Numbers & results", "সংখ্যা ও ফলাফল"),
        angles[angle] + " · " + styles[style] + " · " + t("${UiSettings.digits} digits", "${UiSettings.digits} অঙ্ক") + " · " + UiSettings.lengthUnit,
        SettingsIcons.Results, Color(0xFF3DDC97),
        reset = {
            UiSettings.resetGroup(context, "results", listOf(SettingsSpec.RESULTS, SettingsSpec.UNITS), mapOf("resultSize" to MouseTuning.DEFAULT.toString()))
        },
        sections = listOf(
            SetSection(
                Words("Scientific results", "সায়েন্টিফিক ফলাফল"),
                listOf(
                    SetRow.Options("angle", Words("Angle unit", "কোণের একক"), angles, angle) { UiSettings.setAngle(context, it) },
                    SetRow.Options(
                        "resultStyle", Words("Result style", "ফলাফলের ধরন"), styles, style,
                        note = t("The Basic calculator always shows plain results.", "বেসিক ক্যালকুলেটরে সবসময় সাধারণ ফলাফল দেখায়।"),
                    ) { UiSettings.setResultStyle(context, it) },
                    SetRow.Options(
                        "digits", Words("Shown digits", "দেখানো অঙ্ক"), digitChoices.map { it.toString() }, digitIndex,
                        note = t("When the screen has room, more decimals are shown than this.", "পর্দায় জায়গা থাকলে এর চেয়ে বেশি দশমিক দেখায়।"),
                    ) { UiSettings.setDigits(context, digitChoices[it]) },
                    SetRow.Toggle("si", Words("SI letters (12.5k)", "SI অক্ষর (12.5k)"), UiSettings.si) { UiSettings.setSi(context, it) },
                ),
            ),
            SetSection(
                Words("Text and units", "লেখা ও একক"),
                listOf(
                    SetRow.Bar(
                        "resultSize", Words("Result text size (both modes)", "ফলাফলের লেখার সাইজ (দুই মোডেই)"), UiSettings.resultSize,
                        { UiSettings.resultSize = it }, { UiSettings.saveTextSizes(context) },
                        note = t("50% is the standard size. A long result still shrinks to fit.", "৫০% হলো সাধারণ (ডিফল্ট) সাইজ। লম্বা ফলাফল জায়গা অনুযায়ী ছোট হয়।"),
                    ),
                    SetRow.Pick(
                        "unit", Words("Default length unit", "দৈর্ঘ্যের ডিফল্ট একক"), UiSettings.lengthUnit,
                        note = t("Used first wherever a length is shown (Measure and more).", "যেখানে দৈর্ঘ্য দেখানো হয় (মাপ ইত্যাদি) সেখানে প্রথমে এটা ব্যবহার হয়।"),
                    ) {
                        ChoiceList(MeasureMath.UNITS.map { lengthUnitLabel(it.first) }, MeasureMath.unitIndex(UiSettings.lengthUnit)) {
                            UiSettings.apply(context, mapOf("lengthUnit" to MeasureMath.UNITS[it].first))
                        }
                    },
                ),
            ),
        ),
    )
}

@Composable
private fun stampGroup(): SetGroup {
    val context = LocalContext.current
    val st = UiSettings.stamp
    fun put(v: StampOptions) = UiSettings.saveStamp(context, v)
    val positions = listOf(t("Left", "বামে"), t("Centre", "মাঝে"), t("Right", "ডানে"))
    val sizes = listOf(t("Small", "ছোট"), t("Medium", "মাঝারি"), t("Large", "বড়"))
    val summary = if (!st.on) onOff(false) else onOff(true) + " · " + positions[st.pos.coerceIn(0, 2)] + " · " + sizes[st.size.coerceIn(0, 2)]
    return SetGroup(
        "stamp", Words("Picture stamp", "ছবির স্ট্যাম্প"), summary, SettingsIcons.Stamp, Color(0xFFFF6FA5),
        reset = { UiSettings.resetGroup(context, "stamp", emptyList(), mapOf("stamp" to StampOptions().encode())) },
        sections = listOf(
            SetSection(
                null,
                listOf(
                    SetRow.Toggle(
                        "stampOn", Words("Stamp line", "স্ট্যাম্প লাইন"), st.on,
                        note = t("The line under result pictures and exports.", "ফলাফলের ছবি ও এক্সপোর্টের নিচের লাইন।"),
                    ) { put(st.copy(on = it)) },
                ),
            ),
            SetSection(
                Words("Words", "লেখা"),
                listOf(
                    SetRow.Block("stampName", Words("Name or logo text", "নাম বা লোগোর লেখা"), "", note = t("Leave empty for none.", "না চাইলে খালি রাখুন।")) {
                        RefField(UiSettings.stamp.name, { put(UiSettings.stamp.copy(name = it.take(40))) }, "OneMate")
                    },
                    SetRow.Block("stampLine", Words("Your own line", "নিজের লাইন"), "") {
                        RefField(UiSettings.stamp.custom, { put(UiSettings.stamp.copy(custom = it.take(60))) }, t("For example your name or shop", "যেমন আপনার নাম বা দোকান"))
                    },
                ),
            ),
            SetSection(
                Words("Show on the line", "লাইনে যা দেখাবে"),
                listOf(
                    SetRow.Toggle("stampVersion", Words("Version", "ভার্সন"), st.showVersion) { put(st.copy(showVersion = it)) },
                    SetRow.Toggle("stampDate", Words("Date and time", "তারিখ ও সময়"), st.showDate) { put(st.copy(showDate = it)) },
                    SetRow.Toggle(
                        "stampPlace", Words("Place", "জায়গা"), st.showPlace,
                        note = t("Needs \"Save place with records\" on the Account page.", "অ্যাকাউন্ট পাতায় \"রেকর্ডের সাথে জায়গা সেভ\" চালু থাকতে হবে।"),
                    ) { put(st.copy(showPlace = it)) },
                    SetRow.Toggle("stampTool", Words("Tool name", "টুলের নাম"), st.showTool) { put(st.copy(showTool = it)) },
                ),
            ),
            SetSection(
                Words("Position and size", "অবস্থান ও আকার"),
                listOf(
                    SetRow.Options("stampPos", Words("Position", "অবস্থান"), positions, st.pos.coerceIn(0, 2)) { put(st.copy(pos = it)) },
                    SetRow.Options("stampSize", Words("Size", "আকার"), sizes, st.size.coerceIn(0, 2)) { put(st.copy(size = it)) },
                ),
            ),
        ),
    )
}

@Composable
private fun pagesGroup(): SetGroup {
    val context = LocalContext.current
    val own = UiSettings.pages.size
    val summary = t("Gear ", "গিয়ার ") + onOff(UiSettings.pageGear) + " · " +
        if (own == 0) t("no page has its own", "কোনো পাতার আলাদা নেই") else t("pages with their own: $own", "আলাদা সেটিংয়ের পাতা: $own")
    return SetGroup(
        "pages", Words("Pages & top bar", "পাতা ও উপরের বার"), summary, SettingsIcons.Pages, Color(0xFF2FD3C9),
        reset = { UiSettings.resetGroup(context, "pages", listOf(SettingsSpec.PAGES), emptyMap()) },
        sections = listOf(
            SetSection(
                Words("Top bar", "উপরের বার"),
                listOf(
                    SetRow.Toggle(
                        "gear", Words("Gear for the page you are on", "যে পাতায় আছেন তার গিয়ার"), UiSettings.pageGear,
                        note = t("Adds a gear to the top bar. It holds the settings of that one page.", "উপরের বারে একটি গিয়ার যোগ হয়। তাতে শুধু ওই পাতার সেটিং থাকে।"),
                    ) { UiSettings.setPageGear(context, it) },
                ),
            ),
            SetSection(
                Words("Pages with their own settings", "যেসব পাতার আলাদা সেটিং আছে"),
                listOf(SetRow.Custom("pageList", Words("Settings of single pages", "আলাদা আলাদা পাতার সেটিং")) { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { PageSettingsList() } }),
            ),
        ),
    )
}

@Composable
private fun backupGroup(actions: SettingsActions): SetGroup {
    val context = LocalContext.current
    val account = ArrayList<SetRow>()
    account.add(
        SetRow.Info(
            "backupInfo",
            if (actions.signedIn) t("Your settings are saved in your account. After you sign in again, you can bring them back.", "আপনার সেটিং অ্যাকাউন্টে জমা থাকে। আবার লগইন করলে সেগুলো ফিরিয়ে আনতে পারবেন।")
            else t("Sign in to keep your settings in your account.", "সেটিং অ্যাকাউন্টে জমা রাখতে লগইন করুন।"),
        ),
    )
    if (actions.signedIn) account.add(SetRow.Action("restore", Words("Restore my saved settings", "আমার জমা সেটিং ফিরিয়ে আনুন"), run = actions.restoreSaved))
    val defaults = ArrayList<SetRow>()
    defaults.add(SetRow.Action("defaultAll", Words("Reset: home, each page, every setting", "রিসেট: হোম, একেকটা পেজ, সব সেটিং"), danger = true, run = actions.defaultAll))
    if (UiSettings.previousScope == "all") {
        defaults.add(SetRow.Action("previousAll", Words("Previous (before the reset of every setting)", "আগেরটা (সব সেটিং রিসেটের আগের)")) { UiSettings.restorePrevious(context) })
    }
    val signed = if (actions.signedIn) t("Saved in account", "অ্যাকাউন্টে জমা") else t("Not signed in", "লগইন নেই")
    return SetGroup(
        "backup", Words("Backup & advanced", "ব্যাকআপ ও অন্যান্য"),
        signed + " · " + t("Developer ", "ডেভেলপার ") + onOff(UiSettings.devMode), SettingsIcons.Cloud, Color(0xFFA9A9B2),
        reset = null,
        sections = listOfNotNull(
            SetSection(Words("Account backup", "অ্যাকাউন্টে ব্যাকআপ"), account),
            SetSection(Words("Defaults", "ডিফল্ট"), defaults),
            // v0.1.453: switched off, see Features.appPinning
            if (!Features.appPinning) null else SetSection(
                Words("Lock", "লক"),
                listOf(
                    SetRow.Info("lockInfo", t("Lock keeps the phone on OneMate, so another person cannot open other apps. Android asks you to confirm and shows how to leave.", "লক ফোনকে শুধু OneMate-এ আটকে রাখে, অন্য কেউ অন্য অ্যাপ খুলতে পারে না। Android আগে অনুমতি চায় এবং কীভাবে বের হবেন তা দেখায়।")),
                    SetRow.Action("lock", Words("Lock to this app", "এই অ্যাপে লক করুন")) { context.findActivity()?.let { runCatching { it.startLockTask() } } },
                    SetRow.Action("unlock", Words("Unlock", "লক খুলুন")) { context.findActivity()?.let { runCatching { it.stopLockTask() } } },
                ),
            ),
            SetSection(
                Words("Developer", "ডেভেলপার"),
                listOf(
                    SetRow.Toggle(
                        "dev", Words("Developer mode", "ডেভেলপার মোড"), UiSettings.devMode,
                        note = t("When on, tapping a design part (for now the pull handle) opens its colour editor instead of its normal action. Turn it off to use the app normally.", "চালু থাকলে ডিজাইনের কোনো অংশে (এখন হাতলে) ট্যাপ করলে স্বাভাবিক কাজের বদলে তার রং বদলানোর বক্স খোলে। অ্যাপ স্বাভাবিকভাবে চালাতে বন্ধ করুন।"),
                    ) { if (it) actions.askDevMode() else UiSettings.saveDevMode(context, false) },
                ),
            ),
        ),
    )
}

/** Every group of the Settings page, in the order shown: first the calculator's, then pictures, pages and account. */
@Composable
internal fun settingsGroups(actions: SettingsActions): List<SetGroup> =
    listOfNotNull(lookGroup(), themeGroup(), languageGroup(), homeStyleGroup(), keypadGroup(), keyboardStyleGroup(), mouseGroup(), if (Features.measure) measureGroup() else null, resultsGroup(), stampGroup(), pagesGroup(), backupGroup(actions))
