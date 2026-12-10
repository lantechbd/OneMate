package com.lantechbd.onemate.data

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.play.core.review.ReviewInfo
import com.google.android.play.core.review.ReviewManager
import com.google.android.play.core.review.ReviewManagerFactory
import com.lantechbd.onemate.engine.ReviewLog

/**
 * The rating card of Google Play (In-App Review API). The app asks no question of its own before it and gives nothing
 * for it. Play shows the card only for installs from Play and limits how often it appears.
 */
object ReviewPrompt {
    private const val PREFS = "onemate_review"
    private const val KEY = "log"

    /** True when the card is prepared, so the next final Back may show it. */
    var ready by mutableStateOf(false)
        private set
    private var manager: ReviewManager? = null
    private var info: ReviewInfo? = null

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun read(context: Context) = ReviewLog.decode(prefs(context).getString(KEY, null))
    private fun write(context: Context, log: ReviewLog) = prefs(context).edit().putString(KEY, log.encode()).apply()

    /** Counts this visit and, when the time has come, prepares the card ahead of time. */
    fun opened(context: Context) {
        val now = System.currentTimeMillis()
        val day = (now + java.util.TimeZone.getDefault().getOffset(now)) / 86_400_000L
        val log = read(context).opened(now, day)
        write(context, log)
        if (ready || !log.due(now)) return
        try {
            val m = ReviewManagerFactory.create(context.applicationContext)
            m.requestReviewFlow().addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    manager = m
                    info = task.result
                    ready = true
                }
            }
        } catch (e: Exception) {
            ProblemLog.add(context, "review", e.javaClass.simpleName)
        }
    }

    /** Shows the prepared card; [done] runs afterwards (also when Play decides to show nothing). */
    fun show(activity: Activity, done: () -> Unit) {
        val m = manager
        val i = info
        manager = null
        info = null
        ready = false
        if (m == null || i == null) {
            done()
            return
        }
        write(activity, read(activity).asked(System.currentTimeMillis()))
        try {
            m.launchReviewFlow(activity, i).addOnCompleteListener { done() }
        } catch (e: Exception) {
            ProblemLog.add(activity, "review", e.javaClass.simpleName)
            done()
        }
    }
}
