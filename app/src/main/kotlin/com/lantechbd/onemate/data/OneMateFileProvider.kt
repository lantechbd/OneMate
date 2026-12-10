package com.lantechbd.onemate.data

import android.net.Uri
import androidx.core.content.FileProvider

/**
 * FileProvider that reports SVG files as a generic file type. Messaging apps such as WhatsApp treat "image/svg+xml"
 * as a picture, fail to decode it and then show a misleading "no internet" message; as a generic file it is sent as a document.
 */
class OneMateFileProvider : FileProvider() {
    override fun getType(uri: Uri): String? {
        val path = uri.lastPathSegment.orEmpty()
        return if (path.endsWith(".svg", ignoreCase = true)) "application/octet-stream" else super.getType(uri)
    }
}
