package com.lantechbd.onemate

import com.lantechbd.onemate.engine.MedicalDeck
import com.lantechbd.onemate.engine.MedicalRisk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.util.Random

/** Tests of the Medical heart-risk tool (M5) and the revision deck (M38) added in v0.1.180. */
class Version0180Test {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }

    @Test fun maleReferenceRisk() {
        val r = MedicalRisk.cvdRisk(n("1", "55", "213", "50", "120", "0", "0", "0"))
        val v = r.rows[0].text.toDouble()
        assertTrue("risk " + v, v > 8.0 && v < 13.0)
    }

    @Test fun smokingAndDiabetesRaiseRisk() {
        val base = MedicalRisk.cvdRisk(n("1", "55", "213", "50", "120", "0", "0", "0")).rows[0].text.toDouble()
        val worse = MedicalRisk.cvdRisk(n("1", "55", "213", "50", "120", "0", "1", "1")).rows[0].text.toDouble()
        assertTrue(worse > base)
    }

    @Test fun womanLowerThanManAtSameValues() {
        val m = MedicalRisk.cvdRisk(n("1", "55", "213", "50", "120", "0", "0", "0")).rows[0].text.toDouble()
        val f = MedicalRisk.cvdRisk(n("2", "55", "213", "50", "120", "0", "0", "0")).rows[0].text.toDouble()
        assertTrue(f < m)
    }

    @Test fun badInputsAreRefused() {
        assertTrue(MedicalRisk.cvdRisk(n("3", "55", "213", "50", "120", "0", "0", "0")).rows.isEmpty())
        assertTrue(MedicalRisk.cvdRisk(n("1", "20", "213", "50", "120", "0", "0", "0")).rows.isEmpty())
        assertTrue(MedicalRisk.cvdRisk(n("1", "55", "213", "50", "120", "2", "0", "0")).rows.isEmpty())
    }

    @Test fun deckHasThreeGroupsAndFourOptions() {
        assertTrue(MedicalDeck.cards.size >= 45)
        for (c in 1..3) assertTrue(MedicalDeck.ofCategory(c).isNotEmpty())
        assertEquals(MedicalDeck.cards.size, MedicalDeck.ofCategory(0).size)
        for (card in MedicalDeck.cards) for (bn in listOf(false, true)) {
            val (opts, at) = MedicalDeck.options(card, Random(7), bn)
            assertEquals(4, opts.size)
            assertEquals(opts.size, opts.distinct().size)
            assertEquals(if (bn) card.aBn else card.aEn, opts[at])
        }
    }
}
