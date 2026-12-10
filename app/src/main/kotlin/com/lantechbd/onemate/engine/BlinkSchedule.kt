package com.lantechbd.onemate.engine

/** The attention blink of the More button: at most [PER_HOUR] times in an hour, whether More is opened or not. */
object BlinkSchedule {
    const val PER_HOUR = 10
    const val GAP_MS = 3_600_000L / PER_HOUR
    /** The mouse key does not start a blink in the last part of the gap, close before the next blink of More. */
    const val MOUSE_CLEAR_MS = 60_000L

    /**
     * The mouse key blinks half way between two blinks of the More button, so the two never move together. Gives the wait
     * before the turn of the mouse key, or null when it has no turn until More blinks again.
     */
    fun mouseWaitMs(moreAt: Long, mouseAt: Long, now: Long): Long? {
        if (moreAt <= 0L || moreAt > now || mouseAt >= moreAt || now - moreAt >= GAP_MS - MOUSE_CLEAR_MS) return null
        return (moreAt + GAP_MS / 2 - now).coerceAtLeast(0L)
    }

    /** The three blinking buttons repeat every two minutes, each at its own point of the cycle, so they never blink together. */
    const val CYCLE_MS = 120_000L
    const val MORE_AT_MS = 0L
    const val MOUSE_AT_MS = 40_000L
    const val GRID_AT_MS = 80_000L

    /** Milliseconds until the next turn of a button whose point in the two-minute cycle is [offsetMs] (never zero). */
    fun cycleWaitMs(now: Long, offsetMs: Long): Long {
        val wait = ((offsetMs - now % CYCLE_MS) % CYCLE_MS + CYCLE_MS) % CYCLE_MS
        return if (wait == 0L) CYCLE_MS else wait
    }

    /** Milliseconds to wait before the next blink, when the last one was at [lastAt] (0 = never). */
    fun waitMs(lastAt: Long, now: Long): Long =
        // A last time in the future means the phone's clock was set back: blink now and start counting again
        if (lastAt <= 0L || lastAt > now) 0L else (lastAt + GAP_MS - now).coerceAtLeast(0L)
}
