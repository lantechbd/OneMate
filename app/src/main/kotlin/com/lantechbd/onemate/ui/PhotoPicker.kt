package com.lantechbd.onemate.ui

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Round photo, or the given letter on an amber circle when there is no photo. */
@Composable
fun PhotoAvatar(photo: String, letter: String, size: Int) {
    val bitmap = remember(photo) { if (photo.isEmpty()) null else PhotoUtil.decode(photo) }
    // The amber backdrop is only for the letter; behind a photo it would show as a faint ring at the edge
    Box(Modifier.size(size.dp).clip(CircleShape).then(if (bitmap == null) Modifier.background(if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber) else Modifier), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(bitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            BasicText(letter, style = label((size * 0.45f).toInt(), if (WhiteLook.on) Color.White else GColors.Ink, FontWeight.Bold))
        }
    }
}

/** Take / choose / edit / remove buttons for one photo. The edited picture is returned as the app's photo string. */
@Composable
fun PhotoActions(photo: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    var captureUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var editing by remember { mutableStateOf<Bitmap?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = captureUri
        if (ok && uri != null) {
            PhotoUtil.loadBitmap(context, uri)?.let { editing = it }
                ?: Toast.makeText(context, t("Could not read the picture.", "ছবিটি পড়া যায়নি।"), Toast.LENGTH_SHORT).show()
        }
    }
    val openCamera = rememberCameraOpener(camera)
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            PhotoUtil.loadBitmap(context, uri)?.let { editing = it }
                ?: Toast.makeText(context, t("Could not read the picture.", "ছবিটি পড়া যায়নি।"), Toast.LENGTH_SHORT).show()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SmallPill(t("Take photo", "ছবি তুলুন")) {
            try {
                val dir = java.io.File(context.cacheDir, "photos").apply { mkdirs() }
                val file = java.io.File(dir, "capture.jpg")
                val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
                captureUri = uri
                openCamera(uri)
            } catch (ex: Exception) {
                Toast.makeText(context, t("No camera app found.", "ক্যামেরা অ্যাপ পাওয়া যায়নি।"), Toast.LENGTH_SHORT).show()
            }
        }
        SmallPill(t("Choose from gallery", "গ্যালারি থেকে নিন")) {
            gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        if (photo.isNotEmpty()) {
            SmallPill(t("Edit photo", "ছবি এডিট")) { PhotoUtil.decode(photo)?.let { editing = it } }
            SmallPill(t("Remove photo", "ছবি মুছুন")) { onChange("") }
        }
    }
    editing?.let { b ->
        Dialog(onDismissRequest = { editing = null }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            Box(Modifier.fillMaxSize()) {
                PhotoEditor(source = b, onDone = { onChange(PhotoUtil.finish(it)); editing = null }, onCancel = { editing = null })
                MouseHost()
            }
        }
    }
}
