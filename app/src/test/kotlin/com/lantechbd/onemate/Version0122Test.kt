package com.lantechbd.onemate

import com.lantechbd.onemate.engine.ReviewLog
import com.lantechbd.onemate.engine.UsageRank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Version0122Test {
    private val day = 24 * 60 * 60 * 1000L

    @Test
    fun ratingCardNeedsDaysAndVisits() {
        var log = ReviewLog()
        // Twelve visits on one day are not enough
        for (i in 0 until 12) log = log.opened(100 * day + i * 3_600_000L, 100)
        assertEquals(12, log.visits)
        assertEquals(1, log.days)
        assertFalse(log.due(101 * day))
        for (d in 101L..104L) log = log.opened(d * day, d)
        assertEquals(5, log.days)
        assertTrue(log.due(104 * day))
        // After asking it rests for three months
        val asked = log.asked(104 * day)
        assertFalse(asked.due(150 * day))
        assertTrue(asked.due(195 * day))
    }

    @Test
    fun shortBreaksAreOneVisit() {
        val first = ReviewLog().opened(day, 1)
        val again = first.opened(day + 60_000, 1)
        assertEquals(1, again.visits)
        assertEquals(2, again.opened(day + 3_600_000, 1).visits)
        assertEquals(first, ReviewLog.decode(first.encode()))
        assertEquals(ReviewLog(), ReviewLog.decode("broken"))
        assertEquals(ReviewLog(), ReviewLog.decode(null))
    }

    @Test
    fun mostUsedToolsComeFirst() {
        var list = emptyList<Pair<String, Int>>()
        repeat(5) { list = UsageRank.used(list, "t:matrix") }
        repeat(3) { list = UsageRank.used(list, "t:graph") }
        repeat(3) { list = UsageRank.used(list, "t:eng@2") }
        list = UsageRank.used(list, "m:Khata")
        val valid = setOf("t:matrix", "t:graph", "t:eng@2", "m:Khata")
        assertEquals(listOf("t:matrix", "t:eng@2", "t:graph"), UsageRank.top(list, valid, 3))
        assertEquals(listOf("t:matrix"), UsageRank.top(list, valid, 1))
        // An unknown id (for example a removed tool) is left out
        assertEquals(listOf("t:matrix"), UsageRank.top(list, setOf("t:matrix"), 3))
        assertEquals(list, UsageRank.decode(UsageRank.encode(list)))
        assertEquals(emptyList<Pair<String, Int>>(), UsageRank.decode(""))
    }

    @Test
    fun oldCountsFade() {
        var list = listOf("t:a" to 199, "t:b" to 10)
        list = UsageRank.used(list, "t:a")
        assertEquals(listOf("t:b" to 5, "t:a" to 100), list)
    }
}
