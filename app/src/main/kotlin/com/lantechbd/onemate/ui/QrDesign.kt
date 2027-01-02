package com.lantechbd.onemate.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.CodeStore
import com.lantechbd.onemate.engine.QrArt
import com.lantechbd.onemate.engine.QrCode
import com.lantechbd.onemate.engine.QrLook
import java.time.LocalDate

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples N4 to N7): the design of a code: shapes, colours, frame and words, size and corners.
// ---------------------------------------------------------------------------------------------

private fun c(v: Long): Int = v.toInt()
/** The eight colours of the page; their names are in [inkName]. */
internal val QR_INKS: List<Int> = listOf(c(0xFF22252B), c(0xFF2F6FDB), c(0xFF7C4DDB), c(0xFFB3195A), c(0xFFD93025), c(0xFFD9480F), c(0xFF0B7A53), c(0xFF0E8F9F))
private val GROUNDS: List<Int> = listOf(-1, c(0xFFFFF6E5), c(0xFFE3F2FD), c(0xFFE8F5E9), c(0xFFFCE4EC), c(0xFFEDE7F6), 0)

internal fun inkName(v: Int): String = when (v) {
    c(0xFF22252B) -> t("Black", "কালো"); c(0xFF2F6FDB) -> t("Blue", "নীল"); c(0xFF7C4DDB) -> t("Violet", "বেগুনি"); c(0xFFB3195A) -> t("Maroon", "মেরুন"); c(0xFFD93025) -> t("Red", "লাল"); c(0xFFD9480F) -> t("Orange", "কমলা"); c(0xFF0B7A53) -> t("Green", "সবুজ"); c(0xFF0E8F9F) -> t("Teal", "ফিরোজা")
    c(0xFF22306B), c(0xFF1B2A57) -> t("Dark blue", "গাঢ় নীল"); c(0xFF5B2BB5) -> t("Violet", "বেগুনি"); -1 -> t("White", "সাদা"); 0 -> t("See-through", "স্বচ্ছ"); c(0xFFFFF6E5) -> t("Cream", "ক্রিম"); c(0xFFE3F2FD) -> t("Light blue", "হালকা নীল"); c(0xFFE8F5E9) -> t("Light green", "হালকা সবুজ"); c(0xFFFCE4EC) -> t("Light pink", "হালকা গোলাপি"); c(0xFFEDE7F6) -> t("Light violet", "হালকা বেগুনি")
    else -> t("Own colour", "নিজের রং")
}

private val DOT_NAMES: List<String> get() = listOf(t("Square", "চৌকো"), t("Joined", "জোড়া গোল"), t("Round", "গোল"), t("Soft", "নরম কোণ"), t("Diamond", "হীরা"), t("Rows", "আড়াআড়ি"), t("Columns", "লম্বালম্বি"), t("Star", "তারা"))
private val EYE_NAMES: List<String> get() = listOf(t("Square", "চৌকো"), t("Soft", "নরম কোণ"), t("Round", "গোল"), t("Leaf", "পাতা"))

/** A closed box that opens a sheet with its own content. */
@Composable
internal fun SheetDrop(name: String, value: String, icon: List<String>?, modifier: Modifier = Modifier, inner: Boolean = false, width: Dp? = null, pad: Int = 6, content: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        KDropBox(name, value, icon, Modifier.fillMaxWidth(), open, inner) { open = true }
        KSheet(open, { open = false }, width, pad) { content { open = false } }
    }
}

/** A box that looks like a list but opens a page. */
@Composable
private fun PageDrop(name: String, value: String, icon: List<String>, modifier: Modifier, onClick: () -> Unit) { KDropBox(name, value, icon, modifier, onClick = onClick) }

private fun frameName(f: Int): String = when (f) { 0 -> t("None", "নেই"); 1 -> t("Coloured card", "রঙিন কার্ড"); 2 -> t("Thin line", "চিকন দাগ"); 3 -> t("Label", "লেবেল"); else -> t("Speech bubble", "কথার বুদ্বুদ") }

/** The name of what stands in the middle. */
private fun markName(kind: Int, look: QrLook): String = when (look.mark) {
    0 -> t("None", "নেই")
    2 -> t("Letters", "অক্ষর")
    3 -> t("Picture", "ছবি")
    else -> if (kind == com.lantechbd.onemate.engine.QrMake.WEB) t("Link sign", "লিংক চিহ্ন") else t(codeWord(kind).en + " sign", codeWord(kind).bn + " চিহ্ন")
}

/** The list for the middle of the code; a picture comes from the files of the phone. */
@Composable
private fun MarkDrop(kind: Int, modifier: Modifier) {
    val context = LocalContext.current
    val look = CodeStore.look
    var colour by remember { mutableStateOf(true) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val bits = if (colour) QrPicture.toColour(context, uri) else QrPicture.toMask(context, uri)
            if (bits == null) islamToast(context, t("The picture could not be read.", "ছবিটি পড়া যায়নি।")) else CodeStore.design(context, CodeStore.look.copy(mark = 3, picture = bits))
        }
    }
    val sign = codeWord(kind)
    KDrop(
        t("Picture in the middle", "মাঝের ছবি"),
        listOf(
            Opt(t("None", "নেই"), t("Only the code", "শুধু কোড"), Ki.close), Opt(markName(kind, look.copy(mark = 1)), t("Changes with the kind", "ধরনের সাথে নিজে বদলায়"), sign.sign), Opt(t("Letters", "অক্ষর"), t("1 to 4 letters", "১ থেকে ৪টি"), Qi.font),
            Opt(t("Colour picture", "রঙিন ছবি"), t("Your logo: PNG, JPG or SVG", "নিজের লোগো: PNG, JPG বা SVG"), Ki.photo), Opt(t("Black and white picture", "সাদা-কালো ছবি"), t("For simple logos", "সহজ লোগোর জন্য"), Ki.photo),
        ),
        look.mark, modifier, Ki.photo, value = markName(kind, look),
    ) { i ->
        if (i < 3) CodeStore.design(context, look.copy(mark = i, letters = if (i == 2 && look.letters.isBlank()) "" else look.letters))
        else { colour = i == 3; try { pick.launch(arrayOf("image/*", "image/svg+xml")) } catch (ex: Exception) { islamToast(context, t("The gallery could not be opened.", "গ্যালারি খোলা যায়নি।")) } }
    }
}

// ---- design (N4) ----

@Composable
internal fun ColumnScope.DesignTab(shown: Shown, onPage: (String) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val look = CodeStore.look
    fun put(l: QrLook) = CodeStore.design(context, l)
    if (shown.bars) {
        KCard(h = 15.0, v = 15.0, centre = true) { shown.full?.let { ArtView(it, Modifier.size(width = 236.dp, height = (236 * it.h / it.w).dp).faint(shown.demo)) } }
        KNote(t("Bars stay black on white, so every shop scanner can read them. Shapes and colours are for QR codes.", "বারকোড সাদার ওপর কালোই থাকে, তাহলে সব দোকানের স্ক্যানার পড়তে পারে। আকার আর রং QR কোডের জন্য।"), Ki.shield, Kc.blue, gap = 12.0)
        SaveRow(shown)
        return
    }
    KCard(h = 15.0, v = 15.0, centre = true) {
        shown.bare?.let { ArtView(it, Modifier.size(142.dp).faint(shown.demo)) }
        Box(Modifier.padding(top = 12.dp)) { if (shown.demo) DemoTag() else TestTag(shown) }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        val wide = maxWidth
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            SheetDrop(t("Shape of dots", "বিন্দুর আকার"), DOT_NAMES[look.dot], Qi.dots, Modifier.weight(1f), width = wide, pad = 12) { close ->
                val bit = remember { QrCode.encode("https://lantechbd.com", 2)!! }
                ShapeGrid(DOT_NAMES, look.dot, { close(); put(look.copy(dot = it)) }) { i, on ->
                    if (i == 7) Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) { SvgIcon(Ki.star, 26.dp, if (on) Kc.blue else Kc.amber, 1.8f) }
                    else ArtView(remember(on) { QrArt.piece(bit, i, if (on) c(0xFF2F6FDB) else c(0xFF3A3E46)) }, Modifier.size(42.dp).clipToBounds())
                }
            }
            SheetDrop(t("Corner eyes", "কোণের চোখ"), EYE_NAMES[look.eye], Qi.eyes, Modifier.weight(1f), width = wide, pad = 12) { close ->
                ShapeGrid(EYE_NAMES, look.eye, { close(); put(look.copy(eye = it)) }) { i, on -> ArtView(remember(on) { QrArt.eye(i, if (on) c(0xFF2F6FDB) else c(0xFF3A3E46)) }, Modifier.size(42.dp)) }
            }
        }
    }
    KTwo(a = { PageDrop(t("Colour", "রং"), if (look.ink2 == 0 || look.ink2 == look.ink) inkName(look.ink) else if (inkName(look.ink) == inkName(0xFF123456.toInt()) || inkName(look.ink2) == inkName(0xFF123456.toInt())) inkName(0xFF123456.toInt()) else inkName(look.ink) + "-" + inkName(look.ink2).let { n -> if (bn) n else n.lowercase() }, Qi.drop, it) { onPage("colour") } },
        b = { MarkDrop(shown.kind, it) })
    KTwo(a = { PageDrop(t("Frame and words", "ফ্রেম ও লেখা"), if (look.frame == 0) (if (look.board == 1) t("White board", "সাদা বোর্ড") else if (look.board == 2) t("Black board", "কালো বোর্ড") else t("None", "নেই")) else look.words.ifEmpty { frameWords(shown.kind) }.ifBlank { frameName(look.frame) }, Qi.frame, it) { onPage("frame") } },
        b = { PageDrop(t("Size and corners", "মাপ ও কোণ"), sizeWord(look, bn), Qi.ruler, it) { onPage("size") } })
    val parts = listOf(7, 15, 25, 30)
    KTwo(
        a = { m ->
            KDrop(
                t("Reads when damaged", "নষ্ট হলেও পড়া"), listOf(Opt(t("By itself", "নিজে ঠিক করবে"), t("Best for most codes", "বেশির ভাগ কাজে এটাই ভালো"), Ki.shield)) + parts.mapIndexed { i, p -> Opt(if (bn) "${dg(p, true)}% পর্যন্ত" else "Up to $p%", listOf(t("L, largest dots", "L, বিন্দু সবচেয়ে বড়"), t("M, for screens", "M, পর্দায় দেখাতে"), t("Q, for paper", "Q, কাগজে ছাপাতে"), t("H, with a picture in the middle", "H, মাঝে ছবি থাকলে"))[i], Ki.shield) },
                look.level + 1, m, Ki.shield, value = (if (bn) "${dg(parts[shown.look.safeLevel.coerceIn(0, 3)], true)}% পর্যন্ত" else "Up to ${parts[shown.look.safeLevel.coerceIn(0, 3)]}%"),
            ) { put(look.copy(level = it - 1)) }
        },
        b = { KBtn(t("First design", "শুরুর ডিজাইন"), it, Ki.history, white = true, height = 58, size = 14.0) { put(QrLook(format = look.format)) } },
    )
}

/** Pictures with names, four in a row. */
@Composable
private fun ShapeGrid(names: List<String>, at: Int, onPick: (Int) -> Unit, picture: @Composable (Int, Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        names.indices.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                row.forEach { i ->
                    val on = i == at
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).clickable { onPick(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(if (on) Kc.blueBg else Kc.pale).padding(vertical = 10.dp), contentAlignment = Alignment.Center) { picture(i, on) }
                        Gap(5.0)
                        Tx(names[i], 12.0, if (on) 600 else 500, if (on) Kc.blue else Kc.ink, line = 17.0, lines = 1, align = TextAlign.Center)
                    }
                }
            }
        }
    }
}

/** The code alone on a card, over each page of the design. */
@Composable
private fun BarePreview(shown: Shown, side: Int = 146) { KCard(h = 14.0, v = 14.0, centre = true) { shown.bare?.let { ArtView(it, Modifier.size(side.dp).faint(shown.demo)) } } }

// ---- colours (N5) ----

@Composable
internal fun ColourPage(shown: Shown, onBack: () -> Unit) {
    val context = LocalContext.current
    val look = CodeStore.look
    fun put(l: QrLook) = CodeStore.design(context, l)
    // Which colour the own colour is for: 1 first, 2 second, 3 eyes, 4 ground
    var own by remember { mutableStateOf(0) }
    val two = look.ink2 != 0
    KPage(t("Colour", "রং"), onBack) {
        Gap(6.0)
        BarePreview(shown)
        KTwo(
            a = { m -> KDrop(t("Kind of colour", "রঙের ধরন"), listOf(Opt(t("One colour", "এক রং"), t("Easiest to print", "ছাপানো সবচেয়ে সহজ"), Qi.drop), Opt(t("Two colours", "দুই রং"), t("One flows into the other", "একটা থেকে আরেকটায় মেশে"), Qi.drop)), if (two) 1 else 0, m, Qi.drop) { put(look.copy(ink2 = if (it == 0) 0 else if (two) look.ink2 else QR_INKS[(QR_INKS.indexOf(look.ink) + 1).coerceIn(1, 7)])) } },
            b = { m ->
                KDrop(t("Direction", "কোন দিকে"), listOf(Opt(t("Slanting", "কোনাকুনি"), icon = Qi.slant), Opt(t("Sideways", "ডানে-বাঁয়ে"), icon = listOf("M4 12h16M14 6l6 6-6 6")), Opt(t("Downwards", "ওপর-নিচে"), icon = listOf("M12 4v16M6 14l6 6 6-6")), Opt(t("Slanting the other way", "উল্টো কোনাকুনি"), icon = listOf("M6 6l12 12M10 18h8v-8"))), look.way, if (two) m else m.faint(true), Qi.slant) { if (two) put(look.copy(way = it)) }
            },
        )
        KCard(h = 14.0, v = 13.0) {
            Tx(if (two) t("First colour", "প্রথম রং") else t("Colour", "রং"), 13.5, 600)
            Gap(10.0)
            Inks(look.ink, { put(look.copy(ink = it)) }) { own = 1 }
            if (two) {
                Gap(14.0)
                Tx(t("Second colour", "দ্বিতীয় রং"), 13.5, 600)
                Gap(10.0)
                Inks(look.ink2, { put(look.copy(ink2 = it)) }) { own = 2 }
            }
        }
        KTwo(
            a = { m ->
                val list = listOf(0, c(0xFF22306B)) + QR_INKS
                SheetDrop(t("Colour of the eyes", "চোখের রং"), if (look.eyeInk == 0) t("As the dots", "বিন্দুর মতো") else inkName(look.eyeInk), Qi.eyes, m, width = 230.dp) { close ->
                    list.forEach { v -> InkLine(if (v == 0) t("As the dots", "বিন্দুর মতো") else inkName(v), if (v == 0) look.ink else v, look.eyeInk == v) { close(); put(look.copy(eyeInk = v)) } }
                    InkLine(t("Own colour", "নিজের রং"), null, look.eyeInk !in list) { close(); own = 3 }
                }
            },
            b = { m ->
                SheetDrop(t("Ground", "পেছনের রং"), inkName(look.back), Qi.frame, m, width = 230.dp) { close ->
                    GROUNDS.forEach { v -> InkLine(inkName(v), v, look.back == v) { close(); put(look.copy(back = v)) } }
                    InkLine(t("Own colour", "নিজের রং"), null, look.back !in GROUNDS) { close(); own = 4 }
                }
            },
        )
        val ease = QrArt.ease(look).toFloat()
        KCard(h = 15.0, v = 13.0) {
            Row(Modifier.fillMaxWidth()) {
                Tx(t("How easily a camera reads it", "ক্যামেরায় পড়া"), 14.0, 600, modifier = Modifier.weight(1f), lines = 1)
                Tx(if (ease > 0.62f) t("Easy", "সহজ") else if (ease > 0.36f) t("Medium", "মাঝারি") else t("Hard", "কঠিন"), 14.0, 600, if (ease > 0.62f) Kc.green else if (ease > 0.36f) Kc.amber else Kc.red, lines = 1)
            }
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp).height(18.dp), contentAlignment = Alignment.CenterStart) {
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Brush.horizontalGradient(0f to Color(0xFFE5584D), 0.45f to Color(0xFFF2B437), 1f to Color(0xFF2FA65A))))
                Box(Modifier.offset(x = ((maxWidth.value * (0.06f + 0.86f * ease)) - 9f).dp).size(18.dp).shadow(3.dp, CircleShape).clip(CircleShape).background(Color.White))
            }
            Tx(t("You are warned here when the colour comes too close to the ground", "রং পেছনের সাথে বেশি মিলে গেলে এখানে সতর্ক করবে"), 12.5, color = Kc.muted, line = 18.0)
        }
    }
    if (own > 0) OwnInk(when (own) { 1 -> look.ink; 2 -> look.ink2; 3 -> if (look.eyeInk == 0) look.ink else look.eyeInk; else -> if (look.back == 0) -1 else look.back }, { own = 0 }) { v ->
        put(when (own) { 1 -> look.copy(ink = v); 2 -> look.copy(ink2 = v); 3 -> look.copy(eyeInk = v); else -> look.copy(back = v) })
    }
}

/** Eight round colours and the rainbow for an own one; the chosen colour has a ring. */
@Composable
internal fun Inks(at: Int, onPick: (Int) -> Unit, onOwn: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        QR_INKS.forEach { v -> InkDot(Color(v), v == at) { onPick(v) } }
        val rainbow = Brush.sweepGradient(listOf(Color(0xFFEE4444), Color(0xFFEEAA44), Color(0xFF44BB66), Color(0xFF44AAEE), Color(0xFF6644DD), Color(0xFFEE4444)))
        val on = at !in QR_INKS
        Box(Modifier.size(29.dp).clip(CircleShape).background(rainbow).clickable(onClick = onOwn), contentAlignment = Alignment.Center) { if (on) Box(Modifier.size(15.dp).clip(CircleShape).background(Color.White).padding(2.dp).clip(CircleShape).background(Color(at))) }
    }
}

@Composable
private fun InkDot(ink: Color, on: Boolean, onClick: () -> Unit) {
    val ring = Kc.blue
    val card = Kc.card
    // The ring lies around the colour and takes no room
    Box(Modifier.size(29.dp).then(if (on) Modifier.drawBehind { drawCircle(ring, 19.5.dp.toPx()); drawCircle(card, 17.dp.toPx()) } else Modifier).clip(CircleShape).background(ink).clickable(onClick = onClick))
}

@Composable
private fun InkLine(name: String, ink: Int?, on: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (on) Kc.blueBg else Color.Transparent).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(Kc.line2).padding(1.dp).clip(CircleShape).then(if (ink == null) Modifier.background(Brush.sweepGradient(listOf(Color(0xFFEE4444), Color(0xFFEEAA44), Color(0xFF44BB66), Color(0xFF44AAEE), Color(0xFF6644DD), Color(0xFFEE4444)))) else Modifier.background(if (ink == 0) Kc.pale else Color(ink))))
        Tx(name, 14.5, if (on) 600 else 500, if (on) Kc.blueInk else Kc.ink, Modifier.weight(1f), line = 20.0, lines = 1)
        if (on) SvgIcon(Ki.tick, 17.dp, Kc.blueInk, 2.4f)
    }
}

/** An own colour by three sliders or by its number. */
@Composable
internal fun OwnInk(start: Int, onClose: () -> Unit, onPick: (Int) -> Unit) {
    val first = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(start, it) } }
    var hue by remember { mutableStateOf(first[0] / 360f) }
    var full by remember { mutableStateOf(first[1]) }
    var light by remember { mutableStateOf(first[2]) }
    val now = android.graphics.Color.HSVToColor(floatArrayOf(hue * 360f, full, light))
    var typed by remember { mutableStateOf("") }
    CalDialog(onClose) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Tx(t("Own colour", "নিজের রং"), 17.0, 600, modifier = Modifier.weight(1f)); Box(Modifier.size(width = 64.dp, height = 34.dp).clip(RoundedCornerShape(11.dp)).background(Color(now))) }
        KSlider(t("Colour", "রং"), "", hue, 0.0) { hue = it; typed = "" }
        KSlider(t("How strong", "গাঢ়ত্ব"), dg(Math.round(full * 100), calBn) + "%", full, 0.0) { full = it; typed = "" }
        KSlider(t("How light", "উজ্জ্বলতা"), dg(Math.round(light * 100), calBn) + "%", light, 0.0) { light = it; typed = "" }
        KField(t("Number of the colour", "রঙের নম্বর"), typed, String.format("#%06X", now and 0xFFFFFF), Modifier.fillMaxWidth(), tag = false) { s ->
            typed = s.trim().take(7)
            typed.removePrefix("#").takeIf { it.length == 6 }?.toIntOrNull(16)?.let { v -> val h = FloatArray(3); android.graphics.Color.colorToHSV(v or c(0xFF000000), h); hue = h[0] / 360f; full = h[1]; light = h[2] }
        }
        KTwo(gap = 0.0, a = { KBtn(t("Cancel", "বাতিল"), it, white = true, height = 44, size = 14.5, onClick = onClose) }, b = { KBtn(t("Done", "ঠিক আছে"), it, height = 44, size = 14.5) { onClose(); onPick(now) } })
    }
}

// ---- frame and words (N6) ----

@Composable
internal fun FramePage(shown: Shown, onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val look = CodeStore.look
    fun put(l: QrLook) = CodeStore.design(context, l)
    KPage(t("Frame and words", "ফ্রেম ও লেখা"), onBack) {
        Gap(6.0)
        KCard(h = 14.0, v = 14.0, centre = true) {
            shown.full?.let { a -> val w = if (look.frame == 0) 150.0 else 164.0; Box(Modifier.then(if (look.frame == 1) Modifier.shadow(9.dp, RoundedCornerShape((24 * w / 196).dp), clip = false) else Modifier).faint(shown.demo)) { ArtView(a, Modifier.size(width = w.dp, height = (w * a.h / a.w).dp)) } }
        }
        val frames = listOf(
            Opt(t("None", "নেই"), t("Only the code", "শুধু কোড"), Ki.close), Opt(t("Coloured card", "রঙিন কার্ড"), t("With words under it", "নিচে লেখাসহ"), Qi.frame), Opt(t("Thin line", "চিকন দাগ"), t("Light and clean", "হালকা, পরিষ্কার"), Qi.frame), Opt(t("Label", "লেবেল"), t("Words on a round label", "গোল লেবেলে লেখা"), Ki.note), Opt(t("Speech bubble", "কথার বুদ্বুদ"), t("Words over the code", "কোডের ওপরে লেখা"), Qi.message),
            Opt(t("White board", "সাদা বোর্ড"), t("White all around it", "চারপাশ সাদা"), Ki.photo, head = t("BOARD", "বোর্ড")), Opt(t("Black board", "কালো বোর্ড"), t("Black all around it", "চারপাশ কালো"), Ki.photo),
        )
        KTwo(a = { m -> KDrop(t("Frame", "ফ্রেম"), frames, if (look.frame == 0 && look.board > 0) 4 + look.board else look.frame, m, Qi.frame) { put(if (it < 5) look.copy(frame = it, board = 0) else look.copy(frame = 0, board = it - 4)) } }, b = { MarkDrop(shown.kind, it) })
        if (look.frame > 0) KCard(h = 14.0, v = 0.0) {
            Gap(13.0)
            // Nothing typed yet: the usual words; a single blank means that the user took them away
            KField(t("Words of the frame", "ফ্রেমের লেখা"), if (look.words.isEmpty()) frameWords(shown.kind) else look.words.trimStart(), frameWords(shown.kind), Modifier.fillMaxWidth().padding(bottom = 9.dp), right = { KIcon(listOf("M7 7l10 10M17 7L7 17"), Kc.muted, 17, 30, 2.1f) { put(look.copy(words = " ")) } }) { put(look.copy(words = it.take(40).ifEmpty { " " })) }
            KTwo(
                a = { m -> KDrop(t("Font", "ফন্ট"), listOf(Opt(t("App font", "অ্যাপের ফন্ট")), Opt(t("With serifs", "বইয়ের মতো")), Opt(t("Typewriter", "টাইপরাইটার")), Opt(t("By hand", "হাতের লেখা"))), look.font, m, Qi.font, inner = true) { put(look.copy(font = it)) } },
                b = { m -> KDrop(t("Place of the words", "লেখার জায়গা"), listOf(Opt(t("Below", "নিচে"), icon = Ki.down), Opt(t("Above", "ওপরে"), icon = Ki.up)), if (look.top) 1 else 0, m, Ki.text, inner = true) { put(look.copy(top = it == 1)) } },
            )
            KSlider(t("Size of the words", "লেখার মাপ"), if (look.textSize < 34) t("Small", "ছোট") else if (look.textSize < 67) t("Medium", "মাঝারি") else t("Large", "বড়"), look.textSize / 100f, 4.0) { put(look.copy(textSize = Math.round(it * 100))) }
            Gap(5.0)
        }
        if (look.mark > 0) KCard(h = 14.0, v = 0.0) {
            Gap(13.0)
            if (look.mark == 2) KField(t("Letters in the middle, 1 to 4", "মাঝের অক্ষর, ১ থেকে ৪টি"), look.letters, "LT", Modifier.fillMaxWidth().padding(bottom = 9.dp)) { put(look.copy(letters = it.trim().take(4))) }
            KSlider(t("Size of the picture in the middle", "মাঝের ছবির মাপ"), dg(look.markSize, bn) + "%", (look.markSize - 12) / 18f, 4.0) { put(look.copy(markSize = 12 + Math.round(it * 18))) }
            Gap(5.0)
        }
        KCard(h = 15.0, v = 3.0) {
            KSwitchRow(t("Date below", "নিচে তারিখ"), CalText.dateOnly(LocalDate.now(), bn), look.date, line = false) { put(look.copy(date = it)) }
            KSwitchRow(t("Address below", "নিচে ঠিকানা লেখা"), shown.title, look.address) { put(look.copy(address = it)) }
        }
    }
}

// ---- size and corners (N7) ----

/** The dots of one unit at 300 to the inch, and so on: how many tenths of a millimetre one unit is. */
private fun unitOf(unit: Int): Double = when (unit) { 0 -> 254.0 / 300.0; 1 -> 10.0; 3 -> 254.0; else -> 100.0 }
internal fun lengthWord(v: Double, unit: Int, bn: Boolean): String {
    val n = v / unitOf(unit)
    val s = java.math.BigDecimal(n).setScale(if (unit == 0) 0 else if (unit == 3) 2 else 1, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    return dg(s, bn) + " " + when (unit) { 0 -> "px"; 1 -> if (bn) "মিমি" else "mm"; 3 -> if (bn) "ইঞ্চি" else "in"; else -> if (bn) "সেমি" else "cm" }
}
private fun sizeWord(l: QrLook, bn: Boolean): String = lengthWord(l.wide, l.unit, bn).substringBeforeLast(' ') + " × " + lengthWord(l.tall, l.unit, bn)

@Composable
internal fun SizePage(shown: Shown, onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val look = CodeStore.look
    fun put(l: QrLook) = CodeStore.design(context, l)
    var type by remember { mutableStateOf(0) }
    // -1 all four corners, else one of them
    var which by remember { mutableStateOf(if (look.r2 >= 0 || look.r3 >= 0 || look.r4 >= 0) 0 else -1) }
    KPage(t("Size and corners", "মাপ ও কোণ"), onBack) {
        Gap(6.0)
        KCard(h = 14.0, v = 16.0) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                val art = remember(shown, look) { shown.modules?.let { QrArt.picture(it, shown.look.copy(frame = 0, mark = 0, board = 0, date = false, address = false), emptyList(), "") } }
                if (art != null) {
                    val k = 130.0 / maxOf(art.w, art.h)
                    val r = look.corners().map { (it * k).coerceIn(0.0, 65.0).dp }
                    Box(Modifier.size(130.dp), contentAlignment = Alignment.Center) {
                        ArtView(art, Modifier.then(if (look.corner == 0 && look.back != 0) Modifier.shadow(5.dp, RoundedCornerShape(r[0], r[1], r[2], r[3]), clip = false) else Modifier).size(width = (art.w * k).dp, height = (art.h * k).dp).faint(shown.demo))
                    }
                }
                Column(Modifier.weight(1f)) {
                    Tx(sizeWord(look, bn), fit(sizeWord(look, bn), 20.0, 170.0), 600, line = 28.0, lines = 1)
                    val px = { v: Double -> Math.round(v / 254.0 * look.dpi).toInt() }
                    Tx(if (bn) "${dg(px(look.wide), true)} × ${dg(px(look.tall), true)} পিক্সেল, ${dg(look.dpi, true)} dpi" else "${px(look.wide)} × ${px(look.tall)} pixels, ${look.dpi} dpi", 12.5, color = Kc.muted, line = 19.0)
                    Box(Modifier.padding(top = 9.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Kc.pale).padding(horizontal = 11.dp, vertical = 8.dp)) {
                        // A camera reads a code from about ten times its width
                        val far = minOf(look.wide, look.tall) / 10.0
                        val word = if (far >= 100.0) (if (bn) dg(java.math.BigDecimal(far / 100.0).setScale(1, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString(), true) + " মিটার" else java.math.BigDecimal(far / 100.0).setScale(1, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + " m") else if (bn) dg(Math.round(far).toInt(), true) + " সেমি" else "${Math.round(far)} cm"
                        Mix2(if (bn) "প্রায় " else "Reads from about ", word, if (bn) " দূর থেকে পড়া যাবে" else " away")
                    }
                }
            }
        }
        KTwo(
            a = { m -> KDrop(t("Unit", "একক"), opts(t("Pixels", "পিক্সেল"), t("Millimetres", "মিলিমিটার"), t("Centimetres", "সেন্টিমিটার"), t("Inches", "ইঞ্চি")), look.unit, m, Qi.ruler) { put(look.copy(unit = it)) } },
            b = { m -> KDrop(t("Kind of corners", "কোণের ধরন"), listOf(Opt(t("Round", "গোল"), icon = Qi.corner), Opt(t("Bent inwards", "ভেতরে বাঁকা"), icon = listOf("M5 20v-8a7 7 0 0 0 7-7h8")), Opt(t("Cut", "কাটা"), icon = listOf("M5 20v-8l7-7h8"))), look.corner, m, Qi.corner) { put(look.copy(corner = it)) } },
        )
        KCard(h = 15.0, v = 0.0) {
            Gap(14.0)
            fun part(v: Double) = ((Math.sqrt(v) - Math.sqrt(100.0)) / (Math.sqrt(1500.0) - Math.sqrt(100.0))).toFloat()
            fun back(p: Float): Double { val s = Math.sqrt(100.0) + p * (Math.sqrt(1500.0) - Math.sqrt(100.0)); return Math.round(s * s / 10.0) * 10.0 }
            val square = look.wide == look.tall
            Sized(t("Width", "প্রস্থ"), lengthWord(look.wide, look.unit, bn), part(look.wide), { type = 1 }) { p -> val w = back(p); put(look.copy(wide = w, tall = if (square) w else look.tall)) }
            Sized(t("Height", "উচ্চতা"), lengthWord(look.tall, look.unit, bn), part(look.tall), { type = 1 }) { p -> put(look.copy(tall = back(p))) }
            val most = minOf(look.wide, look.tall) * 0.21
            Sized(t("Empty room around it", "চারপাশের ফাঁকা জায়গা"), lengthWord(look.room, look.unit, bn), (look.room / most).toFloat(), { type = 2 }) { p -> put(look.copy(room = Math.round(p * most / 2.0) * 2.0)) }
            Gap(3.0)
        }
        val corners = listOf(t("All corners", "সব কোণ"), t("Top left", "ওপরে বাঁ"), t("Top right", "ওপরে ডান"), t("Bottom right", "নিচে ডান"), t("Bottom left", "নিচে বাঁ"))
        KTwo(
            a = { m ->
                KDrop(t("Which corner", "কোন কোণ"), corners.map { Opt(it) }, which + 1, m, Qi.eyes) { i ->
                    which = i - 1
                    // All together: the other three follow the first again
                    if (i == 0) put(look.copy(r2 = -1.0, r3 = -1.0, r4 = -1.0)) else if (look.r2 < 0 && look.r3 < 0 && look.r4 < 0) put(look.copy(r2 = look.r1, r3 = look.r1, r4 = look.r1))
                }
            },
            b = { m ->
                val widths = listOf(0.0, 3.0, 6.0, 12.0, 20.0)
                val names = listOf(t("None", "নেই"), t("Thin", "চিকন"), t("Medium", "মাঝারি"), t("Thick", "মোটা"), t("Very thick", "খুব মোটা"))
                SheetDrop(t("Border", "বর্ডার"), names[widths.indices.minByOrNull { Math.abs(widths[it] - look.border) } ?: 0], Qi.frame, m, width = 262.dp) { close ->
                    KOptions(names.mapIndexed { i, n -> Opt(n, if (i == 0) "" else lengthWord(widths[i], 1, bn)) }, widths.indices.minByOrNull { Math.abs(widths[it] - look.border) } ?: 0) { i -> if (i == 0) close(); put(look.copy(border = widths[i])) }
                    if (look.border > 0) { Tx(t("COLOUR OF THE BORDER", "বর্ডারের রং"), 11.5, 600, Kc.muted, Modifier.padding(start = 10.dp, top = 8.dp, bottom = 6.dp)); Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) { QR_INKS.forEach { v -> Box(Modifier.size(24.dp).clip(CircleShape).background(Color(v)).clickable { put(look.copy(borderInk = v)) }, contentAlignment = Alignment.Center) { if (look.borderInk == v) SvgIcon(Ki.tick, 14.dp, Color.White, 3f) } } } }
                }
            },
        )
        KCard(h = 15.0, v = 0.0) {
            Gap(14.0)
            val most = minOf(look.wide, look.tall) / 2
            val now = look.corners()[which.coerceAtLeast(0)]
            fun set(v: Double): QrLook = when (which) { -1, 0 -> look.copy(r1 = v); 1 -> look.copy(r2 = v); 2 -> look.copy(r3 = v); else -> look.copy(r4 = v) }
            Sized(t("Roundness of the corner", "কোণের বক্রতা"), lengthWord(now, look.unit, bn), Math.pow((now / most).coerceIn(0.0, 1.0), 0.6).toFloat(), { type = 3 }) { p -> put(set(Math.round(Math.pow(p.toDouble(), 1 / 0.6) * most / 2.0) * 2.0)) }
            Gap(3.0)
        }
        KTwo(
            a = { m -> KDrop(t("Kind of file", "ফাইলের ধরন"), listOf(Opt("PNG"), Opt("JPG"), Opt("SVG"), Opt("PDF")), look.format, m, Ki.note) { put(look.copy(format = it)) } },
            b = { m -> val d = listOf(150, 300, 600, 1200); KDrop(t("Quality", "মান"), listOf(Opt("${dg(150, bn)} dpi", t("For screens", "পর্দার জন্য")), Opt("${dg(300, bn)} dpi", t("For paper", "কাগজে ছাপাতে")), Opt("${dg(600, bn)} dpi", t("For small stickers", "ছোট স্টিকারে")), Opt("${dg(1200, bn)} dpi", t("For the press", "প্রেসের জন্য"))), d.indexOf(look.dpi).coerceAtLeast(0), m, Ki.photo) { put(look.copy(dpi = d[it])) } },
        )
    }
    if (type == 1) SizeAsk(look, { type = 0 }) { w, h -> put(look.copy(wide = w, tall = h)) }
    if (type == 2) OneAsk(t("Empty room around it", "চারপাশের ফাঁকা জায়গা"), look.room, look.unit, minOf(look.wide, look.tall) * 0.3, { type = 0 }) { put(look.copy(room = it)) }
    if (type == 3) OneAsk(t("Roundness of the corner", "কোণের বক্রতা"), look.corners()[which.coerceAtLeast(0)], look.unit, minOf(look.wide, look.tall) / 2, { type = 0 }) { v -> put(when (which) { -1, 0 -> look.copy(r1 = v); 1 -> look.copy(r2 = v); 2 -> look.copy(r3 = v); else -> look.copy(r4 = v) }) }
}

/** One line whose middle words are heavier. */
@Composable
internal fun Mix2(a: String, strong: String, b: String, size: Double = 12.5, line: Double = 18.0, ink: Color = Kc.ink) {
    androidx.compose.foundation.text.BasicText(
        androidx.compose.ui.text.buildAnnotatedString { append(a); pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)); append(strong); pop(); append(b) }, style = txStyle(size, 400, ink, line),
    )
}

/** A slider whose value can also be typed: a tap on it opens a box. */
@Composable
private fun Sized(name: String, value: String, part: Float, onType: () -> Unit, onPart: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Tx(name, 13.5, 500, modifier = Modifier.weight(1f), lines = 1)
            Tx(value, 13.5, 600, Kc.blue, Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onType), lines = 1)
        }
        KTrack(part, onPart = onPart)
    }
}

private fun plainLength(v: Double, unit: Int): String = lengthWord(v, unit, false).substringBefore(' ')
private fun unitWord(unit: Int): String = lengthWord(0.0, unit, calBn).substringAfter(' ')

/** Width and height typed as numbers; both change together while the switch is on. */
@Composable
private fun SizeAsk(look: QrLook, onClose: () -> Unit, onDone: (Double, Double) -> Unit) {
    var w by remember { mutableStateOf("") }
    var h by remember { mutableStateOf("") }
    var together by remember { mutableStateOf(look.wide == look.tall) }
    fun length(s: String, old: Double) = s.toDoubleOrNull()?.takeIf { it > 0 }?.let { (it * unitOf(look.unit)).coerceIn(100.0, 5000.0) } ?: old
    CalDialog(onClose) {
        Tx(t("Width and height", "প্রস্থ ও উচ্চতা"), 17.0, 600)
        KTwo(gap = 0.0, a = { m -> KField(t("Width", "প্রস্থ"), w, plainLength(look.wide, look.unit), m, KeyboardType.Decimal, unit = unitWord(look.unit), tag = false) { v -> w = v; if (together) h = length(v, look.wide).let { x -> plainLength(if (look.wide == look.tall) x else x * look.tall / look.wide, look.unit) } } },
            b = { m -> KField(t("Height", "উচ্চতা"), h, plainLength(look.tall, look.unit), m, KeyboardType.Decimal, unit = unitWord(look.unit), tag = false) { v -> h = v; if (together) w = length(v, look.tall).let { x -> plainLength(if (look.wide == look.tall) x else x * look.wide / look.tall, look.unit) } } })
        KSwitchRow(t("Change both together", "দুটো একসাথে বদলাবে"), "", together, line = false) { together = it }
        KTwo(gap = 0.0, a = { KBtn(t("Cancel", "বাতিল"), it, white = true, height = 44, size = 14.5, onClick = onClose) }, b = { KBtn(t("Done", "ঠিক আছে"), it, height = 44, size = 14.5) { onClose(); onDone(length(w, look.wide), length(h, look.tall)) } })
    }
}

@Composable
private fun OneAsk(title: String, now: Double, unit: Int, most: Double, onClose: () -> Unit, onDone: (Double) -> Unit) {
    var v by remember { mutableStateOf("") }
    CalDialog(onClose) {
        Tx(title, 17.0, 600)
        KField(title, v, plainLength(now, unit), Modifier.fillMaxWidth(), KeyboardType.Decimal, unit = unitWord(unit), tag = false) { v = it }
        KTwo(gap = 0.0, a = { KBtn(t("Cancel", "বাতিল"), it, white = true, height = 44, size = 14.5, onClick = onClose) }, b = { KBtn(t("Done", "ঠিক আছে"), it, height = 44, size = 14.5) { onClose(); v.toDoubleOrNull()?.let { x -> onDone((x * unitOf(unit)).coerceIn(0.0, most)) } } })
    }
}

// ---- ready and own designs ----

@Composable
internal fun ReadyPage(shown: Shown, onBack: () -> Unit) {
    val context = LocalContext.current
    var bin by remember { mutableStateOf(0L) }
    KPage(t("Ready designs", "তৈরি ডিজাইন"), onBack) {
        Gap(6.0)
        val m = shown.modules
        if (m != null) {
            @Composable
            fun tile(l: QrLook, name: String, modifier: Modifier, onBin: (() -> Unit)? = null) {
                val art = remember(shown, l) { QrArt.plain(m, l.copy(mark = if (shown.look.mark == 0) 0 else l.mark), codeWord(shown.kind).sign) }
                val on = sameDesign(l, CodeStore.look)
                Column(modifier.then(if (on) Modifier.clip(RoundedCornerShape(18.dp)).background(Kc.blueBg) else Modifier.kBox(18)).clickable { CodeStore.design(context, if (onBin == null) l.over(CodeStore.look) else l); onBack() }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White).padding(7.dp)) { ArtView(art, Modifier.fillMaxWidth().aspectRatio(1f).faint(shown.demo)) }
                    if (onBin != null) Row(Modifier.fillMaxWidth().padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically) { Tx(name, 12.5, 600, modifier = Modifier.weight(1f), lines = 1); KIcon(Ki.bin, Kc.red, 15, 24) { onBin() } }
                }
            }
            if (CodeStore.looks.isNotEmpty()) {
                KHead(t("MY DESIGNS", "আমার ডিজাইন"))
                KGrid(CodeStore.looks.size, 3) { i, cell -> val o = CodeStore.looks[i]; tile(o.look, o.name, cell) { bin = o.id } }
                KHead(t("READY DESIGNS", "তৈরি ডিজাইন"))
            }
            KGrid(QrLook.READY.size, 3) { i, cell -> tile(QrLook.READY[i], "", cell) }
        }
    }
    if (bin != 0L) KAsk(t("Delete this design?", "এই ডিজাইন মুছবেন?"), t("Codes that were made with it stay as they are.", "এটা দিয়ে বানানো কোডগুলো যেমন আছে থাকবে।"), t("Delete", "মুছুন"), true, { bin = 0L }) {
        val old = CodeStore.looks.firstOrNull { it.id == bin }
        CodeStore.removeLook(context, bin)
        if (old != null) Undo.say(t("The design was deleted", "ডিজাইন মুছে গেছে")) { CodeStore.bring(context, old) }
    }
}
