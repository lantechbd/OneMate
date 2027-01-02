package com.lantechbd.onemate

import com.lantechbd.onemate.engine.ShortcutList
import com.lantechbd.onemate.engine.ShortcutList.Item
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v0.1.455: the list behind the shortcut folder, the "Mine" tab and the phone's home screen. */
class ShortcutListTest {
    private val eight = ShortcutList.FIRST.map { Item(it) }

    @Test fun aNewPhoneHasTheEightPages() {
        assertEquals(eight, ShortcutList.decode(null))
        assertEquals(8, ShortcutList.start.size)
        assertFalse(ShortcutList.changed(ShortcutList.start))
    }

    /** v0.1.456: the switch of the look stays in the list while it is not shown, and taking it away is no change that Reset offers to undo. */
    @Test fun aHiddenPageDoesNotCount() {
        val hidden = setOf("page:theme")
        assertFalse(ShortcutList.changed(ShortcutList.start, hidden))
        assertFalse(ShortcutList.changed(ShortcutList.without(ShortcutList.start, "page:theme"), hidden))
        assertTrue(ShortcutList.changed(ShortcutList.without(ShortcutList.start, "page:theme")))
        assertTrue(ShortcutList.changed(ShortcutList.without(ShortcutList.start, "page:cnc"), hidden))
    }

    @Test fun anEmptiedFolderStaysEmpty() {
        assertEquals(emptyList<Item>(), ShortcutList.decode(""))
        assertEquals("", ShortcutList.encode(emptyList()))
        assertTrue(ShortcutList.changed(emptyList()))
    }

    @Test fun theSavedListReadsBackTheSame() {
        val list = ShortcutList.put(ShortcutList.put(eight, "tool:ev_religion@qibla", "কিবলা\tদিক\nএখন"), "Medical")
        val back = ShortcutList.decode(ShortcutList.encode(list))
        assertEquals(list, back)
        // A tab or a new line inside a name can never break the line of the list
        assertEquals("কিবলা দিক এখন", back.first { it.id == "tool:ev_religion@qibla" }.own)
        assertEquals("", back.last().own)
    }

    @Test fun nothingStandsInItTwice() {
        val once = ShortcutList.put(eight, "tool:ev_age", "বয়স")
        val again = ShortcutList.put(once, "tool:ev_age", "আমার বয়স")
        assertEquals(once.size, again.size)
        assertEquals("আমার বয়স", again.last().own)
        assertEquals(1, ShortcutList.decode("a\t1\na\t2\n\nb").count { it.id == "a" })
        assertEquals(listOf("a", "b"), ShortcutList.decode("a\t1\na\t2\n\nb").map { it.id })
    }

    @Test fun anyOfThemCanBeTakenAwayAndResetBringsTheEightBack() {
        var list = ShortcutList.put(eight, "tool:ev_note")
        list = ShortcutList.without(ShortcutList.without(list, "page:cnc"), "page:basic")
        assertEquals(7, list.size)
        assertEquals(listOf("tool:ev_note"), ShortcutList.mine(list).map { it.id })
        assertTrue(ShortcutList.changed(list))
        val reset = ShortcutList.reset(list)
        assertEquals(eight.map { it.id } + "tool:ev_note", reset.map { it.id })
        assertFalse(ShortcutList.changed(reset))
    }

    @Test fun aNewOrderOfTheOwnOnesLeavesThePagesInTheirPlaces() {
        val list = listOf(Item("x"), Item("page:sci"), Item("y"), Item("page:basic"), Item("z"))
        val next = ShortcutList.orderMine(list, listOf(Item("z"), Item("x"), Item("y")))
        assertEquals(listOf("z", "page:sci", "x", "page:basic", "y"), next.map { it.id })
        // A list that does not fit (one was taken away meanwhile) loses nothing
        assertEquals(list.map { it.id }.toSet(), ShortcutList.orderMine(list, listOf(Item("z"))).map { it.id }.toSet())
    }

    @Test fun theListNeverGrowsPastItsLimit() {
        var list = emptyList<Item>()
        for (i in 0 until ShortcutList.MOST + 30) list = ShortcutList.put(list, "id$i")
        assertEquals(ShortcutList.MOST, list.size)
        assertEquals(ShortcutList.MOST, ShortcutList.decode((0 until 500).joinToString("\n") { "id$it\t" }).size)
    }
}
