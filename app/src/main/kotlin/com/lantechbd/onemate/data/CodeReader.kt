package com.lantechbd.onemate.data

import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.common.InputImage
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * v0.1.454 (samples L4, M1 to M8, N1): reads codes. The camera page is Google's own one from Play services, so this app needs no
 * permission for the camera here; pictures are read on the phone with ML Kit.
 */
object CodeReader {
    /** The kinds of codes of each choice of the page, as ML Kit numbers them; 0 = all. */
    val KINDS: List<List<Int>> = listOf(listOf(0), listOf(256), listOf(32, 64, 512, 1024), listOf(32), listOf(16), listOf(2048), listOf(4096), listOf(1, 2), listOf(128, 8, 4))

    /** The name of a kind of code. */
    fun name(format: Int): String = when (format) {
        1 -> "Code 128"; 2 -> "Code 39"; 4 -> "Code 93"; 8 -> "Codabar"; 16 -> "Data Matrix"; 32 -> "EAN-13"; 64 -> "EAN-8"; 128 -> "ITF"; 256 -> "QR"; 512 -> "UPC-A"; 1024 -> "UPC-E"; 2048 -> "PDF417"; 4096 -> "Aztec"; else -> "Code"
    }

    /** Opens the scanner once. [onEnd] gets null when the user went back and the reason when it could not open. */
    fun scan(context: Context, s: CodeSet, onEnd: (String?) -> Unit, onCode: (String, Int) -> Unit) {
        try {
            val b = GmsBarcodeScannerOptions.Builder()
            val k = KINDS.getOrElse(s.what) { KINDS[0] }
            if (k[0] != 0) b.setBarcodeFormats(k[0], *k.drop(1).toIntArray())
            if (s.zoom) b.enableAutoZoom()
            GmsBarcodeScanning.getClient(context, b.build()).startScan()
                .addOnSuccessListener { c -> val raw = c.rawValue ?: c.displayValue; if (raw.isNullOrEmpty()) onEnd("empty") else { said(context, s); onCode(raw, c.format) } }
                .addOnCanceledListener { onEnd(null) }
                .addOnFailureListener { ex -> onEnd(ex.message ?: "error") }
        } catch (ex: Exception) { onEnd(ex.message ?: "error") }
    }

    /** All codes in a picture with their kinds, the largest first; null when the reader is not ready on this phone. */
    suspend fun read(bitmap: Bitmap): List<Pair<String, Int>>? = suspendCancellableCoroutine { wait ->
        try {
            val client = BarcodeScanning.getClient()
            client.process(InputImage.fromBitmap(bitmap, 0)).addOnCompleteListener { task ->
                client.close()
                val found = if (!task.isSuccessful) null else task.result.sortedByDescending { c -> c.boundingBox?.let { it.width().toLong() * it.height() } ?: 0L }.mapNotNull { c -> (c.rawValue ?: c.displayValue)?.takeIf { it.isNotEmpty() }?.let { it to c.format } }.distinct()
                if (wait.isActive) wait.resume(found)
            }
        } catch (ex: Exception) { if (wait.isActive) wait.resume(null) }
    }

    /** Is [text] what a camera finds in the picture? Null when that cannot be tried. */
    suspend fun check(bitmap: Bitmap, text: String): Boolean? = read(bitmap)?.any { it.first.replace("\r\n", "\n").trim() == text.replace("\r\n", "\n").trim() }

    /** The short beep and the small shake after a code was read. */
    fun said(context: Context, s: CodeSet) {
        if (s.sound < 2) try {
            val g = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
            g.startTone(if (s.sound == 0) ToneGenerator.TONE_PROP_BEEP else ToneGenerator.TONE_PROP_BEEP2, if (s.sound == 0) 90 else 260)
            Handler(Looper.getMainLooper()).postDelayed({ g.release() }, 600L)
        } catch (ex: RuntimeException) { /* the phone has no free sound channel now */ }
        if (s.shake) try { (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)?.vibrate(VibrationEffect.createOneShot(60L, VibrationEffect.DEFAULT_AMPLITUDE)) } catch (ex: RuntimeException) { /* no motor */ }
    }
}
