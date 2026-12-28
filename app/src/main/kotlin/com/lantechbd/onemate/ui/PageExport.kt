package com.lantechbd.onemate.ui

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.coroutines.resume
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine

/** Reports the place (window pixels) and size of the node it is on. */
internal fun Modifier.placedInWindow(onPlaced: (androidx.compose.ui.geometry.Offset, Float, Float) -> Unit): Modifier =
    this.onGloballyPositioned { onPlaced(it.positionInWindow(), it.size.width.toFloat(), it.size.height.toFloat()) }

/** v0.1.255: where the whole tool page and its scrolling body sit in the window, in pixels (set by the page). */
internal class PageProbe {
    var page: Rect = Rect.Zero
    var body: Rect = Rect.Zero
    /** Window y of the top of the block under the fixed rows (the chips); the rows above it are kept in every export. */
    var lead: Float = 0f
}

/** v0.1.260: one numbered section heading of a page, with its place (window y) as last seen. */
internal class SectionMark(val number: String) {
    var title: String = ""
    var y: Float = 0f
}

/** v0.1.260: the numbered sections of a page and the ones chosen for the export (null = all). */
internal class SectionSink {
    val marks = androidx.compose.runtime.mutableStateListOf<SectionMark>()
    var picked by mutableStateOf<Set<String>?>(null)
    /** v0.1.411: the name of the part above the first numbered heading (null = "Inputs and answer"). */
    var firstTitle: String? = null
    fun sorted(): List<SectionMark> = marks.sortedBy { it.y }
}

internal val LocalSectionSink = androidx.compose.runtime.compositionLocalOf<SectionSink?> { null }

/** The key of the part above the first numbered heading (inputs and answer); the headings use their own numbers. */
internal const val INPUTS_SECTION = "\u09E7"

/** v0.1.411: a mark with no heading where the last numbered section ends (the rest of the page belongs to no section). */
internal const val END_SECTION = "end"

/** One piece of text found on the page, with its place in the stitched page picture. */
internal class ShotText(val x: Float, val y: Float, val h: Float, val text: String)

/** The whole page as one picture, and the texts found on it (for the editable PDF). */
internal class PageShot(val bmp: Bitmap, val texts: List<ShotText>)

/** The four ways to export a page. */
internal enum class PageKind { PDF_PICTURE, PDF_TEXT, PNG, JPG }

/** Picture pixels kept for one page picture; a very long page is made smaller to stay inside the phone memory. */
private const val MAX_PIXELS = 24_000_000f

private suspend fun grab(context: Context): Bitmap? = suspendCancellableCoroutine { cont ->
    captureScreen(context) { b -> if (cont.isActive) cont.resume(b) }
}

/** Every text on the screen that is fully inside its scroll area, found through the accessibility tree of Compose. */
@OptIn(InternalComposeUiApi::class)
private fun readNodes(activity: Activity): List<Pair<Rect, String>> {
    val out = ArrayList<Pair<Rect, String>>()
    fun findRoot(v: View): RootForTest? {
        if (v is RootForTest) return v
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) {
                val r = findRoot(v.getChildAt(i))
                if (r != null) return r
            }
        }
        return null
    }
    val root = findRoot(activity.window.decorView)?.semanticsOwner?.unmergedRootSemanticsNode ?: return out
    fun walk(n: SemanticsNode) {
        val texts = n.config.getOrNull(SemanticsProperties.Text)
        if (texts != null) {
            val s = texts.joinToString(" ") { it.text }.trim()
            val b = n.boundsInWindow
            // A text cut by its scroll area is skipped here; the next overlapping frame sees it whole
            if (s.isNotEmpty() && b.width > 0f && b.height >= n.size.height - 2f) out.add(Pair(b, s))
        }
        n.children.forEach { walk(it) }
    }
    walk(root)
    return out
}

/**
 * Takes the whole page as one picture: the part above the scrolling body (header, inputs) once, the body by scrolling it
 * in steps and joining the screen pictures, then the part below the body. The scroll place is put back afterwards.
 * Returns null when the phone gives no screen picture.
 */
internal suspend fun capturePage(context: Context, scroll: ScrollState?, probe: PageProbe, wantTexts: Boolean, sink: SectionSink? = null): PageShot? {
    val activity = activityOf(context) ?: return null
    val page = probe.page
    // A page whose body does not scroll is taken as one screen picture (the body is an empty strip at the bottom)
    val body = if (scroll == null) Rect(page.left, page.bottom, page.right, page.bottom) else probe.body
    if (page.height < 40f) return null
    if (scroll != null && (body.height < 40f || page.height < body.height)) return null
    val saved = scroll?.value ?: 0
    scroll?.scrollTo(0)
    delay(260)
    val first = grab(context) ?: return null
    val w = first.width
    val top = page.top.toInt().coerceAtLeast(0)
    val bTop = body.top.toInt().coerceIn(top, first.height)
    val bBottom = body.bottom.toInt().coerceIn(bTop + 1, first.height)
    val pBottom = page.bottom.toInt().coerceIn(bBottom, first.height)
    val h = bBottom - bTop
    val topH = bTop - top
    val botH = pBottom - bBottom
    val max = scroll?.maxValue ?: 0
    val totalH = topH + max + h + botH
    // v0.1.260: the places of the numbered headings inside the body, seen at the top of the page
    val picked = sink?.picked
    val sortedMarks = if (picked != null && sink != null) sink.sorted() else emptyList()
    val markY = sortedMarks.map { (it.y - body.top).toInt().coerceIn(0, max + h) }
    var f = 1f
    if (w.toFloat() * totalH > MAX_PIXELS) f = Math.sqrt((MAX_PIXELS / (w.toFloat() * totalH)).toDouble()).toFloat()
    val outW = Math.max(1, (w * f).toInt())
    val outH = Math.max(1, (totalH * f).toInt())
    val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    fun put(src: Bitmap, sy0: Int, sy1: Int, dy: Int) {
        if (sy1 <= sy0) return
        val s = android.graphics.Rect(0, sy0, w, sy1)
        val d = android.graphics.RectF(0f, dy * f, outW.toFloat(), (dy + (sy1 - sy0)) * f)
        canvas.drawBitmap(src, s, d, paint)
    }
    put(first, top, bTop, 0)
    put(first, bBottom, pBottom, topH + max + h)

    val seen = HashSet<String>()
    val texts = ArrayList<ShotText>()
    fun collect(sNow: Int, firstFrame: Boolean) {
        if (!wantTexts) return
        for ((b, s) in readNodes(activity)) {
            if (b.top < page.top - 1f || b.bottom > page.bottom + 1f) continue
            val y: Float
            if (b.bottom <= body.top + 1f) {
                if (!firstFrame) continue
                y = b.top - page.top
            } else if (b.top >= body.bottom - 1f) {
                if (!firstFrame) continue
                y = (topH + max + h).toFloat() + (b.top - body.bottom)
            } else if (b.top >= body.top - 1f && b.bottom <= body.bottom + 1f) {
                y = (topH + sNow).toFloat() + (b.top - body.top)
            } else continue
            val key = (y / 3f).toInt().toString() + "|" + (b.left / 3f).toInt() + "|" + s
            if (seen.add(key)) texts.add(ShotText(b.left, y, b.height, s))
        }
    }

    var drawn = 0
    var frame = first
    var failed = false
    val step = Math.max(1, (h * 0.8f).toInt())
    var firstFrame = true
    while (true) {
        val sNow = scroll?.value ?: 0
        val from = Math.max(0, drawn - sNow)
        put(frame, bTop + from, bBottom, topH + drawn)
        drawn = sNow + h
        collect(sNow, firstFrame)
        firstFrame = false
        if (sNow >= max) break
        scroll?.scrollTo(Math.min(sNow + step, max))
        delay(260)
        if (frame !== first) frame.recycle()
        val next = grab(context)
        if (next == null) { failed = true; break }
        frame = next
    }
    if (frame !== first) frame.recycle()
    first.recycle()
    scroll?.scrollTo(saved)
    if (failed) { out.recycle(); return null }
    if (picked != null && sortedMarks.isNotEmpty()) {
        val cropped = cropSections(out, f, texts, picked, sortedMarks, markY, (probe.lead - page.top).toInt().coerceIn(0, topH), topH, max + h, botH)
        if (cropped != null) { out.recycle(); return cropped }
    }
    return PageShot(out, texts)
}

/**
 * v0.1.260: keeps the fixed rows at the top and only the chosen sections of the page picture (cut in the stitched picture
 * at the places of the numbered headings). Section "1" is the chips, inputs and answer above the first heading.
 * All distances are in unscaled pixels; [f] is the scale of [src]. Returns null when nothing is left to keep.
 */
private fun cropSections(
    src: Bitmap, f: Float, texts: List<ShotText>, picked: Set<String>, marks: List<SectionMark>, markY: List<Int>,
    head: Int, topH: Int, contentH: Int, botH: Int,
): PageShot? {
    val segs = ArrayList<IntArray>()
    segs.add(intArrayOf(0, head))
    val firstContent = markY.firstOrNull() ?: contentH
    if (INPUTS_SECTION in picked) segs.add(intArrayOf(head, topH + firstContent))
    marks.forEachIndexed { i, m ->
        if (m.number in picked) {
            val a = markY[i]
            val b = if (i + 1 < marks.size) markY[i + 1] else contentH
            segs.add(intArrayOf(topH + a, topH + b))
        }
    }
    if (INPUTS_SECTION in picked && botH > 0) segs.add(intArrayOf(topH + contentH, topH + contentH + botH))
    val kept = segs.filter { it[1] > it[0] }
    if (kept.size < 2) return null
    val total = kept.sumOf { it[1] - it[0] }
    val outH = Math.max(1, (total * f).toInt())
    val out = Bitmap.createBitmap(src.width, outH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    var dst = 0
    val moved = ArrayList<ShotText>()
    for (seg in kept) {
        val len = seg[1] - seg[0]
        val s = android.graphics.Rect(0, (seg[0] * f).toInt(), src.width, Math.min(src.height, (seg[1] * f).toInt()))
        val d = android.graphics.RectF(0f, dst * f, src.width.toFloat(), (dst + len) * f)
        canvas.drawBitmap(src, s, d, paint)
        for (t in texts) if (t.y >= seg[0] && t.y < seg[1]) moved.add(ShotText(t.x, t.y - seg[0] + dst, t.h, t.text))
        dst += len
    }
    return PageShot(out, moved)
}

/** The picture made larger for the optional 4K size (3840 px wide); the memory limit may stop it earlier on a long page. */
private fun enlarge4k(src: Bitmap): Bitmap {
    var factor = 3840f / src.width
    val area = src.width.toFloat() * src.height
    val cap = Math.sqrt((MAX_PIXELS / area).toDouble()).toFloat()
    factor = Math.min(factor, cap)
    if (factor <= 1.05f) return src
    return Bitmap.createScaledBitmap(src, (src.width * factor).toInt(), (src.height * factor).toInt(), true)
}

private fun pictureBytes(bmp: Bitmap, jpg: Boolean): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    if (jpg) bmp.compress(Bitmap.CompressFormat.JPEG, 95, out) else bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
    return out.toByteArray()
}

/** A4 pages, each carrying a slice of the page picture exactly as it looks in the app. */
private fun picturePdf(bmp: Bitmap, background: Int): ByteArray {
    val doc = PdfDocument()
    val pageW = 595
    val pageH = 842
    val scale = pageW.toFloat() / bmp.width
    val slicePx = Math.max(1, (pageH / scale).toInt())
    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    var y = 0
    var n = 1
    val keep = ArrayList<Bitmap>()
    while (y < bmp.height) {
        val len = Math.min(slicePx, bmp.height - y)
        val slice = Bitmap.createBitmap(bmp, 0, y, bmp.width, len)
        keep.add(slice)
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, n).create())
        page.canvas.drawColor(background)
        page.canvas.drawBitmap(slice, null, android.graphics.RectF(0f, 0f, pageW.toFloat(), len * scale), paint)
        doc.finishPage(page)
        y += len
        n++
    }
    val out = java.io.ByteArrayOutputStream()
    doc.writeTo(out)
    doc.close()
    keep.forEach { it.recycle() }
    return out.toByteArray()
}

/** A4 pages with the texts of the page as real, selectable text (picture parts such as the resistor and graphs are not in it). */
private fun textPdf(texts: List<ShotText>, title: String): ByteArray {
    val doc = PdfDocument()
    val pageW = 595
    val pageH = 842
    val margin = 40
    val width = pageW - 2 * margin
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK; textSize = 10.5f }
    val bold = TextPaint(paint).apply { textSize = 15f; isFakeBoldText = true }
    val small = TextPaint(paint).apply { textSize = 9f; color = android.graphics.Color.DKGRAY }
    // Group the pieces into lines: the same height band is one line, left to right
    val sorted = texts.sortedWith(compareBy({ it.y }, { it.x }))
    val lines = ArrayList<String>()
    var cur = ArrayList<ShotText>()
    var curY = -1000f
    fun flush() {
        if (cur.isNotEmpty()) lines.add(cur.sortedBy { it.x }.joinToString("   ") { it.text })
        cur = ArrayList()
    }
    for (s in sorted) {
        if (cur.isNotEmpty() && Math.abs(s.y - curY) > Math.max(8f, s.h * 0.5f)) flush()
        if (cur.isEmpty()) curY = s.y
        cur.add(s)
    }
    flush()
    var pageNo = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create())
    var cursor = margin.toFloat()
    fun draw(text: String, p: TextPaint, gap: Float) {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, p, width).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
        if (cursor + layout.height > pageH - margin) {
            doc.finishPage(page)
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create())
            cursor = margin.toFloat()
        }
        page.canvas.save()
        page.canvas.translate(margin.toFloat(), cursor)
        layout.draw(page.canvas)
        page.canvas.restore()
        cursor += layout.height + gap
    }
    draw("OneMate · " + title, bold, 4f)
    draw(java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date()), small, 12f)
    for (line in lines) draw(line, paint, 3f)
    doc.finishPage(page)
    val out = java.io.ByteArrayOutputStream()
    doc.writeTo(out)
    doc.close()
    return out.toByteArray()
}

/**
 * The whole export: takes the page picture, makes the file of [kind] and saves it in Downloads/OneMate or opens the share sheet.
 * [prepare] opens folded cards and closes the keypad before the picture; [restore] puts them back.
 */
internal suspend fun runPageExport(
    context: Context, scroll: ScrollState?, probe: PageProbe, title: String, kind: PageKind, big: Boolean, share: Boolean,
    prepare: () -> Unit, restore: () -> Unit, sink: SectionSink? = null,
) {
    prepare()
    delay(320)
    val shot = try { capturePage(context, scroll, probe, kind == PageKind.PDF_TEXT, sink) } catch (e: Exception) { null } catch (e: OutOfMemoryError) { null }
    restore()
    if (shot == null) {
        Toast.makeText(context, t("The page picture could not be taken.", "পেজের ছবি তোলা যায়নি।"), Toast.LENGTH_LONG).show()
        return
    }
    try {
        val format: ExportFormat
        val data: ByteArray
        when (kind) {
            PageKind.PNG, PageKind.JPG -> {
                val sized = if (big) enlarge4k(shot.bmp) else shot.bmp
                format = if (kind == PageKind.JPG) ExportFormat.JPG else ExportFormat.PNG
                data = pictureBytes(sized, kind == PageKind.JPG)
                if (sized !== shot.bmp) sized.recycle()
            }
            PageKind.PDF_PICTURE -> {
                format = ExportFormat.PDF
                data = picturePdf(shot.bmp, GColors.Background.toArgb())
            }
            PageKind.PDF_TEXT -> {
                format = ExportFormat.PDF
                data = textPdf(shot.texts, title)
            }
        }
        shot.bmp.recycle()
        if (share) ExportKit.share(context, title, format, data)
        else {
            val ok = ExportKit.saveToDownloads(context, title, format, data)
            if (ok) Toast.makeText(context, t("Saved in Downloads/OneMate", "Downloads/OneMate-এ রাখা হয়েছে"), Toast.LENGTH_SHORT).show()
            else Toast.makeText(context, t("Could not save the file. Try Share.", "ফাইল রাখা যায়নি। শেয়ার চেষ্টা করুন।"), Toast.LENGTH_SHORT).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, t("The file could not be made.", "ফাইল বানানো যায়নি।"), Toast.LENGTH_LONG).show()
    } catch (e: OutOfMemoryError) {
        Toast.makeText(context, t("The page is too long for this phone's memory.", "পেজটি এই ফোনের মেমরির জন্য বেশি লম্বা।"), Toast.LENGTH_LONG).show()
    }
}

/** The small download icon of the header (same look as the warning icon box beside it). */
@Composable
internal fun ExportButton(onClick: () -> Unit) {
    Box(
        Modifier.size(width = 44.dp, height = 40.dp).clip(RoundedCornerShape(14.dp)).background(GColors.Surface).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        SvgIcon(listOf("M12 4v11", "M7 11l5 5 5-5", "M5 20h14"), 22.dp, WhiteLook.Accent, if (WhiteLook.on) 1.8f else 2.2f)
    }
}

/** v0.1.317: the four-square icon that opens the list of pages; same box as [ExportButton]. */
@Composable
internal fun PagesButton(onClick: () -> Unit) {
    Box(
        Modifier.size(width = 44.dp, height = 40.dp).clip(RoundedCornerShape(14.dp)).background(GColors.Surface).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // v0.1.449: the page list is black in the light look (blue four squares are kept for the menu of all modes)
        SvgIcon(listOf("M4 4h6v6H4z", "M14 4h6v6h-6z", "M4 14h6v6H4z", "M14 14h6v6h-6z"), 22.dp, if (WhiteLook.on) GColors.TextPrimary else WhiteLook.Accent, if (WhiteLook.on) 1.8f else 2f)
    }
}

/** The bottom sheet with the four export choices; [onGo] gets the choice, the "open folded cards" and "4K" ticks, and Share or Save. */
@Composable
internal fun PageExportSheet(canExpand: Boolean, onDismiss: () -> Unit, sink: SectionSink? = null, onGo: (PageKind, Boolean, Boolean, Boolean) -> Unit) {
    // Every export starts with all sections
    androidx.compose.runtime.LaunchedEffect(Unit) { sink?.picked = null }
    var sel by remember { mutableStateOf(PageKind.PDF_PICTURE) }
    var expand by remember { mutableStateOf(true) }
    var big by remember { mutableStateOf(false) }
    val none = remember { MutableInteractionSource() }
    val context = androidx.compose.ui.platform.LocalContext.current
    // v0.1.411 (sample E168): the light look has white boxes with a soft shadow; the chosen kind stays soft blue
    val light = WhiteLook.on
    // Save or Share; with no section chosen nothing is made
    fun go(share: Boolean) {
        if (sink?.picked?.isEmpty() == true) {
            Toast.makeText(context, t("Choose at least one section", "অন্তত একটা সেকশন বাছুন"), Toast.LENGTH_SHORT).show()
            return
        }
        onGo(sel, expand && canExpand, big, share)
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable(interactionSource = none, indication = null, onClick = onDismiss)) {
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(GColors.Surface).blockTaps().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(44.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(GColors.TextSecondary.copy(alpha = 0.4f)))
                BasicText(t("Export whole page", "পুরো পেজ এক্সপোর্ট"), style = exStyle(17, GColors.TextPrimary, FontWeight.Bold))
                BasicText(t("From the top to the last step, all together", "হোম থেকে শেষ ধাপ পর্যন্ত, সবটা একসাথে"), style = exStyle(12, GColors.TextSecondary))
                @Composable
                fun Option(kind: PageKind, badge: String, badgeColor: Color, name: String, tag: String?, note: String, modifier: Modifier = Modifier.fillMaxWidth()) {
                    val on = sel == kind
                    Row(
                        modifier.then(if (light && !on) Modifier.whiteSoft(RoundedCornerShape(16.dp)) else Modifier)
                            .clip(RoundedCornerShape(if (light) 16.dp else 14.dp)).background(if (on) accentTint(0.16f) else if (light) Color(0xFFFFFFFE) else GColors.SurfaceHigh)
                            .clickable { sel = kind }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            Modifier.size(40.dp).then(if (light) Modifier.whiteSoft(RoundedCornerShape(12.dp)) else Modifier).clip(RoundedCornerShape(12.dp))
                                .background(if (light) Color(0xFFFFFFFE) else GColors.Background),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(badge, style = exStyle(12, badgeColor, FontWeight.ExtraBold))
                        }
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                BasicText(name, style = exStyle(14, GColors.TextPrimary, FontWeight.SemiBold))
                                if (tag != null) {
                                    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(AccentFill).padding(horizontal = 6.dp, vertical = 2.dp)) {
                                        BasicText(tag, style = exStyle(10, AccentInk, FontWeight.Bold))
                                    }
                                }
                            }
                            BasicText(note, style = exStyle(11, GColors.TextSecondary))
                        }
                    }
                }
                Option(PageKind.PDF_PICTURE, "PDF", GColors.Amber, t("PDF · Picture", "PDF · ছবি"), t("same as the app", "অ্যাপের হুবহু"), t("Pages made of the picture; text cannot be copied or edited", "পাতায় ভাগ করা ছবি, কপি/এডিট হয় না"))
                Option(PageKind.PDF_TEXT, "PDF", Color(0xFF7CC4FF), t("PDF · Editable text", "PDF · এডিটেবল লেখা"), t("big screen", "বড় স্ক্রিন"), t("Real text you can select, copy and open in a PDF editor; pictures are not in it", "সিলেক্ট/কপি করা যায় এমন লেখা, ছবি থাকে না"))
                // v0.1.260: PNG and JPG sit side by side on one line
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Option(PageKind.PNG, "PNG", GColors.TextPrimary, "PNG", null, t("One long picture", "একটা লম্বা ছবি"), Modifier.weight(1f))
                    Option(PageKind.JPG, "JPG", GColors.TextPrimary, "JPG", null, t("Smaller file", "ছোট ফাইল"), Modifier.weight(1f))
                }
                // v0.1.260: choose which numbered sections go into the file (one chip for every heading the page has)
                val sections = sink?.sorted().orEmpty().filter { it.number != END_SECTION }
                if (sink != null && sections.isNotEmpty()) {
                    val keys = listOf(INPUTS_SECTION) + sections.map { it.number }
                    val names = HashMap<String, String>()
                    names[INPUTS_SECTION] = sink.firstTitle ?: t("Inputs and answer", "ইনপুট ও ফল")
                    sections.forEach { names[it.number] = it.title }
                    val picked = sink.picked
                    if (light) {
                        SectionListLight(keys, names, picked) { sink.picked = it }
                    } else {
                    BasicText(t("SECTIONS", "সেকশন"), style = exStyle(10, GColors.TextSecondary, FontWeight.SemiBold))
                    val cells = listOf("") + keys
                    cells.chunked(6).forEach { rowCells ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowCells.forEach { key ->
                                val on = if (key.isEmpty()) picked == null else (picked != null && key in picked)
                                Box(
                                    Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(11.dp)).background(if (on) AccentFill else GColors.SurfaceHigh)
                                        .clickable {
                                            if (key.isEmpty()) sink.picked = null
                                            else {
                                                val now = (picked ?: emptySet()).toMutableSet()
                                                if (!now.add(key)) now.remove(key)
                                                sink.picked = if (now.isEmpty() || now.size == keys.size) null else now
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(if (key.isEmpty()) t("All", "সব") else sectionNumberShown(key), maxLines = 1, style = exStyle(13, if (on) AccentInk else GColors.TextPrimary, FontWeight.Bold))
                                }
                            }
                            repeat(6 - rowCells.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    if (picked != null) {
                        BasicText(keys.filter { it in picked }.joinToString("  ·  ") { sectionNumberShown(it) + " " + names[it] }, style = exStyle(11, GColors.TextSecondary))
                    }
                    }
                }
                if (sel == PageKind.PNG || sel == PageKind.JPG) {
                    Row(Modifier.fillMaxWidth().clickable { big = !big }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExTick(big)
                        BasicText(t("4K size (enlarged; a very long page may stay smaller)", "4K সাইজ (বড় করা হয়; খুব লম্বা পেজ ছোট থাকতে পারে)"), style = exStyle(12, GColors.TextPrimary))
                    }
                }
                if (canExpand) {
                    Row(Modifier.fillMaxWidth().clickable { expand = !expand }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExTick(expand)
                        BasicText(t("Open the folded cards first", "ভাঁজ করা অংশ খুলে নাও"), style = exStyle(12, GColors.TextPrimary))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.weight(1f).height(46.dp).then(if (light) Modifier.whiteSoft(RoundedCornerShape(16.dp)) else Modifier).clip(RoundedCornerShape(if (light) 16.dp else 14.dp))
                            .background(if (light) Color(0xFFFFFFFE) else GColors.SurfaceHigh).clickable { go(false) },
                        contentAlignment = Alignment.Center,
                    ) { BasicText(t("Save", "সেভ"), style = exStyle(15, GColors.TextPrimary, FontWeight.Bold)) }
                    Box(
                        Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(if (light) 16.dp else 14.dp)).background(AccentFill).clickable { go(true) },
                        contentAlignment = Alignment.Center,
                    ) { BasicText(t("Share", "শেয়ার"), style = exStyle(15, AccentInk, FontWeight.Bold)) }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

/**
 * v0.1.411 (sample E168): the section choice of the light look: a heading with the count and All · None, then a short white
 * box (about five rows high, it scrolls inside) with the number, the name and a tick box for every section.
 * [picked] null means all; [onPick] gets the new choice (null for all, an empty set for none).
 */
@Composable
private fun SectionListLight(keys: List<String>, names: Map<String, String>, picked: Set<String>?, onPick: (Set<String>?) -> Unit) {
    val chosen = picked ?: keys.toSet()
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            t("SECTIONS TO SAVE · ", "যে সেকশন সেভ হবে · ") + sectionNumberShown(chosen.size.toString().map { c -> ('\u09E6' + (c - '0')) }.joinToString("")) + t(" chosen", "টি বাছা"),
            modifier = Modifier.weight(1f), maxLines = 1, style = exStyle(11, Color(0xFF6B7079), FontWeight.SemiBold),
        )
        BasicText(t("All", "সব"), modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onPick(null) }.padding(horizontal = 3.dp, vertical = 2.dp), style = exStyle(12, WhiteLook.BlueDeep, FontWeight.SemiBold))
        BasicText(" · ", style = exStyle(12, WhiteLook.BlueDeep))
        BasicText(t("None", "কোনোটি না"), modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onPick(emptySet()) }.padding(horizontal = 3.dp, vertical = 2.dp), style = exStyle(12, WhiteLook.BlueDeep, FontWeight.SemiBold))
    }
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().height(if (keys.size > 5) 200.dp else (40 * keys.size).dp).whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE))
            .verticalScroll(androidx.compose.foundation.rememberScrollState()),
    ) {
        keys.forEachIndexed { i, key ->
            val on = key in chosen
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF0F1F4)))
            Row(
                Modifier.fillMaxWidth().height(39.dp).clickable {
                    val now = chosen.toMutableSet()
                    if (!now.add(key)) now.remove(key)
                    onPick(if (now.size == keys.size) null else now)
                }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(sectionNumberShown(key), modifier = Modifier.width(30.dp), style = exStyle(14, WhiteLook.BlueDeep, FontWeight.Bold))
                BasicText(names[key] ?: "", modifier = Modifier.weight(1f), maxLines = 1, style = exStyle(14, Color(0xFF22252B)))
                Box(
                    // v0.1.412 (sample E174): no ring; an empty box is a soft grey fill
                    Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(if (on) WhiteLook.BlueDeep else Color(0xFFE8EBEF)),
                    contentAlignment = Alignment.Center,
                ) { if (on) SvgIcon(listOf("M5 12l5 5 9-10"), 13.dp, Color.White, 3f) }
            }
        }
    }
}

@Composable
private fun ExTick(on: Boolean) {
    Box(Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).background(if (on) GColors.Amber else GColors.SurfaceHigh), contentAlignment = Alignment.Center) {
        if (on) SvgIcon(listOf("M5 12l5 5 9-10"), 13.dp, GColors.Ink, 3f)
    }
}

private fun exStyle(size: Int, color: Color, weight: FontWeight = FontWeight.Normal) =
    TextStyle(color = color, fontSize = size.sp, fontWeight = weight, fontFamily = InterFamily)

/** A small "working" box shown while the page is scrolled and photographed; it is a separate window, so it is not in the picture. */
@Composable
internal fun PageExportBusy() {
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Box(Modifier.clip(RoundedCornerShape(18.dp)).background(GColors.Surface).padding(horizontal = 22.dp, vertical = 18.dp)) {
            BasicText(t("Preparing the page…", "পেজ তৈরি হচ্ছে…"), style = exStyle(15, GColors.TextPrimary, FontWeight.SemiBold))
        }
    }
}
