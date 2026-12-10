package com.lantechbd.onemate

import com.lantechbd.onemate.engine.SettingsSpec
import org.junit.Assert.assertEquals
import org.junit.Test

class Version096Test {
    // "Default all" must leave the rising bubbles switched off, like a fresh install
    @Test fun bubblesAreOffByDefault() {
        assertEquals("false", SettingsSpec.defaults()["bubbles"])
        assertEquals("false", SettingsSpec.defaults("keypad")["bubbles"] ?: SettingsSpec.defaults()["bubbles"])
    }
}
