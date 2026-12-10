package com.lantechbd.onemate

import com.lantechbd.onemate.engine.MouseTuning
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Version0120Test {
    @Test
    fun barValuesAreRoundedAndLimited() {
        assertEquals(0f, MouseTuning.snap(-5f), 0.001f)
        assertEquals(100f, MouseTuning.snap(140f), 0.001f)
        assertEquals(42.3f, MouseTuning.snap(42.26f), 0.001f)
        assertEquals("50%", MouseTuning.percentText(50f))
        assertEquals("0.1%", MouseTuning.percentText(0.1f))
        assertEquals("100%", MouseTuning.percentText(100f))
    }

    @Test
    fun fiftyPercentIsTheStandardMouse() {
        assertEquals(500, MouseTuning.doubleClickMs(50f))
        assertEquals(800, MouseTuning.doubleClickMs(0f))
        assertEquals(200, MouseTuning.doubleClickMs(100f))
        assertEquals(1.5f, MouseTuning.scrollFactor(50f), 0.001f)
        assertEquals(5f, MouseTuning.scrollFactor(100f), 0.001f)
        assertEquals(34f, MouseTuning.pointerDp(50f), 0.001f)
        assertEquals(1.9f, MouseTuning.gain(50f, 50f, 1f), 0.001f)
    }

    @Test
    fun noAccelerationIgnoresFingerSpeed() {
        assertEquals(MouseTuning.gain(50f, 0f, 0.2f), MouseTuning.gain(50f, 0f, 3f), 0.001f)
        assertTrue(MouseTuning.gain(50f, 80f, 3f) > MouseTuning.gain(50f, 80f, 0.2f))
        assertTrue(MouseTuning.gain(90f, 50f, 1f) > MouseTuning.gain(10f, 50f, 1f))
    }
}
