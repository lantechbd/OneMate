package com.lantechbd.onemate.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * v0.1.284: when the manifest lists the CAMERA permission (Measure is built in), Android refuses to open the camera
 * app for a picture until that permission is granted. Builds without Measure list no such permission and need nothing.
 */
internal object CameraGate {
    private var declared: Boolean? = null

    /** True when the camera permission has to be asked for before the camera app can be opened. */
    fun needsPermission(context: Context): Boolean {
        var listed = declared
        if (listed == null) {
            listed = try {
                context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
                    .requestedPermissions?.contains(Manifest.permission.CAMERA) == true
            } catch (ex: Exception) {
                false
            }
            declared = listed
        }
        return listed && context.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
    }
}

/** Opens the camera app for one picture saved to the given address, asking for the camera permission first when it is needed. */
@Composable
internal fun rememberCameraOpener(launcher: ActivityResultLauncher<Uri>): (Uri) -> Unit {
    val context = LocalContext.current
    var waiting by remember { mutableStateOf<Uri?>(null) }
    val open: (Uri) -> Unit = { uri ->
        try {
            launcher.launch(uri)
        } catch (ex: Exception) {
            Toast.makeText(context, t("No camera app found.", "ক্যামেরা অ্যাপ পাওয়া যায়নি।"), Toast.LENGTH_SHORT).show()
        }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val uri = waiting
        waiting = null
        if (granted && uri != null) {
            open(uri)
        } else if (!granted) {
            Toast.makeText(context, t("The camera was not allowed. You can choose a picture from the gallery instead.", "ক্যামেরার অনুমতি দেওয়া হয়নি। চাইলে গ্যালারি থেকে ছবি নিতে পারেন।"), Toast.LENGTH_LONG).show()
        }
    }
    return { uri ->
        if (CameraGate.needsPermission(context)) {
            waiting = uri
            ask.launch(Manifest.permission.CAMERA)
        } else {
            open(uri)
        }
    }
}
