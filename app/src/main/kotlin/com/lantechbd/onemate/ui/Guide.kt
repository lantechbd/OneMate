package com.lantechbd.onemate.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shows the first-run guide over the whole app until it is finished or skipped. */
@Composable
internal fun GuideHost() {
    val context = LocalContext.current
    if (UiSettings.guideSeen) return
    GuideScreen { UiSettings.saveGuideSeen(context, true) }
}

/** One page of the guide: its words and its moving picture. [picture] gets a clock that runs from 0 to 1 again and again. */
private class GuidePage(val title: String, val text: String, val picture: @Composable (Float) -> Unit)

// Size of the drawing area; it is scaled down on a screen that has less room
private val ART_W = 280.dp
private val ART_H = 290.dp

@Composable
private fun GuideScreen(onDone: () -> Unit) {
    val pages = listOf(
        GuidePage(
            tApp("Two keyboards", "দুটি কিবোর্ড"),
            tApp("Swipe sideways over the number keys to change between Basic and Scientific.", "নম্বর কী-এর উপর পাশে সোয়াইপ করলে বেসিক ও সায়েন্টিফিক বদলায়।"),
        ) { SwitchArt(it) },
        GuidePage(
            tApp("Everything is in More", "সব আছে মোর-এ"),
            tApp("Tap the four squares to open every mode and tool.", "চার-ঘর কী চাপলে সব মোড ও টুল খোলে।"),
        ) { MoreArt(it) },
        GuidePage(
            tApp("Just type to find", "লিখলেই খুঁজে দেয়"),
            tApp("The list changes with every letter. There is no button to press.", "প্রতিটি অক্ষরের সাথে তালিকা বদলায়। কোনো বোতাম চাপতে হয় না।"),
        ) { SearchArt(it) },
        GuidePage(
            tApp("Your most used", "আপনার বেশি ব্যবহৃত"),
            tApp("\"Most used\" gathers the tools you open. The star and the pin keep your own choices.", "আপনি যে টুল খোলেন, \"বেশি ব্যবহৃত\"-এ জমা হয়। স্টার ও পিনে নিজের পছন্দ রাখুন।"),
        ) { MostArt(it) },
        GuidePage(
            tApp("One-hand keypad", "এক হাতের কিপ্যাড"),
            tApp("On the Basic keyboard tap a small hand at the side, and tap it again to go back. Drag the pointing hand up for bigger keys.", "বেসিক কিবোর্ডে পাশের ছোট হাত চাপুন, আবার চাপলে আগের মতো। কী বড় করতে উপরমুখী হাতটি উপরে টানুন।"),
        ) { HandArt(it) },
        GuidePage(
            tApp("A mouse on the screen", "স্ক্রিনে মাউস"),
            tApp("The mouse key brings out a pointer with a touch pad. Tap the key again to put it away.", "মাউস কী চাপলে টাচ প্যাডসহ পয়েন্টার আসে। আবার চাপলে চলে যায়।"),
        ) { MouseArt(it) },
        GuidePage(
            tApp("The top bar", "উপরের বার"),
            tApp("Your tools are one tap away. See this guide again in Settings, under Keypad.", "দরকারি জিনিস এক চাপেই। গাইডটি আবার দেখতে সেটিংসের কিপ্যাড অংশে যান।"),
        ) { TopBarArt(it) },
    )
    var page by remember { mutableIntStateOf(0) }
    val shown = page.coerceIn(0, pages.size - 1)
    val last = shown == pages.size - 1
    BackHandler { if (shown > 0) page = shown - 1 else onDone() }
    Column(
        Modifier.fillMaxSize().background(GColors.Background).blockTaps()
            .pointerInput(shown) {
                var total = 0f
                val threshold = 56.dp.toPx()
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (total < -threshold && shown < pages.size - 1) page = shown + 1 else if (total > threshold && shown > 0) page = shown - 1
                    },
                    onHorizontalDrag = { _, dx -> total += dx },
                )
            }
            .windowInsetsPadding(WindowInsets.systemBars).padding(horizontal = 22.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText("OneMate", style = guideText(18, GColors.Amber, FontWeight.SemiBold))
            Spacer(Modifier.weight(1f))
            GuideButton(tApp("Skip", "বাদ দিন"), filled = false, modifier = Modifier.width(96.dp), onClick = onDone)
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val scale = minOf(maxWidth / ART_W, maxHeight / ART_H, 1.2f)
            // The clock starts again on every page
            key(shown) {
                val clock = rememberInfiniteTransition(label = "guide")
                val time by clock.animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "time")
                Box(Modifier.requiredSize(ART_W, ART_H).graphicsLayer { scaleX = scale; scaleY = scale }) { pages[shown].picture(time) }
            }
        }
        BasicText(pages[shown].title, style = guideText(21, GColors.TextPrimary, FontWeight.Bold))
        Spacer(Modifier.height(6.dp))
        BasicText(pages[shown].text, style = guideText(14, GColors.TextSecondary))
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            pages.indices.forEach { i ->
                Box(Modifier.size(width = if (i == shown) 18.dp else 7.dp, height = 7.dp).clip(CircleShape).background(if (i == shown) GColors.Amber else GColors.TextSecondary.copy(alpha = 0.35f)))
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (shown > 0) GuideButton(tApp("Back", "আগের"), filled = false, modifier = Modifier.weight(1f)) { page = shown - 1 }
            GuideButton(if (last) tApp("Start", "শুরু করুন") else tApp("Next", "পরের"), filled = true, modifier = Modifier.weight(2f)) {
                if (last) onDone() else page = shown + 1
            }
        }
    }
}

private fun guideText(size: Int, color: Color, weight: FontWeight = FontWeight.Normal) =
    TextStyle(color = color, fontSize = size.sp, fontWeight = weight, fontFamily = InterFamily, textAlign = TextAlign.Center)

@Composable
private fun GuideButton(label: String, filled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier.height(44.dp).clip(shape).background(if (filled) GColors.Amber else GColors.Surface)
            .border(1.dp, if (filled) GColors.Amber else Color.Transparent, shape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { BasicText(label, maxLines = 1, style = guideText(15, if (filled) GColors.Ink else GColors.TextPrimary, FontWeight.SemiBold)) }
}

// ---------------------------------------------------------------------------------------------
// The moving pictures
// ---------------------------------------------------------------------------------------------

private val FOUR_SQUARES = listOf("M4 4h6v6H4z", "M14 4h6v6h-6z", "M4 14h6v6H4z", "M14 14h6v6h-6z")
private val UNDO_ART = listOf("M9 14L4 9l5-5", "M4 9h10.5a5.5 5.5 0 0 1 0 11H11")
private val REDO_ART = listOf("M15 14l5-5-5-5", "M20 9H9.5a5.5 5.5 0 0 0 0 11H13")
private val MOUSE_ART = listOf("M5.5 8.5a6.5 6.5 0 0 1 13 0v7a6.5 6.5 0 0 1-13 0z", "M5.5 10.5h13", "M12 5v3")
private val FIND_ART = listOf("M11 4a7 7 0 1 0 0.01 0", "M16.5 16.5L21 21")
private val STAR_ART = listOf("M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z")
private val PIN_ART = listOf("M9 4h6l-1 6 3 3v2H7v-2l3-3z", "M12 15v6")
private val POINTER_ART = listOf("M5 3l14 8-6 1.5-3 6z")

/** How far [time] has gone between [from] and [to], 0 to 1. */
private fun span(time: Float, from: Float, to: Float): Float = ((time - from) / (to - from)).coerceIn(0f, 1f)

/** The finger: a soft round mark; [pressed] draws it smaller and brighter. */
@Composable
private fun Finger(x: Dp, y: Dp, pressed: Boolean = false) {
    val d = if (pressed) 26.dp else 32.dp
    Box(
        Modifier.offset(x - d / 2, y - d / 2).size(d).clip(CircleShape)
            .background(GColors.TextPrimary.copy(alpha = if (pressed) 0.45f else 0.22f))
            ,
    )
}

@Composable
private fun ArtBox(modifier: Modifier, lit: Boolean = false, content: @Composable () -> Unit = {}) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier.clip(shape).background(if (lit) GColors.Amber.copy(alpha = 0.2f) else GColors.Surface)
            .border(1.dp, if (lit) GColors.Amber else Color.Transparent, shape),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun Label(text: String, size: Int = 12, color: Color = GColors.TextPrimary) {
    BasicText(text, maxLines = 1, style = guideText(size, color, FontWeight.SemiBold))
}

/** A small keypad of four columns. */
@Composable
private fun MiniKeys(rows: List<List<String>>, modifier: Modifier, keyH: Dp = 38.dp) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { ArtBox(Modifier.weight(1f).height(keyH)) { Label(it, 13) } }
            }
        }
    }
}

private val BASIC_KEYS = listOf(listOf("7", "8", "9", "÷"), listOf("4", "5", "6", "×"), listOf("1", "2", "3", "−"), listOf("0", ".", "=", "+"))
private val SCI_KEYS = listOf(listOf("sin", "cos", "tan", "ln"), listOf("x²", "√", "xʸ", "log"), listOf("π", "e", "(", ")"), listOf("0", ".", "=", "+"))

/** A finger sweeps over the keys: the Scientific page slides in, then the Basic one comes back. */
@Composable
private fun SwitchArt(time: Float) {
    val away = span(time, 0.15f, 0.38f)
    val back = span(time, 0.65f, 0.88f)
    val turned = away - back
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ArtBox(Modifier.size(96.dp, 30.dp), lit = turned < 0.5f) { Label(tApp("Basic", "বেসিক")) }
            ArtBox(Modifier.size(96.dp, 30.dp), lit = turned >= 0.5f) { Label(tApp("Scientific", "সায়েন্টিফিক")) }
        }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(240.dp, 180.dp).clipToBounds()) {
            MiniKeys(BASIC_KEYS, Modifier.width(240.dp).offset(x = (-250).dp * turned))
            MiniKeys(SCI_KEYS, Modifier.width(240.dp).offset(x = 250.dp * (1f - turned)))
        }
    }
    if (time in 0.1f..0.4f) Finger(220.dp - 160.dp * away, 160.dp, pressed = true)
    if (time in 0.6f..0.9f) Finger(60.dp + 160.dp * back, 160.dp, pressed = true)
}

/** The editing keys with one key lit. */
@Composable
private fun KeyStrip(lit: Int, modifier: Modifier = Modifier) {
    Row(modifier.width(ART_W), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        listOf(FOUR_SQUARES, UNDO_ART, REDO_ART, MOUSE_ART, null, null).forEachIndexed { i, icon ->
            ArtBox(Modifier.weight(1f).height(40.dp), lit = i == lit) {
                if (icon != null) SvgIcon(icon, 18.dp, if (i == 0) GColors.Amber else GColors.TextPrimary, 1.8f)
                else Label(if (i == 4) "(" else ")", 15)
            }
        }
    }
}

/** A tap on the four squares lets the More page drop down. */
@Composable
private fun MoreArt(time: Float) {
    val drop = span(time, 0.32f, 0.52f)
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.offset(y = 6.dp).size(ART_W, 194.dp).clipToBounds()) {
            Column(Modifier.offset(y = (-200).dp * (1f - drop)), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    listOf(tApp("Basic", "বেসিক"), tApp("Scientific", "সায়েন্টিফিক"), tApp("Khata", "হিসাব")),
                    // Measure exists only in the Full build; the Lite build shows another tile in its place
                    listOf(if (Features.measure) tApp("Measure", "মাপ") else tApp("Electrical", "ইলেকট্রিক্যাল"), tApp("Medical", "মেডিকেল"), tApp("Civil", "সিভিল")),
                    listOf(tApp("Finance", "ফাইন্যান্স"), tApp("Date", "তারিখ"), tApp("Graph", "গ্রাফ")),
                ).forEach { row ->
                    Row(Modifier.width(ART_W), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { ArtBox(Modifier.weight(1f).height(56.dp)) { Label(it, 11) } }
                    }
                }
            }
        }
        KeyStrip(if (time in 0.2f..0.55f) 0 else -1, Modifier.offset(y = 220.dp))
        if (time < 0.5f) Finger(22.dp, 244.dp + 24.dp * (1f - span(time, 0f, 0.22f)), pressed = time > 0.22f)
    }
}

/** Letters appear one by one in the search box and the tiles are filtered at once. */
@Composable
private fun SearchArt(time: Float) {
    val word = "beam"
    val typed = word.take((span(time, 0.15f, 0.65f) * word.length).toInt())
    val all = listOf("Basic", "Khata", "Beam", "Medical", "Beam design", "Battery", "Civil", "Simple beam", "Measure").filter { Features.measure || it != "Measure" }
    val fit = if (typed.isEmpty()) all else all.filter { name -> name.lowercase().split(" ").any { it.startsWith(typed) } }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ArtBox(Modifier.fillMaxWidth().height(44.dp), lit = typed.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SvgIcon(FIND_ART, 17.dp, GColors.Amber, 2f)
                Label(typed + "|", 15)
            }
        }
        fit.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { ArtBox(Modifier.weight(1f).height(60.dp)) { Label(it, 11) } }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** The small buttons fill up, then the star and the pin light up. */
@Composable
private fun MostArt(time: Float) {
    val filled = (span(time, 0.1f, 0.65f) * 12).toInt()
    val signs = listOf("±", "π", "√", "∑", "%", "Ω", "÷", "×", "=", "+", "−", "x²")
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ArtBox(Modifier.size(130.dp, 32.dp), lit = true) { Label(tApp("Most used", "বেশি ব্যবহৃত")) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { tile ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(2) { r ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(2) { c ->
                                val n = tile * 4 + r * 2 + c
                                ArtBox(Modifier.weight(1f).height(44.dp), lit = n == filled - 1) { if (n < filled) Label(signs[n], 16, GColors.Amber) }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        ArtBox(Modifier.size(120.dp, 96.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    val star = time > 0.72f
                    val pin = time > 0.85f
                    SvgIcon(STAR_ART, 24.dp, if (star) GColors.Amber else GColors.TextSecondary, 1.7f, fill = star)
                    SvgIcon(PIN_ART, 24.dp, if (pin) GColors.Amber else GColors.TextSecondary, 1.7f, fill = pin)
                }
                Label(tApp("Khata", "হিসাব"))
            }
        }
    }
}

/** A tap on the hand at the right side makes the keyboard small and moves it to that side; a second tap brings it back. */
@Composable
private fun HandArt(time: Float) {
    val small = span(time, 0.25f, 0.4f) - span(time, 0.75f, 0.9f)
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.offset(x = 4.dp, y = 50.dp).size(236.dp, 180.dp)) {
            val width = 236.dp - 76.dp * small
            MiniKeys(BASIC_KEYS, Modifier.align(Alignment.BottomEnd).width(width), keyH = 38.dp - 8.dp * small)
        }
        Box(Modifier.offset(x = 250.dp, y = 190.dp)) { SideHand(pointsRight = false, size = 26.dp, color = GColors.Amber, stroke = if (small > 0.5f) 2.8f else 2f) }
        Box(Modifier.offset(x = 251.dp, y = 130.dp)) { SvgIcon(PointHandIcon, 24.dp, GColors.Amber, 2f) }
        if (time in 0.12f..0.32f || time in 0.62f..0.82f) Finger(263.dp, 204.dp, pressed = time in 0.22f..0.32f || time in 0.72f..0.82f)
    }
}

/** A tap on the mouse key brings the touch pad; the pointer follows the finger. */
@Composable
private fun MouseArt(time: Float) {
    val on = time > 0.25f
    val move = span(time, 0.4f, 0.9f)
    Box(Modifier.fillMaxSize()) {
        KeyStrip(if (time in 0.12f..0.35f) 3 else -1, Modifier.offset(y = 20.dp))
        if (on) {
            ArtBox(Modifier.offset(x = 50.dp, y = 160.dp).size(180.dp, 120.dp))
            Box(Modifier.offset(x = 60.dp + 140.dp * move, y = 130.dp - 40.dp * move)) { SvgIcon(POINTER_ART, 30.dp, GColors.Amber, 2f, fill = true) }
            Finger(90.dp + 100.dp * move, 240.dp - 30.dp * move, pressed = true)
        } else Finger(163.dp, 44.dp + 20.dp * (1f - span(time, 0f, 0.14f)), pressed = time > 0.14f)
    }
}

/** The icons of the top bar light up one after another, each with its name. */
@Composable
private fun TopBarArt(time: Float) {
    val icons = listOf(
        Icons.LedgerFlat to tApp("Khata (ledger)", "খাতা"),
        Icons.Camera to tApp("Camera", "ক্যামেরা"),
        Icons.Ruler to tApp("Measure", "মাপ"),
        listOf("M18.5 8a8 8 0 0 0-13 1", "M5.5 16a8 8 0 0 0 13-1", "M5 4v5h5", "M19 20v-5h-5") to tApp("Auto-rotate", "অটো-রোটেট"),
        listOf("M7 2v15h15", "M2 7h15v15") to tApp("Picture of the page", "পাতার ছবি"),
        Icons.History to tApp("History", "হিস্টোরি"),
        Icons.User to tApp("Account", "অ্যাকাউন্ট"),
    ).let { all -> if (Features.measure) all else all.filter { it.first !== Icons.Ruler } }
    val lit = (time * icons.size).toInt().coerceIn(0, icons.size - 1)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            icons.forEachIndexed { i, (icon, _) ->
                ArtBox(Modifier.weight(1f).height(44.dp), lit = i == lit) { SvgIcon(icon, 20.dp, if (i == lit) GColors.Amber else GColors.TextPrimary, 1.8f) }
            }
        }
        Spacer(Modifier.height(30.dp))
        SvgIcon(icons[lit].first, 72.dp, GColors.Amber, 1.4f)
        Spacer(Modifier.height(16.dp))
        Label(icons[lit].second, 17)
    }
}
