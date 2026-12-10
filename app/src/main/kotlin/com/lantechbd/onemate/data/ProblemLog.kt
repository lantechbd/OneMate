package com.lantechbd.onemate.data

import android.content.Context
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Small problem log kept on the phone. The user copies it from Account > Problem log and sends it for a fix.
 * It holds only the place, the file name and the error text: never calculations or customer data.
 */
object ProblemLog {
    private const val FILE = "problem_log.txt"
    private const val MAX_BYTES = 200_000L

    private fun file(context: Context) = File(context.filesDir, FILE)

    /** Adds one line: time, place and what went wrong. Never throws. */
    fun add(context: Context, place: String, message: String) {
        try {
            val f = file(context)
            if (f.exists() && f.length() > MAX_BYTES) f.delete()
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            f.appendText("$stamp [$place] ${message.take(1000)}\n", Charsets.UTF_8)
        } catch (ex: Exception) {
            // The log must never break the app
        }
    }

    /** App version and phone model, put at the top of the copied text. */
    fun header(context: Context): String {
        val version = try { context.packageManager.getPackageInfo(context.packageName, 0).versionName } catch (ex: Exception) { "?" }
        return "OneMate $version | ${Build.MANUFACTURER} ${Build.MODEL} | Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\n"
    }

    /** The whole log with the device header. */
    fun read(context: Context): String {
        val body = try { file(context).takeIf { it.exists() }?.readText(Charsets.UTF_8).orEmpty() } catch (ex: Exception) { "" }
        return header(context) + (if (body.isBlank()) "(no problems recorded)\n" else body)
    }

    fun clear(context: Context) {
        try { file(context).delete() } catch (ex: Exception) { }
    }
}
