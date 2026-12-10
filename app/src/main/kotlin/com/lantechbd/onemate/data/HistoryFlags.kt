package com.lantechbd.onemate.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Pin and star marks of history lines. They are kept on this phone (not in the Google sync), so they always save,
 * with or without a sign-in. [pinned] and [starred] are Compose state, so the list updates the moment a mark changes.
 */
object HistoryFlags {
    private var prefs: SharedPreferences? = null

    var pinned by mutableStateOf<Set<String>>(emptySet())
        private set
    var starred by mutableStateOf<Set<String>>(emptySet())
        private set

    /** Loads the saved marks once. Safe to call every time a screen opens. */
    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("history_flags", Context.MODE_PRIVATE)
        prefs = p
        pinned = p.getStringSet("pinned", emptySet())?.toSet() ?: emptySet()
        starred = p.getStringSet("starred", emptySet())?.toSet() ?: emptySet()
    }

    fun togglePinned(id: String) {
        pinned = if (id in pinned) pinned - id else pinned + id
        prefs?.edit()?.putStringSet("pinned", pinned.toSet())?.apply()
    }

    fun toggleStarred(id: String) {
        starred = if (id in starred) starred - id else starred + id
        prefs?.edit()?.putStringSet("starred", starred.toSet())?.apply()
    }
}
