package com.lantechbd.onemate.data

import android.content.Context
import com.google.firebase.remoteconfig.FirebaseRemoteConfig

/**
 * v0.1.451: newer holiday lists and the Hijri correction for Bangladesh, sent by the owner from the Firebase console
 * (Remote Config) without an app update. With no internet the copy saved on the phone is used.
 *
 * Two Remote Config parameters:
 *  - holidays_bd     : the list, one holiday on a line as date|kind|group|moon|English|Bangla (see engine/Holidays.kt).
 *                      A year in this list takes the place of the same year in the app.
 *  - hijri_adjust_bd : -2 to 2 days, used when the moon was sighted on another day than expected
 */
object CalendarOnline {
    const val KEY_LIST = "holidays_bd"
    const val KEY_ADJUST = "hijri_adjust_bd"
    val defaults: Map<String, Any> = mapOf(KEY_LIST to "", KEY_ADJUST to "0")

    /** Keeps what Remote Config holds now; true when something changed. */
    fun keep(context: Context, rc: FirebaseRemoteConfig): Boolean = try {
        CalendarStore.keepOnline(context.applicationContext, rc.getString(KEY_LIST), rc.getString(KEY_ADJUST).trim().toIntOrNull()?.coerceIn(-2, 2) ?: 0)
    } catch (e: Exception) { false }

    /** Asks the internet now. [done] gets 0 = could not reach it, 1 = nothing newer, 2 = a newer list was saved. */
    fun refresh(context: Context, done: (Int) -> Unit) {
        try {
            val rc = FirebaseRemoteConfig.getInstance()
            rc.fetch(0L).addOnCompleteListener { task ->
                if (!task.isSuccessful) done(0)
                else rc.activate().addOnCompleteListener { done(if (keep(context, rc)) 2 else 1) }
            }
        } catch (e: Exception) {
            done(0)
        }
    }
}
