package com.lantechbd.onemate

import com.lantechbd.onemate.engine.SettingsSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Version068Test {
    @Test fun blinkColorHasDefaultAndRange() {
        assertEquals("0", SettingsSpec.defaults()["blinkColor"])
        assertEquals("9", SettingsSpec.sanitize(mapOf("blinkColor" to "40"))["blinkColor"])
        assertEquals("0", SettingsSpec.sanitize(mapOf("blinkColor" to "-3"))["blinkColor"])
        assertTrue("blinkColor" in SettingsSpec.defaults(SettingsSpec.KEYPAD))
    }

    @Test fun allSettingsFitTheCloudRule() {
        // The Firestore rule allows at most 30 values in the settings document
        assertTrue(SettingsSpec.defaults().size <= 30)
    }
}
