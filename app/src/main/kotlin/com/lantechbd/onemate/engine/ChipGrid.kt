package com.lantechbd.onemate.engine

/**
 * Layout rule of the option chips of the tools: one row of four columns.
 * Up to [COLUMNS] options are all shown; with more, [MAX_WITH_PICKER] are shown and the last column is a button that opens
 * the full list.
 */
object ChipGrid {
    const val COLUMNS = 4
    const val MAX_WITH_PICKER = COLUMNS - 1

    /** True when the options do not fit in the row and a button for the full list is needed. */
    fun hasPicker(count: Int): Boolean = count > COLUMNS

    /** The indexes of the options that are drawn as chips; the chosen option is always among them. */
    fun visible(count: Int, selected: Int): List<Int> {
        if (!hasPicker(count)) return (0 until count).toList()
        val shown = (0 until MAX_WITH_PICKER).toMutableList()
        if (selected >= MAX_WITH_PICKER && selected < count) shown[MAX_WITH_PICKER - 1] = selected
        return shown
    }

    /** Number of grid rows used for [count] options. */
    fun rows(count: Int): Int = if (count <= 0) 0 else 1
}
