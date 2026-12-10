package com.lantechbd.onemate

import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcReducer
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.calc.NumberHints
import com.lantechbd.onemate.engine.BlinkSchedule
import com.lantechbd.onemate.engine.PadForm
import com.lantechbd.onemate.engine.PadKind
import com.lantechbd.onemate.engine.PadOptions
import com.lantechbd.onemate.engine.PadSheet
import com.lantechbd.onemate.engine.PadSheets
import com.lantechbd.onemate.engine.PageStyle
import com.lantechbd.onemate.engine.PageStyles
import com.lantechbd.onemate.engine.SettingsSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version0127Test {
    // ---- The number blinks first, the result after it ----

    private fun finished(vararg actions: CalcAction): Pair<CalcState, Pair<Long?, String>> {
        var state = CalcState()
        var target: Pair<Long?, String>? = null
        for (a in actions) {
            val old = state
            state = CalcReducer.reduce(old, a)
            NumberHints.target(a, old, state)?.let { target = it }
        }
        return state to target!!
    }

    @Test
    fun theLastNumberBlinksBeforeTheResult() {
        val (state, target) = finished(
            CalcAction.Digit('9'), CalcAction.Operator(CalcReducer.TIMES), CalcAction.Digit('6'), CalcAction.Equals,
        )
        assertEquals(state.lines.last().id, target.first)
        assertEquals("6", target.second)
        assertFalse(NumberHints.resultFirst(target.second, emptySet()))
        // The last number already has its note, or there is no written number: the result blinks at once
        assertTrue(NumberHints.resultFirst("6", setOf("6")))
        assertTrue(NumberHints.resultFirst("", emptySet()))
    }

    // ---- The mouse key blinks between two blinks of More ----

    @Test
    fun theMouseKeyBlinksHalfWayBetweenTwoBlinksOfMore() {
        val more = 10_000_000L
        assertEquals(BlinkSchedule.GAP_MS / 2, BlinkSchedule.mouseWaitMs(more, 0L, more))
        assertEquals(0L, BlinkSchedule.mouseWaitMs(more, 0L, more + BlinkSchedule.GAP_MS / 2 + 5000L))
        // Once in every gap, never close before the next More blink, and not before More ever blinked
        assertNull(BlinkSchedule.mouseWaitMs(more, more + BlinkSchedule.GAP_MS / 2, more + BlinkSchedule.GAP_MS / 2 + 1000L))
        assertNull(BlinkSchedule.mouseWaitMs(more, 0L, more + BlinkSchedule.GAP_MS - 1000L))
        assertNull(BlinkSchedule.mouseWaitMs(0L, 0L, more))
        assertNull(BlinkSchedule.mouseWaitMs(more + 5L, 0L, more))
        assertEquals("0", SettingsSpec.MOUSE_ITEMS.first { it.key == "mouseBlink" }.default)
    }

    // ---- The mouse pad ----

    private val edit = listOf(PadKind.CUT, PadKind.COPY, PadKind.PASTE, PadKind.UNDO, PadKind.REDO, PadKind.ALL)

    private fun pad(form: PadForm, o: PadOptions): PadSheet {
        val size = PadSheets.standard(form)
        return PadSheets.sheet(form, size.w, size.h, o)
    }

    @Test
    fun theEditRowStandsUnderTheTopBarAboveEverythingElse() {
        for (form in PadForm.values().filter { it != PadForm.MINI }) {
            for (drawer in listOf(false, true)) {
                val s = pad(form, PadOptions(swap = form == PadForm.DOCK, editRow = true, keyRow = true, drawerOpen = drawer))
                val top = if (form == PadForm.DRAWER && drawer) PadSheets.DRAWER_HEIGHT else 0f
                val row = edit.map { s.find(it)!! }
                assertEquals("$form", top + 25f, row.minOf { it.y }, 0.01f)
                val bottom = row.maxOf { it.y + it.h }
                val body = listOf(PadKind.LEFT, PadKind.RIGHT, PadKind.DOTS, PadKind.ESC)
                for (kind in body) assertTrue("$form $kind", s.find(kind)!!.y >= bottom - 0.01f)
                // Shift, Ctrl and Alt stay low on the designs that have them at the bottom
                if (form == PadForm.BIG || form == PadForm.CLASSIC || form == PadForm.OUTSIDE) {
                    assertTrue("$form", s.find(PadKind.SHIFT)!!.y > s.find(PadKind.DOTS)!!.y)
                }
            }
        }
        val big = pad(PadForm.BIG, PadOptions(editRow = true))
        assertEquals(280f, big.height, 0.01f)
        assertEquals(110f, big.find(PadKind.DOTS)!!.y, 0.01f)
        assertEquals(280f - 33f, big.find(PadKind.SHIFT)!!.y, 0.01f)
    }

    @Test
    fun floatingPadsCarryTheResizeKeyAtTheTopLeft() {
        for (form in PadForm.values().filter { it.floating }) {
            val s = pad(form, PadOptions(fold = true, editRow = true, resize = true))
            val key = s.find(PadKind.RESIZE)!!
            assertTrue("$form", key.y < 22f && key.x < s.width / 2f)
            assertEquals("$form", PadKind.RESIZE, s.hit(key.x + key.w / 2f, key.y + key.h / 2f))
            assertNotNull("$form", s.find(PadKind.GRIP))
        }
        assertNull(pad(PadForm.BIG, PadOptions()).find(PadKind.RESIZE))
    }

    // ---- Settings of single pages ----

    @Test
    fun everyPageHasItsOwnName() {
        assertEquals("home", PageStyles.idOf("Calc", null, false))
        assertEquals("sci", PageStyles.idOf("Calc", null, true))
        assertEquals("t.stats", PageStyles.idOf("Calc", "stats", true))
        assertEquals("t.eng", PageStyles.idOf("Calc", "eng@3", false))
        // A tool stays open under a page: the page on top counts
        assertEquals("history", PageStyles.idOf("History", "stats", false))
        assertEquals("khata", PageStyles.idOf("Khata", null, false))
        assertEquals("account", PageStyles.idOf("Account", null, true))
        assertEquals("stats", PageStyles.toolOf("t.stats"))
        assertNull(PageStyles.toolOf("history"))
    }

    @Test
    fun pageSettingsAreWrittenAndReadBack() {
        val pages = mapOf(
            "home" to PageStyle(dark = false, accent = 3, text = 115),
            "t.stats" to PageStyle(skin = 2, bangla = true, full = false, awake = true),
        )
        assertEquals(pages, PageStyles.decode(PageStyles.encode(pages)))
        assertEquals("", PageStyles.encode(emptyMap()))
        // The kept copy for the Previous button separates settings with ";"
        assertFalse(';' in PageStyles.encode(pages))
        assertFalse('=' in PageStyles.encode(pages))
    }

    @Test
    fun wrongPageSettingsAreDropped() {
        val read = PageStyles.decode("home:d7,s999,a-1,t83,l1,zz,k1|BAD:d1|khata:q4|:d1|sci:t100")
        assertEquals(mapOf("home" to PageStyle(bangla = true, awake = true)), read)
        assertEquals("home:l1,k1", SettingsSpec.sanitize(mapOf("pages" to "home:l1,k1|x y:d1"))["pages"])
        assertTrue(SettingsSpec.differences(mapOf("pages" to ""), emptyMap()).isEmpty())
        assertEquals(listOf("pages"), SettingsSpec.differences(mapOf("pages" to "home:k1"), emptyMap()))
        // The account rules allow at most 30 settings
        assertTrue(SettingsSpec.ITEMS.size <= 30)
    }

    @Test
    fun aPageWithoutItsOwnChoicesFollowsTheWholeApp() {
        var pages = PageStyles.put(emptyMap(), "home", PageStyle(accent = 2))
        assertEquals(1, pages.size)
        pages = PageStyles.put(pages, "home", PageStyle())
        assertTrue(pages.isEmpty())
        assertEquals(4, PageStyle().skinFor(4))
        // Only dark or light: the standard look in that brightness; a skin of the page wins
        assertEquals(0, PageStyle(dark = true).skinFor(4))
        assertEquals(7, PageStyle(skin = 7).skinFor(4))
    }
}
