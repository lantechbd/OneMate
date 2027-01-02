package com.lantechbd.onemate.ui

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.lantechbd.onemate.data.CalendarStore
import com.lantechbd.onemate.data.NoteStore
import com.lantechbd.onemate.data.ScanItem
import com.lantechbd.onemate.data.ScanPage
import com.lantechbd.onemate.data.ScanStore
import com.lantechbd.onemate.data.TextRead
import com.lantechbd.onemate.engine.CashCats
import com.lantechbd.onemate.engine.NoteBlock
import com.lantechbd.onemate.engine.NoteDoc
import com.lantechbd.onemate.engine.NoteKind
import com.lantechbd.onemate.engine.NoteText
import com.lantechbd.onemate.engine.PageClean
import com.lantechbd.onemate.engine.QrArt
import com.lantechbd.onemate.engine.QrCode
import com.lantechbd.onemate.engine.QrLook
import com.lantechbd.onemate.engine.Receipt
import com.lantechbd.onemate.engine.SavedCells
import com.lantechbd.onemate.engine.SavedRow
import com.lantechbd.onemate.engine.ScanClean
import com.lantechbd.onemate.engine.ScanMath
import com.lantechbd.onemate.engine.ScanSum
import com.lantechbd.onemate.engine.TextFind
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------------------------
// v0.1.454 (samples L2, L3, L5, L6, L7): one scan: papers, sums, text, a receipt, and the copy of an ID card.
// ---------------------------------------------------------------------------------------------

/** What a receipt hands to the Cashbook; [picture] is the text of its photo (Base64) or empty. */
internal class ScanCash(val amount: BigDecimal, val note: String, val day: LocalDate, val cat: String, val picture: String, val from: Long)

// ---- where the pictures come from ----

internal class PaperScan(val start: (Int, Int) -> Unit)

/**
 * The paper scanner of Google: it finds the corners, makes the page straight and takes several pages in one go. It is a page of Play
 * services, so this app needs no camera permission for it. [onPlain] takes a simple photo where that scanner is missing.
 */
@Composable
internal fun rememberPaperScan(onPlain: (Int) -> Unit, onPages: (List<Bitmap>, Int) -> Unit): PaperScan {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var kind by remember { mutableStateOf(0) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            val pages = GmsDocumentScanningResult.fromActivityResultIntent(r.data)?.pages?.map { it.imageUri }.orEmpty()
            scope.launch { val l = withContext(Dispatchers.IO) { pages.mapNotNull { PhotoUtil.loadBitmap(context, it, 3400) } }; if (l.isNotEmpty()) onPages(l, kind) }
        }
    }
    return PaperScan { limit, k ->
        kind = k
        val activity = context.findActivity()
        if (activity == null) onPlain(k) else try {
            val o = GmsDocumentScannerOptions.Builder().setGalleryImportAllowed(true).setPageLimit(limit).setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG).setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL).build()
            GmsDocumentScanning.getClient(o).getStartScanIntent(activity)
                .addOnSuccessListener { s -> try { open.launch(IntentSenderRequest.Builder(s).build()) } catch (ex: Exception) { onPlain(k) } }
                .addOnFailureListener { islamToast(context, t("Google is fetching its paper scanner. This time the camera opens.", "গুগলের কাগজ স্ক্যানার নামছে, এবার সাধারণ ক্যামেরা খুলছে।")); onPlain(k) }
        } catch (ex: Exception) { onPlain(k) }
    }
}

/** Several pictures at once from the gallery. */
@Composable
internal fun rememberManyPhotos(onPages: (List<Bitmap>) -> Unit): (Int) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var most by remember { mutableStateOf(20) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { l ->
        if (l.isNotEmpty()) scope.launch { val b = withContext(Dispatchers.IO) { l.take(most).mapNotNull { PhotoUtil.loadBitmap(context, it, 3400) } }; if (b.isEmpty()) islamToast(context, t("The pictures could not be read.", "ছবিগুলো পড়া যায়নি।")) else onPages(b) }
    }
    return { n -> most = n; try { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) } catch (ex: Exception) { islamToast(context, t("The gallery could not be opened.", "গ্যালারি খোলা যায়নি।")) } }
}

// ---- the other pictures of the first page ----

@Composable
internal fun CodeDesk() {
    val art = remember { QrArt.plain(QrCode.encode("https://lantechbd.com", 2)!!, QrLook(mark = 0), emptyList()) }
    Box(Modifier.fillMaxWidth().aspectRatio(304f / 178f).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(Color(0xFFDCE8FF), Color(0xFFF1EBFF)))), contentAlignment = Alignment.Center) {
        Box(Modifier.shadow(9.dp, RoundedCornerShape(18.dp), clip = false).clip(RoundedCornerShape(18.dp)).background(Color.White).padding(14.dp)) { ArtView(art, Modifier.size(104.dp)) }
        Box(Modifier.size(168.dp)) { Canvas(Modifier.fillMaxSize()) { corners(6f, 6f, 162f, 162f, 27f, 12f) } }
    }
}
@Composable
internal fun ReceiptDesk() {
    Box(Modifier.fillMaxWidth().aspectRatio(304f / 190f).clip(RoundedCornerShape(16.dp)).background(if (WhiteLook.on) Color(0xFFEEF1F5) else Kc.field), contentAlignment = Alignment.Center) { ReceiptPicture(Modifier.size(width = 112.dp, height = 172.dp)) }
}
@Composable
internal fun CardDesk() {
    Box(Modifier.fillMaxWidth().aspectRatio(304f / 210f).clip(RoundedCornerShape(16.dp)).background(if (WhiteLook.on) Color(0xFFEEF1F5) else Kc.field), contentAlignment = Alignment.Center) { CardPicture(purpose(0, "", LocalDate.now(), calBn), Modifier.size(width = 136.dp, height = 192.dp)) }
}

/** Four tiles of one row, as on several of the pages. */
@Composable
internal fun FourTiles(list: List<Triple<List<String>, Pair<Color, String>, () -> Unit>>) {
    KGrid(list.size, 4) { i, m -> val (icon, w, act) = list[i]; KTile(w.second, icon, w.first, m, size = 12.0, weight = 500, icons = 22, top = 11.0, end = 9.0, round = 16, onClick = act) }
}

// ---- papers (L2) ----

@Composable
internal fun PaperPage(item: ScanItem, onAdd: (Boolean) -> Unit, onRead: (Bitmap) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bn = calBn
    var chosen by remember(item.pages.size) { mutableStateOf(-1) }
    var sorting by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(false) }
    var gone by remember { mutableStateOf(0) }
    var view by remember { mutableStateOf(-1) }
    var busy by remember { mutableStateOf("") }
    var sizes by remember(item.id) { mutableStateOf(listOf(0L, 0L, 0L)) }
    fun put(i: ScanItem) = ScanStore.put(context, i)
    // The real size of each file is worked out while the page is open
    LaunchedEffect(item.pages.map { it.file to it.turn }, item.colour) {
        sizes = listOf(0L, 0L, 0L)
        for (k in listOf(1, 0, 2)) {
            val n = withContext(Dispatchers.Default) { try { val some = item.copy(pages = item.pages.take(4)); ScanStore.pdf(context, some, k).size.toLong() * item.pages.size / some.pages.size.coerceAtLeast(1) } catch (ex: OutOfMemoryError) { 0L } catch (ex: Exception) { 0L } }
            sizes = sizes.mapIndexed { i, v -> if (i == k) n else v }
        }
    }
    fun file(word: String, run: suspend (ByteArray) -> Unit) {
        if (busy.isNotEmpty() || item.pages.isEmpty()) return
        busy = word
        scope.launch {
            try { run(withContext(Dispatchers.Default) { ScanStore.pdf(context, item) }) } catch (ex: OutOfMemoryError) { islamToast(context, t("There are too many pages for this phone. Choose a smaller file.", "এই ফোনের জন্য পাতা বেশি হয়ে গেছে, ফাইলের মাপ কমিয়ে দিন।")) } finally { busy = "" }
        }
    }
    val title = scanTitle(item, bn)
    KPage(t("Scanned papers", "স্ক্যান করা কাগজ"), onBack, more = listOf(HeaderAction(t("Delete all pages", "পুরো স্ক্যান মুছুন"), Ki.bin) { onBack(); deleteSeen(context, listOf(seen(item))) })) {
        Gap(6.0)
        KCard(h = 14.0, v = 13.0) {
            Row(Modifier.fillMaxWidth().padding(bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { name = true }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Tx(title, 16.5, 600, lines = 1, modifier = Modifier.weight(1f, fill = false)); SvgIcon(Ki.edit, 16.dp, Kc.muted, 1.9f) }
                Tx((if (bn) dg(item.pages.size, true) + " পাতা" else if (item.pages.size == 1) "1 page" else "${item.pages.size} pages") + " · A4", 12.5, color = Kc.muted, lines = 1)
            }
            PageGrid(item, chosen, sorting, { i -> if (chosen == i) view = i else chosen = i }) { put(item.copy(pages = it)) }
            Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                KLine()
                Row(Modifier.fillMaxWidth().padding(top = 11.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    @Composable
                    fun act(icon: List<String>, word: String, ink: Color, onClick: () -> Unit) { Row(Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { SvgIcon(icon, 17.dp, ink, 2f); Tx(word, 13.0, 600, ink, lines = 1) } }
                    act(Ki.plus, t("Add page", "পাতা যোগ"), Kc.blue) { onAdd(true) }
                    act(Si.grip, if (sorting) t("Done", "হয়েছে") else t("Order", "টেনে সাজান"), if (sorting) Kc.blue else Kc.ink) { sorting = !sorting; if (sorting) islamToast(context, t("Pull a page to its place.", "পাতা টেনে জায়গামতো বসান।")) }
                    act(Si.turn, t("Turn", "ঘোরান"), Kc.ink) { put(item.copy(pages = item.pages.mapIndexed { i, p -> if (chosen < 0 || i == chosen) ScanPage(p.file, (p.turn + 1) % 4) else p })) }
                    act(Ki.bin, t("Remove", "বাদ"), Kc.red) { if (item.pages.size == 1) { onBack(); deleteSeen(context, listOf(seen(item))) } else if (chosen < 0) islamToast(context, t("Tap the page that should go.", "কোন পাতা বাদ যাবে সেটা আগে চাপুন।")) else gone = 1 }
                }
            }
        }
        KTwo(
            a = { m -> KDrop(t("Colour of pages", "পাতার রং"), listOf(Opt(t("Bright", "ঝকঝকে"), t("White paper, shadows gone", "কাগজ সাদা, ছায়া নেই")), Opt(t("As it is", "আসল রং"), t("The photo unchanged", "ছবি যেমন ছিল")), Opt(t("Grey", "ধূসর"), t("No colours", "রং ছাড়া")), Opt(t("Black and white", "সাদা-কালো"), t("Clearest for photocopies", "ফটোকপির জন্য স্পষ্ট"))), COLOURS.indexOf(item.colour).coerceAtLeast(0), m, Qi.drop, size = 15.5) { put(item.copy(colour = COLOURS[it])) } },
            b = { m ->
                fun s(k: Int) = if (sizes[k] == 0L) "…" else sizeText(sizes[k], bn)
                KDrop(t("Size of the file", "ফাইলের মাপ"), listOf(Opt(t("Large", "বড়"), t("For printing", "ছাপানোর জন্য"), right = s(0)), Opt(t("Medium", "মাঝারি"), t("For WhatsApp and email", "হোয়াটসঅ্যাপ ও ইমেইলে"), right = s(1)), Opt(t("Small", "ছোট"), t("For forms on the web", "অনলাইন ফর্মে দেওয়ার জন্য"), right = s(2))), item.size, m, Ki.save, size = 15.5, width = 264.dp) { put(item.copy(size = it)) }
            },
        )
        KTwo(
            a = { KBtn(if (busy == "save") t("Saving", "সেভ হচ্ছে") else t("Save PDF", "PDF সেভ"), it, Ki.save) { file("save") { d -> if (ExportKit.saveToDownloads(context, title, ExportFormat.PDF, d)) islamToast(context, t("Saved in Downloads/OneMate", "Downloads/OneMate-এ রাখা হয়েছে")) } } },
            b = { KBtn(t("Share", "শেয়ার"), it, Ki.share, white = true) { file("share") { d -> ExportKit.share(context, title, ExportFormat.PDF, d) } } },
        )
        FourTiles(listOf(
            Triple(Ki.photo, Kc.teal to t("As pictures", "ছবি হিসেবে")) {
                scope.launch {
                    val n = withContext(Dispatchers.IO) { item.pages.count { p -> ScanStore.page(context, p, item.colour, ScanStore.SIZES[item.size].first)?.let { b -> ExportKit.saveToDownloads(context, title, ExportFormat.JPG, ScanStore.jpeg(b, ScanStore.SIZES[item.size].second)) } == true } }
                    if (n > 0) islamToast(context, if (bn) "${dg(n, true)}টি ছবি Downloads/OneMate-এ রাখা হয়েছে" else "$n pictures are in Downloads/OneMate")
                }
                Unit
            },
            Triple(Ki.text, Kc.blue to t("Read the text", "লেখা পড়ুন")) { scope.launch { item.pages.getOrNull(chosen.coerceAtLeast(0))?.let { p -> withContext(Dispatchers.IO) { ScanStore.picture(context, p, 2600) }?.let(onRead) } }; Unit },
            Triple(Ki.print, Kc.ink to t("Print", "প্রিন্ট")) { file("print") { d -> PrintKit.print(context, title, d, item.pages.size) } },
            Triple(Ki.note, Kc.amber to t("To Notes", "নোটে রাখুন")) { scope.launch { picturesToNote(context, title, item) }; Unit },
        ))
    }
    if (name) KAskText(t("Name", "নাম"), item.name, t("Admission papers", "ভর্তির কাগজ"), onClose = { name = false }) { put(item.copy(name = it)) }
    if (gone == 1) KAsk(if (bn) "পাতা ${dg(chosen + 1, true)} বাদ দেবেন?" else "Remove page ${chosen + 1}?", "", t("Remove", "বাদ দিন"), true, { gone = 0 }) { item.pages.getOrNull(chosen)?.let { p -> put(item.copy(pages = item.pages.filterIndexed { i, _ -> i != chosen })); ScanStore.dropPicture(context, p.file) } }
    if (view in item.pages.indices) PageView(item, view, { view = -1 }) { b -> scope.launch { val f = withContext(Dispatchers.IO) { ScanStore.keepPicture(context, b) }; val old = item.pages[view]; put(item.copy(pages = item.pages.mapIndexed { i, p -> if (i == view) ScanPage(f) else p })); ScanStore.dropPicture(context, old.file); view = -1 } }
}
private val COLOURS = listOf(PageClean.BRIGHT, PageClean.ORIGINAL, PageClean.GREY, PageClean.INK)

private suspend fun picturesToNote(context: Context, title: String, item: ScanItem) {
    NoteStore.ensure(context)
    val ids = withContext(Dispatchers.IO) { item.pages.mapNotNull { p -> ScanStore.page(context, p, item.colour, 1600)?.let { NoteStore.keepPhoto(context, it) } }.filter { it > 0L } }
    val now = System.currentTimeMillis()
    NoteStore.put(context, NoteDoc(NoteStore.newId(), 0, title, listOf(NoteBlock(NoteKind.TEXT, item.text)) + ids.map { NoteBlock(NoteKind.PHOTO, photo = it) }, made = now, changed = now))
    islamToast(context, t("Kept in Notes", "নোটে রাখা হয়েছে"))
}

/** The pages in rows of three; while [sorting] a page can be pulled to another place. */
@Composable
private fun PageGrid(item: ScanItem, chosen: Int, sorting: Boolean, onTap: (Int) -> Unit, onOrder: (List<ScanPage>) -> Unit) {
    val bn = calBn
    var held by remember { mutableStateOf(-1) }
    var pull by remember { mutableStateOf(Offset.Zero) }
    var cell by remember { mutableStateOf(IntSize(1, 1)) }
    val pages by rememberUpdatedState(item.pages)
    val order by rememberUpdatedState(onOrder)
    val ring = Kc.blue
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item.pages.indices.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                row.forEach { i ->
                    Column(
                        Modifier.weight(1f).onSizeChanged { cell = it }.then(if (held == i) Modifier.offset { IntOffset(pull.x.toInt(), pull.y.toInt()) } else Modifier)
                            .then(
                                if (!sorting) Modifier.clickable { onTap(i) } else Modifier.pointerInput(i, pages.size) {
                                    detectDragGestures(
                                        onDragStart = { held = i; pull = Offset.Zero },
                                        onDragEnd = {
                                            // The place under the finger, counted in cells from where the page began
                                            val to = (i + Math.round(pull.x / cell.width) + 3 * Math.round(pull.y / cell.height)).coerceIn(0, pages.size - 1)
                                            held = -1
                                            if (to != i) order(pages.toMutableList().apply { add(to, removeAt(i)) })
                                        },
                                        onDragCancel = { held = -1 },
                                    ) { change, d -> change.consume(); pull += d }
                                },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.fillMaxWidth().then(if (chosen == i || held == i) Modifier.drawBehind { val e = 2.dp.toPx(); drawRoundRect(ring, Offset(-e, -e), Size(size.width + 2 * e, size.height + 2 * e), CornerRadius(14.dp.toPx())) } else Modifier)
                                .clip(RoundedCornerShape(12.dp)).background(if (WhiteLook.on) Color(0xFFEEF1F5) else Kc.field).padding(horizontal = 11.dp, vertical = 9.dp),
                        ) { PageFace(rememberPage(item.pages[i], item.colour, 420), i % 3, Modifier.fillMaxWidth().aspectRatio(84f / 118f)) }
                        Tx(if (bn) "পাতা ${dg(i + 1, true)}" else "Page ${i + 1}", 12.0, 500, line = 20.0, lines = 1)
                    }
                }
                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

/** One page over the whole screen; it can be cut there. */
@Composable
private fun PageView(item: ScanItem, at: Int, onClose: () -> Unit, onCut: (Bitmap) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val b = rememberPage(item.pages[at], item.colour, 2200)
    var cut by remember { mutableStateOf<Bitmap?>(null) }
    var zoom by remember { mutableStateOf(1f) }
    var move by remember { mutableStateOf(Offset.Zero) }
    KFull(onClose, Color(0xFF15171B)) {
        if (b != null) Image(
            b.asImageBitmap(), null,
            Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onDoubleTap = { if (zoom > 1f) { zoom = 1f; move = Offset.Zero } else zoom = 2.5f }) }
                .pointerInput(Unit) { detectTransformGestures { _, pan, z, _ -> zoom = (zoom * z).coerceIn(1f, 6f); move = if (zoom == 1f) Offset.Zero else move + pan } }.zoomed(zoom, move),
            contentScale = ContentScale.Fit,
        ) else Box(Modifier.align(Alignment.Center)) { Spinner(28, Color.White) }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KBtn(t("Close", "বন্ধ"), Modifier.weight(1f), Ki.close, white = true, onClick = onClose)
            KBtn(t("Cut", "কাটুন"), Modifier.weight(1f), Si.crop) { scope.launch { cut = withContext(Dispatchers.IO) { ScanStore.picture(context, item.pages[at], 3300) } } }
        }
    }
    cut?.let { CropDialog(it, t("Drag the corners around the page", "পাতার চারপাশে কোণাগুলো টেনে আনুন"), t("Cut", "কাটুন"), { cut = null }) { b2 -> cut = null; onCut(b2) } }
}
private fun Modifier.zoomed(zoom: Float, move: Offset): Modifier = this.graphicsLayer(scaleX = zoom, scaleY = zoom, translationX = move.x, translationY = move.y)

// ---- sums (L3) ----

@Composable
internal fun SumPage(item: ScanItem, onUse: (String) -> Unit, onAgain: () -> Unit, onRead: (Bitmap) -> Unit, onHand: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bn = calBn
    val sums = remember(item.text) { ScanMath.sums(item.text) }
    val open = sums.filter { it.written == null }.ifEmpty { if (sums.all { it.written != null }) sums.take(1) else emptyList() }
    val done = sums.filter { it.written != null }
    var at by remember(item.text) { mutableStateOf(0) }
    val main = open.getOrNull(at) ?: open.firstOrNull()
    var fix by remember { mutableStateOf<ScanSum?>(null) }
    var cut by remember { mutableStateOf<Bitmap?>(null) }
    RecordHistory(t("Scan", "স্ক্যান"), t("Photo", "ছবি"), main?.text.orEmpty(), main?.value?.toPlainString().orEmpty())
    fun num(v: BigDecimal) = v.stripTrailingZeros().toPlainString().replace('-', '−')
    KPage(
        t("Scanned sums", "অঙ্ক স্ক্যান"), onBack,
        more = listOf(HeaderAction(t("Cut the picture and read again", "ছবি কেটে আবার পড়ুন"), Si.crop) { scope.launch { cut = item.pages.firstOrNull()?.let { p -> withContext(Dispatchers.IO) { ScanStore.picture(context, p, 2600) } } } }, HeaderAction(t("More light and read again", "আলো বাড়িয়ে আবার পড়ুন"), Si.sun) { scope.launch { item.pages.firstOrNull()?.let { p -> withContext(Dispatchers.IO) { ScanStore.page(context, p, PageClean.GREY, 2600) } }?.let(onRead) } }, HeaderAction(t("Delete", "মুছুন"), Ki.bin) { onBack(); deleteSeen(context, listOf(seen(item))) }),
    ) {
        Gap(6.0)
        KCard(h = 12.0, v = 12.0) {
            SumPhoto(item)
            Row(Modifier.fillMaxWidth().padding(start = 3.dp, end = 3.dp, top = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Tx(if (bn) "${dg(sums.size, true)}টি অঙ্ক পাওয়া গেছে" else if (sums.size == 1) "1 sum found" else "${sums.size} sums found", 13.0, 600, modifier = Modifier.weight(1f), lines = 1)
                Row(Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAgain), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { SvgIcon(Ki.camera, 16.dp, Kc.blue, 2f); Tx(t("Take again", "আবার তুলুন"), 13.0, 600, Kc.blue, lines = 1) }
            }
        }
        if (open.size > 1) KChips(open.map { KChip(it.text) }, at, 12.0) { at = it }
        if (main != null) KCard(h = 15.0, v = 13.0) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tx(main.text, 17.0, 500, modifier = Modifier.weight(1f), lines = 2)
                val v = "= " + num(main.value)
                Tx(v, fit(v, 25.0, 170.0), 600, Kc.blue, line = 32.0, lines = 1)
            }
            val steps = remember(main.text) { ScanMath.steps(main.text) }
            if (steps.size > 1) Column(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(13.dp)).background(Kc.pale).padding(horizontal = 13.dp, vertical = 9.dp)) {
                Tx(t("Step by step", "ধাপে ধাপে"), 12.0, color = Kc.muted, line = 18.0)
                steps.forEach { s -> Row(Modifier.fillMaxWidth()) { Tx(s.text, 14.0, line = 25.0, modifier = Modifier.weight(1f), lines = 1); Tx(num(s.value.setScale(6, java.math.RoundingMode.HALF_UP)), 14.0, 600, line = 25.0, lines = 1) } }
            }
            Gap(12.0)
            KTwo(gap = 0.0, a = { KBtn(t("To calculator", "ক্যালকুলেটরে নিন"), it, Qi.calc, height = 44, size = 13.5) { onUse(main.text.replace(" ", "")) } }, b = { KBtn(t("Correct it", "ঠিক করুন"), it, Ki.edit, white = true, height = 44, size = 14.0) { fix = main } })
        }
        if (done.isNotEmpty()) {
            KHead(t("WRITTEN ANSWERS CHECKED", "লেখা উত্তর মিলিয়ে দেখা"))
            KCard(h = 15.0, v = 3.0) {
                done.forEachIndexed { i, s ->
                    if (i > 0) KLine()
                    Row(Modifier.fillMaxWidth().clickable { fix = s }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            Row { Tx(s.text + " = ", 16.0, 500, line = 20.0, lines = 1); Tx(num(s.written!!), 16.0, 500, if (s.right) Kc.ink else Kc.red, line = 20.0, lines = 1, strike = !s.right) }
                            Tx(if (s.right) t("The answer is right", "উত্তর মিলেছে") else t("Right answer ", "ঠিক উত্তর ") + num(s.value), 12.0, color = Kc.muted, line = 16.0)
                        }
                        if (s.right) KTag(t("Right", "ঠিক"), Kc.green, Kc.greenBg) else KTag(t("Wrong", "ভুল"), Kc.red, Kc.redBg)
                    }
                }
            }
        }
        KCard(h = 15.0, v = 3.0) {
            KRow(t("Keep all answers in Notes", "সব উত্তর নোটে রাখুন"), t("With the picture", "ছবিসহ"), Ki.note, line = false, onClick = {
                scope.launch {
                    val text = sums.joinToString("\n") { s -> s.text + " = " + num(s.value) + if (s.written != null && !s.right) t(" (written: ", " (লেখা ছিল: ") + num(s.written) + ")" else "" }
                    picturesToNote(context, t("Sums", "অঙ্ক") + ", " + CalText.dateBox(LocalDate.now(), bn), item.copy(text = text))
                }
            })
            if (Features.draw) KRow(t("Write by hand", "হাতে লিখুন"), t("Write the sum on the screen instead of a photo", "ছবি না তুলে পর্দায় অঙ্ক লিখুন"), Ki.edit, Kc.violet, onClick = onHand)
        }
    }
    fix?.let { s ->
        KAskText(t("Correct the sum", "অঙ্কটা ঠিক করুন"), s.text + if (s.written != null) " = " + num(s.written) else "", "25 × 4 + 150 ÷ 3", t("Sum", "অঙ্ক"), onClose = { fix = null }) { v ->
            if (ScanMath.sum(v) == null) islamToast(context, t("This cannot be calculated.", "এটা হিসাব করা যাচ্ছে না।"))
            // The line of this sum gets the new words
            else ScanStore.put(context, item.copy(text = item.text.lines().let { l -> val k = l.indexOfFirst { x -> ScanMath.sum(x)?.let { it.text == s.text && it.written == s.written } == true }; if (k < 0) l + v else l.mapIndexed { i, x -> if (i == k) v else x } }.joinToString("\n")))
        }
    }
    cut?.let { CropDialog(it, t("Drag the corners around the sum", "অঙ্কের চারপাশে কোণাগুলো টেনে আনুন"), t("Read", "পড়ুন"), { cut = null }) { b -> cut = null; onRead(b) } }
}

/** The photo with a blue box around every sum that was found. */
@Composable
private fun SumPhoto(item: ScanItem) {
    val b = rememberPage(item.pages.firstOrNull(), PageClean.ORIGINAL, 1400)
    if (b == null) { SumPicture(true); return }
    val boxes = item["boxes"].split(';').mapNotNull { s -> s.split(',').mapNotNull { it.toIntOrNull() }.takeIf { it.size == 4 } }
    val ratio = (b.width.toFloat() / b.height).coerceIn(0.8f, 3f)
    Box(Modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(16.dp)).background(Kc.field), contentAlignment = Alignment.Center) {
        Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        Canvas(Modifier.fillMaxSize()) {
            val k = minOf(size.width / b.width, size.height / b.height)
            val x0 = (size.width - b.width * k) / 2
            val y0 = (size.height - b.height * k) / 2
            val e = 5.dp.toPx()
            boxes.forEach { (x1, y1, x2, y2) ->
                val p = Offset(x0 + x1 / 1000f * b.width * k - e, y0 + y1 / 1000f * b.height * k - e)
                val s = Size((x2 - x1) / 1000f * b.width * k + 2 * e, (y2 - y1) / 1000f * b.height * k + 2 * e)
                drawRoundRect(Color(0x382F6FDB), p, s, CornerRadius(8.dp.toPx()))
            }
        }
    }
}

/** Writing a sum with the finger; the part that reads it is only in the full version. */
@Composable
internal fun HandPage(onUse: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val p = remember { context.getSharedPreferences("onemate_scan", Context.MODE_PRIVATE) }
    var lang by remember { mutableStateOf(p.getInt("inkLang", 0).coerceIn(0, 2)) }
    var found by remember { mutableStateOf<List<String>>(emptyList()) }
    var text by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    val sum = remember(text) { ScanMath.sum(text) }
    RecordHistory(t("Scan", "স্ক্যান"), t("By hand", "হাতের লেখা"), sum?.text.orEmpty(), sum?.value?.toPlainString().orEmpty())
    KPage(t("Write by hand", "হাতে লিখুন"), onBack) {
        Gap(6.0)
        KSegment(listOf(t("Auto", "অটো"), "English", "বাংলা"), lang, gap = 12.0) { lang = it; p.edit().putInt("inkLang", it).apply() }
        KCard(h = 12.0, v = 12.0) { DrawPart(lang, { l -> found = l.distinct().take(4); text = l.firstOrNull().orEmpty(); status = if (l.isEmpty()) t("Nothing readable yet.", "এখনো পড়ার মতো কিছু নেই।") else "" }) { status = it } }
        if (status.isNotEmpty()) KNote(status, Ki.edit, Kc.muted, gap = 10.0)
        if (found.size > 1) KChips(found.map { KChip(it) }, found.indexOf(text), 12.0) { text = found[it] }
        KCard(h = 14.0, v = 13.0) {
            KField(t("Sum, correct it if needed", "অঙ্ক, ভুল থাকলে ঠিক করুন"), text, "25 × 4 + 150 ÷ 3", Modifier.fillMaxWidth()) { text = it }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Tx(t("Answer", "উত্তর"), 14.0, color = Kc.muted, modifier = Modifier.weight(1f))
                val v = "= " + (if (text.isBlank()) "150" else sum?.value?.stripTrailingZeros()?.toPlainString()?.replace('-', '−') ?: "—")
                Tx(v, fit(v, 23.0, 200.0), 600, Kc.blue, lines = 1, modifier = Modifier.faint(text.isBlank()))
            }
            KBtn(t("To calculator", "ক্যালকুলেটরে নিন"), Modifier.fillMaxWidth(), Qi.calc, height = 48) { if (sum != null) onUse(ScanClean.clean(text)) else islamToast(context, t("Write a sum first.", "আগে একটা অঙ্ক লিখুন।")) }
        }
    }
}

// ---- text (L5) ----

@Composable
internal fun WordsPage(item: ScanItem, onAgain: () -> Unit, onRead: (Bitmap) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bn = calBn
    val speaker = rememberSpeaker()
    var fix by remember { mutableStateOf<IntRange?>(null) }
    var whole by remember { mutableStateOf(false) }
    var view by remember { mutableStateOf(false) }
    val text = item.text
    val doubts = remember(item["doubts"], text) { item["doubts"].split(' ').mapNotNull { s -> s.split('-').mapNotNull { it.toIntOrNull() }.takeIf { it.size == 2 && it[1] < text.length }?.let { it[0]..it[1] } } }
    fun reread(lang: Int) { ScanStore.speak(context, lang); scope.launch { item.pages.firstOrNull()?.let { p -> withContext(Dispatchers.IO) { ScanStore.picture(context, p, 2600) } }?.let(onRead) } }
    KPage(t("Text from a photo", "ছবি থেকে লেখা"), onBack, more = listOf(HeaderAction(t("Take again", "আবার তুলুন"), Ki.camera, onAgain), HeaderAction(t("Edit the whole text", "পুরো লেখা বদলান"), Ki.edit) { whole = true }, HeaderAction(t("Delete", "মুছুন"), Ki.bin) { onBack(); deleteSeen(context, listOf(seen(item))) })) {
        Gap(6.0)
        KCard(h = 12.0, v = 12.0) {
            val b = rememberPage(item.pages.firstOrNull(), PageClean.ORIGINAL, 1200)
            if (b == null) NoticePicture() else Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(14.dp)).background(Kc.field).clickable { view = true }, contentAlignment = Alignment.Center) { Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = if (b.width > b.height) ContentScale.Crop else ContentScale.Fit) }
            Gap(11.0)
            KSegment(listOf("বাংলা", "English", t("Both", "দুটোই")), ScanStore.lang, inner = true) { if (it != ScanStore.lang) reread(it) }
        }
        KCard(h = 15.0, v = 13.0) {
            Row(Modifier.fillMaxWidth().padding(bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Tx(t("What is written", "যা লেখা আছে"), 14.0, 600, modifier = Modifier.weight(1f))
                Tx(if (bn) "${dg(NoteText.words(text), true)} শব্দ" else "${NoteText.words(text)} words", 12.5, color = Kc.muted)
            }
            Doubtful(text, doubts) { fix = it }
            if (doubts.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Box(Modifier.size(width = 18.dp, height = 2.dp).background(Color(0xFFF2B437))); Tx(t("Words with a yellow line are not sure, tap to correct", "হলুদ দাগের শব্দে সন্দেহ আছে, চেপে ঠিক করুন"), 12.5, color = Kc.muted, line = 18.0) }
        }
        FourTiles(listOf(
            Triple(Ki.copy, Kc.blue to t("Copy", "কপি")) { CodeDo.copy(context, text) },
            Triple(Ki.share, Kc.ink to t("Share", "শেয়ার")) { shareText(context, text) },
            Triple(Ki.note, Kc.amber to t("To Notes", "নোটে রাখুন")) { CodeDo.toNote(context, scanTitle(item, bn), text) },
            Triple(if (speaker.on) Ki.close else Ki.sound, Kc.violet to if (speaker.on) t("Stop", "থামান") else t("Read aloud", "পড়ে শোনান")) { if (speaker.on) speaker.stop() else speaker.say(text) },
        ))
        val found = remember(text) { TextFind.all(text, LocalDate.now()) }
        if (found.isNotEmpty()) {
            KHead(t("FOUND IN THE TEXT", "লেখার ভেতরে পাওয়া গেছে"))
            KCard(h = 14.0, v = 3.0) {
                found.forEachIndexed { i, f ->
                    val day = if (f.kind == 1) try { LocalDate.parse(f.value) } catch (ex: Exception) { null } else null
                    val line = text.lines().flatMap { it.split('।') }.firstOrNull { f.text in it }.orEmpty().trim()
                    val (icon, ink, fill) = when (f.kind) { 0 -> Triple(Ki.phone, Kc.green, Kc.greenBg); 1 -> Triple(Qi.calendar, Kc.red, Kc.redBg); 2 -> Triple(Qi.mail, Kc.violet, Kc.violetBg); else -> Triple(Qi.link, Kc.blue, Kc.blueBg) }
                    KRow(
                        if (day != null) dg(day.dayOfMonth, bn) + " " + CalText.month(day.monthValue, bn) + (if (day.year == LocalDate.now().year) "" else " " + dg(day.year, bn)) else f.text,
                        when (f.kind) { 0 -> t("Phone number", "ফোন নম্বর"); 1 -> if (f.last) (if ("ফি" in line) t("Last day for the fee", "ফি জমার শেষ দিন") else t("The last day", "শেষ দিন")) else day?.let { CalText.dayName(it.dayOfWeek.value, bn) }.orEmpty(); 2 -> t("Email", "ইমেইল"); else -> t("Website", "ওয়েবসাইট") },
                        lead = { KIconBox(icon, ink, fill) }, line = i > 0, pad = 9.0,
                        right = {
                            KPill(when (f.kind) { 0 -> t("Call", "কল"); 1 -> t("Remind me", "মনে করান"); 2 -> t("Write", "লিখুন"); else -> t("Open", "খুলুন") }) {
                                when (f.kind) {
                                    0 -> CodeDo.call(context, f.value)
                                    1 -> if (day != null) remindOf(context, day, line.take(80).ifEmpty { f.text })
                                    2 -> CodeDo.start(context, android.content.Intent(android.content.Intent.ACTION_SENDTO, Uri.parse("mailto:" + f.value)), t("No email app found.", "ইমেইলের অ্যাপ পাওয়া যায়নি।"))
                                    else -> context.openUrl(f.value)
                                }
                            }
                        },
                    )
                }
            }
        }
    }
    fix?.let { r ->
        KAskText(t("Correct the word", "শব্দটা ঠিক করুন"), text.substring(r), text.substring(r), max = 80, onClose = { fix = null }) { v ->
            val moved = v.length - (r.last - r.first + 1)
            val left = doubts.filter { it != r }.map { if (it.first > r.last) it.first + moved..it.last + moved else it }
            ScanStore.put(context, item.copy(text = text.replaceRange(r, v), info = item.info + ("doubts" to left.joinToString(" ") { "${it.first}-${it.last}" })))
        }
    }
    if (whole) WholeText(text, { whole = false }) { v -> ScanStore.put(context, item.copy(text = v, info = item.info + ("doubts" to ""))) }
    if (view) PageView(item.copy(colour = PageClean.ORIGINAL), 0, { view = false }) { b -> view = false; onRead(b) }
}

/** An entry of the calendar for a day that stood in a text; it reminds one day before. */
private fun remindOf(context: Context, day: LocalDate, title: String) {
    CalendarStore.ensure(context)
    if (CalendarStore.events.none { it.title == title && it.day == day.toEpochDay() }) CalendarStore.saveEvents(context, CalendarStore.events + newCalEvent(day).copy(title = title, minute = -1, remind = 1440))
    islamToast(context, t("In the calendar. You will be reminded one day before.", "ক্যালেন্ডারে রাখা হয়েছে, এক দিন আগে মনে করিয়ে দেবে।"))
}

@Composable
private fun WholeText(start: String, onClose: () -> Unit, onDone: (String) -> Unit) {
    var v by remember { mutableStateOf(start) }
    CalDialog(onClose) {
        Tx(t("Edit the text", "লেখা বদলান"), 17.0, 600)
        KField("", v, t("Text", "লেখা"), Modifier.fillMaxWidth(), tall = true, size = 14.5) { v = it }
        KTwo(gap = 0.0, a = { KBtn(t("Cancel", "বাতিল"), it, white = true, height = 44, size = 14.5, onClick = onClose) }, b = { KBtn(t("Done", "ঠিক আছে"), it, height = 44, size = 14.5) { onClose(); onDone(v.trim()) } })
    }
}

/** The text with a yellow line under the doubtful words; a tap on any word opens it. The first short line is a heading. */
@Composable
private fun Doubtful(text: String, doubts: List<IntRange>, onWord: (IntRange) -> Unit) {
    val layout = remember { mutableStateOf<TextLayoutResult?>(null) }
    val act by rememberUpdatedState(onWord)
    val head = text.indexOf('\n').let { if (it in 1..40) it else 0 }
    val said = remember(text) { buildAnnotatedString { append(text); if (head > 0) addStyle(SpanStyle(fontWeight = FontWeight.SemiBold), 0, head) } }
    val yellow = Color(0xFFF2B437)
    BasicText(
        said,
        Modifier.fillMaxWidth().drawBehind {
            val r = layout.value ?: return@drawBehind
            if (r.layoutInput.text.text != text) return@drawBehind
            doubts.forEach { d ->
                val a = d.first.coerceIn(0, text.length)
                val b = (d.last + 1).coerceIn(a, text.length)
                for (l in r.getLineForOffset(a)..r.getLineForOffset((b - 1).coerceAtLeast(a))) {
                    val from = maxOf(a, r.getLineStart(l))
                    val to = minOf(b, r.getLineEnd(l, true))
                    if (from >= to) continue
                    val x1 = r.getHorizontalPosition(from, true)
                    val x2 = if (to >= r.getLineEnd(l, true)) r.getLineRight(l) else r.getHorizontalPosition(to, true)
                    drawLine(yellow, Offset(x1, r.getLineBottom(l) - 2.dp.toPx()), Offset(x2, r.getLineBottom(l) - 2.dp.toPx()), 2.dp.toPx())
                }
            }
        }.pointerInput(text) {
            detectTapGestures { p ->
                val r = layout.value ?: return@detectTapGestures
                val at = r.getOffsetForPosition(p)
                if (at >= text.length || text[at].isWhitespace()) return@detectTapGestures
                var a = at
                var b = at
                while (a > 0 && !text[a - 1].isWhitespace()) a--
                while (b < text.length - 1 && !text[b + 1].isWhitespace()) b++
                act(a..b)
            }
        },
        style = txStyle(15.0, 400, Kc.ink, 25.0), onTextLayout = { layout.value = it },
    )
}

// ---- a receipt (L6) ----

/** The receipt of a scan as it was read and corrected. */
private fun receiptOf(i: ScanItem): Receipt = Receipt(
    i["shop"], i["day"].toLongOrNull()?.let { LocalDate.ofEpochDay(it) }, i["items"].split('\n').filter { it.isNotEmpty() }.map { SavedCells(it) }.mapNotNull { c -> c.text(1).toBigDecimalOrNull()?.let { c.text(0) to it } }, i["other"].toBigDecimalOrNull() ?: BigDecimal.ZERO, i["total"].toBigDecimalOrNull(),
)

@Composable
internal fun ReceiptPage(item: ScanItem, onCash: ((ScanCash) -> Unit)?, onAgain: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bn = calBn
    val r = remember(item.info) { receiptOf(item) }
    val cat = item["cat"].ifEmpty { "bazaar" }
    var ask by remember { mutableStateOf("") }
    var line by remember { mutableStateOf(-1) }
    val keep = item["photo"] != "0"
    val people = item["people"].toIntOrNull() ?: 3
    fun put(vararg p: Pair<String, String>) = ScanStore.put(context, item.copy(info = item.info + p))
    KPage(t("Receipt", "রসিদ"), onBack, more = listOf(HeaderAction(t("Take again", "আবার তুলুন"), Ki.camera, onAgain), HeaderAction(t("Add a line", "একটা জিনিস যোগ করুন"), Ki.plus) { line = r.items.size }, HeaderAction(t("The text as it was read", "পুরো লেখা দেখুন"), Ki.text) { ask = "text" }, HeaderAction(t("Delete", "মুছুন"), Ki.bin) { onBack(); deleteSeen(context, listOf(seen(item))) })) {
        Gap(6.0)
        KCard(h = 14.0, v = 14.0) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.clip(RoundedCornerShape(14.dp)).background(if (WhiteLook.on) Color(0xFFEEF1F5) else Kc.field).clickable { ask = "photo" }.padding(11.dp)) { ReceiptPhoto(item) }
                Column(Modifier.weight(1f)) {
                    @Composable
                    fun part(name: String, value: String, arrow: Boolean = false, onClick: () -> Unit) {
                        Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 6.dp)) {
                            Tx(name, 12.0, color = Kc.muted, line = 17.0)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Tx(value, 14.5, 600, line = 21.0, lines = 1, modifier = Modifier.weight(1f, fill = false)); if (arrow) SvgIcon(Ki.down, 13.dp, Kc.ink, 2.4f) }
                        }
                        KLine()
                    }
                    part(t("Shop", "দোকান"), r.shop.ifEmpty { t("Write the shop", "দোকানের নাম লিখুন") }) { ask = "shop" }
                    part(t("Day", "তারিখ"), CalText.dateOnly(r.day ?: LocalDate.now(), bn)) { ask = "day" }
                    part(t("Category", "খাত"), CashCats.name(CashCats.find(emptyList(), cat), bn), true) { ask = "cat" }
                    Column(Modifier.fillMaxWidth().clickable { ask = "total" }.padding(top = 8.dp)) {
                        Tx(t("Total", "মোট"), 12.0, color = Kc.muted, line = 17.0)
                        val v = r.total?.let { money(it, bn) } ?: "?"
                        Mix(Bit(v, fit(v, 23.0, 110.0), 600), Bit(t(" Tk", " টাকা"), 14.0, 600), line = 31.0, ink = Kc.blue)
                    }
                }
            }
        }
        KCard(h = 15.0, v = 4.0) {
            r.items.forEachIndexed { i, (n, v) ->
                if (i > 0) KLine()
                Row(Modifier.fillMaxWidth().clickable { line = i }.padding(vertical = 10.5.dp), verticalAlignment = Alignment.CenterVertically) { Tx(n, 14.5, 500, line = 20.0, modifier = Modifier.weight(1f), lines = 2); Tx(money(v, bn), 15.0, 600, line = 20.0, lines = 1) }
            }
            if (r.other.signum() != 0) { KLine(); Row(Modifier.fillMaxWidth().padding(vertical = 10.5.dp)) { Tx(if (r.other.signum() > 0) t("VAT and charges", "ভ্যাট ও চার্জ") else t("Discount", "ছাড়"), 14.5, 500, Kc.muted, line = 20.0, modifier = Modifier.weight(1f)); Tx(money(r.other, bn), 15.0, 600, Kc.muted, line = 20.0) } }
            if (r.items.isNotEmpty()) KLine()
            val off = (r.total ?: BigDecimal.ZERO) - r.sum - r.other
            Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val good = r.fits
                SvgIcon(if (good) Ki.tick else Ki.warn, 17.dp, if (good) Kc.green else Kc.amber, 2.6f)
                Tx(
                    if (r.items.isEmpty()) t("The goods could not be read. Check the total.", "জিনিসগুলো পড়া যায়নি, মোট অঙ্কটা দেখে নিন")
                    else if (good) (if (bn) "${countWord(r.items.size)} যোগফল রসিদের সাথে মিলেছে" else "The ${r.items.size} prices add up to the total")
                    else if (bn) "যোগফলের সাথে ${money(off.abs(), true)} টাকার তফাত, একবার মেলান" else "It differs by ${money(off.abs(), false)} Tk, please check",
                    13.5, 600, if (good) Kc.green else Kc.amber, line = 19.0, modifier = Modifier.weight(1f),
                )
            }
        }
        KBtn(if (item["cash"] == "1") t("It is in the Cashbook", "ক্যাশবুকে লেখা আছে") else t("Write it in the Cashbook", "ক্যাশবুকে খরচ লিখুন"), Modifier.fillMaxWidth().padding(bottom = 12.dp), Si.cash) {
            val v = r.total
            if (v == null || v.signum() <= 0) ask = "total" else if (onCash != null) scope.launch {
                val photo = if (keep) withContext(Dispatchers.IO) { item.pages.firstOrNull()?.let { ScanStore.picture(context, it, 1400) }?.let { PhotoUtil.finishFit(it) } }.orEmpty() else ""
                put("cash" to "1")
                onCash(ScanCash(v, r.shop, r.day ?: LocalDate.now(), cat, photo, item.id))
            }
        }
        KCard(h = 14.0, v = 3.0) {
            KSwitchRow(t("Keep the picture with it", "রসিদের ছবি সাথে রাখুন"), t("Seen in the entry of the Cashbook", "ক্যাশবুকের লেনদেনে দেখা যাবে"), keep, line = false, icon = Ki.photo, ink = Kc.teal) { put("photo" to if (it) "" else "0") }
            val each = r.total?.divide(BigDecimal(people), 2, java.math.RoundingMode.HALF_UP)?.stripTrailingZeros()
            KRow(t("Share it between people", "কয়জনে ভাগ করুন"), if (each == null) "" else if (bn) "${dg(people, true)} জন হলে জনপ্রতি ${money(each, true)} টাকা" else "With $people people ${money(each, false)} Tk each", Ki.people, Kc.violet, onClick = { ask = "people" })
            val end = item["end"].toLongOrNull()
            KRow(t("End of the warranty", "ওয়ারেন্টির তারিখ"), if (end == null) t("You are reminded before it ends", "শেষ হওয়ার আগে মনে করিয়ে দেবে") else CalText.dateOnly(LocalDate.ofEpochDay(end), bn), Ki.shield, Kc.amber, onClick = { ask = "end" })
        }
        Tx(t("Compare the amount once before you save", "সেভ করার আগে টাকার অঙ্ক একবার মিলিয়ে নিন"), 12.5, color = Kc.muted, line = 18.0, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
    when (ask) {
        "shop" -> KAskText(t("Shop", "দোকান"), r.shop, "Daily Bazar", onClose = { ask = "" }) { put("shop" to it) }
        "total" -> KAskText(t("Total", "মোট টাকা"), "", r.total?.stripTrailingZeros()?.toPlainString() ?: "1035", keyboard = KeyboardType.Decimal, onClose = { ask = "" }) { v -> en(v).toBigDecimalOrNull()?.let { put("total" to it.toPlainString()) } }
        "day" -> CalDateDialog(r.day ?: LocalDate.now(), { ask = "" }) { put("day" to it.toEpochDay().toString()); ask = "" }
        "cat" -> CalDialog({ ask = "" }) { Tx(t("Category", "খাত"), 17.0, 600); Column(Modifier.fillMaxWidth()) { CashCats.first.filter { !it.income }.chunked(2).forEach { row -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { c -> Box(Modifier.weight(1f).padding(bottom = 8.dp).clip(RoundedCornerShape(12.dp)).background(if (c.id == cat) Kc.blueBg else Kc.field).clickable { put("cat" to c.id); ask = "" }.padding(horizontal = 12.dp, vertical = 9.dp)) { Tx(CashCats.name(c, bn), 14.0, if (c.id == cat) 600 else 500, if (c.id == cat) Kc.blueInk else Kc.ink, lines = 1) } }; if (row.size == 1) Box(Modifier.weight(1f)) } } } }
        "people" -> SplitAsk(r.total ?: BigDecimal.ZERO, people, r.shop, { ask = "" }) { put("people" to it.toString()) }
        "end" -> CalDateDialog(item["end"].toLongOrNull()?.let { LocalDate.ofEpochDay(it) } ?: (r.day ?: LocalDate.now()).plusYears(1), { ask = "" }) { d ->
            ask = ""
            put("end" to d.toEpochDay().toString())
            CalendarStore.ensure(context)
            val title = t("Warranty ends: ", "ওয়ারেন্টি শেষ: ") + r.shop
            CalendarStore.saveEvents(context, CalendarStore.events.filter { it.title != title } + newCalEvent(d).copy(title = title, minute = -1, remind = 10080))
            islamToast(context, t("In the calendar. You will be reminded a week before.", "ক্যালেন্ডারে রাখা হয়েছে, এক সপ্তাহ আগে মনে করিয়ে দেবে।"))
        }
        "text" -> CalDialog({ ask = "" }) { Tx(t("The text as it was read", "যা পড়া গেছে"), 17.0, 600); Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Kc.field).padding(12.dp)) { Tx(item.text, 13.0, line = 19.0) }; KBtn(t("Copy", "কপি"), Modifier.fillMaxWidth(), Ki.copy, height = 44, size = 14.5) { CodeDo.copy(context, item.text); ask = "" } }
        "photo" -> if (item.pages.isNotEmpty()) PageView(item, 0, { ask = "" }) { ask = "" } else ask = ""
    }
    if (line >= 0) LineAsk(r.items.getOrNull(line), { line = -1 }) { n ->
        val l = r.items.toMutableList()
        if (n == null) { if (line < l.size) l.removeAt(line) } else if (line < l.size) l[line] = n else l.add(n)
        put("items" to l.joinToString("\n") { SavedRow.row(it.first, it.second.toPlainString()) })
        line = -1
    }
}

/** "চারটির" for small numbers, as it is said. */
private fun countWord(n: Int): String = listOf("", "একটির", "দুটির", "তিনটির", "চারটির", "পাঁচটির", "ছয়টির", "সাতটির", "আটটির", "নয়টির", "দশটির").getOrNull(n) ?: (dg(n, true) + "টির")

@Composable
private fun ReceiptPhoto(item: ScanItem) {
    val b = rememberPage(item.pages.firstOrNull(), PageClean.ORIGINAL, 700)
    if (b == null) { ReceiptPicture(Modifier.size(width = 112.dp, height = 172.dp)); return }
    val mark = item["mark"].split(',').mapNotNull { it.toIntOrNull() }
    val k = minOf(112f / b.width, 172f / b.height)
    Box(Modifier.size(width = 112.dp, height = 172.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(width = (b.width * k).dp, height = (b.height * k).dp).clip(RoundedCornerShape(4.dp))) {
            Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            if (mark.size == 2) Canvas(Modifier.fillMaxSize()) { val y = mark[0] / 1000f * size.height - 2.dp.toPx(); val h = (mark[1] - mark[0]) / 1000f * size.height + 4.dp.toPx(); drawRoundRect(Color(0x3D2F6FDB), Offset(2.dp.toPx(), y), Size(size.width - 4.dp.toPx(), h), CornerRadius(4.dp.toPx())) }
        }
    }
}

@Composable
private fun LineAsk(now: Pair<String, BigDecimal>?, onClose: () -> Unit, onDone: (Pair<String, BigDecimal>?) -> Unit) {
    var n by remember { mutableStateOf(now?.first.orEmpty()) }
    var v by remember { mutableStateOf(now?.second?.stripTrailingZeros()?.toPlainString().orEmpty()) }
    CalDialog(onClose) {
        Tx(if (now == null) t("Add a line", "একটা জিনিস যোগ") else t("Correct the line", "লাইনটা ঠিক করুন"), 17.0, 600)
        KField(t("Name", "নাম"), n, t("Rice 5 kg", "চাল ৫ কেজি"), Modifier.fillMaxWidth()) { n = it.take(80) }
        KField(t("Amount", "টাকা"), v, "370", Modifier.fillMaxWidth(), KeyboardType.Decimal, unit = t("Tk", "টাকা")) { v = it }
        KTwo(gap = 0.0, a = { if (now == null) KBtn(t("Cancel", "বাতিল"), it, white = true, height = 44, size = 14.5, onClick = onClose) else KBtn(t("Remove", "বাদ দিন"), it, Ki.bin, height = 44, size = 14.5, ink = Kc.red, fill = Kc.redBg) { onDone(null) } },
            b = { KBtn(t("Done", "ঠিক আছে"), it, height = 44, size = 14.5) { val a = en(v).toBigDecimalOrNull(); if (a != null && n.isNotBlank()) onDone(n.trim() to a) } })
    }
}

@Composable
private fun SplitAsk(total: BigDecimal, start: Int, shop: String, onClose: () -> Unit, onPeople: (Int) -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    var n by remember { mutableStateOf(start) }
    val each = total.divide(BigDecimal(n), 2, java.math.RoundingMode.HALF_UP).stripTrailingZeros()
    CalDialog({ onPeople(n); onClose() }) {
        Tx(t("Share it between people", "কয়জনে ভাগ করুন"), 17.0, 600)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Tx(t("People", "কয়জন"), 14.5, 500, modifier = Modifier.weight(1f)); KStep(dg(n, bn), { if (n > 1) n-- }, { if (n < 200) n++ }) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Tx(t("Each pays", "জনপ্রতি"), 14.5, 500, modifier = Modifier.weight(1f)); Tx(money(each, bn) + t(" Tk", " টাকা"), 20.0, 600, Kc.blue) }
        KTwo(gap = 0.0, a = { KBtn(t("Close", "বন্ধ"), it, white = true, height = 44, size = 14.5) { onPeople(n); onClose() } }, b = {
            KBtn(t("Send", "জানিয়ে দিন"), it, Ki.share, height = 44, size = 14.5) { onPeople(n); shareText(context, if (bn) "$shop: মোট ${money(total, true)} টাকা, ${dg(n, true)} জনে জনপ্রতি ${money(each, true)} টাকা" else "$shop: total ${money(total, false)} Tk, $n people, ${money(each, false)} Tk each"); onClose() }
        })
    }
}

// ---- copy of an ID card (L7) ----

private val PURPOSES: List<Pair<String, String>> = listOf("SIM card" to "সিম কেনা", "Bank" to "ব্যাংক", "Job" to "চাকরি", "House rent" to "বাসা ভাড়া")
/** The words over the copy: what it is for and the day. */
internal fun purpose(at: Int, own: String, day: LocalDate, bn: Boolean): String {
    val d = dg(day.dayOfMonth, bn) + "/" + dg(day.monthValue, bn) + "/" + dg(day.year, bn)
    val what = if (at < 0) own else if (bn) listOf("সিম কেনার", "ব্যাংকের কাজের", "চাকরির আবেদনের", "বাসা ভাড়ার")[at.coerceIn(0, 3)] else listOf("buying a SIM card", "the bank", "a job application", "renting a house")[at.coerceIn(0, 3)]
    return if (at < 0 && own.isBlank()) "" else if (bn) (if (at < 0) "$own $d" else "শুধু $what জন্য $d") else if (at < 0) "$own $d" else "Only for $what $d"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CardPage(item: ScanItem, onAgain: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bn = calBn
    val gate = rememberPinGate()
    var ask by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val mark = item["mark"] != "0"
    val at = item["for"].toIntOrNull() ?: 0
    val words = purpose(at, item["own"], CodeDo.dayOf(item.at), bn)
    fun put(vararg p: Pair<String, String>) = ScanStore.put(context, item.copy(info = item.info + p))
    val ready = item.copy(info = item.info + ("words" to words))
    // The finished page in small
    var face by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item.pages.map { it.file to it.turn }, item.colour, mark, words) { face = if (item.pages.isEmpty()) null else withContext(Dispatchers.IO) { try { ScanStore.cardPage(context, ready, 1100) } catch (ex: OutOfMemoryError) { null } } }
    fun file(run: suspend (ByteArray) -> Unit) { if (!busy) { busy = true; scope.launch { try { run(withContext(Dispatchers.Default) { ScanStore.pdf(context, ready, 0) }) } finally { busy = false } } } }
    KPage(t("Copy of an ID card", "আইডি কার্ডের কপি"), onBack, more = listOf(
        HeaderAction(t("Print", "প্রিন্ট"), Ki.print) { file { d -> PrintKit.print(context, "ID copy", d, 1) } }, HeaderAction(t("Change the two sides", "সামনে-পেছনে বদলান"), Ki.swap) { ScanStore.put(context, item.copy(pages = item.pages.reversed())) },
        HeaderAction(if (item.colour == PageClean.ORIGINAL) t("Brighter paper", "ঝকঝকে করুন") else t("Colours as they are", "আসল রং রাখুন"), Qi.drop) { ScanStore.put(context, item.copy(colour = if (item.colour == PageClean.ORIGINAL) PageClean.BRIGHT else PageClean.ORIGINAL)) }, HeaderAction(t("Delete", "মুছুন"), Ki.bin) { onBack(); deleteSeen(context, listOf(seen(item))) },
    )) {
        Gap(6.0)
        KCard(h = 12.0, v = 12.0) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (WhiteLook.on) Color(0xFFEEF1F5) else Kc.field).padding(vertical = 15.dp), contentAlignment = Alignment.Center) {
                val f = face
                if (f == null) CardPicture(if (mark) words else "", Modifier.size(width = 196.dp, height = 277.dp)) else Image(f.asImageBitmap(), null, Modifier.size(width = 196.dp, height = 277.dp).shadow(5.dp, RoundedCornerShape(3.dp)), contentScale = ContentScale.Fit)
            }
            Row(Modifier.fillMaxWidth().padding(start = 3.dp, end = 3.dp, top = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Tx(if (item.pages.size == 1) t("One side so far, take the other one", "এক পিঠ আছে, অন্য পিঠ তুলুন") else t("Both sides on one A4 page, in real size", "দুই পিঠ এক A4 পাতায়, আসল মাপে"), 13.0, color = Kc.muted, modifier = Modifier.weight(1f), lines = 1)
                Tx(if (item.pages.size == 1) t("Other side", "অন্য পিঠ") else t("Take again", "আবার তুলুন"), 13.0, 600, Kc.blue, Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onAgain), lines = 1)
            }
        }
        KCard(h = 15.0, v = 13.0) {
            Row(Modifier.fillMaxWidth().clickable { put("mark" to if (mark) "0" else "") }, verticalAlignment = Alignment.CenterVertically) { Tx(t("Words over the copy", "কপির ওপরে লেখা"), 14.5, 600, modifier = Modifier.weight(1f)); SettingSwitch(mark) }
            Tx(t("With its purpose written on it, the copy is hard to use for anything else", "কী কাজে দিচ্ছেন তা লেখা থাকলে অন্য কাজে চালানো কঠিন"), 12.5, color = Kc.muted, line = 18.0, modifier = Modifier.padding(top = 3.dp, bottom = 11.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                (PURPOSES.map { if (bn) it.second else it.first } + (if (at < 0 && item["own"].isNotBlank()) item["own"].take(24) else t("Own words", "নিজে লিখুন"))).forEachIndexed { i, n ->
                    val on = mark && (if (i < 4) at == i else at < 0)
                    Box(Modifier.height(35.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Kc.blueBg else Kc.field).clickable { if (i < 4) put("for" to i.toString(), "mark" to "") else ask = true }.padding(horizontal = 13.dp), contentAlignment = Alignment.Center) { Tx(n, 13.0, if (on) 600 else 500, if (on) Kc.blueInk else Kc.ink, lines = 1) }
                }
            }
        }
        KCard(h = 14.0, v = 3.0) { KSwitchRow(t("Keep it locked", "তালা দিয়ে রাখুন"), t("Opens only with a finger, face or PIN", "আঙুলের ছাপ বা পিন ছাড়া খুলবে না"), item.locked, line = false, icon = Ki.lock, ink = Kc.violet) { on -> gate.require(hard = false, say = t("Unlock to change this", "বদলাতে আনলক করুন")) { ScanStore.put(context, item.copy(locked = on)) } } }
        KTwo(gap = 4.0, a = { KBtn(t("Save PDF", "PDF সেভ"), it, Ki.save) { file { d -> if (ExportKit.saveToDownloads(context, "ID copy", ExportFormat.PDF, d)) islamToast(context, t("Saved in Downloads/OneMate. Others can open files there.", "Downloads/OneMate-এ রাখা হয়েছে। সেখানকার ফাইল অন্যরাও খুলতে পারে।")) } } }, b = { KBtn(t("Share", "শেয়ার"), it, Ki.share, white = true) { file { d -> ExportKit.share(context, "ID copy", ExportFormat.PDF, d) } } })
    }
    PinGateDialogs(gate)
    if (ask) KAskText(t("Words over the copy", "কপির ওপরে যা লেখা থাকবে"), item["own"], t("Only for the school admission", "শুধু স্কুলে ভর্তির জন্য"), max = 50, onClose = { ask = false }) { put("own" to it, "for" to "-1", "mark" to "") }
}

// ---- shared tools ----

/** The voice of the phone. */
internal class Speaker(private val context: Context) {
    var on by mutableStateOf(false)
        private set
    private var engine: android.speech.tts.TextToSpeech? = null
    private fun speak(t0: android.speech.tts.TextToSpeech, text: String) {
        val bangla = text.count { it in 'ঀ'..'৿' } * 3 > text.length
        val want = if (bangla) listOf(java.util.Locale("bn", "BD"), java.util.Locale("bn", "IN"), java.util.Locale("bn")) else listOf(java.util.Locale.US)
        if (want.none { t0.setLanguage(it) >= android.speech.tts.TextToSpeech.LANG_AVAILABLE }) { islamToast(context, if (bangla) t("This phone has no Bangla voice. Add it in the phone's text-to-speech settings.", "এই ফোনে বাংলা কণ্ঠ নেই। ফোনের Text-to-speech সেটিংস থেকে বাংলা নামিয়ে নিন।") else t("This phone has no voice for this language.", "এই ভাষার কণ্ঠ ফোনে নেই।")); return }
        t0.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { if (id == "last") on = false }
            @Deprecated("Deprecated in Java") override fun onError(id: String?) { on = false }
        })
        // The voice takes only some thousand letters at a time
        val parts = text.split(Regex("(?<=[।.?!\\n])")).fold(ArrayList<String>()) { a, s -> if (a.isNotEmpty() && a.last().length + s.length < 600) a[a.size - 1] = a.last() + s else a.add(s); a }.filter { it.isNotBlank() }
        parts.forEachIndexed { i, s -> t0.speak(s, if (i == 0) android.speech.tts.TextToSpeech.QUEUE_FLUSH else android.speech.tts.TextToSpeech.QUEUE_ADD, null, if (i == parts.size - 1) "last" else "p$i") }
        on = parts.isNotEmpty()
    }
    fun say(text: String) {
        val now = engine
        if (now != null) speak(now, text) else {
            var made: android.speech.tts.TextToSpeech? = null
            made = android.speech.tts.TextToSpeech(context.applicationContext) { s -> if (s == android.speech.tts.TextToSpeech.SUCCESS) made?.let { speak(it, text) } else islamToast(context, t("The voice of the phone could not be started.", "ফোনের কণ্ঠ চালু করা যায়নি।")) }
            engine = made
        }
    }
    fun stop() { engine?.stop(); on = false }
    fun close() { engine?.shutdown(); engine = null; on = false }
}
@Composable
internal fun rememberSpeaker(): Speaker { val context = LocalContext.current; val s = remember { Speaker(context) }; DisposableEffect(Unit) { onDispose { s.close() } }; return s }

/** Frames a part of a picture: a corner is pulled to make it larger or smaller, the inside to move it. */
@Composable
internal fun CropDialog(picture: Bitmap, title: String, word: String, onClose: () -> Unit, onDone: (Bitmap) -> Unit) {
    var x1 by remember { mutableStateOf(0.06f) }
    var y1 by remember { mutableStateOf(0.06f) }
    var x2 by remember { mutableStateOf(0.94f) }
    var y2 by remember { mutableStateOf(0.94f) }
    // Which part the finger holds: 0 to 3 a corner, 4 the whole frame
    var grip by remember { mutableStateOf(-1) }
    CalDialog(onClose) {
        Tx(title, 15.5, 600)
        Box(Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(12.dp)).background(Kc.field)) {
            Image(picture.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            val pw = picture.width.toFloat()
            val ph = picture.height.toFloat()
            Canvas(Modifier.fillMaxSize().pointerInput(picture) {
                fun area(): FloatArray { val k = minOf(size.width / pw, size.height / ph); return floatArrayOf((size.width - pw * k) / 2f, (size.height - ph * k) / 2f, pw * k, ph * k) }
                detectDragGestures(
                    onDragStart = { at -> val a = area(); val near = listOf(x1 to y1, x2 to y1, x1 to y2, x2 to y2).map { (x, y) -> (Offset(a[0] + x * a[2], a[1] + y * a[3]) - at).getDistance() }.withIndex().minByOrNull { it.value }; grip = if (near != null && near.value < 36.dp.toPx()) near.index else 4 },
                    onDragEnd = { grip = -1 }, onDragCancel = { grip = -1 },
                ) { change, d ->
                    change.consume()
                    val a = area()
                    val dx = d.x / a[2]
                    val dy = d.y / a[3]
                    val least = 0.06f
                    when (grip) {
                        0 -> { x1 = (x1 + dx).coerceIn(0f, x2 - least); y1 = (y1 + dy).coerceIn(0f, y2 - least) }
                        1 -> { x2 = (x2 + dx).coerceIn(x1 + least, 1f); y1 = (y1 + dy).coerceIn(0f, y2 - least) }
                        2 -> { x1 = (x1 + dx).coerceIn(0f, x2 - least); y2 = (y2 + dy).coerceIn(y1 + least, 1f) }
                        3 -> { x2 = (x2 + dx).coerceIn(x1 + least, 1f); y2 = (y2 + dy).coerceIn(y1 + least, 1f) }
                        4 -> { val mx = dx.coerceIn(-x1, 1f - x2); val my = dy.coerceIn(-y1, 1f - y2); x1 += mx; x2 += mx; y1 += my; y2 += my }
                    }
                }
            }) {
                val k = minOf(size.width / pw, size.height / ph)
                val w = pw * k
                val h = ph * k
                val ox = (size.width - w) / 2f
                val oy = (size.height - h) / 2f
                val l = ox + x1 * w
                val u = oy + y1 * h
                val r = ox + x2 * w
                val b = oy + y2 * h
                val shade = Color(0x73000000)
                drawRect(shade, Offset(ox, oy), Size(w, u - oy)); drawRect(shade, Offset(ox, b), Size(w, oy + h - b)); drawRect(shade, Offset(ox, u), Size(l - ox, b - u)); drawRect(shade, Offset(r, u), Size(ox + w - r, b - u))
                for (c in listOf(Offset(l, u), Offset(r, u), Offset(l, b), Offset(r, b))) { drawCircle(Color(0xFF4D8DF7), 9.dp.toPx(), c); drawCircle(Color.White, 6.5.dp.toPx(), c) }
            }
        }
        KTwo(gap = 0.0, a = { KBtn(t("Cancel", "বাতিল"), it, white = true, height = 44, size = 14.5, onClick = onClose) }, b = {
            KBtn(word, it, Si.crop, height = 44, size = 14.5) {
                val x = (x1 * picture.width).toInt().coerceIn(0, picture.width - 1)
                val y = (y1 * picture.height).toInt().coerceIn(0, picture.height - 1)
                onDone(Bitmap.createBitmap(picture, x, y, ((x2 - x1) * picture.width).toInt().coerceIn(1, picture.width - x), ((y2 - y1) * picture.height).toInt().coerceIn(1, picture.height - y)))
            }
        })
    }
}
