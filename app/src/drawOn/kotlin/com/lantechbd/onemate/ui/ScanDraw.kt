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
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.recognition.Ink
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.lantechbd.onemate.engine.Evaluator
import com.lantechbd.onemate.engine.ScanClean
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

// Handwriting pad of Scan / Draw (ML Kit digital ink). Compiled only when the Gradle property onemate.draw is true.

/** One drawn stroke: the points with their times. */
private class InkStroke(val points: MutableList<Offset> = mutableListOf(), val times: MutableList<Long> = mutableListOf())

/** Handwriting language of the Draw pad: 0 = automatic (English and Bengali together), 1 = English, 2 = Bengali. */
private fun inkTags(choice: Int): List<String> = when (choice) {
    1 -> listOf("en-US")
    2 -> listOf("bn")
    else -> listOf("en-US", "bn")
}

/** A writing pad; when the pen is lifted for a moment the handwriting is recognised. */
@Composable
internal fun DrawPart(choice: Int, onFound: (List<String>) -> Unit, onStatus: (String) -> Unit) {
    val context = LocalContext.current
    val strokes = remember { mutableStateListOf<InkStroke>() }
    var version by remember { mutableStateOf(0) }
    var modelReady by remember { mutableStateOf(false) }
    val ink = GColors.TextPrimary
    var eraser by remember { mutableStateOf(false) }

    val models = remember(choice) {
        inkTags(choice).mapNotNull { tag ->
            try {
                DigitalInkRecognitionModelIdentifier.fromLanguageTag(tag)?.let { DigitalInkRecognitionModel.builder(it).build() }
            } catch (ex: Exception) {
                null
            }
        }
    }
    // Make sure every handwriting model is on the phone (each is downloaded once, needs the internet the first time)
    LaunchedEffect(models) {
        modelReady = false
        if (models.isEmpty()) {
            onStatus(t("Handwriting is not available.", "হাতে লেখা পড়া এখানে সম্ভব নয়।"))
        } else {
            try {
                val manager = RemoteModelManager.getInstance()
                for (model in models) {
                    if (!manager.isModelDownloaded(model).await()) {
                        onStatus(t("Downloading the handwriting model once…", "হাতের লেখার মডেল একবার ডাউনলোড হচ্ছে…"))
                        manager.download(model, DownloadConditions.Builder().build()).await()
                    }
                }
                modelReady = true
                onStatus("")
            } catch (ex: Exception) {
                onStatus(t("The handwriting model could not be downloaded. Check the internet and try again.", "মডেল ডাউনলোড হয়নি। ইন্টারনেট দেখে আবার চেষ্টা করুন।"))
            }
        }
    }

    // Recognise a moment after the last stroke
    LaunchedEffect(version, modelReady, models) {
        if (!modelReady || models.isEmpty() || strokes.isEmpty()) return@LaunchedEffect
        kotlinx.coroutines.delay(700)
        try {
            val builder = Ink.builder()
            strokes.forEach { s ->
                val sb = Ink.Stroke.builder()
                s.points.forEachIndexed { i, p -> sb.addPoint(Ink.Point.create(p.x, p.y, s.times[i])) }
                builder.addStroke(sb.build())
            }
            val inkData = builder.build()
            // Every chosen model reads the same ink; the readings are merged, the ones that calculate first
            val readings = models.map { model ->
                val recognizer = DigitalInkRecognition.getClient(DigitalInkRecognizerOptions.builder(model).build())
                recognizer.recognize(inkData).await().candidates.map { it.text }
            }
            onFound(ScanClean.mergeReadings(readings))
        } catch (ex: Exception) {
            onStatus(t("Could not read the handwriting.", "হাতের লেখা পড়া যায়নি।"))
        }
    }

    Canvas(
        Modifier.fillMaxWidth().height(270.dp).clip(RoundedCornerShape(14.dp)).background(GColors.Surface)
            .mouseGrab()
            .pointerInput(eraser) {
                // In eraser mode a tap or a drag removes only the strokes that pass near the finger
                fun erase(at: androidx.compose.ui.geometry.Offset) {
                    val near = 28f
                    val before = strokes.size
                    strokes.removeAll { st -> st.points.any { p -> (p - at).getDistance() <= near } }
                    if (strokes.size != before) version++
                }
                if (eraser) {
                    detectTapGestures { erase(it) }
                } else {
                    detectDragGestures(
                        onDragStart = { o ->
                            val s = InkStroke()
                            s.points.add(o); s.times.add(System.currentTimeMillis())
                            strokes.add(s)
                        },
                        onDrag = { change, _ ->
                            strokes.lastOrNull()?.let { it.points.add(change.position); it.times.add(System.currentTimeMillis()) }
                            version++
                        },
                        onDragEnd = { version++ },
                    )
                }
            }
            .pointerInput(eraser) {
                if (eraser) detectDragGestures(onDrag = { change, _ ->
                    val at = change.position
                    val before = strokes.size
                    strokes.removeAll { st -> st.points.any { p -> (p - at).getDistance() <= 28f } }
                    if (strokes.size != before) version++
                })
            },
    ) {
        // Reading the counter makes the pad redraw while the finger moves
        @Suppress("UNUSED_VARIABLE") val redraw = version
        strokes.forEach { s ->
            if (s.points.size > 1) {
                val path = Path().apply {
                    moveTo(s.points[0].x, s.points[0].y)
                    for (i in 1 until s.points.size) lineTo(s.points[i].x, s.points[i].y)
                }
                drawPath(path, ink, style = DrawStroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        RefButton(t("Undo", "আনডু"), { if (strokes.isNotEmpty()) { strokes.removeAt(strokes.lastIndex); version++ } }, modifier = Modifier.weight(1f), filled = false)
        RefButton(t("Eraser", "রাবার"), { eraser = !eraser }, modifier = Modifier.weight(1f), filled = eraser)
        RefButton(t("Clear", "মুছুন"), { strokes.clear(); version++; onFound(emptyList()); onStatus("") }, modifier = Modifier.weight(1f), filled = false)
    }
    if (eraser) BasicText(t("Eraser on: tap or drag over a stroke to delete only that stroke.", "রাবার চালু: কোনো দাগের ওপর ট্যাপ করুন বা টানুন, শুধু ওই দাগ মুছবে।"), style = label(12, GColors.AmberText))
    BasicText(t("Write the expression with digits (English or Bengali) and + − × ÷ in one line.", "অঙ্কটি এক লাইনে সংখ্যা (ইংরেজি বা বাংলা) ও + − × ÷ দিয়ে লিখুন।"), style = label(12, GColors.TextSecondary))
}
