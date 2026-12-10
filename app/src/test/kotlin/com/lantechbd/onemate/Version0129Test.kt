package com.lantechbd.onemate

import com.lantechbd.onemate.engine.CopyRules
import com.lantechbd.onemate.engine.FlipMath
import com.lantechbd.onemate.engine.SettingsLayout
import com.lantechbd.onemate.engine.SettingsSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Version0129Test {
    @Test
    fun theLightSweepIsTheStandardAnimation() {
        assertEquals(FlipMath.SWEEP.toString(), SettingsSpec.defaults()["flip"])
        // A stored page turn stays a page turn
        assertEquals("0", SettingsSpec.sanitize(mapOf("flip" to "0"))["flip"])
    }

    @Test
    fun everyAnimationIsOfferedOnceAndTheStandardOneFirst() {
        assertEquals(FlipMath.SWEEP, SettingsLayout.ANIMATIONS.first())
        assertEquals((0..FlipMath.MAX).toList(), SettingsLayout.ANIMATIONS.sorted())
    }

    @Test
    fun theSearchFindsWordsInAnyOrderAndBothLanguages() {
        assertTrue(SettingsLayout.matches("pointer speed", "Pointer speed", "পয়েন্টারের গতি"))
        assertTrue(SettingsLayout.matches("  SPEED   mouse ", "Pointer speed", "Mouse"))
        assertTrue(SettingsLayout.matches("গতি", "Pointer speed", "পয়েন্টারের গতি"))
        assertFalse(SettingsLayout.matches("pointer sound", "Pointer speed", "Mouse"))
        assertFalse(SettingsLayout.matches("   ", "Pointer speed"))
    }

    @Test
    fun theAppSaysCopiedOnlyOnAndroid12AndOlder() {
        assertTrue(CopyRules.appSaysCopied(26))
        assertTrue(CopyRules.appSaysCopied(32))
        assertFalse(CopyRules.appSaysCopied(33))
        assertFalse(CopyRules.appSaysCopied(36))
    }
}
