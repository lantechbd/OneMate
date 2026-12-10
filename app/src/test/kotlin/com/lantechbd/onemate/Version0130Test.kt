package com.lantechbd.onemate

import com.lantechbd.onemate.engine.SettingsLayout
import com.lantechbd.onemate.engine.SettingsSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Version0130Test {
    @Test
    fun theSettingsPageStartsFoldedAndKeepsTheChosenLook() {
        val fold = SettingsLayout.FOLD.toString()
        assertEquals(fold, SettingsSpec.defaults()["setLook"])
        assertEquals(fold, SettingsSpec.defaults(SettingsSpec.PAGE_LOOK)["setLook"])
        assertEquals("0", SettingsSpec.sanitize(mapOf("setLook" to "0"))["setLook"])
        assertEquals("2", SettingsSpec.sanitize(mapOf("setLook" to "9"))["setLook"])
        // A value saved under the name used by 0.1.129 is ignored, so everyone starts with the fold look
        assertTrue(SettingsSpec.sanitize(mapOf("setStyle" to "0")).isEmpty())
        // Resetting the look of the app does not change the look of the Settings page
        assertFalse("setLook" in SettingsSpec.defaults(SettingsSpec.LOOK))
        // The account's settings rule takes at most 30 values
        assertTrue(SettingsSpec.ITEMS.size <= 30)
    }
}
