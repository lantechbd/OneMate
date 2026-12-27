package com.lantechbd.onemate.ui

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.lantechbd.onemate.engine.Evaluator
import com.lantechbd.onemate.engine.ScanClean
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/** The value of a cleaned expression as text, or null when it cannot be calculated. */
private fun previewOf(expression: String): String? = try {
    if (expression.isBlank()) null else Evaluator.evaluate(expression).stripTrailingZeros().toPlainString()
} catch (ex: Exception) {
    null
}

/**
 * Scan and Draw: reads an expression from a photo (text recognition on the phone) or from handwriting
 * (ink recognition; its language model is downloaded once). The result can be edited, then sent to the calculator.
 */
@Composable
internal fun ScanScreen(onBack: () -> Unit, onUse: (String) -> Unit) {
    var tab by remember { mutableStateOf(0) }
    var text by remember { mutableStateOf("") }
    val candidates = remember { mutableStateListOf<String>() }
    var status by remember { mutableStateOf("") }
    val scanContext = LocalContext.current
    // The text that was read is also kept in the history
    RecordHistory(t("Scan/Draw", "স্ক্যান/ড্র"), if (tab == 0) t("Photo", "ছবি") else t("Draw", "হাতের লেখা"), "", text)
    // The chosen handwriting language is kept on the phone
    var inkChoice by remember { mutableStateOf(scanContext.getSharedPreferences("onemate_scan", android.content.Context.MODE_PRIVATE).getInt("inkLang", 0).coerceIn(0, 2)) }

    BackHandler { onBack() }
    Column(
        Modifier.fillMaxSize().background(GColors.Background).pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ },
    ) {
        Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp)) { ToolHeader(if (Features.draw) t("Scan / Draw", "স্ক্যান / হাতে লেখা") else t("Scan", "স্ক্যান"), onBack, toolHelp("scan"), plainBack = WhiteLook.on, oneBox = WhiteLook.on, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on) }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // One row that fills the width, so both edges have the same margin: Scan, Draw, Auto, then one button with two halves
            if (Features.draw) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                RefChip(t("Scan", "স্ক্যান"), tab == 0, Modifier.weight(1f)) { tab = 0; status = "" }
                if (Features.draw) RefChip(t("Draw", "আঁকুন"), tab == 1, Modifier.weight(1f)) { tab = 1; status = "" }
                if (Features.draw) RefChip(t("Auto", "অটো"), inkChoice == 0, Modifier.weight(1f)) {
                    inkChoice = 0
                    scanContext.getSharedPreferences("onemate_scan", android.content.Context.MODE_PRIVATE).edit().putInt("inkLang", 0).apply()
                }
                val pair = RoundedCornerShape(18.dp)
                if (Features.draw) Row(Modifier.weight(2.3f).height(36.dp).clip(pair).background(GColors.Surface), verticalAlignment = Alignment.CenterVertically) {
                    listOf(1 to "English", 2 to "বাংলা").forEachIndexed { k, (code, name) ->
                        if (k == 1) Box(Modifier.width(1.dp).height(22.dp).background(GColors.TextSecondary.copy(alpha = 0.5f)))
                        Box(
                            Modifier.weight(1f).height(36.dp).background(if (inkChoice == code) AccentFill else GColors.Surface).clickable {
                                inkChoice = code
                                scanContext.getSharedPreferences("onemate_scan", android.content.Context.MODE_PRIVATE).edit().putInt("inkLang", code).apply()
                            },
                            contentAlignment = Alignment.Center,
                        ) { BasicText(name, maxLines = 1, style = label(14, if (inkChoice == code) AccentInk else GColors.TextPrimary, FontWeight.SemiBold)) }
                    }
                }
            }
            val found: (List<String>) -> Unit = { list ->
                candidates.clear()
                candidates.addAll(list.distinct().take(5))
                text = list.firstOrNull().orEmpty()
                status = if (list.isEmpty()) t("Nothing readable was found. Try a clearer picture.", "পড়ার মতো কিছু পাওয়া যায়নি। আরও পরিষ্কার ছবি দিন।") else ""
            }
            if (tab == 0 || !Features.draw) ScanPhotoPart(found, light = WhiteLook.on) { status = it } else DrawPart(inkChoice, found) { status = it }

            if (status.isNotEmpty()) BasicText(status, style = label(13, GColors.TextSecondary))
            if (candidates.size > 1) {
                BasicText(t("Other readings", "অন্য পাঠ"), style = label(13, GColors.TextSecondary, FontWeight.Medium))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    candidates.take(3).forEach { c -> RefChip(c, text == c) { text = c } }
                }
            }
            if (WhiteLook.on) {
                // v0.1.379: simple light look (sample E72): the expression, the answer and the Use button in one white card
                val value = previewOf(text)
                ProFold(t("Sum and answer", "অঙ্ক ও উত্তর"), t("fix the sum if a sign was read wrong", "কোনো চিহ্ন ভুল পড়লে ঠিক করুন"), startOpen = true, num = sectionDigits(3)) {
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(t("Expression", "অঙ্ক"), modifier = Modifier.weight(1f), style = label(12, ScanLight.Ink, FontWeight.SemiBold))
                        BasicText(t("You can correct it", "ভুল থাকলে ঠিক করুন"), style = label(12, ScanLight.Mute))
                    }
                    Spacer(Modifier.height(8.dp))
                    RefField(text, { text = it }, t("The scanned sum appears here", "স্ক্যান করা অঙ্ক এখানে আসবে"))
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(t("Answer", "উত্তর"), modifier = Modifier.weight(1f), style = label(13, ScanLight.Ink, FontWeight.SemiBold))
                        BasicText(
                            if (text.isBlank()) "= —" else if (value != null) "= $value" else t("Cannot be calculated yet", "এখনো হিসাব করা যাচ্ছে না"),
                            maxLines = 1,
                            style = label(if (value != null) 18 else 13, if (value != null) ScanLight.Blue else ScanLight.Mute, if (value != null) FontWeight.SemiBold else FontWeight.Normal),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    val ready = text.isNotBlank()
                    Row(
                        Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp))
                            .background(if (ready) ScanLight.BlueSoft else ScanLight.BlueSoft.copy(alpha = 0.55f))
                            .then(if (ready) Modifier.clickable { onUse(text) } else Modifier),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                    ) {
                        val ink = if (ready) ScanLight.Blue else ScanLight.Blue.copy(alpha = 0.5f)
                        SvgIcon(ScanLight.CalcIcon, 18.dp, ink, 1.7f)
                        Spacer(Modifier.width(8.dp))
                        BasicText(t("Use in the calculator", "ক্যালকুলেটরে নিন"), style = label(15, ink, FontWeight.Medium))
                    }
                }
                }
            } else {
            RefField(text, { text = it }, t("The expression appears here (you can correct it)", "এখানে অঙ্কটি আসবে (ভুল থাকলে ঠিক করুন)"))
            val value = previewOf(text)
            if (text.isNotBlank()) {
                BasicText(
                    if (value != null) "= $value" else t("This cannot be calculated yet. Please correct it.", "এটি এখনো হিসাব করা যাচ্ছে না। ঠিক করে নিন।"),
                    style = label(15, if (value != null) GColors.AmberText else GColors.TextSecondary, FontWeight.Medium),
                )
            }
            RefButton(t("Use in the calculator", "ক্যালকুলেটরে নিন"), { onUse(text) }, enabled = text.isNotBlank())
            }
        }
    }
}

/** Take or choose a picture and read the text in it. */
@Composable
private fun ScanPhotoPart(onFound: (List<String>) -> Unit, light: Boolean = false, onStatus: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var captureUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var picture by remember { mutableStateOf<Bitmap?>(null) }
    // v0.1.395: the picture as taken or cropped (Brighten works from it, so it never brightens twice), and the raw lines read
    var source by remember { mutableStateOf<Bitmap?>(null) }
    var rawLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var cropOpen by remember { mutableStateOf(false) }
    var linesOpen by remember { mutableStateOf(false) }

    fun read(bitmap: Bitmap, keepSource: Boolean = false) {
        picture = bitmap
        if (!keepSource) source = bitmap
        onStatus(t("Reading…", "পড়া হচ্ছে…"))
        scope.launch {
            try {
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val result = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
                rawLines = result.text.lines().map { it.trim() }.filter { it.isNotEmpty() }
                onFound(ScanClean.lines(result.text))
            } catch (ex: Exception) {
                onStatus(t("The picture could not be read.", "ছবিটি পড়া যায়নি।"))
            }
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = captureUri
        if (ok && uri != null) {
            PhotoUtil.loadBitmap(context, uri)?.let { read(it) }
                ?: Toast.makeText(context, t("Could not read the picture.", "ছবিটি পড়া যায়নি।"), Toast.LENGTH_SHORT).show()
        }
    }
    val openCamera = rememberCameraOpener(camera)
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            PhotoUtil.loadBitmap(context, uri)?.let { read(it) }
                ?: Toast.makeText(context, t("Could not read the picture.", "ছবিটি পড়া যায়নি।"), Toast.LENGTH_SHORT).show()
        }
    }
    val takePhoto: () -> Unit = {
        try {
            val dir = java.io.File(context.cacheDir, "photos").apply { mkdirs() }
            val file = java.io.File(dir, "scan.jpg")
            val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            captureUri = uri
            openCamera(uri)
        } catch (ex: Exception) {
            Toast.makeText(context, t("No camera app found.", "ক্যামেরা অ্যাপ পাওয়া যায়নি।"), Toast.LENGTH_SHORT).show()
        }
    }
    val pickGallery: () -> Unit = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    if (light) {
        // v0.1.418 (sample S1): the page is in numbered white sections, as the Electrical page
        ProFold(t("Scan", "স্ক্যান"), t("a photo or a picture from the gallery", "ছবি তুলুন বা গ্যালারি থেকে নিন"), startOpen = true, num = sectionDigits(1)) {
            ScanLightHero(picture, takePhoto, pickGallery)
        }
        // v0.1.395: the three tip cards work: Good light brightens the picture and reads it again, Crop close lets the user
        // frame the sum, One sum at a time lists the lines read so one can be picked
        val needPicture = { Toast.makeText(context, t("Take a photo or choose one from the gallery first.", "আগে ছবি তুলুন বা গ্যালারি থেকে নিন।"), Toast.LENGTH_SHORT).show() }
        ProFold(t("For a good scan", "ভালো স্ক্যানের জন্য"), t("three small tips; tap one to use it", "তিনটি ছোট টিপস; চাপলে কাজ করে"), startOpen = true, num = sectionDigits(2)) {
        ScanLightTips(
            onLight = { source?.let { read(scanBrighten(it), keepSource = true) } ?: needPicture() },
            onCrop = { if (source != null) cropOpen = true else needPicture() },
            onLines = {
                when {
                    source == null -> needPicture()
                    rawLines.isEmpty() -> Toast.makeText(context, t("No line was read. Try Good light or Crop close.", "কোনো লাইন পড়া যায়নি। ভালো আলো বা কাছ থেকে চেষ্টা করুন।"), Toast.LENGTH_SHORT).show()
                    else -> linesOpen = true
                }
            },
        )
        }
        val src = source
        if (cropOpen && src != null) ScanCropDialog(src, onDone = { cropOpen = false; read(it) }, onDismiss = { cropOpen = false })
        if (linesOpen) ScanLinesDialog(rawLines, onPick = { line ->
            linesOpen = false
            val clean = ScanClean.lines(line)
            onFound(if (clean.isEmpty()) listOf(line) else clean)
        }, onDismiss = { linesOpen = false })
        return
    }
    RefButton(t("Take a photo", "ছবি তুলুন"), takePhoto)
    RefButton(t("Choose from the gallery", "গ্যালারি থেকে নিন"), pickGallery, filled = false)
    picture?.let { b ->
        androidx.compose.foundation.Image(
            b.asImageBitmap(), contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(14.dp)),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
        )
    }
    BasicText(t("Tip: crop close to the expression, with good light.", "পরামর্শ: অঙ্কটির কাছাকাছি, ভালো আলোয় ছবি তুলুন।"), style = label(12, GColors.TextSecondary))
}

/** Colours and icons of the Scan page in the simple light look (v0.1.379, samples E72 and E73-C). */
private object ScanLight {
    val Frame = Color(0xFFF3F5F9)
    val Blue = Color(0xFF2F6FDB)
    val Line = Color(0xFF4D8DF7)
    val BlueSoft = Color(0xFFE3ECFD)
    val Grey = Color(0xFFEEF0F3)
    val Soft = Color(0xFF6B7079)
    val Mute = Color(0xFFA3A8B1)
    val Ink = Color(0xFF22252B)
    val CameraIcon = listOf("M4 8h3l2-2.5h6L17 8h3v11H4z", "M15.3 13a3.3 3.3 0 1 1-6.6 0a3.3 3.3 0 1 1 6.6 0")
    val GalleryIcon = listOf("M6.5 4.5h11a3 3 0 0 1 3 3v9a3 3 0 0 1-3 3h-11a3 3 0 0 1-3-3v-9a3 3 0 0 1 3-3z", "M10.6 10a1.6 1.6 0 1 1-3.2 0a1.6 1.6 0 1 1 3.2 0", "M4 17l5-4.5 4 3.5 3-2.5 4 3.5")
    val CalcIcon = listOf("M8 3h8a3 3 0 0 1 3 3v12a3 3 0 0 1-3 3H8a3 3 0 0 1-3-3V6a3 3 0 0 1 3-3z", "M8 7h8", "M8.5 12h.01", "M12 12h.01", "M15.5 12h.01", "M8.5 16h.01", "M12 16h.01", "M15.5 16h.01")
    val SunIcon = listOf("M16 12a4 4 0 1 1-8 0a4 4 0 1 1 8 0", "M12 2.5v2.5", "M12 19v2.5", "M2.5 12H5", "M19 12h2.5", "M5.2 5.2l1.8 1.8", "M17 17l1.8 1.8", "M5.2 18.8L7 17", "M17 7l1.8-1.8")
    val CropIcon = listOf("M7 3v14h14", "M3 7h14v14")
    val LinesIcon = listOf("M5 8h14", "M5 12h9", "M5 16h6")
}

/** Blue scan-frame corners, like a camera viewfinder. */
private fun DrawScope.scanCorners(color: Color) {
    // v0.1.395 (sample E127-A): the corners stand 12 dp further in at the sides and 9 dp at the top and bottom
    val w = 2.5.dp.toPx(); val insetX = 22.dp.toPx(); val insetY = 19.dp.toPx(); val len = 22.dp.toPx(); val r = 8.dp.toPx()
    val l = insetX; val t = insetY; val rt = size.width - insetX; val b = size.height - insetY
    val st = DrawStroke(width = w, cap = StrokeCap.Round)
    // One corner: two straight strokes and a quarter circle; (sx, sy) point inwards
    fun corner(cx: Float, cy: Float, sx: Float, sy: Float, start: Float) {
        drawLine(color, Offset(cx + sx * r, cy), Offset(cx + sx * len, cy), w, StrokeCap.Round)
        drawLine(color, Offset(cx, cy + sy * r), Offset(cx, cy + sy * len), w, StrokeCap.Round)
        drawArc(color, start, 90f, false, topLeft = Offset(if (sx > 0f) cx else cx - 2 * r, if (sy > 0f) cy else cy - 2 * r), size = Size(2 * r, 2 * r), style = st)
    }
    corner(l, t, 1f, 1f, 180f); corner(rt, t, -1f, 1f, 270f); corner(l, b, 1f, -1f, 90f); corner(rt, b, -1f, -1f, 0f)
}

/** The white top card of the light Scan page: viewfinder (or the picture), title, line, and the two buttons. */
@Composable
private fun ScanLightHero(picture: Bitmap?, onPhoto: () -> Unit, onGallery: () -> Unit) {
    Column(
        // v0.1.418: the white card is now the section around it
        Modifier.fillMaxWidth().padding(top = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            // v0.1.395 (sample E126): no scan line under the example sum
            Modifier.fillMaxWidth().height(150.dp).whiteBox(RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (picture != null) {
                androidx.compose.foundation.Image(
                    picture.asImageBitmap(), contentDescription = null,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 23.dp).clip(RoundedCornerShape(8.dp)),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                )
            } else {
                BasicText("12 × 8 + 45", style = label(28, ScanLight.Soft, FontWeight.Light))
            }
            Box(Modifier.fillMaxSize().drawBehind { scanCorners(ScanLight.Line) })
        }
        Spacer(Modifier.height(14.dp))
        BasicText(t("Scan a written sum", "লেখা অঙ্ক স্ক্যান করুন"), style = label(16, ScanLight.Ink, FontWeight.SemiBold))
        Spacer(Modifier.height(4.dp))
        BasicText(
            t("Printed or handwritten — it becomes a sum you can edit", "ছাপা বা হাতে লেখা — এটি ঠিক করা যায় এমন অঙ্ক হয়ে যাবে"),
            style = label(13, ScanLight.Soft).copy(textAlign = TextAlign.Center),
        )
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ScanLightButton(t("Take a photo", "ছবি তুলুন"), ScanLight.CameraIcon, ScanLight.BlueSoft, ScanLight.Blue, Modifier.weight(1f), onClick = onPhoto)
            ScanLightButton(t("Gallery", "গ্যালারি"), ScanLight.GalleryIcon, Color(0xFFFFFFFE), ScanLight.Ink, Modifier.weight(1f), lift = true, onClick = onGallery)
        }
    }
}

@Composable
private fun ScanLightButton(text: String, icon: List<String>, bg: Color, ink: Color, modifier: Modifier, lift: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier.height(46.dp).then(if (lift) Modifier.whiteLift(RoundedCornerShape(14.dp)) else Modifier).clip(RoundedCornerShape(14.dp)).background(bg).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        SvgIcon(icon, 19.dp, ink, 1.7f)
        Spacer(Modifier.width(8.dp))
        BasicText(text, maxLines = 1, style = label(15, ink, FontWeight.Medium))
    }
}

/** Three small tip cards under the top card. */
@Composable
private fun ScanLightTips(onLight: () -> Unit, onCrop: () -> Unit, onLines: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            Triple(ScanLight.SunIcon, Color(0xFFE08A00), t("Good light", "ভালো আলো")) to onLight,
            Triple(ScanLight.CropIcon, ScanLight.Line, t("Crop close", "কাছ থেকে")) to onCrop,
            Triple(ScanLight.LinesIcon, Color(0xFF1E8E3E), t("1 sum", "১টি অঙ্ক")) to onLines,
        ).forEach { (tip, action) ->
            val (icon, tint, word) = tip
            Column(
                Modifier.weight(1f).whiteBox(RoundedCornerShape(14.dp)).clickable(onClick = action).padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SvgIcon(icon, 20.dp, tint, 1.6f)
                Spacer(Modifier.height(5.dp))
                BasicText(word, maxLines = 2, style = label(11, Color(0xFF4A4F59)).copy(textAlign = TextAlign.Center))
            }
        }
    }
}


/** v0.1.395: a grey, stronger-contrast copy of the picture, so faint or dark writing reads better. */
private fun scanBrighten(src: Bitmap): Bitmap {
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(out)
    val matrix = android.graphics.ColorMatrix().apply { setSaturation(0f) }
    val k = 1.6f
    val off = -55f
    matrix.postConcat(android.graphics.ColorMatrix(floatArrayOf(k, 0f, 0f, 0f, off, 0f, k, 0f, 0f, off, 0f, 0f, k, 0f, off, 0f, 0f, 0f, 1f, 0f)))
    val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG).apply { colorFilter = android.graphics.ColorMatrixColorFilter(matrix) }
    canvas.drawBitmap(src, 0f, 0f, paint)
    return out
}

/** v0.1.395: frame the sum on the picture: drag a corner to resize, drag inside to move; Read crops and reads again. */
@Composable
private fun ScanCropDialog(picture: Bitmap, onDone: (Bitmap) -> Unit, onDismiss: () -> Unit) {
    var fl by remember { mutableStateOf(0.08f) }
    var ft by remember { mutableStateOf(0.3f) }
    var fr by remember { mutableStateOf(0.92f) }
    var fb by remember { mutableStateOf(0.7f) }
    // Which part the finger holds: 0 = top left, 1 = top right, 2 = bottom left, 3 = bottom right, 4 = the whole frame
    var grip by remember { mutableStateOf(-1) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(WhiteLook.Num).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(t("Drag the corners around the sum", "অঙ্কের চারপাশে কোণাগুলো টেনে আনুন"), style = label(15, ScanLight.Ink, FontWeight.SemiBold))
            Box(
                Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(12.dp)).background(ScanLight.Frame),
            ) {
                androidx.compose.foundation.Image(
                    picture.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                )
                val pw = picture.width.toFloat(); val ph = picture.height.toFloat()
                Canvas(
                    Modifier.fillMaxSize().pointerInput(picture) {
                        fun area(): FloatArray {
                            val sc = minOf(size.width / pw, size.height / ph)
                            val iw = pw * sc; val ih = ph * sc
                            return floatArrayOf((size.width - iw) / 2f, (size.height - ih) / 2f, iw, ih)
                        }
                        detectDragGestures(
                            onDragStart = { pos ->
                                val a = area()
                                val pts = listOf(fl to ft, fr to ft, fl to fb, fr to fb).map { (x, y) -> Offset(a[0] + x * a[2], a[1] + y * a[3]) }
                                val near = pts.withIndex().minByOrNull { (it.value - pos).getDistance() }
                                val reach = 36.dp.toPx()
                                grip = if (near != null && (near.value - pos).getDistance() < reach) near.index else 4
                            },
                            onDragEnd = { grip = -1 },
                            onDragCancel = { grip = -1 },
                        ) { change, d ->
                            change.consume()
                            val a = area()
                            val dx = d.x / a[2]; val dy = d.y / a[3]
                            val min = 0.06f
                            when (grip) {
                                0 -> { fl = (fl + dx).coerceIn(0f, fr - min); ft = (ft + dy).coerceIn(0f, fb - min) }
                                1 -> { fr = (fr + dx).coerceIn(fl + min, 1f); ft = (ft + dy).coerceIn(0f, fb - min) }
                                2 -> { fl = (fl + dx).coerceIn(0f, fr - min); fb = (fb + dy).coerceIn(ft + min, 1f) }
                                3 -> { fr = (fr + dx).coerceIn(fl + min, 1f); fb = (fb + dy).coerceIn(ft + min, 1f) }
                                4 -> {
                                    val mx = dx.coerceIn(-fl, 1f - fr); val my = dy.coerceIn(-ft, 1f - fb)
                                    fl += mx; fr += mx; ft += my; fb += my
                                }
                            }
                        }
                    },
                ) {
                    val sc = minOf(size.width / pw, size.height / ph)
                    val iw = pw * sc; val ih = ph * sc
                    val ox = (size.width - iw) / 2f; val oy = (size.height - ih) / 2f
                    val l = ox + fl * iw; val tp = oy + ft * ih; val r = ox + fr * iw; val b = oy + fb * ih
                    val shade = Color.Black.copy(alpha = 0.45f)
                    drawRect(shade, Offset(ox, oy), Size(iw, tp - oy))
                    drawRect(shade, Offset(ox, b), Size(iw, oy + ih - b))
                    drawRect(shade, Offset(ox, tp), Size(l - ox, b - tp))
                    drawRect(shade, Offset(r, tp), Size(ox + iw - r, b - tp))
                    drawRect(ScanLight.Line, Offset(l, tp), Size(r - l, b - tp), style = DrawStroke(width = 2.dp.toPx()))
                    listOf(Offset(l, tp), Offset(r, tp), Offset(l, b), Offset(r, b)).forEach { c ->
                        drawCircle(Color.White, 9.dp.toPx(), c)
                        drawCircle(ScanLight.Line, 9.dp.toPx(), c, style = DrawStroke(width = 2.5.dp.toPx()))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ScanLightButton(t("Cancel", "বাতিল"), listOf("M6 6l12 12", "M18 6L6 18"), ScanLight.Grey, ScanLight.Ink, Modifier.weight(1f), onClick = onDismiss)
                ScanLightButton(t("Read", "পড়ুন"), ScanLight.CropIcon, ScanLight.BlueSoft, ScanLight.Blue, Modifier.weight(1f)) {
                    val x = (fl * picture.width).toInt().coerceIn(0, picture.width - 1)
                    val y = (ft * picture.height).toInt().coerceIn(0, picture.height - 1)
                    val w = ((fr - fl) * picture.width).toInt().coerceIn(1, picture.width - x)
                    val h = ((fb - ft) * picture.height).toInt().coerceIn(1, picture.height - y)
                    onDone(Bitmap.createBitmap(picture, x, y, w, h))
                }
            }
        }
    }
}

/** v0.1.395: the lines read from the picture; a tap puts that one line in the Expression box. */
@Composable
private fun ScanLinesDialog(lines: List<String>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(WhiteLook.Num).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(t("Pick one line", "একটি লাইন বাছুন"), style = label(15, ScanLight.Ink, FontWeight.SemiBold))
            Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                lines.forEach { line ->
                    BasicText(
                        line, maxLines = 2,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ScanLight.Frame).clickable { onPick(line) }.padding(horizontal = 12.dp, vertical = 10.dp),
                        style = label(14, ScanLight.Ink),
                    )
                }
            }
            BasicText(
                t("Cancel", "বাতিল"),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onDismiss).padding(8.dp),
                style = label(14, ScanLight.Soft, FontWeight.Medium).copy(textAlign = TextAlign.Center),
            )
        }
    }
}
