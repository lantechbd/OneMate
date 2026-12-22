package com.lantechbd.onemate.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.lantechbd.onemate.data.AiExplain
import com.lantechbd.onemate.engine.CropRect
import com.lantechbd.onemate.engine.Features
import java.io.File
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

internal fun activityOf(context: Context): Activity? {
    var c: Context? = context
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/** Takes a picture of what is on the screen right now; [done] gets null when the phone could not make one. */
internal fun captureScreen(context: Context, done: (Bitmap?) -> Unit) {
    val activity = activityOf(context) ?: return done(null)
    val view = activity.window.decorView
    if (view.width <= 0 || view.height <= 0) return done(null)
    val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
    try {
        PixelCopy.request(activity.window, bitmap, { code -> done(if (code == PixelCopy.SUCCESS) bitmap else null) }, Handler(Looper.getMainLooper()))
    } catch (e: Exception) {
        done(null)
    }
}

/** The whole-page capture part of the tool header box: one tap takes the page picture (no crop). */
@Composable
internal fun FullSnapPart(modifier: Modifier) {
    val context = LocalContext.current
    var shot by remember { mutableStateOf<Bitmap?>(null) }
    Box(
        modifier.clickable {
            captureScreen(context) { b ->
                if (b != null) shot = b
                else Toast.makeText(context, t("The page picture could not be taken.", "পেজের ছবি তোলা যায়নি।"), Toast.LENGTH_SHORT).show()
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        SvgIcon(listOf("M4 8V5a1 1 0 0 1 1-1h3", "M16 4h3a1 1 0 0 1 1 1v3", "M20 16v3a1 1 0 0 1-1 1h-3", "M8 20H5a1 1 0 0 1-1-1v-3", "M12 10a2 2 0 1 0 0.01 0"), 18.dp, GColors.AmberText, 2f)
    }
    shot?.let { SnapDialog(it, crop = false) { shot = null } }
}

/** The page-capture part of the top bar chip: takes a picture of the screen and opens the crop screen. */
@Composable
internal fun SnapSlot(modifier: Modifier) {
    val context = LocalContext.current
    var shot by remember { mutableStateOf<Bitmap?>(null) }
    Box(
        modifier.clickable {
            captureScreen(context) { b ->
                if (b != null) shot = b
                else Toast.makeText(context, t("The page picture could not be taken.", "পেজের ছবি তোলা যায়নি।"), Toast.LENGTH_SHORT).show()
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        SvgIcon(if (WhiteLook.on) HeaderIcons.Crop else listOf("M6 2v14a2 2 0 0 0 2 2h14", "M18 22V8a2 2 0 0 0-2-2H2"), hdSize(19.dp), GColors.TextPrimary, hdLine(2f))
    }
    shot?.let { SnapDialog(it) { shot = null } }
}

/**
 * Page capture as a plain action (used by the three-dot menu). The returned function waits a moment so the menu is gone,
 * then takes the picture and opens the crop screen.
 */
@Composable
internal fun rememberSnapAction(): () -> Unit {
    val context = LocalContext.current
    var shot by remember { mutableStateOf<Bitmap?>(null) }
    var ask by remember { mutableStateOf(0) }
    LaunchedEffect(ask) {
        if (ask > 0) {
            kotlinx.coroutines.delay(250L)
            captureScreen(context) { b ->
                if (b != null) shot = b
                else Toast.makeText(context, t("The page picture could not be taken.", "পেজের ছবি তোলা যায়নি।"), Toast.LENGTH_SHORT).show()
            }
        }
    }
    shot?.let { SnapDialog(it) { shot = null } }
    return { ask += 1 }
}

/** The cropped picture as the bytes of a PNG, JPG, SVG (the picture inside it) or PDF file. */
private fun snapBytes(bmp: Bitmap, format: ExportFormat): ByteArray {
    fun encode(f: Bitmap.CompressFormat, q: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        bmp.compress(f, q, out)
        return out.toByteArray()
    }
    return when (format) {
        ExportFormat.JPG -> {
            // JPG has no transparency: paint the picture on white first
            val flat = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
            val c = android.graphics.Canvas(flat)
            c.drawColor(android.graphics.Color.WHITE)
            c.drawBitmap(bmp, 0f, 0f, null)
            val out = java.io.ByteArrayOutputStream()
            flat.compress(Bitmap.CompressFormat.JPEG, 95, out)
            out.toByteArray()
        }
        ExportFormat.PDF -> {
            val doc = android.graphics.pdf.PdfDocument()
            val page = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(bmp.width, bmp.height, 1).create())
            page.canvas.drawBitmap(bmp, 0f, 0f, null)
            doc.finishPage(page)
            val out = java.io.ByteArrayOutputStream()
            doc.writeTo(out)
            doc.close()
            out.toByteArray()
        }
        ExportFormat.SVG -> {
            val b64 = android.util.Base64.encodeToString(encode(Bitmap.CompressFormat.PNG, 100), android.util.Base64.NO_WRAP)
            ("<svg xmlns=\"http://www.w3.org/2000/svg\" xmlns:xlink=\"http://www.w3.org/1999/xlink\" width=\"${bmp.width}\" height=\"${bmp.height}\" viewBox=\"0 0 ${bmp.width} ${bmp.height}\">" +
                "<image width=\"${bmp.width}\" height=\"${bmp.height}\" xlink:href=\"data:image/png;base64,$b64\"/></svg>").toByteArray()
        }
        else -> encode(Bitmap.CompressFormat.PNG, 100)
    }
}

/** The page picture with a frame to crop: share it to another AI app, read the text in it, or ask the OneMate AI. */
@Composable
private fun SnapDialog(shot: Bitmap, crop: Boolean = true, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // The picture being edited: rotating, flipping and the clear-text filter work on it; the frame and the four corners are fractions of it
    var work by remember { mutableStateOf(shot) }
    var enhanced by remember { mutableStateOf(false) }
    var perspective by remember { mutableStateOf(false) }
    var frame by remember { mutableStateOf(CropRect()) }
    var quad by remember { mutableStateOf(FULL_QUAD) }
    // The last few edits, so Undo can take them back one by one
    val undo = remember { mutableStateListOf<SnapStep>() }
    val shownBmp = remember(work, enhanced) { if (enhanced) enhanceForText(work) else work }
    fun remember5() {
        undo.add(SnapStep(work, frame, perspective, quad, enhanced))
        while (undo.size > 5) undo.removeAt(0)
    }
    fun turn(m: android.graphics.Matrix) {
        remember5()
        work = Bitmap.createBitmap(work, 0, 0, work.width, work.height, m, true)
        frame = CropRect(); quad = FULL_QUAD
    }
    fun undoStep() {
        if (undo.isEmpty()) return
        val st = undo.removeAt(undo.size - 1)
        work = st.bmp; frame = st.frame; perspective = st.perspective; quad = st.quad; enhanced = st.enhanced
    }
    fun resetAll() {
        remember5()
        work = shot; frame = CropRect(); quad = FULL_QUAD; perspective = false; enhanced = false
    }
    fun togglePerspective() {
        remember5()
        if (!perspective) {
            quad = listOf(Offset(frame.l, frame.t), Offset(frame.r, frame.t), Offset(frame.r, frame.b), Offset(frame.l, frame.b))
            perspective = true
        } else {
            val l = quad.minOf { it.x }; val r = quad.maxOf { it.x }; val t = quad.minOf { it.y }; val b = quad.maxOf { it.y }
            frame = if (r - l >= CropRect.MIN && b - t >= CropRect.MIN) CropRect(l, t, r, b) else CropRect()
            perspective = false
        }
    }
    var busy by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf<String?>(null) }
    var format by remember { mutableStateOf(ExportFormat.PNG) }

    fun cropped(): Bitmap {
        // The whole-page capture is used as it is
        if (!crop) return shot
        // Four corners: the area inside is straightened into a rectangle
        if (perspective) return warp(shownBmp, quad.map { Offset(it.x * shownBmp.width, it.y * shownBmp.height) })
        val p = frame.pixels(shownBmp.width, shownBmp.height)
        return Bitmap.createBitmap(shownBmp, p[0], p[1], p[2], p[3])
    }

    fun share() {
        try {
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(dir, "onemate-page.png")
            file.outputStream().use { cropped().compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, t("Please explain what is in this picture and solve it step by step.", "এই ছবিতে কী আছে ব্যাখ্যা করুন এবং ধাপে ধাপে সমাধান করুন।"))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, null))
        } catch (e: Exception) {
            Toast.makeText(context, t("Could not share the picture.", "ছবি শেয়ার করা যায়নি।"), Toast.LENGTH_SHORT).show()
        }
    }

    // The cropped part goes on the clipboard as a picture, so it can be pasted into another app
    fun copyImage() {
        try {
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(dir, "onemate-copy.png")
            file.writeBytes(snapBytes(cropped(), ExportFormat.PNG))
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newUri(context.contentResolver, "OneMate", uri))
            ExportKit.saidCopied(context, t("Picture copied", "ছবি কপি হয়েছে"))
        } catch (e: Exception) {
            Toast.makeText(context, t("Could not copy the picture.", "ছবি কপি করা যায়নি।"), Toast.LENGTH_SHORT).show()
        }
    }

    fun saveFile() {
        val ok = ExportKit.saveToDownloads(context, "OneMate page", format, snapBytes(cropped(), format))
        if (ok) Toast.makeText(context, t("Saved in Downloads/OneMate", "Downloads/OneMate-এ রাখা হয়েছে"), Toast.LENGTH_SHORT).show()
    }

    fun shareFile() = ExportKit.share(context, "OneMate page", format, snapBytes(cropped(), format))

    fun readText() {
        busy = true
        answer = null
        scope.launch {
            answer = try {
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val text = recognizer.process(InputImage.fromBitmap(cropped(), 0)).await().text.trim()
                text.ifEmpty { t("No text was found in the cropped part.", "ক্রপ করা অংশে কোনো লেখা পাওয়া যায়নি।") }
            } catch (e: Exception) {
                t("The text could not be read.", "লেখাটি পড়া যায়নি।")
            }
            busy = false
        }
    }

    fun askAi() {
        if (!Features.allowed(Features.AI)) {
            answer = t("AI explanations are a premium feature.", "এআই ব্যাখ্যা একটি প্রিমিয়াম ফিচার।")
            return
        }
        busy = true
        answer = null
        scope.launch {
            answer = when (val r = AiExplain.explain(cropped(), UiSettings.shownBangla)) {
                is AiExplain.Result.Text -> r.text
                is AiExplain.Result.Problem -> r.message
            }
            busy = false
        }
    }

    // Crop screen (v0.1.203): the picture fills the whole screen. One small arrow handle sits on the right edge; a tap slides out
    // a dark capsule (Share, Edit, Copy image, Close). Share and Edit open a small panel to the left of the capsule.
    var open by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf(0) }
    val amber = GColors.Amber
    val dark = Color(0xFF101010)
    val line = Color.White.copy(alpha = 0.14f)
    fun closeAll() { open = false; panel = 0 }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        // v0.1.380 (sample E74-A): the simple light look shows the picture on a dark backdrop so it stands apart from the app
        val lightSnap = WhiteLook.on
        Box(Modifier.fillMaxSize().background(if (lightSnap) Color(0xFF1F2125) else GColors.Background)) {
            if (crop) CropCanvas(shownBmp, frame, { frame = it }, perspective, quad, { quad = it }, if (lightSnap) Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 36.dp) else Modifier.fillMaxSize())
            else androidx.compose.foundation.Image(
                bitmap = shot.asImageBitmap(), contentDescription = null,
                modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            )
            val shownAnswer = answer
            if (busy || shownAnswer != null) {
                Column(
                    Modifier.align(Alignment.BottomCenter).padding(start = 12.dp, end = 64.dp, bottom = 12.dp).fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)).background(GColors.Surface).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(Modifier.heightIn(max = 190.dp).verticalScroll(rememberScrollState())) {
                        BasicText(
                            if (busy) t("Working…", "কাজ চলছে…") else shownAnswer.orEmpty(),
                            style = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontFamily = InterFamily),
                        )
                    }
                    if (!busy && shownAnswer != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolPill(t("Copy", "কপি")) {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("OneMate", shownAnswer))
                                ExportKit.saidCopied(context)
                            }
                            ToolPill(t("Hide", "লুকান")) { answer = null }
                        }
                    }
                }
            }
            if (lightSnap) Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
                // v0.1.380: white panels and a white button column with words (samples E75-B, E76, E77)
                val card = RoundedCornerShape(20.dp)
                val cardMod = Modifier.padding(end = 8.dp).shadow(12.dp, card).clip(card).background(WhiteLook.Num).padding(12.dp)
                if (open && panel == 1) {
                    Column(cardMod.width(212.dp)) {
                        BasicText(t("File type", "ফাইলের ধরন"), style = TextStyle(color = SnapLight.Soft, fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                        Spacer(Modifier.height(7.dp))
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SnapLight.Seg).padding(3.dp)) {
                            listOf(ExportFormat.PNG, ExportFormat.JPG, ExportFormat.SVG, ExportFormat.PDF).forEach { f ->
                                val on = format == f
                                Box(
                                    Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(9.dp)).background(if (on) WhiteLook.Num else Color.Transparent).clickable { format = f },
                                    contentAlignment = Alignment.Center,
                                ) { BasicText(f.label, maxLines = 1, style = TextStyle(color = if (on) SnapLight.Blue else SnapLight.Ink2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)) }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        val rows = listOf(
                            Triple(SnapLight.Download, t("Save", "সেভ") to t("Downloads/OneMate", "Downloads/OneMate"), SnapLight.Blue),
                            Triple(ICON_SHARE, t("Share file", "ফাইল শেয়ার") to t("WhatsApp, email…", "হোয়াটসঅ্যাপ, ইমেইল…"), SnapLight.Ink),
                            Triple(SnapLight.TextIcon, t("Read text", "লেখা পড়ো") to t("Copy the words", "লেখা কপি করুন"), SnapLight.Ink),
                            Triple(SnapLight.Sparkle, t("Ask AI", "এআই ব্যাখ্যা") to t("Explain step by step", "ধাপে ধাপে ব্যাখ্যা"), GColors.Amber),
                            Triple(SnapLight.Send, t("Send to AI", "এআই-তে পাঠান") to t("Open in an AI app", "এআই অ্যাপে খুলুন"), SnapLight.Ink),
                        )
                        val acts = listOf({ saveFile() }, { shareFile() }, { readText() }, { askAi() }, { share() })
                        rows.forEachIndexed { k, (icon, words, tint) ->
                            if (k > 0) Box(Modifier.padding(start = 48.dp).fillMaxWidth().height(1.dp).background(SnapLight.Line))
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { acts[k](); closeAll() }.padding(horizontal = 4.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(SnapLight.Tile), contentAlignment = Alignment.Center) { SvgIcon(icon, 19.dp, tint, 1.8f) }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    BasicText(words.first, maxLines = 1, style = TextStyle(color = SnapLight.Ink, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                                    BasicText(words.second, maxLines = 1, style = TextStyle(color = SnapLight.Mute, fontSize = 10.5.sp, fontFamily = InterFamily))
                                }
                                SvgIcon(listOf("M9 6l6 6-6 6"), 14.dp, SnapLight.Chevron, 2f)
                            }
                        }
                    }
                }
                if (open && panel == 2 && crop) {
                    Column(cardMod.width(200.dp)) {
                        BasicText(t("Edit the picture", "ছবি এডিট"), style = TextStyle(color = SnapLight.Soft, fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                        Spacer(Modifier.height(8.dp))
                        @Composable
                        fun Tile(icon: List<String>, word: String, on: Boolean, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
                            val ink = if (on) SnapLight.Blue else SnapLight.Ink
                            Column(
                                modifier.clip(RoundedCornerShape(14.dp)).background(if (on) SnapLight.BlueSoft else SnapLight.Tile)
                                    .clickable(enabled = enabled, onClick = onClick).padding(top = 10.dp, bottom = 8.dp)
                                    .graphicsLayer { alpha = if (enabled) 1f else 0.4f },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                SvgIcon(icon, 21.dp, ink, 1.8f)
                                Spacer(Modifier.height(5.dp))
                                BasicText(word, maxLines = 1, style = TextStyle(color = if (on) SnapLight.Blue else SnapLight.Ink2, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Tile(ICON_ROT_LEFT, t("Turn left", "বামে ঘোরান"), false, Modifier.weight(1f)) { turn(android.graphics.Matrix().apply { postRotate(-90f) }) }
                            Tile(ICON_ROT_RIGHT, t("Turn right", "ডানে ঘোরান"), false, Modifier.weight(1f)) { turn(android.graphics.Matrix().apply { postRotate(90f) }) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Tile(ICON_FLIP_H, t("Flip side", "পাশে উল্টান"), false, Modifier.weight(1f)) { turn(android.graphics.Matrix().apply { postScale(-1f, 1f) }) }
                            Tile(ICON_FLIP_V, t("Flip up", "ওপরে উল্টান"), false, Modifier.weight(1f)) { turn(android.graphics.Matrix().apply { postScale(1f, -1f) }) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Tile(ICON_PERSPECTIVE, t("Perspective", "পার্সপেক্টিভ"), perspective, Modifier.weight(1f)) { togglePerspective() }
                            Tile(ICON_CONTRAST, t("Contrast", "কনট্রাস্ট"), enhanced, Modifier.weight(1f)) { remember5(); enhanced = !enhanced }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Tile(ICON_UNDO, t("Undo", "আনডু"), false, Modifier.weight(1f), enabled = undo.isNotEmpty()) { undoStep() }
                            Tile(ICON_RESET, t("Reset", "রিসেট"), false, Modifier.weight(1f)) { resetAll() }
                        }
                    }
                }
                // The white handle: points left while closed, right while open
                val tabShape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)
                Box(
                    Modifier.size(width = 22.dp, height = 52.dp).shadow(8.dp, tabShape).clip(tabShape).background(WhiteLook.Num)
                        .clickable { if (open) closeAll() else open = true },
                    contentAlignment = Alignment.Center,
                ) { SvgIcon(listOf(if (open) "M9 6l6 6-6 6" else "M15 6l-6 6 6 6"), 16.dp, SnapLight.Soft, 2.2f) }
                if (open) {
                    val capShape = RoundedCornerShape(22.dp)
                    Column(
                        Modifier.padding(end = 6.dp).width(58.dp).shadow(12.dp, capShape).clip(capShape).background(WhiteLook.Num).padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        @Composable
                        fun Item(icon: List<String>, word: String, tint: Color, on: Boolean, onClick: () -> Unit) {
                            Column(
                                Modifier.width(52.dp).height(58.dp).clip(RoundedCornerShape(18.dp)).background(if (on) SnapLight.BlueSoft else Color.Transparent).clickable(onClick = onClick),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                            ) {
                                val ink = if (on) SnapLight.Blue else tint
                                SvgIcon(icon, 22.dp, ink, 1.8f)
                                Spacer(Modifier.height(3.dp))
                                BasicText(word, maxLines = 1, style = TextStyle(color = ink, fontSize = 9.5.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                            }
                        }
                        val sep: @Composable () -> Unit = { Box(Modifier.width(30.dp).height(1.dp).background(SnapLight.Line)) }
                        Item(ICON_SHARE, t("Share", "শেয়ার"), SnapLight.Blue, panel == 1) { panel = if (panel == 1) 0 else 1 }
                        sep()
                        if (crop) {
                            Item(ICON_EDIT, t("Edit", "এডিট"), SnapLight.Ink, panel == 2) { panel = if (panel == 2) 0 else 2 }
                            sep()
                        }
                        Item(listOf("M9 9h10v10H9z", "M5 15V5h10"), t("Copy", "কপি"), SnapLight.Ink, false) { copyImage() }
                        sep()
                        Item(Icons.Close, t("Close", "বন্ধ"), SnapLight.Red, false) { onClose() }
                    }
                }
            } else Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
                val panelShape = RoundedCornerShape(18.dp)
                val panelMod = Modifier.padding(end = 6.dp)
                    .snapShadow(panelShape).clip(panelShape).background(dark)
                    .snapBorder(panelShape, amber).padding(8.dp)
                if (open && panel == 1) {
                    // Share panel: file type, save, share the file, read the text, ask the AI
                    Column(panelMod.width(176.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RefChip(ExportFormat.PNG.label, format == ExportFormat.PNG, Modifier.weight(1f)) { format = ExportFormat.PNG }
                            RefChip(ExportFormat.JPG.label, format == ExportFormat.JPG, Modifier.weight(1f)) { format = ExportFormat.JPG }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RefChip(ExportFormat.SVG.label, format == ExportFormat.SVG, Modifier.weight(1f)) { format = ExportFormat.SVG }
                            RefChip(ExportFormat.PDF.label, format == ExportFormat.PDF, Modifier.weight(1f)) { format = ExportFormat.PDF }
                        }
                        SnapAction(t("Save", "সেভ"), Modifier.fillMaxWidth()) { saveFile(); closeAll() }
                        SnapAction(t("Share file", "ফাইল শেয়ার"), Modifier.fillMaxWidth()) { shareFile(); closeAll() }
                        SnapAction(t("Read text", "লেখা পড়ো"), Modifier.fillMaxWidth()) { readText(); closeAll() }
                        SnapAction(t("Ask AI", "এআই ব্যাখ্যা"), Modifier.fillMaxWidth()) { askAi(); closeAll() }
                        SnapAction(t("Send to AI", "এআই-তে পাঠান"), Modifier.fillMaxWidth()) { share(); closeAll() }
                    }
                }
                if (open && panel == 2 && crop) {
                    // Edit panel: the eight edit icons in two columns
                    Column(panelMod, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SnapTool(null, ICON_ROT_LEFT, false) { turn(android.graphics.Matrix().apply { postRotate(-90f) }) }
                            SnapTool(null, ICON_ROT_RIGHT, false) { turn(android.graphics.Matrix().apply { postRotate(90f) }) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SnapTool(null, ICON_FLIP_H, false) { turn(android.graphics.Matrix().apply { postScale(-1f, 1f) }) }
                            SnapTool(null, ICON_FLIP_V, false) { turn(android.graphics.Matrix().apply { postScale(1f, -1f) }) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SnapTool(null, if (perspective) ICON_NORMAL_CROP else ICON_PERSPECTIVE, perspective) { togglePerspective() }
                            SnapTool(null, ICON_CONTRAST, enhanced) { remember5(); enhanced = !enhanced }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SnapTool(null, ICON_UNDO, false, enabled = undo.isNotEmpty()) { undoStep() }
                            SnapTool(null, ICON_RESET, false) { resetAll() }
                        }
                    }
                }
                // The arrow handle: points left while closed, right while open
                val tabShape = RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp)
                Box(
                    Modifier.size(width = 24.dp, height = 56.dp).clip(tabShape).background(dark)
                        .snapBorder(tabShape, amber)
                        .clickable { if (open) closeAll() else open = true },
                    contentAlignment = Alignment.Center,
                ) { SvgIcon(listOf(if (open) "M9 6l6 6-6 6" else "M15 6l-6 6 6 6"), 18.dp, amber, 2.4f) }
                if (open) {
                    val capShape = RoundedCornerShape(27.dp)
                    Column(
                        Modifier.width(54.dp).snapShadow(capShape).clip(capShape).background(dark).snapBorder(capShape, amber),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        @Composable
                        fun Item(icon: List<String>, on: Boolean, onClick: () -> Unit) {
                            Box(
                                Modifier.size(54.dp).background(if (on) Color.White.copy(alpha = 0.14f) else Color.Transparent).clickable(onClick = onClick),
                                contentAlignment = Alignment.Center,
                            ) { SvgIcon(icon, 26.dp, Color.White, 2f) }
                        }
                        Item(ICON_SHARE, panel == 1) { panel = if (panel == 1) 0 else 1 }
                        Box(Modifier.width(30.dp).height(1.dp).background(line))
                        if (crop) {
                            Item(ICON_EDIT, panel == 2) { panel = if (panel == 2) 0 else 2 }
                            Box(Modifier.width(30.dp).height(1.dp).background(line))
                        }
                        Item(listOf("M9 9h10v10H9z", "M5 15V5h10"), false) { copyImage() }
                        Box(Modifier.width(30.dp).height(1.dp).background(line))
                        Item(Icons.Close, false) { onClose() }
                    }
                }
            }
            MouseHost()
        }
    }
}

private val ICON_SHARE = listOf("M4 12v7a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-7", "M16 6l-4-4-4 4", "M12 2v13")
private val ICON_EDIT = listOf("M12 20h9", "M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z")

/** Soft shadow and amber outline used by the floating crop buttons. */
private fun Modifier.snapShadow(shape: androidx.compose.ui.graphics.Shape): Modifier = this.shadow(10.dp, shape)
private fun Modifier.snapBorder(shape: androidx.compose.ui.graphics.Shape, color: Color): Modifier = this.border(2.dp, color, shape)

@Composable
private fun SnapAction(label: String, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        // Same colour as the number keys (0 1 2 3) of the dark keypad; the crop screen is always dark
        modifier.height(46.dp).clip(shape).background(Color(0xFF242424)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, maxLines = 1, style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
    }
}

/** One step of the editing, kept so Undo can return to it. */
private class SnapStep(val bmp: Bitmap, val frame: CropRect, val perspective: Boolean, val quad: List<Offset>, val enhanced: Boolean)

/** The four corners of a whole picture (top-left, top-right, bottom-right, bottom-left) as fractions. */
private val FULL_QUAD = listOf(Offset(0f, 0f), Offset(1f, 0f), Offset(1f, 1f), Offset(0f, 1f))

/** Grey picture with more contrast: written text and figures are easier to read for "Read text". */
private fun enhanceForText(src: Bitmap): Bitmap {
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val grey = android.graphics.ColorMatrix().apply { setSaturation(0f) }
    val gain = 1.6f
    val shift = (-0.5f * gain + 0.5f) * 255f
    grey.postConcat(android.graphics.ColorMatrix(floatArrayOf(
        gain, 0f, 0f, 0f, shift,
        0f, gain, 0f, 0f, shift,
        0f, 0f, gain, 0f, shift,
        0f, 0f, 0f, 1f, 0f,
    )))
    val paint = android.graphics.Paint().apply { colorFilter = android.graphics.ColorMatrixColorFilter(grey) }
    android.graphics.Canvas(out).drawBitmap(src, 0f, 0f, paint)
    return out
}

private val ICON_UNDO = listOf("M9 14L4 9l5-5", "M4 9h10.5a5.5 5.5 0 0 1 0 11H11")
private val ICON_RESET = listOf("M1 4v6h6", "M3.51 15a9 9 0 1 0 2.13-9.36L1 10", "M12 12h.01")
private val ICON_ROT_LEFT = listOf("M2.5 2v6h6", "M2.66 15.57a10 10 0 1 0 .57-8.38")
private val ICON_ROT_RIGHT = listOf("M21.5 2v6h-6", "M21.34 15.57a10 10 0 1 1-.57-8.38")
private val ICON_FLIP_H = listOf("M3 12h18", "M7 8l-4 4 4 4", "M17 8l4 4-4 4")
private val ICON_FLIP_V = listOf("M12 3v18", "M8 7l4-4 4 4", "M8 17l4 4 4-4")
/** Four-corner transform: a trapezoid with a grid inside, so the icon shows that the picture is moved by a grid. */
private val ICON_PERSPECTIVE = listOf("M7 4h10l4 16H3z", "M5 12h14", "M9.5 4L8 20", "M14.5 4L16 20")
/** Plain crop: a rectangle with corner marks, for going back to the normal frame. */
private val ICON_NORMAL_CROP = listOf("M7 3v14h14", "M3 7h14v14")
private val ICON_CONTRAST = listOf("M12 3a9 9 0 1 0 0 18a9 9 0 0 0 0-18z", "M12 3v18")

/** One edit button: a plain white icon with no circle; a button that is switched on gets a soft white glow behind it. */
@Composable
private fun SnapTool(glyph: String?, icon: List<String>?, on: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val ink = Color.White.copy(alpha = if (enabled) 1f else 0.35f)
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(if (on) Color.White.copy(alpha = 0.2f) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) SvgIcon(icon, 28.dp, ink, 2f)
        else BasicText(glyph.orEmpty(), maxLines = 1, style = TextStyle(color = ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
    }
}

/** The column of edit buttons for one edge: turn left/right, flip both ways, four-corner crop, undo, reset, clear text. */
@Composable
private fun SnapBar(
    canUndo: Boolean, perspective: Boolean, enhanced: Boolean,
    onLeft: () -> Unit, onRight: () -> Unit, onFlipH: () -> Unit, onFlipV: () -> Unit,
    onPerspective: () -> Unit, onUndo: () -> Unit, onReset: () -> Unit, onEnhance: () -> Unit,
    onCopy: () -> Unit, onClose: () -> Unit,
) {
    Column(
        Modifier.width(44.dp).fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SnapTool(null, ICON_ROT_LEFT, false, onClick = onLeft)
        SnapTool(null, ICON_ROT_RIGHT, false, onClick = onRight)
        SnapTool(null, ICON_FLIP_H, false, onClick = onFlipH)
        SnapTool(null, ICON_FLIP_V, false, onClick = onFlipV)
        SnapTool(null, if (perspective) ICON_NORMAL_CROP else ICON_PERSPECTIVE, perspective, onClick = onPerspective)
        SnapTool(null, ICON_UNDO, false, enabled = canUndo, onClick = onUndo)
        SnapTool(null, ICON_RESET, false, onClick = onReset)
        SnapTool(null, ICON_CONTRAST, enhanced, onClick = onEnhance)
        Spacer(Modifier.height(4.dp))
        // Copy the cropped picture straight to the clipboard (no Share sheet), and a cross to leave from here
        Column(
            Modifier.width(44.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onCopy).padding(vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SvgIcon(listOf("M9 9h10v10H9z", "M5 15V5h10"), 24.dp, Color.White, 2f)
            BasicText(t("Copy image", "কপি ইমেজ"), maxLines = 2, style = TextStyle(color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily, textAlign = androidx.compose.ui.text.style.TextAlign.Center, lineHeight = 10.sp))
        }
        Box(
            Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) { SvgIcon(Icons.Close, 26.dp, Color.White, 2.2f) }
    }
}

/**
 * The picture fitted in the free room, dimmed outside the frame; the corners and the inside of the frame can be dragged.
 * In the four-corner mode ([perspective]) each corner moves freely and the area between them is what is kept.
 */
@Composable
private fun CropCanvas(
    shot: Bitmap, frame: CropRect, onFrame: (CropRect) -> Unit,
    perspective: Boolean, quad: List<Offset>, onQuad: (List<Offset>) -> Unit, modifier: Modifier,
) {
    val image = remember(shot) { shot.asImageBitmap() }
    var box by remember { mutableStateOf(IntSize.Zero) }
    val current by rememberUpdatedState(frame)
    val currentQuad by rememberUpdatedState(quad)
    // The crop frame, its grid and its corner dots are white (was amber)
    // v0.1.380: blue in the simple light look (sample E74-A)
    val amber = if (WhiteLook.on) Color(0xFF4D8DF7) else Color.White
    // A small empty margin around the picture keeps a corner on its very edge easy to grab
    val margin = 24f
    // Where the picture sits inside the box
    val scale = if (box.width > 0 && box.height > 0) Math.min((box.width - 2f * margin) / shot.width, (box.height - 2f * margin) / shot.height).coerceAtLeast(0.01f) else 1f
    val dw = shot.width * scale
    val dh = shot.height * scale
    val ox = (box.width - dw) / 2f
    val oy = (box.height - dh) / 2f
    var corner by remember { mutableStateOf(-2) }
    Canvas(
        modifier.onSizeChanged { box = it }.mouseGrab().pointerInput(shot, box, perspective) {
            detectDragGestures(
                onDragStart = { p ->
                    if (perspective) {
                        var best = -2
                        var bestD = 64f
                        currentQuad.forEachIndexed { i, q ->
                            val d = (Offset(ox + q.x * dw, oy + q.y * dh) - p).getDistance()
                            if (d < bestD) { best = i; bestD = d }
                        }
                        corner = best
                    } else {
                        val fx = (p.x - ox) / dw
                        val fy = (p.y - oy) / dh
                        val c = current.nearestCorner(fx, fy, 56f / dw.coerceAtLeast(1f))
                        corner = if (c >= 0) c else if (current.contains(fx, fy)) -1 else -2
                    }
                },
                onDrag = { change, drag ->
                    change.consume()
                    val fx = (change.position.x - ox) / dw
                    val fy = (change.position.y - oy) / dh
                    if (perspective) {
                        if (corner in 0..3) onQuad(currentQuad.mapIndexed { i, q -> if (i == corner) Offset(fx.coerceIn(0f, 1f), fy.coerceIn(0f, 1f)) else q })
                    } else when {
                        corner >= 0 -> onFrame(current.withCorner(corner, fx, fy))
                        corner == -1 -> onFrame(current.moved(drag.x / dw, drag.y / dh))
                    }
                },
                onDragEnd = { corner = -2 },
                onDragCancel = { corner = -2 },
            )
        },
    ) {
        drawImage(image, dstOffset = IntOffset(ox.toInt(), oy.toInt()), dstSize = IntSize(dw.toInt(), dh.toInt()))
        val dim = Color.Black.copy(alpha = 0.55f)
        if (perspective) {
            val pts = quad.map { Offset(ox + it.x * dw, oy + it.y * dh) }
            val area = Path().apply { moveTo(pts[0].x, pts[0].y); lineTo(pts[1].x, pts[1].y); lineTo(pts[2].x, pts[2].y); lineTo(pts[3].x, pts[3].y); close() }
            val outside = Path().apply { fillType = PathFillType.EvenOdd; addRect(Rect(ox, oy, ox + dw, oy + dh)); addPath(area) }
            drawPath(outside, dim)
            // Inner grid (five parts each way) that follows the four corners, so the lines of the page can be lined up with it
            val parts = 5
            fun mix(a: Offset, b: Offset, f: Float) = Offset(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)
            val gridColor = amber.copy(alpha = 0.55f)
            for (i in 1 until parts) {
                val f = i.toFloat() / parts
                drawLine(gridColor, mix(pts[0], pts[1], f), mix(pts[3], pts[2], f), strokeWidth = 1.5f)
                drawLine(gridColor, mix(pts[0], pts[3], f), mix(pts[1], pts[2], f), strokeWidth = 1.5f)
            }
            drawPath(area, amber, style = Stroke(width = 3f))
            pts.forEach { drawCircle(amber, radius = 14f, center = it) }
        } else {
            val left = ox + frame.l * dw
            val top = oy + frame.t * dh
            val right = ox + frame.r * dw
            val bottom = oy + frame.b * dh
            drawRect(dim, Offset(ox, oy), Size(dw, top - oy))
            drawRect(dim, Offset(ox, bottom), Size(dw, oy + dh - bottom))
            drawRect(dim, Offset(ox, top), Size(left - ox, bottom - top))
            drawRect(dim, Offset(right, top), Size(ox + dw - right, bottom - top))
            if (WhiteLook.on) {
                // v0.1.380 (sample E74-A): thin blue frame, a faint grid of thirds and thick blue corner brackets
                val grid = Color.White.copy(alpha = 0.55f)
                for (i in 1..2) {
                    val fx = left + (right - left) * i / 3f
                    val fy = top + (bottom - top) * i / 3f
                    drawLine(grid, Offset(fx, top), Offset(fx, bottom), strokeWidth = 1.dp.toPx())
                    drawLine(grid, Offset(left, fy), Offset(right, fy), strokeWidth = 1.dp.toPx())
                }
                drawRect(amber, Offset(left, top), Size(right - left, bottom - top), style = Stroke(width = 2.dp.toPx()))
                val arm = minOf(20.dp.toPx(), (right - left) / 3f, (bottom - top) / 3f)
                val w = 4.dp.toPx()
                listOf(Triple(left, top, Offset(1f, 1f)), Triple(right, top, Offset(-1f, 1f)), Triple(left, bottom, Offset(1f, -1f)), Triple(right, bottom, Offset(-1f, -1f))).forEach { (x, y, d) ->
                    drawLine(amber, Offset(x, y), Offset(x + d.x * arm, y), strokeWidth = w, cap = StrokeCap.Round)
                    drawLine(amber, Offset(x, y), Offset(x, y + d.y * arm), strokeWidth = w, cap = StrokeCap.Round)
                }
            } else {
                drawRect(amber, Offset(left, top), Size(right - left, bottom - top), style = Stroke(width = 3f))
                listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom)).forEach { drawCircle(amber, radius = 14f, center = it) }
            }
        }
    }
}

/** Colours and icons of the crop screen in the simple light look (v0.1.380, samples E74-A to E77). */
private object SnapLight {
    val Blue = Color(0xFF2F6FDB)
    val BlueSoft = Color(0xFFE3ECFD)
    val Ink = Color(0xFF22252B)
    val Ink2 = Color(0xFF4A4F59)
    val Soft = Color(0xFF6B7079)
    val Mute = Color(0xFF8A9099)
    val Chevron = Color(0xFFB5BAC2)
    val Tile = Color(0xFFF3F5F9)
    val Seg = Color(0xFFF1F3F6)
    val Line = Color(0xFFEEF0F3)
    val Red = Color(0xFFD93025)
    val Download = listOf("M12 4v11", "M7 11l5 5 5-5", "M5 20h14")
    val TextIcon = listOf("M4 7V5h16v2", "M12 5v14", "M9 19h6")
    val Sparkle = listOf("M12 3l1.8 4.7L18.5 9.5l-4.7 1.8L12 16l-1.8-4.7L5.5 9.5l4.7-1.8z", "M19 15l.8 2 2 .8-2 .8-.8 2-.8-2-2-.8 2-.8z")
    val Send = listOf("M3 11l18-8-8 18-2-8z")
}
