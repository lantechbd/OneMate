package com.lantechbd.onemate

import com.lantechbd.onemate.engine.SettingsSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Version067Test {
    @Test fun newSettingsHaveDefaults() {
        val d = SettingsSpec.defaults()
        assertEquals("true", d["blink"])
        assertEquals("0", d["keypadStyle"])
        assertTrue("blink" in SettingsSpec.defaults(SettingsSpec.KEYPAD))
        assertTrue("keypadStyle" in SettingsSpec.defaults(SettingsSpec.SCIKEYPAD))
    }

    @Test fun skinAndAccentRangesAreWide() {
        assertEquals("38", SettingsSpec.sanitize(mapOf("skin" to "500"))["skin"])
        assertEquals("30", SettingsSpec.sanitize(mapOf("skin" to "30"))["skin"])
        assertEquals("41", SettingsSpec.sanitize(mapOf("accent" to "99"))["accent"])
        assertEquals("0", SettingsSpec.sanitize(mapOf("accent" to "-1"))["accent"])
    }

    @Test fun keypadStyleAndBlinkAreChecked() {
        assertEquals("1", SettingsSpec.sanitize(mapOf("keypadStyle" to "7"))["keypadStyle"])
        assertEquals("true", SettingsSpec.sanitize(mapOf("blink" to "maybe"))["blink"])
        assertEquals("false", SettingsSpec.sanitize(mapOf("blink" to "false"))["blink"])
    }

    @Test fun differencesFindChangedKeys() {
        val a = SettingsSpec.defaults()
        val b = a + ("blink" to "false")
        assertEquals(listOf("blink"), SettingsSpec.differences(a, b))
        assertTrue(SettingsSpec.differences(a, a).isEmpty())
    }
}
