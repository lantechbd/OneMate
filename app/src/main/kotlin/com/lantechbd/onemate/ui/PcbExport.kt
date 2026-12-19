package com.lantechbd.onemate.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lantechbd.onemate.engine.Pcb
import com.lantechbd.onemate.engine.PcbLayout
import com.lantechbd.onemate.engine.PcbNets
import com.lantechbd.onemate.engine.PcbPad
import com.lantechbd.onemate.engine.PcbRoute
import com.lantechbd.onemate.engine.PcbRules
import com.lantechbd.onemate.engine.PcbSvg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

// v0.1.330: the PCB export sheet. Pick a format (SVG vector, PNG HD, JPG HD, PDF), tick the sections, then Save or Share.
// Every section is one file. SVG is built by PcbSvg; the picture formats are drawn here with the same colours and sizes.

private enum class PcbFormat(val label: String, val ext: String, val mime: String) {
    SVG("SVG vector", "svg", "image/svg+xml"),
    PNG("PNG HD", "png", "image/png"),
    JPG("JPG HD", "jpg", "image/jpeg"),
    PDF("PDF", "pdf", "application/pdf"),
}

private fun sectionName(id: Int): String = when (id) {
    PcbSvg.OUTLINE -> t("Board outline", "বোর্ডের আউটলাইন")
    PcbSvg.TOP_COPPER -> t("Top copper", "উপরের কপার")
    PcbSvg.BOTTOM_COPPER -> t("Bottom copper", "নিচের কপার")
    PcbSvg.INNER1 -> t("Inner signal 1", "ভেতরের সিগন্যাল ১")
    PcbSvg.INNER2 -> t("Inner signal 2", "ভেতরের সিগন্যাল ২")
    PcbSvg.SILK -> t("Silkscreen", "সিল্কস্ক্রিন")
    PcbSvg.DRILL -> t("Drill holes", "ড্রিল ছিদ্র")
    else -> t("Full board picture", "পুরো বোর্ডের ছবি")
}

private fun sectionFileWord(id: Int): String = when (id) {
    PcbSvg.OUTLINE -> "outline"
    PcbSvg.TOP_COPPER -> "top_copper"
    PcbSvg.BOTTOM_COPPER -> "bottom_copper"
    PcbSvg.INNER1 -> "inner_signal_1"
    PcbSvg.INNER2 -> "inner_signal_2"
    PcbSvg.SILK -> "silkscreen"
    PcbSvg.DRILL -> "drill"
    else -> "full"
}

/** Draws one section as a bitmap. [maxSide] caps the longer side in pixels; [background] fills the corners (use white for JPG and PDF). */
internal fun pcbBitmap(layout: PcbLayout, pads: List<PcbPad>, names: Map<Int, String>, section: Int, maxSide: Int, background: Int): Bitmap {
    val scale = min(40.0, maxSide / max(layout.width, layout.height)).toFloat()
    val wpx = max(8, (layout.width * scale).toInt())
    val hpx = max(8, (layout.height * scale).toInt())
    val bmp = Bitmap.createBitmap(wpx, hpx, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    c.drawColor(background)
    fun has(vararg ids: Int) = section == PcbSvg.FULL || section in ids
    fun fill(color: String) = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; this.color = android.graphics.Color.parseColor(color) }
    val board = "#1F6B4A"
    val r = 2f * scale
    c.drawRoundRect(RectF(0f, 0f, wpx.toFloat(), hpx.toFloat()), r, r, fill(board))
    val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = max(1f, 0.2f * scale); color = android.graphics.Color.parseColor("#F2F2E8") }
    c.drawRoundRect(RectF(edge.strokeWidth / 2, edge.strokeWidth / 2, wpx - edge.strokeWidth / 2, hpx - edge.strokeWidth / 2), r, r, edge)
    fun traces(layer: Int, color: String) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeWidth = (PcbRoute.TRACE_WIDTH * scale).toFloat(); this.color = android.graphics.Color.parseColor(color)
        }
        for (s in layout.segs) if (s.layer == layer) c.drawLine((s.x1 * scale).toFloat(), (s.y1 * scale).toFloat(), (s.x2 * scale).toFloat(), (s.y2 * scale).toFloat(), p)
    }
    if (layout.layers >= 6 && has(PcbSvg.INNER2)) traces(3, "#5BC27A")
    if (layout.layers >= 6 && has(PcbSvg.INNER1)) traces(2, "#9B6BE0")
    if (has(PcbSvg.BOTTOM_COPPER)) traces(1, "#4B8FE0")
    if (has(PcbSvg.TOP_COPPER)) traces(0, "#E0584B")
    val copper = has(PcbSvg.TOP_COPPER, PcbSvg.BOTTOM_COPPER, PcbSvg.INNER1, PcbSvg.INNER2)
    val holes = has(PcbSvg.DRILL)
    val ring = fill("#E0A93B")
    val hole = fill(if (section == PcbSvg.DRILL) "#101010" else board)
    if (copper || holes) {
        for (v in layout.vias) {
            if (copper) c.drawCircle((v.x * scale).toFloat(), (v.y * scale).toFloat(), (PcbRules.VIA_DIAMETER / 2 * scale).toFloat(), ring)
            c.drawCircle((v.x * scale).toFloat(), (v.y * scale).toFloat(), (PcbRules.VIA_DRILL / 2 * scale).toFloat(), hole)
        }
        for (p in pads) {
            if (copper) c.drawCircle((p.x * scale).toFloat(), (p.y * scale).toFloat(), (Pcb.PAD_DIAMETER / 2 * scale).toFloat(), ring)
            c.drawCircle((p.x * scale).toFloat(), (p.y * scale).toFloat(), (Pcb.DRILL / 2 * scale).toFloat(), hole)
        }
    }
    if (has(PcbSvg.SILK)) {
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; textSize = 1.4f * scale; textAlign = Paint.Align.CENTER }
        for ((id, name) in names) {
            val mine = pads.filter { it.partId == id }
            if (mine.isEmpty()) continue
            c.drawText(name, (mine.map { it.x }.average() * scale).toFloat(), ((mine.minOf { it.y } - 1.8) * scale).toFloat(), tp)
        }
    }
    return bmp
}

private fun pcbBytes(format: PcbFormat, layout: PcbLayout, pads: List<PcbPad>, names: Map<Int, String>, nets: PcbNets, section: Int): ByteArray = when (format) {
    PcbFormat.SVG -> PcbSvg.build(layout, pads, names, nets, section).toByteArray(Charsets.UTF_8)
    PcbFormat.PNG -> {
        val bmp = pcbBitmap(layout, pads, names, section, 4096, android.graphics.Color.TRANSPARENT)
        val out = java.io.ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.PNG, 100, out); bmp.recycle(); out.toByteArray()
    }
    PcbFormat.JPG -> {
        val bmp = pcbBitmap(layout, pads, names, section, 4096, android.graphics.Color.WHITE)
        val out = java.io.ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.JPEG, 95, out); bmp.recycle(); out.toByteArray()
    }
    PcbFormat.PDF -> {
        val bmp = pcbBitmap(layout, pads, names, section, 2400, android.graphics.Color.WHITE)
        val wPt = max(60, (layout.width / 25.4 * 72).toInt())
        val hPt = max(60, (layout.height / 25.4 * 72).toInt())
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(wPt, hPt, 1).create())
        page.canvas.drawBitmap(bmp, null, RectF(0f, 0f, wPt.toFloat(), hPt.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
        doc.finishPage(page)
        val out = java.io.ByteArrayOutputStream(); doc.writeTo(out); doc.close(); bmp.recycle(); out.toByteArray()
    }
}

/** Shares several files in one share sheet. */
private fun pcbShareMany(context: Context, files: List<Triple<String, ByteArray, String>>) {
    try {
        val dir = java.io.File(context.cacheDir, "exports").apply { mkdirs() }
        val uris = ArrayList<android.net.Uri>()
        for ((name, data, _) in files) {
            val f = java.io.File(dir, name).apply { writeBytes(data) }
            uris.add(androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", f))
        }
        val mime = files.map { it.third }.distinct().singleOrNull() ?: "*/*"
        val send = android.content.Intent(if (uris.size == 1) android.content.Intent.ACTION_SEND else android.content.Intent.ACTION_SEND_MULTIPLE).apply {
            type = mime
            if (uris.size == 1) putExtra(android.content.Intent.EXTRA_STREAM, uris[0]) else putParcelableArrayListExtra(android.content.Intent.EXTRA_STREAM, uris)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(android.content.Intent.createChooser(send, null))
    } catch (ex: Exception) {
        android.widget.Toast.makeText(context, t("Could not share the files.", "ফাইল শেয়ার করা যায়নি।"), android.widget.Toast.LENGTH_SHORT).show()
    }
}

@Composable
internal fun PcbExportSheet(layout: PcbLayout, pads: List<PcbPad>, names: Map<Int, String>, nets: PcbNets, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var format by remember { mutableStateOf(PcbFormat.SVG) }
    var picked by remember { mutableStateOf(setOf(PcbSvg.FULL)) }
    var busy by remember { mutableStateOf(false) }
    val sections = remember(layout.layers) {
        buildList {
            add(PcbSvg.OUTLINE); if (layout.layers >= 2) add(PcbSvg.TOP_COPPER); if (layout.layers >= 6) { add(PcbSvg.INNER1); add(PcbSvg.INNER2) }; add(PcbSvg.BOTTOM_COPPER); add(PcbSvg.SILK); add(PcbSvg.DRILL); add(PcbSvg.FULL)
        }
    }
    val thumbs = remember(layout, pads) {
        sections.associateWith { pcbBitmap(layout, pads, names, it, 220, android.graphics.Color.TRANSPARENT).asImageBitmap() }
    }
    val allOn = picked.size == sections.size
    val ready = picked.isNotEmpty() && !busy

    fun run(share: Boolean) {
        val chosen = sections.filter { it in picked }
        val fmt = format
        busy = true
        scope.launch {
            val stamp = System.currentTimeMillis() / 1000
            val files = withContext(Dispatchers.Default) {
                chosen.map { id ->
                    val n = sections.indexOf(id) + 1
                    Triple("OneMate_PCB_${n}_${sectionFileWord(id)}_$stamp.${fmt.ext}", pcbBytes(fmt, layout, pads, names, nets, id), fmt.mime)
                }
            }
            busy = false
            if (share) pcbShareMany(context, files)
            else {
                var saved = 0
                for ((name, data, mime) in files) if (pcbSaveQuiet(context, data, name, mime)) saved++
                android.widget.Toast.makeText(
                    context,
                    if (saved == files.size) t("Saved $saved file(s) in Downloads/OneMate", "$saved টি ফাইল Downloads/OneMate-এ রাখা হয়েছে")
                    else t("Could not save here. Use Share.", "এখানে রাখা যায়নি। শেয়ার ব্যবহার করুন।"),
                    android.widget.Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(GColors.Background).windowInsetsPadding(WindowInsets.systemBars).padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("PCB Export", "PCB এক্সপোর্ট"), modifier = Modifier.weight(1f), style = label(22, GColors.TextPrimary, FontWeight.ExtraBold))
                BasicText(
                    t("Close", "বন্ধ"),
                    modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(GColors.Surface).clickable(onClick = onClose).padding(horizontal = 14.dp, vertical = 8.dp),
                    style = label(14, GColors.Amber, FontWeight.SemiBold),
                )
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText(t("Pick a format, tick the sections, then Save or Share.", "ফরম্যাট বাছুন, সেকশনে টিক দিন, তারপর সেভ বা শেয়ার।"), style = label(12, GColors.TextSecondary))
                BasicText(t("Format", "ফরম্যাট"), style = label(12, GColors.Amber, FontWeight.ExtraBold))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (f in PcbFormat.values()) {
                        val on = format == f
                        Box(
                            Modifier.clip(RoundedCornerShape(14.dp)).background(if (on) GColors.Amber else GColors.Surface).clickable { format = f }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) { BasicText(f.label, maxLines = 1, style = label(12, if (on) GColors.Ink else GColors.TextPrimary, FontWeight.Bold)) }
                    }
                }
                BasicText(t("Sections", "সেকশন"), style = label(12, GColors.Amber, FontWeight.ExtraBold))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(GColors.Surface)
                        .clickable { picked = if (allOn) emptySet() else sections.toSet() }.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PcbTick(allOn)
                    BasicText(t("All (${sections.size} sections, one file each)", "সব (${sections.size}টি সেকশন, প্রতিটার আলাদা ফাইল)"), modifier = Modifier.padding(start = 10.dp), style = label(13, GColors.TextPrimary, FontWeight.Bold))
                }
                sections.forEachIndexed { i, id ->
                    val on = id in picked
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (on) Color(0xFF2A2418) else GColors.Surface)
                            .clickable { picked = if (on) picked - id else picked + id }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PcbTick(on)
                        Image(thumbs.getValue(id), null, Modifier.padding(start = 10.dp).size(width = 56.dp, height = 40.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Fit)
                        Column(Modifier.padding(start = 10.dp)) {
                            BasicText("${i + 1}  ${sectionName(id)}", style = label(13, GColors.TextPrimary, FontWeight.Bold))
                            BasicText(format.label + if (format == PcbFormat.SVG) t(" · smooth curves", " · মসৃণ বক্ররেখা") else "", style = label(11, GColors.TextSecondary))
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp).clip(RoundedCornerShape(24.dp)).background(GColors.Surface).padding(12.dp)) {
                if (busy) BasicText(t("Working...", "তৈরি হচ্ছে..."), modifier = Modifier.padding(bottom = 8.dp), style = label(12, GColors.Amber, FontWeight.Bold))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(23.dp)).background(if (ready) GColors.Amber else GColors.Background).clickable(enabled = ready) { run(false) },
                        contentAlignment = Alignment.Center,
                    ) { BasicText(t("Save (${picked.size})", "সেভ (${picked.size})"), style = label(15, if (ready) GColors.Ink else GColors.TextSecondary, FontWeight.ExtraBold)) }
                    Box(
                        Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(23.dp)).background(GColors.Background).clickable(enabled = ready) { run(true) },
                        contentAlignment = Alignment.Center,
                    ) { BasicText(t("Share (${picked.size})", "শেয়ার (${picked.size})"), style = label(15, if (ready) GColors.Amber else GColors.TextSecondary, FontWeight.ExtraBold)) }
                }
            }
        }
    }
}

@Composable
private fun PcbTick(on: Boolean) {
    Box(Modifier.size(22.dp).clip(CircleShape).background(if (on) GColors.Amber else GColors.Background), contentAlignment = Alignment.Center) {
        if (on) SvgIcon(listOf("M5 12l4 4 10-10"), 14.dp, GColors.Ink, 2.6f)
    }
}

/** Saves one file in Downloads/OneMate without a toast of its own; false when the phone refuses (Android 9 and older, or an error). */
@android.annotation.SuppressLint("NewApi")
private fun pcbSaveQuiet(context: Context, data: ByteArray, name: String, mime: String): Boolean {
    if (android.os.Build.VERSION.SDK_INT < 29) return false
    return try {
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Downloads.DISPLAY_NAME, name)
            put(android.provider.MediaStore.Downloads.MIME_TYPE, mime)
            put(android.provider.MediaStore.Downloads.RELATIVE_PATH, "Download/OneMate")
        }
        val uri = context.contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
        context.contentResolver.openOutputStream(uri)?.use { it.write(data) }
        true
    } catch (ex: Exception) { false }
}
