package com.lantechbd.onemate.ui

import androidx.compose.ui.graphics.Color
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.engine.ResultScenes
import com.lantechbd.onemate.engine.Scene

/** Everything a result picture is made from: the tool, what was typed, the answers and the numbers for the drawing. */
internal class ResultData(
    val title: String,
    val kind: String,
    val inputs: List<Pair<String, String>>,
    val rows: List<Pair<String, String>>,
    /** Name of the drawing for this tool kind (see ResultScenes.diagram), or null for a board of values only. */
    val diagramId: String? = null,
    val values: List<Double> = emptyList(),
    /** Drawings made by the tool itself, each with a name (given dark or light); used instead of [diagramId] when there are any. */
    val figures: List<Pair<String, (Boolean) -> List<com.lantechbd.onemate.engine.Shape>?>> = emptyList(),
)

private fun stampNow(): String = java.text.SimpleDateFormat("d MMM yyyy, HH:mm", java.util.Locale.getDefault()).format(java.util.Date())

/** The stamp line the user chose in the Settings for [tool]; empty when the stamp is switched off. */
internal fun stampLine(context: android.content.Context, tool: String): String {
    val version = try { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "" } catch (ex: Exception) { "" }
    val place = try { com.lantechbd.onemate.data.Geo.placeOf(com.lantechbd.onemate.data.Geo.stamp()) } catch (ex: Exception) { "" }
    return com.lantechbd.onemate.engine.StampOptions.line(UiSettings.stamp, tool, version, stampNow(), place)
}

/** The drawing of a result (the tool's own figure, or the one named by its kind), or null when it has none. */
internal fun figureOf(data: ResultData, dark: Boolean, index: Int = 0): List<com.lantechbd.onemate.engine.Shape>? =
    if (data.figures.isNotEmpty()) data.figures.getOrNull(index)?.second?.invoke(dark) else data.diagramId?.let { ResultScenes.diagram(it, data.values, dark) }

/** v0.1.408 (owner picture E156-2.5): the light card picture: the kind and the typed values under the title, the answers in tiles. */
internal fun lightBoardOf(context: android.content.Context, data: ResultData, style: Int): Scene =
    ResultScenes.cardBoard(
        data.title, (listOf(data.kind) + data.inputs.map { it.second }).filter { it.isNotEmpty() }.joinToString(" · "),
        data.rows, "", stampNow(), style, stampLine(context, data.title),
    )

/** The board of a result, drawn in white or black, with the stamp line of the Settings. */
internal fun boardOf(context: android.content.Context, data: ResultData, dark: Boolean, figure: Int = 0): Scene =
    ResultScenes.board(
        data.title, data.kind, data.inputs, data.rows, figureOf(data, dark, figure), dark, stampLine(context, data.title),
        UiSettings.stamp.pos, com.lantechbd.onemate.engine.StampOptions.fontSize(UiSettings.stamp),
    )

/**
 * The result of the tool on screen. Every tool page reports its answer here with [ReportResult]; the bar at the bottom of
 * the tool area ([PictureHost]) then shows a small live picture, and opens the full picture panel.
 */
internal object PictureBus {
    var data by mutableStateOf<ResultData?>(null)
    var paste: ((String) -> Unit)? = null
    /** True while the full picture panel is open. */
    var open by mutableStateOf(false)
}

/**
 * Keeps the answer of a tool page in the history (name = the tool, text starts with a gear mark). It waits until the numbers stop
 * changing; later changes on the same page and the same kind of the tool update the same entry instead of adding new ones.
 */
@Composable
internal fun RecordHistory(tool: String, kind: String, expression: String, result: String) {
    val context = LocalContext.current
    val ids = remember { HashMap<String, String>() }
    // True while an answer is waiting to be saved
    val pending = remember { booleanArrayOf(false) }
    val save: () -> Unit = save@{
        pending[0] = false
        if (tool.isEmpty() || result.isBlank()) return@save
        val repo = (context.applicationContext as com.lantechbd.onemate.OneMateApp).history
        val key = "$tool|$kind"
        val text = com.lantechbd.onemate.data.TOOL_MARK + (if (kind.isNotBlank() && kind != tool) "$kind  " else "") + expression.trim()
        val shown = result.take(600)
        val id = ids[key]
        if (id == null) ids[key] = repo.add(text.trim(), shown, "", tool)
        else repo.updateText(id, text.trim(), shown)
    }
    val saveNow by androidx.compose.runtime.rememberUpdatedState(save)
    LaunchedEffect(tool, kind, expression, result) {
        if (tool.isEmpty() || result.isBlank()) return@LaunchedEffect
        pending[0] = true
        // Wait until the user stops typing
        kotlinx.coroutines.delay(800)
        saveNow()
    }
    // Leaving the page before the wait is over still keeps the answer
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { if (pending[0]) saveNow() } }
}

/** Called by a tool page: [data] is its current result (null while there is none); [onPaste] takes clipboard text into the tool. */
@Composable
internal fun ReportResult(data: ResultData?, record: Boolean = true, onPaste: ((String) -> Unit)? = null) {
    // Every tool answer is also kept in the history, under the name of the tool
    RecordHistory(
        if (record) data?.title ?: "" else "",
        data?.kind?.substringBefore(':') ?: "",
        if (data == null) "" else (data.kind.substringAfter(':', "").trim()) + (if (data.inputs.isEmpty()) "" else "  " + data.inputs.joinToString(", ") { it.first + " = " + it.second }),
        data?.rows?.joinToString(";  ") { it.first + " = " + it.second } ?: "",
    )
    // The shared state is written only when the result really changed; a new object with the same content must not
    // wake the page again (that would loop)
    SideEffect {
        val cur = PictureBus.data
        val same = if (cur == null || data == null) cur == null && data == null else
            cur.title == data.title && cur.kind == data.kind && cur.inputs == data.inputs && cur.rows == data.rows &&
                cur.values == data.values && cur.diagramId == data.diagramId && cur.figures.map { it.first } == data.figures.map { it.first }
        if (!same) PictureBus.data = data
        PictureBus.paste = onPaste
    }
    DisposableEffect(Unit) { onDispose { PictureBus.data = null; PictureBus.paste = null } }
}

/**
 * The area of the tool pages. The full picture panel opens over it; the small live bar ([PicturePeek]) is placed by each
 * page itself, just above its keypad.
 */
@Composable
internal fun PictureHost(modifier: Modifier, key: Any?, content: @Composable () -> Unit) {
    LaunchedEffect(key) { PictureBus.open = false }
    val data = PictureBus.data
    // v0.1.248.1: no swipe-up here any more; the picture opens only from the handle (tap) or from step 6 of the page
    Box(
        modifier,
    ) {
        content()
        if (PictureBus.open && data != null) ResultPanel(data, onClose = { PictureBus.open = false }, onPaste = PictureBus.paste)
    }
}

/** Colours people can give the pull handle (0 = follow the accent colour). */
internal val HANDLE_COLORS = listOf(
    0, 0xFFFFB020.toInt(), 0xFFFF7043.toInt(), 0xFFE53935.toInt(), 0xFFEC407A.toInt(), 0xFF8E24AA.toInt(),
    0xFF3F51B5.toInt(), 0xFF1E88E5.toInt(), 0xFF00ACC1.toInt(), 0xFF43A047.toInt(), 0xFFF2F2EE.toInt(), 0xFF9E9E9E.toInt(),
)

/** The colour of the pull handles now. */
internal fun handleTint(): androidx.compose.ui.graphics.Color =
    if (UiSettings.handleColor == 0) GColors.Amber else androidx.compose.ui.graphics.Color(UiSettings.handleColor)

/** A row of round colour choices for the handle (the first one means "the accent colour"). */
@Composable
internal fun HandleColorPicker(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Row(modifier.wheelArea(sideways = true).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        HANDLE_COLORS.forEach { c ->
            val chosen = UiSettings.handleColor == c
            Box(
                Modifier.size(30.dp).clip(androidx.compose.foundation.shape.CircleShape)
                    .background(if (c == 0) GColors.Amber else androidx.compose.ui.graphics.Color(c))
                    .border(if (chosen) 3.dp else 1.dp, if (chosen) GColors.TextPrimary else Color.Transparent, androidx.compose.foundation.shape.CircleShape)
                    .clickable { UiSettings.saveHandleColor(context, c) },
                contentAlignment = Alignment.Center,
            ) { if (c == 0) BasicText("A", style = label(12, GColors.Ink, FontWeight.Bold)) }
        }
    }
}

/**
 * A wide, low pill with a grip line and an arrow: tap it to open (or fold) something. The pill is solid; the arrow
 * slowly rises until half of it is outside the top edge and goes back in, so it is clear that something can be pulled out.
 * [up] says which way the arrow points; [onUp] runs on a tap or an upward drag, [onDown] on a downward drag.
 * In developer mode a tap opens the colour editor of the handle instead.
 */
@Composable
internal fun PullHandle(up: Boolean, onUp: () -> Unit, modifier: Modifier = Modifier, onDown: () -> Unit = {}) {
    var pulled by remember { mutableStateOf(0f) }
    var editing by remember { mutableStateOf(false) }
    val bounce = androidx.compose.animation.core.rememberInfiniteTransition(label = "pull")
    val lift by bounce.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(1100, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "lift",
    )
    val tint = handleTint()
    // Room above the pill: half of the arrow comes out there
    Box(modifier.fillMaxWidth().height(34.dp), contentAlignment = Alignment.BottomCenter) {
        Box(
            Modifier.width(88.dp).height(22.dp)
                .mouseGrab(clickWaits = true)
                .clickable { if (UiSettings.devMode) editing = true else if (up) onUp() else onDown() },
            // v0.1.248.1: tap only; dragging the handle no longer opens anything
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp)).background(GColors.SurfaceHigh))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.width(30.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(tint))
                Box(Modifier.graphicsLayer { translationY = (if (up) -1f else 1f) * lift * 11.dp.toPx() }) {
                    SvgIcon(listOf(if (up) "M6 15l6-6 6 6" else "M6 9l6 6 6-6"), 16.dp, tint, 3.2f)
                }
            }
        }
    }
    if (editing) {
        MouseDialog({ editing = false }) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(GColors.Surface).blockTaps().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BasicText(t("Pull handle colour", "হাতলের রং"), style = label(18, GColors.TextPrimary, FontWeight.SemiBold))
                HandleColorPicker()
                RefButton(t("Done", "হয়েছে"), { editing = false })
            }
        }
    }
}

/** The handle above the value boxes of a page. Tap it, or drag it up, to open the result picture. */
@Composable
internal fun PicturePeek(modifier: Modifier = Modifier) {
    val data = PictureBus.data
    if (data != null) PullHandle(up = true, onUp = { PictureBus.open = true }, modifier = modifier)
}

/**
 * The full-screen result picture: the coloured board (white or black), zoom with the hand tool, and Export, Share,
 * Copy and Paste. [onPaste] puts clipboard text into the tool when it can take it.
 * v0.1.248: [embedded] shows the same picture as a step inside a scrolling page: no header, no Close button, the board is as
 * high as the picture needs, and the page stays open after Paste.
 */
@Composable
internal fun ResultPanel(data: ResultData, onClose: () -> Unit, onPaste: ((String) -> Unit)? = null, embedded: Boolean = false) {
    val context = LocalContext.current
    var dark by remember { mutableStateOf(false) }
    var format by remember { mutableStateOf(ExportFormat.PNG) }
    var figure by remember(data.title, data.kind) { mutableStateOf(0) }
    // v0.1.408 (owner picture E156-2.5): on a page in the light look the picture is the white card with the logo
    val light = embedded && WhiteLook.on
    var lightStyle by remember { mutableStateOf(0) }
    val scene = remember(data, dark, figure, UiSettings.stamp, light, lightStyle) {
        if (light) lightBoardOf(context, data, lightStyle) else boardOf(context, data, dark, figure)
    }
    val csv = remember(data) { ResultScenes.csv(data.title, data.kind, data.inputs, data.rows) }
    val text = remember(data) { ResultScenes.text(data.title, data.kind, data.inputs, data.rows) }
    val zoom = rememberZoomState()
    if (!embedded) BackHandler { onClose() }

    fun note(how: String) = ExportStore.record(context, data.title, format.label, how, scene, csv, text)
    // "export" or "share" while the sheet with the file types is open
    var sheetFor by remember { mutableStateOf<String?>(null) }

    Box(if (embedded) Modifier.fillMaxWidth() else Modifier.fillMaxSize()) {
    Column(
        if (embedded) Modifier.fillMaxWidth() else Modifier.fillMaxSize().background(GColors.Background).pointerInput(Unit) { /* the panel covers the tool: touches stop here */ }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (light) {
            // The picture on a white card with a soft shadow, no edge line
            val shape = RoundedCornerShape(18.dp)
            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp).whiteSoft(shape).clip(shape).background(Color(scene.bg))) {
                val w = maxWidth
                val h = w * (scene.height / scene.width).toFloat()
                Canvas(Modifier.size(w, h)) {
                    drawIntoCanvas { c -> SceneDraw.draw(c.nativeCanvas, scene, size.width / scene.width.toFloat()) }
                }
            }
            // Save, Share and Copy in the soft blue button style
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    Triple(t("Save", "সেভ"), listOf("M12 4v11", "M7 10l5 5 5-5", "M5 20h14"), { sheetFor = "export" }),
                    Triple(t("Share", "শেয়ার"), listOf("M18 5m-2.5 0a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0", "M6 12m-2.5 0a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0", "M18 19m-2.5 0a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0", "M8.2 10.8l7.6-4.4", "M8.2 13.2l7.6 4.4"), { sheetFor = "share" }),
                    Triple(t("Copy", "কপি"), listOf("M10 8h10v12H10z", "M16 8V5a1 1 0 0 0-1-1H5a1 1 0 0 0-1 1v10a1 1 0 0 0 1 1h3"), {
                        if (ExportKit.copyPicture(context, data.title, scene)) {
                            note(t("Picture copied", "ছবি কপি করা"))
                            ExportKit.saidCopied(context)
                        }
                    }),
                ).forEach { (name, icon, act) ->
                    val b = RoundedCornerShape(22.dp)
                    Row(
                        Modifier.weight(1f).height(44.dp).whiteSoft(b).clip(b).background(WhiteLook.EqSoft).clickable { act() },
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SvgIcon(icon, 18.dp, WhiteLook.BlueDeep, 2f)
                        Spacer(Modifier.width(7.dp))
                        BasicText(name, maxLines = 1, style = label(14, WhiteLook.BlueDeep, FontWeight.SemiBold))
                    }
                }
            }
            // The colour of the picture
            Row(Modifier.fillMaxWidth().padding(top = 4.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("PICTURE", "ছবি"), modifier = Modifier.weight(1f), style = label(10, GColors.TextSecondary, FontWeight.SemiBold).copy(letterSpacing = androidx.compose.ui.unit.TextUnit(0.8f, androidx.compose.ui.unit.TextUnitType.Sp)))
                Row(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFF3F5F8)).padding(3.dp)) {
                    listOf(t("White", "সাদা"), t("Soft blue", "হালকা নীল"), t("Black", "কালো")).forEachIndexed { i, name ->
                        val on = i == lightStyle
                        BasicText(
                            name,
                            modifier = Modifier.then(if (on) Modifier.whiteSoft(RoundedCornerShape(9.dp)) else Modifier).clip(RoundedCornerShape(9.dp))
                                .background(if (on) Color(0xFFFFFFFE) else Color.Transparent).clickable { lightStyle = i }.padding(horizontal = 11.dp, vertical = 5.dp),
                            style = label(12, if (on) WhiteLook.BlueDeep else GColors.TextSecondary, FontWeight.SemiBold),
                        )
                    }
                }
            }
            return@Column
        }
        if (!embedded) ToolHeader(t("Result picture", "ফলাফলের ছবি"), onClose, toolHelp("resultpic"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RefChip(t("White board", "সাদা বোর্ড"), !dark) { dark = false }
            RefChip(t("Black board", "কালো বোর্ড"), dark) { dark = true }
            // The stamp line (name, version, date...) can be switched here; its details are in the Settings
            RefChip(t("Stamp", "স্ট্যাম্প"), UiSettings.stamp.on) { UiSettings.saveStamp(context, UiSettings.stamp.copy(on = !UiSettings.stamp.on)) }
        }
        // A tool with several drawings (for example a histogram and a box plot) lets the user pick one
        if (data.figures.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            data.figures.forEachIndexed { i, f -> RefChip(f.first, figure == i) { figure = i } }
        }
        // The board: pinch to zoom, hand tool to move, the toolbar for the steps and Default
        // v0.1.254: on a page the board can be made taller or shorter by dragging the grip under it
        var naturalPx by remember { mutableStateOf(0) }
        var extraPx by remember { mutableStateOf(0f) }
        val boardDensity = androidx.compose.ui.platform.LocalDensity.current
        val boardMod = if (embedded) {
            if (extraPx != 0f && naturalPx > 0) Modifier.fillMaxWidth().height(with(boardDensity) { (naturalPx + extraPx).toDp() })
            else Modifier.fillMaxWidth().aspectRatio((scene.width / scene.height).toFloat().coerceIn(0.4f, 3f))
                .onSizeChanged { naturalPx = it.height }
        } else Modifier.weight(1f).fillMaxWidth()
        Box(
            boardMod.clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh),
        ) {
            // The width is read outside the scrolling box, which would give it endless room
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val w = maxWidth
                val h = w * (scene.height / scene.width).toFloat()
                Box(Modifier.fillMaxSize().pinchZoom(zoom).verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState())) {
                    Box(Modifier.zoomScale(zoom.scale)) {
                        Canvas(Modifier.size(w, h)) {
                            drawIntoCanvas { c -> SceneDraw.draw(c.nativeCanvas, scene, size.width / scene.width.toFloat()) }
                        }
                    }
                }
            }
            ZoomBar(zoom, Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp))
        }
        // v0.1.259: the drag grip that resized the board is gone (a touch on it while scrolling resized the board)
        // Export and Share open a sheet with the file types; Close is in the same row
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RefButton(t("Export", "এক্সপোর্ট"), { sheetFor = "export" }, modifier = Modifier.weight(1f))
            RefButton(t("Share", "শেয়ার"), { sheetFor = "share" }, modifier = Modifier.weight(1f), filled = false)
            if (!embedded) RefButton(t("✕ Close", "✕ বন্ধ"), onClose, modifier = Modifier.weight(1f), filled = false)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RefButton(t("Copy text", "লেখা কপি"), {
                ExportKit.copyText(context, text)
                note(t("Text copied", "লেখা কপি করা"))
                ExportKit.saidCopied(context)
            }, modifier = Modifier.weight(1f), filled = false)
            RefButton(t("Copy picture", "ছবি কপি"), {
                if (ExportKit.copyPicture(context, data.title, scene)) {
                    note(t("Picture copied", "ছবি কপি করা"))
                    ExportKit.saidCopied(context)
                }
            }, modifier = Modifier.weight(1f), filled = false)
            if (onPaste != null) {
                RefButton(t("Paste", "পেস্ট"), {
                    val clip = ExportKit.pasteText(context)
                    if (clip != null) { onPaste(clip); if (!embedded) onClose() } else Toast.makeText(context, t("Nothing to paste", "পেস্ট করার কিছু নেই"), Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.weight(1f), filled = false)
            }
        }
    }
    // v0.1.248: the list of file types, shared by the bottom sheet (full page) and the dialog (embedded)
    val sheetItems: @Composable androidx.compose.foundation.layout.ColumnScope.(String) -> Unit = { mode ->
                BasicText(
                    if (mode == "export") t("Export as", "এই ফরম্যাটে এক্সপোর্ট") else t("Share as", "এই ফরম্যাটে শেয়ার"),
                    style = label(17, GColors.TextPrimary, FontWeight.Bold),
                )
                ExportFormat.values().toList().chunked(3).forEach { rowFormats ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowFormats.forEach { f ->
                            RefButton(f.label, {
                                format = f
                                sheetFor = null
                                if (mode == "export") {
                                    val ok = ExportKit.saveToDownloads(context, data.title, f, ExportKit.bytes(f, scene, csv, text))
                                    if (ok) {
                                        note(t("Saved in Downloads/OneMate", "Downloads/OneMate-এ রাখা"))
                                        Toast.makeText(context, t("Saved in Downloads/OneMate", "Downloads/OneMate-এ রাখা হয়েছে"), Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    ExportKit.share(context, data.title, f, ExportKit.bytes(f, scene, csv, text))
                                    note(t("Shared", "শেয়ার করা"))
                                }
                            }, modifier = Modifier.weight(1f), filled = false)
                        }
                        repeat(3 - rowFormats.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
    }
    if (!embedded) sheetFor?.let { mode ->
        val noRipple = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        Box(
            Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.5f)).clickable(interactionSource = noRipple, indication = null) { sheetFor = null },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(GColors.Surface)
                    .clickable(interactionSource = noRipple, indication = null) { }.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                sheetItems(mode)
            }
        }
    }
    if (embedded) sheetFor?.let { mode ->
        MouseDialog({ sheetFor = null }, sidePadding = 12.dp) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(GColors.Surface).blockTaps().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                sheetItems(mode)
            }
        }
    }
    }
}

