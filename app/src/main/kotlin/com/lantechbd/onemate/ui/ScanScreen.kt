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
        Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp)) { ToolHeader(if (Features.draw) t("Scan / Draw", "স্ক্যান / হাতে লেখা") else t("Scan", "স্ক্যান"), onBack, toolHelp("scan")) }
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
                            Modifier.weight(1f).height(36.dp).background(if (inkChoice == code) GColors.Amber else GColors.Surface).clickable {
                                inkChoice = code
                                scanContext.getSharedPreferences("onemate_scan", android.content.Context.MODE_PRIVATE).edit().putInt("inkLang", code).apply()
                            },
                            contentAlignment = Alignment.Center,
                        ) { BasicText(name, maxLines = 1, style = label(14, if (inkChoice == code) GColors.Ink else GColors.TextPrimary, FontWeight.SemiBold)) }
                    }
                }
            }
            val found: (List<String>) -> Unit = { list ->
                candidates.clear()
                candidates.addAll(list.distinct().take(5))
                text = list.firstOrNull().orEmpty()
                status = if (list.isEmpty()) t("Nothing readable was found. Try a clearer picture.", "পড়ার মতো কিছু পাওয়া যায়নি। আরও পরিষ্কার ছবি দিন।") else ""
            }
            if (tab == 0 || !Features.draw) ScanPhotoPart(found) { status = it } else DrawPart(inkChoice, found) { status = it }

            if (status.isNotEmpty()) BasicText(status, style = label(13, GColors.TextSecondary))
            if (candidates.size > 1) {
                BasicText(t("Other readings", "অন্য পাঠ"), style = label(13, GColors.TextSecondary, FontWeight.Medium))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    candidates.take(3).forEach { c -> RefChip(c, text == c) { text = c } }
                }
            }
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

/** Take or choose a picture and read the text in it. */
@Composable
private fun ScanPhotoPart(onFound: (List<String>) -> Unit, onStatus: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var captureUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var picture by remember { mutableStateOf<Bitmap?>(null) }

    fun read(bitmap: Bitmap) {
        picture = bitmap
        onStatus(t("Reading…", "পড়া হচ্ছে…"))
        scope.launch {
            try {
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val result = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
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
    RefButton(t("Take a photo", "ছবি তুলুন"), {
        try {
            val dir = java.io.File(context.cacheDir, "photos").apply { mkdirs() }
            val file = java.io.File(dir, "scan.jpg")
            val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            captureUri = uri
            openCamera(uri)
        } catch (ex: Exception) {
            Toast.makeText(context, t("No camera app found.", "ক্যামেরা অ্যাপ পাওয়া যায়নি।"), Toast.LENGTH_SHORT).show()
        }
    })
    RefButton(t("Choose from the gallery", "গ্যালারি থেকে নিন"), {
        gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }, filled = false)
    picture?.let { b ->
        androidx.compose.foundation.Image(
            b.asImageBitmap(), contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(14.dp)),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
        )
    }
    BasicText(t("Tip: crop close to the expression, with good light.", "পরামর্শ: অঙ্কটির কাছাকাছি, ভালো আলোয় ছবি তুলুন।"), style = label(12, GColors.TextSecondary))
}
