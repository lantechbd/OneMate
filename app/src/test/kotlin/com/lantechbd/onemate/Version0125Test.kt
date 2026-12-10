package com.lantechbd.onemate

import com.lantechbd.onemate.engine.PadForm
import com.lantechbd.onemate.engine.PadKind
import com.lantechbd.onemate.engine.PadOptions
import com.lantechbd.onemate.engine.PadRect
import com.lantechbd.onemate.engine.PadSheet
import com.lantechbd.onemate.engine.PadSheets
import com.lantechbd.onemate.engine.PadSize
import com.lantechbd.onemate.engine.PadSnap
import com.lantechbd.onemate.engine.SettingsSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version0125Test {
    private fun options(form: PadForm): List<PadOptions> {
        val all = ArrayList<PadOptions>()
        for (fold in listOf(false, true)) for (swap in listOf(false, true)) for (keys in listOf(false, true))
            for (edit in listOf(false, true)) for (drawer in listOf(false, true)) {
                // The slim bar has no room for added keys, and the large pad always has the swap key and no fold key
                if (form == PadForm.MINI && (fold || swap || keys || edit)) continue
                if (form == PadForm.DOCK && (fold || !swap)) continue
                if (form != PadForm.DRAWER && drawer) continue
                all.add(PadOptions(fold, swap, keys, edit, drawer))
                // The resize key (since v0.1.127) is on floating pads only
                if (form.floating) all.add(PadOptions(fold, swap, keys, edit, drawer, resize = true))
            }
        return all
    }

    /** Every design in its smallest, standard and a large size, with every mix of added keys. */
    private fun sheets(): List<Pair<String, PadSheet>> = PadForm.values().flatMap { form ->
        val low = PadSheets.minimum(form)
        val usual = PadSheets.standard(form)
        val sizes = if (form.floating) listOf(low, usual, com.lantechbd.onemate.engine.PadDim(389f, 460f)) else listOf(usual)
        sizes.flatMap { size ->
            options(form).map { o -> "$form ${size.w}x${size.h} $o" to PadSheets.sheet(form, size.w, size.h, o) }
        }
    }

    @Test
    fun everyKeyLiesInsideItsPad() {
        for ((name, s) in sheets()) {
            for (k in s.keys) {
                val r = k.rect
                assertTrue("$name ${k.kind} $r", r.w >= 16f && r.h >= 16f)
                assertTrue("$name ${k.kind} $r", r.x >= -0.01f && r.y >= -0.01f && r.x + r.w <= s.width + 0.01f && r.y + r.h <= s.height + 0.01f)
            }
            for (p in s.panels) assertTrue("$name panel $p", p.x >= -0.01f && p.y >= -0.01f && p.x + p.w <= s.width + 0.01f && p.y + p.h <= s.height + 0.01f)
        }
    }

    @Test
    fun keysDoNotCoverEachOther() {
        for ((name, s) in sheets()) {
            // The wheel stands between the buttons, and arrows may lie on the dotted pad
            val keys = s.keys.filter { it.kind != PadKind.DOTS }
            for (i in keys.indices) for (j in i + 1 until keys.size) {
                assertTrue("$name ${keys[i].kind} over ${keys[j].kind}", !keys[i].rect.overlaps(keys[j].rect))
            }
        }
    }

    @Test
    fun theMiddleOfEveryKeyIsThatKey() {
        for ((name, s) in sheets()) {
            for (k in s.keys) {
                if (k.kind == PadKind.DOTS) continue
                val r = k.rect
                assertEquals("$name", k.kind, s.hit(r.x + r.w / 2f, r.y + r.h / 2f))
            }
            val d = s.find(PadKind.DOTS)
            assertNotNull(name, d)
        }
    }

    @Test
    fun everyDesignHasTheNeededKeys() {
        for ((name, s) in sheets()) {
            val has = s.keys.map { it.kind }.toSet()
            assertEquals(name, s.keys.size, has.size)
            val needed = listOf(PadKind.LEFT, PadKind.RIGHT, PadKind.WHEEL, PadKind.DOTS, PadKind.CLOSE)
            assertTrue(name, has.containsAll(needed))
            // The drawer keeps arrows and held keys inside; the slim bar leaves the held keys out
            val arrows = listOf(PadKind.UP, PadKind.DOWN, PadKind.BACK, PadKind.FORWARD)
            if (s.form != PadForm.DRAWER) assertTrue(name, has.containsAll(arrows))
            // The plain body has no Shift, Ctrl and Alt row either
            if (s.form != PadForm.DRAWER && s.form != PadForm.MINI && s.form != PadForm.PLAIN) assertTrue(name, has.containsAll(listOf(PadKind.SHIFT, PadKind.CTRL, PadKind.ALT)))
        }
    }

    @Test
    fun addedRowsMakeThePadTaller() {
        val plain = PadSheets.sheet(PadForm.BIG, 188f, 248f)
        val edit = PadSheets.sheet(PadForm.BIG, 188f, 248f, PadOptions(editRow = true))
        val both = PadSheets.sheet(PadForm.BIG, 188f, 248f, PadOptions(editRow = true, keyRow = true))
        assertEquals(plain.height + PadSheets.ROW, edit.height, 0.01f)
        assertEquals(plain.height + 2 * PadSheets.ROW, both.height, 0.01f)
        // A narrow pad shows a row on two lines
        val narrow = PadSheets.sheet(PadForm.CLASSIC, 140f, 200f, PadOptions(editRow = true))
        assertEquals(200f + 2 * PadSheets.ROW, narrow.height, 0.01f)
        // The large pad keeps its height and takes the room from the dotted area
        val dock = PadSheets.sheet(PadForm.DOCK, 393f, 284f, PadOptions(swap = true, editRow = true))
        assertEquals(284f, dock.height, 0.01f)
        assertEquals(284f - 126f - PadSheets.ROW, dock.find(PadKind.DOTS)!!.h, 0.01f)
    }

    @Test
    fun theDrawerOpensAboveThePad() {
        val shut = PadSheets.sheet(PadForm.DRAWER, 140f, 166f)
        val open = PadSheets.sheet(PadForm.DRAWER, 140f, 166f, PadOptions(drawerOpen = true))
        assertNull(shut.find(PadKind.UP))
        assertNotNull(open.find(PadKind.UP))
        assertEquals(shut.find(PadKind.DOTS)!!.y + PadSheets.DRAWER_HEIGHT, open.find(PadKind.DOTS)!!.y, 0.01f)
    }

    @Test
    fun sizeBarsRunFromSmallestThroughStandardToLargest() {
        assertEquals(140f, PadSize.dp(0f, 140f, 188f, 389f), 0.01f)
        assertEquals(188f, PadSize.dp(50f, 140f, 188f, 389f), 0.01f)
        assertEquals(389f, PadSize.dp(100f, 140f, 188f, 389f), 0.01f)
        for (p in listOf(0f, 13f, 50f, 77f, 100f)) assertEquals(p, PadSize.percent(PadSize.dp(p, 140f, 188f, 389f), 140f, 188f, 389f), 0.01f)
        // A screen smaller than the standard size never shrinks the answer below it
        assertEquals(376f, PadSize.dp(100f, 300f, 376f, 350f), 0.01f)
        assertEquals(50f, PadSize.percent(376f, 300f, 376f, 350f), 0.01f)
    }

    @Test
    fun thePointerFindsTheNearestButton() {
        val page = PadRect(0f, 0f, 1000f, 2000f)
        val a = PadRect(100f, 100f, 100f, 100f)
        val b = PadRect(260f, 100f, 100f, 100f)
        val places = listOf(page, a, b)
        assertEquals(a, PadSnap.target(150f, 150f, places, 40f, 200000f))
        assertEquals(b, PadSnap.target(245f, 150f, places, 40f, 200000f))
        assertNull(PadSnap.target(600f, 600f, places, 40f, 200000f))
    }

    @Test
    fun mouseSettingsBelongToTheAccount() {
        val packed = SettingsSpec.defaults(SettingsSpec.MOUSE).getValue(SettingsSpec.MOUSE_KEY)
        val mouse = SettingsSpec.unpack(packed)
        // The saved text passes the check unchanged, and the cloud rule allows only 30 values in all
        assertEquals(packed, SettingsSpec.sanitize(mapOf(SettingsSpec.MOUSE_KEY to packed))[SettingsSpec.MOUSE_KEY])
        assertTrue(SettingsSpec.defaults().size <= 30)
        for (key in listOf("mouseSpeed", "mouseAccel", "padDesign", "padWide", "padTall", "padX", "padY", "padTyping", "padSwap", "wheelStyle")) {
            assertTrue(key, key in mouse)
        }
        assertEquals("6", mouse["padDesign"])
        assertEquals("true", mouse["padFold"])
        assertEquals("true", mouse["padEditRow"])
        assertEquals("true", mouse["padTwoTap"])
        for (key in listOf("padKeyRow", "padLoupe", "padFade", "padTuck", "padMagnet")) assertEquals(key, "false", mouse[key])
        val fixed = SettingsSpec.sanitize(mapOf(SettingsSpec.MOUSE_KEY to "padDesign:9,padWide:250,evil:1,padFold:maybe"))
        assertEquals("padDesign:6,padWide:100.0,padFold:true", fixed[SettingsSpec.MOUSE_KEY])
    }
}
