package com.lantechbd.onemate.engine

/**
 * When the Play rating card may be asked for: only after real use (several days and visits) and then rarely.
 * Google decides on its side whether the card is really shown.
 */
data class ReviewLog(
    val visits: Int = 0,
    val days: Int = 0,
    val lastDay: Long = -1,
    val lastVisit: Long = 0,
    val lastAsk: Long = 0,
) {
    /** The app came to the screen at [now] (milliseconds) on the local calendar day [day]. */
    fun opened(now: Long, day: Long): ReviewLog {
        // Coming back after a short break belongs to the same visit
        val newVisit = lastVisit == 0L || now < lastVisit || now - lastVisit >= SAME_VISIT
        val newDay = day != lastDay
        return copy(
            visits = if (newVisit) minOf(visits + 1, 100_000) else visits,
            days = if (newDay) minOf(days + 1, 100_000) else days,
            lastDay = day,
            lastVisit = if (newVisit) now else lastVisit,
        )
    }

    fun due(now: Long): Boolean = visits >= MIN_VISITS && days >= MIN_DAYS && (lastAsk == 0L || now - lastAsk >= ASK_GAP)

    fun asked(now: Long): ReviewLog = copy(lastAsk = now)

    fun encode(): String = "$visits,$days,$lastDay,$lastVisit,$lastAsk"

    companion object {
        const val MIN_VISITS = 10
        const val MIN_DAYS = 5
        private const val SAME_VISIT = 30 * 60 * 1000L
        const val ASK_GAP = 90 * 24 * 60 * 60 * 1000L

        fun decode(text: String?): ReviewLog {
            val p = text?.split(",")?.mapNotNull { it.toLongOrNull() } ?: return ReviewLog()
            return if (p.size != 5) ReviewLog() else ReviewLog(p[0].toInt(), p[1].toInt(), p[2], p[3], p[4])
        }
    }
}
