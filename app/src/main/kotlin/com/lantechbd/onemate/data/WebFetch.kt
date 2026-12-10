package com.lantechbd.onemate.data

import java.net.HttpURLConnection
import java.net.URL

/** The status code and text of a web answer. */
class WebAnswer(val code: Int, val body: String)

/** One small GET request for the tools that read open web services. Call it off the main thread. */
object WebFetch {
    /** Gives the answer, or null when the phone could not reach the service (no internet, timeout). */
    fun get(address: String, timeoutMs: Int = 12000): WebAnswer? = try {
        val c = URL(address).openConnection() as HttpURLConnection
        c.connectTimeout = timeoutMs
        c.readTimeout = timeoutMs
        c.requestMethod = "GET"
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("User-Agent", "OneMate")
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        c.disconnect()
        WebAnswer(code, text)
    } catch (e: java.io.IOException) {
        null
    } catch (e: SecurityException) {
        null
    }
}
