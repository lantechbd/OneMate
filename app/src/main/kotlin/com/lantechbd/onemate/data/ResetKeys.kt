package com.lantechbd.onemate.data

import android.content.Context

/**
 * v0.1.455: Reset for a store that keeps its choices in a settings file. Takes [keys] out of [file], lets the store read the file anew with
 * [renew], and gives back the way to put the earlier choices in their place again. Everything else in the file stays as it is.
 */
internal fun resetKeys(context: Context, file: String, keys: List<String>, renew: () -> Unit): () -> Unit {
    val p = context.getSharedPreferences(file, Context.MODE_PRIVATE)
    val old = p.all.filterKeys { it in keys }
    fun clear() = p.edit().apply { keys.forEach { remove(it) } }
    clear().apply()
    renew()
    return {
        val e = clear()
        old.forEach { (k, v) ->
            when (v) {
                is String -> e.putString(k, v)
                is Int -> e.putInt(k, v)
                is Long -> e.putLong(k, v)
                is Float -> e.putFloat(k, v)
                is Boolean -> e.putBoolean(k, v)
            }
        }
        e.apply()
        renew()
    }
}
