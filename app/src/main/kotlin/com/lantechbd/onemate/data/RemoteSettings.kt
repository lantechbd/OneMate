package com.lantechbd.onemate.data

import android.content.Context
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.lantechbd.onemate.ui.UiSettings

/**
 * v0.1.427: settings the owner can change on every phone from the Firebase console (Remote Config), without an app update.
 *
 * Two Remote Config parameters:
 *  - settings_push      : the settings to set, as "key=value;key=value" (for example "cdL=1;cdD=1" for no answer box)
 *  - settings_push_ver  : a whole number; the values are applied once on each phone whenever this number grows
 *
 * Only setting values are sent (data, never code), so this stays inside the Google Play rules. A phone that already
 * applied a number does not apply it again, so a user's own later choice is kept until the owner sends a new number.
 */
object RemoteSettings {
    const val KEY_VALUES = "settings_push"
    const val KEY_VERSION = "settings_push_ver"
    private const val PREFS = "remote_settings"
    private const val DONE = "doneVer"

    /** Defaults for Remote Config: nothing to apply. */
    val defaults: Map<String, Any> = mapOf(KEY_VALUES to "", KEY_VERSION to 0L)

    /** "key=value;key=value" as a map; empty or broken parts are left out. */
    fun parse(text: String): Map<String, String> = text.split(';', '\n')
        .mapNotNull { part ->
            val i = part.indexOf('=')
            if (i <= 0) null else part.substring(0, i).trim() to part.substring(i + 1).trim()
        }
        .filter { it.first.isNotEmpty() && it.second.isNotEmpty() }
        .toMap()

    /** Applies the pushed values once for each new version number. */
    fun applyIfNew(context: Context, rc: FirebaseRemoteConfig) {
        try {
            val ver = rc.getLong(KEY_VERSION)
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (ver <= prefs.getLong(DONE, 0L)) return
            val values = parse(rc.getString(KEY_VALUES))
            if (values.isNotEmpty()) UiSettings.applyRemote(context.applicationContext, values)
            prefs.edit().putLong(DONE, ver).apply()
        } catch (e: Exception) {
            // A broken value is skipped; the phone keeps its settings
        }
    }
}
