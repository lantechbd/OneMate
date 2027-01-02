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
    private const val HEAD_LINES = 24
    private const val TRACE_CHARS = 5000

    /** v0.1.454.1: the open page by its fixed name in the code ("Calc ev_weather"), set by CalcScreen. Never what is written on it. */
    @Volatile var page: String = ""

    private fun file(context: Context) = File(context.filesDir, FILE)

    /**
     * v0.1.454.1: the useful part of a stack trace: the error, its first lines and every line of this app further down. Before, the
     * text was cut after 900 letters, so the place the fault came from was missing.
     */
    fun trace(error: Throwable): String = try {
        buildString {
            var e: Throwable? = error
            var depth = 0
            while (e != null && depth < 4) {
                if (depth > 0) append("Caused by: ")
                append(e.toString().take(400)).append('\n')
                var skipped = 0
                e.stackTrace.forEachIndexed { i, line ->
                    if (i < HEAD_LINES || line.className.startsWith("com.lantechbd.")) {
                        if (skipped > 0) append("\t... ").append(skipped).append('\n')
                        skipped = 0
                        append("\tat ").append(line).append('\n')
                    } else skipped++
                }
                e = e.cause
                depth++
            }
        }.trim().take(TRACE_CHARS)
    } catch (ex: Exception) { error.toString().take(400) }

    /** A fault that closed the app, with the page it happened on. */
    fun crash(context: Context, error: Throwable) = add(context, if (page.isEmpty()) "crash" else "crash, $page", trace(error), TRACE_CHARS)

    /** Adds one line: time, place and what went wrong. Never throws. */
    fun add(context: Context, place: String, message: String, limit: Int = 1000) {
        try {
            val f = file(context)
            if (f.exists() && f.length() > MAX_BYTES) f.delete()
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            f.appendText("$stamp [$place] ${message.take(limit)}\n", Charsets.UTF_8)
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
