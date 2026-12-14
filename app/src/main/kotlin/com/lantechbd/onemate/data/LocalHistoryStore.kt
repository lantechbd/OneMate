package com.lantechbd.onemate.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Keeps the history on this device while the user is signed out (newest first; the repository trims it). */
class LocalHistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("history_local", Context.MODE_PRIVATE)

    fun load(): List<HistoryEntry> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                HistoryEntry(o.getString("id"), o.getString("e"), o.getString("r"), o.getLong("t"), o.optBoolean("k", false), o.optString("g", ""), o.optString("n", ""), o.optString("o", ""), o.optLong("d", 0L), o.optBoolean("ac", false), o.optString("s", ""))
            }
        } catch (ex: Exception) {
            emptyList()
        }
    }

    fun save(list: List<HistoryEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("id", it.id).put("e", it.expression).put("r", it.result).put("t", it.createdAt).put("k", it.locked).put("g", it.geo).put("n", it.name).put("o", it.notes).put("d", it.deletedAt).put("ac", it.archived).put("s", it.steps))
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    fun clear() = prefs.edit().remove(KEY).apply()

    private companion object {
        const val KEY = "entries"
    }
}
