package com.lantechbd.onemate.ui

import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.positionChange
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.engine.MeasureMath
import com.lantechbd.onemate.engine.ScanClean
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.min

/** A number written for people: at most 3 decimals, no trailing zeros. */
private fun plain(v: Double): String =
    if (v.isNaN() || v.isInfinite()) "" else BigDecimal(v).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

/** Reads a typed number (English or Bengali digits, comma or dot). */
private fun typed(text: String): Double? = ScanClean.bengaliDigits(text).trim().replace(',', '.').toDoubleOrNull()

/**
 * Measure: four ways. "Camera" pins points in the live camera view; "Walk" adds up
 * GPS steps for long distances; "Photo" measures a picture against an object of known size; "Tilt" uses the phone's
 * tilt to find a height or a distance. The answer can be sent to the calculator.
 */
@Composable
internal fun MeasureScreen(onBack: () -> Unit, onUse: (String) -> Unit) {
    var tab by remember { mutableStateOf(0) }
    val context = LocalContext.current
    // Camera measuring needs a phone that supports ARCore; others start on the Photo tab
    LaunchedEffect(Unit) {
        if (arUnsupported(context)) tab = 2
    }
    // A back press first leaves the camera's full screen
    BackHandler {
        if (tab == 0 && ArFull.backHook?.invoke() == true) Unit
        else if (ArFull.on) ArFull.on = false
        else onBack()
    }
    // Full screen belongs to one tab at a time
    LaunchedEffect(tab) { ArFull.on = false }
    val full = ArFull.on
    // The first time the tool opens: a short how-to on calibrating with a ruler; "Later" keeps the normal reading
    val introContext = LocalContext.current
    var intro by remember { mutableStateOf(!ArCalib.introShown(introContext)) }
    if (intro) androidx.compose.ui.window.Dialog(onDismissRequest = { ArCalib.markIntroShown(introContext); intro = false }) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(GColors.Background).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BasicText(t("Calibrate once for better measures", "ভালো মাপের জন্য একবার ক্যালিব্রেট করুন"), style = label(18, GColors.TextPrimary, FontWeight.Bold))
            BasicText(t("A ruler takes a minute. If you skip it, the normal reading is used. You can do it later from the settings.", "একটা স্কেল দিয়ে এক মিনিট লাগে। না করলে সাধারণ মাপ চলবে। পরে সেটিংস থেকেও করা যাবে।"), style = label(13, GColors.TextSecondary))
            HowToCard(howCalCamera())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RefButton(t("Later", "পরে"), { ArCalib.markIntroShown(introContext); intro = false }, modifier = Modifier.weight(1f), filled = false)
                RefButton(t("Calibrate now", "এখনই ক্যালিব্রেট"), { ArCalib.markIntroShown(introContext); intro = false; tab = 0; ArCalib.startRequest = true }, modifier = Modifier.weight(1f))
            }
        }
    }
    Column(Modifier.fillMaxSize().background(GColors.Background).pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ }) {
        // The header keeps the same side room as the other tools, so the buttons are not cut by the screen edge
        if (!full) Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp)) {
            ToolHeader(t("Measure", "মাপ"), onBack, toolHelp("measure"), howTo = howEntriesMeasure(tab), onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on)
        }
        if (!full) Row(
            Modifier.fillMaxWidth().wheelArea(sideways = true).horizontalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RefChip(t("Camera", "ক্যামেরা"), tab == 0) { tab = 0 }
            RefChip(t("Walk (GPS)", "হাঁটা (জিপিএস)"), tab == 1) { tab = 1 }
            RefChip(t("Photo", "ছবি দিয়ে"), tab == 2) { tab = 2 }
            RefChip(t("Tilt", "টিল্ট"), tab == 3) { tab = 3 }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (tab == 0) {
                // The camera view fills the room and is not scrolled
                ArMeasure(onUse, onUnsupported = { tab = 2 })
            } else if (tab == 1 || tab == 2) {
                // These pages scroll inside themselves (the walk page keeps its buttons at the bottom; the photo page can go full screen)
                Column(Modifier.fillMaxSize().padding(start = if (full) 8.dp else 16.dp, end = if (full) 8.dp else 16.dp, top = 4.dp, bottom = 8.dp)) {
                    if (tab == 1) WalkMeasure(onUse) else PhotoMeasure(onUse)
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = if (full) 8.dp else 16.dp, end = if (full) 8.dp else 16.dp, top = 4.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TiltMeasure(onUse)
                }
            }
        }
    }
}

/** Unit chips that wrap onto several lines (all length units; the common ones first). */
@Composable
private fun UnitChips(chosen: Int, onChoose: (Int) -> Unit) = UnitPicker(chosen, onChoose = onChoose)

/** Known objects for the photo measure: name in English and Bangla, and the real length in millimetres. The first one is the default. */
private val PHOTO_REFS = listOf(
    Triple("Bank card, long side", "ব্যাংক কার্ড, লম্বা দিক", 85.6),
    Triple("Bank card, short side", "ব্যাংক কার্ড, ছোট দিক", 53.98),
    Triple("A4, long side", "A4, লম্বা দিক", 297.0),
    Triple("A4, short side", "A4, ছোট দিক", 210.0),
    Triple("US Letter, long side", "US Letter, লম্বা দিক", 279.4),
    Triple("A5, long side", "A5, লম্বা দিক", 210.0),
)

/**
 * Picture measured against a known object: tap its two ends, then the two ends of the thing to measure. The picture can be
 * zoomed and moved, a point can be dragged with a magnifier above the finger, and the whole page can go full screen.
 */
@Composable
private fun PhotoMeasure(onUse: (String) -> Unit) {
    val context = LocalContext.current
    var picture by remember { mutableStateOf<Bitmap?>(null) }
    var captureUri by remember { mutableStateOf<android.net.Uri?>(null) }
    // Points in picture pixels: 0 and 1 are the ends of the known object, 2 and 3 the ends of the target
    val points = remember { mutableStateListOf<Offset>() }
    var preset by remember { mutableStateOf(0) }
    var refText by remember { mutableStateOf("85.6") }
    var refUnit by remember { mutableStateOf(MeasureMath.unitIndex("mm")) }
    var outUnit by remember { mutableStateOf(MeasureMath.unitIndex(UiSettings.lengthUnit)) }
    var box by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember { mutableStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var held by remember { mutableStateOf(-1) }
    var heldAt by remember { mutableStateOf(Offset.Zero) }
    var cropOpen by remember { mutableStateOf(false) }
    val full = ArFull.on && picture != null
    FullScreenBars(full)
    DisposableEffect(Unit) { onDispose { ArFull.on = false } }

    fun load(uri: android.net.Uri) {
        val b = PhotoUtil.loadBitmap(context, uri)
        if (b == null) {
            Toast.makeText(context, t("Could not read the picture.", "ছবিটি পড়া যায়নি।"), Toast.LENGTH_SHORT).show()
        } else {
            picture = b
            points.clear()
            zoom = 1f
            pan = Offset.Zero
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = captureUri
        if (ok && uri != null) load(uri)
    }
    val openCamera = rememberCameraOpener(camera)
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) load(uri) }
    val takePhoto = {
        try {
            val dir = java.io.File(context.cacheDir, "photos").apply { mkdirs() }
            val file = java.io.File(dir, "measure.jpg")
            val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            captureUri = uri
            openCamera(uri)
        } catch (ex: Exception) {
            Toast.makeText(context, t("No camera app found.", "ক্যামেরা অ্যাপ পাওয়া যায়নি।"), Toast.LENGTH_SHORT).show()
        }
    }
    val pickGallery = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    val bmp = picture
    if (bmp == null) {
        // The start page: two big buttons and the three steps
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RefButton(t("Take a photo", "ছবি তুলুন"), { takePhoto() }, modifier = Modifier.weight(1f))
                RefButton(t("Gallery", "গ্যালারি"), { pickGallery() }, modifier = Modifier.weight(1f), filled = false)
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicText(t("How it works", "কীভাবে কাজ করে"), style = label(15, GColors.TextPrimary, FontWeight.Bold))
                BasicText(t("1  Put a bank card or a sheet of A4 next to the thing, in the same flat plane.", "১  যা মাপবেন তার পাশে একই সমতলে একটা ব্যাংক কার্ড বা A4 কাগজ রাখুন।"), style = label(14, GColors.TextSecondary))
                BasicText(t("2  Take the photo straight on, not at a slant.", "২  সোজাসুজি ছবি তুলুন, তেরছা নয়।"), style = label(14, GColors.TextSecondary))
                BasicText(t("3  Tap the two ends of the card, then the two ends of the thing. Zoom in for exact spots.", "৩  কার্ডের দুই প্রান্তে, তারপর জিনিসটির দুই প্রান্তে ট্যাপ করুন। সূক্ষ্ম জায়গার জন্য জুম করুন।"), style = label(14, GColors.TextSecondary))
            }
            BasicText(
                t("A slanted photo, or a thing at a different depth than the card, gives a wrong answer.", "তেরছা ছবি বা কার্ডের চেয়ে আলাদা গভীরতার জিনিসে ভুল উত্তর আসে।"),
                style = label(12, GColors.TextSecondary),
            )
        }
        return
    }

    val refReal = typed(refText)?.let { it * MeasureMath.UNITS[refUnit].second }
    val refPx = if (points.size >= 2) MeasureMath.pixels(points[0].x.toDouble(), points[0].y.toDouble(), points[1].x.toDouble(), points[1].y.toDouble()) else 0.0
    val tgtPx = if (points.size >= 4) MeasureMath.pixels(points[2].x.toDouble(), points[2].y.toDouble(), points[3].x.toDouble(), points[3].y.toDouble()) else 0.0
    val mm: Double? = if (points.size == 4 && refReal != null) MeasureMath.fromReference(refReal, refPx, tgtPx) else null
    val refColor = GColors.Amber
    val targetColor = Color(0xFF4FC3F7)
    val refLabel = refText + " " + MeasureMath.UNITS[refUnit].first
    val tgtLabel = if (mm != null) plain(MeasureMath.inUnit(mm, outUnit)) + " " + MeasureMath.UNITS[outUnit].first else null

    // The picture with its points; one finger on a point moves it, one finger elsewhere moves the picture, two fingers zoom
    val pictureBox: @Composable (Modifier) -> Unit = { mod ->
        Box(mod.clip(RoundedCornerShape(14.dp)).background(Color.Black).onSizeChanged { box = it }) {
            val fit = if (box.width > 0 && box.height > 0) min(box.width / bmp.width.toFloat(), box.height / bmp.height.toFloat()) else 1f
            val dx = (box.width - bmp.width * fit) / 2f
            val dy = (box.height - bmp.height * fit) / 2f
            Image(
                bmp.asImageBitmap(), contentDescription = null,
                modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = pan.x; translationY = pan.y },
                contentScale = ContentScale.Fit,
            )
            Canvas(
                Modifier.fillMaxSize().clipToBounds().pointerInput(fit, dx, dy, bmp) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val bc = Offset(size.width / 2f, size.height / 2f)
                        fun toPic(s: Offset): Offset {
                            val base = bc + (s - bc - pan) / zoom
                            return Offset((base.x - dx) / fit, (base.y - dy) / fit)
                        }
                        fun toScr(p: Offset): Offset = bc + (Offset(p.x * fit + dx, p.y * fit + dy) - bc) * zoom + pan
                        fun clampPan() {
                            val mx = size.width * (zoom - 1f) / 2f
                            val my = size.height * (zoom - 1f) / 2f
                            pan = Offset(pan.x.coerceIn(-mx, mx), pan.y.coerceIn(-my, my))
                        }
                        var grabbed = -1
                        var best = 46.dp.toPx() * 46.dp.toPx()
                        points.forEachIndexed { i, q ->
                            val d = toScr(q) - down.position
                            val d2 = d.x * d.x + d.y * d.y
                            if (d2 < best) { best = d2; grabbed = i }
                        }
                        var travelled = 0f
                        var multi = false
                        do {
                            val ev = awaitPointerEvent()
                            val pressed = ev.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                multi = true; grabbed = -1; held = -1
                                val a = pressed[0]; val b = pressed[1]
                                val now = (a.position - b.position).getDistance()
                                val before = (a.previousPosition - b.previousPosition).getDistance()
                                if (before > 1f) {
                                    val cNow = (a.position + b.position) / 2f
                                    val cBefore = (a.previousPosition + b.previousPosition) / 2f
                                    val z0 = zoom
                                    val z1 = (z0 * now / before).coerceIn(1f, 8f)
                                    val baseC = bc + (cBefore - bc - pan) / z0
                                    pan = pan + (baseC - bc) * (z0 - z1) + (cNow - cBefore)
                                    zoom = z1
                                    if (z1 <= 1.001f) pan = Offset.Zero else clampPan()
                                }
                                ev.changes.forEach { it.consume() }
                            } else if (pressed.size == 1) {
                                val ch = pressed[0]
                                val d = ch.positionChange()
                                travelled += d.getDistance()
                                if (grabbed >= 0 && !multi) {
                                    held = grabbed; heldAt = ch.position
                                    val p = toPic(ch.position)
                                    if (grabbed < points.size) points[grabbed] = Offset(p.x.coerceIn(0f, bmp.width.toFloat()), p.y.coerceIn(0f, bmp.height.toFloat()))
                                    ch.consume()
                                } else if (zoom > 1.01f && !multi) {
                                    pan += d
                                    clampPan()
                                    ch.consume()
                                }
                            }
                        } while (ev.changes.any { it.pressed })
                        held = -1
                        if (!multi && grabbed < 0 && travelled < 12.dp.toPx() && points.size < 4) {
                            val p = toPic(down.position)
                            if (p.x >= 0f && p.y >= 0f && p.x <= bmp.width && p.y <= bmp.height) points.add(p)
                        }
                    }
                },
            ) {
                val bc = Offset(size.width / 2f, size.height / 2f)
                fun scr(p: Offset): Offset = bc + (Offset(p.x * fit + dx, p.y * fit + dy) - bc) * zoom + pan
                if (points.size >= 2) drawLine(refColor, scr(points[0]), scr(points[1]), strokeWidth = 4f * density)
                if (points.size >= 4) drawLine(targetColor, scr(points[2]), scr(points[3]), strokeWidth = 4f * density)
                points.forEachIndexed { i, p -> drawPinMark(ArPrefs.pinStyle, scr(p), ArPrefs.pinRadiusDp() * density * 0.8f, if (i < 2) refColor else targetColor) }
                drawIntoCanvas { cv ->
                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textSize = 15f * density; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER }
                    val shadow = android.graphics.Paint(paint).apply { color = android.graphics.Color.BLACK; style = android.graphics.Paint.Style.STROKE; strokeWidth = 3.5f * density }
                    fun text(s: String, at: Offset, color: Color) {
                        paint.color = color.toArgb()
                        cv.nativeCanvas.drawText(s, at.x, at.y, shadow)
                        cv.nativeCanvas.drawText(s, at.x, at.y, paint)
                    }
                    if (points.size >= 2) text(refLabel, (scr(points[0]) + scr(points[1])) / 2f - Offset(0f, 10f * density), refColor)
                    if (points.size >= 4 && tgtLabel != null) text(tgtLabel, (scr(points[2]) + scr(points[3])) / 2f - Offset(0f, 10f * density), targetColor)
                }
                // The magnifier while a point is held: the picture around it, enlarged, with a cross on the exact spot
                if (ArPrefs.loupe && held in points.indices) {
                    val sz = 118.dp.toPx()
                    val place = com.lantechbd.onemate.engine.ArMath.loupePlace(heldAt.x.toDouble(), heldAt.y.toDouble(), sz.toDouble(), 64.dp.toPx().toDouble(), size.width.toDouble(), size.height.toDouble())
                    val bx = place[0].toFloat()
                    val by = place[1].toFloat()
                    val side = (sz / (fit * zoom * ArPrefs.LOUPE_MAGS[ArPrefs.loupeMag])).toDouble()
                    val sp = points[held]
                    val src = com.lantechbd.onemate.engine.ArMath.loupeSource(sp.x.toDouble(), sp.y.toDouble(), side, bmp.width.toDouble(), bmp.height.toDouble())
                    drawIntoCanvas { cv ->
                        val nc = cv.nativeCanvas
                        nc.save()
                        val clip = android.graphics.Path().apply { addCircle(bx + sz / 2f, by + sz / 2f, sz / 2f, android.graphics.Path.Direction.CW) }
                        nc.clipPath(clip)
                        nc.drawBitmap(bmp, android.graphics.Rect(src[0].toInt(), src[1].toInt(), src[2].toInt(), src[3].toInt()), android.graphics.RectF(bx, by, bx + sz, by + sz), null)
                        nc.restore()
                    }
                    drawCircle(Color(0xCC000000), sz / 2f + 2.5f * density, Offset(bx + sz / 2f, by + sz / 2f), style = Stroke(width = 5f * density))
                    drawCircle(Color.White, sz / 2f, Offset(bx + sz / 2f, by + sz / 2f), style = Stroke(width = 2.5f * density))
                    val spanX = (src[2] - src[0]).coerceAtLeast(1.0)
                    val spanY = (src[3] - src[1]).coerceAtLeast(1.0)
                    val c = Offset(bx + sz * ((sp.x - src[0]) / spanX).toFloat(), by + sz * ((sp.y - src[1]) / spanY).toFloat())
                    val arm = 16f * density
                    val hole = 4f * density
                    val cross = listOf(
                        Offset(c.x - arm, c.y) to Offset(c.x - hole, c.y), Offset(c.x + hole, c.y) to Offset(c.x + arm, c.y),
                        Offset(c.x, c.y - arm) to Offset(c.x, c.y - hole), Offset(c.x, c.y + hole) to Offset(c.x, c.y + arm),
                    )
                    cross.forEach { (p0, p1) -> drawLine(Color(0xCC000000), p0, p1, strokeWidth = 4.5f * density) }
                    cross.forEach { (p0, p1) -> drawLine(Color.White, p0, p1, strokeWidth = 2f * density) }
                }
            }
            if (zoom > 1.05f) Box(
                Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x99000000)).clickable { zoom = 1f; pan = Offset.Zero }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) { BasicText("%.1f×  ✕".format(zoom), style = label(13, Color.White, FontWeight.SemiBold)) }
            if (!full) Box(
                Modifier.align(Alignment.BottomEnd).padding(8.dp).size(42.dp).clip(CircleShape).background(Color(0x99000000)).clickable { ArFull.on = true },
                contentAlignment = Alignment.Center,
            ) { BasicText("⛶", style = label(20, Color.White, FontWeight.Medium)) }
        }
    }

    val stepNo = (points.size + 1).coerceAtMost(4)
    val step = when (points.size) {
        0 -> t("Tap one end of the KNOWN object (for example the left edge of the card).", "জানা মাপের জিনিসের (যেমন কার্ডের বাঁ কিনারা) এক প্রান্তে ট্যাপ করুন।")
        1 -> t("Tap the other end of the known object (the right edge of the card).", "জানা জিনিসটির অন্য প্রান্তে (কার্ডের ডান কিনারা) ট্যাপ করুন।")
        2 -> t("Now tap one end of the thing you want to MEASURE.", "এবার যেটা মাপতে চান তার এক প্রান্তে ট্যাপ করুন।")
        3 -> t("Tap the other end of the thing you want to measure.", "যেটা মাপবেন তার অন্য প্রান্তে ট্যাপ করুন।")
        else -> t("All four points are set. Drag a point to adjust it; zoom in for the exact spot.", "চারটি বিন্দু বসেছে। বিন্দু টেনে ঠিক করুন; সূক্ষ্ম জায়গার জন্য জুম করুন।")
    }

    if (full) {
        // Full screen: only the picture, the step, and a few buttons
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            pictureBox(Modifier.weight(1f).fillMaxWidth())
            BasicText(
                (if (points.size < 4) t("Step $stepNo of 4: ", "ধাপ $stepNo / ৪: ") else "") + (tgtLabel ?: step),
                style = label(14, if (points.size < 4) refColor else GColors.AmberText, FontWeight.SemiBold),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RefButton(t("Undo", "আনডু"), { if (points.isNotEmpty()) points.removeAt(points.lastIndex) }, modifier = Modifier.weight(1f), filled = false)
                RefButton(t("Clear", "মুছুন"), { points.clear() }, modifier = Modifier.weight(1f), filled = false)
                RefButton(t("Exit", "বের হন"), { ArFull.on = false }, modifier = Modifier.weight(1f))
            }
        }
        return
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            RefButton(t("New photo", "নতুন ছবি"), { takePhoto() }, modifier = Modifier.weight(1f), filled = false)
            RefButton(t("Gallery", "গ্যালারি"), { pickGallery() }, modifier = Modifier.weight(1f), filled = false)
        }
        pictureBox(Modifier.fillMaxWidth().height(380.dp))

        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BasicText(
                if (points.size < 4) t("Step $stepNo of 4", "ধাপ $stepNo / ৪") else t("Done", "হয়ে গেছে"),
                style = label(13, if (points.size < 2) refColor else if (points.size < 4) targetColor else GColors.AmberText, FontWeight.Bold),
            )
            BasicText(step, style = label(15, GColors.TextPrimary, FontWeight.Medium))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            RefButton(t("Undo", "আনডু"), { if (points.isNotEmpty()) points.removeAt(points.lastIndex) }, modifier = Modifier.weight(1f), filled = false)
            RefButton(t("Clear", "মুছুন"), { points.clear() }, modifier = Modifier.weight(1f), filled = false)
        }

        BasicText(t("The known object", "জানা জিনিস"), style = label(13, GColors.TextSecondary, FontWeight.Medium))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PHOTO_REFS.forEachIndexed { i, r ->
                RefChip(dflt(t(r.first, r.second), i == 0), preset == i) {
                    preset = i
                    refUnit = MeasureMath.unitIndex("mm")
                    refText = plain(r.third)
                }
            }
            RefChip(t("My own length", "নিজের মাপ"), preset == -1) { preset = -1 }
        }
        BasicText(t("Real length of the known object", "জানা জিনিসের আসল দৈর্ঘ্য"), style = label(13, GColors.TextSecondary, FontWeight.Medium))
        RefField(refText, { refText = it.take(12); preset = -1 }, "85.6", keyboard = KeyboardType.Decimal)
        UnitChips(refUnit) { refUnit = it }

        if (points.size == 4) {
            BasicText(t("Show the answer in", "উত্তর দেখান"), style = label(13, GColors.TextSecondary, FontWeight.Medium))
            UnitChips(outUnit) { outUnit = it }
            if (mm != null) {
                val shown = plain(MeasureMath.inUnit(mm, outUnit))
                // A result card with the numbers behind the answer
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText(t("Known object: ", "জানা জিনিস: ") + refText + " " + MeasureMath.UNITS[refUnit].first + " = " + plain(refPx) + " px", style = label(13, GColors.TextSecondary))
                    BasicText(t("Target on the picture: ", "ছবিতে লক্ষ্য: ") + plain(tgtPx) + " px", style = label(13, GColors.TextSecondary))
                    BasicText("$shown ${MeasureMath.UNITS[outUnit].first}", style = label(32, GColors.AmberText, FontWeight.Bold))
                }
                ReportResult(ResultData(
                    t("Measure", "মাপ"), t("Photo measure", "ছবি দিয়ে মাপ"),
                    listOf(t("Known object", "জানা জিনিস") to refLabel),
                    listOf(t("Length", "দৈর্ঘ্য") to "$shown ${MeasureMath.UNITS[outUnit].first}"),
                ))
                PicturePeek()
                RefButton(t("Save picture", "ছবি সেভ করুন"), {
                    if (ArPrefs.cropAsk) cropOpen = true
                    else ArPhotoKit.save(context, ArPhotoKit.annotateFlat(bmp, points.map { floatArrayOf(it.x, it.y) }, refLabel, tgtLabel ?: "", "$shown ${MeasureMath.UNITS[outUnit].first}", null))
                }, filled = false)
                RefButton(t("Use in the calculator", "ক্যালকুলেটরে নিন"), { onUse(shown) })
            } else {
                BasicText(t("Type the real length of the known object.", "জানা জিনিসের আসল দৈর্ঘ্য লিখুন।"), style = label(13, GColors.TextSecondary))
            }
        }
        BasicText(
            t("A photo taken at a slant, or objects at different depths, give a wrong answer. For a careful result take the picture straight on.", "তেরছা ছবি বা আলাদা গভীরতার জিনিসে ভুল উত্তর আসে। ভালো ফলের জন্য সোজাসুজি ছবি তুলুন।"),
            style = label(12, GColors.TextSecondary),
        )
    }
    if (cropOpen && points.size == 4) {
        val pts = points.map { floatArrayOf(it.x, it.y) }
        val shownText = if (mm != null) plain(MeasureMath.inUnit(mm, outUnit)) + " " + MeasureMath.UNITS[outUnit].first else ""
        val flat = remember(bmp, points.toList(), refLabel, tgtLabel) { ArPhotoKit.annotateFlat(bmp, pts, refLabel, tgtLabel ?: "", "", null, bar = false) }
        val auto = com.lantechbd.onemate.engine.ArMath.cropRect(pts.map { it[0].toDouble() }, pts.map { it[1].toDouble() }, bmp.width.toDouble(), bmp.height.toDouble(), 0.15)
        ArCropDialog(
            flat, auto, auto,
            onSave = { frame ->
                cropOpen = false
                ArPhotoKit.save(context, ArPhotoKit.annotateFlat(bmp, pts, refLabel, tgtLabel ?: "", shownText, frame))
            },
            onCancel = { cropOpen = false },
        )
    }
}
