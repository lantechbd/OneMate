package com.lantechbd.onemate.data

import android.content.Context

/**
 * The last copied texts (newest first, at most [MAX]) offered by the paste list of the calculator.
 * Kept in memory only: it lasts until the app is closed or the phone restarts.
 */
object PasteHistory {
    const val MAX = 30
    private const val ITEM_MAX = 200

    private var items: List<String> = emptyList()

    /** The saved texts, newest first. */
    @Synchronized
    @Suppress("UNUSED_PARAMETER")
    fun list(context: Context): List<String> = items

    /** Puts a text at the front (a repeated text moves to the front); the oldest ones beyond [MAX] are dropped. */
    @Synchronized
    @Suppress("UNUSED_PARAMETER")
    fun add(context: Context, text: String) {
        val clean = text.trim().take(ITEM_MAX)
        if (clean.isEmpty()) return
        items = (listOf(clean) + items.filter { it != clean }).take(MAX)
    }

    /** Removes one text from the list. */
    @Synchronized
    @Suppress("UNUSED_PARAMETER")
    fun remove(context: Context, text: String) {
        items = items.filter { it != text }
    }
}
