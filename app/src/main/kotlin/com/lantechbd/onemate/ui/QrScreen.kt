package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.QrCode
import com.lantechbd.onemate.engine.QrScenes
import com.lantechbd.onemate.engine.QrStyle
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.imePadding
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas

private val QR_COLORS = listOf(
    0xFF000000.toInt(), 0xFF1B2A41.toInt(), 0xFF0B5FFF.toInt(), 0xFF0E7C3A.toInt(), 0xFFB3261E.toInt(), 0xFF6A1B9A.toInt(), 0xFFE65100.toInt(),
    0xFFFFFFFF.toInt(), 0xFFFFF8E1.toInt(), 0xFFE3F2FD.toInt(), 0xFFE8F5E9.toInt(), 0xFFFCE4EC.toInt(), 0xFFEDE7F6.toInt(), 0xFF9E9E9E.toInt(),
)

/** A row of colour dots; the chosen one has a ring. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorRow(name: String, chosen: Int, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText(name, style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            QR_COLORS.forEach { c ->
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                        .border(if (c == chosen) 3.dp else 1.dp, if (c == chosen) GColors.Amber else Color.Transparent, CircleShape)
                        .clickable { onPick(c) },
                )
            }
        }
    }
}

/** A number as short text: whole numbers without a dot, otherwise up to two decimals. */
private fun fmtNum(v: Double): String =
    java.math.BigDecimal(v).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

private fun roundNum(v: Double): Double = Math.round(v * 100.0) / 100.0

/** A small box where a number can be typed (a dot is allowed, e.g. 1.1). */
@Composable
private fun NumInput(value: Double, onChange: (Double) -> Unit, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf(fmtNum(value)) }
    var focused by remember { mutableStateOf(false) }
    // While typing the text is the user's own; when the box is left (or the value changes from outside) it shows the real value
    LaunchedEffect(value, focused) { if (!focused) text = fmtNum(value) }
    // v0.1.333: the digits come from the tools' keypad
    val pad = rememberNumberPad()
    val edit: (String) -> Unit = { t ->
        text = t
        t.replace(',', '.').toDoubleOrNull()?.let(onChange)
    }
    NumberPadHost(pad, true, text, edit, allowDot = true)
    BasicTextField(
        value = text,
        onValueChange = edit,
        readOnly = true,
        singleLine = true,
        textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
        cursorBrush = SolidColor(GColors.Amber),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.numberPadFocus(pad, true).height(38.dp).clip(RoundedCornerShape(10.dp)).background(GColors.SurfaceHigh).onFocusChanged { focused = it.isFocused },
        decorationBox = { inner -> Box(Modifier.fillMaxSize().padding(horizontal = 6.dp), contentAlignment = Alignment.Center) { inner() } },
    )
}

/**
 * A length with minus and plus buttons (they move by [step] in the chosen unit) and a box to type it.
 * [value] and [onChange] are in pixels; [factor] is how many pixels one chosen unit is.
 */
@Composable
private fun NumRow(name: String, value: Double, step: Double, factor: Double = 1.0, onChange: (Double) -> Unit) {
    val shown = value / factor
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(name, modifier = Modifier.weight(1f), style = TextStyle(color = GColors.TextPrimary, fontSize = 14.sp, fontFamily = InterFamily))
        RefChip("\u2212", false) { onChange(roundNum(shown - step) * factor) }
        NumInput(shown, { onChange(it * factor) }, Modifier.width(78.dp))
        RefChip("+", false) { onChange(roundNum(shown + step) * factor) }
    }
}

private val LINK_PATHS = listOf("M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1", "M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1")

/** The chain button of design programs: linked (amber) or not linked (grey, with a slash). */
@Composable
private fun LinkButton(on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).background(if (on) accentTint(0.22f) else GColors.SurfaceHigh).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        SvgIcon(if (on) LINK_PATHS else LINK_PATHS + listOf("M5 5l14 14"), 18.dp, if (on) accentTintInk(GColors.Amber) else GColors.TextSecondary, 2f)
    }
}

/** v0.1.435: a light-look action button of the QR page: a white card with a soft shadow, an optional icon and a coloured word. */
@Composable
private fun QrLightButton(text: String, icon: List<String>?, ink: Color, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val c = if (enabled) ink else Color(0xFFA3A8B1)
    Row(
        modifier.height(46.dp).whiteSoft(shape).clip(shape).background(Color.White).clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) { SvgIcon(icon, 16.dp, c, 1.6f); Box(Modifier.width(6.dp)) }
        BasicText(text, maxLines = 1, style = TextStyle(color = c, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
    }
}

/** One corner style with a tiny picture of the corner. */
@Composable
private fun CornerKindChip(path: String, name: String, chosen: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(40.dp).clip(RoundedCornerShape(12.dp)).background(if (chosen) AccentFill else GColors.SurfaceHigh).clickable(onClick = onClick).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        SvgIcon(listOf(path), 18.dp, if (chosen) AccentInk else GColors.TextPrimary, 2.2f)
        Box(Modifier.width(5.dp))
        BasicText(name, maxLines = 1, style = TextStyle(color = if (chosen) AccentInk else GColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
    }
}

/**
 * The QR tool: type or paste any text or link and it becomes a QR code a phone camera can read. The last answer of the
 * calculator is offered with one tap. The look of the picture (size, padding, border, colours, dots, error correction,
 * centre mark) is designed below the preview; the last design is kept. The code can be copied, shared or saved as a picture.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QrScreen(text: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf(text ?: "") }
    var dark by remember { mutableStateOf(false) }
    var format by remember { mutableStateOf(ExportFormat.PNG) }
    var designer by remember { mutableStateOf(false) }
    // How much one press of minus / plus changes a number, and whether width and height (and the four corners) move together
    var step by remember { mutableStateOf(1.0) }
    var linkWH by remember { mutableStateOf(true) }
    // Unit of the lengths: pixels, or millimetres / centimetres / inches at 300 dots per inch (the size of a printed picture)
    var unit by remember { mutableStateOf(0) }
    val factor = listOf(1.0, 300.0 / 25.4, 300.0 / 2.54, 300.0)[unit]
    var linkCorners by remember { mutableStateOf(UiSettings.qrStyle.let { it.radiusTR < 0 && it.radiusBR < 0 && it.radiusBL < 0 }) }
    // Height of the fixed picture box; two fingers make it smaller or bigger
    var previewH by remember { mutableStateOf(220f) }
    val style = UiSettings.qrStyle
    fun put(v: QrStyle) = UiSettings.saveQrStyle(context, v)
    // True when the picture to be picked is kept in colour, false for black and white
    var pickColour by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val mask = if (pickColour) QrPicture.toColour(context, uri) else QrPicture.toMask(context, uri)
            if (mask != null) put(UiSettings.qrStyle.copy(logoBits = mask, level = maxOf(UiSettings.qrStyle.level, 2)))
            else Toast.makeText(context, t("This picture could not be read.", "ছবিটি পড়া যায়নি।"), Toast.LENGTH_SHORT).show()
        }
    }
    val modules = remember(input, style.level) { if (input.isEmpty()) null else QrCode.encode(input, style.level) }
    // A stamp line in the same way as the other result pictures
    val title = t("QR code", "কিউআর কোড")
    // v0.1.264: the page exports like every standard page
    val page = rememberChromePage()
    // The page moves up above the keyboard while typing
    ChromePageHost(page, title, rootModifier = Modifier.imePadding().mouseRoom(), header = { onExport -> ToolHeader(title, onBack, toolHelp("qr"), onExport = onExport, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on) }) {
        val scene = remember(modules, style, dark, input, UiSettings.stamp) {
            if (modules == null || input.isEmpty()) null else QrScenes.scene(modules, style, input, dark, stampLine(context, title), UiSettings.stamp.pos, QrStampSize())
        }
        // The text of a made code is also kept in the history
        RecordHistory(title, "", input.take(200), if (scene != null) t("QR code made", "কিউআর কোড তৈরি") else "")
        // The picture stays here while everything below scrolls up under it, so every change can be seen at once.
        // Two fingers on it make the box smaller or bigger (the saved picture does not change).
        if (scene != null) {
            Box(
                Modifier.fillMaxWidth().height(previewH.dp).clip(RoundedCornerShape(16.dp)).background(if (dark) Color(0xFF111111) else Color(0xFFF2F2F2))
                    .ownsPinch().pointerInput(Unit) { detectTransformGestures { _, _, zoom, _ -> if (zoom != 1f) previewH = (previewH * zoom).coerceIn(90f, 440f) } },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                    val k = minOf(size.width / scene.width.toFloat(), size.height / scene.height.toFloat())
                    drawIntoCanvas { c ->
                        c.nativeCanvas.save()
                        c.nativeCanvas.translate((size.width - scene.width.toFloat() * k) / 2f, (size.height - scene.height.toFloat() * k) / 2f)
                        SceneDraw.draw(c.nativeCanvas, scene, k)
                        c.nativeCanvas.restore()
                    }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val info = TextStyle(color = GColors.TextSecondary, fontSize = 14.sp, fontFamily = InterFamily)
            BasicText(t("Type or paste any text or link:", "যেকোনো লেখা বা লিংক লিখুন বা পেস্ট করুন:"), style = info)
            // A small box with a fixed height: a long text scrolls inside it and never pushes the buttons away
            RefField(input, { input = it.take(1200) }, t("Text or link, e.g. https://lantechbd.com", "লেখা বা লিংক, যেমন https://lantechbd.com"), singleLine = false, tall = true, modifier = Modifier.height(84.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (WhiteLook.on) {
                    // v0.1.435 (sample QR-DATE-NEW): white cards; Paste in blue with a clipboard, Clear in red with a cross
                    QrLightButton(t("Last answer", "শেষ উত্তর"), null, Color(0xFF22252B), !text.isNullOrEmpty(), Modifier.weight(1f)) { if (!text.isNullOrEmpty()) input = text }
                    QrLightButton(t("Paste", "পেস্ট"), listOf("M9 4h6v3H9z", "M7 6H5v14h14V6h-2"), WhiteLook.BlueDeep, true, Modifier.weight(1f)) { ExportKit.pasteText(context)?.let { input = it.take(1200) } }
                    QrLightButton(t("Clear", "মুছুন"), listOf("M6 6l12 12", "M18 6L6 18"), Color(0xFFD93025), true, Modifier.weight(1f)) { input = "" }
                } else {
                    RefButton(t("Last answer", "শেষ উত্তর"), { if (!text.isNullOrEmpty()) input = text }, modifier = Modifier.weight(1f), enabled = !text.isNullOrEmpty(), filled = false)
                    RefButton(t("Paste", "পেস্ট"), { ExportKit.pasteText(context)?.let { input = it.take(1200) } }, modifier = Modifier.weight(1f), filled = false)
                    RefButton(t("Clear", "মুছুন"), { input = "" }, modifier = Modifier.weight(1f), filled = false)
                }
            }
            if (input.isEmpty()) {
                BasicText(t("The QR code appears here as you type.", "লিখতে থাকলে কিউআর কোড এখানে দেখা যাবে।"), style = info)
            } else if (modules == null) {
                BasicText(t("The text is too long for a QR code. Try a lower error correction.", "লেখাটি কিউআর কোডের জন্য খুব বড়। ত্রুটি সংশোধন কমিয়ে দেখুন।"), style = info)
            } else if (scene != null) {
                // Warnings: what may stop a phone from reading the code
                val warn = style.warnings(modules.size)
                warn.forEach { w ->
                    BasicText(
                        when (w) {
                            "contrast" -> t("The two colours are too close: a phone may not read it.", "দুই রঙ খুব কাছাকাছি: ফোন পড়তে নাও পারে।")
                            "inverted" -> t("Light dots on a dark ground: some scanners cannot read this.", "গাঢ় জমিতে হালকা বিন্দু: কিছু স্ক্যানার পড়তে পারে না।")
                            "padding" -> t("The empty border around the code is too thin: increase the padding.", "কোডের চারপাশের ফাঁকা অংশ খুব কম: প্যাডিং বাড়ান।")
                            else -> t("A centre mark needs error correction Q or H.", "মাঝের চিহ্নের জন্য ত্রুটি সংশোধন Q বা H লাগে।")
                        },
                        style = TextStyle(color = GColors.AmberText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RefChip(t("White board", "সাদা বোর্ড"), !dark) { dark = false }
                    RefChip(t("Black board", "কালো বোর্ড"), dark) { dark = true }
                    RefChip(t("Customize", "কাস্টমাইজ"), designer) { designer = !designer }
                }
                if (designer) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(GColors.Surface).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        BasicText(t("Unit of the sizes (mm, cm and inch at 300 dpi)", "মাপের একক (mm, cm, inch ৩০০ dpi-তে)"), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("px", "mm", "cm", "inch").forEachIndexed { i, n -> RefChip(n, unit == i, Modifier.weight(1f)) { unit = i } }
                        }
                        // How much minus / plus change a number (a number can also be typed in its box, e.g. 1.1)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BasicText(t("Step", "ধাপ"), modifier = Modifier.weight(1f), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
                            listOf(0.1, 1.0, 10.0).forEach { v -> RefChip(fmtNum(v), step == v) { step = v } }
                        }
                        NumRow(t("Width", "প্রস্থ"), style.boxW, step, factor) { w ->
                            if (linkWH && style.boxW > 0) put(style.copy(boxW = w, boxH = roundNum(w * style.boxH / style.boxW))) else put(style.copy(boxW = w))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            LinkButton(linkWH) { linkWH = !linkWH }
                        }
                        NumRow(t("Height", "উচ্চতা"), style.boxH, step, factor) { h ->
                            if (linkWH && style.boxH > 0) put(style.copy(boxH = h, boxW = roundNum(h * style.boxW / style.boxH))) else put(style.copy(boxH = h))
                        }
                        NumRow(t("Padding", "প্যাডিং"), style.padding, step, factor) { put(style.copy(padding = it)) }
                        // Corners: the style (round, inverted round, chamfer) and the radius; the chain links the four corners
                        BasicText(t("Corner style", "কোণের স্টাইল"), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CornerKindChip("M5 19V12A7 7 0 0 1 12 5H19", t("Round", "গোল"), style.cornerKind == 0, Modifier.weight(1f)) { put(style.copy(cornerKind = 0)) }
                            CornerKindChip("M5 19V12A7 7 0 0 0 12 5H19", t("Inverted", "ভেতরে বাঁকা"), style.cornerKind == 1, Modifier.weight(1.2f)) { put(style.copy(cornerKind = 1)) }
                            CornerKindChip("M5 19V12L12 5H19", t("Cut", "কাটা"), style.cornerKind == 2, Modifier.weight(1f)) { put(style.copy(cornerKind = 2)) }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            BasicText(
                                if (linkCorners) t("All four corners together", "চার কোণ একসাথে") else t("Each corner on its own", "প্রতিটি কোণ আলাদা"),
                                modifier = Modifier.weight(1f), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily),
                            )
                            LinkButton(linkCorners) {
                                linkCorners = !linkCorners
                                // Linked: the other three follow the first again. Not linked: each starts from the current value.
                                if (linkCorners) put(style.copy(radiusTR = -1.0, radiusBR = -1.0, radiusBL = -1.0))
                                else { val r = style.radius; put(style.copy(radiusTR = r, radiusBR = r, radiusBL = r)) }
                            }
                        }
                        if (linkCorners) {
                            NumRow(t("Corner radius", "কোণের বক্রতা"), style.radius, step, factor) { put(style.copy(radius = it)) }
                        } else {
                            val cr = style.corners()
                            NumRow(t("Top left", "উপরে বাঁ"), cr[0], step, factor) { put(style.copy(radius = it)) }
                            NumRow(t("Top right", "উপরে ডান"), cr[1], step, factor) { put(style.copy(radiusTR = it)) }
                            NumRow(t("Bottom right", "নিচে ডান"), cr[2], step, factor) { put(style.copy(radiusBR = it)) }
                            NumRow(t("Bottom left", "নিচে বাঁ"), cr[3], step, factor) { put(style.copy(radiusBL = it)) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RefChip(t("Border on", "বর্ডার চালু"), style.borderOn) { put(style.copy(borderOn = true)) }
                            RefChip(t("Border off", "বর্ডার বন্ধ"), !style.borderOn) { put(style.copy(borderOn = false)) }
                        }
                        if (style.borderOn) {
                            NumRow(t("Border thickness", "বর্ডারের পুরুত্ব"), style.borderW, step, factor) { put(style.copy(borderW = it)) }
                            ColorRow(t("Border colour", "বর্ডারের রঙ"), style.borderColor) { put(style.copy(borderColor = it)) }
                        }
                        ColorRow(t("Dot colour", "বিন্দুর রঙ"), style.fg) { put(style.copy(fg = it)) }
                        ColorRow(t("Background colour", "পটভূমির রঙ"), style.bg) { put(style.copy(bg = it)) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RefChip(t("Square dots", "চৌকো বিন্দু"), !style.roundDots) { put(style.copy(roundDots = false)) }
                            RefChip(t("Round dots", "গোল বিন্দু"), style.roundDots) { put(style.copy(roundDots = true)) }
                        }
                        BasicText(t("Error correction (higher = survives damage, holds less text)", "ত্রুটি সংশোধন (বেশি হলে নষ্ট হলেও পড়া যায়, কিন্তু কম লেখা ধরে)"), style = info)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("L", "M", "Q", "H").forEachIndexed { i, n -> RefChip(n, style.level == i) { put(style.copy(level = i)) } }
                        }
                        BasicText(t("Centre mark (1 to 4 letters, empty = none)", "মাঝের চিহ্ন (১ থেকে ৪ অক্ষর, খালি = নেই)"), style = info)
                        RefField(style.logo, { put(style.copy(logo = it.take(4))) }, "LT")
                        BasicText(t("Lines under the code", "কোডের নিচের লাইন"), style = info)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RefChip(t("Date line on", "তারিখ লাইন চালু"), style.showStamp) { put(style.copy(showStamp = true)) }
                            RefChip(t("Date line off", "তারিখ লাইন বন্ধ"), !style.showStamp) { put(style.copy(showStamp = false)) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RefChip(t("Text on", "লেখা চালু"), style.showCaption) { put(style.copy(showCaption = true)) }
                            RefChip(t("Text off", "লেখা বন্ধ"), !style.showCaption) { put(style.copy(showCaption = false)) }
                        }
                        BasicText(t("Picture in the middle (PNG, JPG or SVG; simple logos work best)", "মাঝের ছবি (PNG, JPG বা SVG; সহজ লোগো সবচেয়ে ভালো)"), style = info)
                        RefButton(t("Add a colour picture", "রঙিন ছবি যোগ করুন"), { pickColour = true; picker.launch(arrayOf("image/*", "image/svg+xml")) }, filled = false)
                        RefButton(t("Add a black and white picture", "সাদা-কালো ছবি যোগ করুন"), { pickColour = false; picker.launch(arrayOf("image/*", "image/svg+xml")) }, filled = false)
                        if (style.logoBits.isNotEmpty()) RefButton(t("Remove the picture", "ছবি সরান"), { put(style.copy(logoBits = "")) }, filled = false)
                        RefButton(t("Back to the default design", "ডিফল্ট ডিজাইনে ফিরুন"), { put(QrStyle()); linkWH = true; linkCorners = true }, filled = false)
                    }
                }
                Row(Modifier.fillMaxWidth().wheelArea(sideways = true).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(ExportFormat.PNG, ExportFormat.JPG, ExportFormat.SVG, ExportFormat.PDF).forEach { f -> RefChip(f.label, format == f) { format = f } }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RefButton(t("Save", "সেভ"), {
                        if (ExportKit.saveToDownloads(context, title, format, ExportKit.bytes(format, scene, "", input))) {
                            ExportStore.record(context, title, format.label, t("Saved in Downloads/OneMate", "Downloads/OneMate-এ রাখা"), scene, "", input)
                            Toast.makeText(context, t("Saved in Downloads/OneMate", "Downloads/OneMate-এ রাখা হয়েছে"), Toast.LENGTH_SHORT).show()
                        }
                    }, modifier = Modifier.weight(1f))
                    RefButton(t("Share", "শেয়ার"), {
                        ExportKit.share(context, title, format, ExportKit.bytes(format, scene, "", input))
                        ExportStore.record(context, title, format.label, t("Shared", "শেয়ার করা"), scene, "", input)
                    }, modifier = Modifier.weight(1f), filled = false)
                    RefButton(t("Copy", "কপি"), {
                        if (ExportKit.copyPicture(context, title, scene)) ExportKit.saidCopied(context)
                    }, modifier = Modifier.weight(1f), filled = false)
                }
            }
        }
    }
}

private fun QrStampSize(): Double = com.lantechbd.onemate.engine.StampOptions.fontSize(UiSettings.stamp)
