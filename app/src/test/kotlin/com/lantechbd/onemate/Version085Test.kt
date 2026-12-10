package com.lantechbd.onemate

import com.lantechbd.onemate.engine.QrLogoMask
import com.lantechbd.onemate.engine.QrScenes
import com.lantechbd.onemate.engine.QrStyle
import com.lantechbd.onemate.engine.Shape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version085Test {
    private fun picture(): IntArray {
        val side = QrLogoMask.SIDE
        val px = IntArray(side * side) { 0xFFFFFF }
        // Left half red, right half blue, a white band in the middle
        for (y in 0 until side) for (x in 0 until side) {
            px[y * side + x] = when {
                x in 28..35 -> 0xFFFFFF
                x < 28 -> 0xCC2020
                else -> 0x2030CC
            }
        }
        return px
    }

    @Test fun colourPictureRoundTrips() {
        val text = QrLogoMask.encodeColour(picture())
        val back = QrLogoMask.decodeColour(text)
        assertNotNull(back)
        assertEquals(2, back!!.palette.size)
        val side = QrLogoMask.SIDE
        assertEquals(0, back.index[30])
        assertTrue(back.index[0] > 0 && back.index[side - 1] > 0)
        assertTrue(back.index[0] != back.index[side - 1])
    }

    @Test fun blackAndWhiteMaskIsNotAColourPicture() {
        val mask = QrLogoMask.encode(BooleanArray(QrLogoMask.SIDE * QrLogoMask.SIDE) { it % 2 == 0 })
        assertNull(QrLogoMask.decodeColour(mask))
        assertNull(QrLogoMask.decodeColour("C"))
        assertNull(QrLogoMask.decodeColour("Cz" + "0".repeat(100)))
    }

    @Test fun allWhitePictureHasNoColours() {
        val text = QrLogoMask.encodeColour(IntArray(QrLogoMask.SIDE * QrLogoMask.SIDE) { 0xFFFFFF })
        val back = QrLogoMask.decodeColour(text)
        assertNotNull(back)
        assertEquals(0, back!!.palette.size)
    }

    @Test fun colourPictureIsDrawnWithItsOwnColours() {
        val modules = Array(21) { r -> BooleanArray(21) { c -> (r + c) % 3 == 0 } }
        val style = QrStyle(logoBits = QrLogoMask.encodeColour(picture()), level = 2)
        val scene = QrScenes.scene(modules, style, "x", false, "")
        val fills = scene.items.filterIsInstance<Shape.Box>().map { it.fill }.toSet()
        assertTrue(fills.any { (it and 0xFF0000) shr 16 > 0xA0 && (it and 0xFF) < 0x60 })
        assertTrue(fills.any { (it and 0xFF) > 0xA0 && (it and 0xFF0000) shr 16 < 0x60 })
    }

    @Test fun styleKeepsAColourPictureThroughEncodeDecode() {
        val style = QrStyle(logoBits = QrLogoMask.encodeColour(picture()))
        assertEquals(style.logoBits, QrStyle.decode(style.encode()).logoBits)
    }
}
