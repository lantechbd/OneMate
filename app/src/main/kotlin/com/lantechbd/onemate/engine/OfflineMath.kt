package com.lantechbd.onemate.engine

/** v0.1.457: the small sums behind the download page. */
object OfflineMath {
    /** 0 = go on, 2 = no internet, 3 = only mobile data while Wi-Fi is asked for (the numbers of Offline). */
    fun state(internet: Boolean, free: Boolean, wifiOnly: Boolean): Int = if (!internet) 2 else if (wifiOnly && !free) 3 else 0

    /** How much of a run is over, 0 to 1: the finished ones and the part of the one that runs. */
    fun part(finished: Int, waiting: Int, part: Float): Float {
        val all = finished + waiting
        return if (all <= 0) 0f else ((finished + part.coerceIn(0f, 1f)) / all).coerceIn(0f, 1f)
    }

    /** The sum of the sizes, or 0 when one of them is not known: a sum that is too small would mislead. */
    fun sum(sizes: List<Long>): Long = if (sizes.isEmpty() || sizes.any { it <= 0L }) 0L else sizes.sum()
}
