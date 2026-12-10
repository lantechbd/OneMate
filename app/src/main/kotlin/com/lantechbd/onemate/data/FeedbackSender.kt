package com.lantechbd.onemate.data

import android.os.Build
import com.lantechbd.onemate.Links
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Sends a feedback message from inside the app to the feedback receiver (Google Apps Script web app that e-mails the admin).
 * When the user is signed in, a sign-in proof is added so the receiver can confirm the user's e-mail.
 */
object FeedbackSender {
    /** True once the receiver address has been set in [Links.FEEDBACK_URL]. */
    val configured: Boolean get() = Links.FEEDBACK_URL.isNotBlank()

    /** Returns true when the receiver confirmed the message. */
    suspend fun send(message: String, version: String, idToken: String?, claimedEmail: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val body = JSONObject().apply {
                put("key", Links.FEEDBACK_KEY)
                put("message", message.trim().take(3000))
                put("version", version)
                put("android", Build.VERSION.RELEASE.orEmpty())
                put("email", claimedEmail)
                if (!idToken.isNullOrEmpty()) put("idToken", idToken)
            }.toString()
            val conn = URL(Links.FEEDBACK_URL).openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.connectTimeout = 20_000
            conn.readTimeout = 30_000
            conn.doOutput = true
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("Content-Type", "text/plain; charset=utf-8")
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val text = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()
            text.replace(" ", "").contains("\"ok\":true")
        } catch (ex: Exception) {
            false
        }
    }
}
