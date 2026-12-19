package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import com.lantechbd.onemate.engine.BoardPart
import com.lantechbd.onemate.engine.BoardWire
import com.lantechbd.onemate.engine.Pcb
import com.lantechbd.onemate.engine.PcbGerber
import com.lantechbd.onemate.engine.PcbLayout
import com.lantechbd.onemate.engine.PcbNets
import com.lantechbd.onemate.engine.PcbPlace
import com.lantechbd.onemate.engine.PcbRoute
import com.lantechbd.onemate.engine.PcbConn
import com.lantechbd.onemate.engine.PcbIssue
import com.lantechbd.onemate.engine.PcbRules
import com.lantechbd.onemate.engine.PcbSvg
import com.lantechbd.onemate.engine.PcbSeg
import com.lantechbd.onemate.engine.PcbVia
import com.lantechbd.onemate.engine.PcbText
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

// v0.1.310: the PCB view of the Electronics board (K-10 step 1): board outline, footprints, places, ratsnest lines.

private const val PCB_PREFS = "onemate_pcb"
private const val PCB_KEY = "layout"
private val PcbRed = Color(0xFFD64545)
private val PcbGreen = Color(0xFF1F6B4A)
private val PcbCopper = Color(0xFFE0A93B)

private fun pcbLoad(context: Context): PcbLayout? =
    context.getSharedPreferences(PCB_PREFS, Context.MODE_PRIVATE).getString(PCB_KEY, null)?.let { PcbText.read(it) }

private fun pcbSave(context: Context, layout: PcbLayout) {
    context.getSharedPreferences(PCB_PREFS, Context.MODE_PRIVATE).edit().putString(PCB_KEY, PcbText.write(layout)).apply()
}

@Composable
fun PcbPanel(parts: List<BoardPart>, pieces: List<BoardWire>, onClose: () -> Unit) {
    val context = LocalContext.current
    val measurer = rememberTextMeasurer()
    val saved = remember { pcbLoad(context) }
    var width by remember { mutableStateOf(saved?.width ?: 50.0) }
    var height by remember { mutableStateOf(saved?.height ?: 40.0) }
    var layers by remember { mutableStateOf(saved?.layers ?: 2) }
    var places by remember {
        mutableStateOf(Pcb.autoPlace(parts, saved?.places?.associateBy { it.partId } ?: emptyMap(), saved?.width ?: 50.0, false))
    }
    var selected by remember { mutableStateOf<Int?>(null) }
    var segs by remember { mutableStateOf(saved?.segs ?: emptyList<PcbSeg>()) }
    var vias by remember { mutableStateOf(saved?.vias ?: emptyList<PcbVia>()) }
    var mode by remember { mutableStateOf(0) }             // 0 move parts, 1 draw trace, 2 erase, 3 add via
    var drawLayer by remember { mutableStateOf(0) }        // layer that hand traces go on
    var draft by remember { mutableStateOf<List<Pair<Int, Int>>>(emptyList()) }
    var draftNet by remember { mutableStateOf(-1) }
    var message by remember { mutableStateOf<String?>(null) }
    var exportOpen by remember { mutableStateOf(false) }   // v0.1.330: the PCB export sheet
    var issues by remember { mutableStateOf<List<PcbIssue>?>(null) }   // null = the check has not run since the last change
    var view by remember { mutableStateOf(2) }   // 0 top, 1 bottom, 2 both
    var canvasSize by remember { mutableStateOf(Size(1f, 1f)) }

    BackHandler { onClose() }

    val nets = remember(parts, pieces) { PcbNets.compute(parts, pieces) }
    val names = remember(parts) { Pcb.designators(parts) }
    // The pads and the planes are read inside the touch code, which lives on: it must always see the newest ones
    val pads by androidx.compose.runtime.rememberUpdatedState(remember(parts, places, nets) { Pcb.pads(parts, places, nets) })
    val planes by androidx.compose.runtime.rememberUpdatedState(remember(layers, nets) { PcbRoute.planeNets(layers, nets.names) })
    fun save() = pcbSave(context, PcbLayout(width, height, layers, places.values.toList(), segs, vias, PcbConn.signature(width, height, pads)))
    // v0.1.312: traces made for another circuit, place or outline do not fit any more and are dropped when the view opens
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (saved != null && saved.signature != PcbConn.signature(width, height, pads)) { segs = emptyList(); vias = emptyList() }
    }
    androidx.compose.runtime.LaunchedEffect(segs, vias, places, width, height, layers) { issues = null }
    val openNets = remember(pads, segs, vias, planes) { PcbConn.unjoined(pads, segs, vias, planes) }
    // v0.1.311: the ratsnest lines of nets that the router has joined completely are not shown any more
    val rats = remember(pads, openNets, planes) { Pcb.ratsnest(pads).filter { it.first.net in openNets } }
    val clashes = remember(pads) { Pcb.padClash(pads) }

    // Pixels per mm so that the whole board fits with a small frame
    fun scale(): Float = min(canvasSize.width / (width.toFloat() + 6f), canvasSize.height / (height.toFloat() + 6f)).coerceAtLeast(0.1f)
    fun origin(): Offset = Offset((canvasSize.width - width.toFloat() * scale()) / 2f, (canvasSize.height - height.toFloat() * scale()) / 2f)
    fun toBoard(p: Offset): Pair<Double, Double> = ((p.x - origin().x) / scale()).toDouble() to ((p.y - origin().y) / scale()).toDouble()
    fun partAt(p: Offset): Int? {
        val (bx, by) = toBoard(p)
        var best: Pair<Int, Double>? = null
        for (pad in pads) {
            val d = hypot(pad.x - bx, pad.y - by)
            if (d < 3.5 && (best == null || d < best.second)) best = pad.partId to d
        }
        return best?.first
    }

    Column(
        Modifier.fillMaxSize().background(GColors.Background).pointerInput(Unit) { /* touches stop here */ }
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (exportOpen) PcbExportSheet(PcbLayout(width, height, layers, places.values.toList(), segs, vias), pads, names, nets, onClose = { exportOpen = false })
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("PCB", "পিসিবি"), modifier = Modifier.weight(1f), style = label(16, GColors.TextPrimary, FontWeight.SemiBold))
            PcbButton(t("Back to circuit", "সার্কিটে ফিরুন")) { onClose() }
        }
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).onSizeChanged {
            canvasSize = Size(it.width.toFloat().coerceAtLeast(1f), it.height.toFloat().coerceAtLeast(1f))
        }) {
            Canvas(
                Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { at ->
                            val (bx, by) = toBoard(at)
                            when (mode) {
                                2 -> {
                                    val sg = segs.filter { it.layer == drawLayer || view == 2 }.minByOrNull { PcbConn.distToSeg(bx, by, it) }
                                    val va = vias.minByOrNull { Math.hypot(it.x - bx, it.y - by) }
                                    if (va != null && Math.hypot(va.x - bx, va.y - by) < 1.6) { vias = vias - va; save() }
                                    else if (sg != null && PcbConn.distToSeg(bx, by, sg) < 1.6) { segs = segs - sg; save() }
                                }
                                3 -> {
                                    val gx = (bx / Pcb.GRID).roundToInt(); val gy = (by / Pcb.GRID).roundToInt()
                                    val own0 = PcbConn.owner(0, gx, gy, pads, segs, vias)
                                    val own1 = PcbConn.owner(1, gx, gy, pads, segs, vias)
                                    val inner = if (layers >= 6) listOf(2, 3).map { PcbConn.owner(it, gx, gy, pads, segs, vias) }.firstOrNull { it >= 0 } ?: -1 else -1
                                    val net = if (own0 >= 0) own0 else if (own1 >= 0) own1 else inner
                                    if (layers < 2) message = t("A via needs two layers.", "ভায়ার জন্য দুই লেয়ার লাগে।")
                                    else if (net < 0 || (own0 >= 0 && own1 >= 0 && own0 != own1) || (own0 != -1 && own1 != -1 && own0 != own1)) message = t("Tap a point of a trace of one net.", "একটা নেটের ট্রেসের উপর ট্যাপ করুন।")
                                    else { vias = vias + PcbVia(net, gx * Pcb.GRID, gy * Pcb.GRID); message = null; save() }
                                }
                                else -> selected = partAt(at)
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        var carry = Offset.Zero
                        var moving: Int? = null
                        detectDragGestures(
                            onDragStart = { at ->
                                if (mode == 1) {
                                    val (bx, by) = toBoard(at)
                                    val gx = (bx / Pcb.GRID).roundToInt(); val gy = (by / Pcb.GRID).roundToInt()
                                    val net = PcbConn.owner(drawLayer, gx, gy, pads, segs, vias)
                                    if (net >= 0 && net !in planes) { draftNet = net; draft = listOf(gx to gy); message = null }
                                    else { draftNet = -1; draft = emptyList(); message = t("Start on a pad or a trace.", "একটা প্যাড বা ট্রেস থেকে শুরু করুন।") }
                                } else { moving = partAt(at); selected = moving; carry = Offset.Zero }
                            },
                            onDragEnd = {
                                if (mode == 1) {
                                    if (draftNet >= 0 && draft.size > 1) { segs = segs + PcbConn.segsOf(draftNet, drawLayer, draft); save() }
                                    draft = emptyList(); draftNet = -1
                                } else { moving = null; save() }
                            },
                            onDragCancel = { moving = null; draft = emptyList(); draftNet = -1 },
                        ) { change, drag ->
                            if (mode == 1) {
                                change.consume()
                                if (draftNet < 0 || draft.isEmpty()) return@detectDragGestures
                                val (bx, by) = toBoard(change.position)
                                val tx = (bx / Pcb.GRID).roundToInt(); val ty = (by / Pcb.GRID).roundToInt()
                                var cur = draft.last()
                                val next = ArrayList(draft)
                                var guard = 0
                                while ((cur.first != tx || cur.second != ty) && guard++ < 60) {
                                    val ddx = tx - cur.first; val ddy = ty - cur.second
                                    val step = if (Math.abs(ddx) >= Math.abs(ddy)) (cur.first + Integer.signum(ddx)) to cur.second else cur.first to (cur.second + Integer.signum(ddy))
                                    if (step.first < 0 || step.second < 0 || step.first * Pcb.GRID > width || step.second * Pcb.GRID > height) break
                                    val o = PcbConn.owner(drawLayer, step.first, step.second, pads, segs, vias)
                                    if (o != -1 && o != draftNet) { message = t("Blocked: another net is there.", "আটকে গেছে: ওখানে অন্য নেটের তামা আছে।"); break }
                                    // Going back over the last cell takes the last step away
                                    if (next.size >= 2 && next[next.size - 2] == step) next.removeAt(next.size - 1) else next.add(step)
                                    cur = step
                                }
                                draft = next
                                return@detectDragGestures
                            }
                            val id = moving ?: return@detectDragGestures
                            change.consume()
                            carry += drag
                            val step = Pcb.GRID * scale()
                            val sx = (carry.x / step).toInt()
                            val sy = (carry.y / step).toInt()
                            if (sx != 0 || sy != 0) {
                                val old = places[id] ?: return@detectDragGestures
                                val moved = old.copy(x = old.x + sx * Pcb.GRID, y = old.y + sy * Pcb.GRID)
                                places = places + (id to moved)
                                segs = emptyList(); vias = emptyList()
                                carry -= Offset(sx * step.toFloat(), sy * step.toFloat())
                            }
                        }
                    },
            ) {
                val s = scale()
                val o = origin()
                fun px(x: Double, y: Double) = Offset(o.x + x.toFloat() * s, o.y + y.toFloat() * s)
                // The board
                drawRoundRect(PcbGreen, o, Size(width.toFloat() * s, height.toFloat() * s), CornerRadius(2f * s))
                drawRoundRect(Color(0xFFF2F2E8), o, Size(width.toFloat() * s, height.toFloat() * s), CornerRadius(2f * s), style = Stroke(1.5f))
                // Grid dots every 2.54 mm
                var gx = 0.0
                while (gx <= width) {
                    var gy = 0.0
                    while (gy <= height) { drawCircle(Color(0x33FFFFFF), 0.6f, px(gx, gy)); gy += 2.54 }
                    gx += 2.54
                }
                // Ratsnest: thin lines between pads of one net
                for ((a, b) in rats) drawLine(Color(0xAAFFFFFF), px(a.x, a.y), px(b.x, b.y), 1.2f)
                // Traces: top layer red, bottom blue, inner 1 purple, inner 2 green (inner layers only on a six layer board, shown in the Both view); the layer that is not on top is drawn first
                for (layer in listOf(3, 2, 1, 0)) {
                    if (view != 2 && view != layer) continue
                    for (sg in segs) if (sg.layer == layer) {
                        drawLine(if (layer == 0) Color(0xFFE0584B) else if (layer == 1) Color(0xFF4B8FE0) else if (layer == 2) Color(0xFF9B6BE0) else Color(0xFF5BC27A), px(sg.x1, sg.y1), px(sg.x2, sg.y2), (PcbRoute.TRACE_WIDTH * s).toFloat().coerceAtLeast(1.5f), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                }
                for (v in vias) drawCircle(PcbCopper, (0.5 * s).toFloat(), px(v.x, v.y))
                // The trace being drawn by hand
                for (k in 1 until draft.size) {
                    val a = draft[k - 1]; val b = draft[k]
                    drawLine(Color(0xFFFFE08A), px(a.first * Pcb.GRID, a.second * Pcb.GRID), px(b.first * Pcb.GRID, b.second * Pcb.GRID), (PcbRoute.TRACE_WIDTH * s).toFloat().coerceAtLeast(1.5f), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                }
                issues?.forEach { drawCircle(PcbRed, 1.6f * s.toFloat(), px(it.x, it.y), style = Stroke(2.5f)) }
                // Pads
                for (pad in pads) {
                    val c = px(pad.x, pad.y)
                    val hot = pad.partId == selected
                    drawCircle(if (hot) Color(0xFFFFD36B) else PcbCopper, (Pcb.PAD_DIAMETER / 2).toFloat() * s, c)
                    drawCircle(PcbGreen, (Pcb.DRILL / 2).toFloat() * s, c)
                }
                for ((a, b) in clashes) for (pad in listOf(a, b)) {
                    drawCircle(PcbRed, (Pcb.PAD_DIAMETER / 2 + 0.5).toFloat() * s, px(pad.x, pad.y), style = Stroke(2f))
                }
                // Names
                val style = TextStyle(color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                for (p in parts) {
                    val name = names[p.id] ?: continue
                    val mine = pads.filter { it.partId == p.id }
                    if (mine.isEmpty()) continue
                    val cx = mine.map { it.x }.average()
                    val cy = mine.minOf { it.y }
                    val laid = measurer.measure(name, style)
                    drawText(laid, topLeft = px(cx, cy - 2.2) - Offset(laid.size.width / 2f, laid.size.height.toFloat()))
                }
            }
        }
        val netCount = nets.count
        BasicText(
            t(
                "${nets.count - planes.size - openNets.size} of ${nets.count - planes.size} nets joined, ${vias.size} vias, ${segs.sumOf { Math.abs(it.x2 - it.x1) + Math.abs(it.y2 - it.y1) }.roundToInt()} mm of trace" + if (planes.isNotEmpty()) " (GND and +V are inner planes)" else "",
                "${nets.count - planes.size}টির মধ্যে ${nets.count - planes.size - openNets.size}টি নেট জোড়া, ${vias.size}টি ভায়া, ${segs.sumOf { Math.abs(it.x2 - it.x1) + Math.abs(it.y2 - it.y1) }.roundToInt()} মিমি ট্রেস" + if (planes.isNotEmpty()) " (GND ও +V ভেতরের প্লেন)" else "",
            ),
            style = label(11, if (openNets.isEmpty()) GColors.TextSecondary else PcbRed),
        )
        message?.let { BasicText(it, style = label(11, PcbRed)) }
        issues?.let { list ->
            if (list.isEmpty()) BasicText(t("Rule check: no problem found (gap 0.15 mm, edge 0.5 mm).", "নিয়ম চেক: কোনো সমস্যা নেই (ফাঁক ০.১৫ মিমি, কিনারা ০.৫ মিমি)।"), style = label(11, GColors.TextSecondary))
            else {
                list.take(4).forEach { BasicText("• " + t(it.en, it.bn), style = label(11, PcbRed)) }
                if (list.size > 4) BasicText(t("... and ${list.size - 4} more", "... আরও ${list.size - 4}টি"), style = label(11, PcbRed))
            }
        }
        BasicText(
            t(
                "Board ${width.roundToInt()} x ${height.roundToInt()} mm, $layers layer(s), ${names.size} footprints, $netCount nets" +
                    if (clashes.isNotEmpty()) ", ${clashes.size} pads too close (red)" else "",
                "বোর্ড ${width.roundToInt()} x ${height.roundToInt()} মিমি, $layers লেয়ার, ${names.size}টি ফুটপ্রিন্ট, $netCount নেট" +
                    if (clashes.isNotEmpty()) ", ${clashes.size}টি প্যাড খুব কাছে (লাল)" else "",
            ),
            style = label(11, if (clashes.isEmpty()) GColors.TextSecondary else PcbRed),
        )
        BasicText(
            t("Drag a footprint to place it (1.27 mm steps). White lines show which pads must be joined.", "ফুটপ্রিন্ট টেনে বসান (১.২৭ মিমি ধাপ)। সাদা রেখা দেখায় কোন প্যাড জোড়া লাগবে।"),
            style = label(11, GColors.TextSecondary),
        )
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            PcbButton(t("Move", "সরান"), lit = mode == 0) { mode = 0; message = null }
            PcbButton(t("Trace", "ট্রেস টানুন"), lit = mode == 1) { mode = 1; message = null }
            PcbButton(t("Via", "ভায়া"), lit = mode == 3) { mode = 3; message = null }
            PcbButton(t("Erase", "মুছুন"), lit = mode == 2) { mode = 2; message = null }
            BasicText(t("Draw on", "আঁকা"), style = label(12, GColors.TextSecondary))
            if (layers >= 2) PcbButton(t("Top", "উপর"), lit = drawLayer == 0) { drawLayer = 0 }
            if (layers >= 6) PcbButton(t("In 1", "ভেতর ১"), lit = drawLayer == 2) { drawLayer = 2; view = 2 }
            if (layers >= 6) PcbButton(t("In 2", "ভেতর ২"), lit = drawLayer == 3) { drawLayer = 3; view = 2 }
            PcbButton(t("Bottom", "নিচ"), lit = drawLayer == 1 || layers < 2) { drawLayer = 1 }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PcbButton(t("Rotate", "ঘুরান")) {
                selected?.let { id -> places[id]?.let { places = places + (id to it.copy(rot = (it.rot + 1) % 4)); segs = emptyList(); vias = emptyList(); save() } }
            }
            PcbButton(t("Auto place", "অটো বসান")) { places = Pcb.autoPlace(parts, places, width, true); segs = emptyList(); vias = emptyList(); save() }
            PcbButton(t("Auto route", "অটো রুট")) {
                val r = PcbRoute.route(width, height, layers, pads, planes)
                segs = r.segs; vias = r.vias; message = null; save()
            }
            PcbButton(t("Clear traces", "ট্রেস মুছুন")) { segs = emptyList(); vias = emptyList(); save() }
            PcbButton(t("Check", "নিয়ম চেক"), lit = issues != null) {
                issues = PcbRules.check(width, height, layers, pads, segs, vias, planes, openNets)
            }
            PcbButton(t("Export", "এক্সপোর্ট"), lit = exportOpen) { exportOpen = true }
            PcbButton(t("Save SVG", "SVG সেভ")) {
                val text = PcbSvg.build(PcbLayout(width, height, layers, places.values.toList(), segs, vias), pads, names, nets)
                val found = PcbRules.check(width, height, layers, pads, segs, vias, planes, openNets)
                pcbSaveSvg(context, text)
                message = if (found.isEmpty()) null else t("Saved. The rule check found ${found.size} problem(s) - press Check.", "সেভ হয়েছে। নিয়ম চেকে ${found.size}টি সমস্যা পাওয়া গেছে - নিয়ম চেক চাপুন।")
            }
            PcbButton(t("Gerber", "গারবার")) {
                if (layers >= 6) { message = t("Gerber for six layers is not made yet. Use the SVG export.", "ছয় লেয়ারের গারবার এখনো হয়নি। SVG এক্সপোর্ট ব্যবহার করুন।"); return@PcbButton }
                val found = PcbRules.check(width, height, layers, pads, segs, vias, planes, openNets)
                val zip = PcbGerber.zip(PcbGerber.files(PcbLayout(width, height, layers, places.values.toList(), segs, vias), pads, nets))
                pcbSaveFile(context, zip, "OneMate_PCB_Gerber_" + (System.currentTimeMillis() / 1000) + ".zip", "application/zip")
                message = if (found.isEmpty()) null else t("Saved. The rule check found ${found.size} problem(s) - press Check.", "সেভ হয়েছে। নিয়ম চেকে ${found.size}টি সমস্যা - Check চাপুন।")
            }
            PcbButton(t("Fit outline", "আউটলাইন মাপমতো")) {
                val (w, h) = Pcb.fitOutline(pads); width = w; height = h; segs = emptyList(); vias = emptyList(); save()
            }
            PcbButton("W +5") { width += 5.0; segs = emptyList(); vias = emptyList(); save() }
            PcbButton("W -5") { if (width > 20.0) { width -= 5.0; segs = emptyList(); vias = emptyList(); save() } }
            PcbButton("H +5") { height += 5.0; segs = emptyList(); vias = emptyList(); save() }
            PcbButton("H -5") { if (height > 20.0) { height -= 5.0; segs = emptyList(); vias = emptyList(); save() } }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("Layers", "লেয়ার"), style = label(12, GColors.TextSecondary))
            for (n in listOf(1, 2, 4, 6)) PcbButton("$n", lit = layers == n) { layers = n; if (n < 2) drawLayer = 1 else if (drawLayer >= 2) drawLayer = 0; segs = emptyList(); vias = emptyList(); save() }
            BasicText(t("View", "দেখা"), style = label(12, GColors.TextSecondary))
            PcbButton(t("Top", "উপর"), lit = view == 0) { view = 0 }
            PcbButton(t("Bottom", "নিচ"), lit = view == 1) { view = 1 }
            PcbButton(t("Both", "দুটোই"), lit = view == 2) { view = 2 }
        }
    }
}

@Composable
private fun PcbButton(text: String, lit: Boolean = false, onClick: () -> Unit) = Box(
    Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(if (lit) GColors.Amber else GColors.Surface)
        .clickable(onClick = onClick).padding(horizontal = 12.dp),
    contentAlignment = Alignment.Center,
) { BasicText(text, maxLines = 1, style = label(12, if (lit) GColors.Ink else GColors.TextPrimary, FontWeight.SemiBold)) }

/** Saves the SVG in Downloads/OneMate, or opens the share sheet on an old phone or when the save fails. */
@android.annotation.SuppressLint("NewApi")
private fun pcbSaveSvg(context: Context, text: String) =
    pcbSaveFile(context, text.toByteArray(Charsets.UTF_8), "OneMate_PCB_" + (System.currentTimeMillis() / 1000) + ".svg", "image/svg+xml")

/** v0.1.315: the same save for any file (the Gerber zip too). */
@android.annotation.SuppressLint("NewApi")
private fun pcbSaveFile(context: Context, data: ByteArray, name: String, mime: String) {
    val ok = if (android.os.Build.VERSION.SDK_INT >= 29) {
        try {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Downloads.DISPLAY_NAME, name)
                put(android.provider.MediaStore.Downloads.MIME_TYPE, mime)
                put(android.provider.MediaStore.Downloads.RELATIVE_PATH, "Download/OneMate")
            }
            val uri = context.contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri == null) false else { context.contentResolver.openOutputStream(uri)?.use { it.write(data) }; true }
        } catch (ex: Exception) { false }
    } else false
    if (ok) {
        android.widget.Toast.makeText(context, t("Saved in Downloads/OneMate", "Downloads/OneMate-এ রাখা হয়েছে"), android.widget.Toast.LENGTH_LONG).show()
        return
    }
    try {
        val dir = java.io.File(context.cacheDir, "exports").apply { mkdirs() }
        val file = java.io.File(dir, name).apply { writeBytes(data) }
        val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = mime
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(android.content.Intent.createChooser(send, null))
    } catch (ex: Exception) {
        android.widget.Toast.makeText(context, t("Could not save the file.", "ফাইল রাখা যায়নি।"), android.widget.Toast.LENGTH_SHORT).show()
    }
}
