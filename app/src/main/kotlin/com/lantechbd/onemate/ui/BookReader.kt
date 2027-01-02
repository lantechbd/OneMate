package com.lantechbd.onemate.ui

import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.lantechbd.onemate.data.BookStore
import com.lantechbd.onemate.engine.Book
import com.lantechbd.onemate.engine.BookList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

// ---------------------------------------------------------------------------------------------
// v0.1.457 (samples OneMate-Books-5 and 6): a book that is on the phone is read inside the app. Pages are turned with the finger or by a tap at the
// side; two fingers or a double tap enlarge; a tap in the middle hides the controls. The phone sideways shows two pages like an open book.
// ---------------------------------------------------------------------------------------------

/** The pages of a PDF or the one picture of a table, drawn when they are needed. Android draws one page at a time, so the calls stand in a line. */
private class Pages(private val file: File, private val chart: Boolean) {
    private var fd: ParcelFileDescriptor? = null
    private var pdf: PdfRenderer? = null
    private val one = Mutex()
    private val kept = LinkedHashMap<String, Bitmap>()
    private var closed = false

    /** The number of pages, or 0 when the file cannot be read. */
    suspend fun open(): Int = withContext(Dispatchers.IO) { one.withLock {
        if (chart) return@withLock if (file.exists()) 1 else 0
        try {
            val f = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            fd = f
            PdfRenderer(f).also { pdf = it }.pageCount
        } catch (ex: java.io.IOException) { 0 } catch (ex: SecurityException) { 0 }
    } }

    fun ready(page: Int, wide: Int): Bitmap? = synchronized(kept) { kept["$page/$wide"] }

    suspend fun get(page: Int, wide: Int): Bitmap? = ready(page, wide) ?: withContext(Dispatchers.IO) { one.withLock {
        ready(page, wide)?.let { return@withLock it }
        if (closed) return@withLock null
        val made = try { if (chart) picture(wide) else draw(page, wide) } catch (ex: Exception) { null } catch (ex: OutOfMemoryError) { synchronized(kept) { kept.clear() }; null }
        // Large pages take much memory: only the last ones are kept
        if (made != null) synchronized(kept) {
            kept["$page/$wide"] = made
            var room = kept.values.sumOf { it.byteCount.toLong() }
            val it = kept.entries.iterator()
            while (room > ROOM && kept.size > 2 && it.hasNext()) { val e = it.next(); if (e.value !== made) { room -= e.value.byteCount; it.remove() } }
        }
        made
    } }

    private fun draw(page: Int, wide: Int): Bitmap? {
        val p = pdf?.openPage(page) ?: return null
        try {
            val tall = (wide.toFloat() * p.height / p.width).toInt().coerceIn(1, 6000)
            val b = Bitmap.createBitmap(wide, tall, Bitmap.Config.ARGB_8888)
            b.eraseColor(android.graphics.Color.WHITE)
            p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return b
        } finally { p.close() }
    }

    private fun picture(wide: Int): Bitmap? {
        val look = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, look)
        var step = 1
        while (look.outWidth / (step * 2) >= wide) step *= 2
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = step })
    }

    suspend fun close() { withContext(Dispatchers.IO) { one.withLock { closed = true; try { pdf?.close() } catch (ex: Exception) { }; try { fd?.close() } catch (ex: Exception) { }; synchronized(kept) { kept.clear() } } } }

    private companion object { const val ROOM = 70_000_000L }
}

private val DESK = listOf(Color(0xFFE9ECF1), Color(0xFFEFE8DA), Color(0xFF14161A))
private val SHEET = listOf(Color.White, Color(0xFFFFFBF0), Color(0xFF1C1F24))

/** The colours of the paper: white as printed, cream, or light letters on a dark page. */
private fun paperFilter(paper: Int): ColorFilter? = when (paper) {
    1 -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 0.984f, 0f, 0f, 0f, 0f, 0f, 0.94f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
    2 -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(-0.84f, 0f, 0f, 0f, 232f, 0f, -0.84f, 0f, 0f, 234f, 0f, 0f, -0.82f, 0f, 236f, 0f, 0f, 0f, 1f, 0f)))
    else -> null
}

private const val MOST_ZOOM = 5f

/** The free edge around the page. */
private class Room(val start: androidx.compose.ui.unit.Dp, val end: androidx.compose.ui.unit.Dp, val top: androidx.compose.ui.unit.Dp, val bottom: androidx.compose.ui.unit.Dp)

/** How the page lies on the desk: enlarged, moved, and pulled to the side while it is turned. */
private class Hand {
    var zoom by mutableStateOf(1f)
    var x by mutableStateOf(0f)
    var y by mutableStateOf(0f)
    var pull by mutableStateOf(0f)
    fun rest() { zoom = 1f; x = 0f; y = 0f }
    fun grow(by: Float, at: Offset, middle: Offset, w: Float, h: Float) {
        val next = (zoom * by).coerceIn(1f, MOST_ZOOM)
        val k = next / zoom
        x = (x - (at.x - middle.x)) * k + (at.x - middle.x)
        y = (y - (at.y - middle.y)) * k + (at.y - middle.y)
        zoom = next
        hold(w, h)
    }
    fun hold(w: Float, h: Float) {
        val mx = w * (zoom - 1f) / 2
        val my = h * (zoom - 1f) / 2
        x = x.coerceIn(-mx, mx)
        y = y.coerceIn(-my, my)
    }
}

@Composable
internal fun BookReader(b: Book, onClose: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    var side by remember { mutableStateOf(false) }
    DisposableEffect(side) {
        if (side) activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose { if (side) activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
    }
    val paper = BookStore.paper
    KFull(onClose, DESK[paper], if (BookStore.light < 0) null else BookStore.light / 100f) {
        val pages = remember(b.id) { Pages(BookStore.file(context, b), b.chart) }
        var count by remember(b.id) { mutableStateOf(-1) }
        LaunchedEffect(b.id) { count = pages.open(); if (count > 0) BookStore.open(context, b.id, count) }
        val scope = rememberCoroutineScope()
        // The file is closed after the page that is being drawn
        DisposableEffect(b.id) { onDispose { kotlinx.coroutines.CoroutineScope(Dispatchers.Main).launch { pages.close() } } }
        if (count < 0) return@KFull
        if (count == 0) { Broken(b, onClose); return@KFull }
        val two = side && !b.chart && count > 1
        var page by remember(b.id) { mutableStateOf((BookStore.places[b.id] ?: 0).coerceIn(0, count - 1)) }
        LaunchedEffect(page) { BookStore.at(context, b.id, page) }
        var tools by remember { mutableStateOf(true) }
        var grid by remember { mutableStateOf(false) }
        var ask by remember { mutableStateOf(false) }
        var light by remember { mutableStateOf(false) }
        val hand = remember { Hand() }
        var turning by remember { mutableStateOf<Job?>(null) }
        BackHandler(true) { if (grid) grid = false else if (ask) ask = false else if (light) light = false else if (hand.zoom > 1.02f) hand.rest() else if (side) side = false else onClose() }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = with(LocalDensity.current) { maxWidth.toPx() }
            fun turn(step: Int) {
                if (turning?.isActive == true) return
                val to = BookList.turned(page, step, count, two)
                turning = scope.launch {
                    if (to == null) { animate(hand.pull, 0f, animationSpec = tween(180)) { v, _ -> hand.pull = v }; return@launch }
                    animate(hand.pull, if (step > 0) -wide else wide, animationSpec = tween(260)) { v, _ -> hand.pull = v }
                    page = to
                    hand.rest()
                    hand.pull = 0f
                }
            }
            val room = if (two || side) Room(start = if (tools) 66.dp else 14.dp, end = if (tools) 66.dp else 14.dp, top = 10.dp, bottom = if (tools) 46.dp else 10.dp)
            else Room(start = 9.dp, end = 9.dp, top = if (tools) 66.dp else 14.dp, bottom = if (tools && !b.chart) 138.dp else 16.dp)
            Desk(pages, b, page, count, two, hand, room, paper, { turn(it) }, { tools = !tools })
            if (tools) {
                if (side) SideTools(b, page, count, two, { page = it; hand.rest() }, onClose, { grid = true }, { light = true }, { side = false })
                else StandTools(b, page, count, { page = it; hand.rest() }, onClose, { grid = true }, { ask = true }, { light = true }, { side = true })
            }
            if (light) LightSheet { light = false }
            if (ask) PageAsk(count, { ask = false }) { page = it; hand.rest(); ask = false }
            if (grid) AllPages(pages, b, page, count, { grid = false }) { page = it; hand.rest(); grid = false }
        }
    }
}

@Composable
private fun BoxScope.Broken(b: Book, onClose: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.align(Alignment.Center).padding(horizontal = 30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Tx(t("This file cannot be read. Remove it and download the book again.", "এই ফাইলটা পড়া যাচ্ছে না। সরিয়ে দিয়ে বইটা আবার নামান।"), 15.0, 500, if (BookStore.paper == 2) Color.White else Color(0xFF22252B), line = 23.0, align = TextAlign.Center)
        DeepBtn(t("Remove", "সরান")) { BookStore.remove(context, b); onClose() }
        DeepBtn(t("Back", "ফিরে যান"), soft = true, onClick = onClose)
    }
}

// ---- the page on the desk ----

@Composable
private fun Desk(pages: Pages, b: Book, page: Int, count: Int, two: Boolean, hand: Hand, room: Room, paper: Int, onTurn: (Int) -> Unit, onTap: () -> Unit) {
    val turn by rememberUpdatedState(onTurn)
    val tap by rememberUpdatedState(onTap)
    val first by rememberUpdatedState(BookList.turned(page, -1, count, two) == null)
    val last by rememberUpdatedState(BookList.turned(page, 1, count, two) == null)
    val scope = rememberCoroutineScope()
    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            var lastUp = 0L
            var lastAt = Offset.Zero
            var single: Job? = null
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val w = size.width.toFloat()
                val h = size.height.toFloat()
                val middle = Offset(w / 2, h / 2)
                var total = Offset.Zero
                var moved = false
                var fingers = false
                var end = down.uptimeMillis
                do {
                    val e = awaitPointerEvent()
                    val held = e.changes.filter { it.pressed }
                    if (held.size > 1) {
                        fingers = true
                        hand.pull = 0f
                        val p = e.calculatePan()
                        hand.grow(e.calculateZoom(), e.calculateCentroid(), middle, w, h)
                        hand.x += p.x
                        hand.y += p.y
                        hand.hold(w, h)
                        e.changes.forEach { it.consume() }
                    } else if (held.size == 1) {
                        val d = held[0].positionChange()
                        total += d
                        if (!moved && total.getDistance() > viewConfiguration.touchSlop) moved = true
                        if (moved && !fingers) {
                            if (hand.zoom > 1.02f) { hand.x += d.x; hand.y += d.y; hand.hold(w, h) }
                            // At the first and the last page the paper gives way a little only
                            else hand.pull = (hand.pull + d.x * (if (hand.pull > 0 && first || hand.pull < 0 && last) 0.25f else 1f)).coerceIn(-w, w)
                            held[0].consume()
                        }
                    }
                    e.changes.firstOrNull()?.let { end = it.uptimeMillis }
                } while (e.changes.any { it.pressed })
                if (fingers) { if (hand.zoom < 1.05f) hand.rest() }
                else if (moved) {
                    if (hand.zoom <= 1.02f) {
                        val quick = Math.abs(total.x) / (end - down.uptimeMillis).coerceAtLeast(1L) > 0.6f && Math.abs(total.x) > 24f
                        turn(if (hand.pull < -w * 0.2f || quick && total.x < 0) 1 else if (hand.pull > w * 0.2f || quick && total.x > 0) -1 else 0)
                    }
                } else if (end - down.uptimeMillis < 450L) {
                    val at = down.position
                    if (end - lastUp < 300L && (at - lastAt).getDistance() < 90f) {
                        // A double tap enlarges at the finger, or puts the page back
                        single?.cancel()
                        lastUp = 0L
                        if (hand.zoom > 1.05f) hand.rest() else hand.grow(2.2f, at, middle, w, h)
                    } else {
                        lastUp = end
                        lastAt = at
                        single?.cancel()
                        single = scope.launch {
                            delay(280L)
                            if (hand.zoom > 1.05f) tap() else if (at.x < w * 0.2f && !first) turn(-1) else if (at.x > w * 0.8f && !last) turn(1) else tap()
                        }
                    }
                }
            }
        },
    ) {
        val next = BookList.turned(page, 1, count, two)
        val before = BookList.turned(page, -1, count, two)
        // The page under the one that is turned away; going back the earlier page comes in from the left over the present one
        if (hand.pull < 0f && next != null) Leaf(pages, b, if (two) BookList.spread(next, count) else listOf(next), two, room, paper, Modifier)
        Leaf(
            pages, b, if (two) BookList.spread(page, count) else listOf(page), two, room, paper,
            Modifier.graphicsLayer { scaleX = hand.zoom; scaleY = hand.zoom; translationX = hand.x + if (hand.pull < 0f || before == null) hand.pull else 0f; translationY = hand.y }.zIndex(1f), hand.zoom,
        )
        if (hand.pull > 0f && before != null) Leaf(pages, b, if (two) BookList.spread(before, count) else listOf(before), two, room, paper, Modifier.graphicsLayer { translationX = hand.pull - size.width }.zIndex(2f))
    }
}

/** One page, or two side by side, in the middle of the desk. */
@Composable
private fun Leaf(pages: Pages, b: Book, list: List<Int>, two: Boolean, room: Room, paper: Int, modifier: Modifier, zoom: Float = 1f) {
    BoxWithConstraints(modifier.fillMaxSize().padding(start = room.start, end = room.end, top = room.top, bottom = room.bottom), contentAlignment = Alignment.Center) {
        val each = if (two) maxWidth / 2 else maxWidth
        val tall = maxHeight
        val wide = with(LocalDensity.current) { each.toPx() }.toInt().coerceIn(320, 1440)
        Row(Modifier.shadow(if (b.chart) 4.dp else 9.dp, RoundedCornerShape(3.dp), clip = false, ambientColor = Color(0x59463C28), spotColor = Color(0x59463C28))) {
            list.forEachIndexed { i, p ->
                var sharp by remember(p) { mutableStateOf(pages.ready(p, wide)) }
                LaunchedEffect(p, wide) { if (sharp == null) sharp = pages.get(p, wide) }
                // Enlarged, the page is drawn once more with more points, so the letters stay clear
                val large = zoom > 1.6f
                var fine by remember(p) { mutableStateOf<Bitmap?>(null) }
                LaunchedEffect(p, large) { if (large) { delay(250L); fine = pages.get(p, (wide * 2).coerceAtMost(2400)) } else fine = null }
                val shown = fine ?: sharp
                Box(Modifier.background(SHEET[paper])) {
                    if (shown == null) Box(Modifier.width(each * 0.94f).height(tall * 0.8f), contentAlignment = Alignment.Center) { Tx(dg(p + 1, calBn), 15.0, 500, Kc.faint) }
                    else Image(shown.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, colorFilter = paperFilter(paper), modifier = Modifier.sheet(shown, each, tall))
                    // The fold in the middle of an open book, and the soft shade at the back of a single page
                    if (!b.chart && shown != null) Canvas(Modifier.sheet(shown, each, tall)) {
                        val dark = Color(0x2E5A4A2C)
                        val w = size.width * 0.09f
                        if (list.size == 2 && i == 0) drawRect(Brush.horizontalGradient(listOf(Color.Transparent, dark), size.width - w, size.width), Offset(size.width - w, 0f))
                        else drawRect(Brush.horizontalGradient(listOf(if (list.size == 2) dark else dark.copy(alpha = 0.10f), Color.Transparent), 0f, w), size = androidx.compose.ui.geometry.Size(w, size.height))
                    }
                }
            }
        }
    }
}

/** The page keeps its shape and is as large as its room allows. */
private fun Modifier.sheet(b: Bitmap, wide: androidx.compose.ui.unit.Dp, tall: androidx.compose.ui.unit.Dp): Modifier {
    val k = b.height.toFloat() / b.width.coerceAtLeast(1)
    val w = if (wide * k <= tall) wide else tall / k
    return this.size(width = w, height = w * k)
}

// ---- the controls ----

private val deskInk: Color get() = if (BookStore.paper == 2) Color(0xFFE8EAED) else Color(0xFF1B1D21)

@Composable
private fun BoxScope.StandTools(b: Book, page: Int, count: Int, onPage: (Int) -> Unit, onClose: () -> Unit, onAll: () -> Unit, onNumber: () -> Unit, onLight: () -> Unit, onSide: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    val kept = page in BookStore.marks[b.id].orEmpty()
    Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(start = 14.dp, end = 12.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        RoundBack(onClose)
        Column(Modifier.weight(1f)) {
            Tx(if (bn) b.bn else b.en, 15.5, 600, deskInk, line = 21.0, lines = 1)
            Tx(if (b.chart) t("Enlarge with two fingers", "দুই আঙুলে বড় করুন") else t("Page ", "পৃষ্ঠা ") + dg(page + 1, bn), 11.5, 500, deskInk.copy(alpha = 0.6f), line = 16.0, lines = 1)
        }
        if (!b.chart) KIcon(if (kept) listOf("M7 4h10v16l-5-4-5 4z") else IslamIcons.mark, if (kept) Kc.blue else deskInk, 22, 38, if (kept) 3.4f else 2f) { BookStore.toggleMark(context, b.id, page) }
        else KIcon(BookIcons.light, deskInk, 21, 38, 1.9f, onLight)
    }
    if (b.chart) return
    val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().shadow(12.dp, shape, clip = false, ambientColor = Color(0x331E283C), spotColor = Color(0x331E283C)).clip(shape).background(Kc.card).clickable { }.padding(start = 16.dp, end = 16.dp, top = 13.dp, bottom = 14.dp)) {
        PageSlide(page, count, onPage)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            listOf(
                Triple(BookIcons.all, t("All pages", "সব পাতা"), onAll), Triple(BookIcons.number, t("Go to", "পৃষ্ঠায় যান"), onNumber),
                Triple(IslamIcons.mark, t("Bookmark", "বুকমার্ক")) { BookStore.toggleMark(context, b.id, page) },
                Triple(BookIcons.light, t("Light", "আলো"), onLight), Triple(BookIcons.side, t("Sideways", "আড়াআড়ি"), onSide),
            ).forEachIndexed { i, (icon, name, act) ->
                val on = i == 2 && kept
                Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(onClick = act).padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    SvgIcon(icon, 21.dp, if (on) Kc.blue else Kc.ink, if (on) 2.4f else 1.8f)
                    Tx(name, 11.0, 500, if (on) Kc.blue else Kc.soft, line = 15.0, lines = 1)
                }
            }
        }
    }
}

@Composable
private fun BoxScope.SideTools(b: Book, page: Int, count: Int, two: Boolean, onPage: (Int) -> Unit, onClose: () -> Unit, onAll: () -> Unit, onLight: () -> Unit, onStand: () -> Unit) {
    val context = LocalContext.current
    val kept = (if (two) BookList.spread(page, count) else listOf(page)).any { it in BookStore.marks[b.id].orEmpty() }
    Box(Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 14.dp)) { RoundBack(onClose) }
    Column(Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = 12.dp, top = 12.dp, bottom = 46.dp), verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
        KIcon(IslamIcons.mark, if (kept) Kc.blue else deskInk, 23, 40, if (kept) 3f else 2f) { BookStore.toggleMark(context, b.id, page) }
        KIcon(BookIcons.all, deskInk, 22, 40, 2f, onAll)
        KIcon(BookIcons.light, deskInk, 22, 40, 2f, onLight)
        KIcon(BookIcons.stand, deskInk, 22, 40, 2f, onStand)
    }
    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth(0.62f).padding(bottom = 11.dp)) { PageSlide(page, count, onPage) }
}

@Composable
private fun RoundBack(onClick: () -> Unit) {
    Box(Modifier.size(38.dp).shadow(4.dp, CircleShape, clip = false).clip(CircleShape).background(Kc.card).clickable(onClick = onClick), contentAlignment = Alignment.Center) { SvgIcon(Ki.left, 19.dp, Kc.ink, 2.2f) }
}

/** The line to run through the book; the page opens when the finger is lifted or has rested for a moment. */
@Composable
private fun PageSlide(page: Int, count: Int, onPage: (Int) -> Unit) {
    val bn = calBn
    var want by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(want) { want?.let { delay(160L); onPage(it); want = null } }
    val at = want ?: page
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Tx(dg(at + 1, bn), 13.0, 600, if (want != null) Kc.blue else deskOrCard(), Modifier.width(30.dp), line = 18.0, lines = 1, align = TextAlign.End, steady = true)
        Box(Modifier.weight(1f)) { KTrack(if (count > 1) at.toFloat() / (count - 1) else 0f) { want = Math.round(it * (count - 1)) } }
        Tx(dg(count, bn), 13.0, 600, deskOrCard(), Modifier.width(30.dp), line = 18.0, lines = 1, steady = true)
    }
}

@Composable
private fun deskOrCard(): Color = if (LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp) deskInk else Kc.soft

// ---- light, number, all pages ----

/** A sheet at the foot of the reader; a tap beside it closes it. */
@Composable
private fun BoxScope.FootSheet(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().zIndex(5f).background(Color(0x52000000)).clickable(onClick = onClose)) {
        val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().clip(shape).background(Kc.card).clickable { }.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 22.dp), content = content)
    }
}

@Composable
private fun BoxScope.LightSheet(onClose: () -> Unit) {
    val context = LocalContext.current
    val own = BookStore.light >= 0
    FootSheet(onClose) {
        Tx(t("Light and paper", "আলো ও কাগজ"), 17.0, 600, modifier = Modifier.padding(bottom = 12.dp), line = 24.0)
        KSlider(t("Light of the screen", "পর্দার আলো"), if (own) dg(BookStore.light, calBn) + "%" else t("as the phone", "ফোনের মতো"), if (own) BookStore.light / 100f else 0.5f, gap = 6.0) { BookStore.setLight(context, Math.round(it * 100).coerceIn(2, 100)) }
        if (own) Tx(t("As the phone is set", "ফোনের মতো রাখুন"), 13.0, 600, Kc.blue, Modifier.clip(RoundedCornerShape(10.dp)).clickable { BookStore.setLight(context, -1) }.padding(horizontal = 4.dp, vertical = 6.dp), line = 18.0)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(t("White", "সাদা"), t("Cream", "ক্রিম"), t("Night", "রাত")).forEachIndexed { i, n ->
                val on = BookStore.paper == i
                Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if (on) Kc.blueBg else Kc.pale).clickable { BookStore.setPaper(context, i) }.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(Modifier.size(width = 34.dp, height = 44.dp).shadow(3.dp, RoundedCornerShape(5.dp), clip = false).clip(RoundedCornerShape(5.dp)).background(SHEET[i]), contentAlignment = Alignment.Center) { Tx("অ", 17.0, 600, if (i == 2) Color(0xFFE8EAED) else Color(0xFF22252B)) }
                    Tx(n, 13.0, if (on) 600 else 500, if (on) Kc.blueInk else Kc.ink, line = 18.0, lines = 1)
                }
            }
        }
    }
}

@Composable
private fun BoxScope.PageAsk(count: Int, onClose: () -> Unit, onPage: (Int) -> Unit) {
    val bn = calBn
    var typed by remember { mutableStateOf("") }
    val want = typed.toIntOrNull()
    val good = want != null && want in 1..count
    FootSheet(onClose) {
        Tx(t("Go to page", "কোন পৃষ্ঠায় যাবেন"), 17.0, 600, line = 24.0)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp).clip(RoundedCornerShape(16.dp)).background(Kc.field).padding(horizontal = 16.dp).height(54.dp), verticalAlignment = Alignment.CenterVertically) {
            Tx(dg(typed.ifEmpty { "1" }, bn), 25.0, 600, if (typed.isEmpty() || good) Kc.ink else Kc.red, Modifier.faint(typed.isEmpty()), lines = 1)
            Box(Modifier.padding(start = 3.dp).size(width = 2.dp, height = 26.dp).background(Kc.blue))
            Spacer(Modifier.weight(1f))
            Tx(t("1 to $count", "১ থেকে ${dg(count, true)}"), 13.0, 500, Kc.muted, lines = 1)
        }
        ToolKeypadCompact(
            onDigit = { d -> if (typed.length < 5) typed = (typed + d).trimStart('0') }, onDot = { if (typed.isNotEmpty() && typed.length < 4) typed += "00" }, onBack = { typed = typed.dropLast(1) },
            onNext = { if (good) onPage(want!! - 1) else if (typed.isEmpty()) onClose() }, onClearAll = { typed = "" }, onClearField = { typed = "" }, dotLabel = "00", last = true,
        )
    }
}

/** All pages as small pictures, three in a row; those with a bookmark carry its sign. */
@Composable
private fun AllPages(pages: Pages, b: Book, page: Int, count: Int, onClose: () -> Unit, onPage: (Int) -> Unit) {
    val bn = calBn
    BoxWithConstraints(Modifier.fillMaxSize().zIndex(6f).background(if (WhiteLook.on) WhiteLook.Page else GColors.Background).clickable { }) {
        val row = if (maxWidth > maxHeight) 6 else 3
        val each = (maxWidth - 32.dp - 12.dp * (row - 1)) / row
        val wide = with(LocalDensity.current) { each.toPx() }.toInt().coerceIn(120, 420)
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 16.dp, top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                RoundBack(onClose)
                Tx(t("All pages", "সব পাতা"), 20.0, 600, modifier = Modifier.weight(1f), line = 28.0, lines = 1)
                Tx(dg(count, bn) + t(" pages", " পৃষ্ঠা"), 13.0, 500, Kc.muted, lines = 1)
            }
            val marks = BookStore.marks[b.id].orEmpty()
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), state = rememberLazyListState((page / row - 1).coerceAtLeast(0)), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items((count + row - 1) / row) { r ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (c in 0 until row) {
                            val p = r * row + c
                            if (p >= count) { Spacer(Modifier.width(each)); continue }
                            var small by remember(p) { mutableStateOf(pages.ready(p, wide)) }
                            LaunchedEffect(p) { if (small == null) small = pages.get(p, wide) }
                            Column(Modifier.width(each).clickable { onPage(p) }, horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(width = each, height = each * 1.45f).clip(RoundedCornerShape(8.dp)).background(if (p == page) Kc.blueBg else Kc.card), contentAlignment = Alignment.Center) {
                                    small?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(if (p == page) 5.dp else 0.dp)) }
                                    if (p in marks) Box(Modifier.align(Alignment.TopEnd).padding(end = 7.dp)) { SvgIcon(listOf("M7 2h10v16l-5-4-5 4z"), 20.dp, Kc.blue, 2.4f, fill = true) }
                                }
                                Tx(dg(p + 1, bn), 12.0, if (p == page) 600 else 500, if (p == page) Kc.blue else Kc.soft, Modifier.padding(top = 4.dp), line = 17.0, lines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
