package com.lantechbd.onemate.data

import android.content.Context
import android.graphics.Bitmap

/** v0.1.454: stands in when onemate.banglaread=false; the pages then read only English and digits. */
internal object BanglaReader {
    const val HERE = false
    @Suppress("UNUSED_PARAMETER")
    suspend fun lines(context: Context, page: Bitmap): List<TextRead.Line>? = null
}
