package com.lantechbd.onemate.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.Offline
import com.lantechbd.onemate.engine.Book
import com.lantechbd.onemate.engine.BookList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------------------------
// v0.1.457: covers, buttons and the small download sign of the pages for books and for reading without the internet.
// ---------------------------------------------------------------------------------------------

internal object BookIcons {
    val load = listOf("M12 4v11", "M7 11l5 5 5-5", "M5 20h14")
    val page = listOf("M6 4h12v16H6z", "M9 8h6M9 12h6M9 16h4")
    val all = listOf("M4 4h6.500v6.500H4z", "M13.500 4H20v6.500h-6.500z", "M4 13.500h6.500V20H4z", "M13.500 13.500H20V20h-6.500z")
    val number = listOf("M9 4L7 20M17 4l-2 16M4.500 9h16M3.500 15h16")
    val light = listOf("M12 8a4 4 0 1 0 .01 0", "M12 3v2M12 19v2M3 12h2M19 12h2M5.600 5.600l1.500 1.500M16.900 16.900l1.500 1.500M18.400 5.600l-1.500 1.500M7.100 16.900l-1.500 1.500")
    val side = listOf("M3.500 7h17v10h-17z", "M17.500 11v2")
    val stand = listOf("M7 3.500h10v17H7z", "M11 17.500h2")
    val pen = listOf("M5 19l1-4L16.500 4.500l3 3L9 18z", "M14.500 6.500l3 3")
    val paper = listOf("M5 4h11l3 3v13H5z", "M8.500 9h6M8.500 12.500h7M8.500 16h4")
    val close = listOf("M7 7l10 10M17 7L7 17")
    private val coin = listOf("M12 4a8 8 0 1 0 .01 0", "M12 8.200a3.800 3.800 0 1 0 .01 0")
    private val tale = listOf("M5 5h14v11h-8l-4 3.500V16H5z", "M8.500 9h7M8.500 12h5")

    /** The sign on a drawn cover; each subject has its own (v0.1.458). */
    fun sign(name: String): List<String> = when (name) {
        "books" -> IslamIcons.books; "tale" -> tale; "moon" -> IslamIcons.moon; "coin" -> coin; "kaaba" -> IslamIcons.kaaba; "speech" -> IslamIcons.speech
        "star" -> IslamIcons.star; "mosque" -> IslamIcons.mosque; "hand" -> IslamIcons.hand; "heart" -> IslamIcons.heart; "people" -> Ki.people; "leaf" -> IslamIcons.leaf
        "question" -> IslamIcons.question; "letters" -> IslamIcons.letters
        else -> IslamIcons.book
    }
}

/**
 * v0.1.458: how many parts of a long page are built already. The page opens with the [first] ones and gets [step] more with every frame, so that an
 * older phone shows it at once. Coming back to the page all of them are there, so the place the user scrolled to is kept.
 */
@Composable
internal fun grown(all: Int, first: Int, step: Int): Int {
    var n by rememberSaveable { mutableIntStateOf(first) }
    LaunchedEffect(all) { while (n < all) { withFrameNanos { }; n += step } }
    return n
}

/** The covers that were read from the app, kept while it runs. */
private object CoverStore {
    private val kept = HashMap<String, Bitmap?>()
    fun ready(id: String): Bitmap? = kept[id]
    suspend fun get(context: Context, id: String): Bitmap? = kept[id] ?: withContext(Dispatchers.IO) {
        try { context.assets.open("books/$id.jpg").use { BitmapFactory.decodeStream(it) } } catch (ex: java.io.IOException) { null }
    }.also { kept[id] = it }
}

private val SPINE = arrayOf(0f to Color(0x4D000000), 0.03f to Color(0x38FFFFFF), 0.06f to Color(0x29000000), 0.1f to Color(0x00000000), 1f to Color(0x14000000))

/** A book as it stands on the shelf: its cover with the back at the left and the pages showing at the right and the foot. */
@Composable
internal fun BookCover(b: Book, width: Dp, modifier: Modifier = Modifier) {
    if (b.chart) { ChartCover(b, width, modifier); return }
    val context = LocalContext.current
    val height = width * 1.46f
    val edge = if (width.value > 60f) 3.dp else 1.5.dp
    val round = if (width.value > 60f) 7.dp else 4.dp
    val shape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = round, bottomEnd = round)
    Box(modifier.size(width = width + edge, height = height + edge)) {
        // The edges of the pages
        Canvas(Modifier.offset(x = edge, y = edge).size(width, height).shadow(if (width.value > 60f) 7.dp else 4.dp, shape, clip = false, ambientColor = Color(0x80282314), spotColor = Color(0x80282314)).clip(shape)) {
            drawRect(Color(0xFFFBF6E9))
            var x = 1.dp.toPx()
            while (x < size.width) { drawRect(Color(0xFFE4DAC2), Offset(x, 0f), Size(1.dp.toPx(), size.height)); x += 2.dp.toPx() }
        }
        Box(Modifier.size(width, height).clip(shape)) {
            if (b.cover) {
                var picture by remember(b.id) { mutableStateOf(CoverStore.ready(b.id)) }
                LaunchedEffect(b.id) { if (picture == null) picture = CoverStore.get(context, b.id) }
                val p = picture
                if (p != null) Image(p.asImageBitmap(), contentDescription = b.bn, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else Box(Modifier.fillMaxSize().background(Color(0xFFE6EAF0)))
            } else DrawnCover(b, width)
            Canvas(Modifier.fillMaxSize()) { drawRect(Brush.horizontalGradient(*SPINE)) }
        }
    }
}

private fun DrawScope.star(x: Float, y: Float, r: Float, ink: Color) {
    for (turn in listOf(0f, 45f)) withTransform({ rotate(turn, Offset(x, y)) }) { drawRect(ink, Offset(x - r, y - r), Size(r * 2, r * 2)) }
}

private val GOLD = Color(0xFFF0CF86)

/** The faint pattern of eight-pointed stars behind a drawn cover, 100 wide: the squares that stand straight and those on their corner. One path each, as many covers are on a page. */
private val STARS: List<Path> by lazy {
    fun all(one: (Float, Float) -> String): Path {
        val s = StringBuilder()
        for (row in 0..7) for (col in 0..5) s.append(one(col * 20f + if (row % 2 == 0) 0f else 10f, row * 20f))
        return PathParser().parsePathString(s.toString()).toPath()
    }
    val r = 6.2f
    val d = 8.768f
    listOf(all { x, y -> "M${x - r} ${y - r}h${2 * r}v${2 * r}h${-2 * r}z" }, all { x, y -> "M$x ${y - d}L${x + d} ${y}L$x ${y + d}L${x - d} ${y}z" })
}

private val ARCH: Path by lazy { PathParser().parsePathString("M14 146V46C14 24 38 16 51 5 64 16 88 24 88 46V146z").toPath() }
private val GEM: Path by lazy { PathParser().parsePathString("M51 96.400l2.600 2.600-2.600 2.600-2.600-2.600z").toPath() }
private val LAST_NUMBER = Regex(" ([০-৯0-9]+)$")
private val LAST_HYPHEN = Regex(" (?=[^ ]+-[^ ]+$)")

/** A cover drawn by the app, for a book whose own cover is not there yet. */
@Composable
private fun DrawnCover(b: Book, width: Dp) {
    val u = width.value / 100f
    val sign = remember(b.sign) { BookIcons.sign(b.sign).map { PathParser().parsePathString(it).toPath() } }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.linearGradient(listOf(Color(b.top), Color(b.foot)), Offset.Zero, Offset(size.width, size.height)))
            val k = size.width / 100f
            withTransform({ scale(k, k, Offset.Zero) }) {
                STARS.forEach { drawPath(it, Color(0x0DFFFFFF)) }
                drawPath(ARCH, Color(0x16FFFFFF))
                star(51f, 33f, 13.5f, GOLD.copy(alpha = 0.2f))
                star(51f, 33f, 10.2f, Color(b.foot).copy(alpha = 0.85f))
                withTransform({ translate(41.5f, 23.5f); scale(0.79f, 0.79f, Offset.Zero) }) { sign.forEach { drawPath(it, GOLD, style = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
                drawLine(GOLD, Offset(32f, 99f), Offset(46f, 99f), 0.8f)
                drawLine(GOLD, Offset(56f, 99f), Offset(70f, 99f), 0.8f)
                drawPath(GEM, GOLD)
            }
        }
        // On a very small cover the letters could not be read, so they are left out
        if (width.value >= 60f) {
            Box(Modifier.fillMaxWidth().padding(start = (9 * u).dp, end = (7 * u).dp, top = (55 * u).dp).height((40 * u).dp), contentAlignment = Alignment.Center) {
                // v0.1.458: the short name, as long titles do not fit on two lines
                // A number stays beside the word before it, and a word with a hyphen is not torn in two
                val name = b.shortBn.substringBefore(" (").replace(LAST_NUMBER, "\u00A0$1").replace(LAST_HYPHEN, "\n")
                Tx(name, (if (name.length > 16) 12.0 else 13.5) * u, 600, Color(0xFFFFF7E3), line = 18.0 * u, align = TextAlign.Center)
            }
            Column(Modifier.fillMaxWidth().padding(start = (8 * u).dp, end = (6 * u).dp, top = (106 * u).dp), horizontalAlignment = Alignment.CenterHorizontally) {
                // A name breaks before its last part, never inside it; a very long one stands in its short form
                val own = if (b.english) b.writerEn else b.writerBn.substringBefore(" (").let { if (it.length > 33) b.writer.shortBn else it }
                Tx(own.let { if (it.length > 18) it.replace(" আল-", "\nআল-").replace(" Al-", "\nAl-") else it }.replace(", ", "\n"), 7.3 * u, 500, Color(0xFFF6E7C4), line = 10.6 * u, align = TextAlign.Center)
                if (b.translator != null && !b.english) Tx("অনুবাদ: " + b.translator.shortBn, 5.9 * u, 500, Color(0xFFF6E7C4).copy(alpha = 0.78f), line = 9.6 * u, align = TextAlign.Center, lines = 1)
            }
        }
    }
}

/** A table of duas: one white page with a coloured head. */
@Composable
private fun ChartCover(b: Book, width: Dp, modifier: Modifier) {
    val ink = Color(b.top)
    val height = width * 1.4f
    val shape = RoundedCornerShape(6.dp)
    val head = remember { PathParser().parsePathString("M0 0h100v20Q50 38 0 20z").toPath() }
    Box(modifier.size(width, height).shadow(5.dp, shape, clip = false, ambientColor = Color(0x661E283C), spotColor = Color(0x661E283C)).clip(shape).background(Color.White)) {
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / 100f
            withTransform({ scale(k, k, Offset.Zero) }) {
                drawPath(head, ink)
                listOf(44f, 74f, 70f, 52f, 40f, 76f, 66f, 58f, 46f, 72f, 68f, 50f).forEachIndexed { i, w -> drawRect(if (i % 4 == 0) ink.copy(alpha = 0.75f) else Color(0xFFC9CED6), Offset(50f - w / 2, 38f + i * 7.6f), Size(w, 2.6f)) }
                drawRect(ink.copy(alpha = 0.9f), Offset(0f, 131f), Size(100f, 9f))
            }
        }
        if (width.value >= 60f) Tx(if (calBn) b.shortBn else b.shortEn, width.value * 0.12, 600, Color.White, Modifier.fillMaxWidth().padding(top = (width.value * 0.045f).dp), line = width.value * 0.17, lines = 1, align = TextAlign.Center)
    }
}

/** The large blue button with an icon; [soft] = the quiet one in light blue. */
@Composable
internal fun DeepBtn(text: String, modifier: Modifier = Modifier, icon: List<String>? = null, soft: Boolean = false, height: Int = 48, size: Double = 16.0, on: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape((height / 2).dp)
    val back = if (soft) Kc.blueBg else if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber
    val ink = if (soft) Kc.blueInk else if (WhiteLook.on) Color.White else GColors.Ink
    Row(
        modifier.height(height.dp).clip(shape).background(if (on) back else back.copy(alpha = 0.45f)).then(if (on) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = (height * 0.38f).dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy((height * 0.19f).dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) SvgIcon(icon, (size + 4).dp, ink, 2.1f)
        Tx(text, size, 600, ink, lines = 1)
    }
}

/** A word over a part of the page with a quiet word at the right. */
@Composable
internal fun PartHead(text: String, right: String = "", top: Double = 4.0) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = top.dp), verticalAlignment = Alignment.CenterVertically) {
        Tx(text, 15.0, 600, modifier = Modifier.weight(1f), line = 21.0, lines = 1)
        if (right.isNotEmpty()) Tx(right, 12.0, 500, Kc.muted, line = 17.0, lines = 1)
    }
}

/** The words to filter a list: only the chosen one has a soft blue ground. [slides] = more words than the screen is wide. */
@Composable
internal fun WordRow(words: List<String>, at: Int, slides: Boolean = false, onPick: (Int) -> Unit) {
    Row(if (slides) Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()) else Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        words.forEachIndexed { i, w ->
            val on = i == at
            Box(Modifier.height(31.dp).clip(RoundedCornerShape(16.dp)).background(if (on) Kc.blueBg else Color.Transparent).clickable { onPick(i) }.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) { Tx(w, 13.0, if (on) 600 else 500, if (on) Kc.blueInk else Kc.soft, lines = 1) }
        }
    }
}

/** v0.1.458 (sample OneMate-Books-11): the parts of a page as words without a box, the open one blue with a bar under it, like "All tools | Mine" on the home page. */
@Composable
internal fun BarWords(words: List<String>, at: Int, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        words.forEachIndexed { i, w ->
            val on = i == at
            Box(Modifier.clip(RoundedCornerShape(10.dp)).clickable { onPick(i) }) {
                Box(Modifier.height(35.dp).padding(start = 11.dp, end = 11.dp, bottom = 2.dp), contentAlignment = Alignment.Center) { Tx(w, 15.0, if (on) 600 else 500, if (on) Kc.blueInk else Kc.soft, line = 21.0, lines = 1) }
                if (on) Box(Modifier.matchParentSize().wrapContentHeight(Alignment.Bottom).padding(horizontal = 9.dp).height(2.5.dp).clip(RoundedCornerShape(2.dp)).background(if (WhiteLook.on) Color(0xFF4D8DF7) else GColors.Amber))
            }
        }
    }
}

/** A white field to look for something; the keyboard of the phone comes after a tap on it, never by itself. */
@Composable
internal fun FindField(query: String, hint: String, onChange: (String) -> Unit) {
    BasicTextField(
        query, { onChange(it.take(40)) }, singleLine = true, textStyle = txStyle(14.5, 500), cursorBrush = SolidColor(Kc.blue), modifier = Modifier.fillMaxWidth().height(46.dp).kBox(23),
        decorationBox = { inner ->
            Row(Modifier.fillMaxSize().padding(start = 15.dp, end = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SvgIcon(Ki.search, 19.dp, Kc.muted, 2f)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { if (query.isEmpty()) Tx(hint, 14.0, 500, Kc.muted, line = 20.0, lines = 1); inner() }
                if (query.isNotEmpty()) KIcon(Ki.close, Kc.muted, 15, 30) { onChange("") }
            }
        },
    )
}

/** Up to three small covers, one behind the other: the sign of a writer. */
@Composable
internal fun BookFan(books: List<Book>) {
    Box(Modifier.size(width = 62.dp, height = 50.dp), contentAlignment = Alignment.CenterStart) {
        BookList.coversFirst(books).take(3).withIndex().reversed().forEach { (i, b) -> BookCover(b, (31 - i * 2).dp, Modifier.padding(start = (i * 13).dp)) }
    }
}

/** A size in the digits of the page: "৮.৪ MB". */
internal fun sizeText(bytes: Long): String = BookList.size(bytes).let { if (calBn) dg(it, true) else it }

/**
 * The small sign at the end of a line: a tick when the thing is on the phone, a ring while it comes, a clock while it waits, else the arrow that
 * fetches it. A tap on the ring or the clock takes it out of the queue.
 */
@Composable
internal fun LoadSign(id: String, box: Int = 34) {
    val context = LocalContext.current
    val has = Offline.has(id)
    val runs = Offline.now == id
    val waits = !runs && id in Offline.queue
    when {
        has -> Box(Modifier.size(box.dp), contentAlignment = Alignment.Center) { SvgIcon(Ki.tick, 20.dp, Kc.green, 2.6f) }
        runs -> Box(Modifier.size(box.dp).clip(CircleShape).clickable { Offline.cancel(context, id) }, contentAlignment = Alignment.Center) { Ring(Offline.part.coerceAtLeast(0.06f), (box * 0.82f).dp) }
        waits -> Box(Modifier.size(box.dp).clip(CircleShape).clickable { Offline.cancel(context, id) }, contentAlignment = Alignment.Center) { SvgIcon(Ki.clock, 19.dp, Kc.muted, 1.9f) }
        else -> Box(Modifier.size(box.dp).clip(CircleShape).background(Kc.blueBg).clickable { Offline.add(context, listOf(id)) }, contentAlignment = Alignment.Center) { SvgIcon(BookIcons.load, 18.dp, Kc.blueInk, 2.1f) }
    }
}

@Composable
internal fun Ring(part: Float, size: Dp) {
    val ground = Kc.blueBg
    val ink = Kc.blue
    Canvas(Modifier.size(size)) {
        val w = 3.4.dp.toPx()
        val box = Size(this.size.width - w, this.size.height - w)
        drawArc(ground, 0f, 360f, false, Offset(w / 2, w / 2), box, style = Stroke(w))
        drawArc(ink, -90f, 360f * part.coerceIn(0f, 1f), false, Offset(w / 2, w / 2), box, style = Stroke(w, cap = StrokeCap.Round))
    }
}

/** A line of a white card: something at the left, two lines of text, something at the right. */
@Composable
internal fun CardRow(title: String, under: String = "", min: Int = 50, onClick: (() -> Unit)? = null, left: @Composable () -> Unit, lines: Int = 1, right: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 15.dp, vertical = 6.dp).then(Modifier.height((min - 4).dp)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        left()
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Tx(title, 14.0, 600, line = if (lines > 1) 19.0 else 20.0, lines = lines)
            if (under.isNotEmpty()) Tx(under, 11.5, 500, Kc.muted, line = 16.0, lines = 1)
        }
        right()
    }
}
