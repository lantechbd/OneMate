package com.lantechbd.onemate

import com.lantechbd.onemate.engine.EqResult
import com.lantechbd.onemate.engine.MedicalAdv
import com.lantechbd.onemate.engine.MedicalAdv2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** Value checks of the advanced Medical tools added in v0.1.177. */
class Version0177Test {
    private fun n(vararg x: String) = x.map { BigDecimal(it) }
    private fun txt(r: EqResult, label: String) = r.rows.firstOrNull { it.label.startsWith(label) }?.text ?: throw AssertionError("no row $label in " + r.rows.map { it.label } + " " + r.note)
    private fun num(r: EqResult, label: String) = (r.rows.firstOrNull { it.label.startsWith(label) } ?: throw AssertionError("no row $label in " + r.rows.map { it.label } + " " + r.note)).numeric!!.toDouble()

    @Test fun cardiacScores() {
        assertEquals(4.0, num(MedicalAdv.cha2ds2vasc(n("0", "1", "72", "1", "0", "0", "1")), "CHA"), 0.0)
        assertEquals(3.0, num(MedicalAdv.hasBled(n("1", "0", "0", "0", "0", "0", "1", "1", "0")), "HAS"), 0.0)
        assertEquals(4.0, num(MedicalAdv.heartScore(n("1", "1", "58", "2", "0", "0")), "HEART"), 0.0)
        assertEquals(13.2, num(MedicalAdv.timi(n("1", "1", "1", "0", "0", "0", "0")), "death"), 0.0)
        assertTrue(MedicalAdv.cha2ds2vasc(n("0", "0", "40", "0", "0", "0", "1")).rows.any { it.text.startsWith("low") })
    }

    @Test fun labs() {
        val e = MedicalAdv.electrolytes(n("140", "104", "18", "180", "8.2", "2.8", "20", "300", "30", "100", "1.2"))
        assertEquals(18.0, num(e, "anion gap (mEq/L)"), 1e-9)
        assertEquals(21.0, num(e, "anion gap corrected"), 1e-9)
        assertEquals(141.28, num(e, "sodium corrected"), 1e-6)
        assertEquals(9.16, num(e, "calcium corrected"), 1e-9)
        assertEquals(30.0 * 1.2 / (140.0 * 100.0) * 100.0, num(e, "FENa"), 1e-5)
        val a = MedicalAdv.abg(n("7.30", "30", "14", "85", "40", "60", "760"))
        assertEquals("metabolic acidosis", txt(a, "acid-base"))
        assertEquals(29.0, num(a, "expected PaCO₂ by Winter"), 1e-9)
        assertEquals(0.4 * 713.0 - 37.5 - 85.0, num(a, "A-a"), 1e-9)
        assertEquals(212.5, num(a, "PaO₂/FiO₂"), 1e-9)
        assertEquals(1.667, num(MedicalAdv.fib4(n("50", "40", "36", "200", "40")), "FIB-4"), 1e-3)
        assertEquals(0.5, num(MedicalAdv.fib4(n("50", "40", "36", "200", "40")), "APRI"), 1e-9)
        val an = MedicalAdv.anc(n("3.2", "35", "5", "1.5", "30"))
        assertEquals(1280.0, num(an, "ANC"), 1e-9)
        assertEquals(1.0, num(an, "reticulocytes corrected"), 1e-9)
        assertEquals(1.0 / 1.5, num(an, "reticulocyte production"), 1e-5)
    }

    @Test fun liverScores() {
        assertEquals(9.0, num(MedicalAdv.childPugh(n("2.5", "3.0", "1.8", "1", "0")), "Child"), 0.0)
        val m = MedicalAdv.meld(n("2", "1.5", "1.5", "130", "0"))
        assertEquals(17.0, num(m, "MELD"), 0.0)
        assertEquals(22.0, num(m, "MELD-Na"), 0.0)
    }

    @Test fun clinicalScores() {
        assertEquals(3.0, num(MedicalAdv.curb65(n("0", "8", "26", "95", "58", "70")), "CURB"), 0.0)
        assertEquals(3.0, num(MedicalAdv.wellsDvt(n("0", "0", "1", "1", "0", "1", "0", "0", "0", "0")), "Wells"), 0.0)
        assertEquals(4.5, num(MedicalAdv.wellsPe(n("0", "1", "110", "0", "0", "0", "0")), "Wells"), 0.0)
        assertEquals(7.0, num(MedicalAdv.nihss(n("0", "1", "0", "0", "0", "1", "2", "0", "1", "0", "0", "1", "0", "1", "0")), "NIHSS"), 0.0)
        assertTrue(MedicalAdv.nihss(n("4", "0", "0", "0", "0", "0", "0", "0", "0", "0", "0", "0", "0", "0", "0")).rows.isEmpty())
        assertEquals(8.0, num(MedicalAdv2.alvarado(n("1", "1", "1", "1", "0", "1", "1", "0")), "Alvarado"), 0.0)
        assertEquals(5.0, num(MedicalAdv2.padua(n("0", "0", "1", "0", "0", "1", "0", "0", "1", "0", "0")), "Padua"), 0.0)
    }

    @Test fun evidence() {
        val d = MedicalAdv.diagnostic(n("90", "30", "10", "170"))
        assertEquals(90.0, num(d, "sensitivity"), 1e-9)
        assertEquals(85.0, num(d, "specificity"), 1e-9)
        assertEquals(75.0, num(d, "positive predictive"), 1e-6)
        val p = MedicalAdv.postTest(n("20", "90", "85"))
        assertEquals(6.0, num(p, "positive likelihood"), 1e-9)
        assertEquals(60.0, num(p, "chance after a positive"), 1e-9)
        val t = MedicalAdv.trial(n("10", "100", "20", "100"))
        assertEquals(10.0, num(t, "number needed"), 1e-9)
        assertEquals(0.4444, num(t, "odds ratio"), 1e-3)
        assertEquals(385.0, num(MedicalAdv.sampleSize(n("1", "95", "80", "50", "5")), "people"), 0.0)
        assertEquals(63.0, num(MedicalAdv.sampleSize(n("3", "95", "80", "10", "5")), "people"), 0.0)
    }

    @Test fun doses() {
        val dr = MedicalAdv2.drip(n("500", "240", "20"))
        assertEquals(125.0, num(dr, "rate"), 1e-9)
        assertEquals(41.6667, num(dr, "drops a minute"), 1e-3)
        val inf = MedicalAdv2.infusion(n("200", "250", "70", "5", "0"))
        assertEquals(800.0, num(inf, "strength"), 1e-9)
        assertEquals(26.25, num(inf, "pump rate"), 1e-9)
        assertEquals(5.0, num(MedicalAdv2.infusion(n("200", "250", "70", "5", "26.25")), "dose (mcg/kg/min)"), 1e-9)
        assertEquals(5.0, num(MedicalAdv2.dilution(n("10", "1", "50")), "stock"), 1e-9)
        val w = MedicalAdv2.weightDose(n("20", "15", "4", "1000", "4000", "24"))
        assertEquals(300.0, num(w, "dose to give"), 1e-9)
        assertEquals(12.5, num(w, "volume per dose"), 1e-9)
        val over = MedicalAdv2.weightDose(n("80", "15", "4", "1000", "3000", "0"))
        assertTrue(txt(over, "daily limit").startsWith("EXCEEDED"))
        assertEquals(20.0, num(MedicalAdv2.localAnaesthetic(n("70", "3", "1", "200")), "highest volume"), 1e-9)
        assertTrue(MedicalAdv2.drip(n("0", "1", "1")).rows.isEmpty())
    }

    @Test fun bedsideTools() {
        assertEquals(75.0, num(MedicalAdv2.ecg(n("20", "8", "6", "160", "90", "380")), "heart rate"), 1e-9)
        assertEquals(36.87, num(MedicalAdv2.ecg(n("20", "8", "6", "160", "90", "380")), "QRS axis"), 1e-2)
        assertEquals(380.0 / Math.sqrt(0.8), num(MedicalAdv2.ecg(n("20", "8", "6", "160", "90", "380")), "QTc by Bazett"), 0.01)
        val c = MedicalAdv2.cardiacOutput(n("80", "60", "0", "75", "8", "12", "98", "95", "170", "70"))
        assertEquals(4.8, num(c, "cardiac output"), 1e-9)
        assertEquals(80.0 * 67.0 / 4.8, num(c, "systemic vascular"), 0.01)
        val vent = MedicalAdv2.ventilator(n("1", "175", "92", "50", "24", "450", "26", "8"))
        assertEquals(70.57, num(vent, "ideal body weight"), 0.01)
        assertEquals(18.0, num(vent, "driving pressure"), 1e-9)
        assertEquals(92.0 / 0.5 / 24.0, num(vent, "ROX"), 1e-4)
        val f = MedicalAdv2.childFluid(n("12", "5", "24"))
        assertEquals(1100.0, num(f, "maintenance a day"), 1e-9)
        assertEquals(44.0, num(f, "maintenance an hour"), 1e-9)
        assertEquals(600.0, num(f, "deficit"), 1e-9)
        assertEquals(3.0, num(MedicalAdv2.pews(n("1", "0", "2", "0")), "PEWS"), 0.0)
        assertEquals(22.5, num(MedicalAdv.burn(n("0", "50", "0", "100", "0", "0", "0", "0", "70", "1")), "burn area"), 1e-9)
        assertEquals(4.0 * 70 * 22.5, num(MedicalAdv.burn(n("0", "50", "0", "100", "0", "0", "0", "0", "70", "1")), "Parkland"), 0.01)
    }

    @Test fun specials() {
        val h = MedicalAdv2.hadlock(n("9", "32", "31", "7"))
        val lg = 1.3596 - 0.00386 * 31 * 7 + 0.0064 * 32 + 0.00061 * 9 * 31 + 0.0424 * 31 + 0.174 * 7
        assertEquals(Math.pow(10.0, lg), num(h, "estimated fetal"), 0.01)
        assertEquals(2.0, num(MedicalAdv2.centor(n("1", "1", "1", "0", "50")), "Centor"), 0.0)
        assertEquals(4.0, num(MedicalAdv2.sirs(n("38.6", "104", "24", "13", "4")), "SIRS"), 0.0)
        assertTrue(txt(MedicalAdv2.ecogKarnofsky(n("1", "80")), "ECOG 1").startsWith("1"))
        assertTrue(txt(MedicalAdv2.ottawaAnkle(n("1", "0", "1", "0", "0", "0", "0")), "ankle").startsWith("needed"))
        assertTrue(txt(MedicalAdv2.ottawaAnkle(n("1", "0", "0", "0", "0", "0", "0")), "ankle").startsWith("not"))
        assertTrue(txt(MedicalAdv2.ottawaKnee(n("0", "0", "0", "0", "0")), "knee").startsWith("not"))
        val v = MedicalAdv2.vision(n("1", "6", "12", "0"))
        assertEquals(0.30103, num(v, "logMAR"), 1e-4)
        assertEquals(0.5, num(v, "decimal"), 1e-9)
        assertEquals("6/60", txt(MedicalAdv2.vision(n("2", "0", "0", "1")), "metric"))
    }

    @Test fun teeth() {
        assertEquals(19.0, num(MedicalAdv2.tooth(n("1", "36")), "Universal"), 0.0)
        assertEquals(18.0, num(MedicalAdv2.tooth(n("2", "1")), "FDI"), 0.0)
        assertEquals(41.0, num(MedicalAdv2.tooth(n("2", "25")), "FDI"), 0.0)
        assertEquals(21.0, num(MedicalAdv2.tooth(n("2", "9")), "FDI"), 0.0)
        assertEquals(1.0, num(MedicalAdv2.tooth(n("1", "18")), "Universal"), 0.0)
        assertEquals(32.0, num(MedicalAdv2.tooth(n("1", "48")), "Universal"), 0.0)
        assertEquals("A", txt(MedicalAdv2.tooth(n("1", "55")), "Universal letter"))
        assertEquals("T", txt(MedicalAdv2.tooth(n("1", "85")), "Universal letter"))
        assertEquals("K", txt(MedicalAdv2.tooth(n("1", "75")), "Universal letter"))
        assertTrue(MedicalAdv2.tooth(n("1", "19")).rows.isEmpty())
    }

    @Test fun moodAndNutrition() {
        assertEquals(7.0, num(MedicalAdv2.phq9(n("1", "1", "2", "1", "0", "1", "1", "0", "0")), "PHQ"), 0.0)
        assertTrue(MedicalAdv2.phq9(n("0", "0", "0", "0", "0", "0", "0", "0", "1")).rows.any { it.label == "item 9" })
        assertEquals(7.0, num(MedicalAdv2.gad7(n("1", "2", "1", "1", "0", "1", "1")), "GAD"), 0.0)
        assertEquals(12.0 * 10.0 * 10.0 / 60.0 / 3.0, num(MedicalAdv2.gir(n("3", "10", "12")), "glucose infusion"), 1e-4)
        val p = MedicalAdv2.nutrition(n("70", "200", "80", "250", "2000"))
        assertEquals(200 * 3.4 + 80 * 4.0 + 250 * 2.0, num(p, "total calories"), 1e-9)
        assertEquals(15.0, num(MedicalAdv2.braden(n("3", "3", "2", "2", "3", "2")), "Braden"), 0.0)
        assertTrue(MedicalAdv2.amt(n("11")).rows.isEmpty())
        val j = MedicalAdv2.jaundice(n("12", "1", "48", "9", "12"))
        assertEquals(205.2, num(j, "bilirubin (µmol"), 1e-4)
        assertEquals(0.25, num(j, "rise"), 1e-9)
    }
}
