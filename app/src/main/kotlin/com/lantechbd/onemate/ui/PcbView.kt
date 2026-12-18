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
import com.lantechbd.onemate.engine.PcbLayout
import com.lantechbd.onemate.engine.PcbNets
import com.lantechbd.onemate.engine.PcbPlace
import com.lantechbd.onemate.engine.PcbRoute
import com.lantechbd.onemate.engine.PcbRouted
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
    var routed by remember { mutableStateOf<PcbRouted?>(null) }
    var view by remember { mutableStateOf(2) }   // 0 top, 1 bottom, 2 both
    var canvasSize by remember { mutableStateOf(Size(1f, 1f)) }

    fun save() = pcbSave(context, PcbLayout(width, height, layers, places.values.toList()))
    BackHandler { onClose() }

    val nets = remember(parts, pieces) { PcbNets.compute(parts, pieces) }
    val names = remember(parts) { Pcb.designators(parts) }
    val pads = remember(parts, places, nets) { Pcb.pads(parts, places, nets) }
    // v0.1.311: the ratsnest lines of nets that the router has joined completely are not shown any more
    val rats = remember(pads, routed) {
        val done = routed?.let { r -> pads.map { it.net }.distinct().filter { it >= 0 && it !in r.failedNets } .toSet() } ?: emptySet()
        Pcb.ratsnest(pads).filter { it.first.net !in done }
    }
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
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("PCB", "পিসিবি"), modifier = Modifier.weight(1f), style = label(16, GColors.TextPrimary, FontWeight.SemiBold))
            PcbButton(t("Back to circuit", "সার্কিটে ফিরুন")) { onClose() }
        }
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).onSizeChanged {
            canvasSize = Size(it.width.toFloat().coerceAtLeast(1f), it.height.toFloat().coerceAtLeast(1f))
        }) {
            Canvas(
                Modifier.fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures { selected = partAt(it) } }
                    .pointerInput(Unit) {
                        var carry = Offset.Zero
                        var moving: Int? = null
                        detectDragGestures(
                            onDragStart = { at -> moving = partAt(at); selected = moving; carry = Offset.Zero },
                            onDragEnd = { moving = null; save() },
                            onDragCancel = { moving = null },
                        ) { change, drag ->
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
                                routed = null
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
                // Traces: top layer red, bottom layer blue; the layer that is not on top is drawn first
                routed?.let { r ->
                    for (layer in listOf(1, 0)) {
                        if (view != 2 && view != layer) continue
                        for (sg in r.segs) if (sg.layer == layer) {
                            drawLine(if (layer == 0) Color(0xFFE0584B) else Color(0xFF4B8FE0), px(sg.x1, sg.y1), px(sg.x2, sg.y2), (PcbRoute.TRACE_WIDTH * s).toFloat().coerceAtLeast(1.5f), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        }
                    }
                    for (v in r.vias) drawCircle(PcbCopper, (0.5 * s).toFloat(), px(v.x, v.y))
                }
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
        routed?.let { r ->
            BasicText(
                t(
                    "Routed ${r.routedNets} of ${r.netCount} nets, ${r.vias.size} vias, ${r.length.roundToInt()} mm of trace" + if (r.failedNets.isNotEmpty()) " - ${r.failedNets.size} could not be joined (white lines stay)" else "",
                    "${r.netCount}টির মধ্যে ${r.routedNets}টি নেট জোড়া, ${r.vias.size}টি ভায়া, ${r.length.roundToInt()} মিমি ট্রেস" + if (r.failedNets.isNotEmpty()) " - ${r.failedNets.size}টি জোড়া যায়নি (সাদা রেখা থাকল)" else "",
                ),
                style = label(11, if (r.failedNets.isEmpty()) GColors.TextSecondary else PcbRed),
            )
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
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PcbButton(t("Rotate", "ঘুরান")) {
                selected?.let { id -> places[id]?.let { places = places + (id to it.copy(rot = (it.rot + 1) % 4)); save() } }
            }
            PcbButton(t("Auto place", "অটো বসান")) { places = Pcb.autoPlace(parts, places, width, true); routed = null; save() }
            PcbButton(t("Auto route", "অটো রুট"), lit = routed != null) {
                routed = PcbRoute.route(width, height, layers, pads, PcbRoute.planeNets(layers, nets.names))
            }
            PcbButton(t("Clear traces", "ট্রেস মুছুন")) { routed = null }
            PcbButton(t("Fit outline", "আউটলাইন মাপমতো")) {
                val (w, h) = Pcb.fitOutline(pads); width = w; height = h; routed = null; save()
            }
            PcbButton("W +5") { width += 5.0; routed = null; save() }
            PcbButton("W -5") { if (width > 20.0) { width -= 5.0; routed = null; save() } }
            PcbButton("H +5") { height += 5.0; routed = null; save() }
            PcbButton("H -5") { if (height > 20.0) { height -= 5.0; routed = null; save() } }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(t("Layers", "লেয়ার"), style = label(12, GColors.TextSecondary))
            for (n in listOf(1, 2, 4)) PcbButton("$n", lit = layers == n) { layers = n; routed = null; save() }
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
