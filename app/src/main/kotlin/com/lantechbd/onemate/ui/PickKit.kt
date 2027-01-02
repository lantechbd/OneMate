package com.lantechbd.onemate.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------------------------
// v0.1.454: photos from the camera app or the gallery, speaking instead of typing, and yellow marks behind words.
// ---------------------------------------------------------------------------------------------

internal class PhotoPick(val camera: () -> Unit, val gallery: () -> Unit)

/** A photo from the phone's own camera app or from its gallery; it comes upright and at most about [most] px long. */
@Composable
internal fun rememberPhotoPick(name: String, most: Int = 1600, onPhoto: (Bitmap) -> Unit): PhotoPick {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Kept as a word, so the answer is still known when Android had to close the app while the camera was open
    var target by rememberSaveable { mutableStateOf("") }
    fun take(uri: Uri) {
        scope.launch {
            val got = withContext(Dispatchers.IO) { PhotoUtil.loadBitmap(context, uri, most) }
            if (got == null) islamToast(context, t("The picture could not be read.", "ছবিটি পড়া যায়নি।")) else onPhoto(got)
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok && target.isNotEmpty()) take(Uri.parse(target)) }
    val openCamera = rememberCameraOpener(camera)
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) take(uri) }
    return PhotoPick({
        try {
            val dir = File(context.cacheDir, "photos").apply { mkdirs() }
            val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", File(dir, "$name.jpg"))
            target = uri.toString()
            openCamera(uri)
        } catch (ex: Exception) { islamToast(context, t("No camera app found.", "ক্যামেরা অ্যাপ পাওয়া যায়নি।")) }
    }, { try { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) } catch (ex: Exception) { islamToast(context, t("The gallery could not be opened.", "গ্যালারি খোলা যায়নি।")) } })
}

/** The voice typing of the phone in the language of the page. It has its own microphone page, so this app needs no permission. */
@Composable
internal fun rememberVoice(onText: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val hear = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.takeIf { it.isNotBlank() }?.let(onText)
    }
    val bn = calBn
    return {
        try {
            hear.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (bn) "bn-BD" else "en-US").putExtra(RecognizerIntent.EXTRA_PROMPT, if (bn) "বলুন" else "Speak now"))
        } catch (ex: Exception) { islamToast(context, t("This phone has no voice typing. Install the Google app.", "এই ফোনে মুখে বলে লেখার সুবিধা নেই। Google অ্যাপটি ইনস্টল করুন।")) }
    }
}

/** The yellow behind marked words. */
internal val YellowMark: Color get() = if (WhiteLook.on) Color(0xFFFFF0C2) else Color(0xFF5C4B16)

/** Draws rounded boxes behind parts of a text that was laid out. */
internal fun DrawScope.yellowBoxes(r: TextLayoutResult, at: List<IntRange>, ink: Color) {
    val px = density
    val end = r.layoutInput.text.length
    try {
        at.forEach { g ->
            val a = g.first.coerceIn(0, end)
            val b = (g.last + 1).coerceIn(a, end)
            if (a < b) for (l in r.getLineForOffset(a)..r.getLineForOffset(b - 1)) {
                val last = r.getLineEnd(l, true)
                val from = maxOf(a, r.getLineStart(l))
                val to = minOf(b, last)
                if (from >= to) continue
                val x1 = r.getHorizontalPosition(from, true)
                val x2 = if (to >= last) r.getLineRight(l) else r.getHorizontalPosition(to, true)
                drawRoundRect(ink, Offset(minOf(x1, x2) - 3f * px, r.getLineTop(l) + 1f * px), Size(Math.abs(x2 - x1) + 6f * px, r.getLineBottom(l) - r.getLineTop(l) - 2f * px), CornerRadius(5f * px))
            }
        }
    } catch (ex: RuntimeException) { /* the text changed while it was drawn; the next picture is right again */ }
}

/** A text with yellow boxes behind the places [at]; the words there are bold with [bold]. */
@Composable
internal fun KMarked(text: String, at: List<IntRange>, size: Double, weight: Int = 400, color: Color = Kc.ink, modifier: Modifier = Modifier, line: Double = 0.0, lines: Int = Int.MAX_VALUE, bold: Boolean = true) {
    // The place of each line is only known after the first layout; until then the letters carry the colour themselves
    val layout = remember { mutableStateOf<TextLayoutResult?>(null) }
    var drawn by remember { mutableStateOf(false) }
    val seen = remember { { r: TextLayoutResult -> layout.value = r; drawn = true } }
    val ink = YellowMark
    BasicText(
        buildAnnotatedString { append(text); at.forEach { addStyle(SpanStyle(background = if (drawn) Color.Unspecified else ink, fontWeight = if (bold) FontWeight.W600 else null), it.first.coerceIn(0, text.length), (it.last + 1).coerceIn(0, text.length)) } },
        modifier.drawBehind { layout.value?.let { r -> if (r.layoutInput.text.text == text) yellowBoxes(r, at, ink) } }, style = txStyle(size, weight, color, line), maxLines = lines, overflow = TextOverflow.Ellipsis, onTextLayout = seen,
    )
}
