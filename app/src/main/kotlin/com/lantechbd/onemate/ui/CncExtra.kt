package com.lantechbd.onemate.ui

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * v0.1.324: the rest of the CNC page (item 14): a setup sheet as a PDF, the lists updated from a web address, the cuts of a
 * job in an order that is changed by dragging, calculations for the owner's own kinds of machine, and four advanced parts.
 */

private fun exPrefs(c: Context) = c.getSharedPreferences("onemate_cnc_extra", Context.MODE_PRIVATE)

private fun xin(en: String, bn: String, v: String) = Triple(en, bn, v)
private fun xmo(en: String, bn: String, v: Double, digits: Int = 2) = Triple(en, bn, cncFmt(v, digits))
private fun xnote(en: String, bn: String) = Triple("~$en", bn, "")
private fun List<Double?>.ok(n: Int): Boolean = size >= n && take(n).all { it != null && it > 0.0 }

// ---- PDF setup sheet ----

/** Writes [text] as a plain A4 PDF (as many pages as it needs) and opens the share sheet with it. */
internal fun cncShareSheetPdf(context: Context, title: String, text: String) {
    try {
        val pageW = 595
        val pageH = 842
        val margin = 42
        val doc = PdfDocument()
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 18f; isFakeBoldText = true; color = 0xFF111111.toInt(); typeface = Typeface.SANS_SERIF }
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9f; color = 0xFF777777.toInt(); typeface = Typeface.SANS_SERIF }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11.5f; color = 0xFF222222.toInt(); typeface = Typeface.SANS_SERIF }
        val body = if (text.isEmpty()) " " else text
        val layout = StaticLayout.Builder.obtain(body, 0, body.length, bodyPaint, pageW - 2 * margin).setLineSpacing(3f, 1f).build()
        var line = 0
        var pageNo = 1
        while (true) {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create())
            val canvas = page.canvas
            var y = margin.toFloat()
            if (pageNo == 1) {
                canvas.drawText(title, margin.toFloat(), y + 18f, titlePaint)
                y += 42f
            }
            val room = pageH - margin - 20f - y
            val top = layout.getLineTop(line)
            var end = line
            while (end < layout.lineCount && layout.getLineBottom(end) - top <= room) end++
            if (end == line) end = line + 1
            canvas.save()
            canvas.translate(margin.toFloat(), y - top)
            canvas.clipRect(0f, top.toFloat(), (pageW - 2 * margin).toFloat(), layout.getLineBottom(end - 1).toFloat())
            layout.draw(canvas)
            canvas.restore()
            canvas.drawText("OneMate · CNC · " + pageNo, margin.toFloat(), (pageH - margin / 2).toFloat(), footPaint)
            doc.finishPage(page)
            line = end
            pageNo++
            if (line >= layout.lineCount) break
        }
        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "OneMate_CNC_setup_" + System.currentTimeMillis() / 1000 + ".pdf")
        file.writeBytes(out.toByteArray())
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, null))
    } catch (ex: Exception) {
        Toast.makeText(context, t("Could not make the PDF.", "PDF বানানো যায়নি।"), Toast.LENGTH_SHORT).show()
    }
}

// ---- Lists updated from the internet ----

/** Reads a small text file from an https address (at most 200 KB, 8 seconds); null when anything is wrong. Data only, never code. */
internal fun cncFetchText(address: String): String? {
    if (!address.startsWith("https://")) return null
    return try {
        val conn = java.net.URL(address).openConnection() as java.net.HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.instanceFollowRedirects = true
        if (conn.responseCode != 200) return null
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        conn.inputStream.use { s ->
            while (true) {
                val n = s.read(buf)
                if (n < 0) break
                total += n
                if (total > 200000) return null
                out.write(buf, 0, n)
            }
        }
        String(out.toByteArray(), Charsets.UTF_8)
    } catch (ex: Exception) { null }
}

/** An address box and one button: fetches the list text from the address and adds its rows (nothing is removed or changed). */
@Composable
internal fun CncOnlineUpdate(importLists: (String) -> Int) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var address by remember { mutableStateOf(try { exPrefs(context).getString("url", "") ?: "" } catch (e: Exception) { "" }) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(t("UPDATE FROM THE INTERNET", "ইন্টারনেট থেকে আপডেট"), style = label(10, GColors.Amber, FontWeight.ExtraBold))
        CncNameBox(t("WEB ADDRESS (https)", "ওয়েব ঠিকানা (https)"), address) { v ->
            address = v
            try { exPrefs(context).edit().putString("url", v.trim()).apply() } catch (e: Exception) { }
        }
        CncPill(if (busy) t("Reading…", "পড়ছি…") else t("Update the lists now", "এখন তালিকা আপডেট করুন"), Modifier.fillMaxWidth(), lit = true) {
            if (!busy) {
                busy = true
                status = ""
                scope.launch {
                    val text = withContext(Dispatchers.IO) { cncFetchText(address.trim()) }
                    busy = false
                    status = if (text == null) t("Could not read that address. Check it starts with https:// and the phone is online.", "ঠিকানাটি পড়া যায়নি। https:// দিয়ে শুরু ও ফোনে নেট আছে কি না দেখুন।")
                    else {
                        val n = importLists(text)
                        if (n > 0) n.toString() + t(" new rows added to your lists.", " নতুন সারি আপনার তালিকায় যোগ হয়েছে।") else t("Nothing new in that file.", "ফাইলে নতুন কিছু নেই।")
                    }
                }
            }
        }
        if (status.isNotEmpty()) BasicText(status, style = label(11, GColors.TextPrimary, FontWeight.Medium))
        BasicText(
            t("The file is plain text in the same lines as Share my lists (M, T and B lines). Rows you already have are skipped; nothing is removed. Only data is read, never a program.",
                "ফাইলটি সাধারণ লেখা, \"আমার তালিকা শেয়ার\"-এর মতো লাইন (M, T, B)। যা আছে তা বাদ যায়, কিছু মোছে না। শুধু ডাটা পড়া হয়, কোনো প্রোগ্রাম নয়।"),
            style = label(10, GColors.TextSecondary),
        )
    }
}

// ---- Cuts of a job, in an order that is dragged ----

private class CutRow(val id: Long, name: String, minutes: String, bit: String) {
    var name by mutableStateOf(name)
    var minutes by mutableStateOf(minutes)
    var bit by mutableStateOf(bit)
}

private fun cutsLoad(c: Context): List<CutRow> {
    val saved = try { exPrefs(c).getString("cuts", null) } catch (e: Exception) { null }
    val rows = saved?.split('\n')?.mapNotNull { l ->
        val f = l.split('|')
        if (f.size == 3) CutRow(System.nanoTime() + l.hashCode(), f[0], f[1], f[2]) else null
    }
    if (!rows.isNullOrEmpty()) return rows
    return listOf(CutRow(1, "Pockets", "3.2", "6"), CutRow(2, "Engrave", "0.7", "3"), CutRow(3, "Outline", "5.7", "6"))
}

private fun cutsSave(c: Context, rows: List<CutRow>) {
    try { exPrefs(c).edit().putString("cuts", rows.joinToString("\n") { it.name.replace('|', ' ').replace('\n', ' ') + "|" + it.minutes + "|" + it.bit }).apply() } catch (e: Exception) { }
}

/** Several cuts of one job: a handle on the left is dragged up or down to reorder; the time and the bit changes follow. */
@Composable
internal fun MoreCutOrder() {
    val context = LocalContext.current
    val rows = remember { mutableStateListOf<CutRow>().apply { addAll(cutsLoad(context)) } }
    var changeMin by remember { mutableStateOf(try { exPrefs(context).getString("cutChange", "1") ?: "1" } catch (e: Exception) { "1" }) }
    var dragId by remember { mutableStateOf(-1L) }
    var dragY by remember { mutableStateOf(0f) }
    var rowPx by remember { mutableStateOf(0f) }
    val amber = GColors.Amber
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(t("Hold the handle on the left and drag a cut up or down.", "বাঁ দিকের হাতল ধরে কাট ওপরে-নিচে টানুন।"), style = label(11, GColors.TextSecondary))
        rows.forEach { row ->
            val dragging = dragId == row.id
            Row(
                Modifier.fillMaxWidth().zIndex(if (dragging) 2f else 0f).graphicsLayer { translationY = if (dragging) dragY else 0f }
                    .clip(RoundedCornerShape(14.dp)).background(if (dragging) amber.copy(alpha = 0.18f) else GColors.Surface)
                    .onSizeChanged { if (rowPx == 0f) rowPx = it.height.toFloat() + 8f },
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.width(38.dp).height(54.dp).clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).pointerInput(row.id) {
                        detectDragGestures(
                            onDragStart = { dragId = row.id; dragY = 0f },
                            onDragEnd = { dragId = -1L; dragY = 0f; cutsSave(context, rows) },
                            onDragCancel = { dragId = -1L; dragY = 0f; cutsSave(context, rows) },
                        ) { pt, amount ->
                            pt.consume()
                            dragY += amount.y
                            val at = rows.indexOfFirst { it.id == row.id }
                            val step = if (rowPx > 0f) rowPx else 120f
                            if (dragY > step * 0.55f && at < rows.size - 1) { val x = rows.removeAt(at); rows.add(at + 1, x); dragY -= step }
                            else if (dragY < -step * 0.55f && at > 0) { val x = rows.removeAt(at); rows.add(at - 1, x); dragY += step }
                        }
                    },
                    contentAlignment = Alignment.Center,
                ) { SvgIcon(listOf("M5 8h14", "M5 12h14", "M5 16h14"), 20.dp, amber, 2.2f) }
                Box(Modifier.weight(1f)) { CncNameBox(t("CUT", "কাট"), row.name) { v -> row.name = v; cutsSave(context, rows) } }
                Box(Modifier.width(66.dp)) { Row(Modifier.fillMaxWidth()) { CncValue(t("MIN", "মিনিট"), row.minutes, GColors.TextPrimary) { v -> row.minutes = v; cutsSave(context, rows) } } }
                Box(Modifier.width(60.dp)) { Row(Modifier.fillMaxWidth()) { CncValue(t("BIT mm", "বিট mm"), row.bit, GColors.TextPrimary) { v -> row.bit = v; cutsSave(context, rows) } } }
                Box(Modifier.size(32.dp).clickable { rows.remove(row); cutsSave(context, rows) }, contentAlignment = Alignment.Center) {
                    SvgIcon(listOf("M6 6l12 12", "M18 6L6 18"), 16.dp, GColors.TextSecondary, 2.4f)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CncPill(t("+ Add a cut", "+ কাট যোগ"), Modifier.weight(1f)) { if (rows.size < 20) { rows.add(CutRow(System.nanoTime(), "Cut " + (rows.size + 1), "1", "6")); cutsSave(context, rows) } }
            CncPill(t("Group the same bits", "একই বিট একসাথে"), Modifier.weight(1f), lit = true) {
                val order = rows.map { it.bit.trim() }.distinct()
                val sorted = rows.sortedBy { order.indexOf(it.bit.trim()) }
                rows.clear(); rows.addAll(sorted); cutsSave(context, rows)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CncValue(t("BIT CHANGE min", "বিট বদল মিনিট"), changeMin, GColors.TextPrimary) { v -> changeMin = v; try { exPrefs(context).edit().putString("cutChange", v).apply() } catch (e: Exception) { } }
            val bitsNow = rows.map { it.bit.trim() }
            var changes = 0
            for (i in 1 until bitsNow.size) if (bitsNow[i] != bitsNow[i - 1]) changes++
            val grouped = (bitsNow.distinct().size - 1).coerceAtLeast(0)
            val each = cncAny(changeMin) ?: 0.0
            val total = rows.sumOf { cncAny(it.minutes) ?: 0.0 } + changes * each
            CncShown(t("TOTAL min", "মোট মিনিট"), cncFmt(total, 1), amber)
            CncShown(t("CHANGES", "বিট বদল"), changes.toString(), amber)
            CncShown(t("SAVED if grouped", "গুছালে বাঁচে"), cncFmt(((changes - grouped).coerceAtLeast(0)) * each, 1), amber)
        }
        Spacer(Modifier.height(2.dp))
    }
}

// ---- Calculations for the owner's own kinds of machine ----

internal val CNC_KINDS: List<MoreTool> = listOf(
    MoreTool("K1", "Waterjet", "ওয়াটারজেট", "speed and time by thickness (demo rules)", "পুরুত্ব অনুযায়ী গতি ও সময় (ডেমো নিয়ম)",
        inputs = listOf(xin("THICK mm", "পুরুত্ব mm", "10"), xin("LENGTH mm", "দৈর্ঘ্য mm", "1000"), xin("QUALITY 1-3", "মান ১-৩", "2")),
        choices = listOf("Soft" to "নরম", "Plastic/wood" to "প্লাস্টিক/কাঠ", "Aluminium" to "অ্যালুমিনিয়াম", "Steel" to "স্টিল"),
        calc = { v ->
            if (!v.ok(3)) emptyList()
            else {
                val base = listOf(3000.0, 1500.0, 450.0, 280.0)[((v.getOrNull(3) ?: 1.0).toInt()).coerceIn(0, 3)]
                val q = v[2]!!.coerceIn(1.0, 3.0)
                val speed = base / Math.pow(v[0]!! / 10.0, 1.2) * (if (q <= 1.0) 1.6 else if (q >= 3.0) 0.55 else 1.0)
                listOf(xmo("SPEED mm/min", "গতি mm/min", speed, 0), xmo("TIME min", "সময় মিনিট", v[1]!! / speed, 1), xmo("PIERCE s", "ছিদ্র সময় s", 2.0 + v[0]!! * 0.5, 0),
                    xnote("Quality 1 is rough and fast, 3 is fine and slow. Your pump and nozzle decide the real speed: make a test cut.", "মান ১ মোটা ও দ্রুত, ৩ মসৃণ ও ধীর। আসল গতি পাম্প ও নজলের ওপর: টেস্ট কাট দিন।"))
            }
        }),
    MoreTool("K2", "Drag knife and vinyl", "ড্রাগ নাইফ ও ভাইনিল", "speed, pressure and corner swing", "গতি, চাপ ও কোণের সুইং",
        inputs = listOf(xin("LENGTH mm", "দৈর্ঘ্য mm", "3000"), xin("OFFSET mm", "অফসেট mm", "0.5")),
        choices = listOf("Vinyl" to "ভাইনিল", "Card" to "কার্ড", "Leather" to "চামড়া", "Gasket" to "গ্যাসকেট"),
        calc = { v ->
            if (!v.ok(2)) emptyList()
            else {
                val k = ((v.getOrNull(2) ?: 0.0).toInt()).coerceIn(0, 3)
                val speed = listOf(400.0, 250.0, 150.0, 100.0)[k]
                val grams = listOf(80.0, 150.0, 250.0, 300.0)[k]
                listOf(xmo("SPEED mm/s", "গতি mm/s", speed, 0), xmo("PRESSURE g", "চাপ g", grams, 0), xmo("TIME min", "সময় মিনিট", v[0]!! / speed / 60.0, 1),
                    xmo("CORNER SWING mm", "কোণের সুইং mm", v[1]!!, 2),
                    xnote("The blade tip trails the holder by the offset, so sharp corners round off by about that much. Set the offset in your software and test on a scrap.", "ব্লেডের ডগা হোল্ডারের পেছনে অফসেট পরিমাণ থাকে, তাই তীক্ষ্ণ কোণ ততটুকু গোল হয়। সফটওয়্যারে অফসেট দিন ও ছোট টুকরোয় পরখ করুন।"))
            }
        }),
    MoreTool("K3", "Hot-wire foam cutter", "হট-ওয়্যার ফোম কাটার", "speed, kerf and time (demo rules)", "গতি, কার্ফ ও সময় (ডেমো নিয়ম)",
        inputs = listOf(xin("LENGTH mm", "দৈর্ঘ্য mm", "800"), xin("THICK mm", "পুরুত্ব mm", "50")),
        choices = listOf("EPS" to "EPS", "XPS" to "XPS", "PU" to "PU"),
        calc = { v ->
            if (!v.ok(2)) emptyList()
            else {
                val k = ((v.getOrNull(2) ?: 0.0).toInt()).coerceIn(0, 2)
                val speed = listOf(200.0, 150.0, 120.0)[k]
                val kerf = listOf(1.5, 1.8, 2.0)[k]
                listOf(xmo("SPEED mm/min", "গতি mm/min", speed, 0), xmo("KERF mm", "কার্ফ mm", kerf, 1), xmo("TIME min", "সময় মিনিট", v[0]!! / speed, 1),
                    xnote("A hotter wire cuts faster but widens the kerf. Keep the speed steady, a stop burns a groove. Ventilate the room.", "তার বেশি গরম হলে দ্রুত কাটে কিন্তু কার্ফ বাড়ে। গতি স্থির রাখুন, থামলে খাঁজ পোড়ে। ঘরে বাতাস চলাচল রাখুন।"))
            }
        }),
    MoreTool("K4", "3D printer", "৩D প্রিন্টার", "flow, filament speed and layer check", "ফ্লো, ফিলামেন্ট গতি ও লেয়ার পরীক্ষা",
        inputs = listOf(xin("NOZZLE mm", "নজল mm", "0.4"), xin("LAYER mm", "লেয়ার mm", "0.2"), xin("SPEED mm/s", "গতি mm/s", "50"), xin("MAX FLOW mm³/s", "সর্বোচ্চ ফ্লো", "12")),
        calc = { v ->
            if (!v.ok(4)) emptyList()
            else {
                val width = v[0]!! * 1.2
                val flow = width * v[1]!! * v[2]!!
                val fil = flow / (Math.PI * 0.875 * 0.875)
                val maxSpeed = v[3]!! / (width * v[1]!!)
                listOf(xmo("FLOW mm³/s", "ফ্লো mm³/s", flow, 1), xmo("FILAMENT mm/s", "ফিলামেন্ট mm/s", fil, 2), xmo("LAYER % NOZZLE", "লেয়ার % নজল", v[1]!! / v[0]!! * 100.0, 0),
                    xmo("TOP SPEED mm/s", "সর্বোচ্চ গতি mm/s", maxSpeed, 0),
                    if (flow > v[3]!!) xnote("The flow is above what the hot end can melt: slow down or use a thicker layer.", "ফ্লো হটএন্ডের গলানোর সীমার বেশি: গতি কমান বা লেয়ার মোটা করুন।")
                    else xnote("Good layers are 25 to 80 % of the nozzle. Filament 1.75 mm.", "ভালো লেয়ার নজলের ২৫ থেকে ৮০ %। ফিলামেন্ট ১.৭৫ mm।"))
            }
        }),
    MoreTool("K5", "Pen plotter", "পেন প্লটার", "time to fill a shape with hatch lines", "হ্যাচ লাইনে আকার ভরার সময়",
        inputs = listOf(xin("WIDTH mm", "প্রস্থ mm", "100"), xin("HEIGHT mm", "উচ্চতা mm", "100"), xin("PEN mm", "কলম mm", "0.5"), xin("SPEED mm/s", "গতি mm/s", "40")),
        calc = { v ->
            if (!v.ok(4)) emptyList()
            else {
                val lines = Math.ceil(v[1]!! / (v[2]!! * 0.8))
                val len = lines * v[0]!!
                listOf(xmo("LINES", "লাইন", lines, 0), xmo("PEN PATH m", "কলমের পথ m", len / 1000.0, 2), xmo("TIME min", "সময় মিনিট", len / v[3]!! / 60.0 * 1.15, 1),
                    xnote("Lines overlap by a fifth so no gaps show. Time includes 15 % for lifting and moving the pen.", "ফাঁক না থাকতে লাইন এক-পঞ্চমাংশ ওভারল্যাপ করে। কলম তোলা-নামানোর ১৫ % সময় ধরা আছে।"))
            }
        }),
)

/** In the card of an own type: a dropdown that picks the kind of work, then the calculation of that kind. */
@Composable
internal fun CncKindSection(own: String) {
    val context = LocalContext.current
    var kindAt by remember(own) { mutableStateOf(try { exPrefs(context).getInt("kind_$own", 0).coerceIn(0, CNC_KINDS.size) } catch (e: Exception) { 0 }) }
    var open by remember { mutableStateOf(false) }
    val names = listOf(t("None (only my boxes)", "কিছু না (শুধু আমার ঘর)")) + CNC_KINDS.map { t(it.en, it.bn) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CncDrop(t("Kind of work (for calculations)", "কাজের ধরন (হিসাবের জন্য)"), names[kindAt], open, { open = it }, modifier = Modifier.fillMaxWidth(), menuWidth = 280) {
            CncMenuList(names, kindAt) {
                kindAt = it; open = false
                try { exPrefs(context).edit().putInt("kind_$own", it).apply() } catch (e: Exception) { }
            }
        }
        if (kindAt > 0) {
            val tool = CNC_KINDS[kindAt - 1]
            BasicText(t(tool.hintEn, tool.hintBn), style = label(11, GColors.TextSecondary))
            MoreToolBody(tool)
        }
    }
}

// ---- Four advanced parts, added to the list of further parts ----

internal val CNC_MORE_ADVANCED: List<MoreTool> = listOf(
    MoreTool("29", "Chip thinning and removal rate", "চিপ পাতলা হওয়া ও কাটার হার", "feed for a narrow side cut, and the material removed", "সরু পাশ-কাটে ফিড ও কত মাল উঠছে",
        inputs = listOf(xin("BIT Ø mm", "বিট Ø mm", "6"), xin("FLUTES", "ফ্লুট", "2"), xin("rpm", "rpm", "18000"), xin("SIDE CUT mm", "পাশের কাট mm", "1.5"), xin("CHIP/TOOTH mm", "চিপ/দাঁত mm", "0.08"), xin("DEPTH mm", "গভীরতা mm", "6")),
        calc = { v ->
            if (!v.ok(6)) emptyList()
            else {
                val ae = v[3]!!.coerceAtMost(v[0]!!)
                val kappa = if (ae >= v[0]!! / 2.0) Math.PI / 2.0 else Math.acos(1.0 - 2.0 * ae / v[0]!!)
                val fz = v[4]!! / Math.sin(kappa)
                val feed = fz * v[1]!! * v[2]!!
                listOf(xmo("CHIP/TOOTH TO USE", "ব্যবহারের চিপ/দাঁত", fz, 3), xmo("FEED mm/min", "ফিড mm/min", feed, 0), xmo("REMOVAL cm³/min", "মাল উঠছে cm³/min", ae * v[5]!! * feed / 1000.0, 1),
                    xnote("With a side cut below half the bit, the real chip is thinner than the feed per tooth, so the feed can go up.", "পাশের কাট বিটের অর্ধেকের কম হলে আসল চিপ পাতলা হয়, তাই ফিড বাড়ানো যায়।"))
            }
        }),
    MoreTool("30", "Thread milling", "থ্রেড মিলিং", "an inside thread with a thread-mill cutter", "থ্রেড-মিল কাটারে ভেতরের থ্রেড",
        inputs = listOf(xin("MAJOR Ø mm", "মেজর Ø mm", "12"), xin("PITCH mm", "পিচ mm", "1.75"), xin("CUTTER Ø mm", "কাটার Ø mm", "8"), xin("LENGTH mm", "দৈর্ঘ্য mm", "15"), xin("EDGE FEED mm/min", "কিনারার ফিড", "300")),
        calc = { v ->
            if (!v.ok(5) || v[2]!! >= v[0]!!) emptyList()
            else {
                val path = v[0]!! - v[2]!!
                val centre = v[4]!! * path / v[0]!!
                val turns = v[3]!! / v[1]!!
                listOf(xmo("PILOT HOLE Ø", "পাইলট ছিদ্র Ø", v[0]!! - 1.0825 * v[1]!!, 2), xmo("THREAD DEPTH mm", "থ্রেডের গভীরতা mm", 0.5413 * v[1]!!, 2), xmo("CENTRE FEED mm/min", "কেন্দ্রের ফিড", centre, 0),
                    xmo("TURNS", "পাক", turns, 1), xmo("TIME min", "সময় মিনিট", turns * Math.PI * path / centre, 1),
                    xnote("The edge of the cutter should move at the feed; the centre moves slower on an inside circle. Check the thread with a gauge.", "কাটারের কিনারা ফিডে চলবে; ভেতরের বৃত্তে কেন্দ্র ধীরে চলে। গেজ দিয়ে থ্রেড পরখ করুন।"))
            }
        }),
    MoreTool("31", "Holding tabs", "ধরে রাখার ট্যাব", "tabs that keep a cut-out part in place", "কাটা অংশ জায়গায় ধরে রাখার ট্যাব",
        inputs = listOf(xin("PERIMETER mm", "পরিধি mm", "1200"), xin("SPACING mm", "দূরত্ব mm", "250"), xin("TAB WIDTH mm", "ট্যাব প্রস্থ mm", "6"), xin("THICK mm", "পুরুত্ব mm", "12")),
        calc = { v ->
            if (!v.ok(4)) emptyList()
            else {
                val count = Math.max(3.0, Math.ceil(v[0]!! / v[1]!!))
                listOf(xmo("TABS", "ট্যাব", count, 0), xmo("TAB HEIGHT mm", "ট্যাবের উচ্চতা mm", Math.max(1.5, v[3]!! * 0.35), 1), xmo("TABS IN TOTAL mm", "মোট ট্যাব mm", count * v[2]!!, 0),
                    xnote("Put tabs where the part is held flat, not on a curve you must keep clean. Cut them free with a knife or saw afterwards.", "যেখানে অংশ সমতলে ধরা, সেখানে ট্যাব দিন; পরিষ্কার রাখার বাঁকে নয়। পরে ছুরি বা করাতে কেটে নিন।"))
            }
        }),
    MoreTool("32", "Surfacing the spoilboard", "স্পয়েলবোর্ড সমতল করা", "passes and time with a wide cutter", "চওড়া কাটারে পাস ও সময়",
        inputs = listOf(xin("TABLE W mm", "টেবিল প্রস্থ mm", "1300"), xin("TABLE L mm", "টেবিল দৈর্ঘ্য mm", "2500"), xin("CUTTER Ø mm", "কাটার Ø mm", "50"), xin("STEP-OVER %", "স্টেপ-ওভার %", "80"), xin("FEED mm/min", "ফিড mm/min", "6000")),
        calc = { v ->
            if (!v.ok(5)) emptyList()
            else {
                val step = v[2]!! * v[3]!!.coerceIn(10.0, 95.0) / 100.0
                val passes = Math.ceil(v[0]!! / step)
                val path = passes * (v[1]!! + v[2]!!)
                listOf(xmo("PASSES", "পাস", passes, 0), xmo("PATH m", "পথ m", path / 1000.0, 1), xmo("TIME min", "সময় মিনিট", path / v[4]!!, 0),
                    xnote("Take 0.3 to 0.5 mm off at most. Run all passes the same way, from the same side, so the lines match.", "সর্বোচ্চ ০.৩ থেকে ০.৫ mm তুলুন। সব পাস একই দিকে, একই পাশ থেকে চালান, যাতে দাগ মেলে।"))
            }
        }),
)
