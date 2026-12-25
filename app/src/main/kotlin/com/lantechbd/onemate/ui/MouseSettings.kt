package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.engine.PadForm
import com.lantechbd.onemate.engine.PadOptions
import com.lantechbd.onemate.engine.SettingsSpec

// ---------------------------------------------------------------------------------------------
// The picture choices and the extra features of the mouse group on the settings page
// ---------------------------------------------------------------------------------------------

internal fun padColourName(i: Int): String = when (i) {
    0 -> t("Porcelain white", "পোর্সেলিন সাদা")
    1 -> t("Graphite black", "গ্রাফাইট কালো")
    2 -> t("White + amber", "সাদা + কমলা")
    3 -> t("Glass", "কাচ")
    4 -> t("Midnight blue", "মধ্যরাত নীল")
    5 -> t("Forest green", "বনের সবুজ")
    6 -> t("Rose", "গোলাপি")
    7 -> t("Sand", "বালি")
    8 -> t("Neon line", "নিয়ন রেখা")
    9 -> t("Paper", "সাদা-কালো কাগজ")
    10 -> t("Violet", "বেগুনি")
    11 -> t("Steel grey", "স্টিল ধূসর")
    12 -> t("Sunset brown", "সূর্যাস্ত কমলা-বাদামি")
    13 -> t("Ice blue", "বরফ নীল")
    else -> t("Black + green line", "কালো + সবুজ রেখা")
}

internal fun typingName(i: Int): String = when (i) {
    0 -> t("Wide, low", "চওড়া, নিচু")
    1 -> t("Slim bar", "সরু বার")
    2 -> t("Moves up", "উপরে যায়")
    else -> t("Bubble", "বাবল")
}

internal fun wheelName(i: Int): String = when (i) {
    0 -> t("Grey", "ধূসর")
    1 -> t("Amber gear", "অ্যাম্বার গিয়ার")
    else -> t("Light lines", "আলোর রেখা")
}

internal fun mouseBlinkName(i: Int): String = if (i == 0) t("Ring", "শুধু রিং") else t("Purple circle", "বেগুনি গোল")

/** How many of the eight extra features are on. */
internal fun padFeaturesOn(): Int = listOf(
    UiSettings.padFold, UiSettings.padKeyRow, UiSettings.padEditRow, UiSettings.padLoupe,
    UiSettings.padFade, UiSettings.padTuck, UiSettings.padTwoTap, UiSettings.padMagnet,
).count { it }

internal fun padDesignName(i: Int): String = when (i) {
    0 -> t("Small", "ছোট")
    1 -> t("Bigger body", "বড় বডি")
    2 -> t("Arrows outside", "বাইরে অ্যারো")
    3 -> t("Wide + Enter", "চওড়া + Enter")
    4 -> t("Two wings", "দুই পাশে ডানা")
    5 -> t("Drawer", "ড্রয়ার")
    else -> t("Plain", "সাদামাটা")
}

/** A tile with a picture and a name under it; the chosen one has an amber frame. */
@Composable
private fun PictureTile(name: String, chosen: Boolean, width: Int, height: Int, onClick: () -> Unit, picture: @Composable () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        // v0.1.419: light look: the chosen tile stands on a soft blue fill in place of a frame
        Modifier.clip(shape).background(if (chosen && WhiteLook.on) WhiteLook.EqSoft else Color.Transparent).clickable(onClick = onClick).padding(if (WhiteLook.on) 4.dp else 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.size(width.dp, height.dp).clip(shape).background(Color(0xFF0C0C0E))
                .border(if (chosen) 2.5.dp else 1.dp, setEdge(if (chosen) SetAmber else Color.Transparent), shape),
            contentAlignment = Alignment.Center,
        ) { picture() }
        BasicText(name, maxLines = 1, style = label(11, if (chosen) GColors.TextPrimary else GColors.TextSecondary, FontWeight.Medium))
    }
}

/** One extra feature: its name, a button that shows how it looks, and an On/Off switch. */
@Composable
private fun FeatureRow(number: Int, name: String, help: String, on: Boolean, shown: Boolean, onShow: () -> Unit, onChange: (Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BasicText(name, modifier = Modifier.weight(1f), style = label(13, GColors.TextPrimary, FontWeight.Medium))
            Box(
                Modifier.size(30.dp).clip(RoundedCornerShape(15.dp)).background(if (WhiteLook.on) (if (shown) WhiteLook.BlueDeep else WhiteLook.EqSoft) else if (shown) SetAmber else GColors.SurfaceHigh).clickable(onClick = onShow),
                contentAlignment = Alignment.Center,
            ) { BasicText("i", style = label(15, if (WhiteLook.on) (if (shown) Color.White else WhiteLook.BlueDeep) else if (shown) Color(0xFF0A0A0A) else SetAmberText, FontWeight.Bold)) }
            Box(
                Modifier.height(30.dp).width(62.dp).then(if (WhiteLook.on && !on) Modifier.whiteLift(RoundedCornerShape(15.dp)) else Modifier).clip(RoundedCornerShape(15.dp))
                    .background(if (WhiteLook.on) (if (on) WhiteLook.BlueDeep else Color(0xFFFFFFFE)) else if (on) SetAmber else GColors.SurfaceHigh)
                    .clickable { onChange(!on) },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(if (on) t("On", "চালু") else t("Off", "বন্ধ"), maxLines = 1, style = label(13, if (on) (if (WhiteLook.on) Color.White else Color(0xFF0A0A0A)) else GColors.TextSecondary, FontWeight.SemiBold))
            }
        }
        if (shown) {
            FeaturePreview(number)
            BasicText(help, style = label(12, GColors.TextSecondary))
        }
    }
}

/**
 * The picture tiles, wrapped onto as many lines as needed. Every tile is on the screen at once, so each one can be
 * tapped (a sideways row hid the tiles past the third one, and the page could not be pushed sideways to reach them).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TileRow(content: @Composable () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().wheelArea(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

@Composable
internal fun PadColourTiles() {
    val context = LocalContext.current
    TileRow {
        for (i in 0..SettingsSpec.PAD_COLOR_MAX) {
            PictureTile(padColourName(i), UiSettings.padIndex() == i, 100, 130, { UiSettings.padColor = i; UiSettings.padColorSet = true; UiSettings.saveMouse(context) }) {
                PadPicture(PadForm.BIG, 0.4f, colour = i)
            }
        }
    }
}

@Composable
internal fun PadDesignTiles() {
    val context = LocalContext.current
    TileRow {
        for (i in 0..PadForm.PLAIN.ordinal) {
            val form = PadForm.values()[i]
            val wings = form == PadForm.WINGS
            PictureTile(padDesignName(i), UiSettings.padDesign == i, if (wings || form == PadForm.WIDE) 150 else 100, 130, { UiSettings.padDesign = i; UiSettings.saveMouse(context) }) {
                // The drawer is shown open, so its keys can be seen
                PadPicture(form, if (wings) 0.42f else if (form == PadForm.WIDE) 0.44f else 0.4f, PadOptions(drawerOpen = form == PadForm.DRAWER))
            }
        }
    }
}

/** How the pad behaves while the phone keyboard is open. */
@Composable
internal fun TypingTiles() {
    val context = LocalContext.current
    TileRow {
        for (i in 0..SettingsSpec.PAD_TYPING_MAX) {
            PictureTile(typingName(i), UiSettings.padTyping == i, 112, if (i == 2) 130 else 64, { UiSettings.padTyping = i; UiSettings.saveMouse(context) }) {
                when (i) {
                    0 -> PadPicture(PadForm.LOW, 0.28f)
                    1 -> PadPicture(PadForm.MINI, 0.28f)
                    2 -> PadPicture(PadForm.values()[UiSettings.padDesign.coerceIn(0, PadForm.PLAIN.ordinal)], 0.28f)
                    else -> PadBubble()
                }
            }
        }
    }
}

@Composable
internal fun WheelTiles() {
    val context = LocalContext.current
    TileRow {
        for (i in 0..SettingsSpec.WHEEL_STYLE_MAX) {
            PictureTile(wheelName(i), UiSettings.wheelStyle == i, 88, 66, { UiSettings.wheelStyle = i; UiSettings.saveMouse(context) }) {
                WheelBody(i, 11f, 0, Modifier)
            }
        }
    }
}

@Composable
internal fun MouseBlinkTiles() {
    val context = LocalContext.current
    TileRow {
        for (i in 0..SettingsSpec.MOUSE_BLINK_MAX) {
            PictureTile(mouseBlinkName(i), UiSettings.mouseBlink == i, 88, 66, { UiSettings.mouseBlink = i; UiSettings.saveMouse(context) }) { MouseBlinkPicture(i) }
        }
    }
}

/** The eight extra features, each with an "i" that shows how it looks. */
@Composable
internal fun PadFeatureList() {
    val context = LocalContext.current
    var shown by remember { mutableStateOf(0) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BasicText(t("Tap i to see each one.", "দেখতে i চাপুন।"), style = label(12, GColors.TextSecondary))
        @Composable
        fun feature(number: Int, name: String, help: String, on: Boolean, set: (Boolean) -> Unit) {
            FeatureRow(number, name, help, on, shown == number, { shown = if (shown == number) 0 else number }) { set(it); UiSettings.saveMouse(context) }
        }
        feature(1, t("Fold into a bubble", "বাবল বানিয়ে রাখা"),
            t("The minus key on the pad folds it into a small bubble. Tap the bubble to open it again.", "প্যাডের মাইনাস কী চাপলে ছোট বাবল হয়ে যায়। বাবলে টোকা দিলে আবার খোলে।"),
            UiSettings.padFold) { UiSettings.padFold = it }
        feature(2, t("Computer keys row", "কম্পিউটার কী-র সারি"),
            t("Esc, Tab, Home, End, Del and Backspace under the pad.", "প্যাডের নিচে Esc, Tab, Home, End, Del ও ⌫।"),
            UiSettings.padKeyRow) { UiSettings.padKeyRow = it }
        feature(3, t("Edit keys row", "লেখা সম্পাদনার সারি"),
            t("Cut, Copy, Paste, Undo, Redo and Select all under the top bar of the pad.", "প্যাডের উপরের বারের নিচে Cut, Copy, Paste, Undo, Redo ও সব বাছাই।"),
            UiSettings.padEditRow) { UiSettings.padEditRow = it }
        feature(4, t("Fine pointer with magnifier", "সূক্ষ্ম পয়েন্টার ও আতশি কাচ"),
            t("Rest a finger on the dots: the pointer then moves slowly. The magnifier needs Android 9 or newer.", "ডটের উপর আঙুল ধরে রাখুন: পয়েন্টার ধীরে চলবে। আতশি কাচের জন্য Android 9 বা নতুন লাগে।"),
            UiSettings.padLoupe) { UiSettings.padLoupe = it }
        feature(5, t("Fade while resting", "অলস থাকলে আবছা"),
            t("After 3 quiet seconds the pad turns see-through; a touch brings it back.", "৩ সেকেন্ড না ছুঁলে প্যাড আবছা হয়; ছুঁলেই ফিরে আসে।"),
            UiSettings.padFade) { UiSettings.padFade = it }
        feature(6, t("Hide at the edge", "কিনারায় লুকানো"),
            t("Push the pad past a side edge by its top bar; a thin tab stays. Tap the tab to bring it back.", "উপরের বার ধরে প্যাড পাশের কিনারার বাইরে ঠেলুন; সরু ট্যাব থাকবে। ট্যাবে টোকা দিলে ফিরবে।"),
            UiSettings.padTuck) { UiSettings.padTuck = it }
        feature(7, t("Two-finger tap = right click", "দুই আঙুলে টোকা = রাইট ক্লিক"),
            t("Tap the dots with two fingers together to open the right-click menu.", "ডটের উপর একসাথে দুই আঙুলে টোকা দিলে রাইট-ক্লিক মেনু খোলে।"),
            UiSettings.padTwoTap) { UiSettings.padTwoTap = it }
        feature(8, t("Magnet pointer", "চুম্বক পয়েন্টার"),
            t("When the pointer stops on or beside a button, it moves to the middle of it.", "পয়েন্টার কোনো বোতামের উপরে বা পাশে থামলে তার মাঝখানে চলে যায়।"),
            UiSettings.padMagnet) { UiSettings.padMagnet = it }
    }
}
