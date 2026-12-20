package com.lantechbd.onemate

import com.lantechbd.onemate.engine.SettingsSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Version066Test {
    @Test fun defaultsCoverEverySettingOnce() {
        val all = SettingsSpec.defaults()
        assertEquals(SettingsSpec.ITEMS.size, all.size)
        assertEquals("system", all["bangla"])
        assertEquals("false", all["dark"])
        // Every group has at least one setting
        SettingsSpec.CATEGORIES.forEach { assertTrue(it, SettingsSpec.defaults(it).isNotEmpty()) }
        // The groups together are the whole list
        assertEquals(all, SettingsSpec.CATEGORIES.flatMap { SettingsSpec.defaults(it).entries }.associate { it.key to it.value })
    }

    @Test fun sanitizeDropsUnknownAndFixesWrongValues() {
        val out = SettingsSpec.sanitize(
            mapOf("skin" to "99", "dark" to "maybe", "accent" to "-4", "keyScale" to "9.5", "bangla" to "yes", "evil" to "1", "angle" to "x"),
        )
        assertFalse("evil" in out)
        assertEquals(SettingsSpec.SKIN_MAX.toString(), out["skin"])
        assertEquals("false", out["dark"])
        assertEquals("0", out["accent"])
        assertEquals(SettingsSpec.KEY_SCALE_MAX.toString(), out["keyScale"])
        assertEquals("system", out["bangla"])
        assertEquals("0", out["angle"])
    }

    @Test fun validValuesPassThrough() {
        val v = mapOf("skin" to "3", "dark" to "false", "bangla" to "true", "handSide" to "2", "si" to "true", "keyScale" to "1.5")
        assertEquals(v, SettingsSpec.sanitize(v))
    }

    @Test fun differencesSeeMissingKeysAsDefaults() {
        val cloud = mapOf("skin" to "2", "sound" to "true")
        val local = SettingsSpec.defaults()
        assertEquals(listOf("skin", "sound"), SettingsSpec.differences(cloud, local))
        assertTrue(SettingsSpec.differences(emptyMap(), local).isEmpty())
    }
}
