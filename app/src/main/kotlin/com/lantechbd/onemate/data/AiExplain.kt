package com.lantechbd.onemate.data

import android.graphics.Bitmap
import android.util.Base64
import com.google.firebase.auth.FirebaseAuth
import com.lantechbd.onemate.Links
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Sends a cropped picture to the OneMate AI service (the Cloud Function in the "ai-backend" folder) and returns its explanation.
 * The AI key never lives in the app: the service checks the signed-in user and the premium status, then asks the AI.
 */
object AiExplain {
    sealed class Result {
        class Text(val text: String) : Result()
        /** The service is not set up, the user is not signed in, or something failed; [message] says what to tell the user. */
        class Problem(val message: String) : Result()
    }

    suspend fun explain(picture: Bitmap, bangla: Boolean): Result = withContext(Dispatchers.IO) {
        if (Links.AI_URL.isEmpty()) {
            return@withContext Result.Problem(if (bangla) "এআই সার্ভিস এখনও চালু হয়নি।" else "The AI service is not switched on yet.")
        }
        val user = FirebaseAuth.getInstance().currentUser
            ?: return@withContext Result.Problem(if (bangla) "এআই ব্যবহার করতে আগে অ্যাকাউন্টে লগইন করুন।" else "Sign in to your account to use the AI.")
        try {
            val token = user.getIdToken(false).await().token.orEmpty()
            val bytes = ByteArrayOutputStream().also { picture.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
            val body = JSONObject().put("image", Base64.encodeToString(bytes, Base64.NO_WRAP)).put("lang", if (bangla) "bn" else "en").toString()
            val conn = (URL(Links.AI_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 60000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $token")
            }
            conn.outputStream.use { it.write(body.toByteArray()) }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()
            when {
                code in 200..299 -> Result.Text(JSONObject(text).optString("text").ifEmpty { if (bangla) "উত্তর পাওয়া যায়নি।" else "No answer came back." })
                code == 403 -> Result.Problem(if (bangla) "এআই ব্যাখ্যা প্রিমিয়াম সদস্যদের জন্য।" else "AI explanations are for premium members.")
                code == 429 -> Result.Problem(if (bangla) "আজকের সীমা শেষ। কাল আবার চেষ্টা করুন।" else "Today's limit is used up. Try again tomorrow.")
                else -> Result.Problem(if (bangla) "এআই এখন উত্তর দিতে পারছে না।" else "The AI could not answer right now.")
            }
        } catch (e: Exception) {
            Result.Problem(if (bangla) "সংযোগ হয়নি। ইন্টারনেট দেখে আবার চেষ্টা করুন।" else "Could not connect. Check the internet and try again.")
        }
    }
}
