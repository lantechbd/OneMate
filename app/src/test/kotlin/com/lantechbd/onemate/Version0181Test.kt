package com.lantechbd.onemate

import com.lantechbd.onemate.engine.EqResult
import com.lantechbd.onemate.engine.ProgSim
import com.lantechbd.onemate.engine.ProgText3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests of the Programmer tools added in v0.1.181 (P19, P21, P22, P29, P30, P32, P36, P37, P42, P43). */
class Version0181Test {
    private fun row(r: EqResult, label: String) = r.rows.first { it.label.startsWith(label) }.text
    private fun all(r: EqResult) = r.rows.joinToString("\n") { it.label + ": " + it.text } + "\n" + (r.note ?: "")

    @Test fun assemblyEncodesAndDecodes() {
        assertEquals("0x00A00293", row(ProgSim.assembly("addi x5, x0, 10"), "machine"))
        assertEquals("0x002081B3", row(ProgSim.assembly("add x3, x1, x2"), "machine"))
        assertEquals("addi x5, x0, 10", row(ProgSim.assembly("0x00A00293"), "assembly"))
        assertEquals("add x3, x1, x2", row(ProgSim.assembly("002081B3"), "assembly"))
        // lw / sw / lui round trip
        for (line in listOf("lw x6, 8(x2)", "sw x6, -4(x2)", "lui x7, 74565", "beq x1, x2, 16", "jal x1, 2048", "srai x4, x5, 3")) {
            val hex = row(ProgSim.assembly(line), "machine")
            assertEquals(line.replace("x2)", "x2)"), row(ProgSim.assembly(hex), "assembly"))
        }
        assertTrue(ProgSim.assembly("addi x5, x0, 5000").rows.isEmpty())
        assertTrue(ProgSim.assembly("foo x1").rows.isEmpty())
    }

    @Test fun cpuRunsPrograms() {
        val r = ProgSim.cpu("li a0, 5\nli a1, 7\nadd a2, a0, a1\necall")
        assertTrue(all(r), row(r, "registers").contains("x12"))
        assertTrue(row(r, "registers").contains(" 12 "))
        val loop = ProgSim.cpu("li t0, 0\nli t1, 10\nloop: add t0, t0, t1\naddi t1, t1, -1\nbne t1, x0, loop\necall")
        assertTrue(all(loop), row(loop, "registers").contains("x5 "))
        assertTrue(row(loop, "registers").contains(" 55 "))
        val mem = ProgSim.cpu("li t0, 99\nsw t0, 16(x0)\nlw t1, 16(x0)\necall")
        assertTrue(row(mem, "registers").contains("x6 "))
        val forever = ProgSim.cpu("l: j l")
        assertTrue(row(forever, "stopped").contains("20000"))
        assertTrue(ProgSim.cpu("lw x1, 5000(x0)").rows.isEmpty())
    }

    @Test fun logicLab() {
        val fa = ProgSim.logicLab("fa 1 1 1")
        assertEquals("1", fa.rows[0].text); assertEquals("1", fa.rows[1].text)
        val add = ProgSim.logicLab("add4 0110 0111")
        assertEquals("1101", add.rows[0].text); assertEquals("0", add.rows[1].text)
        assertEquals("0001", ProgSim.logicLab("add4 1111 0010").rows[0].text)
        assertEquals("1", ProgSim.logicLab("add4 1111 0010").rows[1].text)
        assertEquals("1", ProgSim.logicLab("mux4 0101 3").rows[0].text)
        assertEquals("0100", ProgSim.logicLab("dec2 2").rows[0].text)
        assertEquals("10", ProgSim.logicLab("enc4 0110").rows[1].text)
        assertEquals("1", ProgSim.logicLab("t 1 1 1").rows[1].text)
        assertTrue(ProgSim.logicLab("sr 11").rows.isEmpty())
        assertTrue(ProgSim.logicLab("jk 11 11").rows[1].text == "0")
    }

    @Test fun cryptoToys() {
        val rsa = ProgSim.rsaToy("61 53 17 65")
        assertEquals("3233", rsa.rows[0].text); assertEquals("3120", rsa.rows[1].text); assertEquals("2753", rsa.rows[2].text)
        assertEquals("2790", rsa.rows[4].text); assertEquals("65", rsa.rows[5].text)
        assertTrue(ProgSim.rsaToy("60 53 17 65").rows.isEmpty())
        val ecc = ProgSim.eccToy("2 2 17 5 1 7")
        assertEquals("(0, 6)", ecc.rows[0].text); assertEquals("19", ecc.rows[1].text)
        assertTrue(ProgSim.eccToy("2 2 17 5 2 7").rows.isEmpty())
        val aes = ProgSim.aesBlock("000102030405060708090a0b0c0d0e0f\n00112233445566778899aabbccddeeff")
        assertEquals("69C4E0D86A7B0430D8CDB78070B4C55A", aes.rows[0].text)
        val back = ProgSim.aesBlock("000102030405060708090a0b0c0d0e0f\n69C4E0D86A7B0430D8CDB78070B4C55A\ndecrypt")
        assertEquals("00112233445566778899AABBCCDDEEFF", back.rows[0].text)
        val a256 = ProgSim.aesBlock("000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f\n00112233445566778899aabbccddeeff")
        assertEquals("8EA2B7CA516745BFEAFC49904B496089", a256.rows[0].text)
    }

    @Test fun registerDesigner() {
        val r = ProgText3.registerDesigner("CTRL 32\nEN 1\nMODE 3\n_ 4\nDIV 8")
        val t = all(r)
        assertTrue(t, t.contains("#define CTRL_MODE_Msk  0x0000000Eu"))
        assertTrue(t, t.contains("CTRL_MODE_Pos  1u"))
        assertTrue(t, t.contains("CTRL_DIV_Msk  0x0000FF00u"))
        assertTrue(ProgText3.registerDesigner("R 8\nA 5\nB 5").rows.isEmpty())
    }

    @Test fun fileInspector() {
        assertTrue(row(ProgText3.fileInspector("89 50 4E 47 0D 0A 1A 0A"), "type").contains("PNG"))
        assertTrue(row(ProgText3.fileInspector("FF D8 FF E0"), "type").contains("JPEG"))
        assertTrue(row(ProgText3.fileInspector("25504446 2D312E34"), "type").contains("PDF"))
        assertTrue(row(ProgText3.fileInspector("52 49 46 46 00 00 00 00 57 41 56 45"), "type").contains("WAV"))
        assertTrue(row(ProgText3.fileInspector("00 00 00 18 66 74 79 70"), "type").contains("MP4"))
        assertTrue(row(ProgText3.fileInspector("12 34"), "type").contains("not recognised"))
    }

    @Test fun diffCssCompressMeta() {
        val d = ProgText3.diff("a\nb\nc\n---\na\nx\nc")
        assertEquals("2 · 1 · 1", d.rows[0].text)
        val css = ProgText3.css("radius 12\nshadow 0 4 12 0 #00000040\ngradient #FFB020 #FF6B5E 135")
        val c = row(css, "CSS")
        assertTrue(c, c.contains("border-radius: 12px;") && c.contains("box-shadow: 0px 4px 12px 0px #00000040;") && c.contains("linear-gradient(135deg, #FFB020, #FF6B5E)"))
        assertTrue(ProgText3.css("sparkle 3").rows.isEmpty())
        val z = ProgText3.compress("abcabcabc".repeat(200))
        assertTrue(all(z), z.rows[1].text.split(" · ")[1].toInt() < 200)
        val m = ProgText3.metaTags("title: Hello\ndescription: A page\nurl: https://example.com\nimage: https://example.com/a.png")
        val h = row(m, "head tags")
        assertTrue(h, h.contains("<title>Hello</title>") && h.contains("og:image") && h.contains("summary_large_image"))
        assertTrue(ProgText3.metaTags("description: x").rows.isEmpty())
    }
}

/** Tests of the image-to-OLED packing (P25) and the sorting steps (P28). */
class Version0181PartTwoTest {
    @Test fun oledPackingLayouts() {
        // An 8 x 8 picture with only the top-left pixel and the pixel at column 7, row 7 lit
        val p = BooleanArray(64); p[0] = true; p[63] = true
        val pages = com.lantechbd.onemate.engine.OledBytes.pages(p, 8, 8)
        assertEquals(8, pages.size); assertEquals(0x01, pages[0].toInt()); assertEquals(0x80, pages[7].toInt() and 0xFF)
        val msb = com.lantechbd.onemate.engine.OledBytes.rowsMsb(p, 8, 8)
        assertEquals(0x80, msb[0].toInt() and 0xFF); assertEquals(0x01, msb[7].toInt())
        val lsb = com.lantechbd.onemate.engine.OledBytes.rowsLsb(p, 8, 8)
        assertEquals(0x01, lsb[0].toInt()); assertEquals(0x80, lsb[7].toInt() and 0xFF)
        // 128 x 64 gives 1024 bytes, 128 x 32 gives 512
        assertEquals(1024, com.lantechbd.onemate.engine.OledBytes.pages(BooleanArray(128 * 64), 128, 64).size)
        assertEquals(512, com.lantechbd.onemate.engine.OledBytes.pages(BooleanArray(128 * 32), 128, 32).size)
        // 12 wide rows need 2 bytes each
        assertEquals(24, com.lantechbd.onemate.engine.OledBytes.rowsMsb(BooleanArray(12 * 12), 12, 12).size)
        val c = com.lantechbd.onemate.engine.OledBytes.cArray("my img", byteArrayOf(1, 2, 3), 8, 8)
        assertTrue(c, c.contains("my_img[] PROGMEM") && c.contains("0x01, 0x02, 0x03"))
    }

    @Test fun thresholdFitAndInvert() {
        // A 4 x 2 picture, left half white and right half black, put on 8 x 4: scaled by 2, no bars
        val g = intArrayOf(255, 255, 0, 0, 255, 255, 0, 0)
        val m = com.lantechbd.onemate.engine.OledBytes.toMono(g, 4, 2, 8, 4, 128, false)
        assertTrue(m[0]); assertTrue(m[3]); assertTrue(!m[4]); assertTrue(!m[7])
        val inv = com.lantechbd.onemate.engine.OledBytes.toMono(g, 4, 2, 8, 4, 128, true)
        assertTrue(!inv[0]); assertTrue(inv[7])
        // A square picture on a wide display keeps its shape and is centred: columns 0 and 7 stay off
        val sq = com.lantechbd.onemate.engine.OledBytes.toMono(IntArray(4) { 255 }, 2, 2, 8, 4, 128, false)
        assertTrue(!sq[0]); assertTrue(sq[2 + 0 * 8] || sq[2 + 1 * 8]); assertTrue(!sq[7])
    }

    @Test fun everySortFinishesSorted() {
        for (kind in 0..4) for (n in listOf(8, 16, 32)) {
            val input = com.lantechbd.onemate.engine.AlgoSteps.random(n, 7L + kind)
            val steps = com.lantechbd.onemate.engine.AlgoSteps.run(kind, input)
            assertTrue(steps.size > 2)
            assertTrue("kind $kind n $n", steps.last().data.contentEquals(IntArray(n) { it + 1 }))
            assertTrue(steps.first().data.contentEquals(input))
            // the counts never go down
            for (i in 1 until steps.size) assertTrue(steps[i].compares >= steps[i - 1].compares && steps[i].moves >= steps[i - 1].moves)
        }
        // Insertion sort on sorted input compares once per element and moves nothing
        val sorted = com.lantechbd.onemate.engine.AlgoSteps.run(2, IntArray(10) { it + 1 })
        assertEquals(9, sorted.last().compares); assertEquals(0, sorted.last().moves)
    }
}
